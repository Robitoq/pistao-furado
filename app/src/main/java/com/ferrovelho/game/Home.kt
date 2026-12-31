package com.ferrovelho.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.sin
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

// =====================================================================================
//  CASA DO PERSONAGEM
//  À noite (a partir das 19h) o personagem pode chamar o táxi pra casa. O táxi leva,
//  ele dorme, o dia passa e ele acorda na manhã seguinte (8h), na porta de casa.
// =====================================================================================

/** A partir desse horário (19h) dá pra dormir. */
const val SLEEP_FROM = 19 * 60

/** Dá pra dormir à noite E de madrugada (o relógio passa da meia-noite sozinho, ninguém é obrigado a dormir). */
fun canSleep(m: Int): Boolean = m >= SLEEP_FROM || m < 6 * 60

@Composable
fun HomeDialog(g: GameState, onSleep: () -> Unit, onClose: () -> Unit) {
    val night = canSleep(g.minutes)
    val ctx = LocalContext.current
    val look = remember { loadProfile(ctx.getSharedPreferences("city", android.content.Context.MODE_PRIVATE))?.look ?: randomLook(kotlin.random.Random(1)) }
    var info by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(Modifier.fillMaxWidth(0.94f)) {
            Column(
                Modifier.padding(14.dp).heightIn(max = 660.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("🛏️ Seu quarto", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = HudYellow)
                Text("${g.dateText()}", fontSize = 12.sp)
                Bedroom(night, look)
                NeedBar("⚡ Energia", g.energy, Color(0xFFFFD54F))
                NeedBar("🍔 Fome", g.hunger, Color(0xFFFF8A65))
                NeedBar("💧 Sede", g.thirst, Color(0xFF4FC3F7))
                Text(
                    info.ifEmpty { if (night) "Já é noite. Sua cama tá te chamando..." else "Ainda é dia. Dá pra cochilar ou esperar anoitecer." },
                    fontSize = 13.sp, textAlign = TextAlign.Center,
                )
                if (night) BedOption("🌙", "Dormir até as 8h", "Começa um dia novo", true, onSleep)
                else BedOption("🌆", "Esperar anoitecer", "Pula o tempo até as 19h", true) { g.spendTime(SLEEP_FROM - g.minutes) }
                BedOption("😴", "Cochilar 2 horas", "+25 de energia", g.energy < 100.0) {
                    g.spendTime(120); g.energy = kotlin.math.min(100.0, g.energy + 25.0); info = "Que cochilo bom! Energia recuperada."
                }
                TextButton(onClick = onClose, Modifier.fillMaxWidth()) { Text("Levantar") }
            }
        }
    }
}

@Composable
private fun NeedBar(label: String, value: Double, color: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(96.dp), fontSize = 12.sp)
        LinearProgressIndicator(progress = { (value / 100.0).toFloat().coerceIn(0f, 1f) }, Modifier.weight(1f).height(8.dp), color = color)
        Text("${value.toInt()}%", Modifier.width(44.dp), fontSize = 12.sp, textAlign = TextAlign.End)
    }
}

@Composable
private fun BedOption(icon: String, title: String, sub: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.4f).background(Color(0xFF20252E), HudShape)
            .border(2.dp, HudYellow, HudShape).clickable(enabled = enabled, onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(icon, fontSize = 24.sp, modifier = Modifier.padding(end = 12.dp))
        Column {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = HudYellow)
            Text(sub, fontSize = 11.sp, color = HudText)
        }
    }
}

/** Quarto em pixels, animado: estrelas piscando, lua, abajur aceso e o seu personagem na cama. */
@Composable
private fun Bedroom(night: Boolean, look: Look) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { val start = withFrameNanos { it }; while (true) t = (withFrameNanos { it } - start) / 1e9f }
    Canvas(Modifier.fillMaxWidth().height(180.dp)) {
        val u = size.width / 160f
        val hh = size.height / u
        val floor = hh * 0.7f
        fun r(c: Color, x: Float, y: Float, w: Float, h: Float) = drawRect(c, Offset(x * u, y * u), Size(w * u + 0.5f, h * u + 0.5f))
        r(if (night) Color(0xFF2F2850) else Color(0xFFF1D9B5), 0f, 0f, 160f, floor)
        for (i in 0 until 16) r(Color(0x12FFFFFF), i * 10f + 4f, 0f, 2f, floor)                  // papel de parede
        r(Color(0xFF6D4C41), 0f, floor, 160f, hh - floor)
        var j = floor + 6f
        while (j < hh) { r(Color(0x30000000), 0f, j, 160f, 0.8f); j += 6f }
        r(Color(0xFF4E342E), 0f, floor, 160f, 2f)
        // janela com cortinas
        r(Color(0xFFF4EBDD), 101f, 8f, 44f, 40f)
        r(if (night) Color(0xFF0B1030) else Color(0xFF90CAF9), 104f, 11f, 38f, 34f)
        if (night) {
            drawCircle(Color(0xFFF5F5DC), 6f * u, Offset(130f * u, 21f * u))
            for (k in 0..6) if (sin(t * 2f + k * 1.9f) > -0.4f) r(Color.White, 107f + (k * 17) % 32, 14f + (k * 11) % 27, 1.2f, 1.2f)
        } else {
            drawCircle(Color(0xFFFFE082), 6f * u, Offset(130f * u, 21f * u))
            r(Color.White, 108f + (t * 2f) % 20f, 32f, 12f, 4f)
        }
        r(Color(0xFFF4EBDD), 122f, 11f, 2f, 34f)
        r(Color(0xFFB23A48), 96f, 6f, 9f, 46f); r(Color(0xFFB23A48), 141f, 6f, 9f, 46f); r(Color(0xFF5D4037), 94f, 4f, 58f, 3f)
        // tapete, criado-mudo e abajur
        drawOval(Color(0xFFC62828), Offset(92f * u, (floor + 8f) * u), Size(60f * u, 14f * u))
        r(Color(0xFF8D6E63), 80f, floor - 12f, 13f, 14f); r(Color(0xFF5D4037), 82f, floor - 7f, 9f, 1f)
        if (night) drawCircle(Color(0x33FFD54F), 20f * u, Offset(86.5f * u, (floor - 19f) * u))
        r(Color(0xFF5D4037), 85.5f, floor - 17f, 2f, 5f); r(Color(0xFFFFD54F), 81f, floor - 25f, 11f, 8f)
        // cama, travesseiro, personagem e coberta por cima
        r(Color(0xFF5D4037), 6f, floor - 36f, 6f, 44f); r(Color(0xFF5D4037), 8f, floor - 6f, 70f, 10f)
        r(Color(0xFFECEFF1), 12f, floor - 14f, 64f, 9f)
        r(Color(0xFFFFFFFF), 13f, floor - 21f, 20f, 9f)
        val c = 1.45f * u
        val breathe = sin(t * 2f) * 0.6f
        clipRect(0f, 0f, size.width, (floor - 13f) * u) {
            drawChar(look, 16f * u, (floor - 39f) * u, c, false, 0f, 0f, Pose(closed = night), shadow = false)
        }
        r(Color(0xFF1E88E5), 14f, floor - 15f - breathe, 62f, 13f + breathe)
        r(Color(0xFFBBDEFB), 14f, floor - 15f - breathe, 62f, 3f)
        r(Color(0xFF1565C0), 14f, floor - 4f, 62f, 2f)
        r(Color(0xFF5D4037), 76f, floor - 18f, 4f, 26f)
        if (night) for (k in 0..2) {                                                               // Z Z Z
            val p = (t * 0.4f + k / 3f) % 1f
            val x = 40f + p * 22f; val y = floor - 34f - p * 24f; val s = 3f + p * 3f
            val col = Color.White.copy(alpha = 1f - p)
            r(col, x, y, s, 1.2f); r(col, x, y + s, s, 1.2f)
            drawLine(col, Offset((x + s) * u, (y + 0.6f) * u), Offset(x * u, (y + s + 0.6f) * u), 1.2f * u)
        }
    }
}

/**
 * Cena de ir pra casa de táxi, dormir e acordar. Cobre a tela inteira.
 * Quando termina, o relógio já foi até as 8h (g.nextDay avança o tempo de verdade) e chama onDone.
 */
@Composable
fun SleepScene(g: GameState, pname: String, female: Boolean, fromTaxi: Boolean, onDone: () -> Unit) {
    var step by remember { mutableIntStateOf(if (fromTaxi) 0 else 1) }
    val done by rememberUpdatedState(onDone)

    LaunchedEffect(Unit) {
        if (fromTaxi) {
            Voice.speak("Moço, me leva pra casa, por favor.", if (female) 1.3f else 0.95f)
            delay(2200)
        }
        step = 1
        delay(1600)
        step = 2
        delay(3600)
        g.nextDay()
        step = 3
        delay(2800)
        done()
    }

    val light by animateFloatAsState(if (step == 3) 1f else 0f, tween(1400), label = "light")
    val bg = lerp(Color(0xFF05071A), Color(0xFFFFE0B2), light)
    val fg = lerp(Color.White, Color(0xFF3E2723), light)

    val inf = rememberInfiniteTransition(label = "sleep")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse), label = "pulse")

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().background(bg), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    0 -> {
                        Text("", fontSize = 64.sp, modifier = Modifier.alpha(0.6f + 0.4f * pulse))
                        Text("Chamando o táxi...", fontSize = 20.sp, color = fg, fontWeight = FontWeight.Bold)
                        Text("Indo pra casa", fontSize = 14.sp, color = fg)
                    }
                    1 -> {
                        Text("", fontSize = 64.sp)
                        Text("Chegando em casa...", fontSize = 20.sp, color = fg, fontWeight = FontWeight.Bold)
                    }
                    2 -> {
                        Text("", fontSize = 64.sp)
                        Text("Zzz...", fontSize = 28.sp, color = fg, modifier = Modifier.alpha(0.35f + 0.65f * pulse))
                        Text("Dormindo...", fontSize = 14.sp, color = fg)
                    }
                    else -> {
                        Text("", fontSize = 64.sp)
                        Text("Bom dia, $pname!", fontSize = 24.sp, color = fg, fontWeight = FontWeight.Bold)
                        Text("Dia ${g.day} • 08:00", fontSize = 14.sp, color = fg)
                        Text("Você dormiu bem. Os ferros-velhos têm carros novos!", fontSize = 13.sp, color = fg, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** Tarifa do táxi (mesma conta dos outros destinos). */
fun taxiFare(dist: Float): Int = (dist / 25f).toInt().coerceIn(10, 120)

/** Minutos de viagem. */
fun taxiMinutes(dist: Float): Int = (dist / 12f).toInt().coerceIn(5, 90)
