package com.example.termiti

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Zmenšené bitmapy pro dlaždice karet (Tvorba balíčku, obchod).
 *
 * Proč to existuje: obrázky ležely v res/drawable/ bez hustotního kvalifikátoru (od 2026-12-31 jsou v drawable-nodpi), takže je
 * Android bere jako mdpi a painterResource je dekóduje ZVĚTŠENÉ podle hustoty displeje.
 * Rám karty 800×1195 se na 3× telefonu dekóduje na 2400×3585 (~34 MB) a kreslí se do
 * dlaždice ~300×420 px. Navíc synchronně na UI vlákně pokaždé, když dlaždice vjede do
 * obrazu – při rychlém rolování tak každý snímek čeká na dekódování několika obrázků.
 *
 * Tady se dekóduje bez zvětšení (inScaled = false), s inSampleSize na cílovou velikost,
 * na pozadí, a výsledek se drží v LRU cache sdílené všemi dlaždicemi.
 */
object CardBitmapCache {
    private const val MAX_BYTES = 48 * 1024 * 1024

    private val cache = object : LruCache<String, ImageBitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    fun key(resId: Int, reqW: Int, reqH: Int) = "$resId@${reqW}x$reqH"

    fun get(key: String): ImageBitmap? = cache.get(key)

    /** Dekóduje [resId] tak, aby měl aspoň [reqW]×[reqH] px, ale ne zbytečně víc. */
    fun decode(context: Context, resId: Int, reqW: Int, reqH: Int): ImageBitmap? {
        val key = key(resId, reqW, reqH)
        cache.get(key)?.let { return it }
        val res = context.resources
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true; inScaled = false }
        BitmapFactory.decodeResource(res, resId, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= reqW && bounds.outHeight / (sample * 2) >= reqH) sample *= 2
        val opts = BitmapFactory.Options().apply { inScaled = false; inSampleSize = sample }
        val bmp = BitmapFactory.decodeResource(res, resId, opts) ?: return null
        return bmp.asImageBitmap().also { cache.put(key, it) }
    }

    /**
     * [resId] zmenšený přesně na šířku [reqW] px (výška podle poměru stran), s vyhlazením.
     * Na rozdíl od [decode] netrefuje jen mocniny dvou – 800 px na 450 px umí jen takhle.
     * Je-li originál užší než [reqW], vrátí se v původní velikosti.
     */
    fun scaled(context: Context, resId: Int, reqW: Int): ImageBitmap? {
        val key = "$resId@w$reqW"
        cache.get(key)?.let { return it }
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val full = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
        val out = if (full.width <= reqW) full else {
            val h = (full.height.toLong() * reqW / full.width).toInt().coerceAtLeast(1)
            android.graphics.Bitmap.createScaledBitmap(full, reqW, h, true).also { if (it !== full) full.recycle() }
        }
        return out.asImageBitmap().also { cache.put(key, it) }
    }

    /** Velká pozadí a výřezy mimo LRU dlaždic, aby je rolování katalogu nevytlačilo. */
    private val raw = object : LruCache<String, ImageBitmap>(RAW_MAX_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    /** [resId] v původním rozlišení. painterResource by ho zvětšil podle hustoty (pozadí 6 MB → přes 45 MB). */
    fun native(context: Context, resId: Int): ImageBitmap? {
        val key = "$resId"
        raw.get(key)?.let { return it }
        val opts = BitmapFactory.Options().apply { inScaled = false }
        return BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()?.also { raw.put(key, it) }
    }

    /**
     * Výřez [resId] v podílech velikosti obrázku (odznak ceny, drahokam vzácnosti).
     * Dekóduje jen potřebný kousek, ne celý rám 800×1195.
     */
    fun region(context: Context, resId: Int, x: Float, y: Float, w: Float, h: Float): ImageBitmap? {
        val key = "$resId@$x,$y,$w,$h"
        raw.get(key)?.let { return it }
        val dec = context.resources.openRawResource(resId).use {
            @Suppress("DEPRECATION") BitmapRegionDecoder.newInstance(it, false)
        } ?: return null
        val l = (x * dec.width).roundToInt(); val t = (y * dec.height).roundToInt()
        val rect = Rect(l, t, l + (w * dec.width).roundToInt(), t + (h * dec.height).roundToInt())
        val bmp = dec.decodeRegion(rect, null)
        dec.recycle()
        return bmp?.asImageBitmap()?.also { raw.put(key, it) }
    }

    private const val RAW_MAX_BYTES = 28 * 1024 * 1024
}

/** Velký obrázek (pozadí, panel) v původním rozlišení z cache – místo painterResource, viz [CardBitmapCache.native]. */
@Composable
fun rememberNativePainter(resId: Int): Painter {
    val context = LocalContext.current.applicationContext
    val bmp = remember(resId) { CardBitmapCache.native(context, resId) }
    return if (bmp != null) remember(bmp) { BitmapPainter(bmp) } else painterResource(resId)
}

/** Kámen ceny i s kovovým prstencem z rámu karty (100×140 dp); kreslí se oříznutý do kruhu, viz [CostGem]. */
internal fun costBadgeBitmap(context: Context, frameResId: Int): ImageBitmap? =
    CardBitmapCache.region(context, frameResId, 0.7f / 100f, 1.6f / 140f, 19.6f / 100f, 18.3f / 140f)

/** Drahokam z překryvu vzácnosti (800×1195): x 355–445, y 4–94. */
internal fun rarityGemBitmap(context: Context, overlayResId: Int): ImageBitmap? =
    CardBitmapCache.region(context, overlayResId, 355f / 800f, 4f / 1195f, 90f / 800f, 90f / 1195f)

/**
 * Obrázky Tvorby balíčku a pozadí bojiště a kampaně se připraví na pozadí hned po startu,
 * aby první otevření nečekalo na dekódování. [deckArts] = arty karet aktivního balíčku.
 */
@Composable
fun PrewarmMenuImages(deckArts: List<Int>) {
    val context = LocalContext.current.applicationContext
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        val w = with(density) { 100.dp.roundToPx() }
        val artH = with(density) { 90.dp.roundToPx() }
        val cardH = with(density) { 140.dp.roundToPx() }
        withContext(Dispatchers.IO) {
            CardBitmapCache.native(context, R.drawable.db_bg_kuze)
            CARD_FRAMES.forEach { costBadgeBitmap(context, it); CardBitmapCache.decode(context, it, w, cardH) }
            RARITY_OVERLAYS.forEach { rarityGemBitmap(context, it); CardBitmapCache.decode(context, it, w, cardH) }
            deckArts.forEach { CardBitmapCache.decode(context, it, w, artH) }
            CardBitmapCache.native(context, R.drawable.bg_campaign)
            CardBitmapCache.native(context, R.drawable.bg_game)
        }
    }
}

/** Rámy karet a překryvy vzácnosti – vrstvy, které kreslí každá karta ve hře. */
private val CARD_FRAMES = listOf(
    R.drawable.card_frame_magic, R.drawable.card_frame_attack, R.drawable.card_frame_stones, R.drawable.card_frame_chaos
)
private val RARITY_OVERLAYS = listOf(
    R.drawable.rarity_common, R.drawable.rarity_rare, R.drawable.rarity_epic, R.drawable.rarity_legendary
)
internal val CARD_LAYER_DRAWABLES = CARD_FRAMES + RARITY_OVERLAYS + R.drawable.card_frame_fatigue

/** Šířka, na kterou se vrstvy karet zmenšují: 1,5× karta (100 dp). Ve hře se karta kreslí nejvýš 1,35×. */
internal val CARD_LAYER_WIDTH = 150.dp

/**
 * Rám karty / překryv vzácnosti zmenšený na [CARD_LAYER_WIDTH] pro karty ve hře.
 *
 * Originály mají 800×1195 px (3,8 MB v grafické paměti každý, osm jich je přes 30 MB)
 * a karta ve hře z nich potřebuje sotva polovinu rozlišení. Zmenšená kopie má na 3×
 * displeji 450×672 px (1,2 MB) a je pořád jemnější než největší karta na bojišti (405 px).
 * Velký náhled karty dál kreslí originál přes painterResource.
 *
 * Volá se z kreslení karty: z cache hned; když v ní bitmapa ještě není (první karta dřív,
 * než doběhl [prewarmCardLayers]), dekóduje se na místě.
 */
@Composable
fun rememberCardLayer(resId: Int): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val reqW = with(LocalDensity.current) { CARD_LAYER_WIDTH.roundToPx() }
    return remember(resId, reqW) { CardBitmapCache.scaled(context, resId, reqW) }
}

/** Připraví zmenšené vrstvy karet na pozadí, aby první vyložená karta na nic nečekala. */
@Composable
fun PrewarmCardLayers() {
    val context = LocalContext.current.applicationContext
    val reqW = with(LocalDensity.current) { CARD_LAYER_WIDTH.roundToPx() }
    LaunchedEffect(reqW) {
        withContext(Dispatchers.IO) { CARD_LAYER_DRAWABLES.forEach { CardBitmapCache.scaled(context, it, reqW) } }
    }
}

/**
 * Bitmapa pro dlaždici karty: z cache okamžitě, jinak se dekóduje na pozadí.
 * Vrací null, dokud se načítá – volající v tu chvíli nic nekreslí (jeden snímek).
 */
@Composable
fun rememberCardBitmap(resId: Int, width: Dp, height: Dp): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val density = LocalDensity.current
    val reqW = with(density) { width.roundToPx() }.coerceAtLeast(1)
    val reqH = with(density) { height.roundToPx() }.coerceAtLeast(1)
    val key = CardBitmapCache.key(resId, reqW, reqH)
    val state = remember(key) { mutableStateOf(CardBitmapCache.get(key)) }
    LaunchedEffect(key) {
        if (state.value == null) {
            state.value = withContext(Dispatchers.IO) { CardBitmapCache.decode(context, resId, reqW, reqH) }
        }
    }
    return state.value
}
