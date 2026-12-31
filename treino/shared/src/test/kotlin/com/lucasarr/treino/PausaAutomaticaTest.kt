package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PausaAutomaticaTest {
    // Um grau de latitude tem cerca de 111 km: 0,0001 são 11 m.
    private fun ponto(metros: Double) = Rota.Ponto(metros / 111_000, 0.0)

    @Test fun paraDepoisDoTempoEVoltaAoAndar() {
        val pausa = PausaAutomatica()
        assertFalse(pausa.parada(ponto(0.0), 0))
        assertFalse(pausa.parada(ponto(3.0), 6_000))
        assertTrue(pausa.parada(ponto(4.0), 13_000))
        assertFalse(pausa.parada(ponto(30.0), 15_000))
    }

    @Test fun quemAndaDevagarNaoPara() {
        val pausa = PausaAutomatica()
        // Caminhada lenta: 1 metro por segundo.
        for (s in 0..60) assertFalse(pausa.parada(ponto(s.toDouble()), s * 1000L))
    }
}
