package com.example.termiti

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Karta v okně změn: co se změnilo v katalogu a kolik kopií kvůli limitu zmizelo. */
data class CardChangeRow(val card: Card, val diff: CardDiff?, val limit: CardLimitChange?) {
    val removed: Int get() = limit?.let { maxOf(it.fromCollection, it.fromDecks) } ?: 0
}

/** Pořadí podle toho, jak moc se to hráče týká: zmizelé kopie, změna hry karty, jen rarita. */
internal fun cardChangeRows(cards: List<Card>, report: CardLimitReport?, diffs: List<CardDiff>): List<CardChangeRow> {
    val byId = diffs.associateBy { it.cardId }
    val limits = report?.changes.orEmpty().associateBy { it.cardId }
    return cards.filter { it.id in byId || it.id in limits }
        .map { CardChangeRow(it, byId[it.id], limits[it.id]) }
        .sortedBy { r -> when { r.removed > 0 -> 0; r.diff != null && r.diff != CardDiff(r.card.id, rarity = r.diff.rarity) -> 1; else -> 2 } }
}

private val ChangeNew = Color(0xFFFFE2A0)
private val ChangeOld = Color(0xFFC9BCA4)

private fun shift(label: String?, old: String, new: String, oldColor: Color = ChangeOld, newColor: Color = ChangeNew): AnnotatedString = buildAnnotatedString {
    if (label != null) append("$label ")
    withStyle(SpanStyle(color = oldColor)) { append(old) }
    append(" → ")
    withStyle(SpanStyle(color = newColor, fontWeight = FontWeight.Bold)) { append(new) }
}

@Composable
private fun changeLines(row: CardChangeRow): List<AnnotatedString> {
    val s = LocalStrings.current
    fun res(t: ResourceType) = when (t) {
        ResourceType.MAGIC -> s.resMagic; ResourceType.ATTACK -> s.resAttack
        ResourceType.STONES -> s.resStone; ResourceType.CHAOS -> s.resChaos
    }
    fun tone(r: Rarity) = lerp(rarityColor(r), Color.White, 0.35f)
    val d = row.diff
    return buildList {
        d?.cost?.let { (a, b) -> add(shift(s.cardChangeCost, "$a", "$b")) }
        d?.costType?.let { (a, b) -> add(shift(null, res(a), res(b))) }
        d?.values?.forEach { (a, b) -> add(shift(s.cardChangeValue, "$a", "$b")) }
        if (d?.reworked == true) add(AnnotatedString(s.cardChangeReworked))
        d?.combo?.let { add(AnnotatedString(if (it) s.cardChangeComboAdded else s.cardChangeComboRemoved)) }
        d?.rarity?.let { (a, b) -> add(shift(null, a.displayLabel, b.displayLabel, tone(a), tone(b))) }
        if (row.removed > 0 || d?.rarity?.let { (a, b) -> a.maxCopies != b.maxCopies } == true)
            add(AnnotatedString(s.limitChangeNewLimit.format(row.card.rarity.maxCopies)))
    }
}

/** Kovaná pečeť s počtem zmizelých kopií: řeřavý kámen v kovaném kroužku přes roh karty. */
@Composable
private fun RemovedSeal(count: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(27.dp)
            .forgedHoop(Color(0xFF1C0803))
            .background(Brush.radialGradient(listOf(Color(0xFF8E2412), Color(0xFF3B0D08), Color(0xFF140605))), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text("−$count", style = TextStyle(
            color = Color(0xFFFFE9C4), fontFamily = ObsNum, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 13.sp, textAlign = TextAlign.Center,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)))
    }
}

/** Okno po aktualizaci: karty, které se od poslední návštěvy změnily, a co přesně je na nich jiné. */
@Composable
fun CardChangesOverlay(
    rows       : List<CardChangeRow>,
    dustGained : Int,
    deckRemoved: Int,
    onDismiss  : () -> Unit
) {
    val s = LocalStrings.current
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) { detectTapGestures {} },
        contentAlignment = Alignment.Center
    ) {
        // Všechny karty mají stejně řádků, jinak by okno při posouvání měnilo výšku. Většina jich ale
        // tolik nepotřebuje → řada se o půlku obvyklého volného místa posune dolů, ať je uprostřed.
        val counts = rows.map { changeLines(it).size }
        val lineCount = counts.max()
        val line = 13.dp
        val windowHeight = 310.dp + line * lineCount + (if (dustGained > 0) 40.dp else 0.dp) + (if (deckRemoved > 0) 24.dp else 0.dp)
        val centering = (line * (lineCount - counts.average().toFloat()) / 2)
            .coerceIn(0.dp, (maxHeight - windowHeight - 8.dp).coerceAtLeast(0.dp))
        DialogPanel(
            // Víc než pět karet: užší okno, aby byla poslední uříznutá a bylo vidět, že jde listovat
            modifier = Modifier.widthIn(max = if (rows.size > 5) 592.dp else 624.dp),
            bottomPadding = 18.dp,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DialogTitle(s.limitChangeTitle, fontSize = 21.sp)
            Text(
                s.limitChangeSubtitle.format(rows.size) + if (dustGained > 0) "\n${s.limitChangeDismantled}" else "",
                color = TextPrimary, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 14.sp
            )
            val listState = rememberLazyListState()
            LazyRow(
                state = listState,
                modifier = Modifier.moreArrows(listState).horizontalScrollRail(listState),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp + centering)
            ) {
                items(rows, key = { it.card.id }) { row ->
                    Column(
                        Modifier.width(104.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Box {
                            CardView(card = row.card, canPlay = false, discardMode = false, onClick = {}, showFade = false, showGlow = false)
                            if (row.removed > 0) RemovedSeal(row.removed, Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-3).dp))
                        }
                        Spacer(Modifier.height(3.dp))
                        val lines = changeLines(row)
                        repeat(lineCount) { i ->
                            Text(lines.getOrNull(i) ?: AnnotatedString(" "), color = TextPrimary, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1, modifier = Modifier.shrinkToWidth())
                        }
                    }
                }
            }
            if (dustGained > 0) Text(s.limitChangeDust.format(dustGained), color = Teal, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            if (deckRemoved > 0) Text(s.limitChangeDecks.format(deckRemoved), color = TextPrimary, fontSize = 10.sp)
            ObsButton(
                text = s.limitChangeConfirm, modifier = Modifier.height(36.dp), primary = true,
                fontSize = 12.sp, paddingH = 28.dp, onClick = onDismiss
            )
        }
    }
}
