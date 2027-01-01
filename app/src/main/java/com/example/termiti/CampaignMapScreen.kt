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

@Composable
fun CampaignMapScreen(
    onLocationSelected: (CampaignLocation) -> Unit,
    onBack: () -> Unit
) {
    // Tlačítko „Příběh“ přehraje úvody lokací a mezihry, které už hráč zažil, a po posledním bossovi i závěr.
    // Úvod lokace se poprvé ukáže sám až uvnitř ní (CampaignLocationScreen).
    var story by remember { mutableStateOf(false) }
    val strings = LocalStrings.current
    if (story) {
        StoryReplay(remember {
            CampaignData.visibleLocations.filter { CampaignManager.isLocationUnlocked(it) }.flatMap { storyChapters(it) }.map { it.title() to it.pages() } +
                if (CampaignManager.isDefeated(CampaignData.FINAL_BOSS) || CampaignManager.allUnlocked) listOf(strings.campaignEpilogueTitle to epiloguePages(strings)) else emptyList()
        }) { story = false }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val H = maxHeight
        val locations = CampaignData.visibleLocations
        val step = locations.indexOfFirst { !CampaignManager.isLocationCleared(it) }.let { if (it < 0) locations.size else it }
        FogMap(
            "svet", listOf(R.drawable.mapa_svet_1, R.drawable.mapa_svet_2, R.drawable.mapa_svet_3), WORLD_MAP, step = step, allOpen = CampaignManager.allUnlocked, fog = true, tile = WORLD_TILE, towns = WORLD_TOWNS, life = true, sharp = WORLD_SHARP,
            points = locations.map { MapPoint(it.id, it.displayName, locationArtRes(it.id), top = false, open = CampaignManager.isLocationUnlocked(it), done = CampaignManager.isLocationCleared(it), boss = false) }
        ) { i ->
            val loc = locations[i]
            MapPanel(loc.displayName, loc.displayDescription, strings.campaignEnter, onClick = { SoundManager.playMenuTap(); onLocationSelected(loc) }) {
                val done = loc.opponents.count { CampaignManager.isDefeated(it.id) }
                Box(Modifier.width(96.dp).height(6.dp).forgedGauge(if (done == loc.opponents.size) Color(0xFFE0A93C) else Color(0xFFB4743A)) { done.toFloat() / loc.opponents.size })
                Text("$done / ${loc.opponents.size}", style = obsLabelStyle(12.sp, BronzeLight))
            }
        }
        MapHeader(strings.campaign, "${locations.count { CampaignManager.isLocationCleared(it) }} / ${locations.size}", H)
        MenuBack(H, onBack = onBack)
        ObsButton(
            strings.campaignStoryBtn, Modifier.align(Alignment.TopEnd).padding(end = 40.dp, top = H * 0.045f).width(96.dp).height(34.dp),
            fontSize = 12.sp
        ) { story = true }
    }
}

/** Nadpis mapy a postup pod ním, bez desky – ať je z malby vidět co nejvíc. */
@Composable
internal fun BoxScope.MapHeader(title: String, progress: String, h: Dp) {
    Column(Modifier.align(Alignment.TopCenter).padding(top = h * 0.025f), horizontalAlignment = Alignment.CenterHorizontally) {
        CampaignTitle(title, fontSize = 23.sp)
        Text(progress, style = campaignNote(13.sp, ObsText))
    }
}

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
    modifier: Modifier = Modifier,
    letterSpacing: TextUnit = 3.sp,
    softWrap: Boolean = true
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
        letterSpacing = letterSpacing,
        // Dlouhý nadpis se zalomí – i druhý řádek musí být na střed, ne zarovnaný doleva
        textAlign     = androidx.compose.ui.text.style.TextAlign.Center,
        shadow        = shadow,
        drawStyle     = drawStyle
    ).let { if (brush != null) it.copy(brush = brush) else it.copy(color = color) }
    // letterSpacing přidává mezeru i ZA poslední písmeno → padding(start) o stejnou
    // hodnotu vrací glyfy přesně na osu.
    Box(modifier.padding(start = letterSpacing.value.dp), contentAlignment = Alignment.Center) {
        // 1) měkký tmavý závoj (rozmazaný stín plné tmavé vrstvy)
        Text(upper, softWrap = softWrap, style = style(null, Color(0xE6000000), Shadow(Color.Black, Offset(0f, 2f), halo), null))
        // 2) tenký tmavý obrys (tah je napůl uvnitř písmen, zlatá vrstva vnitřní půlku zakryje)
        Text(upper, softWrap = softWrap, style = style(null, Color(0xFF140B04), null,
            androidx.compose.ui.graphics.drawscope.Stroke(width = outline * 2f, join = androidx.compose.ui.graphics.StrokeJoin.Round)))
        // 3) zlatý přechod
        Text(upper, softWrap = softWrap, style = style(Brush.verticalGradient(gradient), Color.Unspecified, null, null))
    }
}

// Odsazení obsahu od kamenného rámu v bg_campaign.png (Roguelike, výsledek boje).
// Pozadí je FillBounds → rám roste s obrazovkou, proto procenta (změřeno: boky ~4,5 % šířky,
// nahoře ~6 %, dole ~7,5 % výšky) + malá rezerva.
internal fun campaignInsetX(width: Dp): Dp       = width  * 0.045f + 10.dp
internal fun campaignInsetTop(height: Dp): Dp    = height * 0.06f  + 8.dp
internal fun campaignInsetBottom(height: Dp): Dp = height * 0.075f + 8.dp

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

/** Díly mapy světa ve dvojnásobném rozlišení, viz [rememberSharpTiles]. */
private val WORLD_SHARP = listOf(R.drawable.mapa_svet_ostra_1, R.drawable.mapa_svet_ostra_2, R.drawable.mapa_svet_ostra_3)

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
    "loc_portal" -> R.drawable.lokace_portal
    else          -> R.drawable.art_magie
}

/** Bojiště lokace: to, kde se bojuje s většinou jejích soupeřů. */
@DrawableRes
internal fun locationSceneRes(id: String): Int = when (id) {
    "loc_kerning" -> R.drawable.castle_background_kanaly
    "loc_pustina" -> R.drawable.castle_background_permafrost
    else -> CampaignData.locations.firstOrNull { it.id == id }?.let { campaignBattlefield(it.opponents.first().id) } ?: R.drawable.castle_background
}
