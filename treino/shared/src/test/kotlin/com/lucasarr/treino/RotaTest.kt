package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RotaTest {
    private val caminho = listOf(Rota.Ponto(38.5, -120.2), Rota.Ponto(40.7, -120.95), Rota.Ponto(43.252, -126.453))

    @Test fun codificaNoFormatoConhecido() {
        assertEquals("_p~iF~ps|U_ulLnnqC_mqNvxq`@", Rota.codificar(caminho))
        assertEquals(caminho, Rota.decodificar(Rota.codificar(caminho)))
        assertEquals(emptyList(), Rota.decodificar(""))
    }

    @Test fun simplificaMantendoAsPontas() {
        val longo = List(1000) { Rota.Ponto(-27.0 - it * 0.0001, -48.0) }
        val curto = Rota.simplificar(longo, 300)
        assertEquals(300, curto.size)
        assertEquals(longo.first(), curto.first())
        assertEquals(longo.last(), curto.last())
    }

    @Test fun desenhaDentroDaArea() {
        val pontos = Rota.desenhar(caminho, 100f, 50f)
        assertTrue(pontos.all { it.first in -0.01f..100.01f && it.second in -0.01f..50.01f })
        assertEquals(emptyList(), Rota.desenhar(caminho.take(1), 10f, 10f))
    }

    @Test fun medeADistancia() {
        val metros = Rota.distancia(Rota.Ponto(-27.0, -48.0), Rota.Ponto(-27.001, -48.0))
        assertTrue(metros in 110.0..112.0, "$metros")
    }

    @Test fun textoConformeOBrilho() {
        assertTrue(Tons.textoBranco(0xFF0A5CFF))
        assertTrue(!Tons.textoBranco(0xFFB6F23C))
        assertEquals(0xFF0A5CFF, Ajustes(cor = CorTema.VERDE, corLivre = 0xFF0A5CFF).corPrincipal)
    }

    @Test fun ritmoEZona() {
        assertEquals("6:00", Ritmo.porKm(1800, 5000.0))
        assertEquals(null, Ritmo.porKm(10, 20.0))
        assertEquals("1:01:05", Ritmo.relogio(3665))
        assertEquals(1, Ritmo.zona(90))
        assertEquals(5, Ritmo.zona(180))
    }
}
