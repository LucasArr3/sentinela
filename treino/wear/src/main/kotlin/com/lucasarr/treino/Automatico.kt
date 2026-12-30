package com.lucasarr.treino

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity

/** Começa a gravar o cardio sozinho quando o relógio percebe caminhada, corrida ou pedalada. */
object Automatico {
    var ligado by mutableStateOf(false)
        private set

    private fun guardado(context: Context) = context.getSharedPreferences("automatico", Context.MODE_PRIVATE)

    fun carregar(context: Context) {
        ligado = guardado(context).getBoolean("ligado", false)
    }

    private fun aviso(context: Context) = PendingIntent.getBroadcast(
        context,
        9,
        Intent(context, AvisoDeMovimento::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0),
    )

    @SuppressLint("MissingPermission")
    fun mudar(context: Context, novo: Boolean) {
        ligado = novo
        guardado(context).edit().putBoolean("ligado", novo).apply()
        aplicar(context)
    }

    /** O sistema esquece o pedido quando o relógio reinicia; por isso é refeito ao ligar e ao abrir o app. */
    @SuppressLint("MissingPermission")
    fun aplicar(context: Context) {
        carregar(context)
        if (!context.permitido(android.Manifest.permission.ACTIVITY_RECOGNITION)) return
        val cliente = ActivityRecognition.getClient(context)
        runCatching {
            if (!ligado) {
                cliente.removeActivityTransitionUpdates(aviso(context))
                return
            }
            val mudancas = listOf(DetectedActivity.WALKING, DetectedActivity.RUNNING, DetectedActivity.ON_BICYCLE).flatMap { atividade ->
                listOf(ActivityTransition.ACTIVITY_TRANSITION_ENTER, ActivityTransition.ACTIVITY_TRANSITION_EXIT).map {
                    ActivityTransition.Builder().setActivityType(atividade).setActivityTransition(it).build()
                }
            }
            cliente.requestActivityTransitionUpdates(ActivityTransitionRequest(mudancas), aviso(context))
        }
    }
}

class AvisoDeMovimento : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Automatico.carregar(context)
        if (!Automatico.ligado) return
        val eventos = ActivityTransitionResult.extractResult(intent)?.transitionEvents ?: return
        val ultimo = eventos.lastOrNull() ?: return
        Repositorio.abrir(context.applicationContext)
        CardioEmAndamento.carregar(context)
        // Durante a musculação, caminhar entre os aparelhos não é cardio.
        if (CardioEmAndamento.tipo == null && Regras.sessaoAberta(Repositorio.dados) != null) return
        if (ultimo.transitionType == ActivityTransition.ACTIVITY_TRANSITION_ENTER) {
            val tipo = when (ultimo.activityType) {
                DetectedActivity.RUNNING -> CORRIDA
                DetectedActivity.ON_BICYCLE -> BICICLETA
                else -> CAMINHADA
            }
            ServicoCardio.mandar(context, ServicoCardio.MOVIMENTO, tipo)
        } else if (CardioEmAndamento.tipo != null) {
            ServicoCardio.mandar(context, ServicoCardio.PAROU)
        }
    }
}

class AoLigar : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) Automatico.aplicar(context)
    }
}
