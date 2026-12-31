package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InatividadeTest {
    private val min = 60_000L

    @Test fun `avisa depois de dez minutos parado e repete`() {
        val i = Inatividade()
        assertFalse(i.medir(0.0, 1 * min))
        assertFalse(i.medir(500.0, 5 * min))
        assertFalse(i.medir(510.0, 14 * min))
        assertTrue(i.medir(510.0, 15 * min))
        assertEquals(5 * min, i.ultimoAvanco)
        assertFalse(i.medir(510.0, 16 * min))
        assertTrue(i.medir(510.0, 25 * min))
    }

    @Test fun `quem volta a andar não é avisado`() {
        val i = Inatividade()
        i.medir(0.0, 1 * min)
        assertFalse(i.medir(100.0, 12 * min))
        assertFalse(i.medir(100.0, 20 * min))
    }
}
