package com.lucasarr.treino

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.floor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** O fundo de ruas já montado e o caminho na posição dele. */
class MapaPronto(private val ruas: Bitmap, private val caminho: List<Pair<Float, Float>>) {
    /** O caminho em posições de uma imagem do tamanho dado. */
    fun pontos(w: Float, h: Float): List<Pair<Float, Float>> = caminho.map { (x, y) -> x * w / ruas.width to y * h / ruas.height }

    /** [estilo] 1 ruas, 2 claro, 3 escuro (menor que 1 vale como escuro). */
    fun ruas(c: Canvas, w: Float, h: Float, estilo: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val cores = when (estilo) {
            1 -> null
            2 -> ColorMatrix().apply { setSaturation(0.15f) }
            else -> ColorMatrix().apply {
                setSaturation(0f)
                // Inverte e abaixa o brilho: ruas claras sobre fundo escuro.
                postConcat(ColorMatrix(floatArrayOf(-0.75f, 0f, 0f, 0f, 205f, 0f, -0.75f, 0f, 0f, 208f, 0f, 0f, -0.75f, 0f, 216f, 0f, 0f, 0f, 1f, 0f)))
            }
        }
        cores?.let { p.colorFilter = ColorMatrixColorFilter(it) }
        c.drawBitmap(ruas, null, RectF(0f, 0f, w, h), p)
    }

    fun pintar(c: Canvas, w: Float, h: Float, estilo: Int, cor: Int) {
        ruas(c, w, h, estilo)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val sx = w / ruas.width
        val sy = h / ruas.height
        val linha = Path()
        caminho.forEachIndexed { i, (x, y) -> if (i == 0) linha.moveTo(x * sx, y * sy) else linha.lineTo(x * sx, y * sy) }
        p.style = Paint.Style.STROKE
        p.strokeJoin = Paint.Join.ROUND
        p.strokeCap = Paint.Cap.ROUND
        // Contorno escuro para o caminho aparecer em qualquer mapa e com qualquer cor.
        p.strokeWidth = 22f
        p.color = 0xCC000000.toInt()
        c.drawPath(linha, p)
        p.strokeWidth = 13f
        p.color = cor
        c.drawPath(linha, p)
        p.style = Paint.Style.FILL
        listOf(caminho.first() to 0xFF22C55E.toInt(), caminho.last() to 0xFFEF4444.toInt()).forEach { (ponto, c2) ->
            p.color = 0xFFFFFFFF.toInt()
            c.drawCircle(ponto.first * sx, ponto.second * sy, 20f, p)
            p.color = c2
            c.drawCircle(ponto.first * sx, ponto.second * sy, 14f, p)
        }
    }
}

/** Mapa gratuito do OpenStreetMap: baixa só os blocos da área do caminho e guarda no celular. */
object Mapa {
    private const val AGENTE = "TreinoAndroidApp/1.0"
    private val prontos = java.util.concurrent.ConcurrentHashMap<String, MapaPronto>()

    /** Precisa de internet na primeira vez. Null sem caminho ou sem conexão. Não chamar na tela principal. */
    fun montar(context: Context, pontos: List<Rota.Ponto>, largura: Int, altura: Int, topo: Double, base: Double): MapaPronto? {
        if (pontos.size < 2) return null
        val chave = "${pontos.hashCode()}-$largura-$altura-$topo"
        prontos[chave]?.let { return it }
        return runCatching {
            // Metade do tamanho: os nomes das ruas continuam legíveis depois de ampliar.
            val l = largura / 2
            val a = altura / 2
            val q = MapaGeo.enquadrar(pontos, l, a, topo, base, 0.12)
            val imagem = Bitmap.createBitmap(l, a, Bitmap.Config.ARGB_8888)
            val c = Canvas(imagem)
            val total = 1 shl q.zoom
            for (bx in floor(q.x0 / MapaGeo.BLOCO).toInt()..floor((q.x0 + l) / MapaGeo.BLOCO).toInt()) {
                for (by in floor(q.y0 / MapaGeo.BLOCO).toInt()..floor((q.y0 + a) / MapaGeo.BLOCO).toInt()) {
                    if (by < 0 || by >= total) continue
                    val bloco = bloco(context, q.zoom, ((bx % total) + total) % total, by) ?: return null
                    c.drawBitmap(bloco, (bx * MapaGeo.BLOCO - q.x0).toFloat(), (by * MapaGeo.BLOCO - q.y0).toFloat(), null)
                }
            }
            val caminho = pontos.map { MapaGeo.projetar(it, q.zoom).let { (x, y) -> (x - q.x0).toFloat() to (y - q.y0).toFloat() } }
            MapaPronto(imagem, caminho).also {
                if (prontos.size > 12) prontos.clear()
                prontos[chave] = it
            }
        }.getOrNull()
    }

    private fun bloco(context: Context, z: Int, x: Int, y: Int): Bitmap? {
        val arquivo = File(context.cacheDir, "mapa/$z-$x-$y.png")
        if (!arquivo.exists()) {
            arquivo.parentFile!!.mkdirs()
            val conexao = URL("https://tile.openstreetmap.org/$z/$x/$y.png").openConnection() as HttpURLConnection
            conexao.setRequestProperty("User-Agent", AGENTE)
            conexao.connectTimeout = 8000
            conexao.readTimeout = 8000
            if (conexao.responseCode != 200) return null
            val bytes = conexao.inputStream.use { it.readBytes() }
            arquivo.writeBytes(bytes)
        }
        return BitmapFactory.decodeFile(arquivo.path)
    }
}

/** O mapa de uma atividade para uma imagem do tamanho dado; aparece quando terminar de carregar. */
@Composable
fun rememberMapa(rota: List<Rota.Ponto>, largura: Int, altura: Int, topo: Double = 0.26, base: Double = 0.26): MapaPronto? {
    val context = LocalContext.current
    val mapa by produceState<MapaPronto?>(null, rota, largura, altura) {
        value = withContext(Dispatchers.IO) { Mapa.montar(context, rota, largura, altura, topo, base) }
    }
    return mapa
}
