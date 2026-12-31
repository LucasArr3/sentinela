package com.lucasarr.treino

/**
 * Lembra de encerrar o cardio esquecido: há [limite] sem avançar, avisa, e repete a cada [limite].
 * [total] é o que só cresce (metros, ou metros mais passos).
 */
class Inatividade(private val limite: Long = 10 * 60_000L, private val passo: Double = 30.0) {
    private var base = 0.0
    private var avisadoEm = 0L

    /** Quando houve o último avanço: é até aqui que o treino vale. */
    var ultimoAvanco = 0L
        private set

    fun medir(total: Double, quando: Long): Boolean {
        if (ultimoAvanco == 0L || total - base >= passo) {
            base = total
            ultimoAvanco = quando
            avisadoEm = 0L
            return false
        }
        if (quando - maxOf(ultimoAvanco, avisadoEm) < limite) return false
        avisadoEm = quando
        return true
    }
}
