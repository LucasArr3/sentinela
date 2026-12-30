package com.lucasarr.treino

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lucasarr.treino.comum.R
import kotlinx.coroutines.launch

/** O símbolo do app, usado na entrada e no cadastro. */
@Composable
fun Marca(tamanho: Int) {
    Box(Modifier.size(tamanho.dp).background(Cores.destaque, RoundedCornerShape((tamanho * 0.28f).dp)), contentAlignment = Alignment.Center) {
        Icon(painterResource(R.drawable.ic_musculacao), null, Modifier.size((tamanho * 0.62f).dp), tint = Cores.sobre)
    }
}

/** Primeira abertura: criar conta, entrar ou seguir sem conta. */
@Composable
fun TelaBoasVindas(semConta: () -> Unit, entrou: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cores.destaque.copy(alpha = 0.22f), Color.Transparent, Color.Transparent)))
            .padding(horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Marca(96)
        Text("Treino", Modifier.padding(top = 20.dp), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            "Musculação e corrida,\nno celular e no relógio.",
            Modifier.padding(top = 8.dp), color = Cores.suave, fontSize = 17.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1.3f))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = { Conta.criando = true; Conta.telaAberta = true },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cores.destaque, contentColor = Cores.sobre),
            ) { Text("Criar conta", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            Button(
                onClick = { escopo.launch { if (Conta.entrar(context as Activity)) entrou() } },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF1F1F1F)),
            ) {
                Text("G", color = Color(0xFF4285F4), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(10.dp))
                Text("Continuar com Google", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { Conta.criando = false; Conta.telaAberta = true },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(27.dp),
            ) { Text("Já tenho conta", color = Color.White, fontSize = 16.sp) }
            TextButton(onClick = semConta) { Text("Usar sem conta", color = Cores.suave) }
        }
        Spacer(Modifier.height(18.dp))
    }
}
