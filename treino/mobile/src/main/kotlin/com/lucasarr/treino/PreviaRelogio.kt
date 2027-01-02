package com.lucasarr.treino

import androidx.compose.material3.HorizontalDivider
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Escolha e personalização do descanso no relógio, com a prévia na hora. Vai sozinho para o relógio. */
@Composable
fun TelaDescansoRelogio(voltar: () -> Unit) {
    BackHandler(onBack = voltar)
    val a = Repositorio.dados.ajustes
    var novo by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Voltar(voltar)
        Titulo("Descanso no relógio")
        Spacer(Modifier.height(10.dp))
        // A prévia fica parada no alto enquanto o resto rola.
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Miniatura(a.estiloDescanso, a, novo, 190.dp)
            Text(a.estiloDescanso.nome, Modifier.padding(vertical = 6.dp), color = Cores.destaque, fontWeight = FontWeight.Bold)
        }
        Seletor(listOf(false to "Entre as séries", true to "Exercício novo"), novo) { novo = it }
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = Cores.borda)

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CorDoRelogio()
            Secao("Estilos")
            EstiloDescanso.entries.chunked(3).forEach { trio ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    trio.forEach { e ->
                        val sim = e == a.estiloDescanso
                        Column(
                            Modifier.size(width = 104.dp, height = 138.dp).clickable { Acoes.ajustar { it.copy(estiloDescanso = e) } },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Miniatura(e, a, novo, 100.dp, sim)
                            Text(e.nome, fontSize = 12.sp, lineHeight = 14.sp, color = if (sim) Cores.destaque else Cores.suave)
                        }
                    }
                    repeat(3 - trio.size) { Spacer(Modifier.size(104.dp)) }
                }
            }
            Secao("Personalizar: tamanho")
            Seletor(TamanhoTexto.entries.map { it to it.nome }, a.tamanhoTexto) { v -> Acoes.ajustar { it.copy(tamanhoTexto = v) } }
            Secao("Cor das informações")
            Seletor(CorTexto.entries.map { it to it.nome }, a.corTexto) { v -> Acoes.ajustar { it.copy(corTexto = v) } }
            Secao("Negrito")
            Seletor(NegritoTexto.entries.map { it to it.nome }, a.negritoTexto) { v -> Acoes.ajustar { it.copy(negritoTexto = v) } }
            Secao("Como escrever a série")
            Seletor(FormatoSerie.entries.map { it to it.nome }, a.formatoSerie) { v -> Acoes.ajustar { it.copy(formatoSerie = v) } }
            Secao("Quilos e repetições")
            Seletor(listOf(true to "Mostrar", false to "Esconder"), a.mostrarCarga) { v -> Acoes.ajustar { it.copy(mostrarCarga = v) } }
            BotaoMenor("Voltar ao padrão", Modifier.fillMaxWidth()) {
                Acoes.ajustar {
                    it.copy(
                        tamanhoTexto = TamanhoTexto.NORMAL, corTexto = CorTexto.ESTILO, negritoTexto = NegritoTexto.ESTILO,
                        formatoSerie = FormatoSerie.ESTILO, mostrarCarga = true,
                    )
                }
            }
            Suave("As mudanças passam para o relógio quando os dois estiverem conectados.")
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun Miniatura(estilo: EstiloDescanso, a: Ajustes, novo: Boolean, lado: Dp, escolhido: Boolean = false) {
    val context = LocalContext.current
    val figura = remember { DesenhoDescanso.figura(context, "supino-maquina") }
    val exemplo = ASeguir(novo, "Supino na máquina", if (novo) 1 else 2, 4, "10", 8, 8, 10, false)
    val tela = PainelDescanso.montar(estilo, a, EstadoDescanso("01:43", 0.82f, 72, if (novo) 0 else 1, exemplo, hora = "14:35"))
    Canvas(
        Modifier.size(lado).background(Color.Black, CircleShape)
            .border(2.dp, if (escolhido) Cores.destaque else Cores.botao, CircleShape),
    ) {
        drawIntoCanvas { DesenhoDescanso.pintar(it.nativeCanvas, size.minDimension, tela, a, figura) }
    }
}

/** O anel e o relógio do descanso, e as telas de cardio, podem ter uma cor só deles. */
@Composable
fun CorDoRelogio() {
    val a = Repositorio.dados.ajustes
    var nova by remember { mutableStateOf(false) }
    // O azul que o relógio usava vem primeiro.
    val prontas = listOf("Azul" to 0xFF1E78FF) + CorTema.entries.filter { it != CorTema.AZUL && it != CorTema.AZUL_FORTE }.map { it.nome to it.destaque }
    val propria = a.corRelogio != null && prontas.none { it.second == a.corRelogio }
    fun escolher(cor: Long?) = Acoes.ajustar { it.copy(corRelogio = cor) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Suave("Cor do descanso e do cardio no relógio")
        Seletor(listOf(true to "Igual ao app", false to "Outra"), a.corRelogio == null) { igual ->
            if (igual) escolher(null) else if (a.corRelogio == null) escolher(prontas.first().second)
        }
        if (a.corRelogio != null) (prontas.map { it as Pair<String, Long>? } + null).chunked(4).forEach { fileira ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                fileira.forEach { item ->
                    if (item == null) Bolinha(if (propria) Color(a.corRelogio!!) else Cores.botao, "Outra cor no relógio", propria, "+") { nova = true }
                    else Bolinha(Color(item.second), "${item.first} no relógio", a.corRelogio == item.second) { escolher(item.second) }
                }
                repeat(4 - fileira.size) { Spacer(Modifier.size(44.dp)) }
            }
        }
    }
    if (nova) EscolherCor(a.corDoDescanso, { nova = false }) { cor ->
        escolher(cor)
        nova = false
    }
}
