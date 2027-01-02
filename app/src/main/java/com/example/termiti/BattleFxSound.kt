package com.example.termiti

import android.os.Handler
import android.os.Looper

// ============================================================
// BattleFxSound.kt – zvuky karet sladěné s efekty na bojišti
//
// Zvuk karty s efektem se nepouští při zahrání, ale tak, aby jeho hlavní úder zazněl ve chvíli
// výstřelu / dopadu. Kde dopad v nahrávce není, pouští ho efekt sám ([FxSnd], BattleFx.snd).
// Postup a měření: wiki/systems/card-sounds.md.
// ============================================================

/** Krátké zvuky dopadů (tools/fx_sounds.py). [gapMs] = nejmenší rozestup dvou stejných. */
internal enum class FxSnd(val res: Int, val gapMs: Long) {
    SIP(R.raw.fxs_sip, 55), OHEN(R.raw.fxs_ohen, 170), VYBUCH(R.raw.fxs_vybuch, 120), KAMEN(R.raw.fxs_kamen, 90), TEZKY(R.raw.fxs_tezky, 150),
    KOV(R.raw.fxs_kov, 90), KREV(R.raw.fxs_krev, 150), BLESK(R.raw.fxs_blesk, 90), HROM(R.raw.fxs_hrom, 90), KRYSTAL(R.raw.fxs_krystal, 70), SVIST(R.raw.fxs_svist, 110), KRYSY(R.raw.fxs_krysy, 900), KOUZLO(R.raw.fxs_kouzlo, 200), ZISK(R.raw.fxs_zisk, 80), KARTA(R.raw.pack_flip_1, 60), MICHANI(R.raw.pack_flip_3, 200),
    SEK(R.raw.fxs_sek, 90), TEMNY(R.raw.fxs_temny, 500), ZVON(R.raw.fxs_zvon, 150), ROH(R.raw.fxs_roh, 600), DREVO(R.raw.fxs_drevo, 60), ZEDNIK(R.raw.fxs_zednik, 80), VODA(R.raw.fxs_voda, 400), VICHR(R.raw.fxs_vichr, 500), ZARE(R.raw.fxs_zare, 400), LIST(R.raw.fxs_list, 90), JERAB(R.raw.fxs_jerab, 500)
}

/** Zpoždění přehrávače (zvuk se pouští o tolik dřív), v sekundách. */
private const val AUDIO_LATENCY = .06

/** [start] = kdy pustit zvuk od začátku efektu (záporné = ještě před ním); [more] = další přehrání po [start]. */
internal class CardCue(val start: Double, val more: List<Double>)
/** [fx] = okamžik v efektu (s), [snd] = okamžik v nahrávce (s), který k němu patří. */
private fun cue(fx: Double, snd: Double, vararg more: Double) = CardCue(fx - snd - AUDIO_LATENCY, more.toList())

internal val CARD_CUES: Map<String, CardCue> = mapOf(
    "001" to cue(0.60, 0.16), "003" to cue(0.36, 0.26), "006" to cue(0.60, 0.15), "007" to cue(0.60, 0.24),
    "008" to cue(0.78, 0.13), "017" to cue(0.84, 0.11), "019" to cue(0.78, 0.13), "020" to cue(1.08, 0.02),
    "021" to cue(0.42, 0.09, 0.50, 1.00), "022" to cue(0.90, 0.04), "023" to cue(0.60, 0.02), "024" to cue(0.76, 0.55),
    "025" to cue(0.60, 0.46), "026" to cue(0.75, 0.06), "027" to cue(0.35, 0.31), "046" to cue(0.06, 0.00),
    "047" to cue(0.15, 0.00), "048" to cue(0.15, 0.00), "T48" to cue(0.15, 0.00), "049" to cue(0.75, 0.05),
    "050" to cue(0.90, 0.64), "051" to cue(1.20, 0.14), "052" to cue(1.00, 0.50), "053" to cue(0.50, 0.12),
    "054" to cue(1.00, 0.80), "055" to cue(0.64, 0.05), "056" to cue(0.50, 0.18), "078" to cue(1.20, 0.14),
    "079" to cue(0.13, 0.06, 0.36, 0.72), "098" to cue(1.02, 0.21), "099" to cue(0.15, 0.00), "100" to cue(0.60, 0.17),
    "101" to cue(1.10, 0.00), "104" to cue(0.60, 0.37), "107" to cue(1.20, 0.75), "119" to cue(0.50, 0.25),
    "123" to cue(1.10, 1.04), "125" to cue(0.60, 0.73), "127" to cue(1.46, 0.44), "131" to cue(1.60, 0.12),
    "132" to cue(0.15, 0.00), "136" to cue(0.60, 0.42), "142" to cue(0.88, 0.01), "143" to cue(0.06, 0.00), "144" to cue(0.62, 0.00), "145" to cue(0.06, 0.00), "146" to cue(1.08, 0.00), "147" to cue(0.10, 0.00), "148" to cue(0.06, 0.00), "149" to cue(0.06, 0.00), "150" to cue(0.06, 0.00), "C46" to cue(0.06, 0.00), "C47" to cue(0.06, 0.00), "C48" to cue(0.70, 0.00),
    "151" to cue(0.05, 0.00), "152" to cue(0.10, 0.00), "153" to cue(0.10, 0.00), "154" to cue(0.97, 0.00), "155" to cue(0.10, 0.00), "156" to cue(0.05, 0.00),
    "160" to cue(0.10, 0.00), "161" to cue(0.40, 0.00), "162" to cue(0.20, 0.00), "163" to cue(0.25, 0.00), "C51" to cue(0.05, 0.00), "165" to cue(0.05, 0.00), "166" to cue(0.06, 0.00), "167" to cue(0.06, 0.00), "168" to cue(0.06, 0.00), "175" to cue(0.06, 0.00), "176" to cue(0.06, 0.00), "177" to cue(0.06, 0.00), "169" to cue(1.05, 0.10), "170" to cue(0.06, 0.00), "171" to cue(0.06, 0.00), "172" to cue(0.06, 0.00), "173" to cue(0.06, 0.00), "174" to cue(0.06, 0.00), "178" to cue(0.06, 0.00), "179" to cue(0.06, 0.00), "180" to cue(0.06, 0.00), "181" to cue(0.06, 0.00), "182" to cue(0.06, 0.00), "183" to cue(0.06, 0.00), "184" to cue(0.55, 0.19), "185" to cue(0.05, 0.00), "186" to cue(1.20, 0.75), "187" to cue(0.06, 0.00), "188" to cue(0.50, 0.35), "189" to cue(0.22, 0.00), "190" to cue(0.06, 0.00), "191" to cue(0.06, 0.00), "192" to cue(0.05, 0.00), "193" to cue(0.06, 0.00), "194" to cue(0.05, 0.00), "195" to cue(0.05, 0.00),
    "196" to cue(0.70, 0.45), "197" to cue(0.06, 0.00), "198" to cue(0.06, 0.00), "199" to cue(0.45, 0.32), "200" to cue(0.92, 0.00),
    "157" to cue(0.05, 0.00), "159" to cue(0.05, 0.00), "158" to cue(0.22, 0.00), "C49" to cue(0.10, 0.00), "C50" to cue(0.10, 0.00),
    "C05" to cue(0.62, 0.00), "C06" to cue(0.55, 0.05), "C10" to cue(1.20, 0.14), "C32" to cue(1.72, 0.23),
    "121" to cue(0.06, 0.00), "C31" to cue(0.06, 0.00), "C37" to cue(1.82, 0.09), "C38" to cue(1.82, 0.09), "133" to cue(0.06, 0.00), "201" to cue(0.06, 0.00), "202" to cue(0.06, 0.00), "134" to cue(0.30, 0.00), "C43" to cue(1.07, 0.97), "C44" to cue(0.95, 0.73), "C45" to cue(0.50, 0.35),
    "D04" to cue(0.60, 0.40), "D06" to cue(0.50, 0.26), "L01" to cue(0.06, 0.00), "065" to cue(0.25, 0.00),
    "066" to cue(0.06, 0.00), "069" to cue(0.40, 0.36), "071" to cue(0.06, 0.00), "C04" to cue(0.06, 0.00),
    "C28" to cue(0.40, 0.03), "135" to cue(0.95, 0.95), "C12" to cue(0.06, 0.30), "C17" to cue(1.10, 0.86),
    "C18" to cue(0.15, 0.00), "C40" to cue(1.10, 0.47), "C13" to cue(0.65, 0.65), "C14" to cue(0.45, 0.13),
    "C15" to cue(0.06, 0.00), "C16" to cue(0.45, 0.01), "C09" to cue(0.45, 0.01),
    // karty bez úderu: zvuk karty hned se začátkem
    "D01" to cue(0.06, 0.00), "D02" to cue(0.06, 0.00), "D03" to cue(0.06, 0.00), "D07" to cue(0.06, 0.00), "D08" to cue(0.06, 0.00), "D09" to cue(0.06, 0.00), "115" to cue(0.06, 0.00), "109" to cue(0.06, 0.00), "110" to cue(0.06, 0.00), "111" to cue(0.06, 0.00), "112" to cue(0.06, 0.00), "113" to cue(0.06, 0.00),
    "114" to cue(0.06, 0.00), "141" to cue(0.06, 0.00), "117" to cue(0.06, 0.00), "118" to cue(0.06, 0.00), "116" to cue(0.06, 0.00), "126" to cue(0.06, 0.00), "128" to cue(0.06, 0.00), "120" to cue(0.06, 0.00), "C33" to cue(0.06, 0.00), "C39" to cue(0.06, 0.00), "C35" to cue(0.06, 0.00), "061" to cue(0.06, 0.00), "103" to cue(0.06, 0.00),
    // stavby
    "002" to cue(0.06, 0.00), "010" to cue(0.06, 0.00), "009" to cue(0.06, 0.00), "018" to cue(0.06, 0.00), "028" to cue(0.06, 0.00), "030" to cue(0.06, 0.00), "031" to cue(0.06, 0.00), "032" to cue(0.06, 0.00), "033" to cue(0.06, 0.00), "034" to cue(0.06, 0.00),
    "035" to cue(0.06, 0.00), "036" to cue(0.06, 0.00), "057" to cue(0.06, 0.00), "058" to cue(0.06, 0.00), "059" to cue(0.06, 0.00), "060" to cue(0.35, 0.00), "062" to cue(0.06, 0.00), "063" to cue(0.06, 0.00), "064" to cue(0.06, 0.00), "129" to cue(0.06, 0.00), "081" to cue(0.06, 0.00), "082" to cue(0.06, 0.00),
    "083" to cue(0.06, 0.00), "084" to cue(0.06, 0.00), "085" to cue(0.06, 0.00), "086" to cue(0.06, 0.00), "087" to cue(0.06, 0.00), "089" to cue(0.06, 0.00), "091" to cue(0.06, 0.00), "092" to cue(0.06, 0.00), "093" to cue(0.06, 0.00), "094" to cue(0.06, 0.00), "C20" to cue(0.06, 0.00), "C36" to cue(0.06, 0.00), "096" to cue(0.06, 0.00),
    "097" to cue(0.06, 0.00), "C07" to cue(0.06, 0.00), "C08" to cue(0.06, 0.00), "C11" to cue(0.06, 0.00), "D05" to cue(0.06, 0.00), "122" to cue(0.06, 0.00), "138" to cue(0.06, 0.00), "139" to cue(0.06, 0.00), "140" to cue(0.06, 0.00), "102" to cue(0.06, 0.00)
)

/** Karty, které se tváří jako jiná: Shapeshifter, Zrcadlo, Klon. */
private val MORPHS = setOf("C34", "C41", "C42")
/**
 * Karta, kterou [this] ve skutečnosti hraje (proměněný Shapeshifter, Zrcadlo, Klon). Id mají všechny svoje,
 * podobu zdrojové karty nese obrázek – offline i online.
 */
internal fun Card.fxSource(): Card =
    if (baseId !in MORPHS || artResId == null) this
    else CardRepository.allCards.firstOrNull { it.artResId == artResId && !it.isPlaceholder } ?: this
/** Id karty pro efekty a zvuky. */
/** Karty bossů kampaně nemají vlastní animaci, půjčí si ji od podobné karty. */
private val BOSS_FX = mapOf("B01" to "160", "B02" to "023", "B03" to "163", "B04" to "C19", "B05" to "123", "B06" to "099", "B07" to "160", "B08" to "C50", "B09" to "167", "B10" to "136", "B11" to "C05", "B12" to "167", "B13" to "C06", "B14" to "099", "B15" to "C46", "B16" to "186", "B17" to "C45", "B18" to "C05", "B19" to "136", "B20" to "C10")
internal val Card.fxId: String get() = fxSource().baseId.let { BOSS_FX[it] ?: it }

/** Předání zvuku karty z herní logiky na bojiště. Vše na hlavním vlákně. */
internal object CardSoundSync {
    /** Bojiště s efekty je na obrazovce. */
    var active = false
    private val main by lazy { Handler(Looper.getMainLooper()) }
    private var id: String? = null
    private var clip: SoundManager.Clip? = null
    /** Nikdo si zvuk nevyzvedl (karta efekt nespustila) – pustit hned. */
    private val late = Runnable { flush() }

    /** Převezme zvuk karty; false = přehraj ho běžně. */
    fun take(card: Card): Boolean {
        val res = card.soundResId ?: return false
        if (!active || card.fxId !in CARD_CUES) return false
        flush()
        id = card.id; clip = SoundManager.prepare(res)
        main.postDelayed(late, 250L)
        return true
    }
    /** Zvuk právě zahrané karty pro efekt; null = už hraje sám. */
    fun claim(card: Card): SoundManager.Clip? {
        if (id != card.id) return null
        main.removeCallbacks(late)
        return clip.also { id = null; clip = null }
    }
    private fun flush() { main.removeCallbacks(late); clip?.fire(); id = null; clip = null }
    fun drop() { main.removeCallbacks(late); clip?.release(); id = null; clip = null }
}
