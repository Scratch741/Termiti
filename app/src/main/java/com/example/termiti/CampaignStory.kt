package com.example.termiti

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor
import kotlin.math.sin

/** Stránka příběhu: obraz přes celou obrazovku a text; [art] null = živé pozadí menu (Temný mág na trůnu). */
/** [button] = vlastní nápis místo „Pokračovat“. [top] = hlavní věc obrazu je nahoře: ořízne se spodek, ať ji nezakryje nadpis. [textTop] = text nahoře, protože hlavní věc je dole. [low] = výřez obrazu níž, ať se dole nic neuřízne. */
internal class StoryPage(@param:DrawableRes val art: Int?, val text: String, val top: Boolean = false, val button: String? = null, val textTop: Boolean = false, val low: Boolean = false)

internal fun epiloguePages(s: AppStrings) = listOf(
    StoryPage(R.drawable.pribeh_boure, s.campaignEpilogue1),
    StoryPage(R.drawable.pribeh_hodiny, s.campaignEpilogue2),
    StoryPage(R.drawable.pribeh_promena, s.campaignEpilogue3, top = true, button = s.campaignAccept),
    StoryPage(R.drawable.pribeh_synove, s.campaignEpilogue4, textTop = true, low = true),
    StoryPage(R.drawable.pribeh_synove, s.campaignEpilogue4b, textTop = true, low = true),
    StoryPage(null, s.campaignEpilogue5)
).flatMap { it.split() }

/** {name} v textu příběhu = jméno hráče z profilu. */
internal fun String.withPlayerName() = replace("{name}", PlayerProfileManager.profile?.name ?: "…")

/** Text rozdělený „||“ pokračuje na další stránce se stejným obrazem; vlastní nápis tlačítka [StoryPage.button] má první z nich. */
internal fun StoryPage.split(): List<StoryPage> =
    text.split("||").mapIndexed { i, t -> StoryPage(art, t.trim().withPlayerName(), top, button.takeIf { i == 0 }, textTop, low) }

/**
 * Prolog, mezihry a epilog kampaně: obraz se pomalu přibližuje, stoupají jiskry. Text je dole vedle tlačítek, nebo nahoře vedle nadpisu ([StoryPage.textTop]); ztmaví se jen pruh pod ním. Klepnutí = další strana.
 * Dlouhý text jde rozdělit na víc stran se stejným obrazem za sebou: obraz zůstane stát a vymění se jen text.
 * [comic] = scénka soupeře: bez nadpisu, jisker a přibližování, rychlé prolnutí. [onClose] = tlačítko Zpět.
 * [at] = stránku řídí volající (přehrávač všech cutscén), [onDone] pak znamená „další“.
 */
@Composable
internal fun CampaignStoryScreen(title: String?, pages: List<StoryPage>, comic: Boolean = false, onClose: (() -> Unit)? = null, at: Int? = null, onDone: () -> Unit) {
    val s = LocalStrings.current
    var ownPage by remember { mutableIntStateOf(0) }
    val page = at ?: ownPage
    val last = at != null || page == pages.lastIndex
    val fade = if (comic) 320 else 900
    val next = { if (last) onDone() else ownPage++ }
    // Text se vejde vedle nadpisu a tlačítek: jejich skutečná šířka, čeština a angličtina se liší
    val density = LocalDensity.current
    var titleW by remember { mutableIntStateOf(0) }
    var buttonsW by remember { mutableIntStateOf(0) }
    BackHandler(onBack = onClose ?: onDone)
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .clickable(remember { MutableInteractionSource() }, null) { if (!last || comic) next() }
    ) {
        val run = generateSequence(page) { i -> (i - 1).takeIf { it >= 0 && pages[it].art == pages[i].art } }.last()   // první strana s tímhle obrazem
        Crossfade(run, animationSpec = tween(fade), label = "story") { first ->
            val p = pages[first]
            var shown by remember { mutableIntStateOf(page) }
            if (first == run) shown = page
            val t = remember { mutableFloatStateOf(0f) }
            LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (true) withFrameNanos { t.floatValue = (it - t0) / 1e9f } }
            Box(Modifier.fillMaxSize()) {
                if (p.art == null) MenuScene()
                else Image(rememberNativePainter(p.art), null, Modifier.fillMaxSize().graphicsLayer {
                    val z = if (comic || GameSettings.reduceMotion) 1f else 1.02f + .1f * (1f - 1f / (1f + t.floatValue / 9f)); scaleX = z; scaleY = z
                    if (p.top) transformOrigin = TransformOrigin(.5f, 0f)
                }, alignment = if (p.top) Alignment.TopCenter else if (p.low) BiasAlignment(0f, .6f) else Alignment.Center, contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().drawBehind {
                    if (!comic) drawRect(Brush.verticalGradient(0f to Color(0x99000000), .18f to Color.Transparent))
                    drawRect(Brush.verticalGradient(.8f to Color.Transparent, 1f to Color(0x80050308)))
                    // Jiskry stoupají přes obraz
                    val u = size.height / 400f
                    for (k in 0 until if (comic) 0 else 26) {
                        fun h(n: Float): Float { val v = sin(n * 127.1f + 3.1f) * 43758.547f; return v - floor(v) }
                        val life = 4f + 4f * h(k + .3f); val z = t.floatValue / life + h(k * 5f); val q = z - floor(z)
                        val c = Offset(size.width * h(floor(z) * 17f + k) + sin(q * 6f + k) * 18f * u, size.height * (1.02f - q)); val a = sin(q * 3.1416f) * .7f
                        drawCircle(Brush.radialGradient(listOf(Color(0xFFFF7A2A), Color.Transparent), c, 6f * u), 6f * u, c, alpha = a * .7f, blendMode = BlendMode.Plus); drawCircle(Color(0xFFFFD9A0), 1.1f * u, c, alpha = a, blendMode = BlendMode.Plus)
                    }
                })
                val dark = Color(0xE6050308)
                Crossfade(shown, animationSpec = tween(320), label = "text") { i ->
                val p = pages[i]
                val t = remember { mutableFloatStateOf(0f) }
                LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (t.floatValue < 3f) withFrameNanos { t.floatValue = (it - t0) / 1e9f } }
                Box(Modifier.fillMaxSize()) { if (p.text.isNotBlank()) Box(
                    Modifier.align(if (p.textTop) Alignment.TopCenter else Alignment.BottomCenter).fillMaxWidth()
                        .background(if (p.textTop) Brush.verticalGradient(0f to dark, .55f to Color(0xB3050308), 1f to Color.Transparent) else Brush.verticalGradient(0f to Color.Transparent, .4f to Color(0xC0050308), 1f to dark))
                        .padding(
                            start = if (comic || !p.textTop) 40.dp else with(density) { titleW.toDp() } + 50.dp,
                            end = if (p.textTop) 40.dp else with(density) { buttonsW.toDp() } + 60.dp,
                            top = if (p.textTop) 12.dp else 34.dp, bottom = if (p.textTop) 32.dp else 16.dp
                        ),
                    contentAlignment = if (comic && p.textTop) Alignment.Center else Alignment.CenterStart
                ) {
                    Text(
                        p.text, color = Color(0xFFF3E7CC), fontSize = 16.sp, lineHeight = 21.sp, textAlign = if (comic && p.textTop) TextAlign.Center else TextAlign.Start,
                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 8f), lineBreak = LineBreak.Paragraph),
                        modifier = Modifier.widthIn(max = 640.dp)
                            .graphicsLayer { val a = ((t.floatValue - if (comic) .1f else .45f) / if (comic) .3f else .8f).coerceIn(0f, 1f); alpha = a; translationY = (1f - a) * 10.dp.toPx() }
                    )
                } }
                }
            }
        }
        if (title != null) DialogTitle(title, Modifier.align(Alignment.TopStart).padding(start = 34.dp, top = 14.dp).widthIn(min = 200.dp).onSizeChanged { titleW = it.width }, fontSize = 18.sp)
        Column(Modifier.align(Alignment.BottomEnd).padding(bottom = 16.dp, end = 40.dp).width(IntrinsicSize.Max).onSizeChanged { buttonsW = it.width }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!last) ObsButton(s.campaignSkip, Modifier.fillMaxWidth().height(38.dp), fontSize = 12.sp, paddingH = 24.dp, onClick = onDone)
            ObsButton(pages[page].button ?: s.campaignContinue, Modifier.fillMaxWidth().height(38.dp), primary = true, fontSize = 12.sp, paddingH = 30.dp) { next() }
        }
    }
}

/** Živý obraz hlavního menu i s ohněm v koších. */
@Composable
private fun MenuScene() = MenuBackground()
