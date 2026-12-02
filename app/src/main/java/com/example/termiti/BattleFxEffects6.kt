package com.example.termiti

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ============================================================
// BattleFxEffects6.kt – Hydra (vlastní animace) a tiky aur na začátku tahu
// (Cech stavitelů, Polní tábor, Krvavý měsíc, Mor).
// ============================================================

/**
 * Hydra: před cílem se rozlije bažinatá tůň, vynoří se z ní tři šupinaté krky a jeden po druhém
 * se zakousnou do stavby (jed a zelené jiskry), pak se stáhnou zpátky pod hladinu.
 */
internal fun BattleFx.hydraNecks() {
    val b = target; val d = dir; val sc = b.s
    val bx = b.cx - d * sc * .62                       // tůň mezi útočníkem a cílem
    val hits = List(3) { i -> b.spot(.32, .68, .3 + i * .12, .42 + i * .12) }
    val strike = doubleArrayOf(.75, 1.0, 1.25)         // kdy který krk kousne
    val E = 2.4; var t = 0.0; var n = 0; dimTo = .32
    val l = light(bx, GY - 40, 340, .0, 0x8CE646)
    snd(FxSnd.VODA, .7); at(.35) { snd(FxSnd.TEMNY, .5) }
    // Jeden krk: kořen v tůni, hlava buď houpe nad tůní, nebo vystřelí k bodu zásahu
    fun neck(i: Int, g: G, al: Double) {
        val rise = eo(clamp((t - .15 - i * .08) / .45)) * (1 - eo(clamp((t - 1.85 - i * .06) / .45)))
        if (rise <= 0) return
        val rootX = bx + (i - 1) * 34.0 * d; val rootY = GY + 6
        val idleX = rootX + d * (30 + i * 18) + sin(t * 3 + i * 2.1) * 14; val idleY = GY - (150 + i * 46) * rise
        val q = (t - strike[i]); val lunge = if (q < 0) 0.0 else if (q < .14) eo(q / .14) else 1 - clamp((q - .14) / .35)
        val hx = lerp(idleX, hits[i].x - d * 26, lunge); val hy = lerp(idleY, hits[i].y, lunge)
        // Krk jako zakřivená řada článků od kořene k hlavě (tloušťka ubývá)
        val segs = 14
        var px = rootX; var py = rootY
        for (k in 1..segs) {
            val f = k.toDouble() / segs
            val cx = lerp(rootX, hx, f) - d * sin(f * PI) * (40 + 30 * (1 - lunge)) * rise
            val cy = lerp(rootY, hy, f) - sin(f * PI) * 30 * rise
            val wdt = (34 - 18 * f) * (.6 + .4 * rise)
            g.alpha = al; g.line(px, py, cx, cy, 0x1F3D18, wdt + 4)
            g.line(px, py, cx, cy, if (k % 2 == 0) 0x3E6B26 else 0x4A7A2C, wdt)
            g.alpha = al * .55; g.line(px, py + wdt * .2, cx, cy + wdt * .2, 0xA9C46A, wdt * .28)     // světlejší břicho
            px = cx; py = cy
        }
        // Hlava: protáhlý ovál, čelist se při kousnutí otevře, žluté oko a ostny
        val open = if (q in -.12..0.14) .6 else .15
        g.alpha = al
        g.at(hx, hy, if (lunge > .1) 0.0 else -.25 * d, d < 0) {
            g.oval(-6, 6 * open + 4, 40, 11 + 12 * open, 0x2B4F1E)                  // dolní čelist
            g.oval(0, -4, 46, 17, 0x3E6B26)                                          // lebka
            g.oval(14, -8, 22, 8, 0x5A8A34)
            for (s in 0..3) g.line(-30.0 + s * 12, -16.0, -38.0 + s * 12, -32.0 - s % 2 * 6, 0x1F3D18, 4.0)   // ostny
            g.line(30.0, 2.0, 44.0, 6 + 10 * open, 0xF0EAD0, 2.5); g.line(20.0, 2.0, 30.0, 8 + 10 * open, 0xF0EAD0, 2.5)  // zuby
            g.add { g.alpha = al * .9; g.blit(glow(0xE6D23C), 10, -10, 16); g.alpha = al; g.oval(10, -10, 3.5, 2.5, 0xFFF0A0) }
        }
    }
    cust({ g ->
        val pool = eo(clamp(t / .35)) * clamp((E - t) / .35)
        if (pool > 0) {
            g.alpha = .85 * pool; g.oval(bx, GY + 10, 150 * pool, 22 * pool, 0x14260E)
            g.alpha = .5 * pool; g.oval(bx, GY + 8, 118 * pool, 14 * pool, 0x3F6B22)
            g.add { g.alpha = .35 * pool; g.blit(glow(0x8CE646), bx, GY, 260 * pool, 70 * pool) }
        }
        val al = clamp(t * 6) * clamp((E - t) / .3)
        for (i in 0..2) neck(i, g, al)
    }) { dt ->
        t += dt
        l.i = .35 * clamp(t / .4) * clamp((E - t) / .5)
        if (t < 1.9 && R() < dt * 14) smoke(bx + rnd(-110, 110), GY + 4, rnd(-20, 20), rnd(-50, -20), 26, rnd(70, 110), rnd(.8, 1.3), .45, I.green, ay = -8)
        if (n < 3 && t >= strike[n] + .14) {
            val p = hits[n]; n++; val m = n
            snd(FxSnd.SEK, .55); snd(FxSnd.KREV, .45); stop = .04; shake = max(shake, 6.0 + m); b.shake = 8.0
            repeat(16) { spark(p.x, p.y, -d * rnd(-60, 280), rnd(-240, 60), pickC(0x8CE646, 0xC8F08C, 0xE6FFB4), rnd(.3, .6)) }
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
internal fun BattleFx.moonTick() {
    val s = src(); val x = s.cx; val y = GY - s.s * .9; var t = 0.0; val E = 1.3; dimTo = .25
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
        if (t > E - .3) dimTo = 0.0
        if (t > E) { l.dead = true; false } else true
    }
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
