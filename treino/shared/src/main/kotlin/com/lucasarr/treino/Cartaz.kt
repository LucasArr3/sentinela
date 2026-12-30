package com.lucasarr.treino

/** Os números de um treino, prontos para virar imagem de postagem. */
data class Cartaz(
    val cardio: Boolean,
    val nome: String,
    val data: Long,
    val segundos: Int,
    val volumeKg: Int = 0,
    val series: Int = 0,
    val kcal: Int? = null,
    val fcMedia: Int? = null,
    val recordes: Int = 0,
    /** Exercício e a melhor série dele. */
    val exercicios: List<Pair<String, String>> = emptyList(),
    /** Músculo e quantas séries. */
    val musculos: List<Pair<String, Int>> = emptyList(),
    val metros: Double? = null,
    val parciais: List<Int> = emptyList(),
    val rota: List<Rota.Ponto> = emptyList(),
) {
    val tempo: String get() = Ritmo.relogio(segundos)
    val distancia: String get() = metros?.let { "%.2f".format(it / 1000).replace('.', ',') } ?: "—"
    val ritmo: String get() = Ritmo.porKm(segundos, metros) ?: "—"
    val volume: String get() = "%,d".format(volumeKg).replace(',', '.')

    companion object {
        private fun carga(kg: Double) = if (kg % 1.0 == 0.0) "${kg.toInt()}" else "$kg".replace('.', ',')

        fun de(d: Dados, sessao: Sessao): Cartaz {
            val resumo = Calculos.resumo(d, sessao, sessao.fim ?: sessao.inicio)
            val series = Estatisticas.series(d, listOf(sessao))
            val exercicios = series.groupBy { it.exercicioId }.values.map { lista ->
                val melhor = lista.maxWith(compareBy<Serie> { it.cargaKg }.thenBy { it.reps })
                melhor.nomeExercicio to "${carga(melhor.cargaKg)} kg × ${melhor.reps}"
            }
            return Cartaz(
                cardio = false,
                nome = d.tituloDe(sessao.letra),
                data = sessao.inicio,
                segundos = resumo.segundos.toInt(),
                volumeKg = resumo.volumeKg.toInt(),
                series = series.size,
                kcal = sessao.kcal,
                fcMedia = sessao.fcMedia,
                recordes = resumo.recordes.size,
                exercicios = exercicios,
                musculos = Estatisticas.porMusculo(series),
            )
        }

        fun de(c: Cardio) = Cartaz(
            cardio = true,
            nome = c.tipo,
            data = c.data,
            segundos = c.duracaoSegundos,
            kcal = c.kcal,
            fcMedia = c.fcMedia,
            metros = c.km?.let { it * 1000 },
            parciais = c.parciais,
            rota = Rota.decodificar(c.rota),
        )
    }
}
