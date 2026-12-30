package com.ferrovelho.game

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import kotlin.math.sin

// ------------------------------------------------------------ subdivisão + verniz (clearcoat)

/** Subdivisão de pixel art (Scale2x): cada pixel vira 4 e as diagonais são suavizadas. */
fun scale2x(px: IntArray, w: Int, h: Int): IntArray {
    val out = IntArray(w * h * 4)
    for (y in 0 until h) for (x in 0 until w) {
        val p = px[y * w + x]
        val a = if (y > 0) px[(y - 1) * w + x] else p
        val b = if (x < w - 1) px[y * w + x + 1] else p
        val c = if (x > 0) px[y * w + x - 1] else p
        val d = if (y < h - 1) px[(y + 1) * w + x] else p
        val o = y * 2 * w * 2 + x * 2
        out[o] = if (c == a && c != d && a != b) a else p
        out[o + 1] = if (a == b && a != c && b != d) b else p
        out[o + w * 2] = if (d == c && d != b && c != a) c else p
        out[o + w * 2 + 1] = if (b == d && b != a && d != c) d else p
    }
    return out
}

/** Verniz: reflexo do céu no alto, faixa brilhante e reflexo do chão, só nos pixels de pintura. */
fun clearcoat(px: IntArray, paint: BooleanArray, w: Int, h: Int, gloss: Float) {
    var top = h
    var bottom = -1
    for (k in paint.indices) if (paint[k]) {
        val y = k / w
        if (y < top) top = y
        if (y > bottom) bottom = y
    }
    if (bottom <= top || gloss <= 0f) return
    fun mix(c: Int, to: Int, t: Float): Int {
        var r = 0xFF shl 24
        for (sh in intArrayOf(16, 8, 0)) {
            val v = (c shr sh) and 255
            r = r or ((v + (((to shr sh) and 255) - v) * t).toInt() shl sh)
        }
        return r
    }
    for (y in 0 until h * 2) for (x in 0 until w * 2) {
        if (!paint[(y / 2) * w + x / 2]) continue
        val k = y * w * 2 + x
        val v = (y / 2f - top) / (bottom - top)
        if (v < 0.2f) px[k] = mix(px[k], 0xCFE8FF, 0.22f * gloss)
        if (v in 0.32f..0.42f) px[k] = mix(px[k], 0xFFFFFF, 0.38f * gloss)
        if (v > 0.82f) px[k] = mix(px[k], 0x8A7A68, 0.16f * gloss)
        if ((x + y) % 46 < 4 && v < 0.6f) px[k] = mix(px[k], 0xFFFFFF, 0.2f * gloss)
    }
}

// ------------------------------------------------------------ prédios modulares

private const val FLOOR_H = 11f
private const val GROUND_H = 16f
private val WALLS = longArrayOf(0xFFD9A066, 0xFFB5655A, 0xFF7FA6B8, 0xFFC9C2B0, 0xFF8FA876, 0xFFA88BB0)
private val NEONS = longArrayOf(0xFFFF2BD6, 0xFF00E5FF, 0xFF76FF03, 0xFFFFC400)
private val SIGNS = listOf("BAR", "LANCHES", "HOTEL", "24H", "AÇAÍ", "PIZZA")

private fun floorsOf(h: Float): Int = ((h - GROUND_H - 4f) / FLOOR_H).toInt().coerceAtLeast(1)
private fun colsOf(w: Float): Int = (w / 11f).toInt().coerceAtLeast(1)

/** Monta o prédio por módulos: térreo + N andares + telhado. */
fun DrawScope.drawModBuilding(idx: Int, x: Float, w: Float, h: Float, cam: Float, s: Float) {
    val wall = Color(WALLS[idx % WALLS.size])
    val dark = Color(0x40000000)
    val glass = Color(0xFF39556B)
    val floors = floorsOf(h)
    val cols = colsOf(w)
    val cw = w / cols
    val base = 104f - GROUND_H
    // térreo: porta, vitrine e toldo listrado
    wr(wall, x, base, w, GROUND_H, cam, s)
    wr(dark, x, base, w, GROUND_H, cam, s)
    wr(Color(0xFF4E342E), x + 3f, 92f, 7f, 12f, cam, s)
    wr(glass, x + 13f, 93f, (w - 16f).coerceAtLeast(0f), 8f, cam, s)
    var a = 0
    while (a * 4f < w) {
        wr(if (a % 2 == 0) Color(0xFFE53935) else Color(0xFFF5F5F5), x + a * 4f, base + 1f, minOf(4f, w - a * 4f), 2.5f, cam, s)
        a++
    }
    ao(x, base + 3.5f, w, 5f, cam, s)   // sombra sob o toldo
    // andares: o mesmo módulo de janela repetido, com 3 variações por prédio
    for (f in 0 until floors) {
        val y = base - (f + 1) * FLOOR_H
        wr(wall, x, y, w, FLOOR_H, cam, s)
        pbrWall(idx, x, y, w, FLOOR_H, cam, s)
        wr(dark, x, y + FLOOR_H - 1f, w, 1f, cam, s)
        for (c in 0 until cols) {
            val wx = x + c * cw + cw / 2f - 3f
            wr(Color(0xFFEDE7DA), wx - 0.7f, y + 1.8f, 7.4f, 7.4f, cam, s)
            wr(glass, wx, y + 2.5f, 6f, 6f, cam, s)
            wr(Color(0x66FFFFFF), wx + 0.6f, y + 3f, 1.4f, 3f, cam, s)
            when (idx % 3) {
                0 -> wr(Color(0xFF333333), wx - 1f, y + 8.5f, 8f, 0.8f, cam, s)   // sacada
                1 -> wr(Color(0xFFEDE7DA), wx + 2.7f, y + 2.5f, 0.6f, 6f, cam, s)  // caixilho
                else -> if ((c + f) % 3 == 0) wr(Color(0xFFB0BEC5), wx + 1f, y + 9f, 4f, 2f, cam, s) // ar-condicionado
            }
        }
    }
    // telhado
    val top = base - floors * FLOOR_H
    ao(x, top, w, 6f, cam, s)
    ao(x, 97f, w, 7f, cam, s, down = false)
    ao(x - 3f, 104f, w + 6f, 4f, cam, s)
    wr(wall, x - 1f, top - 3f, w + 2f, 3f, cam, s)
    wr(dark, x - 1f, top - 1f, w + 2f, 1f, cam, s)
    if (idx % 2 == 0) wr(Color(0xFF1E88E5), x + w * 0.6f, top - 9f, 8f, 6f, cam, s)  // caixa d'água
    else wr(Color(0xFF37474F), x + w * 0.3f, top - 11f, 0.8f, 8f, cam, s)           // antena
}

/** Noite: janelas acesas, vitrine e letreiro neon (desenhar por cima da escuridão). */
fun DrawScope.drawModBuildingLit(idx: Int, x: Float, w: Float, h: Float, cam: Float, s: Float, t: Float, night: Float, p: Paint) {
    val floors = floorsOf(h)
    val cols = colsOf(w)
    val cw = w / cols
    val base = 104f - GROUND_H
    for (f in 0 until floors) for (c in 0 until cols) {
        if ((idx * 31 + f * 17 + c * 7) % 5 >= 2) continue
        wr(Color(0xFFFFE08A).copy(alpha = night), x + c * cw + cw / 2f - 3f, base - (f + 1) * FLOOR_H + 2.5f, 6f, 6f, cam, s)
    }
    wr(Color(0xFFFFD27A).copy(alpha = 0.7f * night), x + 13f, 93f, (w - 16f).coerceAtLeast(0f), 8f, cam, s)
    if (w < 30f) return
    val nc = Color(NEONS[idx % NEONS.size])
    // pisca de vez em quando, como tubo velho
    val k = night * if (sin(t * 11f + idx) * sin(t * 3.7f + idx * 2) > 0.85f) 0.35f else 1f
    val mid = x + w / 2f
    wr(Color(0xFF101018).copy(alpha = 0.85f * night), mid - 14f, base - 7f, 28f, 9f, cam, s)
    wr(nc.copy(alpha = k), mid - 14f, base - 7f, 28f, 0.8f, cam, s)
    wr(nc.copy(alpha = k), mid - 14f, base + 1.2f, 28f, 0.8f, cam, s)
    glow(Offset((mid - cam) * s, (base - 2.5f) * s), 24f * s, nc.copy(alpha = 0.35f * k))
    glow(Offset((mid - cam) * s, 110f * s), 22f * s, nc.copy(alpha = 0.22f * k))  // reflexo na calçada
    label(p, SIGNS[idx % SIGNS.size], mid, base - 0.5f, cam, s, 5f, nc.copy(alpha = k).toArgb())
}

// ------------------------------------------------------------ PBR, AO, HDRI, partículas

/** Material da parede com relevo (luz vinda de cima/esquerda): tijolo, concreto ou reboco. */
fun DrawScope.pbrWall(idx: Int, x: Float, y: Float, w: Float, h: Float, cam: Float, s: Float) {
    if (!Gfx.high) return
    val light = Color(0x26FFFFFF)
    val shade = Color(0x2E000000)
    when (idx % 3) {
        0 -> {   // tijolo: junta com sombra em cima e brilho embaixo
            var row = 0
            while (row * 3f < h - 1f) {
                val yy = y + row * 3f
                wr(shade, x, yy, w, 0.45f, cam, s)
                wr(light, x, yy + 0.45f, w, 0.3f, cam, s)
                var bx = if (row % 2 == 0) 0f else 3f
                while (bx < w) { wr(shade, x + bx, yy, 0.45f, 3f, cam, s); bx += 6f }
                row++
            }
        }
        else -> {   // concreto / reboco: granulado fixo
            val n = (w * h / 14f).toInt()
            for (i in 0 until n) {
                val hx = ((i * 73 + idx * 19) % 997) / 997f
                val hy = ((i * 191 + idx * 7) % 991) / 991f
                wr(if (i % 2 == 0) light else shade, x + hx * (w - 1f), y + hy * (h - 1f), 0.8f, 0.6f, cam, s)
            }
        }
    }
    // reflexo especular lateral e lado na sombra
    drawRect(
        Brush.horizontalGradient(
            listOf(Color(0x22FFFFFF), Color.Transparent, Color(0x33000010)), (x - cam) * s, (x - cam + w) * s,
        ),
        Offset((x - cam) * s, y * s), Size(w * s, h * s),
    )
}

/** Oclusão de ambiente: faixa de sombra suave, escura em cima (down = true) ou embaixo. */
fun DrawScope.ao(x: Float, y: Float, w: Float, h: Float, cam: Float, s: Float, down: Boolean = true) {
    if (!Gfx.high) return
    val c = listOf(Color(0x66000010), Color.Transparent)
    drawRect(
        Brush.verticalGradient(if (down) c else c.reversed(), y * s, (y + h) * s),
        Offset((x - cam) * s, y * s), Size(w * s, h * s),
    )
}

/** Luz de céu estilo HDRI: clarão do sol (com bloom) de dia e névoa luminosa no horizonte. */
fun DrawScope.skyLight(oy: Float, s: Float, night: Float) {
    if (!Gfx.high) return
    val day = 1f - night
    if (day > 0.05f) {
        val sun = Offset(size.width * 0.78f, oy * 0.45f)
        glow(sun, 80f * s, Color(0xFFFFE3A3).copy(alpha = 0.45f * day))
        glow(sun, 24f * s, Color.White.copy(alpha = 0.6f * day))
    }
}

/** Névoa do fundo: ajuda a profundidade de campo. */
fun DrawScope.haze(oy: Float, s: Float, night: Float) {
    if (!Gfx.high) return
    val c = if (night > 0.5f) Color(0xFF26386E) else Color(0xFFE6F3FB)
    drawRect(
        Brush.verticalGradient(listOf(c.copy(alpha = 0f), c.copy(alpha = 0.55f)), oy + 40f * s, oy + 104f * s),
        Offset(0f, oy + 40f * s), Size(size.width, 64f * s),
    )
}

/** Fumaça do escapamento e poeira atrás do carro em movimento. */
fun DrawScope.exhaust(wx: Float, ground: Float, dir: Float, speed: Float, cam: Float, s: Float, t: Float) {
    if (!Gfx.high) return
    val power = (speed / 60f).coerceIn(0.25f, 1f)
    for (i in 0 until 10) {
        val life = (t * 1.6f + i / 10f) % 1f
        val x = wx - dir * (30f + life * 26f * power)
        val y = ground - 3f - life * 9f + sin(i * 2.3f + t * 4f)
        drawCircle(
            Color(0xFFB8BEC4).copy(alpha = (1f - life) * 0.45f * power),
            (1f + life * 3.5f) * s, Offset((x - cam) * s, y * s),
        )
        if (speed > 25f && i % 2 == 0) wr(
            Color(0xFFB89B72).copy(alpha = 1f - life), wx - dir * (22f + life * 30f), ground - life * 4f, 0.9f, 0.9f, cam, s,
        )
    }
}

/** Folhas ao vento de dia, vaga-lumes à noite. */
fun DrawScope.ambient(oy: Float, s: Float, t: Float, night: Float) {
    if (!Gfx.high) return
    for (i in 0 until 24) {
        val x = ((i * 137 + t * (6f + i % 5) * s) % (size.width + 40f * s)) - 20f * s
        val y = oy + (60f + (i * 29 % 55) + sin(t * 1.5f + i) * 5f) * s
        if (night > 0.5f) glow(Offset(x, y), 2.5f * s, Color(0xFFD4FF5A).copy(alpha = 0.4f + 0.4f * sin(t * 3f + i)))
        else if (i % 3 == 0) drawRect(Color(0xAA7CA043), Offset(x, y), Size(1.6f * s, s))
    }
}

// ------------------------------------------------------------ geometria procedural, reflexos, brilhos, cor

/** Morros gerados por código (soma de senos), em duas camadas com paralaxe. */
fun DrawScope.hills(cam: Float, oy: Float, s: Float, night: Float) {
    if (!Gfx.high) return
    for (layer in 0..1) {
        val par = 0.08f + layer * 0.08f
        val day = if (layer == 0) Color(0xFFA9C4DA) else Color(0xFF8DB09C)
        val dark = if (layer == 0) Color(0xFF172048) else Color(0xFF121A38)
        val path = Path()
        path.moveTo(0f, oy + 104f * s)
        var x = 0f
        while (x <= size.width + 8f * s) {
            val wx = x / s + cam * par + layer * 400f
            val h = 58f - layer * 22f + sin(wx * 0.017f) * 17f + sin(wx * 0.043f + 1.7f) * 8f + sin(wx * 0.11f) * 2.5f
            path.lineTo(x, oy + (104f - h) * s)
            x += 4f * s
        }
        path.lineTo(x, oy + 104f * s)
        path.close()
        drawPath(path, lerp(day, dark, night))
    }
}

/** Brilho de lente em estrela. */
fun DrawScope.flare(c: Offset, r: Float, color: Color) {
    if (!Gfx.high) return
    val soft = color.copy(alpha = 0f)
    drawRect(
        Brush.horizontalGradient(listOf(soft, color, soft), c.x - r, c.x + r),
        Offset(c.x - r, c.y - r * 0.04f), Size(r * 2f, r * 0.08f), blendMode = BlendMode.Plus,
    )
    drawRect(
        Brush.verticalGradient(listOf(soft, color, soft), c.y - r * 0.6f, c.y + r * 0.6f),
        Offset(c.x - r * 0.03f, c.y - r * 0.6f), Size(r * 0.06f, r * 1.2f), blendMode = BlendMode.Plus,
    )
}

/** Poeira flutuando dentro do cone do poste + reflexo vertical no asfalto. */
fun DrawScope.lampVolume(lc: Offset, s: Float, t: Float, night: Float) {
    if (!Gfx.high) return
    for (i in 0 until 14) {
        val p = (i * 0.073f + t * 0.06f) % 1f
        val dx = sin(i * 12.9f + t * 0.7f) * (3f + p * 20f)
        drawCircle(Color(0xFFFFE7B0).copy(alpha = 0.5f * night * (1f - p)), 0.5f * s, Offset(lc.x + dx * s, lc.y + p * 30f * s), blendMode = BlendMode.Plus)
    }
    drawRect(
        Brush.verticalGradient(listOf(Color(0xFFFFC66E).copy(alpha = 0.3f * night), Color.Transparent), 120f * s, 148f * s),
        Offset(lc.x - 2.5f * s, 120f * s), Size(5f * s, 28f * s), blendMode = BlendMode.Plus,
    )
}

/** Raios de sol atravessando o ar (luz volumétrica de dia). */
fun DrawScope.sunRays(oy: Float, s: Float, t: Float, night: Float) {
    if (!Gfx.high) return
    val day = 1f - night
    if (day <= 0.05f) return
    val sun = Offset(size.width * 0.78f, oy * 0.45f)
    val end = oy + 150f * s
    for (i in 0 until 5) {
        val x = sun.x - (170f - i * 55f) * s + sin(t * 0.25f + i) * 8f * s
        val ray = Path().apply {
            moveTo(sun.x, sun.y); lineTo(x, end); lineTo(x + (14f + i % 3 * 8f) * s, end); close()
        }
        drawPath(
            ray, Brush.verticalGradient(listOf(Color(0xFFFFE9B8).copy(alpha = 0.13f * day), Color.Transparent), sun.y, end),
            blendMode = BlendMode.Plus,
        )
    }
}

/** Correção de cor: quente de dia, alaranjada no entardecer, azulada à noite, com vinheta. */
fun DrawScope.colorGrade(night: Float) {
    if (!Gfx.high) return
    val dusk = 4f * night * (1f - night)
    val tint = lerp(lerp(Color(0xFFFFF6E8), Color(0xFFE4EAFF), night), Color(0xFFFFE0C4), dusk)
    drawRect(tint, blendMode = BlendMode.Modulate)
    drawRect(Color(0xFF10061C).copy(alpha = 0.035f), blendMode = BlendMode.Plus)
    drawRect(
        Brush.radialGradient(
            0.6f to Color.Transparent, 1f to Color(0x55000010),
            center = Offset(size.width / 2f, size.height / 2f), radius = size.maxDimension * 0.7f,
        ),
    )
}
