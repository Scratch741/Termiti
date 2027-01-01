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
    // Online jen s účtem Google. Kdo jednou prošel, zůstane až do odchodu – výpadek přihlášení nesmí ukončit zápas.
    var signedIn by rememberSaveable { mutableStateOf(CloudSave.onlineAllowed) }
    if (!signedIn) {
        if (CloudSave.onlineAllowed) SideEffect { signedIn = true }
        SignInPanel(onBack)
        return
    }

    val phase by vm.phase
    // Žebříček se kreslí uvnitř lobby – spojení se serverem při jeho prohlížení zůstává.
    var showLeaderboard by rememberSaveable { mutableStateOf(false) }
    var showFriends     by rememberSaveable { mutableStateOf(false) }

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

    // Přijatá výzva: jakmile jsme v lobby (s vybraným balíčkem – viz výš), rovnou do místnosti
    val room = FriendsLink.room
    LaunchedEffect(room, phase) {
        if (room == null) return@LaunchedEffect
        showFriends = false; showLeaderboard = false
        when (phase) {
            OnlinePhase.LOBBY     -> { FriendsLink.roomTaken(); vm.joinRoom(room) }
            OnlinePhase.GAME_OVER -> vm.returnToLobby()
            OnlinePhase.ERROR     -> FriendsLink.roomTaken()
            else                  -> {}
        }
    }

    // Síň soubojů: lobby, hledání a nalezení soupeře jsou jedna scéna. Server pošle mulligan hned po
    // nalezení, proto se scéna „nalezen“ dohraje ještě přes něj a teprve pak naváže úvod „versus“.
    var hall by remember { mutableStateOf(false) }
    SideEffect { if (phase == OnlinePhase.QUEUING) hall = true else if (phase == OnlinePhase.LOBBY || phase == OnlinePhase.GAME_OVER) hall = false }
    val foundScene = hall && phase == OnlinePhase.GAME_MULLIGAN
    if (!showLeaderboard && !showFriends && (phase == OnlinePhase.LOBBY || phase == OnlinePhase.QUEUING || foundScene)) {
        DuelHall(
            vm, decks, allCards, queuing = phase == OnlinePhase.QUEUING, found = foundScene,
            onFoundShown = { hall = false }, onBack = { vm.disconnect(); onBack() }, onLeaderboard = { showLeaderboard = true },
            onFriends = { showFriends = true }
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

    if (showFriends && phase == OnlinePhase.LOBBY) {
        FriendsScreen(onBack = { showFriends = false })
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
    onBack : () -> Unit,
    backLabel: String = LocalStrings.current.back,
    /** Obsah desky vlevo pod tlačítkem Zpět (hráč v žebříčku). */
    left   : (@Composable ColumnScope.(H: Dp) -> Unit)? = null,
    center : @Composable ColumnScope.(centerW: Dp, H: Dp) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val W = maxWidth
        val H = maxHeight

        MenuBackground()

        val centerW  = minOf(W * 0.46f, H * 1.0f)

        Box(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(vertical = H * 0.02f),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier            = Modifier
                    .width(centerW * 1.16f)
                    .fillMaxHeight()
                    .padding(top = H * 0.045f, bottom = H * 0.026f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) { center(centerW, H) }
        }
        if (left != null) Column(
            Modifier.align(Alignment.CenterStart).padding(start = 40.dp, top = H * 0.08f).width(((W - centerW * 1.16f) / 2 - 56.dp).coerceAtMost(150.dp))
                .forgedPanel().padding(horizontal = 8.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(H * 0.020f)
        ) { left(H) }
        MenuBack(H, backLabel, onBack)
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
internal fun BusyMedallion(@DrawableRes imageRes: Int, size: Dp) {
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

@Composable
internal fun PlateSeparator(H: Dp) {
    Image(
        painter            = painterResource(R.drawable.bg_separator),
        contentDescription = null,
        modifier           = Modifier.width(H * 0.20f),
        contentScale       = ContentScale.FillWidth
    )
}

private val cancelLabel: String
    @Composable get() = LocalStrings.current.mpCancel

/**
 * Obsah multiplayeru v desce ve stylu dialogu jako Profil a Žebříček (v [MenuFrame]):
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
        onBack = onBack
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
        onBack = onCancel, backLabel = cancelLabel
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

// ─── Přihlášení ──────────────────────────────────────────────────────────────
/** Hráč není přihlášený: proč to online hra potřebuje a tlačítko. Dokud se to zjišťuje, jen točící se medailon. */
@Composable
internal fun SignInPanel(onBack: () -> Unit) {
    val s = LocalStrings.current
    val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    androidx.activity.compose.BackHandler { onBack() }
    MenuFrame(onBack = onBack) { centerW, H ->
        MpTable("Multiplayer", H, sub = { if (CloudSave.checking) HeaderNote(s.mpSigningIn, H) }) {
            Spacer(Modifier.weight(1f))
            if (CloudSave.checking) BusyMedallion(R.drawable.button_8, H * 0.26f)
            else Column(
                Modifier.fillMaxWidth(0.94f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(H * 0.04f)
            ) {
                Text(
                    if (CloudSave.signInFailed) s.mpSignInFailed else s.mpSignInNeeded,
                    style = obsLabelStyle((H.value * 0.036f).sp, ObsText).copy(
                        lineHeight = (H.value * 0.048f).sp,
                        shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 10f)
                    )
                )
                ForgedButton(
                    text     = s.cloudSignIn.uppercase(),
                    modifier = Modifier.width(centerW * 0.58f).height(H * 0.105f),
                    fontSize = 19.sp,
                    onClick  = { if (activity != null) CloudSave.signIn(activity) }
                )
            }
            Spacer(Modifier.weight(1.3f))
        }
    }
}

/**
 * První spuštění: bez účtu Google hra nepokračuje. Stačí se přihlásit jednou, pak jde hrát i bez internetu.
 * Zavře se, až je jasné, jestli má hráč v účtu zálohu – dřív by si zakládal nový profil zbytečně.
 */
@Composable
internal fun SignInGate(onDone: () -> Unit) {
    val s = LocalStrings.current
    val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    val busy = CloudSave.checking || CloudSave.status == CloudSave.Status.WORKING
    val done = CloudSave.enabled && CloudSave.registered && !busy && CloudSave.choice == null
    LaunchedEffect(done) { if (done) onDone() }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val H = maxHeight
        MenuBackground()
        Column(
            Modifier.width(H * 1.06f).dialogFrame().padding(horizontal = 30.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(H * 0.035f)
        ) {
            Image(painterResource(R.drawable.logo_darkmage_text), "Darkmage", Modifier.width(H * 0.62f))
            @Composable fun line(text: String, color: Color, size: Float) = Text(
                text, textAlign = TextAlign.Center,
                style = obsLabelStyle((H.value * size).sp, color).copy(lineHeight = (H.value * size * 1.33f).sp)
            )
            if (CloudSave.signInFailed && !busy) line(s.mpSignInFailed, ObsText, 0.036f)
            else {
                line(s.gateSignIn, ObsText, 0.046f)
                line(s.gateWhy, ObsText.copy(alpha = 0.85f), 0.034f)
            }
            // Stejná výška pro kolečko i tlačítko, ať rám neposkakuje
            Box(Modifier.height(H * 0.16f), contentAlignment = Alignment.Center) {
                if (busy) BusyMedallion(R.drawable.button_8, H * 0.16f)
                else ForgedButton(
                    text     = s.cloudSignIn.uppercase(),
                    modifier = Modifier.width(H * 0.58f).height(H * 0.105f),
                    fontSize = 19.sp,
                    onClick  = { if (activity != null) CloudSave.signIn(activity) }
                )
            }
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
        onBack = leave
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
