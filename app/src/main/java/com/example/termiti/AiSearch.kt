package com.example.termiti

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.util.Log
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/**
 * Soupeř „Mistr“: naučená AI, která zkouší tahy dopředu (tools/ai/dohra.js). Běží jako JavaScript ve skrytém
 * WebView – přesně ten kód a pravidla, na kterých se učila a měřila (assets/ai, skládá tools/ai/telefon.js).
 * WebView má vlastní proces, takže výpočet nebrzdí obrazovku. Když cokoli selže nebo se nestihne,
 * [choose] vrátí null a zahraje [aiChooseAction].
 */
object AiSearch {
    private const val TAG = "AiSearch"
    /** Nejdelší přemýšlení nad jedním tahem; pak rozhodne to, co AI stihla spočítat. Jasné tahy rozhodne hned, déle počítá jen těsné. */
    private const val THINK_MS = 4500
    /** Pojistka: po této době se na WebView nečeká (první tah zahrnuje i načtení sítí). */
    private const val GIVE_UP_MS = 10_000L

    @SuppressLint("StaticFieldLeak")   // drží jen applicationContext
    private var web: WebView? = null
    private var ready = CompletableDeferred<Boolean>()

    /** Připraví WebView a sítě dopředu, ať první tah nečeká. Smí se volat opakovaně. */
    suspend fun warmUp(context: Context): Boolean = withContext(Dispatchers.Main) {
        if (web == null) runCatching { start(context.applicationContext) }.onFailure { Log.w(TAG, "WebView nejde spustit", it); drop() }
        ready.await()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun start(app: Context) {
        ready = CompletableDeferred()
        val t0 = System.currentTimeMillis()
        val w = WebView(app)
        web = w
        w.settings.javaScriptEnabled = true
        w.settings.blockNetworkLoads = true
        if (Build.VERSION.SDK_INT >= 26) w.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
        w.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                view.evaluateJavascript("try{AI.priprav()}catch(e){'chyba '+e}") { r ->
                    val ok = r != null && r != "null" && !r.startsWith("\"chyba")
                    Log.i(TAG, "připraveno=$ok $r za ${System.currentTimeMillis() - t0} ms")
                    ready.complete(ok)
                }
            }
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail?): Boolean {
                Log.w(TAG, "proces WebView skončil"); drop(); return true   // jinak by spadla celá aplikace
            }
        }
        w.loadUrl("file:///android_asset/ai/index.html")
    }

    private fun drop() { web?.let { runCatching { it.destroy() } }; web = null; ready.complete(false) }

    private suspend fun eval(js: String): String? {
        val out = CompletableDeferred<String?>()
        withContext(Dispatchers.Main) { web?.evaluateJavascript(js) { out.complete(it) } ?: out.complete(null) }
        return out.await()
    }

    /** Tah AI, nebo null, když se nepovedlo (zahraje běžná AI). */
    suspend fun choose(
        context: Context, ai: PlayerState, player: PlayerState, game: GameState, allCards: List<Card>, superRandom: Boolean,
        canDiscard: Boolean, playedThisTurn: Boolean, playerWaited: Boolean
    ): AiAction? = runCatching {
        val raw = withTimeoutOrNull(GIVE_UP_MS) {
            if (!warmUp(context)) return@withTimeoutOrNull null
            val pos = AiSearchCodec.position(ai, player, game, allCards, superRandom, canDiscard, playedThisTurn, playerWaited, THINK_MS)
            eval("try{AI.tah($pos)}catch(e){({t:'X',id:String(e&&e.stack||e)})}")
        }
        if (raw == null || raw == "null") { Log.w(TAG, "bez odpovědi"); return@runCatching null }
        val o = JSONObject(raw)
        val id = o.optString("id")
        Log.i(TAG, "tah ${o.optString("t")} $id za ${o.optInt("ms")} ms, dohrání ${o.optInt("n")}")
        when (o.optString("t")) {
            "E"  -> AiAction.Wait
            "P"  -> ai.hand.firstOrNull { it.id == id && (it.isXCost || (ai.resources[it.costType] ?: 0) >= it.effectiveCost) }?.let { AiAction.Play(it) }
            "D"  -> if (canDiscard) ai.hand.firstOrNull { it.id == id }?.let { AiAction.Discard(it) } else null
            else -> null
        }.also { if (it == null) Log.w(TAG, "neplatný tah $raw") }
    }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; Log.w(TAG, "chyba", it) }.getOrNull()

    /** Měření rychlosti v telefonu: časy [n] tahů ze hry AI proti sobě (po částech, ať je co číst v logu). */
    suspend fun bench(context: Context, n: Int) {
        if (!warmUp(context)) { Log.w(TAG, "bench: nepřipraveno"); return }
        val all = mutableListOf<Double>()
        while (all.size < n) {
            val a = JSONArray(eval("AI.test(10)") ?: return)
            for (i in 0 until a.length()) all += a.getDouble(i)
            val s = all.sorted()
            Log.i(TAG, "bench n=${s.size} medián=${s[s.size / 2]} p90=${s[s.size * 9 / 10]} max=${s.last()} průměr=${"%.0f".format(s.average())} ms")
        }
        Log.i(TAG, "bench hotovo")
    }
}

/** Rozehraná pozice pro tools/ai/most_app.js (tam je popis klíčů). */
object AiSearchCodec {
    fun position(
        ai: PlayerState, player: PlayerState, g: GameState, allCards: List<Card>, superRandom: Boolean,
        canDiscard: Boolean, playedThisTurn: Boolean, playerWaited: Boolean, thinkMs: Int
    ): JSONObject = JSONObject()
        .put("super", superRandom).put("kolo", g.currentTurn).put("cilHrac", g.playerWinTarget).put("cilAi", g.aiWinTarget)
        .put("zahozeno", !canDiscard).put("hral", playedThisTurn).put("pasoval", playerWaited && player.deck.isEmpty() && ai.deck.isEmpty())
        .put("cas", thinkMs)
        .put("ai", side(ai, g.aiMaxHand, allCards)).put("hrac", side(player, g.playerMaxHand, allCards))

    private fun card(c: Card, all: List<Card>) = JSONObject().apply {
        put("b", c.baseId); put("i", c.id)
        // Klon má v costModifier i svou přirážku +1 (updateCloneCards), pravidla serveru ji přičítají sama
        val m = c.costModifier - (if (c.localizationId == "__clone__") 1 else 0)
        if (m != 0) put("m", m)
        if (c.isGenerated) put("g", true)
        if (c.localizationId == "__shapeshifter__") all.firstOrNull { it.effects === c.effects }?.let { put("s", it.baseId) }
    }

    private fun cards(l: List<Card>, all: List<Card>) = JSONArray().apply { l.forEach { put(card(it, all)) } }
    private fun res(m: Map<ResourceType, Int>) = JSONObject().apply { m.forEach { (t, n) -> put(t.name, n) } }

    private fun side(p: PlayerState, maxHand: Int, all: List<Card>) = JSONObject().apply {
        put("hrad", p.castleHP); put("zed", p.wallHP); put("maxZed", p.maxWall); put("hradStart", p.startCastle); put("zedStart", p.startWall); put("maxRuka", maxHand)
        put("sur", res(p.resources)); put("doly", res(p.mines))
        put("ceka", JSONArray().apply { p.pendingResources.forEach { put(JSONObject().put("t", it.type.name).put("a", it.amount).put("n", it.turnsLeft)) } })
        put("balicek", cards(p.deck, all)); put("ruka", cards(p.hand, all)); put("odhoz", cards(p.discardPile, all))
        p.lastPlayedType?.let { put("typ", it) }
        p.lastPlayedCard?.let { put("posledni", card(it, all)) }
        put("liz", JSONArray().apply { p.drawCardOnPlay.forEach { put(it) } })
        put("zisk", JSONArray().apply { p.gainResourcePerCardPlayed.forEach { e -> put(JSONObject().put("t", e.type.name).put("a", e.amount).apply { e.cardType?.let { put("c", it) } }) } })
        put("stavba", JSONArray().apply { p.gainCastlePerCardPlayed.forEach { e -> put(JSONObject().put("a", e.amount).apply { e.cardType?.let { put("c", it) } }) } })
        put("klon", p.cloneNextPlayed ?: 0); put("utoku", p.attackCardsThisTurn); put("kombo", p.nextCardIsCombo)
        put("aury", JSONArray().apply { p.auras.forEach { put(JSONObject().put("k", it.kind).put("n", it.turnsLeft).put("a", it.amount)) } })
        put("bonus", p.attackBonusTurn); put("malus", p.damageMalusTurn); put("sit", p.webbedTurn); put("brana", p.gateFired)
        put("posil", JSONObject().apply { p.cardAttackBoost.forEach { (k, v) -> put(k, v) } })
        put("unava", p.fatigueOn); put("unavaKolik", p.fatigue)
    }
}
