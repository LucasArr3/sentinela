package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class ProximaTest {
    private val ex = Ficha.inicial[0].exercicios

    @Test fun passaParaOProximoExercicio() {
        val sessao = Sessao("s", "A", 0)
        val feitas = (1..4).map { Serie("s", ex[0].id, it, ex[0].nome, 20.0, 10, it.toLong()) }
        val d = Dados(sessoes = listOf(sessao), series = feitas)
        assertEquals(ex[1] to 1, Regras.proximaSerie(d, sessao, ex[0].id))
        val comExtra = sessao.copy(extras = mapOf(ex[0].id to 1))
        assertEquals(ex[0] to 5, Regras.proximaSerie(d, comExtra, ex[0].id))
    }
}
