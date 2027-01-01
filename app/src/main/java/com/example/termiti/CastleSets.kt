package com.example.termiti

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable

/**
 * Set hradu a hradby – vždy patří k sobě, hráč vybírá set. [castle] (ID hradu) je zároveň ID setu;
 * ukládá se do profilu jako castleSkin, hradba se z něj odvozuje. Všechny sety mají stavy
 * poškození (CastleDamageData.kt).
 */
class CastleSet(val castle: String, @DrawableRes val castleRes: Int, val wall: String, @DrawableRes val wallRes: Int)

/** Sety, které si může vybrat hráč; losují se i soupeřům mimo kampaň. */
val CASTLE_SETS = listOf(
    CastleSet("castle_player",    R.drawable.castle_player,    "wall_player5",  R.drawable.wall_player5),
    CastleSet("castle_player_3",  R.drawable.castle_player_3,  "wall_player2",  R.drawable.wall_player2),
    CastleSet("castle_player_10", R.drawable.castle_player_10, "wall_player3",  R.drawable.wall_player3),
    CastleSet("castle_player_12", R.drawable.castle_player_12, "wall_player6",  R.drawable.wall_player6),
    CastleSet("castle_player_13", R.drawable.castle_player_13, "wall_player4",  R.drawable.wall_player4),
    CastleSet("castle_player_14", R.drawable.castle_player_14, "wall_player7",  R.drawable.wall_player7),
    CastleSet("castle_player_15", R.drawable.castle_player_15, "wall_player8",  R.drawable.wall_player8),
    CastleSet("castle_player_16", R.drawable.castle_player_16, "wall_player9",  R.drawable.wall_player9),
    CastleSet("castle_player_17", R.drawable.castle_player_17, "wall_player10", R.drawable.wall_player10),
    CastleSet("castle_player_18", R.drawable.castle_player_18, "wall_player11", R.drawable.wall_player11),
    CastleSet("castle_player_19", R.drawable.castle_player_19, "wall_player12", R.drawable.wall_player12),
    CastleSet("castle_player_20", R.drawable.castle_player_20, "wall_player13", R.drawable.wall_player13),
    CastleSet("castle_player_21", R.drawable.castle_player_21, "wall_player14", R.drawable.wall_player14),
    CastleSet("castle_player_22", R.drawable.castle_player_22, "wall_player15", R.drawable.wall_player15),
    CastleSet("castle_player_23", R.drawable.castle_player_23, "wall_player16", R.drawable.wall_player16),
    CastleSet("castle_player_24", R.drawable.castle_player_24, "wall_player17", R.drawable.wall_player17),
    CastleSet("castle_player_25", R.drawable.castle_player_25, "wall_player18", R.drawable.wall_player18),
    CastleSet("castle_player_26", R.drawable.castle_player_26, "wall_player19", R.drawable.wall_player19),
    CastleSet("castle_player_27", R.drawable.castle_player_27, "wall_player20", R.drawable.wall_player20),
    CastleSet("castle_player_28", R.drawable.castle_player_28, "wall_player21", R.drawable.wall_player21),
    CastleSet("castle_player_29", R.drawable.castle_player_29, "wall_player22", R.drawable.wall_player22),
    CastleSet("castle_player_30", R.drawable.castle_player_30, "wall_player23", R.drawable.wall_player23),
    CastleSet("castle_player_31", R.drawable.castle_player_31, "wall_player24", R.drawable.wall_player24),
    CastleSet("castle_player_32", R.drawable.castle_player_32, "wall_player25", R.drawable.wall_player25),
    CastleSet("castle_player_33", R.drawable.castle_player_33, "wall_player26", R.drawable.wall_player26),
    CastleSet("castle_player_34", R.drawable.castle_player_34, "wall_player27", R.drawable.wall_player27),
    CastleSet("castle_player_35", R.drawable.castle_player_35, "wall_player28", R.drawable.wall_player28),
    CastleSet("castle_player_36", R.drawable.castle_player_36, "wall_player29", R.drawable.wall_player29),
    CastleSet("castle_player_37", R.drawable.castle_player_37, "wall_player30", R.drawable.wall_player30)
)

/** Sety lokací kampaně (hráč si je nevybírá). */
private val CAMPAIGN_SETS = listOf(
    CastleSet("castle_player_4", R.drawable.castle_player_4, "wall_goblin",   R.drawable.wall_goblin),
    CastleSet("castle_baziny",   R.drawable.castle_baziny,   "wall_baziny",   R.drawable.wall_baziny),
    CastleSet("castle_hory",     R.drawable.castle_hory,     "wall_hory",     R.drawable.wall_hory),
    CastleSet("castle_citadela", R.drawable.castle_citadela, "wall_citadela", R.drawable.wall_citadela),
    CastleSet("castle_drak",     R.drawable.castle_drak,     "wall_drak",     R.drawable.wall_drak),
    CastleSet("castle_gehenna",  R.drawable.castle_gehenna,  "wall_gehenna",  R.drawable.wall_gehenna)
)

/** Zrušené hrady → nejpodobnější set (staré profily, starší klienti online). */
private val RETIRED_CASTLES = mapOf(
    "castle_player_2" to "castle_player_3", "castle_player_5" to "castle_player_12", "castle_player_6" to "castle_player_12",
    "castle_player_7" to "castle_player_13", "castle_player_8" to "castle_player_13", "castle_player_9" to "castle_player_12",
    "castle_player_11" to "castle_player_10"
)

private val SETS_BY_CASTLE = (CASTLE_SETS + CAMPAIGN_SETS).associateBy { it.castle }
private val SETS_BY_WALL   = (CASTLE_SETS + CAMPAIGN_SETS).associateBy { it.wall }

/** Set podle ID hradu; neznámý nebo zrušený hrad → nejbližší náhrada. */
fun castleSetOf(castleId: String?): CastleSet =
    SETS_BY_CASTLE[RETIRED_CASTLES[castleId] ?: castleId] ?: CASTLE_SETS.first()

/** Set hráče z profilu. */
fun playerCastleSet(): CastleSet =
    castleSetOf(PlayerProfileManager.profile?.castleSkin).takeIf { it in CASTLE_SETS } ?: CASTLE_SETS.first()

/** Náhodný set soupeře mimo kampaň. Volat JEDNOU na začátku hry a uložit. */
fun randomCastleSet(): CastleSet = CASTLE_SETS.filter { it.castle !in STATUS_LOOKS }.random()

fun castleSkinDrawable(skinId: String): Int = castleSetOf(skinId).castleRes

/** Hradba podle ID (kampaň). Výchozí „wall_player" ze starších dat = hradba prvního setu. */
fun wallSkinDrawable(skinId: String): Int = (SETS_BY_WALL[skinId] ?: CASTLE_SETS.first()).wallRes

@Composable
internal fun castleSetLabel(id: String): String {
    val s = LocalStrings.current
    return when (id) {
        "castle_player_3"  -> s.setChapel
        "castle_player_10" -> s.setBorder
        "castle_player_12" -> s.setFortress
        "castle_player_13" -> s.setTower
        "castle_player_14" -> s.skinObsidian
        "castle_player_15" -> s.skinBone
        "castle_player_16" -> s.skinDwarven
        "castle_player_17" -> s.skinViking
        "castle_player_18" -> s.skinCrystal
        "castle_player_19" -> s.setDesert
        "castle_player_20" -> s.setFrozen
        "castle_player_21" -> s.setElven
        "castle_player_22" -> s.setVampire
        "castle_player_23" -> s.setPirate
        "castle_player_24" -> s.setFungal
        "castle_player_25" -> s.setSun
        "castle_player_26" -> s.setEastern
        "castle_player_27" -> s.setCelestial
        "castle_player_28" -> s.setNorman
        "castle_player_29" -> s.setGothic
        "castle_player_30" -> s.setBishop
        "castle_player_31" -> s.setCrusader
        "castle_player_32" -> s.setDepths
        "castle_player_33" -> s.setWolf
        "castle_player_34" -> s.setRaven
        "castle_player_35" -> s.setPatched
        else               -> lookName(s.lookNames, id).ifEmpty { s.castleClassic }
    }
}
