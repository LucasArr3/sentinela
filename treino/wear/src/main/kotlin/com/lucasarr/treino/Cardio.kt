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
import android.os.IBinder
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseUpdate
import com.lucasarr.treino.comum.R
import kotlinx.coroutines.delay

/** Cardio em andamento. Fica guardado no relógio para não se perder se o app fechar. */
object CardioEmAndamento {
    var tipo by mutableStateOf<String?>(null)
        private set
    var inicio = 0L
        private set
    var fc by mutableStateOf<Int?>(null)
    var kcal by mutableStateOf<Int?>(null)
    var metros by mutableStateOf<Double?>(null)
    var somaFc = 0L
    var amostras = 0
    private var carregado = false

    private fun guardado(context: Context) = context.getSharedPreferences("cardio", Context.MODE_PRIVATE)

    fun carregar(context: Context) {
        if (carregado) return
        carregado = true
        val p = guardado(context)
        inicio = p.getLong("inicio", 0)
        tipo = p.getString("tipo", null)
    }

    private fun zerar() {
        fc = null
        kcal = null
        metros = null
        somaFc = 0
        amostras = 0
    }

    fun comecar(context: Context, novoTipo: String) {
        zerar()
        inicio = agora()
        tipo = novoTipo
        guardado(context).edit().putString("tipo", novoTipo).putLong("inicio", inicio).apply()
        ServicoCardio.iniciar(context)
    }

    /** Termina e, se `salvar`, registra no histórico (que vai para o celular). */
    fun terminar(context: Context, salvar: Boolean) {
        val atual = tipo ?: return
        val minutos = ((agora() - inicio + 30_000) / 60_000).toInt()
        if (salvar && minutos > 0) {
            val km = metros?.takeIf { it >= 10 }?.let { Math.round(it / 10) / 100.0 }
            val media = if (amostras > 0) (somaFc / amostras).toInt() else null
            Acoes.registrarCardio(atual, minutos, km, kcal, media)
        }
        tipo = null
        zerar()
        guardado(context).edit().clear().apply()
        context.stopService(Intent(context, ServicoCardio::class.java))
    }
}

/** Mede batimentos, calorias e distância enquanto o cardio está ativo. */
class ServicoCardio : Service() {
    private var medindo = false
    private val cliente by lazy { HealthServices.getClient(this).exerciseClient }

    private val retorno = object : ExerciseUpdateCallback {
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            val c = CardioEmAndamento
            update.latestMetrics.getData(DataType.HEART_RATE_BPM).lastOrNull()?.value?.toInt()?.takeIf { it > 0 }?.let {
                c.fc = it
                c.somaFc += it
                c.amostras++
            }
            update.latestMetrics.getData(DataType.CALORIES_TOTAL)?.total?.let { c.kcal = it.toInt() }
            update.latestMetrics.getData(DataType.DISTANCE_TOTAL)?.total?.let { c.metros = it }
        }

        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) {}
        override fun onRegistered() {}
        override fun onRegistrationFailed(throwable: Throwable) {}
        override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) {}
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (medindo) return START_STICKY
        CardioEmAndamento.carregar(this)
        val tipo = CardioEmAndamento.tipo
        val avisos = getSystemService(NotificationManager::class.java)
        avisos.createNotificationChannel(NotificationChannel("treino", "Treino em andamento", NotificationManager.IMPORTANCE_LOW))
        val aviso = Notification.Builder(this, "treino")
            .setSmallIcon(R.drawable.icone)
            .setContentTitle("Cardio em andamento")
            .setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this, 4, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            .build()
        val iniciou = runCatching {
            if (Build.VERSION.SDK_INT >= 34) startForeground(3, aviso, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
            else startForeground(3, aviso)
        }.isSuccess
        if (!iniciou || tipo == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        medindo = true
        runCatching {
            cliente.setUpdateCallback(retorno)
            cliente.startExerciseAsync(
                ExerciseConfig.builder(if (tipo == CAMINHADA) ExerciseType.WALKING else ExerciseType.RUNNING)
                    .setDataTypes(setOf(DataType.HEART_RATE_BPM, DataType.CALORIES_TOTAL, DataType.DISTANCE_TOTAL))
                    .build(),
            )
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (medindo) runCatching { cliente.endExerciseAsync() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun iniciar(context: Context) {
            val permitido = context.checkSelfPermission(android.Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
            if (permitido) runCatching { context.startForegroundService(Intent(context, ServicoCardio::class.java)) }
        }
    }
}

const val CORRIDA = "Corrida leve"
const val CAMINHADA = "Caminhada"

private val apagado = Color(0xFF9AA0AC)

@Composable
fun EscolherCardio(voltar: () -> Unit) {
    val context = LocalContext.current
    Lista {
        titulo("Cardio")
        item { Cartao(CORRIDA) { CardioEmAndamento.comecar(context, CORRIDA) } }
        item { Cartao(CAMINHADA) { CardioEmAndamento.comecar(context, CAMINHADA) } }
        item { Pilula("Voltar", aoTocar = voltar) }
    }
}

@Composable
fun TelaCardio() {
    val context = LocalContext.current
    var relogio by remember { mutableLongStateOf(agora()) }
    var terminando by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        ServicoCardio.iniciar(context)
        while (true) {
            relogio = agora()
            delay(500)
        }
    }
    BackHandler(enabled = terminando) { terminando = false }
    val c = CardioEmAndamento
    val segundos = (relogio - c.inicio) / 1000
    if (terminando) {
        Centro {
            Text("Terminar o cardio?", color = Color.White, fontSize = 15.sp)
            Pilula("Salvar", Modifier.fillMaxWidth(0.7f).padding(top = 6.dp), Color(Repositorio.dados.ajustes.cor.destaque)) {
                c.terminar(context, salvar = true)
            }
            Pilula("Descartar", Modifier.fillMaxWidth(0.7f)) { c.terminar(context, salvar = false) }
            Pilula("Continuar", Modifier.fillMaxWidth(0.7f)) { terminando = false }
            if (segundos < 30) Text("Menos de 1 minuto não é salvo.", color = apagado, fontSize = 10.sp)
        }
        return
    }
    Centro {
        Text(c.tipo ?: "", color = apagado, fontSize = 12.sp)
        Text("%d:%02d".format(segundos / 60, segundos % 60), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("♥ ${c.fc ?: "—"}", color = apagado, fontSize = 13.sp)
            Text("${c.kcal ?: "—"} kcal", color = apagado, fontSize = 13.sp)
        }
        Text(c.metros?.let { "${numero(Math.round(it / 10) / 100.0)} km" } ?: "— km", color = apagado, fontSize = 13.sp)
        Pilula("Terminar", Modifier.fillMaxWidth(0.65f).padding(top = 6.dp), Color(Repositorio.dados.ajustes.cor.destaque)) { terminando = true }
    }
}
