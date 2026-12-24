package com.example.termiti

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects13.kt – předměty a místa z obrázků karet (výřezy a svítivé textury z tools/fx_pozy.py):
// Prokletý idol (177), Anarchie (C12), Prázdná mysl (C20), Katedrála (149), Nedobytná pevnost (096), Mor (C50),
// Chaotická krize (C09), Velká sabotáž (C16), Skrytá bomba (C36) a Krvácení (179).
// ============================================================

/** Plamínky v řadě široké [w]; volá se každý snímek, [rate] = kusů za vteřinu. */
private fun BattleFx.burnRow(x: Double, y: Double, w: Double, s: Double, rate: Double, dt: Double) { if (R() < dt * rate) flame(x + rnd(-w, w) * .5, y, rnd(s * .7, s * 1.2)) }

// ── Prokletý idol ────────────────────────────────────────────────────────────
/** Prokletý idol: ze země vyjede obsidiánová modla, rozžhnou se jí všechny oči a z tlamy vychrlí na hrad kletbu. */
internal fun BattleFx.idolCurse() {
    val b = target; val d = dir; val im = I.idol; val zh = 235.0; val zw = zh * im.w / im.h; val x = (b.cx - d * (b.s * .5 + 210)).coerceIn(120.0, W - 120)
    val WAKE = .6; val FIRE = 1.0; val HIT = 1.42; val OUT = 1.85; val E = 2.3; var t = 0.0; var st = 0; dimTo = .58
    val l = light(x, GY - 130, 420, 0, 0xFF7828); val (tx, ty) = b.P(.45, b.gv - b.hv * .5); val mx = x + d * 6; val my = GY - zh * .47
    val eyes = arrayOf(V(.29, .30), V(.72, .30), V(.505, .105), V(.27, .155), V(.735, .155)); snd(FxSnd.KAMEN, .8); snd(FxSnd.TEMNY)
    cust({ g ->
        val r = eo(clamp(t / .5)); val o = clamp((t - OUT) / (E - OUT)); val y = GY + 10 + (1 - r) * zh * 1.05 + o * o * zh * 1.05
        val tr = if (t < .5 || t > OUT) 2.5 * sin(t * 85) else if (t in FIRE..HIT) 1.6 * sin(t * 100) else 0.0; val w = clamp((t - WAKE) / .3) * (1 - o)
        g.add { g.alpha = .4 * w; g.blit(glow(0xFF6418), x, GY - zh * .5, 460, 430) }
        g.c.save(); g.c.clipRect(-200f, -900f, (W + 200).toFloat(), (GY + 9).toFloat()); g.alpha = 1.0
        g.at(x + tr, y, if (t in FIRE..HIT) .05 * d else 0.0) {
            g.img(im, -zw / 2, -zh, zw, zh)
            g.add {
                g.alpha = .5 * w * (.8 + .2 * sin(T * 12)); g.img(im, -zw / 2, -zh, zw, zh)
                for ((i, e) in eyes.withIndex()) { val q = clamp((t - WAKE - i * .06) / .1) * (1 - o); g.alpha = .9 * q; g.blit(glow(0xFF7A1E), (e.x - .5) * zw, (e.y - 1) * zh, 46, 36); g.alpha = q; g.blit(glow(0xFFF5D2), (e.x - .5) * zw, (e.y - 1) * zh, 13, 10) }
                g.alpha = clamp((t - FIRE + .2) / .2) * clamp((HIT + .1 - t) / .2); g.blit(glow(0xFF8C28), 0, -zh * .47, zw * .8, 70)
            }
        }
        g.c.restore(); g.alpha = 1.0
    }) { dt ->
        t += dt; val o = clamp((t - OUT) / (E - OUT)); l.i = (if (t > WAKE) .9 else .2) * (1 - o)
        if (t < .5 || t > OUT) { shake = max(shake, 4.0); if (R() < dt * 45) stone(x + rnd(-zw, zw) * .5, GY, rnd(-120, 120), rnd(-300, -90), rnd(3, 8), 0x4A4440); if (R() < dt * 18) dust(x + rnd(-zw, zw) * .5, GY, 1, 1.0) }
        if (t in .3..OUT) for (s in intArrayOf(-1, 1)) burnRow(x + s * zw * .72, GY + 6, 34.0, 44.0, 14.0, dt)
        if (t in WAKE..FIRE) { val a = rnd(0, FX_TAU); val r = rnd(60, 150); spark(mx + cos(a) * r, my + sin(a) * r, -cos(a) * r * 3, -sin(a) * r * 3, 0xFFA046, .3, 0, 2, 0) }
        if (st == 0 && t >= WAKE) { st = 1; snd(FxSnd.ZARE, .6); snd(FxSnd.OHEN, .5) }
        if (st == 1 && t >= FIRE) { st = 2; snd(FxSnd.TEMNY); snd(FxSnd.VICHR, .6) }
        if (t in FIRE..HIT + .05) repeat(3) {                                                              // proud kletby z tlamy
            val v = hypot(tx - mx, ty - my) / .34; val a = atan2(ty - my, tx - mx) + rnd(-.09, .09); val f = R() < .45
            spr(if (f) pick(I.fire) else pick(I.violetSmoke), mx, my, rnd(20, 34), rnd(90, 130), .36, cos(a) * v, sin(a) * v, add = f, al = .9, vr = rnd(-5, 5), sm = !f, fi = .05)
        }
        if (st == 2 && t >= HIT) {
            st = 3; shake = max(shake, 14.0); b.shake = 14.0; stop = .05; explosion(tx, ty, .5); snd(FxSnd.VYBUCH, .8); scorch(b, tx, ty, .34); val (u, v) = b.inv(tx, ty); crack(b, u, v, .5, 1.4); light(tx, ty, 360, 1.1, 0xA050FF, 2)
            repeat(12) { val a = rnd(0, FX_TAU); spr(pick(I.violetSmoke), tx + cos(a) * 40, ty + sin(a) * 40, 60, rnd(150, 220), rnd(.8, 1.4), cos(a) * 80, sin(a) * 50 - 30, al = .8, vr = rnd(-1, 1), drag = 1.6, sm = true) }
            repeat(18) { val a = rnd(0, FX_TAU); spark(tx, ty, cos(a) * rnd(80, 380), sin(a) * rnd(80, 380), pickC(0xB464FF, 0xFF9646), rnd(.4, .9)) }; onHit(1.0)
        }
        if (st == 3 && t >= OUT) { st = 4; dimTo = 0.0; snd(FxSnd.KAMEN, .6) }
        if (t < E) true else { l.dead = true; false }
    }
}

// ── Anarchie ─────────────────────────────────────────────────────────────────
/** Anarchie: uprostřed bojiště vzplane zlatý trůn, převrátí se, vysypou se z něj mince a oheň spolkne soupeřovy zásoby. */
internal fun BattleFx.anarchy() {
    val im = I.trun; val zh = 300.0; val zw = zh * im.w / im.h; val x = W / 2; val d = dir; val gold = I.mince.matrix(1.5f, .6f, .3f, 0f, 70f, 1.1f, .5f, .2f, 0f, 42f, .4f, .2f, .1f, 0f, 6f, 0f, 0f, 0f, 1f, 0f); val FALL = 1.35; val LAND = 1.82; val OUT = 2.3; val E = 2.8; var t = 0.0; var st = 0; dimTo = .6
    val l = light(x, GY - 120, 620, 0, 0xFF7820); snd(FxSnd.OHEN); snd(FxSnd.VICHR, .5)
    cust({ g ->
        val a = clamp(t / .35) * clamp((E - t) / .45); g.add { g.alpha = .5 * a; g.blit(glow(0xC83C14), x, GY - 170, 760, 620); g.alpha = .5 * a; g.blit(glow(0xFF8C28), x, GY, 560, 130) }
        for (i in 0..5) { g.alpha = .6 * a; g.blit(I.dark[i % 4], x + (i - 2.5) * 88, GY - 250 - 34 * sin(t * 1.3 + i * 2), 250, 210, i + t * .3) }; g.alpha = 1.0
    }, back = true) { t < E }
    cust({ g ->
        val a = clamp((t - .05) / .3) * clamp((E - t) / .4); val q = clamp((t - FALL) / (LAND - FALL)).pow(2.2); val bn = if (t > LAND) -.10 * exp(-(t - LAND) * 9) * abs(sin((t - LAND) * 15)) else 0.0
        val rot = d * (1.42 * q + bn + (if (t < FALL) .025 * sin(t * 22) * clamp((t - .7) / .6) else 0.0)); g.alpha = a
        g.at(x + d * zw * .42, GY + 4, rot) { val x0 = -d * zw * .42 - zw / 2; g.img(im, x0, -zh, zw, zh); g.add { g.alpha = .28 * a * (.7 + .3 * sin(T * 17)); g.img(im, x0, -zh, zw, zh) } }; g.alpha = 1.0
    }) { dt ->
        t += dt; l.i = clamp(t / .35) * clamp((E - t) / .5) * rnd(.8, 1.05); val q = clamp((t - FALL) / (LAND - FALL))
        if (t < OUT) {
            burnRow(x, GY + 10, 420.0, 110.0, 60.0, dt); burnRow(x + d * 110 * q, GY - 130 * (1 - q) - 30, 120.0 + 180 * q, 84.0, 34.0 * clamp((t - .4) / .6), dt)
            if (R() < dt * 40) spark(x + rnd(-230, 230), GY - rnd(0, 260), rnd(-50, 50), rnd(-240, -90), pickC(0xFFA03C, 0xFF6428), rnd(.6, 1.2), -60, rnd(1.4, 2.8)); if (R() < dt * 12) smoke(x + rnd(-140, 140), GY - 180, rnd(-40, 40), rnd(-150, -80), 60, rnd(170, 230), rnd(1, 1.6), .6)
        }
        if (st == 0 && t >= .45) { st = 1; steal(listOf(0 to 5, 1 to 5, 2 to 5, 3 to 5), .045, "fire") }
        if (st == 1 && t >= FALL) { st = 2; snd(FxSnd.DREVO); snd(FxSnd.SVIST, .6) }
        if (st == 2 && t >= LAND) {
            st = 3; shake = max(shake, 20.0); stop = .05; snd(FxSnd.TEZKY); snd(FxSnd.KOV); snd(FxSnd.ZISK); dust(x + d * 130, GY, 9, 1.5)
            repeat(34) { spr(gold, x + d * rnd(20, 250), GY - 40, rnd(34, 48), 34, rnd(.8, 1.4), rnd(-300, 300), rnd(-520, -120), ay = 900, vr = rnd(-9, 9), sx = rnd(.4, 1.0), fo = .2, layer = 2) }
            repeat(26) { stone(x + d * rnd(0, 260), GY - 10, rnd(-220, 220), rnd(-420, -60), rnd(3, 9), pickC(0xC89638, 0x7A5A2A, 0x8C1E1E)) }
        }
        dimTo = if (t < OUT) .6 else 0.0
        if (t < E) true else { l.dead = true; false }
    }
}

// ── Prázdná mysl ─────────────────────────────────────────────────────────────
/** Prázdná mysl: nad bojištěm pulzuje žhnoucí mozek s černou dírou, vtáhne tři karty ze soupeřovy ruky a zhasne. */
internal fun BattleFx.emptyMind() {
    val px = W / 2; val py = (GY - 215).coerceAtLeast(190.0); val im = I.mozek; val zh = 300.0; val zw = zh * im.w / im.h; val E = 2.45; val OUT = 1.95; val F = .55; val h = hand3(false); var t = 0.0; var eaten = 0; var st = 0; dimTo = .62
    val l = light(px, py, 460, 0, 0xFF7820); val d = dir; val hx = px - zw * .02; val hy = py - zh * .16; var bite = -1.0
    val cards = Array(3) { doubleArrayOf(.55 + it * .3, h.x + (it - 1) * 130.0, rnd(-1, 1)) }; snd(FxSnd.TEMNY); at(.25) { snd(FxSnd.KOUZLO, .7) }
    cust({ g ->
        val k = eo(clamp(t / .3)) * clamp((E - t) / .35); val o = clamp((t - OUT) / (E - OUT)); val s = (.7 + .3 * k) * (1 + .025 * sin(t * 11) + (if (bite > 0) .10 * exp(-(t - bite) * 9) else 0.0)) * (1 - .35 * o)
        g.add { g.alpha = .5 * k; g.blit(glow(0xFF641E), px, py, 560, 480) }
        for (i in 0..3) { g.alpha = .6 * k; g.blit(I.dark[i], px + cos(t * .7 + i * 1.6) * 120, py + sin(t * .7 + i * 1.6) * 90, 270, 240, i + t * .3) }
        g.alpha = k; g.at(px, py + 4 * sin(t * 3), .03 * sin(t * 2.2), false, s, s) { g.img(im, -zw / 2, -zh / 2, zw, zh); g.add { g.alpha = (.25 + .2 * sin(T * 14)) * k * (1 - o); g.img(im, -zw / 2, -zh / 2, zw, zh) } }
        g.alpha = .9 * k; g.at(hx, hy, t * 3) { g.blit(I.dark[1], 0, 0, 120, 100); g.blit(I.dark[3], 0, 0, 90, 80, -t * 5) }
        for (c in cards) {
            val e = clamp((t - c[0]) / F); if (e <= 0 || e >= 1) continue; val q = e * e; val x = lerp(c[1], hx, q) + sin(q * PI) * 150 * (if (c[2] < 0) -1 else 1); val y = lerp(h.y, hy, q); val z = 104 * (1 - .8 * q); val cw = z * I.karta.w / I.karta.h
            g.add { g.alpha = .5; g.blit(glow(0xFF7828), x, y, z * 1.7) }; g.alpha = clamp(e * 6); g.at(x, y, d * (c[2] + e * 9)) { g.img(I.karta, -cw / 2, -z / 2, cw, z) }
        }
        g.alpha = 1.0
    }) { dt ->
        t += dt; l.i = .8 * clamp(t / .4) * clamp((E - t) / .5) * rnd(.85, 1.0)
        if (t < OUT && R() < dt * 7) { val a = rnd(0, FX_TAU); val r = rnd(170, 240); bolt(px + cos(a) * 80, py + sin(a) * 60, px + cos(a) * r, py + sin(a) * r, 60.0, .18); snd(FxSnd.BLESK, .3) }
        if (R() < dt * 26) spark(px + rnd(-zw, zw) * .4, py + rnd(-zh, zh) * .35, rnd(-40, 40), rnd(-90, -20), pickC(0xFF8C32, 0xFFC864), rnd(.4, .9), -20, rnd(1.2, 2.4))
        if (eaten < 3 && t >= cards[eaten][0] + F) {
            eaten++; bite = t; snd(FxSnd.OHEN, .6); snd(FxSnd.KARTA, .7); shake = max(shake, 6.0); spr(glow(0xFFB464), hx, hy, 40, 240, .2, add = true, al = .8, rot = 0.0, ease = 1, key = true)
            repeat(12) { val a = rnd(0, FX_TAU); spark(hx, hy, cos(a) * rnd(60, 280), sin(a) * rnd(60, 280), 0xFF9646, rnd(.3, .7), 160) }; repeat(4) { flame(hx + rnd(-24, 24), hy + 24, rnd(50, 80)) }
        }
        if (st == 0 && t >= OUT) { st = 1; dimTo = 0.0; snd(FxSnd.VICHR, .5); repeat(12) { smoke(px + rnd(-110, 110), py + rnd(-80, 80), rnd(-60, 60), rnd(-90, -20), 60, rnd(150, 210), rnd(.6, 1.1), .7) } }
        if (t < E) true else { l.dead = true; false }
    }
}

// ── Katedrála ────────────────────────────────────────────────────────────────
/** Katedrála: za hradem se rozzáří gotická rozeta, barevné paprsky z ní projedou stavbou a hrad povyroste; zazní zvon. */
internal fun BattleFx.cathedral() {
    val c = if (dir > 0) pc else ec; val im = I.rozeta; val r0 = 175.0; val y = (GY - c.hv * c.s - 60).coerceIn(150.0, max(151.0, GY - 190)); val x = c.cx + dir * 34; var t = 0.0; var st = 0; val HEAL = .95; val OUT = 1.9; val E = 2.4; dimTo = .55
    val l = light(x, y, 560, 0, 0xC88CFF); val col = intArrayOf(0xFF5AA0, 0xB46EFF, 0x5AA0FF, 0xFFC85A, 0xFF7882); snd(FxSnd.ZVON); snd(FxSnd.ZARE, .7); at(.75) { snd(FxSnd.ZVON, .8) }
    fun k() = eo(clamp(t / .5)) * clamp((E - t) / .5)
    cust({ g ->
        val k = k(); val r = r0 * (.75 + .25 * k); g.alpha = .85 * k; g.blit(I.dark[0], x, y, r * 2.9, r * 2.7, .2); g.blit(I.dark[2], x, y, r * 2.6, r * 2.8, 1.2)
        g.add { g.alpha = .3 * k; g.blit(glow(0xA064FF), x, y, r * 3.6) }
        g.alpha = k; g.at(x, y, .06 * sin(t * .8)) { g.img(im, -r, -r, r * 2, r * 2); g.add { g.alpha = k * (.16 + .10 * sin(t * 5)); g.img(im, -r, -r, r * 2, r * 2) } }; g.alpha = 1.0
    }, back = true) { t < E }
    cust({ g ->
        val k = clamp((t - .3) / .4) * clamp((E - t) / .6); val len = GY - y + 40
        g.add { for (i in 0..4) {
            val z = 46.0 + 12 * sin(t * 2 + i * 1.9); g.at(x, y, (i - 2) * .19 + .05 * sin(t * 1.3 + i)) { g.alpha = .42 * k * (.75 + .25 * sin(t * 3.1 + i * 2.2)); g.img(glow(col[i]), -z, -30, z * 2, len * 1.25); g.alpha = .22 * k; g.img(glow(0xFFFFFF), -z * .3, 0, z * .6, len * 1.1) }
            g.alpha = .5 * k; g.blit(glow(col[i]), x - (i - 2) * .19 * (GY - y), GY, 130, 34)
        } }
    }) { dt ->
        t += dt; l.i = .8 * k(); if (t < OUT && R() < dt * 44) spark(x + rnd(-130, 130), GY - rnd(0, GY - y), rnd(-12, 12), rnd(-34, 20), col[(R() * 5).toInt()], rnd(.7, 1.4), -10, rnd(1, 2.4))
        if (st == 0 && t >= HEAL) { st = 1; built(RepairKind.RUNES, c); riseWave(c, 0xFFDCFF, .9); snd(FxSnd.ZEDNIK, .6); shake = max(shake, 6.0); poof(c) }
        if (st == 1 && t >= HEAL + .3) { st = 2; val h = hand3(true); for (i in 0..1) at(i * .14) { wisp(x, y, h.x + (i * 2 - 1) * 60, h.y, .55, col[1 + i], 44.0, bow = dir * 90.0) } }
        if (t > OUT) dimTo = 0.0
        if (t < E) true else { l.dead = true; false }
    }
}

// ── Nedobytná pevnost ────────────────────────────────────────────────────────
/** Nedobytná pevnost: za bouře se o hrad i hradby roztříští mořské vlny; když opadnou, stavby stojí vyšší a neotřesené. */
internal fun BattleFx.seaFortress() {
    val c = if (dir > 0) pc else ec; val w = ownW(); val d = dir; val im = I.vlna; var t = 0.0; var st = 0; val C1 = .62; val C2 = 1.25; val OUT = 2.0; val E = 2.6; dimTo = .55
    val mid = (c.cx + w.cx) / 2; val l = light(mid, GY - 200, 700, 0, 0xB4D2FF); val top = GY - c.hv * c.s; val mist = I.smoke[1].tint(0xB4D2D2); val cloud = Array(4) { I.smoke[it].tint(0x3A444E) }; val white = Array(4) { I.bolt[it].matrix(.5f, .5f, 0f, 0f, 0f, .5f, .5f, .1f, 0f, 20f, .4f, .4f, .3f, 0f, 70f, 0f, 0f, 0f, 1f, 0f) }; snd(FxSnd.VICHR); snd(FxSnd.VODA)
    /** Vlna přijde zdálky ze strany -[s], vzepne se u [tx] a zhroutí se. */
    fun wave(g: G, t0: Double, F: Double, tx: Double, s: Int, h: Double, al: Double) {
        val e = (t - t0) / F; if (e <= 0 || e >= 1.6) return; val q = min(1.0, e); val x = lerp(tx - s * 560, tx, 1 - (1 - q) * (1 - q)); val up = if (e < 1) .55 + .45 * sin(q * PI * .5) else (1 - (e - 1) / .6).coerceAtLeast(0.0); val hh = h * up; val ww = h * im.w / im.h * 1.1
        g.alpha = al * clamp(e * 5) * (if (e > 1) up else 1.0); g.at(x, GY + 26, 0.0, s < 0) { g.img(im, -ww * .55, -hh, ww, hh * 1.05) }
    }
    fun splash(x: Double, k: Double) {
        shake = max(shake, 13 * k); snd(FxSnd.VODA); snd(FxSnd.TEZKY, .5)
        repeat((26 * k).toInt()) { val a = rnd(-PI * .95, -PI * .05); val v = rnd(160, 640) * k; spark(x + rnd(-90, 90), GY - rnd(0, 60), cos(a) * v, sin(a) * v, pickC(0xDCF0F0, 0xAADCDC, 0xFFFFFF), rnd(.5, 1.1), 760, rnd(.9, 2.0)) }
        repeat((20 * k).toInt()) { spr(mist, x + rnd(-100, 100), GY - rnd(0, 90), 50, rnd(150, 230) * k, rnd(.6, 1.1), rnd(-90, 90), rnd(-260, -60), ay = 260, al = .7, vr = rnd(-1, 1), drag = 1, sm = true) }
    }
    fun storm(x: Double) { flash = max(flash, .16); flashC = 0xC8DCFF; snd(FxSnd.HROM, .9); zap(x, -40.0, x + rnd(-70, 70), GY - 170, 150.0, white, .26); zap(x + 30, -40.0, x + rnd(-150, 150), GY - 260, 90.0, white, .22) }
    cust({ g ->
        val a = clamp(t / .4) * clamp((E - t) / .5); for (i in 0..6) { g.alpha = .7 * a; g.blit(cloud[i % 4], mid + (i - 3) * 120 + 30 * sin(t + i), 40 + 24 * sin(i * 2.0), 330, 200, i + t * .12) }
        g.add { g.alpha = .22 * a; g.blit(glow(0x286464), mid, GY - 20, 900, 260) }; wave(g, .08, C1 - .08, c.cx - d * 40, d, 250.0, .85); wave(g, .72, C2 - .72, w.cx + d * 90, -d, 290.0, .85); g.alpha = 1.0
    }, back = true) { t < E }
    cust({ g ->
        wave(g, .2, C1 - .1, w.cx + d * 130, -d, 210.0, .95); wave(g, .82, C2 - .82, c.cx - d * 70, d, 200.0, .95)
        val a = clamp((t - .3) / .4) * clamp((E - t) / .5); g.add { for (i in 0..5) { g.alpha = .30 * a; g.blit(glow(0x8CD2CD), mid + (i - 2.5) * 150 + 40 * sin(t * 1.6 + i), GY + 14 + 5 * sin(t * 4 + i), 220, 24) } }; g.alpha = 1.0
    }) { dt ->
        t += dt; l.i = .25 * clamp(t / .3) * clamp((E - t) / .5) + (if (flash > .05) .8 else 0.0)
        if (t < OUT && R() < dt * 60) spark(mid + rnd(-460, 460), -20, -d * 170, rnd(620, 820), 0x96B4C8, .75, 0, 1.2, 0)
        if (st == 0 && t >= .3) { st = 1; storm(mid + d * 230) }
        if (st == 1 && t >= C1) { st = 2; splash(c.cx - d * 60, 1.0); splash(w.cx + d * 60, .8); c.shake = 6.0; w.shake = 6.0 }
        if (st == 2 && t >= C2) { st = 3; splash(w.cx + d * 40, 1.25); splash(c.cx, 1.0); storm(mid - d * 40); at(.06) { built(RepairKind.RUNES, w, c); riseWave(w, 0xAAF0F0, .8); riseWave(c, 0xAAF0F0, .9); snd(FxSnd.KAMEN); snd(FxSnd.ZEDNIK, .6); poof(w); poof(c) } }
        if (t > C2 && R() < dt * 50) { val b = if (R() < .5) c else w; spark(b.cx + rnd(-b.s, b.s) * .24, lerp(top, GY, R()), 0, rnd(20, 90), 0xBEE6E6, rnd(.4, .8), 500, rnd(1, 2.4)) }          // voda stéká po zdech
        if (t > OUT) dimTo = 0.0
        if (t < E) true else { l.dead = true; false }
    }
}

// ── Mor ──────────────────────────────────────────────────────────────────────
/** Mor: slétne hejno havranů, snese se s ním na hrad jedovatě zelená mlha a zdivo začne chytat hnilobu. */
internal fun BattleFx.plague() {
    val b = target; val d = dir; var t = 0.0; var st = 0; val HIT = 1.0; val E = 2.3; dimTo = .55; val l = light(b.cx, GY - 90, 420, 0, 0x8CC828); val top = GY - b.hv * b.s; val pero = I.smoke[0].tint(0x1C1C22)
    // výchozí výška, zpoždění, velikost, fáze mávání, místo nad hradem (x, y)
    val a1 = I.havran1.tint(0xFFFFFF, 0x0E141C); val a2 = I.havran2.tint(0xFFFFFF, 0x0E141C); val bird = Array(6) { doubleArrayOf(rnd(20, 190), it * .07, rnd(86, 122), rnd(0, 1), (it - 2.5) * b.s * .15 + rnd(-10, 10), rnd(0, 70)) }
    snd(FxSnd.VICHR, .7); snd(FxSnd.TEMNY, .7); for (i in 0..4) at(.1 + i * .16) { snd(FxSnd.SVIST, .35) }
    cust({ g ->
        
        for ((i, q) in bird.withIndex()) {
            val e = clamp((t - q[1]) / .8); val o = clamp((t - 1.35 - i * .05) / .7); if (e <= 0 || o >= 1) continue
            val s = 1 - (1 - e).pow(2); val hov = clamp((e - .8) * 5); val f = sin((t * (if (o > 0 || e < .8) 4.2 else 5.4) + q[3]) * FX_TAU); val x = lerp(b.cx - d * 760, b.cx + q[4], s) + hov * 12 * sin(t * 5 + i) + d * 620 * o * o
            val y = lerp(q[0], top + 20 + q[5], s) - 80 * sin(s * PI) + hov * 8 * cos(t * 6 + i * 2) - 260 * o * o; val z = q[2]; val h1 = z * a1.h / a1.w; g.alpha = clamp(e * 6) * clamp((1 - o) * 4)
            g.at(x, y - 6 * f, d * (.12 - .3 * o), d > 0) { if (f > 0) g.img(a1, -z / 2, -h1 / 2, z, h1) else g.img(a2, -z * .475, -h1 * .16, z * .95, z * .95 * a2.h / a2.w) }
        }
        g.alpha = 1.0
    }) { dt ->
        t += dt; l.i = .7 * clamp((t - .6) / .4) * clamp((E - t) / .6)
        if (t in .55..1.6) {
            repeat(2) { if (R() < dt * 40) spr(pick(I.green), b.cx + rnd(-b.s, b.s) * .34, top + rnd(-20, 60), 50, rnd(130, 200), rnd(.9, 1.5), rnd(-30, 30), rnd(60, 190), al = .62, vr = rnd(-1, 1), sm = true, fi = .2) }
            if (R() < dt * 16) spr(pero, b.cx + rnd(-b.s, b.s) * .3, top + rnd(-30, 40), 10, 8, rnd(.8, 1.3), rnd(-60, 60), rnd(30, 90), al = .9, vr = rnd(-6, 6), sx = .4)
        }
        if (t > .8 && t < E - .3 && R() < dt * 26) spr(pick(I.green), b.cx + rnd(-b.s, b.s) * .5, GY - rnd(0, 24), 70, rnd(170, 240), rnd(.9, 1.4), rnd(-70, 70), rnd(-16, 4), al = .5, vr = rnd(-.6, .6), sm = true, fi = .25)
        if (t > .6 && R() < dt * 24) spark(b.cx + rnd(-b.s, b.s) * .4, GY - rnd(0, 200), rnd(-20, 20), rnd(-60, -10), 0xAADC3C, rnd(.5, 1.0), -20, rnd(1.2, 2.6))
        if (st == 0 && t >= HIT) {
            st = 1; b.shake = 9.0; shake = max(shake, 7.0); snd(FxSnd.KREV, .7); snd(FxSnd.KRYSY, .5)
            for (i in 0..3) { val (u, v) = b.surf(.2, .8, .15, .75); val (x, y) = b.P(u, v); at(i * .09) { crack(b, u, v, .3, 1.6); light(x, y, 150, .8, 0x96DC28, 2.5); repeat(3) { spr(pick(I.green), x + rnd(-14, 14), y + rnd(-14, 14), 30, rnd(80, 120), rnd(.8, 1.3), rnd(-16, 16), rnd(-20, 20), al = .8, sm = true) } } }; onHit(1.0)
        }
        if (t > 1.7) dimTo = 0.0
        if (t < E) true else { l.dead = true; false }
    }
}

// ── Chaotická krize ──────────────────────────────────────────────────────────
/** Chaotická krize: do soupeřových dolů bijí fialové blesky a na každém políčku zůstane hořet vypálená runa. */
internal fun BattleFx.chaosCrisis() {
    dimTo = .55; shake = max(shake, 6.0); snd(FxSnd.TEMNY); snd(FxSnd.HROM, .6); val vio = Array(4) { I.bolt[it].matrix(.7f, 0f, 0f, 0f, 10f, .4f, 0f, 0f, 0f, 0f, 1.05f, 0f, 0f, 0f, 30f, 0f, 0f, 0f, 1f, 0f) }
    for ((n, i) in intArrayOf(0, 2, 1, 3).withIndex()) {
        val v = tile(dir < 0, i); val x = v.x + v.w / 2; val y = v.y + v.h / 2; val im = I.runa[n % 3]; val t0 = .3 + n * .3; val E = 2.35; var t = 0.0; var st = 0; val s = spot3(0.0)
        cust({ g ->
            val e = clamp((t - t0) / .2); if (e > 0) { val k = clamp((E - t) / .4) * e; val z = 104 * (1 + 1.1 * (1 - eo(e))); val fl = .85 + .15 * sin(T * 21 + i); val w = z * im.w / im.h
                g.add { g.alpha = .7 * k; g.blit(glow(0xFF6E1E), x, y + 6, 190 * fl, 170 * fl); g.alpha = k; g.blit(im, x, y + 6, w, z, .05 * sin(t * 3 + i)); g.alpha = .6 * k * fl; g.blit(im, x, y + 6, w, z, .05 * sin(t * 3 + i)) } }
        }) { dt ->
            t += dt
            if (st == 0 && t >= t0 - .16) { st = 1; zap(s.x + rnd(-40, 40), s.y - 60, x, y, 120.0, vio, .26); snd(FxSnd.BLESK) }
            if (st == 1 && t >= t0 - .1) {
                st = 2; v.sh = 13.0; v.crack = 1.6; v.gl = 1.4; v.gc = 0xBE78FF; shake = max(shake, 9.0); flash = max(flash, .08); flashC = 0xBE8CFF; snd(FxSnd.KRYSTAL, .7); snd(FxSnd.OHEN, .5); spr(glow(0xDCB4FF), x, y, 50, 240, .22, add = true, rot = 0.0, ease = 1, key = true)
                repeat(22) { val a = rnd(0, FX_TAU); val z = rnd(90, 380); spark(x, y, cos(a) * z, sin(a) * z, pickC(0xBE78FF, 0xFFA03C), rnd(.3, .8)) }; repeat(10) { stone(x + rnd(-34, 34), y + rnd(-18, 18), rnd(-190, 190), rnd(-240, 40), rnd(3, 8), RC[i]) }
            }
            if (t > t0 && t < E - .3) { if (R() < dt * 16) flame(x + rnd(-26, 26), y + 40, rnd(30, 52)); if (R() < dt * 12) spark(x + rnd(-30, 30), y + rnd(-20, 30), rnd(-20, 20), rnd(-90, -30), 0xFFA03C, rnd(.4, .8), -40, rnd(1.2, 2.2)) }
            t < E
        }
    }
    at(2.0) { dimTo = 0.0 }
}

// ── Velká sabotáž ────────────────────────────────────────────────────────────
/** Velká sabotáž: na důl magie a důl kamene přistanou sudy s prachem, doutnák dohoří a oba vyletí do povětří. */
internal fun BattleFx.greatSabotage() { dimTo = .45; keg(0); at(.5) { keg(2) }; at(2.0) { dimTo = 0.0 } }
private fun BattleFx.keg(i: Int) {
    val v = tile(dir < 0, i); val x = v.x + v.w / 2; val y = v.y + v.h * .72; val s = spot3(0.0); val im = I.sud; val h = 92.0; val w = h * im.w / im.h; val F = .5; val BOOM = 1.15; var t = 0.0; var land = false; val d = dir; snd(FxSnd.SVIST)
    cust({ g ->
        val e = clamp(t / F); val q = 1 - (1 - e).pow(1.6); val px = lerp(s.x, x, q); val py = lerp(s.y, y, q) - 60 * sin(q * PI); val sq = if (t > F) .10 * exp(-(t - F) * 12) * cos((t - F) * 30) else 0.0; val hot = clamp((t - BOOM + .35) / .35); val an = if (e < 1) d * (1 - e) * 7.0 else .03 * sin(t * 60) * hot
        g.at(px, py, an, false, 1 + sq, 1 - sq) {
            g.alpha = 1.0; g.img(im, -w / 2, -h / 2, w, h)
            g.add { g.alpha = .7 * hot; g.img(im, -w / 2, -h / 2, w, h); val fl = rnd(.8, 1.2); g.alpha = .9; g.blit(glow(0xFFB43C), w * .14, -h * .48, 66 * fl); g.blit(glow(0xFFFFF0), w * .14, -h * .48, 18) }
        }; g.alpha = 1.0
    }) { dt ->
        t += dt; if (!land && t >= F) { land = true; v.sh = 8.0; shake = max(shake, 6.0); snd(FxSnd.DREVO); snd(FxSnd.TEZKY, .4); dust(x, y + h / 2, 3, .6) }
        if (land && t < BOOM) { val fx = x + w * .14; val fy = y - h * .48; repeat(2) { val a = rnd(-PI, 0); spark(fx, fy, cos(a) * rnd(60, 240), sin(a) * rnd(60, 240), 0xFFDC96, .3, 300, 1.5) }; if (R() < dt * 20) smoke(fx, fy - 6, rnd(-14, 14), rnd(-70, -40), 10, rnd(34, 56), rnd(.4, .8), .5) }
        if (t < BOOM) true else {
            v.crack = 1.6; v.sh = 14.0; v.gl = 1.4; v.gc = 0xFF8232; stop = .06; shake = max(shake, 18.0); snd(FxSnd.VYBUCH); if (i == 0) snd(FxSnd.KRYSTAL, .9); snd(FxSnd.KAMEN); explosion(x, y, .62)
            repeat(9) { val a = rnd(-PI, PI); val z = rnd(160, 420); spr(I.kul, x, y, rnd(40, 64), 40, rnd(.6, 1.1), cos(a) * z, sin(a) * z - 80, ay = 800, vr = rnd(-11, 11), sx = .2) }          // dužiny sudu
            repeat(26) { stone(x + rnd(-36, 36), y + rnd(-20, 20), rnd(-280, 280), rnd(-320, 80), rnd(3, 11), RC[i]) }; repeat(26) { at(rnd(.05, 1.0)) { flame(x + rnd(-38, 38), y + 26, rnd(50, 92)) } }; false
        }
    }
}

// ── Skrytá bomba ─────────────────────────────────────────────────────────────
/** Skrytá bomba: popraskaná žhavá koule s hořícím doutnákem zmizí v dýmu a tři jiskřící bomby vklouznou k soupeři. */
internal fun BattleFx.hiddenBomb() {
    val p = spot3(190.0); val im = I.bomba; val zh = 200.0; val zw = zh * im.w / im.h; val GO = 1.0; val E = 1.35; var t = 0.0; var st = 0; dimTo = .5; val l = light(p.x, p.y, 380, 0, 0xFF7820); val h = hand3(false); val fx = p.x + zw * .20; val fy = p.y - zh * .48; snd(FxSnd.OHEN, .8); snd(FxSnd.TEMNY, .5)
    cust({ g ->
        val k = eo(clamp(t / .28)); val o = clamp((t - GO) / .22); val s = k * (if (t < .3) 1 + .12 * sin(t / .3 * PI) else 1.0) * (1 - .75 * o * o); val hot = .35 + .3 * sin(t * 14) + .3 * clamp((t - .5) / .5)
        g.add { g.alpha = .5 * k * (1 - o); g.blit(glow(0xFF6418), p.x, p.y, 380) }; for (i in 0..2) { g.alpha = .5 * k * (1 - o); g.blit(I.dark[i], p.x + (i - 1) * 60, p.y + 70, 190, 130, t * .4 + i) }
        g.alpha = clamp(t / .1) * (1 - o); g.at(p.x, p.y, o * 5, false, s, s) { g.img(im, -zw / 2, -zh / 2, zw, zh); g.add { g.alpha = hot * (1 - o); g.img(im, -zw / 2, -zh / 2, zw, zh) } }
        if (o <= 0) g.add { g.alpha = .8 * k; g.blit(glow(0xFFA032), fx, fy, 120 * rnd(.85, 1.15)); g.blit(glow(0xFFF5D2), fx, fy, 30) }; g.alpha = 1.0
    }) { dt ->
        t += dt; l.i = clamp(t / .2) * clamp((E - t) / .3) * rnd(.7, 1.0)
        if (t in .12..GO) { if (R() < dt * 40) flame(fx + rnd(-8, 8), fy + 12, rnd(46, 80)); repeat(2) { val a = rnd(-PI, 0); spark(fx, fy, cos(a) * rnd(60, 280), sin(a) * rnd(90, 300), pickC(0xFFC864, 0xFF8C32), rnd(.3, .6), 260, rnd(1.4, 2.6)) } }
        if (st == 0 && t >= GO + .16) {
            st = 1; dimTo = 0.0; snd(FxSnd.VICHR, .5); repeat(12) { val a = rnd(0, FX_TAU); smoke(p.x, p.y, cos(a) * rnd(40, 170), sin(a) * rnd(40, 130), 50, rnd(130, 190), rnd(.6, 1.1), .8) }
            for (i in 0..2) at(i * .12) { bombFly(p.x, p.y, h.x + (i - 1) * 90, h.y, (i - 1) * 140.0 + 40) }
        }
        if (t < E) true else { l.dead = true; false }
    }
}
private fun BattleFx.bombFly(x0: Double, y0: Double, x1: Double, y1: Double, bow: Double) {
    var t = 0.0; val F = .55; val im = I.bomba; val z = 58.0; val d = dir; var x = x0; var y = y0; snd(FxSnd.SVIST, .5)
    cust({ g -> val a = clamp((1 - t / F) * 5); g.add { g.alpha = .7 * a; g.blit(glow(0xFF7820), x, y, 130) }; g.alpha = a; g.blit(im, x, y, z * im.w / im.h, z, d * t * 11); g.alpha = 1.0 }) { dt ->
        t += dt; val e = clamp(t / F); val q = e * e * (3 - 2 * e); x = lerp(x0, x1, q) + sin(q * PI) * bow; y = lerp(y0, y1, q); repeat(2) { spark(x + rnd(-8, 8), y - 22, rnd(-60, 60), rnd(-60, 60), 0xFFC864, rnd(.25, .5), 100, 1.6) }; if (R() < .4) flame(x, y - 14, 34.0)
        if (t < F) true else { snd(FxSnd.KARTA, .6); spr(glow(0xFF8C28), x1, y1, 30, 150, .25, add = true, al = .8, rot = 0.0, ease = 1); false }
    }
}

// ── Krvácení ─────────────────────────────────────────────────────────────────
/** Krvácení: černá zubatá dýka se zabodne do zdi, trhliny prosáknou krví a ta stéká až k zemi. */
internal fun BattleFx.bleedDagger() {
    val b = target; val d = dir; val s = src(); val (u, v) = b.surf(.36, .5, .5, .66); val (x1, y1) = b.P(u, v); val x0 = s.cx + d * 90; val y0 = GY - 230; val im = I.dyka; val len = 400.0; val h = len * im.h / im.w
    val F = .34; val T0 = .22; val OUT = 1.45; val E = 1.85; var t = 0.0; var hit = false; dimTo = .45; val an = atan2(y1 - y0, abs(x1 - x0)); snd(FxSnd.KOV, .4); at(T0) { snd(FxSnd.SVIST) }; val l = light(x0, y0, 240, 0, 0xFF2820)
    // stružky krve: posun, délka, šířka, zpoždění
    val run = Array(6) { doubleArrayOf((it - 2.5) * 19 + rnd(-5, 5), rnd(.55, 1.0) * (GY - y1), rnd(16, 30), abs(it - 2.5) * .05 + rnd(0, .08)) }
    cust({ g ->
        val e = clamp((t - T0) / F).pow(1.5); val a = clamp(t / .14) * clamp((E - t) / (E - OUT)); val th = t - T0 - F
        if (hit) for ((i, r) in run.withIndex()) { val z = clamp((th - r[3]) / .8); if (z <= 0) continue; val hh = r[1] * (1 - (1 - z).pow(2)); val bl = I.blood[i and 3]; g.alpha = .85 * a; g.img(bl, x1 + r[0] - r[2] * 1.1, y1 - 14 - hh * .15, r[2] * 2.2, hh * 1.3 + 20); g.img(bl, x1 + r[0] - r[2], y1 + hh - 26, r[2] * 2, 44) }
        val bx = if (hit) x1 else lerp(x0, x1, e); val by = if (hit) y1 else lerp(y0, y1, e) - 26 * sin(e * PI); val qv = if (hit) .10 * exp(-th * 9) * sin(th * 70) else 0.0
        // po zásahu vězí špička ve zdi (kreslí se jen část před ní)
        g.at(bx, by, d * (an * (if (hit) 1.0 else clamp(e * 3)) + qv), d < 0) {
            g.c.save(); if (hit) g.c.clipRect(-600f, -200f, 0f, 200f)
            g.add { g.alpha = .16 * a; g.img(glow(0xFF1E1E), -len * .8, -h * .7, len * .9, h * 1.4) }; g.alpha = a; g.img(im, -len * (if (hit) .74 else 1.0), -h / 2, len, h); g.c.restore()
        }
        g.alpha = 1.0
    }) { dt ->
        t += dt; val e = clamp((t - T0) / F).pow(1.5); l.x = lerp(x0, x1, e); l.y = lerp(y0, y1, e); l.i = .6 * clamp(t / .2) * clamp((E - t) / .4)
        if (!hit && t >= T0) repeat(2) { spr(pick(I.blood), l.x - d * rnd(20, 170), l.y + rnd(-10, 10), rnd(12, 24), 6, rnd(.25, .5), -d * rnd(0, 80), rnd(-20, 40), ay = 500, al = .9) }
        if (!hit && t >= T0 + F) {
            hit = true; stop = .06; shake = max(shake, 13.0); b.shake = 13.0; snd(FxSnd.SEK); snd(FxSnd.KREV); crack(b, u, v, .62, .4); crack(b, u + .03, v - .06, .4, .4); light(x1, y1, 260, 1.0, 0xFF3C28, 5)
            repeat(16) { val a = rnd(-PI, PI); val z = rnd(80, 420); spr(pick(I.blood), x1, y1, rnd(20, 44), 12, rnd(.35, .8), cos(a) * z - d * 130, sin(a) * z - 90, ay = 850, al = .95, vr = rnd(-5, 5)) }; repeat(12) { stone(x1, y1, rnd(-160, 160) - d * 90, rnd(-300, -20), rnd(3, 8)) }; onHit(1.0)
        }
        if (hit && t < OUT && R() < dt * 26) spr(pick(I.blood), x1 + rnd(-40, 40), y1 + rnd(0, 50), rnd(16, 30), 10, rnd(.4, .7), rnd(-12, 12), 30, ay = 620, al = .95, layer = 2)
        if (t > OUT) dimTo = 0.0
        if (t < E) true else { l.dead = true; false }
    }
}
