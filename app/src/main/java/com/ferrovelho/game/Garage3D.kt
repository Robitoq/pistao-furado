package com.ferrovelho.game

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import kotlin.math.*

private class V(val x: Float, val y: Float, val z: Float)
private class F(val p: List<V>, val c: Color, val part: String = "", val bias: Float = 0f)

private const val PW = 210
private const val PH = 140

/** Carro 3D na oficina: arraste pra girar, toque na porta, no capô ou no porta-malas pra abrir. */
@Composable
fun Garage3D(car: OwnedCar) {
    val ctx = LocalContext.current
    val set = remember { CitySprites.get(ctx).veh }
    var yaw by remember { mutableFloatStateOf(0.6f) }
    var open by remember(car.id) { mutableStateOf(setOf<String>()) }
    var hits by remember { mutableStateOf(listOf<Pair<String, List<Offset>>>()) }
    val dens = LocalDensity.current
    val idx = vehicleFor(CATALOG[car.model].body)
    val paint = Color(PAINTS[car.color.coerceIn(0, PAINTS.lastIndex)].second)
    val faces = buildCar(set, idx, paint, car, open)

    Column {
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(PW / PH.toFloat())
                .pointerInput(Unit) { detectDragGestures { change, d -> change.consume(); yaw += d.x * 0.012f } }
                .pointerInput(car.id) {
                    detectTapGestures { o ->
                        val p = Offset(o.x * PW / size.width, o.y * PH / size.height)
                        val part = hits.lastOrNull { inPoly(p, it.second) }?.first ?: ""
                        if (part.isNotEmpty()) open = if (part in open) open - part else open + part
                    }
                },
        ) {
            val img = ImageBitmap(PW, PH)
            val drawn = ArrayList<Pair<String, List<Offset>>>()
            CanvasDrawScope().draw(dens, layoutDirection, androidx.compose.ui.graphics.Canvas(img), Size(PW.toFloat(), PH.toFloat())) {
                drawRect(Color(0xFF2B343B))
                drawRect(Color(0xFF1C2327), Offset(0f, 92f), Size(PW.toFloat(), 48f))
                drawOval(Color(0x66000000), Offset(35f, 92f), Size(140f, 26f))
                if ("neon" in car.tuning) drawOval(Color(0x8800E5FF), Offset(45f, 96f), Size(120f, 18f))
                val cy = cos(yaw)
                val sy = sin(yaw)
                fun proj(v: V): Pair<Offset, Float> {
                    val rx = v.x * cy - v.z * sy
                    val rz = v.x * sy + v.z * cy
                    val k = 2.35f * (1f + rz * 0.004f)
                    return Offset(PW / 2f + rx * k, 104f - (v.y - rz * 0.26f) * k) to rz + v.y * 0.3f
                }
                faces.map { f -> val q = f.p.map { proj(it) }; Triple(f, q.map { it.first }, q.sumOf { it.second.toDouble() } / q.size + f.bias) }
                    .sortedBy { it.third }
                    .forEach { (f, q, _) ->
                        val path = Path().apply { moveTo(q[0].x, q[0].y); q.drop(1).forEach { lineTo(it.x, it.y) }; close() }
                        drawPath(path, f.c)
                        if (f.c.alpha >= 1f) drawPath(path, f.c, style = Stroke(0.6f))
                        drawn.add(f.part to q)
                    }
            }
            hits = drawn
            drawImage(img, IntOffset.Zero, IntSize(PW, PH), IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("Lado" to 0f, "Frente" to (PI / 2).toFloat(), "Trás" to (-PI / 2).toFloat()).forEach { (n, a) ->
                OutlinedButton(onClick = { yaw = a }) { Text(n) }
            }
        }
        Text("Arraste pra girar. Toque na porta, no capô ou no porta-malas pra abrir e fechar.", fontSize = 11.sp)
    }
}

private fun inPoly(p: Offset, q: List<Offset>): Boolean {
    var r = false
    var j = q.size - 1
    for (i in q.indices) {
        if ((q[i].y > p.y) != (q[j].y > p.y) && p.x < (q[j].x - q[i].x) * (p.y - q[i].y) / (q[j].y - q[i].y) + q[i].x) r = !r
        j = i
    }
    return r
}

private fun shade(c: Color, k: Float) = Color((c.red * k).coerceIn(0f, 1f), (c.green * k).coerceIn(0f, 1f), (c.blue * k).coerceIn(0f, 1f))

private fun MutableList<F>.box(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, c: Color, part: String = "", bias: Float = 0f) {
    fun v(a: Int, b: Int, e: Int) = V(x + w * a, y + h * b, z + d * e)
    add(F(listOf(v(0, 1, 0), v(1, 1, 0), v(1, 1, 1), v(0, 1, 1)), shade(c, 1.2f), part, bias))
    for (e in 0..1) add(F(listOf(v(0, 0, e), v(1, 0, e), v(1, 1, e), v(0, 1, e)), c, part, bias))
    for (a in 0..1) add(F(listOf(v(a, 0, 0), v(a, 0, 1), v(a, 1, 1), v(a, 1, 0)), shade(c, 0.75f), part, bias))
}

/** monta as faces a partir da silhueta do sprite, então vale pra qualquer carro do jogo */
private fun buildCar(set: VehSet, idx: Int, paint: Color, car: OwnedCar, open: Set<String>): List<F> {
    val m = vmeta(idx)
    val lum = paint.red * 0.3f + paint.green * 0.6f + paint.blue * 0.1f
    val tinta = if (lum < 0.18f) lerp(paint, Color(0xFF4A5266), 0.55f) else paint
    val deco = if ("adesivo" in car.tuning) (if (m.pack) 2 + ((idx - P_BASE) % 6) else 1) else 0
    val sprite = set.painted(idx, tinta.toArgb(), 0, deco)
    val s = shapeOf(sprite, m.w, m.h)
    val out = ArrayList<F>()
    val mid = (m.rear + m.front) / 2f
    val low = if ("rebaixada" in car.tuning) 1.6f else 0f
    val floor = 4f - low
    val belt = m.gy - m.glass[3] - low
    val w = 12f
    val rust = car.cond[1] < 60
    val body = if (rust) lerp(tinta, Color(0xFF7A4A28), (60 - car.cond[1]) / 90f) else tinta
    val glass = if ("pelicula" in car.tuning) Color(0xF00B0E14) else Color(0xCC5B7F99)
    fun top(x: Int): Float {
        val t = s.top[x.coerceIn(m.rear + 1, m.front - 1)]
        return if (t < 0) belt else m.gy - t - low
    }
    val doorA = m.glass[0] + (m.glass[2] - m.glass[0]) * 0.45f
    val doorB = m.glass[2].toFloat()
    fun swing(v: V, hinge: Float, side: Float): V {
        val a = 1.05f
        val dx = v.x - hinge
        return V(hinge + dx * cos(a), v.y, v.z + side * -dx * sin(a))
    }
    fun tilt(v: V, hx: Float, hy: Float, a: Float): V {
        val dx = v.x - hx
        val dy = v.y - hy
        return V(hx + dx * cos(a) - dy * sin(a), hy + dx * sin(a) + dy * cos(a), v.z)
    }
    val hoodX = m.glass[2] + 2f
    val trunkX = m.glass[0].toFloat()
    val teto = (m.rear until m.front).maxOf { top(it) }
    fun zAt(h: Float) = w * (1f - 0.22f * ((h - belt) / max(1f, teto - belt)).coerceIn(0f, 1f))
    var x = m.rear
    while (x < m.front) {
        val n = min(x + 2, m.front)
        val a = x - mid
        val b = n - mid
        val ta = top(x)
        val tb = top(n)
        var lid = listOf(V(a, ta, -zAt(ta)), V(b, tb, -zAt(tb)), V(b, tb, zAt(tb)), V(a, ta, zAt(ta)))
        var part = ""
        var col = shade(body, 1.22f)
        if (x >= hoodX) {
            part = "capo"
            if (part in open) lid = lid.map { tilt(it, hoodX - mid, belt, 0.9f) }
        } else if (n <= trunkX + 1) {
            part = "mala"
            if (part in open) lid = lid.map { tilt(it, trunkX - mid, top(trunkX.toInt()), -1.0f) }
        } else if (ta > belt + 1f && abs(ta - tb) > 0.8f) col = glass
        out.add(F(lid, col, part, 0.2f))
        x = n
    }
    val pm = sprite.toPixelMap()
    for (px in m.rear until m.front) {
        val t0 = s.top[px]; val b0 = s.bottom[px]
        if (t0 < 0) continue
        fun cor(y: Int): Color {
            val c = pm[px * sprite.width / m.w, y * sprite.height / m.h]
            return if (c.alpha > 0.6f) c else glass.copy(alpha = 0.3f)
        }
        val porta = px >= doorA && px < doorB
        val cintura = (m.gy - m.glass[3])
        var y = t0
        while (y <= b0) {
            val c = cor(y)
            var e = y + 1
            if (c.alpha < 1f && y >= cintura) { y = e; continue }   // caixa de roda fica vazada
            while (e <= b0 && e != cintura && cor(e) == c) e++
            val h1 = m.gy - y - low; val h0 = m.gy - e - low
            for (side in floatArrayOf(-1f, 1f)) {
                var q = listOf(V(px - mid, h0, zAt(h0) * side), V(px + 1 - mid, h0, zAt(h0) * side), V(px + 1 - mid, h1, zAt(h1) * side), V(px - mid, h1, zAt(h1) * side))
                if (porta && "porta" in open) q = q.map { swing(it, doorB - mid, side) }
                out.add(F(q, if (side > 0) c else shade(c, 0.85f).copy(alpha = c.alpha), if (porta) "porta" else "", side * 0.05f))
            }
            y = e
        }
    }
    val fa = m.front - mid
    val re = m.rear - mid
    fun cap(px: Float, t: Float, part: String) = out.add(F(listOf(V(px, floor, -w), V(px, floor, w), V(px, min(t, belt), w), V(px, min(t, belt), -w)), shade(body, 0.8f), part))
    cap(fa, top(m.front), "capo")
    cap(re, top(m.rear), "mala")
    for (i in 0..2) out.box(fa, floor + 2f + i * 1.3f, -4.5f, 0.4f, 0.7f, 9f, Color(0xFF0D0F12), "capo", 0.6f)
    out.box(fa, floor, -3f, 0.5f, 1.8f, 6f, Color(0xFFE8ECEF), "capo", 0.8f)
    out.box(re - 0.5f, floor + 2f, -3.5f, 0.5f, 2.2f, 7f, Color(0xFFE8ECEF), "mala", 0.8f)
    for (z in floatArrayOf(-9f, 5f)) {
        out.box(fa, belt - 4f, z, 0.6f, 2.2f, 4f, if ("farol" in car.tuning) Color(0xFF7FD8FF) else Color(0xFFFFF3B0), "capo", 0.5f)
        out.box(re - 0.6f, belt - 4f, z, 0.6f, 2.5f, 4f, Color(0xFFD0202A), "mala", 0.5f)
    }
    if ("parachoque" in car.tuning) {
        out.box(fa, floor - 1f, -w, 2f, 3f, w * 2, Color(0xFF202228))
        out.box(re - 2f, floor - 1f, -w, 2f, 3f, w * 2, Color(0xFF202228))
    }
    if ("aerofolio" in car.tuning) out.box(re, top(m.rear + 3) + 2f, -w * 0.85f, 4f, 1f, w * 1.7f, shade(body, 0.7f), "mala", 1f)

    // ---- motor e fiação
    if ("capo" in open) {
        val e = hoodX - mid + 2f
        val len = max(8f, fa - e - 2f)
        val metal = if (car.cond[0] < 50) Color(0xFF8A5A35) else Color(0xFF9AA3AE)
        fun peca(dx: Float, y: Float, z: Float, cw: Float, h: Float, d: Float, c: Long, b: Float = 3f) = out.box(e + dx, y, z, cw, h, d, Color(c), bias = b)
        peca(0f, floor + 1f, -w * 0.8f, len, 0.6f, w * 1.6f, 0xFF14161A, 1.5f)          // cofre
        peca(1f, floor + 2f, -5f, len * 0.55f, belt - floor - 5f, 10f, metal.toArgb().toLong() and 0xFFFFFFFF, 2f) // bloco
        peca(1.5f, belt - 3f, -3.5f, len * 0.48f, 1.8f, 7f, 0xFFC62828)                  // tampa de válvulas
        peca(len * 0.28f, belt - 1.2f, -1f, 1.8f, 0.7f, 2f, 0xFF202226, 4f)              // tampa do óleo
        for (i in 0..3) {
            val dx = 2f + i * len * 0.11f
            peca(dx, belt - 2.4f, -7.5f, 1f, 1f, 4f, 0xFFD5DAE0, 4f)                     // coletor de admissão
            peca(dx, belt - 3.6f, 5f, 1f, 1f, 3f, 0xFFB7825A, 4f)                        // coletor de escape
            peca(dx + 0.2f, belt - 1f, -1.8f - (i % 2), 0.5f, 0.5f, 4f, 0xFFFFB300, 5f)  // cabos de vela
        }
        peca(1.5f, belt - 2.4f, -8.5f, len * 0.45f, 1.4f, 1.6f, 0xFF9AA3AE, 4.5f)        // plenum
        for ((z, rr) in listOf(-3f to 1.8f, 2.5f to 1.3f)) out.add(F((0 until 10).map { val a = it * PI.toFloat() / 5f
            V(e + len * 0.6f, belt - 4f + sin(a) * rr, z + cos(a) * rr) }, Color(0xFFBFC5CC), "", 4f)) // polias
        peca(len * 0.61f, belt - 4.3f, -3f, 0.3f, 0.6f, 5.5f, 0xFF101114, 5f)            // correia
        peca(len * 0.72f, floor + 2f, -8f, 1.4f, belt - floor - 3f, 16f, 0xFF455A64, 2f) // radiador
        for (i in 0..5) peca(len * 0.72f, belt - 1f, -7f + i * 2.6f, 1.4f, 0.3f, 0.5f, 0xFF90A4AE, 4f)
        peca(0.5f, belt - 4f, 7.5f, 4f, 2.8f, 3.5f, 0xFF1B1D22)                          // bateria
        peca(1f, belt - 1.2f, 8f, 0.9f, 0.6f, 0.9f, 0xFFE53935, 4f); peca(3f, belt - 1.2f, 8f, 0.9f, 0.6f, 0.9f, 0xFFB0BEC5, 4f)
        peca(len * 0.5f, belt - 2.5f, 7.5f, 2.2f, 2f, 2.2f, 0xCCE1F5FE, 4f)              // reservatório
        if ("turbo" in car.tuning) out.box(e + len * 0.4f, belt - 3f, -10f, 4f, 3.5f, 4f, Color(0xFF29B6F6), bias = 4f)
        if ("filtro" in car.tuning) out.box(e + 2f, belt - 1.5f, -2f, 4f, 2.5f, 4f, Color(0xFFFF6D00), bias = 5f)
    }
    // ---- porta-malas e som
    if ("mala" in open) {
        val len = max(6f, trunkX - m.rear - 2f)
        out.box(re + 1f, floor + 2f, -9f, len, 1f, 18f, Color(0xFF2A2C33), bias = 1f)
        fun caixa(z: Float, t: Float, c: Color) {
            out.box(re + 2f, floor + 3f, z, len * 0.6f, t, t, Color(0xFF15161A), bias = 2f)
            out.box(re + 1.6f, floor + 3f + t * 0.2f, z + t * 0.2f, 0.4f, t * 0.6f, t * 0.6f, c, bias = 4f)
        }
        if ("som" in car.tuning) { caixa(-9f, 5f, Color(0xFFB0BEC5)); caixa(4f, 5f, Color(0xFFB0BEC5)) }
        if ("sub" in car.tuning) caixa(-3.5f, 7f, Color(0xFFE53935))
        if ("corneta" in car.tuning) for (i in 0..3) out.box(re + 2f, belt - 1f, -8f + i * 4.3f, 2f, 3f, 3f, Color(0xFFCFD8DC), bias = 5f)
        if ("modulo" in car.tuning) {
            out.box(re + len * 0.7f, floor + 3f, -4f, 3f, 1.5f, 8f, Color(0xFF1565C0), bias = 5f)
            out.box(re + len * 0.7f, floor + 4.5f, 0f, len * 0.3f, 0.4f, 0.4f, Color(0xFFE53935), bias = 6f)
        }
    }
    if (m.cab) {
        val couro = "couro" in car.tuning
        val banco = if (couro) Color(0xFF8A4B2C) else Color(0xFF454E63)
        val friso = if (couro) Color(0xFFC98D62) else Color(0xFFD0454C)
        val xa = m.glass[0] - mid + 2f
        val xb = m.glass[2] - mid
        out.box(xa, floor + 0.5f, -w * 0.85f, xb - xa, 0.6f, w * 1.7f, Color(0xFF25272E), bias = -0.5f) // assoalho
        out.box(xb - 3f, belt - 3f, -w * 0.8f, 2.5f, 3.2f, w * 1.6f, Color(0xFF2B2E36))              // painel
        out.box(xb - 3.2f, belt - 0.8f, -2.5f, 0.3f, 2f, 3.5f, Color(0xFF29B6F6), bias = 0.6f)        // multimídia
        out.box(xb - 9f, floor + 1f, -1.2f, 6f, 2.2f, 2.4f, Color(0xFF1C1E24))                       // console
        out.box(xb - 6f, floor + 3f, -0.3f, 0.6f, 2.5f, 0.6f, Color(0xFFCFD3D8), bias = 0.7f)         // câmbio
        for (i in 0 until 10) { val a = i * PI.toFloat() / 5f                                        // volante
            out.box(xb - 4.5f, belt - 0.8f + sin(a) * 2.2f, 4.5f + cos(a) * 2.2f, 0.7f, 0.8f, 0.8f, Color(0xFF111215), bias = 0.8f) }
        for (z in floatArrayOf(-7.5f, 2.5f)) {
            val bx = xa + (xb - xa) * 0.42f
            out.box(bx, floor + 2f, z, 5.5f, 1.8f, 5f, banco)
            out.box(bx - 1.3f, floor + 3f, z, 1.8f, belt - floor + 1f, 5f, banco, bias = 0.2f)
            out.box(bx - 1.1f, belt + 4.4f, z + 1.3f, 1.4f, 2f, 2.4f, banco, bias = 0.3f)             // encosto de cabeça
            out.box(bx - 1.4f, floor + 3f, z + 2.2f, 2f, belt - floor + 0.5f, 0.6f, friso, bias = 0.5f)
        }
        out.box(xa, floor + 2f, -8f, 4f, 2f, 16f, banco, bias = -0.2f)                               // banco traseiro
        out.box(xa - 1f, floor + 3f, -8f, 1.6f, belt - floor - 1f, 16f, banco, bias = -0.2f)
    }
    // ---- rodas
    val sport = "rodas" in car.tuning
    val rim = if (sport) Color(0xFFE8C15A) else Color(0xFFC9CFD9)
    val r = m.d / 2f
    for (i in m.wx.indices) for (side in floatArrayOf(-1f, 1f)) {
        val cx = m.wx[i] + r - mid
        fun pt(a: Float, rad: Float, z: Float) = V(cx + cos(a) * rad, r + sin(a) * rad, z * side)
        fun disc(rad: Float, z: Float, c: Color, bias: Float) =
            out.add(F((0 until 20).map { pt(it * PI.toFloat() / 10f, rad, z) }, c, "", side * bias))
        for (k in 0 until 20) { val a = k * PI.toFloat() / 10f; val b = a + PI.toFloat() / 10f   // banda do pneu
            out.add(F(listOf(pt(a, r, w - 2.5f), pt(b, r, w - 2.5f), pt(b, r, w + 0.7f), pt(a, r, w + 0.7f)), Color(if (k % 2 == 0) 0xFF202127 else 0xFF2B2C33), "", side * 0.2f)) }
        val aro = if (sport) 0.8f else 0.66f
        disc(r, w + 0.7f, Color(0xFF1B1C22), 0.4f)
        disc(r * aro, w + 0.8f, rim, 0.6f)
        disc(r * (aro - 0.1f), w + 0.9f, Color(0xFF15161B), 0.7f)
        disc(r * 0.45f, w + 1f, Color(0xFF6B717C), 0.8f)                                        // disco de freio
        out.add(F(listOf(pt(2.5f, r * 0.55f, w + 1.1f), pt(3.14f, r * 0.55f, w + 1.1f), pt(3.8f, r * 0.55f, w + 1.1f), pt(3.14f, r * 0.3f, w + 1.1f)), Color(0xFFD32F2F), "", side * 0.9f)) // pinça
        for (k in 0..4) { val a = k * 2f * PI.toFloat() / 5f + 1.57f
            out.add(F(listOf(pt(a - 0.45f, r * 0.2f, w + 1.2f), pt(a - 0.14f, r * (aro - 0.05f), w + 1.2f), pt(a + 0.14f, r * (aro - 0.05f), w + 1.2f), pt(a + 0.45f, r * 0.2f, w + 1.2f)), rim, "", side * 1.1f)) }
        disc(r * 0.24f, w + 1.3f, rim, 1.3f)
        disc(r * 0.1f, w + 1.4f, Color(0xFF3C404A), 1.5f)
    }
    return out
}
