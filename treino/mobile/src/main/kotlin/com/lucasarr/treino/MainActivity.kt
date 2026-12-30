package com.lucasarr.treino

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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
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
    }

    override fun onStop() {
        Conta.sincronizar()
        super.onStop()
    }
}

private val abas = listOf(
    Icons.Filled.Home to "Início",
    Icons.Filled.PlayArrow to "Treino",
    Icons.Filled.DateRange to "Progresso",
    Icons.Filled.Person to "Perfil",
)

/** Calendário, gráficos, peso e cardio. */
@Composable
private fun Progresso(parte: Int, escolher: (Int) -> Unit) {
    Column {
        Box(Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp)) {
            Seletor(listOf(0 to "Atividades", 1 to "Treinos", 2 to "Corpo e cardio"), parte, escolher)
        }
        when (parte) {
            0 -> TelaDiario()
            1 -> TelaHistorico()
            else -> TelaCorpo()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun App() {
    // Quem ainda não tem treino responde as perguntas ou monta o seu.
    var montando by rememberSaveable { mutableStateOf(Repositorio.dados.fichas.isEmpty()) }
    if (montando && !Conta.telaAberta) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Color.White) {
            Box(Modifier.systemBarsPadding().imePadding()) { TelaMontar { montando = false } }
        }
        Aviso()
        return
    }
    // Antes das telas cheias, para fechar uma delas voltar à mesma aba.
    var aba by rememberSaveable { mutableIntStateOf(0) }
    var parte by rememberSaveable { mutableIntStateOf(0) }
    if (Conta.telaAberta) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Color.White) {
            Box(Modifier.systemBarsPadding().imePadding()) {
                TelaConta {
                    Conta.telaAberta = false
                    if (Repositorio.dados.fichas.isNotEmpty()) montando = false
                }
            }
        }
        Aviso()
        return
    }
    if (!Repositorio.dados.ajustes.perfilFeito) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Color.White) {
            Box(Modifier.systemBarsPadding().imePadding()) { TelaSobreVoce() }
        }
        Aviso()
        return
    }
    Postagem.cartaz?.let { cartaz ->
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Color.White) {
            Box(Modifier.systemBarsPadding()) { TelaPostar(cartaz) { Postagem.cartaz = null; Postagem.foto = null; Postagem.pagina = 0 } }
        }
        Aviso()
        return
    }
    Postagem.oferecer?.let { id ->
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Color.White) {
            Box(Modifier.systemBarsPadding().imePadding()) { TelaRegistrar(id) { Postagem.oferecer = null } }
        }
        Aviso()
        return
    }
    if (CardioCelular.tipo != null) {
        Surface(Modifier.fillMaxSize(), color = Cores.fundo, contentColor = Color.White) {
            Box(Modifier.systemBarsPadding()) { TelaCardioCelular() }
        }
        Aviso()
        return
    }
    var menu by remember { mutableStateOf(false) }
    val noAlto = Repositorio.dados.ajustes.menuNoAlto
    BackHandler(enabled = aba != 0) { aba = 0 }
    Scaffold(
        bottomBar = {
            if (!noAlto) {
                // Barra fina: só ícones, com o nome apenas na aba aberta.
                Row(Modifier.fillMaxWidth().background(Cores.fundo).navigationBarsPadding().height(52.dp)) {
                    abas.forEachIndexed { i, (icone, nome) ->
                        val cor = if (aba == i) Cores.destaque else Cores.suave
                        Column(
                            Modifier.weight(1f).clickable { aba = i }.padding(top = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(icone, nome, tint = cor)
                            if (aba == i) Text(nome, color = cor, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
    ) { margem ->
        Column(Modifier.fillMaxSize().padding(margem).consumeWindowInsets(margem).imePadding()) {
            if (noAlto) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.Menu, "Menu") }
                    Text(abas[aba].second, color = Cores.suave)
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                when (aba) {
                    0 -> TelaInicio({ aba = 1 }, { aba = 2 })
                    1 -> TelaTreino()
                    2 -> Progresso(parte) { parte = it }
                    else -> TelaPerfil()
                }
            }
        }
    }
    if (menu) {
        ModalBottomSheet(onDismissRequest = { menu = false }, containerColor = Cores.cartao) {
            abas.forEachIndexed { i, (icone, nome) ->
                Row(
                    Modifier.fillMaxWidth().clickable { aba = i; menu = false }.padding(horizontal = 24.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icone, null, tint = if (aba == i) Cores.destaque else Cores.suave)
                    Text(nome, Modifier.padding(start = 16.dp), fontSize = 18.sp, fontWeight = if (aba == i) FontWeight.Bold else FontWeight.Normal)
                }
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
