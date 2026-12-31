package com.lucasarr.treino

/** As vozes gravadas que vão dentro do app, mais a do próprio celular. */
object Vozes {
    const val FEMININA = "feminina"
    const val MASCULINA = "masculina"
    const val TREINADOR = "treinador"
    const val CELULAR = "celular"
    val nomes = linkedMapOf(FEMININA to "Feminina", MASCULINA to "Masculina", TREINADOR to "Treinador", CELULAR to "Do celular")
}

/** A versão curta de como fazer e os erros mais comuns de cada exercício. */
data class Dica(val resumo: String, val erros: List<String>)

object Dicas {
    private val todas: Map<String, Dica> = mapOf(
        "supino-inclinado-halteres" to Dica("Banco inclinado: desça até o peito e suba sem bater os pesos.", listOf("Banco inclinado demais, que joga o esforço para o ombro", "Cotovelos abertos na altura dos ombros", "Tirar as costas do banco para subir o peso")),
        "supino-maquina" to Dica("Mãos no meio do peito: empurre e volte devagar.", listOf("Banco mal ajustado, com as mãos na altura do pescoço", "Ombros indo para a frente no fim do movimento", "Deixar o peso cair na volta")),
        "supino-halteres" to Dica("Desça ao lado do peito com controle e empurre para cima.", listOf("Descer rápido e quicar embaixo", "Punhos dobrados para trás", "Tirar os pés do chão")),
        "supino-inclinado-barra" to Dica("Barra na parte alta do peito, subida firme.", listOf("Quicar a barra no peito", "Pegada larga demais", "Levantar o quadril do banco")),
        "crucifixo-inclinado" to Dica("Abra os braços como num abraço, cotovelos quase fixos.", listOf("Descer além do confortável e forçar o ombro", "Dobrar tanto os cotovelos que vira supino", "Peso alto demais para controlar")),
        "crossover" to Dica("Junte as mãos à frente puxando com o peito.", listOf("Balançar o tronco para puxar", "Dobrar e esticar os cotovelos durante o movimento", "Deixar os ombros subirem")),
        "voador" to Dica("Feche os braços à frente e volte devagar.", listOf("Encostar os pesos e relaxar embaixo", "Tirar as costas do apoio", "Abrir além do que o ombro permite")),
        "triceps-testa" to Dica("Só o antebraço se move: desça até perto da testa e estenda.", listOf("Cotovelos abrindo para os lados", "Mexer o ombro junto", "Carga alta perto do rosto sem controle")),
        "triceps-corda" to Dica("Cotovelos colados no corpo, abra a corda embaixo.", listOf("Cotovelos saindo do lado do corpo", "Inclinar o corpo para empurrar com o peso", "Não esticar o braço até o fim")),
        "triceps-frances" to Dica("Braços ao lado da cabeça, desça atrás e estenda.", listOf("Arquear a lombar", "Cotovelos abrindo muito", "Descer pouco, sem alongar o tríceps")),
        "triceps-barra" to Dica("Cotovelos parados, empurre a barra até esticar.", listOf("Usar o ombro e o peso do corpo", "Punhos dobrados", "Voltar rápido, sem controle")),
        "prancha" to Dica("Corpo reto, barriga e glúteos firmes, respirando.", listOf("Quadril caído ou alto demais", "Prender a respiração", "Cabeça pendurada")),
        "dead-bug" to Dica("Estenda braço e perna opostos sem descolar a lombar.", listOf("Lombar saindo do chão", "Fazer rápido demais", "Prender a respiração")),
        "abdominal-bicicleta" to Dica("Cotovelo na direção do joelho oposto, devagar.", listOf("Puxar o pescoço com as mãos", "Pedalar rápido sem girar o tronco", "Lombar saindo do chão")),
        "prancha-lateral" to Dica("Cotovelo sob o ombro e corpo em linha.", listOf("Quadril caindo", "Girar o tronco para o chão", "Cotovelo longe do ombro")),
        "elevacao-pernas" to Dica("Traga os joelhos para o peito enrolando o quadril.", listOf("Balançar para pegar impulso", "Levantar só as pernas, sem mexer o quadril", "Arquear a lombar na descida")),
        "abdominal-maquina" to Dica("Enrole o tronco soltando o ar e volte devagar.", listOf("Puxar com os braços", "Peso alto que faz dar tranco", "Voltar sem controle")),
        "pallof-press" to Dica("Empurre à frente sem deixar o tronco girar.", listOf("Deixar o cabo puxar o tronco", "Carga alta demais", "Ficar muito perto do aparelho")),
        "abdominal-polia" to Dica("Curve a coluna levando os cotovelos aos joelhos.", listOf("Sentar para trás usando o quadril", "Puxar com os braços", "Carga que impede enrolar o tronco")),
        "sentar-levantar-halter" to Dica("Sente no banco com controle e levante sem impulso.", listOf("Joelhos caindo para dentro", "Desabar no banco", "Curvar as costas")),
        "hack-squat" to Dica("Costas no encosto, desça controlando e empurre sem travar os joelhos.", listOf("Tirar as costas do apoio", "Joelhos caindo para dentro", "Travar os joelhos no alto")),
        "leg-press" to Dica("Lombar apoiada, desça até onde der sem soltar o quadril.", listOf("Quadril descolando do banco", "Travar os joelhos com força no alto", "Joelhos caindo para dentro")),
        "agachamento-livre" to Dica("Quadril para trás e para baixo, pés no chão.", listOf("Calcanhar saindo do chão", "Joelhos caindo para dentro", "Curvar as costas")),
        "extensora" to Dica("Estenda as pernas sem tranco e volte devagar.", listOf("Chutar o peso", "Tirar o quadril do banco", "Carga que causa dor no joelho")),
        "stiff" to Dica("Quadril para trás, costas retas, halteres junto das pernas.", listOf("Arredondar as costas", "Dobrar demais os joelhos, virando agachamento", "Afastar os pesos do corpo")),
        "mesa-flexora" to Dica("Leve o calcanhar ao glúteo sem levantar o quadril.", listOf("Quadril saindo do banco", "Usar impulso", "Voltar rápido")),
        "cadeira-flexora" to Dica("Puxe as pernas para baixo e controle a volta.", listOf("Desencostar do banco", "Fazer só metade do movimento", "Deixar o peso voltar sozinho")),
        "panturrilha-em-pe" to Dica("Suba até a ponta dos pés e desça alongando.", listOf("Repetições curtas e rápidas", "Dobrar os joelhos para ajudar", "Quicar embaixo")),
        "panturrilha-sentado" to Dica("Movimento completo, com pausa no alto.", listOf("Quicar o peso", "Amplitude curta", "Ir rápido demais")),
        "panturrilha-leg-press" to Dica("Empurre só com a ponta dos pés, joelhos firmes.", listOf("Travar os joelhos", "Pés escorregando da plataforma", "Amplitude curta")),
        "barra-graviton" to Dica("Puxe o peito para a barra levando os cotovelos para baixo.", listOf("Balançar o corpo", "Não esticar os braços embaixo", "Encolher os ombros")),
        "puxada-alta" to Dica("Puxe até a parte alta do peito, peito aberto.", listOf("Puxar atrás da nuca", "Deitar o tronco para puxar", "Puxar só com os braços")),
        "puxada-triangulo" to Dica("Cotovelos junto do corpo, puxe até o peito.", listOf("Balançar o tronco", "Ombros subindo", "Soltar o peso na volta")),
        "remada-peito-apoiado" to Dica("Peito no banco, puxe os cotovelos para trás.", listOf("Tirar o peito do apoio", "Encolher os ombros", "Puxar só com as mãos")),
        "remada-baixa-triangulo" to Dica("Tronco parado, puxe até o abdômen.", listOf("Jogar o corpo para trás", "Arredondar as costas na volta", "Cotovelos muito abertos")),
        "remada-cavalinho" to Dica("Puxe com as costas apoiadas e volte devagar.", listOf("Usar tranco", "Curvar a coluna", "Amplitude curta")),
        "rosca-banco-inclinado" to Dica("Braços soltos atrás do corpo, suba sem mexer o cotovelo.", listOf("Cotovelos indo para a frente", "Levantar a cabeça e os ombros do banco", "Não esticar embaixo")),
        "rosca-martelo" to Dica("Palmas de frente uma para a outra, sem balanço.", listOf("Balançar o tronco", "Cotovelos saindo do lugar", "Descer rápido")),
        "rosca-scott" to Dica("Braços no apoio, suba e desça com controle.", listOf("Tirar o braço do apoio", "Esticar com tranco embaixo", "Dobrar os punhos")),
        "desenvolvimento-maquina" to Dica("Empurre para cima sem travar os cotovelos.", listOf("Arquear a lombar", "Banco baixo, forçando o ombro", "Ombros subindo até as orelhas")),
        "desenvolvimento-halteres" to Dica("Costas no encosto, suba os pesos sem bater.", listOf("Arquear a lombar", "Descer pouco", "Punhos para trás")),
        "elevacao-lateral" to Dica("Suba até a altura dos ombros, cotovelos levemente dobrados.", listOf("Balançar o corpo", "Subir os ombros junto", "Peso alto demais")),
        "elevacao-lateral-polia" to Dica("Um braço por vez, suba até o ombro com calma.", listOf("Girar o tronco", "Puxar com o punho", "Subir acima do ombro com tranco")),
        "crucifixo-invertido" to Dica("Tronco apoiado ou inclinado, abra os braços para trás.", listOf("Usar impulso", "Encolher o pescoço", "Puxar com as costas em vez do ombro")),
        "voador-invertido" to Dica("Abra os braços até a linha do corpo.", listOf("Banco na altura errada", "Peito saindo do apoio", "Abrir demais, forçando o ombro")),
        "face-pull" to Dica("Puxe a corda na direção do rosto, cotovelos altos.", listOf("Cotovelos caídos", "Jogar o corpo para trás", "Carga que impede abrir as mãos")),
        "elevacao-quadril" to Dica("Suba o quadril até alinhar o tronco, sem arquear.", listOf("Arquear a lombar no alto", "Pés longe ou perto demais", "Descer sem controle")),
        "ponte-gluteo" to Dica("Calcanhares no chão, suba apertando os glúteos.", listOf("Empurrar com a lombar", "Joelhos caindo para dentro", "Não parar no alto")),
        "adutora" to Dica("Feche as pernas devagar e volte com controle.", listOf("Bater os pesos", "Abrir além do confortável", "Inclinar o tronco para ajudar")),
        "adutora-polia" to Dica("Cruze a perna à frente sem girar o quadril.", listOf("Girar o corpo", "Balançar a perna", "Carga alta demais")),
        "extensao-lombar" to Dica("Suba até o corpo ficar em linha, sem passar.", listOf("Subir além da linha do corpo", "Usar impulso", "Mexer o pescoço para puxar")),
    )

    fun de(id: String): Dica? = todas[id]
}
