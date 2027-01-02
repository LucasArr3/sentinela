package com.lucasarr.treino

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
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

    val estilo get() = Repositorio.dados.ajustes.estilo
    val neon get() = estilo == EstiloVisual.NEON
    val limpo get() = estilo == EstiloVisual.LIMPO
    val energia get() = estilo == EstiloVisual.ENERGIA

    private fun tom(neonE: Long, neonC: Long, limpoE: Long, limpoC: Long, energiaE: Long, energiaC: Long) = Color(
        when (estilo) {
            EstiloVisual.NEON -> if (claro) neonC else neonE
            EstiloVisual.LIMPO -> if (claro) limpoC else limpoE
            EstiloVisual.ENERGIA -> if (claro) energiaC else energiaE
        },
    )

    val fundo get() = tom(0xFF06070A, 0xFFF6F7FB, 0xFF0B0B0C, 0xFFFFFFFF, 0xFF0C0E1A, 0xFFF7F7FC)
    val cartao get() = tom(0xFF0F1218, 0xFFFFFFFF, 0xFF161618, 0xFFF5F5F7, 0xFF161A2C, 0xFFFFFFFF)
    val botao get() = tom(0xFF1E232E, 0xFFE9EBF2, 0xFF26262A, 0xFFE8E8ED, 0xFF262B44, 0xFFECECF5)
    val texto get() = if (claro) Color(0xFF0B0E14) else Color(0xFFF6F7F9)
    val suave get() = tom(0xFF868F9F, 0xFF666D7A, 0xFF8E8E96, 0xFF75757B, 0xFF9095B2, 0xFF6C708A)
    val borda get() = when {
        limpo -> Color.Transparent
        claro -> Color(0xFFE6E8EF)
        else -> Color.White.copy(alpha = 0.08f)
    }

    /** A cor escolhida, pura. */
    val corDoApp get() = Color(Repositorio.dados.ajustes.corPrincipal)
    private fun sobreCor(cor: Color) = if (cor.luminance() > 0.35f) Color(0xFF0B0D11) else Color.White

    /** Textos e detalhes. No claro, cor muito viva não dá leitura sobre o branco: vira quase preto. */
    val destaque: Color get() = if (claro && corDoApp.luminance() > 0.35f) Color(0xFF0B0E14) else corDoApp

    /** Cor do que vai por cima do destaque. */
    val sobre get() = if (claro && corDoApp.luminance() > 0.35f) corDoApp else sobreCor(destaque)

    /** O preenchimento do botão principal. */
    val primaria get() = if (limpo) texto else corDoApp
    val sobrePrimaria get() = if (limpo) fundo else sobreCor(corDoApp)

    /** A segunda cor do degradê do estilo Energia: a mesma cor, um pouco girada. */
    val corDoApp2: Color get() {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(corDoApp.toArgb(), hsv)
        return Color(android.graphics.Color.HSVToColor(floatArrayOf((hsv[0] + 60f) % 360f, hsv[1], hsv[2])))
    }

    // O cartão principal (o treino da vez).
    val heroTexto get() = when {
        energia -> sobreCor(corDoApp)
        neon && claro -> Color.White
        else -> texto
    }
    val heroSuave get() = when {
        energia -> heroTexto.copy(alpha = 0.75f)
        neon && claro -> Color(0xFFA7AFBF)
        else -> suave
    }
    val heroRotulo get() = if (neon) corDoApp else heroSuave
    val heroBotao get() = if (energia) Color.White else primaria
    val heroSobreBotao get() = if (energia) Color(0xFF14102E) else sobrePrimaria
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

/** O acabamento dos cartões, de acordo com o estilo. */
fun Modifier.vidro(forma: Shape, destacado: Boolean = false): Modifier {
    val borda = if (destacado) Cores.destaque else Cores.borda
    return clip(forma).background(Cores.cartao)
        .background(if (destacado) Cores.destaque.copy(alpha = 0.08f) else Color.Transparent)
        .border(1.dp, borda, forma)
}

/** Luz em volta, só no Neon escuro. */
fun Modifier.brilho(canto: Dp, forca: Float = 1f): Modifier =
    if (!Cores.neon || Cores.claro) this else drawBehind {
        val cor = Cores.corDoApp
        val passo = 2.dp.toPx()
        for (i in 1..6) {
            val fora = passo * i - passo / 2
            drawRoundRect(
                cor.copy(alpha = 0.16f * forca * (1f - i / 7f)), Offset(-fora, -fora), Size(size.width + 2 * fora, size.height + 2 * fora),
                CornerRadius(canto.toPx() + fora), style = Stroke(passo),
            )
        }
    }

/** O cartão do treino da vez: luz no Neon, cheio no Limpo, degradê no Energia. */
fun Modifier.heroi(canto: Dp = 26.dp): Modifier {
    val forma = RoundedCornerShape(canto)
    return brilho(canto).clip(forma).then(
        when {
            Cores.energia -> Modifier.background(Brush.linearGradient(listOf(Cores.corDoApp, Cores.corDoApp2)))
            Cores.limpo -> Modifier.background(Cores.cartao)
            Cores.claro -> Modifier.background(Color(0xFF0B0E14))
            else -> Modifier.background(Cores.cartao).background(Cores.corDoApp.copy(alpha = 0.06f)).border(1.5.dp, Cores.corDoApp, forma)
        },
    )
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
fun BotaoGrande(texto: String, modifier: Modifier = Modifier, cor: Color = Cores.destaque, noHeroi: Boolean = false, aoTocar: () -> Unit) {
    val principal = cor == Cores.destaque
    val canto = if (Cores.limpo) 28.dp else 16.dp
    val fundo = when {
        noHeroi -> SolidColor(Cores.heroBotao)
        principal && Cores.energia -> Brush.horizontalGradient(listOf(Cores.corDoApp, Cores.corDoApp2))
        principal -> SolidColor(Cores.primaria)
        else -> SolidColor(cor)
    }
    Button(
        onClick = aoTocar,
        modifier = modifier.fillMaxWidth().height(54.dp).then(if (principal) Modifier.brilho(canto, 1.4f) else Modifier)
            .clip(RoundedCornerShape(canto)).background(fundo),
        shape = RoundedCornerShape(canto),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = if (noHeroi) Cores.heroSobreBotao else if (principal) Cores.sobrePrimaria else Cores.texto,
        ),
    ) { Text(texto, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) }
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
