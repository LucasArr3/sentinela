package com.lucasarr.treino

/**
 * Instruções de cada exercício e os equivalentes (mesmo grupo).
 * `desenho` é a pasta das figuras em assets/desenhos (workout-guide, CC BY-SA 4.0).
 */
data class Guia(
    val id: String,
    val grupo: String,
    val nome: String,
    val desenho: String,
    val passos: List<String>,
    val obs: String? = null,
    val musculo: String = "",
    val equipamento: String = "",
    val emSegundos: Boolean = false,
    val porLado: Boolean = false,
)

object Catalogo {
    private fun g(id: String, grupo: String, nome: String, desenho: String, vararg passos: String, obs: String? = null) =
        Guia(id, grupo, nome, desenho, passos.toList(), obs)

    private val curados: List<Guia> = listOf(
        g("supino-inclinado-halteres", "peito", "Supino inclinado com halteres", "incline-dumbbell-press",
            "Banco inclinado, pés firmes no chão e ombros apoiados para trás.",
            "Desça os halteres até a altura do peito, cotovelos um pouco abaixo dos ombros.",
            "Empurre para cima soltando o ar, sem bater os halteres."),
        g("supino-maquina", "peito", "Supino na máquina", "machine-chest-press",
            "Ajuste o banco para as mãos ficarem na linha do meio do peito.",
            "Apoie as costas e mantenha os ombros para trás.",
            "Empurre até quase esticar os braços e volte devagar."),
        g("supino-halteres", "peito", "Supino reto com halteres", "dumbbell-bench-press",
            "Deite no banco com os pés no chão.",
            "Desça os halteres ao lado do peito, controlando.",
            "Empurre para cima até quase esticar os braços."),
        g("supino-inclinado-barra", "peito", "Supino inclinado com barra", "incline-bench-press",
            "Banco inclinado, pés firmes e ombros para trás.",
            "Desça a barra até a parte alta do peito.",
            "Empurre para cima sem bater os cotovelos."),
        g("crucifixo-inclinado", "peito-abertura", "Crucifixo inclinado", "dumbbell-fly",
            "No banco inclinado, braços acima do peito com os cotovelos levemente dobrados.",
            "Abra os braços devagar até sentir o peito alongar, sem forçar o ombro.",
            "Feche como se abraçasse uma árvore.",
            obs = "O desenho mostra o banco reto; faça no banco inclinado."),
        g("crossover", "peito-abertura", "Crossover", "cable-fly",
            "Fique entre as polias, um pé à frente, tronco um pouco inclinado.",
            "Com os cotovelos levemente dobrados, junte as mãos à frente do corpo.",
            "Volte devagar até sentir o peito alongar."),
        g("voador", "peito-abertura", "Voador (peck deck)", "pec-deck",
            "Costas apoiadas e braços na altura do peito.",
            "Feche os braços à frente, apertando o peito.",
            "Abra devagar, sem passar da linha dos ombros."),
        g("triceps-testa", "triceps", "Tríceps testa", "skull-crusher",
            "Deitado, segure a barra com os braços apontados para o teto.",
            "Dobre só os cotovelos, levando a barra perto da testa.",
            "Estenda os braços sem abrir os cotovelos."),
        g("triceps-corda", "triceps", "Tríceps na corda", "rope-tricep-pushdown",
            "De frente para a polia alta, cotovelos colados no corpo.",
            "Estenda os braços para baixo e afaste as pontas da corda.",
            "Volte devagar até os antebraços passarem um pouco da horizontal."),
        g("triceps-frances", "triceps", "Tríceps francês", "overhead-tricep-extension",
            "Braços para cima, cotovelos apontados para o teto.",
            "Desça o peso atrás da cabeça dobrando só os cotovelos.",
            "Estenda os braços sem arquear a lombar."),
        g("triceps-barra", "triceps", "Tríceps na polia com barra", "tricep-pushdown",
            "Cotovelos colados no corpo.",
            "Empurre a barra até esticar os braços.",
            "Volte devagar, sem mover os ombros."),
        g("prancha", "abdomen", "Prancha", "plank",
            "Apoie os antebraços e as pontas dos pés.",
            "Corpo reto da cabeça aos pés, barriga e glúteos firmes.",
            "Respire normalmente. Pare se a lombar começar a ceder."),
        g("dead-bug", "abdomen", "Dead bug", "dead-bug",
            "Deitado, braços para o teto e joelhos dobrados em 90 graus.",
            "Estenda um braço e a perna do lado oposto, sem tirar a lombar do chão.",
            "Volte e troque de lado."),
        g("abdominal-bicicleta", "abdomen", "Abdominal bicicleta", "bicycle-crunch",
            "Deitado, mãos ao lado da cabeça e joelhos dobrados no ar.",
            "Leve o cotovelo em direção ao joelho oposto enquanto estica a outra perna.",
            "Troque de lado devagar, sem puxar o pescoço e sem tirar a lombar do chão."),
        g("prancha-lateral", "abdomen", "Prancha lateral", "side-plank",
            "Deitado de lado, apoie o antebraço com o cotovelo embaixo do ombro.",
            "Levante o quadril até o corpo ficar reto, da cabeça aos pés.",
            "Segure respirando e depois faça do outro lado. Pare se a lombar doer."),
        g("elevacao-pernas", "abdomen", "Elevação de pernas com joelhos dobrados", "reverse-crunch",
            "Deitado de costas, braços ao lado do corpo e joelhos dobrados.",
            "Traga os joelhos em direção ao peito, subindo só um pouco o quadril.",
            "Desça devagar, sem arquear a lombar."),
        g("abdominal-maquina", "abdomen", "Abdominal na máquina", "crunch",
            "Ajuste o banco e segure os apoios.",
            "Dobre o tronco contraindo a barriga, sem puxar com os braços.",
            "Volte devagar.",
            obs = "O desenho mostra o movimento no chão; na máquina o tronco faz o mesmo."),
        g("pallof-press", "abdomen", "Pallof press", "pallof-press",
            "Fique de lado para a polia, pés na largura dos ombros, mãos no peito.",
            "Estique os braços à frente sem deixar o tronco girar.",
            "Segure um instante e volte."),
        g("abdominal-polia", "abdomen", "Abdominal na polia", "cable-crunch",
            "Ajoelhe de frente para a polia alta, corda ao lado da cabeça.",
            "Dobre o tronco levando os cotovelos em direção às coxas.",
            "Volte devagar, sem sentar nos calcanhares."),
        g("sentar-levantar-halter", "agachar", "Sentar e levantar com halter", "goblet-squat",
            "Fique à frente do banco segurando o peso.",
            "Leve o quadril para trás e sente devagar, sem despencar.",
            "Levante empurrando o chão, joelhos na direção dos pés.",
            obs = "O desenho mostra o agachamento com halter; sente no banco e levante."),
        g("leg-press", "agachar", "Leg press", "leg-press",
            "Costas e quadril apoiados, pés na largura dos ombros.",
            "Desça só até onde o quadril não sai do banco.",
            "Empurre sem travar os joelhos."),
        g("agachamento-livre", "agachar", "Agachamento sem peso", "bodyweight-squat",
            "Pés na largura dos ombros, tronco firme.",
            "Agache até onde for confortável.",
            "Suba empurrando o chão."),
        g("extensora", "quadriceps", "Cadeira extensora", "leg-extension",
            "Alinhe o joelho ao eixo da máquina, rolo acima dos pés.",
            "Estenda as pernas sem dar tranco.",
            "Desça devagar."),
        g("stiff", "posterior", "Stiff leve", "dumbbell-romanian-deadlift",
            "Em pé, joelhos levemente dobrados, pesos perto das pernas.",
            "Leve o quadril para trás mantendo as costas retas.",
            "Desça só até sentir a parte de trás da coxa e suba apertando o glúteo."),
        g("mesa-flexora", "posterior", "Mesa flexora", "lying-leg-curl",
            "Deitado, joelhos alinhados ao eixo, rolo acima dos calcanhares.",
            "Dobre os joelhos sem levantar o quadril.",
            "Volte devagar."),
        g("cadeira-flexora", "posterior", "Cadeira flexora", "seated-leg-curl",
            "Sentado, trave as coxas com o apoio.",
            "Puxe os calcanhares para baixo e para trás.",
            "Volte devagar."),
        g("panturrilha-em-pe", "panturrilha", "Panturrilha em pé", "standing-calf-raise",
            "Ponta dos pés no degrau, calcanhares livres.",
            "Suba o máximo possível e segure um instante.",
            "Desça devagar até alongar."),
        g("panturrilha-sentado", "panturrilha", "Panturrilha sentado", "seated-calf-raise",
            "Ponta dos pés no apoio e coxas sob o suporte.",
            "Suba os calcanhares, segure e desça devagar."),
        g("panturrilha-leg-press", "panturrilha", "Panturrilha no leg press", "leg-press-calf-raise",
            "Só a ponta dos pés na base da plataforma.",
            "Empurre com os pés e volte devagar, sem soltar a trava."),
        g("barra-graviton", "costas-puxar", "Barra fixa no graviton", "assisted-pull-up",
            "Apoie os joelhos na plataforma e escolha a ajuda no peso.",
            "Puxe levando os cotovelos para baixo até o queixo passar a barra.",
            "Desça devagar até quase esticar os braços."),
        g("puxada-alta", "costas-puxar", "Puxada alta", "lat-pulldown",
            "Trave as coxas no apoio e segure a barra aberta.",
            "Puxe até a parte alta do peito, cotovelos para baixo.",
            "Volte devagar, sem jogar o tronco."),
        g("puxada-triangulo", "costas-puxar", "Puxada com triângulo", "close-grip-lat-pulldown",
            "Segure o triângulo, peito aberto.",
            "Puxe até o peito e volte devagar."),
        g("remada-peito-apoiado", "costas-remar", "Remada com peito apoiado", "chest-supported-row",
            "Deite de bruços no banco inclinado, halteres pendurados.",
            "Puxe os cotovelos para trás, juntando as escápulas.",
            "Desça devagar."),
        g("remada-baixa-triangulo", "costas-remar", "Remada baixa com triângulo", "seated-row",
            "Sentado, joelhos levemente dobrados e costas retas.",
            "Puxe o triângulo até a barriga, sem balançar o tronco.",
            "Volte devagar."),
        g("remada-cavalinho", "costas-remar", "Remada cavalinho com apoio", "t-bar-row",
            "Peito apoiado, pegada firme.",
            "Puxe os cotovelos para trás e desça devagar."),
        g("rosca-banco-inclinado", "biceps", "Rosca no banco inclinado", "incline-dumbbell-curl",
            "Sentado no banco inclinado, braços pendurados.",
            "Dobre os cotovelos sem levá-los à frente.",
            "Desça devagar até esticar."),
        g("rosca-martelo", "biceps", "Rosca martelo", "hammer-curl",
            "Em pé, palmas viradas uma para a outra.",
            "Suba sem balançar o corpo e desça devagar."),
        g("rosca-scott", "biceps", "Rosca Scott", "preacher-curl",
            "Braços apoiados no banco Scott.",
            "Dobre os braços e desça devagar, sem travar o cotovelo."),
        g("desenvolvimento-maquina", "ombro-empurrar", "Desenvolvimento na máquina", "machine-shoulder-press",
            "Ajuste o banco para as pegadas ficarem na altura dos ombros.",
            "Empurre para cima sem arquear a lombar.",
            "Desça devagar."),
        g("desenvolvimento-halteres", "ombro-empurrar", "Desenvolvimento com halteres sentado", "seated-dumbbell-press",
            "Sentado com as costas apoiadas, halteres na altura das orelhas.",
            "Empurre para cima sem arquear a lombar e desça devagar."),
        g("elevacao-lateral", "ombro-lateral", "Elevação lateral", "lateral-raise",
            "Em pé, cotovelos levemente dobrados.",
            "Suba os braços pelos lados até a altura dos ombros.",
            "Desça devagar, sem balançar."),
        g("elevacao-lateral-polia", "ombro-lateral", "Elevação lateral na polia", "cable-lateral-raise",
            "Puxe os cabos cruzados, cotovelos levemente dobrados.",
            "Suba até a altura dos ombros e desça devagar."),
        g("crucifixo-invertido", "ombro-posterior", "Crucifixo invertido", "rear-delt-fly",
            "Peito apoiado ou tronco inclinado, costas retas.",
            "Abra os braços para os lados, apertando a parte de trás dos ombros.",
            "Volte devagar."),
        g("voador-invertido", "ombro-posterior", "Voador invertido", "reverse-pec-deck",
            "De frente para o encosto, braços à frente.",
            "Abra os braços para trás e volte devagar."),
        g("face-pull", "ombro-posterior", "Face pull", "face-pull",
            "Corda na altura do rosto.",
            "Puxe em direção à testa, cotovelos altos, e volte devagar."),
        g("elevacao-quadril", "gluteo", "Elevação pélvica", "hip-thrust",
            "Parte alta das costas no banco, barra sobre o quadril com proteção.",
            "Suba o quadril apertando o glúteo, sem arquear a lombar.",
            "Desça devagar."),
        g("ponte-gluteo", "gluteo", "Ponte de glúteo no chão", "glute-bridge",
            "Deitado, joelhos dobrados e pés no chão.",
            "Suba o quadril até alinhar com o tronco e desça devagar."),
        g("adutora", "adutor", "Cadeira adutora", "hip-adduction-machine",
            "Sentado, apoios na parte de dentro das pernas.",
            "Feche as pernas e volte devagar."),
        g("adutora-polia", "adutor", "Adução na polia", "cable-standing-hip-adduction",
            "Tornozeleira presa à polia baixa, segure em um apoio.",
            "Leve a perna para dentro e volte devagar."),
        g("extensao-lombar", "lombar", "Extensão lombar sem carga", "back-extension",
            "Quadril no apoio e pés travados.",
            "Desça o tronco devagar com as costas retas.",
            "Suba só até alinhar com as pernas, sem passar."),
    )

    private val emTempo = setOf("prancha", "prancha-lateral")
    private val dosDoisLados = setOf("dead-bug", "prancha-lateral")

    /** Primeiro os exercícios com instruções detalhadas, depois o resto da biblioteca. */
    val todos: List<Guia> by lazy {
        curados.map {
            it.copy(
                musculo = Estatisticas.musculoDoGrupo(it.grupo),
                equipamento = Biblioteca.equipamento[it.desenho] ?: "Outro",
                emSegundos = it.id in emTempo,
                porLado = it.id in dosDoisLados,
            )
        } + Biblioteca.todos
    }

    /** Músculos na ordem em que aparecem nos filtros. */
    val musculos = listOf(
        "Peito", "Costas", "Ombros", "Bíceps", "Tríceps", "Abdômen", "Quadríceps", "Posterior de coxa", "Glúteos",
        "Adutores", "Panturrilha", "Lombar", "Antebraço", "Corpo todo", "Alongamento",
    )

    private val apelidos = mapOf(
        "abs" to "abdomen", "abdominal" to "abdomen", "abdominais" to "abdomen", "barriga" to "abdomen",
        "perna" to "pernas", "braco" to "bracos", "gluteo" to "gluteos", "bumbum" to "gluteos",
    )

    private val pernas = setOf("Quadríceps", "Posterior de coxa", "Glúteos", "Adutores", "Panturrilha")
    private val bracos = setOf("Bíceps", "Tríceps", "Antebraço")

    fun semAcento(t: String): String =
        java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

    /** Busca por nome, músculo ou aparelho, sem ligar para acentos. "abs" acha os abdominais. */
    fun buscar(texto: String, musculo: String? = null): List<Guia> {
        val palavras = semAcento(texto).split(' ').filter { it.isNotBlank() }.map { apelidos[it] ?: it }
        return todos.filter { g ->
            if (musculo != null && g.musculo != musculo) return@filter false
            val onde = semAcento("${g.nome} ${g.musculo} ${g.equipamento}") +
                (if (g.musculo in pernas) " pernas" else "") + (if (g.musculo in bracos) " bracos" else "")
            palavras.all { it in onde }
        }.sortedBy { semAcento(it.nome) }
    }

    private val porId by lazy { todos.associateBy { it.id } }

    fun guia(id: String): Guia? = porId[id]

    fun equivalentes(id: String): List<Guia> {
        val g = porId[id] ?: return emptyList()
        return todos.filter { it.id != id && (it.grupo == g.grupo || (g.grupo.startsWith("lib:") && it.musculo == g.musculo)) }
    }
}
