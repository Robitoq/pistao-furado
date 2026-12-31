package com.ferrovelho.game

// PRAIA_V2 (o workflow usa essa marca pra saber que este é o arquivo novo)

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

// =====================================================================================
//  PIXEL ART: tudo é pintado numa grade de 320x240 (20 pixels por unidade do cenário),
//  o mesmo tamanho de pixel dos bonecos. Por isso cenário e personagens combinam.
// =====================================================================================

private const val BW = 320
private const val BH = 240
private const val SEA_H = 106          // linhas animadas (céu + mar + espuma)

private fun mix(a: Int, b: Int, k: Float): Int {
    val q = k.coerceIn(0f, 1f)
    fun ch(s: Int) = (((a shr s) and 255) * (1f - q) + ((b shr s) and 255) * q).toInt()
    return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

private fun rgb(v: Long) = v.toInt()

/** Tela de pixels simples (ARGB), com mistura de transparência. */
internal class Pix(val w: Int, val h: Int) {
    val d = IntArray(w * h)
    fun set(x: Int, y: Int, c: Int) {
        if (x < 0 || y < 0 || x >= w || y >= h) return
        val a = c ushr 24
        val k = y * w + x
        d[k] = if (a == 255 || d[k] ushr 24 == 0) c else mix(d[k], c or (255 shl 24), a / 255f)
    }
    fun r(c: Long, x: Int, y: Int, rw: Int, rh: Int) = ri(c.toInt(), x, y, rw, rh)
    fun ri(c: Int, x: Int, y: Int, rw: Int, rh: Int) {
        for (j in y until y + rh) for (i in x until x + rw) set(i, j, c)
    }
    fun oval(c: Long, cx: Int, cy: Int, rx: Int, ry: Int) {
        for (j in -ry..ry) for (i in -rx..rx)
            if (i.toFloat() * i / (rx * rx + rx * 0.8f) + j.toFloat() * j / (ry * ry + ry * 0.8f) <= 1f) set(cx + i, cy + j, c.toInt())
    }
    fun line(c: Long, x0: Int, y0: Int, x1: Int, y1: Int, th: Int = 1) {
        val n = max(abs(x1 - x0), abs(y1 - y0)).coerceAtLeast(1)
        for (i in 0..n) ri(c.toInt(), x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, th, th)
    }
    /** contorno escuro em volta do que já foi desenhado */
    fun outline(c: Int = rgb(0xFF2A1A1E)) {
        val s = d.copyOf()
        for (j in 0 until h) for (i in 0 until w) {
            val k = j * w + i
            if (s[k] ushr 24 < 200 && ((i > 0 && s[k - 1] ushr 24 == 255) || (i < w - 1 && s[k + 1] ushr 24 == 255) ||
                    (j > 0 && s[k - w] ushr 24 == 255) || (j < h - 1 && s[k + w] ushr 24 == 255))) d[k] = c
        }
    }
    fun stamp(o: Pix, x: Int, y: Int) {
        for (j in 0 until o.h) for (i in 0 until o.w) { val c = o.d[j * o.w + i]; if (c ushr 24 != 0) set(x + i, y + j, c) }
    }
    fun bitmap(): ImageBitmap = Bitmap.createBitmap(d.copyOf(), w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

internal inline fun sprite(w: Int, h: Int, ol: Boolean = true, f: Pix.() -> Unit): Pix = Pix(w, h).apply { f(); if (ol) outline() }

/** escurece/azula à noite e doura no nascer e pôr do sol */
private fun light(px: IntArray, nf: Float) {
    if (nf <= 0f) return
    val warm = 4f * nf * (1f - nf)
    for (k in px.indices) {
        val c = px[k]
        if (c ushr 24 == 0) continue
        var r = (c shr 16) and 255
        var g = (c shr 8) and 255
        var b = c and 255
        r = (r * (1f - 0.55f * nf) + warm * 40f).toInt().coerceIn(0, 255)
        g = (g * (1f - 0.48f * nf) + warm * 8f).toInt().coerceIn(0, 255)
        b = (b * (1f - 0.28f * nf) + 16f * nf - warm * 14f).toInt().coerceIn(0, 255)
        px[k] = (c and (255 shl 24)) or (r shl 16) or (g shl 8) or b
    }
}

private val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

/** degradê em faixas pontilhadas, bem com cara de pixel art */
private fun Pix.grad(y0: Int, y1: Int, stops: IntArray) {
    for (y in y0 until y1) {
        val f = (y - y0).toFloat() / max(1, y1 - y0 - 1) * (stops.size - 1)
        val i = min(f.toInt(), stops.size - 2)
        val fr = f - i
        for (x in 0 until w) set(x, y, if (fr * 16f > BAYER[(y and 3) * 4 + (x and 3)]) stops[i + 1] else stops[i])
    }
}

// ------------------------------------------------------------------ céu e mar (animado)

private fun shoreAt(x: Int, t: Float): Int = (93f + sin(x * 0.045f + 1f) * 2f + sin(x * 0.13f - t * 1.1f) * 1f + sin(t * 1.25f) * 3.2f).roundToInt()

private fun paintSea(p: Pix, minutes: Int, t: Float) {
    val nf = nightF(minutes)
    val warm = 4f * nf * (1f - nf)
    fun sky(d: Long, n: Long, o: Long) = mix(mix(d.toInt(), n.toInt(), nf), o.toInt(), warm * 0.85f)
    p.grad(0, 34, intArrayOf(sky(0xFF4AA8F0, 0xFF0A1033, 0xFF6A5A9E), sky(0xFF86CDF8, 0xFF18265A, 0xFFF08A78), sky(0xFFD8F4FF, 0xFF33407A, 0xFFFFC46A)))
    if (nf > 0.6f) for (k in 0 until 46) {
        val on = sin(t * 2f + k * 1.7f) > -0.6f
        if (on) p.set((k * 67 + 13) % BW, (k * 29) % 28, rgb(0xFFFFFFFF))
    }
    // sol ou lua
    val day = minutes in 360 until 1140
    val f = if (day) (minutes - 360) / 780f else ((minutes - 1140 + 1440) % 1440) / 660f
    val sx = 44 + (f.coerceIn(0f, 1f) * 232f).toInt()
    val sy = 27 - (sin(f.coerceIn(0f, 1f) * PI.toFloat()) * 15f).toInt()
    if (day) {
        p.oval(0x30FFF3A0, sx, sy, 17, 17); p.oval(0x55FFF3A0, sx, sy, 13, 13)
        p.oval(0xFFFFC233, sx, sy, 9, 9); p.oval(0xFFFFE45C, sx - 1, sy - 1, 7, 7); p.oval(0xFFFFF9C8, sx - 3, sy - 3, 3, 3)
        val g = (t * 1.5f).toInt() % 2
        for (i in 0 until 8) {
            val a = i * PI.toFloat() / 4f + g * PI.toFloat() / 8f
            p.line(0xCCFFE45C, sx + (cos(a) * 12).toInt(), sy + (sin(a) * 12).toInt(), sx + (cos(a) * 15).toInt(), sy + (sin(a) * 15).toInt())
        }
    } else {
        p.oval(0x30C8D8FF, sx, sy, 12, 12); p.oval(0xFFE8EEFF, sx, sy, 7, 7)
        p.oval(0xFFC3CCE8, sx - 2, sy - 1, 2, 2); p.oval(0xFFC3CCE8, sx + 3, sy + 2, 1, 1)
    }
    // nuvens fofas
    val cl = mix(mix(rgb(0xFFFFFFFF), rgb(0xFF56639A), nf), rgb(0xFFFFD2B0), warm * 0.7f)
    val clS = mix(cl, rgb(0xFF7FB2E0), 0.35f)
    for (k in 0..3) {
        val x = ((k * 97f + t * (2.2f + k * 0.5f)) % 400f).toInt() - 40
        val y = 9 + (k * 7) % 17
        fun puff(c: Int, dy: Int) {
            p.ri(c, x, y + dy, 34, 4); p.ri(c, x + 5, y - 4 + dy, 14, 4); p.ri(c, x + 15, y - 6 + dy, 11, 6); p.ri(c, x + 9, y - 6 + dy, 6, 2)
        }
        puff(clS, 2); puff(cl, 0)
    }
    // gaivotas
    for (k in 0..2) {
        val x = ((k * 131f + t * (9f + k * 2f)) % 380f).toInt() - 20
        val y = 14 + k * 6 + (sin(t * 1.3f + k) * 3f).toInt()
        val up = if (sin(t * 7f + k * 2f) > 0f) 2 else 0
        val c = mix(rgb(0xFF38465E), rgb(0xFF9AA6C8), nf)
        p.line(c.toLong(), x, y - up, x + 3, y); p.line(c.toLong(), x + 3, y, x + 6, y - up)
    }
    // morros ao fundo
    val m1 = mix(mix(rgb(0xFF4E86A8), rgb(0xFF121B42), nf), rgb(0xFF8A4F74), warm * 0.6f)
    val m2 = mix(m1, rgb(0xFF1F5A52), 0.45f)
    for (x in 0 until BW) {
        val h1 = max(0f, 15f - (x - 46f) * (x - 46f) / 90f) + max(0f, 9f - abs(x - 74f) * 0.32f) + max(0f, 6f - abs(x - 16f) * 0.2f)
        val h2 = max(0f, 7f - abs(x - 252f) * 0.13f) + max(0f, 5f - abs(x - 214f) * 0.2f)
        if (h1 >= 1f) p.ri(m1, x, 34 - h1.toInt(), 1, h1.toInt())
        if (h2 >= 1f) p.ri(m2, x, 34 - h2.toInt(), 1, h2.toInt())
    }
    // mar
    fun sea(d: Long, n: Long) = mix(mix(d.toInt(), n.toInt(), nf), rgb(0xFFE07A5A), warm * 0.28f)
    p.grad(34, 100, intArrayOf(sea(0xFF0E5C9C, 0xFF081638), sea(0xFF1479BE, 0xFF0D2450), sea(0xFF1FA0CC, 0xFF123A62), sea(0xFF3CD0CC, 0xFF1B586E), sea(0xFF9AEBD6, 0xFF2E6E7C)))
    p.ri(sea(0xFFBFEFFF, 0xFF3A4A80), 0, 34, BW, 1)
    // barquinho
    val bx = ((t * 3f + 180f) % 360f).toInt() - 20
    val by = 39 + if (sin(t * 2f) > 0.3f) 1 else 0
    p.ri(mix(rgb(0xFF8A3B2E), rgb(0xFF201830), nf), bx, by, 15, 3); p.ri(mix(rgb(0xFF8A3B2E), rgb(0xFF201830), nf), bx + 2, by + 3, 11, 1)
    for (i in 0 until 10) p.ri(mix(rgb(0xFFFFF6E0), rgb(0xFF8890B0), nf), bx + 7, by - 11 + i, 1 + i * 2 / 3, 1)
    // ondinhas
    for (row in 0 until 13) {
        val y = 37 + row * 4 + row / 3
        val len = 4 + row
        val gap = 34 + row * 5
        val off = (t * (3f + row * 1.1f) + row * 23f + sin(t + row) * 3f).toInt()
        var x = -gap + off % gap
        while (x < BW) {
            val c = sea(0xFF8FE0F0, 0xFF3A5A94)
            p.ri(c, x, y, len, 1); p.ri(c, x + 2, y - 1, max(1, len - 5), 1)
            p.ri(sea(0xFF0F6FA8, 0xFF0A1C44), x + 2, y + 1, len - 1, 1)
            x += gap
        }
    }
    // reflexo brilhando embaixo do sol/lua
    for (k in 0 until 40) {
        val y = 36 + (k * 13) % 50
        val x = sx + ((k * 37) % 25 - 12) * (y - 24) / 34
        if (sin(t * 4f + k * 2.1f) > 0.1f) p.ri(if (day) rgb(0xFFFFF4B0) else rgb(0xFFC9D6FF), x, y, 2 + k % 3, 1)
    }
    // onda quebrando que vem chegando
    for (w in 0..1) {
        val ph = (t * 0.22f + w * 0.5f) % 1f
        val y = 68 + (ph * 22f).toInt()
        val a = (sin(ph * PI.toFloat()) * 235f).toInt()
        val foam = (a shl 24) or (if (nf > 0.5f) 0x9FB4DC else 0xF4FFFF)
        for (x in 0 until BW) {
            val yy = y + (sin(x * 0.07f + w * 3f) * 2f + sin(x * 0.19f + t) * 1f).roundToInt()
            if (((x + w * 40) % 88) < 66) {
                p.ri(foam, x, yy, 1, 2)
                if ((x * 7 + w) % 5 < 2) p.set(x, yy - 1, foam)
                if (a > 90) p.set(x, yy + 2, rgb(0x70096A8A))
            }
        }
    }
    // beira: areia molhada, lâmina d'água e espuma
    val wet = mix(mix(rgb(0xFFCDA76A), rgb(0xFF3A3654), nf), rgb(0xFFD98A60), warm * 0.3f)
    val dry = sandTone(nf)
    val foam = mix(rgb(0xFFFFFFFF), rgb(0xFFA9B8E0), nf)
    for (x in 0 until BW) {
        val s = shoreAt(x, t)
        for (y in s until SEA_H) {
            val wetEnd = 101 + (sin(x * 0.09f) * 1.6f).roundToInt()
            p.set(x, y, if (y < wetEnd) wet else dry)
        }
        p.set(x, s - 1, foam); p.set(x, s, foam)
        if ((x * 13 + (t * 3f).toInt()) % 7 < 3) p.set(x, s + 1, foam)
        if ((x * 5 + (t * 2f).toInt()) % 11 < 4) p.set(x, s - 3, (0xB0 shl 24) or (foam and 0xFFFFFF))
        if (s + 2 < 101) p.set(x, s + 2, rgb(0x66FFFFFF))
    }
}

private fun sandTone(nf: Float): Int {
    val tmp = intArrayOf(rgb(0xFFF2D69A))
    light(tmp, nf)
    return tmp[0]
}

// ------------------------------------------------------------------ areia, guarda-sol, chuveiro, quiosque (parado)

private val FONT = mapOf(
    'Q' to "111101101111001", 'U' to "101101101101111", 'I' to "111010010010111", 'O' to "111101101101111",
    'S' to "111100111001111", 'E' to "111100111100111",
)

private fun Pix.word(s: String, x: Int, y: Int, c: Long) {
    s.forEachIndexed { i, ch ->
        val g = FONT[ch] ?: return@forEachIndexed
        for (k in 0 until 15) if (g[k] == '1') r(c, x + i * 8 + (k % 3) * 2, y + (k / 3) * 2, 2, 2)
    }
}

private fun paintLand(): Pix {
    val p = Pix(BW, BH)
    // areia com grãos e ondulações
    for (y in SEA_H until BH) {
        val base = mix(rgb(0xFFF2D69A), rgb(0xFFE6BC76), (y - SEA_H).toFloat() / (BH - SEA_H))
        for (x in 0 until BW) {
            val n = hsh(x * 977 + y * 131) % 100
            p.set(x, y, if (n < 5) mix(base, rgb(0xFFB8864A), 0.35f) else if (n < 11) mix(base, rgb(0xFFFFF6D2), 0.55f) else base)
        }
    }
    for (k in 0 until 46) {
        val x = hsh(k * 31 + 5) % BW; val y = SEA_H + 4 + hsh(k * 57 + 9) % (BH - SEA_H - 8)
        val len = 7 + k % 9
        p.r(0x55B8864A, x, y, len, 1); p.r(0x66FFF6D2, x + 1, y + 1, len - 2, 1)
    }
    // pegadas
    for (k in 0 until 9) { val x = 150 + k * 9; val y = 222 - k * 7 + (k % 2) * 6; p.oval(0x66A8743A, x, y, 2, 3); p.r(0x77FFF2C8, x - 1, y + 4, 4, 1) }
    // conchas, estrela-do-mar e pedrinhas
    for ((x, y) in listOf(20 to 214, 118 to 118, 176 to 160, 262 to 206, 303 to 168, 96 to 232)) {
        val s = sprite(9, 8) { oval(0xFFFFE3D0, 4, 3, 3, 2); r(0xFFFFE3D0, 3, 5, 3, 2); r(0xFFE8A090, 2, 2, 1, 3); r(0xFFE8A090, 4, 1, 1, 4); r(0xFFE8A090, 6, 2, 1, 3) }
        p.stamp(s, x, y)
    }
    p.stamp(sprite(15, 15) {
        for (i in 0 until 5) { val a = -PI.toFloat() / 2 + i * 2f * PI.toFloat() / 5; line(0xFFFF7A45, 6, 6, 6 + (cos(a) * 5).toInt(), 6 + (sin(a) * 5).toInt(), 2) }
        r(0xFFFFB07A, 6, 6, 2, 2)
    }, 44, 222)
    // castelinho de areia
    p.oval(0x44000000, 275, 232, 20, 4)
    p.stamp(sprite(36, 30) {
        r(0xFFD9A95E, 4, 17, 28, 11); r(0xFFEBC278, 4, 17, 22, 9)
        r(0xFFD9A95E, 2, 11, 8, 17); r(0xFFEBC278, 2, 11, 6, 15); r(0xFFD9A95E, 26, 11, 8, 17); r(0xFFEBC278, 26, 11, 6, 15)
        r(0xFFEBC278, 12, 9, 11, 9); r(0xFFD9A95E, 21, 9, 3, 9)
        for (x in intArrayOf(2, 6, 26, 30)) r(0xFFEBC278, x, 8, 3, 3)
        for (x in intArrayOf(12, 16, 20)) r(0xFFEBC278, x, 6, 3, 3)
        r(0xFF8A5A2E, 15, 22, 6, 6); r(0xFF8A5A2E, 16, 21, 4, 1)
        r(0xFF6D4C41, 17, 1, 1, 6); r(0xFFE5484D, 18, 1, 7, 2); r(0xFFE5484D, 18, 3, 4, 1)
    }, 257, 204)
    // prancha fincada
    p.oval(0x44000000, 307, 196, 11, 3)
    p.stamp(sprite(18, 66) {
        oval(0xFFFFF6E0, 8, 33, 7, 31); r(0xFF18B6C8, 6, 5, 4, 57); r(0xFFFF6B5A, 2, 38, 13, 5); r(0xFFFFC233, 2, 44, 13, 3); r(0x55FFFFFF, 3, 14, 2, 22)
    }, 296, 130)
    // sombra e toalha do guarda-sol
    p.oval(0x3A6A4420, 101, 171, 38, 9)
    p.stamp(sprite(66, 24) {
        r(0xFFFFF3E0, 3, 3, 60, 18)
        for (i in 0 until 6) r(0xFFE5484D, 3 + i * 11, 3, 6, 18)
        r(0x33000000, 3, 18, 60, 3)
    }, 46, 170)
    // guarda-sol: cabo e cúpula em gomos
    p.r(0xFF2A1A1E, 88, 108, 5, 61); p.r(0xFFC98B52, 89, 108, 2, 60); p.r(0xFF8D5B3A, 91, 108, 1, 60)
    p.stamp(sprite(86, 38) {
        val cx = 43; val cy = 30
        for (y in 2..34) for (x in 1 until 85) {
            val dx = (x - cx) / 41f; val dy = (y - cy) / 27f
            val scallop = 30 + (abs(sin((x - 2) * PI.toFloat() / 13.7f)) * 4f).toInt()
            if (dx * dx + min(0f, dy) * min(0f, dy) > 1f || y > scallop) continue
            val wide = sqrt(max(0.04f, 1f - min(0f, dy) * min(0f, dy)))
            val seg = (((dx / wide).coerceIn(-0.999f, 0.999f) + 1f) * 3f).toInt()
            var c = if (seg % 2 == 0) rgb(0xFFFF4F5E) else rgb(0xFFFFF4E2)
            if (dx < -0.25f && dy < -0.45f) c = mix(c, rgb(0xFFFFFFFF), 0.3f)
            if (dx > 0.45f) c = mix(c, rgb(0xFF5A1030), 0.22f)
            if (y > 27) c = mix(c, rgb(0xFF5A1030), 0.2f)
            set(x, y, c)
        }
        r(0xFFFFC233, 41, 0, 4, 4)
    }, 47, 80)
    // bola de praia
    p.oval(0x44000000, 181, 205, 10, 3)
    p.stamp(sprite(20, 20) {
        oval(0xFFFFF6E0, 9, 9, 8, 8)
        for (y in 1..17) for (x in 1..17) if (d[y * w + x] ushr 24 != 0) {
            val a = atan2(y - 6f, x - 7f); val s = ((a + PI.toFloat()) / (PI.toFloat() / 3f)).toInt()
            if (s == 0) set(x, y, rgb(0xFFE5484D)) else if (s == 2) set(x, y, rgb(0xFF2D9CFF)) else if (s == 4) set(x, y, rgb(0xFFFFC233))
        }
        r(0xFFFFFFFF, 6, 5, 3, 3)
    }, 172, 187)
    // chuveiro com deck de madeira
    p.oval(0x33000000, 209, 150, 20, 7)
    p.stamp(sprite(36, 16) {
        r(0xFFB9783F, 2, 2, 32, 11); for (i in 0 until 5) r(0xFF7C4A24, 2, 3 + i * 2 + i / 3, 32, 1)
        r(0xFFDDA260, 2, 2, 32, 1); r(0xFF7C4A24, 2, 13, 32, 2); r(0xFF39424E, 15, 7, 6, 2)
    }, 191, 142)
    p.stamp(sprite(24, 62) {
        r(0xFFB8C4D0, 15, 4, 4, 55); r(0xFFE8F0F8, 15, 4, 1, 55); r(0xFF7A8896, 18, 4, 1, 55)
        r(0xFFB8C4D0, 7, 3, 11, 3); r(0xFF8FA0B0, 2, 6, 13, 3); r(0xFFD5DEE8, 4, 5, 9, 1)
        r(0xFF2D9CFF, 19, 30, 3, 3); r(0xFF7A8896, 13, 58, 8, 3)
    }, 190, 88)
    // troncos dos coqueiros
    for ((base, top, bend) in listOf(Triple(8 to 132, 46, 13), Triple(313 to 120, 34, -9))) {
        val (x0, y0) = base
        p.oval(0x44000000, x0 + 4, y0, 12, 4)
        val tr = Pix(BW, BH)
        for (y in top..y0) {
            val k = (y0 - y).toFloat() / (y0 - top)
            val x = x0 + (bend * k * k).toInt()
            val wd = 8 - (k * 3f).toInt()
            tr.ri(if ((y / 5) % 2 == 0) rgb(0xFF9A6A3C) else rgb(0xFF86582F), x - wd / 2, y, wd, 1)
            tr.set(x - wd / 2, y, rgb(0xFFC08E58))
            if (y % 5 == 0) tr.ri(rgb(0xFF5C3A1E), x - wd / 2, y, wd, 1)
        }
        tr.outline()
        p.stamp(tr, 0, 0)
    }
    paintKiosk(p)
    return p
}

private fun paintKiosk(p: Pix) {
    p.oval(0x44000000, 275, 141, 46, 7)
    val k = sprite(96, 96) {
        // fundo de dentro
        r(0xFF4A2A18, 12, 30, 72, 30); r(0xFF5E3820, 12, 30, 72, 3)
        r(0xFF8A5A30, 16, 43, 64, 2)
        val garrafas = longArrayOf(0xFF43C463, 0xFFFFC233, 0xFFE5484D, 0xFF4FC3F7, 0xFFC77DFF)
        for (i in 0 until 11) { val c = garrafas[i % 5]; r(c, 18 + i * 6, 37, 3, 6); r(c, 19 + i * 6, 34, 1, 3); r(0x88FFFFFF, 18 + i * 6, 38, 1, 3) }
        // atendente
        r(0xFF2FAE8F, 40, 50, 18, 12); r(0xFFFFF4E2, 46, 50, 6, 3); oval(0xFFC68642, 49, 45, 6, 6); r(0xFF2A1A1E, 46, 44, 2, 2); r(0xFF2A1A1E, 51, 44, 2, 2)
        r(0xFF7A3A20, 47, 49, 5, 1); r(0xFFFFF4E2, 42, 37, 15, 3); r(0xFFFFF4E2, 45, 34, 9, 4); r(0xFFE5484D, 45, 37, 9, 1)
        // postes
        for (x in intArrayOf(10, 81)) { r(0xFF8D5B3A, x, 28, 5, 34); r(0xFFC08E58, x, 28, 1, 34) }
        // balcão
        r(0xFFB97A45, 8, 62, 80, 28)
        for (i in 0 until 11) { r(0xFF8A522C, 8 + i * 8, 64, 1, 26); r(0xFFD39A60, 9 + i * 8, 64, 1, 26) }
        r(0xFF6A3A1E, 8, 86, 80, 4)
        r(0xFFF0C080, 5, 58, 86, 5); r(0xFFB97A45, 5, 63, 86, 2)
        // placa
        r(0xFF1E6F78, 13, 68, 70, 16); r(0xFF38A8B0, 13, 68, 70, 1); word("QUIOSQUE", 17, 71, 0xFFFFF4C8)
        // cocos e suco no balcão
        for ((x, y) in listOf(14 to 54, 22 to 54, 18 to 49)) { oval(0xFF4E9A3A, x, y, 4, 4); r(0xFF8FD060, x - 2, y - 2, 2, 2) }
        r(0xFFFF9A3C, 70, 50, 7, 8); r(0x88FFFFFF, 71, 51, 1, 5); r(0xFFE5484D, 75, 44, 1, 7); r(0xFFFFE45C, 68, 49, 3, 3)
        // telhado de palha em camadas
        for (y in 0 until 30) {
            val half = 8 + y * 40 / 29
            for (x in (48 - half) until (48 + half)) {
                if (x < 1 || x > 94) continue
                val n = hsh(x * 57 + y / 3) % 5
                var c = when (n) { 0 -> rgb(0xFFB07A28); 1 -> rgb(0xFFF2C454); 2 -> rgb(0xFFC8902E); else -> rgb(0xFFDBA63C) }
                if (y % 9 == 8) c = rgb(0xFF8A5A1C)
                if (x > 48 + half / 2) c = mix(c, rgb(0xFF5A3A10), 0.22f)
                set(x, y + 2, c)
            }
        }
        for (x in 2 until 94) { val l = 1 + hsh(x * 13) % 6; r(if (x % 2 == 0) 0xFFC8902E else 0xFFDBA63C, x, 32, 1, l) }
        r(0xFF8A5A1C, 39, 1, 18, 3)
    }
    p.stamp(k, 228, 48)
    // banquinhos
    for (x in intArrayOf(232, 306)) p.stamp(sprite(14, 18) {
        r(0xFFE5484D, 2, 2, 10, 4); r(0xFFFF8A8F, 2, 2, 10, 1); r(0xFF7A8896, 6, 6, 2, 9); r(0xFF7A8896, 3, 14, 8, 2)
    }, x, 130)
}

private fun paintCrown(): Pix = sprite(76, 52) {
    val cx = 38; val cy = 20
    fun folha(a: Float, len: Int, c: Long, c2: Long) {
        var x = cx.toFloat(); var y = cy.toFloat()
        var dx = cos(a); var dy = sin(a)
        for (i in 0 until len) {
            x += dx; y += dy; dy += 0.052f
            val n = sqrt(dx * dx + dy * dy); val wd = (sin(i.toFloat() / len * PI.toFloat()) * 5f).toInt() + 1
            for (j in -wd..wd) if (j >= 0 || (i + j) % 3 != 0) set((x - dy / n * j).toInt(), (y + dx / n * j).toInt(), if (j < 0) c2.toInt() else c.toInt())
            set(x.toInt(), y.toInt(), rgb(0xFFB8E070))
        }
    }
    folha(-2.5f, 30, 0xFF2E8B45, 0xFF45B058); folha(-0.65f, 30, 0xFF23753A, 0xFF3A9A4C)
    folha(3.05f, 33, 0xFF23753A, 0xFF3A9A4C); folha(0.1f, 33, 0xFF2E8B45, 0xFF45B058)
    folha(-1.75f, 19, 0xFF3A9A4C, 0xFF62C968); folha(-1.1f, 24, 0xFF2E8B45, 0xFF53BC5E)
    oval(0xFF8A5A2E, 34, 24, 4, 4); oval(0xFFB07A3C, 41, 25, 4, 4); oval(0xFF6E4420, 38, 21, 3, 3)
}

// ------------------------------------------------------------------ cache e desenho do cenário

private object BeachArt {
    val sea = Pix(BW, SEA_H)
    var seaBmp: Bitmap? = null
    var seaKey = -1L
    var land: ImageBitmap? = null
    var landKey = -1
    var crown: ImageBitmap? = null
    var crownKey = -1
    val landBase by lazy { paintLand() }
    val crownBase by lazy { paintCrown() }
}

private fun lit(src: Pix, nf: Float): ImageBitmap {
    val c = Pix(src.w, src.h)
    src.d.copyInto(c.d)
    light(c.d, nf)
    return c.bitmap()
}

private fun DrawScope.blit(img: ImageBitmap, x: Float, y: Float, w: Float, h: Float) = drawImage(
    img, dstOffset = IntOffset(x.roundToInt(), y.roundToInt()), dstSize = IntSize(w.roundToInt(), h.roundToInt()),
    filterQuality = FilterQuality.None,
)

/** cenário da praia. wind = 1 quando o jogador está curtindo o vento (coqueiros balançam mais) */
fun DrawScope.drawBeach(minutes: Int, u: Float, t: Float, wind: Float = 0f) {
    val nf = (nightF(minutes) * 12f).roundToInt() / 12f
    val s = u / 20f
    val frame = (t * 12f).toInt()
    val key = minutes * 100000L + frame
    val bmp = BeachArt.seaBmp ?: Bitmap.createBitmap(BW, SEA_H, Bitmap.Config.ARGB_8888).also { BeachArt.seaBmp = it }
    if (key != BeachArt.seaKey) {
        paintSea(BeachArt.sea, minutes, frame / 12f)
        bmp.setPixels(BeachArt.sea.d, 0, BW, 0, 0, BW, SEA_H)
        BeachArt.seaKey = key
    }
    blit(bmp.asImageBitmap(), 0f, 0f, BW * s, SEA_H * s)
    val lk = (nf * 12f).roundToInt()
    val land = BeachArt.land.takeIf { BeachArt.landKey == lk } ?: lit(BeachArt.landBase, nf).also { BeachArt.land = it; BeachArt.landKey = lk }
    blit(land, 0f, 0f, BW * s, BH * s)
    val crown = BeachArt.crown.takeIf { BeachArt.crownKey == lk } ?: lit(BeachArt.crownBase, nf).also { BeachArt.crown = it; BeachArt.crownKey = lk }
    for ((i, pos) in listOf(21 to 46, 304 to 34).withIndex()) {
        val sway = sin(t * (1.4f + wind * 3f) + i * 2f) * (1.5f + wind * 3.5f) + wind * 4f
        blit(crown, (pos.first - 38 + sway.roundToInt()) * s, (pos.second - 20) * s, 76 * s, 52 * s)
    }
    // lampiões do quiosque e vaga-lumes à noite
    if (nf > 0.3f) for (x in intArrayOf(244, 307)) {
        drawCircle(Color(0x44FFD060).copy(alpha = 0.3f * nf), 15f * s, Offset(x * s, 92f * s))
        drawRect(Color(0xFFFFE28A), Offset((x - 2) * s, 89f * s), Size(5f * s, 6f * s))
    }
}

// =====================================================================================
//  BONECOS NAS ATIVIDADES
// =====================================================================================

private val OUT = Color(0xFF1C1420)

private fun bShade(c: Color, k: Float) = Color(c.red * k, c.green * k, c.blue * k, c.alpha)

/** bloco alinhado na grade de pixels do boneco (q = tamanho de um pixel do sprite) */
private fun DrawScope.blk(c: Color, x: Float, y: Float, w: Int, h: Int, q: Float) =
    drawRect(c, Offset(floor(x / q) * q, floor(y / q) * q), Size(w * q + 0.6f, h * q + 0.6f))

/** braço/perna de blocos com contorno, passando por vários pontos */
private fun DrawScope.limb(c: Color, pts: List<Offset>, th: Int, q: Float) {
    for (pass in 0..1) for (i in 0 until pts.size - 1) {
        val a = pts[i]; val b = pts[i + 1]
        val n = max(1, (max(abs(b.x - a.x), abs(b.y - a.y)) / q).toInt())
        for (k in 0..n) {
            val x = a.x + (b.x - a.x) * k / n - th * q / 2; val y = a.y + (b.y - a.y) * k / n - th * q / 2
            if (pass == 0) blk(OUT, x - q, y - q, th + 2, th + 2, q) else blk(c, x, y, th, th, q)
        }
    }
}

/** roupa de praia: regata e bermuda nas mesmas cores do boneco */
private fun praia(l: Look) = Look(l.female, l.skin, l.hairStyle, l.hair, 1, l.top, 1, l.bottom, l.shoes, l.glasses)

/** pernas sentado (vista de frente). K contorno, P roupa, p sombra, S pele, s sombra da pele, . vazio */
private val PERNAS_CRUZADAS = listOf(
    "........KPPPPPPPPPPPK.......",
    "......KKPPPPPPPPPPPPPKK.....",
    "....KKPPPPPPPpPPPPPPPPPKK...",
    "..KKPPPPPPPPpppppPPPPPPPPKK.",
    ".KSSPPPPppKKKKKKKKKppPPPPSSK",
    ".KSSSPPKSSSSSsKsSSSSSKPPSSSK",
    "..KSSSSKSSSSssKssSSSSKSSSSK.",
    "...KKKKKKKKKKKKKKKKKKKKKKK..",
)
private val JOELHOS = listOf(
    ".......KKKK......KKKK.......",
    "......KPPPPK....KPPPPK......",
    ".....KPPPPPPK..KPPPPPPK.....",
    "....KSSsPPPpKKKKpPPPsSSK....",
    "....KSSSKSSSSSSSSSSKSSSK....",
    ".....KKKPPKKSSSSKKPPKKK.....",
    "......KPPPpK.KK.KpPPPK......",
    "......KPPPpK....KpPPPK......",
    "......KSSSsK....KsSSSK......",
    ".....KSSSSSK....KSSSSSK.....",
    ".....KKKKKKK....KKKKKKK.....",
)

private fun DrawScope.pernas(art: List<String>, x: Float, y: Float, q: Float, calca: Color, pele: Color) {
    art.forEachIndexed { j, row ->
        var i = 0
        while (i < row.length) {
            val ch = row[i]; var n = 1
            while (i + n < row.length && row[i + n] == ch) n++
            val c = when (ch) { 'K' -> OUT; 'P' -> calca; 'p' -> bShade(calca, 0.75f); 'S' -> pele; 's' -> bShade(pele, 0.82f); else -> null }
            if (c != null) drawRect(c, Offset(x + i * q, y + j * q), Size(n * q + 0.6f, q + 0.6f))
            i += n
        }
    }
}

/** animações da praia. act: 1 nadar, 2 sol, 3 vento, 4 banho, 6 sentar, 7 ver o tempo passar */
fun DrawScope.drawBeachAct(act: Int, l: Look, x: Float, y: Float, u: Float, c: Float, left: Boolean, t: Float) {
    val skin = CSKIN[l.skin]
    val hair = CHAIR[l.hair]
    val shirt = CTOP[l.top]
    val calca = CBOT[l.bottom]
    val roupa = praia(l)
    val q = c / 2f                                   // um pixel do sprite
    val px = x * u
    val py = y * u
    fun boneco(who: Look, cx: Float, feet: Float, face: Boolean = left, walk: Float = 0f, ph: Float = 0f) =
        drawChar(who, cx - 6f * c, feet - 24.8f * c, c, face, walk, ph)

    when (act) {
        1 -> {   // nado crawl de lado a lado (um pouco maior pra aparecer bem na água)
            @Suppress("NAME_SHADOWING") val c = c * 1.25f
            @Suppress("NAME_SHADOWING") val q = c / 2f
            val w = t * 0.75f + x
            val sx = px + sin(w) * 2.6f * u
            val dir = if (cos(w) >= 0f) 1f else -1f
            val agua = 3.95f * u + sin(t * 3.2f + x) * q
            // corpo visto por baixo d'água
            drawRect(bShade(shirt, 0.8f).copy(alpha = 0.55f), Offset(sx - dir * 9f * c - 5f * c, agua), Size(10f * c, 3f * c))
            drawRect(calca.copy(alpha = 0.45f), Offset(sx - dir * 17f * c - 4f * c, agua + q), Size(8f * c, 2.4f * c))
            for (i in 0..1) {   // pernas batendo
                val bate = sin(t * 13f + i * PI.toFloat())
                val pe = Offset(sx - dir * 23f * c, agua + (1f - bate * 2.2f) * c)
                drawRect(skin.copy(alpha = 0.75f), Offset(pe.x - 2f * c, pe.y), Size(4f * c, 1.5f * c))
                if (bate > 0.3f) for (k in 0..5) blk(Color.White, pe.x - dir * (k % 3) * 2f * c + (k - 3) * q, agua - ((k * 3 + (t * 14f).toInt()) % 6) * q * 1.4f, 2, 2, q)
            }
            fun braco(fase: Float, frente: Boolean) {
                val a = (t * 4.2f + fase) % (2f * PI.toFloat())
                val ombro = Offset(sx + dir * (if (frente) -4.5f else 2f) * c, agua - c)
                val mao = Offset(ombro.x - dir * cos(a) * 9f * c, agua - sin(a) * 9f * c)
                if (a < PI.toFloat()) {
                    val cotovelo = Offset((ombro.x + mao.x) / 2f - dir * 1.5f * c, min(ombro.y, mao.y) - 2.5f * c)
                    limb(if (frente) skin else bShade(skin, 0.8f), listOf(ombro, cotovelo, mao), 4, q)
                } else if (a < PI.toFloat() + 0.7f) {
                    for (k in 0..6) blk(Color.White, mao.x + (k - 3) * 2f * q, agua - (k % 3) * 2.5f * q, 2, 2, q)
                }
            }
            braco(PI.toFloat(), false)
            clipRect(0f, 0f, size.width, agua) {   // cabeça e ombros fora d'água
                rotate(dir * 10f, Offset(sx, agua)) { drawChar(roupa, sx - 6f * c, agua + 14f * c - 24.8f * c, c, dir < 0, 0f, 0f) }
            }
            braco(0f, true)
            // linha d'água e rastro
            for (k in -4..4) blk(Color.White.copy(alpha = 0.9f), sx + k * 3f * q + sin(t * 8f + k) * q, agua - (if (k % 2 == 0) q else 0f), 3, 1, q)
            for (k in 1..5) {
                val p = (t * 1.1f + k / 5f) % 1f
                val bx = sx - dir * (6f + p * 34f) * c
                for (lado in intArrayOf(-1, 1)) blk(Color.White.copy(alpha = 0.8f * (1f - p)), bx - 3f * q, agua + lado * p * 6f * c, 6, 1, q)
            }
        }
        2 -> {   // deitado na canga pegando sol
            blk(Color(0x44000000), px - 19f * c, py - 7f * c, 76, 30, q)
            blk(OUT, px - 19.5f * c, py - 10f * c, 78, 31, q)
            blk(Color(0xFFFFC233), px - 19f * c, py - 9.5f * c, 76, 29, q)
            for (i in 0 until 5) blk(Color(0xFFFF7A59), px - 19f * c + i * 8f * c, py - 9.5f * c, 6, 29, q)
            blk(Color(0xFFFFF4E2), px - 17f * c, py - 7f * c, 13, 19, q)   // travesseiro
            val pivo = Offset(px + 13f * c, py - 3f * c + sin(t * 1.6f) * q * 0.5f)
            rotate(-90f, pivo) {
                boneco(roupa, pivo.x, pivo.y, false)
                val left0 = pivo.x - 6f * c; val top0 = pivo.y - 24.8f * c
                blk(skin, left0 + 3.5f * c, top0 + 24f * c, 6, 4, q); blk(skin, left0 + 6.5f * c, top0 + 24f * c, 6, 4, q)   // descalço
                blk(OUT, left0 + 3.5f * c, top0 + 4f * c, 13, 1, q)                                                            // óculos escuros
                blk(Color(0xFF15161F), left0 + 4f * c, top0 + 4f * c, 5, 4, q); blk(Color(0xFF15161F), left0 + 7f * c, top0 + 4f * c, 5, 4, q)
                blk(Color(0xFF6FD8FF), left0 + 4.5f * c, top0 + 4.5f * c, 1, 1, q); blk(Color(0xFF6FD8FF), left0 + 7.5f * c, top0 + 4.5f * c, 1, 1, q)
            }
            // água de coco do lado
            val cx = px - 21f * c; val cy = py + 3f * c
            blk(OUT, cx - 3f * c, cy - 3f * c, 12, 12, q); blk(Color(0xFF4E9A3A), cx - 2.5f * c, cy - 2.5f * c, 10, 10, q)
            blk(Color(0xFF8FD060), cx - 2f * c, cy - 2f * c, 3, 3, q); limb(Color(0xFFE5484D), listOf(Offset(cx, cy - 2f * c), Offset(cx + 2f * c, cy - 7f * c)), 1, q)
            for (k in 0..5) {   // brilhos
                val p = (t * 0.7f + k / 6f) % 1f
                val a = sin(p * PI.toFloat())
                val bx = px + (k - 2.5f) * 6f * c; val by = py - (8f + (k % 3) * 4f + p * 5f) * c
                val cor = Color(0xFFFFF3A0).copy(alpha = a)
                blk(cor, bx, by - 2f * q, 1, 5, q); blk(cor, bx - 2f * q, by, 5, 1, q)
            }
        }
        6, 7 -> {   // sentado na canga (6) ou abraçando os joelhos vendo o tempo (7)
            val chao = py
            blk(Color(0x44000000), px - 9f * c, chao - 2f * c, 40, 12, q)
            blk(OUT, px - 10.5f * c, chao - 4.5f * c, 42, 16, q)
            blk(Color(0xFF2BB7B0), px - 10f * c, chao - 4f * c, 40, 14, q)
            for (i in 0 until 5) blk(Color(0xFFFFF4E2), px - 9f * c + i * 4.4f * c, chao - 4f * c, 3, 14, q)
            val respira = if (sin(t * 2f + x) > 0f) q else 0f
            val quadril = chao - 2.5f * c
            val alto = if (act == 6) quadril - respira else quadril - 1.5f * c - respira
            clipRect(0f, 0f, size.width, alto) { boneco(roupa, px, alto + 8.3f * c) }
            val x0 = px - 7f * c
            if (act == 6) {
                if (respira > 0f) blk(calca, px - 4f * c, quadril - q, 17, 2, q)
                pernas(PERNAS_CRUZADAS, x0, quadril - q, q, calca, skin)
            } else {
                pernas(JOELHOS, x0, quadril - 5f * c, q, calca, skin)
            }
            for (k in 0..1) {   // notinhas de paz
                val p = (t * 0.45f + k * 0.5f) % 1f
                val nx = px + (8f + sin(p * 6f) * 2f) * c; val ny = py - (20f + p * 10f) * c
                val cor = Color.White.copy(alpha = sin(p * PI.toFloat()))
                blk(cor, nx, ny, 3, 2, q); blk(cor, nx + 2f * q, ny - 5f * q, 1, 5, q); blk(cor, nx + 3f * q, ny - 5f * q, 2, 1, q)
            }
        }
        3 -> {   // vento: soltando pipa, cabelo voando
            val bx = px + sin(t * 2.3f) * q
            boneco(l, bx, py, false)
            val topo = py - 24.8f * c
            if (l.hairStyle != 3) for (k in 0..3) {
                val onda = sin(t * 11f + k) * 1.2f * c
                limb(hair, listOf(Offset(bx - 3.5f * c, topo + (2f + k * 2f) * c), Offset(bx - (7f + k % 2 * 2f) * c, topo + (2.5f + k * 2f) * c + onda)), 2, q)
            }
            val kx = px + 3.2f * u + sin(t * 1.4f) * 0.6f * u
            val ky = 1.7f * u + sin(t * 2.1f) * 0.35f * u
            val mao = Offset(bx + 5f * c, py - 10f * c)
            limb(skin, listOf(Offset(bx + 3f * c, py - 13f * c), mao), 3, q)
            var antes = mao
            for (i in 1..16) {   // linha da pipa, com barriga
                val k = i / 16f
                val p = Offset(mao.x + (kx - mao.x) * k, mao.y + (ky - mao.y) * k + sin(k * PI.toFloat()) * 0.5f * u)
                drawLine(Color(0xDD3A3040), antes, p, q * 0.6f); antes = p
            }
            for (j in -10..12) {
                val half = if (j < 0) 10 + j else (12 - j) * 10 / 12
                blk(OUT, kx - (half + 1) * q, ky + j * q, half * 2 + 3, 1, q)
                blk(if (j < 0) Color(0xFFFF4F5E) else Color(0xFFFFC233), kx - half * q, ky + j * q, half + 1, 1, q)
                blk(if (j < 0) Color(0xFF2D9CFF) else Color(0xFF38C172), kx + q, ky + j * q, half, 1, q)
            }
            for (i in 1..7) {
                val tx = kx - i * 3f * q + sin(t * 9f - i) * 2f * q; val ty = ky + (12 + i * 3) * q
                blk(if (i % 2 == 0) Color(0xFFFF4F5E) else Color(0xFFFFF4E2), tx, ty, 3, 2, q)
            }
            for (k in 0..6) {   // rajadas e folhas
                val p = (t * 0.55f + k * 0.143f) % 1f
                val wx = p * (size.width + 6f * u) - 3f * u; val wy = (3.8f + (k * 1.37f) % 6f) * u + sin(p * 9f + k) * 4f * q
                val cor = Color.White.copy(alpha = 0.75f)
                blk(cor, wx, wy, 16, 1, q); blk(cor, wx + 16f * q, wy - q, 4, 1, q); blk(cor, wx + 19f * q, wy - 4f * q, 1, 3, q); blk(cor, wx + 16f * q, wy - 4f * q, 3, 1, q)
                if (k % 2 == 0) blk(Color(0xFF53BC5E), wx + 30f * q, wy + sin(t * 8f + k) * 6f * q, 3, 2, q)
            }
        }
        4 -> {   // banho de chuveiro
            val pulo = if (sin(t * 7f) > 0.4f) q else 0f
            val vira = ((t * 0.8f).toInt() % 2) == 0
            boneco(roupa, px, py - pulo, vira)
            val bico = 4.85f * u
            val topo = py - 24.8f * c
            val agua = Color(0xFF8FDcFF)
            for (k in 0 until 26) {
                val p = (t * 2.4f + k * 0.381f) % 1f
                val abre = (k % 9 - 4) * (0.6f + p * 1.3f) * c
                val yy = bico + p * (py - bico)
                if (k % 3 != 0 || yy < topo + 4f * c) blk(if (k % 2 == 0) agua else Color.White, px + abre, yy, 1, 4, q)
            }
            val espuma = listOf(-3f to 1f, 0f to -0.5f, 3f to 0.8f, -1.5f to -0.2f, 1.8f to -0.3f)
            espuma.forEachIndexed { i, (ex, ey) ->
                val w = if (sin(t * 6f + i) > 0f) q else 0f
                val fx = px + ex * c; val fy = topo + ey * c + w - pulo
                blk(Color(0xFFBFE4FF), fx - 2f * q, fy - q, 5, 4, q); blk(Color.White, fx - q, fy - 2f * q, 4, 4, q)
            }
            for (k in 0..5) {   // bolhas subindo
                val p = (t * 0.6f + k / 6f) % 1f
                val bx = px + ((k % 2) * 2 - 1) * (6f + (k % 3) * 2f) * c + sin(t * 3f + k) * c
                val by = py - (5f + p * 22f) * c
                val cor = Color.White.copy(alpha = 0.95f * (1f - p))
                blk(cor, bx, by - 2f * q, 3, 1, q); blk(cor, bx, by + 2f * q, 3, 1, q); blk(cor, bx - q, by - q, 1, 3, q); blk(cor, bx + 3f * q, by - q, 1, 3, q)
            }
            for (k in -3..3) {   // respingos no chão
                val p = (t * 3f + k * 0.29f) % 1f
                blk(agua.copy(alpha = 1f - p), px + k * (2f + p * 2f) * c, py - sin(p * PI.toFloat()) * 3f * c, 2, 1, q)
            }
        }
    }
}

// =====================================================================================
//  MENU
// =====================================================================================

private class BeachItem(val act: Int, val nome: String, val info: String, val alvo: Offset)

private val ITENS = listOf(
    BeachItem(1, "Nadar", "45 min · -sede", Offset(8f, 5.1f)),
    BeachItem(2, "Tomar sol", "30 min", Offset(4.5f, 9.2f)),
    BeachItem(3, "Soltar pipa", "20 min · vento", Offset(8f, 8.4f)),
    BeachItem(4, "Chuveiro", "10 min", Offset(10.35f, 7.5f)),
    BeachItem(6, "Sentar", "1 hora", Offset(7.4f, 9.4f)),
    BeachItem(7, "Ver o tempo", "3 horas", Offset(7.4f, 9.4f)),
)

/** miniatura desenhada em pixel art para cada botão */
private fun miniatura(a: Int): ImageBitmap {
    val p = Pix(48, 30)
    val por = a == 7
    p.grad(0, 14, if (por) intArrayOf(rgb(0xFF5A4A92), rgb(0xFFF07A70), rgb(0xFFFFC46A)) else intArrayOf(rgb(0xFF4AA8F0), rgb(0xFFCDEEFF)))
    if (a == 4) p.r(0xFF8FD4F4, 0, 14, 48, 6) else p.grad(14, 20, if (por) intArrayOf(rgb(0xFF7A4A80), rgb(0xFFE08A70)) else intArrayOf(rgb(0xFF1479BE), rgb(0xFF3CD0CC)))
    p.r(0xFFFFFFFF, 0, 19, 48, 1); p.r(if (por) 0xFFD9A070 else 0xFFF2D69A, 0, 20, 48, 10)
    for (k in 0 until 24) p.r(0x66B8864A, (k * 29) % 48, 21 + (k * 7) % 9, 1, 1)
    fun cabeca(x: Int, y: Int) = sprite(11, 11) { r(0xFFD99A62, 2, 3, 7, 6); r(0xFF3A2418, 1, 1, 9, 3); r(0xFF3A2418, 1, 3, 2, 3); r(0xFF1C1420, 4, 5, 1, 2); r(0xFF1C1420, 7, 5, 1, 2) }.also { p.stamp(it, x, y) }
    fun peca(f: Pix.() -> Unit) = p.stamp(sprite(48, 30, f = f), 0, 0)
    when (a) {
        1 -> {
            p.r(0xFF1479BE, 0, 14, 48, 16); p.r(0xFF1FA0CC, 0, 20, 48, 10)
            cabeca(19, 9); peca { line(0xFFD99A62, 29, 18, 33, 10, 3); line(0xFFD99A62, 33, 10, 39, 16, 3) }
            for (x in intArrayOf(2, 12, 22, 32, 42)) { p.r(0xFFCFF6FF, x, 19, 6, 2); p.r(0xFF8FE0F0, x + 3, 25, 6, 1) }
            p.r(0xFFFFFFFF, 8, 14, 2, 2); p.r(0xFFFFFFFF, 12, 11, 2, 2); p.r(0xFFFFFFFF, 40, 12, 2, 2)
        }
        2 -> {
            p.oval(0x55FFF3A0, 37, 7, 8, 8); p.oval(0xFFFFE45C, 37, 7, 5, 5)
            peca { r(0xFFFF7A59, 4, 21, 40, 6); for (i in 0 until 5) r(0xFFFFC233, 6 + i * 8, 21, 4, 6) }
            peca { r(0xFFD99A62, 8, 18, 7, 6); r(0xFF1C1420, 10, 19, 2, 4); r(0xFF2D9CFF, 15, 19, 12, 5); r(0xFF7B1F2B, 27, 20, 7, 4); r(0xFFD99A62, 34, 21, 8, 3) }
        }
        3 -> {
            peca {
                for (j in -7..8) { val h = if (j < 0) 7 + j else (8 - j) * 7 / 8; r(if (j < 0) 0xFFFF4F5E else 0xFFFFC233, 30 - h, 9 + j, h + 1, 1); r(if (j < 0) 0xFF2D9CFF else 0xFF38C172, 31, 9 + j, h, 1) }
            }
            p.line(0xFF3A3040, 30, 17, 12, 27)
            p.r(0xFFFFF4E2, 26, 20, 2, 2); p.r(0xFFFF4F5E, 22, 22, 2, 2)
            for ((x, y) in listOf(2 to 6, 6 to 14, 36 to 22)) { p.r(0xFFFFFFFF, x, y, 9, 1); p.r(0xFFFFFFFF, x + 9, y - 2, 1, 2); p.r(0xFFFFFFFF, x + 7, y - 2, 2, 1) }
        }
        4 -> {
            peca { r(0xFFB8C4D0, 36, 3, 3, 23); r(0xFFB8C4D0, 26, 3, 11, 2); r(0xFF8FA0B0, 21, 5, 9, 3) }
            cabeca(20, 14)
            peca { r(0xFF2D9CFF, 22, 24, 7, 5) }
            for (k in 0 until 14) p.r(0xFFEFFCFF, 20 + (k * 5) % 12, 9 + (k * 3) % 14, 1, 2)
            p.oval(0xFFFFFFFF, 23, 14, 2, 2); p.oval(0xFFFFFFFF, 28, 14, 2, 1)
        }
        else -> {
            if (a == 7) { p.oval(0x66FFD060, 36, 15, 9, 9); p.oval(0xFFFFE45C, 36, 15, 6, 6); p.r(0xFFE08A70, 27, 18, 19, 1) }
            else { p.oval(0xFFFFE45C, 40, 6, 4, 4) }
            peca { r(0xFF2BB7B0, 6, 25, 26, 4) }
            cabeca(12, 7)
            peca { r(0xFF2D9CFF, 14, 18, 7, 7) }
            if (a == 6) peca { r(0xFF7B1F2B, 8, 23, 19, 4); r(0xFFD99A62, 8, 25, 4, 2); r(0xFFD99A62, 23, 25, 4, 2) }
            else peca { line(0xFF7B1F2B, 20, 23, 25, 17, 3); line(0xFFD99A62, 25, 17, 28, 25, 3); r(0xFF7B1F2B, 15, 23, 8, 3) }
        }
    }
    return p.bitmap()
}

/** menu da praia: placas de madeira com miniaturas; mostra o andamento da atividade */
@Composable
fun BeachMenu(act: Int, progress: () -> Float, go: (Int, Float, Float) -> Unit) {
    val minis = remember { ITENS.associate { it.act to miniatura(it.act) } }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ITENS.chunked(3).forEach { linha ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                linha.forEach { item ->
                    val ativo = act == item.act
                    Column(
                        Modifier.weight(1f).alpha(if (act == 0 || ativo) 1f else 0.4f)
                            .clip(RoundedCornerShape(10.dp)).background(Color(0xFF6E4424))
                            .border(if (ativo) 3.dp else 2.dp, if (ativo) Color(0xFFFFD45C) else Color(0xFFB97A45), RoundedCornerShape(10.dp))
                            .clickable(enabled = act == 0) { go(item.act, item.alvo.x, item.alvo.y) }
                            .padding(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Canvas(Modifier.fillMaxWidth().aspectRatio(48f / 30f).clip(RoundedCornerShape(6.dp))) {
                            blit(minis.getValue(item.act), 0f, 0f, size.width, size.height)
                        }
                        Text(item.nome, fontSize = 12.sp, maxLines = 1, color = Color(0xFFFFF1C4))
                        Text(item.info, fontSize = 9.sp, maxLines = 1, color = Color(0xFFE0B88A))
                        Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                            if (ativo) {
                                drawRect(Color(0xFF3A2414))
                                drawRect(Color(0xFF5FE08A), size = Size(size.width * progress().coerceIn(0f, 1f), size.height))
                            }
                        }
                    }
                }
            }
        }
    }
}
