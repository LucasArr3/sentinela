package com.lucasarr.treino

import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.BackHandler
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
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

    val rolagem = rememberLazyListState()
    val arrasto = remember(letra) { Arrasto() }
    if (arrasto.id == null && arrasto.ordem != lista) arrasto.ordem = lista
    val original by rememberUpdatedState(lista)
    var menuTreino by remember { mutableStateOf(false) }
    var colar by remember { mutableStateOf(false) }
    val context = LocalContext.current
    if (colar) DialogoColar { colar = false }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), state = rolagem, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = aoVoltar) { Text("‹", fontSize = 30.sp) }
                Text(treino.titulo, Modifier.weight(1f), fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                Box {
                    TextButton(onClick = { menuTreino = true }, modifier = Modifier.semantics { contentDescription = "Opções do treino" }) {
                        Text("⋮", fontSize = 24.sp, color = Cores.suave)
                    }
                    DropdownMenu(menuTreino, { menuTreino = false }) {
                        DropdownMenuItem({ Text("Renomear treino") }, { menuTreino = false; renomear = true })
                        DropdownMenuItem({ Text("Copiar treinos para o Claude") }, {
                            menuTreino = false
                            enviarTexto(context, FichaTexto.escrever(fichas))
                        })
                        DropdownMenuItem({ Text("Colar treino do Claude") }, { menuTreino = false; colar = true })
                        if (fichas.size > 1) DropdownMenuItem({ Text("Apagar treino") }, { menuTreino = false; apagarTreino = true })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                fichas.forEach { t ->
                    Letra(t.letra, t.letra == letra, Modifier.weight(1f)) { letra = t.letra }
                }
                if (fichas.size < Professor.LETRAS_POSSIVEIS.size) Letra("+", false, Modifier.weight(1f)) {
                    Acoes.novoTreino("")
                    letra = Repositorio.dados.fichas.map { it.letra }.first { l -> fichas.none { it.letra == l } }
                }
            }
            Suave("Toque para editar • segure e arraste para mudar a ordem", Modifier.padding(top = 8.dp, bottom = 2.dp))
        }
        itemsIndexed(arrasto.ordem, key = { _, e -> e.id }) { i, ex ->
            val movendo = arrasto.id == ex.id
            val segurar = Modifier.pointerInput(ex.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { arrasto.id = ex.id },
                    onDrag = { mudanca, quanto ->
                        mudanca.consume()
                        arrasto.mover(quanto.y, rolagem)
                    },
                    onDragEnd = { arrasto.soltar(letra, original) },
                    onDragCancel = { arrasto.soltar(letra, original) },
                )
            }
            val emBiset = ex.conjugado && i < arrasto.ordem.lastIndex || i > 0 && arrasto.ordem[i - 1].conjugado
            var menu by remember { mutableStateOf(false) }
            val posicao = lista.indexOfFirst { it.id == ex.id }
            Row(
                (if (movendo) Modifier.zIndex(1f).graphicsLayer { translationY = arrasto.deslocamento } else Modifier.animateItem())
                    .fillMaxWidth().height(IntrinsicSize.Min)
                    .background(Cores.cartao, RoundedCornerShape(12.dp))
                    .border(2.dp, if (movendo) Cores.destaque else Color.Transparent, RoundedCornerShape(12.dp))
                    .then(segurar).clickable { if (posicao >= 0) editando = Modo.EDITAR to posicao },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(4.dp).fillMaxHeight().padding(vertical = 6.dp).background(if (emBiset) Cores.destaque else Color.Transparent, RoundedCornerShape(2.dp)))
                Column(Modifier.weight(1f).padding(start = 10.dp, top = 8.dp, bottom = 8.dp)) {
                    Text(ex.nomeCurto, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2)
                    Suave("${ex.series} × ${ex.repsTexto} • ${tempo(ex.descansoSeg)}" + if (emBiset) " • bi-set" else "")
                }
                Box {
                    TextButton(onClick = { menu = true }, modifier = Modifier.semantics { contentDescription = "Opções de ${ex.nome}" }) {
                        Text("⋮", fontSize = 22.sp, color = Cores.suave)
                    }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text("Trocar exercício") }, { menu = false; trocar = posicao })
                        if (ex.conjugado && posicao < lista.lastIndex) DropdownMenuItem({ Text("Desfazer bi-set") }, {
                            menu = false
                            Acoes.salvarTreino(letra, lista.map { if (it.id == ex.id) it.copy(conjugado = false) else it })
                        }) else if (posicao < lista.lastIndex) DropdownMenuItem({ Text("Bi-set com o de baixo") }, {
                            menu = false
                            Acoes.salvarTreino(letra, lista.map { if (it.id == ex.id) it.copy(conjugado = true) else it })
                        })
                        DropdownMenuItem({ Text("Remover") }, { menu = false; remover = posicao })
                    }
                }
            }
        }
        item { BotaoMenor("+ Adicionar exercício", Modifier.fillMaxWidth().padding(vertical = 6.dp)) { adicionar = true } }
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
    trocar?.let { i ->
        DialogoTrocar(letra, lista[i], { trocar = null }, aoDigitar = { trocar = null; editando = Modo.TROCAR to i })
    }
    remover?.let { i ->
        Confirmar("Remover ${lista[i].nome}? O histórico continua salvo.", "Remover", { remover = null }) {
            Acoes.salvarTreino(letra, Regras.semExercicio(lista, lista[i].id))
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoNumero("Séries", series, Modifier.weight(1f)) { series = it }
                    CampoNumero("Reps de", min, Modifier.weight(1f)) { min = it }
                    CampoNumero("até", max, Modifier.weight(1f)) { max = it }
                }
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
                aoSalvar(Exercicio(id, nome.trim(), s, a, b, pausa, segundos, lado, manter?.nota.orEmpty(), manter?.cargaInicial ?: 0.0, base?.conjugado ?: false))
                aoFechar()
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } },
    )
}

@Composable
private fun Letra(texto: String, marcada: Boolean, modifier: Modifier, aoTocar: () -> Unit) {
    Text(
        texto,
        modifier.background(if (marcada) Cores.destaque else Cores.cartao, RoundedCornerShape(12.dp))
            .clickable(onClick = aoTocar).padding(vertical = 10.dp),
        color = if (marcada) Cores.sobre else Color.White, textAlign = TextAlign.Center, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp,
    )
}
