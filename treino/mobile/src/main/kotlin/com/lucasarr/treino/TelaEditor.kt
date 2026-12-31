package com.lucasarr.treino

import kotlin.math.abs
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.List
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** O que o editor está arrumando. */
class Edicao(val id: String, val cartaz: Cartaz, val modelo: Modelo, val montagem: Montagem?, val foto: Bitmap?)

/** As ferramentas do editor; só a que for tocada aparece. */
private enum class Ferramenta(val nome: String, val icone: ImageVector) {
    ESTILO("Estilo", Icons.Filled.Star),
    FUNDO("Fundo", Icons.Filled.Place),
    DADOS("Dados", Icons.AutoMirrored.Filled.List),
    FRASE("Frase", Icons.Filled.Edit),
}

/**
 * Um editor só, para todos os estilos. A imagem ocupa a tela; os dados e a frase são arrastados
 * direto nela. Com o fundo aberto, o dedo move a foto.
 */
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
    var aberta by remember { mutableStateOf<Ferramenta?>(null) }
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
    BackHandler { if (aberta != null) aberta = null else sair() }
    fun pronta() = desenho.imagem(modelo, formato, cartaz, foto, m.cor, montagem = m, mapa = mapa)
    fun trocarEstilo(novo: Modelo) {
        // A foto e a frase ficam; os dados voltam ao lugar.
        val frase = if (novo == Modelo.MONTAGEM && m.frase.isBlank()) "Treino feito." else m.frase
        modelo = novo
        m = m.copy(dadosX = 0.5f, dadosY = 0.5f, dadosTamanho = 1f, frase = frase, fraseX = 0.5f, fraseY = alturaDaFrase(novo))
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::sair) { Icon(Icons.Filled.Close, "Fechar") }
            Box(Modifier.weight(1f))
            TextButton(onClick = { formato = Formato.entries[(formato.ordinal + 1) % Formato.entries.size] }) { Text("${formato.nome} ▾", color = Cores.suave) }
            if (Build.VERSION.SDK_INT >= 29) TextButton(onClick = {
                Repositorio.aviso = if (salvarNaGaleria(context, pronta())) "Imagem baixada. Está na galeria, na pasta Treino." else "Não consegui baixar a imagem."
            }) { Text("Baixar") }
            IconButton(onClick = { compartilhar(context, pronta()) }) { Icon(Icons.Filled.Share, "Compartilhar", tint = Cores.destaque) }
        }
        Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            val imagem = remember(modelo, m, foto, formato, mapa) {
                desenho.imagem(modelo, formato, cartaz, foto, m.cor, 0.35f, m, mapa).asImageBitmap()
            }
            val fundoAberto by rememberUpdatedState(aberta == Ferramenta.FUNDO)
            Image(
                imagem, "Sua imagem",
                Modifier.aspectRatio(formato.largura.toFloat() / formato.altura, matchHeightConstraintsFirst = true)
                    .background(Cores.botao)
                    .pointerInput(formato) {
                        awaitEachGesture {
                            val toque = awaitFirstDown()
                            // Quem começa em cima da frase move a frase; no resto, os dados.
                            val naFrase = m.frase.isNotBlank() && abs(toque.position.y / size.height - m.fraseY) < 0.08f
                            do {
                                val evento = awaitPointerEvent()
                                val anda: Offset = evento.calculatePan()
                                val zoom = evento.calculateZoom()
                                val dx = anda.x / size.width
                                val dy = anda.y / size.height
                                val atual = foto
                                when {
                                    fundoAberto -> if (atual != null) {
                                        val novo = m.copy(fotoZoom = (m.fotoZoom * zoom).coerceIn(1f, 4f))
                                        val (fx, fy) = folgaDaFoto(atual, formato, novo)
                                        m = novo.copy(
                                            fotoX = (novo.fotoX + dx).coerceIn(-fx.coerceAtLeast(0f), fx.coerceAtLeast(0f)),
                                            fotoY = (novo.fotoY + dy).coerceIn(-fy.coerceAtLeast(0f), fy.coerceAtLeast(0f)),
                                        )
                                    }
                                    naFrase -> m = m.copy(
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
        aberta?.let { qual ->
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (qual) {
                    Ferramenta.ESTILO -> {
                        // Miniaturas no lugar de nomes: escolhe-se olhando.
                        val miniaturas = remember(foto, mapa, m.cor, formato) {
                            Modelo.entries.map { desenho.imagem(it, formato, cartaz, foto, m.cor, 0.09f, montagemDe(it).copy(cor = m.cor), mapa).asImageBitmap() }
                        }
                        Fila {
                            Modelo.entries.forEachIndexed { i, novo ->
                                Image(
                                    miniaturas[i], novo.nome,
                                    Modifier.height(96.dp).aspectRatio(formato.largura.toFloat() / formato.altura)
                                        .border(2.dp, if (modelo == novo) Cores.destaque else Cores.botao)
                                        .background(Cores.cartao).clickable { trocarEstilo(novo) },
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            listOf(0xFFFFFFFF.toInt(), Cores.destaque.toArgb(), 0xFFFF3B47.toInt(), 0xFFFFD54A.toInt(), 0xFF3D8BFF.toInt()).distinct().forEach { cor ->
                                Box(
                                    Modifier.size(30.dp).background(Color(cor), CircleShape)
                                        .border(3.dp, if (m.cor == cor) Cores.suave else Color.Transparent, CircleShape)
                                        .clickable { m = m.copy(cor = cor) },
                                )
                            }
                        }
                    }
                    Ferramenta.FUNDO -> {
                        val temCaminho = cartaz.rota.size > 1
                        Fila {
                            FilterChip(foto != null && m.mapa <= 0, { if (foto == null) pedirFoto() else m = m.copy(mapa = 0) }, { Text("Foto") })
                            if (temCaminho) Montagem.mapas.forEachIndexed { i, nome ->
                                val marcado = modelo == Modelo.MAPA && (if (m.mapa < 0) i == (if (foto == null) 3 else -1) else m.mapa == i && i > 0)
                                if (i > 0) FilterChip(marcado, {
                                    if (modelo != Modelo.MAPA) trocarEstilo(Modelo.MAPA)
                                    m = m.copy(mapa = i)
                                }, { Text("Mapa ${nome.lowercase()}") })
                            }
                        }
                        if (foto != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { pedirFoto() }) { Text("Trocar") }
                                TextButton(onClick = { m = m.copy(fotoGiro = (m.fotoGiro + 1) % 4, fotoX = 0f, fotoY = 0f) }) { Text("Girar") }
                                TextButton(onClick = { foto = null; mudouFoto = true }) { Text("Tirar") }
                                Slider(m.fotoLuz, { m = m.copy(fotoLuz = it) }, Modifier.weight(1f).padding(start = 8.dp), valueRange = -0.6f..0.4f)
                            }
                            Suave("Arraste a foto para cortar; dois dedos aproximam.")
                        }
                    }
                    Ferramenta.DADOS -> {
                        val marcados = marcados(cartaz, m)
                        Fila {
                            camposDe(cartaz).forEach { (nome, _) ->
                                FilterChip(nome in marcados, { m = m.copy(campos = if (nome in marcados) marcados - nome else marcados + nome) }, { Text(nome) })
                            }
                        }
                        TextButton(onClick = { m = m.copy(dadosX = 0.5f, dadosY = 0.5f, dadosTamanho = 1f, campos = null) }) { Text("Voltar ao original") }
                    }
                    Ferramenta.FRASE -> {
                        Fila {
                            FilterChip(m.frase.isBlank(), { m = m.copy(frase = "") }, { Text("Sem frase") })
                            frasesDe(cartaz).forEach { f -> FilterChip(m.frase == f, { m = m.copy(frase = f) }, { Text(f) }) }
                        }
                        OutlinedTextField(m.frase, { m = m.copy(frase = it.take(60)) }, Modifier.fillMaxWidth(), placeholder = { Text("Ou escreva a sua") }, singleLine = true)
                        Fila { Montagem.letras.forEachIndexed { i, nome -> FilterChip(m.letra == i, { m = m.copy(letra = i) }, { Text(nome) }) } }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Ferramenta.entries.forEach { f ->
                val cor = if (aberta == f) Cores.destaque else Cores.suave
                Column(
                    Modifier.weight(1f).clickable { aberta = if (aberta == f) null else f }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(f.icone, null, Modifier.size(22.dp), tint = cor)
                    Text(f.nome, color = cor, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun Fila(conteudo: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { conteudo() }
}
