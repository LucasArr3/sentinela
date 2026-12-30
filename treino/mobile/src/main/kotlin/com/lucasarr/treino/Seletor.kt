package com.lucasarr.treino

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
private fun Figurinha(g: Guia) {
    val context = LocalContext.current
    val imagem = remember(g.desenho) {
        context.assets.open("desenhos/${g.desenho}/1.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
    }
    Image(imagem, "Como fazer ${g.nome}", Modifier.size(64.dp).background(Cores.cartao, RoundedCornerShape(12.dp)).padding(3.dp))
}

/**
 * Biblioteca de exercícios em tela cheia, com busca e filtro por músculo.
 * Tocar no nome escolhe; tocar na figura mostra como fazer.
 */
@Composable
fun SeletorExercicios(
    titulo: String,
    excluir: Set<String>,
    aoFechar: () -> Unit,
    sugeridos: List<Guia> = emptyList(),
    aoCriar: (() -> Unit)? = null,
    aoEscolher: (Guia) -> Unit,
) {
    var texto by rememberSaveable { mutableStateOf("") }
    var musculo by rememberSaveable { mutableStateOf<String?>(null) }
    var vendo by remember { mutableStateOf<Guia?>(null) }
    val achados = remember(texto, musculo, excluir) { Catalogo.buscar(texto, musculo).filter { it.id !in excluir } }
    val primeiro = if (texto.isBlank() && musculo == null) sugeridos.filter { it.id !in excluir } else emptyList()

    @Composable
    fun linha(g: Guia) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.clickable { vendo = g }) { Figurinha(g) }
            Column(Modifier.weight(1f).clickable { aoEscolher(g) }.padding(start = 12.dp, top = 8.dp, bottom = 8.dp)) {
                Text(g.nome, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Suave("${g.musculo} • ${g.equipamento}")
            }
        }
    }

    Dialog(aoFechar, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Cores.fundo).statusBarsPadding().imePadding().padding(horizontal = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = aoFechar) { Text("‹", fontSize = 30.sp) }
                Text(titulo, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
            OutlinedTextField(
                texto, { texto = it }, Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar: supino, abs, halteres…") }, singleLine = true,
            )
            LazyRow(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf<String?>(null) + Catalogo.musculos) { m ->
                    Text(
                        m ?: "Todos",
                        Modifier
                            .background(if (m == musculo) Cores.destaque else Cores.cartao, RoundedCornerShape(20.dp))
                            .clickable { musculo = m }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        color = if (m == musculo) Cores.fundo else androidx.compose.ui.graphics.Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            LazyColumn(Modifier.weight(1f)) {
                if (primeiro.isNotEmpty()) {
                    item { Secao("Parecidos") }
                    items(primeiro, key = { "p" + it.id }) { linha(it) }
                    item { Secao("Todos") }
                }
                items(achados, key = { it.id }) { linha(it) }
                if (achados.isEmpty()) item { Suave("Nada encontrado.", Modifier.padding(vertical = 14.dp)) }
                aoCriar?.let { item { BotaoMenor("+ Criar o meu exercício", Modifier.fillMaxWidth().padding(vertical = 10.dp), it) } }
            }
        }
    }
    vendo?.let { DialogoComoFazer(it) { vendo = null } }
}
