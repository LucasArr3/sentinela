package com.lucasarr.treino

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build

/** Pinta as peças do descanso. Usado pelo relógio e pela prévia no celular, para saírem iguais. */
object DesenhoDescanso {
    fun figura(context: Context, exercicioId: String): Bitmap? = Catalogo.guia(exercicioId)?.let { g ->
        context.assets.open("desenhos/${g.desenho}/1.png").use { BitmapFactory.decodeStream(it) }
    }

    fun pintar(canvas: Canvas, lado: Float, tela: TelaDescanso, ajustes: Ajustes, figura: Bitmap?) {
        val tinta = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        fun cor(c: Cor): Int = when (c) {
            Cor.BRANCO -> 0xFFFFFFFF.toInt()
            Cor.CLARO -> 0xFFD5DAE3.toInt()
            Cor.CINZA -> 0xFF8B93A1.toInt()
            Cor.DESTAQUE -> ajustes.corPrincipal.toInt()
            Cor.AZUL -> ajustes.corDoDescanso.toInt()
            Cor.TRILHO -> (ajustes.corDoDescanso.toInt() and 0x00FFFFFF) or 0x40000000
            Cor.BOTAO -> 0xFF20242D.toInt()
            Cor.CORACAO -> 0xFFFF5A5F.toInt()
            Cor.APAGADO -> 0xFF2A303B.toInt()
        }
        fun risco(c: Cor, largura: Float) {
            tinta.color = cor(c)
            tinta.style = Paint.Style.STROKE
            tinta.strokeWidth = largura
            tinta.strokeCap = Paint.Cap.ROUND
        }
        fun cheio(c: Cor) {
            tinta.color = cor(c)
            tinta.style = Paint.Style.FILL
        }
        val meio = PainelDescanso.LADO / 2
        canvas.save()
        canvas.scale(lado / PainelDescanso.LADO, lado / PainelDescanso.LADO)
        tela.pecas.forEach { p ->
            when (p) {
                is Peca.Arco -> if (p.volta > 0.5f) {
                    risco(p.cor, p.largura)
                    canvas.drawArc(RectF(meio - p.raio, meio - p.raio, meio + p.raio, meio + p.raio), p.inicio, p.volta, false, tinta)
                }
                is Peca.Circulo -> {
                    cheio(p.cor)
                    canvas.drawCircle(p.x, p.y, p.raio, tinta)
                }
                is Peca.Caixa -> {
                    cheio(p.cor)
                    canvas.drawRoundRect(RectF(p.x, p.y, p.x + p.largura, p.y + p.altura), p.altura / 2, p.altura / 2, tinta)
                }
                is Peca.Traco -> {
                    risco(p.cor, p.largura)
                    canvas.drawLine(p.x0, p.y0, p.x1, p.y1, tinta)
                }
                is Peca.Texto -> {
                    cheio(p.cor)
                    tinta.typeface = if (Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.SANS_SERIF, p.peso, false)
                    else Typeface.create(Typeface.SANS_SERIF, if (p.peso >= 700) Typeface.BOLD else Typeface.NORMAL)
                    tinta.textSize = p.tamanho
                    tinta.letterSpacing = if (p.espacado) 0.04f else 0f
                    tinta.textAlign = if (p.noInicio) Paint.Align.LEFT else Paint.Align.CENTER
                    val medida = tinta.measureText(p.texto)
                    if (medida > p.larguraMax) tinta.textSize = p.tamanho * maxOf(p.larguraMax / medida, 0.8f)
                    var texto = p.texto
                    while (tinta.measureText(texto) > p.larguraMax && texto.length > 4) texto = texto.dropLast(2).trimEnd() + "…"
                    canvas.drawText(texto, p.x, p.y, tinta)
                }
                is Peca.Figura -> if (figura != null) {
                    tinta.color = 0xFFFFFFFF.toInt()
                    tinta.style = Paint.Style.FILL
                    canvas.drawBitmap(figura, null, RectF(p.x, p.y, p.x + p.lado, p.y + p.lado), tinta)
                }
            }
        }
        canvas.restore()
    }
}
