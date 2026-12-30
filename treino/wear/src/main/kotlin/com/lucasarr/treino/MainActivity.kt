package com.lucasarr.treino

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
    }
}
