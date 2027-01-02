package com.example.termiti

import android.content.ClipData
import android.content.ClipboardManager
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val FrGreen = Color(0xFF7FDB8E)
private val FrRed   = Color(0xFFE0705A)
private val FrLine  = Bronze.copy(alpha = 0.5f)

/** Seznam přátel, vlastní kód, žádosti a blokovaní. Rozměry jsou v 1/720 výšky obrazovky jako v návrhu. */
@Composable
internal fun FriendsScreen(onBack: () -> Unit) {
    val s    = LocalStrings.current
    val link = FriendsLink
    val context = LocalContext.current
    var adding by remember { mutableStateOf(false) }
    var menuOf by remember { mutableStateOf<Friend?>(null) }
    DisposableEffect(Unit) { link.retry(); onDispose { link.talk(0); link.inviting = null } }   // odchod ze seznamu (třeba do nalezeného zápasu) zavře i rozhovor

    androidx.activity.compose.BackHandler(onBack = onBack)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val H = maxHeight
        val u = H / 720f
        MenuBackground()
        Column(
            Modifier.align(Alignment.CenterEnd).padding(end = u * 62, top = u * 34, bottom = u * 14).width(u * 1236).fillMaxHeight()
                .dialogFrame().padding(start = u * 80, end = u * 80, top = DialogTitleTop, bottom = u * 62),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DialogTitle(s.frTitle)
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(u * 32)) {
                Column(Modifier.weight(616f).fillMaxHeight()) {
                    val on = link.friends.count { it.status != FriendStatus.OFFLINE }
                    Header(s.frList, if (link.friends.isEmpty()) "" else s.frCount.format(on, link.friends.size), u)
                    when {
                        !link.connected        -> Note(link.problem.ifEmpty { s.frConnecting }, u)
                        link.friends.isEmpty() -> Note(s.frEmpty, u)
                        else -> {
                            val state = rememberLazyListState()
                            LazyColumn(
                                Modifier.weight(1f).fillMaxWidth().scrollRail(state), state = state,
                                verticalArrangement = Arrangement.spacedBy(u * 10)
                            ) {
                                items(link.friends, key = { it.code }) { f -> FriendRow(f, u, onInvite = { link.inviting = f }, onMenu = { menuOf = f }, onChat = { link.talk(f.code) }) }
                            }
                        }
                    }
                }
                Column(Modifier.weight(424f).fillMaxHeight()) {
                    Header(s.frMyCode, "", u)
                    val code = link.myCode.takeIf { it > 0 } ?: PlayerProfileManager.profile?.code ?: 0
                    Row(
                        Modifier.fillMaxWidth().height(u * 68).forgedField().padding(horizontal = u * 18),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CampaignTitle(if (code > 0) "#$code" else "–", fontSize = (u.value * 40f).sp)
                        ObsButton(s.frCopy, Modifier.width(u * 172).height(u * 48), enabled = code > 0, fontSize = (u.value * 20f).sp, paddingH = 4.dp) {
                            context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Darkmage", "#$code"))
                            link.tell(s.frCopied)
                        }
                    }
                    Spacer(Modifier.height(u * 10))
                    ShowAs(u)
                    Spacer(Modifier.height(u * 10))
                    ObsButton(s.frAdd, Modifier.fillMaxWidth().height(u * 54), primary = true, enabled = link.connected, fontSize = (u.value * 22f).sp) { adding = true }
                    Spacer(Modifier.height(u * 8))
                    val state = rememberLazyListState()
                    val long  = link.requests.size + link.blocked.size > 2   // jinak lišta není a místo dostanou jména
                    LazyColumn(
                        Modifier.weight(1f).fillMaxWidth().then(if (long) Modifier.scrollRail(state) else Modifier), state = state,
                        verticalArrangement = Arrangement.spacedBy(u * 8)
                    ) {
                        item { Header(s.frRequests, if (link.requests.isEmpty()) "" else "${link.requests.size}", u) }
                        if (link.requests.isEmpty()) item { Label(s.frNoRequests, u, 19f, ObsTextMuted) }
                        items(link.requests, key = { "r${it.code}" }) { f ->
                            PersonRow(f, u) {
                                ObsButton(s.frAccept, Modifier.width(u * 112).height(u * 44), primary = true, fontSize = (u.value * 16f).sp, paddingH = 2.dp) { link.act("accept", f.code) }
                                ObsButton("×", Modifier.size(u * 46, u * 44), fontSize = (u.value * 24f).sp, paddingH = 0.dp) { link.act("decline", f.code) }
                            }
                        }
                        if (link.blocked.isNotEmpty()) {
                            item { Header(s.frBlocked, "", u) }
                            items(link.blocked, key = { "b${it.code}" }) { f ->
                                PersonRow(f, u) { ObsButton(s.frUnblock, Modifier.width(u * 160).height(u * 44), fontSize = (u.value * 17f).sp, paddingH = 4.dp) { link.act("unblock", f.code) } }
                            }
                        }
                    }
                }
            }
        }
        MenuBack(H) { onBack() }
    }

    if (adding) RenameOverlay(
        title = s.frAdd, name = "", maxLength = 8, digits = true, saveLabel = s.frAddShort, hint = s.frCodeHint,
        valid = { it.count(Char::isDigit) >= 4 },
        onSave = { link.act("add", it.filter(Char::isDigit)); adding = false }, onDismiss = { adding = false }
    )
    menuOf?.let { f ->
        ChoiceOverlay("${f.name} #${f.code}", s.frMenuMsg, onDismiss = { menuOf = null }, choices = listOf(
            Choice(s.close) { menuOf = null },
            Choice(s.frRemove) { link.act("remove", f.code); menuOf = null },
            Choice(s.frBlock, color = Color(0xFFE08A7A)) { link.act("block", f.code); menuOf = null }
        ))
    }
}

/** Balíček pro zápas s přítelem: [idx] = vybraný, -1 = žádný hotový (hraje se s náhodným). */
internal class DeckChoice(val decks: List<Deck>, val allCards: List<Card>, val idx: Int, val onPick: (Int) -> Unit)

/** Vybraný balíček jako tlačítko: otevře stejnou nabídku šesti balíčků jako síň soubojů. */
@Composable
private fun DeckRow(c: DeckChoice, onOpen: () -> Unit) {
    val s = LocalStrings.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Label(s.mpDeckLabel, 1.dp, 11.5f, ObsTextMuted)
        ObsButton(c.decks.getOrNull(c.idx)?.let { deckTitle(it.name) } ?: s.mpDeckRandom, Modifier.width(260.dp).height(38.dp), enabled = c.decks.any { it.isValid }, fontSize = 14.sp, onClick = onOpen)
    }
}

/** Výběr režimu a balíčku, než výzva odejde. */
@Composable
private fun InviteChoice(f: Friend, deck: DeckChoice, onDeck: () -> Unit, onDone: () -> Unit) {
    val s = LocalStrings.current
    ChoiceOverlay(s.frInviteTitle, "${f.name} #${f.code}\n${s.frUnrated}", onDismiss = onDone, extra = { DeckRow(deck, onDeck) }, choices = listOf(
        Choice("Constructed", primary = true) { FriendsLink.invite(f, false); onDone() },
        Choice(s.lbModeSuperRandom, primary = true) { FriendsLink.invite(f, true); onDone() }
    ))
}

@Composable
private fun Label(text: String, u: Dp, size: Float, color: Color, modifier: Modifier = Modifier) = Text(
    text, modifier = modifier, maxLines = 1, overflow = TextOverflow.Ellipsis,
    style = obsLabelStyle((u.value * size).sp, color, 0.2.sp).copy(shadow = Shadow(Color.Black, Offset(0f, 2f), 4f))
)

@Composable
private fun Header(text: String, right: String, u: Dp) = Row(
    Modifier.fillMaxWidth().padding(bottom = u * 10).drawBehind { drawLine(FrLine, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }.padding(bottom = u * 5),
    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom
) {
    Label(text.uppercase(), u, 21f, BronzeText)
    Label(right, u, 18f, ObsTextMuted)
}

@Composable
private fun ColumnScope.Note(text: String, u: Dp) = Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
    Text(text, style = obsLabelStyle((u.value * 22f).sp, ObsText).copy(textAlign = TextAlign.Center, lineHeight = (u.value * 30f).sp, shadow = Shadow(Color.Black, Offset(0f, 2f), 4f)))
}

@Composable
private fun FriendRow(f: Friend, u: Dp, onInvite: () -> Unit, onMenu: () -> Unit, onChat: () -> Unit) {
    val s = LocalStrings.current
    val off = f.status == FriendStatus.OFFLINE
    Row(
        Modifier.fillMaxWidth().height(u * 82).forgedField().padding(horizontal = u * 12),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u * 12)
    ) {
        AvatarPlateSmall(f.avatar, u * 66, off)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(u * 4)) {
            NameCode(f, u, 24f, if (off) ObsTextMuted else ObsText)
            StatusLine(f, u, 17f)
        }
        if (FriendsLink.chatOn) ChatButton(f.unread, Modifier.size(u * 62, u * 48), onChat)
        if (f.status == FriendStatus.ONLINE) ObsButton(s.frInvite, Modifier.width(u * 134).height(u * 48), primary = true, fontSize = (u.value * 19f).sp, paddingH = 4.dp, onClick = onInvite)
        ObsButton("⋮", Modifier.size(u * 52, u * 48), fontSize = (u.value * 24f).sp, paddingH = 0.dp, onClick = onMenu)
    }
}

/** Jak se ukazuji přátelům: tři tlačítka, vybrané má barvu svého stavu. */
@Composable
private fun ShowAs(u: Dp) {
    val s = LocalStrings.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(u * 6)) {
        listOf(Triple("online", s.frOnline, FrGreen), Triple("dnd", s.frDnd, FrRed), Triple("offline", s.frOfflineState, ObsText)).forEach { (id, label, color) ->
            val on = GameSettings.showAs == id
            ObsButton(if (on) "● $label" else label, Modifier.weight(1f).height(u * 48), textColor = if (on) color else ObsTextMuted, fontSize = (u.value * 17f).sp, paddingH = 2.dp) { if (!on) FriendsLink.showAs(id) }
        }
    }
}

/** Tečka a stav: online, hraje, nebo kdy tu byl naposledy. */
@Composable
internal fun StatusLine(f: Friend, u: Dp, size: Float) {
    val s = LocalStrings.current
    val (color, text) = when (f.status) {
        FriendStatus.ONLINE  -> FrGreen to s.frOnline
        FriendStatus.DND     -> FrRed to s.frDnd
        FriendStatus.PLAYING -> Gold to s.frPlaying
        FriendStatus.OFFLINE -> ObsTextMuted to lastSeenText(s, f.lastSeen, System.currentTimeMillis())
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u * (size * 0.47f))) {
        Box(Modifier.size(u * (size * 0.65f)).background(color, CircleShape))
        Label(text, u, size, color)
    }
}

/** Žádost nebo blokovaný hráč: obrázek, jméno, pod ním kód a tlačítka. */
@Composable
private fun PersonRow(f: Friend, u: Dp, buttons: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().height(u * 74).forgedField().padding(horizontal = u * 10),
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u * 9)
) {
    AvatarPlateSmall(f.avatar, u * 56, false)
    Column(Modifier.weight(1f)) {
        Box(contentAlignment = Alignment.CenterStart) { Text(f.name, maxLines = 1, softWrap = false, modifier = Modifier.shrinkToWidth(), style = obsLabelStyle((u.value * 21f).sp, ObsText, 0.sp)) }
        Label("#${f.code}", u, 17f, ObsTextMuted)
    }
    buttons()
}

@Composable
internal fun NameCode(f: Friend, u: Dp, size: Float, color: Color) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u * 8)) {
    Text(f.name, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f, fill = false).shrinkToWidth(), style = obsLabelStyle((u.value * size).sp, color, 0.sp).copy(shadow = Shadow(Color.Black, Offset(0f, 2f), 4f)))
    Label("#${f.code}", u, size * 0.75f, ObsTextMuted)
}

@Composable
internal fun AvatarPlateSmall(avatar: String, size: Dp, dim: Boolean) = Box(Modifier.size(size).portraitFrame().alpha(if (dim) 0.45f else 1f), contentAlignment = Alignment.Center) {
    AvatarDisplay(avatar, sizeDp = size.value * 0.9f)
}

/** „Naposledy dnes / včera / před 5 dny…“ podle kalendářních dnů. */
internal fun lastSeenText(s: AppStrings, at: Long, now: Long, zone: java.util.TimeZone = java.util.TimeZone.getDefault()): String {
    if (at <= 0L) return s.frOfflineState
    fun day(t: Long) = Math.floorDiv(t + zone.getOffset(t), 86_400_000L)
    val days = (day(now) - day(at)).toInt()
    return when {
        days <= 0  -> s.frSeenToday
        days == 1  -> s.frSeenYesterday
        days <= 30 -> s.frSeenDays.format(days)
        else       -> s.frSeenLong
    }
}

// ─── Výzva (nad jakoukoli obrazovkou) ─────────────────────────────────────────

/** Rozhovor, bubliny s novými zprávami, výzvy a krátká oznámení; kreslí se nad celou hrou. */
@Composable
internal fun FriendsOverlay(deck: DeckChoice) {
    val link = FriendsLink
    if (link.talkTo != 0) {
        val f = link.friends.firstOrNull { it.code == link.talkTo }
        if (f != null) key(f.code) { ChatScreen(f, onInvite = { link.inviting = f }, onBack = { link.talk(0) }) }
        else if (link.connected) LaunchedEffect(Unit) { link.talk(0) }   // mezitím mě odebral
    } else if (link.picking) ChatPicker()
    else ChatBubbles()   // při psaní počkají, až hráč rozhovor zavře
    var pickingDeck by remember { mutableStateOf(false) }
    val onDeck = { pickingDeck = true }
    link.inviting?.let { f -> InviteChoice(f, deck, onDeck) { link.inviting = null } }
    link.incoming?.let { InviteDialog(it, deck, mine = false, onDeck) } ?: link.outgoing?.let { InviteDialog(it, deck, mine = true, onDeck) }
    if (link.inviting == null && link.incoming == null && link.outgoing == null) SideEffect { pickingDeck = false }   // výzva mezitím vypršela
    else if (pickingDeck) DeckPickerOverlay(
        decks = deck.decks, allCards = deck.allCards, editingIdx = deck.idx, activeIdx = -1, onlyValid = true,
        onPick = { deck.onPick(it); pickingDeck = false }, onDismiss = { pickingDeck = false }
    )
    if (!link.inMatch) link.nameWarning?.let { NameWarningDialog(it) }
    if (link.note.isNotEmpty()) Box(Modifier.fillMaxSize().padding(top = 12.dp), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.forgedTag(Gold).padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text(link.note, style = obsLabelStyle(14.sp, ObsText).copy(textAlign = TextAlign.Center))
        }
    }
}

/** Přezdívku změnil správce: hráč si vybere jinou, nebo si nechá náhodnou. Klepnutím vedle se nezavře. */
@Composable
private fun NameWarningDialog(w: NameWarning) {
    val s = LocalStrings.current
    var choosing by remember(w.at) { mutableStateOf(false) }
    androidx.activity.compose.BackHandler {}
    if (choosing) RenameOverlay(
        title = s.nameWarnPick, name = "", maxLength = PlayerProfileManager.NAME_LENGTH.last,
        valid = { it.trim().length in PlayerProfileManager.NAME_LENGTH && !it.trim().equals(w.old.trim(), ignoreCase = true) },
        onSave = { FriendsLink.nameWarningRead(it) }, onDismiss = { choosing = false }
    ) else ChoiceOverlay(
        s.nameWarnTitle, s.nameWarnText.format(w.old, w.name) + if (w.reason.isNotEmpty()) "\n" + s.nameWarnReason.format(w.reason) else "", onDismiss = {},
        choices = listOf(Choice(s.nameWarnKeep) { FriendsLink.nameWarningRead(null) }, Choice(s.nameWarnPick, primary = true) { choosing = true })
    )
}

/** Komu napsat ze zápasu: přátelé s nepřečtenou zprávou první, pak ti, co jsou online. */
@Composable
private fun ChatPicker() {
    val s = LocalStrings.current
    val link = FriendsLink
    val close = { link.picking = false }
    androidx.activity.compose.BackHandler(onBack = close)
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null, onClick = close)) {
        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 66.dp).width(300.dp).heightIn(max = 262.dp).forgedPanel(alpha = 0.97f)
                .clickable(remember { MutableInteractionSource() }, null) {}.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Label(s.chatPick.uppercase(), 1.dp, 12f, BronzeText)
            if (!link.connected || link.friends.isEmpty()) Text(
                if (link.connected) s.frEmpty else link.problem.ifEmpty { s.frConnecting }, Modifier.padding(vertical = 14.dp), textAlign = TextAlign.Center, style = obsLabelStyle(12.5.sp, ObsTextMuted, 0.2.sp)
            ) else {
                val list  = link.friends.sortedWith(compareByDescending<Friend> { it.unread > 0 }.thenBy { it.status == FriendStatus.OFFLINE })
                val state = rememberLazyListState()
                LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth().then(if (list.size > 4) Modifier.scrollRail(state) else Modifier), state = state, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(list, key = { it.code }) { f ->
                        Row(
                            Modifier.fillMaxWidth().height(46.dp).forgedField().clickable { SoundManager.playMenuTap(); link.talk(f.code) }.padding(start = 8.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            val off = f.status == FriendStatus.OFFLINE
                            AvatarPlateSmall(f.avatar, 34.dp, off)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                NameCode(f, 1.dp, 13f, if (off) ObsTextMuted else ObsText)
                                StatusLine(f, 1.dp, 10f)
                            }
                            UnreadBadge(f.unread)
                        }
                    }
                }
            }
        }
    }
}

/** Nové zprávy pod sebou vlevo dole (vpravo dole jsou odměny). Ťuknutí otevře rozhovor, jinak samy zmizí. */
@Composable
private fun ChatBubbles() = Column(
    // V menu je pod nimi Obchod; v zápase visí pod portrétem, ať nezakryjí životy hradu a ruku
    Modifier.fillMaxSize().padding(start = 12.dp, top = if (FriendsLink.inMatch) 152.dp else 0.dp, bottom = 84.dp),
    verticalArrangement = if (FriendsLink.inMatch) Arrangement.Top else Arrangement.Bottom
) {
    FriendsLink.bubbles.takeLast(if (FriendsLink.inMatch) 2 else 3).forEach { b -> key(b.id) {
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        LaunchedEffect(Unit) { delay(8000); shown.targetState = false; delay(400); FriendsLink.dropBubble(b.id) }
        AnimatedVisibility(shown, enter = slideInHorizontally { -it / 2 } + fadeIn(), exit = fadeOut() + shrinkVertically()) {
            Row(
                Modifier.padding(top = 6.dp).width(if (FriendsLink.inMatch) 250.dp else 290.dp).dialogFrame(22.dp).clickable { SoundManager.playMenuTap(); FriendsLink.talk(b.code) }
                    .padding(start = 16.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarPlateSmall(b.avatar, 34.dp, false)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Label(b.name, 1.dp, 12f, Color(0xFFFFE2A6))
                    Text(b.text, maxLines = 2, overflow = TextOverflow.Ellipsis, color = ObsText, fontSize = 12.5.sp, lineHeight = 15.5.sp)
                }
                Box(Modifier.size(34.dp).clickable { FriendsLink.dropBubble(b.id) }, contentAlignment = Alignment.Center) { Label("×", 1.dp, 18f, ObsTextMuted) }
            }
        }
    } }
}

@Composable
private fun InviteDialog(inv: MatchInvite, deck: DeckChoice, mine: Boolean, onDeck: () -> Unit) {
    val s = LocalStrings.current
    val left by produceState(30, inv.id) {
        while (true) { value = ((inv.until - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0); delay(250) }
    }
    LaunchedEffect(inv.id) { if (!mine) SoundManager.playCustom(R.raw.fxs_kov) }
    androidx.activity.compose.BackHandler { if (mine) FriendsLink.cancelInvite() else FriendsLink.answer(false) }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.78f)).clickable(remember { MutableInteractionSource() }, null) {},
        contentAlignment = Alignment.Center
    ) {
        DialogPanel(Modifier.width(400.dp), bottomPadding = 24.dp, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DialogTitle(s.frInviteTitle)
            AvatarPlateSmall(inv.friend.avatar, 72.dp, false)
            NameCode(inv.friend, 1.dp, 19f, ObsText)
            val mode = if (inv.superRandom) s.lbModeSuperRandom else "Constructed"
            Text((if (mine) s.frWaiting else s.frChallenges).format(mode), style = obsLabelStyle(14.sp, ObsText).copy(textAlign = TextAlign.Center))
            Label(s.frUnrated, 1.dp, 11.5f, ObsTextMuted)
            if (!inv.superRandom) DeckRow(deck, onDeck)
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                if (mine) ObsButton(s.frCancel, Modifier.width(150.dp).height(38.dp), fontSize = 13.sp) { FriendsLink.cancelInvite() }
                else {
                    ObsButton(s.frDecline, Modifier.width(140.dp).height(38.dp), fontSize = 13.sp) { FriendsLink.answer(false) }
                    ObsButton(s.frAccept, Modifier.width(140.dp).height(38.dp), primary = true, fontSize = 13.sp) { FriendsLink.answer(true) }
                }
            }
            Label(s.frExpires.format(left), 1.dp, 11.5f, ObsTextMuted)
        }
    }
}
