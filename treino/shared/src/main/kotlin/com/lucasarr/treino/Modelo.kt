package com.lucasarr.treino

import kotlinx.serialization.Serializable

val LETRAS = listOf("A", "B", "C", "D")

@Serializable
data class Exercicio(
    val id: String,
    val nome: String,
    val series: Int,
    val repsMin: Int,
    val repsMax: Int,
    val descansoSeg: Int,
    val emSegundos: Boolean = false,
    val porLado: Boolean = false,
) {
    val alvo: String
        get() {
            val faixa = if (repsMin == repsMax) "$repsMin" else "$repsMin–$repsMax"
            return "$series × $faixa" + (if (emSegundos) " s" else "") + (if (porLado) " por lado" else "")
        }
}

@Serializable
data class Treino(val letra: String, val exercicios: List<Exercicio>, val atualizadoEm: Long = 0)

@Serializable
data class Sessao(
    val id: String,
    val letra: String,
    val inicio: Long,
    val fim: Long? = null,
    val atualizadoEm: Long = inicio,
    val apagada: Boolean = false,
)

/** O id é fixo por sessão, exercício e série: celular e relógio nunca duplicam a mesma série. */
@Serializable
data class Serie(
    val sessaoId: String,
    val exercicioId: String,
    val numero: Int,
    val nomeExercicio: String,
    val cargaKg: Double,
    val reps: Int,
    val feitaEm: Long,
    val atualizadoEm: Long = feitaEm,
    val apagada: Boolean = false,
) {
    val id: String get() = "$sessaoId:$exercicioId:$numero"
}

@Serializable
data class Cardio(
    val id: String,
    val tipo: String,
    val minutos: Int,
    val km: Double? = null,
    val data: Long,
    val atualizadoEm: Long = data,
    val apagado: Boolean = false,
)

@Serializable
data class Peso(
    val id: String,
    val kg: Double,
    val data: Long,
    val atualizadoEm: Long = data,
    val apagado: Boolean = false,
)

@Serializable
enum class ModeloTela { FOCO, PLANILHA }

@Serializable
data class Ajustes(
    val modeloTela: ModeloTela = ModeloTela.FOCO,
    /** Data de um plantão (dias desde 1970). Fica só no aparelho. */
    val plantaoDia: Long? = null,
    /** Início das 4 primeiras semanas; vazio = primeiro treino concluído. */
    val inicioPrograma: Long? = null,
    val atualizadoEm: Long = 0,
)

@Serializable
data class Dados(
    val versao: Int = 1,
    val treinos: List<Treino> = Ficha.inicial,
    val sessoes: List<Sessao> = emptyList(),
    val series: List<Serie> = emptyList(),
    val cardios: List<Cardio> = emptyList(),
    val pesos: List<Peso> = emptyList(),
    val ajustes: Ajustes = Ajustes(),
)
