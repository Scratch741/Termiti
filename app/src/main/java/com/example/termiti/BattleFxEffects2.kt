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
            hit = true; snd(FxSnd.TEZKY, 1.0); snd(FxSnd.VYBUCH, .8); stop = .15; shake = 32.0; b.shake = 20.0; dimTo = .1; flash = .08; flashC = 0xBEFFF5; l.i = 1.5; spr(glow(0xBEFFF5), x, low, 160, 520, .18, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(22) { val a = rnd(-PI, 0); smoke(x + rnd(-110, 110), GY - rnd(0, 40), cos(a) * rnd(120, 420), sin(a) * rnd(20, 150), 60, rnd(170, 260), rnd(1.1, 2), .85, I.dustS) }; repeat(50) { stone(x + rnd(-130, 130), GY - rnd(0, 120), rnd(-480, 480), rnd(-640, -80), rnd(5, 17)) }; repeat(40) { spark(x + rnd(-120, 120), GY - rnd(0, 60), rnd(-560, 560), rnd(-520, -40), pickC(0x6EFFEB, 0xC8FFFA)) }
            for (q in all) if (q.flip == b.flip) q.shake = 18.0
            onHit(1.0)
        }
        if (age > T3) dimTo = 0.0; if (age > T4 + .6) { l.dead = true; false } else true
    }
}

/** Invaze: k hradbám přijede obléhací věž, z jejího vrcholu se snese déšť pochodní a od nich chytne i kamenolom. */
internal fun BattleFx.invasion() {
    val b = target; val d = dir; val h = if (b.wall) 330.0 else 430.0; val w = h * I.vez.w / I.vez.h; val xe = b.cx - d * ((if (b.wall) 70.0 else b.side * .36) + w * .5); val x0 = xe - d * 430; var age = 0.0; val R1 = 1.05; val E = 3.1; dimTo = .42
    val l = light(xe, GY - h * .8, 420, .5, 0xFF8C3C); var hits = 0; val n = 10; var stopd = false
    fun xx() = if (age < R1) lerp(x0, xe, 1 - (1 - age / R1).pow(2.2)) else xe - d * 300 * clamp((age - E + .5) / .5).pow(2)
    cust({ g ->
        val x = xx(); val al = clamp(age * 4) * clamp((E - age) / .4); val roll = age < R1; val k = if (roll) 1 - age / R1 else 0.0; val rock = if (roll) sin(age * 15) * .012 else -.03 * exp(-(age - R1) * 5) * cos((age - R1) * 16)
        g.alpha = al * .6; g.oval(x, GY + 8, w * .5, 13, 0)
        g.at(x, GY + 10 - abs(sin(age * 13)) * 3 * k, 0.0, d < 0) { g.rot(rock); g.alpha = al; g.img(I.vez, -w / 2, -h, w, h); g.add { g.alpha = al * .45 * rnd(.85, 1); g.blit(glow(0xFF8C32), 0, -h * .86, w * .9, h * .3) } }
    }) { dt ->
        age += dt; val x = xx(); l.x = x; l.i = .5 * rnd(.8, 1.1) * clamp((E - age) / .4)
        if (age < R1) { shake = max(shake, 2.6); if (R() < dt * 34) dust(x + rnd(-.45, .45) * w, GY + 4, 1, .7); if (R() < dt * 12) stone(x + rnd(-.4, .4) * w, GY, -d * rnd(10, 90), rnd(-160, -50), rnd(2, 6)) }
        else if (!stopd) { stopd = true; shake = 9.0; snd(FxSnd.TEZKY, .6); repeat(6) { dust(x + rnd(-.5, .5) * w, GY + 2, 1, 1) } }
        if (age < E - .4 && R() < dt * 26) flame(x + rnd(-.22, .22) * w, GY - h * rnd(.86, .95), rnd(34, 58))
        if (age > E - .6) dimTo = 0.0; if (age > E) { l.dead = true; false } else true
    }
    for (i in 0 until n) at(R1 + .08 + i * .075 + rnd(0, .03)) {
        val sx = xe + d * w * rnd(-.1, .3); val sy = GY - h * rnd(.88, .96); val (u, v) = b.surf(.25, .75, .2, .8); val (tx, ty) = b.P(u, v); val F = rnd(.42, .5); var t = 0.0; var x = sx; var y = sy; var r = rnd(0, 6); val z = 64.0; val zh = z * I.pochoden.h / I.pochoden.w; val lt = light(x, y, 150, .5, 0xFF8C37); if (i % 3 == 0) snd(FxSnd.SVIST, .7)
        cust({ g -> g.add { g.alpha = .6; g.blit(glow(0xFF7823), x, y, 84) }; g.alpha = 1.0; g.at(x, y, r, d < 0) { g.img(I.pochoden, -z / 2, -zh / 2, z, zh) } }) { dt ->
            t += dt; val e = clamp(t / F); x = lerp(sx, tx, e); y = lerp(sy, ty, e) - 70 * 4 * e * (1 - e); r += dt * 13; lt.x = x; lt.y = y
            spr(pick(I.fire), x + rnd(-5, 5), y + rnd(-5, 5), rnd(24, 36), 4, rnd(.15, .3), vy = rnd(-40, -10), add = R() < .4, al = .9, vr = rnd(-5, 5))
            if (e < 1) true else {
                lt.dead = true; hits++; b.shake = max(b.shake, 6.0); shake = max(shake, 5.0); snd(FxSnd.OHEN, .7); light(tx, ty, 200, .8, 0xFF963C, 4); spr(pick(I.boom), tx, ty, 22, 110, .3, al = .95, ease = 2, fo = .5, layer = 2); scorch(b, tx, ty, if (b.wall) .24 else .14)
                repeat(9) { spark(tx, ty, rnd(-220, 220), rnd(-260, 40), life = rnd(.3, .7)) }; repeat(4) { stone(tx, ty, rnd(-150, 150), rnd(-220, -20), rnd(2, 6)) }; repeat(6) { at(rnd(.05, 1.2)) { flame(tx + rnd(-10, 10), ty + 6, rnd(46, 76)) } }
                if (hits == n / 3) onHit(.34); if (hits == n * 2 / 3) onHit(.67); if (hits == n) { onHit(1.0); stop = .06; shake = 14.0; b.shake = 13.0; explosion(tx, ty, if (b.wall) .4 else .55); snd(FxSnd.VYBUCH, .8) }
                false
            }
        }
    }
}

/** Momentum: obří noha mamuta dupne na stavbu; kroky jsou cítit už předem. */
internal fun BattleFx.stomp() {
    val b = target; val d = dir; val h = GY + 110; val w = h * I.noha.w / I.noha.h * (if (b.wall) .72 else 1.0); val x = b.cx; val low = GY + 6   // noha musí sahat nad horní okraj
    var age = 0.0; var hit = false; var n = 0; val T1 = .85; val T2 = 1.0; val T3 = 1.1; val T4 = 1.75; val T5 = 2.35; dimTo = .42; val l = light(x, GY - 60, 520, 0, 0xFFC896)
    fun bot() = if (age < T1) lerp(-80, GY - b.s * b.hv - 60, eo(clamp((age - .35) / (T1 - .35)))) else if (age < T2) GY - b.s * b.hv - 60 - 26 * sin((age - T1) / (T2 - T1) * PI / 2) else if (age < T3) lerp(GY - b.s * b.hv - 86, low, ((age - T2) / (T3 - T2)).pow(2.2)) else if (age < T4) low else lerp(low, -120, ((age - T4) / (T5 - T4)).pow(1.6))
    cust({ g ->
        val k = if (age < T3) clamp((age - .3) / (T3 - .3)) else clamp((T4 + .4 - age) / .4)
        g.alpha = .8 * k; g.oval(x, GY + 8, lerp(50, w * .6, k), lerp(5, 26, k), 0)
        if (hit) { val a = clamp((T5 + .4 - age) / .9); val e = eo(clamp((age - T3) / .25)); for (f in listOf(false, true)) g.at(x, GY + 16, 0.0, f) { g.alpha = a * .9; g.part(I.crackD, 0.0, 0.0, max(.02, e), 1.0, -60, -40, 430 * e, 84) } }
    }, back = true) { age < T5 + .4 }
    cust({ g -> if (age > .3 && age < T5) { val y = bot(); g.at(x, y, 0.0, d < 0) { g.rot(if (age < T2) .05 * sin(age * 4) else 0.0); if (age > T2 && age < T3) for (i in 3 downTo 1) { g.alpha = .15; g.img(I.noha, -w / 2, -h - i * 44, w, h) }; g.alpha = 1.0; g.img(I.noha, -w / 2, -h, w, h) } } }) { dt ->
        age += dt; l.i = if (age < T3) .25 * clamp(age) else max(0.0, l.i - dt * 1.4)
        // dva vzdálené kroky
        if (n < 2 && age > .08 + n * .4) { n++; shake = max(shake, 6.0 + n * 2); snd(FxSnd.TEZKY, .25 + n * .12); repeat(5) { dust(rnd(0, W), GY + rnd(0, 20), 1, .6) }; val (u, v) = b.spot(); repeat(6) { stone(u + rnd(-30, 30), v, rnd(-40, 40), rnd(-60, 10), rnd(2, 6)) } }
        if (!hit && age > T3) {
            hit = true; snd(FxSnd.TEZKY); snd(FxSnd.VYBUCH, .8); stop = .15; shake = 34.0; b.shake = 20.0; dimTo = .08; l.i = 1.3; flash = .06; flashC = 0xFFE6C8
            spr(glow(0xFFEBD2), x, GY - 20, 160, 480, .16, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            spr(glow(0xFFC896), x, GY + 4, 240, 1100, .45, sx = .12, wide = true, add = true, al = .5, rot = 0.0, layer = 1, ease = 1)
            repeat(26) { val a = rnd(-PI, 0); smoke(x + rnd(-120, 120), GY - rnd(0, 30), cos(a) * rnd(140, 460), sin(a) * rnd(20, 150), 60, rnd(170, 270), rnd(1.1, 2), .85, I.dustS) }
            repeat(54) { stone(x + rnd(-130, 130), GY - rnd(0, 130), rnd(-480, 480), rnd(-640, -80), rnd(5, 17)) }; repeat(26) { spark(x + rnd(-120, 120), GY - rnd(0, 60), rnd(-520, 520), rnd(-420, -40), 0xFFDCA0, rnd(.2, .6)) }
            for (q in all) if (q.flip == b.flip) q.shake = 18.0
            repeat(4) { val (u, v) = b.surf(); crack(b, u, v, if (b.wall) .8 else .42) }; onHit(1.0)
        }
        if (age > T4) dimTo = 0.0; if (age > T5 + .4) { l.dead = true; false } else true
    }
}

/** Zamořené krysy: smečka proběhne po zemi a zaleze do hradu. [bite] = koušou (ubírají životy). */
internal fun BattleFx.rats(bite: Boolean) {
    val d = dir; val b = if (d > 0) ec else pc; val x0 = if (bite) b.cx - d * (b.side * .5 + 380) else (if (d > 0) pw else ew).cx + d * 20; val n = if (ql < .7) 8 else 12; dimTo = .3
    val l = light(b.cx, GY - 60, 320, 0, 0x8CFF50); var age = 0.0; var h = 0; val E = 2.5; val full = abs(b.cx - x0)
    snd(FxSnd.KRYSY)
    for (i in 0 until n) {
        val del = i * .06 + rnd(0, .08); val sp = rnd(520, 640); val z = rnd(92, 138); val yy = GY + rnd(-10, 22); val ph = rnd(0, 6); val x1 = b.cx + rnd(-.16, .1) * b.s * d; var t = -del; var x = x0 - d * rnd(0, 60)
        cust({ g ->
            if (t > 0) {
                val left = abs(x1 - x); val al = clamp(t * 6) * clamp(left / 46); val c = sin(t * 24 + ph); val im = if (c > 0) I.krysa else I.krysa2; val iw = if (c > 0) z * 1.08 else z; val ih = iw * im.h / im.w      // cval: natažení a přikrčení
                g.alpha = al * .5; g.oval(x, yy + 2, z * .38, 5, 0)
                g.at(x, yy - max(0.0, c) * 8, 0.0, d < 0) { g.rot(c * .07); g.alpha = al; g.img(im, -iw / 2, -ih, iw, ih); g.add { g.alpha = al * .5; g.blit(glow(0x8CFF50), iw * .41, -ih * .72, 16) } }
            }
        }) { dt ->
            t += dt
            if (t > 0) { x += d * sp * dt * (.85 + .15 * sin(t * 9 + ph)); if (R() < dt * 9) dust(x - d * z * .4, yy, 1, .28) }
            t < 2.6 && (x1 - x) * d > 4
        }
    }
    cust { dt ->
        age += dt; val arrive = .12 + full / 600; val on = age > arrive && age < arrive + .9
        l.i = if (on) rnd(.35, .6) else max(0.0, l.i - dt * 2)
        if (on) {
            b.shake = max(b.shake, 2.4)
            if (R() < dt * 14) { val (x, y) = b.spot(.3, .7, .6, .92); smoke(x, y, rnd(-20, 20), rnd(-50, -15), 18, rnd(60, 100), rnd(.8, 1.3), .5, I.green) }
            if (R() < dt * 24) { val (x, y) = b.spot(.3, .7, .55, .92); stone(x, y, rnd(-90, 90), rnd(-160, -10), rnd(2, 5)) }
            if (bite && age > arrive + h * .3 && h < 3) { h++; snd(FxSnd.KREV, .6); shake = max(shake, 5.0); val (u, v) = b.surf(.3, .7, .6, .9); gash(b, V(u - .04, v - .02), V(u + .04, v + .02), 0.0, .01, .8, life = 4.0); onHit(h / 3.0) }
        }
        if (age > arrive + .9) { dimTo = 0.0; if (bite) onHit(1.0) }
        if (age > max(E, arrive + 1.1)) { l.dead = true; false } else true
    }
}

/** Vytvořená karta: světlo přiletí na její místo, rozvine se kruh znaků a karta se v něm zhmotní. */
internal fun BattleFx.conjure(x0: Double, y0: Double, pos: () -> V?, w: Double, h: Double, fly: Double, dur: Double) {
    var (x1, y1) = pos() ?: return; var gone = false
    var age = 0.0; var x = x0; var y = y0; var px = x0; var py = y0; var landed = false; val E = fly + dur + .25; val c1 = 0x64C8FF; val c2 = 0xB478FF; val hi = -min(120.0, abs(y1 - y0) * .5 + 40)
    val l = light(x0, y0, 260, .5, c1); snd(FxSnd.KOUZLO)
    val dia = Path().apply { moveTo(0f, -7f); lineTo(5f, 0f); lineTo(0f, 7f); lineTo(-5f, 0f); close() }
    cust({ g ->
        if (age < fly) { val k = clamp(age * 9); g.add { g.alpha = .6 * k; g.blit(glow(c2), x, y, 110); g.alpha = .9 * k; g.blit(glow(c1), x, y, 56); g.alpha = k; g.blit(glow(0xFFFFFF), x, y, 22) } }
        else {
            val a = age - fly; val k = eo(clamp(a / .25)) * clamp((dur + .2 - a) / .3); val r = h * .62
            if (k > 0) g.add {
                g.alpha = .38 * k; g.blit(glow(c2), x1, y1, w * 2.3, h * 1.9); g.alpha = .3 * k; g.blit(glow(c1), x1, y1, w * 1.5, h * 1.5)
                g.alpha = .7 * k; g.arc(x1, y1, r * (.86 + .14 * k), T * 1.6, T * 1.6 + FX_TAU * .8 * k, c1, 2.2); g.arc(x1, y1, r * .9, -T * 2.2, -T * 2.2 + FX_TAU * .6 * k, c2, 1.4)
                for (i in 0 until 10) { val an = i / 10.0 * FX_TAU + T * 1.3; g.at(x1 + cos(an) * r, y1 + sin(an) * r, an + PI / 2) { g.alpha = .85 * k; g.path(dia, 0xD2E6FF) } }
            }
        }
    }) { dt ->
        age += dt
        val q0 = pos(); if (q0 != null) { x1 = q0.x; y1 = q0.y } else gone = true
        if (age < fly) {
            val e = (age / fly).let { it * it * (3 - 2 * it) }; px = x; py = y; x = lerp(x0, x1, e); y = lerp(y0, y1, e) + hi * 4 * e * (1 - e); l.x = x; l.y = y
            for (i in 0..2) { val q = i / 3.0; spark(lerp(px, x, q) + rnd(-5, 5), lerp(py, y, q) + rnd(-5, 5), rnd(-50, 50), rnd(-50, 50), pickC(c1, c2, 0xFFFFFF), rnd(.25, .6), 60, rnd(1, 2.2)) }
        } else {
            if (!landed) { landed = true; l.x = x1; l.y = y1; l.r = 300.0; l.i = .9; spr(glow(0xE1F0FF), x1, y1, 30, h * 1.7, .22, add = true, al = .9, rot = 0.0, layer = 2, ease = 1, key = true); repeat(18) { val a = rnd(0, FX_TAU); val v = rnd(60, 300); spark(x1, y1, cos(a) * v, sin(a) * v, pickC(c1, c2, 0xFFFFFF), rnd(.3, .7), 0, rnd(1, 2)) } }
            l.i = max(0.0, l.i - dt)
            if (age < fly + dur) { val a = rnd(0, FX_TAU); val q = h * rnd(.6, .85); if (R() < dt * 70) spark(x1 + cos(a) * q, y1 + sin(a) * q, -cos(a) * q * 2.4 - sin(a) * 60, -sin(a) * q * 2.4 + cos(a) * 60, pickC(c1, c2, 0xE6F0FF), .36, 0, rnd(1, 2), 0); if (R() < dt * 26) spark(x1 + rnd(-.5, .5) * w, y1 + h * rnd(-.1, .5), rnd(-12, 12), rnd(-120, -40), pickC(c1, c2), rnd(.5, 1), -20, rnd(1, 2)) }
        }
        if (age > E || gone) { l.dead = true; false } else true
    }
}

/** Hořící karta v ruce: jiskry, kouř a záře kolem; samotné plameny a propalování kreslí FlightOverlay. */
internal fun BattleFx.burn(x: Double, y1: Double, w: Double, h: Double, t0: Double, dur: Double) {
    var age = 0.0; val cx = x + w / 2
    at(t0) { snd(FxSnd.OHEN) }
    cust({ g -> val k = clamp((age - t0 + .25) / .3) * clamp((t0 + dur - age) / .3); if (k > 0) { val y = y1 - h * clamp((age - t0) / dur); g.add { g.alpha = .5 * k * rnd(.85, 1); g.blit(glow(0xFF7820), cx, y, w * 2.4, w * 1.7) } } }) { dt ->
        age += dt
        if (age > t0 && age < t0 + dur) {
            val y = y1 - h * (age - t0) / dur
            if (R() < dt * 60) spark(cx + rnd(-.55, .55) * w, y, rnd(-60, 60), rnd(-260, -80), pickC(0xFFAA46, 0xFF7828, 0xFFDC96), rnd(.4, 1), -40, rnd(1, 2.4))
            if (R() < dt * 16) smoke(cx + rnd(-.4, .4) * w, y - 10, rnd(-16, 16), rnd(-90, -40), w * .2, w * rnd(.6, 1), rnd(.8, 1.4), .5)
            if (R() < dt * 22) stone(cx + rnd(-.5, .5) * w, y, rnd(-40, 40), rnd(-60, 30), rnd(1.5, 3.5), 0x1A1210)     // popel
        }
        age < t0 + dur + .2
    }
}

/** Démon: pařát z trhliny sevře stavbu. */
internal fun BattleFx.demon() {
    val b = target; val d = dir; val h = if (b.wall) 300.0 else 430.0; val w = h * I.sparn.w / I.sparn.h; val x = b.cx - d * (if (b.wall) 88 else 150); var age = 0.0; var hit = 0; val T1 = .4; val T2 = .95; val T3 = 1.25; val T4 = 1.42; val T5 = 2.2; val T6 = 2.7; dimTo = .55; val l = light(b.cx - d * 60, GY, 480, 0, 0xFF5A19)
    fun up() = if (age < T1) 0.0 else if (age < T2) eo((age - T1) / (T2 - T1)) else if (age < T5) 1.0 else 1 - clamp((age - T5) / (T6 - T5)).pow(1.6)
    fun rt() = if (age < T2) -.22 else if (age < T3) lerp(-.22, -.3, eo((age - T2) / (T3 - T2))) else if (age < T4) lerp(-.3, .3, ((age - T3) / (T4 - T3)).pow(2)) else .3 + .02 * sin(age * 34) * (if (age < T5) 1 else 0)
    // Zápěstí zaostává za paží (nápřah dozadu, švihnutí do zdi), prsty se rozevřou a pak drtí
    fun sm(a: Double, z: Double, v: Double) = clamp((v - a) / (z - a)).let { it * it * (3 - 2 * it) }
    fun wrist() = if (age < T2) lerp(.55, -.12, eo(clamp((age - T1) / (T2 - T1)))) + .07 * sin(age * 7) else if (age < T3 + .05) lerp(-.12, -.62, eo((age - T2) / (T3 + .05 - T2))) else if (age < T4 + .06) lerp(-.62, .5, ((age - T3 - .05) / (T4 + .01 - T3)).pow(1.6)) else if (age < T5) .36 + .14 * exp(-(age - T4) * 6) + .05 * sin(age * 13) else lerp(.36, -.35, eo(clamp((age - T5) / .35)))
    fun curl() = if (age < T2) lerp(.5, -.12, eo(clamp((age - T1 - .1) / (T2 - T1 - .1)))) + .06 * sin(age * 9) else if (age < T4 - .05) lerp(-.12, -.32, eo((age - T2) / (T4 - .05 - T2))) else if (age < T5) .42 * eo(clamp((age - T4 + .05) / .14)) + .09 * sin(age * 13) else lerp(.42, -.05, clamp((age - T5) / .3))
    val nx = 10; val ny = 18; val verts = FloatArray((nx + 1) * (ny + 1) * 2)
    fun bend() {
        val wa = wrist(); val ca = curl(); var i = 0
        for (r in 0..ny) for (q in 0..nx) {
            val u = q / nx.toDouble(); val v = r / ny.toDouble(); var px = (u - .42) * w; var py = (v - 1) * h
            fun turn(pu: Double, pv: Double, an: Double) { val ox = (pu - .42) * w; val oy = (pv - 1) * h; val c = cos(an); val s = sin(an); val dx = px - ox; val dy = py - oy; px = ox + dx * c - dy * s; py = oy + dx * s + dy * c }
            turn(.5, .3, ca * sm(.46, .85, u) * (1 - sm(.3, .38, v)))            // prsty shora
            turn(.48, .43, -ca * .8 * sm(.5, .85, u) * sm(.33, .4, v) * (1 - sm(.5, .58, v)))   // palec zdola
            turn(.3, .58, wa * (1 - sm(.45, .66, v)))                            // zápěstí
            turn(.3, .95, wa * .18 * (1 - sm(.6, 1.0, v)))                       // předloktí trochu s ním
            verts[i++] = px.toFloat(); verts[i++] = py.toFloat()
        }
    }
    cust({ g -> val k = eo(clamp(age / T1)); val a = clamp((T6 + .5 - age) / .5); g.at(b.cx - d * 70, GY + 14) { g.alpha = a; g.img(I.trhlina, -230 * k, -38, 460 * k, 78); g.add { g.alpha = a * .6; g.img(I.trhlina, -230 * k, -38, 460 * k, 78); g.alpha = a * .5 * k; g.img(glow(0xFF5A14), -260, -46, 520, 92) } } }, back = true) { age < T6 + .5 }
    cust({ g -> val u = up(); if (u > .01) { g.c.save(); g.c.clipRect(-200f, -200f, (W + 200).toFloat(), (GY + 14).toFloat()); g.at(x, GY + 24 + (1 - u) * h, 0.0, d < 0) { g.rot(rt()); bend(); g.alpha = 1.0; g.mesh(I.sparn, nx, ny, verts); g.add { g.alpha = .4 + .12 * sin(T * 8); g.mesh(I.sparn, nx, ny, verts); g.alpha = .4; g.img(glow(0xFF5014), -w * .5, -h * .55, w, h * .6) } }; g.c.restore() } }) { dt ->
        age += dt; l.i = if (age < T4) clamp(age / T1) * rnd(.6, .85) else max(if (age < T5) .6 else 0.0, l.i - dt)
        if (age < T6 && R() < dt * 40) flame(b.cx - d * rnd(-40, 190), GY + 16, rnd(50, 100))
        if (age < T2) { shake = max(shake, 4.0); if (R() < dt * 40) stone(x + rnd(-70, 90), GY, rnd(-120, 120), rnd(-380, -120), rnd(3, 10)); if (R() < dt * 20) dust(x + rnd(-80, 80), GY, 1, .7) }
        if (age > T1 && age < T6 && R() < dt * 30) spark(x + rnd(-60, 60), GY - rnd(0, h * .7), rnd(-40, 40), rnd(-180, -60), 0xFF8232, gv = -40)
        if (hit == 0 && age > T4) { hit = 1; snd(FxSnd.VYBUCH, .8); stop = .1; shake = 20.0; b.shake = 16.0; l.i = 1.5; val (cx, cy) = b.P(.5, b.gv - b.hv * .55); explosion(cx, cy, if (b.wall) .5 else .7); scorch(b, cx, cy, .4); onHit(.65) }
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
    cust { dt -> g0 += dt; val on = g0 > .85 && g0 < 1.9; l.i = if (on) .6 + .25 * sin(g0 * 15) else max(0.0, l.i - dt * 1.6); if (on) b.shake = max(b.shake, 2.2); if (g0 > 1 + h * .3 && h < 3) { h++; snd(FxSnd.KREV, .6); onHit(h / 3.0) }; if (g0 > 2.3 && h == 3) { h = 4; onHeal(); light(bx, by, 360, .8, 0xFF323C, 1.6); dimTo = 0.0 }; if (g0 > 3.1) { l.dead = true; false } else true }
}

/** Prokletí: nad stavbou se zjeví kostěná maska, z očí jí tečou slzy kletby a stékají po zdivu. */
internal fun BattleFx.curse() {
    val b = target; val d = dir; val top = GY - b.s * b.hv; val mh = if (b.wall) 205.0 else 235.0; val mw = mh * I.maska.w / I.maska.h
    val mx = (b.cx - d * (if (b.wall) 78.0 else b.side * .24 + 46)).coerceIn(mw, max(mw, W - mw)); val my0 = max(mh * .56, top - (if (b.wall) 90 else 0)); var age = 0.0; var hit = false
    val T0 = .42; val T1 = 1.2; val T2 = 1.85; val E = 2.5; dimTo = .62; val l = light(mx, my0, 420, 0, 0x963CFF); var rate = 0.0
    val (bx, by) = b.P(.5, b.gv - b.hv * .45)
    fun vis() = clamp((age - .06) / T0) * clamp((T2 + .4 - age) / .4)
    fun my() = my0 + sin(age * 2.4) * 5 - (if (age > T2) (age - T2) * 70 else 0.0) + (1 - eo(clamp(age / .6))) * -26
    fun tilt() = d * (.16 * eo(clamp((age - .35) / .5)) + .02 * sin(age * 3.1))
    // oči masky: bližší a vzdálenější (podíly obrázku)
    val eyes = listOf(V(0.540, 0.434), V(0.795, 0.429))
    fun eye(n: Int): V { val x = d * (eyes[n].x - .5) * mw; val y = (eyes[n].y - .5) * mh; val c = cos(tilt()); val s = sin(tilt()); return V(mx + x * c - y * s, my() + x * s + y * c) }
    fun fire() = clamp((age - T0) / .2) * clamp((T2 - age) / .35)
    // Slza: kapka po oblouku od oka na stavbu s krátkým ohonem
    fun tear(n: Int) {
        val (x0, y0) = eye(n); val (tx, ty) = b.spot(.2, .8, .12, .8); val F = rnd(.34, .5); var t = 0.0; val w = rnd(5, 10); val up = rnd(10, 46); val im = pick(I.violet); val fat = R() < .3
        fun pos(q: Double) = V(lerp(x0, tx, q * .55 + q * q * .45), lerp(y0, ty, q * q) - up * 2 * q * (1 - q))
        cust({ g ->
            val q = clamp(t / F); val (x, y) = pos(q); val (px, py) = pos(max(0.0, q - .16))
            g.add { g.alpha = .55; g.line(px, py, x, y, 0x8C3CFF, w); g.alpha = .9; g.line((px + x) / 2, (py + y) / 2, x, y, 0xE6C8FF, w * .4); g.alpha = .6; g.blit(glow(0xA050FF), x, y, w * 4.5) }
            if (fat) { g.alpha = .9; g.blit(im, x, y, 34, 58, atan2(y - py, x - px) - PI / 2) }
        }) { dt ->
            t += dt
            if (t < F) true else {
                spr(glow(0xC896FF), tx, ty, 16, 64, .2, add = true, rot = 0.0, ease = 1); repeat(2) { spark(tx, ty, rnd(-110, 110), rnd(-150, 10), pickC(0xB46EFF, 0xE6C8FF), rnd(.25, .5), 420, rnd(1, 2)) }
                if (R() < .35) smoke(tx, ty, rnd(-24, 24), rnd(-40, -8), 16, rnd(60, 96), rnd(.7, 1.2), .55, I.violetSmoke)
                drip(tx, ty)
                false
            }
        }
    }
    cust({ g -> val k = vis(); if (k > 0) { g.add { g.alpha = .5 * k; g.blit(glow(0x7828E6), mx, my(), mh * 1.9); g.alpha = .22 * k; g.blit(glow(0xD2A0FF), mx, my() - mh * .05, mh * .95) } } }, back = true) { age < E }
    cust({ g ->
        val k = vis(); if (k <= .01) return@cust
        val sc = lerp(.72, 1.0, eo(clamp(age / .55))) * (1 + (if (age > T2) (age - T2) * .25 else 0.0)); val f = fire() * (.82 + .18 * sin(T * 31)); val jig = if (age in T0..T2) rnd(-1.2, 1.2) else 0.0
        g.at(mx + jig, my(), 0.0) { g.rot(tilt()); g.at(0.0, 0.0, 0.0, d < 0, sx = sc, sy = sc) {
            g.alpha = k; g.img(I.maska, -mw / 2, -mh / 2, mw, mh)
            if (f > 0) g.add {
                for (e in eyes) { val x = (e.x - .5) * mw; val y = (e.y - .5) * mh; g.alpha = clamp(f); g.img(glow(0x8228FF), x - mh * .13, y - mh * .1, mh * .26, mh * .2); g.img(glow(0xDCB4FF), x - mh * .055, y - mh * .035, mh * .11, mh * .07); g.alpha = .9 * clamp(f); g.img(glow(0xFFFFFF), x - mh * .022, y - mh * .016, mh * .044, mh * .032) }
                g.alpha = .45 * clamp(f); g.img(glow(0x6E1EDC), (0.685 - .5) * mw - mh * .12, (0.688 - .5) * mh - mh * .1, mh * .24, mh * .2)
            }
        } }
    }) { dt ->
        age += dt; val q = clamp((age - T0) / (T1 - T0)); l.i = if (hit) max(0.0, l.i - dt * 1.4) else .55 * clamp(age / T0); l.x = lerp(mx, bx, q); l.y = lerp(my(), by, q)
        if (age < T0 + .1 && R() < dt * 46) { val a = rnd(0, FX_TAU); val r = rnd(.35, .7) * mh; smoke(mx + cos(a) * r, my() + sin(a) * r, -cos(a) * r * 1.4, -sin(a) * r * 1.4, rnd(36, 60), rnd(70, 110), rnd(.4, .7), .6, I.violetSmoke) }
        if (age > T0 && age < T2 - .2) { rate += dt * (if (age < T1) 38 else 24) * ql.coerceAtLeast(.5); while (rate > 1) { rate -= 1.0; tear(if (R() < .6) 0 else 1) } }
        if (age > T2 && age < T2 + .4 && R() < dt * 70) smoke(mx + rnd(-.3, .3) * mw, my() + rnd(-.4, .4) * mh, rnd(-40, 40), rnd(-90, -30), 34, rnd(80, 130), rnd(.6, 1.0), .6, I.violetSmoke)
        if (!hit && age > T1) {
            hit = true; stop = .07; shake = 10.0; b.shake = 12.0; l.i = 1.4; flash = .05; flashC = 0xAA64FF; dimTo = .3
            spr(glow(0xDCB4FF), bx, by, 120, 520, .3, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(26) { val a = rnd(0, FX_TAU); val v = rnd(120, 420); spark(bx, by, cos(a) * v, sin(a) * v - 60, pickC(0xB46EFF, 0xE6C8FF)) }
            repeat(9) { smoke(bx + rnd(-50, 50), by + rnd(-70, 70), rnd(-60, 60), rnd(-90, -20), 40, rnd(150, 210), rnd(1.1, 1.9), .7, I.violetSmoke) }
            repeat(4) { val (x, y) = b.spot(); scorch(b, x, y, if (b.wall) .5 else .3, cool = .01) }
            onHit(1.0)
        }
        if (age > T2) dimTo = 0.0; if (age > E) { l.dead = true; false } else true
    }
}
/** Kapka kletby stékající po stavbě. */
private fun BattleFx.drip(x: Double, y: Double) {
    if (R() > .5 * ql) return
    var t = 0.0; val life = rnd(.9, 1.5); val v = rnd(26, 60); val w = rnd(3, 5.5)
    cust({ g ->
        val y1 = min(GY, y + v * t); val k = clamp((life - t) / .4)
        g.alpha = .5 * k; g.line(x, y, x, y1, 0x1E0A32, w)
        g.add { g.alpha = .5 * k; g.line(x, max(y, y1 - 22), x, y1, 0x9646FF, w * .7); g.alpha = .7 * k; g.blit(glow(0xC88CFF), x, y1, w * 4) }
    }) { dt -> t += dt; t < life }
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
                if (t > .18) { snd(FxSnd.KRYSTAL, if (big) 1.0 else .6); if (big) snd(FxSnd.TEMNY, 1.33); st = .001; stop = max(stop, if (big) .1 else .015); shake = max(shake, if (big) 22.0 else 8.0); b.shake = if (big) 16.0 else 8.0; light(tx, ty, if (big) 520 else 240, if (big) 1.5 else .8, 0xFF8C32, 4.5); repeat(if (big) 40 else 12) { val q = rnd(0, FX_TAU); val z = rnd(80, 480); spark(tx, ty, cos(q) * z, sin(q) * z - 80, pickC(0xFF963C, 0xFFD282)) }; repeat(if (big) 18 else 5) { stone(tx, ty, rnd(-240, 240), rnd(-340, -20), rnd(3, 10)) }; crack(b, u, v, if (b.wall) .7 else if (big) .55 else .3, 3.6); if (big) { explosion(tx, ty, .55); flash = .05; flashC = 0xFF963C }; onHit(if (big) 1.0 else (i + 1) * .06) }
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
            if (age > R1 + h * .28 && h < 3) { h++; snd(FxSnd.KOV, .75); stop = .035; shake = max(shake, 12.0); b.shake = 12.0; onHit(h / 3.0); repeat(4) { dust(b.cx - d * b.side * .3, GY - 4, 1, .8) } }
        }
        if (age > E - .6) dimTo = 0.0; if (age > E + .3) { l.dead = true; false } else true
    }
}

internal fun BattleFx.raider() {
    val b = target; val s = src(); val d = dir; dimTo = .28
    for (i in 0..1) at(i * .25) {
        val x0 = s.cx + d * 110; val y0 = GY - s.s * (.42 + .1 * i); val (u, v) = b.surf(.34, .62, .35, .7); val (x1, y1) = b.P(u, v); val F = .5; val w = 118.0; val h = w * I.sekera.h / I.sekera.w; var t = 0.0; var x = x0; var y = y0; var r = 0.0
        cust({ g -> for (k in 3 downTo 0) { g.alpha = if (k > 0) .14 else 1.0; g.at(x - d * k * 16, y, 0.0, d < 0) { g.rot(r - k * .35); g.img(I.sekera, -w / 2, -h / 2, w, h) } } }) { dt ->
            t += dt; val e = clamp(t / F); x = lerp(x0, x1, e); y = lerp(y0, y1, e) - 46 * 4 * e * (1 - e); r += dt * 21
            if (e < 1) true else {
                if (i > 0) snd(FxSnd.KOV)
                stop = .05; shake = max(shake, 10.0); b.shake = 10.0; light(x1, y1, 220, .8, 0xFFDCAA, 6); repeat(22) { spark(x1, y1, -d * rnd(-120, 460), rnd(-340, 80), 0xFFE6B4, rnd(.2, .5)) }; repeat(12) { stone(x1, y1, -d * rnd(-80, 260), rnd(-320, 0), rnd(3, 9)) }; gash(b, V(u - .06, v - .1), V(u + .04, v + .1), .02, 0.0, 1.2); onHit(if (i == 0) .5 else 1.0)
                var q = 0.0; cust({ g -> g.alpha = clamp((1.8 - q) / .4); g.at(x1 - d * 26, y1 - 16, 0.0, d < 0) { g.rot(.5 + sin(q * 40) * exp(-q * 8) * .14); g.img(I.sekera, -w * .5, -h / 2, w, h) } }) { d2 -> q += d2; q < 1.8 }
                false
            }
        }
    }
    at(.9) { dimTo = 0.0; steal(listOf(1 to 3), .1, "") }
}

/** Zvuková vlna (bubny, pokřik): malované srpky letící k cíli. */
private fun BattleFx.wave(x: Double, y: Double, k: Double, b: Bld, d: Int) {
    var t = 0.0
    cust({ g -> val e = t / .65; for (i in 0..1) { val r = (60 + e * 900 - i * 70) * k; if (r < 24) continue; g.at(x, y, 0.0, d < 0, sy = .9) { g.crescent(I.svihK, 0.0, 0.0, .55, r, clamp((1 - e) * 1.4) * (.8 - .25 * i), false, false) } } }) { dt -> t += dt; t < .65 }
    at(.34) { shake = max(shake, 8.0); b.shake = max(b.shake, 9.0); repeat(8) { i -> val (q, z) = b.spot(.2, .8, .15, .85); stone(q, z, rnd(-60, 160) * d, rnd(-160, 30), rnd(3, 8)); if (i < 4) smoke(q, z, d * rnd(10, 70), rnd(-20, 30), 16, rnd(60, 90), rnd(.6, 1), .5, I.dustS) } }
}
internal fun BattleFx.drums() {
    val b = target; val d = dir; val x = (if (d > 0) pw else ew).cx + d * 140; val w = 170.0; val h = w * I.buben.h / I.buben.w; var age = 0.0; var n = 0; var sq = 0.0; val beats = doubleArrayOf(.35, .56, .72); val E = 2.0; dimTo = .36; val l = light(x, GY - 120, 300, .3, 0xFF4632)
    cust({ g -> val al = clamp(age / .3) * clamp((E - age) / .4); g.at(x, GY + 14) { g.alpha = al * .6; g.oval(0, 2, w * .5, 12, 0); g.at(0.0, 0.0, sx = 1 + .07 * sq, sy = 1 - .09 * sq) { g.alpha = al; g.img(I.buben, -w / 2, -h, w, h); g.add { g.alpha = al * .6 * sq; g.img(glow(0xFF5A3C), -w * .7, -h * 1.25, w * 1.4, h) } } } }) { dt ->
        age += dt; sq *= exp(-dt * 9); l.i = .25 + sq * .8
        if (n < 3 && age > beats[n]) { n++; val m = n; sq = 1.0; shake = max(shake, 6.0); wave(x + d * 30, GY - h * .75, 1.0, b, d); repeat(12) { val a = rnd(-PI, 0); spark(x + rnd(-40, 40), GY - h * .9, cos(a) * rnd(60, 220), sin(a) * rnd(80, 320), 0xFF825A, .5) }; repeat(3) { dust(x + rnd(-70, 70), GY + 8, 1, .5) }; at(.34) { onHit(m / 3.0) } }
        if (age > E - .5) dimTo = 0.0; if (age > E) { l.dead = true; false } else true
    }
}
internal fun BattleFx.warcry() {
    val b = target; val s = src(); val d = dir; val x = s.cx + d * 90; val y = GY - s.s * .45; var age = 0.0; dimTo = .45; val l = light(x, y, 420, 0, 0xFF3228)
    cust({ g -> val k = clamp(age / .45) * clamp((.9 - age) / .25); if (k > 0) g.add { g.alpha = .5 * k; g.blit(glow(0xFF3228), x, y, 260 * k) } }) { dt -> age += dt; l.i = if (age < .5) age else max(0.0, l.i - dt); if (age < .5 && R() < dt * 70) { val a = rnd(0, FX_TAU); val q = rnd(80, 180); spark(x + cos(a) * q, y + sin(a) * q, -cos(a) * q * 3, -sin(a) * q * 3, 0xFF5A46, .3, 0, drag = 0) }; if (age > 1.8) { l.dead = true; false } else true }
    listOf(.48, .58, .68).forEachIndexed { i, t -> at(t) { wave(x, y, 1.05, b, d); shake = max(shake, 12.0); if (i == 0) { flash = .05; flashC = 0xFF3C28 }; repeat(8) { spr(pick(I.bloodFire), x, y + rnd(-30, 30), rnd(40, 70), rnd(120, 170), rnd(.4, .65), d * rnd(500, 1100), rnd(-190, 190), drag = 1.4, add = R() < .5, al = .55, vr = rnd(-3, 3), fi = .1) } } }
    at(.95) { snd(FxSnd.TEZKY, .8); stop = .06; b.shake = 15.0; onHit(1.0); dimTo = 0.0; repeat(3) { val (q, z) = b.surf(); crack(b, q, z, if (b.wall) .6 else .32) } }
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
        if (!hit && age > T2) { hit = true; snd(FxSnd.TEZKY, .6); stop = .12; shake = 24.0; b.shake = 16.0; dimTo = .05; l.i = 1.5; flash = .06; flashC = 0xFFDCA0; spr(glow(0xFFE6B4), x, GY, 300, 1100, .5, sx = .14, wide = true, add = true, al = .8, rot = 0.0, layer = 1, ease = 1); repeat(44) { val a = rnd(-PI, 0); spark(x, GY, cos(a) * rnd(120, 680), sin(a) * rnd(100, 560), pickC(0xFFDC96, 0xFFB45A)) }; repeat(30) { stone(x + rnd(-50, 50), GY - rnd(0, 120), rnd(-340, 340), rnd(-520, -80), rnd(4, 13)) }; repeat(9) { dust(x + rnd(-150, 150), GY - 3, 1, 1.1) }; val (u, v) = b.inv(x, GY - b.s * .36); gash(b, V(u, v - .22), V(u + .01, v + .2), .015, 0.0, 2.4); onHit(1.0) }
        if (age > E) { l.dead = true; false } else true
    }
}

internal fun BattleFx.goblin() {
    val b = target; val d = dir; val w = if (b.wall) 105.0 else 125.0; val h = w * I.goblin.h / I.goblin.w; val x0 = (if (d > 0) pw else ew).cx + d * 60; val xe = b.cx - d * (b.side * .4 + 30); var age = 0.0; var hit = false; val R1 = .95; val E = 2.2; dimTo = .2; val l = light(x0, GY - 80, 170, .6, 0xFF963C)
    fun xx(): Double { val back = age > R1 + .2; val q = if (back) clamp((age - R1 - .2) / .85) else clamp(age / R1); return if (back) lerp(xe, x0, q) else lerp(x0, xe, q) }
    cust({ g -> val back = age > R1 + .2; val x = xx(); val al = clamp(age * 5) * clamp((E - age) / .3); val run = age < R1 || back; val bob = if (run) abs(sin(age * 12)) * 26 else 0.0; g.alpha = al * .5; g.oval(x, GY + 10, w * .3 * (1 - bob / 80), 6, 0)
        g.at(x, GY + 10 - bob, 0.0, d * (if (back) -1 else 1) < 0) { g.rot(if (run) sin(age * 12) * .12 else -.15); g.alpha = al; g.img(I.goblin, -w / 2, -h, w, h); g.add { g.alpha = al * .6 * rnd(.85, 1); g.img(glow(0xFF963C), w * .1, -h * 1.1, 80, 80) } } }) { dt ->
        age += dt; val x = xx(); l.x = x + d * 30; if (R() < dt * 18) dust(x, GY + 6, 1, .35)
        if (!hit && age > R1) { hit = true; snd(FxSnd.OHEN, .8); shake = max(shake, 5.0); b.shake = 6.0; repeat(20) { at(rnd(0, .9)) { val (fx, fy) = b.spot(.2, .5, .6, .9); flame(fx, fy, rnd(54, 90)) } }; repeat(18) { spark(xe + d * 40, GY - 70, rnd(-60, 200) * d, rnd(-260, 20)) }; onHit(1.0); at(.2) { steal(listOf(0 to 1), .1, "") } }
        if (age > R1 + .5) dimTo = 0.0; if (age > E) { l.dead = true; false } else true
    }
}

// ── Krádeže a sabotáže ───────────────────────────────────────────────────────
private val RC = intArrayOf(0x4696FF, 0xEB463C, 0xD7D7C8, 0xFF8C28)
private fun BattleFx.tile(me: Boolean, i: Int): FxTile = tiles[(if (me) 0 else 4) + i] ?: FxTile(if (me) 40.0 + i * 92 else W - 400 + i * 92, 14.0, 84.0, 66.0).also { tiles[(if (me) 0 else 4) + i] = it }

private fun BattleFx.orb(i: Int, del: Double, hi: Double, d: Int, style: String) = at(del) {
    val a = tile(d < 0, i); val z = tile(d > 0, i); val x0 = a.x + a.w / 2; val y0 = a.y + a.h / 2; val x1 = z.x + z.w / 2; val y1 = z.y + z.h / 2; a.sh = 4.0; a.gl = .7; a.gc = RC[i]; cur.onSteal(i, false)
    var t = 0.0; var x = x0; var y = y0; val F = when (style) { "path" -> .95; "net" -> .9; "fire" -> .65; else -> .75 }; val w = rnd(0, FX_TAU); val im = I.icons[i]; val z0 = if (style == "net") 36.0 else 30.0; val k = z0 / max(im.w, im.h)
    repeat(8) { spark(x0, y0, rnd(-110, 110), rnd(-110, 110), RC[i], .4, 0) }
    cust({ g -> g.add { g.alpha = .75; g.blit(glow(RC[i]), x, y, z0 * 2.9) }; g.alpha = 1.0; if (style == "path") g.blit(I.balvan, x, y, z0 * 1.24, z0 * 1.24, t * 4); g.blit(im, x, y, im.w * k, im.h * k, if (style == "agent") t * 7 else 0.0)
        if (style == "net") g.add { g.alpha = .8; g.arc(x, y, z0 * .95, 0.0, FX_TAU, 0x78C8FF, 1.6); for (j in 0..2) g.at(x, y, T * 2 + j) { g.arc(0, 0, z0 * .95, 0.0, FX_TAU, 0x78C8FF, 1.6, .25 + .3 * j) } }
        if (style == "chain") g.add { val l = hypot(x1 - x, y1 - y); g.alpha = .8; g.at(x, y, atan2(y1 - y, x1 - x)) { g.img(I.bolt[(T * 18).toInt() % 4], 0, -30, l, 60) } } }) { dt ->
        t += dt; val e = clamp(t / F); val q = e * e * (3 - 2 * e); x = lerp(x0, x1, q); y = lerp(y0, y1, q) + hi * 4 * q * (1 - q) + sin(t * 8 + w) * 8 * (1 - e); if (R() < .6) spark(x + rnd(-6, 6), y + rnd(-6, 6), rnd(-30, 30), rnd(-30, 30), RC[i], .45, 0, rnd(1, 2))
        if (R() < .3) { if (style == "thief" || style == "spy") spr(pick(I.dark), x, y, 16, 60, .5, al = .6) else spr(glow(RC[i]), x, y, 20, 4, .5, add = true, al = .6, rot = 0.0) }
        if (e < 1) true else { cur.onSteal(i, true); z.gl = .9; z.gc = RC[i]; repeat(10) { val a2 = rnd(0, FX_TAU); spark(x1, y1, cos(a2) * rnd(60, 200), sin(a2) * rnd(60, 200), RC[i], .5, 200) }; false }
    }
}
/** Krádež surovin: seznam (surovina, počet); [style] = způsob letu. */
internal fun BattleFx.steal(want: List<Pair<Int, Int>>, gap: Double, style: String) {
    // Letí jen tolik, kolik oběť opravdu měla
    val list = want.map { (i, n) -> i to min(n, cur.avail?.get(i) ?: n) }.filter { it.second > 0 }
    if (list.isEmpty()) return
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
/** Získané suroviny: vyletí ze zahrané karty a vsáknou se do mých políček ([list] = surovina, počet). */
internal fun BattleFx.gain(me: Boolean, list: List<Pair<Int, Int>>, onLand: ((Int) -> Unit)? = null) {
    val c = slot ?: V(W / 2, GY - 190); val seq = ArrayList<Int>()
    for (r in 0 until list.maxOf { min(it.second, 16) }) for (l in list) if (r < min(l.second, 16)) seq.add(l.first)
    val gap = min(.075, .6 / seq.size)
    seq.forEachIndexed { n, i -> at(n * gap) {
        val z = tile(me, i); val x1 = z.x + z.w / 2; val y1 = z.y + z.h / 2; val im = I.icons[i]; val k = 30.0 / max(im.w, im.h); val an = rnd(0, FX_TAU); val kick = rnd(50, 110); val F = rnd(.62, .78)
        val kx = c.x + cos(an) * kick; val ky = c.y + sin(an) * kick * .8 + 40; var t = 0.0; var x = c.x; var y = c.y; val ph = rnd(0, 6)
        repeat(4) { spark(x, y, rnd(-90, 90), rnd(-90, 90), RC[i], .35, 0) }
        cust({ g -> g.add { g.alpha = .7; g.blit(glow(RC[i]), x, y, 78) }; g.alpha = 1.0; g.blit(im, x, y, im.w * k, im.h * k, .25 * sin(t * 9 + ph)) }) { dt ->
            t += dt; val e = clamp(t / F); val q = e * e * (3 - 2 * e); val u = 1 - q      // z karty se rozletí a pak se stočí k políčku
            x = u * u * c.x + 2 * u * q * kx + q * q * x1; y = u * u * c.y + 2 * u * q * ky + q * q * y1
            if (R() < .5) spark(x + rnd(-5, 5), y + rnd(-5, 5), rnd(-25, 25), rnd(-25, 25), RC[i], .4, 0, rnd(1, 2))
            if (e < 1) true else { onLand?.invoke(i); z.gl = 1.0; z.gc = RC[i]; snd(FxSnd.ZISK, .6); spr(glow(RC[i]), x1, y1, 30, 120, .25, add = true, al = .8, rot = 0.0, ease = 1); repeat(8) { val a = rnd(0, FX_TAU); spark(x1, y1, cos(a) * rnd(50, 170), sin(a) * rnd(50, 170), RC[i], .45, 200) }; false }
        }
    } }
}

/** Získaný důl: úlomky z karty se zarazí do políčka, protáhne se jím žíla a krumpáč ji třikrát nasekne ([done] = důl je otevřený). */
internal fun BattleFx.mineGain(me: Boolean, list: List<Pair<Int, Int>>, done: (Int) -> Unit) {
    val c = slot ?: V(W / 2, GY - 190)
    list.forEachIndexed { k, (i, cnt) -> at(k * .34) {
        val z = tile(me, i); val cx = z.x + z.w / 2; val cy = z.y + z.h / 2; val col = intArrayOf(0x4696FF, 0xEB463C, 0xD29A3C, 0xFF8C28)[i]; val lite = intArrayOf(0xD2EBFF, 0xFFE6BE, 0xFFE6AA, 0xFFEBC8)[i]; val fly = .42; val n = min(cnt, 4)
        // úlomky
        val shard = I.obsidian.tint(0xFFFFFF, (col shr 1) and 0x7F7F7F)
        for (q in 0 until n) { val bx = cx + (q - (n - 1) / 2.0) * 16; val by = z.y + z.h * .7; val an = rnd(-.5, .5); val del = q * .07; var t = -del; var x = c.x; var y = c.y; val kx = (c.x + bx) / 2 + rnd(-40, 40); val ky = min(c.y, by) - rnd(50, 110); val w = 20.0; val h = w * shard.h / shard.w; var hit = false; var st = 0.0
            cust({ g -> if (t > 0) { val a = clamp((1.5 - st) / .4); g.add { g.alpha = .7 * a; g.blit(glow(col), x, y, if (hit) 60 else 84) }; g.alpha = a; g.at(x, y, if (hit) PI + an * .4 else t * 14) { g.img(shard, -w / 2, if (hit) -h * .75 else -h / 2, w, h) } } }) { dt ->
                t += dt
                if (t > 0 && !hit) {
                    val e = clamp(t / fly).pow(1.4); val u = 1 - e; x = u * u * c.x + 2 * u * e * kx + e * e * bx; y = u * u * c.y + 2 * u * e * ky + e * e * by
                    repeat(2) { spark(x + rnd(-4, 4), y + rnd(-4, 4), rnd(-30, 30), rnd(-30, 30), col, .4, 0, rnd(1, 2)) }
                    if (t >= fly) { hit = true; z.sh = 7.0; z.gl = .4; z.gc = col; snd(FxSnd.KAMEN, .5); repeat(8) { stone(bx, by, rnd(-120, 120), rnd(-190, -20), rnd(2, 4.5)) }; repeat(10) { spark(bx, by, rnd(-160, 160), rnd(-200, 20), lite, rnd(.25, .5), 400, rnd(1, 2)) } }
                } else if (hit) st += dt
                st < 1.5
            }
        }
        // žíla: lomená čára zespodu nahoru s odbočkami
        val seg = 11; val pts = Array(seg + 1) { s -> V(cx + (if (s == 0 || s == seg) 0.0 else rnd(-.17, .17) * z.w) + (s - seg / 2.0) / seg * z.w * .22 * (if (i % 2 == 0) 1 else -1), z.y + z.h * (.96 - .9 * s / seg)) }
        val br = List(4) { val s = 2 + it * 2; val sd = if (it % 2 == 0) 1 else -1; Triple(s, V(pts[s].x + sd * rnd(.1, .2) * z.w, pts[s].y - rnd(.02, .1) * z.h), V(pts[s].x + sd * rnd(.22, .36) * z.w, pts[s].y - rnd(-.04, .14) * z.h)) }
        val gems = List(6) { val s = 1 + it * 9 / 6; Triple(s, rnd(-5, 5), rnd(4, 7)) }
        val dia = Path().apply { moveTo(0f, -1.5f); lineTo(1f, 0f); lineTo(0f, 1.5f); lineTo(-1f, 0f); close() }
        val strikes = doubleArrayOf(fly + .42, fly + .66, fly + .9); var age = 0.0; var hitN = 0; var pulse = 0.0; val E = fly + 1.75; val pz = 46.0
        cust({ g ->
            val grow = eo(clamp((age - fly) / .4)); val a = clamp((E - age) / .6)
            if (grow > 0 && a > 0) {
                val f = grow * seg; val w0 = 1 + .9 * pulse
                fun ln(p: V, q: V, kk: Double) { g.alpha = .3 * a; g.line(p.x, p.y, q.x, q.y, col, 9.0 * kk * w0); g.alpha = .85 * a; g.line(p.x, p.y, q.x, q.y, col, 3.6 * kk * w0); g.alpha = a; g.line(p.x, p.y, q.x, q.y, lite, 1.5 * kk) }
                if (i == 2) { g.alpha = .8 * a; for (s in 0 until seg) if (s < f) g.line(pts[s].x, pts[s].y, pts[s + 1].x, pts[s + 1].y, 0x0A0806, 6.0) }      // kámen: tmavá puklina pod rudou
                g.add {
                    for (s in 0 until seg) { if (s >= f) break; val p = pts[s]; val q = pts[s + 1]; val u = min(1.0, f - s); ln(p, V(lerp(p.x, q.x, u), lerp(p.y, q.y, u)), 1.0) }
                    for ((s, m, e) in br) if (f > s + .5) { ln(pts[s], m, .6); if (f > s + 1.5) ln(m, e, .42) }
                    for ((s, o, r) in gems) if (f > s) { val p = pts[s]; g.at(p.x + o, p.y, sx = r * (1 + .3 * pulse), sy = r * (1 + .3 * pulse)) { g.alpha = a * (.6 + .4 * sin(T * 11 + s)); g.path(dia, lite) } }
                    g.alpha = (.14 + .16 * pulse) * a; g.blit(glow(col), cx, cy, z.w * 1.4, z.h * 1.4)
                }
            }
            // krumpáč: nápřah a sek
            val pa = clamp((age - fly - .18) / .15) * clamp((strikes[2] + .42 - age) / .2)
            if (pa > 0) {
                val nx = strikes.firstOrNull { it >= age }; val pv = strikes.lastOrNull { it < age }; val rU = -.95; val rD = .02
                val rot = if (nx == null) lerp(rD, rU * .4, eo(clamp((age - strikes[2] - .08) / .3))) else { val left = nx - age; if (left < .07) lerp(rD, rU, left / .07) else if (pv != null) lerp(rD, rU, eo(clamp((age - pv - .03) / .12))) else rU }
                g.alpha = pa; g.at(cx + pz * 1.15, cy + pz * .2, 0.0, true) { g.rot(rot); g.img(I.krumpac, 0, -pz, pz * I.krumpac.w / I.krumpac.h, pz) }
            }
        }) { dt ->
            age += dt; pulse *= exp(-dt * 6)
            if (hitN < 3 && age >= strikes[hitN]) {
                hitN++; val last = hitN == 3; pulse = if (last) 1.4 else .7; z.sh = if (last) 9.0 else 5.0; z.gl = if (last) .6 else .35; z.gc = col; snd(FxSnd.KOV, if (last) .6 else .4); val hy = cy + 2
                repeat(if (last) 22 else 10) { val an = rnd(-PI, 0); val v = rnd(60, if (last) 360 else 240); spark(cx, hy, cos(an) * v, sin(an) * v, pickC(lite, col, 0xFFFFFF), rnd(.25, .6), 420, rnd(1, 2.4)) }; repeat(if (last) 9 else 5) { stone(cx + rnd(-8, 8), hy, rnd(-140, 140), rnd(-220, -30), rnd(2, 4.5)) }
                spr(glow(lite), cx, hy, 14, if (last) 60 else 34, .14, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
                if (last) { done(i); snd(FxSnd.ZISK, 1.0); spr(glow(col), cx, cy, z.w * .6, z.w * 1.9, .45, add = true, al = .4, rot = 0.0, ease = 1) }
            }
            age < E
        }
    } }
}

/** Zničené suroviny: vyskočí z políčka, prasknou a rozpadnou se na prach ([me] = moje políčka). */
internal fun BattleFx.drain(me: Boolean, list: List<Pair<Int, Int>>, onLand: ((Int) -> Unit)? = null) {
    val d = if (me) 1 else -1
    for ((i, cnt) in list) {
        val z = tile(me, i); val cx = z.x + z.w / 2; val cy = z.y + z.h / 2
        at(.02) { z.sh = 8.0; z.gl = .8; z.gc = 0xFF3A28; z.crack = max(z.crack, .9) }
        for (n in 0 until min(cnt, 16)) at(.05 + n * min(.07, .5 / cnt)) {
            val im = I.icons[i]; val k = 32.0 / max(im.w, im.h); var t = 0.0; var x = cx + rnd(-14, 14); var y = cy; var vx = rnd(-120, 120) + d * 40; var vy = rnd(-60, 40); val F = rnd(.34, .46); var r = 0.0; val vr = rnd(-7, 7); z.sh = max(z.sh, 5.0)
            cust({ g ->
                val e = clamp(t / F); g.add { g.alpha = .5 * (1 - e) + .5 * e * e; g.blit(glow(if (e > .6) 0xFF3A28 else RC[i]), x, y, 70 + 30 * e) }
                g.at(x + (if (e > .5) rnd(-2, 2) else 0.0), y, r) { g.alpha = 1.0; g.blit(im, 0, 0, im.w * k, im.h * k); if (e > .35) { g.alpha = clamp((e - .35) * 2); g.img(I.crackD, -20, -11, 40, 22); g.add { g.alpha = clamp((e - .5) * 2); g.img(I.trhlina, -20, -11, 40, 22) } } }
            }) { dt ->
                t += dt; vy += 420 * dt; x += vx * dt; y += vy * dt; r += vr * dt; vx *= exp(-dt * 1.5)
                if (t < F) true else {
                    onLand?.invoke(i)
                    snd(FxSnd.KRYSTAL, .55); spr(glow(0xFFE6D2), x, y, 24, 84, .13, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
                    val c = intArrayOf(0x6C9CE0, 0xC0504A, 0xB8B0A0, 0xE08A50)[i]; repeat(9) { stone(x + rnd(-6, 6), y + rnd(-6, 6), rnd(-170, 170), rnd(-230, 40), rnd(2, 5.5), c) }
                    repeat(12) { val a = rnd(0, FX_TAU); val v = rnd(40, 260); spark(x, y, cos(a) * v, sin(a) * v - 30, pickC(RC[i], 0xFF5A3C), rnd(.25, .6), 320, rnd(1, 2.2)) }
                    repeat(2) { smoke(x, y, rnd(-30, 30), rnd(-40, 0), 14, rnd(46, 70), rnd(.6, 1), .6) }; false
                }
            }
        }
    }
}

/** Karty zamíchané do balíčku na [dx], [dy] (výška [dh]): rozloží se nad zahranou kartou, zaletí do balíčku a ten se promíchá. */
internal fun BattleFx.shuffleIn(n: Int, im: Spr, dx: Double, dy: Double, dh: Double) {
    val c = slot ?: V(W / 2, GY - 190); val cnt = min(n, 8); val z = 62.0; val zh = z * im.h / im.w; val t1 = .34; val gap = .13; val F = .5; val end = t1 + (cnt - 1) * gap + F
    for (i in 0 until cnt) {
        val o = i - (cnt - 1) / 2.0; val fx = c.x + o * min(64.0, 260.0 / cnt); val fy = c.y - 18 + abs(o) * 7; val r0 = o * .13; var t = 0.0; val go = t1 + i * gap; var snds = 0; var x = c.x; var y = c.y
        cust({ g ->
            val a = clamp(t / .24); val e = clamp((t - go) / F); val q = e * e * (3 - 2 * e); val s = lerp(.55 + .45 * eo(a), dh / zh, q)
            g.add { g.alpha = .5 * a * (1 - q * .5); g.blit(glow(0x78B4FF), x, y, 150 * s) }
            g.at(x, y, lerp(r0 * eo(a), FX_TAU * (if (dx > c.x) 1 else -1), q), sx = cos(q * PI * 2).let { if (abs(it) < .06) .06 else it } * s, sy = s) { g.alpha = a; g.img(im, -z / 2, -zh / 2, z, zh) }
        }) { dt ->
            t += dt; val a = eo(clamp(t / .24)); val e = clamp((t - go) / F); val q = e * e * (3 - 2 * e)
            val hx = lerp(c.x, fx, a); val hy = lerp(c.y, fy, a); x = lerp(hx, dx, q); y = lerp(hy, dy, q) - 70 * 4 * q * (1 - q)
            if (snds == 0 && t > go) { snds = 1; snd(FxSnd.KARTA, .7) }
            if (e > 0 && e < 1 && R() < .5) spark(x + rnd(-14, 14), y + rnd(-18, 18), rnd(-30, 30), rnd(-30, 30), 0x8CC8FF, .4, 0, rnd(1, 2))
            if (e < 1) true else { spr(glow(0xAAD2FF), dx, dy, 24, dh * 1.6, .2, add = true, al = .8, rot = 0.0, ease = 1); false }
        }
    }
    // promíchání: pár karet se kmitne do stran a vrátí
    at(end) {
        snd(FxSnd.MICHANI, .8); var t = 0.0; val w = dh * im.w / im.h; val D = .62
        cust({ g -> for (i in 0..3) { val p = clamp((t - i * .06) / .42); if (p <= 0 || p >= 1) continue; val s = sin(p * PI); val sd = if (i % 2 == 0) 1 else -1; g.alpha = 1.0; g.at(dx + sd * s * w * .95, dy - s * dh * .1, sd * s * .22) { g.img(im, -w / 2, -dh / 2, w, dh) } } }) { dt -> t += dt; t < D }
    }
}

/** Chaotický výměník: vír uprostřed vysaje soupeřovy suroviny, rozemele je a vychrlí chaos. */
internal fun BattleFx.exchange() {
    val d = dir; val c = slot ?: V(W / 2, GY - 190); val TA = 1.0; val TB = 1.45; val E = 2.3; var age = 0.0; dimTo = .5; val seq = listOf(0, 1, 2, 3, 2, 1, 0, 3).let { s -> val left = IntArray(4) { min(2, cur.avail?.get(it) ?: 2) }; s.filter { left[it]-- > 0 } }; val l = light(c.x, c.y, 420, 0, 0xFF8228); var eaten = 0; var pulse = 0.0
    cust({ g ->
        val k = eo(clamp(age / .35)) * clamp((E - age) / .4); if (k > 0) {
            val f = T * 12; val i = f.toInt(); val m = f - i; val sp = 3 + 5 * clamp(age / TB); val z = (190 + 36 * pulse) * k * (if (age > TA && age < TB) 1 - .3 * sin((age - TA) / (TB - TA) * PI) else 1.0)
            g.add { g.alpha = .5 * k; g.blit(glow(0xFF6414), c.x, c.y, z * 1.9) }
            for (q in 0..2) { val zz = z * (1.1 - q * .28); g.plus = q > 0; g.alpha = k * (1 - m) * .85; g.blit(I.swirl[(i + q) % 4], c.x, c.y, zz, zz, -T * (sp + q * 2)); g.alpha = k * m * .85; g.blit(I.swirl[(i + q + 1) % 4], c.x, c.y, zz, zz, -T * (sp + q * 2) + .2); g.plus = false }
            // roztočené barvy vysátých surovin
            g.add { for (q in 0 until 12) { val a = q / 12.0 * FX_TAU - T * 5.5; val rr = z * (.5 - .12 * sin(T * 4 + q)); if (q < eaten * 1.5) { g.alpha = .7 * k; g.blit(glow(RC[q % 4]), c.x + cos(a) * rr, c.y + sin(a) * rr * .8, 34) } }; g.alpha = .8 * k; g.blit(glow(0xFFDCA0), c.x, c.y, z * .4) }
        }
    }) { dt ->
        age += dt; pulse *= exp(-dt * 8); l.i = clamp(age / .4) * rnd(.6, .9) * clamp((E - age) / .4)
        if (age < TB && R() < dt * 50) { val a = rnd(0, FX_TAU); val q = rnd(90, 190); spark(c.x + cos(a) * q, c.y + sin(a) * q, -cos(a) * q * 2.2 + sin(a) * q * 2, -sin(a) * q * 2.2 - cos(a) * q * 2, pickC(0xFF9632, RC[0], RC[1], RC[2]), .36, 0, drag = 0) }
        if (age > E - .6) dimTo = 0.0; if (age > E) { l.dead = true; false } else true
    }
    seq.forEachIndexed { n, i -> at(.2 + n * .07) {
        val a = tile(d < 0, i); val x0 = a.x + a.w / 2; val y0 = a.y + a.h / 2; a.sh = 6.0; a.gl = .8; a.gc = RC[i]; val im = I.icons[i]; val k = 32.0 / max(im.w, im.h); var t = 0.0; var x = x0; var y = y0; val F = .55
        cust({ g -> val e = clamp(t / F); val s = 1 - .6 * e * e; g.add { g.alpha = .7; g.blit(glow(RC[i]), x, y, 86 * s) }; g.alpha = 1.0; g.blit(im, x, y, im.w * k * s, im.h * k * s, t * 12) }) { dt ->
            t += dt; val e = clamp(t / F).pow(1.6); val an = (1 - e) * 2.2 * d; val rx = (x0 - c.x) * (1 - e); val ry = (y0 - c.y) * (1 - e); x = c.x + rx * cos(an * e) - ry * sin(an * e); y = c.y + rx * sin(an * e) + ry * cos(an * e)      // po spirále do víru
            spark(x, y, rnd(-30, 30), rnd(-30, 30), RC[i], .4, 0, rnd(1, 2)); if (e < 1) true else { eaten++; pulse = 1.0; snd(FxSnd.KRYSTAL, .45); repeat(6) { val q = rnd(0, FX_TAU); spark(c.x, c.y, cos(q) * 160, sin(q) * 160, RC[i], .35, 0) }; false }
        }
    } }
    at(TB) { shake = 7.0; snd(FxSnd.BLESK, .7); spr(I.boom[1], c.x, c.y, 50, 190, .3, ease = 2, fo = .5, layer = 2, key = true); spr(glow(0xFFEBC8), c.x, c.y, 60, 260, .18, add = true, rot = 0.0, layer = 2, ease = 1, key = true); repeat(4) { val a = rnd(0, FX_TAU); bolt(c.x, c.y, c.x + cos(a) * rnd(90, 160), c.y + sin(a) * rnd(70, 120), 90.0, .2) }; gain(d > 0, listOf(3 to 4)) }
}

/** Kletba cen: chaos z karty zasáhne každou kartu v ruce oběti – obtočí ji, zableskne a vypálí znak. */
internal fun BattleFx.hexCards() {
    val c = slot ?: V(W / 2, GY - 190); val rs = hexRects.toList(); var age = 0.0; val E = .4 + rs.size * .09 + 1.5
    cust({ g -> val k = clamp(age / .2) * clamp((.75 - age) / .25); if (k > 0) { g.add { g.alpha = .6 * k; g.blit(glow(0xFF6414), c.x, c.y, 220 * k) }; g.alpha = k; g.blit(I.swirl[1], c.x, c.y, 120 * k, 120 * k, T * 8); g.add { g.alpha = k; g.blit(I.swirl[3], c.x, c.y, 80 * k, 80 * k, -T * 10) } } }) { dt ->
        age += dt; if (age < .6 && R() < dt * 60) { val a = rnd(0, FX_TAU); val q = rnd(60, 130); spark(c.x + cos(a) * q, c.y + sin(a) * q, -cos(a) * q * 3, -sin(a) * q * 3, 0xFF9632, .3, 0, drag = 0) }; age < E
    }
    rs.sortedBy { it.centerX() }.forEachIndexed { n, r -> at(.22 + n * .09) {
        val x1 = r.centerX().toDouble(); val y1 = r.centerY().toDouble(); val w = r.width().toDouble(); val h = r.height().toDouble(); var t = 0.0; var x = c.x; var y = c.y; val F = .32; var hit = false; val bow = rnd(-70, 70); val ph = rnd(0, 6); val D = 1.15; var zap = 0.0
        cust({ g ->
            if (t < F) { g.add { g.alpha = .7; g.blit(glow(0xFF6E14), x, y, 84); g.alpha = 1.0; g.blit(glow(0xFFEBC8), x, y, 26) }; g.alpha = 1.0; g.blit(I.swirl[2], x, y, 40, 40, T * 18) }
            else {
                val a = t - F; val k = clamp(a / .12) * clamp((D - a) / .4)
                g.add { g.alpha = .42 * k * (.8 + .2 * sin(T * 23 + ph)); g.blit(glow(0xFF6E14), x1, y1, w * 1.9, h * 1.5)
                    // výboje po obvodu karty
                    val fr = (T * 16 + ph * 3).toInt(); val px = doubleArrayOf(-w / 2, w / 2, w / 2, -w / 2, -w / 2); val py = doubleArrayOf(-h / 2, -h / 2, h / 2, h / 2, -h / 2)
                    for (s in 0..3) { val lx = px[s + 1] - px[s]; val ly = py[s + 1] - py[s]; val ln = hypot(lx, ly); g.at(x1 + px[s], y1 + py[s], atan2(ly, lx)) { g.alpha = k * .85; g.img(I.bolt[(fr + s) and 3], -ln * .04, -w * .16, ln * 1.08, w * .32) } }
                }
                // vypálený znak chaosu v rohu s cenou
                val q = clamp((a - .25) / .18); if (q > 0) { val z = w * .42 * (2.2 - 1.2 * eo(q)); val im = I.icons[3]; val kz = z / max(im.w, im.h); val zx = x1 - w * .4; val zy = y1 - h * .42; g.add { g.alpha = .9 * k; g.blit(glow(0xFF5014), zx, zy, z * 2) }; g.alpha = k * q; g.blit(im, zx, zy, im.w * kz, im.h * kz) }
            }
        }) { dt ->
            t += dt
            if (t < F) { val e = (t / F).pow(1.3); x = lerp(c.x, x1, e) + bow * sin(e * PI); y = lerp(c.y, y1, e); repeat(2) { spark(x, y, rnd(-70, 70), rnd(-70, 70), pickC(0xFF9632, 0xFFC86E), rnd(.2, .45), 0, rnd(1, 2)) } }
            else {
                if (!hit) { hit = true; snd(FxSnd.BLESK, .45); spr(glow(0xFFE1AA), x1, y1, 30, h * 1.2, .16, add = true, rot = 0.0, layer = 2, ease = 1, key = true); repeat(14) { val a = rnd(0, FX_TAU); val v = rnd(60, 280); spark(x1, y1, cos(a) * v, sin(a) * v, pickC(0xFF8228, 0xFFBE5A), rnd(.3, .6), 100) } }
                zap += dt; if (zap > .12 && t < F + D - .4) { zap = 0.0; repeat(3) { spark(x1 + rnd(-.5, .5) * w, y1 + rnd(-.5, .5) * h, rnd(-60, 60), rnd(-110, -10), pickC(0xFF8228, 0xFFBE5A), rnd(.3, .6), 60, rnd(1, 2)) } }
            }
            t < F + D
        }
    } }
}

internal fun BattleFx.coin() {
    var t = 0.0; dimTo = .5; val cx = W / 2; val E = 1.3; var done = false
    cust({ g -> val up = sin(clamp(t / .95) * PI); val y = GY - 110 - up * 190; val fl = if (t < .95) cos(t * 23) else 1.0; val k = clamp(t * 5) * clamp((E + .25 - t) / .25); val z = 150 * (1 + .12 * up); g.add { g.alpha = .45 * k; g.blit(glow(0xFF8C28), cx, y, 330) }
        g.alpha = k; g.at(cx, y, sy = max(.06, abs(fl))) { g.img(I.mince, -z / 2, -z / 2, z, z * I.mince.h / I.mince.w); if (t > .95) g.add { g.alpha = k * exp(-(t - .95) * 4); g.img(I.mince, -z / 2, -z / 2, z, z) } }
        g.add { for (i in 0..1) g.at(cx, y, T * 3 + i * PI) { g.alpha = .7 * k; g.arc(0, 0, z * .72, 0.0, 2.1, 0xFF9632, 4.0, .45) } } }) { dt -> t += dt; if (t > .95 && !done) { done = true; shake = 6.0; repeat(28) { val a = rnd(0, FX_TAU); spark(cx, GY - 110, cos(a) * rnd(80, 360), sin(a) * rnd(80, 300), 0xFFB450) }; steal(listOf(3 to 3), .14, "") }; if (t > E) dimTo = 0.0; t < E + .3 }
}
/** Letící rub karty. */
private fun BattleFx.flyCard(x0: Double, y0: Double, x1: Double, y1: Double, F: Double, c: Int, ring: Boolean = false, sway: Double = 0.0, rot: Double = 0.0, flip: Double = 0.0, out: Boolean = false) {
    val im = back(dir < 0); var t = 0.0; val z = 74.0; val zh = z * im.h / im.w
    cust({ g -> val e = clamp(t / F); val q = e * e * (3 - 2 * e); val x = lerp(x0, x1, q) + sway * sin(PI * q); val y = lerp(y0, y1, q); val al = if (out) clamp((F + .3 - t) / .3) else 1.0; g.add { g.alpha = .7 * al; g.blit(glow(c), x, y, 190) }
        g.alpha = al; g.at(x, y, rot * q, sx = if (flip > 0) cos(q * flip).let { if (abs(it) < .05) .05 else it } else 1.0) { g.img(im, -z / 2, -zh / 2, z, zh) }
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
    val im = back(dir < 0); dimTo = .62; val (from, to) = hands(); val cx = W / 2; val cy = GY - 140; var t = 0.0; val l = light(cx, cy, 420, 0, 0xFF781E); val n = 10; val aa = DoubleArray(n) { it / n.toDouble() * FX_TAU }; val rr = DoubleArray(n) { rnd(150, 250) }; val zz = DoubleArray(n) { rnd(26, 44) }; val ss = DoubleArray(n) { rnd(1.4, 2.2) }
    cust({ g -> val k = eo(clamp(t / .5)) * clamp((2.2 - t) / .4); if (k > 0) {
        g.at(cx, cy, sy = .72) { g.alpha = k; g.blit(I.swirl[1], 0, 0, 300 * k, 300 * k, T * 2.6); g.add { g.alpha = k; g.blit(I.swirl[3], 0, 0, 180 * k, 180 * k, T * 4.4); g.alpha = .7 * k; g.img(glow(0xFF8228), -240, -240, 480, 480) } }
        for (i in 0 until n) { val q = 1 - .45 * clamp(t / 2); val a = aa[i] + t * ss[i] * 1.5; val zh = zz[i] * im.h / im.w; g.alpha = k * .85; g.at(cx + cos(a) * rr[i] * q, cy + sin(a) * rr[i] * q * .62, a + 1.2) { g.img(im, -zz[i] / 2, -zh / 2, zz[i], zh) } } } }) { dt -> t += dt; l.i = if (t < 1.9) clamp(t) * .6 else max(0.0, l.i - dt); if (R() < dt * 40) { val a = rnd(0, FX_TAU); spark(cx + cos(a) * 240, cy + sin(a) * 150, -sin(a) * 260 - cos(a) * 200, cos(a) * 170 - sin(a) * 130, 0xFF9632, .6, 0) }; if (t > 2.5) { l.dead = true; false } else true }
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
        "crystal" -> cust({ g -> val k = clamp(a / .6); g.add { for (j in 0..2) g.at(x, y, T * 3 + 2.1 * (j + 1)) { g.alpha = k; g.img(I.bolt[(j + (T * 14).toInt()) % 4], -20, -64 * (1.4 - k * .6), 150, 60) }; g.alpha = .6 * k; g.blit(glow(0xB46EFF), x, y, 200 * k) } }) { dt -> a += dt; if (a > .65) { snd(FxSnd.KRYSTAL); boom(); repeat(4) { val q = rnd(0, FX_TAU); bolt(x, y, x + cos(q) * rnd(70, 140), y + sin(q) * rnd(50, 110), 90.0, .22) }; false } else true }
        "rock" -> for (j in 0..4) at(.1 + j * .12) { val tx = x + rnd(-30, 30); val z = rnd(34, 56) * (if (j == 4) 1.5 else 1.0); var q = 0.0; val r = rnd(0, 6); cust({ g -> g.blit(I.balvan, tx, lerp(-60, y, (q / .35).pow(2)), z, z, r + q * 6) }) { dt -> q += dt; if (q < .35) true else { snd(FxSnd.KAMEN, .7); v.sh = 7.0; shake = max(shake, 5.0); repeat(4) { smoke(tx, y, rnd(-90, 90), rnd(-50, 30), 24, rnd(80, 120), rnd(.7, 1.2), .75, I.dustS) }; repeat(6) { stone(tx, y, rnd(-160, 160), rnd(-220, 0), rnd(3, 8)) }; if (j == 4) boom(); false } } }
        "melt" -> { var done = false; cust({ g -> val k = clamp(a / .5) * clamp((1.7 - a) / .5); g.add { g.alpha = .7 * k; g.blit(glow(0xFF7814), x, y, 190); for (j in 0..5) { val px = v.x + v.w * (.12 + .15 * j); val l = clamp(a * .9 - j % 3 * .15) * 70 * (1 + .4 * sin(j * 2.0)); g.alpha = k; g.img(glow(0xFF9628), px - 9, v.y + v.h - 14, 18, l + 20); g.img(glow(0xFFF0B4), px - 4, v.y + v.h - 10, 8, l + 6) } } }) { dt -> a += dt; v.gl = max(v.gl, if (a < 1) a else 0.0); if (R() < dt * 34) spark(v.x + rnd(0, v.w), v.y + v.h + rnd(0, 40), rnd(-30, 30), rnd(20, 120), 0xFFA03C, gv = 380); if (a > .8 && !done) { done = true; boom() }; a < 1.7 } }
        else -> cust({ g -> g.add { g.alpha = clamp(a / .4) * .9; g.blit(glow(0xFFC878), x + sin(a * 30) * 3, y + 26, 50 * rnd(.8, 1.1)) } }) { dt -> a += dt; repeat(2) { spark(x, y + 26, rnd(-90, 90), rnd(-160, 0), 0xFFDC96, .3, w = 1.4) }; if (a > .45) { snd(FxSnd.VYBUCH, .6); boom(); explosion(x, y, .36); repeat(24) { at(rnd(.05, 1.1)) { flame(x + rnd(-34, 34), y + 34, rnd(48, 86)) } }; false } else true }
    }
}

// ── Přiřazení ke kartám ──────────────────────────────────────────────────────
/** Na co efekt míří: životy stavby (čeká se na změnu životů), nebo jen suroviny a karty. */
internal enum class FxAim { HP, WALL, NONE }
/** [build] = stavba hrajícího: přírůstek životů se ukáže až s [BattleFx.onHeal]. */
internal class CardFx(val aim: FxAim, val build: Boolean = false, val run: BattleFx.() -> Unit)

private fun hp(run: BattleFx.() -> Unit) = CardFx(FxAim.HP, run = run)
private fun wall(run: BattleFx.() -> Unit) = CardFx(FxAim.WALL, run = run)
private fun res(run: BattleFx.() -> Unit) = CardFx(FxAim.NONE, run = run)
private fun build(run: BattleFx.() -> Unit) = CardFx(FxAim.NONE, true, run)

private val CARD_FX: Map<String, CardFx> = mapOf(
    "001" to hp { slash(dir, .86, 0.0) }, "003" to hp { ball(.62, false) }, "006" to hp { slash(dir, .92, 0.0, 4) }, "007" to hp { slash(dir, .84, 0.0, 4) }, "008" to hp { volley(16, false) },
    "017" to hp { slash(dir, .95, 0.0, 2); at(.9) { steal(listOf(1 to 2), .1, "") } }, "019" to wall { volley(13, true) }, "020" to wall { ram() }, "021" to hp { artillery() }, "022" to hp { bullseye(true) },
    "023" to hp { slash(dir, 1.0, 0.0, 0, .5, shot(0, 2)); slash(-dir, .96, .22, to = shot(1, 2)) }, "024" to hp { slash(dir, .95, 0.0, 6, .5); slash(-dir, 1.08, .32, 6); for (t in listOf(.6, .92)) at(t) { snd(FxSnd.KREV, .8); snd(FxSnd.KOV, .6) } }, "025" to hp { slash(dir, 1.0, 0.0) }, "026" to hp { snipe() }, "027" to hp { drums() },
    "046" to hp { goblin() }, "047" to hp { slash(dir, 1.08, 0.0, 3); at(.6) { snd(FxSnd.TEZKY, .9) } }, "048" to hp { vampire() }, "T48" to hp { vampire() }, "049" to hp { poison() }, "050" to wall { undermine() }, "051" to hp { dragon(0) }, "052" to hp { demon() },
    "053" to wall { flamer() }, "054" to hp { charge(2, false) }, "055" to hp { plunge() }, "056" to hp { raider() }, "078" to hp { dragon(2); at(2.5) { steal(listOf(0 to 4, 1 to 4), .05, "") } }, "079" to hp { hurl(0.0, 1.0, -.14, 1 / 3.0, to = shot(0, 3)); hurl(.36, 1.0, .12, 2 / 3.0, to = shot(1, 3)); hurl(.72, 1.1, 0.0, 1.0, to = shot(2, 3)) },
    "098" to hp { brickThrow() }, "099" to hp { transfer() }, "100" to hp { slash(dir, 1.0, 0.0, 1) }, "101" to hp { death() }, "104" to hp { slash(dir, .86, 0.0) }, "107" to hp { curse() }, "119" to hp { warcry() }, "123" to hp { stomp() }, "125" to hp { fireAxe() },
    "127" to hp { ball(1.25, true) }, "131" to hp { invasion(); at(2.35) { mineHit(2, "fire") } }, "132" to hp { slash(dir, .7, 0.0); at(.6) { snd(FxSnd.SEK, .9); snd(FxSnd.KAMEN, .45) } }, "136" to hp { slash(dir, 1.05, 0.0, 2) }, "142" to hp { colossus() }, "143" to hp { quake() },
    "144" to hp { breach() }, "145" to hp { mercenaries() }, "146" to hp { gateBreaker() }, "147" to hp { meteor() }, "148" to CardFx(FxAim.HP, true) { siegeTower() }, "C46" to hp { entropyWave() }, "C48" to hp { bloodPact() },
    "151" to hp { livingWall() }, "152" to hp { necro() }, "153" to res { transmute() }, "154" to hp { hydraNecks() }, "155" to hp { hydraBite() },
    "156" to res { wardRise() }, "C47" to hp { rift() },
    // Trvající efekty: zahrání ukáže jen úvod, účinek přijde na začátku dalších tahů
    "157" to res { blueprint() }, "159" to res { cleanse() }, "158" to hp { horn(); at(.8) { volley(10, true) } }, "C49" to hp { warcry() }, "C50" to hp { poison() }, "176" to res { leechThrow() }, "177" to hp { poison() },
    "178" to build { plansOnly() }, "179" to hp { slash(dir, .9, 0.0, 7) }, "180" to hp { rats(true) }, "181" to hp { raiseDead(); slash(dir, 1.0, 1.5, 2); at(2.1) { snd(FxSnd.SEK, .9); snd(FxSnd.TEZKY, .6) } },
    "182" to build { temple(); at(1.1) { cleanse() } }, "183" to build { watch() },
    // Sinister: bouře chaosu (útok), pak nad soupeřovým hradem 3 víry kleteb v jeho barvách (fialová, zelená, purpurová)
    "184" to hp { storm(); at(1.9) { priceTick(0xB46EFF, 0xE0B4FF) }; at(2.25) { priceTick(0x50DC78, 0xB4FFC8) }; at(2.6) { priceTick(0xFF3CC8, 0xFFB4F0) } },
    // Temný kodex: kniha se otevře a vydá 2 karty; Prokletá koruna: zčernalá koruna a fialová mlha k soupeři (res – nikoho hned nezraní, hp efekt by se přeskočil); Válečný kněz: sek a roh (získaná aura)
    "185" to res { darkCodex() }, "186" to res { cursedCrown() }, "187" to hp { slash(dir, 1.0, 0.0, 7); at(1.0) { horn() } },
    // Podpora aur a kleteb (BattleFxEffects7.kt)
    "188" to hp { soulHunter() }, "189" to hp { bannerman() }, "190" to build { runeMason() }, "191" to build { cursedGate() }, "192" to res { curseBook() }, "193" to res { runeAwakening() }, "194" to hp { shrineBreaker() }, "195" to res { runeThief() },
    "196" to hp { poisonArrow() }, "197" to build { earthwork(); mudRoad() },
    "160" to build { aegis(false, 0xFF8C32); repeat(12) { at(rnd(.15, 1.0)) { val (x, y) = target.spot(.2, .8, .02, .25); flame(x, y, rnd(40, 70)) } } },
    "161" to res { forge() }, "162" to res { observatory() }, "163" to res { cripple() }, "C51" to hp { quake() }, "165" to res { memory() }, "166" to hp { slash(dir, .78, 0.0, 0) }, "167" to res { raiseDead() }, "168" to res { legion() }, "175" to hp { legion(); slash(dir, .95, 1.3, 0); at(1.9) { snd(FxSnd.SEK, .9); snd(FxSnd.KOV, .7) } }, "169" to hp { dragon(3) }, "170" to res { grimoire() }, "171" to res { shrine() }, "172" to res { quarry() }, "173" to res { eternalFlame() }, "174" to build { altarLight() },
    "149" to build { temple() }, "150" to build { crates(true, 5) },
    "C05" to hp { chaosBurst() }, "C06" to hp { storm() }, "C10" to hp { dragon(1) }, "C32" to hp { mutual() }, "C37" to hp { bomb() }, "C38" to hp { bomb() }, "134" to hp { rats(true) }, "C43" to hp { slash(dir, 1.05, .5) }, "C44" to hp { chaosTax() }, "C45" to hp { dart(1.0) }, "D04" to hp { slash(dir, .92, 0.0) }, "D06" to hp { bullseye(false) }, "L01" to hp { darkmage() },
    "065" to res { steal(listOf(1 to 4), .12, "thief") }, "066" to res { steal(listOf(2 to 4), .14, "path") }, "069" to res { steal(listOf(0 to 3, 1 to 3), .1, "agent") }, "071" to res { steal(listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1), .2, "spy") },
    "C04" to res { steal(listOf(3 to 3), .16, "net") }, "C28" to res { steal(listOf(1 to 2), .2, "chain") }, "135" to res { coin() }, "C12" to res { steal(listOf(0 to 5, 1 to 5, 2 to 5, 3 to 5), .045, "fire") },
    "121" to res { hexCards() }, "C31" to res { exchange() }, "133" to res { rats(false) }, "C17" to res { telekinesis() }, "C18" to res { fate() }, "C40" to res { peek() }, "C13" to res { mineHit(0, "crystal") }, "C14" to res { mineHit(2, "rock") }, "C15" to res { mineHit(1, "melt") }, "C09" to res { for (i in 0..3) at(i * .3) { mineHit(i, "crystal") } }, "C16" to res { mineHit(0, "fire"); at(.6) { mineHit(2, "fire") } },
    // lízání
    "D01" to res { scout() }, "D02" to res { oracle() }, "D03" to res { tome(3, 0xFFD28C, false) }, "D07" to res { tome(2, 0x64B4FF, true) }, "D08" to res { vision() }, "D09" to res { muse() }, "115" to res { well() },
    // rozhodnutí
    "109" to res { horn() }, "110" to res { memory() }, "111" to res { riffle() }, "112" to res { blueprint() }, "113" to res { shaman() }, "114" to res { sage() }, "117" to res { lantern() }, "118" to res { joker() },
    // toto kolo, ruce, doly, X
    "141" to res { awaken() }, "116" to res { replicate() }, "126" to res { current() }, "128" to res { archmage() }, "120" to res { discount() }, "C33" to res { swapHands() }, "C39" to res { turmoil() }, "C35" to res { convertMine() }, "103" to res { split() },
    // stavby
    "002" to build { blocks(true, 6) }, "010" to build { stakes(9) }, "009" to build { cornerstone(false) }, "018" to build { bigTower() }, "028" to build { mason(false, 2) },
    "030" to build { earthwork() }, "031" to build { bricks(false, 10) }, "032" to build { aegis(false) }, "033" to build { earthwork() }, "034" to build { mason(false, 4) },
    "035" to build { cornerstone(true) }, "036" to build { moat() }, "057" to build { mason(false, 4, true) }, "058" to build { stakes(5) }, "059" to build { aegis(true) }, "060" to build { temple(false) },
    "061" to build { tunnel() }, "062" to build { alliance() }, "063" to build { watch() }, "064" to build { crates(false, 5) }, "129" to build { plansBoth() }, "081" to build { bricks(true, 10) },
    "082" to build { monolith(true) }, "083" to build { alarm() }, "084" to build { mason(false, 5) }, "085" to build { crown(false) }, "086" to build { craneBoth() }, "087" to build { aegis(true, 0x8CC8FF) },
    "089" to build { mason(true, 2) }, "091" to build { stakes(8) }, "092" to build { mason(true, 3) }, "093" to build { brickByBrick() }, "094" to build { crates(true, 4) },
    "096" to build { monolith(true); at(.95) { aegis(true) } }, "097" to build { crown(true) }, "C07" to build { chaosWard() }, "C08" to build { miracle() }, "C11" to build { balance() }, "D05" to build { plansWall() },
    "122" to build { plansOnly() }, "138" to build { earthwork() }, "139" to build { absorb() }, "140" to build { titan() }, "102" to build { avalanche() }
)
internal fun fxOf(baseId: String): CardFx? = CARD_FX[baseId]
/** Efekt zahození, který nemíří na stavby (jinak se zahození bez zásahu nepřehrává). */
internal val DISCARD_FX: Map<String, CardFx> = mapOf("173" to res { eternalEmber() })
/**
 * Válečná rada (164): efekt až po výběru možnosti (BattleFxHost.checkWar) – zaútočí za 6 / hradby +8 / útok +5.
 * Pořadí odpovídá možnostem karty.
 */
internal val WAR_COUNCIL_FX: List<CardFx> = listOf(
    hp { slash(dir, 1.0, 0.0, 6); at(.62) { snd(FxSnd.KOV, .7) } },
    build { stakes(8) },
    res { horn() })
internal val FX_CARD_IDS get() = CARD_FX.keys
