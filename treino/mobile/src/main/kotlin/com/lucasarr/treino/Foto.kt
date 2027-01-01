package com.lucasarr.treino

import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.Icons
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/** Foto do perfil: fica só neste celular. */
object Foto {
    private var versao by mutableIntStateOf(0)
    private fun arquivo(context: Context) = File(context.filesDir, "perfil.jpg")
    fun existe(context: Context) = versao >= 0 && arquivo(context).exists()

    fun salvar(context: Context, uri: Uri): Boolean = runCatching {
        val original = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val menor = minOf(info.size.width, info.size.height)
                if (menor > 512) d.setTargetSampleSize(menor / 512)
            }
        } else {
            context.contentResolver.openInputStream(uri)!!.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 })!!
            }
        }
        val lado = minOf(original.width, original.height)
        val corte = Bitmap.createBitmap(original, (original.width - lado) / 2, (original.height - lado) / 2, lado, lado)
        arquivo(context).outputStream().use { Bitmap.createScaledBitmap(corte, 320, 320, true).compress(Bitmap.CompressFormat.JPEG, 88, it) }
        versao++
    }.isSuccess

    @Composable
    fun imagem(context: Context) = remember(versao) {
        arquivo(context).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }
    }
}

@Composable
fun Avatar(tamanho: Int) {
    val imagem = Foto.imagem(LocalContext.current)
    val nome = Repositorio.dados.ajustes.nome
    Box(Modifier.size(tamanho.dp).clip(CircleShape).background(Cores.botao), contentAlignment = Alignment.Center) {
        if (imagem != null) Image(imagem, "Foto do perfil", Modifier.size(tamanho.dp), contentScale = ContentScale.Crop)
        else if (nome.isBlank()) androidx.compose.material3.Icon(Icons.Filled.Person, null, Modifier.size((tamanho * 0.55).dp), tint = Cores.suave)
        else Text(nome.first().uppercase(), fontSize = (tamanho * 0.42).sp, fontWeight = FontWeight.Bold)
    }
}
