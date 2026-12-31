package com.example.termiti

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ClGold  = Color(0xFFD4A843)
private val ClXp    = Color(0xFF7EE8A2)   // stejná zelená jako XP badge na obrazovce výsledku
private val ClGem   = Color(0xFF7EC8E3)

private const val ART_RATIO = 0.643f

@Composable
fun CampaignLocationScreen(
    location: CampaignLocation,
    onOpponentSelected: (CampaignOpponent) -> Unit,
    onBack: () -> Unit,
    onNextLocation: (CampaignLocation) -> Unit,
    onDebugWin: (CampaignOpponent) -> Unit
) {
    var intro by remember(location.id) { mutableStateOf<CampaignOpponent?>(null) }   // otevřený úvod s příběhem
    val strings = LocalStrings.current
    // Úvod lokace: poprvé sám, pak jen tlačítkem Příběh i s mezihrami, které už hráč zažil
    val arrival = LOCATION_INTROS[location.id]
    var arriving by remember(location.id) { mutableStateOf(arrival != null && !CampaignManager.isSeen("uv_${location.id}")) }
    var story by remember(location.id) { mutableStateOf(false) }
    if (arriving && arrival != null) {
        CampaignStoryScreen(arrival.title(), arrival.pages()) { CampaignManager.markSeen("uv_${location.id}"); arriving = false }
        return
    }
    // Mezihra, která po výhře nestihla proběhnout (hra zavřená na výsledku)
    var missed by remember(location.id) { mutableStateOf(location.opponents.filter { CampaignManager.isDefeated(it.id) }.firstNotNullOfOrNull { CampaignManager.pendingInterlude(it.id) }) }
    missed?.let { m ->
        key(m.id) { CampaignStoryScreen(m.title(), m.pages()) {
            CampaignManager.markSeen("mz_${m.id}")
            missed = location.opponents.filter { CampaignManager.isDefeated(it.id) }.firstNotNullOfOrNull { CampaignManager.pendingInterlude(it.id) }
        } }
        return
    }
    val chapters = storyChapters(location)
    if (story) {
        StoryReplay(chapters.map { it.title() to it.pages() }) { story = false }
        return
    }
    val nextLocation = CampaignManager.nextLocation(location)
    var traveling by remember(location.id) { mutableStateOf(false) }
    if (traveling && nextLocation != null) {
        LocationTravelScreen(location, nextLocation) { onNextLocation(nextLocation) }
        return
    }
    Box(modifier = Modifier.fillMaxSize()) {
        if (location.id == "loc_portal") PortalMap(location, nextLocation, onTravel = { traveling = true }) { if (it.storyBefore != null) intro = it else onOpponentSelected(it) }
        else LocationBackdrop(location.id)

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val H        = maxHeight
            if (location.id != "loc_portal") {
            val gap      = 10.dp
            val scale    = H * 0.62f / OPP_CARD_H
            val shown    = location.opponents
            val defeated = shown.count { CampaignManager.isDefeated(it.id) }
            val total    = shown.size

            // Posun řady na prvního neporaženého soupeře (a jednoho před ním),
            // ať po návratu z bitvy není nutné hledat, kde hráč skončil.
            val scrollState = rememberScrollState()
            val density     = LocalDensity.current
            val firstOpen   = shown.indexOfFirst { !CampaignManager.isDefeated(it.id) }
            LaunchedEffect(location.id) {
                if (firstOpen > 0) {
                    val step = with(density) { (OPP_CARD_W * scale + gap).toPx() }
                    scrollState.scrollTo(((firstOpen - 1) * step).toInt())
                }
            }

            DialogTitle(location.displayName, Modifier.align(Alignment.TopCenter).padding(top = H * 0.03f))
            Column(
                Modifier.fillMaxSize().padding(top = 52.dp + H * 0.03f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(Modifier.padding(horizontal = 40.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        location.displayDescription, style = campaignNote(12.sp, ObsText),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                    )
                    Text("$defeated / $total", style = campaignNote(12.sp, if (defeated == total) BronzeLight else BronzeText))
                    if (nextLocation != null) NextLocationButton(nextLocation, Modifier.padding(start = 14.dp).height(38.dp)) { traveling = true }
                }

                Row(
                    // padding UVNITŘ posuvné řady: horizontalScroll ořezává na šířku řady,
                    // záře krajních karet by jinak byla useknutá
                    modifier              = Modifier
                        .moreArrows(scrollState)
                        .horizontalScroll(scrollState)
                        .padding(horizontal = 40.dp, vertical = CARD_GLOW),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    shown.forEachIndexed { index, opponent ->
                        OpponentCard(
                            opponent   = opponent,
                            locationId = location.id,
                            order      = index + 1,
                            total      = total,
                            unlocked   = CampaignManager.isUnlocked(location, opponent),
                            defeated   = CampaignManager.isDefeated(opponent.id),
                            scale      = scale,
                            onClick    = {
                                SoundManager.playMenuTap()
                                if (opponent.storyBefore != null) intro = opponent else onOpponentSelected(opponent)
                            }
                        )
                    }
                }
            }
            }

            MenuBack(H, onBack = onBack)
            if (chapters.isNotEmpty()) ObsButton(
                strings.campaignStoryBtn, Modifier.align(Alignment.TopEnd).padding(end = 40.dp, top = H * 0.045f).width(96.dp).height(34.dp),
                fontSize = 12.sp
            ) { story = true }
        }
        intro?.let { o -> CampaignIntro(o, onFight = { intro = null; onOpponentSelected(o) }, onDismiss = { intro = null }, onDebugWin = { intro = null; onDebugWin(o) }) }
    }
}

/** Jiná dimenze má jako jediná lokace vlastní mapu: Shadowbeast čeká u portálu. Mapy ostatních lokací jsou odložené (design/mapa/lokace). */
@Composable
private fun PortalMap(location: CampaignLocation, nextLocation: CampaignLocation?, onTravel: () -> Unit, onPick: (CampaignOpponent) -> Unit) {
    val shown = location.opponents
    val step  = shown.indexOfFirst { !CampaignManager.isDefeated(it.id) }.let { if (it < 0) shown.size else it }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        FogMap(
            location.id, listOf(R.drawable.mapa_portal), PORTAL_MAP, step = step, allOpen = CampaignManager.allUnlocked, fog = false,
            points = shown.map {
                MapPoint(it.id, it.shortName, avatarDrawableRes(it.cardArt ?: it.avatar), top = true,
                    open = CampaignManager.isUnlocked(location, it), done = CampaignManager.isDefeated(it.id), boss = it.isBoss)
            },
            idle = { if (nextLocation != null) NextLocationButton(nextLocation, Modifier.align(Alignment.BottomEnd).padding(end = 48.dp, bottom = 24.dp).height(50.dp)) { onTravel() } }
        ) { i ->
            val o = shown[i]
            MapPanel(o.displayName, o.displayDescription, LocalStrings.current.campaignFight, onClick = {
                SoundManager.playMenuTap()
                onPick(o)
            }) {
                // Odměna je jen za první poražení; stejné pořadí a barvy jako na obrazovce výsledku
                if (CampaignManager.isRewarded(o.id)) Text(LocalStrings.current.campaignDefeated.uppercase(), style = obsLabelStyle(10.sp, BronzeText))
                else {
                    RewardChip(R.drawable.star_icon, "${o.rewardXp}", ClXp, big = true)
                    RewardChip(R.drawable.goldcoin_icon, "${o.rewardGold}", ClGold, big = true)
                    if (o.rewardGems > 0) RewardChip(R.drawable.diamond_icon, "${o.rewardGems}", ClGem, big = true)
                }
            }
        }
        MapHeader(location.displayName, "${shown.count { CampaignManager.isDefeated(it.id) }} / ${shown.size}", maxHeight)
    }
}

// Návrhová velikost karty soupeře – pozice uvnitř karty jsou spočítané pro ni;
// na obrazovce se karta celá zmenší/zvětší přes scale (stejně jako karta lokace).
private val OPP_CARD_H = 220.dp
private val OPP_CARD_W = OPP_CARD_H * 2 / 3
private val OPP_CORNER = 13.dp
/** Jak daleko za okraj karty sahá záře stavu soupeře. */
private val CARD_GLOW = 12.dp

private val GlowCleared    = Color(0xFF6FA85C)   // poražen
private val GlowInProgress = Color(0xFFE8A040)   // na řadě
private val GlowLocked     = Color(0xFFB23A2C)   // zatím nedosažitelný

@Composable
private fun OpponentCard(
    opponent  : CampaignOpponent,
    locationId: String,
    order     : Int,
    total     : Int,
    unlocked  : Boolean,
    defeated  : Boolean,
    scale     : Float,
    onClick   : () -> Unit
) {
    val cardH = OPP_CARD_H
    val artH  = (cardH.value * ART_RATIO).dp   // ~141 dp

    // Záře podle stavu: poražen / na řadě / zamčený. Kreslí se PŘED alpha,
    // aby ji ztmavení zamčené karty neztlumilo.
    // Poslední boss je do té doby jen hlas z balkonu: jméno a tvář by prozradily zvrat příběhu
    val veiled = !unlocked && opponent.id == CampaignData.FINAL_BOSS
    val glowColor = when {
        defeated -> GlowCleared
        unlocked -> GlowInProgress
        else     -> GlowLocked
    }
    val corner = OPP_CORNER

    Box(
        modifier = Modifier
            .size(OPP_CARD_W * scale, OPP_CARD_H * scale)
            .cardGlow(glowColor) { if (unlocked) 1f else 0.5f }
            .background(Color.Black, RoundedCornerShape(corner * scale))   // průsvitnou zamčenou kartou nesmí prosvítat záře
            .alpha(if (unlocked) 1f else 0.4f)
            .then(if (unlocked) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
    Box(
        modifier = Modifier
            .requiredSize(OPP_CARD_W, OPP_CARD_H)
            .graphicsLayer {
                scaleX = scale; scaleY = scale
                shape = RoundedCornerShape(corner); clip = true
            }
    ) {
        // ── Vrstva 0: tmavé pozadí art okna ──────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(artH)
                .align(Alignment.TopStart)
                .background(
                    if (opponent.isBoss) Color(0xFF1A0508) else Color(0xFF0D0A14)
                )
        )

        // ── Vrstva 1: art soupeře přes celé art okno (jako u herních karet) ──
        OpponentCardArt(
            avatar   = if (veiled) "temny_hlas" else opponent.cardArt ?: opponent.avatar,
            artH     = artH,
            modifier = Modifier.align(Alignment.TopStart),
            live     = unlocked
        )

        // ── Vrstva 2: card frame ──────────────────────────────────────────────
        CardLayer(locationFrameRes(locationId))

        // ── Vrstva 2.5: rarity overlay – odstupňovaná podle pořadí, boss = legendary ──
        CardLayer(opponentRarityRes(order, total, opponent.isBoss))

        // ── Vrstva 2.6: pořadí soupeře vlevo nahoře – stejné místo/styl jako cena karty.
        //    Boss (poslední v lokaci) má číslo červené, stejně jako zdražení karty. ──
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 2.2.dp, y = 3.1.dp)
                .size(27.dp),
            contentAlignment = Alignment.Center
        ) {
            val orderLabel = "$order"
            val fillColor  = if (opponent.isBoss) Color(0xFFFF5252) else Color.White
            val orderStyle = TextStyle(
                fontFamily = ObsNum, fontSize      = 13.sp,
                fontWeight    = FontWeight.ExtraBold,
                textAlign     = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim      = LineHeightStyle.Trim.Both
                )
            )
            // Černý obrys – 4 posunuté kopie (stejná technika jako u ceny karty)
            Text(orderLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(x = (-1).dp), style = orderStyle)
            Text(orderLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(x = 1.dp),  style = orderStyle)
            Text(orderLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(y = (-1).dp), style = orderStyle)
            Text(orderLabel, color = Color.Black, modifier = Modifier.fillMaxWidth().offset(y = 1.dp),  style = orderStyle)
            // Výplň (bílá běžně, červená u bosse)
            Text(orderLabel, color = fillColor, modifier = Modifier.fillMaxWidth(), style = orderStyle)
        }

        // ── Vrstva 3: jméno – zakřivený text na stejném místě jako u karet ────
        // Stejné umístění jako u panelu lokace: 220 dp / 12 sp → baseline 135,0 dp.
        ArcCardName(
            name         = if (veiled) LocalStrings.current.campaignVoiceName else opponent.displayName,
            modifier     = Modifier
                .align(Alignment.TopStart)
                .offset(y = 110.dp)
                .fillMaxWidth()
                .height(32.dp),
            fontSizeSp   = 12f,
            arcRadiusDp  = 520f,
            baselineFrac = 0.78f
        )

        // ── Vrstva 4: text karty – popisek soupeře + odměna, stejné místo jako popis karty ──
        // Mezera od jména: ArcCardName končí na y=142dp (offset 110 + výška 32),
        // text proto začíná až na 145dp, ne 140dp (dřív se s ním překrýval).
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = 154.dp)
                .fillMaxWidth()
                .height(41.dp)
                .clipToBounds()
                // 13 dp (dřív 14): karta je o 1,3 dp užší (poměr stran jako karta lokace)
                .padding(horizontal = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Odměna je jen za první poražení – po vyplacení zmizí a popis dostane její řádek
                val rewarded = CampaignManager.isRewarded(opponent.id)
                Text(
                    if (veiled) LocalStrings.current.campaignVoiceDesc else opponent.displayDescription,
                    color      = Color(0xFFDDD0B0),
                    fontSize   = 8.5.sp,
                    textAlign  = TextAlign.Center,
                    lineHeight = 10.5.sp,
                    maxLines   = if (rewarded) 3 else 2,
                    overflow   = TextOverflow.Ellipsis
                )
                // Odměny za první poražení – stejné pořadí i barvy jako na
                // obrazovce výsledku ([CampaignResultScreen] RewardBadge): XP, zlato, gemy.
                if (!rewarded) Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment     = Alignment.CenterVertically
                ) {
                    RewardChip(R.drawable.star_icon,     "${opponent.rewardXp}",   ClXp)
                    RewardChip(R.drawable.goldcoin_icon, "${opponent.rewardGold}", ClGold)
                    if (opponent.rewardGems > 0) {
                        RewardChip(R.drawable.diamond_icon, "${opponent.rewardGems}", ClGem)
                    }
                }
            }
        }

        // ── Vrstva 5: status – stejné místo jako typ karty ─────────────────────
        // Cinzel bez odsazení písma je nižší než dřív Roboto → o 4 dp níž, na střed štítku
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = 206.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Image(
                painterResource(when {
                    defeated  -> R.drawable.check_icon
                    !unlocked -> R.drawable.lock_icon
                    else      -> R.drawable.utok_icon
                }),
                contentDescription = null,
                modifier           = Modifier.size(11.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                when {
                    defeated  -> LocalStrings.current.campaignDefeated
                    !unlocked -> LocalStrings.current.campaignOppLocked
                    else      -> LocalStrings.current.campaignFight
                }.uppercase(),
                style = obsLabelStyle(9.sp, when {
                    defeated  -> BronzeLight
                    !unlocked -> ObsTextMuted
                    else      -> ObsText
                }, letterSpacing = 0.5.sp).copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f))
            )
        }
    }
    }
}

/** Rám nebo překryv přes celou kartu; dekóduje se zmenšený na pozadí (painterResource by z něj udělal přes 30 MB). */
@Composable
private fun CardLayer(res: Int) {
    rememberCardBitmap(res, OPP_CARD_W, OPP_CARD_H)?.let {
        Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
    }
}

/** Ikona + hodnota jedné odměny v textovém pruhu karty soupeře. */
@Composable
private fun RewardChip(iconRes: Int, value: String, color: Color, big: Boolean = false) {
    Row(
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Image(painterResource(iconRes), null, Modifier.size(if (big) 13.dp else 10.dp))
        Text(value, style = obsLabelStyle(if (big) 12.sp else 9.sp, color))
    }
}

/** Avatary s plnou ilustrací (celoplošný art, ne malá ikonka) – vykreslují se přes celé art okno karty. */
private val FULL_ART_AVATARS = setOf(
    "goblin_pruzkumnik", "goblin_lucistnik", "goblin_saman", "goblin_valecnik", "goblin_drancovac",
    "goblin_berserk", "goblin_troll", "goblin_velitel", "goblin_valecny_nacelnik", "goblin_kral",
    "hory_hornik", "hory_tesar", "hory_strazce", "hory_kovar", "hory_ranger",
    "hory_bojovnik", "hory_mag", "hory_general", "hory_kolos", "hory_thane",
    "bazina_zaba", "bazina_pijavice", "bazina_carodejka", "bazina_zaklinac", "bazina_alchymista",
    "bazina_jezibaba", "bazina_had", "bazina_bludicka", "bazina_druid", "bazina_pan_mlhy",
    "citadela_rytir", "citadela_lucistnik", "citadela_carodej", "citadela_nekromant", "citadela_valecnik",
    "citadela_strazce", "citadela_saboter", "citadela_drak", "citadela_general", "citadela_pan",
    "draci_strazce", "draci_saman", "draci_jezdec", "draci_saboter", "draci_wyrm",
    "draci_general", "draci_jedovaty", "draci_tyran", "draci_archon", "draci_cisar",
    "gehenna_hrdlorez", "gehenna_lycosa", "gehenna_zombie_kral", "gehenna_deathhand", "gehenna_kasadya",
    "gehenna_shadowsoul", "gehenna_flamewaker", "gehenna_rahovarth", "gehenna_sitri", "gehenna_sinister"
) + CampaignArt.MAP.keys

/** Mapuje avatar ID na drawable resource, nebo null pokud jde o emoji řetězec. */
internal fun avatarDrawableRes(avatar: String): Int? = when (avatar) {
    "enemy_icon_1" -> R.drawable.enemy_icon_1
    "enemy_icon_2" -> R.drawable.enemy_icon_2
    "enemy_icon_3" -> R.drawable.enemy_icon_3
    "hammer_icon"  -> R.drawable.hammer_icon
    "player_icon_10"          -> R.drawable.player_icon_10
    "goblin_pruzkumnik"       -> R.drawable.goblin_pruzkumnik
    "goblin_lucistnik"        -> R.drawable.goblin_lucistnik
    "goblin_saman"            -> R.drawable.goblin_saman
    "goblin_valecnik"         -> R.drawable.goblin_valecnik
    "goblin_drancovac"        -> R.drawable.goblin_drancovac
    "goblin_berserk"          -> R.drawable.goblin_berserk
    "goblin_troll"            -> R.drawable.goblin_troll
    "goblin_velitel"          -> R.drawable.goblin_velitel
    "goblin_valecny_nacelnik" -> R.drawable.goblin_valecny_nacelnik
    "goblin_kral_profil"      -> R.drawable.goblin_kral_profil
    "goblin_kral"             -> R.drawable.goblin_kral
    "hory_hornik"             -> R.drawable.hory_hornik
    "hory_tesar"              -> R.drawable.hory_tesar
    "hory_strazce"            -> R.drawable.hory_strazce
    "hory_kovar"              -> R.drawable.hory_kovar
    "hory_ranger"             -> R.drawable.hory_ranger
    "hory_bojovnik"           -> R.drawable.hory_bojovnik
    "hory_mag"                -> R.drawable.hory_mag
    "hory_general"            -> R.drawable.hory_general
    "hory_kolos"              -> R.drawable.hory_kolos
    "hory_thane"              -> R.drawable.hory_thane
    "bazina_zaba"              -> R.drawable.bazina_zaba
    "bazina_pijavice"          -> R.drawable.bazina_pijavice
    "bazina_carodejka"         -> R.drawable.bazina_carodejka
    "bazina_zaklinac"          -> R.drawable.bazina_zaklinac
    "bazina_alchymista"        -> R.drawable.bazina_alchymista
    "bazina_jezibaba"          -> R.drawable.bazina_jezibaba
    "bazina_had"               -> R.drawable.bazina_had
    "bazina_bludicka"          -> R.drawable.bazina_bludicka
    "bazina_druid"             -> R.drawable.bazina_druid
    "bazina_pan_mlhy"          -> R.drawable.bazina_pan_mlhy
    "citadela_rytir"           -> R.drawable.citadela_rytir
    "citadela_lucistnik"       -> R.drawable.citadela_lucistnik
    "citadela_carodej"         -> R.drawable.citadela_carodej
    "citadela_nekromant"       -> R.drawable.citadela_nekromant
    "citadela_valecnik"        -> R.drawable.citadela_valecnik
    "citadela_strazce"         -> R.drawable.citadela_strazce
    "citadela_saboter"         -> R.drawable.citadela_saboter
    "citadela_drak"            -> R.drawable.citadela_drak
    "citadela_general"         -> R.drawable.citadela_general
    "citadela_pan"             -> R.drawable.citadela_pan
    "draci_strazce"              -> R.drawable.draci_strazce
    "draci_saman"                -> R.drawable.draci_saman
    "draci_jezdec"               -> R.drawable.draci_jezdec
    "draci_saboter"              -> R.drawable.draci_saboter
    "draci_wyrm"                 -> R.drawable.draci_wyrm
    "draci_general"              -> R.drawable.draci_general
    "draci_jedovaty"             -> R.drawable.draci_jedovaty
    "draci_tyran"                -> R.drawable.draci_tyran
    "draci_archon"               -> R.drawable.draci_archon
    "draci_cisar"                -> R.drawable.draci_cisar
    "gehenna_hrdlorez"           -> R.drawable.gehenna_hrdlorez
    "gehenna_lycosa"             -> R.drawable.gehenna_lycosa
    "gehenna_zombie_kral"        -> R.drawable.gehenna_zombie_kral
    "gehenna_deathhand"          -> R.drawable.gehenna_deathhand
    "gehenna_kasadya"            -> R.drawable.gehenna_kasadya
    "gehenna_shadowsoul"         -> R.drawable.gehenna_shadowsoul
    "gehenna_flamewaker"         -> R.drawable.gehenna_flamewaker
    "gehenna_rahovarth"          -> R.drawable.gehenna_rahovarth
    "gehenna_sitri"              -> R.drawable.gehenna_sitri
    "gehenna_sinister"           -> R.drawable.gehenna_sinister
    else           -> CampaignArt.MAP[avatar]
}

// Avatar: pokud je string jméno resources, zobrazí Image; jinak emoji Text
@Composable
private fun AvatarView(avatar: String, size: Dp) {
    val resId = avatarDrawableRes(avatar)
    if (resId != null) {
        Image(
            painterResource(resId),
            contentDescription = null,
            modifier           = Modifier.size(size)
        )
    } else {
        Text(
            text      = avatar,
            fontSize  = (size.value * 0.65f).sp,
            textAlign = TextAlign.Center,
            modifier  = Modifier
                .size(size)
                .wrapContentHeight(Alignment.CenterVertically)
        )
    }
}

/**
 * Avatary, kde hlava/koruna sahá až k úplně hornímu okraji ilustrace – středový
 * Crop by jí useknul vršek. Tyhle se místo toho zarovnávají nahoru (ořez jde
 * jen zespodu), aby zůstala celá vidět.
 */
private val TOP_ALIGNED_AVATARS = setOf(
    "goblin_troll", "goblin_valecny_nacelnik", "goblin_kral"
)

/**
 * Svislé doladění artu v okně karty: kladná hodnota = posun DOLŮ, jako podíl výšky
 * art okna (0.10f = o 10 %). Pro avatary, kterým středový Crop sedí moc vysoko.
 *
 * Proč ne jen [Alignment]: ilustrace jsou čtvercové a okno je 148 × ~141 dp, takže
 * po Cropu přečnívají svisle jen o pár dp – zarovnáním se dá posunout sotva o 2 %.
 * Posun proto doprovází mírné přiblížení (viz [OpponentCardArt]), aby na opačné
 * straně nevznikl prázdný pruh.
 */
private val ART_SHIFT_Y = mapOf(
    "bazina_carodejka" to 0.10f,
    "bazina_zaklinac"  to 0.10f,
    "bazina_jezibaba"  to 0.10f,
    "bazina_druid"     to 0.10f,
    "bazina_pan_mlhy"  to 0.10f,
    // Temná citadela: postavy mají hlavu u horního okraje ilustrace
    "citadela_rytir"     to 0.20f,
    "citadela_lucistnik" to 0.20f,
    "citadela_carodej"   to 0.20f,
    "citadela_nekromant" to 0.20f,
    "citadela_valecnik"  to 0.20f,
    "citadela_strazce"   to 0.20f,
    "citadela_saboter"   to 0.20f,
    "citadela_drak"      to 0.20f,
    "citadela_general"   to 0.20f,
    "citadela_pan"       to 0.20f
)

/**
 * Art karty soupeře v art okně (celá šířka × artH), stejně jako u skutečných herních karet
 * (CardView) – Crop přes celou plochu, ne malá centrovaná ikonka. Pro avatary bez plné
 * ilustrace (staré enemy_icon_N, emoji lokace) padá zpátky na malou centrovanou AvatarView.
 */
@Composable
private fun OpponentCardArt(avatar: String, artH: Dp, modifier: Modifier = Modifier, live: Boolean = true) {
    val resId = avatarDrawableRes(avatar)
    if (avatar in FULL_ART_AVATARS && resId != null) {
        val shift = ART_SHIFT_Y[avatar] ?: 0f
        LivingArt(resId, modifier.fillMaxWidth().height(artH), shift, top = avatar in TOP_ALIGNED_AVATARS, live = live)
    } else {
        Box(
            modifier = modifier.fillMaxWidth().height(artH),
            contentAlignment = Alignment.Center
        ) {
            AvatarView(avatar, size = 60.dp)
        }
    }
}

// ── Pomocné funkce ────────────────────────────────────────────────────────────

/**
 * Odstupňovaná rarita soupeře podle pořadí v lokaci – rovnoměrně common/rare/epic
 * napříč neboss soupeři, boss vždy legendary. Např. 9 běžných + boss: 1-3 common,
 * 4-6 rare, 7-9 epic, boss legendary.
 */
private fun opponentRarityRes(order: Int, total: Int, isBoss: Boolean): Int {
    if (isBoss) return R.drawable.rarity_legendary
    val regularCount = (total - 1).coerceAtLeast(1)
    val frac = (order - 1).toFloat() / regularCount
    return when {
        frac < 1f / 3f -> R.drawable.rarity_common
        frac < 2f / 3f -> R.drawable.rarity_rare
        else           -> R.drawable.rarity_epic
    }
}
