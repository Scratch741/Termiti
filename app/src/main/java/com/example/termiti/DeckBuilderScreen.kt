package com.example.termiti

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SolidColor
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.paint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

// Paleta barev → GameColors.kt

// ─── Helpers ─────────────────────────────────────────────────────────────────

@Composable
private fun SectionSeparator(modifier: Modifier = Modifier) = BronzeDivider(modifier)

/** Svislý oddělovač mezi katalogem a balíčkem (bronzová linka). */
@Composable
private fun VerticalSeparatorImage() = BronzeDividerVertical()

private fun cardFrameName(costType: ResourceType) = when (costType) {
    ResourceType.MAGIC  -> "card_frame_magic"
    ResourceType.ATTACK -> "card_frame_attack"
    ResourceType.CHAOS  -> "card_frame_chaos"
    ResourceType.STONES -> "card_frame_stones"
}

private fun resColor(type: ResourceType) = when (type) {
    ResourceType.MAGIC  -> MagicBlue
    ResourceType.ATTACK -> AttackRed
    ResourceType.STONES -> StoneColor
    ResourceType.CHAOS  -> ChaosOrange
}

// rarityColor → GameColors.kt

private fun CardEffect.toCategory(): String? = when (this) {
    is CardEffect.AttackPlayer,
    is CardEffect.AttackCastle,
    is CardEffect.AttackWall,
    is CardEffect.StealResource,
    is CardEffect.DrainResource,
    is CardEffect.Breakthrough,
    is CardEffect.WallStrike,
    is CardEffect.AttackPerDiscard,
    is CardEffect.MomentumAttack    -> "Útok"
    is CardEffect.Ward              -> "Obrana"
    is CardEffect.DecisionDispelAura -> "Rozhodnutí"
    is CardEffect.DispelRandomAura  -> "Útok"
    is CardEffect.CleanseCurses     -> "Obrana"
    is CardEffect.AddAura           -> when (this.kind) { AURA_MASONS, AURA_BONFIRE, AURA_ALTAR, AURA_CURSED_GATE -> "Obrana"; AURA_FORGE, AURA_OBSERVATORY, AURA_SHRINE, AURA_QUARRY -> "Zdroje"; else -> "Útok" }
    is CardEffect.ExtendAuras, is CardEffect.RandomAura -> "Zdroje"
    is CardEffect.RandomCurse       -> "Útok"
    is CardEffect.RandomCurseCards  -> "Chaos"
    is CardEffect.DrawAuraCard      -> "Zdroje"
    is CardEffect.DecisionCastAura  -> "Rozhodnutí"
    is CardEffect.DecisionStealAura -> "Rozhodnutí"
    is CardEffect.AddCardsToHand    -> "Útok"
    is CardEffect.BoostCardAttack   -> "Útok"
    is CardEffect.ConditionalEffect -> this.effect.toCategory()
    is CardEffect.BuildCastle       -> if (this.amount > 0) "Obrana" else "Útok"
    is CardEffect.ConvertWallToCastle -> "Obrana"
    is CardEffect.BuildWall         -> if (this.amount > 0) "Obrana" else "Útok"
    is CardEffect.AddResource,
    is CardEffect.ResourcePerWall   -> "Zdroje"
    is CardEffect.AddMine,
    is CardEffect.ConvertMine       -> "Doly"
    is CardEffect.DecisionBurnOpponent,
    is CardEffect.DecisionChooseType,
    is CardEffect.DecisionFromDiscard,
    is CardEffect.DecisionFromDeck,
    is CardEffect.DecisionDrawFromDeck,
    is CardEffect.DecisionMine,
    is CardEffect.DecisionChooseResource,
    is CardEffect.DecisionConvertResource,
    is CardEffect.DecisionChooseEffect,
    is CardEffect.DecisionDiscardCopies -> "Rozhodnutí"
    else                            -> null
}

/** Vrátí všechny kategorie efektů karty (karta může mít víc najednou, např. Obrana + Doly). */
internal fun Card.categories(): Set<String> =
    effects.mapNotNull { it.toCategory() }.toSet().ifEmpty { setOf("Ostatní") }

private fun Card.category() = categories().first()

/**
 * Lokalizuje auto-generovaný název balíčku ("Balíček 1" / "Deck 1" → aktivní jazyk).
 * Vlastní (přejmenované) názvy projdou beze změny.
 */
private val DEFAULT_DECK_NAME = Regex("^(?:Balíček|Deck) (\\d+)$")
fun localizedDeckName(name: String): String {
    val s = LanguageManager.currentStrings
    // Vestavěné názvy (startovní balíček, šablony) jsou uložené česky – přelož je.
    when (name) {
        "Začátečník"  -> return s.deckStarter
        "⚔️ Útočník"  -> return s.presetAttacker
        "⚔️ Útočník2" -> return s.presetAttacker2
        "🔮 Mágik"    -> return s.presetMage
        "🏰 Obránce"  -> return s.presetDefender
        "🏰 Obránce2" -> return s.presetDefender2
        "📚 Kartář"   -> return s.presetCardsmith
        "🕵️ Sabotér"  -> return s.presetSaboteur
        "💀 Nekromant" -> return s.presetNecro
        "✨ Aury"     -> return s.presetAuras
        "🧛 Upíři" -> return s.presetVampires
        "🛡️ Prokletá pevnost" -> return s.presetCursedFort
        "🔥 Pekelný nájezd" -> return s.presetInferno
        "🐍 Hydra" -> return s.presetHydra
        "☠️ Lovci duší" -> return s.presetSoulHunters
        "🐀 Krysy a mor" -> return s.presetRats
        "🥁 Válečné prapory" -> return s.presetBanners
        "🕯️ Kletby"  -> return s.presetCurses
    }
    val m = DEFAULT_DECK_NAME.find(name) ?: return name
    return s.deckDefaultName.format(m.groupValues[1].toInt())
}

// ─── Root ────────────────────────────────────────────────────────────────────
/**
 * @param rogue Roguelike režim: stejná obrazovka, ale upravují se tři uložené roguelike
 *   balíčky ([GameViewModel.roguePresets]) místo konstruovaných. Balíček má
 *   [RogueConfig.DECK_SIZE] karet a rozpočet vzácností [RogueConfig.BUDGET]; místo Šablon
 *   je v hlavičce tlačítko, které s hotovým balíčkem zahájí běh.
 */
@Composable
fun DeckBuilderScreen(viewModel: GameViewModel, onBack: () -> Unit, rogue: Boolean = false) {
    // Při otevření srovnej balíčky s kolekcí – rozebrané karty v nich nesmí zůstat
    LaunchedEffect(Unit) { viewModel.trimAllDecksToOwned() }
    val decks: List<Deck> =
        if (rogue) viewModel.roguePresets.mapIndexed { i, p -> Deck(i, p.name, p.cardCounts) }
        else viewModel.decks
    val activeDeckIdx  = if (rogue) viewModel.rogueSlot.value else viewModel.activeDeckIndex.value
    val deckSize       = if (rogue) RogueConfig.DECK_SIZE else 30

    var editingIdx     by remember { mutableIntStateOf(activeDeckIdx) }
    val editingDeck    = decks[editingIdx]

    val setCount: (String, Int) -> Unit = { id, n ->
        if (rogue) viewModel.setRogueCardCount(editingIdx, id, n) else viewModel.setCardCount(editingIdx, id, n)
    }
    // Rozpočet vzácností (jen roguelike): legendární 4 · epická 2 · vzácná 1 · běžná 0
    val cardById    = remember(viewModel.allCards) { viewModel.allCards.associateBy { it.id } }
    val budgetSpent = if (!rogue) 0 else editingDeck.cardCounts.entries.sumOf { (id, n) ->
        (cardById[id]?.let { RogueConfig.rarityBudgetCost(it.rarity) } ?: 0) * n
    }
    val fitsBudget: (Card) -> Boolean = { c ->
        !rogue || budgetSpent + RogueConfig.rarityBudgetCost(c.rarity) <= RogueConfig.BUDGET
    }
    val deckComplete = editingDeck.totalCards == deckSize && (!rogue || budgetSpent <= RogueConfig.BUDGET)

    var previewCard    by remember { mutableStateOf<Card?>(null) }
    // Přetahování karet mezi albem a balíčkem; [added] = naposledy přidaná karta (seznam na ni sjede a rozsvítí ji)
    val dragScope      = rememberCoroutineScope()
    val drag           = remember { DeckDragState(dragScope) }
    var added          by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var profile        by remember { mutableStateOf(PlayerProfileManager.profile) }

    // Filter state
    var filterRes      by remember { mutableStateOf<ResourceType?>(null) }
    var filterUnlocked by remember { mutableStateOf(false) }
    var searchQuery    by remember { mutableStateOf("") }
    var filterCost     by remember { mutableStateOf<Int?>(null) }
    var filterRarity   by remember { mutableStateOf<Rarity?>(null) }
    /** Jen karty s dolem (typ DŮL nebo efekt, který důl přidá / mění). */
    var filterMines    by remember { mutableStateOf(false) }

    var showPresets    by remember { mutableStateOf(false) }
    /** Roguelike: výběr obtížnosti po klepnutí na Zahájit run. */
    var showDifficulty by remember { mutableStateOf(false) }
    var showDeckPicker by remember { mutableStateOf(false) }
    var showDeckCode   by remember { mutableStateOf(false) }
    /** Šablona čekající na potvrzení (přepsala by neprázdný balíček). */
    var pendingPreset  by remember { mutableStateOf<Int?>(null) }
    /** Dotaz při odchodu s rozdělaným balíčkem (1–29 karet). */
    var showIncomplete by remember { mutableStateOf(false) }
    val requestBack = {
        // Roguelike balíček se ukládá průběžně a nikam se „nedoplňuje" → bez dotazu
        if (!rogue && editingDeck.totalCards in 1..29) showIncomplete = true else onBack()
    }

    val filteredCards = remember(filterRes, filterUnlocked, searchQuery, filterCost, filterRarity, filterMines, profile) {
        viewModel.allCards
            .filter { card ->
                card.effects.none { it is CardEffect.TrapOnDraw } &&
                !card.isPlaceholder &&
                (filterRes == null || card.costType == filterRes) &&
                (filterRarity == null || card.rarity == filterRarity) &&
                (!filterMines || card.isMineCard()) &&
                (!filterUnlocked || run {
                    profile?.allCardsUnlocked == true ||
                    CardCollectionManager.isBasicCard(card) ||
                    (profile?.cardCollection?.getOrDefault(card.id, 0) ?: 0) > 0
                }) &&
                (searchQuery.isBlank() || card.displayName.contains(searchQuery.trim(), ignoreCase = true) ||
                    card.displayDescription.contains(searchQuery.trim(), ignoreCase = true)) &&
                (filterCost == null ||
                    if (filterCost == 7) card.cost >= 7 else card.cost == filterCost)
            }
            .sortedWith(compareBy({ it.cost }, { it.costType.ordinal }, { it.displayName }))
    }

    // Upravovaný balíček se stává aktivním (hraje se s ním), jakmile má 30 karet –
    // po výběru hotového balíčku i po doplnění poslední karty. Samostatné tlačítko
    // „Nastavit aktivní" proto není potřeba.
    LaunchedEffect(editingIdx, editingDeck.isValid) {
        if (rogue) viewModel.setRogueSlot(editingIdx)   // roguelike: vybraný balíček = ten, se kterým se půjde do běhu
        else if (editingDeck.isValid && editingIdx != activeDeckIdx) viewModel.setActiveDeck(editingIdx)
    }

    Box(Modifier.fillMaxSize()) {
        DbBackground()
        Row(Modifier.fillMaxSize().padding(DbFrameInset)) {

            // ── Left: album katalogu (listuje se po stránkách 4×2) ────────────
            Column(Modifier.weight(CATALOG_WEIGHT).fillMaxHeight()) {
                ResourceTabBar(
                    filterRes   = filterRes,
                    onResFilter = { filterRes = if (filterRes == it) null else it },
                    filterRarity   = filterRarity,
                    onRarityFilter = { filterRarity = if (filterRarity == it) null else it },
                    filterMines    = filterMines,
                    onMinesFilter  = { filterMines = !filterMines },
                    onBack      = requestBack
                )
                SectionSeparator()

                val pageCount  = maxOf(1, (filteredCards.size + CARDS_PER_PAGE - 1) / CARDS_PER_PAGE)
                val pagerState = rememberPagerState(pageCount = { pageCount })
                val scope      = rememberCoroutineScope()
                // Nový filtr = jiná sada karet → zpět na první stranu
                LaunchedEffect(filterRes, filterUnlocked, searchQuery, filterCost, filterRarity, filterMines) { pagerState.scrollToPage(0) }

                Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    PageArrow(left = true, enabled = pagerState.currentPage > 0) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    }
                    HorizontalPager(
                        state    = pagerState,
                        // Stačí popotáhnout o 15 % stránky (výchozí půlka se pomalejším tahem vracela)
                        flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(pagerState, snapPositionalThreshold = 0.15f),
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { page ->
                        AlbumPage(filteredCards.drop(page * CARDS_PER_PAGE).take(CARDS_PER_PAGE)) { card, scale, row ->
                            val count  = editingDeck.cardCounts[card.id] ?: 0
                            val isFull = editingDeck.totalCards >= deckSize || !fitsBudget(card)
                            val usable = when {
                                profile?.allCardsUnlocked == true ||
                                CardCollectionManager.isBasicCard(card) -> card.rarity.maxCopies
                                else -> minOf(
                                    profile?.cardCollection?.getOrDefault(card.id, 0) ?: 0,
                                    card.rarity.maxCopies
                                )
                            }
                            val isNew = !CardCollectionManager.isBasicCard(card) &&
                                usable > 0 &&
                                profile?.allCardsUnlocked != true &&
                                card.id !in (profile?.seenCards ?: emptySet())
                            AlbumCard(
                                card     = card,
                                count    = count,
                                usable   = usable,
                                isNew    = isNew,
                                scale    = scale,
                                drag     = Modifier.deckDrag(
                                    drag, card, fromDeck = false, valid = count < usable && !isFull,
                                    onDrop = {
                                        SoundManager.playMenuTap()
                                        setCount(card.id, count + 1)
                                        added = card.id to (added?.second ?: 0) + 1
                                    },
                                    onPageBack = { if (pagerState.currentPage > 0) scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                                    gapBelow = row == 0
                                ),
                                onDetail = {
                                    if (isNew) {
                                        PlayerProfileManager.markCardsSeen(setOf(card.id))
                                        profile = PlayerProfileManager.profile
                                    }
                                    previewCard = card
                                }
                            )
                        }
                    }
                    PageArrow(left = false, enabled = pagerState.currentPage < pageCount - 1) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                }

                SectionSeparator()
                CatalogBottomBar(
                    filterCost     = filterCost,
                    onCostFilter   = { filterCost = if (filterCost == it) null else it },
                    searchQuery    = searchQuery,
                    onSearchChange = { searchQuery = it },
                    filterUnlocked = filterUnlocked,
                    onUnlocked     = { filterUnlocked = !filterUnlocked },
                    page           = pagerState.currentPage + 1,
                    pageCount      = pageCount
                )
            }

            VerticalSeparatorImage()

            // ── Right: top bar + deck panel ───────────────────────────
            Column(
                Modifier.weight(DECK_WEIGHT).fillMaxHeight()
                    .onGloballyPositioned { drag.deckArea = it }
                    // Kam kartu pustit: teplé světlo od levého okraje panelu, nad panelem zesílí
                    .drawBehind {
                        if (drag.busy && !drag.fromDeck && drag.valid) drawRect(Brush.horizontalGradient(
                            0f to CardLight.Playable.copy(alpha = if (drag.overDeck) .34f else .16f), .7f to Color.Transparent))
                    }
            ) {
                TopBar(
                    editingDeck = editingDeck,
                    deckIconRes = deckIconRes(editingDeck, viewModel.allCards),
                    onPickDeck  = { showDeckPicker = true },
                    onShowPresets = { showPresets = true },
                    onRename    = { if (rogue) viewModel.renameRoguePreset(editingIdx, it) else viewModel.renameDeck(editingIdx, it) },
                    // Roguelike: místo Šablon tlačítko, které s hotovým balíčkem zahájí běh
                    startRunEnabled = if (rogue) deckComplete else null,
                    onStartRun  = { viewModel.setRogueSlot(editingIdx); showDifficulty = true }
                )
                DeckPanel(
                    deck            = editingDeck,
                    allCards        = viewModel.allCards,
                    drag            = drag,
                    onRemove        = { cardId ->
                        val c = editingDeck.cardCounts[cardId] ?: 0
                        if (c > 0) { SoundManager.playMenuTap(); setCount(cardId, c - 1) }
                    },
                    onDetail        = { previewCard = it },
                    added           = added,
                    deckSize        = deckSize,
                    complete        = deckComplete,
                    budget          = if (rogue) budgetSpent to RogueConfig.BUDGET else null,
                    // Balíček v rámu dialogu; tenčí rohy, ať zbude místo na seznam
                    modifier        = Modifier.weight(1f).fillMaxWidth().padding(end = 4.dp, bottom = 4.dp).dialogFrame(34.dp)
                        .padding(start = 13.dp, end = 13.dp, top = 9.dp, bottom = 10.dp)
                )
            }
        }

        DeckDragGhost(drag)

        // ── Full Card Preview Overlay ─────────────────────────────────────────
        if (previewCard != null) {
            val card = previewCard!!

            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.0f to Color(0xCC000000),
                            0.6f to Color(0xDD000000),
                            1.0f to Color(0xF0000000)
                        )
                    )
                    .clickable { previewCard = null },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { /* pohlcení kliků – nezavírá overlay */ },
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Karty, které tahle karta vytváří (Hlava hydry, Bomba, krysy…) i další kroky řetězu
                    // (Prastarý kolos → Probuzení → Úder kolosu) – menší náhled vlevo, max 2, nejdřív přímé
                    val spawned = remember(card.id) {
                        val found = mutableListOf<Card>()
                        var level = listOf(card)
                        while (level.isNotEmpty() && found.size < 2) {
                            level = level.flatMap { c -> (c.effects + c.discardEffects).flatMap { it.spawnIds() } }.distinct()
                                .mapNotNull { id -> viewModel.allCards.find { it.id == id } }
                                .filter { c -> c.id != card.id && found.none { it.id == c.id } }
                            found += level
                        }
                        found.take(2)
                    }
                    if (spawned.isNotEmpty()) Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { spawned.forEach { CardPreview(card = it) } }
                    KeywordColumn(card)
                    FullCardPreview(card)
                    val pvCount  = editingDeck.cardCounts[card.id] ?: 0
                    val pvUsable = when {
                        profile?.allCardsUnlocked == true ||
                        CardCollectionManager.isBasicCard(card) -> card.rarity.maxCopies
                        else -> minOf(
                            profile?.cardCollection?.getOrDefault(card.id, 0) ?: 0,
                            card.rarity.maxCopies
                        )
                    }
                    CardActionPanel(
                        card        = card,
                        profile     = profile,
                        onCraft = {
                            CardCollectionManager.craftCard(card.id, viewModel.allCards)
                            profile = PlayerProfileManager.profile
                        },
                        onDismantle = {
                            CardCollectionManager.dismantleCard(card.id, viewModel.allCards)
                            profile = PlayerProfileManager.profile
                            viewModel.trimDecksToOwned(card.id)
                        },
                        onClose = { previewCard = null },
                        deckCount    = pvCount,
                        deckMax      = pvUsable,
                        canAddToDeck = pvCount < pvUsable && editingDeck.totalCards < deckSize && fitsBudget(card),
                        onAddToDeck  = {
                            setCount(card.id, pvCount + 1)
                        },
                        onRemoveFromDeck = {
                            if (pvCount > 0) setCount(card.id, pvCount - 1)
                        }
                    )
                }
            }
        }

        // ── Výběr balíčku k úpravě ────────────────────────────────────────────
        if (showDeckPicker) {
            DeckPickerOverlay(
                decks      = decks,
                allCards   = viewModel.allCards,
                editingIdx = editingIdx,
                activeIdx  = activeDeckIdx,
                deckSize   = deckSize,
                onPick     = { idx ->
                    editingIdx = idx          // aktivním se stane sám, je-li hotový (viz LaunchedEffect)
                    showDeckPicker = false
                },
                onDismiss  = { showDeckPicker = false },
                onCode     = { showDeckPicker = false; showDeckCode = true }
            )
        }
        if (showDeckCode) {
            DeckCodeOverlay(
                deck      = editingDeck,
                allCards  = viewModel.allCards,
                deckSize  = deckSize,
                onImport  = { counts, name ->
                    viewModel.loadDeckCode(editingIdx, counts, rogue)
                    if (name != null) { if (rogue) viewModel.renameRoguePreset(editingIdx, name) else viewModel.renameDeck(editingIdx, name) }
                },
                onDismiss = { showDeckCode = false }
            )
        }

        // ── Roguelike: výběr obtížnosti a zahájení runu ───────────────────────
        if (showDifficulty) {
            RogueDifficultyDialog(
                initial   = viewModel.rogueLastDifficulty,
                onDismiss = { showDifficulty = false },
                onStart   = { d -> showDifficulty = false; viewModel.startRogueRun(d) }
            )
        }

        // ── Šablony balíčků ───────────────────────────────────────────────────
        if (showPresets) {
            PresetOverlay(
                presets   = viewModel.presetTemplates.map { it.first },
                onPick    = {
                    showPresets = false
                    // Prázdný balíček není co přepsat → rovnou; jinak se nejdřív zeptej
                    if (editingDeck.totalCards == 0) viewModel.loadPreset(editingIdx, it) else pendingPreset = it
                },
                onDismiss = { showPresets = false }
            )
        }
        pendingPreset?.let { idx ->
            val s = LocalStrings.current
            ChoiceOverlay(
                title     = s.dbPresetConfirmTitle,
                message   = s.dbPresetConfirmMsg.format(deckTitle(viewModel.presetTemplates[idx].first), deckTitle(editingDeck.name)),
                onDismiss = { pendingPreset = null },
                choices   = listOf(
                    Choice(s.cancel) { pendingPreset = null },
                    Choice(s.dbPresetConfirmYes, primary = true) { viewModel.loadPreset(editingIdx, idx); pendingPreset = null }
                )
            )
        }

        // ── Odchod s rozdělaným balíčkem ──────────────────────────────────────
        if (showIncomplete) {
            val s = LocalStrings.current
            ChoiceOverlay(
                title     = s.dbIncompleteTitle,
                message   = s.dbIncompleteMsg.format(deckTitle(editingDeck.name), editingDeck.totalCards),
                onDismiss = { showIncomplete = false },
                choices   = listOf(
                    Choice(s.dbIncompleteStay) { showIncomplete = false },
                    Choice(s.dbIncompleteLeave, HpRed) { showIncomplete = false; onBack() },
                    // Doplní a zůstane v editoru, ať hráč vidí, co přibylo
                    Choice(s.dbIncompleteFill, primary = true) { viewModel.autoCompleteDeck(editingIdx); showIncomplete = false }
                )
            )
        }

        // ── Změny karet (rarita, cena, účinek, limit kopií) ──────────────────
        // Kreslí se NAD náhledem karty: hráč o změnách musí vědět dřív, než
        // začne balíček upravovat – mohly mu i zmizet kopie z kolekce.
        val limitReport by viewModel.cardLimitReport
        val cardDiffs by viewModel.cardDiffs
        if (limitReport != null || cardDiffs.isNotEmpty()) {
            val rows = remember(limitReport, cardDiffs) { cardChangeRows(viewModel.allCards, limitReport, cardDiffs) }
            if (rows.isEmpty()) {
                // Všechny dotčené karty zmizely z katalogu → není co ukazovat
                LaunchedEffect(rows) { viewModel.dismissCardChanges() }
            } else {
                CardChangesOverlay(
                    rows        = rows,
                    dustGained  = limitReport?.dustGained ?: 0,
                    deckRemoved = limitReport?.deckCardsRemoved ?: 0,
                    onDismiss   = {
                        SoundManager.playMenuTap()
                        viewModel.dismissCardChanges()
                        profile = PlayerProfileManager.profile   // prach se změnil
                    }
                )
            }
        }
    }
}

/**
 * Název balíčku vedle ikony převládající suroviny (hlavička, výběr balíčku): bez
 * úvodního emoji, které si název nese ze šablony („⚔️ Útočník") – jinak by měl ikony dvě.
 */
internal fun deckTitle(name: String): String =
    localizedDeckName(name).dropWhile { !it.isLetterOrDigit() }.ifEmpty { localizedDeckName(name) }

// ─── Top Bar ─────────────────────────────────────────────────────────────────
@Composable
private fun TopBar(
    editingDeck: Deck,
    @DrawableRes deckIconRes: Int,
    onPickDeck: () -> Unit,
    onShowPresets: () -> Unit,
    onRename: (String) -> Unit,
    /** null = konstruovaný režim (tlačítko Šablony); jinak roguelike tlačítko pro zahájení běhu. */
    startRunEnabled: Boolean? = null,
    onStartRun: () -> Unit = {}
) {
    var isEditingName  by remember(editingDeck.id) { mutableStateOf(false) }
    var nameInput      by remember(editingDeck.name) { mutableStateOf(editingDeck.name) }
    val focusRequester = remember { FocusRequester() }

    Row(
        // Vpravo víc místa: zaoblený roh displeje jinak usekává tlačítko Šablony
        Modifier.fillMaxWidth().height(TOP_BAR_HEIGHT).background(DbBarColor)
            .padding(start = 10.dp, end = 26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Název decku (editovatelný)
        if (isEditingName) {
            BasicTextField(
                value           = nameInput,
                onValueChange   = { if (it.length <= 20) nameInput = it },
                singleLine      = true,
                textStyle       = TextStyle(
                    color      = TextPrimary,
                    fontSize   = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    onRename(nameInput); isEditingName = false
                }),
                cursorBrush     = SolidColor(Gold),
                modifier = Modifier
                    .width(150.dp)
                    .focusRequester(focusRequester)
                    .height(28.dp)
                    .forgedField()
                    .wrapContentHeight()
                    .padding(horizontal = 10.dp)
            )
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            ObsButton(
                text     = "✓",
                modifier = Modifier.size(26.dp),
                fontSize = 11.sp,
                paddingH = 0.dp,
                onClick  = { onRename(nameInput); isEditingName = false }
            )
        } else {
            // Ikona převládající suroviny + název; klik otevře výběr balíčku
            Box(
                Modifier
                    .widthIn(min = 150.dp, max = 190.dp)   // bez weight: jinak by se o místo dělil s mezerou před Šablonami
                    .height(28.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { SoundManager.playMenuTap(); onPickDeck() },
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.matchParentSize().forged(Forged.IDLE))
                Row(
                    Modifier.padding(horizontal = 12.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(painterResource(deckIconRes), contentDescription = null, modifier = Modifier.size(15.dp), contentScale = ContentScale.Fit)
                    Text(
                        deckTitle(editingDeck.name),
                        style    = obsLabelStyle(12.sp, Color.Unspecified).copy(brush = ForgedGold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ObsButton(
                text     = "✎",
                modifier = Modifier.size(26.dp),
                fontSize = 12.sp,
                paddingH = 0.dp,
                onClick  = { nameInput = editingDeck.name; isEditingName = true }
            )
        }

        Spacer(Modifier.weight(1f))
        if (startRunEnabled != null) {
            ObsButton(
                text     = LocalStrings.current.rogueStartRun,
                modifier = Modifier.width(104.dp).height(28.dp),
                primary  = true,
                fontSize = 9.sp,
                enabled  = startRunEnabled,
                onClick  = onStartRun
            )
        } else {
            ObsButton(
                text     = LocalStrings.current.dbTemplates,
                modifier = Modifier.width(90.dp).height(28.dp),
                fontSize = 10.sp,
                onClick  = onShowPresets
            )
        }
    }
}

/**
 * Surovina, která v balíčku převládá (nejvíc karet, bez shody na prvním místě),
 * nebo null. Podle ní má balíček ikonu v hlavičce i ve výběru balíčků.
 */
internal fun Deck.dominantResource(allCards: List<Card>): ResourceType? {
    val byType = allCards
        .filter { (cardCounts[it.id] ?: 0) > 0 }
        .groupBy { it.costType }
        .mapValues { (_, cards) -> cards.sumOf { cardCounts[it.id] ?: 0 } }
    val top = byType.maxByOrNull { it.value } ?: return null
    return top.key.takeIf { byType.values.count { it == top.value } == 1 }
}

@DrawableRes
private fun deckIconRes(deck: Deck, allCards: List<Card>): Int =
    deck.dominantResource(allCards)?.let { resourceIconRes(it) } ?: R.drawable.card_icon

// ─── Rozložení ───────────────────────────────────────────────────────────────
/** Poměr šířky katalogu a panelu balíčku (pruh filtrů má pevnou šířku [RAIL_WIDTH]). */
private const val CATALOG_WEIGHT = 1.5f
private const val DECK_WEIGHT    = 1f
/** Album: karet na řádek a na stránku (2 řádky). */
private const val CARDS_PER_ROW  = 4
/** Levé odsazení obsahu horní i spodní lišty – v zákrytu s levým okrajem první karty alba. */
private val BAR_INSET = 33.dp
private const val CARDS_PER_PAGE = 8
private val RAIL_CHIP  = 30.dp
/** Výška horní lišty katalogu i hlavičky balíčku – oddělovače pod nimi musí být v jedné lince. */
private val TOP_BAR_HEIGHT = 40.dp
/** Podklad lišt – jen lehké ztmavení obsidiánu, lišty oddělují bronzové linky. */
private val DbBar = Color(0xFF060507)

// ─── Díly rozložení sdílené s obrazovkami ve stejném stylu (odměna v roguelike) ──
internal const val DB_CATALOG_WEIGHT = CATALOG_WEIGHT
internal const val DB_DECK_WEIGHT    = DECK_WEIGHT
internal val DbBarHeight: Dp get() = TOP_BAR_HEIGHT
internal val DbBarInset: Dp get() = BAR_INSET
internal val DbBarColor: Color get() = DbBar.copy(alpha = 0.35f)

/** Odsazení obsahu od okraje obrazovky – místo pro kovový rám z [DbBackground]. */
internal val DbFrameInset = 4.dp

/**
 * Pozadí Tvorby balíčku: tmavá kůže s raženým ornamentem v kovovém rámu. Textura rámu má kolem kovu
 * průhledný okraj pro drápy (3 dp), obrázek proto končí až pod kovem a nikde za rám nevyčnívá.
 */
@Composable
internal fun DbBackground() {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Image(
            painter = rememberNativePainter(R.drawable.db_bg_kuze),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().padding(4.dp),
            contentScale = ContentScale.Crop
        )
        // Stín od rámu dovnitř – obrázek vypadá zasazený
        Box(Modifier.fillMaxSize().padding(4.dp).drawBehind {
            val w = 16.dp.toPx(); val c = listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)
            drawRect(Brush.verticalGradient(c, 0f, w)); drawRect(Brush.verticalGradient(c.reversed(), size.height - w, size.height))
            drawRect(Brush.horizontalGradient(c, 0f, w)); drawRect(Brush.horizontalGradient(c.reversed(), size.width - w, size.width))
        })
        Box(Modifier.fillMaxSize().forgedClaws())
    }
}

@Composable
internal fun DbSeparator(modifier: Modifier = Modifier) = SectionSeparator(modifier)

@Composable
internal fun DbVerticalSeparator() = VerticalSeparatorImage()

/** Panel balíčku jen k nahlédnutí (složení, mana křivka, karty podle suroviny) – bez odebírání. */
@Composable
internal fun DbDeckPanel(deck: Deck, allCards: List<Card>, deckSize: Int, modifier: Modifier = Modifier) =
    DeckPanel(deck = deck, allCards = allCards, onRemove = {}, deckSize = deckSize, complete = true, modifier = modifier)

// ─── Záložky surovin ──────────────────────────────────────────────────────────
/**
 * Horní lišta katalogu: Zpět, filtr suroviny a filtr vzácnosti. Suroviny jsou jen ikony
 * (dřív tlačítka s názvem), aby se vedle nich vešly čtyři drahokamy vzácností.
 * Klik na aktivní filtr ho zruší.
 */
@Composable
private fun ResourceTabBar(
    filterRes: ResourceType?,
    onResFilter: (ResourceType) -> Unit,
    filterRarity: Rarity?,
    onRarityFilter: (Rarity) -> Unit,
    filterMines: Boolean,
    onMinesFilter: () -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(TOP_BAR_HEIGHT)
            .background(DbBarColor)
            .padding(start = BAR_INSET, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        ObsButton(
            text     = s.back,
            modifier = Modifier.width(80.dp).height(28.dp),
            fontSize = 10.sp,
            onClick  = onBack
        )
        // Obě skupiny drží pevnou šířku a sedí uprostřed zbylého místa
        Spacer(Modifier.weight(1f))
        FilterGroup(5.dp) {
            ResourceType.entries.forEach { type ->
                IconChip(resourceIconRes(type), filterRes == type, size = 30.dp) { onResFilter(type) }
            }
            // Doly – kombinuje se se surovinou (Magie + Doly = doly magie)
            IconChip(R.drawable.mine_icon, filterMines, size = 30.dp) { onMinesFilter() }
        }
        Spacer(Modifier.width(10.dp))
        FilterGroup(5.dp) {
            Rarity.entries.forEach { r ->
                RarityChip(r, filterRarity == r, size = 30.dp) { onRarityFilter(r) }
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

/** Karta s dolem: typ DŮL (jak ho ukazuje karta) nebo efekt, který důl přidá, vybere či přemění. */
private fun Card.isMineCard(): Boolean =
    type == "Důl" || effects.any {
        it is CardEffect.AddMine || it is CardEffect.DecisionMine || it is CardEffect.ConvertMine
    }

/** Filtr na společné desce ([bronzeStrip]): vypnutý jen ikona, zapnutý žhavá kovaná destička. */
@Composable
private fun Modifier.filterChip(active: Boolean): Modifier =
    if (active) forged(Forged.EMBER) else this

/** Skupina filtrů na jedné bronzové desce. */
@Composable
private fun FilterGroup(gap: Dp, content: @Composable RowScope.() -> Unit) =
    Row(Modifier.bronzeStrip().padding(horizontal = 6.dp), Arrangement.spacedBy(gap), Alignment.CenterVertically, content)

/** Filtr vzácnosti: destička s drahokamem dané vzácnosti (výřez z rámu karty – [RarityGem]). */
@Composable
private fun RarityChip(rarity: Rarity, active: Boolean, size: Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { SoundManager.playMenuTap(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.fillMaxSize().filterChip(active))
        RarityGem(rarity, size * 0.5f)
    }
}

/** Šipka listování albem: kovaný hrot, na kraji alba vyhaslý. */
@Composable
private fun PageArrow(left: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = 2.dp)
            .size(24.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled
            ) { SoundManager.playMenuTap(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        ForgedArrow(left, if (enabled) ForgedGold else SolidColor(ForgedOffText.copy(alpha = 0.6f)), Modifier.size(8.dp, 9.dp))
    }
}

/** Jedna stránka alba: 2 řádky po [CARDS_PER_ROW] kartách, zmenšených tak, aby se vešly celé. */
@Composable
private fun AlbumPage(cards: List<Card>, cardContent: @Composable (Card, Float, Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 4.dp)) {
        val gap   = 5.dp
        val rows  = CARDS_PER_PAGE / CARDS_PER_ROW
        val scale = minOf(
            (maxWidth  - gap * (CARDS_PER_ROW - 1)) / CARDS_PER_ROW / 100.dp,
            (maxHeight - gap * (rows - 1)) / rows / 140.dp
        )
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (c in 0 until CARDS_PER_ROW) {
                        val card = cards.getOrNull(r * CARDS_PER_ROW + c)
                        Box(Modifier.size(100.dp * scale, 140.dp * scale)) {
                            if (card != null) cardContent(card, scale, r)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Karta v albu. Klik otevře detail (výroba, rozebrání, počet kopií), do balíčku se přetahuje ([drag]).
 * Tečky vpravo nahoře: kopie v balíčku / vlastněné / chybějící – viz [CopyDots].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumCard(
    card: Card,
    count: Int,
    usable: Int,
    isNew: Boolean,
    scale: Float,
    drag: Modifier,
    onDetail: () -> Unit
) {
    val isLocked = usable == 0 && !CardCollectionManager.isBasicCard(card)
    val shape    = RoundedCornerShape(6.dp * scale)
    Box(
        Modifier
            .fillMaxSize()
            // Karta v balíčku svítí zpod okraje barvou suroviny, nová zlatě (jako hratelné karty v ruce)
            .then(when {
                isNew     -> Modifier.cardGlow(CardLight.Playable)
                count > 0 -> Modifier.cardGlow(resColor(card.costType)) { 0.85f }
                else      -> Modifier
            })
            .clip(shape)
            .clickable { SoundManager.playMenuTap(); onDetail() }
            .then(drag),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.requiredSize(100.dp, 140.dp).graphicsLayer { scaleX = scale; scaleY = scale }) {
            CardPreview(card = card)
        }
        if (isLocked) {
            Box(
                Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Image(painterResource(R.drawable.lock_icon), contentDescription = null, modifier = Modifier.size(22.dp))
            }
        } else {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            ) {
                CopyDots(maxCopies = card.rarity.maxCopies, inDeck = count, usable = usable, rarityColor = rarityColor(card.rarity))
            }
        }
        if (isNew) NewBadge(Modifier.align(Alignment.BottomEnd).offset(x = (-4).dp, y = (-4).dp))
    }
}

/** Čtvercový filtr s ikonou; zapnutý žhne od rámu (stejně jako [CostChip]). */
@Composable
private fun IconChip(@DrawableRes iconRes: Int, active: Boolean, size: Dp = RAIL_CHIP, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { SoundManager.playMenuTap(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.fillMaxSize().filterChip(active))
        Image(
            painter            = painterResource(iconRes),
            contentDescription = null,
            modifier           = Modifier.size(size * 0.54f),
            contentScale       = ContentScale.Fit
        )
    }
}

// ─── Cost Chip ────────────────────────────────────────────────────────────────
@Composable
internal fun CostChip(
    label: String,
    active: Boolean,
    width: androidx.compose.ui.unit.Dp = 31.dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = width, height = width)
            .filterChip(active)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { SoundManager.playMenuTap(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        ForgedText(label, obsLabelStyle(11.sp, Color.Unspecified, 0.sp), if (active) ForgedEmberText else ForgedGold)
    }
}

// ─── Spodní lišta katalogu ────────────────────────────────────────────────────
/** Filtr podle ceny, hledání slova v názvu i textu karty, zámek (jen odemčené) a číslo strany. */
@Composable
private fun CatalogBottomBar(
    filterCost: Int?,
    onCostFilter: (Int) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    filterUnlocked: Boolean,
    onUnlocked: () -> Unit,
    page: Int,
    pageCount: Int
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(TOP_BAR_HEIGHT)
            .background(DbBarColor)
            .padding(start = BAR_INSET, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        FilterGroup(3.dp) {
            (0..7).forEach { cost ->
                CostChip(label = if (cost == 7) "7+" else "$cost", active = filterCost == cost, width = 27.dp) { onCostFilter(cost) }
            }
        }
        // Vlevo skupina cen, vpravo hledání + zámek + strana; volné místo je mezi nimi
        Spacer(Modifier.weight(1f))
        SearchField(searchQuery, onSearchChange)
        Spacer(Modifier.width(4.dp))
        Box(Modifier.bronzeStrip()) { IconChip(R.drawable.lock_icon, filterUnlocked, size = 27.dp, onClick = onUnlocked) }
        Text(
            "$page / $pageCount",
            color      = ObsTextMuted,
            fontSize   = 9.sp,
            textAlign  = TextAlign.End,
            modifier   = Modifier.width(38.dp)
        )
    }
}

/**
 * Hledání na bronzové desce jako filtry ([bronzeStrip]): lupa vlevo,
 * text uprostřed, křížek (cross_icon) vpravo uvnitř pole – pole tak při psaní nemění šířku.
 */
@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val active = query.isNotBlank()
    BasicTextField(
        value           = query,
        onValueChange   = onChange,
        singleLine      = true,
        textStyle       = TextStyle(color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold),
        cursorBrush     = SolidColor(Gold),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier        = Modifier.width(150.dp).height(27.dp),
        decorationBox   = { inner ->
            Row(
                Modifier
                    .fillMaxSize()
                    .bronzeStrip()
                    .padding(start = 9.dp, end = 7.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MagnifierIcon(BronzeText, Modifier.size(12.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (!active) {
                        Text(LocalStrings.current.dbSearchHint, color = BronzeText.copy(alpha = 0.75f), fontSize = 10.sp, maxLines = 1)
                    }
                    inner()
                }
                if (active) {
                    Image(
                        painterResource(R.drawable.cross_icon),
                        contentDescription = null,
                        modifier = Modifier
                            .size(13.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { SoundManager.playMenuTap(); onChange("") }
                    )
                }
            }
        }
    )
}

/** Lupa kreslená čarou – mezi ikonami hry žádná není. */
@Composable
private fun MagnifierIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.15f
        val r      = size.minDimension * 0.32f
        val c      = Offset(r + stroke / 2, r + stroke / 2)
        drawCircle(color, r, c, style = Stroke(stroke))
        val k = r * 0.7071f
        drawLine(color, Offset(c.x + k, c.y + k), Offset(size.width - stroke / 2, size.height - stroke / 2), stroke, StrokeCap.Round)
    }
}

// ─── Výběr balíčku ────────────────────────────────────────────────────────────
@Composable
internal fun DeckPickerOverlay(
    decks: List<Deck>,
    allCards: List<Card>,
    editingIdx: Int,
    activeIdx: Int,
    deckSize: Int = 30,
    /** true = jde vybrat jen úplný balíček (online lobby), ostatní jsou ztlumené. */
    onlyValid: Boolean = false,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
    /** Kód upravovaného balíčku (kopírovat / vložit); null = tlačítko se neukáže (online lobby). */
    onCode: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DialogTitle(s.dbPickDeck, fontSize = 22.sp)
            // Mřížka 3 × 2: obsidiánové dlaždice s bronzovým lemem. Každá ukáže ikonu převládající
            // suroviny, název, počet karet, pruh složení podle surovin a štítek „aktivní".
            decks.chunked(3).forEachIndexed { rowIdx, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEachIndexed { col, deck ->
                        val i = rowIdx * 3 + col
                        DeckSlotTile(
                            deck      = deck,
                            allCards  = allCards,
                            deckSize  = deckSize,
                            editing   = i == editingIdx,
                            active    = i == activeIdx,
                            enabled   = !onlyValid || deck.isValid,
                            onClick   = { SoundManager.playMenuTap(); onPick(i) }
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ObsButton(
                    text     = s.back2,
                    modifier = Modifier.width(110.dp).height(32.dp),
                    fontSize = 11.sp,
                    paddingH = 6.dp,
                    onClick  = onDismiss
                )
                if (onCode != null) ObsButton(
                    text     = s.dbCode,
                    modifier = Modifier.width(140.dp).height(32.dp),
                    fontSize = 11.sp,
                    paddingH = 6.dp,
                    onClick  = onCode
                )
            }
        }
    }
}

/** Kód balíčku: zkopírovat do schránky, nebo ze schránky vložit (před přepsáním se zeptá a řekne, co chybí). */
@Composable
private fun DeckCodeOverlay(
    deck: Deck,
    allCards: List<Card>,
    deckSize: Int,
    onImport: (Map<String, Int>, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val clipboard = remember { context.getSystemService(android.content.ClipboardManager::class.java) }
    var note by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<DeckCode.Import?>(null) }
    var pendingName by remember { mutableStateOf<String?>(null) }
    val name = deckTitle(deck.name)

    val imp = pending
    if (imp != null) {
        val shown = imp.missing.take(6).joinToString(", ") { (c, n) -> "${c.displayName} ×$n" } +
            if (imp.missing.size > 6) "…" else ""
        val lines = listOfNotNull(
            if (deck.totalCards > 0) s.dbCodeOverwrite.format(name) else s.dbCodeInto.format(name),
            pendingName?.takeIf { it != name }?.let { s.dbCodeName.format(it) },
            if (imp.missing.isNotEmpty()) s.dbCodeMissing.format(imp.missing.sumOf { it.second }, shown) else null,
            if (imp.unknown > 0) s.dbCodeUnknown.format(imp.unknown) else null
        )
        ChoiceOverlay(
            title     = s.dbCodePasteTitle,
            message   = lines.joinToString("\n"),
            onDismiss = onDismiss,
            choices   = listOf(
                Choice(s.cancel, onClick = onDismiss),
                Choice(s.dbPresetConfirmYes, primary = true) { onImport(imp.counts, pendingName); onDismiss() }
            )
        )
        return
    }
    val copy = Choice(s.dbCodeCopy) {
        note = if (deck.totalCards == 0) s.dbCodeEmpty else {
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText(name, "$name\n${DeckCode.encode(deck.cardCounts)}"))
            s.dbCodeCopied
        }
    }
    val paste = Choice(s.dbCodePaste, primary = true) {
        val text = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
        val wanted = text?.let(DeckCode::decode)
        when {
            wanted == null                  -> note = s.dbCodeInvalid
            wanted.values.sum() > deckSize  -> note = s.dbCodeTooBig.format(wanted.values.sum(), deckSize)
            else -> {
                val i = DeckCode.import(wanted, allCards) { CardCollectionManager.usableCopies(it) }
                pendingName = DeckCode.nameIn(text)
                if (i.counts.isEmpty()) note = s.dbCodeNothing else pending = i
            }
        }
    }
    ChoiceOverlay(
        title     = s.dbCode,
        message   = note ?: s.dbCodeMsg.format(name),
        onDismiss = onDismiss,
        choices   = listOf(Choice(s.back2, onClick = onDismiss), copy, paste)
    )
}


/** Dlaždice slotu balíčku ve výběru (obsidián, bronzový lem; upravovaný slot zlatě, aktivní štítek). */
@Composable
private fun DeckSlotTile(
    deck: Deck,
    allCards: List<Card>,
    deckSize: Int,
    editing: Boolean,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val s       = LocalStrings.current
    val empty   = deck.totalCards == 0
    val full    = deck.totalCards == deckSize
    val iconRes = remember(deck.cardCounts) { deckIconRes(deck, allCards) }
    // Počty karet podle suroviny (pořadí jako ResourceType) – pro pruh složení
    val split = remember(deck.cardCounts, allCards) {
        val byId = allCards.associateBy { it.id }
        ResourceType.entries.map { t ->
            t to deck.cardCounts.entries.sumOf { (id, n) -> if (byId[id]?.costType == t) n else 0 }
        }.filter { it.second > 0 }
    }
    // Upravovaný slot má kov rámu prohřátý žárem, aktivní lehce tyrkysový
    val light = when {
        editing -> ForgedWarm
        active  -> Color(0xFF0C3A36)
        else    -> null
    }
    Box(
        Modifier
            .size(width = 196.dp, height = 100.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(2.dp))
            // Textura obsidiánové desky (deck_slot_bg, ComfyUI) – prázdný slot ztmavený víc
            .paint(painterResource(R.drawable.deck_slot_bg), contentScale = ContentScale.Crop)
            .background(Color.Black.copy(alpha = if (empty) 0.45f else 0.2f))
            // Lesk obsidiánu přes celou horní část (dřív byl uvnitř odsazení → světlý obdélník)
            .drawBehind {
                drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.07f), 0.45f to Color.Transparent))
            }
            .forgedClaws(light)
            // nedostupný balíček klik spolkne, aby se překryv nezavřel
            .then(
                if (enabled) Modifier.clickable(onClick = onClick)
                else Modifier.clickable(remember { MutableInteractionSource() }, null) {}
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        if (active) {
            Text(
                s.dbActiveShort,
                color = TealLight, fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd)
            )
        }
        if (empty) {
            // Prázdný slot: tlumený název a velké „+“ uprostřed – pozvánka k sestavení
            Text(
                deckTitle(deck.name),
                color = TextMuted.copy(alpha = 0.7f), fontSize = 12.sp, lineHeight = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.TopStart)
            )
            if (enabled) Box(
                Modifier.align(Alignment.Center).padding(top = 8.dp).size(36.dp).forgedDisc(),
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = Color(0xFFC9A46A).copy(alpha = 0.8f), fontSize = 22.sp, lineHeight = 22.sp)
            }
            return@Box
        }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(34.dp).forgedDisc(),
                    contentAlignment = Alignment.Center
                ) {
                    Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(20.dp), contentScale = ContentScale.Fit)
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        deckTitle(deck.name),
                        color = TextPrimary, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 118.dp)
                    )
                    Text(
                        "${deck.totalCards} / $deckSize",
                        color = if (full) HpGreen else Gold.copy(alpha = 0.85f),
                        fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            // Počty karet podle surovin (ikona + číslo) – zaplní střed dlaždice užitečnou informací
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                split.forEach { (t, n) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Image(painterResource(resourceIconRes(t)), contentDescription = null, modifier = Modifier.size(13.dp))
                        Text("$n", color = resourceColor(t), fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            // Pruh složení: podíl surovin; nedoplněná část zůstane tmavá
            Row(
                Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.06f))
            ) {
                split.forEach { (t, n) ->
                    Box(Modifier.fillMaxHeight().weight(n.toFloat()).background(resourceColor(t)))
                }
                val rest = deckSize - deck.totalCards
                if (rest > 0) Spacer(Modifier.weight(rest.toFloat()))
            }
        }
    }
}

// ─── Dotaz s volbami ──────────────────────────────────────────────────────────
/** [primary] = hlavní akce (bronzové tlačítko); [color] = barva textu, null = výchozí (červená u nebezpečné volby). */
internal class Choice(val label: String, val color: Color? = null, val primary: Boolean = false, val onClick: () -> Unit)

/** Překryv s nadpisem, větou a řadou tlačítek (potvrzení šablony, odchod s rozdělaným balíčkem,
 *  hláška o neúplném balíčku před hrou – MainActivity). */
@Composable
internal fun ChoiceOverlay(title: String, message: String, onDismiss: () -> Unit, choices: List<Choice>) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        // Rám dialogu s nadpisem na desce (jako mulligan) – volně ležící text se bil s menu pod ním
        DialogPanel(
            modifier = Modifier.clickable(remember { MutableInteractionSource() }, null) {},
            horizontalPadding = 32.dp, bottomPadding = 24.dp, verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DialogTitle(title)
            Text(
                message,
                color = TextPrimary, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 380.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                choices.forEach { c ->
                    ObsButton(
                        text      = c.label,
                        modifier  = Modifier.width(140.dp).height(34.dp),
                        primary   = c.primary,
                        textColor = c.color,
                        fontSize  = 11.sp,
                        paddingH  = 6.dp,
                        onClick   = c.onClick
                    )
                }
            }
        }
    }
}

// ─── Šablony balíčků ──────────────────────────────────────────────────────────
@Composable
private fun PresetOverlay(presets: List<String>, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CampaignTitle(LocalStrings.current.dbTemplates, fontSize = 24.sp)
            presets.withIndex().chunked(5).forEach { row ->   // 21 šablon = 5 řad, na výšku se vejdou i na nízký telefon
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    row.forEach { (i, name) ->
                        ObsButton(
                            text     = deckTitle(name),
                            modifier = Modifier.width(124.dp).height(32.dp),
                            fontSize = 11.sp,
                            paddingH = 6.dp,
                            onClick  = { onPick(i) }
                        )
                    }
                }
            }
            ObsButton(
                text     = LocalStrings.current.back2,
                modifier = Modifier.width(110.dp).height(32.dp),
                fontSize = 11.sp,
                paddingH = 6.dp,
                onClick  = onDismiss
            )
        }
    }
}

// ─── Card Preview (texturovaný náhled pro deck builder) ──────────────────────
@Composable
fun CardPreview(card: Card) {
    val artResId = card.effectiveArtResId()
    val context = LocalContext.current
    val frameResId = remember(card.costType) {
        context.resources.getIdentifier(cardFrameName(card.costType), "drawable", context.packageName)
    }
    val goldFx = if (card.golden) rememberGoldenFx() else null
    Box(
        modifier = Modifier
            .size(width = 100.dp, height = 140.dp)
            .then(if (goldFx != null) Modifier.goldenGlow(goldFx) else Modifier)
            .clip(RoundedCornerShape(6.dp))
    ) {
        // Ilustrace – 90 dp pokryje průhlednou zónu frame včetně gradient přechodu
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(90.dp)
                .clipToBounds()
        ) {
            // Bitmapy z CardBitmapCache: zmenšené na velikost dlaždice a dekódované
            // mimo UI vlákno – painterResource je dekódoval zvětšené podle hustoty
            // displeje a synchronně, což při rychlém rolování sekalo.
            if (goldFx != null && card.artLayers != null) {
                GoldenLayeredArt(card, card.artLayers, goldFx)
            } else rememberCardBitmap(artResId, 100.dp, 90.dp)?.let { art ->
                Image(
                    bitmap = art,
                    contentDescription = null,
                    modifier = artModifier(card),
                    contentScale = ContentScale.Crop,
                    alignment = artAlignment(card)
                )
            }
        }
        // Rám
        if (frameResId != 0) {
            rememberCardBitmap(frameResId, 100.dp, 140.dp)?.let { frame ->
                Image(
                    bitmap = frame,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                        .then(if (goldFx != null) Modifier.goldenShine(goldFx) else Modifier),
                    contentScale = ContentScale.FillBounds
                )
            }
        }

        // Překryv rarity
        val rarityOverlayId = rarityOverlayResource(card.rarity)
        if (rarityOverlayId != 0) {
            rememberCardBitmap(rarityOverlayId, 100.dp, 140.dp)?.let { overlay ->
                Image(
                    bitmap = overlay,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
            }
        }
        // Cena
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 1.5.dp, y = 2.dp)
                .size(18.dp),
            contentAlignment = Alignment.Center
        ) {
            val costLabel = if (card.isXCost) "X" else "${card.cost}"
            val costStyle = TextStyle(
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            )
            // Černý obrys – 4 posunuté kopie (fillMaxWidth = glyf centrován v šíři boxu)
            Text(costLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(x = (-1).dp), style = costStyle)
            Text(costLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(x = 1.dp),  style = costStyle)
            Text(costLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(y = (-1).dp), style = costStyle)
            Text(costLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(y = 1.dp),  style = costStyle)
            // Bílá výplň
            Text(costLabel, color = Color.White, modifier = Modifier.fillMaxWidth(), style = costStyle)
        }
        CostTypeIcon(card.costType)
        // Název — zakřivený text sledující oblouk ribbonu
        ArcCardName(
            name         = card.displayName,
            modifier     = Modifier
                .align(Alignment.TopStart)
                .offset(y = 69.dp)
                .fillMaxWidth()
                .height(22.dp),
            fontSizeSp   = 8f,
            arcRadiusDp  = 350f,
            baselineFrac = 0.78f
        )
        // Popis
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = 92.dp)
                .fillMaxWidth()
                .height(38.dp)
                .clipToBounds()
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val descText = card.displayDescription
            val parsedDesc = remember(descText) { parseCardDesc(descText) }
            // Stejně jako karta v ruce (GameCardView): dlouhý popis se zmenší, aby se vešel celý
            androidx.compose.foundation.text.BasicText(
                parsedDesc,
                modifier = Modifier.fillMaxWidth().heightIn(max = 34.dp),
                autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 4.5.sp, maxFontSize = 7.sp, stepSize = 0.25.sp),
                overflow = TextOverflow.Ellipsis,
                style = LocalTextStyle.current.merge(
                    TextStyle(
                        color = Color(0xFFDDD0B0), fontSize = 7.sp, textAlign = TextAlign.Center,
                        lineHeight = androidx.compose.ui.unit.TextUnit(1.28f, androidx.compose.ui.unit.TextUnitType.Em),
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    )
                )
            )
        }
        // Typ
        if (card.type.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(y = 129.dp)
                    .fillMaxWidth()
                    .height(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    card.displayType.uppercase(), color = Color(0xFFD4B870),
                    fontSize = 6.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
                    textAlign = TextAlign.Center,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }
        // Zlatá karta – jiskry v oblasti ilustrace
        if (goldFx != null) {
            GoldenSparks(goldFx, Modifier.align(Alignment.TopStart).fillMaxWidth().height(90.dp))
        }
    }
}

// ─── Card Action Panel (pravá strana overlay) ────────────────────────────────
@Composable
private fun CardActionPanel(
    card       : Card,
    profile    : PlayerProfile?,
    onCraft    : () -> Unit,
    onDismantle: () -> Unit,
    onClose    : () -> Unit,
    // Ovládání balíčku přímo z rozkliku – ať se nemusí náhled zavírat
    deckCount  : Int,
    deckMax    : Int,
    canAddToDeck: Boolean,
    onAddToDeck : () -> Unit,
    onRemoveFromDeck: () -> Unit
) {
    val isBasic     = CardCollectionManager.isBasicCard(card)
    val allUnlocked = profile?.allCardsUnlocked ?: true
    // Read from the `profile` parameter (Compose state) so the panel reflects
    // changes immediately after crafting/dismantling without needing navigation.
    val realOwned   = when {
        allUnlocked || isBasic -> card.rarity.maxCopies
        else -> profile?.cardCollection?.getOrDefault(card.id, 0) ?: 0
    }
    val dust        = profile?.dust ?: 0
    val rc          = rarityColor(card.rarity)
    val costColor   = resColor(card.costType)

    val collectible = !isBasic && !allUnlocked

    // Pending počty – aplikují se až kliknutím na Hotovo.
    // Klik mimo panel (onClose bez Hotovo) je zahodí.
    // Craft a Dismantle jsou vzájemně výlučné: nastavení jednoho nuluje druhý.
    var pendingCraft     by remember { mutableStateOf(0) }
    var pendingDismantle by remember { mutableStateOf(0) }
    val hasPending = pendingCraft > 0 || pendingDismantle > 0

    // Kolik kopií lze ještě vyrobit (omezeno prachem i místem v kolekci)
    val maxCraft     = if (collectible) minOf(card.rarity.maxCopies - realOwned, if (card.rarity.craftCost > 0) dust / card.rarity.craftCost else 0) else 0
    val maxDismantle = if (collectible) realOwned else 0

    // Rám panel_obsidian (oblý hladký bronz, drahokamy nahoře a dole, obsidiánové sklo) má
    // pevnou velikost – stejně vysoký jako náhled karty vedle (353 dp) v poměru textury,
    // takže stojí jako pár a medailony se nedeformují. Obsah se při nedostatku místa roluje.
    Box(
        modifier = Modifier
            .size(width = 214.dp, height = 353.dp)
            .paint(rememberNativePainter(R.drawable.panel_obsidian), contentScale = ContentScale.FillBounds)
    ) {
        // Vnější sloupec: obsah (roluje se, když se nevejde) + tlačítko připnuté dole.
        // Tlačítko je mimo rolování, takže ho žádná změna obsahu neodsune z dohledu.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // uvnitř bronzového lemu; nahoře a dole místo pro medailony a oblé rohy
                .padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
        // Vše se musí vejít do pevné výšky rámu bez rolování (i sběratelská karta s prachem,
        // Vyrobit a Rozebrat) – proto úsporné mezery; rolování jen jako pojistka.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .run { val st = rememberScrollState(); scrollRail(st, 0.dp).verticalScroll(st) },
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // ── Název – Cinzel, zlatavý, na střed ────────────────────────────
            Text(
                card.displayName.uppercase(),
                style    = obsLabelStyle(14.sp, BronzeText, 0.8.sp).copy(lineHeight = 17.sp),
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // ── Rarita (drahokam z rámu karty) · cena · vlastněné kopie ──────
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
                RarityGem(card.rarity, 15.dp)
                Text(card.rarity.displayLabel, color = rc, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(5.dp))
                Image(painterResource(resourceIconRes(card.costType)), contentDescription = null, modifier = Modifier.size(14.dp))
                Text(
                    if (card.isXCost) "X" else "${card.cost}",
                    color = costColor, fontSize = 10.sp, fontWeight = FontWeight.Bold
                )
                if (collectible) {
                    Spacer(Modifier.width(5.dp))
                    Image(painterResource(R.drawable.card_icon), contentDescription = null, modifier = Modifier.size(13.dp))
                    Text(
                        "$realOwned/${card.rarity.maxCopies}",
                        color = if (realOwned >= card.rarity.maxCopies) HpGreen else TealLight,
                        fontSize = 10.sp, fontWeight = FontWeight.Bold
                    )
                }
            }

            PanelSeparator()

            // ── V balíčku ────────────────────────────────────────────────────
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    LocalStrings.current.dbInDeck.uppercase(),
                    style = obsLabelStyle(9.sp, ObsTextMuted, 1.sp)
                )
                DeckCountStepper(
                    count    = deckCount,
                    maxCount = deckMax,
                    canAdd   = canAddToDeck,
                    onAdd    = onAddToDeck,
                    onRemove = onRemoveFromDeck
                )
            }

            // Ladicí „Všechny karty odemčeny“: výroba i rozebrání jsou vypnuté (není co vyrobit
            // a rozebírat odemčené karty by bylo zadarmo) → místo nefunkčních destiček jen poznámka.
            if (!isBasic && !collectible) {
                PanelSeparator()
                Text(
                    LocalStrings.current.profileUnlockAll,
                    style    = obsLabelStyle(9.sp, ObsTextMuted, 0.5.sp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                )
            }
            if (collectible) {
                val dismantleAccent = Color(0xFFE57373)
                // Zůstatek prachu uprostřed oddělovače (bez vlastního řádku – šetří výšku).
                // Čekající výrobu / rozebrání ukazuje TADY jako „135 → 95", ne v novém řádku:
                // řádek navíc by po kliknutí na + posunul všechno pod sebou včetně Potvrdit.
                run {
                    val dustAfter = dust - pendingCraft * card.rarity.craftCost + pendingDismantle * card.rarity.dustValue
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                    ) {
                        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, Bronze.copy(alpha = 0.6f)))))
                        Spacer(Modifier.width(4.dp))
                        Image(painterResource(R.drawable.dust_icon), contentDescription = null, modifier = Modifier.size(12.dp))
                        Text("$dust", color = if (hasPending) TextMuted else DustColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        if (hasPending) {
                            Text("→", color = TextMuted, fontSize = 10.sp)
                            Text(
                                "$dustAfter",
                                color = if (pendingCraft > 0) DustColor else dismantleAccent,
                                fontSize = 10.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Bronze.copy(alpha = 0.6f), Color.Transparent))))
                    }
                }

                // ── Vyrobit ──────────────────────────────────────────────────
                ActionCounter(
                    label       = LocalStrings.current.dbCraft,
                    dustText    = "${card.rarity.craftCost}",
                    iconRes     = R.drawable.hammer_icon,
                    accent      = DustColor,
                    count       = pendingCraft,
                    maxCount    = maxCraft,
                    onDecrement = { pendingCraft-- },
                    onIncrement = { pendingCraft++; pendingDismantle = 0 }
                )
                // ── Rozebrat ──────────────────────────────────────────────────
                ActionCounter(
                    label       = LocalStrings.current.dbDisassemble,
                    dustText    = "+${card.rarity.dustValue}",
                    iconRes     = R.drawable.explode_icon,
                    accent      = dismantleAccent,
                    count       = pendingDismantle,
                    maxCount    = maxDismantle,
                    onDecrement = { pendingDismantle-- },
                    onIncrement = { pendingDismantle++; pendingCraft = 0 }
                )
            }
        }   // konec rolované části

            // ── Hotovo – aplikuje pending akci a zavře panel (připnuté dole) ──
            // Hlavní akce = žár
            ObsButton(
                text     = if (hasPending) LocalStrings.current.dbConfirm else LocalStrings.current.dbDone,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(34.dp),
                primary  = true,
                fontSize = 13.sp
            ) {
                repeat(pendingCraft) { onCraft() }
                repeat(pendingDismantle) { onDismantle() }
                onClose()
            }
        }
    }
}

private val DustColor = Color(0xFFB39DDB)

/**
 * Pozadí z bg_side_panels.png (336×704) pro panel libovolné výšky bez deformace rohů.
 *
 * FillBounds by obrázek 1 : 2,1 natáhl do tvaru panelu (např. 210×300 = 1 : 1,4) a kulaté
 * medailony v rozích by byly šišaté. Proto se kreslí po třech pásech v jednotném měřítku
 * podle šířky: horní a dolní pás s rohy a ornamenty v přesném poměru stran, natahuje se
 * jen střední pás – rovné bočnice.
 */
@Composable
internal fun Modifier.sidePanelBackground(): Modifier {
    val bmp = ImageBitmap.imageResource(R.drawable.bg_side_panels)
    return drawBehind {
        val scale  = size.width / bmp.width
        // Rohy s ornamenty zabírají horních a dolních ~112 px z výšky 704
        val capSrc = (bmp.height * 112f / 704f).roundToInt()
        val w      = size.width.roundToInt()
        val h      = size.height.roundToInt()
        val capDst = (capSrc * scale).roundToInt().coerceAtMost(h / 2)
        drawImage(bmp, IntOffset(0, 0), IntSize(bmp.width, capSrc),
                  IntOffset(0, 0), IntSize(w, capDst))
        drawImage(bmp, IntOffset(0, capSrc), IntSize(bmp.width, bmp.height - 2 * capSrc),
                  IntOffset(0, capDst), IntSize(w, (h - 2 * capDst).coerceAtLeast(0)))
        drawImage(bmp, IntOffset(0, bmp.height - capSrc), IntSize(bmp.width, capSrc),
                  IntOffset(0, h - capDst), IntSize(w, capDst))
    }
}

/** Název ve stylu názvu na kartě (ArcCardName): tučný bílý s černým obrysem, na střed. */
@Composable
private fun OutlinedTitle(text: String, modifier: Modifier = Modifier) {
    val base = TextStyle(
        fontSize = 17.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
    )
    val strokePx = with(LocalDensity.current) { 17.sp.toPx() * 0.28f }
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(
            text, maxLines = 2, modifier = Modifier.fillMaxWidth(),
            style = base.copy(
                color = Color.Black,
                drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = strokePx, join = androidx.compose.ui.graphics.StrokeJoin.Round
                )
            )
        )
        Text(text, maxLines = 2, modifier = Modifier.fillMaxWidth(), style = base.copy(color = Color.White))
    }
}

/**
 * Drahokam rarity – výřez z overlaye rámu karty (rarity_*.png, 800×1195, drahokam
 * nahoře uprostřed: x 355–445, y 4–94). Stejný postup jako CardCostBadge.
 */
@Composable
internal fun RarityGem(rarity: Rarity, size: Dp) {
    val context = LocalContext.current.applicationContext
    val resId = rarityOverlayResource(rarity)
    val gem = remember(resId) { rarityGemBitmap(context, resId) } ?: return
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        drawImage(gem, dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()))
    }
}

/** Oddělovač sekcí panelu – bronzová linka mizející do stran. */
@Composable
private fun PanelSeparator() = BronzeDivider(alpha = 0.6f)

// ─── Action Counter (−  N  + řádek pro craft/dismantle) ──────────────────────
/** Řádek na herním panelu: ikona akce, název, cena/zisk v prachu (ikona prachu) a [−] n [+]. */
@Composable
private fun ActionCounter(
    label      : String,
    dustText   : String,
    accent     : Color,
    count      : Int,
    maxCount   : Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    @DrawableRes iconRes: Int
) {
    val active    = count > 0
    val available = active || maxCount > 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (available) 1f else 0.55f)   // nedostupná akce (vše odemčeno, nic k výrobě) = celá ztlumená
            // tmavá destička, při volbě se prohřeje
            .forgedPlate(if (active) ForgedWarm else null)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Ikona akce v bronzovém medailonu
        Box(
            Modifier.size(22.dp).alpha(if (available) 1f else 0.5f).drawBehind {
                val r = size.minDimension / 2
                drawCircle(Color.Black.copy(alpha = 0.8f), r)
                drawCircle(Brush.verticalGradient(listOf(BronzeLight, BronzeDark)), r - 0.5f)
                drawCircle(Brush.verticalGradient(listOf(Color(0xFF2A2326), Color(0xFF0C0A0C))), r - 1.5.dp.toPx())
            },
            contentAlignment = Alignment.Center
        ) {
            // Ikony mají různé barvy (tmavé kladivo, barevný výbuch) – v medailonu jednotně bronzové
            Image(
                painterResource(iconRes), contentDescription = null, modifier = Modifier.size(13.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(BronzeLight)
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Text(
                label,
                style    = obsLabelStyle(9.sp, if (available) accent else ObsTextMuted, 0.2.sp).copy(textAlign = TextAlign.Start),
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Image(painterResource(R.drawable.dust_icon), contentDescription = null, modifier = Modifier.size(10.dp))
                Text(dustText, color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        CountBtn("−", enabled = count > 0, onClick = onDecrement)
        Text(
            "$count",
            color    = if (active) accent else TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 14.dp)
        )
        CountBtn("+", enabled = count < maxCount, onClick = onIncrement)
    }
}

/** Id karet, které efekt vloží do balíčku (náhled v deckbuilderu). */
private fun CardEffect.spawnIds(): List<String> = when (this) {
    is CardEffect.AddCardsToDeck    -> listOf(cardId)
    is CardEffect.AddCardsToHand    -> listOf(cardId)
    is CardEffect.AddToOpponentDeck -> listOf(cardId)
    is CardEffect.ConditionalEffect -> effect.spawnIds()
    is CardEffect.TrapOnDraw        -> effect.spawnIds()
    else                            -> emptyList()
}

// ─── Full Card Preview (zvětšený náhled) ──────────────────────────────────
@Composable
private fun FullCardPreview(card: Card) {
    val costColor    = resColor(card.costType)
    val rarityCol    = rarityColor(card.rarity)
    val artResId     = card.effectiveArtResId()
    val context      = LocalContext.current
    val frameResId   = remember(card.costType) {
        context.resources.getIdentifier(cardFrameName(card.costType), "drawable", context.packageName)
    }
    val rarityOverlayId = rarityOverlayResource(card.rarity)

    val goldFx = if (card.golden) rememberGoldenFx() else null
    // Karta 252×353 dp = 2.52× reálné karty (100×140 dp) — o 10 % menší než 2.8×
    Box(
        modifier = Modifier
            .size(width = 252.dp, height = 353.dp)
            .then(if (goldFx != null) Modifier.goldenGlow(goldFx, scale = 2.52f) else Modifier)
            .clip(RoundedCornerShape(14.dp))
            .background(BgCard)
    ) {
            // ── Texturovaná karta ────────────────────────────────────────────
            // Artwork box: 90dp × 2.52 = 227dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(227.dp)
                    .clipToBounds()
            ) {
                if (goldFx != null && card.artLayers != null) {
                    GoldenLayeredArt(card, card.artLayers, goldFx)
                } else Image(
                    painter = painterResource(artResId),
                    contentDescription = null,
                    modifier = artModifier(card),
                    contentScale = ContentScale.Crop,
                    alignment = artAlignment(card)
                )
            }

            // Rám
            if (frameResId != 0) {
                Image(
                    painter = painterResource(frameResId),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                        .then(if (goldFx != null) Modifier.goldenShine(goldFx) else Modifier),
                    contentScale = ContentScale.FillBounds
                )
            }

            // Překryv rarity
            if (rarityOverlayId != 0) {
                Image(
                    painter = painterResource(rarityOverlayId),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
            }

            // Cena — x = 2dp × 2.52 = 5dp, y = 2dp × 2.52 = 5dp
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 5.dp, y = 5.dp)
                    .size(45.dp),
                contentAlignment = Alignment.Center
            ) {
                val costStyle = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                val costLabel = if (card.isXCost) "X" else "${card.cost}"
                // Černý obrys – 4 posunuté kopie
                Text(costLabel, color = Color.Black, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, modifier = Modifier.offset(x = (-2).dp), style = costStyle)
                Text(costLabel, color = Color.Black, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, modifier = Modifier.offset(x = 2.dp), style = costStyle)
                Text(costLabel, color = Color.Black, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, modifier = Modifier.offset(y = (-2).dp), style = costStyle)
                Text(costLabel, color = Color.Black, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, modifier = Modifier.offset(y = 2.dp), style = costStyle)
                // Bílá výplň
                Text(costLabel, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center, style = costStyle)
            }

            CostTypeIcon(card.costType, k = 2.52f)

            // Název — zakřivený text (× 2.52 od malé karty)
            ArcCardName(
                name         = card.displayName,
                modifier     = Modifier
                    .fillMaxWidth()
                    .padding(top = 174.dp)
                    .height(55.dp),
                fontSizeSp   = 18f,
                arcRadiusDp  = 882f,   // 350 × 2.52
                baselineFrac = 0.78f
            )

            // Popis — y = 92dp × 2.52 = 232dp, výška = 38dp × 2.52 = 96dp, padding = 10dp × 2.52 = 25dp
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(top = 232.dp)
                    .height(96.dp)
                    .clipToBounds()
                    .padding(horizontal = 25.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    parseCardDesc(card.displayDescription),
                    color = Color(0xFFDDD0B0),
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 23.sp,
                    style = LocalTextStyle.current.merge(
                        TextStyle(
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both
                            )
                        )
                    )
                )
            }

            // Typ — y = 129dp × 2.521 = 325dp
            if (card.type.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(y = 325.dp)
                        .fillMaxWidth()
                        .height(30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        card.displayType.uppercase(), color = Color(0xFFD4B870),
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                        textAlign = TextAlign.Center,
                        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }

            // Zlatá karta – jiskry v oblasti ilustrace (227 dp = 90 dp × 2.52)
            if (goldFx != null) {
                GoldenSparks(goldFx, Modifier.align(Alignment.TopStart).fillMaxWidth().height(227.dp),
                    count = 14, scale = 2.2f)
            }

    }
}

// ─── Catalog Card Item ────────────────────────────────────────────────────────
@Composable
internal fun CatalogCardItem(
    card: Card,
    count: Int,
    usable: Int,
    isNew: Boolean,
    deckFull: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onPreview: () -> Unit
) {
    val hasAny    = count > 0
    val isLocked  = usable == 0 && !CardCollectionManager.isBasicCard(card)
    val costColor = resColor(card.costType)
    val rc        = rarityColor(card.rarity)

    // Klik → náhled karty; přidání do decku přes tlačítko [+] uvnitř dlaždice
    val itemModifier = Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(7.dp))
        .clickable { onPreview() }

        // ── Texturovaná karta ─────────────────────────────────────────────────
        Box(itemModifier) {
            Column(
                Modifier
                    .forgedPlate(if (isNew) ForgedWarm else if (hasAny) Color(costColor.red * 0.4f, costColor.green * 0.4f, costColor.blue * 0.4f) else null)
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CardPreview(card = card)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CountBtn("−", enabled = count > 0, onClick = onDecrement)
                    Spacer(Modifier.width(4.dp))
                    CopyDots(
                        maxCopies  = card.rarity.maxCopies,
                        inDeck     = count,
                        usable     = usable,
                        rarityColor = rc
                    )
                    Spacer(Modifier.width(4.dp))
                    CountBtn("+", enabled = count < usable && !deckFull, onClick = onIncrement)
                }
            }
            // Zámek overlay
            if (isLocked) {
                Box(
                    Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(painterResource(R.drawable.lock_icon), contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            // Badge "NOVÉ"
            if (isNew) {
                NewBadge(Modifier.align(Alignment.TopEnd).offset(x = (-3).dp, y = 3.dp))
            }
        }
}

// ─── Badge „NOVÉ" ─────────────────────────────────────────────────────────────
@Composable
private fun NewBadge(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "new_badge")
    val alpha by transition.animateFloat(
        initialValue  = 0.75f,
        targetValue   = 1.00f,
        animationSpec = infiniteRepeatable(
            animation  = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badgeAlpha"
    )
    Box(
        modifier
            .clip(RoundedCornerShape(3.dp))
            .background(Gold.copy(alpha = alpha))
            .padding(horizontal = 4.dp, vertical = 1.5.dp)
    ) {
        Text(
            LocalStrings.current.dbBadgeNew,
            color      = Color(0xFF1A1320),
            fontSize   = 6.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
    }
}

// ─── Copy Dots ────────────────────────────────────────────────────────────────
// Zobrazuje stav kopií karty:
//   ● rarity barva = v balíčku
//   ○ bílá 20%    = vlastněno, ale není v balíčku
//   ✕ červená     = chybí (nevlastněno) — jen když usable < maxCopies
@Composable
private fun CopyDots(
    maxCopies : Int,
    inDeck    : Int,
    usable    : Int,
    rarityColor: Color
) {
    val incomplete = usable < maxCopies
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(maxCopies) { i ->
            val color = when {
                i < inDeck  -> rarityColor.copy(alpha = 0.85f)
                i < usable  -> Color.White.copy(alpha = 0.20f)
                incomplete  -> Color(0xFFE57373).copy(alpha = 0.80f)
                else        -> Color.White.copy(alpha = 0.07f)
            }
            Box(
                Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color),
                contentAlignment = Alignment.Center
            ) {
                // Křížek pro nevlastněné sloty
                if (i >= usable && incomplete) {
                    Text(
                        "×",
                        color    = Color.White.copy(alpha = 0.75f),
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 6.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CountBtn(label: String, enabled: Boolean, onClick: () -> Unit) {
    // Vypnuté (nic nejde přidat / ubrat) je výrazně ztlumené
    ObsButton(text = label, modifier = Modifier.size(24.dp), enabled = enabled, fontSize = 13.sp, paddingH = 0.dp, onClick = onClick)
}

/**
 * Ovládání počtu kopií karty v balíčku: [−] n / max [+].
 *
 * Sdílí ho dlaždice v katalogu i rozklik karty (deck builder i roguelike
 * draft), aby se karta dala přidat i odtud a nebylo nutné náhled zavírat.
 */
@Composable
internal fun DeckCountStepper(
    count: Int,
    maxCount: Int,
    canAdd: Boolean,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier              = modifier,
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CountBtn("−", enabled = count > 0, onClick = onRemove)
        Text(
            "$count / $maxCount",
            color      = if (count > 0) TealLight else TextMuted,
            fontSize   = 11.sp,
            fontWeight = FontWeight.Bold
        )
        CountBtn("+", enabled = canAdd, onClick = onAdd)
    }
}

// ─── Deck Panel ───────────────────────────────────────────────────────────────
@Composable
private fun DeckPanel(
    deck: Deck,
    allCards: List<Card>,
    onRemove: (String) -> Unit,
    /** Přetahování a náhled karty; null = seznam jen k nahlédnutí. */
    drag: DeckDragState? = null,
    onDetail: ((Card) -> Unit)? = null,
    /** Naposledy přidaná karta a pořadí přidání. */
    added: Pair<String, Int>? = null,
    deckSize: Int = 30,
    complete: Boolean = deck.isValid,
    /** Roguelike rozpočet vzácností (utraceno, strop), jinak null. */
    budget: Pair<Int, Int>? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current

    val deckCards = remember(deck.cardCounts) {
        allCards
            .filter { (deck.cardCounts[it.id] ?: 0) > 0 }
            .sortedWith(compareBy({ it.costType.ordinal }, { it.cost }, { it.displayName }))
    }

    // Group by resource type (calculate outside LazyColumn scope)
    val groups = remember(deckCards) { deckCards.groupBy { it.costType } }

    Box(modifier) {
        Column(
            Modifier.fillMaxSize().padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
        // Seznam karet. Složení + mana křivka jsou jeho první položka – odjedou
        // se scrollem a seznam pak má celou výšku panelu.
        val listState = rememberLazyListState()
        val flash = remember { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(added) {
            val id = added?.first ?: return@LaunchedEffect
            // Pořadí v seznamu: složení, pak u každé suroviny nadpis a její karty
            var idx = 1; var found = false
            for (t in ResourceType.entries) {
                val g = groups[t] ?: continue
                val i = g.indexOfFirst { it.id == id }
                if (i >= 0) { idx += 1 + i; found = true; break }
                idx += 1 + g.size
            }
            if (!found) return@LaunchedEffect
            val info = listState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.index == idx }
            flash.snapTo(1f)
            if (item == null || item.offset < 0 || item.offset + item.size > info.viewportEndOffset)
                listState.animateScrollToItem(idx, -info.viewportSize.height / 2)
            flash.animateTo(0f, androidx.compose.animation.core.tween(700))
        }
        LazyColumn(
            Modifier.weight(1f).scrollRail(listState),
            state               = listState,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            item(key = "stats") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 3.dp, start = 2.dp, end = 2.dp)
                        .height(IntrinsicSize.Min)
                        .calmTray(0.3f)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DeckStats(deck, deckCards, Modifier.weight(1f), deckSize, complete, budget)
                    BronzeDividerVertical(alpha = 0.55f)
                    ManaCurveChart(deck, deckCards, Modifier.weight(1f))
                }
            }
            ResourceType.entries.forEach { type ->
                val cards = groups[type] ?: return@forEach
                item(key = "header_$type") {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Image(painterResource(resourceIconRes(type)), contentDescription = null, modifier = Modifier.size(12.dp))
                        val groupCount = cards.sumOf { deck.cardCounts[it.id] ?: 0 }
                        Text(
                            "${when (type) {
                                ResourceType.MAGIC  -> LocalStrings.current.resMagic
                                ResourceType.ATTACK -> LocalStrings.current.resAttack
                                ResourceType.STONES -> LocalStrings.current.resStone
                                ResourceType.CHAOS  -> LocalStrings.current.resChaos
                            }.uppercase()}  ($groupCount)",
                            style = obsLabelStyle(9.sp, BronzeText, 1.sp)
                        )
                        // Bronzová linka mizející doprava; barvu suroviny nese ikona a proužky řádků
                        Box(
                            Modifier.weight(1f).height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Bronze.copy(alpha = 0.55f), Color.Transparent)
                                    )
                                )
                        )
                    }
                }
                items(cards, key = { it.id }) { card ->
                    val count  = deck.cardCounts[card.id] ?: 0
                    val lifted = drag != null && drag.fromDeck && drag.card?.id == card.id   // jedna kopie je pod prstem
                    Box(
                        (if (drag != null) Modifier.deckDrag(drag, card, fromDeck = true, valid = true, onDrop = { onRemove(card.id) }) else Modifier)
                            .alpha(if (lifted && count == 1) .3f else 1f)
                            .drawWithContent {
                                drawContent()
                                if (added?.first == card.id && flash.value > 0f) drawRoundRect(
                                    CardLight.Playable.copy(alpha = .45f * flash.value), cornerRadius = CornerRadius(4.dp.toPx()))
                            }
                    ) {
                        DeckCardRow(card = card, count = if (lifted && count > 1) count - 1 else count,
                            onClick = onDetail?.let { { SoundManager.playMenuTap(); it(card) } })
                    }
                }
            }

            item(key = "bottom_pad") { Spacer(Modifier.height(4.dp)) }
        }

        }
    }
}

/**
 * Cenovka karty jako malý kruhový výřez ze skutečného rámu karty (card_frame_magic/
 * attack/stones/chaos.png) – stejná grafika jako "kolečko" na herní kartě (viz
 * GameCardView.kt CardViewTextured/CardPreview: cena je vždy jen text přes kruh
 * NAKRESLENÝ v rámu, ne samostatný flat kruh). Referenční geometrie: na kartě
 * 100×140dp sedí ten kruh na offsetu (1.5dp, 2dp) o velikosti 18dp – tady se
 * stejný poměr jen přeškáluje na [size], ať vizuálně sedí i mimo plnou kartu.
 */
@Composable
private fun CardCostBadge(card: Card, size: Dp = 20.dp) {
    val context = LocalContext.current
    val frameResId = remember(card.costType) {
        context.resources.getIdentifier(cardFrameName(card.costType), "drawable", context.packageName)
    }
    Box(modifier = Modifier.size(size).clip(CircleShape)) {
        if (frameResId != 0) {
            // Výřez odznaku z rámu (jen ten kousek, z cache): celý rám se dřív dekódoval
            // zvětšený v hlavním vlákně a otevření obrazovky kvůli tomu škubalo.
            val app = context.applicationContext
            val badge = remember(frameResId) { costBadgeBitmap(app, frameResId) }
            if (badge != null) Canvas(modifier = Modifier.matchParentSize()) {
                drawImage(badge, dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()))
            }
        }
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
            val costLabel = if (card.isXCost) "X" else "${card.effectiveCost}"
            val costStyle = TextStyle(
                fontSize        = (size.value / 18f * 9f).sp,
                fontWeight      = FontWeight.ExtraBold,
                textAlign       = TextAlign.Center,
                platformStyle   = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim      = LineHeightStyle.Trim.Both
                )
            )
            val outline = size / 18f
            // Černý obrys – 4 posunuté kopie (stejná technika jako na skutečné kartě)
            Text(costLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(x = -outline), style = costStyle)
            Text(costLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(x = outline),  style = costStyle)
            Text(costLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(y = -outline), style = costStyle)
            Text(costLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(y = outline),  style = costStyle)
            Text(costLabel, color = Color.White, modifier = Modifier.fillMaxWidth(), style = costStyle)
        }
    }
}

/** Barva řádku seznamu, do které mizí art. */
private val RowObsidian = Color(0xFF181311)

@Composable
internal fun DeckCardRow(card: Card, count: Int, onClick: (() -> Unit)?) {
    val costColor = resColor(card.costType)
    val artResId  = card.effectiveArtResId()

    Box(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF1C1614), Color(0xFF120E0D))))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        // ── Art peek: uprostřed vpravo, fade doleva ──────────────────────────
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 32.dp)
                .fillMaxHeight()
                .width(72.dp)
                .clipToBounds()
        ) {
            // Stejný klíč jako dlaždice katalogu (100×90 dp) → bitmapa se sdílí
            rememberCardBitmap(artResId, 100.dp, 90.dp)?.let { art -> Image(
                bitmap       = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                // alignment MUSÍ být taky – bez něj Compose ořízne na střed
                // bez ohledu na bias (stejná dvojice jako u velké ilustrace)
                alignment    = deckListAlignment(card),
                modifier     = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Výřez miniatury lze doladit nezávisle na kartě – viz deckListArt()
                        val (s, pivotX, pivotY) = deckListArt(card)
                        scaleX = s; scaleY = s
                        transformOrigin = TransformOrigin(pivotX, pivotY)
                    }
            ) }
            // Gradient: art mizí doleva
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.horizontalGradient(listOf(RowObsidian, Color.Transparent)))
            )
        }
        // Barva suroviny: tenký proužek u levého okraje
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 4.dp)
                .width(2.dp)
                .fillMaxHeight(0.6f)
                .clip(RoundedCornerShape(1.dp))
                .background(Brush.verticalGradient(listOf(costColor, costColor.copy(alpha = 0.45f))))
        )

        // ── Cost badge + název ────────────────────────────────────────────────
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = 9.dp, end = 4.dp),
            verticalAlignment    = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BronzeMedallion(if (card.isXCost) "X" else "${card.effectiveCost}", size = 19.dp)
            if (GameSettings.costIcons) Image(painterResource(resourceIconRes(card.costType)), contentDescription = null, modifier = Modifier.size(13.dp))
            Text(
                card.displayName,
                color    = ObsText,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // ── Count badge vpravo ────────────────────────────────────────────────
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 5.dp)
                .height(17.dp)
                .widthIn(min = 26.dp)
                .forgedField()
                .padding(horizontal = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "×$count",
                color      = BronzeText,
                fontSize   = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(
                    platformStyle   = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim      = LineHeightStyle.Trim.Both
                    )
                )
            )
        }
    }
}

/** Nadpis sekce statistik balíčku – stejný styl pro složení i mana křivku. */
@Composable
private fun StatsHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style    = obsLabelStyle(9.sp, BronzeText, 0.6.sp).copy(textAlign = TextAlign.Start),
        maxLines = 1,
        softWrap = false,
        modifier = modifier.shrinkToWidth()
    )
}

@Composable
private fun ManaCurveChart(deck: Deck, deckCards: List<Card>, modifier: Modifier = Modifier) {
    // Bucket cards by cost: 0,1,2,3,4,5,6,7+
    val buckets = (0..7).map { bucket ->
        deckCards.filter { card ->
            if (bucket < 7) card.effectiveCost == bucket else card.effectiveCost >= 7
        }.sumOf { deck.cardCounts[it.id] ?: 0 }
    }
    val maxCount = buckets.maxOrNull()?.coerceAtLeast(1) ?: 1
    // Rozpad sloupce podle suroviny: kolik karet dané ceny je magie / útok / kámen / chaos
    val byType = (0..7).map { bucket ->
        ResourceType.entries.map { type ->
            deckCards.filter { card ->
                card.costType == type &&
                    (if (bucket < 7) card.effectiveCost == bucket else card.effectiveCost >= 7)
            }.sumOf { deck.cardCounts[it.id] ?: 0 }
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        StatsHeader(LocalStrings.current.dbManaCurve)
        // Sloupce s počtem karet těsně nad každým. Číslo má pevnou výšku, sloupce se dělí
        // o zbytek váhami – výška sloupce se tak počítá bez popisku a nepřekrývá ho.
        Row(
            Modifier.fillMaxWidth().height(60.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val vein = forgedBitmap(R.drawable.kov_pruh)
            buckets.forEachIndexed { bucketIdx, count ->
                val fillFraction = if (count > 0) (count.toFloat() / maxCount).coerceAtLeast(0.06f) else 0f
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.weight((1f - fillFraction).coerceAtLeast(0.001f)))
                    Text(
                        if (count > 0) "$count" else "",
                        color    = ObsText,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 2.dp),
                        style    = TextStyle(
                            fontSize        = 9.sp,
                            fontWeight      = FontWeight.Bold,
                            lineHeight      = 10.sp,
                            platformStyle   = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim      = LineHeightStyle.Trim.Both
                            )
                        )
                    )
                    // Sloupec složený z úseků v barvách surovin (zdola magie, útok, kámen, chaos),
                    // mezi úseky tenká tmavá spára, nahoře jemný lesk – celek v černém obrysu.
                    if (count > 0) Canvas(
                        Modifier
                            .fillMaxWidth()
                            .weight(fillFraction)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .border(0.5.dp, Color.Black.copy(alpha = 0.7f), RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                    ) {
                        var bottom = size.height
                        val gapPx  = 1.dp.toPx()
                        ResourceType.entries.forEachIndexed { ti, type ->
                            val n = byType[bucketIdx][ti]
                            if (n == 0) return@forEachIndexed
                            val h   = size.height * n / count
                            val top = bottom - h
                            val c   = resColor(type)
                            drawVein(vein, c, Offset(0f, top), Size(size.width, h))
                            if (top > 0f) drawRect(Color.Black.copy(alpha = 0.75f), Offset(0f, top), Size(size.width, gapPx))
                            bottom = top
                        }
                        drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), endY = size.height * 0.5f))
                    }
                }
            }
        }
        // Osa X
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            (0..7).forEach { i ->
                Text(
                    if (i < 7) "$i" else "7+",
                    modifier   = Modifier.weight(1f),
                    color      = if (buckets[i] > 0) ObsText.copy(alpha = 0.85f) else ObsTextMuted.copy(alpha = 0.7f),
                    fontSize   = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign  = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DeckStats(
    deck: Deck, deckCards: List<Card>, modifier: Modifier = Modifier,
    deckSize: Int = 30, complete: Boolean = deck.isValid, budget: Pair<Int, Int>? = null
) {
    val byType = ResourceType.entries.associateWith { type ->
        deckCards.filter { it.costType == type }.sumOf { deck.cardCounts[it.id] ?: 0 }
    }
    val total = deck.totalCards.coerceAtLeast(1).toFloat()

    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        // Nadpis + počet karet: zelený = hotový balíček (30), červený = chybí nebo přebývá
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            StatsHeader(LocalStrings.current.dbComposition, Modifier.weight(1f, fill = false).padding(end = 6.dp))
            Text(
                "${deck.totalCards}/$deckSize",
                color      = if (complete) HpGreen else AttackRed,
                fontSize   = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines   = 1
            )
        }
        if (budget != null) {
            // Stejný řádek jako nadpis výše: popisek verzálkami, hodnota zeleně (vejde se)
            // nebo červeně (přes rozpočet). Text „Rozpočet: 12 / 20 bodů" se dělí u dvojtečky.
            val label = LocalStrings.current.rogueBudget.format(budget.first, budget.second).uppercase()
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                StatsHeader(label.substringBefore(':'), Modifier.weight(1f, fill = false).padding(end = 6.dp))
                Text(
                    label.substringAfter(':', label).trim(),
                    color      = if (budget.first > budget.second) AttackRed else HpGreen,
                    fontSize   = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines   = 1
                )
            }
        }
        // 2×2: ikona + velké číslo, pod tím proužek = podíl na balíčku
        ResourceType.entries.chunked(2).forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { type ->
                    val count = byType[type] ?: 0
                    val color = resColor(type)
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Image(
                                painterResource(resourceIconRes(type)),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                "$count",
                                color      = if (count > 0) ObsText else ObsTextMuted,
                                fontSize   = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // Tmavá drážka, výplň v barvě suroviny
                        Box(
                            Modifier.fillMaxWidth().height(5.dp)
                                .forgedGauge(color) { count / total }
                        )
                    }
                }
            }
        }
    }
}
