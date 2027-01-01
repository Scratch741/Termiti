package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.termiti.BuildConfig
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity

// Paleta barev → GameColors.kt

/**
 * Úvod menu jen jednou za běh aplikace. Fáze se počítá z času od začátku úvodu ([menuIntroStartNs],
 * pro celý proces), ne z animací vázaných na obrazovku: po spuštění Android přepne na šířku
 * a aktivitu vytvoří znovu – dřív se úvod rozběhl v první (neviditelné) verzi a ve viditelné
 * už byl „přehraný“. Začátek se nastaví až v prvním snímku na šířku. Při návratu z jiné
 * obrazovky je úvod dávno hotový a menu se ukáže hned.
 */
private var menuIntroStartNs = -1L
private const val MENU_INTRO_LEN = 3.4f

/** Měkké dobrzdění nájezdu nápisu (ease-out quint): rychle se rozjede, dlouho a jemně dosedá. */
private val MenuIntroEasing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** Průběh 0..1 úseku úvodu od [start] s délkou [len] (s), s křivkou [easing]. */
private fun introPhase(t: Float, start: Float, len: Float, easing: androidx.compose.animation.core.Easing = FastOutSlowInEasing): Float =
    easing.transform(((t - start) / len).coerceIn(0f, 1f))

@Composable
fun MenuScreen(
    onPlay: () -> Unit,
    onBuildDeck: () -> Unit,
    onMultiplayer: () -> Unit,
    onProfile: () -> Unit,
    onShop: () -> Unit,
    onFriends: () -> Unit,
    onSettings: () -> Unit
) {
    val s = LocalStrings.current

    // Úvod (sekundy od začátku): nápis DARKMAGE se snese nad kápi (0,7 s + 2,2 s), volby se vynoří
    // (1,8 s + 1,4 s); truhla vlevo dole se otevře a zůstane otevřená (1,2 s + 0,45 s), pak se vpravo dole
    // otočí kolo (1,85 s + 1,3 s). Klepnutí kamkoli úvod přeskočí.
    val introT = remember {
        mutableFloatStateOf(if (menuIntroStartNs < 0) 0f else (System.nanoTime() - menuIntroStartNs) / 1e9f)
    }
    val scope = rememberCoroutineScope()
    fun titleIn()   = introPhase(introT.floatValue, 0.7f, 2.2f, MenuIntroEasing)
    fun reveal()    = introPhase(introT.floatValue, 1.8f, 1.4f)
    fun chestOpen() = introPhase(introT.floatValue, 1.2f, 0.45f)   // po úvodu zůstává otevřená
    fun gearTurn()  = introPhase(introT.floatValue, 1.85f, 1.3f)
    // Jen ano/ne – čtení času přímo by přepočítávalo celé menu v každém snímku úvodu
    val introRunning by remember { derivedStateOf { introT.floatValue < MENU_INTRO_LEN } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val W = maxWidth
        val H = maxHeight
        val landscape = W > H
        LaunchedEffect(landscape) {
            if (!landscape) return@LaunchedEffect
            if (menuIntroStartNs < 0) menuIntroStartNs = System.nanoTime()
            while (introT.floatValue < MENU_INTRO_LEN) withFrameNanos {
                introT.floatValue = (System.nanoTime() - menuIntroStartNs) / 1e9f
            }
        }

        // ── Pozadí ────────────────────────────────────────────────────────────
        MenuBackground()

        // Hráč, zlato a suroviny jsou v Profilu a v Obchodu; úvodní obrazovka má jen volby a dvě ikony dole
        val centerW  = minOf(W * 0.46f, H * 1.0f)
        val iconSize = H * 0.135f

        // Bez statusBars/navigationBars paddingu: hra je přes celou obrazovku, ale při startu systémové
        // lišty chvíli svítí a padding by po jejich skrytí obsah posunul (viditelné „doskočení“).
        Column(
            modifier            = Modifier
                .align(Alignment.Center).width(centerW)
                // Úvod: volby se pomalu vynoří
                .graphicsLayer { alpha = reveal(); translationY = (1f - reveal()) * 10.dp.toPx() },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(menuTitleSpace(centerW) + H * 0.10f))
            // Volby jako nápisy (bez desek), aby byl mág v pozadí vidět; začínají až pod očima v kápi
            val optW = centerW * 0.95f
            Column(Modifier.menuVeil(), horizontalAlignment = Alignment.CenterHorizontally) {
                MenuTextOption(s.play, H, optW, primary = true, onClick = onPlay)
                MenuOptionDivider(centerW * 0.55f)
                MenuTextOption(s.multiplayer, H, optW, onClick = onMultiplayer)
                MenuOptionDivider(centerW * 0.55f)
                MenuTextOption(s.buildDeck, H, optW, onClick = onBuildDeck)
                MenuOptionDivider(centerW * 0.55f)
                MenuTextOption(s.profile, H, optW, onClick = onProfile)
            }
        }

        // Úvod: truhla se otevře, kolo se otočí
        Box(Modifier.align(Alignment.BottomStart).padding(start = H * 0.04f, bottom = H * 0.03f)) {
            IconMenuButton(imageRes = R.drawable.button_3, label = s.shop, size = iconSize,
                overlay = { MedallionLayer(R.drawable.menu_icon_chest_open, alpha = { chestOpen() }) }, onClick = onShop)
        }
        // Přátelé vlevo od nastavení, v jedné lince; zelený odznak = přátelé online, červený = čekající žádosti
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = H * 0.04f, bottom = H * 0.03f),
            horizontalArrangement = Arrangement.spacedBy(H * 0.035f), verticalAlignment = Alignment.Bottom
        ) {
            Box {
                IconMenuButton(imageRes = R.drawable.button_9, label = s.frTitle, size = iconSize, onClick = onFriends)
                // Stejné kameny jako cena na kartách: zelený = přátelé online, červený = čekající žádosti a nepřečtené zprávy
                val online = FriendsLink.friends.count { it.status != FriendStatus.OFFLINE }
                val asks   = FriendsLink.requests.size + FriendsLink.unread
                val ctx    = androidx.compose.ui.platform.LocalContext.current.applicationContext
                if (online > 0) GemNumber("$online", androidx.compose.ui.graphics.ImageBitmap.imageResource(R.drawable.fx_kamen_zeleny), iconSize * 0.44f, Modifier.align(Alignment.TopStart).offset(x = -iconSize * 0.06f, y = -iconSize * 0.06f))
                if (asks > 0) GemNumber(if (asks > 9) "9+" else "$asks", remember { costBadgeBitmap(ctx, R.drawable.card_frame_attack) }, iconSize * 0.44f, Modifier.align(Alignment.TopEnd).offset(x = iconSize * 0.06f, y = -iconSize * 0.06f))
            }
            IconMenuButton(imageRes = R.drawable.button_5, label = s.settings, size = iconSize,
                overlay = { MedallionLayer(R.drawable.menu_icon_gear_disk, alpha = { if (gearTurn() in 0.001f..0.999f) 1f else 0f }, rotation = { gearTurn() * 360f }, pivotTexX = 74f, pivotTexY = 52.5f) },
                onClick = onSettings)
        }

        // ── Nápis DARKMAGE nad kápí mága (pevně podle pozadí) ─────────────────
        // Úvod: sjede svisle od horního okraje obrazovky na své místo
        MenuTitle(centerW, W, H, enter = { titleIn() })

        // Během úvodu: klepnutí kamkoli zobrazí menu hned (nespustí žádné tlačítko)
        if (introRunning) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) { menuIntroStartNs = System.nanoTime() - 100_000_000_000L; introT.floatValue = 100f }
            )
        }

        // Verze dole uprostřed (v rozích jsou ikony)
        Text(
            text     = "v${BuildConfig.VERSION_NAME}",
            color    = TextPrimary.copy(alpha = 0.75f),
            fontFamily = ObsNum, fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
        )
    }
}

// ── Rohy obrazovek menu ───────────────────────────────────────────────────────

/** Zpět vlevo nahoře – na všech obrazovkách menu stejně velké a na stejném místě. */
@Composable
internal fun BoxScope.MenuBack(H: Dp, label: String = LocalStrings.current.back, onBack: () -> Unit) {
    ObsButton(
        text     = label,
        modifier = Modifier.align(Alignment.TopStart).padding(start = 40.dp, top = H * 0.045f).width(96.dp).height(34.dp),
        fontSize = 12.sp,
        onClick  = onBack
    )
}

/** Zlato, drahokamy a prach hráče na desce vpravo nahoře (Profil a Obchod). */
@Composable
internal fun BoxScope.MenuWallet(profile: PlayerProfile, H: Dp) {
    @Composable
    fun line(@DrawableRes icon: Int, value: Int, color: Color) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(15.dp))
            Text("$value", color = color, fontFamily = ObsNum, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
    Column(
        Modifier.align(Alignment.TopEnd).padding(end = 40.dp, top = H * 0.045f)
            .forgedPanel().padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        line(R.drawable.goldcoin_icon, profile.gold, Gold)
        line(R.drawable.diamond_icon, profile.gems, Color(0xFF7EC8E3))
        line(R.drawable.dust_icon, profile.dust, Color(0xFFB39DDB))
    }
}

// ── Ikonkové tlačítko ─────────────────────────────────────────────────────────

@Composable
fun IconMenuButton(
    @DrawableRes imageRes: Int,
    label: String,
    size: Dp,
    /** Vrstva přes medailon (animace v úvodu menu: truhla, kolo, dveře – viz [MedallionLayer]). */
    overlay: @Composable BoxScope.() -> Unit = {},
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(size * 0.03f)
    ) {
        // Obrázek 662×107 (AR=6.19), centroid ikony na x=12.5% šířky.
        // requiredHeight/Width obejde omezení Boxu → obraz se renderuje v plné šířce.
        // offset(x = -0.27×size) posune tak, aby ikona byla přesně uprostřed kruhu.
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .clickable { SoundManager.playMenuTap(); onClick() }
        ) {
            Image(
                painter            = painterResource(imageRes),
                contentDescription = label,
                modifier           = Modifier
                    .requiredHeight(size)
                    .requiredWidth(size * 6.19f)
                    .offset(x = -(size * -2.4f)),
                contentScale       = ContentScale.FillBounds
            )
            overlay()
        }
        Text(
            label,
            color         = TextPrimary.copy(alpha = 0.9f),
            style         = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 8f)),
            fontFamily = ObsNum, fontSize      = (size.value * 0.20f).sp,
            fontWeight    = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}

// ── Tlačítko menu ─────────────────────────────────────────────────────────────

private val MenuEmber = Color(0xFFE8A83A)


// ── Menu „jen nápisy“ (varianta B, 2026-11-23) ───────────────────────────────
// Volby bez desek: mág v pozadí zůstává celý vidět. Nápis v Cinzelu s tmavým obrysem,
// mezi volbami bronzová linka.

/**
 * Tmavý oválný závoj za seznamem voleb, aby byl text čitelný i přes světlé plameny.
 * Kreslí se i mimo hranice prvku a do stran mizí.
 */
internal fun Modifier.menuVeil(): Modifier = drawBehind {
    val r = size.height * 0.62f
    scale(scaleX = size.width / size.height * 0.95f, scaleY = 1f, pivot = center) {
        drawCircle(
            Brush.radialGradient(
                0f to Color(0xB0060406), 0.55f to Color(0x80060406), 1f to Color.Transparent,
                center = center, radius = r
            ),
            radius = r, center = center
        )
    }
}

/** Kulatý bronzový otazník (pravidla režimu) – větší dotyková plocha než kresba. */
@Composable
internal fun MenuHelpBadge(size: Dp, onClick: () -> Unit) {
    Box(
        Modifier
            .requiredSize(size * 1.6f)
            .clickable(remember { MutableInteractionSource() }, indication = null) { SoundManager.playMenuTap(); onClick() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(size).drawBehind {
                val r = this.size.minDimension / 2f
                drawCircle(Color.Black.copy(alpha = 0.85f), r)
                val w = 1.5.dp.toPx()
                drawCircle(Brush.verticalGradient(listOf(BronzeLight, BronzeDark)), r - w / 2f - 1f, style = Stroke(w))
                drawCircle(Color(0xFF141012), r - w - 1.5f)
            },
            contentAlignment = Alignment.Center
        ) {
            Text(
                "?",
                style = TextStyle(
                    fontFamily = CinzelBold,
                    fontWeight = FontWeight.Bold,
                    fontSize   = (size.value * 0.6f).sp,
                    brush      = Brush.verticalGradient(TitleGold)
                )
            )
        }
    }
}

/** Oddělovač mezi volbami: bronzová linka mizející do stran s kosočtverečkem uprostřed. */
@Composable
internal fun MenuOptionDivider(width: Dp) {
    BronzeDivider(Modifier.width(width), alpha = 0.6f)
}

/** Text vedlejších voleb menu: světlejší pergamen než u desek, aby nápis bez desky vynikl. */
private val MenuTextBright = listOf(Color(0xFFFFF6E2), Color(0xFFF3E0B6), Color(0xFFCFAE74))

/**
 * Volba menu jako nápis na ose sloupce.
 *
 * - Pod písmeny je rozmazaný tmavý obrys, takže nápis vynikne i přes plameny v pozadí.
 * - [primary] (HRÁT): větší písmo v plném zlatě a místo tmavého obrysu pulzující žhavá záře.
 * - Stisk zmáčkne volbu na 96 %.
 */
@Composable
private fun MenuTextOption(
    label: String,
    H: Dp,
    width: Dp,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.96f else 1f, tween(90), label = "optPress")
    val glow = if (primary) {
        rememberInfiniteTransition(label = "optGlow").animateFloat(
            initialValue  = 0.55f,
            targetValue   = 1f,
            animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label         = "optGlowA"
        ).value
    } else 0f
    val blur = with(LocalDensity.current) { (if (primary) 14.dp else 8.dp).toPx() }
    val base = TextStyle(
        fontFamily    = CinzelBold,
        fontWeight    = FontWeight.Bold,
        fontSize      = (H.value * (if (primary) 0.074f else 0.052f)).sp,
        letterSpacing = (H.value * 0.004f).sp
    )
    Box(
        modifier = Modifier
            .width(width)
            .height(H * (if (primary) 0.12f else 0.105f))
            .clickable(interaction, indication = null) { SoundManager.playMenuTap(); onClick() }
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale },
        contentAlignment = Alignment.Center
    ) {
        // Spodní vrstva: stejný text plnou barvou s rozmazaným stínem té barvy (žhavá záře u HRÁT, jinak
        // tmavý obrys pro čitelnost). Stín musí mít vrstva bez brush – Android kreslí stín textu
        // s přechodem barvami přechodu.
        val halo = if (primary) MenuEmber.copy(alpha = 0.9f * glow) else Color.Black.copy(alpha = 0.95f)
        Text(label.uppercase(), maxLines = 1, softWrap = false, style = base.copy(color = halo, shadow = Shadow(halo, Offset.Zero, blur)))
        Text(label.uppercase(), maxLines = 1, softWrap = false, style = base.copy(brush = Brush.verticalGradient(if (primary) TitleGold else MenuTextBright)))
    }
}

/** Výška místa po dřívějším logu s deskou – volby pod ním zůstávají tam, kde byly. */
internal fun menuTitleSpace(centerW: Dp): Dp = centerW * 1.1f * 377f / 1400f

/**
 * Nápis DARKMAGE: jen zlatá písmena vyříznutá z loga (logo_darkmage_text 863×170, písmena
 * v řádcích 24–145, s tmavým stínem). Umístění se počítá z pozadí menu_scena, ne z
 * vystředěného sloupce voleb: spodek písmen je těsně nad špičkou kápě Temného mága
 * (y = 211 z 928 px obrázku). Hlavní menu i nabídka Hrát volají totéž, takže nápis při
 * přechodu mezi nimi neposkočí. Kreslí se do BoxWithConstraints celé obrazovky (zarovnání vlevo nahoře).
 */
@Composable
internal fun MenuTitle(
    centerW: Dp, W: Dp, H: Dp,
    /** Průběh nájezdu 0→1 (čte se až při kreslení); 1 = nápis stojí na svém místě. */
    enter: () -> Float = { 1f }
) {
    val tw    = centerW * 1.1f * 863f / 1400f
    val th    = tw * 170f / 863f
    val bgH   = menuBgHeight(W, H)
    val tipY  = bgH * (211f / 928f) - (bgH - H) / 2f
    val top   = tipY - H * 0.012f - th * (145f / 170f)
    Image(
        painter            = painterResource(R.drawable.logo_darkmage_text),
        contentDescription = "DarkMage",
        modifier           = Modifier
            .offset(x = (W - tw) / 2, y = top)
            .width(tw)
            // Vrstva až za offsetem: přiblížení a posun se počítají od středu nápisu.
            // (Dřív byla před offsetem → střed zmenšení byl u levého okraje obrazovky
            // a nápis při dosedání ujížděl do strany.)
            .graphicsLayer {
                val k = enter()
                if (k >= 1f) return@graphicsLayer
                // start celý nad horním okrajem obrazovky, svisle dolů na místo
                translationY = -(1f - k) * (top.toPx() + size.height + 8.dp.toPx())
                alpha        = (k * 2.5f).coerceIn(0f, 1f)
                scaleX       = 1.04f - 0.04f * k
                scaleY       = 1.04f - 0.04f * k
            },
        contentScale       = ContentScale.FillWidth
    )
}

/**
 * Vrstva přes medailon [IconMenuButton]: obrázek 106×107 = výřez textury button_* kolem
 * medailonu (x 23–129, střed medailonu x 76, y 53,5), jen vnitřní kruh. V boxu ikony je
 * textura posunutá tak, že výřez začíná na 2 % šířky a střed medailonu je na 51,5 %.
 * [alpha] a [rotation] se čtou až při kreslení (animace nepřekreslují menu).
 */
@Composable
internal fun BoxScope.MedallionLayer(
    @DrawableRes res: Int,
    alpha: () -> Float,
    rotation: () -> Float = { 0f },
    /** Střed otáčení v pixelech textury button_* (kolo na ikoně nastavení má střed 74 / 52,5, ne střed medailonu). */
    pivotTexX: Float = 76f,
    pivotTexY: Float = 53.5f
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val img = remember(res) { decodeRaw(ctx.resources, res) }
    Canvas(Modifier.matchParentSize()) {
        val a = alpha()
        if (a <= 0.003f) return@Canvas
        val sz = this.size.height
        val pivot = Offset((0.020f + (pivotTexX - 23f) / 107f) * sz, pivotTexY / 107f * sz)
        rotate(rotation(), pivot) {
            drawImage(
                img,
                dstOffset     = androidx.compose.ui.unit.IntOffset((0.020f * sz).toInt(), 0),
                dstSize       = androidx.compose.ui.unit.IntSize((sz * 106f / 107f).toInt(), sz.toInt()),
                alpha         = a.coerceIn(0f, 1f),
                filterQuality = FilterQuality.High
            )
        }
    }
}
