package com.example.termiti

import android.graphics.Bitmap
import android.graphics.Canvas
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Field
import kotlin.math.abs

/** Projede každý efekt na všechny cíle: nesmí spadnout, musí skončit a uvolnit podržené životy. */
class BattleFxTest {
    private val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
    private fun <X> raw(c: Class<X>): X = c.cast(unsafe.javaClass.getMethod("allocateInstance", Class::class.java).invoke(unsafe, c))!!
    private fun put(o: Any, f: Field, v: Any) {
        val off = unsafe.javaClass.getMethod("objectFieldOffset", Field::class.java).invoke(unsafe, f)
        unsafe.javaClass.getMethod("putObject", Any::class.java, Long::class.java, Any::class.java).invoke(unsafe, o, off, v)
    }
    private class Img(b: Bitmap) : Spr(b) { override val w get() = 200.0; override val h get() = 160.0 }
    private val bmp = raw(Bitmap::class.java)
    private fun art(): FxArt {
        val a = raw(FxArt::class.java)
        for (f in FxArt::class.java.declaredFields) {
            if (java.lang.reflect.Modifier.isStatic(f.modifiers)) continue
            f.isAccessible = true
            when (f.type) {
                Spr::class.java            -> put(a, f, Img(bmp))
                Array<Spr>::class.java     -> put(a, f, Array<Spr>(4) { Img(bmp) })
                Bitmap::class.java         -> put(a, f, bmp)
                FxFrames::class.java       -> put(a, f, FxFrames(null, "", 1))
                HashMap::class.java        -> put(a, f, HashMap<Int, Spr>())
            }
        }
        return a
    }
    private fun castle(): CastleFx {
        val c = raw(CastleFx::class.java)
        fun set(n: String, v: Any) = put(c, CastleFx::class.java.getDeclaredField(n), v)
        set("spec", damageSpec(R.drawable.castle_player)!!)
        set("art", StageArt(emptyList(), List(5) { IntArray(10000) { -1 } }, emptyList(), List(5) { bmp }, raw(Seat::class.java)))
        c.side = 440f; c.vis = 1f; c.stage = 0
        return c
    }
    internal fun engine() = BattleFx().apply {
        art = art(); scale = 1.4f
        listOf(pc to 60f, pw to 520f, ew to 1500f, ec to 1700f).forEach { (b, x) -> b.fx = castle(); b.left = x; b.width = if (b.wall) 170f else 446f }
    }

    @Test fun everyEffectEndsAndReleases() {
        val c = Canvas(); val bad = ArrayList<String>()
        // + efekty zahození a Válečné rady (podle volby), které v CARD_FX nejsou
        val all = FX_CARD_IDS.map { it to fxOf(it)!! } + DISCARD_FX.map { "zahození ${it.key}" to it.value } + WAR_COUNCIL_FX.mapIndexed { i, f -> "164/$i" to f } +
            ("kletba z brány" to CardFx(FxAim.HP) { gateCurse() })
        for ((id, cf) in all) for (d in listOf(1, -1)) for (wall in listOf(false, true)) {
            val e = engine(); val tag = "$id d=$d wall=$wall"
            e.dir = d; e.target = if (d > 0) { if (wall) e.ew else e.ec } else { if (wall) e.pw else e.pc }
            var f = 0.0; var t = 0.0
            e.onHit = { if (it > f) f = it }
            cf.run(e)
            while (e.acting && t < 8) { e.step(1 / 60.0); e.drawBack(c); e.drawFront(c); t += 1 / 60.0 }
            if (t >= (if (id == "L01") 7.8 else 4.5))   // server zastaví čas nejvýš na 8 s bad += "$tag trvá $t"
            if (cf.aim != FxAim.NONE && abs(f - 1) > 1e-6) bad += "$tag zásah $f"
            while (e.busy && t < 20) { e.step(1 / 60.0); e.drawFront(c); t += 1 / 60.0 }
            if (t >= 14) bad += "$tag nedohasl"
        }
        assertTrue(bad.joinToString("; "), bad.isEmpty())
    }

    /** Zásah do hradby i hradu: první střely jdou na hradbu, zbytek na hrad, a zásah skončí celý. */
    @Test fun shotsSplitBetweenWallAndCastle() {
        for (id in listOf("008", "021", "023", "079", "C06")) {
            val e = engine(); val run = FxRun(e.ec, 1); var f = 0.0; var t = 0.0
            run.lossWall = 4; run.lossCastle = 8; run.wallB = e.ew; run.castleB = e.ec; run.onHit = { if (it > f) f = it }
            val marks = HashSet<Boolean>()
            e.start(run) { fxOf(id)!!.run(this) }
            while (e.acting && t < 8) { e.step(1 / 60.0); t += 1 / 60.0; for (b in listOf(e.ew, e.ec)) if (b.shake > 2) marks.add(b.wall) }
            assertTrue("$id podíl ${run.share}", run.share > 0.0 && run.share < 1.0)
            assertTrue("$id zásah $f", abs(f - 1) < 1e-6)
            assertTrue("$id cíle $marks", marks.size == 2)
        }
        val e = engine(); val r = FxRun(e.ec, 1); r.lossWall = 4; r.lossCastle = 8; r.wallB = e.ew; r.castleB = e.ec
        e.start(r) { assertTrue((0 until 3).map { shot(it, 3).wall } == listOf(true, false, false)) }
    }

    @Test fun abortLeavesNothingActing() {
        for (id in FX_CARD_IDS) { val e = engine(); fxOf(id)!!.run(e); repeat(30) { e.step(1 / 60.0) }; e.abort(); assertTrue(id, !e.acting) }
    }

    /** Každý efekt má načasovaný zvuk; předstih se vejde do náběhu a zvuk nezačne až po konci. */
    @Test fun everyEffectHasSoundCue() {
        assertTrue((FX_CARD_IDS - CARD_CUES.keys).toString(), CARD_CUES.keys == FX_CARD_IDS)
        for ((id, c) in CARD_CUES) assertTrue(id, c.start > -.31 && c.start < 2.0)
    }

    /** Okamžik prvního zásahu každého efektu (podklad pro CARD_CUES). */
    @Test fun printFirstHits() {
        for (id in FX_CARD_IDS) {
            val e = engine(); var t = 0.0; val hits = ArrayList<String>()
            e.dir = 1; e.target = e.ec; e.onHit = { if (hits.size < 6) hits += "%.2f".format(t) }
            fxOf(id)!!.run(e)
            while (e.acting && t < 5) { t += 1 / 60.0; e.step(1 / 60.0) }
            println("FXHIT $id ${hits.distinct()}")
        }
    }

    /** Okamžik dopadu tiků aur (první zásah nebo otřes cíle) – podklad pro AURA_HIT_MS (vibrace). */
    @Test fun printAuraTickHits() {
        val ticks: List<Pair<String, BattleFx.() -> Unit>> = listOf("CAMP" to { campTick() }, "PLAGUE" to { plagueTick() }, "LEECH" to { leechTick() },
            "PRICE" to { priceTick() }, "BLEED" to { bleedTick() }, "SINKHOLE" to { sinkholeTick() }, "LEGION" to { legionTick() }, "CRIPPLE" to { crippleTick() },
            "WATCH" to { watchTick(false, 3) {} }, "MASONS" to { masonsTick() }, "BONFIRE" to { bonfireTick() }, "ALTAR" to { altarTick() }, "SHRINE" to { shrineTick() })
        for ((k, f) in ticks) {
            val e = engine(); var t = 0.0; var hit = -1.0; var shake = -1.0
            e.dir = 1; e.target = e.ec; e.onHit = { if (hit < 0) hit = t }
            e.f()
            while (e.acting && t < 5) { t += 1 / 60.0; e.step(1 / 60.0); if (shake < 0 && listOf(e.ec, e.ew, e.pc, e.pw).any { it.shake > 2 }) shake = t }
            println("AURAHIT %s zásah %.2f otřes %.2f konec %.2f".format(k, hit, shake, t))
        }
    }

    /** Stavby: okamžik dopadu (otřes obrazovky / mé stavby, vibrace BattleFxHost.buildImpact) a ukázání přírůstku (onHeal). */
    @Test fun printBuildImpacts() {
        for (id in FX_CARD_IDS) { val cf = fxOf(id)!!; if (!cf.build) continue
            val e = engine(); var t = 0.0; var jolt = -1.0; var heal = -1.0; var last = 0.0
            e.dir = 1; e.target = e.ec; e.onHeal = { if (heal < 0) heal = t }
            cf.run(e)
            while (e.acting && t < 5) { t += 1 / 60.0; e.step(1 / 60.0); val j = maxOf(e.shake, e.pc.shake, e.pw.shake); if (jolt < 0 && t > BUILD_JOLT_SKIP && j > last + 2.0) jolt = t; last = j }
            println("BUILDHIT %s dopad %.2f přírůstek %.2f".format(id, jolt, heal))
        }
    }
}
