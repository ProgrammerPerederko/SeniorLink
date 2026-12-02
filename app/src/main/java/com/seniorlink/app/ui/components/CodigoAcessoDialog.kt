package com.seniorlink.app.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seniorlink.app.data.CodigoAcesso

private val Azul = Color(0xFF06466B)
private val Verde = Color(0xFF159C8C)
private val FundoCodigo = Color(0xFFEAF4FC)
private val TextoSuave = Color(0xFF52677A)

/**
 * Mostra um código de acesso recém-gerado, com opções de copiar e compartilhar.
 */
@Composable
fun CodigoAcessoDialog(
    titulo: String,
    instrucao: String,
    codigo: String,
    onFechar: () -> Unit
) {
    val context = LocalContext.current
    val codigoFormatado = CodigoAcesso.formatar(codigo)

    AlertDialog(
        onDismissRequest = onFechar,
        containerColor = Color.White,
        title = {
            Text(titulo, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Azul)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(instrucao, fontSize = 15.sp, color = TextoSuave, lineHeight = 21.sp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FundoCodigo, RoundedCornerShape(16.dp))
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = codigoFormatado,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = Azul,
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    "Vale por 48 horas e só pode ser usado uma vez.",
                    fontSize = 12.sp,
                    color = TextoSuave
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { copiar(context, codigoFormatado) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Copiar", color = Azul) }

                    OutlinedButton(
                        onClick = { compartilhar(context, codigoFormatado) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Enviar", color = Azul) }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = onFechar,
                colors = ButtonDefaults.buttonColors(containerColor = Verde)
            ) { Text("Concluir", color = Color.White, fontWeight = FontWeight.Bold) }
        }
    )
}

private fun copiar(context: Context, texto: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Código SeniorLink", texto))
    Toast.makeText(context, "Código copiado.", Toast.LENGTH_SHORT).show()
}

private fun compartilhar(context: Context, texto: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "Seu código de acesso ao SeniorLink: $texto")
    }
    context.startActivity(Intent.createChooser(intent, "Enviar código"))
}
