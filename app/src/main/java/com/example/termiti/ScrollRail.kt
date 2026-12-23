package com.example.termiti

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Šířka rolovací lišty a místo, které si pro ni seznam vpravo nechává. */
private val RAIL_WIDTH = 5.dp
internal val SCROLL_RAIL_RESERVE = 11.dp

private val RailMetal = Color(0xFF8A6234)

/**
 * Rolovací lišta u pravého okraje rolovaného seznamu: tmavá drážka
 * a bronzový jezdec, jehož délka odpovídá viditelné části obsahu. Když se obsah vejde celý,
 * nekreslí se nic. Obsahu vpravo ubere [SCROLL_RAIL_RESERVE], aby ho lišta nepřekrývala.
 *
 * Musí stát PŘED `verticalScroll(state)` – kreslí se do výřezu, ne do rolovaného obsahu.
 * [reserve] 0 = místo pro lištu se nevyhrazuje (okna, která se rolují jen na malém displeji).
 */
fun Modifier.scrollRail(state: ScrollState, reserve: Dp = SCROLL_RAIL_RESERVE): Modifier {
    return this.drawWithContent {
        drawContent()
        val max = state.maxValue
        if (max > 0 && max != Int.MAX_VALUE) {
            drawRail(
                visibleShare = size.height / (size.height + max),
                position     = state.value.toFloat() / max
            )
        }
    }
    .padding(end = reserve)
}

/** Totéž pro LazyColumn – poloha a délka jezdce se odhadují z viditelných položek. */
fun Modifier.scrollRail(state: LazyListState): Modifier {
    return this.drawWithContent {
        drawContent()
        val info    = state.layoutInfo
        val visible = info.visibleItemsInfo
        val total   = info.totalItemsCount
        if (total > 0 && visible.isNotEmpty() && (state.canScrollForward || state.canScrollBackward)) {
            val first    = visible.first()
            val avgSize  = visible.sumOf { it.size }.toFloat() / visible.size
            val content  = (avgSize * total).coerceAtLeast(1f)
            val viewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
            val scrolled = first.index * avgSize - first.offset
            val maxScroll = (content - viewport).coerceAtLeast(1f)
            drawRail(
                visibleShare = (viewport / content).coerceIn(0f, 1f),
                // Na konci seznamu jezdec vždy dosedne dolů, i když je odhad výšek nepřesný
                position     = if (!state.canScrollForward) 1f else (scrolled / maxScroll).coerceIn(0f, 1f)
            )
        }
    }
    .padding(end = SCROLL_RAIL_RESERVE)
}

/**
 * Vodorovná obdoba [scrollRail] pro řadu rolovanou do strany (`horizontalScroll`): lišta
 * u spodního okraje, obsahu ubere [SCROLL_RAIL_RESERVE] dole. Stát musí PŘED horizontalScroll.
 */
fun Modifier.horizontalScrollRail(state: ScrollState): Modifier {
    return this.drawWithContent {
        drawContent()
        val max = state.maxValue
        if (max > 0 && max != Int.MAX_VALUE) drawBottomRail(size.width / (size.width + max), state.value.toFloat() / max)
    }
    .padding(bottom = SCROLL_RAIL_RESERVE)
}

/** Totéž pro LazyRow s položkami STEJNÉ šířky. */
fun Modifier.horizontalScrollRail(state: LazyListState): Modifier {
    return this.drawWithContent {
        drawContent()
        val info  = state.layoutInfo
        val first = info.visibleItemsInfo.firstOrNull()
        if (first != null && (state.canScrollForward || state.canScrollBackward)) {
            val step     = (first.size + info.mainAxisItemSpacing).toFloat()
            val content  = step * info.totalItemsCount - info.mainAxisItemSpacing + info.beforeContentPadding + info.afterContentPadding
            val scrolled = first.index * step - first.offset
            drawBottomRail(size.width / content, (scrolled / (content - size.width).coerceAtLeast(1f)).coerceIn(0f, 1f))
        }
    }
    .padding(bottom = SCROLL_RAIL_RESERVE)
}

/** Šipky na okrajích řady, za kterými je další obsah. Stát musí PŘED horizontalScroll. */
fun Modifier.moreArrows(state: ScrollableState): Modifier = this.drawWithContent {
    drawContent()
    if (state.canScrollBackward) drawMoreArrow(left = true)
    if (state.canScrollForward) drawMoreArrow(left = false)
}

/** Okraj řady se ztmaví a uprostřed něj je zlatá šipka jako u listování v albu karet. */
private fun DrawScope.drawMoreArrow(left: Boolean) {
    val w     = 30.dp.toPx()
    val edge  = if (left) 0f else size.width          // kraj výřezu
    val inner = if (left) w else size.width - w
    drawRect(
        Brush.horizontalGradient(listOf(Color(0xD9000000), Color.Transparent), startX = edge, endX = inner),
        topLeft = Offset(minOf(edge, inner), 0f), size = Size(w, size.height)
    )
    val d  = if (left) 1f else -1f
    val x  = edge + d * 5.dp.toPx(); val back = x + d * 11.dp.toPx(); val h = 8.dp.toPx()
    val p  = Path().apply { moveTo(x, center.y); lineTo(back, center.y - h); lineTo(x + (back - x) * 0.72f, center.y); lineTo(back, center.y + h); close() }
    drawPath(p, Color.Black, style = Stroke(3.dp.toPx(), join = StrokeJoin.Round))
    drawPath(p, Brush.verticalGradient(listOf(Color(0xFFF6D88A), Color(0xFFC08040)), startY = center.y - h, endY = center.y + h))
}

private fun DrawScope.drawBottomRail(visibleShare: Float, position: Float) {
    val share = visibleShare.coerceIn(minOf(24.dp.toPx() / size.width, 1f), 1f)
    val from  = (1f - share) * position
    inset(0f, size.height - RAIL_WIDTH.toPx(), 0f, 0f) { drawGauge(RailMetal, from, from + share) }
}

private fun DrawScope.drawRail(visibleShare: Float, position: Float) {
    val share = visibleShare.coerceIn(minOf(24.dp.toPx() / size.height, 1f), 1f)
    val from  = (1f - share) * position
    inset(size.width - RAIL_WIDTH.toPx(), 0f, 0f, 0f) { drawGauge(RailMetal, from, from + share, vertical = true) }
}
