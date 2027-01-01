package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt

/** Bod na mapě: soupeř v lokaci nebo lokace na mapě světa. [open] = dá se vybrat, [done] = poražený / vyčištěná. */
internal class MapPoint(val id: String, val name: String, @DrawableRes val art: Int?, val top: Boolean, val open: Boolean, val done: Boolean, val boss: Boolean)

/** Poslední ukázaný postup na mapě (id mapy → kolikátý bod byl na řadě) – po výhře se od něj rozehraje posun dál. */
private val shownStep = HashMap<String, Int>()

/** Malby mají poměr 2,2 : 1; na užším displeji (tablet) se mapa posouvá do stran. */
/** Poměr stran jednodílné mapy; podle něj se měří i mraky. */
private const val TILE_RATIO = 2.2f

/**
 * Mapa s body a cestou. [step] = bod, který je na řadě (počet bodů = vše hotové). Po návratu z výhry se cesta dokreslí
 * k dalšímu bodu a ten se rozsvítí; klepnutí animaci dokončí. [fog] = co ještě hráč nezažil, zakrývá mlha.
 * [art] = díly malby zleva doprava, každý [tile] : 1; mapa širší než displej se posouvá do stran.
 * [sharp] = tytéž díly ve dvojnásobném rozlišení pro mapu přiblíženou dvěma prsty.
 * [panel] = okno vybraného bodu, [idle] = co je na jeho místě, když není nic vybráno.
 */
@Composable
internal fun FogMap(
    mapId: String, art: List<Int>, layout: MapLayout, points: List<MapPoint>, step: Int, allOpen: Boolean, fog: Boolean,
    tile: Float = TILE_RATIO, towns: List<Pair<String, Offset>> = emptyList(), life: Boolean = false, sharp: List<Int> = emptyList(),
    idle: @Composable BoxScope.() -> Unit = {}, panel: @Composable (Int) -> Unit
) {
    val target = if (allOpen) points.size else step
    val from = remember(mapId) { (shownStep[mapId] ?: target).coerceAtMost(target) }
    val walk = remember(mapId) { Animatable(if (GameSettings.reduceMotion) target.toFloat() else from.toFloat()) }
    var skip by remember(mapId) { mutableStateOf(false) }
    var selected by remember(mapId) { mutableStateOf<Int?>(null) }
    var panelLeft by remember(mapId, target) { mutableStateOf<Boolean?>(null) }   // strana okna podle klepnutí, null = vybrala hra
    LaunchedEffect(mapId, target, skip) {
        shownStep[mapId] = target
        if (walk.value < target) {
            if (skip) walk.snapTo(target.toFloat())
            else walk.animateTo(target.toFloat(), tween(1300, delayMillis = 450, easing = FastOutSlowInEasing))
        }
        // Bod na řadě se sám vybere, až cesta dojde k němu
        if (selected == null) selected = step.takeIf { it in points.indices }
    }
    val moving = walk.value < target

    // Malba vyplní celou obrazovku i mimo herní rám (tablet, užší telefon); okno bodu zůstává v rámu
    BoxWithConstraints(Modifier.fillMaxSize()) {
      val frame = DpSize(maxWidth, maxHeight); val full = LocalScreenSize.current ?: frame
      BoxWithConstraints(Modifier.requiredSize(maxOf(full.width, frame.width), maxOf(full.height, frame.height)).background(Color(0xFF080605))) {
        val h = maxHeight; val w = maxWidth
        val ratio = tile * art.size
        val mapW = maxOf(w, h * ratio); val mapH = mapW / ratio
        val density = LocalDensity.current
        val scroll = rememberScrollState()
        val zoom = remember(mapId) { MapZoom(scroll) }
        LaunchedEffect(mapId, mapW, w) {
            // Bod na řadě vlevo od středu, ať je vedle něj místo na okno; po výhře mapa jede s cestou od předchozího bodu
            fun at(i: Int) = with(density) { (mapW * layout.points[i.coerceIn(0, points.size - 1)].x - w * .4f).toPx() }.roundToInt().coerceAtLeast(0)
            scroll.scrollTo(at(if (walk.value < target) from else step))
            if (walk.value < target) scroll.animateScrollTo(at(step), tween(1300, delayMillis = 450, easing = FastOutSlowInEasing))
        }
        val u = (frame.height / 360.dp).coerceIn(0.9f, 1.4f)
        val live = fog && !GameSettings.reduceMotion

        Box(Modifier.fillMaxSize().mapZoom(zoom).graphicsLayer { scaleX = zoom.z; scaleY = zoom.z; translationX = zoom.x; translationY = zoom.y }.horizontalScroll(scroll, enabled = mapW > w && !zoom.close)) {
            Box(Modifier.requiredHeight(h).width(mapW).pointerInput(mapId) { detectTapGestures { if (walk.value < target) skip = true else selected = null } }) {
                val shift = (h - mapH) / 2   // na širším displeji přečnívá malba nahoře a dole
                val tileW = mapW / art.size
                val seen by remember(mapId, mapW, w) { derivedStateOf {
                    // Které díly jsou na displeji: krajní body displeje přepočtené zpátky do mapy
                    val tw = with(density) { tileW.toPx() }; val vw = with(density) { w.toPx() }
                    fun tile(x: Float) = (((x - vw / 2 - zoom.x) / zoom.z + vw / 2 + scroll.value) / tw).toInt().coerceIn(0, art.lastIndex)
                    tile(0f)..tile(vw)
                } }
                val near by remember(mapId) { derivedStateOf { zoom.z > 1.15f } }
                val fine = rememberSharpTiles(sharp, near, seen)
                val tiles = art.mapIndexed { i, a -> val b = rememberCardBitmap(a, tileW, mapH); fine.getOrNull(i) ?: b }
                tiles.forEachIndexed { i, b -> b?.let {
                    // o pixel přes sebe, ať mezi díly neprosvítá spára
                    Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.absoluteOffset(tileW * i).size(tileW + if (i < art.lastIndex) 1.dp else 0.dp, h))
                } }
                val torches = @Composable {
                    Spacer(Modifier.fillMaxSize().drawWithCache {
                        val route = layout.route(mapW.toPx(), mapH.toPx(), shift.toPx())
                        val part = Path(); val dp = density.density * u
                        // Cesta je namalovaná v obraze, hra ji jen prosvětlí jako světlem pochodní
                        fun DrawScope.torch(k: Float) = floatArrayOf(15f, 9f).forEach {
                            // Overlay rozzáří světlé kameny, tmavou vodu a střechy skoro nechá být
                            drawPath(part, Color(0xFFFFC26B).copy(alpha = .21f * k), style = Stroke(it * dp, cap = StrokeCap.Butt, join = StrokeJoin.Round), blendMode = BlendMode.Overlay)
                        }
                        onDrawBehind {
                            val now = walk.value
                            for (i in 1 until points.size) {
                                val k = (now - i + 1).coerceIn(0f, 1f); val m = route[i - 1]
                                val dry = if (i == 1) layout.seaLength else 0f   // po moři nesvítí nic, tam žádná cesta není
                                // Slabě svítí jen cesta k nejbližšímu dalšímu bodu
                                if (k < 1f && i <= now + 1f) {
                                    part.reset(); m.getSegment(maxOf(m.length * k, dry), m.length, part, true)
                                    torch(.4f)
                                }
                                if (k > 0f) {
                                    part.reset(); if (m.length * k > dry) m.getSegment(dry, m.length * k, part, true)
                                    torch(1f)
                                    if (k < 1f) m.getPosition(m.length * k).let { drawCircle(Brush.radialGradient(listOf(Color(0xCCFFC46A), Color.Transparent), it, 16 * dp), 16 * dp, it, blendMode = BlendMode.Plus) }
                                }
                            }
                        }
                    })
                }
                if (life) MapLife(tiles, mapW, mapH, shift, w, 1.dp, live, scroll::value, torches) else torches()
                towns.forEach { (name, at) ->
                    Text(name, Modifier.absoluteOffset(mapW * at.x - 60.dp * u, shift + mapH * at.y - 9.dp * u).width(120.dp * u), textAlign = TextAlign.Center, maxLines = 1,
                        style = campaignNote(12.5f.sp * u, Color(0xFFCFC3AA)).copy(shadow = Shadow(Color.Black, Offset(0f, 2f), 10f)))
                }
                // Kdo došel na konec celé mapy, vidí ji bez mlhy
                val clear by remember(mapId, points.size) { derivedStateOf { points.size == layout.points.size && walk.value >= points.size } }
                if (fog && !clear) FogLayer(layout, mapW, mapH, shift, w, live, points.size, scroll::value) { walk.value }

                val pulse = if (GameSettings.reduceMotion) remember { mutableFloatStateOf(.8f) }
                    else rememberInfiniteTransition(label = "mapa").animateFloat(.45f, 1f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "mapa")
                points.forEachIndexed { i, p ->
                    if (fog && i > target + 1 && !p.open) return@forEachIndexed
                    val at = layout.points[i]
                    val open by remember(mapId, i, p.open) { derivedStateOf { p.open && (i == 0 || walk.value >= i - .12f || i <= from) } }
                    MapNode(p, open, current = i == step, chosen = selected == i, u, pulse::value,
                        Modifier.align(Alignment.TopStart).absoluteOffset(mapW * at.x - NODE_BOX * u / 2, shift + mapH * at.y - NODE_BOX * u / 2)
                            .graphicsLayer { val s = 1f / kotlin.math.sqrt(zoom.z); scaleX = s; scaleY = s }) {
                        SoundManager.playMenuTap(); selected = i
                        panelLeft = zoom.onScreen(with(density) { (mapW * at.x).toPx() }) > with(density) { w.toPx() } * .46f
                    }
                }
            }
        }
        Spacer(Modifier.fillMaxSize().drawBehind { drawRect(Brush.verticalGradient(0f to Color(0xD0050406), .2f to Color.Transparent, .82f to Color.Transparent, 1f to Color(0x90050406))) })

        val i = selected
        if (i == null || moving) { if (!moving) Box(Modifier.align(Alignment.Center).size(frame)) { idle() } }
        else {
            // Okno je na opačné straně, než je vybraný bod. U bodu vybraného hrou platí místo, kam mapa sama dojede
            val x = mapW * layout.points[i].x
            val left = panelLeft ?: ((x - (x - w * .4f).coerceIn(0.dp, mapW - w)) / w > .46f)
            Box(Modifier.align(Alignment.Center).size(frame)) { Box(Modifier.align(if (left) Alignment.BottomStart else Alignment.BottomEnd).padding(horizontal = 36.dp, vertical = 16.dp)) { panel(i) } }
        }
      }
    }
}

/** Plocha bodu i se září a jmenovkou. */
private val NODE_BOX = 104.dp

@Composable
private fun MapNode(p: MapPoint, open: Boolean, current: Boolean, chosen: Boolean, u: Float, pulse: () -> Float, modifier: Modifier, onClick: () -> Unit) {
    val lit by animateFloatAsState(if (open) 1f else 0f, tween(450), label = "bod")
    val hot = open && current
    val d = (if (!open) 34.dp else if (p.boss) 54.dp else if (current) 48.dp else 42.dp) * u
    Box(modifier.size(NODE_BOX * u)) {
        if (hot) Spacer(Modifier.fillMaxSize().drawBehind { drawCircle(Brush.radialGradient(0f to Color(0xFFFF8A2C), .55f to Color(0x99FF641C), 1f to Color.Transparent, radius = size.minDimension * .47f), alpha = pulse()) })
        Box(
            Modifier.align(Alignment.Center).size(d)
                .then(if (open) Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick) else Modifier)
                .drawBehind { drawCircle(Color.Black.copy(alpha = .5f), size.minDimension * .62f, center + Offset(0f, 3.dp.toPx())) }
                .forgedHoop(if (chosen || hot) Color(0xFFFFC46A) else null).clip(CircleShape).background(Color(0xFF14110F)),
            contentAlignment = Alignment.Center
        ) {
            val bmp = p.art?.let { rememberCardBitmap(it, 72.dp * u, 72.dp * u) }
            if (open && bmp != null) Image(
                bmp, null, contentScale = ContentScale.Crop, alignment = if (p.top) Alignment.TopCenter else Alignment.Center, colorFilter = if (p.done) DoneArt else null,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = lit; if (p.top) { scaleX = 1.35f; scaleY = 1.35f; transformOrigin = TransformOrigin(.5f, .12f) } }
            )
            else if (!open) Text("?", style = campaignNote(17.sp * u, Color(0xFF9A8F7E)).copy(fontWeight = FontWeight.Bold))
        }
        if (p.done) Image(painterResource(R.drawable.check_icon), null, Modifier.align(Alignment.Center).offset(d * .42f, d * .36f).size(17.dp * u))
        if (open) Text(
            p.name, Modifier.align(Alignment.Center).offset(y = d / 2 + 15.dp * u).requiredWidth(112.dp * u).graphicsLayer { alpha = lit },
            textAlign = TextAlign.Center, maxLines = 2, lineHeight = 12.sp * u,
            style = campaignNote((if (current) 12.5f else 11f).sp * u, if (current) Color(0xFFFFE2A0) else Color(0xFFD9CCB2)).copy(shadow = Shadow(Color.Black, Offset(0f, 2f), 10f), lineHeight = 12.sp * u)
        )
    }
}

/** Poražený soupeř: vybledlý, ale tvář je pořád poznat. */
private val DoneArt = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.25f); timesAssign(ColorMatrix().apply { setToScale(.62f, .6f, .56f, 1f) }) })

/** Mlha před hráčem: svět vlevo od místa, kam už došel, je celý čistý. Krajina pod mlhou slabě prosvítá. */
@Composable
private fun FogLayer(layout: MapLayout, mapW: Dp, mapH: Dp, shift: Dp, view: Dp, live: Boolean, count: Int, scroll: () -> Int, now: () -> Float) {
    val cloud = forgedBitmap(R.drawable.mapa_mlha); val hole = forgedBitmap(R.drawable.mapa_dira)
    val time = remember { mutableFloatStateOf(0f) }
    if (live) LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { val k = it / 50_000_000L; if (k != last) { last = k; time.floatValue = (k % 72_000L) * .05f } }   // 20× za sekundu, mraky plují pomalu
    }
    // Vrstva je jen velká jako displej a jede s posunem: přes celou širokou mapu by zabrala desítky MB
    Spacer(Modifier.absoluteOffset { IntOffset(scroll(), 0) }.requiredSize(minOf(view, mapW), mapH + shift * 2).graphicsLayer { alpha = .88f; compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val w = mapW.toPx(); val h = mapH.toPx(); val dy = shift.toPx()
        val route = layout.route(w, h, dy)
        val r = h * .42f
        // Kam nejdál doprava sahá odkrytý svět po dobytí i lokací; za poslední se mlha rozplyne celá
        val reach = FloatArray(count + 1) { i -> if (i == count && count == layout.points.size) w + r * 2 else w * layout.points.take(minOf(i + 1, count)).maxOf { it.x } }
        onDrawBehind {
            val t = time.floatValue
            val c = h * TILE_RATIO; val sx = scroll().toFloat()
            clouds(cloud, c * .8f, -t * c * .004f - sx, 1f, null)
            clouds(cloud, c * 1.3f, t * c * .003f - sx, .45f, BlendMode.SrcOver)
            val n = now()
            translate(-sx) {
            val lo = n.toInt().coerceIn(0, count); val hi = minOf(lo + 1, count)
            val edge = reach[lo] + (reach[hi] - reach[lo]) * (n - lo).coerceIn(0f, 1f)
            // Čistá část: měkký přechod a na okraji chomáče, ať hrana není rovná
            val soft = r * .9f
            drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), edge - soft, edge), Offset.Zero, Size(maxOf(edge, 1f), size.height), blendMode = BlendMode.DstOut)
            for (j in 0..3) puff(hole, Offset(edge - r * (if (j % 2 == 0) .55f else .2f), size.height * j / 3f), r * .8f, j * 71f, 1f)
            for (i in 0 until count) {
                val k = (n - i + 1).coerceIn(0f, 1f).let { if (i == 0) 1f else it }
                if (k <= 0f) continue
                val p = layout.points[i]
                // Mlha ustupuje podél cesty, kolem bodu až když k němu cesta dojde
                val near = ((k - .55f) / .45f).coerceIn(0f, 1f)
                if (near > 0f) puff(hole, Offset(p.x * w, p.y * h + dy), r * (.4f + .6f * near), i * 67f, near)
                if (i > 0) { val m = route[i - 1]; val steps = (m.length / (r * .5f)).toInt() + 1
                    for (s in 0..(steps * k).toInt()) puff(hole, m.getPosition(m.length * s / steps), r * .55f, s * 41f + i * 13f, (steps * k - s).coerceIn(0f, 1f)) }
            }
            }
        }
    })
}

private fun DrawScope.clouds(bmp: ImageBitmap, w: Float, shift: Float, alpha: Float, mode: BlendMode?) {
    val h = w * bmp.height / bmp.width
    var x = shift % w; if (x > 0) x -= w
    while (x < size.width) {
        var y = 0f
        while (y < size.height) {
            drawImage(bmp, dstOffset = IntOffset(x.roundToInt(), y.roundToInt()), dstSize = IntSize(w.roundToInt() + 1, h.roundToInt() + 1), alpha = alpha, blendMode = mode ?: BlendMode.Src)
            y += h
        }
        x += w
    }
}

private fun DrawScope.puff(bmp: ImageBitmap, at: Offset, r: Float, turn: Float, alpha: Float) = rotate(turn, at) {
    val d = (r * 2).roundToInt()
    drawImage(bmp, dstOffset = IntOffset((at.x - r).roundToInt(), (at.y - r).roundToInt()), dstSize = IntSize(d, d), alpha = alpha, blendMode = BlendMode.DstOut)
}

/** Okno vybraného bodu: jméno, popis, řádek s odměnou nebo postupem a hlavní tlačítko. Výška se řídí textem. */
@Composable
internal fun MapPanel(title: String, text: String, button: String, onClick: () -> Unit, info: @Composable RowScope.() -> Unit) {
    Row(Modifier.width(352.dp).forgedPanel(.93f).pointerInput(Unit) { detectTapGestures { } }.padding(start = 20.dp, end = 16.dp, top = 13.dp, bottom = 13.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, Modifier.shrinkToWidth(), maxLines = 1, softWrap = false, style = obsLabelStyle(16.sp, Color(0xFFFFD98C)))
            Text(text, color = Color(0xFFDDD0B0), fontSize = 11.5.sp, lineHeight = 14.5.sp, modifier = Modifier.padding(top = 2.dp))
            Row(Modifier.padding(top = 5.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically, info)
        }
        ObsButton(button, Modifier.width(104.dp).height(46.dp), primary = true, fontSize = 14.sp, paddingH = 6.dp, onClick = onClick)
    }
}
