package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MobilidadeTest {
    private fun nomes(vararg musculos: String) = Mobilidade.paraMusculos(musculos.toList()).map { it.nome }

    @Test fun pernaPedeQuadrilETornozelo() {
        val n = nomes("Quadríceps", "Glúteos", "Panturrilha", "Abdômen")
        assertTrue("Ponte de glúteo" in n && "Joelho em direção à parede" in n)
    }

    @Test fun misturaEquilibradaPegaOsDois() {
        val n = nomes("Peito", "Peito", "Costas", "Costas")
        assertTrue("Círculos com os braços" in n && "Gato e vaca" in n)
    }

    @Test fun semGrupoFicaSoOGeral() = assertEquals(1, nomes("Abdômen").size)

    @Test fun fichaDeExemploTemMobilidade() = Ficha.inicial.forEach { assertTrue(Mobilidade.para(it).size > 1, it.letra) }
}
