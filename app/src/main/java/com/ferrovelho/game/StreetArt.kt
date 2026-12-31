package com.ferrovelho.game

import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

private val art = HashMap<Int, ImageBitmap>()
private val WALL = longArrayOf(0xFFC98F6B, 0xFFE3D3B0, 0xFF8FB0C4, 0xFFB9766B, 0xFFA9BE96, 0xFFD9B46A, 0xFFB7A6C9, 0xFFCFD3D6)

/** Prédio do fundo (64 x 232 px, 2 px por unidade). lit = só as janelas acesas. */
private fun tower(v: Int, lit: Boolean): ImageBitmap = art.getOrPut(v * 2 + if (lit) 1 else 0) {
    sprite(64, 232, false) {
        val wall = WALL[v % 8]
        val kind = v % 3
        if (!lit) {
            r(0xFF3A3040, 0, 9, 64, 223); r(wall, 1, 10, 62, 222)
            r(0x30FFFFFF, 1, 10, 4, 222); r(0x38000000, 53, 10, 10, 222)
            r(0xFF3A3040, 0, 9, 64, 7); r(0xFFF0E6D6, 1, 10, 62, 4)
            // topo: caixa d'água, antena ou casa de máquinas
            if (kind == 0) { r(0xFF3A3040, 38, 0, 18, 10); r(0xFF3F7FB5, 39, 1, 16, 8) }
            else if (kind == 1) { r(0xFF3A3040, 18, 0, 2, 9); r(0xFFE53935, 17, 0, 4, 2) }
            else { r(0xFF3A3040, 10, 2, 26, 8); r(wall, 11, 3, 24, 7) }
        }
        var row = 0
        for (y in 22 until 222 step 18) {
            for (k in 0 until 4) {
                val x = 6 + k * 14
                if (lit) { if ((v * 7 + row * 5 + k * 3) % 7 < 3) r(0xFFFFDD85, x, y, 9, 10) }
                else {
                    r(0xFFF0E6D6, x - 1, y - 1, 11, 12); r(0xFF4A7598, x, y, 9, 10)
                    r(0xFF9CCBE6, x + 1, y + 1, 3, 5); r(0xFFF0E6D6, x + 4, y, 1, 10)
                    if (kind == 2 && (row + k) % 4 == 0) { r(0xFF3A3040, x + 1, y + 11, 8, 5); r(0xFFCFD3D6, x + 2, y + 12, 6, 3) }
                }
            }
            if (!lit) {
                if (kind == 0) { r(0xFF3A3040, 3, y + 12, 58, 1); for (i in 4 until 61 step 4) r(0xFF3A3040, i, y + 9, 1, 3) }
                else r(0x30000000, 1, y + 14, 62, 2)
            }
            row++
        }
    }.bitmap()
}

/** Desenha um prédio do fundo, do topo até o chão. left/top/bw/hh em unidades, oy em pixels da tela. */
fun DrawScope.backTower(v: Int, left: Float, top: Float, bw: Float, hh: Float, oy: Float, s: Float, night: Float) {
    val src = IntSize(64, ((hh + 5f) * 2f).toInt().coerceIn(1, 232))
    val at = IntOffset((left * s).roundToInt(), (oy + (top - 5f) * s).roundToInt())
    val dst = IntSize((bw * s).roundToInt(), (src.height * s / 2f).roundToInt())
    drawImage(tower(v, false), srcSize = src, dstOffset = at, dstSize = dst, filterQuality = FilterQuality.None)
    if (night > 0.05f) drawImage(tower(v, true), srcSize = src, dstOffset = at, dstSize = dst, alpha = night, filterQuality = FilterQuality.None)
}

/** Cerca, sebe ou mureta com plantas (64 x 44 px = 32 x 22 unidades). */
private fun gardenTile(v: Int): ImageBitmap = art.getOrPut(1000 + v) {
    sprite(64, 44) {
        when (v) {
            0 -> { for (x in 2 until 64 step 8) { r(0xFFF4EFE4, x, 20, 4, 24); r(0xFFF4EFE4, x + 1, 18, 2, 2) }
                r(0xFFD8CDBA, 0, 26, 64, 3); r(0xFFD8CDBA, 0, 37, 64, 3) }
            1 -> { r(0xFF2F7D3A, 0, 28, 64, 16); for (x in 4 until 64 step 11) { oval(0xFF2F7D3A, x, 28, 6, 5); oval(0xFF55A84A, x - 2, 27, 3, 2); r(0xFFFF6FA0, x + 2, 33, 2, 2) } }
            else -> { r(0xFFB9766B, 0, 32, 64, 12); for (x in 0 until 64 step 12) r(0x40000000, x, 32, 1, 12)
                for (x in 2 until 64 step 7) r(0xFF39424A, x, 20, 2, 12); r(0xFF39424A, 0, 22, 64, 2) }
        }
        // arbusto, flores e arvorezinha
        if (v != 1) { oval(0xFF3C8F42, 12, 38, 10, 6); oval(0xFF6BBB55, 9, 35, 4, 2)
            for (x in intArrayOf(28, 35, 42)) { r(0xFF3C8F42, x + 1, 38, 1, 6); r(if (v == 0) 0xFFFFD54F else 0xFFE5484D, x, 35, 3, 3) } }
        if (v != 2) { r(0xFF7A4E2E, 51, 24, 4, 20); oval(0xFF2F7D3A, 53, 14, 10, 11); oval(0xFF55A84A, 49, 10, 4, 4) }
    }.bitmap()
}

/** Preenche de x0 até x1 (mundo) com jardim, chão em y = 104. Desenhar antes das construções. */
fun DrawScope.garden(x0: Float, x1: Float, cam: Float, s: Float) {
    if (x1 < cam || x0 > cam + VIEW_W) return
    var x = x0
    while (x < x1) {
        val w = minOf(32f, x1 - x)
        val img = gardenTile(((x / 32f).toInt()).mod(3))
        drawImage(img, srcSize = IntSize((w * 2).toInt().coerceAtLeast(1), 44),
            dstOffset = IntOffset(((x - cam) * s).roundToInt(), (82f * s).roundToInt()),
            dstSize = IntSize((w * s).roundToInt(), (22f * s).roundToInt()), filterQuality = FilterQuality.None)
        x += 32f
    }
}
