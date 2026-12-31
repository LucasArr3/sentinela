package com.lucasarr.treino

/**
 * Treinos feitos no formato CSV do app Strong, que o Hevy importa de graça.
 * Leva sempre o histórico todo: o Hevy mantém uma importação por vez.
 * O que veio do próprio Hevy fica de fora, para não duplicar.
 */
object HevyCsv {
    /** Nomes que o Hevy conhece. O que não estiver aqui entra lá com o nome daqui. */
    private val NOMES = mapOf(
        "supino-inclinado-halteres" to "Incline Bench Press (Dumbbell)",
        "supino-maquina" to "Chest Press (Machine)",
        "crucifixo-inclinado" to "Incline Chest Fly (Dumbbell)",
        "crossover" to "Cable Fly Crossovers",
        "triceps-testa" to "Skullcrusher (Barbell)",
        "triceps-frances" to "Triceps Extension (Dumbbell)",
        "triceps-corda" to "Triceps Rope Pushdown",
        "prancha" to "Plank",
        "dead-bug" to "Dead Bug",
        "sentar-levantar-halter" to "Goblet Squat",
        "leg-press" to "Leg Press (Machine)",
        "extensora" to "Leg Extension (Machine)",
        "stiff" to "Romanian Deadlift (Dumbbell)",
        "mesa-flexora" to "Lying Leg Curl (Machine)",
        "cadeira-flexora" to "Seated Leg Curl (Machine)",
        "panturrilha-em-pe" to "Standing Calf Raise (Machine)",
        "panturrilha-sentado" to "Seated Calf Raise",
        "barra-graviton" to "Pull Up (Assisted)",
        "puxada-alta" to "Lat Pulldown (Cable)",
        "remada-peito-apoiado" to "Chest Supported Incline Row (Dumbbell)",
        "remada-baixa-triangulo" to "Seated Cable Row - V Grip (Cable)",
        "rosca-banco-inclinado" to "Seated Incline Curl (Dumbbell)",
        "rosca-martelo" to "Hammer Curl (Dumbbell)",
        "abdominal-bicicleta" to "Bicycle Crunch",
        "prancha-lateral" to "Side Plank",
        "desenvolvimento-maquina" to "Seated Shoulder Press (Machine)",
        "elevacao-lateral" to "Lateral Raise (Dumbbell)",
        "crucifixo-invertido" to "Rear Delt Reverse Fly (Machine)",
        "elevacao-quadril" to "Hip Thrust (Machine)",
        "adutora" to "Hip Adduction (Machine)",
        "extensao-lombar" to "Back Extension (Machine)",
        "abdominal-maquina" to "Crunch (Machine)",
        "elevacao-pernas" to "Leg Raise Parallel Bars",
    )

    private fun texto(t: String) = "\"" + t.replace("\"", "\"\"") + "\""

    private fun peso(kg: Double) = if (kg == Math.floor(kg)) "${kg.toLong()}" else "$kg"

    /** [quando] escreve o instante como "2026-12-31 07:30:00", no fuso do aparelho. Vazio se não há o que levar. */
    fun gerar(d: Dados, quando: (Long) -> String): String {
        val emSegundos = (Ficha.inicial + d.treinos).flatMap { it.exercicios }.filter { it.emSegundos }.map { it.id }.toSet()
        val linhas = d.sessoes
            .filter { !it.apagada && it.fim != null && !it.id.startsWith("hevy-") }
            .sortedBy { it.inicio }
            .flatMap { s ->
                val minutos = ((s.fim!! - s.inicio) / 60_000).coerceAtLeast(1)
                Regras.seriesDaSessao(d, s.id).sortedBy { it.feitaEm }.groupBy { it.exercicioId }.flatMap { (id, series) ->
                    series.sortedBy { it.numero }.mapIndexed { i, serie ->
                        val tempo = id in emSegundos
                        listOf(
                            quando(s.inicio), texto(d.tituloDe(s.letra)), "${minutos}m", texto(NOMES[id] ?: serie.nomeExercicio), "${i + 1}",
                            peso(serie.cargaKg), if (tempo) "0" else "${serie.reps}",
                            "0", if (tempo) "${serie.reps}" else "0", "", "", "",
                        ).joinToString(",")
                    }
                }
            }
        if (linhas.isEmpty()) return ""
        return (listOf("Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE") + linhas)
            .joinToString("\n", postfix = "\n")
    }
}
