package com.example.termiti

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Náhled animací karet bez hraní zápasu: vykreslí efekty krok po kroku (1/60 s) do mřížky snímků.
 * Spouští se ručně, viz tools/fx_nahled.sh; argumenty ids=184,175 [step=0.2] [wall=1] [dir=-1].
 */
@RunWith(AndroidJUnit4::class)
class FxPreview {
    @Test fun render() {
        val args = InstrumentationRegistry.getArguments(); val ids = args.getString("ids")?.split(',') ?: return
        val step = args.getString("step")?.toDouble() ?: .2; val wall = args.getString("wall") == "1"; val dir = args.getString("dir")?.toInt() ?: 1
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext; val res = ctx.resources
        val out = File(ctx.getExternalFilesDir(null), "fx").apply { mkdirs() }
        val art = FxArt.load(res); val k = .6f; val w = 1000; val h = 450
        val bg = BitmapFactory.decodeResource(res, R.drawable.castle_background_swamp, BitmapFactory.Options().apply { inScaled = false })
        val stC = loadStages(res, damageSpec(R.drawable.castle_player)!!, R.drawable.castle_background_swamp)
        val wspec = damageSpec(R.drawable.wall_player2)!!; val stW = loadStages(res, wspec, R.drawable.castle_background_swamp)
        for (id in ids) {
            val e = BattleFx(); e.art = art; e.scale = k; e.W = w / k.toDouble(); e.H = h / k.toDouble(); e.GY = 505.0
            fun place(b: Bld, cx: Double, wl: Boolean) {
                b.fx = CastleFx(if (wl) wspec else damageSpec(R.drawable.castle_player)!!, if (wl) stW else stC, Color.White).also { it.stage = 0; it.vis = 1f; it.side = (if (wl) 170f else 335f) * k }
                b.width = 319 * k; b.left = (cx * k).toFloat() - b.width / 2
            }
            place(e.pc, 200.0, false); place(e.pw, 415.0, true); place(e.ew, 1255.0, true); place(e.ec, 1470.0, false)
            for (i in 0..7) e.tiles[i] = FxTile((if (i < 4) 220.0 else 1090.0) + (i % 4) * 96, 18.0, 90.0, 120.0)
            e.slot = V(e.W / 2, 305.0); e.deckSrc = { mine -> V(e.W * (if (mine) .33 else .67), e.H * .28) }
            e.hexRects = List(5) { i -> RectF((e.W / 2 - 230 + i * 92).toFloat(), 540f, (e.W / 2 - 150 + i * 92).toFloat(), 660f) }
            val tired = id.removePrefix("unava").toIntOrNull().takeIf { id.startsWith("unava") }   // unava2, unava14 = zásah Únavy
            val cf = fxOf(if (tired != null) "003" else id.removeSuffix("t")) ?: continue
            val run = FxRun(if (cf.aim == FxAim.WALL || wall) (if (dir > 0) e.ew else e.pw) else if (dir > 0) e.ec else e.pc, dir); run.bonus = args.getString("bonus") != "0"; run.conv = args.getString("conv")?.split('.')?.map { it.toInt() }?.toIntArray() ?: intArrayOf(2, 0, 12)
            val hits = StringBuilder(); var t = 0.0; run.onHit = { hits.append(" %.2f:%.2f".format(t, it)) }; run.onHeal = { hits.append(" heal%.2f".format(t)) }
            e.start(run) { if (tired != null) fatigueSword(e.W / 2, 305.0, tired, false) else if (id == "161t") forgeTick() else if (id == "172t") quarryTick() else if (id == "C49t") moonTick() else cf.run(this) }   // 161t / 172t / C49t = tik Kovárny, Kamenické huti a Krvavého měsíce
            val shots = ArrayList<Bitmap>(); val times = ArrayList<Double>(); var next = .0; var end = -1.0; val cost = ArrayList<Long>()
            Thread.sleep(700)                                                          // snímky postavy se načítají na pozadí
            val dst = Paint(Paint.FILTER_BITMAP_FLAG)
            while (t < 9 && (e.acting || t < end + .4 || end < 0)) {
                if (!e.acting && end < 0) end = t
                if (t >= next) {
                    next += step
                    val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = Canvas(b)
                    c.drawBitmap(bg, null, RectF(0f, -40f, w.toFloat(), h + 60f), dst); e.drawBack(c)
                    for (q in e.all) { val z = q.s * k; val x = (q.cx * k).toFloat(); val y = ((e.GY - q.gv * q.s) * k).toFloat()
                        c.save(); c.translate(x, y); if (q.flip) c.scale(-1f, 1f); c.drawBitmap(q.fx!!.art.bmps[0], null, RectF((-z / 2).toFloat(), 0f, (z / 2).toFloat(), z.toFloat()), dst); c.restore() }
                    val n0 = System.nanoTime(); e.drawFront(c); cost.add((System.nanoTime() - n0) / 1000000)
                    shots.add(b); times.add(t)
                }
                e.step(1 / 60.0); t += 1 / 60.0
            }
            // crop=1: jen levá půlka bojiště v plné velikosti (detail)
            if (args.getString("crop") == "1") for (i in shots.indices) shots[i] = Bitmap.createBitmap(shots[i], if (dir > 0) 0 else w / 2, 0, w / 2, h)
            val big = args.getString("crop") == "1"; val cols = 4; val s = if (big) 1f else .5f; val sw = (w * s).toInt() / (if (big) 2 else 1); val sh = (h * s).toInt()
            val sheet = Bitmap.createBitmap(cols * sw, (shots.size + cols - 1) / cols * sh, Bitmap.Config.ARGB_8888); val c = Canvas(sheet)
            val p = Paint().apply { color = -256; textSize = 15f }
            shots.forEachIndexed { i, b -> val x = i % cols * sw; val y = i / cols * sh; c.drawBitmap(b, null, RectF(x.toFloat(), y.toFloat(), (x + sw).toFloat(), (y + sh).toFloat()), dst); c.drawText("%.2f".format(times[i]), x + 5f, y + 16f, p) }
            File(out, "$id.jpg").outputStream().use { sheet.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            android.util.Log.i("FXPREVIEW", "$id konec %.2f zásahy$hits kresleni max ${cost.maxOrNull()} ms".format(end))
        }
    }
}
