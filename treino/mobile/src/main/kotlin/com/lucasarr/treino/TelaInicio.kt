package com.lucasarr.treino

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
    if (Escala.ehPlantao(hoje(), plantao)) return "Hoje é plantão"
    return "Hoje é folga • plantão em ${data(Escala.proximoPlantao(hoje(), plantao))}"
}

@Composable
fun TelaInicio(irParaTreino: () -> Unit, irParaProgresso: () -> Unit) {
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

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        item {
            Row(Modifier.padding(top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(52)
                Column(Modifier.padding(start = 12.dp)) {
                    Text(if (d.ajustes.nome.isBlank()) "Olá" else "Olá, ${d.ajustes.nome}", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Suave(hojeEmTexto(d))
                }
            }
            Cartao(Modifier.border(2.dp, Cores.destaque, RoundedCornerShape(18.dp))) {
                Suave(if (aberta != null) "Treino em andamento" else "Próximo treino")
                Text(treino.titulo, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Suave("Treino $letra • ${treino.exercicios.size} exercícios • cerca de ${Grupos.minutos(treino)} min")
                if (aberta == null && treino.exercicios.isEmpty()) BotaoGrande("Adicionar exercícios") { irParaTreino() }
                else BotaoGrande(if (aberta != null) "Continuar" else "Iniciar") {
                    if (aberta == null) {
                        Acoes.iniciar(letra)
                        Sync.abrirNoOutro(context)
                    }
                    irParaTreino()
                }
                AvisoSemanas(d)
            }
            Secao("Iniciar cardio")
            AtalhosCardio()
            Secao("Meta da semana")
            Text("$naSemana de $meta treinos", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (naSemana.toFloat() / meta).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp), color = Cores.destaque, trackColor = Cores.cartao,
            )
            if (seguidas > 0) Suave("🔥 $seguidas ${if (seguidas == 1) "semana" else "semanas"} seguidas", Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Quadro("${series.size}", "séries", Modifier.weight(1f))
                Quadro("${series.sumOf { it.cargaKg * it.reps }.toInt()}", "kg levantados", Modifier.weight(1f))
            }
            Secao("Últimos treinos")
            if (feitos.isEmpty()) Suave("Seu primeiro treino aparece aqui.")
        }
        items(feitos.take(3), key = { it.id }) { s ->
            Linha(d.tituloDe(s.letra), "${dataCurta(diaDe(s.inicio))} • ${((s.fim ?: s.inicio) - s.inicio) / 60000} min", irParaProgresso)
        }
        item {
            Secao("Peso corporal")
            val peso = d.pesos.filter { !it.apagado }.maxByOrNull { it.data }
            Linha(peso?.let { "${numero(it.kg)} kg" } ?: "Sem registro", "›", irParaProgresso)
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun Quadro(valor: String, rotulo: String, modifier: Modifier) {
    Column(modifier.background(Cores.cartao, RoundedCornerShape(14.dp)).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Suave(rotulo)
    }
}

@Composable
fun Secao(nome: String) = Suave(nome, Modifier.padding(top = 24.dp, bottom = 8.dp))

@Composable
fun Linha(nome: String, valor: String, aoTocar: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(nome, Modifier.weight(1f))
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
    var aberto by rememberSaveable { mutableStateOf<String?>(null) }
    var editar by rememberSaveable { mutableStateOf<String?>(null) }
    editar?.let {
        TelaFicha(it) { editar = null }
        return
    }
    val feitos = concluidos(d)
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Titulo("Treinos")
        }
        items(d.fichas, key = { it.letra }) { t ->
            val expandido = aberto == t.letra
            val ultimo = feitos.firstOrNull { it.letra == t.letra }
            Cartao(if (t.letra == proxima) Modifier.border(2.dp, Cores.destaque, RoundedCornerShape(18.dp)) else Modifier) {
                Row(Modifier.fillMaxWidth().clickable { aberto = if (expandido) null else t.letra }, verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).background(if (t.letra == proxima) Cores.destaque else Cores.botao, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text(t.letra, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = if (t.letra == proxima) Cores.sobre else androidx.compose.ui.graphics.Color.White) }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(t.titulo, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        val quando = ultimo?.let { "feito em ${dataCurta(diaDe(it.inicio))}" } ?: "ainda não feito"
                        Suave("${t.exercicios.size} exercícios • ${Grupos.minutos(t)} min • $quando")
                    }
                    Suave(if (expandido) "▲" else "▼")
                }
                if (expandido) {
                    t.exercicios.forEach { ex ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ex.nome, Modifier.weight(1f))
                            Suave(ex.alvo)
                        }
                    }
                    if (t.exercicios.isNotEmpty()) BotaoGrande("Iniciar") {
                        Acoes.iniciar(t.letra)
                        Sync.abrirNoOutro(context)
                    }
                    TextButton(onClick = { editar = t.letra }, modifier = Modifier.fillMaxWidth()) { Text("Editar ficha", color = Cores.suave) }
                }
            }
        }
        item {
            BotaoMenor("Montar outro programa", Modifier.fillMaxWidth()) { montar = true }
            Spacer(Modifier.height(10.dp))
        }
    }
}
