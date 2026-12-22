package com.example.termiti

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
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
 */
fun Modifier.scrollRail(state: ScrollState): Modifier {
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
    .padding(end = SCROLL_RAIL_RESERVE)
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
        if (max > 0 && max != Int.MAX_VALUE) {
            val h      = RAIL_WIDTH.toPx()
            val y      = size.height - h
            val share  = (size.width / (size.width + max)).coerceIn(minOf(24.dp.toPx() / size.width, 1f), 1f)
            val from   = (1f - share) * state.value / max
            inset(0f, y, 0f, 0f) { drawGauge(RailMetal, from, from + share) }
        }
    }
    .padding(bottom = SCROLL_RAIL_RESERVE)
}

private fun DrawScope.drawRail(visibleShare: Float, position: Float) {
    val share = visibleShare.coerceIn(minOf(24.dp.toPx() / size.height, 1f), 1f)
    val from  = (1f - share) * position
    inset(size.width - RAIL_WIDTH.toPx(), 0f, 0f, 0f) { drawGauge(RailMetal, from, from + share, vertical = true) }
}
