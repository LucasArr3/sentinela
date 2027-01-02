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
    /** Anotação do usuário, por exemplo a altura do banco. */
    val nota: String = "",
    /** Carga que aparece preenchida antes do primeiro registro. */
    val cargaInicial: Double = 0.0,
    /** Bi-set: feito junto com o exercício de baixo, sem descanso entre os dois. */
    val conjugado: Boolean = false,
) {
    /** Nome para listas, com o equipamento entre parênteses. */
    val nomeCurto: String get() = Nomes.curto(nome)

    /** Só as repetições, para a coluna da tabela. */
    val repsTexto: String
        get() = (if (repsMin == repsMax) "$repsMin" else "$repsMin–$repsMax") +
            (if (emSegundos) " s" else "") + (if (porLado) "/lado" else "")

    val alvo: String
        get() {
            val faixa = if (repsMin == repsMax) "$repsMin" else "$repsMin–$repsMax"
            return "$series × $faixa" + (if (emSegundos) " s" else "") + (if (porLado) " por lado" else "")
        }
}

object Nomes {
    private val trocas = listOf(
        " na polia com barra" to " (polia)", " com halteres" to " (halteres)", " com halter" to " (halter)",
        " com barra" to " (barra)", " na máquina" to " (máquina)", " na polia" to " (polia)", " na corda" to " (corda)",
        " com triângulo" to " (triângulo)", " no Smith" to " (Smith)", " com joelhos dobrados" to " (joelhos dobrados)",
    )

    fun curto(nome: String): String = trocas.fold(nome) { n, (de, para) -> n.replace(de, para) }
}

@Serializable
data class Treino(
    val letra: String,
    val exercicios: List<Exercicio>,
    val atualizadoEm: Long = 0,
    /** Nome escolhido pela pessoa ou pelo professor; vazio = nome padrão. */
    val nome: String = "",
    /** Treino tirado do programa. Fica marcado para não voltar pela sincronização. */
    val removido: Boolean = false,
) {
    val titulo: String get() = nome.ifBlank { Grupos.nome(letra) }
}

@Serializable
data class Sessao(
    val id: String,
    val letra: String,
    val inicio: Long,
    val fim: Long? = null,
    val atualizadoEm: Long = inicio,
    val apagada: Boolean = false,
    /** Medidos pelo relógio; vazios sem ele. */
    val kcal: Int? = null,
    val fcMedia: Int? = null,
    val fcMax: Int? = null,
    /** Dor sentida no treino, por parte do corpo: 1 leve, 2 forte. */
    val dores: Map<String, Int> = emptyMap(),
    /** Séries a mais pedidas só neste treino, por exercício. */
    val extras: Map<String, Int> = emptyMap(),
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
    /** Medidos pelo relógio; vazios no registro manual. */
    val kcal: Int? = null,
    val fcMedia: Int? = null,
    /** Tempo em movimento, sem as pausas. */
    val segundos: Int = 0,
    /** Caminho do GPS, compactado (ver [Rota]). */
    val rota: String = "",
    /** Segundos gastos em cada quilômetro completo. */
    val parciais: List<Int> = emptyList(),
) {
    val duracaoSegundos: Int get() = if (segundos > 0) segundos else minutos * 60
}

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

/** O jeito do app no celular; a cor é escolhida à parte. */
enum class EstiloVisual(val nome: String) { NEON("Neon"), LIMPO("Limpo"), ENERGIA("Energia") }

/** Cores que o usuário pode escolher: a principal e a do descanso. */
@Serializable
enum class CorTema(val nome: String, val destaque: Long) {
    VERDE("Verde", 0xFFB6F23C),
    AZUL("Azul", 0xFF3D8BFF),
    LARANJA("Laranja", 0xFFFFA24B),
    ROXO("Roxo", 0xFFB79CFF),
    ROSA("Rosa", 0xFFFF86C0),
    AMARELO("Amarelo", 0xFFFFD84D),
    AZUL_FORTE("Azul forte", 0xFF0A5CFF),
}

/** Aparência do celular. */
@Serializable
enum class ModoDeTela(val nome: String) { CLARO("Claro"), ESCURO("Escuro"), AUTOMATICO("Automático") }

/** As barras da academia; o peso de cada uma pode ser ajustado. */
object TiposDeBarra {
    const val RETA = "Reta"
    const val MENOR = "Menor"
    const val W = "W"
    const val SMITH = "Smith"
    const val SEM = "Sem barra"

    val padrao = mapOf(RETA to 20.0, MENOR to 10.0, W to 8.0, SMITH to 15.0)

    /** A barra que o nome do exercício sugere. */
    fun doExercicio(nome: String) = when {
        "smith" in nome.lowercase() -> SMITH
        Regex("\\bw\\b").containsMatchIn(nome.lowercase()) -> W
        else -> RETA
    }
}

/** Os cardios que se gravam com GPS. */
object Atividades {
    const val CORRIDA = "Corrida leve"
    const val CAMINHADA = "Caminhada"
    const val BICICLETA = "Bicicleta"
    /** Dentro da academia: sem GPS. */
    const val ESTEIRA = "Esteira"
    const val ELIPTICO = "Elíptico"
    const val ESCADA = "Escada"
    const val REMO = "Remo"

    /** Tudo o que o relógio grava, na ordem da lista. */
    val TODAS = listOf(CORRIDA, CAMINHADA, ESTEIRA, BICICLETA, ELIPTICO, ESCADA, REMO)

    fun semGps(tipo: String?) = tipo == ESTEIRA || semMedida(tipo)

    /** O relógio não mede distância nem passos nestes: só tempo, batimentos e calorias. */
    fun semMedida(tipo: String?) = tipo == ELIPTICO || tipo == ESCADA || tipo == REMO

    /** Marca ou desmarca um dos três do início; um quarto tira o mais antigo. */
    fun favoritar(atuais: List<String>, tipo: String) = if (tipo in atuais) atuais - tipo else (atuais + tipo).takeLast(3)

    fun rotulo(tipo: String) = if (tipo == CORRIDA) "Corrida" else tipo
}

/** Contas de cor: sobre um fundo escuro o texto vai branco; sobre um claro, preto. */
object Tons {
    fun brilho(argb: Long): Double {
        fun canal(v: Long): Double {
            val c = v / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * canal(argb shr 16 and 0xFF) + 0.7152 * canal(argb shr 8 and 0xFF) + 0.0722 * canal(argb and 0xFF)
    }

    fun textoBranco(argb: Long): Boolean = brilho(argb) < 0.25
}

/** Quando a hora do dia aparece no relógio durante o treino. */
@Serializable
enum class HoraNoRelogio(val nome: String) { DESCANSO("Só no descanso"), SEMPRE("Sempre"), NUNCA("Nunca") }

@Serializable
data class Ajustes(
    val horaNoRelogio: HoraNoRelogio = HoraNoRelogio.SEMPRE,
    /** Altura informada no cadastro, para o IMC. */
    val alturaCm: Int? = null,
    val anoNascimento: Int? = null,
    /** A tela "Sobre você" já foi respondida ou pulada. */
    val perfilFeito: Boolean = false,
    val modeloTela: ModeloTela = ModeloTela.PLANILHA,
    val cor: CorTema = CorTema.VERDE,
    /** Menu no botão ☰ em vez da barra de baixo. */
    /** Data de um plantão (dias desde 1970). Fica só no aparelho. */
    val plantaoDia: Long? = null,
    /** Início das 4 primeiras semanas; vazio = primeiro treino concluído. */
    val inicioPrograma: Long? = null,
    val atualizadoEm: Long = 0,
    val nome: String = "",
    /** Treinos que a pessoa quer fazer por semana. */
    val metaSemanal: Int = 3,
    /** Hora do lembrete diário; vazio = desligado. */
    val lembreteHora: Int? = null,
    val estiloDescanso: EstiloDescanso = EstiloDescanso.ORIGINAL,
    /** Personalização das informações do descanso, por cima do estilo. */
    val tamanhoTexto: TamanhoTexto = TamanhoTexto.NORMAL,
    val corTexto: CorTexto = CorTexto.ESTILO,
    val negritoTexto: NegritoTexto = NegritoTexto.ESTILO,
    val formatoSerie: FormatoSerie = FormatoSerie.ESTILO,
    val mostrarCarga: Boolean = true,
    /** Zonas dos batimentos em cinco cores; desligado, fica escuro, só com a zona atual em vermelho. */
    /** Corrida pelo celular: avisar em voz alta a cada km e pausar sozinho quando parar. */
    val vozNaCorrida: Boolean = true,
    val pausaSozinho: Boolean = true,
    /** Aviso de dias sem treinar e resumo no domingo. */
    val avisos: Boolean = true,
    /** As séries de remo escolhidas da última vez. */
    val remo: Intervalo = Intervalo(),
    /** Os três cardios da primeira tela do relógio. */
    val favoritos: List<String> = listOf(Atividades.CORRIDA, Atividades.CAMINHADA, Atividades.ESTEIRA),
    /** Voz que lê os exercícios: um dos códigos de [Vozes]. */
    val voz: String = Vozes.FEMININA,
    /** Ouvir a execução ao chegar em cada exercício: "nao", "resumido" ou "completo". */
    val zonasColoridas: Boolean = false,
    val modoDeTela: ModoDeTela = ModoDeTela.ESCURO,
    /** Vazio = o relógio usa a mesma cor do app. */
    val estilo: EstiloVisual = EstiloVisual.NEON,
    val corRelogio: Long? = null,
    /** Pesos das barras e anilhas que existem na academia da pessoa. */
    val barras: Map<String, Double> = TiposDeBarra.padrao,
    val anilhas: List<Double> = Anilhas.disponiveis,
    /** Cor escolhida livremente, fora das prontas; vazio = usa [cor]. */
    val corLivre: Long? = null,
) {
    val corPrincipal: Long get() = corLivre ?: cor.destaque
    /** O descanso segue a cor do app. */
    /** Cor do descanso e do cardio no relógio: a escolhida só para ele, ou a do app. */
    val corDoDescanso: Long get() = corRelogio ?: corPrincipal
    fun pesoDaBarra(tipo: String): Double = barras[tipo] ?: TiposDeBarra.padrao[tipo] ?: 0.0
}

/** O que a pessoa anotou sobre um treino ou cardio. O id é o da atividade; a foto fica só no celular. */
@Serializable
data class Registro(
    val id: String,
    val texto: String = "",
    val local: String = "",
    val atualizadoEm: Long = 0,
    /** Arte escolhida para o registro (posição na lista de artes); -1 é sem arte. */
    val arte: Int = -1,
    /** O que foi arrumado nessa arte. */
    val montagem: Montagem? = null,
    val video: OpcoesVideo? = null,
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
    val registros: List<Registro> = emptyList(),
) {
    /** Treinos do programa atual. */
    val fichas: List<Treino> get() = treinos.filter { !it.removido }

    fun tituloDe(letra: String): String = treinos.firstOrNull { it.letra == letra }?.titulo ?: Grupos.nome(letra)
}
