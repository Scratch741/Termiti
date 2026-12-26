package com.example.termiti

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxFatigue.kt – Únava: karta se rozpadne na černý kouř, z něj se nad hradem složí
// černý meč a probodne ho. Síla efektu roste s poškozením.
// ============================================================

/** Kdy meč zasáhne hrad, v sekundách od rozpadu karty ([fatigueHitMs] podle toho ubírá životy). */
internal fun fatigueSwordHit(fast: Boolean) = if (fast) .62 else .95

/** Černý kouř, na který se rozpadá karta (vrstva nad kartami); [x], [y] střed karty. */
internal fun BattleFx.cardSoot(x: Double, y: Double, w: Double, h: Double, dur: Double) {
    var t = 0.0; var acc = 0.0
    cust { dt ->
        t += dt; acc += dt * 60
        while (acc > 1) { acc -= 1.0
            // karta mizí odspodu, kouř jde z postupující hrany
            val e = y + h / 2 - h * clamp(t / dur)
            smoke(x + rnd(-w, w) * .45, e + rnd(-14, 14), rnd(-24, 24), rnd(-90, -30), rnd(36, 54), rnd(90, 130), rnd(.45, .8), .9, I.soot)
        }
        t < dur
    }
}

/** [x0], [y0] = střed rozpadající se karty; cíl = hrad toho, kdo Únavu lízl. */
internal fun BattleFx.fatigueSword(x0: Double, y0: Double, amount: Int, fast: Boolean) {
    val b = target; val p = clamp((amount - 2) / 12.0); val HIT = fatigueSwordHit(fast); val FALL = HIT - .13; val E = HIT + 1.15
    val ln = lerp(280, 350, p); val hh = ln * I.mec.h / I.mec.w * 1.3; val out = .72            // podíl čepele, který po zásahu čouhá
    val (u, v) = b.surf(.44, .56, .4, .52); val (tx, ty) = b.P(u, v)
    // rukojeť se naklání ke středu bojiště
    val a = PI / 2 + (if (tx < W / 2) .24 else -.24); val ax = cos(a); val ay = sin(a)
    fun along(s: Double) = V(tx - ax * s, ty - ay * s)                                    // bod čepele ve vzdálenosti s od rány
    val lift = lerp(60, 85, p); val hub = along(ln * .5 + lift)
    var t = 0.0; var acc = 0.0; var hit = false
    dimTo = .3 + .15 * p; snd(FxSnd.TEMNY, .8); at(FALL - .05) { snd(FxSnd.SVIST) }
    val l = light(hub.x, hub.y, 300, 0, 0xC8142A)
    // pramen kouře z karty nad hrad
    val n = if (fast) 55 else 85
    for (i in 0 until n) { val q = i / n.toDouble(); at(q * (FALL - .28)) {
        var s = 0.0; val f = rnd(.26, .4); val bow = rnd(-70, -20); val sx = x0 + rnd(-45, 45); val sy = y0 + rnd(-60, 60); val ex = hub.x + rnd(-40, 40); val ey = hub.y + rnd(-60, 60); val z = rnd(80, 135); val im = pick(I.soot); val r = rnd(0, FX_TAU)
        cust({ g -> val e = clamp(s / f); val m = e * e * (3 - 2 * e); g.alpha = .85 * clamp(s / .08) * (1 - .3 * e); g.blit(im, lerp(sx, ex, m), lerp(sy, ey, m) + bow * sin(m * PI), z * (1 + .4 * e), z, r + e * 2); g.alpha = 1.0 }) { dt -> s += dt; s < f }
    } }
    cust({ g ->
        val show = clamp((t - (FALL - .34)) / .24); val gone = clamp((t - HIT - .5) / .5)
        val al = show * (1 - gone); if (al <= 0) return@cust
        val th = t - HIT
        val s = if (hit) 0.0 else if (t < FALL) lift + 22 * eo(clamp((t - FALL + .3) / .3)) else (lift + 22) * (1 - ((t - FALL) / (HIT - FALL)).pow(2))
        val wob = if (hit) .045 * sin(th * 48) * exp(-th * 7) else 0.0
        val q = along(s - (if (hit) 0.0 else ln * (1 - out) * (1 - clamp((t - FALL) / (HIT - FALL)))))
        g.at(q.x, q.y, a + wob) {
            // studená záře za čepelí, proti ní je meč černá silueta
            g.add { g.alpha = .26 * al; g.blit(glow(0x7C8CA8), -ln * .45, 0.0, ln * 1.25, hh * 2.6) }
            g.c.save(); if (hit) g.c.clipRect(-900f, -300f, 0f, 300f)
            val x = -ln * (if (hit) out else 1.0)
            g.alpha = .7 * al * al * al * al; g.img(I.mecTL, x - 1.5, -hh / 2 - 2, ln + 3, hh + 4)          // rudý lem, ať je černá čepel čitelná
            g.alpha = al; g.img(I.mecT, x, -hh / 2, ln, hh)
            g.c.restore()
        }
        g.alpha = 1.0
    }) { dt ->
        t += dt; acc += dt * 60
        val gather = t > FALL - .4 && t < FALL
        while (acc > 1) { acc -= 1.0
            if (gather) { val o = along(lift + rnd(0, ln * .8)); smoke(o.x + rnd(-26, 26), o.y, rnd(-26, 26), rnd(-30, 20), rnd(50, 80), rnd(100, 150), rnd(.35, .6), .75, I.soot) }
            // zabodnutý meč čadí a nakonec se celý rozplyne
            if (hit && t < HIT + .95 && R() < .45 + .5 * clamp((t - HIT - .35) / .3)) { val o = along(rnd(0, ln * out)); smoke(o.x, o.y, rnd(-26, 26), rnd(-110, -40), rnd(34, 54), rnd(90, 140), rnd(.5, .9), .7, I.soot) }
        }
        l.i = if (!hit) .3 * clamp((t - FALL + .4) / .3) else max(0.0, l.i - dt * 1.6)
        if (!hit && t >= HIT) {
            hit = true; l.x = tx; l.y = ty; l.i = .6 + .4 * p; stop = .06 + .05 * p; shake = max(shake, lerp(6, 22, p)); b.shake = lerp(8, 18, p)
            snd(FxSnd.TEZKY, lerp(.6, 1, p)); snd(FxSnd.KAMEN, lerp(.5, 1, p)); if (amount >= 8) snd(FxSnd.SEK, .7)
            repeat(1 + amount / 4) { i -> crack(b, if (i == 0) u else (u + rnd(-.2, .2)), if (i == 0) v else (v + rnd(-.16, .2)), lerp(.34, .55, p), .4) }
            repeat((14 + 20 * p).toInt()) { val r = rnd(0, FX_TAU); val z = rnd(60, 190) * (.7 + .6 * p); smoke(tx + cos(r) * 14, ty + sin(r) * 14, cos(r) * z, sin(r) * z * .8 - 20, rnd(50, 80), rnd(150, 230) * (.8 + .4 * p), rnd(.7, 1.3), .85, I.soot, .06) }
            repeat((8 + 22 * p).toInt()) { stone(tx + rnd(-24, 24), ty + rnd(-24, 24), rnd(-230, 230), rnd(-340, -20), rnd(3, 6 + 6 * p)) }
            repeat((14 + 22 * p).toInt()) { val r = rnd(0, FX_TAU); val z = rnd(80, 420); spark(tx, ty, cos(r) * z, sin(r) * z - 60, pickC(0xC8142A, 0xFF3C46, 0x781E3C), rnd(.3, .8)) }
            dust(b.cx, GY, (3 + 5 * p).toInt(), .9); onHit(1.0)
        }
        if (hit && t > HIT + .55) { dimTo = 0.0; cur.tail = true }
        if (t < E) true else { l.dead = true; false }
    }
}
