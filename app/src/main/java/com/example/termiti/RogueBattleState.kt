package com.example.termiti

import org.json.JSONArray
import org.json.JSONObject

// ============================================================
// RogueBattleState.kt
// Serializace rozehrané roguelike BITVY (GameState + příznaky), aby se
// dala obnovit přesně tam, kde skončila → quit uprostřed bitvy nedává
// výhodu (žádný free retry).
//
// Snapshoty se berou jen v ČISTÝCH bodech: rozdaný mulligan, mulligan po výměně,
// začátek hráčova tahu (idle) nebo začátek tahu AI (po hráčově akci). V nich je pendingDecision null,
// combo/mulligan false → není třeba serializovat overlay stav.
//
// Karty se ukládají jako baseId+id+příznaky a rekonstruují z template;
// morph karty (Zrcadlo/Klon/Shapeshifter) se po obnově znovu odvodí
// transformačními funkcemi z lastPlayedCard.
// ============================================================

/** Rozehraná bitva připravená k obnově. */
data class RogueBattleSave(
    val turnPhase        : String,       // "MULLIGAN" | "MULLIGAN_DONE" | "PLAYER_IDLE" | "AI_TURN"
    val game             : GameState,
    val quickDrawUsed    : Boolean,
    val aiDrawsAtStart   : Boolean,      // parametry finishTurn (jen pro AI_TURN)
    val playerDrawsAtEnd : Boolean,
    val playerWaited     : Boolean,
    val lastCard         : Card?,
    val lastCardAction   : CardAction,
    val lastCardByPlayer : Boolean,
    val enemyName        : String,       // jen pro top bar (deck/staty jsou v game.aiState)
    val enemyAvatar      : String,
    val comboTurn        : Boolean = false,   // uprostřed tahu (uložení při uspání)
    val discardUsed      : Boolean = false
)

object RogueBattleCodec {

    // ── Karta ──────────────────────────────────────────────────────────────
    private fun cardToJson(c: Card) = JSONObject().apply {
        put("b", c.baseId)
        put("i", c.id)
        if (c.isGenerated)      put("g", true)
        if (c.costModifier != 0) put("cm", c.costModifier)
        c.localizationId?.let { put("l", it) }
    }

    private fun cardFromJson(o: JSONObject, allCards: List<Card>): Card? {
        val base = allCards.find { it.baseId == o.getString("b") } ?: return null
        return base.copy(
            id             = o.getString("i"),
            isGenerated    = o.optBoolean("g", false),
            costModifier   = o.optInt("cm", 0),
            localizationId = if (o.has("l")) o.getString("l") else null
        )
    }

    private fun cardsToJson(list: List<Card>) = JSONArray().apply { list.forEach { put(cardToJson(it)) } }
    private fun cardsFromJson(arr: JSONArray?, all: List<Card>): MutableList<Card> {
        val out = mutableListOf<Card>()
        if (arr != null) for (i in 0 until arr.length()) cardFromJson(arr.getJSONObject(i), all)?.let { out.add(it) }
        return out
    }

    // ── Mapy surovin/dolů ──────────────────────────────────────────────────
    private fun resMapToJson(m: Map<ResourceType, Int>) = JSONObject().apply { m.forEach { (t, n) -> put(t.name, n) } }
    private fun resMapFromJson(o: JSONObject?): MutableMap<ResourceType, Int> {
        val out = mutableMapOf<ResourceType, Int>()
        o?.keys()?.forEach { k -> runCatching { ResourceType.valueOf(k) }.getOrNull()?.let { out[it] = o.getInt(k) } }
        return out
    }

    // ── PlayerState ────────────────────────────────────────────────────────
    private fun playerToJson(p: PlayerState) = JSONObject().apply {
        put("castle", p.castleHP)
        put("wall",   p.wallHP)
        put("startCastle", p.startCastle); put("startWall", p.startWall)
        if (p.maxWall != MAX_WALL) put("maxWall", p.maxWall)
        put("res",    resMapToJson(p.resources))
        put("mines",  resMapToJson(p.mines))
        put("pending", JSONArray().apply {
            p.pendingResources.forEach { put(JSONObject().put("t", it.type.name).put("a", it.amount).put("tl", it.turnsLeft)) }
        })
        put("deck",    cardsToJson(p.deck))
        put("hand",    cardsToJson(p.hand))
        put("discard", cardsToJson(p.discardPile))
        p.lastPlayedType?.let { put("lastType", it) }
        if (p.drawCardOnPlay.isNotEmpty()) put("drawOnPlayList", JSONArray(p.drawCardOnPlay))
        p.cloneNextPlayed?.let { put("cloneNext", it) }
        if (p.attackCardsThisTurn != 0) put("attackCards", p.attackCardsThisTurn)
        if (p.nextCardIsCombo) put("nextCombo", true)
        put("grp", JSONArray().apply {
            p.gainResourcePerCardPlayed.forEach { e ->
                put(JSONObject().put("t", e.type.name).put("a", e.amount).apply { e.cardType?.let { put("ct", it) } })
            }
        })
        put("gcp", JSONArray().apply {
            p.gainCastlePerCardPlayed.forEach { e ->
                put(JSONObject().put("a", e.amount).apply { e.cardType?.let { put("ct", it) } })
            }
        })
        p.lastPlayedCard?.let { put("lastPlayed", cardToJson(it)) }
        if (p.attackBonusTurn != 0) put("abt", p.attackBonusTurn)
        if (p.damageMalusTurn != 0) put("dmt", p.damageMalusTurn)
        if (p.webbedTurn) put("web", true)
        if (p.gateFired) put("gate", true)
        p.nextPhase?.let { put("phase", JSONObject().put("castle", it.castle).put("wall", it.wall).put("mines", resMapToJson(it.mines))) }
        if (p.risen) put("risen", true)
        if (p.fatigueOn) put("fatigue", p.fatigue)
        if (p.cardAttackBoost.isNotEmpty()) put("cab", JSONObject().apply { p.cardAttackBoost.forEach { (k, v) -> put(k, v) } })
        if (p.auras.isNotEmpty()) put("auras", JSONArray().apply { p.auras.forEach { put(JSONObject().put("k", it.kind).put("t", it.turnsLeft).put("a", it.amount)) } })
    }

    private fun playerFromJson(o: JSONObject, all: List<Card>): PlayerState {
        val ps = PlayerState(
            castleHP = o.getInt("castle"),
            wallHP   = o.getInt("wall"),
            maxWall  = o.optInt("maxWall", MAX_WALL),
            resources        = resMapFromJson(o.optJSONObject("res")),
            mines            = resMapFromJson(o.optJSONObject("mines")),
            startCastle      = o.optInt("startCastle", o.getInt("castle")),
            startWall        = o.optInt("startWall", o.getInt("wall")),
        )
        o.optJSONArray("pending")?.let { arr ->
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                runCatching { ResourceType.valueOf(e.getString("t")) }.getOrNull()?.let {
                    ps.pendingResources.add(PendingResource(it, e.getInt("a"), e.getInt("tl")))
                }
            }
        }
        ps.deck.addAll(cardsFromJson(o.optJSONArray("deck"), all))
        ps.hand.addAll(cardsFromJson(o.optJSONArray("hand"), all))
        ps.discardPile.addAll(cardsFromJson(o.optJSONArray("discard"), all))
        ps.lastPlayedType  = if (o.has("lastType")) o.getString("lastType") else null
        // drawOnPlayList = seznam filtrů; drawOnPlay = jeden filtr ze starších uložených bitev
        ps.drawCardOnPlay  = when {
            o.has("drawOnPlayList") -> o.getJSONArray("drawOnPlayList").let { a -> MutableList(a.length()) { a.getString(it) } }
            o.has("drawOnPlay")     -> mutableListOf(o.getString("drawOnPlay"))
            else                    -> mutableListOf()
        }
        ps.cloneNextPlayed = if (o.has("cloneNext")) o.getInt("cloneNext") else null
        ps.attackCardsThisTurn = o.optInt("attackCards", 0)
        ps.nextCardIsCombo = o.optBoolean("nextCombo", false)
        o.optJSONArray("grp")?.let { arr ->
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                runCatching { ResourceType.valueOf(e.getString("t")) }.getOrNull()?.let {
                    ps.gainResourcePerCardPlayed.add(
                        CardEffect.GainResourcePerCardPlayed(it, e.getInt("a"), if (e.has("ct")) e.getString("ct") else null)
                    )
                }
            }
        }
        o.optJSONArray("gcp")?.let { arr ->
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                ps.gainCastlePerCardPlayed.add(
                    CardEffect.GainCastlePerCardPlayed(e.getInt("a"), if (e.has("ct")) e.getString("ct") else null)
                )
            }
        }
        ps.lastPlayedCard = o.optJSONObject("lastPlayed")?.let { cardFromJson(it, all) }
        ps.attackBonusTurn = o.optInt("abt", 0)
        ps.damageMalusTurn = o.optInt("dmt", 0)
        ps.webbedTurn = o.optBoolean("web", false)
        ps.gateFired = o.optBoolean("gate", false)
        ps.nextPhase = o.optJSONObject("phase")?.let { BossPhase(it.getInt("castle"), it.getInt("wall"), resMapFromJson(it.optJSONObject("mines"))) }
        ps.risen = o.optBoolean("risen", false)
        ps.fatigueOn = o.has("fatigue"); ps.fatigue = o.optInt("fatigue", 0)
        o.optJSONObject("cab")?.let { b -> b.keys().forEach { k -> ps.cardAttackBoost[k] = b.getInt(k) } }
        o.optJSONArray("auras")?.let { arr -> for (i in 0 until arr.length()) arr.getJSONObject(i).let { ps.auras.add(Aura(it.getString("k"), it.getInt("t"), it.optInt("a", 0))) } }
        return ps
    }

    // ── GameState ──────────────────────────────────────────────────────────
    private fun gameToJson(g: GameState) = JSONObject().apply {
        put("turn",   g.currentTurn)
        put("active", g.activePlayer.name)
        put("pwt",    g.playerWinTarget)
        put("awt",    g.aiWinTarget)
        put("pmh",    g.playerMaxHand)
        put("amh",    g.aiMaxHand)
        put("player", playerToJson(g.playerState))
        put("ai",     playerToJson(g.aiState))
    }

    private fun gameFromJson(o: JSONObject, all: List<Card>) = GameState(
        playerState     = playerFromJson(o.getJSONObject("player"), all),
        aiState         = playerFromJson(o.getJSONObject("ai"), all),
        currentTurn     = o.getInt("turn"),
        activePlayer    = runCatching { ActivePlayer.valueOf(o.getString("active")) }.getOrDefault(ActivePlayer.PLAYER),
        playerWinTarget = o.getInt("pwt"),
        aiWinTarget     = o.getInt("awt"),
        playerMaxHand   = o.getInt("pmh"),
        aiMaxHand       = o.getInt("amh")
    )

    // ── Celá bitva ─────────────────────────────────────────────────────────
    fun toJson(save: RogueBattleSave): String = JSONObject().apply {
        put("turnPhase",      save.turnPhase)
        put("quickDraw",      save.quickDrawUsed)
        put("aiDraws",        save.aiDrawsAtStart)
        put("playerDraws",    save.playerDrawsAtEnd)
        put("playerWaited",   save.playerWaited)
        put("game",           gameToJson(save.game))
        save.lastCard?.let { put("lastCard", cardToJson(it)) }
        put("lastCardAction", save.lastCardAction.name)
        put("lastCardByPlayer", save.lastCardByPlayer)
        put("enemyName",      save.enemyName)
        put("enemyAvatar",    save.enemyAvatar)
        if (save.comboTurn)   put("comboTurn", true)
        if (save.discardUsed) put("discardUsed", true)
    }.toString()

    fun fromJson(raw: String, all: List<Card>): RogueBattleSave? = runCatching {
        val o = JSONObject(raw)
        RogueBattleSave(
            turnPhase        = o.getString("turnPhase"),
            game             = gameFromJson(o.getJSONObject("game"), all),
            quickDrawUsed    = o.optBoolean("quickDraw", false),
            aiDrawsAtStart   = o.optBoolean("aiDraws", true),
            playerDrawsAtEnd = o.optBoolean("playerDraws", true),
            playerWaited     = o.optBoolean("playerWaited", false),
            lastCard         = o.optJSONObject("lastCard")?.let { cardFromJson(it, all) },
            lastCardAction   = runCatching { CardAction.valueOf(o.getString("lastCardAction")) }.getOrDefault(CardAction.PLAYED),
            lastCardByPlayer = o.optBoolean("lastCardByPlayer", true),
            enemyName        = o.optString("enemyName", "Soupeř"),
            enemyAvatar      = o.optString("enemyAvatar", "enemy_icon_1"),
            comboTurn        = o.optBoolean("comboTurn", false),
            discardUsed      = o.optBoolean("discardUsed", false)
        )
    }.onFailure { android.util.Log.w("MatchSave", "Bitva nejde načíst", it) }.getOrNull()
}
