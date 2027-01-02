package com.lucasarr.treino

import androidx.compose.runtime.mutableStateMapOf

/**
 * Valores digitados em séries ainda não concluídas. O que se digita numa série se repete nas
 * próximas que não foram feitas nem editadas à mão.
 */
object Rascunho {
    private val cargas = mutableStateMapOf<String, Double>()
    private val repeticoes = mutableStateMapOf<String, Int>()
    private val cargaNaMao = mutableSetOf<String>()
    private val repsNaMao = mutableSetOf<String>()

    private fun chave(sessaoId: String, ex: Exercicio, n: Int) = "$sessaoId:${ex.id}:$n"

    fun ler(d: Dados, sessaoId: String, ex: Exercicio, n: Int): Pair<Double, Int> {
        val daSessao = if (n < 0) Regras.aquecimentos(d, sessaoId, ex.id)
        else Regras.seriesDaSessao(d, sessaoId).filter { it.exercicioId == ex.id }
        val feita = daSessao.firstOrNull { it.numero == n }
        if (feita != null) return feita.cargaKg to feita.reps
        // O aquecimento começa com metade do peso da primeira série.
        val sugerido = if (n < 0) Regras.cargaDeAquecimento(ler(d, sessaoId, ex, 1).first) to ex.repsMin else Regras.sugestao(d, sessaoId, ex, n)
        val k = chave(sessaoId, ex, n)
        return (cargas[k] ?: sugerido.first) to (repeticoes[k] ?: sugerido.second)
    }

    fun carga(sessaoId: String, ex: Exercicio, n: Int, ate: Int, valor: Double) =
        definir(sessaoId, ex, n, ate, valor, cargas, cargaNaMao) { it.copy(cargaKg = valor) }

    fun reps(sessaoId: String, ex: Exercicio, n: Int, ate: Int, valor: Int) =
        definir(sessaoId, ex, n, ate, valor, repeticoes, repsNaMao) { it.copy(reps = valor) }

    private fun <T> definir(
        sessaoId: String, ex: Exercicio, n: Int, ate: Int, valor: T,
        mapa: MutableMap<String, T>, naMao: MutableSet<String>, mudar: (Serie) -> Serie,
    ) {
        val d = Repositorio.dados
        // O aquecimento vale só para a própria linha.
        val feitas = if (n < 0) Regras.aquecimentos(d, sessaoId, ex.id)
        else Regras.seriesDaSessao(d, sessaoId).filter { it.exercicioId == ex.id }
        for (m in n..(if (n < 0) n else maxOf(n, ate))) {
            val k = chave(sessaoId, ex, m)
            val feita = feitas.firstOrNull { it.numero == m }
            if (m > n && (feita != null || k in naMao)) continue
            mapa[k] = valor
            if (feita != null) mudar(feita).let { Acoes.gravarSerie(sessaoId, ex, m, it.cargaKg, it.reps) }
        }
        naMao += chave(sessaoId, ex, n)
    }

    /** Ao desmarcar uma série, os valores dela continuam na tela. */
    fun guardar(serie: Serie, ex: Exercicio) {
        val k = chave(serie.sessaoId, ex, serie.numero)
        cargas[k] = serie.cargaKg
        repeticoes[k] = serie.reps
    }
}
