package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class BisetTest {
    private val a = Exercicio("a", "Supino com halteres", 2, 8, 12, 90, conjugado = true)
    private val b = Exercicio("b", "Remada", 2, 10, 10, 60)
    private val c = Exercicio("c", "Prancha", 1, 30, 30, 60, emSegundos = true)
    private val sessao = Sessao("s", "A", 0)

    private fun dados(vararg feitas: String): Dados {
        val series = feitas.mapIndexed { i, id -> Serie("s", id, feitas.take(i + 1).count { it == id }, id, 10.0, 10, i + 1L) }
        return Dados(treinos = listOf(Treino("A", listOf(a, b, c))), sessoes = listOf(sessao), series = series)
    }

    private fun proximo(preferido: String?, vararg feitas: String) =
        Regras.proximaSerie(dados(*feitas), sessao, preferido)?.let { it.first.id to it.second }

    @Test fun alternaEntreOsDois() {
        assertEquals("a" to 1, proximo(null))
        assertEquals("b" to 1, proximo("a", "a"))
        assertEquals("a" to 2, proximo("b", "a", "b"))
        assertEquals("b" to 2, proximo("a", "a", "b", "a"))
        assertEquals("c" to 1, proximo("b", "a", "b", "a", "b"))
    }

    @Test fun quemEscolheOSegundoComecaPorEle() {
        assertEquals("b" to 1, proximo("b"))
        assertEquals("a" to 1, proximo("b", "b"))
    }

    @Test fun descansaSoNoFimDaVolta() {
        assertEquals(0, Regras.descansoDepois(dados("a"), sessao, a))
        assertEquals(60, Regras.descansoDepois(dados("a", "b"), sessao, b))
        // Na última série do treino não há o que esperar.
        assertEquals(0, Regras.descansoDepois(dados("a", "b", "a", "b", "c"), sessao, c))
    }

    @Test fun removerNaoLigaOutro() {
        assertEquals(listOf(false, false), Regras.semExercicio(listOf(a, b, c), "b").map { it.conjugado })
    }

    @Test fun nomeEColunas() {
        assertEquals("Supino (halteres)", a.nomeCurto)
        assertEquals("30 s", c.repsTexto)
        assertEquals("8–12", a.repsTexto)
    }
}
