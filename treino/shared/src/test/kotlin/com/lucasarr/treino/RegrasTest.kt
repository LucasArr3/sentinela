package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RegrasTest {
    private fun sessao(id: String, letra: String, inicio: Long, fim: Long? = inicio + 1) = Sessao(id, letra, inicio, fim)
    private fun serie(s: String, n: Int, kg: Double, reps: Int, em: Long) = Serie(s, "leg-press", n, "Leg press", kg, reps, em)

    @Test fun escalaDeQuatroDias() {
        assertTrue(Escala.ehPlantao(100, 100))
        assertTrue(Escala.ehPlantao(104, 100))
        assertTrue(Escala.ehPlantao(96, 100))
        assertFalse(Escala.ehPlantao(101, 100))
        assertEquals(104, Escala.proximoPlantao(101, 100))
        assertEquals(100, Escala.proximoPlantao(100, 100))
    }

    @Test fun faltarNaoPulaTreino() {
        assertEquals("A", Regras.proximaLetra(emptyList()))
        assertEquals("B", Regras.proximaLetra(listOf(sessao("1", "A", 10))))
        assertEquals("B", Regras.proximaLetra(listOf(sessao("1", "A", 10), sessao("2", "B", 20, fim = null))))
        assertEquals("A", Regras.proximaLetra(listOf(sessao("1", "D", 10))))
    }

    @Test fun semanas() {
        assertEquals(1, Regras.semana(106, 100))
        assertEquals(5, Regras.semana(128, 100))
    }

    @Test fun preencheComUltimaVez() {
        val d = Dados(series = listOf(serie("velha", 1, 80.0, 12, 1), serie("velha", 2, 90.0, 10, 2)))
        val ex = Ficha.inicial[1].exercicios[1]
        assertEquals(80.0 to 12, Regras.sugestao(d, "nova", ex, 1))
        assertEquals(90.0 to 10, Regras.sugestao(d, "nova", ex, 2))
        val comHoje = d.copy(series = d.series + serie("nova", 1, 100.0, 8, 3))
        assertEquals(100.0 to 8, Regras.sugestao(comHoje, "nova", ex, 2))
    }

    @Test fun juncaoNaoDuplicaNemPerde() {
        val celular = Dados(series = listOf(serie("s", 1, 80.0, 10, 1), serie("s", 2, 80.0, 9, 2)))
        val relogio = Dados(series = listOf(serie("s", 1, 82.0, 10, 5), serie("s", 3, 80.0, 8, 6)))
        val junto = Juncao.juntar(celular, relogio)
        assertEquals(listOf(1, 2, 3), junto.series.map { it.numero }.sorted())
        assertEquals(82.0, junto.series.first { it.numero == 1 }.cargaKg)
        assertEquals(junto, Juncao.juntar(junto, relogio))
        assertEquals(junto, Juncao.juntar(relogio, celular))
    }

    @Test fun apagadoNaoVolta() {
        val velha = serie("s", 1, 80.0, 10, 1)
        val junto = Juncao.juntar(Dados(series = listOf(velha.copy(apagada = true, atualizadoEm = 9))), Dados(series = listOf(velha)))
        assertTrue(junto.series.single().apagada)
    }

    @Test fun backupVaiEVolta() {
        val d = Dados(sessoes = listOf(sessao("1", "A", 10)))
        assertEquals(d, Juncao.json.decodeFromString(Dados.serializer(), Juncao.json.encodeToString(Dados.serializer(), d)))
    }

    @Test fun fichaCompleta() {
        assertEquals(listOf(8, 7, 6, 9), Ficha.inicial.map { it.exercicios.size })
        val ids = Ficha.inicial.flatMap { t -> t.exercicios.map { it.id } }
        assertEquals(ids.size, ids.toSet().size)
    }
}
