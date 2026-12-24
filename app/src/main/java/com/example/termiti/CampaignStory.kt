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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor
import kotlin.math.sin

/** Stránka příběhu: obraz přes celou obrazovku a text; [art] null = živé pozadí menu (Temný mág na trůnu). */
/** [top] = hlavní věc obrazu je nahoře: ořízne se spodek, ať ji nezakryje nadpis. */
internal class StoryPage(@param:DrawableRes val art: Int?, val text: String, val top: Boolean = false)

internal fun prologuePages(s: AppStrings) = listOf(
    StoryPage(R.drawable.pribeh_vrak, s.campaignPrologue1),
    StoryPage(R.drawable.pribeh_znameni, s.campaignPrologue2)
)

internal fun epiloguePages(s: AppStrings) = listOf(
    StoryPage(R.drawable.pribeh_princ, s.campaignEpilogue1),
    StoryPage(R.drawable.pribeh_boure, s.campaignEpilogue2),
    StoryPage(R.drawable.pribeh_promena, s.campaignEpilogue3, top = true),
    StoryPage(null, s.campaignEpilogue4)
)

/** Prolog a epilog kampaně: obraz se pomalu přibližuje, stoupají jiskry, text dole. Klepnutí = další strana. */
@Composable
internal fun CampaignStoryScreen(title: String, pages: List<StoryPage>, onDone: () -> Unit) {
    val s = LocalStrings.current
    var page by remember { mutableIntStateOf(0) }
    val last = page == pages.lastIndex
    val next = { if (last) onDone() else page++ }
    BackHandler(onBack = onDone)
    Box(
        Modifier.fillMaxSize().background(Color.Black)
            .clickable(remember { MutableInteractionSource() }, null) { if (!last) next() }
    ) {
        Crossfade(page, animationSpec = tween(900), label = "story") { i ->
            val p = pages[i]
            val t = remember { mutableFloatStateOf(0f) }
            LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (true) withFrameNanos { t.floatValue = (it - t0) / 1e9f } }
            Box(Modifier.fillMaxSize()) {
                if (p.art == null) MenuScene()
                else Image(rememberNativePainter(p.art), null, Modifier.fillMaxSize().graphicsLayer {
                    val z = if (GameSettings.reduceMotion) 1f else 1.02f + .1f * (1f - 1f / (1f + t.floatValue / 9f)); scaleX = z; scaleY = z
                    if (p.top) transformOrigin = TransformOrigin(.5f, 0f)
                }, alignment = if (p.top) Alignment.TopCenter else Alignment.Center, contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().drawBehind {
                    drawRect(Brush.verticalGradient(0f to Color(0x99000000), .18f to Color.Transparent, .5f to Color.Transparent, .78f to Color(0xD9050308), 1f to Color(0xF5050308)))
                    // Jiskry stoupají přes obraz
                    val u = size.height / 400f
                    for (k in 0 until 26) {
                        fun h(n: Float): Float { val v = sin(n * 127.1f + 3.1f) * 43758.547f; return v - floor(v) }
                        val life = 4f + 4f * h(k + .3f); val z = t.floatValue / life + h(k * 5f); val q = z - floor(z)
                        val c = Offset(size.width * h(floor(z) * 17f + k) + sin(q * 6f + k) * 18f * u, size.height * (1.02f - q)); val a = sin(q * 3.1416f) * .7f
                        drawCircle(Brush.radialGradient(listOf(Color(0xFFFF7A2A), Color.Transparent), c, 6f * u), 6f * u, c, alpha = a * .7f, blendMode = BlendMode.Plus); drawCircle(Color(0xFFFFD9A0), 1.1f * u, c, alpha = a, blendMode = BlendMode.Plus)
                    }
                })
                Text(
                    p.text, color = Color(0xFFF3E7CC), fontSize = 16.sp, lineHeight = 22.sp, textAlign = TextAlign.Center,
                    style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 8f), lineBreak = LineBreak.Heading),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 68.dp).widthIn(max = 640.dp).fillMaxWidth(.84f)
                        .graphicsLayer { val a = ((t.floatValue - .45f) / .8f).coerceIn(0f, 1f); alpha = a; translationY = (1f - a) * 10.dp.toPx() }
                )
            }
        }
        DialogTitle(title, Modifier.align(Alignment.TopCenter).padding(top = 14.dp).widthIn(min = 260.dp), fontSize = 22.sp)
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (!last) ObsButton(s.campaignSkip, Modifier.height(38.dp), fontSize = 12.sp, paddingH = 24.dp, onClick = onDone)
            ObsButton(s.campaignContinue, Modifier.height(38.dp), primary = true, fontSize = 12.sp, paddingH = 30.dp) { next() }
        }
    }
}

/** Živý obraz hlavního menu i s ohněm v koších (souřadnice stejné jako v PlayMenuScreen). */
@Composable
private fun MenuScene() = BoxWithConstraints(Modifier.fillMaxSize()) {
    MenuBackground()
    // obrázek menu má 1791×975, ořezává se na plochu displeje
    val ar = 1791f / 975f; val wide = maxWidth.value / maxHeight.value.coerceAtLeast(1f) >= ar
    val w = if (wide) maxWidth else maxHeight * ar; val h = if (wide) maxWidth / ar else maxHeight; val fire = maxHeight * .15f
    for ((x, seed) in listOf(.112f to 0f, .898f to 1.7f)) TorchFlame(
        Modifier.align(Alignment.TopStart).offset(x = w * x - (w - maxWidth) / 2f - fire / 2, y = h * .17f - (h - maxHeight) / 2f - fire * .80f), size = fire, seed = seed)
}
