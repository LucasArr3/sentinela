package com.lucasarr.treino

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.serialization.Serializable

/** Desenhos da tela de descanso do relógio, escolhidos pelo usuário. */
@Serializable
enum class EstiloDescanso(val nome: String) {
    ORIGINAL("Original"),
    COMPACTO("Compacto"),
    COLORIDO("Colorido"),
    BRANCO("Destaque branco"),
    SO_SERIE("Só a série"),
    ANEL_SERIES("Anel das séries"),
    LATERAIS("Botões nas laterais"),
    LIMPO("Limpo"),
    MOSTRADOR("Mostrador"),
    FIGURA("Com a figura"),
    MEIA_LUA("Meia-lua"),
}

@Serializable
enum class TamanhoTexto(val nome: String, val fator: Float) { PEQUENO("Menor", 0.88f), NORMAL("Normal", 1f), GRANDE("Maior", 1.14f) }

@Serializable
enum class CorTexto(val nome: String) { ESTILO("Do estilo"), BRANCO("Branco"), CINZA("Cinza"), APP("Cor do app") }

@Serializable
enum class NegritoTexto(val nome: String) { ESTILO("Do estilo"), SIM("Sim"), NAO("Não") }

@Serializable
enum class FormatoSerie(val nome: String) { ESTILO("Do estilo"), EXTENSO("2 de 4"), CURTO("2/4") }

/** O que vem a seguir. O nome do exercício só entra quando o anterior acabou ([novo]). */
data class ASeguir(
    val novo: Boolean,
    val nome: String,
    /** Negativo = aquecimento. */
    val serie: Int,
    val total: Int,
    /** Já formatada, por exemplo "22" ou "22,5". */
    val carga: String,
    val reps: Int,
    val repsMin: Int,
    val repsMax: Int,
    val emSegundos: Boolean,
)

data class EstadoDescanso(
    /** Já formatado, por exemplo "01:43". */
    val tempo: String,
    /** Quanto do descanso ainda falta, de 0 a 1. */
    val parte: Float,
    val fc: Int?,
    /** Séries já feitas do exercício. */
    val feitas: Int,
    val aSeguir: ASeguir,
    /** Tempo total do treino, por exemplo "42:10". */
    val total: String = "",
    /** Hora do dia, por exemplo "14:35". */
    val hora: String = "",
)

/** Minutos e segundos; com horas quando passa de uma. */
fun duracao(segundos: Long): String =
    if (segundos < 3600) "%d:%02d".format(segundos / 60, segundos % 60)
    else "%d:%02d:%02d".format(segundos / 3600, segundos / 60 % 60, segundos % 60)

enum class Cor { BRANCO, CLARO, CINZA, DESTAQUE, AZUL, TRILHO, BOTAO, CORACAO, APAGADO }

/** Peças do desenho, numa tela redonda de 225 × 225 unidades. */
sealed interface Peca {
    /** Ângulos em graus, no sentido do relógio; 0 aponta para a direita. */
    data class Arco(val raio: Float, val inicio: Float, val volta: Float, val largura: Float, val cor: Cor) : Peca
    data class Circulo(val x: Float, val y: Float, val raio: Float, val cor: Cor) : Peca
    data class Caixa(val x: Float, val y: Float, val largura: Float, val altura: Float, val cor: Cor) : Peca
    data class Traco(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val largura: Float, val cor: Cor) : Peca
    /** [y] é a linha de base. O texto encolhe ou ganha reticências para caber em [larguraMax], nunca quebra. */
    data class Texto(
        val x: Float,
        val y: Float,
        val texto: String,
        val tamanho: Float,
        val cor: Cor,
        val peso: Int,
        val larguraMax: Float,
        val noInicio: Boolean = false,
        val espacado: Boolean = false,
    ) : Peca
    data class Figura(val x: Float, val y: Float, val lado: Float) : Peca
}

enum class AcaoDescanso(val rotulo: String) { MENOS("Tirar 15 segundos"), MAIS("Somar 15 segundos"), PULAR("Pular") }

data class AreaToque(val acao: AcaoDescanso, val x: Float, val y: Float, val largura: Float, val altura: Float)

data class TelaDescanso(val pecas: List<Peca>, val toques: List<AreaToque>)

object PainelDescanso {
    const val LADO = 225f
    private const val C = LADO / 2

    fun montar(estilo: EstiloDescanso, a: Ajustes, e: EstadoDescanso): TelaDescanso = Desenho(estilo, a, e).montar()

    private class Desenho(val estilo: EstiloDescanso, val ajustes: Ajustes, val e: EstadoDescanso) {
        val pecas = mutableListOf<Peca>()
        val toques = mutableListOf<AreaToque>()
        val p = e.aSeguir
        val parte = e.parte.coerceIn(0f, 1f)

        fun serie(curta: Boolean): String {
            if (p.serie < 0) return "Aquecimento"
            val breve = when (ajustes.formatoSerie) {
                FormatoSerie.ESTILO -> curta
                FormatoSerie.EXTENSO -> false
                FormatoSerie.CURTO -> true
            }
            return if (breve) "Série ${p.serie}/${p.total}" else "Série ${p.serie} de ${p.total}"
        }

        // Num exercício novo mostra a faixa de repetições da ficha.
        val faixa = if (p.emSegundos || p.repsMin == p.repsMax) "${p.reps}" else "${p.repsMin}–${p.repsMax}"
        val feito = if (ajustes.mostrarCarga) "${p.carga} kg × ${p.reps}" + (if (p.emSegundos) " s" else "") else ""
        val alvo = if (ajustes.mostrarCarga) "${p.carga} kg × $faixa" + (if (p.emSegundos) " s" else "") else ""

        fun junta(antes: String, sep: String, depois: String) = if (depois.isEmpty()) antes else antes + sep + depois

        fun largura(y: Float): Float {
            val d = y - 4f - C
            return (2 * sqrt((100f * 100f - d * d).coerceAtLeast(1600f)))
        }

        fun texto(x: Float, y: Float, t: String, tam: Float, cor: Cor = Cor.CINZA, peso: Int = 400, max: Float = largura(y), noInicio: Boolean = false, espacado: Boolean = false) {
            if (t.isNotEmpty()) pecas += Peca.Texto(x, y, t, tam, cor, peso, max, noInicio, espacado)
        }

        /** Texto de informação: segue a personalização de tamanho, cor e negrito. */
        fun info(y: Float, t: String, tam: Float, cor: Cor = Cor.CINZA, peso: Int = 400, x: Float = C, noInicio: Boolean = false, rotulo: Boolean = false) {
            val corFinal = if (rotulo) cor else when (ajustes.corTexto) {
                CorTexto.ESTILO -> cor
                CorTexto.BRANCO -> Cor.BRANCO
                CorTexto.CINZA -> Cor.CINZA
                CorTexto.APP -> Cor.DESTAQUE
            }
            val pesoFinal = if (rotulo) peso else when (ajustes.negritoTexto) {
                NegritoTexto.ESTILO -> peso
                NegritoTexto.SIM -> 700
                NegritoTexto.NAO -> 400
            }
            texto(x, y, t, tam * ajustes.tamanhoTexto.fator, corFinal, pesoFinal, if (noInicio) 100f else largura(y), noInicio, rotulo)
        }

        fun proximo(y: Float) = info(y, "PRÓXIMO EXERCÍCIO", 9f, Cor.CINZA, 700, rotulo = true)

        // Batimentos e tempo total do treino, lado a lado.
        fun coracao(y: Float) {
            val dois = e.fc != null && e.total.isNotBlank()
            if (e.total.isNotBlank()) texto(if (dois) C - 22f else C, y, e.total, 11f, Cor.CINZA, max = 42f)
            e.fc?.let { texto(if (dois) C + 22f else C, y, "♥ $it", 11f, Cor.CORACAO, max = 38f) }
        }

        fun tempo(y: Float, tam: Float = 32f) = texto(C, y, e.tempo, tam, Cor.BRANCO, 900, max = 170f)

        fun arco(inicio: Float, volta: Float, raio: Float = 104f, largura: Float = 6f) {
            pecas += Peca.Arco(raio, inicio, volta, largura, Cor.TRILHO)
            pecas += Peca.Arco(raio, inicio, volta * parte, largura, Cor.AZUL)
        }

        fun toque(acao: AcaoDescanso, x: Float, y: Float, w: Float, h: Float) {
            toques += AreaToque(acao, x - w / 2, y - h / 2, w, h)
        }

        fun redondo(acao: AcaoDescanso, x: Float, y: Float, raio: Float = 14f) {
            pecas += Peca.Circulo(x, y, raio, Cor.BOTAO)
            texto(x, y + 6f, if (acao == AcaoDescanso.MENOS) "−" else "+", 18f, Cor.BRANCO, 700, max = 30f)
            toque(acao, x, y, 36f, 36f)
        }

        fun pular(y: Float, w: Float = 64f, h: Float = 27f) {
            pecas += Peca.Caixa(C - w / 2, y, w, h, Cor.BOTAO)
            texto(C, y + h / 2 + 4.5f, "Pular", 13f, Cor.BRANCO, 700, max = w)
            toque(AcaoDescanso.PULAR, C, y + h / 2, w + 10f, h + 6f)
        }

        fun controles(y: Float = 158f) {
            redondo(AcaoDescanso.MENOS, C - 42f, y)
            texto(C, y + 4f, "15s", 11f, Cor.BRANCO, 700, max = 36f)
            redondo(AcaoDescanso.MAIS, C + 42f, y)
            pular(y + 18f)
        }

        fun montar(): TelaDescanso {
            when (estilo) {
                EstiloDescanso.ORIGINAL -> {
                    arco(130f, 280f); coracao(27f); tempo(63f)
                    if (p.novo) {
                        proximo(84f); info(101f, p.nome, 13f, Cor.BRANCO, 900); info(116f, junta(serie(true), ": ", alvo), 10.5f)
                    } else {
                        info(87f, "A seguir: ${serie(false).replaceFirstChar { it.lowercase() }}", 11.5f); info(103f, feito, 11.5f)
                    }
                    controles()
                }
                EstiloDescanso.COMPACTO -> {
                    arco(130f, 280f); coracao(27f); tempo(63f)
                    if (p.novo) {
                        proximo(84f); info(101f, p.nome, 12.5f, Cor.CLARO); info(116f, junta(serie(true), " • ", alvo), 10.5f)
                    } else {
                        info(87f, "A seguir", 11f); info(104f, junta(serie(true), " • ", feito), 11.5f, Cor.CLARO)
                    }
                    controles()
                }
                EstiloDescanso.COLORIDO, EstiloDescanso.BRANCO -> {
                    val cor = if (estilo == EstiloDescanso.COLORIDO) Cor.DESTAQUE else Cor.BRANCO
                    arco(130f, 280f); coracao(27f); tempo(63f)
                    if (p.novo) {
                        proximo(83f); info(101f, p.nome, 14f, cor, 900); info(116f, junta(serie(true), " • ", alvo), 10f)
                    } else {
                        info(82f, "A SEGUIR", 9f, Cor.CINZA, 700, rotulo = true)
                        if (feito.isEmpty()) info(100f, serie(false), 15f, cor, 900)
                        else {
                            info(100f, feito + if (p.emSegundos) "" else " reps", 15f, cor, 900)
                            info(115f, serie(false), 10f)
                        }
                    }
                    controles()
                }
                EstiloDescanso.SO_SERIE -> {
                    arco(130f, 280f); coracao(27f); tempo(63f)
                    if (p.novo) {
                        proximo(84f); info(101f, p.nome, 13f, Cor.BRANCO, 700); info(116f, serie(false), 10.5f)
                    } else {
                        info(87f, "A seguir", 11f); info(106f, serie(false), 15f, Cor.CLARO, 700)
                    }
                    controles()
                }
                EstiloDescanso.ANEL_SERIES -> {
                    // O anel de fora tem um pedaço por série; o azul fino é o tempo.
                    val n = maxOf(p.total, e.feitas, 1)
                    val passo = 360f / n
                    repeat(n) { i ->
                        pecas += Peca.Arco(106f, -90f + i * passo + 5f, passo - 10f, 5f, if (i < e.feitas) Cor.DESTAQUE else Cor.APAGADO)
                    }
                    pecas += Peca.Arco(97f, -90f, 360f * parte, 3f, Cor.AZUL)
                    coracao(34f); tempo(68f)
                    if (p.novo) {
                        proximo(88f); info(104f, p.nome, 12.5f, Cor.BRANCO, 700); info(118f, alvo, 10.5f)
                    } else {
                        info(94f, serie(false), 13f, Cor.CLARO, 700); info(111f, feito, 11f)
                    }
                    controles(148f)
                }
                EstiloDescanso.LATERAIS -> {
                    arco(215f, 110f); coracao(32f); tempo(79f, 40f)
                    if (p.novo) {
                        proximo(100f); info(117f, p.nome, 12.5f, Cor.BRANCO, 700); info(132f, junta(serie(true), " • ", alvo), 10f)
                    } else {
                        info(104f, "A seguir: ${serie(false).replaceFirstChar { it.lowercase() }}", 11f); info(121f, feito, 11f)
                    }
                    redondo(AcaoDescanso.MENOS, 24f, C, 15f)
                    redondo(AcaoDescanso.MAIS, 201f, C, 15f)
                    pular(158f, 88f, 32f)
                }
                EstiloDescanso.LIMPO -> {
                    pecas += Peca.Arco(108f, -90f, 325f * parte, 3f, Cor.AZUL)
                    coracao(33f); tempo(95f, 52f)
                    if (p.novo) {
                        proximo(117f); info(135f, p.nome, 13f, Cor.CLARO)
                    } else {
                        info(122f, serie(false), 13f)
                    }
                    texto(52f, 176f, "−15", 13f, Cor.CLARO, 700, max = 40f)
                    texto(C, 176f, "Pular", 14f, Cor.AZUL, 700, max = 60f)
                    texto(173f, 176f, "+15", 13f, Cor.CLARO, 700, max = 40f)
                    toque(AcaoDescanso.MENOS, 52f, 172f, 42f, 36f)
                    toque(AcaoDescanso.PULAR, C, 172f, 62f, 36f)
                    toque(AcaoDescanso.MAIS, 173f, 172f, 42f, 36f)
                }
                EstiloDescanso.MOSTRADOR -> {
                    repeat(48) { i ->
                        val a = Math.toRadians(-90.0 + i * 7.5)
                        val x = cos(a).toFloat()
                        val y = sin(a).toFloat()
                        pecas += Peca.Traco(C + 99f * x, C + 99f * y, C + 109f * x, C + 109f * y, 3f, if (i < 48 * parte) Cor.AZUL else Cor.APAGADO)
                    }
                    coracao(34f); tempo(70f)
                    if (p.novo) {
                        proximo(90f); info(106f, p.nome, 12.5f, Cor.BRANCO, 700); info(120f, alvo, 10.5f)
                    } else {
                        info(93f, serie(false), 12.5f, Cor.CLARO, 700); info(110f, feito, 11f)
                    }
                    controles(147f)
                }
                EstiloDescanso.FIGURA -> {
                    arco(130f, 280f); tempo(52f, 30f)
                    if (p.novo) {
                        proximo(66f)
                        pecas += Peca.Figura(C - 25f, 69f, 50f)
                        info(132f, p.nome, 12f, Cor.BRANCO, 700)
                    } else {
                        pecas += Peca.Figura(34f, 67f, 54f)
                        info(90f, serie(false), 12f, Cor.CLARO, 700, x = 95f, noInicio = true)
                        info(108f, feito, 11f, x = 95f, noInicio = true)
                    }
                    if (!p.novo) coracao(137f)
                    controles()
                }
                EstiloDescanso.MEIA_LUA -> {
                    arco(180f, 180f, 101f, 9f); tempo(67f, 34f); coracao(85f)
                    if (p.novo) {
                        proximo(108f); info(125f, p.nome, 13f, Cor.BRANCO, 700); info(139f, alvo, 10.5f)
                    } else {
                        info(112f, serie(false), 13f, Cor.CLARO, 700); info(129f, feito, 11f)
                    }
                    controles(160f)
                }
            }
            // A hora fica embaixo, no vão que os anéis deixam livre.
            val fundo = if (estilo == EstiloDescanso.ANEL_SERIES || estilo == EstiloDescanso.MOSTRADOR || estilo == EstiloDescanso.LIMPO) 208f else 217f
            texto(C, fundo, e.hora, 11f, Cor.CINZA, 700, max = 60f)
            return TelaDescanso(pecas, toques)
        }
    }
}
