package com.example.termiti

import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Rect
import com.example.termiti.R
import androidx.annotation.DrawableRes
import androidx.compose.animation.Animatable
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Vrátí true/false pokud karta má podmínkový efekt a je/není splněn.
 * Vrátí null pokud karta žádnou podmínku nemá.
 * Prochází všechny efekty, ne jen první (podmínka může být i na 2. místě).
 */
internal fun cardConditionMet(
    card: Card,
    resources: Map<ResourceType, Int>,
    wallHp: Int,
    castleHp: Int,
    oppResources: Map<ResourceType, Int> = emptyMap(),
    lastPlayedType: String? = null,
    /** Hradby soupeře – pro Průlom ([CardEffect.Breakthrough]): útok zasáhne hrad, jen když je přeroste. null = neznámé. */
    oppWallHp: Int? = null,
    /** Je na soupeři kletba (Obří pavouk)? */
    oppCursed: Boolean = false,
    /** Nejsou v mém lízacím balíčku dvě stejné karty (Poslední svého rodu)? */
    uniqueDeck: Boolean = false
): Boolean? {
    val src = card.fxSource().effects   // Zrcadlo / Klon / Shapeshifter: efekty kopírované karty
    if (oppWallHp != null && src.any { it is CardEffect.Breakthrough }) {
        val attack = src.filterIsInstance<CardEffect.AttackPlayer>().sumOf { it.amount }
        return attack > oppWallHp
    }
    val conditionalEffects = card.effects.filterIsInstance<CardEffect.ConditionalEffect>()
        .ifEmpty { card.overlayEffects.filterIsInstance<CardEffect.ConditionalEffect>() }
        .ifEmpty { src.filterIsInstance<CardEffect.ConditionalEffect>() }
    if (conditionalEffects.isEmpty()) return null

    return conditionalEffects.all { ce ->
        when (val c = ce.condition) {
            is Condition.ResourceAbove            -> (resources[c.type] ?: 0) > c.threshold
            is Condition.OpponentCursed           -> oppCursed
            is Condition.UniqueDeck               -> uniqueDeck
            is Condition.WallAbove                -> wallHp   > c.threshold
            is Condition.WallBelow                -> wallHp   < c.threshold
            is Condition.CastleAbove              -> castleHp > c.threshold
            is Condition.CastleBelow              -> castleHp < c.threshold
            is Condition.LastPlayedType           -> lastPlayedType == c.cardType
            is Condition.ResourceMoreThanOpponent -> (resources[c.type] ?: 0) > (oppResources[c.type] ?: 0)
        }
    }
}

// ─── New Resource Panel ───────────────────────────────────────────────────────


// ─── Player Panel ─────────────────────────────────────────────────────────────


// ─── Hand ─────────────────────────────────────────────────────────────────────
// ComboYellow → GameColors.kt

/**
 * Časování animace lízání. Sdílí ho ruka i mulligan ([MulliganOverlay]) —
 * lízání má v obou vypadat stejně, a když se to drží na dvou místech, rozejde se.
 */
const val DRAW_STAGGER_MS = 500L
const val DRAW_FLIGHT_MS  = 450

