package com.example.termiti

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt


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

        val centerW = minOf(W * 0.46f, H * 1.0f)

        Box(
            Modifier.fillMaxSize().padding(vertical = H * 0.02f),
            contentAlignment = Alignment.Center
        ) {
            // ── Střed – nastavení ─────────────────────────────────────────────
            Box(
                modifier         = Modifier.fillMaxHeight().width(centerW),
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
                        if (CloudSave.enabled) CloudRow()
                        LanguageToggle(
                            label       = s.languageLabel,
                            currentPack = currentPack,
                            allPacks    = LanguageManager.availablePacks,
                            onSelect    = { pack -> LanguageManager.setLanguage(pack) }
                        )
                        CardEffectsToggle(
                            on       = GameSettings.cardEffects,
                            onSelect = { GameSettings.updateCardEffects(it) }
                        )
                        if (GameSettings.cardEffects) FxQualityToggle(GameSettings.fxQuality) { GameSettings.updateFxQuality(it) }
                        HapticsToggle(GameSettings.haptics) { GameSettings.updateHaptics(it) }
                        OnOffToggle(s.matchChatLabel, s.matchChatHint, GameSettings.matchChat) { GameSettings.updateMatchChat(it) }
                        OnOffToggle(s.matureLabel, s.matureHint, GameSettings.matureFilter) { GameSettings.updateMatureFilter(it) }
                        OnOffToggle(s.costIconsLabel, s.costIconsHint, GameSettings.costIcons) { GameSettings.updateCostIcons(it) }
                        OnOffToggle(s.reduceMotionLabel, s.reduceMotionHint, GameSettings.reduceMotion) { GameSettings.updateReduceMotion(it) }
                    }
                }
            }

        }
        MenuBack(H, onBack = onBack)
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

/** Záloha do účtu Google: stav a jedno tlačítko (přihlásit / zálohovat hned). */
@Composable
private fun CloudRow() {
    val s = LocalStrings.current
    val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity ?: return
    val signedOut = CloudSave.status == CloudSave.Status.SIGNED_OUT
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        SectionLabel(s.cloudTitle)
        ObsButton(
            text     = (if (signedOut) s.cloudSignIn else s.cloudSaveNow).uppercase(),
            modifier = Modifier.fillMaxWidth().height(34.dp),
            enabled  = CloudSave.status != CloudSave.Status.WORKING,
            fontSize = 12.sp,
            onClick  = { if (signedOut) CloudSave.signIn(activity) else CloudSave.sync(activity) }
        )
        val info = if (CloudSave.choice != null) s.cloudWaiting else when (CloudSave.status) {
            CloudSave.Status.SIGNED_OUT   -> s.cloudSignedOut
            CloudSave.Status.WORKING      -> s.cloudWorking
            CloudSave.Status.SAVED        -> s.cloudSaved.format(CloudSave.playerName.orEmpty())
            CloudSave.Status.OFFLINE      -> s.cloudOffline
            CloudSave.Status.NEEDS_UPDATE -> s.cloudNeedsUpdate
            CloudSave.Status.ERROR        -> s.cloudError
        }
        Text(info, color = ObsTextMuted, fontSize = 9.sp, lineHeight = 12.sp)
    }
}

/** Výběr mezi postupem v telefonu a zálohou v účtu Google: každý postup má své okno a pod ním své tlačítko. */
@Composable
internal fun CloudChoiceOverlay(choice: CloudChoice, onCloud: () -> Unit, onPhone: () -> Unit) {
    val s = LocalStrings.current
    val phone = choice.phone
    val date = remember(choice) {
        java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(choice.cloud.savedAt))
    }
    // Ťuknutí vedle nic nerozhodne, jen neprojde do menu pod oknem
    Box(
        Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(alpha = 0.82f)) }.pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        DialogPanel(horizontalPadding = 30.dp, bottomPadding = 24.dp, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DialogTitle(if (phone == null) s.cloudFoundTitle else s.cloudChoiceTitle)
            Text(
                if (phone == null) s.cloudFoundMsg else s.cloudChoiceMsg,
                color = ObsText, fontSize = 12.sp, lineHeight = 16.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.widthIn(max = if (phone == null) 340.dp else 560.dp)
            )
            val button = Modifier.fillMaxWidth().height(36.dp)
            if (phone == null) {
                SavePanel(s.cloudBackupLabel, date, choice.cloud, Modifier.width(340.dp))
                Row(Modifier.width(340.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ObsButton(s.cloudStartNew, Modifier.weight(1f).height(36.dp), fontSize = 12.sp, onClick = onPhone)
                    ObsButton(s.cloudUse, Modifier.weight(1f).height(36.dp), primary = true, fontSize = 12.sp, onClick = onCloud)
                }
            } else Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Column(Modifier.width(290.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SavePanel(s.cloudPhoneLabel, s.cloudNow, phone)
                    ObsButton(s.cloudKeepPhone, button, fontSize = 12.sp, onClick = onPhone)
                }
                Column(Modifier.width(290.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SavePanel(s.cloudBackupLabel, date, choice.cloud)
                    ObsButton(s.cloudUse, button, fontSize = 12.sp, onClick = onCloud)
                }
            }
        }
    }
}

/** Jeden postup: odkud je a z kdy, portrét, jméno, úroveň a co v něm hráč má. */
@Composable
private fun SavePanel(label: String, time: String, save: SaveSummary, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    Column(modifier.fillMaxWidth().forgedPanel().padding(horizontal = 16.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label.uppercase(), style = obsLabelStyle(12.sp, BronzeText, letterSpacing = 2.sp), maxLines = 1)
            Text(time, color = ObsTextMuted, fontSize = 10.sp, maxLines = 1)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AvatarPlate(save.avatar, 66.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CampaignTitle(save.name, fontSize = 18.sp, modifier = Modifier.shrinkToWidth())
                Text(s.profileLevel.format(save.level).uppercase(), style = obsLabelStyle(11.sp, BronzeText, letterSpacing = 1.sp), maxLines = 1)
                Box(Modifier.fillMaxWidth().height(8.dp).forgedGauge(Bronze) { save.xpShare })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatTile(R.drawable.goldcoin_icon, "${save.gold}", s.cloudGold, Modifier.weight(1f))
            StatTile(R.drawable.card_icon, "${save.cards}", s.cloudCards, Modifier.weight(1f))
            StatTile(R.drawable.trophy_icon, "${save.defeated}", s.cloudWins, Modifier.weight(1f))
        }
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
