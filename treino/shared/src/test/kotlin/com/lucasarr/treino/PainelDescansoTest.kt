package com.lucasarr.treino

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PainelDescansoTest {
    private val base = ASeguir(false, "Supino na máquina", 2, 4, "10", 8, 8, 10, false)

    private fun tela(estilo: EstiloDescanso, p: ASeguir = base, a: Ajustes = Ajustes()) =
        PainelDescanso.montar(estilo, a, EstadoDescanso("01:43", 0.8f, 72, 1, p))

    private fun textos(t: TelaDescanso) = t.pecas.filterIsInstance<Peca.Texto>().map { it.texto }

    @Test fun todosTemTempoEOsTresBotoesDentroDaTela() {
        EstiloDescanso.entries.forEach { estilo ->
            listOf(base, base.copy(novo = true, serie = 1)).forEach { p ->
                val t = tela(estilo, p)
                assertTrue("01:43" in textos(t), estilo.name)
                assertEquals(AcaoDescanso.entries.toSet(), t.toques.map { it.acao }.toSet(), estilo.name)
                t.toques.forEach {
                    assertTrue(hypot(it.x + it.largura / 2 - 112.5f, it.y + it.altura / 2 - 112.5f) < 100f, estilo.name)
                }
                assertEquals(p.novo, textos(t).any { base.nome in it }, estilo.name)
            }
        }
    }

    @Test fun originalEntreSeries() {
        val t = textos(tela(EstiloDescanso.ORIGINAL))
        assertTrue("A seguir: série 2 de 4" in t)
        assertTrue("10 kg × 8" in t)
    }

    @Test fun personalizacao() {
        val a = Ajustes(formatoSerie = FormatoSerie.CURTO, mostrarCarga = false, corTexto = CorTexto.APP, negritoTexto = NegritoTexto.SIM, tamanhoTexto = TamanhoTexto.GRANDE)
        EstiloDescanso.entries.forEach { estilo ->
            val t = textos(tela(estilo, a = a))
            assertTrue(t.none { "kg" in it }, estilo.name)
            assertTrue(t.any { "2/4" in it }, estilo.name)
        }
        val linha = tela(EstiloDescanso.SO_SERIE, a = a).pecas.filterIsInstance<Peca.Texto>().first { it.texto == "Série 2/4" }
        assertEquals(Cor.DESTAQUE, linha.cor)
        assertEquals(700, linha.peso)
        assertTrue(linha.tamanho > 15f)
    }

    @Test fun visualRemovidoVoltaAoPadrao() {
        val texto = """{"ajustes":{"estiloDescanso":"DISCRETO","nome":"x"}}"""
        val d = Juncao.json.decodeFromString(Dados.serializer(), texto)
        assertEquals(EstiloDescanso.ORIGINAL, d.ajustes.estiloDescanso)
        assertEquals("x", d.ajustes.nome)
    }
}
