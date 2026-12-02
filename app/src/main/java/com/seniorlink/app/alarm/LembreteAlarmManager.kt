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
import java.util.Calendar
import java.util.TimeZone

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
    ): Long? {
        val (hora, minuto) = interpretar(horario) ?: return null
        val calendario = Calendar.getInstance(fuso).apply {
            timeInMillis = agora
            set(Calendar.HOUR_OF_DAY, hora)
            set(Calendar.MINUTE, minuto)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= agora) add(Calendar.DAY_OF_YEAR, 1)
        }
        return calendario.timeInMillis
    }
}

object LembreteScheduler {
    private const val PREFS = "seniorlink_prefs"
    private const val KEY_AGENDADOS = "lembretes_agendados"
    private const val SEPARADOR = "\u001F"

    fun agendarLembrete(
        context: Context,
        id: String,
        titulo: String,
        horario: String,
        categoria: String,
        idosoId: String,
        repetirDiariamente: Boolean = true
    ) {
        val disparo = HorarioLembrete.proximoDisparo(horario) ?: return

        val intent = Intent(context, LembreteAlarmReceiver::class.java).apply {
            putExtra("ID", id)
            putExtra("TITULO", titulo)
            putExtra("CATEGORIA", categoria)
            putExtra("HORARIO", horario)
            putExtra("IDOSO_ID", idosoId)
            putExtra("REPETIR", repetirDiariamente)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, disparo, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, disparo, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, disparo, pendingIntent)
        }
    }

    fun cancelarLembrete(context: Context, id: String) {
        val intent = Intent(context, LembreteAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }

    /**
     * Deixa os alarmes do aparelho iguais à lista do banco: agenda todos os
     * lembretes (são diários), cancela os que foram apagados e guarda a lista
     * para reagendar depois que o celular reiniciar.
     */
    fun sincronizar(context: Context, idosoId: String, lembretes: List<Lembrete>) {
        if (idosoId.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        val anteriores = prefs.getStringSet(KEY_AGENDADOS, emptySet()).orEmpty()
            .mapNotNull { it.split(SEPARADOR).firstOrNull() }
            .toSet()
        val atuais = lembretes.map { it.id }.toSet()

        (anteriores - atuais).forEach { cancelarLembrete(context, it) }

        lembretes.forEach { item ->
            agendarLembrete(context, item.id, item.titulo, item.horario, item.categoria, idosoId)
        }

        val registros = lembretes.map {
            listOf(it.id, it.titulo, it.horario, it.categoria, idosoId).joinToString(SEPARADOR)
        }.toSet()
        prefs.edit { putStringSet(KEY_AGENDADOS, registros) }
    }

    /** Reagenda os lembretes salvos localmente (usado após reiniciar o aparelho). */
    fun reagendarSalvos(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getStringSet(KEY_AGENDADOS, emptySet()).orEmpty().forEach { registro ->
            val campos = registro.split(SEPARADOR)
            if (campos.size == 5) {
                agendarLembrete(context, campos[0], campos[1], campos[2], campos[3], campos[4])
            }
        }
    }

    fun cancelarTodos(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getStringSet(KEY_AGENDADOS, emptySet()).orEmpty()
            .mapNotNull { it.split(SEPARADOR).firstOrNull() }
            .forEach { cancelarLembrete(context, it) }
        prefs.edit { remove(KEY_AGENDADOS) }
    }
}

class LembreteAlarmReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    @SuppressLint("FullScreenIntentPolicy")
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("ID") ?: ""
        val titulo = intent.getStringExtra("TITULO") ?: "Hora do seu compromisso!"
        val categoria = intent.getStringExtra("CATEGORIA") ?: "Lembrete"
        val horario = intent.getStringExtra("HORARIO") ?: ""
        val idosoId = intent.getStringExtra("IDOSO_ID") ?: ""
        val repetir = intent.getBooleanExtra("REPETIR", true)

        // Lembretes são diários: já deixa o disparo de amanhã agendado (soneca não repete).
        if (id.isNotBlank() && repetir) {
            LembreteScheduler.agendarLembrete(context, id, titulo, horario, categoria, idosoId)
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
            putExtra("ID", id)
            putExtra("TITULO", titulo)
            putExtra("CATEGORIA", categoria)
            putExtra("HORARIO", horario)
            putExtra("IDOSO_ID", idosoId)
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
            .setSmallIcon(R.drawable.ic_lembretes)
            .setContentTitle("⏰ $categoria • $horario")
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
        }
    }
}
