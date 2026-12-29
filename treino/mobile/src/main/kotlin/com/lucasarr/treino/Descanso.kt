package com.lucasarr.treino

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue

/** Cronômetro de descanso. Um alarme do Android avisa mesmo com a tela apagada. */
object Descanso {
    var fim by mutableLongStateOf(0L)
        private set

    fun comecar(context: Context, segundos: Int) = marcar(context, agora() + segundos * 1000L)

    fun somar(context: Context, segundos: Int) = marcar(context, maxOf(fim, agora()) + segundos * 1000L)

    fun cancelar(context: Context) {
        fim = 0
        alarmes(context).cancel(aviso(context))
    }

    private fun marcar(context: Context, quando: Long) {
        fim = quando
        val alarmes = alarmes(context)
        if (Build.VERSION.SDK_INT < 31 || alarmes.canScheduleExactAlarms()) {
            alarmes.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, aviso(context))
        } else {
            alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, aviso(context))
        }
    }

    private fun alarmes(context: Context) = context.getSystemService(AlarmManager::class.java)

    private fun aviso(context: Context) = PendingIntent.getBroadcast(
        context, 1, Intent(context, FimDoDescanso::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class FimDoDescanso : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val vibrador = context.getSystemService(Vibrator::class.java)
        val alarme = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        vibrador.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500, 200, 500), -1), alarme)

        val avisos = context.getSystemService(NotificationManager::class.java)
        avisos.createNotificationChannel(NotificationChannel("descanso", "Fim do descanso", NotificationManager.IMPORTANCE_HIGH))
        val abrir = PendingIntent.getActivity(
            context, 2, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notificacao = android.app.Notification.Builder(context, "descanso")
            .setSmallIcon(R.drawable.icone)
            .setContentTitle("Descanso terminado")
            .setContentText("Hora da próxima série.")
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .setTimeoutAfter(60_000)
            .build()
        // Sem permissão de notificação, o Android ignora o aviso e fica só a vibração.
        avisos.notify(1, notificacao)
    }
}
