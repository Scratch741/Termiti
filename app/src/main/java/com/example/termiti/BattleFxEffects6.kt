package com.example.termiti

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ============================================================
// BattleFxEffects6.kt – Hydra (vlastní animace) a tiky aur na začátku tahu
// (Cech stavitelů, Polní tábor, Krvavý měsíc, Mor).
// ============================================================

/**
 * Hydra: před cílem se rozlije bažinatá tůň a vynoří se z ní jeden mohutný šupinatý tvor (`fx_hydra_telo`)
 * se třemi krky z ramen (`fx_hydra1..3`). Krky se zakývají, jeden po druhém se napřáhnou a zakousnou
 * do stavby (tělo se s každým kousnutím pohne dopředu), pak se celá hydra stáhne zpátky pod hladinu.
 * Krk se ohýbá na síti: pata zůstává nehybně schovaná v ramenou, otáčí a natahuje se až část nad ní.
 * Pod hladinou se sprity oříznou.
 */
internal fun BattleFx.hydraNecks() {
    val b = target; val d = dir; val sc = (b.s / 200.0).coerceIn(.8, 1.3)
    val bx = b.cx - d * b.s * .8                       // ramena hydry mezi útočníkem a cílem
    val hits = List(3) { i -> b.spot(.3, .7, .25 + i * .15, .38 + i * .15) }
    val strike = doubleArrayOf(.85, 1.2, 1.55)         // kdy který krk kousne
    // pata krku (u) a tlama (v) v souřadnicích spritu 0..1, výška krku a rozestup kořenů v ramenou
    val baseU = doubleArrayOf(.335, .318, .393); val mouthV = doubleArrayOf(.148, .132, .106)
    val hgt = doubleArrayOf(205.0, 255.0, 228.0); val off = doubleArrayOf(-58.0, -18.0, 22.0)
    // tělo: šířka, výška, kolik ho kouká nad hladinu; ramena (přední část) jsou u bx
    val tb = I.hydraTelo; val bw = 430.0 * sc; val bh = bw * tb.h / tb.w; val vis = .62
    val E = 2.75; var t = 0.0; var n = 0; dimTo = .34
    val l = light(bx, GY - 60, 420, .0, 0x8CE646)
    snd(FxSnd.VODA, .7); at(.3) { snd(FxSnd.TEMNY, .55) }
    fun rise() = eo(clamp((t - .1) / .55)) * (1 - clamp((t - 2.15) / .5).let { it * it })
    /** Výpad těla dopředu při kousnutích. */
    fun surge() = (0..2).sumOf { i -> val q = t - strike[i]; if (q < 0) 0.0 else if (q < .12) eo(q / .12) else 1 - eo(clamp((q - .12) / .5)) } * 14
    fun lift(h: Double) = (1 - rise()) * h
    val rootY = GY + 12 - bh * vis + bh * .3           // horní obrys ramen
    // Poloha krku i: pata (px, py), natočení r, rozměry spritu (w, h)
    class Pose(val px: Double, val py: Double, val r: Double, val w: Double, val h: Double, val k: Double, val mx: Double, val my: Double)
    fun pose(i: Int): Pose {
        val im = I.hydra[i]; val h = hgt[i] * sc; val w = im.w * h / im.h
        val p0x = bx + d * (off[i] + surge()); val p0y = rootY + 26 + lift(bh * vis + h * .95)
        val q = t - strike[i]
        val idle = -.05 + sin(t * 2.3 + i * 1.9) * .05
        val wind = if (q in -.3..0.0) -.2 * sin((q + .3) / .3 * PI / 2) else 0.0          // napřáhnutí dozadu
        val lunge = when { q < 0 -> 0.0; q < .12 -> eo(q / .12); q < .22 -> 1.0; else -> 1 - eo(clamp((q - .22) / .4)) }
        // kousnutí: krk se natočí a natáhne (pata zůstává v ramenou), aby tlama trefila bod zásahu
        val mx = w * (.99 - baseU[i]); val my = -h * (1 - mouthV[i])
        val tx = d * (hits[i].x - p0x); val ty = hits[i].y - p0y
        val rb = atan2(ty, tx) - atan2(my, mx); val k = (hypot(tx, ty) / hypot(mx, my)).coerceIn(.75, 1.7)
        val sx = lerp(1.0, k, lunge)
        // když natažení nestačí, pata se posune jen málo (zůstane u těla)
        val rest = (1 - k * hypot(mx, my) / hypot(tx, ty)).coerceIn(0.0, .18)
        val r = lerp(idle + wind, rb, lunge) + (if (q in .12..0.3) sin(q * 90) * .03 else 0.0)
        return Pose(p0x, p0y, r, w, h, sx, (hits[i].x - p0x) * rest * lunge, (hits[i].y - p0y) * rest * lunge)
    }
    val nx = 4; val ny = 16; val mesh = FloatArray((nx + 1) * (ny + 1) * 2)
    fun neck(g: G, i: Int) {
        val p = pose(i); var n = 0
        for (row in 0..ny) for (c in 0..nx) {
            val v = row / ny.toDouble(); val e = clamp((1 - v - .16) / .34); val s = e * e * (3 - 2 * e)      // 0 = pata, 1 = volná část krku
            val x = d * (c / nx.toDouble() - baseU[i]) * p.w; val y = -(1 - v) * p.h; val k = lerp(1.0, p.k, s); val a = p.r * s
            mesh[n++] = (p.px + p.mx * s + (x * kotlin.math.cos(a) - y * sin(a)) * k).toFloat(); mesh[n++] = (p.py + p.my * s + (x * sin(a) + y * kotlin.math.cos(a)) * k).toFloat()
        }
        g.mesh(I.hydra[i], nx, ny, mesh)
    }
    val order = intArrayOf(0, 1, 2)                    // vzdálenější krk vzadu
    cust({ g ->
        val pool = eo(clamp(t / .35)) * clamp((E - t) / .35); val ri = rise()
        val cx = bx - d * bw * .38                      // střed těla za rameny
        if (pool > 0) {
            g.alpha = pool; g.blit(I.louze, cx, GY + 10, (bw * 1.24 + 90) * pool, 70 * pool)
            g.add { g.alpha = .35 * pool; g.blit(glow(0x8CE646), cx, GY, (bw + 160) * pool, 90 * pool) }
        }
        g.c.save(); g.c.clipRect((-W).toFloat(), -4000f, (2 * W).toFloat(), (GY + 12).toFloat())
        if (ri > 0) {
            g.alpha = clamp(ri * 3)
            for (i in order) neck(g, i)
            // tělo přes paty krků: ramena (pravý okraj spritu) u bx
            val by = GY + 12 - bh * vis + lift(bh * vis + 20) + sin(t * 2.1) * 3
            g.at(bx + d * surge() * .6, by, 0.0, d < 0) { g.img(tb, -bw * .9, 0.0, bw, bh) }
        }
        g.c.restore(); g.alpha = 1.0
        // vlnky na hladině kolem těla
        if (pool > 0) for (i in 0..2) { val x = cx + d * (i - 1) * bw * .3; val k = ((t * 1.3 + i * .37) % 1.0)
            g.alpha = (1 - k) * .55 * pool; g.at(x, GY + 10, sy = .22) { g.arc(0, 0, 40 + 90 * k, 0.0, 2 * PI, 0xA9D46A, 3 * (1 - k) + 1) } }
        g.alpha = 1.0
    }) { dt ->
        t += dt
        l.i = .4 * clamp(t / .4) * clamp((E - t) / .5)
        val cx = bx - d * bw * .38
        if (t < 2.2 && R() < dt * 18) smoke(cx + rnd(-bw * .5, bw * .5), GY + 4, rnd(-20, 20), rnd(-50, -20), 26, rnd(70, 110), rnd(.8, 1.3), .45, I.green, ay = -8)
        if (t < 2.4 && R() < dt * 22) spark(cx + rnd(-bw * .5, bw * .5), GY + 6, rnd(-30, 30), rnd(-160, -60), pickC(0x8CE646, 0x5A8A34), rnd(.3, .6), 500, rnd(2, 4))   // cákance
        if (t in .1..0.6 && R() < dt * 40) spark(cx + rnd(-bw * .45, bw * .45), GY + 4, rnd(-60, 60), rnd(-320, -140), pickC(0xA9D46A, 0x5A8A34), rnd(.4, .8), 600, rnd(2, 5))   // voda z vynořování
        if (n < 3 && t >= strike[n] + .12) {
            val p = hits[n]; n++; val m = n
            snd(FxSnd.SEK, .55); snd(FxSnd.KREV, .45); stop = .05; shake = max(shake, 6.0 + m); b.shake = 8.0
            repeat(18) { spark(p.x, p.y, -d * rnd(-60, 280), rnd(-240, 60), pickC(0x8CE646, 0xC8F08C, 0xE6FFB4), rnd(.3, .6)) }
            repeat(5) { smoke(p.x + rnd(-14, 14), p.y + rnd(-10, 10), rnd(-50, 50), rnd(-60, 10), 22, rnd(70, 110), rnd(.7, 1.2), .6, I.green, ay = -10) }
            val (u, v) = b.inv(p.x, p.y)
            gash(b, V(u - .04, v - .05), V(u + .03, v + .06), .02, 0.0, 1.4)
            if (m == 3) repeat(3) { val (sx, sy) = b.spot(.3, .7, .3, .85); scorch(b, sx, sy, if (b.wall) .45 else .3, slime, .01) }
            onHit(m / 3.0)
        }
        if (t > E - .4) dimTo = 0.0
        if (t > E) { l.dead = true; false } else true
    }
}

/** Tik Cechu stavitelů: zedník přiklepne kvádry na vlastní hradbu. */
internal fun BattleFx.masonsTick() { mason(true, 3) }

/** Tik Polního tábora: z tábora vyletí ohnivá salva na soupeře. */
internal fun BattleFx.campTick() { volley(7, true) }

/** Tik Krvavého měsíce: rudá záře a pulz nad vlastním hradem (útoky v tomto tahu silnější). */
/**
 * Krvavý měsíc: celé pozadí zrudne, za hrady vyjde krvavý měsíc ([BattleFx.sky]) a jeho rudý paprsek udeří
 * do soupeře. Měsíc pak zůstane nahoře a rozplyne se tam.
 */
internal fun BattleFx.bloodMoon() {
    val b = target; val hitY = GY - b.s * .5; var t = 0.0; val H1 = 1.45; val E = 3.0; dimTo = .25; skyTo = 1.0; moonSide = -dir
    if (sky < .05) moonUp = 0.0
    val l = light(b.cx, hitY, 480, 0, 0xFF3A1E)
    cust({ g ->
        val k = clamp((t - H1 + .22) / .2) * clamp((H1 + .55 - t) / .4)
        if (k > 0) {
            val dx = b.cx - moonX; val dy = hitY - moonY; val len = kotlin.math.hypot(dx, dy); val a = kotlin.math.atan2(dy, dx)
            g.add { g.at(moonX, moonY, a) {
                g.alpha = .55 * k; g.img(glow(0xFF2A14), -60.0, -85.0, len + 170, 170.0)
                g.alpha = .75 * k; g.img(glow(0xFF8250), -20.0, -26.0, len + 60, 52.0)
            } }
        }
    }) { dt ->
        t += dt; l.i = if (t < H1) .25 * clamp(t / 1.0) else max(0.0, l.i - dt * .8)
        // Rudý popel stoupá po celém bojišti
        if (t < 2.4 && R() < dt * 34) spark(rnd(0, W), GY + rnd(-20, 30), rnd(-30, 30), rnd(-190, -70), pickC(0xFF4628, 0xFF8C46), rnd(.8, 1.5), 0)
        if (t > 2.35) { dimTo = 0.0; skyTo = 0.0 }
        if (t > E) { l.dead = true; false } else true
    }
    at(H1) {
        snd(FxSnd.TEZKY, .8); stop = .06; shake = max(shake, 13.0); b.shake = 14.0; l.i = 1.4; flash = .06; flashC = 0xFF3C1E
        repeat(9) { spr(pick(I.bloodFire), b.cx + rnd(-50, 50), hitY + rnd(-40, 40), rnd(50, 80), rnd(150, 220), rnd(.5, .8), rnd(-160, 160), rnd(-140, 60), drag = 1.4, add = R() < .5, al = .6, vr = rnd(-3, 3), fi = .1) }
        repeat(26) { val a = rnd(0, 2 * PI); spark(b.cx, hitY, cos(a) * rnd(90, 420), sin(a) * rnd(90, 380), pickC(0xFF4628, 0xFFA05A)) }
        repeat(3) { val (q, z) = b.surf(); crack(b, q, z, if (b.wall) .6 else .32) }
        onHit(1.0)
    }
}

internal fun BattleFx.moonTick() {
    val s = src(); val x = s.cx; val y = GY - s.s * .9; var t = 0.0; val E = 1.6; dimTo = .2; skyTo = .85; moonSide = -dir; moonUp = 1.0   // měsíc se rozsvítí rovnou nahoře
    val l = light(x, y, 360, 0, 0xFF2A2A)
    snd(FxSnd.TEMNY, .55)
    cust({ g ->
        val k = clamp(t / .35) * clamp((E - t) / .4)
        g.add {
            g.alpha = .55 * k; g.blit(glow(0xE0303F), x, y - 40, 230 * (.8 + .2 * k))
            for (i in 0..2) { val q = ((t - i * .18) / .8); if (q in 0.0..1.0) { g.alpha = (1 - q) * .7 * k; g.arc(x, y - 40, 40 + 150 * q, 0.0, 2 * PI, 0xFF5A5A, 5 * (1 - q) + 1) } }
        }
    }) { dt ->
        t += dt; l.i = .45 * clamp(t / .3) * clamp((E - t) / .4)
        if (R() < dt * 30) { val a = rnd(0, 2 * PI); spark(x + cos(a) * 60, y - 40 + sin(a) * 40, cos(a) * 60, rnd(-120, -30), pickC(0xFF4646, 0xFF9696), rnd(.4, .8), 0) }
        if (t > E - .5) { dimTo = 0.0; skyTo = 0.0 }
        if (t > E) { l.dead = true; false } else true
    }
}

/** Tik Kletby cen (oranžově) a Prokletí (fialově): nad hradem oběti se roztočí vír a rozprsknou se jiskry. */
internal fun BattleFx.priceTick(c1: Int = 0xFF8C28, c2: Int = 0xFFC850) {
    val b = target; val c = V(b.cx, GY - b.s * .9); var t = 0.0; val E = 1.3
    snd(FxSnd.TEMNY, .4); at(.2) { snd(FxSnd.KOV, .5) }
    cust({ g -> val k = clamp(t / .2) * clamp((E - t) / .4); g.add { g.alpha = .55 * k; g.blit(glow(c1), c.x, c.y, 160) }; g.alpha = k; g.blit(I.swirl[1], c.x, c.y, 110, 110, T * 6) }) { dt ->
        t += dt
        if (t < .9 && R() < dt * 30) spark(c.x + rnd(-60, 60), c.y + rnd(-30, 30), rnd(-80, 80), rnd(-160, -40), pickC(c2, c1), rnd(.4, .7), 300)
        t < E
    }
}

/** Zahrání Pijavice: přízrak z karty připlave vzduchem k soupeřovu hradu, zakousne se a vleze dovnitř. Saje až tik ([leechTick]). */
internal fun BattleFx.leechThrow() {
    val b = if (dir > 0) ec else pc; val s = src(); val d = dir; val im = I.pijavice
    val (u, v) = b.surf(.4, .6, .35, .6); val (x1, y1) = b.P(u, v); val x0 = s.cx + d * 70; val y0 = GY - s.s * .66
    val F = .85; val E = 2.2; val w = 235.0; val h = w * im.h / im.w
    val mu = .9; val mv = .3; val face = .42                       // tlama v obrázku a natočení, při kterém tělo míří po dráze
    var t = 0.0; var x = x0; var y = y0; var rot = face; var hit = false; dimTo = .25; val l = light(x, y, 240, .4, 0x4FB4FF)
    // vlní se od hlavy k ocasu: tlama drží, ocas švihá nejvíc
    fun body(g: G, amp: Double, speed: Double) = g.wave(im, -w * mu, -h * mv, w, h) { q -> val k = clamp((mu - q) / mu); amp * k * sin(t * speed + q * 7) }
    cust({ g ->
        if (t < F) {
            g.add { g.alpha = .4 * clamp(t * 8); g.blit(glow(0x3C96FF), x, y, 150) }
            g.at(x, y, rot, d < 0) { g.alpha = clamp(t * 8); body(g, 17.0, 15.0) }
        } else {
            val a = t - F; val splat = .22 * exp(-a * 9) * cos(a * 26); val pulse = .05 * sin(a * 11); val k = clamp((E - t) / .5); val z = .25 + .75 * k
            g.at(x1, y1, face + .08 * sin(a * 6), d < 0, (1 + pulse - splat) * z, (1 - pulse + splat) * z) { g.alpha = k; body(g, 13.0, 11.0) }
            g.add { g.alpha = .5 * k * (.7 + .3 * sin(a * 11)); g.blit(glow(0xFF3040), x1, y1, 100); g.alpha = .3 * k; g.blit(glow(0x3C96FF), x1, y1, 170) }
        }
    }) { dt ->
        t += dt
        if (t < F) {
            val e = t / F; val q = e * e * (3 - 2 * e); val px = x; val py = y
            x = lerp(x0, x1, q); y = lerp(y0, y1, q) - 110 * 4 * q * (1 - q); l.x = x; l.y = y
            // hlava míří tam, kam letí
            if (dt > 0 && q > .02) rot += (face + atan2(y - py, abs(x - px) + .01).coerceIn(-.7, .8) - rot) * clamp(dt * 9)
            if (R() < dt * 34) spark(x - d * rnd(20, 90), y + rnd(-14, 24), -d * rnd(10, 60), rnd(-20, 30), pickC(0x5AC8FF, 0xFF4650), .5, 60, 1.8)
        } else {
            if (!hit) {
                hit = true; snd(FxSnd.KREV, .7); l.x = x1; l.y = y1; b.shake = 6.0; shake = max(shake, 4.0)
                repeat(22) { spark(x1, y1, rnd(-240, 240), rnd(-280, 60), pickC(0xC81E2D, 0x64C8FF), rnd(.3, .7)) }; repeat(2) { spr(pick(I.blood), x1, y1, 50, 130, .5) }
            }
            if (t < E - .5 && R() < dt * 16) spark(x1 + rnd(-10, 10), y1, rnd(-8, 8), rnd(10, 50), 0xC81E2D, rnd(.5, .9), 200, rnd(2, 3.5), 1.5)
            l.i = .45 * clamp((E - t) / .5)
        }
        if (t > E - .5) dimTo = 0.0
        if (t < E) true else { l.dead = true; false }
    }
}

/** Tik Pijavice: z hradu oběti se vysají rudé kapky krve a obloukem odletí k hradu toho, kdo kletbu seslal. */
internal fun BattleFx.leechTick() {
    val b = target; val s = src(); dimTo = .25
    val l = light(b.cx, GY - b.s * .5, 260, .55, 0xFF2A3C, 1.4)
    snd(FxSnd.KREV, .6); b.shake = 4.0; onHit(1.0)
    for (i in 0..5) at(.1 + i * .08) {
        val (x0, y0) = b.spot(.3, .7, .3, .7); val x1 = s.cx + rnd(-30, 30); val y1 = GY - s.s * .5 + rnd(-30, 30)
        var t = 0.0; val F = .7; val bow = rnd(90, 170); var x = x0; var y = y0
        cust({ g -> g.add { g.alpha = .75; g.blit(glow(0xFF3040), x, y, 46); g.alpha = 1.0; g.blit(glow(0xFFC8C8), x, y, 12) } }) { dt ->
            t += dt; val e = clamp(t / F); x = lerp(x0, x1, e); y = lerp(y0, y1, e) - bow * 4 * e * (1 - e)
            if (R() < dt * 30) spark(x, y, rnd(-20, 20), rnd(-10, 30), 0xC81E2D, rnd(.3, .5))
            if (e >= 1) { if (i == 5) onHeal(); repeat(4) { spark(x1, y1, rnd(-80, 80), rnd(-120, 0), 0xFF5060, rnd(.3, .5)) }; false } else true
        }
    }
    at(1.3) { dimTo = 0.0; l.dead = true }
}

/** Tik Moru: nad hradem oběti se valí jedovatý dým, krysy a slizké skvrny; hrad sebou škubne. */
internal fun BattleFx.plagueTick() {
    val b = target; var t = 0.0; val E = 1.8; var hit = false; dimTo = .28
    val c = b.spot(.4, .6, .35, .55); val l = light(c.x, c.y, 300, 0, 0x78FF3C)
    snd(FxSnd.KRYSY, .5); at(.1) { snd(FxSnd.TEMNY, .4) }
    cust({ _ -> }) { dt ->
        t += dt; l.i = .38 * clamp(t / .3) * clamp((E - t) / .5)
        if (t < 1.2 && R() < dt * 22) { val (q, w) = b.spot(.2, .8, .2, .85); smoke(q, w, rnd(-16, 16), rnd(-70, -25), 24, rnd(90, 140), rnd(1, 1.7), .65, I.green, ay = -10) }
        if (t < 1.2 && R() < dt * 26) { val (q, w) = b.spot(.25, .75, .3, .9); spark(q, w, rnd(-10, 10), rnd(20, 70), 0x8CFF50, rnd(.6, 1), 200, rnd(2, 4), 1.5) }
        if (!hit && t > .55) { hit = true; b.shake = 6.0; shake = max(shake, 4.0); repeat(3) { val (sx, sy) = b.spot(.25, .75, .3, .85); scorch(b, sx, sy, if (b.wall) .4 else .26, slime, .01) }; onHit(1.0) }
        if (t > E - .4) dimTo = 0.0
        if (t > E) { l.dead = true; false } else true
    }
}

/** Tik Krvácení: z hradu oběti stékají rudé kapky a stříká krev (hrad −N). */
internal fun BattleFx.bleedTick() {
    val b = target; var t = 0.0; val E = 1.6; var hit = false; dimTo = .25
    val c = b.spot(.4, .6, .35, .55); val l = light(c.x, c.y, 280, 0, 0xFF2A2A)
    snd(FxSnd.KREV, .7); at(.15) { snd(FxSnd.TEMNY, .35) }
    cust({ _ -> }) { dt ->
        t += dt; l.i = .4 * clamp(t / .3) * clamp((E - t) / .5)
        if (t < 1.1 && R() < dt * 30) { val (q, w) = b.spot(.2, .8, .15, .7); spark(q, w, rnd(-12, 12), rnd(40, 120), pickC(0xC81E28, 0xFF5050), rnd(.5, .9), 260, rnd(2, 4), 1.5) }
        if (!hit && t > .45) { hit = true; b.shake = 5.0; shake = max(shake, 3.0); repeat(3) { val (sx, sy) = b.spot(.25, .75, .3, .85); scorch(b, sx, sy, if (b.wall) .4 else .26, I.blood[(0..3).random()], .01) }; onHit(1.0) }
        if (t > E - .4) dimTo = 0.0
        if (t > E) { l.dead = true; false } else true
    }
}

/** Očista: nad oběma hrady se rozzáří bílomodré kruhy a rozpustí se v jiskrách (zrušená aura). */
internal fun BattleFx.cleanse() {
    var t = 0.0; val E = 1.5; dimTo = .2
    val pts = listOf(pc, ec).map { V(it.cx, GY - it.s * .75) }
    snd(FxSnd.KOUZLO, .7); at(.25) { snd(FxSnd.ZVON, .45) }
    cust({ g ->
        val k = clamp(t / .3) * clamp((E - t) / .4)
        g.add {
            for (p in pts) {
                g.alpha = .45 * k; g.blit(glow(0xBFE8FF), p.x, p.y, 200)
                for (i in 0..1) { val q = ((t - .15 - i * .25) / .9); if (q in 0.0..1.0) { g.alpha = (1 - q) * .8 * k; g.arc(p.x, p.y, 30 + 140 * q, 0.0, 2 * PI, 0xE6F6FF, 4 * (1 - q) + 1) } }
            }
        }
    }) { dt ->
        t += dt
        for (p in pts) if (R() < dt * 26) { val a = rnd(0, 2 * PI); spark(p.x + cos(a) * 70, p.y + sin(a) * 50, cos(a) * 40, rnd(-140, -40), pickC(0xE6F6FF, 0x9AD2FF), rnd(.4, .8), 0) }
        if (t > E - .3) dimTo = 0.0
        t < E
    }
}

/** Tik Strážního ohně: na cimbuří vlastního hradu vzplanou signální koše, hrad se oranžově rozzáří. */
internal fun BattleFx.bonfireTick() {
    val s = src(); var t = 0.0; val E = 1.4; dimTo = .2
    val l = light(s.cx, GY - s.s, 320, 0, 0xFF8C32); snd(FxSnd.OHEN, .55)
    cust({ _ -> }) { dt ->
        t += dt; l.i = .5 * clamp(t / .3) * clamp((E - t) / .5)
        if (t < 1.0 && R() < dt * 30) { val (x, y) = s.spot(.15, .85, .02, .2); flame(x, y, rnd(36, 62)) }
        if (t < 1.0 && R() < dt * 20) { val (x, y) = s.spot(.2, .8, .0, .15); spark(x, y, rnd(-30, 30), rnd(-160, -60), pickC(0xFFB450, 0xFFE6A0), rnd(.4, .8), -40) }
        if (t > E - .3) dimTo = 0.0
        if (t > E) { l.dead = true; false } else true
    }
}

/** Tik Kovárny: před vlastním hradem zabuší kladívko do kovadliny. */
internal fun BattleFx.forgeTick() { val s = src(); anvil(s.cx + dir * s.s * .55, 150.0, doubleArrayOf(.4, .75, 1.1), 1.55, .5) }

/** Tik Hvězdné observatoře: nad vlastním hradem se rozblikají hvězdy. */
internal fun BattleFx.observatoryTick() {
    val s = src(); val x = s.cx; val y = GY - s.s * 1.25; var t = 0.0; val E = 1.3; snd(FxSnd.KRYSTAL, .5)
    cust({ g -> val k = clamp(t / .3) * clamp((E - t) / .4)
        g.add { for (i in 0 until 12) { val a = i * 2.39; val r = 30 + (i * 29) % 100; val tw = .5 + .5 * sin(T * 7 + i); g.alpha = k * tw; g.blit(glow(if (i % 3 == 0) 0xFFE6A0 else 0xB4C8FF), x + cos(a) * r, y + sin(a) * r * .5, 12 + 10 * tw) } } }) { dt -> t += dt; t < E }
}

/** Tik Propadliny: hradby oběti se otřesou a kus se propadne (prach, praskliny). */
internal fun BattleFx.sinkholeTick() {
    val b = target; var t = 0.0; val E = 1.3; var hit = false; snd(FxSnd.TEZKY, .55); at(.15) { snd(FxSnd.KAMEN, .5) }
    val l = light(b.cx, GY - 30, 280, 0, 0xB43CB4)
    cust({ _ -> }) { dt ->
        t += dt; l.i = .4 * clamp(t / .3) * clamp((E - t) / .5); b.shake = max(b.shake, 5 * clamp((.8 - t) / .8))
        if (t < .9 && R() < dt * 16) dust(b.cx + rnd(-b.s * .5, b.s * .5), GY - 2, 1, .8)
        if (!hit && t > .35) { hit = true; shake = max(shake, 5.0); repeat(2) { val (u, v) = b.surf(.25, .75, .5, .9); crack(b, u, v, if (b.wall) .5 else .3, 3.0) }; repeat(10) { stone(b.cx + rnd(-60, 60), GY - rnd(10, 60), rnd(-160, 160), rnd(-260, -60), rnd(3, 9)) }; onHit(1.0) }
        if (t > E) { l.dead = true; false } else true
    }
}

/** Tik Ochromení: kolem hradu oběti se zatočí modré runy (jeho útoky jsou v tomto tahu slabší). Rozbahněná cesta: totéž v barvě bahna. */
internal fun BattleFx.crippleTick(halo: Int = 0x5A8CFF, rune: Int = 0xC8DCFF) {
    val b = target; val x = b.cx; val y = GY - b.s * .8; var t = 0.0; val E = 1.3; snd(FxSnd.KOV, .45); at(.15) { snd(FxSnd.TEMNY, .4) }
    cust({ g -> val k = clamp(t / .3) * clamp((E - t) / .4)
        g.add { g.alpha = .4 * k; g.blit(glow(halo), x, y, 200); for (i in 0 until 10) { val a = i / 10.0 * FX_TAU + t * 2.5; g.alpha = k; g.blit(glow(rune), x + cos(a) * 100, y + sin(a) * 30, 16) } } }) { dt -> t += dt; t < E }
}

/**
 * Tik Strážních věží: z věží (hradby) sesílatele vyletí salva šípů na počítadlo útoku oběti
 * ([victimIsPlayer]); prvních [n] zásahů postupně ubere útok ([onHit] = dopad žetonu, viz BattleFxHost.holdRes).
 */
internal fun BattleFx.watchTick(victimIsPlayer: Boolean, n: Int, onHit: () -> Unit) {
    val s = target; val k0 = (if (victimIsPlayer) 0 else 4) + 1
    val z = tiles[k0] ?: FxTile(if (victimIsPlayer) 40.0 + 92 else W - 400 + 92, 14.0, 84.0, 66.0).also { tiles[k0] = it }
    val cx = z.x + z.w / 2; val cy = z.y + z.h / 2; val cnt = max(n, 3).coerceAtMost(6)
    snd(FxSnd.SVIST, .8)
    for (i in 0 until cnt) at(.04 + i * .13) {
        val x0 = s.cx + rnd(-.35, .35) * s.s; val y0 = GY - s.s * rnd(.55, .8); val x1 = cx + rnd(-.3, .3) * z.w; val y1 = cy + rnd(-.15, .25) * z.h
        val TF = rnd(.55, .65); val ap = rnd(110, 170); val len = 70.0; var t = 0.0; var x = x0; var y = y0; var r = 0.0
        val tx = DoubleArray(6) { x0 }; val ty = DoubleArray(6) { y0 }
        if (i % 2 == 0) snd(FxSnd.SVIST, .5)
        cust({ g ->
            g.add { g.alpha = .22; g.line(tx[0], ty[0], x, y, 0xE1D7C8, 1.6) }
            g.alpha = 1.0; g.at(x, y, r) { g.img(I.sip, -len * .9, -len * .055, len * .94, len * .11) }
        }) { dt ->
            t += dt; val e = clamp(t / TF); val px = x; val py = y; x = lerp(x0, x1, e); y = lerp(y0, y1, e) - ap * 4 * e * (1 - e); if (x != px || y != py) r = atan2(y - py, x - px)
            for (q in 0 until 5) { tx[q] = tx[q + 1]; ty[q] = ty[q + 1] }; tx[5] = px; ty[5] = py
            if (e < 1) true else {
                snd(FxSnd.SIP, rnd(.6, .9)); z.sh = max(z.sh, 7.0); z.gl = .7; z.gc = 0xFF3A28; z.crack = max(z.crack, .5)
                repeat(8) { spark(x1, y1, -cos(r) * rnd(40, 220) + rnd(-80, 80), rnd(-180, 30), pickC(0xEBDCBE, 0xFF5A3C), rnd(.2, .45), w = rnd(1, 2)) }
                if (i < n) onHit()
                false
            }
        }
    }
}
