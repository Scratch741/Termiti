package com.example.termiti

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================
// CardKeywords.kt – vysvětlivky klíčových slov vedle velkého náhledu karty (jako v Hearthstone)
// ============================================================

/** Klíčové slovo v textu karty, které si zaslouží vysvětlení. Pořadí = pořadí vysvětlivek. */
enum class CardKeyword { COMBO, DECISION, AURA, CURSE, THIS_TURN, X_COST, TRAP, DISCARD }

internal fun CardKeyword.title(s: AppStrings): String = when (this) {
    CardKeyword.COMBO     -> s.kwCombo
    CardKeyword.DECISION  -> s.kwDecision
    CardKeyword.AURA      -> s.kwAura
    CardKeyword.CURSE     -> s.kwCurse
    CardKeyword.THIS_TURN -> s.kwThisTurn
    CardKeyword.X_COST    -> s.kwXCost
    CardKeyword.TRAP      -> s.kwTrap
    CardKeyword.DISCARD   -> s.kwDiscard
}

private fun CardKeyword.text(s: AppStrings): String = when (this) {
    CardKeyword.COMBO     -> s.kwComboDesc
    CardKeyword.DECISION  -> s.kwDecisionDesc
    CardKeyword.AURA      -> s.kwAuraDesc
    CardKeyword.CURSE     -> s.kwCurseDesc
    CardKeyword.THIS_TURN -> s.kwThisTurnDesc
    CardKeyword.X_COST    -> s.kwXCostDesc
    CardKeyword.TRAP      -> s.kwTrapDesc
    CardKeyword.DISCARD   -> s.kwDiscardDesc
}

/** Klíčová slova, která přináší jeden efekt. */
private fun CardEffect.keywords(): List<CardKeyword> = when (this) {
    // CURSED_GATE je aura, která soupeři rozdává kletby – vysvětlí se obojí
    is CardEffect.AddAura -> if (onOpponent) listOf(CardKeyword.CURSE) else listOfNotNull(CardKeyword.AURA, CardKeyword.CURSE.takeIf { kind == "CURSED_GATE" })
    is CardEffect.RandomAura, is CardEffect.RandomAuraCard, is CardEffect.DrawAuraCard, is CardEffect.ExtendAuras, is CardEffect.Ward,
    is CardEffect.DispelRandomAura -> listOf(CardKeyword.AURA)
    is CardEffect.DecisionStealAura -> listOf(CardKeyword.DECISION, CardKeyword.AURA)
    is CardEffect.DecisionCastAura -> listOf(CardKeyword.DECISION, if (curse) CardKeyword.CURSE else CardKeyword.AURA)
    is CardEffect.CleanseCurses, is CardEffect.RandomCurse, is CardEffect.RandomCurseCards -> listOf(CardKeyword.CURSE)
    is CardEffect.CloneNextPlayed, is CardEffect.DrawPerCardPlayed, is CardEffect.GainResourcePerCardPlayed,
    is CardEffect.GainCastlePerCardPlayed -> listOf(CardKeyword.THIS_TURN)
    is CardEffect.Breakthrough, is CardEffect.NextCardIsCombo -> listOf(CardKeyword.COMBO)
    is CardEffect.TrapOnDraw -> listOf(CardKeyword.TRAP)
    is CardEffect.ConditionalEffect -> effect.keywords() + (if (condition == Condition.OpponentCursed) listOf(CardKeyword.CURSE) else emptyList())
    is CardEffect.DecisionChooseType -> listOf(CardKeyword.DECISION) + when (cardType) {
        "AURA"  -> listOf(CardKeyword.AURA)
        "CURSE" -> listOf(CardKeyword.CURSE)
        else    -> emptyList()
    }
    is CardEffect.DecisionChooseEffect -> listOf(CardKeyword.DECISION) + options.flatten().flatMap { it.keywords() }
    else -> if (isDecision) listOf(CardKeyword.DECISION) else emptyList()
}

/** Klíčová slova karty bez opakování. Zrcadlo a Klon mění jen popis, proto se hledá i v textu [desc]. */
internal fun cardKeywords(card: Card, desc: String, s: AppStrings): List<CardKeyword> {
    val found = (card.effects + card.discardEffects).flatMap { it.keywords() }.toMutableSet()
    if (card.isCombo) found += CardKeyword.COMBO
    if (card.isXCost) found += CardKeyword.X_COST
    if (card.discardEffects.isNotEmpty()) found += CardKeyword.DISCARD
    for (k in listOf(CardKeyword.DECISION, CardKeyword.AURA, CardKeyword.CURSE, CardKeyword.THIS_TURN, CardKeyword.DISCARD))
        if (desc.contains("**" + k.title(s), ignoreCase = true)) found += k
    if (desc.contains("[Combo]", ignoreCase = true)) found += CardKeyword.COMBO
    return found.sorted()
}

/** Šířka sloupce vysvětlivek. */
internal val KEYWORD_COLUMN = 172.dp

/** Sloupec vysvětlivek ke kartě; bez klíčových slov je prázdný. */
@Composable
internal fun KeywordColumn(card: Card, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val words = cardKeywords(card, card.displayDescription, s)
    if (words.isEmpty()) return
    Column(modifier.width(KEYWORD_COLUMN), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Karta s mnoha slovy: písmo o stupeň menší, ať se sloupec vejde na výšku displeje
        val small = words.size > 3
        words.forEach { k ->
            Column(
                Modifier.fillMaxWidth().forgedPanel(alpha = 0.97f).padding(horizontal = 12.dp, vertical = if (small) 7.dp else 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(k.title(s), style = obsLabelStyle(if (small) 11.sp else 12.sp, BronzeText, letterSpacing = 1.sp))
                Text(glueNumbers(k.text(s)), color = Color(0xFFDDD0B0), fontSize = if (small) 10.sp else 11.sp, lineHeight = if (small) 13.sp else 14.sp)
            }
        }
    }
}

// ── Karty, které karta vytváří ───────────────────────────────────────────────

/** Id karet, které efekt vloží do balíčku nebo do ruky. */
private fun CardEffect.spawnIds(): List<String> = when (this) {
    is CardEffect.AddCardsToDeck    -> listOf(cardId)
    is CardEffect.AddCardsToHand    -> listOf(cardId)
    is CardEffect.AddToOpponentDeck -> listOf(cardId)
    is CardEffect.ExplodeCards      -> listOf(cardId)
    is CardEffect.DecisionChooseEffect -> options.flatten().flatMap { it.spawnIds() }.distinct()
    is CardEffect.ConditionalEffect -> effect.spawnIds()
    is CardEffect.TrapOnDraw        -> effect.spawnIds()
    else                            -> emptyList()
}

/**
 * Karty, které [card] vytváří (Hlava hydry, Bomba, krysy…), i další kroky řetězu (Prastarý kolos → Probuzení →
 * Úder kolosu); nejvýš [max], nejdřív přímé. Ve hře má karta id s příponou, porovnává se proto baseId.
 */
internal fun spawnedCards(card: Card, all: List<Card> = CardRepository.allCards, max: Int = 2): List<Card> {
    val found = mutableListOf<Card>()
    var level = listOf(card)
    while (level.isNotEmpty() && found.size < max) {
        level = level.flatMap { c -> (c.effects + c.discardEffects).flatMap { it.spawnIds() } }.distinct()
            .mapNotNull { id -> all.find { it.id == id } }
            .filter { c -> c.id != card.baseId && found.none { it.id == c.id } }
        found += level
    }
    return found.take(max)
}
