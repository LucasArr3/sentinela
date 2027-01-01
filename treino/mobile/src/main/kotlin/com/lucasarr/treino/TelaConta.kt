package com.lucasarr.treino

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
private fun Entrada(valor: String, nome: String, tipo: KeyboardType, escondido: Boolean = false, mudar: (String) -> Unit) {
    OutlinedTextField(
        valor, mudar, Modifier.fillMaxWidth(), label = { Text(nome) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = tipo),
        visualTransformation = if (escondido) PasswordVisualTransformation() else VisualTransformation.None,
    )
}

/** Entrar ou criar conta. Pede só o necessário. */
@Composable
fun TelaConta(fechar: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    var criar by rememberSaveable { mutableStateOf(Conta.criando) }
    var nome by rememberSaveable { mutableStateOf(Repositorio.dados.ajustes.nome) }
    var email by rememberSaveable { mutableStateOf("") }
    var senha by remember { mutableStateOf("") }
    var recado by remember { mutableStateOf("") }
    var esperando by remember { mutableStateOf(false) }
    BackHandler(onBack = fechar)

    fun enviar() {
        if (esperando) return
        if (email.isBlank() || senha.isBlank()) {
            recado = "Preencha o e-mail e a senha."
            return
        }
        esperando = true
        recado = "Aguarde…"
        escopo.launch {
            val erro = Conta.comSenha(context, email, senha, criar, nome)
            esperando = false
            if (erro != null) recado = erro else fechar()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = fechar) { Icon(Icons.Filled.Close, "Fechar") }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Marca(64)
            Titulo(if (criar) "Criar conta" else "Entrar")
            Suave("Bora pro próximo treino.")
        }
        BotaoMenor("Continuar com Google", Modifier.fillMaxWidth()) {
            escopo.launch { if (Conta.entrar(context as Activity)) fechar() }
        }
        Suave("ou com e-mail", Modifier.align(Alignment.CenterHorizontally))
        if (criar) Entrada(nome, "Nome", KeyboardType.Text) { nome = it.take(40) }
        Entrada(email, "E-mail", KeyboardType.Email) { email = it.trim() }
        Entrada(senha, if (criar) "Senha (6 ou mais)" else "Senha", KeyboardType.Password, true) { senha = it }
        if (recado.isNotEmpty()) Suave(recado)
        BotaoGrande(if (criar) "Criar conta" else "Entrar") { enviar() }
        TextButton(onClick = { criar = !criar; recado = "" }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(if (criar) "Já tenho conta" else "Quero criar uma conta")
        }
        if (!criar) TextButton(
            onClick = {
                if (email.isBlank()) recado = "Escreva o seu e-mail primeiro."
                else escopo.launch { recado = Conta.esqueciSenha(context, email) }
            },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { Text("Esqueci a senha", color = Cores.suave) }
    }
}

/** Primeiro acesso: os dados do corpo. Tudo opcional. */
@Composable
fun TelaSobreVoce() {
    val ajustes = Repositorio.dados.ajustes
    var nome by rememberSaveable { mutableStateOf(ajustes.nome) }
    var idade by rememberSaveable { mutableStateOf("") }
    var peso by rememberSaveable { mutableStateOf("") }
    var altura by rememberSaveable { mutableStateOf("") }

    fun terminar(salvar: Boolean) {
        val anos = lerNumero(idade)?.toInt()?.takeIf { salvar && it in 10..100 }
        val cm = lerNumero(altura)?.toInt()?.takeIf { salvar && it in 90..250 }
        if (salvar) lerNumero(peso)?.takeIf { it in 20.0..400.0 }?.let { Acoes.registrarPeso(it) }
        Acoes.ajustar {
            it.copy(
                nome = if (salvar) nome.trim() else it.nome,
                anoNascimento = anos?.let { a -> java.time.LocalDate.now().year - a } ?: it.anoNascimento,
                alturaCm = cm ?: it.alturaCm,
                perfilFeito = true,
            )
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Titulo("Sobre você")
        Suave("Para acompanhar sua evolução. Preencha o que quiser.")
        Entrada(nome, "Nome", KeyboardType.Text) { nome = it.take(40) }
        CampoNumero("Idade", idade, Modifier.fillMaxWidth()) { idade = it }
        CampoNumero("Peso (kg)", peso, Modifier.fillMaxWidth()) { peso = it }
        CampoNumero("Altura (cm)", altura, Modifier.fillMaxWidth()) { altura = it }
        BotaoGrande("Continuar") { terminar(true) }
        TextButton(onClick = { terminar(false) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text("Pular", color = Cores.suave)
        }
    }
}
