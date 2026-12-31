package com.ferrovelho.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toPixelMap

/** Contorno da lataria de um carro: primeira e última linha pintada de cada coluna (-1 = vazia). */
class Shape2D(val top: IntArray, val bottom: IntArray)

private val shapes = java.util.WeakHashMap<ImageBitmap, Shape2D>()

fun shapeOf(body: ImageBitmap, w: Int, h: Int): Shape2D = shapes.getOrPut(body) {
    val px = body.toPixelMap()
    val top = IntArray(w) { -1 }
    val bottom = IntArray(w) { -1 }
    for (x in 0 until w) for (y in 0 until h) {
        if (px[x * body.width / w, y * body.height / h].alpha > 0.6f) {
            if (top[x] < 0) top[x] = y
            bottom[x] = y
        }
    }
    Shape2D(top, bottom)
}

private fun DrawScope.dot(c: Color, x: Int, y: Int, w: Int = 1, h: Int = 1) =
    drawRect(c, Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()))

private fun underWheel(x: Int, wx: IntArray, d: Int) = wx.any { x >= it - 1 && x <= it + d }

/** Aerofólio apoiado na própria traseira: no hatch sai do fim do teto, nos demais fica na tampa do porta-malas. */
fun DrawScope.spoiler(s: Shape2D, rear: Int, front: Int, dy: Int, paint: Color, hatch: Boolean) {
    val w = s.top.size
    val len = front - rear
    val edge = lerp(paint, Color.Black, 0.45f)
    val light = lerp(paint, Color.White, 0.25f)
    if (hatch) {
        var roof = 999
        for (x in rear until (rear + len / 2)) if (x in 0 until w && s.top[x] >= 0) roof = minOf(roof, s.top[x])
        val x0 = (rear until rear + len / 2).firstOrNull { it in 0 until w && s.top[it] in 0..roof + 1 } ?: return
        val y = s.top[x0] + dy
        dot(light, x0 - 4, y, 8)
        dot(paint, x0 - 5, y + 1, 7)
        dot(edge, x0 - 5, y + 2, 5)
    } else {
        val x0 = (rear + 1).coerceIn(0, w - 12)
        val span = (len / 6).coerceIn(8, 12)
        val deck = (x0..x0 + span).mapNotNull { s.top[it].takeIf { t -> t >= 0 } }.minOrNull() ?: return
        val y = deck + dy - 4
        for (px in intArrayOf(x0 + 2, x0 + span - 3)) {                    // suportes até a lataria
            val foot = s.top[px]
            if (foot >= 0) dot(Color(0xFF17131F), px, y + 2, 1, maxOf(1, foot + dy - y - 2))
        }
        dot(light, x0, y, span)
        dot(paint, x0 - 1, y + 1, span)
        dot(edge, x0 - 1, y + 2, span - 1)
        dot(edge, x0 - 2, y - 1, 2, 4)                                     // aba lateral
    }
}

/** Kit de para-choques: segue a borda de baixo da lataria (saia lateral, lâmina na frente, difusor atrás). */
fun DrawScope.bodyKit(s: Shape2D, rear: Int, front: Int, dy: Int, paint: Color, wx: IntArray, d: Int) {
    val skirt = lerp(paint, Color.Black, 0.55f)
    val black = Color(0xFF17131F)
    val zone = (front - rear) / 6
    for (x in rear..front) {
        if (x !in s.bottom.indices || underWheel(x, wx, d)) continue
        val b = s.bottom[x]
        if (b < 0) continue
        val y = b + dy
        val nose = x >= front - zone
        val tail = x <= rear + zone
        dot(skirt, x, y)
        dot(black, x, y + 1)
        if (nose) { dot(skirt, x, y - 1); dot(black, x, y + 2) }
        if (tail && (x - rear) % 3 == 0) dot(black, x, y + 2)              // aletas do difusor
    }
    val f = s.bottom.getOrElse(front - 1) { -1 }
    if (f >= 0) { dot(black, front - 2, f + dy + 2, 4); dot(Color(0xFFB0B6C0), front - 1, f + dy + 1, 2) }
}

/** Neon: tubo aceso sob o assoalho, entre as rodas, e a luz espalhada no asfalto. */
fun DrawScope.neonLight(s: Shape2D, rear: Int, front: Int, dy: Int, ground: Float, color: Color, pulse: Float, wx: IntArray, d: Int) {
    val mid = (rear + front) / 2f
    val rx = (front - rear) / 2f + 7f
    // luz no asfalto: mancha larga e um miolo mais forte
    for ((size, alpha) in listOf(1f to 0.55f, 0.6f to 0.6f)) {
        withTransform({ scale(1f, 0.2f, Offset(mid, ground)) }) {
            drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = alpha * pulse), color.copy(alpha = alpha * pulse * 0.45f), Color.Transparent), Offset(mid, ground), rx * size),
                rx * size, Offset(mid, ground), blendMode = BlendMode.Plus,
            )
        }
    }
    // tubo contínuo entre as rodas, com halo em camadas e miolo quase branco
    if (wx.size < 2) return
    val from = wx.min() + d + 0.5f
    val to = wx.max() - 0.5f
    if (to <= from) return
    val low = ((from.toInt())..(to.toInt())).maxOfOrNull { s.bottom.getOrElse(it) { -1 } } ?: return
    if (low < 0) return
    val y = low + dy + 0.6f
    fun tube(c: Color, grow: Float, h: Float) = drawRoundRect(
        c, Offset(from - grow, y - (h - 1f) / 2f), Size(to - from + grow * 2f, h), CornerRadius(h / 2f), blendMode = BlendMode.Plus,
    )
    tube(color.copy(alpha = 0.16f * pulse), 1.5f, 5f)
    tube(color.copy(alpha = 0.35f * pulse), 0.8f, 3f)
    tube(color.copy(alpha = 0.95f), 0f, 1.2f)
    tube(Color.White.copy(alpha = 0.7f * pulse), -1f, 0.5f)
}

/** Roughness em 2D: lataria boa reflete (linha de brilho e faixa que corre); lataria ruim fica fosca. */
fun DrawScope.paintGloss(s: Shape2D, dy: Int, cond: Float, metallic: Boolean, t: Float) {
    val gloss = ((cond - 40f) / 60f).coerceIn(0f, 1f)
    if (gloss <= 0f) return
    val w = s.top.size
    val sweep = (t * 22f) % (w * 2f)
    for (x in 0 until w) {
        val top = s.top[x]
        val bottom = s.bottom[x]
        if (top < 0 || bottom - top < 6) continue
        val belt = top + (bottom - top) * 11 / 20          // vinco da lateral, abaixo dos vidros
        dot(Color.White.copy(alpha = 0.28f * gloss), x, belt + dy)
        val near = 1f - kotlin.math.abs(x - sweep) / 5f
        if (near > 0f) dot(Color.White.copy(alpha = near * gloss * if (metallic) 0.6f else 0.3f), x, belt - 2 + dy, 1, 4)
    }
}
