package com.ferrovelho.game

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

const val PHARMA_X = 10300f
const val DEALER_X = 11600f

private fun DrawScope.box(c: Long, x: Float, y: Float, w: Float, h: Float, u: Float, ox: Float = 0f) =
    drawRect(Color(c), Offset(ox + x * u, y * u), Size(w * u + 0.8f, h * u + 0.8f))

/** Fachadas da farmácia e da concessionária, e o galpão da mecânica durante o serviço. */
fun DrawScope.drawExtras(g: GameState, cam: Float, s: Float, p: Paint) {
    fun r(c: Long, x: Float, y: Float, w: Float, h: Float) = box(c, x - cam, y, w, h, s)
    fun near(x: Float) = x + 130f > cam && x - 130f < cam + VIEW_W
    if (near(PHARMA_X)) {
        val x = PHARMA_X
        r(0xFFEFF3F1, x - 38f, 56f, 76f, 48f); r(0xFF12805C, x - 40f, 52f, 80f, 6f)
        r(0xFFFFFFFF, x - 30f, 39f, 60f, 12f); label(p, "FARMÁCIA", x, 47.5f, cam, s, 7f, 0xFF12805C.toInt())
        r(0xFF8FD3FF, x - 32f, 74f, 38f, 22f); r(0xFF12805C, x - 17f, 78f, 6f, 14f); r(0xFF12805C, x - 21f, 82f, 14f, 6f)
        r(0xFF8FD3FF, x + 14f, 76f, 16f, 28f)
    }
    if (near(DEALER_X)) {
        val x = DEALER_X
        r(0xFF26303F, x - 70f, 56f, 140f, 48f); r(0xFFFFC233, x - 72f, 52f, 144f, 5f)
        r(0xFF161A20, x - 44f, 37f, 88f, 14f); label(p, "CONCESSIONÁRIA", x, 46.5f, cam, s, 7f, 0xFFFFC233.toInt())
        r(0xFFBFE3F2, x - 64f, 66f, 128f, 36f)
        for (k in 0..4) r(0xFF26303F, x - 64f + k * 31.5f, 66f, 2f, 36f)
        for ((i, dx) in floatArrayOf(-55f, 12f).withIndex()) {
            val c = if (i == 0) 0xFFE5484D else 0xFF2D6BD8
            r(c, x + dx, 88f, 42f, 9f); r(c, x + dx + 9f, 81f, 21f, 8f); r(0xFF8FD3FF, x + dx + 12f, 83f, 15f, 5f)
            r(0xFF15171C, x + dx + 5f, 94f, 9f, 7f); r(0xFF15171C, x + dx + 29f, 94f, 9f, 7f)
        }
    }
    val sh = g.shift ?: return
    if (sh.job.id != "mecanico" || !near(sh.carX)) return
    val x = sh.carX
    r(0xFF6F7782, x - 115f, 46f, 235f, 68f); r(0xFF2B3038, x - 118f, 40f, 241f, 8f)        // galpão
    for (k in 0..11) r(0xFF666E79, x - 110f + k * 20f, 48f, 2f, 66f)
    for (k in 0..3) { r(0xFFF5F1E6, x - 90f + k * 55f, 50f, 22f, 2f) }                       // lâmpadas
    r(0xFF3B3F45, x - 58f, 62f, 40f, 22f)                                                   // painel de ferramentas
    for (k in 0..6) r(longArrayOf(0xFFE5484D, 0xFFFFC233, 0xFFB0BEC5)[k % 3], x - 55f + k * 5.2f, 65f, 2f, 14f)
    for (k in 0..2) { r(0xFF5D4037, x + 62f, 68f + k * 14f, 46f, 2f); for (j in 0..3) r(0xFF22252B, x + 65f + j * 11f, 59f + k * 14f, 8f, 9f) } // estoque
    r(0xFFFFC233, x - 34f, 64f, 4f, 50f); r(0xFFFFC233, x + 34f, 64f, 4f, 50f)             // elevador
    r(0xFFC62828, x - 108f, 92f, 24f, 22f); r(0xFF222222, x - 105f, 86f, 12f, 6f)          // caixa
    label(p, "MECÂNICA", x, 58f, cam, s, 7f, 0xFFFFFFFF.toInt())
    val now = System.nanoTime() / 1_000_000L
    if (now % 2400L < 900L) {
        val origin = Offset((x + 24f - cam) * s, 100f * s)
        drawCircle(Color(0x66FFE9A8), 5f * s, origin)
        for (i in 0 until 14) {
            val age = ((now + i * 67L) % 450L) / 450f
            val vx = ((i * 37 % 21) - 10) * 1.3f
            val at = Offset(origin.x + vx * age * s, origin.y + (-14f * age + 30f * age * age) * s)
            drawRect(if (i % 3 == 0) Color.White else Color(0xFFFFB02E), at, Size(s, s), alpha = 1f - age)
        }
    }
}

/** Farmácia: balcão, prateleiras de remédios e itens que recuperam o personagem. */
@Composable
fun PharmacyDialog(g: GameState, onClose: () -> Unit) {
    var info by remember { mutableStateOf("Precisa de quê?") }
    fun buy(price: Int, energy: Double, water: Double) {
        if (g.money < price) { info = "Falta dinheiro."; return }
        g.money -= price
        g.energy = min(100.0, g.energy + energy)
        g.thirst = min(100.0, g.thirst + water)
        g.spendTime(5); g.save()
        info = "Prontinho, melhoras!"
    }
    FullDialog("Farmácia", g, onClose) {
        Canvas(Modifier.fillMaxWidth().height(200.dp)) {
            val u = size.width / 32f
            box(0xFFE9F2EE, 0f, 0f, 32f, 18f, u)
            for (row in 0..2) {
                box(0xFFB7C4BF, 1f, 4f + row * 3.5f, 30f, 0.4f, u)
                for (k in 0 until 24) box(longArrayOf(0xFF2D6BD8, 0xFFE5484D, 0xFF12805C, 0xFFF29D38, 0xFF9B6BD8)[(k * 3 + row) % 5], 1.4f + k * 1.22f, 2f + row * 3.5f, 0.8f, 2f, u)
            }
            box(0xFF12805C, 14.5f, 0.3f, 3f, 1f, u); box(0xFF12805C, 15.5f, 0f, 1f, 1.6f, u)
            box(0xFF12805C, 5f, 12f, 22f, 5f, u); box(0xFFFFFFFF, 4.5f, 11.5f, 23f, 0.8f, u)
            for (k in 0..15) box(0xFFCFDAD6, k * 2f, 17f, 1f, 3f, u)
        }
        Text(info, fontSize = 14.sp)
        for ((name, v) in listOf("Vitamina: +20 de energia" to Triple(18, 20.0, 0.0), "Energético: +35 de energia" to Triple(30, 35.0, 10.0), "Soro: +45 de água" to Triple(12, 0.0, 45.0))) {
            OutlinedButton({ buy(v.first, v.second, v.third) }, Modifier.fillMaxWidth()) { Text("$name, ${brl(v.first)}") }
        }
    }
}

/** Concessionária: carros novos expostos no salão, com escolha de cor. */
@Composable
fun DealerDialog(g: GameState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val set = remember { CitySprites.get(ctx).veh }
    var model by remember { mutableIntStateOf(0) }
    var color by remember { mutableIntStateOf(0) }
    var tab by remember { mutableIntStateOf(0) }
    val order = remember(tab) {
        CATALOG.indices.filter {
            val c = CATALOG[it]
            c.body.pk >= 0 && when (tab) { 0 -> c.base < 250000; else -> c.base >= 250000 }
        }.sortedBy { CATALOG[it].base }
    }
    val mi = order[model.coerceAtMost(order.lastIndex)]
    val car = CATALOG[mi]
    val price = car.base + car.base / 10
    FullDialog("Concessionária", g, onClose) {
        Canvas(Modifier.fillMaxWidth().height(180.dp)) {
            val u = size.width / 32f
            box(0xFF26303F, 0f, 0f, 32f, 18f, u)
            for (k in 0..3) box(0xFFBFE3F2, 1f + k * 8f, 1f, 6f, 6f, u)
            box(0xFFD9DDE3, 0f, 12f, 32f, 8f, u); box(0xFF9AA2AD, 3f, 13f, 26f, 1.2f, u)
            val k = size.width / 70f
            withTransform({ translate(4f * k, size.height * 0.75f - 24f * k); scale(k, k, Offset.Zero) }) {
                drawVeh(set, carSpriteFor(car.body), Color(PAINTS[color].second), emptyList(), List(5) { 100 }, 0f, null, 0f, 0f)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Nacionais e populares", "Luxo").forEachIndexed { i, n -> FilterChip(tab == i, { tab = i; model = 0 }, { Text(n) }) }
        }
        Text("${car.fullName} ${car.to}", fontSize = 20.sp)
        Text("${brl(price)}, zero quilômetro", fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ model = (model + order.size - 1) % order.size }, Modifier.weight(1f)) { Text("Anterior") }
            OutlinedButton({ model = (model + 1) % order.size }, Modifier.weight(1f)) { Text("Próximo") }
        }
        OutlinedButton({ color = (color + 1) % PAINTS.size }, Modifier.fillMaxWidth()) { Text("Trocar cor") }
        if (g.message.isNotEmpty()) Text(g.message, fontSize = 13.sp)
        Button({ g.buyNew(mi, color, price) }, Modifier.fillMaxWidth(), enabled = g.money >= price) { Text(if (g.money >= price) "Comprar" else "Falta dinheiro") }
    }
}

/** Escolha do carro para dirigir: cada um aparece desenhado, com a velocidade. */
@Composable
fun CarPickDialog(g: GameState, onPick: (Int) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val set = remember { CitySprites.get(ctx).veh }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GameHeader("Qual carro vai dirigir?", "Garagem: ${g.garage.size} de ${g.slots}", onClose)
            Column(
                Modifier.fillMaxWidth().heightIn(max = 460.dp).background(HudBg, HudShape).verticalScroll(rememberScrollState()).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (g.garage.isEmpty()) {
                    GameIcon("garagem", 72.dp)
                    Text("Sua garagem está vazia. Compre um carro num ferro-velho ou na concessionária.", color = HudText)
                }
                g.garage.forEach { car ->
                    Column(Modifier.fillMaxWidth().border(1.dp, HudLine, HudShape).clickable { onPick(car.id) }.padding(8.dp)) {
                        Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                            val k = size.height / 30f
                            withTransform({ translate((size.width - 62f * k) / 2f, 3f * k); scale(k, k, Offset.Zero) }) {
                                drawVeh(set, carSpriteFor(CATALOG[car.model].body), Color(PAINTS[car.color].second), car.tuning, car.cond, 0f, null, 0f, 0f)
                            }
                        }
                        Text("${CATALOG[car.model].fullName} ${car.year}", fontSize = 15.sp, color = HudText)
                        Text("${(carStreetSpeed(car) * 0.5f).toInt()} km/h • toque para dirigir", fontSize = 11.sp, color = HudYellow)
                    }
                }
            }
        }
    }
}
