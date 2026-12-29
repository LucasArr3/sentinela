package com.lucasarr.treino

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.wear.remote.interactions.RemoteActivityHelper
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Batimentos e calorias ao vivo, vindos do relógio. */
data class AoVivo(val fc: Int? = null, val kcal: Int? = null, val quando: Long = 0) {
    val recente get() = agora() - quando < 20_000
}

/**
 * Sincronização pela camada de dados do Wear OS. O item fica guardado pelo sistema e é entregue
 * quando a conexão volta; a junção por item não duplica nem perde séries.
 */
object Sync {
    var aoVivo by mutableStateOf(AoVivo())

    private const val DADOS = "/treino/dados"
    private const val DESCANSO = "/treino/descanso"
    private const val VIVO = "/treino/vivo"

    fun ligar(context: Context) {
        val app = context.applicationContext
        Repositorio.abrir(app)
        Repositorio.aoMudar = { publicar(app) }
        publicar(app)
        buscar(app)
    }

    fun publicar(context: Context) {
        runCatching {
            val bytes = ByteArrayOutputStream()
            GZIPOutputStream(bytes).use { it.write(Repositorio.exportar().encodeToByteArray()) }
            val pedido = PutDataMapRequest.create(DADOS)
            pedido.dataMap.putAsset("dados", Asset.createFromBytes(bytes.toByteArray()))
            pedido.dataMap.putLong("quando", agora())
            Wearable.getDataClient(context).putDataItem(pedido.asPutDataRequest().setUrgent())
        }
    }

    /** Lê o que o outro aparelho deixou enquanto este estava fechado. */
    private fun buscar(context: Context) {
        Wearable.getDataClient(context).dataItems.addOnSuccessListener { itens ->
            val assets = itens.filter { it.uri.path == DADOS }.mapNotNull { DataMapItem.fromDataItem(it).dataMap.getAsset("dados") }
            itens.release()
            Thread { assets.forEach { receber(context, it) } }.start()
        }
    }

    private fun receber(context: Context, asset: Asset) {
        runCatching {
            val entrada = Tasks.await(Wearable.getDataClient(context).getFdForAsset(asset)).inputStream
            val texto = GZIPInputStream(entrada).use { it.readBytes().decodeToString() }
            val outros = Repositorio.ler(texto)
            Handler(Looper.getMainLooper()).post { if (Repositorio.receber(outros)) publicar(context) }
        }
    }

    private fun mensagem(context: Context, caminho: String, texto: String) {
        val app = context.applicationContext
        runCatching {
            Wearable.getNodeClient(app).connectedNodes.addOnSuccessListener { nos ->
                nos.forEach { Wearable.getMessageClient(app).sendMessage(it.id, caminho, texto.encodeToByteArray()) }
            }
        }
    }

    fun enviarDescanso(context: Context, fim: Long, total: Long) = mensagem(context, DESCANSO, "$fim;$total")

    fun enviarAoVivo(context: Context, fc: Int?, kcal: Int?) = mensagem(context, VIVO, "${fc ?: ""};${kcal ?: ""}")

    /** Abre o app no outro aparelho quando um treino começa. */
    fun abrirNoOutro(context: Context) {
        val app = context.applicationContext
        runCatching {
            Wearable.getNodeClient(app).connectedNodes.addOnSuccessListener { nos ->
                val abrir = Intent(Intent.ACTION_VIEW, Uri.parse("treino://abrir")).addCategory(Intent.CATEGORY_BROWSABLE)
                nos.forEach { runCatching { RemoteActivityHelper(app).startRemoteActivity(abrir, it.id) } }
            }
        }
    }

    internal fun aoReceberDados(context: Context, eventos: DataEventBuffer) {
        eventos.filter { it.type == DataEvent.TYPE_CHANGED && it.dataItem.uri.path == DADOS }
            .mapNotNull { DataMapItem.fromDataItem(it.dataItem).dataMap.getAsset("dados") }
            .forEach { receber(context, it) }
    }

    internal fun aoReceberMensagem(context: Context, m: MessageEvent) {
        val partes = m.data.decodeToString().split(";")
        Handler(Looper.getMainLooper()).post {
            when (m.path) {
                DESCANSO -> Descanso.aplicar(context, partes[0].toLongOrNull() ?: 0, partes.getOrNull(1)?.toLongOrNull() ?: 1)
                VIVO -> aoVivo = AoVivo(partes[0].toIntOrNull(), partes.getOrNull(1)?.toIntOrNull(), agora())
            }
        }
    }
}

class OuvinteSync : WearableListenerService() {
    override fun onCreate() {
        super.onCreate()
        Repositorio.abrir(applicationContext)
        if (Repositorio.aoMudar == null) Repositorio.aoMudar = { Sync.publicar(applicationContext) }
    }

    override fun onDataChanged(eventos: DataEventBuffer) = Sync.aoReceberDados(applicationContext, eventos)

    override fun onMessageReceived(mensagem: MessageEvent) = Sync.aoReceberMensagem(applicationContext, mensagem)
}
