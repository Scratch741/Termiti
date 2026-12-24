package com.example.termiti

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects12.kt – bojovníci z obrázků karet (pózy z tools/fx_pozy.py): Válečný kněz (187),
// Kostlivý vojevůdce (181), Ogr (047), Berserk (024), Válečný sekyrník (017) a Nájezd (C43).
// ============================================================

/** Pohyb bojovníka v jednom okamžiku. */
internal class Pohyb { var x = 0.0; var y = 0.0; var rot = 0.0; var sx = 1.0; var sy = 1.0; var f = 0.0; var al = 1.0 }

/**
 * Jeden bojovník: [move] nastaví polohu a pózu v čase t, [under] a [over] kreslí za a před ním, [step] řídí dění.
 * Při rychlém přesunu za ním zůstávají průsvitné duchy. Sada snímků se na konci uvolní.
 */
internal fun BattleFx.fighter(fr: FxFrames, k: Double, D: Double, c: Int, move: (Double, Pohyb) -> Unit, under: (G, Double, Posed) -> Unit = { _, _, _ -> }, over: (G, Double, Posed) -> Unit = { _, _, _ -> }, step: (Double, Double, Posed) -> Unit) {
    val p = Posed(this, fr, k, 0.0, dir); p.open(); val m = Pohyb(); move(0.0, m); var t = 0.0; val hx = DoubleArray(3) { m.x }; val hy = DoubleArray(3) { m.y }; val l = light(m.x, GY - 150, 380, 0, c)
    cust({ g ->
        p.x = m.x; p.y = GY - 2 + m.y; under(g, t, p)
        g.alpha = .16 * m.al * clamp(1 + m.y / 260); for (i in 0..2) g.oval(m.x, GY + 2, (250 - 55 * i) * k, (32 - 7 * i) * k, 0)
        for (i in 2 downTo 0) if (abs(hx[i] - m.x) > 26) { p.x = hx[i]; p.y = GY - 2 + hy[i]; p.draw(g, m.f, m.al * (.26 - .07 * i), t, m.rot, m.sx, m.sy) }
        p.x = m.x; p.y = GY - 2 + m.y; p.draw(g, m.f, m.al, t, m.rot, m.sx, m.sy); over(g, t, p); g.alpha = 1.0
    }) { dt ->
        t += dt; hx[2] = lerp(hx[2], hx[1], min(1.0, dt * 38)); hx[1] = lerp(hx[1], hx[0], min(1.0, dt * 38)); hx[0] = lerp(hx[0], m.x, min(1.0, dt * 38)); hy[2] = hy[1]; hy[1] = hy[0]; hy[0] = m.y
        move(t, m); p.x = m.x; p.y = GY - 2 + m.y; l.x = m.x; l.i = .4 * m.al; step(t, dt, p)
        if (t < D) true else { l.dead = true; p.close(); false }
    }
}
/** Rázné přistání: bod dopadu [y] = 0, skok do výšky [h] za čas [F]. */
private fun hop(t: Double, F: Double, h: Double): Double { val q = (t / F).coerceIn(0.0, 1.0); return -4 * h * q * (1 - q) }
/** Oblouk zbraně: obraz švihu se během [D] vytáhne z [a0] do [a1] (stupně od vodorovné) a dohasne. */
private fun BattleFx.arc(x: Double, y: Double, r: Double, a0: Double, a1: Double, D: Double, im: Spr, al: Double = .9, add: Boolean = true, c: Int = 0xBED2FF) {
    var t = 0.0; val d = dir
    cust({ g -> val e = clamp(t / D); val q = lerp(a0, a1, 1 - (1 - e).pow(3)) * PI / 180; val f = (1 - clamp((t - D * .7) / .24)).pow(1.3); g.crescent(im, x, y, q, r, al * f, d < 0, add); g.add { g.at(x, y, 0.0, d < 0) { g.rot(q); g.alpha = .45 * f; g.img(glow(c), r * .3, -r * .14, r * .85, r * .28) } } }) { dt -> t += dt; t < D * .7 + .24 }
}
/** Zásah zbraní: kámen, jiskry, prach, otřes; [k] = síla. */
private fun BattleFx.wham(b: Bld, x: Double, y: Double, k: Double, frac: Double, c: Int = 0xFFD29B) {
    val d = dir; stop = .05 + .03 * k; shake = max(shake, 16 * k); b.shake = 16 * k; val (u, v) = b.inv(x, y); crack(b, u, v, .5 * k, .8); light(x, y, 320 * k, 1.1, c, 5)
    spr(glow(0xFFF5E1), x, y, 60, 190 * k, .13, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
    repeat((20 * k).toInt()) { val a = rnd(-PI, PI); val z = rnd(120, 560); spark(x, y, cos(a) * z - d * 110, sin(a) * z - 120, c, rnd(.3, .8)) }
    repeat((16 * k).toInt()) { stone(x + rnd(-24, 24), y + rnd(-24, 24), rnd(-190, 190) - d * 90, rnd(-420, -40), rnd(3, 11) * k) }
    repeat((5 * k).toInt()) { smoke(x + rnd(-24, 24), y + rnd(-16, 16), rnd(-110, 110), rnd(-60, -10), 40, rnd(130, 190) * k, rnd(.7, 1.3), .5, I.dustS) }; onHit(frac)
}
/** Rozplyne se v dýmu. */
private fun BattleFx.vanish(x: Double, h: Double, dt: Double, set: Array<Spr> = I.dark) { if (R() < dt * 38) smoke(x + rnd(-60, 60), GY - rnd(10, h), rnd(-50, 50), rnd(-90, -20), 50, rnd(120, 180), rnd(.5, .9), .6, set) }

// ── Ogr ──────────────────────────────────────────────────────────────────────
/** Ogr: dopadne skokem před stavbu, až se zatřese zem, rozmáchne se ostnatým kyjem a rozdrtí zdivo. */
internal fun BattleFx.ogre() {
    val b = target; val d = dir; val k = .5; val x1 = (b.cx - d * (340 * k + b.s * .10)).coerceIn(80.0, W - 80); val x0 = x1 - d * 330; val L = .42; val HIT = .92; val OUT = 1.4; val E = 1.75; var st = 0; dimTo = .4
    val keys = doubleArrayOf(HIT - .06, 0.0, HIT - .01, 1.0); snd(FxSnd.SVIST, .7)
    fighter(I.ogr, k, E, 0xB4DC78, { t, m ->
        m.x = lerp(x0, x1, clamp(t / L)); m.y = hop(t, L, 150.0); m.f = frameAt(t, keys); m.al = clamp(t / .12) * clamp((E - t) / (E - OUT))
        val sq = if (t > L) exp(-(t - L) * 11) * cos((t - L) * 20) else 0.0; val bk = eo(clamp((t - L - .06) / .3)) * (if (t < HIT - .06) 1.0 else 0.0); val af = if (t > HIT) exp(-(t - HIT) * 9) * cos((t - HIT) * 26) else 0.0
        m.sy = 1 - .15 * sq + .03 * bk - .07 * af; m.sx = 1 + .10 * sq + .05 * af; m.rot = -.13 * bk + (if (t < L) .10 else 0.0) + (if (t > HIT - .06) .05 else 0.0); m.x -= d * 20 * bk; if (t > HIT - .06) m.x += d * 14
    }, over = { g, t, p -> if (t in L..HIT) { val q = sin(clamp((t - L) / (HIT - L)) * PI); val h = p.at(636.0, 290.0); g.add { g.alpha = .35 * q; g.blit(glow(0xE6FFB4), h.x, h.y, 120) } } }) { t, dt, p ->
        if (st == 0 && t >= L) { st = 1; shake = max(shake, 14.0); snd(FxSnd.TEZKY); dust(x1 - 60, GY, 6, 1.3); dust(x1 + 60, GY, 6, 1.3); repeat(16) { stone(x1 + rnd(-100, 100), GY, rnd(-170, 170), rnd(-330, -90), rnd(3, 9), 0x6A6A58) } }
        if (st == 1 && t >= HIT - .06) { st = 2; snd(FxSnd.SVIST); arc(x1 + d * 10, GY - 190, 300.0, -120.0, 32.0, .12, I.svih, .5, c = 0xE6FFB4) }
        if (st == 2 && t >= HIT) { st = 3; val h = p.at(840.0, 826.0); val (ux, uy) = b.P(.42, b.gv - b.hv * .2); wham(b, lerp(h.x, ux, .5), min(uy, GY - 40), 1.25, 1.0); snd(FxSnd.TEZKY); snd(FxSnd.KAMEN); dust(h.x, GY, 9, 1.4); val (u, v) = b.inv(ux, uy); crack(b, u + .08, v - .14, .45, .8) }
        if (t > OUT) { dimTo = 0.0; vanish(x1, 260.0, dt, I.dustS) }
    }
}

// ── Berserk ──────────────────────────────────────────────────────────────────
/** Berserk: ze tmy se rozžhnou rudé oči, šelma vyskočí na stavbu a dvakrát ji rozsápe drápy. */
internal fun BattleFx.berserker() {
    val b = target; val d = dir; val k = .5; val x1 = (b.cx - d * (b.s * .22 + 95)).coerceIn(80.0, W - 80); val x0 = x1 - d * 360; val J = .34; val L = .66; val H1 = .76; val H2 = 1.08; val OUT = 1.42; val E = 1.75; var st = 0; dimTo = .62
    val keys = doubleArrayOf(H1 - .04, 0.0, H1 + .01, 1.0, H2 - .05, 1.0, H2, 0.0, H2 + .12, 0.0, H2 + .18, 1.0); snd(FxSnd.TEMNY, .8)
    fun rake(y: Double, a0: Double, a1: Double) { for (i in 0..2) arc(x1 + d * (4 - i * 3), y + i * 26, 270.0 - i * 24, a0, a1, .13, I.svihK, .95, false, 0xFF281E) }
    fighter(I.berserk, k, E, 0xFF281E, { t, m ->
        val q = clamp((t - J) / (L - J)); m.x = lerp(x0, x1, q); m.y = if (t > J) hop(t - J, L - J, 150.0) else 0.0; m.f = frameAt(t, keys); m.al = clamp(t / .22) * clamp((E - t) / (E - OUT))
        val cr = eo(clamp(t / .28)) * (if (t < J) 1.0 else 0.0); val a1 = if (t > H1 - .04) exp(-(t - H1 + .04) * 8) else 0.0; val a2 = if (t > H2 - .05) exp(-(t - H2 + .05) * 8) else 0.0
        m.sy = 1 - .13 * cr + .03 * sin(t * 13) * (if (t < L) 0 else 1); m.sx = 1 + .07 * cr; m.rot = -.06 * cr + (if (t in J..L) .20 * sin(q * PI) else 0.0) + .15 * a1 - .06 * a2; m.x += d * (34 * a1 + 40 * a2)
    }, under = { g, t, p -> val a = clamp(t / .15) * clamp((E - t) / .4); for (i in 0..4) { g.alpha = .8 * a; g.blit(I.dark[i % 4], p.x + (i - 2) * 56, GY - 60 - 30 * sin(t * 2 + i * 2), 210, 230, i + t * .4) } },
        over = { g, t, p ->
            val e1 = p.at(638.0, 500.0); val e2 = p.at(607.0, 488.0); val f = frameAt(t, keys); val ex = lerp(e1.x, e2.x, f); val ey = lerp(e1.y, e2.y, f); val a = clamp(t / .08) * clamp((E - t) / .25) * (.8 + .2 * sin(T * 30))
            g.add { g.alpha = .8 * a; g.blit(glow(0xFF1408), ex, ey, 110, 60); g.alpha = .8 * a; for (s in intArrayOf(-1, 1)) g.blit(glow(0xFF8C78), ex + s * 9, ey, 16, 10) }
        }) { t, dt, p ->
        if (t < J && R() < dt * 30) smoke(x0 + rnd(-80, 80), GY - rnd(0, 120), rnd(-50, 50), rnd(-120, -40), 60, rnd(150, 210), rnd(.6, 1.1), .8, I.dark)
        if (st == 0 && t >= J) { st = 1; snd(FxSnd.SVIST); dust(x0, GY, 5, 1.1) }
        if (st == 1 && t >= H1 - .05) { st = 2; rake(GY - 205, -100.0, 38.0); snd(FxSnd.SVIST) }
        if (st == 2 && t >= H1) { st = 3; val (x, y) = b.P(.42, b.gv - b.hv * .42); wham(b, x, y, .9, .5, 0xFF7850); gore(x, y); snd(FxSnd.KREV); snd(FxSnd.SEK, .8) }
        if (st == 3 && t >= H2 - .06) { st = 4; rake(GY - 235, -112.0, 24.0); snd(FxSnd.SVIST) }
        if (st == 4 && t >= H2) { st = 5; val (x, y) = b.P(.56, b.gv - b.hv * .55); wham(b, x, y, 1.15, 1.0, 0xFF7850); gore(x, y); snd(FxSnd.KREV); snd(FxSnd.KOV, .6); snd(FxSnd.KAMEN, .8) }
        if (t > OUT) { dimTo = 0.0; vanish(x1, 260.0, dt) }
    }
}
/** Rudé cákance po drápech. */
private fun BattleFx.gore(x: Double, y: Double) = repeat(9) { val a = rnd(-PI, 0); val v = rnd(80, 340); spr(pick(I.blood), x + rnd(-20, 20), y + rnd(-20, 20), rnd(26, 50), 16, rnd(.35, .7), cos(a) * v, sin(a) * v, ay = 700, al = .9, vr = rnd(-4, 4)) }

// ── Válečný sekyrník ─────────────────────────────────────────────────────────
/** Válečný sekyrník: přiběhne se sekerou nad hlavou, jedním rozmachem zatne do zdi a odnese si 2 útoku. */
internal fun BattleFx.axeman() {
    val b = target; val d = dir; val k = .5; val x1 = (b.cx - d * (257 * k + b.s * .06)).coerceIn(80.0, W - 80); val x0 = x1 - d * 380; val L = .5; val HIT = .84; val OUT = 1.25; val E = 1.6; var st = 0; var steps = 0; dimTo = .4
    val keys = doubleArrayOf(HIT - .05, 0.0, HIT, 1.0)
    fighter(I.sekyrnik, k, E, 0xFFAA64, { t, m ->
        val q = clamp(t / L); m.x = lerp(x0, x1, q * (1.35 - .35 * q)); m.y = if (t < L) -abs(sin(q * PI * 3)) * 26 else 0.0; m.f = frameAt(t, keys); m.al = clamp(t / .12) * clamp((E - t) / (E - OUT))
        val bk = eo(clamp((t - L + .06) / .24)) * (if (t < HIT - .05) 1.0 else 0.0); val af = if (t > HIT - .05) exp(-(t - HIT + .05) * 8) else 0.0
        m.rot = (if (t < L) .10 + .05 * sin(q * PI * 6) else 0.0) - .15 * bk + .12 * af; m.x += d * (30 * af - 16 * bk); m.sy = 1 + .02 * bk - .05 * af
    }, over = { g, t, p -> if (t in L..HIT - .05) { val q = sin(clamp((t - L) / (HIT - L - .05)) * PI); val h = p.at(667.0, 376.0); g.add { g.alpha = .9 * q; g.blit(glow(0xE1EBFF), h.x + d * 16, h.y, 80); g.img(glow(0xFFFFFF), h.x + d * 16 - 60, h.y - 3, 120, 6); g.img(glow(0xFFFFFF), h.x + d * 16 - 3, h.y - 46, 6, 92) } } }) { t, dt, p ->
        if (t < L) { val n = (t / L * 3).toInt(); if (n > steps) { steps = n; dust(p.x, GY, 3, .9); shake = max(shake, 3.0); snd(FxSnd.TEZKY, .3) } }
        if (R() < dt * 14) spark(p.x - d * rnd(0, 90), GY - rnd(0, 180), -d * rnd(10, 60), rnd(-110, -40), 0xFF8C3C, rnd(.5, 1.0), -40, rnd(1.2, 2.2))
        if (st == 0 && t >= HIT - .04) { st = 1; snd(FxSnd.SVIST); arc(x1 + d * 14, GY - 185, 285.0, -92.0, 42.0, .12, I.svih, .95) }
        if (st == 1 && t >= HIT) { st = 2; val (x, y) = b.P(.4, b.gv - b.hv * .34); wham(b, x, y, 1.0, 1.0, 0xFFC878); snd(FxSnd.SEK); snd(FxSnd.KOV, .8); at(.1) { steal(listOf(1 to 2), .1, "") } }
        if (t > OUT) { dimTo = 0.0; vanish(x1, 260.0, dt, I.dustS) }
    }
}

// ── Nájezd ───────────────────────────────────────────────────────────────────
/** Nájezd: tři jezdci s pochodněmi proženou bojištěm, první v trysku mrští pochodeň na stavbu a zmizí za ní. */
internal fun BattleFx.horseRaid() {
    val b = target; val d = dir; val k = .46; val x0 = src().cx - d * 120; val x1 = b.cx + d * 420; val R = 1.25; val E = 1.75; val frames = I.najezd; frames.open(); val ps = Array(3) { Posed(this, frames, k * (1 - .13 * it), 0.0, d) }; var t = 0.0; var thrown = false; dimTo = .45
    val lag = doubleArrayOf(0.0, .16, .30); val dy = doubleArrayOf(0.0, -14.0, -26.0); val throwX = b.cx - d * 330; val ls = Array(3) { light(x0, GY - 150, 260, 0, 0xFF9640) }
    fun e(i: Int) = (t - lag[i]) / R
    fun px(i: Int) = lerp(x0, x1, e(i))
    fun fr(i: Int): Double { val q = ((t * 3.6 + i * .37) % 1.0); val s = clamp((q - .42) / .08); val z = clamp((q - .92) / .08); return s - z }
    snd(FxSnd.ROH, .7); for (i in 0..6) at(.05 + i * .17) { snd(FxSnd.TEZKY, .28) }
    cust({ g ->
        for (i in 2 downTo 0) {
            val q = e(i); if (q <= 0 || q >= 1) continue; val p = ps[i]; val f = fr(i); val bob = -14 * sin(((t * 3.6 + i * .37) % 1.0) * 2 * PI).coerceAtLeast(0.0); p.x = px(i); p.y = GY + dy[i] * .3 + bob; val al = clamp(q * 7) * clamp((1 - q) * 7) * (1 - .12 * i)
            g.alpha = .45 * al; g.oval(p.x, GY + 2, 170 * k, 34 * k, 0)
            p.draw(g, f, al, t, -.03 + .05 * f)
            val h = p.at(lerp(624.0, 617.0, f), lerp(445.0, 438.0, f)); g.add { g.alpha = .8 * al; g.blit(glow(0xFF8C28), h.x, h.y, 130 * rnd(.9, 1.1)); g.alpha = al; g.blit(glow(0xFFF0B4), h.x, h.y, 34) }
        }
        g.alpha = 1.0
    }) { dt ->
        t += dt; shake = max(shake, if (t < R) 3.0 else 0.0)
        for (i in 0..2) { val q = e(i); val on = q in 0.0..1.0; ls[i].x = px(i); ls[i].i = if (on) .6 * clamp(q * 6) * clamp((1 - q) * 6) else 0.0
            if (on && q in .04..0.94) { if (R() < dt * 26) dust(px(i) - d * rnd(30, 110), GY, 1, rnd(.7, 1.2)); if (R() < dt * 16) stone(px(i) - d * 60, GY, -d * rnd(40, 160), rnd(-220, -60), rnd(2, 5), 0x5A5046)
                val h = ps[i].at(620.0, 441.0); if (R() < dt * 40) spr(pick(I.tongue), h.x - d * 4, h.y - 8, rnd(34, 50), 14, rnd(.15, .28), d * rnd(330, 480), rnd(-60, -10), add = R() < .4, al = .95, rot = -d * rnd(.2, .7), sx = 1.4); if (R() < dt * 16) spark(h.x, h.y, -d * rnd(40, 220), rnd(-90, 10), 0xFFB450, rnd(.3, .7), 100) } }
        if (!thrown && d * (px(0) - throwX) >= 0) { thrown = true; val s = ps[0].at(620.0, 441.0); snd(FxSnd.SVIST); torch(s.x, s.y, b, 1.0); at(.17) { val z = ps[1].at(620.0, 441.0); torch(z.x, z.y, b, null) } }
        if (t < E) true else { ls.forEach { it.dead = true }; dimTo = 0.0; frames.close(); false }
    }
}
/** Hořící pochodeň letící obloukem; na zdi se rozlije oheň. [frac] = null: jen přidá plameny. */
private fun BattleFx.torch(x0: Double, y0: Double, b: Bld, frac: Double?) {
    val (u, v) = b.surf(if (frac != null) .3 else .5, if (frac != null) .5 else .7, .35, .6); val (x1, y1) = b.P(u, v); var t = 0.0; val F = .34; val im = I.pochoden; val h = 104.0 * im.h / im.w; val d = dir; val l = light(x0, y0, 260, .9, 0xFF9640)
    cust({ g -> val e = clamp(t / F); val x = lerp(x0, x1, e); val y = lerp(y0, y1, e) - 120 * sin(e * PI); g.add { g.alpha = .7; g.blit(glow(0xFF8C28), x, y, 150) }; g.alpha = 1.0; g.at(x, y, d * t * 15) { g.img(im, -h * im.w / im.h / 2, -h / 2, h * im.w / im.h, h) } }) { dt ->
        t += dt; val e = clamp(t / F); val x = lerp(x0, x1, e); val y = lerp(y0, y1, e) - 120 * sin(e * PI); l.x = x; l.y = y; repeat(2) { flame(x + rnd(-10, 10), y + 16, rnd(46, 72)) }; spark(x, y, rnd(-60, 60), rnd(-60, 60), 0xFFB450, .4, 200)
        if (e < 1) true else {
            l.dead = true; explosion(x1, y1, if (frac != null) .5 else .3); snd(FxSnd.OHEN); scorch(b, x1, y1, .3); shake = max(shake, 9.0); b.shake = 9.0; repeat(26) { at(rnd(.0, .75)) { flame(x1 + rnd(-46, 46), y1 + rnd(-6, 40), rnd(50, 96)) } }
            if (frac != null) onHit(frac); false
        }
    }
}

// ── Kostlivý vojevůdce ───────────────────────────────────────────────────────
/**
 * Kostlivý vojevůdce: s rudou korouhví přicválá na kostěném koni, vzepne se a tne mečem do hradu.
 * Za ním se ze země vyhrabou dva kostlivci a promění se v karty, které letí do ruky.
 */
internal fun BattleFx.boneWarlord() {
    val b = target; val d = dir; val k = .62; val x1 = (b.cx - d * (b.s * .16 + 190)).coerceIn(100.0, W - 100); val x0 = src().cx - d * 60; val L = .85; val REAR = 1.0; val HIT = 1.42; val OUT = 2.15; val E = 2.6; var st = 0; var hoof = 0; dimTo = .62; val sk = I.kostlivec
    snd(FxSnd.ROH, .9); snd(FxSnd.TEMNY, .6)
    fun ph(t: Double) = (t * 3.3) % 1.0
    fun fr(t: Double): Double = if (t > L) (if (t > HIT - .08) clamp((t - HIT + .08) / .06) else 0.0) else { val q = ph(t); clamp((q - .42) / .08) - clamp((q - .92) / .08) }
    fighter(I.vojevudce, k, E, 0xFF5A32, { t, m ->
        val q = clamp(t / L); m.x = lerp(x0, x1, q * (1.25 - .25 * q)); m.f = fr(t); m.al = clamp(t / .15) * clamp((E - t) / (E - OUT)); m.y = if (t < L) -14 * sin(ph(t) * 2 * PI).coerceAtLeast(0.0) else 0.0
        val r = eo(clamp((t - L) / .3)) * (1 - clamp((t - HIT + .12) / .12).pow(2)); val af = if (t > HIT) exp(-(t - HIT) * 7) else 0.0
        m.rot = -.38 * r + .06 * af + (if (t < L) -.02 + .05 * m.f else 0.0); m.y -= 30 * r; m.x += d * (-34 * r + 46 * af + (if (t > HIT - .12) 22 else 0)); m.sy = 1 - .04 * af
    }, under = { g, t, p -> val a = clamp(t / .4) * clamp((E - t) / .4); g.add { g.alpha = .34 * a; g.blit(glow(0xB4281E), p.x, GY - 150, 700, 520); g.alpha = .3 * a; g.blit(glow(0xFF5A28), p.x, GY, 460, 110) } }, over = { g, t, p ->
        val e = clamp(t / .1) * clamp((E - t) / .3); val h = p.at(698.0, 462.0); if (t in REAR..HIT - .1) { val q = sin(clamp((t - REAR) / .3) * PI); g.add { g.alpha = .9 * q * e; g.blit(glow(0xFFDCC8), h.x - d * 40, h.y - 46, 70) } }
    }) { t, dt, p ->
        if (t < L) { val n = (t * 3.3 * 2).toInt(); if (n > hoof) { hoof = n; snd(FxSnd.TEZKY, .3); shake = max(shake, 4.0); dust(p.x - d * 60, GY, 2, 1.0) }; if (R() < dt * 30) dust(p.x - d * rnd(20, 150), GY, 1, rnd(.8, 1.4)); if (R() < dt * 24) stone(p.x - d * 60, GY, -d * rnd(40, 200), rnd(-240, -60), rnd(2, 6), 0x5A5046) }
        if (R() < dt * 26) spark(p.x + rnd(-190, 190), GY - rnd(0, 300), rnd(-40, 40), rnd(-130, -50), pickC(0xFF5A28, 0xFF9646), rnd(.5, 1.1), -40, rnd(1.3, 2.5))
        if (st == 0 && t >= L) { st = 1; snd(FxSnd.SEK, .5); dust(p.x + d * 70, GY, 7, 1.2) }
        if (st == 1 && t >= HIT - .07) { st = 2; snd(FxSnd.SVIST); arc(p.x + d * 30, GY - 235, 330.0, -100.0, 42.0, .13, I.svihK, 1.0, false, 0xFF3C28) }
        if (st == 2 && t >= HIT) { st = 3; val (x, y) = b.P(.42, b.gv - b.hv * .46); wham(b, x, y, 1.35, 1.0, 0xFF9664); snd(FxSnd.SEK); snd(FxSnd.TEZKY); snd(FxSnd.KAMEN, .8); val (u, v) = b.inv(x, y); crack(b, u + .12, v + .16, .5, .8); dust(p.x + d * 90, GY, 8, 1.3) }
        if (t > OUT) { dimTo = 0.0; vanish(p.x, 300.0, dt) }
    }
    for (i in 0..1) {
        val hh = 150.0; val ww = hh * sk.w / sk.h; val sx = x1 - d * (230.0 + i * 120); val t0 = 1.05 + i * .16; val go = 1.72 + i * .14; var a = 0.0; var born = false; val hnd = hand3(true)
        cust({ g -> val r = eo(clamp((a - t0) / .45)); val o = clamp((a - go) / .18); if (r > 0) { g.add { g.alpha = .4 * r * (1 - o); g.blit(glow(0xFF5A32), sx, GY - 60, 170, 200) }; g.c.save(); g.c.clipRect(-200f, -900f, (W + 200).toFloat(), (GY + 6).toFloat()); g.alpha = 1 - o; g.at(sx, GY + 6 + (1 - r) * hh, .05 * sin(a * 7 + i), d < 0, 1 - .3 * o, 1 + .15 * o) { g.img(sk, -ww / 2, -hh, ww, hh) }; g.c.restore(); g.alpha = 1.0 } }) { dt ->
            a += dt; if (!born && a >= t0) { born = true; snd(FxSnd.KAMEN, .5); dust(sx, GY, 4, .9); repeat(12) { stone(sx + rnd(-ww, ww) * .4, GY, rnd(-140, 140), rnd(-320, -110), rnd(2, 6), 0x4A443E) } }
            if (a < go + .18) true else { boneCard(sx, GY - hh * .5, hnd.x + (i * 2 - 1) * 60, hnd.y); false }
        }
    }
}
/** Karta, která se z kostlivce otočí a odletí do ruky. */
private fun BattleFx.boneCard(x0: Double, y0: Double, x1: Double, y1: Double) {
    var t = 0.0; val F = .5; val im = I.karta; val h = 96.0; val w = h * im.w / im.h; snd(FxSnd.KARTA, .8); spr(glow(0xFFB48C), x0, y0, 40, 190, .25, add = true, al = .8, rot = 0.0, ease = 1)
    cust({ g -> val e = clamp(t / F); val q = e * e * (3 - 2 * e); val x = lerp(x0, x1, q); val y = lerp(y0, y1, q) - 110 * sin(q * PI); val al = clamp((1 - e) * 5); g.add { g.alpha = .6 * al; g.blit(glow(0xFF6E3C), x, y, 150) }; g.alpha = al; g.at(x, y, .4 * sin(q * 5), sx = max(.12, abs(cos(t * 11)))) { g.img(im, -w / 2, -h / 2, w, h) }; g.alpha = 1.0 }) { dt -> t += dt; if (R() < .6) { val q = clamp(t / F).let { it * it * (3 - 2 * it) }; spark(lerp(x0, x1, q), lerp(y0, y1, q) - 110 * sin(q * PI), rnd(-40, 40), rnd(-40, 40), 0xFF8C50, .4, 0) }; t < F }
}

// ── Válečný kněz ─────────────────────────────────────────────────────────────
private const val HOLY = 0xFFD264
/**
 * Válečný kněz: pozvedne zářící symbol, kolem něj se rozběhnou zlaté runy z obrázku, pak udeří palcátem a na hrad
 * se snese sloup světla. Požehnání (aura) se vrátí k jeho vlastnímu hradu.
 */
internal fun BattleFx.warPriest() {
    val b = target; val d = dir; val k = .56; val x1 = (b.cx - d * (b.s * .14 + 310 * k)).coerceIn(90.0, W - 90); val x0 = x1 - d * 70; val UP = .95; val HIT = 1.3; val OUT = 1.95; val E = 2.4; var st = 0; dimTo = .55
    val keys = doubleArrayOf(UP, 0.0, UP + .08, 1.0, HIT - .06, 1.0, HIT - .01, 2.0); val own = if (d > 0) pc else ec; snd(FxSnd.ZARE); at(.1) { snd(FxSnd.ZVON, .6) }
    fun sym(p: Posed, f: Double): V { val a = p.at(626.0, 352.0); val c = p.at(614.0, 450.0); val e = p.at(386.0, 462.0); return if (f <= 1) V(lerp(a.x, c.x, f), lerp(a.y, c.y, f)) else V(lerp(c.x, e.x, f - 1), lerp(c.y, e.y, f - 1)) }
    fighter(I.knez, k, E, HOLY, { t, m ->
        m.x = lerp(x0, x1, eo(clamp((t - UP) / .3))); m.f = frameAt(t, keys); m.al = clamp(t / .28) * clamp((E - t) / (E - OUT)); m.y = 0.0
        val bk = eo(clamp((t - UP) / .22)) * (if (t < HIT - .06) 1.0 else 0.0); val af = if (t > HIT - .06) exp(-(t - HIT + .06) * 8) else 0.0; m.rot = -.10 * bk + .11 * af; m.x += d * (34 * af - 14 * bk); m.sy = 1 + .02 * bk - .04 * af + .006 * sin(t * 4)
    }, under = { g, t, p ->
        val a = eo(clamp(t / .4)) * clamp((E - t) / .5); g.add { g.alpha = .34 * a; g.blit(glow(0xFFB43C), p.x, GY - 190, 620, 560)
            for (i in 0..6) g.at(p.x, GY - 220, i / 7.0 * FX_TAU + t * .25) { g.alpha = .13 * a * (.7 + .3 * sin(t * 3 + i * 1.7)); g.img(glow(HOLY), 30.0, -26.0, 330.0, 52.0) } }
    }, over = { g, t, p ->
        val f = frameAt(t, keys); val s = sym(p, f); val a = clamp((t - .15) / .3) * clamp((E - t) / .4); val pw = clamp((t - .3) / .6)
        g.add { g.alpha = .75 * a; g.blit(glow(HOLY), s.x, s.y, 130 + 110 * pw + 8 * sin(T * 20)); g.alpha = a; g.blit(glow(0xFFFFF0), s.x, s.y, 46)
            // zlaté runy obíhají v nakloněném kruhu
            val q = eo(clamp((t - .3) / .5)) * clamp((OUT - t) / .4); if (q > 0) for (i in 0..7) { val an = i / 8.0 * FX_TAU + t * 1.3; val x = p.x + cos(an) * 190 * q; val y = GY - 170 + sin(an) * 62 * q; val z = 46 * (1 + .25 * sin(an)); val im = I.runa[i % 3]; g.alpha = q * (.6 + .4 * sin(an)); g.blit(glow(0xFFA028), x, y, z * 1.5); g.blit(im, x, y, z * im.w / im.h, z) } }
        g.alpha = 1.0
    }) { t, dt, p ->
        val s = sym(p, frameAt(t, keys)); if (t in .2..OUT && R() < dt * 40) spark(s.x + rnd(-14, 14), s.y + rnd(-14, 14), rnd(-60, 60), rnd(-110, 20), pickC(HOLY, 0xFFF0C8), rnd(.4, .9), -30, rnd(1.2, 2.4))
        if (st == 0 && t >= UP) { st = 1; snd(FxSnd.KOUZLO, .5) }
        if (st == 1 && t >= HIT - .07) { st = 2; snd(FxSnd.SVIST); arc(p.x + d * 10, GY - 235, 290.0, -110.0, -4.0, .12, I.svihF, .85, true, HOLY) }
        if (st == 2 && t >= HIT) {
            st = 3; val (x, y) = b.P(.44, b.gv - b.hv * .5); wham(b, x, y, 1.1, 1.0, HOLY); snd(FxSnd.TEZKY); snd(FxSnd.ZARE); flash = max(flash, .10); flashC = 0xFFE6AA; beam(b.cx, b.s * .5)
            val sy = p.at(386.0, 462.0); at(.22) { wisp(sy.x, sy.y, own.cx, GY - own.hv * own.s * .55, .55, HOLY, 60.0, bow = d * 120.0) { ring(own, HOLY, .9, 1.1); riseWave(own, HOLY, .8); snd(FxSnd.ZARE, .7) } }
        }
        if (t > OUT) { dimTo = 0.0; if (R() < dt * 40) spark(p.x + rnd(-70, 70), GY - rnd(10, 330), rnd(-20, 20), rnd(-140, -50), HOLY, rnd(.4, .9), -40, rnd(1.4, 2.6)) }
    }
}
/** Sloup světla z nebe na místo [x]. */
internal fun BattleFx.beam(x: Double, w: Double, c: Int = HOLY) {
    var t = 0.0; val l = light(x, GY - 120, 520, 1.2, c, 1.6)
    cust({ g -> val k = clamp(t / .06) * (1 - clamp((t - .18) / .5)).pow(1.4); val z = w * (1.15 - .4 * clamp(t / .6)); g.add { for (i in 0..4) { val q = (i - 2) / 2.0; g.alpha = k * (.5 - .14 * abs(q)) * (.8 + .2 * sin(T * 14 + i * 2)); g.img(glow(c), x + q * z * .42 - z * .28, -420, z * .56, GY + 520) }; g.alpha = .9 * k; g.img(glow(0xFFFFF0), x - z * .2, -420, z * .4, GY + 500); g.alpha = k; g.blit(glow(c), x, GY - 4, z * 2.6, 90) } }) { dt -> t += dt; if (R() < dt * 60) spark(x + rnd(-w, w) * .5, GY - rnd(0, 330), rnd(-14, 14), rnd(-150, -50), c, rnd(.4, .9), -30, rnd(1.2, 2.6)); if (t < .7) true else { l.dead = true; false } }
}
