package com.lucasarr.treino

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Formato(val nome: String, val largura: Int, val altura: Int) {
    STORIES("Stories", 1080, 1920),
    FEED("Feed", 1080, 1350),
    QUADRADO("Quadrado", 1080, 1080),
}

enum class Modelo(val nome: String) {
    ADESIVO("Adesivo sem fundo"),
    FOTO("Sobre a foto"),
    MAPA("Percurso / músculos"),
    PLACAR("Placar"),
    FICHA("Ficha do treino"),
    RECIBO("Recibo"),
    ANEL("Anel"),
    REVISTA("Capa de revista"),
    MONTAGEM("Minha montagem"),
}

/** Os dados que a pessoa pode pôr sobre a foto. */
fun camposDe(d: Cartaz): List<Pair<String, String>> = listOfNotNull(
    if (d.cardio) "Distância" to "${d.distancia} km" else null,
    "Tempo" to d.tempo,
    if (d.cardio) "Ritmo /km" to d.ritmo else "Volume" to "${d.volume} kg",
    if (d.cardio) null else "Séries" to "${d.series}",
    d.kcal?.let { "Calorias" to "$it" },
    d.fcMedia?.let { "BPM médio" to "$it" },
    if (d.recordes > 0) "Recordes" to "${d.recordes}" else null,
)

/** Frases prontas; a pessoa também pode escrever a sua. */
fun frasesDe(d: Cartaz) = listOf(
    "Treino feito.", "Hoje foi dia de ${d.nome.lowercase()}.",
    "Mais forte que ontem.", "Constância vence.", "Sem desculpas.", "Um dia de cada vez.", "Só termina quando acaba.",
)

/** Como cada estilo começa antes de a pessoa mexer. */
fun montagemDe(modelo: Modelo) =
    Montagem(frase = if (modelo == Modelo.MONTAGEM) "Treino feito." else "", fraseY = alturaDaFrase(modelo))

/** Onde a frase começa em cada estilo, para não cair em cima do que já está escrito. */
fun alturaDaFrase(modelo: Modelo) = when (modelo) {
    Modelo.MONTAGEM -> 0.16f
    Modelo.PLACAR -> 0.17f
    Modelo.REVISTA -> 0.46f
    Modelo.FOTO -> 0.58f
    Modelo.FICHA, Modelo.RECIBO -> 0.93f
    else -> 0.69f
}

/** Os dados marcados: os escolhidos ou, na montagem, os três primeiros. */
fun marcados(d: Cartaz, m: Montagem): List<String> = m.campos ?: camposDe(d).take(3).map { it.first }

/** Quanto a foto pode andar para cada lado sem deixar buraco, em fração da imagem. */
fun folgaDaFoto(foto: Bitmap, formato: Formato, m: Montagem): Pair<Float, Float> {
    val deitada = m.fotoGiro % 2 != 0
    val fl = (if (deitada) foto.height else foto.width).toFloat()
    val fa = (if (deitada) foto.width else foto.height).toFloat()
    val s = maxOf(formato.largura / fl, formato.altura / fa) * m.fotoZoom
    return (fl * s - formato.largura) / 2 / formato.largura to (fa * s - formato.altura) / 2 / formato.altura
}

/** Desenha as imagens para postar. A mesma rotina serve para a prévia e para o arquivo final. */
class Desenho(context: Context) {
    private val anton = Typeface.createFromAsset(context.assets, "fontes/Anton.ttf")
    private val manuscrita = Typeface.createFromAsset(context.assets, "fontes/Caveat.ttf")
    private val normal = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val forte = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val fixa = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)

    private val branco = 0xFFFFFFFF.toInt()
    private val claro = 0xFFC3C9D4.toInt()
    private val cinza = 0xFF8B93A1.toInt()
    private val escuro = 0xFF0D0F13.toInt()
    private val tinta = 0xFF111111.toInt()

    /** [escala] 1 gera o tamanho final; menor que 1, a prévia. */
    fun imagem(
        modelo: Modelo, formato: Formato, d: Cartaz, foto: Bitmap?, destaque: Int, escala: Float = 1f, montagem: Montagem? = null,
        mapa: MapaPronto? = null,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap((formato.largura * escala).toInt(), (formato.altura * escala).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        c.scale(escala, escala)
        val m = montagem ?: montagemDe(modelo)
        // O mapa entra no estilo de percurso; sem escolha, só quando não há foto.
        val comMapa = mapa?.takeIf { modelo == Modelo.MAPA && (m.mapa > 0 || (m.mapa < 0 && foto == null)) }
        val folha = Folha(c, formato.largura.toFloat(), formato.altura.toFloat(), d, foto, destaque, m, comMapa)
        if (modelo == Modelo.MONTAGEM) folha.montar() else folha.desenhar(modelo)
        folha.frase()
        return bitmap
    }

    private inner class Folha(
        val c: Canvas, val w: Float, val h: Float, val d: Cartaz, val foto: Bitmap?, val destaque: Int,
        val m: Montagem, val mapa: MapaPronto?,
    ) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private var sombraNoTexto = false

        fun texto(t: String, x: Float, y: Float, tam: Float, cor: Int = branco, alinhar: Paint.Align = Paint.Align.LEFT, fonte: Typeface = forte, max: Float = w) {
            p.shader = null
            p.style = Paint.Style.FILL
            p.color = cor
            p.typeface = fonte
            p.textSize = tam
            p.textAlign = alinhar
            val medida = p.measureText(t)
            if (medida > max) p.textSize = tam * max / medida
            if (sombraNoTexto) p.setShadowLayer(14f, 0f, 2f, 0x99000000.toInt())
            c.drawText(t, x, y, p)
            p.clearShadowLayer()
        }

        fun meio(t: String, x: Float, y: Float, tam: Float, cor: Int = branco, fonte: Typeface = forte, max: Float = w - 80) =
            texto(t, x, y, tam, cor, Paint.Align.CENTER, fonte, max)

        fun caixa(x: Float, y: Float, largura: Float, altura: Float, cor: Int) {
            p.shader = null
            p.style = Paint.Style.FILL
            p.color = cor
            c.drawRect(x, y, x + largura, y + altura, p)
        }

        fun degrade(de: Float, ate: Float, cor0: Int, cor1: Int) {
            p.style = Paint.Style.FILL
            p.shader = LinearGradient(0f, de, 0f, ate, cor0, cor1, Shader.TileMode.CLAMP)
            c.drawRect(0f, de, w, ate, p)
            p.shader = null
        }

        /** Preenche o fundo com a foto escolhida ou com um cinza em degradê. */
        fun fundo(comFoto: Boolean = true): Boolean {
            caixa(0f, 0f, w, h, escuro)
            if (!comFoto) return false
            val f = foto
            if (f != null) {
                val deitada = m.fotoGiro % 2 != 0
                val fl = (if (deitada) f.height else f.width).toFloat()
                val fa = (if (deitada) f.width else f.height).toFloat()
                val s = maxOf(w / fl, h / fa) * m.fotoZoom
                val sobraX = (fl * s - w) / 2
                val sobraY = (fa * s - h) / 2
                val dx = (m.fotoX * w).coerceIn(-sobraX.coerceAtLeast(0f), sobraX.coerceAtLeast(0f))
                val dy = (m.fotoY * h).coerceIn(-sobraY.coerceAtLeast(0f), sobraY.coerceAtLeast(0f))
                p.color = branco
                c.save()
                c.translate(w / 2 + dx, h / 2 + dy)
                c.rotate(90f * m.fotoGiro)
                c.drawBitmap(f, null, RectF(-f.width * s / 2, -f.height * s / 2, f.width * s / 2, f.height * s / 2), p)
                c.restore()
                if (m.fotoLuz < 0) caixa(0f, 0f, w, h, ((-m.fotoLuz * 255).toInt() shl 24))
                if (m.fotoLuz > 0) caixa(0f, 0f, w, h, ((m.fotoLuz * 255).toInt() shl 24) or 0xFFFFFF)
                return true
            }
            degrade(0f, h, 0xFF3A4252.toInt(), 0xFF11141A.toInt())
            return false
        }

        private val principal get() = if (d.cardio) d.distancia to "km" else d.volume to "kg levantados"

        /** Daqui em diante o desenho anda e cresce conforme o que a pessoa arrumou. */
        private fun mexer() {
            c.save()
            c.translate((m.dadosX - 0.5f) * w, (m.dadosY - 0.5f) * h)
            c.scale(m.dadosTamanho, m.dadosTamanho, w / 2, h / 2)
            if (m.dadosX != 0.5f || m.dadosY != 0.5f || m.dadosTamanho != 1f) sombraNoTexto = true
        }

        /** A frase fica por cima de tudo, em qualquer estilo. */
        fun frase() {
            c.restoreToCount(1)
            if (m.frase.isBlank()) return
            sombraNoTexto = true
            val letra = m.letra.coerceIn(0, 2)
            val fonte = listOf(anton, manuscrita, forte)[letra]
            val tamanho = listOf(140f, 160f, 92f)[letra] * m.fraseTamanho
            val texto = if (letra == 0) m.frase.uppercase() else m.frase
            // Quebra a frase em linhas que cabem na imagem.
            p.typeface = fonte
            p.textSize = tamanho
            val prontas = mutableListOf("")
            texto.split(" ").forEach { palavra ->
                val junta = (prontas.last() + " " + palavra).trim()
                if (p.measureText(junta) <= w * 0.86f || prontas.last().isEmpty()) prontas[prontas.lastIndex] = junta
                else prontas.add(palavra)
            }
            val inicio = m.fraseY * h - (prontas.size - 1) * tamanho * 0.55f
            prontas.forEachIndexed { i, l -> meio(l, m.fraseX * w, inicio + i * tamanho * 1.1f, tamanho, m.cor, fonte, w * 0.92f) }
        }

        private val itens: List<Pair<String, String>>
            get() {
                m.campos?.let { escolhidos ->
                    val grande = if (d.cardio) "Distância" else "Volume"
                    return camposDe(d).filter { it.first in escolhidos && it.first != grande }.take(4)
                }
                val calorias = d.kcal?.let { "Calorias" to "$it" } ?: d.fcMedia?.let { "♥\uFE0E médio" to "$it" }
                val base = if (d.cardio) listOf("Tempo" to d.tempo, "Ritmo /km" to d.ritmo)
                else listOf("Tempo" to d.tempo, "Séries" to "${d.series}")
                return base + listOfNotNull(calorias)
            }

        fun fileira(y: Float, cor: Int = branco) {
            val lista = itens
            if (lista.isEmpty()) return
            lista.forEachIndexed { i, (rotulo, valor) ->
                val x = w * (i + 0.5f) / lista.size
                meio(rotulo.uppercase(), x, y, 30f, claro, forte, w / lista.size - 20)
                meio(valor, x, y + 80, 66f, cor, anton, w / lista.size - 20)
            }
        }

        fun marca(y: Float, cor: Int = destaque) =
            meio("TREINO • " + SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(d.data)), w / 2, y, 30f, cor)

        fun percurso(x: Float, y: Float, largura: Float, altura: Float, cor: Int, grossura: Float) {
            val pontos = Rota.desenhar(d.rota, largura, altura)
            if (pontos.isEmpty()) return
            val caminho = Path()
            pontos.forEachIndexed { i, (a, b) -> if (i == 0) caminho.moveTo(x + a, y + b) else caminho.lineTo(x + a, y + b) }
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = grossura
            p.strokeJoin = Paint.Join.ROUND
            p.strokeCap = Paint.Cap.ROUND
            p.color = cor
            c.drawPath(caminho, p)
            p.style = Paint.Style.FILL
            listOf(pontos.first() to branco, pontos.last() to cinza).forEach { (ponto, c2) ->
                p.color = c2
                c.drawCircle(x + ponto.first, y + ponto.second, grossura * 1.5f, p)
            }
        }

        private fun barras(x: Float, y: Float, largura: Float) {
            val maior = d.musculos.firstOrNull()?.second ?: return
            d.musculos.take(5).forEachIndexed { i, (nome, n) ->
                val base = y + i * minOf(130f, h * 0.09f)
                texto(nome, x, base, 44f)
                texto(if (n == 1) "1 série" else "$n séries", x + largura, base, 40f, cinza, Paint.Align.RIGHT)
                caixa(x, base + 20, largura, 22f, 0xFF232833.toInt())
                caixa(x, base + 20, largura * n / maior, 22f, destaque)
            }
        }

        /** Linhas de detalhe: os exercícios ou os quilômetros. */
        private val linhas: List<Pair<String, String>>
            get() = if (d.cardio) d.parciais.mapIndexed { i, s -> "Km ${i + 1}" to Ritmo.relogio(s) } else d.exercicios

        /** A foto da pessoa, com os dados e a frase onde ela deixou. */
        fun montar() {
            fundo()
            sombraNoTexto = true
            val escolhidos = marcados(d, m)
            val lista = camposDe(d).filter { it.first in escolhidos }
            val colunas = if (lista.size < 2) 1 else if (lista.size == 3) 3 else 2
            val celulaL = (if (colunas == 3) 345f else 460f) * m.dadosTamanho
            val celulaA = 190f * m.dadosTamanho
            val linhas = (lista.size + colunas - 1) / colunas
            val topo = (m.dadosY + 0.26f) * h - linhas * celulaA / 2
            lista.forEachIndexed { i, (rotulo, valor) ->
                val naLinha = minOf(colunas, lista.size - i / colunas * colunas)
                val x = m.dadosX * w - naLinha * celulaL / 2 + (i % colunas + 0.5f) * celulaL
                val y = topo + (i / colunas) * celulaA
                meio(rotulo.uppercase(), x, y + 42 * m.dadosTamanho, 42f * m.dadosTamanho, branco, forte, celulaL - 16)
                meio(valor, x, y + 150 * m.dadosTamanho, 112f * m.dadosTamanho, m.cor, anton, celulaL - 16)
            }
        }

        fun desenhar(modelo: Modelo) {
            val (numero, unidade) = principal
            // Sobre a cor escolhida, o texto precisa contrastar.
            val sobre = if (Color.luminance(destaque) > 0.25f) escuro else branco
            when (modelo) {
                Modelo.MONTAGEM -> Unit
                Modelo.ADESIVO -> {
                    mexer()
                    sombraNoTexto = true
                    meio(d.nome.uppercase(), w / 2, h * 0.16f, 50f)
                    val lista = listOf((if (d.cardio) "Distância" else "Volume") to "$numero ${if (d.cardio) "km" else "kg"}") + itens.take(2)
                    val passo = h * 0.17f
                    lista.forEachIndexed { i, (rotulo, valor) ->
                        meio(rotulo, w / 2, h * 0.16f + 90 + i * passo, 36f, branco, normal)
                        meio(valor, w / 2, h * 0.16f + 222 + i * passo, 120f, branco, anton)
                    }
                    if (d.cardio) percurso(w * 0.3f, h * 0.72f, w * 0.4f, h * 0.18f, destaque, 9f)
                    marca(h - 40, branco)
                }
                Modelo.FOTO -> {
                    fundo()
                    degrade(h * 0.45f, h, 0, 0xEE000000.toInt())
                    mexer()
                    texto(d.nome, 70f, h - 530, 62f, max = w - 140)
                    texto(numero, 70f, h - 310, 190f, destaque, fonte = anton, max = w - 140)
                    texto(unidade, 76f, h - 240, 40f)
                    fileira(h - 160)
                    marca(70f, branco)
                }
                Modelo.MAPA -> {
                    if (mapa != null) {
                        mapa.pintar(c, w, h, m.mapa, destaque)
                        degrade(0f, h * 0.24f, 0xE6000000.toInt(), 0)
                        degrade(h * 0.74f, h, 0, 0xE6000000.toInt())
                        meio("© OpenStreetMap", w - 130, h - 8, 22f, claro, normal)
                    } else if (fundo(foto != null)) caixa(0f, 0f, w, h, 0x66000000)
                    if (mapa == null && foto == null) sombraNoTexto = false
                    // Sobre o mapa o caminho já está no lugar certo; só os números andam.
                    if (mapa == null && d.cardio && d.rota.size > 1) percurso(90f, h * 0.2f, w - 180, h * 0.56f, destaque, 14f)
                    mexer()
                    meio(if (d.cardio) "$numero KM" else d.nome.uppercase(), w / 2, h * 0.12f + 40, if (d.cardio) 170f else 100f, branco, anton)
                    if (d.cardio) {
                        if (d.rota.size <= 1) meio(d.nome, w / 2, h / 2, 64f, claro)
                    } else {
                        meio("${d.volume} kg • ${d.series} ${if (d.series == 1) "série" else "séries"}", w / 2, h * 0.12f + 130, 46f, destaque)
                        barras(90f, h * 0.34f, w - 180)
                    }
                    fileira(h - 170)
                    marca(h - 40)
                }
                Modelo.PLACAR -> {
                    val comFoto = foto != null && fundo()
                    if (comFoto) sombraNoTexto = true else caixa(0f, 0f, w, h, destaque)
                    mexer()
                    meio(numero, w / 2, h * 0.46f, if (numero.length > 4) 330f else 420f, if (comFoto) branco else sobre, anton, w - 60)
                    meio(unidade.uppercase(), w / 2, h * 0.46f + 130, 80f, if (comFoto) branco else sobre, anton)
                    caixa(0f, h * 0.66f, w, h * 0.34f, escuro)
                    meio(d.nome.uppercase(), w / 2, h * 0.66f + 80, 52f)
                    fileira(h * 0.66f + 160)
                    marca(h - 30, branco)
                }
                Modelo.FICHA -> {
                    val comFoto = fundo()
                    caixa(0f, 0f, w, h, if (comFoto) 0xAA000000.toInt() else 0xFF000000.toInt())
                    mexer()
                    val topo = h * 0.07f
                    texto(d.nome, 70f, topo + 50, 70f, max = w - 140)
                    texto(itens.joinToString("  •  ") { (r, v) -> if (r == "Séries") (if (v == "1") "1 série" else "$v séries") else if (r == "Calorias") "$v kcal" else v }, 70f, topo + 120, 38f, claro, fonte = normal, max = w - 140)
                    val lista = linhas.take(10).ifEmpty { itens }
                    val passo = minOf(120f, (h - topo - 340) / lista.size)
                    lista.forEachIndexed { i, (nome, valor) ->
                        val y = topo + 230 + i * passo
                        caixa(50f, y - passo * 0.46f, w - 100, passo - 14, 0x22FFFFFF)
                        texto(nome, 80f, y + 8, 40f, max = w * 0.55f)
                        texto(valor, w - 80, y + 8, 40f, destaque, Paint.Align.RIGHT)
                    }
                    if (d.recordes > 0) meio("🏆 ${d.recordes} ${if (d.recordes == 1) "recorde" else "recordes"}", w / 2, h - 90, 44f, branco)
                    marca(h - 30)
                }
                Modelo.RECIBO -> {
                    fundo()
                    caixa(0f, 0f, w, h, 0x88000000.toInt())
                    mexer()
                    val itensDoRecibo = mutableListOf<Pair<String, String>>()
                    if (d.cardio) {
                        itensDoRecibo += listOf("DISTÂNCIA" to "${d.distancia} km", "TEMPO" to d.tempo, "RITMO" to "${d.ritmo}/km")
                        d.fcMedia?.let { itensDoRecibo += "BPM MÉDIO" to "$it" }
                        d.kcal?.let { itensDoRecibo += "CALORIAS" to "$it" }
                    } else {
                        itensDoRecibo += d.exercicios.take(6).map { it.first.take(17).uppercase() to it.second }
                        itensDoRecibo += listOf("" to "", "VOLUME" to "${d.volume} kg", "SÉRIES" to "${d.series}", "TEMPO" to d.tempo)
                    }
                    m.campos?.let { escolhidos ->
                        val fora = camposDe(d).map { it.first }.filter { it !in escolhidos }.map { it.uppercase().substringBefore(" /") }
                        itensDoRecibo.removeAll { it.first in fora }
                    }
                    val largura = w * 0.76f
                    val altura = minOf(h - 90, 390f + itensDoRecibo.size * 62)
                    val x = (w - largura) / 2
                    val y = (h - altura) / 2
                    val papel = 0xFFF6F3EA.toInt()
                    caixa(x, y, largura, altura, papel)
                    val serrilha = Path()
                    var i = 0f
                    while (i < largura - 1) {
                        serrilha.moveTo(x + i, y + altura)
                        serrilha.lineTo(x + i + largura / 40, y + altura + 24)
                        serrilha.lineTo(x + i + largura / 20, y + altura)
                        i += largura / 20
                    }
                    p.color = papel
                    p.style = Paint.Style.FILL
                    c.drawPath(serrilha, p)
                    meio("*** TREINO ***", w / 2, y + 85, 52f, tinta, fixa, largura - 60)
                    meio(d.nome.uppercase(), w / 2, y + 150, 36f, tinta, fixa, largura - 60)
                    meio("- - - - - - - - - - - - - -", w / 2, y + 198, 32f, cinza, fixa, largura - 60)
                    val passo = minOf(62f, (altura - 390) / itensDoRecibo.size)
                    itensDoRecibo.forEachIndexed { n, (a, b) ->
                        texto(a, x + 40, y + 265 + n * passo, 30f, tinta, fonte = fixa)
                        texto(b, x + largura - 40, y + 265 + n * passo, 30f, tinta, Paint.Align.RIGHT, fixa)
                    }
                    meio("até o próximo treino", w / 2, y + altura - 50, 46f, tinta, manuscrita)
                }
                Modelo.ANEL -> {
                    fundo(foto != null)
                    caixa(0f, 0f, w, h, 0xBB000000.toInt())
                    mexer()
                    val cx = w / 2
                    val cy = h * 0.43f
                    val r = minOf(w * 0.38f, h * 0.26f)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 44f
                    p.strokeCap = Paint.Cap.ROUND
                    // Os pedaços do anel são os músculos treinados; no cardio, os quilômetros.
                    val partes = if (d.cardio) d.parciais.map { it.toFloat() } else d.musculos.map { it.second.toFloat() }
                    val valores = partes.ifEmpty { listOf(1f) }
                    val cores = listOf(destaque, 0xFFE5E7EB.toInt(), 0xFF8B93A1.toInt(), 0xFF5B616E.toInt(), 0xFF3A404C.toInt())
                    var inicio = -90f
                    valores.forEachIndexed { i, v ->
                        val volta = 360f * v / valores.sum()
                        p.color = cores[i % cores.size]
                        c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), inicio + 3, (volta - 6).coerceAtLeast(1f), false, p)
                        inicio += volta
                    }
                    meio(numero, cx, cy + 40, 150f, branco, anton, r * 1.6f)
                    meio(unidade, cx, cy + 105, 40f, claro)
                    meio(d.nome, cx, h * 0.08f + 30, 58f)
                    d.fcMedia?.let { meio("♥\uFE0E $it bpm médio", cx, cy + r + 100, 42f, claro) }
                    fileira(h - 190)
                    marca(h - 35)
                }
                Modelo.REVISTA -> {
                    fundo()
                    degrade(h * 0.55f, h, 0, 0xEE000000.toInt())
                    degrade(0f, h * 0.3f, 0xCC000000.toInt(), 0)
                    mexer()
                    meio(if (d.cardio) d.nome.uppercase() else "TREINO FEITO", w / 2, 230f, 200f, branco, anton)
                    meio("hoje foi dia de " + d.nome.lowercase(), w / 2, 320f, 64f, destaque, manuscrita)
                    val lista = itens + ((if (d.cardio) "Distância" else "Volume") to "$numero ${if (d.cardio) "km" else "kg"}")
                    lista.forEachIndexed { i, (rotulo, valor) ->
                        val y = h - 110 - (lista.size - 1 - i) * 100
                        caixa(70f, y - 46, 8f, 56f, destaque)
                        texto(rotulo, 100f, y, 40f, fonte = normal)
                        texto(valor, w * 0.6f, y + 6, 62f, fonte = anton, max = w * 0.36f)
                    }
                    marca(h - 30)
                }
            }
        }
    }
}
