package com.lucasarr.treino

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Fotos baixadas direto da fonte e guardadas no celular. Não vão dentro do app. */
object Fotos {
    private const val BASE = "https://raw.githubusercontent.com/yuhonas/free-exercise-db/main/exercises/"

    fun obter(context: Context, pasta: String, n: Int): File? {
        val destino = File(context.filesDir, "fotos/${pasta}_$n.jpg")
        if (destino.exists()) return destino
        return runCatching {
            destino.parentFile!!.mkdirs()
            val temporario = File.createTempFile("foto", ".parte", destino.parentFile)
            val conexao = URL("$BASE$pasta/$n.jpg").openConnection() as HttpURLConnection
            conexao.connectTimeout = 10_000
            conexao.readTimeout = 15_000
            try {
                check(conexao.responseCode == 200)
                conexao.inputStream.use { entrada -> temporario.outputStream().use(entrada::copyTo) }
                check(temporario.renameTo(destino))
                destino
            } finally {
                temporario.delete()
                conexao.disconnect()
            }
        }.getOrNull()
    }

    /** Devolve quantas fotos ficaram faltando. */
    fun baixarTodas(context: Context): Int =
        Catalogo.todos.sumOf { g -> (0..1).count { obter(context, g.pasta, it) == null } }
}

/** Alterna as fotos do começo e do fim do movimento. */
@Composable
private fun Animacao(pasta: String) {
    val context = LocalContext.current
    var fotos by remember(pasta) { mutableStateOf<List<ImageBitmap>?>(null) }
    var tentativa by remember(pasta) { mutableIntStateOf(0) }
    var quadro by remember(pasta) { mutableIntStateOf(0) }
    LaunchedEffect(pasta, tentativa) {
        fotos = withContext(Dispatchers.IO) {
            (0..1).mapNotNull { n ->
                Fotos.obter(context, pasta, n)?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }
            }
        }
        while (true) {
            delay(900)
            quadro++
        }
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1.5f).background(Cores.botao, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val lista = fotos
        when {
            lista == null -> Suave("Carregando…")
            lista.isEmpty() -> Text("Sem internet. Toque para tentar de novo.", Modifier.clickable { fotos = null; tentativa++ }.padding(16.dp))
            else -> Image(lista[quadro % lista.size], "Demonstração do movimento", Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun DialogoComoFazer(guia: Guia, aoFechar: () -> Unit) {
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(guia.nome, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Animacao(guia.pasta)
                guia.passos.forEachIndexed { i, passo -> Text("${i + 1}. $passo") }
                guia.obs?.let { Text(it, color = Cores.alerta) }
                Suave("Fotos: free-exercise-db")
            }
        },
        confirmButton = { TextButton(onClick = aoFechar) { Text("Fechar") } },
    )
}

/** Lista os equivalentes. Repetições, séries e descanso continuam os mesmos. */
@Composable
fun DialogoTrocar(letra: String, atual: Exercicio, aoFechar: () -> Unit, aoDigitar: (() -> Unit)? = null, aoTrocar: (Exercicio) -> Unit = {}) {
    val lista = Repositorio.dados.treinos.first { it.letra == letra }.exercicios
    val opcoes = Catalogo.equivalentes(atual.id).filter { g -> lista.none { it.id == g.id } }
    var vendo by remember { mutableStateOf<Guia?>(null) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text("Trocar ${atual.nome}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (opcoes.isEmpty()) Suave("Não há equivalente cadastrado para este exercício.")
                opcoes.forEach { g ->
                    BotaoGrande(g.nome, cor = Cores.botao) {
                        val novo = atual.copy(id = g.id, nome = g.nome)
                        Acoes.salvarTreino(letra, lista.map { if (it.id == atual.id) novo else it })
                        aoTrocar(novo)
                        aoFechar()
                    }
                    TextButton(onClick = { vendo = g }) { Text("Ver como fazer") }
                }
                Suave("A troca vale também para os próximos treinos. O histórico fica salvo.")
                aoDigitar?.let { TextButton(onClick = it) { Text("Outro exercício (digitar)") } }
            }
        },
        confirmButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } },
    )
    vendo?.let { DialogoComoFazer(it) { vendo = null } }
}
