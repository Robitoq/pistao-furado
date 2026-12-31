package com.ferrovelho.game

import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.*
import kotlin.math.*

fun DrawScope.drawBeach(minutes: Int, u: Float, t: Float) {
    val nf = nightF(minutes)
    val warm = 4f * nf * (1f - nf)
    val w = 16.5f * u
    fun tom(dia: Long, noite: Long) = lerp(lerp(Color(dia), Color(noite), nf), Color(0xFFFF8A5C), warm * 0.35f)
    fun band(a: Float, b: Float, c1: Color, c2: Color) =
        drawRect(Brush.verticalGradient(listOf(c1, c2), a * u, b * u), Offset(0f, a * u), Size(w, (b - a) * u + 1f))
    band(0f, 1.3f, tom(0xFF5BB8F5, 0xFF0B1238), tom(0xFFCDEEFF, 0xFF26356B))
    val dia = minutes in 360 until 1140
    val f = if (dia) (minutes - 360) / 780f else ((minutes - 1140 + 1440) % 1440) / 660f
    val sun = Offset((2f + f.coerceIn(0f, 1f) * 12f) * u, 0.62f * u)
    drawCircle(Brush.radialGradient(listOf(if (dia) Color(0xAAFFF3B0) else Color(0x55FFFFFF), Color.Transparent), sun, 1.5f * u), 1.5f * u, sun)
    drawCircle(if (dia) Color(0xFFFFE14D) else Color(0xFFF0F3FF), 0.42f * u, sun)
    for (k in 0..2) {
        val x = ((k * 6.3f + t * 0.15f) % 19f - 1.5f) * u
        for (i in 0..3) drawCircle(Color.White.copy(alpha = 0.85f - nf * 0.6f), (0.2f + (i % 2) * 0.1f) * u, Offset(x + i * 0.27f * u, (0.45f + k * 0.18f) * u))
    }
    band(1.3f, 4.5f, tom(0xFF0B5FA8, 0xFF081C40), tom(0xFF35D0C8, 0xFF165A6E))
    for (row in 0 until 6) for (k in 0 until 9) {
        val x = ((k * 2.1f + row * 0.8f + t * (0.25f + row * 0.09f)) % 18.9f - 1f) * u
        val y = (1.55f + row * 0.46f + sin(t * 2f + k + row) * 0.05f) * u
        drawArc(Color.White.copy(alpha = 0.2f + row * 0.07f), 200f, 140f, false, Offset(x, y), Size((0.5f + row * 0.09f) * u, 0.22f * u), style = Stroke(0.05f * u))
    }
    // areia e espuma que vai e volta
    band(4.35f, 12f, tom(0xFFF6DFA8, 0xFF5A5368), tom(0xFFE8BE72, 0xFF3F3A50))
    val mare = sin(t * 1.3f) * 0.14f
    band(4.3f, 4.62f + mare, Color(0x8835D0C8), Color(0x55C89B55))
    for (k in 0 until 55) drawCircle(Color.White.copy(alpha = 0.9f - nf * 0.5f), (0.08f + (k % 3) * 0.04f) * u, Offset(k * 0.3f * u, (4.35f + mare * (1 + k % 2) + sin(k * 0.9f) * 0.07f) * u))
    for (k in 0 until 170) drawRect(if (k % 3 == 0) Color(0x66FFF4D0) else Color(0x44A8743A), Offset((k * 37 % 163) / 10f * u, (4.9f + (k * 53 % 71) / 10f) * u), Size(0.07f * u, 0.05f * u))
    for (k in 0 until 6) drawArc(Color(0xFFFFF1E0), 180f, 180f, true, Offset((1.3f + k * 2.7f) * u, (10.2f + (k % 3) * 0.5f) * u), Size(0.24f * u, 0.3f * u))
    fun box(c: Long, x: Float, y: Float, bw: Float, bh: Float) = drawRect(Color(c), Offset(x * u, y * u), Size(bw * u, bh * u))
    // toalha listrada
    for (i in 0 until 8) box(if (i % 2 == 0) 0xFFE5484D else 0xFFFFF3E0, 2.6f + i * 0.5f, 8.35f, 0.5f, 1.4f)
    // guarda-sol
    box(0x33000000, 3.2f, 8.1f, 2.6f, 0.22f)
    box(0xFF8D5B3A, 4.44f, 5.6f, 0.14f, 2.65f)
    for (i in 0 until 6) drawArc(Color(if (i % 2 == 0) 0xFFFF5A5F else 0xFFFFF3E0), 180f + i * 30f, 30.5f, true, Offset(2.8f * u, 4.7f * u), Size(3.4f * u, 2f * u))
    // chuveiro
    box(0xFF78909C, 10.3f, 4.8f, 0.18f, 2.6f); box(0xFFB0BEC5, 9.9f, 4.75f, 0.9f, 0.18f); box(0x55000000, 9.9f, 7.35f, 1f, 0.18f)
    // quiosque de madeira com telhado de palha
    box(0x33000000, 11.8f, 6.95f, 4.2f, 0.25f)
    box(0xFF5D3A22, 12.1f, 4.4f, 0.2f, 2f); box(0xFF5D3A22, 15.2f, 4.4f, 0.2f, 2f)
    box(0xFF3A2416, 12.3f, 4.6f, 2.9f, 1.1f)
    box(0xFFA8693C, 12f, 5.7f, 3.6f, 1.35f)
    for (i in 0 until 8) box(0xFF8A522C, 12.1f + i * 0.45f, 5.75f, 0.06f, 1.3f)
    box(0xFFD9A066, 11.85f, 5.6f, 3.9f, 0.22f)
    for (i in 0..2) { drawCircle(Color(0xFF4CAF50), 0.2f * u, Offset((12.8f + i * 0.9f) * u, 5.4f * u)); box(0xFFFF5252, 12.82f + i * 0.9f, 4.95f, 0.06f, 0.4f) }
    val teto = Path().apply { moveTo(11.5f * u, 4.55f * u); lineTo(13.8f * u, 3.2f * u); lineTo(16.1f * u, 4.55f * u); close() }
    drawPath(teto, Color(0xFFD9A441))
    for (i in 0 until 19) box(0xFFB8842F, 11.55f + i * 0.24f, 4.45f, 0.12f, 0.2f + (i % 3) * 0.1f)
}

/** animações da praia usando o mesmo boneco pixelado da cidade. act: 1 nadar, 2 sol, 3 vento, 4 banho, 6/7 sentar */
fun DrawScope.drawBeachAct(act: Int, l: Look, x: Float, y: Float, u: Float, c: Float, left: Boolean, t: Float) {
    val skin = Color(CSKIN[l.skin].value)
    fun boneco(px: Float, feet: Float, face: Boolean = left, walk: Float = 0f, ph: Float = t * 3f) =
        drawChar(l, px - 6f * c, feet - 24.8f * c, c, face, walk, ph)
    val px = x * u
    val py = y * u
    when (act) {
        1 -> {
            val sx = px + sin(t * 0.8f + x) * 1.6f * u
            val agua = 3.1f * u + sin(t * 3f + x) * 0.08f * u
            val dir = cos(t * 0.8f + x) < 0
            clipRect(0f, 0f, size.width, agua) { boneco(sx, agua + 11f * c, dir) }
            for (i in 0..1) {
                val a = t * 5f + i * PI.toFloat()
                val ombro = Offset(sx + (if (i == 0) -4f else 4f) * c, agua - c)
                val mao = Offset(ombro.x + cos(a) * 6f * c, min(agua, agua - sin(a) * 7f * c))
                drawLine(skin, ombro, mao, 2.2f * c, StrokeCap.Round)
                if (sin(a) < 0.2f) for (k in 0..3) drawCircle(Color.White, 0.8f * c, Offset(mao.x + (k - 1.5f) * 1.8f * c, agua - (k % 2) * 2f * c))
            }
            for (k in 0..2) {
                val p = (t * 0.9f + k / 3f) % 1f
                drawOval(Color.White.copy(alpha = 0.7f * (1f - p)), Offset(sx - (6f + p * 12f) * c, agua - (1f + p * 2f) * c), Size((12f + p * 24f) * c, (2f + p * 4f) * c), style = Stroke(0.7f * c))
            }
        }
        2 -> {
            val pivo = Offset(px + 12f * c, py - 3f * c)
            rotate(-90f, pivo) { boneco(pivo.x, pivo.y, false) }
            drawRect(Color(0xFF15161A), Offset(pivo.x - 20f * c, pivo.y - 4f * c), Size(1.5f * c, 7f * c)) // óculos escuros
            for (k in 0..2) {
                val p = (t * 0.5f + k / 3f) % 1f
                drawCircle(Color(0xFFFFE14D).copy(alpha = 1f - p), (1.6f - p) * c, Offset(px + (k - 1) * 8f * c, py - (8f + p * 18f) * c))
            }
        }
        6, 7 -> {
            val quadril = py - 4f * c
            drawOval(Color(0x44000000), Offset(px - 8f * c, py - 2f * c), Size(20f * c, 4f * c))
            val corpo = quadril + 7.8f * c + sin(t * 2f) * 0.25f * c
            clipRect(0f, 0f, size.width, quadril) { boneco(px, corpo) }
            val d = if (left) -1f else 1f
            val calca = Color(0xFF34405E)
            val joelho = Offset(px + d * 6f * c, quadril - 4f * c)
            val pe = Offset(px + d * 10f * c, py - c)
            drawLine(calca, Offset(px, quadril), joelho, 4f * c, StrokeCap.Round)
            drawLine(calca, joelho, pe, 3.2f * c, StrokeCap.Round)
            drawCircle(Color(0xFF17131F), 2f * c, pe)
        }
        3 -> {
            boneco(px + sin(t * 5f) * c, py, false)
            for (k in 0..4) {
                val p = (t * 0.8f + k / 5f) % 1f
                drawArc(Color.White.copy(alpha = sin(p * PI.toFloat()) * 0.9f), 200f, 150f, false, Offset(px + (p * 50f - 30f) * c, py - (24f - k * 5f) * c), Size(14f * c, 4f * c), style = Stroke(0.8f * c))
            }
        }
        4 -> {
            boneco(px, py, ((t * 1.2f).toInt() % 2) == 0)
            for (k in 0 until 14) {
                val p = (t * 2.2f + k * 0.37f) % 1f
                drawRect(Color(0xDD9BE1FF), Offset(px + (k % 7 - 3) * 1.6f * c, py - 30f * c + p * 30f * c), Size(0.7f * c, 2.5f * c))
            }
            for (k in 0..5) drawCircle(Color(0xCCFFFFFF), (1f + k % 2) * c, Offset(px + sin(t * 3f + k * 2f) * 5f * c, py - (6f + k * 2.5f) * c))
        }
    }
}

/** menu da praia: cartões com ícones desenhados */
@Composable
fun BeachMenu(go: (Int, Float, Float) -> Unit) {
    val itens = listOf(
        Triple(1, "Nadar", Offset(8f, 5.1f)), Triple(2, "Tomar sol", Offset(4.5f, 9f)), Triple(3, "Sentir o vento", Offset(8f, 8f)),
        Triple(4, "Banho", Offset(10.4f, 7.6f)), Triple(6, "Sentar na areia", Offset(7f, 8.6f)), Triple(7, "Ver o tempo passar", Offset(7f, 8.6f)),
    )
    itens.chunked(3).forEach { linha ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            linha.forEach { (a, nome, alvo) ->
                Column(
                    Modifier.weight(1f).height(84.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF232B3A))
                        .clickable { go(a, alvo.x, alvo.y) }.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.size(44.dp)) { icone(a) }
                    Text(nome, fontSize = 10.sp, maxLines = 1, color = Color(0xFFFFE9B0))
                }
            }
        }
    }
}

private fun DrawScope.icone(a: Int) {
    val s = size.width / 20f
    fun p(x: Float, y: Float) = Offset(x * s, y * s)
    val azul = Color(0xFF4FC3F7)
    val ouro = Color(0xFFFFCA45)
    fun linha(c: Color, x: Float, y: Float, x2: Float, y2: Float, w: Float = 2f) = drawLine(c, p(x, y), p(x2, y2), w * s, StrokeCap.Round)
    fun onda(y: Float) { for (i in 0..2) drawArc(azul, 180f, -180f, false, p(2f + i * 5.5f, y - 2f), Size(5.5f * s, 4f * s), style = Stroke(1.6f * s)) }
    when (a) {
        1 -> { drawCircle(Color(0xFFE0A875), 3f * s, p(10f, 7f)); linha(Color(0xFFE0A875), 11f, 11f, 17f, 5f); onda(13f); onda(17f) }
        2 -> { drawCircle(ouro, 4.5f * s, p(10f, 10f)); for (i in 0 until 8) { val r = i * PI.toFloat() / 4f; linha(ouro, 10f + cos(r) * 6.5f, 10f + sin(r) * 6.5f, 10f + cos(r) * 9f, 10f + sin(r) * 9f, 1.5f) } }
        3 -> for (i in 0..2) { val y = 6f + i * 4f; linha(Color.White, 2f, y, 13f + i % 2 * 3f, y, 1.6f); drawArc(Color.White, 90f, -270f, false, p(11.5f + i % 2 * 3f, y - 3f), Size(3f * s, 3f * s), style = Stroke(1.6f * s)) }
        4 -> { linha(Color.LightGray, 5f, 4f, 15f, 4f, 3f); for (i in 0..8) drawCircle(azul, 1f * s, p(6f + i % 3 * 4f, 8f + i / 3 * 4f)) }
        6 -> { drawCircle(Color(0xFFE0A875), 3f * s, p(7f, 4f)); linha(Color(0xFFFF6B8A), 7f, 8f, 7f, 14f, 4f); linha(azul, 7f, 15f, 12f, 11f, 3f); linha(azul, 12f, 11f, 16f, 16f, 3f); linha(ouro, 2f, 18f, 18f, 18f) }
        else -> { drawCircle(Color.White, 8f * s, p(10f, 10f), style = Stroke(1.8f * s)); linha(ouro, 10f, 10f, 10f, 5f); linha(ouro, 10f, 10f, 14f, 12f) }
    }
}
