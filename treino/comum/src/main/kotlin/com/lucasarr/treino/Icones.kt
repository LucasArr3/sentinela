package com.lucasarr.treino

import com.lucasarr.treino.comum.R

/** O desenho de cada cardio, igual no celular e no relógio. */
fun iconeDe(tipo: String) = when (tipo) {
    Atividades.CORRIDA -> R.drawable.ic_corrida
    Atividades.BICICLETA -> R.drawable.ic_bicicleta
    Atividades.ESTEIRA -> R.drawable.ic_esteira
    Atividades.ELIPTICO -> R.drawable.ic_eliptico
    Atividades.ESCADA -> R.drawable.ic_escada
    Atividades.REMO -> R.drawable.ic_remo
    else -> R.drawable.ic_caminhada
}
