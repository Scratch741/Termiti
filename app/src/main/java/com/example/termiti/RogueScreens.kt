package com.example.termiti

import androidx.compose.ui.draw.alpha
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import kotlin.math.roundToInt

// ═══════════════════════════════════════════════════════════════════════════
// Roguelike obrazovky: draft (výběr balíčku), odměna, konec runu.
// ═══════════════════════════════════════════════════════════════════════════

private fun resColor(type: ResourceType) = when (type) {
    ResourceType.MAGIC  -> MagicBlue
    ResourceType.ATTACK -> AttackRed
    ResourceType.STONES -> StoneColor
    ResourceType.CHAOS  -> ChaosOrange
}

// ─── Draft: deckbuilder – vyber 20 karet z kolekce v rámci rozpočtu ────────
@Composable
fun RogueDraftScreen(viewModel: GameViewModel, onBack: () -> Unit) {
    // Sestavení roguelike balíčku je Tvorba balíčku v roguelike režimu: stejné album,
    // filtry, detail karty i výběr ze tří (roguelike) balíčků – viz DeckBuilderScreen(rogue).
    DeckBuilderScreen(viewModel = viewModel, onBack = onBack, rogue = true)
}

// ─── Odměna po výhře ────────────────────────────────────────────────────────
/**
 * Odměna po vyhrané bitvě ve stejném rozložení jako Tvorba balíčku: vlevo horní lišta,
 * výzva, karty na výběr a pod nimi Nová nabídka, vpravo za svislou linkou panel balíčku se složením
 * a mana křivkou (přímo [DbDeckPanel]). Klepnutí na kartu ji přidá do balíčku, stejně
 * jako v albu.
 */
@Composable
fun RogueRewardScreen(viewModel: GameViewModel, onExit: () -> Unit, onMenu: () -> Unit) {
    val run = viewModel.rogueRun.value ?: return
    val s   = LocalStrings.current
    var showExitConfirm by remember { mutableStateOf(false) }
    val picking = run.rewardCardPicksLeft > 0

    // Balíček běhu jako Deck pro sdílený panel. Karty běhu mají instanční id, panel čte
    // šablony podle základního id; co by v šablonách chybělo, doplní se z balíčku samotného.
    val counts   = remember(run.deck) { run.deck.groupingBy { it.baseId }.eachCount() }
    val runDeck  = remember(counts) { Deck(id = -1, name = "", cardCounts = counts) }
    val deckPool = remember(run.deck, viewModel.allCards) {
        val known = viewModel.allCards.filter { it.id in counts }
        val ids   = known.mapTo(HashSet()) { it.id }
        known + run.deck.distinctBy { it.baseId }.filter { it.baseId !in ids }.map { it.copy(id = it.baseId) }
    }

    Box(Modifier.fillMaxSize()) {
        DbBackground()
        Row(Modifier.fillMaxSize().padding(DbFrameInset)) {

            // ── Vlevo: lišta běhu, výběr odměny, spodní lišta ─────────────────
            Column(Modifier.weight(DB_CATALOG_WEIGHT).fillMaxHeight()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(DbBarHeight)
                        .background(DbBarColor)
                        .padding(start = DbBarInset, end = 12.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ObsButton("Menu", Modifier.width(76.dp).height(28.dp), fontSize = 10.sp, onClick = onMenu)
                    ObsButton(s.surrender, Modifier.width(84.dp).height(28.dp), fontSize = 10.sp, onClick = { showExitConfirm = true })
                    // Info o běhu dostane jen zbylé místo (se zkrácením) – hrad a hradby vpravo
                    // se tak nikdy nezalomí na dva řádky.
                    // Dva řádky: „obtížnost · akt“ a pod tím „následuje Bitva X / 12“ – na jeden
                    // řádek se mezi tlačítka a hrad nevešlo (končilo „následuj…“).
                    val next  = s.rogueNext.format(run.actTitle, run.battleLabel).split("  ·  ", limit = 2)
                    Column(
                        Modifier.weight(1f).padding(horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "${run.difficulty.displayName}  ·  ${next[0]}",
                            color = ObsTextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, lineHeight = 11.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        if (next.size > 1) Text(
                            next[1],
                            color = BronzeText, fontSize = 9.sp, fontWeight = FontWeight.Bold, lineHeight = 11.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    // Hrad a hradby v obsidiánové destičce
                    Row(
                        Modifier
                            .height(26.dp)
                            .forgedPlate()
                            .padding(horizontal = 8.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(painterResource(R.drawable.castle_icon), contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("${run.hp}/${run.maxCastle}", color = HpGreen, fontFamily = ObsNum, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        Spacer(Modifier.width(4.dp))
                        Image(painterResource(R.drawable.wall_icon), contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("${run.wall}", color = StoneColor, fontFamily = ObsNum, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
                DbSeparator()

                Column(
                    Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    DialogTitle(if (picking) s.rogueVictory else "BONUS ZA BOSSE", fontSize = 24.sp)
                    if (picking) {
                        // ── Fáze 1: POVINNÝ výběr karet – nelze přeskočit, balíček musí růst ──
                        // Výzva a počet zbývajících výběrů velkým písmem hned pod nadpisem
                        Row(
                            Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Text(
                                s.roguePickCard.uppercase(),
                                style = obsLabelStyle(14.sp, ObsText, 1.5.sp)
                            )
                            Text(
                                s.roguePicksLeft.format(run.rewardCardPicksLeft),
                                style = obsLabelStyle(14.sp, BronzeText, 1.sp)
                            )
                        }
                        RewardCardRow(run.rewardCards, Modifier.weight(1f).fillMaxWidth()) { viewModel.pickRewardCard(it) }
                        // Nová nabídka hned pod kartami, ke kterým patří
                        ObsButton(
                            s.rogueReroll.format(run.rerollsLeft),
                            modifier = Modifier.width(210.dp).height(34.dp),
                            fontSize = 12.sp,
                            enabled  = run.rerollsLeft > 0,
                            onClick  = { viewModel.rerollRewardCards() }
                        )
                        Spacer(Modifier.height(20.dp))
                    } else {
                        Text(s.roguePickExtra.uppercase(), Modifier.padding(top = 8.dp), style = obsLabelStyle(12.sp, ObsText, 1.sp))
                        // ── Fáze 2: bonus navíc, jen po zabití bosse (volitelné) ──
                        Column(
                            Modifier.weight(1f).fillMaxWidth().run { val st = rememberScrollState(); scrollRail(st).verticalScroll(st) },
                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                RogueBonusCard(R.drawable.castle_icon, "+${RogueConfig.REWARD_MAX_CASTLE}", "Max hrad", Gold) { viewModel.pickRewardBonus(RogueReward.MaxCastle) }
                                RogueBonusCard(R.drawable.wall_icon, "+${RogueConfig.REWARD_WALL}", "Hradby", StoneColor) { viewModel.pickRewardBonus(RogueReward.Wall) }
                                RogueBonusCard(R.drawable.shield_icon, "+${RogueConfig.REWARD_REPAIR}", "Oprava", HpGreen) { viewModel.pickRewardBonus(RogueReward.Repair) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                RogueBonusCard(resourceIconRes(ResourceType.MAGIC), s.resMagic, s.rogueNewMine, MagicBlue) { viewModel.pickRewardBonus(RogueReward.Mine(ResourceType.MAGIC)) }
                                RogueBonusCard(resourceIconRes(ResourceType.ATTACK), s.resAttack, s.rogueNewMine, AttackRed) { viewModel.pickRewardBonus(RogueReward.Mine(ResourceType.ATTACK)) }
                                RogueBonusCard(resourceIconRes(ResourceType.STONES), s.resStone, s.rogueNewMine, StoneColor) { viewModel.pickRewardBonus(RogueReward.Mine(ResourceType.STONES)) }
                                RogueBonusCard(resourceIconRes(ResourceType.CHAOS), s.resChaos, s.rogueNewMine, ChaosOrange) { viewModel.pickRewardBonus(RogueReward.Mine(ResourceType.CHAOS)) }
                            }
                            ObsButton(
                                s.rogueSkip,
                                modifier = Modifier.width(210.dp).height(34.dp),
                                fontSize = 12.sp,
                                onClick  = { viewModel.skipRewardBonus() }
                            )
                        }
                    }
                }

            }

            DbVerticalSeparator()

            // ── Vpravo: hlavička + panel balíčku (totožný s Tvorbou balíčku) ──
            Column(Modifier.weight(DB_DECK_WEIGHT).fillMaxHeight()) {
                Row(
                    Modifier.fillMaxWidth().height(DbBarHeight).background(DbBarColor).padding(start = 10.dp, end = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.widthIn(min = 150.dp).height(28.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.matchParentSize().forged(Forged.IDLE))
                        Row(
                            Modifier.padding(horizontal = 12.dp),
                            verticalAlignment     = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(painterResource(R.drawable.card_icon), contentDescription = null, modifier = Modifier.size(15.dp), contentScale = ContentScale.Fit)
                            Text(
                                s.rogueYourDeck.format(run.deck.size),
                                style = obsLabelStyle(12.sp, Color.Unspecified).copy(brush = ForgedGold), maxLines = 1
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    RogueMinesRow(run.startMines)
                }
                DbSeparator()
                DbDeckPanel(
                    deck     = runDeck,
                    allCards = deckPool,
                    deckSize = run.deck.size,
                    modifier = Modifier.weight(1f).fillMaxWidth().dbDeckFrame()
                )
            }
        }
    }

    if (showExitConfirm) RogueSurrenderDialog(onStay = { showExitConfirm = false }) { showExitConfirm = false; onExit() }
}

/** Potvrzení, že se rozehraný run zahodí (odměna, stránka módu). */
@Composable
internal fun RogueSurrenderDialog(onStay: () -> Unit, onSurrender: () -> Unit) {
    val s = LocalStrings.current
    GameDialog(onDismissRequest = onStay) {
        DialogPanel(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogTitle(s.surrenderQ, fontSize = 22.sp)
            Spacer(Modifier.height(2.dp))
            Text(s.rogueSurrenderMsg, color = DialogTextMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ObsButton(
                    text      = s.stay,
                    modifier  = Modifier.widthIn(min = 114.dp).height(36.dp),
                    primary   = true,
                    fontSize  = 13.sp,
                    paddingH  = 20.dp,
                    onClick   = onStay
                )
                ObsButton(
                    text      = s.surrender,
                    modifier  = Modifier.widthIn(min = 114.dp).height(36.dp),
                    textColor = HpRed,
                    fontSize  = 13.sp,
                    paddingH  = 20.dp,
                    onClick   = onSurrender
                )
            }
        }
    }
}

/**
 * Nabízené karty vedle sebe (4), zvětšené tak, aby vyplnily místo.
 * Stejná kresba karty jako v albu Tvorby balíčku; klepnutí kartu vezme.
 * Kolem každé karty obrys a měkká záře v barvě vzácnosti (barvy jako při otevírání
 * balíčků); běžná jen jemně, legendární nejsilněji, epická a legendární pomalu pulzují.
 */
@Composable
private fun RewardCardRow(cards: List<Card>, modifier: Modifier = Modifier, onPick: (Card) -> Unit) {
    // Karty leží přímo na kůži jako v albu Tvorby balíčku
    BoxWithConstraints(
        modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        val n     = cards.size.coerceAtLeast(1)
        val glow  = REWARD_GLOW
        val gap   = 5.dp + glow
        // Místo pro záři kolem krajních karet, aby ji neořízl rámeček nabídky
        val scale = minOf(
            (maxWidth - gap * (n - 1) - glow * 2) / n / 100.dp,
            (maxHeight - glow * 2) / 140.dp,
            1.7f
        )
        val pulse by rememberInfiniteTransition(label = "rewardGlow").animateFloat(
            initialValue  = 0.75f,
            targetValue   = 1f,
            animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
            label         = "pulse"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            cards.forEach { card ->
                val color    = packRarityColor(card.rarity)
                val strength = rewardGlowStrength(card.rarity)
                val pulsing  = card.rarity >= Rarity.EPIC
                Box(
                    Modifier
                        .size(100.dp * scale, 140.dp * scale)
                        .cardGlow(color) { strength * (if (pulsing) pulse else 1f) }
                        .clip(RoundedCornerShape(6.dp * scale))
                        .clickable { SoundManager.playMenuTap(); onPick(card) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.requiredSize(100.dp, 140.dp).graphicsLayer { scaleX = scale; scaleY = scale }) {
                        CardPreview(card = card)
                    }
                }
            }
        }
    }
}

/** Jak daleko za okraj nabízené karty sahá záře vzácnosti. */
private val REWARD_GLOW = 9.dp

private fun rewardGlowStrength(r: Rarity) = when (r) {
    Rarity.COMMON    -> 0.35f
    Rarity.RARE      -> 0.70f
    Rarity.EPIC      -> 0.95f
    Rarity.LEGENDARY -> 1.15f
}

/**
 * Doly, se kterými hráč nastoupí do další bitvy: ikona dolu a počet u každé suroviny
 * (bez dolu ztlumeně). Bonus za bosse +1 důl se tu hned projeví.
 */
@Composable
private fun RogueMinesRow(mines: Map<ResourceType, Int>) {
    Row(
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Image(painterResource(R.drawable.mine_icon), contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(2.dp))
        for (t in listOf(ResourceType.MAGIC, ResourceType.ATTACK, ResourceType.STONES, ResourceType.CHAOS)) {
            val n = mines[t] ?: 0
            Row(
                Modifier.alpha(if (n > 0) 1f else 0.4f),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Image(painterResource(resourceIconRes(t)), contentDescription = null, modifier = Modifier.size(14.dp))
                Text("$n", color = resColor(t), fontFamily = ObsNum, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(3.dp))
        }
    }
}

/**
 * Čtvercová karta bonusové odměny (Fáze 2 odměny) – texturované plain_button_mini
 * pozadí (stejné jako CostChip/CatalogCardItem), ne vlastní barevný box.
 */
@Composable
private fun RogueBonusCard(@DrawableRes icon: Int, value: String, label: String, accent: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(100.dp)
            .height(78.dp)   // dvě řady a Přeskočit se vejdou bez posouvání
            .forgedPanel(alpha = 0.95f)
            .clickable { SoundManager.playMenuTap(); onClick() }
            .padding(vertical = 6.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(2.dp))
        Text(value, color = accent, fontFamily = ObsNum, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(label.uppercase(), style = obsLabelStyle(7.5.sp, ObsTextMuted, 0.5.sp))
    }
}

// ─── Výběr obtížnosti před zahájením runu ───────────────────────────────────
/**
 * Čtyři obtížnosti vedle sebe: co mění, co dá dokončení a bonus za první průchod.
 * Zamčená obtížnost ukazuje, kterou je potřeba dokončit. Klepnutí obtížnost vybere,
 * run zahájí až tlačítko (výchozí výběr = naposledy hraná odemčená obtížnost).
 */
@Composable
fun RogueDifficultyDialog(
    initial  : RogueDifficulty,
    onDismiss: () -> Unit,
    onStart  : (RogueDifficulty) -> Unit
) {
    val s       = LocalStrings.current
    val cleared = remember { PlayerProfileManager.rogueCleared() }
    var selected by remember { mutableStateOf(initial) }
    val shape   = RoundedCornerShape(16.dp)

    GameDialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        DialogPanel(
            horizontalPadding = 24.dp,
            bottomPadding = 18.dp,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DialogTitle(s.rogueChooseDifficulty, fontSize = 22.sp)
            Row(
                Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RogueDifficulty.entries.forEach { d ->
                    RogueDifficultyTile(d, cleared, selected == d) { selected = d }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ObsButton(
                    text     = s.back2,
                    modifier = Modifier.width(130.dp).height(36.dp),
                    fontSize = 12.sp,
                    paddingH = 4.dp,
                    onClick  = onDismiss
                )
                ObsButton(
                    text     = s.rogueStartRun,
                    modifier = Modifier.width(170.dp).height(36.dp),
                    primary  = true,
                    enabled  = selected.isUnlocked(cleared),
                    fontSize = 12.sp,
                    paddingH = 4.dp,
                    onClick  = { onStart(selected) }
                )
            }
        }
    }
}

@Composable
private fun RogueDifficultyTile(d: RogueDifficulty, cleared: Set<String>, selected: Boolean, onClick: () -> Unit) {
    val s        = LocalStrings.current
    val unlocked = d.isUnlocked(cleared)
    val done     = d.name in cleared
    Column(
        modifier = Modifier
            .width(146.dp)
            .fillMaxHeight()
            .then(if (selected) Modifier.forgedGlow(Color(0xFFFF7A28).copy(alpha = 0.5f), 9.dp) else Modifier)
            .obsidianSurface(2.dp, alpha = if (selected) 0.94f else 0.7f)
            .forgedClaws(if (selected) ForgedWarm else null)
            .clickable(enabled = unlocked) { SoundManager.playMenuTap(); onClick() }
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        val dim = if (unlocked) 1f else 0.45f
        Text(
            d.displayName.uppercase(), color = if (selected) Gold else TextPrimary,
            fontFamily = ObsNum, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
            maxLines = 1, modifier = Modifier.alpha(dim)
        )
        Text(
            d.displayDesc, color = TextMuted, fontSize = 9.sp, textAlign = TextAlign.Center,
            lineHeight = 11.sp, minLines = 3, modifier = Modifier.alpha(dim)
        )
        Text(
            s.rogueDiffStats.format((d.statMul * 100).roundToInt(), d.healOnWin, d.rerolls),
            color = TextPrimary, fontSize = 9.sp, textAlign = TextAlign.Center,
            lineHeight = 12.sp, modifier = Modifier.alpha(dim)
        )
        Spacer(Modifier.weight(1f))
        HorizontalDivider(color = Gold.copy(alpha = 0.18f), modifier = Modifier.padding(horizontal = 6.dp))
        Text(s.rogueDiffReward, color = TextMuted, fontSize = 8.sp, modifier = Modifier.alpha(dim))
        Row(
            Modifier.alpha(dim),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Image(painterResource(R.drawable.goldcoin_icon), contentDescription = null, modifier = Modifier.size(13.dp))
            Text("${d.totalRunGold}", color = Gold, fontFamily = ObsNum, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (d.finalPacks > 0) {
                Spacer(Modifier.width(4.dp))
                Image(painterResource(R.drawable.pack_art), contentDescription = null, modifier = Modifier.size(15.dp))
                Text("${d.finalPacks}", color = Gold, fontFamily = ObsNum, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        when {
            !unlocked -> Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Image(painterResource(R.drawable.lock_icon), contentDescription = null, modifier = Modifier.size(11.dp))
                Text(
                    s.rogueDiffLocked.format(d.requires?.displayName ?: ""), color = Crimson,
                    fontSize = 8.sp, textAlign = TextAlign.Center, lineHeight = 10.sp
                )
            }
            done -> Text("\u2713 ${s.rogueDiffCleared}", color = HpGreen, fontFamily = ObsNum, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            else -> Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text("+${d.firstClearPacks}", color = HpGreen, fontFamily = ObsNum, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Image(painterResource(R.drawable.pack_art), contentDescription = null, modifier = Modifier.size(13.dp))
                Text(s.rogueDiffFirstClear, color = HpGreen, fontSize = 8.sp)
            }
        }
    }
}

// ─── Konec runu ─────────────────────────────────────────────────────────────
@Composable
fun RogueEndScreen(viewModel: GameViewModel, onBack: () -> Unit) {
    val s       = LocalStrings.current
    val victory = viewModel.rogueVictory.value
    val run     = viewModel.rogueRun.value
    val battlesWon = (run?.battleIndex ?: 0).coerceAtMost(RogueConfig.TOTAL_BATTLES)

    // Stejná scéna jako výsledek v kampani: texturované pozadí s kamenným rámem a obsah
    // uvnitř něj. (Dřív plochý zaoblený panel s barevným okrajem a počet výher v rámečku,
    // který vypadal jako tlačítko.)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Image(
            painter            = rememberNativePainter(R.drawable.bg_campaign),
            contentDescription = null,
            modifier           = Modifier.fillMaxSize(),
            contentScale       = ContentScale.FillBounds
        )
        Box(Modifier.fillMaxSize().background(Color(0x4009070D)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start  = campaignInsetX(maxWidth),
                    end    = campaignInsetX(maxWidth),
                    top    = campaignInsetTop(maxHeight) + 8.dp,
                    bottom = campaignInsetBottom(maxHeight) + 8.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
          // Výsledek běhu v rámu dialogů s bronzovou deskou (jako mulligan, konec hry);
          // nadpis na desce v horním lemu rámu místo volného nadpisu a oddělovače
          DialogPanel(
              modifier = Modifier.run { val st = rememberScrollState(); scrollRail(st, 0.dp).verticalScroll(st) },
              horizontalPadding = 32.dp,
              bottomPadding = 24.dp,
              verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            DialogTitle(
                if (victory) s.rogueRunComplete else s.rogueRunOver,
                fontSize = 26.sp,
                gradient = if (victory) TitleGold else TitleBlood,
                modifier = Modifier.widthIn(min = 260.dp)
            )
            Text(
                if (victory) s.rogueAllBattles.format(RogueConfig.TOTAL_BATTLES) else s.rogueCastleFell,
                color = TextPrimary, fontSize = 13.sp, textAlign = TextAlign.Center
            )

            // Vyhrané bitvy: údaj s pohárem a postupem po bitvách, ne rámeček připomínající tlačítko
            Row(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Image(painterResource(R.drawable.trophy_icon), contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    s.rogueBattlesWon.format(battlesWon, RogueConfig.TOTAL_BATTLES),
                    color = Gold, fontFamily = ObsNum, fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
            }
            // Dvanáct bitev ve třech aktech – vyhrané zlatě, boss každého aktu větší
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(RogueConfig.ACTS) { act -> RogueActBattles(act) { it < battlesWon } }
            }

            viewModel.rogueEndReward.value?.let { RogueEndRewards(it) }

            Spacer(Modifier.height(6.dp))
            ObsButton(
                text     = s.backToMenuCaps,
                modifier = Modifier.width(260.dp).height(40.dp),
                primary  = true,
                fontSize = 13.sp,
                onClick  = onBack
            )
          }
        }
    }
}

/** Bitvy jednoho aktu: štíty a větší lebka bosse; bitvy, pro které [lit] neplatí, jsou ztlumené. */
@Composable
internal fun RogueActBattles(act: Int, lit: (Int) -> Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(RogueConfig.BATTLES_PER_ACT) { n ->
            val boss = n == RogueConfig.BATTLES_PER_ACT - 1
            Image(
                painter            = painterResource(if (boss) R.drawable.skull_icon else R.drawable.shield_icon),
                contentDescription = null,
                modifier           = Modifier.size(if (boss) 18.dp else 13.dp).alpha(if (lit(act * RogueConfig.BATTLES_PER_ACT + n)) 1f else 0.22f)
            )
        }
    }
}

/** Souhrn odměn na konci runu: zlaťáky, balíčky, XP, bonus za první dokončení, odemčená obtížnost. */
@Composable
private fun RogueEndRewards(r: RogueEndReward) {
    val s = LocalStrings.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(s.rogueRewardsTitle, color = TextMuted, fontFamily = ObsNum, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        if (r.gold == 0 && r.packs == 0 && r.xp == 0) {
            Text(s.rogueNoReward, color = TextMuted, fontSize = 11.sp, textAlign = TextAlign.Center)
            return@Column
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment     = Alignment.CenterVertically
        ) {
            if (r.gold > 0) {
                Image(painterResource(R.drawable.goldcoin_icon), contentDescription = null, modifier = Modifier.size(18.dp))
                Text("+${r.gold}", color = Gold, fontFamily = ObsNum, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            if (r.packs > 0) {
                Spacer(Modifier.width(8.dp))
                Image(painterResource(R.drawable.pack_art), contentDescription = null, modifier = Modifier.size(22.dp))
                Text("+${r.packs}", color = Gold, fontFamily = ObsNum, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            if (r.xp > 0) {
                Spacer(Modifier.width(8.dp))
                Text("+${r.xp} XP", color = TealLight, fontFamily = ObsNum, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (r.firstClearPacks > 0) {
            Text(s.rogueFirstClearBonus.format(r.firstClearPacks), color = HpGreen, fontSize = 11.sp)
        }
        r.unlocked?.let {
            Text(s.rogueUnlockedDiff.format(it.displayName), color = Gold, fontFamily = ObsNum, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}
