package com.lucasarr.treino

/** A versão publicada se chama "App de treino 1.0.N"; N é o número que só cresce. */
object Versao {
    fun numeroDe(titulo: String): Int? = Regex("""1\.0\.(\d+)""").find(titulo)?.groupValues?.get(1)?.toIntOrNull()

    /** A publicada, só se for mais nova que a instalada. */
    fun nova(titulo: String, instalada: Int): Int? = numeroDe(titulo)?.takeIf { it > instalada }
}
