package com.lucasarr.treino

/** Ficha inicial. Tudo pode ser editado no app. */
object Ficha {
    private const val COMPOSTO = 105
    private const val ISOLADOR = 75
    private const val ABDOMEN = 60

    private fun e(id: String, nome: String, series: Int, min: Int, max: Int, descanso: Int, seg: Boolean = false, lado: Boolean = false) =
        Exercicio(id, nome, series, min, max, descanso, seg, lado)

    val inicial: List<Treino> = listOf(
        Treino("A", listOf(
            e("supino-inclinado-halteres", "Supino inclinado com halteres", 4, 8, 12, COMPOSTO),
            e("supino-maquina", "Supino na máquina", 4, 8, 10, COMPOSTO),
            e("crucifixo-inclinado", "Crucifixo inclinado", 3, 12, 15, ISOLADOR),
            e("crossover", "Crossover", 2, 12, 15, ISOLADOR),
            e("triceps-testa", "Tríceps testa", 3, 10, 12, ISOLADOR),
            e("triceps-corda", "Tríceps na corda", 2, 12, 12, ISOLADOR),
            e("prancha", "Prancha", 3, 40, 40, ABDOMEN, seg = true),
            e("dead-bug", "Dead bug", 3, 10, 10, ABDOMEN, lado = true),
        )),
        Treino("B", listOf(
            e("sentar-levantar-halter", "Sentar e levantar com halter", 3, 10, 10, COMPOSTO),
            e("leg-press", "Leg press", 4, 10, 12, COMPOSTO),
            e("extensora", "Cadeira extensora", 3, 12, 15, ISOLADOR),
            e("stiff", "Stiff leve", 3, 10, 10, COMPOSTO),
            e("mesa-flexora", "Mesa flexora", 3, 10, 12, ISOLADOR),
            e("cadeira-flexora", "Cadeira flexora", 3, 12, 15, ISOLADOR),
            e("panturrilha-em-pe", "Panturrilha em pé", 4, 12, 15, ISOLADOR),
        )),
        Treino("C", listOf(
            e("barra-graviton", "Barra fixa no graviton", 4, 6, 10, COMPOSTO),
            e("puxada-alta", "Puxada alta", 3, 10, 12, COMPOSTO),
            e("remada-peito-apoiado", "Remada com peito apoiado", 3, 8, 10, COMPOSTO),
            e("remada-baixa-triangulo", "Remada baixa com triângulo", 3, 10, 12, COMPOSTO),
            e("rosca-banco-inclinado", "Rosca no banco inclinado", 3, 10, 12, ISOLADOR),
            e("rosca-martelo", "Rosca martelo", 3, 10, 12, ISOLADOR),
        )),
        Treino("D", listOf(
            e("desenvolvimento-maquina", "Desenvolvimento na máquina", 4, 8, 10, COMPOSTO),
            e("elevacao-lateral", "Elevação lateral", 4, 12, 15, ISOLADOR),
            e("crucifixo-invertido", "Crucifixo invertido", 3, 12, 15, ISOLADOR),
            e("elevacao-quadril", "Elevação de quadril", 3, 8, 12, COMPOSTO),
            e("adutora", "Cadeira adutora", 3, 12, 15, ISOLADOR),
            e("panturrilha-sentado", "Panturrilha sentado", 3, 15, 20, ISOLADOR),
            e("extensao-lombar", "Extensão lombar sem carga", 2, 10, 10, ISOLADOR),
            e("abdominal-maquina", "Abdominal na máquina", 3, 15, 15, ABDOMEN),
            e("pallof-press", "Pallof press", 3, 10, 10, ABDOMEN, lado = true),
        )),
    )

    fun cardioDoTreino(letra: String): String? = when (letra) {
        "A", "C" -> "Corrida leve"
        "D" -> "Só caminhada"
        else -> null
    }
}
