package com.seniorlink.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.max

/** Transforma foto ou PDF em páginas JPEG leves o bastante para o plano gratuito do Firebase. */
object LeitorDeDocumento {
    const val MAXIMO_DE_PAGINAS = 10
    private const val LADO_MAXIMO = 1600
    private const val BYTES_POR_PAGINA = 450_000

    class MuitasPaginas : IOException("O PDF tem mais de $MAXIMO_DE_PAGINAS páginas.")

    fun pastaTemporaria(context: Context): File = File(context.cacheDir, "documentos").apply { mkdirs() }

    /** Lê fora da thread principal. */
    fun paginas(context: Context, uri: Uri): List<String> {
        val copia = File.createTempFile("entrada", null, pastaTemporaria(context))
        try {
            context.contentResolver.openInputStream(uri)?.use { entrada -> copia.outputStream().use { entrada.copyTo(it) } }
                ?: throw IOException("Arquivo indisponível.")
            val pdf = copia.inputStream().use { i -> ByteArray(4).let { i.read(it) == 4 && String(it, Charsets.US_ASCII) == "%PDF" } }
            return if (pdf) lerPdf(copia) else listOf(comprimir(lerFoto(copia)))
        } finally {
            copia.delete()
        }
    }

    fun abrir(base64: String): Bitmap? = runCatching {
        Base64.decode(base64, Base64.NO_WRAP).let { BitmapFactory.decodeByteArray(it, 0, it.size) }
    }.getOrNull()

    private fun lerPdf(arquivo: File): List<String> =
        PdfRenderer(ParcelFileDescriptor.open(arquivo, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
            if (pdf.pageCount > MAXIMO_DE_PAGINAS) throw MuitasPaginas()
            (0 until pdf.pageCount).map { i ->
                pdf.openPage(i).use { pagina ->
                    val escala = LADO_MAXIMO.toFloat() / max(pagina.width, pagina.height)
                    val imagem = Bitmap.createBitmap(
                        (pagina.width * escala).toInt().coerceAtLeast(1), (pagina.height * escala).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888
                    )
                    imagem.eraseColor(Color.WHITE)
                    pagina.render(imagem, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    comprimir(imagem)
                }
            }
        }

    private fun lerFoto(arquivo: File): Bitmap {
        val medida = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(arquivo.path, medida)
        if (medida.outWidth <= 0) throw IOException("Este arquivo não é uma foto nem um PDF.")
        var reducao = 1
        while (max(medida.outWidth, medida.outHeight) / (reducao * 2) >= LADO_MAXIMO) reducao *= 2
        val foto = BitmapFactory.decodeFile(arquivo.path, BitmapFactory.Options().apply { inSampleSize = reducao })
            ?: throw IOException("Não foi possível abrir a foto.")

        val giro = when (ExifInterface(arquivo.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val escala = (LADO_MAXIMO.toFloat() / max(foto.width, foto.height)).coerceAtMost(1f)
        val ajuste = Matrix().apply {
            postScale(escala, escala)
            postRotate(giro)
        }
        return Bitmap.createBitmap(foto, 0, 0, foto.width, foto.height, ajuste, true)
    }

    private fun comprimir(imagem: Bitmap): String {
        var qualidade = 80
        while (true) {
            val saida = ByteArrayOutputStream()
            imagem.compress(Bitmap.CompressFormat.JPEG, qualidade, saida)
            if (saida.size() <= BYTES_POR_PAGINA || qualidade <= 30) return Base64.encodeToString(saida.toByteArray(), Base64.NO_WRAP)
            qualidade -= 10
        }
    }
}
