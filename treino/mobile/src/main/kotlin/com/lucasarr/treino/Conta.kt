package com.lucasarr.treino

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private suspend fun <T> Task<T>.esperar(): T = suspendCancellableCoroutine { c ->
    addOnCompleteListener { if (it.isSuccessful) c.resume(it.result) else c.resumeWithException(it.exception ?: Exception("cancelado")) }
}

/**
 * Conta opcional. Sem ela o app funciona igual; com ela, uma cópia dos dados fica na nuvem e
 * volta num celular novo. As fotos não vão para a nuvem.
 */
object Conta {
    // Identificadores públicos do projeto; quem protege os dados são as regras do banco.
    private const val PROJETO = "app-treino-7k3m"
    private const val APP = "1:259042180149:android:205a208b853548805f857c"
    private const val CHAVE_PUBLICA = "AIzaSyCc6rUnAoH9cVKHmsevWbtKqZ54tGROYVs"
    private const val CLIENTE_WEB = "259042180149-0d0ss6813v4o1np6qr021oqdqpd34nh3.apps.googleusercontent.com"
    private const val PEDACO = 900_000

    var email by mutableStateOf<String?>(null)
        private set
    var situacao by mutableStateOf("")
        private set

    /** A tela abre em "criar" ou em "entrar". */
    var criando by mutableStateOf(true)

    /** Mostra a tela de entrar ou criar conta. */
    var telaAberta by mutableStateOf(false)

    /** Quem criou a conta com senha confirma a exclusão digitando a senha. */
    val usaSenha: Boolean
        get() = pronta && FirebaseAuth.getInstance().currentUser?.providerData?.any { it.providerId == EmailAuthProvider.PROVIDER_ID } == true

    private var pronta = false
    private val escopo = MainScope()
    private val vez = Mutex()

    fun abrir(context: Context) {
        if (pronta) return
        runCatching {
            val opcoes = FirebaseOptions.Builder().setProjectId(PROJETO).setApplicationId(APP).setApiKey(CHAVE_PUBLICA).build()
            if (FirebaseApp.getApps(context).isEmpty()) FirebaseApp.initializeApp(context.applicationContext, opcoes)
            email = FirebaseAuth.getInstance().currentUser?.email
            pronta = true
        }
    }

    /** Chamado ao abrir e ao sair do app. Sem conta ou sem internet, não faz nada. */
    fun sincronizar() {
        if (!pronta || email == null) return
        escopo.launch { sincronizarAgora() }
    }

    private fun partes() = FirebaseFirestore.getInstance()
        .collection("usuarios").document(FirebaseAuth.getInstance().currentUser!!.uid).collection("partes")

    private suspend fun sincronizarAgora(): Boolean = vez.withLock {
        runCatching {
            situacao = "Sincronizando…"
            // Lê sempre do servidor: sem internet é melhor não gravar por cima.
            val guardadas = partes().get(Source.SERVER).esperar().documents.associateBy { it.id }
            val total = guardadas["0"]?.getLong("total")?.toInt() ?: 0
            val nuvem = if (total == 0) Dados(treinos = emptyList()) else {
                val bytes = ByteArrayOutputStream()
                repeat(total) { bytes.write(guardadas.getValue("$it").getBlob("dados")!!.toBytes()) }
                Repositorio.ler(GZIPInputStream(bytes.toByteArray().inputStream()).readBytes().decodeToString())
            }
            val antes = Repositorio.dados
            val enviar = Repositorio.receber(nuvem)
            // O que veio da nuvem também segue para o relógio.
            if (Repositorio.dados != antes) Repositorio.aoMudar?.invoke()
            if (enviar) {
                val saida = ByteArrayOutputStream()
                GZIPOutputStream(saida).use { it.write(Repositorio.exportar().encodeToByteArray()) }
                val bytes = saida.toByteArray()
                val pedacos = (bytes.indices step PEDACO).map { bytes.copyOfRange(it, minOf(it + PEDACO, bytes.size)) }
                val lote = FirebaseFirestore.getInstance().batch()
                pedacos.forEachIndexed { i, p -> lote.set(partes().document("$i"), mapOf("total" to pedacos.size, "dados" to Blob.fromBytes(p))) }
                (pedacos.size until total).forEach { lote.delete(partes().document("$it")) }
                lote.commit().esperar()
            }
            situacao = "Tudo salvo na nuvem."
        }.onFailure { situacao = "Sem sincronizar agora. Tento de novo depois." }.isSuccess
    }

    private suspend fun pedirGoogle(activity: Activity) {
        val pedido = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(CLIENTE_WEB).build()).build()
        val credencial = CredentialManager.create(activity).getCredential(activity, pedido).credential
        check(credencial is CustomCredential && credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
        val token = GoogleIdTokenCredential.createFrom(credencial.data).idToken
        FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(token, null)).esperar()
    }

    private fun motivo(e: Exception): String = when {
        e is FirebaseAuthWeakPasswordException -> "A senha precisa de pelo menos 6 caracteres."
        e is FirebaseAuthUserCollisionException -> "Já existe uma conta com este e-mail. Toque em Entrar."
        e is FirebaseAuthInvalidCredentialsException || e is FirebaseAuthInvalidUserException -> "E-mail ou senha incorretos."
        e is FirebaseNetworkException -> "Sem internet. Tente de novo."
        else -> "Não consegui agora. Tente de novo."
    }

    private suspend fun depoisDeEntrar(nome: String?) {
        email = FirebaseAuth.getInstance().currentUser?.email
        sincronizarAgora()
        if (Repositorio.dados.ajustes.nome.isBlank() && !nome.isNullOrBlank()) Acoes.ajustar { it.copy(nome = nome.trim().substringBefore(' ')) }
    }

    /** Entra ou cria a conta com e-mail e senha. Devolve o erro em português, ou null se deu certo. */
    suspend fun comSenha(context: Context, endereco: String, senha: String, criar: Boolean, nome: String = ""): String? {
        abrir(context)
        return try {
            val auth = FirebaseAuth.getInstance()
            if (criar) auth.createUserWithEmailAndPassword(endereco.trim(), senha).esperar()
            else auth.signInWithEmailAndPassword(endereco.trim(), senha).esperar()
            depoisDeEntrar(nome)
            null
        } catch (e: Exception) {
            motivo(e)
        }
    }

    suspend fun esqueciSenha(context: Context, endereco: String): String {
        abrir(context)
        return try {
            FirebaseAuth.getInstance().sendPasswordResetEmail(endereco.trim()).esperar()
            "Enviamos um e-mail para você criar outra senha."
        } catch (e: Exception) {
            motivo(e)
        }
    }

    /** Entra e já traz o que estiver na nuvem. */
    suspend fun entrar(activity: Activity): Boolean {
        abrir(activity)
        return try {
            pedirGoogle(activity)
            depoisDeEntrar(FirebaseAuth.getInstance().currentUser?.displayName)
            true
        } catch (e: GetCredentialCancellationException) {
            false
        } catch (e: Exception) {
            Repositorio.aviso = "Não consegui entrar. Verifique a internet e se há uma conta Google no celular."
            false
        }
    }

    fun sair() {
        FirebaseAuth.getInstance().signOut()
        email = null
        situacao = ""
    }

    /** Apaga a conta e a cópia na nuvem. O que está no celular continua. */
    suspend fun excluir(activity: Activity, senha: String = "") {
        try {
            val usuario = FirebaseAuth.getInstance().currentUser ?: return
            if (usaSenha) usuario.reauthenticate(EmailAuthProvider.getCredential(usuario.email!!, senha)).esperar()
            else pedirGoogle(activity)
            vez.withLock {
                partes().get(Source.SERVER).esperar().documents.forEach { it.reference.delete().esperar() }
                FirebaseAuth.getInstance().currentUser!!.delete().esperar()
            }
            sair()
            Repositorio.aviso = "Conta excluída. Os treinos deste celular continuam aqui."
        } catch (e: GetCredentialCancellationException) {
        } catch (e: Exception) {
            Repositorio.aviso = if (e is FirebaseAuthInvalidCredentialsException) "Senha incorreta." else "Não consegui excluir a conta agora. Tente de novo com internet."
        }
    }
}
