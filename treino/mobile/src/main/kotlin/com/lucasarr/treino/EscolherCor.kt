package com.lucasarr.treino

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Bolinha(cor: Color, nome: String, marcada: Boolean, texto: String = "", aoTocar: () -> Unit) {
    Box(
        Modifier.size(44.dp)
            .border(2.dp, if (marcada) Cores.texto else Color.Transparent, CircleShape)
            .padding(5.dp)
            .background(cor, CircleShape)
            .semantics { contentDescription = nome }
            .clickable(onClick = aoTocar),
        contentAlignment = Alignment.Center,
    ) { if (texto.isNotEmpty()) Text(texto, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}

private fun cor(tom: Float, forca: Float, brilho: Float) = Color(android.graphics.Color.HSVToColor(floatArrayOf(tom, forca, brilho)))

/** Qualquer cor, arrastando: o tom, a força e o brilho. O brilho tem um mínimo para aparecer no preto. */
@Composable
fun EscolherCor(atual: Long, fechar: () -> Unit, usar: (Long) -> Unit) {
    val inicial = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(atual.toInt(), it) } }
    var tom by remember { mutableFloatStateOf(inicial[0]) }
    var forca by remember { mutableFloatStateOf(inicial[1].coerceIn(0.2f, 1f)) }
    var brilho by remember { mutableFloatStateOf(inicial[2].coerceIn(0.55f, 1f)) }
    val escolhida = cor(tom, forca, brilho)

    @Composable
    fun Faixa(rotulo: String, cores: List<Color>, valor: Float, limites: ClosedFloatingPointRange<Float>, mudar: (Float) -> Unit) {
        Text(rotulo, Modifier.padding(top = 10.dp), color = Cores.suave, fontSize = 13.sp)
        Box(Modifier.fillMaxWidth().height(14.dp).background(Brush.horizontalGradient(cores), RoundedCornerShape(7.dp)))
        Slider(valor, mudar, Modifier.semantics { contentDescription = rotulo }, valueRange = limites)
    }

    AlertDialog(
        onDismissRequest = fechar,
        title = { Text("Outra cor") },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().height(46.dp).background(escolhida, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    val branco = Tons.textoBranco(escolhida.toArgb().toLong() and 0xFFFFFFFF)
                    Text("Iniciar treino", color = if (branco) Color.White else Color.Black, fontWeight = FontWeight.ExtraBold)
                }
                Faixa("Tom", (0..6).map { cor(it * 60f, 1f, 1f) }, tom, 0f..360f) { tom = it }
                Faixa("Força", listOf(cor(tom, 0.2f, brilho), cor(tom, 1f, brilho)), forca, 0.2f..1f) { forca = it }
                Faixa("Brilho", listOf(cor(tom, forca, 0.55f), cor(tom, forca, 1f)), brilho, 0.55f..1f) { brilho = it }
            }
        },
        confirmButton = { TextButton(onClick = { usar(escolhida.toArgb().toLong() and 0xFFFFFFFF) }) { Text("Usar esta cor") } },
        dismissButton = { TextButton(onClick = fechar) { Text("Voltar") } },
    )
}
