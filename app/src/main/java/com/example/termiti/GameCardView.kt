package com.example.termiti


import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.em
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.ImageBitmap
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Parsuje popis karty – text uzavřený v **…** se zobrazí tučně a velkými písmeny.
 * Příklad: "za každou **STAVBU** +3" → "STAVBU" bude bold.
 */
/**
 * Vykreslí popis karty s podporou:
 *  • **tučného** textu (mezi dvojicí `**`)
 *  • ručního zalomení řádku symbolem `|` (nebo literálem `\n`) → nový řádek
 * Příklad: "Zaútočí za 5.|**Toto kolo:** +2 útok." se zalomí za první větou.
 */
fun parseCardDesc(text: String, boldColor: Color = Color.Unspecified): AnnotatedString = buildAnnotatedString {
    // Zalomení řádku: '|' i literál "\n" převedeme na skutečný nový řádek
    val normalized = glueNumbers(text.replace("\\n", "\n").replace('|', '\n'))
    val parts = normalized.split("**")
    parts.forEachIndexed { i, part ->
        if (i % 2 == 0) append(part)
        else {
            // boldColor = Unspecified → tučný text dědí barvu okolí (karty);
            // overlaye (Rozhodnutí/mulligan) předávají zvýrazňovací barvu
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor))
            append(part)
            pop()
        }
    }
}

/**
 * Typografie popisu: číslovka ani jednopísmenná předložka nesmí zůstat na konci řádku.
 * Běžné mezery nahradí pevnými (U+00A0): „1 kartu" → číslo se slovem, „za 6" / „útok +3" → slovo s číslem,
 * „v boji", „a hrad" → předložka/spojka se slovem. Ruční zalomení řádku zůstává.
 */
private val GLUE_NUM_AFTER = Regex("""(?<=\d) +(?=[\p{L}(*\[])""")
private val GLUE_NUM_BEFORE = Regex("""(?<=[\p{L}*]) +(?=[+−\-]?\d)""")
private val GLUE_SHORT = Regex("""(?<![\p{L}\d])([vVsSzZkKoOuUaAiI]) +""")
internal fun glueNumbers(text: String): String = text
    .replace(GLUE_NUM_AFTER, " ")
    .replace(GLUE_NUM_BEFORE, " ")
    .replace(GLUE_SHORT) { it.groupValues[1] + " " }

internal fun effectIcon(card: Card) = when (card.effects.firstOrNull()) {
    is CardEffect.AttackPlayer      -> "⚔️"
    is CardEffect.AttackCastle      -> "🎯"
    is CardEffect.AttackWall        -> "💣"
    is CardEffect.BuildCastle       -> "🏰"
    is CardEffect.ConvertWallToCastle -> "🔄"
    is CardEffect.BuildWall         -> "🧱"
    is CardEffect.AddResource       -> "💰"
    is CardEffect.AddMine           -> "⛏️"
    is CardEffect.StealResource     -> "🗡️"
    is CardEffect.DrainResource     -> "☠️"
    is CardEffect.ConditionalEffect -> "🔮"
    is CardEffect.DestroyMine       -> "💥"
    is CardEffect.StealCard         -> "🃏"
    is CardEffect.BurnCard          -> "🔥"
    is CardEffect.AddCardsToDeck    -> "📦"
    is CardEffect.AddToOpponentDeck -> "💣"
    is CardEffect.TrapOnDraw        -> "💥"
    is CardEffect.DrawCard          -> "🎴"
    is CardEffect.StealCastle       -> "🧛"
    is CardEffect.AddResourceDelayed  -> "⏳"
    is CardEffect.XScaledAttackPlayer -> "⚔️"
    is CardEffect.XScaledAttackCastle -> "🎯"
    is CardEffect.XScaledBuildCastle  -> "🏰"
    is CardEffect.XScaledDualResource -> "💰"
    is CardEffect.SwapHands           -> "🔄"
    is CardEffect.RandomizeHands      -> "🎲"
    is CardEffect.GiveRandomCard      -> "🎴"
    is CardEffect.ModifyHandCost      -> "🏷️"
    is CardEffect.DrawPerCardPlayed        -> "🎴"
    is CardEffect.GainResourcePerCardPlayed -> "⚡"
    is CardEffect.GainCastlePerCardPlayed   -> "🏯"
    is CardEffect.ShapeShift                -> "🎭"
    is CardEffect.ConvertMine               -> "🔀"
    is CardEffect.DecisionBurnOpponent      -> "🔥"
    is CardEffect.DecisionChooseType        -> "🎯"
    is CardEffect.DecisionFromDiscard       -> "♻️"
    is CardEffect.DecisionFromDeck          -> "🔍"
    is CardEffect.DecisionDrawFromDeck      -> "📥"
    is CardEffect.DecisionMine              -> "⛏️"
    is CardEffect.DrawBoth                  -> "🎴"
    is CardEffect.CloneNextPlayed           -> "🔁"
    is CardEffect.SmartJoker                -> "🃏"
    is CardEffect.Breakthrough              -> "⚡"
    is CardEffect.MomentumAttack            -> "⚡"
    is CardEffect.PeekAndStealHand          -> "🕵️"
    is CardEffect.DecisionChooseResource    -> "⚗️"
    is CardEffect.DecisionConvertResource   -> "⚗️"
    is CardEffect.WallStrike                -> "⚔️"
    is CardEffect.AttackPerDiscard          -> "⚔️"
    is CardEffect.Ward                      -> "🛡️"
    is CardEffect.AddAura                   -> "⏳"
    is CardEffect.ExtendAuras, is CardEffect.RandomAura -> "⏳"
    is CardEffect.RandomCurse               -> "⏳"
    is CardEffect.RandomCurseCards          -> "🃏"
    is CardEffect.DecisionCastAura          -> "⏳"
    is CardEffect.DecisionStealAura         -> "⏳"
    is CardEffect.DrawAuraCard, is CardEffect.RandomAuraCard -> "🎴"
    is CardEffect.AddCardsToHand            -> "💀"
    is CardEffect.BoostCardAttack           -> "💀"
    is CardEffect.DecisionDispelAura        -> "✨"
    is CardEffect.DecisionChooseEffect      -> "⚖️"
    is CardEffect.DecisionDiscardCopies     -> "♻️"
    is CardEffect.DispelRandomAura          -> "✨"
    is CardEffect.CleanseCurses             -> "✨"
    is CardEffect.ResourcePerWall           -> "💰"
    is CardEffect.Mirror                    -> "🪞"
    is CardEffect.Clone                     -> "🧬"
    is CardEffect.NextCardIsCombo           -> "⚡"
    is CardEffect.DiscountRandomCard        -> "🏷️"
    null                              -> "❓"
}

/** Zobrazí ikonu efektu karty — PNG pro efekty s ikonou, emoji pro ostatní. */
@Composable
internal fun EffectIconView(card: Card, size: androidx.compose.ui.unit.Dp, fontSizeSp: Float) {
    val iconRes: Int? = when (card.effects.firstOrNull()) {
        is CardEffect.AttackPlayer, is CardEffect.XScaledAttackPlayer, is CardEffect.MomentumAttack -> R.drawable.utok_icon
        is CardEffect.BuildCastle, is CardEffect.XScaledBuildCastle, is CardEffect.ConvertWallToCastle -> R.drawable.castle_icon
        is CardEffect.BuildWall                                                                      -> R.drawable.stavba_icon
        is CardEffect.AttackWall, is CardEffect.AttackCastle, is CardEffect.XScaledAttackCastle,
        is CardEffect.DestroyMine, is CardEffect.TrapOnDraw, is CardEffect.AddToOpponentDeck        -> R.drawable.explode_icon
        else -> null
    }
    if (iconRes != null) {
        Image(painterResource(iconRes), contentDescription = null, modifier = Modifier.size(size))
    } else {
        Text(effectIcon(card), fontSize = fontSizeSp.sp)
    }
}

/** Mapuje ID skinu rubu karty na drawable resource. */
fun cardBackSkinDrawable(skinId: String): Int = when (skinId) {
    "card_back_frame_2" -> R.drawable.card_back_frame_2
    "card_back_frame_3" -> R.drawable.card_back_frame_3
    "card_back_frame_4"  -> R.drawable.card_back_frame_4
    "card_back_frame_5"  -> R.drawable.card_back_frame_5
    "card_back_frame_6"  -> R.drawable.card_back_frame_6
    "card_back_frame_7"  -> R.drawable.card_back_frame_7
    "card_back_frame_8"  -> R.drawable.card_back_frame_8
    "card_back_goblin"   -> R.drawable.card_back_goblin
    "card_back_baziny"   -> R.drawable.card_back_baziny
    "card_back_trpaslik" -> R.drawable.card_back_trpaslik
    "card_back_citadela" -> R.drawable.card_back_citadela
    "card_back_drak"     -> R.drawable.card_back_drak
    "card_back_gehenna"  -> R.drawable.card_back_gehenna
    "card_back_mag"      -> R.drawable.card_back_mag
    "card_back_kosti"    -> R.drawable.card_back_kosti
    "card_back_havran"   -> R.drawable.card_back_havran
    "card_back_ruze"     -> R.drawable.card_back_ruze
    "card_back_kraken"   -> R.drawable.card_back_kraken
    "card_back_slunce"   -> R.drawable.card_back_slunce
    "card_back_hodiny"   -> R.drawable.card_back_hodiny
    "card_back_fenix"    -> R.drawable.card_back_fenix
    "card_back_sever"    -> R.drawable.card_back_sever
    "card_back_had"      -> R.drawable.card_back_had
    "card_back_vlk" -> R.drawable.card_back_vlk
    "card_back_mesic" -> R.drawable.card_back_mesic
    "card_back_draci_oko" -> R.drawable.card_back_draci_oko
    "card_back_krystal" -> R.drawable.card_back_krystal
    "card_back_strom" -> R.drawable.card_back_strom
    "card_back_maska" -> R.drawable.card_back_maska
    else                -> R.drawable.card_back_frame
}

/** Vrátí res-ID skinu rubu z profilu přihlášeného hráče. */
fun playerCardBackResId(): Int =
    cardBackSkinDrawable(PlayerProfileManager.profile?.cardBackSkin ?: "card_back_frame")

@Composable
fun CardBack(
    modifier:  Modifier = Modifier,
    skinResId: Int      = R.drawable.card_back_frame   // výchozí = základní rub (AI / neznámý hráč)
) {
    // Dřív FillBounds do 22×32 dp: rub (poměr 0,615) byl o 12 % roztažený do šířky
    CardBackMini(skinResId, modifier.size(width = 22.dp, height = 32.dp))
}

/**
 * Miniatura rubu karty pro malé velikosti (počítadlo balíčku, ruka soupeře).
 *
 * Celý rub zmenšený na ~16 dp šířky je jen barevná šmouha – detailní rám zabere většinu
 * plochy a motiv není poznat. Miniatura proto ukazuje VÝŘEZ středu rubu (62 % šířky,
 * tedy středový medailon) ve tvaru karty: výřez má vždy stejný poměr stran jako cílová
 * plocha, takže se nic neroztahuje, a kolem je vlastní tenký bronzový rámeček se
 * zaoblenými rohy. Funguje pro každý rub bez dalších obrázků.
 */
@Composable
fun CardBackMini(@DrawableRes resId: Int, modifier: Modifier = Modifier) {
    // Rub s vlastní miniaturou se kreslí celý (je už připravený výřez); ostatní výřezem středu
    val mini  = cardBackMiniOverride(resId)
    val bmp   = ImageBitmap.imageResource(mini ?: resId)
    val crop  = if (mini != null) 1f else 0.62f
    val shape = RoundedCornerShape(3.dp)
    Canvas(modifier.clip(shape).border(1.dp, Color(0xFF8A6A3A), shape)) {
        val aspect = size.width / size.height
        var srcW = bmp.width * crop
        var srcH = srcW / aspect
        if (srcH > bmp.height) { srcH = bmp.height.toFloat(); srcW = srcH * aspect }
        drawImage(
            image         = bmp,
            srcOffset     = IntOffset(((bmp.width - srcW) / 2f).roundToInt(), ((bmp.height - srcH) / 2f).roundToInt()),
            srcSize       = IntSize(srcW.roundToInt(), srcH.roundToInt()),
            dstSize       = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.High
        )
    }
}

/**
 * Ruby, kterým výřez středu nesedí, mají vlastní miniaturu (poměr 2 : 3, 120×180 px).
 * Citadela: tmavý gotický kámen kolem úzkého krystalu se v malé velikosti slil do šedé
 * šmouhy – miniatura je těsný výřez krystalu se ztmaveným kamenem a zesílenou fialovou.
 */
private fun cardBackMiniOverride(@DrawableRes resId: Int): Int? = when (resId) {
    R.drawable.card_back_citadela -> R.drawable.card_back_citadela_mini
    else                          -> null
}

/** Vrátí název drawable rámu podle typu zdroje karty. */
private fun cardFrameName(costType: ResourceType) = when (costType) {
    ResourceType.MAGIC  -> "card_frame_magic"
    ResourceType.ATTACK -> "card_frame_attack"
    ResourceType.CHAOS  -> "card_frame_chaos"
    ResourceType.STONES -> "card_frame_stones"
}

/**
 * Ikona suroviny vpravo od ceny (Nastavení → [GameSettings.costIcons]), ať se typ karty pozná i bez barvy rámu.
 * Míry platí pro kartu 100 × 140 dp, [k] = kolikrát je karta větší. Kámen má světlé kolečko, na tmavém by splynul.
 */
@Composable
internal fun BoxScope.CostTypeIcon(type: ResourceType, k: Float = 1f, x: Float = 18.5f, y: Float = 4f, size: Float = 13f) {
    if (!GameSettings.costIcons) return
    Box(
        Modifier.align(Alignment.TopStart).offset(x = (x * k).dp, y = (y * k).dp).size((size * k).dp)
            .background(if (type == ResourceType.STONES) Color(0xFFD9CDB4) else Color(0xFF0C090E), CircleShape)
            .border((0.6f * k).coerceAtLeast(0.5f).dp, Color(0xFF967846), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(painterResource(resourceIconRes(type)), contentDescription = null, modifier = Modifier.size((size * k * 0.77f).dp))
    }
}

/** Miniatura líce karty – stejná velikost jako CardBack (22×32 dp). */
@Composable
fun MiniCardFront(card: Card, modifier: Modifier = Modifier, borderColor: Color? = null) {
    val borderColor = borderColor ?: rarityColor(card.rarity)
    val context = LocalContext.current
    val frameResId = remember(card.costType) {
        context.resources.getIdentifier(cardFrameName(card.costType), "drawable", context.packageName)
    }
    Box(
        modifier = modifier
            .size(width = 22.dp, height = 32.dp)
            .clip(RoundedCornerShape(3.dp))
            .border(1.dp, borderColor.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(16.dp)
                .clipToBounds()
        ) {
            Image(
                painter = painterResource(card.effectiveArtResId()),
                contentDescription = null,
                modifier = artModifier(card),
                contentScale = ContentScale.Crop,
                alignment = artAlignment(card)
            )
        }
        if (frameResId != 0) {
            Image(
                painter = painterResource(frameResId),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )
        }
        // Cena v levém horním rohu
        val miniCostColor = when {
            card.isXCost           -> Color.White
            card.costModifier < 0  -> Color(0xFF00E676)
            card.costModifier > 0  -> Color(0xFFFF5252)
            else                   -> Color.White
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 1.dp, y = 1.dp)
                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                .padding(horizontal = 1.5.dp, vertical = 0.5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(if (card.isXCost) "X" else "${card.effectiveCost}", color = miniCostColor, fontSize = 6.sp, fontWeight = FontWeight.ExtraBold)
        }
        CostTypeIcon(card.costType, x = 8f, y = 1f, size = 8f)
        // 🔨 odznak – vygenerovaná karta (vpravo nahoře)
        if (card.isGenerated) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(1.dp)
                    .size(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(0.5.dp, Color(0xFFFFD54F).copy(alpha = 0.8f), RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(painterResource(R.drawable.hammer_icon), contentDescription = null, modifier = Modifier.size(5.dp))
            }
        }
        // Název karty ve spodní části mini karty
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(15.dp)
                .background(Color.Black.copy(alpha = 0.40f))
                .padding(horizontal = 1.5.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                card.displayName,
                color      = Color.White,
                fontSize   = 3.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign  = TextAlign.Center,
                maxLines   = 2,
                overflow   = TextOverflow.Ellipsis,
                lineHeight = 4.5.sp,
                style      = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
            )
        }
    }
}

// Zvýrazněná odhalená mini karta – poslední zahraná AI kartou
@Composable
internal fun CardBackPlayed(card: Card) {
    val costColor = resourceColor(card.costType)
    val modifiedCostColor = when {
        card.isXCost           -> costColor
        card.costModifier < 0  -> Color(0xFF00E676)
        card.costModifier > 0  -> Color(0xFFFF5252)
        else                   -> costColor
    }
    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(BgCard)
            .border(1.5.dp, Crimson, RoundedCornerShape(4.dp))
    ) {
        // Efektová ikona – nahoře uprostřed
        Box(Modifier.align(Alignment.TopCenter).padding(top = 5.dp)) {
            EffectIconView(card, size = 14.dp, fontSizeSp = 11f)
        }
        // Název karty – dole
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 2.dp, vertical = 1.5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(card.displayName, color = TextPrimary, fontSize = 5.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 6.sp)
        }
        // Cena – nahoře vlevo
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 2.dp, y = 2.dp)
                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                .padding(horizontal = 2.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                Image(painterResource(resourceIconRes(card.costType)), contentDescription = null, modifier = Modifier.size(7.dp))
                Text(if (card.isXCost) "X" else "${card.effectiveCost}", color = modifiedCostColor, fontSize = 5.5.sp)
            }
        }
    }
}

/**
 * Zahraná karta soupeře v pruhu jeho ruky: ilustrace přes celou kartu, kolem kovaný rám karty
 * s velkým medailonem ceny (tools/mini_ramy.py) a zpod ní rudé světlo jako u karty na stole.
 */
@Composable
internal fun PlayedCardSlot(card: Card) {
    Box(
        modifier = Modifier
            .size(width = 29.5.dp, height = 42.dp)
            .cardGlow(Crimson)
            .clip(RoundedCornerShape(1.5.dp))
            .background(BgCard)
    ) {
        // Art přes celou kartu (respektuje per-karta bias/scale)
        Box(Modifier.fillMaxSize().clipToBounds()) {
            Image(
                painter            = painterResource(card.effectiveArtResId()),
                contentDescription = null,
                modifier           = artModifier(card),
                contentScale       = ContentScale.Crop,
                alignment          = artAlignment(card)
            )
        }
        // Gradient: jemné ztmavení nahoře (kontrast ceny) + silnější dole (jméno)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.00f to Color.Black.copy(alpha = 0.30f),
                    0.30f to Color.Transparent,
                    0.58f to Color.Transparent,
                    1.00f to Color.Black.copy(alpha = 0.82f)
                )
            )
        )
        Image(rememberSharedTexture(when (card.costType) {
            ResourceType.MAGIC  -> R.drawable.mini_frame_magic
            ResourceType.ATTACK -> R.drawable.mini_frame_attack
            ResourceType.STONES -> R.drawable.mini_frame_stones
            ResourceType.CHAOS  -> R.drawable.mini_frame_chaos
        }), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        // Název karty – dole na gradientu, nad spodní hranou rámu
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 3.dp, end = 3.dp, bottom = 3.5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                card.displayName,
                color      = Color.White,
                fontSize   = 6.sp,
                fontWeight = FontWeight.Bold,
                textAlign  = TextAlign.Center,
                maxLines   = 2,
                overflow   = TextOverflow.Ellipsis,
                lineHeight = 6.5.sp,
                style      = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false), shadow = Shadow(Color.Black, blurRadius = 3f))
            )
        }
        // Cena – kulatý odznak vlevo nahoře (jako u velké karty), prstenec v barvě typu suroviny
        val costFill = when {
            card.isXCost           -> Color.White
            card.costModifier < 0  -> Color(0xFF00E676)   // zelená – sleva
            card.costModifier > 0  -> Color(0xFFFF5252)   // červená – zdražení
            else                   -> Color.White
        }
        CostTypeIcon(card.costType, x = 11.5f, y = 1f, size = 9f)
        // Číslo na medailonu rámu
        Box(
            modifier = Modifier.align(Alignment.TopStart).size(width = 11.dp, height = 11.4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (card.isXCost) "X" else "${card.effectiveCost}",
                color      = costFill,
                fontSize   = 7.sp,
                fontWeight = FontWeight.ExtraBold,
                style      = TextStyle(
                    shadow          = Shadow(Color.Black, blurRadius = 4f),
                    platformStyle   = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim      = LineHeightStyle.Trim.Both
                    )
                )
            )
        }
    }
}


/**
 * Pro X-kost kartu vrátí suffix popisu " **(N)**" (tučně, parseCardDesc) s hodnotou,
 * kterou efekt PRÁVĚ TEĎ vyprodukuje (dmg / suroviny / hrad) podle dostupných
 * surovin [available]. Pro ostatní karty (nebo bez známých surovin) vrátí "".
 */
/**
 * Stav hráče pro náhled proměnlivých karet (Nekromant: odhazovací balíček, Živá hradba: hradby).
 * Nastavuje bojiště při každém složení; čte [cardPreviewInput].
 */
object CardPreview {
    var discard = 0; var wall = 0
    /** Momentum: útočné karty zahrané v tomto tahu a bonus − malus poškození (Krvavý měsíc, Ochromení). */
    var attacks = 0; var dmgBonus = 0
    /** Posílení útoku mých karet (baseId → +N, Lich) a id mých karet (ruka, balíček, odhazovací balíček), kterých se týká. */
    var boost: Map<String, Int> = emptyMap(); var boostIds: Set<String> = emptySet()
    /** Totéž pro karty soupeře (jeho Lich posiluje jeho Kostlivce – ukázat i mně). */
    var oppBoost: Map<String, Int> = emptyMap(); var oppBoostIds: Set<String> = emptySet()
}

/**
 * Popis karty pro zobrazení: u mé posílené karty (Lich → Kostlivec) je první hodnota „Zaútočí za N“
 * nahrazená tučnou posílenou hodnotou (4 → **8**). Jinak [Card.displayDescription].
 */
fun boostedDescription(card: Card): String {
    val desc = card.displayDescription
    val b = when (card.id) {
        in CardPreview.boostIds    -> CardPreview.boost[card.baseId] ?: 0
        in CardPreview.oppBoostIds -> CardPreview.oppBoost[card.baseId] ?: 0
        else -> 0
    }
    if (b == 0) return desc
    val base = card.effects.filterIsInstance<CardEffect.AttackPlayer>().firstOrNull()?.amount ?: return desc
    return Regex("(?<![0-9*])$base(?![0-9])").replaceFirst(desc, "**${base + b}**")
}

/** Vstup pro náhled hodnoty v popisu: X-kost = dostupné suroviny, Nekromant / Živá hradba = jejich počet; jinak null. */
// Zrcadlo / Klon / Shapeshifter nesou jen podobu kopírované karty – efekty se berou z ní (fxSource).
fun cardPreviewInput(card: Card, resources: Map<ResourceType, Int>): Int? {
    val fx = card.fxSource().effects
    return when {
        card.isXCost -> resources[card.costType] ?: 0
        fx.any { it is CardEffect.AttackPerDiscard } -> CardPreview.discard + 1   // i Nekromant sám půjde do odhazovacího
        fx.any { it is CardEffect.WallStrike } -> CardPreview.wall
        fx.any { it is CardEffect.MomentumAttack } -> CardPreview.attacks
        else -> null
    }
}

/** [bonus] = bonus − malus poškození hrajícího (Krvavý měsíc, Ochromení); počítá se do všech útoků. */
fun xPreviewSuffix(card: Card, available: Int?, bonus: Int = CardPreview.dmgBonus): String {
    if (available == null) return ""
    val effects = card.fxSource().effects
    if (!card.isXCost) {
        val per = effects.firstNotNullOfOrNull { it as? CardEffect.AttackPerDiscard }
        return when {
            per != null -> " **(${(per.damage(available) + bonus).coerceAtLeast(0)})**"
            effects.any { it is CardEffect.WallStrike } -> " **(${(available + bonus).coerceAtLeast(0)})**"
            effects.any { it is CardEffect.MomentumAttack } -> effects.firstNotNullOf { it as? CardEffect.MomentumAttack }
                .let { m -> " **(${(m.base + available * m.bonusPerAttack + bonus).coerceAtLeast(0)})**" }
            else -> ""
        }
    }
    val n = effects.firstNotNullOfOrNull { fx ->
        when (fx) {
            is CardEffect.XScaledAttackPlayer -> (available / fx.divisor + bonus).coerceAtLeast(0)
            is CardEffect.XScaledAttackCastle -> (available / fx.divisor + bonus).coerceAtLeast(0)
            is CardEffect.XScaledBuildCastle  -> available / fx.divisor
            is CardEffect.XScaledDualResource -> available / fx.divisor
            else -> null
        }
    } ?: return ""
    return " **($n)**"
}

// ─── Card ─────────────────────────────────────────────────────────────────────
@Composable
fun CardView(
    card: Card,
    canPlay: Boolean,
    discardMode: Boolean,
    onClick: () -> Unit,
    onDiscard: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    isComboCard: Boolean = card.isCombo,
    conditionMet: Boolean? = null,  // null = karta nemá podmínku
    showFade: Boolean = true,       // false = vždy plná opacity (např. zahraná karta uprostřed)
    showGlow: Boolean = true,
    dim: Boolean = false,           // karta v ruce, kterou teď nejde zahrát
    ownLight: Boolean = true,       // false = světlo zpod karty kreslí ruka (ArenaHand), karta má jen proužek na hraně
    xPreview: Int? = null           // X-kost: dostupné suroviny → náhled hodnoty v popisu
) {
    val offsetY   = remember { Animatable(0f) }
    val scope     = rememberCoroutineScope()
    val density   = LocalDensity.current
    val threshold = remember(density) { with(density) { 68.dp.toPx() } }
    val progress  = (-offsetY.value / threshold).coerceIn(0f, 1f)
    val isDragging = offsetY.value < -6f

    // ── Zelený glow: zahratelná karta se splněnou podmínkou ───────────────────
    // POZOR NA VÝKON: nekonečné pulzování běží JEN u karet, které glow skutečně
    // zobrazují. Bezpodmínečná infinite transition na každé kartě v ruce
    // znamenala rekompozici všech karet každý frame → trvalý drop FPS.
    val showGreenGlow = showGlow && canPlay && conditionMet == true
    val pulse = showGreenGlow && ownLight
    // Hodnota se čte až při kreslení (lambda) – čtení v kompozici překomponovalo celou kartu
    // (art, texty) každý snímek; ke konci hry svítí víc karet → zasekávání.
    val still = GameSettings.reduceMotion   // méně pohybu: záře svítí stále stejně
    val glowState = if (pulse && still) remember { mutableFloatStateOf(0.6f) } else if (pulse) {
        rememberInfiniteTransition(label = "cardGlow").animateFloat(
            initialValue = 0.35f,
            targetValue  = 0.75f,
            animationSpec = infiniteRepeatable(
                animation  = tween(700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glowAlpha"
        )
    } else null

    // ── Fialový glow: Shapeshifter karta (i po transformaci – trackovano přes ID prefix) ──
    // Sekundární check přes localizationId kryjí online morph karty, u nichž efekty
    // nebyly zachovány kvůli fallbacku v parseCardArray.
    val isShapeShifter = card.isMorphing
    val purpleGlowState = if (isShapeShifter && ownLight && still) remember { mutableFloatStateOf(0.8f) } else if (isShapeShifter && ownLight) {
        rememberInfiniteTransition(label = "morphGlow").animateFloat(
            initialValue = 0.5f,
            targetValue  = 1.0f,
            animationSpec = infiniteRepeatable(
                animation  = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "purpleGlowAlpha"
        )
    } else null

    val dragModifier = if (onDiscard != null) Modifier.pointerInput(card.id) {
        detectVerticalDragGestures(
            onDragEnd = {
                scope.launch {
                    if (offsetY.value <= -threshold) onDiscard()
                    offsetY.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 280f))
                }
            },
            onDragCancel = { scope.launch { offsetY.animateTo(0f, spring()) } },
            onVerticalDrag = { _, delta ->
                scope.launch { offsetY.snapTo((offsetY.value + delta).coerceAtMost(0f)) }
            }
        )
    } else Modifier

    // ── Textured card layout (art_default pro karty bez vlastního artu) ─────
    CardViewTextured(
        card           = card,
        artResId       = card.effectiveArtResId(),
        canPlay        = canPlay,
        discardMode    = discardMode,
        isDragging     = isDragging,
        progress       = progress,
        offsetY        = offsetY,
        conditionMet   = conditionMet,
        isComboCard    = isComboCard,
        dragModifier   = dragModifier,
        showFade       = showFade && !dim,
        dim            = dim,
        ownLight       = ownLight,
        showGreenGlow  = showGreenGlow,
        glowAlpha      = { glowState?.value ?: 0f },
        showPurpleGlow = isShapeShifter,
        purpleGlowAlpha = { purpleGlowState?.value ?: 0f },
        onClick        = onClick,
        onLongPress    = onLongPress,
        xPreview       = xPreview
    )
}

// ── Značka kopie (Zrcadlo / Klon) ────────────────────────────────────────────
private enum class CopyKind { MIRROR, CLONE }

private fun copyKind(card: Card): CopyKind? = when {
    card.localizationId == "__mirror__" || card.effects.any { it is CardEffect.Mirror } -> CopyKind.MIRROR
    card.localizationId == "__clone__"  || card.effects.any { it is CardEffect.Clone }  -> CopyKind.CLONE
    else -> null
}

/** Fialový odznak kopie: Zrcadlo = zrcadlo v rámu, Klon = dvě stejné karty. */
@Composable
private fun CopyBadge(kind: CopyKind) {
    Box(
        Modifier
            .size(16.dp)
            .forgedTag(Color(0xFFBB66FF)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painterResource(if (kind == CopyKind.MIRROR) R.drawable.mirror_icon else R.drawable.clone_icon),
            contentDescription = null, modifier = Modifier.size(13.5.dp)
        )
    }
}

// ── Textured card view ────────────────────────────────────────────────────────
@Composable
private fun CardViewTextured(
    card: Card,
    artResId: Int,
    canPlay: Boolean,
    discardMode: Boolean,
    isDragging: Boolean,
    progress: Float,
    offsetY: Animatable<Float, *>,
    conditionMet: Boolean?,
    isComboCard: Boolean,
    dragModifier: Modifier,
    showFade: Boolean = true,
    dim: Boolean = false,
    ownLight: Boolean = true,
    showGreenGlow: Boolean = false,
    glowAlpha: () -> Float = { 0f },
    showPurpleGlow: Boolean = false,
    purpleGlowAlpha: () -> Float = { 0f },
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    xPreview: Int? = null
) {
    val context = LocalContext.current
    // Načtení rámu karty dynamicky podle costType (card_frame_magic/attack/chaos/stones).
    // Pokud soubor neexistuje, vrátí 0 a rám se nepřikresluje.
    val frameResId = remember(card.costType) {
        context.resources.getIdentifier(cardFrameName(card.costType), "drawable", context.packageName)
    }

    // Zahratelná Shapeshifter: breathing animace; nezahratelná: statická ztlumená fialová
    val effectivePurpleAlpha: () -> Float = when {
        !showPurpleGlow        -> { { 0f } }
        !ownLight              -> { { if (canPlay) 1f else 0.40f } }
        canPlay                -> purpleGlowAlpha          // 0.5–1.0 breathing
        else                   -> { { 0.40f } }            // statická, ztlumená
    }

    // Světlo zpod karty (žádná čára kolem okraje): barva říká proč karta svítí, síla se čte při kreslení
    val light: Pair<Color, () -> Float>? = when {
        isDragging             -> CardLight.Discard to { 0.35f + progress * 0.65f }
        discardMode            -> CardLight.Discard to { 1f }
        showPurpleGlow         -> CardLight.Morph to effectivePurpleAlpha
        canPlay && isComboCard -> CardLight.Combo to { 1f }
        showGreenGlow          -> CardLight.Condition to (if (ownLight) ({ 0.45f + 0.73f * glowAlpha() }) else ({ 1f }))
        canPlay                -> CardLight.Playable to { 1f }
        else                   -> null
    }
    val goldFx = if (card.golden) rememberGoldenFx() else null
    val bgColor = when {
        showPurpleGlow && canPlay  -> Color(0xFF1A0830)    // živá tmavě fialová
        showPurpleGlow             -> Color(0xFF0F0520)    // tmavší = nezahratelná
        showGreenGlow              -> Color(0xFF0D1E12)
        else                       -> BgCard
    }

    Box(
        modifier = Modifier
            .size(width = 100.dp, height = 140.dp)
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .then(dragModifier)
            .then(if (goldFx != null) Modifier.goldenGlow(goldFx) else Modifier)
            .then(if (light != null && ownLight) Modifier.cardGlow(light.first, strength = light.second) else Modifier)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            // Karta, na kterou teď nemám: ztmavne celá, takže hratelné vyniknou i bez obrysu
            .then(if (dim) Modifier.drawWithContent { drawContent(); drawRect(Color(0xFF0C0A0E), alpha = 0.36f) } else Modifier)
            .then(if (light != null) Modifier.cardRim(light.first, 6.dp, light.second) else Modifier)
            .then(when {
                // Zahratelná / odhazovatelná: klik + long press (s ripple efektem)
                canPlay || discardMode -> Modifier.combinedClickable(
                    onClick    = onClick,
                    onLongClick = onLongPress
                )
                // Nezahratelná, ale má long press: reaguje na podržení bez ripple
                onLongPress != null -> Modifier.combinedClickable(
                    indication        = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick           = {},
                    onLongClick       = onLongPress
                )
                else -> Modifier
            })
    ) {
        // Vrstva 1: ilustrace karty
        // Oblast ilustrace je horních ~90 dp — pokrývá průhlednou zónu frame i gradient přechod.
        // 70 dp by způsobilo tvrdou hranu uprostřed semi-transparentní části rámu.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(90.dp)
                .clipToBounds()
        ) {
            val artAlpha = if (!showFade || canPlay || discardMode) 1f else 0.6f
            if (goldFx != null && card.artLayers != null) {
                GoldenLayeredArt(card, card.artLayers, goldFx, artAlpha)
            } else Image(
                painter = painterResource(artResId),
                contentDescription = null,
                modifier = artModifier(card),
                contentScale = ContentScale.Crop,
                alignment = artAlignment(card),
                alpha = artAlpha
            )
        }

        // Vrstva 2: rám karty (průhlednost v oblasti ilustrace zajistí soubor card_frame.png).
        // Kreslí se ze zmenšené kopie (rememberCardLayer) – originál 800×1195 je pro kartu
        // ve hře zbytečně velký a osm takových vrstev plnilo grafickou paměť.
        if (frameResId != 0) {
            rememberCardLayer(frameResId)?.let { frame ->
                Image(
                    bitmap = frame,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                        .then(if (goldFx != null) Modifier.goldenShine(goldFx) else Modifier),
                    contentScale = ContentScale.FillBounds,
                    filterQuality = FilterQuality.Medium
                )
            }
        }

        // Vrstva 2.5: Překryv rarity (PNG s průhledností, mění barvu jen určité části)
        val rarityOverlayId = rarityOverlayResource(card.rarity)
        if (rarityOverlayId != 0) {
            rememberCardLayer(rarityOverlayId)?.let { overlay ->
                Image(
                    bitmap = overlay,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds,
                    filterQuality = FilterQuality.Medium
                )
            }
        }

        // Vrstva 3: cena karty v levém horním kruhu rámu
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 1.5.dp, y = 2.dp)
                .size(18.dp),
            contentAlignment = Alignment.Center
        ) {
            val costLabel = if (card.isXCost) "X" else "${card.effectiveCost}"
            val costFillColor = when {
                card.isXCost           -> Color.White
                card.costModifier < 0  -> Color(0xFF00E676)  // zelená – sleva
                card.costModifier > 0  -> Color(0xFFFF5252)  // červená – zdražení
                else                   -> Color.White
            }
            // TextStyle s LineHeightStyle.Trim.Both = glyf přesně uprostřed boxu
            val costStyle = TextStyle(
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            )
            // Černý obrys – 4 posunuté kopie
            for (off in listOf(Offset(-1f, 0f), Offset(1f, 0f), Offset(0f, -1f), Offset(0f, 1f))) {
                Text(costLabel, color = Color.Black,
                    modifier = Modifier.fillMaxWidth().offset(x = off.x.dp, y = off.y.dp),
                    style = costStyle)
            }
            // Výplň (bílá / zelená / červená)
            Text(costLabel, color = costFillColor,
                modifier = Modifier.fillMaxWidth(),
                style = costStyle)
        }

        CostTypeIcon(card.costType)

        // Vrstva 4: název karty v obloukovém pásu (~70 dp od vrchu) — zakřivený text
        ArcCardName(
            name         = card.displayName,
            modifier     = Modifier
                .align(Alignment.TopStart)
                .offset(y = 69.dp)
                .fillMaxWidth()
                .height(22.dp),
            fontSizeSp   = 8f,
            arcRadiusDp  = 350f,
            baselineFrac = 0.78f
        )

        // Vrstva 5: text karty pod názvem (92–130 dp od vrchu)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = 92.dp)
                .fillMaxWidth()
                .height(38.dp)
                .clipToBounds()
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            // Dlouhý popis se nevejde → písmo se plynule zmenší, dokud se nevejde celý (autoSize); bez useknutí „…“
            BasicText(
                parseCardDesc(boostedDescription(card) + (card.playedValue ?: xPreviewSuffix(card, xPreview))),
                modifier = Modifier.fillMaxWidth().heightIn(max = 34.dp),
                autoSize = TextAutoSize.StepBased(minFontSize = 4.5.sp, maxFontSize = 7.sp, stepSize = 0.25.sp),
                overflow = TextOverflow.Ellipsis,
                style = LocalTextStyle.current.merge(
                    TextStyle(
                        color = Color(0xFFDDD0B0),
                        fontSize = 7.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 1.28.em,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                        lineHeightStyle = LineHeightStyle(
                            alignment = LineHeightStyle.Alignment.Center,
                            trim = LineHeightStyle.Trim.Both
                        )
                    )
                )
            )
        }

        // Vrstva 5b: ikony stavu (generováno / splněno / combo) – vlevo pod cenou
        // (v ruce kartu zprava překrývá další karta)
        Column(
            modifier = Modifier.align(Alignment.TopStart).padding(top = 23.dp, start = 4.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Kopie: rám má barvu podle ceny (Zrcadlo magií, Klon surovinou originálu),
            // značka proto říká, že karta kopíruje jinou
            copyKind(card)?.let { CopyBadge(it) }
            if (card.isGenerated) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .forgedTag(Color(0xFFFFD54F)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(painterResource(R.drawable.hammer_icon), contentDescription = null, modifier = Modifier.size(10.dp))
                }
            }
            if (isComboCard) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .forgedTag(ComboYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Image(painterResource(R.drawable.combo_icon), contentDescription = null, modifier = Modifier.size(13.dp))
                }
            }
            if (conditionMet != null) {
                val condColor = if (conditionMet) Color(0xFF4DB86E) else Color(0xFF888888)
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .forgedTag(condColor),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painterResource(if (conditionMet) R.drawable.check_icon else R.drawable.cross_icon),
                        contentDescription = null,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
            // Mechanika "Zahození": lebka varuje, že zahození této karty spustí
            // vlastní (obvykle nebezpečný) efekt místo normálního zahrání.
            if (card.discardEffects.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .forgedTag(DiscardRed),
                    contentAlignment = Alignment.Center
                ) {
                    Image(painterResource(R.drawable.skull_icon), contentDescription = null, modifier = Modifier.size(10.dp))
                }
            }
        }

        // Vrstva 6: typ karty v úplně dolním pruhu (127–139 dp od vrchu)
        if (card.type.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(y = 129.dp)
                    .fillMaxWidth()
                    .height(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    card.displayType.uppercase(),
                    color = Color(0xFFD4B870),
                    fontSize = 6.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    textAlign = TextAlign.Center,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                )
            }
        }

        // Vrstva 6.5: zlatá karta – jiskry v oblasti ilustrace
        if (goldFx != null) {
            GoldenSparks(goldFx, Modifier.align(Alignment.TopStart).fillMaxWidth().height(90.dp))
        }

        // Vrstva 8: overlay při tažení / discard
        if (isDragging) {
            Box(
                modifier = Modifier.fillMaxSize()
                    .background(DiscardRed.copy(alpha = (progress * 0.55f).coerceAtMost(0.55f))),
                contentAlignment = Alignment.Center
            ) { if (progress > 0.35f) Image(painterResource(R.drawable.cross_icon), contentDescription = null, modifier = Modifier.size((12 + progress * 16).dp)) }
        } else if (discardMode) {
            // Jen červený nádech – křížek kreslí volající (mulligan ho má uprostřed karty)
            Box(Modifier.fillMaxSize().background(DiscardRed.copy(alpha = 0.35f)))
        }
    }
}

/** Šipka pro listování velkým náhledem. */
@Composable
private fun PreviewArrow(left: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.padding(horizontal = 40.dp).size(56.dp)
            .clickable(remember { MutableInteractionSource() }, indication = null) { SoundManager.playMenuTap(); onClick() },
        contentAlignment = Alignment.Center
    ) { ForgedArrow(left, ForgedGold, Modifier.size(20.dp, 24.dp)) }
}

/** Velký náhled karet z odhazovacího balíčku ([cards] od nejnovější): otevře se na vrchní, šipkami jde listovat staršími. */
@Composable
internal fun PilePreviewOverlay(cards: List<Card>, onDismiss: () -> Unit) {
    var i by remember(cards) { mutableIntStateOf(0) }
    val card = cards.getOrNull(i) ?: return
    CardFullPreviewOverlay(
        card = card, onDismiss = onDismiss,
        onOlder = if (i < cards.lastIndex) { { i++ } } else null,
        onNewer = if (i > 0) { { i-- } } else null
    )
}

// ─── Fullscreen card preview overlay ─────────────────────────────────────────

/**
 * Modální overlay zobrazující velký náhled [card].
 * Kliknutí kamkoli (mimo kartu nebo na pozadí) zavolá [onDismiss].
 *
 * Rozměry 220×308 dp (2.2× základní 100×140 dp) – vhodné i pro landscape.
 */
@Composable
fun CardFullPreviewOverlay(
    card: Card,
    onDismiss: () -> Unit,
    xPreview: Int? = null,
    /**
     * Ovládání počtu kopií v balíčku pod kartou. null = neukazovat
     * (běžný náhled ve hře, kde se balíček needituje).
     */
    deckCount: Int? = null,
    deckMax: Int = 0,
    canAddToDeck: Boolean = false,
    onAddToDeck: () -> Unit = {},
    onRemoveFromDeck: () -> Unit = {},
    /** Listování (odhazovací balíček): starší karta vlevo, novější vpravo; null = tím směrem nic není. */
    onOlder: (() -> Unit)? = null,
    onNewer: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val frameResId = remember(card.costType) {
        context.resources.getIdentifier(cardFrameName(card.costType), "drawable", context.packageName)
    }
    val artResId        = card.effectiveArtResId()
    val rarityOverlayId = rarityOverlayResource(card.rarity)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        // Vysvětlivky klíčových slov vedle karty; karta zůstává uprostřed
        KeywordColumn(card, Modifier.offset(x = 110.dp + 18.dp + KEYWORD_COLUMN / 2, y = (-14).dp))
        onOlder?.let { PreviewArrow(left = true, Modifier.align(Alignment.CenterStart), it) }
        onNewer?.let { PreviewArrow(left = false, Modifier.align(Alignment.CenterEnd), it) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
        // Kliknutí na samotnou kartu neprotíká do dismiss overlay
        Box(
            modifier = Modifier
                .size(width = 220.dp, height = 308.dp)
                .clickable(
                    indication        = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick           = {}
                )
                .clip(RoundedCornerShape(14.dp))
                .background(BgCard)
        ) {
            // Artwork (90dp × 2.2 = 198dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
                    .clipToBounds()
            ) {
                Image(
                    painter          = painterResource(artResId),
                    contentDescription = null,
                    modifier         = artModifier(card),
                    contentScale     = ContentScale.Crop,
                    alignment        = artAlignment(card)
                )
            }

            // Rám
            if (frameResId != 0) {
                Image(
                    painter          = painterResource(frameResId),
                    contentDescription = null,
                    modifier         = Modifier.fillMaxSize(),
                    contentScale     = ContentScale.FillBounds
                )
            }
            // Rarity overlay
            if (rarityOverlayId != 0) {
                Image(
                    painter          = painterResource(rarityOverlayId),
                    contentDescription = null,
                    modifier         = Modifier.fillMaxSize(),
                    contentScale     = ContentScale.FillBounds
                )
            }

            // Cena (offset × 2.2)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 3.dp, y = 4.dp)
                    .size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                val costLabel = if (card.isXCost) "X" else "${card.effectiveCost}"
                val bigCostFillColor = when {
                    card.isXCost           -> Color.White
                    card.costModifier < 0  -> Color(0xFF00E676)  // zelená – sleva
                    card.costModifier > 0  -> Color(0xFFFF5252)  // červená – zdražení
                    else                   -> Color.White
                }
                val costStyle = TextStyle(
                    fontSize        = 20.sp,
                    fontWeight      = FontWeight.ExtraBold,
                    textAlign       = TextAlign.Center,
                    platformStyle   = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim      = LineHeightStyle.Trim.Both
                    )
                )
                for (off in listOf(Offset(-1.5f, 0f), Offset(1.5f, 0f), Offset(0f, -1.5f), Offset(0f, 1.5f))) {
                    Text(costLabel, color = Color.Black,
                        modifier = Modifier.fillMaxWidth().offset(x = off.x.dp, y = off.y.dp),
                        style = costStyle)
                }
                Text(costLabel, color = bigCostFillColor,
                    modifier = Modifier.fillMaxWidth(), style = costStyle)
            }

            CostTypeIcon(card.costType, k = 2.2f)

            // Název v obloukovém pásu (69dp × 2.2 = 152dp, výška 22dp × 2.2 = 48dp)
            ArcCardName(
                name         = card.displayName,
                modifier     = Modifier
                    .fillMaxWidth()
                    .padding(top = 152.dp)
                    .height(48.dp),
                fontSizeSp   = 17f,
                arcRadiusDp  = 770f,   // 350 × 2.2
                baselineFrac = 0.78f
            )

            // Popis (92dp × 2.2 = 202dp, výška 38dp × 2.2 = 84dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(top = 202.dp)
                    .height(84.dp)
                    .clipToBounds()
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.Center
            ) {
                // Dlouhý popis se nevejde → písmo se plynule zmenší, dokud se nevejde celý (autoSize); bez useknutí „…“
                BasicText(
                    parseCardDesc(boostedDescription(card) + (card.playedValue ?: xPreviewSuffix(card, xPreview))),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 76.dp),
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 16.sp, stepSize = 0.5.sp),
                    overflow = TextOverflow.Ellipsis,
                    style = LocalTextStyle.current.merge(
                        TextStyle(
                            color = Color(0xFFDDD0B0),
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 1.25.em,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both
                            )
                        )
                    )
                )
            }

            // Typ (129dp × 2.2 = 284dp, výška 12dp × 2.2 = 26dp)
            if (card.type.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 284.dp)
                        .fillMaxWidth()
                        .height(26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        card.displayType.uppercase(),
                        color         = Color(0xFFD4B870),
                        fontSize      = 11.sp,
                        fontWeight    = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        textAlign     = TextAlign.Center,
                        style         = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                    )
                }
            }
        }

        // Ovládání balíčku – jen tam, kde se balíček edituje (roguelike draft)
        if (deckCount != null) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier.clickable(
                    indication        = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick           = {}      // klik na ovládání nezavírá náhled
                )
            ) {
                DeckCountStepper(
                    count    = deckCount,
                    maxCount = deckMax,
                    canAdd   = canAddToDeck,
                    onAdd    = onAddToDeck,
                    onRemove = onRemoveFromDeck
                )
            }
        }

        // Hint pro zavření – vždy přímo pod kartou
        Spacer(Modifier.height(14.dp))
        Text(
            LocalStrings.current.tapToClose,
            color    = Color.White.copy(alpha = 0.35f),
            fontSize = 10.sp
        )
        } // Column
    }
}

