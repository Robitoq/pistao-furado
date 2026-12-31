package com.ferrovelho.game

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

const val START_MONEY = 15000
const val MAX_COND = 100
const val DAY_MIN = 24 * 60   // minutos em um dia
const val SHOP_COST = 100_000   // montar a empresa própria (Ferrovelho Motors)

val PART_NAMES = listOf("Motor", "Lataria", "Pneus", "Interior", "Suspensão")
val PART_WEIGHT = listOf(0.30, 0.25, 0.10, 0.15, 0.20)

/** Custo de reparo por ponto de condição, como fração do valor do carro. */
val PART_COST = listOf(0.0018, 0.0014, 0.0004, 0.0009, 0.0011)

val PAINTS: List<Pair<String, Long>> = listOf(
    "Branco" to 0xFFF5F5F5,
    "Preto" to 0xFF212121,
    "Prata" to 0xFFB0BEC5,
    "Cinza" to 0xFF616161,
    "Vermelho" to 0xFFC62828,
    "Azul" to 0xFF1565C0,
    "Verde" to 0xFF2E7D32,
    "Amarelo" to 0xFFF9A825,
    "Laranja" to 0xFFEF6C00,
    "Roxo" to 0xFF6A1B9A,
    "Rosa" to 0xFFD81B60,
    "Bege" to 0xFFD7B98E,
    "Vinho" to 0xFF6D1B2A,
    "Azul bebê" to 0xFF4FC3F7,
) + PAINTS_PACK   // + tintas do pack de tunagem (PackData.kt); as 14 primeiras mantêm os índices dos jogos salvos

/**
 * Peça de tuning.
 *  cat   = grupo na loja (Visual / Desempenho / Interior)
 *  power = ganho de potência (fração; usado na arrancada)   speed = ganho de velocidade na rua (unidades/s)
 *  Só peças de DESEMPENHO mexem em power/speed. Peça visual nunca dá potência.
 */
class Tuning(
    val id: String, val name: String, val minPrice: Int, val pricePct: Double, val valuePct: Double,
    val cat: String = "Visual", val desc: String = "", val power: Double = 0.0, val speed: Double = 0.0,
)

val TUNING_CATS = listOf("Desempenho", "Visual", "Interior", "Pintura")

val TUNINGS = listOf(
    Tuning("sub", "Caixa de grave (subwoofer)", 900, 0.02, 0.015, "Interior", "Caixa de som no porta-malas."),
    Tuning("corneta", "Cornetas de paredão", 700, 0.015, 0.01, "Interior", "Cornetas no porta-malas."),
    Tuning("modulo", "Módulo amplificador e fiação", 800, 0.015, 0.012, "Interior", "Módulo de som com a fiação no porta-malas."),
    Tuning("filtro", "Filtro de ar esportivo", 600, 0.012, 0.01, "Desempenho", "Aparece no motor, mais fôlego.", 0.03, 4.0),
    Tuning("turbo", "🚀 Kit turbo", 6000, 0.120, 0.100, "Desempenho", "Mais aceleração e velocidade final.", 0.25, 45.0),
    Tuning("escape", "💨 Escapamento esportivo", 1500, 0.030, 0.025, "Desempenho", "Mais fôlego no motor e som mais grosso.", 0.05, 12.0),
    Tuning("rodas", "🛞 Rodas esportivas", 2000, 0.050, 0.040, "Desempenho", "Rodas leves: mais tração e visual novo.", 0.02, 10.0),
    Tuning("rebaixada", "⬇️ Suspensão rebaixada", 1200, 0.030, 0.025, "Desempenho", "Carro mais baixo e estável em velocidade.", 0.02, 12.0),
    Tuning("aerofolio", "🏎️ Aerofólio", 1800, 0.035, 0.030, "Desempenho", "Aerofólio visível na traseira, ajuda na estabilidade.", 0.02, 10.0),
    Tuning("parachoque", "🛡️ Kit para-choque esportivo", 2200, 0.040, 0.035, "Visual", "Para-choques dianteiro e traseiro esportivos."),
    Tuning("neon", "💡 Neon embaixo", 300, 0.008, 0.005, "Visual", "Luz de LED embaixo do carro, brilha de noite."),
    Tuning("farol", "🔦 Faróis personalizados", 900, 0.015, 0.012, "Visual", "Faróis LED azulados: o feixe de luz muda à noite."),
    Tuning("pelicula", "🕶️ Insulfilm", 500, 0.010, 0.008, "Visual", "Vidros escurecidos (esconde o interior)."),
    Tuning("adesivo", "🏁 Adesivos / faixa", 400, 0.010, 0.010, "Pintura", "Faixas de corrida na lataria."),
    Tuning("metalica", "✨ Pintura metálica", 1800, 0.030, 0.030, "Pintura", "Verniz metálico com brilho e partículas."),
    Tuning("couro", "💺 Bancos de couro", 2500, 0.040, 0.035, "Interior", "Muda o interior: bancos em couro marrom."),
    Tuning("som", "🔊 Som potente", 1500, 0.030, 0.025, "Interior", "Som automotivo: ondas de som saem pela janela."),
)

/** Multiplicador de potência (1.0 = original) vindo só das peças de desempenho. */
fun perfPower(ids: List<String>): Double =
    1.0 + ids.distinct().sumOf { id -> TUNINGS.firstOrNull { it.id == id }?.power ?: 0.0 }

/** Velocidade extra na rua (unidades/s) vinda das peças de desempenho. */
fun perfSpeed(ids: List<String>): Double =
    ids.distinct().sumOf { id -> TUNINGS.firstOrNull { it.id == id }?.speed ?: 0.0 }

class Buyer(
    val name: String,
    val note: String,
    val tuneMult: Double,
    val mult: Double,
    val ok: (CarModel) -> Boolean,
)

val BUYERS = listOf(
    Buyer("Comprador comum", "preço de mercado", 0.8, 0.95) { true },
    Buyer("Pai de família", "gosta de carro inteiro, sem frescura", 0.3, 1.02) {
        it.cat == Cat.POPULAR || it.cat == Cat.SEDAN || it.cat == Cat.SUV
    },
    Buyer("Tunador", "paga bem por tuning", 2.0, 0.90) { it.cat != Cat.PICAPE },
    Buyer("Revendedor", "quer margem, oferta baixa", 0.4, 0.82) { true },
    Buyer("Colecionador", "paga ágio por clássico", 1.0, 1.30) { it.cat == Cat.CLASSICO },
    Buyer("Fazendeiro", "procura picape e SUV", 0.3, 1.10) { it.cat == Cat.PICAPE || it.cat == Cat.SUV },
    Buyer("Fã de esportivos", "paga bem por esportivo tunado", 1.5, 1.08) { it.cat == Cat.ESPORTIVO },
)

class MarketEvent(val title: String, val text: String, val all: Double, val cats: Map<Cat, Double> = emptyMap())

val EVENTS = listOf(
    MarketEvent("📉 Crise de crédito", "financiamento travou, ninguém compra", 0.88),
    MarketEvent("📈 Feirão de carros", "movimento forte nas lojas", 1.08),
    MarketEvent("⛽ Gasolina nas alturas", "SUV e picape caem, popular sobe", 1.0,
        mapOf(Cat.SUV to 0.88, Cat.PICAPE to 0.90, Cat.POPULAR to 1.06)),
    MarketEvent("🌾 Safra recorde", "picape e SUV em alta no campo", 1.0, mapOf(Cat.PICAPE to 1.15, Cat.SUV to 1.06)),
    MarketEvent("💵 Dólar disparou", "esportivos e importados mais caros", 1.0, mapOf(Cat.ESPORTIVO to 1.15, Cat.SUV to 1.05)),
    MarketEvent("🚗 Encontro de antigos", "clássicos valorizados", 1.0, mapOf(Cat.CLASSICO to 1.18)),
    MarketEvent("🧾 Época de IPVA", "muita gente vendendo, preços caem", 0.94),
)

/** Sazonalidade por mês (jan = IPVA, dez = 13º salário). */
val SEASON = listOf(0.95, 0.98, 1.0, 1.0, 1.0, 1.0, 1.02, 1.0, 1.0, 1.0, 1.01, 1.04)

val YARD_NAMES = listOf("Ferro Velho do Zé", "Desmanche Central", "Pátio Premium", "Sucata do Beto", "Pátio do Rodrigo")
val YARD_DESC = listOf(
    "Carros baratos e batidos (até ~R$ 60 mil de valor)",
    "De tudo um pouco (R$ 20 mil a R$ 160 mil)",
    "Esportivos, SUVs e importados (a partir de R$ 100 mil)",
    "Lataria barata e história esquisita (até ~R$ 40 mil)",
    "Carros honestos de meio de faixa (R$ 40 mil a R$ 130 mil)",
)

data class OwnedCar(
    val id: Int,
    val model: Int,
    val year: Int,
    val color: Int,
    val cond: List<Int>,
    val tuning: List<String>,
    val paid: Int,
    val spent: Int = 0,
)

data class YardCar(
    val id: Int,
    val model: Int,
    val year: Int,
    val color: Int,
    val cond: List<Int>,
    val price: Int,
)

class Offer(val buyer: String, val note: String, val price: Int)

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

fun brl(v: Int): String = "R$ " + String.format(PT_BR, "%,d", v)

fun roundTo50(v: Double): Int = max(50, (v / 50.0).roundToInt() * 50)

fun baseValue(model: Int, year: Int): Double {
    val m = CATALOG[model]
    val f = if (m.cat == Cat.CLASSICO) 1.0 else max(0.55, 1.0 - 0.03 * (m.to - year))
    return m.base * f
}

fun condFactor(cond: List<Int>): Double {
    var w = 0.0
    for (i in cond.indices) w += cond[i] * PART_WEIGHT[i]
    // curva convexa: carro ruim vale muito pouco; carro inteiro vale o preço cheio
    var f = 0.10 + 0.90 * (w / 100.0).pow(1.6)
    if (cond[0] < 20) f *= 0.75 // motor fundido: só comprador de sucata
    return f
}

fun tuningPct(ids: List<String>): Double =
    ids.distinct().sumOf { id -> TUNINGS.firstOrNull { it.id == id }?.valuePct ?: 0.0 }

class GameState(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ferrovelho", Context.MODE_PRIVATE)

    var money by mutableStateOf(START_MONEY)
    var day by mutableStateOf(1)
    var market by mutableStateOf(1.0)
    var minutes by mutableStateOf(8 * 60)
    var startMillis by mutableStateOf(System.currentTimeMillis())
    var trend by mutableStateOf(0.0)
    var catMkt by mutableStateOf(mapOf<String, Double>())
    var eventIdx by mutableStateOf(-1)
    var eventLeft by mutableStateOf(0)
    var history by mutableStateOf(listOf(1.0))
    var slots by mutableStateOf(4)
    var garage by mutableStateOf(listOf<OwnedCar>())
    var yards by mutableStateOf(listOf<List<YardCar>>())
    var message by mutableStateOf("")
    var sold by mutableStateOf(0)
    var totalProfit by mutableStateOf(0)
    var meetDay by mutableStateOf(0)    // último dia em que participou do encontro de carros
    var meetWins by mutableStateOf(0)   // quantas vezes ficou em 1º lugar
    var meetBest by mutableStateOf(0)   // melhor colocação (0 = nunca participou)
    var hunger by mutableStateOf(85.0)  // 100 = satisfeito, 0 = morrendo de fome
    var thirst by mutableStateOf(85.0)  // 100 = hidratado, 0 = morrendo de sede
    var ownShop by mutableStateOf(false) // empresa própria: oficina com desconto e aberta 24h
    var companies by mutableStateOf(setOf<Int>())              // empresas no mapa: 0 revenda, 1 imobiliária
    var houses by mutableStateOf(listOf<House>())              // imóveis da imobiliária
    var houseMarket by mutableStateOf(listOf<House>())         // casas que o corretor oferece hoje
    var stock by mutableStateOf(mapOf<String, Int>())          // "c<id>" / "h<id>" -> preço pedido na loja
    var hSold by mutableStateOf(0)                             // casas vendidas
    var houseSeq = 1
    var nomes by mutableStateOf(mapOf<String, String>())   // nomes escolhidos: "e0" empresa, "l0" loja, "o" oficina
    var lojas by mutableStateOf(mapOf<Int, Int>())       // terreno -> tipo de loja
    var lojaPreco by mutableStateOf(mapOf<Int, Int>())   // terreno -> 0 barato, 1 normal, 2 caro
    var lojaUltimo by mutableStateOf(mapOf<Int, Int>())  // terreno -> lucro do último dia
    var houseIdx by mutableStateOf(1.0)      // mercado imobiliário (1.0 = normal)
    var houseTrend = 0.0
    var debtDays by mutableStateOf(0)        // dias seguidos no vermelho
    var bankrupt by mutableStateOf(false)
    var energy by mutableStateOf(100.0)      // 100 = descansado. Sono NUNCA trava o relógio: só deixa o personagem mais lento
    var careerXp by mutableStateOf(mapOf<String, Int>())     // experiência por profissão
    var careerRank by mutableStateOf(mapOf<String, Int>())   // cargo atual por profissão (0 = iniciante)
    var careerTasks by mutableStateOf(mapOf<String, Int>())  // serviços concluídos por profissão
    var careerEarned by mutableStateOf(0)                    // total ganho trabalhando
    var shopRevenue by mutableStateOf(0)                     // receita dos consertos feitos na Ferrovelho Motors
    var shift by mutableStateOf<Shift?>(null)                // turno em andamento (não é salvo)
    var heading by mutableStateOf<String?>(null)             // profissão marcada: seta indica o local de trabalho

    /** Desconto da empresa própria em reparos, tuning e pintura. */
    val shopDisc: Double get() = if (ownShop) 0.0 else 1.0   // oficina própria: peças, tuning e pintura de graça
    val starving: Boolean get() = hunger < 15.0 || thirst < 15.0
    val tired: Boolean get() = energy < 15.0

    private var nextId = 1
    private var seed = Random.nextInt()

    val slotCost: Int get() = 15000 * (slots - 3)

    // ------------------------------------------------------------ data / hora / mercado

    private fun cal(): Calendar = Calendar.getInstance().apply {
        timeInMillis = startMillis
        add(Calendar.DAY_OF_YEAR, day - 1)
    }

    fun dateText(): String =
        (if (minutes < 6 * 60 || minutes >= 19 * 60) "🌙 " else "☀️ ") +
            SimpleDateFormat("EEE, dd/MM/yyyy", PT_BR).format(cal().time) +
            " • " + String.format(PT_BR, "%02d:%02d", minutes / 60, minutes % 60)

    /** Minutos desde o começo do jogo (sobe sempre, nunca volta): serve de relógio absoluto pra prazos e turnos. */
    fun absMinutes(): Int = (day - 1) * DAY_MIN + minutes

    /** Dia da semana (0 = domingo ... 6 = sábado). */
    fun weekday(): Int = cal().get(Calendar.DAY_OF_WEEK) - 1

    /** Avança o relógio. Passou das 23:59 -> 00:00 do dia seguinte (dia/mês/ano corretos), sem precisar dormir. */
    private fun advance(min: Int) {
        var left = min
        while (left > 0) {
            val room = DAY_MIN - minutes
            if (left >= room) {
                left -= room
                minutes = 0
                rollDay()
            } else {
                minutes += left
                left = 0
            }
        }
    }

    private fun tick(min: Int) {
        if (min <= 0) return
        advance(min)
        hunger = (hunger - min * 0.08).coerceAtLeast(0.0)
        thirst = (thirst - min * 0.11).coerceAtLeast(0.0)
        energy = (energy - min * 0.05).coerceAtLeast(0.0)
    }

    fun spendTime(min: Int) = tick(min)

    /** Relógio andando sozinho: chamado a cada segundo pela UI. Nunca para (nem de madrugada, nem trabalhando). */
    fun clockTick() { tick(2) }

    val event: MarketEvent? get() = EVENTS.getOrNull(eventIdx)

    fun marketIndex(): Double = market * SEASON[cal().get(Calendar.MONTH)] * (event?.all ?: 1.0)

    fun marketFor(cat: Cat): Double =
        marketIndex() * (catMkt[cat.name] ?: 1.0) * (event?.cats?.get(cat) ?: 1.0)

    fun trendArrow(): String {
        val h = history
        if (h.size < 2) return "▬"
        val d = h.last() - h[h.size - 2]
        return if (d > 0.004) "▲" else if (d < -0.004) "▼" else "▬"
    }

    private fun stepMarket(): String {
        val r = Random.Default
        trend = trend * 0.8 + (r.nextDouble() - 0.5) * 0.04
        market = (market + (1.0 - market) * 0.04 + trend).coerceIn(0.75, 1.30)
        catMkt = Cat.values().associate { c ->
            val v = catMkt[c.name] ?: 1.0
            c.name to (v + (1.0 - v) * 0.08 + (r.nextDouble() - 0.5) * 0.05).coerceIn(0.8, 1.25)
        }
        var news = ""
        if (eventIdx >= 0) {
            eventLeft -= 1
            if (eventLeft <= 0) { eventIdx = -1; news = "O mercado se acalmou." }
        }
        if (eventIdx < 0 && r.nextDouble() < 0.07) {
            eventIdx = r.nextInt(EVENTS.size)
            eventLeft = r.nextInt(4, 10)
            news = "${EVENTS[eventIdx].title}: ${EVENTS[eventIdx].text}"
        }
        history = (history + marketIndex()).takeLast(30)
        return news
    }

    // ------------------------------------------------------------ novo jogo / dia

    fun newGame() {
        money = START_MONEY
        day = 1
        market = 1.0
        minutes = 8 * 60
        startMillis = System.currentTimeMillis()
        trend = 0.0
        catMkt = emptyMap()
        eventIdx = -1
        eventLeft = 0
        history = listOf(1.0)
        slots = 4
        garage = emptyList()
        sold = 0
        totalProfit = 0
        meetDay = 0
        meetWins = 0
        meetBest = 0
        hunger = 85.0
        thirst = 85.0
        ownShop = false
        companies = emptySet()
        houses = emptyList()
        stock = emptyMap()
        hSold = 0
        houseSeq = 1
        nomes = emptyMap()
        lojas = emptyMap()
        lojaPreco = emptyMap()
        lojaUltimo = emptyMap()
        houseIdx = 1.0
        houseTrend = 0.0
        debtDays = 0
        bankrupt = false
        energy = 100.0
        careerXp = emptyMap(); careerRank = emptyMap(); careerTasks = emptyMap()
        careerEarned = 0; shopRevenue = 0; shift = null; heading = null
        refreshHouses()
        nextId = 1
        seed = Random.nextInt()
        yards = genYards(Random(System.nanoTime()))
        message = "Novo jogo! Você tem ${brl(START_MONEY)}. Dá uma olhada no ferro velho"
        save()
    }

    /** Tudo que acontece uma vez por dia, exatamente à meia-noite: mercado, ferros-velhos, contas, lojas, empresas. */
    private fun rollDay() {
        day += 1
        val news = stepMarket()
        yards = genYards(Random(System.nanoTime()))
        var msg = "Dia $day: chegaram carros novos nos ferros-velhos."
        if (ownShop) {
            val inc = Random.nextInt(300, 900)
            money += inc
            shopRevenue += inc
            msg += " 🔧 A Ferrovelho Motors rendeu ${brl(inc)} de serviços."
        }
        if (news.isNotEmpty()) msg += " 📰 $news"
        val houseNews = stepHouses()
        if (houseNews.isNotEmpty()) msg += " 🏘️ $houseNews"
        val bills = dailyBills()
        if (bills > 0) { money -= bills; msg += " 💸 Despesas das empresas: ${brl(bills)}." }
        val lojaMsg = stepLojas()
        if (lojaMsg.isNotEmpty()) msg += " $lojaMsg"
        if (money < 0) {
            money = (money * 1.01).toInt()   // juros do banco sobre a dívida
            debtDays += 1
            msg += " 🏦 Você está no vermelho (${brl(money)}) há $debtDays dia(s)."
            if (debtDays >= 5 || money < -150_000) bankrupt = true
        } else {
            debtDays = 0
        }
        if (garage.isEmpty() && houses.isEmpty() && companies.isEmpty() && money in 0..4999) {
            money = 5000
            msg += " Seu tio emprestou R$ 5.000 pra você recomeçar."
        }
        refreshHouses()
        message = msg
        save()
    }

    /**
     * Dormir: avança o relógio de verdade até as 8h (madrugada -> mesmo dia; antes da meia-noite -> dia seguinte),
     * descansa o personagem e sai do trabalho. A passagem do tempo (e o calendário) funcionam com ou sem sono.
     */
    fun nextDay() {
        val wake = 8 * 60
        val mins = if (minutes < wake) wake - minutes else DAY_MIN - minutes + wake
        shift = null
        heading = null
        advance(mins)
        energy = 100.0
        // durante a noite o personagem fica sem comer: acorda com fome, mas não morrendo
        hunger = (hunger - 25.0).coerceAtLeast(25.0.coerceAtMost(hunger))
        thirst = (thirst - 20.0).coerceAtLeast(25.0.coerceAtMost(thirst))
        save()
    }

    private fun genYards(rnd: Random): List<List<YardCar>> = List(5) { yi ->
        val lo: Int
        val hi: Int
        val n: Int
        when (yi) {
            0 -> { lo = 0; hi = 60000; n = 5 }
            1 -> { lo = 20000; hi = 160000; n = 5 }
            2 -> { lo = 100000; hi = Int.MAX_VALUE; n = 4 }
            3 -> { lo = 0; hi = 40000; n = 4 }
            else -> { lo = 40000; hi = 130000; n = 4 }
        }
        val mid = if (hi == Int.MAX_VALUE) lo else (lo + hi) / 2
        val pool = CATALOG.indices.filter { CATALOG[it].base in lo..hi }
            .ifEmpty { CATALOG.indices.sortedBy { abs(CATALOG[it].base - mid) }.take(6) }
            // modelos com desenho próprio (brasileiros e luxo) aparecem 4x mais
            .flatMap { i -> List(if (CATALOG[i].body.pk >= 0) 4 else 1) { i } }
        List(n) {
            val mi = pool[rnd.nextInt(pool.size)]
            val m = CATALOG[mi]
            val year = rnd.nextInt(m.from, m.to + 1)
            val condMin = if (yi == 2) 10 else 5
            val condMax = if (yi == 2) 56 else 51
            val cond = List(5) { rnd.nextInt(condMin, condMax) }
            val price = roundTo50(baseValue(mi, year) * condFactor(cond) * marketFor(m.cat) * rnd.nextDouble(0.55, 0.80))
            YardCar(nextId++, mi, year, rnd.nextInt(PAINTS.size), cond, price)
        }
    }

    // ------------------------------------------------------------ compra

    fun yardValue(y: YardCar): Int =
        (baseValue(y.model, y.year) * condFactor(y.cond) * marketFor(CATALOG[y.model].cat)).toInt()

    fun buy(yardIdx: Int, y: YardCar) {
        if (garage.size >= slots) { message = "Garagem cheia! Venda um carro ou compre mais uma vaga."; return }
        if (y.price > money) { message = "Dinheiro insuficiente."; return }
        money -= y.price
        tick(30)
        garage = garage + OwnedCar(y.id, y.model, y.year, y.color, y.cond, emptyList(), y.price)
        yards = yards.mapIndexed { i, l -> if (i == yardIdx) l.filter { it.id != y.id } else l }
        message = "Comprou ${CATALOG[y.model].fullName} ${y.year} por ${brl(y.price)}. Bora arrumar!"
        save()
    }

    /** Carro zero da concessionária. */
    fun buyNew(model: Int, color: Int, price: Int) {
        if (garage.size >= slots) { message = "Garagem cheia! Venda um carro ou compre mais uma vaga."; return }
        if (price > money) { message = "Dinheiro insuficiente."; return }
        money -= price
        tick(30)
        garage = garage + OwnedCar(nextId++, model, CATALOG[model].to, color, List(5) { 100 }, emptyList(), price)
        message = "Comprou um ${CATALOG[model].fullName} zero!"
        save()
    }

    fun deliver(carId: Int, pay: Int): Boolean {
        if (garage.none { it.id == carId }) return false
        garage = garage.filter { it.id != carId }
        money += pay
        sold += 1
        tick(30); save()
        return true
    }

    fun winCar(model: Int, year: Int, color: Int, cond: List<Int>, price: Int): Boolean {
        if (garage.size >= slots) { message = "Garagem cheia!"; return false }
        if (price > money) return false
        money -= price
        garage = garage + OwnedCar(nextId++, model, year, color, cond, emptyList(), price)
        tick(60); save()
        return true
    }

    fun wash(carId: Int): Boolean {
        if (money < 80) return false
        money -= 80
        garage = garage.map { c -> if (c.id != carId) c else c.copy(cond = c.cond.mapIndexed { i, v -> if (i == 1 || i == 3) minOf(100, v + 3) else v }) }
        tick(20); save()
        return true
    }

    fun buySlot() {
        val c = slotCost
        if (c > money) { message = "Uma vaga nova custa ${brl(c)}."; return }
        money -= c
        slots += 1
        message = "Mais uma vaga na garagem! Agora são $slots."
        save()
    }

    // ------------------------------------------------------------ oficina

    private fun update(id: Int, f: (OwnedCar) -> OwnedCar) {
        garage = garage.map { if (it.id == id) f(it) else it }
    }

    fun repairCost(car: OwnedCar, part: Int, to: Int): Int {
        val pts = max(0, to.coerceAtMost(MAX_COND) - car.cond[part])
        return (pts * baseValue(car.model, car.year) * PART_COST[part] * shopDisc).roundToInt()
    }

    fun repair(carId: Int, part: Int, to: Int) {
        val car = garage.firstOrNull { it.id == carId } ?: return
        val target = to.coerceAtMost(MAX_COND)
        if (target <= car.cond[part]) return
        val cost = repairCost(car, part, target)
        if (cost > money) { message = "Dinheiro insuficiente."; return }
        money -= cost
        tick(30)
        update(carId) {
            val l = it.cond.toMutableList()
            l[part] = target
            it.copy(cond = l, spent = it.spent + cost)
        }
        save()
    }

    /** Custo das peças de UMA tentativa do minigame (metade do preço de +10 pontos). */
    fun mechanicCost(car: OwnedCar, part: Int): Int =
        (repairCost(car, part, car.cond[part] + 10) * 0.5).roundToInt().let { if (ownShop) 0 else it.coerceAtLeast(20) }

    /** Resultado de uma tentativa do minigame: cobra as peças e aplica os pontos ganhos (0 se errou). */
    fun mechanicTry(carId: Int, part: Int, pts: Int): Boolean {
        val car = garage.firstOrNull { it.id == carId } ?: return false
        if (car.cond[part] >= MAX_COND) return false
        val cost = mechanicCost(car, part)
        if (cost > money) { message = "Sem dinheiro pras peças (${brl(cost)})."; return false }
        money -= cost
        tick(20)
        update(carId) {
            val l = it.cond.toMutableList()
            l[part] = (l[part] + pts).coerceAtMost(MAX_COND)
            it.copy(cond = l, spent = it.spent + cost)
        }
        save()
        return true
    }

    fun buildShop() {
        if (ownShop) return
        if (money < SHOP_COST) { message = "Montar a empresa custa ${brl(SHOP_COST)}."; return }
        money -= SHOP_COST
        ownShop = true
        message = "A Ferrovelho Motors é sua! Peças, tuning e pintura de graça e oficina aberta 24h."
        save()
    }

    /** Compra comida/bebida. Retorna true se deu certo. */
    fun eat(f: Food): Boolean {
        if (f.price > money) { message = "Sem dinheiro pra ${f.name} (${brl(f.price)})."; return false }
        money -= f.price
        tick(f.minutes)
        hunger = (hunger + f.hunger).coerceAtMost(100.0)
        thirst = (thirst + f.thirst).coerceAtMost(100.0)
        save()
        return true
    }

    fun repairAllCost(car: OwnedCar): Int = PART_NAMES.indices.sumOf { repairCost(car, it, MAX_COND) }

    fun repairAll(carId: Int) {
        val car = garage.firstOrNull { it.id == carId } ?: return
        val cost = repairAllCost(car)
        if (car.cond.all { it >= MAX_COND }) return
        if (cost > money) { message = "Dinheiro insuficiente pra reparar tudo (${brl(cost)})."; return }
        money -= cost
        tick(120)
        update(carId) { it.copy(cond = List(5) { MAX_COND }, spent = it.spent + cost) }
        message = if (cost == 0) "Carro 100% revisado (de graça, a oficina é sua)." else "Carro 100% revisado por ${brl(cost)}."
        save()
    }

    fun tuningPrice(car: OwnedCar, t: Tuning): Int {
        if (ownShop) return 0   // (antes: roundTo50 nunca devolvia 0 e a oficina própria cobrava R$ 50 por peça "grátis")
        return roundTo50(max(t.minPrice.toDouble(), baseValue(car.model, car.year) * t.pricePct))
    }

    /** Quanto o valor de mercado do carro sobe com essa peça (já descontando a curva de condição). */
    fun tuningGain(car: OwnedCar, t: Tuning): Int {
        if (t.id in car.tuning) return 0
        val before = marketValue(car)
        val after = marketValue(car.copy(tuning = car.tuning + t.id))
        return after - before
    }

    /**
     * Instala uma peça NESTE carro (carId). Só cobra se a peça for mesmo instalada: tudo acontece de uma vez,
     * a peça entra na lista do carro certo e é salva junto com o carro.
     */
    fun install(carId: Int, t: Tuning) {
        val car = garage.firstOrNull { it.id == carId } ?: return
        if (t.id in car.tuning) return
        tuneBlock(CATALOG[car.model], t)?.let { message = "${t.name}: $it."; return }
        val price = tuningPrice(car, t)
        if (price > money) { message = "Dinheiro insuficiente."; return }
        val before = marketValue(car)
        money -= price
        update(carId) { it.copy(tuning = (it.tuning + t.id).distinct(), spent = it.spent + price) }
        tick(90)
        val after = garage.firstOrNull { it.id == carId }?.let { marketValue(it) } ?: before
        val gain = after - before
        message = (if (price == 0) "Instalou ${t.name} (grátis, a oficina é sua)." else "Instalou ${t.name} por ${brl(price)}.") +
            (if (gain > 0) " O carro valorizou ${brl(gain)}." else "")
        save()
    }

    fun paintCost(car: OwnedCar): Int =
        if (ownShop) 0 else roundTo50(max(1200.0, baseValue(car.model, car.year) * 0.025))

    fun paint(carId: Int, colorIdx: Int) {
        val car = garage.firstOrNull { it.id == carId } ?: return
        if (car.color == colorIdx) return
        val cost = paintCost(car)
        if (cost > money) { message = "Pintura custa ${brl(cost)}."; return }
        money -= cost
        tick(120)
        update(carId) { it.copy(color = colorIdx, spent = it.spent + cost) }
        message = if (cost == 0) "Pintou de ${PAINTS[colorIdx].first} (grátis, a oficina é sua)." else "Pintou de ${PAINTS[colorIdx].first} por ${brl(cost)}."
        save()
    }

    // ------------------------------------------------------------ venda

    fun marketValue(car: OwnedCar): Int =
        (baseValue(car.model, car.year) * condFactor(car.cond) * (1.0 + tuningPct(car.tuning) * 0.8) * marketFor(CATALOG[car.model].cat)).toInt()

    fun offers(car: OwnedCar): List<Offer> {
        val m = CATALOG[car.model]
        val rnd = Random(seed.toLong() * 1_000_003L + day * 7_919L + car.id)
        val bv = baseValue(car.model, car.year)
        val cf = condFactor(car.cond)
        val tp = tuningPct(car.tuning)
        val mk = marketFor(m.cat)
        val buyers = BUYERS.filter { it.ok(m) && !(cf < 0.45 && it.name == "Pai de família") }.shuffled(rnd).take(3)
        return buyers.map { b ->
            val v = bv * cf * (1.0 + tp * b.tuneMult) * b.mult * mk * (0.96 + rnd.nextDouble() * 0.08)
            Offer(b.name, b.note, roundTo50(v))
        }.sortedByDescending { it.price }
    }

    fun sell(carId: Int, o: Offer) {
        val car = garage.firstOrNull { it.id == carId } ?: return
        val profit = o.price - car.paid - car.spent
        money += o.price
        tick(30)
        sold += 1
        totalProfit += profit
        garage = garage.filter { it.id != carId }
        val name = CATALOG[car.model].fullName
        message = if (profit >= 0) {
            "Vendeu $name por ${brl(o.price)} — lucro de ${brl(profit)} 💰"
        } else {
            "Vendeu $name por ${brl(o.price)} — prejuízo de ${brl(-profit)} 😬"
        }
        save()
    }

    // ------------------------------------------------------------ salvar / carregar

    fun save() {
        val o = JSONObject()
        o.put("money", money)
        o.put("day", day)
        o.put("market", market)
        o.put("slots", slots)
        o.put("sold", sold)
        o.put("profit", totalProfit)
        o.put("meetDay", meetDay)
        o.put("meetWins", meetWins)
        o.put("meetBest", meetBest)
        o.put("hunger", hunger)
        o.put("thirst", thirst)
        o.put("ownShop", ownShop)
        o.put("companies", JSONArray().also { a -> companies.forEach { a.put(it) } })
        o.put("houseSeq", houseSeq)
        o.put("hSold", hSold)
        o.put("nomes", JSONObject().also { j -> nomes.forEach { (k, v) -> j.put(k, v) } })
        o.put("lojas", lojas.toJsonMap())
        o.put("lojaPreco", lojaPreco.toJsonMap())
        o.put("lojaUltimo", lojaUltimo.toJsonMap())
        o.put("houseIdx", houseIdx)
        o.put("houseTrend", houseTrend)
        o.put("debtDays", debtDays)
        o.put("bankrupt", bankrupt)
        o.put("energy", energy)
        o.put("careerXp", careerXp.toJsonStrMap())
        o.put("careerRank", careerRank.toJsonStrMap())
        o.put("careerTasks", careerTasks.toJsonStrMap())
        o.put("careerEarned", careerEarned)
        o.put("shopRevenue", shopRevenue)
        o.put("houses", JSONArray().also { a -> houses.forEach { a.put(it.toJson()) } })
        o.put("houseMkt", JSONArray().also { a -> houseMarket.forEach { a.put(it.toJson()) } })
        o.put("stock", JSONObject().also { j -> stock.forEach { (k, v) -> j.put(k, v) } })
        o.put("nextId", nextId)
        o.put("seed", seed)
        o.put("minutes", minutes)
        o.put("start", startMillis)
        o.put("trend", trend)
        o.put("eventIdx", eventIdx)
        o.put("eventLeft", eventLeft)
        o.put("history", JSONArray().also { a -> history.forEach { a.put(it) } })
        o.put("cat", JSONObject().also { j -> catMkt.forEach { (k, v) -> j.put(k, v) } })
        val g = JSONArray()
        garage.forEach { g.put(it.toJson()) }
        o.put("garage", g)
        val ys = JSONArray()
        yards.forEach { list ->
            val a = JSONArray()
            list.forEach { a.put(it.toJson()) }
            ys.put(a)
        }
        o.put("yards", ys)
        prefs.edit().putString("save", o.toString()).apply()
    }

    fun load() {
        val s = prefs.getString("save", null)
        if (s == null) {
            newGame()
            return
        }
        try {
            val o = JSONObject(s)
            money = o.getInt("money")
            day = o.getInt("day")
            market = o.getDouble("market")
            slots = o.getInt("slots")
            sold = o.getInt("sold")
            totalProfit = o.getInt("profit")
            meetDay = o.optInt("meetDay", 0)
            meetWins = o.optInt("meetWins", 0)
            meetBest = o.optInt("meetBest", 0)
            hunger = o.optDouble("hunger", 85.0)
            thirst = o.optDouble("thirst", 85.0)
            ownShop = o.optBoolean("ownShop", false)
            nextId = o.getInt("nextId")
            seed = o.getInt("seed")
            minutes = o.optInt("minutes", 8 * 60)
            startMillis = o.optLong("start", System.currentTimeMillis())
            trend = o.optDouble("trend", 0.0)
            eventIdx = o.optInt("eventIdx", -1)
            eventLeft = o.optInt("eventLeft", 0)
            history = o.optJSONArray("history")?.let { a -> List(a.length()) { a.getDouble(it) } } ?: listOf(market)
            catMkt = o.optJSONObject("cat")?.let { j -> j.keys().asSequence().associateWith { j.getDouble(it) } } ?: emptyMap()
            val g = o.getJSONArray("garage")
            garage = List(g.length()) { g.getJSONObject(it).toOwned() }
            val ys = o.getJSONArray("yards")
            yards = List(ys.length()) { yi ->
                val a = ys.getJSONArray(yi)
                List(a.length()) { a.getJSONObject(it).toYard() }
            }
            if (yards.size < 3) throw IllegalStateException("save antigo")
            if (yards.size < 5) yards = yards + genYards(Random(System.nanoTime())).drop(yards.size)
            companies = o.optJSONArray("companies")?.let { a -> List(a.length()) { a.getInt(it) }.toSet() } ?: emptySet()
            houseSeq = o.optInt("houseSeq", 1)
            hSold = o.optInt("hSold", 0)
            nomes = o.optJSONObject("nomes")?.let { j -> j.keys().asSequence().associateWith { j.getString(it) } } ?: emptyMap()
            lojas = o.optJSONObject("lojas").toIntMap()
            lojaPreco = o.optJSONObject("lojaPreco").toIntMap()
            lojaUltimo = o.optJSONObject("lojaUltimo").toIntMap()
            houseIdx = o.optDouble("houseIdx", 1.0)
            houseTrend = o.optDouble("houseTrend", 0.0)
            debtDays = o.optInt("debtDays", 0)
            bankrupt = o.optBoolean("bankrupt", false)
            energy = o.optDouble("energy", 100.0)
            careerXp = o.optJSONObject("careerXp").toStrIntMap()
            careerRank = o.optJSONObject("careerRank").toStrIntMap()
            careerTasks = o.optJSONObject("careerTasks").toStrIntMap()
            careerEarned = o.optInt("careerEarned", 0)
            shopRevenue = o.optInt("shopRevenue", 0)
            houses = o.optJSONArray("houses")?.let { a -> List(a.length()) { a.getJSONObject(it).toHouse() } } ?: emptyList()
            houseMarket = o.optJSONArray("houseMkt")?.let { a -> List(a.length()) { a.getJSONObject(it).toHouse() } } ?: emptyList()
            stock = o.optJSONObject("stock")?.let { j -> j.keys().asSequence().associateWith { j.getInt(it) } } ?: emptyMap()
            if (houseMarket.isEmpty()) refreshHouses()
            message = ""
        } catch (e: Exception) {
            newGame()
        }
    }
}

private fun JSONArray.ints(): List<Int> = List(length()) { getInt(it) }
private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }
private fun List<Int>.toJsonArray(): JSONArray = JSONArray().also { a -> forEach { a.put(it) } }
private fun List<String>.toJsonArrayS(): JSONArray = JSONArray().also { a -> forEach { a.put(it) } }

private fun OwnedCar.toJson(): JSONObject = JSONObject()
    .put("id", id).put("model", model).put("year", year).put("color", color)
    .put("cond", cond.toJsonArray()).put("tuning", tuning.toJsonArrayS())
    .put("paid", paid).put("spent", spent)

private fun JSONObject.toOwned(): OwnedCar = OwnedCar(
    getInt("id"), getInt("model"), getInt("year"), getInt("color"),
    getJSONArray("cond").ints(), getJSONArray("tuning").strings(),
    getInt("paid"), getInt("spent"),
)

private fun YardCar.toJson(): JSONObject = JSONObject()
    .put("id", id).put("model", model).put("year", year).put("color", color)
    .put("cond", cond.toJsonArray()).put("price", price)

private fun JSONObject.toYard(): YardCar = YardCar(
    getInt("id"), getInt("model"), getInt("year"), getInt("color"),
    getJSONArray("cond").ints(), getInt("price"),
)

private fun House.toJson(): JSONObject = JSONObject()
    .put("id", id).put("name", name).put("hood", hood).put("value", value)
    .put("cond", cond).put("paid", paid).put("spent", spent)

private fun JSONObject.toHouse(): House = House(
    getInt("id"), getString("name"), getString("hood"), getInt("value"),
    getInt("cond"), getInt("paid"), optInt("spent", 0),
)

private fun Map<String, Int>.toJsonStrMap(): JSONObject = JSONObject().also { j -> forEach { (k, v) -> j.put(k, v) } }

private fun JSONObject?.toStrIntMap(): Map<String, Int> =
    if (this == null) emptyMap() else keys().asSequence().associateWith { getInt(it) }

private fun Map<Int, Int>.toJsonMap(): JSONObject = JSONObject().also { j -> forEach { (k, v) -> j.put(k.toString(), v) } }

private fun JSONObject?.toIntMap(): Map<Int, Int> =
    if (this == null) emptyMap() else keys().asSequence().associate { it.toInt() to getInt(it) }
