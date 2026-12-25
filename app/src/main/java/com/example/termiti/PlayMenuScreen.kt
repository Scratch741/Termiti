package com.example.termiti

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


/** Výběr módu: čtyři vysoké dlaždice v kovaném rámu nad ztlumenou scénou menu, nadpis na kované desce, vlevo nahoře Zpět. */
@Composable
fun PlayMenuScreen(
    onOwnDeck:     () -> Unit,
    onSuperRandom: () -> Unit,
    onRoguelike:   () -> Unit,
    onCampaign:    () -> Unit,
    onBack:        () -> Unit
) {
    val s = LocalStrings.current
    // Pravidla módu (název → text), otevřená otazníkem v rohu dlaždice (Constructed a Super náhodný je mají na své stránce)
    var rules by remember { mutableStateOf<Pair<String, String>?>(null) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val W = maxWidth
        val H = maxHeight

        MenuBackground()
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))

        DialogTitle(s.chooseMode, Modifier.align(Alignment.TopCenter).padding(top = H * 0.03f))
        MenuBack(H, onBack = onBack)

        val gap   = H * 0.03f
        val tileW = minOf(H * 0.476f, (W - 48.dp - gap * 3) / 4)
        val tileH = minOf(tileW * 1.556f, H * 0.74f)
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 52.dp + H * 0.03f).height(H * 0.97f - 52.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment     = Alignment.CenterVertically
        ) {
            ModeTile(s.campaign, s.modeCampaignHint, R.drawable.castle_background_gehenna, tileW, tileH, { rules = s.campaign to s.rulesCampaign }, onCampaign)
            ModeTile(s.ownDeck, s.modeConstructedHint, R.drawable.art_rada_hradby, tileW, tileH, null, onOwnDeck)
            ModeTile(s.modeSuperRandom, s.modeSuperRandomHint, R.drawable.art_nestabilni_vir, tileW, tileH, null, onSuperRandom)
            ModeTile("ROGUELIKE", s.modeRoguelikeHint, R.drawable.art_nahla_smrt, tileW, tileH, { rules = "ROGUELIKE" to s.rulesRoguelike }, onRoguelike)
        }

        rules?.let { (mode, text) -> RulesOverlay(s.rulesTitle.format(mode), text, s.close) { rules = null } }
    }
}

/** Vysoká dlaždice v kovaném rámu (módy, lokace kampaně); stisk ji lehce zmáčkne. [onClick] = null: nejde vybrat. */
@Composable
internal fun SceneTile(w: Dp, h: Dp, modifier: Modifier = Modifier, light: Color? = null, onClick: (() -> Unit)?, content: @Composable BoxScope.() -> Unit) {
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val k by animateFloatAsState(if (pressed) 0.97f else 1f, tween(90), label = "tile")
    Box(
        modifier
            .size(w, h)
            .graphicsLayer { scaleX = k; scaleY = k }
            .forgedClaws(light)
            .padding(CLAWS_INSET)
            .background(Color(0xFF100D0B))
            .clickable(press, indication = null, enabled = onClick != null) { SoundManager.playMenuTap(); onClick?.invoke() },
        content = content
    )
}

/** Dlaždice módu: obraz přes celou plochu, dole do tmy s názvem, linkou a krátkým popisem.
 *  [onHelp] = otazník s pravidly u módů, které nemají vlastní stránku ([ModePage]). */
@Composable
private fun ModeTile(title: String, hint: String, @DrawableRes art: Int, w: Dp, h: Dp, onHelp: (() -> Unit)?, onClick: () -> Unit) {
    SceneTile(w, h, onClick = onClick) {
        // Obrazy jsou čtvercové nebo široké a dlaždice vysoká: stačí dekódovat na její výšku
        LivingArt(art, Modifier.fillMaxSize(), decode = h)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.15f), 0.45f to Color.Transparent, 0.68f to Color(0xD90A0706), 1f to Color(0xF50A0706)
        )))
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(h * 0.33f).padding(horizontal = w * 0.08f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(h * 0.012f)
        ) {
            Text(
                title, Modifier.shrinkToWidth(), maxLines = 1, softWrap = false,
                style = TextStyle(
                    fontFamily = CinzelBold, fontWeight = FontWeight.Bold,
                    // nejdelší název (13 znaků) se ještě vejde na šířku dlaždice
                    fontSize = (w.value * 0.084f).sp, brush = Brush.verticalGradient(TitleGold)
                )
            )
            BronzeDivider(Modifier.fillMaxWidth(0.85f))
            Text(
                hint, color = TextPrimary.copy(alpha = 0.92f), textAlign = TextAlign.Center,
                fontSize = (w.value * 0.068f).sp, lineHeight = (w.value * 0.088f).sp
            )
        }
        if (onHelp != null) Box(Modifier.align(Alignment.TopEnd).padding(w * 0.055f).size(w * 0.13f), contentAlignment = Alignment.Center) {
            MenuHelpBadge(w * 0.12f, onHelp)
        }
    }
}

/** Překryv s pravidly režimu – zavře se tlačítkem i klepnutím mimo. */
@Composable
internal fun RulesOverlay(title: String, text: String, closeLabel: String, onDismiss: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.fillMaxHeight(0.92f).widthIn(max = 460.dp).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
        ) {
            CampaignTitle(title, fontSize = 22.sp)
            Text(
                text,
                color = TextPrimary, fontSize = 12.sp, lineHeight = 17.sp,
                modifier = Modifier.weight(1f, fill = false).run { val st = rememberScrollState(); scrollRail(st).verticalScroll(st) }
            )
            ObsButton(
                text     = closeLabel,
                modifier = Modifier.width(120.dp).height(34.dp),
                fontSize = 11.sp,
                paddingH = 6.dp,
                onClick  = onDismiss
            )
        }
    }
}
