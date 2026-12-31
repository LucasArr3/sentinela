package com.lucasarr.treino

import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Cores {
    val fundo = Color(0xFF0D0F13)
    val cartao = Color(0xFF171A21)
    val botao = Color(0xFF262B35)
    val destaque get() = Color(Repositorio.dados.ajustes.corPrincipal)

    /** Cor do texto que vai por cima do destaque. */
    val sobre get() = if (Tons.textoBranco(Repositorio.dados.ajustes.corPrincipal)) Color.White else fundo
    val planilha get() = Color(Repositorio.dados.ajustes.corDoDescanso)
    val suave = Color(0xFF8B93A1)
    val alerta = Color(0xFFFFD66B)
    val alertaFundo = Color(0xFF2A2410)
}

@Composable
fun Tema(conteudo: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Cores.destaque,
            onPrimary = Cores.sobre,
            secondaryContainer = Cores.botao,
            background = Cores.fundo,
            surface = Cores.fundo,
            surfaceVariant = Cores.cartao,
            surfaceContainerHigh = Cores.cartao,
        ),
        content = conteudo,
    )
}

@Composable
fun Cartao(modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Cores.cartao),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = conteudo)
    }
}

@Composable
fun Titulo(texto: String) = Text(texto, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)

@Composable
fun Suave(texto: String, modifier: Modifier = Modifier) = Text(texto, modifier, color = Cores.suave, fontSize = 14.sp)

/** Duas ou mais opções lado a lado, sem marcas de visto. */
@Composable
fun <T> Seletor(opcoes: List<Pair<T, String>>, escolhido: T, aoEscolher: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Cores.cartao, RoundedCornerShape(14.dp)).padding(4.dp)) {
        opcoes.forEach { (valor, nome) ->
            val sim = valor == escolhido
            Text(
                nome,
                Modifier.weight(1f)
                    .background(if (sim) Cores.destaque else Color.Transparent, RoundedCornerShape(11.dp))
                    .clickable { aoEscolher(valor) }
                    .padding(vertical = 11.dp),
                color = if (sim) Cores.sobre else Cores.suave, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun BotaoGrande(texto: String, modifier: Modifier = Modifier, cor: Color = Cores.destaque, aoTocar: () -> Unit) {
    Button(
        onClick = aoTocar,
        modifier = modifier.fillMaxWidth().height(64.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = cor,
            contentColor = if (cor == Cores.destaque) Cores.sobre else Color.White,
        ),
    ) { Text(texto, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold) }
}

/** Para botões lado a lado: mesma altura, mesmo formato e ícone desenhado (não emoji). */
@Composable
fun BotaoComIcone(texto: String, icone: ImageVector, modifier: Modifier = Modifier, aoTocar: () -> Unit) {
    Button(
        onClick = aoTocar,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Cores.botao, contentColor = Color.White),
    ) {
        Icon(icone, null, Modifier.padding(end = 6.dp).size(18.dp))
        Text(texto, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun BotaoMenor(texto: String, modifier: Modifier = Modifier, aoTocar: () -> Unit) {
    Button(
        onClick = aoTocar,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Cores.botao, contentColor = Color.White),
    ) { Text(texto, fontWeight = FontWeight.Bold) }
}

@Composable
fun CampoNumero(rotulo: String, valor: String, modifier: Modifier = Modifier, aoMudar: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = aoMudar,
        modifier = modifier,
        label = { Text(rotulo) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
}

@Composable
fun DialogoNumero(titulo: String, inicial: Double, aoFechar: () -> Unit, aoSalvar: (Double) -> Unit) {
    var texto by remember { mutableStateOf(numero(inicial)) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(titulo) },
        text = { CampoNumero(titulo, texto) { texto = it } },
        confirmButton = { TextButton(onClick = { lerNumero(texto)?.let(aoSalvar); aoFechar() }) { Text("Salvar") } },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } },
    )
}

@Composable
fun Confirmar(pergunta: String, sim: String, aoFechar: () -> Unit, aoConfirmar: () -> Unit) {
    AlertDialog(
        onDismissRequest = aoFechar,
        text = { Text(pergunta) },
        confirmButton = { TextButton(onClick = { aoConfirmar(); aoFechar() }) { Text(sim) } },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } },
    )
}

/** Gráfico de linha: um ponto por registro, do mais antigo para o mais novo. */
@Composable
fun Grafico(pontos: List<Pair<Long, Double>>, unidade: String) {
    if (pontos.isEmpty()) {
        Suave("Ainda não há registros.")
        return
    }
    val menor = pontos.minOf { it.second }
    val maior = pontos.maxOf { it.second }
    Suave("Maior: ${numero(maior)} $unidade • Menor: ${numero(menor)} $unidade")
    Canvas(Modifier.fillMaxWidth().height(140.dp).padding(6.dp)) {
        val faixa = (maior - menor).takeIf { it > 0 } ?: 1.0
        val posicoes = pontos.mapIndexed { i, (_, v) ->
            val x = if (pontos.size == 1) size.width / 2 else size.width * i / (pontos.size - 1)
            val y = if (maior == menor) size.height / 2 else size.height * (1f - ((v - menor) / faixa).toFloat())
            Offset(x, y)
        }
        posicoes.zipWithNext { a, b -> drawLine(Cores.destaque, a, b, strokeWidth = 3.dp.toPx()) }
        posicoes.forEach { drawCircle(Cores.destaque, 4.dp.toPx(), it) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Suave(dataCurta(pontos.first().first))
        Suave(dataCurta(pontos.last().first))
    }
}
