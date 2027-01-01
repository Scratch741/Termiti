package com.example.termiti

import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.*
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ShGold  = Color(0xFFD4A843)

private fun shRarityColor(r: Rarity) = when (r) {
    Rarity.COMMON    -> Color(0xFF9E9E9E)
    Rarity.RARE      -> Color(0xFF4A90D9)
    Rarity.EPIC      -> Color(0xFF9B59B6)
    Rarity.LEGENDARY -> Color(0xFFD4A843)
}

// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ShopScreen(allCards: List<Card>, onBack: () -> Unit) {
    var profile by remember { mutableStateOf(PlayerProfileManager.profile) }
    /** Běží otevírání balíčků (PackOpeningOverlay). */
    var opening by remember { mutableStateOf(false) }
    /** Nákup čekající na potvrzení: počet balíčků a jestli se má po koupi rovnou otevírat. */
    var pendingBuy by remember { mutableStateOf<Pair<Int, Boolean>?>(null) }
    val s = LocalStrings.current

    val cost      = CardCollectionManager.PACK_COST_GOLD
    val gold      = profile?.gold ?: 0
    val packs     = profile?.unopenedPacks ?: 0

    /** Koupí [n] balíčků do zásoby; obsah se losuje až při otevření. */
    fun buy(n: Int): Boolean {
        if (!CardCollectionManager.buyPacks(n)) return false
        SoundManager.playPackBuy()
        profile = PlayerProfileManager.profile
        return true
    }

    // Systémové Zpět: zavře dotaz na nákup / otevírání, jinak zpět do menu (dřív zavřelo celou hru)
    androidx.activity.compose.BackHandler {
        when {
            pendingBuy != null -> pendingBuy = null
            opening            -> { opening = false; profile = PlayerProfileManager.profile }
            else               -> onBack()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val H = maxHeight

        // ── Pozadí – stejné jako main menu ───────────────────────────────────
        MenuBackground()

        // Rám i rozměry jako u Přátel (1/720 výšky obrazovky): vlevo zásoba a otevírání, vpravo nabídka a šance
        val u = H / 720f
        Column(
            Modifier.align(Alignment.CenterEnd).padding(end = u * 62, top = u * 34, bottom = u * 14).width(u * 1236).fillMaxHeight()
                .dialogFrame().padding(start = u * 80, end = u * 80, top = DialogTitleTop, bottom = u * 62),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DialogTitle(s.shopTitle)
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(u * 36)) {
                // ── Zásoba ────────────────────────────────────────────────────
                Column(Modifier.weight(400f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ShopHead(s.shopMine, u)
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        PackShelf(packs, size = u * 236, onOpen = { SoundManager.playMenuTap(); opening = true })
                    }
                    ObsButton(
                        if (packs > 0) s.shopOpen else s.shopNoPacks, Modifier.fillMaxWidth().height(u * 72),
                        primary = packs > 0, enabled = packs > 0, fontSize = (u.value * (if (packs > 0) 30f else 20f)).sp
                    ) { opening = true }
                    val untilPity = CardCollectionManager.PITY_PACKS - (profile?.packsSinceLegendary ?: 0)
                    ShopText(
                        if (untilPity <= 1) s.shopPityNext else s.shopPity.format(untilPity).replaceFirstChar { it.uppercase() },
                        u, 17f, if (untilPity <= 1) BronzeLight else BronzeText, Modifier.padding(top = u * 10).shrinkToWidth()
                    )
                }
                // ── Nabídka ───────────────────────────────────────────────────
                Column(Modifier.weight(640f).fillMaxHeight()) {
                    ShopHead(s.shopPacks, u) {
                        profile?.let {
                            ShopMoney(R.drawable.goldcoin_icon, it.gold, Gold, u)
                            ShopMoney(R.drawable.diamond_icon, it.gems, LookGems, u)
                            ShopMoney(R.drawable.dust_icon, it.dust, Color(0xFFB39DDB), u)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(u * 9, Alignment.CenterVertically)) {
                        listOf(1, 5, 10).forEach { n ->
                            // S prázdnou zásobou se jeden koupený balíček rovnou otevře
                            PackOffer(n, n * cost, u, enabled = gold >= n * cost) { pendingBuy = n to (n == 1 && packs == 0) }
                        }
                    }
                    ShopHead(s.shopChances, u)
                    Row(Modifier.fillMaxWidth().height(u * 70).forgedField(), verticalAlignment = Alignment.CenterVertically) {
                        Rarity.entries.forEach { r ->
                            val c = shRarityColor(r).lighten()
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(u * 3)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u * 7)) {
                                    RarityGem(r, u * 20)
                                    ShopText("${r.packWeight} %", u, 23f, c)
                                }
                                ShopText(r.displayLabel, u, 16f, c)
                            }
                        }
                    }
                    ShopText(s.shopPackInfo, u, 17f, ObsText, Modifier.padding(top = u * 10).align(Alignment.CenterHorizontally).shrinkToWidth())
                }
            }
        }
        MenuBack(H, onBack = onBack)

        // ── Potvrzení nákupu ──────────────────────────────────────────────────
        pendingBuy?.let { (n, openAfter) ->
            BuyConfirmOverlay(
                count     = n,
                price     = n * cost,
                goldAfter = gold - n * cost,
                onCancel  = { pendingBuy = null },
                onConfirm = {
                    pendingBuy = null
                    if (buy(n) && openAfter) opening = true
                }
            )
        }

        // ── Otevírání balíčků (PackOpening.kt) ────────────────────────────────
        if (opening) {
            PackOpeningOverlay(
                allCards         = allCards,
                onProfileChanged = { profile = PlayerProfileManager.profile },
                onClose          = { opening = false; profile = PlayerProfileManager.profile }
            )
        }
    }
}

// ── Díly tabulky ──────────────────────────────────────────────────────────────

@Composable
private fun ShopText(text: String, u: Dp, size: Float, color: Color, modifier: Modifier = Modifier) = Text(
    text, modifier = modifier, maxLines = 1, softWrap = false,
    style = obsLabelStyle((u.value * size).sp, color, 0.2.sp).copy(shadow = TextShadowDark)
)

/** Nadpis části s linkou, vpravo volitelně peněženka. */
@Composable
private fun ShopHead(text: String, u: Dp, right: @Composable RowScope.() -> Unit = {}) = Row(
    Modifier.fillMaxWidth().padding(bottom = u * 10)
        .drawBehind { drawLine(Bronze.copy(alpha = 0.5f), Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }.padding(bottom = u * 5),
    horizontalArrangement = Arrangement.spacedBy(u * 20), verticalAlignment = Alignment.CenterVertically
) {
    ShopText(text.uppercase(), u, 21f, BronzeText, Modifier.weight(1f))
    right()
}

@Composable
private fun ShopMoney(icon: Int, value: Int, color: Color, u: Dp, size: Float = 23f) = Row(
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u * 7)
) {
    Image(painterResource(icon), contentDescription = null, modifier = Modifier.size(u * (size * 1.1f)))
    ShopText("$value", u, size, color)
}

/** Řádek nabídky: balíček, počet, cena a tlačítko. */
@Composable
private fun PackOffer(count: Int, price: Int, u: Dp, enabled: Boolean, onBuy: () -> Unit) {
    val s = LocalStrings.current
    Row(
        Modifier.fillMaxWidth().height(u * 78).forgedField().padding(start = u * 14, end = u * 12),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(u * 14)
    ) {
        PackVisual(Modifier.size(u * 62))
        ShopText(pluralText(s.shopPackCount, count), u, 25f, ObsText, Modifier.weight(1f))
        Box(Modifier.width(u * 110)) { ShopMoney(R.drawable.goldcoin_icon, price, if (enabled) Gold else ObsTextMuted, u, 26f) }
        ObsButton(s.shopBuy, Modifier.width(u * 160).height(u * 54), primary = true, enabled = enabled, fontSize = (u.value * 21f).sp, paddingH = 4.dp, onClick = onBuy)
    }
}

// ── Potvrzení nákupu ──────────────────────────────────────────────────────────

/** Dotaz před utracením zlata: kolik balíčků, za kolik a kolik zlata zbyde. */
@Composable
private fun BuyConfirmOverlay(count: Int, price: Int, goldAfter: Int, onCancel: () -> Unit, onConfirm: () -> Unit) {
    val s = LocalStrings.current
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CampaignTitle(s.shopBuyConfirmTitle, fontSize = 24.sp)
            BronzeDivider(Modifier.width(260.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(s.shopBuyConfirmCount.format(count).uppercase(), style = obsLabelStyle(13.sp, ObsText, letterSpacing = 1.sp))
                Image(painterResource(R.drawable.goldcoin_icon), contentDescription = null, modifier = Modifier.size(16.dp))
                Text("$price", style = obsLabelStyle(14.sp, BronzeText))
            }
            Text(s.shopBuyConfirmLeft.format(goldAfter), color = ObsTextMuted, fontSize = 11.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ObsButton(text = s.cancel.uppercase(), modifier = Modifier.width(130.dp).height(38.dp), fontSize = 12.sp, onClick = onCancel)
                ObsButton(text = s.shopBuy.uppercase(), modifier = Modifier.width(130.dp).height(38.dp), primary = true, fontSize = 13.sp, onClick = onConfirm)
            }
        }
    }
}

// ── Police s neotevřenými balíčky ─────────────────────────────────────────────

/**
 * Zásoba balíčků: až tři balíčky ve vějíři a počet. Po nákupu poskočí; klepnutím se jde
 * otevírat. Prázdná police ukazuje jen stín balíčku.
 */
@Composable
private fun PackShelf(packs: Int, size: Dp, onOpen: () -> Unit) {
    val s = LocalStrings.current
    val bump = remember { Animatable(1f) }
    var last by remember { mutableIntStateOf(packs) }
    LaunchedEffect(packs) {
        if (packs > last) {
            bump.snapTo(1.22f)
            bump.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
        }
        last = packs
    }
    val inf = rememberInfiniteTransition(label = "shelf")
    val breathe by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe"
    )

    Box(
        Modifier
            .size(width = size * 1.25f, height = size * 1.15f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = packs > 0,
                onClick = onOpen
            ),
        contentAlignment = Alignment.Center
    ) {
        if (packs > 0) {
            Canvas(Modifier.requiredSize(size * 1.5f)) {
                val a = 0.30f + 0.18f * breathe
                drawCircle(
                    Brush.radialGradient(
                        0f to Color(0xFFB064E0).copy(alpha = 0.6f * a), 0.55f to ShGold.copy(alpha = 0.25f * a), 1f to Color.Transparent,
                        radius = this.size.minDimension / 2f
                    )
                )
            }
        }
        // Krajní balíčky první, prostřední navrch
        val shown = packs.coerceIn(1, 3)
        val mid   = (shown - 1) / 2f
        (0 until shown).sortedByDescending { kotlin.math.abs(it - mid) }.forEach { k ->
            val d = k - mid
            PackVisual(
                Modifier.size(size).graphicsLayer {
                    translationX = d * size.toPx() * 0.26f
                    translationY = kotlin.math.abs(d) * size.toPx() * 0.04f - (if (packs > 0) 3.dp.toPx() * breathe else 0f)
                    rotationZ    = d * 9f
                    val sc = bump.value * (1f - 0.08f * kotlin.math.abs(d))
                    scaleX = sc; scaleY = sc
                    alpha  = 1f
                }
            )
        }
        // Počet v zásobě vždy (i „× 0“) – balíček sám je vždy plně vidět
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = size * 0.02f, bottom = size * 0.02f)
                .graphicsLayer { scaleX = bump.value; scaleY = bump.value }
                .size(width = 52.dp, height = 26.dp)
                .forgedPlate(),
            contentAlignment = Alignment.Center
        ) {
            Text("× $packs", style = obsLabelStyle(14.sp, if (packs > 0) BronzeText else ObsTextMuted))
        }
    }
}

/** Tmavý stín textu přímo na pozadí (bez desky). */
private val TextShadowDark = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f)

/** Světlejší odstín barvy vzácnosti (procenta na tmavém pozadí). */
private fun Color.lighten(k: Float = 0.25f) = Color(red + (1f - red) * k, green + (1f - green) * k, blue + (1f - blue) * k, alpha)

// ── Kované tlačítko ───────────────────────────────────────────────────────────

/**
 * Tlačítko obchodu: totéž kované [ObsButton] jako jinde. [iron] = vedlejší, jinak rozžhavená
 * hlavní akce; [coin] = mince před textem.
 */
@Composable
internal fun ForgedButton(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    iron: Boolean = false,
    coin: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) = ObsButton(
    text     = text,
    modifier = modifier,
    primary  = !iron,
    enabled  = enabled,
    iconRes  = if (coin) R.drawable.goldcoin_icon else null,
    fontSize = fontSize,
    onClick  = onClick
)
