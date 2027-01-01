package com.example.termiti

import android.content.ClipData
import android.content.ClipboardManager
import android.os.SystemClock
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
private val FrLine  = Bronze.copy(alpha = 0.5f)

/** Seznam přátel, vlastní kód, žádosti a blokovaní. Rozměry jsou v 1/720 výšky obrazovky jako v návrhu. */
@Composable
internal fun FriendsScreen(onBack: () -> Unit) {
    val s    = LocalStrings.current
    val link = FriendsLink
    val context = LocalContext.current
    var adding by remember { mutableStateOf(false) }
    var menuOf by remember { mutableStateOf<Friend?>(null) }
    var invite by remember { mutableStateOf<Friend?>(null) }
    var chatWith by remember { mutableIntStateOf(0) }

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
                        !link.connected        -> Note(s.frConnecting, u)
                        link.friends.isEmpty() -> Note(s.frEmpty, u)
                        else -> {
                            val state = rememberLazyListState()
                            LazyColumn(
                                Modifier.weight(1f).fillMaxWidth().scrollRail(state), state = state,
                                verticalArrangement = Arrangement.spacedBy(u * 10)
                            ) {
                                items(link.friends, key = { it.code }) { f -> FriendRow(f, u, onInvite = { invite = f }, onMenu = { menuOf = f }, onChat = { chatWith = f.code }) }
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
                    Spacer(Modifier.height(u * 14))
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
    if (chatWith != 0) {
        val f = link.friends.firstOrNull { it.code == chatWith }
        if (f != null) ChatScreen(f, onInvite = { invite = f }, onBack = { chatWith = 0 })
        else if (link.connected) LaunchedEffect(Unit) { chatWith = 0 }   // mezitím mě odebral
    }
    menuOf?.let { f ->
        ChoiceOverlay("${f.name} #${f.code}", s.frMenuMsg, onDismiss = { menuOf = null }, choices = listOf(
            Choice(s.close) { menuOf = null },
            Choice(s.frRemove) { link.act("remove", f.code); menuOf = null },
            Choice(s.frBlock, color = Color(0xFFE08A7A)) { link.act("block", f.code); menuOf = null }
        ))
    }
    invite?.let { f ->
        ChoiceOverlay(s.frInviteTitle, "${f.name} #${f.code}\n${s.frUnrated}", onDismiss = { invite = null }, choices = listOf(
            Choice("Constructed", primary = true) { link.invite(f, false); invite = null },
            Choice(s.lbModeSuperRandom, primary = true) { link.invite(f, true); invite = null }
        ))
    }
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

/** Tečka a stav: online, hraje, nebo kdy tu byl naposledy. */
@Composable
internal fun StatusLine(f: Friend, u: Dp, size: Float) {
    val s = LocalStrings.current
    val (color, text) = when (f.status) {
        FriendStatus.ONLINE  -> FrGreen to s.frOnline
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

/** Přijatá nebo odeslaná výzva a krátké zprávy; kreslí se nad celou hrou. */
@Composable
internal fun FriendsOverlay() {
    val link = FriendsLink
    link.incoming?.let { InviteDialog(it, mine = false) } ?: link.outgoing?.let { InviteDialog(it, mine = true) }
    if (link.note.isNotEmpty()) Box(Modifier.fillMaxSize().padding(top = 12.dp), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.forgedTag(Gold).padding(horizontal = 18.dp, vertical = 8.dp)) {
            Text(link.note, style = obsLabelStyle(14.sp, ObsText).copy(textAlign = TextAlign.Center))
        }
    }
}

@Composable
private fun InviteDialog(inv: MatchInvite, mine: Boolean) {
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
