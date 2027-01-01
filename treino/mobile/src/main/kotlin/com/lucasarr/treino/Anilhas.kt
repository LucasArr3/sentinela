package com.lucasarr.treino

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Altura do disco no desenho: quanto mais pesado, maior. */
private fun altura(kg: Double) = (34 + 70 * (kg / 25).coerceIn(0.0, 1.0)).dp

/** Tela cheia da janela, no fundo do app. */
@Composable
fun TelaCheia(aoFechar: () -> Unit, conteudo: @Composable () -> Unit) {
    Dialog(aoFechar, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BarrasDaJanela(Cores.fundo)
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding()) { conteudo() }
        }
    }
}

/** Monta a barra tocando nas anilhas de um lado; o total sai pronto. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelaAnilhas(exercicio: String, inicial: Double, aoFechar: () -> Unit, usar: (Double) -> Unit) {
    val ajustes = Repositorio.dados.ajustes
    var tipo by remember { mutableStateOf(TiposDeBarra.doExercicio(exercicio)) }
    val barra = ajustes.pesoDaBarra(tipo)
    var lado by remember {
        mutableStateOf(if (inicial > barra) Anilhas.porLado(inicial, barra, ajustes.anilhas).first else emptyList())
    }
    var editando by remember { mutableStateOf(false) }
    var nova by remember { mutableStateOf(false) }
    val total = barra + 2 * lado.sum()

    TelaCheia(aoFechar) {
        if (editando) EditarPesos { editando = false }
        else Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Voltar(aoFechar)
                Text("Peso na barra", Modifier.weight(1f), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                TextButton(onClick = { editando = true }) { Text("Editar pesos", color = Cores.suave) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (TiposDeBarra.padrao.keys + TiposDeBarra.SEM).forEach { t ->
                    val sim = t == tipo
                    Column(
                        Modifier.weight(1f)
                            .background(Cores.cartao, RoundedCornerShape(14.dp))
                            .border(1.dp, if (sim) Cores.destaque else Cores.borda, RoundedCornerShape(14.dp))
                            .clickable { tipo = t }.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(if (t == TiposDeBarra.SEM) "Sem" else t, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (sim) Cores.texto else Cores.suave, maxLines = 1)
                        Text("${numero(ajustes.pesoDaBarra(t))} kg", fontSize = 11.sp, color = Cores.suave, maxLines = 1)
                    }
                }
            }
            Cartao {
                Desenhada(lado) { i -> lado = lado.filterIndexed { j, _ -> j != i } }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                    Text(numero(total), fontSize = 52.sp, fontWeight = FontWeight.ExtraBold)
                    Text(" kg", Modifier.padding(bottom = 10.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Cores.destaque)
                }
                Text(
                    "barra ${numero(barra)} + ${numero(lado.sum())} de cada lado",
                    Modifier.fillMaxWidth(), color = Cores.suave, fontSize = 13.sp, textAlign = TextAlign.Center,
                )
            }
            Suave(if (lado.isEmpty()) "Toque nas anilhas de um lado" else "Para tirar, toque na anilha desenhada na barra")
            FlowRow(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ajustes.anilhas.sortedDescending().forEach { a ->
                    Box(
                        Modifier.size(68.dp).background(Cores.botao, CircleShape).border(2.dp, Cores.suave.copy(alpha = 0.5f), CircleShape)
                            .clickable { lado = (lado + a).sortedDescending() }
                            .semantics { contentDescription = "Anilha de ${numero(a)}" },
                        contentAlignment = Alignment.Center,
                    ) { Text(numero(a), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
                }
                Box(
                    Modifier.size(68.dp).border(1.dp, Cores.suave.copy(alpha = 0.5f), CircleShape).clickable { nova = true },
                    contentAlignment = Alignment.Center,
                ) { Text("+ outra", fontSize = 12.sp, color = Cores.suave) }
            }
            BotaoGrande("Usar ${numero(total)} kg") { usar(total) }
        }
        if (nova) NovaAnilha({ nova = false }) { a -> lado = (lado + a).sortedDescending() }
    }
}

/** A barra com os discos dos dois lados; tocar num disco tira o par. */
@Composable
private fun Desenhada(lado: List<Double>, tirar: (Int) -> Unit) {
    val metal = Cores.suave
    Box(Modifier.fillMaxWidth().height(112.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawLine(metal, Offset(0f, center.y), Offset(size.width, center.y), 7.dp.toPx(), StrokeCap.Round)
        }
        // Com muitas anilhas os discos ficam mais estreitos para caber.
        val largura = if (lado.size > 5) 14.dp else 22.dp
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            @Composable
            fun Disco(i: Int) {
                Box(
                    Modifier.width(largura).height(altura(lado[i]))
                        .background(Cores.botao, RoundedCornerShape(6.dp)).border(1.dp, metal, RoundedCornerShape(6.dp))
                        .clickable { tirar(i) },
                    contentAlignment = Alignment.Center,
                ) { if (largura > 18.dp) Text(numero(lado[i]), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
            }
            lado.indices.reversed().forEach { Disco(it) }
            Box(Modifier.width(if (lado.size > 5) 50.dp else 100.dp))
            lado.indices.forEach { Disco(it) }
        }
    }
}

@Composable
private fun NovaAnilha(aoFechar: () -> Unit, criada: (Double) -> Unit) {
    var texto by remember { mutableStateOf("") }
    Folha(aoFechar, "Outra anilha", "Adicionar", {
        lerNumero(texto)?.takeIf { it > 0 && it <= 100 }?.let { a ->
            Acoes.ajustar { it.copy(anilhas = (it.anilhas + a).distinct().sortedDescending()) }
            criada(a)
            aoFechar()
        }
    }) { CampoNumero("Peso da anilha (kg)", texto, Modifier.fillMaxWidth()) { texto = it } }
}

/** Os pesos da academia: valem para sempre, até mudar de novo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditarPesos(voltar: () -> Unit) {
    val ajustes = Repositorio.dados.ajustes
    var digitando by remember { mutableStateOf<String?>(null) }
    var nova by remember { mutableStateOf(false) }
    fun mudar(tipo: String, kg: Double) = Acoes.ajustar { it.copy(barras = it.barras + (tipo to kg.coerceIn(0.0, 100.0))) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Voltar(voltar)
            Text("Pesos da sua academia", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        }
        Suave("Barras (toque no número para digitar)")
        Cartao {
            TiposDeBarra.padrao.keys.forEach { t ->
                val kg = ajustes.pesoDaBarra(t)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t, Modifier.weight(1f))
                    BotaoMenor("−") { mudar(t, kg - 1) }
                    Text(
                        "${numero(kg)} kg", Modifier.width(64.dp).clickable { digitando = t },
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    )
                    BotaoMenor("+") { mudar(t, kg + 1) }
                }
            }
        }
        Suave("Anilhas que existem aí")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ajustes.anilhas.sortedDescending().forEach { a ->
                BotaoMenor("${numero(a)}  ✕") { Acoes.ajustar { it.copy(anilhas = it.anilhas - a) } }
            }
        }
        BotaoMenor("+ Adicionar anilha", Modifier.fillMaxWidth()) { nova = true }
        TextButton(onClick = { Acoes.ajustar { it.copy(barras = TiposDeBarra.padrao, anilhas = Anilhas.disponiveis) } }) {
            Text("Voltar aos pesos comuns", color = Cores.suave)
        }
        BotaoGrande("Pronto", aoTocar = voltar)
    }
    digitando?.let { t -> DialogoNumero("Barra ${t.lowercase()} (kg)", ajustes.pesoDaBarra(t), { digitando = null }) { mudar(t, it) } }
    if (nova) NovaAnilha({ nova = false }) {}
}
