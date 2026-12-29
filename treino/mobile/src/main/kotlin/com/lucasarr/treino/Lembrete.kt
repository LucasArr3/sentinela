package com.lucasarr.treino

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lucasarr.treino.comum.R
import java.time.LocalDateTime
import java.time.ZoneId

/** Lembrete diário para treinar. */
object Lembrete {
    fun agendar(context: Context) {
        val alarmes = context.getSystemService(AlarmManager::class.java)
        val disparo = PendingIntent.getBroadcast(
            context, 10, Intent(context, AvisoDeTreino::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmes.cancel(disparo)
        val hora = Repositorio.dados.ajustes.lembreteHora ?: return
        var quando = LocalDateTime.now().withHour(hora).withMinute(0).withSecond(0)
        if (!quando.isAfter(LocalDateTime.now())) quando = quando.plusDays(1)
        alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), disparo)
    }
}

class AvisoDeTreino : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Repositorio.abrir(context.applicationContext)
        val d = Repositorio.dados
        Lembrete.agendar(context)
        // Depois de ligar o celular, só reagenda.
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) return
        val dias = d.sessoes.filter { !it.apagada && it.fim != null }.map { diaDe(it.inicio) }
        val plantao = d.ajustes.plantaoDia
        if (plantao != null && Escala.ehPlantao(hoje(), plantao)) return
        if (hoje() in dias || Meta.naSemana(dias, hoje()) >= d.ajustes.metaSemanal) return

        val avisos = context.getSystemService(NotificationManager::class.java)
        avisos.createNotificationChannel(NotificationChannel("lembrete", "Lembrete de treino", NotificationManager.IMPORTANCE_DEFAULT))
        val abrir = PendingIntent.getActivity(context, 11, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        avisos.notify(
            3,
            Notification.Builder(context, "lembrete")
                .setSmallIcon(R.drawable.icone)
                .setContentTitle("Dia de treino")
                .setContentText("Hoje: ${Grupos.nome(Regras.proximaLetra(d.sessoes))}.")
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .build(),
        )
    }
}
