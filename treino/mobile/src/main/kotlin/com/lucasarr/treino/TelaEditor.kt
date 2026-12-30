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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

/** Monta a foto com os dados do treino: arrasta, aumenta com dois dedos e escolhe o que aparece. */
@Composable
fun TelaEditor(cartaz: Cartaz, fechar: () -> Unit) {
    val context = LocalContext.current
    val desenho = remember { Desenho(context) }
    var foto by remember { mutableStateOf<Bitmap?>(Postagem.foto) }
    var m by remember { mutableStateOf(Montagem.inicial(cartaz)) }
    var formato by remember { mutableStateOf(Formato.STORIES) }
    var parte by remember { mutableIntStateOf(1) }
    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) abrirFoto(context, uri)?.let { foto = it }
    }
    BackHandler(onBack = fechar)
    fun pronta() = desenho.imagem(Modelo.MONTAGEM, formato, cartaz, foto, m.cor, montagem = m)

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = fechar) { Icon(Icons.Filled.Close, "Fechar") }
            Text("Montar foto", Modifier.weight(1f).padding(start = 6.dp), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            TextButton(onClick = { escolher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Text(if (foto == null) "Escolher foto" else "Trocar foto")
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            val imagem = remember(m, foto, formato) { desenho.imagem(Modelo.MONTAGEM, formato, cartaz, foto, m.cor, 0.35f, m).asImageBitmap() }
            Image(
                imagem, "Sua montagem",
                Modifier.aspectRatio(formato.largura.toFloat() / formato.altura, matchHeightConstraintsFirst = true)
                    .pointerInput(formato) {
                        awaitEachGesture {
                            val toque = awaitFirstDown()
                            // Pega o que estiver mais perto do dedo: os dados ou a frase.
                            fun longe(x: Float, y: Float) = (toque.position - Offset(x * size.width, y * size.height)).getDistance()
                            val frase = m.frase.isNotBlank() && longe(m.fraseX, m.fraseY) < longe(m.dadosX, m.dadosY)
                            do {
                                val evento = awaitPointerEvent()
                                val anda = evento.calculatePan()
                                val zoom = evento.calculateZoom()
                                val dx = anda.x / size.width
                                val dy = anda.y / size.height
                                m = if (frase) m.copy(
                                    fraseX = (m.fraseX + dx).coerceIn(0.1f, 0.9f), fraseY = (m.fraseY + dy).coerceIn(0.05f, 0.95f),
                                    fraseTamanho = (m.fraseTamanho * zoom).coerceIn(0.4f, 2.2f),
                                ) else m.copy(
                                    dadosX = (m.dadosX + dx).coerceIn(0.1f, 0.9f), dadosY = (m.dadosY + dy).coerceIn(0.08f, 0.94f),
                                    dadosTamanho = (m.dadosTamanho * zoom).coerceIn(0.4f, 2.2f),
                                )
                                evento.changes.forEach { it.consume() }
                            } while (evento.changes.any { it.pressed })
                        }
                    },
            )
        }
        Seletor(listOf(0 to "Modelo", 1 to "Dados", 2 to "Frase"), parte) { parte = it }
        Column(Modifier.fillMaxWidth().height(108.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when (parte) {
                0 -> {
                    Fila {
                        Formato.entries.forEach { f -> FilterChip(formato == f, { formato = f }, { Text(f.nome) }) }
                        Montagem.letras.forEachIndexed { i, nome -> FilterChip(m.letra == i, { m = m.copy(letra = i) }, { Text(nome) }) }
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
                1 -> {
                    Fila {
                        camposDe(cartaz).forEach { (nome, _) ->
                            FilterChip(nome in m.campos, { m = m.copy(campos = if (nome in m.campos) m.campos - nome else m.campos + nome) }, { Text(nome) })
                        }
                    }
                    Suave("Na foto: arraste para mover, dois dedos para aumentar.")
                }
                else -> {
                    Fila {
                        FilterChip(m.frase.isBlank(), { m = m.copy(frase = "") }, { Text("Sem frase") })
                        frasesDe(cartaz).forEach { f -> FilterChip(m.frase == f, { m = m.copy(frase = f) }, { Text(f) }) }
                    }
                    OutlinedTextField(m.frase, { m = m.copy(frase = it.take(60)) }, Modifier.fillMaxWidth(), placeholder = { Text("Ou escreva a sua") }, singleLine = true)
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
