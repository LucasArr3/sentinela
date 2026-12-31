package com.lucasarr.treino

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

/**
 * Vídeo vertical curto do percurso: o mapa inclinado, o risco andando pelas ruas e os números
 * subindo. Feito no próprio celular, sem servidor.
 */
object Video {
    private const val LARGURA = 1080
    private const val ALTURA = 1920
    private const val QPS = 30
    private const val TRACO = 6 * QPS
    private const val ABRIR = QPS
    private const val FIM = 2 * QPS

    /** Demora alguns segundos; chamar fora da tela principal. Null se não der (sem internet, por exemplo). */
    fun gerar(context: Context, d: Cartaz, cor: Int, frase: String, progresso: (Float) -> Unit): File? {
        val mapa = Mapa.montar(context, d.rota, LARGURA * 2, ALTURA * 2, 0.24, 0.28) ?: return null
        val arquivo = File(context.cacheDir, "postar").apply { mkdirs() }.let { File(it, "treino.mp4") }
        return runCatching {
            gravar(arquivo, Cena(context, d, mapa, cor, frase), progresso)
            arquivo
        }.getOrNull()
    }

    private class Cena(context: Context, val d: Cartaz, val mapa: MapaPronto, val cor: Int, val frase: String) {
        private val w = LARGURA.toFloat()
        private val h = ALTURA.toFloat()
        private val anton = Typeface.createFromAsset(context.assets, "fontes/Anton.ttf")
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pontos = mapa.pontos(w, h)
        private val andado = pontos.zipWithNext { a, b -> hypot(b.first - a.first, b.second - a.second) }.runningFold(0f, Float::plus)
        private var cx = pontos.first().first
        private var cy = pontos.first().second

        // Deita o mapa: a parte de cima fica mais longe.
        private val inclinar = Matrix().apply {
            setPolyToPoly(
                floatArrayOf(0f, 0f, w, 0f, w, h, 0f, h), 0,
                floatArrayOf(-w * 0.04f, h * 0.08f, w * 1.04f, h * 0.08f, w * 1.45f, h, -w * 0.45f, h), 0, 4,
            )
        }

        fun desenhar(c: Canvas, quadro: Int) {
            val parte = (quadro.toFloat() / TRACO).coerceAtMost(1f)
            val abre = ((quadro - TRACO).toFloat() / ABRIR).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
            val alvo = andado.last() * parte
            val i = andado.indexOfLast { it <= alvo }.coerceIn(0, pontos.size - 2)
            val trecho = andado[i + 1] - andado[i]
            val f = if (trecho > 0) ((alvo - andado[i]) / trecho).coerceIn(0f, 1f) else 0f
            val x = pontos[i].first + (pontos[i + 1].first - pontos[i].first) * f
            val y = pontos[i].second + (pontos[i + 1].second - pontos[i].second) * f
            // A câmera segue a ponta com calma e, no fim, abre para o percurso inteiro.
            cx += (x - cx) * 0.08f
            cy += (y - cy) * 0.08f
            val zoom = 1.8f - 0.8f * abre
            val meioX = cx + (w / 2 - cx) * abre
            val meioY = cy + (h / 2 - cy) * abre

            c.drawColor(0xFF0D0F13.toInt())
            c.save()
            c.concat(inclinar)
            c.translate(w / 2, h * (0.56f - 0.06f * abre))
            c.scale(zoom, zoom)
            c.translate(-meioX, -meioY)
            mapa.ruas(c, w, h, 3)
            val linha = Path()
            linha.moveTo(pontos[0].first, pontos[0].second)
            for (n in 1..i) linha.lineTo(pontos[n].first, pontos[n].second)
            linha.lineTo(x, y)
            p.style = Paint.Style.STROKE
            p.strokeJoin = Paint.Join.ROUND
            p.strokeCap = Paint.Cap.ROUND
            p.shader = null
            p.color = 0xCC000000.toInt()
            p.strokeWidth = 20f / zoom
            c.drawPath(linha, p)
            p.color = cor
            p.strokeWidth = 12f / zoom
            c.drawPath(linha, p)
            p.style = Paint.Style.FILL
            p.color = 0xFF22C55E.toInt()
            c.drawCircle(pontos[0].first, pontos[0].second, 13f / zoom, p)
            p.color = 0xFFFFFFFF.toInt()
            c.drawCircle(x, y, 22f / zoom, p)
            p.color = cor
            c.drawCircle(x, y, 13f / zoom, p)
            c.restore()

            degrade(c, 0f, h * 0.34f, 0xF50D0F13.toInt(), 0x000D0F13)
            degrade(c, h * 0.7f, h, 0x000D0F13, 0xF50D0F13.toInt())
            val data = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(d.data))
            texto(c, "${d.nome.uppercase()} • $data", w / 2, 130f, 40f, 0xFFC3C9D4.toInt())
            val km = (d.metros ?: 0.0) / 1000 * parte
            texto(c, "%.2f".format(Locale.US, km).replace('.', ','), w / 2, 350f, 210f, 0xFFFFFFFF.toInt())
            texto(c, "QUILÔMETROS", w / 2, 410f, 36f, 0xFFC3C9D4.toInt())
            val numeros = listOfNotNull(
                "TEMPO" to Ritmo.relogio((d.segundos * parte).toInt()),
                "RITMO /KM" to d.ritmo,
                d.kcal?.let { "CALORIAS" to "${(it * parte).toInt()}" },
                d.fcMedia?.let { "BPM MÉDIO" to "$it" },
            )
            numeros.forEachIndexed { n, (rotulo, valor) ->
                val nx = w * (n + 0.5f) / numeros.size
                texto(c, rotulo, nx, h - 230, 30f, 0xFFC3C9D4.toInt())
                texto(c, valor, nx, h - 130, 80f, 0xFFFFFFFF.toInt())
            }
            if (abre > 0 && frase.isNotBlank()) texto(c, frase.uppercase(), w / 2, h - 340, 90f, cor, (abre * 255).toInt())
            texto(c, "© OpenStreetMap", w - 140, h - 20, 22f, 0xFF8B93A1.toInt())
        }

        private fun degrade(c: Canvas, de: Float, ate: Float, a: Int, b: Int) {
            p.style = Paint.Style.FILL
            p.shader = LinearGradient(0f, de, 0f, ate, a, b, Shader.TileMode.CLAMP)
            c.drawRect(0f, de, w, ate, p)
            p.shader = null
        }

        private fun texto(c: Canvas, t: String, x: Float, y: Float, tam: Float, corDoTexto: Int, alfa: Int = 255) {
            p.style = Paint.Style.FILL
            p.shader = null
            p.color = corDoTexto
            p.alpha = alfa
            p.typeface = anton
            p.textAlign = Paint.Align.CENTER
            p.textSize = tam
            val medida = p.measureText(t)
            if (medida > w - 80) p.textSize = tam * (w - 80) / medida
            c.drawText(t, x, y, p)
            p.alpha = 255
        }
    }

    private fun gravar(arquivo: File, cena: Cena, progresso: (Float) -> Unit) {
        val formato = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, LARGURA, ALTURA).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 8_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, QPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codificador = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var saida: MediaMuxer? = null
        try {
            codificador.configure(formato, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val superficie = codificador.createInputSurface()
            codificador.start()
            val muxer = MediaMuxer(arquivo.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            saida = muxer
            var trilha = -1
            var gravados = 0
            val info = MediaCodec.BufferInfo()
            fun escoar(ateOFim: Boolean) {
                var tentativas = 0
                while (true) {
                    val n = codificador.dequeueOutputBuffer(info, 10_000)
                    if (n == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!ateOFim || ++tentativas > 500) return
                    } else if (n == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        trilha = muxer.addTrack(codificador.outputFormat)
                        muxer.start()
                    } else if (n >= 0) {
                        val config = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                        if (!config && info.size > 0 && trilha >= 0) {
                            // Os quadros saem em ordem: o tempo de cada um é a posição dele no vídeo.
                            info.presentationTimeUs = gravados++ * 1_000_000L / QPS
                            muxer.writeSampleData(trilha, codificador.getOutputBuffer(n)!!, info)
                        }
                        codificador.releaseOutputBuffer(n, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                    }
                }
            }
            val total = TRACO + ABRIR + FIM
            for (quadro in 0 until total) {
                val tela = superficie.lockHardwareCanvas()
                try {
                    cena.desenhar(tela, quadro)
                } finally {
                    superficie.unlockCanvasAndPost(tela)
                }
                escoar(false)
                if (quadro % 10 == 0) progresso(quadro.toFloat() / total)
            }
            codificador.signalEndOfInputStream()
            escoar(true)
            superficie.release()
            muxer.stop()
        } finally {
            runCatching { codificador.stop() }
            codificador.release()
            runCatching { saida?.release() }
        }
    }

    fun compartilhar(context: Context, arquivo: File) {
        val uri = FileProvider.getUriForFile(context, "com.lucasarr.treino.arquivos", arquivo)
        val envio = Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(envio, "Postar vídeo"))
    }

    /** Só no Android 10 ou mais novo. */
    fun salvarNaGaleria(context: Context, arquivo: File): Boolean = runCatching {
        val dados = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "treino-${agora()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/Treino")
        }
        val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, dados)!!
        context.contentResolver.openOutputStream(uri)!!.use { saida -> arquivo.inputStream().use { it.copyTo(saida) } }
    }.isSuccess
}
