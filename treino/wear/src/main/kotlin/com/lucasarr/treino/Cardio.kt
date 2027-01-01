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
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseTrackedStatus
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseUpdate
import androidx.health.services.client.data.LocationAvailability
import com.lucasarr.treino.comum.R

const val CORRIDA = Atividades.CORRIDA
const val CAMINHADA = Atividades.CAMINHADA
const val BICICLETA = Atividades.BICICLETA
const val ESTEIRA = Atividades.ESTEIRA

fun Context.permitido(permissao: String) = checkSelfPermission(permissao) == PackageManager.PERMISSION_GRANTED

/** Cardio em andamento. Fica guardado no relógio para não se perder se o app fechar. */
object CardioEmAndamento {
    /** Falso enquanto o relógio ainda procura os satélites. */
    var gpsPronto by mutableStateOf(true)
    var tipo by mutableStateOf<String?>(null)
        private set
    var inicio = 0L
        private set
    var pausadoDesde by mutableStateOf(0L)
        private set
    private var parado = 0L

    /** Começou sozinho e ainda não durou o bastante para avisar. */
    var provisorio by mutableStateOf(false)
        private set
    var automatico = false
        private set

    /** Começou sozinho e a pessoa ainda não respondeu se quer mesmo gravar. */
    var perguntando by mutableStateOf(false)
        private set
    val caminho = androidx.compose.runtime.mutableStateListOf<Rota.Ponto>()
    var intervalo by mutableStateOf<Intervalo?>(null)
        private set
    val marcas = androidx.compose.runtime.mutableStateListOf<Int>()
    var fc by mutableStateOf<Int?>(null)
    var fcMax by mutableStateOf<Int?>(null)
    var passos by mutableStateOf<Long?>(null)
    var cadencia by mutableStateOf<Int?>(null)
    val fcMedia: Int? get() = if (amostras > 0) (somaFc / amostras).toInt() else null
    var kcal by mutableStateOf<Int?>(null)
    var metros by mutableStateOf<Double?>(null)
    var parciais by mutableStateOf<List<Int>>(emptyList())
        private set
    private var somaFc = 0L
    private var amostras = 0
    private var carregado = false

    private fun guardado(context: Context) = context.getSharedPreferences("cardio", Context.MODE_PRIVATE)

    fun carregar(context: Context) {
        if (carregado) return
        carregado = true
        val p = guardado(context)
        inicio = p.getLong("inicio", 0)
        pausadoDesde = p.getLong("pausadoDesde", 0)
        parado = p.getLong("parado", 0)
        provisorio = p.getBoolean("provisorio", false)
        automatico = p.getBoolean("automatico", false)
        perguntando = p.getBoolean("perguntando", false)
        caminho.clear()
        caminho += Rota.decodificar(p.getString("rota", "") ?: "")
        parciais = (p.getString("parciais", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }
        metros = p.getFloat("metros", -1f).takeIf { it >= 0 }?.toDouble()
        intervalo = p.getString("intervalo", null)?.split(";")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.size == 5 }
            ?.let { Intervalo(it[0] == 1, it[1], it[2], it[3], it[4]) }
        marcas.clear()
        marcas += (p.getString("marcas", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }
        tipo = p.getString("tipo", null)
    }

    private fun guardar(context: Context) {
        guardado(context).edit()
            .putString("tipo", tipo).putLong("inicio", inicio).putLong("pausadoDesde", pausadoDesde).putLong("parado", parado)
            .putBoolean("provisorio", provisorio).putBoolean("automatico", automatico).putBoolean("perguntando", perguntando)
            .putString("rota", Rota.codificar(caminho)).putString("parciais", parciais.joinToString(","))
            .putFloat("metros", metros?.toFloat() ?: -1f)
            .putString("intervalo", intervalo?.let { "${if (it.porDistancia) 1 else 0};${it.segundos};${it.metros};${it.descanso};${it.series}" })
            .putString("marcas", marcas.joinToString(","))
            .apply()
    }

    fun segundos(ate: Long = agora()): Int = (((if (pausadoDesde > 0) pausadoDesde else ate) - inicio - parado) / 1000).toInt().coerceAtLeast(0)

    private fun zerar() {
        fc = null
        fcMax = null
        passos = null
        cadencia = null
        kcal = null
        metros = null
        parciais = emptyList()
        caminho.clear()
        somaFc = 0
        amostras = 0
        pausadoDesde = 0
        parado = 0
        provisorio = false
        automatico = false
        perguntando = false
        gpsPronto = true
        intervalo = null
        marcas.clear()
    }

    fun preparar(context: Context, novoTipo: String, sozinho: Boolean) {
        zerar()
        inicio = agora()
        automatico = sozinho
        provisorio = sozinho
        tipo = novoTipo
        guardar(context)
    }

    fun comecar(context: Context, novoTipo: String, series: Intervalo? = null) {
        preparar(context, novoTipo, sozinho = false)
        intervalo = series
        guardar(context)
        ServicoCardio.iniciar(context)
    }

    fun confirmar(context: Context) {
        provisorio = false
        perguntando = true
        guardar(context)
    }

    fun aceitar(context: Context) {
        perguntando = false
        guardar(context)
    }

    fun medirFc(valor: Int) {
        fc = valor
        if (valor > (fcMax ?: 0)) fcMax = valor
        somaFc += valor
        amostras++
    }

    fun medirDistancia(context: Context, total: Double) {
        metros = total
        // Fecha os quilômetros completados desde a última medida.
        while (total >= (parciais.size + 1) * 1000) {
            parciais = parciais + (segundos() - parciais.sum())
            // Um toque duplo no pulso a cada quilômetro.
            context.getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 150, 250), -1))
        }
        guardar(context)
    }

    fun medirPonto(lat: Double, lon: Double) {
        gpsPronto = true
        if (pausadoDesde == 0L) caminho += Rota.Ponto(lat, lon)
        // Evita crescer sem fim em passeios muito longos.
        if (caminho.size > 4000) Rota.simplificar(caminho, 2000).let { caminho.clear(); caminho += it }
    }

    /** Terminou uma série por distância (o painel do aparelho é quem mede). */
    fun marcar(context: Context) {
        marcas += segundos()
        guardar(context)
    }

    fun pausar(context: Context) {
        if (pausadoDesde > 0) return
        pausadoDesde = agora()
        guardar(context)
        ServicoCardio.mandar(context, ServicoCardio.PAUSAR)
    }

    fun continuar(context: Context) {
        if (pausadoDesde == 0L) return
        parado += agora() - pausadoDesde
        pausadoDesde = 0
        guardar(context)
        ServicoCardio.mandar(context, ServicoCardio.CONTINUAR)
    }

    /** Conta ao celular como está o cardio. */
    fun avisarCelular(context: Context) {
        val atual = tipo ?: return
        if (provisorio || perguntando) return
        Sync.enviarCardio(context, atual, segundos(), metros ?: 0.0, pausadoDesde > 0, fc)
    }

    /** Termina e, se `salvar`, registra no histórico (que vai para o celular). */
    fun terminar(context: Context, salvar: Boolean, ate: Long = agora()) {
        val atual = tipo ?: return
        val tempo = segundos(ate)
        val minutos = (tempo + 30) / 60
        var salvo = ""
        if (salvar && minutos > 0) {
            // No remo em séries por distância, o total é o das séries feitas.
            val dasSeries = intervalo?.takeIf { it.porDistancia }?.let { (marcas.size * it.metros).toDouble() }
            val km = (dasSeries ?: metros)?.takeIf { it >= 10 }?.let { Math.round(it / 10) / 100.0 }
            val media = fcMedia
            val rota = if (caminho.size > 1) Rota.codificar(Rota.simplificar(caminho)) else ""
            Acoes.registrarCardio(atual, minutos, km, kcal, media, tempo, rota, parciais)
            salvo = Repositorio.dados.cardios.lastOrNull()?.id.orEmpty()
        }
        Sync.enviarFimDoCardio(context, salvo)
        tipo = null
        zerar()
        guardado(context).edit().clear().apply()
        context.stopService(Intent(context, ServicoCardio::class.java))
    }
}

fun LocationAvailability.temSinal() =
    this == LocationAvailability.ACQUIRED_TETHERED || this == LocationAvailability.ACQUIRED_UNTETHERED

fun formaDe(tipo: String) = when (tipo) {
    CAMINHADA -> ExerciseType.WALKING
    BICICLETA -> ExerciseType.BIKING
    ESTEIRA -> ExerciseType.RUNNING_TREADMILL
    Atividades.ELIPTICO -> ExerciseType.ELLIPTICAL
    Atividades.ESCADA -> ExerciseType.STAIR_CLIMBING
    Atividades.REMO -> ExerciseType.ROWING_MACHINE
    else -> ExerciseType.RUNNING
}

/** Mede batimentos, calorias, distância e o caminho enquanto o cardio está ativo. */
class ServicoCardio : Service() {
    private var medindo = false
    private val cliente by lazy { HealthServices.getClient(this).exerciseClient }
    private val depois = Handler(Looper.getMainLooper())
    private var paradoEm = 0L
    private var inatividade = Inatividade()
    private var fase: Triple<Int, Boolean, Boolean>? = null
    private var trava: android.os.PowerManager.WakeLock? = null

    private val seguirSeries = object : Runnable {
        override fun run() {
            val c = CardioEmAndamento
            val series = c.intervalo ?: return
            val m = Intervalos.momento(series, c.segundos(), c.marcas)
            val nova = Triple(m.serie, m.descansando, m.fim)
            if (fase != null && fase != nova) vibrar()
            fase = nova
            if (!m.fim) depois.postDelayed(this, 500)
        }
    }

    /** Cardio esquecido ligado: vibra e oferece encerrar contando só até o último movimento. */
    private fun perguntar() {
        vibrar()
        avisos().notify(
            AVISO_PARADO,
            Notification.Builder(this, "cardio-auto").setSmallIcon(R.drawable.icone)
                .setContentTitle("Ainda está no cardio?")
                .setContentText(if (Atividades.semMedida(CardioEmAndamento.tipo)) "Gravando há uma hora." else "Sem movimento há 10 minutos.")
                .setContentIntent(PendingIntent.getActivity(this, 4, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .addAction(acao("Encerrar e salvar", ENCERRAR, 7)).build(),
        )
    }

    // A cada 2 segundos o celular recebe tempo, distância e batimentos.
    private val contar = object : Runnable {
        override fun run() {
            if (CardioEmAndamento.tipo == null) return
            CardioEmAndamento.avisarCelular(this@ServicoCardio)
            val c = CardioEmAndamento
            if (!c.provisorio && inatividade.medir((c.metros ?: 0.0) + (c.passos ?: 0), agora())) perguntar()
            depois.postDelayed(this, 2000)
        }
    }

    private val confirmar = Runnable {
        CardioEmAndamento.confirmar(this)
        vibrar()
        avisos().notify(AVISO, aviso())
    }
    private val encerrar = Runnable { CardioEmAndamento.terminar(this, salvar = true, ate = paradoEm) }

    private val retorno = object : ExerciseUpdateCallback {
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            val c = CardioEmAndamento
            update.latestMetrics.getData(DataType.HEART_RATE_BPM).lastOrNull()?.value?.toInt()?.takeIf { it > 0 }?.let { c.medirFc(it) }
            update.latestMetrics.getData(DataType.CALORIES_TOTAL)?.total?.let { c.kcal = it.toInt() }
            update.latestMetrics.getData(DataType.STEPS_TOTAL)?.total?.let { c.passos = it }
            update.latestMetrics.getData(DataType.STEPS_PER_MINUTE).lastOrNull()?.value?.let { c.cadencia = it.toInt() }
            update.latestMetrics.getData(DataType.LOCATION).forEach { c.medirPonto(it.value.latitude, it.value.longitude) }
            update.latestMetrics.getData(DataType.DISTANCE_TOTAL)?.total?.let { c.medirDistancia(this@ServicoCardio, it) }
        }

        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) {}
        override fun onRegistered() {}
        override fun onRegistrationFailed(throwable: Throwable) {}
        override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) {
            if (availability is LocationAvailability) CardioEmAndamento.gpsPronto = availability.temSinal()
        }
    }

    private fun avisos() = getSystemService(NotificationManager::class.java)

    private fun acao(texto: String, comando: String, codigo: Int) = Notification.Action.Builder(
        null,
        texto,
        PendingIntent.getForegroundService(this, codigo, Intent(this, ServicoCardio::class.java).setAction(comando), PendingIntent.FLAG_IMMUTABLE),
    ).build()

    private fun aviso(): Notification {
        val c = CardioEmAndamento
        val gravandoSozinho = c.automatico && !c.provisorio
        // O aviso que aparece na tela e vibra usa um canal mais alto que o silencioso.
        val canal = if (gravandoSozinho) "cardio-auto" else "treino"
        val construtor = Notification.Builder(this, canal)
            .setSmallIcon(R.drawable.icone)
            .setContentTitle(
                when {
                    c.provisorio -> "Percebendo o movimento"
                    gravandoSozinho -> "Gravando: ${c.tipo}"
                    else -> "Cardio em andamento"
                },
            )
            .setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this, 4, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        if (gravandoSozinho) construtor.addAction(acao("Cancelar", CANCELAR, 5)).addAction(acao("Parar e salvar", PARAR, 6))
        return construtor.build()
    }

    private fun vibrar() {
        val v = getSystemService(Vibrator::class.java)
        v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 350, 150, 350), -1))
    }

    private fun primeiroPlano(): Boolean {
        avisos().createNotificationChannel(NotificationChannel("treino", "Treino em andamento", NotificationManager.IMPORTANCE_LOW))
        avisos().createNotificationChannel(NotificationChannel("cardio-auto", "Cardio que começou sozinho", NotificationManager.IMPORTANCE_HIGH))
        val aviso = aviso()
        if (Build.VERSION.SDK_INT < 34) return runCatching { startForeground(AVISO, aviso) }.isSuccess
        val saude = ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
        val comGps = saude or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        // Sem a permissão de localização o tempo todo, o sistema recusa o GPS vindo de segundo plano.
        return runCatching { startForeground(AVISO, aviso, comGps) }.isSuccess || runCatching { startForeground(AVISO, aviso, saude) }.isSuccess
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val c = CardioEmAndamento
        c.carregar(this)
        val comando = intent?.action
        val percebido = intent?.getStringExtra(TIPO)
        if (comando == MOVIMENTO && c.tipo == null && percebido != null) c.preparar(this, percebido, sozinho = true)
        if (!primeiroPlano() || c.tipo == null) {
            if (!medindo) stopSelf()
            return START_NOT_STICKY
        }
        when (comando) {
            CANCELAR -> {
                c.terminar(this, salvar = false)
                return START_NOT_STICKY
            }
            ENCERRAR -> {
                val semMedida = Atividades.semMedida(c.tipo)
                c.terminar(this, salvar = true, ate = inatividade.ultimoAvanco.takeIf { it > 0 && !semMedida } ?: agora())
                return START_NOT_STICKY
            }
            PARAR -> {
                c.terminar(this, salvar = true)
                return START_NOT_STICKY
            }
            PAUSAR -> if (medindo) runCatching { cliente.pauseExerciseAsync() }
            CONTINUAR -> if (medindo) runCatching { cliente.resumeExerciseAsync() }
            MOVIMENTO -> depois.removeCallbacks(encerrar)
            PAROU -> if (c.automatico) {
                // Parou antes de completar o mínimo: não era um treino.
                if (c.provisorio) {
                    c.terminar(this, salvar = false)
                    return START_NOT_STICKY
                }
                paradoEm = agora()
                depois.removeCallbacks(encerrar)
                depois.postDelayed(encerrar, ESPERA_PARADO)
            }
        }
        if (!medindo) {
            medindo = true
            inatividade = if (Atividades.semMedida(c.tipo)) Inatividade(60 * 60_000L) else Inatividade()
            avisos().createNotificationChannel(NotificationChannel("cardio-auto", "Cardio que começou sozinho", NotificationManager.IMPORTANCE_HIGH))
            val app = applicationContext
            Sync.aoComandoCardio = { comando ->
                when (comando) {
                    "pausar" -> CardioEmAndamento.pausar(app)
                    "continuar" -> CardioEmAndamento.continuar(app)
                    "concluir" -> CardioEmAndamento.terminar(app, salvar = true)
                    "descartar" -> CardioEmAndamento.terminar(app, salvar = false)
                }
                CardioEmAndamento.avisarCelular(app)
            }
            depois.post(contar)
            fase = null
            if (c.intervalo != null) {
                trava = travaDeSeries(this).apply { acquire(2 * 60 * 60_000L) }
                depois.post(seguirSeries)
            }
            // Abre o app no celular para acompanhar.
            if (!c.provisorio) Sync.abrirNoOutro(app)
            if (c.provisorio) depois.postDelayed(confirmar, (minimo(c.tipo) - c.segundos() * 1000L).coerceAtLeast(0))
            medir()
        }
        return START_STICKY
    }

    private fun minimo(tipo: String?) = when (tipo) {
        CORRIDA -> 60_000L
        BICICLETA -> 120_000L
        else -> 180_000L
    }

    private fun medir() {
        val tipo = CardioEmAndamento.tipo ?: return
        val gps = !Atividades.semGps(tipo) && permitido(android.Manifest.permission.ACCESS_FINE_LOCATION)
        // Elíptico e escada não medem distância nem passos: pedir o que o relógio não dá impede a gravação.
        val parado = Atividades.semMedida(tipo)
        val dados = mutableSetOf<DataType<*, *>>(DataType.HEART_RATE_BPM, DataType.CALORIES_TOTAL)
        if (!parado) dados += DataType.DISTANCE_TOTAL
        if (gps) dados += DataType.LOCATION
        if (tipo != BICICLETA && !parado) {
            dados += DataType.STEPS_TOTAL
            dados += DataType.STEPS_PER_MINUTE
        }
        val forma = formaDe(tipo)
        runCatching {
            val atual = cliente.getCurrentExerciseInfoAsync()
            atual.addListener({
                runCatching {
                    // Não derruba a gravação que outro app (como o Samsung Health) já esteja fazendo.
                    if (CardioEmAndamento.automatico && atual.get().exerciseTrackedStatus == ExerciseTrackedStatus.OTHER_APP_IN_PROGRESS) {
                        CardioEmAndamento.terminar(this, salvar = false)
                        return@runCatching
                    }
                    cliente.setUpdateCallback(retorno)
                    cliente.startExerciseAsync(ExerciseConfig.builder(forma).setDataTypes(dados).setIsGpsEnabled(gps).build())
                }
            }, mainExecutor)
        }
    }

    override fun onDestroy() {
        depois.removeCallbacks(contar)
        avisos().cancel(AVISO_PARADO)
        depois.removeCallbacksAndMessages(null)
        trava?.takeIf { it.isHeld }?.release()
        if (medindo) runCatching { cliente.endExerciseAsync() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val MOVIMENTO = "movimento"
        const val PAROU = "parou"
        const val PAUSAR = "pausar"
        const val CONTINUAR = "continuar"
        const val CANCELAR = "cancelar"
        const val PARAR = "parar"
        const val ENCERRAR = "encerrar"
        private const val AVISO_PARADO = 9
        const val TIPO = "tipo"
        private const val AVISO = 3
        private const val ESPERA_PARADO = 5 * 60_000L

        fun mandar(context: Context, comando: String?, tipo: String? = null) {
            if (!context.permitido(android.Manifest.permission.ACTIVITY_RECOGNITION)) return
            val pedido = Intent(context, ServicoCardio::class.java).setAction(comando)
            if (tipo != null) pedido.putExtra(TIPO, tipo)
            runCatching { context.startForegroundService(pedido) }
        }

        fun iniciar(context: Context) = mandar(context, null)
    }
}
