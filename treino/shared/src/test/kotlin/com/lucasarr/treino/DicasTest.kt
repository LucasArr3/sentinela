package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class DicasTest {
    @Test fun todoExercicioDoCatalogoProprioTemDica() {
        val sem = Catalogo.todos.filter { !it.grupo.startsWith("lib:") && Dicas.de(it.id) == null }
        assertEquals(emptyList(), sem.map { it.id })
    }
}
