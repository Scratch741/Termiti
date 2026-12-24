package com.example.termiti

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects7.kt – karty podporující aury a kletby (188–195). Každá má vlastní předmět:
// kuši a vytrženou duši, prapor, runový kámen, prokletou bránu, knihu kleteb a kruh menhirů.
// ============================================================

private const val VIOLET = 0xA050FF
private const val VIOLET_L = 0xDCB4FF
private const val RUNE = 0x46B4FF
private const val RUNE_L = 0xBEE6FF

/** Zhaslé runy: z obrázku zůstane jen šeď kamene (modré světlo leží mimo červený kanál). */
private fun Spr.unlit() = matrix(.95f, .1f, 0f, 0f, 0f, .9f, .1f, 0f, 0f, 0f, .88f, .1f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)

/**
 * Lovec duší: kuše se natáhne fialovým světlem a vystřelí, šíp se zabodne do soupeřova hradu a na přízračném
 * řetězu z něj vytrhne duši. Ta se vzpírá, pak ji kuše přitáhne a pohltí.
 */
internal fun BattleFx.soulHunter() {
    val b = target; val s = src(); val d = dir; val gx = s.cx + d * 40; val gy = GY - s.s * .62
    val (u, v) = b.surf(.42, .58, .32, .52); val (x1, y1) = b.P(u, v); val an = atan2(y1 - gy, (x1 - gx) * d)
    val w = 230.0; val h = w * I.kuse.h / I.kuse.w; val A = .7; val F = .2; val H = A + F; val P0 = H + .75; val P1 = P0 + .7; val E = P1 + .45
    var age = 0.0; var fired = false; var hit = false; var eaten = false; dimTo = .5; val l = light(gx, gy, 300, 0, VIOLET)
    val mx = gx + d * cos(an) * w * .4; val my = gy + sin(an) * w * .4
    // duše: vyleze z rány směrem ke střelci, trhá sebou, pak je přitažena
    fun soul(): V {
        val out = eo(clamp((age - H) / .5)); val q = clamp((age - P0) / (P1 - P0)).pow(2.2); val fight = out * (1 - q)
        val x = x1 - d * 95 * out + sin(age * 31) * 5 * fight; val y = y1 - 42 * out + sin(age * 9) * 9 * fight
        return V(lerp(x, mx, q), lerp(y, my, q) - sin(q * PI) * 46)
    }
    snd(FxSnd.TEMNY, .5); at(A - .02) { snd(FxSnd.SVIST); snd(FxSnd.DREVO, .7) }
    cust({ g ->
        val k = clamp(age / .22) * clamp((E - age) / .35); val rc = if (fired) exp(-(age - A) * 8) else 0.0; val pull = clamp((age - H) / .2) * clamp((P1 - age) / .1)
        g.add { g.alpha = .4 * k; g.blit(glow(VIOLET), gx, gy, w * 1.25) }
        g.alpha = k; g.at(gx - d * (16 * rc + 5 * pull * (1 + sin(age * 34)) + 22 * (1 - eo(clamp(age / .3)))), gy, 0.0, d < 0) { g.rot(an - .09 * rc); g.img(I.kuse, -w * .55, -h * .5, w, h) }
        // nabíjení: světlo se stahuje do hrotu
        if (!fired) { val c = clamp((age - .15) / (A - .15)); val r = lerp(90, 18, c); g.add { g.alpha = .8 * c; g.blit(glow(VIOLET_L), mx, my, 40 + 40 * c); g.alpha = .7 * c; g.arc(mx, my, r, T * 6, T * 6 + 4.2, VIOLET_L, 2.5) }
            g.alpha = k; g.at(gx, gy, 0.0, d < 0) { g.rot(an); g.img(I.sip, -w * .1 - 14 * c, -9, 128, 18) } }
        else if (age < H) { val q = clamp((age - A) / F); val x = lerp(mx, x1, q); val y = lerp(my, y1, q); g.at(x, y, 0.0, d < 0) { g.rot(an); g.alpha = 1.0; g.img(I.sip, -116, -9, 128, 18); g.add { g.alpha = .8; g.img(glow(VIOLET), -300, -13, 320, 26); g.alpha = .9; g.img(glow(VIOLET_L), -190, -5, 210, 10) } } }
        if (hit && !eaten) {
            val p = soul(); val out = eo(clamp((age - H) / .45)); val q = clamp((age - P0) / (P1 - P0)).pow(2.2)
            // řetěz z přízračných článků od kuše k duši
            val dx = p.x - mx; val dy = p.y - my; val n = (kotlin.math.hypot(dx, dy) / 15).toInt().coerceIn(4, 80); val sag = 26 * (1 - pull * .6)
            g.add { for (i in 0..n) { val t = i / n.toDouble(); val x = mx + dx * t; val y = my + dy * t + sin(t * PI) * sag + sin(t * 9 - age * 22) * 4; g.alpha = .8 * out * clamp((1 - q) * 4); g.blit(glow(if (i % 2 == 0) VIOLET_L else VIOLET), x, y, if (i % 2 == 0) 13 else 28) } }
            val z = 178.0 * lerp(.35, 1.0, out) * lerp(1.0, .3, q); val zh = z * I.duse.h / I.duse.w
            g.add { g.alpha = .5 * out; g.blit(glow(VIOLET), p.x, p.y, z * 1.25) }
            g.alpha = .92 * out; g.at(p.x, p.y, 0.0, d < 0, sx = 1 + .35 * q) { g.rot(-.16 * sin(age * 8) * (1 - q)); g.img(I.duse, -z * .32, -zh * .42, z, zh) }
            g.add { g.alpha = (.3 + .2 * sin(age * 17)) * out; g.at(p.x, p.y, 0.0, d < 0) { g.img(I.duse, -z * .32, -zh * .42, z, zh) } }
        }
    }) { dt ->
        age += dt; l.i = (if (age < A) clamp(age / A) * .6 else .4) * clamp((E - age) / .4)
        if (!fired && R() < dt * 45) { val a = rnd(0, FX_TAU); val r = rnd(60, 120); spark(mx + cos(a) * r, my + sin(a) * r, -cos(a) * r * 3, -sin(a) * r * 3, VIOLET_L, .3, 0, drag = 0) }
        if (!fired && age >= A) { fired = true; shake = max(shake, 5.0); repeat(12) { spark(mx, my, d * rnd(80, 420), rnd(-120, 100), VIOLET_L, rnd(.2, .45)) } }
        if (!hit && age >= H) {
            hit = true; stop = .06; shake = max(shake, 11.0); b.shake = 11.0; snd(FxSnd.KREV, .5); snd(FxSnd.TEZKY, .6); flash = .04; flashC = VIOLET
            b.stuck.add(FxStuck(u, v, atan2(y1 - gy, x1 - gx), 112.0, 3.5, false)); light(x1, y1, 340, 1.2, VIOLET, 3); spr(glow(VIOLET_L), x1, y1, 50, 260, .22, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(28) { val a = rnd(0, FX_TAU); val q = rnd(80, 480); spark(x1, y1, cos(a) * q, sin(a) * q - 60, pickC(0xB46EFF, VIOLET_L), rnd(.3, .7)) }
            repeat(12) { stone(x1, y1, -d * rnd(-80, 280), rnd(-320, 0), rnd(3, 9)) }; repeat(6) { smoke(x1, y1, -d * rnd(0, 80), rnd(-60, 10), 26, rnd(100, 150), rnd(.9, 1.4), .6, I.violetSmoke) }
            repeat(2) { crack(b, u, v, if (b.wall) .6 else .26) }; onHit(1.0); at(.12) { snd(FxSnd.KOUZLO, .7) }
        }
        if (hit && !eaten) { val p = soul(); if (R() < dt * 34) smoke(p.x + d * rnd(20, 80), p.y + rnd(-16, 26), d * rnd(10, 70), rnd(-20, 20), 20, rnd(60, 95), rnd(.5, .9), .45, I.violetSmoke); if (R() < dt * 40) spark(p.x + rnd(-40, 60), p.y + rnd(-30, 30), rnd(-30, 30), rnd(-60, 20), VIOLET_L, rnd(.3, .6), 0, rnd(1, 2)) }
        if (hit && age < P0) b.shake = max(b.shake, 3.0)
        if (!eaten && age >= P1) { eaten = true; snd(FxSnd.TEMNY, .8); snd(FxSnd.KRYSTAL, .5); light(mx, my, 320, 1.2, VIOLET, 3); spr(glow(VIOLET_L), mx, my, 190, 24, .24, add = true, rot = 0.0, layer = 2, key = true); repeat(18) { val a = rnd(0, FX_TAU); spark(mx, my, cos(a) * rnd(40, 200), sin(a) * rnd(40, 200), VIOLET_L, rnd(.3, .6), 0) } }
        if (age > P1 - .1) dimTo = 0.0; if (age < E) true else { l.dead = true; false }
    }
}

/** Praporečník: prapor se zabodne před vlastní hrad, rozvlaje se a zlatá vlna z něj pošle vojsko do útoku. */
internal fun BattleFx.bannerman() {
    val s = src(); val d = dir; val x = s.cx + d * (s.side * .5 + 40); val zh = 250.0; val w = zh * I.prapor.w / I.prapor.h; val F = .3; val E = 2.5; var t = 0.0; var down = false
    val nx = 14; val ny = 4; val vs = FloatArray((nx + 1) * (ny + 1) * 2); val l = light(x + d * 50, GY - zh * .7, 320, 0, 0xFFC850)
    cust({ g ->
        val e = clamp(t / F).pow(2.0); val k = clamp(t * 8) * clamp((E - t) / .4); val y = GY + 10 - 330 * (1 - e); val jolt = if (down) exp(-(t - F) * 9) * sin(t * 48) * .07 else 0.0
        if (down) g.add { val f = clamp((t - F) / .3) * k; g.alpha = .38 * f; g.blit(glow(0xFFC850), x + d * w * .45, GY - zh * .68, w * 2.3); for (i in 0..2) { val q = (t - F - i * .16) / .7; if (q in 0.0..1.0) { g.alpha = (1 - q) * .8; g.at(x, GY + 2, sy = .24) { g.arc(0, 0, 40 + 330 * q, 0.0, FX_TAU, 0xFFD278, 6 * (1 - q) + 1) } } } }
        // látka se vlní: žerď (levý okraj obrázku) stojí, vlny rostou k cípům
        for (j in 0..ny) for (i in 0..nx) { val u = i / nx.toDouble(); val o = (j * (nx + 1) + i) * 2; val a = max(0.0, u - .06) * 15; vs[o] = (u * w).toFloat(); vs[o + 1] = (-zh + j / ny.toDouble() * zh + (if (j < ny) sin(u * 7 - t * 11 + j * .5) * a else 0.0)).toFloat() }
        g.alpha = k; g.at(x, y, jolt * d, d < 0) { g.c.translate((-w * .02).toFloat(), 0f); g.mesh(I.prapor, nx, ny, vs) }
    }) { dt ->
        t += dt; l.i = if (down) .55 * clamp((E - t) / .5) else 0.0
        if (!down && t >= F) { down = true; snd(FxSnd.TEZKY, .8); snd(FxSnd.ROH, .9); shake = max(shake, 9.0); repeat(14) { stone(x, GY - 4, rnd(-200, 200), rnd(-330, -60), rnd(2, 6), 0x5A4632) }; dust(x, GY, 7, .8); repeat(18) { spark(x + d * rnd(0, w), GY - zh * rnd(.5, .9), rnd(-60, 60), rnd(-120, 20), 0xFFD278, rnd(.5, 1.0), 60) } }
        if (down && t < E - .5 && R() < dt * 16) spark(x + d * rnd(10, w), GY - zh * rnd(.5, .9), d * rnd(20, 90), rnd(-30, 20), 0xFFD278, rnd(.5, .9), 20, rnd(1, 2))
        if (t < E) true else { l.dead = true; false }
    }
    at(.35) { charge(1, false) }
}

/** Runový kameník: před hradbou stojí hladký kámen, palička do něj třemi údery vyseká runy; poslední je rozžhne a posílí zeď. */
internal fun BattleFx.runeMason() {
    val b = ownW(); val d = dir; val zh = 205.0; val w = zh * I.runak.w / I.runak.h; val x = b.cx + d * (b.s * .2 + 52); val y0 = GY + 8; val lit = I.runak; val raw = lit.unlit()
    val hits = doubleArrayOf(.62, .96, 1.3); val E = 2.5; var t = 0.0; var n = 0; dimTo = .4; val l = light(x, GY - zh * .5, 320, 0, RUNE); val ph = 88.0; val pw = ph * I.palicka.w / I.palicka.h
    snd(FxSnd.KAMEN, .6)
    cust({ g ->
        val rise = eo(clamp(t / .42)); val k = clamp((E - t) / .4); val top = y0 - zh * rise; val glowK = if (n == 3) .75 + .25 * sin(T * 8) else .5
        g.add { g.alpha = .5 * k * n / 3.0; g.blit(glow(RUNE), x, y0 - zh * .5, w * 3.0, zh * 1.35) }
        g.c.save(); g.c.clipRect((-W).toFloat(), -4000f, (2 * W).toFloat(), y0.toFloat())
        g.alpha = k; g.img(raw, x - w / 2, top, w, zh)
        for (i in 0 until n) { val v0 = .1 + i * .28; val v1 = if (i == 2) 1.0 else v0 + .28; val f = eo(clamp((t - hits[i]) / .25)); g.alpha = k * f; g.part(lit, 0.0, v0, 1.0, v1, x - w / 2, top + zh * v0, w, zh * (v1 - v0)); g.add { g.alpha = k * f * glowK * .55; g.part(lit, 0.0, v0, 1.0, v1, x - w / 2, top + zh * v0, w, zh * (v1 - v0)) } }
        g.c.restore()
        if (n < 3 || t < hits[2] + .22) { val i = n.coerceAtMost(2); val py = y0 - zh * (.78 - i * .27); val q = clamp(1 - (hits[i] - t) / .3); val rot = if (t > hits[i]) .1 else if (q < .6) lerp(-.2, -1.25, eo(q / .6)) else lerp(-1.25, .3, ((q - .6) / .4).pow(2)); g.alpha = clamp((t - .3) * 7) * clamp((hits[2] + .22 - t) / .15); g.at(x + d * (w * .3 + ph * .55), py + ph * .5, 0.0, d > 0) { g.rot(rot); g.img(I.palicka, -pw * .5, -ph, pw, ph) } }
    }) { dt ->
        t += dt; l.i = n / 3.0 * .8 * clamp((E - t) / .5); if (t < .42 && R() < dt * 50) { dust(x + rnd(-w, w) * .5, GY, 1, .6); shake = max(shake, 2.0) }
        if (n < 3 && t >= hits[n]) {
            val py = y0 - zh * (.78 - n * .27); n++; snd(FxSnd.ZEDNIK, 1.0); shake = max(shake, 4.0); spr(glow(RUNE_L), x, py, 20, 120, .18, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(16) { val a = rnd(0, FX_TAU); spark(x, py, cos(a) * rnd(60, 280), sin(a) * rnd(60, 240), pickC(RUNE, RUNE_L, 0xFFE1AA), rnd(.25, .6), 420) }; repeat(7) { stone(x, py, rnd(-170, 170), rnd(-220, 0), rnd(2, 6)) }
            if (n == 3) { snd(FxSnd.KRYSTAL, .9); snd(FxSnd.KOUZLO, .6); flash = max(flash, .06); flashC = RUNE_L; at(.15) { built(RepairKind.RUNES, b); riseWave(b, RUNE, .8); ring(b, RUNE, 1.1); poof(b, 5) }
                // runy se uvolní z kamene a vznesou se
                for (i in 0 until 7) { val a0 = i / 7.0 * FX_TAU; var q = 0.0; val c = if (i % 2 == 0) RUNE else RUNE_L; cust({ g -> val z = eo(clamp(q / .9)); val al = clamp(q * 8) * clamp((1.0 - q) / .4); val r = 30 + 85 * z; val px = x + cos(a0 + q * 2.4) * r; val yy = y0 - zh * .55 - 70 * z + sin(a0 + q * 2.4) * r * .45; g.add { g.alpha = .5 * al; g.blit(glow(RUNE), px, yy, 46); g.alpha = al; glyph(g, i, px, yy, 11.0, c) } }) { q += it; q < 1.0 } } }
        }
        if (n == 3 && t < E - .4 && R() < dt * 26) spark(x + rnd(-w, w) * .6, y0 - rnd(0, zh), rnd(-10, 10), rnd(-90, -30), RUNE_L, rnd(.4, .8), 0, rnd(1, 2))
        if (t > E - .6) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}

/** Jedna runa složená z čar (šest tvarů), střed [x], [y], poloviční výška [z]. */
private fun glyph(g: G, i: Int, x: Double, y: Double, z: Double, c: Int) {
    fun ln(a: Double, b: Double, e: Double, f: Double) = g.line(x + a * z, y + b * z, x + e * z, y + f * z, c, z * .24)
    ln(-.35, -1.0, -.35, 1.0)
    when (i % 6) {
        0 -> { ln(-.35, -1.0, .5, -.45); ln(-.35, -.4, .5, .15) }
        1 -> { ln(-.35, 0.0, .5, -.8); ln(-.35, 0.0, .5, .8) }
        2 -> { ln(-.35, -1.0, .5, -.3); ln(.5, -.3, -.35, .3) }
        3 -> { ln(.5, -1.0, .5, 1.0); ln(-.35, -.3, .5, .3) }
        4 -> { ln(-.35, -1.0, .4, -.5) }
        else -> { ln(-.35, -.9, .5, -.4); ln(.5, -.4, -.35, .1); ln(-.35, .1, .5, 1.0) }
    }
}

/**
 * Prokletá brána: brána s démonskou hlavou z karty dopadne před vlastní hradby, za mřížemi se rozhoří fialové světlo,
 * oči hlavy se rozsvítí a po zemi se k soupeři rozlije fialová mlha (jako u Prokleté koruny).
 */
internal fun BattleFx.cursedGate() {
    val b = ownW(); val d = dir; val zh = 250.0; val w = zh * I.brana.w / I.brana.h; val x = b.cx + d * (b.s * .16 + 30); val y0 = GY + 10; val F = .42; val E = 2.9; var t = 0.0; var down = false; var lit = false; dimTo = .55
    val l = light(x, GY - zh * .45, 480, 0, 0x8C3CE6); snd(FxSnd.TEMNY, .6)
    fun open() = clamp((t - F - .25) / .45) * clamp((E - t) / .5)
    cust({ g -> val f = open(); if (f > 0) g.add {
        g.alpha = .6 * f; g.blit(glow(0x8C3CE6), x, y0 - zh * .45, w * 2.7, zh * 1.7)
        for (i in 0 until 9) { val a = -PI + (i + .5) / 9 * PI + sin(T * .6 + i) * .06; g.alpha = .2 * f; g.at(x, y0 - zh * .5, a) { g.img(glow(0xB46EFF), 50, -12, 230 + 50 * sin(i * 2.1 + T), 24) } } } }, back = true) { t < E }
    cust({ g ->
        val e = clamp(t / F).pow(2.4); val k = clamp(t * 7) * clamp((E - t) / .45); val y = y0 - 480 * (1 - e); val sq = if (down) 1 - .05 * exp(-(t - F) * 10) * cos((t - F) * 40) else 1.0; val f = open()
        if (!down) { g.alpha = .5 * e; g.oval(x, GY + 6, w * .6, 14, 0) }
        g.alpha = k; g.at(x, y, 0.0, sy = sq) { g.img(I.brana, -w / 2, -zh, w, zh) }
        if (f > 0) g.add {
            val p = .75 + .25 * sin(T * 6)
            g.alpha = .5 * f * p; g.img(glow(VIOLET), x - w * .36, y0 - zh * .58, w * .72, zh * .62)
            for (sd in listOf(-1, 1)) { val ex = x + sd * w * .132; val ey = y0 - zh * .793; g.alpha = f; g.blit(glow(0xC864FF), ex, ey, 34); g.alpha = f * p; g.blit(glow(0xFFFFFF), ex, ey, 10) }
        }
    }) { dt ->
        t += dt; l.i = .15 + open() * .75
        if (!down && t >= F) { down = true; stop = .06; shake = max(shake, 14.0); snd(FxSnd.TEZKY, 1.0); snd(FxSnd.KOV, .9); dust(x - w * .4, GY, 6, .9); dust(x + w * .4, GY, 6, .9); repeat(18) { stone(x + rnd(-w, w) * .5, GY - 4, rnd(-260, 260), rnd(-320, -40), rnd(3, 8)) }; at(.18) { built(RepairKind.RUNES, b); riseWave(b, 0xB06AE0) } }
        if (!lit && t >= F + .3) { lit = true; snd(FxSnd.TEMNY, .9); snd(FxSnd.KOUZLO, .5); flash = max(flash, .06); flashC = 0x8C3CE6; ring(b, VIOLET, 1.3); repeat(24) { val a = rnd(-PI, 0); val v = rnd(80, 340); spark(x, y0 - zh * .5, cos(a) * v, sin(a) * v, pickC(0xB46EFF, 0xE04CFF), rnd(.4, .8), 80) } }
        if (lit && t < E - .6) {
            // mlha prosakuje mřížemi a valí se po zemi k soupeři
            if (R() < dt * 26) smoke(x + rnd(-w, w) * .3, y0 - rnd(10, zh * .5), d * rnd(20, 90), rnd(-20, 30), 34, rnd(110, 160), rnd(.9, 1.4), .5, I.violetSmoke)
            if (R() < dt * 24) { val q = clamp((t - F - .3) / 1.0); spr(glow(0x7A2EC8), x + d * (w * .3 + 430 * q * rnd(.1, 1.0)), GY - rnd(0, 40), rnd(70, 110), rnd(160, 230), rnd(.8, 1.3), d * rnd(80, 190), rnd(-12, 4), add = true, al = .32, drag = .6) }
            if (R() < dt * 24) spark(x + rnd(-w, w) * .5, y0 - rnd(0, zh * .8), rnd(-20, 20), rnd(-120, -40), pickC(0xB46EFF, VIOLET_L), rnd(.5, .9), -20, rnd(1, 2.2))
        }
        if (t > E - .6) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}

/**
 * Kletba z Prokleté brány: přízrak brány se zjeví před hradbami vlastníka, démonská hlava z ní vyletí na toho,
 * kdo zaútočil, zakousne se mu do hradu a rozplyne se ve fialový dým, který hrad obejme.
 */
internal fun BattleFx.gateCurse() {
    val b = target; val o = ownW(); val d = dir; val zh = 230.0; val w = zh * I.brana.w / I.brana.h; val x = o.cx + d * (o.s * .16 + 30); val y0 = GY + 10
    val A = .5; val F = .5; val H = A + F; val E = 2.6; var t = 0.0; var out = false; var hit = false; dimTo = .5
    val (bx, by) = b.P(.5, b.gv - b.hv * .5); val hx = x; val hy = y0 - zh * .76
    val l = light(hx, hy, 420, 0, 0x8C3CE6); snd(FxSnd.TEMNY, .7)
    fun fly() = clamp((t - A) / F).pow(1.5)
    fun at(q: Double) = V(lerp(hx, bx, q), lerp(hy, by, q) - sin(q * PI) * 80)
    // přízrak brány
    cust({ g ->
        val k = clamp(t / .25) * clamp((H + .25 - t) / .35); if (k <= 0) return@cust
        g.add { g.alpha = .5 * k; g.blit(glow(0x8C3CE6), x, y0 - zh * .5, w * 2.2, zh * 1.5) }
        g.alpha = .85 * k; g.img(I.brana, x - w / 2, y0 - zh, w, zh)
        g.add { for (sd in listOf(-1, 1)) { g.alpha = k; g.blit(glow(0xC864FF), x + sd * w * .132, y0 - zh * .793, 34 + 34 * clamp(t / A)) } }
    }) { t < E }
    // letící hlava
    cust({ g ->
        if (t < A - .1) return@cust
        val q = fly(); val p = at(q); val a = clamp((t - A + .1) / .15) * (if (hit) clamp((H + .55 - t) / .4) else 1.0); if (a <= 0) return@cust
        val bite = if (hit) exp(-(t - H) * 7) * cos((t - H) * 24) else 0.0
        val hw = lerp(62.0, 190.0, q) * (if (hit) 1 + (t - H) * .35 else 1.0); val hh = hw * I.branaHlava.h / I.branaHlava.w
        g.add { g.alpha = .6 * a; g.blit(glow(0x8C3CE6), p.x, p.y, hw * 1.7) }
        g.at(p.x, p.y + 16 * bite, 0.0, false, 1 + .1 * bite, 1 - .16 * bite) {
            g.rot(d * .22 * sin(q * PI)); g.alpha = .92 * a; g.img(I.branaHlava, -hw / 2, -hh / 2, hw, hh)
            g.add {
                g.alpha = .3 * a; g.img(I.branaHlava, -hw / 2, -hh / 2, hw, hh)
                for (sd in listOf(-1, 1)) { g.alpha = a; g.blit(glow(0xC864FF), sd * hw * .247, -hh * .052, hw * .3, hw * .2); g.alpha = .9 * a; g.blit(glow(0xFFFFFF), sd * hw * .247, -hh * .052, hw * .08) }
            }
        }
    }) { dt ->
        t += dt; l.i = .7 * clamp(t / A) * clamp((E - t) / .6)
        if (t < A && R() < dt * 30) smoke(x + rnd(-w, w) * .4, y0 - rnd(0, zh * .4), d * rnd(10, 60), rnd(-40, 0), 26, rnd(80, 120), rnd(.6, 1.0), .5, I.violetSmoke)
        if (!out && t >= A) { out = true; snd(FxSnd.KOUZLO, .8); shake = max(shake, 4.0); repeat(18) { val a = rnd(-PI, PI); val v = rnd(60, 260); spark(hx, hy, cos(a) * v, sin(a) * v, pickC(0xB46EFF, VIOLET_L), rnd(.3, .6), 60) } }
        if (out && !hit) {
            val p = at(fly()); l.x = p.x; l.y = p.y
            if (R() < dt * 60) smoke(p.x + rnd(-20, 20), p.y + rnd(-20, 20), -d * rnd(10, 60), rnd(-20, 20), 30, rnd(70, 110), rnd(.5, .8), .55, I.violetSmoke)
            if (R() < dt * 60) spark(p.x + rnd(-30, 30), p.y + rnd(-30, 30), -d * rnd(20, 120), rnd(-40, 40), pickC(0xB46EFF, VIOLET_L), rnd(.3, .6), 0, rnd(1, 2.4))
        }
        if (!hit && t >= H) {
            hit = true; stop = .06; shake = max(shake, 11.0); b.shake = 11.0; flash = max(flash, .06); flashC = 0x8C3CE6; l.x = bx; l.y = by
            snd(FxSnd.TEMNY, 1.0); snd(FxSnd.TEZKY, .6)
            spr(glow(VIOLET_L), bx, by, 110, 460, .3, add = true, rot = 0.0, ease = 1)
            repeat(28) { val a = rnd(0, FX_TAU); val v = rnd(120, 420); spark(bx, by, cos(a) * v, sin(a) * v - 60, pickC(0xB46EFF, 0xE6C8FF)) }
            repeat(4) { val (sx, sy) = b.spot(.25, .75, .25, .85); scorch(b, sx, sy, .3, pick(I.violet), .01) }
            onHit(1.0)
        }
        // dým obtáčí hrad a stoupá
        if (hit && t < E - .7 && R() < dt * 34) { val a = (t - H) * 6 + rnd(-.5, .5); smoke(bx + cos(a) * b.s * .24, by + b.hv * b.s * .3 - (t - H) * 110 + rnd(-16, 16), -sin(a) * 90, rnd(-60, -20), 34, rnd(100, 150), rnd(.7, 1.1), .6, I.violetSmoke) }
        if (hit && t < E - .5 && R() < dt * 30) { val (sx, sy) = b.spot(.2, .8, .2, .9); spark(sx, sy, rnd(-20, 20), rnd(-110, -40), pickC(0xB46EFF, VIOLET_L), rnd(.5, .9), -20, rnd(1, 2.4)) }
        if (t > E - .6) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}

/** Temný kodex: zavřená kniha se otevře (desky se přetočí kolem hřbetu), zelené runy se rozsvítí a z knihy vylétnou 2 karty do ruky. */
internal fun BattleFx.darkCodex() {
    val p = spot3(230.0); val zh = 200.0; val hw = zh * I.kodex.w / I.kodex.h / 2; val c = 0x5ADC82; val cl = 0xBEFFD2; val d = dir
    val O = .45; val F = .5; val L = O + F; val E = 2.55; var t = 0.0; dimTo = .6; val l = light(p.x, p.y, 480, 0, c); val im = back(d > 0); val h = hand3(true)
    snd(FxSnd.TEMNY, .5); at(O) { snd(FxSnd.LIST, 1.0) }
    at(L) { snd(FxSnd.KOUZLO, .8); shake = max(shake, 3.0); spr(glow(cl), p.x, p.y, 90, 520, .4, add = true, al = .6, rot = 0.0, ease = 1); repeat(34) { val a = rnd(0, FX_TAU); val v = rnd(90, 380); spark(p.x, p.y, cos(a) * v, sin(a) * v * .7, pickC(c, cl), rnd(.4, .9), 0) } }
    cust({ g ->
        val k = env(t, .22, E, .35); val q = clamp((t - O) / F).let { it * it * (3 - 2 * it) }; val on = clamp((t - L + .1) / .2) * k
        val s = .7 + .3 * k; val y = p.y + (1 - k) * 26 + sin(t * 3) * 4; val sx = lerp(-hw / 2, 0.0, q)   // zavřená kniha je na střed, otevřená má na středu hřbet
        // kruh run za knihou
        if (on > 0) g.add { for (i in 0 until 10) { val a = i / 10.0 * FX_TAU + t * .8; g.alpha = .8 * on; g.at(p.x + cos(a) * hw * 1.45, y + sin(a) * zh * .78, a) { g.rect(-2, -9, 4, 18, c); g.rect(-7, if (i % 2 == 0) -4 else 2, 14, 3, c) } }; g.alpha = .5 * on; g.arc(p.x, y, hw * 1.28, t, t + 5.0, c, 2.0, zh * .68 / (hw * 1.28)) }
        g.add { g.alpha = (.3 + .3 * on) * k; g.blit(glow(c), p.x, y, hw * 3.2, zh * 1.9) }
        g.at(p.x, y, 0.0, sx = s, sy = s) {
            g.alpha = k; if (q > 0) g.part(I.kodex, .5, 0.0, 1.0, 1.0, sx, -zh / 2, hw, zh)
            val cs = cos(q * PI); val lift = 1 + .1 * sin(q * PI)
            if (cs > .01) g.img(I.kodexDesky, sx, -zh / 2 * lift, hw * cs, zh * lift) else if (cs < -.01) g.part(I.kodex, 0.0, 0.0, .5, 1.0, sx + hw * cs, -zh / 2 * lift, -hw * cs, zh * lift)
        }
        if (on > 0) g.add { val b = on * (.75 + .25 * sin(t * 9)); g.alpha = .5 * b; for (m in listOf(-1, 1)) g.blit(glow(c), p.x + m * hw * .5, y, hw * 1.1, zh * .9); g.alpha = .22 * b; g.img(glow(cl), p.x - hw * .8, y - zh * 1.25, hw * 1.6, zh * 1.7) }
    }) { dt ->
        t += dt; l.i = env(t, .3, E, .5) * (if (t > L) .8 else .35)
        if (t > L && t < E - .5 && R() < dt * 46) spark(p.x + rnd(-hw, hw), p.y + rnd(-60, 60), rnd(-20, 20), rnd(-170, -70), pickC(c, cl), rnd(.5, 1), -20, rnd(1, 2.4))
        if (t > E - .6) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
    for (i in 0..1) at(L + .2 + i * .22) {
        var u = 0.0; val m = i * 2 - 1; val U = .3; val V = .5; val w = 62.0; val hh = w * im.h / im.w; val x0 = p.x + m * hw * .5; var x = x0; var y = p.y; snd(FxSnd.KARTA, .7)
        cust({ g -> val a = clamp(u / .15) * clamp((U + V - u) / .1); g.add { g.alpha = .7 * a; g.blit(glow(c), x, y, 170) }; val e = eo(clamp(u / U)); g.alpha = a; g.at(x, y, m * .12 + clamp((u - U) / V) * m * .5, sx = .5 + .5 * e, sy = .5 + .5 * e) { g.img(im, -w / 2, -hh / 2, w, hh) } }) { dt ->
            u += dt; val e = eo(clamp(u / U)); val q = clamp((u - U) / V).let { it * it * (3 - 2 * it) }; val ty = p.y - 70; x = lerp(x0, h.x + m * 45, q); y = lerp(lerp(p.y, ty, e), h.y, q)
            if (R() < dt * 40) spark(x + rnd(-20, 20), y + rnd(-30, 30), rnd(-25, 25), rnd(-25, 25), c, .45, 0, rnd(1, 2)); u < U + V
        }
    }
}

/** Kniha kleteb: zčernalá kniha se rozevře, z hořících stránek vylétnou tři kletby v podobě duší, zakrouží nad ní a jedna vletí do ruky. */
internal fun BattleFx.curseBook() {
    val p = spot3(215.0, 20.0); val zh = 140.0; dimTo = .6; val h = hand3(true); val d = dir
    val im = I.kniha.matrix(.42f, .12f, .05f, 0f, 0f, .2f, .16f, .05f, 0f, 0f, .4f, .2f, .16f, 0f, 14f, 0f, 0f, 0f, 1f, 0f); val cols = intArrayOf(VIOLET, 0x50DC78, 0xFF3CC8)
    val souls = listOf(I.duse, I.duse.tint(0x6EE68C), I.duse.tint(0xFF82D2))
    relic(im, p, zh, 2.35, VIOLET, rot = { .03 * sin(it * 5) }, more = { g, t, k -> g.add { val f = clamp((t - .3) / .3) * k; g.alpha = .4 * f; g.blit(glow(VIOLET), p.x, p.y - zh * .3, zh * 1.5, zh * (.9 + .15 * sin(T * 9))); g.alpha = .5 * f; g.blit(glow(VIOLET_L), p.x, p.y - zh * .2, zh * .8, 30) } },
        step = { t, dt -> if (t > .3 && t < 1.9) { if (R() < dt * 40) spr(pick(I.violet), p.x + rnd(-.5, .5) * zh, p.y - zh * .2, rnd(24, 40), 8, rnd(.4, .7), rnd(-20, 20), rnd(-150, -70), add = true, al = .7); if (R() < dt * 14) smoke(p.x + rnd(-50, 50), p.y - zh * .2, rnd(-20, 20), rnd(-70, -30), 26, rnd(80, 120), rnd(.8, 1.2), .5, I.violetSmoke) } })
    at(.1) { snd(FxSnd.LIST, .8) }; at(.32) { snd(FxSnd.TEMNY, .9); shake = max(shake, 3.0) }
    for (i in 0..2) at(.4 + i * .16) {
        var t = 0.0; val a0 = i / 3.0 * FX_TAU; val L = 1.15 - i * .16; val chosen = i == 0; val F = .5; val z = 104.0; val hh = z * I.duse.h / I.duse.w; var x = p.x; var y = p.y; var lx = x
        snd(FxSnd.KOUZLO, .3)
        fun orbit(q: Double): V { val r = eo(clamp(q / .5)); val a = a0 + q * 4.6 * d; return V(p.x + cos(a) * 112 * r, p.y - 40 - 78 * r + sin(a) * 40 * r) }
        cust({ g ->
            val out = clamp(t / .25); val end = if (chosen) clamp((L + F - t) / .12) else clamp((L + .3 - t) / .3); val q = clamp((t - L) / F); val s = if (chosen) lerp(1.0, .55, q) else 1.0
            g.add { g.alpha = .45 * out * end; g.blit(glow(cols[i]), x, y, z * 1.1 * s) }
            g.alpha = .95 * out * end; g.at(x, y, 0.0, x > lx, s, s) { g.rot(.2 * sin(t * 7 + i)); g.img(souls[i], -z * .4, -hh * .45, z, hh) }
        }) { dt ->
            t += dt; lx = x; if (t < L || !chosen) { val o = orbit(t); x = o.x; y = o.y - (if (t > L) (t - L) * 120 else 0.0) } else { val o = orbit(L); val q = clamp((t - L) / F); val e = q * q * (3 - 2 * q); x = lerp(o.x, h.x, e) + sin(e * PI) * 60 * d; y = lerp(o.y, h.y, e) }
            if (R() < dt * 40) spark(x + rnd(-14, 14), y + rnd(-10, 10), rnd(-25, 25), rnd(-25, 25), cols[i], rnd(.3, .6), 0, rnd(1, 2))
            if (t < L + (if (chosen) F else .3)) true else { if (chosen) { snd(FxSnd.KRYSTAL, .5); spr(glow(cols[i]), x, y, 30, 150, .25, add = true, rot = 0.0, ease = 1) }; false }
        }
    }
    at(1.9) { dimTo = 0.0 }
}

/** Probuzení run: ze země vyrostou tři menhiry, jejich runy se jedna po druhé probudí a z prostředního vyšlehne sloup modrého světla. */
internal fun BattleFx.runeAwakening() {
    val s = src(); val d = dir; val cx = s.cx + d * (s.side * .5 + 190); val lit = I.runak; val raw = lit.unlit(); val E = 2.7; val B = 1.35; var t = 0.0; dimTo = .55; val l = light(cx, GY - 110, 520, 0, RUNE)
    // postranní kameny stojí vzadu, prostřední vpředu; poslední se probudí prostřední
    val xs = doubleArrayOf(cx - 118, cx + 118, cx); val hs = doubleArrayOf(165.0, 165.0, 225.0); val ys = doubleArrayOf(GY - 4, GY - 4, GY + 14); val wake = doubleArrayOf(.65, .9, 1.15); var n = 0; var beam = false
    snd(FxSnd.KAMEN, .8)
    cust({ g -> val f = clamp((t - B) / .12) * clamp((E - t) / .5); if (f > 0) g.add {
        val pw = (70 + 10 * sin(T * 23)) * (1 + .8 * exp(-(t - B) * 6)); g.alpha = .5 * f; g.img(glow(RUNE), cx - pw * 1.5, -260, pw * 3, GY + 420); g.alpha = .75 * f; g.img(glow(RUNE_L), cx - pw * .5, -260, pw, GY + 420)
        for (i in 0..2) { val q = ((t - B) * 1.1 - i * .3); if (q in 0.0..1.0) { g.alpha = (1 - q) * .9 * f; g.at(cx, GY + 6, sy = .24) { g.arc(0, 0, 60 + 330 * q, 0.0, FX_TAU, RUNE, 6 * (1 - q) + 1) } } } } }, back = true) { t < E }
    cust({ g ->
        val k = clamp((E - t) / .4)
        for (i in 0..2) {
            val zh = hs[i]; val w = zh * lit.w / lit.h; val rise = eo(clamp((t - i * .1) / .5)); val f = clamp((t - wake[i]) / .2); val top = ys[i] - zh * rise; val x = xs[i] + (if (rise < 1) sin(t * 50 + i) * 1.5 else 0.0)
            g.add { g.alpha = .55 * f * k; g.blit(glow(RUNE), x, ys[i] - zh * .5, w * 3, zh * 1.3) }
            g.c.save(); g.c.clipRect((-W).toFloat(), -4000f, (2 * W).toFloat(), ys[i].toFloat())
            g.at(x, top, 0.0, i == 1) { g.alpha = k; g.img(raw, -w / 2, 0, w, zh); g.alpha = k * f; g.img(lit, -w / 2, 0, w, zh); g.add { g.alpha = k * f * (.35 + .2 * sin(T * 7 + i)); g.img(lit, -w / 2, 0, w, zh) } }
            g.c.restore()
        }
        // runy krouží kolem sloupu vzhůru
        val f = clamp((t - B) / .25) * clamp((E - .2 - t) / .5)
        if (f > 0) g.add { for (i in 0 until 10) { val q = (i / 10.0 + (t - B) * .55) % 1.0; val a = i * 1.9 + T * 2.6; val x = cx + cos(a) * 92; val y = GY - 40 - q * 330; val al = f * sin(q * PI) * (.55 + .45 * sin(a)); g.alpha = .45 * al; g.blit(glow(RUNE), x, y, 44); g.alpha = al; glyph(g, i, x, y, 12.0, RUNE_L) } }
    }) { dt ->
        t += dt; l.i = (n / 3.0 * .5 + (if (beam) .5 else 0.0)) * clamp((E - t) / .5)
        if (t < .7) { shake = max(shake, 3.0); if (R() < dt * 45) { val i = (R() * 3).toInt().coerceAtMost(2); dust(xs[i] + rnd(-30, 30), GY, 1, .6); stone(xs[i] + rnd(-30, 30), GY - 3, rnd(-90, 90), rnd(-230, -60), rnd(2, 5), 0x5A4632) } }
        if (n < 3 && t >= wake[n]) { val i = n++; snd(FxSnd.KRYSTAL, .6 + .15 * i); val y = ys[i] - hs[i] * .55; spr(glow(RUNE_L), xs[i], y, 40, 200, .28, add = true, rot = 0.0, layer = 2, ease = 1, key = true); repeat(14) { val a = rnd(0, FX_TAU); spark(xs[i], y, cos(a) * rnd(40, 220), sin(a) * rnd(40, 220), RUNE_L, rnd(.3, .7), 0) } }
        if (!beam && t >= B) { beam = true; snd(FxSnd.ZARE, .9); snd(FxSnd.KOUZLO, .8); flash = max(flash, .08); flashC = RUNE_L; shake = max(shake, 8.0); repeat(30) { val a = rnd(-PI, 0); val v = rnd(100, 420); spark(cx, GY - 90, cos(a) * v, sin(a) * v, pickC(RUNE, RUNE_L), rnd(.4, .9), 120) } }
        if (beam && t < E - .5 && R() < dt * 50) spark(cx + rnd(-45, 45), GY - rnd(0, 60), rnd(-10, 10), rnd(-420, -200), RUNE_L, rnd(.5, .9), 0, rnd(1.4, 2.6))
        if (t > E - .6) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}

private const val HOLY = 0xFFC850
private const val HOLY_L = 0xFFF0BE
private const val EMER = 0x46DC82
private const val EMER_L = 0xC8FFDC

/** Bořitel svatyní: nad soupeřovým hradem svítí zlatý runový kruh (jeho aura); dopadne obří válečné kladivo z obrázku karty, kruh praskne a střepy se rozletí. */
internal fun BattleFx.shrineBreaker() {
    val b = target; val d = dir; val (u, v) = b.surf(.42, .58, .34, .48); val (x, y) = b.P(u, v); val kl = 320.0; val kh = kl * I.kladivo.h / I.kladivo.w
    val H = .74; val E = 1.75; var t = 0.0; var hit = false; dimTo = .45; val l = light(x, y, 380, 0, HOLY); snd(FxSnd.KOUZLO, .5); at(H - .16) { snd(FxSnd.SVIST, .9) }
    cust({ g ->
        // aura: dva protiběžné kruhy s runami, po zásahu zmizí
        if (!hit) { val f = eo(clamp(t / .3)); val r = 92 * f; g.add {
            g.alpha = .4 * f; g.blit(glow(HOLY), x, y, 330 * f); g.alpha = .9 * f; g.arc(x, y, r, 0.0, FX_TAU, HOLY, 3.5); g.arc(x, y, r * .72, T * 2, T * 2 + 4.6, HOLY_L, 2.0)
            for (i in 0 until 8) { val a = i / 8.0 * FX_TAU + T * .9; glyph(g, i, x + cos(a) * r * .86, y + sin(a) * r * .86, 9.0, HOLY_L) } } }
        // kladivo (v obrázku leží, hlavicí doprava): nápřah, úder, krátké dojetí
        val q = clamp(t / H); val rot = if (t > H) .75 - .1 * exp(-(t - H) * 10) * cos((t - H) * 45) else if (q < .7) lerp(-.2, -1.2, eo(q / .7)) else lerp(-1.2, .75, ((q - .7) / .3).pow(2.2))
        g.alpha = clamp(t * 7) * clamp((H + .4 - t) / .22); g.at(x - d * kl * .76, y + kl * .64, 0.0, d < 0) { g.rot(rot - PI / 2); g.img(I.kladivo, 0.0, -kh * .5, kl, kh) }
    }) { dt ->
        t += dt; l.i = if (!hit) .5 * clamp(t / .3) else clamp((E - t) / .8)
        if (!hit && R() < dt * 30) { val a = rnd(0, FX_TAU); spark(x + cos(a) * 92, y + sin(a) * 92, rnd(-20, 20), rnd(-60, -10), HOLY_L, rnd(.3, .6), 0, rnd(1, 2)) }
        if (!hit && t >= H) {
            hit = true; stop = .07; shake = max(shake, 15.0); b.shake = 13.0; flash = .08; flashC = HOLY; snd(FxSnd.TEZKY, 1.0); snd(FxSnd.KRYSTAL, 1.0); repeat(2) { crack(b, u, v, if (b.wall) .6 else .3) }; onHit(1.0)
            spr(glow(HOLY_L), x, y, 80, 380, .26, add = true, rot = 0.0, layer = 2, ease = 1, key = true); light(x, y, 420, 1.4, HOLY, 3)
            repeat(36) { val a = rnd(0, FX_TAU); val q = rnd(120, 560); spark(x + cos(a) * 60, y + sin(a) * 60, cos(a) * q, sin(a) * q - 60, pickC(HOLY, HOLY_L), rnd(.35, .8), 420) }
            repeat(16) { stone(x, y, rnd(-300, 300), rnd(-360, -20), rnd(3, 9)) }; repeat(5) { smoke(x, y, rnd(-70, 70), rnd(-50, 10), 30, rnd(110, 160), rnd(.8, 1.2), .5) }
            // úlomky kruhu: oblouky a runy se rozlétnou, otáčejí a pohasnou
            for (i in 0 until 8) { val a0 = i / 8.0 * FX_TAU; var q = 0.0; val vx = cos(a0) * rnd(130, 260); val vy = sin(a0) * rnd(120, 220) - 80; cust({ g -> val k = clamp((.85 - q) / .5); val px = x + cos(a0) * 80 + vx * q; val py = y + sin(a0) * 80 + vy * q + 330 * q * q
                g.add { g.alpha = k; g.at(px, py, a0 + q * 5 * (if (i % 2 == 0) 1 else -1)) { g.arc(-60.0, 0.0, 60.0, -.32, .32, HOLY, 3.5); glyph(g, i, 0.0, 0.0, 8.0, HOLY_L) } } }) { q += it; q < .85 } }
        }
        if (t > H + .5) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}

/** Zloděj run: zelený přízrak přeletí k soupeři, vyrve mu z kruhu svítící runu a odnese ji ke svému hradu, kde se rozhoří znovu. */
internal fun BattleFx.runeThief() {
    val s = src(); val o = if (dir > 0) ec else pc; val d = dir; val x0 = s.cx + d * 40; val y0 = GY - s.s * .55; val x1 = o.cx - d * 20; val y1 = GY - o.s * .6
    val A = .2; val B = .85; val C = 1.2; val D = 1.95; val E = 2.6; var t = 0.0; var got = false; var home = false; dimTo = .5; val im = I.duse.tint(0x6EE68C); val z = 150.0; val zh = z * I.duse.h / I.duse.w; val l = light(x1, y1, 340, 0, EMER)
    fun ghost(): V = when {
        t < B -> { val q = clamp((t - A) / (B - A)); val e = q * q * (3 - 2 * q); V(lerp(x0, x1 - d * 70, e), lerp(y0, y1, e) - sin(q * PI) * 70 + sin(t * 9) * 6) }
        t < C -> V(x1 - d * 70 + sin(t * 42) * 5, y1 + sin(t * 30) * 4)
        else  -> { val q = clamp((t - C) / (D - C)); val e = q * q; V(lerp(x1 - d * 70, x0, e), lerp(y1, y0, e) - sin(q * PI) * 110) }
    }
    snd(FxSnd.TEMNY, .5); at(A) { snd(FxSnd.SVIST, .6) }
    cust({ g ->
        // runový kruh u soupeře: čtyři runy, jedna z nich zmizí v rukou zloděje
        val f = clamp(t / .35) * clamp((C + .5 - t) / .4); if (f > 0) g.add { g.alpha = .35 * f; g.blit(glow(EMER), x1, y1, 260); g.alpha = .7 * f; g.arc(x1, y1, 62.0, T * 1.4, T * 1.4 + 5.2, EMER, 2.5)
            for (i in 1..3) { val a = i * PI / 2 + PI * (if (d > 0) 1 else 0); g.alpha = f; glyph(g, i, x1 + cos(a) * 62, y1 + sin(a) * 62, 14.0, EMER_L) } }
        val p = ghost(); val k = clamp((t - A + .15) / .2) * clamp((D + .12 - t) / .15); val back = t > C
        if (k > 0) { g.add { g.alpha = .45 * k; g.blit(glow(EMER), p.x, p.y, z * 1.3) }; g.alpha = .92 * k; g.at(p.x, p.y, 0.0, (d > 0) == back) { g.rot(.14 * sin(t * 8)); g.img(im, -z * .4, -zh * .45, z, zh) } }
        // ukradená runa: nejdřív v kruhu, pak u přízraku, nakonec nad vlastním hradem
        val rx = if (t < C) x1 - d * 62 - (if (t > B) d * 10 * clamp((t - B) / (C - B)) else 0.0) else if (t < D) p.x + (if (back) -d else d) * 34 else x0; val ry = if (t < C) y1 else if (t < D) p.y + 6 else y0 - 46 * eo(clamp((t - D) / .5))
        val gr = 18.0 * (if (t > D) 1 + .9 * eo(clamp((t - D) / .4)) else 1.0); val gk = clamp(t / .35) * clamp((E - t) / .3)
        g.add { g.alpha = .7 * gk; g.blit(glow(EMER), rx, ry, gr * 5); g.alpha = gk; glyph(g, 0, rx, ry, gr, EMER_L) }
    }) { dt ->
        t += dt; val p = ghost(); l.x = if (t < C) x1 else p.x; l.y = if (t < C) y1 else p.y; l.i = .65 * clamp(t / .4) * clamp((E - t) / .5)
        if (t in A..D) { if (R() < dt * 45) spark(p.x + rnd(-30, 30), p.y + rnd(-20, 24), rnd(-30, 30), rnd(-20, 50), pickC(EMER, EMER_L), rnd(.4, .8), 0, rnd(1, 2.4)); if (R() < dt * 30) spr(glow(EMER), p.x, p.y, 60, 14, .5, rnd(-12, 12), rnd(-10, 24), add = true, al = .3) }
        if (!got && t >= C) { got = true; snd(FxSnd.KRYSTAL, .9); snd(FxSnd.SVIST, .8); shake = max(shake, 7.0); flash = max(flash, .05); flashC = EMER; spr(glow(EMER_L), x1 - d * 62, y1, 30, 210, .24, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(24) { val a = rnd(0, FX_TAU); val q = rnd(80, 380); spark(x1 - d * 62, y1, cos(a) * q, sin(a) * q, pickC(EMER, EMER_L), rnd(.3, .7), 200) } }
        if (!home && t >= D) { home = true; snd(FxSnd.KOUZLO, .8); snd(FxSnd.ZARE, .5); light(x0, y0, 360, 1.1, EMER, 3); spr(glow(EMER_L), x0, y0, 40, 260, .3, add = true, rot = 0.0, layer = 2, ease = 1, key = true); ring(s, EMER, 1.0) }
        if (home && R() < dt * 50) { val a = rnd(0, FX_TAU); spark(x0 + cos(a) * 40, y0 - 40 + sin(a) * 40, cos(a) * 30, -rnd(20, 90), EMER_L, rnd(.4, .7), 0, rnd(1, 2)) }
        if (t > D + .1) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
    }
}

/** Otrávený šíp: šíp se zeleným jedem doletí k soupeři, zabodne se a z rány dál kape a dýmá jed. */
internal fun BattleFx.poisonArrow() {
    val b = target; val s = src(); val d = dir; val x0 = s.cx + d * 60; val y0 = GY - s.s * .5; val (u, v) = b.surf(.42, .58, .34, .5); val (x1, y1) = b.P(u, v)
    val A = .4; val F = .3; val H = A + F; val E = H + 1.5; val len = 116.0; var t = 0.0; var x = x0; var y = y0; var an = atan2(y1 - y0, x1 - x0); var hit = false; dimTo = .4
    val l = light(x0, y0, 220, 0, 0x78FF3C); at(A) { snd(FxSnd.SVIST, .8) }
    cust({ g -> if (t < H) { val k = clamp(t * 6); val pull = if (t < A) 24 * clamp(t / A) else 0.0; val tx = x - cos(an) * pull; val ty = y - sin(an) * pull
        g.add { g.alpha = .6 * k; g.blit(glow(0x78FF3C), tx, ty, 90) }; g.alpha = k; g.at(tx, ty, an) { g.img(I.sip, -len * .9, -len * .07, len * .94, len * .14) } } }) { dt ->
        t += dt
        if (t < H) {
            l.i = .5 * clamp(t / A); l.x = x; l.y = y
            if (t >= A) { val e = clamp((t - A) / F); val px = x; val py = y; x = lerp(x0, x1, e); y = lerp(y0, y1, e) - 46 * 4 * e * (1 - e); if (x != px) an = atan2(y - py, x - px); spark(x, y, rnd(-30, 30), rnd(-20, 50), pickC(0x8CFF50, 0xD2FFBE), .45, 240, 1.6); if (R() < dt * 40) smoke(x, y, rnd(-10, 10), rnd(-16, 6), 14, rnd(40, 60), .6, .5, I.green) }
            true
        } else {
            if (!hit) { hit = true; stop = .05; shake = max(shake, 6.0); b.shake = 7.0; dimTo = .15; b.stuck.add(FxStuck(u, v, an, len, 3.5, false)); l.x = x1; l.y = y1; l.r = 340.0; scorch(b, x1, y1, if (b.wall) .4 else .24, slime, .01)
                repeat(20) { spark(x1, y1, rnd(-280, 280), rnd(-320, 60), pickC(0x96FF5A, 0xD2FFBE), rnd(.3, .7)) }; repeat(5) { smoke(x1, y1, rnd(-90, 90), rnd(-80, 30), 26, rnd(100, 150), rnd(.9, 1.5), .7, I.green) }; onHit(1.0) }
            val a = t - H; l.i = .55 * clamp((1.5 - a) / .7)
            if (a < 1.1) { if (R() < dt * 20) spark(x1 + rnd(-14, 14), y1 + rnd(0, 20), rnd(-6, 6), rnd(20, 70), 0x78F03C, rnd(.5, .9), 200, rnd(2, 3.5), 1.5); if (R() < dt * 8) smoke(x1 + rnd(-14, 14), y1, rnd(-12, 12), rnd(-70, -30), 18, rnd(70, 110), rnd(.9, 1.5), .5, I.green) }
            if (a > 1.0) dimTo = 0.0; if (t < E) true else { l.dead = true; false }
        }
    }
}

/**
 * Rozbahněná cesta: před hradbami (val staví earthwork) se rozlije bahno. Soupeřův zásobovací vůz do něj vjede,
 * zapadne předkem po nápravu a dvakrát marně protočí kola – proto pak soupeř útočí slaběji.
 */
internal fun BattleFx.mudRoad() {
    val s = src(); val o = if (dir > 0) ec else pc; val d = dir; val mid = (s.cx + o.cx) / 2; val y = GY + 22
    val w = 270.0; val h = w * I.vuz.h / I.vuz.w; val pw = 620.0; val ph = 92.0
    val A = .3; val M = .4; val S = 1.1; val E = 3.3; var t = 0.0; var x = mid + d * 360.0; var turn = 0.0
    val mud = I.louze.matrix(0f, .58f, 0f, 0f, 0f, 0f, .36f, 0f, 0f, 0f, 0f, .2f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    fun pool() = eo(clamp((t - A) / .7)) * clamp((E - t) / .4)
    fun sink() = clamp((t - S) / .7).let { it * it * (3 - 2 * it) } + .25 * clamp((t - 1.95) / .8)
    /** Marný pokus vyjet: 0–1 dvakrát po sobě. */
    fun spin() = listOf(1.95, 2.45).sumOf { val q = (t - it) / .38; if (q in 0.0..1.0) sin(q * PI) else 0.0 }
    at(A) { snd(FxSnd.VODA, .5) }; at(M) { snd(FxSnd.DREVO, .5) }; at(S + .1) { snd(FxSnd.TEZKY, .7); shake = max(shake, 5.0) }; for (q in listOf(1.95, 2.45)) at(q) { snd(FxSnd.VODA, .35) }
    cust({ g ->
        val k = pool(); if (k > 0) { g.alpha = k; g.img(mud, mid - pw / 2 * k, y - ph * .5, pw * k, ph)
            // mokré odlesky na hladině
            g.add { for (i in 0 until 7) { g.alpha = k * (.2 + .1 * sin(t * 3 + i * 2)); g.oval(mid + (i - 3) * pw * .115 * k, y + sin(i * 2.4) * ph * .24, 34 - 3 * abs(i - 3), 2.6, 0xD2C8AA) } } }
        val al = clamp((t - M) * 4) * clamp((E - .1 - t) / .45)
        if (al > 0) {
            val z = sink(); val roll = 1 - clamp((t - M) / 1.0); val bump = abs(sin(t * 17)) * 4 * roll
            g.c.save(); g.c.clipRect((x - w).toFloat(), (y - h * 2).toFloat(), (x + w).toFloat(), (y + 6).toFloat()); g.alpha = al   // pod hladinou nic
            // obrázek míří doprava; předek (oj) klesne víc než zadek
            g.at(x, y + z * 34 - bump, .13 * z + .015 * sin(t * 23) * (roll + spin()), d > 0) {
                g.img(I.vuz, -w / 2, -h, w, h)
                for ((kx, ky, kd) in listOf(Triple(.229, .5191, .334), Triple(.6527, .5582, .2538))) g.at(-w / 2 + kx * w, -h + ky * w, turn * .334 / kd) { g.img(I.vuzKolo, -kd * w / 2, -kd * w / 2, kd * w, kd * w) }
            }
            g.c.restore()
            g.alpha = al * k; g.part(mud, .22, .5, .78, 1.0, mid - pw * .28 * k, y - 6, pw * .56 * k, ph * .5)   // přední okraj louže
        }
    }) { dt ->
        t += dt; val x0 = x; val q = clamp((t - M) / 1.0); val sp = spin(); x = mid + d * lerp(360, 10, 1 - (1 - q).pow(2)) - d * sp * 7
        turn += abs(x - x0) / (w * .167) * (if (sp > 0) 0.0 else 1.0) + sp * dt * 16
        fun splash(n: Double, px: Double, vx: Double, up: Double) { if (R() < dt * n) spark(px + rnd(-16, 16), y - 4, vx + rnd(-60, 60), rnd(-up, -up * .4), pickC(0x7A5534, 0x94683E), rnd(.4, .8), 620, rnd(2, 4.5)); if (R() < dt * n * .35) stone(px + rnd(-16, 16), y - 6, vx + rnd(-50, 50), rnd(-up, -up * .4), rnd(3, 7), 0x4A3220) }
        if (t > M + .25 && t < S + .6) for (e in listOf(-.27, .15)) splash(34.0, x - d * e * w, d * 60.0, 230.0)
        if (sp > .1) splash(110.0 * sp, x + d * .3 * w, d * 210.0, 380.0)   // zadní kolo chrlí bláto dozadu
        t < E
    }
}

// ── Svatyně (171) ───────────────────────────────────────────────────────────
private const val CANDLE = 0xFFB450
/** Skupiny svíček v podílech obrázku (tools/fx_svatyne.py je vypíše), krystal je na (.497, .49). */
private val CANDLES = listOf(.215 to .755, .803 to .755, .285 to .6, .692 to .6)

/** Svatyňka stojící patou na [y0]; [lit] = rozsvícení 0–1, [c] = kolik skupin svíček hoří (0–4), [z] = zář krystalu. */
private fun BattleFx.drawShrine(g: G, x: Double, y0: Double, zh: Double, k: Double, lit: Double, c: Double, z: Double) {
    val w = zh * I.svatyne.w / I.svatyne.h; val top = y0 - zh; val cy = top + zh * .49
    g.alpha = k; g.img(I.svatyneTma, x - w / 2, top, w, zh)
    if (lit > 0) { g.alpha = k * lit; g.img(I.svatyne, x - w / 2, top, w, zh) }
    g.add {
        for ((i, p) in CANDLES.withIndex()) { val q = clamp(c - i); if (q <= 0) continue
            val px = x + (p.first - .5) * w; val py = top + p.second * zh; val fl = .85 + .15 * sin(T * 13 + i * 2.1) * sin(T * 7.3 + i)
            g.alpha = .5 * k * q * fl; g.blit(glow(CANDLE), px, py, zh * .42, zh * .3)
            for (j in -2..2) { g.alpha = k * q * (.75 + .25 * sin(T * 17 + i * 3 + j * 2)); g.blit(glow(0xFFE6AA), px + j * w * .034, py - zh * .022 - (j and 1) * zh * .012, zh * .022, zh * .05) }
        }
        if (z > 0) {
            g.alpha = .55 * k * z; g.blit(glow(RUNE), x, cy, zh * 1.05)
            g.alpha = .9 * k * z; g.blit(glow(0xE6FAFF), x, cy, zh * .13, zh * .3)
        }
    }
}

/** Kde svatyňka stojí: před vlastními hradbami. */
private fun BattleFx.shrineX(): Double { val b = ownW(); return b.cx + dir * (b.s * .2 + 62) }

/**
 * Svatyně: kamenná svatyňka z karty vyroste v mlze před hradbami, po skupinách se zapálí svíčky a rozzáří se krystal.
 * Z něj vyletí tři světla (tři kola aury), zakrouží nad střechou a vletí do vlastního hradu.
 */
internal fun BattleFx.shrine() {
    val d = dir; val x = shrineX(); val y0 = GY + 10; val zh = 225.0; val cy = y0 - zh * .51; val s = src(); val hx = s.cx; val hy = GY - s.s * s.hv * .8
    val C = .55; val B = 1.2; val E = 2.9; var t = 0.0; dimTo = .55
    val warm = light(x, GY - 40, 260, 0, CANDLE); val blue = light(x, cy, 420, 0, RUNE)
    snd(FxSnd.KAMEN, .5)
    for (i in 0..3) at(C + i * .13) { val (u, v) = CANDLES[i]; val px = x + (u - .5) * zh * .85; val py = y0 - zh * (1 - v); snd(FxSnd.OHEN, .22); repeat(6) { spark(px + rnd(-14, 14), py - 6, rnd(-30, 30), rnd(-90, -30), pickC(CANDLE, 0xFFE6AA), rnd(.25, .5), 60, rnd(1, 2)) } }
    at(B) {
        snd(FxSnd.KRYSTAL, .9); snd(FxSnd.KOUZLO, .5); shake = max(shake, 2.5); flash = max(flash, .05); flashC = RUNE_L
        spr(glow(RUNE_L), x, cy, 30, 330, .4, add = true, al = .8, rot = 0.0, ease = 1)
        repeat(26) { val a = rnd(0, FX_TAU); spark(x, cy, cos(a) * rnd(50, 260), sin(a) * rnd(40, 200), pickC(RUNE, RUNE_L), rnd(.35, .8), 120, rnd(1, 2.4)) }
    }
    // tři světla: krouží nad střechou, pak jedno po druhém do hradu
    for (i in 0..2) { val t0 = B + .18 + i * .1; val go = B + .62 + i * .17; val F = go - t0; val a0 = i / 3.0 * FX_TAU; val oy = y0 - zh - 34
        fun orbX(q: Double) = lerp(x, x + cos(a0 + q * 5.2) * 74, eo(clamp(q * 1.8)))
        fun orbY(q: Double) = lerp(cy, oy + sin(a0 + q * 5.2) * 20, eo(clamp(q * 1.8)))
        at(t0) { var q = 0.0; cust({ g -> g.add { val px = orbX(q); val py = orbY(q); g.alpha = .65; g.blit(glow(RUNE), px, py, 78); g.alpha = 1.0; g.blit(glow(0xFFFFFF), px, py, 22) } }) { dt -> q += dt / F
            if (R() < dt * 45) spark(orbX(q), orbY(q), rnd(-16, 16), rnd(-10, 30), RUNE_L, rnd(.25, .5), 0, rnd(1, 2)); q < 1 } }
        at(go) { wisp(orbX(1.0), orbY(1.0), hx + (i - 1) * 26, hy, .5, RUNE, 42.0, bow = d * 70.0) { snd(FxSnd.KRYSTAL, .35 + i * .1); spr(glow(RUNE), hx, hy, 60, 230, .35, add = true, al = .5, rot = 0.0, ease = 1) } }
    }
    cust({ g ->
        val rise = eo(clamp(t / .5)); val k = clamp((E - t) / .45); val c = clamp((t - C) / .52) * 4; val z = eo(clamp((t - B) / .3)) * (.85 + .15 * sin(T * 6))
        // paprsky z krystalu za svatyňkou
        if (z > 0) g.add { for (i in 0 until 9) { val a = i / 9.0 * FX_TAU + t * .22; g.alpha = .2 * k * z * (.6 + .4 * sin(t * 3 + i * 1.9)); g.at(x, cy, a) { g.img(glow(RUNE), 10, -13, 330, 26) } } }
        g.c.save(); g.c.clipRect((-W).toFloat(), -4000f, (2 * W).toFloat(), (y0 + 1).toFloat())
        drawShrine(g, x, y0 + zh * (1 - rise), zh, k, clamp(c * .1 + z * .7), c, z)
        g.c.restore()
        // mlha u paty
        g.add { for (i in 0 until 6) { g.alpha = .15 * k * clamp(t * 4); g.blit(glow(0x8CB4DC), x + (i - 2.5) * 62 + sin(t * 1.1 + i * 1.7) * 26, y0 - 8 - (i and 1) * 10, 210, 52) } }
    }) { dt ->
        t += dt; val k = clamp((E - t) / .5); warm.i = .5 * clamp((t - C) / .5) * k; blue.i = .85 * clamp((t - B) / .2) * k
        if (t < .5 && R() < dt * 45) { dust(x + rnd(-90, 90), GY + 2, 1, .6); shake = max(shake, 1.8) }
        if (t > B && t < E - .4 && R() < dt * 24) spark(x + rnd(-80, 80), y0 - rnd(0, zh), rnd(-8, 8), rnd(-80, -25), RUNE_L, rnd(.4, .9), 0, rnd(1, 2))
        if (t > E - .45 && R() < dt * 90) spark(x + rnd(-90, 90), y0 - rnd(0, zh), rnd(-20, 20), rnd(-140, -50), pickC(RUNE, RUNE_L, CANDLE), rnd(.4, .8), 0, rnd(1, 2.4))
        if (t > E - .6) dimTo = 0.0; if (t < E) true else { warm.dead = true; blue.dead = true; false }
    }
}

/** Tik Svatyně: menší svatyňka se rozsvítí na svém místě a krystal pošle jedno světlo do hradu. */
internal fun BattleFx.shrineTick() {
    val x = shrineX(); val y0 = GY + 10; val zh = 150.0; val cy = y0 - zh * .51; val s = src(); val hx = s.cx; val hy = GY - s.s * s.hv * .8; val E = 1.35; var t = 0.0; val l = light(x, cy, 260, 0, RUNE)
    at(.3) { snd(FxSnd.KRYSTAL, .5); spr(glow(RUNE_L), x, cy, 20, 170, .3, add = true, al = .7, rot = 0.0, ease = 1)
        wisp(x, cy, hx, hy, .55, RUNE, 40.0, bow = dir * 90.0) { spr(glow(RUNE), hx, hy, 50, 210, .35, add = true, al = .5, rot = 0.0, ease = 1); repeat(8) { spark(hx + rnd(-30, 30), hy + rnd(-10, 30), rnd(-20, 20), rnd(-110, -40), RUNE_L, rnd(.4, .7), 0, rnd(1, 2)) } } }
    cust({ g -> val k = env(t, .25, E, .4); val z = clamp((t - .2) / .2); if (k > 0) drawShrine(g, x, y0, zh, k, .3 + .7 * z, 4.0, z) }) { dt ->
        t += dt; l.i = .6 * clamp((t - .2) / .2) * clamp((E - t) / .4); if (t < E) true else { l.dead = true; false } }
}
