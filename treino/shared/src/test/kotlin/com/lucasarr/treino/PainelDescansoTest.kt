package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PainelDescansoTest {
    private val base = ASeguir(false, "Supino na máquina", 2, 4, "22", 8, 8, 10, false)

    @Test fun entreSeriesNaoMostraONome() {
        EstiloDescanso.entries.forEach { estilo ->
            val textos = PainelDescanso.linhas(estilo, base).map { it.texto }
            assertTrue(textos.none { base.nome in it }, estilo.name)
            assertTrue(textos.any { "22 kg × 8" in it }, estilo.name)
        }
    }

    @Test fun exercicioNovoMostraONomeEAFaixa() {
        EstiloDescanso.entries.forEach { estilo ->
            val textos = PainelDescanso.linhas(estilo, base.copy(novo = true, serie = 1)).map { it.texto }
            assertTrue(textos.any { base.nome in it }, estilo.name)
            assertTrue(textos.any { "22 kg × 8–10" in it }, estilo.name)
        }
    }

    @Test fun originalEntreSeries() {
        assertEquals(
            listOf("A seguir: série 2 de 4", "22 kg × 8"),
            PainelDescanso.linhas(EstiloDescanso.ORIGINAL, base).map { it.texto },
        )
    }

    @Test fun visualRemovidoVoltaAoPadrao() {
        val texto = """{"ajustes":{"estiloDescanso":"HEVY","nome":"x"}}"""
        val d = Juncao.json.decodeFromString(Dados.serializer(), texto)
        assertEquals(EstiloDescanso.DISCRETO, d.ajustes.estiloDescanso)
        assertEquals("x", d.ajustes.nome)
    }

    @Test fun discretoEntreSeries() {
        assertEquals(
            listOf("A seguir", "Série 2 de 4", "22 kg × 8 reps"),
            PainelDescanso.linhas(EstiloDescanso.DISCRETO, base).map { it.texto },
        )
    }
}
