package com.lucasarr.treino

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

fun agora() = System.currentTimeMillis()
fun novoId() = UUID.randomUUID().toString()
fun hoje(): Long = LocalDate.now().toEpochDay()
fun diaDe(millis: Long): Long = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
private val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val formatoCurto = DateTimeFormatter.ofPattern("dd/MM")
fun data(dia: Long): String = LocalDate.ofEpochDay(dia).format(formatoData)
fun dataCurta(dia: Long): String = LocalDate.ofEpochDay(dia).format(formatoCurto)
fun numero(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString().replace('.', ',')
fun lerNumero(t: String): Double? = t.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0 && it < 10000 }

object Acoes {
    private val repo = Repositorio

    fun iniciar(letra: String) = repo.mudar { d ->
        if (Regras.sessaoAberta(d) != null) d
        else d.copy(sessoes = d.sessoes + Sessao(novoId(), letra, agora()))
    }

    fun gravarSerie(sessaoId: String, ex: Exercicio, numero: Int, cargaKg: Double, reps: Int) = repo.mudar { d ->
        val antiga = d.series.firstOrNull { it.sessaoId == sessaoId && it.exercicioId == ex.id && it.numero == numero }
        val feitaEm = antiga?.takeIf { !it.apagada }?.feitaEm ?: agora()
        val nova = Serie(sessaoId, ex.id, numero, ex.nome, cargaKg, reps, feitaEm, agora())
        d.copy(series = d.series.filterNot { it.id == nova.id } + nova)
    }

    fun desfazerSerie(serie: Serie) = repo.mudar { d ->
        d.copy(series = d.series.map { if (it.id == serie.id) it.copy(apagada = true, atualizadoEm = agora()) else it })
    }

    /** Encerra o treino. Sem nenhuma série, ele é descartado e não conta na sequência. */
    fun encerrar(sessao: Sessao) = repo.mudar { d ->
        val vazia = Regras.seriesDaSessao(d, sessao.id).isEmpty()
        d.copy(sessoes = d.sessoes.map {
            if (it.id != sessao.id) it
            else if (vazia) it.copy(apagada = true, atualizadoEm = agora())
            else it.copy(fim = agora(), atualizadoEm = agora())
        })
    }

    /** Guarda os batimentos e as calorias medidos pelo relógio. */
    fun medidas(sessaoId: String, kcal: Int?, fcMedia: Int?, fcMax: Int?) = repo.mudar { d ->
        d.copy(sessoes = d.sessoes.map {
            if (it.id != sessaoId) it
            else it.copy(kcal = kcal ?: it.kcal, fcMedia = fcMedia ?: it.fcMedia, fcMax = fcMax ?: it.fcMax, atualizadoEm = agora())
        })
    }

    fun dores(sessaoId: String, dores: Map<String, Int>) = repo.mudar { d ->
        d.copy(sessoes = d.sessoes.map { if (it.id == sessaoId) it.copy(dores = dores.filterValues { v -> v > 0 }, atualizadoEm = agora()) else it })
    }

    /** Exercício do catálogo com os valores padrão. */
    fun novoExercicio(g: Guia) = Exercicio(g.id, g.nome, 3, 10, 12, 75)

    fun adicionarSerie(sessaoId: String, exercicioId: String) = repo.mudar { d ->
        d.copy(sessoes = d.sessoes.map {
            if (it.id != sessaoId) it
            else it.copy(extras = it.extras + (exercicioId to (it.extras[exercicioId] ?: 0) + 1), atualizadoEm = agora())
        })
    }

    fun apagarSessao(id: String) = repo.mudar { d ->
        d.copy(
            sessoes = d.sessoes.map { if (it.id == id) it.copy(apagada = true, atualizadoEm = agora()) else it },
            series = d.series.map { if (it.sessaoId == id) it.copy(apagada = true, atualizadoEm = agora()) else it },
        )
    }

    fun salvarTreino(letra: String, exercicios: List<Exercicio>) = repo.mudar { d ->
        d.copy(treinos = d.treinos.map { if (it.letra == letra) Treino(letra, exercicios, agora()) else it })
    }

    fun ajustar(transformar: (Ajustes) -> Ajustes) = repo.mudar { d ->
        d.copy(ajustes = transformar(d.ajustes).copy(atualizadoEm = agora()))
    }

    fun registrarCardio(tipo: String, minutos: Int, km: Double?) = repo.mudar { d ->
        d.copy(cardios = d.cardios + Cardio(novoId(), tipo, minutos, km, agora()))
    }

    fun apagarCardio(id: String) = repo.mudar { d ->
        d.copy(cardios = d.cardios.map { if (it.id == id) it.copy(apagado = true, atualizadoEm = agora()) else it })
    }

    fun registrarPeso(kg: Double) = repo.mudar { d -> d.copy(pesos = d.pesos + Peso(novoId(), kg, agora())) }

    fun apagarPeso(id: String) = repo.mudar { d ->
        d.copy(pesos = d.pesos.map { if (it.id == id) it.copy(apagado = true, atualizadoEm = agora()) else it })
    }
}
