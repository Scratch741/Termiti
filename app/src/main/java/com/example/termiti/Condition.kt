// ============================================================
// Condition.kt
// ============================================================
package com.example.termiti
sealed class Condition {
    data class ResourceAbove(val type: ResourceType, val threshold: Int) : Condition()
    /** Na soupeři je aspoň jedna kletba (Obří pavouk). */
    object OpponentCursed : Condition()
    /** V lízacím balíčku nejsou dvě stejné karty (Poslední svého rodu); prázdný balíček vyhoví. */
    object UniqueDeck : Condition()
    data class WallAbove(val threshold: Int) : Condition()
    data class WallBelow(val threshold: Int) : Condition()
    data class CastleAbove(val threshold: Int) : Condition()
    data class CastleBelow(val threshold: Int) : Condition()
    /** Platí, pokud TATO karta (právě hraná) má daný typ (např. "Útok", "Stavba", "Důl", "Magie", "Chaos"). */
    data class LastPlayedType(val cardType: String) : Condition()
    /** Platí, pokud hráč má více daného zdroje než soupeř. */
    data class ResourceMoreThanOpponent(val type: ResourceType) : Condition()
}