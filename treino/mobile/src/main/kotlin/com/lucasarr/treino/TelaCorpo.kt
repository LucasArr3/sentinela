package com.lucasarr.treino

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TelaCorpo() {
    val d = Repositorio.dados
    val pesos = d.pesos.filter { !it.apagado }.sortedBy { it.data }
    val cardios = d.cardios.filter { !it.apagado }.sortedByDescending { it.data }
    var peso by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf(Atividades.CORRIDA) }
    var minutos by rememberSaveable { mutableStateOf("") }
    var km by rememberSaveable { mutableStateOf("") }
    var anotar by rememberSaveable { mutableStateOf(false) }
    var aberto by rememberSaveable { mutableStateOf<String?>(null) }
    var apagarPeso by remember { mutableStateOf<String?>(null) }
    var apagarCardio by remember { mutableStateOf<String?>(null) }

    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Titulo("Cardio") }
        item {
            val recentes = cardios.filter { diaDe(it.data) > hoje() - 28 }
            Cartao {
                Suave("Últimas 4 semanas")
                Row(Modifier.fillMaxWidth()) {
                    Dado("${recentes.size}", "atividades", Modifier.weight(1f))
                    Dado(numero(Math.round(recentes.sumOf { it.km ?: 0.0 } * 10) / 10.0), "km", Modifier.weight(1f))
                    Dado("${recentes.sumOf { it.minutos }}", "min", Modifier.weight(1f))
                }
                val atual = Meta.semana(hoje())
                val semanas = (7 downTo 0).map { atras ->
                    val semana = atual - atras
                    (semana * 7 - 4) to cardios.filter { Meta.semana(diaDe(it.data)) == semana }.sumOf { it.km ?: 0.0 }
                }
                if (semanas.any { it.second > 0 }) Barras(semanas.map { it.first to Math.round(it.second * 10) / 10.0 }, "km")
            }
        }
        items(cardios.take(20), key = { it.id }) { c ->
            val expandido = aberto == c.id
            Cartao(Modifier.clickable { aberto = if (expandido) null else c.id }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Atividades.rotulo(c.tipo), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Suave(data(diaDe(c.data)))
                    }
                    c.km?.let { Dado(numero(it), "km", Modifier.width(72.dp)) }
                    Dado(Ritmo.relogio(c.duracaoSegundos), "tempo", Modifier.width(84.dp))
                }
                if (expandido) {
                    val pontos = remember(c.rota) { Rota.decodificar(c.rota) }
                    if (pontos.size > 1) DesenhoDaRota(pontos, Modifier.fillMaxWidth().height(180.dp).padding(14.dp))
                    val dados = listOfNotNull(
                        Ritmo.porKm(c.duracaoSegundos, c.km?.times(1000))?.let { "ritmo $it /km" },
                        c.fcMedia?.let { "♥ média $it" },
                        c.kcal?.let { "$it kcal" },
                    )
                    if (dados.isNotEmpty()) Suave(dados.joinToString(" • "))
                    c.parciais.forEachIndexed { i, s ->
                        Row(Modifier.fillMaxWidth()) {
                            Suave("Km ${i + 1}", Modifier.weight(1f))
                            Text(Ritmo.relogio(s), fontSize = 14.sp)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { apagarCardio = c.id }) { Text("Apagar", color = Cores.suave) }
                        TextButton(onClick = { Postagem.cartaz = Cartaz.de(c) }) { Text("Criar imagem") }
                    }
                }
            }
        }
        item {
            if (!anotar) BotaoMenor("+ Anotar um cardio feito sem o app", Modifier.fillMaxWidth()) { anotar = true }
            else Cartao {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Atividades.CORRIDA, Atividades.CAMINHADA, Atividades.BICICLETA).forEach {
                        FilterChip(selected = tipo == it, onClick = { tipo = it }, label = { Text(Atividades.rotulo(it)) })
                    }
                }
                CampoNumero("Tempo (minutos)", minutos) { minutos = it }
                CampoNumero("Distância em km (opcional)", km) { km = it }
                BotaoGrande("Salvar cardio") {
                    lerNumero(minutos)?.toInt()?.takeIf { it > 0 }?.let {
                        Acoes.registrarCardio(tipo, it, lerNumero(km))
                        minutos = ""
                        km = ""
                        anotar = false
                    }
                }
            }
        }
        item {
            Titulo("Peso corporal")
            Cartao {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoNumero("Peso de hoje (kg)", peso, Modifier.weight(1f)) { peso = it }
                    BotaoMenor("Salvar") { lerNumero(peso)?.takeIf { it > 0 }?.let { Acoes.registrarPeso(it); peso = "" } }
                }
                val altura = d.ajustes.alturaCm
                if (altura != null && pesos.isNotEmpty()) {
                    val imc = pesos.last().kg / (altura / 100.0 * (altura / 100.0))
                    val idade = d.ajustes.anoNascimento?.let { "${java.time.LocalDate.now().year - it} anos • " }.orEmpty()
                    Suave("${idade}Altura $altura cm • IMC ${numero(Math.round(imc * 10) / 10.0)}")
                }
                Grafico(pesos.map { diaDe(it.data) to it.kg }, "kg")
                pesos.asReversed().take(5).forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Suave(data(diaDe(p.data)), Modifier.weight(1f))
                        Text("${numero(p.kg)} kg", fontSize = 14.sp)
                        TextButton(onClick = { apagarPeso = p.id }) { Text("✕", color = Cores.suave) }
                    }
                }
            }
        }
    }
    apagarPeso?.let { id -> Confirmar("Apagar este peso?", "Apagar", { apagarPeso = null }) { Acoes.apagarPeso(id) } }
    apagarCardio?.let { id -> Confirmar("Apagar este cardio?", "Apagar", { apagarCardio = null }) { Acoes.apagarCardio(id) } }
}

@Composable
private fun Dado(valor: String, rotulo: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
        Text(rotulo, color = Cores.suave, fontSize = 12.sp)
    }
}
