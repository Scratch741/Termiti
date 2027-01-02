// ============================================================
// CardEffect.kt
// ============================================================
package com.example.termiti

/** Jedna možnost volby zdroje (použito v [CardEffect.DecisionChooseResource]). */
data class ResourceOption(val type: ResourceType, val amount: Int)

sealed class CardEffect {
    data class AddResource(val type: ResourceType, val amount: Int) : CardEffect()
    /** Přidá suroviny až příští kolo (turns = 1 → příští tah, 2 → přespříští…). */
    data class AddResourceDelayed(val type: ResourceType, val amount: Int, val turns: Int = 1) : CardEffect()
    data class AddMine(val type: ResourceType, val amount: Int = 1) : CardEffect()
    data class BuildWall(val amount: Int) : CardEffect()
    data class BuildCastle(val amount: Int) : CardEffect()
    /** Převede CELÉ aktuální HP vlastních hradeb na HP hradu (hradby klesnou na 0). */
    object ConvertWallToCastle : CardEffect()
    /** Nastaví hrad i hradby na hodnoty ze začátku hry – nahoru i dolů (Poslední svého rodu). */
    object ResetCastleWall : CardEffect()
    /** Útočí na hráče: nejdřív poškodí hradby, přebytek jde na hrad. */
    data class AttackPlayer(val amount: Int) : CardEffect()
    /** Specializovaný útok POUZE na hradby – žádné přetečení na hrad. */
    data class AttackWall(val amount: Int) : CardEffect()
    /** Přímý zásah hradu – ignoruje hradby. */
    data class AttackCastle(val amount: Int) : CardEffect()
    /** Ukradne zdroj od protivníka a přidá ho sobě. */
    data class StealResource(val type: ResourceType, val amount: Int) : CardEffect()
    /** Zničí zdroj protivníka (bez zisku pro hráče). */
    data class DrainResource(val type: ResourceType, val amount: Int) : CardEffect()
    data class ConditionalEffect(val condition: Condition, val effect: CardEffect) : CardEffect()
    /** Sníží těžbu soupeře daného typu o amount (min 1 – nelze zničit poslední důl). */
    data class DestroyMine(val type: ResourceType, val amount: Int = 1) : CardEffect()
    /** Ukradne count náhodných karet ze soupeřovy ruky do vlastní ruky. */
    data class StealCard(val count: Int = 1) : CardEffect()
    /** Zničí count náhodných karet ze soupeřovy ruky (odejdou do jeho odpadního balíčku). */
    data class BurnCard(val count: Int = 1) : CardEffect()
    /** Přidá count kopií karty s daným id do vlastního balíčku (zamíchá). */
    data class AddCardsToDeck(val cardId: String, val count: Int = 1) : CardEffect()
    /** Přidá count kopií karty s daným id do balíčku SOUPEŘE (zamíchá). */
    data class AddToOpponentDeck(val cardId: String, val count: Int = 1) : CardEffect()
    /** Krysař: každá karta [cardId] v soupeřově ruce a lízacím balíčku zmizí a ubere mu [castle] hradu a [wall] hradeb. */
    data class ExplodeCards(val cardId: String, val castle: Int, val wall: Int) : CardEffect() {
        fun count(target: PlayerState): Int = (target.hand + target.deck).count { it.baseId == cardId }
    }
    /** Přidá count kopií karty s daným id rovnou do vlastní ruky (Vyvolání nemrtvých); co se nevejde, jde do odhazovacího balíčku. */
    data class AddCardsToHand(val cardId: String, val count: Int = 1) : CardEffect()
    /** Očista: zruší všechny kletby na hrajícím (aury seslané soupeřem, [CURSE_AURAS]). */
    object CleanseCurses : CardEffect()
    /**
     * Tvé karty [cardId] (v ruce, balíčku i později vložené) útočí natrvalo o [amount] víc – Lich posílí
     * Kostlivce. Sčítá se ([PlayerState.cardAttackBoost]); na kartě se ukáže tučně posílená hodnota.
     */
    data class BoostCardAttack(val cardId: String, val amount: Int) : CardEffect()
    /** Pasca: při líznutí (ne při zahraní) se ihned spustí [effect] na hráče, který lízl, a karta je zahozena. */
    data class TrapOnDraw(val effect: CardEffect) : CardEffect()
    /** Líže count karet z vlastního balíčku do ruky (přebytečné shoří). */
    data class DrawCard(val count: Int = 1) : CardEffect()
    /** Oba hráči líží count karet (přebytečné shoří). */
    data class DrawBoth(val count: Int = 1) : CardEffect()
    /**
     * Toto kolo: příští zahraná karta bude naklonována — [count] kopií se zamíchá do balíčku.
     * Resetuje se při přechodu na nový tah nebo po aktivaci.
     */
    data class CloneNextPlayed(val count: Int = 2) : CardEffect()
    /** Ukradne amount životů hradu soupeři a přidá je vlastnímu hradu. */
    data class StealCastle(val amount: Int) : CardEffect()
    /** Prohodí celé ruce hráčů – self dostane ruku soupeře a naopak. */
    object SwapHands : CardEffect()
    /**
     * Velký zmatek – oba hráči zahodí celé ruce a líznout stejný počet nových karet ze svého balíčku.
     */
    object RandomizeHands : CardEffect()
    /**
     * Přidá 1 náhodnou kartu daného [costType] přímo do ruky hráče (isGenerated = true).
     * Karta se vybírá z celého poolu — bez decision obrazovky.
     */
    data class GiveRandomCard(val costType: ResourceType) : CardEffect()
    /**
     * Změní [costModifier] na všech kartách v ruce o [delta].
     * [targetOpponent] = false → vlastní ruka, true → soupeřova ruka.
     * Výsledný effectiveCost je vždy omezen na 0–99 (viz Card.effectiveCost).
     */
    data class ModifyHandCost(val delta: Int, val targetOpponent: Boolean = false) : CardEffect()
    /** Aktivuje efekt: za každou DALŠÍ zahranou kartu v tomto kole líznout 1 kartu.
     *  [cardType] = null → libovolný typ; neprázdný řetězec → jen daný typ (např. "Magie"). */
    data class DrawPerCardPlayed(val cardType: String? = null) : CardEffect()
    /**
     * Aktivuje efekt: za každou DALŠÍ zahranou kartu v tomto kole přidat [amount] zdroje [type].
     * [cardType] = null → triggeruje na jakoukoliv kartu; jinak jen na karty daného typu (např. "Útok").
     */
    data class GainResourcePerCardPlayed(
        val type: ResourceType,
        val amount: Int,
        val cardType: String? = null
    ) : CardEffect()
    /**
     * Aktivuje efekt: za každou DALŠÍ zahranou kartu v tomto kole přidat [amount] HP hradu.
     * [cardType] = null → triggeruje na jakoukoliv kartu; jinak jen na karty daného typu (např. "Stavba").
     */
    data class GainCastlePerCardPlayed(
        val amount: Int,
        val cardType: String? = null
    ) : CardEffect()
    /**
     * Persistentní efekt: na začátku každého tahu hráče se karta v ruce automaticky
     * přemění v náhodnou kartu ze hry (jiného typu než ShapeShift).
     * Karta se sama nikdy nehraje — vždy se transformuje dříve, než hráč hraje.
     */
    object ShapeShift : CardEffect()

    /**
     * Převede 1 jednotku dolu [from] na 1 jednotku dolu [to].
     * Netýká se soupeře – operuje výhradně na vlastních dolech.
     * Respektuje floor pro non-CHAOS doly (min 1) – nelze snížit z 1 → 0.
     */
    data class ConvertMine(val from: ResourceType, val to: ResourceType) : CardEffect()

    // ── Rozhodnutí ────────────────────────────────────────────────────────────
    /** Zobrazí [picks] karet ze soupeřova balíčku; hráč vybere jednu k zahození. */
    data class DecisionBurnOpponent(val picks: Int = 4) : CardEffect()
    /**
     * Zobrazí [picks] náhodných karet daného [cardType] ze hry; hráč přidá jednu do ruky.
     * [costReduction] = o kolik bude vybraná karta levnější (0 = žádná sleva).
     */
    data class DecisionChooseType(val cardType: String, val picks: Int = 4, val costReduction: Int = 0) : CardEffect()
    /** Zobrazí [picks] karet z vlastního odhazovacího balíčku; hráč přidá jednu do ruky. */
    data class DecisionFromDiscard(val picks: Int = 4) : CardEffect()
    /** Zobrazí [picks] karet z vlastního balíčku; hráč přidá jednu do ruky jako KOPII. */
    data class DecisionFromDeck(val picks: Int = 4) : CardEffect()
    /** Zobrazí [picks] karet z vlastního balíčku; hráč vybere jednu a ta je PŘESUNUTA do ruky (pravý draw). */
    data class DecisionDrawFromDeck(val picks: Int = 4, val costReduction: Int = 0) : CardEffect()
    /**
     * Zobrazí přesně 4 možnosti: 1 náhodný důl každého typu (Magie, Útok, Kámen, Chaos).
     * Hráč vybere jednu kartu a ta mu přijde do ruky.
     */
    object DecisionMine : CardEffect()
    /**
     * Zobrazí přesně 4 karty — po jedné z každého typu (Magie, Útok, Stavba, Chaos).
     * Karty jsou vybrány chytře na základě aktuální herní situace (HP hradu, suroviny, doly…).
     * Hráč si vybere jednu, která mu přijde do ruky.
     */
    object SmartJoker : CardEffect()
    /** Průlom: když tahle karta poškodila soupeřův hrad, lízni [draw] karet a tah neukončuj (jako Combo). Dává se až za útok. */
    data class Breakthrough(val draw: Int = 1) : CardEffect()
    /** Živá hradba: zaútočí za tolik, kolik má hrající hradeb (nejdřív do hradeb, pak hradu); jeho hradby pak padnou na 0. */
    object WallStrike : CardEffect()
    /**
     * Nekromant: zaútočí za [perCard] × počet karet v odhazovacím balíčku hrajícího (včetně právě zahrané).
     * [every] > 1 = počítá se jen každá [every]-tá karta, [base] = útok navíc (Kostěný drak: 10 + 1 za každé 2 karty).
     */
    data class AttackPerDiscard(val perCard: Int = 1, val every: Int = 1, val base: Int = 0) : CardEffect() {
        /** Útok (bez bonusů aur) při [discard] kartách v odhazovacím balíčku. */
        fun damage(discard: Int): Int = base + discard / every.coerceAtLeast(1) * perCard
    }
    /**
     * Neprůrazná magie: trvající efekt (aura) – dokud trvá, nemůže hrající přijít o hrad ani hradby.
     * [turns] = kolik začátků vlastního tahu vydrží (1 = do začátku příštího tahu).
     */
    data class Ward(val turns: Int = 1) : CardEffect()
    /**
     * Trvající efekt (aura) s hodnotou: [kind] = AURA_MASONS / AURA_CAMP / AURA_BLOOD_MOON / AURA_PLAGUE,
     * [turns] = kolik začátků tahu vlastníka vydrží, [onOpponent] = kletba na soupeře (Mor).
     */
    data class AddAura(val kind: String, val turns: Int, val amount: Int, val onOpponent: Boolean = false) : CardEffect()
    /** Očista: Rozhodnutí – vyber jednu auru (na kterékoli straně) a zruš ji. */
    object DecisionDispelAura : CardEffect()
    /** Válečná rada: Rozhodnutí – vyber jednu z [options] (každá = seznam efektů, provede se celý). */
    data class DecisionChooseEffect(val options: List<List<CardEffect>>) : CardEffect()
    /** Kronikář věků: Rozhodnutí – vyber kartu z odhazovacího balíčku, [copies] jejích kopií se zamíchá do balíčku. */
    data class DecisionDiscardCopies(val copies: Int = 2, val picks: Int = 4) : CardEffect()
    /** Průzkumník: zruš soupeři náhodnou auru (jeho posilu, ne kletbu, kterou na něj seslal hrající). */
    object DispelRandomAura : CardEffect()
    /** Věčný plamen: všechny tvé aury (ne kletby od soupeře) vydrží o [turns] kol déle. */
    data class ExtendAuras(val turns: Int = 2) : CardEffect()
    /** Věčný plamen při zahození: dostaneš náhodnou auru z [RANDOM_AURAS]. */
    object RandomAura : CardEffect()
    /** Prokletý idol: sešle na soupeře náhodnou kletbu z [RANDOM_CURSES]. */
    object RandomCurse : CardEffect()
    /** Temný kodex (do ruky) / Prokletá koruna (do balíčku): [count] náhodných karet, které sesílají kletbu ([curseCardPool]). */
    data class RandomCurseCards(val count: Int = 1, val toHand: Boolean = false) : CardEffect()
    /**
     * Rozhodnutí: vyber 1 z [picks] aur a hned ji spusť ([curse] = kleteb a sešli ji na soupeře). Nabídka je
     * náhodná ze všech aur ve hře, volby: [castChoices].
     */
    data class DecisionCastAura(val curse: Boolean = false, val picks: Int = 4) : CardEffect()
    /**
     * Zloděj run: vyber soupeřovu auru (ne kletbu) a vezmi si ji i se zbývajícími koly. Nemá-li soupeř žádnou,
     * dostaneš [chaos] chaosu. Bez volného místa se ukradená aura jen zruší.
     */
    data class DecisionStealAura(val chaos: Int = 3) : CardEffect()
    /** Praporečník: lízni z balíčku první kartu s aurou; když tam žádná není, nelízne nic. */
    object DrawAuraCard : CardEffect()
    /** [count] náhodných karet s aurou: do ruky (Praporečník při zahození), nebo zamíchat do balíčku (Probuzení run při zahození). */
    data class RandomAuraCard(val count: Int = 1, val toHand: Boolean = true) : CardEffect()
    /** Kámen mudrců: Rozhodnutí ve dvou krocích – vyber surovinu, kterou dáš, a pak tu, na kterou se celá přemění. */
    object DecisionConvertResource : CardEffect()
    /** +1 suroviny [type] za každých [per] vlastních hradeb (Živá hradba při zahození). */
    data class ResourcePerWall(val type: ResourceType, val per: Int) : CardEffect()
    /**
     * Útočí na hráče za [base] + ([bonusPerAttack] × počet útočných karet zahraných v tomto tahu).
     * Počítadlo je v [PlayerState.attackCardsThisTurn] a spravuje ho GameViewModel.
     */
    data class MomentumAttack(val base: Int, val bonusPerAttack: Int) : CardEffect()
    /**
     * Decision: zobrazí celou ruku soupeře; hráč si vybere jednu kartu a ukradne ji.
     */
    object PeekAndStealHand : CardEffect()
    /**
     * Zkopíruje efekty poslední karty zahrané soupeřem ([PlayerState.lastPlayedCard]).
     * Pokud soupeř ještě nic nezahrál, přidá 2 magie (fallback).
     * Vizuálně se karta v ruce přizpůsobuje naposledy zahrané soupeřově kartě
     * (art, popis) prostřednictvím [updateMirrorCards].
     */
    object Mirror : CardEffect()
    /**
     * Zkopíruje efekty poslední karty zahrané SAMOTNÝM hráčem ([PlayerState.lastPlayedCard]).
     * Cena = cena originálu +1 (stejný typ zdroje) — aktualizuje se dynamicky v [updateCloneCards].
     * Pokud hráč ještě nic nezahrál, přidá 2 magie (fallback).
     */
    object Clone : CardEffect()
    /**
     * Zobrazí 3 tlačítka volby zdroje; hráč si vybere jeden a obdrží daný počet surovin.
     * [options] = seznam možností (každá s typem zdroje a množstvím).
     * [drain] = true: vybranou surovinu místo toho ztratí soupeř (Sabotér).
     */
    data class DecisionChooseResource(val options: List<ResourceOption>, val drain: Boolean = false) : CardEffect()

    // ── X-kost efekty ─────────────────────────────────────────────────────────
    /** Poškodí hráče za (X / divisor) kde X = veškerý spotřebovaný zdroj při zahraní karty. */
    data class XScaledAttackPlayer(val divisor: Int = 2) : CardEffect()
    /** Přímý zásah hradu za (X / divisor) – ignoruje hradby. X = veškerý spotřebovaný zdroj. */
    data class XScaledAttackCastle(val divisor: Int = 2) : CardEffect()
    /** Opraví hrad o (X / divisor) kde X = veškerý spotřebovaný zdroj. */
    data class XScaledBuildCastle(val divisor: Int = 2) : CardEffect()
    /** Přidá (X / divisor) k oběma zadaným zdrojům kde X = veškerý spotřebovaný zdroj. */
    data class XScaledDualResource(val typeA: ResourceType, val typeB: ResourceType, val divisor: Int = 2) : CardEffect()

    /**
     * Příští karta zahraná hráčem (nebo AI) se chová jako [Combo] – neukončí tah.
     * Flag [PlayerState.nextCardIsCombo] se nastaví na true a po sehrání příští karty se spotřebuje.
     */
    object NextCardIsCombo : CardEffect()

    /**
     * Okamžitě sníží cenu [count] náhodně vybraných karet v ruce hráče odpovídajícího [costType]
     * o [delta]. Aplikuje se ihned při zahrání karty.
     */
    data class DiscountRandomCard(val delta: Int = 2, val costType: ResourceType? = null, val count: Int = 1, val cardType: String? = null) : CardEffect()
}

/** Efekt otevře hráči výběr (Rozhodnutí). */
val CardEffect.isDecision: Boolean get() =
    this is CardEffect.DecisionBurnOpponent || this is CardEffect.DecisionChooseType || this is CardEffect.DecisionFromDiscard ||
    this is CardEffect.DecisionFromDeck || this is CardEffect.DecisionDrawFromDeck || this is CardEffect.DecisionMine ||
    this is CardEffect.SmartJoker || this is CardEffect.PeekAndStealHand || this is CardEffect.DecisionChooseResource ||
    this is CardEffect.DecisionConvertResource || this is CardEffect.DecisionDispelAura || this is CardEffect.DecisionChooseEffect ||
    this is CardEffect.DecisionDiscardCopies || this is CardEffect.DecisionCastAura || this is CardEffect.DecisionStealAura

/** Chaotická replikace: sama se nekopíruje, čeká až na první jinou kartu. */
internal val Card.isReplication: Boolean get() = effects.any { it is CardEffect.CloneNextPlayed }
