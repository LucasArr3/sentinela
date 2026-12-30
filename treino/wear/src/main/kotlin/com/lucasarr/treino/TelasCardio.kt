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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private val apagado = Color(0xFF9AA0AC)
private val escuro = Color(0xFF20242D)
private val vermelho = Color(0xFFFF5A5F)
private val verde = Color(0xFF4ADE80)
private val coloridas get() = Repositorio.dados.ajustes.zonasColoridas
private val cores = listOf(Color(0xFF8B93A1), Color(0xFF3D8BFF), verde, Color(0xFFFBBF24), vermelho)
private val intenso = Color(0xFFC1121F)

/** No visual escuro só a zona atual acende. */
private fun corDoArco(i: Int, atual: Int?) = when {
    coloridas -> cores[i]
    atual == i + 1 -> intenso
    else -> Color(0xFF3A404C)
}

/** Cor das informações de batimento fora do arco. */
private val coracao get() = if (coloridas) vermelho else apagado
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
 * direita aparecem os botões; para a esquerda, parciais e ajustes.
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
    val dados = rememberPagerState(initialPage = preferencia.getInt("tela", 0)) { TELAS }
    LaunchedEffect(dados.currentPage) { preferencia.edit().putInt("tela", dados.currentPage).apply() }
    fun irPara(pagina: Int) = escopo.launch { lados.animateScrollToPage(pagina) }
    var descartando by remember { mutableStateOf(false) }
    BackHandler(enabled = terminando || descartando) { terminando = false; descartando = false }
    BackHandler(enabled = !terminando && !descartando && lados.currentPage != 1) { irPara(1) }

    if (c.perguntando) {
        ComecouSozinho(segundos)
        return
    }
    if (terminando) {
        Centro {
            Text("Concluir o cardio?", color = Color.White, fontSize = 15.sp)
            Pilula("Salvar", Modifier.fillMaxWidth(0.7f).padding(top = 6.dp), azul) { c.terminar(context, salvar = true) }
            Pilula("Continuar", Modifier.fillMaxWidth(0.7f)) { terminando = false }
            if (segundos < 30) Text("Menos de 1 minuto não é salvo.", color = apagado, fontSize = 10.sp)
        }
        return
    }
    if (descartando) {
        Centro {
            Text("Descartar o cardio?", color = Color.White, fontSize = 15.sp)
            Pilula("Descartar", Modifier.fillMaxWidth(0.7f).padding(top = 6.dp), Color(0xFF7A1F25)) { c.terminar(context, salvar = false) }
            Pilula("Continuar", Modifier.fillMaxWidth(0.7f)) { descartando = false }
        }
        return
    }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(lados, Modifier.fillMaxSize()) { lado ->
            when (lado) {
                0 -> Centro {
                    Pequeno(hora(relogio), Color.White, 12)
                    val pausado = c.pausadoDesde > 0
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Redondo("⚑", "Concluir", Color(0xFFE5383B)) { terminando = true }
                        Redondo(if (pausado) "▶" else "❚❚", if (pausado) "Voltar" else "Pausar", escuro) {
                            if (pausado) c.continuar(context) else c.pausar(context)
                            irPara(1)
                        }
                    }
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Redondo("⚙", "Ajustes", escuro) { irPara(2) }
                        Redondo("✕", "Descartar", escuro) { descartando = true }
                    }
                }
                1 -> Box(Modifier.fillMaxSize()) {
                    VerticalPager(dados, Modifier.fillMaxSize()) { tela ->
                        // Um toque leva aos botões, para quem não lembrar do gesto.
                        Box(Modifier.fillMaxSize().clickable { irPara(0) }) {
                            // As quatro primeiras são as escolhidas nos desenhos (A, B, C e D).
                            when (tela) {
                                0 -> Simples(segundos)
                                1 -> Zonas(segundos)
                                2 -> Quatro(segundos)
                                3 -> Mapa(segundos)
                                4 -> Campos(segundos)
                                5 -> Batimentos()
                                else -> Resumo(segundos)
                            }
                            Pequeno(
                                if (c.pausadoDesde > 0) "pausado" else hora(relogio),
                                if (c.pausadoDesde > 0) Color.White else apagado,
                                11,
                                Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                            )
                        }
                    }
                    Pontos(TELAS, dados.currentPage, Modifier.align(Alignment.CenterEnd).padding(end = 3.dp), emPe = true)
                }
                else -> Lista {
                    titulo("Parciais por km")
                    if (c.parciais.isEmpty()) titulo("A primeira aparece em 1 km")
                    c.parciais.forEachIndexed { i, s -> item { Text("Km ${i + 1} • ${Ritmo.relogio(s)}", color = Color.White, fontSize = 14.sp) } }
                    titulo("Ajustes")
                    item {
                        Cartao("Cores das zonas", if (coloridas) "Colorido" else "Escuro") {
                            Acoes.ajustar { it.copy(zonasColoridas = !it.zonasColoridas) }
                        }
                    }
                    item {
                        Cartao("Começar sozinho", if (Automatico.ligado) "Ligado" else "Desligado") {
                            // Aqui só dá para desligar; ligar pede permissões e fica na lista do cardio.
                            if (Automatico.ligado) Automatico.mudar(context, false)
                        }
                    }
                }
            }
        }
        Pontos(3, lados.currentPage, Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp), emPe = false)
    }
}

private const val TELAS = 7

private fun hora(quando: Long) = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(quando))

/** Bolinhas que mostram em que tela se está. */
@Composable
private fun Pontos(total: Int, atual: Int, modifier: Modifier, emPe: Boolean) {
    val ponto: @Composable (Int) -> Unit = { i ->
        Box(Modifier.size(4.dp).clip(CircleShape).background(if (i == atual) Color.White else Color(0xFF4A505C)))
    }
    if (emPe) Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) { repeat(total) { ponto(it) } }
    else Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(total) { ponto(it) } }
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
        Text("● gravando  ${Ritmo.relogio(segundos)}", color = coracao, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        c.metros?.let { Text("${numero(Math.round(it / 10) / 100.0)} km", color = apagado, fontSize = 12.sp) }
        Pilula("Continuar", Modifier.fillMaxWidth(0.65f).padding(top = 6.dp), azul) { c.aceitar(context) }
        Text("Cancelar e apagar", Modifier.clickable { c.terminar(context, salvar = false) }.padding(8.dp), color = Color(0xFFFF8F8F), fontSize = 11.sp)
    }
}

@Composable
private fun Redondo(texto: String, rotulo: String, fundo: Color, aoTocar: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(width = 50.dp, height = 40.dp).clip(CircleShape).background(fundo).clickable(onClick = aoTocar), contentAlignment = Alignment.Center) {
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
private fun Pequeno(texto: String, cor: Color = apagado, tamanho: Int = 11, modifier: Modifier = Modifier) =
    Text(texto, modifier, color = cor, fontSize = tamanho.sp, maxLines = 1)

/** Posição dos batimentos no arco, de 0 (começo da zona 1) a 1 (fim da zona 5). */
private fun posicao(fc: Int) = ((fc - 95) / 95f).coerceIn(0f, 1f)

/** Arco das cinco zonas na parte de baixo, da esquerda para a direita, com o marcador. */
@Composable
private fun ArcoZonas(fc: Int?, abertura: Float) {
    Canvas(Modifier.fillMaxSize().padding(13.dp)) {
        val cada = abertura / 5
        val inicio = 90f + abertura / 2
        repeat(5) { i ->
            val cor = corDoArco(i, fc?.let { Ritmo.zona(it) })
            drawArc(cor, inicio - (i + 1) * cada + 2f, cada - 4f, false, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
        }
        if (fc != null) {
            val angulo = Math.toRadians((inicio - posicao(fc) * abertura).toDouble())
            val raio = size.width / 2
            drawCircle(Color.White, 3.5.dp.toPx(), Offset((raio + raio * cos(angulo)).toFloat(), (raio + raio * sin(angulo)).toFloat()))
        }
    }
}

private fun corDaZona(fc: Int?) = if (coloridas && fc != null) cores[Ritmo.zona(fc) - 1] else Color.White

/** O \uFE0E faz o coração respeitar a cor, em vez de virar figurinha vermelha. */
private const val CORACAO = "♥\uFE0E"

@Composable
private fun Campo(rotulo: String, valor: String, tamanho: Int, modifier: Modifier = Modifier, cor: Color = Color.White) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Pequeno(rotulo, tamanho = 10)
        Grande(valor, tamanho, cor)
    }
}

private val linha = Color(0xFF2A303B)

@Composable
private fun Divisor() = Box(Modifier.fillMaxWidth().height(1.dp).background(linha))

@Composable
private fun Dupla(esquerda: @Composable (Modifier) -> Unit, direita: @Composable (Modifier) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        esquerda(Modifier.weight(1f))
        Box(Modifier.width(1.dp).height(38.dp).background(linha))
        direita(Modifier.weight(1f))
    }
}

/** Principal: duração, distância e ritmo, com os batimentos sobre o arco das zonas. */
@Composable
private fun Campos(segundos: Int) {
    val c = CardioEmAndamento
    Box(Modifier.fillMaxSize()) {
        ArcoZonas(c.fc, 100f)
        Centro {
            Campo("Duração", Ritmo.relogio(segundos), 34)
            Divisor()
            Dupla({ Campo("Distância", quilometros(c.metros), 24, it) }, { Campo("Ritmo", ritmo(segundos), 22, it) })
            Divisor()
            Grande("$CORACAO ${c.fc ?: "—"}", 22, corDaZona(c.fc))
        }
    }
}

/** B: batimentos no alto, tempo grande e as zonas em volta. */
@Composable
private fun Zonas(segundos: Int) {
    val c = CardioEmAndamento
    val zona = c.fc?.let { Ritmo.zona(it) }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            repeat(5) { i ->
                val atual = zona == i + 1
                drawArc(corDoArco(i, zona), 142f + i * 52, 42f, false, style = Stroke((if (atual) 9.dp else 3.dp).toPx(), cap = StrokeCap.Round))
            }
        }
        Centro {
            Grande("$CORACAO ${c.fc ?: "—"}", 17, corDaZona(c.fc))
            Pequeno(zona?.let { "zona $it • ${nomesZonas[it - 1]}" } ?: "medindo", tamanho = 10)
            Grande(Ritmo.relogio(segundos), 40)
            Dupla(
                { Column(it, horizontalAlignment = Alignment.CenterHorizontally) { Grande(quilometros(c.metros), 20); Pequeno("km", tamanho = 10) } },
                { Column(it, horizontalAlignment = Alignment.CenterHorizontally) { Grande(ritmo(segundos), 20); Pequeno("ritmo /km", tamanho = 10) } },
            )
            Pequeno("${c.kcal ?: "—"} kcal", tamanho = 10)
        }
    }
}

/** C: quatro campos separados por linhas. */
@Composable
private fun Quatro(segundos: Int) {
    val c = CardioEmAndamento
    Centro {
        Campo("tempo", Ritmo.relogio(segundos), 30)
        Divisor()
        Dupla({ Campo("km", quilometros(c.metros), 26, it, azul) }, { Campo("ritmo", ritmo(segundos), 24, it) })
        Divisor()
        Grande("$CORACAO ${c.fc ?: "—"}", 26, if (coloridas) vermelho else Color.White)
        Pequeno(c.fc?.let { "zona ${Ritmo.zona(it)}" } ?: "medindo", tamanho = 10)
    }
}

/** A: tempo grande, distância em azul e o resto discreto. */
@Composable
private fun Simples(segundos: Int) {
    val c = CardioEmAndamento
    Centro {
        Pequeno(c.tipo ?: "", tamanho = 12)
        Grande(Ritmo.relogio(segundos), 40)
        Grande("${quilometros(c.metros)} km", 22, azul)
        Pequeno("${ritmo(segundos)} /km")
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Pequeno("$CORACAO ${c.fc ?: "—"}", coracao, 13)
            Pequeno("${c.kcal ?: "—"} kcal", tamanho = 13)
        }
    }
}

/** Batimentos grandes, com média, máxima e a zona no arco. */
@Composable
private fun Batimentos() {
    val c = CardioEmAndamento
    Box(Modifier.fillMaxSize()) {
        ArcoZonas(c.fc, 180f)
        Centro {
            Dupla({ Campo("FC média", "${c.fcMedia ?: "—"}", 18, it) }, { Campo("FC máx.", "${c.fcMax ?: "—"}", 18, it) })
            Divisor()
            Grande("${c.fc ?: "—"}", 46)
            Grande(CORACAO, 18, corDaZona(c.fc))
            Pequeno(c.fc?.let { "zona ${Ritmo.zona(it)} • ${nomesZonas[Ritmo.zona(it) - 1]}" } ?: "medindo", tamanho = 10)
        }
    }
}

/** Ritmo médio, cadência, passos e calorias. */
@Composable
private fun Resumo(segundos: Int) {
    val c = CardioEmAndamento
    Centro {
        Dupla({ Campo("Ritmo médio", ritmo(segundos), 20, it) }, { Campo("Cadência", "${c.cadencia ?: "—"}", 22, it) })
        Divisor()
        Dupla({ Campo("Passos", "${c.passos ?: "—"}", 22, it) }, { Campo("Calorias", "${c.kcal ?: "—"}", 22, it) })
        Divisor()
        Grande("$CORACAO ${c.fc ?: "—"}", 20, corDaZona(c.fc))
    }
}

/** D: o caminho desenhado enquanto se anda. */
@Composable
private fun Mapa(segundos: Int) {
    val c = CardioEmAndamento
    Centro {
        Grande(Ritmo.relogio(segundos), 20)
        Pequeno("$CORACAO ${c.fc ?: "—"}", coracao)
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
                drawCircle(apagado, 4.dp.toPx(), Offset(tela.first().first, tela.first().second))
                drawCircle(Color.White, 4.dp.toPx(), Offset(tela.last().first, tela.last().second))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Grande("${quilometros(c.metros)} km", 15)
            Grande(ritmo(segundos), 15)
        }
    }
}
