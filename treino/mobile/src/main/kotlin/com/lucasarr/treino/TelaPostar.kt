package com.lucasarr.treino

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File

/** O que está pedindo para virar imagem. */
object Postagem {
    var cartaz by mutableStateOf<Cartaz?>(null)

    /** Treino recém-salvo, ou registro do diário aberto para anotar. */
    var oferecer by mutableStateOf<String?>(null)

    /** Foto já escolhida no diário, para a imagem começar com ela. */
    var foto: Bitmap? = null

    /** Treino aberto no editor de foto. */
    var editar by mutableStateOf<Cartaz?>(null)

    /** Arte com que a tela de imagem começa. */
    var pagina = 0
}

internal fun abrirFoto(context: Context, uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val maior = maxOf(info.size.width, info.size.height)
            if (maior > 2400) d.setTargetSampleSize((maior + 2399) / 2400)
        }
    } else {
        context.contentResolver.openInputStream(uri)!!.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })
        }
    }
}.getOrNull()

internal fun compartilhar(context: Context, imagem: Bitmap) {
    val pasta = File(context.cacheDir, "postar").apply { mkdirs() }
    pasta.listFiles()?.forEach { it.delete() }
    val arquivo = File(pasta, "treino-${agora()}.png")
    arquivo.outputStream().use { imagem.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "com.lucasarr.treino.arquivos", arquivo)
    val envio = Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(envio, "Postar treino"))
}

internal fun salvarNaGaleria(context: Context, imagem: Bitmap): Boolean = runCatching {
    val dados = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "treino-${agora()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Treino")
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, dados)!!
    context.contentResolver.openOutputStream(uri)!!.use { imagem.compress(Bitmap.CompressFormat.PNG, 100, it) }
}.isSuccess

@Composable
fun TelaPostar(cartaz: Cartaz, fechar: () -> Unit) {
    val context = LocalContext.current
    val desenho = remember { Desenho(context) }
    var formato by remember { mutableStateOf(Formato.STORIES) }
    var foto by remember { mutableStateOf(Postagem.foto) }
    val paginas = rememberPagerState(Postagem.pagina) { Modelo.entries.size }
    // Começa no branco, mais sóbrio; as outras cores ficam à escolha.
    var destaque by remember { mutableStateOf(0xFFFFFFFF.toInt()) }
    val coresDaImagem = listOf(0xFFFFFFFF.toInt() to "Branco", 0xFFC1121F.toInt() to "Vermelho", 0xFF1E78FF.toInt() to "Azul", Cores.destaque.toArgb() to "Do app").distinctBy { it.first }
    val escolher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) foto = abrirFoto(context, uri)
    }
    BackHandler(onBack = fechar)

    fun finalizada() = desenho.imagem(Modelo.entries[paginas.currentPage], formato, cartaz, foto, destaque)

    Column(Modifier.fillMaxSize().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Criar imagem", Modifier.weight(1f), fontWeight = FontWeight.ExtraBold)
            TextButton(onClick = fechar) { Text("Fechar") }
        }
        Box(Modifier.padding(horizontal = 14.dp)) { Seletor(Formato.entries.map { it to it.nome }, formato) { formato = it } }
        Box(Modifier.padding(horizontal = 14.dp)) { Seletor(coresDaImagem, destaque) { destaque = it } }
        HorizontalPager(paginas, Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(horizontal = 36.dp), pageSpacing = 12.dp) { i ->
            val previa = remember(i, formato, foto, destaque) { desenho.imagem(Modelo.entries[i], formato, cartaz, foto, destaque, 0.4f).asImageBitmap() }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // O fundo claro mostra o que é transparente no adesivo.
                Image(previa, Modelo.entries[i].nome, Modifier.background(Cores.botao), contentScale = ContentScale.Fit)
            }
        }
        Text(
            "${paginas.currentPage + 1} de ${Modelo.entries.size} • ${Modelo.entries[paginas.currentPage].nome}. Deslize para ver os outros.",
            Modifier.padding(horizontal = 14.dp), color = Cores.suave,
        )
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoMenor(if (foto == null) "Escolher foto" else "Trocar foto", Modifier.weight(1f)) {
                    escolher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                if (Build.VERSION.SDK_INT >= 29) BotaoMenor("Salvar na galeria", Modifier.weight(1f)) {
                    Repositorio.aviso = if (salvarNaGaleria(context, finalizada())) "Imagem salva na galeria, na pasta Treino." else "Não consegui salvar a imagem."
                }
            }
            BotaoGrande("COMPARTILHAR") { compartilhar(context, finalizada()) }
        }
    }
}
