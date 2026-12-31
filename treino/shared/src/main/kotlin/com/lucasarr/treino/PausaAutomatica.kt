package com.lucasarr.treino

/** Percebe quando a pessoa parou (semáforo, água) e quando voltou a andar. */
class PausaAutomatica(private val raio: Double = 10.0, private val espera: Long = 12_000) {
    private var base: Rota.Ponto? = null
    private var desde = 0L

    /** Devolve true se está parada: há [espera] sem sair de um círculo de [raio] metros. */
    fun parada(ponto: Rota.Ponto, quando: Long): Boolean {
        val b = base
        if (b == null || Rota.distancia(b, ponto) > raio) {
            base = ponto
            desde = quando
            return false
        }
        return quando - desde >= espera
    }
}
