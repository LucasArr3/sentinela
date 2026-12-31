package com.lucasarr.treino

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Fala em português com a voz do próprio celular: de graça e sem internet. */
object Voz {
    var falando by mutableStateOf(false)
        private set
    private var motor: TextToSpeech? = null
    private var pronto = false
    private var esperando = emptyList<String>()

    private var tocador: MediaPlayer? = null

    /** Toca a gravação do exercício na voz escolhida; sem gravação, a voz do celular lê [frases]. */
    fun ouvir(context: Context, id: String, curto: Boolean, frases: List<String>) {
        parar()
        val voz = Repositorio.dados.ajustes.voz
        val gravacao = "vozes/$voz/$id-${if (curto) "r" else "c"}.mp3"
        val tocou = voz != Vozes.CELULAR && runCatching {
            context.assets.openFd(gravacao).use { arquivo ->
                tocador = MediaPlayer().apply {
                    setDataSource(arquivo.fileDescriptor, arquivo.startOffset, arquivo.length)
                    setOnCompletionListener { parar() }
                    prepare()
                    start()
                }
            }
        }.isSuccess
        if (tocou) falando = true else falar(context, frases)
    }

    /** Exercícios já falados sozinhos neste treino, para não repetir ao voltar para a tela. */
    private val jaFalados = mutableSetOf<String>()

    fun exercicio(context: Context, guia: Guia, curto: Boolean) {
        val dica = Dicas.de(guia.id)
        ouvir(context, guia.id, curto && dica != null, listOf(guia.nome) + when {
            curto && dica != null -> listOf(dica.resumo)
            else -> guia.passos.mapIndexed { i, p -> "Passo ${i + 1}. $p" } +
                dica?.let { d -> listOf("Erros comuns.") + d.erros }.orEmpty()
        } + listOfNotNull(guia.obs))
    }

    /** Fala o exercício em que a pessoa chegou, uma vez por treino. */
    fun chegou(context: Context, sessaoId: String, guia: Guia, modo: String) {
        parar()
        if (modo != "nao" && jaFalados.add("$sessaoId:${guia.id}")) exercicio(context, guia, modo == "resumido")
    }

    fun falar(context: Context, frases: List<String>) {
        if (pronto) return dizer(frases)
        esperando = frases
        falando = true
        if (motor != null) return
        motor = TextToSpeech(context.applicationContext) { status ->
            val tts = motor ?: return@TextToSpeech
            if (status != TextToSpeech.SUCCESS || tts.setLanguage(Locale("pt", "BR")) < TextToSpeech.LANG_AVAILABLE) {
                falando = false
                Repositorio.aviso = "Este celular não tem voz em português. Instale em Configurações → Conversão de texto em voz."
                tts.shutdown()
                motor = null
                return@TextToSpeech
            }
            // Entre as vozes instaladas, a de melhor qualidade é a que soa mais natural.
            runCatching {
                tts.voices.filter { it.locale.language == "pt" && it.locale.country == "BR" && !it.isNetworkConnectionRequired }
                    .maxByOrNull { it.quality }?.let { tts.voice = it }
            }
            tts.setSpeechRate(0.97f)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String) {}
                override fun onDone(id: String) { if (id == "fim") falando = false }

                @Deprecated("Exigido em Android antigo")
                override fun onError(id: String) { falando = false }
            })
            pronto = true
            dizer(esperando)
        }
    }

    private fun dizer(frases: List<String>) {
        val tts = motor ?: return
        falando = true
        frases.forEachIndexed { i, f ->
            tts.speak(f, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, if (i == frases.lastIndex) "fim" else "$i")
            tts.playSilentUtterance(350, TextToSpeech.QUEUE_ADD, "pausa$i")
        }
    }

    fun parar() {
        tocador?.release()
        tocador = null
        esperando = emptyList()
        motor?.stop()
        falando = false
    }
}
