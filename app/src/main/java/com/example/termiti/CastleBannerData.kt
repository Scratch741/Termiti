package com.example.termiti

// Generuje tools/castle_banners.py build z tools/castle_banners.json – neupravovat ručně.

/** Prapor na hradu: horní střed (u, v) v plátně stavu poškození, sklon stěny (pokles na jednotku šířky), šířka (zlomek plátna, výška = 2×). */
internal class CastleBannerSpot(val u: Float, val v: Float, val slope: Float, val w: Float)

internal val CASTLE_BANNERS: Map<Int, List<CastleBannerSpot>> = mapOf(
    R.drawable.castle_player to listOf(CastleBannerSpot(0.325f, 0.385f, 0.000f, 0.050f), CastleBannerSpot(0.465f, 0.462f, 0.000f, 0.055f)),
    R.drawable.castle_player_3 to listOf(CastleBannerSpot(0.430f, 0.475f, 0.000f, 0.045f), CastleBannerSpot(0.555f, 0.400f, -0.050f, 0.045f)),
    R.drawable.castle_player_10 to listOf(CastleBannerSpot(0.440f, 0.262f, -0.120f, 0.045f), CastleBannerSpot(0.380f, 0.505f, 0.120f, 0.042f)),
    R.drawable.castle_player_12 to listOf(CastleBannerSpot(0.555f, 0.205f, 0.000f, 0.040f), CastleBannerSpot(0.670f, 0.345f, 0.000f, 0.042f)),
    R.drawable.castle_player_13 to listOf(CastleBannerSpot(0.475f, 0.400f, 0.000f, 0.050f), CastleBannerSpot(0.735f, 0.540f, 0.000f, 0.038f)),
    R.drawable.castle_player_14 to listOf(CastleBannerSpot(0.505f, 0.360f, 0.000f, 0.040f)),
    R.drawable.castle_player_15 to listOf(CastleBannerSpot(0.455f, 0.445f, 0.000f, 0.042f)),
    R.drawable.castle_player_16 to listOf(CastleBannerSpot(0.515f, 0.275f, 0.000f, 0.045f)),
    R.drawable.castle_player_17 to listOf(CastleBannerSpot(0.430f, 0.370f, 0.000f, 0.048f)),
    R.drawable.castle_player_18 to listOf(CastleBannerSpot(0.498f, 0.305f, 0.000f, 0.034f)),
    R.drawable.castle_player_19 to listOf(CastleBannerSpot(0.435f, 0.525f, 0.000f, 0.048f)),
    R.drawable.castle_player_20 to listOf(CastleBannerSpot(0.450f, 0.690f, 0.000f, 0.045f), CastleBannerSpot(0.655f, 0.530f, 0.000f, 0.038f)),
    R.drawable.castle_player_21 to listOf(CastleBannerSpot(0.512f, 0.440f, 0.000f, 0.035f)),
    R.drawable.castle_player_22 to listOf(CastleBannerSpot(0.545f, 0.525f, 0.000f, 0.035f), CastleBannerSpot(0.630f, 0.525f, 0.000f, 0.035f)),
    R.drawable.castle_player_24 to listOf(CastleBannerSpot(0.655f, 0.565f, 0.000f, 0.035f)),
    R.drawable.castle_player_25 to listOf(CastleBannerSpot(0.470f, 0.635f, -0.120f, 0.050f)),
    R.drawable.castle_player_26 to listOf(CastleBannerSpot(0.550f, 0.680f, 0.000f, 0.045f)),
    R.drawable.castle_player_27 to listOf(CastleBannerSpot(0.435f, 0.715f, 0.000f, 0.035f)),
    R.drawable.castle_player_28 to listOf(CastleBannerSpot(0.525f, 0.258f, -0.140f, 0.060f), CastleBannerSpot(0.700f, 0.232f, -0.140f, 0.060f)),
    R.drawable.castle_player_29 to listOf(CastleBannerSpot(0.607f, 0.505f, 0.000f, 0.040f), CastleBannerSpot(0.485f, 0.755f, 0.000f, 0.040f)),
    R.drawable.castle_player_30 to listOf(CastleBannerSpot(0.535f, 0.375f, 0.000f, 0.045f), CastleBannerSpot(0.605f, 0.525f, 0.000f, 0.040f)),
    R.drawable.castle_player_4 to listOf(CastleBannerSpot(0.355f, 0.480f, 0.000f, 0.040f), CastleBannerSpot(0.405f, 0.350f, 0.000f, 0.040f)),
    R.drawable.castle_hory to listOf(CastleBannerSpot(0.480f, 0.310f, 0.000f, 0.050f), CastleBannerSpot(0.260f, 0.535f, 0.000f, 0.050f)),
)
