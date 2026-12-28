package com.example.termiti

import android.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects3.kt – karty, které neútočí ani nekradou: lízání, rozhodnutí, „toto kolo“,
// výměny rukou, slevy, přeměna a zasypání dolu. Nemíří na stavby ([FxAim.NONE]).
//
// Předmět karty se vynoří vedle zahrané karty na straně hrajícího ([spot3]); hrající = dir > 0 hráč.
// ============================================================

private fun BattleFx.card3() = slot ?: V(W / 2, GY - 190)
/** Místo pro předmět vedle zahrané karty. */
internal fun BattleFx.spot3(dx: Double = 175.0, dy: Double = 0.0) = card3().let { V(it.x - dir * dx, it.y + dy) }
/** Ruka hrajícího a soupeře (přibližný střed). */
internal fun BattleFx.hand3(own: Boolean): V = if ((dir > 0) == own) V(W / 2, H - 60) else V(W / 2, 30.0)
/** Balíček zahrávajícího ([own]) nebo jeho soupeře; neznámý = místo u ruky. */
internal fun BattleFx.deck3(own: Boolean): V = deckSrc?.invoke((dir > 0) == own) ?: hand3(own)
/** Náběh a doznění: 0 → 1 → 0. */
internal fun BattleFx.env(t: Double, a: Double, end: Double, b: Double) = eo(clamp(t / a)) * clamp((end - t) / b)

/** Světélko letící obloukem; na konci se rozprskne. */
internal fun BattleFx.wisp(x0: Double, y0: Double, x1: Double, y1: Double, F: Double, c: Int, z: Double = 40.0, bow: Double = 0.0, end: () -> Unit = {}) {
    var t = 0.0; var x = x0; var y = y0; val l = hypotV(x1 - x0, y1 - y0); val nx = -(y1 - y0) / l; val ny = (x1 - x0) / l
    cust({ g -> g.add { g.alpha = .6; g.blit(glow(c), x, y, z * 1.9); g.alpha = .95; g.blit(glow(0xFFFFFF), x, y, z * .5) } }) { dt ->
        t += dt; val e = clamp(t / F); val q = e * e * (3 - 2 * e); val b = sin(q * PI) * bow; x = lerp(x0, x1, q) + nx * b; y = lerp(y0, y1, q) + ny * b
        if (R() < .8) spark(x + rnd(-4, 4), y + rnd(-4, 4), rnd(-30, 30), rnd(-30, 30), c, .45, 0, rnd(1, 2.2))
        if (e < 1) true else { spr(glow(c), x1, y1, 20, z * 2.4, .25, add = true, al = .8, rot = 0.0, ease = 1); repeat(8) { val a = rnd(0, FX_TAU); spark(x1, y1, cos(a) * rnd(40, 150), sin(a) * rnd(40, 150), c, .4, 120) }; end(); false }
    }
}
private fun hypotV(x: Double, y: Double) = kotlin.math.hypot(x, y).coerceAtLeast(1.0)

/** Předmět, který se vynoří, vznáší a rozplyne; [more] kreslí okolo něj. */
internal fun BattleFx.relic(im: Spr, p: V, zh: Double, D: Double, c: Int, flip: Boolean = false, rot: (Double) -> Double = { .05 * sin(it * 4) }, sy: (Double) -> Double = { 1.0 }, more: (G, Double, Double) -> Unit = { _, _, _ -> }, step: (Double, Double) -> Unit = { _, _ -> }) {
    var t = 0.0; val w = zh * im.w / im.h; val l = light(p.x, p.y, zh * 2.2, 0, c)
    repeat(3) { smoke(p.x + rnd(-30, 30), p.y + zh * .3, rnd(-40, 40), rnd(-30, 0), 30, rnd(80, 120), rnd(.7, 1.1), .4) }
    cust({ g ->
        val k = env(t, .22, D, .3); if (k > 0) {
            val y = p.y + (1 - k) * 26 + sin(t * 3) * 4; val s = .6 + .4 * k
            g.add { g.alpha = .42 * k; g.blit(glow(c), p.x, y, max(w, zh) * 2.0) }
            g.alpha = k; g.at(p.x, y, 0.0, flip, s, s * sy(t)) { g.rot(rot(t)); g.img(im, -w / 2, -zh / 2, w, zh) }
            more(g, t, k)
        }
    }) { dt ->
        t += dt; l.i = env(t, .25, D, .35) * .5; step(t, dt)
        if (R() < dt * 26) spark(p.x + rnd(-w, w) * .5, p.y + rnd(-zh, zh) * .5, rnd(-14, 14), rnd(-60, -15), c, rnd(.4, .9), 0, rnd(1, 2))
        if (t < D) true else { l.dead = true; false }
    }
}

// ── Lízání ───────────────────────────────────────────────────────────────────

/** Průzkumník: dalekohled přejede bojiště kuželem světla a na konci se v čočce zableskne. */
internal fun BattleFx.scout() {
    val p = spot3(220.0, -10.0); val zh = 100.0; val d = dir; val lens = zh * I.dalekohled.w / I.dalekohled.h * .5; dimTo = .4
    val ang = { t: Double -> lerp(-.42, .3, (clamp((t - .2) / .8)).let { it * it * (3 - 2 * it) }) }
    relic(I.dalekohled, p, zh, 1.45, 0xFFDCA0, d < 0, ang, more = { g, t, k ->
        val a = ang(t); val s = clamp((t - .2) / .2) * k; if (s > 0) g.at(p.x, p.y, 0.0, d < 0) { g.rot(a); g.add {
            for (i in 0 until 14) { val q = i / 13.0; g.alpha = .16 * s * (1 - q * .8); val z = 40 + 150 * q; g.blit(glow(0xFFE6B4), lens + 24 + q * 420, 0, z * 1.5, z) }
            g.alpha = s; g.blit(glow(0xFFFFFF), lens, 0, 40 + 20 * sin(t * 12)) } }
    })
    at(1.0) { dimTo = 0.0; val a = .3; val x = p.x + d * cos(a) * lens; val y = p.y + sin(a) * lens; snd(FxSnd.ZISK, .7); spr(glow(0xFFF5DC), x, y, 30, 200, .25, add = true, rot = 0.0, layer = 2, ease = 1, key = true); for (q in 0..3) beam3(x, y, q * PI / 4 + .2, 150.0, 0xFFF0D2); val h = hand3(true); wisp(x, y, h.x, h.y, .45, 0xFFDCA0, bow = 60.0) }
}
/** Krátký paprsek hvězdy. */
private fun BattleFx.beam3(x: Double, y: Double, a: Double, len: Double, c: Int) { var t = 0.0; cust({ g -> val k = 1 - t / .3; g.add { g.alpha = .9 * k; g.at(x, y, a) { g.img(glow(c), -len / 2 * (1.2 - .2 * k), -5, len * (1.2 - .2 * k), 10) } } }) { dt -> t += dt; t < .3 } }

/** Věštba: křišťálová koule – mlha v ní víří, ukážou se v ní dvě karty a vyletí ven. */
internal fun BattleFx.oracle(n: Int = 2) {
    val p = spot3(215.0); val zh = 220.0; val bx = p.x; val by = p.y - zh * .13; val r = zh * .34; val im = back(dir > 0); dimTo = .5
    relic(I.kristal, p, zh, 1.7, 0xA064FF, more = { g, t, k ->
        g.add { for (i in 0..4) { val a = T * (1.3 + i * .2) + i * 1.26; g.alpha = .35 * k; g.blit(glow(if (i % 2 == 0) 0xB478FF else 0x64B4FF), bx + cos(a) * r * .5, by + sin(a * 1.3) * r * .45, r * 1.1) } }
        for (i in 0 until n) { val q = env(t - .3 - i * .3, .18, .55, .2); if (q > 0) { val w = r * .7; val h = w * im.h / im.w; g.alpha = .85 * q * k; g.at(bx + (i - (n - 1) / 2.0) * r * .5, by, sin(t * 3 + i) * .15) { g.img(im, -w / 2, -h / 2, w, h) } } }
        g.add { g.alpha = .5 * k; g.arc(bx, by, r * 1.15, T * 2, T * 2 + 2.2, 0xD2AAFF, 2.0); g.arc(bx, by, r * 1.28, -T * 1.6, -T * 1.6 + 1.6, 0x8CC8FF, 1.4) }
    }, step = { t, dt -> if (t < 1.2 && R() < dt * 14) { val a = rnd(0, FX_TAU); smoke(bx + cos(a) * r * 1.5, by + sin(a) * r, -cos(a) * 40, -20, 26, 70, .9, .4, I.violetSmoke) } })
    for (i in 0 until n) at(.8 + i * .22) { snd(FxSnd.KOUZLO, .5); val h = hand3(true); wisp(bx, by, h.x + (i - (n - 1) / 2.0) * 60, h.y, .5, 0xB478FF, bow = (if (i % 2 == 0) 90.0 else -90.0)) }
    at(1.3) { dimTo = 0.0 }
}

/** Kniha, jejíž listy se otáčejí a [n] z nich odletí do ruky. */
internal fun BattleFx.tome(n: Int, c: Int, runes: Boolean) {
    val p = spot3(230.0); val zh = 178.0; val w = zh * I.kniha.w / I.kniha.h; dimTo = .45
    val pw = w * .40; val ph = zh * .62
    fun page(g: G, al: Double, s: Double) { g.alpha = al; g.at(0.0, 0.0, sx = s) { g.img(I.stranka, 0, -ph / 2, pw, ph) } }
    relic(I.kniha, p, zh, 1.75, c, rot = { .02 * sin(it * 3) }, more = { g, t, k ->
        for (i in 0 until 5) { val q = clamp((t - .25 - i * .12) / .34); if (q > 0 && q < 1) g.at(p.x, p.y - 6 - sin(q * PI) * 16) { page(g, .95 * k, cos(q * PI).let { if (abs(it) < .04) .04 else it }) } }
        if (runes) g.add { for (i in 0 until 8) { val a = i / 8.0 * FX_TAU + T * 1.4; g.alpha = .8 * k; g.at(p.x + cos(a) * w * .62, p.y + sin(a) * zh * .55, a) { g.rect(-2, -9, 4, 18, c); g.rect(-7, -3, 14, 3, c) } }; g.alpha = .6 * k; g.arc(p.x, p.y, w * .62, T, T + 4.6, c, 2.0, zh / w * .9) }
        g.add { g.alpha = .5 * k * clamp(t * 2); g.blit(glow(c), p.x, p.y - 10, w * 1.1, zh * 1.2) }
    })
    for (i in 0 until 4) at(.2 + i * .14) { snd(FxSnd.LIST, .7) }
    for (i in 0 until n) at(.85 + i * .17) {
        var t = 0.0; val h = hand3(true); val hx = h.x + (i - (n - 1) / 2.0) * 70; val F = .55; val sd = if (i % 2 == 0) 1 else -1; var x = p.x; var y = p.y
        cust({ g -> val e = clamp(t / F); g.add { g.alpha = .5; g.blit(glow(c), x, y, 100) }; g.at(x, y, t * 5 * sd, sx = .8, sy = .8) { g.at(-pw / 2, 0.0) { page(g, clamp((1 - e) * 5), cos(t * 9).let { if (abs(it) < .1) .1 else it }) } } }) { dt -> t += dt; val e = clamp(t / F); val q = e * e * (3 - 2 * e); x = lerp(p.x, hx, q) + sin(q * PI) * 70 * sd; y = lerp(p.y, h.y, q) - sin(q * PI) * 50; if (R() < .6) spark(x, y, rnd(-30, 30), rnd(-30, 30), c, .4, 0, rnd(1, 2)); e < 1 }
    }
    at(1.3) { dimTo = 0.0 }
}

/** Vize: oko se otevře, rozhlédne a vyšlehnou z něj paprsky. */
internal fun BattleFx.vision() {
    val p = spot3(220.0, -10.0); val zh = 150.0; dimTo = .55; val open = { t: Double -> max(.06, eo(clamp((t - .12) / .28)) * (if (t > .62 && t < .78) abs(t - .7) / .08 else 1.0).coerceIn(.08, 1.0)) }
    relic(I.oko, p, zh, 1.55, 0xFFC83C, rot = { 0.0 }, sy = open, more = { g, t, k ->
        val b = clamp((t - .78) / .15) * clamp((1.45 - t) / .3)
        if (b > 0) g.add { for (i in 0 until 16) { val a = i / 16.0 * FX_TAU + sin(T + i) * .04; val len = (190 + 60 * sin(i * 2.4 + T * 5)) * b; g.alpha = .34 * b * k; g.at(p.x, p.y, a) { g.img(glow(0xFFDC78), 30, -9, len, 18) } }; g.alpha = .8 * b; g.blit(glow(0xFFFFFF), p.x, p.y, 70); g.alpha = .6 * b; g.arc(p.x, p.y, 120 * (1.1 - .1 * b), 0.0, FX_TAU, 0xFFE6A0, 2.0, .7) }
    })
    at(.8) { flash = max(flash, .1); flashC = 0xFFE6A0; snd(FxSnd.KOUZLO, .7); repeat(26) { val a = rnd(0, FX_TAU); val v = rnd(80, 360); spark(p.x, p.y, cos(a) * v, sin(a) * v * .7, 0xFFD26E, rnd(.3, .7), 0) } }
    at(.95) { val h = hand3(true); for (s in listOf(-1, 1)) wisp(p.x, p.y, h.x + s * 45, h.y, .45, 0xFFD26E, bow = s * 60.0) }
    at(1.2) { dimTo = 0.0 }
}

/** Inspirace: brk vypíše do vzduchu zářící smyčku, ta se rozšíří do kruhu kolem zahrané karty. */
internal fun BattleFx.muse() {
    val c = card3(); val n = 64; val rx = 150.0; val ry = 74.0
    fun pt(q: Double): V { val a = q * FX_TAU - PI / 2; return V(c.x + cos(a) * rx * (1 + .12 * sin(3 * a)), c.y + sin(2 * a) * ry) }
    var t = 0.0; val F = .95; val E = 1.8; val im = I.pero; val zh = 165.0; val w = zh * im.w / im.h; val l = light(c.x, c.y, 380, 0, 0x78B4FF); dimTo = .4
    cust({ g ->
        val q = clamp(t / F); val k = clamp((E - t) / .5); val gr = 1 + .5 * eo(clamp((t - F) / .6)); val m = (q * n).toInt()
        g.add { for (i in 0 until m) { val a = pt(i / n.toDouble()); val b = pt(min(q, (i + 1) / n.toDouble())); val u = V(c.x + (a.x - c.x) * gr, c.y + (a.y - c.y) * gr); val v = V(c.x + (b.x - c.x) * gr, c.y + (b.y - c.y) * gr)
            g.alpha = .3 * k; g.line(u.x, u.y, v.x, v.y, 0x5096FF, 10.0); g.alpha = .9 * k; g.line(u.x, u.y, v.x, v.y, if (i % 5 == 0) 0xFFFFFF else 0xB4DCFF, 3.0) } }
        if (q < 1 || t < F + .25) { val v = pt(q); g.add { g.alpha = .9; g.blit(glow(0xC8E6FF), v.x, v.y, 70) }; g.alpha = clamp(t * 8) * clamp((F + .25 - t) / .25); g.at(v.x, v.y, .35 + .12 * sin(t * 26)) { g.img(im, 0, -zh, w, zh) } }
    }) { dt ->
        t += dt; l.i = env(t, .3, E, .5) * .5; if (t < F) { val v = pt(t / F); repeat(2) { spark(v.x, v.y, rnd(-60, 60), rnd(-60, 60), 0xAAD2FF, .45, 60, rnd(1, 2)) } }
        if (t > E - .6) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
    at(F) { snd(FxSnd.KOUZLO, .6); spr(glow(0x96C8FF), c.x, c.y, 120, 420, .4, add = true, al = .5, rot = 0.0, ease = 1); repeat(30) { val a = rnd(0, FX_TAU); spark(c.x + cos(a) * rx, c.y + sin(a) * ry, cos(a) * rnd(40, 180), sin(a) * rnd(40, 180) - 30, 0xB4DCFF, rnd(.4, .9), 0) } }
}

/** Studna vědomostí: z vody vytrysknou dva proudy světla, každý k jedné ruce. */
internal fun BattleFx.well() {
    val p = spot3(0.0, 150.0).let { V(it.x, min(it.y, GY - 10)) }; val zh = 190.0; dimTo = .4
    relic(I.studna, p, zh, 1.9, 0x46B4FF, rot = { 0.0 }, more = { g, t, k -> g.add { g.alpha = (.5 + .2 * sin(T * 7)) * k; g.blit(glow(0x64C8FF), p.x, p.y - zh * .18, zh * .8, zh * .34); for (i in 0..2) { val q = (t * 1.2 + i / 3.0) % 1.0; g.alpha = .5 * (1 - q) * k; g.arc(p.x, p.y - zh * .18, zh * .36 * q, 0.0, FX_TAU, 0xB4E6FF, 2.0, .4) } } })
    at(.4) {
        snd(FxSnd.VODA, .9); snd(FxSnd.KOUZLO, .4)
        for (s in listOf(true, false)) { val h = hand3(s); repeat(14) { i -> at(i * .035) { val ph = rnd(-30, 30); wisp(p.x + rnd(-14, 14), p.y - zh * .2, h.x + (if (i % 2 == 0) -45 else 45) + ph * .5, h.y, rnd(.5, .65), pickC(0x50BEFF, 0x8CDCFF), 26.0, (if (s) 120.0 else -120.0) + ph) } } }
        repeat(30) { spark(p.x + rnd(-20, 20), p.y - zh * .2, rnd(-120, 120), rnd(-420, -120), 0x8CDCFF, rnd(.5, 1), 620) }
    }
    at(1.4) { dimTo = 0.0 }
}

// ── Rozhodnutí ───────────────────────────────────────────────────────────────

/** Rekrut: zatroubí roh, zvukové vlny a prach od kopyt. */
internal fun BattleFx.horn() {
    val p = spot3(220.0); val zh = 130.0; val d = dir; val w = zh * I.roh.w / I.roh.h; var blow = 0.0
    relic(I.roh, p, zh, 1.5, 0xFFB45A, d < 0, { -.18 - .06 * sin(it * 22) * (if (it > .25 && it < 1.1) 1 else 0) }, more = { g, t, k ->
        g.add { for (i in 0..3) { val q = ((t - .25) * 1.3 - i * .25); if (q > 0 && q < 1 && t < 1.3) { g.alpha = (1 - q) * .8 * k; g.at(p.x + d * w * .44, p.y - zh * .1, 0.0, d < 0) { g.arc(0, 0, 20 + 170 * q, -.75, .45, 0xFFD296, 7 * (1 - q) + 1) } } } }
    }, step = { t, dt -> if (t > .25 && t < 1.1) { blow += dt; if (R() < dt * 20) smoke(p.x + d * w * .46, p.y - zh * .12, d * rnd(80, 220), rnd(-50, 20), 20, rnd(60, 90), .7, .4, I.dustS) } })
    at(.22) { snd(FxSnd.ROH, 1.0) }; at(.3) { shake = max(shake, 3.0) }
    for (i in 0..5) at(.4 + i * .11) { dust(src().cx + d * (90 + i * 46), GY, 2, .6); shake = max(shake, 2.0) }
}
/** Vzpomínka: přesýpací hodiny se otočí a písek teče zpátky vzhůru. */
internal fun BattleFx.memory() {
    val p = spot3(210.0); val zh = 200.0; dimTo = .5
    relic(I.hodiny, p, zh, 1.7, 0xFFC864, rot = { t -> -PI * 2 * eo(clamp((t - .25) / .7)) }, more = { g, t, k ->
        g.add { val b = clamp((t - .3) / .3) * k; for (i in 0 until 22) { val q = (i / 22.0 + t * .9) % 1.0; val a = q * 9 - T * 3; val r = 90 * (1 - q) + 20; g.alpha = b * sin(q * PI); g.blit(glow(0xFFDC8C), p.x + cos(a) * r, p.y + 80 - q * 170, 16) }; g.alpha = .6 * b; g.arc(p.x, p.y, 104, -T * 4, -T * 4 + 1.8, 0xFFE6B4, 2.2); g.arc(p.x, p.y, 112, -T * 4 + PI, -T * 4 + PI + 1.8, 0xFFE6B4, 2.2) }
    })
    val im = back(dir > 0); val h = hand3(true)
    at(.7) { snd(FxSnd.KOUZLO, .6); var t = 0.0; cust({ g -> val q = eo(clamp(t / .6)); val w = 54.0; val hh = w * im.h / im.w; g.alpha = .75 * clamp((.95 - t) / .3); for (i in 0..2) g.at(lerp(p.x, h.x, q) - (i - 1) * 16 * (1 - q), lerp(p.y, h.y, q) + 30 * i * (1 - q), -t * 5 + i * .3) { g.img(im, -w / 2, -hh / 2, w, hh); g.alpha *= .5 } }) { dt -> t += dt; t < .95 } }
    at(1.2) { dimTo = 0.0 }
}
/** Intuice: karty z balíčku se rozvinou do kruhu, projedou a jedna se rozsvítí. */
internal fun BattleFx.riffle() {
    val c = card3(); val im = back(dir > 0); val n = 9; val w = 50.0; val h = w * im.h / im.w; var t = 0.0; val E = 1.7; dimTo = .5; val hd = hand3(true); val pickI = 2
    cust({ g ->
        val k = env(t, .3, E, .25); val spin = 5.5 * eo(clamp(t / 1.1)); val sel = clamp((t - 1.05) / .2)
        for (i in 0 until n) { val a = i / n.toDouble() * FX_TAU + spin - PI / 2; val isS = i == pickI; val fly = if (isS) clamp((t - 1.2) / .4).let { it * it } else 0.0; val rr = 165 * k * (1 + (if (isS) .12 * sel else 0.0)); val x = lerp(c.x + cos(a) * rr, hd.x, fly); val y = lerp(c.y + sin(a) * rr * .62, hd.y, fly)
            if (isS && sel > 0) g.add { g.alpha = .9 * sel * k; g.blit(glow(0x8CC8FF), x, y, 170) }
            g.alpha = k * (if (isS) 1.0 else 1 - .6 * sel); g.at(x, y, cos(a) * .4, sx = .7 + .3 * abs(sin(a + t * 2))) { g.img(im, -w / 2, -h / 2, w, h) } }
    }) { dt -> t += dt; t < E }
    for (i in 0..6) at(.1 + i * .13) { snd(FxSnd.KARTA, .4) }
    at(1.05) { snd(FxSnd.KOUZLO, .6) }; at(1.3) { dimTo = 0.0 }
}
/** Stavitel: svitek s plánem se rozvine a čáry plánu se rozsvítí. */
internal fun BattleFx.blueprint() {
    val p = spot3(220.0); val zh = 205.0; val w = zh * I.svitek.w / I.svitek.h; var t = 0.0; val E = 1.7
    val pts = listOf(0 to 0, 0 to -5, 1 to -5, 1 to -6, 2 to -6, 2 to -5, 3 to -5, 3 to -8, 4 to -9, 5 to -8, 5 to -5, 7 to -5, 7 to 0, 0 to 0).map { V((it.first - 3.5) * 15, it.second * 12.0) }
    cust({ g ->
        val k = clamp((E - t) / .3); val o = max(.03, eo(clamp(t / .45)))
        g.alpha = clamp(t * 8) * k; g.at(p.x, p.y, -.03) { val u = o / 2; g.part(I.svitek, .5 - u, 0.0, .5 + u, 1.0, -w * u, -zh / 2, w * o, zh); g.part(I.svitek, 0.0, 0.0, .1, 1.0, -w * u - w * .05, -zh / 2, w * .1, zh); g.part(I.svitek, .9, 0.0, 1.0, 1.0, w * u - w * .05, -zh / 2, w * .1, zh) }
        val q = clamp((t - .45) / .6) * (pts.size - 1); g.add { val up = 26 * clamp((t - 1.0) / .5); for (i in 0 until pts.size - 1) if (q > i) { val u = min(1.0, q - i); val a = pts[i]; val b = pts[i + 1]; val x1 = p.x + a.x; val y1 = p.y + 46 + a.y - up; val x2 = p.x + lerp(a.x, b.x, u); val y2 = p.y + 46 + lerp(a.y, b.y, u) - up; g.alpha = .35 * k; g.line(x1, y1, x2, y2, 0x50B4FF, 8.0); g.alpha = k; g.line(x1, y1, x2, y2, 0xD2F0FF, 2.2) } }
    }) { dt -> t += dt; t < E }
    at(.05) { snd(FxSnd.LIST, .9) }; at(.45) { snd(FxSnd.ZEDNIK, .5) }; at(.75) { snd(FxSnd.ZEDNIK, .5) }; at(1.05) { snd(FxSnd.KOUZLO, .5); repeat(20) { spark(p.x + rnd(-50, 50), p.y + rnd(-50, 40), rnd(-40, 40), rnd(-110, -20), 0x8CD2FF, rnd(.4, .8), 0) } }
}
/** Goblin šaman: hůl bouchne o zem, zelený dým a svítící oči. */
internal fun BattleFx.shaman() {
    val p = spot3(205.0); val zh = 260.0; dimTo = .5; val hit = .5
    relic(I.saman, p, zh, 1.75, 0x78DC46, rot = { t -> -.16 * sin(clamp(t / hit) * PI) }, more = { g, t, k -> val b = clamp((t - hit) / .15) * k; g.add { g.alpha = b * (.7 + .3 * sin(T * 18)); g.blit(glow(0x96FF50), p.x, p.y - zh * .34, 120); g.alpha = b; for (i in 0 until 7) { val a = i / 7.0 * FX_TAU + T * 2.2; g.blit(glow(0x8CFF5A), p.x + cos(a) * 92, p.y - zh * .1 + sin(a) * 34, 26) } } }, step = { t, dt -> if (t > hit && t < 1.3 && R() < dt * 34) { val a = rnd(0, FX_TAU); smoke(p.x + cos(a) * 60, p.y + zh * .4, cos(a) * 60, rnd(-120, -50), 34, rnd(90, 150), rnd(.8, 1.3), .5, I.green) } })
    at(hit) { shake = max(shake, 6.0); snd(FxSnd.TEZKY, .6); snd(FxSnd.KOUZLO, .5); spr(glow(0xB4FF82), p.x, p.y + zh * .45, 60, 340, .3, add = true, rot = 0.0, ease = 1, sx = 1, key = true); dust(p.x, p.y + zh * .46, 6, .8); val h = hand3(true); at(.35) { wisp(p.x, p.y - zh * .34, h.x, h.y, .5, 0x8CFF5A, bow = -80.0) } }
    at(1.3) { dimTo = 0.0 }
}
/** Chaotický mudrc: čtyři obsidiánové střepy krouží ve víru, jeden vybere a vyšlehne. */
internal fun BattleFx.sage() {
    val c = card3(); var t = 0.0; val E = 1.8; dimTo = .55; val h = hand3(true); val l = light(c.x, c.y, 420, 0, 0xFF7828); val im = I.obsidian
    cust({ g ->
        val k = env(t, .35, E, .3); if (k > 0) {
            g.alpha = .7 * k; g.blit(I.swirl[1], c.x, c.y, 330 * k, 250 * k, T * 3); g.add { g.alpha = .6 * k; g.blit(I.swirl[3], c.x, c.y, 240 * k, 180 * k, -T * 4) }
            val sel = clamp((t - 1.0) / .2)
            for (i in 0..3) { val a = i * PI / 2 + t * (2 + 2.4 * clamp(t)); val r = 130 * k * (if (i > 0) 1 + .5 * sel else 1.0); val zh = 62.0; val w = zh * im.w / im.h; val x = c.x + cos(a) * r; val y = c.y + sin(a) * r * .6; g.add { g.alpha = (if (i == 0) .5 + .5 * sel else .5 * (1 - sel)) * k; g.blit(glow(if (i == 0) 0xFFB43C else 0xFF5A1E), x, y, 110) }; g.alpha = k * (if (i > 0) 1 - .8 * sel else 1.0); g.at(x, y, a + PI / 2) { g.img(im, -w / 2, -zh / 2, w, zh) } }
        }
    }, back = false) { dt -> t += dt; l.i = env(t, .3, E, .4) * .6; if (R() < dt * 30) { val a = rnd(0, FX_TAU); spark(c.x + cos(a) * 150, c.y + sin(a) * 90, -sin(a) * 200, cos(a) * 120, 0xFF9632, .5, 0) }; if (t < E) true else { l.dead = true; false } }
    at(1.15) { snd(FxSnd.BLESK, .5); repeat(3) { val a = rnd(0, FX_TAU); bolt(c.x, c.y, c.x + cos(a) * 120, c.y + sin(a) * 80, 80.0, .2) }; wisp(c.x, c.y, h.x, h.y, .5, 0xFF8C28, 52.0, 70.0); dimTo = 0.0 }
}
/** Průzkum dolů: lucerna přejede přes políčka a postupně rozsvěcí doly. */
internal fun BattleFx.lantern() {
    val im = I.lucerna; val zh = 112.0; val w = zh * im.w / im.h; val ts = (0..3).map { tileAt(dir > 0, it) }; val xs = ts.map { it.x + it.w / 2 }.sorted(); val y = ts.maxOf { it.y + it.h } + zh * .62; var t = 0.0; val F = 1.15; val E = 1.6; var lit = 0; var x = xs.first(); dimTo = .6; val l = light(x, y, 300, 0, 0xFFBE64)
    cust({ g -> val k = env(t, .2, E, .3); val sw = .22 * sin(t * 6.5); g.add { g.alpha = .6 * k; g.blit(glow(0xFFBE64), x, y - zh * .3, 250); g.alpha = .5 * k; g.blit(glow(0xFFE6B4), x, y - zh * .8, 110, 130) }; g.alpha = k; g.at(x, y - zh / 2, sw) { g.img(im, -w / 2, 0, w, zh) } }) { dt ->
        t += dt; val e = clamp((t - .1) / F); x = lerp(xs.first(), xs.last(), e * e * (3 - 2 * e)); l.x = x; l.y = y; l.i = env(t, .2, E, .3) * .9
        while (lit < 4 && x >= xs[lit] - 4) { val z = ts.minByOrNull { abs(it.x + it.w / 2 - xs[lit]) }!!; z.gl = 1.0; z.gc = 0xFFC878; snd(FxSnd.KRYSTAL, .35); repeat(8) { spark(z.x + rnd(0, z.w), z.y + z.h * .7, rnd(-30, 30), rnd(-90, -10), 0xFFDCA0, .5, 60, rnd(1, 2)) }; lit++ }
        if (t > E - .5) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}
private fun BattleFx.tileAt(me: Boolean, i: Int): FxTile = tiles[(if (me) 0 else 4) + i] ?: FxTile(if (me) 40.0 + i * 92 else W - 400 + i * 92, 14.0, 84.0, 66.0).also { tiles[(if (me) 0 else 4) + i] = it }

/** Magický žolík: karta žolíka se roztočí, rozmnoží do vějíře a s úšklebkem zmizí v konfetách. */
internal fun BattleFx.joker() {
    val p = spot3(235.0); val im = I.zolik; val zh = 175.0; val w = zh * im.w / im.h; var t = 0.0; val E = 1.75; dimTo = .5; val cols = intArrayOf(0xB464FF, 0xFFC846, 0x46B4FF, 0xEB463C, 0x78DC46)
    cust({ g ->
        val k = env(t, .2, E, .22); val spin = cos(eo(clamp(t / .8)) * FX_TAU * 2); val fan = eo(clamp((t - .75) / .35)) * clamp((E - t) / .35)
        g.add { g.alpha = .5 * k; g.blit(glow(0xA050FF), p.x, p.y, 300) }
        for (i in listOf(-2, 2, -1, 1, 0)) { if (i != 0 && fan <= 0) continue; val o = i * fan; g.alpha = k * (if (i == 0) 1.0 else .85); g.at(p.x + o * 46, p.y + abs(o) * 12, o * .2, sx = if (abs(spin) < .05) .05 else spin) { g.img(im, -w / 2, -zh / 2, w, zh) } }
    }) { dt -> t += dt; if (t > .7 && t < 1.3) repeat(2) { spark(p.x + rnd(-90, 90), p.y + rnd(-60, 60), rnd(-160, 160), rnd(-240, -40), cols[(R() * 5).toInt().coerceAtMost(4)], rnd(.5, 1.1), 380, rnd(2, 4)) }; t < E }
    at(.1) { snd(FxSnd.SVIST, .5) }; at(.45) { snd(FxSnd.SVIST, .5) }; at(.78) { snd(FxSnd.MICHANI, .7) }; at(1.2) { dimTo = 0.0; val h = hand3(true); wisp(p.x, p.y, h.x, h.y, .45, 0xB464FF, bow = 80.0) }
}

// ── Toto kolo ────────────────────────────────────────────────────────────────

/** Chaotická replikace: z karty se oddělí dva chvějící se dvojníci a vrátí se do ní. */
internal fun BattleFx.replicate() {
    val c = card3(); val im = back(dir > 0); val w = 92.0; val h = w * im.h / im.w; var t = 0.0; val E = 1.5; dimTo = .4
    cust({ g ->
        val k = env(t, .15, E, .25); val o = sin(clamp(t / E) * PI).pow(.6) * 120
        for (s in listOf(-1, 1)) { val x = c.x + s * o; val j = if (t < .9) 1.0 else .3
            g.add { g.alpha = .55 * k; g.blit(glow(0xFF7828), x, c.y, 220) ; for (q in 0..1) { g.alpha = .35 * k; g.img(im, x - w / 2 + rnd(-5, 5) * j, c.y - h / 2 + rnd(-4, 4) * j, w, h) } }
            g.alpha = .75 * k; g.img(im, x - w / 2 + rnd(-1.5, 1.5) * j, c.y - h / 2, w, h)
            g.add { g.alpha = .8 * k; g.at(c.x, c.y + sin(t * 9 + s) * 30, if (s > 0) 0.0 else PI) { g.img(I.bolt[(T * 16).toInt() and 3], 0, -26, max(8.0, o), 52) } } }
    }) { dt -> t += dt; if (R() < dt * 40) spark(c.x + rnd(-140, 140), c.y + rnd(-60, 60), rnd(-50, 50), rnd(-70, 20), 0xFF9632, .5, 0); t < E }
    at(.1) { snd(FxSnd.BLESK, .4) }; at(.55) { snd(FxSnd.BLESK, .3) }; at(1.1) { dimTo = 0.0 }
}
/** Magický proud: dva proudy magie obtékají kartu a mění se v chaos. */
internal fun BattleFx.current() {
    val c = card3(); var t = 0.0; val E = 1.7; val l = light(c.x, c.y, 380, 0, 0x6E8CFF)
    cust({ g -> val k = env(t, .3, E, .4); g.add { for (s in 0..1) for (i in 0 until 26) { val q = i / 26.0; val a = t * 5 + s * PI - q * 3.6; val r = 150 * (.5 + .5 * clamp(t * 2)); val m = clamp(t / 1.2 - q * .3); val col = if (m > .5) 0xFF8228 else 0x5096FF; g.alpha = .5 * k * (1 - q); g.blit(glow(col), c.x + cos(a) * r, c.y + sin(a) * r * .5 + sin(a * 2 + s) * 22, 52 * (1 - q * .7)) } } }) { dt ->
        t += dt; l.i = env(t, .3, E, .4) * .5; for (s in 0..1) { val a = t * 5 + s * PI; if (R() < .6) spark(c.x + cos(a) * 150, c.y + sin(a) * 75, rnd(-40, 40), rnd(-40, 40), if (t > .6) 0xFF9632 else 0x78B4FF, .5, 0, rnd(1, 2)) }
        if (t < E) true else { l.dead = true; false }
    }
    at(.05) { snd(FxSnd.KOUZLO, .5) }; at(.65) { snd(FxSnd.KOUZLO, .5) }
}

// ── Ruce ─────────────────────────────────────────────────────────────────────

/** Hromadná sleva: zlaté mince dopadnou na každou kartu v mé ruce a cena se rozsvítí. */
internal fun BattleFx.discount() {
    val c = card3(); val rs = hexRects.sortedBy { it.centerX() }; var t0 = 0.0
    cust({ g -> val k = env(t0, .2, .9, .3); g.add { g.alpha = .6 * k; g.blit(glow(0xFFC83C), c.x, c.y, 260 * k) } }) { dt -> t0 += dt; t0 < max(.9, .5 + rs.size * .08 + 1.0) }
    rs.forEachIndexed { n, r -> at(.15 + n * .08) {
        val x1 = r.centerX().toDouble() - r.width() * .4; val y1 = r.centerY().toDouble() - r.height() * .42; val z = r.width() * .34; var t = 0.0; val F = .42; var hit = false; val bow = rnd(-60, 60); val D = .75; val im = I.mince
        cust({ g ->
            val e = clamp(t / F); val q = e * e * (3 - 2 * e); val x = lerp(c.x, x1, q) + sin(q * PI) * bow; val y = lerp(c.y, y1, q) - sin(q * PI) * 60
            if (t < F) { g.add { g.alpha = .6; g.blit(glow(0xFFD250), x, y, z * 2) }; g.alpha = 1.0; g.at(x, y, sx = cos(t * 24).let { if (abs(it) < .1) .1 else it }) { g.img(im, -z / 2, -z / 2, z, z) } }
            else { val a = t - F; val k = clamp((D - a) / .35); g.add { g.alpha = .7 * k; g.blit(glow(0xFFD250), x1, y1, z * 2.6); g.alpha = .22 * k; g.blit(glow(0xFFDC82), r.centerX(), r.centerY(), r.width() * 1.7, r.height() * 1.3) }; g.alpha = k; val s = z * (1 + .5 * a); g.at(x1, y1 - a * 34, sx = cos(a * 9).let { if (abs(it) < .1) .1 else it }) { g.img(im, -s / 2, -s / 2, s, s) } }
        }) { dt -> t += dt; if (t >= F && !hit) { hit = true; snd(FxSnd.ZISK, .5); repeat(10) { val a = rnd(0, FX_TAU); spark(x1, y1, cos(a) * rnd(40, 190), sin(a) * rnd(40, 190) - 40, 0xFFDC6E, rnd(.3, .6), 260) } }; t < F + D }
    } }
}
/** Letící rub pro výměny: oblouk, otáčení. */
private fun BattleFx.swapCard(im: Spr, a: V, b: V, F: Double, c: Int, bow: Double, spin: Double) {
    var t = 0.0; val w = 62.0; val h = w * im.h / im.w; var x = a.x; var y = a.y; val l = hypotV(b.x - a.x, b.y - a.y); val nx = -(b.y - a.y) / l; val ny = (b.x - a.x) / l
    cust({ g -> val e = clamp(t / F); g.add { g.alpha = .5; g.blit(glow(c), x, y, 130) }; g.alpha = clamp(t * 10) * clamp((F + .15 - t) / .15); g.at(x, y, spin * e, sx = cos(e * PI * 2).let { if (abs(it) < .08) .08 else it }) { g.img(im, -w / 2, -h / 2, w, h) } }) { dt ->
        t += dt; val e = clamp(t / F); val q = e * e * (3 - 2 * e); val o = sin(q * PI) * bow; x = lerp(a.x, b.x, q) + nx * o; y = lerp(a.y, b.y, q) + ny * o; if (R() < .5 && e < 1) spark(x + rnd(-18, 18), y + rnd(-26, 26), rnd(-30, 30), rnd(-30, 30), c, .45, 0, rnd(1, 2)); t < F + .15
    }
}
/** Krádež identity: obě ruce se protnou uprostřed a vymění si místa. */
internal fun BattleFx.swapHands() {
    val me = V(W / 2, H - 70); val op = V(W / 2, 40.0); val n = 5; dimTo = .6; var t = 0.0; val cy = (me.y + op.y) / 2; val l = light(W / 2, cy, 520, 0, 0xFF7828)
    cust({ g -> val k = env(t, .3, 1.9, .4); g.at(W / 2, cy, sy = .6) { g.alpha = .75 * k; g.blit(I.swirl[1], 0, 0, 420 * k, 420 * k, T * 2.6); g.add { g.alpha = .8 * k; g.blit(I.swirl[3], 0, 0, 300 * k, 300 * k, -T * 3.6); g.alpha = .5 * k; g.blit(glow(0xFF8228), 0, 0, 560) } } }, back = false) { dt -> t += dt; l.i = env(t, .3, 1.9, .4) * .8; if (t < 1.9) true else { l.dead = true; false } }
    for (i in 0 until n) at(.25 + i * .1) { snd(FxSnd.KARTA, .6); val o = (i - (n - 1) / 2.0) * 62; swapCard(back(true), V(me.x + o, me.y), V(op.x - o, op.y), .85, 0x50C8DC, 190.0, FX_TAU); swapCard(back(false), V(op.x + o, op.y), V(me.x - o, me.y), .85, 0xF05046, 190.0, FX_TAU) }
    at(.75) { shake = 5.0; snd(FxSnd.BLESK, .6); repeat(5) { val a = rnd(0, FX_TAU); bolt(W / 2, cy, W / 2 + cos(a) * rnd(120, 220), cy + sin(a) * rnd(80, 140), 120.0, .22) } }
    at(1.5) { dimTo = 0.0 }
}
/** Velký zmatek: vichr vysaje obě ruce, karty krouží v tornádu a rozletí se zpátky. */
internal fun BattleFx.turmoil() {
    val me = V(W / 2, H - 70); val op = V(W / 2, 40.0); val cx = W / 2; val cy = (me.y + op.y) / 2; dimTo = .55; var t = 0.0; val E = 2.4; val n = 12
    val r0 = DoubleArray(n) { rnd(90, 230) }; val a0 = DoubleArray(n) { rnd(0, FX_TAU) }; val z0 = DoubleArray(n) { rnd(34, 52) }; val h0 = DoubleArray(n) { rnd(-120, 110) }
    cust({ g ->
        val k = env(t, .4, E, .5)
        for (i in 0..3) { val yy = cy + 130 - i * 85; val z = (170 + i * 95) * k; g.at(cx + sin(t * 4 + i) * 14, yy, sy = .42) { g.alpha = .55 * k; g.blit(I.smoke[i], 0, 0, z, z, T * (5 - i)); g.add { g.alpha = .16 * k; g.blit(I.swirl[i], 0, 0, z, z, T * (6 - i)) } } }
        for (i in 0 until n) { val im = back(i % 2 == 0); val go = clamp((t - .15 - i * .04) / .5); val out = clamp((t - 1.65 - i * .03) / .45).let { it * it }; if (go <= 0) continue; val a = a0[i] + t * 6.5; val s = if (i % 2 == 0) me else op; val e = eo(go); val x1 = cx + cos(a) * r0[i]; val y1 = cy + h0[i] + sin(a) * r0[i] * .32
            val x = lerp(lerp(s.x + (i - n / 2) * 26, x1, e), s.x + (n / 2 - i) * 26, out); val y = lerp(lerp(s.y, y1, e), s.y, out); val w = z0[i]; val h = w * im.h / im.w; g.alpha = clamp((1 - out) * 4) * (.7 + .3 * sin(a)); g.at(x, y, a * .7, sx = cos(t * 7 + i).let { if (abs(it) < .12) .12 else it }) { g.img(im, -w / 2, -h / 2, w, h) } }
    }) { dt -> t += dt; if (t < 1.8) { shake = max(shake, 2.5); if (R() < dt * 50) { val a = rnd(0, FX_TAU); spark(cx + cos(a) * 240, cy + rnd(-150, 150), -sin(a) * 420, rnd(-80, 40), pickC(0xFF9632, 0xDCDCC8), .5, 0) } }; t < E }
    at(.1) { snd(FxSnd.VICHR, 1.0) }; at(1.0) { snd(FxSnd.VICHR, .8) }; at(.2) { snd(FxSnd.MICHANI, .8) }; at(1.65) { snd(FxSnd.MICHANI, .8); dimTo = 0.0 }
}

// ── Doly a suroviny ──────────────────────────────────────────────────────────

/** Chaotická přeměna: krystal magie se vytrhne z políčka, ve víru zrudne a zarazí se do chaosu. */
internal fun BattleFx.convertMine() {
    val a = tileAt(dir > 0, 0); val b = tileAt(dir > 0, 3); val x0 = a.x + a.w / 2; val y0 = a.y + a.h / 2; val x1 = b.x + b.w / 2; val y1 = b.y + b.h / 2; val c = card3(); val im = I.obsidian; val zh = 74.0; val w = zh * im.w / im.h; var t = 0.0; val A = .5; val B = 1.15; val E = 1.6; var done = false; var x = x0; var y = y0; val blue = I.obsidian.tint(0xFFFFFF, 0x20507F); val red = I.obsidian.tint(0xFFFFFF, 0x7F3C10)
    a.sh = 9.0; a.gl = 1.0; a.gc = 0x4696FF; snd(FxSnd.KRYSTAL, .7); repeat(12) { stone(x0, y0, rnd(-160, 160), rnd(-240, -20), rnd(2, 5), 0x6C9CE0) }
    cust({ g ->
        if (!done) { val m = clamp((t - A) / (B - A)); val sw = sin(m * PI)
            if (m > 0 && m < 1) { g.alpha = sw; g.blit(I.swirl[1], c.x, c.y, 260 * sw, 260 * sw, T * 6); g.add { g.alpha = sw; g.blit(I.swirl[2], c.x, c.y, 190 * sw, 190 * sw, -T * 8) } }
            g.add { g.alpha = .7 * (1 - m); g.blit(glow(0x4696FF), x, y, 140); g.alpha = .8 * m; g.blit(glow(0xFF8228), x, y, 160) }
            g.at(x, y, t * 7) { g.alpha = 1.0; g.img(blue, -w / 2, -zh / 2, w, zh); g.alpha = m; g.img(red, -w / 2, -zh / 2, w, zh) } }
    }) { dt ->
        t += dt; val q0 = clamp(t / A).let { it * it * (3 - 2 * it) }; val q1 = clamp((t - B) / .35).pow(1.5)
        x = lerp(lerp(x0, c.x, q0), x1, q1); y = lerp(lerp(y0, c.y, q0), y1, q1) + sin(q0 * PI) * 40; spark(x, y, rnd(-40, 40), rnd(-40, 40), if (t > .8) 0xFF9632 else 0x78B4FF, .4, 0, rnd(1, 2))
        if (t >= B + .35 && !done) { done = true; b.sh = 11.0; b.gl = 1.3; b.gc = 0xFF8C28; snd(FxSnd.KAMEN, .6); snd(FxSnd.ZISK, .8); shake = max(shake, 4.0); spr(glow(0xFFB464), x1, y1, 30, 170, .3, add = true, rot = 0.0, ease = 1, key = true); repeat(16) { val an = rnd(0, FX_TAU); spark(x1, y1, cos(an) * rnd(60, 260), sin(an) * rnd(60, 260), 0xFF9632, .5, 200) } }
        t < E
    }
}
/** Zasypaný důl: do políčka oběti se sesypou balvany a chvíli na něm leží. */
internal fun BattleFx.caveIn(i: Int) {
    val z = tileAt(dir < 0, i); val n = 7; val px = DoubleArray(n) { z.x + z.w * (.12 + .76 * ((it * .37) % 1.0)) }; val py = DoubleArray(n) { z.y + z.h * (.92 - .1 * (it / 3)) - (it / 3) * 14 }; val zz = DoubleArray(n) { rnd(26, 42) }; val rr = DoubleArray(n) { rnd(0, 6) }; var t = 0.0; val E = 1.9; val hit = BooleanArray(n)
    for (q in 0..3) at(q * .1) { z.sh = max(z.sh, 5.0); dust(z.x + rnd(0, z.w), z.y + z.h, 1, .4) }
    cust({ g -> val k = clamp((E - t) / .4); for (j in 0 until n) { val f = clamp((t - .25 - j * .08) / .26); if (f > 0) { g.alpha = k; g.blit(I.balvan, px[j], lerp(z.y - 120, py[j], f * f), zz[j], zz[j], rr[j] + (1 - f) * 4) } } }) { dt ->
        t += dt; for (j in 0 until n) if (!hit[j] && t > .51 + j * .08) { hit[j] = true; z.sh = max(z.sh, 7.0); shake = max(shake, 2.5); snd(FxSnd.KAMEN, .5); repeat(3) { smoke(px[j], py[j], rnd(-70, 70), rnd(-40, 10), 18, rnd(50, 80), rnd(.6, 1), .6, I.dustS) }; repeat(4) { stone(px[j], py[j], rnd(-120, 120), rnd(-170, 0), rnd(2, 5)) }; if (j == n - 1) { z.crack = 1.2; z.gl = .8; z.gc = 0xFF5A32 } }
        t < E
    }
}
/** Magické rozdělení: všechna magie se slije do karty a ta se rozštípne na dvě poloviny. */
internal fun BattleFx.split() {
    val a = tileAt(dir > 0, 0); val c = card3(); dimTo = .45; a.sh = 7.0; a.gl = 1.0; a.gc = 0x4696FF; var t = 0.0; val F = .62; val E = 1.25; val im = I.icons[0]; val k0 = 30.0 / max(im.w, im.h)
    for (i in 0 until 9) at(i * .045) { var q = 0.0; val x0 = a.x + a.w / 2 + rnd(-18, 18); val y0 = a.y + a.h / 2; val bow = rnd(-80, 80); cust({ g -> val e = clamp(q / .45).pow(1.5); val x = lerp(x0, c.x, e) + sin(e * PI) * bow; val y = lerp(y0, c.y, e); g.add { g.alpha = .7; g.blit(glow(0x4696FF), x, y, 76) }; g.alpha = 1.0; g.blit(im, x, y, im.w * k0, im.h * k0, q * 8) }) { dt -> q += dt; q < .45 } }
    cust({ g -> val m = clamp((t - F) / .16); val k = clamp((E - t) / .35); g.add { val z = 60 + 130 * clamp(t / F); if (m <= 0) { g.alpha = .8 * clamp(t * 4); g.blit(glow(0x5AA0FF), c.x, c.y, z) } else for (s in listOf(-1, 1)) { val o = s * 110 * eo(m); g.alpha = .85 * k; g.blit(glow(if (s < 0) 0xEB463C else 0xD7D7C8), c.x + o, c.y, 130); g.alpha = k; g.blit(glow(0xFFFFFF), c.x + o, c.y, 36) }
        if (m > 0) { g.alpha = k * (1 - m * .5); g.at(c.x, c.y, PI / 2) { g.img(glow(0xFFFFFF), -170, -5, 340, 10) } } } }) { dt -> t += dt; t < E }
    at(F) { snd(FxSnd.KRYSTAL, .8); flash = max(flash, .08); flashC = 0xC8DCFF; shake = max(shake, 4.0); repeat(24) { val s = if (R() < .5) -1 else 1; spark(c.x, c.y + rnd(-90, 90), s * rnd(80, 320), rnd(-60, 60), if (s < 0) 0xFF6450 else 0xE6E6DC, .5, 100) } }
    at(1.0) { dimTo = 0.0 }
}

/** Archmág – zlevnění: z krystalu hole vyletí modré koule na každou kartu v ruce, karta se rozzáří modrým výbojem
 *  a do rohu s cenou se vtiskne znak magie (jako Kletba cen, jen modře a ve prospěch hrajícího). */
internal fun BattleFx.magicDiscount(delay: Double, want: Int, draw: HandDraw? = null, mine: Boolean = false) {
    val c = card3(); val bl = I.bolt.map { it.tint(0x9CCBFF, 0x001438) }; val run = cur
    // Archmág nejdřív lízne, pak zlevní: čekej, až líznuté karty doletí do ruky (počet karet
    // dosáhne očekávaného a chvíli se nemění), ať se zlevní i ony. Přelíznutí (plná ruka) → pojistka.
    // Offline hráč ([draw]) líže postupně a konec ohlásí sám; počet karet nestačí (spálení, past, Únava, líz navíc).
    draw?.wanted = true
    var sinceDone = 0.0
    var w = 0.0; var last = -1; var still = 0.0; var go = false
    cust { dt ->
        w += dt; val n = freshHex().size; if (n != last) { last = n; still = 0.0 } else still += dt
        if (draw?.done == true) sinceDone += dt
        val ready = if (draw != null) (sinceDone >= .3 && still >= .3) || w >= delay + 12.0
                    else (n >= want && still >= .3) || (still >= .9 && w >= delay + 1.0) || w >= delay + 4.0
        if (!go && w >= delay && ready) { go = true; start(run) { discountHand(c, bl, mine) } }
        !go
    }
}
/** [mine] = moje ruka: cena každé karty se ukáže až se zásahem (viz [HandPrices]). */
private fun BattleFx.discountHand(c: V, bl: List<Spr>, mine: Boolean) {
    run {
        val rs = freshHex().sortedBy { it.centerX() }; if (rs.isEmpty()) { if (mine) HandPrices.release(); return@run }
        snd(FxSnd.KOUZLO, .6)
        rs.forEachIndexed { n, r -> at(n * .08) {
            val x1 = r.centerX().toDouble(); val y1 = r.centerY().toDouble(); val w = r.width().toDouble(); val h = r.height().toDouble()
            var t = 0.0; var x = c.x; var y = c.y; val F = .34; var hit = false; val bow = rnd(-80, 80); val ph = rnd(0, 6); val D = 1.15; var zap = 0.0
            cust({ g ->
                if (t < F) { g.add { g.alpha = .75; g.blit(glow(0x3C8CFF), x, y, 86); g.alpha = 1.0; g.blit(glow(0xDCF0FF), x, y, 26) } }
                else {
                    val a = t - F; val k = clamp(a / .12) * clamp((D - a) / .4)
                    g.add { g.alpha = .45 * k * (.8 + .2 * sin(T * 23 + ph)); g.blit(glow(0x3C8CFF), x1, y1, w * 1.9, h * 1.5)
                        val fr = (T * 16 + ph * 3).toInt(); val px = doubleArrayOf(-w / 2, w / 2, w / 2, -w / 2, -w / 2); val py = doubleArrayOf(-h / 2, -h / 2, h / 2, h / 2, -h / 2)
                        for (s in 0..3) { val lx = px[s + 1] - px[s]; val ly = py[s + 1] - py[s]; val ln = kotlin.math.hypot(lx, ly); g.at(x1 + px[s], y1 + py[s], kotlin.math.atan2(ly, lx)) { g.alpha = k * .8; g.img(bl[(fr + s) and 3], -ln * .04, -w * .16, ln * 1.08, w * .32) } }
                    }
                }
            }) { dt ->
                t += dt
                if (t < F) { val e = (t / F).pow(1.3); x = lerp(c.x, x1, e) + bow * sin(e * PI); y = lerp(c.y, y1, e); repeat(2) { spark(x, y, rnd(-70, 70), rnd(-70, 70), pickC(0x8CC8FF, 0xDCF0FF), rnd(.2, .45), 0, rnd(1, 2)) } }
                else {
                    if (!hit) { hit = true; if (mine) { if (n == rs.lastIndex) HandPrices.release() else HandPrices.strike(n) }; snd(FxSnd.ZISK, .4); spr(glow(0xC8E6FF), x1, y1, 30, h * 1.2, .16, add = true, rot = 0.0, layer = 2, ease = 1, key = true); repeat(14) { val a = rnd(0, FX_TAU); val v = rnd(60, 280); spark(x1, y1, cos(a) * v, sin(a) * v, pickC(0x8CC8FF, 0xDCF0FF), rnd(.3, .6), 100) } }
                    zap += dt; if (zap > .12 && t < F + D - .4) { zap = 0.0; repeat(3) { spark(x1 + rnd(-.5, .5) * w, y1 + rnd(-.5, .5) * h, rnd(-40, 40), rnd(20, 110), pickC(0x8CC8FF, 0xDCF0FF), rnd(.3, .6), 60, rnd(1, 2)) } }
                }
                t < F + D
            }
        } }
    }
}

/** Kámen mudrců: nad kartou se roztočí rudý krystal, kolem něj krouží zlaté proudy a v záblesku se suroviny přemění. */
internal fun BattleFx.transmute() {
    val p = spot3(205.0); val zh = 130.0; val hit = .7; dimTo = .45
    relic(I.kristal.tint(0xFF7070, 0x3C0000), p, zh, 1.7, 0xFF4646, rot = { t -> sin(t * 3) * .12 }, more = { g, t, k ->
        g.add { for (j in 0 until 4) { val a = T * 3 + j * FX_TAU / 4; val r = 110.0 * k; val c = intArrayOf(0x4696FF, 0xEB463C, 0xA0A0A0, 0xFF8C28)[j]
            g.alpha = .8 * k; g.blit(glow(c), p.x + cos(a) * r, p.y + sin(a) * r * .45, 46); g.alpha = .5 * k; g.blit(glow(0xFFD25A), p.x + cos(a - .3) * r, p.y + sin(a - .3) * r * .45, 26) } }
    })
    at(.1) { snd(FxSnd.KOUZLO, .6) }
    at(hit) { snd(FxSnd.KRYSTAL, .8); flash = max(flash, .08); flashC = 0xFFD28C; shake = max(shake, 4.0); repeat(36) { val a = rnd(0, FX_TAU); val v = rnd(80, 340); spark(p.x, p.y, cos(a) * v, sin(a) * v, pickC(0xFFD25A, 0xFF6E5A, 0xFFF0C8), rnd(.4, .8), 120) } }
    at(1.5) { dimTo = 0.0 }
}

// ── Aury (2026-12-03) ────────────────────────────────────────────────────────

/**
 * Kovadlina se žhavou čepelí na zemi v [x], široká [w]: kovářské kladívko se nad ní zvedá a v časech [hits] do čepele buší.
 * Rukojeť drží neviditelná ruka vlevo, kladívko se otáčí kolem ní; při úderu leží hlava přesně na čepeli.
 */
internal fun BattleFx.anvil(x: Double, w: Double, hits: DoubleArray, E: Double, loud: Double) {
    val im = I.kovadlina; val h = w * im.h / im.w; val kw = w * .74; val km = I.kladivko; val kh = kw * km.h / km.w; val d = dir; val foot = GY + 12
    val sx = w * .10; val sy = -h * .96                                       // místo úderu na čepeli (od paty kovadliny)
    val hot = V(x + d * sx, foot + sy); val l = light(hot.x, hot.y, w * 1.5, 0, 0xFF8C32); var t = 0.0
    /** Natočení kladívka: pomalý nápřah, rychlý pád, po dopadu krátce odskočí. */
    fun swing(): Double {
        val next = hits.firstOrNull { it > t }; val last = hits.lastOrNull { it <= t }
        val up = if (last == null) 1.0 else eo(clamp((t - last) / .2)); if (next == null) return -.55 * up
        return -1.15 * up * (1 - clamp((t - (next - .09)) / .09).pow(2))
    }
    fun flash() = hits.lastOrNull { it <= t }?.let { clamp(1 - (t - it) / .22) } ?: 0.0
    cust({ g ->
        val k = env(t, .2, E, .3); if (k > 0) {
            val f = flash(); val r = swing(); val jolt = -3 * f
            g.add { g.alpha = (.30 + .35 * f) * k; g.blit(glow(0xFF8C32), hot.x, hot.y, w * (1.3 + .4 * f)) }
            g.alpha = k * .6; g.blit(I.dark[1], x, foot - 4, w * 1.1, w * .22); g.alpha = k
            g.at(x, foot + jolt, 0.0, d < 0) { g.img(im, -w / 2, -h, w, h) }
            g.add { g.alpha = (.25 + .6 * f) * k; g.at(x, foot + jolt, 0.0, d < 0) { g.img(im, -w / 2, -h, w, h) } }
            g.alpha = k
            g.at(hot.x, hot.y, 0.0, d < 0) {
                g.c.save(); g.c.translate((-kw * .82).toFloat(), (-kh * .5 + kh * .35 * r).toFloat()); g.rot(r); g.img(km, -kw * .08, -kh / 2, kw, kh); g.c.restore()
            }
            if (f > 0) g.add { g.alpha = f * k; g.blit(glow(0xFFF0C8), hot.x, hot.y, w * .55 * (1.3 - .5 * f)) }
            g.alpha = 1.0
        }
    }) { dt ->
        t += dt; l.i = env(t, .2, E, .3) * (.4 + .6 * flash())
        if (R() < dt * 14) spark(hot.x + rnd(-w, w) * .25, hot.y, rnd(-14, 14), rnd(-70, -20), 0xFF8C32, rnd(.4, .8), 0, rnd(1, 2))
        if (t < E) true else { l.dead = true; false }
    }
    for (q in hits) at(q) {
        snd(FxSnd.KOV, loud); shake = max(shake, 4.0 * loud)
        repeat(24) { val a = rnd(-PI * .95, -PI * .05); val v = rnd(120, 480) * (.5 + w / 440); spark(hot.x + rnd(-8, 8), hot.y, cos(a) * v, sin(a) * v, pickC(0xFFB450, 0xFFE6A0, 0xFF7814), rnd(.3, .7), 700) }
    }
}

/** Kovárna: na bojišti vyroste kovadlina a kladívko na ní třemi údery vyková čepel. */
internal fun BattleFx.forge() { dimTo = .45; anvil(spot3(215.0).x, 230.0, doubleArrayOf(.5, .95, 1.4), 2.05, .7); at(1.8) { dimTo = 0.0 } }

/** Hvězdná observatoř: mosazný dalekohled míří vzhůru, nad ním se rozsvítí hvězdy a jedna spadne do ruky. */
internal fun BattleFx.observatory() {
    val p = spot3(210.0); val zh = 120.0; dimTo = .55
    relic(I.dalekohled, p, zh, 1.8, 0xFFD25A, dir < 0, rot = { t -> -.55 + .04 * sin(t * 3) }, more = { g, t, k ->
        g.add { for (i in 0 until 14) { val a = i * 2.39; val r = 60 + (i * 37) % 120; val tw = .5 + .5 * sin(T * 6 + i); g.alpha = k * tw * clamp((t - .3 - i * .03) / .2); g.blit(glow(if (i % 3 == 0) 0xFFE6A0 else 0xB4C8FF), p.x + cos(a) * r, p.y - 150 + sin(a) * r * .45, 14 + 10 * tw) } }
    })
    at(.25) { snd(FxSnd.KRYSTAL, .6) }; at(.9) { snd(FxSnd.KOUZLO, .5) }
    at(1.0) { val h = hand3(true); var t = 0.0; cust({ g -> val q = eo(clamp(t / .5)); g.add { g.alpha = 1 - q * .5; g.blit(glow(0xFFE6A0), lerp(p.x, h.x, q), lerp(p.y - 150, h.y, q) - 60 * sin(q * PI), 40) } }) { dt -> t += dt; t < .5 } }
    at(1.7) { dimTo = 0.0 }
}

/** Ochromení: ocelový meč spoutaný modrými runami; kruh run se usadí nad soupeřovým hradem. */
internal fun BattleFx.cripple() {
    // meč (sprite vodorovně, špička vpravo) postavený svisle špičkou dolů; kolem čepele tři kruhy run
    val p = spot3(205.0); val zh = 44.0; val ln = zh * I.mec.w / I.mec.h; val e = if (dir > 0) ec else pc; val ex = e.cx; val ey = GY - e.s * .8; dimTo = .5
    relic(I.mec.tint(0xA0B4D2), p, zh, 1.6, 0x5A8CFF, rot = { PI / 2 }, more = { g, t, k ->
        g.add { for (j in 0..2) { val y = p.y - ln * .15 + j * ln * .16; g.alpha = .8 * k; g.at(p.x, y, sy = .3) { g.arc(0, 0, 34.0, T * 3 + j, T * 3 + j + 4.6, 0x8CB4FF, 4.0) } } }
    })
    at(.3) { snd(FxSnd.KOV, .6) }; at(.6) { snd(FxSnd.KOUZLO, .6) }
    at(.8) { var t = 0.0; cust({ g -> val k = clamp(t / .3) * clamp((1.1 - t) / .4); g.add { g.alpha = .5 * k; g.blit(glow(0x5A8CFF), ex, ey, 220); for (i in 0 until 10) { val a = i / 10.0 * FX_TAU + t * 2; g.alpha = k; g.blit(glow(0xC8DCFF), ex + cos(a) * 110, ey + sin(a) * 34, 18) } } }) { dt -> t += dt; t < 1.1 } }
    at(1.6) { dimTo = 0.0 }
}

// ── Archetypy Nekromant a Aury (2026-12-04) ─────────────────────────────────

/** Vyvolání nemrtvých: před vlastním hradem se roztrhne zem a vyderou se tři kostlivci, pak se rozplynou v duše, které odletí do ruky. */
internal fun BattleFx.raiseDead() {
    // Před vlastním hradem se na třech místech roztrhne zem, ze zeleného světla se vyderou kostlivci
    // (fx_kostlivec, oříznutý zemí), chvíli stojí a rozplynou se v duše, které odletí do ruky.
    val s = src(); val d = dir; val h = hand3(true); val sk = I.kostlivec
    val hh = 150.0; val ww = hh * sk.w / sk.h; dimTo = .5
    snd(FxSnd.TEMNY, .7)
    for (i in 0..2) {
        val x0 = s.cx + d * (s.side * .5 + 95 + i * 105); val t0 = .12 + i * .26; val E = t0 + 1.55
        var t = 0.0; val tilt = rnd(-.12, .12) * d; val flip = (i % 2 == 1) == (d > 0)
        at(t0) {
            snd(FxSnd.TEMNY, .45); shake = max(shake, 3.0)
            light(x0, GY - 30, 190, .8, 0x50FF78, 1.2)
            repeat(12) { stone(x0 + rnd(-ww * .35, ww * .35), GY - 2, rnd(-130, 130), rnd(-330, -120), rnd(2.0, 4.5), 0x5A4632) }
            repeat(7) { smoke(x0 + rnd(-40, 40), GY, rnd(-30, 30), rnd(-70, -25), 26, rnd(70, 110), rnd(.7, 1.1), .45, I.green) }
        }
        cust({ g ->
            val rise = eo(clamp((t - t0) / .75)); val k = clamp((t - t0) / .12) * clamp((E - t) / .35)
            if (k <= 0) return@cust
            // díra v zemi
            g.add { g.alpha = .55 * k; g.blit(glow(0x3CC864), x0, GY - 4, ww * 1.5, 46) }
            g.c.save(); g.c.clipRect((-W).toFloat(), -4000f, (2 * W).toFloat(), (GY + 6).toFloat())
            g.alpha = k; g.at(x0, GY + 6 + (1 - rise) * hh + sin(t * 9 + i) * 2 * (1 - rise), tilt * (1 - rise * .6), flip) { g.img(sk, -ww / 2, -hh, ww, hh) }
            g.c.restore()
            g.add { g.alpha = k * (.5 + .3 * sin(T * 12 + i)); g.blit(glow(0x78FF96), x0, GY + 6 + (1 - rise) * hh - hh * .62, 26) }
        }) { dt ->
            t += dt
            if (t > t0 && t < t0 + .8 && R() < dt * 25) stone(x0 + rnd(-ww * .3, ww * .3), GY - 2, rnd(-60, 60), rnd(-180, -60), rnd(1.5, 3.0), 0x5A4632)
            t < E
        }
        // Kostlivec se rozplyne v duši, která odletí do ruky (3 karty Kostlivec)
        at(E - .3) { snd(FxSnd.KOUZLO, .35); wisp(x0, GY - hh * .55, h.x + (i - 1) * 60, h.y, .5, 0x50FF78, 34.0, bow = -120.0 + i * 60) }
    }
    at(2.3) { dimTo = 0.0 }
}

/** Nemrtvá legie (i Lich): z mlhy u vlastního hradu se zvedne přízračné vojsko kostlivců, chvíli stojí a rozplyne se v zelený dým. */
internal fun BattleFx.legion() {
    val s = src(); val d = dir; val w = 380.0; val hh = w * I.armada.h / I.armada.w; val x0 = s.cx + d * (s.side * .5 + 230); val ghost = I.armadaKostry.tint(0xB4E6C0, 0x0A2810)
    var t = 0.0; val E = 2.1; dimTo = .55; val l = light(x0, GY - 70, 380, 0, 0x50FF78)
    snd(FxSnd.TEMNY, .8); at(.5) { snd(FxSnd.ROH, .8) }
    cust({ g ->
        val rise = eo(clamp(t / .7)); val k = rise * clamp((E - t) / .5)
        if (k <= 0) return@cust
        g.add { g.alpha = .5 * k; g.blit(glow(0x3CC864), x0, GY - 30, w * 1.5, 120) }
        g.c.save(); g.c.clipRect((-W).toFloat(), -4000f, (2 * W).toFloat(), (GY + 14).toFloat())
        g.alpha = .78 * k; g.at(x0 + sin(T * 2) * 4, GY + 12 + (1 - rise) * hh, 0.0, d < 0) { g.img(ghost, -w / 2, -hh, w, hh) }
        g.c.restore()
        g.add { for (i in 0..4) { g.alpha = k * .55 * rnd(.8, 1.0); g.blit(glow(0x78FF96), x0 + (i - 2) * w * .2, GY - hh * .75 + sin(T * 7 + i) * 6, 46) } }
    }) { dt ->
        t += dt; l.i = .6 * clamp(t / .4) * clamp((E - t) / .5)
        if (t < E - .3 && R() < dt * 30) smoke(x0 + rnd(-w * .55, w * .55), GY + 2, rnd(-20, 20), rnd(-50, -15), 30, rnd(90, 140), rnd(.9, 1.4), .5, I.green, ay = -6)
        if (t > E - .6 && R() < dt * 60) spark(x0 + rnd(-w * .5, w * .5), GY - rnd(0, hh), rnd(-40, 40), rnd(-140, -40), pickC(0x78FF96, 0xC8FFD2), rnd(.4, .8), -30)
        if (t > E - .5) dimTo = 0.0
        if (t > E) { l.dead = true; false } else true
    }
}

/** Kniha zaklínadel: kniha se otevře, nad stránkami se zvednou tři kruhy aur (zlatý, modrý, fialový) a jeden odletí do ruky. */
internal fun BattleFx.grimoire() {
    val p = spot3(210.0); val zh = 120.0; dimTo = .5; val cols = intArrayOf(0xFFD25A, 0x5AA0FF, 0xB46EFF)
    relic(I.kniha, p, zh, 1.8, 0xFFD28C, more = { g, t, k ->
        g.add { for (j in 0..2) { val b = clamp((t - .3 - j * .15) / .3) * k; if (b > 0) { val y = p.y - zh * .45 - j * 44 - 20 * b; g.alpha = .9 * b; g.at(p.x, y, sy = .32) { g.arc(0, 0, 70.0 - j * 8, T * (2 + j), T * (2 + j) + 5.4, cols[j], 5.0) }; g.alpha = .3 * b; g.blit(glow(cols[j]), p.x, y, 170) } } }
    })
    at(.1) { snd(FxSnd.LIST, .8) }; at(.45) { snd(FxSnd.KOUZLO, .5) }; at(.75) { snd(FxSnd.KRYSTAL, .5) }
    at(1.15) { val h = hand3(true); wisp(p.x, p.y - zh * .45 - 88, h.x, h.y, .5, 0xB46EFF, 40.0, bow = 80.0) }
    at(1.7) { dimTo = 0.0 }
}

/**
 * Kamenný kvádr na zemi v [x], široký [w]: krumpáč se nad ním zvedá a v časech [hits] se do něj zasekne.
 * S každou ranou přibudou praskliny; poslední ho rozštípne vedví a půlky se rozestoupí.
 */
internal fun BattleFx.hewStone(x: Double, w: Double, hits: DoubleArray, E: Double, loud: Double) {
    val im = I.kvadr; val h = w * im.h / im.w; val pk = I.krumpac; val pw = w * .92; val ph = pw * pk.h / pk.w; val d = dir; val foot = GY + 12
    val sx = -w * .06; val sy = -h * .84                                     // kam dopadá hrot (od paty kvádru)
    val split = hits.last(); val l = light(x, foot - h, w * 1.4, 0, 0xE6C89A); var t = 0.0
    // praskliny: lomené čáry z místa úderu, s každou ranou se rozběhnou další
    val cracks = List(hits.size * 3) { i ->
        val pts = ArrayList<V>(); var a = PI * (.5 + .34 * ((i % 3) - 1)) + rnd(-.15, .15); var px = sx; var py = sy; pts.add(V(px, py))
        repeat(4) { val q = h * rnd(.10, .17); px += cos(a) * q; py += sin(a) * q; a += rnd(-.5, .5); pts.add(V(px, py)) }; pts
    }
    // lom: klikatá hrana shora dolů, každá půlka má svou stranu
    val hrana = List(9) { i -> V(-w * .04 + (if (i % 2 == 0) -1 else 1) * w * rnd(.015, .05), -h * 1.05 + h * 1.15 * i / 8) }
    fun lom(s: Int) = android.graphics.Path().apply { moveTo((s * w).toFloat(), hrana[0].y.toFloat()); hrana.forEach { lineTo(it.x.toFloat(), it.y.toFloat()) }; lineTo((s * w).toFloat(), hrana.last().y.toFloat()); close() }
    val lomL = lom(-1); val lomR = lom(1)
    /** Natočení krumpáče: pomalý nápřah, rychlý pád, po dopadu zůstane chvilku zaseknutý. */
    fun swing(): Double {
        val next = hits.firstOrNull { it > t }; val last = hits.lastOrNull { it <= t }
        val up = if (last == null) 1.0 else eo(clamp((t - last - .07) / .22)); if (next == null) return -.5 * up
        return -1.2 * up * (1 - clamp((t - (next - .1)) / .1).pow(2))
    }
    fun jolt() = hits.lastOrNull { it <= t }?.let { clamp(1 - (t - it) / .16) } ?: 0.0
    cust({ g ->
        val k = env(t, .2, E, .3); if (k > 0) {
            val b = eo(clamp((t - split) / .35)); val y = foot + 3 * jolt()
            g.alpha = k * .6; g.blit(I.dark[1], x, foot - 4, w * (1.15 + .3 * b), w * .24); g.alpha = k
            g.at(x, y, 0.0, d < 0) {
                if (b <= 0) g.img(im, -w / 2, -h, w, h) else for (s in listOf(-1, 1)) {
                    g.c.save(); g.c.translate((s * b * w * .11).toFloat(), 0f); g.rot(s * b * .13)
                    g.c.clipPath(if (s < 0) lomL else lomR); g.img(im, -w / 2, -h, w, h)
                    g.c.restore()
                }
                if (b < .3) for ((i, c) in cracks.withIndex()) { val q = eo(clamp((t - hits[i / 3]) / .14)) * (c.size - 1); for (n in 0 until c.size - 1) if (q > n) { val u = min(1.0, q - n); g.alpha = k * .85; g.line(c[n].x, c[n].y, lerp(c[n].x, c[n + 1].x, u), lerp(c[n].y, c[n + 1].y, u), 0x14100C, w * .016) } }
            }
            g.alpha = k
            // krumpáč se točí kolem konce násady; při úderu leží hrot přesně v místě dopadu
            g.at(x + d * sx, y + sy + h * .06, 0.0, d < 0) {
                g.c.save(); g.c.translate((-pw * .94).toFloat(), (ph * .10).toFloat()); g.rot(swing()); g.img(pk, -pw * .05, -ph * .93, pw, ph); g.c.restore()
            }
            g.alpha = 1.0
        }
    }) { dt -> t += dt; l.i = env(t, .2, E, .3) * (.25 + .5 * jolt()); if (t < E) true else { l.dead = true; false } }
    for (q in hits) at(q) {
        val last = q == split; val hx = x + d * sx; val hy = foot + sy
        snd(FxSnd.KAMEN, loud); if (last) snd(FxSnd.TEZKY, .7 * loud); shake = max(shake, (if (last) 7.0 else 4.0) * loud)
        repeat(8) { val a = rnd(-PI * .9, -PI * .1); val v = rnd(140, 420); spark(hx, hy, cos(a) * v, sin(a) * v, pickC(0xFFE6B4, 0xFFFFFF), rnd(.15, .35), 500) }
        repeat(if (last) 20 else 11) { stone(hx + rnd(-10, 10), hy, rnd(-240, 240), rnd(-400, -90), rnd(2.5, w * .035), pickC(0x8C8478, 0x6E675C, 0xB4AA98)) }
        dust(x, if (last) foot - 6 else hy, if (last) 6 else 2, .7)
    }
}

/** Kamenická huť: na bojišti stojí kvádr a krumpáč ho třemi ranami rozštípne. */
internal fun BattleFx.quarry() { dimTo = .4; hewStone(spot3(215.0).x, 220.0, doubleArrayOf(.5, .95, 1.4), 2.1, .85); at(1.85) { dimTo = 0.0 } }

/** Věčný plamen: zlatý plamen bez paliva vyšlehne a kolem něj se roztočí prstence (aury vydrží déle). */
internal fun BattleFx.eternalFlame() {
    val p = spot3(205.0); var t = 0.0; val E = 1.9; dimTo = .55; val l = light(p.x, p.y, 380, 0, 0xFFC850)
    snd(FxSnd.OHEN, .7); at(.5) { snd(FxSnd.KOUZLO, .6) }
    cust({ g ->
        val k = env(t, .3, E, .4); if (k <= 0) return@cust
        g.add {
            g.alpha = .5 * k; g.blit(glow(0xFF9628), p.x, p.y, 260)
            for (q in 0..2) { val z = (150 - q * 35) * (1 + .06 * sin(T * 11 + q)); g.alpha = k * (.85 - q * .15); g.blit(I.swirl[((T * 14).toInt() + q) % 4], p.x, p.y - 20 - q * 22, z * .7, z, T * (3 + q) * (if (q % 2 == 0) 1 else -1)) }
            g.alpha = k; g.blit(glow(0xFFF0B4), p.x, p.y - 10, 70)
            for (j in 0..1) { val b = clamp((t - .4 - j * .25) / .3); g.alpha = .85 * k * b; g.at(p.x, p.y + 10, sy = .3) { g.arc(0, 0, 90.0 + j * 40, -T * (2 + j), -T * (2 + j) + 5.6, 0xFFDC82, 4.0) } }
        }
    }) { dt ->
        t += dt; l.i = .7 * env(t, .3, E, .4)
        if (t < E - .3 && R() < dt * 40) spark(p.x + rnd(-30, 30), p.y + rnd(-20, 20), rnd(-40, 40), rnd(-220, -80), pickC(0xFFDC82, 0xFFB450, 0xFFFFFF), rnd(.5, 1.0), -60)
        if (t > E - .3) dimTo = 0.0
        if (t > E) { l.dead = true; false } else true
    }
}

/**
 * Věčný plamen zahozený: karta vzplane zlatým ohněm, z plamene vylétne jiskra k vlastnímu hradu
 * a nad ním se rozzáří prstenec (získaná náhodná aura).
 */
internal fun BattleFx.eternalEmber() {
    val c = card3(); val s = src(); val (u, v) = s.surf(.4, .6, .55, .8); val (x1, y1) = s.P(u, v)
    var t = 0.0; val E = 1.9; dimTo = .4; val l = light(c.x, c.y, 320, 0, 0xFFB450)
    snd(FxSnd.OHEN, .7)
    cust({ g ->
        val k = env(t, .15, .8, .3); if (k <= 0) return@cust
        g.add {
            g.alpha = .55 * k; g.blit(glow(0xFF8C28), c.x, c.y, 230)
            for (q in 0..1) { val z = (130 - q * 40) * (1 + .08 * sin(T * 13 + q)); g.alpha = k * (.9 - q * .2); g.blit(I.swirl[((T * 16).toInt() + q) % 4], c.x, c.y - 10 - q * 20, z * .7, z, T * (4 + q) * (if (q == 0) 1 else -1)) }
            g.alpha = k; g.blit(glow(0xFFF0B4), c.x, c.y, 60)
        }
    }) { dt ->
        t += dt; l.i = .7 * env(t, .15, .8, .3)
        if (t < .7 && R() < dt * 60) spark(c.x + rnd(-40, 40), c.y + rnd(-50, 40), rnd(-60, 60), rnd(-260, -90), pickC(0xFFDC82, 0xFFB450, 0xFF7828), rnd(.4, .8), -60)
        if (t > E) { l.dead = true; false } else true
    }
    at(.55) {
        snd(FxSnd.KOUZLO, .6)
        wisp(c.x, c.y - 20, x1, y1, .65, 0xFFC850, z = 46.0, bow = -dir * 140.0) {
            snd(FxSnd.ZARE, .5)
            var r = 0.0
            cust({ g -> val k = clamp((.9 - r) / .4); g.add { for (j in 0..1) { g.alpha = .9 * k * clamp((r - j * .15) / .2); g.at(x1, y1, sy = .32) { g.arc(0, 0, 50.0 + j * 30 + r * 40, -T * (3 + j), -T * (3 + j) + 5.4, 0xFFDC82, 4.0 - j) } } } }) { dt -> r += dt; r < .9 }
        }
    }
    at(1.5) { dimTo = 0.0 }
}

/** Oltář světla: z nebe sestoupí sloup světla na vlastní hrad, nad ním se rozsvítí svatozář. */
internal fun BattleFx.altarLight() {
    val s = src(); val x = s.cx; val top = GY - s.s * s.hv; var t = 0.0; val E = 2.0; dimTo = .45; val l = light(x, top, 420, 0, 0xFFF0B4); var hit = false
    snd(FxSnd.ZARE, .8); at(.45) { snd(FxSnd.ZVON, .45) }
    cust({ g ->
        val k = env(t, .35, E, .5); if (k <= 0) return@cust
        g.add {
            g.alpha = .35 * k; g.img(glow(0xFFF5D2), x - s.side * .45, -40.0, s.side * .9, top + 120)
            g.alpha = .55 * k; g.img(glow(0xFFFFFF), x - s.side * .16, -40.0, s.side * .32, top + 100)
            for (j in 0..1) { g.alpha = .9 * k * clamp((t - .3 - j * .2) / .3); g.at(x, top - 60 - j * 30, sy = .28) { g.arc(0, 0, 80.0 + j * 26, 0.0, FX_TAU, 0xFFE6A0, 5.0 - j * 2) } }
        }
    }) { dt ->
        t += dt; l.i = .8 * env(t, .35, E, .5)
        if (t < E - .4 && R() < dt * 36) spark(x + rnd(-s.side * .4, s.side * .4), rnd(0, top), rnd(-10, 10), rnd(60, 160), pickC(0xFFF0B4, 0xFFFFFF), rnd(.5, .9), 0)
        if (!hit && t > .6) { hit = true; onHit(1.0) }
        if (t > E - .4) dimTo = 0.0
        if (t > E) { l.dead = true; false } else true
    }
}

/** Tik Nemrtvé legie: od vlastního hradu vyletí tři zelené duše a zakousnou se do cíle. */
internal fun BattleFx.legionTick() {
    val b = target; val s = src(); val d = dir; snd(FxSnd.TEMNY, .5)
    for (i in 0..2) at(.1 + i * .18) {
        val x0 = s.cx + d * rnd(60, 160); val y0 = GY - rnd(10, 40); val (u, v) = b.surf(.3, .7, .3, .75); val (x1, y1) = b.P(u, v)
        var t = 0.0; val F = .6; val bow = rnd(100, 200); var x = x0; var y = y0
        cust({ g -> g.add { g.alpha = .7; g.blit(glow(0x50FF78), x, y, 64); g.alpha = 1.0; g.blit(glow(0xDCFFE6), x, y, 18) } }) { dt ->
            t += dt; val e = clamp(t / F); x = lerp(x0, x1, e); y = lerp(y0, y1, e) - bow * 4 * e * (1 - e)
            if (R() < dt * 40) smoke(x, y, rnd(-20, 20), rnd(-30, 0), 12, rnd(36, 54), rnd(.4, .7), .5, I.green)
            if (e >= 1) { b.shake = max(b.shake, 5.0); repeat(10) { spark(x1, y1, rnd(-200, 200), rnd(-260, 40), pickC(0x78FF96, 0xC8FFD2), rnd(.3, .6)) }; onHit((i + 1.0) / 3); false } else true
        }
    }
}

/** Tik Kamenické huti: menší kvádr u vlastního hradu, dvě rány krumpáčem. */
internal fun BattleFx.quarryTick() { val s = src(); hewStone(s.cx + dir * s.s * .55, 140.0, doubleArrayOf(.4, .8), 1.4, .6) }

/** Tik Oltáře světla: krátký sloup světla na vlastní hrad. */
internal fun BattleFx.altarTick() {
    val s = src(); val x = s.cx; val top = GY - s.s * s.hv; var t = 0.0; val E = 1.2; snd(FxSnd.ZARE, .45)
    cust({ g -> val k = clamp(t / .25) * clamp((E - t) / .45)
        g.add { g.alpha = .3 * k; g.img(glow(0xFFF5D2), x - s.side * .4, -40.0, s.side * .8, top + 100); g.alpha = .8 * k; g.at(x, top - 50, sy = .28) { g.arc(0, 0, 80.0, 0.0, FX_TAU, 0xFFE6A0, 4.0) } } }) { dt -> t += dt; t < E }
}
