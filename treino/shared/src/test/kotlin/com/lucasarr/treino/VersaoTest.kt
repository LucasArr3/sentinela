package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals

class VersaoTest {
    @Test fun `só avisa quando a publicada é mais nova`() {
        assertEquals(81, Versao.nova("App de treino 1.0.81", 80))
        assertEquals(null, Versao.nova("App de treino 1.0.80", 80))
        assertEquals(null, Versao.nova("sem número", 1))
    }
}
