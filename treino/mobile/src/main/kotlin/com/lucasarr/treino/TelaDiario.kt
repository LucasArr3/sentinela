package com.lucasarr.treino

import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.graphics.toArgb
import android.os.Build
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
internal class Feito(val id: String, val titulo: String, val quando: Long, val numeros: List<Pair<String, String>>, val rota: String = "") {
    /** Trazido do Hevy; o id guarda a origem. */
    val origem: String? get() = when {
        id.startsWith("hevy-") -> "Hevy"
        id.startsWith("saude-") -> "Conexão Saúde"
        else -> null
    }
}

internal fun feitos(d: Dados): List<Feito> {
    val series = d.series.filter { !it.apagada && it.numero > 0 }.groupBy { it.sessaoId }
    val treinos = d.sessoes.filter { !it.apagada && it.fim != null }.map { s ->
        val doDia = series[s.id].orEmpty()
        Feito(
            s.id, d.tituloDe(s.letra), s.inicio,
            listOf(
                "${((s.fim ?: s.inicio) - s.inicio) / 60000}" to "min",
                "${doDia.size}" to if (doDia.size == 1) "série" else "séries",
                milhar(doDia.sumOf { it.cargaKg * it.reps }) to "kg",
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
private fun rememberArte(cartaz: Cartaz?, arte: Int, foto: Bitmap?, montagem: Montagem?, mapa: MapaPronto?, escala: Float): ImageBitmap? {
    val context = LocalContext.current
    return remember(cartaz, arte, foto, montagem, mapa, escala) {
        val modelo = Modelo.entries.getOrNull(arte)
        if (cartaz == null || modelo == null) null
        else Desenho(context).imagem(modelo, Formato.FEED, cartaz, foto, montagem?.cor ?: -1, escala, montagem, mapa).asImageBitmap()
    }
}

@Composable
private fun Arte(imagem: ImageBitmap) {
    Image(imagem, "Arte do treino", Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(12.dp)).background(Color.Black), contentScale = ContentScale.Fit)
}

@Composable
private fun Retrato(imagem: ImageBitmap) {
    Image(imagem, "Foto do treino", Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
}

/** O caminho sobre as ruas; sem internet, só o traçado. */
@Composable
private fun Caminho(rota: String) {
    val pontos = remember(rota) { Rota.decodificar(rota) }
    if (pontos.size < 2) return
    val mapa = rememberMapa(pontos, 1080, 560, 0.08, 0.08)
    val cor = Cores.destaque.toArgb()
    if (mapa == null) DesenhoDaRota(pontos, Modifier.fillMaxWidth().height(160.dp).padding(14.dp))
    else {
        val imagem = remember(mapa, cor) {
            val b = Bitmap.createBitmap(1080, 560, Bitmap.Config.ARGB_8888)
            mapa.pintar(android.graphics.Canvas(b), 1080f, 560f, 3, cor)
            b.asImageBitmap()
        }
        Column {
            Image(imagem, "Mapa do caminho", Modifier.fillMaxWidth().aspectRatio(1080f / 560).clip(RoundedCornerShape(12.dp)))
            Suave("© OpenStreetMap")
        }
    }
}

/** Uma atividade na lista do histórico. */
@Composable
internal fun CartaoAtividade(d: Dados, f: Feito) {
    val context = LocalContext.current
    val nota = d.registros.firstOrNull { it.id == f.id }
    val foto = remember(f.id, FotoDiario.versao) { FotoDiario.ler(context, f.id) }
    var menu by remember { mutableStateOf(false) }
    var apagar by remember { mutableStateOf(false) }
    Cartao(Modifier.clickable { Postagem.oferecer = f.id }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(f.titulo, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Suave(listOfNotNull(data(diaDe(f.quando)), nota?.local?.ifBlank { null }, f.origem).joinToString(" • "))
            }
            Box {
                TextButton(onClick = { menu = true }) { Text("⋮", fontSize = 24.sp, color = Cores.suave) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Editar") }, { menu = false; Postagem.oferecer = f.id })
                    DropdownMenuItem({ Text("Apagar", color = Cores.perigo) }, { menu = false; apagar = true })
                }
            }
        }
        nota?.texto?.ifBlank { null }?.let { Text(it, fontSize = 14.sp) }
        val cartaz = remember(d, f.id) { if ((nota?.arte ?: -1) >= 0) cartazDe(d, f.id) else null }
        val mapa = rememberMapa(cartaz?.rota.orEmpty(), 1080, 1350)
        val arte = rememberArte(cartaz, nota?.arte ?: -1, foto, nota?.montagem, mapa, 0.5f)
        if (arte != null) Arte(arte) else {
            foto?.let { Retrato(it.asImageBitmap()) }
            Caminho(f.rota)
            Numeros(f.numeros)
        }
    }
    if (apagar) Confirmar("Apagar esta atividade?", "Apagar", { apagar = false }) {
        if (d.cardios.any { it.id == f.id }) Acoes.apagarCardio(f.id) else Acoes.apagarSessao(f.id)
    }
}

/** Séries do treino (tocar corrige) ou os dados do cardio, e o botão de apagar. */
@Composable
private fun Detalhes(id: String, apagou: () -> Unit) {
    val d = Repositorio.dados
    var corrigir by remember { mutableStateOf<Serie?>(null) }
    var apagar by remember { mutableStateOf(false) }
    val sessao = d.sessoes.firstOrNull { it.id == id }
    val cardio = d.cardios.firstOrNull { it.id == id }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (sessao != null) {
            val medidas = listOfNotNull(sessao.fcMedia?.let { "♥ média $it" }, sessao.fcMax?.let { "máx. $it" }, sessao.kcal?.let { "$it kcal" })
            if (medidas.isNotEmpty()) Suave(medidas.joinToString(" • "))
            if (sessao.dores.isNotEmpty()) Suave("Dor: " + sessao.dores.entries.joinToString { "${it.key.lowercase()} ${if (it.value > 1) "forte" else "leve"}" })
            d.series.filter { !it.apagada && it.numero > 0 && it.sessaoId == id }.groupBy { it.exercicioId }.values.forEach { lista ->
                Text(Nomes.curto(lista.first().nomeExercicio), Modifier.padding(top = 8.dp), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                lista.sortedBy { it.numero }.forEach { serie ->
                    Row(Modifier.fillMaxWidth().clickable { corrigir = serie }.padding(vertical = 3.dp)) {
                        Suave("Série ${serie.numero}", Modifier.weight(1f))
                        Text("${numero(serie.cargaKg)} kg × ${serie.reps}", fontSize = 14.sp)
                    }
                }
            }
            Suave("Toque numa série para corrigir.")
        }
        if (cardio != null) {
            val dados = listOfNotNull(cardio.fcMedia?.let { "♥ média $it" }, cardio.kcal?.let { "$it kcal" })
            if (dados.isNotEmpty()) Suave(dados.joinToString(" • "))
            cardio.parciais.forEachIndexed { i, s ->
                Row(Modifier.fillMaxWidth()) {
                    Suave("Km ${i + 1}", Modifier.weight(1f))
                    Text(Ritmo.relogio(s), fontSize = 14.sp)
                }
            }
        }
        TextButton(onClick = { apagar = true }) { Text("Apagar esta atividade", color = Cores.perigo) }
    }
    corrigir?.let { DialogoCorrigir(it) { corrigir = null } }
    if (apagar) Confirmar("Apagar esta atividade?", "Apagar", { apagar = false }) {
        apagou()
        if (cardio != null) Acoes.apagarCardio(id) else Acoes.apagarSessao(id)
    }
}

/** Campo sem caixa, só o texto e uma linha embaixo. */
@Composable
private fun Campo(valor: String, dica: String, linhas: Int, icone: ImageVector?, mudar: (String) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icone != null) Icon(icone, null, Modifier.padding(end = 10.dp).size(20.dp), tint = Cores.suave)
            BasicTextField(
                valor, mudar, Modifier.weight(1f).padding(vertical = 12.dp),
                textStyle = TextStyle(color = Cores.texto, fontSize = 16.sp), cursorBrush = SolidColor(Cores.destaque),
                minLines = linhas, singleLine = linhas == 1,
                decorationBox = { campo ->
                    Box {
                        if (valor.isEmpty()) Text(dica, color = Cores.suave, fontSize = 16.sp)
                        campo()
                    }
                },
            )
        }
        HorizontalDivider(color = Cores.botao)
    }
}

/** Abre ao concluir um treino ou cardio, e ao tocar numa atividade. */
@Composable
fun TelaRegistrar(id: String, fechar: () -> Unit) {
    val context = LocalContext.current
    val d = Repositorio.dados
    val feito = remember(id, Repositorio.dados) { feitos(Repositorio.dados).firstOrNull { it.id == id } }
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
    var escolherFoto by remember { mutableStateOf(false) }
    var detalhes by rememberSaveable(id) { mutableStateOf(false) }
    val cartaz = remember(id, Repositorio.dados) { cartazDe(Repositorio.dados, id) }
    val mapa = rememberMapa(cartaz?.rota.orEmpty(), 1080, 1350)
    val mapaDoStories = rememberMapa(cartaz?.rota.orEmpty(), 1080, 1920)
    fun ajustada(arte: Int) = nota?.montagem?.takeIf { arte == nota.arte }
    // Primeira página: a foto (ou os dados simples); depois, uma por arte.
    val paginas = rememberPagerState((nota?.arte ?: -1) + 1) { Modelo.entries.size + 1 }
    val arte = paginas.currentPage - 1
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
        Acoes.anotar(id, texto, local, arte, ajustada(arte))
        if (mudouFoto) FotoDiario.salvar(context, id, foto)
    }

    /** A imagem que sai no status, nas redes ou na galeria: a arte escolhida, no formato Stories. */
    fun imagem(): Bitmap? = cartaz?.let {
        val modelo = Modelo.entries.getOrNull(arte) ?: if (foto != null) Modelo.FOTO else Modelo.MAPA
        val montagem = ajustada(arte)
        Desenho(context).imagem(modelo, Formato.STORIES, it, foto, montagem?.cor ?: -1, montagem = montagem, mapa = mapaDoStories)
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = fechar) { Icon(Icons.Filled.Close, "Fechar") }
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Text(feito.titulo, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, maxLines = 1)
                Suave(listOfNotNull(data(diaDe(feito.quando)), feito.origem).joinToString(" • "))
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { Numeros(feito.numeros) }
            // Só na primeira vez, logo depois do treino.
            if (nota == null) d.sessoes.firstOrNull { it.id == id }?.let {
                Box(Modifier.padding(horizontal = 16.dp)) { ResumoDoTreino(d, it) }
            }
            HorizontalPager(paginas, contentPadding = PaddingValues(horizontal = 48.dp), pageSpacing = 12.dp) { i ->
                Box(
                    Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(16.dp)).background(Cores.cartao),
                    contentAlignment = Alignment.Center,
                ) {
                    // A arte editada mostra os ajustes; as outras, o estilo original.
                    val desenhada = rememberArte(cartaz, i - 1, foto, ajustada(i - 1), mapa, 0.4f)
                    val minha = foto
                    when {
                        desenhada != null -> Image(desenhada, Modelo.entries[i - 1].nome, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        minha != null -> Image(
                            remember(minha) { minha.asImageBitmap() }, "Foto do treino",
                            Modifier.fillMaxSize().clickable { escolherFoto = true }, contentScale = ContentScale.Crop,
                        )
                        else -> Column(
                            Modifier.fillMaxSize().clickable { escolherFoto = true },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Filled.Add, null, Modifier.size(44.dp), tint = Cores.destaque)
                            Text("Adicionar foto", fontWeight = FontWeight.Bold)
                            Suave("ou deslize para escolher uma arte")
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(paginas.pageCount) { i ->
                    Box(Modifier.padding(horizontal = 3.dp).size(6.dp).background(if (i == paginas.currentPage) Cores.destaque else Cores.botao, CircleShape))
                }
            }
            Column(Modifier.padding(horizontal = 18.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BotaoComIcone("Editar", Icons.Filled.Edit, Modifier.weight(1f)) {
                        val modelo = Modelo.entries.getOrNull(arte) ?: if (foto != null) Modelo.FOTO else Modelo.MAPA
                        guardar()
                        cartaz?.let { Postagem.editar = Edicao(id, it, modelo, ajustada(arte), foto) }
                    }
                    if ((cartaz?.rota?.size ?: 0) > 1) BotaoComIcone("Vídeo", Icons.Filled.PlayArrow, Modifier.weight(1f)) {
                        guardar()
                        cartaz?.let { Postagem.video = EdicaoDeVideo(id, it) }
                    }
                    IconButton(onClick = { imagem()?.let { compartilhar(context, it) } }) { Icon(Icons.Filled.Share, "Compartilhar", tint = Cores.destaque) }
                }
                Campo(texto, "Como foi o treino?", 2, null) { texto = it.take(500) }
                Campo(local, "Adicionar local", 1, Icons.Filled.LocationOn) { local = it.take(60) }
                if (local.isEmpty() && lugares.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    lugares.forEach { FilterChip(selected = false, onClick = { local = it }, label = { Text(it) }) }
                }
                TextButton(onClick = { detalhes = !detalhes }) { Text(if (detalhes) "Esconder detalhes ▴" else "Ver detalhes ▾", color = Cores.suave) }
                if (detalhes) Detalhes(id, fechar)
            }
        }
        Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { BotaoGrande("Salvar") { guardar(); fechar() } }
    }

    if (escolherFoto) AlertDialog(
        onDismissRequest = { escolherFoto = false },
        title = { Text("Foto do treino") },
        text = {
            Column {
                Linha("Tirar foto", "›") {
                    escolherFoto = false
                    runCatching { camera.launch(daCamera) }.onFailure { Repositorio.aviso = "Não achei um aplicativo de câmera." }
                }
                Linha("Escolher da galeria", "›") {
                    escolherFoto = false
                    galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                if (foto != null) Linha("Remover a foto", "›") { escolherFoto = false; foto = null; mudouFoto = true }
            }
        },
        confirmButton = { TextButton(onClick = { escolherFoto = false }) { Text("Cancelar") } },
    )
}
