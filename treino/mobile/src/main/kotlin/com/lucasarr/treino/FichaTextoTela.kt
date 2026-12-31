package com.lucasarr.treino

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Copia o texto e abre o menu de envio, para escolher o aplicativo do Claude. */
fun enviarTexto(context: Context, texto: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Treinos", texto))
    val envio = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
    context.startActivity(Intent.createChooser(envio, "Enviar treinos"))
}

/** A pessoa cola a resposta, vê o que vai mudar e confirma. */
@Composable
fun DialogoColar(fechar: () -> Unit) {
    val context = LocalContext.current
    var texto by remember { mutableStateOf("") }
    val lidos = remember(texto) { FichaTexto.ler(texto, Repositorio.dados.fichas) }
    AlertDialog(
        onDismissRequest = fechar,
        title = { Text("Colar treino") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoMenor("Colar o que copiei", Modifier.fillMaxWidth()) {
                    val copiado = context.getSystemService(ClipboardManager::class.java).primaryClip
                    texto = copiado?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                }
                OutlinedTextField(texto, { texto = it }, Modifier.fillMaxWidth().height(160.dp), placeholder = { Text("TREINO A: …") })
                if (lidos.isNotEmpty()) Suave(lidos.joinToString("\n") { "Treino ${it.letra}: ${it.exercicios.size} exercícios" })
                else if (texto.isNotBlank()) Suave("Não encontrei treinos nesse texto.")
            }
        },
        confirmButton = {
            TextButton(onClick = { Acoes.aplicarTreinos(lidos); Repositorio.aviso = "Treinos atualizados."; fechar() }, enabled = lidos.isNotEmpty()) { Text("Trocar") }
        },
        dismissButton = { TextButton(onClick = fechar) { Text("Cancelar") } },
    )
}
