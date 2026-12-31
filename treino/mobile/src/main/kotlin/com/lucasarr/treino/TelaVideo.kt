package com.lucasarr.treino

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** O que está no editor de vídeo. */
class EdicaoDeVideo(val id: String, val cartaz: Cartaz)

/**
 * Monta o vídeo antes de gerar: a prévia roda sozinha; com uma ferramenta aberta ela para no
 * último quadro, onde tudo aparece. Os blocos se arrastam direto na prévia.
 */
@Composable
fun TelaVideo(edicao: EdicaoDeVideo, fechar: () -> Unit) {
    val context = LocalContext.current
    val cartaz = edicao.cartaz
    val destaque = Cores.destaque.toArgb()
    var op by remember {
        val nota = Repositorio.dados.registros.firstOrNull { it.id == edicao.id }
        mutableStateOf(nota?.video ?: OpcoesVideo(cor = destaque, frase = nota?.montagem?.frase?.ifBlank { null } ?: "Treino feito."))
    }
    var aberta by remember { mutableIntStateOf(-1) }
    var gerando by remember { mutableStateOf(false) }
    var quadro by remember { mutableIntStateOf(0) }
    val mapa = rememberMapa(cartaz.rota, Video.LARGURA * 2, Video.ALTURA * 2, 0.24, 0.28)
    val cena = remember(mapa) { mapa?.let { Video.Cena(context, cartaz, it, op) } }
    val parado = aberta >= 0 || gerando
    LaunchedEffect(parado, cena) {
        if (parado) quadro = Video.TOTAL - 1
        else {
            var inicio = 0L
            while (true) withFrameNanos { agora ->
                if (inicio == 0L) inicio = agora
                quadro = ((agora - inicio) * Video.QPS / 1_000_000_000L % Video.TOTAL).toInt()
            }
        }
    }
    fun sair() {
        Acoes.guardarVideo(edicao.id, op)
        fechar()
    }
    BackHandler { if (aberta >= 0) aberta = -1 else sair() }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::sair) { Icon(Icons.Filled.Close, "Fechar") }
            Box(Modifier.weight(1f))
            TextButton(onClick = { Acoes.guardarVideo(edicao.id, op); gerando = true }, enabled = cena != null) { Text("Gerar vídeo") }
        }
        Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            if (cena == null) CircularProgressIndicator(color = Cores.destaque)
            else Canvas(
                Modifier.aspectRatio(9f / 16, matchHeightConstraintsFirst = true)
                    .semantics { contentDescription = "Prévia do vídeo" }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val toque = awaitFirstDown()
                            val y = toque.position.y / size.height
                            // Move o bloco que estiver mais perto de onde o dedo começou.
                            val alvo = listOfNotNull(
                                0 to Video.TOPO + op.topoY, 1 to Video.NUMEROS + op.numerosY,
                                (2 to Video.FRASE + op.fraseY).takeIf { op.frase.isNotBlank() },
                            ).minBy { abs(it.second - y) }.first
                            do {
                                val evento = awaitPointerEvent()
                                val dy = evento.calculatePan().y / size.height
                                op = op.copy(tamanho = (op.tamanho * evento.calculateZoom()).coerceIn(0.6f, 1.4f))
                                op = when (alvo) {
                                    0 -> op.copy(topoY = (op.topoY + dy).coerceIn(-0.04f, 0.7f))
                                    1 -> op.copy(numerosY = (op.numerosY + dy).coerceIn(-0.75f, 0.03f))
                                    else -> op.copy(fraseY = (op.fraseY + dy).coerceIn(-0.7f, 0.14f))
                                }
                                evento.changes.forEach { it.consume() }
                            } while (evento.changes.any { it.pressed })
                        }
                    },
            ) {
                // Ler as escolhas e o quadro aqui faz a prévia se redesenhar quando mudam.
                cena.opcoes = op
                val atual = quadro
                drawIntoCanvas {
                    val c = it.nativeCanvas
                    c.save()
                    c.scale(size.width / Video.LARGURA, size.height / Video.ALTURA)
                    c.clipRect(0f, 0f, Video.LARGURA.toFloat(), Video.ALTURA.toFloat())
                    cena.desenhar(c, atual)
                    c.restore()
                }
            }
        }
        if (aberta >= 0) Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (aberta) {
                0 -> {
                    val todos = listOfNotNull("Nome e data", "Distância", "Tempo", "Ritmo /km", cartaz.kcal?.let { "Calorias" }, cartaz.fcMedia?.let { "BPM médio" })
                    val marcados = op.campos ?: todos
                    Fila {
                        todos.forEach { nome ->
                            FilterChip(nome in marcados, { op = op.copy(campos = if (nome in marcados) marcados - nome else marcados + nome) }, { Text(nome) })
                        }
                    }
                    TextButton(onClick = { op = op.copy(campos = null, topoY = 0f, numerosY = 0f, fraseY = 0f, tamanho = 1f) }) { Text("Voltar ao original") }
                }
                1 -> {
                    Fila {
                        Montagem.mapas.forEachIndexed { i, nome ->
                            if (i > 0) FilterChip(op.mapa == i, { op = op.copy(mapa = i) }, { Text("Mapa ${nome.lowercase()}") })
                        }
                    }
                    Fila {
                        FilterChip(op.inclinado, { op = op.copy(inclinado = true) }, { Text("Inclinado") })
                        FilterChip(!op.inclinado, { op = op.copy(inclinado = false) }, { Text("Visto de cima") })
                    }
                    FileiraDeCores(op.cor) { op = op.copy(cor = it) }
                }
                else -> {
                    Fila {
                        FilterChip(op.frase.isBlank(), { op = op.copy(frase = "") }, { Text("Sem frase") })
                        frasesDe(cartaz).forEach { f -> FilterChip(op.frase == f, { op = op.copy(frase = f) }, { Text(f) }) }
                    }
                    OutlinedTextField(op.frase, { op = op.copy(frase = it.take(40)) }, Modifier.fillMaxWidth(), placeholder = { Text("Ou escreva a sua") }, singleLine = true)
                }
            }
        }
        BarraDeFerramentas(listOf("Dados" to Icons.AutoMirrored.Filled.List, "Visual" to Icons.Filled.Star, "Frase" to Icons.Filled.Edit), aberta) { aberta = it }
    }
    if (gerando) DialogoVideo(cartaz, op) { gerando = false }
}
