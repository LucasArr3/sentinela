package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalculosTest {
    private val ex = Ficha.inicial[1].exercicios[1] // leg press, 4 x 10-12
    private fun serie(s: String, n: Int, kg: Double, reps: Int, em: Long) = Serie(s, ex.id, n, ex.nome, kg, reps, em)

    @Test fun resumoComRecorde() {
        val d = Dados(series = listOf(serie("a", 1, 80.0, 10, 1), serie("b", 1, 90.0, 10, 100), serie("b", 2, 90.0, 8, 101)))
        val r = Calculos.resumo(d, Sessao("b", "B", 50), 61_050)
        assertEquals(1620.0, r.volumeKg)
        assertEquals(2, r.series)
        assertEquals(61, r.segundos)
        assertEquals(listOf("Leg press"), r.recordes)
    }

    @Test fun sobeCargaSoDepoisDe4Semanas() {
        val d = Dados(series = (1..4).map { serie("a", it, 80.0, 12, it.toLong()) })
        assertTrue(Calculos.podeSubirCarga(d, ex, "b", 5))
        assertFalse(Calculos.podeSubirCarga(d, ex, "b", 4))
        assertFalse(Calculos.podeSubirCarga(Dados(series = listOf(serie("a", 1, 80.0, 11, 1))), ex, "b", 5))
    }
}
