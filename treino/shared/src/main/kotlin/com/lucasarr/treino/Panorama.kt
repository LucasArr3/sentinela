package com.lucasarr.treino

/** O que vale destacar da vida de treino. [dia] converte um horário no dia local. */
object Panorama {
    enum class Carga { POUCO, NORMAL, MUITO }

    /** Dias com treino nos últimos 7 e a média semanal de antes (quando há ao menos 2 semanas). */
    data class Ultimos(val dias: Int, val media: Double?, val carga: Carga)

    fun diasAtivos(d: Dados, dia: (Long) -> Long): Set<Long> =
        (Estatisticas.concluidas(d).map { dia(it.inicio) } + d.cardios.filter { !it.apagado }.map { dia(it.data) }).toSet()

    fun ultimos(d: Dados, hoje: Long, dia: (Long) -> Long): Ultimos {
        val ativos = diasAtivos(d, dia)
        val corte = hoje - 6
        val recentes = ativos.count { it in corte..hoje }
        val primeiro = ativos.minOrNull() ?: hoje
        val semanas = ((corte - primeiro + 6) / 7).coerceIn(0, 4).toInt()
        val media = if (semanas >= 2) ativos.count { it >= corte - 7 * semanas && it < corte }.toDouble() / semanas else null
        val carga = when {
            recentes >= 6 || (media != null && recentes >= media + 2 && recentes >= media * 1.5) -> Carga.MUITO
            media != null && media >= 1 && recentes <= media * 0.5 -> Carga.POUCO
            else -> Carga.NORMAL
        }
        return Ultimos(recentes, media, carga)
    }

    /** Músculos das fichas que estão há [limite] dias ou mais sem série, os mais esquecidos primeiro. */
    fun parados(d: Dados, hoje: Long, dia: (Long) -> Long, limite: Long = 8): List<Pair<String, Long>> {
        val meus = d.fichas.flatMap { it.exercicios }.map { Estatisticas.musculo(it.id) }.toSet() - "Outros"
        val ultima = Estatisticas.series(d, Estatisticas.concluidas(d))
            .groupBy { Estatisticas.musculo(it.exercicioId) }
            .mapValues { (_, series) -> series.maxOf { dia(it.feitaEm) } }
        return ultima.filterKeys { it in meus }.map { (musculo, quando) -> musculo to hoje - quando }
            .filter { it.second >= limite }.sortedByDescending { it.second }.take(2)
    }

    /** Marcas batidas nos últimos 7 dias: carga por exercício e ritmo por cardio. */
    fun recordes(d: Dados, hoje: Long, dia: (Long) -> Long): List<String> {
        val corte = hoje - 6
        val cargas = Estatisticas.series(d, Estatisticas.concluidas(d)).filter { it.cargaKg > 0 }
            .groupBy { it.exercicioId }.values.mapNotNull { series ->
                val (novas, antigas) = series.partition { dia(it.feitaEm) >= corte }
                val melhor = novas.maxByOrNull { it.cargaKg } ?: return@mapNotNull null
                if (antigas.isEmpty() || melhor.cargaKg <= antigas.maxOf { it.cargaKg }) null
                else "${Nomes.curto(melhor.nomeExercicio)}: ${peso(melhor.cargaKg)} kg"
            }
        val ritmos = d.cardios.filter { !it.apagado && (it.km ?: 0.0) >= 1.0 }.groupBy { it.tipo }.mapNotNull { (tipo, lista) ->
            val (novas, antigas) = lista.partition { dia(it.data) >= corte }
            fun porKm(c: Cardio) = c.duracaoSegundos / c.km!!
            val melhor = novas.minByOrNull(::porKm) ?: return@mapNotNull null
            if (antigas.isEmpty() || porKm(melhor) >= antigas.minOf(::porKm)) null
            else porKm(melhor).toInt().let { "$tipo: ${it / 60}:${(it % 60).toString().padStart(2, '0')} por km" }
        }
        return cargas + ritmos
    }

    private fun peso(kg: Double) = if (kg % 1.0 == 0.0) "${kg.toInt()}" else "$kg".replace('.', ',')

    /** Aviso do dia (título e texto), ou nada: resumo no domingo; falta aos 4, 7 e 14 dias. */
    fun aviso(d: Dados, hoje: Long, dia: (Long) -> Long): Pair<String, String>? {
        val ativos = diasAtivos(d, dia)
        val ultimo = ativos.maxOrNull() ?: return null
        val domingo = Math.floorMod(hoje + 4, 7L) == 0L
        if (domingo) {
            val feitos = ativos.count { Meta.semana(it) == Meta.semana(hoje) - 1 }
            if (feitos > 0) return "Sua semana" to
                "$feitos ${if (feitos == 1) "dia" else "dias"} de treino. Meta: ${d.ajustes.metaSemanal}."
        }
        val parado = hoje - ultimo
        return if (parado == 4L || parado == 7L || parado == 14L) "Faz $parado dias sem treinar" to "Um treino curto hoje já conta." else null
    }

    /** Dormiu menos de 6 horas: vale pegar leve. É uma dica geral, não avaliação médica. */
    fun dicaDoSono(minutos: Long?): String? = minutos?.takeIf { it in 60 until 360 }
        ?.let { "Você dormiu ${it / 60}h${(it % 60).toString().padStart(2, '0')}. Hoje, pegue mais leve." }

    /** Das atividades de outros apps, só as novas e que não coincidem com o que este app já registrou. */
    fun deFora(d: Dados, vindas: List<Cardio>): List<Cardio> {
        val conhecidas = d.cardios.map { it.id }.toSet()
        val minhas = d.cardios.filter { !it.apagado }.map { it.data - it.duracaoSegundos * 1000L to it.data } +
            d.sessoes.filter { !it.apagada }.map { it.inicio to (it.fim ?: it.inicio) }
        return vindas.filter { c ->
            val inicio = c.data - c.duracaoSegundos * 1000L
            c.id !in conhecidas && minhas.none { (de, ate) -> inicio < ate && c.data > de }
        }
    }
}
