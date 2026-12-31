package com.ferrovelho.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

val HudBg = Color(0xE6161A20)
val HudLine = Color(0xFF3A414D)
val HudYellow = Color(0xFFFFC233)
val HudText = Color(0xFFF5F1E6)
val HudShape = RoundedCornerShape(10.dp)

/** Painel flutuante sobre o mapa: dinheiro, relógio e necessidades. */
@Composable
fun TopHud(g: GameState) {
    val ctx = LocalContext.current
    var snd by remember { mutableStateOf(Music.enabled) }
    Column(
        Modifier.fillMaxWidth().padding(6.dp).background(HudBg, HudShape).border(1.dp, HudLine, HudShape).padding(vertical = 6.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(brl(g.money), fontSize = 24.sp, fontWeight = FontWeight.Black, color = if (g.money >= 0) Color(0xFF5BE37D) else Color(0xFFFF6B6B))
                Text("Mercado ${(g.marketIndex() * 100).roundToInt()}% ${g.trendArrow()}", fontSize = 11.sp, color = HudText)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(String.format(Locale.ROOT, "%02d:%02d", g.minutes / 60, g.minutes % 60), fontSize = 24.sp, fontWeight = FontWeight.Black, color = HudYellow)
                Text("${g.dateText().substringBefore(" • ")}, dia ${g.day}", fontSize = 11.sp, color = HudText)
            }
            Text(
                if (snd) "🔊" else "🔇", fontSize = 18.sp,
                modifier = Modifier.clickable { snd = Music.toggle(ctx.applicationContext) }.padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
            )
        }
        NeedsBar(g)
        g.event?.let { Text("${it.title}: ${it.text}", Modifier.padding(horizontal = 10.dp), fontSize = 10.sp, color = HudYellow, maxLines = 2) }
    }
}

/** Aviso que some sozinho; toque fecha na hora. */
@Composable
fun Toast(g: GameState) {
    val msg = g.message
    if (msg.isEmpty()) return
    LaunchedEffect(msg) { delay(3000L + msg.length * 40L); g.message = "" }
    Text(
        msg, fontSize = 13.sp, color = HudText,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
            .background(HudBg, HudShape).border(2.dp, HudYellow, HudShape).clickable { g.message = "" }.padding(10.dp),
    )
}

/** Botão de andar: segura enquanto o dedo estiver na tela, mesmo escorregando para fora, e vibra ao tocar. */
@Composable
fun DrivePad(side: Int, onHold: (Boolean) -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val hold by rememberUpdatedState(onHold)
    Box(
        Modifier.size(width = 92.dp, height = 72.dp)
            .background(if (pressed) HudYellow else Color(0xFF262C36), RoundedCornerShape(16.dp))
            .border(BorderStroke(2.dp, HudYellow), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pressed = true
                    hold(true)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    try {
                        do {
                            val e = awaitPointerEvent()
                        } while (e.changes.any { it.id == down.id && it.pressed })
                    } finally {
                        pressed = false
                        hold(false)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(if (side < 0) "◀" else "▶", fontSize = 30.sp, color = if (pressed) Color(0xFF161A20) else HudYellow)
    }
}

/** Atalho do painel: ícone grande com nome embaixo. */
@Composable
fun RowScope.HudTile(icon: String, label: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).height(52.dp).alpha(if (enabled) 1f else 0.4f)
            .background(if (active) Color(0xFF4A3D14) else Color(0xFF20252E), HudShape)
            .border(1.dp, if (active) HudYellow else HudLine, HudShape)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        GameIcon(icon, 26.dp)
        Text(label, fontSize = 9.sp, color = HudText, maxLines = 1)
    }
}

/** Faixa de título das janelas, com listras de oficina. */
@Composable
fun GameHeader(title: String, sub: String, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color(0xFF20252E), HudShape).border(2.dp, HudYellow, HudShape)) {
        Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = HudYellow)
                Text(sub, fontSize = 11.sp, color = HudText)
            }
            androidx.compose.material3.TextButton(onClick = onClose) { Text("X", fontSize = 20.sp) }
        }
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).height(5.dp)) {
            var x = 0f
            while (x < size.width - size.height * 2) {
                drawLine(HudYellow, androidx.compose.ui.geometry.Offset(x, size.height), androidx.compose.ui.geometry.Offset(x + size.height, 0f), size.height)
                x += size.height * 3
            }
        }
    }
}

/** Painel com título usado dentro das janelas. */
@Composable
fun GameCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(Color(0xFF20252E), HudShape).border(1.dp, HudLine, HudShape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = HudYellow)
        content()
    }
}

@Composable
fun StatBox(label: String, value: String, modifier: Modifier) {
    Column(modifier.background(Color(0xFF12151B), HudShape).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HudText, maxLines = 1)
        Text(label, fontSize = 10.sp, color = HudYellow)
    }
}
