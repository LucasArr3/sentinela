package com.lucasarr.treino

import kotlinx.serialization.json.Json

/**
 * Junta os dados de dois aparelhos (ou de um backup). Vale a alteração mais nova de cada item;
 * apagados ficam marcados para não voltarem. Juntar duas vezes dá o mesmo resultado.
 */
object Juncao {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

    fun juntar(a: Dados, b: Dados): Dados = Dados(
        versao = maxOf(a.versao, b.versao),
        treinos = porChave(a.treinos, b.treinos, { it.letra }, { it.atualizadoEm }).sortedBy { it.letra },
        sessoes = porChave(a.sessoes, b.sessoes, { it.id }, { it.atualizadoEm }).sortedBy { it.inicio },
        series = porChave(a.series, b.series, { it.id }, { it.atualizadoEm }).sortedBy { it.feitaEm },
        cardios = porChave(a.cardios, b.cardios, { it.id }, { it.atualizadoEm }).sortedBy { it.data },
        pesos = porChave(a.pesos, b.pesos, { it.id }, { it.atualizadoEm }).sortedBy { it.data },
        registros = porChave(a.registros, b.registros, { it.id }, { it.atualizadoEm }),
        ajustes = if (b.ajustes.atualizadoEm > a.ajustes.atualizadoEm) b.ajustes else a.ajustes,
    )

    private fun <T> porChave(a: List<T>, b: List<T>, chave: (T) -> String, quando: (T) -> Long): List<T> {
        val mapa = LinkedHashMap<String, T>()
        for (item in a + b) {
            val atual = mapa[chave(item)]
            if (atual == null || quando(item) > quando(atual)) mapa[chave(item)] = item
        }
        return mapa.values.toList()
    }
}
