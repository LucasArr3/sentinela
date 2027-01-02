package com.lucasarr.treino

/**
 * Aquecimento dinâmico antes da musculação: poucos minutos, conforme o que vai ser treinado.
 * É opcional e não entra no volume nem nos recordes.
 */
object Mobilidade {
    data class Movimento(val nome: String, val dose: String, val como: String, val segundos: Int = 40)

    private val geral = Movimento("Bicicleta ou caminhada leve", "3 min", "Ritmo em que dá para conversar.", 180)

    private val pernas = listOf(
        Movimento("Balanço de perna", "10 por perna", "Segure num apoio e balance para a frente e para trás, sem forçar."),
        Movimento("Joelho em direção à parede", "8 por lado", "De frente para a parede, leve o joelho até ela sem tirar o calcanhar do chão."),
        Movimento("Ponte de glúteo", "12 repetições", "Deitado de costas, joelhos dobrados: suba o quadril e aperte o glúteo."),
        Movimento("Agachamento sem peso", "10 repetições", "Desça só até onde for confortável."),
    )
    private val empurrar = listOf(
        Movimento("Círculos com os braços", "10 para cada lado", "Comece pequeno e vá aumentando."),
        Movimento("Deslizar os braços na parede", "10 repetições", "Costas na parede, suba e desça os braços sem arquear a lombar."),
        Movimento("Rotação de ombro para fora", "12 repetições", "Cotovelos junto ao corpo, abra os antebraços. Sem peso ou com elástico."),
        Movimento("Flexão na parede", "10 repetições", "Mãos na parede, corpo reto, movimento lento."),
    )
    private val puxar = listOf(
        Movimento("Gato e vaca", "10 repetições", "Em quatro apoios, arredonde e estenda as costas devagar."),
        Movimento("Abrir o peito deitado de lado", "6 por lado", "Joelhos dobrados, gire o braço de cima para trás e olhe para ele."),
        Movimento("Juntar as escápulas", "12 repetições", "Em pé, puxe os ombros para trás e para baixo, sem subir em direção às orelhas."),
    )

    private val musculosDePerna = setOf("Quadríceps", "Posterior de coxa", "Glúteos", "Adutores", "Panturrilha")
    private val musculosDeEmpurrar = setOf("Peito", "Ombros", "Tríceps")
    private val musculosDePuxar = setOf("Costas", "Bíceps")

    fun para(treino: Treino): List<Movimento> = paraMusculos(treino.exercicios.mapNotNull { Catalogo.guia(it.id)?.musculo })

    /** Vale o que mais aparece no treino; um segundo grupo entra se pesar de verdade. */
    fun paraMusculos(musculos: List<String>): List<Movimento> {
        val grupos = listOf(musculosDePerna to pernas, musculosDeEmpurrar to empurrar, musculosDePuxar to puxar)
            .map { (quais, movimentos) -> musculos.count { it in quais } to movimentos }
            .filter { it.first > 0 }
            .sortedByDescending { it.first }
        if (grupos.isEmpty()) return listOf(geral)
        val principal = grupos.first()
        val segundo = grupos.getOrNull(1)?.takeIf { it.first * 2 >= principal.first }
        val escolhidos = if (segundo == null) principal.second else principal.second.take(3) + segundo.second.take(2)
        return listOf(geral) + escolhidos
    }
}
