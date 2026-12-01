package com.example.termiti

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects5.kt – karty z verze 0.10.3 (Průlom, Lámač bran, Meteor, Obléhací věž,
// Entropická vlna, Temná trhlina).
// ============================================================

/** Průlom: kladivo se rozmáchne a prorazí stavbu, z díry vytryskne světlo a zdivo. */
internal fun BattleFx.breach() {
    val b = target; val d = dir; val (u, v) = b.surf(.38, .56, .35, .62); val (x1, y1) = b.P(u, v); val im = I.kladivo; val w = 210.0; val zh = w * im.h / im.w   // obrázek leží: rukojeť vlevo, hlava vpravo
    val hit = .62; var t = 0.0; var done = false; dimTo = .3
    cust({ g ->
        val k = clamp(t * 6) * clamp((1.15 - t) / .3)
        val a = if (t < .38) lerp(-1.2, -2.3, eo(t / .38)) else if (t < hit) lerp(-2.3, -.43, ((t - .38) / (hit - .38)).pow(2.4)) else -.43 - .2 * eo(clamp((t - hit) / .4))
        g.at(x1 - d * 168, y1 + 78, 0.0, d < 0) {
            if (t > .44 && t < hit) for (i in 1..3) { g.alpha = .15 * k; g.at(0.0, 0.0, a - i * .14) { g.img(im, -w * .04, -zh / 2, w, zh) } }
            g.alpha = k; g.at(0.0, 0.0, a) { g.img(im, -w * .04, -zh / 2, w, zh) }
        }
        if (t > hit) g.add { val q = clamp((t - hit) / .9); g.alpha = (1 - q) * .9; g.blit(glow(0xFFD890), x1, y1, 150 + 90 * q); for (i in 0 until 7) { val r = i / 7.0 * FX_TAU + .4; g.alpha = (1 - q) * .5; g.at(x1, y1, r) { g.img(glow(0xFFE6B4), 12, -7, 120 + 60 * sin(i * 2.3), 14) } } }
    }) { dt ->
        t += dt
        if (!done && t >= hit) {
            done = true; stop = .09; shake = max(shake, 20.0); b.shake = 18.0; flash = max(flash, .06); flashC = 0xFFE1B4; dimTo = 0.0
            light(x1, y1, 320, 1.2, 0xFFCD8C, 5); spr(glow(0xFFF0CD), x1, y1, 60, 260, .16, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
            repeat(34) { stone(x1, y1, d * rnd(-160, 460), rnd(-460, 30), rnd(4, 14)) }; repeat(26) { spark(x1, y1, -d * rnd(-200, 460), rnd(-380, 120), 0xFFD28C, rnd(.25, .6)) }
            repeat(9) { smoke(x1, y1, rnd(-150, 150), rnd(-110, 30), 40, rnd(130, 200), rnd(.8, 1.5), .8, I.dustS) }
            crack(b, u, v, if (b.wall) .85 else .5); crack(b, u, v, if (b.wall) .6 else .34); onHit(1.0)
        }
        t < 1.5
    }
}

/** Lámač bran: beranidlo vyrazí bránu, po něm letí třísky až na hrad. */
internal fun BattleFx.gateBreaker() {
    ram()
    val c = if (target.flip) ec else pc; val d = dir
    at(1.1) { val x = wallT().cx; repeat(26) { stone(x, GY - 70, d * rnd(120, 620), rnd(-460, -60), rnd(4, 12), 0x6A4A2C) }; snd(FxSnd.DREVO, .9) }
    at(1.32) { snd(FxSnd.KAMEN, .7); shake = max(shake, 10.0); c.shake = 10.0; val (x, y) = c.spot(.3, .6, .4, .8); repeat(14) { stone(x, y, rnd(-160, 160), rnd(-260, 20), rnd(4, 10)) }; dust(x, y, 5, .9) }
}

/** Meteor: modře hořící balvan spadne z oblohy, vlna ohně smete hradbu i hrad. */
internal fun BattleFx.meteor() {
    val b = target; val d = dir; val (u, v) = b.surf(.4, .6, .3, .6); val (x1, y1) = b.P(u, v); val x0 = x1 - d * 560; val y0 = -90.0; val rock = I.balvan.tint(0x7AB4FF, 0x00102A)
    val T0 = .15; val T1 = 1.2; var t = 0.0; var done = false; dimTo = .6; val l = light(x0, 0.0, 420, 0, 0x50A0FF)
    fun pos(q: Double) = V(lerp(x0, x1, q), lerp(y0, y1, q))
    cust({ g ->
        // Rozžhavená díra v mracích, odkud meteor padá
        val m = clamp(t / T0) * clamp((T1 + .2 - t) / .4); g.add { g.alpha = .7 * m; g.blit(glow(0x3C8CFF), x0 + d * 120, 10.0, 620, 190); g.alpha = .8 * m; g.blit(glow(0xC8E6FF), x0 + d * 120, 4.0, 260, 70) }
        if (t > T0 && t < T1) {
            val q = ((t - T0) / (T1 - T0)).pow(1.25); val p = pos(q); val z = lerp(80, 170, q); val a = kotlin.math.atan2(y1 - y0, x1 - x0)
            g.add { for (i in 14 downTo 1) { val w = pos(q - i * .024); g.alpha = .6 * (1 - i / 15.0); g.blit(glow(if (i < 5) 0x96D2FF else 0x2878FF), w.x, w.y, z * (1.9 - i * .1)) }; g.alpha = .8; g.blit(glow(0x64B4FF), p.x, p.y, z * 2.3) }
            g.alpha = 1.0; g.at(p.x, p.y, T * 5 * d) { g.img(rock, -z / 2, -z / 2, z, z * rock.h / rock.w) }
            g.add { g.alpha = .9; g.at(p.x, p.y, a) { g.img(glow(0xDCF0FF), z * .1, -z * .42, z * .5, z * .84) } }
        }
    }) { dt ->
        t += dt; l.i = clamp(t / T1) * (if (done) max(0.0, 1.6 - (t - T1) * 1.8) else .9)
        if (t > T0 && t < T1) {
            val q = ((t - T0) / (T1 - T0)).pow(1.25); val p = pos(q); l.x = p.x; l.y = p.y; shake = max(shake, 1 + 6 * q)
            repeat(3) { spark(p.x + rnd(-40, 40), p.y + rnd(-40, 40), -d * rnd(60, 320), rnd(-260, -20), pickC(0x50A0FF, 0xB4DCFF, 0x8CC8FF), rnd(.4, .9), 60) }
            if (R() < dt * 40) smoke(p.x, p.y, -d * rnd(10, 80), rnd(-60, 10), 50, rnd(120, 180), rnd(.7, 1.2), .45, I.violetSmoke)
        }
        if (!done && t >= T1) {
            done = true; stop = .12; shake = 34.0; b.shake = 24.0; flash = .22; flashC = 0xB4DCFF; dimTo = 0.0; snd(FxSnd.VYBUCH, 1.0); snd(FxSnd.TEZKY, 1.0); at(.12) { snd(FxSnd.KAMEN, .9) }
            spr(glow(0xDCF0FF), x1, y1, 120, 720, .4, add = true, rot = 0.0, layer = 2, ease = 1, key = true); spr(glow(0x3C8CFF), x1, y1, 200, 900, .7, add = true, rot = 0.0, layer = 2, ease = 1)
            repeat(46) { val a = rnd(0, FX_TAU); val k = rnd(160, 700); spark(x1, y1, cos(a) * k, sin(a) * k - 160, pickC(0x64B4FF, 0xDCF0FF, 0x3C78FF), rnd(.4, 1.0)) }
            repeat(40) { stone(x1, y1, rnd(-460, 460), rnd(-560, -40), rnd(4, 15)) }; repeat(16) { smoke(x1 + rnd(-40, 40), y1 + rnd(-30, 30), rnd(-240, 240), rnd(-150, 10), 60, rnd(170, 260), rnd(1, 1.8), .8, I.dustS) }
            scorch(b, x1, y1, if (b.wall) .7 else .4); crack(b, u, v, if (b.wall) .85 else .5); onHit(1.0)
        }
        if (done) { val r = t - T1; if (r < .9 && R() < dt * 40) spark(x1 + rnd(-140, 140), GY - rnd(0, 30), rnd(-20, 20), rnd(-240, -80), 0x8CC8FF, rnd(.5, 1.0), 0) }
        if (t > T1 + 1.0) { l.dead = true; false } else true
    }
    // Rázová vlna po zemi
    at(T1) { var r = 0.0; cust({ g -> val e = clamp(r / .6); g.add { g.alpha = (1 - e); g.at(x1, GY, sy = .24) { g.arc(0, 0, 60 + 420 * eo(e), 0.0, FX_TAU, 0x8CC8FF, 16 * (1 - e) + 2) } } }) { dt -> r += dt; r < .6 } }
}

/** Obléhací věž: hradba vyroste z cihel a z její koruny vyletí dva balvany. */
internal fun BattleFx.siegeTower() {
    val w = if (dir > 0) pw else ew; val b = if (w.ready) w else src()
    bricks(true, 10)
    at(1.0) { snd(FxSnd.DREVO, .8) }
    at(1.15) {
        val from = V(b.cx, GY - b.hv * b.s - 20)
        hurl(0.0, .95, -.08, .5, to = shot(0, 2), from = from); hurl(.32, 1.05, .08, 1.0, to = shot(1, 2), from = from)
        snd(FxSnd.SVIST, .7); at(.32) { snd(FxSnd.SVIST, .7) }
    }
}

/** Entropická vlna: hradba oranžového chaosu se převalí po bojišti a rozpadne se o soupeře. */
internal fun BattleFx.entropyWave() {
    val b = target; val d = dir; val s = src(); val x0 = s.cx + d * 60; val x1 = b.cx - d * b.s * .12; val F = 1.05; var t = 0.0; var done = false; dimTo = .55; val l = light(x0, GY - 120, 460, 0, 0xFF7828)
    cust({ g ->
        val q = clamp(t / F); val x = lerp(x0, x1, q * q * (3 - 2 * q)); val k = clamp(t * 4) * (if (done) clamp(1 - (t - F) / .5) else 1.0); val h = lerp(120, 300, eo(q)) * (if (done) 1 + (t - F) * .9 else 1.0)
        g.add { g.alpha = .5 * k; g.blit(glow(0xFF6414), x, GY - h * .5, 420, h * 1.8); g.alpha = .55 * k; g.blit(glow(0xFF8C32), x - d * 120, GY - 30, 460, 110) }
        // Tři řady za sebou, zadní nižší; hřeben se nahoře přehýbá dopředu
        for (row in 2 downTo 0) for (i in 0 until 9) {
            val c = i / 8.0; val hh = h * (1 - row * .22); val cx = x + d * (110 * c.pow(2.6) - 40 * sin(c * PI) - row * 78); val cy = GY - hh * c; val z = lerp(215, 120, c) * (1 + .08 * sin(T * 13 + i + row))
            g.alpha = (.9 - row * .2) * k; g.blit(I.swirl[i and 3], cx, cy, z, z, (T * 7 + i) * d)
            g.add { g.alpha = .55 * k; g.blit(glow(0xFFB45A), cx, cy, z * .8) }
        }
    }) { dt ->
        t += dt; val q = clamp(t / F); val x = lerp(x0, x1, q * q * (3 - 2 * q)); val h = lerp(120, 300, eo(q)); l.x = x; l.i = if (done) max(0.0, 1.2 - (t - F) * 1.6) else .9 * clamp(t * 3)
        if (!done) {
            shake = max(shake, 2 + 6 * q)
            repeat(2) { spark(x + rnd(-50, 60), GY - rnd(0, h), -d * rnd(20, 220), rnd(-220, 20), pickC(0xFF8C28, 0xFFC86E, 0xFF6414), rnd(.3, .8), 120) }
            if (R() < dt * 18) bolt(x + rnd(-40, 40), GY - rnd(60, h), x + rnd(-150, 150), GY - rnd(0, 40), 90.0, .14)
            if (R() < dt * 26) dust(x - d * rnd(0, 80), GY - 3, 1, .8)
        }
        if (!done && t >= F) {
            done = true; stop = .08; shake = 26.0; b.shake = 20.0; flash = .14; flashC = 0xFFBE78; dimTo = 0.0; snd(FxSnd.VYBUCH, .9); snd(FxSnd.BLESK, .7)
            for (i in 0 until 5) { val (bx, by) = b.spot(.25, .75, .2, .85); spr(glow(0xFFC882), bx, by, 50, 220, .25, add = true, rot = 0.0, layer = 2, ease = 1); repeat(9) { val a = rnd(0, FX_TAU); val v = rnd(80, 460); spark(bx, by, cos(a) * v, sin(a) * v - 80, pickC(0xFF8C28, 0xFFC86E)) }; repeat(5) { stone(bx, by, rnd(-240, 240), rnd(-320, -20), rnd(3, 9)) } }
            val (u, v) = b.surf(.4, .6, .3, .7); crack(b, u, v, if (b.wall) .7 else .4, 3.0); onHit(1.0)
        }
        if (t > F + .8) { l.dead = true; false } else true
    }
}

/** Temná trhlina: nad stavbou se rozevře trhlina, čtyřikrát z ní trhne kus zdiva a životy přetečou k hráči. */
internal fun BattleFx.rift() {
    val b = target; val s = src(); val c = (if (target.flip) ec else pc); val (cx, cy) = c.P(.5, c.gv - c.hv * .62); var t = 0.0; var n = 0; val E = 2.5; dimTo = .65; val l = light(cx, cy, 480, 0, 0xFF7828)
    val im = I.trhlina; val zh = 320.0
    stream(c, s, .9, 1.2, 100.0, false)
    cust({ g ->
        val o = eo(clamp(t / .45)) * clamp((E - t) / .35); val w = zh * im.h / im.w * (.75 + .08 * sin(T * 21)) * o
        g.add { g.alpha = .6 * o; g.blit(glow(0xFF5A14), cx, cy, 260 * o + 40, zh * 1.25); g.alpha = .5 * o; g.blit(glow(0xFF9646), cx, cy, 130 * o, zh) }
        // Trhlina = prasklina postavená svisle: žhavé okraje a černý střed
        g.at(cx, cy, PI / 2) {
            g.add { g.alpha = o; g.img(im, -zh / 2 * 1.06, -w * 1.15, zh * 1.06, w * 2.3) }
            g.alpha = o; g.img(I.crackD, -zh / 2, -w * .8, zh, w * 1.6)
        }
        g.add { for (i in 0 until 10) { val q = (T * .55 + i / 10.0) % 1.0; val a = i * 2.4 + T * 2.2; val r = 190 * (1 - q); g.alpha = .7 * o * sin(q * PI); g.blit(glow(0xFFA03C), cx + cos(a) * r, cy + sin(a) * r * .7, 20) } }
    }) { dt ->
        t += dt; l.i = clamp(t / .4) * clamp((E - t) / .5) * (.8 + .2 * sin(T * 17)); val on = t > .4 && t < E - .5
        if (on) {
            shake = max(shake, 2.5); b.shake = max(b.shake, 3.0)
            if (R() < dt * 16) { val a = rnd(0, FX_TAU); bolt(cx + cos(a) * rnd(90, 190), cy + sin(a) * rnd(80, 150), cx, cy + rnd(-90, 90), 90.0, .13) }
            if (R() < dt * 46) { val (x, y) = b.spot(); spark(x, y, (cx - x) * 2.4, (cy - y) * 2.4, pickC(0xFF8C28, 0xFFC86E), .42, 0, drag = 0) }
        }
        if (n < 4 && t > .55 + n * .36) {
            n++; snd(FxSnd.KAMEN, .8); stop = .04; shake = max(shake, 13.0); b.shake = 14.0; val (x, y) = b.spot(.25, .75, .2, .8)
            repeat(11) { stone(x, y, (cx - x) * rnd(1.2, 2.6) + rnd(-60, 60), (cy - y) * rnd(1.2, 2.6) - 160, rnd(4, 12)) }; spr(glow(0xFF8C32), x, y, 40, 170, .22, add = true, rot = 0.0, layer = 2, ease = 1)
            val (u, v) = b.inv(x, y); crack(b, u, v, if (b.wall) .6 else .34, 3.0); onHit(n / 4.0)
        }
        if (t > 1.9) onHeal()
        if (t > E - .6) dimTo = 0.0
        if (t > E) { l.dead = true; repeat(26) { val a = rnd(0, FX_TAU); val k = rnd(60, 360); spark(cx, cy, cos(a) * k, sin(a) * k, 0xFFAA46, rnd(.3, .7), 200) }; false } else true
    }
}
