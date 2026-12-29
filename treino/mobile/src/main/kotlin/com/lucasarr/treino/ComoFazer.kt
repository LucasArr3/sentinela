package com.lucasarr.treino

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Alterna o desenho do começo e do fim do movimento. Os desenhos vão dentro do app. */
@Composable
private fun Animacao(desenho: String) {
    val context = LocalContext.current
    val quadros = remember(desenho) {
        listOf(1, 3).map { n ->
            context.assets.open("desenhos/$desenho/$n.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
        }
    }
    var quadro by remember(desenho) { mutableIntStateOf(0) }
    LaunchedEffect(desenho) {
        while (true) {
            delay(900)
            quadro++
        }
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1f).background(Cores.fundo, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Image(quadros[quadro % quadros.size], "Demonstração do movimento", Modifier.fillMaxSize())
    }
}

@Composable
fun DialogoComoFazer(guia: Guia, aoFechar: () -> Unit) {
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(guia.nome, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Animacao(guia.desenho)
                guia.passos.forEachIndexed { i, passo -> Text("${i + 1}. $passo") }
                guia.obs?.let { Text(it, color = Cores.alerta) }
                Suave("Desenhos: workout-guide e Everkinetic (CC BY-SA 4.0)")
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
                        val novo = atual.copy(id = g.id, nome = g.nome, nota = "")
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
