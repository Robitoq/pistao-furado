package com.ferrovelho.game

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val BARBER_X = 5550f
private const val CUT_PRICE = 35
private const val DYE_PRICE = 60
private val CUTS = listOf("Curto", "Longo", "Topete", "Careca", "Rabo", "Boné")

/** Fachada da barbearia na rua. */
fun DrawScope.drawBarber(cam: Float, s: Float, p: Paint) {
    val cx = BARBER_X
    if (cx + 60f < cam || cx - 60f > cam + VIEW_W) return
    fun r(c: Long, x: Float, y: Float, w: Float, h: Float) = drawRect(Color(c), Offset((cx + x - cam) * s, y * s), Size(w * s + 0.6f, h * s + 0.6f))
    r(0xFF2F3E55, -36f, 58f, 72f, 46f); r(0xFF1B2535, -38f, 54f, 76f, 5f)
    r(0xFFF5F1E6, -30f, 40f, 60f, 12f)
    label(p, "BARBEARIA", cx, 48.5f, cam, s, 7f, 0xFF1B2535.toInt())
    r(0xFF8FD3FF, -30f, 72f, 34f, 24f); r(0xFF4A2F22, -20f, 84f, 10f, 12f); r(0xFFB3261E, -22f, 80f, 14f, 6f)
    r(0xFF4A2F22, 10f, 74f, 18f, 30f); r(0xFF8FD3FF, 12f, 76f, 14f, 14f)
    for (k in 0 until 8) r(longArrayOf(0xFFE5484D, 0xFFFFFFFF, 0xFF2D6BD8, 0xFFFFFFFF)[k % 4], 31f, 74f + k * 3f, 4f, 3f)
}

/** Barbearia: experimenta o corte no espelho e paga só o que mudar. */
@Composable
fun BarberDialog(g: GameState, me: PlayerProfile, onBuy: (PlayerProfile) -> Unit, onClose: () -> Unit) {
    val o = me.look
    var cut by remember(me) { mutableIntStateOf(o.hairStyle.coerceAtMost(CUTS.lastIndex)) }
    var color by remember(me) { mutableIntStateOf(o.hair) }
    val look = Look(o.female, o.skin, cut, color, o.topType, o.top, o.botType, o.bottom, o.shoes, o.glasses)
    val cost = (if (cut != o.hairStyle) CUT_PRICE else 0) + (if (color != o.hair) DYE_PRICE else 0)
    val open = g.minutes in (9 * 60) until (20 * 60)
    FullDialog("Barbearia do Pistão", g, onClose) {
        Canvas(Modifier.fillMaxWidth().height(260.dp)) {
            val u = size.height / 26f
            val mid = size.width / 2f
            fun r(c: Long, x: Float, y: Float, w: Float, h: Float) = drawRect(Color(c), Offset(mid + x * u, y * u), Size(w * u + 1f, h * u + 1f))
            drawRect(Color(0xFF2E5B52))
            for (k in -12..12) r(0xFF35685E, k * 3f, 0f, 1.2f, 19f)                          // parede listrada
            for (k in -16..16) r(if (k % 2 == 0) 0xFF222222 else 0xFFE8E4DA, k * 2f, 21f, 2f, 5f) // piso xadrez
            r(0xFF8A5A33, -9f, 1f, 18f, 18f); r(0xFFBFE3F2, -8f, 2f, 16f, 16f); r(0xFFE8F6FC, -6f, 3f, 2f, 9f)  // espelho
            r(0xFF6B4428, -18f, 15f, 9f, 1f)
            listOf(0xFFE5484D, 0xFF5BA8F5, 0xFFFFC233).forEachIndexed { i, c -> r(c, -17f + i * 2.6f, 12f, 1.4f, 3f) }
            r(0xFF9AA0A8, 12f, 12f, 1.2f, 4f); r(0xFF30343B, 11f, 11f, 4f, 1.6f)              // secador
            r(0xFF7A1F1A, -7f, 10f, 14f, 9f); r(0xFFB3261E, -6f, 11f, 12f, 7f)                // encosto da cadeira
            drawChar(look, mid - 6f * u * 0.8f, 2.5f * u, 0.8f * u, false, 0f, 0f)
            r(0xFFB3261E, -8f, 18f, 16f, 2.5f); r(0xFF9AA0A8, -1f, 20.5f, 2f, 3f); r(0xFF6B7078, -5f, 23f, 10f, 1f)
        }
        if (!open) Text("Fechada. Abre das 9h às 20h.", color = MaterialTheme.colorScheme.error)
        Text("Corte (${brl(CUT_PRICE)})", fontSize = 14.sp)
        CUTS.chunked(3).forEachIndexed { row, names ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                names.forEachIndexed { i, n -> FilterChip(cut == row * 3 + i, { cut = row * 3 + i }, { Text(n) }) }
            }
        }
        Text("Tintura (${brl(DYE_PRICE)})", fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CHAIR.forEachIndexed { i, c ->
                FilterChip(color == i, { color = i }, { Canvas(Modifier.size(18.dp)) { drawCircle(c) } })
            }
        }
        Button(
            onClick = { g.money -= cost; onBuy(PlayerProfile(me.name, look)); g.save() },
            enabled = open && cost > 0 && g.money >= cost, modifier = Modifier.fillMaxWidth(),
        ) { Text(if (cost == 0) "Escolha um corte ou cor" else if (g.money < cost) "Falta dinheiro" else "Pagar ${brl(cost)}") }
    }
}

/** Interior de cada loja (grade 16x12): móveis e produtos do ramo. */
fun DrawScope.drawStoreInterior(name: String, u: Float) {
    fun r(c: Long, x: Float, y: Float, w: Float, h: Float) = drawRect(Color(c), Offset(x * u, y * u), Size(w * u + 1f, h * u + 1f))
    fun dot(c: Long, x: Float, y: Float, rad: Float) = drawCircle(Color(c), rad * u, Offset(x * u, y * u))
    fun floor(a: Long, b: Long) { for (iy in 4 until 12) for (ix in 0 until 16) r(if ((ix + iy) % 2 == 0) a else b, ix.toFloat(), iy.toFloat(), 1f, 1f) }
    fun counter(front: Long, top: Long) { r(front, 4.8f, 4.9f, 6.4f, 1.4f); r(top, 4.6f, 4.8f, 6.8f, 0.35f); for (k in 0..5) r(0x33000000, 5.3f + k, 5.3f, 0.1f, 0.9f) }
    fun shelf(x: Float, w: Float, colors: LongArray) {
        r(0xFF5D4037, x, 1.1f, w, 3.2f)
        for (row in 0..2) {
            var i = 0
            while (i * 0.55f < w - 0.5f) { r(colors[(i + row) % colors.size], x + 0.15f + i * 0.55f, 1.3f + row, 0.4f, 0.65f); i++ }
            r(0xFFBCAAA4, x, 1.95f + row, w, 0.15f)
        }
    }
    val n = name.lowercase()
    val goods = longArrayOf(0xFFE53935, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5, 0xFFF5F5F5)
    when {
        "padaria" in n -> {
            r(0xFFF3DFB8, 0f, 0f, 16f, 4.4f); floor(0xFFC98F5A, 0xFFB97F4C)
            shelf(0.4f, 4.2f, longArrayOf(0xFFD99A4E, 0xFFB86F2C))
            r(0xFF8D3B2A, 11.3f, 1.1f, 4.3f, 3.2f); r(0xFF2B1A14, 12f, 1.8f, 2.9f, 1.8f); r(0xFFFF8F00, 12.3f, 2.9f, 2.3f, 0.6f)  // forno
            counter(0xFF8D5A3B, 0xFFE8D7B5)
            r(0x88BFE3F2, 0.5f, 6.5f, 3f, 1.8f); for (k in 0..3) dot(0xFFD99A4E, 0.9f + k * 0.7f, 7.6f, 0.32f)                 // vitrine de pães
        }
        "mercad" in n -> {
            r(0xFFEDEFF2, 0f, 0f, 16f, 4.4f); floor(0xFFE4E6E8, 0xFFD3D6DA)
            shelf(0.3f, 4.6f, goods); shelf(11.1f, 4.6f, goods)
            counter(0xFF2E7D32, 0xFF424242); r(0xFF222222, 9.6f, 4.1f, 1.2f, 0.8f); r(0xFF69F0AE, 9.8f, 4.25f, 0.8f, 0.3f)     // caixa
            for (x in floatArrayOf(0.5f, 13f)) { r(0xFF8D6E63, x, 7.2f, 2.5f, 1.1f); for (k in 0..4) dot(if (x < 8f) 0xFFFB8C00 else 0xFF7CB342, x + 0.3f + k * 0.47f, 7.2f, 0.3f) }
        }
        "sorvet" in n -> {
            r(0xFFBDEAF2, 0f, 0f, 16f, 4.4f); floor(0xFFFFF4F7, 0xFFF8BBD0)
            for (k in 0..5) { val x = 0.9f + k * 0.7f; r(0xFFD9A45B, x, 2.6f, 0.35f, 0.9f); dot(longArrayOf(0xFFF48FB1, 0xFFFFF59D, 0xFF8D6E63)[k % 3], x + 0.17f, 2.4f, 0.38f) }
            r(0xFFECEFF1, 11.2f, 1f, 4.2f, 3.3f); r(0xFF81D4FA, 11.5f, 1.3f, 3.6f, 2f)                                       // freezer
            counter(0xFFEC407A, 0xFFFFFFFF); for (k in 0..5) dot(longArrayOf(0xFFF48FB1, 0xFFAED581, 0xFF8D6E63)[k % 3], 5.4f + k, 5f, 0.3f)
        }
        "café" in n -> {
            r(0xFF5B3A29, 0f, 0f, 16f, 4.4f); floor(0xFF9C6B45, 0xFF8C5E3C)
            r(0xFF263238, 0.6f, 1f, 3.8f, 2.6f); for (k in 0..3) r(0xFFF5F1E6, 1f, 1.4f + k * 0.5f, 2.2f + (k % 2) * 0.6f, 0.12f)  // lousa
            r(0xFFB0BEC5, 11.8f, 2f, 2.8f, 2f); r(0xFF37474F, 12.2f, 2.6f, 2f, 0.9f); r(0xFFFFFFFF, 12.9f, 3f, 0.6f, 0.5f)    // máquina
            counter(0xFF4E342E, 0xFFD7CCC8)
            for (x in floatArrayOf(2.2f, 13.8f)) { dot(0xFF5D4037, x, 8f, 1.1f); dot(0xFFFFFFFF, x - 0.3f, 7.8f, 0.28f) }        // mesas
        }
        else -> {   // trailer e carrinho de lanche, ao ar livre
            r(0xFF1F2A44, 0f, 0f, 16f, 4.4f); floor(0xFF8D9096, 0xFF83868C)
            r(0xFFD84315, 3.6f, 0.9f, 8.8f, 3.6f); r(0xFF3E2723, 4.4f, 2.1f, 7.2f, 2f); r(0xFF90A4AE, 5f, 3.3f, 3f, 0.5f)        // chapa
            for (k in 0..2) dot(0xFF6D4C41, 5.5f + k, 3.25f, 0.3f)
            for (k in 0 until 11) { r(if (k % 2 == 0) 0xFFFFFFFF else 0xFFC62828, 3.6f + k * 0.8f, 1.5f, 0.8f, 0.6f); dot(0xFFFFE082, 1f + k * 1.4f, 0.5f, 0.16f) }
            counter(0xFFFFB300, 0xFF455A64); r(0xFFE53935, 10f, 4.3f, 0.3f, 0.6f); r(0xFFFDD835, 10.5f, 4.3f, 0.3f, 0.6f)
            for (x in floatArrayOf(2f, 14f)) { dot(0xFFC62828, x, 8f, 1f); dot(0xFFFFFFFF, x, 8f, 0.25f) }
        }
    }
    r(0xFFC62828, 6.8f, 11.4f, 2.4f, 0.6f)
}
