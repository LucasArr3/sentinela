package com.lucasarr.treino

import kotlinx.serialization.Serializable

/** Como aparecem as informações no meio da tela de descanso do relógio. */
@Serializable
enum class EstiloDescanso(val nome: String) {
    DISCRETO("Discreto"),
    ORIGINAL("Original"),
    SUAVE("Suave"),
    TOQUE("Toque de cor"),
    COMPACTO("Compacto"),
    COLORIDO("Colorido"),
    BRANCO("Destaque branco"),
}

/** CLARO é um branco apagado, para destacar pouco. */
enum class CorLinha { CINZA, CLARO, BRANCO, DESTAQUE }

/** Uma linha de texto da tela de descanso: tamanho em sp. */
data class LinhaDescanso(val texto: String, val tamanho: Int, val cor: CorLinha, val negrito: Boolean = false, val linhas: Int = 1)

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

object PainelDescanso {
    fun linhas(estilo: EstiloDescanso, p: ASeguir): List<LinhaDescanso> {
        val serie = if (p.serie < 0) "Aquecimento" else "Série ${p.serie} de ${p.total}"
        val curta = if (p.serie < 0) "Aquecimento" else "Série ${p.serie}/${p.total}"
        val unidade = if (p.emSegundos) "s" else "reps"
        val feito = "${p.carga} kg × ${p.reps}"
        // Num exercício novo mostra a faixa de repetições da ficha.
        val faixa = if (p.emSegundos || p.repsMin == p.repsMax) "${p.reps}" else "${p.repsMin}–${p.repsMax}"
        val alvo = "${p.carga} kg × $faixa" + if (p.emSegundos) " s" else ""

        fun rotulo(t: String) = LinhaDescanso(t, 9, CorLinha.CINZA, negrito = true)
        fun apoio(t: String, tamanho: Int = 11) = LinhaDescanso(t, tamanho, CorLinha.CINZA)
        fun forte(t: String, tamanho: Int, cor: CorLinha = CorLinha.BRANCO, linhas: Int = 1) =
            LinhaDescanso(t, tamanho, cor, negrito = true, linhas = linhas)

        fun claro(t: String, tamanho: Int, linhas: Int = 1) = LinhaDescanso(t, tamanho, CorLinha.CLARO, linhas = linhas)
        val colorido = LinhaDescanso(if (p.novo) "PRÓXIMO EXERCÍCIO" else "A SEGUIR", 9, CorLinha.DESTAQUE, negrito = true)

        return when (estilo) {
            EstiloDescanso.DISCRETO ->
                if (p.novo) listOf(apoio("Próximo exercício"), claro(p.nome, 12, 2), apoio("$curta: $alvo", 10))
                else listOf(apoio("A seguir"), apoio(serie), apoio("$feito $unidade"))

            EstiloDescanso.ORIGINAL ->
                if (p.novo) listOf(rotulo("PRÓXIMO EXERCÍCIO"), forte(p.nome, 13, linhas = 2), apoio("$curta: $alvo", 10))
                else listOf(apoio("A seguir: ${serie.replaceFirstChar { it.lowercase() }}"), forte(feito, 15))

            EstiloDescanso.SUAVE ->
                if (p.novo) listOf(rotulo("PRÓXIMO EXERCÍCIO"), claro(p.nome, 13, 2), apoio("$curta • $alvo", 10))
                else listOf(rotulo("A SEGUIR"), apoio(serie), claro("$feito $unidade", 13))

            EstiloDescanso.TOQUE ->
                if (p.novo) listOf(colorido, claro(p.nome, 12, 2), apoio("$curta • $alvo", 10))
                else listOf(colorido, apoio(serie), apoio("$feito $unidade"))

            EstiloDescanso.COMPACTO ->
                if (p.novo) listOf(claro(p.nome, 12, 2), apoio("$curta • $alvo", 10))
                else listOf(apoio("A seguir"), claro("$curta • $feito", 11))

            EstiloDescanso.COLORIDO ->
                if (p.novo) listOf(rotulo("PRÓXIMO EXERCÍCIO"), forte(p.nome, 14, CorLinha.DESTAQUE, 2), apoio("$curta • $alvo", 10))
                else listOf(rotulo("A SEGUIR"), forte("$feito $unidade", 15, CorLinha.DESTAQUE), apoio(serie, 10))

            EstiloDescanso.BRANCO ->
                if (p.novo) listOf(rotulo("PRÓXIMO EXERCÍCIO"), forte(p.nome, 14, linhas = 2), apoio("$curta • $alvo", 10))
                else listOf(rotulo("A SEGUIR"), forte("$feito $unidade", 15), apoio(serie, 10))
        }
    }
}
