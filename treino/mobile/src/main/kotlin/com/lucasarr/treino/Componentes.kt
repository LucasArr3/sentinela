package com.lucasarr.treino

import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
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
    /** O celular está no modo claro (vale só para o "Automático"). */
    var sistemaClaro by mutableStateOf(false)
    val claro get() = when (Repositorio.dados.ajustes.modoDeTela) {
        ModoDeTela.CLARO -> true
        ModoDeTela.ESCURO -> false
        ModoDeTela.AUTOMATICO -> sistemaClaro
    }

    val fundo get() = Color(if (claro) 0xFFF3F4F7 else 0xFF0B0D11)
    val cartao get() = Color(if (claro) 0xFFFFFFFF else 0xFF14171E)
    val botao get() = Color(if (claro) 0xFFE8EAF0 else 0xFF232833)
    val texto get() = if (claro) Color(0xFF14161B) else Color.White
    val suave get() = Color(if (claro) 0xFF5B6371 else 0xFF8B93A1)
    /** O contorno fino que dá o efeito de vidro aos cartões. */
    val borda get() = if (claro) Color.Black.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.08f)

    /** No claro a cor do app escurece, para continuar legível sobre o branco. */
    val destaque: Color get() {
        val cor = Color(Repositorio.dados.ajustes.corPrincipal)
        return if (claro) lerp(cor, Color.Black, 0.45f) else cor
    }

    /** Cor do texto que vai por cima do destaque. */
    val sobre get() = if (claro || Tons.textoBranco(Repositorio.dados.ajustes.corPrincipal)) Color.White else Color(0xFF0B0D11)
    val planilha get() = destaque
    val alerta get() = Color(if (claro) 0xFF8A5A00 else 0xFFFFD66B)
    val alertaFundo get() = Color(if (claro) 0xFFFFF1C9 else 0xFF2A2410)
    val perigo get() = Color(if (claro) 0xFFB3261E else 0xFFFF8F8F)
}

@Composable
fun Tema(conteudo: @Composable () -> Unit) {
    val sistemaEscuro = isSystemInDarkTheme()
    SideEffect { Cores.sistemaClaro = !sistemaEscuro }
    val vista = LocalView.current
    val claro = Cores.claro
    val fundo = Cores.fundo
    SideEffect {
        val janela = (vista.context as? android.app.Activity)?.window ?: return@SideEffect
        janela.statusBarColor = fundo.toArgb()
        janela.navigationBarColor = fundo.toArgb()
        janela.decorView.setBackgroundColor(fundo.toArgb())
        @Suppress("DEPRECATION")
        janela.decorView.systemUiVisibility =
            if (claro) android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0
    }
    val esquema = if (claro) lightColorScheme() else darkColorScheme()
    MaterialTheme(
        // Campos de escrever e menus com os mesmos cantos do resto do app.
        shapes = androidx.compose.material3.Shapes(extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)),
        colorScheme = esquema.copy(
            primary = Cores.destaque,
            onPrimary = Cores.sobre,
            secondaryContainer = Cores.botao,
            onSecondaryContainer = Cores.texto,
            background = Cores.fundo,
            onBackground = Cores.texto,
            surface = Cores.fundo,
            onSurface = Cores.texto,
            surfaceVariant = Cores.cartao,
            surfaceContainer = Cores.cartao,
            surfaceContainerLow = Cores.cartao,
            surfaceContainerHigh = Cores.cartao,
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides Cores.texto, content = conteudo)
    }
}

/** As janelas têm a própria barra do sistema: pinta da cor certa. */
@Composable
fun BarrasDaJanela(cor: Color) {
    val vista = LocalView.current
    val claro = Cores.claro
    SideEffect {
        val janela = generateSequence<Any>(vista) { (it as? android.view.View)?.parent }
            .filterIsInstance<DialogWindowProvider>().firstOrNull()?.window ?: return@SideEffect
        janela.navigationBarColor = cor.toArgb()
        if (android.os.Build.VERSION.SDK_INT >= 29) janela.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(janela, janela.decorView).apply {
            isAppearanceLightNavigationBars = claro
            isAppearanceLightStatusBars = claro
        }
    }
}

/** Janela que sobe de baixo: título, conteúdo e botões grandes, fáceis de acertar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Folha(
    aoFechar: () -> Unit,
    titulo: String? = null,
    botao: String? = null,
    aoBotao: () -> Unit = {},
    voltar: String = "Cancelar",
    conteudo: @Composable ColumnScope.() -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = aoFechar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Cores.cartao,
        contentColor = Cores.texto,
    ) {
        BarrasDaJanela(Cores.cartao)
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            titulo?.let { Text(it, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold) }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp), content = conteudo,
            )
            if (botao != null) BotaoGrande(botao, aoTocar = aoBotao)
            TextButton(onClick = aoFechar, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(voltar, color = Cores.suave, fontSize = 16.sp) }
        }
    }
}

/** A seta de voltar, igual em todas as telas. */
@Composable
fun Voltar(aoTocar: () -> Unit) {
    IconButton(onClick = aoTocar) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Voltar", Modifier.size(32.dp), tint = Cores.destaque) }
}

/** Número inteiro com ponto nos milhares. */
fun milhar(valor: Double): String = java.text.NumberFormat.getIntegerInstance(java.util.Locale("pt", "BR")).format(valor.toLong())

/** O acabamento de vidro: um brilho que desce do alto e uma borda fina. */
fun Modifier.vidro(forma: Shape, destacado: Boolean = false): Modifier {
    val brilho = if (destacado) Cores.destaque.copy(alpha = 0.18f) else Cores.texto.copy(alpha = 0.05f)
    val borda = if (destacado) Cores.destaque.copy(alpha = 0.7f) else Cores.borda
    return clip(forma).background(Cores.cartao)
        .background(Brush.verticalGradient(listOf(brilho, Color.Transparent), endY = 260f))
        .border(1.dp, borda, forma)
}

@Composable
fun Cartao(modifier: Modifier = Modifier, destacado: Boolean = false, conteudo: @Composable ColumnScope.() -> Unit) {
    val forma = RoundedCornerShape(22.dp)
    Column(
        Modifier.fillMaxWidth().clip(forma).then(modifier).vidro(forma, destacado).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = conteudo,
    )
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
        // O botão principal tem um degradê leve, que dá o ar de luz.
        modifier = modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(listOf(cor, lerp(cor, Color.White, if (cor == Cores.destaque) 0.22f else 0f)))),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = if (cor == Cores.destaque) Cores.sobre else Cores.texto,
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
        colors = ButtonDefaults.buttonColors(containerColor = Cores.botao, contentColor = Cores.texto),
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
        colors = ButtonDefaults.buttonColors(containerColor = Cores.botao, contentColor = Cores.texto),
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
    Folha(aoFechar, titulo, "Salvar", { lerNumero(texto)?.let(aoSalvar); aoFechar() }) {
        CampoNumero(titulo, texto, Modifier.fillMaxWidth()) { texto = it }
    }
}

@Composable
fun Confirmar(pergunta: String, sim: String, aoFechar: () -> Unit, aoConfirmar: () -> Unit) {
    Folha(aoFechar, botao = sim, aoBotao = { aoConfirmar(); aoFechar() }) { Text(pergunta, fontSize = 17.sp) }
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
