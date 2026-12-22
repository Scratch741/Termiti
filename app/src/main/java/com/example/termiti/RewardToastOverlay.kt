package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val XpColor     = Color(0xFF7EE8A2)
private val GoldColor   = Gold  // → GameColors.kt
private val GemColor    = Color(0xFF6EE0F0)
private val LevelColor  = Color(0xFFF2C868)

/**
 * Overlay toast vpravo dole – zobrazí odměny (XP, zlato, drahokamy, level-up).
 * Umísti do hlavního Surface v MainActivity jako poslední child.
 */
@Composable
fun RewardToastOverlay() {
    var currentEvent by remember { mutableStateOf<RewardNotifier.RewardEvent?>(null) }
    var visible      by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        RewardNotifier.events.collect { event ->
            // Pokud je toast viditelný, krátce počkej před dalším
            if (visible) {
                visible = false
                delay(300)
            }
            currentEvent = event
            visible = true
            delay(5200)
            visible = false
            delay(350)
            currentEvent = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(end = 4.dp, bottom = 12.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        AnimatedVisibility(
            visible = visible,
            enter   = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
            exit    = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut()
        ) {
            currentEvent?.let { ev ->
                RewardToastCard(ev)
            }
        }
    }
}

/** Malé okno ve stejném kovaném rámu s bronzovou deskou jako dialogy; nová úroveň má pod sebou žár. */
@Composable
private fun RewardToastCard(ev: RewardNotifier.RewardEvent) {
    val title = if (ev.levelUp) "LEVEL ${ev.newLevel}" else ev.source
    val icon  = if (ev.levelUp) R.drawable.trophy_icon else ev.iconRes
    Row(
        modifier = Modifier
            .padding(12.dp)                       // místo pro žár a drápy rámu během příjezdu
            .then(if (ev.levelUp) Modifier.forgedGlow(Color(0xFFFF8A30)) else Modifier)
            .widthIn(min = 190.dp, max = 300.dp)
            .dialogFrame(26.dp)
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        if (icon != null) Box(Modifier.size(36.dp).forgedDisc(), contentAlignment = Alignment.Center) {
            Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp), contentScale = ContentScale.Fit)
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (title.isNotEmpty()) Text(
                title,
                style    = obsLabelStyle(if (ev.levelUp) 17.sp else 12.sp, if (ev.levelUp) LevelColor else Color(0xFFFFE2A6)).copy(shadow = DialogTextShadow),
                maxLines = 2
            )
            if (ev.note.isNotEmpty()) Text(ev.note, style = obsLabelStyle(9.5.sp, ObsText).copy(shadow = DialogTextShadow))
            // Odměny (čistě informační bublina – např. splněný quest – je nemá)
            if (ev.xp > 0 || ev.gold > 0 || ev.gems > 0) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (ev.xp   > 0) RewardChip(R.drawable.star_icon,     "+${ev.xp} XP", XpColor)
                if (ev.gold > 0) RewardChip(R.drawable.goldcoin_icon, "+${ev.gold}",  GoldColor)
                if (ev.gems > 0) RewardChip(R.drawable.diamond_icon,  "+${ev.gems}",  GemColor)
            }
        }
    }
}

@Composable
private fun RewardChip(@DrawableRes iconRes: Int, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(14.dp))
        Text(value, style = obsLabelStyle(13.sp, color).copy(shadow = DialogTextShadow))
    }
}
