package com.example.termiti

import android.graphics.Path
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
// BattleFxEffects2.kt – efekty karet (2/2): temnota, země, vojsko, krádeže, sabotáže
// a přiřazení efektů ke kartám ([fxOf])
// ============================================================

// ── Temnota ──────────────────────────────────────────────────────────────────
/** Náhlá smrt: smrtka s kosou. */
internal fun BattleFx.death() {
    val b = target; val d = dir; val (cx, cy) = b.P(.5, b.gv - b.hv * .5); val h = if (b.wall) 380.0 else 520.0; val w = h * I.kosa.w / I.kosa.h; val px = cx - d * (if (b.wall) 120 else 165); val py = GY + 30
    var age = 0.0; var rot = -.5; var hit = false; val T1 = .7; val T2 = 1.0; val T3 = 1.14; val T4 = 2.0; dimTo = .74; val l = light(cx, cy, 420, 0, 0xFF2828); val ex = cx - d * (if (b.wall) 150 else 255); val ey = max(90.0, cy - 130)
    cust({ g ->
        val k = clamp((age - .05) / .5) * clamp((T4 - age) / .5)
        if (k > 0) {
            val z = (if (b.wall) 300 else 400) * (.94 + .06 * eo(clamp(age))); val y = ey + z * .2 + sin(T * 1.6) * 5
            g.add { g.alpha = .16 * k; g.blit(glow(0x7896AA), ex, y, z * 1.35) }
            for (i in 0..2) { g.alpha = .55 * k; g.blit(I.dark[i], ex + sin(T * .7 + i * 2) * 18 + (i - 1) * 70, y + z * .3, z * .55, z * .42, T * .1 * (i - 1)) }
            g.at(ex, y, 0.0, d < 0) { g.alpha = k; g.img(I.smrtka, -z / 2, -z / 2, z, z); g.add { g.alpha = k * (.35 + .2 * sin(T * 9)); g.img(glow(0xFF1414), z * .09 - z * .13, -z * .25 - z * .1, z * .26, z * .2) } }
        }
    }, back = true) { age < T4 + .2 }
    cust({ g ->
        val al = clamp((age - .25) / .3) * clamp((T4 - age) / .5)
        if (al > 0) {
            if (age > T2 && age < T3 + .35) g.crescent(I.svihK, px, py, -1.28 + .36 + rot, h * .96, if (age < T3) .95 else .95 * clamp(1 - (age - T3) / .35), d < 0, false)
            g.at(px, py, 0.0, d < 0) {
                fun dr(r: Double, a: Double) { g.alpha = a; g.at(0.0, 0.0, r) { g.img(I.kosa, -w * .12, -h, w, h) } }
                if (age > T2 && age < T3) for (i in 3 downTo 1) dr(rot - i * .09, al * .16)
                dr(rot, al); g.rot(rot); g.add { g.alpha = al * (.3 + .12 * sin(T * 9)); g.img(glow(0xFF1E1E), w * .05, -h * 1.04, w * .95, h * .3) }
            }
        }
    }) { dt ->
        age += dt; rot = if (age < T1) -.5 else if (age < T2) lerp(-.5, -.86, eo((age - T1) / (T2 - T1))) else if (age < T3) lerp(-.86, .62, ((age - T2) / (T3 - T2)).pow(1.6)) else .62 + .03 * sin((age - T3) * 30) * exp(-(age - T3) * 7)
        l.i = if (age < T3) .35 * clamp(age / .6) else max(0.0, l.i - dt * 1.2)
        if (!hit && rot > .2) {
            hit = true; stop = .13; shake = 18.0; b.shake = 15.0; l.i = 1.5; flash = .07; flashC = 0xFF3C3C; dimTo = .35
            val p0 = b.inv(cx - d * b.side * .2, cy - b.s * .28); val p1 = b.inv(cx + d * b.side * .18, cy + b.s * .22); gash(b, p0, p1, .05, -.03, 3.4, true)
            repeat(46) { val k = R(); spark(lerp(cx - d * b.side * .2, cx + d * b.side * .18, k), lerp(cy - b.s * .28, cy + b.s * .22, k), d * rnd(-100, 460), rnd(-200, 320), pickC(0xFF3228, 0xFF8C6E, 0xC80A0A), rnd(.4, 1)) }; repeat(22) { stone(cx + rnd(-60, 60), cy + rnd(-80, 80), rnd(-200, 260) * d, rnd(-340, 60), rnd(4, 12)) }
            onHit(1.0)
            repeat(14) { at(rnd(.1, 1)) { val (x, y) = b.spot(.25, .75, .2, .8); spr(pick(I.violet), x, y, rnd(60, 90), rnd(90, 130), rnd(.8, 1.3), rnd(-20, 20), rnd(-150, -80), add = true, al = .75, rot = rnd(-.3, .3), vr = rnd(-.4, .4), fi = .2, sx = .6) } }
        }
        if (age > T4 - .4) dimTo = 0.0; if (age > T4 + .6) { l.dead = true; false } else true
    }
}

/** Úder kolosu: kamenná pěst z nebe. */
internal fun BattleFx.colossus() {
    val b = target; val d = dir; val w = if (b.wall) 250.0 else 330.0; val h = w * I.pest.h / I.pest.w; val x = b.cx; var age = 0.0; var hit = false; val T1 = .7; val T2 = .88; val T3 = 1.55; val T4 = 2.3; dimTo = .5; val low = GY - (if (b.wall) 10 else 60); val l = light(x, GY - 40, 560, 0, 0x5AF0E1)
    fun bot() = if (age < T1) lerp(-30, 70, eo(age / T1)) else if (age < T2) lerp(70, low, ((age - T1) / (T2 - T1)).pow(2.4)) else if (age < T3) low else lerp(low, -60, ((age - T3) / (T4 - T3)).pow(1.7))
    cust({ g -> val k = if (age < T2) clamp(age / T2) else clamp((T3 + .4 - age) / .4); g.alpha = .75 * k; g.oval(x, GY + 8, lerp(60, w * .62, k), lerp(6, 26, k), 0)
        if (hit) { val a = clamp((T4 + .5 - age) / 1.0); val e = eo(clamp((age - T2) / .25)); g.add { for (f in listOf(false, true)) g.at(x, GY + 18, 0.0, f) { g.alpha = a * .95; g.part(I.cyan, 0.0, 0.0, max(.02, e), 1.0, -60, -46, 460 * e, 92) } } } }, back = true) { age < T4 + .6 }
    cust({ g -> if (age < T4) { val y = bot(); g.at(x, y, 0.0, d < 0) { if (age > T1 && age < T2) for (i in 3 downTo 1) { g.alpha = .14; g.img(I.pest, -w / 2, -h - i * 46, w, h) }; g.alpha = 1.0; g.img(I.pest, -w / 2, -h, w, h); g.add { g.alpha = .3 + .12 * sin(T * 9); g.img(glow(0x46EBDC), -w * .4, -h * .62, w * .8, h * .5) } } } }) { dt ->
        age += dt; l.i = if (age < T2) .25 else max(0.0, l.i - dt * .9); if (age < T1) { shake = max(shake, 2.0); if (R() < dt * 30) stone(x + rnd(-w * .4, w * .4), bot() - 20, rnd(-20, 20), rnd(20, 120), rnd(2, 6)) }
        if (!hit && age > T2) {
            hit = true; stop = .15; shake = 32.0; b.shake = 20.0; dimTo = .1; flash = .08; flashC = 0xBEFFF5; l.i = 1.5; spr(glow(0xBEFFF5), x, low, 160, 520, .18, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(22) { val a = rnd(-PI, 0); smoke(x + rnd(-110, 110), GY - rnd(0, 40), cos(a) * rnd(120, 420), sin(a) * rnd(20, 150), 60, rnd(170, 260), rnd(1.1, 2), .85, I.dustS) }; repeat(50) { stone(x + rnd(-130, 130), GY - rnd(0, 120), rnd(-480, 480), rnd(-640, -80), rnd(5, 17)) }; repeat(40) { spark(x + rnd(-120, 120), GY - rnd(0, 60), rnd(-560, 560), rnd(-520, -40), pickC(0x6EFFEB, 0xC8FFFA)) }
            for (q in all) if (q.flip == b.flip) q.shake = 18.0
            onHit(1.0)
        }
        if (age > T3) dimTo = 0.0; if (age > T4 + .6) { l.dead = true; false } else true
    }
}

/** Démon: pařát z trhliny sevře stavbu. */
internal fun BattleFx.demon() {
    val b = target; val d = dir; val h = if (b.wall) 300.0 else 430.0; val w = h * I.sparn.w / I.sparn.h; val x = b.cx - d * (if (b.wall) 88 else 150); var age = 0.0; var hit = 0; val T1 = .4; val T2 = .95; val T3 = 1.25; val T4 = 1.42; val T5 = 2.2; val T6 = 2.7; dimTo = .55; val l = light(b.cx - d * 60, GY, 480, 0, 0xFF5A19)
    fun up() = if (age < T1) 0.0 else if (age < T2) eo((age - T1) / (T2 - T1)) else if (age < T5) 1.0 else 1 - clamp((age - T5) / (T6 - T5)).pow(1.6)
    fun rt() = if (age < T2) -.22 else if (age < T3) lerp(-.22, -.3, eo((age - T2) / (T3 - T2))) else if (age < T4) lerp(-.3, .3, ((age - T3) / (T4 - T3)).pow(2)) else .3 + .02 * sin(age * 34) * (if (age < T5) 1 else 0)
    cust({ g -> val k = eo(clamp(age / T1)); val a = clamp((T6 + .5 - age) / .5); g.at(b.cx - d * 70, GY + 14) { g.alpha = a; g.img(I.trhlina, -230 * k, -38, 460 * k, 78); g.add { g.alpha = a * .6; g.img(I.trhlina, -230 * k, -38, 460 * k, 78); g.alpha = a * .5 * k; g.img(glow(0xFF5A14), -260, -46, 520, 92) } } }, back = true) { age < T6 + .5 }
    cust({ g -> val u = up(); if (u > .01) { g.c.save(); g.c.clipRect(-200f, -200f, (W + 200).toFloat(), (GY + 14).toFloat()); g.at(x, GY + 24 + (1 - u) * h, 0.0, d < 0) { g.rot(rt()); g.alpha = 1.0; g.img(I.sparn, -w * .42, -h, w, h); g.add { g.alpha = .4 + .12 * sin(T * 8); g.img(I.sparn, -w * .42, -h, w, h); g.alpha = .4; g.img(glow(0xFF5014), -w * .5, -h * .55, w, h * .6) } }; g.c.restore() } }) { dt ->
        age += dt; l.i = if (age < T4) clamp(age / T1) * rnd(.6, .85) else max(if (age < T5) .6 else 0.0, l.i - dt)
        if (age < T6 && R() < dt * 40) flame(b.cx - d * rnd(-40, 190), GY + 16, rnd(50, 100))
        if (age < T2) { shake = max(shake, 4.0); if (R() < dt * 40) stone(x + rnd(-70, 90), GY, rnd(-120, 120), rnd(-380, -120), rnd(3, 10)); if (R() < dt * 20) dust(x + rnd(-80, 80), GY, 1, .7) }
        if (age > T1 && age < T6 && R() < dt * 30) spark(x + rnd(-60, 60), GY - rnd(0, h * .7), rnd(-40, 40), rnd(-180, -60), 0xFF8232, gv = -40)
        if (hit == 0 && age > T4) { hit = 1; stop = .1; shake = 20.0; b.shake = 16.0; l.i = 1.5; val (cx, cy) = b.P(.5, b.gv - b.hv * .55); explosion(cx, cy, if (b.wall) .5 else .7); scorch(b, cx, cy, .4); onHit(.65) }
        if (hit > 0 && age < T5) { b.shake = max(b.shake, 5.0); if (R() < dt * 24) { val (fx, fy) = b.spot(.25, .75, .2, .85); flame(fx, fy, rnd(60, 100)) }; if (R() < dt * 20) { val (sx, sy) = b.spot(); stone(sx, sy, rnd(-90, 90), rnd(-120, 20), rnd(3, 9)) }; if (age > T4 + .4 && hit == 1) { hit = 2; shake = 12.0; onHit(1.0) } }
        if (age > T5) dimTo = 0.0; if (age > T6 + .5) { l.dead = true; false } else true
    }
}

internal fun BattleFx.poison() {
    val b = target; val s = src(); val d = dir; val x0 = s.cx + d * 70; val y0 = GY - s.s * .66; val (u, v) = b.surf(.4, .6, .3, .55); val (x1, y1) = b.P(u, v); val F = .75; var t = 0.0; var x = x0; var y = y0; var rot = 0.0; var hit = 0; dimTo = .3; val l = light(x, y, 200, .5, 0x78FF3C)
    cust({ g -> if (t < F) { val z = 58.0; val zh = z * I.banka.h / I.banka.w; g.add { g.alpha = .5; g.blit(glow(0x78FF3C), x, y, 130) }; g.alpha = 1.0; g.at(x, y, rot) { g.img(I.banka, -z / 2, -zh / 2, z, zh) } } }) { dt ->
        t += dt
        if (t < F) { val e = t / F; x = lerp(x0, x1, e); y = lerp(y0, y1, e) - 130 * 4 * e * (1 - e); rot += d * dt * 8; l.x = x; l.y = y; if (R() < dt * 30) spark(x, y, rnd(-30, 30), rnd(-30, 50), 0x8CFF50, .5, 260, 1.6); true }
        else {
            if (hit == 0) { hit = 1; l.r = 430.0; l.x = x1; l.y = y1; l.i = .7; dimTo = .2; b.shake = 7.0; shake = max(shake, 6.0); repeat(24) { spark(x1, y1, rnd(-320, 320), rnd(-360, 60), pickC(0x96FF5A, 0xD2FFBE), rnd(.3, .7)) }; repeat(12) { smoke(x1 + rnd(-20, 20), y1 + rnd(-20, 20), rnd(-120, 120), rnd(-110, 60), 40, rnd(150, 220), rnd(1.2, 2.2), .8, I.green, ay = -10) }; repeat(4) { val (sx, sy) = b.spot((u - .16).coerceIn(.2, .8), (u + .16).coerceIn(.2, .8), v - .12, v + .2); scorch(b, sx, sy, if (b.wall) .5 else .3, slime, .01) }; onHit(.5) }
            val a = t - F; l.i = if (a < 1.6) .34 + .08 * sin(T * 7) else max(0.0, l.i - dt)
            if (a < 1.6) { if (R() < dt * 24) { val (q, w) = b.spot(.25, .75, v, .9); spark(q, w, rnd(-8, 8), rnd(10, 60), 0x78F03C, rnd(.6, 1), 180, rnd(2, 4), 1.5) }; if (R() < dt * 11) { val (q, w) = b.spot(.2, .8, .2, .85); smoke(q, w, rnd(-12, 12), rnd(-70, -30), 20, rnd(80, 130), rnd(1, 1.8), .6, I.green) } }
            if (a > .8 && hit == 1) { hit = 2; b.shake = 4.0; onHit(1.0) }
            if (a > 1.5) dimTo = 0.0; if (a > 2) { l.dead = true; false } else true
        }
    }
}

internal fun BattleFx.vampire() {
    val b = target; val s = src(); val d = dir; val n = if (ql < .7) 12 else 20; dimTo = .55; val (ax, ay) = b.P(.5, b.gv - b.hv * .55); val (bx, by) = s.P(.5, s.gv - s.hv * .6); val l = light(ax, ay, 420, 0, 0xFF2832); var g0 = 0.0; var h = 0
    for (i in 0 until n) {
        val ph = rnd(0, FX_TAU); val rr = rnd(60, 150) * (if (b.wall) .6 else 1.0); val z = rnd(44, 78); val fl = rnd(13, 19); val ox = rnd(-60, 60); val oy = rnd(-90, 70); val hi = rnd(-120, 30); var t = -(i * .03 + rnd(0, .06)); var x = bx; var y = by; var px = bx; val zh = z * I.netopyr.h / I.netopyr.w
        cust({ g -> if (t > 0 && t < 2.5) { val f = sin(t * fl + ph); val a = clamp(t * 5) * clamp((2.5 - t) * 5); val fed = t > 1.6; g.alpha = a; g.at(x, y, sx = if (x >= px) 1.0 else -1.0, sy = .62 + .42 * f) { g.img(I.netopyr, -z / 2, -zh * .62, z, zh) }; g.add { g.alpha = a * (if (fed) .6 else .28); g.blit(glow(0xFF1E28), x, y, if (fed) z * 1.1 else z * .55) } } }, back = i > n * .75) { dt ->
            t += dt
            if (t > 0) {
                px = x
                if (t < .8) { val e = t / .8; val q = e * e * (3 - 2 * e); x = lerp(bx, ax + cos(ph) * rr, q) + ox * sin(PI * q); y = lerp(by, ay + sin(ph) * rr * .8, q) + (hi + oy) * sin(PI * q) + sin(t * 9 + ph) * 10 }
                else if (t < 1.6) { val an = ph + (t - .8) * 5.6 * d; val q = rr * (1 - .45 * sin((t - .8) / .8 * PI)); x = ax + cos(an) * q; y = ay + sin(an) * q * .8; if (R() < dt * 3.5) { val (sx, sy) = b.spot(); spark(sx, sy, rnd(-120, 120), rnd(-160, 20), 0xFF3232, .4); spr(pick(I.blood), sx, sy, 26, 70, .3, al = .9) } }
                else { val e = clamp((t - 1.6) / .88); val q = e * e * (3 - 2 * e); val an = ph + 4.5 * d; x = lerp(ax + cos(an) * rr, bx, q) + ox * sin(PI * q); y = lerp(ay + sin(an) * rr * .8, by, q) + (hi - oy) * sin(PI * q) + sin(t * 9 + ph) * 10; if (R() < dt * 8) spark(x, y, rnd(-20, 20), rnd(0, 40), 0xC80E14, .5, 260, 1.8) }
            }
            t < 2.55
        }
    }
    cust { dt -> g0 += dt; val on = g0 > .85 && g0 < 1.9; l.i = if (on) .6 + .25 * sin(g0 * 15) else max(0.0, l.i - dt * 1.6); if (on) b.shake = max(b.shake, 2.2); if (g0 > 1 + h * .3 && h < 3) { h++; onHit(h / 3.0) }; if (g0 > 2.3 && h == 3) { h = 4; onHeal(); light(bx, by, 360, .8, 0xFF323C, 1.6); dimTo = 0.0 }; if (g0 > 3.1) { l.dead = true; false } else true }
}

internal fun BattleFx.curse() {
    val b = target; val (cx, cy) = b.P(.5, b.gv - b.hv * .5); val r0 = if (b.wall) 110.0 else 190.0; var age = 0.0; var hit = false; val T1 = 1.2; dimTo = .6; val l = light(cx, cy, 460, 0, 0x963CFF)
    val dia = Path().apply { moveTo(0f, -13f); lineTo(9f, 0f); lineTo(0f, 13f); lineTo(-9f, 0f); close() }
    fun ring(g: G, front: Boolean) {
        val k = eo(clamp(age / .4)) * clamp((2.3 - age) / .4); if (k <= 0) return
        val sq = if (age < T1) 1 - .25 * (age / T1).pow(3) else .75
        g.add { g.alpha = .75 * k; for ((r, w) in listOf(1.0 to 6.0, .86 to 3.0)) g.arc(cx, GY + 4, r0 * 1.25 * r * sq, if (front) 0.0 else PI, if (front) PI else FX_TAU, 0xA050FF, w * .6, .2)
            for (i in 0 until 14) { val a = i / 14.0 * FX_TAU + T * .5; if ((sin(a) > 0) != front) continue; g.at(cx + cos(a) * r0 * 1.16 * sq, GY + 4 + sin(a) * r0 * 1.16 * sq * .2, a, sy = .35) { g.alpha = .8 * k; g.path(dia, 0xC896FF) } } }
    }
    cust({ ring(it, false) }, back = true) { age < 2.4 }
    for (i in 0..6) { val ph = i / 7.0 * FX_TAU; val hh = rnd(.15, .85); cust({ g -> val k = clamp(age / .4) * clamp((T1 + .25 - age) / .25); if (k > 0) { val q = age / T1; val an = ph + age * 3.6 + q * q * 4; val r = r0 * (1.1 - .75 * clamp(q).pow(3)); val z = sin(an); val x = cx + cos(an) * r; val y = GY - b.s * b.hv * hh * .9 + z * 22 - 20 * sin(age * 3 + ph); g.alpha = k * (if (z > 0) 1.0 else .35); g.blit(I.violet[i % 4], x, y, 78, 130, cos(an) * -1.2); g.add { g.alpha = k * (if (z > 0) .8 else .3); g.blit(I.violet[(i + 1) % 4], x, y, 52, 100, cos(an) * -1.2); g.blit(glow(0xBE78FF), x, y, 40) } } }) { age < T1 + .3 } }
    cust({ ring(it, true) }) { dt ->
        age += dt; l.i = if (age < T1) .2 + .6 * clamp(age / T1) else max(0.0, l.i - dt * 1.3); if (age < T1 && R() < dt * 30) { val a = rnd(0, FX_TAU); spark(cx + cos(a) * r0 * 1.2, GY + sin(a) * 30, 0, rnd(-200, -80), 0xAA64FF, rnd(.5, 1), 0) }
        if (!hit && age > T1) { hit = true; stop = .08; shake = 10.0; b.shake = 11.0; l.i = 1.4; flash = .05; flashC = 0xAA64FF; dimTo = .15; spr(glow(0xDCB4FF), cx, cy, 380, 60, .2, add = true, rot = 0.0, layer = 2, key = true); repeat(30) { val a = rnd(0, FX_TAU); val q = rnd(120, 460); spark(cx, cy, cos(a) * q, sin(a) * q - 60, pickC(0xB46EFF, 0xE6C8FF)) }; repeat(9) { smoke(cx + rnd(-50, 50), cy + rnd(-70, 70), rnd(-60, 60), rnd(-90, -20), 40, rnd(150, 210), rnd(1.1, 1.9), .7, I.violetSmoke) }; repeat(3) { val (x, y) = b.spot(); scorch(b, x, y, if (b.wall) .5 else .3, cool = .01) }; onHit(1.0) }
        if (age > 1.8) dimTo = 0.0; if (age > 2.5) { l.dead = true; false } else true
    }
}

internal fun BattleFx.darkmage() {
    val b = target; val s0 = src(); val ox = b.cx; val oy = 96.0; var age = 0.0; val E = 2.9; var sx = false; dimTo = .68; val l = light(ox, oy, 620, 0, 0xFF781E)
    val dia = Path().apply { moveTo(0f, -16f); lineTo(9f, 0f); lineTo(0f, 16f); lineTo(-9f, 0f); close() }
    val tri = Path().apply { for (t in 0..1) { for (i in 0..3) { val a = i / 3.0 * FX_TAU + t * PI; val x = (cos(a) * 195).toFloat(); val y = (sin(a) * 195).toFloat(); if (i == 0) moveTo(x, y) else lineTo(x, y) } } }
    cust({ g -> val k = eo(clamp(age / .6)) * clamp((E - age) / .5); if (k > 0) g.add { g.at(ox, oy, sy = .34) { g.alpha = k; g.img(glow(0xFF6414), -330, -330, 660, 660); g.alpha = .9 * k
        g.arc(0, 0, 250 * k, 0.0, FX_TAU, 0xFF8C32, 8.0); g.arc(0, 0, 205 * k, 0.0, FX_TAU, 0xFF8C32, 4.0); g.arc(0, 0, 120 * k, 0.0, FX_TAU, 0xFF8C32, 5.0)
        for (i in 0 until 12) g.at(cos(i / 12.0 * FX_TAU + T * .5) * 228 * k, sin(i / 12.0 * FX_TAU + T * .5) * 228 * k, i / 12.0 * FX_TAU + T * .5) { g.path(dia, 0xFFBE6E) }
        g.at(0.0, 0.0, -T * .8, sx = k, sy = k) { g.alpha = .7 * k; g.path(tri, 0xFFA046, 3.0) } } } }, back = true) { age < E }
    for (i in 0..10) {
        val big = i == 10; val x0 = if (big) ox else ox + rnd(-190, 190); val (u, v) = if (big) b.surf(.45, .55, .4, .55) else b.surf(.22, .78, .14, .75); val (tx, ty) = b.P(u, v); val w = if (big) 58.0 else rnd(26, 38); val h = w * I.obsidian.h / I.obsidian.w; var t = -(.65 + i * .12 + rnd(0, .04)); var st = 0.0
        cust({ g ->
            if (t < -.45) return@cust
            if (t < 0) { val k = clamp((t + .45) / .35); g.alpha = k; g.img(I.obsidian, x0 - w / 2, oy + 20 - (1 - k) * 40 - h * .6, w, h); g.add { g.alpha = .6 * k; g.blit(glow(0xFF781E), x0, oy + 20, 90) } }
            else { val e = clamp(t / .18).pow(1.5); val x = lerp(x0, tx, e); val y = lerp(oy + 20, ty, e); val a = atan2(ty - oy - 20, tx - x0) - PI / 2; g.alpha = if (st > 0) clamp((1.4 - st) / .4) else 1.0; g.at(x, y, a) { g.img(I.obsidian, -w / 2, -h * .92, w, h); if (st == 0.0) g.add { g.rot(-PI / 2); g.alpha = .7; g.img(I.beam, 20, -18, 300, 36) } }; if (st > 0) g.add { g.alpha = .5 * clamp((1.4 - st) / .8); g.blit(glow(0xFF781E), x, y, 110) } }
        }) { dt ->
            t += dt
            if (st > 0) { st += dt; st < 1.4 } else {
                if (t > .18) { st = .001; stop = max(stop, if (big) .1 else .015); shake = max(shake, if (big) 22.0 else 8.0); b.shake = if (big) 16.0 else 8.0; light(tx, ty, if (big) 520 else 240, if (big) 1.5 else .8, 0xFF8C32, 4.5); repeat(if (big) 40 else 12) { val q = rnd(0, FX_TAU); val z = rnd(80, 480); spark(tx, ty, cos(q) * z, sin(q) * z - 80, pickC(0xFF963C, 0xFFD282)) }; repeat(if (big) 18 else 5) { stone(tx, ty, rnd(-240, 240), rnd(-340, -20), rnd(3, 10)) }; crack(b, u, v, if (b.wall) .7 else if (big) .55 else .3, 3.6); if (big) { explosion(tx, ty, .55); flash = .05; flashC = 0xFF963C }; onHit(if (big) 1.0 else (i + 1) * .06) }
                true
            }
        }
    }
    cust { dt -> age += dt; l.i = if (age < E - .5) clamp(age / .6) * rnd(.4, .6) else max(0.0, l.i - dt * 2); if (age < .7 && R() < dt * 50) { val a = rnd(0, FX_TAU); spark(ox + cos(a) * 300, oy + sin(a) * 100, -cos(a) * 500, -sin(a) * 170, 0xFF963C, .5, 0, drag = 0) }; if (age > 2.3 && !sx) { sx = true; stream(b, s0, 0.0, .7, 40.0, false); steal(listOf(0 to 3, 1 to 3, 2 to 3), .06, ""); at(1) { onHeal() } }; if (age > E - .4) dimTo = 0.0; if (age > E + .5) { l.dead = true; false } else true }
}

// ── Země a vojsko ────────────────────────────────────────────────────────────
internal fun BattleFx.quake() {
    val b = target; val d = dir; val x0 = src().cx + d * 210; val x1 = b.cx - d * 20; val F = .75; var age = 0.0; var n = 0; dimTo = .3; val es = all.filter { it.flip == b.flip && it.ready }; val l = light(x0, GY, 220, 0, 0xFF6E1E)
    cust({ g -> val k = eo(clamp(age / F)); val al = clamp((2.5 - age) / .7); val full = abs(x1 - x0) + 120; g.at(x0, GY + 26, 0.0, d < 0) { g.alpha = al; g.part(I.trhlina, 0.0, 0.0, max(.02, k), 1.0, -30, -52, full * k, 104); g.add { g.alpha = al * (.45 + .2 * sin(T * 13)); g.part(I.trhlina, 0.0, 0.0, max(.02, k), 1.0, -30, -52, full * k, 104) } } }, back = true) { dt ->
        age += dt; val k = clamp(age / F); val fx = lerp(x0, x1, eo(k)); l.x = fx; l.y = GY; l.i = if (age < 1.7) .8 else max(0.0, l.i - dt); shake = max(shake, if (age < F) 5 + k * 6 else if (age < 1.6) 9.0 else 0.0)
        if (age < F) { if (R() < dt * 40) stone(fx + rnd(-60, 30), GY, rnd(-70, 70), rnd(-320, -90), rnd(3, 9)); if (R() < dt * 24) dust(fx + rnd(-40, 30), GY - 2, 1, .6); if (R() < dt * 30) spark(fx, GY, rnd(-60, 60), rnd(-340, -120), 0xFF8C32) }
        else if (age < 1.6) { es.forEach { it.shake = max(it.shake, 9.0) }; if (R() < dt * 26 && es.isNotEmpty()) { val (x, y) = es.random().spot(.2, .8, .15, .9); stone(x, y, rnd(-80, 80), rnd(-60, 30), rnd(3, 9)); smoke(x, y, rnd(-30, 30), rnd(-10, 40), 18, rnd(60, 90), rnd(.6, 1), .5, I.dustS) }; if (R() < dt * 22) dust(b.cx + rnd(-.5, .5) * b.side, GY - 3, 1, .9); if (age > F + .05 + n * .25 && n < 3) { n++; stop = .03; shake = 16.0; onHit(n / 3.0); repeat(12) { stone(x1 + rnd(-120, 120), GY, rnd(-160, 160), rnd(-420, -120), rnd(4, 11)) } } }
        if (age > 1.7) dimTo = 0.0; if (age > 2.5) { l.dead = true; false } else true
    }
}

/** Běžící vojsko: obrázek po svislých proužcích, každý se houpe jinak. */
private fun BattleFx.drawArmy(g: G, x: Double, y: Double, w: Double, al: Double, ph: Double, flip: Boolean, amp: Double) {
    val n = 26; val dw = w / n; val h = w * I.armada.h / I.armada.w
    g.at(x, y, 0.0, flip) { g.alpha = al; for (i in 0 until n) { val o = sin(ph * 13 + i * .55) * amp; g.part(I.armada, i / n.toDouble(), 0.0, (i + 1) / n.toDouble(), 1.0, -w / 2 + i * dw, -h + min(0.0, o) - abs(o) * .2, dw + .8, h) } }
}
internal fun BattleFx.charge(rows: Int, torch: Boolean) {
    val b = target; val d = dir; val xe = b.cx - d * (if (b.wall) 150.0 else b.side * .5 + 90); val x0 = (if (d > 0) pw else ew).cx + d * 40; var age = 0.0; var h = 0; dimTo = .3; val R1 = 1.0; val E = 2.3; val l = light(xe, GY - 60, 320, 0, if (torch) 0xFF8C3C else 0xFFC896)
    for (row in rows - 1 downTo 0) {
        val del = row * .2; val yy = GY + (if (row == 0) 26 else 6); val w = (if (rows > 1) 430.0 else 340.0) * (if (row > 0) .86 else 1.0)
        cust({ g ->
            val a = age - del; val q = clamp(a / R1); val e = if (q < 1) q * q * (1.6 - .6 * q) else 1.0; val x = lerp(x0 - d * 160, xe, e) + (if (q >= 1) sin(T * 22 + del * 9) * 5 else 0.0); val al = clamp(a * 4) * clamp((E - age) / .45)
            if (al > 0) { g.alpha = al * .55; g.oval(x, yy + 3, w * .46, 10, 0); drawArmy(g, x, yy, w, al, a * (if (q < 1) 1.0 else .7) + del * 7, d < 0, if (q < 1) 6.0 else 4.0); if (torch) g.add { for (i in 0..3) { g.alpha = al * .5 * rnd(.8, 1); g.blit(glow(0xFF8C32), x + (i - 1.5) * w * .2, yy - w * .22 + sin(T * 9 + i) * 6, 70) } } }
        }) { dt -> val a = age - del; val q = clamp(a / R1); if (a > 0 && age < E - .4) { val x = lerp(x0 - d * 160, xe, q); if (R() < dt * (if (q < 1) 30 else 12)) dust(x - d * rnd(-.3, .55) * w, yy - 2, 1, .55); if (torch && R() < dt * 14) spr(pick(I.fire), x + rnd(-.35, .35) * w, yy - w * .22, rnd(22, 34), 4, .4, vy = rnd(-70, -30), add = true, al = .8) }; age < E }
    }
    cust { dt ->
        age += dt; if (age < R1) shake = max(shake, 1.5 + age * 2.5); val on = age > R1 - .05 && age < E - .5; l.i = if (on) rnd(.35, .6) else max(0.0, l.i - dt * 2)
        if (on) {
            b.shake = max(b.shake, 4.0)
            if (R() < dt * 46) { val (x, y) = b.spot(.2, .6, .55, .92); spark(x, y, -d * rnd(40, 420), rnd(-340, 60), 0xFFE6B4, rnd(.2, .5)) }
            if (R() < dt * 26) { val (x, y) = b.spot(.2, .65, .5, .92); stone(x, y, -d * rnd(-60, 220), rnd(-280, -20), rnd(3, 8)) }
            if (R() < dt * 7) { val (u, v) = b.surf(.25, .6, .55, .85); val r = rnd(-.8, .8); gash(b, V(u - .07 * cos(r), v - .07 * sin(r)), V(u + .07 * cos(r), v + .07 * sin(r)), 0.0, .01, .8, life = 4.0) }
            if (torch && R() < dt * 22) { val (x, y) = b.spot(.2, .7, .4, .9); flame(x, y, rnd(54, 92)) }
            if (age > R1 + h * .28 && h < 3) { h++; stop = .035; shake = max(shake, 12.0); b.shake = 12.0; onHit(h / 3.0); repeat(4) { dust(b.cx - d * b.side * .3, GY - 4, 1, .8) } }
        }
        if (age > E - .6) dimTo = 0.0; if (age > E + .3) { l.dead = true; false } else true
    }
}

internal fun BattleFx.raid() {
    val b = target; val d = dir; val w = if (b.wall) 200.0 else 235.0; val h = w * I.jezdec.h / I.jezdec.w; val x0 = if (d > 0) -160.0 else W + 160; val xt = b.cx - d * (if (b.wall) 260 else 330); var age = 0.0; var thrown = false; val sp = 1000.0; val t1 = abs(xt - x0) / sp; dimTo = .35; val l = light(x0, GY - 120, 220, .6, 0xFF963C)
    fun xx() = if (age < t1) x0 + d * sp * age else xt - d * sp * max(0.0, age - t1 - .12)
    cust({ g -> val x = xx(); val back = age > t1 + .06; val bob = abs(sin(age * 13)) * 13; val al = clamp((t1 + 1.4 - age) * 3); g.alpha = al * .5; g.oval(x, GY + 18, w * .42, 9, 0)
        g.at(x, GY + 16 - bob, 0.0, (if (back) -d else d) < 0) { g.rot(sin(age * 13) * .06); g.alpha = al; if (thrown) { g.part(I.jezdec, 0.0, .24, 1.0, 1.0, -w / 2, -h * .76, w, h * .76); g.part(I.jezdec, 0.0, 0.0, .66, .245, -w / 2, -h, w * .66, h * .245) } else { g.img(I.jezdec, -w / 2, -h, w, h); g.add { g.alpha = .7 * rnd(.85, 1); g.img(glow(0xFF963C), w * .14, -h * 1.08, 90, 90) } } } }) { dt ->
        age += dt; val x = xx(); l.x = x + d * 60; l.i = if (thrown) max(0.0, l.i - dt * 3) else .7; if (R() < dt * 40) dust(x - d * rnd(0, 90), GY + 10, 1, .5); if (!thrown && R() < dt * 40) spr(pick(I.fire), x + d * w * .22, GY - h * .85, rnd(26, 40), 4, .35, -d * rnd(80, 200), rnd(-60, -10), add = true, al = .85)
        if (!thrown && age > t1 - .12) {
            thrown = true; val sx = x + d * 70; val sy = GY - h * .8; val (u, v) = b.surf(.3, .6, .35, .65); val (tx, ty) = b.P(u, v); var t = 0.0; var px = sx; var py = sy; var r = 0.0
            cust({ g -> g.add { g.alpha = .8; g.blit(glow(0xFF963C), px, py, 96) }; g.alpha = 1.0; g.at(px, py, r) { g.rect(-26, -4, 40, 8, 0x3A2618) }; g.blit(I.fire[1], px + cos(r) * 20, py + sin(r) * 20, 52, 52, T * 9) }) { d2 ->
                t += d2; val e = clamp(t / .45); px = lerp(sx, tx, e); py = lerp(sy, ty, e) - 90 * 4 * e * (1 - e); r += d * d2 * 14; spr(pick(I.fire), px, py, rnd(28, 40), 4, .3, add = R() < .5, al = .85, vr = 3)
                if (e < 1) true else { dimTo = 0.0; shake = max(shake, 7.0); b.shake = 7.0; explosion(tx, ty, if (b.wall) .3 else .36); scorch(b, tx, ty, if (b.wall) .4 else .2); onHit(1.0); repeat(24) { at(rnd(.05, 1.1)) { val (fx, fy) = b.spot(u - .12, u + .12, v - .12, v + .12); flame(fx, fy, rnd(54, 92)) } }; false }
            }
        }
        if (age > t1 + 1.4) { l.dead = true; false } else true
    }
}

internal fun BattleFx.raider() {
    val b = target; val s = src(); val d = dir; dimTo = .28
    for (i in 0..1) at(i * .25) {
        val x0 = s.cx + d * 110; val y0 = GY - s.s * (.42 + .1 * i); val (u, v) = b.surf(.34, .62, .35, .7); val (x1, y1) = b.P(u, v); val F = .5; val w = 118.0; val h = w * I.sekera.h / I.sekera.w; var t = 0.0; var x = x0; var y = y0; var r = 0.0
        cust({ g -> for (k in 3 downTo 0) { g.alpha = if (k > 0) .14 else 1.0; g.at(x - d * k * 16, y, 0.0, d < 0) { g.rot(r - k * .35); g.img(I.sekera, -w / 2, -h / 2, w, h) } } }) { dt ->
            t += dt; val e = clamp(t / F); x = lerp(x0, x1, e); y = lerp(y0, y1, e) - 46 * 4 * e * (1 - e); r += dt * 21
            if (e < 1) true else {
                stop = .05; shake = max(shake, 10.0); b.shake = 10.0; light(x1, y1, 220, .8, 0xFFDCAA, 6); repeat(22) { spark(x1, y1, -d * rnd(-120, 460), rnd(-340, 80), 0xFFE6B4, rnd(.2, .5)) }; repeat(12) { stone(x1, y1, -d * rnd(-80, 260), rnd(-320, 0), rnd(3, 9)) }; gash(b, V(u - .06, v - .1), V(u + .04, v + .1), .02, 0.0, 1.2); onHit(if (i == 0) .5 else 1.0)
                var q = 0.0; cust({ g -> g.alpha = clamp((1.8 - q) / .4); g.at(x1 - d * 26, y1 - 16, 0.0, d < 0) { g.rot(.5 + sin(q * 40) * exp(-q * 8) * .14); g.img(I.sekera, -w * .5, -h / 2, w, h) } }) { d2 -> q += d2; q < 1.8 }
                false
            }
        }
    }
    at(.9) { dimTo = 0.0; steal(listOf(1 to 3), .1, "") }
}

internal fun BattleFx.mammoth() {
    val b = target; val d = dir; val w = if (b.wall) 300.0 else 360.0; val h = w * I.mamut.h / I.mamut.w; val x0 = (if (d > 0) pw else ew).cx - d * 120; val xe = b.cx - d * (if (b.wall) b.side * .3 + w * .42 else b.side * .34 + w * .44); var age = 0.0; var hit = false; val R1 = 1.1; val E = 2.3; dimTo = .28; val l = light(xe, GY - 120, 360, 0, 0xFFC896)
    cust({ g ->
        val q = clamp(age / R1); val rec = if (hit) 30 * exp(-(age - R1) * 5) * sin((age - R1) * 9) else 0.0; val x = lerp(x0, xe, q.pow(1.9)) - d * abs(rec); val al = clamp(age * 4) * clamp((E - age) / .45); val st = if (q < 1) age * (9 + 7 * q) else 0.0; val bob = if (q < 1) abs(sin(st)) * 11 else 0.0
        g.alpha = al * .6; g.oval(x, GY + 14, w * .4, 13, 0)
        g.at(x, GY + 14 - bob, 0.0, d < 0) { g.rot(if (q < 1) sin(st) * .035 + .05 * q else -.05 * exp(-(age - R1) * 4)); if (q > .6 && q < 1) for (i in 2 downTo 1) { g.alpha = al * .12; g.img(I.mamut, -w / 2 - i * 26, -h, w, h) }; g.alpha = al; g.img(I.mamut, -w / 2, -h, w, h); g.add { g.alpha = al * (.6 + .3 * sin(T * 9)); g.img(glow(0xFF1E14), w * .13, -h * .83, 34, 28) } }
    }) { dt ->
        age += dt; val q = clamp(age / R1)
        if (q < 1) { shake = max(shake, 2 + q * 6); val x = lerp(x0, xe, q.pow(1.9)); if (R() < dt * 44) dust(x - d * rnd(-.2, .5) * w, GY + 8, 1, .8); if (R() < dt * 26) stone(x - d * rnd(0, .4) * w, GY + 6, -d * rnd(20, 160), rnd(-260, -80), rnd(3, 8)) }
        else if (!hit) {
            hit = true; stop = .13; shake = 30.0; b.shake = 20.0; dimTo = 0.0; l.i = 1.1; val ix = xe + d * w * .42; val iy = GY - h * .4; spr(glow(0xFFF0D2), ix, iy, 80, 300, .15, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(16) { smoke(ix + rnd(-20, 20), iy + rnd(-70, 90), rnd(-190, 190), rnd(-120, 40), 48, rnd(150, 220), rnd(1, 1.8), .85, I.dustS) }; repeat(40) { stone(ix, iy + rnd(-70, 70), d * rnd(-220, 460), rnd(-520, 20), rnd(4, 15)) }; repeat(30) { spark(ix, iy, -d * rnd(-260, 520), rnd(-360, 160), 0xFFDCA0, rnd(.2, .6)) }
            val uv = b.inv(ix + d * b.s * .06, iy); repeat(4) { crack(b, uv.x, uv.y, if (b.wall) .9 else .42) }; onHit(1.0)
        }
        l.i = max(0.0, l.i - dt * 2); if (age > E + .2) { l.dead = true; false } else true
    }
}

/** Zvuková vlna (bubny, pokřik): malované srpky letící k cíli. */
private fun BattleFx.wave(x: Double, y: Double, k: Double, b: Bld, d: Int) {
    var t = 0.0
    cust({ g -> val e = t / .65; for (i in 0..1) { val r = (60 + e * 900 - i * 70) * k; if (r < 24) continue; g.at(x, y, 0.0, d < 0, sy = .9) { g.crescent(I.svihK, 0.0, 0.0, .55, r, clamp((1 - e) * 1.4) * (.8 - .25 * i), false, false) } } }) { dt -> t += dt; t < .65 }
    at(.34) { shake = max(shake, 8.0); b.shake = max(b.shake, 9.0); repeat(8) { i -> val (q, z) = b.spot(.2, .8, .15, .85); stone(q, z, rnd(-60, 160) * d, rnd(-160, 30), rnd(3, 8)); if (i < 4) smoke(q, z, d * rnd(10, 70), rnd(-20, 30), 16, rnd(60, 90), rnd(.6, 1), .5, I.dustS) } }
}
internal fun BattleFx.drums() {
    val b = target; val d = dir; val x = (if (d > 0) pw else ew).cx + d * 140; val w = 170.0; val h = w * I.buben.h / I.buben.w; var age = 0.0; var n = 0; var sq = 0.0; val T0 = .35; val GAP = .4; val E = 2.0; dimTo = .36; val l = light(x, GY - 120, 300, .3, 0xFF4632)
    cust({ g -> val al = clamp(age / .3) * clamp((E - age) / .4); g.at(x, GY + 14) { g.alpha = al * .6; g.oval(0, 2, w * .5, 12, 0); g.at(0.0, 0.0, sx = 1 + .07 * sq, sy = 1 - .09 * sq) { g.alpha = al; g.img(I.buben, -w / 2, -h, w, h); g.add { g.alpha = al * .6 * sq; g.img(glow(0xFF5A3C), -w * .7, -h * 1.25, w * 1.4, h) } } } }) { dt ->
        age += dt; sq *= exp(-dt * 9); l.i = .25 + sq * .8
        if (n < 3 && age > T0 + n * GAP) { n++; val m = n; sq = 1.0; shake = max(shake, 6.0); wave(x + d * 30, GY - h * .75, 1.0, b, d); repeat(12) { val a = rnd(-PI, 0); spark(x + rnd(-40, 40), GY - h * .9, cos(a) * rnd(60, 220), sin(a) * rnd(80, 320), 0xFF825A, .5) }; repeat(3) { dust(x + rnd(-70, 70), GY + 8, 1, .5) }; at(.34) { onHit(m / 3.0) } }
        if (age > E - .5) dimTo = 0.0; if (age > E) { l.dead = true; false } else true
    }
}
internal fun BattleFx.warcry() {
    val b = target; val s = src(); val d = dir; val x = s.cx + d * 90; val y = GY - s.s * .45; var age = 0.0; dimTo = .45; val l = light(x, y, 420, 0, 0xFF3228)
    cust({ g -> val k = clamp(age / .45) * clamp((.9 - age) / .25); if (k > 0) g.add { g.alpha = .5 * k; g.blit(glow(0xFF3228), x, y, 260 * k) } }) { dt -> age += dt; l.i = if (age < .5) age else max(0.0, l.i - dt); if (age < .5 && R() < dt * 70) { val a = rnd(0, FX_TAU); val q = rnd(80, 180); spark(x + cos(a) * q, y + sin(a) * q, -cos(a) * q * 3, -sin(a) * q * 3, 0xFF5A46, .3, 0, drag = 0) }; if (age > 1.8) { l.dead = true; false } else true }
    listOf(.48, .58, .68).forEachIndexed { i, t -> at(t) { wave(x, y, 1.05, b, d); shake = max(shake, 12.0); if (i == 0) { flash = .05; flashC = 0xFF3C28 }; repeat(8) { spr(pick(I.bloodFire), x, y + rnd(-30, 30), rnd(40, 70), rnd(120, 170), rnd(.4, .65), d * rnd(500, 1100), rnd(-190, 190), drag = 1.4, add = R() < .5, al = .55, vr = rnd(-3, 3), fi = .1) } } }
    at(.95) { stop = .06; b.shake = 15.0; onHit(1.0); dimTo = 0.0; repeat(3) { val (q, z) = b.surf(); crack(b, q, z, if (b.wall) .6 else .32) } }
}

/** Poslední vzdor: meč spadne z nebe. */
internal fun BattleFx.plunge() {
    val b = target; val ln = if (b.wall) 300.0 else 400.0; val h = ln * I.mec.h / I.mec.w; val x = b.cx; val yb = GY + 18; var age = 0.0; var hit = false; val T1 = .5; val T2 = .64; val E = 1.8; dimTo = .45; val l = light(x, GY - 120, 520, 0, 0xFFBE6E)
    cust({ g ->
        val y = if (age < T1) lerp(-60, 40, eo(age / T1)) else if (age < T2) lerp(40, yb, ((age - T1) / (T2 - T1)).pow(2)) else yb; val al = clamp(age * 4) * clamp((E - age) / .5); val wb = if (hit) sin((age - T2) * 44) * .035 * exp(-(age - T2) * 6) else 0.0
        if (!hit) g.add { g.alpha = .5 * clamp(age / T1); g.at(x, y - 40, -PI / 2) { g.img(I.beam, 0, -60, 700, 120) } }
        g.at(x, y, PI / 2 + wb) { g.alpha = al; g.img(I.mec, -ln, -h / 2, ln, h); g.add { g.alpha = al * .4; g.img(glow(0xFFC878), -ln, -h * .9, ln, h * 1.8) } }
    }) { dt ->
        age += dt; l.i = if (age < T2) .5 * clamp(age / T1) else max(0.0, l.i - dt * 1.1)
        if (!hit && age > T2) { hit = true; stop = .12; shake = 24.0; b.shake = 16.0; dimTo = .05; l.i = 1.5; flash = .06; flashC = 0xFFDCA0; spr(glow(0xFFE6B4), x, GY, 300, 1100, .5, sx = .14, wide = true, add = true, al = .8, rot = 0.0, layer = 1, ease = 1); repeat(44) { val a = rnd(-PI, 0); spark(x, GY, cos(a) * rnd(120, 680), sin(a) * rnd(100, 560), pickC(0xFFDC96, 0xFFB45A)) }; repeat(30) { stone(x + rnd(-50, 50), GY - rnd(0, 120), rnd(-340, 340), rnd(-520, -80), rnd(4, 13)) }; repeat(9) { dust(x + rnd(-150, 150), GY - 3, 1, 1.1) }; val (u, v) = b.inv(x, GY - b.s * .36); gash(b, V(u, v - .22), V(u + .01, v + .2), .015, 0.0, 2.4); onHit(1.0) }
        if (age > E) { l.dead = true; false } else true
    }
}

internal fun BattleFx.goblin() {
    val b = target; val d = dir; val w = if (b.wall) 105.0 else 125.0; val h = w * I.goblin.h / I.goblin.w; val x0 = (if (d > 0) pw else ew).cx + d * 60; val xe = b.cx - d * (b.side * .4 + 30); var age = 0.0; var hit = false; val R1 = .95; val E = 2.2; dimTo = .2; val l = light(x0, GY - 80, 170, .6, 0xFF963C)
    fun xx(): Double { val back = age > R1 + .2; val q = if (back) clamp((age - R1 - .2) / .85) else clamp(age / R1); return if (back) lerp(xe, x0, q) else lerp(x0, xe, q) }
    cust({ g -> val back = age > R1 + .2; val x = xx(); val al = clamp(age * 5) * clamp((E - age) / .3); val run = age < R1 || back; val bob = if (run) abs(sin(age * 12)) * 26 else 0.0; g.alpha = al * .5; g.oval(x, GY + 10, w * .3 * (1 - bob / 80), 6, 0)
        g.at(x, GY + 10 - bob, 0.0, d * (if (back) -1 else 1) < 0) { g.rot(if (run) sin(age * 12) * .12 else -.15); g.alpha = al; g.img(I.goblin, -w / 2, -h, w, h); g.add { g.alpha = al * .6 * rnd(.85, 1); g.img(glow(0xFF963C), w * .1, -h * 1.1, 80, 80) } } }) { dt ->
        age += dt; val x = xx(); l.x = x + d * 30; if (R() < dt * 18) dust(x, GY + 6, 1, .35)
        if (!hit && age > R1) { hit = true; shake = max(shake, 5.0); b.shake = 6.0; repeat(20) { at(rnd(0, .9)) { val (fx, fy) = b.spot(.2, .5, .6, .9); flame(fx, fy, rnd(54, 90)) } }; repeat(18) { spark(xe + d * 40, GY - 70, rnd(-60, 200) * d, rnd(-260, 20)) }; onHit(1.0); at(.2) { steal(listOf(0 to 1), .1, "") } }
        if (age > R1 + .5) dimTo = 0.0; if (age > E) { l.dead = true; false } else true
    }
}

// ── Krádeže a sabotáže ───────────────────────────────────────────────────────
private val RC = intArrayOf(0x4696FF, 0xEB463C, 0xD7D7C8, 0xFF8C28)
private fun BattleFx.tile(me: Boolean, i: Int): FxTile = tiles[(if (me) 0 else 4) + i] ?: FxTile(if (me) 40.0 + i * 92 else W - 400 + i * 92, 14.0, 84.0, 66.0).also { tiles[(if (me) 0 else 4) + i] = it }

private fun BattleFx.orb(i: Int, del: Double, hi: Double, d: Int, style: String) = at(del) {
    val a = tile(d < 0, i); val z = tile(d > 0, i); val x0 = a.x + a.w / 2; val y0 = a.y + a.h / 2; val x1 = z.x + z.w / 2; val y1 = z.y + z.h / 2; a.sh = 4.0; a.gl = .7; a.gc = RC[i]
    var t = 0.0; var x = x0; var y = y0; val F = when (style) { "path" -> .95; "net" -> .9; "fire" -> .65; else -> .75 }; val w = rnd(0, FX_TAU); val im = I.icons[i]; val z0 = if (style == "net") 36.0 else 30.0; val k = z0 / max(im.w, im.h)
    repeat(8) { spark(x0, y0, rnd(-110, 110), rnd(-110, 110), RC[i], .4, 0) }
    cust({ g -> g.add { g.alpha = .75; g.blit(glow(RC[i]), x, y, z0 * 2.9) }; g.alpha = 1.0; if (style == "path") g.blit(I.balvan, x, y, z0 * 1.24, z0 * 1.24, t * 4); g.blit(im, x, y, im.w * k, im.h * k, if (style == "agent") t * 7 else 0.0)
        if (style == "net") g.add { g.alpha = .8; g.arc(x, y, z0 * .95, 0.0, FX_TAU, 0x78C8FF, 1.6); for (j in 0..2) g.at(x, y, T * 2 + j) { g.arc(0, 0, z0 * .95, 0.0, FX_TAU, 0x78C8FF, 1.6, .25 + .3 * j) } }
        if (style == "chain") g.add { val l = hypot(x1 - x, y1 - y); g.alpha = .8; g.at(x, y, atan2(y1 - y, x1 - x)) { g.img(I.bolt[(T * 18).toInt() % 4], 0, -30, l, 60) } } }) { dt ->
        t += dt; val e = clamp(t / F); val q = e * e * (3 - 2 * e); x = lerp(x0, x1, q); y = lerp(y0, y1, q) + hi * 4 * q * (1 - q) + sin(t * 8 + w) * 8 * (1 - e); if (R() < .6) spark(x + rnd(-6, 6), y + rnd(-6, 6), rnd(-30, 30), rnd(-30, 30), RC[i], .45, 0, rnd(1, 2))
        if (R() < .3) { if (style == "thief" || style == "spy") spr(pick(I.dark), x, y, 16, 60, .5, al = .6) else spr(glow(RC[i]), x, y, 20, 4, .5, add = true, al = .6, rot = 0.0) }
        if (e < 1) true else { z.gl = .9; z.gc = RC[i]; repeat(10) { val a2 = rnd(0, FX_TAU); spark(x1, y1, cos(a2) * rnd(60, 200), sin(a2) * rnd(60, 200), RC[i], .5, 200) }; false }
    }
}
/** Krádež surovin: seznam (surovina, počet); [style] = způsob letu. */
internal fun BattleFx.steal(list: List<Pair<Int, Int>>, gap: Double, style: String) {
    val d = dir; val tot = list.sumOf { it.second }; if (style.isNotEmpty()) dimTo = .35
    val t0 = if (style.isEmpty()) .1 else .35; val seq = ArrayList<Int>(); for (r in 0 until list.maxOf { it.second }) for (l in list) if (r < l.second) seq.add(l.first)
    val v0 = tile(d < 0, list.first().first); val vx = if (list.size > 1) (tile(d < 0, 0).x + tile(d < 0, 3).x + v0.w) / 2 else v0.x + v0.w / 2; val vy = v0.y + v0.h / 2
    if (style == "thief" || style == "spy") at(.05) { repeat(9) { smoke(vx + rnd(-90, 90), vy + rnd(0, 50), rnd(-40, 40), rnd(-30, 30), 50, rnd(120, 180), rnd(1, 1.7), .85) } }
    if (style == "spy") at(.1) { var t = 0.0; cust({ g -> val k = sin(clamp(t / 1.1) * PI); g.add { for (q in listOf(-16, 16)) { g.alpha = k; g.blit(glow(0x50AAFF), vx + q, vy + 64, 46, 30); g.blit(glow(0xE6F5FF), vx + q, vy + 64, 14) } } }) { dt -> t += dt; t < 1.1 } }
    if (style == "fire") { at(.05) { shake = 10.0; for (i in 0..3) { val v = tile(d < 0, i); v.sh = 9.0; explosion(v.x + v.w / 2, v.y + v.h / 2, .2) } }; repeat(40) { at(rnd(.1, 1.4)) { val v = tile(d < 0, (R() * 4).toInt()); flame(v.x + rnd(6, 78), v.y + v.h, rnd(44, 80)) } } }
    if (style == "path") { val a = tile(d < 0, 2); val z = tile(d > 0, 2); var t = 0.0; cust({ g -> val k = clamp(t / .4) * clamp((1.9 - t) / .5); g.add { for (i in 0 until 36) { val q = i / 35.0; if (q > t / .5) break; g.alpha = .3 * k * (.7 + .3 * sin(i * .7 - T * 9)); g.blit(glow(0x3C96FF), lerp(a.x + a.w / 2, z.x + z.w / 2, q), lerp(a.y + a.h / 2, z.y + z.h / 2, q) + 170 * 4 * q * (1 - q), 64) } } }) { dt -> t += dt; t < 1.9 } }
    seq.forEachIndexed { n, i -> orb(i, t0 + n * gap, when (style) { "path" -> 170.0; "agent" -> if (i > 0) 230.0 else 110.0; "fire" -> rnd(90, 280); else -> rnd(120, 220) }, d, style) }
    at(t0 + tot * gap + .4) { if (style.isNotEmpty()) dimTo = 0.0 }
}
internal fun BattleFx.coin() {
    var t = 0.0; dimTo = .5; val cx = W / 2; val E = 1.3; var done = false
    cust({ g -> val up = sin(clamp(t / .95) * PI); val y = GY - 110 - up * 190; val fl = if (t < .95) cos(t * 23) else 1.0; val k = clamp(t * 5) * clamp((E + .25 - t) / .25); val z = 150 * (1 + .12 * up); g.add { g.alpha = .45 * k; g.blit(glow(0xFF8C28), cx, y, 330) }
        g.alpha = k; g.at(cx, y, sy = max(.06, abs(fl))) { g.img(I.mince, -z / 2, -z / 2, z, z * I.mince.h / I.mince.w); if (t > .95) g.add { g.alpha = k * exp(-(t - .95) * 4); g.img(I.mince, -z / 2, -z / 2, z, z) } }
        g.add { for (i in 0..1) g.at(cx, y, T * 3 + i * PI) { g.alpha = .7 * k; g.arc(0, 0, z * .72, 0.0, 2.1, 0xFF9632, 4.0, .45) } } }) { dt -> t += dt; if (t > .95 && !done) { done = true; shake = 6.0; repeat(28) { val a = rnd(0, FX_TAU); spark(cx, GY - 110, cos(a) * rnd(80, 360), sin(a) * rnd(80, 300), 0xFFB450) }; steal(listOf(3 to 3), .14, "") }; if (t > E) dimTo = 0.0; t < E + .3 }
}
/** Letící rub karty. */
private fun BattleFx.flyCard(x0: Double, y0: Double, x1: Double, y1: Double, F: Double, c: Int, ring: Boolean = false, sway: Double = 0.0, rot: Double = 0.0, flip: Double = 0.0, out: Boolean = false) {
    var t = 0.0; val z = 74.0; val zh = z * I.karta.h / I.karta.w
    cust({ g -> val e = clamp(t / F); val q = e * e * (3 - 2 * e); val x = lerp(x0, x1, q) + sway * sin(PI * q); val y = lerp(y0, y1, q); val al = if (out) clamp((F + .3 - t) / .3) else 1.0; g.add { g.alpha = .7 * al; g.blit(glow(c), x, y, 190) }
        g.alpha = al; g.at(x, y, rot * q, sx = if (flip > 0) cos(q * flip).let { if (abs(it) < .05) .05 else it } else 1.0) { g.img(I.karta, -z / 2, -zh / 2, z, zh) }
        if (ring) g.add { g.alpha = al; g.at(x, y, T * 4) { g.arc(0, 0, 74, 0.0, 4.6, c, 5.0, .5); g.arc(0, 0, 86, 2.0, 6.0, c, 2.0, .5) } } }) { dt ->
        t += dt; if (R() < .5 && t < F) { val e = clamp(t / F); val q = e * e * (3 - 2 * e); spark(lerp(x0, x1, q) + rnd(-30, 30), lerp(y0, y1, q) + rnd(-40, 40), rnd(-50, 50), rnd(-50, 50), c, .5, 0) }; t < F + (if (out) .3 else 0.0)
    }
}
private fun BattleFx.hands(): Pair<V, V> { val top = V(W / 2 - 30, 30.0); val low = V(W / 2, H - 60); return if (dir > 0) top to low else low to top }
internal fun BattleFx.telekinesis() {
    dimTo = .4; val (from, to) = hands(); val s = src(); val d = dir; val ax = s.cx; val ay = GY - s.s * .5; var t = 0.0
    cust({ g -> val k = clamp(t / .3) * clamp((1.6 - t) / .3); if (k > 0) g.add { g.alpha = .7 * k; g.blit(glow(0xFF821E), ax, ay, 220) } }) { dt -> t += dt; t < 1.6 }
    listOf(.25, .4, .5).forEach { q -> at(q) { bolt(ax, ay, from.x, from.y, 150.0, .26) } }
    val mx = W / 2 - d * 60; val my = GY - 160
    at(.6) { shake = 4.0; flyCard(from.x, from.y, mx, my, .5, 0xFF8C28, ring = true) }; at(1.1) { flyCard(mx, my, to.x, to.y, .55, 0xFF8C28, ring = true, rot = d * FX_TAU, flip = FX_TAU, out = true) }; at(1.4) { dimTo = 0.0 }
}
internal fun BattleFx.fate() {
    dimTo = .62; val (from, to) = hands(); val cx = W / 2; val cy = GY - 140; var t = 0.0; val l = light(cx, cy, 420, 0, 0xFF781E); val n = 10; val aa = DoubleArray(n) { it / n.toDouble() * FX_TAU }; val rr = DoubleArray(n) { rnd(150, 250) }; val zz = DoubleArray(n) { rnd(26, 44) }; val ss = DoubleArray(n) { rnd(1.4, 2.2) }
    cust({ g -> val k = eo(clamp(t / .5)) * clamp((2.2 - t) / .4); if (k > 0) {
        g.at(cx, cy, sy = .72) { g.alpha = k; g.blit(I.swirl[1], 0, 0, 300 * k, 300 * k, T * 2.6); g.add { g.alpha = k; g.blit(I.swirl[3], 0, 0, 180 * k, 180 * k, T * 4.4); g.alpha = .7 * k; g.img(glow(0xFF8228), -240, -240, 480, 480) } }
        for (i in 0 until n) { val q = 1 - .45 * clamp(t / 2); val a = aa[i] + t * ss[i] * 1.5; val zh = zz[i] * I.karta.h / I.karta.w; g.alpha = k * .85; g.at(cx + cos(a) * rr[i] * q, cy + sin(a) * rr[i] * q * .62, a + 1.2) { g.img(I.karta, -zz[i] / 2, -zh / 2, zz[i], zh) } } } }) { dt -> t += dt; l.i = if (t < 1.9) clamp(t) * .6 else max(0.0, l.i - dt); if (R() < dt * 40) { val a = rnd(0, FX_TAU); spark(cx + cos(a) * 240, cy + sin(a) * 150, -sin(a) * 260 - cos(a) * 200, cos(a) * 170 - sin(a) * 130, 0xFF9632, .6, 0) }; if (t > 2.5) { l.dead = true; false } else true }
    at(.6) { flyCard(from.x, from.y, cx, cy, .5, 0xFF9632, rot = 9.0) }; at(1.2) { shake = 6.0; light(cx, cy, 400, 1, 0xFFA046, 4); flyCard(cx, cy, to.x, to.y, .7, 0xFF9632, rot = FX_TAU, flip = FX_TAU, out = true) }; at(1.9) { dimTo = 0.0 }
}
internal fun BattleFx.peek() {
    dimTo = .6; val (from, to) = hands(); val d = dir; val y0 = if (d > 0) 120.0 else H - 190; var t = 0.0
    cust({ g -> val k = clamp(t / .3) * clamp((1.4 - t) / .3); if (k > 0) { val x = W / 2 + sin(t * 2.6) * 150; for (i in 0..2) { g.alpha = .8 * k; g.blit(I.dark[i], x + (i - 1) * 60, y0 + 14, 190, 130, T * .1 * (i - 1)) }; g.add { for (q in listOf(-26, 26)) { g.alpha = k; g.blit(glow(0x78FF78), x + q, y0, 70, 34); g.blit(glow(0xEBFFE1), x + q, y0, 16, 22) } } } }) { dt -> t += dt; t < 1.5 }
    for (i in 0..5) at(.3 + i * .11) { spr(glow(0x96FF96), W / 2 + (i - 2.5) * 46, if (d > 0) 20 else H - 70, 60, 120, .3, add = true, al = .6, rot = 0.0, layer = 2) }
    at(1.1) { repeat(8) { smoke(from.x + rnd(-30, 30), from.y + rnd(-30, 30), rnd(-60, 60), rnd(-40, 40), 40, rnd(100, 150), rnd(.8, 1.4), .85) }; flyCard(from.x, from.y, to.x, to.y, .8, 0x78E678, sway = d * -190.0, rot = d * .8, out = true); at(.8) { dimTo = 0.0 } }
}

/** Sabotáž dolu: rána do políčka suroviny. [kind]: crystal, rock, melt, fire. */
internal fun BattleFx.mineHit(i: Int, kind: String) {
    val v = tile(dir < 0, i); val x = v.x + v.w / 2; val y = v.y + v.h / 2; dimTo = .35
    fun boom() { v.crack = 1.6; v.sh = 12.0; v.gl = 1.4; v.gc = if (kind == "crystal") 0xBE78FF else 0xFF8232; stop = .05; shake = max(shake, 9.0); val c = intArrayOf(0x6C9CE0, 0xC0504A, 0xB8B0A0, 0xE08A50)[i]; repeat(18) { stone(x + rnd(-36, 36), y + rnd(-20, 20), rnd(-220, 220), rnd(-300, 60), rnd(3, 9), c) }; repeat(24) { val a = rnd(0, FX_TAU); spark(x, y, cos(a) * rnd(80, 360), sin(a) * rnd(80, 320), RC[i]) }; at(.6) { dimTo = 0.0 } }
    var a = 0.0
    when (kind) {
        "crystal" -> cust({ g -> val k = clamp(a / .6); g.add { for (j in 0..2) g.at(x, y, T * 3 + 2.1 * (j + 1)) { g.alpha = k; g.img(I.bolt[(j + (T * 14).toInt()) % 4], -20, -64 * (1.4 - k * .6), 150, 60) }; g.alpha = .6 * k; g.blit(glow(0xB46EFF), x, y, 200 * k) } }) { dt -> a += dt; if (a > .65) { boom(); repeat(4) { val q = rnd(0, FX_TAU); bolt(x, y, x + cos(q) * rnd(70, 140), y + sin(q) * rnd(50, 110), 90.0, .22) }; false } else true }
        "rock" -> for (j in 0..4) at(.1 + j * .12) { val tx = x + rnd(-30, 30); val z = rnd(34, 56) * (if (j == 4) 1.5 else 1.0); var q = 0.0; val r = rnd(0, 6); cust({ g -> g.blit(I.balvan, tx, lerp(-60, y, (q / .35).pow(2)), z, z, r + q * 6) }) { dt -> q += dt; if (q < .35) true else { v.sh = 7.0; shake = max(shake, 5.0); repeat(4) { smoke(tx, y, rnd(-90, 90), rnd(-50, 30), 24, rnd(80, 120), rnd(.7, 1.2), .75, I.dustS) }; repeat(6) { stone(tx, y, rnd(-160, 160), rnd(-220, 0), rnd(3, 8)) }; if (j == 4) boom(); false } } }
        "melt" -> { var done = false; cust({ g -> val k = clamp(a / .5) * clamp((1.7 - a) / .5); g.add { g.alpha = .7 * k; g.blit(glow(0xFF7814), x, y, 190); for (j in 0..5) { val px = v.x + v.w * (.12 + .15 * j); val l = clamp(a * .9 - j % 3 * .15) * 70 * (1 + .4 * sin(j * 2.0)); g.alpha = k; g.img(glow(0xFF9628), px - 9, v.y + v.h - 14, 18, l + 20); g.img(glow(0xFFF0B4), px - 4, v.y + v.h - 10, 8, l + 6) } } }) { dt -> a += dt; v.gl = max(v.gl, if (a < 1) a else 0.0); if (R() < dt * 34) spark(v.x + rnd(0, v.w), v.y + v.h + rnd(0, 40), rnd(-30, 30), rnd(20, 120), 0xFFA03C, gv = 380); if (a > .8 && !done) { done = true; boom() }; a < 1.7 } }
        else -> cust({ g -> g.add { g.alpha = clamp(a / .4) * .9; g.blit(glow(0xFFC878), x + sin(a * 30) * 3, y + 26, 50 * rnd(.8, 1.1)) } }) { dt -> a += dt; repeat(2) { spark(x, y + 26, rnd(-90, 90), rnd(-160, 0), 0xFFDC96, .3, w = 1.4) }; if (a > .45) { boom(); explosion(x, y, .36); repeat(24) { at(rnd(.05, 1.1)) { flame(x + rnd(-34, 34), y + 34, rnd(48, 86)) } }; false } else true }
    }
}

// ── Přiřazení ke kartám ──────────────────────────────────────────────────────
/** Na co efekt míří: životy stavby (čeká se na změnu životů), nebo jen suroviny a karty. */
internal enum class FxAim { HP, WALL, NONE }
internal class CardFx(val aim: FxAim, val run: BattleFx.() -> Unit)

private fun hp(run: BattleFx.() -> Unit) = CardFx(FxAim.HP, run)
private fun wall(run: BattleFx.() -> Unit) = CardFx(FxAim.WALL, run)
private fun res(run: BattleFx.() -> Unit) = CardFx(FxAim.NONE, run)

private val CARD_FX: Map<String, CardFx> = mapOf(
    "001" to hp { slash(dir, .86, 0.0) }, "003" to hp { ball(.62, false) }, "006" to hp { slash(dir, 1.05, 0.0, 4) }, "007" to hp { slash(dir, 1.12, 0.0) }, "008" to hp { volley(16, false) },
    "017" to hp { slash(dir, .95, 0.0, 2); at(.9) { steal(listOf(1 to 2), .1, "") } }, "019" to wall { volley(13, true) }, "020" to wall { ram() }, "021" to hp { artillery() }, "022" to hp { bullseye(true) },
    "023" to hp { slash(dir, 1.0, 0.0, 0, .5); slash(-dir, .96, .42) }, "024" to hp { slash(dir, .9, 0.0, 2, .33); slash(-dir, .9, .32, 2, .66); slash(dir, 1.02, .64, 2) }, "025" to hp { charge(1, false) }, "026" to hp { snipe() }, "027" to hp { drums() },
    "046" to hp { goblin() }, "047" to hp { slash(dir, 1.08, 0.0, 3) }, "048" to hp { vampire() }, "T48" to hp { vampire() }, "049" to hp { poison() }, "050" to wall { undermine() }, "051" to hp { dragon(0) }, "052" to hp { demon() },
    "053" to wall { flamer() }, "054" to hp { charge(2, false) }, "055" to hp { plunge() }, "056" to hp { raider() }, "078" to hp { dragon(2); at(2.5) { steal(listOf(0 to 4, 1 to 4), .05, "") } }, "079" to hp { hurl(0.0, 1.0, -.14, .33); hurl(.36, 1.0, .12, .66); hurl(.72, 1.1, 0.0, 1.0) },
    "098" to hp { hurl(0.0, .5, 0.0, 1.0, I.cihla) }, "099" to hp { transfer() }, "100" to hp { slash(dir, 1.0, 0.0, 1) }, "101" to hp { death() }, "104" to hp { slash(dir, .86, 0.0) }, "107" to hp { curse() }, "119" to hp { warcry() }, "123" to hp { mammoth() }, "125" to hp { slash(dir, 1.0, 0.0, 5) },
    "127" to hp { ball(1.25, true) }, "131" to hp { charge(2, true); at(1.7) { mineHit(2, "fire") } }, "132" to hp { charge(1, false) }, "136" to hp { charge(1, true) }, "142" to hp { colossus() }, "143" to hp { quake() },
    "C05" to hp { chaosBlast() }, "C06" to hp { storm() }, "C10" to hp { dragon(1) }, "C32" to hp { mutual() }, "C37" to hp { bomb() }, "C43" to hp { raid() }, "C44" to hp { dart(2.0) }, "C45" to hp { dart(1.0) }, "D04" to hp { volley(6, false) }, "D06" to hp { bullseye(false) }, "L01" to hp { darkmage() },
    "065" to res { steal(listOf(1 to 4), .12, "thief") }, "066" to res { steal(listOf(2 to 4), .14, "path") }, "069" to res { steal(listOf(0 to 3, 1 to 3), .1, "agent") }, "071" to res { steal(listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1), .2, "spy") },
    "C04" to res { steal(listOf(3 to 3), .16, "net") }, "C28" to res { steal(listOf(1 to 2), .2, "chain") }, "135" to res { coin() }, "C12" to res { steal(listOf(0 to 5, 1 to 5, 2 to 5, 3 to 5), .045, "fire") },
    "C17" to res { telekinesis() }, "C18" to res { fate() }, "C40" to res { peek() }, "C13" to res { mineHit(0, "crystal") }, "C14" to res { mineHit(2, "rock") }, "C15" to res { mineHit(1, "melt") }, "C16" to res { mineHit(0, "fire"); at(.6) { mineHit(2, "fire") } }
)
internal fun fxOf(baseId: String): CardFx? = CARD_FX[baseId]
internal val FX_CARD_IDS get() = CARD_FX.keys
