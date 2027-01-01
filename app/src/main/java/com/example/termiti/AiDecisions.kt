package com.example.termiti

// Rozhodovací karty (Decision*, SmartJoker, PeekAndStealHand): nabídka možností
// a situační hodnocení karty. Používá GameViewModel (hráč i AI) a simulace
// s herním enginem v src/test (EngineSimulation) – proto top-level, ne členy
// GameViewModel, který bez Application nevznikne.

/**
 * Ohodnotí vhodnost karty [card] pro aktuální situaci hráče [self] s cílovým HP [selfWinTarget]
 * soupeřícím proti [opp]. Vyšší skóre = karta se více hodí do situace.
 */
internal fun scoreCardForSituation(
    card: Card,
    self: PlayerState,
    opp: PlayerState,
    selfWinTarget: Int = 70
): Double {
    var score = 0.0
    val selfHpMissing = (selfWinTarget - self.castleHP).coerceAtLeast(1)
    val oppHpLeft     = opp.castleHP.coerceAtLeast(1)

    val oppWall = opp.wallHP.coerceAtLeast(0)
    val xValue  = (self.resources[card.costType] ?: 0).toDouble()

    // Podmínkový efekt se nesmí hodnotit naslepo: když podmínka PRÁVĚ TEĎ platí,
    // rozhoduje jeho vnitřní efekt (Odstřelovač = 5 + dalších 5 na hrad), když ne,
    // karta ten efekt neudělá vůbec. Bez tohohle spadl celý ConditionalEffect do
    // větve `else -> 2.0` a karta, která vyhrává hru, prohrála s obyčejnou osmičkou.
    fun flatten(effects: List<CardEffect>, depth: Int = 0): List<CardEffect> =
        effects.flatMap { fx ->
            if (fx is CardEffect.ConditionalEffect && depth < 3)
                if (checkCondition(fx.condition, self, opp)) flatten(listOf(fx.effect), depth + 1)
                else emptyList()
            else listOf(fx.asPlainAttack(self))
        }
    val effects = flatten(card.effects)

    // Výherní karta: 200, ale mezi více výherními má přednost levnější a kombo (zahraje se a
    // tah pokračuje) – dřív se při shodě vzala první v pořadí karet, např. Posila hradu
    // (2, hrad +5) místo Záplaty (1, hrad +3, kombo), když obě dostavěly hrad na cíl.
    val winScore = 200.0 - (card.cost + card.costModifier).coerceAtLeast(0) * 0.1 + (if (card.isCombo) 0.05 else 0.0)

    // Vyhrává karta TEĎ? Poškození se sčítá přes VŠECHNY efekty karty, ne po jednom –
    // Dvojitý úder (hrad 7 + hráč 7) i Odstřelovač (5 + podmíněných 5) zabíjí až součtem.
    // Zeď pohltí jen útok na hráče, a to až po případném rozbití zdi na stejné kartě.
    var wallLeft   = oppWall
    var castleDmg  = 0.0
    for (fx in effects) when (fx) {
        is CardEffect.AttackWall          -> wallLeft = (wallLeft - fx.amount).coerceAtLeast(0)
        is CardEffect.AttackCastle        -> castleDmg += fx.amount
        is CardEffect.StealCastle         -> castleDmg += fx.amount
        is CardEffect.XScaledAttackCastle -> castleDmg += xValue / fx.divisor
        is CardEffect.AttackPlayer        -> {
            val through = (fx.amount - wallLeft).coerceAtLeast(0)
            wallLeft = (wallLeft - fx.amount).coerceAtLeast(0)
            castleDmg += through
        }
        is CardEffect.XScaledAttackPlayer -> {
            val dmg     = xValue / fx.divisor
            val through = (dmg - wallLeft).coerceAtLeast(0.0)
            wallLeft = (wallLeft - dmg).coerceAtLeast(0.0).toInt()
            castleDmg += through
        }
        else -> {}
    }
    if (castleDmg >= oppHpLeft) return winScore

    // Dostaví karta hrad rovnou na vítěznou výšku?
    val buildTotal = effects.sumOf { fx ->
        when (fx) {
            is CardEffect.BuildCastle        -> fx.amount.toDouble()
            is CardEffect.ConvertWallToCastle -> self.wallHP.toDouble()
            is CardEffect.ResetCastleWall    -> (self.startCastle - self.castleHP).toDouble()
            is CardEffect.XScaledBuildCastle  -> xValue / fx.divisor
            else                              -> 0.0
        }
    }
    if (buildTotal >= selfHpMissing) return winScore

    // ── Váhy: body za jeden bod efektu, všechno ve stejném měřítku ────────────
    // Dřív se hrad dělil tím, kolik chybí do cíle (při cíli 100 a hradu 50 měl bod hradu
    // hodnotu 0,2, bod hradby 1,5) a poškození tím, kolik má soupeř hradu – v constructed
    // tak žolík nabízel hradby místo hradu a krádež surovin místo útoku.
    //  • bod vlastního hradu   2,0 + podíl cesty k cíli (blíž výhře = cennější), × nebezpečí
    //  • bod poškození hradu   2,0 + podíl cesty k jeho zboření
    //  • bod vlastních hradeb  1,5 × nebezpečí;  bod zbořené soupeřovy hradby 1,5
    //  • surovina ~1, krádež 1,5 (mně + jemu −), odčerpání 0,8
    // Poměr hrad : hradby ≈ 1,3–1,9 odpovídá kartám (za 3 kameny hradby +9, nebo hrad +7).
    val danger   = 1.0 + (30 - self.castleHP).coerceAtLeast(0) / 30.0
    val progress = (self.castleHP.toDouble() / selfWinTarget).coerceIn(0.0, 1.0)
    val buildPt  = (2.0 + progress) * danger
    val dmgPt    = 2.0 + (1.0 - oppHpLeft.toDouble() / selfWinTarget).coerceIn(0.0, 1.0)
    val wallPt   = 1.5 * danger
    val oppWallPt = 1.5

    var wallNow = oppWall   // soupeřovy hradby během karty (útok na hradby je sníží dřív než útok)
    for (fx in effects) {
        score += when (fx) {
            is CardEffect.AttackPlayer  -> {
                // Zeď absorbuje útok první; přebytek poškodí hrad
                val absorbed = minOf(fx.amount, wallNow)
                val through  = fx.amount - absorbed
                wallNow -= absorbed
                through * dmgPt + absorbed * oppWallPt
            }
            is CardEffect.AttackCastle  -> fx.amount * dmgPt   // přímo na hrad, přes hradby
            is CardEffect.XScaledAttackPlayer -> {
                val dmg      = xValue / fx.divisor
                val absorbed = minOf(dmg, wallNow.toDouble())
                wallNow = (wallNow - absorbed).toInt()
                (dmg - absorbed) * dmgPt + absorbed * oppWallPt
            }
            is CardEffect.Breakthrough -> if (castleDmg > 0.0) fx.draw * 8.0 + 4.0 else 0.0
            is CardEffect.XScaledAttackCastle -> xValue / fx.divisor * dmgPt
            is CardEffect.XScaledBuildCastle  -> xValue / fx.divisor * buildPt
            // Jen hradby, které soupeř opravdu má (Velké zemětřesení bez soupeřových hradeb nic neboří)
            is CardEffect.AttackWall    -> {
                val hit = minOf(fx.amount, wallNow)
                wallNow -= hit
                hit * oppWallPt
            }
            is CardEffect.BuildCastle   -> fx.amount * buildPt
            // Hradby se mění na hrad: hrad získám, hradby ztratím
            is CardEffect.ConvertWallToCastle -> self.wallHP * (buildPt - wallPt)
            is CardEffect.ResetCastleWall -> (self.startCastle - self.castleHP) * buildPt + (self.startWall - self.wallHP) * wallPt
            // Ztráta vlastních hradeb (Velké zemětřesení: hradby −40) – jen těch, které hráč má
            is CardEffect.BuildWall     -> if (fx.amount < 0) -minOf(-fx.amount, self.wallHP) * wallPt else {
                // Zeď nad strop (self.maxWall) nemá hodnotu – počítej jen to, co se vejde
                val effective = fx.amount.coerceAtMost(self.maxWall - self.wallHP).coerceAtLeast(0)
                effective * wallPt
            }
            is CardEffect.AddMine       -> {
                val mine = (self.mines[fx.type] ?: 1).coerceAtLeast(1)
                20.0 / mine
            }
            is CardEffect.AddResource   -> {
                val res = (self.resources[fx.type] ?: 0)
                fx.amount * (if (res < 3) 1.5 else 1.0)
            }
            is CardEffect.StealResource -> fx.amount * 1.5
            is CardEffect.DrainResource -> fx.amount * 0.8
            is CardEffect.DecisionChooseResource ->
                if (fx.drain) (bestDrain(fx, opp)?.let { minOf(it.amount, opp.resources[it.type] ?: 0) } ?: 0) * 0.8 else 0.0
            is CardEffect.DrawCard      -> fx.count * 8.0
            // Krádež hradu = poškození soupeře + stejně hradu mně
            is CardEffect.StealCastle   -> fx.amount * (dmgPt + buildPt)
            is CardEffect.DestroyMine   -> 10.0
            is CardEffect.StealCard     -> 12.0
            is CardEffect.BurnCard      -> 8.0
            else                        -> 2.0
        }
    }
    // Ve fallback (žádná dostupná karta): preferuj tu nejblíže k dostupnosti
    val res           = self.resources[card.costType] ?: 0
    val effectiveCost = (card.cost + card.costModifier).coerceAtLeast(0)
    val deficit       = (effectiveCost - res).coerceAtLeast(0)
    if (deficit > 0) score -= deficit * 5.0   // penalizace za každý chybějící zdroj
    return score
}

/** Dává karta hráči důl daného typu? Počítá se i přeměna dolu (Chaotická přeměna). */
internal fun Card.givesMine(type: ResourceType): Boolean = effects.any {
    (it is CardEffect.AddMine && it.type == type) || (it is CardEffect.ConvertMine && it.to == type)
}

/** Typ prvního dolu, který karta dává (null = žádný). */
internal val Card.firstMineType: ResourceType?
    get() = effects.firstNotNullOfOrNull { (it as? CardEffect.AddMine)?.type ?: (it as? CardEffect.ConvertMine)?.to }

/** Kterou surovinu soupeři vzít ([CardEffect.DecisionChooseResource] s drain): co nejvíc kusů, při shodě tu, které má méně. */
internal fun bestDrain(fx: CardEffect.DecisionChooseResource, opponent: PlayerState): ResourceOption? =
    fx.options.maxWithOrNull(compareBy(
        { minOf(it.amount, opponent.resources[it.type] ?: 0) },
        { -(opponent.resources[it.type] ?: 0) }
    ))

/**
 * Kámen mudrců: kterou surovinu na kterou přeměnit (1:1, celá zásoba). Vybere dvojici, po které
 * si hráč může zahrát karty z ruky s nejvyšší celkovou cenou; null = přeměna nic nepřinese.
 */
internal fun bestConvert(self: PlayerState, exclude: Card? = null): Pair<ResourceType, ResourceType>? {
    val hand = self.hand.filter { it !== exclude && !it.isPileJunk }
    fun value(res: Map<ResourceType, Int>) = hand.filter { (res[it.costType] ?: 0) >= it.effectiveCost }.sumOf { it.effectiveCost + 1 }
    val base = value(self.resources)
    var best: Pair<ResourceType, ResourceType>? = null; var bestV = base
    for (from in ResourceType.entries) {
        val n = self.resources[from] ?: 0
        if (n <= 0) continue
        for (to in ResourceType.entries) {
            if (to == from) continue
            val r = self.resources.toMutableMap(); r[from] = 0; r[to] = (r[to] ?: 0) + n
            val v = value(r)
            if (v > bestV) { bestV = v; best = from to to }
        }
    }
    return best
}

/** Kolik by přeměna (Kámen mudrců) přinesla – rozdíl ceny zahratelných karet v ruce. */
internal fun convertGain(self: PlayerState, exclude: Card? = null): Int {
    val hand = self.hand.filter { it !== exclude && !it.isPileJunk }
    fun value(res: Map<ResourceType, Int>) = hand.filter { (res[it.costType] ?: 0) >= it.effectiveCost }.sumOf { it.effectiveCost + 1 }
    val (from, to) = bestConvert(self, exclude) ?: return 0
    val n = self.resources[from] ?: 0
    val r = self.resources.toMutableMap(); r[from] = 0; r[to] = (r[to] ?: 0) + n
    return value(r) - value(self.resources)
}

/** Efekt, který ubírá soupeři hrad nebo hradby (pod Neprůraznou magií nic neudělá). */
internal fun CardEffect.hurtsOpponent(): Boolean = this is CardEffect.AttackPlayer || this is CardEffect.AttackCastle ||
    this is CardEffect.AttackWall || this is CardEffect.StealCastle || this is CardEffect.XScaledAttackPlayer ||
    this is CardEffect.XScaledAttackCastle || this is CardEffect.MomentumAttack || this is CardEffect.WallStrike ||
    this is CardEffect.AttackPerDiscard || this is CardEffect.ExplodeCards

/** Dynamický útok (Živá hradba, Nekromant) převedený na obyčejný útok podle stavu hrajícího – pro odhady AI. */
internal fun CardEffect.asPlainAttack(self: PlayerState): CardEffect = when (this) {
    is CardEffect.WallStrike       -> CardEffect.AttackPlayer(self.wallHP)
    is CardEffect.AttackPerDiscard -> CardEffect.AttackPlayer(damage(self.discardPile.size + 1))
    else -> this
}

/** Soupeř ztratí nejvýš [amount] suroviny [type]. */
internal fun drainResource(opponent: PlayerState, type: ResourceType, amount: Int) {
    val have = opponent.resources[type] ?: 0
    opponent.resources[type] = have - minOf(amount, have)
}

internal fun decisionOptions(
    fx: CardEffect,
    self: PlayerState,
    opponent: PlayerState,
    allCards: List<Card>,
    excludeId: String? = null,   // vyloučí právě zahranou kartu z nabídky (Vzpomínka)
    selfWinTarget: Int = 70,
    /** Karta pro volbu suroviny (DecisionChooseResource) – ve hře s artem a lokalizací; záporný počet = ztratí soupeř. */
    resourceCard: (ResourceType, Int) -> Card
): List<Card> = when (fx) {
    is CardEffect.DecisionBurnOpponent -> opponent.deck.filter { !it.isPileJunk }.shuffled().take(fx.picks)
    is CardEffect.DecisionChooseType   -> allCards.filter { it.matchesChooseType(fx.cardType) && !it.isPlaceholder }.shuffled().take(fx.picks)
        .map { if (fx.costReduction > 0) it.copy(costModifier = -fx.costReduction) else it }
    is CardEffect.DecisionFromDiscard  -> self.discardPile.filter { it.id != excludeId && !it.isPileJunk }.shuffled().take(fx.picks)
    is CardEffect.DecisionFromDeck     -> self.deck.filter { !it.isPileJunk }.shuffled().take(fx.picks)
    is CardEffect.DecisionDrawFromDeck -> self.deck.filter { !it.isPileJunk }.take(fx.picks)
        .map { if (fx.costReduction > 0) it.copy(costModifier = it.costModifier - fx.costReduction) else it }
    is CardEffect.DecisionMine         -> {
        // Vždy 4 možnosti (1 důl od každého typu). Dedup karet s více AddMine
        // efekty (Trifekta dolů, Velkovýroba…) musí probíhat BĚHEM výběru –
        // dodatečný distinctBy by po náhodné kolizi srazil nabídku na 3 karty.
        val seen = mutableSetOf<String>()
        listOf(
            ResourceType.MAGIC, ResourceType.ATTACK, ResourceType.STONES, ResourceType.CHAOS
        ).mapNotNull { resType ->
            // Nejdřív se losuje surovina ceny, pak karta: většina dolů stojí magii
            // a při losu přímo z karet by ty ostatní skoro nepadaly.
            allCards.filter { it.baseId !in seen && !it.isPlaceholder && it.givesMine(resType) }
                .groupBy { it.costType }.values.randomOrNull()
                ?.random()?.also { seen.add(it.baseId) }
        }
    }
    is CardEffect.SmartJoker           -> listOf("Magie", "Útok", "Stavba", "Chaos").mapNotNull { typeName ->
        // Z každého typu nejdřív filtr na karty, které si hráč může PRÁVĚ dovolit;
        // teprve z nich vybere situačně nejlepší. Jen pokud žádná dostupná není,
        // sáhne na nejdostupnější nedostupnou (jako výhledová volba).
        val pool = allCards.filter { it.type == typeName && !it.isPlaceholder }
        val affordable = pool.filter { card ->
            val res  = self.resources[card.costType] ?: 0
            val cost = (card.cost + card.costModifier).coerceAtLeast(0)
            res >= cost
        }
        val candidates = affordable.ifEmpty { pool }
        candidates.maxByOrNull { scoreCardForSituation(it, self, opponent, selfWinTarget) }
    }
    is CardEffect.DecisionCastAura      -> castChoices(fx, self, opponent, allCards)
    is CardEffect.DecisionStealAura     -> stealOptionCards(opponent, allCards)
    is CardEffect.PeekAndStealHand      -> opponent.hand.filter { !it.isPileJunk }
    is CardEffect.DecisionChooseResource -> fx.options.map { opt -> resourceCard(opt.type, if (fx.drain) -opt.amount else opt.amount) }
    is CardEffect.DecisionDiscardCopies  -> self.discardPile.filter { it.id != excludeId && !it.isPileJunk }.distinctBy { it.baseId }.shuffled().take(fx.picks)
    is CardEffect.DecisionChooseEffect   -> effectOptionCards(fx, allCards, LanguageManager.currentStrings) { it.count(opponent) }
    else -> emptyList()
}

/**
 * Text jedné volby rozhodnutí („Zaútočí za 6.“, „Hradby +8.“, „Útok +5.“, „Vybuchnou 3 krysy: hrad −12, hradby −12.“).
 * [explodes] = kolik karet výbuch právě zasáhne.
 */
fun effectOptionText(effs: List<CardEffect>, ls: AppStrings, explodes: (CardEffect.ExplodeCards) -> Int = { 0 }): String = effs.joinToString(" ") { e ->
    when (e) {
        is CardEffect.AttackPlayer -> ls.effAttack.format(e.amount)
        is CardEffect.BuildWall    -> ls.effWall.format(e.amount)
        is CardEffect.BuildCastle  -> ls.effCastle.format(e.amount)
        is CardEffect.AddResource  -> "${resName(e.type, ls)} +${e.amount}."
        is CardEffect.ExplodeCards -> explodes(e).let { ls.effExplode.format(it, it * e.castle, it * e.wall) }
        is CardEffect.AddToOpponentDeck -> ls.effShuffle.format(e.count)
        else -> ""
    }
}

private fun resName(t: ResourceType, ls: AppStrings) = when (t) {
    ResourceType.MAGIC -> ls.resMagic; ResourceType.ATTACK -> ls.resAttack; ResourceType.STONES -> ls.resStone; ResourceType.CHAOS -> ls.resChaos
}

/** Arty voleb Válečné rady "164" v pořadí voleb: útok, hradby, surovina útok. */
private val WAR_COUNCIL_ARTS = listOf(R.drawable.art_rada_utok, R.drawable.art_rada_hradby, R.drawable.art_rada_zbrane)

/** Arty voleb Krysaře "201": výbuch, zamíchání. */
private val PIPER_ARTS = listOf(R.drawable.art_krysar_vybuch, R.drawable.art_krysar_zamichat)

/** Nadpis nabídky: Válečná rada má vlastní, ostatní karty své jméno. */
internal fun effectOptionTitle(src: Card?, ls: AppStrings): String = if (src == null || src.baseId == "164") ls.decisionWarTitle else src.displayName.uppercase()

/**
 * Válečná rada: volby jako karty (id `__eff_N`) s vlastními arty ([WAR_COUNCIL_ARTS]). Jiná karta se stejným
 * efektem: art podle efektu – útok = Silný úder, hradby = Kamenný val, surovina = obrázek suroviny, jinak art
 * karty, která rozhodnutí vyvolala. Sdílí offline i online nabídka.
 */
fun effectOptionCards(fx: CardEffect.DecisionChooseEffect, allCards: List<Card>, ls: AppStrings, explodes: (CardEffect.ExplodeCards) -> Int = { 0 }): List<Card> {
    val src = allCards.firstOrNull { fx in it.effects }
    return fx.options.mapIndexedNotNull { i, effs ->
        val first = effs.firstOrNull()
        val tmpl = when (first) {
            is CardEffect.AttackPlayer -> allCards.find { it.id == "007" }
            is CardEffect.BuildWall    -> allCards.find { it.id == "030" }
            else -> null
        } ?: src ?: return@mapIndexedNotNull null
        val text = effectOptionText(effs, ls, explodes)
        val res = first as? CardEffect.AddResource
        val own = when (src?.baseId) { "164" -> WAR_COUNCIL_ARTS.getOrNull(i); "201" -> PIPER_ARTS.getOrNull(i); else -> null }
        tmpl.copy(id = "__eff_$i", name = when (first) { is CardEffect.ExplodeCards -> ls.effExplodeName; is CardEffect.AddToOpponentDeck -> ls.effShuffleName; else -> text.removeSuffix(".") }, description = text, localizationId = "__eff_$i",
            cost = 0, costModifier = 0, isCombo = false, effects = effs, discardEffects = emptyList(), isPlaceholder = true,
            costType = res?.type ?: tmpl.costType,
            artResId = own ?: when (res?.type) {
                ResourceType.MAGIC  -> R.drawable.art_placeholder_magie
                ResourceType.ATTACK -> R.drawable.art_placeholder_utok
                ResourceType.STONES -> R.drawable.art_placeholder_kamen
                ResourceType.CHAOS  -> R.drawable.art_placeholder_chaos
                null -> tmpl.artResId
            },
            artScale = if (own != null) 1f else if (res != null) 0.80f else tmpl.artScale,
            artBiasY = if (own != null) 0f else if (res != null) -0.5f else tmpl.artBiasY)
    }
}

/** Rozhodnutí mezi efekty (AI): smrtící útok nebo výbuch, hradby když jsou nízko, surovina když chybí, krysy podle počtu. */
internal fun bestEffectOption(fx: CardEffect.DecisionChooseEffect, self: PlayerState, opponent: PlayerState): Int =
    fx.options.indices.maxByOrNull { i -> fx.options[i].sumOf { e ->
        when (e) {
            is CardEffect.AttackPlayer -> { val dmg = (e.amount + self.attackBonus).coerceAtLeast(0)
                if (dmg >= opponent.castleHP + opponent.wallHP) 1000.0 else dmg * 1.0 }
            is CardEffect.BuildWall    -> e.amount * (if (self.wallHP < 10) 0.95 else 0.55)
            is CardEffect.BuildCastle  -> e.amount * 1.1
            is CardEffect.AddResource  -> e.amount * (if ((self.resources[e.type] ?: 0) < 6) 0.9 else 0.5)
            is CardEffect.ExplodeCards -> { val n = e.count(opponent)
                if (opponent.warded) 0.0 else if (n * e.castle >= opponent.castleHP) 1000.0 else n * 7.0 }
            is CardEffect.AddToOpponentDeck -> e.count * 5.0
            else -> 0.0
        }
    } } ?: 0

/** Kronikář věků (AI): nejdražší karta z odhazovacího balíčku (bez právě zahrané a bez smetí). */
internal fun bestChronicle(self: PlayerState, excludeId: String?): Card? =
    self.discardPile.filter { it.id != excludeId && !it.isPileJunk }.maxByOrNull { it.cost }

/** Hodnota aury pro toho, kdo ji má (kladná = pomáhá mu). */
internal fun auraWorth(a: Aura): Int = when (a.kind) {
    AURA_WARD       -> 10
    AURA_MASONS     -> a.amount * a.turnsLeft / 2
    AURA_CAMP       -> a.amount * a.turnsLeft
    AURA_BLOOD_MOON -> a.amount * a.turnsLeft * 2
    AURA_PLAGUE     -> -a.amount * a.turnsLeft
    AURA_BONFIRE    -> a.amount * a.turnsLeft
    AURA_FORGE      -> a.amount * a.turnsLeft / 2
    AURA_OBSERVATORY -> 4 * a.turnsLeft
    AURA_SINKHOLE   -> -a.amount * a.turnsLeft / 2
    AURA_CRIPPLE, AURA_MUD -> -a.amount * a.turnsLeft * 2
    AURA_WEB        -> -5 * a.turnsLeft
    AURA_LEECH      -> -a.amount * a.turnsLeft * 2
    AURA_PRICE      -> -a.amount * 6
    AURA_HEX        -> -a.amount * a.turnsLeft
    AURA_BLEED      -> -a.amount * a.turnsLeft
    AURA_POISON     -> -a.amount * a.turnsLeft
    AURA_WATCH      -> -a.amount * a.turnsLeft / 2
    in MINE_BLOCK_AURAS -> -7 * a.turnsLeft * MINE_BLOCK_AURAS.getValue(a.kind).size
    AURA_FOREMAN    -> a.amount * a.turnsLeft
    AURA_DRUMS, AURA_ZEAL, AURA_FLOW -> a.amount * a.turnsLeft * 2
    AURA_LEGION     -> (a.amount + 2 * LEGION_SKELETONS) * a.turnsLeft
    AURA_SHRINE, AURA_QUARRY -> a.amount * a.turnsLeft / 2
    AURA_ALTAR      -> 2 * a.amount * a.turnsLeft
    AURA_LICH       -> a.amount * 4
    AURA_CODEX      -> 6 * a.amount
    AURA_CURSED_GATE -> 4 * a.turnsLeft
    AURA_CROWN      -> 10
    else            -> 0
}

/** Lovec duší, Runový kameník, Probuzení run (AI): nejsilnější aura / kletba z nabídky. */
internal fun bestCast(options: List<Card>): Card? = options.maxByOrNull { c ->
    (c.effects.firstOrNull() as? CardEffect.AddAura)?.let { kotlin.math.abs(auraWorth(Aura(it.kind, it.turns, it.amount))) } ?: 0
}

/** Zloděj run: nejcennější soupeřova aura, přednostně taková, na kterou má hrající místo. */
internal fun bestSteal(self: PlayerState, opponent: PlayerState): String? = stealableAuras(opponent)
    .maxByOrNull { a -> auraWorth(a) + (if (self.hasAuraSlot(a.kind) || self.auras.any { it.kind == a.kind }) 100 else 0) }?.let { "__aura_opp_${it.kind}" }

/** Očista: id volby, kterou je nejlepší zrušit (soupeřova nejsilnější posila nebo moje nejhorší kletba), null = nic nestojí za to. */
internal fun bestDispel(self: PlayerState, opponent: PlayerState): String? {
    val opp = opponent.auras.maxByOrNull { auraWorth(it) }?.takeIf { auraWorth(it) > 0 }?.let { "__aura_opp_${it.kind}" to auraWorth(it) }
    val mine = self.auras.minByOrNull { auraWorth(it) }?.takeIf { auraWorth(it) < 0 }?.let { "__aura_me_${it.kind}" to -auraWorth(it) }
    return listOfNotNull(opp, mine).maxByOrNull { it.second }?.first
}

