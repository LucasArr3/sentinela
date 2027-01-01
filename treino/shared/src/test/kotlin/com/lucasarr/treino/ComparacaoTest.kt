package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ComparacaoTest {
    private fun sessao(id: String, inicio: Long, fim: Long?) = Sessao(id = id, letra = "A", inicio = inicio, fim = fim)
    private fun serie(s: String, kg: Double) = Serie(sessaoId = s, exercicioId = "supino", nomeExercicio = "Supino", numero = 1, cargaKg = kg, reps = 10, feitaEm = 1)

    @Test fun `compara com o treino anterior da mesma letra`() {
        val d = Dados(sessoes = listOf(sessao("1", 100, 200), sessao("2", 300, null)), series = listOf(serie("1", 20.0), serie("2", 22.0)))
        val c = Calculos.comparar(d, d.sessoes[1])!!
        assertEquals(200.0, c.volumeAntes)
        assertEquals(listOf("Supino" to 2.0), c.subiram)
        assertNull(Calculos.comparar(d, d.sessoes[0]))
    }

    @Test fun `a barra vem do nome do exercício`() {
        assertEquals(TiposDeBarra.W, TiposDeBarra.doExercicio("Rosca com barra W"))
        assertEquals(TiposDeBarra.SMITH, TiposDeBarra.doExercicio("Agachamento no Smith"))
        assertEquals(TiposDeBarra.RETA, TiposDeBarra.doExercicio("Supino reto"))
    }
}
