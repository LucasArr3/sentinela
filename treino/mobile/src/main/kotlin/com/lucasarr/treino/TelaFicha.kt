package com.lucasarr.treino

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class Modo { NOVO, EDITAR, TROCAR }

@Composable
fun TelaFicha(letraInicial: String, aoVoltar: () -> Unit) {
    var letra by rememberSaveable { mutableStateOf(letraInicial) }
    BackHandler(onBack = aoVoltar)
    var editando by remember { mutableStateOf<Pair<Modo, Int>?>(null) }
    var remover by remember { mutableStateOf<Int?>(null) }
    var trocar by remember { mutableStateOf<Int?>(null) }
    var comoFazer by remember { mutableStateOf<Guia?>(null) }
    var adicionar by remember { mutableStateOf(false) }
    var renomear by remember { mutableStateOf(false) }
    var apagarTreino by remember { mutableStateOf(false) }
    val fichas = Repositorio.dados.fichas
    val treino = fichas.firstOrNull { it.letra == letra } ?: fichas.firstOrNull()
    if (treino == null) {
        LaunchedEffect(Unit) { aoVoltar() }
        return
    }
    if (treino.letra != letra) letra = treino.letra
    val lista = treino.exercicios

    fun mover(de: Int, para: Int) {
        if (para !in lista.indices) return
        Acoes.salvarTreino(letra, lista.toMutableList().apply { add(para, removeAt(de)) })
    }

    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = aoVoltar) { Text("‹", fontSize = 30.sp) }
                Titulo("Editar ficha")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                fichas.forEach { t ->
                    val l = t.letra
                    if (l == letra) BotaoGrande(l, Modifier.weight(1f)) {}
                    else BotaoGrande(l, Modifier.weight(1f), Cores.cartao) { letra = l }
                }
            }
            Text(treino.titulo, Modifier.padding(top = 8.dp), fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotaoMenor("Renomear", Modifier.weight(1f)) { renomear = true }
                if (fichas.size < Professor.LETRAS_POSSIVEIS.size) BotaoMenor("+ Treino", Modifier.weight(1f)) {
                    Acoes.novoTreino("")
                    letra = Repositorio.dados.fichas.map { it.letra }.first { l -> fichas.none { it.letra == l } }
                }
                if (fichas.size > 1) BotaoMenor("Apagar", Modifier.weight(1f)) { apagarTreino = true }
            }
        }
        itemsIndexed(lista, key = { _, e -> e.id }) { i, ex ->
            Cartao {
                Text(ex.nome, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Suave("${ex.alvo} • descanso ${tempo(ex.descansoSeg)}")
                Catalogo.guia(ex.id)?.let { g -> BotaoMenor("▶ Como fazer", Modifier.fillMaxWidth()) { comoFazer = g } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotaoMenor("↑", Modifier.weight(1f)) { mover(i, i - 1) }
                    BotaoMenor("↓", Modifier.weight(1f)) { mover(i, i + 1) }
                    BotaoMenor("Editar", Modifier.weight(2f)) { editando = Modo.EDITAR to i }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotaoMenor("Trocar", Modifier.weight(1f)) { trocar = i }
                    BotaoMenor("Remover", Modifier.weight(1f)) { remover = i }
                }
            }
        }
        item { BotaoGrande("+ Adicionar exercício") { adicionar = true } }
    }

    if (adicionar) SeletorExercicios(
        "Adicionar exercício", lista.map { it.id }.toSet(), { adicionar = false },
        aoCriar = { adicionar = false; editando = Modo.NOVO to lista.size },
    ) { g ->
        Acoes.salvarTreino(letra, lista + Acoes.novoExercicio(g))
        adicionar = false
    }
    if (renomear) {
        var nome by remember { mutableStateOf(treino.titulo) }
        AlertDialog(
            onDismissRequest = { renomear = false },
            title = { Text("Nome do treino") },
            text = { OutlinedTextField(nome, { nome = it.take(40) }, singleLine = true) },
            confirmButton = { TextButton(onClick = { Acoes.renomearTreino(letra, nome); renomear = false }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { renomear = false }) { Text("Cancelar") } },
        )
    }
    if (apagarTreino) Confirmar("Apagar o treino ${treino.titulo}? O histórico continua salvo.", "Apagar", { apagarTreino = false }) {
        Acoes.removerTreino(letra)
    }
    editando?.let { (modo, i) ->
        Formulario(modo, lista.getOrNull(i), { editando = null }) { novo ->
            val nova = lista.toMutableList()
            if (modo == Modo.NOVO) nova.add(novo) else nova[i] = novo
            Acoes.salvarTreino(letra, nova)
        }
    }
    comoFazer?.let { DialogoComoFazer(it) { comoFazer = null } }
    trocar?.let { i ->
        DialogoTrocar(letra, lista[i], { trocar = null }, aoDigitar = { trocar = null; editando = Modo.TROCAR to i })
    }
    remover?.let { i ->
        Confirmar("Remover ${lista[i].nome}? O histórico continua salvo.", "Remover", { remover = null }) {
            Acoes.salvarTreino(letra, lista.filterIndexed { j, _ -> j != i })
        }
    }
}

/** Editar mantém o histórico do exercício; trocar começa um histórico novo. */
@Composable
private fun Formulario(modo: Modo, base: Exercicio?, aoFechar: () -> Unit, aoSalvar: (Exercicio) -> Unit) {
    var nome by remember { mutableStateOf(if (modo == Modo.TROCAR) "" else base?.nome ?: "") }
    var series by remember { mutableStateOf("${base?.series ?: 3}") }
    var min by remember { mutableStateOf("${base?.repsMin ?: 10}") }
    var max by remember { mutableStateOf("${base?.repsMax ?: 12}") }
    var descansoMin by remember { mutableStateOf("${(base?.descansoSeg ?: 75) / 60}") }
    var descansoSeg by remember { mutableStateOf("${(base?.descansoSeg ?: 75) % 60}") }
    var segundos by remember { mutableStateOf(base?.emSegundos ?: false) }
    var lado by remember { mutableStateOf(base?.porLado ?: false) }

    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(if (modo == Modo.NOVO) "Novo exercício" else if (modo == Modo.TROCAR) "Trocar exercício" else "Editar exercício") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nome, { nome = it }, Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true)
                CampoNumero("Séries", series) { series = it }
                CampoNumero("Repetições (mínimo)", min) { min = it }
                CampoNumero("Repetições (máximo)", max) { max = it }
                Text("Descanso")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoNumero("Minutos", descansoMin, Modifier.weight(1f)) { descansoMin = it }
                    CampoNumero("Segundos", descansoSeg, Modifier.weight(1f)) { descansoSeg = it }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(segundos, { segundos = it })
                    Text("Contar em segundos")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(lado, { lado = it })
                    Text("Por lado")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val s = series.toIntOrNull()?.coerceIn(1, 10) ?: return@TextButton
                val a = min.toIntOrNull()?.coerceIn(1, 999) ?: return@TextButton
                val b = max.toIntOrNull()?.coerceIn(a, 999) ?: a
                val minutos = descansoMin.toIntOrNull() ?: return@TextButton
                val pausa = (minutos * 60 + (descansoSeg.toIntOrNull() ?: 0)).coerceIn(0, 900)
                if (nome.isBlank()) return@TextButton
                val id = if (modo == Modo.EDITAR && base != null) base.id else novoId()
                val manter = base.takeIf { modo == Modo.EDITAR }
                aoSalvar(Exercicio(id, nome.trim(), s, a, b, pausa, segundos, lado, manter?.nota.orEmpty(), manter?.cargaInicial ?: 0.0))
                aoFechar()
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } },
    )
}
