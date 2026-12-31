package com.lucasarr.treino

/** Os treinos como texto, para pedir mudanças a um assistente (Claude, por exemplo) e colar de volta. */
object FichaTexto {
    private val cabecalho = Regex("""^\W*TREINO\s+([A-F])\b\s*[:\-–]?\s*(.*)$""", RegexOption.IGNORE_CASE)
    private val linha = Regex(
        """^\s*(?:\d+[.)]\s*|[-*•]\s*)?(.+?)\s*\|\s*(\d+)\s*[x×]\s*(\d+)(?:\s*(?:-|–|a)\s*(\d+))?\s*(s(?:eg(?:undos)?)?\b)?[^|]*(?:\|\s*descanso\s*(\d+)\s*s?[^|]*)?(?:\|\s*([\d.,]+)\s*kg)?""",
        RegexOption.IGNORE_CASE,
    )

    fun escrever(fichas: List<Treino>): String = buildString {
        appendLine("Estes são os meus treinos. Faça as mudanças que eu pedir e devolva os treinos completos neste mesmo formato,")
        appendLine("uma linha por exercício: nome | séries x repetições | descanso | carga. Meu pedido: ")
        fichas.forEach { t ->
            appendLine()
            appendLine("TREINO ${t.letra}: ${t.titulo}")
            t.exercicios.forEach { e ->
                val reps = if (e.repsMin == e.repsMax) "${e.repsMin}" else "${e.repsMin}-${e.repsMax}"
                val seg = if (e.emSegundos) " s" else ""
                val kg = if (e.cargaInicial > 0) " | ${e.cargaInicial.toString().removeSuffix(".0")} kg" else ""
                appendLine("${e.nome} | ${e.series} x $reps$seg | descanso ${e.descansoSeg}s$kg")
            }
        }
    }

    private fun chave(nome: String) = java.text.Normalizer.normalize(nome.trim().lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("[^a-z0-9]"), "")

    /** [atuais] mantém o que o texto não diz: anotações, bi-set e o código do exercício. */
    fun ler(texto: String, atuais: List<Treino>): List<Treino> {
        val conhecidos = atuais.flatMap { it.exercicios }.associateBy { chave(it.nome) }
        val catalogo = Catalogo.todos.associateBy { chave(it.nome) }
        val treinos = LinkedHashMap<String, Pair<String, MutableList<Exercicio>>>()
        var letra: String? = null
        texto.lines().forEach { bruta ->
            val l = bruta.replace("**", "").replace("`", "")
            cabecalho.find(l)?.let { c ->
                letra = c.groupValues[1].uppercase()
                treinos[letra!!] = c.groupValues[2].trim() to mutableListOf()
                return@forEach
            }
            val atual = treinos[letra] ?: return@forEach
            val m = linha.find(l) ?: return@forEach
            val (nome, series, min, max, seg, descanso, kg) = m.destructured
            val antes = conhecidos[chave(nome)]
            val guia = catalogo[chave(nome)]
            val base = antes ?: Exercicio(
                guia?.id ?: "proprio-${chave(nome)}", guia?.nome ?: nome.trim(), 3, 10, 12, 75,
                porLado = guia?.porLado ?: false,
            )
            atual.second += base.copy(
                series = series.toInt().coerceIn(1, 10),
                repsMin = min.toInt(),
                repsMax = max.toIntOrNull() ?: min.toInt(),
                emSegundos = seg.isNotEmpty(),
                descansoSeg = descanso.toIntOrNull() ?: base.descansoSeg,
                cargaInicial = kg.replace(',', '.').toDoubleOrNull() ?: base.cargaInicial,
            )
        }
        return treinos.filterValues { it.second.isNotEmpty() }.map { (l, t) ->
            val (titulo, exercicios) = t
            val antigo = atuais.firstOrNull { it.letra == l }
            val nome = if (titulo.isBlank() || titulo == antigo?.titulo) antigo?.nome.orEmpty() else titulo
            Treino(l, exercicios, nome = nome)
        }
    }
}
