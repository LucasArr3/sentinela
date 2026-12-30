package com.lucasarr.treino

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File

/** Fotos do diário: ficam só neste celular, uma por atividade. */
object FotoDiario {
    var versao by mutableIntStateOf(0)
        private set

    private fun arquivo(context: Context, id: String) = File(File(context.filesDir, "diario").apply { mkdirs() }, "$id.jpg")

    fun ler(context: Context, id: String): Bitmap? =
        arquivo(context, id).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    fun salvar(context: Context, id: String, foto: Bitmap?) {
        if (foto == null) arquivo(context, id).delete()
        else arquivo(context, id).outputStream().use { foto.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        versao++
    }
}

/** Uma atividade do diário: treino de musculação ou cardio. */
private class Feito(val id: String, val titulo: String, val quando: Long, val numeros: List<Pair<String, String>>, val rota: String = "")

private fun feitos(d: Dados): List<Feito> {
    val series = d.series.filter { !it.apagada && it.numero > 0 }.groupBy { it.sessaoId }
    val treinos = d.sessoes.filter { !it.apagada && it.fim != null }.map { s ->
        val doDia = series[s.id].orEmpty()
        Feito(
            s.id, d.tituloDe(s.letra), s.inicio,
            listOf(
                "${((s.fim ?: s.inicio) - s.inicio) / 60000}" to "min",
                "${doDia.size}" to "séries",
                "${doDia.sumOf { it.cargaKg * it.reps }.toInt()}" to "kg",
            ),
        )
    }
    val cardios = d.cardios.filter { !it.apagado }.map { c ->
        Feito(
            c.id, Atividades.rotulo(c.tipo), c.data,
            listOfNotNull(
                c.km?.let { numero(it) to "km" },
                Ritmo.relogio(c.duracaoSegundos) to "tempo",
                Ritmo.porKm(c.duracaoSegundos, c.km?.times(1000))?.let { it to "por km" },
            ),
            c.rota,
        )
    }
    return (treinos + cardios).sortedByDescending { it.quando }
}

@Composable
private fun Numeros(lista: List<Pair<String, String>>) {
    Row(Modifier.fillMaxWidth()) {
        lista.forEach { (valor, rotulo) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(valor, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                Text(rotulo, color = Cores.suave, fontSize = 12.sp)
            }
        }
    }
}

private fun cartazDe(d: Dados, id: String): Cartaz? =
    d.sessoes.firstOrNull { it.id == id }?.let { Cartaz.de(d, it) } ?: d.cardios.firstOrNull { it.id == id }?.let { Cartaz.de(it) }

@Composable
private fun rememberArte(cartaz: Cartaz?, arte: Int, foto: Bitmap?, escala: Float): ImageBitmap? {
    val context = LocalContext.current
    val cor = 0xFFFFFFFF.toInt()
    return remember(cartaz, arte, foto, escala) {
        val modelo = Modelo.entries.getOrNull(arte)
        if (cartaz == null || modelo == null) null
        else Desenho(context).imagem(modelo, Formato.FEED, cartaz, foto, cor, escala).asImageBitmap()
    }
}

@Composable
private fun Arte(imagem: ImageBitmap) {
    Image(imagem, "Arte do treino", Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(12.dp)).background(Color.Black), contentScale = ContentScale.Fit)
}

@Composable
private fun Miniatura(cartaz: Cartaz?, arte: Int, foto: Bitmap?, marcada: Boolean, aoTocar: () -> Unit) {
    val imagem = rememberArte(cartaz, arte, foto, 0.12f)
    Box(
        Modifier.width(72.dp).height(90.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black)
            .border(2.dp, if (marcada) Cores.destaque else Cores.botao, RoundedCornerShape(10.dp)).clickable(onClick = aoTocar),
        contentAlignment = Alignment.Center,
    ) {
        if (imagem != null) Image(imagem, Modelo.entries[arte].nome, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        else Text("Sem\narte", color = Cores.suave, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Retrato(imagem: ImageBitmap) {
    Image(imagem, "Foto do treino", Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
}

@Composable
private fun Caminho(rota: String) {
    val pontos = remember(rota) { Rota.decodificar(rota) }
    if (pontos.size > 1) DesenhoDaRota(pontos, Modifier.fillMaxWidth().height(160.dp).padding(14.dp))
}

/** O registro pessoal de tudo que foi feito, do mais novo para o mais antigo. */
@Composable
fun TelaDiario() {
    val context = LocalContext.current
    val d = Repositorio.dados
    val lista = remember(d) { feitos(d) }
    var mostrar by rememberSaveable { mutableIntStateOf(20) }
    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (lista.isEmpty()) item { Suave("Seus treinos e cardios aparecem aqui, com foto e anotação.") }
        items(lista.take(mostrar), key = { it.id }) { f ->
            val nota = d.registros.firstOrNull { it.id == f.id }
            val foto = remember(f.id, FotoDiario.versao) { FotoDiario.ler(context, f.id) }
            Cartao(Modifier.clickable { Postagem.oferecer = f.id }) {
                Column {
                    Text(f.titulo, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Suave(listOfNotNull(data(diaDe(f.quando)), nota?.local?.ifBlank { null }).joinToString(" • "))
                }
                nota?.texto?.ifBlank { null }?.let { Text(it, fontSize = 15.sp) }
                val cartaz = remember(d, f.id) { if ((nota?.arte ?: -1) >= 0) cartazDe(d, f.id) else null }
                val arte = rememberArte(cartaz, nota?.arte ?: -1, foto, 0.5f)
                if (arte != null) Arte(arte) else {
                    foto?.let { Retrato(it.asImageBitmap()) }
                    Caminho(f.rota)
                    Numeros(f.numeros)
                }
            }
        }
        if (lista.size > mostrar) item { BotaoMenor("Ver mais", Modifier.fillMaxWidth()) { mostrar += 20 } }
    }
}

/** Abre ao concluir um treino ou ao tocar num item do diário. */
@Composable
fun TelaRegistrar(id: String, fechar: () -> Unit) {
    val context = LocalContext.current
    val d = Repositorio.dados
    val feito = remember(id) { feitos(Repositorio.dados).firstOrNull { it.id == id } }
    BackHandler(onBack = fechar)
    if (feito == null) {
        fechar()
        return
    }
    val nota = remember(id) { Repositorio.dados.registros.firstOrNull { it.id == id } }
    var texto by rememberSaveable(id) { mutableStateOf(nota?.texto.orEmpty()) }
    var local by rememberSaveable(id) { mutableStateOf(nota?.local.orEmpty()) }
    var foto by remember(id) { mutableStateOf(FotoDiario.ler(context, id)) }
    var mudouFoto by remember(id) { mutableStateOf(false) }
    var arte by rememberSaveable(id) { mutableIntStateOf(nota?.arte ?: -1) }
    val cartaz = remember(id) { cartazDe(Repositorio.dados, id) }
    val lugares = d.registros.sortedByDescending { it.atualizadoEm }.map { it.local }.filter { it.isNotBlank() }.distinct().take(4)

    fun usar(uri: Uri) {
        abrirFoto(context, uri)?.let { foto = it; mudouFoto = true }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { usar(it) } }
    val daCamera = remember {
        val pasta = File(context.cacheDir, "postar").apply { mkdirs() }
        FileProvider.getUriForFile(context, "com.lucasarr.treino.arquivos", File(pasta, "camera.jpg"))
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tirou -> if (tirou) usar(daCamera) }

    fun guardar() {
        Acoes.anotar(id, texto, local, arte)
        if (mudouFoto) FotoDiario.salvar(context, id, foto)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(feito.titulo, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                Suave(data(diaDe(feito.quando)))
            }
            TextButton(onClick = fechar) { Text("Fechar") }
        }
        val escolhida = rememberArte(cartaz, arte, foto, 0.5f)
        if (escolhida != null) Arte(escolhida) else {
            Numeros(feito.numeros)
            Caminho(feito.rota)
            foto?.let { Retrato(remember(it) { it.asImageBitmap() }) }
        }
        Suave("Escolha a arte: percurso ou músculos, placar, ficha e outras.")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (-1 until Modelo.entries.size).forEach { i -> Miniatura(cartaz, i, foto, arte == i) { arte = i } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotaoMenor("Tirar foto", Modifier.weight(1f)) {
                runCatching { camera.launch(daCamera) }.onFailure { Repositorio.aviso = "Não achei um aplicativo de câmera." }
            }
            BotaoMenor("Galeria", Modifier.weight(1f)) {
                galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
        }
        if (foto != null) TextButton(onClick = { foto = null; mudouFoto = true }) { Text("Tirar a foto do registro", color = Cores.suave) }
        OutlinedTextField(texto, { texto = it.take(500) }, Modifier.fillMaxWidth(), label = { Text("Como foi?") }, minLines = 3)
        OutlinedTextField(local, { local = it.take(60) }, Modifier.fillMaxWidth(), label = { Text("Onde?") }, singleLine = true)
        if (lugares.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            lugares.forEach { FilterChip(selected = local == it, onClick = { local = it }, label = { Text(it) }) }
        }
        BotaoGrande("Salvar no diário") { guardar(); fechar() }
        BotaoMenor("Salvar e compartilhar", Modifier.fillMaxWidth()) {
            guardar()
            Postagem.foto = foto
            Postagem.pagina = maxOf(arte, 0)
            Postagem.cartaz = cartazDe(Repositorio.dados, id)
            fechar()
        }
    }
}
