package com.example.termiti

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.pow

/*
 * Stránka módu (návrh 5A, 2026-12-25): přes celou plochu obraz módu, vlevo název, startovní hodnoty a HRÁT,
 * vpravo balíček jako vějíř karet (roguelike: cesta bitvami a jak se hraje). Podrobná pravidla jsou pod tlačítkem vpravo nahoře.
 */

/** Tři karty, které balíček představují na vějíři: nejvzácnější, pak nejdražší; první patří doprostřed. */
internal fun heroCards(deck: Deck, allCards: List<Card>): List<Card> =
    allCards.filter { (deck.cardCounts[it.id] ?: 0) > 0 }
        .sortedWith(compareByDescending<Card> { it.rarity.ordinal }.thenByDescending { it.cost }.thenBy { it.id })
        .take(3)

/** Sousední neprázdný balíček ve směru [dir] (±1), dokola; když jiný není, zůstane [from]. */
internal fun stepDeck(decks: List<Deck>, from: Int, dir: Int): Int =
    (1 until decks.size).map { (from + dir * it).mod(decks.size) }.firstOrNull { decks[it].totalCards > 0 } ?: from

/** Constructed: vlastní balíček proti AI. [deckIdx] = ukázaný balíček (i rozdělaný), hra se s ním spouští přes [onPlay]. */
@Composable
internal fun ConstructedModeScreen(
    decks: List<Deck>, allCards: List<Card>, deckIdx: Int, activeIdx: Int,
    onDeck: (Int) -> Unit, onEdit: () -> Unit, onPlay: () -> Unit, onBack: () -> Unit
) {
    val s = LocalStrings.current
    var picker by remember { mutableStateOf(false) }
    val step = { dir: Int -> stepDeck(decks, deckIdx, dir).let { if (it != deckIdx) { SoundManager.playMenuTap(); onDeck(it) } } }
    val stepNow by rememberUpdatedState(step)

    ModePage(
        s.ownDeck, s.modeConstructedInfo, s.rulesConstructed, R.drawable.art_rada_hradby,
        castle = CONSTRUCTED_START_CASTLE, goal = CONSTRUCTED_WIN_TARGET, onPlay = onPlay, onBack = onBack,
        overlay = {
            if (picker) DeckPickerOverlay(
                decks = decks, allCards = allCards, editingIdx = deckIdx, activeIdx = activeIdx,
                onPick = { picker = false; onDeck(it) }, onDismiss = { picker = false }
            )
        }
    ) { w, h ->
        // Vějíř: tažením do stran se listuje, klepnutí otevře přehled všech balíčků
        Box(
            Modifier.fillMaxWidth().height(h * 0.60f)
                .pointerInput(Unit) {
                    var sum = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { sum = 0f },
                        onDragEnd   = { if (abs(sum) > 36.dp.toPx()) stepNow(if (sum < 0f) 1 else -1) }
                    ) { change, dx -> change.consume(); sum += dx }
                }
                .clickable(remember { MutableInteractionSource() }, null) { SoundManager.playMenuTap(); picker = true },
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = deckIdx, label = "deck",
                transitionSpec = {
                    val d = if (stepDeck(decks, initialState, 1) == targetState) 1 else -1
                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 6 * d }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(260)) { -it / 6 * d })
                }
            ) { i ->
                val hero = remember(decks[i].cardCounts, allCards) { heroCards(decks[i], allCards) }
                DeckFan(hero, h * 0.60f)
            }
            if (stepDeck(decks, deckIdx, 1) != deckIdx) {
                val arrow = Modifier.size(28.dp, 40.dp)
                ObsButton("←", arrow.align(Alignment.CenterStart), fontSize = 16.sp, paddingH = 0.dp) { step(-1) }
                ObsButton("←", arrow.align(Alignment.CenterEnd).graphicsLayer { scaleX = -1f }, fontSize = 16.sp, paddingH = 0.dp) { step(1) }
            }
        }
        val deck = decks[deckIdx]
        ModeTitle(deckTitle(deck.name), 19.sp, Modifier.widthIn(max = w).shrinkToWidth())
        val split = remember(deck.cardCounts, allCards) {
            val byId = allCards.associateBy { it.id }
            ResourceType.entries.map { t -> t to deck.cardCounts.entries.sumOf { (id, n) -> if (byId[id]?.costType == t) n else 0 } }
        }
        DeckSplit(split, 30 - deck.totalCards, w * 0.56f)
        // Rozdělaný balíček: počet místo teček, ať je vidět, proč se hra nespustí
        Box(Modifier.height(13.dp), contentAlignment = Alignment.Center) {
            if (deck.isValid) DeckDots(decks.indices.filter { decks[it].totalCards > 0 || it == deckIdx }, deckIdx)
            else Text("${deck.totalCards} / 30", color = Gold, fontFamily = ObsNum, fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold)
        }
        ObsButton(s.deckIncompleteEdit, Modifier.width(144.dp).height(29.dp), fontSize = 10.sp, onClick = onEdit)
    }
}

/** Super náhodný: místo balíčku vějíř rubů, které má hráč nastavené ve Vzhledu. */
@Composable
internal fun SuperRandomModeScreen(onPlay: () -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    ModePage(
        s.modeSuperRandom, s.modeSuperRandomInfo, s.rulesSuperRandom, R.drawable.art_nestabilni_vir,
        castle = 30, goal = 70, onPlay = onPlay, onBack = onBack
    ) { w, h ->
        val back = playerCardBackResId()
        val cardH = h * 0.47f; val cardW = cardH * 0.7f
        Box(Modifier.fillMaxWidth().height(h * 0.66f), contentAlignment = Alignment.Center) {
            for (i in 0..4) {
                val d = i - 2
                ArenaCardBack(back, Modifier
                    .zIndex(3f - abs(d))
                    .offset(x = cardW * 0.55f * d, y = h * (0.020f * abs(d).toFloat().pow(1.7f) - 0.02f))
                    .graphicsLayer { rotationZ = d * 9f }
                    .size(cardW, cardH))
            }
        }
        ModeTitle(s.modeRandomCards, 17.sp, Modifier.widthIn(max = w).shrinkToWidth())
        DeckSplit(ResourceType.entries.map { it to if (it == ResourceType.CHAOS) 5 else 15 }, 0, w * 0.56f)
    }
}

/**
 * Roguelike: vpravo tři akty bitev a čtyři věty, jak run probíhá. Rozehraný run nabídne Pokračovat (a Vzdát se
 * se stejným potvrzením jako u odměny), jinak se [onNew] jde na sestavení balíčku a obtížnost.
 */
@Composable
internal fun RogueModeScreen(viewModel: GameViewModel, onContinue: () -> Unit, onNew: () -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    // Uložený run se čte z disku → jen jednou při otevření stránky
    var run by remember { mutableStateOf(viewModel.ongoingRogueRun()) }
    var surrender by remember { mutableStateOf(false) }
    val now = run

    ModePage(
        "Roguelike", s.modeRoguelikeInfo, s.rulesRoguelike, R.drawable.art_nahla_smrt,
        castle = now?.maxCastle ?: RogueConfig.START_MAX_CASTLE, wall = now?.wall ?: RogueConfig.START_WALL, hp = now?.hp,
        goal = RogueEnemyGen.winTarget(now?.maxCastle ?: RogueConfig.START_MAX_CASTLE), passives = false,
        playLabel = if (now != null) s.matchResumeYes else s.rogueNewRun,
        onPlay = if (now != null) onContinue else onNew, onBack = onBack,
        overlay = {
            if (surrender) RogueSurrenderDialog(onStay = { surrender = false }) { surrender = false; viewModel.exitRoguelike(); run = null }
        },
        abovePlay = {
            if (now != null) {
                ModeLabel("${now.battleLabel}  ·  ${now.difficulty.displayName}")
                ObsButton(s.surrender, Modifier.fillMaxWidth().height(32.dp), fontSize = 12.sp) { surrender = true }
            }
        }
    ) { _, h ->
        Spacer(Modifier.height(h * 0.10f))   // pod tlačítko Pravidla
        val scroll = rememberScrollState()
        Column(
            Modifier.fillMaxWidth().weight(1f, fill = false).forgedPanel(alpha = 0.86f).padding(horizontal = 18.dp, vertical = 14.dp)
                .scrollRail(scroll, 0.dp).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                RogueConfig.ACT_TITLES.forEachIndexed { act, name ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ModeLabel(name)
                        // Rozehraný run: vyhrané bitvy svítí jako na konci runu
                        RogueActBattles(act) { now == null || it < now.battleIndex }
                    }
                }
            }
            BronzeDivider()
            val icons = listOf(R.drawable.card_icon, R.drawable.castle_icon, R.drawable.mine_icon, R.drawable.goldcoin_icon)
            s.rogueGuide.split("|").zip(icons).forEach { (text, icon) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(28.dp), contentScale = ContentScale.Fit)
                    Text(text, color = TextPrimary, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
        }
    }
}

/**
 * Společný základ: obraz módu ztmavený doleva, Zpět a Pravidla v rozích, vlevo údaje a hlavní tlačítko, vpravo [deck]
 * (dostane šířku a výšku sloupce). [hp] = současný stav hradu, když se liší od [castle]; [passives] = hodnoty zvyšují
 * pasivní schopnosti hráče; [abovePlay] = co stojí nad hlavním tlačítkem.
 */
@Composable
private fun ModePage(
    title: String, info: String, rules: String, @DrawableRes art: Int, castle: Int, goal: Int,
    onPlay: () -> Unit, onBack: () -> Unit, overlay: @Composable () -> Unit = {},
    wall: Int = 15, hp: Int? = null, passives: Boolean = true, playLabel: String = LocalStrings.current.play,
    abovePlay: @Composable ColumnScope.() -> Unit = { OpponentChoice() },
    deck: @Composable ColumnScope.(Dp, Dp) -> Unit
) {
    val s = LocalStrings.current
    var showRules by remember { mutableStateOf(false) }
    // Startovní hodnoty i s pasivními schopnostmi hráče, stejně jako GameViewModel.createInitialState
    val abilities = PlayerProfileManager.profile?.activeAbilities?.takeIf { passives }?.mapNotNull { PassiveAbility.fromId(it) } ?: emptyList()
    val castleUp = if (PassiveAbility.EXTRA_CASTLE in abilities) 5 else 0
    val wallUp   = if (PassiveAbility.EXTRA_WALL in abilities) 5 else 0

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF080605))) {
        val W = maxWidth; val H = maxHeight
        rememberCardBitmap(art, W, W)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Box(Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.38f))
            .background(Brush.horizontalGradient(0f to Color(0xEE080605), 0.38f to Color(0xB0080605), 0.62f to Color(0x40080605), 1f to Color(0xA0080605)))
            .background(Brush.verticalGradient(0f to Color(0xA0000000), 0.25f to Color.Transparent, 0.7f to Color.Transparent, 1f to Color(0xC0000000))))

        val leftW = W * 0.40f
        Column(Modifier.align(Alignment.TopStart).padding(start = 40.dp, top = H * 0.20f).width(leftW)) {
            ModeTitle(title, 34.sp, Modifier.widthIn(max = leftW).shrinkToWidth())
            Spacer(Modifier.height(H * 0.015f))
            Text(info, color = TextPrimary, fontSize = 13.sp, lineHeight = 18.sp)
            BronzeDivider(Modifier.padding(vertical = H * 0.035f))
            Row(Modifier.fillMaxWidth()) {
                ModeStat(R.drawable.castle_icon, (hp?.let { "$it/" } ?: "") + (castle + castleUp), s.castle, Modifier.weight(1f))
                ModeStat(R.drawable.wall_icon, "${wall + wallUp}", s.wall, Modifier.weight(1f))
                ModeStat(R.drawable.trophy_icon, "${goal + castleUp}", s.modeGoal, Modifier.weight(1.15f))
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = H * 0.115f + 60.dp).width(236.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = abovePlay)
        ObsButton(
            playLabel, Modifier.align(Alignment.BottomStart).padding(start = 40.dp, bottom = H * 0.115f).width(236.dp).height(50.dp),
            primary = true, fontSize = 22.sp, onClick = onPlay
        )

        val deckW = W * 0.44f; val deckH = H * 0.90f
        Column(
            Modifier.align(Alignment.TopEnd).padding(end = 40.dp, top = H * 0.07f).width(deckW).height(deckH),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) { deck(deckW, deckH) }

        // Až po balíčku: vějíř sahá do rohu a klepnutí na Pravidla by jinak otevřelo výběr balíčku
        MenuBack(H, onBack = onBack)
        ObsButton(
            s.modeRules, Modifier.align(Alignment.TopEnd).padding(end = 40.dp, top = H * 0.045f).width(96.dp).height(34.dp),
            fontSize = 12.sp, onClick = { SoundManager.playMenuTap(); showRules = true }
        )

        overlay()
        if (showRules) {
            BackHandler { showRules = false }
            RulesOverlay(s.rulesTitle.format(title), rules, s.close) { showRules = false }
        }
    }
}

/** Soupeř: běžná AI, nebo Mistr (AiSearch); volba platí pro oba módy rychlé hry. */
@Composable
private fun OpponentChoice() {
    val s = LocalStrings.current
    ModeLabel(s.modeOpponent)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(false to s.modeOpponentNormal, true to s.modeOpponentMaster).forEach { (master, label) ->
            ObsButton(label, Modifier.weight(1f).height(32.dp), primary = GameSettings.masterAi == master, fontSize = 12.sp, paddingH = 4.dp) {
                SoundManager.playMenuTap(); GameSettings.updateMasterAi(master)
            }
        }
    }
}

@Composable
private fun ModeLabel(text: String) = Text(
    text.uppercase(), color = Color(0xFFCDB68A), fontFamily = ObsNum, fontSize = 10.sp, lineHeight = 12.sp,
    fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false
)

@Composable
private fun ModeTitle(text: String, size: TextUnit, modifier: Modifier = Modifier) = Text(
    text.uppercase(), modifier, maxLines = 1, softWrap = false,
    style = TextStyle(fontFamily = CinzelBold, fontWeight = FontWeight.Bold, fontSize = size, brush = Brush.verticalGradient(TitleGold))
)

/** Startovní hodnota: ikona, velké číslo a popisek. */
@Composable
private fun ModeStat(@DrawableRes icon: Int, value: String, label: String, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(28.dp), contentScale = ContentScale.Fit)
        Column {
            Text(value, color = Color(0xFFFFE2A0), fontFamily = ObsNum, fontSize = 20.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            Text(label.uppercase(), color = Color(0xFFCDB68A), fontFamily = ObsNum, fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

/** Vějíř hlavních karet; prázdný balíček ukáže ztlumené ruby. [cards] první = uprostřed navrchu. */
@Composable
private fun DeckFan(cards: List<Card>, h: Dp) {
    Box(Modifier.fillMaxWidth().height(h), contentAlignment = Alignment.Center) {
        for (slot in 0..2) {
            val side = when (slot) { 0 -> 0; 1 -> -1; else -> 1 }
            val cardH = h * (if (side == 0) 0.93f else 0.83f); val cardW = cardH * 0.7f
            val place = Modifier
                .zIndex(if (side == 0) 1f else 0f)
                .offset(x = h * 0.42f * side, y = if (side == 0) 0.dp else h * 0.045f)
                .graphicsLayer { rotationZ = 13f * side }
            val card = cards.getOrNull(slot)
            when {
                cards.isEmpty() -> ArenaCardBack(playerCardBackResId(), place.graphicsLayer { alpha = 0.45f }.size(cardW, cardH))
                card != null -> Box(place.size(cardW, cardH).forgedClaws().padding(CLAWS_INSET).shadow(10.dp).background(Color(0xFF100D0B)).clipToBounds()) {
                    rememberCardBitmap(card.effectiveArtResId(), cardH, cardH)?.let {
                        Image(it, null, Modifier.fillMaxSize(), alignment = artAlignment(card), contentScale = ContentScale.Crop)
                    }
                }
            }
        }
    }
}

/** Počty karet podle surovin a pod nimi pruh složení; [rest] chybějících karet zůstane tmavých. */
@Composable
private fun DeckSplit(split: List<Pair<ResourceType, Int>>, rest: Int, w: Dp) {
    Row(Modifier.width(w), horizontalArrangement = Arrangement.SpaceBetween) {
        split.forEach { (t, n) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Image(painterResource(resourceIconRes(t)), contentDescription = null, modifier = Modifier.size(16.dp), contentScale = ContentScale.Fit)
                Text("$n", color = TextPrimary, fontFamily = ObsNum, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Row(Modifier.width(w).height(7.dp).background(Color(0xFF4B3F38)).padding(1.dp).background(Color(0xFF14100D))) {
        split.forEach { (t, n) ->
            if (n > 0) Box(Modifier.fillMaxHeight().weight(n.toFloat()).background(Brush.verticalGradient(listOf(resourceColor(t), resourceColor(t).copy(alpha = 0.6f)))))
        }
        if (rest > 0) Spacer(Modifier.weight(rest.toFloat()))
    }
}

/** Kosočtverec za každý balíček, vybraný žhne. */
@Composable
private fun DeckDots(shown: List<Int>, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        shown.forEach { i ->
            Box(Modifier.size(5.dp).graphicsLayer { rotationZ = 45f }.background(if (i == current) Color(0xFFFFB648) else Color(0xFF6B5846)))
        }
    }
}
