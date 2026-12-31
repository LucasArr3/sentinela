package com.lucasarr.treino

import android.content.Context
import android.util.Base64
import java.io.File
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** O arquivo de backup leva os dados e as fotos. */
object Backup {
    fun gerar(context: Context): String {
        val fotos = File(context.filesDir, "diario").listFiles().orEmpty().filter { it.extension == "jpg" }
            .associate { it.name to JsonPrimitive(Base64.encodeToString(it.readBytes(), Base64.NO_WRAP)) }
        val dados = Juncao.json.parseToJsonElement(Repositorio.exportar()).jsonObject
        return Juncao.json.encodeToString(JsonObject.serializer(), JsonObject(dados + ("fotos" to JsonObject(fotos))))
    }

    /** Junta os dados e devolve as fotos que ainda não estão no celular. Backups antigos não têm fotos. */
    fun restaurar(context: Context, texto: String) {
        Repositorio.restaurar(texto)
        val fotos = Juncao.json.parseToJsonElement(texto).jsonObject["fotos"]?.jsonObject ?: return
        val pasta = File(context.filesDir, "diario").apply { mkdirs() }
        fotos.forEach { (nome, conteudo) ->
            // Só o nome do arquivo: um backup adulterado não grava fora da pasta.
            val arquivo = File(pasta, File(nome).name)
            if (arquivo.extension == "jpg" && !arquivo.exists()) arquivo.writeBytes(Base64.decode(conteudo.jsonPrimitive.content, Base64.NO_WRAP))
        }
    }
}
