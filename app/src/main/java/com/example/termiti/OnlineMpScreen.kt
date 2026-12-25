package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ─── Barvy ───────────────────────────────────────────────────────────────────
private val OnRed    = Color(0xFFCF4A4A)
private val OnGreen  = Color(0xFF4CAF50)
private val OnBronze = Color(0xFF8A6A3A)

// ─── Root ─────────────────────────────────────────────────────────────────────
@Composable
fun OnlineMpScreen(
    vm: OnlineLobbyViewModel,
    decks: List<Deck> = emptyList(),
    allCards: List<Card> = emptyList(),
    activeDeckIndex: Int = -1,
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onLeaderboard: () -> Unit = {}
) {
    val phase by vm.phase
    // Žebříček se kreslí uvnitř lobby – spojení se serverem při jeho prohlížení zůstává.
    var showLeaderboard by rememberSaveable { mutableStateOf(false) }

    // Odpojit WS vždy, když OnlineMpScreen opustí composici (navigace do menu,
    // sleep/wake s jiným screenem atd.). Bez toho by ViewModel
    // mohl auto-reconnectnout na server i když uživatel vidí hlavní menu.
    DisposableEffect(Unit) {
        onDispose { vm.disconnect() }
    }

    // Auto-connect: použij nick z profilu, přeskoč NAME_INPUT obrazovku
    LaunchedEffect(Unit) {
        if (phase == OnlinePhase.NAME_INPUT) {
            val profileName = PlayerProfileManager.profile?.name
            if (!profileName.isNullOrBlank()) {
                vm.setName(profileName)
                vm.connect()
            }
        }
    }

    // V lobby je předvybraný aktivní balíček (je-li úplný) – bez toho by rychlý zápas
    // bez ručního výběru hrál s náhodným balíčkem. Výběr nuluje disconnect(), proto podle fáze.
    // V jakékoli fázi, ne jen v lobby: po výpadku a obnově hry (nový ViewModel, rovnou ve hře)
    // se do lobby vůbec nešlo a „Hrát znovu“ pak poslalo frontu bez balíčku → náhodný.
    LaunchedEffect(phase) {
        if (vm.selectedDeckIndex.value < 0) {
            val idx = if (decks.getOrNull(activeDeckIndex)?.isValid == true) activeDeckIndex
                      else decks.indexOfFirst { it.isValid }
            if (idx >= 0) vm.setDeckChoice(idx, decks[idx].cardIdList())
        }
    }

    // Síň soubojů: lobby, hledání a nalezení soupeře jsou jedna scéna. Server pošle mulligan hned po
    // nalezení, proto se scéna „nalezen“ dohraje ještě přes něj a teprve pak naváže úvod „versus“.
    var hall by remember { mutableStateOf(false) }
    SideEffect { if (phase == OnlinePhase.QUEUING) hall = true else if (phase == OnlinePhase.LOBBY || phase == OnlinePhase.GAME_OVER) hall = false }
    val foundScene = hall && phase == OnlinePhase.GAME_MULLIGAN
    if (!showLeaderboard && (phase == OnlinePhase.LOBBY || phase == OnlinePhase.QUEUING || foundScene)) {
        DuelHall(
            vm, decks, allCards, queuing = phase == OnlinePhase.QUEUING, found = foundScene,
            onFoundShown = { hall = false }, onBack = { vm.disconnect(); onBack() }, onLeaderboard = { showLeaderboard = true }
        )
        return
    }

    // Herní fáze: plná obrazovka bez lobby
    if (phase == OnlinePhase.GAME_MULLIGAN ||
        phase == OnlinePhase.GAME_PLAYING  ||
        phase == OnlinePhase.GAME_OVER) {
        OnlineGameScreen(vm = vm, onBack = { vm.disconnect(); onBack() })
        return
    }

    if (showLeaderboard && phase == OnlinePhase.LOBBY) {
        LeaderboardScreen(onBack = { showLeaderboard = false })
        return
    }

    val leave = { vm.disconnect(); onBack() }
    when (phase) {
        OnlinePhase.NAME_INPUT  ->
            if (!PlayerProfileManager.profile?.name.isNullOrBlank()) ConnectingPanel(vm, onCancel = leave)
            else NameInputPanel(vm, onBack)
        OnlinePhase.CONNECTING  -> ConnectingPanel(vm, onCancel = leave)
        OnlinePhase.ERROR       -> ErrorPanel(vm, onBack)
        else                    -> {}
    }
}

internal fun Deck.cardIdList(): List<String> = cardCounts.flatMap { (id, count) -> List(count) { id } }

// ─── Společný rám menu ────────────────────────────────────────────────────────
//
// Stejné rozložení jako hlavní menu (MenuScreen): pozadí s pochodněmi, vlevo kamenná deska
// s hráčem, uprostřed záhlaví + tělo, vpravo deska s kulatými ikonami. Záhlaví zabírá přesně
// místo loga DARKMAGE a tělo místo čtyř tlačítek, takže při přechodu z menu nic neposkočí.

/** Mezera mezi volbami. */
internal fun menuGap(H: Dp): Dp = H * 0.010f

@Composable
internal fun MenuFrame(
    left   : @Composable ColumnScope.(H: Dp) -> Unit,
    right  : @Composable ColumnScope.(H: Dp, iconSize: Dp) -> Unit,
    /** true = střed vyplní celou výšku i šířku tmavého pole (žebříček), jinak záhlaví + tělo. */
    centerFill: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
    center : @Composable ColumnScope.(centerW: Dp, H: Dp) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val W = maxWidth
        val H = maxHeight

        MenuBackground()

        // Pochodně (stejná matematika jako MenuScreen)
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

        val centerW  = minOf(W * 0.46f, H * 1.0f)
        val iconSize = H * 0.12f

        Row(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = H * 0.02f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Posuny sloupců odpovídají MenuScreen (desky v pozadí nejsou přesně v ose sloupců).
            Box(Modifier.fillMaxHeight().weight(1f), contentAlignment = Alignment.Center) {
                Column(
                    modifier            = Modifier.offset(x = (-5).dp, y = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(H * 0.025f)
                ) { left(H) }
            }
            Box(
                Modifier.fillMaxHeight().width(centerW).offset(x = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                if (centerFill) {
                    Column(
                        modifier            = Modifier
                            .requiredWidth(centerW * 1.16f)
                            .fillMaxHeight()
                            .padding(top = H * 0.045f, bottom = H * 0.026f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) { center(centerW, H) }
                } else {
                    Column(
                        modifier            = Modifier.width(centerW),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(menuGap(H))
                    ) { center(centerW, H) }
                }
            }
            Box(Modifier.fillMaxHeight().weight(1f), contentAlignment = Alignment.Center) {
                Column(
                    modifier            = Modifier.offset(x = 25.dp, y = 35.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(H * 0.005f)
                ) { right(H, iconSize) }
            }
        }
        overlay()
    }
}

/** Malý řádek pod titulkem desky. */
@Composable
internal fun HeaderNote(text: String, H: Dp, color: Color = TextMuted) {
    Text(
        text,
        color = color, fontFamily = ObsNum, fontSize = (H.value * 0.030f).sp, fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp, textAlign = TextAlign.Center, maxLines = 2
    )
}

/** Medailon s ikonou vyříznutý z tlačítka menu (stejný výřez jako IconMenuButton), bez popisku. */
@Composable
internal fun Medallion(@DrawableRes imageRes: Int, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape)) {
        Image(
            painter            = painterResource(imageRes),
            contentDescription = null,
            modifier           = Modifier
                .requiredHeight(size)
                .requiredWidth(size * 6.19f)
                .offset(x = size * 2.4f),
            contentScale       = ContentScale.FillBounds
        )
    }
}

/** Medailon, kolem kterého obíhá zlatý oblouk – „pracuji" (připojování, hledání soupeře). */
@Composable
private fun BusyMedallion(@DrawableRes imageRes: Int, size: Dp) {
    val angle by rememberInfiniteTransition(label = "busy").animateFloat(
        0f, 360f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "angle"
    )
    Box(Modifier.size(size * 1.16f), contentAlignment = Alignment.Center) {
        Medallion(imageRes, size)
        Canvas(Modifier.matchParentSize()) {
            val stroke = this.size.minDimension * 0.022f
            val inset  = stroke
            val arc    = androidx.compose.ui.geometry.Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val tl     = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(OnBronze.copy(alpha = 0.35f), 0f, 360f, false, tl, arc, style = Stroke(stroke * 0.5f))
            rotate(angle) {
                drawArc(
                    brush      = Brush.sweepGradient(listOf(Color.Transparent, Gold.copy(alpha = 0.15f), Color(0xFFFFE9A8))),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft    = tl, size = arc,
                    style      = Stroke(stroke, cap = StrokeCap.Butt)
                )
            }
        }
    }
}

/** Avatar v rámečku jako v hlavním menu. */
@Composable
internal fun AvatarPlate(avatar: String, size: Dp, accent: Color = Gold) {
    Box(
        Modifier
            .size(size)
            .portraitFrame(if (accent == Gold) null else Color(accent.red * 0.35f, accent.green * 0.35f, accent.blue * 0.35f)),
        contentAlignment = Alignment.Center
    ) {
        AvatarDisplay(avatar, sizeDp = size.value * 0.89f)
    }
}

/** Avatar + jméno hráče na kamenné desce. */
@Composable
internal fun PlateIdentity(avatar: String, name: String, H: Dp, accent: Color = Gold, nameColor: Color = TextPrimary) {
    // velikost avataru a mezera pod ním jako ProfileInfo v hlavním menu
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(H * 0.025f)
    ) {
        AvatarPlate(avatar, H * 0.162f, accent)
        Text(
            name,
            color = nameColor, fontSize = (H.value * 0.035f).sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = H * 0.25f)
        )
    }
}

/** Řádkování těsně podle písma (výchozí je o dost vyšší a bloky hodnocení by přetekly desku). */
private fun tight(fs: TextUnit) = androidx.compose.ui.text.TextStyle(
    lineHeight    = fs * 1.15f,
    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
)

/**
 * Hodnocení v jednom módu: popisek, rating s hvězdou a bilance.
 * @param showWinRate úspěšnost v procentech za bilancí (v lobby se nezobrazuje, v žebříčku ano).
 */
@Composable
internal fun RatingBlock(label: String, stats: OnlineModeStats?, H: Dp, showWinRate: Boolean = false) {
    val s = stats ?: OnlineModeStats()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(H * 0.010f)
    ) {
        Text(
            label.uppercase(),
            color = TextMuted, fontFamily = ObsNum, fontSize = (H.value * 0.021f).sp, style = tight((H.value * 0.021f).sp), fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp, maxLines = 1
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(H * 0.010f)) {
            Image(painterResource(R.drawable.star_icon), contentDescription = null, modifier = Modifier.size(H * 0.034f))
            Text("${s.rating}", color = Gold, fontFamily = ObsNum, fontSize = (H.value * 0.036f).sp, style = tight((H.value * 0.036f).sp), fontWeight = FontWeight.Bold)
        }
        val wrColor = when {
            s.games == 0    -> TextMuted
            s.winRate >= 60 -> OnGreen
            s.winRate >= 45 -> Gold
            else            -> OnRed
        }
        Row(horizontalArrangement = Arrangement.spacedBy(H * 0.012f)) {
            Text(
                "${s.wins}–${s.losses}–${s.draws}",
                color = TextPrimary.copy(alpha = 0.85f), fontFamily = ObsNum, fontSize = (H.value * 0.025f).sp, style = tight((H.value * 0.025f).sp), fontWeight = FontWeight.Bold
            )
            if (showWinRate && s.games > 0) {
                Text("${s.winRate} %", color = wrColor, fontFamily = ObsNum, fontSize = (H.value * 0.025f).sp, style = tight((H.value * 0.025f).sp), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Obsah kamenné desky s hodnocením. Sloupec je ukotvený shora, ne na střed: avatar tak stojí
 * na všech obrazovkách multiplayeru přesně tam, kde v hlavním menu (horní hrana 32,6 % výšky),
 * ať je pod ním obsahu jakkoli mnoho – při překlikávání nic neposkakuje.
 *
 * @param columnShift svislý posun rodičovského sloupce v [MenuFrame] (levý 30 dp, pravý 35 dp).
 */
@Composable
internal fun PlateColumn(H: Dp, columnShift: Dp = 30.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier            = Modifier.fillMaxHeight().padding(top = H * 0.303f - columnShift),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(H * 0.020f),
        content             = content
    )
}

@Composable
internal fun PlateSeparator(H: Dp) {
    Image(
        painter            = painterResource(R.drawable.bg_separator),
        contentDescription = null,
        modifier           = Modifier.width(H * 0.20f),
        contentScale       = ContentScale.FillWidth
    )
}

/** Číslo s popiskem ve stejném půdorysu jako [IconMenuButton] – drží pozice ikon pod ním. */
@Composable
private fun PlateCounter(value: Int, label: String, color: Color, size: Dp) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(size * 0.03f)
    ) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Text("$value", color = color, fontFamily = ObsNum, fontSize = (size.value * 0.50f).sp, fontWeight = FontWeight.Bold)
        }
        Text(
            label.uppercase(),
            color = TextMuted, fontFamily = ObsNum, fontSize = (size.value * 0.20f).sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.sp
        )
    }
}

/** Pravá deska bez počítadel – jen tlačítko zpět na obvyklém místě. */
@Composable
internal fun ColumnScope.BackOnly(iconSize: Dp, label: String, onBack: () -> Unit) {
    repeat(2) {
        Box(Modifier.alpha(0f)) { PlateCounter(0, " ", Color.Transparent, iconSize) }
    }
    IconMenuButton(imageRes = R.drawable.button_6, label = label, size = iconSize, onClick = onBack)
}

private val backLabel: String
    @Composable get() = LocalStrings.current.mpBackPlain
private val cancelLabel: String
    @Composable get() = LocalStrings.current.mpCancel.removePrefix("← ")

/**
 * Obsah multiplayeru v desce ve stylu dialogu jako Profil a Žebříček (v [MenuFrame] s centerFill):
 * titulek v kovaném štítu, řádek pod ním ([sub]) a volby na střed zbytku desky.
 */
@Composable
private fun ColumnScope.MpTable(title: String, H: Dp, gradient: List<Color> = TitleGold, sub: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.weight(1f).fillMaxWidth().dialogFrame().padding(start = 26.dp, end = 26.dp, top = DialogTitleTop, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DialogTitle(title, gradient = gradient)
        // Pevná výška: volby stojí stejně, ať je pod titulkem hláška, nebo nic
        Box(Modifier.heightIn(min = H * 0.06f), contentAlignment = Alignment.Center) { sub() }
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(menuGap(H), Alignment.CenterVertically),
            content = content
        )
    }
}

// ─── Zadání přezdívky ─────────────────────────────────────────────────────────
@Composable
private fun NameInputPanel(vm: OnlineLobbyViewModel, onBack: () -> Unit) {
    val s     = LocalStrings.current
    val name  by vm.playerName
    val error by vm.errorMsg

    MenuFrame(
        centerFill = true,
        left  = { H -> PlayerProfileManager.profile?.let { ProfileInfo(it, H) } },
        right = { _, iconSize -> BackOnly(iconSize, backLabel, onBack) }
    ) { centerW, H ->
        MpTable("Multiplayer", H, sub = {
            HeaderNote(if (error.isNotBlank()) error else s.mpConnectHint, H, if (error.isNotBlank()) OnRed else TextMuted)
        }) {
            OutlinedTextField(
                value         = name,
                onValueChange = { vm.setName(it) },
                label         = { Text(s.mpNickname, color = TextMuted, fontSize = 11.sp) },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(0.9f),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.connect() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = Gold,
                    unfocusedBorderColor = OnBronze.copy(alpha = 0.6f),
                    focusedTextColor     = TextPrimary,
                    unfocusedTextColor   = TextPrimary,
                    cursorColor          = Gold
                )
            )
            Spacer(Modifier.height(H * 0.02f))
            ForgedButton(
                text     = s.mpConnect.uppercase(),
                modifier = Modifier.width(centerW * 0.58f).height(H * 0.105f),
                fontSize = 19.sp,
                enabled  = name.isNotBlank(),
                onClick  = { vm.connect() }
            )
        }
    }
}

// ─── Připojování ─────────────────────────────────────────────────────────────
@Composable
private fun ConnectingPanel(vm: OnlineLobbyViewModel, onCancel: () -> Unit) {
    MenuFrame(
        centerFill = true,
        left  = { H -> PlayerProfileManager.profile?.let { ProfileInfo(it, H) } },
        right = { _, iconSize -> BackOnly(iconSize, cancelLabel, onCancel) }
    ) { centerW, H ->
        MpTable("Multiplayer", H, sub = {
            HeaderNote(vm.statusMsg.value.ifEmpty { LocalStrings.current.mpConnecting }, H)
        }) {
            Spacer(Modifier.weight(1f))
            BusyMedallion(R.drawable.button_8, H * 0.26f)
            Spacer(Modifier.weight(1.6f))
        }
    }
}

// ─── Chyba ───────────────────────────────────────────────────────────────────
@Composable
private fun ErrorPanel(vm: OnlineLobbyViewModel, onBack: () -> Unit) {
    val s     = LocalStrings.current
    val error by vm.errorMsg
    val leave = { vm.disconnect(); onBack() }

    MenuFrame(
        centerFill = true,
        left  = { H -> PlayerProfileManager.profile?.let { ProfileInfo(it, H) } },
        right = { _, iconSize -> BackOnly(iconSize, backLabel, leave) }
    ) { centerW, H ->
        MpTable(s.mpConnectionError, H, gradient = TitleBlood) {
            Spacer(Modifier.weight(1f))
            Column(
                Modifier.fillMaxWidth(0.94f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(H * 0.04f)
            ) {
                Text(
                    error,
                    maxLines = 4, overflow = TextOverflow.Ellipsis,
                    // bez panelu: tmavý obrys, ať hláška vynikne na mágovi
                    style = obsLabelStyle((H.value * 0.036f).sp, ObsText).copy(
                        lineHeight = (H.value * 0.048f).sp,
                        shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 10f)
                    )
                )
                ForgedButton(
                    text     = s.mpRetry.uppercase(),
                    modifier = Modifier.width(centerW * 0.58f).height(H * 0.105f),
                    fontSize = 19.sp,
                    onClick  = { vm.retryConnect() }
                )
            }
            Spacer(Modifier.weight(1f))
        }
    }
}
