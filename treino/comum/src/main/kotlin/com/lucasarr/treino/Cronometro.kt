package com.lucasarr.treino

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

const val PREPARO_SEG = 5

/** Estado de uma série contada em tempo: 5 s para se posicionar e depois a contagem. */
data class Contagem(val preparando: Boolean, val faltam: Int, val feitos: Int, val lado: Int = 1)

/**
 * Conta a partir de `inicio`, vibra ao começar e ao terminar e chama `aoTerminar`.
 * Com dois lados, faz preparo e contagem para cada um. A tela fica acesa enquanto conta.
 */
@Composable
fun contar(context: Context, inicio: Long, segundos: Int, lados: Int = 1, aoTerminar: () -> Unit): Contagem {
    val tela = LocalView.current
    DisposableEffect(Unit) {
        val antes = tela.keepScreenOn
        tela.keepScreenOn = true
        onDispose { tela.keepScreenOn = antes }
    }
    val volta = PREPARO_SEG + segundos
    var relogio by remember(inicio) { mutableLongStateOf(agora()) }
    LaunchedEffect(inicio) {
        // Começos e fins já avisados, para não vibrar de novo ao voltar para a tela.
        var avisos = marcos((agora() - inicio) / 1000, segundos, lados)
        while (true) {
            relogio = agora()
            val passou = (relogio - inicio) / 1000
            if (passou >= volta.toLong() * lados) break
            val atuais = marcos(passou, segundos, lados)
            if (atuais > avisos) {
                avisos = atuais
                vibrar(context, longArrayOf(0, 250))
            }
            delay(100)
        }
        vibrar(context)
        aoTerminar()
    }
    val passou = ((relogio - inicio) / 1000).toInt().coerceIn(0, volta * lados - 1)
    val lado = passou / volta + 1
    val noLado = passou % volta
    return if (noLado < PREPARO_SEG) Contagem(true, PREPARO_SEG - noLado, 0, lado)
    else Contagem(false, volta - noLado, noLado - PREPARO_SEG, lado)
}

/** Quantos começos e fins de contagem já passaram. */
private fun marcos(passou: Long, segundos: Int, lados: Int): Int {
    val volta = PREPARO_SEG + segundos
    return (0 until lados).sumOf { l ->
        (if (passou >= l * volta + PREPARO_SEG) 1 else 0) + (if (passou >= (l + 1) * volta) 1 else 0).toInt()
    }
}

/** Segundos a registrar quando a pessoa para antes do fim. */
fun segundosFeitos(c: Contagem, previstos: Int): Int =
    if (c.lado > 1 && c.preparando) previstos else c.feitos
