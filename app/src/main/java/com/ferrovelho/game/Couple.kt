package com.ferrovelho.game

import android.content.SharedPreferences
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.min
import kotlin.math.sin

// =====================================================================================
//  CASAL: abraço, beijo, cafuné e dança feitos com os bonecos de verdade + menu do amor
// =====================================================================================

const val LOVE_NONE = 0
const val LOVE_HUG = 1
const val LOVE_KISS = 2
const val LOVE_CAFUNE = 3
const val LOVE_DANCE = 4
const val LOVE_TALK = 5      // elogio, "te amo", flores
const val LOVE_TIME = 4.2f   // duração da animação em segundos

private fun DrawScope.heart(x: Float, y: Float, k: Float, color: Color) {
    // coração em pixels, igual ao estilo do jogo
    val rows = listOf(".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X...")
    rows.forEachIndexed { j, row ->
        row.forEachIndexed { i, ch -> if (ch == 'X') drawRect(color, Offset(x + (i - 3.5f) * k, y + j * k), Size(k + 0.5f, k + 0.5f)) }
    }
}

/**
 * Desenha o casal. mid = meio entre os dois, ground = chão, c = tamanho (o boneco tem 26c de altura).
 * t = segundos desde o começo da animação.
 */
fun DrawScope.drawCouple(me: Look, other: Look, kind: Int, t: Float, mid: Float, ground: Float, c: Float) {
    val near = if (kind == LOVE_NONE) 0f else (t / 0.8f).coerceIn(0f, 1f)
    // distância entre os dois, em pixels do boneco (1 pixel = c/2)
    val final = when (kind) {
        LOVE_HUG -> 13f
        LOVE_KISS -> 17f
        LOVE_CAFUNE -> 17f
        LOVE_DANCE -> 14f
        LOVE_TALK -> 22f
        else -> 30f
    }
    val sep = (30f + (final - 30f) * near) * c / 2f
    val arrived = near >= 1f
    val reaching = kind != LOVE_NONE && t > 0.55f && t < 1.05f
    val holding = kind != LOVE_NONE && t >= 1.05f
    val closed = holding && kind != LOVE_TALK
    val sway = if (holding && (kind == LOVE_HUG || kind == LOVE_KISS)) sin(t * 3f) * c * 0.35f else 0f
    val dance = if (holding && kind == LOVE_DANCE) sin(t * 3.4f) * c * 3f else 0f
    val hop = if (holding && kind == LOVE_DANCE) kotlin.math.abs(sin(t * 6.8f)) * c else 0f

    fun armFor(mine: Boolean): Int = when {
        reaching -> if (kind == LOVE_CAFUNE && !mine) 0 else if (kind == LOVE_TALK) 0 else Pose.REACH
        !holding -> 0
        kind == LOVE_HUG || kind == LOVE_DANCE -> if (mine) Pose.HUG_HIGH else Pose.HUG_LOW
        kind == LOVE_KISS -> if (mine) Pose.HUG_LOW else Pose.HUG_HIGH
        kind == LOVE_CAFUNE -> if (mine) (if (sin(t * 7f) > 0f) Pose.HEAD_A else Pose.HEAD_B) else Pose.HUG_LOW
        else -> 0
    }
    val top = ground - 25.5f * c - hop
    val xa = mid - sep / 2f - 6f * c + sway + dance
    val xb = mid + sep / 2f - 6f * c + sway + dance
    val side = kind != LOVE_NONE
    val walk = if (kind != LOVE_NONE && !arrived) 1f else 0f
    val ph = if (walk > 0f) t * 12f else t * 2f
    val pa = Pose(armFor(true), closed = closed, profile = side, layer = Pose.NO_ARM)
    val pb = Pose(armFor(false), closed = closed, profile = side, layer = Pose.NO_ARM)
    drawChar(me, xa, top, c, false, walk, ph, pa)
    drawChar(other, xb, top, c, true, walk, ph, pb)
    // braços por cima dos dois corpos, pra um envolver o outro
    drawChar(other, xb, top, c, true, walk, ph, pb.copy(layer = Pose.ONLY_ARM))
    drawChar(me, xa, top, c, false, walk, ph, pa.copy(layer = Pose.ONLY_ARM))

    if (holding) {
        val red = Color(0xFFFF5470)
        val n = if (kind == LOVE_KISS) 9 else 5
        for (i in 0 until n) {
            val age = ((t - 1.05f) * 0.55f + i * (1f / n)) % 1f
            if (t - 1.05f < i * 0.12f) continue
            val x = mid + sin(i * 2.4f + t * 2f) * (4f + age * 8f) * c
            val y = top - (2f + age * 7f) * c
            if (kind == LOVE_DANCE) {
                val col = listOf(Color(0xFF40C4FF), Color(0xFFFFD54F), red)[i % 3].copy(alpha = 1f - age)
                drawRect(col, Offset(x, y), Size(c * 1.3f, c)); drawRect(col, Offset(x + c, y - 3f * c), Size(c * 0.45f, 3.5f * c))
            } else heart(x, y, c * (0.35f + 0.25f * (1f - age)), red.copy(alpha = 1f - age))
        }
    }
}

/** Palco com o casal (fim de tarde). Toca a animação `kind` e chama onDone no final. */
@Composable
fun LoveStage(me: Look, partner: String, kind: Int, run: Int, height: Int = 200, onDone: () -> Unit) {
    var time by remember { mutableFloatStateOf(0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(kind, run) {
        time = 0f
        val start = withFrameNanos { it }
        while (true) {
            time = (withFrameNanos { it } - start) / 1e9f
            if (kind != LOVE_NONE && time >= LOVE_TIME) break
        }
        done()
    }
    val other = remember(partner) { npcLookFor(partner) }
    Canvas(Modifier.fillMaxWidth().height(height.dp)) {
        val c = size.height / 40f
        val ground = size.height - 3.5f * c
        clipRect {
            // céu em faixas, sol, prédios, grama e banco
            val sky = longArrayOf(0xFF2B2158, 0xFF4A2F73, 0xFF7A3F7E, 0xFFB85878, 0xFFE8866A, 0xFFF6B26B)
            sky.forEachIndexed { i, col -> drawRect(Color(col), Offset(0f, i * ground / 6f), Size(size.width, ground / 6f + 1f)) }
            drawCircle(Color(0xFFFFE08A), 4f * c, Offset(size.width * 0.82f, ground * 0.62f))
            var x = 0f; var i = 0
            while (x < size.width) {
                val h = (6 + (i * 7) % 9) * c
                drawRect(Color(0xFF241B3F), Offset(x, ground - h), Size(6f * c, h))
                for (k in 0..2) if ((i + k) % 3 != 0) drawRect(Color(0xFFFFD54F), Offset(x + (1f + k * 1.6f) * c, ground - h + 2f * c), Size(0.8f * c, c))
                x += 7f * c; i++
            }
            drawRect(Color(0xFF3E6B45), Offset(0f, ground - c), Size(size.width, size.height - ground + c))
            drawRect(Color(0xFF55A84A), Offset(0f, ground - c), Size(size.width, c * 0.6f))
            drawCouple(me, other, kind, time, size.width / 2f, ground + c * 0.5f, c)
        }
    }
}

@Composable
private fun ActionTile(icon: String, label: String, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        modifier.height(64.dp).alpha(if (enabled) 1f else 0.4f)
            .background(Color(0xFF3A2333), HudShape).border(2.dp, Color(0xFFFF6F91), HudShape)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(icon, fontSize = 20.sp)
        Text(label, fontSize = 11.sp, color = HudText, maxLines = 1)
    }
}

/** Soma amor pelo carinho: conta uma vez por dia de cada tipo. Devolve quanto somou. */
fun loveGain(g: GameState, prefs: SharedPreferences, key: String, gain: Int): Int {
    val r = loadRomance(prefs)
    if (r.stage == 0 || prefs.getInt("rm_c_$key", -1) == g.day) return 0
    prefs.edit().putInt("rm_c_$key", g.day).apply()
    saveRomance(prefs, r.copy(love = min(100, r.love + gain), last = g.day))
    return gain
}

private fun plus(n: Int) = if (n > 0) " (+$n de amor)" else ""

/** Cena + botões usados na tela de Relacionamento. */
@Composable
fun LoveSceneWithButtons(g: GameState, prefs: SharedPreferences, me: Look, partner: String, onChange: () -> Unit) {
    var kind by remember { mutableIntStateOf(LOVE_NONE) }
    var run by remember { mutableIntStateOf(0) }
    LoveStage(me, partner, kind, run) { kind = LOVE_NONE }
    fun play(k: Int, key: String, gain: Int) { kind = k; run++; loveGain(g, prefs, key, gain); onChange() }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        ActionTile("🤗", "Abraçar", Modifier.weight(1f), kind == LOVE_NONE) { play(LOVE_HUG, "abraco", 2) }
        ActionTile("😘", "Beijar", Modifier.weight(1f), kind == LOVE_NONE) { play(LOVE_KISS, "beijo", 3) }
        ActionTile("🥰", "Cafuné", Modifier.weight(1f), kind == LOVE_NONE) { play(LOVE_CAFUNE, "cafune", 2) }
        ActionTile("💃", "Dançar", Modifier.weight(1f), kind == LOVE_NONE) { play(LOVE_DANCE, "danca", 3) }
    }
}

/** Menu que abre ao tocar na pessoa que você namora. */
@Composable
fun PartnerDialog(g: GameState, prefs: SharedPreferences, me: Look, name: String, onClose: () -> Unit, onWatchTv: (() -> Unit)?) {
    var rom by remember { mutableStateOf(loadRomance(prefs)) }
    var line by remember { mutableStateOf("Oi, amor! Tava com saudade.") }
    var info by remember { mutableStateOf("") }
    var kind by remember { mutableIntStateOf(LOVE_NONE) }
    var run by remember { mutableIntStateOf(0) }
    val free = kind == LOVE_NONE

    fun act(k: Int, key: String, gain: Int, minutes: Int, say: List<String>) {
        kind = k; run++
        g.spendTime(minutes)
        val got = loveGain(g, prefs, key, gain)
        rom = loadRomance(prefs)
        line = say.random()
        info = if (got > 0) "Ela curtiu!${plus(got)}" else "Carinho nunca é demais (amor já contado hoje)."
        if (!npcFemale(name)) info = info.replace("Ela", "Ele")
        Voice.speak(line, if (npcFemale(name)) 1.25f else 0.95f)
        g.save()
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(Modifier.fillMaxWidth(0.94f)) {
            Column(
                Modifier.padding(12.dp).heightIn(max = 660.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("$name ❤", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF8FAB))
                        Text(listOf("", "Ficando", "Namorando", "Noivos", "Casados")[rom.stage.coerceIn(0, 4)], fontSize = 12.sp)
                    }
                    Text("${rom.love}% de amor", fontSize = 13.sp)
                }
                LinearProgressIndicator(progress = { rom.love / 100f }, Modifier.fillMaxWidth().height(8.dp), color = Color(0xFFFF5470))
                LoveStage(me, name, kind, run) { kind = LOVE_NONE }
                Text("“$line”", fontSize = 14.sp)
                if (info.isNotEmpty()) Text(info, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                    ActionTile("🤗", "Abraçar", Modifier.weight(1f), free) { act(LOVE_HUG, "abraco", 2, 5, listOf("Que abraço gostoso...", "Fica mais um pouquinho.")) }
                    ActionTile("😘", "Beijar", Modifier.weight(1f), free) { act(LOVE_KISS, "beijo", 3, 5, listOf("Te amo!", "Ai, assim eu me derreto.")) }
                    ActionTile("🥰", "Cafuné", Modifier.weight(1f), free) { act(LOVE_CAFUNE, "cafune", 2, 10, listOf("Hmm... não para não.", "Desse jeito eu durmo.")) }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                    ActionTile("💃", "Dançar", Modifier.weight(1f), free) { act(LOVE_DANCE, "danca", 3, 15, listOf("Você dança muito!", "Essa é a nossa música!")) }
                    ActionTile("✨", "Elogiar", Modifier.weight(1f), free) { act(LOVE_TALK, "elogio", 2, 5, listOf("Para, vou ficar sem graça!", "Você também tá um arraso.")) }
                    ActionTile("💬", "Conversar", Modifier.weight(1f), free) { act(LOVE_TALK, "papo", 1, 10, listOf("Me conta como foi seu dia.", "Adoro conversar com você.", "Vamos passear qualquer hora?")) }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                    ActionTile("💐", "Flores ${brl(60)}", Modifier.weight(1f), free && g.money >= 60 && rom.giftDay != g.day) {
                        g.money -= 60
                        saveRomance(prefs, loadRomance(prefs).let { it.copy(love = min(100, it.love + 8), giftDay = g.day, last = g.day) })
                        rom = loadRomance(prefs); kind = LOVE_TALK; run++
                        line = "Que lindas! Amei!"; info = "Você deu flores (+8 de amor)"; g.save()
                    }
                    if (onWatchTv != null) ActionTile("📺", "Ver TV juntos", Modifier.weight(1f), free) { onWatchTv() }
                }
                Text("Cada carinho soma amor uma vez por dia. Pra passear, use o botão ❤ Amor da cidade.", fontSize = 11.sp)
                TextButton(onClick = onClose, Modifier.fillMaxWidth()) { Text("Tchau") }
            }
        }
    }
}
