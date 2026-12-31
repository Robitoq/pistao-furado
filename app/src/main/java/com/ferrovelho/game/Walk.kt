package com.ferrovelho.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/** ponto clicável: (x, y) = centro do toque, (sx, sy) = onde o personagem para */
class Spot(val x: Float, val y: Float, val sx: Float, val sy: Float, val id: Int)
class Car2D(val model: Int, val color: Int, val cond: List<Int>, val tuning: List<String>, val x: Float, val y: Float, val tag: String = "")

/** Cenário de 16 x 20 unidades onde o personagem anda até o que você toca. */
@Composable
fun WalkScene(
    title: String, scene: ImageBitmap, spots: List<Spot>, people: List<Triple<Look, Float, Float>>, cars: List<Car2D>,
    onArrive: (Int) -> Unit, onClose: () -> Unit, footer: @Composable ColumnScope.() -> Unit,
) {
    val ctx = LocalContext.current
    val look = remember { loadProfile(ctx.getSharedPreferences("city", android.content.Context.MODE_PRIVATE))?.look ?: randomLook(Random(1)) }
    var pos by remember { mutableStateOf(Offset(8f, 18.5f)) }
    var goal by remember { mutableStateOf<Offset?>(null) }
    var pending by remember { mutableStateOf<Int?>(null) }
    var time by remember { mutableStateOf(0f) }
    val arrive by rememberUpdatedState(onArrive)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameMillis { ms ->
            val dt = if (last == 0L) 0f else min(0.05f, (ms - last) / 1000f)
            last = ms; time += dt
            goal?.let { g ->
                val d = g - pos
                val len = hypot(d.x, d.y)
                if (len < 0.2f) { goal = null; pending?.let { arrive(it) }; pending = null }
                else pos += d * (min(len, dt * 6f) / len)
            }
        }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(title, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onClose) { Text("Sair") }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(0.8f)) {
                    val du = maxWidth / 16
                    Canvas(Modifier.fillMaxSize()) {
                        drawImage(scene, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
                    }
                    cars.forEach { c ->
                        Column(Modifier.offset(du * (c.x - 3f), du * (c.y - 2.4f)).width(du * 6)) {
                            CarArt(CATALOG[c.model].body, c.color, c.tuning, c.cond, Modifier.fillMaxWidth().height(du * 2.7f))
                            Text(c.tag, fontSize = 10.sp, color = androidx.compose.ui.graphics.Color.White, maxLines = 1)
                        }
                    }
                    Canvas(Modifier.fillMaxSize().pointerInput(spots.size) {
                        detectTapGestures { o ->
                            val u = size.width / 16f
                            val p = Offset(o.x / u, o.y / u)
                            val hit = spots.firstOrNull { hypot(p.x - it.x, p.y - it.y) < 2.2f }
                            pending = hit?.id
                            goal = if (hit != null) Offset(hit.sx, hit.sy) else Offset(p.x.coerceIn(1f, 15f), p.y.coerceIn(7f, 19.5f))
                        }
                    }) {
                        val u = size.width / 16f
                        val c = u * 0.12f
                        val all = people.map { Triple(it.first, Offset(it.second, it.third), false) } + Triple(look, pos, goal != null)
                        all.sortedBy { it.second.y }.forEach { (l, at, walking) ->
                            drawChar(l, at.x * u - 6f * c, at.y * u - 24.8f * c, c, walking && (goal?.x ?: 0f) < at.x, if (walking) 1f else 0f, time * 6f)
                        }
                    }
                }
                footer()
            }
        }
    }
}

/** 0..4 = mercado, padaria, lanchonete, café, carrinho de lanche; 5 = escritório; 6 = encontro; 7 = ferro-velho */
fun placeArt(kind: Int): ImageBitmap = sprite(192, 240, false) {
    fun box(c: Long, x: Int, y: Int, w: Int, h: Int) { r(0xFF2A1A1E, x - 1, y - 1, w + 2, h + 2); r(c, x, y, w, h); r(0x40FFFFFF, x, y, w, 1); r(0x40000000, x, y + h - 2, w, 2) }
    val rnd = Random(kind)
    if (kind >= 6) {
        r(if (kind == 6) 0xFF2E3038 else 0xFF9A7B55, 0, 0, 192, 240)
        for (i in 0 until 500) r(0x22000000, rnd.nextInt(192), rnd.nextInt(240), 2, 1)
        box(if (kind == 6) 0xFF5A4A52 else 0xFF77838C, 0, 0, 192, 24)
        for (x in 4 until 192 step 8) r(0x40000000, x, 0, 2, 24)
        if (kind == 6) {
            for (x in 8 until 192 step 14) { r(0xFF15151A, x, 26, 14, 1); oval(longArrayOf(0xFFFF5252, 0xFFFFEB3B, 0xFF69F0AE, 0xFF40C4FF)[x / 14 % 4], x, 28, 2, 2) }
            for (y in intArrayOf(40, 100, 160)) for (x in intArrayOf(8, 94)) r(0xFFE0C040, x, y, 2, 42)
        } else for (i in 0 until 14) { val x = rnd.nextInt(180); val y = 30 + rnd.nextInt(200)
            if (x < 30 || x > 150) { box(0xFF222228, x, y, 14, 7); box(0xFF222228, x + 2, y - 7, 14, 7) } else r(0x55604020, x, y, 9, 4) }
    } else {
        val wall = longArrayOf(0xFFBFE0C4, 0xFFF2D9AE, 0xFFF0B8A0, 0xFFC9A888, 0xFFF6E08A, 0xFFB9C9D9)[kind]
        r(wall, 0, 0, 192, 70)
        for (y in 70 until 240 step 16) for (x in 0 until 192 step 16) r(if ((x + y - 70) / 16 % 2 == 0) 0xFFD9D2C4 else 0xFFC4BBAA, x, y, 16, 16)
        box(0xFFF4EBDD, 0, 68, 192, 3)
        if (kind == 0) for (x in intArrayOf(8, 66)) for (y in intArrayOf(30, 112, 160)) {      // gôndolas
            box(0xFF8A939C, x, y, 46, 30)
            for (row in 0..1) for (i in 0..6) box(longArrayOf(0xFFE53935, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5)[(i + row + x / 8) % 4], x + 3 + i * 6, y + 4 + row * 14, 4, 9)
        } else if (kind < 5) {
            box(0xFF8A5A38, 8, 56, 108, 30); box(0xFFF4EBDD, 8, 56, 108, 4)                   // balcão
            box(0xFF33261E, 12, 8, 70, 26); for (j in 0..3) r(0xFFF4EBDD, 17, 13 + j * 5, 36 + j * 7 % 20, 1)  // cardápio
            for (i in 0..5) { val x = 17 + i * 17
                when (kind) {
                    1 -> { oval(0xFFB8732E, x + 3, 53, 7, 4); r(0xFFF2C47A, x, 51, 6, 1) }               // pães
                    2 -> { oval(0xFFE0A24A, x + 3, 49, 6, 3); r(0xFF5E9E4E, x - 3, 51, 13, 2); r(0xFF6B3520, x - 3, 53, 13, 3) } // burger
                    3 -> { box(0xFFFFFFFF, x, 49, 7, 7); r(0xFF6F4A30, x + 1, 50, 5, 2) }               // xícaras
                    else -> { box(0xFFD99A52, x - 2, 50, 12, 5); r(0xFFB23A2E, x - 1, 51, 10, 2) }        // hot dog
                }
            }
            if (kind == 1) { box(0xFF7A4438, 90, 12, 30, 34); oval(0xFFFF9A3C, 105, 32, 9, 7) }
            if (kind == 4) for (i in 0..11) box(if (i % 2 == 0) 0xFFE53935 else 0xFFF5F5F5, 8 + i * 9, 36, 9, 7)
            for (y in intArrayOf(118, 172)) for (x in intArrayOf(24, 80)) {                          // mesas
                box(0xFF6D4C41, x - 9, y + 3, 7, 13); box(0xFF6D4C41, x + 18, y + 3, 7, 13); box(0xFFB5835A, x, y, 16, 12)
                oval(0xFFF4EBDD, x + 8, y + 5, 4, 3)
            }
        }
        // escritório: divisória, porta, mesa, cadeira e computador
        box(0xFF6F5B4B, 124, 8, 4, 132); box(0xFF6F5B4B, 124, 176, 4, 8)
        r(0xFF5C7A8C, 128, 70, 64, 114)
        box(0xFF8D5A3B, 122, 140, 3, 34)
        box(0xFFC9A45C, 138, 16, 20, 16); r(0xFF4F9BD0, 140, 18, 16, 12)
        box(0xFF7A4E2E, 140, 96, 44, 18); box(0xFF1B1B1F, 150, 80, 24, 17); r(0xFF40C4FF, 152, 82, 20, 12)
        box(0xFFE6E6E6, 153, 101, 18, 4); box(0xFF2F3440, 153, 118, 18, 16)
        box(0xFF9AA3AE, 168, 40, 18, 40); for (j in 0..2) r(0xFF2A1A1E, 170, 48 + j * 11, 14, 1)
        oval(0xFF2F7D3A, 136, 166, 7, 9); box(0xFFB5563C, 132, 172, 9, 9)
    }
}.bitmap()

/** Loja ou empresa por dentro: toque no computador pra sentar e administrar. */
@Composable
fun OfficeScene(title: String, kind: Int, onPc: () -> Unit, onClose: () -> Unit) {
    val art = remember(kind) { placeArt(kind) }
    WalkScene(title, art, listOf(Spot(13.5f, 8f, 13.5f, 11f, 0)), emptyList(), emptyList(), { onPc() }, onClose) {
        Text("Toque no computador do escritório para administrar.", fontSize = 12.sp)
    }
}

/** Encontro de carros: ande entre os carros; o jurado passa anotando as notas. */
@Composable
fun MeetScene(day: Int, field: List<MeetCar>, mine: MeetCar?, results: List<MeetEntry>?, onJoin: (() -> Unit)?, onClose: () -> Unit) {
    val art = remember { placeArt(6) }
    val all = field.take(5) + listOfNotNull(mine)
    var judged by remember(mine != null) { mutableStateOf(0) }
    var sel by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(mine != null, results != null) { while (mine != null && results == null && judged < all.size) { kotlinx.coroutines.delay(1400); judged++ } }
    fun px(i: Int) = if (i % 2 == 0) 4f else 12f
    fun py(i: Int) = 5f + (i / 2) * 5f
    fun nota(m: MeetCar) = results?.firstOrNull { it.car.owner == m.owner }?.score?.total
    val judge = remember { randomLook(Random(day + 99)) }
    val j = min(judged, all.size - 1).coerceAtLeast(0)
    val people = all.indices.map { Triple(all[it].look, px(it) + 2.6f, py(it) + 1.6f) } + Triple(judge, px(j) - 2.4f, py(j) + 2f)
    WalkScene(
        "Encontro de carros", art, all.indices.map { Spot(px(it), py(it), px(it), py(it) + 2.2f, it) }, people,
        all.mapIndexed { i, m -> Car2D(m.model, m.color, m.cond, m.tuning, px(i), py(i), nota(m)?.let { "Nota ${"%.1f".format(it)}" } ?: m.owner) },
        { sel = it }, onClose,
    ) {
        sel?.let { all.getOrNull(it) }?.let { m -> Text("${m.owner}: ${CATALOG[m.model].fullName} ${m.year}, ${m.tuning.size} peças de tuning", fontSize = 13.sp) }
        if (mine != null && results == null) Text("📝 O jurado está anotando as notas...", fontSize = 14.sp)
        results?.forEachIndexed { i, e -> if (i < 3) Text("${i + 1}º ${e.car.owner}: ${"%.1f".format(e.score.total)}", fontSize = 13.sp) }
        if (onJoin != null) Button(onClick = onJoin, Modifier.fillMaxWidth()) { Text("Inscrever meu carro") }
    }
}

/** Pátio do ferro-velho: chegue perto do carro pra examinar antes de negociar. */
@Composable
fun YardScene(list: List<YardCar>, onPick: (YardCar) -> Unit, onClose: () -> Unit) {
    val art = remember { placeArt(7) }
    var sel by remember { mutableStateOf<Int?>(null) }
    val cars = list.take(6)
    fun px(i: Int) = if (i % 2 == 0) 4.5f else 11.5f
    fun py(i: Int) = 5f + (i / 2) * 5f
    WalkScene(
        "Ferro-velho", art, cars.indices.map { Spot(px(it), py(it), px(it), py(it) + 2.2f, it) }, emptyList(),
        cars.mapIndexed { i, c -> Car2D(c.model, c.color, c.cond, emptyList(), px(i), py(i), brl(c.price)) },
        { sel = it }, onClose,
    ) {
        val c = sel?.let { cars.getOrNull(it) }
        if (c == null) Text(if (cars.isEmpty()) "Nada sobrou aqui hoje. Passe o dia!" else "Toque num carro para chegar perto e examinar.", fontSize = 12.sp)
        else {
            Text("${CATALOG[c.model].fullName} ${c.year} por ${brl(c.price)}", fontWeight = FontWeight.Bold)
            c.cond.forEachIndexed { i, v ->
                Row(Modifier.fillMaxWidth()) {
                    Text("${PART_NAMES[i]} $v%", Modifier.width(130.dp), fontSize = 11.sp)
                    LinearProgressIndicator(progress = { v / 100f }, Modifier.weight(1f).padding(top = 5.dp))
                }
            }
            Button(onClick = { onPick(c) }, Modifier.fillMaxWidth()) { Text("Negociar este carro") }
        }
    }
}
