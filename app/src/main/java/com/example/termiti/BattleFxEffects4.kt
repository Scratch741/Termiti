package com.example.termiti

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects4.kt – stavitelské karty. Míří na hrad / hradbu hrajícího; stavba vyroste (životy
// naskočí) až v okamžiku [BattleFx.built]. [RepairKind] oprav v CastleDamage.kt určuje efekt podle
// druhu karty (zedníci = lešení, kouzla = magie, velkolepé stavby = runy).
// ============================================================

private fun BattleFx.ownC(): Bld = if (dir > 0) pc else ec
internal fun BattleFx.ownW(): Bld = (if (dir > 0) pw else ew).let { if (it.ready) it else ownC() }
/** Poloviční šířka a výška stavby. */
private val Bld.hw get() = s * (if (wall) .34 else .25)
private val Bld.ht get() = hv * s
private fun Bld.topY(e: BattleFx) = e.GY - ht

/** Stavba právě vyrostla: životy naskočí a oprava dostane daný vzhled. */
internal fun BattleFx.built(kind: RepairKind?, vararg bs: Bld) {
    for (b in bs) { b.fx?.forced = kind; b.shake = max(b.shake, 5.0) }
    onHeal()
}
internal fun BattleFx.poof(b: Bld, n: Int = 8) { repeat(n) { dust(b.cx + rnd(-b.hw, b.hw) * 1.2, GY - 3, 1, .8) } }
/** Vlna světla, která stavbou projede odspodu nahoru. */
internal fun BattleFx.riseWave(b: Bld, c: Int, D: Double = .7) {
    var t = 0.0
    cust({ g -> val e = clamp(t / D); val y = GY - b.ht * 1.05 * eo(e); val k = sin(e * PI); g.add { g.alpha = .8 * k; g.blit(glow(c), b.cx, y, b.hw * 3.4, 60); g.alpha = .9 * k; g.blit(glow(0xFFFFFF), b.cx, y, b.hw * 2.6, 14); g.alpha = .16 * k; g.img(glow(c), b.cx - b.hw * 1.6, y, b.hw * 3.2, GY - y + 10) } }) { dt ->
        t += dt; if (t < D) { val y = GY - b.ht * 1.05 * eo(t / D); repeat(2) { spark(b.cx + rnd(-b.hw, b.hw), y, rnd(-30, 30), rnd(-70, -10), c, rnd(.4, .8), 0, rnd(1, 2.2)) } }; t < D
    }
}
/** Kruh na zemi kolem paty. */
internal fun BattleFx.ring(b: Bld, c: Int, D: Double, k0: Double = 1.0) { var t = 0.0; cust({ g -> val e = clamp(t / D); val k = sin(min(1.0, e * 1.1) * PI).coerceAtLeast(0.0); g.add { g.at(b.cx, GY - 2, sy = .22) { g.alpha = .9 * k; val r = b.hw * 1.5 * k0 * (.6 + .4 * eo(e)); g.arc(0, 0, r, 0.0, FX_TAU, c, 4.0); g.arc(0, 0, r * .82, T, T + 5.0, c, 2.0); for (i in 0 until 14) g.at(0.0, 0.0, T * .8 + i / 14.0 * FX_TAU) { g.rect(r * .86, -2, r * .1, 4, c) } } } }, back = true) { dt -> t += dt; t < D } }

/** Jeden předmět padající shora na místo, kde zůstane do [until] a rozplyne se. */
private fun BattleFx.fallBlock(im: Spr, x: Double, y: Double, w: Double, F: Double, until: Double, rot: Double = 0.0, vol: Double = .6, hit: () -> Unit = {}) {
    var t = 0.0; val h = w * im.h / im.w; var done = false; val r0 = rnd(-.6, .6)
    cust({ g -> val e = clamp(t / F); val q = e * e; val k = clamp((until + .25 - t) / .25); val sq = if (done) 1 - .1 * sin(clamp((t - F) / .16) * PI) else 1.0
        if (e > .4) { g.alpha = .4 * e * k; g.oval(x, GY + 4, w * .6, w * .12, 0) }
        g.alpha = k * clamp(t * 12); g.at(x, lerp(y - 420, y, q), rot + r0 * (1 - q), sy = sq) { g.img(im, -w / 2, -h / 2, w, h) } }) { dt ->
        t += dt; if (!done && t >= F) { done = true; snd(FxSnd.KAMEN, vol); shake = max(shake, 2 + w * .05); repeat(3) { smoke(x + rnd(-w, w) * .5, y + h * .45, rnd(-90, 90), rnd(-30, 0), w * .4, w * 1.3, rnd(.6, 1.0), .5, I.dustS) }; repeat(4) { stone(x + rnd(-w, w) * .4, y + h * .4, rnd(-150, 150), rnd(-190, -20), rnd(2, 5)) }; hit() }
        t < until + .25
    }
}

/** Kvádry padají jeden po druhém na hromadu, poslední dosedne a zeď stojí. */
internal fun BattleFx.blocks(wall: Boolean, n: Int, big: Double = 1.0) {
    val b = if (wall) ownW() else ownC(); val per = if (wall) 2 else 3; val w = b.hw * 2 / per * .98 * big; val h = w * I.kvadr.h / I.kvadr.w * .8; val gap = min(.15, .75 / n); val F = .3; val end = n * gap + F
    for (i in 0 until n) at(i * gap) { val row = i / per; val cnt = min(per, n - row * per); fallBlock(I.kvadr, b.cx + (i % per - (cnt - 1) / 2.0) * w * .96 + (if (row % 2 == 1) w * .12 else 0.0), GY - h * .5 - row * h * .86, w, F, end - i * gap + .12, vol = .4 + .2 * big) }
    at(end) { shake = max(shake, 5 + 3 * big); snd(FxSnd.TEZKY, .5 * big.coerceAtMost(1.4)); poof(b, 10); built(RepairKind.SCAFFOLD, b) }
}
/** Mohutné zdi: ze země se na tři záběry vytlačí stěna z kvádrů, splyne se stavbou a přejede ji vlna. */
internal fun BattleFx.monolith(wall: Boolean) {
    val b = if (wall) ownW() else ownC(); val im = I.kvadr; val cols = 3; val rows = 3; val n = 3
    val w = b.hw * 2.5 / cols; val h = w * im.h / im.w * .85; val step = h * .8; val zh = step * (rows - 1) + h; val low = GY + 8
    val gap = .3; val F = .22; val end = (n - 1) * gap + F; val E = end + .75; var t = 0.0; var hit = 0; dimTo = .3
    fun up(): Double { val i = min(n - 1, (t / gap).toInt()); return (i + eo(clamp((t - i * gap) / F))) / n }
    cust({ g ->
        val top = low - zh * up(); val k = clamp((E - t) / .5)
        g.alpha = .45 * k; g.oval(b.cx, GY + 5, w * cols * .56, w * .2, 0)
        for (r in rows - 1 downTo 0) {
            val y = top + r * step; val v = clamp((low - y) / h); if (v <= .02) continue
            val off = if (r % 2 == 1) w * .22 else -w * .1   // kvádry ve vazbě
            for (c in 0 until cols) { g.alpha = k; g.part(im, 0.0, 0.0, 1.0, v, b.cx + (c - cols / 2.0) * w * .95 + off, y, w, h * v) }
        }
    }) { dt ->
        t += dt; val i = min(n - 1, (t / gap).toInt()); val moving = t < end && t - i * gap < F; val ww = w * cols * .5
        if (moving) {
            shake = max(shake, 3.0)
            if (R() < dt * 70) stone(b.cx + rnd(-ww, ww), GY, rnd(-110, 110), rnd(-300, -90), rnd(2.5, 7))
            if (R() < dt * 34) dust(b.cx + rnd(-ww, ww) * 1.1, GY - 2, 1, .8)
        }
        if (hit < n && t >= hit * gap + F * .7) {   // každý záběr dosedne
            hit++; val last = hit == n; snd(FxSnd.KAMEN, .6 + .12 * hit); snd(FxSnd.TEZKY, if (last) 1.0 else .5)
            shake = max(shake, if (last) 14.0 else 7.0); b.shake = max(b.shake, 4.0 + hit)
            for (s in listOf(-1, 1)) { smoke(b.cx + s * ww, GY - 10, s * rnd(60, 140), rnd(-40, -5), 30, rnd(90, 140), rnd(.7, 1.1), .55, I.dustS); repeat(4) { stone(b.cx + s * ww, GY - 8, s * rnd(40, 220), rnd(-260, -40), rnd(3, 7)) } }
            if (last) { stop = max(stop, .04); poof(b, 12); dimTo = 0.0 }
        }
        t < E
    }
    at(end + .08) { built(RepairKind.RUNES, b); riseWave(b, 0xFFD2A0) }
}
/** Palisáda: naostřené kůly vyrážejí ze země v řadě. */
internal fun BattleFx.stakes(n: Int, wall: Boolean = true) {
    val b = if (wall) ownW() else ownC(); val im = I.kul; val gap = .075; val end = n * gap + .3; val sp = b.hw * 2.5 / n
    for (i in 0 until n) at(i * gap) {
        var t = 0.0; val x = b.cx + (i - (n - 1) / 2.0) * sp; val zh = b.ht * rnd(.62, .78); val w = zh * im.w / im.h; val tilt = (i - (n - 1) / 2.0) * .05; val stay = end - i * gap + .3
        snd(FxSnd.DREVO, .7); dust(x, GY - 2, 2, .5); repeat(4) { stone(x, GY, rnd(-110, 110), rnd(-260, -80), rnd(2, 5), 0x6A5038) }
        cust({ g -> val e = clamp(t / .16); val o = if (e < 1) eo(e) * 1.08 else 1 + .08 * (1 - clamp((t - .16) / .12)); val k = clamp((stay + .25 - t) / .25); val vis = zh * o; g.alpha = k; g.at(x, GY + 4, tilt) { val f = clamp(vis / zh); g.part(im, 0.0, 0.0, 1.0, f.coerceAtLeast(.02), -w / 2, -zh * min(1.0, o), w, zh * f) } }) { dt -> t += dt; t < stay + .25 }
    }
    at(end) { snd(FxSnd.TEZKY, .5); shake = max(shake, 5.0); poof(b, 6); built(RepairKind.SCAFFOLD, b) }
}
/** Zedníci: palička klepe do zdiva, od každé rány jiskry a úlomky. [both] = půlka ran do hradby, půlka do hradu. */
internal fun BattleFx.mason(wall: Boolean, hits: Int, both: Boolean = false) {
    val b = if (wall) ownW() else ownC(); val im = I.palicka; val zh = if (wall) 74.0 else 92.0; val w = zh * im.w / im.h; val gap = .27; var n = 0; var t = 0.0; val d = dir; val bs = List(hits) { i -> if (!both) b else if (i < hits / 2) ownW() else ownC() }; val pts = bs.map { it.spot(.32, .68, .3, .85) }; val E = hits * gap + .25
    cust({ g -> val k = clamp(t * 8) * clamp((E + .15 - t) / .2); val i = min(hits - 1, (t / gap).toInt()); val q = (t - i * gap) / gap; val p = pts[i]; val prev = pts[max(0, i - 1)]; val mv = eo(clamp(q / .45)); val rot = if (q < .62) lerp(.1, -1.1, eo(clamp(q / .5))) else lerp(-1.1, .25, clamp((q - .62) / .2).pow(2))
        val x = lerp(prev.x, p.x, mv); val y = lerp(prev.y, p.y, mv); g.alpha = k; g.at(x + d * zh * .62, y + zh * .5, 0.0, d > 0) { g.rot(rot); g.img(im, -w * .5, -zh, w, zh) } }) { dt ->
        t += dt; if (n < hits && t >= n * gap + gap * .82) { val p = pts[n]; val hb = bs[n]; n++; snd(FxSnd.ZEDNIK, .9); hb.shake = max(hb.shake, 4.0); spr(glow(0xFFE6B4), p.x, p.y, 16, 70, .14, add = true, rot = 0.0, layer = 2, ease = 1, key = true); repeat(12) { val a = rnd(0, FX_TAU); spark(p.x, p.y, cos(a) * rnd(60, 260), sin(a) * rnd(60, 220), 0xFFC878, rnd(.25, .5), 420) }; repeat(4) { stone(p.x, p.y, rnd(-120, 120), rnd(-160, 0), rnd(2, 4.5)) }; if (n == hits) { if (both) built(RepairKind.SCAFFOLD, ownC(), ownW()) else built(RepairKind.SCAFFOLD, b) } }
        t < E + .15
    }
}
/** Zemní val: země se vzdouvá, hlína a kameny létají a val vyroste. */
internal fun BattleFx.earthwork(wall: Boolean = true) {
    val b = if (wall) ownW() else ownC(); var t = 0.0; val E = 1.5; val w = b.hw * 2.1; var done = false; snd(FxSnd.TEZKY, .5)
    // Hromada = posun, velikost, zpoždění, zrcadlení; vzadu nejvyšší, vpředu nižší
    class Heap(val u: Double, val k: Double, val at: Double, val flip: Boolean)
    val heaps = listOf(Heap(0.0, 1.0, .06, false), Heap(-.5, .74, .0, true), Heap(.5, .7, .12, false), Heap(-.24, .52, .2, false), Heap(.27, .48, .26, true))
    fun G.rise(im: Spr, x: Double, wd: Double, hh: Double, q: Double, flip: Boolean) {
        if (q > .02) at(x, GY + 12, 0.0, flip) { part(im, 0.0, 0.0, 1.0, q, -wd / 2, -hh * q, wd, hh * q) }   // vysouvá se ze země
    }
    cust({ g ->
        g.alpha = clamp((E - t) / .45)
        for (h in heaps) { val hh = b.ht * .5 * h.k; g.rise(I.hromada, b.cx + h.u * w, max(w * .95 * h.k, hh * 2.2), hh, eo(clamp((t - h.at) / .5)), h.flip) }
        g.rise(I.val1, b.cx, w * 1.75, b.ht * .2, eo(clamp((t - .3) / .45)), false)
    }) { dt ->
        t += dt; if (t < .85) { shake = max(shake, 3.0); b.shake = max(b.shake, 2.0); if (R() < dt * 60) stone(b.cx + rnd(-w, w) * .7, GY, rnd(-90, 90), rnd(-380, -140), rnd(3, 8), pickC(0x6A5038, 0x57422C, 0x8A8478)); if (R() < dt * 26) dust(b.cx + rnd(-w, w) * .7, GY - 2, 1, .8) }
        if (t > .9 && !done) { done = true; shake = max(shake, 8.0); snd(FxSnd.ZEDNIK, .8); poof(b, 10); built(RepairKind.SCAFFOLD, b) }
        t < E
    }
}
/** Hradní příkop: kolem hradeb se rozlije voda a vystříkne. */
internal fun BattleFx.moat() {
    val b = ownW(); var t = 0.0; val E = 1.6; val r = b.hw * 2.2; var done = false; snd(FxSnd.VODA, .7)
    fun ring(from: Double, to: Double) = FloatArray(25 * 3 * 2).also { v -> var i = 0; for (y in 0..2) for (x in 0..24) { val an = from + (to - from) * x / 24.0; val q = r * (if (to > from) 1.32 - .3 * y else .72 + .3 * y); v[i++] = (cos(an) * q).toFloat(); v[i++] = (sin(an) * q).toFloat() } }
    val far = ring(PI, 2 * PI); val near = ring(PI + .02, -.02)
    fun water(g: G, from: Double, to: Double) { val k = eo(clamp(t / .6)); val a = clamp((E - t) / .5); g.at(b.cx, GY + 2, sy = .26) { 
        // Voda se rozlévá zleva doprava: malovaný pruh příkopu ohnutý do půlkruhu
        g.c.save(); g.c.clipRect((-r * 2).toFloat(), (-r * 2).toFloat(), (-cos(PI * k) * r * 1.35).toFloat(), (r * 2).toFloat()); g.alpha = a; g.mesh(I.prikop, 24, 2, if (to > from) far else near); g.c.restore()
        g.add { for (i in 0 until 16) { val an = from + (to - from) * k * ((i / 16.0 + T * .18) % 1.0); g.alpha = .13 * a; g.blit(glow(0x5AB4E6), cos(an) * r, sin(an) * r, 62, 40) }; g.alpha = .16 * a; g.arc(0, 0, r * 1.05, from, from + (to - from) * k, 0x9BDCFF, 2.0); g.arc(0, 0, r * .93, from, from + (to - from) * k, 0x6EBEE6, 1.6) } } }
    cust({ g -> water(g, PI, 2 * PI) }, back = true) { t < E }
    cust({ g -> water(g, PI, 0.0) }) { dt ->
        t += dt; if (t < .7 && R() < dt * 70) { val an = PI - PI * clamp(t / .6); val x = b.cx + cos(an) * r; spark(x, GY + 2 + sin(an) * r * .26, rnd(-70, 70), rnd(-260, -80), pickC(0x8CD2FF, 0xD2F0FF), rnd(.4, .8), 640, rnd(1.4, 3)) }
        if (t > .65 && !done) { done = true; snd(FxSnd.VODA, 1.0); repeat(40) { val an = rnd(0, FX_TAU); spark(b.cx + cos(an) * r, GY + sin(an) * r * .26, rnd(-60, 60), rnd(-380, -140), pickC(0x8CD2FF, 0xD2F0FF), rnd(.5, 1), 680, rnd(1.4, 3)) }; built(RepairKind.SCAFFOLD, b) }
        t < E
    }
}
/** Jeřáb spustí na laně kvádr na místo. */
internal fun BattleFx.crane(vararg bs: Bld) {
    val b = bs.first(); val d = dir; val im = I.jerab; val zh = max(b.ht * .8, 130.0); val w = zh * im.w / im.h; val x = b.cx + d * (w * .46); var t = 0.0; val E = 1.75; val F = .95; val top = GY - zh * .84; val bw = b.hw * .62; val bh = bw * I.kvadr.h / I.kvadr.w; val rest = GY - b.ht * .24; var done = false
    cust({ g -> val k = clamp(t / .25) * clamp((E - t) / .3); val e = clamp((t - .2) / (F - .2)); val y = lerp(top + bh * 1.1, rest, e * e * (3 - 2 * e)); val sw = sin(t * 5) * .05 * (1 - e); g.alpha = k; g.at(x, GY + 6, 0.0, d > 0) { g.img(im, -w / 2, -zh, w, zh) }
        val hx = b.cx + sin(sw) * (y - top); if (t < F + .1) { g.alpha = k; g.line(b.cx, top, hx, y - bh / 2, 0x2A2018, 3.0); g.line(hx, y - bh * .9, hx - bw * .4, y - bh * .4, 0x2A2018, 2.0); g.line(hx, y - bh * .9, hx + bw * .4, y - bh * .4, 0x2A2018, 2.0); g.at(hx, y, sw) { g.img(I.kvadr, -bw / 2, -bh / 2, bw, bh) } } }) { dt ->
        t += dt; if (t < .7) snd(FxSnd.JERAB, .8)
        if (t >= F && !done) { done = true; shake = max(shake, 6.0); snd(FxSnd.ZEDNIK, .9); snd(FxSnd.TEZKY, .4); repeat(10) { smoke(b.cx + rnd(-bw, bw) * .5, rest + bh * .4, rnd(-110, 110), rnd(-40, 10), 26, 90, rnd(.7, 1.1), .55, I.dustS) }; built(RepairKind.SCAFFOLD, *bs) }
        t < E
    }
}
internal fun BattleFx.craneBoth() = crane(ownC(), ownW())

/** Cihly vylétnou z karty a jedna po druhé zaklapnou do zdi. */
internal fun BattleFx.bricks(wall: Boolean, n: Int) {
    val b = if (wall) ownW() else ownC(); val c = slot ?: V(W / 2, GY - 190); val gap = min(.09, .7 / n); val F = .4; var left = n; val z = if (wall) 30.0 else 36.0; val zh = z * I.cihla.h / I.cihla.w
    for (i in 0 until n) at(i * gap) {
        var t = 0.0; val v = i / n.toDouble(); val p = V(b.cx + rnd(-.7, .7) * b.hw, GY - b.ht * (.08 + .75 * v)); val bow = -rnd(40, 130); val r0 = rnd(0, 6); if (i % 2 == 0) snd(FxSnd.SVIST, .2)
        cust({ g -> val e = clamp(t / F); val q = e * e * (3 - 2 * e); g.alpha = 1.0; g.at(lerp(c.x, p.x, q), lerp(c.y, p.y, q) + sin(q * PI) * bow, r0 * (1 - q)) { g.img(I.cihla, -z / 2, -zh / 2, z, zh) } }) { dt ->
            t += dt; if (t < F) true else { left--; snd(FxSnd.ZEDNIK, .35); b.shake = max(b.shake, 2.5); repeat(2) { smoke(p.x, p.y, rnd(-50, 50), rnd(-30, 10), 12, 44, .6, .5, I.dustS) }; repeat(4) { spark(p.x, p.y, rnd(-120, 120), rnd(-120, 40), 0xE6C8A0, .3, 400, 1.2) }; if (left == 0) { snd(FxSnd.KOV, .5); built(RepairKind.SCAFFOLD, b) }; false }
        }
    }
}
/** Strážní věž: mezi hradem a hradbou se vrstvu po vrstvě vyzdí ze země a nahoře se rozhoří oheň. */
internal fun BattleFx.watch() {
    val b = ownW(); val c = ownC(); val im = I.vezicka; val zh = if (b.wall) b.ht * 1.25 else b.ht * .6; val w = zh * im.w / im.h; val n = 6; val gap = .15; val F = n * gap + .1; val E = F + 1.15; val low = GY + 4
    val cx = if (b.wall) (c.cx + dir * c.hw + b.cx - dir * b.hw) / 2 else c.cx + dir * (c.hw + w * .5); var t = 0.0; var done = false; var laid = 0; val l = light(cx, low - zh * .8, 260, 0, 0xFFAA50)
    cust({ g ->
        val k = clamp((E - t) / .45); val m = min(n, (t / gap).toInt()); val f = clamp((t - F) / .25); val v = m / n.toDouble()
        g.alpha = k; if (m > 0) g.part(im, 0.0, 1 - v, 1.0, 1.0, cx - w / 2, low - zh * v, w, zh * v)
        // právě kladená vrstva dosedá shora na hotové zdivo
        if (m < n) { val q = clamp((t - m * gap) / gap); val z = (1 - q * q) * 16; g.alpha = k * clamp(q * 3); g.part(im, 0.0, 1 - (m + 1.0) / n, 1.0, 1 - v, cx - w / 2, low - zh * (m + 1) / n - z, w, zh / n) }
        g.add { g.alpha = .8 * f * k * (.8 + .2 * sin(T * 21)); g.blit(glow(0xFFA03C), cx, low - zh * .84, 110); g.alpha = f * k; g.blit(glow(0xFFEBB4), cx, low - zh * .84, 34) }
    }) { dt ->
        t += dt; l.i = clamp((t - F) / .2) * clamp((E - t) / .4) * .7
        if (laid < n && t >= (laid + 1) * gap) {
            laid++; val y = low - zh * laid / n; snd(FxSnd.ZEDNIK, .7)
            repeat(5) { spark(cx + rnd(-w, w) * .4, y, rnd(-120, 120), rnd(-150, -20), 0xFFC878, rnd(.2, .45), 420) }; repeat(3) { stone(cx + rnd(-w, w) * .45, y, rnd(-90, 90), rnd(-110, 0), rnd(2, 4)) }; smoke(cx + rnd(-w, w) * .4, y, rnd(-50, 50), rnd(-24, 0), 16, 60, rnd(.5, .9), .5, I.dustS)
        }
        if (!done && t >= F) { done = true; snd(FxSnd.OHEN, .5); built(RepairKind.SCAFFOLD, b) }
        if (t > F && t < E - .4 && R() < dt * 24) spark(cx + rnd(-8, 8), low - zh * .86, rnd(-20, 20), rnd(-120, -50), 0xFFB45A, rnd(.4, .8), 0, rnd(1, 2))
        if (t < E) true else { l.dead = true; false }
    }
}
/** Štít s erbem dopadne před stavbu, zazní kov a přejede ji zlatá vlna. */
internal fun BattleFx.aegis(both: Boolean, c: Int = 0xFFD278) {
    val bc = ownC(); val bw = ownW(); val cx = if (both) (bc.cx + bw.cx) / 2 else bc.cx; val im = I.stit; val zh = bc.ht * .72; val w = zh * im.w / im.h; val cy = GY - zh * .52; var t = 0.0; val F = .34; val E = 1.5; var done = false; dimTo = .35
    cust({ g -> val e = clamp(t / F); val k = clamp(t * 6) * clamp((E - t) / .4); val s = lerp(2.3, 1.0, e.pow(2.2)); val f = clamp((t - F) / .5); g.add { g.alpha = .5 * k * f; g.blit(glow(c), cx, cy, w * 2.4, zh * 1.9) }; g.alpha = k * lerp(.2, 1.0, e); g.at(cx, cy, 0.0, sx = s, sy = s) { g.img(im, -w / 2, -zh / 2, w, zh) }
        if (t > F) g.add { val sh = clamp((t - F) / .55); g.alpha = .8 * sin(sh * PI); g.at(cx, cy, .5) { g.img(glow(0xFFFFFF), -w * .9 + sh * w * 1.4, -zh * .5, 34, zh) }; val r = clamp((t - F) / .6); g.alpha = (1 - r) * .9; g.arc(cx, cy, w * (.5 + 1.1 * r), 0.0, FX_TAU, c, 5 * (1 - r) + 1) } }) { dt ->
        t += dt; if (!done && t >= F) { done = true; stop = .05; shake = max(shake, 11.0); flash = max(flash, .07); flashC = 0xFFE6B4; snd(FxSnd.KOV, .9); snd(FxSnd.TEZKY, .8); repeat(34) { val a = rnd(0, FX_TAU); val v = rnd(120, 460); spark(cx + cos(a) * w * .45, cy + sin(a) * zh * .45, cos(a) * v, sin(a) * v, pickC(c, 0xFFF0D2), rnd(.3, .7), 300) }; poof(bc, 6); if (both) poof(bw, 4) }
        if (t > E - .5) dimTo = 0.0; t < E
    }
    at(F + .22) { if (both) { built(RepairKind.RUNES, bc, bw); riseWave(bw, c) } else built(RepairKind.RUNES, bc); riseWave(bc, c) }
}
/** Chrám: zvon odbíjí v paprsku světla shůry. [ring] = údery pouští efekt; u karty se dvěma údery ve vlastním zvuku (chram.wav) ne. */
internal fun BattleFx.temple(ring: Boolean = true) {
    val b = ownC(); val im = I.zvon; val zh = 110.0; val w = zh * im.w / im.h; val y = max(60.0, b.topY(this) - 50); var t = 0.0; val E = if (ring) 2.8 else 2.9; dimTo = .5; val l = light(b.cx, y, 520, 0, 0xFFE6A0); val toll = if (ring) doubleArrayOf(.35, 1.55) else doubleArrayOf(.35, 1.82); val last = if (ring) 2 else 1; var n = 0
    cust({ g -> val k = eo(clamp(t / .5)) * clamp((E - t) / .5); g.add { for (i in 0..4) { val o = (i - 2) * 34.0 + sin(T * .7 + i) * 10; g.alpha = .13 * k; g.at(b.cx + o * .3, -20.0, -o * .0012) { g.img(glow(0xFFE6A0), -60 - abs(o) * .3, -260, 120 + abs(o) * .6, GY + 420) } }; g.alpha = .5 * k; g.blit(glow(0xFFF5D2), b.cx, GY - 10, b.hw * 3.4, 70) } }, back = true) { t < E }
    cust({ g -> val k = eo(clamp(t / .4)) * clamp((E - t) / .5); val a = .34 * sin((t - .35) * FX_TAU / (if (ring) 2.4 else 1.47)) * clamp(t * 2); g.add { g.alpha = .6 * k; g.blit(glow(0xFFDC96), b.cx, y, 220) }; g.alpha = k; g.at(b.cx, y - zh * .5, a) { g.img(im, -w / 2, 0, w, zh) }
        g.add { for (q in toll) { val r = (t - q) / .8; if (r > 0 && r < 1) { g.alpha = (1 - r) * .8 * k; g.arc(b.cx, y + 10, 50 + 210 * r, 0.0, FX_TAU, 0xFFE6B4, 3 * (1 - r) + 1) } } } }) { dt ->
        t += dt; l.i = clamp(t / .5) * clamp((E - t) / .5) * .9; while (n < 2 && t >= toll[n]) { n++; if (ring) snd(FxSnd.ZVON, 1.0); if (n == last) snd(FxSnd.ZARE, .8); if (n == last) { built(RepairKind.MAGIC, b); riseWave(b, 0xFFE6A0, .9) } }
        if (R() < dt * 40) spark(b.cx + rnd(-b.hw, b.hw) * 1.4, rnd(40, GY), rnd(-6, 6), rnd(20, 70), 0xFFF0C8, rnd(.6, 1.2), 0, rnd(1, 2.2)); if (t > E - .6) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}
/** Koruna sestoupí nad hrad, rozzáří se a snese se zlatý déšť. */
internal fun BattleFx.crown(big: Boolean) {
    val b = ownC(); val im = I.koruna; val w = if (big) 190.0 else 150.0; val h = w * im.h / im.w; val y1 = max(h * .6, b.topY(this) - h * .35); var t = 0.0; val F = .75; val E = if (big) 2.4 else 2.0; dimTo = if (big) .55 else .4; var done = false; val l = light(b.cx, y1, 520, 0, 0xFFC850)
    cust({ g -> val e = eo(clamp(t / F)); val k = clamp(t * 4) * clamp((E - t) / .45); val y = lerp(y1 - 160, y1, e) + sin(t * 2.4) * 4; val f = clamp((t - F) / .3); g.add { for (i in 0 until 12) { val a = i / 12.0 * FX_TAU + T * .35; val len = (150 + 60 * sin(i * 1.9)) * f * (if (big) 1.35 else 1.0); g.alpha = .22 * k * f; g.at(b.cx, y, a) { g.img(glow(0xFFDC78), 30, -10, len, 20) } }; g.alpha = .6 * k; g.blit(glow(0xFFC850), b.cx, y, w * 1.8) }; g.alpha = k; g.img(im, b.cx - w / 2, y - h / 2, w, h); g.add { val s = clamp((t - F) / .6); g.alpha = .7 * sin(s * PI) * k; g.img(glow(0xFFFFFF), b.cx - w * .6 + s * w, y - h * .6, 26, h * 1.2) } }) { dt ->
        t += dt; l.i = clamp(t / F) * clamp((E - t) / .5); if (!done && t >= F) { done = true; snd(FxSnd.ZARE, 1.0); snd(FxSnd.ZISK, .7); flash = max(flash, .08); flashC = 0xFFE6A0; built(RepairKind.RUNES, b); riseWave(b, 0xFFD25A, .9); ring(b, 0xFFD278, 1.1) }
        if (t > F - .1 && t < E - .4) repeat(if (big) 3 else 2) { spark(b.cx + rnd(-1.5, 1.5) * b.hw, y1 + rnd(-10, 30), rnd(-30, 30), rnd(20, 120), pickC(0xFFD25A, 0xFFF0B4, 0xFFB43C), rnd(.7, 1.4), 240, rnd(1.4, 3)) }
        if (t > E - .6) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}
/** Základní kámen: kvádr s runou dosedne k patě a od něj se po zdech rozběhnou žhavé spáry. */
internal fun BattleFx.cornerstone(both: Boolean) {
    val b = ownC(); val w2 = ownW(); val im = I.zaklad; val w = b.hw * 1.15; val h = w * im.h / im.w; val x = if (both) (b.cx + w2.cx) / 2 else b.cx; dimTo = .3
    fallBlock(im, x, GY - h * .42, w, .42, 1.4, vol = .9) { stop = .05; shake = max(shake, 12.0); snd(FxSnd.TEZKY, .8); ring(b, 0xFF8C3C, 1.0, if (both) 1.5 else 1.0); poof(b, 8); spr(glow(0xFFB464), x, GY - h * .4, 40, 260, .3, add = true, rot = 0.0, ease = 1, key = true) }
    at(.5) { for (q in if (both) listOf(b, w2) else listOf(b)) repeat(if (q.wall) 3 else 5) { i ->
        val pts = ArrayList<V>(); var px = q.cx + (i - (if (q.wall) 1 else 2)) * q.hw * .42; var py = GY - 4; pts.add(V(px, py)); repeat(7) { px += rnd(-14, 14); py -= q.ht * rnd(.07, .12); pts.add(V(px, py)) }; var t = 0.0; val dl = i * .06
        cust({ g -> val f = eo(clamp((t - dl) / .5)) * (pts.size - 1); val k = clamp((1.2 - t) / .4); g.add { for (s in 0 until pts.size - 1) if (f > s) { val u = min(1.0, f - s); val a0 = pts[s]; val z = pts[s + 1]; val x1 = lerp(a0.x, z.x, u); val y1 = lerp(a0.y, z.y, u); g.alpha = .35 * k; g.line(a0.x, a0.y, x1, y1, 0xFF7828, 9.0); g.alpha = .95 * k; g.line(a0.x, a0.y, x1, y1, 0xFFDCAA, 2.2) } } }) { dt -> t += dt; t < 1.2 }
    } }
    at(.95) { dimTo = 0.0; if (both) built(RepairKind.RUNES, b, w2) else built(RepairKind.RUNES, b) }
}
/** Zásoby: bedny přiletí z karty a naskládají se k patě. */
internal fun BattleFx.crates(wall: Boolean, n: Int) {
    val b = if (wall) ownW() else ownC(); val c = slot ?: V(W / 2, GY - 190); val z = if (wall) 46.0 else 58.0; val gap = .12; val F = .5; val end = n * gap + F
    for (i in 0 until n) at(i * gap) {
        var t = 0.0; val row = if (i < (n + 1) / 2) 0 else 1; val k0 = if (row == 0) i else i - (n + 1) / 2; val cnt = if (row == 0) (n + 1) / 2 else n / 2; val x1 = b.cx + (k0 - (cnt - 1) / 2.0) * z * 1.04; val y1 = GY - z * .45 - row * z * .86; val stay = end - i * gap + .25; var hit = false; val r0 = rnd(-5, 5); snd(FxSnd.SVIST, .25)
        cust({ g -> val e = clamp(t / F); val q = e * e * (3 - 2 * e); g.alpha = clamp((stay + .25 - t) / .25); g.at(lerp(c.x, x1, q), lerp(c.y, y1, q) - sin(q * PI) * 110, r0 * (1 - q)) { g.img(I.bedna, -z / 2, -z / 2, z, z) } }) { dt -> t += dt; if (!hit && t >= F) { hit = true; snd(FxSnd.DREVO, .5); dust(x1, y1 + z * .4, 2, .5); shake = max(shake, 2.5) }; t < stay + .25 }
    }
    at(end) { snd(FxSnd.KOV, .4); poof(b, 5); built(RepairKind.SCAFFOLD, b) }
}
/** Obranná aliance: modrý štít s věží a červený se lvem (jako na artu) se srazí mezi hradem a hradbou a spojí se v jeden. */
internal fun BattleFx.alliance() {
    val bc = ownC(); val bw = ownW(); val cx = (bc.cx + bw.cx) / 2; val zh = bc.ht * .5; val w = zh * I.stitVez.w / I.stitVez.h; val cy = GY - zh * .6; var t = 0.0; val F = .5; val E = 1.6; var done = false; dimTo = .35
    cust({ g -> val e = clamp(t / F).pow(2.4); val k = clamp(t * 6) * clamp((E - t) / .4); for (s in listOf(-1, 1)) { val o = s * lerp(230.0, w * .3, e); g.add { g.alpha = .4 * k; g.blit(glow(if (s < 0) 0x64B4FF else 0xFFD278), cx + o, cy, w * 1.8) }; g.alpha = k; g.at(cx + o, cy, s * lerp(.5, .16, e)) { g.img(if (s < 0) I.stitVez else I.stitLev, -w / 2, -zh / 2, w, zh) } }
        if (t > F) g.add { val r = clamp((t - F) / .7); g.alpha = (1 - r) * .9; g.at(cx, cy, sy = .8) { g.arc(0, 0, 60 + 220 * r, 0.0, FX_TAU, 0xFFE6B4, 5 * (1 - r) + 1) } } }) { dt ->
        t += dt; if (!done && t >= F) { done = true; stop = .05; shake = max(shake, 10.0); snd(FxSnd.KOV, 1.0); snd(FxSnd.TEZKY, .5); repeat(30) { val a = rnd(0, FX_TAU); val v = rnd(100, 420); spark(cx, cy, cos(a) * v, sin(a) * v, pickC(0xFFE6B4, 0x8CC8FF), rnd(.3, .7), 300) } }
        if (t > E - .5) dimTo = 0.0; t < E
    }
    at(F + .2) { snd(FxSnd.ZARE, .6); built(RepairKind.RUNES, bc, bw); riseWave(bc, 0xFFD278); riseWave(bw, 0x8CC8FF) }
}
/** Plány: svitek a pak lešení na stavbě. */
internal fun BattleFx.plans(vararg bs: Bld) {
    blueprint()
    at(1.05) { snd(FxSnd.LIST, .5); built(RepairKind.SCAFFOLD, *bs); bs.forEach { poof(it, 5) } }
}
internal fun BattleFx.plansWall() = plans(ownW())
/** Jen svitek vedle karty; hrad povyroste výchozí opravou. */
internal fun BattleFx.plansOnly() { blueprint(); at(1.05) { built(null, ownC()) } }
internal fun BattleFx.plansBoth() = plans(ownC(), ownW())

/** Poplach: zvon zuřivě zvoní a za ním vyrážejí kůly. */
internal fun BattleFx.alarm() {
    val b = ownW(); val im = I.zvon; val zh = 84.0; val w = zh * im.w / im.h; val y = max(60.0, b.topY(this) - 70); var t = 0.0; val E = 1.3; var n = 0
    cust({ g -> val k = clamp(t * 6) * clamp((E - t) / .3); g.alpha = k; g.at(b.cx, y - zh * .5, .5 * sin(t * 17)) { g.img(im, -w / 2, 0, w, zh) }; g.add { for (i in 0..2) { val r = (t * 2.2 - i * .33) % 1.0; if (r > 0) { g.alpha = (1 - r) * .6 * k; g.arc(b.cx, y, 40 + 110 * r, 0.0, FX_TAU, 0xFF6446, 2.4) } } } }) { dt -> t += dt; if (t > n * .6 && n < 2) { n++; snd(FxSnd.ZVON, .35) }; t < E }
    at(.25) { stakes(7) }
}

// ── Chaos ────────────────────────────────────────────────────────────────────

/** Chaotický štít: kolem hradeb se uzavře šestiúhelníková bublina chaosu. */
internal fun BattleFx.chaosWard() {
    val b = ownW(); var t = 0.0; val E = 1.8; val r = b.ht * .85; val cy = GY - b.ht * .48; dimTo = .4; var done = false; val l = light(b.cx, cy, 380, 0, 0xFF7828)
    val cells = ArrayList<V>(); for (a in -4..4) for (q in -4..4) { val x = (a + q / 2.0) * r * .34; val y = q * r * .295; if (x * x + y * y < r * r * .96) cells.add(V(x, y)) }
    val hex = android.graphics.Path().apply { for (i in 0..5) { val an = i / 6.0 * FX_TAU + PI / 6; val x = (cos(an) * r * .19).toFloat(); val y = (sin(an) * r * .19).toFloat(); if (i == 0) moveTo(x, y) else lineTo(x, y) }; close() }
    cust({ g -> val k = clamp((E - t) / .45); g.add { g.alpha = .34 * k * clamp(t * 2); g.blit(glow(0xFF7828), b.cx, cy, r * 2.6); for (c in cells) { val dd = kotlin.math.hypot(c.x, c.y) / r; val f = clamp((t - .05 - (1 - dd) * .45) / .18); if (f > 0) { val bulge = kotlin.math.sqrt((1 - dd * dd).coerceAtLeast(.05)); g.at(b.cx + c.x, cy + c.y, sx = (.5 + .5 * bulge) * f, sy = (.5 + .5 * bulge) * f) { g.alpha = (.25 + .55 * dd + .25 * sin(T * 6 + c.x * .05 + c.y * .04).coerceAtLeast(0.0)) * k; g.path(hex, 0xFFA046, 2.4); g.alpha = .12 * k; g.path(hex, 0xFF6414) } } }; g.alpha = .9 * k * clamp((t - .4) / .2); g.arc(b.cx, cy, r, 0.0, FX_TAU, 0xFFC878, 3.0) } }) { dt ->
        t += dt; l.i = clamp(t * 2) * clamp((E - t) / .5) * .8; if (R() < dt * 40) { val a = rnd(0, FX_TAU); spark(b.cx + cos(a) * r, cy + sin(a) * r, -sin(a) * 120, cos(a) * 120, 0xFF9632, .5, 0) }
        if (!done && t > .62) { done = true; snd(FxSnd.BLESK, .6); snd(FxSnd.KRYSTAL, .5); shake = max(shake, 5.0); spr(glow(0xFFC878), b.cx, cy, r, r * 3, .3, add = true, rot = 0.0, ease = 1, key = true); built(RepairKind.MAGIC, b) }
        if (t > E - .5) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}
/** Zázrak chaosu: vír zvedne ze země trosky a složí z nich hrad. */
internal fun BattleFx.miracle() {
    val b = ownC(); var t = 0.0; val E = 2.1; val n = 22; val F = 1.25; dimTo = .55; var done = false; val l = light(b.cx, GY - b.ht * .5, 520, 0, 0xFF7828)
    val a0 = DoubleArray(n) { rnd(0, FX_TAU) }; val r0 = DoubleArray(n) { rnd(1.6, 3.0) * b.hw }; val y0 = DoubleArray(n) { rnd(.05, .95) }; val z0 = DoubleArray(n) { rnd(16, 40) }
    cust({ g -> val k = clamp(t / .3) * clamp((E - t) / .5); for (i in 0..3) { val y = GY - b.ht * (.05 + .28 * i); val z = b.hw * (3.4 - i * .45) * k; g.at(b.cx, y, sy = .3) { g.alpha = .42 * k; g.blit(I.swirl[i], 0, 0, z, z, T * (4 + i)); g.add { g.alpha = .4 * k; g.blit(I.swirl[(i + 2) % 4], 0, 0, z * .7, z * .7, -T * 6) } } } }, back = true) { t < E }
    cust({ g -> val q = eo(clamp(t / F)); val k = clamp(t * 5) * clamp((F + .12 - t) / .12); if (k > 0) for (i in 0 until n) { val a = a0[i] + t * (3 + 5 * q); val r = r0[i] * (1 - q * .92); val x = b.cx + cos(a) * r; val y = lerp(GY, GY - b.ht * y0[i], q) + sin(a) * r * .22; g.add { g.alpha = .4 * k; g.blit(glow(0xFF8228), x, y, z0[i] * 2) }; g.alpha = k; g.blit(I.balvan, x, y, z0[i], z0[i], a) } }) { dt ->
        t += dt; l.i = clamp(t) * clamp((E - t) / .5); shake = max(shake, if (t < F) 2.5 else 0.0); if (t < F && R() < dt * 60) { val a = rnd(0, FX_TAU); spark(b.cx + cos(a) * b.hw * 2, GY - rnd(0, b.ht), -sin(a) * 260, rnd(-160, -20), 0xFF9632, .5, 0) }
        if (!done && t > F) { done = true; stop = .06; shake = max(shake, 12.0); flash = max(flash, .1); flashC = 0xFFC88C; snd(FxSnd.TEZKY, .8); snd(FxSnd.BLESK, .7); spr(glow(0xFFDCA0), b.cx, GY - b.ht * .5, 120, b.ht * 2.4, .3, add = true, rot = 0.0, layer = 2, ease = 1, key = true); poof(b, 12); built(RepairKind.MAGIC, b); riseWave(b, 0xFF9632) }
        if (t > E - .6) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}
/** Chaos a řád: oranžový a modrý vír se srazí mezi hradem a hradbou, polovina do každé stavby. */
internal fun BattleFx.balance() {
    val bc = ownC(); val bw = ownW(); val cx = (bc.cx + bw.cx) / 2; val cy = GY - bc.ht * .55; var t = 0.0; val E = 1.9; val F = .75; dimTo = .5
    cust({ g -> val k = clamp(t / .25) * clamp((F + .35 - t) / .3); if (k > 0) { val a = t * 7; for (s in 0..1) { val o = 70 * (1 - .75 * clamp(t / F)); val x = cx + cos(a + s * PI) * o; val y = cy + sin(a + s * PI) * o * .6; val c = if (s == 0) 0xFF8228 else 0x46A0FF; g.add { g.alpha = .8 * k; g.blit(glow(c), x, y, 190); g.alpha = k; g.blit(glow(0xFFFFFF), x, y, 44); g.alpha = .8 * k; g.arc(cx, cy, 92, a + s * PI - 2.4, a + s * PI, c, 7.0, .6) } } } }) { dt -> t += dt; if (t < F) for (s in 0..1) spark(cx + cos(t * 7 + s * PI) * 80, cy + sin(t * 7 + s * PI) * 48, rnd(-50, 50), rnd(-50, 50), if (s == 0) 0xFF9632 else 0x78B4FF, .5, 0); if (t > E - .6) dimTo = 0.0; t < E }
    at(F) { snd(FxSnd.BLESK, .6); snd(FxSnd.KRYSTAL, .6); flash = max(flash, .07); for ((b, c) in listOf(bc to 0xFF8C32, bw to 0x50AAFF)) { val x1 = b.cx; val y1 = GY - b.ht * .5; repeat(7) { i -> at(i * .03) { var q = 0.0; val bow = rnd(-70, 70); cust({ g -> val e = clamp(q / .4); g.add { g.alpha = .8; g.blit(glow(c), lerp(cx, x1, e), lerp(cy, y1, e) + sin(e * PI) * bow, 60) } }) { dt -> q += dt; q < .4 } } } } }
    at(F + .42) { built(RepairKind.MAGIC, bc, bw); riseWave(bc, 0xFF8C32); riseWave(bw, 0x50AAFF) }
}

// ── Zvláštní ─────────────────────────────────────────────────────────────────

/** Pohlcení hradeb: hradba se rozpadne na kvádry a ty se po oblouku vestaví do hradu. */
internal fun BattleFx.absorb() {
    val bw = ownW(); val bc = ownC(); val n = 16; val F = .6; var left = n; dimTo = .35; bw.shake = max(bw.shake, 12.0); shake = max(shake, 6.0); snd(FxSnd.TEZKY, .7); poof(bw, 12)
    for (i in 0 until n) at(.12 + i * .055) {
        val a = V(bw.cx + rnd(-1, 1) * bw.hw, GY - rnd(.05, .95) * bw.ht); val z = V(bc.cx + rnd(-.7, .7) * bc.hw, GY - bc.ht * (.08 + .8 * i / n)); var t = 0.0; val w = rnd(26, 42); val h = w * I.kvadr.h / I.kvadr.w; val r0 = rnd(-5, 5); dust(a.x, a.y, 1, .5)
        cust({ g -> val e = clamp(t / F); val q = e * e * (3 - 2 * e); val x = lerp(a.x, z.x, q); val y = lerp(a.y, z.y, q) - sin(q * PI) * 130; g.add { g.alpha = .4; g.blit(glow(0xFFB464), x, y, w * 2) }; g.alpha = 1.0; g.at(x, y, r0 * (1 - q)) { g.img(I.kvadr, -w / 2, -h / 2, w, h) } }) { dt -> t += dt; if (t < F) true else { left--; snd(FxSnd.ZEDNIK, .4); bc.shake = max(bc.shake, 3.0); repeat(2) { smoke(z.x, z.y, rnd(-50, 50), rnd(-30, 10), 14, 50, .6, .5, I.dustS) }; if (left == 0) { dimTo = 0.0; snd(FxSnd.TEZKY, .6); built(RepairKind.RUNES, bc); riseWave(bc, 0xFFC878) }; false } }
    }
}
/** Kamenný příval: ze surovin se vyvalí lavina kamení a nakupí se do hradu. */
internal fun BattleFx.avalanche() {
    val b = ownC(); val z = tiles[(if (dir > 0) 0 else 4) + 2]; val x0 = z?.let { it.x + it.w / 2 } ?: b.cx; val y0 = z?.let { it.y + it.h / 2 } ?: 40.0; z?.let { it.sh = 12.0; it.gl = 1.0; it.gc = 0xD7D7C8 }; val n = 30; val end = n * .032 + .62; shake = max(shake, 4.0); snd(FxSnd.TEZKY, .6)
    for (i in 0 until n) at(i * .032) {
        val x1 = b.cx + rnd(-1.1, 1.1) * b.hw; val y1 = GY - b.ht * rnd(.02, .6) * (i / n.toDouble()); var t = 0.0; val F = rnd(.5, .62); val w = rnd(20, 50); val r0 = rnd(-9, 9); val bow = rnd(-40, 40); val stay = end - i * .032 - F + .1
        cust({ g -> val e = clamp(t / F); val q = e * e; g.alpha = clamp((F + stay - t) / .2); g.blit(I.balvan, lerp(x0, x1, e) + sin(e * PI) * bow, lerp(y0, y1, q), w, w, r0 * (1 - e)) }) { dt -> val was = t; t += dt; if (was < F && t >= F) { if (i % 2 == 0) snd(FxSnd.KAMEN, .4); shake = max(shake, 3.5); b.shake = max(b.shake, 3.0); smoke(x1, y1 + w * .3, rnd(-90, 90), rnd(-40, 0), 22, 80, rnd(.6, 1), .5, I.dustS); repeat(2) { stone(x1, y1, rnd(-150, 150), rnd(-200, -20), rnd(2, 6)) } }; t < F + stay }
    }
    at(end) { shake = max(shake, 10.0); snd(FxSnd.TEZKY, .9); poof(b, 12); built(RepairKind.SCAFFOLD, b) }
}
/** Prastarý kolos: země se dlouze chvěje, po stavbách přeběhnou runy a obě povyrostou. */
internal fun BattleFx.titan() {
    val bs = listOf(ownC(), ownW()); var t = 0.0; val E = 2.0; val F = 1.15; dimTo = .35; var done = false; val l = light((bs[0].cx + bs[1].cx) / 2, GY - 40, 560, 0, 0x5AF0E1); snd(FxSnd.TEZKY, .6)
    for (b in bs) ring(b, 0x6EFFEB, 1.9, 1.15)
    cust({ g -> val k = clamp(t / .7) * clamp((E - t) / .6); g.add { for (b in bs) { g.alpha = .5 * k * (.85 + .15 * sin(T * 7)); g.blit(glow(0x46EBDC), b.cx, GY - 4, b.hw * 4.2, 74) } } }, back = true) { t < E }
    cust { dt ->
        t += dt; val q = sin(clamp(t / 1.6) * PI); l.i = .8 * q
        if (t < 1.6) { shake = max(shake, 4.5 * q); for (b in bs) { b.shake = max(b.shake, 4.0 * q); if (R() < dt * 10) dust(b.cx + rnd(-b.hw, b.hw) * 1.3, GY - 2, 1, .5); if (R() < dt * 14) stone(b.cx + rnd(-b.hw, b.hw) * 1.4, GY, rnd(-20, 20), rnd(-120, -40), rnd(2, 4.5)); if (R() < dt * 22) spark(b.cx + rnd(-b.hw, b.hw) * 1.2, GY - 4, rnd(-12, 12), rnd(-130, -50), 0x6EFFEB, rnd(.6, 1.1), 0, rnd(1, 2.2)) } }
        if (!done && t > F) { done = true; dimTo = 0.0; snd(FxSnd.ZARE, .7); built(RepairKind.RUNES, *bs.distinct().toTypedArray()); for (b in bs) riseWave(b, 0x6EFFEB, .9) }
        if (t < E) true else { l.dead = true; false }
    }
}
/** Probuzení kolosu: od karty se rozlije modrá záře, po zemi přeběhne světlo a zhasne. */
internal fun BattleFx.awaken() {
    val c = slot ?: V(W / 2, GY - 190); var t = 0.0; val E = 1.5; dimTo = .3; val l = light(c.x, GY - 30, 700, 0, 0x50AAFF); snd(FxSnd.ZARE, .6)
    cust({ g -> val k = sin(clamp(t / E) * PI); val e = eo(clamp(t / .9)); g.add { g.alpha = .5 * k; g.blit(glow(0x3C96FF), c.x, c.y, 260 + 220 * e); g.alpha = .45 * k; g.blit(glow(0x8CD2FF), c.x, c.y, 150 + 60 * e); g.alpha = .5 * k; g.blit(glow(0x3C96FF), W / 2, GY, W * (.3 + .6 * e), 90); g.alpha = .55 * k * (1 - e * .5); g.at(c.x, c.y, sy = .8) { g.arc(0, 0, 60 + 190 * e, 0.0, FX_TAU, 0x96D7FF, 3.0) } } }) { dt ->
        t += dt; l.i = .8 * sin(clamp(t / E) * PI); if (t < 1.1 && R() < dt * 50) { val a = rnd(0, FX_TAU); spark(c.x + cos(a) * rnd(30, 110), c.y + sin(a) * rnd(30, 110), rnd(-12, 12), rnd(-70, -15), pickC(0x8CD2FF, 0x5AAAFF), rnd(.5, 1.1), 0, rnd(1, 2.2)) }
        if (t > E - .5) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}
/** Mohutná věž: z vrstev zdiva, které se střídavě zasouvají zleva a zprava, vyroste kamenná věž. */
internal fun BattleFx.bigTower() {
    val b = ownW(); val im = I.vezicka; val zh = ownC().ht * .95; val w = zh * im.w / im.h * 1.15; val n = 7; val gap = .13; val F = .24; val end = n * gap + F; var t = 0.0; val E = end + .75; var landed = 0; var done = false; val l = light(b.cx, GY - zh * .55, 320, 0, 0xFFAA50)
    cust({ g ->
        val k = clamp((E - t) / .4)
        for (i in 0 until n) { val q = clamp((t - i * gap) / F); if (q <= 0) continue; val e = eo(q); val s = if (i % 2 == 0) -1 else 1; val v0 = 1 - (i + 1) / n.toDouble(); val v1 = 1 - i / n.toDouble(); g.alpha = clamp(q * 2) * k; g.part(im, 0.0, v0, 1.0, v1, b.cx - w / 2 + s * (1 - e) * 150, GY + 4 - zh * (1 - v0) - (1 - e) * 26, w, zh / n + .6) }
        val f = clamp((t - end) / .25) * k; if (f > 0) g.add { g.alpha = .7 * f * (.85 + .15 * sin(T * 19)); g.blit(glow(0xFFA03C), b.cx, GY - zh * .58, 120) }
    }) { dt ->
        t += dt; l.i = .6 * clamp((t - end) / .2) * clamp((E - t) / .4)
        while (landed < n && t >= landed * gap + F) { val y = GY - zh * (landed + .5) / n; landed++; snd(FxSnd.KAMEN, .6); b.shake = max(b.shake, 2.5); for (s in listOf(-1, 1)) { smoke(b.cx + s * w * .45, y, s * rnd(30, 90), rnd(-30, 5), 16, 56, rnd(.5, .9), .5, I.dustS); repeat(3) { stone(b.cx + s * w * .4, y, s * rnd(20, 120), rnd(-140, -10), rnd(2, 4.5)) } } }
        if (!done && t >= end) { done = true; shake = max(shake, 4.0); snd(FxSnd.TEZKY, .5); snd(FxSnd.ZEDNIK, .6); poof(b, 8); built(RepairKind.SCAFFOLD, b) }
        if (t < E) true else { l.dead = true; false }
    }
}
/** Obrana s útokem na zásoby (Barikády, Pevnostní hrad, Podkopané valy) – jen stavba, úbytek surovin má vlastní efekt. */
internal fun BattleFx.tunnel() { caveIn(1); mason(false, 3) }
/** Cihla na cihlu: řada cihel a na konci se po hradu rozběhne teplá vlna. */
internal fun BattleFx.brickByBrick() { bricks(false, 9); at(1.2) { riseWave(ownC(), 0xFFB478) } }

/**
 * Prokletá koruna: zčernalá koruna s fialovou září sestoupí nad hrad sesílatele, z ní se svalí fialová mlha,
 * přeteče bojiště a zamoří soupeřův hrad (seslaná kletba). Karty kleteb do balíčku létají samy (shuffleIn).
 */
internal fun BattleFx.cursedCrown() {
    val b = ownC(); val foe = if (dir > 0) ec else pc; val d = dir
    // zlato → zčernalé železo s fialovým nádechem
    val im = I.koruna.matrix(.16f, .16f, .05f, 0f, 18f, .08f, .08f, .03f, 0f, 0f, .2f, .2f, .08f, 0f, 30f, 0f, 0f, 0f, 1f, 0f)
    val w = 160.0; val h = w * im.h / im.w; val y1 = max(h * .6, b.topY(this) - h * .35); var t = 0.0; val F = .75; val E = 2.9; dimTo = .55
    var landed = false; var hitFoe = false; val l = light(b.cx, y1, 460, 0, 0x8C3CE6)
    val fx0 = b.cx; val fx1 = foe.cx; val fyG = GY - 12
    snd(FxSnd.TEMNY, .8)
    cust({ g ->
        val e = eo(clamp(t / F)); val k = clamp(t * 4) * clamp((E - t) / .45); val y = lerp(y1 - 160, y1, e) + sin(t * 2.4) * 4
        val f = clamp((t - F) / .3)
        g.add { for (i in 0 until 10) { val a = i / 10.0 * FX_TAU - T * .3; g.alpha = .2 * k * f; g.at(b.cx, y, a) { g.img(glow(0xB46EFF), 26, -9, 130 * f, 18) } }; g.alpha = .65 * k; g.blit(glow(0x8C3CE6), b.cx, y, w * 1.9) }
        g.alpha = k; g.img(im, b.cx - w / 2, y - h / 2, w, h)
        // drahokamy pulzují
        g.add { g.alpha = (.5 + .5 * sin(T * 7)) * k * f; for (q in listOf(-.28, 0.0, .28)) g.blit(glow(0xE04CFF), b.cx + q * w, y + h * .08, 30) }
    }) { dt ->
        t += dt; l.i = clamp(t / F) * clamp((E - t) / .5)
        if (!landed && t >= F) { landed = true; snd(FxSnd.ZARE, .6); snd(FxSnd.TEMNY, .7); flash = max(flash, .06); flashC = 0x8C3CE6; ring(b, 0xA050FF, 1.1); shake = max(shake, 3.0) }
        // mlha: valí se z koruny dolů a pak po zemi k soupeři
        if (t > F && t < E - .7) {
            if (R() < dt * 26) smoke(b.cx + rnd(-50, 50), y1 + rnd(0, 30), rnd(-20, 20), rnd(60, 140), rnd(40, 60), rnd(110, 170), rnd(.9, 1.3), .5, ay = 60)
            val front = clamp((t - F - .3) / 1.1)
            if (front > 0 && R() < dt * 30) {
                val x = lerp(fx0, fx1, front * rnd(.2, 1.0))
                spr(glow(0x7A2EC8), x, fyG - rnd(0, 50), rnd(70, 110), rnd(170, 240), rnd(1.0, 1.5), d * rnd(80, 180), rnd(-12, 4), add = true, al = .32, drag = .6)
                smoke(x, fyG - rnd(0, 30), d * rnd(60, 140), rnd(-20, 0), rnd(50, 70), rnd(130, 190), rnd(1.0, 1.4), .38)
            }
            if (!hitFoe && front >= 1) { hitFoe = true; snd(FxSnd.TEMNY, .6); ring(foe, 0x9646E6, 1.0, .8); foe.shake = max(foe.shake, 4.0); repeat(16) { val a = rnd(-PI, 0); val v = rnd(60, 260); spark(foe.cx + rnd(-30, 30), GY - foe.s * .5, cos(a) * v, sin(a) * v, pickC(0xB46EFF, 0xE04CFF), rnd(.4, .8), 200) } }
        }
        if (t > E - .6) dimTo = 0.0
        if (t < E) true else { l.dead = true; false }
    }
}
