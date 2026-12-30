package com.ferrovelho.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlin.math.abs

/** Um destino do táxi. [spot] mede a distância; [arrive] é onde o passageiro desce. */
class Ride(val icon: String, val name: String, val spot: Float, val arrive: Float, val fare: Int, val minutes: Int)

/** App de táxi: mostra onde você está, os destinos do mais perto ao mais longe e o carro chegando. */
@Composable
fun TaxiApp(here: String, px: Float, money: Int, rides: List<Ride>, onClose: () -> Unit, onGo: (Ride) -> Unit) {
    var called by remember { mutableStateOf<Ride?>(null) }
    var wait by remember { mutableStateOf(0f) }
    val go by rememberUpdatedState(onGo)
    LaunchedEffect(called) {
        val ride = called ?: return@LaunchedEffect
        while (wait < 1f) { delay(50); wait += 0.02f }
        go(ride)
    }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.background(HudBg, HudShape).border(2.dp, HudYellow, HudShape).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameIcon("taxi", 36.dp)
                Text("Táxi Pistão", Modifier.weight(1f).padding(start = 8.dp), fontSize = 20.sp, fontWeight = FontWeight.Black, color = HudYellow)
                TextButton(onClick = onClose) { Text("Fechar") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameIcon("local", 22.dp)
                Text("Você está em $here", Modifier.padding(start = 6.dp), fontSize = 13.sp, color = HudText)
            }
            val ride = called
            if (ride != null) {
                Text("Carro a caminho para ${ride.name}", fontSize = 15.sp, color = HudText)
                Box(Modifier.fillMaxWidth(wait.coerceIn(0.12f, 1f)), contentAlignment = Alignment.CenterEnd) { GameIcon("taxi", 40.dp) }
                LinearProgressIndicator(progress = { wait.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Text("Feche para cancelar. Você só paga quando o carro chegar.", fontSize = 11.sp, color = HudText)
            } else {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (d in rides.sortedBy { abs(px - it.spot) }) {
                        val ok = money >= d.fare || d.icon == "casa"
                        Row(
                            Modifier.fillMaxWidth().border(1.dp, HudLine, HudShape).clickable(enabled = ok) { called = d }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GameIcon(d.icon, 28.dp)
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(d.name, fontSize = 14.sp, color = HudText, fontWeight = FontWeight.Bold)
                                Text("${d.minutes} min de viagem", fontSize = 11.sp, color = HudText)
                            }
                            Text(brl(d.fare), fontSize = 14.sp, fontWeight = FontWeight.Black, color = if (ok) HudYellow else HudLine)
                        }
                    }
                }
            }
        }
    }
}
