package com.lucasarr.treino

/** Escala 24x72: um plantão a cada 4 dias. Os dias são contados desde 1970. */
object Escala {
    fun ehPlantao(dia: Long, plantao: Long): Boolean = Math.floorMod(dia - plantao, 4L) == 0L

    fun proximoPlantao(dia: Long, plantao: Long): Long = dia + Math.floorMod(plantao - dia, 4L)
}

object Regras {
    /** Quem faltou continua no mesmo treino: só um treino concluído faz a fila andar. */
    fun proximaLetra(sessoes: List<Sessao>): String {
        val ultima = sessoes.filter { !it.apagada && it.fim != null }.maxByOrNull { it.inicio }
            ?: return LETRAS.first()
        return LETRAS[(LETRAS.indexOf(ultima.letra) + 1) % LETRAS.size]
    }

    /** Semana do programa (1, 2, 3...). */
    fun semana(diaHoje: Long, diaInicio: Long?): Int =
        if (diaInicio == null) 1 else (Math.floorDiv(diaHoje - diaInicio, 7L) + 1).toInt().coerceAtLeast(1)

    fun sessaoAberta(d: Dados): Sessao? =
        d.sessoes.filter { !it.apagada && it.fim == null }.maxByOrNull { it.inicio }

    fun seriesDaSessao(d: Dados, sessaoId: String): List<Serie> =
        d.series.filter { it.sessaoId == sessaoId && !it.apagada }

    /** Carga e repetições da última vez que esta série do exercício foi feita. */
    fun ultimaVez(d: Dados, exercicioId: String, numero: Int, foraDaSessao: String?): Serie? {
        val anteriores = d.series.filter { !it.apagada && it.exercicioId == exercicioId && it.sessaoId != foraDaSessao }
        val ultimaSessao = anteriores.maxByOrNull { it.feitaEm }?.sessaoId ?: return null
        val daSessao = anteriores.filter { it.sessaoId == ultimaSessao }
        return daSessao.firstOrNull { it.numero == numero } ?: daSessao.maxByOrNull { it.numero }
    }

    /** Valor que já aparece preenchido: a série anterior de hoje vale mais que a última vez. */
    fun sugestao(d: Dados, sessaoId: String, ex: Exercicio, numero: Int): Pair<Double, Int> {
        val hoje = seriesDaSessao(d, sessaoId).filter { it.exercicioId == ex.id }
        hoje.firstOrNull { it.numero == numero }?.let { return it.cargaKg to it.reps }
        val antiga = ultimaVez(d, ex.id, numero, sessaoId)
        val anteriorHoje = hoje.filter { it.numero < numero }.maxByOrNull { it.numero }
        if (anteriorHoje != null) {
            val cargaMudou = antiga == null || anteriorHoje.cargaKg != ultimaVez(d, ex.id, anteriorHoje.numero, sessaoId)?.cargaKg
            return if (cargaMudou) anteriorHoje.cargaKg to anteriorHoje.reps else antiga!!.cargaKg to antiga.reps
        }
        return if (antiga != null) antiga.cargaKg to antiga.reps else 0.0 to ex.repsMin
    }

    /** Recorde de 1 repetição estimado (fórmula de Epley). */
    fun umRmEstimado(cargaKg: Double, reps: Int): Double =
        if (reps <= 1) cargaKg else cargaKg * (1 + reps / 30.0)
}

/** 105 vira "1 min 45 s". */
fun tempo(segundos: Int): String {
    val min = segundos / 60
    val seg = segundos % 60
    return when {
        min == 0 -> "$seg s"
        seg == 0 -> "$min min"
        else -> "$min min $seg s"
    }
}
