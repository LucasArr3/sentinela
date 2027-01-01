package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class IntervalosTest {
    @Test fun `por tempo alterna série e descanso`() {
        val i = Intervalo(segundos = 120, descanso = 60, series = 2)
        assertEquals(Intervalos.Momento(1, false, 120), Intervalos.momento(i, 0))
        assertEquals(Intervalos.Momento(1, true, 30), Intervalos.momento(i, 150))
        assertEquals(Intervalos.Momento(2, false, 119), Intervalos.momento(i, 181))
        assertEquals(true, Intervalos.momento(i, 300).fim)
    }

    @Test fun `por distância espera o toque em feito`() {
        val i = Intervalo(porDistancia = true, descanso = 60, series = 2)
        assertEquals(Intervalos.Momento(1, false, 200), Intervalos.momento(i, 200))
        assertEquals(Intervalos.Momento(1, true, 40), Intervalos.momento(i, 220, listOf(200)))
        assertEquals(Intervalos.Momento(2, false, 5), Intervalos.momento(i, 265, listOf(200)))
        assertEquals(true, Intervalos.momento(i, 500, listOf(200, 400)).fim)
    }
}
