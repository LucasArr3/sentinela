package com.lucasarr.treino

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

/** Os três botões da tela inicial: pede a localização, conta 3, 2, 1 e começa a gravar. */
@Composable
fun AtalhosCardio() {
    val context = LocalContext.current
    var pedido by remember { mutableStateOf<String?>(null) }
    var contando by remember { mutableStateOf<String?>(null) }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (it[Manifest.permission.ACCESS_FINE_LOCATION] == true) contando = pedido
        else Repositorio.aviso = "Para medir o caminho, permita a localização precisa."
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Atividades.CORRIDA, Atividades.CAMINHADA, Atividades.BICICLETA).forEach { t ->
            Column(
                Modifier.weight(1f).background(Cores.cartao, RoundedCornerShape(18.dp)).clickable {
                    if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) contando = t
                    else {
                        pedido = t
                        pedir.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                }.padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(painterResource(iconeDe(t)), null, Modifier.size(34.dp), tint = Cores.destaque)
                Text(Atividades.rotulo(t), fontSize = 13.sp)
            }
        }
    }
    contando?.let { tipo ->
        PreparoCelular(tipo, cancelar = { contando = null }) {
            contando = null
            CardioCelular.comecar(context, tipo)
        }
    }
}

/** Antes de começar: liga o GPS, mostra quando o sinal está bom e conta 3, 2, 1. */
@SuppressLint("MissingPermission")
@Composable
private fun PreparoCelular(tipo: String, cancelar: () -> Unit, comecar: () -> Unit) {
    val context = LocalContext.current
    val gps = remember { context.getSystemService(LocationManager::class.java) }
    var precisao by remember { mutableStateOf<Float?>(null) }
    var ligado by remember { mutableStateOf(true) }
    var falta by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val ouvinte = object : LocationListener {
            override fun onLocationChanged(l: Location) { precisao = if (l.hasAccuracy()) l.accuracy else null }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) { precisao = null }

            @Deprecated("Exigido em Android antigo")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
        }
        runCatching { gps.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, ouvinte, Looper.getMainLooper()) }
        onDispose { gps.removeUpdates(ouvinte) }
    }
    LaunchedEffect(Unit) {
        while (true) {
            ligado = gps.isProviderEnabled(LocationManager.GPS_PROVIDER)
            delay(500)
        }
    }
    if (falta > 0) LaunchedEffect(Unit) {
        while (falta > 1) {
            delay(1000)
            falta--
        }
        delay(1000)
        comecar()
    }
    val pronto = precisao.let { it != null && it <= 25f }
    AlertDialog(
        onDismissRequest = cancelar,
        title = { Text(Atividades.rotulo(tipo)) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (falta > 0) Text("$falta", fontSize = 76.sp, fontWeight = FontWeight.ExtraBold)
                else {
                    Icon(painterResource(iconeDe(tipo)), null, Modifier.size(56.dp), tint = if (pronto) Cores.destaque else Cores.suave)
                    Text(
                        when {
                            !ligado -> "A localização está desligada"
                            pronto -> "● GPS conectado"
                            else -> "○ Conectando o GPS…"
                        },
                        Modifier.padding(top = 10.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    )
                    if (ligado && !pronto) Suave("Ao ar livre conecta mais rápido.")
                    if (!ligado) TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }) { Text("Ligar localização") }
                    Spacer(Modifier.height(14.dp))
                    BotaoGrande(if (pronto) "Começar" else "Começar sem GPS", cor = if (pronto) Cores.destaque else Cores.botao) { falta = 3 }
                }
            }
        },
        confirmButton = { TextButton(onClick = cancelar) { Text("Cancelar") } },
    )
}

@Composable
private fun Numero(valor: String, rotulo: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        Suave(rotulo)
    }
}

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
        Text(Ritmo.relogio(segundos), fontSize = 76.sp, fontWeight = FontWeight.ExtraBold)
        Row(Modifier.fillMaxWidth()) {
            Numero(numero(Math.round(c.metros / 10) / 100.0), "km", Modifier.weight(1f))
            Numero(Ritmo.porKm(segundos, c.metros) ?: "—", "ritmo por km", Modifier.weight(1f))
        }
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(vertical = 14.dp).background(Cores.cartao, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            val pontos = c.caminho.toList()
            DesenhoDaRota(pontos, Modifier.fillMaxSize().padding(24.dp))
            if (pontos.size < 2) Suave(if (gpsLigado) "Procurando o GPS. O caminho aparece ao andar." else "Ligue a localização do celular.")
        }
        if (c.parciais.isNotEmpty()) Suave("Último km em ${Ritmo.relogio(c.parciais.last())}")
        Spacer(Modifier.height(8.dp))
        BotaoGrande(if (pausado) "Continuar" else "Pausar", cor = Cores.botao) {
            if (pausado) c.continuar(context) else c.pausar(context)
        }
        Spacer(Modifier.height(10.dp))
        BotaoGrande("Concluir") { concluindo = true }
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
