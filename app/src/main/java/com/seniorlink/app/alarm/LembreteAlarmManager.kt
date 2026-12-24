package com.seniorlink.app.alarm

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import com.seniorlink.app.R
import com.seniorlink.app.data.Lembrete
import com.seniorlink.app.data.Papel
import com.seniorlink.app.data.Repeticao
import com.seniorlink.app.data.Sessao
import com.seniorlink.app.services.CompanhiaService
import com.seniorlink.app.services.iniciarMonitoramentoDeEmergencias
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar
import java.util.TimeZone
import org.json.JSONException
import org.json.JSONObject

/** Cálculo puro do próximo disparo, separado para ser testado em JVM. */
object HorarioLembrete {

    /** Converte "HH:mm" em (hora, minuto) ou null se o texto for inválido. */
    fun interpretar(horario: String): Pair<Int, Int>? {
        val partes = horario.trim().split(":")
        if (partes.size != 2) return null
        val hora = partes[0].toIntOrNull() ?: return null
        val minuto = partes[1].toIntOrNull() ?: return null
        if (hora !in 0..23 || minuto !in 0..59) return null
        return hora to minuto
    }

    /** Próxima ocorrência diária do horário, sempre estritamente depois de [agora]. */
    fun proximoDisparo(
        horario: String,
        agora: Long = System.currentTimeMillis(),
        fuso: TimeZone = TimeZone.getDefault()
    ): Long? = proximoDisparo(Lembrete(horario = horario), agora, fuso)

    /**
     * Próxima vez que o lembrete deve tocar depois de [agora], respeitando a repetição.
     * Retorna null se não houver próxima (uma vez só que já passou ou sem dia escolhido).
     */
    fun proximoDisparo(
        lembrete: Lembrete,
        agora: Long = System.currentTimeMillis(),
        fuso: TimeZone = TimeZone.getDefault()
    ): Long? {
        val (hora, minuto) = interpretar(lembrete.horario) ?: return null
        val calendario = Calendar.getInstance(fuso).apply {
            timeInMillis = agora
            set(Calendar.HOUR_OF_DAY, hora)
            set(Calendar.MINUTE, minuto)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Uma vez só pode estar marcada para bem depois; as repetições fecham em uma semana.
        val limite = if (lembrete.repeticao == Repeticao.UMA_VEZ) 366 else 8
        repeat(limite) {
            if (calendario.timeInMillis > agora && Repeticao.valeNoDia(lembrete, calendario.timeInMillis, fuso)) {
                return calendario.timeInMillis
            }
            calendario.add(Calendar.DAY_OF_YEAR, 1)
        }
        return null
    }

    fun fimDoDia(agora: Long = System.currentTimeMillis(), fuso: TimeZone = TimeZone.getDefault()): Long =
        Calendar.getInstance(fuso).apply {
            timeInMillis = agora
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
}

/** Transporte do lembrete em Intents e na cópia local usada após reiniciar o celular. */
object LembreteExtras {
    const val JSON = "LEMBRETE_JSON"
    const val IDOSO_ID = "IDOSO_ID"
    const val SONECA = "SONECA"

    fun paraJson(l: Lembrete, idosoId: String): String = JSONObject()
        .put("id", l.id).put("titulo", l.titulo).put("horario", l.horario).put("categoria", l.categoria)
        .put("repeticao", l.repeticao).put("dias", l.dias).put("data", l.data).put("falar", l.falar)
        .put("idosoId", idosoId)
        .toString()

    /** Lembrete e id do idoso, ou null se o texto estiver em um formato antigo. */
    fun deJson(texto: String?): Pair<Lembrete, String>? = try {
        val o = JSONObject(texto.orEmpty())
        Lembrete(
            id = o.getString("id"),
            titulo = o.getString("titulo"),
            horario = o.getString("horario"),
            categoria = o.optString("categoria", "Remédio"),
            repeticao = o.optString("repeticao", Repeticao.TODO_DIA),
            dias = o.optString("dias"),
            data = o.optString("data"),
            falar = o.optBoolean("falar", true)
        ) to o.optString("idosoId")
    } catch (_: JSONException) {
        null
    }
}

object LembreteScheduler {
    private const val PREFS = "seniorlink_prefs"
    private const val KEY_AGENDADOS = "lembretes_agendados"
    private const val MINUTOS_SONECA = 5

    /** Agenda a próxima ocorrência; se não houver, garante que nada fique agendado. */
    fun agendar(context: Context, lembrete: Lembrete, idosoId: String, aPartirDe: Long = System.currentTimeMillis()) {
        val disparo = HorarioLembrete.proximoDisparo(lembrete, aPartirDe)
        if (disparo == null) {
            cancelarLembrete(context, lembrete.id)
            return
        }
        programar(context, disparo, pendente(context, lembrete.id, lembrete, idosoId, soneca = false))
    }

    /** Toca de novo em 5 minutos, com um id próprio para não mexer no horário normal. */
    fun adiar(context: Context, lembrete: Lembrete, idosoId: String) {
        val disparo = System.currentTimeMillis() + MINUTOS_SONECA * 60_000L
        programar(context, disparo, pendente(context, idSoneca(lembrete.id), lembrete, idosoId, soneca = true))
    }

    private fun idSoneca(id: String) = "soneca_$id"

    private fun pendente(context: Context, chave: String, lembrete: Lembrete, idosoId: String, soneca: Boolean): PendingIntent {
        val intent = Intent(context, LembreteAlarmReceiver::class.java).apply {
            putExtra(LembreteExtras.JSON, LembreteExtras.paraJson(lembrete, idosoId))
            putExtra(LembreteExtras.SONECA, soneca)
        }
        return PendingIntent.getBroadcast(
            context, chave.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun programar(context: Context, disparo: Long, pendente: PendingIntent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, disparo, pendente)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, disparo, pendente)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, disparo, pendente)
        }
    }

    fun cancelarLembrete(context: Context, id: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(id, idSoneca(id)).forEach { chave ->
            alarmManager.cancel(
                PendingIntent.getBroadcast(
                    context, chave.hashCode(), Intent(context, LembreteAlarmReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }
    }

    /**
     * Deixa os alarmes do aparelho iguais à lista do banco: agenda a próxima ocorrência
     * de cada lembrete, cancela os apagados e guarda a lista para depois de reiniciar.
     * O que já foi feito hoje só volta a tocar na próxima data.
     */
    fun sincronizar(context: Context, idosoId: String, lembretes: List<Lembrete>) {
        if (idosoId.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val anteriores = prefs.getStringSet(KEY_AGENDADOS, emptySet()).orEmpty().mapNotNull(::idDoRegistro).toSet()

        (anteriores - lembretes.map { it.id }.toSet()).forEach { cancelarLembrete(context, it) }

        lembretes.forEach { item ->
            if (item.concluido) {
                cancelarLembrete(context, item.id)
                agendar(context, item, idosoId, aPartirDe = HorarioLembrete.fimDoDia())
            } else {
                agendar(context, item, idosoId)
            }
        }
        prefs.edit { putStringSet(KEY_AGENDADOS, lembretes.map { LembreteExtras.paraJson(it, idosoId) }.toSet()) }
    }

    /** Aceita também o formato das versões antigas, em que o id vinha antes de um separador. */
    private fun idDoRegistro(registro: String): String? =
        LembreteExtras.deJson(registro)?.first?.id ?: registro.split("\u001F").firstOrNull()

    /** Reagenda os lembretes salvos localmente (usado após reiniciar o aparelho). */
    fun reagendarSalvos(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_AGENDADOS, emptySet()).orEmpty()
            .mapNotNull { LembreteExtras.deJson(it) }
            .forEach { (lembrete, idosoId) -> agendar(context, lembrete, idosoId) }
    }

    fun cancelarTodos(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getStringSet(KEY_AGENDADOS, emptySet()).orEmpty()
            .mapNotNull(::idDoRegistro)
            .forEach { cancelarLembrete(context, it) }
        prefs.edit { remove(KEY_AGENDADOS) }
    }
}

class LembreteAlarmReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    @SuppressLint("FullScreenIntentPolicy")
    override fun onReceive(context: Context, intent: Intent) {
        val json = intent.getStringExtra(LembreteExtras.JSON)
        val (lembrete, idosoId) = LembreteExtras.deJson(json) ?: return
        val id = lembrete.id
        val titulo = lembrete.titulo
        val categoria = lembrete.categoria
        val horario = lembrete.horario

        // Já deixa a próxima ocorrência agendada (a soneca não mexe nela).
        if (!intent.getBooleanExtra(LembreteExtras.SONECA, false)) {
            LembreteScheduler.agendar(context, lembrete, idosoId)
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.FULL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
            "SeniorLink::LembreteWakeLock"
        )
        wakeLock.acquire(10_000L)

        val channelId = "seniorlink_alarmes_urgentes"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Lembretes e Remédios (Alarme)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos importantes na tela bloqueada"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 400, 800)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }

        val alarmIntent = Intent(context, AlarmeDisparoActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(LembreteExtras.JSON, json)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            id.hashCode(),
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val somAlarme = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.il_bell)
            .setContentTitle("$horario • $categoria")
            .setContentText(titulo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(titulo))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(somAlarme)
            .setVibrate(longArrayOf(0, 800, 400, 800))
            .setContentIntent(fullScreenPendingIntent)
            .setAutoCancel(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()

        notificationManager.notify(id.hashCode(), notification)
    }
}

/** Reagenda os lembretes depois que o celular é reiniciado. */
class ReagendarLembretesReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.MY_PACKAGE_REPLACED"
        ) {
            LembreteScheduler.reagendarSalvos(context)
            if (FirebaseAuth.getInstance().currentUser == null) return
            when (Sessao.papel(context)) {
                Papel.IDOSO -> CompanhiaService.iniciar(context, appAberto = false)
                Papel.RESPONSAVEL, Papel.CUIDADOR -> runCatching { iniciarMonitoramentoDeEmergencias(context) }
            }
        }
    }
}
