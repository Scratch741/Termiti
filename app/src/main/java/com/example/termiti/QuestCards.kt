package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val QuestGoldText = Color(0xFFF2C14E)
private val QuestXpText   = Color(0xFF7EE8A2)
private val QuestGemText  = Color(0xFF7EC8E3)
private val QuestGrey     = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.15f) })

/** Denní úkoly: tři karty vedle sebe. Jeden nesplněný úkol denně jde po potvrzení vyměnit za jiný. */
@Composable
internal fun QuestTab(onProfileChanged: () -> Unit) {
    val s = LocalStrings.current
    val quests    = QuestManager.quests
    val canReroll = !QuestManager.rerolledToday
    var swapId by remember { mutableStateOf<String?>(null) }

    // Aplikace mohla zůstat otevřená přes půlnoc
    LaunchedEffect(Unit) { QuestManager.refresh() }
    // Nový den vyplatí nevyzvednuté odměny – peněženka se musí překreslit
    LaunchedEffect(quests) { onProfileChanged() }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f).padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            quests.forEachIndexed { i, q ->
                key(i) {
                    QuestCard(
                        q, canSwap = canReroll && !q.completed, Modifier.weight(1f).fillMaxHeight(),
                        onClaim = { QuestManager.claimQuest(q.id); onProfileChanged() },
                        onSwap  = { swapId = q.id }
                    )
                }
            }
        }
        Text(
            if (canReroll && quests.any { !it.completed }) s.questsHintSwap else s.questsReset,
            style = obsLabelStyle(10.5.sp, BronzeText).copy(shadow = Shadow(Color.Black, blurRadius = 6f)), maxLines = 1
        )
    }

    quests.find { it.id == swapId }?.let { q ->
        SwapDialog(q, onDismiss = { swapId = null }) { swapId = null; QuestManager.reroll(q.id) }
    }
}

@Composable
private fun QuestCard(quest: DailyQuest, canSwap: Boolean, modifier: Modifier, onClaim: () -> Unit, onSwap: () -> Unit) {
    val s = LocalStrings.current
    // Vyměněný úkol se otočí jako karta: v půlce otáčky se prohodí obsah
    var shown by remember { mutableStateOf(quest) }
    val turn = remember { Animatable(0f) }
    LaunchedEffect(quest) {
        if (quest.id != shown.id) {
            turn.animateTo(90f, tween(150)); shown = quest
            turn.snapTo(-90f); turn.animateTo(0f, tween(190))
        } else shown = quest
    }
    val q = shown

    Box(
        modifier
            .graphicsLayer { rotationY = turn.value; cameraDistance = 14f * density }
            .then(if (q.canClaim) Modifier.forgedGlow(Color(0xFFFF7A28).copy(alpha = 0.55f), 8.dp) else Modifier)
    ) {
        Column(
            Modifier.fillMaxSize().padding(CLAWS_INSET).background(Color(0xFF14100D)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
                Image(
                    painterResource(q.type.artRes), contentDescription = null,
                    modifier = Modifier.fillMaxSize().alpha(if (q.claimed) 0.4f else 1f),
                    contentScale = ContentScale.Crop, colorFilter = if (q.claimed) QuestGrey else null
                )
                // malba dole přejde do desky s textem
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xFF14100D))))
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 38.dp).padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
                Text(
                    q.label(), color = if (q.claimed) ObsTextMuted else ObsText, fontSize = 13.sp, lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 3,
                    style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading)   // řádky podobně dlouhé, bez osamělého slova
                )
            }
            Row(
                Modifier.padding(start = 7.dp, top = 4.dp, end = 7.dp, bottom = 5.dp).alpha(if (q.claimed) 0.45f else 1f).shrinkToWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                if (q.rewardGold > 0) QuestReward(R.drawable.goldcoin_icon, "${q.rewardGold}", QuestGoldText)
                if (q.rewardXp   > 0) QuestReward(R.drawable.star_icon,     "${q.rewardXp}",   QuestXpText)
                if (q.rewardGems > 0) QuestReward(R.drawable.diamond_icon,  "${q.rewardGems}", QuestGemText)
            }
            // Spodní řádek má stálou výšku: postup → Převzít → Splněno, karty zůstanou stejné
            Box(Modifier.fillMaxWidth().height(34.dp).padding(start = 8.dp, end = 8.dp, bottom = 7.dp), contentAlignment = Alignment.Center) {
                when {
                    q.claimed  -> Text(s.questDone.uppercase(), style = obsLabelStyle(12.sp, BronzeText, 1.sp))
                    q.canClaim -> ObsButton(s.questClaim, Modifier.fillMaxSize(), primary = true, fontSize = 12.sp, onClick = onClaim)
                    else -> Box(
                        Modifier.fillMaxWidth().height(17.dp).forgedGauge(Bronze) { q.progress.toFloat() / q.target },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${q.progress} / ${q.target}", style = obsLabelStyle(11.sp, Color.White)
                            .copy(shadow = Shadow(Color.Black, blurRadius = 5f)))
                    }
                }
            }
        }
        Box(Modifier.matchParentSize().forgedClaws(if (q.canClaim) ForgedWarm else null))
        if (canSwap) ObsButton(
            "↺", Modifier.align(Alignment.TopEnd).padding(top = 9.dp, end = 9.dp).size(30.dp),
            fontSize = 17.sp, paddingH = 0.dp, onClick = onSwap
        )
    }
}

@Composable
private fun QuestReward(@DrawableRes iconRes: Int, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(15.dp))
        Text(text, style = obsLabelStyle(13.sp, color), maxLines = 1)
    }
}

/** Upozornění před výměnou: co zmizí a že druhá výměna dnes už nebude. */
@Composable
private fun SwapDialog(quest: DailyQuest, onDismiss: () -> Unit, onSwap: () -> Unit) {
    val s = LocalStrings.current
    GameDialog(onDismissRequest = onDismiss) {
        DialogPanel(Modifier.width(380.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            DialogTitle(s.questSwapQ, fontSize = 17.sp)
            Text(quest.label(), color = ObsText, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(
                if (quest.progress > 0) s.questSwapLoss.format(quest.progress, quest.target) + " " + s.questSwapOnce else s.questSwapOnce,
                color = DialogTextMuted, fontSize = 13.sp, textAlign = TextAlign.Center
            )
            Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ObsButton(s.questKeep, Modifier.width(130.dp).height(36.dp), fontSize = 13.sp, onClick = onDismiss)
                ObsButton(s.questSwap, Modifier.width(130.dp).height(36.dp), primary = true, fontSize = 13.sp, onClick = onSwap)
            }
        }
    }
}
