package com.lucasarr.treino

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun TelaCorpo() {
    val d = Repositorio.dados
    val pesos = d.pesos.filter { !it.apagado }.sortedBy { it.data }
    val cardios = d.cardios.filter { !it.apagado }.sortedByDescending { it.data }
    var peso by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf("Corrida leve") }
    var minutos by rememberSaveable { mutableStateOf("") }
    var km by rememberSaveable { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Titulo("Peso corporal")
            Cartao {
                CampoNumero("Peso de hoje (kg)", peso) { peso = it }
                BotaoGrande("SALVAR PESO") { lerNumero(peso)?.takeIf { it > 0 }?.let { Acoes.registrarPeso(it); peso = "" } }
                Grafico(pesos.map { diaDe(it.data) to it.kg }, "kg")
            }
        }
        items(pesos.asReversed().take(5), key = { it.id }) { p ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${data(diaDe(p.data))} — ${numero(p.kg)} kg", Modifier.weight(1f))
                TextButton(onClick = { Acoes.apagarPeso(p.id) }) { Text("Apagar") }
            }
        }
        item {
            Titulo("Cardio")
            Cartao {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Corrida leve", "Caminhada", "Bicicleta").forEach {
                        FilterChip(selected = tipo == it, onClick = { tipo = it }, label = { Text(it) })
                    }
                }
                CampoNumero("Tempo (minutos)", minutos) { minutos = it }
                CampoNumero("Distância em km (opcional)", km) { km = it }
                BotaoGrande("SALVAR CARDIO") {
                    lerNumero(minutos)?.toInt()?.takeIf { it > 0 }?.let {
                        Acoes.registrarCardio(tipo, it, lerNumero(km))
                        minutos = ""
                        km = ""
                    }
                }
                Grafico(cardios.asReversed().map { diaDe(it.data) to it.minutos.toDouble() }, "min")
            }
        }
        items(cardios.take(10), key = { it.id }) { c ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                val distancia = (c.km?.let { " • ${numero(it)} km" } ?: "") +
                    (c.fcMedia?.let { " • ♥ $it" } ?: "") + (c.kcal?.let { " • $it kcal" } ?: "")
                Text("${data(diaDe(c.data))} — ${c.tipo}, ${c.minutos} min$distancia", Modifier.weight(1f))
                TextButton(onClick = { Postagem.cartaz = Cartaz.de(c) }) { Text("Postar") }
                TextButton(onClick = { Acoes.apagarCardio(c.id) }) { Text("Apagar") }
            }
        }
    }
}
