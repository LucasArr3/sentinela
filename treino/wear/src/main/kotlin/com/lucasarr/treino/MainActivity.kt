package com.lucasarr.treino

import kotlin.math.abs
import android.content.Intent
import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme

class MainActivity : ComponentActivity() {
    private val pedir = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (Regras.sessaoAberta(Repositorio.dados) != null) ServicoTreino.iniciar(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Sync.ligar(applicationContext)
        Automatico.aplicar(applicationContext)
        val permissoes = mutableListOf(Manifest.permission.BODY_SENSORS, Manifest.permission.ACTIVITY_RECOGNITION, Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) permissoes += Manifest.permission.POST_NOTIFICATIONS
        pedir.launch(permissoes.toTypedArray())
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { Relogio() } }
        pedidoDoCelular(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pedidoDoCelular(intent)
    }

    /** O celular pediu para começar um cardio aqui. Pedido velho é ignorado. */
    private fun pedidoDoCelular(intent: Intent?) {
        val pedido = intent?.data?.takeIf { it.host == "cardio" } ?: return
        intent.data = null
        val tipo = pedido.getQueryParameter("tipo") ?: return
        val em = pedido.getQueryParameter("em")?.toLongOrNull() ?: return
        if (abs(agora() - em) > 20_000) return
        CardioEmAndamento.carregar(this)
        if (CardioEmAndamento.tipo != null || !permitido(Manifest.permission.ACCESS_FINE_LOCATION)) return
        CardioEmAndamento.comecar(this, tipo)
    }
}
