package com.example.termiti

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor
import kotlin.math.sin

/**
 * Obrazovka po prohře (a remíze) v kampani: hráč se dívá přes trosky svého hradu na bojiště té bitvy,
 * kde stojí soupeřův hrad ve stavu, v jakém skončil. Tlačítka fungují hned, animace na nic nečeká.
 */
@Composable
internal fun CampaignDefeatScreen(opponent: CampaignOpponent, end: BattleEnd?, onRetry: () -> Unit, onBack: () -> Unit, onReview: (() -> Unit)?) {
    val s = LocalStrings.current
    val draw = end?.result.isDraw
    val still = GameSettings.reduceMotion
    val rise = remember { Animatable(if (still) 1f else 0f) }    // trosky vyjedou, bojiště pohasne
    val words = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    LaunchedEffect(Unit) { words.animateTo(1f, tween(800, delayMillis = 450)) }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val H = maxHeight; val W = maxWidth
        Image(
            rememberNativePainter(campaignBattlefield(opponent.id)), null, contentScale = ContentScale.Crop,
            colorFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.7f); for (r in 0..2) for (c in 0..2) this[r, c] *= 0.66f }) },
            modifier = Modifier.fillMaxSize().graphicsLayer { val z = 1.06f - 0.06f * rise.value; scaleX = z; scaleY = z }
        )
        // Soupeřův hrad: stejný skin a stupeň poškození jako na konci bitvy
        end?.state?.let { g ->
            val hp = g.aiState.castleHP.coerceAtLeast(0); val target = g.aiWinTarget.coerceAtLeast(1)
            val skin = castleSkinDrawable(if (opponent.id == "dwf_hooded") playerCastleSet().castle else opponent.aiCastleSkin)
            val spec = damageSpec(skin)
            val art = spec?.stages?.get(spec.stageOf(hp / target.toFloat(), hp)) ?: skin
            val side = H * 0.56f
            val ground = H * 0.70f   // kde pata hradu stojí; níž ji zakrývají trosky
            Box(Modifier.align(Alignment.TopEnd).padding(end = W * 0.115f).offset(y = ground - side * (spec?.groundV ?: 0.95f)).size(side)) {
                Canvas(Modifier.fillMaxSize()) {
                    val y = size.height * (spec?.groundV ?: 0.95f); val r = size.width * 0.46f
                    groundShadow(Offset(size.width / 2, y), r)
                }
                Image(rememberNativePainter(art), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, colorFilter = CastleDim)
            }
        }
        Image(
            rememberNativePainter(R.drawable.prohra_trosky), null, alignment = Alignment.BottomCenter, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = rise.value; translationY = (1f - rise.value) * 60.dp.toPx() }
        )
        Box(Modifier.fillMaxSize().drawBehind {
            drawRect(Brush.verticalGradient(0f to Color(0xB0050303), .42f to Color.Transparent, .6f to Color.Transparent, 1f to Color(0xE0050303)))
        })
        if (!still) Embers()

        // Nadpis a čím bitva skončila
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = H * 0.045f, start = 40.dp, end = 40.dp).graphicsLayer { alpha = words.value },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ForgedText(
                if (draw) s.resultDraw else s.campaignDefeat, obsLabelStyle(44.sp, Color.Unspecified, 6.sp).copy(fontWeight = FontWeight.Bold),
                Brush.verticalGradient(if (draw) TitleSilver else TitleBlood)
            )
            end?.let { e ->
                val own = e.state.playerState.castleHP
                Text(
                    listOfNotNull(resultTexts(e.result, s).second.trimEnd('.'), s.roundN.format(e.state.currentTurn.coerceIn(1, ROUND_LIMIT)),
                        if (own > 0) "${s.campaignYourCastle} $own / ${e.state.playerWinTarget}" else null).joinToString("  ·  "),
                    style = campaignNote(13.sp, ObsText), maxLines = 1, modifier = Modifier.padding(top = 4.dp).shrinkToWidth()
                )
            }
        }

        // Kdo vyhrál a co na to říká
        Row(
            Modifier.align(Alignment.TopStart).padding(start = W * 0.18f, top = H * 0.37f).width(W * 0.44f)
                .graphicsLayer { alpha = words.value; translationX = (1f - words.value) * -24.dp.toPx() },
            horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(H * 0.25f).forgedHoop().clip(CircleShape).background(Color.Black)) {
                Image(
                    rememberNativePainter(avatarResId(opponent.portrait) ?: R.drawable.enemy_icon_1), null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f; transformOrigin = TransformOrigin(.5f, .2f) }   // tvář všech 76 portrétů
                )
            }
            Column(
                Modifier.weight(1f).drawBehind {   // ztmavení pod textem, ať je čitelný na každém bojišti
                    drawRect(Brush.radialGradient(listOf(Color(0xA0050303), Color.Transparent), center, size.width * 0.62f), Offset(-size.width * .2f, -size.height * .5f), size.copy(width = size.width * 1.4f, height = size.height * 2f))
                },
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(opponent.displayName, style = campaignNote(17.sp, CrGoldLight), maxLines = 1, modifier = Modifier.shrinkToWidth())
                LanguageManager.campaignStory(opponent.id)?.lines?.getOrNull(BossCue.HIT.ordinal)?.takeIf { !draw }?.let {
                    Text(
                        if (LanguageManager.current.language.code == "cs") "„$it“" else "“$it”",
                        color = Color(0xFFEDE0C4), fontSize = 16.sp, lineHeight = 21.sp, fontStyle = FontStyle.Italic,
                        style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 2f), 8f), lineBreak = LineBreak.Heading)
                    )
                }
            }
        }

        // Jak blízko to bylo
        end?.state?.let { g ->
            Column(Modifier.align(Alignment.TopEnd).padding(end = W * 0.115f, top = H * 0.685f).width(H * 0.56f).graphicsLayer { alpha = words.value }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(s.campaignEnemyCastle, style = campaignNote(11.sp, ObsText), maxLines = 1)
                Text("${g.aiState.castleHP.coerceAtLeast(0)} / ${g.aiWinTarget}", textAlign = TextAlign.Center,
                    style = campaignNote(20.sp, HpRed).copy(fontFamily = ObsNum, fontWeight = FontWeight.Bold), maxLines = 1)
            }
        }

        Row(
            Modifier.align(Alignment.BottomCenter).padding(start = 40.dp, end = 40.dp, bottom = 16.dp).shrinkToWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            ObsButton(s.campaignBackToLocation, Modifier.width(172.dp).height(40.dp), fontSize = 12.sp, onClick = onBack)
            ObsButton(s.campaignRetry, Modifier.width(236.dp).height(52.dp), primary = true, fontSize = 16.sp, onClick = onRetry)
            if (onReview != null) ObsButton(s.inspectGame, Modifier.width(172.dp).height(40.dp), fontSize = 12.sp, onClick = onReview)
        }
    }
}

private val CrGoldLight = Color(0xFFE8C467)
private val CastleDim = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.75f); for (r in 0..2) for (c in 0..2) this[r, c] *= 0.78f })

/** Měkký stín pod hradem, aby nevisel nad zemí. */
private fun DrawScope.groundShadow(at: Offset, r: Float) =
    drawIntoCanvas { c ->
        c.save(); c.translate(at.x, at.y); c.scale(1f, 0.22f)
        c.drawCircle(Offset.Zero, r, Paint().apply { shader = RadialGradientShader(Offset.Zero, r, listOf(Color(0xD0000000), Color(0x90000000), Color.Transparent), listOf(0f, .55f, 1f)) })
        c.restore()
    }

/** Uhlíky stoupající z trosek. */
@Composable
private fun Embers() {
    val t = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { val t0 = withFrameNanos { it }; while (true) withFrameNanos { t.floatValue = (it - t0) / 1e9f } }
    Canvas(Modifier.fillMaxSize()) {
        fun h(n: Float): Float { val v = sin(n * 127.1f + 3.1f) * 43758.547f; return v - floor(v) }
        val u = size.height / 400f
        for (k in 0 until 24) {
            val life = 4f + 5f * h(k + .3f); val z = t.floatValue / life + h(k * 5f); val q = z - floor(z)
            val c = Offset(size.width * h(floor(z) * 17f + k) + sin(q * 6f + k) * 20f * u, size.height * (1f - .75f * q)); val a = sin(q * 3.1416f) * .75f
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFF7A2A), Color.Transparent), c, 6f * u), 6f * u, c, alpha = a * .6f, blendMode = BlendMode.Plus)
            drawCircle(Color(0xFFFFD9A0), 1.1f * u, c, alpha = a, blendMode = BlendMode.Plus)
        }
    }
}
