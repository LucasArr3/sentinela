package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EstatisticasTest {
    @Test fun somaSemAquecimento() {
        val sessao = Sessao("s", "A", 0, fim = 3_000_000)
        val series = listOf(-1, 1, 2).map { Serie("s", "supino-maquina", it, "Supino", 10.0, 10, 1) }
        val d = Dados(sessoes = listOf(sessao), series = series)
        assertEquals(Totais(1, 50, 200.0, 2), Estatisticas.totais(d, Estatisticas.concluidas(d)))
        assertEquals(listOf("Peito" to 2), Estatisticas.porMusculo(Estatisticas.series(d, listOf(sessao))))
    }

    @Test fun todoExercicioDoCatalogoTemMusculo() {
        assertTrue(Catalogo.todos.none { Estatisticas.musculo(it.id) == "Outros" })
    }
}
