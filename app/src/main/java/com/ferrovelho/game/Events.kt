package com.ferrovelho.game

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/** Chove em cerca de 1 a cada 4 dias. */
fun rainy(day: Int) = Random(day * 7919).nextInt(4) == 0

fun DrawScope.rain(day: Int, t: Float) {
    if (!rainy(day)) return
    drawRect(Color(0x33223344))
    for (i in 0 until 90) {
        val x = (i * 137.5f + t * 90f) % size.width
        val y = (i * 251.3f + t * 1400f) % size.height
        drawLine(Color(0x88BFD8FF), Offset(x, y), Offset(x - 6f, y + 26f), 2f)
    }
}

private class Mission(val who: String, val wanted: String, val pay: Int)

private val MISSIONS = listOf(
    Mission("Tião", "Kombi", 42000), Mission("Dona Cida", "Fusca", 30000), Mission("Colecionador Raul", "Maverick", 110000),
    Mission("Seu Jorge", "Chevette", 24000), Mission("Marina", "Gol", 32000), Mission("Doutor Paulo", "Opala", 68000),
)

/** Missões, leilão, concurso de tuning e lava-rápido. Cada um libera uma vez por dia do jogo. */
@Composable
fun EventsDialog(g: GameState, onClose: () -> Unit) {
    val prefs = LocalContext.current.getSharedPreferences("eventos", Context.MODE_PRIVATE)
    var tick by remember { mutableIntStateOf(0) }
    var info by remember { mutableStateOf("") }
    var bid by remember { mutableIntStateOf(0) }
    fun done(k: String) = tick >= 0 && prefs.getInt(k, -1) == g.day
    fun mark(k: String) { prefs.edit().putInt(k, g.day).apply(); tick++ }

    FullDialog("Eventos da cidade", g, onClose) {
        if (rainy(g.day)) Text("Hoje o tempo é de chuva.", fontSize = 13.sp)
        if (info.isNotEmpty()) Text(info, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

        // missão: avança só quando entregue
        val step = prefs.getInt("missao", 0)
        val m = MISSIONS[step % MISSIONS.size]
        val car = g.garage.firstOrNull { CATALOG[it.model].name.startsWith(m.wanted) && it.cond.average() >= 60 }
        Text("Missão", fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text("${m.who} quer um ${m.wanted} em bom estado (média 60%). Paga ${brl(m.pay)}.")
        Button({
            if (car != null && g.deliver(car.id, m.pay)) { prefs.edit().putInt("missao", step + 1).apply(); tick++; info = "${m.who} adorou o carro!" }
        }, enabled = car != null && tick >= 0, modifier = Modifier.fillMaxWidth()) { Text(if (car != null) "Entregar ${CATALOG[car.model].fullName}" else "Você ainda não tem esse carro") }

        // leilão: um carro por dia, de vez em quando um raro
        val r = Random(g.day * 31 + 5)
        val rare = r.nextInt(5) == 0
        val pool = CATALOG.indices.filter { CATALOG[it].body.pk >= 0 && CATALOG[it].base < 200000 }
        val mi = pool[r.nextInt(pool.size)]
        val rival = (CATALOG[mi].base * (0.45 + r.nextDouble() * 0.45)).toInt()
        val offer = CATALOG[mi].base * (40 + bid * 10) / 100
        Text("Leilão do dia", fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text((if (rare) "RARO, de garagem: " else "") + CATALOG[mi].fullName + ". O estado só aparece depois da compra.")
        if (done("leilao")) Text("O leilão de hoje já acabou.") else {
            Text("Seu lance: ${brl(offer)}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ bid = (bid + 1) % 7 }, Modifier.weight(1f)) { Text(if (bid == 6) "Voltar ao mínimo" else "Aumentar") }
                Button({
                    if (offer < rival) { info = "Outro comprador levou. Volte amanhã."; mark("leilao") }
                    else {
                        val cond = List(5) { if (rare) r.nextInt(70, 96) else r.nextInt(15, 85) }
                        if (g.winCar(mi, r.nextInt(CATALOG[mi].from, CATALOG[mi].to + 1), r.nextInt(PAINTS.size), cond, offer)) { info = "Arrematado! Veja na garagem."; mark("leilao") }
                        else info = g.message
                    }
                }, Modifier.weight(1f), enabled = g.money >= offer) { Text("Dar lance") }
            }
        }

        // concurso de tuning
        Text("Concurso de tuning", fontSize = 18.sp, fontWeight = FontWeight.Black)
        val best = g.garage.maxByOrNull { it.tuning.distinct().size * 8 + it.cond.average() * 0.4 }
        val score = best?.let { (it.tuning.distinct().size * 8 + it.cond.average() * 0.4).toInt() } ?: 0
        Text("Inscrição R$ 150. Sua melhor nota: $score. Com 90 ou mais, ganha R$ 2.000; com 65, ganha R$ 600.")
        Button({
            val rivalScore = Random.nextInt(-8, 9)
            val total = score + rivalScore
            val prize = if (total >= 90) 2000 else if (total >= 65) 600 else 0
            g.money += prize - 150; g.spendTime(60); g.save(); mark("concurso")
            info = "Os jurados deram nota $total. " + if (prize > 0) "Prêmio: ${brl(prize)}." else "Não foi dessa vez."
        }, enabled = best != null && g.money >= 150 && !done("concurso"), modifier = Modifier.fillMaxWidth()) { Text("Participar") }

        // mecânicos contratados: só com oficina própria
        Text("Sua equipe", fontSize = 18.sp, fontWeight = FontWeight.Black)
        val team = prefs.getInt("mecanicos", 0)
        if (!g.ownShop) Text("Compre a oficina para contratar mecânicos.") else {
            Text("Mecânicos: $team de 3. Cada um deixa R$ 130 de lucro por dia trabalhado.")
            Button({
                g.money -= 1500; g.save(); prefs.edit().putInt("mecanicos", team + 1).apply(); mark("caixa")
                info = "Contratado! Ele começa a render amanhã."
            }, enabled = team < 3 && g.money >= 1500, modifier = Modifier.fillMaxWidth()) { Text("Contratar por R$ 1.500") }
            OutlinedButton({ g.money += team * 130; g.save(); mark("caixa"); info = "Caixa do dia: ${brl(team * 130)}." },
                Modifier.fillMaxWidth(), enabled = team > 0 && !done("caixa")) { Text("Recolher o caixa de hoje") }
        }

        // posto de combustível
        Text("Posto Pistão", fontSize = 18.sp, fontWeight = FontWeight.Black)
        val fuel = prefs.getFloat("tanque", 100f)
        val cost = ((100f - fuel) * 2).toInt()
        Text("Tanque em ${fuel.toInt()}%.")
        LinearProgressIndicator(progress = { fuel / 100f }, modifier = Modifier.fillMaxWidth())
        Button({ g.money -= cost; g.save(); prefs.edit().putFloat("tanque", 100f).apply(); tick++; info = "Tanque cheio." },
            enabled = cost > 0 && g.money >= cost, modifier = Modifier.fillMaxWidth()) { Text("Encher o tanque (${brl(cost)})") }

        // lava-rápido
        Text("Lava-rápido", fontSize = 18.sp, fontWeight = FontWeight.Black)
        Text("R$ 80: melhora a lataria e o interior em 3 pontos, uma vez por dia por carro.")
        for (c in g.garage) {
            OutlinedButton({ if (g.wash(c.id)) { mark("lava${c.id}"); info = "Carro lavado." } },
                Modifier.fillMaxWidth(), enabled = g.money >= 80 && !done("lava${c.id}")) { Text("Lavar ${CATALOG[c.model].fullName}") }
        }
    }
}
