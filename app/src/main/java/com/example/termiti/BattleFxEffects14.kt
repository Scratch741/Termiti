package com.example.termiti

import android.graphics.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects14.kt – velké animace dvou legendárních karet: Kámen mudrců (153) a Poslední svého rodu (200)
// Sprity z obrázků karet: tools/fx_legendy.py
// ============================================================

private const val ZLATO = 0xFFD25A
private const val ZLATO_L = 0xFFF0C8

/** Krystal přebarvený podle suroviny: jas zůstane, odstín se vymění. */
private fun Spr.gem(c: Int): Spr {
    val r = (c shr 16 and 255) / 255f; val g = (c shr 8 and 255) / 255f; val b = (c and 255) / 255f
    fun row(k: Float) = floatArrayOf(.72f * k + .06f, .55f * (k * .5f + .5f), .25f, 0f, 6f)
    return matrix(*row(r), *row(g), *row(b), 0f, 0f, 0f, 1f, 0f)
}

/** Část čáry z bodu do bodu: [q] 0–1 = kolik už je nakresleno. */
private fun G.grow(x0: Double, y0: Double, x1: Double, y1: Double, q: Double, c: Int, w: Double) {
    if (q > 0) line(x0, y0, x0 + (x1 - x0) * min(1.0, q), y0 + (y1 - y0) * min(1.0, q), c, w)
}

/**
 * Kámen mudrců: za kamenem se zlatem nakreslí alchymistické znamení (kruh, trojúhelník, kruh), ze zásoby se do krystalu
 * stáhne celá vybraná surovina, krystal se jí zabarví, pukne v záblesku a vyvrhne novou, která doletí na svoje políčko.
 * Co se mění a kolik toho je, říká [FxRun.conv]; počítadla ubývají a přibývají s jednotlivými kusy ([FxRun.onConv]).
 */
internal fun BattleFx.transmute() {
    val run = cur; val cv = run.conv; val from = cv?.get(0) ?: -1; val to = cv?.get(1) ?: -1; val n = min(cv?.get(2) ?: 0, 16)
    val me = dir > 0; val s0 = spot3(215.0); val p = V(s0.x, max(s0.y, 178.0)); val zh = 176.0; val w = zh * I.kamenMiska.w / I.kamenMiska.h
    val red = 0xFF3C28; val cA = if (from >= 0) RC[from] else red; val cB = if (to >= 0) RC[to] else ZLATO
    val gem = I.kamenKrystal; val gemA = if (from >= 0) gem.gem(cA) else gem; val gemB = if (to >= 0) gem.gem(cB) else gem
    val gx = p.x; val gy = p.y - zh * .18                                     // střed krystalu
    val A = .55; val B = 1.45; val X = 1.78; val E = 3.25                     // sání od–do, záblesk, konec
    val R = 128.0; var t = 0.0; var fill = 0.0; var eaten = 0; var boom = false
    val l = light(gx, gy, 460, 0, red); dimTo = .68
    // Znamení za kamenem
    cust({ g ->
        val k = clamp(t / .2) * clamp((E - t) / .45); if (k > 0) g.add {
            val spin = T * .35; val q = t / .75; val hot = if (boom) exp2(t - X) else 0.0; val z = 1 + .10 * hot
            fun ink(al: Double, f: (Int, Double) -> Unit) { g.alpha = k * al * (.42 + .5 * hot); f(0xFF8A1E, 7.0); g.alpha = k * al * (.95 - .15 * sin(T * 5)); f(ZLATO_L, 1.9) }
            g.alpha = k * (.34 + .5 * hot); g.blit(glow(mix(cA, cB, if (boom) 1.0 else 0.0)), gx, gy, R * 3.3)
            g.at(gx, gy, 0.0, sx = z, sy = z) {
                ink(1.0) { c, s -> g.arc(0, 0, R, -PI / 2, -PI / 2 + FX_TAU * eo(clamp(q)), c, s) }
                ink(.8) { c, s -> g.arc(0, 0, R * .88, PI / 2, PI / 2 - FX_TAU * eo(clamp(q - .1)), c, s * .7) }
                // dílky a čtyři žhavé body na obvodu
                g.at(0.0, 0.0, spin) { for (i in 0 until 24) { val a = i * FX_TAU / 24; if (q * 24 > i) ink(.8) { c, s -> g.line(cos(a) * R * .9, sin(a) * R * .9, cos(a) * R * (if (i % 6 == 0) 1.0 else .95), sin(a) * R * (if (i % 6 == 0) 1.0 else .95), c, s * .7) } } }
                val tri = Array(3) { i -> val a = -PI / 2 + i * FX_TAU / 3; V(cos(a) * R * .88, sin(a) * R * .88) }
                for (i in 0..2) { val a = tri[i]; val b = tri[(i + 1) % 3]; ink(.95) { c, s -> g.grow(a.x, a.y, b.x, b.y, eo(clamp((q - .25 - i * .12) / .3)), c, s) } }
                ink(.9) { c, s -> g.arc(0, 0, R * .44, PI, PI + FX_TAU * eo(clamp((q - .65) / .35)), c, s) }
            }
            // Čtyři živly obíhají: modrý, rudý, šedý, oranžový; zdrojový a cílový svítí víc
            for (i in 0..3) { val a = spin + PI / 4 + i * PI / 2; val on = if (i == from && !boom || i == to && boom) 1.0 else .4; val f = clamp(q * 2 - i * .25) * k; val x = gx + cos(a) * R * z; val y = gy + sin(a) * R * z
                g.alpha = f * on; g.blit(glow(RC[i]), x, y, 62); g.alpha = f * (.5 + .5 * on); g.blit(glow(0xFFFFFF), x, y, 15) }
        }
    }, back = true) { t < E }
    // Kámen v misce
    cust({ g ->
        val k = eo(clamp(t / .35)) * clamp((E - t) / .35); if (k > 0) {
            val suck = clamp((t - A) / (B - A)); val jit = if (t in B..X) (t - B) / (X - B) * 4 else suck * .9; val jx = sin(T * 91) * jit; val jy = cos(T * 77) * jit
            val y0 = p.y - zh / 2 + (1 - k) * 34; val x0 = p.x - w / 2; val pulse = .5 + .5 * sin(T * 9)
            g.alpha = k * .7; g.blit(I.dark[1], p.x, p.y + zh * .46, w * 1.5, w * .36)
            g.alpha = k; g.img(I.kamenMiska, x0, y0, w, zh)
            val gs = if (boom) gemB else gemA
            g.alpha = k; g.img(gem, x0 + jx, y0 + jy, w, zh)
            g.alpha = k * (if (boom) 1.0 else fill); g.img(gs, x0 + jx, y0 + jy, w, zh)
            g.add {
                val c = if (boom) cB else mix(red, cA, fill); val hot = if (boom) .25 + 1.1 * exp2(t - X) else .10 + .30 * suck * pulse + (if (t > B) (t - B) / (X - B) else 0.0)
                g.alpha = clamp(k * hot); g.img(gs, x0 + jx, y0 + jy, w, zh)
                g.alpha = clamp(k * (.24 + .42 * hot)); g.blit(glow(c), gx, gy, zh * (1.1 + .5 * hot))
                // Bílé žhavé jádro před puknutím
                if (t in B..X) { val q = (t - B) / (X - B); g.alpha = clamp(q * 1.2); g.blit(glow(0xFFFFFF), gx, gy, 30 + 120 * q * q); for (i in 0..6) { val a = i * .9 + T * 2; g.alpha = q * .8; g.at(gx, gy, a) { g.img(I.beam, -4, -9, 60 + 130 * q * (.6 + .4 * sin(i * 3.1)), 18) } } }
            }
        }
    }) { dt ->
        t += dt; l.c = if (boom) cB else mix(red, cA, fill); l.i = env(t, .3, E, .5) * (if (boom) .55 + 1.2 * exp2(t - X) else .35 + .5 * fill)
        if (R() < dt * 34 && t < E - .4) { val a = rnd(0, FX_TAU); val r = R * rnd(.85, 1.05); spark(gx + cos(a) * r, gy + sin(a) * r, -sin(a) * 46, cos(a) * 46 - 20, ZLATO, rnd(.4, .8), 0, rnd(1, 2)) }
        // Nádech: jiskry se stáhnou dovnitř
        if (t in B..X && R() < dt * 130) { val a = rnd(0, FX_TAU); val r = rnd(90, 190); spark(gx + cos(a) * r, gy + sin(a) * r, -cos(a) * r * 4, -sin(a) * r * 4, pickC(cA, ZLATO_L), .24, 0, drag = 0) }
        if (!boom && t >= X) {
            boom = true; stop = .07; shake = max(shake, 13.0); flash = max(flash, .17); flashC = mix(cB, 0xFFFFFF, .55)
            snd(FxSnd.KRYSTAL, 1.0); snd(FxSnd.HROM, .55); snd(FxSnd.ZARE, .8)
            light(gx, gy, 700, 1.5, cB, 2.6); spr(glow(0xFFFFFF), gx, gy, 120, 520, .2, add = true, rot = 0.0, layer = 2, ease = 1, key = true); spr(glow(cB), gx, gy, 200, 760, .6, add = true, al = .7, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(60) { val a = rnd(0, FX_TAU); val v = rnd(120, 640); spark(gx, gy, cos(a) * v, sin(a) * v, pickC(cB, ZLATO_L, ZLATO), rnd(.4, 1.0), 180) }
            repeat(9) { val a = rnd(0, FX_TAU); val v = rnd(140, 380); spr(I.strep.gem(cB), gx, gy, rnd(16, 30), 8, rnd(.5, .9), cos(a) * v, sin(a) * v - 80, ay = 520, vr = rnd(-9, 9), key = true) }
        }
        if (t > E - .6) dimTo = 0.0
        if (t < E) true else { l.dead = true; false }
    }
    // Dvě rázové vlny z krystalu
    at(X) { var q = 0.0; cust({ g -> g.add { for (i in 0..1) { val e = eo(clamp((q - i * .1) / .6)); if (e > 0) { g.alpha = (1 - e) * .95; g.arc(gx, gy, 30 + (330 - i * 90) * e, 0.0, FX_TAU, if (i == 0) ZLATO_L else cB, 9 * (1 - e) + 1) } } } }) { dt -> q += dt; q < .75 } }
    at(.06) { snd(FxSnd.KOUZLO, .7) }; at(A) { snd(FxSnd.VICHR, .45) }; at(B) { snd(FxSnd.SVIST, .5) }

    // Zásoba → krystal po spirále
    val im = if (from >= 0) I.icons[from] else null; val src = if (from >= 0) tile(me, from) else null
    val gapA = if (n > 0) min(.075, (B - A - .5) / n) else 0.0
    if (im != null && src != null) for (i in 0 until n) at(A + i * gapA) {
        src.sh = 5.0; src.gl = 1.0; src.gc = cA; run.onConv(from, false)
        val x0 = src.x + src.w / 2; val y0 = src.y + src.h / 2; val F = .5; var q = 0.0; val side = if (i % 2 == 0) 1 else -1; val z = 34.0 / max(im.w, im.h)
        var x = x0; var y = y0; if (i % 3 == 0) snd(FxSnd.ZISK, .25)
        cust({ g -> val e = clamp(q / F); val m = 1 - .55 * e * e; g.add { g.alpha = .8; g.blit(glow(cA), x, y, 84 * m) }; g.alpha = 1.0; g.blit(im, x, y, im.w * z * m, im.h * z * m, q * 9 * side) }) { dt ->
            q += dt; val e = clamp(q / F); val s = e * e * (3 - 2 * e); val sw = sin(s * PI) * (46 + 8 * (i % 4)) * side; val dx = gx - x0; val dy = gy - y0; val ln = hypot(dx, dy).coerceAtLeast(1.0)
            x = lerp(x0, gx, s) - dy / ln * sw; y = lerp(y0, gy, s) + dx / ln * sw
            spark(x, y, rnd(-26, 26), rnd(-26, 26), cA, rnd(.25, .5), 0, rnd(1, 2.4))
            if (e < 1) true else { eaten++; fill = eaten / n.toDouble(); spr(glow(cA), gx, gy, 40, 150, .25, add = true, al = .7, rot = 0.0, ease = 1); false }
        }
    } else at(A) { fill = 1.0 }
    if (src != null) at(A + n * gapA) { src.crack = 1.0 }
    // Krystal → nová zásoba
    val jm = if (to >= 0) I.icons[to] else null; val dst = if (to >= 0) tile(me, to) else null
    if (jm != null && dst != null) for (i in 0 until n) at(X + .04 + i * min(.05, .5 / n)) {
        val a = -PI / 2 + (i - (n - 1) / 2.0) * min(.42, 4.4 / n); val bx = gx + cos(a) * R * .95; val by = gy + sin(a) * R * .8
        val x1 = dst.x + dst.w / 2; val y1 = dst.y + dst.h / 2; val F0 = .24; val F = .74; var q = 0.0; var x = gx; var y = gy; val z = 36.0 / max(jm.w, jm.h)
        cust({ g -> val m = .5 + .5 * clamp(q / F0) + .25 * sin(clamp(q / F0) * PI); g.add { g.alpha = .6; g.blit(glow(cB), x, y, 78 * m) }; g.alpha = 1.0; g.blit(jm, x, y, jm.w * z * m, jm.h * z * m) }) { dt ->
            q += dt
            if (q < F0) { val e = eo(q / F0); x = lerp(gx, bx, e); y = lerp(gy, by, e) } else { val e = clamp((q - F0) / (F - F0)).pow(2.2); x = lerp(bx, x1, e); y = lerp(by, y1, e) }
            spark(x, y, rnd(-24, 24), rnd(-24, 24), pickC(cB, ZLATO_L), rnd(.25, .5), 0, rnd(1, 2.2))
            if (q < F) true else {
                run.onConv(to, true); dst.sh = 5.0; dst.gl = .8; dst.gc = cB; if (i % 2 == 0) snd(FxSnd.ZISK, .5)
                if (i % 2 == 0) spr(glow(cB), x1, y1, 30, 130, .25, add = true, al = .45, rot = 0.0, layer = 2, ease = 1); repeat(7) { val b = rnd(0, FX_TAU); spark(x1, y1, cos(b) * rnd(50, 210), sin(b) * rnd(50, 210), cB, .45, 160) }; false
            }
        }
    }
}
/** Dohasnutí po záblesku: 1 → 0 asi za půl vteřiny. */
private fun exp2(t: Double) = if (t < 0) 0.0 else kotlin.math.exp(-t * 4.5)
private fun mix(a: Int, b: Int, k: Double): Int {
    fun ch(s: Int): Int { val x = (a shr s) and 255; val y = (b shr s) and 255; return (x + (y - x) * k).toInt().coerceIn(0, 255) shl s }
    return ch(16) or ch(8) or ch(0)
}

/** Pás sochy mezi zubatými lomy [v0]–[v1] (podíl výšky), kreslený od horního levého rohu. */
private fun band(w: Double, h: Double, v0: Double, v1: Double) = Path().apply {
    fun edge(v: Double, i: Int) = if (v <= 0) -4.0 else if (v >= 1) h + 4 else h * (v + doubleArrayOf(.0, .035, -.02, .03, -.03, .015, -.01)[i])
    for (i in 0..6) { val x = -4 + (w + 8) * i / 6; if (i == 0) moveTo(x.toFloat(), edge(v0, i).toFloat()) else lineTo(x.toFloat(), edge(v0, i).toFloat()) }
    for (i in 6 downTo 0) lineTo((-4 + (w + 8) * i / 6).toFloat(), edge(v1, i).toFloat())
    close()
}

/**
 * Poslední svého rodu: ze země vystoupí rozlámané sochy předků a před ně dědic v rudém plášti. Zarazí meč do země, po ní se
 * rozběhne zlatá vlna, sochy se složí a prozáří, z každé vyletí duch předka do hradu nebo hradby a stavby znovu vyrostou.
 */
internal fun BattleFx.lastHeir() {
    val b = if (dir > 0) pc else ec; val b2 = ownW(); val d = dir; val two = b2 !== b
    val hwB = b.s * .25; val hwW = b2.s * (if (b2.wall) .34 else .25)
    val hit = .92; val up = 1.62; val grown = 2.2; val E = 3.5
    val hx = if (two) ((b.cx + d * hwB) + (b2.cx - d * hwW)) / 2 else b.cx + d * (hwB + 40)
    val foot = min(GY + 34, H - 20); var t = 0.0; var struck = false
    val l = light(hx, GY - 40, 620, 0, ZLATO); dimTo = .62
    snd(FxSnd.TEMNY, .5)

    // ── Sochy předků ──
    val im = I.predek; val ghost = im.tint(0xFFC468, 0x140A00)
    val xs = doubleArrayOf(b.cx - d * (hwB + 46), b2.cx + d * (hwW + 44), b2.cx + d * (hwW + 124)); val hs = doubleArrayOf(178.0, 168.0, 150.0); val cut = doubleArrayOf(.40, .24, .52)
    for (i in 0..2) {
        val zh = hs[i]; val w = zh * im.w / im.h; val x = xs[i]; val y0 = GY + 8 - i % 2 * 5; val t0 = .05 + i * .1; val wake = hit + .05 + abs(x - hx) / 900; val v = cut[i]
        val low = band(w, zh, v, 1.0); val mid = band(w, zh, v * .52, v); val top = band(w, zh, 0.0, v * .52); var done = false
        // kde leží odlomené kusy, než je vlna zvedne
        val sgn = if (i == 1) -1.0 else 1.0; val lx = w * .85 * sgn; val rt = doubleArrayOf(1.9 * sgn, -1.2 * sgn)
        cust({ g ->
            val k = clamp((t - t0) / .2) * clamp((E - .1 - t) / .5); if (k > 0) {
                val rise = eo(clamp((t - t0) / .5)); val q = clamp((t - wake) / .36).let { it * it * (3 - 2 * it) }; val jx = if (rise < 1) sin(t * 60 + i) * 1.6 else 0.0
                val lit = clamp((t - wake - .25) / .25) * clamp((E - t) / .6)
                g.add { g.alpha = .6 * lit * k; g.blit(glow(0xFFAA3C), x, y0 - zh * .55, w * 3.4, zh * 1.3) }
                g.alpha = k * .7; g.blit(I.dark[i], x, y0 + 2, w * 2.0, 26.0)
                g.c.save(); g.c.clipRect((-W).toFloat(), -4000f, (2 * W).toFloat(), (y0 + 5).toFloat()); g.c.translate((x - w / 2 + jx).toFloat(), (y0 - zh * rise).toFloat())
                fun piece(pth: Path, cy: Double, ox: Double, oy: Double, r: Double) {
                    g.c.save(); val px = w / 2; g.c.translate((px + ox * (1 - q)).toFloat(), (cy + oy * (1 - q) - 46 * sin(q * PI)).toFloat()); g.rot(r * (1 - q)); g.c.translate((-px).toFloat(), (-cy).toFloat()); g.c.clipPath(pth)
                    g.alpha = k; g.img(im, 0, 0, w, zh); if (lit > 0) g.add { g.alpha = k * lit * (.45 + .15 * sin(T * 9 + i)); g.img(ghost, 0, 0, w, zh) }; g.c.restore()
                }
                piece(low, zh * .7, 0.0, 0.0, 0.0); piece(mid, zh * v * .76, lx, zh * (.95 - v * .76), rt[0]); piece(top, zh * v * .26, -lx * 1.1, zh * (.96 - v * .26), rt[1])
                g.c.restore()
                // oči
                if (lit > 0) g.add { for (e in listOf(-1, 1)) { g.alpha = lit * k; g.blit(glow(0xFFF0C8), x + e * w * .055, y0 - zh * .922, 6.5) } }
            }
        }, back = true) { dt ->
            if (t > t0 && t < t0 + .5 && R() < dt * 40) dust(x + rnd(-w, w) * .5, y0, 1, .5)
            if (t in wake..wake + .36 && R() < dt * 60) spark(x + rnd(-w, w), y0 - rnd(0, zh * .5), rnd(-20, 20), rnd(-160, -60), ZLATO, rnd(.4, .8), 0, rnd(1, 2.2))
            if (!done && t >= wake + .34) { done = true; snd(FxSnd.KAMEN, .6); shake = max(shake, 3.0); repeat(8) { stone(x + rnd(-w, w) * .4, y0 - zh * (1 - v), rnd(-120, 120), rnd(-180, -30), rnd(1.5, 4)) } }
            t < E
        }
        // Duch předka se vznese ze sochy a vletí do stavby
        at(up + i * .1) {
            val goal = if (i == 0) b else b2; val gy = GY - goal.hv * goal.s * .5; var q = 0.0; val F = .58; snd(FxSnd.SVIST, .35)
            cust({ g -> val e = clamp(q / F); val s = e * e * (3 - 2 * e); val gx = lerp(x, goal.cx, s); val y = lerp(y0 - zh * .5, gy, s) - sin(e * PI) * 130; val al = clamp(q * 7) * clamp((1 - e) * 5); val m = 1 + .25 * sin(e * PI)
                g.add { for (j in 2 downTo 0) { val s2 = (s - j * .07).coerceAtLeast(0.0); val e2 = (e - j * .07).coerceAtLeast(0.0); g.alpha = al * (if (j == 0) 1.0 else .34 - j * .1); g.at(lerp(x, goal.cx, s2), lerp(y0 - zh * .5, gy, s2) - sin(e2 * PI) * 130, sin(e * PI) * .35 * (if (goal.cx > x) 1 else -1)) { g.img(ghost, -w * m / 2, -zh * m / 2, w * m, zh * m) } }
                    g.alpha = al * .34; g.blit(glow(0xFFAA3C), gx, y, zh * 1.5) } }) { dt ->
                q += dt; val e = clamp(q / F); val s = e * e * (3 - 2 * e); repeat(2) { spark(lerp(x, goal.cx, s) + rnd(-20, 20), lerp(y0 - zh * .5, gy, s) - sin(e * PI) * 130 + rnd(-40, 40), rnd(-30, 30), rnd(-30, 60), pickC(ZLATO, ZLATO_L), rnd(.3, .7), 0, rnd(1, 2.2)) }
                if (e < 1) true else { spr(glow(ZLATO), goal.cx, gy, 60, if (goal.wall) 190 else 360, .4, add = true, al = if (goal.wall) .3 else .5, rot = 0.0, layer = 2, ease = 1, key = true); goal.shake = max(goal.shake, 4.0); false }
            }
        }
    }

    // ── Zlatá vlna po zemi a pukliny od meče ──
    val sx = hx + d * 30
    val cracks = List(6) { j -> val side = if (j % 2 == 0) 1 else -1; var px = sx; var py = foot - 4; List(8) { if (it > 0) { px += side * rnd(26, 62); py += rnd(-11, 7) * (if (j < 2) .4 else 1.0) }; V(px, py.coerceIn(GY - 8, foot + 8)) } }
    at(hit) { var q = 0.0; cust({ g -> g.add {
        val e = eo(clamp(q / .8)); g.at(sx, foot - 6, sy = .2) { g.alpha = (1 - e) * .95; g.arc(0, 0, 40 + 640 * e, 0.0, FX_TAU, ZLATO_L, 16 * (1 - e) + 2); g.alpha = (1 - e) * .5; g.arc(0, 0, 30 + 520 * e, 0.0, FX_TAU, 0xFF9628, 34 * (1 - e) + 2) }
        val k = clamp((1.9 - q) / .9); val f = clamp(q / .45) * 7
        for (c in cracks) for (i in 0 until 7) if (f > i) { val u = min(1.0, f - i); val a = c[i]; val z = c[i + 1]; val x1 = lerp(a.x, z.x, u); val y1 = lerp(a.y, z.y, u); g.alpha = k * .45; g.line(a.x, a.y, x1, y1, 0xFF8214, 8.0); g.alpha = k; g.line(a.x, a.y, x1, y1, ZLATO_L, 2.0) }
    } }, back = true) { dt -> q += dt; q < 1.9 } }

    // ── Dědic: meč nad hlavou → klečí s mečem v zemi ──
    val ha = I.dedicA; val hb = I.dedicB; val za = 250.0; val zb = za * .545; val wa = za * ha.w / ha.h; val wb = zb * hb.w / hb.h; val verts = FloatArray(11 * 9 * 2)
    /** Plášť se vlní: čím dál od ramen (vlevo dole), tím víc. */
    fun cloak(g: G, s: Spr, x0: Double, y0: Double, w: Double, h: Double, uc: Double, vc: Double, amp: Double) {
        for (j in 0..8) for (i in 0..10) { val u = i / 10.0; val v = j / 8.0; val f = clamp((uc - u) / uc).pow(1.25) * clamp((v - vc) / (1 - vc)); val o = (j * 11 + i) * 2
            verts[o] = (x0 + w * u + cos(T * 6.5 + u * 7) * amp * .5 * f).toFloat(); verts[o + 1] = (y0 + h * v + sin(T * 8 + u * 9 + v * 3) * amp * f).toFloat() }
        g.mesh(s, 10, 8, verts)
    }
    val T0 = .3
    cust({ g ->
        val k = clamp((t - T0) / .22) * clamp((E - t) / .4); if (k > 0) {
            g.alpha = k * .8; g.blit(I.dark[3], hx - d * 8, foot, 130.0, 24.0)
            val glint = clamp((t - .55) / .3)
            if (!struck) {
                // krok vpřed, nádech do výšky a prudký pád
                val q = clamp((t - .76) / (hit - .76)); val lift = 16 * sin(clamp((t - T0) / (.76 - T0)) * PI / 2) * glint; val y = foot - lift * (1 - q * q); val sq = 1 - .34 * q * q
                g.alpha = k; g.at(hx, y, .10 * q * d, d < 0, sy = sq) { cloak(g, ha, -wa * .74, -za, wa, za, .66, .42, 9 + 8 * q); g.add { g.alpha = k * glint * .9; g.blit(glow(ZLATO_L), 0.0, -za * .86, 26, za * .42); g.alpha = k * glint * .5; g.blit(glow(0xFFAA32), 0.0, -za * .86, 90, za * .6) } }
            } else {
                val a = t - hit; val sq = 1 - .10 * kotlin.math.exp(-a * 11) * cos(a * 30)
                g.alpha = k; g.at(hx, foot + 6, 0.0, d < 0, sy = sq) { cloak(g, hb, -wb * .66, -zb * .9, wb, zb, .62, .3, 5 + 13 * kotlin.math.exp(-a * 2.4))
                    val f = clamp(1.25 - a * .45); g.add { g.alpha = k * f * .55; g.blit(glow(ZLATO_L), wb * .235, -zb * .46, 20, zb * 1.0); g.alpha = k * f * .7; g.blit(glow(0xFFAA32), wb * .235, -zb * .2, 130, 120) } }
            }
        }
    }) { dt ->
        t += dt; l.i = if (!struck) .25 * clamp((t - T0) / .3) else .5 * clamp((E - t) / .6) + .9 * kotlin.math.exp(-(t - hit) * 3)
        if (t in .55..hit && R() < dt * 60) { val a = rnd(0, FX_TAU); val r = rnd(40, 90); spark(hx + cos(a) * r, foot - za * .85 + sin(a) * r, -cos(a) * r * 3, -sin(a) * r * 3, ZLATO_L, .3, 0, drag = 0) }
        if (!struck && t >= hit) {
            struck = true; stop = .09; shake = max(shake, 16.0); flash = max(flash, .14); flashC = 0xFFE1A0; snd(FxSnd.KOV, 1.0); snd(FxSnd.TEZKY, 1.0); snd(FxSnd.HROM, .45)
            light(sx, foot - 10, 700, 1.5, ZLATO, 2.4); spr(glow(0xFFFFFF), sx, foot - 16, 80, 360, .2, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(46) { val a = rnd(-PI * .97, -PI * .03); val v = rnd(140, 620); spark(sx, foot - 6, cos(a) * v, sin(a) * v, pickC(ZLATO, ZLATO_L, 0xFF9628), rnd(.4, 1.0)) }
            repeat(14) { stone(sx + rnd(-16, 16), foot - 4, rnd(-260, 260), rnd(-380, -90), rnd(2, 7)) }; dust(sx, foot - 2, 9, 1.0)
        }
        if (t > E - .7) dimTo = 0.0
        if (t < E) true else { l.dead = true; false }
    }
    at(.70) { snd(FxSnd.SVIST, .8) }; at(up) { snd(FxSnd.KOUZLO, .7) }

    // ── Stavby rostou: kameny se zvedají ze země kolem nich a zapadají do zdí ──
    val bs = if (two) listOf(b, b2) else listOf(b)
    for (q in bs) {
        val hw = if (q.wall) hwW else hwB; val ht = q.hv * q.s; val n = if (q.wall) 9 else 15
        for (i in 0 until n) at(up - .15 + i * .035) {
            val a0 = rnd(0, FX_TAU); val r0 = hw * rnd(1.3, 2.1); val v = rnd(.1, .9); val z = rnd(11, 24); val tx = q.cx + rnd(-hw, hw) * .7; var e = 0.0; val F = rnd(.45, .6); val w0 = rnd(-8, 8)
            cust({ g -> val u = clamp(e / F); val s = u * u * (3 - 2 * u); val r = r0 * (1 - s); val a = a0 + u * 4.2; g.alpha = clamp(u * 6); g.blit(I.balvan, lerp(q.cx + cos(a) * r, tx, s * s), lerp(GY, GY - ht * v, eo(u)) + sin(a) * r * .2, z, z, w0 * u); g.add { g.alpha = .55 * u; g.blit(glow(ZLATO), lerp(q.cx + cos(a) * r, tx, s * s), lerp(GY, GY - ht * v, eo(u)) + sin(a) * r * .2, z * 2.2) } }) { dt ->
                e += dt; if (e < F) true else { if (i % 4 == 0) snd(FxSnd.ZEDNIK, .35); repeat(3) { spark(tx, GY - ht * v, rnd(-110, 110), rnd(-110, 40), ZLATO, rnd(.3, .6), 300) }; false } }
        }
    }
    at(grown) {
        built(RepairKind.RUNES, *bs.toTypedArray()); stop = .04; shake = max(shake, 11.0); flash = max(flash, .09); flashC = 0xFFE1A0; snd(FxSnd.ZARE, .9); snd(FxSnd.TEZKY, .6)
        for (q in bs) { riseWave(q, ZLATO, .85); ring(q, ZLATO, 1.0, 1.25); poof(q, 6); light(q.cx, GY - q.hv * q.s * .5, if (q.wall) 200 else 420, if (q.wall) .45 else .9, ZLATO, 2.0) }
        // sloup světla nad hradem
        var q = 0.0; val pw = hwB * 2.3; cust({ g -> val k = sin(clamp(q / .95) * PI).coerceAtLeast(0.0); g.add { g.alpha = .5 * k; g.img(glow(0xFFB446), b.cx - pw, -300, pw * 2, GY + 420); g.alpha = .55 * k; g.img(glow(ZLATO_L), b.cx - pw * .4, -300, pw * .8, GY + 420) } }, back = true) { dt -> q += dt; q < .95 }
    }
}
