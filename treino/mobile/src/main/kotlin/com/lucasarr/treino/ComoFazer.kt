package com.lucasarr.treino

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.DisposableEffect
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
    val context = LocalContext.current
    DisposableEffect(Unit) { onDispose { Voz.parar() } }
    val dica = Dicas.de(guia.id)
    var curto by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(guia.nome, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Animacao(guia.desenho)
                // Ouvir e a voz escolhida lado a lado, do mesmo tamanho. A biblioteca só tem a voz do celular.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotaoMenor(if (Voz.falando) "■ Parar" else "🔊 Ouvir", Modifier.weight(1f)) {
                        if (Voz.falando) Voz.parar()
                        else Voz.ouvir(context, guia.id, curto && dica != null, listOf(guia.nome) + when {
                            curto && dica != null -> listOf(dica.resumo)
                            else -> guia.passos.mapIndexed { i, p -> "Passo ${i + 1}. $p" } +
                                dica?.let { d -> listOf("Erros comuns.") + d.erros }.orEmpty()
                        } + listOfNotNull(guia.obs))
                    }
                    if (dica != null) Box(Modifier.weight(1f)) {
                        var abrir by remember { mutableStateOf(false) }
                        BotaoMenor("${Vozes.nomes[Repositorio.dados.ajustes.voz]} ▾", Modifier.fillMaxWidth()) { abrir = true }
                        DropdownMenu(abrir, { abrir = false }) {
                            Vozes.nomes.forEach { (codigo, nome) ->
                                DropdownMenuItem({ Text(nome) }, {
                                    abrir = false
                                    Voz.parar()
                                    Acoes.ajustar { it.copy(voz = codigo) }
                                })
                            }
                        }
                    }
                }
                if (dica != null) Seletor(listOf(false to "Completo", true to "Resumido"), curto) { curto = it; Voz.parar() }
                if (curto && dica != null) Text(dica.resumo)
                else {
                    guia.passos.forEachIndexed { i, passo -> Text("${i + 1}. $passo") }
                    dica?.let {
                        Text("Erros comuns", fontWeight = FontWeight.Bold)
                        it.erros.forEach { erro -> Text("• $erro", color = Cores.suave) }
                    }
                }
                guia.obs?.let { Text(it, color = Cores.alerta) }
            }
        },
        confirmButton = { TextButton(onClick = aoFechar) { Text("Fechar") } },
    )
}

/** Os parecidos aparecem primeiro. Séries e descanso continuam os mesmos. */
@Composable
fun DialogoTrocar(letra: String, atual: Exercicio, aoFechar: () -> Unit, aoDigitar: (() -> Unit)? = null, aoTrocar: (Exercicio) -> Unit = {}) {
    val lista = Repositorio.dados.treinos.first { it.letra == letra }.exercicios
    SeletorExercicios(
        "Trocar ${atual.nome}", lista.map { it.id }.toSet(), aoFechar,
        sugeridos = Catalogo.equivalentes(atual.id), aoCriar = aoDigitar,
    ) { g ->
        val novo = Acoes.trocado(atual, g)
        Acoes.salvarTreino(letra, lista.map { if (it.id == atual.id) novo else it })
        aoTrocar(novo)
        aoFechar()
    }
}
