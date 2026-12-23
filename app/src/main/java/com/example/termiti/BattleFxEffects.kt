package com.example.termiti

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

// ============================================================
// BattleFxEffects.kt – efekty karet (1/2): oheň, bomby, zbraně, střely, obléhání, draci, chaos, krev
// Čísla odpovídají ukázce design/efekty_karet/ukazka_zdroj.html.
// ============================================================

private const val D = PI / 180

/** Proud ohně z bodu: plameny letí k cíli a o stavbu se rozlijí. */
internal fun BattleFx.jet(x: Double, y: Double, tx: Double, ty: Double, sp: Double, k: Double, w0: Double = 1.0, set: Array<Spr> = I.fire) {
    val a = atan2(ty - y, tx - x) + rnd(-.07, .07); val d = hypot(tx - x, ty - y); val v = sp * rnd(.9, 1.1); val life = d / v
    spr(pick(set), x, y, rnd(16, 24) * k * w0, rnd(80, 118) * k, life, cos(a) * v, sin(a) * v, add = R() < .4, al = .95, vr = rnd(-5, 5), fi = .04, fo = .15, key = true)
    at(life * .96) {
        val ex = x + cos(a) * d; val ey = y + sin(a) * d
        spr(pick(set), ex + rnd(-16, 16), ey + rnd(-20, 20), rnd(70, 104) * k, rnd(8, 20), rnd(.3, .6), rnd(-90, 90) + cos(a) * 40, rnd(-210, -20), drag = 2.2, ay = -90, add = R() < .25, al = .95, vr = rnd(-3, 3), fi = .06)
        if (R() < .3) smoke(ex + rnd(-20, 20), ey - 20, rnd(-20, 20), rnd(-90, -40), 40 * k, rnd(110, 150) * k, rnd(1, 1.7), .55)
        if (R() < .35) spark(ex, ey, rnd(-200, 160), rnd(-320, -40), life = rnd(.4, .9))
    }
}

internal fun BattleFx.bolt(x0: Double, y0: Double, x1: Double, y1: Double, wd: Double, life: Double = .16) {
    var t = 0.0; val v = IntArray(3) { (R() * 4).toInt() }; val fl = BooleanArray(3) { R() < .5 }
    cust({ g ->
        val i = min(2, (t / life * 3).toInt()); val a = 1 - t / life; val l = hypot(x1 - x0, y1 - y0)
        g.add { g.at(x0, y0, atan2(y1 - y0, x1 - x0), sy = if (fl[i]) -1.0 else 1.0) {
            g.alpha = clamp(a * 1.5); g.img(I.bolt[v[i]], -l * .03, -wd / 2, l * 1.06, wd)
            g.alpha = clamp(a * .8); g.img(I.bolt[v[(i + 1) % 3]], -l * .03, -wd * .35, l * 1.06, wd * .7)
        } }
    }) { dt -> t += dt; t < life }
}

/** Proud životů po esovité dráze; [n] kapek za vteřinu. */
internal fun BattleFx.stream(b: Bld, s: Bld, t0: Double, dur: Double, n: Double, dark: Boolean) {
    val (bx, by) = s.P(.5, s.gv - s.hv * .5); var age = 0.0
    cust { dt ->
        age += dt
        if (age < t0) true else {
            val m = dt * n * ql
            var i = 0.0
            while (i < m) { if (R() < m - i) {
                val (u, v) = b.surf(.3, .7, .28, .75); val (x0, y0) = b.P(u, v); val (_, uy) = b.P(.5, b.gv - b.hv * .5)
                val life = rnd(.85, 1.02) * (if (dark) 1.15 else 1.0); val vio = dark && R() < .42
                val lat = if (vio) rnd(26, 54) * (if (R() < .5) -1 else 1) else rnd(-24, 24); val z = if (vio) rnd(30, 46) else rnd(34, 60); val vi = (R() * 4).toInt(); var t = 0.0
                fun p(e: Double): V { val q = e * e * (3 - 2 * e); val bl = clamp(e * 4); return V(lerp(x0, bx, q), lerp(y0, lerp(uy, by, q), bl) + sin(q * FX_TAU) * (if (dark) -88 else -40) * bl + lat * sin(PI * q)) }
                cust({ g ->
                    val e = t / life; val (x, y) = p(e); val (x2, y2) = p(min(1.0, e + .025)); val an = atan2(y2 - y, x2 - x) + PI / 2
                    val a = min(1.0, e * 7) * min(1.0, (1 - e) * 6); val im = if (vio) I.violet[vi] else I.blood[vi]
                    g.alpha = clamp(a); g.blit(im, x, y, z * 1.9, z * 3.3, an)
                    g.add { g.alpha = clamp(a) * (if (vio) .8 else .5); g.blit(im, x, y, z * 1.4, z * 2.6, an + .3) }
                }) { d2 -> t += d2; t < life }
            }; i += 1 }
            if (dark && R() < dt * 12) stone(b.cx + rnd(-60, 60), GY - rnd(80, 260), (bx - b.cx) * rnd(.35, .55), rnd(-320, -160), rnd(3, 7))
            age < t0 + dur
        }
    }
}

// ── Oheň ─────────────────────────────────────────────────────────────────────
internal fun BattleFx.ball(K: Double, big: Boolean) {
    val d = dir; val b = target; val s = src(); val x0 = s.cx + d * 150; val y0 = GY - s.s * .62; val (hu, hv) = b.surf(.36, .6, .28, .62); val (x1, y1) = b.P(hu, hv)
    val cx = (x0 + x1) / 2 - d * 60; val cy = min(y0, y1) - 190
    val TC = if (big) .8 else .36; val TF = if (big) .66 else .58; dimTo = if (big) .55 else .3
    var age = 0.0; var x = x0; var y = y0; var a0 = 0.0
    if (big) at(TC) { snd(FxSnd.OHEN) }   // výstřel
    val l = light(x0, y0, 10, 0, 0xFF8C37)
    cust({ g ->
        val k = if (age < TC) eo(age / TC) else 1.0; val r = (if (age < TC) .75 * k else 1.0) * (1 + .07 * sin(T * 47)) * (if (big) 1.3 else .82)
        g.add { g.alpha = .55 * k; g.blit(glow(0xFF6E1E), x, y, 330 * r); g.alpha = .85 * k; g.blit(glow(0xFFBE6E), x, y, 150 * r) }
        g.at(x, y, if (age >= TC) a0 else 0.0, sx = if (age >= TC) 1.22 else 1.0, sy = if (age >= TC) .94 else 1.0) {
            g.alpha = clamp(k); g.blit(I.swirl[0], 0, 0, 148 * r, 148 * r, T * 7); g.blit(I.fire[1], 0, 0, 112 * r, 112 * r, -T * 11)
            g.add { g.alpha = 1.0; g.blit(I.fire[3], 0, 0, 88 * r, 88 * r, T * 9) }
        }
        g.add { g.alpha = clamp(k); g.blit(glow(0xFFF5DC), x, y, 58 * r) }
    }) { dt ->
        age += dt
        if (age < TC) {
            val k = age / TC; l.r = 420 * k * (.7 + .4 * K); l.i = .9 * k
            if (big && R() < dt * 26) spr(pick(I.fire), x + rnd(-70, 70), y + rnd(-70, 70), rnd(30, 50), 4, .4, add = true, al = .7, vr = rnd(-6, 6))
            repeat(2) { val a = rnd(0, FX_TAU); val q = rnd(70, 170); spark(x + cos(a) * q, y + sin(a) * q, -cos(a) * q * 3.2, -sin(a) * q * 3.2, 0xFFAA50, .3, 0, rnd(1.2, 2.4), 0) }
            if (R() < dt * 40) spr(pick(I.fire), x + rnd(-20, 20), y + rnd(-20, 20), rnd(40, 60) * k, 8, .35, vy = rnd(-60, -20), add = true, al = .7, vr = rnd(-5, 5))
            true
        } else {
            val u = clamp((age - TC) / TF); val e = u.pow(1.45); val px = x; val py = y
            x = (1 - e) * (1 - e) * x0 + 2 * e * (1 - e) * cx + e * e * x1; y = (1 - e) * (1 - e) * y0 + 2 * e * (1 - e) * cy + e * e * y1; a0 = atan2(y - py, x - px)
            l.x = x; l.y = y; l.r = 480.0; l.i = .95 + .12 * sin(T * 40)
            val vx = (x - px) / dt; val vy = (y - py) / dt
            for (i in 0..3) { val k = i / 4.0; spr(pick(I.fire), lerp(px, x, k) + rnd(-9, 9), lerp(py, y, k) + rnd(-9, 9), rnd(62, 116) * (if (big) 1.2 else .78), rnd(4, 12), rnd(.2, .5) * (if (big) 1.15 else .9), vx * .14 + rnd(-30, 30), vy * .14 + rnd(-44, 14), add = R() < .35, al = .9, vr = rnd(-5, 5), fi = .1) }
            if (R() < dt * 34) smoke(x - cos(a0) * 30, y - sin(a0) * 30, rnd(-12, 12), rnd(-30, -6), 34, rnd(80, 110), rnd(.8, 1.4), .5)
            if (R() < dt * 70) spark(x, y, vx * .25 + rnd(-90, 90), vy * .25 + rnd(-90, 60), life = rnd(.4, .9), gv = 300)
            if (u >= 1) {
                l.dead = true; stop = if (big) .1 else .05; shake = if (big) 24.0 else 11.0; b.shake = if (big) 15.0 else 9.0; dimTo = 0.0
                snd(FxSnd.VYBUCH, if (big) 1.33 else .7); snd(FxSnd.OHEN, if (big) 1.1 else .8); if (big) snd(FxSnd.TEZKY, 1.0); explosion(x1, y1, K * (if (b.wall) .75 else 1.0)); scorch(b, x1, y1, (if (b.wall) .5 else .34) * (.7 + .5 * K)); onHit(1.0)
                if (big) { at(.13) { snd(FxSnd.VYBUCH, .6); explosion(x1 + rnd(-40, 40), y1 + rnd(-50, -20), .5) }; at(.3) { snd(FxSnd.VYBUCH, .45); explosion(x1 + rnd(-50, 50), y1 + rnd(10, 50), .42) } }
                spr(glow(0xFF9650), x1, GY, 200 * K, 640 * K, .5, sx = .13, wide = true, add = true, al = .5, rot = 0.0, layer = 1, ease = 1)
                repeat(6) { dust(b.cx + rnd(-160, 160), GY - 5, 1, 1.1) }
                repeat(if (big) 50 else 20) { at(rnd(.1, if (big) 1.8 else 1.0)) { val (fx, fy) = b.spot(hu - .14, hu + .14, hv - .14, hv + .14); flame(fx, fy, rnd(60, 100)) } }
                false
            } else true
        }
    }
}

internal fun BattleFx.flamer() {
    val b = wallT(); val d = dir; val w = if (b.wall) 190.0 else 215.0; val h = w * I.sifon.h / I.sifon.w; val (hu, hv) = b.surf(.3, .6, .45, .75); val (tx, ty) = b.P(hu, hv)
    val x0 = b.cx - d * (b.side * .5 + w * 1.05); val mx = x0 + d * w * .46; val my = GY - h + h * .42
    var age = 0.0; var on = false; var hitT = 0.0; var n = 0; dimTo = .34
    val l = light(mx, my, 300, 0, 0xFF913C); val l2 = light(tx, ty, 380, 0, 0xFF8232); val J0 = .5; val J1 = 1.8; val J2 = 2.4
    cust({ g ->
        val al = clamp(age / .3) * clamp((J2 - age) / .4); g.alpha = al
        g.at(x0 + (if (on) rnd(-1.5, 1.5) else 0.0) - d * (1 - eo(clamp(age / .35))) * 70, GY, 0.0, d < 0) { g.img(I.sifon, -w / 2, -h + 4, w, h) }
        if (age > .3 && age < J2 - .3) g.add { g.alpha = if (on) .8 else .45 * clamp((age - .3) / .25); g.blit(glow(0xFF963C), mx, my, if (on) 120 * rnd(.9, 1.1) else 60.0) }
    }, back = true) { dt ->
        age += dt; on = age > J0 && age < J1
        if (age > .3 && age < J0 && R() < dt * 30) spark(mx, my, d * rnd(20, 120), rnd(-60, 30), life = .3, w = 1.4)
        l.i = if (on) rnd(.7, 1) else max(0.0, l.i - dt * 3); l2.i = if (age > J0 + .3 && age < J1 + .2) rnd(.8, 1.15) else max(0.0, l2.i - dt * 2)
        if (on) {
            val m = dt * 58; var i = 0.0; while (i < m) { if (R() < m - i) jet(mx, my, tx + rnd(-18, 18), ty + rnd(-26, 26), 980.0, if (b.wall) .8 else 1.0); i += 1 }
            b.shake = max(b.shake, 2.0); shake = max(shake, 2.4); hitT += dt
            if (age > J0 + .25 && hitT > .25) { hitT = 0.0; n++; val (sx, sy) = b.spot(hu - .14, hu + .14, hv - .16, hv + .12); scorch(b, sx, sy, if (b.wall) .42 else .2); snd(FxSnd.OHEN, .5); onHit(min(.9, n * .25)) }
            if (R() < dt * 20) { val (fx, fy) = b.spot(hu - .16, hu + .16, hv - .2, hv + .12); flame(fx, fy, rnd(56, 92)) }
        }
        if (age > J1) { dimTo = 0.0; onHit(1.0); if (age < J1 + 1 && R() < dt * 16) { val (fx, fy) = b.spot(hu - .16, hu + .16, hv - .2, hv + .12); flame(fx, fy, rnd(50, 84)) } }
        if (age > J2 + .4) { l.dead = true; l2.dead = true; false } else true
    }
}

internal fun BattleFx.bomb() {
    val b = target; val d = dir; val wins = b.windows(); val sx = b.cx - d * b.side * .62; val ex = b.cx - d * 8; val TZ = .7; var age = 0.0; dimTo = .3
    val l = light(sx, GY, 110, .5, 0xFFAA50)
    cust({ g ->
        if (age < TZ) { val x = lerp(sx, ex, clamp(age / TZ)); g.alpha = .85; var px = x; for (i in 1..8) { val nx = lerp(x, ex, i / 8.0); g.line(px, GY - 3, nx, GY - 3 + sin(i * 2.1) * 2, 0x0E0906, 3.0); px = nx }
            g.add { val f = rnd(.7, 1.1); g.alpha = 1.0; g.blit(glow(0xFFC878), x, GY - 6, 74 * f); g.blit(glow(0xFFFAE6), x, GY - 6, 22 * f) } }
    }) { dt ->
        age += dt; val x = lerp(sx, ex, clamp(age / TZ)); l.x = x; l.y = GY - 8; l.i = rnd(.4, .7)
        repeat(2) { spark(x, GY - 6, rnd(-120, 120) - d * 60, rnd(-220, -30), 0xFFD78C, rnd(.15, .45), w = rnd(1, 2)) }
        if (R() < dt * 18) smoke(x, GY - 10, rnd(-14, 14), rnd(-40, -18), 16, rnd(46, 66), rnd(.7, 1.2), .28)
        if (age > TZ) { l.dead = true; false } else true
    }
    var pulse = 0.0; var on = true; var ended = false
    val t0 = TZ + .1
    for ((q, k) in listOf(0.0 to .55, .26 to .75, .44 to .95, .56 to 1.1)) at(t0 + q) { pulse = k; b.shake = max(b.shake, 1.5 + k * 2.5); repeat(4) { val w = wins.random(); val (x, y) = b.P(w.x, w.y); smoke(x, y, rnd(-14, 14), rnd(-50, -20), 12, rnd(46, 70), rnd(.6, 1), .3) } }
    fun c() = b.P(.5, b.gv - b.hv * .4)
    cust({ g -> if (pulse > .02) g.add { for (w in wins) { val (x, y) = b.P(w.x, w.y); val f = pulse * rnd(.85, 1.1); g.alpha = clamp(f); g.blit(glow(0xFF4614), x, y, 92 * f); g.blit(glow(0xFFAA46), x, y, 40 * f); g.blit(glow(0xFFF5D7), x, y, 15 * f) } } }) { dt -> pulse *= exp(-dt * (if (ended) 3.2 else 5.5)); on }
    at(t0 + .5) { dimTo = .6 }
    val boom = t0 + .72
    at(boom) {
        pulse = 1.5; ended = true; val (cx, cy) = c()
        for (w in wins) { val (x, y) = b.P(w.x, w.y); beams.add(FxBeam(x, y, atan2(y - cy - 30, x - cx) + rnd(-.15, .15), rnd(130, 235), rnd(16, 28), rnd(.34, .5))) }
        light(cx, cy, 380, 1.2, 0xFF782D, 2.4); shake = 6.0; b.shake = 7.0
    }
    wins.take(6).forEachIndexed { i, w -> at(boom + .05 + i * .035) {
        val (x, y) = b.P(w.x, w.y); val (cx, cy) = c(); val a = atan2(y - cy, x - cx)
        repeat(5) { spr(pick(I.fire), x, y, rnd(34, 60), 8, rnd(.35, .65), cos(a) * rnd(90, 380), sin(a) * rnd(90, 330) - 50, drag = 3.6, add = R() < .5, al = .95, vr = rnd(-5, 5), layer = 2) }
        repeat(7) { spark(x, y, cos(a) * rnd(150, 620) + rnd(-80, 80), sin(a) * rnd(150, 520) - 60) }
        spr(pick(I.boom), x, y, 26, rnd(110, 150), .3, ease = 2, fo = .5, layer = 2, vr = rnd(-1, 1)); shake = max(shake, 9.0)
    } }
    at(boom + .3) {
        val (cx, cy) = c(); stop = .06; shake = 14.0; b.shake = 13.0; dimTo = 0.0
        spr(I.boom[3], cx, cy - 20, 100, 360, .75, ease = 2, fo = .45, layer = 1, vr = .15, key = true); spr(glow(0xFF8232), cx, cy - 20, 160, 480, .7, add = true, al = .6, layer = 1, ease = 1, rot = 0.0)
        explosion(cx, cy - 6, if (b.wall) .5 else .66); onHit(1.0)
        repeat(14) { stone(cx + rnd(-50, 50), cy + rnd(-40, 40), rnd(-290, 290), rnd(-430, -120), rnd(4, 11)) }
        scorch(b, cx, cy, .42); repeat(6) { dust(cx + rnd(-150, 150), GY - 5, 1, .9) }
        repeat(44) { at(rnd(.1, 1.5)) { val w = wins.random(); val (x, y) = b.P(w.x, w.y); flame(x + rnd(-4, 4), y + 6, rnd(52, 84)); if (R() < .35) smoke(x, y - 12, rnd(0, 16), rnd(-75, -40), 26, rnd(90, 130), rnd(1.2, 2), .42) } }
    }
    at(boom + 1.4) { on = false }
}

// ── Zbraně: 0 meč, 1 krvavý meč, 2 sekera, 3 kyj, 4 kladivo, 5 ohnivá sekera, 6 drápy ──
internal fun BattleFx.slash(d: Int, kk: Double, t0: Double, kd: Int = 0, frac: Double = 1.0, to: Bld = target) = if (t0 <= 0) slash0(d, kk, kd, frac, to) else at(t0) { slash0(d, kk, kd, frac, to) }
private fun BattleFx.slash0(d: Int, kk: Double, kd: Int, frac: Double, to: Bld) {
    // kd 1 = krvavý meč, který krev táhne zpět k útočníkovi (krádež hradu); kd 7 = týž červený meč bez toku zpět
    val bl = kd == 1 || kd == 7; val im = arrayOf(I.mec, I.mecK, I.sekera, I.kyj, I.kladivo, I.sekera, I.drapy, I.mecK)[kd]; val claw = kd == 6; val fast = kd == 2 || claw; val blunt = kd == 3 || kd == 4; val hot = kd == 5
    val b = to; val s0 = src(); val (cx, cy) = b.P(.5, b.gv - b.hv * .46); val k = (if (b.wall) .62 else 1.0) * kk; val ln = 385 * k; val px = (cx - d * 212 * k).coerceIn(90.0, max(91.0, W - 90)); val py = cy + 74 * k
    val up = -70 * D; val back = -118 * D; val end = 20 * D; var age = 0.0; var a = up; var al = 0.0; var hit = false
    val hist = ArrayList<V>(); dimTo = .4
    val T1 = .24; val T2 = .46; val T3 = .52; val T4 = .665; val T5 = if (fast) .75 else .95; val T6 = if (fast) .98 else 1.32
    val l = light(px, py - 200, 260, 0, if (bl) 0xFF3C32 else if (hot) 0xFF8C3C else 0xAAC8FF)
    // Tlapa: zápěstí zaostává za paží (nápřah dozadu, švihnutí při seku), prsty se rozevřou a pak zatnou
    fun sm(p: Double, z: Double, v: Double) = clamp((v - p) / (z - p)).let { it * it * (3 - 2 * it) }
    fun wrist() = if (age < T1) lerp(.1, .3, age / T1) else if (age < T2) lerp(.3, -.55, eo((age - T1) / (T2 - T1))) else if (age < T3) -.55 - .05 * sin(T * 40) else if (age < T4) lerp(-.6, .62, ((age - T3) / (T4 - T3)).pow(1.7)) else .3 + .32 * exp(-(age - T4) * 9)
    fun curl() = if (age < T2) lerp(.2, -.3, eo(clamp(age / T2))) else if (age < T3 + .05) -.32 else if (age < T4) lerp(-.32, .5, (age - T3 - .05) / (T4 - T3 - .05)) else .28 + .22 * exp(-(age - T4) * 8)
    val nx = 18; val ny = 6; val verts = if (claw) FloatArray((nx + 1) * (ny + 1) * 2) else null
    fun paw(h: Double) {
        val wa = wrist(); val ca = curl(); var i = 0
        for (r in 0..ny) for (q in 0..nx) {
            val u = q / nx.toDouble(); val v = r / ny.toDouble(); var x = u * ln; var y = (v - .5) * h
            fun turn(pu: Double, an: Double) { val ox = pu * ln; val c = cos(an); val s = sin(an); val dx = x - ox; x = ox + dx * c - y * s; y = dx * s + y * c }
            turn(.76, ca * sm(.68, .98, u))          // prsty
            turn(.54, wa * sm(.42, .66, u))          // zápěstí
            turn(.1, wa * .16 * sm(.05, .5, u))      // předloktí trochu s ním
            verts!![i++] = x.toFloat(); verts[i++] = y.toFloat()
        }
    }
    fun tip(r: Double, an: Double = a) = V(px + d * cos(an) * r, py + sin(an) * r)
    cust({ g ->
        if (hist.isNotEmpty()) {
            val f = if (age < T4) 1.0 else clamp(1 - (age - T4) / .34); val lead = hist.last().x
            if (f > .02) {
                if (claw) for (i in 0..2) g.crescent(I.svihK, px, py, lead - i * .05, ln * (1.0 - i * .13), .9 * f * f, d < 0, false)   // tři čepele
                else g.crescent(if (bl) I.svihK else if (hot) I.svihF else I.svih, px, py, lead, ln * .97, (if (blunt) .4 else .85) * f * f, d < 0, true)
                g.add { g.at(px, py, 0.0, d < 0) { g.rot(lead); g.alpha = .4 * f; g.img(glow(if (bl) 0xFF281E else if (hot) 0xFF8C32 else 0xBED2FF), ln * .2, -ln * .16, ln * .95, ln * .32) } }
            }
        }
        if (al > .01) {
            val h = ln * im.h / im.w
            if (claw) paw(h)
            fun weapon(an: Double, q: Double) { g.alpha = clamp(q); g.at(px, py, 0.0, d < 0) { g.rot(an); if (verts != null) g.mesh(im, nx, ny, verts) else g.img(im, 0, -h / 2, ln, h) } }
            g.add { g.at(px, py, 0.0, d < 0) { g.rot(a); g.alpha = .38 * al; g.img(glow(if (bl) 0xFF1E18 else if (hot) 0xFF781E else 0x96BEFF), ln * .12, -ln * .1, ln * .95, ln * .2) } }
            for (i in 1..4) { val q = hist.getOrNull(hist.size - 1 - i * 2); if (q != null && T - q.y < .08) weapon(q.x, (.13 - .02 * i) * al) }
            weapon(a, al)
            if (age < T2 && !blunt) { val q = clamp((age - .06) / (T2 - .06)); val (x, y) = tip(lerp(ln * .2, ln * .98, q)); g.add { g.alpha = al * sin(q * PI); g.blit(glow(0xE1EBFF), x, y, 90); g.img(glow(0xFFFFFF), x - 80, y - 3, 160, 6); g.img(glow(0xFFFFFF), x - 3, y - 60, 6, 120) } }
        }
        g.alpha = 1.0
    }) { dt ->
        age += dt
        if (age < T1) { al = eo(age / T1); a = lerp(up + .25, up, al); repeat(1) { val (x, y) = tip(rnd(.1, 1) * ln); spark(x + rnd(-30, 30), y + rnd(-30, 30), rnd(-30, 30), rnd(-30, 30), 0xB4CDFF, .35, 0, rnd(1, 2)) } }
        else if (age < T2) a = lerp(up, back, eo((age - T1) / (T2 - T1)))
        else if (age < T3) a = back - .02 * sin(T * 60)
        else if (age < T4) { val u = (age - T3) / (T4 - T3); a = lerp(back, end, if (u < .5) 4 * u * u * u else 1 - (-2 * u + 2).pow(3) / 2); val pa = hist.lastOrNull()?.x ?: back; for (i in 1..6) hist.add(V(lerp(pa, a, i / 6.0), T - dt * (1 - i / 6.0))) }
        else if (age < T5) a = end + .05 * sin((age - T4) * 38) * exp(-(age - T4) * 9)
        else { al = clamp(1 - (age - T5) / (T6 - T5)); if (al > .05) repeat(3) { val (x, y) = tip(rnd(.02, 1) * ln); if (bl) spark(x, y, rnd(-20, 20) + d * 10, rnd(-90, -20), 0xC8100E, rnd(.5, 1), 260, rnd(1.6, 3)) else spark(x, y, rnd(-20, 20) + d * 10, rnd(-90, -20), pickC(0xBED2FF, 0xFFB46E), rnd(.4, .9), -60, rnd(1, 2.2)) } }
        if (hot && al > .2) { val (x, y) = tip(rnd(.55, 1.02) * ln); spr(pick(I.fire), x + rnd(-12, 12), y + rnd(-12, 12), rnd(40, 66), 6, rnd(.2, .4), vy = rnd(-90, -30), add = R() < .4, al = .9, vr = rnd(-4, 4)) }
        val (lx, ly) = tip(ln * .6); l.x = lx; l.y = ly; l.i = (if (age < T3) .45 else .8) * al; l.r = 300 * k + 80
        if (!hit && a > -30 * D && age > T3) {
            hit = true; stop = .09; shake = 20.0; b.shake = 14.0; dimTo = 0.0; flash = .1; flashC = 0xD7E4FF
            val a1 = -44 * D; val a2 = 14 * D; val rr = ln * .62
            fun q(r: Double, an: Double) = tip(r, an).let { b.inv(it.x, it.y) }
            if (blunt) {
                val (mx, my) = tip(ln * .72, -14 * D); val uv = b.inv(mx, my); repeat(3) { crack(b, uv.x, uv.y, if (b.wall) .8 else .4) }; shake = 28.0; stop = .12; b.shake = 20.0
                repeat(12) { smoke(mx + rnd(-30, 30), my + rnd(-40, 40), rnd(-150, 150), rnd(-120, 30), 44, rnd(140, 200), rnd(.9, 1.6), .85, I.dustS) }
                repeat(30) { stone(mx + rnd(-30, 30), my + rnd(-40, 40), d * rnd(-200, 360), rnd(-460, 20), rnd(4, 14)) }; repeat(5) { dust(b.cx + rnd(-.4, .4) * b.side, GY - 4, 1, 1) }
            } else {
                if (claw) for (r in listOf(.53, .71)) { val c0 = q(ln * r, a1); val cm = q(ln * r, (a1 + a2) / 2); val c1 = q(ln * r, a2); gash(b, c0, c1, cm.x - (c0.x + c1.x) / 2, cm.y - (c0.y + c1.y) / 2, 2.6, true) }
                val p0 = q(rr, a1); val pm = q(rr, (a1 + a2) / 2); val p1 = q(rr, a2); gash(b, p0, p1, pm.x - (p0.x + p1.x) / 2, pm.y - (p0.y + p1.y) / 2, if (bl) 3.2 else if (claw) 2.6 else 1.9, bl || claw)
            }
            if (bl) {
                repeat(40) { val (x, y) = tip(rr, lerp(a1, a2, R())); spark(x, y, -d * rnd(-200, 420) + rnd(-80, 80), rnd(-420, 60), pickC(0xBE0808, 0x960406, 0xE61E18), rnd(.5, 1.1), 900, rnd(2, 4.5)) }
                repeat(7) { val (x, y) = tip(rr, lerp(a1, a2, R())); spr(pick(I.blood), x, y, rnd(60, 90), rnd(140, 200), rnd(.5, .9), -d * rnd(0, 140), rnd(-120, 60), drag = 2, al = .95, vr = rnd(-2, 2), fi = .05) }
                if (kd == 1) { stream(b, s0, .3, .8, 24.0, false); at(1.2) { onHeal() } }
            }
            val (tx, ty) = tip(rr, -20 * D); light(tx, ty, 360, .9, 0xFFBE82, 5)
            repeat(40) { val an = lerp(a1, a2, R()); val (x, y) = tip(rr * rnd(.94, 1.06), an); val v = rnd(160, 820); spark(x, y, -d * sin(an) * v + rnd(-130, 130), cos(an) * v + rnd(-160, 90), if (bl) pickC(0xFF5A46, 0xFF281E, 0xFFC8B4) else pickC(0xFFEBBE, 0xFFBE64, 0xFFFFF0), rnd(.3, .9), w = rnd(1.4, 3)) }
            repeat((20 * k).toInt()) { val (x, y) = tip(rr, lerp(a1, a2, R())); stone(x, y, rnd(-120, 200) * d + rnd(-60, 60), rnd(-260, 120), rnd(4, 11) * k) }
            for (i in 0..7) { val (x, y) = tip(rr, lerp(a1, a2, i / 7.0)); smoke(x, y, rnd(-30, 60) * d, rnd(-20, 50), 26 * k, rnd(90, 130) * k, rnd(.8, 1.4), .5, I.dustS) }
            val (mx, my) = tip(rr, -18 * D); spr(glow(0xFFFAEB), mx, my, 50, 170 * k, .13, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            if (!blunt) spr(glow(0xFFFFFF), mx, my, 420 * k, 560 * k, .16, add = true, rot = if (d > 0) 1.05 else -1.05, layer = 2, ease = 1, sx = .03, wide = true, key = true)
            if (hot) { val (ex, ey) = tip(rr, -14 * D); explosion(ex, ey, if (b.wall) .3 else .42); repeat(22) { at(rnd(.05, 1)) { val (fx, fy) = b.spot(.3, .7, .25, .75); flame(fx, fy, rnd(54, 90)) } } }
            onHit(frac)
        }
        if (age > T6) { l.dead = true; false } else true
    }
}

// ── Šípy ─────────────────────────────────────────────────────────────────────
internal fun BattleFx.volley(n: Int, fire: Boolean) {
    val s = src(); val d = dir; dimTo = if (fire) .34 else .06; var hits = 0
    for (i in 0 until n) at(.05 + i * .038 + rnd(0, .05)) {
        val b = shot(i, n)
        if (i % 3 == 0) snd(FxSnd.SVIST, .8)
        val x0 = s.cx + d * rnd(-60, 140); val y0 = GY - s.s * rnd(.5, .72); val miss = i % 8 == 5; val (u, v) = b.surf(.22, .78, .2, .86); var (x1, y1) = b.P(u, v)
        if (miss) { x1 = b.cx - d * b.side * rnd(.36, .6); y1 = GY + rnd(2, 20) }
        val TF = rnd(.68, .82); val ap = rnd(60, 125); var t = 0.0; var x = x0; var y = y0; var r = 0.0; val len = rnd(88, 100); val l = if (fire) light(x, y, 130, .5, 0xFF8C37) else null
        val tx = DoubleArray(8) { x0 }; val ty = DoubleArray(8) { y0 }
        cust({ g ->
            if (!fire) g.add { g.alpha = .2; g.line(tx[0], ty[0], x, y, 0xE1D7C8, 1.6) }
            g.alpha = 1.0; g.at(x, y, r) { g.img(I.sip, -len * .9, -len * .055, len * .94, len * .11) }
            if (fire) g.add { g.alpha = .7; g.blit(glow(0xFF7823), x, y, 76 * rnd(.9, 1.1)); g.alpha = 1.0; g.blit(glow(0xFFE1A0), x, y, 22) }
        }) { dt ->
            t += dt; val e = clamp(t / TF); val px = x; val py = y; x = lerp(x0, x1, e); y = lerp(y0, y1, e) - ap * 4 * e * (1 - e) * (1 - .25 * e); if (x != px) r = atan2(y - py, x - px)
            for (q in 0 until 7) { tx[q] = tx[q + 1]; ty[q] = ty[q + 1] }; tx[7] = px; ty[7] = py
            if (l != null) { l.x = x; l.y = y; l.i = rnd(.35, .55) }
            if (fire) { for (j in 0..1) spr(pick(I.fire), lerp(px, x, j / 2.0) + rnd(-2, 2), lerp(py, y, j / 2.0) + rnd(-2, 2), rnd(22, 34), 3, rnd(.12, .32), rnd(-12, 12), rnd(-30, -4), add = R() < .4, al = .9, vr = rnd(-6, 6)); if (R() < dt * 20) spark(x, y, rnd(-50, 50), rnd(-50, 30), life = rnd(.3, .6), gv = 260, w = 1.4) }
            if (e >= 1) {
                l?.dead = true; hits++
                snd(FxSnd.SIP, if (miss) .4 else rnd(.6, .95)); if (fire && !miss) snd(FxSnd.OHEN, .75)
                if (miss) { ground.add(FxGround(x1, y1, r, len, rnd(2.4, 3.2), fire)); dust(x1, y1, 1, .6) }
                else {
                    val uv = b.inv(x1, y1); b.stuck.add(FxStuck(uv.x, uv.y, r, len, rnd(2.6, 3.6), fire)); b.shake = max(b.shake, 3.2); shake = max(shake, 3.4)
                    repeat(6) { spark(x1, y1, -cos(r) * rnd(40, 260) + rnd(-90, 90), rnd(-200, 40), if (fire) 0xFFAA50 else 0xEBDCBE, rnd(.2, .5), w = rnd(1, 2)) }; repeat(2) { stone(x1, y1, rnd(-130, 130), rnd(-190, -20), rnd(2, 5)) }; smoke(x1, y1, -cos(r) * 30, rnd(-20, 10), 14, rnd(48, 66), rnd(.5, .9), .42, I.dustS)
                    if (fire) { light(x1, y1, 150, .8, 0xFF963C, 4); spr(pick(I.boom), x1, y1, 18, 80, .26, al = .95, ease = 2, fo = .5, layer = 2); scorch(b, x1, y1, if (b.wall) .2 else .11); repeat(5) { at(rnd(.05, 1.4)) { flame(x1 + rnd(-4, 4), y1 + 4, rnd(40, 58)) } } }
                }
                onHit(if (hits >= n) 1.0 else if (cur.share > 0) (if (hits >= n * cur.share) cur.share else 0.0) else if (hits >= n * .45) .5 else 0.0); if (hits >= n) dimTo = 0.0
                false
            } else true
        }
    }
}

/** Odstřelovač: mušketa, jedna rána. */
internal fun BattleFx.snipe() {
    val b = target; val s = src(); val d = dir; val gx = s.cx + d * 10; val gy = GY - s.s * .6; val (u, v) = b.surf(.4, .6, .3, .6); val (x1, y1) = b.P(u, v); val an = atan2(y1 - gy, (x1 - gx) * d); val w = 250.0; val h = w * I.puska.h / I.puska.w
    var age = 0.0; var fired = false; var tr = 0.0; val A = .75; dimTo = .38
    fun mz(r: Double) = V(gx + d * cos(an) * r, gy + sin(an) * r)
    cust({ g ->
        val al = clamp(age / .22) * clamp((A + .95 - age) / .35); val rc = if (fired) exp(-(age - A) * 7) else 0.0; val wob = if (fired) 0.0 else sin(age * 7) * .012 * (1 - age / A)
        g.alpha = al; g.at(gx - d * (18 * rc + 26 * (1 - eo(clamp(age / .3)))), gy, 0.0, d < 0) { g.rot(an + wob - .1 * rc); g.img(I.puska, -w * .34, -h * .42, w, h) }
        if (!fired && age > .4) { val k = clamp((age - .4) / (A - .4)); val (x, y) = mz(w * .1); g.add { g.alpha = sin(k * PI) * .9; g.img(glow(0xFFF0D7), x - 60, y - h * .34 - 2.5, 120, 5); g.img(glow(0xFFFFFF), x - 2.5, y - h * .34 - 40, 5, 80) } }
        if (fired && tr < .2) { val (x, y) = mz(w * .66); val k = 1 - tr / .2; val len = hypot(x1 - x, y1 - y); g.add { g.at(x1, y1, atan2(y - y1, x - x1)) { g.alpha = k * .9; g.img(I.beam, 0, -5, len, 10); g.alpha = k * .35; g.img(I.beam, 0, -16, len, 32) } } }
    }) { dt ->
        age += dt; if (fired) tr += dt
        if (!fired && age > A) {
            fired = true; at(.04) { snd(FxSnd.SIP, .6) }; val (x, y) = mz(w * .68); flash = .05; flashC = 0xFFDCAA; stop = .06; shake = 13.0; b.shake = 11.0; dimTo = 0.0; light(x, y, 360, 1.2, 0xFFBE6E, 7)
            spr(I.boom[1], x + d * 16, y, 30, 120, .16, ease = 2, fo = .5, layer = 2, key = true); spr(glow(0xFFEBBE), x, y, 60, 190, .12, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(9) { smoke(x + d * rnd(0, 30), y + rnd(-8, 8), d * rnd(30, 190), rnd(-40, 8), 24, rnd(90, 150), rnd(.9, 1.7), .8, I.smoke) }; repeat(16) { spark(x, y, d * rnd(120, 560), rnd(-130, 110), life = rnd(.2, .5)) }
            light(x1, y1, 260, 1, 0xFFD7A0, 6); spr(glow(0xFFF5DC), x1, y1, 40, 170, .13, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(34) { val a = rnd(0, FX_TAU); val q = rnd(80, 620); spark(x1, y1, cos(a) * q * .8 - d * q * .5, sin(a) * q * .7 - 80, pickC(0xFFE6B4, 0xFFBE6E), rnd(.25, .7)) }
            repeat(18) { stone(x1 + rnd(-8, 8), y1 + rnd(-8, 8), -d * rnd(-60, 320), rnd(-360, 10), rnd(3, 10)) }; repeat(6) { smoke(x1 + rnd(-8, 8), y1 + rnd(-8, 8), -d * rnd(0, 110), rnd(-60, 20), 26, rnd(90, 130), rnd(.8, 1.3), .7, I.dustS) }
            repeat(3) { crack(b, u, v, if (b.wall) .6 else .24) }; scorch(b, x1, y1, if (b.wall) .22 else .09, cool = .9); onHit(1.0)
        }
        age < A + 1
    }
}

/** Přímý zásah (terč a těžký šíp) / Elitní zvěd (tichý šíp ze tmy). */
internal fun BattleFx.bullseye(big: Boolean) {
    val b = target; val s = src(); val d = dir; val x0 = s.cx + d * 60; val y0 = GY - s.s * (if (big) .55 else .4); val (u, v) = b.surf(.45, .56, .36, .5); val (x1, y1) = b.P(u, v); val an = atan2(y1 - y0, x1 - x0); val len = if (big) 150.0 else 104.0
    var age = 0.0; var x = x0; var y = y0; val A = if (big) .7 else .5; val F = if (big) .2 else .4; dimTo = if (big) .34 else .6
    at(A) { snd(FxSnd.SVIST) }
    cust({ g ->
        if (big && age < A + F) { val k = eo(clamp(age / .5)); val r = lerp(150, 52, k); g.add { for (i in 0..2) { g.alpha = k * (.75 - .15 * i); g.arc(x1, y1, r * (1 - .32 * i), T * 2, T * 2 + FX_TAU * (.35 + .65 * k), intArrayOf(0xFFD25A, 0xEB3C28, 0xFFF0DC)[i], 4.0 - i) }; for (i in 0..3) { val a = i * PI / 2 + T * .6; g.line(x1 + cos(a) * r * 1.05, y1 + sin(a) * r * 1.05, x1 + cos(a) * r * 1.4, y1 + sin(a) * r * 1.4, 0xFFF0DC, 2.0) } } }
        if (age < A) { val pl = eo(age / A); g.alpha = clamp(age * 5); g.at(x0 - cos(an) * 26 * pl, y0 - sin(an) * 26 * pl, an) { g.img(I.sip, -len * .9, -len * .07, len * .94, len * .14) } }
        else { g.alpha = 1.0; g.at(x, y, an) { g.img(I.sip, -len * .9, -len * .07, len * .94, len * .14); g.add { g.rot(PI); g.alpha = if (big) .8 else .35; g.img(I.beam, 10, -14, 460, 28) } } }
    }) { dt ->
        age += dt
        if (age < A) true else {
            val k = clamp((age - A) / F); x = lerp(x0, x1, k); y = lerp(y0, y1, k)
            if (k < 1) true else {
                stop = if (big) .1 else .05; shake = max(shake, if (big) 15.0 else 7.0); b.shake = if (big) 13.0 else 7.0; dimTo = 0.0; b.stuck.add(FxStuck(u, v, an, len, 3.5, false))
                light(x1, y1, if (big) 300 else 180, if (big) 1.1 else .6, 0xFFD296, 6); spr(glow(0xFFF5DC), x1, y1, 50, if (big) 210 else 110, .14, add = true, rot = 0.0, layer = 2, ease = 1)
                repeat(if (big) 40 else 18) { val a = rnd(0, FX_TAU); val q = rnd(80, 620); spark(x1, y1, cos(a) * q, sin(a) * q * .8 - 60, 0xFFE1AA, rnd(.25, .7)) }; repeat(if (big) 16 else 7) { stone(x1, y1, -d * rnd(-80, 300), rnd(-340, 10), rnd(3, 10)) }
                repeat(if (big) 6 else 3) { smoke(x1, y1, -d * rnd(0, 90), rnd(-50, 20), 24, rnd(80, 120), rnd(.8, 1.2), .6, I.dustS) }; if (big) repeat(3) { crack(b, u, v, if (b.wall) .7 else .34) }; onHit(1.0); false
            }
        }
    }
}

// ── Obléhání ─────────────────────────────────────────────────────────────────
internal fun BattleFx.hurl(t0: Double, k: Double, off: Double, frac: Double, im: Spr = I.balvan, to: Bld = target, from: V? = null) {
    val b = to; val s = src(); val d = dir
    at(t0) {
        val x0 = from?.x ?: (s.cx + d * 60); val y0 = from?.y ?: (GY - s.s * .7); val (u, v) = b.surf((.4 + off).coerceIn(.25, .7), (.56 + off).coerceIn(.3, .75), .28, .66); val (x1, y1) = b.P(u, v); val TF = .78; val ap = lerp(150, 90, k - .6); var t = 0.0; var x = x0; var y = y0; var r = rnd(0, 6); val z = 74 * k; val zh = z * im.h / im.w; val brick = im === I.cihla
        cust({ g -> g.at(x, y, r) { g.img(im, -z / 2, -zh / 2, z, zh) } }) { dt ->
            t += dt; val e = clamp(t / TF); val px = x; val py = y; x = lerp(x0, x1, e); y = lerp(y0, y1, e) - ap * 4 * e * (1 - e) * (1 - .2 * e); r += d * dt * 7
            if (R() < dt * 26) smoke(lerp(px, x, R()), lerp(py, y, R()), rnd(-10, 10), rnd(-10, 10), z * .4, z * .9, rnd(.4, .7), .28, I.dustS)
            if (e < 1) true else {
                snd(FxSnd.TEZKY, if (brick) .5 else 1.0); stop = .05 * k; shake = max(shake, 15 * k); b.shake = 13 * k; light(x1, y1, 200 * k, .5, 0xFFDCAA, 7)
                repeat((12 * k).toInt()) { smoke(x1 + rnd(-20, 20), y1 + rnd(-20, 20), -d * rnd(-40, 130) * k + rnd(-50, 50), rnd(-90, 30) * k, rnd(34, 56) * k, rnd(120, 180) * k, rnd(.8, 1.5), .75, I.dustS) }
                repeat((28 * k).toInt()) { stone(x1 + rnd(-16, 16), y1 + rnd(-16, 16), -d * rnd(-120, 360) + rnd(-60, 60), rnd(-430, 40), rnd(3, 11) * k) }; repeat((20 * k).toInt()) { spark(x1, y1, -d * rnd(-100, 420), rnd(-320, 60), 0xFFE1B4, rnd(.2, .5)) }
                repeat(4) { stone(x1, y1, -d * rnd(40, 200), rnd(-240, -60), rnd(13, 19) * k, if (brick) 0xB0482C else 0x5A544E) }
                scorch(b, x1, y1, (if (b.wall) .5 else .22) * k, cool = .01); onHit(frac); false
            }
        }
    }
}

/** Hod cihlou: cihla se vytrhne z vlastní hradby a letí na soupeře. */
internal fun BattleFx.brickThrow() {
    val w = (if (dir > 0) pw else ew).let { if (it.ready) it else src() }; val d = dir; val (u, v) = w.surf(.35, .65, .3, .6); val p = w.P(u, v); val z = 37.0; val zh = z * I.cihla.h / I.cihla.w; val A = .24; val out = V(p.x + d * 26, p.y - 12); var t = 0.0
    snd(FxSnd.KAMEN, .5); w.shake = max(w.shake, 7.0); crack(w, u, v, .5); cur.selfHit = true; onHeal()
    repeat(8) { stone(p.x, p.y, d * rnd(-60, 160), rnd(-200, 10), rnd(2, 5), 0xB0482C) }; repeat(3) { smoke(p.x, p.y, rnd(-50, 50), rnd(-40, 0), 18, rnd(60, 80), rnd(.6, .9), .6, I.dustS) }
    cust({ g -> val e = eo(clamp(t / A)); g.alpha = clamp(t * 14); g.at(lerp(p.x, out.x, e), lerp(p.y, out.y, e) + sin(t * 60) * (1 - e) * 3, -.35 * e * d) { g.img(I.cihla, -z / 2, -zh / 2, z, zh) } }) { dt -> t += dt; t < A }
    hurl(A, .5, 0.0, 1.0, I.cihla, from = out)
}
/** Válečný zápal: malá ohnivá sekera letí vzduchem a zasekne se. */
internal fun BattleFx.fireAxe() {
    val b = target; val s = src(); val d = dir; dimTo = .28
    at(.08) {
        val x0 = s.cx + d * 110; val y0 = GY - s.s * .5; val (u, v) = b.surf(.36, .6, .35, .65); val (x1, y1) = b.P(u, v); val F = .52; val w = 104.0; val h = w * I.sekera.h / I.sekera.w; var t = 0.0; var x = x0; var y = y0; var r = 0.0; val l = light(x, y, 220, .7, 0xFF8C37); snd(FxSnd.SVIST, .6)
        cust({ g -> g.add { g.alpha = .55; g.blit(glow(0xFF6E1E), x, y, 150 * rnd(.92, 1.08)) }; for (k in 3 downTo 0) { g.alpha = if (k > 0) .14 else 1.0; g.at(x - d * k * 16, y, 0.0, d < 0) { g.rot(r - k * .35); g.img(I.sekera, -w / 2, -h / 2, w, h) } } }) { dt ->
            t += dt; val e = clamp(t / F); val px = x; val py = y; x = lerp(x0, x1, e); y = lerp(y0, y1, e) - 46 * 4 * e * (1 - e); r += dt * 21; l.x = x; l.y = y
            for (j in 0..2) { val a = r + rnd(-.4, .4); spr(pick(I.fire), lerp(px, x, j / 3.0) + d * cos(a) * w * .3, lerp(py, y, j / 3.0) + sin(a) * w * .3, rnd(34, 54), 5, rnd(.18, .38), rnd(-20, 20), rnd(-70, -15), add = R() < .4, al = .9, vr = rnd(-5, 5), fi = .05) }
            if (R() < dt * 40) spark(x, y, rnd(-80, 80), rnd(-120, 20), life = rnd(.3, .6), gv = 260)
            if (e < 1) true else {
                l.dead = true; dimTo = 0.0; snd(FxSnd.KOV, .7); snd(FxSnd.OHEN, .7); stop = .04; shake = max(shake, 8.0); b.shake = 8.0; light(x1, y1, 260, .9, 0xFF963C, 4); spr(pick(I.boom), x1, y1, 30, 130, .28, al = .95, ease = 2, fo = .5, layer = 2, key = true); scorch(b, x1, y1, if (b.wall) .3 else .15)
                repeat(22) { spark(x1, y1, -d * rnd(-120, 420), rnd(-340, 80), pickC(0xFFBE5A, 0xFF8C32), rnd(.3, .7)) }; repeat(8) { stone(x1, y1, -d * rnd(-80, 240), rnd(-300, 0), rnd(3, 7)) }; gash(b, V(u - .05, v - .08), V(u + .03, v + .08), .02, 0.0, 1.6); onHit(1.0)
                repeat(14) { at(rnd(.05, 1.1)) { flame(x1 + rnd(-16, 16), y1 + rnd(-14, 10), rnd(38, 62)) } }
                var q = 0.0; cust({ g -> g.alpha = clamp((1.4 - q) / .4); g.at(x1 - d * 24, y1 - 14, 0.0, d < 0) { g.rot(.5 + sin(q * 40) * exp(-q * 8) * .14); g.img(I.sekera, -w * .5, -h / 2, w, h) } }) { d2 -> q += d2; q < 1.4 }
                false
            }
        }
    }
}

internal fun BattleFx.artillery() {
    val d = dir; val sw = if (d > 0) pw else ew; val x = sw.cx + d * 205; val w = 215.0; val h = w * I.delo.h / I.delo.w; var age = 0.0; var rec = 0.0; var n = 0; val T0 = .42; val GAP = .5; val END = T0 + GAP * 2 + .95; dimTo = .28
    cust({ g -> val k = eo(clamp(age / .4)); g.alpha = clamp(age / .3) * clamp((END - age) / .4); g.at(x - d * (34 * rec + 70 * (1 - k)), GY + 3, 0.0, d < 0) { g.rot(-.05 * rec); g.img(I.delo, -w / 2, -h, w, h) } }, back = true) { dt ->
        age += dt; rec *= exp(-dt * 6)
        if (n < 3 && age < T0 + GAP * n && R() < dt * 40) spark(x - d * w * .28, GY - h * .62, rnd(-60, 60), rnd(-160, -40), 0xFFDC96, .3, w = 1.4)
        if (n < 3 && age > T0 + GAP * n) {
            n++; rec = 1.0; val mx = x + d * w * .47; val my = GY - h * .86; shake = max(shake, 8.0); light(mx, my, 380, 1.2, 0xFFAA50, 6); spr(I.boom[n % 4], mx + d * 30, my - 4, 50, 200, .2, ease = 2, fo = .55, layer = 2, key = true); spr(glow(0xFFE1AA), mx, my, 100, 300, .14, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(9) { smoke(mx + d * rnd(0, 40), my + rnd(-10, 10), d * rnd(40, 260), rnd(-60, 10), 34, rnd(130, 210), rnd(1, 2), .85, I.smoke) }; repeat(5) { dust(x + rnd(-70, 70), GY, 1, .5) }; repeat(14) { spark(mx, my, d * rnd(150, 650), rnd(-190, 90), life = rnd(.2, .6)) }
            cannonBall(mx, my, shot(n - 1, 3), d, n / 3.0)
        }
        if (age > END - .6) dimTo = 0.0; age < END
    }
}
private fun BattleFx.cannonBall(x0: Double, y0: Double, b: Bld, d: Int, frac: Double) {
    val (u, v) = b.surf(.3, .7, .25, .68); val (x1, y1) = b.P(u, v); val F = .34; val z = 36.0; var t = 0.0; var x = x0; var y = y0
    cust({ g -> g.img(I.koule, x - z / 2, y - z / 2, z, z); g.add { g.alpha = .28; g.blit(glow(0xFF9646), x, y, z * 2.2) } }) { dt ->
        t += dt; val e = clamp(t / F); val px = x; val py = y; x = lerp(x0, x1, e); y = lerp(y0, y1, e) - 58 * 4 * e * (1 - e); smoke(lerp(px, x, R()), lerp(py, y, R()), rnd(-8, 8), rnd(-12, 4), 14, rnd(34, 48), rnd(.35, .6), .45, I.smoke)
        if (e < 1) true else { snd(FxSnd.VYBUCH, .65); snd(FxSnd.TEZKY, .7); stop = .04; shake = max(shake, 13.0); b.shake = 12.0; explosion(x1, y1, if (b.wall) .34 else .42); scorch(b, x1, y1, if (b.wall) .4 else .2); repeat(14) { stone(x1, y1, -d * rnd(-100, 340), rnd(-400, 20), rnd(4, 12)) }; repeat(5) { smoke(x1, y1, -d * rnd(-20, 120), rnd(-70, 20), 36, rnd(120, 170), rnd(.9, 1.4), .75, I.dustS) }; onHit(frac); false }
    }
}

internal fun BattleFx.ram() {
    val b = wallT(); val d = dir; val w = 240.0; val h = w * I.beran.h / I.beran.w; val edge = b.cx - d * b.side * .2; val y = GY - h * .75; var age = 0.0; var hit = false; dimTo = .25; val T0 = .4; val T1 = .9; val T2 = 1.08
    fun pos() = if (age < T0) -120 - 150 * (1 - eo(age / T0)) else if (age < T1) lerp(-120, -300, eo((age - T0) / (T1 - T0))) else if (age < T2) lerp(-300, -6, ((age - T1) / (T2 - T1)).pow(2.2)) else -6 - 46 * eo(clamp((age - T2) / .6))
    cust({ g ->
        val al = clamp(age / .25) * clamp((T2 + 1.1 - age) / .4); val x = edge + d * pos(); g.alpha = al * .6; g.oval(x - d * w / 2, GY + 4, w * .5, 9, 0)
        g.at(x, y, 0.0, d < 0) { if (age > T1 && age < T2) for (i in 3 downTo 1) { g.alpha = al * .13; g.img(I.beran, -w - i * 26, -h / 2, w, h) }; g.alpha = al; g.img(I.beran, -w, -h / 2, w, h) }
    }) { dt ->
        age += dt; if (age > T1 && age < T2 && R() < dt * 60) dust(edge + d * pos() - d * rnd(.1, .9) * w, GY - 2, 1, .5)
        if (!hit && age > T2) {
            hit = true; val ix = edge + d * 8; stop = .1; shake = 24.0; b.shake = 20.0; dimTo = 0.0; flash = .05; flashC = 0xFFE1B4; light(ix, y, 300, 1.1, 0xFFCD8C, 6); spr(glow(0xFFF0CD), ix, y, 60, 230, .14, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(14) { smoke(ix + rnd(-10, 10), y + rnd(-44, 44), rnd(-150, 150), rnd(-110, 30), 40, rnd(140, 210), rnd(.9, 1.7), .85, I.dustS) }; repeat(36) { stone(ix, y + rnd(-50, 50), d * rnd(-260, 420), rnd(-480, 20), rnd(4, 14)) }; repeat(34) { spark(ix, y + rnd(-20, 20), -d * rnd(-200, 560), rnd(-360, 160), 0xFFDCA0, rnd(.2, .6)) }
            repeat(7) { dust(b.cx + rnd(-.5, .5) * b.side, GY - 4, 1, .9) }; val uv = b.inv(ix + d * b.s * .1, y); repeat(3) { crack(b, uv.x, uv.y, .75) }; onHit(1.0)
        }
        age < T2 + 1.15
    }
}

/** Podkopání hradeb: val hlíny běží pod zemí a vyhodí hradbu zespodu. */
internal fun BattleFx.undermine() {
    val b = wallT(); val d = dir; val x0 = b.cx - d * 560; val F = .9; var age = 0.0; var hit = 0; dimTo = .15
    cust({ g -> val k = clamp(age / F); val a = clamp((2.5 - age) / .6); g.alpha = a; for (i in 0 until 14) { val q = i / 14.0; if (q > k) break; val up = eo(clamp((k - q) / .16)) * a; val z = (30 + 11 * sin(i * 2.7)) * (.6 + .7 * q); val hh = z * 1.15 * up
            g.at(lerp(x0, b.cx, q), GY + 14, 0.0, i % 2 == 1) { g.part(I.hromada, 0.0, 0.0, 1.0, max(up, .02), -z * 1.65, -hh, z * 3.3, hh) } } }, back = true) { dt ->
        age += dt
        if (age < F) { val x = lerp(x0, b.cx, age / F); shake = max(shake, 3 + age * 3); if (R() < dt * 60) stone(x + rnd(-20, 20), GY, rnd(-80, 80), rnd(-360, -140), rnd(4, 11), 0x7A5A3E); if (R() < dt * 30) dust(x + rnd(-20, 20), GY - 2, 1, .55) }
        else if (hit == 0) { hit = 1; stop = .06; shake = 18.0; b.shake = 16.0; repeat(42) { stone(b.cx + rnd(-60, 60), GY, rnd(-260, 260), rnd(-520, -140), rnd(4, 13), pickC(0x7A5A3E, 0x64503A, 0x8A8478)) }; repeat(14) { dust(b.cx + rnd(-90, 90), GY - rnd(0, 50), 1, 1.1) }; onHit(.6) }
        else if (age < F + .8) { b.shake = max(b.shake, 4.0); if (R() < dt * 20) dust(b.cx + rnd(-60, 60), GY - 3, 1, .7); if (age > F + .4 && hit == 1) { hit = 2; shake = 10.0; onHit(1.0) } }
        if (age > 1.6) dimTo = 0.0; age < 2.5
    }
}

// ── Draci: 0 oheň, 1 chaos, 2 krev ───────────────────────────────────────────
internal fun BattleFx.dragon(kd: Int) {
    val hz = when (kd) { 1 -> I.hlava.tint(0xFFB488, 0x2C0D00); 2 -> I.hlava.tint(0xE08A92, 0x16000A); 3 -> I.kostHlava; else -> I.hlava }
    val ho = when (kd) { 1 -> I.tlama.tint(0xFFC49C, 0x2C0D00); 2 -> I.tlama.tint(0xFF8A86, 0x16000A); 3 -> I.kostTlama; else -> I.tlama }
    val c1 = intArrayOf(0xFF8232, 0xFF7814, 0xFF1E1E, 0x8CE646)[kd]; val set = if (kd == 2) I.bloodFire else if (kd == 3) I.green else I.fire
    val b = target; val s0 = src(); val d = dir; val w = 800.0; val h = w * 2 / 3; val edge = if (d > 0) 0.0 else W; val base = GY + 138
    var age = 0.0; var open = 0.0; var last = 0.0; var n = 0
    val T1 = .65; val T2 = 1.05; val T3 = 1.2; val T4 = 2.2; val T5 = 2.5; val T6 = 3.1; dimTo = .58; val (hu, hv) = b.surf(.4, .6, .32, .62)
    val l = light(0, 0, 360, 0, c1); val l2 = light(b.cx, GY - 150, 470, 0, c1); var mx = edge; var my = GY - 200; var qx = 0.0; var qy = 0.0; var qr = 0.0
    fun pose() {
        val i = eo(clamp(age / T1)); val out = clamp((age - T5) / (T6 - T5)).pow(2); val rear = if (age < T1) 0.0 else if (age < T2) eo((age - T1) / (T2 - T1)) else 1 - eo(clamp((age - T2) / .16)); val lunge = if (age > T2) eo(clamp((age - T2) / .16)) * (1 - clamp((age - T4) / .4)) else 0.0
        qx = lerp(-560, -96, i) - 520 * out - 46 * rear + 54 * lunge; qy = lerp(240, 0, i) + 250 * out - 18 * rear + 10 * lunge + sin(age * 2.6) * 5; qr = -.05 * rear + .035 * lunge + sin(age * 2.1) * .012 + (if (open > .5) rnd(-.004, .004) else 0.0)
    }
    cust({ g -> val k = clamp((age - T3) / .25) * clamp((T4 + .1 - age) / .2); if (k > 0) { val (tx, ty) = b.P(hu, hv); val q = hypot(tx - mx, ty - my) * clamp((age - T3) / .5); g.add { g.at(mx, my, atan2(ty - my, tx - mx)) { g.alpha = .55 * k; g.img(glow(c1), -40, -90, q + 80, 180); g.alpha = .5 * k * rnd(.8, 1); g.img(glow(if (kd == 2) 0xFF6E64 else 0xFFC86E), -20, -34, q + 20, 68) } } } }, back = true) { age < T5 }
    if (kd == 2) stream(b, s0, 1.9, 1.3, 34.0, false)
    cust({ g ->
        g.at(edge + d * qx, base - h + qy, 0.0, d < 0) { g.c.translate(0f, h.toFloat()); g.rot(qr); g.c.translate(0f, (-h).toFloat())
            g.alpha = 1.0; if (open < 1) g.img(hz, 0, 0, w, h); if (open > 0) { g.alpha = open; g.img(ho, 0, 0, w, h) }
            g.add {
                g.alpha = .55 + .25 * sin(T * 7); g.img(glow(c1), w * .655 - 34, h * .31 - 26, 68, 52)
                val th = clamp((age - T1) / (T2 - T1)) * (if (age < T4) 1.0 else clamp(1 - (age - T4) / .35))
                if (th > 0) {
                    g.alpha = th * rnd(.7, .9); g.img(glow(c1), w * .5, h * .32, w * .3, h * .34); g.alpha = th * .8; g.img(glow(if (kd == 2) 0xFF786E else 0xFFD282), w * .6, h * .4, w * .13, h * .16)
                    if (age < T2 + .1) for (i in 0..4) { val k = i / 4.0; val f = clamp(1 - abs(k - clamp((age - T1) / (T2 - T1)) * 1.2) * 2.4); if (f > 0) { g.alpha = f * .75; g.img(glow(c1), lerp(w * .2, w * .52, k) - 70, lerp(h * .78, h * .5, k) - 60, 140, 120) } }
                }
            }
        }
        g.alpha = 1.0
    }) { dt ->
        age += dt; pose(); val c = cos(qr); val sn = sin(qr); val lx = w * .63; val ly = h * .5 - h; mx = edge + d * (qx + lx * c - ly * sn); my = base + qy + lx * sn + ly * c
        open = if (age < T2) 0.0 else if (age < T4 + .1) clamp((age - T2) / .1) else clamp(1 - (age - T4 - .1) / .14); val on = age > T3 && age < T4
        l.x = mx; l.y = my; l.i = if (on) rnd(.8, 1.15) else if (age > T1 && age < T3) clamp((age - T1) / .5) * .6 else max(0.0, l.i - dt * 3); l2.i = if (on && age > T3 + .45) rnd(.85, 1.2) else max(0.0, l2.i - dt * 1.8)
        if (age < T1) { shake = max(shake, 2.5); if (R() < dt * 20) dust(edge + d * rnd(0, 260), GY + 20, 1, .8) }
        if (age > .4 && age < T2 && R() < dt * 9) smoke(mx + d * 20, my - 60, d * rnd(10, 60), rnd(-50, -20), 18, rnd(60, 90), rnd(.8, 1.3), .5)
        if (age > T1 && age < T2) { val a = rnd(-1, 1); spark(mx + d * rnd(60, 200), my + a * 110, -d * rnd(200, 420), -a * 200, life = .28, gv = 0, w = 1.6, drag = 0) }
        if (on) {
            val (tx, ty) = b.P(hu, hv); val m = dt * 95 * (.5 + .5 * ql); var i = 0.0; while (i < m) { if (R() < m - i) jet(mx + rnd(-14, 14), my + rnd(-14, 14), tx + rnd(-34, 34), ty + rnd(-46, 56), 1500.0, 1.35, 2.3, set); i += 1 }
            shake = max(shake, 7.0)
            if (age > T3 + .45) { b.shake = max(b.shake, 6.0); last += dt; if (last > .18) { last = 0.0; n++; val (u, v) = b.surf(.3, .7, .22, .78); if (kd == 1) crack(b, u, v, if (b.wall) .7 else .4, 3.0) else { val (sx, sy) = b.P(u, v); scorch(b, sx, sy, if (b.wall) .45 else .24) }; snd(FxSnd.OHEN, .5); onHit(min(.9, n * .3)) } }
            if (kd == 1 && R() < dt * 16) { val (q, r) = b.spot(); bolt(mx, my, q, r, rnd(170, 260), .2) }
            if (R() < dt * 30) spark(mx, my, d * rnd(200, 900), rnd(-160, 160), life = rnd(.4, .9))
        }
        if (age > T3 + .5 && age < T6 && R() < dt * 28) { val (fx, fy) = b.spot(.28, .72, .2, .8); if (kd == 2) spr(pick(I.blood), fx, fy, rnd(50, 80), rnd(90, 130), rnd(.4, .7), vy = rnd(-40, 40), al = .9, vr = rnd(-2, 2), fi = .1) else flame(fx, fy, rnd(64, 110)) }
        if (age > T4) { dimTo = 0.0; onHit(1.0) }
        if (age > T6 + .2) { l.dead = true; l2.dead = true; onHeal(); false } else true
    }
}

// ── Chaos ────────────────────────────────────────────────────────────────────
/** Chaotický výbuch: chaos se nasaje do nitra stavby, na okamžik ztichne a roztrhne ji výbuch. */
internal fun BattleFx.chaosBurst() {
    val b = target; val (cx, cy) = b.P(.5, b.gv - b.hv * .45); val k0 = if (b.wall) .7 else 1.0; val T0 = .62; var age = 0.0; var boom = false; var ring = 0.0; dimTo = .6; val wins = b.windows(); val l = light(cx, cy, 460, 0, 0xFF7828)
    cust({ g ->
        if (!boom) { val k = clamp(age / T0); val z = 330 * k0 * (1 - .8 * k * k) + 30; g.add { g.alpha = .6 * k; g.blit(glow(0xFF6414), cx, cy, z * 1.7) }; g.alpha = .85 * clamp(age * 5); g.blit(I.swirl[1], cx, cy, z, z, T * 9); g.blit(I.swirl[3], cx, cy, z * .62, z * .62, -T * 13)
            g.add { g.alpha = k; g.blit(glow(0xFFF0D2), cx, cy, 24 + 74 * k * k); for (w in wins) { val (x, y) = b.P(w.x, w.y); g.alpha = k; g.blit(glow(0xFF5A14), x, y, 84 * k); g.blit(glow(0xFFF0C8), x, y, 22 * k) } } }
        else { val e = clamp(ring / .55); g.add { for (i in 0..1) { val q = clamp(e * (1 - i * .18)); g.alpha = (1 - e) * (.95 - .4 * i); g.at(cx, cy, sy = .8) { g.arc(0, 0, (50 + 430 * eo(q)) * k0, 0.0, FX_TAU, if (i == 0) 0xFFD2A0 else 0xFF7828, 14 * (1 - e) + 1) } }; val m = clamp(1 - ring / .4); g.alpha = .8 * m; g.blit(I.swirl[2], cx, cy, (160 + 420 * eo(1 - m)) * k0, (160 + 420 * eo(1 - m)) * k0, ring * 6) } }
    }) { dt ->
        age += dt
        if (!boom) {
            l.i = 1.1 * clamp(age / T0); b.shake = max(b.shake, 1 + 9 * age); shake = max(shake, 3 * age)
            repeat(3) { val a = rnd(0, FX_TAU); val q = rnd(130, 280) * k0; spark(cx + cos(a) * q, cy + sin(a) * q, -cos(a) * q * 3.4 - sin(a) * q, -sin(a) * q * 3.4 + cos(a) * q, pickC(0xFFAA46, 0xFF7828, 0xFFE6B4), .28, 0, drag = 0) }
            if (R() < dt * 26) { val a = rnd(0, FX_TAU); bolt(cx + cos(a) * rnd(110, 200), cy + sin(a) * rnd(90, 160), cx, cy, 90.0, .12) }
            if (age >= T0) {
                boom = true; stop = .12; shake = 34.0; b.shake = 22.0; flash = .2; flashC = 0xFFBE78; dimTo = 0.0; l.i = 1.7; snd(FxSnd.VYBUCH, 1.0); snd(FxSnd.TEZKY, .8)
                explosion(cx, cy, 1.15 * k0); scorch(b, cx, cy, if (b.wall) .6 else .5); for (q in all) if (q.flip == b.flip) q.shake = max(q.shake, 12.0)
                for (w in wins) { val (x, y) = b.P(w.x, w.y); beams.add(FxBeam(x, y, atan2(y - cy - 20, x - cx) + rnd(-.2, .2), rnd(170, 300), rnd(20, 34), rnd(.3, .5))) }
                for (i in 0 until 9) { val a = i / 9.0 * FX_TAU + rnd(-.2, .2); val q = rnd(170, 290) * k0; bolt(cx, cy, cx + cos(a) * q, cy + sin(a) * q * .8, rnd(130, 190), .26) }
                repeat(46) { val a = rnd(0, FX_TAU); val v = rnd(220, 900); spark(cx, cy, cos(a) * v, sin(a) * v - 120, pickC(0xFF8C28, 0xFFBE5A, 0xFFF0D2), rnd(.5, 1.2)) }; repeat(26) { stone(cx + rnd(-60, 60), cy + rnd(-60, 60), rnd(-460, 460), rnd(-620, -80), rnd(4, 14)) }
                repeat(5) { val (u, v) = b.surf(); crack(b, u, v, if (b.wall) .7 else .42, 3.4) }; repeat(7) { dust(b.cx + rnd(-170, 170), GY - 4, 1, 1.1) }; spr(glow(0xFF9650), cx, GY, 220, 820, .5, sx = .13, wide = true, add = true, al = .6, rot = 0.0, layer = 1, ease = 1)
                for (q in listOf(.16, .3, .46)) at(q) { val (x, y) = b.spot(); explosion(x, y, rnd(.34, .46)); snd(FxSnd.VYBUCH, .45); b.shake = max(b.shake, 9.0); shake = max(shake, 9.0) }
                repeat(40) { at(rnd(.1, 1.5)) { val (x, y) = b.spot(); flame(x, y, rnd(58, 98)) } }
                onHit(1.0)
            }
            true
        } else { ring += dt; l.i = max(0.0, l.i - dt * 2.6); if (ring < .9) true else { l.dead = true; false } }
    }
}

/** Nepoužitý: výboje z víru nad stavbou (dřív Chaotický výbuch) – schovaný pro novou kartu. Umí dělení na hradbu a hrad. */
internal fun BattleFx.chaosBlast() {
    val b = target; val ox = b.cx; val oy = max(70.0, GY - b.s * b.hv - 70); var age = 0.0; val TC = .7; val END = 1.8; dimTo = .55; val l = light(ox, oy, 380, 0, 0xFF8228)
    cust({ g -> val k = eo(clamp(age / TC)) * (if (age > END) clamp(1 - (age - END) / .3) else 1.0); if (k > .01) { g.add { g.alpha = .6 * k; g.blit(glow(0xFF6E14), ox, oy, 300 * k); g.alpha = .9 * k; g.blit(glow(0xFFC878), ox, oy, 110 * k) }; g.alpha = k; g.blit(I.swirl[1], ox, oy, 120 * k, 120 * k, T * 5); g.blit(I.swirl[3], ox, oy, 80 * k, 80 * k, -T * 7) } }) { dt ->
        age += dt; l.i = clamp(age / TC) * rnd(.6, .9) * (if (age > END) 0 else 1)
        if (age < TC) { if (R() < dt * 60) { val a = rnd(0, FX_TAU); val q = rnd(90, 200); spark(ox + cos(a) * q, oy + sin(a) * q, -cos(a) * q * 3, -sin(a) * q * 3, 0xFF9632, .32, 0, drag = 0) }; if (R() < dt * 9) { val a = rnd(0, FX_TAU); bolt(ox, oy, ox + cos(a) * rnd(90, 170), oy + sin(a) * rnd(60, 130), rnd(70, 110), .14) } }
        if (age > END + .4) { l.dead = true; false } else true
    }
    listOf(0.0, .15, .3, .42, .56).forEachIndexed { i, q -> at(TC + q) {
        val b = shot(i, 5)
        val (u, v) = b.surf(.28, .72, .22, .8); val (x, y) = b.P(u, v); val big = i == 4; snd(FxSnd.BLESK, if (big) .9 else .6); bolt(ox, oy, x, y, if (big) 300.0 else 230.0, if (big) .34 else .26); if (big) repeat(2) { val (p, r) = b.spot(.25, .75, .3, .85); bolt(ox, oy, p, r, 240.0, .3) }
        shake = max(shake, if (big) 16.0 else 7.0); b.shake = if (big) 13.0 else 7.0; light(x, y, if (big) 460 else 280, if (big) 1.4 else .9, 0xFF8C32, 4); stop = if (big) .06 else .02; if (big) { flash = .07; flashC = 0xFF963C }
        spr(glow(0xFFC882), x, y, 60, if (big) 300 else 170, .16, add = true, rot = 0.0, layer = 2, ease = 1); repeat(if (big) 36 else 14) { val a = rnd(0, FX_TAU); val w = rnd(80, 460); spark(x, y, cos(a) * w, sin(a) * w - 80, pickC(0xFF8C28, 0xFFBE5A)) }; repeat(if (big) 14 else 5) { stone(x, y, rnd(-220, 220), rnd(-320, -30), rnd(3, 9)) }
        crack(b, u, v, if (b.wall) .8 else if (big) .5 else .36, 3.4); if (big) explosion(x, y, .45); onHit(if (big) 1.0 else (i + 1) * (if (cur.share > 0) .2 else .18))
    } }
    at(TC + .7) { dimTo = 0.0 }
}

internal fun BattleFx.storm() {
    val es = if (target.flip) listOf(ec, ew) else listOf(pc, pw); val cx = es.sumOf { it.cx } / es.size; var age = 0.0; dimTo = .62; val l = light(cx, 40, 620, 0, 0xFF781E)
    class C(val x: Double, val y: Double, val z: Double, val i: Int, val p: Double)
    val cl = List(8) { C(cx + rnd(-330, 330), rnd(-10, 70), rnd(230, 360), it % 4, rnd(0, 6)) }; val END = 2.5
    cust({ g -> val k = clamp(age / .5) * clamp((END - age) / .5); for (c in cl) { g.alpha = .92 * k; g.blit(I.dark[c.i], c.x + sin(T * .7 + c.p) * 16, c.y, c.z, c.z * .62, sin(T * .3 + c.p) * .1) }
        g.add { for (c in cl) { g.alpha = k * max(0.0, .1 + .3 * sin(T * 6 + c.p * 3)); g.blit(I.warm[c.i], c.x + sin(T * .7 + c.p) * 16, c.y, c.z * .9, c.z * .5); g.blit(glow(0xFF6E14), c.x, c.y + 10, c.z * .7, c.z * .4) } } }) { dt ->
        age += dt; l.i = if (age < END - .5) .3 + .25 * abs(sin(T * 8)) else max(0.0, l.i - dt); if (age < END - .6 && R() < dt * 6) { val c = cl.random(); bolt(c.x, c.y, c.x + rnd(-200, 200), c.y + rnd(-20, 60), rnd(90, 140), .14) }
        if (age > END - .5) dimTo = 0.0; if (age > END + .1) { l.dead = true; false } else true
    }
    for (i in 0 until 8) at(.55 + i * .17 + rnd(0, .05)) {
        val b = shot(i, 8).let { if (cur.share > 0) it else es[if (i % 3 == 2) 1 else 0].takeIf { q -> q.ready } ?: es[0] }
        val (u, v) = b.surf(.25, .75, .12, .6); val (x, y) = b.P(u, v); val c = cl.random(); snd(FxSnd.HROM, if (i == 7) .95 else rnd(.55, .72)); bolt((x + rnd(-120, 120)).coerceIn(40.0, W - 40), c.y, x, y, rnd(230, 300), .28); stop = max(stop, .015); shake = max(shake, 9.0); b.shake = 9.0; flash = max(flash, .045); flashC = 0xFF963C; light(x, y, 320, 1.1, 0xFF8C32, 4.5)
        spr(glow(0xFFC882), x, y, 50, 190, .15, add = true, rot = 0.0, layer = 2, ease = 1); repeat(16) { val a = rnd(0, FX_TAU); val q = rnd(80, 430); spark(x, y, cos(a) * q, sin(a) * q - 90, pickC(0xFF8C28, 0xFFC86E)) }; repeat(6) { stone(x, y, rnd(-220, 220), rnd(-320, -30), rnd(3, 9)) }; crack(b, u, v, if (b.wall) .7 else .34, 3.0); onHit((i + 1) / 8.0)
    }
}

internal fun BattleFx.dart(k: Double) {
    val b = target; val s = src(); val d = dir; val x0 = s.cx + d * 120; val y0 = GY - s.s * .6; val (u, v) = b.surf(.36, .6, .3, .62); val (x1, y1) = b.P(u, v); val F = .5; var t = 0.0; var x = x0; var y = y0; dimTo = .28; val l = light(x, y, 240, .7, 0xFF8228)
    cust({ g -> val a = atan2(y1 - y0, x1 - x0); g.add { g.alpha = .6; g.blit(glow(0xFF6E14), x, y, 120); g.alpha = 1.0; g.at(x, y, a) { g.img(I.bolt[(T * 24).toInt() % 4], -190, -36, 210, 72) }; g.blit(glow(0xFFEBC8), x, y, 34) }; g.alpha = 1.0; g.blit(I.swirl[2], x, y, 48, 48, T * 20) }) { dt ->
        t += dt
        if (t < F) { val e = (t / F).pow(1.4); x = lerp(x0, x1, e); y = lerp(y0, y1, e) + sin(t * 40) * 7; l.x = x; l.y = y; if (R() < dt * 80) spark(x, y, rnd(-90, 90), rnd(-90, 90), 0xFF9632, .35, 0); true }
        else {
            snd(FxSnd.BLESK, .7); l.dead = true; dimTo = 0.0; stop = .04; shake = max(shake, 8.0); b.shake = 8.0; light(x1, y1, 300, 1.1, 0xFF8C32, 4); repeat(3) { val a = rnd(0, FX_TAU); bolt(x1, y1, x1 + cos(a) * rnd(60, 110), y1 + sin(a) * rnd(60, 110), 80.0, .2) }
            repeat(24) { val a = rnd(0, FX_TAU); val q = rnd(80, 430); spark(x1, y1, cos(a) * q, sin(a) * q - 60, pickC(0xFF8C28, 0xFFC86E)) }; repeat(9) { stone(x1, y1, rnd(-200, 120) * d, rnd(-300, -20), rnd(3, 9)) }; crack(b, u, v, if (b.wall) .7 else .36, 3.2); if (k > 1) explosion(x1, y1, .45); onHit(1.0)
            repeat((8 * k).toInt()) { val z = rnd(5, 10) * (if (k > 1) 1.25 else 1.0); val hi = rnd(-150, -60); var q = -rnd(0, .25); val (ex, ey) = s.spot(.35, .65, .35, .8); cust({ g -> if (q > 0) { val e = q * q * (3 - 2 * q); val px = lerp(x1, ex, e); val py = lerp(y1, ey, e) + hi * 4 * e * (1 - e); g.add { g.alpha = .6; g.blit(glow(0xFF8228), px, py, z * 6) }; g.alpha = 1.0; g.blit(I.balvan, px, py, z * 2.2, z * 2.2, q * 9) } }) { d2 -> q += d2 / .8; q < 1 } }
            at(1) { onHeal(); light(s.cx, GY - s.s * .4, 280, .6, 0xFF8C32, 2) }; false
        }
    }
}

/** Vzájemná zkáza: z obou hradů vytrhne chaos, uprostřed se srazí do víru a ten udeří do obou naráz. */
internal fun BattleFx.mutual() {
    val bs = listOf(pc, ec).filter { it.ready }; val mx = if (bs.size == 2) (pc.cx + ec.cx) / 2 else W / 2; val my = max(90.0, GY - 250)
    val T1 = .45; val T2 = 1.05; val T3 = 1.5; val T4 = 1.72; var age = 0.0; var met = false; var burst = false; dimTo = .62
    val lm = light(mx, my, 520, 0, 0xFF8228)
    class S(val b: Bld) { val p = b.P(.5, b.gv - b.hv * .55); val l = light(p.x, p.y, 420, 0, 0xFF781E); val w = b.windows(); var x = p.x; var y = p.y; var hit = false; val s = if (p.x < mx) 1 else -1 }
    val sides = bs.map { S(it) }
    /** Vír: snímky malovaného ohně se prolínají, každá vrstva se točí jinak rychle. */
    fun vortex(g: G, x: Double, y: Double, z: Double, al: Double, sg: Int) {
        val f = T * 14; val i = f.toInt(); val m = f - i
        g.add { g.alpha = .5 * al; g.blit(glow(0xFF6414), x, y, z * 2.5) }
        for (q in 0..2) { val zz = z * (1.15 - q * .27) * (1 + .05 * sin(T * 13 + q * 2)); val r = sg * T * (4.5 + q * 3.2) + q * 2
            g.plus = q > 0; g.alpha = al * (1 - m) * .95; g.blit(I.swirl[(i + q) % 4], x, y, zz, zz, r); g.alpha = al * m * .95; g.blit(I.swirl[(i + q + 1) % 4], x, y, zz, zz, r + .25); g.plus = false }
        g.add { g.alpha = .9 * al; g.blit(glow(0xFFDCA0), x, y, z * .75 * (1 + .08 * sin(T * 31))); g.alpha = al; g.blit(glow(0xFFFAEB), x, y, z * .3) }
    }
    /** Živý výboj: lomená čára z malovaných blesků, každých pár setin jiná. */
    fun arc(g: G, x0: Double, y0: Double, x1: Double, y1: Double, wd: Double, al: Double, seed: Int) {
        val n = 4; val tk = (T * 22).toInt() + seed; val m = T * 22 + seed - tk; val dx = x1 - x0; val dy = y1 - y0; val len = hypot(dx, dy).coerceAtLeast(1.0)
        fun off(i: Int, t: Int) = if (i == 0 || i == n) 0.0 else sin(i * 12.9 + t * 78.2).let { (it * 43758.5) % 1.0 } * len * .07
        fun pt(i: Int): V { val o = lerp(off(i, tk), off(i, tk + 1), m); return V(x0 + dx * i / n - dy / len * o, y0 + dy * i / n + dx / len * o) }
        g.add { var a = pt(0); for (i in 1..n) { val z = pt(i); val l = hypot(z.x - a.x, z.y - a.y); g.at(a.x, a.y, atan2(z.y - a.y, z.x - a.x)) { g.alpha = al * (1 - m * .5); g.img(I.bolt[(tk + i) and 3], -l * .06, -wd / 2, l * 1.12, wd); g.alpha = al * m * .7; g.img(I.bolt[(tk + i + 1) and 3], -l * .06, -wd / 2, l * 1.12, wd) }; a = z } }
    }
    // záře v oknech a pod hradem
    cust({ g -> val k = clamp(age / T2) * clamp((T4 - age) / .2); if (k > 0) g.add { for (s in sides) { g.alpha = .5 * k; g.blit(glow(0xFF6414), s.b.cx, GY + 8, s.b.s * 1.1, 70); for (w in s.w) { val (x, y) = s.b.P(w.x, w.y); g.alpha = k * rnd(.8, 1); g.blit(glow(0xFF5A14), x, y, 76 * k); g.blit(glow(0xFFE6B4), x, y, 24 * k) } } } }, back = true) { age < T4 }
    cust({ g ->
        for (s in sides) {
            if (age < T2 + .02) { val z = if (age < T1) 150 * eo(age / T1) else 150.0 - 40 * clamp((age - T1) / (T2 - T1)); vortex(g, s.x, s.y, z, clamp(age * 4), s.s); arc(g, s.p.x, s.p.y, s.x, s.y, 90.0, clamp((age - T1) * 6), s.s * 7) }
            else if (age < T3 + .05) { val k = clamp((age - T2) * 5); arc(g, s.p.x, s.p.y, mx, my, 120 + 60 * clamp((age - T2) / (T3 - T2)), k, s.s * 5); arc(g, s.p.x, s.p.y - 40, mx, my, 80.0, k * .7, s.s * 11) }
            else if (age < T4) vortex(g, s.x, s.y, 130.0, 1.0, s.s)
        }
        if (age > T2 && age < T3 + .12) { val q = (age - T2) / (T3 - T2); val z = if (q < 1) 120 + 190 * eo(clamp(q)) * (1 - .55 * clamp((q - .72) / .28)) else 140 * (1 - clamp((age - T3) / .12)); vortex(g, mx, my, z, clamp((T3 + .12 - age) / .12), 1) }
    }) { dt ->
        age += dt
        lm.i = if (age > T2 && age < T3) rnd(.8, 1.2) else max(0.0, lm.i - dt * 4)
        for (s in sides) {
            s.l.i = if (age < T4) clamp(age / T1) * rnd(.6, .9) else max(0.0, s.l.i - dt * 3)
            if (age < T4) s.b.shake = max(s.b.shake, 1 + age * 2.5)
            val px = s.x; val py = s.y
            if (age < T1) { repeat(2) { val a = rnd(0, FX_TAU); val q = rnd(90, 210); spark(s.p.x + cos(a) * q, s.p.y + sin(a) * q, -cos(a) * q * 3, -sin(a) * q * 3, pickC(0xFFAA46, 0xFF7828), .32, 0, drag = 0) }; if (R() < dt * 14) { val (x, y) = s.b.spot(); stone(x, y, (s.p.x - x) * 2, -rnd(120, 320), rnd(3, 8)) } }
            else if (age < T2) {
                val e = ((age - T1) / (T2 - T1)).let { it * it * (3 - 2 * it) }; s.x = lerp(s.p.x, mx, e); s.y = lerp(s.p.y, my, e) - sin(e * PI) * 90 * s.s * .6
                for (i in 0..2) spr(pick(I.fire), lerp(px, s.x, i / 3.0) + rnd(-14, 14), lerp(py, s.y, i / 3.0) + rnd(-14, 14), rnd(54, 92), 6, rnd(.22, .5), rnd(-30, 30), rnd(-50, 10), add = R() < .5, al = .85, vr = rnd(-5, 5), fi = .1)
                if (R() < dt * 60) spark(s.x, s.y, rnd(-140, 140), rnd(-140, 140), 0xFFB45A, rnd(.3, .6), 120)
            } else if (age < T3) { if (R() < dt * 40) { val q = R(); spr(pick(I.fire), lerp(s.p.x, mx, q) + rnd(-20, 20), lerp(s.p.y, my, q) + rnd(-20, 20), rnd(26, 46), 4, .35, (mx - s.p.x) * .5, (my - s.p.y) * .5, add = true, al = .7, vr = rnd(-6, 6)) } }
            else if (age < T4) {
                val e = ((age - T3) / (T4 - T3)).pow(1.5); s.x = lerp(mx, s.p.x, e); s.y = lerp(my, s.p.y, e)
                for (i in 0..5) spr(pick(I.fire), lerp(px, s.x, i / 6.0) + rnd(-16, 16), lerp(py, s.y, i / 6.0) + rnd(-16, 16), rnd(80, 130), 8, rnd(.2, .45), add = R() < .4, al = .9, vr = rnd(-5, 5), fi = .05, key = true)
            } else if (!s.hit) {
                s.hit = true; val (cx, cy) = s.p; stop = .09; shake = 26.0; s.b.shake = 17.0; dimTo = 0.0; snd(FxSnd.VYBUCH); flash = .1; flashC = 0xFFB46E
                explosion(cx, cy, .8); scorch(s.b, cx, cy, .4); spr(glow(0xFF9650), cx, GY, 200, 760, .5, sx = .13, wide = true, add = true, al = .6, rot = 0.0, layer = 1, ease = 1)
                for (q in listOf(.14, .27, .4)) at(q) { val (x, y) = s.b.spot(); explosion(x, y, rnd(.3, .42)); snd(FxSnd.OHEN, .5); s.b.shake = max(s.b.shake, 8.0) }
                repeat(4) { val (u, v) = s.b.surf(); crack(s.b, u, v, .42, 3.4) }; repeat(6) { dust(s.b.cx + rnd(-150, 150), GY - 4, 1, 1) }
                repeat(36) { at(rnd(.1, 1.3)) { val (x, y) = s.b.spot(); flame(x, y, rnd(56, 96)) } }
                onHit(1.0); onHeal()
            }
        }
        if (!met && age > T2) { met = true; shake = 14.0; snd(FxSnd.BLESK); flash = .06; flashC = 0xFF963C; spr(glow(0xFFEBC8), mx, my, 80, 420, .2, add = true, rot = 0.0, layer = 2, ease = 1, key = true); repeat(40) { val a = rnd(0, FX_TAU); val v = rnd(120, 620); spark(mx, my, cos(a) * v, sin(a) * v, pickC(0xFFB45A, 0xFF8228, 0xFFE6B4), rnd(.4, .9), 200) } }
        if (age > T2 && age < T3) { shake = max(shake, 4 + 6 * (age - T2)); repeat(2) { val a = rnd(0, FX_TAU); val q = rnd(120, 300); spark(mx + cos(a) * q, my + sin(a) * q, -cos(a) * q * 2.6 - sin(a) * q * 2, -sin(a) * q * 2.6 + cos(a) * q * 2, pickC(0xFF9632, 0xFFC86E), .34, 0, drag = 0) } }
        if (!burst && age > T3) { burst = true; stop = .06; shake = 16.0; snd(FxSnd.OHEN); spr(I.boom[2], mx, my, 60, 260, .3, ease = 2, fo = .5, layer = 2, key = true); spr(glow(0xFFF5DC), mx, my, 260, 40, .14, add = true, rot = 0.0, layer = 2, key = true) }
        if (age > T4 + .5) { lm.dead = true; sides.forEach { it.l.dead = true }; false } else true
    }
}

// ── Krev a temnota ───────────────────────────────────────────────────────────
internal fun BattleFx.transfer() {
    val b = target; val s = src(); val (ax, ay) = b.P(.5, b.gv - b.hv * .5); val (bx, by) = s.P(.5, s.gv - s.hv * .45); var age = 0.0; var n = 0; dimTo = .6; val l = light(ax, ay, 440, 0, 0xFF2832); val l2 = light(bx, by, 440, 0, 0x963CFF); stream(b, s, .3, 1.5, 120.0, true)
    cust({ g -> val hd = clamp((age - .3) / .95); val tl = clamp((age - 1.8) / 1.0); if (hd > 0 && tl < 1) g.add { for (i in 0 until 40) { val q = (i + .5) / 40; if (q > hd || q < tl) continue; val f = min(1.0, min((hd - q) * 9, (q - tl) * 9 + (if (tl > 0) 0 else 1))); val x = lerp(ax, bx, q); val y = lerp(ay, by, q) - sin(q * FX_TAU) * 88 * min(1.0, q * 4) + sin(q * 16 - T * 9) * 7; val z = 104 + 22 * sin(q * 23 - T * 12); g.alpha = .1 * f; g.blit(glow(0x4618AA), x, y, z * 1.35); g.alpha = .22 * f; g.blit(glow(0xBE080E), x, y, z * .72) } } }, back = true) { age < 3 }
    cust({ g -> val k = clamp(age / .4) * clamp((2.6 - age) / .5); g.add { g.alpha = .4 * k * (.8 + .2 * sin(T * 9)); g.blit(glow(0xBE1428), ax, ay, 520); g.alpha = .4 * clamp((age - 1) / .4) * clamp((2.8 - age) / .5); g.blit(glow(0x6E28E6), bx, by, 520) } }, back = true) { dt ->
        age += dt; val on = age > .35 && age < 1.8; l.i = if (age < .35) age / .35 * .9 else if (on) .75 + .25 * sin(age * 18) else max(0.0, l.i - dt * 2); l2.i = if (age > 1 && age < 2.6) .55 + .35 * sin(age * 13) else max(0.0, l2.i - dt * 2)
        if (on) { b.shake = max(b.shake, 2.6); shake = max(shake, 2.0); if (age > .5 + n * .28 && n < 5) { n++; snd(FxSnd.KREV, .5); onHit(n / 5.0); val (x, y) = b.spot(); repeat(9) { spark(x, y, rnd(-160, 160), rnd(-220, 40), 0xFF3C32, rnd(.3, .7)) }; repeat(5) { stone(x, y, rnd(-90, 90), rnd(-120, 10), rnd(2, 6)) } } }
        if (age > 1.5) onHeal(); if (age > 1.1 && age < 2.6 && R() < dt * 50) spark(bx + rnd(-100, 100), GY - rnd(0, 40), 0, rnd(-180, -60), pickC(0xAA5AFF, 0xFF465A), rnd(.6, 1.1), 0, 1.8)
        if (age > 1.9) dimTo = 0.0; if (age > 3) { l.dead = true; l2.dead = true; false } else true
    }
}
