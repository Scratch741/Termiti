package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ============================================================
// DuelHall.kt
// Síň soubojů: online lobby, hledání soupeře a jeho nalezení (návrh design/matchmaking).
//
// Všechny tři chvíle jsou jedna scéna, která se plynule mění: hráčův prapor přejede z lobby do arény,
// brány ustoupí runovému kruhu a po nalezení se rozestoupí kouř nad soupeřem a zkříží se meče.
// Pak naváže úvod „versus“ (OnlineVersusIntro).
//
// Rozvržení je v jednotkách jeviště 1200 × 540 (jako návrh); jeviště se vejde celé a stojí na středu.
// ============================================================

private const val STAGE_W = 1200f
private const val STAGE_H = 540f

private val HallMuted = Color(0xFFB9AD97)
private val HallShadow = Shadow(Color.Black, Offset(0f, 2f), 6f)

/** Umístění na jevišti: levý horní roh a rozměr v jednotkách návrhu. */
private fun Modifier.place(u: Dp, x: Float, y: Float, w: Float, h: Float) = offset(u * x, u * y).size(u * w, u * h)

@Composable
private fun HallText(text: String, u: Dp, size: Float, modifier: Modifier = Modifier, color: Color = HallMuted, lines: Int = 1) = Text(
    text, modifier = modifier, maxLines = lines, overflow = TextOverflow.Ellipsis,
    style = obsLabelStyle((u.value * size).sp, color, 0.3.sp).copy(shadow = HallShadow, lineHeight = (u.value * size * 1.25f).sp, textAlign = TextAlign.Center)
)

/**
 * @param found soupeř nalezen: přehraje zkřížení mečů a zavolá [onFoundShown], potom má navázat hra.
 */
@Composable
internal fun DuelHall(
    vm: OnlineLobbyViewModel,
    decks: List<Deck>,
    allCards: List<Card>,
    queuing: Boolean,
    found: Boolean,
    onFoundShown: () -> Unit,
    onBack: () -> Unit,
    onLeaderboard: () -> Unit,
    onFriends: () -> Unit
) {
    val s        = LocalStrings.current
    val profile  = PlayerProfileManager.profile
    val name     by vm.playerName
    val stats    by vm.allModeStats
    val online   by vm.onlineCount
    val inQueue  by vm.queueSize
    val match    by vm.matchInfo
    val deckIdx  by vm.selectedDeckIndex
    val error    by vm.errorMsg
    val superRnd by vm.lobbySuperRandom
    val deck     = decks.getOrNull(deckIdx)
    val searching = queuing || found

    var pickingDeck by remember { mutableStateOf(false) }
    var rules       by remember { mutableStateOf<Pair<String, String>?>(null) }

    // 0 = lobby, 1 = aréna (hledání i nalezení)
    val arena by animateFloatAsState(if (searching) 1f else 0f, tween(620, easing = FastOutSlowInEasing), label = "arena")
    val reveal = remember { Animatable(0f) }   // soupeř vystoupí z kouře, runy zežloutnou
    val swords = remember { Animatable(0f) }
    val flash  = remember { Animatable(0f) }
    val out    = remember { Animatable(0f) }
    LaunchedEffect(found) {
        if (!found) { reveal.snapTo(0f); swords.snapTo(0f); flash.snapTo(0f); out.snapTo(0f); return@LaunchedEffect }
        launch { reveal.animateTo(1f, tween(520)) }
        delay(180)
        swords.animateTo(1f, tween(260, easing = FastOutLinearInEasing))
        SoundManager.playCustom(R.raw.fxs_kov)
        launch { flash.snapTo(0.8f); flash.animateTo(0f, tween(520)) }
        delay(1150)
        out.animateTo(1f, tween(260))
        onFoundShown()
    }

    // Čas ve frontě; s každou další vteřinou se v kruhu rozsvítí runa
    var waited by remember { mutableIntStateOf(0) }
    LaunchedEffect(queuing) { if (queuing) { waited = 0; while (true) { delay(1000); waited++ } } }

    val time = rememberArtClock(!GameSettings.reduceMotion)

    BoxWithConstraints(Modifier.fillMaxSize().drawBehind { drawRect(Color(0xFF050407)) }) {
        val u = minOf(maxWidth / STAGE_W, maxHeight / STAGE_H)

        Image(
            painterResource(R.drawable.castle_background_citadela), null,
            Modifier.fillMaxSize().graphicsLayer { val z = 1.04f + 0.06f * arena; scaleX = z; scaleY = z },
            contentScale = ContentScale.Crop
        )
        Box(Modifier.fillMaxSize().drawBehind {
            drawRect(Color.Black.copy(alpha = 0.52f + 0.14f * arena * (1f - reveal.value)))
            drawRect(Brush.radialGradient(0f to Color.Transparent, 0.35f to Color.Transparent, 1f to Color(0xD9000000), center = center, radius = size.width * 0.58f))
            // teplé světlo v kruhu po nalezení
            if (reveal.value > 0f) drawCircle(Brush.radialGradient(
                0f to Color(0xFFFFDF9A).copy(alpha = 0.5f * reveal.value), 0.4f to Color(0xFFFF7A2A).copy(alpha = 0.26f * reveal.value), 1f to Color.Transparent,
                center = center, radius = size.height * 0.5f), size.height * 0.5f)
        })

        Box(Modifier.align(Alignment.Center).size(u * STAGE_W, u * STAGE_H).graphicsLayer { alpha = 1f - out.value }) {
            val mode  = if (superRnd) "super_random" else "normal"
            val my    = stats[mode] ?: OnlineModeStats()

            // ── Hráč: prapor s portrétem přejede z kraje lobby na své místo v aréně ──
            Box(Modifier.place(u, 0f, 0f, 278f, STAGE_H).graphicsLayer { translationX = 76f * arena * u.toPx() }) {
                Pillar(u, bannerSkinDrawable(playerBannerSkin()), profile?.avatar ?: "player_icon_1", name, 0f, top = 84f - 72f * arena)   // v lobby je nad praporem Zpět
                HallText("${s.profileLevel.format(profile?.level ?: 1)} · ${s.hallRating} ${my.rating}", u, 15f, Modifier.place(u, 0f, 405f, 278f, 22f))
                Column(
                    Modifier.place(u, 0f, 430f, 278f, 80f).graphicsLayer { alpha = 1f - arena },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(u * 7)
                ) {
                    val last = profile?.recentOnline.orEmpty()
                    if (last.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(u * 5)) { last.forEach { ResultSeal(it, u * 28) } }
                        HallText(s.hallRecent, u, 13f)
                    } else if (my.games > 0) HallText("${s.profileWins} ${my.wins} · ${s.profileLosses} ${my.losses}", u, 14f)
                }
            }

            // ── Lobby: dvě brány, balíček a hlavní tlačítko ──
            if (arena < 1f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - arena; translationY = 24f * arena * u.toPx() }) {
                val now by produceState(System.currentTimeMillis(), vm.maintenanceAt.value) {
                    while (vm.maintenanceAt.value > 0) { value = System.currentTimeMillis(); delay(15_000L) }
                }
                val maintenance = vm.maintenanceAt.value > now
                val closed = maintenance && now >= vm.maintenanceCloseAt.value

                val note = when {
                    error.isNotBlank() -> error
                    maintenance        -> maintenanceText(vm, now, closed)
                    else               -> null
                }
                if (note == null) HallText("${s.mpOnline}: $online  ·  ${s.mpQueue}: $inQueue", u, 15f, Modifier.place(u, 300f, 84f, 600f, 22f), Color(0xFF9FD8B4))
                HallGate(u, 370f, R.drawable.art_valecna_rada, s.ownDeck, s.hallGateDeck, !superRnd,
                    onHelp = { rules = s.ownDeck to s.rulesOnlineConstructed }) { vm.lobbySuperRandom.value = false }
                HallGate(u, 616f, R.drawable.art_velky_zmatek, s.superRandom, s.hallGateRandom, superRnd,
                    onHelp = { rules = s.superRandom to s.rulesOnlineSuperRandom }) { vm.lobbySuperRandom.value = true }
                ObsButton(
                    s.hallFind, Modifier.place(u, 460f, 440f, 280f, 74f), primary = true, enabled = !searching && !closed,
                    fontSize = (u.value * 24f).sp
                ) { vm.joinQueue(superRandom = superRnd) }
                // Údržba nebo chyba: přes horní kraj bran, ať ji nejde přehlédnout
                if (note != null) Box(
                    Modifier.offset(u * 330, u * 82).width(u * 540).forgedTag(if (closed || error.isNotBlank()) Color(0xFFCF4A4A) else Gold).padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) { HallText(note, u, 15f, color = if (closed || error.isNotBlank()) Color(0xFFF0A8A0) else Gold, lines = 3) }

                // Balíček jako hromádka karet se zvoleným rubem; v Super náhodném je zbytečný
                val canPick = !superRnd && !searching && decks.any { it.isValid }
                Box(Modifier.graphicsLayer { alpha = if (superRnd) 0.35f else 1f }) {
                    val back = cardBackSkinDrawable(profile?.cardBackSkin ?: "card_back_frame")
                    Box(Modifier.place(u, 940f, 112f, 190f, 215f).then(if (canPick) Modifier.clickable(remember { MutableInteractionSource() }, null) { SoundManager.playMenuTap(); pickingDeck = true } else Modifier)) {
                        listOf(Triple(22f, 14f, -7f), Triple(27f, 9f, -2f), Triple(32f, 4f, 3f)).forEachIndexed { i, (x, y, r) ->
                            val card = Modifier.place(u, x, y, 136f, 190f).graphicsLayer { rotationZ = r }
                            if (i < 2) Image(painterResource(back), null, card, contentScale = ContentScale.FillBounds,
                                colorFilter = ColorFilter.tint(Color.Black.copy(alpha = 0.45f - 0.2f * i), BlendMode.SrcAtop))
                            else CardBackArt(back, card)
                        }
                    }
                    Box(Modifier.place(u, 890f, 332f, 290f, 34f), contentAlignment = Alignment.Center) {
                        CampaignTitle(deck?.let { deckTitle(it.name) } ?: s.mpDeckRandom, fontSize = (u.value * 20f).sp, modifier = Modifier.shrinkToWidth())
                    }
                    if (deck != null) HallText(s.hallCards.format(deck.totalCards), u, 14f, Modifier.place(u, 890f, 365f, 290f, 20f))
                    ObsButton(s.hallChangeDeck, Modifier.place(u, 930f, 390f, 210f, 50f), enabled = canPick, fontSize = (u.value * 14f).sp) { pickingDeck = true }
                }
                val asks = FriendsLink.requests.size
                ObsButton(if (asks > 0) "${s.frTitle} ($asks)" else s.frTitle, Modifier.place(u, 886f, 452f, 146f, 50f), fontSize = (u.value * 13f).sp, paddingH = 4.dp, enabled = !searching, onClick = onFriends)
                ObsButton(s.mpLeaderboard, Modifier.place(u, 1038f, 452f, 146f, 50f), fontSize = (u.value * 13f).sp, paddingH = 4.dp, enabled = !searching, onClick = onLeaderboard)
            }

            // ── Aréna: runový kruh a místo soupeře ──
            if (arena > 0f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = arena }) {
                val lit by animateFloatAsState(if (found) RUNE_COUNT.toFloat() else (waited % (RUNE_COUNT + 1)).toFloat(), tween(500), label = "runes")
                val runes = remember { runeRing() }
                Canvas(Modifier.place(u, 435f, 92f, 330f, 330f)) { runeCircle(runes, time.floatValue, lit, reveal.value) }

                if (!found) {
                    CampaignTitle("%d:%02d".format(waited / 60, waited % 60), fontSize = (u.value * 46f).sp, modifier = Modifier.offset(u * 435, u * 216).width(u * 330))
                    HallText(if (inQueue > 1) s.mpInQueue.format(inQueue) else if (superRnd) s.superRandom else s.ownDeck, u, 14f, Modifier.place(u, 435f, 284f, 330f, 20f))
                    val tips = remember(s) { s.hallTips.split('|').shuffled() }
                    HallText(tips[(waited / 9) % tips.size], u, 16f, Modifier.place(u, 290f, 428f, 620f, 44f), Color(0xFFD6C8A8), lines = 2)
                    ObsButton(s.mpCancel.removePrefix("← "), Modifier.place(u, 510f, 474f, 180f, 52f), enabled = queuing, fontSize = (u.value * 15f).sp) { vm.leaveQueue() }
                } else {
                    val blade = painterResource(R.drawable.fx_mec)
                    for (side in listOf(-1f, 1f)) Image(blade, null, Modifier.place(u, 380f, 182f, 440f, 150f).graphicsLayer {
                        val k = swords.value
                        translationX = side * (1f - k) * 420f * u.toPx(); translationY = -(1f - k) * 160f * u.toPx()
                        scaleX = -side; rotationZ = side * 38f
                        alpha = (k * 3f).coerceAtMost(1f)
                    }, contentScale = ContentScale.Fit)
                }

                // Soupeř: dokud není, stojí v kouři jen temný prapor s otazníkem
                Box(Modifier.place(u, 846f, 0f, 278f, STAGE_H)) {
                    val r = reveal.value
                    if (r < 1f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - r }) {
                        Pillar(u, R.drawable.arena_banner_black, null, s.hallWho, 2f)
                    }
                    if (found) Box(Modifier.fillMaxSize().graphicsLayer { alpha = r }) {
                        val opp = match?.opponentName ?: s.opponentDefault
                        Pillar(u, bannerSkinDrawable(match?.opponentBannerSkin ?: opponentBannerSkin(opp)), match?.opponentAvatar ?: "enemy_icon_1", opp, 2f)
                        val lvl = match?.opponentLevel ?: -1
                        val rating = vm.opponentRating.value
                        HallText(listOfNotNull(if (lvl >= 0) s.profileLevel.format(lvl) else null, rating?.let { "${s.hallRating} $it" }).joinToString(" · "), u, 15f, Modifier.place(u, 0f, 405f, 278f, 22f))
                    }
                    if (r < 1f) Smoke(time, r, Modifier.place(u, -60f, 120f, 400f, 320f))
                }
            }

            // Kovaný štít s nadpisem: každá chvíle má svůj
            Box(Modifier.fillMaxWidth().offset(y = u * 10), contentAlignment = Alignment.TopCenter) {
                val title = if (found) s.mpOpponentFound.trimEnd('!') else if (queuing) s.mpSearching.trimEnd('…', '.') else s.hallTitle
                androidx.compose.animation.Crossfade(title, animationSpec = tween(300), label = "title") {
                    DialogTitle(it, fontSize = (u.value * 26f).sp)
                }
            }
        }

        if (arena < 1f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - arena }) {
            MenuBack(this@BoxWithConstraints.maxHeight) { if (!searching) onBack() }
        }

        if (flash.value > 0.01f) Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(0f to Color.White.copy(alpha = flash.value), 0.35f to Color(0xFFE2AA5A).copy(alpha = flash.value * 0.6f), 1f to Color.Transparent,
                center = center, radius = size.height * 0.6f), size.height * 0.6f)
        }

        if (pickingDeck && !searching) DeckPickerOverlay(
            decks = decks, allCards = allCards, editingIdx = deckIdx, activeIdx = -1, onlyValid = true,
            onPick = { i -> vm.setDeckChoice(i, decks[i].cardIdList()); pickingDeck = false },
            onDismiss = { pickingDeck = false }
        )
        rules?.let { (m, text) -> RulesOverlay(s.rulesTitle.format(m), text, s.close) { rules = null } }
    }
}

@Composable
private fun maintenanceText(vm: OnlineLobbyViewModel, now: Long, closed: Boolean): String {
    val s = LocalStrings.current
    val at = vm.maintenanceAt.value
    val clock = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(at))
    val mins = ((at - now + 59_999) / 60_000).toInt()
    val left = if (mins >= 60) "${mins / 60} h ${mins % 60} min" else "$mins min"
    val extra = vm.maintenanceNote.value
    return (if (closed) s.onlineMaintenanceClosed else s.onlineMaintenanceSoon).format(clock, left) + if (extra.isNotBlank()) " $extra" else ""
}

/** Vlající prapor, přes něj portrét v kovaném kruhu a jméno. Bez [avatar] je místo portrétu otazník; [top] = odkud prapor visí. */
@Composable
private fun BoxScope.Pillar(u: Dp, @DrawableRes banner: Int, avatar: String?, name: String, phase: Float, top: Float = 12f) {
    val dark = avatar == null
    val bannerH = 392f - top; val bannerW = bannerH / 2f
    WavingBanner(banner, phase, Modifier.place(u, 139f - bannerW / 2f, top, bannerW, bannerH).graphicsLayer { alpha = if (dark) 0.45f else 1f })
    Box(
        Modifier.place(u, 88f, 250f, 102f, 102f).forgedHoop().clip(CircleShape)
            .drawBehind { drawCircle(Brush.radialGradient(listOf(Color(0xFF1C1822), Color(0xFF070509)))) },
        contentAlignment = Alignment.Center
    ) {
        if (avatar != null) AvatarDisplay(avatar, sizeDp = if (avatarResId(avatar) != null) u.value * 102f else u.value * 72f)
        else CampaignTitle("?", fontSize = (u.value * 48f).sp, gradient = listOf(Color(0xFF9A8660), Color(0xFF5A4A2E)))
    }
    Box(Modifier.place(u, 4f, 372f, 270f, 34f), contentAlignment = Alignment.Center) {
        CampaignTitle(name, fontSize = (u.value * 21f).sp, gradient = if (dark) listOf(Color(0xFFA0927A), Color(0xFF6E624E)) else TitleGold, modifier = Modifier.shrinkToWidth())
    }
}

/** Brána režimu: obraz v kovaném rámu; vybraná září žárem, druhá je vyhaslá. */
@Composable
private fun HallGate(u: Dp, x: Float, @DrawableRes art: Int, title: String, text: String, selected: Boolean, onHelp: () -> Unit, onClick: () -> Unit) {
    val on by animateFloatAsState(if (selected) 1f else 0f, tween(260), label = "gate")
    Box(
        Modifier.place(u, x, 112f, 214f, 306f)
            .graphicsLayer { val z = 0.965f + 0.035f * on; scaleX = z; scaleY = z }
            .forgedGlow(Color(0xFFFF7A28).copy(alpha = 0.75f), 13.dp) { on }
            .clickable(remember { MutableInteractionSource() }, null, enabled = !selected) { SoundManager.playMenuTap(); onClick() }
            .forgedClaws(if (selected) ForgedWarm else null)
    ) {
        Image(
            painterResource(art), null, Modifier.fillMaxSize().padding(CLAWS_INSET), contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply {
                setToSaturation(0.45f + 0.55f * on)
                val k = 0.5f + 0.5f * on
                timesAssign(ColorMatrix().apply { setToScale(k, k, k, 1f) })
            })
        )
        Box(Modifier.fillMaxSize().padding(CLAWS_INSET).drawBehind {
            drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.42f to Color.Transparent, 0.76f to Color(0xEE07050A), 1f to Color(0xF507050A)))
        })
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(u * 104).padding(horizontal = u * 18),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(u * 5)
        ) {
            CampaignTitle(title, fontSize = (u.value * 18f).sp, gradient = if (selected) TitleGold else listOf(Color(0xFFD8CCB4), Color(0xFF8E8066)), modifier = Modifier.shrinkToWidth())
            HallText(text, u, 13.5f, color = Color(0xFFD3C7AE).copy(alpha = 0.6f + 0.4f * on), lines = 3)
        }
        Box(Modifier.align(Alignment.TopEnd).padding(u * 12)) { MenuHelpBadge(u * 27, onHelp) }
    }
}

/** Výsledek jednoho z posledních zápasů jako pečeť: W výhra, L prohra, D remíza. */
@Composable
private fun ResultSeal(result: Char, size: Dp) {
    val s = LocalStrings.current
    val (wax, ink, label) = when (result) {
        'W'  -> Triple(Color(0xFF8A6420), Color(0xFFFFE9B0), s.profileWins)
        'L'  -> Triple(Color(0xFF6A1A16), Color(0xFFF3B9AC), s.profileLosses)
        else -> Triple(Color(0xFF4E4A44), Color(0xFFDDDDDD), s.statDraws)
    }
    Box(Modifier.size(size).drawBehind {
        val r = this.size.minDimension / 2
        drawCircle(Color.Black.copy(alpha = 0.6f), r, center + Offset(0f, r * 0.14f))
        drawCircle(Brush.radialGradient(listOf(lerp(wax, Color.White, 0.22f), wax, lerp(wax, Color.Black, 0.5f)), center = center - Offset(r * 0.3f, r * 0.4f), radius = r * 1.7f), r)
        drawCircle(Color.Black.copy(alpha = 0.35f), r * 0.74f, style = Stroke(r * 0.09f))
    }, contentAlignment = Alignment.Center) { Text(label.take(1).uppercase(), style = obsLabelStyle((size.value * 0.46f).sp, ink, 0.sp)) }
}

/** Kouř nad prázdným místem: chuchvalce plynou a po nalezení ([gone] → 1) se rozestoupí. */
@Composable
private fun Smoke(time: androidx.compose.runtime.FloatState, gone: Float, modifier: Modifier) {
    val puff = painterResource(R.drawable.fx_kour2)
    Canvas(modifier) {
        val t = time.floatValue
        for (i in 0 until 7) {
            val a = i * 2.4f
            val side = if (i % 2 == 0) -1f else 1f
            val d = size.height * (0.62f + 0.09f * (i % 3))
            val x = size.width * (0.5f + 0.2f * sin(a + t * 0.16f)) + side * gone * size.width * 0.55f - d / 2
            val y = size.height * (0.55f + 0.22f * cos(a * 1.7f + t * 0.12f)) - d / 2
            drawContext.canvas.save()
            drawContext.canvas.translate(x, y)
            with(puff) { draw(androidx.compose.ui.geometry.Size(d, d), alpha = (0.5f + 0.16f * sin(t * 0.7f + a)) * (1f - gone)) }
            drawContext.canvas.restore()
        }
    }
}

// ── Runový kruh ───────────────────────────────────────────────────────────────

/** Runy z rovných tahů (písmo s runami nemá každý telefon): čtveřice x0,y0,x1,y1 v rámečku 0,5 × 1. */
private val RUNES = listOf(
    floatArrayOf(0f,0f,0f,1f, 0f,.32f,.5f,.05f, 0f,.6f,.5f,.33f),
    floatArrayOf(0f,1f,0f,0f, 0f,0f,.5f,.3f, .5f,.3f,.5f,1f),
    floatArrayOf(0f,0f,0f,1f, 0f,.22f,.42f,.48f, .42f,.48f,0f,.74f),
    floatArrayOf(0f,0f,0f,1f, 0f,0f,.5f,.26f, 0f,.3f,.5f,.56f),
    floatArrayOf(0f,0f,0f,1f, 0f,0f,.45f,.22f, .45f,.22f,0f,.46f, 0f,.46f,.5f,1f),
    floatArrayOf(.42f,.12f,0f,.5f, 0f,.5f,.42f,.88f),
    floatArrayOf(0f,0f,.5f,1f, .5f,0f,0f,1f),
    floatArrayOf(0f,0f,0f,1f, 0f,0f,.42f,.23f, .42f,.23f,0f,.48f),
    floatArrayOf(0f,0f,0f,1f, .5f,0f,.5f,1f, 0f,.36f,.5f,.64f),
    floatArrayOf(.25f,0f,.25f,1f, 0f,.38f,.5f,.62f),
    floatArrayOf(.25f,0f,.25f,1f, .25f,0f,0f,.28f, .25f,0f,.5f,.28f),
    floatArrayOf(0f,0f,0f,1f, 0f,0f,.42f,.24f, .42f,.24f,0f,.5f, 0f,.5f,.42f,.76f, .42f,.76f,0f,1f),
    floatArrayOf(0f,0f,0f,1f, .5f,0f,.5f,1f, 0f,0f,.5f,.46f, .5f,0f,0f,.46f),
    floatArrayOf(.25f,0f,.5f,.3f, .5f,.3f,0f,1f, .25f,0f,0f,.3f, 0f,.3f,.5f,1f),
    floatArrayOf(.25f,0f,.25f,1f, .25f,.48f,0f,0f, .25f,.48f,.5f,0f),
    floatArrayOf(.42f,0f,0f,.34f, 0f,.34f,.42f,.62f, .42f,.62f,0f,1f)
)
private const val RUNE_COUNT = 24

/** Runy rozestavěné po kruhu o poloměru 1 (vnější obruč), každá jako vlastní cesta. */
private fun runeRing(): List<Path> = List(RUNE_COUNT) { i ->
    val r = RUNES[(i * 7) % RUNES.size]
    val a = (2 * PI * i / RUNE_COUNT).toFloat()
    val h = 0.125f
    fun at(x: Float, y: Float): Offset {        // střed runy na poloměru 0,9; „nahoru“ míří ven
        val px = (x - 0.25f) * h; val py = -0.9f + (y - 0.5f) * h
        return Offset(px * cos(a) - py * sin(a), px * sin(a) + py * cos(a))
    }
    Path().apply {
        for (k in r.indices step 4) { at(r[k], r[k + 1]).let { moveTo(it.x, it.y) }; at(r[k + 2], r[k + 3]).let { lineTo(it.x, it.y) } }
    }
}

/** Obruče, pomalu se točící runy ([lit] z nich svítí) a sedmicípá hvězda; [gold] = nalezeno, vše zežloutne. */
private fun DrawScope.runeCircle(runes: List<Path>, t: Float, lit: Float, gold: Float) {
    val r = size.minDimension / 2 * 0.95f
    val ember = lerp(Color(0xFFFF8A2C), Color(0xFFFFE2A0), gold)
    val breath = 0.85f + 0.15f * sin(t * 1.6f)
    fun glowRing(radius: Float, w: Float) {
        drawCircle(ember.copy(alpha = 0.10f * breath), radius, style = Stroke(w * 7f))
        drawCircle(ember.copy(alpha = 0.22f * breath), radius, style = Stroke(w * 3.2f))
        drawCircle(ember, radius, style = Stroke(w))
    }
    glowRing(r, (2.2f + 2f * gold) * r / 155f); glowRing(r * 0.8f, (1.8f + 1.6f * gold) * r / 155f)
    drawContext.canvas.save()
    drawContext.canvas.translate(center.x, center.y)
    drawContext.canvas.scale(r, r)
    rotate(t * 9f % 360f, Offset.Zero) {
        runes.forEachIndexed { i, p ->
            val on = (lit - i).coerceIn(0f, 1f)
            if (on > 0f) drawPath(p, ember.copy(alpha = 0.30f * on * breath), style = Stroke(0.05f, cap = StrokeCap.Round))
            drawPath(p, lerp(Color(0xFF6B4A2C), Color(0xFFFFE0A8), on), style = Stroke(0.0135f, cap = StrokeCap.Round))
        }
    }
    if (gold < 1f) rotate(-t * 13f % 360f, Offset.Zero) {
        val star = Path().apply {
            for (k in 0..7) { val a = (2 * PI * (k * 3 % 7) / 7 - PI / 2).toFloat(); val x = 0.8f * cos(a); val y = 0.8f * sin(a); if (k == 0) moveTo(x, y) else lineTo(x, y) }
        }
        drawPath(star, ember.copy(alpha = 0.10f * (1f - gold)), style = Stroke(0.035f))
        drawPath(star, ember.copy(alpha = 0.42f * (1f - gold)), style = Stroke(0.008f))
    }
    drawContext.canvas.restore()
}
