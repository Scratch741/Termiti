package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Archetypy Nekromant (Kostlivec, Vyvolání nemrtvých, Nemrtvá legie, Kostěný drak) a Aury (Kniha zaklínadel, Svatyně, Kamenolom, Věčný plamen, Oltář světla). */
class ArchetypeCardsTest {
    private val allCards: List<Card> by lazy {
        val f = listOf("src/main/assets/cards.json", "app/src/main/assets/cards.json").map(::File).first { it.exists() }
        CardRepository.parseCardsJson(f.readText())
    }
    private fun card(id: String) = allCards.first { it.id == id }
    private fun startTurn(p: PlayerState, opp: PlayerState): List<Aura> = p.generateResources().also { applyAuraTicks(it, p, opp, allCards) }
    private fun filler(n: Int) = List(n) { Card(id = "f$it", name = "f", description = "", cost = 1, costType = ResourceType.MAGIC, effects = emptyList()) }

    @Test fun raiseDeadPutsThreeSkeletonsInHandAndDiscardShufflesTwo() {
        val me = PlayerState(); val opp = PlayerState()
        applyEffects(card("167").effects, me, opp, allCards, maxHandSize = 7)
        assertEquals(3, me.hand.count { it.baseId == SKELETON_ID })
        assertTrue(me.hand.all { it.isGenerated && it.isCombo })
        val deck0 = me.deck.size
        applyEffects(card("167").discardEffects, me, opp, allCards)
        assertEquals(deck0 + 2, me.deck.size)
    }

    @Test fun raiseDeadOverflowGoesToDiscardPile() {
        val me = PlayerState().also { it.hand.addAll(filler(6)) }; val opp = PlayerState()
        applyEffects(card("167").effects, me, opp, allCards, maxHandSize = 7)
        assertEquals(7, me.hand.size)
        assertEquals(2, me.discardPile.count { it.baseId == SKELETON_ID })
    }

    @Test fun boneDragonAttacksForTenPlusHalfOfDiscardPile() {
        val me = PlayerState().also { it.discardPile.addAll(filler(9)) }; val opp = PlayerState(wallHP = 0, castleHP = 40)
        applyEffects(card("169").effects, me, opp, allCards)
        assertEquals(40 - (10 + 4), opp.castleHP)
    }

    @Test fun legionTicksAttackAndShuffleSkeleton() {
        val me = PlayerState(); val opp = PlayerState(wallHP = 0, castleHP = 30)
        applyEffects(card("168").effects, me, opp, allCards)
        repeat(4) { startTurn(me, opp) }                                 // aura (3) tikne třikrát
        assertEquals(30 - 3 * 5, opp.castleHP)
        assertEquals(3 * LEGION_SKELETONS, me.deck.count { it.baseId == SKELETON_ID })
    }

    @Test fun lichShufflesAndBoostsSkeletonsWhileAuraLasts() {
        val me = PlayerState(); val opp = PlayerState(wallHP = 0, castleHP = 40)
        applyEffects(card("175").playEffects(me), me, opp, allCards)
        assertEquals(40 - 8, opp.castleHP)
        assertEquals(3, me.deck.count { it.baseId == SKELETON_ID })
        assertEquals(4, me.attackBoostFor(SKELETON_ID))
        // Trvalá aura: tahy ani Věčný plamen ji nemění
        repeat(5) { startTurn(me, opp) }
        extendAuras(me, 2)
        assertEquals(1, me.auras.single { it.kind == AURA_LICH }.turnsLeft)
        // Kostlivec útočí za 4 + 4; soupeřův bez aury za 4
        val skel = me.deck.first { it.baseId == SKELETON_ID }
        val before = opp.castleHP
        applyEffects(skel.playEffects(me), me, opp, allCards)
        assertEquals(before - 8, opp.castleHP)
        assertEquals(listOf(CardEffect.AttackPlayer(4)), card(SKELETON_ID).playEffects(opp))
        // Zrušení aury (Očista / Průzkumník) posílení vezme
        me.auras.removeAll { it.kind == AURA_LICH }
        assertEquals(0, me.attackBoostFor(SKELETON_ID))
        assertEquals(false, card(SKELETON_ID).isPlaceholder)   // běžná karta do balíčku
    }

    @Test fun shrineQuarryAndAltarTick() {
        val me = PlayerState(castleHP = 20, wallHP = 0); val opp = PlayerState()
        applyEffects(card("171").effects + card("172").effects + card("174").effects, me, opp, allCards)
        assertEquals(26, me.castleHP)
        val mag0 = me.resources[ResourceType.MAGIC] ?: 0; val st0 = me.resources[ResourceType.STONES] ?: 0
        startTurn(me, opp)
        assertEquals(mag0 + 3 + (me.mines[ResourceType.MAGIC] ?: 0), me.resources[ResourceType.MAGIC])
        assertEquals(st0 + 3 + (me.mines[ResourceType.STONES] ?: 0), me.resources[ResourceType.STONES])
        assertEquals(29, me.castleHP); assertEquals(3, me.wallHP)
    }

    @Test fun eternalFlameExtendsOwnAurasButNotCurses() {
        val me = PlayerState(); val opp = PlayerState()
        applyEffects(listOf(CardEffect.AddAura(AURA_FORGE, 3, 3)), me, opp, emptyList())
        applyEffects(listOf(CardEffect.AddAura(AURA_PLAGUE, 3, 3, onOpponent = true)), opp, me, emptyList())
        applyEffects(card("173").effects, me, opp, allCards)
        assertEquals(5, me.auras.first { it.kind == AURA_FORGE }.turnsLeft)
        assertEquals(3, me.auras.first { it.kind == AURA_PLAGUE }.turnsLeft)
    }

    @Test fun eternalFlameDiscardGivesRandomAura() {
        val me = PlayerState(); val opp = PlayerState()
        applyEffects(card("173").discardEffects, me, opp, allCards)
        assertEquals(1, me.auras.size)
        assertTrue(me.auras[0].kind in RANDOM_AURAS.map { it.first })
    }

    @Test fun leechStealsCastleEachTurnAndIdolCurses() {
        val me = PlayerState(castleHP = 40); val opp = PlayerState(castleHP = 40)
        applyEffects(card("176").effects, me, opp, allCards)
        assertEquals(AURA_LEECH, opp.auras.single().kind)
        repeat(4) { startTurn(opp, me) }                                  // kletba (3) tikne třikrát
        assertEquals(40 - 9, opp.castleHP); assertEquals(40 + 9, me.castleHP)   // 3× ukradne 3
        assertTrue(opp.auras.none { it.kind == AURA_LEECH })
        // Prokletý idol: útok 3 a vždy kletba na soupeře, nikdy aura na sebe
        repeat(20) {
            val a = PlayerState(); val b = PlayerState()
            applyEffects(card("177").effects, a, b, allCards)
            assertTrue(a.auras.isEmpty()); assertEquals(1, b.auras.size); assertTrue(b.auras[0].kind in CURSE_AURAS)
        }
        assertEquals(3, card("161").cost)   // Kovárna za 3 jako Svatyně a Kamenická huť
    }

    @Test fun foremanBleedingAndWatchtowersTick() {
        val me = PlayerState(castleHP = 30); val opp = PlayerState(castleHP = 40, wallHP = 0)
        // Stavbyvedoucí: hrad +3 hned, pak každý můj tah zlevní 1 kartu STAVBA v ruce o 1
        me.hand.add(card("182")); me.hand.add(card("001"))
        applyEffects(card("178").effects, me, opp, allCards)
        assertEquals(33, me.castleHP)
        repeat(3) { startTurn(me, opp) }
        assertEquals(-3, me.hand.first { it.baseId == "182" }.costModifier)
        assertEquals(0, me.hand.first { it.baseId == "001" }.costModifier)
        // Krvácení a Mor jsou různé kletby → běží současně
        applyEffects(card("179").effects + card("C50").effects, me, opp, allCards)
        assertEquals(40 - 4 - 5, opp.castleHP)
        assertEquals(setOf(AURA_BLEED, AURA_PLAGUE), opp.auras.map { it.kind }.toSet())
        startTurn(opp, me)
        assertEquals(31 - 3 - 3, opp.castleHP)   // Krvácení −3, Mor −3
        // Strážní věže: hradby +13, soupeř každý tah ztratí 3 útoku (2 kola)
        val o2 = PlayerState().also { it.mines.clear(); it.resources[ResourceType.ATTACK] = 5 }; val m2 = PlayerState(wallHP = 0)
        applyEffects(card("183").effects, m2, o2, allCards)
        assertEquals(13, m2.wallHP)
        startTurn(o2, m2)
        assertEquals(2, o2.resources[ResourceType.ATTACK])
        // Hradní kaple ruší kletby
        applyEffects(card("182").effects, o2, m2, allCards)
        assertTrue(o2.auras.none { it.kind in CURSE_AURAS })
    }

    /** Běžné kletby: Otrávený šíp (útok + vlastní kletba) a Rozbahněná cesta (hradby + slabší Ochromení). */
    @Test fun commonCurses() {
        val me = PlayerState(castleHP = 40, wallHP = 0); val opp = PlayerState(castleHP = 40, wallHP = 0)
        applyEffects(card("196").effects, me, opp, allCards)
        assertEquals(37, opp.castleHP)
        applyEffects(card("197").effects, me, opp, allCards)
        assertEquals(6, me.wallHP)
        // stejný druh kletby se nesčítá: druhý šíp jen obnoví kola
        applyEffects(card("196").effects, me, opp, allCards)
        startTurn(opp, me)
        assertEquals(40 - 3 - 3 - 2, opp.castleHP)
        applyEffects(listOf(CardEffect.AttackPlayer(8)), opp, me, allCards)
        assertEquals(40, me.castleHP); assertEquals(0, me.wallHP)   // 8 − 2 = 6
        startTurn(opp, me)
        assertEquals(30, opp.castleHP)
        // Otrava je vlastní kletba: Mor nepřepíše ani neprodlouží, běží vedle něj
        applyEffects(card("C50").effects + card("196").effects, me, opp, allCards)
        assertEquals(Triple(AURA_PLAGUE, 3, 3), opp.auras.first { it.kind == AURA_PLAGUE }.let { Triple(it.kind, it.turnsLeft, it.amount) })
        assertEquals(Triple(AURA_POISON, 2, 2), opp.auras.first { it.kind == AURA_POISON }.let { Triple(it.kind, it.turnsLeft, it.amount) })
        val before = opp.castleHP
        startTurn(opp, me)
        assertEquals(before - 3 - 2, opp.castleHP)
        assertEquals("196", AURA_SOURCE[AURA_POISON])
    }

    @Test fun ratDenAndSkeletonWarlord() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 40, wallHP = 10)
        applyEffects(card("180").effects, me, opp, allCards)
        assertEquals(36, opp.castleHP)
        assertEquals(1, opp.deck.count { it.baseId == "134" })
        applyEffects(card("181").effects, me, opp, allCards, maxHandSize = 7)
        assertEquals(2, me.hand.count { it.baseId == SKELETON_ID })
    }

    @Test fun priceCurseAndHexTickOnVictimsTurn() {
        val me = PlayerState(); val opp = PlayerState()
        opp.hand.addAll(filler(3))
        applyEffects(card("121").effects + card("107").effects, me, opp, allCards)
        assertEquals(setOf(AURA_PRICE, AURA_HEX), opp.auras.map { it.kind }.toSet())
        assertTrue(opp.hand.all { it.costModifier == 0 })                  // zdraží až na začátku soupeřova tahu
        opp.resources[ResourceType.ATTACK] = 5; opp.resources[ResourceType.STONES] = 1
        opp.mines.clear()
        startTurn(opp, me)
        assertTrue(opp.hand.all { it.costModifier == 1 })
        assertEquals(3, opp.resources[ResourceType.ATTACK]); assertEquals(0, opp.resources[ResourceType.STONES])
        assertTrue(opp.auras.none { it.kind == AURA_PRICE })                // Kletba (1) po jednom tiku zmizí
        startTurn(opp, me)
        assertEquals(1, opp.resources[ResourceType.ATTACK])                 // Prokletí (2) tikne podruhé
        assertTrue(opp.auras.isEmpty())
    }

    @Test fun crippleReducesAllDamage() {
        val me = PlayerState(castleHP = 50, wallHP = 10); val opp = PlayerState()
        applyEffects(card("163").effects, me, opp, allCards)              // Ochromení na soupeře
        opp.mines.clear(); startTurn(opp, me)
        applyEffects(listOf(CardEffect.AttackCastle(8), CardEffect.AttackWall(5), CardEffect.AttackPlayer(2)), opp, me, allCards)
        assertEquals(50 - 5, me.castleHP)    // hrad 8 − 3
        assertEquals(10 - 2, me.wallHP)      // hradby 5 − 3, útok 2 − 3 = 0
    }

    @Test fun cleansingRemovesAllOwnCursesButKeepsAuras() {
        val me = PlayerState(); val opp = PlayerState()
        me.addAura(AURA_PLAGUE, 3, 3); me.addAura(AURA_SINKHOLE, 3, 6); me.addAura(AURA_BONFIRE, 2, 3)
        opp.addAura(AURA_FORGE, 3, 3)
        applyEffects(card("159").effects, me, opp, allCards)
        assertEquals(listOf(AURA_BONFIRE), me.auras.map { it.kind })
        assertEquals(listOf(AURA_FORGE), opp.auras.map { it.kind })   // soupeřovy aury Očista neruší (to Průzkumník)
    }

    @Test fun bookOfEnchantmentsOffersOnlyAuraCards() {
        val fx = card("170").effects.single() as CardEffect.DecisionChooseType
        val opts = decisionOptions(fx, PlayerState(), PlayerState(), allCards) { _, _ -> card("001") }
        assertEquals(4, opts.size)
        assertTrue(opts.all { it.isAuraCard && it.costModifier == -2 })
        // Kletby (Mor, Propadlina, Ochromení) nejsou karty s aurou – Kniha je nikdy nenabídne
        repeat(30) {
            val o = decisionOptions(fx, PlayerState(), PlayerState(), allCards) { _, _ -> card("001") }
            assertTrue(o.none { c -> c.effects.any { (it as? CardEffect.AddAura)?.onOpponent == true } })
        }
        assertTrue(listOf("C50", "C51", "163").none { card(it).isAuraCard })
    }
}
