package com.lucasarr.treino

import kotlinx.serialization.Serializable

/** Treino em séries no aparelho de cardio (remo): cada uma por tempo ou por distância, com descanso. */
@Serializable
data class Intervalo(
    val porDistancia: Boolean = false,
    val segundos: Int = 120,
    val metros: Int = 500,
    val descanso: Int = 60,
    val series: Int = 4,
)

object Intervalos {
    /** [resta]: o que falta da fase; numa série por distância, quanto tempo ela já dura. */
    data class Momento(val serie: Int, val descansando: Boolean, val resta: Int, val fim: Boolean = false)

    /** [segundos] de treino (sem as pausas); [marcas] = quando cada série por distância terminou. */
    fun momento(i: Intervalo, segundos: Int, marcas: List<Int> = emptyList()): Momento {
        if (i.porDistancia) {
            if (marcas.size >= i.series) return Momento(i.series, false, 0, fim = true)
            val volta = marcas.lastOrNull()?.let { it + i.descanso } ?: 0
            return if (segundos < volta) Momento(marcas.size, true, volta - segundos)
            else Momento(marcas.size + 1, false, segundos - volta)
        }
        if (segundos >= i.series * i.segundos + (i.series - 1) * i.descanso) return Momento(i.series, false, 0, fim = true)
        val ciclo = i.segundos + i.descanso
        val serie = segundos / ciclo + 1
        val dentro = segundos % ciclo
        return if (dentro < i.segundos) Momento(serie, false, i.segundos - dentro) else Momento(serie, true, ciclo - dentro)
    }
}
