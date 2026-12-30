package com.ferrovelho.game

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Qualidade gráfica escolhida pelo jogador (fica salva no celular). */
object Gfx {
    var high by mutableStateOf(true)
        private set

    fun load(ctx: Context) {
        high = ctx.getSharedPreferences("gfx", Context.MODE_PRIVATE).getBoolean("high", true)
    }

    fun choose(ctx: Context, v: Boolean) {
        high = v
        ctx.getSharedPreferences("gfx", Context.MODE_PRIVATE).edit().putBoolean("high", v).apply()
    }
}

/** Botão + menu de configuração dos gráficos. */
@Composable
fun GfxButton() {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }) { Text("⚙ Gráficos: " + if (Gfx.high) "Alto" else "Baixo", fontSize = 12.sp) }
    if (!open) return
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Gráficos") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((v, name) in listOf(false to "Baixo", true to "Alto")) {
                    if (Gfx.high == v) Button({ Gfx.choose(ctx, v) }, Modifier.fillMaxWidth()) { Text("✓ $name") }
                    else OutlinedButton({ Gfx.choose(ctx, v) }, Modifier.fillMaxWidth()) { Text(name) }
                }
                Text("Baixo: desliga os efeitos pesados e deixa o jogo mais leve.", fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text("Fechar") } },
    )
}
