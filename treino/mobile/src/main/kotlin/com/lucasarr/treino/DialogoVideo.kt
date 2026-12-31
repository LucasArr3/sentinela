package com.lucasarr.treino

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Gera o vídeo do percurso mostrando o andamento e depois oferece compartilhar ou baixar. */
@Composable
fun DialogoVideo(cartaz: Cartaz, montagem: Montagem?, fechar: () -> Unit) {
    val context = LocalContext.current
    var progresso by remember { mutableFloatStateOf(0f) }
    var arquivo by remember { mutableStateOf<File?>(null) }
    var falhou by remember { mutableStateOf(false) }
    val cor = montagem?.cor?.takeIf { it != -1 } ?: Cores.destaque.toArgb()
    LaunchedEffect(Unit) {
        val pronto = withContext(Dispatchers.Default) {
            Video.gerar(context, cartaz, cor, montagem?.frase?.ifBlank { null } ?: "Treino feito.") { progresso = it }
        }
        if (pronto == null) falhou = true else arquivo = pronto
    }
    val feito = arquivo
    AlertDialog(
        onDismissRequest = { if (feito != null || falhou) fechar() },
        title = { Text(if (falhou) "Não consegui gerar o vídeo" else if (feito == null) "Gerando o vídeo…" else "Vídeo pronto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (falhou) Text("Confira a internet (o mapa é baixado) e tente de novo.")
                else if (feito == null) LinearProgressIndicator({ progresso }, Modifier.fillMaxWidth(), color = Cores.destaque)
                else {
                    BotaoMenor("Compartilhar", Modifier.fillMaxWidth()) { Video.compartilhar(context, feito) }
                    if (Build.VERSION.SDK_INT >= 29) BotaoMenor("Baixar no celular", Modifier.fillMaxWidth()) {
                        Repositorio.aviso = if (Video.salvarNaGaleria(context, feito)) "Vídeo baixado. Está na galeria, na pasta Treino." else "Não consegui baixar o vídeo."
                    }
                }
            }
        },
        confirmButton = { if (feito != null || falhou) TextButton(onClick = fechar) { Text("Fechar") } },
    )
}
