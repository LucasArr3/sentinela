package com.lucasarr.treino

/** Totais de um período de treinos. */
data class Totais(val treinos: Int, val minutos: Long, val volumeKg: Double, val series: Int)

object Estatisticas {
    private val musculos = mapOf(
        "peito" to "Peito", "peito-abertura" to "Peito",
        "costas-puxar" to "Costas", "costas-remar" to "Costas", "lombar" to "Lombar",
        "ombro-empurrar" to "Ombros", "ombro-lateral" to "Ombros", "ombro-posterior" to "Ombros",
        "biceps" to "Bíceps", "triceps" to "Tríceps", "abdomen" to "Abdômen",
        "agachar" to "Quadríceps", "quadriceps" to "Quadríceps", "posterior" to "Posterior de coxa",
        "gluteo" to "Glúteos", "adutor" to "Adutores", "panturrilha" to "Panturrilha",
    )

    fun musculoDoGrupo(grupo: String): String = musculos[grupo] ?: "Outros"

    fun musculo(exercicioId: String): String = Catalogo.guia(exercicioId)?.musculo ?: "Outros"

    fun concluidas(d: Dados): List<Sessao> = d.sessoes.filter { !it.apagada && it.fim != null }

    /** Séries válidas (sem aquecimento) das sessões informadas. */
    fun series(d: Dados, sessoes: List<Sessao>): List<Serie> {
        val ids = sessoes.map { it.id }.toSet()
        return d.series.filter { !it.apagada && it.numero > 0 && it.sessaoId in ids }
    }

    fun totais(d: Dados, sessoes: List<Sessao>): Totais {
        val s = series(d, sessoes)
        return Totais(
            sessoes.size,
            sessoes.sumOf { ((it.fim ?: it.inicio) - it.inicio) / 60000 },
            s.sumOf { it.cargaKg * it.reps },
            s.size,
        )
    }

    /** Séries por músculo, do mais treinado para o menos. */
    fun porMusculo(series: List<Serie>): List<Pair<String, Int>> =
        series.groupingBy { musculo(it.exercicioId) }.eachCount().toList().sortedByDescending { it.second }
}
