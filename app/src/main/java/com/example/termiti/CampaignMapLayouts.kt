package com.example.termiti

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure

/**
 * Kde na malbě leží body a kudy mezi nimi vede cesta. Zápis: „x y“ v podílech malby oddělené svislítkem,
 * „o“ na začátku = bod soupeře (v pořadí jako v lokaci), bez něj jen ohyb cesty. Náhled map kreslí tools/mapa_nahled.py.
 * [sea] = pořadí posledního bodu, ke kterému se pluje: po vodě cesta nesvítí.
 */
internal class MapLayout(spec: String, private val sea: Int = 0) {
    private val all = spec.split("|").map { t ->
        val (x, y) = t.trim().removePrefix("o").trim().split(" ").map { it.toFloat() }
        t.trim().startsWith("o") to Offset(x, y)
    }
    val points: List<Offset> = all.filter { it.first }.map { it.second }

    /** Délka prvního úseku, která vede po moři (v jednotkách posledního [route]). */
    var seaLength = 0f; private set

    /** Hladké úseky cesty mezi sousedními body pro mapu [w]×[h] posunutou o [dy]. */
    fun route(w: Float, h: Float, dy: Float): List<PathMeasure> {
        val p = all.map { Offset(it.second.x * w, it.second.y * h + dy) }
        val out = mutableListOf<PathMeasure>()
        var path = Path().apply { moveTo(p[0].x, p[0].y) }
        for (i in 1 until p.size) {
            val a = p[maxOf(i - 2, 0)]; val b = p[i - 1]; val c = p[i]; val d = p[minOf(i + 1, p.size - 1)]
            path.cubicTo(b.x + (c.x - a.x) / 6, b.y + (c.y - a.y) / 6, c.x - (d.x - b.x) / 6, c.y - (d.y - b.y) / 6, c.x, c.y)
            if (i == sea) seaLength = PathMeasure().apply { setPath(path, false) }.length
            if (all[i].first) { out += PathMeasure().apply { setPath(path, false) }; path = Path().apply { moveTo(c.x, c.y) } }
        }
        return out
    }
}

/** Jediná mapa uvnitř lokace: Jiná dimenze. */
internal val PORTAL_MAP = MapLayout("o.77 .49")

/** Poměr stran jednoho ze tří dílů malby světa. */
internal const val WORLD_TILE = 2.4333f

/** Cesta světem: pořadí lokací kampaně. Body jsou obtažené podle cesty namalované v obraze – při změně malby je obtáhni znovu. */
internal val WORLD_MAP = MapLayout(
    "o.0394 .484 | .0577 .503 | .0750 .555 | .0904 .611 | .1069 .625 | .1164 .586 | .1250 .545 | .1327 .508 | .1399 .480 | .1344 .436 | .1331 .408 | o.1430 .367 | " +
    ".1454 .345 | .1375 .314 | .1334 .290 | .1374 .268 | .1521 .243 | .1653 .238 | .1741 .259 | .1844 .278 | o.2030 .266 | .2098 .285 | .2180 .330 | .2273 .355 | " +
    ".2298 .372 | .2251 .399 | .2144 .434 | .2123 .456 | .2212 .495 | .2345 .531 | .2363 .545 | .2289 .581 | .2188 .621 | .2179 .646 | .2253 .682 | .2405 .729 | " +
    ".2557 .765 | o.2692 .777 | .2846 .781 | .3000 .765 | .3116 .730 | .3259 .679 | .3319 .617 | .3354 .569 | .3411 .540 | .3524 .525 | .3658 .524 | o.3762 .543 | " +
    ".3911 .545 | .3988 .536 | .4039 .528 | .4119 .518 | .4132 .550 | .4183 .572 | .4289 .623 | .4409 .662 | .4492 .687 | .4559 .697 | o.4544 .749 | .4559 .697 | " +
    ".4650 .686 | .4754 .692 | .4873 .700 | o.4998 .687 | .5179 .661 | .5369 .632 | .5507 .631 | .5738 .680 | .6027 .722 | .6277 .785 | .6413 .780 | .6453 .750 | " +
    ".6464 .675 | .6421 .601 | .6277 .548 | .6341 .522 | .6355 .509 | .6221 .473 | .6115 .447 | .6233 .414 | o.6240 .410 | .6233 .414 | .6115 .447 | .6221 .473 | " +
    ".6355 .509 | .6508 .483 | .6585 .509 | .6669 .512 | .6726 .506 | .6783 .496 | .6908 .445 | .6999 .412 | .7113 .378 | .7163 .342 | .7232 .309 | o.7314 .307 | " +
    ".7437 .321 | .7595 .358 | .7629 .389 | .7553 .432 | .7536 .455 | .7567 .495 | .7510 .522 | .7465 .564 | .7535 .606 | .7542 .644 | .7550 .689 | .7511 .739 | " +
    "o.7442 .761 | .7511 .739 | .7552 .691 | .7630 .669 | .7726 .683 | .7822 .647 | .7927 .652 | .8032 .650 | .8165 .641 | o.8278 .605 | .8400 .582 | .8519 .563 | " +
    ".8635 .591 | .8712 .635 | .8828 .670 | .8986 .716 | .9149 .739 | .9258 .746 | .9364 .762 | o.9475 .769 | .9593 .757 | .9656 .727 | .9740 .661 | .9777 .616 | " +
    ".9769 .580 | .9914 .521 | .9918 .461 | .9841 .393 | o.9844 .323",
    sea = 4   // loď z Thodosu k molu v Ydrai
)

/** Města, kudy se jen prochází: na mapě mají jméno, ale ne bod. */
internal val WORLD_TOWNS = listOf("Ydrai" to Offset(0.1199f, 0.819f), "Elmor" to Offset(0.4606f, 0.637f), "Guardshire" to Offset(0.5890f, 0.931f), "Windfall" to Offset(0.8913f, 0.875f))
