package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CatalogoTest {
    @Test fun todaAFichaTemInstrucoes() {
        Ficha.inicial.flatMap { it.exercicios }.forEach { assertNotNull(Catalogo.guia(it.id), it.id) }
        assertEquals(Catalogo.todos.size, Catalogo.todos.map { it.id }.toSet().size)
    }

    @Test fun equivalentesSaoDoMesmoGrupo() {
        val lista = Catalogo.equivalentes("supino-maquina")
        assertTrue(lista.isNotEmpty() && lista.all { it.grupo == "peito" && it.id != "supino-maquina" })
    }

    @Test fun descansoEmMinutos() {
        assertEquals("1 min 45 s", tempo(105))
        assertEquals("1 min 15 s", tempo(75))
        assertEquals("1 min", tempo(60))
        assertEquals("45 s", tempo(45))
    }
}
