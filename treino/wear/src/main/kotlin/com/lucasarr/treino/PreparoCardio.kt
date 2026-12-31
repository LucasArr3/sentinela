package com.lucasarr.treino

import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseUpdate
import androidx.health.services.client.data.LocationAvailability
import androidx.health.services.client.data.WarmUpConfig
import kotlinx.coroutines.delay

/** Antes de começar: liga o GPS e o sensor de batimentos e mostra quando estão prontos. */
@Composable
fun PreparoCardio(tipo: String, cancelar: () -> Unit, comecar: () -> Unit) {
    val context = LocalContext.current
    // Na esteira não há o que esperar do GPS.
    var gps by remember { mutableStateOf(tipo == ESTEIRA) }
    var contando by remember { mutableStateOf(false) }
    var iniciou by remember { mutableStateOf(false) }
    var permitiu by remember {
        mutableStateOf(context.permitido(Manifest.permission.ACCESS_FINE_LOCATION) && context.permitido(Manifest.permission.ACTIVITY_RECOGNITION))
    }
    val pedir = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permitiu = context.permitido(Manifest.permission.ACCESS_FINE_LOCATION) && context.permitido(Manifest.permission.ACTIVITY_RECOGNITION)
    }
    LaunchedEffect(Unit) {
        if (!permitiu) pedir.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACTIVITY_RECOGNITION, Manifest.permission.BODY_SENSORS))
    }

    DisposableEffect(permitiu) {
        val cliente = HealthServices.getClient(context).exerciseClient
        val retorno = object : ExerciseUpdateCallback {
            override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) {
                if (availability is LocationAvailability) gps = availability.temSinal()
            }

            override fun onExerciseUpdateReceived(update: ExerciseUpdate) {}
            override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) {}
            override fun onRegistered() {}
            override fun onRegistrationFailed(throwable: Throwable) {}
        }
        // Se já houver uma medição (começo automático), não mexe nela.
        val aquecer = permitiu && CardioEmAndamento.tipo == null
        if (aquecer) runCatching {
            cliente.setUpdateCallback(retorno)
            cliente.prepareExerciseAsync(WarmUpConfig(formaDe(tipo), if (tipo == ESTEIRA) setOf(DataType.HEART_RATE_BPM) else setOf(DataType.HEART_RATE_BPM, DataType.LOCATION)))
        }
        onDispose {
            if (aquecer) runCatching {
                cliente.clearUpdateCallbackAsync(retorno)
                if (!iniciou) cliente.endExerciseAsync()
            }
        }
    }

    if (contando) {
        Contagem(tipo, cancelar = { contando = false }) {
            iniciou = true
            comecar()
        }
        return
    }
    // Deslizar a tela para o lado volta.
    BackHandler(onBack = cancelar)
    Centro {
        Icon(painterResource(iconeDe(tipo)), null, Modifier.size(34.dp), tint = if (gps) Color(Repositorio.dados.ajustes.corPrincipal) else Color(0xFF9AA0AC))
        Text(Atividades.rotulo(tipo), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(if (tipo == ESTEIRA) "Sem GPS" else if (gps) "GPS pronto" else "Conectando GPS…", color = if (gps) Color.White else Color(0xFF9AA0AC), fontSize = 13.sp)
        Pilula(
            "Iniciar",
            Modifier.fillMaxWidth(0.7f).padding(top = 10.dp),
            if (gps) Color(Repositorio.dados.ajustes.corPrincipal) else Color(0xFF2A2F3A),
        ) { contando = true }
    }
}

private fun iconeDe(tipo: String) = when (tipo) {
    CORRIDA -> com.lucasarr.treino.comum.R.drawable.ic_corrida
    BICICLETA -> com.lucasarr.treino.comum.R.drawable.ic_bicicleta
    else -> com.lucasarr.treino.comum.R.drawable.ic_caminhada
}
