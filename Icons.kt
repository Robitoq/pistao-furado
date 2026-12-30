package com.ferrovelho.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Ícones próprios do jogo, desenhados numa grade 24x24. */
@Composable
fun GameIcon(kind: String, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val y = Color(0xFFFFC233); val w = Color(0xFFF5F1E6); val d = Color(0xFF161A20)
        val red = Color(0xFFE5484D); val blue = Color(0xFF5BA8F5); val brown = Color(0xFFB7793E)
        fun r(c: Color, x: Float, t: Float, wd: Float, h: Float, k: Float = 1f) =
            drawRoundRect(c, Offset(x * u, t * u), Size(wd * u, h * u), CornerRadius(k * u))
        fun o(c: Color, x: Float, t: Float, rad: Float) = drawCircle(c, rad * u, Offset(x * u, t * u))
        fun p(c: Color, vararg v: Float) {
            val path = Path()
            path.moveTo(v[0] * u, v[1] * u)
            for (i in 2 until v.size step 2) path.lineTo(v[i] * u, v[i + 1] * u)
            path.close()
            drawPath(path, c)
        }
        fun car(body: Color) {
            p(body, 5f, 12f, 8f, 6f, 16f, 6f, 20f, 12f)
            p(blue, 8f, 11f, 9.5f, 8f, 11.5f, 8f, 11.5f, 11f)
            p(blue, 13f, 8f, 15f, 8f, 17f, 11f, 13f, 11f)
            r(body, 2f, 11f, 20f, 7f, 3f)
            for (x in floatArrayOf(7f, 17f)) { o(d, x, 18f, 3.2f); o(w, x, 18f, 1.3f) }
        }
        fun person(x: Float) {
            o(w, x + 2f, 4f, 2.6f)
            p(y, x, 8f, x + 4f, 8f, x + 6f, 14f, x + 2f, 14f)
            p(w, x + 1f, 13f, x + 4f, 13f, x + 7f, 21f, x + 4.5f, 22f)
            p(w, x + 1f, 13f, x + 3.5f, 14f, x - 1f, 22f, x - 3f, 20f)
        }
        when (kind) {
            "mochila" -> { r(y, 8f, 2f, 8f, 6f, 3f); r(brown, 4f, 5f, 16f, 17f, 5f); r(y, 7f, 13f, 10f, 6f, 2f); r(d, 11f, 12f, 2f, 4f) }
            "dirigir" -> { o(w, 12f, 12f, 10f); o(d, 12f, 12f, 7.4f); r(w, 3f, 10.8f, 18f, 2.4f); r(w, 10.8f, 12f, 2.4f, 9f); o(y, 12f, 12f, 3f) }
            "descer" -> { r(brown, 4f, 2f, 11f, 20f); o(y, 12f, 12f, 1.3f); p(w, 14f, 10f, 18f, 10f, 18f, 7f, 23f, 12f, 18f, 17f, 18f, 14f, 14f, 14f) }
            "garagem" -> { p(y, 1f, 9f, 12f, 2f, 23f, 9f); r(w, 3f, 9f, 18f, 13f, 0f); r(d, 6f, 12f, 12f, 10f, 0f); for (i in 0..2) r(w, 6f, 13f + i * 3f, 12f, 1.4f, 0f) }
            "trabalho" -> { r(w, 8f, 4f, 8f, 6f, 2f); r(d, 10f, 6f, 4f, 3f, 0f); r(red, 2f, 8f, 20f, 13f, 2f); r(d, 2f, 13f, 20f, 1.4f, 0f); r(y, 10f, 11.5f, 4f, 5f) }
            "taxi" -> { r(w, 9f, 2f, 7f, 4f); car(y); for (i in 0..5) r(if (i % 2 == 0) d else w, 6f + i * 2f, 13f, 2f, 2f, 0f) }
            "carro" -> car(red)
            "andando" -> person(9f)
            "correndo" -> { person(11f); r(y, 1f, 7f, 6f, 1.6f); r(y, 2f, 11f, 5f, 1.6f); r(y, 1f, 15f, 4f, 1.6f) }
            "amor" -> { o(red, 8f, 9f, 5.4f); o(red, 16f, 9f, 5.4f); p(red, 3f, 11f, 12f, 8f, 21f, 11f, 12f, 21f); o(w, 7f, 8f, 1.5f) }
            "resumo" -> { r(w, 3f, 2f, 18f, 20f, 2f); r(blue, 6f, 13f, 3f, 6f, 0f); r(red, 10.5f, 10f, 3f, 9f, 0f); r(y, 15f, 6f, 3f, 13f, 0f) }
            "fome" -> { r(brown, 3f, 4f, 18f, 7f, 7f); r(Color(0xFF66BB6A), 2f, 11f, 20f, 2.5f); r(red, 3f, 13.5f, 18f, 3f); r(brown, 3f, 16.5f, 18f, 4f, 2f) }
            "sede" -> { r(w, 11f, 1f, 2f, 6f, 0f); p(red, 5f, 8f, 19f, 8f, 17f, 22f, 7f, 22f); r(w, 4f, 6f, 16f, 3f); r(w, 6f, 13f, 12f, 3f, 0f) }
            "sono" -> { o(y, 11f, 13f, 9f); o(d, 15f, 9f, 8f); r(w, 15f, 3f, 6f, 1.5f); p(w, 19.5f, 4f, 21f, 4f, 16.5f, 10f, 15f, 10f); r(w, 15f, 9f, 6f, 1.5f) }
            "casa" -> { p(red, 1f, 11f, 12f, 2f, 23f, 11f); r(w, 4f, 11f, 16f, 11f, 0f); r(brown, 10f, 14f, 4f, 8f, 0f) }
            else -> { o(red, 12f, 9f, 7f); p(red, 6f, 12f, 18f, 12f, 12f, 23f); o(w, 12f, 9f, 3f) }
        }
    }
}
