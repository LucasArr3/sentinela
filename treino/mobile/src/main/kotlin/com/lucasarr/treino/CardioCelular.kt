package com.lucasarr.treino

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** O cardio gravado pelo próprio celular, com o GPS dele. */
object CardioCelular {
    var tipo by mutableStateOf<String?>(null)
        private set

    /** Atividade escolhida na tela de início do cardio, antes de gravar. */
    var preparando by mutableStateOf<String?>(null)
    var metros by mutableStateOf(0.0)
        private set
    var pausadoDesde by mutableStateOf(0L)
        private set
    var parciais by mutableStateOf(emptyList<Int>())
        private set
    val caminho = mutableStateListOf<Rota.Ponto>()
    private var inicio = 0L
    private var parado = 0L
    private var ultimo: Rota.Ponto? = null
    private var ultimoEm = 0L
    private var automatica = PausaAutomatica()
    private var pausouSozinho = false
    private var inatividade = Inatividade()

    /** Chamado de tempos em tempos: true quando é hora de perguntar se esqueceu a gravação ligada. */
    fun esquecido(): Boolean = tipo != null && inatividade.medir(metros, agora())

    /** Salva contando só até o último avanço. */
    fun encerrarParado(context: Context) {
        val ate = inatividade.ultimoAvanco
        if (pausadoDesde == 0L && ate > 0) pausadoDesde = ate
        terminar(context, salvar = true)
    }

    fun segundos(ate: Long = agora()): Int = (((if (pausadoDesde > 0) pausadoDesde else ate) - inicio - parado) / 1000).toInt().coerceAtLeast(0)

    private fun guardado(context: Context) = context.getSharedPreferences("cardio-celular", Context.MODE_PRIVATE)

    /** Retoma a gravação se o Android tiver fechado o app no meio. */
    fun carregar(context: Context) {
        if (tipo != null) return
        val p = guardado(context)
        val salvo = p.getString("tipo", null) ?: return
        inicio = p.getLong("inicio", 0)
        parado = p.getLong("parado", 0)
        pausadoDesde = p.getLong("pausado", 0)
        metros = p.getFloat("metros", 0f).toDouble()
        parciais = p.getString("parciais", "")!!.split(",").mapNotNull { it.toIntOrNull() }
        caminho.clear()
        caminho.addAll(Rota.decodificar(p.getString("rota", "")!!))
        tipo = salvo
    }

    private fun guardar(context: Context) {
        guardado(context).edit()
            .putString("tipo", tipo).putLong("inicio", inicio).putLong("parado", parado).putLong("pausado", pausadoDesde)
            .putFloat("metros", metros.toFloat()).putString("parciais", parciais.joinToString(","))
            .putString("rota", Rota.codificar(caminho)).apply()
    }

    private fun zerar() {
        metros = 0.0
        pausadoDesde = 0
        parciais = emptyList()
        parado = 0
        ultimo = null
        ultimoEm = 0
        caminho.clear()
        automatica = PausaAutomatica()
        pausouSozinho = false
        inatividade = Inatividade()
    }

    fun comecar(context: Context, novoTipo: String) {
        zerar()
        inicio = agora()
        tipo = novoTipo
        guardar(context)
        if (!Atividades.semGps(novoTipo)) ServicoCardioCelular.iniciar(context)
    }

    /** Uma posição do GPS. Descarta as imprecisas, a tremida de quem está parado e saltos impossíveis. */
    fun medirPonto(context: Context, ponto: Rota.Ponto, precisao: Float, quando: Long = agora()) {
        if (tipo == null || precisao > 25f) return
        if (Repositorio.dados.ajustes.pausaSozinho) {
            val parada = automatica.parada(ponto, quando)
            if (parada && pausadoDesde == 0L) {
                pausar(context)
                pausouSozinho = true
            } else if (!parada && pausouSozinho) continuar(context)
        }
        if (pausadoDesde > 0) return
        val antes = ultimo
        if (antes != null) {
            val passo = Rota.distancia(antes, ponto)
            val tempo = (quando - ultimoEm) / 1000.0
            if (passo < 4 || (tempo > 0 && passo / tempo > 30)) return
            metros += passo
            while (metros >= (parciais.size + 1) * 1000) {
                val ultimoKm = segundos() - parciais.sum()
                parciais = parciais + ultimoKm
                if (Repositorio.dados.ajustes.vozNaCorrida) Voz.falar(
                    context,
                    listOf("Quilômetro ${parciais.size}. Ritmo do último quilômetro: ${ultimoKm / 60} minutos e ${ultimoKm % 60} segundos."),
                )
            }
        }
        ultimo = ponto
        ultimoEm = quando
        caminho.add(ponto)
        if (caminho.size > 4000) Rota.simplificar(caminho.toList(), 2000).let { caminho.clear(); caminho.addAll(it) }
        guardar(context)
    }

    fun pausar(context: Context) {
        pausouSozinho = false
        if (pausadoDesde > 0) return
        pausadoDesde = agora()
        // O que andar durante a pausa não conta.
        ultimo = null
        guardar(context)
    }

    fun continuar(context: Context) {
        pausouSozinho = false
        if (pausadoDesde == 0L) return
        parado += agora() - pausadoDesde
        pausadoDesde = 0
        guardar(context)
    }

    /** Termina e, se `salvar`, registra no histórico. Devolve se salvou. */
    fun terminar(context: Context, salvar: Boolean): Boolean {
        val atual = tipo ?: return false
        val tempo = segundos()
        val minutos = (tempo + 30) / 60
        val salvou = salvar && minutos > 0
        if (salvou) {
            val km = metros.takeIf { it >= 10 }?.let { Math.round(it / 10) / 100.0 }
            val rota = if (caminho.size > 1) Rota.codificar(Rota.simplificar(caminho.toList())) else ""
            // Calorias estimadas pelo peso e pela distância; sem peso registrado, ficam em branco.
            val peso = Repositorio.dados.pesos.filter { !it.apagado }.maxByOrNull { it.data }?.kg
            val gasto = when (atual) {
                Atividades.CAMINHADA -> 0.7
                Atividades.BICICLETA -> 0.35
                else -> 1.0
            }
            val kcal = if (peso != null && km != null) (peso * km * gasto).toInt() else null
            Acoes.registrarCardio(atual, minutos, km, kcal, null, tempo, rota, parciais)
        }
        tipo = null
        zerar()
        guardado(context).edit().clear().apply()
        context.stopService(Intent(context, ServicoCardioCelular::class.java))
        return salvou
    }
}

/** Mantém o GPS ligado com a tela apagada ou em outro app. */
class ServicoCardioCelular : Service() {
    private var ouvindo = false
    private val gps by lazy { getSystemService(LocationManager::class.java) }
    private val ouvinte = object : LocationListener {
        override fun onLocationChanged(l: Location) {
            CardioCelular.medirPonto(this@ServicoCardioCelular, Rota.Ponto(l.latitude, l.longitude), if (l.hasAccuracy()) l.accuracy else 100f, l.time)
        }

        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}

        @Deprecated("Exigido em Android antigo")
        override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
    }

    private val relogio = android.os.Handler(Looper.getMainLooper())
    private val conferir = object : Runnable {
        override fun run() {
            if (CardioCelular.esquecido()) perguntar()
            relogio.postDelayed(this, 60_000)
        }
    }

    private fun perguntar() {
        val avisos = getSystemService(NotificationManager::class.java)
        avisos.createNotificationChannel(NotificationChannel("parado", "Cardio parado", NotificationManager.IMPORTANCE_HIGH))
        val encerrar = PendingIntent.getForegroundService(
            this, 8, Intent(this, ServicoCardioCelular::class.java).setAction(ENCERRAR), PendingIntent.FLAG_IMMUTABLE,
        )
        val abrir = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        avisos.notify(
            32,
            Notification.Builder(this, "parado").setSmallIcon(com.lucasarr.treino.comum.R.drawable.ic_corrida)
                .setContentTitle("Ainda está no cardio?").setContentText("Sem movimento há 10 minutos.")
                .setContentIntent(abrir).setAutoCancel(true)
                .addAction(Notification.Action.Builder(null, "Encerrar e salvar", encerrar).build()).build(),
        )
    }

    private fun aviso(): Notification {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("cardio", "Cardio em andamento", NotificationManager.IMPORTANCE_LOW))
        val abrir = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "cardio")
            .setSmallIcon(com.lucasarr.treino.comum.R.drawable.ic_corrida)
            .setContentTitle(Atividades.rotulo(CardioCelular.tipo ?: "Cardio"))
            .setContentText("Gravando o caminho. Toque para abrir.")
            .setOngoing(true)
            .setContentIntent(abrir)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        CardioCelular.carregar(this)
        val pronto = runCatching {
            if (Build.VERSION.SDK_INT >= 29) startForeground(7, aviso(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            else startForeground(7, aviso())
        }.isSuccess
        if (!pronto || CardioCelular.tipo == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ENCERRAR) {
            CardioCelular.encerrarParado(this)
            return START_NOT_STICKY
        }
        relogio.removeCallbacks(conferir)
        relogio.post(conferir)
        if (!ouvindo && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            ouvindo = runCatching {
                gps.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 0f, ouvinte, Looper.getMainLooper())
            }.isSuccess
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (ouvindo) gps.removeUpdates(ouvinte)
        relogio.removeCallbacks(conferir)
        getSystemService(NotificationManager::class.java).cancel(32)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val ENCERRAR = "encerrar"

        fun iniciar(context: Context) {
            runCatching { context.startForegroundService(Intent(context, ServicoCardioCelular::class.java)) }
        }
    }
}
