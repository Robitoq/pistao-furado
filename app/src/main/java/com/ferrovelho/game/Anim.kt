package com.ferrovelho.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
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

