package com.example.termiti

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LightingColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.SweepGradient
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

// ============================================================
// BattleFx.kt – jádro efektů karet: částice, světla, stopy na zdivu, kreslení
//
// Přenos klikací ukázky design/efekty_karet/ukazka_zdroj.html. Vše se počítá v jednotkách
// ukázky (hrad = 319 jednotek široké políčko), [scale] je převod na pixely – čísla v efektech
// proto odpovídají ukázce a platí pro Arénu i klasické bojiště.
// Samotné efekty jsou v BattleFxEffects.kt, napojení na obrazovku v BattleFxOverlay.kt.
// ============================================================

internal const val FX_TAU = 2 * PI

/** Obrázek efektu s volitelným přebarvením (přebarvuje se až při kreslení, bez kopie v paměti). */
internal open class Spr(val bmp: Bitmap, val f: ColorFilter? = null, val k: Double = 1.0) {
    /** Logický rozměr (v úsporném režimu je bitmapa zmenšená, [k] = kolikrát – efekty počítají s původním). */
    open val w get() = bmp.width * k
    open val h get() = bmp.height * k
    fun tint(mul: Int, add: Int = 0) = Spr(bmp, LightingColorFilter(mul, add), k)
    fun matrix(vararg m: Float) = Spr(bmp, ColorMatrixColorFilter(ColorMatrix(m)), k)
}

/**
 * Postava animovaná po snímcích (assets/fx/<dir>, dělá tools/fx_snimky.py). Snímky zaberou desítky MB, proto se
 * načítají až se začátkem efektu na pozadí ([open]) a s jeho koncem se pustí ([close]); v paměti je vždy jen jedna sada.
 * Rozměry a [ax], [ay] (kotva, kterou postava stojí na zemi) jsou v jednotkách plátna nástroje.
 */
internal class FxFrames(private val res: Resources?, private val dir: String, private val sample: Int) {
    class Frame(val spr: Spr, val x: Double, val y: Double, val w: Double, val h: Double)
    @Volatile private var frames: Array<Frame?> = emptyArray()
    @Volatile private var run = 0
    @Volatile var ax = 0.0; private set
    @Volatile var ay = 0.0; private set
    fun open() {
        val r = res ?: return
        current?.takeIf { it !== this }?.close(); current = this
        if (frames.isNotEmpty()) return
        val me = ++run
        kotlin.concurrent.thread(isDaemon = true, name = "fx-$dir") {
            runCatching {
                val rows = r.assets.open("fx/$dir/frames.txt").bufferedReader().readLines().filter { it.isNotBlank() }.map { l -> l.split(' ').map { it.toDouble() } }
                ax = rows[0][0]; ay = rows[0][1]
                val out = arrayOfNulls<Frame>(rows.size - 1); if (run == me) frames = out
                val o = BitmapFactory.Options().apply { inScaled = false; inSampleSize = sample }
                for (i in out.indices) {
                    if (run != me) return@thread
                    val b = r.assets.open("fx/$dir/%02d.webp".format(java.util.Locale.ROOT, i)).use { BitmapFactory.decodeStream(it, null, o) } ?: continue
                    b.prepareToDraw(); val q = rows[i + 1]; out[i] = Frame(Spr(b), q[0], q[1], q[2], q[3])
                }
            }
        }
    }
    fun close() { run++; frames = emptyArray(); if (current === this) current = null }
    /** Snímek [i], nebo nejbližší předchozí, který už je načtený. */
    operator fun get(i: Int): Frame? { val f = frames; if (f.isEmpty()) return null; for (k in i.coerceIn(0, f.size - 1) downTo 0) f[k]?.let { return it }; return null }
    private companion object { @Volatile var current: FxFrames? = null }
}

/** Obrázky efektů. Načítá se mimo hlavní vlákno ([load]). */
internal class FxArt private constructor(res: Resources, low: Boolean) {
    /** Úsporný režim: sprity v polovičním rozlišení (~8 MB místo ~32 MB). */
    private val sample = if (low) 2 else 1
    private val opts = BitmapFactory.Options().apply { inScaled = false; inSampleSize = sample }
    private fun one(res: Resources, id: Int) = Spr(BitmapFactory.decodeResource(res, id, opts).also { it.prepareToDraw() }, k = sample.toDouble())   // textura se nahraje předem, ne až v boji
    private fun four(res: Resources, a: Int, b: Int, c: Int, d: Int) = Array(4) { one(res, intArrayOf(a, b, c, d)[it]) }

    val swirl  = four(res, R.drawable.fx_ohen1, R.drawable.fx_ohen2, R.drawable.fx_ohen3, R.drawable.fx_ohen4)
    val fire   = four(res, R.drawable.fx_chuchvalec1, R.drawable.fx_chuchvalec2, R.drawable.fx_chuchvalec3, R.drawable.fx_chuchvalec4)
    val boom   = four(res, R.drawable.fx_vybuch1, R.drawable.fx_vybuch2, R.drawable.fx_vybuch3, R.drawable.fx_vybuch4)
    val smoke  = four(res, R.drawable.fx_kour1, R.drawable.fx_kour2, R.drawable.fx_kour3, R.drawable.fx_kour4)
    val blood  = four(res, R.drawable.fx_krev1, R.drawable.fx_krev2, R.drawable.fx_krev3, R.drawable.fx_krev4)
    val bolt   = four(res, R.drawable.fx_blesk1, R.drawable.fx_blesk2, R.drawable.fx_blesk3, R.drawable.fx_blesk4)
    val tongue = four(res, R.drawable.fx_plamen1, R.drawable.fx_plamen2, R.drawable.fx_plamen3, R.drawable.fx_plamen4).map { it.tint(0xFFA04A) }.toTypedArray()
    private fun Array<Spr>.tint(mul: Int, add: Int = 0) = Array(size) { this[it].tint(mul, add) }
    val dark   = smoke.tint(0x4A423E)
    val dustS  = smoke.tint(0x9C8C74)
    /** Černý kouř Únavy. */
    val soot   = smoke.tint(0x17121C)
    val warm   = smoke.tint(0x6A4636)
    val green  = smoke.tint(0x58A824)
    val violetSmoke = smoke.tint(0x5A3A86)
    /** Temná energie: ohnivé textury přebarvené do fialova. */
    private fun Array<Spr>.void() = Array(size) { this[it].matrix(.62f, 0f, 0f, 0f, 0f, 0f, .42f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f) }
    val voidFire = fire.void(); val voidSwirl = swirl.void()
    val bloodFire = Array(4) { fire[it].matrix(.95f, 0f, 0f, 0f, 10f, .28f, .28f, 0f, 0f, -60f, .25f, .25f, 0f, 0f, -50f, 0f, 0f, 0f, 1f, 0f) }
    val violet = Array(4) { blood[it].matrix(.42f, .3f, 0f, 0f, 0f, .16f, 0f, 0f, 0f, 0f, 1.05f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f) }
    val sip = one(res, R.drawable.fx_sip).tint(0xFFFFFF, 0x1C130E)
    val mec = one(res, R.drawable.fx_mec); val mecK = one(res, R.drawable.fx_mec_krev)
    /** Černý meč Únavy a jeho rudý lem. */
    val mecT = mec.matrix(.07f, .07f, .07f, 0f, 0f, .065f, .065f, .065f, 0f, 0f, .08f, .08f, .08f, 0f, 2f, 0f, 0f, 0f, 1f, 0f)
    val mecTL = mec.matrix(0f, 0f, 0f, 0f, 190f, 0f, 0f, 0f, 0f, 16f, 0f, 0f, 0f, 0f, 26f, 0f, 0f, 0f, 1f, 0f)
    val sekera = one(res, R.drawable.fx_sekera); val kyj = one(res, R.drawable.fx_kyj); val kladivo = one(res, R.drawable.fx_kladivo)
    val kovadlina = one(res, R.drawable.fx_kovadlina); val kladivko = one(res, R.drawable.fx_kladivko)
    val svih = one(res, R.drawable.fx_svih3)
    val svihK = svih.matrix(.37f, .37f, .37f, 0f, 60f, .3f, .3f, .3f, 0f, -150f, .27f, .27f, .27f, 0f, -150f, 0f, 0f, 0f, 1f, 0f)
    val svihF = svih.matrix(.4f, .4f, .4f, 0f, 70f, .28f, .28f, .28f, 0f, 0f, .3f, .3f, .3f, 0f, -120f, 0f, 0f, 0f, 1f, 0f)
    val trhlina = one(res, R.drawable.fx_trhlina)
    val crackD = trhlina.tint(0x0A0504)
    val cyan = trhlina.matrix(0f, .55f, 0f, 0f, 0f, .85f, 0f, 0f, 0f, 0f, .92f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    val balvan = one(res, R.drawable.fx_balvan); val cihla = one(res, R.drawable.fx_cihla); val koule = one(res, R.drawable.fx_koule)
    val beran = one(res, R.drawable.fx_beran); val sifon = one(res, R.drawable.fx_sifon); val puska = one(res, R.drawable.fx_puska); val delo = one(res, R.drawable.fx_delo)
    val hlava = one(res, R.drawable.fx_hlava); val tlama = one(res, R.drawable.fx_tlama)
    /** Kostěný drak: tytéž hlavy přemalované na kostěnou lebku (Qwen Edit, stejná póza a výřez). */
    val kostHlava = one(res, R.drawable.fx_kostdrak_hlava); val kostTlama = one(res, R.drawable.fx_kostdrak_tlama)
    val hydra = arrayOf(one(res, R.drawable.fx_hydra1).tint(0xB4B4B4), one(res, R.drawable.fx_hydra2), one(res, R.drawable.fx_hydra3).tint(0xE6E6E6)); val hydraTelo = one(res, R.drawable.fx_hydra_telo)
    val kosa = one(res, R.drawable.fx_kosa); val smrtka = one(res, R.drawable.fx_smrtka).tint(0x7C8488)
    val pest = one(res, R.drawable.fx_pest)
    /** Démon (tools/fx_demon.py) a Temný mág (tools/fx_mag.py) – plynulé animace z namalovaných póz. */
    val demon = FxFrames(res, "demon", sample); val mag = FxFrames(res, "mag", sample)
    /** Postavy v pózách (tools/fx_pozy.py). */
    val sinister = FxFrames(res, "sinister", sample); val lich = FxFrames(res, "lich", sample); val kolos = FxFrames(res, "kolos", sample); val archmag = FxFrames(res, "archmag", sample)
    val knez = FxFrames(res, "knez", sample); val ogr = FxFrames(res, "ogr", sample); val berserk = FxFrames(res, "berserk", sample); val sekyrnik = FxFrames(res, "sekyrnik", sample); val najezd = FxFrames(res, "najezd", sample)
    val strep = one(res, R.drawable.fx_strep); val prsten = one(res, R.drawable.fx_prsten); val runa = arrayOf(one(res, R.drawable.fx_runa1), one(res, R.drawable.fx_runa2), one(res, R.drawable.fx_runa3))
    /** Předměty a svítivé textury z obrázků karet. */
    val idol = one(res, R.drawable.fx_idol); val trun = one(res, R.drawable.fx_trun); val mozek = one(res, R.drawable.fx_mozek); val bomba = one(res, R.drawable.fx_bomba); val dyka = one(res, R.drawable.fx_dyka); val sud = one(res, R.drawable.fx_sud)
    val rozeta = one(res, R.drawable.fx_rozeta);
    val banka = one(res, R.drawable.fx_banka); val netopyr = one(res, R.drawable.fx_netopyr)
    val armada = one(res, R.drawable.fx_armada)
    /** Táž armáda přemalovaná na kostlivce (Qwen Edit) – Nemrtvá legie a Lich. */
    val armadaKostry = one(res, R.drawable.fx_armada_kostry)
    /** Kostlivec deroucí se ze země (Vyvolání nemrtvých). */
    val kostlivec = one(res, R.drawable.fx_kostlivec)
    val buben = one(res, R.drawable.fx_buben); val obsidian = one(res, R.drawable.fx_obsidian); val goblin = one(res, R.drawable.fx_goblin); val mince = one(res, R.drawable.fx_mince)
    val karta = one(res, R.drawable.fx_karta)
    /** Kámen mudrců (miska a krystal na stejném plátně), dědic s mečem nad hlavou a klečící, socha předka (tools/fx_legendy.py). */
    val kamenMiska = one(res, R.drawable.fx_kamen_miska); val kamenKrystal = one(res, R.drawable.fx_kamen_krystal)
    val dedicA = one(res, R.drawable.fx_dedic_a); val dedicB = one(res, R.drawable.fx_dedic_b); val predek = one(res, R.drawable.fx_predek)
    val vez = one(res, R.drawable.fx_vez); val pochoden = one(res, R.drawable.fx_pochoden); val krumpac = one(res, R.drawable.fx_krumpac); val krysa = one(res, R.drawable.fx_krysa); val krysa2 = one(res, R.drawable.fx_krysa2); val noha = one(res, R.drawable.fx_noha); val drapy = one(res, R.drawable.fx_tlapa)
    val dalekohled = one(res, R.drawable.fx_dalekohled); val kristal = one(res, R.drawable.fx_kristal); val kniha = one(res, R.drawable.fx_kniha); val oko = one(res, R.drawable.fx_oko); val pero = one(res, R.drawable.fx_pero); val studna = one(res, R.drawable.fx_studna); val roh = one(res, R.drawable.fx_roh); val hodiny = one(res, R.drawable.fx_hodiny); val svitek = one(res, R.drawable.fx_svitek); val saman = one(res, R.drawable.fx_saman); val lucerna = one(res, R.drawable.fx_lucerna); val zolik = one(res, R.drawable.fx_zolik); val hul = one(res, R.drawable.fx_hul); val maska = one(res, R.drawable.fx_maska)
    val kvadr = one(res, R.drawable.fx_kvadr); val kul = one(res, R.drawable.fx_kul); val palicka = one(res, R.drawable.fx_palicka); val jerab = one(res, R.drawable.fx_jerab); val vezicka = one(res, R.drawable.fx_vezicka); val stit = one(res, R.drawable.fx_stit); val stitVez = one(res, R.drawable.fx_stit_vez); val stitLev = one(res, R.drawable.fx_stit_lev); val koruna = one(res, R.drawable.fx_koruna); val zaklad = one(res, R.drawable.fx_zaklad); val bedna = one(res, R.drawable.fx_bedna); val zvon = one(res, R.drawable.fx_zvon)
    /** Povrchy: zemní val, krtčí hromada, vodní příkop (pruh shora), slizká louže, stránka knihy (tools/fx_textury.py). */
    val val1 = one(res, R.drawable.fx_val); val hromada = one(res, R.drawable.fx_hromada); val prikop = one(res, R.drawable.fx_prikop); val louze = one(res, R.drawable.fx_louze); val stranka = one(res, R.drawable.fx_stranka)
    val pijavice = one(res, R.drawable.fx_pijavice)
    /** Mrtvá morová krysa, kterou hrady metají při Moru. */
    val krysaMrtva = one(res, R.drawable.fx_krysa_mrtva)
    /** Temný kodex: otevřená kniha a přední desky (tools/fx_kodex.py). */
    val kodex = one(res, R.drawable.fx_kodex); val kodexDesky = one(res, R.drawable.fx_kodex_desky)
    /** Rozbahněná cesta: vůz bez kol a kolo (tools/fx_vuz.py). */
    val vuz = one(res, R.drawable.fx_vuz); val vuzKolo = one(res, R.drawable.fx_vuz_kolo)
    /** Svatyně: rozsvícená a zhasnutá svatyňka (tools/fx_svatyne.py). */
    val svatyne = one(res, R.drawable.fx_svatyne); val svatyneTma = one(res, R.drawable.fx_svatyne_tma)
    /** Podpora aur a kleteb: kuše a duše (Lovec duší, Kniha kleteb), brána, prapor, runový kámen. */
    val kuse = one(res, R.drawable.fx_kuse); val duse = one(res, R.drawable.fx_duse); val pavouk = one(res, R.drawable.fx_pavouk); val mesic = one(res, R.drawable.fx_mesic); val brana = one(res, R.drawable.fx_brana); val branaHlava = one(res, R.drawable.fx_brana_hlava); val prapor = one(res, R.drawable.fx_prapor); val runak = one(res, R.drawable.fx_runak)
    val icons = arrayOf(one(res, R.drawable.fx_magie), one(res, R.drawable.fx_utok), one(res, R.drawable.fx_kamen), one(res, R.drawable.fx_chaos))

    /** Měkká bílá tečka – záře, světla. */
    val dot: Bitmap = run {
        val n = 96
        Bitmap.createBitmap(IntArray(n * n) { i ->
            val d = min(1.0, hypot(i % n - n / 2.0 + .5, i / n - n / 2.0 + .5) / (n / 2.0))
            ((1 - d).pow(2) * (1 + 2 * d) * 255).toInt().coerceIn(0, 255) shl 24 or 0xFFFFFF
        }, n, n, Bitmap.Config.ARGB_8888)
    }
    private val glows = HashMap<Int, Spr>()
    fun glow(c: Int): Spr = glows.getOrPut(c) { Spr(dot, PorterDuffColorFilter(c or 0xFF000000.toInt(), PorterDuff.Mode.SRC_IN)) }

    /** Měkký kužel světla: vlevo úzký a žhavý, vpravo se rozplývá. */
    val beam = Spr(Bitmap.createBitmap(IntArray(128 * 64) { i ->
        val u = (i % 128) / 127.0; val v = ((i / 128) / 63.0 - .5) * 2; val q = abs(v) / (.1 + .9 * u)
        val a = if (q < 1) (1 - q * q).pow(1.6) * (1 - u).pow(1.5) * min(1.0, u * 14) else 0.0
        val g = (225 + (95 - 225) * min(1.0, u * 1.6)).toInt(); val b = (170 + (25 - 170) * min(1.0, u * 1.8)).toInt()
        ((a * 255).toInt() shl 24) or (255 shl 16) or (g shl 8) or b
    }, 128, 64, Bitmap.Config.ARGB_8888))

    companion object {
        fun load(res: Resources, low: Boolean = false) = FxArt(res, low)
        /** Rub karty ve velikosti pro efekty, se zaoblenými rohy. */
        fun cardBack(res: Resources, id: Int): Spr? {
            val src = BitmapFactory.decodeResource(res, id, BitmapFactory.Options().apply { inScaled = false; inSampleSize = 4 }) ?: return null
            val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            val r = src.width * .07f
            Canvas(out).drawRoundRect(RectF(0f, 0f, src.width.toFloat(), src.height.toFloat()), r, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = android.graphics.BitmapShader(src, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP) })
            return Spr(out.also { it.prepareToDraw() })
        }
    }
}

/** Kreslení podobné 2D plátnu z ukázky: průhlednost, přičítání, posun, natočení (radiány). */
internal class G {
    lateinit var c: Canvas
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val shape = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dst = RectF(); private val src = Rect()
    var alpha = 1.0
    var plus = false
    private val addMode = PorterDuffXfermode(PorterDuff.Mode.ADD)
    private fun a() = (alpha * 255).toInt().coerceIn(0, 255)

    inline fun at(x: Double, y: Double, rot: Double = 0.0, flip: Boolean = false, sx: Double = 1.0, sy: Double = 1.0, f: () -> Unit) {
        c.save(); c.translate(x.toFloat(), y.toFloat()); if (flip) c.scale(-1f, 1f)
        if (rot != 0.0) c.rotate(Math.toDegrees(rot).toFloat())
        if (sx != 1.0 || sy != 1.0) c.scale(sx.toFloat(), sy.toFloat())
        f(); c.restore()
    }
    inline fun add(f: () -> Unit) { val o = plus; plus = true; f(); plus = o; alpha = 1.0 }
    fun rot(r: Double) = c.rotate(Math.toDegrees(r).toFloat())

    fun raw(s: Spr, x: Double, y: Double, w: Double, h: Double) {
        val al = a(); if (al == 0) return
        p.alpha = al; p.colorFilter = s.f; p.xfermode = if (plus) addMode else null
        dst.set(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat())
        c.drawBitmap(s.bmp, null, dst, p)
    }
    fun img(s: Spr, x: Number, y: Number, w: Number, h: Number) = raw(s, x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble())
    /** Výřez obrázku v podílech jeho rozměru. */
    fun part(s: Spr, u0: Double, v0: Double, u1: Double, v1: Double, x: Number, y: Number, w: Number, h: Number) {
        val al = a(); if (al == 0) return
        p.alpha = al; p.colorFilter = s.f; p.xfermode = if (plus) addMode else null
        val bw = s.bmp.width.toDouble(); val bh = s.bmp.height.toDouble()   // výřez v pixelech bitmapy (ne v logickém rozměru)
        src.set((u0 * bw).toInt(), (v0 * bh).toInt(), (u1 * bw).toInt().coerceAtLeast((u0 * bw).toInt() + 1), (v1 * bh).toInt().coerceAtLeast((v0 * bh).toInt() + 1))
        dst.set(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat())
        c.drawBitmap(s.bmp, src, dst, p)
    }
    private val waveV = FloatArray((WAVE_N + 1) * 4)
    /** Obrázek, který se vlní do výšky: [dy] = posun svislého řezu v místě 0–1 zleva. */
    fun wave(s: Spr, x: Double, y: Double, w: Double, h: Double, dy: (Double) -> Double) {
        val al = a(); if (al == 0) return
        for (i in 0..WAVE_N) {
            val u = i / WAVE_N.toDouble(); val px = (x + w * u).toFloat(); val py = y + dy(u); val j = i * 2; val k = (WAVE_N + 1) * 2 + j
            waveV[j] = px; waveV[j + 1] = py.toFloat(); waveV[k] = px; waveV[k + 1] = (py + h).toFloat()
        }
        p.alpha = al; p.colorFilter = s.f; p.xfermode = if (plus) addMode else null
        c.drawBitmapMesh(s.bmp, WAVE_N, 1, waveV, 0, null, 0, p)
    }
    fun blit(s: Spr, x: Number, y: Number, w: Number, h: Number = w, rot: Double = 0.0) {
        val ww = w.toDouble(); val hh = h.toDouble()
        if (rot == 0.0) raw(s, x.toDouble() - ww / 2, y.toDouble() - hh / 2, ww, hh)
        else at(x.toDouble(), y.toDouble(), rot) { raw(s, -ww / 2, -hh / 2, ww, hh) }
    }
    private fun paint(color: Int, stroke: Double = 0.0): Paint = shape.apply {
        this.color = color or 0xFF000000.toInt(); alpha = a(); xfermode = if (plus) addMode else null
        style = if (stroke > 0) Paint.Style.STROKE else Paint.Style.FILL; strokeWidth = stroke.toFloat(); strokeCap = Paint.Cap.ROUND
    }
    fun oval(x: Number, y: Number, rx: Number, ry: Number, color: Int) {
        dst.set((x.toDouble() - rx.toDouble()).toFloat(), (y.toDouble() - ry.toDouble()).toFloat(), (x.toDouble() + rx.toDouble()).toFloat(), (y.toDouble() + ry.toDouble()).toFloat())
        c.drawOval(dst, paint(color))
    }
    fun rect(x: Number, y: Number, w: Number, h: Number, color: Int) =
        c.drawRect(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), paint(color))
    fun arc(x: Number, y: Number, r: Number, from: Double, to: Double, color: Int, stroke: Double, sy: Double = 1.0) {
        val rr = r.toDouble()
        dst.set((x.toDouble() - rr).toFloat(), (y.toDouble() - rr * sy).toFloat(), (x.toDouble() + rr).toFloat(), (y.toDouble() + rr * sy).toFloat())
        c.drawArc(dst, Math.toDegrees(from).toFloat(), Math.toDegrees(to - from).toFloat(), false, paint(color, stroke))
    }
    fun line(x0: Double, y0: Double, x1: Double, y1: Double, color: Int, stroke: Double) =
        c.drawLine(x0.toFloat(), y0.toFloat(), x1.toFloat(), y1.toFloat(), paint(color, stroke))
    fun path(path: Path, color: Int, stroke: Double = 0.0) = c.drawPath(path, paint(color, stroke))

    private val layerPaint = Paint(); private val maskPaint = Paint(); private val shaderM = Matrix()
    private val dstIn = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    private val sweepCols = intArrayOf(0, 0x33000000, 0xFF000000.toInt(), 0, 0)
    private val sweepPos = floatArrayOf(0f, .12f, .262f, .266f, 1f)
    private val sweep = SweepGradient(0f, 0f, sweepCols, sweepPos)
    /** Obrázek ohnutý sítí bodů ([verts] = x, y po řádcích, (nx+1)·(ny+1) bodů). */
    fun mesh(s: Spr, nx: Int, ny: Int, verts: FloatArray) {
        val al = a(); if (al == 0) return
        p.alpha = al; p.colorFilter = s.f; p.xfermode = if (plus) addMode else null
        c.drawBitmapMesh(s.bmp, nx, ny, verts, 0, null, 0, p)
    }
    /** Malovaný srpek za čepelí: ocas se ztrácí od [lead] zpět. */
    fun crescent(s: Spr, x: Double, y: Double, lead: Double, r: Double, al: Double, flip: Boolean, inner: Boolean) {
        if (al <= 0.01) return
        val z = r / .405
        at(x, y, 0.0, flip) {
            dst.set((-z / 2).toFloat(), (-z / 2).toFloat(), (z / 2).toFloat(), (z / 2).toFloat())
            layerPaint.xfermode = addMode; layerPaint.alpha = (al * 255).toInt().coerceIn(0, 255)
            val n = c.saveLayer(dst, layerPaint)
            val op = plus; plus = false; alpha = 1.0
            at(0.0, 0.0, lead - .62) { raw(s, -z / 2, -z / 2, z, z); if (inner) { alpha = .35; raw(s, -z * .455, -z * .455, z * .91, z * .91); alpha = 1.0 } }
            shaderM.setRotate(Math.toDegrees(lead - 1.66).toFloat()); sweep.setLocalMatrix(shaderM)
            maskPaint.shader = sweep; maskPaint.xfermode = dstIn
            c.drawRect((-z / 2).toFloat(), (-z / 2).toFloat(), (z / 2).toFloat(), (z / 2).toFloat(), maskPaint)
            plus = op
            c.restoreToCount(n)
        }
    }
}

internal class V(val x: Double, val y: Double) { operator fun component1() = x; operator fun component2() = y }
internal class FxPart(val im: Spr, var x: Double, var y: Double, val s0: Double, val s1: Double, val life: Double, var vx: Double, var vy: Double, val add: Boolean, val al: Double,
    val drag: Double, val ay: Double, val vr: Double, var rot: Double, val fi: Double, val fo: Double, val ease: Int, val sx: Double, val wide: Boolean, val sm: Boolean) { var t = 0.0 }
internal class FxSpark(var x: Double, var y: Double, var vx: Double, var vy: Double, val c: Int, val life: Double, val gv: Double, val w: Double, val drag: Double) { var t = 0.0 }
internal class FxStone(var x: Double, var y: Double, var vx: Double, var vy: Double, val s: Double, val im: Spr, var w: Double, val life: Double) { var t = 0.0; var a = Random.nextDouble() * 6 }
internal class FxLight(var x: Double, var y: Double, var r: Double, var i: Double, var c: Int, val dec: Double, val keep: Boolean, val run: FxRun) { var dead = false }
internal class FxBeam(val x: Double, val y: Double, val a: Double, val len: Double, val w: Double, val life: Double) { var t = 0.0 }
internal class FxCust(val run: FxRun, val back: Boolean, val draw: (G) -> Unit, val step: (Double) -> Boolean)
internal class FxQ(val run: FxRun, val t: Double, val f: () -> Unit)
/** Jeden běžící efekt: cíl, směr a napojení na životy. Víc efektů běží v jednom jádře současně. */
internal class FxRun(var target: Bld, var dir: Int) {
    /** Dopad: podíl zásahu 0–1 (1 = životy oběti se ukážou celé). */
    var onHit: (Double) -> Unit = {}
    var onHeal: () -> Unit = {}
    var dimTo = 0.0
    /** Krvavá obloha s měsícem 0–1 (Krvavý měsíc). */
    var skyTo = 0.0
    /** Temnofialová obloha s vírem 0–1 (Temný mág); [voidX] = střed víru. */
    var voidTo = 0.0; var voidX = 0.0
    var mark = 0L
    /** Vlastní ztráta hrajícího se už ukázala (Hod cihlou: cihla vytržená z jeho zdi). */
    var selfHit = false
    /** Zbytek děje už je jen dohasínání – nikdo na něj nečeká. */
    var tail = false
    /** Zásah do hradby i hradu zároveň: kolik ubude čemu a na co se střílí ([shot]). */
    var lossWall = 0; var lossCastle = 0
    var wallB: Bld? = null; var castleB: Bld? = null
    /** Podíl střel, které jdou na hradbu (0 = efekt míří jen na jeden cíl). */
    var share = 0.0
    /** Kolik surovin měla oběť před zahráním karty – víc jí ukrást nejde (null = neznámo). */
    var avail: IntArray? = null
    /** Koule krádeže suroviny [i]: vyletěla od oběti (false) / dopadla ke zloději (true). */
    var onSteal: (Int, Boolean) -> Unit = { _, _ -> }
    /** Kámen mudrců: [z které suroviny, na kterou, kolik]; null = nevybralo se nic. */
    var conv: IntArray? = null
    /** Kus suroviny [i] opustil zásobu (false) / doletěl do nové (true). */
    var onConv: (Int, Boolean) -> Unit = { _, _ -> }
    /** Kolik hradu hrající získal (Daň z chaosu: nesplněná podmínka = 0 → bez krádeže). */
    var selfGain = 0
    /** Platí i podmíněný útok navíc (Obří pavouk: druhé kousnutí). */
    var bonus = false
}
internal enum class DecalKind { SCORCH, GASH, CRACK }
internal class FxDecal(val k: DecalKind, val u: Double, val v: Double, val s: Double, val r: Double, val life: Double, val cool: Double, val im: Spr? = null, val blood: Boolean = false, val shape: Path? = null, val thin: Path? = null) { var t = 0.0 }
internal class FxStuck(val u: Double, val v: Double, val r: Double, val len: Double, val life: Double, val fire: Boolean) { var t = 0.0; var fall = -1.0 }
internal class FxGround(val x: Double, val y: Double, val r: Double, val len: Double, val life: Double, val fire: Boolean) { var t = 0.0 }

/** Políčko suroviny na panelu (pro krádeže a sabotáže), v jednotkách efektů. */
internal class FxTile(val x: Double, val y: Double, val w: Double, val h: Double) { var sh = 0.0; var gl = 0.0; var gc = 0xFFFFFF; var crack = 0.0 }

/** Stavba, na kterou efekty míří. Tvar a stav si bere z [CastleFx] kreslené stavby. */
internal class Bld(private val e: BattleFx, val wall: Boolean, val flip: Boolean) {
    /** Kreslená stavba; null = není na obrazovce. */
    var fx: CastleFx? = null
    /** Levý horní roh a šířka stavby v px vůči vrstvě efektů. */
    var left = 0f; var top = 0f; var width = 0f
    var shake = 0.0
    val decals = ArrayList<FxDecal>(); val stuck = ArrayList<FxStuck>()
    val ready get() = fx != null && fx!!.side > 0f && width > 0f
    val cx: Double get() = (left + width / 2).toDouble() / e.scale
    val side: Double get() = (fx?.side ?: 1f).toDouble() / e.scale
    val s: Double get() = side * (fx?.vis ?: 1f)
    val gv get() = fx?.spec?.groundV?.toDouble() ?: .94
    val hv get() = fx?.spec?.heightV?.toDouble() ?: .87
    fun P(u: Double, v: Double) = V(cx + (if (flip) -1 else 1) * (u - .5) * s, e.GY + (v - gv) * s)
    fun inv(x: Double, y: Double) = V((if (flip) -1 else 1) * (x - cx) / s + .5, (y - e.GY) / s + gv)
    private fun solid(u: Double, v: Double): Boolean {
        val f = fx ?: return false
        val x = (u * 100).toInt(); val y = (v * 100).toInt()
        return x in 0..99 && y in 0..99 && (f.art.px[f.stage.coerceIn(0, 4)][y * 100 + x] ushr 24) > 140
    }
    fun surf(u0: Double = .25, u1: Double = .75, v0: Double = .15, v1: Double = .9): V {
        repeat(50) { val u = u0 + (u1 - u0) * Random.nextDouble(); val v = v0 + (v1 - v0) * Random.nextDouble(); if (solid(u, v)) return V(u, v) }
        return V(.5, gv - .12)
    }
    /** Náhodné místo na povrchu na obrazovce. */
    fun spot(u0: Double = .25, u1: Double = .75, v0: Double = .15, v1: Double = .9) = surf(u0, u1, v0, v1).let { P(it.x, it.y) }
    /** Světla v oknech aktuálního stavu (pro bombu). */
    fun windows(): List<V> = fx?.let { f -> f.spec.lights.getOrNull(min(f.stage, 2))?.map { V(it.first.toDouble(), it.second.toDouble()) } }?.takeIf { it.isNotEmpty() }
        ?: List(7) { surf(.3, .7, .3, .85) }
}

/**
 * Postupné líznutí karty, která pak zlevní celou ruku (Archmág). Hra a animace na sebe čekají navzájem:
 * líznutí na [wanted] (animace karty už běží), zlevnění na [done] (všechny karty jsou v ruce).
 */
internal class HandDraw {
    @Volatile var wanted = false
    @Volatile var done = false
}

/**
 * Ceny v mé ruce během Archmágovy animace: pravidla už zlevnila, ale karta ukazuje starou cenu,
 * dokud do ní neuhodí blesk. Zásahy jdou zleva doprava, takže stačí počet zasažených karet [hit].
 */
internal object HandPrices {
    /** Nejdelší čekání na zásah – kdyby se animace nedohrála, ceny se ukážou samy. */
    const val MAX_MS = 9_000L
    /** Změna ceny, která se ještě neukázala (záporná = sleva); 0 = nic se nezdržuje. */
    var off by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    private var hit by androidx.compose.runtime.mutableIntStateOf(0)
    fun hold(change: Int) { hit = 0; off = change }
    fun strike(idx: Int) { if (off != 0 && idx >= hit) hit = idx + 1 }
    fun release() { off = 0; hit = 0 }
    /** Karta tak, jak ji má ruka na místě [idx] ukázat. Karta bez slevy (líznutá později) se nemění. */
    fun shown(card: Card, idx: Int): Card =
        if (off < 0 && idx >= hit && card.costModifier <= off) card.copy(costModifier = card.costModifier - off) else card
}

private const val WAVE_N = 14   // dílků vlnícího se obrázku (G.wave)

/** Kdy nejpozději dopadne právě běžící efekt – tah AI na něj počká (viz GameViewModel). */
internal object BattleFxClock {
    @Volatile private var until = 0L
    fun busyFor(ms: Long) { until = max(until, System.currentTimeMillis() + ms) }
    fun clear() { until = 0L }
    /** Nějaký efekt se ještě hraje (nastavuje kreslicí smyčka bojiště). */
    @Volatile var acting = false
    /** Efekty, které čekají na svůj začátek nebo právě běží (karta, suroviny). */
    @Volatile var pending = 0
    /** Poslední doběhla animace získaného dolu – po ní stačí krátká pauza [SHORT_GAP_MS]. */
    @Volatile var shortGap = false
    const val SHORT_GAP_MS = 250L
    /** Meč Únavy ještě nedopadl; na pomalém telefonu běží animace déle než [fatigueHitMs]. */
    @Volatile var fatigueFlying = false
    /** Životy ubydou až s dopadem meče (pojistka 3 s, kdyby bojiště zmizelo). */
    suspend fun awaitFatigue() {
        var left = 3000L
        while (fatigueFlying && left > 0) { kotlinx.coroutines.delay(16L); left -= 16L }
        fatigueFlying = false
    }
    /** Hráč právě líže kartou, která pak zlevní ruku (viz [HandDraw]). */
    @Volatile var handDraw: HandDraw? = null
    /**
     * Počká, až doběhnou VŠECHNY animace. true = nějaká opravdu běžela.
     * S [draw] skončí i ve chvíli, kdy na líznuté karty čeká animace zahrané karty – jinak by čekaly na sebe navzájem.
     */
    suspend fun awaitIdle(max: Long = 14_000L, draw: HandDraw? = null): Boolean {
        kotlinx.coroutines.delay(120L)      // bojiště musí kartu nejdřív uvidět
        var left = max; var any = false
        while ((busy || acting || pending > 0) && draw?.wanted != true && left > 0) { any = true; kotlinx.coroutines.delay(40L); left -= 40L }
        return any
    }
    /** Konec hry: počká, až poslední efekt CELÝ doběhne a stavba dopadne (výsledek ho nesmí překrýt). */
    suspend fun awaitEnd() {
        await()
        var left = 14_000L      // i fronta mých karet; jinak se skončí hned po doběhnutí
        while ((acting || pending > 0) && left > 0) { kotlinx.coroutines.delay(50L); left -= 50L }
        kotlinx.coroutines.delay(700L)
    }
    private val busy get() = until > System.currentTimeMillis()
    /** Počká na dopad, nejvýš ~3,5 s. Krátký náběh = bojiště musí novou kartu nejdřív uvidět. */
    suspend fun await() {
        kotlinx.coroutines.delay(60L)
        var left = 3500L
        while (busy && left > 0) { kotlinx.coroutines.delay(40L); left -= 40L }
    }
}

/** Stav a kreslení efektů. Všechno běží na hlavním vlákně v kreslicí smyčce. */
internal class BattleFx {
    var art: FxArt? = null
    var scale = 1f
    var W = 1600.0; var H = 720.0; var GY = 470.0
    /** Úroveň detailu 0,35–1: při pomalých snímcích sama klesá. */
    var ql = 1.0
    val pc = Bld(this, false, false); val pw = Bld(this, true, false); val ec = Bld(this, false, true); val ew = Bld(this, true, true)
    val all = listOf(pc, ec, pw, ew)
    private val root = FxRun(ec, 1)
    /** Efekt, který se právě počítá – díky němu nové částice a odložené kroky patří správnému efektu. */
    var cur = root
    var target: Bld get() = cur.target
        set(v) { cur.target = v }
    var dir: Int get() = cur.dir
        set(v) { cur.dir = v }
    var dimTo: Double get() = cur.dimTo
        set(v) { cur.dimTo = v }
    var voidTo: Double get() = cur.voidTo
        set(v) { cur.voidTo = v }
    var skyTo: Double get() = cur.skyTo
        set(v) { cur.skyTo = v }
    var onHit: (Double) -> Unit get() = cur.onHit
        set(v) { cur.onHit = v }
    var onHeal: () -> Unit get() = cur.onHeal
        set(v) { cur.onHeal = v }
    /** Spustí efekt vedle už běžících. */
    fun start(run: FxRun, f: BattleFx.() -> Unit) { cur = run; f(); cur = root }
    fun acting(run: FxRun) = !run.tail && (custom.any { it.run === run } || queue.any { it.run === run })
    /** Kolik z [n] střel padne na hradbu, než padne celá; 0 = všechny na [target]. */
    private fun wallShots(n: Int): Int {
        val w = cur.wallB; val c = cur.castleB
        if (n < 2 || w == null || c == null || !w.ready || !c.ready || cur.lossWall <= 0 || cur.lossCastle <= 0) return 0
        val k = kotlin.math.ceil(n * cur.lossWall / (cur.lossWall + cur.lossCastle).toDouble()).toInt().coerceIn(1, n - 1)
        cur.share = k / n.toDouble()
        return k
    }
    /** Cíl [i]-té z [n] střel: první zboří hradbu, zbytek letí na hrad. */
    fun shot(i: Int, n: Int): Bld { val k = wallShots(n); return if (k == 0) target else if (i < k) cur.wallB!! else cur.castleB!! }
    fun kill(run: FxRun) { custom.removeAll { it.run === run }; queue.removeAll { it.run === run }; lights.removeAll { it.keep && it.run === run } }
    private var frame = 0L
    /** Střed zahrané karty a místa karet v ruce oběti (Kletba cen), v jednotkách efektů. */
    var slot: V? = null
    /** Střed balíčku na obrazovce (true = hráčův); null = neznámý. */
    var deckSrc: ((Boolean) -> V?)? = null
    var hexRects: List<RectF> = emptyList()
    /** Aktuální místa karet v ruce (Archmág: líznuté karty doletí až během efektu). */
    var hexSource: (() -> List<RectF>)? = null
    fun freshHex(): List<RectF> = hexSource?.invoke() ?: hexRects
    /** Ruby karet: můj, soupeřův (null = výchozí obrázek). */
    val cardBacks = arrayOfNulls<Spr>(2)
    fun back(me: Boolean) = cardBacks[if (me) 0 else 1] ?: I.karta
    val I get() = art!!
    val g = G()
    /** Zvuk dopadu uvnitř efektu (zvuk karty samotné řídí [CardSoundSync]). */
    var onSnd: (FxSnd, Float) -> Unit = { _, _ -> }
    fun snd(s: FxSnd, vol: Double = 1.0) = onSnd(s, vol.toFloat())

    var T = 0.0; var shake = 0.0; var flash = 0.0; var flashC = 0xFFEBC8; var dim = 0.0; var stop = 0.0
    /** Krvavá obloha: 0 = nic, 1 = celé pozadí rudé a měsíc nahoře. */
    var sky = 0.0
    /** Temnofialová obloha: 0 = nic, 1 = celé pozadí ve tmě a za mágem vír. */
    var voidK = 0.0; var voidX = 0.0
    /** Měsíc vychází stranou od zahrané karty uprostřed, na straně hrajícího (-1 vlevo, 1 vpravo). */
    var moonSide = -1
    /** Výška krvavého měsíce 0–1: při vyvolání stoupá se [sky], dolů už nejde – nahoře se jen rozplyne. */
    var moonUp = 0.0
    val moonX get() = W * (.5 + .155 * moonSide); val moonY get() = lerp(GY - 60, GY - 285, moonUp)
    val parts = ArrayList<FxPart>(); val backs = ArrayList<FxPart>(); val fronts = ArrayList<FxPart>()
    val sparks = ArrayList<FxSpark>(); val stones = ArrayList<FxStone>(); val lights = ArrayList<FxLight>(); val beams = ArrayList<FxBeam>()
    var custom = ArrayList<FxCust>(); val queue = ArrayList<FxQ>(); val ground = ArrayList<FxGround>()
    /** Políčka surovin [0–3 hráč, 4–7 soupeř]. */
    val tiles = arrayOfNulls<FxTile>(8)

    /** Efekt se ještě děje (stopy na zdivu a dohasínání se nepočítají). */
    val acting get() = custom.any { !it.run.tail } || queue.any { !it.run.tail }
    val busy get() = custom.isNotEmpty() || queue.isNotEmpty() || parts.isNotEmpty() || backs.isNotEmpty() || fronts.isNotEmpty() || sparks.isNotEmpty() || stones.isNotEmpty() || lights.isNotEmpty() || beams.isNotEmpty() ||
        ground.isNotEmpty() || shake > .2 || flash > .01 || dim > .01 || sky > .01 || voidK > .01 || all.any { it.decals.isNotEmpty() || it.stuck.isNotEmpty() || it.shake > .2 } || tiles.any { it != null && (it.gl > .02 || it.sh > .2 || it.crack > .02) }

    /** Zruší běžící děj (nová karta přišla dřív); částice a stopy dohasnou samy. */
    fun abort() { custom.clear(); queue.clear(); lights.removeAll { it.keep }; dimTo = 0.0; stop = 0.0 }

    fun clear() {
        parts.clear(); backs.clear(); fronts.clear(); sparks.clear(); stones.clear(); lights.clear(); beams.clear(); custom.clear(); queue.clear(); ground.clear()
        all.forEach { it.decals.clear(); it.stuck.clear(); it.shake = 0.0 }
        tiles.forEach { it?.apply { sh = 0.0; gl = 0.0; crack = 0.0 } }
        shake = 0.0; flash = 0.0; dim = 0.0; dimTo = 0.0; sky = 0.0; voidK = 0.0; stop = 0.0
    }

    // ── Pomocníci se jmény z ukázky ──
    fun R() = Random.nextDouble()
    fun rnd(a: Number, b: Number) = a.toDouble() + (b.toDouble() - a.toDouble()) * Random.nextDouble()
    fun <X> pick(a: Array<X>): X = a[Random.nextInt(a.size)]
    fun pickC(vararg c: Int) = c[Random.nextInt(c.size)]
    fun clamp(x: Double) = x.coerceIn(0.0, 1.0)
    fun lerp(a: Number, b: Number, t: Double) = a.toDouble() + (b.toDouble() - a.toDouble()) * t
    fun eo(t: Double) = 1 - (1 - t).pow(3)
    fun glow(c: Int) = I.glow(c)
    fun src() = if (dir > 0) pc else ec
    fun wallT() = if (dir > 0) ew else pw
    fun at(d: Number, f: () -> Unit) { queue.add(FxQ(cur, T + d.toDouble(), f)) }
    fun cust(draw: (G) -> Unit = {}, back: Boolean = false, step: (Double) -> Boolean) { custom.add(FxCust(cur, back, draw, step)) }

    fun spr(im: Spr, x: Number, y: Number, s0: Number, s1: Number, life: Number, vx: Number = 0, vy: Number = 0, add: Boolean = false, al: Number = 1, drag: Number = 0, ay: Number = 0,
            vr: Number = 0, rot: Double? = null, fi: Number = 0, fo: Number = .35, ease: Int = 0, layer: Int = 0, sx: Number = 1, wide: Boolean = false, sm: Boolean = false, key: Boolean = false) {
        if (ql < 1 && !key && R() > ql) return
        val p = FxPart(im, x.toDouble(), y.toDouble(), s0.toDouble(), s1.toDouble(), life.toDouble(), vx.toDouble(), vy.toDouble(), add, al.toDouble(), drag.toDouble(), ay.toDouble(),
            vr.toDouble(), rot ?: rnd(0, FX_TAU), fi.toDouble(), fo.toDouble(), ease, sx.toDouble(), wide, sm)
        (if (layer == 1) backs else if (layer == 2) fronts else parts).add(p)
    }
    fun smoke(x: Number, y: Number, vx: Number, vy: Number, s0: Number, s1: Number, life: Number, al: Number, set: Array<Spr> = I.dark, fi: Number = .12, ay: Number = 0) =
        spr(pick(set), x, y, s0, s1, life, vx, vy, al = al, vr = rnd(-.45, .45), drag = 1.1, fi = fi, ay = ay, sm = true, ease = 1)
    fun dust(x: Number, y: Number, n: Int, k: Number) { val q = k.toDouble(); repeat(n) { smoke(x.toDouble() + rnd(-20, 20) * q, y.toDouble() + rnd(-4, 4), rnd(-70, 70) * q, rnd(-34, -4) * q, rnd(26, 42) * q, rnd(80, 130) * q, rnd(.9, 1.7), .42, I.dustS) } }
    fun flame(x: Double, y: Double, s: Double) = spr(pick(I.tongue), x, y - s * .3, s * .8, s * .4, rnd(.22, .42), rnd(-6, 6), rnd(-46, -22), add = R() < .35, al = .95, rot = rnd(-.25, .25), vr = rnd(-.5, .5), fi = .2, sx = rnd(1.5, 2.2) * (if (R() < .5) -1 else 1))
    fun light(x: Number, y: Number, r: Number, i: Number, c: Int, dec: Number = 0): FxLight {
        val d = dec.toDouble(); return FxLight(x.toDouble(), y.toDouble(), r.toDouble(), i.toDouble(), c, d, d == 0.0, cur).also { lights.add(it) }
    }
    fun spark(x: Number, y: Number, vx: Number, vy: Number, c: Int = 0xFFAA46, life: Number? = null, gv: Number = 620, w: Number? = null, drag: Number = .6) {
        if (ql < 1 && R() > ql) return
        sparks.add(FxSpark(x.toDouble(), y.toDouble(), vx.toDouble(), vy.toDouble(), c, life?.toDouble() ?: rnd(.5, 1.1), gv.toDouble(), w?.toDouble() ?: rnd(1.4, 2.8), drag.toDouble()))
    }
    private val stoneCols = HashMap<Int, Spr>()
    fun stone(x: Number, y: Number, vx: Number, vy: Number, s: Number, c: Int = 0x8A8478) {
        if (ql < 1 && R() > ql) return
        stones.add(FxStone(x.toDouble(), y.toDouble(), vx.toDouble(), vy.toDouble(), s.toDouble(), stoneCols.getOrPut(c) { I.balvan.tint(c, 0x0A0908) }, rnd(-10, 10), rnd(1, 1.8)))
    }
    fun explosion(x: Double, y: Double, k: Double) {
        flash = max(flash, .13 * k); flashC = 0xFFC88C
        light(x, y, 620 * k, 1.5 * k, 0xFF963C, 2.6); light(x, y, 240 * k, 1.1, 0xFFE1AA, 7)
        spr(glow(0xFFF0D2), x, y, 160 * k, 520 * k, .16, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
        spr(glow(0xFF7828), x, y, 300 * k, 760 * k, .55, add = true, al = .55, rot = 0.0, layer = 2, ease = 1, key = true)
        repeat((11 * k).toInt()) { val a = rnd(0, FX_TAU); val v = rnd(50, 210) * k; smoke(x + rnd(-20, 20), y + rnd(-20, 20), cos(a) * v, sin(a) * v * .7 - rnd(20, 70), rnd(70, 110) * k, rnd(170, 250) * k, rnd(1.3, 2.3), .95, if (R() < .4) I.warm else I.dark, .1, -24) }
        for (i in 0..2) spr(I.boom[i], x + rnd(-14, 14) * k, y + rnd(-14, 14) * k, rnd(90, 130) * k, rnd(330, 420) * k, rnd(.3, .42) + i * .07, add = i == 0, vr = rnd(-.5, .5), ease = 2, fo = .6, layer = 2, key = true)
        repeat((20 * k).toInt()) { i -> val a = rnd(0, FX_TAU); val v = rnd(150, 470) * k; spr(pick(I.fire), x, y, rnd(90, 150) * k, rnd(10, 26) * k, rnd(.4, .95), cos(a) * v, sin(a) * v * .8 - 40, add = R() < .3, drag = 3.6, ay = -70, vr = rnd(-2.5, 2.5), fi = .05, layer = if (i % 3 == 0) 2 else 0) }
        repeat((50 * k).toInt()) { val a = rnd(0, FX_TAU); val v = rnd(120, 760) * kotlin.math.sqrt(k); spark(x, y, cos(a) * v, sin(a) * v - 120, pickC(0xFFBE5A, 0xFF8C32, 0xFFE1A0), rnd(.5, 1.5)) }
        repeat((22 * k).toInt()) { stone(x + rnd(-20, 20), y + rnd(-20, 20), rnd(-320, 320) * k, rnd(-460, -60) * k, rnd(3, 10) * k) }
    }
    fun scorch(b: Bld, x: Double, y: Double, s: Double, im: Spr? = null, cool: Double = 2.6) { val (u, v) = b.inv(x, y); b.decals.add(FxDecal(DecalKind.SCORCH, u, v, s, rnd(0, FX_TAU), 5.5, cool, im)) }
    fun crack(b: Bld, u: Double, v: Double, s: Double, cool: Double = .01) { b.decals.add(FxDecal(DecalKind.CRACK, u, v, s, rnd(0, FX_TAU), 5.5, cool)) }
    /** Srpkovitá rána po čepeli mezi dvěma body stavby (souřadnice obrázku 0–1). */
    fun gash(b: Bld, a: V, e: V, bx: Double, by: Double, cool: Double, blood: Boolean = false, life: Double = 5.5) {
        fun shape(w: Double): Path {
            val n = 14; val dx = e.x - a.x; val dy = e.y - a.y; val l = hypot(dx, dy).coerceAtLeast(.001); val nx = -dy / l; val ny = dx / l
            val jit = DoubleArray(n + 1) { R() }
            return Path().apply {
                for (i in 0..n) { val k = i / n.toDouble(); val o = w * sin(k * PI) * (.7 + .5 * jit[i]); val px = a.x + dx * k + sin(k * PI) * bx + nx * o; val py = a.y + dy * k + sin(k * PI) * by + ny * o; if (i == 0) moveTo(px.toFloat(), py.toFloat()) else lineTo(px.toFloat(), py.toFloat()) }
                for (i in n downTo 0) { val k = i / n.toDouble(); val o = -w * .8 * sin(k * PI) * (.7 + .5 * jit[n - i]); lineTo((a.x + dx * k + sin(k * PI) * bx + nx * o).toFloat(), (a.y + dy * k + sin(k * PI) * by + ny * o).toFloat()) }
                close()
            }
        }
        b.decals.add(FxDecal(DecalKind.GASH, 0.0, 0.0, 0.0, 0.0, life, cool, blood = blood, shape = shape(.015), thin = shape(.006)))
    }

    // ── Krok ──
    fun step(dt0: Double) {
        var dt = dt0
        flash *= exp(-dt * 13)
        if (stop > 0) { stop -= dt; dt *= .04 }
        T += dt
        var i = 0
        while (i < queue.size) { if (queue[i].t <= T) { val q = queue.removeAt(i); cur = q.run; q.f() } else i++ }
        for (b in all) {
            b.shake *= exp(-dt * 7)
            b.decals.removeAll { it.t += dt; it.t >= it.life }
            b.stuck.removeAll { a -> a.t += dt; if (a.fall >= 0) a.fall += dt * 260 * (1 + a.fall * .02); a.t >= a.life || a.fall > 400 }
        }
        val now = custom; custom = ArrayList()
        val keep = ArrayList<FxCust>(now.size)
        for (c in now) { cur = c.run; if (c.step(dt)) keep.add(c) }
        cur = root
        keep.addAll(custom); custom = keep
        for (arr in arrayOf(parts, backs, fronts)) {
            for (p in arr) { p.t += dt; val d = if (p.drag > 0) exp(-p.drag * dt) else 1.0; p.vx *= d; p.vy = p.vy * d + p.ay * dt; p.x += p.vx * dt; p.y += p.vy * dt; p.rot += p.vr * dt }
            arr.removeAll { it.t >= it.life }
        }
        for (s in sparks) { s.t += dt; s.vy += s.gv * dt; val d = exp(-s.drag * dt); s.vx *= d; s.vy *= d; s.x += s.vx * dt; s.y += s.vy * dt; if (s.y > GY + 14 && s.vy > 0 && s.gv > 0) { s.vy *= -.35; s.vx *= .6 } }
        sparks.removeAll { it.t >= it.life }
        for (s in stones) { s.t += dt; s.vy += 820 * dt; s.x += s.vx * dt; s.y += s.vy * dt; s.a += s.w * dt; if (s.y > GY + 4 && s.vy > 0) { s.vy *= -.32; s.vx *= .55; s.w *= .5 } }
        stones.removeAll { it.t >= it.life }
        for (l in lights) if (l.dec > 0) l.i *= exp(-l.dec * dt)
        lights.removeAll { it.dead || (!it.keep && it.i <= .02) }
        for (b in beams) b.t += dt
        beams.removeAll { it.t >= it.life }
        for (a in ground) a.t += dt
        ground.removeAll { it.t >= it.life }
        for (t in tiles) t?.apply { sh *= exp(-dt * 6); gl *= exp(-dt * 2.5); crack *= exp(-dt * .9) }
        shake *= exp(-dt * 7.5); 
        // Ztmavení podle běžících efektů; světlo doběhlého efektu nesmí zůstat viset
        frame++
        var d = 0.0; var m = 0.0; var vo = 0.0
        for (c in custom) { c.run.mark = frame; d = max(d, c.run.dimTo); m = max(m, c.run.skyTo); if (c.run.voidTo > vo) { vo = c.run.voidTo; voidX = c.run.voidX } }
        for (q in queue) { q.run.mark = frame; d = max(d, q.run.dimTo); m = max(m, q.run.skyTo) }
        sky += (m - sky) * min(1.0, dt * 3.2); moonUp = max(moonUp, sky); voidK += (vo - voidK) * min(1.0, dt * 3.6)
        dim += (d - dim) * min(1.0, dt * 5)
        lights.removeAll { it.keep && it.run.mark != frame }
    }
    // Méně pohybu: [shake] se počítá dál (řídí se jím vibrace), jen se podle něj nic neposouvá
    val shakeX get() = if (GameSettings.reduceMotion) 0.0 else sin(T * 83) * shake * .55
    val shakeY get() = if (GameSettings.reduceMotion) 0.0 else cos(T * 67) * shake * .32

    // ── Kreslení ──
    private fun drawParts(arr: ArrayList<FxPart>) {
        for (p in arr) {
            val k = p.t / p.life; val e = if (p.ease == 2) 1 - (1 - k).pow(5) else if (p.ease == 1) eo(k) else k
            val s = p.s0 + (p.s1 - p.s0) * e; var a = p.al
            if (p.fi > 0 && k < p.fi) a *= k / p.fi
            if (p.sm) a *= (1 - k).pow(1.1) else if (k > 1 - p.fo) a *= (1 - k) / p.fo
            if (a <= .01) continue
            g.alpha = clamp(a); g.plus = p.add
            val w = if (p.wide) s else s * abs(p.sx); val h = if (p.wide) s * p.sx else s
            if (p.rot == 0.0 && p.sx > 0) g.raw(p.im, p.x - w / 2, p.y - h / 2, w, h)
            else g.at(p.x, p.y, p.rot, p.sx < 0) { g.raw(p.im, -w / 2, -h / 2, w, h) }
        }
        g.alpha = 1.0; g.plus = false
    }

    /** Vrstva za stavbami: ztmavení, světlo na zemi, záře za hradem. Plátno je v px vrstvy efektů. */
    fun drawBack(c: Canvas) {
        if (art == null) return
        g.c = c; c.save(); c.scale(scale, scale)
        if (dim > .01) { g.alpha = dim; g.rect(-60, -60, W + 120, H + 120, 0x040206); g.alpha = 1.0 }
        if (sky > .01) {
            g.alpha = .50 * sky; g.rect(-60, -60, W + 120, H + 120, 0x8E1606); g.alpha = 1.0
            val r = 120.0; val x = moonX; val y = moonY
            g.plus = true
            g.alpha = .42 * sky; g.raw(glow(0xFF4A18), x - W * .62, y - H * .75, W * 1.24, H * 1.5)
            g.alpha = .55 * sky; g.raw(glow(0xFF7830), x - r * 2.1, y - r * 2.1, r * 4.2, r * 4.2)
            g.plus = false; g.alpha = clamp(sky * 1.3); g.raw(I.mesic, x - r, y - r, 2 * r, 2 * r); g.alpha = 1.0
        }
        if (voidK > .01) {
            val y = GY - 300
            g.alpha = .88 * voidK; g.rect(-60, -60, W + 120, H + 120, 0x08020F); g.alpha = 1.0
            for (i in 0..11) { val a = i / 12.0 * FX_TAU + T * .16; val r = 470 + 90 * sin(i * 2.1); g.alpha = .6 * voidK; g.blit(I.violetSmoke[i % 4], voidX + cos(a) * r * 1.25, y + sin(a) * r * .55, 460, 340, i + T * .2) }
            g.plus = true
            g.alpha = .22 * voidK; g.raw(glow(0x5A1EB4), voidX - W * .55, y - H * .8, W * 1.1, H * 1.6)
            for (i in 0..2) { g.alpha = (.22 - i * .04) * voidK; val z = (980 - i * 230) * (1 + .03 * sin(T * 1.7 + i)); g.blit(I.voidSwirl[i], voidX, y, z, z * .62, T * (.35 + i * .25)) }
            g.plus = false; g.alpha = 1.0
        }
        g.plus = true
        for (l in lights) { val f = clamp(1 - abs(GY - l.y) / (l.r * 1.2)) * l.i; if (f < .02) continue; g.alpha = clamp(f * .5); g.raw(glow(l.c), l.x - l.r * .9, GY + 6 - l.r * .13, l.r * 1.8, l.r * .26) }
        g.alpha = 1.0; g.plus = false
        drawParts(backs)
        c.restore()
    }

    private val lightLayer = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }
    private val mulPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY) }
    private val maskIn = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    private val rf = RectF()

    /** Stopy zásahů a nasvícení jedné stavby. */
    private fun drawBuilding(c: Canvas, b: Bld) {
        val f = b.fx ?: return
        if (!b.ready) return
        val bmp = f.art.bmps[f.stage.coerceIn(0, 4)]
        val s = b.s; val sx = if (b.shake > .2 && !GameSettings.reduceMotion) sin(T * 90) * b.shake else 0.0
        c.save(); c.translate((b.cx + sx).toFloat(), GY.toFloat()); if (b.flip) c.scale(-1f, 1f)
        val x0 = -s / 2; val y0 = -s * b.gv
        rf.set(x0.toFloat(), y0.toFloat(), (x0 + s).toFloat(), (y0 + s).toFloat())
        // Vrstvy se zaokrouhlí na celé body a maska by jejich krajní řadu zakryla jen napůl – zbyl by
        // z ní viditelný čtverec. Ořez o dva body dovnitř, stavba k okraji políčka nesahá.
        val inset = 2f / scale
        c.save(); c.clipRect(rf.left + inset, rf.top + inset, rf.right - inset, rf.bottom - inset)
        if (b.decals.isNotEmpty()) {
            val n = c.saveLayer(rf, null)
            for (d in b.decals) {
                val k = clamp((d.life - d.t) / 1.2)
                when (d.k) {
                    DecalKind.SCORCH -> { val z = d.s * s; g.alpha = k * (if (d.im != null) .85 else .55)
                        g.at(x0 + d.u * s, y0 + d.v * s, d.r) { val im = d.im ?: I.smoke[0]; if (d.im == null) { g.raw(sootA, -z / 2, -z / 2, z, z); g.rot(1.7); g.raw(sootB, -z * .46, -z * .46, z * .92, z * .92) } else { g.raw(im, -z / 2, -z / 2, z, z) } } }
                    DecalKind.CRACK -> { val z = d.s * s; g.alpha = k * .9; g.at(x0 + d.u * s, y0 + d.v * s, d.r) { g.raw(I.crackD, -z * .5, -z * .16, z, z * .32) } }
                    DecalKind.GASH -> { g.alpha = k * .95; c.save(); c.translate(x0.toFloat(), y0.toFloat()); c.scale(s.toFloat(), s.toFloat()); g.path(d.shape!!, 0x060404); c.restore() }
                }
            }
            g.alpha = 1.0
            c.drawBitmap(bmp, null, rf, maskIn)
            c.restoreToCount(n)
        }
        var layer = -1
        for (l in lights) {
            if (l.i < .02) continue
            val (u, v) = b.inv(l.x, l.y); val r = l.r / s
            if (u < -r || u > 1 + r || v < -r || v > 1 + r) continue
            if (layer < 0) layer = c.saveLayer(rf, lightLayer)
            g.plus = true; var i = l.i
            while (i > .02) { g.alpha = clamp(i); g.raw(glow(l.c), x0 + (u - r) * s, y0 + (v - r) * s, 2 * r * s, 2 * r * s); i -= 1 }
            g.plus = false; g.alpha = 1.0
        }
        if (layer >= 0) { c.drawBitmap(bmp, null, rf, mulPaint); c.restoreToCount(layer) }
        // Žhavé stopy jen na zdivu: vrstva s maskou stavby, přičtená celá
        val hotLayer = if (b.decals.any { it.t < it.cool }) c.saveLayer(rf, lightLayer) else -1
        g.plus = true
        for (d in b.decals) {
            val h = clamp(1 - d.t / d.cool); if (h <= 0) continue
            when (d.k) {
                DecalKind.GASH -> { c.save(); c.translate(x0.toFloat(), y0.toFloat()); c.scale(s.toFloat(), s.toFloat()); g.alpha = .35 * h; g.path(d.shape!!, if (d.blood) 0xC80A08 else 0xFF6A1E); g.alpha = .9 * h; g.path(d.thin!!, if (d.blood) 0xFF3226 else if (h > .6) 0xFFE6B4 else 0xFF8C32); c.restore() }
                DecalKind.CRACK -> { val z = d.s * s; g.alpha = h; g.at(x0 + d.u * s, y0 + d.v * s, d.r) { g.raw(I.trhlina, -z * .5, -z * .16, z, z * .32) } }
                DecalKind.SCORCH -> { val z = d.s * s * .8; g.alpha = h * .55 * (.75 + .25 * sin(T * 11 + d.u * 40)); g.at(x0 + d.u * s, y0 + d.v * s, d.r) { g.raw(ember, -z / 2, -z / 2, z, z) } }
            }
        }
        g.plus = false; g.alpha = 1.0
        if (hotLayer >= 0) { c.drawBitmap(bmp, null, rf, maskIn); c.restoreToCount(hotLayer) }
        c.restore(); c.restore()
        for (a in b.stuck) {
            val (x, y) = b.P(a.u, a.v); val wob = sin(a.t * 48) * exp(-a.t * 9) * .16; val fl = max(0.0, a.fall)
            g.alpha = clamp((a.life - a.t) / .5)
            g.at(x + sx, y + fl, a.r + wob + fl * .006) { g.part(I.sip, 0.0, 0.0, .6, 1.0, -a.len * .54, -a.len * .055, a.len * .564, a.len * .11) }
            g.alpha = 1.0
        }
    }
    private val sootA by lazy { I.smoke[0].tint(0x0B0706) }
    private val sootB by lazy { I.smoke[2].tint(0x0B0706) }
    private val ember by lazy { I.swirl[3].tint(0xFF6A20) }
    val slime by lazy { I.smoke[0].tint(0x3F8A1C) }
    /** Rozstřik slizu: tvar krve přebarvený na zelenou. */
    val goo by lazy { Array(4) { I.blood[it].matrix(.75f, 0f, 0f, 0f, 0f, 1.45f, 0f, 0f, 0f, 0f, .25f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f) } }

    /** Vrstva nad stavbami. */
    fun drawFront(c: Canvas) {
        if (art == null) return
        g.c = c; g.alpha = 1.0; g.plus = false
        c.save(); c.translate((shakeX * scale).toFloat(), (shakeY * scale).toFloat()); c.scale(scale, scale)
        for (b in all) drawBuilding(c, b)
        for (a in ground) { g.alpha = clamp((a.life - a.t) / .5); g.at(a.x, a.y, a.r + sin(a.t * 48) * exp(-a.t * 9) * .2) { g.raw(I.sip, -a.len * .9, -a.len * .055, a.len * .94, a.len * .11) }; g.alpha = 1.0 }
        for (t in tiles) if (t != null) {
            if (t.crack > .03) { g.alpha = clamp(t.crack); g.raw(I.crackD, t.x - t.w * .15, t.y + t.h * .1, t.w * 1.3, t.h * .8); g.add { g.alpha = clamp(t.gl); g.raw(I.trhlina, t.x - t.w * .15, t.y + t.h * .1, t.w * 1.3, t.h * .8) } }
            if (t.gl > .02) g.add { g.alpha = clamp(t.gl) * .6; g.raw(glow(t.gc), t.x - t.w * .5, t.y - t.h * .5, t.w * 2, t.h * 2) }
            g.alpha = 1.0
        }
        for (s in stones) { g.alpha = clamp((s.life - s.t) * 2); val z = s.s * 1.7; g.at(s.x, s.y, s.a) { g.raw(s.im, -z / 2, -z / 2, z, z) } }
        g.alpha = 1.0
        for (k in custom) if (k.back) { cur = k.run; k.draw(g); g.alpha = 1.0; g.plus = false }
        drawParts(parts)
        for (k in custom) if (!k.back) { cur = k.run; k.draw(g); g.alpha = 1.0; g.plus = false }
        cur = root
        g.add { for (b in beams) { val k = b.t / b.life; val a = sin(min(1.0, k * 1.15 + .12) * PI); val l = b.len * eo(min(1.0, k * 3)); g.at(b.x, b.y, b.a) { g.alpha = clamp(a * .8); g.raw(I.beam, -6.0, -b.w * 1.3, l, b.w * 2.6); g.alpha = clamp(a * .7); g.raw(I.beam, -6.0, -b.w * .45, l * .8, b.w * .9) } } }
        drawParts(fronts)
        g.plus = true
        for (s in sparks) { val k = s.t / s.life; val v = hypot(s.vx, s.vy); val l = min(.03 * v, 26.0) + 1; val ux = s.vx / (v + .001); val uy = s.vy / (v + .001); g.alpha = clamp((1 - k) * 1.6) * .9; g.line(s.x, s.y, s.x - ux * l, s.y - uy * l, s.c, s.w * (1 - .5 * k)) }
        if (flash > .01 && !GameSettings.reduceMotion) { g.alpha = clamp(flash); g.rect(-60, -60, W + 120, H + 120, flashC) }
        g.plus = false; g.alpha = 1.0
        c.restore()
    }
}
