package com.lucasarr.treino

import android.os.PowerManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val suave = Color(0xFF9AA0AC)

private fun relogio(s: Int) = "${s / 60}:${(s % 60).toString().padStart(2, '0')}"

/** Antes do remo: livre ou em séries. O que for escolhido fica guardado para a próxima vez. */
@Composable
fun EscolherRemo(comecar: (Intervalo?) -> Unit) {
    val i = Repositorio.dados.ajustes.remo
    fun mudar(novo: Intervalo) = Acoes.ajustar { it.copy(remo = novo) }
    Lista {
        titulo("Remo")
        item { Pilula("Remar livre", Modifier.fillMaxWidth(0.85f)) { comecar(null) } }
        titulo("Ou em séries")
        item { Cartao("Meta de cada série", if (i.porDistancia) "Distância" else "Tempo") { mudar(i.copy(porDistancia = !i.porDistancia)) } }
        item {
            if (i.porDistancia) Passo("Distância", "${i.metros} m") { mudar(i.copy(metros = (i.metros + 100 * it).coerceIn(100, 5000))) }
            else Passo("Tempo", relogio(i.segundos)) { mudar(i.copy(segundos = (i.segundos + 30 * it).coerceIn(30, 1800))) }
        }
        item { Passo("Descanso", relogio(i.descanso)) { mudar(i.copy(descanso = (i.descanso + 15 * it).coerceIn(15, 600))) } }
        item { Passo("Séries", "${i.series}") { mudar(i.copy(series = (i.series + it).coerceIn(1, 20))) } }
        item { Pilula("▶ Começar séries", Modifier.fillMaxWidth(0.85f), Color(Repositorio.dados.ajustes.corPrincipal)) { comecar(Repositorio.dados.ajustes.remo) } }
    }
}

@Composable
private fun Passo(rotulo: String, valor: String, mudar: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        @Composable
        fun Botao(sinal: String, direcao: Int) {
            Box(Modifier.size(40.dp).background(botao, CircleShape).clickable { mudar(direcao) }, contentAlignment = Alignment.Center) {
                Text(sinal, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        Botao("−", -1)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valor, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(rotulo, color = suave, fontSize = 10.sp)
        }
        Botao("+", 1)
    }
}

/** Durante as séries: o que falta, grande; um toque no resto da tela leva aos botões. */
@Composable
fun TelaSeries(i: Intervalo, segundos: Int, botoes: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val tela = LocalView.current
    DisposableEffect(Unit) {
        tela.keepScreenOn = true
        onDispose { tela.keepScreenOn = false }
    }
    val c = CardioEmAndamento
    val m = Intervalos.momento(i, segundos, c.marcas)
    val destaque = Color(Repositorio.dados.ajustes.corPrincipal)
    Column(
        Modifier.fillMaxSize().clickable(onClick = botoes).padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        if (m.fim) {
            Text("Séries concluídas", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(relogio(segundos), color = suave, fontSize = 13.sp)
            Pilula("Salvar", Modifier.fillMaxWidth(0.7f).padding(top = 8.dp), destaque) { c.terminar(context, salvar = true) }
            return@Column
        }
        Text(if (c.pausadoDesde > 0) "Pausado" else "Série ${m.serie} de ${i.series}", color = suave, fontSize = 13.sp)
        when {
            m.descansando -> {
                Text(relogio(m.resta), color = Color(Repositorio.dados.ajustes.corDoDescanso), fontSize = 50.sp, fontWeight = FontWeight.ExtraBold)
                Text("Descanso", color = Color.White, fontSize = 13.sp)
            }
            i.porDistancia -> {
                Text("${i.metros} m", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                Text(relogio(m.resta), color = suave, fontSize = 13.sp)
                Pilula("Feito", Modifier.fillMaxWidth(0.6f).padding(top = 6.dp), destaque) { c.marcar(context) }
            }
            else -> {
                Text(relogio(m.resta), color = Color.White, fontSize = 50.sp, fontWeight = FontWeight.ExtraBold)
                Text("Reme", color = destaque, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        c.fc?.let { Text("♥ $it", color = suave, fontSize = 12.sp) }
    }
}

/** Segura o processador durante as séries, para a vibração sair na hora com a tela apagada. */
fun travaDeSeries(context: android.content.Context): PowerManager.WakeLock =
    context.getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "treino:series")
