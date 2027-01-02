package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AgendaTest {
    private val letras = listOf("A", "B", "C", "D")
    // O dia 3 (04/01/1970) foi um domingo: começo de semana.
    private val domingo = 3L
    private fun letrasDe(l: List<Agenda.Dia>) = l.joinToString("") { it.letra ?: if (it.plantao) "P" else "-" }

    @Test fun descansaEntreOsTreinos() =
        assertEquals("A-B-C--", letrasDe(Agenda.proximos(domingo, letras, "A", emptyMap(), 3, null)))

    @Test fun plantaoPulaEAFilaContinua() {
        val dias = Agenda.proximos(domingo, letras, "C", emptyMap(), 3, domingo)
        assertEquals("P", letrasDe(dias).take(1))
        assertTrue(dias.filter { it.plantao }.all { it.letra == null })
        assertEquals("CDA", dias.mapNotNull { it.letra }.joinToString(""))
    }

    @Test fun quemFaltouNaoPerdeOTreino() {
        // Nada feito no domingo: na segunda o A continua sendo o próximo.
        assertEquals("A", Agenda.proximos(domingo + 1, letras, "A", emptyMap(), 3, null).first().letra)
    }

    @Test fun metaCumpridaDescansaAteASemanaVirar() {
        val feitos = mapOf(domingo to "A", domingo + 2 to "B", domingo + 4 to "C")
        val dias = Agenda.proximos(domingo + 4, letras, "D", feitos, 3, null)
        assertTrue(dias[0].feito)
        assertEquals("--", letrasDe(dias.subList(1, 3)))
        assertEquals("D", dias[3].letra)
    }
}
