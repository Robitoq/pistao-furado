package com.ferrovelho.game

import kotlin.math.sqrt

/**
 * Normal map + bump em 2D, calculado uma vez quando o desenho é criado (luz "assada", não pesa no jogo).
 * A altura vem do volume (distância até a borda) e do relevo da própria textura (claro = alto).
 */
fun relief(px: IntArray, w: Int, h: Int, strength: Float = 1f) {
    val src = px.copyOf()
    fun solid(x: Int, y: Int) = x in 0 until w && y in 0 until h && (src[y * w + x] ushr 24) > 200
    val height = FloatArray(w * h)
    for (y in 0 until h) for (x in 0 until w) {
        if (!solid(x, y)) continue
        var d = 1
        while (d < 4 && solid(x - d, y) && solid(x + d, y) && solid(x, y - d) && solid(x, y + d)) d++
        val c = src[y * w + x]
        val luma = (((c shr 16) and 255) * 0.3f + ((c shr 8) and 255) * 0.59f + (c and 255) * 0.11f) / 255f
        height[y * w + x] = sqrt(d / 4f) * 1.6f + luma * 0.7f
    }
    fun at(x: Int, y: Int) = if (solid(x, y)) height[y * w + x] else 0f
    // luz vinda de cima e um pouco da esquerda
    val lx = -0.45f
    val ly = -0.65f
    val lz = 0.61f
    for (y in 0 until h) for (x in 0 until w) {
        if (!solid(x, y)) continue
        val nx = (at(x - 1, y) - at(x + 1, y)) * 0.5f
        val ny = (at(x, y - 1) - at(x, y + 1)) * 0.5f
        val len = sqrt(nx * nx + ny * ny + 1f)
        val light = (nx * lx + ny * ly + lz) / len
        val f = 1f + (light - lz) * 0.55f * strength
        val c = src[y * w + x]
        fun ch(s: Int) = (((c shr s) and 255) * f).toInt().coerceIn(0, 255)
        px[y * w + x] = (c and (0xFF shl 24)) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
}
