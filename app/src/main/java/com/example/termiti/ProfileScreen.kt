package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PrGold   = Color(0xFFD4A843)
private val PrMuted  = Color(0xFFA89A86)
private val PrGems   = Color(0xFF7EC8E3)
private val PrGreen  = Color(0xFF3DBFAD)
private val PrDust   = Color(0xFFB39DDB)
private val PrDebug  = Color(0xFFCC6655)

/** Hráčské ikony; zámky a ceny v LOOK_LOCKS. */
internal val AVATARS = (listOf(19, 1, 7) + (1..61)).distinct().map { "player_icon_$it" }

private val ENEMY_AVATARS = listOf("enemy_icon_1", "enemy_icon_2", "enemy_icon_3")

/** Vrátí náhodnou enemy ikonu pro AI oponenta (bez kampáňového avataru). */
fun randomEnemyAvatar(): String = ENEMY_AVATARS.random()

/** Vrátí drawable resource ID pro ikonky hráče i oponentů, null pro emoji avatary. */
fun avatarResId(avatar: String): Int? = when (avatar) {
    "player_icon_1"  -> R.drawable.player_icon_1
    "player_icon_2"  -> R.drawable.player_icon_2
    "player_icon_3"  -> R.drawable.player_icon_3
    "player_icon_4"  -> R.drawable.player_icon_4
    "player_icon_5"  -> R.drawable.player_icon_5
    "player_icon_6"  -> R.drawable.player_icon_6
    "player_icon_7"  -> R.drawable.player_icon_7
    "player_icon_8"  -> R.drawable.player_icon_8
    "player_icon_9"  -> R.drawable.player_icon_9
    "player_icon_10" -> R.drawable.player_icon_10
    "player_icon_11" -> R.drawable.player_icon_11
    "player_icon_12" -> R.drawable.player_icon_12
    "player_icon_13" -> R.drawable.player_icon_13
    "player_icon_14" -> R.drawable.player_icon_14
    "player_icon_15" -> R.drawable.player_icon_15
    "player_icon_16" -> R.drawable.player_icon_16
    "player_icon_17" -> R.drawable.player_icon_17
    "player_icon_18" -> R.drawable.player_icon_18
    "player_icon_19" -> R.drawable.player_icon_19
    "player_icon_20" -> R.drawable.player_icon_20
    "player_icon_21" -> R.drawable.player_icon_21
    "player_icon_22" -> R.drawable.player_icon_22
    "player_icon_23" -> R.drawable.player_icon_23
    "player_icon_24" -> R.drawable.player_icon_24
    "player_icon_25" -> R.drawable.player_icon_25
    "player_icon_26" -> R.drawable.player_icon_26
    "player_icon_27" -> R.drawable.player_icon_27
    "player_icon_28" -> R.drawable.player_icon_28
    "player_icon_29" -> R.drawable.player_icon_29
    "player_icon_30" -> R.drawable.player_icon_30
    "player_icon_31" -> R.drawable.player_icon_31
    "player_icon_32" -> R.drawable.player_icon_32
    "player_icon_33" -> R.drawable.player_icon_33
    "player_icon_34" -> R.drawable.player_icon_34
    "player_icon_35" -> R.drawable.player_icon_35
    "player_icon_36" -> R.drawable.player_icon_36
    "player_icon_37" -> R.drawable.player_icon_37
    "player_icon_38" -> R.drawable.player_icon_38
    "player_icon_39" -> R.drawable.player_icon_39
    "player_icon_40" -> R.drawable.player_icon_40
    "player_icon_41" -> R.drawable.player_icon_41
    "player_icon_42" -> R.drawable.player_icon_42
    "player_icon_43" -> R.drawable.player_icon_43
    "player_icon_44" -> R.drawable.player_icon_44
    "player_icon_45" -> R.drawable.player_icon_45
    "player_icon_46" -> R.drawable.player_icon_46
    "player_icon_47" -> R.drawable.player_icon_47
    "player_icon_48" -> R.drawable.player_icon_48
    "player_icon_49" -> R.drawable.player_icon_49
    "player_icon_50" -> R.drawable.player_icon_50
    "player_icon_51" -> R.drawable.player_icon_51
    "player_icon_52" -> R.drawable.player_icon_52
    "player_icon_53" -> R.drawable.player_icon_53
    "player_icon_54" -> R.drawable.player_icon_54
    "player_icon_55" -> R.drawable.player_icon_55
    "player_icon_56" -> R.drawable.player_icon_56
    "player_icon_57" -> R.drawable.player_icon_57
    "player_icon_58" -> R.drawable.player_icon_58
    "player_icon_59" -> R.drawable.player_icon_59
    "player_icon_60" -> R.drawable.player_icon_60
    "player_icon_61" -> R.drawable.player_icon_61
    "enemy_icon_1"   -> R.drawable.enemy_icon_1
    "enemy_icon_2"   -> R.drawable.enemy_icon_2
    "enemy_icon_3"   -> R.drawable.enemy_icon_3
    "hammer_icon"    -> R.drawable.hammer_icon
    "goblin_kral_profil" -> R.drawable.goblin_kral_profil
    // portréty soupeřů kampaně (goblin_*, hory_*, bazina_*, citadela_*, draci_*)
    else             -> avatarDrawableRes(avatar)
}

/**
 * Zobrazí avatar hráče jako Image (player_icon_*) nebo Text (emoji pro oponenty/AI).
 * Backward compatible — emoji avatary oponentů fungují beze změny.
 */
@Composable
fun AvatarDisplay(avatar: String, sizeDp: Float, modifier: Modifier = Modifier) {
    val resId = avatarResId(avatar)
    if (avatar in ANIMATED_AVATARS) {
        AnimatedAvatar(avatar, modifier.size(sizeDp.dp))
    } else if (resId != null) {
        Image(
            painter            = painterResource(resId),
            contentDescription = null,
            modifier           = modifier.size(sizeDp.dp),
            contentScale       = ContentScale.Crop
        )
    } else {
        Text(avatar, fontSize = (sizeDp * 0.65f).sp, modifier = modifier)
    }
}

// ── Obrazovka profilu ─────────────────────────────────────────────────────────
//
// Stejná scéna jako hlavní menu a obchod (menu_bg, pochodně, vlevo karta hráče,
// vpravo Zpět). Střední rám drží záložky:
//   PŘEHLED     – jméno, úroveň, XP, statistiky a denní úkoly
//   VÝZVY       – dlouhodobé cíle se statusovými vzhledy (Challenges.kt)
//   VZHLED      – ikona, hrad, hradby, rub karet (mřížka bez vodorovného scrollu)
//   SCHOPNOSTI  – pasivní schopnosti (koupě, zapnutí)
//   DEBUG       – testovací tlačítka

private enum class ProfileTab { OVERVIEW, QUESTS, CHALLENGES, LOOK, ABILITIES, DEBUG }
internal enum class LookTab { AVATAR, CASTLE, CARD_BACK, BANNER }

@Composable
fun ProfileScreen(onBack: () -> Unit, onStartTutorial: () -> Unit = {}) {
    // Systémové Zpět: zpět do menu
    androidx.activity.compose.BackHandler { onBack() }
    var profile by remember { mutableStateOf(PlayerProfileManager.profile) }
    var tab     by remember { mutableStateOf(if (QuestManager.quests.any { it.canClaim }) ProfileTab.QUESTS else ProfileTab.OVERVIEW) }
    var zoomedLook by remember { mutableStateOf<Pair<LookTab, String>?>(null) }   // vzhled zvětšený podržením
    var cutscenes by remember { mutableStateOf(false) }   // ladicí přehrávač přes celou obrazovku
    var renaming by remember { mutableStateOf(false) }
    val s = LocalStrings.current
    if (cutscenes) { CutsceneDebugScreen { cutscenes = false }; return }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val W = maxWidth
        val H = maxHeight

        MenuBackground()

        val p = profile
        if (p != null) {
            // Střední rám menu_bg je širší než sloupec tlačítek v menu – profil ho využije celý.
            val centerW  = minOf(W * 0.53f, H * 1.25f)

            Box(
                Modifier.fillMaxSize().padding(vertical = H * 0.02f),
                contentAlignment = Alignment.Center
            ) {
                // ── Střed – záložky a obsah ───────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(centerW)
                ) {
                    // Okno ve stylu dialogu jako Nastavení
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f).dialogFrame().padding(start = 28.dp, end = 28.dp, top = DialogTitleTop, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DialogTitle(s.profileTitle, Modifier.align(Alignment.CenterHorizontally))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProfileTab.entries.forEach { t ->
                                val selected = t == tab
                                val label = when (t) {
                                    ProfileTab.QUESTS     -> s.profileTabQuests
                                    ProfileTab.OVERVIEW   -> s.profileTabOverview
                                    ProfileTab.CHALLENGES -> s.profileTabChallenges
                                    ProfileTab.LOOK       -> s.profileTabLook
                                    ProfileTab.ABILITIES  -> s.profileTabAbilities
                                    ProfileTab.DEBUG      -> s.profileTabDebug
                                }.uppercase()
                                // Záložky jako desky v Nastavení: vybraná bronzová, ostatní obsidiánové
                                ObsButton(
                                    text = label,
                                    modifier  = Modifier.weight(label.length + 5f).height(30.dp),   // delší nápis širší záložka
                                    primary   = selected,
                                    textColor = if (t == ProfileTab.DEBUG && !selected) PrDebug else null,
                                    fontSize  = 11.sp,
                                    onClick   = { if (!selected) tab = t }
                                )
                            }
                        }
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            when (tab) {
                                ProfileTab.QUESTS    -> QuestTab { profile = PlayerProfileManager.profile }
                                ProfileTab.OVERVIEW  -> OverviewTab(p) { renaming = true }
                                ProfileTab.CHALLENGES -> ChallengeTab(p) { t, id -> zoomedLook = t to id }
                                ProfileTab.LOOK      -> LookTabContent(p, onZoom = { t, id -> zoomedLook = t to id }) { profile = it }
                                ProfileTab.ABILITIES -> AbilitiesTab(p) { profile = it }
                                ProfileTab.DEBUG     -> DebugTab(p, onStartTutorial, { cutscenes = true }) { profile = PlayerProfileManager.profile }
                            }
                        }
                    }
                }

            }
            MenuWallet(p, H)
        }
        MenuBack(H, onBack = onBack)
        zoomedLook?.let { (t, id) -> LookZoom(t, id) { zoomedLook = null } }
        if (renaming && p != null) RenameOverlay(
            title     = s.profileRename,
            name      = p.name,
            onSave    = { if (PlayerProfileManager.rename(it)) profile = PlayerProfileManager.profile; renaming = false },
            onDismiss = { renaming = false },
            maxLength = PlayerProfileManager.NAME_LENGTH.last,
            valid     = { it.trim().length in PlayerProfileManager.NAME_LENGTH }
        )
    }
}

/** Ikona, hrad s hradbou, rub nebo prapor přes celou obrazovku (podržení ve Vzhledu), jako zvětšená karta; klepnutí kamkoli zavře. */
@Composable
private fun LookZoom(tab: LookTab, id: String, onDismiss: () -> Unit) {
    androidx.activity.compose.BackHandler { onDismiss() }
    val grow = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, androidx.compose.animation.core.tween(220)) }
    Column(
        Modifier.fillMaxSize().graphicsLayer { alpha = grow.value }.background(Color.Black.copy(alpha = 0.86f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss).padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.weight(1f).graphicsLayer { val z = 0.8f + 0.2f * grow.value; scaleX = z; scaleY = z; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) },
            verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            LookArt(tab, id, Modifier.fillMaxHeight())
        }
        CampaignTitle(lookLabel(tab, id), fontSize = 20.sp)
    }
}

/** Název vzhledu. */
@Composable
internal fun lookLabel(tab: LookTab, id: String): String = when (tab) {
    LookTab.AVATAR    -> lookName(LocalStrings.current.lookNames, id)
    LookTab.CASTLE    -> castleSetLabel(id)
    LookTab.CARD_BACK -> cardBackLabel(id)
    LookTab.BANNER    -> bannerLabel(id)
}

/** Velký obrázek vzhledu; výšku určuje [height]. Hrad kreslí i hradbu vedle sebe (volat v řádku). */
@Composable
internal fun LookArt(tab: LookTab, id: String, height: Modifier) {
    when (tab) {
        LookTab.AVATAR -> BoxWithConstraints(height.aspectRatio(1f)) {
            AvatarDisplay(id, sizeDp = maxHeight.value, modifier = Modifier.clip(RoundedCornerShape(8.dp)))
        }
        LookTab.CASTLE -> {
            val set = castleSetOf(id)
            Image(painterResource(set.castleRes), contentDescription = null, modifier = height, contentScale = ContentScale.FillHeight)
            Image(painterResource(set.wallRes), contentDescription = null, modifier = Modifier.fillMaxHeight(0.5f), contentScale = ContentScale.FillHeight)
        }
        LookTab.CARD_BACK -> CardBackArt(cardBackSkinDrawable(id), height.aspectRatio(CARD_BACK_RATIO), wait = false)
        LookTab.BANNER    -> WavingBanner(bannerSkinDrawable(id), phase = 0f, height.aspectRatio(1f / 1.6f))
    }
}

// ── Sdílené stavební prvky ────────────────────────────────────────────────────

/** Panel s herní texturou jako podkladem – velikost určuje obsah / modifier, ne textura. */
@Composable
internal fun TexturedPanel(
    @DrawableRes textureRes: Int,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    /** Vybraná položka: kov rámečku prohřátý žárem. */
    selected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    // Zapuštěné pole v desce okna, rámeček má jen vybraná položka; textureRes zůstává kvůli volajícím
    Box(modifier, contentAlignment = contentAlignment) {
        Box(Modifier.matchParentSize().calmTray())
        content()
        if (selected) Box(Modifier.matchParentSize().forgedEdge(ForgedWarm))
    }
}

@Composable
private fun SectionHeader(title: String, trailing: String? = null, trailingColor: Color = PrMuted) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.Bottom
        ) {
            Text(title.uppercase(), style = obsLabelStyle(12.sp, BronzeText, letterSpacing = 2.sp).copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f)))
            if (trailing != null) Text(trailing, color = trailingColor, fontSize = 9.sp)
        }
        BronzeDivider(Modifier.fillMaxWidth(), alpha = 0.6f)
    }
}

@Composable
private fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    Box(modifier.height(height).forgedGauge(color) { fraction })
}

/** Jméno vždy na jednom řádku: dlouhé se zmenší tak, aby se vešlo do [width]. */
@Composable
private fun PlayerNameTitle(name: String, width: androidx.compose.ui.unit.Dp) {
    val full = 14.3f
    val natural = androidx.compose.ui.text.rememberTextMeasurer().measure(
        name.uppercase(), androidx.compose.ui.text.TextStyle(fontFamily = CinzelBold, fontWeight = FontWeight.Bold, fontSize = full.sp, letterSpacing = 1.sp), softWrap = false
    ).size.width
    val room = with(androidx.compose.ui.platform.LocalDensity.current) { (width - 3.dp).toPx() }
    val k = (room / natural).coerceAtMost(1f) * if (natural > room) 0.98f else 1f
    CampaignTitle(name, fontSize = (full * k).sp, letterSpacing = k.sp, softWrap = false)
}

// ── Záložka PŘEHLED ───────────────────────────────────────────────────────────

@Composable
private fun OverviewTab(profile: PlayerProfile, onRename: () -> Unit) {
    val s = LocalStrings.current
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Portrét, jméno, úroveň a XP
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AvatarDisplay(profile.avatar, sizeDp = 96f, modifier = Modifier.portraitFrame())
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        BoxWithConstraints(Modifier.weight(1f, fill = false)) { PlayerNameTitle(profile.name, maxWidth) }
                        RenamePencil(onRename)
                    }
                    if (profile.code > 0) Text("#${profile.code}", style = obsLabelStyle(12.sp, ObsTextMuted, letterSpacing = 1.sp).copy(shadow = shadow), maxLines = 1)
                    Text(s.profileLevel.format(profile.level).uppercase(), style = obsLabelStyle(12.sp, BronzeText, letterSpacing = 1.sp).copy(shadow = shadow), maxLines = 1)
                    Text("${profile.xp} / ${profile.xpNeeded()} XP", style = obsLabelStyle(11.sp, BronzeText, letterSpacing = 0.6.sp).copy(shadow = shadow), maxLines = 1)
                    ProgressBar(profile.xp.toFloat() / profile.xpNeeded(), Bronze, Modifier.fillMaxWidth(), height = 10.dp)
                }
            }
            Spacer(Modifier.height(8.dp))

            // Statistiky
            val wins    = profile.winsOffline + profile.winsOnline
            val winRate = if (profile.totalGames > 0) wins * 100 / profile.totalGames else 0
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatTile(R.drawable.trophy_icon, "$wins",                 s.profileWins,       Modifier.weight(1f))
                StatTile(R.drawable.utok_icon,   "${profile.winsOnline}", s.profileWinsOnline, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatTile(R.drawable.card_icon,   "${profile.totalGames}", s.profilePlayed,     Modifier.weight(1f))
                StatTile(R.drawable.star_icon,   "$winRate %",            s.profileWinRate,    Modifier.weight(1f))
            }
        }

        // Vybraný prapor přes celou výšku okna (obrázky praporů jsou 1:2)
        val banner = profile.bannerSkin.takeIf { it in BANNER_SKINS } ?: BANNER_SKINS.first()
        WavingBanner(bannerSkinDrawable(banner), phase = 0f, Modifier.fillMaxHeight().aspectRatio(0.5f, matchHeightConstraintsFirst = true), shadow = true)
    }
}

@Composable
internal fun StatTile(@DrawableRes iconRes: Int, value: String, label: String, modifier: Modifier = Modifier) {
    TexturedPanel(R.drawable.plain_button, modifier.height(50.dp)) {
        // Popisek na střed pod ikonou s číslem: vedle ikony by různě dlouhé popisky posouvaly každou dlaždici jinam
        Column(Modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(20.dp), contentScale = ContentScale.Fit)
                Text(value, style = obsLabelStyle(16.sp, ObsText), maxLines = 1)
            }
            Text(label.uppercase(), style = obsLabelStyle(7.5.sp, ObsTextMuted, letterSpacing = 0.6.sp), maxLines = 1)
        }
    }
}

// ── Záložka VZHLED ────────────────────────────────────────────────────────────

internal val CARD_BACK_SKINS = listOf(
    "card_back_frame", "card_back_frame_2", "card_back_frame_3",
    "card_back_frame_4", "card_back_frame_5", "card_back_frame_6", "card_back_frame_7", "card_back_frame_8",
    "card_back_goblin", "card_back_baziny", "card_back_trpaslik", "card_back_citadela", "card_back_drak", "card_back_gehenna",
    "card_back_mag", "card_back_kosti", "card_back_havran", "card_back_ruze", "card_back_kraken",
    "card_back_slunce", "card_back_hodiny", "card_back_fenix", "card_back_sever", "card_back_had",
    "card_back_mesic", "card_back_draci_oko", "card_back_krystal", "card_back_strom", "card_back_maska", "card_back_duch", "card_back_brana", "card_back_drak_vejce", "card_back_lucerna", "card_back_mura",
    "card_back_srdce", "card_back_pecet", "card_back_koruna", "card_back_kosa", "card_back_kostky"
)

/** Poměr stran obrázku rubu (512 × 832); jiný by ho roztáhl. */
internal const val CARD_BACK_RATIO = 512f / 832f

/** Kolik dlaždic se vejde na řádek mřížky vzhledu. */
private const val LOOK_COLUMNS = 5
/** Sety hradů: hrad a hradba vedle sebe potřebují širší dlaždici. */
private const val SET_COLUMNS = 4

@Composable
private fun LookTabContent(profile: PlayerProfile, onZoom: (LookTab, String) -> Unit, onChanged: (PlayerProfile) -> Unit) {
    var look by remember { mutableStateOf(LookTab.AVATAR) }
    var locked by remember { mutableStateOf<Pair<LookTab, String>?>(null) }   // otevřené okno zamčeného vzhledu
    val s = LocalStrings.current

    fun save(updated: PlayerProfile) {
        PlayerProfileManager.save(updated)
        onChanged(updated)
    }
    /** Nasadí vzhled, nebo u zamčeného ukáže, jak ho získat. */
    fun pick(t: LookTab, id: String, p: PlayerProfile = profile) {
        if (!lookOwned(id, p)) { locked = t to id; return }
        save(when (t) {
            LookTab.AVATAR    -> p.copy(avatar = id)
            LookTab.CASTLE    -> p.copy(castleSkin = id, wallSkin = castleSetOf(id).wall)
            LookTab.CARD_BACK -> p.copy(cardBackSkin = id)
            LookTab.BANNER    -> p.copy(bannerSkin = id)
        })
    }
    // Odemčené napřed; pořadí se mění až při příštím otevření, ať koupený vzhled neuskočí pod prstem
    val avatars = remember { AVATARS.sortedBy { !lookOwned(it, profile) } }
    val castles = remember { CASTLE_SETS.map { it.castle }.sortedBy { !lookOwned(it, profile) } }
    val backs   = remember { CARD_BACK_SKINS.sortedBy { !lookOwned(it, profile) } }
    val banners = remember { BANNER_SKINS.sortedBy { !lookOwned(it, profile) } }

    locked?.let { (t, id) ->
        LookLockDialog(t, id, lookLabel(t, id), profile, onDismiss = { locked = null }) {
            if (PlayerProfileManager.buyLook(id)) pick(t, id, PlayerProfileManager.profile!!)
            locked = null
        }
    }

    // Druhy vzhledu stojí svisle vlevo a ukazují, co má hráč právě nasazené – vodorovné záložky
    // pod záložkami profilu splývaly v jedno dlouhé menu
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.width(78.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            LookTab.entries.forEach { t -> LookCategory(t, profile, t == look, Modifier.fillMaxWidth().weight(1f)) { look = t } }
        }
        BronzeDividerVertical(alpha = 0.7f)

        BoxWithConstraints(Modifier.fillMaxHeight().weight(1f)) {
            val gap   = 6.dp
            val setW  = (maxWidth - SCROLL_RAIL_RESERVE - gap * (SET_COLUMNS - 1)) / SET_COLUMNS
            val tileW = (maxWidth - SCROLL_RAIL_RESERVE - gap * (LOOK_COLUMNS - 1)) / LOOK_COLUMNS
            // Každý druh roluje zvlášť, jinak by se po přepnutí otevřel uprostřed
            val lookScroll = key(look) { rememberScrollState() }
            Column(
                modifier            = Modifier.fillMaxSize().scrollRail(lookScroll).verticalScroll(lookScroll),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (look) {
                    LookTab.AVATAR -> {
                        LookGrid(avatars, profile.avatar, tileW, tileW, gap,
                        locked = { !lookOwned(it, profile) }, onPick = { pick(look, it) }, onLong = { onZoom(look, it) }
                    ) { id -> AvatarDisplay(id, sizeDp = (tileW - 12.dp).value, modifier = Modifier.clip(RoundedCornerShape(4.dp))) }
                        SelectedLabel(lookLabel(look, profile.avatar))
                    }

                    LookTab.CASTLE -> {
                        // Hrad a hradba patří k sobě – vybírá se celý set
                        val set = playerCastleSet()
                        LookGrid(castles, set.castle, setW, setW * 1.02f, gap, columns = SET_COLUMNS,
                            locked = { !lookOwned(it, profile) }, onPick = { pick(look, it) },
                            onLong = { onZoom(look, it) }
                        ) { id -> CastleSetImage(castleSetOf(id)) }
                        SelectedLabel(castleSetLabel(set.castle))
                    }

                    LookTab.CARD_BACK -> {
                        LookGrid(backs, profile.cardBackSkin, tileW, tileW * 1.4f, gap,
                            locked = { !lookOwned(it, profile) }, onPick = { pick(look, it) }, onLong = { onZoom(look, it) }
                        ) { id ->
                            CardBackArt(cardBackSkinDrawable(id), Modifier.fillMaxHeight().padding(vertical = 6.dp).aspectRatio(CARD_BACK_RATIO, matchHeightConstraintsFirst = true), wait = false)
                        }
                        SelectedLabel(cardBackLabel(profile.cardBackSkin))
                    }

                    LookTab.BANNER -> {
                        val banner = profile.bannerSkin.takeIf { it in BANNER_SKINS } ?: BANNER_SKINS.first()
                        LookGrid(banners, banner, tileW, tileW * 1.6f, gap,
                            locked = { !lookOwned(it, profile) }, onPick = { pick(look, it) }, onLong = { onZoom(look, it) }
                        ) { id -> WavingBanner(bannerSkinDrawable(id), phase = (BANNER_SKINS.indexOf(id) * 1.7f) % 6f, Modifier.fillMaxSize().padding(7.dp)) }
                        SelectedLabel(bannerLabel(banner))
                    }
                }
            }
        }
    }
}

/** Druh vzhledu v levém sloupci: náhled toho, co má hráč nasazené, a název pod ním. */
@Composable
private fun LookCategory(t: LookTab, profile: PlayerProfile, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val s = LocalStrings.current
    TexturedPanel(
        R.drawable.plain_button_mini,
        modifier
            .then(if (selected) Modifier.forgedGlow(Color(0xFFFF7A28).copy(alpha = 0.5f), 6.dp) else Modifier)
            .clip(RoundedCornerShape(2.dp))
            .clickable(enabled = !selected) { SoundManager.playMenuTap(); onClick() },
        selected = selected
    ) {
        Column(
            Modifier.fillMaxSize().padding(vertical = 5.dp).alpha(if (selected) 1f else 0.72f),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when (t) {
                    LookTab.AVATAR    -> avatarResId(profile.avatar)?.let { SkinThumb(it) }
                    LookTab.CASTLE    -> SkinThumb(playerCastleSet().castleRes)
                    LookTab.CARD_BACK -> SkinThumb(cardBackSkinDrawable(profile.cardBackSkin))
                    LookTab.BANNER    -> SkinThumb(bannerSkinDrawable(profile.bannerSkin.takeIf { it in BANNER_SKINS } ?: BANNER_SKINS.first()))
                }
            }
            Text(
                when (t) {
                    LookTab.AVATAR    -> s.profileLookAvatar
                    LookTab.CASTLE    -> s.profileLookCastle
                    LookTab.CARD_BACK -> s.profileLookCardBack
                    LookTab.BANNER    -> s.profileLookBanner
                }.uppercase(),
                style = obsLabelStyle(10.sp, if (selected) BronzeText else PrMuted), maxLines = 1
            )
        }
    }
}

@Composable
private fun SkinThumb(@DrawableRes resId: Int) =
    Image(painterResource(resId), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)

/** Mřížka dlaždic vzhledu: [LOOK_COLUMNS] na řádek, neúplný řádek na střed. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun LookGrid(
    ids: List<String>,
    current: String,
    tileW: Dp,
    tileH: Dp,
    gap: Dp,
    columns: Int = LOOK_COLUMNS,
    locked: (String) -> Boolean,
    onPick: (String) -> Unit,
    /** Podržení dlaždice (i té vybrané). */
    onLong: (String) -> Unit,
    preview: @Composable BoxScope.(String) -> Unit
) {
    ids.chunked(columns).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            row.forEach { id ->
                val selected = id == current
                val shape    = RoundedCornerShape(2.dp)
                TexturedPanel(
                    R.drawable.plain_button_mini,
                    Modifier
                        .size(tileW, tileH)
                        .then(if (selected) Modifier.forgedGlow(Color(0xFFFF7A28).copy(alpha = 0.6f), 7.dp) else Modifier)
                        .clip(shape)
                        .combinedClickable(onLongClick = { onLong(id) }) { if (!selected) { SoundManager.playMenuTap(); onPick(id) } },
                    selected = selected
                ) {
                    preview(id)
                    // Zamčené ztmavené se zámkem jako karta, kterou hráč nemá – jen o něco míň, ať je vidět, oč jde
                    if (locked(id)) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.36f)), contentAlignment = Alignment.BottomEnd) {
                        Image(painterResource(R.drawable.lock_icon), contentDescription = null, modifier = Modifier.padding(4.dp).size(20.dp))
                    }
                    if (selected) Image(
                        painter            = painterResource(R.drawable.check_icon),
                        contentDescription = null,
                        modifier           = Modifier.align(Alignment.TopEnd).padding(4.dp).size(12.dp)
                    )
                }
            }
        }
    }
}

/** Náhled setu: hrad a vpravo dole jeho hradba, jako stojí na bojišti. */
@Composable
internal fun BoxScope.CastleSetImage(set: CastleSet) {
    Image(
        painter = painterResource(set.castleRes), contentDescription = null,
        modifier = Modifier.align(Alignment.BottomStart).fillMaxHeight().fillMaxWidth(0.72f).padding(start = 6.dp, top = 7.dp, bottom = 8.dp),
        contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter
    )
    Image(
        painter = painterResource(set.wallRes), contentDescription = null,
        modifier = Modifier.align(Alignment.BottomEnd).fillMaxHeight(0.46f).fillMaxWidth(0.34f).padding(end = 6.dp, bottom = 8.dp),
        contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter
    )
}

@Composable
private fun SelectedLabel(label: String) {
    Text(label.uppercase(), style = obsLabelStyle(11.sp, BronzeText, letterSpacing = 1.5.sp).copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f)))
}

@Composable
private fun bannerLabel(id: String): String {
    val s = LocalStrings.current
    return when (id) {
        "banner_red"    -> s.bannerRed
        "banner_green"  -> s.bannerGreen
        "banner_purple" -> s.bannerPurple
        "banner_black"  -> s.bannerBlack
        "banner_gold"   -> s.bannerGold
        "banner_white"  -> s.bannerWhite
        "banner_orange" -> s.bannerOrange
        "banner_wolf"   -> s.bannerWolf
        "banner_lion" -> s.bannerLion
        "banner_serpent" -> s.bannerSerpent
        "banner_sun" -> s.bannerSun
        "banner_raven" -> s.bannerRaven
        "banner_stag" -> s.bannerStag
        "banner_kraken" -> s.bannerKraken
        "banner_rose" -> s.bannerRose
        "banner_eye" -> s.bannerEye
        "banner_phoenix" -> s.bannerPhoenix
        "banner_skull" -> s.bannerSkull
        "banner_bear" -> s.bannerBear
        "banner_moon" -> s.bannerMoon
        "banner_griffin" -> s.bannerGriffin
        "banner_tower" -> s.bannerTower
        "banner_spider" -> s.bannerSpider
        "banner_storm" -> s.bannerStorm
        "banner_boar" -> s.bannerBoar
        "banner_hourglass" -> s.bannerHourglass
        "banner_frost" -> s.bannerFrost
        "banner_scorpion" -> s.bannerScorpion
        "banner_axes" -> s.bannerAxes
        "banner_sword" -> s.bannerSword
        "banner_bloodhand" -> s.bannerBloodhand
        "banner_executioner" -> s.bannerExecutioner
        "banner_chalice" -> s.bannerChalice
        "banner_swords" -> s.bannerSwords
        "banner_redsword" -> s.bannerRedsword
        "banner_deathhead" -> s.bannerDeathhead
        "banner_goblins" -> s.bannerGoblins
        "banner_swamp"   -> s.bannerSwamp
        "banner_dwarves" -> s.bannerDwarves
        "banner_citadel" -> s.bannerCitadel
        "banner_dragon"  -> s.bannerDragon
        "banner_gehenna" -> s.bannerGehenna
        else            -> lookName(s.lookNames, id).ifEmpty { s.bannerBlue }
    }
}

@Composable
private fun cardBackLabel(id: String): String {
    val s = LocalStrings.current
    return when (id) {
        "card_back_frame"    -> s.cardBackBasic
        "card_back_goblin"   -> s.cardBackGoblin
        "card_back_baziny"   -> s.cardBackSwamp
        "card_back_trpaslik" -> s.cardBackDwarf
        "card_back_citadela" -> s.cardBackCitadel
        "card_back_drak"     -> s.cardBackDragon
        "card_back_gehenna"  -> s.cardBackGehenna
        "card_back_mag"      -> s.cardBackMage
        "card_back_kosti"    -> s.cardBackBones
        "card_back_havran"   -> s.cardBackRaven
        "card_back_ruze"     -> s.cardBackRose
        "card_back_kraken"   -> s.cardBackKraken
        "card_back_slunce"   -> s.cardBackSun
        "card_back_hodiny"   -> s.cardBackHourglass
        "card_back_fenix"    -> s.cardBackPhoenix
        "card_back_sever"    -> s.cardBackShield
        "card_back_had"      -> s.cardBackSerpent
        "card_back_mesic" -> s.cardBackMoon
        "card_back_draci_oko" -> s.cardBackDragonEye
        "card_back_krystal" -> s.cardBackCrystal
        "card_back_strom" -> s.cardBackTree
        "card_back_maska" -> s.cardBackMask
        else                 -> lookName(s.lookNames, id)
    }
}

// ── Záložka SCHOPNOSTI ────────────────────────────────────────────────────────

@Composable
private fun AbilitiesTab(profile: PlayerProfile, onChanged: (PlayerProfile) -> Unit) {
    val s = LocalStrings.current
    val activeCount = profile.activeAbilities.size
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionHeader(
            s.profileSectionAbilities,
            trailing      = s.profileActiveCount.format(activeCount, PassiveAbility.MAX_ACTIVE),
            trailingColor = if (activeCount >= PassiveAbility.MAX_ACTIVE) PrGold else PrMuted
        )
        // Seznam je delší než panel → vpravo rolovací lišta, ať je vidět, že pokračuje dolů
        val scroll = rememberScrollState()
        Column(
            modifier            = Modifier.fillMaxWidth().weight(1f).scrollRail(scroll).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            PassiveAbility.entries.sortedBy { it.unlockLevel }.forEach { ability ->
                AbilityRow(ability, profile, onChanged)
            }
        }
    }
}

@Composable
private fun AbilityRow(ability: PassiveAbility, profile: PlayerProfile, onChanged: (PlayerProfile) -> Unit) {
    val isUnlocked = ability.id in profile.unlockedAbilities
    val isActive   = ability.id in profile.activeAbilities
    val canUnlock  = isUnlocked || profile.level >= ability.unlockLevel   // koupená zůstává i po posunu úrovní
    val slotsLeft  = profile.activeAbilities.size < PassiveAbility.MAX_ACTIVE
    val btn        = Modifier.width(72.dp).height(28.dp)

    TexturedPanel(
        R.drawable.plain_button_longer,
        Modifier.fillMaxWidth(),
        selected = isActive
    ) {
        Row(
            modifier              = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter            = painterResource(ability.iconRes),
                contentDescription = null,
                modifier           = Modifier.size(36.dp).alpha(if (canUnlock) 1f else 0.35f),
                contentScale       = ContentScale.Fit
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(ability.localizedTitle(), color = if (canUnlock) ObsText else ObsTextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(ability.localizedDescription(), color = ObsTextMuted, fontSize = 9.sp, lineHeight = 12.sp)
            }
            when {
                !canUnlock -> ObsButton(
                    text = "LV. ${ability.unlockLevel}", modifier = btn, enabled = false, fontSize = 10.sp, onClick = {}
                )
                !isUnlocked -> {
                    val canAfford = profile.gold >= ability.goldCost
                    ObsButton(
                        text = "${ability.goldCost}", iconRes = R.drawable.goldcoin_icon, modifier = btn,
                        enabled = canAfford, fontSize = 10.sp,
                        onClick = {
                            if (PlayerProfileManager.buyAbility(ability.id)) onChanged(PlayerProfileManager.profile!!)
                        }
                    )
                }
                isActive -> ObsButton(
                    text = LocalStrings.current.toggleOn, modifier = btn, primary = true, fontSize = 10.sp,
                    onClick = {
                        PlayerProfileManager.setActiveAbilities(profile.activeAbilities - ability.id)
                        onChanged(PlayerProfileManager.profile!!)
                    }
                )
                else -> ObsButton(
                    text = if (slotsLeft) LocalStrings.current.toggleOff else LocalStrings.current.slotFull, modifier = btn,
                    enabled = slotsLeft, fontSize = 10.sp,
                    onClick = {
                        PlayerProfileManager.setActiveAbilities(profile.activeAbilities + ability.id)
                        onChanged(PlayerProfileManager.profile!!)
                    }
                )
            }
        }
    }
}

// ── Záložka DEBUG ─────────────────────────────────────────────────────────────

@Composable
private fun DebugTab(profile: PlayerProfile, onStartTutorial: () -> Unit, onCutscenes: () -> Unit, onProfileChanged: () -> Unit) {
    val s = LocalStrings.current
    Column(
        modifier            = Modifier.fillMaxSize().run { val st = rememberScrollState(); scrollRail(st).verticalScroll(st) },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SectionHeader(s.profileTabDebug)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val btn = Modifier.weight(1f).height(30.dp)
            ObsButton("+500", btn, iconRes = R.drawable.goldcoin_icon, textColor = PrGold, fontSize = 10.sp, paddingH = 4.dp) {
                PlayerProfileManager.addRewards(xp = 0, gold = 500, gems = 0); onProfileChanged()
            }
            ObsButton("+50", btn, iconRes = R.drawable.diamond_icon, textColor = PrGems, fontSize = 10.sp, paddingH = 4.dp) {
                PlayerProfileManager.addRewards(xp = 0, gold = 0, gems = 50); onProfileChanged()
            }
            ObsButton("+500", btn, iconRes = R.drawable.dust_icon, textColor = PrDust, fontSize = 10.sp, paddingH = 4.dp) {
                PlayerProfileManager.save(profile.copy(dust = profile.dust + 500)); onProfileChanged()
            }
            ObsButton("+100 XP", btn, iconRes = R.drawable.star_icon, textColor = PrGreen, fontSize = 10.sp, paddingH = 4.dp) {
                PlayerProfileManager.addRewards(xp = 100, gold = 0, gems = 0); onProfileChanged()
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ObsButton(s.questDebugFinish, Modifier.weight(1f).height(30.dp), fontSize = 10.sp) { QuestManager.debugFinishAll() }
            ObsButton(s.questDebugNew,    Modifier.weight(1f).height(30.dp), fontSize = 10.sp) { QuestManager.debugNewDay() }
        }

        // Interaktivní tutoriál – zatím jen odsud (bitva proti prvnímu soupeři kampaně)
        ObsButton(
            text     = s.tutStart,
            modifier = Modifier.fillMaxWidth().height(32.dp),
            fontSize = 11.sp,
            onClick  = onStartTutorial
        )

        DebugToggleRow(s.profileUnlockAll, profile.allCardsUnlocked) {
            CardCollectionManager.setAllCardsUnlocked(!profile.allCardsUnlocked)
            onProfileChanged()
        }
        DebugToggleRow(s.profileUnlockLooks, profile.allLooksUnlocked) {
            PlayerProfileManager.save(profile.copy(allLooksUnlocked = !profile.allLooksUnlocked))
            PlayerProfileManager.dropLockedLooks()   // po vypnutí sundá, co hráč doopravdy nemá
            onProfileChanged()
        }
        // Odemkne všechny lokace i soupeře kampaně. Nemění postup (počitadla "X/10"
        // ani odměny) – jen obchází zámky, takže vypnutím se hráč vrátí přesně tam,
        // kde skutečně je.
        var campaignUnlocked by remember { mutableStateOf(CampaignManager.allUnlocked) }
        DebugToggleRow(s.profileUnlockCampaign, campaignUnlocked) {
            CampaignManager.setAllUnlocked(!campaignUnlocked)
            campaignUnlocked = CampaignManager.allUnlocked
        }
        ObsButton(s.campaignDebugScenes, Modifier.fillMaxWidth().height(32.dp), fontSize = 11.sp, onClick = onCutscenes)
        // Kampaň od začátku i se všemi scénami; maže až druhé klepnutí
        var forget by remember { mutableStateOf(0) }
        ObsButton(
            text     = when (forget) { 0 -> s.campaignDebugForget; 1 -> s.campaignDebugForgetSure; else -> s.campaignDebugForgetDone },
            modifier = Modifier.fillMaxWidth().height(32.dp),
            textColor = PrDebug,
            fontSize = 11.sp
        ) { if (forget == 1) CampaignManager.debugForget(); forget = if (forget == 1) 2 else 1 }
    }
}

@Composable
private fun DebugToggleRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    TexturedPanel(R.drawable.plain_button_longer, Modifier.fillMaxWidth()) {
        Row(
            modifier          = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = ObsText, fontSize = 10.sp, modifier = Modifier.weight(1f))
            ObsButton(
                text     = if (checked) LocalStrings.current.toggleOn else LocalStrings.current.toggleOff,
                modifier = Modifier.width(72.dp).height(28.dp),
                primary  = checked,
                fontSize = 10.sp,
                onClick  = onToggle
            )
        }
    }
}
