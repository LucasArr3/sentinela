package com.lucasarr.treino

/** Ficha inicial. Tudo pode ser editado no app. */
object Ficha {
    /** Quando esta ficha passou a valer. Treinos salvos antes disso são trocados por ela. */
    const val VERSAO = 1798626522000L

    /** A versão que trocou o sentar e levantar pelo hack, desfeita em seguida. */
    private const val PERNAS_COM_HACK = 1798720261118L
    /** Quando o treino de pernas passou a agrupar quadríceps e depois posterior. */
    private const val PERNAS_AGRUPADAS = 1798720748417L
    private val ORDEM_PERNAS = listOf(
        "sentar-levantar-halter", "leg-press", "extensora", "stiff", "mesa-flexora", "cadeira-flexora", "panturrilha-em-pe", "panturrilha-sentado",
    )

    private const val COMPOSTO = 105
    private const val ISOLADOR = 75
    private const val ABDOMEN = 60

    private fun e(
        id: String, nome: String, series: Int, min: Int, max: Int, descanso: Int,
        seg: Boolean = false, lado: Boolean = false, kg: Double = 0.0, nota: String = "",
    ) = Exercicio(id, nome, series, min, max, descanso, seg, lado, nota, kg)

    val inicial: List<Treino> = listOf(
        Treino("A", listOf(
            e("supino-inclinado-halteres", "Supino inclinado com halteres", 4, 8, 12, COMPOSTO),
            e("supino-maquina", "Supino na máquina", 4, 8, 10, COMPOSTO),
            e("crucifixo-inclinado", "Crucifixo inclinado", 2, 12, 15, ISOLADOR),
            e("crossover", "Crossover de cima para baixo", 2, 12, 15, ISOLADOR),
            e("triceps-testa", "Tríceps testa", 3, 10, 12, ISOLADOR),
            e("triceps-frances", "Tríceps francês sentado", 2, 10, 12, ISOLADOR),
            e("triceps-corda", "Tríceps na corda", 3, 12, 12, ISOLADOR),
            e("prancha", "Prancha", 3, 60, 60, ABDOMEN, seg = true),
            e("dead-bug", "Dead bug", 3, 10, 10, ABDOMEN, lado = true),
        ), VERSAO),
        Treino("B", listOf(
            e("sentar-levantar-halter", "Sentar e levantar com halter", 3, 10, 10, COMPOSTO),
            e("leg-press", "Leg press", 4, 10, 12, COMPOSTO),
            e("extensora", "Extensora leve", 3, 12, 15, ISOLADOR),
            e("stiff", "Stiff leve", 3, 10, 10, COMPOSTO),
            e("mesa-flexora", "Mesa flexora", 3, 10, 12, ISOLADOR),
            e("cadeira-flexora", "Cadeira flexora", 2, 12, 15, ISOLADOR),
            e("panturrilha-em-pe", "Panturrilha em pé", 4, 12, 15, ISOLADOR),
            e("panturrilha-sentado", "Panturrilha sentado", 3, 15, 20, ISOLADOR),
        ), VERSAO),
        Treino("C", listOf(
            e("barra-graviton", "Barra fixa no graviton", 4, 6, 10, COMPOSTO),
            e("puxada-alta", "Puxada alta", 3, 10, 12, COMPOSTO),
            e("remada-peito-apoiado", "Remada com peito apoiado", 3, 8, 10, COMPOSTO),
            e("remada-baixa-triangulo", "Remada baixa com triângulo", 3, 10, 12, COMPOSTO),
            e("rosca-banco-inclinado", "Rosca no banco inclinado", 3, 10, 12, ISOLADOR),
            e("rosca-martelo", "Rosca martelo", 3, 10, 12, ISOLADOR),
            e("abdominal-bicicleta", "Abdominal bicicleta", 3, 20, 20, ABDOMEN, nota = "10 por lado"),
            e("prancha-lateral", "Prancha lateral", 3, 30, 30, ABDOMEN, seg = true, lado = true),
        ), VERSAO),
        Treino("D", listOf(
            e("desenvolvimento-maquina", "Desenvolvimento na máquina", 4, 8, 10, COMPOSTO, kg = 20.0),
            e("elevacao-lateral", "Elevação lateral", 4, 12, 15, ISOLADOR, kg = 8.0),
            e("crucifixo-invertido", "Crucifixo invertido", 3, 12, 15, ISOLADOR, kg = 32.0),
            e("elevacao-quadril", "Elevação pélvica", 3, 8, 12, COMPOSTO, kg = 30.0),
            e("adutora", "Cadeira adutora", 3, 12, 15, ISOLADOR),
            e("extensao-lombar", "Extensão lombar sem carga", 2, 15, 15, ISOLADOR),
            e("abdominal-maquina", "Abdominal na máquina", 3, 15, 15, ABDOMEN, kg = 10.0),
            e("elevacao-pernas", "Elevação de pernas com joelhos dobrados", 3, 10, 10, ABDOMEN),
        ), VERSAO),
    )

    /** Treinos salvos de uma ficha anterior passam para a atual; o que foi mexido depois fica. */
    fun atualizar(d: Dados): Dados = d.copy(
        treinos = d.treinos.map { t ->
            agruparPernas(if (t.atualizadoEm < VERSAO) inicial.firstOrNull { it.letra == t.letra } ?: t else t)
        },
    )

    /** Mexe só no que mudou: séries, cargas e exercícios acrescentados pela pessoa continuam. */
    private fun agruparPernas(t: Treino): Treino {
        val desfazer = t.atualizadoEm == PERNAS_COM_HACK
        if (!desfazer && (t.atualizadoEm >= PERNAS_AGRUPADAS || t.exercicios.none { it.id == "sentar-levantar-halter" })) return t
        val original = inicial.first { it.letra == "B" }.exercicios.first { it.id == "sentar-levantar-halter" }
        val certos = t.exercicios.map {
            if (desfazer && it.id == "hack-squat") original.copy(series = it.series) else it
        }
        val ordem = certos.sortedBy { ORDEM_PERNAS.indexOf(it.id).let { i -> if (i < 0) ORDEM_PERNAS.size else i } }
        return t.copy(exercicios = ordem, atualizadoEm = PERNAS_AGRUPADAS)
    }
}
