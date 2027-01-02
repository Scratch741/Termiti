package com.example.termiti

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Zpráva v rozhovoru; [n] roste, [mine] = psal jsem ji já. [text] má sprostá slova s hvězdičkami, [raw] je původní znění. */
data class ChatMessage(val n: Int, val mine: Boolean, val at: Long, val text: String, val raw: String = text) {
    /** Co hráč uvidí podle filtru v nastavení. */
    fun shown(filter: Boolean = GameSettings.matureFilter) = if (filter) text else raw
}

internal const val CHAT_MAX = 200

/** Rozhovor s přítelem. Panel drží velikost (kámen by se pod textem posouval), nad klávesnici se zvedne jen obsah. */
@Composable
internal fun ChatScreen(friend: Friend, onInvite: () -> Unit, onBack: () -> Unit) {
    val s = LocalStrings.current
    val link = FriendsLink
    var input by rememberSaveable(friend.code) { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var reporting by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)
    DisposableEffect(friend.code) { link.openChat(friend.code); onDispose { link.closeChat() } }
    // Napsaný text zmizí, až když ho server přijme: po chybě o něj hráč nepřijde
    LaunchedEffect(link.chatAccepted) { if (link.chatAccepted > 0 && input.trim() == link.chatSending) input = "" }
    val send = { if (input.isNotBlank()) link.sendChat(input.trim()) }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.82f)).clickable(remember { MutableInteractionSource() }, null) {}) {
        // Klávesnice se měří od kraje obrazovky, hra může mít pod sebou pruh (tablet)
        val density = LocalDensity.current
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val below = ((LocalScreenSize.current?.height ?: maxHeight) - maxHeight) / 2
            val ime   = (with(density) { WindowInsets.ime.getBottom(density).toDp() } - below).coerceAtLeast(0.dp)
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = 8.dp).width(660.dp).height(maxHeight - 16.dp).forgedPanel(alpha = 0.97f)
                    .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = maxOf(12.dp, ime)),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarPlateSmall(friend.avatar, 40.dp, friend.status == FriendStatus.OFFLINE)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        NameCode(friend, 1.dp, 15f, ObsText)
                        StatusLine(friend, 1.dp, 11f)
                    }
                    if (link.myTurn) Box(Modifier.forgedTag(Gold).padding(horizontal = 12.dp, vertical = 6.dp)) { Text(s.chatYourTurn, style = obsLabelStyle(12.sp, Gold), maxLines = 1) }
                    if (friend.status == FriendStatus.ONLINE && !link.inMatch) ObsButton(s.frInvite, Modifier.width(96.dp).height(34.dp), fontSize = 12.sp, paddingH = 4.dp, onClick = onInvite)
                    ObsButton("⋮", Modifier.size(38.dp, 34.dp), fontSize = 16.sp, paddingH = 0.dp) { menu = true }
                    ObsButton("×", Modifier.size(38.dp, 34.dp), fontSize = 18.sp, paddingH = 0.dp, onClick = onBack)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Bronze.copy(alpha = 0.5f)))
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val list = link.chat
                    if (list == null || !link.connected) ChatNote(link.problem.ifEmpty { s.frConnecting })
                    else if (list.isEmpty()) ChatNote(s.chatEmpty)
                    else {
                        val state = rememberLazyListState()
                        LaunchedEffect(list.last().n) { state.animateScrollToItem(0) }
                        LazyColumn(Modifier.fillMaxSize(), state = state, reverseLayout = true, verticalArrangement = Arrangement.Bottom) {
                            items(list.size, key = { list[list.lastIndex - it].n }) { i ->
                                val at = list.lastIndex - i
                                Bubble(list[at], last = !sameBreath(list[at], list.getOrNull(at + 1)))
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicTextField(
                        value = input, onValueChange = { input = it.replace('\n', ' ').take(CHAT_MAX) }, singleLine = true, enabled = link.chatRules,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp), cursorBrush = SolidColor(Gold),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxSize().forgedField().padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                                if (input.isEmpty()) Text(s.chatHint, color = ObsTextMuted, fontSize = 13.sp, maxLines = 1)
                                inner()
                            }
                        }
                    )
                    ObsButton(s.chatSend, Modifier.width(110.dp).fillMaxHeight(), primary = true, enabled = input.isNotBlank() && link.connected && link.chatRules, fontSize = 13.sp, paddingH = 4.dp) { send() }
                }
            }
        }
    }
    if (link.connected && !link.chatRules) ChoiceOverlay(s.chatRulesTitle, s.chatRulesText, onDismiss = onBack, choices = listOf(
        Choice(s.close, onClick = onBack), Choice(s.chatAgree, primary = true) { link.agreeChatRules() }
    ))
    else if (reporting) ChoiceOverlay(s.chatReport, s.chatReportWhy, onDismiss = { reporting = false }, choices = listOf(Choice(s.back2) { reporting = false }), extra = {
        val reasons = listOf("INSULT" to s.reportInsult, "THREAT" to s.reportThreat, "HARASS" to s.reportHarass, "SPAM" to s.reportSpam, "SCAM" to s.reportScam, "OTHER" to s.reportOther)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            reasons.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (code, label) -> ObsButton(label, Modifier.width(150.dp).height(36.dp), fontSize = 11.sp, paddingH = 6.dp) { link.reportChat(code); reporting = false } }
                }
            }
        }
    })
    else if (menu) ChoiceOverlay("${friend.name} #${friend.code}", s.chatReportMsg, onDismiss = { menu = false }, choices = listOf(
        Choice(s.close) { menu = false },
        Choice(s.chatReport) { menu = false; reporting = true },
        Choice(s.frBlock, color = Color(0xFFE08A7A)) { link.act("block", friend.code); menu = false; onBack() }
    ))
}

@Composable
private fun ChatNote(text: String) = Text(text, style = obsLabelStyle(13.sp, ObsTextMuted).copy(textAlign = TextAlign.Center))

/** Patří další zpráva k téže promluvě? Stejný pisatel do pěti minut: drží u sebe a čas je jen pod poslední. */
internal fun sameBreath(m: ChatMessage, next: ChatMessage?) = next != null && next.mine == m.mine && next.at - m.at < 300_000

/** Zpráva bez rámečku: malba, která se směrem od pisatele ztrácí v kameni okna. Moje vpravo v bronzu, přítelova vlevo v tmavém. */
@Composable
private fun Bubble(m: ChatMessage, last: Boolean) = Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
    Column(
        Modifier.padding(bottom = if (last) 10.dp else 2.dp).widthIn(max = 460.dp).paintedStroke(m.mine)
            .padding(start = if (m.mine) 44.dp else 12.dp, end = if (m.mine) 12.dp else 44.dp, top = 5.dp, bottom = 5.dp),
        horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start
    ) {
        Text(m.shown(), color = TextPrimary, fontSize = 13.5.sp, lineHeight = 18.sp)
        if (last) Text(chatTime(m.at, System.currentTimeMillis()), color = ObsTextMuted, fontSize = 9.5.sp, lineHeight = 12.sp)
    }
}

/** Dnes jen hodiny, jinak i datum. */
internal fun chatTime(at: Long, now: Long, zone: java.util.TimeZone = java.util.TimeZone.getDefault()): String {
    fun day(t: Long) = Math.floorDiv(t + zone.getOffset(t), 86_400_000L)
    return java.text.SimpleDateFormat(if (day(at) == day(now)) "H:mm" else "d. M. H:mm", java.util.Locale.ROOT).apply { timeZone = zone }.format(java.util.Date(at))
}

/** Tlačítko zpráv u přítele; červený kámen = počet nepřečtených. */
@Composable
internal fun ChatButton(unread: Int, modifier: Modifier, onClick: () -> Unit) = Box(modifier, contentAlignment = Alignment.Center) {
    ObsButton("", Modifier.fillMaxSize(), fontSize = 12.sp, paddingH = 0.dp, onClick = onClick)
    Image(androidx.compose.ui.res.painterResource(R.drawable.fx_chat), LocalStrings.current.chatHint, Modifier.fillMaxHeight(0.56f), contentScale = androidx.compose.ui.layout.ContentScale.FillHeight)
    UnreadBadge(unread, Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-7).dp))
}

/** Červený kámen s počtem nepřečtených; bez nich nic. */
@Composable
internal fun UnreadBadge(unread: Int, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    if (unread > 0) GemNumber(if (unread > 9) "9+" else "$unread", remember { costBadgeBitmap(context, R.drawable.card_frame_attack) }, 20.dp, modifier)
}
