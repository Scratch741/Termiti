package com.example.termiti

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val StBgCard      = Color(0xFF1A1320)
private val StGold        = Color(0xFFD4A843)
private val StTealLight   = Color(0xFF3DBFAD)
private val StTextPrimary = Color(0xFFEDE0C4)
private val StTextMuted   = Color(0xFF7A6E5F)

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    var musicVol by remember { mutableFloatStateOf(SoundManager.musicVolume) }
    var sfxVol   by remember { mutableFloatStateOf(SoundManager.sfxVolume) }
    val s           = LocalStrings.current
    val currentPack by LanguageManager.currentPackState

    // Systémové Zpět: zpět do menu (dřív zavřelo celou hru)
    androidx.activity.compose.BackHandler { onBack() }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val W = maxWidth
        val H = maxHeight

        // ── Pozadí – stejné jako main menu ───────────────────────────────────
        MenuBackground()

        // ── Pochodně – stejná logika jako v MenuScreen ────────────────────────
        val imgAR  = 1791f / 975f
        val dispAR = W.value / H.value.coerceAtLeast(1f)
        val imgDispW: Dp
        val imgDispH: Dp
        val cropX: Dp
        val cropY: Dp
        if (dispAR >= imgAR) {
            imgDispW = W
            imgDispH = W / imgAR
            cropX    = 0.dp
            cropY    = (imgDispH - H) / 2f
        } else {
            imgDispW = H * imgAR
            imgDispH = H
            cropX    = (imgDispW - W) / 2f
            cropY    = 0.dp
        }
        val torchSize = H * 0.15f
        TorchFlame(
            modifier = Modifier.align(Alignment.TopStart).offset(
                x = imgDispW * 0.112f - cropX - torchSize / 2,
                y = imgDispH * 0.17f  - cropY - torchSize * 0.80f
            ),
            size = torchSize, seed = 0f
        )
        TorchFlame(
            modifier = Modifier.align(Alignment.TopStart).offset(
                x = imgDispW * 0.898f - cropX - torchSize / 2,
                y = imgDispH * 0.17f  - cropY - torchSize * 0.80f
            ),
            size = torchSize, seed = 1.7f
        )

        // ── Stejný 3-sloupcový layout jako hlavní menu ────────────────────────
        val profile          = PlayerProfileManager.profile
        val centerW          = minOf(W * 0.46f, H * 1.0f)
        val iconSize         = H * 0.12f
        val leftColShift     = -5.dp
        val leftColVertShift = 30.dp
        val rightColShift    = -25.dp
        val rightColVertShift= 35.dp
        val centerShift      = 9.dp

        Row(
            modifier          = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                                    .padding(vertical = H * 0.02f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ── Levý sloupec – profil ─────────────────────────────────────────
            Box(
                modifier         = Modifier.fillMaxHeight().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (profile != null) {
                    Column(
                        modifier            = Modifier.offset(x = leftColShift, y = leftColVertShift),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(H * 0.025f)
                    ) {
                        ProfileInfo(profile, H)
                    }
                }
            }

            // ── Střed – nastavení ─────────────────────────────────────────────
            Box(
                modifier         = Modifier.fillMaxHeight().width(centerW).offset(x = centerShift),
                contentAlignment = Alignment.Center
            ) {
                // Okno ve stylu dialogu (jako úvod před bossem): rám, deska s nadpisem a rolovaný obsah
                DialogPanel(Modifier.width(centerW * 1.08f).fillMaxHeight(), horizontalPadding = 30.dp, bottomPadding = 20.dp) {
                    DialogTitle(s.settings)
                    val scroll = rememberScrollState()
                    Column(
                        Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp).scrollRail(scroll).verticalScroll(scroll),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsSlider(
                            label = s.music,
                            value = musicVol,
                            onValueChange = { v -> musicVol = v; SoundManager.setMusicVolume(v) }
                        )
                        SettingsSlider(
                            label = s.soundEffects,
                            value = sfxVol,
                            onValueChange = { v -> sfxVol = v; SoundManager.setSfxVolume(v) }
                        )
                        BronzeDivider(Modifier.fillMaxWidth(), alpha = 0.55f)
                        LanguageToggle(
                            label       = s.languageLabel,
                            currentPack = currentPack,
                            allPacks    = LanguageManager.availablePacks,
                            onSelect    = { pack -> LanguageManager.setLanguage(pack) }
                        )
                        PlayStyleToggle(
                            dragToPlay = GameSettings.dragToPlay,
                            onSelect   = { GameSettings.updateDragToPlay(it) }
                        )
                        CardBadgesToggle(
                            left     = GameSettings.cardBadgesLeft,
                            onSelect = { GameSettings.updateCardBadgesLeft(it) }
                        )
                        CardEffectsToggle(
                            on       = GameSettings.cardEffects,
                            onSelect = { GameSettings.updateCardEffects(it) }
                        )
                        if (GameSettings.cardEffects) FxQualityToggle(GameSettings.fxQuality) { GameSettings.updateFxQuality(it) }
                        HapticsToggle(GameSettings.haptics) { GameSettings.updateHaptics(it) }
                        OnOffToggle(s.costIconsLabel, s.costIconsHint, GameSettings.costIcons) { GameSettings.updateCostIcons(it) }
                        OnOffToggle(s.reduceMotionLabel, s.reduceMotionHint, GameSettings.reduceMotion) { GameSettings.updateReduceMotion(it) }
                        // Rozložení bojiště: Aréna (výchozí) / Klasické (texty zatím natvrdo česky)
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            SectionLabel("Bojiště")
                            Segmented(listOf(false to "Klasické", true to "Aréna"), GameSettings.arenaLayout) {
                                GameSettings.updateArenaLayout(it)
                            }
                        }
                    }
                }
            }

            // ── Pravý sloupec – zpět ──────────────────────────────────────────
            Box(
                modifier         = Modifier.fillMaxHeight().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier            = Modifier.offset(x = -rightColShift, y = rightColVertShift),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(H * 0.005f)
                ) {
                    Box(Modifier.graphicsLayer { alpha = 0f }) {
                        IconMenuButton(imageRes = R.drawable.button_3, label = s.shop, size = iconSize,
                        overlay = { MedallionLayer(R.drawable.menu_icon_chest_open, alpha = { 1f }) }, onClick = {})
                    }
                    Box(Modifier.graphicsLayer { alpha = 0f }) {
                        IconMenuButton(imageRes = R.drawable.button_5, label = s.settings, size = iconSize, onClick = {})
                    }
                    IconMenuButton(imageRes = R.drawable.button_6, label = s.back.removePrefix("← "), size = iconSize, onClick = { onBack() })
                }
            }
        }
    } // konec BoxWithConstraints
}

/** Herní destička (plain_button_longer) pod jednou položkou nastavení. */
/** Popisek sekce: emoji z jazykového souboru pryč (🎵 Hudba → HUDBA), zlatý Cinzel. */
@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.replace(Regex("^[^\\p{L}]+"), "").uppercase(),
        modifier = modifier,
        style    = obsLabelStyle(13.sp, BronzeText, letterSpacing = 2.sp)
    )
}

/** Přepínač z desek: vybraná je bronzová (jako hlavní tlačítko), ostatní obsidiánové. */
@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            ObsButton(
                text     = label.uppercase(),
                modifier = Modifier.weight(1f).height(34.dp),
                primary  = value == selected,
                fontSize = 12.sp,
                onClick  = { if (value != selected) onSelect(value) }
            )
        }
    }
}

@Composable
private fun LanguageToggle(
    label:       String,
    currentPack: LanguagePack?,
    allPacks:    List<LanguagePack>,
    onSelect:    (LanguagePack) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SectionLabel(label)
        Segmented(
            options  = allPacks.map { it to it.language.name },
            selected = allPacks.firstOrNull { it.language.code == currentPack?.language?.code } ?: allPacks.first(),
            onSelect = onSelect
        )
    }
}

/** Způsob hraní karet: klepnutím (výchozí) nebo tažením nad bojiště (viz [GameSettings.dragToPlay]). */
@Composable
private fun PlayStyleToggle(dragToPlay: Boolean, onSelect: (Boolean) -> Unit) {
    val s = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SectionLabel(s.playStyleLabel)
        Segmented(listOf(false to s.playStyleTap, true to s.playStyleDrag), dragToPlay, onSelect)
        Text(
            if (dragToPlay) s.playStyleDragHint else s.playStyleTapHint,
            color = ObsTextMuted, fontSize = 9.sp, lineHeight = 12.sp
        )
    }
}

/** Kvalita efektů karet (viz [GameSettings.fxQuality]). */
@Composable
private fun FxQualityToggle(value: Int, onSelect: (Int) -> Unit) {
    val s = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SectionLabel(s.fxQualityLabel)
        Segmented(listOf(FX_QUALITY_AUTO to s.fxQualityAuto, FX_QUALITY_FULL to s.fxQualityFull, FX_QUALITY_LOW to s.fxQualityLow), value, onSelect)
        Text(s.fxQualityHint, color = ObsTextMuted, fontSize = 9.sp, lineHeight = 12.sp)
    }
}

/** Efekty karet na bojišti (viz [GameSettings.cardEffects]). */
@Composable
private fun CardEffectsToggle(on: Boolean, onSelect: (Boolean) -> Unit) {
    val s = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SectionLabel(s.cardEffectsLabel)
        Segmented(listOf(true to s.cardEffectsOn, false to s.cardEffectsOff), on, onSelect)
        Text(s.cardEffectsHint, color = ObsTextMuted, fontSize = 9.sp, lineHeight = 12.sp)
    }
}

/** Vibrace při zásahu (viz [GameSettings.haptics]). */
@Composable
private fun HapticsToggle(on: Boolean, onSelect: (Boolean) -> Unit) {
    val s = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SectionLabel(s.hapticsLabel)
        Segmented(listOf(true to s.cardEffectsOn, false to s.cardEffectsOff), on) { v ->
            onSelect(v)
            if (v) Haptics.hit(10, mine = true)   // ukázka síly
        }
        if (on) {
            // Ukázka při tažení: nejvýš 4× za sekundu, ať telefon nebzučí nepřetržitě
            var lastDemo by remember { mutableLongStateOf(0L) }
            SettingsSlider(s.hapticsStrength, GameSettings.hapticsStrength, format = { "${(it * 200).roundToInt()} %" }) { v ->
                GameSettings.updateHapticsStrength(v)
                val now = android.os.SystemClock.uptimeMillis()
                if (now - lastDemo > 250) { lastDemo = now; Haptics.hit(10, mine = true) }
            }
        }
        Text(s.hapticsHint, color = ObsTextMuted, fontSize = 9.sp, lineHeight = 12.sp)
    }
}

/** Prostý přepínač zapnuto / vypnuto s vysvětlivkou. */
@Composable
private fun OnOffToggle(label: String, hint: String, on: Boolean, onSelect: (Boolean) -> Unit) {
    val s = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SectionLabel(label)
        Segmented(listOf(true to s.cardEffectsOn, false to s.cardEffectsOff), on, onSelect)
        Text(hint, color = ObsTextMuted, fontSize = 9.sp, lineHeight = 12.sp)
    }
}

/** Strana ikon stavu na kartě (viz [GameSettings.cardBadgesLeft]). */
@Composable
private fun CardBadgesToggle(left: Boolean, onSelect: (Boolean) -> Unit) {
    val s = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SectionLabel(s.cardBadgesLabel)
        Segmented(listOf(true to s.cardBadgesLeft, false to s.cardBadgesRight), left, onSelect)
        Text(s.cardBadgesHint, color = ObsTextMuted, fontSize = 9.sp, lineHeight = 12.sp)
    }
}

@Composable
private fun SettingsSlider(
    label: String,
    value: Float,
    format: (Float) -> String = { "${(it * 100).roundToInt()} %" },
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel(label)
            Text(format(value), style = obsLabelStyle(13.sp, ObsText))
        }
        GameSlider(value, onValueChange)
    }
}

/**
 * Posuvník: tmavá drážka se žhavou výplní a kovaný jezdec s drahokamem. Klepnutí i tažení kdekoli v řádku.
 */
@Composable
private fun GameSlider(value: Float, onValueChange: (Float) -> Unit) {
    val thumb    = 24.dp
    val onChange by rememberUpdatedState(onValueChange)
    val knob  = forgedBitmap(R.drawable.kov_jezdec)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(thumb)
            .pointerInput(Unit) {
                val t = thumb.toPx()
                fun at(x: Float) = ((x - t / 2f) / (size.width - t).coerceAtLeast(1f)).coerceIn(0f, 1f)
                detectTapGestures { onChange(at(it.x)) }
            }
            .pointerInput(Unit) {
                val t = thumb.toPx()
                fun at(x: Float) = ((x - t / 2f) / (size.width - t).coerceAtLeast(1f)).coerceIn(0f, 1f)
                detectHorizontalDragGestures(
                    onDragStart = { onChange(at(it.x)) }
                ) { change, _ -> change.consume(); onChange(at(change.position.x)) }
            }
    ) {
        val t   = thumb.toPx()
        val cy  = size.height / 2
        val x0  = t / 2; val x1 = size.width - t / 2
        val xv  = x0 + (x1 - x0) * value.coerceIn(0f, 1f)
        val th  = 7.dp.toPx()
        // drážka s výplní, přes ni záře a kovaný jezdec
        inset(x0 - th / 2, cy - th / 2, size.width - x1 - th / 2, size.height - cy - th / 2) {
            drawGauge(Color(0xFFC46A22), 0f, ((xv - x0 + th / 2) / size.width).coerceIn(0f, 1f))
        }
        val at = androidx.compose.ui.geometry.Offset(xv, cy)
        drawCircle(Brush.radialGradient(listOf(Color(0x66E8702A), Color.Transparent), center = at, radius = t), radius = t, center = at)
        val d = (t * 1.12f).toInt()
        drawImage(knob, dstOffset = androidx.compose.ui.unit.IntOffset((xv - d / 2f).toInt(), (cy - d / 2f).toInt()), dstSize = androidx.compose.ui.unit.IntSize(d, d))
    }
}
