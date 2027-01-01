package com.lucasarr.treino

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Atualiza o app do celular por dentro dele, com o APK publicado no GitHub.
 * O próprio Android recusa um arquivo que não tenha a mesma assinatura.
 */
object Atualizacao {
    private const val PUBLICADA = "https://api.github.com/repos/LucasArr3/sentinela/releases/tags/treino-latest"
    private const val ORIGEM = "https://github.com/LucasArr3/sentinela/releases/download/"

    /** Número da versão mais nova, quando há uma. */
    var nova by mutableStateOf<Int?>(null)
        private set
    var baixando by mutableStateOf(false)
        private set
    /** Quanto já chegou, de 0 a 100. */
    var progresso by mutableStateOf(0)
        private set
    private var endereco: String? = null
    private val tela = Handler(Looper.getMainLooper())

    @Suppress("DEPRECATION")
    fun instalada(context: Context): Int = context.packageManager.getPackageInfo(context.packageName, 0).let {
        if (Build.VERSION.SDK_INT >= 28) it.longVersionCode.toInt() else it.versionCode
    }

    private fun abrir(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
    }

    /** [pedido] = a pessoa tocou no botão: aí vale avisar também quando não há novidade. */
    fun verificar(context: Context, pedido: Boolean = false) {
        val atual = instalada(context)
        thread {
            val achada = runCatching {
                val json = Juncao.json.parseToJsonElement(abrir(PUBLICADA).inputStream.use { it.readBytes().decodeToString() }).jsonObject
                endereco = json.getValue("assets").jsonArray.map { it.jsonObject }
                    .first { it.getValue("name").jsonPrimitive.content == "treino-celular.apk" }
                    .getValue("browser_download_url").jsonPrimitive.content
                    .takeIf { it.startsWith(ORIGEM) }
                Versao.nova(json.getValue("name").jsonPrimitive.content, atual)
            }
            tela.post {
                nova = achada.getOrNull()
                if (pedido && nova == null) Repositorio.aviso =
                    if (achada.isSuccess) "Você já está na versão mais recente." else "Não deu para verificar. Confira a internet."
            }
        }
    }

    fun instalar(context: Context) {
        val app = context.applicationContext
        val url = endereco ?: return
        if (baixando) return
        if (!app.packageManager.canRequestPackageInstalls()) {
            Repositorio.aviso = "Ligue \"Permitir desta fonte\", volte e toque em Atualizar de novo."
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        baixando = true
        progresso = 0
        thread {
            val instalador = app.packageManager.packageInstaller
            var sessao = -1
            runCatching {
                val pedido = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                pedido.setAppPackageName(app.packageName)
                // Depois da primeira vez, o Android atualiza sem perguntar de novo.
                if (Build.VERSION.SDK_INT >= 31) pedido.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                sessao = instalador.createSession(pedido)
                instalador.openSession(sessao).use { s ->
                    s.openWrite("app.apk", 0, -1).use { saida ->
                        val ligacao = abrir(url)
                        val total = ligacao.contentLengthLong
                        ligacao.inputStream.use { entrada ->
                            val pedaco = ByteArray(64 * 1024)
                            var chegou = 0L
                            while (true) {
                                val n = entrada.read(pedaco)
                                if (n < 0) break
                                saida.write(pedaco, 0, n)
                                chegou += n
                                val parte = if (total > 0) (chegou * 100 / total).toInt() else 0
                                if (parte != progresso) tela.post { progresso = parte }
                            }
                        }
                        s.fsync(saida)
                    }
                    val resposta = PendingIntent.getBroadcast(
                        app, 21, Intent(app, RespostaDaInstalacao::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0),
                    )
                    s.commit(resposta.intentSender)
                }
            }.onFailure {
                if (sessao >= 0) runCatching { instalador.abandonSession(sessao) }
                tela.post { Repositorio.aviso = "Não deu para atualizar. Confira a internet e tente de novo." }
            }
            tela.post { baixando = false }
        }
    }
}

class RespostaDaInstalacao : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)?.let {
                context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
            else -> Repositorio.aviso = "A atualização não foi instalada."
        }
    }
}
