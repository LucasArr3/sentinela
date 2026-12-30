package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuscaTest {
    @Test fun absAchaOsAbdominais() {
        val r = Catalogo.buscar("ABS")
        assertTrue(r.size > 20 && r.all { it.musculo == "Abdômen" || "abdom" in Catalogo.semAcento(it.nome) })
    }

    @Test fun buscaSemAcentoEPorMusculo() {
        assertTrue(Catalogo.buscar("triceps frances").isNotEmpty())
        assertTrue(Catalogo.buscar("", "Peito").all { it.musculo == "Peito" })
    }

    @Test fun bibliotecaCompletaESemRepetidos() {
        assertTrue(Catalogo.todos.size > 280, "${Catalogo.todos.size}")
        assertEquals(Catalogo.todos.size, Catalogo.todos.map { it.id }.toSet().size)
        assertTrue(Catalogo.todos.all { it.musculo in Catalogo.musculos }, "${Catalogo.todos.filter { it.musculo !in Catalogo.musculos }.map { it.id }}")
    }

    @Test fun instalacaoNovaNaoHerdaAFichaDeOutraPessoa() {
        assertEquals(emptyList(), Dados(treinos = emptyList()).fichas)
    }
}
