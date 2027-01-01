package com.lucasarr.treino

object Grupos {
    fun nome(letra: String) = when (letra) {
        "A" -> "Peito e tríceps"
        "B" -> "Pernas"
        "C" -> "Costas e bíceps"
        "D" -> "Ombros, glúteos e abdômen"
        else -> "Treino $letra"
    }

    /** Duração aproximada em minutos, de 5 em 5. */
    fun minutos(t: Treino): Int = t.exercicios.sumOf { it.series * (it.descansoSeg + 45) } / 300 * 5
}

object Meta {
    /** A semana começa no domingo. O dia 0 (01/01/1970) foi uma quinta-feira. */
    fun semana(dia: Long): Long = Math.floorDiv(dia + 4, 7L)

    fun naSemana(diasTreinados: List<Long>, hoje: Long): Int = diasTreinados.count { semana(it) == semana(hoje) }

    /** Semanas seguidas com a meta cumprida. A semana atual só soma se já cumpriu. */
    fun sequencia(diasTreinados: List<Long>, hoje: Long, meta: Int): Int {
        val porSemana = diasTreinados.groupingBy { semana(it) }.eachCount()
        var s = semana(hoje)
        var total = if ((porSemana[s] ?: 0) >= meta) 1 else 0
        while ((porSemana[--s] ?: 0) >= meta && meta > 0) total++
        return total
    }
}

object Anilhas {
    val disponiveis = listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

    /** Anilhas de cada lado da barra e o quanto ficou faltando no total. */
    fun porLado(total: Double, barra: Double, existentes: List<Double> = disponiveis): Pair<List<Double>, Double> {
        var resto = ((total - barra) / 2).coerceAtLeast(0.0)
        val lista = mutableListOf<Double>()
        for (a in existentes.sortedDescending().filter { it > 0 }) while (resto >= a - 0.001) {
            lista += a
            resto -= a
        }
        return lista to if (total < barra) 0.0 else Math.round(resto * 2 * 100) / 100.0
    }
}
