package com.lucasarr.treino

import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun concluidos(d: Dados) = d.sessoes.filter { !it.apagada && it.fim != null }.sortedByDescending { it.inicio }

private fun hojeEmTexto(d: Dados): String {
    val plantao = d.ajustes.plantaoDia
        ?: return LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("pt", "BR")))
    val dia = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d 'de' MMM", Locale("pt", "BR")))
    return if (Escala.ehPlantao(hoje(), plantao)) "$dia • plantão" else "$dia • folga"
}

@Composable
fun TelaInicio(irParaTreino: () -> Unit, irParaProgresso: () -> Unit, verRelogio: () -> Unit) {
    val d = Repositorio.dados
    val context = LocalContext.current
    val aberta = Regras.sessaoAberta(d)
    val letra = aberta?.letra ?: Regras.proxima(d)
    val treino = d.treinos.firstOrNull { it.letra == letra } ?: return
    val feitos = concluidos(d)
    val dias = feitos.map { diaDe(it.inicio) }
    val meta = d.ajustes.metaSemanal
    val naSemana = Meta.naSemana(dias, hoje())
    val seguidas = Meta.sequencia(dias, hoje(), meta)
    val ids = feitos.filter { Meta.semana(diaDe(it.inicio)) == Meta.semana(hoje()) }.map { it.id }.toSet()
    val series = d.series.filter { !it.apagada && it.numero > 0 && it.sessaoId in ids }
    val cardios = d.cardios.filter { !it.apagado && Meta.semana(diaDe(it.data)) == Meta.semana(hoje()) }
    val km = cardios.sumOf { it.km ?: 0.0 }
    // Musculação e o resto contam juntos.
    val atividades = ids.size + cardios.size
    val minutos = feitos.filter { it.id in ids }.sumOf { ((it.fim!! - it.inicio) / 60_000).toInt() } + cardios.sumOf { it.minutos }
    val ultimos = Panorama.ultimos(d, hoje(), ::diaDe)
    val parados = Panorama.parados(d, hoje(), ::diaDe)
    val recordes = Panorama.recordes(d, hoje(), ::diaDe)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.padding(top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(hojeEmTexto(d).replaceFirstChar { it.uppercase() }, color = Cores.suave, fontSize = 13.sp)
                Text(if (d.ajustes.nome.isBlank()) "Olá, bom treino" else "Olá, ${d.ajustes.nome}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            Avatar(42)
        }
        androidx.compose.runtime.LaunchedEffect(Unit) { Atualizacao.verificar(context) }
        Atualizacao.nova?.let {
            Cartao {
                Text("Nova versão 1.0.$it", fontWeight = FontWeight.Bold)
                BotaoMenor(if (Atualizacao.baixando) "Baixando… ${Atualizacao.progresso}%" else "Atualizar agora", Modifier.fillMaxWidth()) { Atualizacao.instalar(context) }
            }
        }
        Column(Modifier.fillMaxWidth().heroi().padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val dePlantao = d.ajustes.plantaoDia?.let { Escala.ehPlantao(hoje(), it) } == true
            val quando = if (aberta != null) "em andamento" else if (dePlantao) "plantão hoje" else if (agendaDe(d).first().letra == letra) "hoje" else "próximo"
            Text("TREINO $letra • ${quando.uppercase()}", color = Cores.heroRotulo, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text(treino.titulo, color = Cores.heroTexto, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
            Text("${treino.exercicios.size} exercícios • ${Grupos.minutos(treino)} min", color = Cores.heroSuave, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            if (aberta == null && treino.exercicios.isEmpty()) BotaoGrande("Adicionar exercícios", noHeroi = true) { irParaTreino() }
            else BotaoGrande(if (aberta != null) "Continuar" else "Iniciar", noHeroi = true) {
                if (aberta == null) {
                    Acoes.iniciar(letra)
                    Sync.abrirNoOutro(context)
                }
                irParaTreino()
            }
            Panorama.dicaDoSono(Saude.sonoMinutos)?.let { Text(it, fontSize = 13.sp, color = Cores.heroSuave) }
            AvisoSemanas(d, Cores.heroSuave)
        }
        Sync.cardioRemoto?.let {
            Cartao(Modifier.clickable(onClick = verRelogio)) {
                Text("${Atividades.rotulo(it.tipo)} em andamento no relógio ›", fontWeight = FontWeight.Bold)
            }
        }
        Box(Modifier.padding(top = 6.dp)) { FaixaDaAgenda(d) { irParaTreino() } }
        AtalhosAtividades(irParaTreino)
        Bloco("Esta semana") {
            Cartao(Modifier.clickable(onClick = irParaProgresso)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("$naSemana de $meta treinos", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    if (seguidas > 0) Suave("$seguidas ${if (seguidas == 1) "semana seguida" else "semanas seguidas"}")
                }
                LinearProgressIndicator(
                    progress = { (naSemana.toFloat() / meta).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp), color = Cores.primaria, trackColor = Cores.botao,
                )
                // Três números sempre presentes e do mesmo tamanho; sem nada ainda, uma frase.
                if (atividades == 0) Suave("Nada registrado nesta semana ainda. Bora começar?")
                else {
                    Row(Modifier.fillMaxWidth()) {
                        Quadro("$atividades", if (atividades == 1) "atividade" else "atividades", Modifier.weight(1f))
                        Quadro(if (minutos < 60) "$minutos min" else "${minutos / 60}h${(minutos % 60).toString().padStart(2, '0')}", "em movimento", Modifier.weight(1f))
                        Quadro(numero(Math.round(km * 10) / 10.0), "km", Modifier.weight(1f))
                    }
                    if (series.isNotEmpty()) Suave("Musculação: ${series.size} séries • ${milhar(series.sumOf { it.cargaKg * it.reps })} kg")
                }
                if (dias.isNotEmpty() || km > 0) {
                    HorizontalDivider(color = Cores.botao)
                    val media = ultimos.media?.let { " • sua média: ${numero(Math.round(it * 10) / 10.0)}" }.orEmpty()
                    Suave("Últimos 7 dias: ${ultimos.dias} com treino$media")
                    when (ultimos.carga) {
                        Panorama.Carga.MUITO -> Text("Semana puxada: cuide do descanso.", fontSize = 14.sp, color = Cores.destaque)
                        Panorama.Carga.POUCO -> Text("Abaixo do seu ritmo normal.", fontSize = 14.sp, color = Cores.destaque)
                        Panorama.Carga.NORMAL -> Unit
                    }
                }
                if (parados.isNotEmpty()) Suave("Sem treinar: " + parados.joinToString(" • ") { "${it.first.lowercase()} há ${it.second} dias" })
                recordes.take(3).forEach { Text("Recorde: $it", fontSize = 14.sp) }
            }
        }
        val passos = Saude.passos
        val sono = Saude.sonoMinutos
        if (passos != null || sono != null) Bloco("Hoje") {
            Cartao {
                Row(Modifier.fillMaxWidth()) {
                    Quadro(passos?.toString() ?: "—", "passos", Modifier.weight(1f))
                    Quadro(sono?.let { "${it / 60}h${(it % 60).toString().padStart(2, '0')}" } ?: "—", "de sono", Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** Título pequeno e o conteúdo logo abaixo, sempre com o mesmo espaçamento. */
@Composable
internal fun Bloco(titulo: String, conteudo: @Composable () -> Unit) {
    Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Cores.suave)
        conteudo()
    }
}

@Composable
private fun Quadro(valor: String, rotulo: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(rotulo, color = Cores.suave, fontSize = 12.sp)
    }
}

@Composable
fun Secao(nome: String) = Suave(nome, Modifier.padding(top = 24.dp, bottom = 8.dp))

@Composable
fun Linha(nome: String, valor: String, aoTocar: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(nome, Modifier.weight(1f).padding(end = 12.dp))
        Suave(valor)
    }
    HorizontalDivider(color = Cores.cartao)
}

/** Um cartão por treino; os exercícios só aparecem quando se toca. */
@Composable
fun ListaDeTreinos(d: Dados) {
    val context = LocalContext.current
    val proxima = Regras.proxima(d)
    var montar by rememberSaveable { mutableStateOf(false) }
    if (montar) {
        TelaMontar { montar = false }
        return
    }
    var aberto by rememberSaveable { mutableStateOf<String?>(Regras.proxima(d)) }
    var ver by remember { mutableStateOf<Exercicio?>(null) }
    var mobilidade by remember { mutableStateOf<String?>(null) }
    var editar by rememberSaveable { mutableStateOf<String?>(null) }
    editar?.let {
        TelaFicha(it) { editar = null }
        return
    }
    val feitos = concluidos(d)
    val naSemana = Regras.feitosNaSemana(d.sessoes, hoje(), ::diaDe)
    val agenda = agendaDe(d)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Titulo("Treinos")
        }
        items(d.fichas, key = { it.letra }) { t ->
            val expandido = aberto == t.letra
            val ultimo = feitos.firstOrNull { it.letra == t.letra }
            val concluido = naSemana[t.letra]
            val daVez = t.letra == proxima
            val quando = agenda.firstOrNull { it.letra == t.letra && !it.feito }?.dia
            val corTexto = if (daVez) Cores.heroTexto else Cores.texto
            val corSuave = if (daVez) Cores.heroSuave else Cores.suave
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    Modifier.fillMaxWidth().then(if (daVez) Modifier.heroi(22.dp) else Modifier.vidro(RoundedCornerShape(22.dp)))
                        .clickable { aberto = if (expandido) null else t.letra }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SeloDoTreino(t.letra, destacado = daVez, feito = concluido != null)
                    Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
                        Text(t.titulo, color = corTexto, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                        Text("${t.exercicios.size} exercícios • ${Grupos.minutos(t)} min", color = corSuave, fontSize = 12.sp, maxLines = 1)
                    }
                    Text(
                        when {
                            concluido != null -> "Feito ${dataCurta(diaDe(concluido))}"
                            quando != null -> nomeDoDia(quando)
                            else -> ultimo?.let { dataCurta(diaDe(it.inicio)) }.orEmpty()
                        },
                        color = corSuave, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                    Icon(
                        painterResource(com.lucasarr.treino.comum.R.drawable.ic_seta), if (expandido) "Recolher" else "Mostrar exercícios",
                        Modifier.padding(start = 6.dp).size(20.dp).rotate(if (expandido) 180f else 0f), tint = corSuave,
                    )
                }
                if (expandido) Cartao {
                    if (t.exercicios.isNotEmpty()) {
                        BotaoGrande("Iniciar") {
                            Acoes.iniciar(t.letra)
                            Sync.abrirNoOutro(context)
                        }
                        TabelaExercicios(t.exercicios) { ver = it }
                    }
                    Row(Modifier.fillMaxWidth()) {
                        TextButton(onClick = { mobilidade = t.letra }, modifier = Modifier.weight(1f)) { Text("Mobilidade", color = Cores.suave) }
                        TextButton(onClick = { editar = t.letra }, modifier = Modifier.weight(1f)) { Text("Editar ficha", color = Cores.suave) }
                    }
                }
            }
        }
        item {
            BotaoMenor("Montar outro programa", Modifier.fillMaxWidth()) { montar = true }
            Spacer(Modifier.height(10.dp))
        }
    }
    ver?.let { ex -> Catalogo.guia(ex.id)?.let { DialogoComoFazer(it) { ver = null } } }
    mobilidade?.let { letra -> d.treinos.firstOrNull { it.letra == letra }?.let { FolhaMobilidade(it, { mobilidade = null }) } }
}

private fun nomeDoDia(dia: Long): String = when (dia - hoje()) {
    0L -> "Hoje"
    1L -> "Amanhã"
    else -> listOf("Domingo", "Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado")[Math.floorMod(dia + 4, 7L).toInt()]
}

/** A letra do treino; concluído na semana vira um visto dentro de um anel. */
@Composable
private fun SeloDoTreino(letra: String, destacado: Boolean, feito: Boolean) {
    val fundo = when {
        feito -> Color.Transparent
        !destacado -> Cores.botao
        Cores.energia -> Color.White.copy(alpha = 0.25f)
        else -> Cores.primaria
    }
    val traco = if (destacado && (Cores.energia || Cores.neon && Cores.claro)) Cores.heroTexto else Cores.destaque
    Box(
        Modifier.size(44.dp).background(fundo, CircleShape).then(if (feito) Modifier.border(2.dp, traco, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (feito) Icon(painterResource(com.lucasarr.treino.comum.R.drawable.ic_feito), "Concluído", Modifier.size(24.dp), tint = traco)
        else Text(letra, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = if (!destacado) Cores.texto else if (Cores.energia) Cores.heroTexto else Cores.sobrePrimaria)
    }
}

/** Nome, séries e repetições, cada coisa na sua coluna. A barrinha marca os bi-sets. */
@Composable
fun TabelaExercicios(lista: List<Exercicio>, aoTocar: ((Exercicio) -> Unit)? = null) {
    Column {
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, bottom = 2.dp)) {
            Text("Exercício", Modifier.weight(1f), color = Cores.suave, fontSize = 12.sp)
            Text("Séries", Modifier.width(48.dp), color = Cores.suave, fontSize = 12.sp, textAlign = TextAlign.Center)
            Text("Reps", Modifier.width(72.dp), color = Cores.suave, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
        lista.forEachIndexed { i, ex ->
            val emBiset = ex.conjugado && i < lista.lastIndex || i > 0 && lista[i - 1].conjugado
            HorizontalDivider(color = Cores.botao)
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min).clickable(enabled = aoTocar != null) { aoTocar?.invoke(ex) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(3.dp).fillMaxHeight().padding(vertical = 4.dp).background(if (emBiset) Cores.destaque else Color.Transparent))
                Text(ex.nomeCurto, Modifier.weight(1f).padding(start = 7.dp, top = 7.dp, bottom = 7.dp), fontSize = 14.sp, lineHeight = 17.sp, maxLines = 2)
                Text("${ex.series}", Modifier.width(48.dp), fontSize = 14.sp, textAlign = TextAlign.Center)
                Text(ex.repsTexto, Modifier.width(72.dp), fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}
