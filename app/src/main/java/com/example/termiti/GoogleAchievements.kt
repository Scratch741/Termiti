package com.example.termiti

import android.app.Activity
import android.util.Log
import com.google.android.gms.games.PlayGames

/**
 * Achievementy ve službě Google Play Hry. Hra si stav nepamatuje – počítá ho z výzev ([CHALLENGES])
 * a při každém srovnání zálohy a po každé výhře pošle Googlu aktuální postup; opakované odeslání nevadí.
 */
internal object GoogleAchievements {
    /**
     * ID výzvy → ID achievementu z Play Console (Play Games Services → Achievements → Get resources).
     * Nejsou tajná. Dokud tu ID není, achievement se prostě neposílá.
     */
    val IDS: Map<String, String> = emptyMap()

    private var screen = java.lang.ref.WeakReference<Activity>(null)
    private var sent = emptyMap<String, Int>()   // co už v tomhle spuštění odešlo

    /** Volat na hlavním vlákně, až je hráč přihlášený u Googlu. */
    fun report(activity: Activity) { screen = java.lang.ref.WeakReference(activity); report() }

    fun report() {
        val activity = screen.get() ?: return
        val p = PlayerProfileManager.profile ?: return
        if (!CloudSave.enabled) return
        val now = steps(p).filter { (id, n) -> sent[id] != n }
        if (now.isEmpty()) return
        runCatching {
            val client = PlayGames.getAchievementsClient(activity)
            now.forEach { (id, n) ->
                val google = IDS[id] ?: return@forEach
                if (CHALLENGES.first { it.id == id }.target > 1) client.setSteps(google, n) else client.unlock(google)
            }
            sent = sent + now
        }.onFailure { Log.w("Achievementy", "Odeslání postupu", it) }
    }

    /** Výzvy s nenulovým postupem, které mají achievement u Googlu. */
    internal fun steps(p: PlayerProfile, ids: Set<String> = IDS.keys): Map<String, Int> =
        CHALLENGES.filter { it.id in ids }.associate { it.id to it.progress(p) }.filterValues { it > 0 }
}
