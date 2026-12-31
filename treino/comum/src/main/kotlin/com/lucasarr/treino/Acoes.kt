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

    /** Corrige carga e repetições de uma série já registrada. */
    fun corrigirSerie(serie: Serie, cargaKg: Double, reps: Int) = repo.mudar { d ->
        d.copy(series = d.series.map { if (it.id == serie.id) it.copy(cargaKg = cargaKg, reps = reps, atualizadoEm = agora()) else it })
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
    fun novoExercicio(g: Guia) = Exercicio(
        g.id, g.nome, 3, if (g.emSegundos) 30 else 10, if (g.emSegundos) 30 else 12,
        if (g.musculo == "Abdômen") 60 else 75, g.emSegundos, g.porLado,
    )

    /** Coloca outro exercício no lugar, mantendo séries e descanso. */
    fun trocado(atual: Exercicio, g: Guia): Exercicio {
        val base = atual.copy(id = g.id, nome = g.nome, nota = "", cargaInicial = 0.0, porLado = g.porLado)
        if (g.emSegundos == atual.emSegundos) return base
        val padrao = novoExercicio(g)
        return base.copy(emSegundos = g.emSegundos, repsMin = padrao.repsMin, repsMax = padrao.repsMax)
    }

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
        d.copy(treinos = d.treinos.map { if (it.letra == letra) it.copy(exercicios = exercicios, atualizadoEm = agora()) else it })
    }

    fun renomearTreino(letra: String, nome: String) = repo.mudar { d ->
        d.copy(treinos = d.treinos.map { if (it.letra == letra) it.copy(nome = nome.trim(), atualizadoEm = agora()) else it })
    }

    fun removerTreino(letra: String) = repo.mudar { d ->
        d.copy(treinos = d.treinos.map { if (it.letra == letra) it.copy(removido = true, atualizadoEm = agora()) else it })
    }

    /** Troca os treinos pelos que vieram em texto; os que não vieram continuam como estão. */
    fun aplicarTreinos(novos: List<Treino>) = repo.mudar { d ->
        val letras = novos.map { it.letra }.toSet()
        val prontos = novos.map { it.copy(atualizadoEm = agora()) }
        d.copy(treinos = (d.treinos.filterNot { it.letra in letras } + prontos).sortedBy { it.letra })
    }

    /** Acrescenta um treino vazio na primeira letra livre. */
    fun novoTreino(nome: String) = repo.mudar { d ->
        val letra = Professor.LETRAS_POSSIVEIS.firstOrNull { l -> d.fichas.none { it.letra == l } } ?: return@mudar d
        val novo = Treino(letra, emptyList(), agora(), nome.trim().ifBlank { "Treino $letra" })
        d.copy(treinos = (d.treinos.filterNot { it.letra == letra } + novo).sortedBy { it.letra })
    }

    /** Troca o programa inteiro. O histórico não muda. */
    fun usarPrograma(novos: List<Treino>) = repo.mudar { d ->
        val quando = agora()
        val letras = novos.map { it.letra }.toSet()
        val tirados = d.treinos.filterNot { it.letra in letras }.map { it.copy(removido = true, atualizadoEm = quando) }
        d.copy(treinos = (novos.map { it.copy(atualizadoEm = quando, removido = false) } + tirados).sortedBy { it.letra })
    }

    fun ajustar(transformar: (Ajustes) -> Ajustes) = repo.mudar { d ->
        d.copy(ajustes = transformar(d.ajustes).copy(atualizadoEm = agora()))
    }

    fun registrarCardio(
        tipo: String,
        minutos: Int,
        km: Double?,
        kcal: Int? = null,
        fcMedia: Int? = null,
        segundos: Int = 0,
        rota: String = "",
        parciais: List<Int> = emptyList(),
    ) = repo.mudar { d ->
        d.copy(cardios = d.cardios + Cardio(novoId(), tipo, minutos, km, agora(), kcal = kcal, fcMedia = fcMedia, segundos = segundos, rota = rota, parciais = parciais))
    }

    fun apagarCardio(id: String) = repo.mudar { d ->
        d.copy(cardios = d.cardios.map { if (it.id == id) it.copy(apagado = true, atualizadoEm = agora()) else it })
    }

    fun guardarVideo(id: String, video: OpcoesVideo) = repo.mudar { d ->
        val nota = d.registros.firstOrNull { it.id == id } ?: Registro(id)
        d.copy(registros = d.registros.filter { it.id != id } + nota.copy(video = video, atualizadoEm = agora()))
    }

    fun anotar(id: String, texto: String, local: String, arte: Int = -1, montagem: Montagem? = null) = repo.mudar { d ->
        d.copy(registros = d.registros.filter { it.id != id } + Registro(id, texto.trim(), local.trim(), agora(), arte, montagem, d.registros.firstOrNull { it.id == id }?.video))
    }

    fun registrarPeso(kg: Double) = repo.mudar { d -> d.copy(pesos = d.pesos + Peso(novoId(), kg, agora())) }

    /** Traz o que veio de fora; o que já existe (mesmo apagado) fica como está. */
    fun importar(cardios: List<Cardio>, pesos: List<Peso>) = repo.mudar { d ->
        val novosCardios = cardios.filter { c -> d.cardios.none { it.id == c.id } }
        val novosPesos = pesos.filter { p -> d.pesos.none { it.id == p.id } }
        if (novosCardios.isEmpty() && novosPesos.isEmpty()) d
        else d.copy(cardios = d.cardios + novosCardios, pesos = d.pesos + novosPesos)
    }

    fun apagarPeso(id: String) = repo.mudar { d ->
        d.copy(pesos = d.pesos.map { if (it.id == id) it.copy(apagado = true, atualizadoEm = agora()) else it })
    }
}
