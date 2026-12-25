package com.example.termiti

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Délka tahu a rezervy na serveru (GameSession.js: TURN_SECONDS, TIMEBANK_SECONDS). */
private const val TURN_FULL_MS = 45_000f
private const val BANK_FULL_MS = 60_000f

private val ClockGold  = Color(0xFFF2CF83)
private val ClockAmber = Color(0xFFFFA238)
private val ClockRed   = Color(0xFFFF6247)
private val ClockDim   = Color(0xFFB3A690)

/**
 * Čas jednoho hráče online: [turnMs] čas tahu (jen na tahu), [bankMs] rezerva, ze které se bere, až tah dojde.
 * [waiting] = tah začal, ale odpočet ještě neběží (dobíhají animace) – číslo se neukazuje, jinak vypadá zaseknuté.
 */
internal data class PlayerClock(val active: Boolean, val turnMs: Long, val bankMs: Long, val waiting: Boolean = false) {
    /** Čas tahu došel a ubývá rezerva. */
    val onReserve get() = active && turnMs <= 0L
    val turnSec get() = (turnMs + 999) / 1000
    val bankSec get() = (bankMs + 999) / 1000
    val color get() = when {
        !active || waiting -> ClockDim
        onReserve        -> ClockRed
        turnMs <= 10_000 -> ClockAmber
        else             -> ClockGold
    }
}

/** Čas obou hráčů (můj, soupeřův) v okamžiku [now]. Server posílá zbývající ms, odpočítává se od přijetí zprávy. */
internal fun OnlineGameState.clocks(now: Long): Pair<PlayerClock, PlayerClock> {
    // Stojí: nový tah čeká na animace (TURN_READY), nebo tah právě skončil zahranou kartou
    // Další tah už ze serveru přišel a jen čeká na animace → čas dál neubíhá (jinak by pak poskočil zpět)
    val until    = if (clockStopAt > 0L) minOf(now, clockStopAt) else now
    val elapsed  = if (turnPaused || turnEnding) 0L else (until - receivedAt).coerceAtLeast(0L)
    val turnLeft = (turnRemainingMs - elapsed).coerceAtLeast(0L)
    val overtime = (elapsed - turnRemainingMs).coerceAtLeast(0L)   // o kolik už se čerpá rezerva hráče na tahu
    fun clock(active: Boolean, bank: Long) =
        PlayerClock(active, if (active) turnLeft else 0L, (bank - if (active) overtime else 0L).coerceAtLeast(0L), waiting = active && turnPaused)
    return clock(isMyTurn, timebankMeMs) to clock(!isMyTurn, timebankOppMs)
}

/** Server rozběhl odpočet tahu (TURN_TIMER). [side] = kdo je na tahu; null = neznámé. */
internal class TurnTimer(val turn: Int, val side: String?, val turnMs: Long, val bankMeMs: Long, val bankOppMs: Long, val at: Long)

/**
 * Převezme čas z [t], jen když patří témuž tahu. Číslo kola nestačí: oba hráči hrají v kole se stejným
 * číslem, takže druhý z nich dřív dostal starý odpočet prvního (39, 60 s…) a nenahlásil TURN_READY.
 */
internal fun OnlineGameState.withTurnTimer(t: TurnTimer?): OnlineGameState =
    if (t == null || !turnPaused || turnNumber != t.turn || (t.side != null && t.side != activeSide)) this
    else copy(turnRemainingMs = t.turnMs, timebankMeMs = t.bankMeMs, timebankOppMs = t.bankOppMs, receivedAt = t.at, turnPaused = false)

/** Zastaví čas na hodnotách ze serveru (soupeř vypadl); znovu ho rozběhne [withTurnTimer]. */
internal fun OnlineGameState.withPause(t: TurnTimer): OnlineGameState =
    if (turnNumber != t.turn || (t.side != null && t.side != activeSide)) this
    else copy(turnRemainingMs = t.turnMs, timebankMeMs = t.bankMeMs, timebankOppMs = t.bankOppMs, receivedAt = t.at, turnPaused = true)

/**
 * Čas na portrétu: hráči na tahu ubývá prsten a na jeho vnější straně je medailonek s časem tahu. Na vnitřní straně
 * (k surovinám) je menší medailonek s hodinami = rezerva; když se čerpá, zvětší se a čas tahu zmizí.
 * Šířka navazuje na [ArenaPortrait], portrét je uprostřed. [me] = levý roh.
 */
@Composable
internal fun PortraitClock(clock: PlayerClock, me: Boolean, modifier: Modifier = Modifier) {
    val out = if (me) (-35).dp else 35.dp
    Box(modifier.width(94.dp), contentAlignment = Alignment.TopCenter) {
        if (clock.active) ClockRing(clock)
        if (clock.active && !clock.onReserve && !clock.waiting) Medallion(clock.turnSec, clock.color, big = true, reserve = false, x = out)
        Medallion(clock.bankSec, if (clock.onReserve) ClockRed else ClockDim, big = clock.onReserve, reserve = true, x = -out)
    }
}

/** Kulatý štítek s číslem na prstenu; [reserve] = nahoře sedí přesýpací hodiny. */
@Composable
private fun Medallion(seconds: Long, color: Color, big: Boolean, reserve: Boolean, x: Dp) {
    val d = if (big) 31.dp else 26.dp
    val rim = if (reserve && big) listOf(Color(0xFFFF9A7E), ClockRed, Color(0xFF8E2416)) else listOf(Color(0xFFE9C27C), Color(0xFFA9793F), Color(0xFF5A3A1A))
    Box(Modifier.offset(x = x, y = 47.dp - d / 2).size(d), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2; val w = 1.6.dp.toPx()
            drawCircle(Color.Black.copy(alpha = 0.45f), r + 1.dp.toPx(), center + Offset(0f, 1.5.dp.toPx()))
            drawCircle(Color(0xFF0B090B), r)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF30272B), Color(0xFF0E0B0D)), center - Offset(0f, r * .3f), r * 1.2f), r - w)
            drawCircle(Brush.verticalGradient(rim), r - w, style = Stroke(w))
        }
        ClockNumber(seconds, color, if (big) 16.sp else 12.5.sp)
        if (reserve) Hourglass(color, Modifier.align(Alignment.TopCenter).offset(y = (-7).dp))
    }
}

@Composable
private fun Hourglass(sand: Color, modifier: Modifier = Modifier) = Canvas(modifier.size(8.dp, 10.5.dp)) {
    val w = size.width; val h = size.height; val bronze = Color(0xFFC99A55)
    drawPath(Path().apply { moveTo(w * .15f, h * .1f); lineTo(w * .85f, h * .1f); lineTo(w * .15f, h * .9f); lineTo(w * .85f, h * .9f); close() }, bronze, style = Stroke(1.dp.toPx()))
    drawPath(Path().apply { moveTo(w * .3f, h * .24f); lineTo(w * .7f, h * .24f); lineTo(w * .5f, h * .46f); close() }, sand)
    drawPath(Path().apply { moveTo(w * .5f, h * .62f); lineTo(w * .74f, h * .86f); lineTo(w * .26f, h * .86f); close() }, sand)
    for (y in listOf(.05f, .95f)) drawLine(bronze, Offset(0f, h * y), Offset(w, h * y), 1.6.dp.toPx())
}

@Composable
private fun ClockNumber(seconds: Long, color: Color, size: TextUnit) = Text(
    "$seconds", maxLines = 1,
    style = TextStyle(
        color = color, fontFamily = ObsNum, fontSize = size, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum",
        shadow = Shadow(Color.Black, Offset(0f, 2f), 4f)
    )
)

/** Oblouk kolem portrétu; dole je mezera pro jmenovku. */
@Composable
private fun ClockRing(clock: PlayerClock) {
    val target = if (clock.onReserve) clock.bankMs / BANK_FULL_MS else clock.turnMs / TURN_FULL_MS
    // Čas se počítá po půl sekundě, mezi tím oblouk ubývá plynule; na doplnění (nový tah) skočí
    val shown = animateFloatAsState(
        target.coerceIn(0f, 1f), if (target > 0.98f) snap() else tween(500, easing = LinearEasing), label = "clock"
    )
    val pulse = if (clock.onReserve) rememberInfiniteTransition(label = "reserve").animateFloat(
        0.25f, 0.7f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "pulse"
    ) else null
    val color = clock.color
    Canvas(Modifier.size(64.dp).graphicsLayer()) {
        val r = size.minDimension / 2 + 5.dp.toPx()
        val at = Offset(center.x - r, center.y - r); val box = Size(r * 2, r * 2)
        fun arc(c: Color, part: Float, w: Float) =
            drawArc(c, 134f, 272f * part, useCenter = false, topLeft = at, size = box, style = Stroke(w, cap = StrokeCap.Round))
        arc(Color(0xD90B0807), 1f, 6.dp.toPx())
        val f = shown.value
        if (f > 0f) {
            arc(color.copy(alpha = pulse?.value ?: 0.22f), f, 7.dp.toPx())
            arc(color, f, 3.dp.toPx())
        }
    }
}
