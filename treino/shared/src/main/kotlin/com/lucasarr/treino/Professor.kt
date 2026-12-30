package com.lucasarr.treino

enum class Objetivo(val nome: String, val explicacao: String) {
    MASSA("Ganhar músculo", "Séries de 8 a 15 repetições"),
    FORCA("Ficar mais forte", "Mais peso, menos repetições e descanso maior"),
    EMAGRECER("Emagrecer", "Mais repetições e descanso curto"),
    SAUDE("Saúde e disposição", "Treino equilibrado, sem exagero"),
}

enum class Experiencia(val nome: String, val explicacao: String) {
    INICIANTE("Iniciante", "Nunca treinei ou parei há muito tempo"),
    INTERMEDIARIO("Intermediário", "Treino há mais de 6 meses"),
    AVANCADO("Avançado", "Treino há anos e conheço os movimentos"),
}

enum class Lugar(val nome: String, val explicacao: String) {
    ACADEMIA("Academia completa", "Máquinas, polias, barras e halteres"),
    HALTERES("Halteres e banco", "Em casa ou academia pequena"),
    CORPO("Só o peso do corpo", "Sem nenhum equipamento"),
}

enum class Cuidado(val nome: String) { JOELHO("Joelho"), LOMBAR("Lombar"), OMBRO("Ombro") }

data class Respostas(
    val objetivo: Objetivo = Objetivo.MASSA,
    val experiencia: Experiencia = Experiencia.INICIANTE,
    val dias: Int = 3,
    val minutos: Int = 60,
    val lugar: Lugar = Lugar.ACADEMIA,
    val cuidados: Set<Cuidado> = emptySet(),
)

/** Monta um programa a partir das respostas. São regras fixas e gerais, sem internet. */
object Professor {
    val LETRAS_POSSIVEIS = listOf("A", "B", "C", "D", "E", "F")

    /** Um movimento do treino, com as opções de cada lugar em ordem de preferência. */
    private class Vaga(val composto: Boolean, academia: String, halteres: String, corpo: String) {
        val opcoes = mapOf(
            Lugar.ACADEMIA to academia.split(' '),
            Lugar.HALTERES to halteres.split(' ').filter { it.isNotBlank() },
            Lugar.CORPO to corpo.split(' ').filter { it.isNotBlank() },
        )
    }

    private val supino = Vaga(true, "supino-maquina bench-press supino-halteres", "supino-halteres", "push-up knee-push-up incline-push-up")
    private val supinoInclinado = Vaga(true, "supino-inclinado-halteres supino-inclinado-barra", "supino-inclinado-halteres", "decline-push-up incline-push-up wide-push-up")
    private val abertura = Vaga(false, "crossover voador crucifixo-inclinado", "crucifixo-inclinado", "wide-push-up archer-push-up")
    private val empurrar = Vaga(true, "desenvolvimento-maquina desenvolvimento-halteres", "desenvolvimento-halteres standing-dumbbell-press", "pike-push-up feet-elevated-pike-push-up")
    private val lateral = Vaga(false, "elevacao-lateral elevacao-lateral-polia machine-lateral-raise", "elevacao-lateral", "")
    private val posterior = Vaga(false, "crucifixo-invertido face-pull", "bent-over-rear-delt-raise crucifixo-invertido", "prone-y-raise prone-t-raise")
    private val puxar = Vaga(true, "puxada-alta barra-graviton puxada-triangulo", "one-arm-dumbbell-row dumbbell-bent-over-row", "pull-up inverted-row doorway-row")
    private val remar = Vaga(true, "remada-baixa-triangulo remada-peito-apoiado machine-row", "dumbbell-bent-over-row one-arm-dumbbell-row", "inverted-row doorway-row reverse-snow-angel")
    private val remar2 = Vaga(true, "remada-peito-apoiado remada-cavalinho", "one-arm-dumbbell-row", "reverse-snow-angel prone-y-raise")
    private val biceps = Vaga(false, "rosca-banco-inclinado cable-curl bicep-curl", "rosca-banco-inclinado concentration-curl", "chin-up")
    private val biceps2 = Vaga(false, "rosca-martelo rosca-scott", "rosca-martelo", "")
    private val triceps = Vaga(false, "triceps-corda triceps-barra", "triceps-testa dumbbell-skull-crusher", "bench-dip diamond-push-up chair-dip")
    private val triceps2 = Vaga(false, "triceps-frances triceps-testa", "triceps-frances dumbbell-overhead-tricep-extension", "diamond-push-up")
    private val agachar = Vaga(true, "leg-press hack-squat squat", "sentar-levantar-halter dumbbell-sumo-squat", "agachamento-livre reverse-lunge")
    private val unilateral = Vaga(true, "bulgarian-split-squat walking-lunge", "bulgarian-split-squat reverse-lunge", "split-squat step-up reverse-lunge")
    private val extensora = Vaga(false, "extensora", "heel-elevated-goblet-squat", "wall-sit")
    private val quadril = Vaga(true, "stiff romanian-deadlift", "stiff", "single-leg-romanian-deadlift glute-bridge-march")
    private val flexora = Vaga(false, "mesa-flexora cadeira-flexora", "stability-ball-hamstring-curl", "towel-hamstring-curl lying-hamstring-walkout")
    private val gluteo = Vaga(true, "elevacao-quadril", "dumbbell-hip-thrust dumbbell-glute-bridge", "ponte-gluteo single-leg-glute-bridge")
    private val panturrilha = Vaga(false, "panturrilha-em-pe panturrilha-sentado", "single-leg-calf-raise calf-raise", "single-leg-calf-raise calf-raise")
    private val abdomen = Vaga(false, "abdominal-maquina abdominal-polia", "elevacao-pernas abdominal-bicicleta", "elevacao-pernas abdominal-bicicleta")
    private val estabilidade = Vaga(false, "dead-bug prancha", "dead-bug prancha", "prancha dead-bug")

    /** O que não entra para quem pediu cuidado com aquela parte. */
    private val evitar = mapOf(
        Cuidado.JOELHO to setOf("squat", "hack-squat", "walking-lunge", "bulgarian-split-squat", "split-squat", "reverse-lunge", "step-up", "extensora", "wall-sit", "heel-elevated-goblet-squat"),
        Cuidado.LOMBAR to setOf("squat", "stiff", "romanian-deadlift", "single-leg-romanian-deadlift", "dumbbell-bent-over-row", "bent-over-rear-delt-raise", "abdominal-bicicleta", "abdominal-polia", "remada-cavalinho"),
        Cuidado.OMBRO to setOf("feet-elevated-pike-push-up", "pike-push-up", "bench-dip", "chair-dip", "decline-push-up", "archer-push-up", "wide-push-up", "crucifixo-inclinado", "supino-inclinado-barra"),
    )

    private val inteiroA = listOf(agachar, supino, puxar, quadril, empurrar, abdomen, biceps, triceps, panturrilha)
    private val inteiroB = listOf(gluteo, supinoInclinado, remar, unilateral, lateral, estabilidade, flexora, triceps2, biceps2)
    private val inteiroC = listOf(agachar, empurrar, puxar, flexora, abertura, estabilidade, posterior, panturrilha, biceps)
    private val peitoDia = listOf(supino, supinoInclinado, empurrar, lateral, triceps, abertura, triceps2, estabilidade, abdomen)
    private val costasDia = listOf(puxar, remar, remar2, biceps, posterior, biceps2, estabilidade, abdomen, puxar)
    private val pernasDia = listOf(agachar, quadril, gluteo, flexora, panturrilha, extensora, unilateral, abdomen, estabilidade)
    private val superiorA = listOf(supino, puxar, empurrar, remar, biceps, triceps, lateral, abertura, estabilidade)
    private val superiorB = listOf(supinoInclinado, remar, lateral, puxar, triceps2, biceps2, posterior, empurrar, abdomen)
    private val inferiorA = listOf(agachar, quadril, extensora, panturrilha, abdomen, flexora, gluteo, unilateral, estabilidade)
    private val inferiorB = listOf(gluteo, unilateral, flexora, agachar, estabilidade, panturrilha, quadril, abdomen, extensora)

    private fun divisao(r: Respostas): List<Pair<String, List<Vaga>>> {
        val inteiro = listOf("Corpo inteiro 1" to inteiroA, "Corpo inteiro 2" to inteiroB, "Corpo inteiro 3" to inteiroC)
        val pernasA = "Pernas e glúteos" to pernasDia
        return when (r.dias.coerceIn(2, 6)) {
            2 -> inteiro.take(2)
            3 -> if (r.experiencia == Experiencia.INICIANTE) inteiro
            else listOf("Peito, ombros e tríceps" to peitoDia, "Costas e bíceps" to costasDia, pernasA)
            4 -> listOf("Parte de cima 1" to superiorA, "Pernas 1" to inferiorA, "Parte de cima 2" to superiorB, "Pernas 2" to inferiorB)
            5 -> listOf("Peito, ombros e tríceps" to peitoDia, "Costas e bíceps" to costasDia, pernasA, "Parte de cima" to superiorB, "Pernas 2" to inferiorB)
            else -> listOf(
                "Peito, ombros e tríceps 1" to peitoDia, "Costas e bíceps 1" to costasDia, "Pernas 1" to inferiorA,
                "Peito, ombros e tríceps 2" to superiorB, "Costas e bíceps 2" to costasDia.reversed(), "Pernas 2" to inferiorB,
            )
        }
    }

    fun exerciciosPorTreino(minutos: Int) = when {
        minutos <= 30 -> 4
        minutos <= 45 -> 5
        minutos <= 60 -> 7
        else -> 8
    }

    fun montar(r: Respostas): List<Treino> {
        val proibidos = r.cuidados.flatMap { evitar.getValue(it) }.toSet()
        return divisao(r).mapIndexed { dia, (nome, vagas) ->
            val usados = mutableSetOf<String>()
            val escolhidos = mutableListOf<Exercicio>()
            for (vaga in vagas) {
                if (escolhidos.size >= exerciciosPorTreino(r.minutos)) break
                val possiveis = vaga.opcoes.getValue(r.lugar).filter { it !in proibidos && it !in usados && Catalogo.guia(it) != null }
                if (possiveis.isEmpty()) continue
                // Nos programas longos, dias repetidos variam o exercício.
                val id = possiveis[(dia / 3) % possiveis.size]
                usados += id
                escolhidos += exercicio(Catalogo.guia(id)!!, vaga.composto, escolhidos.size, r)
            }
            Treino(LETRAS_POSSIVEIS[dia], escolhidos, nome = nome)
        }
    }

    private fun exercicio(g: Guia, composto: Boolean, posicao: Int, r: Respostas): Exercicio {
        val iniciante = r.experiencia == Experiencia.INICIANTE
        var series = when (r.experiencia) {
            Experiencia.INICIANTE -> if (posicao < 4) 3 else 2
            Experiencia.INTERMEDIARIO -> if (posicao < 2) 4 else 3
            Experiencia.AVANCADO -> if (posicao < 4) 4 else 3
        }
        if (r.minutos <= 30) series = minOf(series, 3)
        val (min, max) = when (r.objetivo) {
            Objetivo.MASSA -> if (composto) 8 to 12 else 10 to 15
            Objetivo.FORCA -> if (composto) (if (iniciante) 6 to 8 else 4 to 6) else 8 to 10
            Objetivo.EMAGRECER -> 12 to 15
            Objetivo.SAUDE -> 10 to 12
        }
        val descanso = when {
            g.musculo == "Abdômen" -> 60
            r.objetivo == Objetivo.EMAGRECER -> 60
            r.objetivo == Objetivo.FORCA && composto -> 150
            composto -> 105
            else -> 75
        }
        val tempo = if (iniciante) 20 else 40
        return Exercicio(
            g.id, g.nome, series,
            if (g.emSegundos) tempo else min, if (g.emSegundos) tempo else max,
            descanso, g.emSegundos, g.porLado,
        )
    }

    fun conselhos(r: Respostas): List<String> = buildList {
        add("Antes de cada treino, caminhe 5 minutos e faça uma série leve do primeiro exercício.")
        add("Nas 4 primeiras semanas, pare cada série sobrando 2 repetições.")
        add("Quando fizer o máximo de repetições em todas as séries, aumente um pouco a carga.")
        if (r.objetivo == Objetivo.EMAGRECER) add("Para emagrecer, a alimentação conta muito; o treino ajuda a manter o músculo.")
        if (r.cuidados.isNotEmpty()) add("Você marcou dor ou lesão: converse com um médico ou fisioterapeuta antes de começar.")
        add("Esta é uma orientação geral e não substitui um profissional. Sentiu dor, pare.")
    }
}
