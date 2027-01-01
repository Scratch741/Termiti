package com.example.termiti

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Jedna stránka kampaně pro ladicí přehrávač: odkud je ([source] = id scény a strana) a jak se ukazuje ve hře.
 * [card] = deska s textem před bojem nebo po výhře ([won]) místo obrazu [page].
 * [label] = číslo pro odkazování: obrazy 1, 2, 3…, desky číslo předchozího obrazu a písmeno (8a, 8b), ať přidaný text čísla neposune.
 */
internal class DebugShot(val label: String, val source: String, val title: String? = null, val page: StoryPage? = null, val comic: Boolean = false, val card: CampaignOpponent? = null, val won: Boolean = false)

/** Obrazy přidané během připomínkování: číslují se písmenem (4a), ať se ostatní čísla neposunou. */
private val ADDED = setOf(R.drawable.pribeh_znameni, R.drawable.mezihra_tarkan_hodiny, R.drawable.mezihra_brana_stavba)

/** Všechny stránky kampaně v pořadí, v jakém je hráč potká. Stejné pořadí počítá tools/cutscena.py – měnit spolu. */
internal fun allCutscenes(s: AppStrings): List<DebugShot> = buildList {
    var n = 0; var letter = 'a'
    fun art(source: String, title: String?, page: StoryPage, comic: Boolean, added: Boolean = page.art in ADDED) { if (added) { add(DebugShot("$n$letter", source, title, page, comic)); letter++; return }; n++; letter = 'a'; add(DebugShot("$n", source, title, page, comic)) }
    fun card(o: CampaignOpponent, won: Boolean) {
        if ((if (won) o.storyAfter else o.storyBefore).isNullOrBlank()) return
        add(DebugShot("$n$letter", "${o.id} ${if (won) "po boji" else "před bojem"}", card = o, won = won)); letter++
    }
    fun story(id: String, title: String, pages: List<StoryPage>) = pages.forEachIndexed { i, p -> art("$id ${i + 1}/${pages.size}", title, p, false, p.art in ADDED || i > 0 && p.art == pages[i - 1].art) }
    for (l in CampaignData.locations) {
        LOCATION_INTROS[l.id]?.let { story(it.id, it.title(), it.pages()) }
        for (o in l.opponents) {
            val t = LanguageManager.campaignStory(o.id)?.scene.orEmpty()
            val scene = CAMPAIGN_SCENES[o.id]
            val arts = scene?.art.orEmpty() + listOfNotNull(BOSS_RISES[o.id]?.art) + scene?.end.orEmpty()
            val before = scene?.art?.size ?: 0
            if (before == 0) card(o, won = false)
            arts.forEachIndexed { i, a ->
                art("${o.id} ${i + 1}/${arts.size}", null, scenePage(a, t.getOrElse(i) { "" }), true)
                if (i + 1 == before) card(o, won = false)
            }
            card(o, won = true)
            CAMPAIGN_INTERLUDES.filter { it.after == o.id }.forEach { story(it.id, it.title(), it.pages()) }
            if (o.id == CampaignData.FINAL_BOSS) story("epilog", s.campaignEpilogueTitle, epiloguePages(s))
        }
    }
}

/** Debug: projde všechny cutscény po stránkách, s číslem a jménem obrazu na odkazování. Pamatuje si, kde hráč skončil. */
@Composable
internal fun CutsceneDebugScreen(onClose: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cutscene_debug", Context.MODE_PRIVATE) }
    val shots = remember(s) { allCutscenes(s) }
    val total = remember(shots) { shots.count { it.label.last().isDigit() } }
    var i by remember { mutableIntStateOf((prefs.getString("shot", null) ?: "${prefs.getInt("page", 0) + 1}").let { l -> shots.indexOfFirst { it.label == l } }.coerceAtLeast(0)) }
    val go = { n: Int -> i = Math.floorMod(n, shots.size); prefs.edit().putString("shot", shots[i].label).apply() }
    val shot = shots[i]
    Box(Modifier.fillMaxSize()) {
        // Stránky se stejným obrazem za sebou jsou jedna scéna: mění se jen text, přiblížení běží dál
        val same = { a: Int, b: Int -> shots[a].page?.art != null && shots[a].page?.art == shots[b].page?.art && shots[a].title == shots[b].title && shots[a].comic == shots[b].comic }
        val first = generateSequence(i) { n -> (n - 1).takeIf { it >= 0 && same(it, n) } }.last()
        val end = generateSequence(i) { n -> (n + 1).takeIf { it < shots.size && same(it, n) } }.last()
        key(first) {
            val next = { go(i + 1) }
            val card = shot.card
            if (shot.page != null) CampaignStoryScreen(shot.title, shots.subList(first, end + 1).mapNotNull { it.page }, comic = shot.comic, onClose = onClose, at = i - first, onDone = next)
            else if (card != null && shot.won) CampaignResultScreen(card, playerWon = true, onRetry = next, onBackToLocation = next, onBackToMap = next, preview = true)
            else if (card != null) {
                LocationBackdrop(CampaignData.locations.first { l -> l.opponents.any { it.id == card.id } }.id)
                CampaignIntro(card, onFight = next, onDismiss = next, preview = true)
            }
            BackHandler(onBack = onClose)   // až za obsahem, ať má přednost před jeho vlastním Zpět
        }
        // Lišta je tam, kde stránka nemá text; u desky zakryje jen její tlačítka
        Row(
            Modifier.align(if (shot.page == null) Alignment.BottomCenter else if (shot.page.textTop) Alignment.BottomStart else Alignment.TopEnd).padding(horizontal = 36.dp, vertical = 12.dp)
                .background(Color(0xCC050308)).padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            val b = Modifier.width(42.dp).height(30.dp)
            ObsButton("−10", b, fontSize = 10.sp, paddingH = 2.dp) { go(i - 10) }
            ObsButton("<", b, fontSize = 12.sp, paddingH = 2.dp) { go(i - 1) }
            Column(Modifier.width(150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${shot.label} / $total", color = Color(0xFFFFD27A), fontSize = 15.sp)
                Text(shot.source, color = Color.White, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (shot.card != null) shot.card.portrait else shot.page?.art?.let { context.resources.getResourceEntryName(it) } ?: "menu", color = Color(0xFFB8AE9A), fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ObsButton(">", b, fontSize = 12.sp, paddingH = 2.dp) { go(i + 1) }
            ObsButton("+10", b, fontSize = 10.sp, paddingH = 2.dp) { go(i + 10) }
            ObsButton("X", b, fontSize = 11.sp, paddingH = 2.dp, onClick = onClose)
        }
    }
}
