package com.lucasarr.treino

/** Escala 24x72: um plantão a cada 4 dias. Os dias são contados desde 1970. */
object Escala {
    fun ehPlantao(dia: Long, plantao: Long): Boolean = Math.floorMod(dia - plantao, 4L) == 0L

    fun proximoPlantao(dia: Long, plantao: Long): Long = dia + Math.floorMod(plantao - dia, 4L)
}

object Regras {
    /** Quem faltou continua no mesmo treino: só um treino concluído faz a fila andar. */
    fun proximaLetra(sessoes: List<Sessao>, letras: List<String> = LETRAS): String {
        val ultima = sessoes.filter { !it.apagada && it.fim != null }.maxByOrNull { it.inicio }
            ?: return letras.firstOrNull() ?: LETRAS.first()
        if (letras.isEmpty()) return LETRAS.first()
        return letras[(letras.indexOf(ultima.letra) + 1) % letras.size]
    }

    fun proxima(d: Dados): String = proximaLetra(d.sessoes, d.fichas.map { it.letra })

    /** Semana do programa (1, 2, 3...). */
    fun semana(diaHoje: Long, diaInicio: Long?): Int =
        if (diaInicio == null) 1 else (Math.floorDiv(diaHoje - diaInicio, 7L) + 1).toInt().coerceAtLeast(1)

    fun sessaoAberta(d: Dados): Sessao? =
        d.sessoes.filter { !it.apagada && it.fim == null }.maxByOrNull { it.inicio }

    fun seriesDaSessao(d: Dados, sessaoId: String): List<Serie> =
        d.series.filter { it.sessaoId == sessaoId && !it.apagada && it.numero > 0 }

    /** Séries de aquecimento (número negativo): não entram em volume, recordes nem contagem. */
    fun aquecimentos(d: Dados, sessaoId: String, exercicioId: String): List<Serie> =
        d.series.filter { it.sessaoId == sessaoId && it.exercicioId == exercicioId && !it.apagada && it.numero < 0 }

    fun previstas(sessao: Sessao, ex: Exercicio): Int = ex.series + (sessao.extras[ex.id] ?: 0)

    fun completo(d: Dados, sessao: Sessao, ex: Exercicio): Boolean =
        seriesDaSessao(d, sessao.id).count { it.exercicioId == ex.id } >= previstas(sessao, ex)

    /** O que vem agora: o exercício preferido, se ainda faltar série, senão o primeiro incompleto. */
    fun proximaSerie(d: Dados, sessao: Sessao, preferido: String? = null): Pair<Exercicio, Int>? {
        val lista = d.treinos.first { it.letra == sessao.letra }.exercicios
        val ex = lista.firstOrNull { it.id == preferido && !completo(d, sessao, it) }
            ?: lista.firstOrNull { !completo(d, sessao, it) } ?: return null
        val feitas = seriesDaSessao(d, sessao.id).filter { it.exercicioId == ex.id }.map { it.numero }.toSet()
        return ex to (generateSequence(1) { it + 1 }.first { it !in feitas })
    }

    /** Carga e repetições da última vez que esta série do exercício foi feita. */
    fun ultimaVez(d: Dados, exercicioId: String, numero: Int, foraDaSessao: String?): Serie? {
        val anteriores = d.series.filter { !it.apagada && it.numero > 0 && it.exercicioId == exercicioId && it.sessaoId != foraDaSessao }
        val ultimaSessao = anteriores.maxByOrNull { it.feitaEm }?.sessaoId ?: return null
        val daSessao = anteriores.filter { it.sessaoId == ultimaSessao }
        return daSessao.firstOrNull { it.numero == numero } ?: daSessao.maxByOrNull { it.numero }
    }

    /** Valor que já aparece preenchido: a série anterior de hoje vale mais que a última vez. */
    fun sugestao(d: Dados, sessaoId: String, ex: Exercicio, numero: Int): Pair<Double, Int> {
        val hoje = seriesDaSessao(d, sessaoId).filter { it.exercicioId == ex.id }
        hoje.firstOrNull { it.numero == numero }?.let { return it.cargaKg to it.reps }
        val antiga = ultimaVez(d, ex.id, numero, sessaoId)
        // O que já foi feito hoje se repete nas próximas séries.
        hoje.filter { it.numero < numero }.maxByOrNull { it.numero }?.let { return it.cargaKg to it.reps }
        return if (antiga != null) antiga.cargaKg to antiga.reps else ex.cargaInicial to ex.repsMin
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

data class Resumo(val segundos: Long, val volumeKg: Double, val series: Int, val recordes: List<String>)

object Calculos {
    fun resumo(d: Dados, sessao: Sessao, agora: Long): Resumo {
        val daSessao = Regras.seriesDaSessao(d, sessao.id)
        val recordes = daSessao.groupBy { it.exercicioId }.values.mapNotNull { hoje ->
            val antes = d.series.filter { !it.apagada && it.numero > 0 && it.exercicioId == hoje[0].exercicioId && it.sessaoId != sessao.id && it.feitaEm < sessao.inicio }
            val melhorAntes = antes.maxOfOrNull { it.cargaKg } ?: return@mapNotNull null
            val melhorHoje = hoje.maxOf { it.cargaKg }
            if (melhorHoje > melhorAntes) hoje[0].nomeExercicio else null
        }
        return Resumo(((sessao.fim ?: agora) - sessao.inicio) / 1000, daSessao.sumOf { it.cargaKg * it.reps }, daSessao.size, recordes)
    }

    /**
     * Sugere subir a carga quando, na última vez, todas as séries bateram o máximo de repetições.
     * Fica desligado nas 4 primeiras semanas.
     */
    fun podeSubirCarga(d: Dados, ex: Exercicio, sessaoAtual: String, semana: Int): Boolean {
        if (semana <= 4 || ex.emSegundos || ex.repsMin == ex.repsMax) return false
        val antes = d.series.filter { !it.apagada && it.numero > 0 && it.exercicioId == ex.id && it.sessaoId != sessaoAtual }
        val ultima = antes.maxByOrNull { it.feitaEm }?.sessaoId ?: return false
        val series = antes.filter { it.sessaoId == ultima }
        return series.size >= ex.series && series.all { it.reps >= ex.repsMax && it.cargaKg > 0 }
    }
}
