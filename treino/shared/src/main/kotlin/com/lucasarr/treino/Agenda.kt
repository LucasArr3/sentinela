package com.lucasarr.treino

/**
 * Os próximos dias: em qual cai cada treino.
 * A fila manda: quem faltou não perde o treino, ele passa para o próximo dia livre.
 */
object Agenda {
    data class Dia(val dia: Long, val letra: String? = null, val plantao: Boolean = false, val feito: Boolean = false)

    fun proximos(
        hoje: Long,
        letras: List<String>,
        proxima: String,
        feitos: Map<Long, String>,
        meta: Int,
        plantao: Long?,
        quantos: Int = 7,
    ): List<Dia> {
        var vez = letras.indexOf(proxima).coerceAtLeast(0)
        val marcados = mutableMapOf<Long, Int>()
        var treinouOntem = (hoje - 1) in feitos
        fun ocupado(dia: Long) = plantao != null && Escala.ehPlantao(dia, plantao)
        return (hoje until hoje + quantos).map { dia ->
            val feito = feitos[dia]
            when {
                feito != null -> Dia(dia, feito, feito = true).also { treinouOntem = true }
                ocupado(dia) -> Dia(dia, plantao = true).also { treinouOntem = false }
                else -> {
                    val semana = Meta.semana(dia)
                    val faltam = meta - feitos.keys.count { Meta.semana(it) == semana } - (marcados[semana] ?: 0)
                    var livres = 0
                    var x = dia
                    while (Meta.semana(x) == semana) {
                        if (!ocupado(x) && x !in feitos) livres++
                        x++
                    }
                    // Descansa um dia entre dois treinos, a não ser que a meta da semana aperte.
                    val treina = letras.isNotEmpty() && faltam > 0 && (!treinouOntem || livres <= faltam)
                    treinouOntem = treina
                    if (!treina) Dia(dia)
                    else {
                        marcados[semana] = (marcados[semana] ?: 0) + 1
                        Dia(dia, letras[vez++ % letras.size])
                    }
                }
            }
        }
    }
}
