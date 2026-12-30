package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class RegistroTest {
    @Test fun valeAAnotacaoMaisNova() {
        val a = Dados(registros = listOf(Registro("s", "antiga", "Academia", 1)))
        val b = Dados(registros = listOf(Registro("s", "nova", "Praça", 2)))
        assertEquals(listOf("nova"), Juncao.juntar(a, b).registros.map { it.texto })
        assertEquals(listOf("nova"), Juncao.juntar(b, a).registros.map { it.texto })
    }

    @Test fun dadosAntigosSemAnotacaoContinuamValendo() {
        assertEquals(emptyList(), Juncao.json.decodeFromString<Dados>("{}").registros)
    }
}
