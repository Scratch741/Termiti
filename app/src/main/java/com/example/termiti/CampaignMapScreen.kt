package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CmMuted = Color(0xFF7A6E5F)

@Composable
fun CampaignMapScreen(
    onLocationSelected: (CampaignLocation) -> Unit,
    onBack: () -> Unit
) {
    // Prolog se ukáže sám jen při prvním vstupu do kampaně. Tlačítko „Příběh“ přehraje prolog, mezihry,
    // které už hráč zažil, a po posledním bossovi i závěr; Zpět přehrávání ukončí. null = zavřeno.
    var story by remember { mutableStateOf<Int?>(if (CampaignManager.prologueSeen) null else 0) }
    val strings = LocalStrings.current
    story?.let { i ->
        fun known(id: String) = CampaignManager.isDefeated(id) || CampaignManager.allUnlocked
        val chapters: List<Pair<String, List<StoryPage>>> = buildList {
            add(strings.campaignPrologueTitle to prologuePages(strings))
            CAMPAIGN_INTERLUDES.filter { known(it.after) }.forEach { add(it.title() to it.pages()) }
            if (known(CampaignData.FINAL_BOSS)) add(strings.campaignEpilogueTitle to epiloguePages(strings))
        }
        key(i) {
            CampaignStoryScreen(chapters[i].first, chapters[i].second, onClose = { CampaignManager.markPrologueSeen(); story = null }) {
                val replay = CampaignManager.prologueSeen
                CampaignManager.markPrologueSeen()
                story = (i + 1).takeIf { replay && it < chapters.size }
            }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val W = maxWidth; val H = maxHeight
        MenuBackground()
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))

        DialogTitle(strings.campaign, Modifier.align(Alignment.TopCenter).padding(top = H * 0.03f))
        MenuBack(H, onBack = onBack)
        ObsButton(
            strings.campaignStoryBtn, Modifier.align(Alignment.TopEnd).padding(end = 40.dp, top = H * 0.045f).width(96.dp).height(34.dp),
            fontSize = 12.sp
        ) { story = 0 }

        val locations = CampaignData.visibleLocations
        val next  = locations.firstOrNull { CampaignManager.isLocationUnlocked(it) && !CampaignManager.isLocationCleared(it) }
        val tileH = H * 0.66f
        val tileW = tileH * 1.12f
        // Řada začíná u rozehrané lokace, jinak u té, která je na řadě; předchozí zůstane vidět vlevo
        val start = remember {
            val last = locations.firstOrNull { it.id == lastOpened }
            (locations.indexOf(last?.takeIf { !CampaignManager.isLocationCleared(it) } ?: next ?: last) - 1).coerceAtLeast(0)
        }
        val list = rememberLazyListState(start)
        Column(
            Modifier.fillMaxSize().padding(top = 52.dp + H * 0.03f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Text(strings.campaignPickHint, style = campaignNote(12.sp, ObsText), maxLines = 1)
            LazyRow(
                state = list,
                modifier = Modifier.fillMaxWidth().moreArrows(list),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 40.dp, vertical = 10.dp)   // svisle místo pro žár dlaždice
            ) {
                itemsIndexed(locations, key = { _, loc -> loc.id }) { i, loc ->
                    LocationTile(loc, i + 1, current = loc == next, tileW, tileH) { lastOpened = loc.id; onLocationSelected(loc) }
                }
            }
        }
    }
}

/** Naposledy otevřená lokace – po návratu z ní řada zůstane u ní. */
private var lastOpened: String? = null

/** Řádek textu přímo na obrazu pozadí. */
internal fun campaignNote(size: TextUnit, color: Color) =
    obsLabelStyle(size, color, letterSpacing = 0.5.sp).copy(shadow = Shadow(Color.Black, Offset(0f, 2f), 6f))

/** Pozadí uvnitř lokace (výběr soupeře, výsledek boje): její bojiště ztlumené do tmy. */
@Composable
internal fun LocationBackdrop(locationId: String) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF080605))) {
        rememberCardBitmap(locationSceneRes(locationId), maxWidth, maxHeight)?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).background(Brush.verticalGradient(
            0f to Color(0xB0000000), 0.3f to Color.Transparent, 0.7f to Color.Transparent, 1f to Color(0xB0000000)
        )))
    }
}

/** Zlatý přechod nadpisů kampaně (světlá horní hrana → bronzový spodek), jako logo DARKMAGE. */
internal val TitleGold = listOf(Color(0xFFFFF1C1), Color(0xFFE8C467), Color(0xFFB07A2A), Color(0xFF7A4E1C))
/** Krvavě červený přechod (nadpis prohry). */
internal val TitleBlood = listOf(Color(0xFFFFC4B8), Color(0xFFE5574A), Color(0xFFA3261E), Color(0xFF5E1210))
/** Stříbrný přechod (remíza / neutrální výsledek). */
internal val TitleSilver = listOf(Color(0xFFF4F4F4), Color(0xFFC9CED6), Color(0xFF8E96A3), Color(0xFF596170))

/**
 * Cinzel (Google Fonts, SIL OFL 1.1 – licence v assets/licenses). Soubor je variabilní font
 * vložený beze změny; tloušťka Bold se volí přes variationSettings (API 26+ = minSdk).
 */
@OptIn(ExperimentalTextApi::class)
internal val CinzelBold = FontFamily(
    Font(
        R.font.cinzel,
        weight            = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

/**
 * Nadpis ve stylu loga DARKMAGE: římské verzálky (Cinzel), zlatý přechod (světlá horní
 * hrana → bronzový spodek). Aby nesplýval s pozadím (kámen, mág, pergamen), je pod písmeny
 * tenký tmavý obrys (Stroke) a měkký tmavý závoj; tři vrstvy se stejnou sazbou, takže sedí
 * přesně na sebe i u zalomeného nadpisu.
 */
@Composable
internal fun CampaignTitle(
    text: String,
    fontSize: TextUnit = 30.sp,
    gradient: List<Color> = TitleGold,
    modifier: Modifier = Modifier
) {
    val upper   = text.uppercase()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val fsPx    = with(density) { fontSize.toPx() }
    val outline = (fsPx * 0.055f).coerceAtLeast(with(density) { 1.dp.toPx() })
    val halo    = (fsPx * 0.35f).coerceAtLeast(6f)
    fun style(brush: Brush?, color: Color, shadow: Shadow?, drawStyle: androidx.compose.ui.graphics.drawscope.DrawStyle?) = TextStyle(
        fontFamily    = CinzelBold,
        fontWeight    = FontWeight.Bold,
        fontSize      = fontSize,
        letterSpacing = 3.sp,
        // Dlouhý nadpis se zalomí – i druhý řádek musí být na střed, ne zarovnaný doleva
        textAlign     = androidx.compose.ui.text.style.TextAlign.Center,
        shadow        = shadow,
        drawStyle     = drawStyle
    ).let { if (brush != null) it.copy(brush = brush) else it.copy(color = color) }
    // letterSpacing přidává mezeru i ZA poslední písmeno → padding(start) o stejnou
    // hodnotu vrací glyfy přesně na osu.
    Box(modifier.padding(start = 3.dp), contentAlignment = Alignment.Center) {
        // 1) měkký tmavý závoj (rozmazaný stín plné tmavé vrstvy)
        Text(upper, style = style(null, Color(0xE6000000), Shadow(Color.Black, Offset(0f, 2f), halo), null))
        // 2) tenký tmavý obrys (tah je napůl uvnitř písmen, zlatá vrstva vnitřní půlku zakryje)
        Text(upper, style = style(null, Color(0xFF140B04), null,
            androidx.compose.ui.graphics.drawscope.Stroke(width = outline * 2f, join = androidx.compose.ui.graphics.StrokeJoin.Round)))
        // 3) zlatý přechod
        Text(upper, style = style(Brush.verticalGradient(gradient), Color.Unspecified, null, null))
    }
}

// Odsazení obsahu od kamenného rámu v bg_campaign.png (Roguelike, výsledek boje).
// Pozadí je FillBounds → rám roste s obrazovkou, proto procenta (změřeno: boky ~4,5 % šířky,
// nahoře ~6 %, dole ~7,5 % výšky) + malá rezerva.
internal fun campaignInsetX(width: Dp): Dp       = width  * 0.045f + 10.dp
internal fun campaignInsetTop(height: Dp): Dp    = height * 0.06f  + 8.dp
internal fun campaignInsetBottom(height: Dp): Dp = height * 0.075f + 8.dp

/** Lokace jako široká dlaždice: obraz přes celou plochu, dole do tmy s názvem, popisem a postupem. Ta na řadě ([current]) žhne, zamčená je vyhaslá. */
@Composable
private fun LocationTile(location: CampaignLocation, order: Int, current: Boolean, w: Dp, h: Dp, onClick: () -> Unit) {
    val s        = LocalStrings.current
    val unlocked = CampaignManager.isLocationUnlocked(location)
    val cleared  = CampaignManager.isLocationCleared(location)
    val shown    = location.opponents
    val defeated = shown.count { CampaignManager.isDefeated(it.id) }

    SceneTile(
        w, h, if (current) Modifier.forgedGlow(Color(0xFFFF7A28).copy(alpha = 0.7f), 10.dp) else Modifier,
        light = if (current) ForgedWarm else null, onClick = if (unlocked) onClick else null
    ) {
        val art = locationArtRes(location.id)
        if (unlocked) LivingArt(art, Modifier.fillMaxSize(), top = true, decode = w)
        else rememberCardBitmap(art, w, w)?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, colorFilter = DimmedArt, modifier = Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.35f), 0.2f to Color.Transparent, 0.45f to Color.Transparent, 0.68f to Color(0xD00A0706), 1f to Color(0xF50A0706)
        )))
        Text(
            "$order", color = if (unlocked) Color(0xFFFFE2A0) else ObsTextMuted, fontFamily = ObsNum, fontWeight = FontWeight.Bold, fontSize = 20.sp,
            style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 6f)), modifier = Modifier.padding(start = 12.dp, top = 7.dp)
        )

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 11.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                location.displayName, Modifier.shrinkToWidth(), maxLines = 1, softWrap = false,
                style = TextStyle(
                    fontFamily = CinzelBold, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                    brush = Brush.verticalGradient(if (unlocked) TitleGold else listOf(Color(0xFFA0927A), Color(0xFF6E624E)))
                )
            )
            BronzeDivider(Modifier.fillMaxWidth(0.8f).padding(vertical = 3.dp), alpha = if (unlocked) 1f else 0.5f)
            // Vždy dva řádky, ať názvy a linky vedle sebe lícují
            Text(
                location.displayDescription, color = if (unlocked) TextPrimary.copy(alpha = 0.92f) else CmMuted,
                fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Row(Modifier.padding(top = 5.dp).height(18.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painterResource(if (cleared) R.drawable.check_icon else if (unlocked) R.drawable.castle_icon else R.drawable.lock_icon),
                    contentDescription = null, modifier = Modifier.size(13.dp)
                )
                Text(
                    if (cleared) s.campaignCleared.uppercase() else if (unlocked) "$defeated / ${shown.size}" else s.campaignLocked.uppercase(),
                    style = campaignNote(11.sp, if (cleared) BronzeLight else if (unlocked) ObsText else ObsTextMuted), maxLines = 1
                )
            }
            Box(Modifier.padding(top = 2.dp).fillMaxWidth(0.75f).height(5.dp).forgedGauge(if (cleared) Color(0xFFE0A93C) else Color(0xFFB4743A)) {
                defeated.toFloat() / shown.size
            })
        }
    }
}

/** Zamčená lokace: skoro bez barev a tmavá. */
private val DimmedArt = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.2f); timesAssign(ColorMatrix().apply { setToScale(0.42f, 0.42f, 0.42f, 1f) }) })

// ── Mapování lokace → textury ─────────────────────────────────────────────────

@DrawableRes
internal fun locationFrameRes(id: String): Int = when (id) {
    "loc_goblins" -> R.drawable.card_frame_attack
    "loc_swamp"   -> R.drawable.card_frame_magic
    "loc_dwarves", "loc_pustina", "loc_draunn" -> R.drawable.card_frame_stones
    "loc_citadel", "loc_komnaty" -> R.drawable.card_frame_citadel
    "loc_dragon"  -> R.drawable.card_frame_chaos
    "loc_kerning"   -> R.drawable.card_frame_magic
    "loc_exatram" -> R.drawable.card_frame_citadel
    "loc_gehenna", "loc_sin", "loc_portal" -> R.drawable.card_frame_gehenna
    else          -> R.drawable.card_frame_magic
}

@DrawableRes
private fun locationArtRes(id: String): Int = when (id) {
    "loc_goblins" -> R.drawable.lokace_thodos
    "loc_swamp"   -> R.drawable.lokace_les
    "loc_dwarves" -> R.drawable.lokace_dominor
    "loc_draunn"  -> R.drawable.lokace_draunn
    "loc_citadel" -> R.drawable.lokace_drakhar
    "loc_pustina" -> R.drawable.lokace_pustina
    "loc_komnaty" -> R.drawable.lokace_komnaty
    "loc_dragon"  -> R.drawable.lokace_gehenna
    "loc_gehenna" -> R.drawable.gehenna
    "loc_kerning"   -> R.drawable.lokace_kerning
    "loc_exatram" -> R.drawable.lokace_exatram
    "loc_sin"   -> R.drawable.lokace_sin
    "loc_portal" -> R.drawable.mezihra_portal
    else          -> R.drawable.art_magie
}

/** Bojiště lokace: to, kde se bojuje s většinou jejích soupeřů. */
@DrawableRes
private fun locationSceneRes(id: String): Int = when (id) {
    "loc_kerning" -> R.drawable.castle_background_kanaly
    "loc_pustina" -> R.drawable.castle_background_permafrost
    else -> CampaignData.locations.firstOrNull { it.id == id }?.let { campaignBattlefield(it.opponents.first().id) } ?: R.drawable.castle_background
}
