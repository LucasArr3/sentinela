package com.lucasarr.treino

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Home
import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private val pedirAviso = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sync.ligar(applicationContext)
        Lembrete.agendar(applicationContext)
        CardioCelular.carregar(applicationContext)
        Conta.abrir(applicationContext)
        if (Build.VERSION.SDK_INT >= 33) pedirAviso.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { Tema { App() } }
    }

    // Traz as novidades ao abrir e guarda o que mudou ao sair.
    override fun onStart() {
        super.onStart()
        Conta.sincronizar()
        Saude.sincronizar(this)
    }

    override fun onStop() {
        Conta.sincronizar()
        Saude.sincronizar(this)
        super.onStop()
    }
}

private val nomes = listOf("Início", "Treino", "Progresso", "Perfil")

@Composable
private fun icones() = listOf(
    Icons.Filled.Home,
    ImageVector.vectorResource(com.lucasarr.treino.comum.R.drawable.ic_musculacao),
    ImageVector.vectorResource(com.lucasarr.treino.comum.R.drawable.ic_grafico),
    Icons.Filled.Person,
)

/** Histórico do que foi feito e a evolução em números. */
@Composable
private fun Progresso(parte: Int, escolher: (Int) -> Unit) {
    Column {
        Box(Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp)) {
            Seletor(listOf(0 to "Histórico", 1 to "Evolução"), parte, escolher)
        }
        if (parte == 0) TelaHistorico() else TelaEvolucao()
    }
}

@Composable
private fun App() {
    // Quem ainda não tem treino responde as perguntas ou monta o seu.
    var montando by rememberSaveable { mutableStateOf(Repositorio.dados.fichas.isEmpty()) }
    // Primeira abertura de quem ainda não tem nada no celular.
    var boasVindas by rememberSaveable { mutableStateOf(Repositorio.dados.fichas.isEmpty() && Conta.email == null) }
    if (boasVindas && !Conta.telaAberta) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding()) {
                TelaBoasVindas(semConta = { boasVindas = false }, entrou = {
                    boasVindas = false
                    if (Repositorio.dados.fichas.isNotEmpty()) montando = false
                })
            }
        }
        Aviso()
        return
    }
    if (montando && !Conta.telaAberta) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding().imePadding()) { TelaMontar { montando = false } }
        }
        Aviso()
        return
    }
    // Antes das telas cheias, para fechar uma delas voltar à mesma aba.
    var aba by rememberSaveable { mutableIntStateOf(0) }
    var parte by rememberSaveable { mutableIntStateOf(0) }
    var minimizado by rememberSaveable { mutableStateOf(false) }
    val remoto = Sync.cardioRemoto
    if (remoto == null) minimizado = false
    // O relógio salvou o cardio: quando ele chegar, abre a tela para salvar com foto.
    Sync.cardioSalvo?.let { id ->
        if (Repositorio.dados.cardios.any { it.id == id }) {
            Sync.cardioSalvo = null
            Postagem.oferecer = id
        }
    }
    if (Conta.telaAberta) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding().imePadding()) {
                TelaConta {
                    Conta.telaAberta = false
                    if (Conta.email != null) boasVindas = false
                    if (Repositorio.dados.fichas.isNotEmpty()) montando = false
                }
            }
        }
        Aviso()
        return
    }
    if (!Repositorio.dados.ajustes.perfilFeito) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding().imePadding()) { TelaSobreVoce() }
        }
        Aviso()
        return
    }
    Postagem.video?.let { edicao ->
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding().imePadding()) { TelaVideo(edicao) { Postagem.video = null } }
        }
        Aviso()
        return
    }
    Postagem.editar?.let { edicao ->
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding().imePadding()) { TelaEditor(edicao) { Postagem.editar = null } }
        }
        Aviso()
        return
    }
    Postagem.oferecer?.let { id ->
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding().imePadding()) { TelaRegistrar(id) { Postagem.oferecer = null } }
        }
        Aviso()
        return
    }
    CardioCelular.preparando?.let { tipo ->
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding()) { TelaPreparo(tipo) }
        }
        Aviso()
        return
    }
    if (remoto != null && !minimizado && CardioCelular.tipo == null) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding()) { TelaEspelho(remoto) { minimizado = true } }
        }
        Aviso()
        return
    }
    if (CardioCelular.tipo != null) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Cores.texto) {
            Box(Modifier.systemBarsPadding()) { TelaCardioCelular() }
        }
        Aviso()
        return
    }
    BackHandler(enabled = aba != 0) { aba = 0 }
    val icones = icones()
    Scaffold(
        bottomBar = {
            // Barra fina: só ícones, com o nome apenas na aba aberta.
            Row(Modifier.fillMaxWidth().background(Cores.fundo).navigationBarsPadding().height(60.dp)) {
                nomes.indices.forEach { i ->
                    val ligado = aba == i
                    Box(Modifier.weight(1f).fillMaxHeight().clickable { aba = i }, contentAlignment = Alignment.Center) {
                        val pilula = Modifier.size(52.dp, 34.dp).clip(RoundedCornerShape(17.dp))
                        Box(
                            when {
                                ligado && Cores.limpo -> pilula.background(Cores.cartao)
                                ligado && Cores.energia -> pilula.background(Brush.linearGradient(listOf(Cores.corDoApp, Cores.corDoApp2)))
                                else -> pilula
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            val cor = when {
                                !ligado -> Cores.suave
                                Cores.energia -> Cores.heroTexto
                                Cores.limpo -> Cores.texto
                                else -> Cores.destaque
                            }
                            Icon(icones[i], nomes[i], Modifier.size(24.dp), tint = cor)
                        }
                    }
                }
            }
        },
    ) { margem ->
        val luz = Cores.corDoApp.copy(alpha = if (Cores.neon && !Cores.claro) 0.12f else 0f)
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(Brush.radialGradient(listOf(luz, Color.Transparent), center = Offset(size.width * 0.8f, 0f), radius = size.width))
            }.padding(margem).consumeWindowInsets(margem).imePadding(),
        ) {
            when (aba) {
                0 -> TelaInicio({ aba = 1 }, { aba = 2; parte = 1 }, { minimizado = false })
                1 -> TelaTreino()
                2 -> Progresso(parte) { parte = it }
                else -> TelaPerfil()
            }
        }
    }
    Aviso()
}

@Composable
private fun Aviso() {
    Repositorio.aviso?.let {
        AlertDialog(
            onDismissRequest = { Repositorio.aviso = null },
            confirmButton = { TextButton(onClick = { Repositorio.aviso = null }) { Text("Entendi") } },
            text = { Text(it) },
        )
    }
}
