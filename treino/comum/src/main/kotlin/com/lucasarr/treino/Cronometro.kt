package com.lucasarr.treino

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

const val PREPARO_SEG = 5

/** Estado de uma série contada em tempo: 5 s para se posicionar e depois a contagem. */
data class Contagem(val preparando: Boolean, val faltam: Int, val feitos: Int)

/** Conta a partir de `inicio`, vibra ao começar e ao terminar e chama `aoTerminar`. */
@Composable
fun contar(context: Context, inicio: Long, segundos: Int, aoTerminar: () -> Unit): Contagem {
    var relogio by remember(inicio) { mutableLongStateOf(agora()) }
    LaunchedEffect(inicio) {
        var comecou = false
        while (true) {
            relogio = agora()
            val passou = relogio - inicio
            if (!comecou && passou >= PREPARO_SEG * 1000L) {
                comecou = true
                vibrar(context, longArrayOf(0, 250))
            }
            if (passou >= (PREPARO_SEG + segundos) * 1000L) break
            delay(100)
        }
        vibrar(context)
        aoTerminar()
    }
    val passou = ((relogio - inicio) / 1000).toInt()
    return if (passou < PREPARO_SEG) Contagem(true, PREPARO_SEG - passou, 0)
    else Contagem(false, (PREPARO_SEG + segundos - passou).coerceAtLeast(0), passou - PREPARO_SEG)
}
