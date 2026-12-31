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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import java.io.File

/** O que está pedindo para virar imagem. */
object Postagem {
    /** Treino recém-salvo, ou registro do diário aberto para anotar. */
    var oferecer by mutableStateOf<String?>(null)

    /** Imagem aberta no editor. */
    var editar by mutableStateOf<Edicao?>(null)

    /** Vídeo sendo montado. */
    var video by mutableStateOf<EdicaoDeVideo?>(null)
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

