package com.lucasarr.treino

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private val pedirAviso = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repositorio.abrir(applicationContext)
        if (Build.VERSION.SDK_INT >= 33) pedirAviso.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent { Tema { App() } }
    }
}

private val abas = listOf("🏋" to "Treino", "📈" to "Histórico", "🏃" to "Corpo", "📋" to "Ficha", "⚙" to "Ajustes")

@androidx.compose.runtime.Composable
private fun App() {
    var aba by rememberSaveable { mutableStateOf(0) }
    BackHandler(enabled = aba != 0) { aba = 0 }
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Cores.cartao) {
                abas.forEachIndexed { i, (icone, nome) ->
                    NavigationBarItem(
                        selected = aba == i,
                        onClick = { aba = i },
                        icon = { Text(icone, fontSize = 20.sp) },
                        label = { Text(nome, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        },
    ) { margem ->
        Box(Modifier.fillMaxSize().padding(margem)) {
            when (aba) {
                0 -> TelaTreino()
                1 -> TelaHistorico()
                2 -> TelaCorpo()
                3 -> TelaFicha()
                else -> TelaAjustes()
            }
        }
    }
    Repositorio.aviso?.let {
        AlertDialog(
            onDismissRequest = { Repositorio.aviso = null },
            confirmButton = { TextButton(onClick = { Repositorio.aviso = null }) { Text("Entendi") } },
            text = { Text(it) },
        )
    }
}
