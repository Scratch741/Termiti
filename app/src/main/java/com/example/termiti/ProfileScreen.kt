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

/** Hráčské ikony — všechny odemčeny na levelu 1. */
private val AVATARS = listOf(
    "player_icon_1"  to 1,
    "player_icon_2"  to 1,
    "player_icon_3"  to 1,
    "player_icon_4"  to 1,
    "player_icon_5"  to 1,
    "player_icon_6"  to 1,
    "player_icon_7"  to 1,
    "player_icon_8"  to 1,
    "player_icon_9"  to 1,
    "player_icon_10" to 1,
    "player_icon_11" to 1,
    "player_icon_12" to 1,
    "player_icon_13" to 1,
    "player_icon_14" to 1,
    "player_icon_15" to 1,
    "player_icon_16" to 1,
    "player_icon_17" to 1,
    "player_icon_18" to 1,
    "player_icon_19" to 1,
    "player_icon_20" to 1,
    "player_icon_21" to 1,
    "player_icon_22" to 1,
    "player_icon_23" to 1,
    "player_icon_24" to 1,
    "player_icon_25" to 1,
    "player_icon_26" to 1,
    "player_icon_27" to 1,
    "player_icon_28" to 1,
    "player_icon_29" to 1,
    "player_icon_30" to 1,
    "player_icon_31" to 1,
    "player_icon_32" to 1,
    "player_icon_33" to 1,
    "player_icon_34" to 1,
    "player_icon_35" to 1,
    "player_icon_36" to 1,
    "player_icon_37" to 1,
    "player_icon_38" to 1,
    "player_icon_39" to 1,
    "player_icon_40" to 1,
    "player_icon_41" to 1,
    "player_icon_42" to 1,
    "player_icon_43" to 1,
    "player_icon_44" to 1,
    "player_icon_45" to 1,
    "player_icon_46" to 1,
    "player_icon_47" to 1,
    "player_icon_48" to 1,
    "player_icon_49" to 1,
    "player_icon_50" to 1,
    "player_icon_51" to 1,
    "player_icon_52" to 1,
    // bossové Gehenny
    "player_icon_53" to 1,
    "player_icon_54" to 1,
    "player_icon_55" to 1,
    "player_icon_56" to 1,
    "player_icon_57" to 1,
    "player_icon_58" to 1,
    "player_icon_59" to 1,
    "player_icon_60" to 1
)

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
//   VZHLED      – ikona, hrad, hradby, rub karet (mřížka bez vodorovného scrollu)
//   SCHOPNOSTI  – pasivní schopnosti (koupě, zapnutí)
//   DEBUG       – testovací tlačítka

private enum class ProfileTab { OVERVIEW, LOOK, ABILITIES, DEBUG }
private enum class LookTab { AVATAR, CASTLE, CARD_BACK, BANNER }

@Composable
fun ProfileScreen(onBack: () -> Unit, onStartTutorial: () -> Unit = {}) {
    // Systémové Zpět: zpět do menu
    androidx.activity.compose.BackHandler { onBack() }
    var profile by remember { mutableStateOf(PlayerProfileManager.profile) }
    var tab     by remember { mutableStateOf(ProfileTab.OVERVIEW) }
    var zoomedLook by remember { mutableStateOf<Pair<LookTab, String>?>(null) }   // vzhled zvětšený podržením
    val s = LocalStrings.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val W = maxWidth
        val H = maxHeight

        MenuBackground()

        // Pochodně – stejný výpočet jako v hlavním menu a obchodu
        val imgAR  = 1791f / 975f
        val dispAR = W.value / H.value.coerceAtLeast(1f)
        val imgDispW: Dp
        val imgDispH: Dp
        val cropX: Dp
        val cropY: Dp
        if (dispAR >= imgAR) {
            imgDispW = W; imgDispH = W / imgAR; cropX = 0.dp; cropY = (imgDispH - H) / 2f
        } else {
            imgDispW = H * imgAR; imgDispH = H; cropX = (imgDispW - W) / 2f; cropY = 0.dp
        }
        val torchSize = H * 0.15f
        TorchFlame(
            modifier = Modifier.align(Alignment.TopStart).offset(
                x = imgDispW * 0.112f - cropX - torchSize / 2,
                y = imgDispH * 0.17f  - cropY - torchSize * 0.80f
            ), size = torchSize, seed = 0f
        )
        TorchFlame(
            modifier = Modifier.align(Alignment.TopStart).offset(
                x = imgDispW * 0.898f - cropX - torchSize / 2,
                y = imgDispH * 0.17f  - cropY - torchSize * 0.80f
            ), size = torchSize, seed = 1.7f
        )

        val p = profile
        if (p != null) {
            // Střední rám menu_bg je širší než sloupec tlačítek v menu – profil ho využije celý.
            val centerW  = minOf(W * 0.53f, H * 1.25f)
            val iconSize = H * 0.12f
            // Širší střed zužuje boční sloupce → jejich obsah by ujel ke kraji. Posun ho
            // vrací na stejné místo (do výklenků pozadí) jako v menu a obchodu.
            val sideFix  = (centerW - minOf(W * 0.46f, H)) / 4

            Row(
                modifier          = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                                        .padding(vertical = H * 0.02f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // ── Levý sloupec – karta hráče (stejná jako v menu) ───────────
                Box(Modifier.fillMaxHeight().weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        modifier            = Modifier.offset(x = (-5).dp + sideFix, y = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(H * 0.025f)
                    ) {
                        ProfileInfo(p, H)
                    }
                }

                // ── Střed – záložky a obsah ───────────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(centerW)
                        .offset(x = 12.dp)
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
                                // Záložky jako desky v Nastavení: vybraná bronzová, ostatní obsidiánové
                                ObsButton(
                                    text = when (t) {
                                        ProfileTab.OVERVIEW  -> s.profileTabOverview
                                        ProfileTab.LOOK      -> s.profileTabLook
                                        ProfileTab.ABILITIES -> s.profileTabAbilities
                                        ProfileTab.DEBUG     -> s.profileTabDebug
                                    }.uppercase(),
                                    modifier  = Modifier.weight(1f).height(30.dp),
                                    primary   = selected,
                                    textColor = if (t == ProfileTab.DEBUG && !selected) PrDebug else null,
                                    fontSize  = 11.sp,
                                    onClick   = { if (!selected) tab = t }
                                )
                            }
                        }
                        Box(Modifier.fillMaxWidth().weight(1f)) {
                            when (tab) {
                                ProfileTab.OVERVIEW  -> OverviewTab(p) { profile = PlayerProfileManager.profile }
                                ProfileTab.LOOK      -> LookTabContent(p, onZoom = { t, id -> zoomedLook = t to id }) { profile = it }
                                ProfileTab.ABILITIES -> AbilitiesTab(p) { profile = it }
                                ProfileTab.DEBUG     -> DebugTab(p, onStartTutorial) { profile = PlayerProfileManager.profile }
                            }
                        }
                    }
                }

                // ── Pravý sloupec – Zpět na stejném místě jako v obchodu ──────
                Box(Modifier.fillMaxHeight().weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        modifier            = Modifier.offset(x = 25.dp - sideFix, y = 35.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(H * 0.005f)
                    ) {
                        Box(Modifier.graphicsLayer { alpha = 0f }) {
                            IconMenuButton(imageRes = R.drawable.button_3, label = s.shop, size = iconSize,
                        overlay = { MedallionLayer(R.drawable.menu_icon_chest_open, alpha = { 1f }) }, onClick = {})
                        }
                        Box(Modifier.graphicsLayer { alpha = 0f }) {
                            IconMenuButton(imageRes = R.drawable.button_5, label = s.settings, size = iconSize, onClick = {})
                        }
                        IconMenuButton(imageRes = R.drawable.button_6, label = s.back.removePrefix("← "), size = iconSize, onClick = { onBack() })
                    }
                }
            }
        }
        zoomedLook?.let { (t, id) -> LookZoom(t, id) { zoomedLook = null } }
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
            when (tab) {
                LookTab.AVATAR -> BoxWithConstraints(Modifier.fillMaxHeight().aspectRatio(1f)) {
                    AvatarDisplay(id, sizeDp = maxHeight.value, modifier = Modifier.clip(RoundedCornerShape(8.dp)))
                }
                LookTab.CASTLE -> {
                    val set = castleSetOf(id)
                    Image(painterResource(set.castleRes), contentDescription = null, modifier = Modifier.fillMaxHeight(), contentScale = ContentScale.FillHeight)
                    Image(painterResource(set.wallRes), contentDescription = null, modifier = Modifier.fillMaxHeight(0.5f), contentScale = ContentScale.FillHeight)
                }
                LookTab.CARD_BACK -> CardBackArt(cardBackSkinDrawable(id), Modifier.fillMaxHeight().aspectRatio(1f / 1.4f), wait = false)
                LookTab.BANNER    -> WavingBanner(bannerSkinDrawable(id), phase = 0f, Modifier.fillMaxHeight().aspectRatio(1f / 1.6f))
            }
        }
        when (tab) {
            LookTab.AVATAR    -> null
            LookTab.CASTLE    -> castleSetLabel(id)
            LookTab.CARD_BACK -> cardBackLabel(id)
            LookTab.BANNER    -> bannerLabel(id)
        }?.let { CampaignTitle(it, fontSize = 20.sp) }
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

// ── Záložka PŘEHLED ───────────────────────────────────────────────────────────

@Composable
private fun OverviewTab(profile: PlayerProfile, onProfileChanged: () -> Unit) {
    val s = LocalStrings.current
    Column(
        modifier            = Modifier.fillMaxSize().run { val st = rememberScrollState(); scrollRail(st).verticalScroll(st) },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Jméno, úroveň a XP
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.Bottom
        ) {
            CampaignTitle(profile.name, fontSize = 17.sp)
            Text(
                "${s.profileLevel.format(profile.level)}  ·  ${profile.xp} / ${profile.xpNeeded()} XP".uppercase(),
                style = obsLabelStyle(11.sp, BronzeText, letterSpacing = 1.sp).copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f))
            )
        }
        ProgressBar(profile.xp.toFloat() / profile.xpNeeded(), Bronze, Modifier.fillMaxWidth(), height = 8.dp)

        // Statistiky
        val wins    = profile.winsOffline + profile.winsOnline
        val winRate = if (profile.totalGames > 0) wins * 100 / profile.totalGames else 0
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatTile(R.drawable.trophy_icon, "$wins",                  s.profileWins,       Modifier.weight(1f))
            StatTile(R.drawable.utok_icon,   "${profile.winsOnline}",  s.profileWinsOnline, Modifier.weight(1f))
            StatTile(R.drawable.card_icon,   "${profile.totalGames}",  s.profilePlayed,     Modifier.weight(1f))
            StatTile(R.drawable.star_icon,   "$winRate %",             s.profileWinRate,    Modifier.weight(1f))
        }

        QuestSection(onProfileChanged)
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

// ── Denní úkoly ───────────────────────────────────────────────────────────────

@Composable
private fun QuestSection(onProfileChanged: () -> Unit) {
    var quests    by remember { mutableStateOf(QuestManager.quests) }
    val canReroll = QuestManager.canReroll()
    val s = LocalStrings.current

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionHeader(s.questsTitle, trailing = s.questsReset)

        val open = quests.filter { !it.claimed }
        if (open.isEmpty()) {
            Text(
                s.questsAllDone,
                color = PrMuted, fontSize = 10.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), textAlign = TextAlign.Center
            )
        }
        open.forEach { quest ->
            QuestRow(
                quest     = quest,
                canReroll = canReroll && !quest.completed,
                onClaim   = {
                    QuestManager.claimQuest(quest.id)
                    quests = QuestManager.quests
                    onProfileChanged()
                },
                onReroll  = {
                    QuestManager.reroll(quest.id)
                    quests = QuestManager.quests
                }
            )
        }
    }
}

@Composable
private fun QuestRow(quest: DailyQuest, canReroll: Boolean, onClaim: () -> Unit, onReroll: () -> Unit) {
    val accent = if (quest.completed) PrGreen else PrGold
    TexturedPanel(R.drawable.plain_button_longer, Modifier.fillMaxWidth()) {
        Row(
            modifier              = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(painterResource(quest.iconRes()), contentDescription = null, modifier = Modifier.size(22.dp), contentScale = ContentScale.Fit)

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(quest.label(), color = ObsText, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProgressBar(quest.progress.toFloat() / quest.target, accent, Modifier.weight(1f), height = 5.dp)
                    Text("${quest.progress.coerceAtMost(quest.target)} / ${quest.target}", style = obsLabelStyle(9.sp, ObsTextMuted))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (quest.rewardXp   > 0) Reward(R.drawable.star_icon,     "${quest.rewardXp} XP", Color(0xFF7EE8A2))
                if (quest.rewardGold > 0) Reward(R.drawable.goldcoin_icon, "${quest.rewardGold}",  PrGold)
                if (quest.rewardGems > 0) Reward(R.drawable.diamond_icon,  "${quest.rewardGems}",  PrGems)
            }

            when {
                quest.canClaim -> ObsButton(
                    text = LocalStrings.current.questClaim.uppercase(), modifier = Modifier.width(80.dp).height(28.dp),
                    primary = true, fontSize = 10.sp, onClick = onClaim
                )
                canReroll -> ObsButton(
                    text = "↺", modifier = Modifier.size(28.dp), fontSize = 17.sp, paddingH = 0.dp, onClick = onReroll
                )
            }
        }
    }
}

@Composable
private fun Reward(@DrawableRes iconRes: Int, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(11.dp))
        Text(text, style = obsLabelStyle(10.sp, color))
    }
}

// ── Záložka VZHLED ────────────────────────────────────────────────────────────

private val CARD_BACK_SKINS = listOf(
    "card_back_frame", "card_back_frame_2", "card_back_frame_3",
    "card_back_frame_4", "card_back_frame_5", "card_back_frame_6", "card_back_frame_7", "card_back_frame_8",
    "card_back_goblin", "card_back_baziny", "card_back_trpaslik", "card_back_citadela", "card_back_drak", "card_back_gehenna",
    "card_back_mag", "card_back_kosti", "card_back_havran", "card_back_ruze", "card_back_kraken",
    "card_back_slunce", "card_back_hodiny", "card_back_fenix", "card_back_sever", "card_back_had",
    "card_back_vlk", "card_back_mesic", "card_back_draci_oko", "card_back_krystal", "card_back_strom", "card_back_maska"
)

/**
 * Ruby určené jako odměna za poražení bosse lokace v kampani (rub → id lokace).
 * ZATÍM se nevynucuje – všechny ruby jsou odemčené všem. Až se zamknou, stačí v mřížce
 * vzhledu povolit jen ty, jejichž boss je poražen (CampaignManager), a přidat sem případné další.
 */
internal val CARD_BACK_BOSS_REWARDS = mapOf(
    "card_back_goblin"   to "loc_goblins",
    "card_back_baziny"   to "loc_swamp",
    "card_back_trpaslik" to "loc_dwarves",
    "card_back_citadela" to "loc_citadel",
    "card_back_drak"     to "loc_dragon",
    "card_back_gehenna"  to "loc_gehenna"
)

/** Kolik dlaždic se vejde na řádek mřížky vzhledu. */
private const val LOOK_COLUMNS = 5
/** Sety hradů: hrad a hradba vedle sebe potřebují širší dlaždici. */
private const val SET_COLUMNS = 4

@Composable
private fun LookTabContent(profile: PlayerProfile, onZoom: (LookTab, String) -> Unit, onChanged: (PlayerProfile) -> Unit) {
    var look by remember { mutableStateOf(LookTab.AVATAR) }
    val s = LocalStrings.current

    fun save(updated: PlayerProfile) {
        PlayerProfileManager.save(updated)
        onChanged(updated)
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
                    LookTab.AVATAR -> LookGrid(AVATARS.map { it.first }, profile.avatar, tileW, tileW, gap,
                        onPick = { save(profile.copy(avatar = it)) }, onLong = { onZoom(look, it) }
                    ) { id -> AvatarDisplay(id, sizeDp = (tileW - 12.dp).value, modifier = Modifier.clip(RoundedCornerShape(4.dp))) }

                    LookTab.CASTLE -> {
                        // Hrad a hradba patří k sobě – vybírá se celý set
                        val set = playerCastleSet()
                        LookGrid(CASTLE_SETS.map { it.castle }, set.castle, setW, setW * 1.02f, gap, columns = SET_COLUMNS,
                            onPick = { save(profile.copy(castleSkin = it, wallSkin = castleSetOf(it).wall)) },
                            onLong = { onZoom(look, it) }
                        ) { id -> CastleSetImage(castleSetOf(id)) }
                        SelectedLabel(castleSetLabel(set.castle))
                    }

                    LookTab.CARD_BACK -> {
                        LookGrid(CARD_BACK_SKINS, profile.cardBackSkin, tileW, tileW * 1.4f, gap,
                            onPick = { save(profile.copy(cardBackSkin = it)) }, onLong = { onZoom(look, it) }
                        ) { id ->
                            CardBackArt(cardBackSkinDrawable(id), Modifier.fillMaxSize().padding(7.dp), wait = false)
                        }
                        SelectedLabel(cardBackLabel(profile.cardBackSkin))
                    }

                    LookTab.BANNER -> {
                        val banner = profile.bannerSkin.takeIf { it in BANNER_SKINS } ?: BANNER_SKINS.first()
                        LookGrid(BANNER_SKINS, banner, tileW, tileW * 1.6f, gap,
                            onPick = { save(profile.copy(bannerSkin = it)) }, onLong = { onZoom(look, it) }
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
private fun BoxScope.CastleSetImage(set: CastleSet) {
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
        else            -> s.bannerBlue
    }
}

@Composable
private fun cardBackLabel(id: String): String {
    val s = LocalStrings.current
    return when (id) {
        "card_back_frame"    -> s.cardBackBasic
        "card_back_frame_2"  -> s.cardBackStyle2
        "card_back_frame_3"  -> s.cardBackStyle3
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
        "card_back_vlk" -> s.cardBackWolf
        "card_back_mesic" -> s.cardBackMoon
        "card_back_draci_oko" -> s.cardBackDragonEye
        "card_back_krystal" -> s.cardBackCrystal
        "card_back_strom" -> s.cardBackTree
        "card_back_maska" -> s.cardBackMask
        else                 -> s.cardBackStyle.format(id.substringAfterLast('_').toIntOrNull() ?: 0)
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
            PassiveAbility.entries.forEach { ability ->
                AbilityRow(ability, profile, onChanged)
            }
        }
    }
}

@Composable
private fun AbilityRow(ability: PassiveAbility, profile: PlayerProfile, onChanged: (PlayerProfile) -> Unit) {
    val isUnlocked = ability.id in profile.unlockedAbilities
    val isActive   = ability.id in profile.activeAbilities
    val canUnlock  = profile.level >= ability.unlockLevel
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
private fun DebugTab(profile: PlayerProfile, onStartTutorial: () -> Unit, onProfileChanged: () -> Unit) {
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
        // Odemkne všechny lokace i soupeře kampaně. Nemění postup (počitadla "X/10"
        // ani odměny) – jen obchází zámky, takže vypnutím se hráč vrátí přesně tam,
        // kde skutečně je.
        var campaignUnlocked by remember { mutableStateOf(CampaignManager.allUnlocked) }
        DebugToggleRow(s.profileUnlockCampaign, campaignUnlocked) {
            CampaignManager.setAllUnlocked(!campaignUnlocked)
            campaignUnlocked = CampaignManager.allUnlocked
        }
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
