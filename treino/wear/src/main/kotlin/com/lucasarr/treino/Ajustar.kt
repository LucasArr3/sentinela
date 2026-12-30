package com.lucasarr.treino

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val fundoBotao = Color(0xFF20242D)
private val apagado = Color(0xFF8B93A1)

/** Toca uma vez; segurando, repete cada vez mais rápido. */
@Composable
private fun Repetir(texto: String, largura: Int, altura: Int, letra: Int, acao: () -> Unit) {
    val atual by rememberUpdatedState(acao)
    val escopo = rememberCoroutineScope()
    Box(
        Modifier.size(largura.dp, altura.dp).background(fundoBotao, CircleShape).pointerInput(Unit) {
            detectTapGestures(onPress = {
                atual()
                val repetindo = escopo.launch {
                    delay(400)
                    var espera = 130L
                    while (true) {
                        atual()
                        delay(espera)
                        espera = (espera - 10).coerceAtLeast(50)
                    }
                }
                tryAwaitRelease()
                repetindo.cancel()
            })
        },
        contentAlignment = Alignment.Center,
    ) { Text(texto, color = Color.White, fontSize = letra.sp, fontWeight = FontWeight.ExtraBold) }
}

/**
 * Carga ou repetições: − e + (um de cada vez), −5 e +5, a borda do relógio,
 * ou tocando no número para digitar.
 */
@Composable
fun Ajustar(
    rotulo: String,
    valor: Double,
    passo: Double,
    salto: Double,
    virgula: Boolean,
    mudar: (Double) -> Unit,
    pronto: () -> Unit,
) {
    var digitando by remember { mutableStateOf(false) }
    val atual by rememberUpdatedState(valor)
    fun somar(q: Double) = mudar((atual + q).coerceIn(0.0, 999.0))
    if (digitando) {
        BackHandler { digitando = false }
        Teclado(rotulo, virgula) { novo ->
            if (novo != null) mudar(novo)
            digitando = false
        }
        return
    }
    val foco = remember { FocusRequester() }
    var rolado by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { foco.requestFocus() }
    Box(
        Modifier
            .onRotaryScrollEvent {
                rolado += it.verticalScrollPixels
                while (rolado >= 40f) { somar(passo); rolado -= 40f }
                while (rolado <= -40f) { somar(-passo); rolado += 40f }
                true
            }
            .focusRequester(foco)
            .focusable(),
    ) {
        Centro {
            Text(rotulo, color = apagado, fontSize = 11.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Repetir("−", 46, 46, 24) { somar(-passo) }
                Text(
                    numero(valor),
                    Modifier.width(72.dp).clickable { digitando = true },
                    color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1,
                )
                Repetir("+", 46, 46, 24) { somar(passo) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Repetir("−${numero(salto)}", 48, 30, 13) { somar(-salto) }
                Repetir("+${numero(salto)}", 48, 30, 13) { somar(salto) }
            }
            Text("Digitar", Modifier.clickable { digitando = true }.padding(horizontal = 14.dp, vertical = 3.dp), color = apagado, fontSize = 12.sp)
            Pilula("OK", Modifier.width(90.dp), Color(Repositorio.dados.ajustes.corPrincipal), aoTocar = pronto)
        }
    }
}

/** Teclado numérico que cabe na tela redonda. */
@Composable
private fun Teclado(rotulo: String, virgula: Boolean, pronto: (Double?) -> Unit) {
    var texto by remember { mutableStateOf("") }
    Centro {
        Text(texto.ifEmpty { rotulo }, color = if (texto.isEmpty()) apagado else Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf(if (virgula) "," else "", "0", "⌫")).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                linha.forEach { tecla ->
                    Box(
                        Modifier.width(44.dp).height(27.dp)
                            .background(if (tecla.isEmpty()) Color.Transparent else fundoBotao, RoundedCornerShape(12.dp))
                            .clickable(enabled = tecla.isNotEmpty()) {
                                texto = when {
                                    tecla == "⌫" -> texto.dropLast(1)
                                    tecla == "," && ("," in texto || texto.isEmpty()) -> texto
                                    texto.length >= 5 -> texto
                                    else -> texto + tecla
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) { Text(tecla, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
        Pilula("OK", Modifier.width(80.dp), Color(Repositorio.dados.ajustes.corPrincipal)) { pronto(lerNumero(texto)) }
    }
}
