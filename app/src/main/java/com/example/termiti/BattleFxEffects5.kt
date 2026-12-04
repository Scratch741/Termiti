package com.example.termiti

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects5.kt – karty z verze 0.10.3 (Průlom, Žoldnéřská skupina, Lámač bran, Meteor, Obléhací věž,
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

/** Žoldnéřská skupina: šest rychlých seků mečem, sekerou a kyjem střídavě z obou stran. */
internal fun BattleFx.mercenaries() {
    val kinds = intArrayOf(0, 2, 3, 0, 2, 0); val n = kinds.size
    for (i in 0 until n) slash(if (i % 2 == 0) dir else -dir, rnd(.6, .72), i * .2, kinds[i], (i + 1.0) / n, shot(i, n))
}

/** Lámač bran: okované beranidlo s rozžhavenou hlavicí udeří dvakrát, při každém úderu vyšlehne sprška jisker, napodruhé brána povolí a třísky letí až na hrad. */
internal fun BattleFx.gateBreaker() {
    val b = wallT(); val d = dir; val w = 250.0; val h = w * I.beran.h / I.beran.w; val edge = b.cx - d * b.side * .2; val y = GY - h * .75
    val iron = I.beran.tint(0x9C948C, 0x06080C); var age = 0.0; var hits = 0; dimTo = .32
    val T0 = .4; val T1 = .9; val T2 = 1.08; val T3 = 1.3; val T4 = 1.46; val E = T4 + 1.2
    val c = if (target.flip) ec else pc; val l = light(edge, y, 240, 0, 0xFF7A28)
    fun pos() = when {
        age < T0 -> -120 - 150 * (1 - eo(age / T0))
        age < T1 -> lerp(-120, -300, eo((age - T0) / (T1 - T0)))
        age < T2 -> lerp(-300, -6, ((age - T1) / (T2 - T1)).pow(2.2))
        age < T3 -> lerp(-6, -170, eo((age - T2) / (T3 - T2)))
        age < T4 -> lerp(-170, 10, ((age - T3) / (T4 - T3)).pow(2.0))
        else -> 10 - 56 * eo(clamp((age - T4) / .6))
    }
    fun heat() = clamp(age / .8) * (if (age > T4) clamp(1 - (age - T4) / .9) else 1.0) * (.85 + .15 * sin(T * 21))
    // Úder: sprška jisker, záblesk a kousky železa; druhý rozbije bránu
    fun strike(big: Boolean) {
        val ix = edge + d * (if (big) 14 else 8); val k = if (big) 1.0 else .6
        stop = if (big) .12 else .06; shake = if (big) 28.0 else 15.0; b.shake = if (big) 24.0 else 12.0; flash = .05 * k; flashC = 0xFFC88C
        light(ix, y, 340 * k + 60, 1.4 * k, 0xFFA050, 5); spr(glow(0xFFF0CD), ix, y, 70 * k, 260 * k, .14, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
        repeat((70 * k).toInt()) { val a = rnd(-1.3, 1.3); val v = rnd(220, 760); spark(ix, y + rnd(-26, 26), -d * cos(a) * v, sin(a) * v - rnd(60, 220), pickC(0xFFE6A0, 0xFFB45A, 0xFF8C32, 0xFFFFFF), rnd(.3, .9), 520, rnd(1.2, 2.6)) }
        repeat((16 * k).toInt()) { spark(ix, y + rnd(-30, 30), d * rnd(40, 420), rnd(-380, 40), pickC(0xFFE6A0, 0xFFB45A), rnd(.2, .5)) }
        repeat((10 * k).toInt()) { smoke(ix + rnd(-10, 10), y + rnd(-44, 44), rnd(-150, 150), rnd(-110, 30), 40, rnd(140, 210), rnd(.9, 1.6), .8, I.dustS) }
        val uv = b.inv(ix + d * b.s * .1, y); crack(b, uv.x, uv.y, .75 * k); scorch(b, ix + d * 10, y, .35 * k, cool = .02)
        if (big) {
            snd(FxSnd.DREVO, 1.0); repeat(30) { stone(ix, y + rnd(-50, 50), d * rnd(-260, 440), rnd(-480, 20), rnd(4, 14)) }; repeat(26) { stone(b.cx, GY - 70, d * rnd(120, 620), rnd(-460, -60), rnd(4, 12), 0x6A4A2C) }
            repeat(7) { dust(b.cx + rnd(-.5, .5) * b.side, GY - 4, 1, .9) }; dimTo = 0.0; onHit(1.0)
        } else { snd(FxSnd.DREVO, .7); repeat(10) { stone(ix, y + rnd(-40, 40), -d * rnd(-80, 260), rnd(-360, 20), rnd(3, 8)) }; onHit(.55) }
    }
    cust({ g ->
        val al = clamp(age / .25) * clamp((E - age) / .4); val x = edge + d * pos(); val hk = heat()
        g.alpha = al * .6; g.oval(x - d * w / 2, GY + 4, w * .5, 9, 0)
        g.at(x, y, 0.0, d < 0) {
            val fast = (age > T1 && age < T2) || (age > T3 && age < T4)
            if (fast) for (i in 3 downTo 1) { g.alpha = al * .13; g.img(iron, -w - i * 26, -h / 2, w, h) }
            g.alpha = al; g.img(iron, -w, -h / 2, w, h)
            // rozžhavená okovaná hlavice
            g.add { g.alpha = al * .75 * hk; g.img(glow(0xFF5A14), -w * .26, -h * .5, w * .32, h); g.alpha = al * .8 * hk; g.img(glow(0xFFC878), -w * .14, -h * .28, w * .16, h * .56) }
        }
    }) { dt ->
        age += dt; val x = edge + d * pos(); l.x = x; l.y = y; l.i = .5 * heat()
        if (age < T4 && R() < dt * 26 * heat()) spark(x - d * rnd(0, 30), y + rnd(-18, 18), -d * rnd(20, 160), rnd(-160, -30), pickC(0xFFB45A, 0xFF8C32), rnd(.3, .6), 300, rnd(1, 1.8))
        if (((age > T1 && age < T2) || (age > T3 && age < T4)) && R() < dt * 60) dust(x - d * rnd(.1, .9) * w, GY - 2, 1, .5)
        if (hits == 0 && age > T2) { hits = 1; strike(false) }
        if (hits == 1 && age > T4) { hits = 2; strike(true) }
        if (age > E) { l.dead = true; false } else true
    }
    at(T4 + .24) { snd(FxSnd.TEZKY, .7); shake = max(shake, 10.0); c.shake = 10.0; val (x, y) = c.spot(.3, .6, .4, .8); repeat(14) { stone(x, y, rnd(-160, 160), rnd(-260, 20), rnd(4, 10)) }; dust(x, y, 5, .9) }
}

/** Meteor: z rudě rozžhavených mraků se šikmo řítí hořící balvan s ohonem plamenů a kouře, dopad rozmetá oheň a kamení. */
internal fun BattleFx.meteor() {
    val b = target; val d = dir; val (u, v) = b.surf(.4, .6, .3, .6); val (x1, y1) = b.P(u, v); val x0 = x1 - d * 640; val y0 = -150.0
    val rock = I.balvan.tint(0x8A5A44, 0x2A0C00); val core = I.balvan.tint(0xFFB070, 0x401400)
    val T0 = .3; val T1 = 1.2; var t = 0.0; var done = false; dimTo = .62; val l = light(x0 + d * 120, 0.0, 380, 0, 0xFF6A1E)
    val a = kotlin.math.atan2(y1 - y0, x1 - x0); val px = -sin(a); val py = cos(a)
    fun q() = ((t - T0) / (T1 - T0)).coerceIn(0.0, 1.0).pow(1.6)
    fun pos(q: Double) = V(lerp(x0, x1, q), lerp(y0, y1, q))
    // Rudá záře v mracích, odkud meteor vyletí
    cust({ g -> val m = clamp(t / T0) * clamp((T1 + .35 - t) / .5); g.add { g.alpha = .75 * m; g.blit(glow(0xFF4A10), x0 + d * 160, 0.0, 820, 260); g.alpha = .7 * m; g.blit(glow(0xFFB45A), x0 + d * 120, -10.0, 340, 110) } }, back = true) { t < T1 + .4 }
    cust({ g ->
        if (t <= T0 || done) return@cust
        val qq = q(); val p = pos(qq); val z = lerp(70, 150, qq); val wob = sin(T * 37) * .06
        // ohon: rozžhavený klín za balvanem
        g.add {
            for (i in 10 downTo 1) { val w = pos(qq - i * .035); val k = 1 - i / 11.0; g.alpha = .55 * k; g.blit(glow(if (i < 4) 0xFFD08A else 0xFF5A14), w.x, w.y, z * (1.4 + k)) }
            g.at(p.x, p.y, a + PI) { g.alpha = .9; g.img(I.beam, -z * .2, -z * .55, z * 6.5, z * 1.1); g.alpha = .7; g.img(I.beam, -z * .1, -z * .22, z * 4.2, z * .44) }
            g.alpha = .85; g.blit(glow(0xFF8C32), p.x, p.y, z * 3.0); g.alpha = 1.0; g.blit(glow(0xFFE6B4), p.x, p.y, z * 1.25)
        }
        // balvan: tmavá kůra, žhavé jádro prosvítá, čelo plamenů
        g.at(p.x, p.y, T * 4 * d) { g.alpha = 1.0; g.img(rock, -z / 2, -z / 2, z, z * rock.h / rock.w); g.add { g.alpha = .55 + .2 * sin(T * 23); g.img(core, -z * .42, -z * .42, z * .84, z * .84 * rock.h / rock.w) } }
        g.add { g.at(p.x, p.y, a + wob) { g.alpha = .95; g.blit(I.fire[(T * 18).toInt() and 3], z * .32, 0.0, z * 1.15, z * .95); g.alpha = .8; g.blit(I.swirl[(T * 14).toInt() and 3], z * .1, 0.0, z * 1.3, z * 1.3, T * 9) } }
    }) { dt ->
        t += dt
        if (t > T0 && !done) {
            val qq = q(); val p = pos(qq); val z = lerp(70, 150, qq); val vx = (x1 - x0) / (T1 - T0) * 1.6 * qq.pow(.375); val vy = (y1 - y0) / (T1 - T0) * 1.6 * qq.pow(.375)
            l.x = p.x; l.y = p.y; l.r = 520.0; l.i = .6 + .6 * qq + .1 * sin(T * 40); shake = max(shake, 1 + 7 * qq)
            // plameny a kouř strhávané za letu
            for (i in 0..2) { val o = rnd(-.35, .35) * z; spr(pick(I.fire), p.x + px * o, p.y + py * o, rnd(60, 110) * z / 110, rnd(6, 16), rnd(.25, .55), -vx * .08 + rnd(-30, 30), -vy * .08 + rnd(-40, 10), add = R() < .4, al = .95, vr = rnd(-5, 5), fi = .05) }
            if (R() < dt * 46) smoke(p.x - cos(a) * z * .6, p.y - sin(a) * z * .6, -vx * .05 + rnd(-20, 20), rnd(-50, -10), z * .5, rnd(130, 200), rnd(1, 1.8), .65)
            if (R() < dt * 60) spark(p.x, p.y, -vx * .2 + rnd(-140, 140), -vy * .2 + rnd(-140, 60), pickC(0xFFBE5A, 0xFF8C32, 0xFFE1A0), rnd(.4, .9), 200)
            if (R() < dt * 10) stone(p.x, p.y, -vx * .15 + rnd(-90, 90), rnd(-120, 40), rnd(3, 6), 0x5A3426)
        }
        if (!done && t >= T1) {
            done = true; stop = .14; shake = 38.0; b.shake = 26.0; flash = .2; flashC = 0xFFC88C; dimTo = 0.0; l.dead = true
            snd(FxSnd.VYBUCH, 1.3); snd(FxSnd.TEZKY, 1.0); at(.12) { snd(FxSnd.KAMEN, .9) }; at(.2) { snd(FxSnd.OHEN, 1.0) }
            explosion(x1, y1, 1.6); at(.1) { explosion(x1 - d * rnd(30, 60), y1 + rnd(-60, -20), .7) }; at(.24) { explosion(x1 + rnd(-50, 50), y1 + rnd(20, 60), .55) }
            light(x1, y1, 760, 1.8, 0xFF8C3C, 1.6)
            repeat(30) { stone(x1, y1, d * rnd(-200, 520), rnd(-640, -60), rnd(5, 16), 0x5A3426) }
            repeat(18) { spr(pick(I.fire), x1, y1, rnd(70, 130), rnd(14, 30), rnd(.6, 1.1), d * rnd(-160, 420), rnd(-420, -80), drag = 1.6, ay = 380, add = R() < .3, al = .95, vr = rnd(-5, 5), fi = .04) }
            scorch(b, x1, y1, if (b.wall) .75 else .46); crack(b, u, v, if (b.wall) .9 else .55); onHit(1.0)
            repeat(46) { at(rnd(.1, 2.0)) { val (fx, fy) = b.spot(u - .2, u + .2, v - .18, v + .2); flame(fx, fy, rnd(60, 110)) } }
            spr(glow(0xFF9650), x1, GY, 240, 900, .6, sx = .13, wide = true, add = true, al = .6, rot = 0.0, layer = 1, ease = 1)
            repeat(8) { dust(b.cx + rnd(-220, 220), GY - 5, 1, 1.3) }
        }
        t < T1 + 2.2
    }
    // Rázová vlna po zemi
    at(T1) { var r = 0.0; cust({ g -> val e = clamp(r / .7); g.add { g.alpha = (1 - e) * .9; g.at(x1, GY, sy = .22) { g.arc(0, 0, 70 + 460 * eo(e), 0.0, FX_TAU, 0xFFA050, 18 * (1 - e) + 2) } } }) { dt -> r += dt; r < .7 } }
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
            n++; snd(FxSnd.VYBUCH, .8); stop = .04; shake = max(shake, 13.0); b.shake = 14.0; val (x, y) = b.spot(.25, .75, .2, .8)
            repeat(11) { stone(x, y, (cx - x) * rnd(1.2, 2.6) + rnd(-60, 60), (cy - y) * rnd(1.2, 2.6) - 160, rnd(4, 12)) }; spr(glow(0xFF8C32), x, y, 40, 170, .22, add = true, rot = 0.0, layer = 2, ease = 1)
            val (u, v) = b.inv(x, y); crack(b, u, v, if (b.wall) .6 else .34, 3.0); onHit(n / 4.0)
        }
        if (t > 1.9) onHeal()
        if (t > E - .6) dimTo = 0.0
        if (t > E) { l.dead = true; repeat(26) { val a = rnd(0, FX_TAU); val k = rnd(60, 360); spark(cx, cy, cos(a) * k, sin(a) * k, 0xFFAA46, rnd(.3, .7), 200) }; false } else true
    }
}

/** Daň z chaosu: nad vlastním hradem se roztočí ohnivý vír chaosu, vystřelí mohutnou kometu s ohonem a kroužícími jiskrami,
 *  dopad roztrhne výboje a rázovou vlnu a žhavé úlomky „daně" se vrátí do vlastního hradu. */
internal fun BattleFx.chaosTax() {
    val b = target; val s = src(); val d = dir; val steal = cur.selfGain > 0; val cx = s.cx + d * 70; val cy = max(110.0, GY - s.s * s.hv - 70)
    val (u, v) = b.surf(.36, .6, .3, .62); val (x1, y1) = b.P(u, v)
    val T0 = .45; val T1 = .95; var t = 0.0; var x = cx; var y = cy; var hit = false; dimTo = .5
    val l = light(cx, cy, 300, 0, 0xFF8228)
    fun z() = if (t < T0) 30 + 70 * eo(clamp(t / T0)) else 100.0
    // nabíjení: vír nad hradem
    cust({ g ->
        if (t >= T1) return@cust
        val k = clamp(t / .2); val zz = z() * (1 + .06 * sin(T * 29))
        val ax = if (t < T0) cx else x; val ay = if (t < T0) cy else y
        if (t > T0) {   // ohon: rozžhavená stopa a blesková kopí
            val a = kotlin.math.atan2(y1 - cy, x1 - cx); val q = clamp((t - T0) / (T1 - T0))
            g.add { for (i in 1..9) { val w = (q - i * .045).coerceAtLeast(0.0).let { e -> e.pow(1.3) }; val px = lerp(cx, x1, w); val py = lerp(cy, y1, w); g.alpha = .5 * (1 - i / 10.0); g.blit(glow(if (i < 3) 0xFFC86E else 0xFF5A14), px, py, zz * (1.5 - i * .08)) }
                g.at(ax, ay, a) { g.alpha = .95; g.img(I.bolt[(T * 24).toInt() % 4], -zz * 3.4, -zz * .55, zz * 3.6, zz * 1.1); g.alpha = .7; g.img(I.bolt[(T * 24 + 2).toInt() % 4], -zz * 2.6, -zz * .35, zz * 2.8, zz * .7) } }
        }
        g.add { g.alpha = .6 * k; g.blit(glow(0xFF5A14), ax, ay, zz * 3.2) }
        for (q in 0..2) { g.plus = q > 0; g.alpha = k * .9; val r = zz * (1.1 - q * .25); g.blit(I.swirl[((T * 14).toInt() + q) % 4], ax, ay, r, r, T * (6 + q * 3) * d + q) ; g.plus = false }
        g.add { g.alpha = k; g.blit(glow(0xFFE6B4), ax, ay, zz * .7); g.blit(glow(0xFFFFFF), ax, ay, zz * .25)
            // kroužící jiskry kolem jádra
            for (i in 0 until 6) { val a = T * 9 + i * FX_TAU / 6; val r = zz * (.75 + .1 * sin(T * 7 + i)); g.alpha = .9 * k; g.blit(glow(0xFFB45A), ax + cos(a) * r, ay + sin(a) * r * .6, zz * .28) } }
    }) { dt ->
        t += dt
        if (t < T0) {
            l.i = .9 * clamp(t / T0); shake = max(shake, 2 * t / T0)
            if (R() < dt * 70) { val a = rnd(0, FX_TAU); val r = rnd(90, 170); spark(cx + cos(a) * r, cy + sin(a) * r, -cos(a) * r * 3, -sin(a) * r * 3, pickC(0xFF8C28, 0xFFC86E), .3, 0) }
        } else if (t < T1) {
            val e = ((t - T0) / (T1 - T0)).pow(1.3); x = lerp(cx, x1, e); y = lerp(cy, y1, e) + sin(t * 30) * 6; l.x = x; l.y = y; l.i = 1.2; l.r = 360.0
            if (R() < dt * 120) spark(x, y, rnd(-120, 120) - d * 160, rnd(-120, 80), pickC(0xFF8C28, 0xFFC86E, 0xFFE6B4), rnd(.3, .6), 200)
            if (R() < dt * 30) smoke(x, y, rnd(-20, 20), rnd(-40, -10), 30, rnd(80, 120), rnd(.5, .9), .45)
        } else if (!hit) {
            hit = true; l.dead = true; dimTo = 0.0; stop = .08; shake = 20.0; b.shake = 16.0; flash = .08; flashC = 0xFFB46E
            snd(FxSnd.BLESK, .9); snd(FxSnd.VYBUCH, .8)
            explosion(x1, y1, .8); light(x1, y1, 480, 1.6, 0xFF8C32, 3)
            repeat(7) { val a = rnd(0, FX_TAU); bolt(x1, y1, x1 + cos(a) * rnd(110, 210), y1 + sin(a) * rnd(90, 170), 110.0, .26) }
            repeat(50) { val a = rnd(0, FX_TAU); val q = rnd(120, 620); spark(x1, y1, cos(a) * q, sin(a) * q - 80, pickC(0xFF8C28, 0xFFC86E, 0xFFFFFF)) }
            repeat(14) { stone(x1, y1, rnd(-260, 160) * d, rnd(-380, -40), rnd(4, 11)) }
            scorch(b, x1, y1, if (b.wall) .6 else .36); crack(b, u, v, if (b.wall) .8 else .45, 3.2); onHit(1.0)
            // rázový prstenec
            var r = 0.0; cust({ g -> val e = clamp(r / .5); g.add { g.alpha = (1 - e) * .9; g.at(x1, y1, sy = .75) { g.arc(0, 0, 40 + 260 * eo(e), 0.0, FX_TAU, 0xFFB45A, 12 * (1 - e) + 1.5) } } }) { d2 -> r += d2; r < .5 }
            // daň: žhavé úlomky letí obloukem do vlastního hradu (jen když podmínka platila a hrad přibyl)
            if (steal) repeat(12) { val zz = rnd(6, 11); val hi = rnd(-200, -80); var q = -rnd(0, .3); val (ex, ey) = s.spot(.35, .65, .35, .8)
                cust({ g -> if (q > 0) { val e = q * q * (3 - 2 * q); val px = lerp(x1, ex, e); val py = lerp(y1, ey, e) + hi * 4 * e * (1 - e); g.add { g.alpha = .7; g.blit(glow(0xFF8228), px, py, zz * 7) }; g.alpha = 1.0; g.blit(I.balvan.tint(0xFFB070, 0x401400), px, py, zz * 2.2, zz * 2.2, q * 9) } }) { d2 -> q += d2 / .8; if (q >= 1) { spark(ex, ey, rnd(-80, 80), rnd(-140, -20), 0xFFC86E, .4); false } else true } }
            if (steal) at(1.05) { onHeal(); light(s.cx, GY - s.s * .4, 320, .8, 0xFF8C32, 2); repeat(16) { val (ex, ey) = s.spot(.3, .7, .3, .8); spark(ex, ey, rnd(-90, 90), rnd(-180, -40), pickC(0xFFC86E, 0xFFE6B4), .5) } }
        }
        t < T1 + 2.1
    }
}

/** Krvavý pakt: nad vlastním hradem se rozzáří krvavý kruh run, rituální dýka se zabodne do hradu
 *  a vytrysklá krev se v ohni promění v chaos. */
internal fun BattleFx.bloodPact() {
    val b = target; val (u, v) = b.surf(.42, .58, .3, .45); val (x1, y1) = b.P(u, v); val im = I.mecK; val ln = 250.0; val h = ln * im.h / im.w
    // dýka míří šikmo ze strany bojiště: rukojeť nahoře směrem ke středu
    val sd = if (b.cx < W / 2) 1.0 else -1.0; val ang = PI / 2 + .6 * sd; val hx = -cos(ang); val hy = -sin(ang)
    val cy = y1 - 10; val T1 = .55; val T2 = .7; val E = 2.0; var t = 0.0; var hit = false; dimTo = .5
    val l = light(x1, y1 - 60, 300, 0, 0xFF2828)
    cust({ g ->
        val k = env(t, .25, E - .3, .3)
        // kruh run nad hradem
        g.at(x1, cy, sy = .32) { g.add { g.alpha = .55 * k; g.blit(glow(0xC81E1E), 0, 0, 260) }
            g.alpha = .9 * k; g.arc(0, 0, 120 * k, 0.0, FX_TAU, 0xE63C3C, 3.0); g.arc(0, 0, 92 * k, 0.0, FX_TAU, 0xFF7850, 2.0)
            for (i in 0 until 10) g.at(0.0, 0.0, T * 1.4 + i / 10.0 * FX_TAU) { g.rect(98 * k, -3, 18 * k, 6, 0xFF8C6E) } }
        // dýka: vznáší se, pak se zabodne
        val off = if (t < T1) 90 + sin(t * 9) * 6 else if (t < T2) lerp(90, -18, ((t - T1) / (T2 - T1)).pow(2)) else -18.0
        val al = clamp(t * 5) * clamp((E - .2 - t) / .4)
        g.add { g.alpha = al * .5; g.blit(glow(0xFF2828), x1 + hx * (off + ln * .5), y1 + hy * (off + ln * .5), ln * .9, ln * .5) }
        g.at(x1 + hx * off, y1 + hy * off, ang) { g.alpha = al; g.img(im, -ln, -h / 2, ln, h); g.add { g.alpha = al * .4; g.img(glow(0xFF5050), -ln, -h, ln, h * 2) } }
    }) { dt ->
        t += dt; l.i = env(t, .3, E - .3, .3) * .9
        if (t < T1 && R() < dt * 30) { val a = rnd(0, FX_TAU); spark(x1 + cos(a) * 120, cy + sin(a) * 38, 0, rnd(-120, -40), pickC(0xFF5050, 0xFFA078), rnd(.3, .6), 0) }
        if (!hit && t >= T2) { hit = true; snd(FxSnd.KREV, .9); snd(FxSnd.TEMNY, .6); stop = .06; shake = max(shake, 9.0); b.shake = 9.0; flash = .06; flashC = 0xFF3C3C
            crack(b, u, v, .45); repeat(30) { val a = rnd(-PI, 0); val q = rnd(80, 420); spark(x1, y1, cos(a) * q, sin(a) * q, pickC(0xB41414, 0xE63232, 0x8C0A0A), rnd(.4, .8), 700, rnd(2, 4)) }
            repeat(5) { spr(I.blood[it and 3], x1 + rnd(-30, 30), y1 + rnd(-20, 20), 40, rnd(110, 160), rnd(.5, .8), rnd(-60, 60), rnd(-120, -20), al = .9, rot = rnd(0, FX_TAU)) }
            onHit(1.0) }
        // krev stoupá a hoří – mění se v chaos
        if (hit && t < E - .4 && R() < dt * 40) { val x = x1 + rnd(-40, 40); spark(x, y1, rnd(-30, 30), rnd(-260, -120), if (t < 1.1) 0xD22828 else pickC(0xFF8C32, 0xFFC86E), rnd(.5, .9), -80, rnd(2, 3)) }
        if (hit && t > 1.0 && t < 1.5 && R() < dt * 14) smoke(x1 + rnd(-30, 30), y1 - 40, rnd(-20, 20), rnd(-90, -50), 30, rnd(80, 120), rnd(.6, .9), .4)
        if (t >= 1.15 && t - dt < 1.15) { snd(FxSnd.OHEN, .6); light(x1, y1 - 60, 260, .9, 0xFF8C32, 2) }
        if (t > E) { l.dead = true; dimTo = 0.0; false } else true
    }
}

/** Živá hradba: z vlastní hradby se vytrhávají kvádry a jeden po druhém letí na soupeře; hradba se zhroutí. */
internal fun BattleFx.livingWall() {
    val w = (if (dir > 0) pw else ew).let { if (it.ready) it else src() }; val d = dir; val n = 7
    cur.selfHit = true; onHeal()
    snd(FxSnd.TEZKY, .8); shake = max(shake, 6.0); w.shake = 12.0; dimTo = .3
    repeat(6) { dust(w.cx + rnd(-40, 40), GY - 4, 1, 1.0) }
    for (i in 0 until n) at(i * .1) {
        val (u, v) = w.surf(.2, .8, .15, .8); val p = w.P(u, v)
        crack(w, u, v, .35); w.shake = max(w.shake, 6.0); snd(FxSnd.TEZKY, .35)
        repeat(4) { stone(p.x, p.y, d * rnd(-40, 160), rnd(-220, -20), rnd(2, 5), 0x8A8478) }
        hurl(0.0, rnd(.85, 1.05), rnd(-.12, .12), (i + 1.0) / n, I.cihla, from = V(p.x + d * 20, p.y - 10))
    }
    at(1.4) { dimTo = 0.0 }
}

/** Nekromant: z vlastní strany se zvednou zelení duchové (zahozené karty) a obloukem se vrhnou na cíl. */
internal fun BattleFx.necro() {
    val b = target; val s = src(); val d = dir; val n = 8; dimTo = .55
    snd(FxSnd.TEMNY, .8)
    val l = light(s.cx + d * 90, GY - 60, 300, .8, 0x50FF78, 2)
    repeat(16) { smoke(s.cx + d * rnd(20, 180), GY - rnd(0, 20), rnd(-20, 20), rnd(-60, -20), 30, rnd(80, 130), rnd(.8, 1.4), .55, I.green) }
    for (i in 0 until n) at(.3 + i * .11) {
        val x0 = s.cx + d * rnd(40, 170); val y0 = GY - rnd(10, 40); val (u, v) = b.surf(.3, .7, .25, .7); val (x1, y1) = b.P(u, v)
        var t = 0.0; val F = .72; val bow = rnd(120, 260); var x = x0; var y = y0
        cust({ g -> g.add { g.alpha = .7; g.blit(glow(0x50FF78), x, y, 76); g.alpha = 1.0; g.blit(glow(0xDCFFE6), x, y, 22) } }) { dt ->
            t += dt; val e = clamp(t / F); x = lerp(x0, x1, e); y = lerp(y0, y1, e) - bow * 4 * e * (1 - e)
            if (R() < dt * 50) smoke(x, y, rnd(-20, 20), rnd(-30, 0), 14, rnd(40, 60), rnd(.4, .7), .5, I.green)
            if (e >= 1) {
                snd(FxSnd.TEMNY, .3); b.shake = max(b.shake, 6.0); shake = max(shake, 3.0); light(x1, y1, 200, .8, 0x50FF78, 4)
                repeat(12) { spark(x1, y1, rnd(-220, 220), rnd(-280, 40), pickC(0x78FF96, 0xC8FFD2), rnd(.3, .6)) }
                scorch(b, x1, y1, if (b.wall) .25 else .14); onHit((i + 1.0) / n); false
            } else true
        }
    }
    at(1.6) { l.dead = true; dimTo = 0.0 }
}

/** Neprůrazná magie: nad vlastním hradem a hradbou vyroste fialová kopule s runami, ve vrcholu zazáří. */
internal fun BattleFx.wardRise() {
    val c = src(); val w = if (c === pc) pw else ew; val cx = if (w.ready) (c.cx + w.cx) / 2 else c.cx; val cy = GY
    val rx = 230.0; val ry = 260.0; var t = 0.0; val G = .65; val E = 1.9; dimTo = .35
    val l = light(cx, cy - 120, 420, 0, 0xB48CFF)
    snd(FxSnd.KOUZLO, .9)
    cust({ g ->
        val k = eo(clamp(t / G)); val a = clamp((E - t) / .5)
        g.at(cx, cy, sy = ry / rx) {
            g.add { g.alpha = .35 * a; g.blit(glow(0x9A6BFF), 0, -rx * .4 * k, rx * 2.0 * k) }
            g.alpha = .9 * a; g.arc(0, 0, rx * k, PI, FX_TAU, 0xD9C4FF, 4.0); g.arc(0, 0, rx * k * .93, PI, FX_TAU, 0x9A6BFF, 2.0)
            for (i in 0 until 14) { val an = PI + ((i / 14.0 + T * .12) % 1.0) * PI; g.at(0.0, 0.0, an) { g.rect(rx * k * .9, -3, 14, 6, 0xF0E6FF) } }
        }
    }) { dt ->
        t += dt; l.i = env2(t, G, E)
        if (t < G && R() < dt * 60) { val an = rnd(PI, FX_TAU); spark(cx + cos(an) * rx * eo(t / G), cy + sin(an) * ry * eo(t / G), 0, rnd(-60, -10), pickC(0xD9C4FF, 0xB48CFF), rnd(.4, .8), 0) }
        if (t >= G && t - dt < G) { snd(FxSnd.ZVON, .6); flash = max(flash, .08); flashC = 0xC8B4FF; repeat(30) { val an = rnd(PI, FX_TAU); spark(cx + cos(an) * rx, cy + sin(an) * ry, cos(an) * rnd(40, 160), sin(an) * rnd(40, 160), pickC(0xF0E6FF, 0xB48CFF), rnd(.4, .8), 60) }; onHeal() }
        if (t > E) { l.dead = true; dimTo = 0.0; false } else true
    }
}
private fun env2(t: Double, g: Double, e: Double) = (if (t < g) t / g else 1.0) * ((e - t) / .5).coerceIn(0.0, 1.0)

/** Hlava hydry: zelená dračí hlava vyrazí ze strany, sevře čelisti na stavbě a zase se stáhne. */
internal fun BattleFx.hydraBite() {
    val b = target; val d = dir; val (u, v) = b.surf(.35, .65, .3, .6); val (x1, y1) = b.P(u, v)
    val shut = I.hlava.tint(0x9CD88C, 0x062008); val open = I.tlama.tint(0xA8E08C, 0x062008)
    val w = 380.0; val h = w * 2 / 3; val A = .28; val B = .42; val E = .95; var t = 0.0; var hit = false; dimTo = .25
    snd(FxSnd.SVIST, .5)
    cust({ g ->
        val q = if (t < A) eo(t / A) else if (t < B) 1.0 else 1 - eo(clamp((t - B) / (E - B)))
        val mx = x1 - d * (300 * (1 - q) + 10); val my = y1 + 60 * (1 - q)
        val al = clamp(t * 8) * clamp((E - t) / .2)
        g.add { g.alpha = .4 * al; g.blit(glow(0x8CE646), mx, my, 160) }
        g.at(mx, my, 0.0, d < 0) { g.alpha = al; g.img(if (t < A * .7 || t > B + .1) open else shut, -w * .63, -h * .5, w, h) }
    }) { dt ->
        t += dt
        if (!hit && t >= A) { hit = true; snd(FxSnd.KREV, .6); snd(FxSnd.SEK, .5); stop = .05; shake = max(shake, 7.0); b.shake = 9.0
            repeat(18) { spark(x1, y1, -d * rnd(-80, 300), rnd(-260, 60), pickC(0x8CE646, 0xC8F08C, 0xFFFFFF), rnd(.3, .6)) }
            gash(b, V(u - .04, v - .07), V(u + .03, v + .07), .02, 0.0, 1.4); onHit(1.0) }
        if (t > E) { dimTo = 0.0; false } else true
    }
}
