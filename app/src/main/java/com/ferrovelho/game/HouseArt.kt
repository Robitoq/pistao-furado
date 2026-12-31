package com.ferrovelho.game

import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/* Pixel art das fachadas e dos interiores, no mesmo estilo da praia. */
private val cache = HashMap<String, ImageBitmap>()

/** caixa com contorno, luz em cima e sombra embaixo */
private fun Pix.box(c: Long, x: Int, y: Int, w: Int, h: Int) {
    r(0xFF2A1A1E, x - 1, y - 1, w + 2, h + 2); r(c, x, y, w, h)
    r(0x40FFFFFF, x, y, w, 1); r(0x40000000, x, y + h - 2, w, 2)
}
private fun Pix.win(x: Int, y: Int, w: Int, h: Int, glass: Long = 0xFF5FA8D8) {
    box(0xFFF4EBDD, x - 1, y - 1, w + 2, h + 2); r(glass, x, y, w, h)
    r(0x70FFFFFF, x + 1, y + 1, w / 4, h / 2); r(0x40000030, x, y, w, 2)
    r(0xFFF4EBDD, x + w / 2, y, 1, h)
    box(0xFFB9A58C, x - 2, y + h + 2, w + 4, 2)
}

/**
 * Fachada: x/w em unidades do mundo, chão em y = 104. 2 px por unidade, margem de 8.
 * style 0 = casa com telhado de telhas, 1 = prédio. wins = janelas (x, y, w, h) relativas à parede.
 */
fun DrawScope.facade(x: Float, w: Float, wallTop: Float, roofH: Float, wall: Long, roof: Long, style: Int, wins: List<IntArray>, cam: Float, s: Float) {
    val top = wallTop - roofH - 10f
    val img = cache.getOrPut("$w,$wallTop,$roofH,$wall,$roof,$style,${wins.hashCode()}") {
        val pw = ((w + 16f) * 2).toInt(); val ph = ((104f - top) * 2).toInt()
        val x0 = 16; val ww = (w * 2).toInt(); val wy = ((wallTop - top) * 2).toInt()
        sprite(pw, ph) {
            box(wall, x0, wy, ww, ph - wy - 1)
            // textura: tábuas/tijolos e sombra lateral
            for (j in wy + 6 until ph - 8 step 6) {
                r(0x18000000, x0, j, ww, 1)
                for (i in x0 + (j % 12) until x0 + ww step 14) r(0x14000000, i, j - 5, 1, 5)
            }
            r(0x30000000, x0 + ww - 6, wy, 6, ph - wy)
            box(0xFF9A8C84, x0, ph - 9, ww, 8)
            for (i in x0 + 6 until x0 + ww step 10) r(0x40000000, i, ph - 9, 1, 8)
            if (style == 0) {
                val rh = (roofH * 2).toInt()
                for (j in 0 until rh) {
                    val half = ww / 2 + 10 - (rh - j) * (ww / 2 - 8) / rh
                    r(roof, pw / 2 - half, wy - rh + j, half * 2, 1)
                    if (j % 5 == 4) r(0x50000000, pw / 2 - half, wy - rh + j, half * 2, 1)
                    else for (i in pw / 2 - half + (j / 5 % 2) * 4 until pw / 2 + half step 8) r(0x30000000, i, wy - rh + j, 1, 1)
                }
                box(0xFFF4EBDD, x0 - 8, wy - 1, ww + 16, 3)
            } else {
                box(roof, x0 - 3, wy - 7, ww + 6, 7)
                box(0xFF3F7FB5, x0 + ww - 26, wy - 19, 16, 11)
            }
            r(0x38000000, x0, wy + 2, ww, 4)
            wins.forEach { a -> win(x0 + a[0] * 2, a[1] * 2, a[2] * 2, a[3] * 2) }
            // porta com almofadas
            val dx = pw / 2 - 8
            box(0xFF8A5332, dx, ph - 29, 16, 28)
            box(0xFF6E3F25, dx + 3, ph - 26, 10, 9); box(0xFF6E3F25, dx + 3, ph - 14, 10, 9)
            r(0xFFFFD54F, dx + 12, ph - 16, 2, 2)
            // vasos e plantas
            for (px in intArrayOf(x0 + 2, x0 + ww - 14)) {
                box(0xFFB5563C, px + 2, ph - 8, 8, 7)
                oval(0xFF2F7D3A, px + 6, ph - 13, 7, 5); oval(0xFF55A84A, px + 4, ph - 15, 3, 2)
                r(0xFFFF6FA0, px + 8, ph - 15, 2, 2)
            }
        }.bitmap()
    }
    drawImage(
        img, dstOffset = IntOffset(((x - 8f - cam) * s).roundToInt(), (top * s).roundToInt()),
        dstSize = IntSize((img.width * s / 2f).roundToInt(), (img.height * s / 2f).roundToInt()),
        filterQuality = FilterQuality.None,
    )
}

/** Interior da casa (16 x 12 unidades, 12 px cada). tier 0 = básica, 1 = média, 2 = premium. */
fun DrawScope.homeRoom(tier: Int, night: Boolean, u: Float) {
    val img = cache.getOrPut("room$tier$night") {
        sprite(192, 144, false) {
            r(longArrayOf(0xFFD9C7A8, 0xFF9CC3C9, 0xFF3A3550)[tier], 0, 0, 192, 55)
            if (tier == 2) for (i in 8 until 192 step 16) r(0xFFC9A45C, i, 0, 1, 50)
            box(0xFFF4EBDD, 0, 50, 192, 4)
            // piso: cimento queimado / madeira / mármore
            r(longArrayOf(0xFFA8A099, 0xFFB5835A, 0xFFE8E4DC)[tier], 0, 55, 192, 89)
            val step = if (tier == 1) 8 else 24
            for (j in 55 until 144 step step) {
                r(0x22000000, 0, j, 192, 1)
                for (i in (j % 48) until 192 step if (tier == 1) 36 else 24) r(0x22000000, i, j, 1, step)
            }
            // janela (vira parede de vidro no premium)
            val jx = if (tier == 2) 108 else 134
            val jw = if (tier == 2) 76 else 36
            win(jx, 10, jw, 30, if (night) 0xFF1B2A5E else 0xFF9AD7FF)
            if (night) { r(0xFFFFF59D, jx + jw - 10, 15, 5, 5); r(-1L and 0xFFFFFFFF, jx + 6, 18, 1, 1) }
            else if (tier == 2) for (i in 0 until 6) box(0xFF5C7C99, jx + 4 + i * 12, 30 - i % 3 * 5, 8, 10 + i % 3 * 5)
            if (tier > 0) { box(0xFFB23A48, jx - 6, 7, 6, 40); box(0xFFB23A48, jx + jw, 7, 6, 40) }
            // tapete
            if (tier > 0) { box(if (tier == 2) 0xFF7A1F3D else 0xFF4F7A68, 66, 82, 84, 48); r(0x50FFE0A0, 70, 86, 76, 2); r(0x50FFE0A0, 70, 124, 76, 2) }
            // cama (mesma área de toque: x 1..5,6)
            box(longArrayOf(0xFF7A5A45, 0xFF6D4C41, 0xFF2B1D22)[tier], 12, 28, if (tier == 2) 58 else 52, 44)
            box(0xFFF2EEE6, 15, 38, if (tier == 2) 52 else 46, 31)
            box(longArrayOf(0xFF8A8F7A, 0xFF2F77C8, 0xFFA3243B)[tier], 15, 50, if (tier == 2) 52 else 46, 19)
            box(0xFFFFFFFF, 19, 40, 17, 8); if (tier > 0) box(0xFFFFFFFF, 40, 40, 17, 8)
            // geladeira
            box(longArrayOf(0xFFDDD8C8, 0xFFE6ECEF, 0xFF8E9AA6)[tier], 82, 18, if (tier == 2) 24 else 18, 43)
            r(0xFF2A1A1E, 82, 34, if (tier == 2) 24 else 18, 1); box(0xFF555F68, 85, 23, 2, 8); box(0xFF555F68, 85, 38, 2, 12)
            // tv: tubo / tela plana / telão, com rack
            val tw = intArrayOf(22, 32, 42)[tier]
            box(0xFF8D6E63, 144, 84, 44, 8)
            box(0xFF1B1B1F, 166 - tw / 2, if (tier == 0) 64 else 61, tw, if (tier == 0) 19 else 21)
            r(0xFF24405A, 168 - tw / 2, if (tier == 0) 66 else 63, tw - 4, if (tier == 0) 13 else 17)
            if (tier == 2) { box(0xFF111118, 148, 85, 10, 4); r(0xFF40C4FF, 150, 86, 2, 1) }
            // sofá
            val so = longArrayOf(0xFF7D6B5A, 0xFFD0524A, 0xFFEDE3D0)[tier]
            val sx = if (tier == 0) 84 else 74; val sw = if (tier == 0) 46 else 68
            box(so, sx, 104, sw, 12); box(so, sx, 116, sw, 11); box(so, sx - 6, 108, 8, 19); box(so, sx + sw - 2, 108, 8, 19)
            for (i in 1..2) r(0x40000000, sx + i * sw / 3, 105, 1, 21)
            // banho: chuveiro simples / box de vidro / hidro
            if (tier == 2) { box(0xFFF4F4F4, 4, 100, 46, 30); box(0xFF52C5E8, 8, 104, 38, 20); for (i in 0..7) oval(0xFFFFFFFF, 12 + i * 4, 108 + i % 3 * 5, 1, 1) }
            else { box(0xFFB7D4DC, 6, 102, 30, 28); r(0xFF7F99A3, 20, 115, 3, 3); box(0xFF9AA3AA, 9, 82, 3, 20); box(0xFF9AA3AA, 9, 82, 12, 3)
                if (tier == 1) r(0x559FE0F0, 34, 84, 3, 46) }
            // decoração
            if (tier == 0) { box(0xFFC9A06A, 114, 36, 14, 14); r(0x50000000, 120, 36, 2, 14) }
            if (tier > 0) { box(0xFFC9A45C, 56, 10, 20, 16); r(0xFF4F9BD0, 58, 12, 16, 7); r(0xFF5E9E4E, 58, 19, 16, 5)
                box(0xFFB5563C, 116, 46, 10, 11); oval(0xFF2F7D3A, 121, 36, 8, 10); oval(0xFF55A84A, 118, 32, 3, 4) }
            if (tier == 2) { box(0xFFC9A45C, 72, 0, 1, 6); oval(0xFFFFE9A0, 72, 9, 9, 3); box(0xFF1F1A22, 160, 112, 26, 20); r(0xFFF4EBDD, 163, 117, 20, 4) }
            box(0xFFC62828, 82, 137, 28, 6)
        }.bitmap()
    }
    drawImage(img, dstSize = IntSize((16 * u).roundToInt(), (12 * u).roundToInt()), filterQuality = FilterQuality.None)
}
