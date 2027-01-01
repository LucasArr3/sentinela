package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PanoramaTest {
    private val dia: (Long) -> Long = { it / 86_400_000L }
    private fun em(d: Long) = d * 86_400_000L + 3_600_000L
    private fun treino(d: Long, id: String = "s$d") = Sessao(id, "A", em(d), em(d) + 3_600_000L)
    private fun dados(vararg dias: Long) = Dados(sessoes = dias.map { treino(it) })

    @Test fun `compara os últimos 7 dias com a média`() {
        // Três por semana nas quatro semanas antes, e nada na última.
        val antes = (0 until 4).flatMap { s -> listOf(100L + 7 * s, 102L + 7 * s, 104L + 7 * s) }.toLongArray()
        val r = Panorama.ultimos(dados(*antes), 134, dia)
        assertEquals(0, r.dias)
        assertEquals(3.0, r.media)
        assertEquals(Panorama.Carga.POUCO, r.carga)
        assertEquals(Panorama.Carga.MUITO, Panorama.ultimos(dados(1, 2, 3, 4, 5, 6), 6, dia).carga)
        assertNull(Panorama.ultimos(dados(10), 10, dia).media)
    }

    @Test fun `avisa aos 4 dias parado e resume no domingo`() {
        // O dia 3 é um domingo.
        assertEquals("Faz 4 dias sem treinar", Panorama.aviso(dados(100), 104, dia)?.first)
        assertNull(Panorama.aviso(dados(100), 102, dia))
        assertEquals("Sua semana", Panorama.aviso(dados(98, 99), 101, dia)?.first)
        assertNull(Panorama.aviso(Dados(), 101, dia))
    }

    @Test fun `recorde só quando supera o que já havia`() {
        fun serie(s: String, kg: Double, d: Long) = Serie(s, "supino-maquina", 1, "Supino na máquina", kg, 10, em(d))
        val d = Dados(sessoes = listOf(treino(80), treino(100)), series = listOf(serie("s80", 40.0, 80), serie("s100", 42.5, 100)))
        assertEquals(1, Panorama.recordes(d, 101, dia).size)
        assertEquals(emptyList(), Panorama.recordes(d.copy(series = listOf(serie("s100", 42.5, 100))), 101, dia))
    }

    @Test fun `sono curto vira dica`() {
        assertEquals("Você dormiu 5h05. Hoje, pegue mais leve.", Panorama.dicaDoSono(305))
        assertNull(Panorama.dicaDoSono(420))
        assertNull(Panorama.dicaDoSono(null))
    }

    @Test fun `o quarto favorito tira o mais antigo`() {
        assertEquals(listOf("b", "c", "d"), Atividades.favoritar(listOf("a", "b", "c"), "d"))
        assertEquals(listOf("a", "c"), Atividades.favoritar(listOf("a", "b", "c"), "b"))
    }

    @Test fun `atividade de fora não repete a que o app já tem`() {
        val d = dados(100)
        val igual = Cardio("saude-1", Atividades.CORRIDA, 30, data = em(100) + 1_800_000L)
        val outra = Cardio("saude-2", Atividades.CORRIDA, 30, data = em(90))
        assertEquals(listOf(outra), Panorama.deFora(d, listOf(igual, outra)))
    }
}
