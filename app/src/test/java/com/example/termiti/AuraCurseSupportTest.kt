package com.example.termiti

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Podpora aur a kleteb: Lovec duší "188", Praporečník "189", Runový kameník "190", Prokletá brána "191", Kniha kleteb "192", Probuzení run "193". */
class AuraCurseSupportTest {
    /** Šablony všech karet aur a kleteb (stačí id, aura a název). */
    private val cards: List<Card> = (RANDOM_CURSES.map { it to true } + RANDOM_AURAS.map { it to false }).map { (a, curse) ->
        Card(AURA_SOURCE.getValue(a.first), a.first, "Zaútočí za 4. **Kletba (3):** hrad −3. | **Zahození:** nic.", 3, ResourceType.MAGIC,
            effects = listOf(CardEffect.AttackPlayer(4), CardEffect.AddAura(a.first, a.second, a.third, onOpponent = curse)))
    }
    private fun cast(fx: CardEffect.DecisionCastAura, me: PlayerState, opp: PlayerState): List<Card> = castChoices(fx, me, opp, cards)

    @Test fun chosenCurseLandsOnOpponentWithoutRestOfCard() {
        val me = PlayerState(); val opp = PlayerState(castleHP = 30, wallHP = 10)
        val fx = CardEffect.DecisionCastAura(curse = true)
        val opts = cast(fx, me, opp)
        assertEquals(4, opts.map { it.id }.toSet().size)
        assertTrue(opts.all { it.id.startsWith("__cast_") && "Zaútočí" !in it.description && "Zahození" !in it.description })
        applyEffects(opts[0].effects, me, opp, cards)
        assertEquals(1, opp.auras.size); assertTrue(opp.auras[0].kind in CURSE_AURAS)
        assertEquals(30, opp.castleHP); assertEquals(10, opp.wallHP)          // útok z karty se neprovede
        assertTrue(me.auras.isEmpty())
    }

    @Test fun codexProlongsChosenCurse() {
        val me = PlayerState(); val opp = PlayerState(); me.addAura(AURA_CODEX, 1, 1)
        val fx = CardEffect.DecisionCastAura(curse = true)
        val c = cast(fx, me, opp)[0]; applyEffects(c.effects, me, opp, cards)
        assertEquals((c.effects[0] as CardEffect.AddAura).turns + 1, opp.auras.single().turnsLeft)
    }

    @Test fun fullSlotsOfferOnlyRefresh() {
        val me = PlayerState(); val opp = PlayerState()
        listOf(AURA_FORGE, AURA_SHRINE, AURA_QUARRY).forEach { me.addAura(it, 1, 3) }
        val opts = cast(CardEffect.DecisionCastAura(), me, opp)
        assertEquals(setOf(AURA_FORGE, AURA_SHRINE, AURA_QUARRY), opts.map { it.id.removePrefix("__cast_") }.toSet())
    }

    @Test fun bannermanDrawsOnlyAuraCards() {
        val plain = Card("001", "Útok", "", 2, ResourceType.ATTACK, effects = listOf(CardEffect.AttackPlayer(6)))
        val altar = cards.first { it.id == "174" }
        val me = PlayerState(); me.deck.clear(); me.hand.clear(); me.deck.addAll(listOf(plain.copy(id = "001_a"), plain.copy(id = "001_b"), altar))
        applyEffects(listOf(CardEffect.DrawAuraCard), me, PlayerState(), cards)
        assertEquals("174", me.hand.single().id)
        applyEffects(listOf(CardEffect.DrawAuraCard), me, PlayerState(), cards)
        assertEquals(1, me.hand.size)   // v balíčku už aura není → nelízne nic
        assertEquals(2, me.deck.size)
        applyEffects(listOf(CardEffect.RandomAuraCard()), me, PlayerState(), cards)
        assertTrue(me.hand[1].isAuraCard && me.hand[1].isGenerated)
        val n = me.deck.size
        applyEffects(listOf(CardEffect.RandomAuraCard(2, toHand = false)), me, PlayerState(), cards)   // Probuzení run: 2 aury do balíčku
        assertEquals(n + 2, me.deck.size)
        assertEquals(2, me.deck.count { it.isAuraCard && it.isGenerated })
    }

    @Test fun cursedGateFiresOncePerTurn() {
        val me = PlayerState(castleHP = 30, wallHP = 30); val att = PlayerState()
        me.addAura(AURA_CURSED_GATE, 2, 1)
        applyEffects(listOf(CardEffect.BuildWall(3)), att, me, cards)
        assertTrue(att.auras.isEmpty())                                          // stavění bránu nespustí
        repeat(2) { applyEffects(listOf(CardEffect.AttackPlayer(5)), att, me, cards) }
        assertEquals(1, att.auras.size); assertTrue(att.auras[0].kind in CURSE_AURAS)
        me.generateResources()
        applyEffects(listOf(CardEffect.AttackPlayer(5)), att, me, cards)
        assertEquals(2, att.auras.size)                                          // druhý soupeřův tah
        me.generateResources(); assertFalse(me.auras.any { it.kind == AURA_CURSED_GATE })
    }

    @Test fun bookOfCursesOffersOnlyCurseCards() {
        val opts = decisionOptions(CardEffect.DecisionChooseType(CHOOSE_CURSE, 4, 2), PlayerState(), PlayerState(), cards) { _, _ -> cards[0] }
        assertEquals(4, opts.size); assertTrue(opts.all { it.isCurseCard && it.costModifier == -2 })
    }

    @Test fun copyOfEmptyCopyDoesNotLoop() {
        val mirror = Card("C98", "Zrcadlo", "", 1, ResourceType.CHAOS, effects = listOf(CardEffect.Mirror))
        val clone = Card("C99", "Klon", "", 1, ResourceType.CHAOS, effects = listOf(CardEffect.Clone))
        val me = PlayerState(); val opp = PlayerState()
        me.lastPlayedCard = clone; opp.lastPlayedCard = mirror
        val magic = me.resources[ResourceType.MAGIC] ?: 0
        applyEffects(mirror.effects, me, opp, cards)
        applyEffects(clone.effects, me, opp, cards)
        assertEquals(magic + 2, me.resources[ResourceType.MAGIC])   // Klon nemá co kopírovat → +2 magie
    }

    @Test fun runeThiefTakesAuraOrGivesChaos() {
        val me = PlayerState(); val opp = PlayerState(); val fx = CardEffect.DecisionStealAura(3)
        val chaos = me.resources[ResourceType.CHAOS] ?: 0
        opp.addAura(AURA_PLAGUE, 3, 3)                                  // kletba na soupeři se ukrást nedá
        assertTrue(stealOptionCards(opp, cards).isEmpty())
        applyEffects(listOf(fx), me, opp, cards)
        assertEquals(chaos + 3, me.resources[ResourceType.CHAOS])
        opp.addAura(AURA_FORGE, 2, 3)
        applyEffects(listOf(fx), me, opp, cards)
        assertEquals(chaos + 3, me.resources[ResourceType.CHAOS])       // je co ukrást → chaos už nepřibude
        stealChosenAura(stealOptionCards(opp, cards).single().id, me, opp)
        assertEquals(listOf(Aura(AURA_FORGE, 2, 3)), me.auras.toList())
        assertEquals(listOf(AURA_PLAGUE), opp.auras.map { it.kind })
    }
}
