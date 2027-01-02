package com.example.termiti

import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Výměna karet soupeře na začátku hry: [slots] = vracené ruby podle pořadí v ruce (jeden po druhém se povytáhnou), [go] = letí do balíčku. */
data class OppSwap(val slots: List<Int>, val go: Boolean)

/** Tah, který soupeř opravdu zvažuje: karta podle pořadí v ruce a jestli ji chce zahodit. */
data class AiOption(val idx: Int, val discard: Boolean)

/**
 * Offline soupeř viditelně přemýšlí. Gesta nejsou náhodná, ukazují skutečné rozhodování:
 * podívá se na líznutou kartu, projde tahy, které zvažuje, váhá mezi dvěma nejlepšími a nakonec jeden zahraje.
 * Jasný tah zahraje hned. Kreslí to bojiště stejně jako dotyky živého soupeře online ([OppFocus]); na výběr tahu to vliv nemá.
 */
class AiGestures {
    val focus = mutableStateOf<OppFocus?>(null)
    val swap  = mutableStateOf<OppSwap?>(null)
    private var seq = 0

    fun clear() { focus.value = null; swap.value = null }

    private suspend fun hold(idx: Int, h: OppHold, from: Long, to: Long) {
        if (focus.value?.let { it.idx == idx && it.hold == h } != true) focus.value = OppFocus(idx, h, ++seq)
        delay(Random.nextLong(from, to))
    }
    private suspend fun rest(from: Long, to: Long) { focus.value = null; delay(Random.nextLong(from, to)) }

    /**
     * Spočítá tah ([block]) a mezitím ukazuje rozmýšlení. [options] = zvažované tahy od nejlepšího, [drawn] = právě líznutá karta (-1 = žádná).
     * [next] = pokračování comba: o dalším tahu už má soupeř jasno, gesta přijdou, jen když výpočet trvá.
     */
    suspend fun <T> think(handSize: Int, drawn: Int, options: List<AiOption>, next: Boolean, block: suspend () -> T): T = coroutineScope {
        var done = false
        val job = launch {
            if (next) repeat(25) { if (done) return@launch; delay(40L) }   // dobíhá efekt předchozí karty
            else overview(handSize, drawn, options)
            // Druhý nejlepší tah láká: vezme ho ke stolu a rozmyslí si to
            if (!next && done && options.size > 1 && Random.nextInt(100) < 35) weigh(options[1]) { false }
            // Výpočet ještě běží = těžké rozhodnutí: střídavě porovnává nejlepší tahy
            var k = 0
            while (!done) {
                if (options.isEmpty()) { delay(40L); continue }
                weigh(options[k++ % minOf(options.size, 2)]) { done }
                if (!done && k % 2 == 0) rest(500L, 1100L)
            }
        }
        val r = block()
        done = true
        job.join()
        r
    }

    /** Líznutá karta, pak zvažované tahy zleva doprava. Když nemá co hrát, projde celou ruku. */
    private suspend fun overview(n: Int, drawn: Int, options: List<AiOption>) {
        if (drawn in 0 until n) hold(drawn, OppHold.LOOK, 700L, 1100L)
        val seen = options.map { it.idx }.ifEmpty { (n - 1 downTo 0).toList() }.filter { it != drawn }
        if (options.isEmpty() && drawn < 0) return   // v tomhle tahu už ruku viděl
        if (options.isEmpty()) { for (i in seen) hold(i, OppHold.LOOK, 260L, 420L); rest(300L, 500L) }
        else if (options.size > 1) for (i in seen.sorted()) hold(i, OppHold.LOOK, 550L, 950L)
    }

    /** Povytáhne kartu, podrží ji u hromádky (nebo k zahození), zaváhá a vrátí ji do ruky. */
    private suspend fun weigh(o: AiOption, enough: () -> Boolean) {
        hold(o.idx, OppHold.LOOK, 500L, 850L)
        if (enough() || GameSettings.reduceMotion) return
        hold(o.idx, if (o.discard) OppHold.DISCARD else OppHold.PLAY, 1000L, 1700L)
        if (enough()) return   // rozhodnuto: když je to ona, rovnou ji položí
        hold(o.idx, OppHold.LOOK, 450L, 750L)
    }

    /** Rozhodl se: povytáhne kartu a položí ji k hromádce. Pak ji herní logika zahraje (zahodí) odtud. */
    suspend fun commit(hand: List<Card>, card: Card, discard: Boolean) {
        val i = hand.indexOfFirst { it.id == card.id }
        if (i < 0) return
        val h = if (discard) OppHold.DISCARD else OppHold.PLAY
        val there = focus.value?.let { it.idx == i && it.hold == h } == true
        if (!there && focus.value?.idx != i) hold(i, OppHold.LOOK, 440L, 760L)
        when {
            there   -> delay(200L)
            discard -> hold(i, h, 1100L, 1600L)
            else    -> hold(i, h, 760L, 1240L)
        }
    }

    /** Výměna na začátku: projde ruku kartu po kartě; co vrací, zůstane povytažené a nakonec odletí do balíčku. Ruku pak vymění herní logika. */
    suspend fun returnCards(handSize: Int, slots: List<Int>) {
        for (i in 0 until handSize) {
            hold(i, OppHold.LOOK, 420L, 700L)
            if (i in slots) swap.value = OppSwap(slots.filter { it <= i }, go = false)
        }
        rest(350L, 500L)
        swap.value = OppSwap(slots, go = true)
        delay(SWAP_FLY_MS + SWAP_STAGGER_MS * (slots.size - 1) + 40L)
    }

    companion object {
        const val SWAP_FLY_MS = 400L
        const val SWAP_STAGGER_MS = 90L
    }
}
