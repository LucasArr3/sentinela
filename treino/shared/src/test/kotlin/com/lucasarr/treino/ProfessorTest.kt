package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProfessorTest {
    @Test fun todaCombinacaoGeraTreinosValidos() {
        val cuidados = listOf(emptySet(), setOf(Cuidado.JOELHO), Cuidado.entries.toSet())
        for (o in Objetivo.entries) for (x in Experiencia.entries) for (dias in 2..6) for (min in listOf(30, 45, 60, 75)) {
            for (lugar in Lugar.entries) for (c in cuidados) {
                val r = Respostas(o, x, dias, min, lugar, c)
                val p = Professor.montar(r)
                assertEquals(dias, p.size, "$r")
                p.forEach { t ->
                    assertTrue(t.exercicios.size >= 3, "$r ${t.nome}: ${t.exercicios.map { it.id }}")
                    assertEquals(t.exercicios.size, t.exercicios.map { it.id }.toSet().size, "$r ${t.nome}")
                }
            }
        }
    }

    @Test fun cuidadoComJoelhoTiraExtensora() {
        val ids = Professor.montar(Respostas(dias = 4, cuidados = setOf(Cuidado.JOELHO))).flatMap { it.exercicios }.map { it.id }
        assertTrue("extensora" !in ids && "bulgarian-split-squat" !in ids)
    }

    @Test fun vagasUsamExerciciosQueExistem() {
        val ids = Catalogo.todos.map { it.id }.toSet()
        val usados = Lugar.entries.flatMap { l -> (2..6).flatMap { d -> Professor.montar(Respostas(dias = d, lugar = l, minutos = 75)) } }
        usados.flatMap { it.exercicios }.forEach { assertTrue(it.id in ids, it.id) }
    }
}
