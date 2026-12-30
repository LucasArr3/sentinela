package com.lucasarr.treino

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Escolha do visual do descanso, com a miniatura de cada um. Vai sozinho para o relógio. */
@Composable
fun EstilosDoRelogio(ajustes: Ajustes) {
    var novo by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Seletor(listOf(false to "Entre as séries", true to "Exercício novo"), novo) { novo = it }
        EstiloDescanso.entries.chunked(2).forEach { par ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                par.forEach { e ->
                    val sim = e == ajustes.estiloDescanso
                    Column(
                        Modifier.clickable { Acoes.ajustar { it.copy(estiloDescanso = e) } },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Miniatura(e, ajustes.cor, novo, sim)
                        Text(
                            e.nome, Modifier.padding(top = 4.dp), fontSize = 13.sp,
                            color = if (sim) Cores.destaque else Cores.suave, fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (par.size == 1) Spacer(Modifier.size(150.dp))
            }
        }
        Suave("Toque num visual. Ele passa para o relógio quando os dois estiverem conectados.")
    }
}

@Composable
private fun Miniatura(estilo: EstiloDescanso, tema: CorTema, novo: Boolean, escolhido: Boolean) {
    val exemplo = ASeguir(novo, "Supino na máquina", if (novo) 1 else 2, 4, "22", 8, 8, 10, false)
    Box(
        Modifier.size(150.dp).background(Color.Black, CircleShape)
            .border(3.dp, if (escolhido) Cores.destaque else Cores.botao, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(9.dp)) {
            val traco = Stroke(4.dp.toPx(), cap = StrokeCap.Round)
            val lado = Size(size.width - traco.width, size.height - traco.width)
            val canto = Offset(traco.width / 2, traco.width / 2)
            drawArc(Color(tema.descanso).copy(alpha = 0.22f), 130f, 280f, false, canto, lado, style = traco)
            drawArc(Color(tema.descanso), 130f, 230f, false, canto, lado, style = traco)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("01:43", color = Color.White, fontSize = 21.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold)
            PainelDescanso.linhas(estilo, exemplo).forEach { l ->
                // A miniatura usa o mesmo desenho do relógio, em 2/3 do tamanho.
                val letra = (l.tamanho * 0.72f).sp
                Text(
                    l.texto, Modifier.padding(horizontal = 16.dp),
                    color = when (l.cor) {
                        CorLinha.CINZA -> Cores.suave
                        CorLinha.CLARO -> Color(0xFFD5DAE3)
                        CorLinha.BRANCO -> Color.White
                        CorLinha.DESTAQUE -> Color(tema.destaque)
                    },
                    fontSize = letra, lineHeight = (l.tamanho * 0.72f + 2).sp,
                    fontWeight = if (l.negrito) FontWeight.ExtraBold else FontWeight.Normal,
                    textAlign = TextAlign.Center, maxLines = l.linhas, overflow = TextOverflow.Ellipsis,
                )
            }
            Text("−   15s   +", color = Color.White, fontSize = 10.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}
