package com.lucasarr.treino

import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** O que o editor está arrumando. */
class Edicao(val id: String, val cartaz: Cartaz, val modelo: Modelo, val montagem: Montagem?, val foto: Bitmap?)

/** Um editor só, para todos os estilos: foto, dados, frase e cor. */
@Composable
fun TelaEditor(edicao: Edicao, fechar: () -> Unit) {
    val context = LocalContext.current
    val cartaz = edicao.cartaz
    val desenho = remember { Desenho(context) }
    var foto by remember { mutableStateOf(edicao.foto) }
    var mudouFoto by remember { mutableStateOf(false) }
    var modelo by remember { mutableStateOf(edicao.modelo) }
    var m by remember { mutableStateOf(edicao.montagem ?: montagemDe(edicao.modelo)) }
    var formato by remember { mutableStateOf(Formato.STORIES) }
    var parte by remember { mutableIntStateOf(0) }
    val mapa = rememberMapa(cartaz.rota, formato.largura, formato.altura)
    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) abrirFoto(context, uri)?.let {
            foto = it
            mudouFoto = true
            // Foto nova começa centralizada e aparece no lugar do mapa.
            m = m.copy(fotoZoom = 1f, fotoX = 0f, fotoY = 0f, fotoGiro = 0, mapa = 0)
        }
    }
    fun pedirFoto() = escolher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    fun sair() {
        if (mudouFoto) FotoDiario.salvar(context, edicao.id, foto)
        val nota = Repositorio.dados.registros.firstOrNull { it.id == edicao.id }
        Acoes.anotar(edicao.id, nota?.texto.orEmpty(), nota?.local.orEmpty(), modelo.ordinal, m)
        fechar()
    }
    BackHandler(onBack = ::sair)
    fun pronta() = desenho.imagem(modelo, formato, cartaz, foto, m.cor, montagem = m, mapa = mapa)

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::sair) { Icon(Icons.Filled.Close, "Fechar") }
            Text("Editar imagem", Modifier.weight(1f).padding(start = 6.dp), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            TextButton(onClick = ::sair) { Text("Pronto") }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val imagem = remember(modelo, m, foto, formato, mapa) {
                desenho.imagem(modelo, formato, cartaz, foto, m.cor, 0.35f, m, mapa).asImageBitmap()
            }
            // A aba aberta diz o que o dedo move: a foto, a frase ou os dados.
            val alvo by rememberUpdatedState(parte)
            Image(
                imagem, "Sua imagem",
                Modifier.aspectRatio(formato.largura.toFloat() / formato.altura, matchHeightConstraintsFirst = true)
                    .background(Cores.botao)
                    .pointerInput(formato) {
                        awaitEachGesture {
                            awaitFirstDown()
                            do {
                                val evento = awaitPointerEvent()
                                val anda: Offset = evento.calculatePan()
                                val zoom = evento.calculateZoom()
                                val dx = anda.x / size.width
                                val dy = anda.y / size.height
                                when (alvo) {
                                    1 -> foto?.let { f ->
                                        val novo = m.copy(fotoZoom = (m.fotoZoom * zoom).coerceIn(1f, 4f))
                                        val (fx, fy) = folgaDaFoto(f, formato, novo)
                                        m = novo.copy(
                                            fotoX = (novo.fotoX + dx).coerceIn(-fx.coerceAtLeast(0f), fx.coerceAtLeast(0f)),
                                            fotoY = (novo.fotoY + dy).coerceIn(-fy.coerceAtLeast(0f), fy.coerceAtLeast(0f)),
                                        )
                                    }
                                    3 -> m = m.copy(
                                        fraseX = (m.fraseX + dx).coerceIn(0.1f, 0.9f), fraseY = (m.fraseY + dy).coerceIn(0.05f, 0.95f),
                                        fraseTamanho = (m.fraseTamanho * zoom).coerceIn(0.4f, 2.2f),
                                    )
                                    else -> m = m.copy(
                                        dadosX = (m.dadosX + dx).coerceIn(0.1f, 0.9f), dadosY = (m.dadosY + dy).coerceIn(0.05f, 0.95f),
                                        dadosTamanho = (m.dadosTamanho * zoom).coerceIn(0.4f, 2.2f),
                                    )
                                }
                                evento.changes.forEach { it.consume() }
                            } while (evento.changes.any { it.pressed })
                        }
                    },
            )
        }
        Seletor(listOf(0 to "Modelo", 1 to "Foto", 2 to "Dados", 3 to "Frase"), parte) { parte = it }
        Column(Modifier.fillMaxWidth().height(if (parte == 0 && modelo == Modelo.MAPA && cartaz.rota.size > 1) 190.dp else 150.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when (parte) {
                0 -> {
                    Fila {
                        Modelo.entries.forEach { novo ->
                            // Trocar de estilo mantém a foto e devolve os dados ao lugar.
                            FilterChip(modelo == novo, {
                                val frase = if (novo == Modelo.MONTAGEM && m.frase.isBlank()) "Treino feito." else m.frase
                                modelo = novo
                                m = m.copy(dadosX = 0.5f, dadosY = 0.5f, dadosTamanho = 1f, frase = frase, fraseX = 0.5f, fraseY = alturaDaFrase(novo))
                            }, { Text(novo.nome) })
                        }
                    }
                    Fila {
                        Formato.entries.forEach { f -> FilterChip(formato == f, { formato = f }, { Text(f.nome) }) }
                    }
                    if (modelo == Modelo.MAPA && cartaz.rota.size > 1) Fila {
                        Montagem.mapas.forEachIndexed { i, nome ->
                            val marcado = if (m.mapa < 0) i == (if (foto == null) 3 else 0) else m.mapa == i
                            FilterChip(marcado, { m = m.copy(mapa = i) }, { Text(nome) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        listOf(0xFFFFFFFF.toInt(), Cores.destaque.toArgb(), 0xFFFF3B47.toInt(), 0xFFFFD54A.toInt(), 0xFF3D8BFF.toInt()).distinct().forEach { cor ->
                            Box(
                                Modifier.size(34.dp).background(Color(cor), CircleShape)
                                    .border(3.dp, if (m.cor == cor) Cores.suave else Color.Transparent, CircleShape)
                                    .clickable { m = m.copy(cor = cor) },
                            )
                        }
                    }
                }
                1 -> if (foto == null) BotaoMenor("Escolher foto", Modifier.fillMaxWidth()) { pedirFoto() }
                else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotaoMenor("Trocar", Modifier.weight(1f)) { pedirFoto() }
                        BotaoMenor("Girar", Modifier.weight(1f)) { m = m.copy(fotoGiro = (m.fotoGiro + 1) % 4, fotoX = 0f, fotoY = 0f) }
                        BotaoMenor("Tirar", Modifier.weight(1f)) { foto = null; mudouFoto = true }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Suave("Luz", Modifier.padding(end = 10.dp))
                        Slider(m.fotoLuz, { m = m.copy(fotoLuz = it) }, Modifier.weight(1f), valueRange = -0.6f..0.4f)
                    }
                    Suave("Arraste para cortar; dois dedos para aproximar.")
                }
                2 -> {
                    val marcados = marcados(cartaz, m)
                    Fila {
                        camposDe(cartaz).forEach { (nome, _) ->
                            FilterChip(nome in marcados, { m = m.copy(campos = if (nome in marcados) marcados - nome else marcados + nome) }, { Text(nome) })
                        }
                    }
                    Suave("Arraste os dados na imagem; dois dedos para o tamanho.")
                    TextButton(onClick = { m = m.copy(dadosX = 0.5f, dadosY = 0.5f, dadosTamanho = 1f, campos = null) }) { Text("Voltar ao original") }
                }
                else -> {
                    Fila {
                        FilterChip(m.frase.isBlank(), { m = m.copy(frase = "") }, { Text("Sem frase") })
                        frasesDe(cartaz).forEach { f -> FilterChip(m.frase == f, { m = m.copy(frase = f) }, { Text(f) }) }
                    }
                    OutlinedTextField(m.frase, { m = m.copy(frase = it.take(60)) }, Modifier.fillMaxWidth(), placeholder = { Text("Ou escreva a sua") }, singleLine = true)
                    Fila { Montagem.letras.forEachIndexed { i, nome -> FilterChip(m.letra == i, { m = m.copy(letra = i) }, { Text(nome) }) } }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            if (Build.VERSION.SDK_INT >= 29) BotaoMenor("Baixar imagem", Modifier.weight(1f)) {
                Repositorio.aviso = if (salvarNaGaleria(context, pronta())) "Imagem baixada. Está na galeria, na pasta Treino." else "Não consegui baixar a imagem."
            }
            BotaoMenor("Compartilhar", Modifier.weight(1f)) { compartilhar(context, pronta()) }
        }
    }
}

@Composable
private fun Fila(conteudo: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { conteudo() }
}
