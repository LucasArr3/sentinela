package com.lucasarr.treino

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/** Contas do mapa em blocos (projeção de Mercator, blocos de 256 pontos). */
object MapaGeo {
    const val BLOCO = 256

    /** Posição de um ponto no mapa do mundo inteiro, no zoom dado. */
    fun projetar(p: Rota.Ponto, zoom: Int): Pair<Double, Double> {
        val lado = BLOCO * 2.0.pow(zoom)
        val lat = Math.toRadians(p.lat.coerceIn(-85.0, 85.0))
        return (p.lon + 180) / 360 * lado to (1 - ln(tan(lat) + 1 / cos(lat)) / PI) / 2 * lado
    }

    /** [x0] e [y0] são o canto da imagem no mapa do mundo. */
    data class Quadro(val zoom: Int, val x0: Double, val y0: Double)

    /** O maior zoom em que o caminho cabe na área livre; o caminho fica no centro dela. */
    fun enquadrar(
        pontos: List<Rota.Ponto>, largura: Int, altura: Int,
        topo: Double = 0.1, base: Double = 0.1, lados: Double = 0.1,
    ): Quadro {
        val livreL = largura * (1 - 2 * lados)
        val livreA = altura * (1 - topo - base)
        var zoom = 17
        while (true) {
            val proj = pontos.map { projetar(it, zoom) }
            val minX = proj.minOf { it.first }
            val maxX = proj.maxOf { it.first }
            val minY = proj.minOf { it.second }
            val maxY = proj.maxOf { it.second }
            if (zoom <= 2 || (maxX - minX <= livreL && maxY - minY <= livreA)) {
                return Quadro(zoom, (minX + maxX) / 2 - largura / 2.0, (minY + maxY) / 2 - (altura * topo + livreA / 2))
            }
            zoom--
        }
    }
}
