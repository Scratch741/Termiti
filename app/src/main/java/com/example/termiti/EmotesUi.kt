package com.example.termiti

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Zpráva v zápase: [id] = pořadí v [emoteTexts], [seq] odliší dvě stejné po sobě. */
data class Emote(val id: Int, val seq: Int)

internal const val EMOTE_COUNT = 6
/** Pořadí je součást protokolu: nové zprávy jen na konec (a zvednout EMOTES v GameSession.js). */
private fun emoteTexts(s: AppStrings) = listOf(s.emoteHello, s.emoteLuck, s.emoteNice, s.emoteThanks, s.emoteThinking, s.emoteGg)

/** Rychlé zprávy soupeři pod mým portrétem, dole ztlumení a moje statistiky; klepnutí vedle nebo Zpět ji zavře. */
@Composable
internal fun EmotePanel(vm: OnlineLobbyViewModel, onStats: () -> Unit, onDismiss: () -> Unit) {
    val s = LocalStrings.current
    androidx.activity.compose.BackHandler { onDismiss() }
    var wait by remember { mutableLongStateOf(vm.emoteWait()) }
    LaunchedEffect(Unit) { while (true) { wait = vm.emoteWait(); delay(200L) } }
    Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss)) {
        Column(
            Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 112.dp).width(292.dp).forgedPanel(alpha = 0.97f)
                .clickable(remember { MutableInteractionSource() }, null) {}.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            emoteTexts(s).chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    pair.forEachIndexed { i, text ->
                        ObsButton(text, Modifier.weight(1f).height(38.dp), enabled = wait <= 0L, fontSize = 12.sp, paddingH = 4.dp) {
                            vm.sendEmote(row * 2 + i); onDismiss()
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                ObsButton(if (vm.emotesMuted) s.emoteUnmute else s.emoteMute, Modifier.weight(1f).height(36.dp), fontSize = 11.sp, paddingH = 4.dp) {
                    vm.toggleEmotesMuted(); onDismiss()
                }
                ObsButton(s.emoteStats, Modifier.weight(1f).height(36.dp), fontSize = 11.sp, paddingH = 4.dp, onClick = onStats)
            }
        }
    }
}

/** Bubliny pod portréty: moje vlevo, soupeřova vpravo. Nezachytávají dotyky. */
@Composable
internal fun EmoteBubbles(vm: OnlineLobbyViewModel) {
    val texts = emoteTexts(LocalStrings.current)
    Box(Modifier.fillMaxSize()) {
        for (mine in listOf(true, false)) {
            val now = (if (mine) vm.myEmote else vm.oppEmote).value
            var last by remember { mutableStateOf<Emote?>(null) }   // text drží i během mizení
            if (now != null) last = now
            AnimatedVisibility(
                now != null,
                Modifier.align(if (mine) Alignment.TopStart else Alignment.TopEnd).padding(start = 10.dp, end = 10.dp, top = 114.dp),
                enter = fadeIn() + scaleIn(initialScale = 0.7f, transformOrigin = TransformOrigin(if (mine) 0.15f else 0.85f, 0f)),
                exit = fadeOut()
            ) {
                Text(
                    last?.let { texts[it.id] }.orEmpty(),
                    Modifier.widthIn(min = 76.dp, max = 190.dp).forgedPanel(alpha = 0.97f).padding(horizontal = 14.dp, vertical = 10.dp),
                    textAlign = TextAlign.Center, style = obsLabelStyle(13.sp, ObsText, 0.3.sp)
                )
            }
        }
    }
}
