package com.example.termiti

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects11.kt – legendární postavy z obrázků karet: Sinister (184), Lich (175),
// Prastarý kolos (140) a Archmág (128). Pózy dělá tools/fx_pozy.py (assets/fx/<jméno>):
// jedno tělo, mění se jen ruce, mezi pózami rychlé prolnutí bez dopočítaných mezisnímků.
// ============================================================

/** Kotva plátna póz (spodek postavy) – stejná pro všechny sady z tools/fx_pozy.py. */
private const val PX = 500.0
private const val PY = 900.0

/** Postava v pózách: [k] = jednotek bojiště na bod plátna, stojí na (x, y) čelem ve směru [d]. */
internal class Posed(private val e: BattleFx, private val fr: FxFrames, val k: Double, var x: Double, val d: Int, var y: Double = e.GY - 6) {
    private val fig = FxFigure(fr, k)
    /** Místo na obrázku (souřadnice plátna nástroje) → bojiště. */
    fun at(cx: Double, cy: Double) = V(x + d * (cx - PX) * k, y + (cy - PY) * k)
    fun open() = fr.open()
    fun close() = fr.close()
    /** [f] = póza (zlomek = prolnutí), [lean] náklon dopředu, [sway] vlání spodku roucha, [bow] předklon od pasu (nohy stojí). */
    fun draw(g: G, f: Double, al: Double, t: Double, lean: Double = 0.0, sx: Double = 1.0, sy: Double = 1.0, sway: Double = 0.0, dx: Double = 0.0, dy: Double = 0.0, bow: Double = 0.0) {
        if (al <= .01) return
        g.at(x + d * dx, y + dy, lean, d < 0, sx, sy) {
            fig.draw(g, f, al) { px, py, v, o -> val low = (1 - v) * (1 - v); o[0] = px + sway * low * (9 * sin(t * 3.1 - v * 6) - 8 * low); o[1] = py + sway * low * 4 * sin(t * 2.4 + px * .02)
                if (bow != 0.0) { val u = ((-py / k - 200) / 260).coerceIn(0.0, 1.0); val a = bow * u * u * (3 - 2 * u); val hy = o[1] + 280 * k; val c = kotlin.math.cos(a); val z = sin(a); val hx = o[0]; o[0] = hx * c - hy * z; o[1] = hx * z + hy * c - 280 * k } }
        }
        g.alpha = 1.0; e.g.plus = false
    }
}
/** Krátké dopružení po změně pózy: 1 → 0 s překmitem. */
internal fun spring(a: Double) = if (a < 0) 0.0 else sin(a * 26) * kotlin.math.exp(-a * 9)

// ── Sinister ─────────────────────────────────────────────────────────────────
private const val PINK = 0xFF3C78
private const val EYES = 0x46FF8C

/**
 * Sinister: ve tmě se rozsvítí dvě zelené oči, z černého dýmu vystoupí postava v kápi s růžovým krystalem.
 * Zvedne ho nad hlavu, bije do něj rudý blesk, pak s ním ukáže na hrad: přiletí krystalové střepy, zpod stavby
 * vyrostou krystalové hroty a roztříští se. Nakonec vypustí tři kletby (fialová, zelená, purpurová) a rozplyne se.
 */
internal fun BattleFx.sinister() {
    val b = target; val d = dir; val x = b.cx - d * (b.s * .5 + 250); val k = .60
    val IN = .3; val UP = .95; val AIM = 1.72; val HIT = 1.98; val BURST = 2.5; val CURSE = 2.62; val OUT = 3.2; val E = 3.65
    var t = 0.0; var hit = 0; val p = Posed(this, I.sinister, k, x, d); p.open(); dimTo = .72
    val eye = p.at(508.0, 330.0); val up = p.at(496.0, 145.0); val tip = p.at(770.0, 382.0)
    val lc = light(x, GY - 200, 380, 0, PINK); val lb = light(b.cx, GY - 60, 420, 0, PINK)
    val keys = doubleArrayOf(UP, 0.0, UP + .09, 1.0, AIM - .02, 1.0, AIM + .05, 2.0)
    val red = Array(4) { I.bolt[it].matrix(1f, 0f, 0f, 0f, 30f, .1f, .25f, 0f, 0f, 0f, .2f, .2f, .3f, 0f, 20f, 0f, 0f, 0f, 1f, 0f) }
    snd(FxSnd.TEMNY); at(UP) { snd(FxSnd.KOUZLO, .8) }; at(AIM - .05) { snd(FxSnd.SVIST) }
    // Hroty: x vůči stavbě, výška, náklon, zpoždění
    val spikes = Array(9) { i -> val u = (i - 4) / 4.0; doubleArrayOf(u * b.s * .42, (1 - .55 * abs(u)) * rnd(150, 200) * (if (b.wall) .75 else 1.0), u * .42 + rnd(-.08, .08), abs(i - 4) * .035 + rnd(0, .03)) }
    val order = spikes.indices.sortedByDescending { spikes[it][1] }
    fun gone() = clamp((t - OUT) / (E - .1 - OUT))
    cust({ g ->                                                                   // rudé nebe z karty za postavou
        val a = clamp((t - .1) / .5) * (1 - gone())
        g.add { g.alpha = .5 * a; g.blit(glow(0x961414), x, GY - 190, 720, 620); g.alpha = .3 * a * (.8 + .2 * sin(T * 9)); g.blit(glow(0xFF4A1E), x, GY - 60, 520, 260) }
        for (i in 0..5) { g.alpha = .8 * a; g.blit(I.dark[i % 4], x + (i - 2.5) * 74, GY - 40 - 26 * sin(t * 1.4 + i * 2), 230, 190, i + t * .25) }
        g.alpha = 1.0
    }, back = true) { t < E }
    cust({ g ->
        val a = eo(clamp((t - IN) / .45)); val o = gone()
        val f = frameAt(t, keys); val j = .03 * spring(t - UP) + .05 * spring(t - AIM) + (if (t in UP + .1..AIM) .006 * sin(t * 90) else 0.0) + (if (t > AIM) .05 else 0.0)
        val step = if (t > AIM) 26 * eo(clamp((t - AIM) / .12)) else 0.0
        p.draw(g, f, a * (1 - o).pow(1.5), t, j, 1 + .25 * o, 1 - .12 * o, 1.0, step, 0.0)
        g.add { p.draw(g, f, a * (1 - o) * (.12 + .06 * sin(T * 8)), t, j, 1 + .25 * o, 1 - .12 * o, 1.0, step, 0.0) }
        // oči svítí dřív, než je vidět kápě
        val ea = clamp(t / .18) * (1 - o)
        if (t < UP + .06) g.add { for (s in intArrayOf(-1, 1)) { val ex = eye.x + s * 12; g.alpha = .9 * ea; g.img(glow(EYES), ex - 17, eye.y - 7, 34, 14); g.alpha = ea; g.img(glow(0xDCFFE8), ex - 7, eye.y - 3, 14, 6) } }
        // krystal pije blesky
        if (t > UP && t < AIM) { val z = clamp((t - UP) / .6); g.add { g.alpha = .8 * z; g.blit(glow(PINK), up.x, up.y, 150 + 190 * z + 16 * sin(T * 40)); g.alpha = z; g.blit(glow(0xFFE1EB), up.x, up.y, 50 + 46 * z) } }
        if (t > AIM && t < BURST + .3) { val z = clamp((BURST + .3 - t) / .4); g.add { g.alpha = .8 * z; g.blit(glow(PINK), tip.x + d * 26, tip.y, 210); g.alpha = z; g.blit(glow(0xFFE1EB), tip.x + d * 26, tip.y, 70) } }
        // krystalové hroty ze země
        if (t > HIT + .04 && t < BURST) for (i in order) {
            val s = spikes[i]; val e = clamp((t - HIT - .04 - s[3]) / .16); if (e <= 0) continue
            val h = s[1] * (1.12 * eo(e) - .12 * clamp((e - .7) / .3)); val w = h * I.strep.w / I.strep.h * 1.9; val sx = b.cx + s[0]
            g.add { g.alpha = .5; g.blit(glow(PINK), sx, GY - h * .4, w * 3, h * 1.5) }
            g.c.save(); g.c.clipRect(-200f, -900f, (W + 200).toFloat(), (GY + 8).toFloat())
            g.alpha = 1.0; g.at(sx, GY + 14, s[2]) { g.img(I.strep, -w / 2, -h, w, h * 1.12) }
            g.c.restore()
            val hot = clamp((t - BURST + .16) / .16); if (hot > 0) g.add { g.alpha = hot; g.at(sx, GY + 14, s[2]) { g.img(I.strep, -w / 2, -h, w, h * 1.12) }; g.alpha = .8 * hot; g.blit(glow(0xFFD2E1), sx, GY - h * .4, w * 2.4, h * 1.3) }
        }
        g.alpha = 1.0
    }) { dt ->
        t += dt; val a = clamp((t - IN) / .4) * (1 - gone())
        lc.i = a * (if (t in UP..AIM) .4 + .8 * (t - UP) else .35); lb.i = if (t > HIT) .9 * clamp((E - t) / .8) else 0.0
        if (t < .8 && R() < dt * 34) smoke(x + rnd(-70, 70), GY - rnd(0, 40), rnd(-40, 40), rnd(-170, -60), 70, rnd(170, 240), rnd(.8, 1.4), .85, I.dark)
        if (t in .3..OUT && R() < dt * 16) spark(x + rnd(-260, 260), GY - rnd(0, 380), rnd(-30, 30), rnd(-130, -50), pickC(0xFF5A28, 0xFF8C3C), rnd(.6, 1.2), -40, rnd(1.4, 2.6))   // jiskry z karty
        if (t in UP + .08..AIM - .1) {
            shake = max(shake, 4.0)
            if (R() < dt * 11) { val sx = up.x + rnd(-190, 190); zap(sx, -30.0, up.x, up.y, rnd(80, 130), red); snd(FxSnd.BLESK, .7); flash = max(flash, .06); flashC = 0xFF2846 }
            repeat(2) { val q = rnd(0, FX_TAU); val r = rnd(80, 190); spark(up.x + cos(q) * r, up.y + sin(q) * r, -cos(q) * r * 3.2, -sin(q) * r * 3.2, pickC(PINK, 0xFFA0BE), .28, 0, 2.2, 0) }
        }
        if (hit == 0 && t >= AIM + .03) { hit = 1; for (i in 0..5) shard(b, tip, i * .035, d, i / 5.0, if (i == 5) .35 else .1) }
        if (hit == 1 && t >= HIT + .04) { hit = 2; snd(FxSnd.KRYSTAL); snd(FxSnd.KAMEN, .9); shake = max(shake, 15.0); b.shake = 15.0; repeat(16) { stone(b.cx + rnd(-b.s, b.s) * .4, GY, rnd(-150, 150), rnd(-460, -160), rnd(3, 10), 0x5A4A4E) }; for (i in 0..2) crack(b, .5 + rnd(-.2, .2), b.gv - rnd(.05, .4), .5, 2.0); onHit(.6) }
        if (hit == 2 && t >= BURST) {
            hit = 3; stop = .07; shake = 24.0; b.shake = 20.0; flash = .14; flashC = PINK; snd(FxSnd.VYBUCH); snd(FxSnd.KRYSTAL)
            for (s in spikes) { val sx = b.cx + s[0]; repeat(6) { val h = rnd(.1, 1) * s[1]; val v = rnd(120, 460); val q = rnd(-PI, 0); glass(sx, GY - h, cos(q) * v, sin(q) * v, rnd(26, 62)) } }
            repeat(44) { val q = rnd(-PI, 0); val v = rnd(120, 620); spark(b.cx + rnd(-60, 60), GY - rnd(20, 150), cos(q) * v, sin(q) * v, pickC(PINK, 0xFFB4CD, 0xFF5A32), rnd(.4, 1.0)) }
            spr(glow(PINK), b.cx, GY - 90, 200, 640, .4, add = true, al = .9, rot = 0.0, layer = 2, ease = 1, key = true); dust(b.cx, GY, 8, 1.2)
            onHit(1.0)
        }
        if (hit == 3 && t >= CURSE) {
            hit = 4; val h = p.at(300.0, 600.0); snd(FxSnd.TEMNY)
            for ((i, c) in intArrayOf(0xA050FF, 0x46E678, 0xFF3CC8).withIndex()) at(i * .14) { val (ux, uy) = b.P(.5 + (i - 1) * .16, b.gv - b.hv * .55); curseSkull(h.x, h.y, ux, uy, .55, c, (i - 1) * 110.0 - 60) }
        }
        if (t > OUT) { dimTo = 0.0; if (R() < dt * 40) smoke(x + rnd(-80, 80), GY - rnd(20, 330), rnd(-60, 60), rnd(-130, -40), 60, rnd(150, 220), rnd(.6, 1.0), .75, I.dark) }
        if (t < E) true else { lc.dead = true; lb.dead = true; p.close(); false }
    }
}
/** Blesk ve vlastních barvách [set] (jinak jako [bolt]). */
internal fun BattleFx.zap(x0: Double, y0: Double, x1: Double, y1: Double, wd: Double, set: Array<Spr>, life: Double = .2) {
    var t = 0.0; val a = (R() * 4).toInt(); val fl = R() < .5; val l = hypot(x1 - x0, y1 - y0); val an = atan2(y1 - y0, x1 - x0)
    cust({ g -> val k = clamp((1 - t / life) * 1.6); g.add { g.at(x0, y0, an, sy = if (fl) -1.0 else 1.0) { g.alpha = k; g.img(set[(a + (t * 18).toInt()) % 4], -l * .03, -wd / 2, l * 1.06, wd); g.alpha = k * .7; g.img(set[(a + 2) % 4], -l * .03, -wd * .3, l * 1.06, wd * .6) } } }) { dt -> t += dt; t < life }
}
/** Krystalový střep letící na stavbu, kde zůstane chvíli vězet jako rána. */
private fun BattleFx.shard(b: Bld, from: V, t0: Double, d: Int, off: Double, frac: Double) {
    val (u, v) = b.surf(.28, .72, .25 + .4 * off, .45 + .45 * off); val (x1, y1) = b.P(u, v); val x0 = from.x + d * 40; val y0 = from.y + (off - .5) * 34; val an = atan2(y1 - y0, x1 - x0); var t = -t0; val F = .17; val h = rnd(74, 98); val w = h * I.strep.w / I.strep.h
    cust({ g -> if (t > 0) { val e = clamp(t / F); val x = lerp(x0, x1, e); val y = lerp(y0, y1, e); g.at(x, y, an) { g.add { g.alpha = .8; g.img(glow(PINK), -170.0, -20.0, 200.0, 40.0) }; g.rot(PI / 2); g.alpha = 1.0; g.img(I.strep, -w / 2, -h * .3, w, h) } } }) { dt ->
        t += dt; if (t > 0 && R() < dt * 70) { val e = clamp(t / F); spark(lerp(x0, x1, e), lerp(y0, y1, e), -d * rnd(20, 160), rnd(-60, 60), 0xFF96B4, .3, 0) }
        if (t < F) true else { snd(FxSnd.KRYSTAL, .8); crack(b, u, v, if (b.wall) .5 else .3, 2.4); shake = max(shake, 7.0); b.shake = 9.0; light(x1, y1, 240, .9, PINK, 6); repeat(3) { val q = rnd(0, FX_TAU); glass(x1, y1, cos(q) * 160 - d * 90, sin(q) * 160 - 90, rnd(12, 24)) }; repeat(9) { val q = rnd(0, FX_TAU); val z = rnd(60, 330); spark(x1, y1, cos(q) * z - d * 80, sin(q) * z - 50, pickC(PINK, 0xFFB4CD)) }; onHit(frac); false }
    }
}
/** Úlomek krystalu, který se točí a padá. */
private fun BattleFx.glass(x: Double, y: Double, vx: Double, vy: Double, h: Double) = spr(I.strep, x, y, h, h * .8, rnd(.7, 1.1), vx, vy, ay = 760, vr = rnd(-9, 9), sx = .2, fo = .3)

/** Kletba: černý dým s barevným žárem, který se obloukem snese na stavbu a obejme ji. */
private fun BattleFx.curseSkull(x0: Double, y0: Double, x1: Double, y1: Double, F: Double, c: Int, bow: Double) {
    var t = 0.0; val l = light(x0, y0, 230, .8, c)
    cust { dt ->
        t += dt; val e = clamp(t / F); val q = e * e * (3 - 2 * e); val x = lerp(x0, x1, q); val y = lerp(y0, y1, q) + sin(q * PI) * bow; l.x = x; l.y = y
        spr(pick(I.smoke).tint(c), x + rnd(-8, 8), y + rnd(-8, 8), rnd(44, 60), rnd(80, 110), rnd(.35, .55), rnd(-20, 20), rnd(-30, 10), al = .8, vr = rnd(-2, 2), sm = true)
        spr(glow(c), x, y, 60, 14, .3, add = true, al = .8, rot = 0.0); if (R() < .7) spark(x + rnd(-10, 10), y + rnd(-10, 10), rnd(-40, 40), rnd(-40, 40), c, .4, 0)
        if (e < 1) true else { l.dead = true; snd(FxSnd.KOUZLO, .5); light(x1, y1, 300, 1.0, c, 3.5); repeat(9) { val a = rnd(0, FX_TAU); spr(pick(I.smoke).tint(c), x1 + cos(a) * 26, y1 + sin(a) * 26, 50, rnd(120, 170), rnd(.6, .9), cos(a) * 90, sin(a) * 60 - 20, al = .7, vr = rnd(-1, 1), drag = 2, sm = true) }; repeat(14) { val a = rnd(0, FX_TAU); val v = rnd(50, 220); spark(x1, y1, cos(a) * v, sin(a) * v, c, rnd(.4, .8), 60) }; false }
    }
}

// ── Lich ─────────────────────────────────────────────────────────────────────
private const val SOUL = 0x3CAAFF
/** Duchovní oheň: ohnivé textury přebarvené do ledové modři. */
internal fun Array<Spr>.soul() = Array(size) { this[it].matrix(.1f, .28f, 0f, 0f, 0f, .35f, .55f, 0f, 0f, 0f, 1.05f, .1f, 0f, 0f, 20f, 0f, 0f, 0f, 1f, 0f) }

/**
 * Lich: ze země vyšlehne modrý duchovní oheň a z něj vyroste král kostlivců. Zvedne dlaň s plamenem, před ním se
 * ze země vyderou tři kostlivci. Napřaženou rukou je pošle na hrad a za nimi vrhne duchovní oheň; kostlivci se
 * o zdivo rozbijí a jejich duše se vrátí do balíčku.
 */
internal fun BattleFx.lichKing() {
    val b = target; val d = dir; val k = .62; val x = (b.cx - d * (b.s * .5 + 420)).coerceIn(230.0, W - 230)
    val R0 = .15; val UP = .85; val CMD = 1.8; val OUT = 3.0; val E = 3.5
    val p = Posed(this, I.lich, k, x, d); p.open(); val fire = I.fire.soul(); val tong = I.tongue.soul(); val sw = I.swirl.soul(); val sk = I.kostlivec; val H = 660 * k
    var t = 0.0; var cast = false; dimTo = .68; val l = light(x, GY - 160, 520, 0, SOUL); val lf = light(x, GY - 300, 320, 0, SOUL)
    val palm = p.at(672.0, 345.0); val hand = p.at(735.0, 395.0)
    val keys = doubleArrayOf(UP, 0.0, UP + .1, 1.0, CMD - .02, 1.0, CMD + .06, 2.0)
    val (tu, tv) = b.surf(.38, .62, .35, .6); val (tx, ty) = b.P(tu, tv)
    fun rise() = eo(clamp((t - R0) / .6)) * (1 - clamp((t - OUT) / .45).pow(2))
    fun tongue(x: Double, y: Double, s: Double) = spr(pick(tong), x, y - s * .3, s * .8, s * .4, rnd(.25, .45), rnd(-6, 6), rnd(-70, -30), add = R() < .5, al = .95, rot = rnd(-.2, .2), fi = .2, sx = rnd(1.4, 2.0) * (if (R() < .5) -1 else 1))
    snd(FxSnd.TEMNY); at(.2) { snd(FxSnd.OHEN, .6) }; at(UP) { snd(FxSnd.KOUZLO, .7) }; at(CMD) { snd(FxSnd.SVIST); snd(FxSnd.TEMNY, .8) }
    cust({ g ->
        val u = rise(); g.add { g.alpha = .5 * u; g.blit(glow(0x1450C8), x, GY - 190, 640, 640); g.alpha = .5 * u; g.blit(glow(SOUL), x, GY - 6, 460, 90) }
        g.at(x, GY + 8) { g.alpha = clamp(t / .2) * clamp((E - t) / .3); g.img(I.cyan, -190 * u, -30, 380 * u, 60) }
        for (i in 0..4) { g.alpha = .5 * u; g.blit(I.dark[i % 4], x + (i - 2) * 90, GY - 30 - 20 * sin(t * 1.6 + i), 220, 150, i + t * .2) }; g.alpha = 1.0
    }, back = true) { t < E }
    cust({ g ->
        val u = rise(); if (u > .01) {
            g.c.save(); g.c.clipRect(-200f, -900f, (W + 200).toFloat(), (GY + 10).toFloat())
            val f = frameAt(t, keys); val j = .03 * spring(t - UP) + .05 * spring(t - CMD) + (if (t > CMD) .04 else -.01); val dy = (1 - u) * H * .9
            p.draw(g, f, 1.0, t, j, 1.0, 1 + .008 * sin(t * 4), .9, 0.0, dy); g.add { p.draw(g, f, .14 + .06 * sin(T * 9), t, j, 1.0, 1.0, .9, 0.0, dy) }
            g.c.restore()
            val cut = clamp((1 - u) * 5) * clamp(u * 6)
            if (cut > 0) for (i in 0..8) { val z = (100 + 30 * sin(t * 13 + i * 2.3)) * (1 - .08 * abs(i - 4)); g.alpha = .95 * cut; g.at(x + (i - 4) * 32.0, GY + 16, .1 * sin(t * 11 + i)) { g.img(tong[i % 4], -z * .5, -z * .95, z, z) } }
        }
        if (t > UP && t < CMD + .25) { val z = clamp((t - UP) / .5) * clamp((CMD + .25 - t) / .2); val q = if (t < CMD) palm else hand; g.add { g.alpha = .7 * z; g.blit(glow(SOUL), q.x, q.y, 210 * z + 14 * sin(T * 30)) } }
        g.alpha = 1.0
    }) { dt ->
        t += dt; val u = rise(); l.i = .7 * u * rnd(.88, 1.0); val z = if (t < CMD) palm else hand; lf.x = z.x; lf.y = z.y; lf.i = if (t > UP) .8 * clamp((OUT - t) / .4) else 0.0
        if (t < .8 || t > OUT) { shake = max(shake, 3.0); if (R() < dt * 50) tongue(x + rnd(-110, 110), GY + 10, rnd(70, 130)); if (R() < dt * 24) stone(x + rnd(-90, 90), GY, rnd(-110, 110), rnd(-330, -120), rnd(3, 8), 0x3A4048) }
        if (u > .6) { if (R() < dt * 20) tongue(x + rnd(-120, 120), GY + 8, rnd(40, 74)); if (R() < dt * 22) spark(x + rnd(-130, 130), GY - rnd(0, 330), rnd(-20, 20), rnd(-120, -40), pickC(SOUL, 0xA0DCFF), rnd(.5, 1.0), -40, rnd(1.2, 2.4)) }
        if (t in UP + .1..CMD && R() < dt * 30) spr(pick(tong), palm.x + rnd(-10, 10), palm.y - 14, rnd(60, 90), 26, rnd(.25, .4), rnd(-10, 10), rnd(-130, -60), add = true, al = .8, rot = rnd(-.15, .15), sx = rnd(1.4, 1.8))
        if (!cast && t >= CMD + .04) { cast = true
            // duchovní oheň z ruky
            var a = 0.0; val F = .42; repeat(14) { val q = rnd(-.8, .8); val v = rnd(100, 380); spark(hand.x, hand.y, d * cos(q) * v, sin(q) * v, 0xA0DCFF, .35, 0) }
            cust({ g -> val e = clamp(a / F); val px = lerp(hand.x, tx, e); val py = lerp(hand.y, ty, e) - 40 * sin(e * PI); g.add { g.alpha = .7; g.blit(glow(SOUL), px, py, 210) }; g.alpha = 1.0; g.blit(sw[0], px, py, 104, 104, T * 13); g.add { g.blit(fire[1], px, py, 84, 84, -T * 11); g.alpha = .9; g.blit(glow(0xE6F6FF), px, py, 56) } }) { q ->
                a += q; val e = clamp(a / F); val px = lerp(hand.x, tx, e); val py = lerp(hand.y, ty, e) - 40 * sin(e * PI); repeat(2) { spr(pick(fire), px + rnd(-12, 12), py + rnd(-12, 12), rnd(60, 90), 14, rnd(.25, .4), add = R() < .5, vr = rnd(-4, 4)) }
                if (e < 1) true else { soulBurst(tx, ty, 1.0, fire); b.shake = 14.0; shake = max(shake, 13.0); stop = .05; scorch(b, tx, ty, .4); crack(b, tu, tv, .5, 1.6); onHit(.4); false }
            }
        }
        if (t > OUT) dimTo = 0.0
        if (t < E) true else { l.dead = true; lf.dead = true; p.close(); false }
    }
    // ── Tři kostlivci: vyderou se ze země, vyrazí a rozbijí se o stavbu ──
    for (i in 0..2) {
        val x0 = x + d * (150.0 + i * 92); val t0 = UP + .12 + i * .16; val go = CMD + .16 + i * .1; val run = .5 + .04 * i; val hh = 158.0 - i * 6; val ww = hh * sk.w / sk.h; val x1 = b.cx - d * b.s * (.12 + .08 * i); var a = 0.0; val tilt = rnd(-.1, .1); var born = false
        cust({ g ->
            val r = eo(clamp((a - t0) / .5)); val e = clamp((a - go) / run); if (r > 0) {
                val q = e * e * (1.6 - .6 * e); val px = lerp(x0, x1, q); val hop = if (e > 0) abs(sin(e * PI * 3.5 + i)) * 20 else 0.0
                g.add { g.alpha = .6 * r; g.blit(glow(SOUL), px, GY - hh * .45, ww * 2.0, hh * 1.5) }
                // Kostlivec na obrázku hledí doleva (ostatní postavy doprava): zrcadlí se, když běží doprava, a dopředu se naklání záporným úhlem
                val lean = -(tilt * (1 - e) + .24 * clamp(e * 4) + .08 * sin(e * 22))
                g.c.save(); g.c.clipRect(-200f, -900f, (W + 200).toFloat(), (GY + 6).toFloat())
                for (h in 2 downTo 0) { if (h > 0 && e <= 0) continue; g.alpha = if (h == 0) 1.0 else .28 / h; g.at(px - d * h * 34.0 * e, GY + 6 + (1 - r) * hh - hop, lean, d > 0) { g.img(sk, -ww / 2, -hh, ww, hh) } }
                g.c.restore()
                g.add { g.alpha = .3 * r; g.at(px, GY + 6 + (1 - r) * hh - hop, lean, d > 0) { g.img(sk, -ww / 2, -hh, ww, hh); g.alpha = .8 * r; g.blit(glow(0x8CDCFF), ww * .08, -hh * .61, 30, 18) } }
                g.alpha = 1.0
            }
        }) { dt ->
            a += dt; val e = (a - go) / run
            if (!born && a >= t0) { born = true; snd(FxSnd.KAMEN, .5); shake = max(shake, 5.0); repeat(12) { stone(x0 + rnd(-ww, ww) * .4, GY, rnd(-140, 140), rnd(-340, -120), rnd(2, 6), 0x4A443E) } }
            if (a in t0..t0 + .5 && R() < dt * 30) tongue(x0 + rnd(-40, 40), GY + 8, rnd(50, 90))
            if (e in .02..1.0) { val px = lerp(x0, x1, e * e * (1.6 - .6 * e)); if (R() < dt * 40) spr(pick(fire), px - d * 20, GY - rnd(10, hh * .8), rnd(40, 60), 10, rnd(.25, .4), -d * rnd(20, 60), rnd(-40, 10), add = true, al = .7, vr = rnd(-3, 3)); if (R() < dt * 18) dust(px, GY, 1, .5) }
            if (e < 1) true else {
                val y1 = GY - hh * .5; soulBurst(x1, y1, .62, fire); snd(FxSnd.SEK, .7); snd(FxSnd.KAMEN, .6); b.shake = 12.0; shake = max(shake, 9.0); val (u, v) = b.inv(x1, y1); crack(b, u, v, .42, 1.6)
                repeat(12) { stone(x1, y1 + rnd(-40, 40), -d * rnd(-120, 260), rnd(-420, -80), rnd(4, 9), 0xD8CCAE) }                     // kosti
                val h = hand3(true); at(.12) { wisp(x1, y1 - 30, h.x + (i - 1) * 50, h.y, .6, 0x78C8FF, 34.0, bow = -130.0 + i * 50) }
                onHit(if (i == 2) 1.0 else .55 + .2 * i); false
            }
        }
    }
}
/** Výbuch duchovního ohně. */
private fun BattleFx.soulBurst(x: Double, y: Double, k: Double, fire: Array<Spr>) {
    snd(FxSnd.VYBUCH, .5 + .4 * k); flash = max(flash, .08 * k); flashC = 0x78BEFF; light(x, y, 480 * k, 1.3, SOUL, 3); spr(glow(0xE6F6FF), x, y, 80 * k, 360 * k, .18, add = true, rot = 0.0, layer = 2, ease = 1, key = true)
    repeat((14 * k).toInt()) { val a = rnd(0, FX_TAU); val v = rnd(60, 330) * k; spr(pick(fire), x, y, rnd(100, 160) * k, rnd(20, 40), rnd(.4, .8), cos(a) * v, sin(a) * v - 40, add = R() < .5, drag = 3, ay = -60, vr = rnd(-3, 3), layer = 2) }
    repeat((6 * k).toInt()) { smoke(x + rnd(-30, 30), y + rnd(-20, 20), rnd(-90, 90), rnd(-90, -20), 60 * k, 190 * k, rnd(.8, 1.4), .7, I.dark) }
    repeat((26 * k).toInt()) { val a = rnd(0, FX_TAU); val v = rnd(90, 560); spark(x, y, cos(a) * v, sin(a) * v - 80, pickC(SOUL, 0xB4E6FF), rnd(.4, .9)) }
}

// ── Prastarý kolos ───────────────────────────────────────────────────────────
private const val RUNE = 0x6EFFEB

/**
 * Prastarý kolos: před hradem se vyboulí zem a vynoří se sedící kamenný obr. Rozsvítí se mu oči,
 * zapře se pěstmi do země a vlna vyžene kameny k jeho hradu a hradbám. Celou dobu sedí. Pak se rozpadne
 * (jeho probuzení se zamíchá do balíčku).
 */
internal fun BattleFx.stoneTitan() {
    val c = if (dir > 0) pc else ec; val w = ownW(); val d = dir; val k = .60; val x = w.cx + d * 265; val R0 = .1; val EYES1 = .8; val SLAM = 1.3; val OUT = 2.2; val E = 2.75
    val p = Posed(this, I.kolos, k, x, d, GY + 8); p.open(); var t = 0.0; var st = 0; dimTo = .5; val l = light(x, GY - 200, 420, 0, RUNE); val H = 520 * k
    val eye = p.at(492.0, 498.0)   // sklopená hlava: oči leží v dolní půlce obličeje
    snd(FxSnd.KAMEN, .9); snd(FxSnd.TEZKY, .6); at(EYES1) { snd(FxSnd.ZARE, .7) }
    fun rise() = eo(clamp((t - R0) / .7))
    cust({ g -> val a = clamp(t / .4) * clamp((E - t) / .4); g.add { g.alpha = .3 * a; g.blit(glow(0x2A8C82), x, GY - 170, 640, 560); g.alpha = .4 * a * clamp((t - EYES1) * 3); g.blit(glow(RUNE), x, GY, 560, 90) }; g.alpha = .9 * a; g.img(I.crackD, x - 230, GY - 26, 460, 74); g.alpha = 1.0 }, back = true) { t < E }
    cust({ g ->
        val r = rise(); val o = clamp((t - OUT) / .35)
        if (r > 0 && o < 1) {
            // nadechne se, zapře se do země a dopruží
            val sq = if (t > SLAM) -.05 * kotlin.math.exp(-(t - SLAM) * 7) * cos((t - SLAM) * 20) else .03 * sin(clamp((t - SLAM + .4) / .4) * Math.PI * .5)
            val tr = if (t < .85) 3 * sin(t * 80) * (1 - r) else 0.0
            g.c.save(); g.c.clipRect(-200f, -900f, (W + 200).toFloat(), (GY + 16).toFloat())
            p.draw(g, 0.0, 1 - o, t, .0, 1 - sq * .6, 1 + sq, 0.0, tr, (1 - r) * H + 30 * o)
            g.c.restore()
            // oči: rozsvítí se, při úderu vzplanou
            val q = clamp((t - EYES1) / .2) * (1 - o)
            if (q > 0) {
                val z = 1 + if (t > SLAM) .9 * kotlin.math.exp(-(t - SLAM) * 4) else 0.0
                // drží se hlavy: stejné zapření a propad jako tělo
                val ex = x + (eye.x - x) * (1 - sq * .6) + d * tr; val by = GY + 8; val ey = by + (eye.y - by) * (1 + sq) + (1 - r) * H + 30 * o
                for (s in intArrayOf(-1, 1)) g.at(ex + s * 12, ey, s * -.22, false) {
                    g.alpha = .8 * q; g.oval(0, 0, 9, 4.5, 0xFF0A1210.toInt())      // tmavý důlek
                    g.add { g.alpha = .8 * q; g.blit(glow(RUNE), 0, 0, 24 * z, 13 * z); g.alpha = q; g.blit(glow(0xF0FFFC), 0, 0, 13, 5) }
                }
            }
        }
        g.alpha = 1.0
    }) { dt ->
        t += dt; l.i = .6 * clamp((t - EYES1) / .3) * clamp((E - t) / .4)
        if (t < .85) { shake = max(shake, 6.0); if (R() < dt * 60) stone(x + rnd(-170, 170), GY, rnd(-150, 150), rnd(-380, -120), rnd(4, 13), 0x6A7068); if (R() < dt * 26) dust(x + rnd(-170, 170), GY, 1, 1.3) }
        if (t in .2..OUT && R() < dt * 14) stone(x + rnd(-120, 120), GY - rnd(120, 300), rnd(-20, 20), 20, rnd(2, 5), 0x6A7068)       // drolí se z něj kamínky
        if (st == 0 && t >= SLAM) {
            st = 2; stop = .06; shake = 18.0; snd(FxSnd.TEZKY); snd(FxSnd.VYBUCH, .6); snd(FxSnd.KAMEN); light(x, GY - 20, 620, 1.3, RUNE, 3)
            for (s in intArrayOf(-1, 1)) { dust(x + s * 150, GY, 9, 1.5); repeat(14) { stone(x + s * 150 + rnd(-40, 40), GY, s * rnd(-60, 260), rnd(-520, -140), rnd(4, 13), 0x6A7068) } }
            spr(glow(RUNE), x, GY, 160, 760, .4, add = true, al = .8, rot = 0.0, ease = 1, wide = true, sx = .2, key = true)
            // vlna běží zemí ke stavbám a vyhazuje kameny
            for ((i, b) in listOf(w, c).distinct().withIndex()) at(.1 + i * .12) { built(RepairKind.RUNES, b); ring(b, RUNE, 1.1, 1.15); riseWave(b, RUNE, .8); snd(FxSnd.KAMEN, .7); snd(FxSnd.ZARE, .6); repeat(14) { stone(b.cx + rnd(-b.s, b.s) * .35, GY, rnd(-60, 60), rnd(-440, -160), rnd(3, 9), 0x8A9088) }; dust(b.cx, GY, 6, 1.1) }
        }
        if (t in SLAM..SLAM + .3) { val e = (t - SLAM) / .3; val q = lerp(x, c.cx, e); repeat(2) { stone(q + rnd(-24, 24), GY, rnd(-40, 40), rnd(-300, -110), rnd(3, 8), 0x6A7068) }; dust(q, GY, 1, 1.2) }
        if (st == 2 && t >= OUT) { st = 3; dimTo = 0.0; snd(FxSnd.KAMEN, .8); for (i in 0..34) { val q = rnd(-1, 1); stone(x + q * 170, GY - rnd(0, 290) * (1 - .5 * abs(q)), q * rnd(20, 130), rnd(-160, 40), rnd(6, 20), pickC(0x6A7068, 0x586058, 0x7C847C)) }; dust(x, GY - 90, 10, 1.7); val h = hand3(true); wisp(x, GY - 190, h.x, h.y, .55, RUNE, 44.0, bow = -90.0) }
        if (t < E) true else { l.dead = true; p.close(); false }
    }
}

// ── Archmág ──────────────────────────────────────────────────────────────────
/**
 * Archmág: v kruhu modrého ohně se zhmotní čaroděj, vznese se a pozvedne hůl. Do krystalu udeří blesk, prstenec se
 * rozžhaví a zaplanou v něm znamení z obrázku; v tu chvíli letí magie na karty v ruce ([magicDiscount], 1,25 s).
 */
internal fun BattleFx.highMage() {
    val s = spot3(230.0); val d = dir; val k = .56; val x = s.x; val UP = 1.0; val PEAK = 1.25; val OUT = 2.45; val E = 2.95; val AZ = 0x46AAFF
    val p = Posed(this, I.archmag, k, x, d, GY - 34); p.open(); var t = 0.0; var peak = false; dimTo = .68; val l = light(x, GY - 200, 520, 0, AZ)
    val cy = GY - 235; val st0 = p.at(331.0, 285.0); val st1 = p.at(325.0, 262.0); val keys = doubleArrayOf(UP, 0.0, UP + .1, 1.0, OUT, 1.0, OUT + .12, 0.0)
    val runes = Array(3) { I.runa[it].matrix(.15f, .25f, 0f, 0f, 0f, .3f, .7f, 0f, 0f, 10f, 1.1f, .3f, 0f, 0f, 60f, 0f, 0f, 0f, 1f, 0f) }
    val ice = Array(4) { I.bolt[it].matrix(.35f, .35f, 0f, 0f, 0f, .45f, .5f, .1f, 0f, 10f, .5f, .5f, .3f, 0f, 70f, 0f, 0f, 0f, 1f, 0f) }
    snd(FxSnd.KOUZLO, .7); at(UP) { snd(FxSnd.VICHR, .7) }
    fun open() = eo(clamp(t / .5)) * clamp((E - t) / .4)
    fun ringFire(g: G, front: Boolean) {                                             // prstenec modrého ohně, nakloněný jako na kartě
        val o = open(); if (o <= .01) return; val hot = if (t > PEAK) 1 + .5 * kotlin.math.exp(-(t - PEAK) * 3) else 1.0; val rx = 215 * o; val ry = 62 * o
        g.c.save(); if (front) g.c.clipRect(-400f, (cy + 66).toFloat(), (W + 400).toFloat(), (GY + 300).toFloat()) else g.c.clipRect(-400f, -400f, (W + 400).toFloat(), (cy + 66).toFloat())
        // dvě vrstvy malovaného prstence se točí proti sobě v nakloněné rovině, třetí svisle stoupá jako plamen
        g.at(x, cy + 66, sy = ry / rx) { g.rot(t * 1.7); g.alpha = .9 * o; g.img(I.prsten, -rx * 1.36, -rx * 1.36, rx * 2.72, rx * 2.72) }
        g.add { for (i in 0..2) g.at(x, cy + 66 - i * 9 * hot, sy = ry / rx * (1 + i * .05)) { g.rot(t * (2.3 - i * .5) + i * 2.1); val r = rx * (1.36 + .03 * i) * (1 + (hot - 1) * .12); g.alpha = (.85 - .25 * i) * o * min(1.25, hot).coerceAtMost(1.0); g.img(I.prsten, -r, -r, r * 2, r * 2) } }
        g.c.restore()
        g.alpha = 1.0
    }
    cust({ g ->
        val o = open(); g.add { g.alpha = .45 * o; g.blit(glow(0x1450DC), x, cy + 20, 780, 640); g.alpha = .4 * o; g.blit(glow(AZ), x, GY, 420, 70) }
        ringFire(g, false)
    }, back = true) { t < E }
    cust({ g ->
        val a = clamp((t - .18) / .3) * clamp((E - .05 - t) / .35); val inn = eo(clamp((t - .18) / .4)); val fl = 5 * sin(t * 2.6)
        val f = if (t < OUT) frameAt(t, keys) else 1.0; val j = -.04 * spring(t - UP)
        p.draw(g, f, a, t, j, .4 + .6 * inn, 1.0, 1.0, 0.0, fl + 40 * (1 - inn)); g.add { p.draw(g, f, a * (.10 + (if (t > PEAK) .35 * kotlin.math.exp(-(t - PEAK) * 4) else 0.0)), t, j, .4 + .6 * inn, 1.0, 1.0, 0.0, fl + 40 * (1 - inn)) }
        val c = if (t > UP + .05) st1 else st0; val z = a * (if (t > PEAK) 1.0 else .5)
        g.add { g.alpha = .9 * z; g.blit(glow(AZ), c.x, c.y + fl, 120 + 90 * z + 12 * sin(T * 33)); g.alpha = z; g.blit(glow(0xF0FAFF), c.x, c.y + fl, 54)
            if (t > PEAK) for (i in 0..2) g.at(c.x, c.y + fl, T * 1.7 + i * 2.1) { g.alpha = .8 * a; g.img(ice[((T * 15).toInt() + i) and 3], 0, -26, 130, 52) } }
        ringFire(g, true)
        // znamení kolem prstence
        val q = eo(clamp((t - .7) / .5)) * clamp((E - .1 - t) / .4)
        if (q > 0) for (i in 0 until 7) { val an = i / 7.0 * FX_TAU - t * .45; val rx = x + cos(an) * 300 * q; val ry = cy - 6 + sin(an) * 170 * q; val z = 62 * (1 + .12 * sin(t * 3 + i)); val im = runes[i % 3]; g.add { g.alpha = .35 * q; g.blit(glow(AZ), rx, ry, 110); g.alpha = q * (.75 + .25 * sin(t * 5 + i * 2)); g.blit(im, rx, ry, z * im.w / im.h, z, .15 * sin(t * 2 + i)) } }
    }) { dt ->
        t += dt; val o = open(); l.i = .8 * o * (if (t > PEAK) 1.2 else .8)
        if (o > .3) { if (R() < dt * 46) { val a = rnd(0, FX_TAU); spark(x + cos(a) * 215, cy + 66 + sin(a) * 62, -sin(a) * 120, rnd(-150, -30), pickC(AZ, 0xB4E1FF), rnd(.4, .9), -30, rnd(1.2, 2.4)) }
        }
        if (t in UP..PEAK) { shake = max(shake, 3.0); repeat(2) { val a = rnd(0, FX_TAU); val r = rnd(100, 220); spark(st1.x + cos(a) * r, st1.y + sin(a) * r, -cos(a) * r * 3.4, -sin(a) * r * 3.4, 0xA0D7FF, .28, 0, 2.2, 0) } }
        if (!peak && t >= PEAK) { peak = true; shake = max(shake, 12.0); flash = max(flash, .12); flashC = 0xA0D2FF; snd(FxSnd.HROM, .7); snd(FxSnd.KOUZLO); zap(st1.x + 40, -40.0, st1.x, st1.y, 150.0, ice, .26); zap(st1.x - 90, -40.0, st1.x, st1.y, 100.0, ice, .2)
            spr(glow(0xC8E6FF), st1.x, st1.y, 90, 560, .35, add = true, rot = 0.0, ease = 1, key = true); repeat(40) { val a = rnd(0, FX_TAU); val v = rnd(90, 480); spark(st1.x, st1.y, cos(a) * v, sin(a) * v, 0x96CDFF, rnd(.4, .9), 200) } }
        if (t > OUT) { dimTo = 0.0; repeat(2) { spark(x + rnd(-60, 60), GY - rnd(20, 380), rnd(-40, 40), rnd(-190, -60), pickC(AZ, 0xC8E6FF), rnd(.4, .9), -60, rnd(1.4, 2.8)) } }
        if (t < E) true else { l.dead = true; p.close(); false }
    }
}
