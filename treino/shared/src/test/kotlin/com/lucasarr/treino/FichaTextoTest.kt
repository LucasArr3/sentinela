package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class FichaTextoTest {
    @Test fun idaEVoltaNaoMudaNada() {
        val lidos = FichaTexto.ler(FichaTexto.escrever(Ficha.inicial), Ficha.inicial)
        assertEquals(Ficha.inicial.map { it.letra }, lidos.map { it.letra })
        assertEquals(Ficha.inicial.map { it.exercicios }, lidos.map { it.exercicios })
    }

    @Test fun aceitaRespostaComEnfeites() {
        val texto = """
            Aqui está:
            **TREINO A: Peito forte**
            1. Supino na máquina | 5 x 6-8 | descanso 120s | 52,5 kg
            - Exercício novo | 3 × 15 | descanso 45 s
        """.trimIndent()
        val t = FichaTexto.ler(texto, Ficha.inicial).single()
        assertEquals("Peito forte", t.nome)
        assertEquals(listOf("supino-maquina", "proprio-exercicionovo"), t.exercicios.map { it.id })
        assertEquals(5, t.exercicios[0].series)
        assertEquals(8, t.exercicios[0].repsMax)
        assertEquals(52.5, t.exercicios[0].cargaInicial)
        assertEquals(45, t.exercicios[1].descansoSeg)
    }
}
