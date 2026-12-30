package com.lucasarr.treino

import android.content.Context
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/** Todos os dados ficam num arquivo no celular. Funciona sem internet e sem login. */
object Repositorio {
    // Instalação nova começa sem nenhum treino.
    var dados by mutableStateOf(Dados(treinos = emptyList()))
        private set
    var aviso by mutableStateOf<String?>(null)

    /** Chamado depois de cada mudança feita neste aparelho, para sincronizar. */
    var aoMudar: (() -> Unit)? = null

    private lateinit var arquivo: AtomicFile
    private var carregado = false

    fun abrir(context: Context) {
        if (carregado) return
        val f = File(context.filesDir, "dados.json")
        arquivo = AtomicFile(f)
        if (f.exists()) {
            runCatching { dados = Ficha.atualizar(ler(arquivo.readFully().decodeToString())) }.onFailure {
                // Guarda o arquivo com problema em vez de gravar por cima dele.
                f.copyTo(File(context.filesDir, "dados-com-erro-${System.currentTimeMillis()}.json"))
                aviso = "Não consegui ler os dados salvos. Restaure um backup em Ajustes."
            }
        }
        // Quem nunca mexeu nos ajustes passa para o modelo novo (tabela).
        if (dados.ajustes.atualizadoEm == 0L) dados = dados.copy(ajustes = dados.ajustes.copy(modeloTela = ModeloTela.PLANILHA))
        carregado = true
    }

    fun mudar(transformar: (Dados) -> Dados) {
        dados = transformar(dados)
        gravar()
        aoMudar?.invoke()
    }

    /** Junta o que veio do outro aparelho. Devolve true se o outro ainda precisa receber algo. */
    fun receber(outros: Dados): Boolean {
        val junto = Juncao.juntar(dados, outros)
        if (junto != Juncao.juntar(dados, dados)) {
            dados = junto
            gravar()
        }
        return junto != Juncao.juntar(outros, outros)
    }

    private fun gravar() {
        val saida = arquivo.startWrite()
        try {
            saida.write(exportar().encodeToByteArray())
            arquivo.finishWrite(saida)
        } catch (e: Exception) {
            arquivo.failWrite(saida)
            aviso = "Não foi possível salvar. Verifique o espaço do celular."
        }
    }

    fun exportar(): String = Juncao.json.encodeToString(Dados.serializer(), dados)

    fun ler(texto: String) = Juncao.json.decodeFromString(Dados.serializer(), texto)

    /** Restaurar junta o backup com o que já existe: nada é perdido. */
    fun restaurar(texto: String) {
        val backup = ler(texto)
        mudar { Juncao.juntar(it, backup) }
    }
}
