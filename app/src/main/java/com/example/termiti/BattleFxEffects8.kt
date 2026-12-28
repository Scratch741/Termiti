package com.example.termiti

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects8.kt – pavoučí karty (198 Obří pavouk, 199 Pavoučí síť).
// ============================================================

private const val SILK = 0xE6ECF6
private const val VENOM = 0x9BE65A

/**
 * Obří pavouk: spustí se po vlákně shora na soupeřův hrad a kousne. Platí-li podmínka (kletba na soupeři,
 * [FxRun.bonus]), přitáhne se zpátky a kousne podruhé; pak vyšplhá pryč. Nohy se hýbou ohýbáním obrázku sítí bodů.
 */
internal fun BattleFx.giantSpider() {
    val b = target; val twice = cur.bonus; val h = 300.0; val w = h * I.pavouk.w / I.pavouk.h; val x0 = b.cx
    val biteY = GY - b.s * .62; val hang = biteY - h * .62      // spodek (kusadla) při kousnutí / při číhání
    val A = .5; val B = .74; val C = 1.2; val D = 1.42; val U = if (twice) 1.9 else 1.25; val E = U + .6
    val nx = 8; val ny = 8; val m = FloatArray((nx + 1) * (ny + 1) * 2); var t = 0.0; var y = -20.0; var x = x0; var hits = 0; dimTo = .45
    val l = light(x0, hang, 330, 0, 0xFF9650)
    fun bite(share: Double) {
        val bx = x0; stop = .05; shake = max(shake, 9.0); b.shake = 11.0; snd(FxSnd.SEK, .9); snd(FxSnd.KREV, .8)
        for (s in listOf(-1, 1)) { val (u, v) = b.inv(bx + s * 20, biteY - 26); val (u2, v2) = b.inv(bx + s * 10, biteY + 34); gash(b, V(u, v), V(u2, v2), s * .02, 0.0, 1.8) }
        repeat(22) { spark(bx + rnd(-26, 26), biteY, rnd(-300, 300), rnd(-320, 40), pickC(VENOM, 0xFFB45A, 0xD2FFBE), rnd(.35, .7)) }
        repeat(6) { stone(bx + rnd(-40, 40), biteY, rnd(-200, 200), rnd(-260, -60), rnd(6, 13)) }
        repeat(4) { smoke(bx, biteY, rnd(-80, 80), rnd(-70, 10), 26, rnd(90, 140), rnd(.8, 1.3), .5, I.green) }
        onHit(share)
    }
    cust({ g ->
        val top = y - h
        g.alpha = .75; g.line(x0, -30.0, x, top + h * .2, SILK, 2.2)
        val run = if (t < A || t > U) 1.0 else .35
        var i = 0
        for (r in 0..ny) for (c in 0..nx) {
            val u = c / nx.toDouble() - .5; val v = r / ny.toDouble() - .5; val far = clamp((kotlin.math.abs(u) - .12) / .38)
            val wob = far * far * run
            m[i++] = (x + u * w + wob * 9 * sin(t * 13 + r * 1.7)).toFloat()
            m[i++] = (top + (v + .5) * h + wob * 13 * sin(t * 15 + r * 2.1 + if (u < 0) 0.0 else PI)).toFloat()
        }
        g.alpha = 1.0; g.mesh(I.pavouk, nx, ny, m)
        // oči zažhnou před kousnutím
        val eye = if (t < B) clamp((t - A + .2) / .3) else if (twice && t < D) clamp((t - C + .3) / .3) else .4
        g.add { g.alpha = .55 * eye; g.blit(glow(0xFFA028), x, y - h * .505, 58) }
    }) { dt ->
        t += dt
        y = when {
            t < A -> lerp(-20, hang, 1 - (1 - t / A).pow(3)) + 10 * sin(clamp((t - A * .6) / (A * .4)) * PI)
            t < B -> { val k = (t - A) / (B - A); if (k < .55) lerp(hang, hang - 26, k / .55) else lerp(hang - 26, biteY, ((k - .55) / .45).pow(2)) }
            twice && t < C -> lerp(biteY, hang + 20, eo(clamp((t - B - .12) / (C - B - .12))))
            twice && t < D -> lerp(hang + 20, biteY, ((t - C) / (D - C)).pow(3))
            t < U -> biteY
            else -> lerp(biteY, -30, ((t - U) / (E - U)).pow(2))
        }
        x = x0 + 5 * sin(t * 3.1); l.x = x; l.y = y - 40; l.i = .55 * clamp(t / .3) * clamp((E - t) / .3)
        if (hits == 0 && t >= B) { hits = 1; bite(if (twice) .56 else 1.0) }
        if (twice && hits == 1 && t >= D) { hits = 2; bite(1.0) }
        if (t > U) dimTo = 0.0
        if (t < E) true else { l.dead = true; false }
    }
}

/** Tvar pavučiny: paprsky nestejné délky a prověšené kruhy; [open] 0–1 = jak daleko od středu už je utkaná. */
private class Web(e: BattleFx, val n: Int = 11, val rings: Int = 6) {
    private val an = DoubleArray(n) { it / n.toDouble() * FX_TAU + e.rnd(-.12, .12) }
    private val len = DoubleArray(n) { e.rnd(.86, 1.12) }
    fun draw(g: G, x: Double, y: Double, r: Double, open: Double, alpha: Double, sy: Double = .82) {
        fun px(i: Int, k: Double) = x + cos(an[i % n]) * r * len[i % n] * k
        fun py(i: Int, k: Double) = y + sin(an[i % n]) * r * len[i % n] * k * sy
        g.alpha = alpha
        for (i in 0 until n) g.line(x, y, px(i, open), py(i, open), SILK, 2.4)
        for (q in 1..rings) {
            val k = (q / (rings + .3)).pow(1.15); if (k > open) break
            g.alpha = alpha * (.95 - .06 * q)
            for (i in 0 until n) {
                val mx = (px(i, k) + px(i + 1, k)) / 2; val my = (py(i, k) + py(i + 1, k)) / 2   // vlákno se prohýbá ke středu
                val cx = mx + (x - mx) * .13; val cy = my + (y - my) * .13
                g.line(px(i, k), py(i, k), cx, cy, SILK, 1.7); g.line(cx, cy, px(i + 1, k), py(i + 1, k), SILK, 1.7)
            }
        }
    }
}

/** Pavoučí síť: chomáč vláken přeletí od hrajícího, na soupeřově hradu se rozprskne v síť, ta se utáhne a zůstane viset. */
internal fun BattleFx.webShot() {
    val b = target; val s = src(); val sx = s.cx + dir * 60; val sy = GY - s.s * .55; val x1 = b.cx; val y1 = GY - b.s * .52
    val H = .45; val E = 2.0; val r = b.s * .56; val web = Web(this); var t = 0.0; var hit = false; var x = sx; var y = sy; dimTo = .35
    val l = light(sx, sy, 240, 0, 0xC8DCFF); snd(FxSnd.SVIST, .8)
    cust({ g ->
        if (!hit) {
            for (i in 0 until 5) { g.alpha = .55; g.line(sx, sy + i * 5 - 10, x, y + 7 * sin(t * 30 + i * 1.3), SILK, 1.5) }
            g.alpha = 1.0; for (i in 0 until 7) { val a = i / 7.0 * PI + t * 14; g.line(x - cos(a) * 17, y - sin(a) * 17, x + cos(a) * 17, y + sin(a) * 17, SILK, 2.2) }
        } else {
            val a = t - H; val open = eo(clamp(a / .22)); val tight = 1 - .1 * sin(clamp((a - .3) / .25) * PI)
            val al = clamp((E - t) / .5)
            web.draw(g, x1, y1, r * tight, open, .95 * al)
            g.add { g.alpha = .35 * clamp(1 - a / .35); g.blit(glow(0xDCE6FF), x1, y1, r * 1.6) }
        }
    }) { dt ->
        t += dt
        if (t < H) { val e = clamp(t / H); x = lerp(sx, x1, e); y = lerp(sy, y1, e) - 70 * 4 * e * (1 - e); l.x = x; l.y = y; l.i = .4 }
        else {
            if (!hit) {
                hit = true; shake = max(shake, 5.0); b.shake = 7.0; l.x = x1; l.y = y1; l.r = 320.0; snd(FxSnd.LIST, .6)
                repeat(18) { spark(x1, y1, rnd(-320, 320), rnd(-300, 120), pickC(0xE6ECF6, 0xBECDE6), rnd(.3, .6), 260, 1.6) }; onHit(1.0)
            }
            if (t - H in .3.. .34) b.shake = max(b.shake, 5.0)   // síť se utáhne
            l.i = .5 * clamp((E - t) / .8); if (t > H + .9) dimTo = 0.0
        }
        if (t < E) true else { l.dead = true; false }
    }
}

/** Tik Pavoučí sítě: síť na hradu oběti znovu probleskne a utáhne se (v tomto tahu jen 1 karta). */
internal fun BattleFx.webTick() {
    val b = target; val x = b.cx; val y = GY - b.s * .52; val web = Web(this); var t = 0.0; val E = 1.3; snd(FxSnd.LIST, .7); at(.25) { snd(FxSnd.SVIST, .4) }
    cust({ g -> val k = clamp((E - t) / .45)
        web.draw(g, x, y, b.s * (.58 - .07 * eo(clamp((t - .25) / .25))), eo(clamp(t / .25)), .9 * k)
        g.add { g.alpha = .3 * sin(clamp(t / .6) * PI); g.blit(glow(0xDCE6FF), x, y, b.s * .9) }
    }) { dt -> t += dt; if (t in .25.. .29) b.shake = max(b.shake, 4.0); t < E }
}
