package com.example.termiti

import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.draw.drawWithContent
import kotlin.math.roundToInt
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ─── Rozložení bojiště „Aréna“ ────────────────
//
// Bojiště přes celou obrazovku. Prvky jsou ve stylu „Obsidián a bronz“ (ObsidianBronze.kt,
// schválený u Tvorby balíčku): černé sklo, tenké bronzové hrany, kosočtverce, Cinzel.
//
//   ┌ portrét + suroviny (já) ──── ruka soupeře (vějíř) ──── suroviny + portrét (soupeř) ┐
//   │ hrad + hradba              zahraná karta              hradba + hrad                 │
//   │ medailony životů                                      medailony životů              │
//   └ ☰  Log ─────────────── moje ruka (vějíř, klepnutím přiblížit) ─────── Konec tahu ┘

/** Barva strany: tyrkysová = já, rudá = soupeř. */
internal fun arenaSideColor(isPlayer: Boolean) = if (isPlayer) TealLight else Color(0xFFFF6A5E)

private fun DrawScope.arenaDiamond(c: Offset, s: Float) {
    fun poly(k: Float) = Path().apply {
        moveTo(c.x, c.y - s * k); lineTo(c.x + s * k, c.y); lineTo(c.x, c.y + s * k); lineTo(c.x - s * k, c.y); close()
    }
    drawPath(poly(1.25f), Color.Black.copy(alpha = 0.8f))
    drawPath(poly(1f), BronzeDark)
    drawPath(poly(0.55f), BronzeLight)
}

/** Kovaný bronzový prstenec (černá linka, kov světlý nahoře / tmavý dole, vlasový odlesk). */
private fun DrawScope.bronzeRing(c: Offset, r: Float, width: Float) {
    drawCircle(Color.Black.copy(alpha = 0.9f), r, c)
    drawCircle(Brush.verticalGradient(listOf(BronzeLight, Bronze, BronzeDark), startY = c.y - r, endY = c.y + r), r - 1f, c)
    drawCircle(Color(0x40FFF0D0), r - 1.6f, c, style = Stroke(1f))
    drawCircle(Color.Black.copy(alpha = 0.85f), r - width, c)
    drawCircle(Color(0x30FFF0D0), r - width - 1f, c, style = Stroke(1f))
}

private fun arenaText(size: TextUnit, color: Color, weight: FontWeight = FontWeight.Bold) = TextStyle(
    color      = color,
    fontFamily = ObsNum,
    fontSize   = size,
    fontWeight = weight,
    shadow     = Shadow(Color.Black, Offset(0f, 1.5f), 3f),
    platformStyle   = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
)

// ─── Prapory ──────────────────────────────────────────────────────────────────

/** Základní prapory (z nich se losuje prapor soupeře mimo kampaň). */
private val BANNER_BASE = listOf(
    "banner_blue", "banner_red", "banner_green", "banner_purple", "banner_black",
    "banner_gold", "banner_white", "banner_orange", "banner_wolf",
    "banner_lion", "banner_serpent", "banner_sun", "banner_raven",
    "banner_stag", "banner_kraken", "banner_rose", "banner_eye",
    "banner_phoenix", "banner_skull", "banner_bear", "banner_moon", "banner_griffin", "banner_tower",
    "banner_spider", "banner_storm", "banner_boar", "banner_hourglass", "banner_frost", "banner_scorpion",
    "banner_axes", "banner_sword", "banner_bloodhand", "banner_executioner", "banner_chalice", "banner_swords", "banner_redsword", "banner_deathhead"
)

/** Prapory lokací kampaně (soupeři v lokaci, viz CampaignOpponent.aiBannerSkin). */
private val BANNER_CAMPAIGN = listOf(
    "banner_goblins", "banner_swamp", "banner_dwarves", "banner_citadel", "banner_dragon", "banner_gehenna"
)

/** Prapory za výzvy (Challenges.kt), náhodní soupeři je nemají. */
private val BANNER_STATUS = listOf("banner_mag", "banner_kosti", "banner_retezy", "banner_ruka", "banner_kosa")

/**
 * Prapory volitelné v Profilu → Vzhled → Prapor. V Aréně visí za portrétem. Prapory lokací
 * jsou odměna z kampaně (LOOK_LOCKS v Looks.kt).
 */
val BANNER_SKINS = BANNER_BASE + BANNER_CAMPAIGN + BANNER_STATUS

/** Mapuje ID praporu na drawable (neznámé → výchozí tyrkysový). */
@DrawableRes
fun bannerSkinDrawable(id: String): Int = when (id) {
    "banner_red"    -> R.drawable.arena_banner_red
    "banner_green"  -> R.drawable.arena_banner_green
    "banner_purple" -> R.drawable.arena_banner_purple
    "banner_black"  -> R.drawable.arena_banner_black
    "banner_gold"   -> R.drawable.arena_banner_gold
    "banner_white"  -> R.drawable.arena_banner_white
    "banner_orange" -> R.drawable.arena_banner_orange
    "banner_wolf"   -> R.drawable.arena_banner_wolf
    "banner_lion" -> R.drawable.arena_banner_lion
    "banner_serpent" -> R.drawable.arena_banner_serpent
    "banner_sun" -> R.drawable.arena_banner_sun
    "banner_raven" -> R.drawable.arena_banner_raven
    "banner_stag" -> R.drawable.arena_banner_stag
    "banner_kraken" -> R.drawable.arena_banner_kraken
    "banner_rose" -> R.drawable.arena_banner_rose
    "banner_eye" -> R.drawable.arena_banner_eye
    "banner_phoenix" -> R.drawable.arena_banner_phoenix
    "banner_skull" -> R.drawable.arena_banner_skull
    "banner_bear" -> R.drawable.arena_banner_bear
    "banner_moon" -> R.drawable.arena_banner_moon
    "banner_griffin" -> R.drawable.arena_banner_griffin
    "banner_tower" -> R.drawable.arena_banner_tower
    "banner_spider" -> R.drawable.arena_banner_spider
    "banner_storm" -> R.drawable.arena_banner_storm
    "banner_boar" -> R.drawable.arena_banner_boar
    "banner_hourglass" -> R.drawable.arena_banner_hourglass
    "banner_frost" -> R.drawable.arena_banner_frost
    "banner_scorpion" -> R.drawable.arena_banner_scorpion
    "banner_axes" -> R.drawable.arena_banner_axes
    "banner_sword" -> R.drawable.arena_banner_sword
    "banner_bloodhand" -> R.drawable.arena_banner_bloodhand
    "banner_executioner" -> R.drawable.arena_banner_executioner
    "banner_chalice" -> R.drawable.arena_banner_chalice
    "banner_swords" -> R.drawable.arena_banner_swords
    "banner_redsword" -> R.drawable.arena_banner_redsword
    "banner_deathhead" -> R.drawable.arena_banner_deathhead
    "banner_goblins" -> R.drawable.arena_banner_goblins
    "banner_swamp"   -> R.drawable.arena_banner_swamp
    "banner_dwarves" -> R.drawable.arena_banner_dwarves
    "banner_citadel" -> R.drawable.arena_banner_citadel
    "banner_dragon"  -> R.drawable.arena_banner_dragon
    "banner_gehenna" -> R.drawable.arena_banner_gehenna
    "banner_mag" -> R.drawable.arena_banner_mag
    "banner_kosti" -> R.drawable.arena_banner_kosti
    "banner_retezy" -> R.drawable.arena_banner_retezy
    "banner_ruka" -> R.drawable.arena_banner_ruka
    "banner_kosa" -> R.drawable.arena_banner_kosa
    else            -> R.drawable.arena_banner_blue
}

/** Prapor hráče z profilu. */
fun playerBannerSkin(): String =
    PlayerProfileManager.profile?.bannerSkin?.takeIf { it in BANNER_SKINS } ?: BANNER_SKINS.first()

/**
 * Prapor soupeře mimo kampaň: ze základních podle [seed] (vzhled soupeře vylosovaný na začátku hry,
 * takže po obnově hry zůstane stejný), vždy jiný než hráčův, aby šly strany
 * rozeznat. V kampani má prapor lokace (aiBannerSkin).
 */
fun opponentBannerSkin(seed: String): String =
    (BANNER_BASE - playerBannerSkin()).let { it[Math.floorMod(seed.hashCode(), it.size)] }

/**
 * Kamenná deska jen za surovinami (arena_res_tablet; kreslí se přes okraje obsahu,
 * rozložení se nemění) a pod ní měkký stín.
 */
@Composable
private fun Modifier.arenaTablet(): Modifier {
    val plaque = painterResource(R.drawable.arena_res_tablet)
    return drawBehind {
        val mx = 9.5.dp.toPx(); val mt = 7.dp.toPx(); val mb = 8.dp.toPx()   // tloušťka rámu v textuře
        val w = size.width + 2 * mx; val h = size.height + mt + mb
        scale(scaleX = 1f, scaleY = (h * 0.62f) / (w / 2f), pivot = Offset(size.width / 2f, size.height / 2f + 4.dp.toPx())) {
            drawCircle(
                Brush.radialGradient(
                    0f to Color.Black.copy(alpha = 0.6f), 0.55f to Color.Black.copy(alpha = 0.35f), 1f to Color.Transparent,
                    center = Offset(size.width / 2f, size.height / 2f + 4.dp.toPx()), radius = w / 2f
                ),
                radius = w / 2f, center = Offset(size.width / 2f, size.height / 2f + 4.dp.toPx())
            )
        }
        translate(left = -mx, top = -mt) { with(plaque) { draw(Size(w, h)) } }
    }
}

/** Podíl výšky arena_stat_plate.png, který zabírají železné pásky nad lištou. */
private const val STAT_PLATE_STRAPS = 0.147f

/**
 * Menší kamenná lišta pod deskou surovin (ruka, balíček, pasivky). Železné pásky na jejím
 * horním okraji sahají nahoru přes spodní okraj desky – lišta vypadá přišroubovaná.
 * Kreslí se přes okraje obsahu (8 dp do stran, 5 dp nahoru i dolů).
 */
@Composable
private fun Modifier.arenaStatPlate(): Modifier {
    val plate = painterResource(R.drawable.arena_stat_plate)
    return drawBehind {
        val mx = 8.dp.toPx(); val my = 5.dp.toPx()
        val w = size.width + 2 * mx
        val bodyH = size.height + 2 * my
        val imgH = bodyH / (1f - STAT_PLATE_STRAPS)
        translate(left = -mx, top = -my - imgH * STAT_PLATE_STRAPS) { with(plate) { draw(Size(w, imgH)) } }
    }
}

// ─── Portrét ──────────────────────────────────────────────────────────────────

/**
 * Portrét v kovaném bronzovém prstenci se jmenovkou přes spodní okraj (jako hrdina v HS).
 * Strana, která je na tahu, má kolem prstence pulzující záři své barvy.
 */
@Composable
internal fun ArenaPortrait(avatar: String, name: String?, isPlayer: Boolean, active: Boolean) {
    val side = arenaSideColor(isPlayer)
    // Pulz běží jen u strany na tahu (dřív obě strany pořád → nekonečné snímky navíc)
    val pulse = if (active) rememberInfiniteTransition(label = "portraitGlow").animateFloat(
        initialValue = 0.55f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "pulse"
    ).let { st -> { st.value } } else { { 1f } }
    val ring = 64.dp
    Box(if (name == null) Modifier.size(ring) else Modifier.size(width = 84.dp, height = ring + 12.dp), contentAlignment = Alignment.TopCenter) {
        // Záře a prstenec – vlastní vrstva, ať pulz nepřekresluje okolí
        Canvas(Modifier.requiredSize(ring + 20.dp).offset(y = if (name == null) 0.dp else (-10).dp).graphicsLayer()) {
            val pulse = pulse()
            val c = center
            val r = (ring / 2).toPx()
            val glowA = if (active) 0.55f * pulse else 0.16f
            drawCircle(Brush.radialGradient(listOf(side.copy(alpha = glowA), Color.Transparent), c, r + 10.dp.toPx()), r + 10.dp.toPx(), c)
            drawCircle(Color.Black.copy(alpha = 0.5f), r, c + Offset(0f, 2.dp.toPx()))
            bronzeRing(c, r, 4.dp.toPx())
            if (active) drawCircle(side.copy(alpha = 0.55f + 0.35f * pulse), r - 4.dp.toPx() - 0.5f, c, style = Stroke(1.5.dp.toPx()))
            // kosočtverce na bocích prstence
            arenaDiamond(Offset(c.x - r + 1f, c.y), 3.dp.toPx())
            arenaDiamond(Offset(c.x + r - 1f, c.y), 3.dp.toPx())
        }
        // Avatar v kruhu uvnitř prstence
        val inner = ring - 9.dp
        Box(
            Modifier.padding(top = 4.5.dp).size(inner).clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AvatarDisplay(avatar, sizeDp = if (avatarResId(avatar) != null) inner.value else inner.value * 0.7f)
        }
        // Jmenovka přes spodek prstence (okno hráče má jméno vedle portrétu)
        if (name != null) Box(
            Modifier
                .align(Alignment.BottomCenter)
                .widthIn(min = 64.dp, max = 84.dp)
                .height(17.dp)
                .forgedPlate()
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            // Delší jméno se zmenší nejvýš na 70 %, teprve pak tři tečky (přezdívky mají až 20 znaků)
            Text(
                name, Modifier.shrinkToWidth(0.7f), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                style = obsLabelStyle(9.sp, if (isPlayer) ObsText else Color(0xFFF0C8BC), 0.3.sp)
            )
        }
    }
}

// ─── Suroviny ─────────────────────────────────────────────────────────────────

/** Barvy surovin na tmavé desce: číslo (světlejší) a název – MagicBlue a spol. jsou na černé málo čitelné. */
private fun arenaResNumber(t: ResourceType) = when (t) {
    ResourceType.MAGIC  -> Color(0xFFBFE3FF)
    ResourceType.ATTACK -> Color(0xFFF4736B)
    ResourceType.STONES -> Color(0xFFEDE2DA)
    ResourceType.CHAOS  -> Color(0xFFFFC06A)
}
private fun arenaResLabel(t: ResourceType) = when (t) {
    ResourceType.MAGIC  -> Color(0xFF55B8F5)
    ResourceType.ATTACK -> Color(0xFFF0615A)
    ResourceType.STONES -> Color(0xFFD9CCC2)
    ResourceType.CHAOS  -> Color(0xFFFFA83A)
}

/**
 * Suroviny ve čtyřech sloupcích na kamenné desce (arenaTablet, předěly jsou v textuře):
 * ikona, zásoba, přírůstek dolu (+N, zablokovaný důl rudě) a název suroviny.
 */
@Composable
private fun ArenaResources(
    state: PlayerState,
    isPlayer: Boolean,
    /** Surovina, kterou stojí zaměřená / tažená karta (zvýrazní se), a jestli na ni stačí. */
    highlight: ResourceType? = null,
    affordable: Boolean = true,
    modifier: Modifier = Modifier,
    /** Tutoriál: zlatě svítí zásoby / přírůstky dolů. */
    glowAmounts: Boolean = false,
    glowMines: Boolean = false
) {
    val s = LocalStrings.current
    Row(modifier) {
        ResourceType.entries.forEach { t ->
            val amount  = (state.resources[t] ?: 0).let { LocalBattleFx.current?.shownRes(isPlayer, t, it) ?: it }
            val mine    = (state.mines[t] ?: 0).let { LocalBattleFx.current?.shownMine(isPlayer, t, it) ?: it }
            val mineBump = remember { Animatable(1f) }
            // Moje surovina přibyla → šimrání (žetony dopadají po jednom, každý zvlášť)
            if (isPlayer) {
                var amountWas by remember { mutableIntStateOf(amount) }
                LaunchedEffect(amount) { if (amount > amountWas) Haptics.tickle(); amountWas = amount }
            }
            var mineWas by remember { mutableIntStateOf(mine) }
            LaunchedEffect(mine) { if (mine != mineWas) { mineWas = mine; mineBump.snapTo(1.9f); mineBump.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 380f)) } }
            val blocked = (state.mineBlockedTurns[t] ?: 0) > 0
            val hl = highlight == t
            val hlA by androidx.compose.animation.core.animateFloatAsState(if (hl) 1f else 0f, tween(180), label = "resHl")
            val hlCol = if (affordable) Color(0xFFE8963C) else CardLight.Discard
            val name = when (t) {
                ResourceType.MAGIC  -> s.resMagic
                ResourceType.ATTACK -> s.resAttack
                ResourceType.STONES -> s.resStone
                ResourceType.CHAOS  -> s.resChaos
            }
            Column(
                Modifier
                    .width(ARENA_RES_CELL_W).height(ARENA_RES_CELL_H)
                    .battleFxTile(isPlayer, t)
                    // Čím se bude platit: teplé světlo pod ikonou a zásobou (rudé, když nestačí), bez obrysu
                    .drawBehind {
                        if (hlA > 0.01f) {
                            val c = Offset(size.width / 2, size.height * 0.36f); val r = size.width * 0.62f
                            drawCircle(Brush.radialGradient(0f to hlCol.copy(alpha = 0.62f * hlA), 0.45f to hlCol.copy(alpha = 0.26f * hlA), 1f to Color.Transparent, center = c, radius = r), r, c)
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Image(painterResource(resourceIconRes(t)), contentDescription = null, modifier = Modifier.size(19.dp).graphicsLayer { val k = 1f + 0.22f * hlA; scaleX = k; scaleY = k })
                Box(Modifier.tutorialGlow(glowAmounts, corner = 4.dp).padding(horizontal = 3.dp)) {
                    ValueWithDelta(amount, arenaText(19.sp, arenaResNumber(t)), centered = true)
                }
                // Přírůstek dolu za kolo: zeleně (příjem), zablokovaný důl rudě, nulový tlumeně
                Text(
                    "+$mine", maxLines = 1,
                    modifier = Modifier.tutorialGlow(glowMines, corner = 4.dp).padding(horizontal = 3.dp)
                        .graphicsLayer { scaleX = mineBump.value; scaleY = mineBump.value },
                    style = arenaText(
                        11.sp,
                        when { blocked -> HpRed; mine > 0 -> MineIncome; else -> ObsTextMuted },
                        FontWeight.ExtraBold
                    )
                )
                Text(name.uppercase(), maxLines = 1, softWrap = false, style = arenaText(9.sp, arenaResLabel(t)))
            }
        }
    }
}

/** Ikonka ruky: tři karty ve vějíři (kreslená – žádný vhodný obrázek ani znak písma). */
@Composable
private fun HandFanIcon(modifier: Modifier = Modifier) {
    Canvas(modifier.then(Modifier.size(14.dp))) {
        val w = size.width * 0.42f; val h = size.height * 0.62f
        // vějíř sahá od pivotu 0,70 výšky nahoru a 0,03 dolů → tady je opticky uprostřed
        val pivot = Offset(size.width / 2, size.height * 0.84f)
        for (a in listOf(-22f, 0f, 22f)) {
            rotate(a, pivot) {
                val tl = Offset(pivot.x - w / 2, pivot.y - h - 1.dp.toPx())
                drawRoundRect(Color(0xFF2A2024), tl, Size(w, h), CornerRadius(1.5f))
                drawRoundRect(BronzeLight, tl, Size(w, h), CornerRadius(1.5f), style = Stroke(1f))
            }
        }
    }
}

/** Mezera mezi deskou surovin a lištou pod ní (okraj desky 8 + okraj lišty 6 + 1 dp spára). */
private val STAT_PLATE_GAP = 15.dp

/** Šířka buňky suroviny (2 buňky vedle sebe + okraje = šířka panelu i řádku pod ním). */
private val ARENA_RES_CELL_W = 51.dp
/** Výška sloupce suroviny (vnitřek desky). */
private val ARENA_RES_CELL_H = 70.dp

/** Počet karet v ruce / maximum na destičce dole uprostřed pod vějířem; plná ruka zežloutne jako v liště u surovin. */
@Composable
internal fun ArenaHandCount(handSize: Int, maxHand: Int, modifier: Modifier = Modifier) =
    Row(
        modifier.height(18.dp).forgedPlate().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HandFanIcon(Modifier.size(15.dp))
        Text("$handSize/$maxHand", style = arenaText(12.sp, if (handSize >= maxHand) Color(0xFFE0A050) else ObsText))
    }

/**
 * Malá lišta pod surovinami: ruka (počet / maximum) a pasivní schopnosti. Balíček stojí vedle ní
 * ([ArenaDeck]). Zrcadlově u obou hráčů – ruka je blíž k portrétu.
 */
@Composable
private fun ArenaStatLine(
    handSize: Int, maxHand: Int,
    passives: List<PassiveAbility>,
    alignEnd: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        modifier = modifier.height(20.dp).widthIn(min = 108.dp).arenaStatPlate().padding(horizontal = 3.dp)
    ) {
        @Composable fun Passives() = passives.forEach { p ->
            Box(
                Modifier.size(21.dp).drawBehind {
                    val r = size.minDimension / 2
                    drawCircle(Color.Black.copy(alpha = 0.8f), r)
                    drawCircle(Brush.verticalGradient(listOf(Color(0xFFF0D29A), BronzeLight, Bronze)), r - 1f)
                },
                contentAlignment = Alignment.Center
            ) { Image(painterResource(p.iconRes), contentDescription = null, modifier = Modifier.size(19.dp)) }
        }
        // Nevyužitá místa: prázdné důlky – lišta je tak vždy stejně široká a počet karet se neposouvá
        @Composable fun EmptySlots() = repeat((PassiveAbility.MAX_ACTIVE - passives.size).coerceAtLeast(0)) {
            Box(Modifier.size(21.dp).drawBehind {
                val r = size.minDimension / 2 - 1.dp.toPx()
                drawCircle(Color.Black.copy(alpha = 0.55f), r)
                drawCircle(Bronze.copy(alpha = 0.55f), r, style = Stroke(1.dp.toPx()))
            })
        }
        @Composable fun Hand() {
            HandFanIcon(Modifier.size(18.dp))
            Text("$handSize/$maxHand", style = arenaText(13.sp, if (handSize >= maxHand) Color(0xFFE0A050) else ObsText))
        }
        if (alignEnd) { EmptySlots(); Passives(); Spacer(Modifier.width(1.dp)); Hand() }
        else { Hand(); Spacer(Modifier.width(1.dp)); Passives(); EmptySlots() }
    }
}

/**
 * Poloha balíčků na obrazovce (souřadnice kořene) – odtud přilétají líznuté karty do ruky.
 * Obyčejné proměnné: čtou se jen při kreslení letu, žádná rekompozice.
 */
internal object ArenaDecks {
    var mine: androidx.compose.ui.geometry.Rect? = null
    var opponent: androidx.compose.ui.geometry.Rect? = null
}

private val ARENA_DECK_W = 28.dp
private val ARENA_DECK_H = 45.dp

/**
 * Balíček pod surovinami: hromádka rubů (tloušťka podle počtu karet) s počtem v bronzovém kroužku.
 * Při líznutí poskočí. Prázdný balíček = přerušovaný obrys; s pravidlem Únavy v něm leží její obrázek
 * a kroužek ukazuje, kolik hradu ubere příští líznutí ([fatigueNext]).
 */
@Composable
private fun ArenaDeck(count: Int, @DrawableRes backResId: Int, isPlayer: Boolean, modifier: Modifier = Modifier, fatigueNext: Int = 0) {
    val bump = remember { Animatable(1f) }
    var prev by remember { mutableIntStateOf(count) }
    LaunchedEffect(count) {
        if (count != prev) {
            prev = count
            bump.snapTo(1.12f)
            bump.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 500f))
        }
    }
    Box(
        modifier
            .size(ARENA_DECK_W, ARENA_DECK_H)
            .onGloballyPositioned { c ->
                if (isPlayer) ArenaDecks.mine = c.boundsInRoot() else ArenaDecks.opponent = c.boundsInRoot()
            }
            .graphicsLayer { scaleX = bump.value; scaleY = bump.value }
    ) {
        val tired = count <= 0 && fatigueNext > 0
        if (count <= 0) EmptyCardSlot(Modifier.matchParentSize())
        if (tired) Image(
            painterResource(R.drawable.art_unava), contentDescription = null, contentScale = ContentScale.Crop, alpha = 0.8f,
            modifier = Modifier.matchParentSize().padding(1.5.dp).clip(RoundedCornerShape(2.dp))
        )
        if (tired) FatigueMiniFrame(Modifier.matchParentSize().graphicsLayer { scaleX = 1.1f; scaleY = 1.07f })
        Canvas(Modifier.matchParentSize()) {
            val r = CornerRadius(2.5.dp.toPx())
            if (count <= 0) {
                return@Canvas
            }
            // 1 karta = žádná vrstva navíc, plný balíček = 6 vrstev; hromádka se rozšiřuje dolů a ke kraji
            val layers = ((count - 1 + 7) / 8).coerceIn(0, 6)
            val step = 1.1.dp.toPx(); val side = (if (isPlayer) -0.55f else 0.55f).dp.toPx()
            for (k in 3 downTo 1) drawRoundRect(
                Color.Black.copy(alpha = 0.16f),
                topLeft = Offset(side * layers - k.dp.toPx(), step * layers + 2.dp.toPx() - k.dp.toPx()),
                size = Size(size.width + 2 * k.dp.toPx(), size.height + 2 * k.dp.toPx()),
                cornerRadius = CornerRadius(r.x + k.dp.toPx())
            )
            for (l in layers downTo 1) {
                val o = Offset(side * l, step * l)
                drawRoundRect(if (l % 2 == 0) Color(0xFF1E1A17) else Color(0xFF574F46), o, size, r)
                drawRoundRect(Color.Black.copy(alpha = 0.8f), o, size, r, style = Stroke(0.6.dp.toPx()))
            }
        }
        if (count > 0) CardBackArt(backResId, Modifier.matchParentSize())
        // Počet karet – kroužek na spodním rohu směrem ke středu bojiště
        Box(
            Modifier
                .align(if (isPlayer) Alignment.BottomEnd else Alignment.BottomStart)
                .offset(x = if (isPlayer) 10.dp else (-10).dp, y = 6.dp)
                .size(20.dp)
                .drawBehind {
                    val rr = size.minDimension / 2
                    drawCircle(Color.Black.copy(alpha = 0.6f), rr + 1.dp.toPx(), center + Offset(0f, 1.dp.toPx()))
                    bronzeRing(center, rr, 1.8.dp.toPx())
                    drawCircle(Color(0xFF14100F), rr - 1.8.dp.toPx(), center)
                },
            contentAlignment = Alignment.Center
        ) {
            Text(if (tired) "−$fatigueNext" else "$count", maxLines = 1, softWrap = false,
                style = arenaText(10.sp, if (tired) Color(0xFFFF6A55) else ObsText, FontWeight.ExtraBold))
        }
    }
}

/** Řada pod deskou surovin: lišta s rukou a pasivkami na straně portrétu, balíček na vnitřní straně. */
@Composable
private fun ArenaUnderPanel(
    deckSize: Int, @DrawableRes cardBackResId: Int,
    handSize: Int, maxHand: Int, passives: List<PassiveAbility>, isPlayer: Boolean,
    auras: List<Aura> = emptyList(),
    tickSeq: Int = -1, ticks: List<String> = emptyList(),
    glowAuras: Boolean = false,
    fatigueNext: Int = 0
) {
    Row(
        Modifier.width(ARENA_RES_CELL_W * 4).padding(top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        val plate = Modifier.padding(top = STAT_PLATE_GAP - 12.dp, start = 10.dp, end = 10.dp)
        val deck  = Modifier.padding(horizontal = 6.dp)
        // Pod lištou odznaky trvajících efektů (aury) s počtem zbývajících kol
        if (isPlayer) {
            Column(plate) {
                ArenaStatLine(handSize, maxHand, passives, alignEnd = false)
                AuraBadges(auras, Modifier.padding(top = 5.dp).tutorialGlow(glowAuras, corner = 22.dp), tickSeq = tickSeq, ticks = ticks, isPlayer = true)
            }
            ArenaDeck(deckSize, cardBackResId, true, deck, fatigueNext)
        } else {
            ArenaDeck(deckSize, cardBackResId, false, deck, fatigueNext)
            Column(plate, horizontalAlignment = Alignment.End) {
                ArenaStatLine(handSize, maxHand, passives, alignEnd = true)
                AuraBadges(auras, Modifier.padding(top = 5.dp), alignEnd = true, tickSeq = tickSeq, ticks = ticks, isPlayer = false)
            }
        }
    }
}

/** Můj roh (vlevo nahoře): portrét se jmenovkou, vpravo suroviny a pod nimi balíček / ruka. */
@Composable
fun ArenaPlayerCorner(
    state: PlayerState, avatar: String, name: String, active: Boolean,
    deckSize: Int, maxHand: Int, passives: List<PassiveAbility>,
    modifier: Modifier = Modifier,
    /** Karta, kterou hráč právě zkoumá nebo táhne – její surovina se v panelu zvýrazní. */
    inspected: Card? = null,
    /** Prapor za portrétem (Profil → Vzhled → Prapor). */
    bannerSkin: String = playerBannerSkin(),
    /** Tutoriál: co v rohu svítí zlatě (zásoby, doly, aury). */
    tutorialTargets: Set<TutTarget> = emptySet()
) {
    Row(modifier, verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box {
            ArenaBanner(bannerSkinDrawable(bannerSkin), mirrored = false, modifier = Modifier.align(Alignment.TopCenter))
            ArenaPortrait(avatar, name, isPlayer = true, active = active)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ArenaResources(
                state,
                isPlayer   = true,
                highlight  = inspected?.costType,
                affordable = inspected == null || inspected.isXCost ||
                             (state.resources[inspected.costType] ?: 0) >= inspected.effectiveCost,
                modifier   = Modifier.arenaTablet(),
                glowAmounts = TutTarget.RES_AMOUNTS in tutorialTargets,
                glowMines   = TutTarget.RES_MINES in tutorialTargets,
            )
            ArenaUnderPanel(deckSize, playerCardBackResId(), state.hand.size, maxHand, passives, isPlayer = true, auras = state.auras, fatigueNext = state.fatigueNext,
                            tickSeq = state.auraTickSeq, ticks = state.lastAuraTick,
                            glowAuras = TutTarget.AURAS in tutorialTargets)
        }
    }
}

/** Roh soupeře (vpravo nahoře): zrcadlo mého rohu. */
@Composable
fun ArenaOpponentCorner(
    state: PlayerState, avatar: String, name: String, active: Boolean,
    deckSize: Int, maxHand: Int, @DrawableRes cardBackResId: Int, passives: List<PassiveAbility>,
    modifier: Modifier = Modifier,
    /** Prapor soupeře za portrétem (zrcadlený). */
    bannerSkin: String = "banner_red"
) {
    Row(modifier, verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ArenaResources(state, isPlayer = false, modifier = Modifier.arenaTablet())
            ArenaUnderPanel(deckSize, cardBackResId, state.hand.size, maxHand, passives, isPlayer = false, auras = state.auras, fatigueNext = state.fatigueNext,
                            tickSeq = state.auraTickSeq, ticks = state.lastAuraTick)
        }
        Box {
            ArenaBanner(bannerSkinDrawable(bannerSkin), mirrored = true, modifier = Modifier.align(Alignment.TopCenter))
            ArenaPortrait(avatar, name, isPlayer = false, active = active)
        }
    }
}

// ─── Životy hradu a hradby ────────────────────────────────────────────────────

/**
 * Medailon životů pod patou hradu / hradby: bronzový prstenec, obsidiánový střed, číslo v barvě
 * strany, pod ním cíl (výhra / maximum hradby).
 * Visí celý pod stavbou – nic z ní nezakrývá.
 */
@Composable
internal fun ArenaHpMedallion(
    value: Int, max: Int?, isPlayer: Boolean,
    size: Dp, modifier: Modifier = Modifier
) {
    val side = arenaSideColor(isPlayer)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val c = center
            val r = this.size.minDimension / 2 - 1.dp.toPx()
            drawCircle(Color.Black.copy(alpha = 0.55f), r + 1.dp.toPx(), c + Offset(0f, 2.dp.toPx()))
            bronzeRing(c, r, 3.dp.toPx())
            val ri = r - 3.dp.toPx()
            drawCircle(Brush.radialGradient(listOf(Color(0xFF2E2529), Color(0xFF0B090B)), center = c - Offset(0f, ri * 0.3f), radius = ri * 1.3f), ri - 0.5f, c)
            drawCircle(Brush.radialGradient(listOf(side.copy(alpha = 0.22f), Color.Transparent), c, ri), ri, c)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Změna životů: číslo poskočí (letící rozdíl už ukazuje HpFloats nad stavbou)
            val bump = remember { Animatable(1f) }
            var prev by remember { mutableIntStateOf(value) }
            LaunchedEffect(value) {
                if (value != prev) {
                    prev = value
                    bump.snapTo(1.35f)
                    bump.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f))
                }
            }
            Text(
                "$value", style = arenaText((size.value * 0.36f).sp, side, FontWeight.ExtraBold),
                modifier = Modifier.graphicsLayer { scaleX = bump.value; scaleY = bump.value }
            )
            if (max != null) Text("/$max", style = arenaText((size.value * 0.18f).sp, ObsTextMuted))
        }
    }
}

// ─── Ruka soupeře: rub karty ──────────────────────────────────────────────────

/** Celý rub karty (ne výřez jako [CardBackMini]) s tmavou linkou a stínem – pro vějíř soupeře. */
@Composable
internal fun ArenaCardBack(@DrawableRes resId: Int, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier
            .drawBehind {
                drawRoundRect(Color.Black.copy(alpha = 0.45f), Offset(0f, 3.dp.toPx()), size, CornerRadius(5.dp.toPx()))
            }
            .clip(shape)
    ) {
        CardBackArt(resId, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().drawBehind {
            drawRoundRect(Color.Black.copy(alpha = 0.7f), style = Stroke(1.dp.toPx()), cornerRadius = CornerRadius(4.dp.toPx()))
        })
    }
}

// ─── Ovládání ─────────────────────────────────────────────────────────────────

/**
 * Tlačítko z textury (kámen v bronzovém rámu, ComfyUI): při stisku se zmáčkne a ztmavne,
 * vypnuté / neaktivní je ztlumené. Obsah (text, ikona) se kreslí doprostřed.
 */
@Composable
private fun ArenaTexturedButton(
    @DrawableRes res: Int,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    dim: Boolean = false,
    overlay: (androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val painter = painterResource(res)
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) 0.94f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 900f), label = "texPress"
    )
    Box(
        modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .drawBehind {
                // měkký stín pod tlačítkem
                translate(top = 3.dp.toPx()) {
                    with(painter) { draw(size, alpha = 0.55f, colorFilter = ColorFilter.tint(Color.Black)) }
                }
                with(painter) {
                    draw(size, colorFilter = if (dim) ColorFilter.tint(Color(0xFF8A8A8A), androidx.compose.ui.graphics.BlendMode.Modulate) else null)
                }
                overlay?.invoke(this)
                if (pressed) with(painter) { draw(size, alpha = 0.25f, colorFilter = ColorFilter.tint(Color.Black)) }
            }
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** Ikona menu: tři bronzové čárky (kreslené, ne znak písma). */
@Composable
private fun MenuBarsIcon(color: Color) {
    Canvas(Modifier.size(width = 16.3.dp, height = 12.2.dp)) {
        val t = 1.9.dp.toPx()
        for (i in 0..2) {
            val y = t / 2 + i * (size.height - t) / 2
            drawLine(Color.Black.copy(alpha = 0.6f), Offset(0f, y + 1.dp.toPx()), Offset(size.width, y + 1.dp.toPx()), t, cap = StrokeCap.Round)
            drawLine(color, Offset(0f, y), Offset(size.width, y), t, cap = StrokeCap.Round)
        }
    }
}

/**
 * Kamenná zeď dole přes celou šířku. Posunutá o 14 dp níž (horní hrana nesmí zakrývat medailony
 * hradu a hradby) a oříznutá na herní plochu: na tabletu by jinak přečnívala
 * do černého pruhu, byla by vyšší než na telefonu a tlačítka by neseděla na jejím středu.
 */
@Composable
fun ArenaStoneEdge() {
    Box(Modifier.fillMaxSize().clipToBounds()) {
        Image(
            painter            = painterResource(R.drawable.arena_stone_edge),
            contentDescription = null,
            modifier           = Modifier.align(Alignment.BottomCenter).fillMaxWidth().offset(y = 14.dp),
            contentScale       = ContentScale.FillWidth
        )
    }
}

/** Menu, log a zprávy přátelům s počtem nepřečtených (vlevo dole; log = otevřená kniha): kulatá kamenná tlačítka v bronzovém prstenci. */
@Composable
fun ArenaMenuButtons(onMenu: () -> Unit, onLog: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        ArenaTexturedButton(R.drawable.arena_btn_round, onMenu, Modifier.size(50.dp)) {
            MenuBarsIcon(BronzeLight)
        }
        ArenaTexturedButton(R.drawable.arena_btn_round, onLog, Modifier.size(50.dp)) {
            Image(painterResource(R.drawable.fx_kniha), contentDescription = LocalStrings.current.gameLog, modifier = Modifier.width(27.dp), contentScale = ContentScale.FillWidth)
        }
        if (FriendsLink.chatOn && FriendsLink.friends.isNotEmpty()) Box {
            ArenaTexturedButton(R.drawable.arena_btn_round, { FriendsLink.openFromMatch() }, Modifier.size(50.dp)) {
                Image(painterResource(R.drawable.fx_chat), contentDescription = LocalStrings.current.chatPick, modifier = Modifier.width(25.dp), contentScale = ContentScale.FillWidth)
            }
            UnreadBadge(FriendsLink.unread, Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp))
        }
    }
}

/**
 * Konec tahu (vpravo dole) – zároveň ukazatel, kdo je na tahu (jako v HS): kamenná deska
 * v bronzovém rámu (arena_btn_end). Na mém tahu střed zevnitř žhne jantarem (pulzuje, bez
 * hratelné karty výrazněji) a nápis je zlatý; na tahu soupeře ztmavlá deska a tlumený nápis.
 */
@Composable
fun ArenaEndTurnButton(
    label: String, active: Boolean, glow: Color,
    onClick: (() -> Unit)?, modifier: Modifier = Modifier,
    /** Hráč už nemá co zahrát → tlačítko výrazněji pulzuje (napověda jako v HS). */
    hint: Boolean = false
) {
    // Pulz jen na mém tahu – na tahu soupeře by nekonečná animace jen pálila snímky
    val pulseSt = if (active) rememberInfiniteTransition(label = "endTurnGlow").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (hint) 700 else 1400), RepeatMode.Reverse), label = "pulse"
    ) else null
    val glowA by androidx.compose.animation.core.animateFloatAsState(
        if (!active) 0f else if (hint) 1f else 0.8f, tween(300), label = "glowA"
    )
    val btnW = 172.dp; val btnH = 52.dp
    // Pevný rozměr v obou stavech – tlačítko se při střídání tahů neposouvá
    // +5 dp: střed desky sedí na středu kamenné zdi, v lince s tlačítky menu a log
    Box(modifier.offset(y = 5.dp).size(width = 196.dp, height = 78.dp), contentAlignment = Alignment.Center) {
        // Vnější záře: měkká elipsa za deskou (vlastní vrstva – pulz nepřekresluje okolí)
        Canvas(Modifier.matchParentSize().graphicsLayer()) {
            if (glowA <= 0.01f) return@Canvas
            val pulse = pulseSt?.value ?: 0f
            val rx = size.width / 2f; val ry = size.height / 2f
            scale(scaleX = 1f, scaleY = ry / rx, pivot = center) {
                drawCircle(
                    Brush.radialGradient(
                        0f to glow.copy(alpha = glowA * (0.60f + 0.30f * pulse)),
                        0.62f to glow.copy(alpha = glowA * (0.30f + 0.20f * pulse)),
                        1f to Color.Transparent,
                        center = center, radius = rx
                    ),
                    radius = rx, center = center
                )
            }
        }
        ArenaTexturedButton(
            R.drawable.arena_btn_end,
            onClick = onClick,
            modifier = Modifier.size(btnW, btnH),
            dim = !active,
            overlay = {
                if (glowA > 0.01f) {
                    // jantarové žhnutí uvnitř kamenného pole (rám zůstává tmavý)
                    val pulse = pulseSt?.value ?: 0f
                    val c = center
                    val rx = size.width * 0.44f
                    scale(scaleX = 1f, scaleY = (size.height * 0.36f) / rx, pivot = c) {
                        drawCircle(
                            Brush.radialGradient(
                                0f to Color(0xFFFFB04A).copy(alpha = glowA * (0.85f + 0.15f * pulse)),
                                0.55f to Color(0xFFE07A20).copy(alpha = glowA * (0.50f + 0.25f * pulse)),
                                1f to Color.Transparent,
                                center = c, radius = rx
                            ),
                            radius = rx, center = c,
                            blendMode = androidx.compose.ui.graphics.BlendMode.Screen
                        )
                    }
                }
            }
        ) {
            Text(
                label.uppercase(), maxLines = 1,
                style = obsLabelStyle(13.sp, if (active) Color(0xFFFFE2A8) else ObsTextMuted, 0.8.sp)
                    .copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, Offset(0f, 2f), 6f))
            )
        }
    }
}

// ─── Zpětná vazba ─────────────────────────────────────────────────────────────

/** Zelená pro přírůstek dolu – na obsidiánu čitelná, jasně jiná než barvy surovin. */
private val MineIncome = Color(0xFF8EDC6A)

/**
 * Číslo, které při změně poskočí a vypustí letící rozdíl (+N zeleně / −N rudě) – hráč hned
 * vidí, co mu karta nebo soupeř vzal a přidal (jako v Arcomage).
 */
@Composable
private fun ValueWithDelta(value: Int, style: TextStyle, centered: Boolean = false) {
    var prev by remember { mutableIntStateOf(value) }
    val floats = remember { mutableStateListOf<Pair<Long, Int>>() }
    val bump = remember { Animatable(1f) }
    LaunchedEffect(value) {
        val d = value - prev
        prev = value
        if (d != 0) {
            // Suroviny se přičítají po žetonech (BattleFxHost.shownRes) – rozdíly stejného
            // znaku v rychlém sledu se sčítají do jednoho letícího „+N“, ne řada „+1“.
            val now = System.nanoTime()
            val li = floats.lastIndex
            if (li >= 0 && (floats[li].second > 0) == (d > 0) && now - floats[li].first < 1_100_000_000L)
                floats[li] = floats[li].first to floats[li].second + d
            else floats.add(now to d)
            bump.snapTo(1.4f)
            bump.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f))
        }
    }
    // Pevná šířka (dvě číslice) a číslice stejné šířky – hodnota ani při změně (9 → 10) ani
    // při letícím rozdílu neuhne do strany. Rozdíl je ve vrstvě nulové velikosti, rozměry nemění.
    Box(
        Modifier.width(if (centered) ARENA_RES_CELL_W else 26.dp),
        contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart
    ) {
        Text(
            "$value", style = style.copy(fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false,
            modifier = Modifier.graphicsLayer {
                scaleX = bump.value; scaleY = bump.value
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (centered) 0.5f else 0f, 0.5f)
            }
        )
        Box(Modifier.size(0.dp).align(if (centered) Alignment.Center else Alignment.CenterStart)) {
            floats.forEach { (id, d) ->
                key(id) { DeltaFloat(d, if (centered) 15.dp else 24.dp) { floats.removeAll { it.first == id } } }
            }
        }
    }
}

@Composable
internal fun DeltaFloat(delta: Int, shift: Dp, onDone: () -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(1300, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
        onDone()
    }
    Text(
        if (delta > 0) "+$delta" else "−${-delta}",
        style = arenaText(13.sp, if (delta > 0) MineIncome else Color(0xFFFF6A5E), FontWeight.ExtraBold),
        maxLines = 1,
        modifier = Modifier
            .wrapContentSize(unbounded = true)
            .graphicsLayer {
                translationX = shift.toPx()   // vedle hodnoty (vrstva nulové velikosti)
                translationY = -(6.dp.toPx() + 20.dp.toPx() * p.value)
                alpha = if (p.value < 0.7f) 1f else 1f - (p.value - 0.7f) / 0.3f
            }
    )
}

/**
 * Nápověda při tažení karty: kam ji pustit. Nad slotem uprostřed rámeček (zlatý = zahraje se,
 * rudý = nemáš suroviny), u obou krajů po celé výšce rudá záře pro zahození (šedá, když už jsi v tomto kole zahodil).
 * Nemá gesta – dotyky jdou skrz.
 */
@Composable
fun ArenaDragHints(canDiscard: Boolean, modifier: Modifier = Modifier) {
    val flight = LocalFlightOverlay.current ?: return
    val ghost  = flight.dragGhost
    var last by remember { mutableStateOf<DragGhost?>(null) }
    if (ghost != null) SideEffect { last = ghost }
    val shown by androidx.compose.animation.core.animateFloatAsState(if (ghost != null) 1f else 0f, tween(160), label = "dragHints")
    val g = ghost ?: last
    // Bez předčasného return – ten v tomto souboru rozbil vykreslení nápisu tahu
    if (g != null && shown >= 0.01f) DragHintsContent(flight, g, shown, canDiscard, modifier)
}

@Composable
private fun DragHintsContent(flight: FlightOverlayState, g: DragGhost, shown: Float, canDiscard: Boolean, modifier: Modifier) {
    val s = LocalStrings.current
    val pulse by rememberInfiniteTransition(label = "dropPulse").animateFloat(
        0f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "p"
    )
    var origin by remember { mutableStateOf(Offset.Zero) }
    val inPlay = g.zone == DragZone.PLAY
    val inDisc = g.zone == DragZone.DISCARD
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            .graphicsLayer { alpha = shown }
    ) {
        // ── Cíl: místo zahrané karty uprostřed – stejné světlo zpod okrajů jako u karet v ruce ──
        flight.target?.let { t ->
            val glow by androidx.compose.animation.core.animateFloatAsState(if (inPlay) 1f else 0.3f, tween(180), label = "dropGlow")
            Box(
                Modifier
                    .offset { IntOffset((t.left - origin.x).roundToInt(), (t.top - origin.y).roundToInt()) }
                    .size(with(density) { t.width.toDp() }, with(density) { t.height.toDp() })
                    // jen kolem místa: vrchní odhozenou kartu světlo nepřekryje
                    .drawWithContent {
                        val hole = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(Offset.Zero, size), CornerRadius(4.dp.toPx()))) }
                        clipPath(hole, androidx.compose.ui.graphics.ClipOp.Difference) { this@drawWithContent.drawContent() }
                    }
                    .cardGlow(if (inPlay && !g.playable) CardLight.Discard else CardLight.Playable) { glow * (0.78f + 0.22f * pulse) }
            )
        }
        // ── Zahození: rudá záře po celé výšce obou krajů, silnější na straně, kde karta právě je.
        //    Když už zahodit nejde, je šedá a karta se vrátí do ruky. ──
        val discCol = if (canDiscard) Color(0xFFD23C2E) else Color(0xFF6E6A66)
        Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight()) {
            val w = size.width * DISCARD_SIDE
            val cardLeft = g.rect.center.x - origin.x < size.width / 2f
            for (left in listOf(true, false)) {
                val a = if (inDisc && left == cardLeft) 0.55f + 0.12f * pulse else 0.22f
                val x = if (left) 0f else size.width
                drawRect(
                    Brush.horizontalGradient(
                        0f to discCol.copy(alpha = a), 0.45f to discCol.copy(alpha = a * 0.45f), 1f to Color.Transparent,
                        startX = x, endX = if (left) w else size.width - w
                    ),
                    Offset(if (left) 0f else size.width - w, 0f), Size(w, size.height)
                )
            }
        }
        // Co se stane po puštění (nebo kam táhnout) – destička u tažené karty. Dole u počtu karet ji
        // zakrývala ruka hráče; při návratu karty do ruky už se neukazuje.
        val label: Pair<String, Color>? = when {
            g.land > 0f          -> null
            inPlay && g.playable -> s.arenaDropPlay to BronzeText
            inPlay               -> s.arenaNoResources to Color(0xFFFF8A7E)
            inDisc && canDiscard -> s.arenaDropDiscard to Color(0xFFFFB0A4)
            canDiscard           -> s.arenaDragDiscard to Color(0xFFFFC2B8)
            else                 -> s.arenaDiscardUsed to ObsTextMuted
        }
        if (label != null) Box(
            Modifier
                .layout { m, c ->
                    val p = m.measure(androidx.compose.ui.unit.Constraints(maxWidth = c.maxWidth))
                    val card = g.rect.translate(-origin.x, -origin.y)
                    val gap  = 8.dp.toPx()
                    val above = card.top - gap - p.height
                    // Nad kartou; u horního okraje vedle ní na straně ke středu (pod kartou je prst)
                    val fits = above >= 4.dp.toPx()
                    val x = when {
                        fits                              -> card.center.x - p.width / 2f
                        card.center.x < c.maxWidth / 2f   -> card.right + gap
                        else                              -> card.left - gap - p.width
                    }
                    val y = if (fits) above else card.top + gap
                    layout(c.maxWidth, c.maxHeight) {
                        p.place(
                            x.roundToInt().coerceIn(0, (c.maxWidth - p.width).coerceAtLeast(0)),
                            y.roundToInt().coerceIn(0, (c.maxHeight - p.height).coerceAtLeast(0))
                        )
                    }
                }
                .height(26.dp)
                .forgedPlate()
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label.first, maxLines = 1, softWrap = false, style = obsLabelStyle(11.sp, label.second, 0.8.sp))
        }
    }
}

/**
 * Nápis „Váš tah“ přes střed bojiště na začátku mého tahu (jako v HS): tmavý pruh s bronzovými
 * linkami, text Cinzelem dosedne ze zvětšení, chvíli drží a zmizí. [trigger] > 0 = ukázat.
 */
/** Celá doba banneru „Tvůj tah“ (náběh 200 + drží 900 + zmizení 420 ms) – aury začnou až po něm. */
const val TURN_BANNER_MS = 1520L

@Composable
fun ArenaTurnBanner(trigger: Int, text: String, modifier: Modifier = Modifier) {
    val a  = remember { Animatable(0f) }
    val sc = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        launch { sc.snapTo(1.35f); sc.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 260f)) }
        a.snapTo(0f)
        a.animateTo(1f, tween(200))
        delay(900)
        a.animateTo(0f, tween(420))   // součet = TURN_BANNER_MS
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(70.dp)
            .graphicsLayer { alpha = a.value }
            .drawBehind {
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f), Color.Black.copy(alpha = 0.78f), Color.Transparent)))
                val len = size.width * 0.74f
                for (y in listOf(1.dp.toPx(), size.height - 1.dp.toPx())) translate(size.width * 0.13f, 0f) { drawBronzeLine(len, y, 1f) }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text.uppercase(),
            style = obsLabelStyle(30.sp, BronzeText, 8.sp).copy(shadow = Shadow(Color.Black, Offset(0f, 3f), 8f)),
            modifier = Modifier.graphicsLayer { scaleX = sc.value; scaleY = sc.value }
        )
    }
}
