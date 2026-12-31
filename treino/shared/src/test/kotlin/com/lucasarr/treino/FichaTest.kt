package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class FichaTest {
    @Test fun trocaAFichaAntigaEMantemAEditada() {
        val antiga = Treino("A", emptyList(), 0)
        val editada = Treino("B", emptyList(), Ficha.VERSAO + 1)
        val d = Ficha.atualizar(Dados(treinos = listOf(antiga, editada)))
        assertEquals(listOf(Ficha.inicial[0], editada), d.treinos)
    }

    @Test fun cargaInicialAparecePreenchida() {
        val desenvolvimento = Ficha.inicial[3].exercicios[0]
        assertEquals(20.0 to 8, Regras.sugestao(Dados(), "s", desenvolvimento, 1))
    }

    @Test fun `pernas agrupam os músculos sem perder o que a pessoa mudou`() {
        val b = Treino("B", listOf(
            Exercicio("sentar-levantar-halter", "Sentar e levantar com halter", 5, 8, 8, 90),
            Exercicio("stiff", "Stiff leve", 3, 10, 10, 90),
            Exercicio("extensora", "Extensora leve", 4, 12, 15, 75),
        ), atualizadoEm = Ficha.VERSAO + 1)
        val novo = Ficha.atualizar(Dados(treinos = listOf(b))).treinos.single()
        assertEquals(listOf("sentar-levantar-halter", "extensora", "stiff"), novo.exercicios.map { it.id })
        assertEquals(5, novo.exercicios.first().series)
        assertEquals(novo, Ficha.atualizar(Dados(treinos = listOf(novo))).treinos.single())
    }

    @Test fun `quem recebeu o hack volta para o sentar e levantar`() {
        val b = Treino("B", listOf(Exercicio("hack-squat", "Agachamento hack", 3, 10, 10, 90)), atualizadoEm = 1798720261118L)
        val novo = Ficha.atualizar(Dados(treinos = listOf(b))).treinos.single()
        assertEquals("sentar-levantar-halter", novo.exercicios.single().id)
    }

    @Test fun `concluídos valem só para a semana atual`() {
        val dia = 86_400_000L
        val hoje = 20_000L
        val sessoes = listOf(
            Sessao("1", "A", hoje * dia, fim = hoje * dia + 1),
            Sessao("2", "B", (hoje - 7) * dia, fim = (hoje - 7) * dia + 1),
            Sessao("3", "C", hoje * dia),
        )
        assertEquals(setOf("A"), Regras.feitosNaSemana(sessoes, hoje) { it / dia }.keys)
    }
}
