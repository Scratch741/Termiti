// ============================================================
// GameState.kt
// ============================================================
package com.example.termiti

/** Po konci tohoto kola rozhodne vyšší hrad. Stejné číslo je v server/game/GameSession.js a v textech pravidel. */
const val ROUND_LIMIT = 60

data class GameState(
    val playerState: PlayerState,
    val aiState: PlayerState,
    var currentTurn: Int = 1,
    var activePlayer: ActivePlayer = ActivePlayer.PLAYER,
    val playerWinTarget: Int = 70,  // constructed 100 (CONSTRUCTED_WIN_TARGET); +5 s pasivní schopností extra_castle
    val aiWinTarget: Int = 70,      // +5, pokud hráč má iron_bastion nebo AI má extra_castle
    val playerMaxHand: Int = 7,     // zvýší se na 8 s pasivní schopností extra_hand_card
    val aiMaxHand: Int = 7          // zvýší se na 8, pokud AI dostala extra_hand_card
) {
    fun checkWinCondition(): GameResult? {
        val playerDead  = playerState.castleHP <= 0
        val aiDead      = aiState.castleHP     <= 0
        val playerBuilt = playerState.castleHP >= playerWinTarget
        val aiBuilt     = aiState.castleHP     >= aiWinTarget
        return when {
            // Simultánní smrt / simultánní postavení → remíza (prohra pro oba)
            playerDead  && aiDead   -> GameResult.DRAW_BOTH_DEAD
            playerBuilt && aiBuilt  -> GameResult.DRAW
            playerDead              -> GameResult.PLAYER_CASTLE_DESTROYED
            aiDead                  -> GameResult.AI_CASTLE_DESTROYED
            playerBuilt             -> GameResult.PLAYER_CASTLE_BUILT
            aiBuilt                 -> GameResult.AI_CASTLE_BUILT
            // Limit kol: až po vyhodnocení normálních podmínek, spustí se po konci
            // posledního zobrazeného kola (hráč vidí "Kolo 60", tah se přičte na 61).
            // Pokud jsou oba balíčky prázdné, hra skončila vyčerpáním karet (ne časovým
            // limitem) → použij "Balíčky došly" zprávu, ne "Limit 60 kol".
            currentTurn > ROUND_LIMIT -> if (playerState.deck.isEmpty() && aiState.deck.isEmpty())
                                           resolveByHp()
                                       else
                                           resolveByHpTurnLimit()
            else                    -> null
        }
    }

    /** Porovná hrady po vzájemném přeskočení kola s prázdnými balíčky. */
    fun resolveByHp(): GameResult = when {
        playerState.castleHP > aiState.castleHP -> GameResult.PLAYER_HP_WINS
        aiState.castleHP > playerState.castleHP -> GameResult.AI_HP_WINS
        else                                    -> GameResult.DRAW
    }

    /** Porovná hrady po dosažení limitu kol ([ROUND_LIMIT]). */
    fun resolveByHpTurnLimit(): GameResult = when {
        playerState.castleHP > aiState.castleHP -> GameResult.PLAYER_HP_WINS_TURN_LIMIT
        aiState.castleHP > playerState.castleHP -> GameResult.AI_HP_WINS_TURN_LIMIT
        else                                    -> GameResult.DRAW
    }
}