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
import com.lucasarr.treino.comum.R

/** Cronômetro de descanso. Um alarme do Android avisa mesmo com a tela apagada. */
object Descanso {
    var fim by mutableLongStateOf(0L)
        private set

    /** Duração total do descanso atual, para a barra de tempo. */
    var total by mutableLongStateOf(1L)
        private set

    fun comecar(context: Context, segundos: Int) = mudar(context, agora() + segundos * 1000L, segundos * 1000L)

    fun somar(context: Context, segundos: Int) {
        val novoFim = maxOf(fim, agora()) + segundos * 1000L
        if (novoFim <= agora()) cancelar(context) else mudar(context, novoFim, maxOf(total + segundos * 1000L, 1000L))
    }

    fun cancelar(context: Context) = mudar(context, 0, 1)

    private fun mudar(context: Context, quando: Long, duracao: Long) {
        aplicar(context, quando, duracao)
        Sync.enviarDescanso(context, quando, duracao)
    }

    /** Também usado quando o descanso vem do outro aparelho. */
    fun aplicar(context: Context, quando: Long, duracao: Long) {
        total = duracao
        if (quando <= agora()) {
            fim = 0
            alarmes(context).cancel(aviso(context))
        } else {
            marcar(context, quando)
        }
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

/** Vibração de fim de tempo. */
@Suppress("DEPRECATION")
fun vibrar(context: Context, padrao: LongArray = longArrayOf(0, 500, 200, 500)) {
    val alarme = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
    context.getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(padrao, -1), alarme)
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
            context, 2, context.packageManager.getLaunchIntentForPackage(context.packageName)!!,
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
