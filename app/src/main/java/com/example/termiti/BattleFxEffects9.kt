package com.example.termiti

import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

// ============================================================
// BattleFxEffects9.kt – Démon (052). Snímky vznikly z artu karty (tools/fx_demon.py).
// ============================================================

/** Kdy dopadne pohroma na hrad (podle toho je srovnaný i zvuk karty). */
private const val DOOM = 2.24

/** Přehrání snímků: dvojice (čas, snímek), mezi nimi se jede plynule. */
internal fun frameAt(t: Double, keys: DoubleArray): Double {
    var i = 0; while (i + 3 < keys.size && t >= keys[i + 2]) i += 2
    return if (i + 3 >= keys.size) keys[keys.size - 1] else keys[i + 1] + (keys[i + 3] - keys[i + 1]) * ((t - keys[i]) / max(1e-6, keys[i + 2] - keys[i])).coerceIn(0.0, 1.0)
}

/** Postava ze snímků na síti: [f] = snímek (zlomek se prolne se sousedním), [bend] posune bod plátna (x, y od kotvy, výška 0–1). */
internal class FxFigure(private val fr: FxFrames, private val k: Double, private val nx: Int = 6, private val ny: Int = 10) {
    private val m = FloatArray((nx + 1) * (ny + 1) * 2)
    fun draw(g: G, f: Double, al: Double, bend: (x: Double, y: Double, v: Double, out: DoubleArray) -> Unit) {
        val i = f.toInt(); val q = f - i
        one(g, i, al, bend); if (q > .02) one(g, i + 1, al * q, bend)
    }
    private val o = DoubleArray(2)
    private fun one(g: G, i: Int, al: Double, bend: (Double, Double, Double, DoubleArray) -> Unit) {
        val s = fr[i] ?: return; var n = 0
        for (r in 0..ny) for (c in 0..nx) {
            val x = (s.x + s.w * c / nx - fr.ax) * k; val y = (s.y + s.h * r / ny - fr.ay) * k
            o[0] = x; o[1] = y; bend(x, y, (-y / max(1.0, fr.ay * k)).coerceIn(0.0, 1.0), o); m[n++] = o[0].toFloat(); m[n++] = o[1].toFloat()
        }
        g.alpha = al; g.mesh(s.spr, nx, ny, m)
    }
}

/**
 * Démon z obrázku karty: před hradem praskne zem, démon z ní vyroste v ohni a kouři se zaťatými pěstmi,
 * rozpřáhne se a zařve, zvedne pařáty, nad hlavou mu naroste koule pekelného ohně a on ji mrští na stavbu. Z paty stavby pak vyšlehnou
 * plameny a démon se propadne zpátky.
 */
internal fun BattleFx.demon() {
    val b = target; val d = dir; val k = .57                                  // k = jednotek na bod plátna
    val x = b.cx - d * (if (b.wall) 175.0 else b.s * .5 + 40)
    val R0 = .25; val R1 = .8; val UP = .9; val THROW = 2.04; val OUT = 2.8; val E = 3.35; val H = 880 * k; val BALL = 1.36
    val (hu, hv) = b.surf(.38, .62, .3, .55); val (tx, ty) = b.P(hu, hv)
    var t = 0.0; var hit = 0; var bx = 0.0; var by = 0.0; val bx0 = x + d * 22 * k; val by0 = GY + 14 - 775 * k
    dimTo = .55
    val l = light(x, GY - 60, 460, 0, 0xFF5A19); val lb = light(bx0, by0, 380, 0, 0xFF8C37)
    fun rise() = if (t < R0) 0.0 else if (t < R1) eo((t - R0) / (R1 - R0)) else 1 - clamp((t - OUT) / (E - .1 - OUT)).pow(2)
    // Snímky póz (vypisuje tools/fx_demon.py): 0 pěsti, 3 řev s rozpřaženýma rukama, 8 ruce nad hlavou, 11 hod, 14 ruce dole
    val keys = doubleArrayOf(UP, 0.0, UP + .1, 3.0, BALL - .06, 3.0, BALL + .2, 8.0, THROW, 8.0, THROW + .09, 11.0, DOOM + .26, 11.0, DOOM + .4, 14.0)
    val fig = FxFigure(I.demon, k); I.demon.open()
    fun lean() = when {
        t < UP -> .03 * sin(t * 3)
        t < BALL -> -.03 * eo(clamp((t - UP) / .12)) + .007 * sin(t * 80)             // řev s ním otřásá
        t < THROW - .16 -> -.03 + .004 * sin(t * 70)
        t < THROW -> lerp(-.03, -.13, eo((t - THROW + .16) / .16))             // nápřah
        t < DOOM -> lerp(-.13, .15, eo(clamp((t - THROW) / .13)))              // hod celým tělem
        else -> lerp(.15, .02, eo(clamp((t - DOOM) / .7)))
    }
    /** Rozpřáhnutí: na okamžik se nafoukne a usadí. */
    fun roar() = if (t < UP) -.6 * clamp((t - UP + .25) / .25) else sin(clamp((t - UP) / .34) * Math.PI) * 1.2
    fun demon(g: G, al: Double) {
        val f = frameAt(t, keys); val br = 1 + .015 * sin(t * 5)
        fig.draw(g, f, al) { x, y, v, o ->
            val fire = clamp((.3 - v) / .3)                                      // plameny u pasu se vlní, tělo dýchá
            o[0] = x * (1 + .05 * roar() * v) + v * 5 * sin(t * 2.7) + fire * 9 * sin(t * 15 - v * 26); o[1] = y * br * (1 + .03 * roar())
        }
    }
    snd(FxSnd.TEMNY, .7); at(.2) { snd(FxSnd.KAMEN, .9) }; at(UP) { snd(FxSnd.TEMNY, .9); shake = max(shake, 14.0) }; at(BALL) { snd(FxSnd.OHEN, .8) }; at(THROW) { snd(FxSnd.SVIST) }
    // Trhlina v zemi, rudý opar za démonem (černé tělo by v noci zaniklo)
    cust({ g ->
        val o = eo(clamp(t / .35)); val a = clamp((E - t) / .35); val u = rise()
        g.add { g.alpha = .55 * u; g.blit(glow(0xFF3C0A), x, GY - 190, 560, 620); g.alpha = .4 * u; g.blit(glow(0xFF7828), x, GY - 110, 380, 420) }
        g.at(x, GY + 12) { g.alpha = a; g.img(I.trhlina, -220 * o, -38, 440 * o, 76); g.add { g.alpha = a * .7; g.img(I.trhlina, -220 * o, -38, 440 * o, 76); g.alpha = a * .7 * o; g.img(glow(0xFF5A14), -250, -44, 500, 88) } }
    }, back = true) { t < E }
    cust({ g ->
        val u = rise()
        if (u > .01) {
            g.c.save(); g.c.clipRect(-200f, -300f, (W + 200).toFloat(), (GY + 16).toFloat())
            g.at(x, GY + 14 + (1 - u) * H * .8, 0.0, d < 0) {
                g.rot(lean()); demon(g, 1.0)
                g.add { demon(g, .15 + .1 * sin(T * 9) + (if (t in UP..DOOM) .1 else 0.0)) }   // žár v prasklinách a v tlamě
            }
            g.c.restore()
            // plameny z trhliny zakryjí rovný řez, když démon vyrůstá nebo se propadá
            val cut = clamp((1 - u) * 5) * clamp(u * 6)
            if (cut > 0) for (i in 0..8) { val z = (95 + 30 * sin(t * 13 + i * 2.3)) * (1 - .09 * kotlin.math.abs(i - 4)); g.alpha = .95 * cut; g.at(x + (i - 4) * 34.0, GY + 20, .12 * sin(t * 11 + i)) { g.img(I.tongue[i % 4], -z * .5, -z * .95, z, z) } }
            g.alpha = 1.0
        }
        if (t > BALL && t < DOOM) {
            val z = eo(clamp((t - BALL) / (THROW - BALL - .1))) * (1 + .06 * sin(T * 41)); val r = 118 * z
            g.add { g.alpha = .6 * z; g.blit(glow(0xFF5A14), bx, by, r * 3.2); g.alpha = .8 * z; g.blit(glow(0xFFBE6E), bx, by, r * 1.3) }
            g.alpha = .9; g.blit(I.dark[1], bx, by, r * 1.5, r * 1.5, T * 3); g.alpha = 1.0
            g.blit(I.swirl[0], bx, by, r * 1.25, r * 1.25, T * 7); g.blit(I.fire[1], bx, by, r, r, -T * 10)
            g.add { g.alpha = .9; g.blit(I.fire[3], bx, by, r * .75, r * .75, T * 8) }
        }
    }) { dt ->
        t += dt; val u = rise()
        l.i = .8 * u * rnd(.85, 1.0)
        if (t < R1) { shake = max(shake, 5.0); if (R() < dt * 45) stone(x + rnd(-110, 110), GY, rnd(-160, 160), rnd(-420, -140), rnd(3, 11), 0x4A3A34); if (R() < dt * 22) smoke(x + rnd(-110, 110), GY - rnd(0, 40), rnd(-90, 90), rnd(-170, -60), 60, rnd(150, 230), rnd(.9, 1.5), .8, I.dark) }
        if (t < E && R() < dt * 55) flame(x + rnd(-100, 100), GY + 16, rnd(60, 120))
        if (u > .5) {
            if (R() < dt * 26) spark(x + rnd(-120, 120), GY - rnd(0, 300), rnd(-40, 40), rnd(-190, -60), pickC(0xFF8232, 0xFFAA46), gv = -50)
            if (R() < dt * 9) smoke(x - d * rnd(20, 130), GY - rnd(220, 320) * u, -d * rnd(20, 60), rnd(-80, -30), 40, rnd(100, 160), rnd(.8, 1.3), .55, I.dark)   // kouř z ramen jako na kartě
        }
        if (t in UP..UP + .1) repeat(5) { spark(x + rnd(-90, 90), GY - rnd(120, 380), rnd(-260, 260), rnd(-320, 0), 0xFFA046, rnd(.3, .6)) }
        if (t < THROW) {
            bx = bx0; by = by0 + 3 * sin(t * 20)
            if (t > BALL) {
                lb.i = clamp((t - BALL) / .4); shake = max(shake, 3.0)
                if (R() < dt * 60) { val a = rnd(0, FX_TAU); val q = rnd(90, 170); spark(bx + kotlin.math.cos(a) * q, by + sin(a) * q, -kotlin.math.cos(a) * q * 3, -sin(a) * q * 3, 0xFF9640, .3, 0, 2, 0) }   // žár se stahuje do koule
            }
        } else if (t < DOOM) {
            val e = (t - THROW) / (DOOM - THROW); val f = e * e * .6 + e * .4; bx = lerp(bx0, tx, f); by = lerp(by0, ty, f) - 26 * sin(e * Math.PI)
            repeat(2) { spr(pick(I.fire), bx + rnd(-14, 14), by + rnd(-14, 14), rnd(70, 110), 20, rnd(.25, .4), add = R() < .4, vr = rnd(-3, 3)) }
        }
        lb.x = bx; lb.y = by
        if (hit == 0 && t >= DOOM) {
            hit = 1; lb.dead = true; stop = .09; shake = 22.0; b.shake = 18.0; snd(FxSnd.VYBUCH); snd(FxSnd.KAMEN, .8)
            explosion(tx, ty, if (b.wall) .75 else 1.0); scorch(b, tx, ty, .55)
            crack(b, hu, hv, .6, 1.8); crack(b, hu - .1, hv + .18, .45, 1.8); crack(b, hu + .12, hv + .12, .4, 1.8)
            onHit(.65)
        }
        if (hit == 1 && t >= DOOM + .3) { hit = 2; shake = max(shake, 13.0); b.shake = 12.0; snd(FxSnd.OHEN); crack(b, .5, b.gv - .1, .6, 1.8); onHit(1.0) }
        if (hit == 2 && t < OUT + .1) {      // plameny z paty stavby
            val w = b.s * .36
            if (R() < dt * 70) spr(pick(I.fire), b.cx + rnd(-w, w), GY - 6, rnd(80, 130), rnd(30, 60), rnd(.4, .65), rnd(-20, 20), rnd(-620, -300), add = R() < .35, vr = rnd(-2, 2), drag = 1.2, fi = .1)
            if (R() < dt * 40) flame(b.cx + rnd(-w, w), GY + 6, rnd(80, 140))
        }
        if (hit > 0 && t < E && R() < dt * 20) { val (fx, fy) = b.spot(.25, .75, .2, .85); flame(fx, fy, rnd(50, 90)) }
        if (t > OUT) { dimTo = 0.0; if (t < E - .1 && R() < dt * 30) smoke(x + rnd(-90, 90), GY - rnd(0, 260) * u, rnd(-60, 60), rnd(-130, -40), 60, rnd(150, 220), rnd(.8, 1.3), .7, I.dark) }
        if (t < E) true else { l.dead = true; lb.dead = true; I.demon.close(); false }
    }
}
