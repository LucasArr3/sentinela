package com.lucasarr.treino

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseUpdate
import com.lucasarr.treino.comum.R

/** Mantém o treino ativo no relógio e mede batimentos e calorias. */
class ServicoTreino : Service() {
    private val relogio = Handler(Looper.getMainLooper())
    private var sessaoId: String? = null
    private var somaFc = 0L
    private var amostras = 0
    private var maximo = 0
    private var voltas = 0

    private val cliente by lazy { HealthServices.getClient(this).exerciseClient }

    private val retorno = object : ExerciseUpdateCallback {
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            val fc = update.latestMetrics.getData(DataType.HEART_RATE_BPM).lastOrNull()?.value?.toInt()?.takeIf { it > 0 }
            val kcal = update.latestMetrics.getData(DataType.CALORIES_TOTAL)?.total?.toInt()
            if (fc != null) {
                somaFc += fc
                amostras++
                maximo = maxOf(maximo, fc)
            }
            val antes = Sync.aoVivo
            Sync.aoVivo = AoVivo(fc ?: antes.fc, kcal ?: antes.kcal, agora())
        }

        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) {}
        override fun onRegistered() {}
        override fun onRegistrationFailed(throwable: Throwable) {}
        override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) {}
    }

    private val ciclo = object : Runnable {
        override fun run() {
            val aberta = Regras.sessaoAberta(Repositorio.dados)
            if (aberta?.id != sessaoId) {
                guardar()
                stopSelf()
                return
            }
            val vivo = Sync.aoVivo
            if (vivo.recente) Sync.enviarAoVivo(this@ServicoTreino, vivo.fc, vivo.kcal)
            if (++voltas % 10 == 0) guardar()
            relogio.postDelayed(this, 3000)
        }
    }

    private fun guardar() {
        val id = sessaoId ?: return
        val existe = Repositorio.dados.sessoes.any { it.id == id && !it.apagada }
        if (existe && amostras > 0) Acoes.medidas(id, Sync.aoVivo.kcal, (somaFc / amostras).toInt(), maximo)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (sessaoId != null) return START_STICKY
        Repositorio.abrir(applicationContext)
        val aberta = Regras.sessaoAberta(Repositorio.dados)
        val avisos = getSystemService(NotificationManager::class.java)
        avisos.createNotificationChannel(NotificationChannel("treino", "Treino em andamento", NotificationManager.IMPORTANCE_LOW))
        val aviso = Notification.Builder(this, "treino")
            .setSmallIcon(R.drawable.icone)
            .setContentTitle("Treino em andamento")
            .setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this, 3, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
        val iniciou = runCatching {
            if (Build.VERSION.SDK_INT >= 34) startForeground(2, aviso, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
            else startForeground(2, aviso)
        }.isSuccess
        if (!iniciou || aberta == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        sessaoId = aberta.id
        Sync.aoVivo = AoVivo()
        runCatching {
            cliente.setUpdateCallback(retorno)
            cliente.startExerciseAsync(
                ExerciseConfig.builder(ExerciseType.STRENGTH_TRAINING)
                    .setDataTypes(setOf(DataType.HEART_RATE_BPM, DataType.CALORIES_TOTAL))
                    .build(),
            )
        }
        relogio.post(ciclo)
        return START_STICKY
    }

    override fun onDestroy() {
        relogio.removeCallbacks(ciclo)
        if (sessaoId != null) runCatching { cliente.endExerciseAsync() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun iniciar(context: Context) {
            val permitido = context.checkSelfPermission(android.Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
            if (permitido) runCatching { context.startForegroundService(Intent(context, ServicoTreino::class.java)) }
        }
    }
}
