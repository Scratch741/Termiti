package com.example.termiti

import android.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects10.kt – Temný mág (L01), nejmocnější karta a nejdelší animace hry.
// Snímky vznikly z artu karty (tools/fx_mag.py).
// ============================================================

private const val VOID = 0x8A3CFF
private const val EMBER = 0xFF7A1E

/**
 * Temný mág: obloha zčerná do fialova a roztočí se vír, před hradem se otevře trhlina a z ní se zhmotní mág.
 * Rozpaží, z temnoty vytáhne obsidiánové střepy a pak střídavě oběma rukama pálí obsidián, oheň a temnou
 * energii – čím dál rychleji. Zbylé střepy stáhne nad hlavu do koule, vypustí ji jako paprsek, ukradne suroviny
 * a zmizí zpátky v trhlině.
 */
internal fun BattleFx.darkmage() {
    val b = target; val s0 = src(); val d = dir; val k = .48
    val x = b.cx - d * (b.s * .5 + 190); val my = GY - 212                      // osa mága a střed kruhu za ním
    val IN = .25; val SPREAD = 1.0; val CALL = 1.4
    val shots = doubleArrayOf(1.95, 2.28, 2.57, 2.82, 3.04, 3.23, 3.40, 3.56)
    val CHARGE = 3.82; val FIRE = 4.42; val FEND = 5.42; val OUT = 5.9; val E = 6.5
    var t = 0.0; var fired = 0; var tick = 0; var boomed = false
    I.mag.open(); dimTo = .35; cur.voidX = x; voidTo = 1.0
    val fig = FxFigure(I.mag, k)
    // Snímky póz (vypisuje tools/fx_mag.py): 0 zkřížené ruce, 3 rozpažení, 8 vzývání, 11 výpad jednou rukou, 14 druhou, 17 vzývání, 20 úder, 23 rozpažení
    val kl = ArrayList<Double>().apply {
        fun k(a: Double, f: Double) { add(a); add(f) }
        k(SPREAD, 0.0); k(SPREAD + .2, 3.0); k(CALL, 3.0); k(CALL + .3, 8.0); k(shots[0] - .13, 8.0)
        for ((i, s) in shots.withIndex()) { val f = if (i % 2 == 0) 11.0 else 14.0; k(s - .02, f); if (i < shots.size - 1) k(shots[i + 1] - .15, f) }
        k(shots.last() + .1, 14.0); k(CHARGE, 17.0); k(FIRE - .12, 17.0); k(FIRE, 20.0); k(FEND, 20.0); k(FEND + .22, 23.0); k(FEND + .22, 3.0); k(OUT - .05, 3.0); k(OUT + .15, 0.0)
    }
    val keys = kl.toDoubleArray()
    val l = light(x, my, 620, 0, VOID); val lh = light(x, my, 360, 0, EMBER)
    /** Místo na obrázku mága (souřadnice plátna nástroje) → bojiště. */
    fun bob() = 7 * sin(t * 2.2)
    fun pt(cx: Double, cy: Double) = V(x + d * (cx - 380) * k, GY - 8 + (cy - 880) * k + bob())
    val (tu, tv) = b.surf(.42, .58, .4, .55); val (tx, ty) = b.P(tu, tv)
    // ── Obsidiánové střepy na oběžné dráze ──
    val N = 10; val gone = BooleanArray(N)
    fun orbit(i: Int): DoubleArray {                                            // x, y, hloubka, velikost
        val born = clamp((t - CALL - i * .045) / .4); val pull = clamp((t - CHARGE - .05) / .45).pow(1.6); val up = pt(400.0, 40.0)
        val a = i / N.toDouble() * FX_TAU + t * (1.5 + 2.5 * pull); val r = 205 * eo(born) * (1 - pull)
        val ox = x + cos(a) * r; val oy = my + 20 + sin(a) * r * .26 + (1 - eo(born)) * 260 + 8 * sin(t * 3 + i * 1.7)
        return doubleArrayOf(lerp(ox, up.x, pull), lerp(oy, up.y, pull), sin(a), born * (1 - .6 * pull))
    }
    fun shards(g: G, front: Boolean) {
        if (t < CALL || t > FIRE) return
        for (i in 0 until N) {
            if (gone[i]) continue
            val o = orbit(i); if ((o[2] > 0) != front || o[3] <= .01) continue
            val w = 27.0 * (.82 + .24 * o[2]) * o[3]; val h = w * I.obsidian.h / I.obsidian.w
            g.add { g.alpha = .5 * o[3]; g.blit(glow(if (i % 2 == 0) VOID else EMBER), o[0], o[1], h * 1.7) }
            g.alpha = clamp(o[3] * 2); g.at(o[0], o[1], .16 * sin(t * 2 + i)) { g.img(I.obsidian, -w / 2, -h / 2, w, h) }
        }
    }
    // ── Střela: 0 = obsidián, 1 = oheň, 2 = temná energie ──
    fun shot(kind: Int, from: V, n: Int, last: Double) {
        val (u, v) = b.surf(.24, .76, .18, .75); val (x1, y1) = b.P(u, v); var a = 0.0; val F = if (kind == 0) .17 else .2; val arc = rnd(-46, 20)
        val an = atan2(y1 - from.y, x1 - from.x); val col = if (kind == 1) EMBER else VOID; val li = light(from.x, from.y, 260, .9, col)
        cust({ g ->
            val e = clamp(a / F); val px = lerp(from.x, x1, e); val py = lerp(from.y, y1, e) + arc * sin(e * PI)
            if (kind == 0) {
                val w = 34.0; val h = w * I.obsidian.h / I.obsidian.w
                g.at(px, py, an) { g.add { g.alpha = .85; g.img(glow(VOID), -210.0, -26.0, 240.0, 52.0); g.alpha = .7; g.img(glow(EMBER), -130.0, -11.0, 150.0, 22.0) }; g.rot(-PI / 2); g.alpha = 1.0; g.img(I.obsidian, -w / 2, -h * .6, w, h) }
            } else {
                val set = if (kind == 1) I.fire else I.voidFire; val sw = if (kind == 1) I.swirl else I.voidSwirl
                g.add { g.alpha = .7; g.blit(glow(col), px, py, 170) }
                if (kind == 2) { g.alpha = .9; g.blit(I.dark[1], px, py, 92, 92, T * 5); g.alpha = 1.0 }
                g.blit(sw[n % 4], px, py, 82, 82, T * 14); g.add { g.alpha = .95; g.blit(set[n % 4], px, py, 62, 62, -T * 11) }
            }
        }) { dt ->
            a += dt; val e = clamp(a / F); val px = lerp(from.x, x1, e); val py = lerp(from.y, y1, e) + arc * sin(e * PI); li.x = px; li.y = py
            if (kind == 0) { if (R() < dt * 60) spark(px, py, -d * rnd(40, 200), rnd(-60, 60), 0xB478FF, .3, 0) }
            else spr(pick(if (kind == 1) I.fire else I.voidFire), px + rnd(-10, 10), py + rnd(-10, 10), rnd(48, 70), 10, rnd(.22, .36), add = R() < .5, vr = rnd(-4, 4))
            if (e < 1) true else {
                li.dead = true; stop = max(stop, .02); shake = max(shake, 9.0); b.shake = 10.0
                light(x1, y1, 320, 1.1, col, 5); crack(b, u, v, if (b.wall) .6 else .34, 3.2)
                when (kind) {
                    0 -> { snd(FxSnd.KRYSTAL, .9); snd(FxSnd.KAMEN, .5); repeat(7) { stone(x1, y1, -d * rnd(-80, 260), rnd(-340, -20), rnd(3, 9), 0x2A2030) } }
                    1 -> { snd(FxSnd.OHEN, .9); explosion(x1, y1, .42); scorch(b, x1, y1, .26); repeat(4) { flame(x1 + rnd(-30, 30), y1 + rnd(-10, 30), rnd(60, 100)) } }
                    else -> { snd(FxSnd.BLESK, .7); repeat(3) { val q = rnd(0, FX_TAU); bolt(x1, y1, x1 + cos(q) * rnd(70, 130), y1 + sin(q) * rnd(60, 110), 46.0) }
                        repeat(6) { spr(pick(I.voidFire), x1 + rnd(-24, 24), y1 + rnd(-24, 24), rnd(70, 110), rnd(130, 180), rnd(.35, .6), rnd(-60, 60), rnd(-90, 10), add = R() < .6, vr = rnd(-3, 3)) } }
                }
                repeat(16) { val q = rnd(0, FX_TAU); val z = rnd(80, 430); spark(x1, y1, cos(q) * z - d * 90, sin(q) * z - 70, pickC(if (kind == 1) 0xFFB45A else 0xB478FF, col)) }
                onHit(last); false
            }
        }
    }
    snd(FxSnd.TEMNY); at(IN) { snd(FxSnd.HROM, .5) }; at(SPREAD) { snd(FxSnd.KOUZLO, .7) }; at(CALL) { snd(FxSnd.KAMEN, .7); snd(FxSnd.TEMNY, .8) }; at(CHARGE - .05) { snd(FxSnd.VICHR, .9) }
    // ── Trhlina, kruh s runami, zadní střepy ──
    val dia = Path().apply { moveTo(0f, -13f); lineTo(7f, 0f); lineTo(0f, 13f); lineTo(-7f, 0f); close() }
    val tri = Path().apply { for (q in 0..1) for (i in 0..3) { val a = i / 3.0 * FX_TAU + q * PI; val px = (cos(a) * 132).toFloat(); val py = (sin(a) * 132).toFloat(); if (i == 0) moveTo(px, py) else lineTo(px, py) } }
    fun rift() = max(eo(clamp(t / .3)) * clamp((1.25 - t) / .4), eo(clamp((t - OUT + .15) / .25)) * clamp((E - t) / .28))
    cust({ g ->
        val r = rift()
        if (r > 0) {
            g.alpha = clamp(r * 1.2); g.blit(I.dark[0], x, my, 300 * r, 500 * r, .2 * sin(t * 3)); g.blit(I.violetSmoke[1], x, my, 350 * r, 550 * r, -.2 * sin(t * 2.4))
            g.add { g.alpha = .5 * r; g.blit(glow(0x5A1EC8), x, my, 380 * r, 620 * r); g.alpha = .9 * r; g.blit(I.voidSwirl[2], x, my, 290 * r, 460 * r, t * 5); g.blit(I.voidSwirl[1], x, my, 170 * r, 420 * r, -t * 7); g.alpha = .8 * r; g.blit(glow(0xA05AFF), x, my, 46 * r, 470 * r) }
        }
        val c = eo(clamp((t - SPREAD) / .5)) * clamp((OUT + .1 - t) / .3); val hot = if (t in CHARGE..FEND) 1.35 else 1.0
        if (c > 0) g.add {
            g.alpha = .22 * c * hot; g.blit(glow(0x5A1EC8), x, my, 560 * c)
            g.alpha = clamp(.8 * c * hot); g.arc(x, my, 196 * c, 0.0, FX_TAU, 0xFF7A1E, 5.0); g.arc(x, my, 162 * c, 0.0, FX_TAU, 0xFF7A1E, 2.5); g.arc(x, my, 132 * c, 0.0, FX_TAU, 0x9650FF, 2.0)
            for (i in 0 until 16) { val a = i / 16.0 * FX_TAU + t * .5; g.at(x + cos(a) * 179 * c, my + sin(a) * 179 * c, a + PI / 2) { g.path(dia, if (i % 4 == 0) 0xD2AAFF else 0xFFBE6E) } }
            g.at(x, my, -t * .7, sx = c, sy = c) { g.alpha = .6 * c; g.path(tri, 0xFFA046, 2.5) }
        }
        shards(g, false)
    }, back = true) { t < E }
    // ── Mág, koule, paprsek ──
    cust({ g ->
        val inn = eo(clamp((t - IN) / .55)); val out = clamp((t - OUT) / .38); val a = clamp((t - IN) / .3) * clamp((1 - out) * 1.6)
        if (a > 0) {
            val sx = lerp(.12, 1.0, inn) * (1 - .92 * out * out); val sy = lerp(1.25, 1.0, inn) * (1 + .25 * out)
            val rec = if (fired > 0) clamp(1 - (t - shots[fired - 1]) / .14) else 0.0; val push = if (t in FIRE..FEND) 1.0 else 0.0
            g.at(x - d * (9 * rec + 14 * push * (1 + .3 * sin(t * 50))), GY - 8 + bob(), .02 * sin(t * 1.6) * d, d < 0, sx, sy) {
                val f = frameAt(t, keys); val wind = .3 + push
                fun body(al: Double) = fig.draw(g, f, al) { px, py, v, o -> val low = (1 - v).pow(1.6); o[0] = px + low * (15 * sin(t * 3.4 - v * 7) - 26 * wind * low); o[1] = py + low * 7 * sin(t * 2.6 + px * .02) }
                // fialová aura kolem černého roucha, aby ve tmě nezaniklo
                g.add { g.alpha = .26 * a; g.blit(glow(0x6A28E0), 0, -205, 300, 500) }
                body(a); g.add { body(a * (.22 + .1 * sin(T * 8) + .3 * push)) }
            }
        }
        shards(g, true)
        if (t > CHARGE && t < FIRE + .06) {                                      // koule temné energie nad hlavou
            val p = pt(400.0, 40.0); val z = eo(clamp((t - CHARGE) / (FIRE - CHARGE - .1))) * (1 + .07 * sin(T * 47)); val r = 116 * z
            g.add { g.alpha = .9 * z; g.blit(glow(VOID), p.x, p.y, r * 3.6); g.alpha = .6 * z; g.blit(glow(EMBER), p.x, p.y, r * 2) }
            g.alpha = 1.0; g.blit(I.dark[2], p.x, p.y, r * 1.5, r * 1.5, T * 4); g.blit(I.voidSwirl[0], p.x, p.y, r * 1.35, r * 1.35, T * 9); g.blit(I.swirl[1], p.x, p.y, r * .9, r * .9, -T * 12)
            g.add { g.alpha = .9; g.blit(glow(0xFFE6FF), p.x, p.y, r * .7) }
        }
        val q = clamp((t - FIRE) / .1) * clamp((FEND + .12 - t) / .16)
        if (q > 0) {                                                           // paprsek
            val h = pt(690.0, 262.0); val len = hypot(tx - h.x, ty - h.y) * clamp((t - FIRE) / .09); val w = (74 + 9 * sin(T * 53) + 6 * sin(T * 31)) * q
            g.at(h.x, h.y, atan2(ty - h.y, tx - h.x)) {
                g.add { g.alpha = .85 * q; g.img(glow(VOID), -90.0, -w * 2.1, len + 200, w * 4.2) }
                g.alpha = .92 * q; g.img(glow(0x14041F), -40.0, -w * .85, len + 90, w * 1.7); g.alpha = 1.0
                for (i in 0 until 12) { val e = (i / 12.0 + t * 2.6) % 1.0; val z = w * (1.15 + .35 * sin(i * 2.4)); g.alpha = q * clamp(e * 8) * clamp((1 - e) * 8)
                    g.blit(if (i % 3 == 0) I.fire[i % 4] else I.voidFire[i % 4], e * len, w * .34 * sin(e * 13 - t * 22 + i % 2 * PI), z, z, t * 9 + i) }
                g.add {
                    g.alpha = .9 * q; g.img(glow(EMBER), -40.0, -w * .42, len + 80, w * .84); g.alpha = q; g.img(glow(0xFFF0FF), -30.0, -w * .16, len + 60, w * .32)
                    g.alpha = .8 * q; g.img(I.bolt[(T * 24).toInt() % 4], 0.0, -w * 1.3, len, w * 2.6)
                }
            }
            g.add { g.alpha = q; g.blit(glow(0xFFDCFF), h.x, h.y, 120); g.alpha = .9 * q; g.blit(I.voidSwirl[3], h.x, h.y, 150, 150, T * 15); g.alpha = .8 * q; g.blit(glow(VOID), tx, ty, 420); g.blit(I.voidFire[(T * 18).toInt() % 4], tx, ty, 230, 230, T * 7) }
            g.alpha = 1.0
        }
    }) { dt ->
        t += dt; val near = clamp((t - IN) / .5) * clamp((E - .2 - t) / .4)
        l.i = .55 * near * rnd(.85, 1.0) + (if (t in FIRE..FEND) .5 else 0.0)
        // zjevení a zmizení: temnota se do trhliny stahuje
        if (t < .95 || t in OUT..E - .25) { shake = max(shake, 4.0); repeat(2) { val a = rnd(0, FX_TAU); val r = rnd(170, 330); spark(x + cos(a) * r, my + sin(a) * r, -cos(a) * r * 2.6, -sin(a) * r * 2.6, pickC(0xB478FF, 0x8A3CFF, 0xFF9640), .36, 0, 2.2, 0) }
            if (R() < dt * 26) smoke(x + rnd(-70, 70), my + rnd(-190, 230), rnd(-60, 60), rnd(-70, 20), 70, rnd(170, 250), rnd(.7, 1.2), .75, I.violetSmoke) }
        if (t in .9..OUT) {
            if (R() < dt * 16) smoke(x + rnd(-90, 90), GY - rnd(0, 40), rnd(-60, 60), rnd(-34, 4), 60, rnd(130, 200), rnd(.9, 1.5), .6, if (R() < .5) I.dark else I.violetSmoke)
            if (R() < dt * 22) spark(x + rnd(-190, 190), GY - rnd(0, 420), rnd(-20, 20), rnd(-120, -40), pickC(0xB478FF, 0xFF9640), rnd(.6, 1.1), -40, rnd(1.2, 2.4))
        }
        if (t in CALL..CALL + .6 && R() < dt * 30) stone(x + rnd(-190, 190), GY, rnd(-50, 50), rnd(-380, -160), rnd(3, 8), 0x2A2030)
        if (t in CALL..CALL + .5) shake = max(shake, 5.0)
        // blesky na obloze
        if (t in 1.0..FEND && R() < dt * 2.6) { val a = x + rnd(-420, 420); bolt(a, my - rnd(180, 260), a + rnd(-150, 150), my - rnd(-60, 60), rnd(40, 70), .2); flash = max(flash, .05); flashC = 0x8A5AFF }
        while (fired < shots.size && t >= shots[fired]) {
            val n = fired++; val h = if (n % 2 == 0) pt(645.0, 225.0) else pt(645.0, 185.0); val last = (n + 1) * .06
            lh.x = h.x; lh.y = h.y; lh.i = 1.2; snd(FxSnd.SVIST, .8)
            repeat(10) { val a = rnd(-.9, .9); val z = rnd(120, 380); spark(h.x, h.y, d * cos(a) * z, sin(a) * z, pickC(0xFFB45A, 0xB478FF), rnd(.15, .35), 0) }
            when (n % 3) {
                0 -> repeat(2) { q -> val i = gone.indexOfFirst { !it }; if (i >= 0) { val o = orbit(i); gone[i] = true; at(q * .05) { shot(0, V(o[0], o[1]), n, last) } } }
                1 -> shot(1, h, n, last)
                else -> shot(2, h, n, last)
            }
        }
        lh.i = max(0.0, lh.i - dt * 6)
        if (t in CHARGE..FIRE) { shake = max(shake, 3 + 6 * (t - CHARGE)); val p = pt(400.0, 40.0); repeat(2) { val a = rnd(0, FX_TAU); val r = rnd(120, 260); spark(p.x + cos(a) * r, p.y + sin(a) * r, -cos(a) * r * 3.2, -sin(a) * r * 3.2, pickC(0xB478FF, 0xFF9640), .3, 0, 2.4, 0) } }
        if (t in FIRE..FEND) {
            shake = max(shake, 9.0); b.shake = max(b.shake, 9.0)
            if (R() < dt * 60) { val a = rnd(0, FX_TAU); val z = rnd(160, 560); spark(tx, ty, cos(a) * z - d * 160, sin(a) * z - 60, pickC(0xB478FF, 0xFF9640, 0xFFE6FF), rnd(.3, .7)) }
            if (R() < dt * 34) spr(pick(if (R() < .6) I.voidFire else I.fire), tx + rnd(-60, 60), ty + rnd(-60, 60), rnd(80, 130), rnd(150, 220), rnd(.35, .6), rnd(-90, 90), rnd(-150, 10), add = R() < .5, vr = rnd(-3, 3))
            if (R() < dt * 26) stone(tx, ty, -d * rnd(-160, 380), rnd(-420, -40), rnd(3, 11))
            if (R() < dt * 9) { val (u, v) = b.surf(.2, .8, .15, .8); crack(b, u, v, if (b.wall) .6 else .36, 3.2); val p = b.P(u, v); bolt(tx, ty, p.x, p.y, 50.0) }
        }
        if (tick < 4 && t >= FIRE + .09 + tick * .24) { tick++; snd(if (tick == 1) FxSnd.VYBUCH else FxSnd.BLESK, if (tick == 1) 1.0 else .8); if (tick == 1) { stop = .05; flash = .09; flashC = 0xB478FF; snd(FxSnd.TEMNY) }; onHit(.48 + tick * .09) }
        if (!boomed && t >= FEND) {
            boomed = true; stop = .11; shake = 28.0; b.shake = 22.0; flash = .14; flashC = 0xC896FF; snd(FxSnd.VYBUCH); snd(FxSnd.HROM); snd(FxSnd.KAMEN, .8)
            explosion(tx, ty, 1.1); light(tx, ty, 700, 1.7, VOID, 3); scorch(b, tx, ty, .5)
            repeat(12) { val a = rnd(0, FX_TAU); spr(pick(I.voidFire), tx + cos(a) * 30, ty + sin(a) * 30, rnd(110, 160), rnd(210, 300), rnd(.5, .9), cos(a) * rnd(120, 300), sin(a) * rnd(100, 240), add = R() < .6, vr = rnd(-3, 3), drag = 1.8) }
            repeat(46) { val a = rnd(0, FX_TAU); val z = rnd(160, 720); spark(tx, ty, cos(a) * z, sin(a) * z - 80, pickC(0xB478FF, 0xFF9640, 0xFFDCFF)) }
            for (i in 0..3) crack(b, clamp(tu + rnd(-.2, .2)), clamp(tv + rnd(-.2, .2)), .55, 3.4)
            onHit(1.0)
            stream(b, s0, 0.0, .7, 40.0, false); steal(listOf(0 to 3, 1 to 3, 2 to 3), .05, ""); at(.9) { onHeal() }
        }
        if (t > OUT) { dimTo = 0.0; voidTo = clamp((E - .15 - t) / .3) }
        if (t < E) true else { l.dead = true; lh.dead = true; dimTo = 0.0; voidTo = 0.0; I.mag.close(); false }
    }
}
