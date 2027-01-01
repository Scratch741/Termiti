package com.example.termiti

import androidx.annotation.DrawableRes
import kotlinx.serialization.Serializable

/** Skupina úkolu: hráč má každý den z každé skupiny jeden, takže se tři úkoly nikdy nepodobají. */
enum class QuestGroup { WIN, CARDS, DEED }

/** Druh úkolu. Jména se ukládají do telefonu – nepřejmenovávat. [artRes] = malba na kartě úkolu. */
@Serializable
enum class QuestType(val group: QuestGroup, @DrawableRes val artRes: Int) {
    WIN_GAMES   (QuestGroup.WIN,   R.drawable.art_prapornik),       // výhry v jakémkoliv módu
    WIN_ONLINE  (QuestGroup.WIN,   R.drawable.art_vzajemna_zkaza),
    WIN_CAMPAIGN(QuestGroup.WIN,   R.drawable.art_oblehani),
    WIN_ROGUE   (QuestGroup.WIN,   R.drawable.art_osudova_mince),   // vyhrané souboje v roguelike

    PLAY_CARDS  (QuestGroup.CARDS, R.drawable.art_tajna_knihovna),
    PLAY_ATTACK (QuestGroup.CARDS, R.drawable.art_dvojity_utok),
    PLAY_BUILD  (QuestGroup.CARDS, R.drawable.art_cihla_na_cihlu),
    PLAY_MAGIC  (QuestGroup.CARDS, R.drawable.art_vestba),
    PLAY_CHAOS  (QuestGroup.CARDS, R.drawable.art_chaoticky_vybuch),
    PLAY_MINE   (QuestGroup.CARDS, R.drawable.art_tunely),
    PLAY_COMBO  (QuestGroup.CARDS, R.drawable.art_momentum),

    DEAL_DAMAGE (QuestGroup.DEED,  R.drawable.art_lamac_bran),      // poškození soupeřova hradu kartami
    BUILD_UP    (QuestGroup.DEED,  R.drawable.art_citadela),        // hrad + hradba přidané kartami
    PLAY_GAMES  (QuestGroup.DEED,  R.drawable.art_valecny_trenink)  // odehrané zápasy, i prohrané
}

@Serializable
data class DailyQuest(
    val id        : String,
    val type      : QuestType,
    val target    : Int,
    val progress  : Int     = 0,
    val rewardGold: Int,
    val rewardXp  : Int,
    val rewardGems: Int     = 0,
    val claimed   : Boolean = false
) {
    val completed: Boolean get() = progress >= target
    val canClaim : Boolean get() = completed && !claimed

    fun label(): String {
        val s = LanguageManager.currentStrings
        return pluralText(when (type) {
            QuestType.WIN_GAMES    -> s.questWinGames
            QuestType.WIN_ONLINE   -> s.questWinOnline
            QuestType.WIN_CAMPAIGN -> s.questWinCampaign
            QuestType.WIN_ROGUE    -> s.questWinRogue
            QuestType.PLAY_CARDS   -> s.questPlayCards
            QuestType.PLAY_ATTACK  -> s.questPlayAttack
            QuestType.PLAY_BUILD   -> s.questPlayBuild
            QuestType.PLAY_MAGIC   -> s.questPlayMagic
            QuestType.PLAY_CHAOS   -> s.questPlayChaos
            QuestType.PLAY_MINE    -> s.questPlayMine
            QuestType.PLAY_COMBO   -> s.questPlayCombo
            QuestType.DEAL_DAMAGE  -> s.questDealDamage
            QuestType.BUILD_UP     -> s.questBuildUp
            QuestType.PLAY_GAMES   -> s.questPlayGames
        }, target)
    }
}

/**
 * Text s číslem ve správném tvaru. Tvary v překladu odděluje „|“: tři = 1 / 2–4 / ostatní (čeština),
 * dva = 1 / ostatní (angličtina), jeden = pro všechna čísla (starší jazykové balíčky).
 */
internal fun pluralText(forms: String, n: Int): String {
    val f = forms.split('|')
    val i = when {
        n == 1               -> 0
        f.size > 2 && n <= 4 -> 1
        else                 -> f.lastIndex
    }
    return f[i.coerceAtMost(f.lastIndex)].format(n)
}

// ── Pool šablon úkolů ─────────────────────────────────────────────────────────
private fun quest(type: QuestType, target: Int, gold: Int, xp: Int, gems: Int = 0) =
    DailyQuest(id = "", type = type, target = target, rewardGold = gold, rewardXp = xp, rewardGems = gems)

// Diamanty: výhra dá vždy, ostatní úkoly jen v těžší podobě – v průměru asi 3 denně. Po dohrání kampaně tak na všechny
// vzhledy za diamanty stačí měsíc až dva. Po změně cen nebo odměn přepočítej: tools/ekonomika.py
// id je prázdné — QuestManager přiřadí UUID při generování
internal val QUEST_POOL: List<DailyQuest> = listOf(
    quest(QuestType.WIN_GAMES,    1,   50,  30,  gems = 1),
    quest(QuestType.WIN_GAMES,    3,   120, 75,  gems = 2),
    quest(QuestType.WIN_GAMES,    5,   200, 100, gems = 3),
    quest(QuestType.WIN_ONLINE,   1,   80,  50,  gems = 2),
    quest(QuestType.WIN_ONLINE,   3,   200, 100, gems = 3),
    quest(QuestType.WIN_CAMPAIGN, 1,   70,  40,  gems = 1),
    quest(QuestType.WIN_CAMPAIGN, 3,   150, 80,  gems = 2),
    quest(QuestType.WIN_ROGUE,    2,   90,  50,  gems = 1),
    quest(QuestType.WIN_ROGUE,    4,   170, 90,  gems = 2),

    quest(QuestType.PLAY_CARDS,   30,  80,  40),
    quest(QuestType.PLAY_CARDS,   50,  130, 60,  gems = 1),
    quest(QuestType.PLAY_ATTACK,  10,  60,  35),
    quest(QuestType.PLAY_ATTACK,  20,  110, 60,  gems = 1),
    quest(QuestType.PLAY_BUILD,   10,  60,  35),
    quest(QuestType.PLAY_BUILD,   20,  110, 60,  gems = 1),
    quest(QuestType.PLAY_MAGIC,   10,  60,  35),
    quest(QuestType.PLAY_MAGIC,   20,  110, 60,  gems = 1),
    quest(QuestType.PLAY_CHAOS,   8,   70,  40),
    quest(QuestType.PLAY_CHAOS,   16,  120, 65,  gems = 1),
    quest(QuestType.PLAY_MINE,    4,   60,  35),
    quest(QuestType.PLAY_MINE,    8,   110, 60,  gems = 1),
    quest(QuestType.PLAY_COMBO,   5,   60,  35),
    quest(QuestType.PLAY_COMBO,   12,  120, 65,  gems = 1),

    quest(QuestType.DEAL_DAMAGE,  50,  60,  35),
    quest(QuestType.DEAL_DAMAGE,  100, 110, 60,  gems = 1),
    quest(QuestType.DEAL_DAMAGE,  200, 180, 90,  gems = 2),
    quest(QuestType.BUILD_UP,     60,  60,  35),
    quest(QuestType.BUILD_UP,     120, 110, 60,  gems = 1),
    quest(QuestType.PLAY_GAMES,   2,   60,  35),
    quest(QuestType.PLAY_GAMES,   4,   110, 60,  gems = 1),
)

/** Trojice na nový den: z každé skupiny jeden úkol. */
internal fun rollDailyQuests(random: kotlin.random.Random = kotlin.random.Random): List<DailyQuest> =
    QuestGroup.entries.map { g -> rollQuest(g, not = null, random) }

/** Náhodný úkol skupiny [group] jiného druhu než [not]; nejdřív se losuje druh, ať druhy s víc obtížnostmi nepadají častěji. */
internal fun rollQuest(group: QuestGroup, not: QuestType?, random: kotlin.random.Random = kotlin.random.Random): DailyQuest {
    val type = QuestType.entries.filter { it.group == group && it != not }.random(random)
    return QUEST_POOL.filter { it.type == type }.random(random)
}

/** Rozdělaný úkol uložený před změnou odměn dostane odměny z dnešní šablony. */
internal fun DailyQuest.withCurrentReward(): DailyQuest {
    val t = if (claimed) null else QUEST_POOL.find { it.type == type && it.target == target }
    return if (t == null) this else copy(rewardGold = t.rewardGold, rewardXp = t.rewardXp, rewardGems = t.rewardGems)
}
