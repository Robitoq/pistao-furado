package com.ferrovelho.game

import android.graphics.Bitmap
import kotlin.math.roundToInt

/*
 * Carros com desenho próprio, feitos em 2D por código (sem PNG).
 * Coordenadas em "unidades" do jogo, carro virado pra direita, chão em y=29, centro das rodas em y=23.5.
 * body = silhueta, glass = vidros, dark = plástico preto, silver = cromado, cut = frisos/portas.
 */
class CarDef(
    val kind: String, val rear: Float, val front: Float, val wr: Float, val wf: Float,
    val body: String, val glass: List<String>, val head: String, val tail: String,
    val dark: List<String>, val silver: List<String>, val cut: List<String>,
)

const val MODEL_BASE = V_TOTAL
private const val MW = 76
private const val MH = 32
private const val SS = 2 // pixels por unidade

/** a ordem é a mesma dos Body.M_* (Cars.kt): MODEL_BASE + posição */
val MODELS: List<CarDef> = listOf(
    // Fiat Mobi: curtinho, teto alto, tampa traseira quase reta, moldura preta
    CarDef("hatch", 10f, 66f, 19f, 56f,
        "10,25 10,19 11,15 12,9 15,6 22,4.6 36,4.6 42,6 50,13 58,14.5 64,16.5 66,19 66,25 63,26.5 13,26.5",
        listOf("14,13 15,7.6 23,6.4 27,6.4 27,13", "29,6.4 37,6.5 41,7.6 47,13 29,13"),
        "59,16 65,17.6 65,19 60,18.4", "10.5,11 13,10.5 12.8,17 10.3,17",
        listOf("12,24 66,23 66,25 63,26.5 13,26.5", "62,20 66,20 66,22.5 61,22", "27.3,6 28.7,6 28.7,13 27.3,13"),
        listOf("63,21 66,21"),
        listOf("28,13.5 28,24", "45,13.5 46,18 45,24", "14,14.5 58,15", "25,15.5 27,15.5", "39,15.5 41,15.5")),
    // VW Fox: alto e em formato de gota, para-brisa grande
    CarDef("hatch", 9f, 67f, 18f, 56f,
        "9,25 9,18 11,11 14,6 20,4 34,3.6 42,5 52,13 60,14.5 66,17.5 67,20 67,25 63,26.5 12,26.5",
        listOf("13,12.5 15.5,7 21,5.6 26,5.5 26,12.5", "28,5.5 35,5.4 41,6.6 49,12.8 28,12.6"),
        "60,15.5 65,17 66,19.5 61,18.5", "9.6,12 12.5,9 12.5,17 9.3,17",
        listOf("9,23.5 67,23.5 67,25 63,26.5 12,26.5", "63,21 67,21 67,22.5 62,22.5", "26.3,5 27.7,5 27.7,12.8 26.3,12.8"),
        listOf("63,20 66.5,20"),
        listOf("27,13 27,24", "47,13.5 48,19 46,24", "11,14 62,15.5", "11,20 66,20.5", "24,15.5 26,15.5", "42,15.5 44,15.5")),
    // Fiat Argo: hatch baixo, coluna traseira grossa, vinco subindo, lanterna no alto
    CarDef("hatch", 7f, 69f, 17f, 57f,
        "7,25 7,18 9,13 14,7 20,5.5 34,5 43,7 52,13 62,15 68,18 69,21 68,25 65,26.5 10,26.5",
        listOf("16,12 18,8.5 23,6.8 27,6.8 27,12.6", "29,6.7 35,6.6 42,8 49,13 29,12.7"),
        "60,15.8 67,17.8 68,19 62,18.5", "7.5,13.5 13,11.5 13,14 7.3,16",
        listOf("10,24 68,24 68,25 65,26.5 10,26.5", "63,20.5 69,20.5 68.5,23 62,23", "7,21 11,21 11,24 7,24", "27.3,6.5 28.7,6.5 28.7,12.7 27.3,12.7"),
        listOf("64,21 68.5,21"),
        listOf("28,13 28,24", "47,13.5 48,19 46,24", "13,20 30,18 66,18.5", "25,15 27.5,15", "43,15 45.5,15")),
    // Chevrolet Agile: alto, janela lateral subindo, faróis enormes e grade dupla
    CarDef("hatch", 8f, 68f, 18f, 56f,
        "8,25 8,17 10,10 13,6 19,4.5 34,4.2 42,5.5 51,12.5 61,14 67,17 68,20 68,25 64,26.5 11,26.5",
        listOf("13,12.8 14.5,8 19,6.2 26,6 26,12.8", "28,6 35,6 41,7.2 48,12.8 28,12.8"),
        "57,14.6 66,17 66.5,19.5 61,19", "8.5,9.5 11.5,8 11.5,16 8.3,16",
        listOf("10,24 68,24 68,25 64,26.5 11,26.5", "64,20 68,20 68,23.5 63,23.5", "26.3,5.8 27.7,5.8 27.7,13 26.3,13", "20,3.2 38,3.2 38,4 20,4"),
        listOf("64,21.5 68,21.5"),
        listOf("27,13.5 27,24", "46,13.5 47,19 45,24", "11,15.5 55,15", "24,15.5 26,15.5", "41,15.5 43,15.5")),
    // Hyundai HB20S: sedã com porta-malas curto e alto, teto caindo, frisos esculpidos
    CarDef("sedan", 4f, 72f, 16f, 59f,
        "4,24 4,16 6,13.5 15,12.5 22,7.5 29,5.5 39,5.5 46,7.5 55,13.5 64,15 71,18 72,21 71,25 67,26.5 7,26.5",
        listOf("19,12.5 23,9 29,7 33,7 33,13", "35,7 40,7.1 45,8.6 52,13.4 35,13.1"),
        "62,15.8 70,18 70.5,19.3 64,18.2", "4.3,14.5 12,14 13,15.5 4.3,17.5",
        listOf("7,24 71,24 71,25 67,26.5 7,26.5", "66,20 72,20.5 71,23.5 64,23", "33.3,6.8 34.7,6.8 34.7,13 33.3,13"),
        listOf("19,12.6 33,13.1 52,13.8", "68,22 71,22"),
        listOf("34,13.5 34,24", "51,14 52,19 50,24", "13,19 30,16.5 62,19.5", "31,15.5 33.5,15.5", "46,15.5 48.5,15.5")),
    // Citroën C3 (geração nova): quadradinho, teto preto flutuante, molduras nas caixas de roda
    CarDef("hatch", 8f, 68f, 18f, 56f,
        "8,25 8,15 10,7 14,5 38,4.6 43,6 50,12.5 64,14 68,17 68,25 64,26.5 11,26.5",
        listOf("15,12 16,7.5 27,7.2 27,12.4", "29,7.2 39,7.2 46,12.5 29,12.4"),
        "62,15 68,16.5 68,18 62,17", "8,11 11.5,11 11.5,15.5 8,15.5",
        listOf("10,7 14,4.6 38,4.2 43,6 41,6.3 13,6.4", "8,23 68,22.5 68,25 64,26.5 11,26.5",
            "9,24 11,18 15,16 22,16 26,19 27,24", "47,24 49,18 53,16 60,16 64,19 65,24",
            "62,19 68,19 68,22 61,21", "27.3,7 28.7,7 28.7,12.4 27.3,12.4"),
        listOf("63,18 68,18", "30,22.8 45,22.8", "15,3.6 36,3.4"),
        listOf("28,13 28,22", "46,13 46,22", "11,14 62,14.8", "25,15 27,15", "41,15 43,15")),
    // Fiat Toro: picape cabine dupla, faróis finos no alto e grande embaixo, caçamba
    CarDef("pickup", 2f, 74f, 15f, 61f,
        "2,25 2,13 4,12 27,12 31,6 36,4 50,4 55,6 61,12 69,13 73,16 74,19 74,25 70,26.5 5,26.5",
        listOf("31.5,11.5 34,7 37,5.8 43,5.8 43,11.8", "45,5.8 50,5.8 53.5,7 58.5,12 45,11.8"),
        "66,13.2 73,15.5 73.5,16.8 66,15", "2,13 5,13 5,19 2,19",
        listOf("2,23 74,22 74,25 70,26.5 5,26.5", "7,24 9,18 13,16.5 18,16.5 22,19 23,24",
            "53,24 55,18 59,16.5 64,16.5 68,19 69,24", "67,18 74,18 74,22 66,21", "43.3,5.5 44.7,5.5 44.7,11.8 43.3,11.8", "3,11 27,11 27,12 3,12"),
        listOf("68,18.6 73,18.6", "31,3.2 52,3.2", "24,23.5 52,23.5"),
        listOf("28,12 28,22", "44,12.3 44,22", "58.5,12.5 58,22", "4,16 27,16", "40,14 42.5,14", "54,14 56.5,14")),
    // Citroën Xsara Picasso: monovolume em forma de ovo, vidraça grande e vidrinho na frente
    CarDef("van", 7f, 69f, 17f, 57f,
        "7,25 7,17 9,10 14,5 23,2.6 35,2.6 44,5 56,13 64,16 69,19.5 69,25 65,26.5 10,26.5",
        listOf("12,12.5 15,7 21,4.8 24,4.8 24,12.5", "26,4.6 37,4.6 39,12.6 26,12.5", "41,5.3 44,6.5 50,12.6 41,12.6", "46,7 54,12.8 52,12.8"),
        "61,15.5 67,18 68,20 63,19", "7.5,9.5 10,8 10,17 7.3,17",
        listOf("7,23.5 69,23.5 69,25 65,26.5 10,26.5", "64,21 69,21 69,23 63,22.5"),
        listOf("23,1.6 38,1.6", "64,19.5 68,20"),
        listOf("25,13 25,24", "41,13 42,24", "9,14.5 60,15.5", "9,20 68,20.5", "22,15.5 24,15.5", "37,15.5 39,15.5")),
    // Ford Escort XR3: hatch anos 80, traseira com degrau, aerofólio preto, frisos e faróis retangulares
    CarDef("hatch", 7f, 69f, 18f, 56f,
        "7,25 7,15 12,13.5 20,6 25,5 39,5 43,6 52,13 68,16 69,18 69,25 66,26.5 10,26.5",
        listOf("18,12.5 23,6.8 30,6.6 30,12.8", "32,6.6 39,6.6 42,7.5 49,13 32,12.8"),
        "64,16.5 68.5,17.2 68.5,20 64,20", "7,15.5 10,15.5 10,19 7,19",
        listOf("6,13 15,11.5 15,13 7,15", "7,20.5 69,20.5 69,22 7,22", "7,23 69,23 69,25 66,26.5 10,26.5",
            "30.3,6.4 31.7,6.4 31.7,12.8 30.3,12.8", "54,14.5 62,15.6 62,16.3 54,15.2"),
        listOf("8,20 68,20", "65,18 68,18"),
        listOf("31,13 31,24", "48,13.5 48,24", "9,16.5 62,17.5", "28,15 30,15", "45,15 47,15")),
    // VW Passat (1978): fastback comprido, três janelas, para-choques cromados
    CarDef("sedan", 5f, 71f, 18f, 57f,
        "5,25 5,17 8,15 19,9 27,5.5 41,5 45,6.5 53,13 69,15 71,18 71,25 68,26.5 8,26.5",
        listOf("17,12.5 23,8.5 27,7 27,12.8", "29,6.8 36,6.6 36,13 29,12.9", "38,6.6 42,6.8 50,13 38,13"),
        "66,16 70,16.5 70,20 66,20", "5,16.5 8,16 8,20.5 5,20.5",
        listOf("8,24 68,24 68,25 68,26.5 8,26.5", "64,16.5 65.5,16.5 65.5,20 64,20", "27.3,6.6 28.7,6.6 28.7,13 27.3,13"),
        listOf("4,22 11,22", "65,22 72,22", "11,19.5 64,19.5", "17,13 50,13.5", "66,17.5 70,17.5"),
        listOf("28,13.5 28,24", "37,13.5 37,24", "52,14 52,24", "25,15.5 27,15.5", "34,15.5 36,15.5")),
    // BYD Seal: sedã elétrico baixo, teto em arco contínuo, lanterna em faixa, sem grade
    CarDef("sedan", 3f, 73f, 15f, 60f,
        "3,23 3,17 5,14.5 11,13.5 22,8.5 31,6.5 41,6.8 50,9.5 57,14 67,16.5 72,19.5 73,23 70,26 66,26.5 7,26.5",
        listOf("18,13 24,9.8 31,8 35,8 35,13.8", "37,8 41,8.2 48,10.3 54,14.2 37,13.9"),
        "62,16.5 71,19 68,19.6 63,18", "3,15.2 14,14.6 14,15.8 3,16.8",
        listOf("5,24 71,24 70,26 66,26.5 7,26.5", "67,21 73,21.5 72,24 66,23.5", "35.3,7.8 36.7,7.8 36.7,13.9 35.3,13.9"),
        listOf("18,13.2 37,14.1 55,14.6", "24,23.4 50,23.4"),
        listOf("36,14.5 36,23", "53,14.8 53,22", "9,18.5 30,17 66,19.5", "31,16.5 34,16.5", "47,16.5 50,16.5")),
    // Jeep Grand Cherokee: SUV grande, capô reto, grade de 7 fendas, janela traseira subindo
    CarDef("suv", 3f, 73f, 15f, 60f,
        "3,25 3,14 6,6 10,3.8 45,3.8 49,5 56,11.5 70,13 73,15 73,25 69,26.5 6,26.5",
        listOf("8,11.5 10,5.8 18,5.6 19,11.8", "21,5.6 33,5.6 33,11.8 21,11.8", "35,5.6 45,5.6 52.5,11.8 35,11.8"),
        "65,13.6 73,15 73,16.8 66,16", "3,9 6,8 6,15 3,15",
        listOf("3,22.5 73,22 73,25 69,26.5 6,26.5", "7,24 9,18 13,16.5 18,16.5 22,19 23,24",
            "52,24 54,18 58,16.5 63,16.5 67,19 68,24", "33.3,5.4 34.7,5.4 34.7,11.8 33.3,11.8"),
        listOf("8,12.4 53,12.4", "11,2.6 44,2.6", "68,17 68,20.5", "69.3,17 69.3,20.5", "70.6,17 70.6,20.5", "71.9,17 71.9,20.5", "25,23.5 50,23.5"),
        listOf("20,13 20,22", "34,13 34,22", "52,13 52,22", "17,14.5 19.5,14.5", "31,14.5 33.5,14.5")),
    // Ka
    CarDef("hatch", 10f, 66f, 19f, 57f,
        "10,25 9.5,19 10,14 12,9.5 17,5.5 24,3.8 32,3.5 40,5 48,10.5 52,13.5 60,15 65,18 66,21 66,25 63,26.5 13,26.5",
        listOf("14,12.5 17,7.5 22,5.6 28,5.3 28,13", "30,5.3 37,5.8 42,8 48,13 30,13"),
        "58,15.6 63,16.8 64.5,19 60,18.8", "10.3,12 12.5,11 13,17 10,17",
        listOf("57,20.5 66,19.5 66,25 63,26.5 57,24", "9.5,19.5 19,20.5 19,25 13,26.5 10,25", "19,24 57,24 57,26 19,26", "28.3,5.5 29.7,5.5 29.7,13 28.3,13"),
        listOf("62,22 65,22"),
        listOf("30,13.5 30,23", "48,13.5 49,19 47,23", "12,14 30,15.5 52,14.5", "43,16 45,16")),
    // Blazer
    CarDef("suv", 4f, 72f, 17f, 59f,
        "4,25 4,14 6,6 9,4.5 44,4.5 47,5.5 56,12.5 68,14 71.5,16 72,20 72,25 68,26.5 7,26.5",
        listOf("7,12 8,7 18,6.5 18,12", "20,6.5 32,6.5 32,12.5 20,12.5", "34,6.5 44,6.7 52,12.8 34,12.6"),
        "64,15 71,16.5 71,18.5 64,18", "4,12 7,12 7,19 4,19",
        listOf("4,22.5 72,22 72,25 68,26.5 7,26.5", "12,3 42,3 42,4.6 12,4.6", "18.4,6 19.8,6 19.8,12.5 18.4,12.5", "32.4,6 33.8,6 33.8,12.6 32.4,12.6", "68,18.8 72,18.8 72,21.5 68,21.5"),
        listOf("69,20 72,20", "14,3.4 40,3.4"),
        listOf("20,13 20,22", "34,13 34,23", "51,13.5 52,18 50,23", "24,15 26.5,15", "38,15 40.5,15", "8,19.5 66,19")),
    // C4 Cactus
    CarDef("suv", 7f, 69f, 18f, 57f,
        "7,25 7,15 9,10 14,6 22,4.8 38,4.5 45,6 53,12.5 64,14 68,16.5 69,20 69,25 65,26.5 10,26.5",
        listOf("16,12 18.5,8 24,6.8 29,6.6 29,12.4", "31,6.6 39,6.6 44,8 50,12.6 31,12.4"),
        "62,14.8 68.5,16.5 68.5,17.6 62,16.2", "7,13 12,13 12,15.8 7,15.8",
        listOf("12,7 16,5 38,4.4 45,6 43,6.6 15,7", "29.3,6.8 30.7,6.8 30.7,12.6 29.3,12.6", "7,23 69,22.5 69,25 65,26.5 10,26.5", "27,19.5 48,19.5 48,22 27,22", "64,18.5 69,18.5 68.5,21.5 64,21"),
        listOf("31,20.7 44,20.7", "16,3.8 38,3.6"),
        listOf("30,13 30,23", "48,13.5 49,19 47,23", "10,14 62,15", "25,14.8 27.5,14.8", "43,14.8 45.5,14.8")),
    // Nivus
    CarDef("suv", 5f, 71f, 17f, 58f,
        "5,25 5,16 7,12.5 11,11.5 20,7 29,4.6 40,4.5 46,6 55,12.5 64,14 70,16.5 71,19 71,25 67,26.5 8,26.5",
        listOf("18,12 24,8 30,6.5 34,6.5 34,12.5", "36,6.5 40,6.5 45,8 52,12.7 36,12.6"),
        "63,15.2 70,17 70,18.4 63,17", "5,13 14,13 14,15 5,15.5",
        listOf("7,11.5 16,8.5 18,9 11,12.5", "27,3.4 42,3.2 42,4.3 27,4.3", "5,22.5 71,22 71,25 67,26.5 8,26.5", "64,19 71,19 71,21 64,21", "34.3,6.5 35.7,6.5 35.7,12.5 34.3,12.5"),
        listOf("63,18 70.5,18", "19,24 56,24"),
        listOf("35,13 35,23", "52,13.5 53,19 51,23", "12,17 40,15.5 62,17", "31,14.8 33.5,14.8", "47,14.8 49.5,14.8"))
)

/** altura de cada modelo (mesma ordem de MODELS), pra ficar na proporção dos carros dos packs */
private val ALTURA = floatArrayOf(0.92f, 0.90f, 0.93f, 0.91f, 0.90f, 0.91f, 0.93f, 0.89f, 0.93f, 0.88f, 0.93f, 0.91f, 0.93f, 0.93f, 0.93f, 0.93f)

/** lê "x,y x,y"; k abaixa o que fica acima da saia do carro */
private fun pts(s: String, k: Float): FloatArray {
    val p = s.split(' ', ',').map { it.toFloat() }.toFloatArray()
    for (i in 1 until p.size step 2) if (p[i] < 26.5f) p[i] = 26.5f - (26.5f - p[i]) * k
    return p
}

private fun inside(p: FloatArray, x: Float, y: Float): Boolean {
    var r = false
    var j = p.size - 2
    var i = 0
    while (i < p.size) {
        if ((p[i + 1] > y) != (p[j + 1] > y) && x < (p[j] - p[i]) * (y - p[i + 1]) / (p[j + 1] - p[i + 1]) + p[i]) r = !r
        j = i
        i += 2
    }
    return r
}

private fun blend(a: Int, b: Int, t: Float): Int {
    fun c(s: Int) = (((a shr s) and 255) + (((b shr s) and 255) - ((a shr s) and 255)) * t).roundToInt().coerceIn(0, 255)
    return (c(16) shl 16) or (c(8) shl 8) or c(0)
}

private fun bounds(p: FloatArray): IntArray {
    val xs = p.indices.step(2).map { p[it] }
    val ys = p.indices.step(2).map { p[it + 1] }
    return intArrayOf(xs.min().toInt(), ys.min().toInt(), xs.max().toInt(), ys.max().toInt())
}

private val metaCache = HashMap<Int, VMeta>()

fun modelMeta(n: Int): VMeta = metaCache.getOrPut(n) {
    val c = MODELS[n.coerceIn(0, MODELS.lastIndex)]
    val k = ALTURA[n.coerceIn(0, MODELS.lastIndex)]
    val g = c.glass.map { bounds(pts(it, k)) }
    val glass = intArrayOf(g.minOf { it[0] }, g.minOf { it[1] }, g.maxOf { it[2] }, g.maxOf { it[3] })
    val h = bounds(pts(c.head, k))
    val t = bounds(pts(c.tail, k))
    val mid = (glass[0] + glass[2]) / 2
    VMeta(
        "m$n", MW, MH, ((c.rear + c.front) / 2f).roundToInt(), 29, 11,
        intArrayOf((c.wr - 5.5f).roundToInt(), (c.wf - 5.5f).roundToInt()), intArrayOf(18, 18), 6.3f, 26,
        intArrayOf(mid + 3, glass[1] + 2), glass, intArrayOf(mid - 8, glass[3] + 2, mid + 8, 22),
        intArrayOf(c.rear.toInt() + 3, 10), intArrayOf(c.rear.toInt(), 24),
        c.front.toInt(), c.rear.toInt(), intArrayOf(h[2], (h[1] + h[3]) / 2), intArrayOf(t[0], (t[1] + t[3]) / 2),
        intArrayOf(h[0], h[1], h[2] - h[0], h[3] - h[1]), intArrayOf(t[0], t[1], t[2] - t[0], t[3] - t[1]),
        glass[3] + 1, true, false,
    )
}

/**
 * Carro dos packs (mesma pixel art do EcoSport/Voyage) usado de base pra cada modelo, na ordem de MODELS.
 * O número é o índice do sprite em PackData.kt.
 */
val DOADOR = intArrayOf(52, 50, 51, 52, 37, 54, 65, 54, 47, 43, 46, 56, 52, 56, 54, 56)

private fun mapa(x: Float, de: FloatArray, para: FloatArray): Float {
    var i = 0
    while (i < de.size - 2 && x > de[i + 1]) i++
    val t = (x - de[i]) / maxOf(0.5f, de[i + 1] - de[i])
    return para[i] + (para[i + 1] - para[i]) * t
}

/**
 * Monta a arte do modelo (1 pixel por unidade, pintura em tons-marcadores, vidro translúcido),
 * moldando o carro doador no formato do modelo. Depois passa pelo mesmo acabamento dos packs.
 */
fun modelSource(n: Int, donor: Bitmap, dm: VMeta): Bitmap {
    val idx = n.coerceIn(0, MODELS.lastIndex)
    val c = MODELS[idx]
    val alt = ALTURA[idx]
    val m = modelMeta(idx)
    val dw = donor.width
    val dh = donor.height
    val src = IntArray(dw * dh)
    donor.getPixels(src, 0, dw, 0, 0, dw, dh)
    val body = pts(c.body, alt)
    val dark = c.dark.map { pts(it, alt) }
    val out = IntArray(MW * MH)
    val tBelt = m.glass[3] + 1f
    val dBelt = dm.glass[3] + 1f
    val tBot = 26.5f
    val dBot = dm.bot + 0.5f
    fun donorTop(x: Int): Int {
        for (y in 0 until dh) if ((src[y * dw + x] ushr 24) != 0) return y
        return dm.glass[1]
    }
    for (x in 0 until MW) {
        var top = -1f
        for (y in 0 until MH) if (inside(body, x + 0.5f, y + 0.5f)) { top = y.toFloat(); break }
        if (top < 0f) continue
        for (y in top.toInt() until MH) {
            val cy = y + 0.5f
            if (!inside(body, x + 0.5f, cy)) continue
            val alto = cy < tBelt
            // em cima alinha pelos vidros; embaixo alinha pelas rodas
            val sx = if (alto) mapa(x + 0.5f, floatArrayOf(c.rear, m.glass[0].toFloat(), m.glass[2] + 1f, c.front),
                floatArrayOf(dm.rear.toFloat(), dm.glass[0].toFloat(), dm.glass[2] + 1f, dm.front.toFloat()))
            else mapa(x + 0.5f, floatArrayOf(c.rear, c.wr, c.wf, c.front),
                floatArrayOf(dm.rear.toFloat(), dm.wx[0] + dm.d / 2f, dm.wx[1] + dm.d / 2f, dm.front.toFloat()))
            val xs = sx.toInt().coerceIn(0, dw - 1)
            val dTop = donorTop(xs).toFloat()
            val sy = if (top < tBelt - 1f) {
                if (alto) mapa(cy, floatArrayOf(top, tBelt), floatArrayOf(dTop, maxOf(dTop + 1f, dBelt)))
                else mapa(cy, floatArrayOf(tBelt, tBot), floatArrayOf(dBelt, dBot))
            } else mapa(cy, floatArrayOf(top, tBot), floatArrayOf(maxOf(dTop, dBelt - 1f), dBot))
            var ys = sy.toInt().coerceIn(0, dh - 1)
            var p = src[ys * dw + xs]
            while ((p ushr 24) == 0 && ys > 0) { ys--; p = src[ys * dw + xs] }
            if ((p ushr 24) == 0) p = 0xFF600060.toInt()
            val a = p ushr 24
            if (a in 1..254) p = (p and 0xFFFFFF) or (maxOf(a, 0xD8) shl 24)
            // peças próprias do modelo (plástico preto, aerofólio, teto), sombreadas como a lataria
            if (dark.any { inside(it, x + 0.5f, cy) }) {
                val luz = if (((p shr 8) and 255) == 0) ((p shr 16) and 255) / 128f else 0.7f
                val g = (26 + 22 * luz).toInt().coerceIn(20, 72)
                p = (0xFF shl 24) or (g shl 16) or (g shl 8) or (g + 6)
            }
            out[y * MW + x] = p
        }
    }
    // caixas de roda
    for (cx in floatArrayOf(c.wr, c.wf)) for (k in out.indices) {
        val dx = k % MW + 0.5f - cx
        val dy = k / MW + 0.5f - 23.5f
        if (dx * dx + dy * dy < 6.1f * 6.1f) out[k] = 0
    }
    val bmp = Bitmap.createBitmap(MW, MH, Bitmap.Config.ARGB_8888)
    bmp.setPixels(out, 0, MW, 0, 0, MW, MH)
    return bmp
}
