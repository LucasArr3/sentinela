package com.lucasarr.treino

import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.AlertDialog
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.app.Activity
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.Alignment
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private const val DIA_MS = 86_400_000L

@Composable
fun TelaPerfil() {
    val ajustes = Repositorio.dados.ajustes
    val context = LocalContext.current
    var escolher by remember { mutableStateOf<String?>(null) }
    var corNova by remember { mutableStateOf(false) }
    var nome by remember { mutableStateOf(ajustes.nome) }
    var visual by rememberSaveable { mutableStateOf(false) }
    val rolagem = rememberScrollState()
    val escolherFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null && !Foto.salvar(context, uri)) Repositorio.aviso = "Não foi possível usar essa foto."
    }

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

    if (visual) {
        TelaDescansoRelogio { visual = false }
        return
    }

    Column(Modifier.fillMaxSize().verticalScroll(rolagem).padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.clickable { escolherFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Avatar(104) }
            Suave(if (Foto.existe(context)) "Toque para trocar a foto" else "Toque para adicionar uma foto", Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            nome, { nome = it.take(30); Acoes.ajustar { a -> a.copy(nome = nome.trim()) } },
            Modifier.fillMaxWidth(), label = { Text("Seu nome") }, singleLine = true,
        )
        Secao("Meta de treinos por semana")
        Seletor((2..6).map { it to "$it" }, ajustes.metaSemanal) { m -> Acoes.ajustar { it.copy(metaSemanal = m) } }
        Secao("Lembrete para treinar")
        Seletor(listOf(0 to "Não", 7 to "7h", 12 to "12h", 18 to "18h"), ajustes.lembreteHora ?: 0) { h ->
            Acoes.ajustar { it.copy(lembreteHora = h.takeIf { v -> v > 0 }) }
            Lembrete.agendar(context)
        }
        if (ajustes.lembreteHora != null) Suave("Só avisa se a meta da semana não foi batida e você ainda não treinou no dia.", Modifier.padding(top = 6.dp))
        Secao("Tela do treino")
        Seletor(listOf(ModeloTela.PLANILHA to "Planilha", ModeloTela.FOCO to "Foco"), ajustes.modeloTela) { m ->
            Acoes.ajustar { it.copy(modeloTela = m) }
        }
        Secao("Menu")
        Seletor(listOf(false to "Embaixo", true to "No alto ☰"), ajustes.menuNoAlto) { m ->
            Acoes.ajustar { it.copy(menuNoAlto = m) }
        }
        Secao("Descanso no relógio")
        Linha("Estilo e personalização", "${ajustes.estiloDescanso.nome} ›") { visual = true }
        Secao("Cardio no relógio")
        Seletor(listOf(false to "Escuro", true to "Colorido"), ajustes.zonasColoridas) { c ->
            Acoes.ajustar { it.copy(zonasColoridas = c) }
        }
        Secao("Cor (vale também no relógio)")
        CorTema.entries.chunked(4).forEach { fileira ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                fileira.forEach { c ->
                    Bolinha(Color(c.destaque), c.nome, ajustes.corLivre == null && ajustes.cor == c) {
                        Acoes.ajustar { it.copy(cor = c, corLivre = null) }
                    }
                }
                // A última fileira ganha o botão da cor livre.
                if (fileira.size < 4) Bolinha(ajustes.corLivre?.let { Color(it) } ?: Cores.botao, "Outra cor", ajustes.corLivre != null, "+") { corNova = true }
                repeat(3 - fileira.size) { Box(Modifier.size(44.dp)) }
            }
        }
        if (corNova) EscolherCor(ajustes.corPrincipal, { corNova = false }) { nova ->
            Acoes.ajustar { it.copy(corLivre = nova) }
            corNova = false
        }
        Secao("Trabalho em escala (opcional)")
        val plantao = ajustes.plantaoDia
        Seletor(listOf(false to "Não", true to "Sim, 24x72"), plantao != null) { sim ->
            if (sim) escolher = "plantao" else Acoes.ajustar { it.copy(plantaoDia = null) }
        }
        if (plantao != null) Linha("Próximo plantão", dataCurta(Escala.proximoPlantao(hoje(), plantao))) { escolher = "plantao" }
        Secao("Primeiras 4 semanas")
        Linha("Data de início", ajustes.inicioPrograma?.let { data(it) } ?: "1º treino") { escolher = "inicio" }
        SecaoConta()
        Secao("Seus dados")
        Linha("Fazer backup", "›") { salvar.launch("treino-backup-${java.time.LocalDate.now()}.json") }
        Linha("Restaurar backup", "›") { abrir.launch(arrayOf("*/*")) }
        Linha("Sobre e créditos", "›") {
            Repositorio.aviso = "Desenhos dos exercícios: workout-guide (bryllim), baseados em Everkinetic. Licença CC BY-SA 4.0."
        }
        Spacer(Modifier.height(24.dp))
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

@Composable
private fun SecaoConta() {
    val activity = LocalContext.current as Activity
    val escopo = rememberCoroutineScope()
    var excluir by remember { mutableStateOf(false) }
    Secao("Conta")
    val email = Conta.email
    if (email == null) {
        Linha("Criar conta ou entrar", "›") { Conta.telaAberta = true }
        Suave("Opcional. Guarda seus treinos na nuvem para trocar de celular. Fotos ficam só no celular.")
    } else {
        Suave(email)
        if (Conta.situacao.isNotBlank()) Suave(Conta.situacao)
        Linha("Sincronizar agora", "›") { Conta.sincronizar() }
        Linha("Sair da conta", "›") { Conta.sair() }
        Linha("Excluir conta", "›") { excluir = true }
    }
    if (excluir) {
        var senha by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { excluir = false },
            title = { Text("Excluir a conta e a cópia na nuvem?") },
            text = if (Conta.usaSenha) {
                { OutlinedTextField(senha, { senha = it }, label = { Text("Sua senha") }, singleLine = true, visualTransformation = PasswordVisualTransformation()) }
            } else null,
            confirmButton = { TextButton(onClick = { excluir = false; escopo.launch { Conta.excluir(activity, senha) } }) { Text("Excluir", color = Color(0xFFFF8F8F)) } },
            dismissButton = { TextButton(onClick = { excluir = false }) { Text("Cancelar") } },
        )
    }
}
