package com.lucasarr.treino

import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.activity.compose.BackHandler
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
    var secao by rememberSaveable { mutableStateOf<String?>(null) }
    val rolagem = rememberScrollState()
    val escolherFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null && !Foto.salvar(context, uri)) Repositorio.aviso = "Não foi possível usar essa foto."
    }

    val salvar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        Repositorio.aviso = runCatching {
            context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(Backup.gerar(context).encodeToByteArray()) }
            "Backup salvo."
        }.getOrDefault("Não foi possível salvar o backup.")
    }
    val paraOHevy = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        Repositorio.aviso = runCatching {
            val formato = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            val csv = HevyCsv.gerar(Repositorio.dados) {
                java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).format(formato)
            }
            context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(csv.encodeToByteArray()) }
            "Arquivo salvo. No Hevy: Profile, Settings, Export & Import Data, Import Data, Import Strong CSV. " +
                "Se já importou antes, desfaça a importação anterior primeiro."
        }.getOrDefault("Não foi possível criar o arquivo.")
    }
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        Repositorio.aviso = runCatching {
            val texto = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            Backup.restaurar(context, texto)
            "Backup restaurado."
        }.getOrDefault("Este arquivo não é um backup válido.")
    }

    if (visual) {
        TelaDescansoRelogio { visual = false }
        return
    }
    BackHandler(enabled = secao != null) { secao = null }

    Column(Modifier.fillMaxSize().verticalScroll(rolagem).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val aberta = secao
        if (aberta == null) {
            Column(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.clickable { escolherFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Avatar(92) }
                Text(ajustes.nome.ifBlank { "Seu perfil" }, Modifier.padding(top = 8.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Suave(Conta.email ?: "Toque na foto para trocar")
            }
            Cartao {
                Entrar("Conta", if (Conta.email == null) "Não conectada" else "Conectada") { secao = "Conta" }
                Divisor()
                Entrar("Meus dados", "Nome, idade, altura") { secao = "Meus dados" }
                Divisor()
                Entrar("Treino", "Meta de ${ajustes.metaSemanal} por semana") { secao = "Treino" }
                Divisor()
                Entrar("Aparência", "Cor do app") { secao = "Aparência" }
                Divisor()
                Entrar("Relógio", "Descanso e cardio") { secao = "Relógio" }
                Divisor()
                Entrar("Backup e sobre", "") { secao = "Backup e sobre" }
            }
        } else {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { secao = null }) { Text("‹", fontSize = 30.sp) }
                Text(aberta, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            }
            when (aberta) {
                "Conta" -> Cartao { SecaoConta() }
                "Meus dados" -> Cartao {
                    val pedirSaude = rememberLauncherForActivityResult(androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()) {
                        Saude.sincronizar(context, pedido = true)
                    }
                    Linha("Samsung Health (Conexão Saúde)", if (Saude.ligada) "Sincronizar ›" else "Conectar ›") {
                        when {
                            !Saude.disponivel(context) -> Repositorio.aviso = "Instale ou atualize o Conexão Saúde pela loja do Google."
                            Saude.ligada -> Saude.sincronizar(context, pedido = true)
                            else -> runCatching { pedirSaude.launch(Saude.permissoes) }
                                .onFailure { Repositorio.aviso = "Não deu para abrir o Conexão Saúde." }
                        }
                    }
                    Divisor()
                    OutlinedTextField(
                        nome, { nome = it.take(30); Acoes.ajustar { a -> a.copy(nome = nome.trim()) } },
                        Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true,
                    )
                    var idade by remember { mutableStateOf(ajustes.anoNascimento?.let { "${java.time.LocalDate.now().year - it}" }.orEmpty()) }
                    var altura by remember { mutableStateOf(ajustes.alturaCm?.toString().orEmpty()) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoNumero("Idade", idade, Modifier.weight(1f)) { texto ->
                            idade = texto
                            lerNumero(texto)?.toInt()?.takeIf { it in 10..100 }?.let { anos ->
                                Acoes.ajustar { it.copy(anoNascimento = java.time.LocalDate.now().year - anos) }
                            }
                        }
                        CampoNumero("Altura (cm)", altura, Modifier.weight(1f)) { texto ->
                            altura = texto
                            lerNumero(texto)?.toInt()?.takeIf { it in 90..250 }?.let { cm -> Acoes.ajustar { it.copy(alturaCm = cm) } }
                        }
                    }
                    Suave("O peso fica em Progresso → Evolução.")
                }
                "Treino" -> {
                    Cartao {
                        Suave("Meta de treinos por semana")
                        Seletor((2..6).map { it to "$it" }, ajustes.metaSemanal) { m -> Acoes.ajustar { it.copy(metaSemanal = m) } }
                        Suave("Lembrete para treinar")
                        Seletor(listOf(0 to "Não", 7 to "7h", 12 to "12h", 18 to "18h"), ajustes.lembreteHora ?: 0) { h ->
                            Acoes.ajustar { it.copy(lembreteHora = h.takeIf { v -> v > 0 }) }
                            Lembrete.agendar(context)
                        }
                        if (ajustes.lembreteHora != null) Suave("Só avisa se a meta não foi batida e você ainda não treinou no dia.")
                        Suave("Avisar dias sem treinar e resumo no domingo")
                        Seletor(listOf(false to "Não", true to "Sim"), ajustes.avisos) { sim ->
                            Acoes.ajustar { it.copy(avisos = sim) }
                            Lembrete.agendar(context)
                        }
                        Suave("Ouvir a execução em cada exercício")
                        Seletor(listOf("nao" to "Não", "resumido" to "Resumida", "completo" to "Completa"), ajustes.ouvirExercicio) { m ->
                            Voz.parar()
                            Acoes.ajustar { it.copy(ouvirExercicio = m) }
                        }
                        Suave("Tela do treino")
                        Seletor(listOf(ModeloTela.PLANILHA to "Planilha", ModeloTela.FOCO to "Foco"), ajustes.modeloTela) { m ->
                            Acoes.ajustar { it.copy(modeloTela = m) }
                        }
                    }
                    Cartao {
                        Suave("Trabalho em escala")
                        val plantao = ajustes.plantaoDia
                        Seletor(listOf(false to "Não", true to "Sim, 24x72"), plantao != null) { sim ->
                            if (sim) escolher = "plantao" else Acoes.ajustar { it.copy(plantaoDia = null) }
                        }
                        if (plantao != null) Linha("Próximo plantão", dataCurta(Escala.proximoPlantao(hoje(), plantao))) { escolher = "plantao" }
                        Divisor()
                        Linha("Início das primeiras 4 semanas", ajustes.inicioPrograma?.let { data(it) } ?: "1º treino") { escolher = "inicio" }
                    }
                }
                "Aparência" -> Cartao {
                    Suave("Cor (vale também no relógio)")
                    CorTema.entries.chunked(4).forEach { fileira ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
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
                }
                "Relógio" -> Cartao {
                    Linha("Tela de descanso", "${ajustes.estiloDescanso.nome} ›") { visual = true }
                    Divisor()
                    Suave("Hora no relógio")
                    Seletor(HoraNoRelogio.entries.map { it to it.nome }, ajustes.horaNoRelogio) { h ->
                        Acoes.ajustar { it.copy(horaNoRelogio = h) }
                    }
                    Divisor()
                    Suave("Cores do cardio")
                    Seletor(listOf(false to "Escuro", true to "Colorido"), ajustes.zonasColoridas) { c ->
                        Acoes.ajustar { it.copy(zonasColoridas = c) }
                    }
                }
                else -> Cartao {
                    Linha("Fazer backup", "›") { salvar.launch("treino-backup-${java.time.LocalDate.now()}.json") }
                    Divisor()
                    Linha("Restaurar backup", "›") { abrir.launch(arrayOf("*/*")) }
                    Divisor()
                    Linha("Exportar treinos para o Hevy", "›") {
                        if (HevyCsv.gerar(Repositorio.dados) { "" }.isEmpty()) Repositorio.aviso = "Conclua um treino para poder exportar."
                        else paraOHevy.launch("treinos-para-o-hevy.csv")
                    }
                    Divisor()
                    Linha(
                        if (Atualizacao.baixando) "Baixando a atualização…" else "Atualizar aplicativo",
                        (Atualizacao.nova?.let { "1.0.$it disponível" } ?: "1.0.${Atualizacao.instalada(context)}") + " ›",
                    ) {
                        if (Atualizacao.nova != null) Atualizacao.instalar(context) else Atualizacao.verificar(context, pedido = true)
                    }
                    Divisor()
                    Linha("Sobre e créditos", "›") {
                        Repositorio.aviso = "Desenhos dos exercícios: workout-guide (bryllim), baseados em Everkinetic. Licença CC BY-SA 4.0."
                    }
                }
            }
            if (corNova) EscolherCor(ajustes.corPrincipal, { corNova = false }) { nova ->
                Acoes.ajustar { it.copy(corLivre = nova) }
                corNova = false
            }
        }
        Spacer(Modifier.height(20.dp))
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
    val email = Conta.email
    if (email == null) {
        Linha("Criar conta ou entrar", "›") { Conta.criando = true; Conta.telaAberta = true }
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

@Composable
private fun Divisor() = HorizontalDivider(color = Cores.botao)

@Composable
private fun Entrar(nome: String, resumo: String, aoTocar: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = aoTocar).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(nome, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Suave(if (resumo.isEmpty()) "›" else "$resumo  ›")
    }
}
