package com.lucasarr.treino

import androidx.compose.material3.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Switch
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.CircleShape
import android.Manifest
import androidx.compose.runtime.DisposableEffect
import android.provider.Settings
import android.os.Looper
import android.location.LocationListener
import android.location.Location
import android.content.Intent
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucasarr.treino.comum.R
import kotlinx.coroutines.delay

fun iconeDe(tipo: String) = when (tipo) {
    Atividades.CORRIDA -> R.drawable.ic_corrida
    Atividades.BICICLETA -> R.drawable.ic_bicicleta
    else -> R.drawable.ic_caminhada
}

/** Os três botões da tela inicial abrem a tela do cardio. */
@Composable
fun AtalhosCardio() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Atividades.CORRIDA, Atividades.CAMINHADA, Atividades.BICICLETA).forEach { t ->
            Column(
                Modifier.weight(1f).background(Cores.cartao, RoundedCornerShape(18.dp)).clickable { CardioCelular.preparando = t }.padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(painterResource(iconeDe(t)), null, Modifier.size(34.dp), tint = Cores.destaque)
                Text(Atividades.rotulo(t), fontSize = 13.sp)
            }
        }
    }
}

/** Botão redondo grande, como nos aplicativos de corrida. */
@Composable
private fun Redondo(texto: String, cor: Color, sobre: Color, tamanho: Int = 112, aoTocar: () -> Unit) {
    Box(Modifier.size(tamanho.dp).background(cor, CircleShape).clickable(onClick = aoTocar), contentAlignment = Alignment.Center) {
        Text(texto, color = sobre, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun Painel(segundos: Int, metros: Double, extra: String? = null) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(Ritmo.relogio(segundos), fontSize = 76.sp, fontWeight = FontWeight.ExtraBold)
        Suave("tempo")
        Row(Modifier.fillMaxWidth().padding(top = 14.dp)) {
            Numero(numero(Math.round(metros / 10) / 100.0), "km", Modifier.weight(1f))
            Numero(Ritmo.porKm(segundos, metros) ?: "--:--", "ritmo por km", Modifier.weight(1f))
            if (extra != null) Numero(extra, "bpm", Modifier.weight(1f))
        }
    }
}

/** Antes de começar: escolhe a atividade, mostra o GPS e inicia. */
@SuppressLint("MissingPermission")
@Composable
fun TelaPreparo(inicial: String) {
    val context = LocalContext.current
    val gps = remember { context.getSystemService(LocationManager::class.java) }
    var tipo by rememberSaveable { mutableStateOf(inicial) }
    var permitido by remember { mutableStateOf(context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) }
    var precisao by remember { mutableStateOf<Float?>(null) }
    var ligado by remember { mutableStateOf(true) }
    var falta by remember { mutableIntStateOf(0) }
    var relogio by remember { mutableStateOf(false) }
    var comRelogio by rememberSaveable { mutableStateOf(true) }
    var esperando by remember { mutableStateOf(false) }
    fun sair() { CardioCelular.preparando = null }
    BackHandler { sair() }

    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permitido = it[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (!permitido) Repositorio.aviso = "Para medir o caminho, permita a localização precisa."
    }
    LaunchedEffect(Unit) {
        if (!permitido) pedir.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        Sync.temRelogio(context) { relogio = it }
    }
    DisposableEffect(permitido) {
        val ouvinte = object : LocationListener {
            override fun onLocationChanged(l: Location) { precisao = if (l.hasAccuracy()) l.accuracy else null }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) { precisao = null }

            @Deprecated("Exigido em Android antigo")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
        }
        if (permitido) runCatching { gps.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, ouvinte, Looper.getMainLooper()) }
        onDispose { gps.removeUpdates(ouvinte) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            ligado = gps.isProviderEnabled(LocationManager.GPS_PROVIDER)
            delay(500)
        }
    }
    fun gravarAqui() {
        CardioCelular.comecar(context, tipo)
        sair()
    }
    if (falta > 0) LaunchedEffect(Unit) {
        while (falta > 1) {
            delay(1000)
            falta--
        }
        delay(1000)
        falta = 0
        if (relogio && comRelogio) {
            Sync.recusarRelogioAte = 0
            Sync.comecarNoRelogio(context, tipo)
            esperando = true
        } else gravarAqui()
    }
    // Espera o relógio responder; se não responder, o próprio celular grava.
    if (esperando) {
        LaunchedEffect(Unit) {
            delay(9000)
            Sync.recusarRelogioAte = agora() + 60_000
            Repositorio.aviso = "O relógio não respondeu. Gravando pelo celular."
            gravarAqui()
        }
        if (Sync.cardioRemoto != null) LaunchedEffect(Unit) { sair() }
    }
    val pronto = precisao.let { it != null && it <= 25f }

    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::sair) { Icon(Icons.Filled.Close, "Fechar") }
            Text("Cardio", Modifier.padding(start = 6.dp), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(10.dp))
        Seletor(listOf(Atividades.CORRIDA, Atividades.CAMINHADA, Atividades.BICICLETA).map { it to Atividades.rotulo(it) }, tipo) { tipo = it }
        Text(
            when {
                !permitido -> "Sem permissão de localização"
                !ligado -> "A localização está desligada"
                pronto -> "● GPS conectado"
                else -> "○ Conectando o GPS…"
            },
            Modifier.padding(top = 14.dp), color = if (pronto) Cores.destaque else Cores.suave, fontWeight = FontWeight.Bold,
        )
        if (permitido && !ligado) TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }) { Text("Ligar localização") }
        Spacer(Modifier.weight(1f))
        if (falta > 0) Text("$falta", fontSize = 120.sp, fontWeight = FontWeight.ExtraBold)
        else if (esperando) Text("Iniciando no relógio…", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        else {
            Icon(painterResource(iconeDe(tipo)), null, Modifier.size(72.dp), tint = Cores.suave)
            Spacer(Modifier.height(16.dp))
            Painel(0, 0.0)
        }
        Spacer(Modifier.weight(1f))
        if (relogio && falta == 0 && !esperando) Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Gravar com o relógio", Modifier.padding(end = 12.dp))
            Switch(comRelogio, { comRelogio = it })
        }
        val ajustes = Repositorio.dados.ajustes
        // Valem para a corrida gravada pelo celular.
        if (falta == 0 && !esperando && !(relogio && comRelogio)) Row(Modifier.padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(ajustes.vozNaCorrida, { Acoes.ajustar { it.copy(vozNaCorrida = !it.vozNaCorrida) } }, { Text("Voz a cada km") })
            FilterChip(ajustes.pausaAutomatica, { Acoes.ajustar { it.copy(pausaAutomatica = !it.pausaAutomatica) } }, { Text("Pausa automática") })
        }
        if (falta == 0 && !esperando) Redondo("INICIAR", Cores.destaque, Cores.sobre) {
            if (!permitido) pedir.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            else falta = 3
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** A corrida que o relógio está gravando, acompanhada e comandada pelo celular. */
@Composable
fun TelaEspelho(remoto: CardioRemoto, minimizar: () -> Unit) {
    val context = LocalContext.current
    var relogio by remember { mutableLongStateOf(agora()) }
    var concluindo by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            relogio = agora()
            delay(500)
        }
    }
    BackHandler(onBack = minimizar)
    val semContato = relogio - remoto.em > 15_000
    // Entre um aviso e outro o tempo continua correndo na tela.
    val segundos = remoto.segundos + if (remoto.pausado || semContato) 0 else ((relogio - remoto.em) / 1000).toInt().coerceAtLeast(0)
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = minimizar) { Icon(Icons.Filled.Close, "Minimizar") }
            Column(Modifier.padding(start = 6.dp)) {
                Text(Atividades.rotulo(remoto.tipo), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Suave(if (semContato) "Sem contato com o relógio" else if (remoto.pausado) "Pausado no relógio" else "Gravando no relógio")
            }
        }
        Spacer(Modifier.weight(1f))
        Painel(segundos, remoto.metros, remoto.fc?.toString() ?: "--")
        Spacer(Modifier.weight(1f))
        if (semContato) BotaoGrande("Fechar", cor = Cores.botao) { Sync.cardioRemoto = null }
        else Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            if (remoto.pausado) {
                Redondo("Continuar", Cores.botao, Color.White, 104) { Sync.comandarCardio(context, "continuar") }
                Redondo("Concluir", Cores.destaque, Cores.sobre, 104) { concluindo = true }
            } else Redondo("PAUSAR", Cores.destaque, Cores.sobre) { Sync.comandarCardio(context, "pausar") }
        }
        Spacer(Modifier.height(20.dp))
    }
    if (concluindo) Confirmar("Concluir o cardio?", "Salvar", { concluindo = false }) { Sync.comandarCardio(context, "concluir") }
}

@Composable
private fun Numero(valor: String, rotulo: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Suave(rotulo)
    }
}

/** Gravando pelo celular: números grandes, o caminho e os botões redondos. */
@Composable
fun TelaCardioCelular() {
    val context = LocalContext.current
    val c = CardioCelular
    val tipo = c.tipo ?: return
    var relogio by remember { mutableLongStateOf(agora()) }
    var concluindo by remember { mutableStateOf(false) }
    var descartando by remember { mutableStateOf(false) }
    var gpsLigado by remember { mutableStateOf(true) }
    val vista = LocalView.current
    DisposableEffect(Unit) {
        vista.keepScreenOn = true
        onDispose { vista.keepScreenOn = false }
    }
    LaunchedEffect(Unit) {
        ServicoCardioCelular.iniciar(context)
        val gps = context.getSystemService(LocationManager::class.java)
        while (true) {
            relogio = agora()
            gpsLigado = gps.isProviderEnabled(LocationManager.GPS_PROVIDER)
            delay(500)
        }
    }
    BackHandler { descartando = true }
    val segundos = c.segundos(relogio)
    val pausado = c.pausadoDesde > 0

    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(Atividades.rotulo(tipo) + if (pausado) " • pausado" else "", color = Cores.suave, fontSize = 16.sp)
        Painel(segundos, c.metros)
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(vertical = 14.dp).background(Cores.cartao, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            val pontos = c.caminho.toList()
            DesenhoDaRota(pontos, Modifier.fillMaxSize().padding(24.dp))
            if (pontos.size < 2) Suave(if (gpsLigado) "Procurando o GPS. O caminho aparece ao andar." else "Ligue a localização do celular.")
        }
        Suave(
            if (c.parciais.isNotEmpty()) "Último km em ${Ritmo.relogio(c.parciais.last())}"
            else if (c.metros < 100) "O ritmo aparece depois de 100 m" else "",
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            if (pausado) {
                Redondo("Continuar", Cores.botao, Color.White, 104) { c.continuar(context) }
                Redondo("Concluir", Cores.destaque, Cores.sobre, 104) { concluindo = true }
            } else Redondo("PAUSAR", Cores.destaque, Cores.sobre) { c.pausar(context) }
        }
        TextButton(onClick = { descartando = true }) { Text("Descartar", color = Cores.suave) }
    }
    if (concluindo) AlertDialog(
        onDismissRequest = { concluindo = false },
        title = { Text("Concluir o cardio?") },
        text = if (segundos < 30) { { Text("Menos de 1 minuto não é salvo.") } } else null,
        confirmButton = {
            TextButton(onClick = {
                if (c.terminar(context, salvar = true)) Postagem.oferecer = Repositorio.dados.cardios.last().id
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = { concluindo = false }) { Text("Continuar") } },
    )
    if (descartando) AlertDialog(
        onDismissRequest = { descartando = false },
        title = { Text("Descartar o cardio?") },
        confirmButton = { TextButton(onClick = { c.terminar(context, salvar = false) }) { Text("Descartar") } },
        dismissButton = { TextButton(onClick = { descartando = false }) { Text("Continuar") } },
    )
}

@Composable
fun DesenhoDaRota(pontos: List<Rota.Ponto>, modifier: Modifier) {
    val cor = Cores.destaque
    Canvas(modifier) {
        val xy = Rota.desenhar(pontos, size.width, size.height)
        if (xy.isEmpty()) return@Canvas
        val linha = Path().apply {
            moveTo(xy[0].first, xy[0].second)
            xy.drop(1).forEach { lineTo(it.first, it.second) }
        }
        drawPath(linha, cor, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(Color.Gray, 6.dp.toPx(), Offset(xy.first().first, xy.first().second))
        drawCircle(Color.White, 7.dp.toPx(), Offset(xy.last().first, xy.last().second))
    }
}
