package com.ferrovelho.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Personagem trabalhando. Na mecânica ele passa por três posições conforme o serviço anda:
 * deitado embaixo do carro, debruçado no capô e agachado na roda. Nos outros empregos, abaixa e levanta.
 */
fun DrawScope.drawWorker(look: Look, sh: Shift, px: Float, cam: Float, s: Float, t: Float) {
    val left = (px - 6f - cam) * s
    val top = (115f - 26f) * s
    val feet = Offset(left + 6f * s, 115f * s)
    val steel = Color(0xFFC9D0DA)
    fun arm(from: Offset, to: Offset) {
        drawLine(Color(0xFF1C1420), from, to, 2.6f * s, StrokeCap.Round)
        drawLine(CSKIN[look.skin], from, to, 1.6f * s, StrokeCap.Round)
        drawLine(steel, to, to + Offset(2.6f * s, -1.4f * s), 1.1f * s, StrokeCap.Round)
        drawCircle(steel, 1.1f * s, to + Offset(2.6f * s, -1.4f * s))
    }
    val swing = sin(t * 9f)
    if (sh.job.id != "mecanico") {
        val bend = abs(sin(t * 3f))
        withTransform({ rotate(bend * 16f, feet) }) { drawChar(look, left, top, s, false, 0f, 0f) }
        return
    }
    when ((sh.progress * 3f).toInt().coerceIn(0, 2)) {
        0 -> {   // debaixo do carro, deitado no carrinho, só as pernas aparecendo
            val lie = Offset(left - 4f * s, 114f * s)
            drawRect(Color(0xFF30343B), Offset(lie.x - 2f * s, 115f * s), Size(24f * s, 1.6f * s))
            for (k in floatArrayOf(0f, 20f)) drawCircle(Color(0xFF15171C), 1.2f * s, Offset(lie.x + k * s, 117f * s))
            withTransform({ rotate(-90f, lie) }) { drawChar(look, lie.x - 2f * s, lie.y - 25f * s, s, false, 0f, 0f) }
            arm(Offset(lie.x + 17f * s, 110f * s), Offset(lie.x + (20f + swing) * s, (105f + swing * 1.5f) * s))
        }
        1 -> {   // debruçado mexendo no motor, capô aberto
            drawLine(Color(0xFF8A93A0), Offset(left + 13f * s, 101f * s), Offset(left + 26f * s, 90f * s), 2f * s, StrokeCap.Round)
            withTransform({ rotate(26f, feet) }) { drawChar(look, left, top, s, false, 0f, 0f) }
            arm(Offset(left + 13f * s, 101f * s), Offset(left + (18f + swing * 1.5f) * s, (105f + abs(swing) * 2f) * s))
        }
        else -> {   // agachado apertando a roda
            withTransform({ scale(1f, 0.7f, feet) }) { drawChar(look, left, top, s, false, 0f, 0f) }
            val hub = Offset(left + 17f * s, 111f * s)
            drawCircle(Color(0xFF17131F), 4.5f * s, hub)
            drawCircle(steel, 2.2f * s, hub)
            arm(Offset(left + 8f * s, 106f * s), hub + Offset(-2f * s, swing * 2f * s))
        }
    }
}

/** Cena do casal, com animação de abraço e de beijo. */
@Composable
fun LoveScene(me: Look, partner: String) {
    var kind by remember { mutableIntStateOf(0) }
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(kind) {
        time = 0f
        if (kind == 0) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (time < 3f) time = (withFrameNanos { it } - start) / 1e9f
        kind = 0
    }
    val seed = partner.hashCode() and 0xFFFF
    val other = Look(!me.female, seed % CSKIN.size, if (me.female) 0 else 1, seed / 7 % CHAIR.size, 0, seed / 3 % CTOP.size, 0, seed / 11 % CBOT.size, 0, false)
    Canvas(Modifier.fillMaxWidth().height(170.dp)) {
        val c = size.height / 34f
        val mid = size.width / 2f
        val ground = size.height - 3f * c
        drawRect(Color(0xFF2B2450), size = size)
        drawRect(Color(0xFF3E6B45), Offset(0f, ground - c), Size(size.width, 4f * c))
        val near = if (kind == 0) 0f else (time / 0.7f).coerceAtMost(1f)
        val gap = (14f - near * (if (kind == 2) 10.5f else 8f)) * c
        val lean = if (kind == 2) near * 9f else near * 3f
        val y = ground - 25f * c
        val a = mid - gap / 2f - 6f * c
        val b = mid + gap / 2f - 6f * c
        withTransform({ rotate(lean, Offset(a + 6f * c, ground)) }) { drawChar(me, a, y, c, false, 0f, 0f) }
        withTransform({ rotate(-lean, Offset(b + 6f * c, ground)) }) { drawChar(other, b, y, c, true, 0f, 0f) }
        if (kind == 1 && near > 0.8f) {   // braços envolvendo o outro
            val h = y + 13f * c
            drawLine(CSKIN[me.skin], Offset(a + 8f * c, h), Offset(b + 8f * c, h + c), 1.8f * c, StrokeCap.Round)
            drawLine(CSKIN[other.skin], Offset(b + 4f * c, h + 2f * c), Offset(a + 4f * c, h + 3f * c), 1.8f * c, StrokeCap.Round)
        }
        if (kind != 0 && near >= 1f) for (i in 0 until 7) {
            val age = (time * 0.7f + i * 0.143f) % 1f
            val x = mid + sin(i * 2.4f + time * 3f) * 5f * c
            val hy = y + (2f - age * 9f) * c
            val red = Color(0xFFFF5470).copy(alpha = 1f - age)
            drawCircle(red, c, Offset(x - 0.8f * c, hy))
            drawCircle(red, c, Offset(x + 0.8f * c, hy))
            drawLine(red, Offset(x - 1.2f * c, hy + 0.5f * c), Offset(x, hy + 2f * c), c, StrokeCap.Round)
            drawLine(red, Offset(x + 1.2f * c, hy + 0.5f * c), Offset(x, hy + 2f * c), c, StrokeCap.Round)
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ kind = 1 }, Modifier.weight(1f), enabled = kind == 0) { Text("Abraçar") }
        OutlinedButton({ kind = 2 }, Modifier.weight(1f), enabled = kind == 0) { Text("Beijar") }
    }
}
