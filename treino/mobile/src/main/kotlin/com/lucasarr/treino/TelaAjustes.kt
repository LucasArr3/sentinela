package com.lucasarr.treino

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(12.dp))
        Titulo("Ajustes")
        Secao("Tela do treino")
        Seletor(listOf(ModeloTela.PLANILHA to "Planilha", ModeloTela.FOCO to "Foco"), ajustes.modeloTela) { m ->
            Acoes.ajustar { it.copy(modeloTela = m) }
        }
        Secao("Menu")
        Seletor(listOf(false to "Embaixo", true to "No alto ☰"), ajustes.menuNoAlto) { m ->
            Acoes.ajustar { it.copy(menuNoAlto = m) }
        }
        Secao("Cor (vale também no relógio)")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            CorTema.entries.forEach { c ->
                Box(
                    Modifier.size(44.dp)
                        .border(2.dp, if (ajustes.cor == c) Color.White else Color.Transparent, CircleShape)
                        .padding(5.dp)
                        .background(Color(c.destaque), CircleShape)
                        .semantics { contentDescription = c.nome }
                        .clickable { Acoes.ajustar { it.copy(cor = c) } }
                )
            }
        }
        Secao("Escala 24x72")
        val plantao = ajustes.plantaoDia
        Linha("Informar um plantão", plantao?.let { dataCurta(Escala.proximoPlantao(hoje(), it)) } ?: "›") { escolher = "plantao" }
        Secao("Primeiras 4 semanas")
        Linha("Data de início", ajustes.inicioPrograma?.let { data(it) } ?: "1º treino") { escolher = "inicio" }
        Secao("Seus dados")
        Linha("Fazer backup", "›") { salvar.launch("treino-backup-${java.time.LocalDate.now()}.json") }
        Linha("Restaurar backup", "›") { abrir.launch(arrayOf("*/*")) }
        Spacer(Modifier.height(24.dp))
    }

    escolher?.let { qual ->
        EscolherData(if (qual == "plantao") ajustes.plantaoDia else ajustes.inicioPrograma, { escolher = null }) { dia ->
            Acoes.ajustar { if (qual == "plantao") it.copy(plantaoDia = dia) else it.copy(inicioPrograma = dia) }
        }
    }
}

@Composable
private fun Secao(nome: String) = Suave(nome, Modifier.padding(top = 24.dp, bottom = 8.dp))

@Composable
private fun Linha(nome: String, valor: String, aoTocar: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(nome)
        Suave(valor)
    }
    HorizontalDivider(color = Cores.cartao)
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
