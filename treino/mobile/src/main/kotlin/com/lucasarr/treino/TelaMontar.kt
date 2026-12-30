package com.lucasarr.treino

import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Opcao(nome: String, explicacao: String = "", marcada: Boolean = false, aoTocar: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Cores.cartao, RoundedCornerShape(16.dp))
            .border(2.dp, if (marcada) Cores.destaque else Cores.cartao, RoundedCornerShape(16.dp))
            .clickable(onClick = aoTocar)
            .padding(16.dp),
    ) {
        Text(nome, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (explicacao.isNotBlank()) Suave(explicacao)
    }
}

/** Perguntas de um professor para montar o programa, ou montagem feita pela própria pessoa. */
@Composable
fun TelaMontar(aoTerminar: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val temTreino = Repositorio.dados.fichas.isNotEmpty()
    // 0: começo; 1 a 6: perguntas; 7: programa sugerido; 8: montar sozinho.
    var passo by rememberSaveable { mutableStateOf(0) }
    var objetivo by rememberSaveable { mutableStateOf(Objetivo.MASSA) }
    var experiencia by rememberSaveable { mutableStateOf(Experiencia.INICIANTE) }
    var dias by rememberSaveable { mutableStateOf(3) }
    var minutos by rememberSaveable { mutableStateOf(60) }
    var lugar by rememberSaveable { mutableStateOf(Lugar.ACADEMIA) }
    var cuidados by remember { mutableStateOf(setOf<Cuidado>()) }

    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        Repositorio.aviso = runCatching {
            val texto = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            Repositorio.restaurar(texto)
            aoTerminar()
            "Backup restaurado."
        }.getOrDefault("Este arquivo não é um backup válido.")
    }

    fun voltar() {
        when {
            passo == 0 -> aoTerminar()
            passo == 8 -> passo = 0
            else -> passo--
        }
    }
    BackHandler(enabled = passo > 0 || temTreino) { voltar() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (passo > 0 || temTreino) TextButton(onClick = { voltar() }) { Text("‹ Voltar") }
        when (passo) {
            0 -> {
                Titulo("Vamos montar seu treino")
                Suave("Como você prefere?")
                Opcao("Quero ajuda do professor", "Respondo 6 perguntas e recebo um programa pronto") { passo = 1 }
                Opcao("Quero montar sozinho", "Escolho os dias e os exercícios") { passo = 8 }
                if (!temTreino) Opcao("Entrar com Google", "Já tenho conta e quero meus treinos de volta") {
                    escopo.launch { if (Conta.entrar(context as Activity) && Repositorio.dados.fichas.isNotEmpty()) aoTerminar() }
                }
                if (!temTreino) Opcao("Restaurar backup", "Já usei o app e salvei meus dados") { abrir.launch(arrayOf("*/*")) }
                if (temTreino) Suave("O programa novo substitui o atual. O histórico continua salvo.")
            }
            1 -> {
                Titulo("Qual é o seu objetivo?")
                Objetivo.entries.forEach { o -> Opcao(o.nome, o.explicacao) { objetivo = o; passo = 2 } }
            }
            2 -> {
                Titulo("Quanta experiência você tem?")
                Experiencia.entries.forEach { e -> Opcao(e.nome, e.explicacao) { experiencia = e; passo = 3 } }
            }
            3 -> {
                Titulo("Quantos dias por semana?")
                (2..6).forEach { n -> Opcao("$n dias") { dias = n; passo = 4 } }
            }
            4 -> {
                Titulo("Quanto tempo por treino?")
                listOf(30, 45, 60, 75).forEach { n -> Opcao("$n minutos") { minutos = n; passo = 5 } }
            }
            5 -> {
                Titulo("Onde você vai treinar?")
                Lugar.entries.forEach { l -> Opcao(l.nome, l.explicacao) { lugar = l; passo = 6 } }
            }
            6 -> {
                Titulo("Sente dor ou já machucou?")
                Suave("Marque o que precisa de cuidado.")
                Cuidado.entries.forEach { c ->
                    Opcao(c.nome, marcada = c in cuidados) { cuidados = if (c in cuidados) cuidados - c else cuidados + c }
                }
                BotaoGrande(if (cuidados.isEmpty()) "Nada disso, montar" else "Montar meu treino") { passo = 7 }
            }
            7 -> {
                val respostas = Respostas(objetivo, experiencia, dias, minutos, lugar, cuidados)
                val programa = remember(respostas) { Professor.montar(respostas) }
                Titulo("Seu programa")
                Suave("Você pode mudar qualquer coisa depois em Editar ficha.")
                BotaoGrande("Usar este programa") {
                    Acoes.usarPrograma(programa)
                    aoTerminar()
                }
                programa.forEach { t ->
                    Cartao {
                        Text("${t.letra} • ${t.titulo}", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        t.exercicios.forEach { ex ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(ex.nomeCurto, Modifier.weight(1f))
                                Suave(ex.alvo)
                            }
                        }
                    }
                }
                Professor.conselhos(respostas).forEach { Suave("• $it") }
            }
            8 -> {
                Titulo("Quantos treinos diferentes?")
                Suave("Depois é só tocar em Editar ficha e adicionar os exercícios.")
                (1..6).forEach { n ->
                    Opcao(if (n == 1) "1 treino" else "$n treinos") {
                        Acoes.usarPrograma(Professor.LETRAS_POSSIVEIS.take(n).map { Treino(it, emptyList(), nome = "Treino $it") })
                        aoTerminar()
                    }
                }
            }
        }
    }
}
