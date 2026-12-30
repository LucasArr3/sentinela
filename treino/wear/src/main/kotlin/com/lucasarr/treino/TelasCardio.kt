package com.lucasarr.treino

import android.Manifest
import android.content.Context
import android.os.Build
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val apagado = Color(0xFF9AA0AC)
private val escuro = Color(0xFF20242D)
private val vermelho = Color(0xFFFF5A5F)
private val verde = Color(0xFF4ADE80)
private val zonas = listOf(Color(0xFF8B93A1), Color(0xFF3D8BFF), verde, Color(0xFFFBBF24), vermelho)
private val nomesZonas = listOf("leve", "queima", "aeróbico", "forte", "máximo")

private val azul get() = Color(Repositorio.dados.ajustes.cor.descanso)

private fun atividade(tipo: String?) = when (tipo) {
    CORRIDA -> "Correndo"
    BICICLETA -> "Pedalando"
    else -> "Caminhando"
}

@Composable
fun EscolherCardio(voltar: () -> Unit) {
    val context = LocalContext.current
    var contando by remember { mutableStateOf<String?>(null) }
    Automatico.carregar(context)

    // Começar sozinho precisa medir com o app fechado. O Android pede essas permissões uma de cada vez.
    val localSempre = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { Automatico.mudar(context, true) }
    val sensoresSempre = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (Build.VERSION.SDK_INT >= 29) localSempre.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        else Automatico.mudar(context, true)
    }

    contando?.let { tipo ->
        Contagem(tipo, cancelar = { contando = null }) { CardioEmAndamento.comecar(context, tipo) }
        return
    }
    Lista {
        titulo("Cardio")
        listOf(CORRIDA, CAMINHADA, BICICLETA).forEach { t -> item { Cartao(t) { contando = t } } }
        item {
            Cartao("Começar sozinho", if (Automatico.ligado) "Ligado" else "Desligado") {
                when {
                    Automatico.ligado -> Automatico.mudar(context, false)
                    Build.VERSION.SDK_INT >= 33 -> sensoresSempre.launch(Manifest.permission.BODY_SENSORS_BACKGROUND)
                    Build.VERSION.SDK_INT >= 29 -> localSempre.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    else -> Automatico.mudar(context, true)
                }
            }
        }
        item { Pilula("Voltar", aoTocar = voltar) }
    }
}

/** 3, 2, 1 antes de gravar. */
@Composable
private fun Contagem(tipo: String, cancelar: () -> Unit, comecar: () -> Unit) {
    var falta by remember { mutableIntStateOf(3) }
    BackHandler(onBack = cancelar)
    LaunchedEffect(tipo) {
        while (falta > 0) {
            delay(1000)
            falta--
        }
        comecar()
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val cor = azul
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            drawArc(cor, -90f, falta * 120f, false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(tipo, color = apagado, fontSize = 12.sp)
            Text("$falta", color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.ExtraBold)
            Text("Cancelar", Modifier.clickable(onClick = cancelar).padding(8.dp), color = apagado, fontSize = 12.sp)
        }
    }
}

/**
 * Gravando: no meio ficam as telas de dados (deslize para cima ou para baixo); arrastando para a
 * direita aparecem pausar e terminar; para a esquerda, as opções.
 */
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
    val c = CardioEmAndamento
    val segundos = c.segundos(relogio)
    val escopo = rememberCoroutineScope()
    val lados = rememberPagerState(initialPage = 1) { 3 }
    val preferencia = remember { context.getSharedPreferences("tela-cardio", Context.MODE_PRIVATE) }
    val dados = rememberPagerState(initialPage = preferencia.getInt("tela", 0)) { 4 }
    LaunchedEffect(dados.currentPage) { preferencia.edit().putInt("tela", dados.currentPage).apply() }
    fun irPara(pagina: Int) = escopo.launch { lados.animateScrollToPage(pagina) }
    BackHandler(enabled = terminando) { terminando = false }
    BackHandler(enabled = !terminando && lados.currentPage != 1) { irPara(1) }

    if (c.perguntando) {
        ComecouSozinho(segundos)
        return
    }
    if (terminando) {
        Centro {
            Text("Terminar o cardio?", color = Color.White, fontSize = 15.sp)
            Pilula("Salvar", Modifier.fillMaxWidth(0.7f).padding(top = 6.dp), azul) { c.terminar(context, salvar = true) }
            Pilula("Descartar", Modifier.fillMaxWidth(0.7f)) { c.terminar(context, salvar = false) }
            Pilula("Continuar", Modifier.fillMaxWidth(0.7f)) { terminando = false }
            if (segundos < 30) Text("Menos de 1 minuto não é salvo.", color = apagado, fontSize = 10.sp)
        }
        return
    }
    HorizontalPager(lados, Modifier.fillMaxSize()) { lado ->
        when (lado) {
            0 -> Centro {
                Text(Ritmo.relogio(segundos), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val pausado = c.pausadoDesde > 0
                    Redondo(if (pausado) "▶" else "❚❚", if (pausado) "Continuar" else "Pausar", escuro) {
                        if (pausado) c.continuar(context) else c.pausar(context)
                        irPara(1)
                    }
                    Redondo("■", "Terminar", azul) { terminando = true }
                }
            }
            1 -> Box(Modifier.fillMaxSize()) {
                VerticalPager(dados, Modifier.fillMaxSize()) { tela ->
                    // Um toque leva aos botões, para quem não lembrar do gesto.
                    Box(Modifier.fillMaxSize().clickable { irPara(0) }) {
                        when (tela) {
                            0 -> Simples(segundos)
                            1 -> Zonas(segundos)
                            2 -> Campos(segundos)
                            else -> Mapa(segundos)
                        }
                    }
                }
                if (c.pausadoDesde > 0) {
                    Text("pausado", Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp), color = Color(0xFFFBBF24), fontSize = 11.sp)
                }
            }
            else -> Lista {
                titulo("Parciais por km")
                if (c.parciais.isEmpty()) titulo("A primeira aparece em 1 km")
                c.parciais.forEachIndexed { i, s -> item { Text("Km ${i + 1} • ${Ritmo.relogio(s)}", color = Color.White, fontSize = 14.sp) } }
                item {
                    Cartao("Começar sozinho", if (Automatico.ligado) "Ligado" else "Desligado") {
                        // Aqui só dá para desligar; ligar pede permissões e fica na lista do cardio.
                        if (Automatico.ligado) Automatico.mudar(context, false)
                    }
                }
                item { Pilula("Descartar cardio") { terminando = true } }
            }
        }
    }
}

@Composable
private fun ComecouSozinho(segundos: Int) {
    val context = LocalContext.current
    val c = CardioEmAndamento
    val vista = LocalView.current
    LaunchedEffect(Unit) { vista.keepScreenOn = false }
    Centro {
        Text("Percebi que você está", color = apagado, fontSize = 11.sp)
        Text(atividade(c.tipo), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text("● gravando  ${Ritmo.relogio(segundos)}", color = vermelho, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        c.metros?.let { Text("${numero(Math.round(it / 10) / 100.0)} km", color = apagado, fontSize = 12.sp) }
        Pilula("Continuar", Modifier.fillMaxWidth(0.65f).padding(top = 6.dp), azul) { c.aceitar(context) }
        Text("Cancelar e apagar", Modifier.clickable { c.terminar(context, salvar = false) }.padding(8.dp), color = Color(0xFFFF8F8F), fontSize = 11.sp)
    }
}

@Composable
private fun Redondo(texto: String, rotulo: String, fundo: Color, aoTocar: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(fundo).clickable(onClick = aoTocar), contentAlignment = Alignment.Center) {
            Text(texto, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Text(rotulo, color = apagado, fontSize = 10.sp)
    }
}

private fun quilometros(metros: Double?) = metros?.let { numero(Math.round(it / 10) / 100.0) } ?: "—"

private fun ritmo(segundos: Int) = Ritmo.porKm(segundos, CardioEmAndamento.metros)?.let { it.replace(":", "'") + "\"" } ?: "—"

@Composable
private fun Grande(texto: String, tamanho: Int, cor: Color = Color.White) =
    Text(texto, color = cor, fontSize = tamanho.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)

@Composable
private fun Pequeno(texto: String, cor: Color = apagado, tamanho: Int = 11) = Text(texto, color = cor, fontSize = tamanho.sp, maxLines = 1)

/** A: tempo grande, distância, ritmo, batimentos e calorias. */
@Composable
private fun Simples(segundos: Int) {
    val c = CardioEmAndamento
    Centro {
        Pequeno(c.tipo ?: "", tamanho = 12)
        Grande(Ritmo.relogio(segundos), 40)
        Grande("${quilometros(c.metros)} km", 22, azul)
        Pequeno("${ritmo(segundos)} /km")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Pequeno("♥ ${c.fc ?: "—"}", vermelho, 13)
            Pequeno("${c.kcal ?: "—"} kcal", tamanho = 13)
        }
    }
}

/** B: arco com as cinco zonas dos batimentos. */
@Composable
private fun Zonas(segundos: Int) {
    val c = CardioEmAndamento
    val zona = c.fc?.let { Ritmo.zona(it) }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().padding(7.dp)) {
            zonas.forEachIndexed { i, cor ->
                val atual = zona == i + 1
                drawArc(cor, 142f + i * 52, 42f, false, style = Stroke((if (atual) 10.dp else 3.dp).toPx(), cap = StrokeCap.Round))
            }
        }
        Centro {
            Grande("♥ ${c.fc ?: "—"}", 17, zona?.let { zonas[it - 1] } ?: Color.White)
            Pequeno(zona?.let { "zona $it • ${nomesZonas[it - 1]}" } ?: "medindo", tamanho = 10)
            Grande(Ritmo.relogio(segundos), 42)
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Grande(quilometros(c.metros), 20)
                    Pequeno("km", tamanho = 10)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Grande(ritmo(segundos), 20)
                    Pequeno("ritmo /km", tamanho = 10)
                }
            }
            Pequeno("${c.kcal ?: "—"} kcal", tamanho = 10)
        }
    }
}

/** C: quatro campos separados por linhas. */
@Composable
private fun Campos(segundos: Int) {
    val c = CardioEmAndamento
    val linha = Color(0xFF2A303B)
    Centro {
        Pequeno("tempo", tamanho = 10)
        Grande(Ritmo.relogio(segundos), 30)
        Box(Modifier.fillMaxWidth().height(1.dp).background(linha))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Pequeno("km", tamanho = 10)
                Grande(quilometros(c.metros), 26, azul)
            }
            Box(Modifier.width(1.dp).height(46.dp).background(linha))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Pequeno("ritmo", tamanho = 10)
                Grande(ritmo(segundos), 24)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(linha))
        Grande("♥ ${c.fc ?: "—"}", 24, vermelho)
        Pequeno(c.fc?.let { "zona ${Ritmo.zona(it)}" } ?: "medindo", tamanho = 10)
    }
}

/** D: o caminho desenhado enquanto se anda. */
@Composable
private fun Mapa(segundos: Int) {
    val c = CardioEmAndamento
    Centro {
        Grande(Ritmo.relogio(segundos), 20)
        Pequeno("♥ ${c.fc ?: "—"}", vermelho)
        val cor = azul
        val pontos = c.caminho.toList()
        Box(Modifier.size(120.dp, 82.dp), contentAlignment = Alignment.Center) {
            if (pontos.size < 2) Pequeno("Procurando o GPS")
            else Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                val tela = Rota.desenhar(Rota.simplificar(pontos, 200), size.width, size.height)
                if (tela.isEmpty()) return@Canvas
                val trajeto = Path().apply {
                    moveTo(tela[0].first, tela[0].second)
                    tela.drop(1).forEach { lineTo(it.first, it.second) }
                }
                drawPath(trajeto, cor, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(verde, 4.dp.toPx(), Offset(tela.first().first, tela.first().second))
                drawCircle(Color.White, 4.dp.toPx(), Offset(tela.last().first, tela.last().second))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Grande("${quilometros(c.metros)} km", 15)
            Grande(ritmo(segundos), 15)
        }
    }
}
