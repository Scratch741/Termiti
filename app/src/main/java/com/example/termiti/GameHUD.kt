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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    oppWallHp: Int? = null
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
            is Condition.WallAbove                -> wallHp   > c.threshold
            is Condition.WallBelow                -> wallHp   < c.threshold
            is Condition.CastleAbove              -> castleHp > c.threshold
            is Condition.CastleBelow              -> castleHp < c.threshold
            is Condition.LastPlayedType           -> lastPlayedType == c.cardType
            is Condition.ResourceMoreThanOpponent -> (resources[c.type] ?: 0) > (oppResources[c.type] ?: 0)
        }
    }
}

// ─── New Top Bar ──────────────────────────────────────────────────────────────

@Composable
fun NewTopBar(
    playerDeckSize: Int,
    aiDeckSize: Int,
    isPlayerTurn: Boolean,
    isComboTurn: Boolean,
    currentTurn: Int,
    arenaWins: Int = -1,
    playerLabel: String = "Hráč",
    playerAvatar: String = "player_icon_1",
    playerLevel: Int = -1,
    opponentLabel: String = "Nepřítel",
    opponentAvatar: String = "enemy_icon_1",
    opponentLevel: Int = -1,
    onMenu: () -> Unit,
    playerTimerText: String? = null,
    playerTimerColor: Color = Color(0xFF4CAF50),
    oppTimerText: String? = null,
    oppTimerColor: Color = Color(0xFF4CAF50),
    playerPassives: List<PassiveAbility> = emptyList(),
    aiPassives: List<PassiveAbility> = emptyList(),
    /** Trvající efekty (aury) – odznaky s počtem kol vedle pasivek. */
    playerAuras: List<Aura> = emptyList(),
    aiAuras: List<Aura> = emptyList(),
    /** Tutoriál: odznaky hráčových aur svítí zlatě. */
    glowPlayerAuras: Boolean = false,
    /** Rub karet soupeře u jeho počítadla balíčku (kampaň podle lokace, online podle soupeřova profilu). */
    @DrawableRes opponentCardBackResId: Int = R.drawable.card_back_frame,
    /** Klepnutí na vlastní avatar / jméno (online: statistiky hráče). Null = neklikatelné. */
    onPlayerAvatarClick: (() -> Unit)? = null,
    /** Klepnutí na soupeřův avatar / jméno (online: statistiky soupeře). Null = neklikatelné. */
    onOpponentAvatarClick: (() -> Unit)? = null
) {
    val s          = LocalStrings.current
    val activeTurn = isPlayerTurn || isComboTurn
    val playerTap   = if (onPlayerAvatarClick != null) Modifier.clickable(onClick = onPlayerAvatarClick) else Modifier
    val opponentTap = if (onOpponentAvatarClick != null) Modifier.clickable(onClick = onOpponentAvatarClick) else Modifier
    val dotColor = if (activeTurn) TealLight else Crimson
    val turnText = when {
        isComboTurn   -> "COMBO"
        isPlayerTurn  -> s.yourTurn
        else          -> s.opponentTurn
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clipToBounds()
            .paint(painterResource(R.drawable.bg_top_bar), contentScale = ContentScale.Crop)
            .padding(horizontal = 25.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // ── Hráč vlevo ────────────────────────────────────────────────────
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            PlainButton(
                text      = "☰",
                modifier  = Modifier.width(28.dp),
                textColor = TextMuted,
                fontSize  = 11.sp,
                paddingH  = 0.dp,
                paddingV  = 4.dp,
                onClick   = onMenu
            )

            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(50))
                    .then(playerTap)
                    .background(Brush.linearGradient(listOf(Color(0xFF3A2010), Color(0xFF5C3010))))
                    .border(1.5.dp, Gold.copy(alpha = 0.65f), RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) { AvatarDisplay(playerAvatar, sizeDp = if (avatarResId(playerAvatar) != null) 26f else 20f) }

            Text(playerLabel, modifier = playerTap, color = TextPrimary, fontSize = 13.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)

            if (playerLevel >= 0) {
                PlainButton(
                    text      = "Lv.$playerLevel",
                    buttonRes = R.drawable.plain_button,
                    modifier  = Modifier.size(width = 52.dp, height = 34.dp),
                    textColor = Gold,
                    fontSize  = 11.sp,
                    lighten   = 0.05f,
                    paddingH  = 0.dp,
                    paddingV  = 0.dp,
                )
            }

            Box(Modifier.onGloballyPositioned { ArenaDecks.mine = it.boundsInRoot() }) { DeckCountChip(playerCardBackResId(), playerDeckSize) }
            if (playerPassives.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    // Jen ikony – bez vlastního rámečku, leží přímo na kůži lišty
                    playerPassives.forEach { ability ->
                        Image(painterResource(ability.iconRes), contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                }
            }
            AuraBadges(playerAuras, Modifier.tutorialGlow(glowPlayerAuras, corner = 22.dp))
            if (playerTimerText != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Image(painterResource(R.drawable.clock_icon), contentDescription = null, modifier = Modifier.size(10.dp))
                    Text(playerTimerText, color = playerTimerColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ── Střed ─────────────────────────────────────────────────────────
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlainButton(
                text      = "${s.round} $currentTurn",
                buttonRes = R.drawable.plain_button,
                modifier  = Modifier.size(width = 72.dp, height = 34.dp),
                textColor = Gold,
                fontSize  = 11.sp,
                lighten   = 0.05f,
                paddingH  = 0.dp,
                paddingV  = 0.dp,
            )

            if (arenaWins >= 0) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Gold.copy(alpha = 0.07f))
                        .border(1.dp, Gold.copy(alpha = 0.28f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Image(painterResource(R.drawable.utok_icon), contentDescription = null, modifier = Modifier.size(10.dp))
                        Text("$arenaWins", color = Gold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Canvas(Modifier.size(7.dp)) {
                    drawCircle(dotColor.copy(alpha = 0.30f), radius = size.width)
                    drawCircle(dotColor, radius = size.width * 0.55f)
                }
                Text(turnText, color = dotColor, fontSize = 10.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        // ── AI vpravo ────────────────────────────────────────────────────
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            if (oppTimerText != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(oppTimerText, color = oppTimerColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Image(painterResource(R.drawable.clock_icon), contentDescription = null, modifier = Modifier.size(10.dp))
                }
            }
            AuraBadges(aiAuras, alignEnd = true)
            if (aiPassives.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    aiPassives.forEach { ability ->
                        Image(painterResource(ability.iconRes), contentDescription = null, modifier = Modifier.size(17.dp))
                    }
                }
            }
            Box(Modifier.onGloballyPositioned { ArenaDecks.opponent = it.boundsInRoot() }) { DeckCountChip(opponentCardBackResId, aiDeckSize) }

            if (opponentLevel >= 0) {
                PlainButton(
                    text      = "Lv.$opponentLevel",
                    buttonRes = R.drawable.plain_button,
                    modifier  = Modifier.size(width = 52.dp, height = 34.dp),
                    textColor = Crimson,
                    fontSize  = 11.sp,
                    lighten   = 0.05f,
                    paddingH  = 0.dp,
                    paddingV  = 0.dp,
                )
            }

            Text(opponentLabel, modifier = opponentTap, color = TextPrimary, fontSize = 13.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)

            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(50))
                    .then(opponentTap)
                    .background(Brush.linearGradient(listOf(Color(0xFF3A0A0A), Color(0xFF5C1010))))
                    .border(1.5.dp, Crimson.copy(alpha = 0.65f), RoundedCornerShape(50)),
                contentAlignment = Alignment.Center
            ) { AvatarDisplay(opponentAvatar, sizeDp = if (avatarResId(opponentAvatar) != null) 26f else 20f) }
        }
    }
}

// ─── New Resource Panel ───────────────────────────────────────────────────────

@Composable
fun NewResourcePanel(
    playerState: PlayerState,
    isAi: Boolean,
    modifier: Modifier = Modifier,
    /** Tutoriál: zlatý rám kolem čísel dolů / kolem zásob surovin. */
    glowMines: Boolean = false,
    glowAmounts: Boolean = false,
    bottomSlot: @Composable ColumnScope.() -> Unit = {}
) {
    val magic     = playerState.resources[ResourceType.MAGIC]  ?: 0
    val attack    = playerState.resources[ResourceType.ATTACK] ?: 0
    val stones    = playerState.resources[ResourceType.STONES] ?: 0
    val chaos     = playerState.resources[ResourceType.CHAOS]  ?: 0
    val mineMagic = playerState.mines[ResourceType.MAGIC]  ?: 0
    val mineAtk   = playerState.mines[ResourceType.ATTACK] ?: 0
    val mineSto   = playerState.mines[ResourceType.STONES] ?: 0
    val mineChaos = playerState.mines[ResourceType.CHAOS]  ?: 0
    val blkMagic  = playerState.mineBlockedTurns[ResourceType.MAGIC]  ?: 0
    val blkAtk    = playerState.mineBlockedTurns[ResourceType.ATTACK] ?: 0
    val blkSto    = playerState.mineBlockedTurns[ResourceType.STONES] ?: 0
    val blkChaos  = playerState.mineBlockedTurns[ResourceType.CHAOS]  ?: 0
    val s         = LocalStrings.current

    // zIndex: floating delta čísla (+N/−N) přesahují okraj panelu směrem k bojišti;
    // bez zvednutí by je překreslilo bojiště (kreslí se v Row později).
    // Ořez (clipToBounds) patří jen textuře pozadí (Crop přesahuje bounds) –
    // obsah panelu se neořezává, aby delta čísla zůstala viditelná.
    Box(modifier = modifier.zIndex(1f)) {
        Box(
            Modifier
                .matchParentSize()
                .clipToBounds()
                .paint(
                    painterResource(R.drawable.bg_side_panels),
                    contentScale = ContentScale.Crop
                )
        )
        Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 5.dp)) {
            NewResourceSection(ResourceType.MAGIC, R.drawable.magie_icon,  s.resMagic,  mineMagic, magic,  MagicBlue,   isAi = isAi, blockedTurns = blkMagic, glowMine = glowMines, glowAmount = glowAmounts)
            NewResourceSection(ResourceType.ATTACK, R.drawable.utok_icon,   s.resAttack, mineAtk,   attack, AttackRed,   isAi = isAi, blockedTurns = blkAtk, glowMine = glowMines, glowAmount = glowAmounts)
            NewResourceSection(ResourceType.STONES, R.drawable.kamen_icon2, s.resStone,  mineSto,   stones, StoneColor,  isAi = isAi, blockedTurns = blkSto, glowMine = glowMines, glowAmount = glowAmounts)
            NewResourceSection(ResourceType.CHAOS, R.drawable.chaos_icon,  s.resChaos,  mineChaos, chaos,  ChaosOrange, isAi = isAi, blockedTurns = blkChaos, isLast = true, glowMine = glowMines, glowAmount = glowAmounts)
            Spacer(Modifier.weight(1f))
            bottomSlot()
        }
    }
}

/**
 * Barva čísla, která při změně [value] krátce zezelená (nárůst) / zčervená (pokles)
 * a plynule se vrátí na [baseColor]. Mimo animaci vrací vždy aktuální [baseColor].
 */
@Composable
fun rememberChangeFlashColor(value: Int, baseColor: Color): Color {
    val flash = remember { Animatable(baseColor) }
    var prev  by remember { mutableIntStateOf(value) }
    var holding by remember { mutableStateOf(false) }
    LaunchedEffect(value) {
        val old = prev
        prev = value
        if (value != old) {
            // Podrž plnou flash barvu 550 ms, pak lineární návrat 950 ms
            // (celkem 1,5 s viditelného pulzu).
            flash.snapTo(if (value > old) Color(0xFF4DE07A) else Color(0xFFFF5252))
            holding = true
            kotlinx.coroutines.delay(550)
            holding = false
            flash.animateTo(baseColor, tween(durationMillis = 950, easing = LinearEasing))
        }
    }
    return if (holding || flash.isRunning) flash.value else baseColor
}

@Composable
fun NewResourceSection(
    type: ResourceType,
    @DrawableRes iconRes: Int,
    name: String,
    mine: Int,
    amount: Int,
    color: Color,
    isAi: Boolean = false,
    isLast: Boolean = false,
    blockedTurns: Int = 0,
    glowMine: Boolean = false,     // tutoriál: zlatý rám kolem čísla dolů
    glowAmount: Boolean = false    // tutoriál: zlatý rám kolem zásoby
) {
    val blocked = blockedTurns > 0
    val mineColor = rememberChangeFlashColor(mine, if (blocked) Color(0xFFE53935) else Gold)
    val amountColor = rememberChangeFlashColor(amount, TextPrimary)

    // Pomocný slot pro počet dolů + indikátor blokace (vždy jeden řádek)
    @Composable
    fun MineSlot(align: Alignment.Horizontal) {
        val text  = if (blocked) "⛔$blockedTurns" else if (mine > 0) "$mine" else "—"
        val size  = if (blocked) 9.sp else 11.sp
        Text(
            text,
            color      = mineColor,
            fontSize   = size,
            fontWeight = FontWeight.Bold,
            modifier   = Modifier.tutorialGlow(glowMine, corner = 4.dp).widthIn(min = 14.dp),
            textAlign  = if (align == Alignment.End) TextAlign.End else TextAlign.Start
        )
    }

    // ── Jedna kompaktní řádka: [mine#] [icon] [name] ... [amount] ──────────
    // Pro AI zrcadlově: [amount] ... [name] [icon] [mine#]
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val vertPadding = if (screenHeightDp > 860) 3.dp else 1.dp
    Row(
        Modifier
            .fillMaxWidth()
            .battleFxTile(!isAi, type)
            .then(
                if (!isLast) Modifier.drawBehind {
                    val y = size.height - 0.5f
                    drawLine(Gold.copy(alpha = 0.12f), Offset(0f, y), Offset(size.width, y), 0.5f)
                } else Modifier
            )
            .padding(horizontal = 5.dp, vertical = vertPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isAi) {
            // Hráč: mine# | ikona | název (roztažený) | zásoba  (+delta jako overlay vpravo)
            MineSlot(Alignment.Start)
            Spacer(Modifier.width(2.dp))
            Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text(
                name, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Box {
                Text("$amount", color = amountColor, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    textAlign = if (glowAmount) TextAlign.Center else TextAlign.End, maxLines = 1,
                    modifier = Modifier.tutorialGlow(glowAmount, corner = 4.dp).widthIn(min = 24.dp))
                // delta se vykreslí VPRAVO za číslem (offset = šířka čísla + odstup), layout ho nezahrnuje
                Box(Modifier.offset(x = 34.dp).width(0.dp).wrapContentWidth(unbounded = true)) {
                    ResourceDelta(amount)
                }
            }
        } else {
            // AI – zrcadlo: zásoba (delta jako overlay vlevo) | název (roztažený) | ikona | mine#
            Box {
                Text("$amount", color = amountColor, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start, maxLines = 1,
                    modifier = Modifier.widthIn(min = 24.dp))
                // delta se vykreslí VLEVO před číslem (Alignment.End na 0-width = roste do záporných x)
                Box(Modifier.offset(x = (-8).dp).width(0.dp).wrapContentWidth(align = Alignment.End, unbounded = true)) {
                    ResourceDelta(amount)
                }
            }
            Text(
                name, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(3.dp))
            Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(2.dp))
            MineSlot(Alignment.End)
        }
    }
}

@Composable
fun NewPanelButton(
    label: String,
    color: Color,
    active: Boolean,
    onClick: (() -> Unit)?,
    @DrawableRes iconRes: Int? = null,
    glowColor: Color? = null
) {
    // Nekonečné pulzování běží JEN když je glow skutečně vidět – bezpodmínečná
    // infinite transition by překreslovala tlačítko každý frame (výkon)
    val effectiveGlow = if (glowColor != null && active) glowColor else null
    val glowAlpha = if (effectiveGlow != null) {
        rememberInfiniteTransition(label = "btn_glow").animateFloat(
            initialValue = 0.12f,
            targetValue  = 0.38f,
            animationSpec = infiniteRepeatable(
                animation  = tween(850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_alpha"
        ).value
    } else 0f
    val glowMod: Modifier = effectiveGlow?.let { gc ->
        Modifier.drawBehind {
            val maxExpand = 8.dp.toPx()
            val steps = 5
            for (i in 1..steps) {
                val expand = maxExpand * i / steps
                val a = glowAlpha * (steps - i + 1f) / steps * 0.55f
                drawRoundRect(
                    color        = gc.copy(alpha = a),
                    topLeft      = Offset(-expand, -expand),
                    size         = Size(size.width + expand * 2, size.height + expand * 2),
                    cornerRadius = CornerRadius(6.dp.toPx() + expand * 0.5f)
                )
            }
        }
    } ?: Modifier

    val btnMod = Modifier.fillMaxWidth().padding(horizontal = 6.dp).then(glowMod)

    if (iconRes != null) {
        PlainButtonWithIcon(
            text      = label,
            iconRes   = iconRes,
            modifier  = btnMod,
            textColor = color.copy(alpha = if (active) 1f else 0.38f),
            fontSize  = 9.sp,
            enabled   = active && onClick != null,
            paddingV  = 6.dp,
            onClick   = { onClick?.invoke() }
        )
    } else {
        PlainButton(
            text      = label,
            modifier  = btnMod,
            textColor = color.copy(alpha = if (active) 1f else 0.38f),
            fontSize  = 9.sp,
            enabled   = active && onClick != null,
            paddingV  = 6.dp,
            onClick   = { onClick?.invoke() }
        )
    }
}


// ─── Player Panel ─────────────────────────────────────────────────────────────
@Composable
fun PlayerPanel(
    label: String, playerState: PlayerState, isEnemy: Boolean, modifier: Modifier = Modifier,
    winTarget: Int = 60
) {
    val accent     = if (isEnemy) Crimson else Teal
    val castleHp   = playerState.castleHP
    val wallHp     = playerState.wallHP
    val magic      = playerState.resources[ResourceType.MAGIC]  ?: 0
    val attack     = playerState.resources[ResourceType.ATTACK] ?: 0
    val stones     = playerState.resources[ResourceType.STONES] ?: 0
    val chaos      = playerState.resources[ResourceType.CHAOS]  ?: 0
    val mineMagic  = playerState.mines[ResourceType.MAGIC]  ?: 0
    val mineAtk    = playerState.mines[ResourceType.ATTACK] ?: 0
    val mineSto    = playerState.mines[ResourceType.STONES] ?: 0
    val mineChaos  = playerState.mines[ResourceType.CHAOS]  ?: 0
    val hasChaos   = chaos > 0 || mineChaos > 0

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(Brush.verticalGradient(
                if (isEnemy) listOf(BgPanel.copy(alpha = 0.70f), BgDeep.copy(alpha = 0.70f))
                else         listOf(BgDeep.copy(alpha = 0.70f),  BgPanel.copy(alpha = 0.70f))
            ))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        // Jméno + balíčky
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(label.uppercase(), color = accent, fontSize = 10.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DeckChipWithBack(playerCardBackResId(), playerState.deck.size, "bal.")
                DeckChip("🗑", playerState.discardPile.size, "odh.")
            }
        }

        Spacer(Modifier.height(6.dp))

        // Vizuál hradu/hradeb – vyplní volný prostor
        CastleWallVisual(castleHp = castleHp, wallHp = wallHp, winTarget = winTarget, maxWall = playerState.maxWall,
            modifier = Modifier.fillMaxWidth().weight(1f))

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = Gold.copy(alpha = 0.1f))
        Spacer(Modifier.height(6.dp))

        ResourcesRow(
            magic, mineMagic,
            attack, mineAtk,
            stones, mineSto,
            chaos, mineChaos, hasChaos
        )
    }
}

@Composable
fun CastleWallVisual(castleHp: Int, wallHp: Int, winTarget: Int = 60, maxWall: Int = MAX_WALL, modifier: Modifier = Modifier) {
    val castleColor = if (castleHp > 15) HpGreen else HpRed
    val castleFrac by animateFloatAsState(
        (castleHp / winTarget.toFloat()).coerceIn(0f, 1f),
        tween(600, easing = EaseOutCubic), label = "castle"
    )
    val wallFrac by animateFloatAsState(
        (wallHp / maxWall.toFloat()).coerceIn(0f, 1f),
        tween(600, easing = EaseOutCubic), label = "wall"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom
    ) {
        // ── Hradby (wall) ────────────────────────────────────────
        Column(
            modifier = Modifier.width(32.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val wallPainter = painterResource(R.drawable.wall_player2)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                // Vrchol viditelné hradby = (1 - wallFrac) * výška boxu
                val wallTopDp = maxHeight * (1f - wallFrac)
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    // Tmavé pozadí (prázdná zeď)
                    drawRect(Color.White.copy(alpha = 0.07f))
                    if (wallFrac > 0f) {
                        // Ořež na spodních wallFrac a vykresli plný obrázek
                        clipRect(
                            left   = 0f,
                            top    = h * (1f - wallFrac),
                            right  = w,
                            bottom = h
                        ) {
                            with(wallPainter) { draw(Size(w, h)) }
                        }
                    }
                }
                // Plovoucí delta – startOffsetY = vrchol viditelné hradby
                HpFloats(wallHp, sizeSp = 11f, startOffsetY = wallTopDp)
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Image(painterResource(R.drawable.wall_icon), contentDescription = null, modifier = Modifier.size(10.dp))
                Text("$wallHp", color = WallBlue, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }

        // ── Hrad (castle tower) ───────────────────────────────────
        Column(
            modifier = Modifier.width(34.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                // Vrchol viditelného hradu = bodyTop + bodyH*(1-castleFrac) = (0.15 + 0.85*(1-frac)) * výška
                val castleTopDp = maxHeight * (0.15f + 0.85f * (1f - castleFrac))
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    // Cimbuří = 15 % výšky
                    val merH = h * 0.15f
                    val merW = w / 5f
                    val bodyTop = merH
                    val bodyH = h - bodyTop
                    val fillH = bodyH * castleFrac
                    val fillTop = bodyTop + bodyH - fillH

                    drawRect(Color.White.copy(alpha = 0.07f),
                        topLeft = Offset(0f, bodyTop), size = Size(w, bodyH))
                    if (fillH > 0f)
                        drawRect(castleColor.copy(alpha = 0.60f),
                            topLeft = Offset(0f, fillTop), size = Size(w, fillH))

                    for (i in listOf(0, 2, 4)) {
                        val mx = merW * i
                        drawRect(Color.White.copy(alpha = 0.07f),
                            topLeft = Offset(mx, 0f), size = Size(merW, merH))
                        drawRect(castleColor.copy(alpha = 0.42f),
                            topLeft = Offset(mx, 0f), size = Size(merW, merH), style = Stroke(1f))
                    }
                    drawRect(castleColor.copy(alpha = 0.50f),
                        topLeft = Offset(0f, bodyTop), size = Size(w, bodyH), style = Stroke(1f))

                    val slitW = w * 0.13f
                    val slitH = bodyH * 0.28f
                    drawRect(Color.Black.copy(alpha = 0.65f),
                        topLeft = Offset((w - slitW) / 2f, bodyTop + bodyH * 0.22f),
                        size = Size(slitW, slitH))
                }
                // Plovoucí delta – startOffsetY = vrchol viditelného hradu
                HpFloats(castleHp, sizeSp = 11f, startOffsetY = castleTopDp)
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Image(painterResource(R.drawable.castle_icon), contentDescription = null, modifier = Modifier.size(10.dp))
                Text("$castleHp/$winTarget", color = castleColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ResourcesRow(
    magic: Int, mineMagic: Int,
    attack: Int, mineAtk: Int,
    stones: Int, mineSto: Int,
    chaos: Int, mineChaos: Int,
    @Suppress("UNUSED_PARAMETER") showChaos: Boolean = true   // chaos se zobrazuje vždy
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ResourceChip(R.drawable.magie_icon,  magic,  mineMagic, MagicPurple)
        ResourceChip(R.drawable.utok_icon,   attack, mineAtk,  AttackRed)
        ResourceChip(R.drawable.kamen_icon2, stones, mineSto,  StoneColor)
        ResourceChip(R.drawable.chaos_icon,  chaos,  mineChaos, ChaosOrange)
    }
}

@Composable
private fun ResourceChip(@DrawableRes iconRes: Int, value: Int, mine: Int, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(18.dp))
        Text("$value", color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("+$mine", color = color.copy(alpha = 0.55f), fontSize = 9.sp)
    }
}

/**
 * Počítadlo karet v balíčku v horní liště: rub karet daného hráče + počet.
 */
@Composable
private fun DeckCountChip(@DrawableRes cardBackRes: Int, count: Int) {
    // Bez destičky: rub karty je sám dost výrazný a lišta má o jeden rámeček míň
    Row(
        modifier              = Modifier.padding(horizontal = 4.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CardBackMini(cardBackRes, Modifier.size(width = 18.dp, height = 28.dp))
        Text("$count", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun DeckChip(icon: String, count: Int, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(icon, fontSize = 10.sp)
        Spacer(Modifier.width(2.dp))
        Text("$count", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(2.dp))
        Text(label, color = TextMuted, fontSize = 8.sp)
    }
}

@Composable
fun DeckChipWithBack(@DrawableRes cardBackRes: Int, count: Int, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Image(painterResource(cardBackRes), contentDescription = null,
            modifier = Modifier.size(width = 8.dp, height = 12.dp))
        Spacer(Modifier.width(2.dp))
        Text("$count", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(2.dp))
        Text(label, color = TextMuted, fontSize = 8.sp)
    }
}


// ─── Hand ─────────────────────────────────────────────────────────────────────
// ComboYellow → GameColors.kt

/**
 * Časování animace lízání. Sdílí ho ruka i mulligan ([MulliganOverlay]) —
 * lízání má v obou vypadat stejně, a když se to drží na dvou místech, rozejde se.
 */
const val DRAW_STAGGER_MS = 500L
const val DRAW_FLIGHT_MS  = 450

@Composable
fun HandPanel(
    hand: List<Card>,
    isPlayerTurn: Boolean,
    isComboTurn: Boolean,
    playerResources: Map<ResourceType, Int>,
    onPlayCard: (Card) -> Unit,
    onDiscardCard: (Card) -> Unit,
    onWait: () -> Unit,
    onEndTurn: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,      // false = skryje "RUKA (n)" a tlačítko čekat
    playerWallHp: Int = 0,
    playerCastleHp: Int = 0,
    oppResources: Map<ResourceType, Int> = emptyMap(),
    lastPlayedType: String? = null,
    oppWallHp: Int? = null,
    onLongPressCard: ((Card) -> Unit)? = null,
    animateDraws: Boolean = true,    // false = review mód (přepínání rukou nemá „přilétat")
    canDiscard: Boolean = true,      // false = zahození už v tomto kole použito (1× za kolo)
    /**
     * Tutoriál: karta (baseId), kterou má hráč teď zahrát nebo zahodit – svítí zlatě a jen ona
     * vypadá jako hratelná. Prázdný řetězec = krok žádnou kartu nečeká (nehratelné jsou všechny).
     * null = tutoriál neběží.
     */
    tutorialCardBaseId: String? = null,
    /** Balíček majitele ruky – podle něj se pozná líznutá karta od vytvořené (null = nerozlišovat). */
    deck: List<Card>? = null
) {
    // clipToBounds: karta tažená nahoru k zahození (a přilétající líznutá karta) mizí
    // pod dělicí čárou nad rukou, nekreslí se přes herní plán. LazyRow ořezává jen
    // do stran. Zahrání karty letí ve vlastní vrstvě (FlightOverlay), ořez ho neomezí.
    // Režim „Tažením“ (Nastavení → Hraní karet): mimo tutoriál a jen na tahu hráče.
    // Tutoriál vede hráče klepnutím, proto v něm zůstává klepání.
    val dragMode   = GameSettings.dragToPlay && tutorialCardBaseId == null && LocalFlightOverlay.current != null
    val flightState = LocalFlightOverlay.current
    var handRect by remember { mutableStateOf<Rect?>(null) }
    Column(modifier = modifier
        .onGloballyPositioned { handRect = it.boundsInRoot() }
        .clipToBounds().padding(vertical = 6.dp)) {

        // ── Záhlaví ruky ─────────────────────────────────────────────────────
        if (showHeader) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LocalStrings.current.handCount.format(hand.size),
                    color = TextMuted,
                    fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp
                )
                if (isPlayerTurn || isComboTurn) {
                    ActionChip(label = LocalStrings.current.actionWait, color = TealLight, onClick = onWait)
                }
            }
        }

        // LazyRow vyplňuje šířku a centruje obsah přes Arrangement.
        // Díky tomu se LazyRow nezmenšuje při ubrání karty a animateItem()
        // animuje pohyb všech karet (vlevo i vpravo) v jednom systému
        // – žádné "teleportování" levé poloviny.
        //
        // Klíče musí být unikátní. Za normálních okolností je card.id unikátní,
        // ale online server může (např. po restartu / vynulování čítače instancí)
        // poslat dvě karty se stejným id → duplicitní klíč = pád UI. Přidáme suffix
        // pouze skutečným duplicitám, takže běžný případ (klíč = id) i jeho animace
        // zůstávají beze změny.
        val handKeys = run {
            val seen = HashMap<String, Int>()
            hand.map { card ->
                val n = seen.getOrDefault(card.id, 0)
                seen[card.id] = n + 1
                if (n == 0) card.id else "${card.id}#dup$n"
            }
        }
        // ── Animace lízání ───────────────────────────────────────────────────
        // Nově příchozí karty „přiletí" zprava (od balíčku) do ruky; při více
        // kartách najednou s odstupem 0,5 s a zvukem líznutí pro každou.
        // Úvodní ruka (první kompozice) se neanimuje – jen nové přírůstky.
        val dealtIds = remember { mutableStateOf(hand.map { it.id }.toSet()) }
        val newIds   = if (animateDraws) hand.map { it.id }.filter { it !in dealtIds.value }
                       else emptyList()
        val conjured = conjuredIds(hand, newIds, deck)
        LaunchedEffect(handKeys) { dealtIds.value = hand.map { it.id }.toSet() }
        LazyRow(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            contentPadding        = PaddingValues(horizontal = 10.dp)
        ) {
            itemsIndexed(hand, key = { index, _ -> handKeys[index] }) { _, card ->
                val affordable = card.isXCost || (playerResources[card.costType] ?: 0) >= card.effectiveCost
                val playable   = isPlayerTurn && affordable &&
                                 (tutorialCardBaseId == null || card.baseId == tutorialCardBaseId)
                val discardOk  = isPlayerTurn && canDiscard
                // Pořadí mezi nově líznutými (latch při vstupu do kompozice); -1 = stará karta
                val conjureIdx = remember(card.id) { newIds.filter { it in conjured }.indexOf(card.id) }
                val appearIdx = remember(card.id) { newIds.filter { it !in conjured }.indexOf(card.id) }
                var cardCenter by remember(card.id) { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
                val cardSize = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.ui.geometry.Size(100.dp.toPx(), 140.dp.toPx()) }
                val conj = conjureProgress(card.id, conjureIdx >= 0, conjureIdx, cardSize) { cardCenter }
                val conjMask = remember(card.id) { if (conjureIdx >= 0) BurnMask(magic = true) else null }
                val flyIn     = remember(card.id) { Animatable(if (appearIdx >= 0) 1f else 0f) }
                // Vzdálenost karty od PRAVÉHO okraje obrazovky → let vždy startuje
                // za krajem („z voidu"), nezávisle na počtu karet v ruce.
                var flyStartPx by remember(card.id) { mutableFloatStateOf(0f) }
                if (appearIdx >= 0) LaunchedEffect(card.id) {
                    kotlinx.coroutines.delay(DRAW_STAGGER_MS * appearIdx)
                    SoundManager.playCardDraw()
                    flyIn.animateTo(0f, tween(durationMillis = DRAW_FLIGHT_MS, easing = FastOutSlowInEasing))
                }
                Box(
                    Modifier
                        // fadeInSpec = null: výchozí fade-in nových položek by maskoval
                        // začátek příletu (karta by byla průhledná až skoro do ruky)
                        .animateItem(fadeInSpec = null)
                        .trackFlightSource(card.id)
                        // Tažení: karta v ruce se skryje, táhne se její kopie ve vrstvě letu
                        .then(if (dragMode && isPlayerTurn) Modifier.cardDragToPlay(
                            card       = card,
                            canPlay    = playable,
                            canDiscard = discardOk,
                            handBounds = { handRect },
                            onPlay     = { onPlayCard(card) },
                            onDiscard  = { onDiscardCard(card) },
                            conditionMet = cardConditionMet(card, playerResources, playerWallHp, playerCastleHp, oppResources, lastPlayedType, oppWallHp),
                            xPreview   = cardPreviewInput(card, playerResources)
                        ) else Modifier)
                        .graphicsLayer { if (flightState?.isHiddenByDrag(card.id) == true) alpha = 0f }
                        .onGloballyPositioned { c ->
                            flyStartPx = c.findRootCoordinates().size.width - c.positionInRoot().x
                            val o = c.positionInRoot()
                            cardCenter = androidx.compose.ui.geometry.Offset(o.x + c.size.width / 2f, o.y + c.size.height / 2f)
                        }
                        .then(if (conjMask != null) Modifier.conjured(conj, conjMask) else Modifier)
                        .graphicsLayer {
                            val p = flyIn.value
                            val startX = if (flyStartPx > 0f) flyStartPx else 700.dp.toPx()
                            translationX = p * startX          // přílet z pravého kraje obrazovky
                            translationY = -p * 30.dp.toPx()   // lehce shora
                            rotationZ    = p * 8f
                            alpha        = if (p > 0.98f) 0f else 1f  // skrytá, dokud čeká na svůj delay
                        }
                ) {
                    CardView(
                        card          = card,
                        canPlay       = playable,
                        isComboCard   = card.isCombo,
                        discardMode   = false,
                        // Režim tažením: klepnutí kartu nezahraje a tah nahoru ji nezahodí
                        onClick       = { if (!dragMode) onPlayCard(card) },
                        onDiscard     = if (discardOk && !dragMode) { { onDiscardCard(card) } } else null,
                        onLongPress   = if (onLongPressCard != null) { { onLongPressCard(card) } } else null,
                        xPreview      = cardPreviewInput(card, playerResources),
                        conditionMet  = cardConditionMet(
                            card,
                            playerResources,
                            playerWallHp,
                            playerCastleHp,
                            oppResources,
                            lastPlayedType,
                            oppWallHp
                        )
                    )
                    if (tutorialCardBaseId != null && card.baseId == tutorialCardBaseId) {
                        Box(Modifier.matchParentSize().tutorialGlow(true, corner = 7.dp))
                    }
                }
            }
        }
    }
}
