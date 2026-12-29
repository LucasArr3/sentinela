package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class ExtrasTest {
    @Test fun anilhas() {
        assertEquals(listOf(25.0, 5.0) to 0.0, Anilhas.porLado(80.0, 20.0))
        assertEquals(listOf(1.25) to 1.0, Anilhas.porLado(23.5, 20.0))
        assertEquals(emptyList<Double>() to 0.0, Anilhas.porLado(10.0, 20.0))
    }

    @Test fun semanaComecaNoDomingo() {
        // 3 = domingo, 04/01/1970
        assertEquals(1, Meta.naSemana(listOf(2L, 3L), 9))
        assertEquals(2, Meta.sequencia(listOf(3L, 4L, 10L, 11L), 18, 2))
        assertEquals(0, Meta.sequencia(listOf(3L), 18, 2))
    }

    @Test fun aquecimentoNaoConta() {
        val series = listOf(Serie("s", "x", -1, "X", 20.0, 10, 1), Serie("s", "x", 1, "X", 40.0, 10, 2))
        val d = Dados(series = series)
        assertEquals(400.0, Calculos.resumo(d, Sessao("s", "A", 0), 1000).volumeKg)
        assertEquals(1, Regras.aquecimentos(d, "s", "x").size)
    }
}
