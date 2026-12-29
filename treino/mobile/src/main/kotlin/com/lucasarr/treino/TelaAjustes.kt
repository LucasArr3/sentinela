package com.lucasarr.treino

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private const val DIA_MS = 86_400_000L

@Composable
fun TelaAjustes() {
    val ajustes = Repositorio.dados.ajustes
    val context = LocalContext.current
    var escolher by remember { mutableStateOf<String?>(null) }

    val salvar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        Repositorio.aviso = runCatching {
            context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(Repositorio.exportar().encodeToByteArray()) }
            "Backup salvo."
        }.getOrDefault("Não foi possível salvar o backup.")
    }
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        Repositorio.aviso = runCatching {
            val texto = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            Repositorio.restaurar(texto)
            "Backup restaurado."
        }.getOrDefault("Este arquivo não é um backup válido.")
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Titulo("Ajustes")
        Cartao {
            Text("Modelo de tela do treino", fontWeight = FontWeight.Bold)
            ModeloTela.entries.forEach { m ->
                val nome = if (m == ModeloTela.FOCO) "Foco: uma série por vez" else "Planilha: todas as séries"
                if (ajustes.modeloTela == m) BotaoGrande("✓ $nome") {}
                else BotaoGrande(nome, cor = Cores.botao) { Acoes.ajustar { it.copy(modeloTela = m) } }
            }
        }
        Cartao {
            Text("Cor do aplicativo", fontWeight = FontWeight.Bold)
            CorTema.entries.chunked(3).forEach { linha ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    linha.forEach { c ->
                        Text(
                            if (ajustes.cor == c) "✓ ${c.nome}" else c.nome,
                            Modifier.weight(1f)
                                .background(Color(c.destaque), RoundedCornerShape(12.dp))
                                .clickable { Acoes.ajustar { it.copy(cor = c) } }
                                .padding(vertical = 12.dp),
                            color = Cores.fundo, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Suave("A cor vale também no relógio.")
        }
        Cartao {
            Text("Escala 24x72", fontWeight = FontWeight.Bold)
            val plantao = ajustes.plantaoDia
            if (plantao == null) Suave("Escolha a data de um plantão qualquer. O app calcula os outros.")
            else {
                val primeiro = Escala.proximoPlantao(hoje(), plantao)
                Suave("Próximos plantões: " + (0..5).joinToString(", ") { dataCurta(primeiro + it * 4) })
            }
            BotaoGrande("INFORMAR UM PLANTÃO") { escolher = "plantao" }
        }
        Cartao {
            Text("Primeiras 4 semanas", fontWeight = FontWeight.Bold)
            Suave(ajustes.inicioPrograma?.let { "Início: ${data(it)}" } ?: "Começam no primeiro treino encerrado.")
            BotaoMenor("Mudar a data de início") { escolher = "inicio" }
        }
        Cartao {
            Text("Backup", fontWeight = FontWeight.Bold)
            Suave("Salve um arquivo no celular ou no Google Drive. Restaurar junta os dados, sem apagar nada.")
            BotaoGrande("FAZER BACKUP") { salvar.launch("treino-backup-${java.time.LocalDate.now()}.json") }
            BotaoGrande("RESTAURAR BACKUP", cor = Cores.botao) { abrir.launch(arrayOf("*/*")) }
        }
    }

    escolher?.let { qual ->
        EscolherData(if (qual == "plantao") ajustes.plantaoDia else ajustes.inicioPrograma, { escolher = null }) { dia ->
            Acoes.ajustar { if (qual == "plantao") it.copy(plantaoDia = dia) else it.copy(inicioPrograma = dia) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EscolherData(atual: Long?, aoFechar: () -> Unit, aoEscolher: (Long) -> Unit) {
    val estado = rememberDatePickerState(initialSelectedDateMillis = (atual ?: hoje()) * DIA_MS)
    DatePickerDialog(
        onDismissRequest = aoFechar,
        confirmButton = {
            TextButton(onClick = {
                estado.selectedDateMillis?.let { aoEscolher(it / DIA_MS) }
                aoFechar()
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = aoFechar) { Text("Cancelar") } },
    ) { DatePicker(estado) }
}
