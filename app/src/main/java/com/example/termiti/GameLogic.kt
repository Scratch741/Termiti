package com.example.termiti

/**
 * Sdílená herní logika – použitelná v GameViewModel i OnlineLobbyViewModel.
 *
 * Přidání nového efektu:
 *  1. Přidej data class do CardEffect.kt
 *  2. Přidej when-branch sem do applyEffects()
 *  3. Přidej karty do allCards v GameViewModel
 */

fun applyEffects(
    effects:  List<CardEffect>,
    self:     PlayerState,
    opponent: PlayerState,
    allCards: List<Card>,
    xValue:   Int = 0,
    onOpponentCardLost: ((Card, CardAction) -> Unit)? = null,
    onDrawCard: ((PlayerState, Int) -> Unit)? = null,
    maxHandSize: Int? = null,
    onSelfCardLost: ((Card, CardAction) -> Unit)? = null,
    /** Max. ruka SOUPEŘE – rozhoduje, kdy mu líznutí přeteče (DrawBoth). */
    opponentMaxHandSize: Int? = null,
    /**
     * Přelíznutí (overdraw): karta shořela jen proto, že cílová ruka byla plná.
     * Oddělené od [onOpponentCardLost] / [onSelfCardLost], které řeší evidenci
     * (historie, log, „ztraceno soupeři"), protože tohle je čistě VIZUÁLNÍ hák —
     * spálená karta se má ukázat uprostřed bojiště s plamenem. Cílené pálení
     * (BurnCard, Spálená knihovna) sem nepatří, tam si střed drží zahraná karta.
     */
    onOverdrawBurn: ((Card, Boolean) -> Unit)? = null,   // Boolean = shořelo hráči „self"
    /** Líznutá past (Bomba). Boolean = lízl ji „self". Bez něj se past hlásí jako běžná ztráta. */
    onTrap: ((Card, Boolean) -> Unit)? = null,
    /**
     * Zlevnění ruky po líznutí téže karty (Archmág). Hráč líže až po efektech (postupně, s animací),
     * takže i zlevnění musí počkat; bez háku se provede hned (AI líže okamžitě).
     */
    onHandCostAfterDraw: ((Int) -> Unit)? = null
) {
    val oppCastleBefore = opponent.castleHP
    // Neprůrazná magie: kdo ji má, nesmí přijít o hrad ani hradby – ztráty se na konci vrátí
    val oppWallBefore = opponent.wallHP; val selfCastleBefore = self.castleHP; val selfWallBefore = self.wallHP
    for (effect in effects) when (effect) {
        is CardEffect.AddResource   ->
            self.resources[effect.type] = ((self.resources[effect.type] ?: 0) + effect.amount).coerceIn(0, MAX_RESOURCE)

        is CardEffect.AddResourceDelayed ->
            self.pendingResources.add(PendingResource(effect.type, effect.amount, effect.turns))

        is CardEffect.AddMine       ->
            self.mines[effect.type] = ((self.mines[effect.type] ?: 0) + effect.amount).coerceAtMost(MAX_MINES)

        is CardEffect.BuildWall     ->
            self.wallHP = (self.wallHP + effect.amount).coerceIn(0, self.maxWall)

        is CardEffect.BuildCastle   ->
            self.castleHP = (self.castleHP + effect.amount).coerceAtMost(MAX_CASTLE)

        is CardEffect.ResetCastleWall -> { self.castleHP = self.startCastle; self.wallHP = self.startWall }

        is CardEffect.ConvertWallToCastle -> {
            self.castleHP = (self.castleHP + self.wallHP).coerceAtMost(MAX_CASTLE)
            self.wallHP = 0
        }

        is CardEffect.AttackPlayer  -> {
            val total    = (effect.amount + self.attackBonus - self.damageMalus).coerceAtLeast(0)
            val dmg      = total.coerceAtMost(opponent.wallHP)
            opponent.wallHP -= dmg
            val overflow = total - dmg
            if (overflow > 0) opponent.castleHP -= overflow
        }

        is CardEffect.AttackWall    ->
            opponent.wallHP = (opponent.wallHP - (effect.amount + self.attackBonus - self.damageMalus).coerceAtLeast(0)).coerceAtLeast(0)

        is CardEffect.AttackCastle  ->
            opponent.castleHP -= (effect.amount + self.attackBonus - self.damageMalus).coerceAtLeast(0)

        is CardEffect.StealResource -> {
            val taken = minOf(effect.amount, opponent.resources[effect.type] ?: 0)
            opponent.resources[effect.type] = (opponent.resources[effect.type] ?: 0) - taken
            self.resources[effect.type]     = ((self.resources[effect.type]     ?: 0) + taken).coerceAtMost(MAX_RESOURCE)
        }

        is CardEffect.DrainResource -> {
            val drained = minOf(effect.amount, opponent.resources[effect.type] ?: 0)
            opponent.resources[effect.type] = (opponent.resources[effect.type] ?: 0) - drained
        }

        is CardEffect.ConditionalEffect ->
            if (checkCondition(effect.condition, self, opponent))
                // Předej VŠECHNY háky – podmíněná Studna vědomostí by jinak
                // přelíznutí nikde nenahlásila.
                applyEffects(
                    listOf(effect.effect), self, opponent, allCards, xValue,
                    onOpponentCardLost, onDrawCard, maxHandSize, onSelfCardLost,
                    opponentMaxHandSize, onOverdrawBurn, onHandCostAfterDraw = onHandCostAfterDraw
                )

        is CardEffect.DestroyMine   -> {
            val cur = opponent.mines[effect.type] ?: 0
            val min = if (effect.type == ResourceType.CHAOS) 0 else 1
            if (cur > min) opponent.mines[effect.type] = (cur - effect.amount).coerceAtLeast(min)
        }

        is CardEffect.ConvertMine   -> {
            val floor   = if (effect.from == ResourceType.CHAOS) 0 else 1
            val curFrom = self.mines[effect.from] ?: 0
            // Chaos důl se vždy zvýší; zdrojový důl se sníží jen pokud je nad floorem
            self.mines[effect.to] = ((self.mines[effect.to] ?: 0) + 1).coerceAtMost(MAX_MINES)
            if (curFrom > floor) self.mines[effect.from] = curFrom - 1
        }

        is CardEffect.StealCard     -> repeat(effect.count) {
            if (opponent.hand.isNotEmpty()) {
                val stolen = opponent.hand.random()
                opponent.hand.remove(stolen)
                if (self.hand.size < (maxHandSize ?: 7)) {
                    self.hand.add(stolen.copy(isGenerated = true))
                } else {
                    self.discardPile.add(stolen)   // ruka plná → ukradená karta shoří
                }
                onOpponentCardLost?.invoke(stolen, CardAction.STOLEN)
            }
        }

        is CardEffect.BurnCard      -> repeat(effect.count) {
            if (opponent.hand.isNotEmpty()) {
                val burned = opponent.hand.random()
                opponent.hand.remove(burned)
                opponent.discardPile.add(burned)
                onOpponentCardLost?.invoke(burned, CardAction.BURNED)
            }
        }

        is CardEffect.AddCardsToDeck -> {
            val template = allCards.find { it.id == effect.cardId }
            if (template != null) {
                repeat(effect.count) {
                    self.deck.add(template.copy(id = "${template.id}_${java.util.UUID.randomUUID()}", isGenerated = true))
                }
                self.deck.shuffle()
            }
        }

        is CardEffect.BoostCardAttack -> self.cardAttackBoost.merge(effect.cardId, effect.amount, Int::plus)

        is CardEffect.AddCardsToHand -> {
            val template = allCards.find { it.id == effect.cardId }
            if (template != null) repeat(effect.count) {
                val card = template.copy(id = "${template.id}_${java.util.UUID.randomUUID()}", isGenerated = true)
                if (self.hand.size < (maxHandSize ?: 7)) self.hand.add(card) else self.discardPile.add(card)
            }
        }

        is CardEffect.AddToOpponentDeck -> {
            val template = allCards.find { it.id == effect.cardId }
            if (template != null) {
                repeat(effect.count) {
                    opponent.deck.add(template.copy(id = "${template.id}_${java.util.UUID.randomUUID()}", isGenerated = true))
                }
                opponent.deck.shuffle()
            }
        }

        is CardEffect.ExplodeCards -> {
            val n = effect.count(opponent)
            opponent.hand.removeAll { it.baseId == effect.cardId }
            opponent.deck.removeAll { it.baseId == effect.cardId }
            opponent.castleHP -= n * effect.castle
            opponent.wallHP = (opponent.wallHP - n * effect.wall).coerceAtLeast(0)
        }

        // Pasca se spustí při líznutí v PlayerState.drawCards — při zahraní karty je to no-op
        is CardEffect.TrapOnDraw -> { }

        is CardEffect.DrawCard ->
            if (onDrawCard != null) onDrawCard(self, effect.count)
            else {
                // Reportuj spálené overdraw karty a pasti – jinak se neukážou
                // v odhazovacím balíčku ani v logu
                val r = self.drawCards(effect.count, maxHandSize ?: 7)
                (if (onTrap != null) r.burned else r.burned + r.traps).forEach { onSelfCardLost?.invoke(it, CardAction.BURNED) }
                if (onTrap != null) r.traps.forEach { onTrap(it, true) }
                r.burned.forEach { onOverdrawBurn?.invoke(it, true) }
            }

        is CardEffect.DrawBoth -> {
            if (onDrawCard != null) onDrawCard(self, effect.count)
            else {
                val r = self.drawCards(effect.count, maxHandSize ?: 7)
                (if (onTrap != null) r.burned else r.burned + r.traps).forEach { onSelfCardLost?.invoke(it, CardAction.BURNED) }
                if (onTrap != null) r.traps.forEach { onTrap(it, true) }
                r.burned.forEach { onOverdrawBurn?.invoke(it, true) }
            }
            // Studna vědomostí apod.: líže i SOUPEŘ – jeho spálené overdraw karty
            // a pasti se musí reportovat (odhazovací balíček + log)
            val oppResult = opponent.drawCards(effect.count, opponentMaxHandSize ?: 7)
            if (onTrap != null) oppResult.traps.forEach { onTrap(it, false) }
            (if (onTrap != null) oppResult.burned else oppResult.burned + oppResult.traps).forEach {
                onOpponentCardLost?.invoke(it, CardAction.BURNED)
            }
            // …a navíc se přelíznutá karta ukáže uprostřed bojiště s plamenem.
            // Bez toho ji hráč, kterému shořela, uvidí jen v logu a v historii.
            oppResult.burned.forEach { onOverdrawBurn?.invoke(it, false) }
        }

        is CardEffect.CloneNextPlayed -> self.cloneNextPlayed = effect.count

        is CardEffect.NextCardIsCombo -> self.nextCardIsCombo = true

        is CardEffect.DiscountRandomCard -> {
            val matching = self.hand.indices.filter { i ->
                val card = self.hand[i]
                (effect.costType == null || card.costType == effect.costType) &&
                (effect.cardType == null || card.type == effect.cardType)
            }
            matching.shuffled().take(effect.count).forEach { i ->
                self.hand[i] = self.hand[i].copy(costModifier = self.hand[i].costModifier - effect.delta)
            }
        }

        is CardEffect.StealCastle -> if (!opponent.warded) {
            val stolen = minOf(effect.amount, opponent.castleHP.coerceAtLeast(0))
            opponent.castleHP -= stolen
            self.castleHP = (self.castleHP + stolen).coerceAtMost(MAX_CASTLE)
        }

        // Přidá filtr – víc efektů v jednom tahu se sčítá (Inspirace + Archmág), nepřepisuje
        is CardEffect.DrawPerCardPlayed -> self.drawCardOnPlay.add(effect.cardType ?: "")

        is CardEffect.GainResourcePerCardPlayed ->
            self.gainResourcePerCardPlayed.add(effect)

        is CardEffect.GainCastlePerCardPlayed ->
            self.gainCastlePerCardPlayed.add(effect)

        is CardEffect.SwapHands -> {
            val selfOldHand     = self.hand.toList()
            val opponentOldHand = opponent.hand.toList()
            self.hand.clear()
            self.hand.addAll(opponentOldHand.map { it.copy(isGenerated = true) })
            opponent.hand.clear()
            opponent.hand.addAll(selfOldHand.map { it.copy(isGenerated = true) })
            // Zaloguj každou kartu z původní soupeřovy ruky jako ukradenou
            for (card in opponentOldHand) {
                onOpponentCardLost?.invoke(card, CardAction.STOLEN)
            }
        }

        is CardEffect.ModifyHandCost -> if (onHandCostAfterDraw != null && !effect.targetOpponent &&
            effects.takeWhile { it !== effect }.any { it is CardEffect.DrawCard }) onHandCostAfterDraw(effect.delta)
        else {
            val target = if (effect.targetOpponent) opponent else self
            val iter = target.hand.listIterator()
            while (iter.hasNext()) {
                val card = iter.next()
                iter.set(card.copy(costModifier = card.costModifier + effect.delta))
            }
        }

        is CardEffect.GiveRandomCard -> {
            // „Náhodná karta STAVBA / ÚTOK" = podle TYPU karty (card.type, jak ho ukazuje karta),
            // ne podle suroviny: karty s dolem (Architekt, Válečný trénink) mají typ DŮL a patří
            // sem naopak chaosové stavby (Chaotický štít, Zázrak chaosu, Chaos a řád).
            val wanted = when (effect.costType) {
                ResourceType.STONES -> "Stavba"
                ResourceType.ATTACK -> "Útok"
                ResourceType.MAGIC  -> "Magie"
                ResourceType.CHAOS  -> "Chaos"
            }
            val pool = allCards.filter { it.type == wanted && !it.isPlaceholder }
            if (pool.isNotEmpty()) {
                val tmpl = pool.random()
                val card = tmpl.copy(
                    id          = "${tmpl.id}_${java.util.UUID.randomUUID()}",
                    isGenerated = true
                )
                val maxHand = maxHandSize ?: 7
                if (self.hand.size < maxHand) self.hand.add(card)
                else self.discardPile.add(card)
            }
        }

        is CardEffect.RandomizeHands -> {
            val selfCount    = self.hand.size
            val oppCount     = opponent.hand.size
            val selfSnapshot = self.hand.toList()
            self.discardPile.addAll(self.hand)
            self.hand.clear()
            selfSnapshot.forEach { onSelfCardLost?.invoke(it, CardAction.BURNED) }
            val oppSnapshot  = opponent.hand.toList()
            opponent.discardPile.addAll(opponent.hand)
            opponent.hand.clear()
            oppSnapshot.forEach { onOpponentCardLost?.invoke(it, CardAction.BURNED) }
            if (onDrawCard != null) onDrawCard(self, selfCount)
            else self.drawCards(selfCount, maxHandSize ?: 7).traps.forEach { onTrap?.invoke(it, true) }
            opponent.drawCards(oppCount, opponentMaxHandSize ?: 7).traps.forEach { onTrap?.invoke(it, false) }
        }

        // ── X-kost efekty ─────────────────────────────────────────────────────
        is CardEffect.XScaledAttackPlayer -> {
            val dmg     = (xValue / effect.divisor + self.attackBonus - self.damageMalus).coerceAtLeast(0)
            val wallDmg = dmg.coerceAtMost(opponent.wallHP)
            opponent.wallHP -= wallDmg
            val overflow = dmg - wallDmg
            if (overflow > 0) opponent.castleHP -= overflow
        }

        is CardEffect.XScaledAttackCastle ->
            opponent.castleHP -= (xValue / effect.divisor + self.attackBonus - self.damageMalus).coerceAtLeast(0)

        is CardEffect.XScaledBuildCastle ->
            self.castleHP = (self.castleHP + xValue / effect.divisor).coerceAtMost(MAX_CASTLE)

        is CardEffect.XScaledDualResource -> {
            val amount = xValue / effect.divisor
            self.resources[effect.typeA] = ((self.resources[effect.typeA] ?: 0) + amount).coerceAtMost(MAX_RESOURCE)
            self.resources[effect.typeB] = ((self.resources[effect.typeB] ?: 0) + amount).coerceAtMost(MAX_RESOURCE)
        }

        // Pasivní příznak – transformace probíhá v transformShapeShifters() při startu tahu
        is CardEffect.ShapeShift -> { /* no-op */ }

        is CardEffect.Breakthrough -> if (opponent.castleHP < oppCastleBefore && !opponent.warded) {
            self.brokeThrough = true
            applyEffects(
                listOf(CardEffect.DrawCard(effect.draw)), self, opponent, allCards, xValue,
                onOpponentCardLost, onDrawCard, maxHandSize, onSelfCardLost,
                opponentMaxHandSize, onOverdrawBurn, onTrap
            )
        }

        is CardEffect.WallStrike -> {
            val total = (self.wallHP + self.attackBonus - self.damageMalus).coerceAtLeast(0)
            self.wallHP = 0
            val dmg = total.coerceAtMost(opponent.wallHP)
            opponent.wallHP -= dmg
            if (total > dmg) opponent.castleHP -= total - dmg
        }

        is CardEffect.AttackPerDiscard -> {
            val total = (effect.damage(self.discardPile.size) + self.attackBonus - self.damageMalus).coerceAtLeast(0)
            val dmg   = total.coerceAtMost(opponent.wallHP)
            opponent.wallHP -= dmg
            if (total > dmg) opponent.castleHP -= total - dmg
        }

        is CardEffect.Ward -> self.addAura(AURA_WARD, effect.turns)

        is CardEffect.DispelRandomAura ->
            opponent.auras.filter { it.kind !in CURSE_AURAS }.randomOrNull()?.let { opponent.auras.remove(it) }
        is CardEffect.ExtendAuras -> extendAuras(self, effect.turns)
        is CardEffect.CleanseCurses -> self.auras.removeAll { it.kind in CURSE_AURAS }
        // Přednostně aura, kterou hráč ještě nemá (jinak by se jen obnovila)
        is CardEffect.RandomAura -> (RANDOM_AURAS.filter { c -> self.auras.none { it.kind == c.first } }.ifEmpty { RANDOM_AURAS })
            .random().let { (k, t, n) -> self.addAura(k, t, n) }
        // Přednostně kletba, kterou soupeř ještě nemá (Sinister jich sesílá 3 – jinak by se často jen obnovila)
        is CardEffect.RandomCurse -> (RANDOM_CURSES.filter { c -> opponent.auras.none { it.kind == c.first } }.ifEmpty { RANDOM_CURSES })
            .random().let { (k, t, n) -> castCurse(self, opponent, k, t, n) }

        is CardEffect.RandomCurseCards, is CardEffect.RandomAuraCard -> {
            val curse  = effect is CardEffect.RandomCurseCards
            val count  = if (effect is CardEffect.RandomCurseCards) effect.count else (effect as CardEffect.RandomAuraCard).count
            val toHand = if (effect is CardEffect.RandomCurseCards) effect.toHand else (effect as CardEffect.RandomAuraCard).toHand
            val pool = if (curse) curseCardPool(allCards) else allCards.filter { it.isAuraCard && !it.isPlaceholder }
            if (pool.isNotEmpty()) repeat(count) {
                val tmpl = pool.random()
                val card = tmpl.copy(id = "${tmpl.id}_${java.util.UUID.randomUUID()}", isGenerated = true)
                when {
                    !toHand -> self.deck.add(card)
                    self.hand.size < (maxHandSize ?: 7) -> self.hand.add(card)
                    else -> self.discardPile.add(card)
                }
            }
            if (!toHand) self.deck.shuffle()
        }
        // Karta s aurou z balíčku se přesune navrch a lízne se běžnou cestou (animace, plná ruka); není-li, nelízne nic
        is CardEffect.DrawAuraCard -> {
            val i = self.deck.indexOfFirst { it.isAuraCard }
            if (i > 0) self.deck.add(0, self.deck.removeAt(i))
            if (i >= 0) applyEffects(listOf(CardEffect.DrawCard(1)), self, opponent, allCards, xValue, onOpponentCardLost, onDrawCard, maxHandSize,
                onSelfCardLost, opponentMaxHandSize, onOverdrawBurn, onTrap)
        }
        is CardEffect.DecisionCastAura -> { /* řeší ViewModel */ }
        // Výběr řeší ViewModel; tady jen náhrada, když není co ukrást
        is CardEffect.DecisionStealAura -> if (stealableAuras(opponent).isEmpty())
            self.resources[ResourceType.CHAOS] = ((self.resources[ResourceType.CHAOS] ?: 0) + effect.chaos).coerceAtMost(MAX_RESOURCE)
        is CardEffect.DecisionDispelAura -> { /* řeší ViewModel */ }
        is CardEffect.DecisionChooseEffect, is CardEffect.DecisionDiscardCopies -> { /* řeší ViewModel */ }

        is CardEffect.AddAura ->
            if (effect.onOpponent && effect.kind in CURSE_AURAS) castCurse(self, opponent, effect.kind, effect.turns, effect.amount)
            else (if (effect.onOpponent) opponent else self).addAura(effect.kind, effect.turns, effect.amount)

        is CardEffect.ResourcePerWall ->
            self.resources[effect.type] = ((self.resources[effect.type] ?: 0) + self.wallHP / effect.per.coerceAtLeast(1)).coerceAtMost(MAX_RESOURCE)

        is CardEffect.MomentumAttack -> {
            val total = (effect.base + self.attackCardsThisTurn * effect.bonusPerAttack + self.attackBonus - self.damageMalus).coerceAtLeast(0)
            val dmg   = total.coerceAtMost(opponent.wallHP)
            opponent.wallHP -= dmg
            val overflow = total - dmg
            if (overflow > 0) opponent.castleHP -= overflow
        }

        // Rozhodnutí – asynchronní zpracování ve ViewModelu; applyEffects je pouze no-op
        is CardEffect.DecisionBurnOpponent  -> { /* řeší ViewModel */ }
        is CardEffect.DecisionChooseType    -> { /* řeší ViewModel */ }
        is CardEffect.DecisionFromDiscard   -> { /* řeší ViewModel */ }
        is CardEffect.DecisionFromDeck      -> { /* řeší ViewModel */ }
        is CardEffect.DecisionDrawFromDeck  -> { /* řeší ViewModel */ }
        is CardEffect.DecisionMine          -> { /* řeší ViewModel */ }
        is CardEffect.PeekAndStealHand      -> { /* řeší ViewModel */ }
        is CardEffect.SmartJoker            -> { /* řeší ViewModel */ }
        is CardEffect.DecisionChooseResource -> { /* řeší ViewModel */ }
        is CardEffect.DecisionConvertResource -> { /* řeší ViewModel */ }

        is CardEffect.Mirror -> {
            val src = opponent.lastPlayedCard?.takeUnless { it.isCopyCard }
            if (src != null) {
                // X-kost karta: spotřebuj vlastní zdroje jako X, pak kopíruj efekty
                val mirrorX = if (src.isXCost) {
                    val x = self.resources[src.costType] ?: 0
                    self.resources[src.costType] = 0
                    x
                } else xValue
                applyEffects(
                    src.effects, self, opponent, allCards, mirrorX,
                    onOpponentCardLost, onDrawCard, maxHandSize, onSelfCardLost,
                    opponentMaxHandSize, onOverdrawBurn, onHandCostAfterDraw = onHandCostAfterDraw
                )
            }
        }

        is CardEffect.Clone -> {
            val src = self.lastPlayedCard?.takeUnless { it.isCopyCard }
            if (src != null) {
                // X-kost karta: spotřebuj zbývající zdroje jako X, pak kopíruj efekty
                val cloneX = if (src.isXCost) {
                    val x = self.resources[src.costType] ?: 0
                    self.resources[src.costType] = 0
                    x
                } else xValue
                applyEffects(
                    src.effects, self, opponent, allCards, cloneX,
                    onOpponentCardLost, onDrawCard, maxHandSize, onSelfCardLost,
                    opponentMaxHandSize, onOverdrawBurn, onHandCostAfterDraw = onHandCostAfterDraw
                )
            } else {
                // Fallback: hráč ještě nic nezahrál → +2 magie
                self.resources[ResourceType.MAGIC] = ((self.resources[ResourceType.MAGIC] ?: 0) + 2).coerceAtMost(MAX_RESOURCE)
            }
        }
    }
    if (opponent.warded) { opponent.castleHP = maxOf(opponent.castleHP, oppCastleBefore); opponent.wallHP = maxOf(opponent.wallHP, oppWallBefore) }
    if (self.warded)     { self.castleHP = maxOf(self.castleHP, selfCastleBefore);         self.wallHP = maxOf(self.wallHP, selfWallBefore) }
    // Prokletá brána: kdo ubral hrad nebo hradby, dostane náhodnou kletbu (1× za tah)
    if (!opponent.gateFired && opponent.castleHP + opponent.wallHP < oppCastleBefore + oppWallBefore)
        opponent.auras.firstOrNull { it.kind == AURA_CURSED_GATE && it.turnsLeft > 0 }?.let { gate ->
            opponent.gateFired = true
            applyEffects(List(gate.amount.coerceAtLeast(1)) { CardEffect.RandomCurse }, opponent, self, allCards)
        }
}

/**
 * Nabídka [CardEffect.DecisionCastAura]: volby jako karty (id `__cast_KIND`, art karty, ze které aura je, text jen o auře).
 * Efekt volby je hotové [CardEffect.AddAura]. Nenabízí druh, který by se nevešel; přednost má druh, který na cíli ještě není.
 */
fun castChoices(fx: CardEffect.DecisionCastAura, self: PlayerState, opponent: PlayerState, allCards: List<Card>): List<Card> {
    val target = if (fx.curse) opponent else self
    return (if (fx.curse) RANDOM_CURSES else RANDOM_AURAS).shuffled()
        .filter { (k) -> target.hasAuraSlot(k) || target.auras.any { it.kind == k } }.sortedBy { (k) -> target.auras.any { it.kind == k } }
        .take(fx.picks).mapNotNull { (k, t, n) ->
        allCards.find { it.id == AURA_SOURCE[k] }?.let { castOptionCard(it, CardEffect.AddAura(k, t, n, onOpponent = fx.curse)) }
    }
}

/** Jedna volba [CardEffect.DecisionCastAura] (sdílí offline i online nabídka). */
fun castOptionCard(template: Card, aura: CardEffect.AddAura): Card = template.copy(
    id = "__cast_${aura.kind}",
    name = LanguageManager.cardName(template.id, template.name),
    description = auraPart(LanguageManager.cardDesc(template.id, template.description)).substringBefore(" | "),
    cost = 0, costModifier = 0, effects = listOf(aura), discardEffects = emptyList(), isPlaceholder = true
)

/** Kámen mudrců: celá zásoba suroviny [from] se přemění na [to] (1:1). */
/**
 * Spustí aury na začátku tahu [self] (vrací je [PlayerState.generateResources]):
 * Krvavý měsíc útoky v tomto tahu +N, Cech stavitelů hradby +N, Polní tábor zaútočí za N (s Krvavým měsícem, proti wardu nic), Mor hrad −N.
 */
fun applyAuraTicks(fired0: List<Aura>, self: PlayerState, opponent: PlayerState, allCards: List<Card> = CardRepository.allCards) {
    val fired = fired0.map { cursePower(it, opponent) }   // Prokletá koruna soupeře zesílí kletby na mně
    if (fired.isNotEmpty()) { self.auraTickSeq++; self.lastAuraTick = fired.map { it.kind } }
    applyAuraBonuses(fired, self)
    for (a in fired) applyAuraTick(a, self, opponent, allCards)
}

/** Zrcadlo / Klon, který neměl co kopírovat (jinak se jako poslední karta uloží kopírovaná). Kopírovat ho = nekonečná smyčka. */
val Card.isCopyCard: Boolean get() = effects.any { it is CardEffect.Mirror || it is CardEffect.Clone }

/** Karta s aurou (trvajícím efektem na sobě) – Kniha zaklínadel ji nabízí v Rozhodnutí. Kletby (aura na soupeře) ne. */
val Card.isAuraCard: Boolean get() = effects.any { (it is CardEffect.AddAura && !it.onOpponent) || it is CardEffect.Ward }
/** Rozhodnutí „vyber kartu typu…“: typ karty (Stavba, Útok…), nebo [CHOOSE_AURA] = libovolná karta s aurou. */
fun Card.matchesChooseType(cardType: String): Boolean = when (cardType) {
    CHOOSE_AURA  -> isAuraCard
    CHOOSE_CURSE -> isCurseCard
    else         -> type == cardType
}
const val CHOOSE_AURA = "AURA"
/** Libovolná karta, která sesílá konkrétní kletbu ([isCurseCard]) – Kniha kleteb. */
const val CHOOSE_CURSE = "CURSE"
/** Typ karty do věty „Vyber si kartu typu …“ (klíče [CHOOSE_AURA] / [CHOOSE_CURSE] česky i anglicky). */
fun chooseTypeLabel(cardType: String, ls: AppStrings): String = when (cardType) {
    CHOOSE_AURA  -> ls.auraTagAura.uppercase()
    CHOOSE_CURSE -> ls.auraTagCurse.uppercase()
    else         -> cardType
}

/** Věčný plamen: tvé aury (ne kletby, které na tebe seslal soupeř) vydrží o [turns] kol déle. */
fun extendAuras(self: PlayerState, turns: Int) {
    for (a in self.auras) if (a.kind !in CURSE_AURAS && a.kind != AURA_WARD && a.kind !in PERMANENT_AURAS) a.turnsLeft += turns
}

/** Bonusy k útokům (Krvavý měsíc, Ochromení) – vždy před ostatními tiky, platí i pro tik Polního tábora. */
fun applyAuraBonuses(fired: List<Aura>, self: PlayerState) {
    for (a in fired) when (a.kind) {
        AURA_BLOOD_MOON -> self.attackBonusTurn += a.amount
        AURA_CRIPPLE, AURA_MUD -> self.damageMalusTurn += a.amount
        AURA_WEB -> self.webbedTurn = true
    }
}

/** Účinek jednoho tiku (bez bonusů k útokům – ty řeší [applyAuraBonuses]). */
fun applyAuraTick(a: Aura, self: PlayerState, opponent: PlayerState, allCards: List<Card> = CardRepository.allCards) {
    when (a.kind) {
        AURA_LEGION -> applyEffects(listOf(CardEffect.AttackPlayer(a.amount), CardEffect.AddCardsToDeck(SKELETON_ID, LEGION_SKELETONS)), self, opponent, allCards)
        AURA_SHRINE -> self.resources[ResourceType.MAGIC] = ((self.resources[ResourceType.MAGIC] ?: 0) + a.amount).coerceAtMost(MAX_RESOURCE)
        AURA_QUARRY -> self.resources[ResourceType.STONES] = ((self.resources[ResourceType.STONES] ?: 0) + a.amount).coerceAtMost(MAX_RESOURCE)
        AURA_ALTAR  -> { self.castleHP = (self.castleHP + a.amount).coerceAtMost(MAX_CASTLE); self.wallHP = (self.wallHP + a.amount).coerceIn(0, self.maxWall) }
        AURA_MASONS -> self.wallHP = (self.wallHP + a.amount).coerceIn(0, self.maxWall)
        AURA_CAMP   -> applyEffects(listOf(CardEffect.AttackPlayer(a.amount)), self, opponent, emptyList())
        AURA_PLAGUE -> if (!self.warded) self.castleHP -= a.amount
        AURA_BLEED  -> if (!self.warded) self.castleHP -= a.amount
        AURA_POISON -> if (!self.warded) self.castleHP -= a.amount
        // Strážní věže: oběť ztratí útok
        AURA_WATCH  -> self.resources[ResourceType.ATTACK] = ((self.resources[ResourceType.ATTACK] ?: 0) - a.amount).coerceAtLeast(0)
        // Stavbyvedoucí: náhodná karta STAVBA v ruce zlevní o 1
        AURA_FOREMAN -> applyEffects(listOf(CardEffect.DiscountRandomCard(delta = 1, count = a.amount, cardType = "Stavba")), self, opponent, emptyList())
        // Prokletí: oběť ztratí útok a kámen
        AURA_HEX    -> for (t in listOf(ResourceType.ATTACK, ResourceType.STONES)) self.resources[t] = ((self.resources[t] ?: 0) - a.amount).coerceAtLeast(0)
        // Kletba cen: karty v ruce oběti zdraží
        AURA_PRICE  -> for (i in self.hand.indices) self.hand[i] = self.hand[i].copy(costModifier = self.hand[i].costModifier + a.amount)
        // Pijavice: oběť (vlastník kletby) ztratí hrad, ten, kdo ji seslal, ho získá
        AURA_LEECH  -> if (!self.warded) { val n = minOf(a.amount, self.castleHP.coerceAtLeast(0)); self.castleHP -= n; opponent.castleHP = (opponent.castleHP + n).coerceAtMost(MAX_CASTLE) }
        AURA_BONFIRE -> self.castleHP = (self.castleHP + a.amount).coerceAtMost(MAX_CASTLE)
        AURA_FORGE   -> self.resources[ResourceType.ATTACK] = ((self.resources[ResourceType.ATTACK] ?: 0) + a.amount).coerceAtMost(MAX_RESOURCE)
        AURA_SINKHOLE -> if (!self.warded) self.wallHP = (self.wallHP - a.amount).coerceAtLeast(0)
        // AURA_OBSERVATORY: líz provede volající (auraExtraDraw)
    }
}

/** Očista: možnosti = aury obou stran jako karty (id `__aura_me_KIND` / `__aura_opp_KIND`, art a popis z karty, ze které aura je). */
fun auraOptionCards(self: PlayerState, opponent: PlayerState, allCards: List<Card>): List<Card> {
    val ls = LanguageManager.currentStrings
    fun card(a: Aura, mine: Boolean): Card? {
        val src = AURA_SOURCE[a.kind] ?: return null
        val t = allCards.find { it.id == src } ?: return null
        return auraOptionCard(t, a.kind, mine, a.turnsLeft, ls)
    }
    return self.auras.mapNotNull { card(it, true) } + opponent.auras.mapNotNull { card(it, false) }
}

/** Aury, které jde soupeři ukrást (kletby ne, dosluhující také ne). Server stealableAuras. */
fun stealableAuras(p: PlayerState): List<Aura> = p.auras.filter { it.kind !in CURSE_AURAS && it.turnsLeft > 0 }
/** Zloděj run: nabídka soupeřových aur. */
fun stealOptionCards(opponent: PlayerState, allCards: List<Card>): List<Card> = stealableAuras(opponent).mapNotNull { a ->
    allCards.find { it.id == AURA_SOURCE[a.kind] }?.let { auraOptionCard(it, a.kind, false, a.turnsLeft, LanguageManager.currentStrings) }
}
/** Přesune auru podle volby na hrajícího; vrací název karty aury (pro log) nebo null. */
fun stealChosenAura(chosenId: String, self: PlayerState, opponent: PlayerState): String? {
    val a = stealableAuras(opponent).firstOrNull { "__aura_opp_${it.kind}" == chosenId } ?: return null
    opponent.auras.remove(a)
    self.addAura(a.kind, a.turnsLeft, a.amount)
    return AURA_SOURCE[a.kind]?.let { LanguageManager.cardName(it, it) }
}

/** Jedna volba Očisty (sdílí offline i online nabídka). */
fun auraOptionCard(template: Card, kind: String, mine: Boolean, turns: Int, ls: AppStrings): Card = template.copy(
    id = "__aura_${if (mine) "me" else "opp"}_$kind",
    name = LanguageManager.cardName(template.id, template.name),
    description = if (mine && turns <= 0) ls.auraYoursNow else (if (mine) ls.auraYours else ls.auraTheirs).format(turns),
    cost = 0, costModifier = 0, effects = emptyList(), discardEffects = emptyList(), isPlaceholder = true
)

/** Zruší auru podle volby Očisty; vrací název karty aury (pro log) nebo null. */
fun dispelChosenAura(chosenId: String, self: PlayerState, opponent: PlayerState): String? {
    val mine = chosenId.startsWith("__aura_me_")
    val kind = chosenId.removePrefix("__aura_me_").removePrefix("__aura_opp_")
    val owner = if (mine) self else opponent
    val a = owner.auras.firstOrNull { it.kind == kind } ?: return null
    owner.auras.remove(a)
    if (mine) undoTurnBonus(self, cursePower(a, opponent))
    return AURA_SOURCE[kind]?.let { LanguageManager.cardName(it, it) }
}

/** Kronikář věků: [n] kopií [card] se zamíchá na náhodná místa balíčku. */
fun shuffleCopiesIntoDeck(p: PlayerState, card: Card, n: Int) {
    repeat(n) {
        val c = card.copy(id = "${card.baseId}_${java.util.UUID.randomUUID()}", isGenerated = true, costModifier = 0)
        p.deck.add(kotlin.random.Random.nextInt(p.deck.size + 1), c)
    }
}

/** Zrušená aura, která v tomto tahu tikla (Krvavý měsíc / Ochromení hrajícího), vezme s sebou i bonus k útokům. */
fun undoTurnBonus(p: PlayerState, a: Aura) {
    // attackBonusTurn se nuluje na začátku každého tahu → vrací se jen to, co v tomto tahu opravdu platí
    if (a.kind !in p.lastAuraTick) return
    when (a.kind) {
        AURA_BLOOD_MOON -> if (p.attackBonusTurn > 0) p.attackBonusTurn -= minOf(a.amount, p.attackBonusTurn)
        AURA_CRIPPLE, AURA_MUD -> if (p.damageMalusTurn > 0) p.damageMalusTurn -= minOf(a.amount, p.damageMalusTurn)
        AURA_WEB -> p.webbedTurn = false
    }
}

fun convertResource(p: PlayerState, from: ResourceType, to: ResourceType) {
    if (from == to) return
    val n = p.resources[from] ?: 0
    p.resources[from] = 0
    p.resources[to] = ((p.resources[to] ?: 0) + n).coerceAtMost(MAX_RESOURCE)
}

/**
 * Aktualizuje vizuální vzhled a cenu Klon karet v [hand] podle [playerLastPlayed].
 * Klon stojí o 1 více než originál a zobrazuje jeho art + popis.
 */
fun updateCloneCards(hand: MutableList<Card>, playerLastPlayed: Card?, allCards: List<Card>) {
    for (i in hand.indices) {
        val card = hand[i]
        if (!card.effects.any { it is CardEffect.Clone }) continue
        // Zachovej Kletbu cen / slevy (ModifyHandCost) na Klonu samotném:
        // costModifier karty už může obsahovat +1 přirážku z předchozího běhu
        // této funkce (poznáme podle localizationId) – odečti ji, zbytek je kletba.
        val curse = card.costModifier - (if (card.localizationId == "__clone__") 1 else 0)
        hand[i] = if (playerLastPlayed != null) {
            val srcId = playerLastPlayed.localizationId ?: playerLastPlayed.baseId
            val resolvedDesc = LanguageManager.cardDesc(srcId, playerLastPlayed.description)
            // Předvyřeš i jméno – bez toho by fallback vrátil "Klon" (CS) i v EN
            val resolvedName = LanguageManager.cardName(card.baseId, card.name)
            card.copy(
                localizationId = "__clone__",
                name           = resolvedName,
                // Klon stojí effectiveCost originálu +1 – zohledňuje případnou slevu na originálu
                cost           = playerLastPlayed.effectiveCost,
                costModifier   = 1 + curse,
                costType       = playerLastPlayed.costType,
                artResId       = playerLastPlayed.artResId,
                artBiasX       = playerLastPlayed.artBiasX,
                artBiasY       = playerLastPlayed.artBiasY,
                artScale       = playerLastPlayed.artScale,
                description    = resolvedDesc,
                type           = playerLastPlayed.type,
                // Zvuk kopírované karty: efekty Klonu ([Clone]) by auto-detekce
                // vyhodnotila na generický zvuk → zapeč zvuk zdroje explicitně
                soundResId     = playerLastPlayed.soundResId,
                sound          = playerLastPlayed.sound ?: detectCardSound(playerLastPlayed),
                overlayEffects = playerLastPlayed.effects.filterIsInstance<CardEffect.ConditionalEffect>()
            )
        } else {
            val orig         = allCards.find { it.baseId == card.baseId }
            val resolvedName = LanguageManager.cardName(card.baseId, card.name)
            card.copy(
                localizationId = null,
                name           = resolvedName,
                cost           = orig?.cost     ?: card.cost,
                costModifier   = curse,
                costType       = orig?.costType ?: card.costType,
                artResId       = orig?.artResId,
                artBiasX       = orig?.artBiasX ?: 0f,
                artBiasY       = orig?.artBiasY ?: 0f,
                artScale       = orig?.artScale  ?: 1f,
                description    = orig?.description ?: card.description,
                type           = orig?.type        ?: card.type,
                soundResId     = orig?.soundResId,
                sound          = orig?.sound
            )
        }
    }
}

/** Resetuje Mirror/Clone kartu v [pile] (discardPile/deck) na originální data z [allCards]. */
fun resetMirrorCloneInPile(pile: MutableList<Card>, card: Card, allCards: List<Card>) {
    if (card.effects.none { it is CardEffect.Mirror || it is CardEffect.Clone }) return
    val orig = allCards.find { it.baseId == card.baseId } ?: return
    val idx  = pile.indexOfLast { it.id == card.id }
    if (idx >= 0) pile[idx] = orig.copy(id = card.id, isGenerated = card.isGenerated)
}

/**
 * Aktualizuje vizuální vzhled Mirror karet v [hand] podle [opponentLastPlayed].
 * Zachovává ID, cenu a efekty — mění pouze art a popis.
 * Volat po každém tahu soupeře (v GameViewModel).
 */
fun updateMirrorCards(hand: MutableList<Card>, opponentLastPlayed: Card?, allCards: List<Card>) {
    for (i in hand.indices) {
        val card = hand[i]
        if (!card.effects.any { it is CardEffect.Mirror }) continue
        hand[i] = if (opponentLastPlayed != null) {
            val srcId = opponentLastPlayed.localizationId ?: opponentLastPlayed.baseId
            val resolvedDesc = LanguageManager.cardDesc(srcId, opponentLastPlayed.description)
            val resolvedName = LanguageManager.cardName(card.baseId, card.name)
            card.copy(
                localizationId = "__mirror__",
                name           = resolvedName,
                artResId       = opponentLastPlayed.artResId,
                artBiasX       = opponentLastPlayed.artBiasX,
                artBiasY       = opponentLastPlayed.artBiasY,
                artScale       = opponentLastPlayed.artScale,
                description    = resolvedDesc,
                type           = opponentLastPlayed.type,
                // Zvuk kopírované karty (efekty Zrcadla by daly generický zvuk)
                soundResId     = opponentLastPlayed.soundResId,
                sound          = opponentLastPlayed.sound ?: detectCardSound(opponentLastPlayed),
                overlayEffects = opponentLastPlayed.effects.filterIsInstance<CardEffect.ConditionalEffect>()
            )
        } else {
            val orig         = allCards.find { it.baseId == card.baseId }
            val resolvedName = LanguageManager.cardName(card.baseId, card.name)
            card.copy(
                localizationId = null,
                name           = resolvedName,
                artResId       = orig?.artResId,
                artBiasX       = orig?.artBiasX ?: 0f,
                artBiasY       = orig?.artBiasY ?: 0f,
                artScale       = orig?.artScale  ?: 1f,
                description    = orig?.description ?: card.description,
                type           = orig?.type     ?: card.type,
                soundResId     = orig?.soundResId,
                sound          = orig?.sound
            )
        }
    }
}

/**
 * Vrátí true pokud je karta (nebo její instance) Shapeshifter.
 * Kontroluje jak ShapeShift efekt (originál z balíčku), tak ID prefix "C34"
 * (po transformaci karta ztratí ShapeShift efekt, ale ID zachová prefix).
 */
fun Card.isShapeShifterInstance(): Boolean =
    effects.any { it is CardEffect.ShapeShift } || id.substringBefore("_") == "C34"

/**
 * Transformuje Shapeshifter karty v ruce v náhodné karty z [pool].
 *
 * @param onlyNew  true  → transformuj POUZE netransformované karty (mají stále `ShapeShift` efekt);
 *                        vhodné pro líz uprostřed tahu, aby se již transformované instance nemenily.
 *                 false → transformuj VŠECHNY instance (normální použití na začátku tahu).
 *
 * Volá se na ZAČÁTKU každého tahu (onlyNew = false) i po každém lízu uprostřed tahu (onlyNew = true).
 * Původní instance ID je zachováno, aby Compose LazyRow nerekrekoval slot.
 */
fun transformShapeShifters(hand: MutableList<Card>, pool: List<Card>, onlyNew: Boolean = false) {
    val validPool = pool.filter { tmpl -> tmpl.effects.none { it is CardEffect.ShapeShift } && !tmpl.isPlaceholder }
    if (validPool.isEmpty()) return
    for (i in hand.indices) {
        val shouldTransform = if (onlyNew)
            hand[i].effects.any { it is CardEffect.ShapeShift }   // jen nové, netransformované
        else
            hand[i].isShapeShifterInstance()                       // všechny instance
        if (shouldTransform) {
            val prev = hand[i]
            val tmpl = validPool.random()
            // id stále začíná "C34_" → příští kolo se znovu transformuje
            // costModifier se zachová — sleva od Chaotického mudrce (DecisionChooseType) platí i po transformaci
            // Jméno zůstává "Shapeshifter" (jako Klon/Zrcadlo si drží vlastní jméno);
            // popis je předvyřešen z transformované karty; sentinel "__shapeshifter__" zabraňuje
            // lang lookupu přepsat jméno/popis při recompose.
            val resolvedName = LanguageManager.cardName(prev.baseId, prev.name)
            val resolvedDesc = LanguageManager.cardDesc(tmpl.baseId, tmpl.description)
            hand[i] = tmpl.copy(
                id             = prev.id,
                costModifier   = prev.costModifier,
                name           = resolvedName,
                description    = resolvedDesc,
                localizationId = "__shapeshifter__"
            )
        }
    }
}

fun checkCondition(condition: Condition, player: PlayerState, opponent: PlayerState? = null): Boolean = when (condition) {
    // "Máš X surovin" se vyhodnocuje proti stavu PŘED zaplacením ceny karty
    // (jinak by karta nemohla splnit vlastní podmínku – viz preCostResources).
    is Condition.ResourceAbove -> {
        val r = player.preCostResources ?: player.resources
        (r[condition.type] ?: 0) > condition.threshold
    }
    is Condition.UniqueDeck    -> player.uniqueDeck
    is Condition.OpponentCursed -> opponent?.cursed == true
    is Condition.WallAbove     -> player.wallHP   > condition.threshold
    is Condition.WallBelow     -> player.wallHP   < condition.threshold
    is Condition.CastleAbove    -> player.castleHP > condition.threshold
    is Condition.CastleBelow    -> player.castleHP < condition.threshold
    is Condition.LastPlayedType -> player.lastPlayedType == condition.cardType
    is Condition.ResourceMoreThanOpponent -> {
        val r = player.preCostResources ?: player.resources
        val playerRes   = r[condition.type]        ?: 0
        val opponentRes = opponent?.resources?.get(condition.type) ?: 0
        playerRes > opponentRes
    }
}

/**
 * Efekty karty při zahrání včetně trvalého posílení útoku ([PlayerState.cardAttackBoost], Lich → Kostlivci):
 * první „Zaútočí za N“ dostane bonus. Bez posílení vrací [Card.effects] beze změny.
 */
fun Card.playEffects(p: PlayerState): List<CardEffect> {
    val b = p.attackBoostFor(baseId)
    if (b == 0) return effects
    var done = false
    return effects.map { if (!done && it is CardEffect.AttackPlayer) { done = true; it.copy(amount = it.amount + b) } else it }
}
