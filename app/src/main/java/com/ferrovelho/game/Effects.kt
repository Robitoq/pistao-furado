package com.ferrovelho.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.sin

/** Efeitos 2D por cima da cena: grama e bandeira ao vento, fogo, névoa e correção de cor. */
fun DrawScope.sceneEffects(cam: Float, s: Float, minutes: Int, t: Float) {
    fun on(x: Float, half: Float) = x + half > cam && x - half < cam + VIEW_W
    fun dot(c: Color, x: Float, y: Float, w: Float, h: Float) = drawRect(c, Offset((x - cam) * s, y * s), Size(w * s, h * s))
    val night = minutes >= 18 * 60 || minutes < 6 * 60

    // grama do parque, cada tufo balançando no seu tempo
    if (on(PARK_X, 130f)) for (i in 0 until 90) {
        val x = PARK_X - 120f + i * 2.7f
        val sway = sin(t * 2.2f + i * 0.6f) * 1.4f
        val high = 3f + (i * 7 % 4)
        drawLine(
            if (i % 3 == 0) Color(0xFF7CC45A) else Color(0xFF4E9A45),
            Offset((x - cam) * s, 120f * s), Offset((x - cam + sway) * s, (120f - high) * s), 0.8f * s,
        )
    }

    // bandeira de pano na concessionária
    if (on(DEALER_X, 100f)) {
        dot(Color(0xFFB0B6C0), DEALER_X - 80f, 50f, 1.5f, 70f)
        for (i in 0 until 16) {
            val wave = sin(t * 4f - i * 0.55f) * i * 0.14f
            dot(if (i % 4 < 2) Color(0xFFFFC233) else Color(0xFFE5A400), DEALER_X - 78.5f + i * 1.5f, 51f + wave, 1.6f, 11f)
        }
    }

    // tambor com fogo nos ferros-velhos, à noite
    if (night) for (yard in YARD_X) {
        val x = yard + 55f
        if (!on(x, 30f)) continue
        val glow = Offset((x + 4f - cam) * s, 106f * s)
        val r = (22f + sin(t * 9f) * 2f) * s
        drawCircle(Brush.radialGradient(listOf(Color(0x77FF9A2E), Color.Transparent), glow, r), r, glow, blendMode = BlendMode.Plus)
        for (i in 0 until 18) {
            val age = (t * 1.6f + i * 0.137f) % 1f
            val size = (1f - age) * 3f + 0.6f
            val color = if (age < 0.25f) Color(0xFFFFF1A8) else if (age < 0.6f) Color(0xFFFF9A2E) else Color(0xFFD84315)
            dot(color.copy(alpha = 1f - age * 0.8f), x + 1f + (i * 5 % 6) + sin(t * 6f + i) * age * 2f, 108f - age * 16f, size, size)
        }
        dot(Color(0xFF4A3B32), x, 108f, 9f, 13f)
        dot(Color(0xFF6B5446), x, 111f, 9f, 1.5f)
    }

    // névoa baixa de manhã cedo e de madrugada, em camadas que se movem
    if (minutes in 0 until 8 * 60) for (i in 0 until 6) {
        val c = Offset(((i * 260f + t * (20f + i * 6f)) % (size.width + 500f)) - 250f, (104f + i % 3 * 12f) * s)
        val r = 60f * s
        drawCircle(Brush.radialGradient(listOf(Color(0x33D6E2EA), Color.Transparent), c, r), r, c)
    }

    // correção de cor: quente no fim da tarde, fria à noite, e cantos levemente escuros
    if (minutes in (16 * 60 + 30) until 18 * 60) drawRect(Color(0x1AFF8A3D))
    else if (night) drawRect(Color(0x14203A7A))
    val mid = Offset(size.width / 2f, size.height / 2f)
    drawRect(Brush.radialGradient(0.6f to Color.Transparent, 1f to Color(0x55000000), center = mid, radius = size.height * 0.75f))
}

/** Sombra suave junto às fachadas e poças que refletem céu e postes. Vai por cima do chão, antes do trânsito. */
fun DrawScope.groundEffects(cam: Float, s: Float, minutes: Int, day: Int, t: Float, lamps: List<Float>) {
    val night = minutes >= 18 * 60 || minutes < 6 * 60
    // oclusão de ambiente: o encontro da parede com a calçada escurece
    drawRect(Brush.verticalGradient(listOf(Color(0x55000000), Color.Transparent), 116f * s, 122f * s), Offset(0f, 116f * s), Size(size.width, 6f * s))
    val wet = rainy(day)
    // uma poça a cada 170 unidades, com tamanho sorteado pela posição (geração procedural)
    var n = (cam / 170f).toInt() - 1
    while (n * 170f < cam + VIEW_W + 40f) {
        val seed = (n * 7349 and 1023) / 1023f
        if (wet || seed > 0.72f) {
            val x = n * 170f + seed * 90f
            val w = (18f + seed * 26f) * s
            val h = (3.5f + seed * 2f) * s
            val left = (x - cam) * s
            val top = (134f + seed * 8f) * s
            val sky = if (night) Color(0xFF26345C) else Color(0xFF8FB8D8)
            drawOval(Brush.verticalGradient(listOf(sky.copy(alpha = 0.75f), Color(0x88101822)), top, top + h), Offset(left, top), Size(w, h))
            // reflexo tremido do poste mais próximo
            val lamp = lamps.firstOrNull { it > x - 10f && it < x + w / s + 10f }
            if (night && lamp != null) for (i in 0 until 4) {
                val dx = sin(t * 3f + i * 1.7f) * 1.2f
                drawRect(Color(0xAAFFD58A), Offset((lamp - cam + dx) * s, top + i * h / 4.5f), Size(2f * s, h / 8f), alpha = 1f - i * 0.2f, blendMode = BlendMode.Plus)
            }
            if (wet) for (i in 0 until 2) {                       // anéis de pingo
                val age = (t * 1.3f + i * 0.5f + seed) % 1f
                drawOval(
                    Color.White.copy(alpha = 0.5f * (1f - age)), Offset(left + w * (0.3f + i * 0.35f) - age * 4f * s, top + h / 2f - age * s),
                    Size(age * 8f * s, age * 2f * s), style = androidx.compose.ui.graphics.drawscope.Stroke(0.4f * s),
                )
            }
        }
        n++
    }
}

/** Brilho (bloom) em volta das lâmpadas à noite. Só desenha o que está na tela. */
fun DrawScope.lampBloom(cam: Float, s: Float, minutes: Int, lamps: List<Float>) {
    if (minutes in 6 * 60 until 18 * 60 || !Gfx.high) return
    for (x in lamps) {
        if (x < cam - 30f || x > cam + VIEW_W + 30f) continue
        val c = Offset((x - cam) * s, 76f * s)
        val r = 20f * s
        drawCircle(Brush.radialGradient(listOf(Color(0x66FFE3A6), Color(0x22FFC86A), Color.Transparent), c, r), r, c, blendMode = BlendMode.Plus)
    }
}

/** Rua molhada (lisa, reflete as luzes) e véu de distância no fundo, imitando desfoque de profundidade. */
fun DrawScope.wetRoad(cam: Float, s: Float, minutes: Int, day: Int, t: Float, lamps: List<Float>) {
    val night = minutes >= 18 * 60 || minutes < 6 * 60
    if (!rainy(day)) return
    drawRect(Color(0x33465A78), Offset(0f, 126f * s), Size(size.width, 24f * s))
    if (night) for (x in lamps) {
        if (x < cam - 20f || x > cam + VIEW_W + 20f) continue
        for (i in 0 until 10) {
            val wob = sin(t * 2.5f + i + x) * (1f + i * 0.25f)
            drawRect(Color(0xFFFFD58A), Offset((x - cam - 2f + wob) * s, (127f + i * 2.2f) * s), Size(4f * s, 1.1f * s), alpha = 0.45f - i * 0.04f, blendMode = BlendMode.Plus)
        }
    }
}
