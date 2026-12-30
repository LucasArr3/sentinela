package com.lucasarr.treino

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Caminho gravado pelo GPS. Fica compactado em texto para sincronizar leve. */
object Rota {
    data class Ponto(val lat: Double, val lon: Double)

    /** Distância em metros entre dois pontos (fórmula de haversine). */
    fun distancia(a: Ponto, b: Ponto): Double {
        val dLat = Math.toRadians(b.lat - a.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val h = sin(dLat / 2).pow(2) + cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLon / 2).pow(2)
        return 2 * 6_371_000 * asin(sqrt(h))
    }

    /** Formato "polyline": cada ponto é a diferença para o anterior, com 5 casas. */
    fun codificar(pontos: List<Ponto>): String {
        val saida = StringBuilder()
        fun numero(valor: Long) {
            var v = valor shl 1
            if (valor < 0) v = v.inv()
            while (v >= 0x20) {
                saida.append((((0x20L or (v and 0x1f)) + 63).toInt()).toChar())
                v = v shr 5
            }
            saida.append((v + 63).toInt().toChar())
        }
        var lat = 0L
        var lon = 0L
        for (p in pontos) {
            val a = (p.lat * 1e5).roundToLong()
            val o = (p.lon * 1e5).roundToLong()
            numero(a - lat)
            numero(o - lon)
            lat = a
            lon = o
        }
        return saida.toString()
    }

    fun decodificar(texto: String): List<Ponto> {
        var i = 0
        fun numero(): Long? {
            var resultado = 0L
            var casas = 0
            while (i < texto.length) {
                val b = texto[i++].code - 63
                resultado = resultado or ((b and 0x1f).toLong() shl casas)
                casas += 5
                if (b < 0x20) return if (resultado and 1L != 0L) (resultado shr 1).inv() else resultado shr 1
            }
            return null
        }
        val pontos = mutableListOf<Ponto>()
        var lat = 0L
        var lon = 0L
        while (i < texto.length) {
            lat += numero() ?: break
            lon += numero() ?: break
            pontos += Ponto(lat / 1e5, lon / 1e5)
        }
        return pontos
    }

    /** Reduz para no máximo [maximo] pontos, mantendo o começo e o fim. */
    fun simplificar(pontos: List<Ponto>, maximo: Int = 300): List<Ponto> {
        if (pontos.size <= maximo) return pontos
        return List(maximo) { pontos[(it * (pontos.size - 1.0) / (maximo - 1)).roundToInt()] }
    }

    /** Posições para desenhar numa área de [largura] por [altura], sem distorcer o caminho. */
    fun desenhar(pontos: List<Ponto>, largura: Float, altura: Float): List<Pair<Float, Float>> {
        if (pontos.size < 2) return emptyList()
        val aperto = cos(Math.toRadians(pontos[0].lat))
        val xs = pontos.map { it.lon * aperto }
        val ys = pontos.map { -it.lat }
        val minX = xs.min()
        val minY = ys.min()
        val w = xs.max() - minX
        val h = ys.max() - minY
        if (w <= 0 && h <= 0) return emptyList()
        val escala = minOf(if (w > 0) largura / w else Double.MAX_VALUE, if (h > 0) altura / h else Double.MAX_VALUE)
        val sobraX = (largura - w * escala) / 2
        val sobraY = (altura - h * escala) / 2
        return pontos.indices.map { ((xs[it] - minX) * escala + sobraX).toFloat() to ((ys[it] - minY) * escala + sobraY).toFloat() }
    }
}

object Ritmo {
    /** Zona de 1 a 5 pelos batimentos, com máxima aproximada de 190. */
    fun zona(fc: Int): Int = when {
        fc < 114 -> 1
        fc < 133 -> 2
        fc < 152 -> 3
        fc < 171 -> 4
        else -> 5
    }

    fun relogio(segundos: Int): String =
        if (segundos < 3600) "%d:%02d".format(segundos / 60, segundos % 60)
        else "%d:%02d:%02d".format(segundos / 3600, segundos / 60 % 60, segundos % 60)

    /** Minutos por quilômetro; vazio enquanto a distância é pequena demais. */
    fun porKm(segundos: Int, metros: Double?): String? =
        if (metros == null || metros < 100) null else relogio((segundos / (metros / 1000)).roundToInt())
}
