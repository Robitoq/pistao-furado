package com.ferrovelho.game

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/* Rodas em pixel art 2D, na mesma grade de pixel da lataria, sem suavização. */

enum class Rim { ACO, LIGA, ESPORTIVA, CLASSICA, MOTO }

const val WHEEL_FRAMES = 12
const val WHEEL_BLUR = WHEEL_FRAMES

private val wheelCache = HashMap<String, ImageBitmap>()

/** d = diâmetro em unidades; frame 0..11 gira, 12 = borrado */
fun wheelImage(d: Int, rim: Rim, frame: Int, worn: Boolean, rust: Boolean, flat: Boolean): ImageBitmap =
    wheelCache.getOrPut("$d/$rim/$frame/$worn/$rust/$flat") {
        val n = d * 2 // mesmo tamanho de pixel da lataria
        val px = IntArray(n * n)
        // sem suavização: cada pixel é uma cor só, como no resto do carro
        for (j in 0 until n) for (i in 0 until n) {
            val c = wheelPixel((i + 0.5f) / n * 2f - 1f, (j + 0.5f) / n * 2f - 1f, rim, frame, worn, rust, flat)
            if (c >= 0) px[j * n + i] = (0xFF shl 24) or c
        }
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        bmp.setPixels(px, 0, n, 0, 0, n, n)
        bmp.asImageBitmap()
    }

private fun tone(c: Int, k: Float): Int {
    fun f(s: Int) = (((c shr s) and 255) * k).roundToInt().coerceIn(0, 255)
    return (f(16) shl 16) or (f(8) shl 8) or f(0)
}

/** cor do ponto (x,y) em -1..1, ou -1 se transparente */
private fun wheelPixel(x: Float, yIn: Float, rim: Rim, frame: Int, worn: Boolean, rust: Boolean, flat: Boolean): Int {
    var y = yIn
    if (flat) {
        // pneu furado: aro desce e a borracha esparrama no chão
        val dentro = x * x + (y - 0.68f) * (y - 0.68f) / 0.033f <= 1f
        if (dentro && y > 0.55f && sqrt(x * x + (y - 0.14f) * (y - 0.14f)) > 0.66f) return if (y > 0.76f) 0x0C0D10 else 0x1A1B20
        if (y > 0.86f) return -1
        y -= 0.14f
    }
    val r = sqrt(x * x + y * y)
    if (r > 1f) return -1
    val lip = when (rim) { Rim.MOTO -> 0.74f; Rim.ESPORTIVA -> 0.82f; else -> 0.70f }   // esportiva = pneu de perfil baixo
    val light = if (-x - y > 0.35f) 1.12f else if (x + y > 0.45f) 0.74f else 0.92f
    if (r > lip) {
        // pneu: contorno, borracha e um brilho curto em cima
        if (r > (if (rim == Rim.ESPORTIVA) 0.93f else 0.88f)) return 0x17131F
        return if (y < -0.45f && x < 0.3f) 0x3A3C46 else 0x23242B
    }
    var metal = when (rim) { Rim.ESPORTIVA -> 0xE8C15A; Rim.CLASSICA -> 0xE6E9EF; Rim.ACO -> 0x9AA1AD; else -> 0xC9CFD9 }
    if (worn) metal = tone(metal, 0.78f)
    if (rust) metal = if (((x * 9f).toInt() * 7 + (y * 9f).toInt() * 3) % 4 == 0) 0x6E3614 else 0xA8622F
    if (r > lip - (if (rim == Rim.ESPORTIVA) 0.08f else 0.13f)) return tone(metal, light) // borda do aro
    if (r < 0.17f) return tone(metal, if (r < 0.08f) 0.5f else 1.05f) // cubo

    val blur = frame == WHEEL_BLUR
    val period = when (rim) { Rim.ESPORTIVA, Rim.LIGA -> 5; Rim.MOTO -> 8; else -> 6 }
    val step = 2f * PI.toFloat() / period
    val a = atan2(y, x) - (if (blur) 0f else frame * step / WHEEL_FRAMES)
    var local = a % step
    if (local < 0f) local += step
    local -= step / 2f
    val side = local * r // distância do centro do raio

    val solid = when (rim) {
        Rim.LIGA -> abs(side) < 0.11f
        Rim.ESPORTIVA -> abs(side) < 0.17f - r * 0.11f || r < 0.25f   // 5 raios que afinam
        Rim.MOTO -> abs(side) < 0.035f || r < 0.22f
        Rim.ACO, Rim.CLASSICA -> {
            val hr = 0.42f
            val hx = r * cos(local) - hr
            val hy = r * sin(local)
            sqrt(hx * hx + hy * hy) > (if (rim == Rim.ACO) 0.13f else 0.09f)
        }
    }
    if (blur) return tone(metal, if (rim == Rim.ACO || rim == Rim.CLASSICA) light * 0.92f else 0.55f + 0.18f * sin(r * 26f))
    if (solid) {
        if (rim == Rim.CLASSICA && r < 0.34f) return tone(metal, 1.12f - abs(r - 0.24f))
        return tone(metal, light)
    }
    if (rim == Rim.MOTO) return -1 // vazado entre os raios
    // atrás dos raios: disco de freio e pinça (a pinça não gira)
    if (x < -0.18f && abs(y) < 0.34f && r > 0.34f && r < 0.66f) return if (rim == Rim.ESPORTIVA) 0xD32F2F else 0x4A4F59
    if (r < (if (rim == Rim.ESPORTIVA) 0.62f else 0.54f)) return tone(0x666C77, light)
    return 0x14151A
}
