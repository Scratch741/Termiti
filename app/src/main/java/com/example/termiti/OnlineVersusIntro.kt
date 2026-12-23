package com.example.termiti

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

// ============================================================
// OnlineVersusIntro.kt
// Úvod online zápasu před mulliganem: hráč proti soupeři.
//
// Scéna: bojiště, na kterém se bude hrát (pozadí vybrané serverem), ztmavené.
// Dvě kovaná okna ve stylu statistik hráče přilétnou z boků – jméno na desce v barvě strany,
// portrét s praporem, hodnocení, výsledky v módu a pasivní schopnosti s popisem. Uprostřed dopadne bronzový medailon „VS" s otřesem a zábleskem. Dole kdo začíná
// a ukazatel času; klepnutím se úvod přeskočí.
// ============================================================

private val VsGold    = Color(0xFFE2AA5A)
private val VsTeal    = Color(0xFF3DBFAD)

/** Přechod jména mé strany – tyrkysový protějšek TitleGold / TitleBlood. */
private val TitleTeal = listOf(Color(0xFFDFFFF9), Color(0xFF8FE6D7), Color(0xFF34A897), Color(0xFF1C5F56))

/** Celková délka úvodu bez odchodu (příchod + držení). */
private const val VS_HOLD_MS = 4300L

/** Jedna strana zápasu tak, jak ji úvod ukazuje. */
internal class VsSide(
    val name: String,
    val avatar: String,
    val level: Int,
    val rating: Int?,
    val stats: OnlineModeStats?,
    val abilities: List<PassiveAbility>,
    val bannerSkin: String,
    val isMe: Boolean
)

@Composable
internal fun OnlineVersusIntro(vm: OnlineLobbyViewModel, onDone: () -> Unit) {
    val s            = LocalStrings.current
    val match        by vm.matchInfo
    val myRating     by vm.myRating
    val oppRating    by vm.opponentRating
    val playerName   by vm.playerName
    val allModeStats by vm.allModeStats
    val background   by vm.battleBackgroundResId
    val profile      = PlayerProfileManager.profile

    val mode      = match?.mode ?: "normal"
    val modeLabel = if (mode == "super_random") s.mpSuperRandom else s.mpQuickMatch
    val iStart    = match?.side == "A"

    val me = VsSide(
        name      = playerName.ifBlank { profile?.name ?: s.lbPlayer },
        avatar    = profile?.avatar ?: "player_icon_1",
        level     = profile?.level ?: -1,
        rating    = myRating,
        // Skóre v daném módu: preferuj data z MATCH_FOUND, záloha statistiky z WELCOME
        stats     = match?.myStats ?: allModeStats[mode],
        abilities = profile?.activeAbilities?.mapNotNull { PassiveAbility.fromId(it) } ?: emptyList(),
        bannerSkin = playerBannerSkin(),
        isMe      = true
    )
    val opp = VsSide(
        name      = match?.opponentName ?: s.opponentDefault,
        avatar    = match?.opponentAvatar ?: "enemy_icon_1",
        level     = match?.opponentLevel ?: -1,
        rating    = oppRating,
        stats     = match?.opponentStats,
        abilities = match?.opponentAbilities?.mapNotNull { PassiveAbility.fromId(it) } ?: emptyList(),
        // Starší server prapor neposílá → stejný jako pak na bojišti, vylosovaný podle jména
        bannerSkin = match?.opponentBannerSkin ?: opponentBannerSkin(match?.opponentName ?: s.opponentDefault),
        isMe      = false
    )
    VersusIntroContent(me, opp, modeLabel, iStart, background, onDone)
}

/** Vlastní scéna úvodu – bez ViewModelu, aby šla vykreslit i v náhledu. */
@Composable
internal fun VersusIntroContent(me: VsSide, opp: VsSide, modeLabel: String, iStart: Boolean, background: Int, onDone: () -> Unit) {
    val s     = LocalStrings.current
    val scope = rememberCoroutineScope()
    val enter = remember { Animatable(0f) }   // příchod desek (pružina)
    val slam  = remember { Animatable(0f) }   // dopad „VS"
    val shake = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    val timer = remember { Animatable(0f) }   // ukazatel do konce úvodu
    val exit  = remember { Animatable(0f) }
    var leaving by remember { mutableStateOf(false) }

    fun leave() {
        if (leaving) return
        leaving = true
        scope.launch {
            exit.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            onDone()
        }
    }

    LaunchedEffect(Unit) {
        launch { enter.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)) }
        launch { timer.animateTo(1f, tween(VS_HOLD_MS.toInt(), easing = LinearEasing)) }
        delay(330)
        slam.animateTo(1f, tween(230, easing = FastOutLinearInEasing))
        SoundManager.playPackBurst()
        launch { flash.snapTo(0.75f); flash.animateTo(0f, tween(520)) }
        launch { shake.snapTo(1f); shake.animateTo(0f, tween(420)) }
        delay(VS_HOLD_MS - 560)
        leave()
    }

    val inf = rememberInfiniteTransition(label = "vs")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - exit.value }
            .pointerInput(Unit) { detectTapGestures { leave() } }   // klepnutí úvod přeskočí (a blokuje hru pod ním)
    ) {
        val W = maxWidth
        val H = maxHeight

        // ── Bojiště, na kterém se bude hrát, ztmavené do pozadí ───────────────
        Image(
            painter            = painterResource(background),
            contentDescription = null,
            modifier           = Modifier.fillMaxSize().graphicsLayer { val z = 1.06f - 0.06f * enter.value; scaleX = z; scaleY = z },
            contentScale       = ContentScale.Crop
        )
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(Color(0xCC07050A))
                drawRect(Brush.radialGradient(
                    0f to Color.Transparent, 0.55f to Color(0x55000000), 1f to Color(0xE6000000),
                    center = Offset(size.width / 2, size.height / 2), radius = size.maxDimension * 0.62f
                ))
            }
        )

        val panelW = minOf(W * 0.40f, 370.dp)
        // Výška: mezi nadpisem módu (~40 dp) a spodním pruhem (~45 dp), ať se nepřekrývají
        val panelH = minOf(H * 0.71f, 292.dp)

        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val a = if (GameSettings.reduceMotion) 0f else shake.value
                translationX = sin(a * 44f) * a * 10.dp.toPx()
                translationY = cos(a * 37f) * a * 6.dp.toPx()
            }
        ) {
            // ── Mód nahoře ──────────────────────────────────────────────────
            Column(
                Modifier.align(Alignment.TopCenter).padding(top = H * 0.035f)
                    .graphicsLayer { alpha = enter.value.coerceIn(0f, 1f); translationY = (1f - enter.value) * -20.dp.toPx() },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                CampaignTitle(modeLabel, fontSize = 17.sp)
                BronzeDivider(Modifier.width(240.dp))
            }

            // ── Desky hráčů a VS ────────────────────────────────────────────
            Row(
                // o kousek výš: dole je spodní pruh vyšší než nadpis módu nahoře
                Modifier.align(Alignment.Center).offset(y = (-9).dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                VsPanel(me, panelW, panelH, Modifier.graphicsLayer {
                    val e = enter.value
                    translationX = -(1f - e) * W.toPx() * 0.6f - exit.value * 120.dp.toPx()
                    alpha = e.coerceIn(0f, 1f)
                })
                VsEmblem(slam = slam.value, pulse = pulse)
                VsPanel(opp, panelW, panelH, Modifier.graphicsLayer {
                    val e = enter.value
                    translationX = (1f - e) * W.toPx() * 0.6f + exit.value * 120.dp.toPx()
                    alpha = e.coerceIn(0f, 1f)
                })
            }

            // ── Kdo začíná + ukazatel času ─────────────────────────────────
            Column(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                    .graphicsLayer { alpha = slam.value },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    Modifier.height(28.dp).widthIn(min = 200.dp)
                        .forgedPlate()
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (iStart) s.vsYouStart else s.vsOpponentStarts,
                        style = obsLabelStyle(11.sp, if (iStart) VsTeal else BronzeText, 1.sp)
                    )
                }
                // tenký zlatý ukazatel, kolik zbývá do mulliganu, a vedle nápověda
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.width(150.dp).height(3.dp).drawBehind {
                            drawRect(Color(0x40604222))
                            drawRect(Brush.horizontalGradient(listOf(BronzeDark, BronzeLight)), size = size.copy(width = size.width * (1f - timer.value)))
                        }
                    )
                    Text(s.vsTapToSkip, color = ObsTextMuted.copy(alpha = 0.8f), fontSize = 9.sp)
                }
            }
        }

        // Záblesk při dopadu VS
        Canvas(Modifier.fillMaxSize()) {
            val a = flash.value
            if (a > 0.01f) drawRect(Brush.radialGradient(
                0f to Color.White.copy(alpha = a), 0.3f to VsGold.copy(alpha = a * 0.6f), 1f to Color.Transparent,
                center = Offset(size.width / 2, size.height / 2), radius = size.minDimension * 0.55f
            ))
        }
    }
}

/**
 * „VS" uprostřed: kovaný bronzový medailon s obsidiánovým středem (jako SwapMedallion),
 * dopadne z velkého měřítka. Za ním dýchá teplá záře a svislé bronzové linky dělí desky.
 */
@Composable
private fun VsEmblem(slam: Float, pulse: Float) {
    Box(Modifier.size(width = 92.dp, height = 230.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val a = slam
            val lineW = 1.dp.toPx()
            val cx = size.width / 2
            // svislé bronzové linky mizející nahoru a dolů, na koncích kosočtverec
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, Bronze.copy(alpha = 0.85f * a)), startY = 0f, endY = size.height * 0.32f),
                topLeft = Offset(cx - lineW / 2, 0f), size = size.copy(width = lineW, height = size.height * 0.32f)
            )
            drawRect(
                Brush.verticalGradient(listOf(Bronze.copy(alpha = 0.85f * a), Color.Transparent), startY = size.height * 0.68f, endY = size.height),
                topLeft = Offset(cx - lineW / 2, size.height * 0.68f), size = size.copy(width = lineW, height = size.height * 0.32f)
            )
            // teplá záře za medailonem
            drawCircle(Brush.radialGradient(
                0f to Color(0xFFE2AA5A).copy(alpha = (0.30f + 0.16f * pulse) * a), 1f to Color.Transparent,
                center = center, radius = size.width * 0.78f
            ), radius = size.width * 0.78f)
        }
        // medailon dopadá s písmeny
        Box(
            Modifier.size(70.dp).graphicsLayer {
                val sc = 2.2f - 1.2f * slam
                scaleX = sc; scaleY = sc
                alpha  = slam
            },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center
                val r = size.minDimension / 2 - 1.dp.toPx()
                drawCircle(Color.Black.copy(alpha = 0.6f), r + 1.dp.toPx(), c + Offset(0f, 3.dp.toPx()))
                drawCircle(Color.Black.copy(alpha = 0.9f), r)
                drawCircle(Brush.verticalGradient(listOf(BronzeLight, Bronze, BronzeDark), startY = c.y - r, endY = c.y + r), r - 1f)
                drawCircle(Color(0x33FFF0D0), r - 2.dp.toPx(), style = Stroke(1f))
                val ri = r * 0.80f
                drawCircle(Color.Black.copy(alpha = 0.8f), ri + 1f)
                drawCircle(Brush.radialGradient(listOf(Color(0xFF2E2529), Color(0xFF0B090B)), center = c - Offset(0f, ri * 0.3f), radius = ri * 1.3f), ri)
                drawCircle(Bronze.copy(alpha = 0.5f), ri - 2.dp.toPx(), style = Stroke(1f))
                // čtyři drobné kosočtverce na prstenci (sever, jih, západ, východ)
                val d = 2.5.dp.toPx()
                for (k in 0 until 4) {
                    val ang = Math.toRadians(90.0 * k)
                    val p = c + Offset((cos(ang) * (r * 0.9f)).toFloat(), (sin(ang) * (r * 0.9f)).toFloat())
                    drawPath(androidx.compose.ui.graphics.Path().apply {
                        moveTo(p.x, p.y - d); lineTo(p.x + d, p.y); lineTo(p.x, p.y + d); lineTo(p.x - d, p.y); close()
                    }, Color(0xFFF2D49A))
                }
            }
            // Verzálky Cinzelu sedí o kousek nad středem řádku – posun dolů je dá do středu.
            CampaignTitle("VS", fontSize = 27.sp, modifier = Modifier.offset(y = 1.5.dp))
        }
    }
}

/** Okno jedné strany ve stylu statistik: jméno na desce, portrét s praporem, výsledky a schopnosti. */
@Composable
private fun VsPanel(side: VsSide, width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    DialogPanel(
        modifier.size(width, height), horizontalPadding = 24.dp, bottomPadding = 16.dp,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DialogTitle(side.name, fontSize = nameSize(side.name), gradient = if (side.isMe) TitleTeal else TitleBlood)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // Prapor visí mimo rozměry portrétu; jméno je na desce, na jmenovce je proto úroveň
            Box(Modifier.size(width = 84.dp, height = 178.dp), contentAlignment = Alignment.TopCenter) {
                ArenaBanner(bannerSkinDrawable(side.bannerSkin), mirrored = !side.isMe)
                ArenaPortrait(side.avatar, if (side.level >= 0) s.profileLevel.format(side.level) else side.name, isPlayer = side.isMe, active = true)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerStatsBlock(side.rating, side.stats, side.abilities.take(2), compact = true)
            }
        }
    }
}
