package com.seniorlink.app.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.seniorlink.app.MainActivity
import com.seniorlink.app.R
import com.seniorlink.app.data.Esquecimento
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.data.SeniorLinkRepository
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * Avisa o responsável e o cuidador quando um lembrete passa meia hora sem confirmação.
 *
 * A conferência roda no celular de quem acompanha, então funciona mesmo que o celular do
 * idoso esteja desligado. Usa o AlarmManager porque uma espera comum para com a tela apagada.
 */
object VerificadorDeEsquecimento {
    const val TOLERANCIA_MS = 30L * 60 * 1000
    private const val TENTAR_DE_NOVO_MS = 10L * 60 * 1000

    /** Horário do lembrete que será conferido em seguida (a conferência é [TOLERANCIA_MS] depois). */
    fun proximoHorario(lembrete: Lembrete, agora: Long = System.currentTimeMillis(), fuso: TimeZone = TimeZone.getDefault()): Long? {
        val desde = if (lembrete.concluido) HorarioLembrete.fimDoDia(agora, fuso) else maxOf(agora - TOLERANCIA_MS, lembrete.alteradoEm)
        return HorarioLembrete.proximoDisparo(lembrete, desde, fuso)
    }

    /** [lembrete] vem direto do banco: o "feito" só vale se for do dia do horário conferido. */
    fun foiEsquecido(lembrete: Lembrete, horario: Long, fuso: TimeZone = TimeZone.getDefault()): Boolean =
        !(lembrete.concluido && lembrete.concluidoEm == Repeticao.formatarDia(horario, fuso)) && lembrete.alteradoEm <= horario

    fun agendar(context: Context, idosoId: String, nome: String, lembrete: Lembrete) {
        val horario = proximoHorario(lembrete)
        if (horario == null) {
            alarmes(context).cancel(pendente(context, idosoId, nome, lembrete.id, 0L))
        } else {
            programar(context, horario + TOLERANCIA_MS, pendente(context, idosoId, nome, lembrete.id, horario))
        }
    }

    internal fun tentarDepois(context: Context, idosoId: String, nome: String, lembreteId: String, horario: Long) =
        programar(context, System.currentTimeMillis() + TENTAR_DE_NOVO_MS, pendente(context, idosoId, nome, lembreteId, horario))

    private fun alarmes(context: Context) = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun programar(context: Context, quando: Long, pendente: PendingIntent) =
        alarmes(context).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, pendente)

    private fun pendente(context: Context, idosoId: String, nome: String, lembreteId: String, horario: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context, "verificar_$lembreteId".hashCode(),
            Intent(context, EsquecimentoReceiver::class.java)
                .putExtra("IDOSO_ID", idosoId).putExtra("NOME", nome).putExtra("LEMBRETE_ID", lembreteId).putExtra("HORARIO", horario),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}

class EsquecimentoReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val idosoId = intent.getStringExtra("IDOSO_ID").orEmpty()
        val nome = intent.getStringExtra("NOME").orEmpty()
        val lembreteId = intent.getStringExtra("LEMBRETE_ID").orEmpty()
        val horario = intent.getLongExtra("HORARIO", 0L)
        if (idosoId.isBlank() || lembreteId.isBlank() || horario == 0L || FirebaseAuth.getInstance().currentUser == null) return

        val espera = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repositorio = SeniorLinkRepository()
                val lembrete = withTimeout(7_000) { repositorio.lerLembrete(idosoId, lembreteId) } ?: return@launch
                if (VerificadorDeEsquecimento.foiEsquecido(lembrete, horario)) {
                    avisar(context, nome, lembrete, horario)
                    // Sem esperar a confirmação: a gravação segue pela conexão já aberta.
                    launch {
                        runCatching {
                            repositorio.registrarEsquecimento(
                                idosoId,
                                Esquecimento(
                                    id = "${lembreteId}_${Repeticao.formatarDia(horario)}", tipo = lembrete.categoria,
                                    texto = "${lembrete.titulo}, das ${lembrete.horario}", em = horario, automatico = true
                                )
                            )
                        }
                    }
                }
                val hoje = Repeticao.formatarDia(System.currentTimeMillis())
                VerificadorDeEsquecimento.agendar(
                    context, idosoId, nome, lembrete.copy(concluido = lembrete.concluido && lembrete.concluidoEm == hoje)
                )
            } catch (e: Exception) {
                // Acesso removido: para de conferir. Sem internet: tenta de novo em alguns minutos.
                val semAcesso = e.message?.contains("Permission denied", ignoreCase = true) == true
                val aindaVale = System.currentTimeMillis() - horario < 6 * 60 * 60 * 1000L
                if (!semAcesso && aindaVale) VerificadorDeEsquecimento.tentarDepois(context, idosoId, nome, lembreteId, horario)
            } finally {
                espera.finish()
            }
        }
    }

    private fun avisar(context: Context, nome: String, lembrete: Lembrete, horario: Long) {
        AvisosDaFamilia.mostrar(
            context, "esquecido_${lembrete.id}_$horario".hashCode(),
            "${nome.substringBefore(" ")} ainda não confirmou: ${lembrete.titulo}",
            "Era às ${lembrete.horario}. Vale ligar para conferir."
        )
    }
}

/** Avisos de rotina para quem acompanha, com menos urgência que um pedido de ajuda. */
object AvisosDaFamilia {
    private const val CANAL = "canal_avisos_da_rotina"

    fun mostrar(context: Context, id: Int, titulo: String, texto: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CANAL, "Avisos da rotina", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Lembretes sem confirmação e saída da área combinada" }
            )
        }
        val abrir = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        manager.notify(
            id,
            NotificationCompat.Builder(context, CANAL)
                .setSmallIcon(R.drawable.il_bell).setContentTitle(titulo).setContentText(texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
                .setPriority(NotificationCompat.PRIORITY_HIGH).setContentIntent(abrir).setAutoCancel(true)
                .build()
        )
    }
}
