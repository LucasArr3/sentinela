package com.lucasarr.treino

import kotlinx.serialization.Serializable

/** O que a pessoa escolheu para o vídeo do percurso. */
@Serializable
data class OpcoesVideo(
    /** Entre "Nome e data", "Distância", "Tempo", "Ritmo /km", "Calorias" e "BPM médio"; null é tudo. */
    val campos: List<String>? = null,
    val cor: Int = -1,
    /** 1 ruas, 2 claro, 3 escuro. */
    val mapa: Int = 3,
    val inclinado: Boolean = true,
    val frase: String = "Treino feito.",
    /** Quanto cada bloco andou para cima ou para baixo, em fração da altura. */
    val topoY: Float = 0f,
    val numerosY: Float = 0f,
    val fraseY: Float = 0f,
    val tamanho: Float = 1f,
)

/** O que a pessoa arrumou numa imagem. Posições em fração da imagem; 0,5 é o lugar original. */
@Serializable
data class Montagem(
    /** Dados escolhidos; null é o que o estilo já mostra. */
    val campos: List<String>? = null,
    val dadosX: Float = 0.5f,
    val dadosY: Float = 0.5f,
    val dadosTamanho: Float = 1f,
    val frase: String = "",
    val fraseX: Float = 0.5f,
    val fraseY: Float = 0.16f,
    val fraseTamanho: Float = 1f,
    val letra: Int = 0,
    val cor: Int = -1,
    val fotoZoom: Float = 1f,
    val fotoX: Float = 0f,
    val fotoY: Float = 0f,
    /** Quartos de volta. */
    val fotoGiro: Int = 0,
    /** De -0,6 (mais escura) a 0,4 (mais clara). */
    val fotoLuz: Float = 0f,
    /** -1: mapa só quando não há foto; 0: sem mapa; 1 ruas, 2 claro, 3 escuro. */
    val mapa: Int = -1,
) {
    companion object {
        val letras = listOf("Impacto", "Manuscrita", "Moderna")
        val mapas = listOf("Sem mapa", "Ruas", "Claro", "Escuro")
    }
}
