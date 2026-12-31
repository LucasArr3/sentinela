package com.lucasarr.treino

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MapaGeoTest {
    @Test fun meioDoMundo() {
        val (x, y) = MapaGeo.projetar(Rota.Ponto(0.0, 0.0), 0)
        assertEquals(128.0, x, 1e-6)
        assertEquals(128.0, y, 1e-6)
    }

    @Test fun caminhoCabeNaAreaLivre() {
        val pontos = listOf(Rota.Ponto(-27.60, -48.55), Rota.Ponto(-27.58, -48.52))
        val q = MapaGeo.enquadrar(pontos, 540, 960, topo = 0.2, base = 0.3, lados = 0.1)
        pontos.forEach {
            val (x, y) = MapaGeo.projetar(it, q.zoom)
            assertTrue(x - q.x0 in 54.0..486.0)
            assertTrue(y - q.y0 in 192.0..672.0)
        }
    }
}
