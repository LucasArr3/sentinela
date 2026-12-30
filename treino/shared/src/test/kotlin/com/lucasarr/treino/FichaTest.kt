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
}
