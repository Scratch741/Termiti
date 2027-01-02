// ============================================================
// AppStrings.kt
// ============================================================
package com.example.termiti

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf

/**
 * All user-visible UI strings in one place.
 *
 * Instances are created by [LanguagePack.fromJson] — never construct manually.
 *
 * HOW TO USE in a Composable:
 *   val s = LocalStrings.current
 *   Text(s.settings)
 *
 * HOW TO ADD a new string:
 *   1. Add the property here (`val myKey: String by values`)
 *   2. Add the key to LanguagePack.buildStrings (with CZ fallback)
 *   3. Add the key to assets/lang/cs.json and assets/lang/en.json
 *   Done — community translators only touch the JSON files.
 */
class AppStrings(
    val languageCode: String,
    /**
     * key -> text. Každá vlastnost níže se čte delegací `by values` (název vlastnosti
     * = klíč v JSON). Záměrně NE konstruktor s parametrem pro každý text: ART odmítne
     * volání s více než 255 argumentovými registry (VerifyError při startu), a textů
     * je přes 390.
     */
    private val values: Map<String, String>
) {
    /** Text pro [key], nebo null – používá fallback v [LanguagePack]. */
    operator fun get(key: String): String? = values[key]

    // ── General ──────────────────────────────────────────────────────────────
    val ok: String by values
    val cancel: String by values
    val confirm: String by values
    val back: String by values

    // ── Settings ─────────────────────────────────────────────────────────────
    val settings: String by values
    val music: String by values
    val soundEffects: String by values
    val languageLabel: String by values

    // ── Main menu ────────────────────────────────────────────────────────────
    val play: String by values
    val buildDeck: String by values
    val multiplayer: String by values
    val profile: String by values
    val shop: String by values
    val exit: String by values

    // ── Play menu ────────────────────────────────────────────────────────────
    val ownDeck: String by values
    val superRandom: String by values
    val chooseMode: String by values
    val modeSuperRandom: String by values
    val modeCampaignHint: String by values
    val modeConstructedHint: String by values
    val modeSuperRandomHint: String by values
    val modeRoguelikeHint: String by values
    val modeConstructedInfo: String by values
    val modeSuperRandomInfo: String by values
    val modeRoguelikeInfo: String by values
    val modeRandomCards: String by values
    val modeGoal: String by values
    val modeOpponent: String by values
    val modeOpponentNormal: String by values
    val modeOpponentMaster: String by values
    val campaign: String by values

    // ── Game HUD ─────────────────────────────────────────────────────────────
    val yourTurn: String by values
    val arenaDropPlay: String by values
    val arenaNoResources: String by values
    val arenaDropDiscard: String by values
    val arenaDragDiscard: String by values
    val arenaDiscardUsed: String by values
    val opponentTurn: String by values
    val opponentDeciding: String by values
    val endTurn: String by values
    val endCombo: String by values
    val endGame: String by values
    val inspectGame: String by values
    val gameLog: String by values
    val enemy: String by values
    val viewOpponentHand: String by values
    val viewMyHand: String by values
    val discard: String by values
    val castle: String by values
    val wall: String by values
    val round: String by values

    // ── Decision overlay ─────────────────────────────────────────────────────
    val decisionTitle: String by values
    val decisionPreviewGame: String by values
    val decisionBackToDecision: String by values
    val decisionChooseType: String by values       // use String.format(s.decisionChooseType, typeName)
    val decisionBurnOpponent: String by values
    val decisionFromDiscard: String by values
    val decisionFromDeck: String by values
    val decisionDrawFromDeck: String by values
    val decisionMine: String by values
    val decisionSmartJoker: String by values
    val decisionPeekTitle: String by values
    val decisionPeekSubtitle: String by values
    val decisionAlchemyTitle: String by values
    val decisionAlchemySubtitle: String by values
    val decisionDrainTitle: String by values
    val decisionDrainSubtitle: String by values
    val decisionDrainCardDesc: String by values      // "Soupeř ztratí: %d× %s" (amount, resource)
    val decisionResourceCardDesc: String by values   // "Přidá %d %s do tvých surovin." (amount, resource)
    val decisionConvertTitle: String by values
    val decisionConvertFrom: String by values
    val decisionConvertTo: String by values
    val decisionConvertFromDesc: String by values
    val decisionConvertToDesc: String by values
    val logConvert: String by values
    val logAiConvert: String by values
    val auraTurnsLeft: String by values
    val logAuraWall: String by values
    val logAuraAttack: String by values
    val logAuraPlague: String by values
    val logAuraMoon: String by values
    val auraYours: String by values
    val auraTheirs: String by values
    val auraThisTurn: String by values
    val auraYoursNow: String by values
    val auraTagCurse: String by values
    val auraTagAura: String by values
    val auraTurnsLabel: String by values
    val auraPermanent: String by values
    val decisionDispelTitle: String by values
    val decisionDispel: String by values
    val logDispel: String by values
    val logAiDispel: String by values
    val logNoteDispel: String by values
    val decisionSteal: String by values
    val logNoteSteal: String by values
    val logNoteCleanse: String by values
    val logNoteCurses: String by values
    val logNoteAuras: String by values
    val logNoteGot: String by values
    val logNoteGate: String by values
    val logNoteNoCurse: String by values
    val logNoteDamage: String by values
    val logAuraCastle: String by values
    val logAuraForge: String by values
    val logAuraMagic: String by values
    val logAuraStone: String by values
    val logAuraLegion: String by values
    val logAuraAltar: String by values
    val logAuraDraw: String by values
    val logAuraSink: String by values
    val logAuraLeech: String by values
    val logAuraPrice: String by values
    val logAuraHex: String by values
    val logAuraWatch: String by values
    val logAuraForeman: String by values
    val logAuraCripple: String by values
    val logAuraWeb: String by values
    val decisionWarTitle: String by values
    val decisionCastCurse: String by values
    val decisionCastAura: String by values
    val logCastCurse: String by values
    val logCastAura: String by values
    val logAiCastCurse: String by values
    val logAiCastAura: String by values
    val decisionWar: String by values
    val effAttack: String by values
    val effWall: String by values
    val effCastle: String by values
    val effExplode: String by values
    val effExplodeName: String by values
    val effShuffle: String by values
    val effShuffleName: String by values
    val logAiWar: String by values
    val decisionChronicle: String by values
    val logChronicle: String by values
    val logAiChronicle: String by values

    // ── Game results ─────────────────────────────────────────────────────────
    val resultVictory: String by values
    val resultDefeat: String by values
    val resultDraw: String by values
    val resultCastleBuilt: String by values
    val resultCastleBuiltOpponent: String by values
    val resultCastleDestroyed: String by values
    val resultCastleDestroyedSelf: String by values
    val resultHpWins: String by values
    val resultHpLose: String by values
    val resultHpDraw: String by values
    val resultHpWinsTurnLimit: String by values
    val resultHpLoseTurnLimit: String by values
    val resultBothDead: String by values
    val resultPlayAgain: String by values
    val resultBackToMenu: String by values

    // ── Campaign result screen ───────────────────────────────────────────────
    val campaignVictory: String by values
    val campaignDefeat: String by values
    val campaignYourCastle: String by values
    val campaignEnemyCastle: String by values
    val campaignRewardFirstKill: String by values
    val campaignRewardAlreadyClaimed: String by values
    val campaignRetry: String by values
    val campaignBackToLocation: String by values
    val campaignNextOpponent: String by values
    val campaignNextLocation: String by values
    val campaignChapterN: String by values
    val campaignEnter: String by values

    // ── Deck builder ─────────────────────────────────────────────────────────
    val deckBuilder: String by values
    val deckSave: String by values
    val deckReset: String by values
    val deckClear: String by values
    val deckCardCount: String by values            // String.format(s.deckCardCount, current, max)
    val deckDefaultName: String by values          // %d = slot number
    val dbActiveShort: String by values
    val dbSearchHint: String by values
    val dbEffectLabel: String by values
    val catAttack: String by values
    val catDefense: String by values
    val catResources: String by values
    val catMines: String by values
    val catCombo: String by values
    val catDecision: String by values
    val catOther: String by values
    val dbFilterUnlocked: String by values
    val dbDisassemble: String by values            // %d = dust value
    val dbDustGain: String by values               // %d = dust
    val dbDustCost: String by values               // %d = dust
    val dbBadgeNew: String by values
    val dbTemplates: String by values
    val dbPickDeck: String by values
    val dbIncompleteTitle: String by values
    val dbIncompleteMsg: String by values
    val dbIncompleteFill: String by values
    val dbIncompleteLeave: String by values
    val dbIncompleteStay: String by values
    val deckIncompletePlayMsg: String by values
    val deckIncompleteEdit: String by values
    val matchResumeTitle: String by values
    val matchResumeMsg: String by values
    val matchResumeYes: String by values
    val matchResumeNo: String by values
    val mpSigningIn: String by values
    val mpSignInNeeded: String by values
    val mpSignInFailed: String by values
    val gateSignIn: String by values
    val gateWhy: String by values
    val chatPick: String by values
    val chatYourTurn: String by values
    val matchChatLabel: String by values
    val matchChatHint: String by values
    val matureLabel: String by values
    val matureHint: String by values
    val emoteStats: String by values
    val emoteHello: String by values
    val emoteLuck: String by values
    val emoteNice: String by values
    val emoteThanks: String by values
    val emoteThinking: String by values
    val emoteGg: String by values
    val emoteMute: String by values
    val emoteUnmute: String by values
    val cloudTitle: String by values
    val cloudSignIn: String by values
    val cloudSaveNow: String by values
    val cloudSignedOut: String by values
    val cloudWorking: String by values
    val cloudSaved: String by values
    val cloudOffline: String by values
    val cloudNeedsUpdate: String by values
    val cloudError: String by values
    val cloudWaiting: String by values
    val cloudChoiceTitle: String by values
    val cloudChoiceMsg: String by values
    val cloudFoundMsg: String by values
    val cloudFoundTitle: String by values
    val cloudPhoneLabel: String by values
    val cloudBackupLabel: String by values
    val cloudNow: String by values
    val cloudGold: String by values
    val cloudCards: String by values
    val cloudWins: String by values
    val cloudUse: String by values
    val cloudKeepPhone: String by values
    val cloudStartNew: String by values
    val rulesTitle: String by values
    val dbCode: String by values
    val dbCodeMsg: String by values
    val dbFilters: String by values
    val dbFilterResource: String by values
    val dbFilterRarity: String by values
    val dbFilterCost: String by values
    val dbFilterOwned: String by values
    val dbFilterClear: String by values
    val dbRename: String by values
    val dbRenameSave: String by values
    val dbDeleteTitle: String by values
    val dbDeleteMsg: String by values
    val dbDeleteYes: String by values
    val dbCodeCopy: String by values
    val dbCodePaste: String by values
    val dbCodeCopied: String by values
    val dbCodeEmpty: String by values
    val dbCodeInvalid: String by values
    val dbCodeTooBig: String by values
    val dbCodeNothing: String by values
    val dbCodePasteTitle: String by values
    val dbCodeOverwrite: String by values
    val dbCodeInto: String by values
    val dbCodeMissing: String by values
    val dbCodeName: String by values
    val kwCombo: String by values
    val kwComboDesc: String by values
    val kwDecision: String by values
    val kwDecisionDesc: String by values
    val kwAura: String by values
    val kwAuraDesc: String by values
    val kwCurse: String by values
    val kwCurseDesc: String by values
    val kwThisTurn: String by values
    val kwThisTurnDesc: String by values
    val kwXCost: String by values
    val kwXCostDesc: String by values
    val kwTrap: String by values
    val kwTrapDesc: String by values
    val kwDiscard: String by values
    val kwDiscardDesc: String by values
    val dbCodeUnknown: String by values
    val dbPresetConfirmTitle: String by values
    val dbPresetConfirmMsg: String by values
    val dbPresetConfirmYes: String by values
    val dbSetActive: String by values
    val dbActiveDeck: String by values
    val dbComposition: String by values
    val dbInDeck: String by values
    val dbConfirm: String by values
    val dbDone: String by values


    // ── Mulligan ─────────────────────────────────────────────────────────────
    val mulliganTitle: String by values
    val mulliganSubtitle: String by values
    val mulliganConfirm: String by values
    val mulliganYouFirst: String by values
    val mulliganOpponentFirst: String by values
    val mulliganWaitingOpponent: String by values
    val mulliganWaitingOpponentTimer: String by values   // formát s %d (zbývající sekundy soupeře)
    val onlineUnknownCardDesc: String by values   // popis zástupné karty, kterou klient nezná (starší verze)
    val onlineMaintenanceSoon: String by values   // banner v lobby: naplánovaná údržba (%1$s čas, %2$s zbývá)
    val onlineMaintenanceClosed: String by values // banner v lobby: fronta už zavřená před údržbou
    val mulliganPlayNoSwap: String by values
    val mulliganSwap: String by values

    // ── Změna limitů kopií ───────────────────────────────────────────────────
    val limitChangeTitle: String by values
    val limitChangeSubtitle: String by values    // formát s %d (počet karet)
    val limitChangeDismantled: String by values
    val cardChangeCost: String by values
    val cardChangeResource: String by values
    val cardChangeValue: String by values
    val cardChangeReworked: String by values
    val cardChangeComboAdded: String by values
    val cardChangeComboRemoved: String by values
    val limitChangeNewLimit: String by values    // formát s %d (nový limit kopií)
    val limitChangeDust: String by values        // formát s %d (získaný prach)
    val limitChangeDecks: String by values       // formát s %d (karet odebráno z balíčků)
    val limitChangeConfirm: String by values

    // ── Profile ──────────────────────────────────────────────────────────────
    val profileTitle: String by values
    val profileWins: String by values
    val profileTabChallenges: String by values
    val chalDone: String by values
    val chalReward: String by values
    val chalWins: String by values
    val chalConstructed: String by values
    val chalSuperRandom: String by values
    val chalOnline: String by values
    val chalRogue: String by values
    val chalAccount: String by values
    val profileTabQuests: String by values
    val questsHintSwap: String by values
    val profileTabOverview: String by values
    val profileTabLook: String by values
    val profileTabAbilities: String by values
    val profileTabDebug: String by values
    val profileLookAvatar: String by values
    val profileLookCastle: String by values
    val profileLookCardBack: String by values
    val profileLookBanner: String by values
    val lookBuy: String by values
    /** Názvy ikon a některých rubů: id=název|id=název… */
    val lookNames: String by values
    val lookReward: String by values
    val lookRewardFoe: String by values
    val lookRewardPlace: String by values
    val lookRewardLater: String by values
    val lookNew: String by values
    val lookNewNote: String by values
    val bannerBlue: String by values
    val bannerRed: String by values
    val bannerGreen: String by values
    val bannerPurple: String by values
    val bannerBlack: String by values
    val bannerGold: String by values
    val bannerWhite: String by values
    val bannerOrange: String by values
    val bannerWolf: String by values
    val skinObsidian: String by values
    val setChapel: String by values
    val setBorder: String by values
    val setFortress: String by values
    val setTower: String by values
    val setDesert: String by values
    val setFrozen: String by values
    val setElven: String by values
    val setVampire: String by values
    val setPirate: String by values
    val setFungal: String by values
    val setSun: String by values
    val setEastern: String by values
    val setCelestial: String by values
    val setNorman: String by values
    val setGothic: String by values
    val setBishop: String by values
    val setCrusader: String by values
    val setDepths: String by values
    val setWolf: String by values
    val setRaven: String by values
    val setPatched: String by values
    val bannerPhoenix: String by values
    val bannerSkull: String by values
    val bannerBear: String by values
    val bannerMoon: String by values
    val bannerGriffin: String by values
    val bannerTower: String by values
    val bannerSpider: String by values
    val bannerStorm: String by values
    val bannerBoar: String by values
    val bannerHourglass: String by values
    val bannerFrost: String by values
    val bannerScorpion: String by values
    val bannerAxes: String by values
    val bannerSword: String by values
    val bannerBloodhand: String by values
    val bannerExecutioner: String by values
    val bannerChalice: String by values
    val bannerSwords: String by values
    val bannerRedsword: String by values
    val bannerDeathhead: String by values
    val cardBackMoon: String by values
    val cardBackDragonEye: String by values
    val cardBackCrystal: String by values
    val cardBackTree: String by values
    val cardBackMask: String by values
    val skinBone: String by values
    val skinDwarven: String by values
    val skinViking: String by values
    val skinCrystal: String by values
    val bannerLion: String by values
    val bannerSerpent: String by values
    val bannerSun: String by values
    val bannerRaven: String by values
    val bannerStag: String by values
    val bannerKraken: String by values
    val bannerRose: String by values
    val bannerEye: String by values
    val bannerGoblins: String by values
    val bannerSwamp: String by values
    val bannerDwarves: String by values
    val bannerCitadel: String by values
    val bannerDragon: String by values
    val profileWinsOnline: String by values
    val profileWinRate: String by values
    val statRating: String by values
    val statDraws: String by values
    val cardEffectsLabel: String by values
    val cardEffectsOn: String by values
    val cardEffectsOff: String by values
    val cardEffectsHint: String by values
    val costIconsLabel: String by values
    val costIconsHint: String by values
    val reduceMotionLabel: String by values
    val reduceMotionHint: String by values
    val hapticsLabel: String by values
    val hapticsHint: String by values
    val hapticsStrength: String by values
    val fxQualityLabel: String by values
    val fxQualityAuto: String by values
    val fxQualityFull: String by values
    val fxQualityLow: String by values
    val fxQualityHint: String by values
    val profileLosses: String by values
    val profileGames: String by values
    val profileRename: String by values
    val mpReplaced: String by values
    val mpNameNotAllowed: String by values
    val frTitle: String by values
    val frList: String by values
    val frCount: String by values
    val frMyCode: String by values
    val frCopy: String by values
    val frCopied: String by values
    val frAdd: String by values
    val frAddShort: String by values
    val frCodeHint: String by values
    val frRequests: String by values
    val frNoRequests: String by values
    val frBlocked: String by values
    val frAccept: String by values
    val frDecline: String by values
    val frCancel: String by values
    val frRemove: String by values
    val frBlock: String by values
    val frUnblock: String by values
    val frMenuMsg: String by values
    val frInvite: String by values
    val frInviteTitle: String by values
    val frUnrated: String by values
    val frChallenges: String by values
    val frWaiting: String by values
    val frExpires: String by values
    val frOnline: String by values
    val frPlaying: String by values
    val frOfflineState: String by values
    val frDnd: String by values
    val frAsOnlineHint: String by values
    val frAsDndHint: String by values
    val frAsOfflineHint: String by values
    val frSeenToday: String by values
    val frSeenYesterday: String by values
    val frSeenDays: String by values
    val frSeenLong: String by values
    val frConnecting: String by values
    val frEmpty: String by values
    val frOffline: String by values
    val frSent: String by values
    val frAdded: String by values
    val frAlready: String by values
    val frNotFound: String by values
    val frSelf: String by values
    val frFull: String by values
    val frSlow: String by values
    val chatRulesTitle: String by values
    val chatRulesText: String by values
    val chatAgree: String by values
    val chatHint: String by values
    val chatSend: String by values
    val chatEmpty: String by values
    val chatReport: String by values
    val chatReportMsg: String by values
    val chatReported: String by values
    val nameWarnTitle: String by values
    val nameWarnText: String by values
    val nameWarnReason: String by values
    val nameWarnKeep: String by values
    val nameWarnPick: String by values
    val chatReportWhy: String by values
    val reportInsult: String by values
    val reportThreat: String by values
    val reportHarass: String by values
    val reportSpam: String by values
    val reportScam: String by values
    val reportOther: String by values
    val chatNothing: String by values
    val chatSlow: String by values
    val chatGone: String by values
    val frDeclined: String by values
    val frExpired: String by values
    val frBusy: String by values
    val frGone: String by values
    val frMaintenance: String by values
    val frRoomGone: String by values
    val frRematch: String by values
    val frRequestSent: String by values
    val profileLevel: String by values             // %d
    val profileGold: String by values
    val profileGems: String by values
    val profilePlayed: String by values
    val profileUnlockAll: String by values
    val profileUnlockLooks: String by values
    val tutStart: String by values
    val tutTitle: String by values
    val tutNext: String by values
    val tutFinish: String by values
    val tutSkip: String by values
    val tutWaitingYou: String by values
    val tutWaitingOpponent: String by values
    val tutGoal: String by values
    val tutCastle: String by values
    val tutPlayCard: String by values
    val tutOpponentTurn: String by values
    val tutCombo: String by values
    val tutDiscard: String by values
    val tutEndTurn: String by values
    val tutDone: String by values
    val tutMulligan: String by values
    val tutPlayStrike: String by values
    val tutOpponentAgain: String by values
    val tutWallHit: String by values
    val tutPlayPalisade: String by values
    val tutResourcesArena: String by values
    val tutMinesArena: String by values
    val tutPlayMobilizeDrag: String by values
    val tutDiscardMercDrag: String by values
    val tutPlayAura: String by values
    val tutAuraTick: String by values
    val tutOpponentCombo: String by values
    val tutPileLog: String by values
    val tutPlayQuick: String by values
    val tutPlayOgre: String by values
    val tutFinisher: String by values
    val profileUnlockCampaign: String by values
    val profileSectionAvatar: String by values
    val profileSectionCastle: String by values
    val profileSectionWall: String by values
    val profileSectionCardBack: String by values
    val profileSectionAbilities: String by values
    val profileActiveCount: String by values       // %d / %d
    val profileSectionCosmetics: String by values
    val profileCosmeticsSoon: String by values
    val profileActive: String by values
    val toggleOn: String by values
    val toggleOff: String by values
    val slotFull: String by values
    val castleClassic: String by values
    val wallClassic: String by values
    val cardBackBasic: String by values
    val cardBackGoblin: String by values
    val cardBackSwamp: String by values
    val cardBackDwarf: String by values
    val cardBackCitadel: String by values
    val cardBackDragon: String by values
    val cardBackMage: String by values
    val cardBackBones: String by values
    val cardBackRaven: String by values
    val cardBackRose: String by values
    val cardBackKraken: String by values
    val cardBackSun: String by values
    val cardBackHourglass: String by values
    val cardBackPhoenix: String by values
    val cardBackShield: String by values
    val cardBackSerpent: String by values
    val questsReset: String by values
    val questClaim: String by values
    val questWinGames: String by values      // %d
    val questWinOnline: String by values     // %d
    val questPlayCards: String by values     // %d
    val questDealDamage: String by values    // %d
    val questWinCampaign: String by values   // %d
    // Texty úkolů mají tvary podle počtu oddělené „|“ (viz pluralText)
    val questWinRogue: String by values
    val questPlayAttack: String by values
    val questPlayBuild: String by values
    val questPlayMagic: String by values
    val questPlayChaos: String by values
    val questPlayMine: String by values
    val questPlayCombo: String by values
    val questBuildUp: String by values
    val questPlayGames: String by values
    val questDone: String by values
    val questSwap: String by values
    val questKeep: String by values
    val questSwapQ: String by values
    val questSwapLoss: String by values
    val questSwapOnce: String by values
    val questDebugFinish: String by values
    val questDebugNew: String by values
    val campaignDebugScenes: String by values
    val campaignOppLocked: String by values
    val campaignVoiceName: String by values
    val campaignVoiceDesc: String by values
    val campaignDebugForget: String by values
    val campaignDebugForgetSure: String by values
    val campaignDebugForgetDone: String by values
    val campaignDebugWin: String by values
    val questCompletedNotif: String by values   // toast vpravo dole při dokončení questu
    val questCompletedHint: String by values

    // ── Shop ─────────────────────────────────────────────────────────────────
    val shopTitle: String by values
    val shopBuy: String by values
    val shopDust: String by values

    // ── Online ───────────────────────────────────────────────────────────────
    val onlineConnecting: String by values
    val onlineWaiting: String by values
    val onlineDisconnected: String by values

    // ── Rarities ─────────────────────────────────────────────────────────────
    val rarityCommon: String by values
    val rarityRare: String by values
    val rarityEpic: String by values
    val rarityLegendary: String by values

    // ── Card types ───────────────────────────────────────────────────────────
    val typeAttack: String by values
    val typeBuild: String by values
    val typeMagic: String by values
    val typeChaos: String by values
    val typeMines: String by values
    val typeDecision: String by values
    val typeDraw: String by values

    // ── Resource names (battlefield HUD) ───────────────────────────────────────
    val resMagic: String by values
    val resAttack: String by values
    val resStone: String by values
    val resChaos: String by values

    // ── Game log feed (bottom-right) ───────────────────────────────────────────
    // Card-event row: actor + verb
    val logActorPlayer: String by values
    val logActorAi: String by values
    val logVerbPlayed: String by values
    val logVerbDiscarded: String by values
    val logVerbBurned: String by values
    val logVerbOverdrew: String by values
    val logVerbStolen: String by values
    // System events (some take %s = card/resource, %d = amount — sequential order)
    val logBurnedFromOppDeck: String by values
    val logChose: String by values
    val logTookFromDiscard: String by values
    val logCopiedFromDeck: String by values
    val logDrewFromDeck: String by values
    val logChoseMine: String by values
    val logJoker: String by values
    val logStoleFromHand: String by values
    val logChoseResource: String by values
    val logChoseDrain: String by values
    val logPlayerFirst: String by values
    val logAiFirst: String by values
    val logNotEnough: String by values
    val logConditionNotMet: String by values
    val logReplication: String by values
    val logDiscardEffectTriggered: String by values   // formát: %s (jméno karty)
    val logPlayerEndTurn: String by values
    val logPlayerSkip: String by values
    val logAiDiscardFromDeck: String by values
    val logAiJoker: String by values
    val logVerbAbility: String by values
    val logAiStoleFromHand: String by values
    val logAiChoseResource: String by values
    val logAiChoseDrain: String by values
    val logAiWaited: String by values
    val logBothPassedEmpty: String by values
    val logBothNoCards: String by values
    // Trap-on-draw message: "💥 <who> <card>! <effect>"
    val logTrapDrewYou: String by values
    // Únava: karta z prázdného balíčku
    val fatigueName: String by values
    val fatigueAcc: String by values
    val fatigueDesc: String by values
    val fatigueNextLabel: String by values
    val logTrapDrewAi: String by values
    val logTrapCastle: String by values
    val logTrapWall: String by values
    val logTrapHp: String by values
    val logTrapTriggered: String by values
    val backShort: String by values
    val opponentDefault: String by values
    val mpQuickMatch: String by values
    val mpSuperRandom: String by values
    val mpLeaderboard: String by values
    val mpDisconnect: String by values
    val mpModeSuperRandom: String by values
    val mpModeQuick: String by values
    val mpDeckLabel: String by values
    val mpQueue: String by values
    val mpGamesSuffix: String by values
    val mpConnectHint: String by values
    val mpNickname: String by values
    val mpConnect: String by values
    val mpConnecting: String by values
    val mpCancel: String by values
    val hallTitle: String by values
    val hallRating: String by values
    val hallRecent: String by values
    val hallGateDeck: String by values
    val hallGateRandom: String by values
    val hallFind: String by values
    val hallWho: String by values
    val hallChangeDeck: String by values
    val hallCards: String by values
    val hallTips: String by values
    val mpSearching: String by values
    val mpInQueue: String by values
    val mpOpponentFound: String by values
    val mpPreparing: String by values
    val mpConnectionError: String by values
    val mpRetry: String by values
    val errUnknown: String by values
    val errNetAbort: String by values
    val errRefused: String by values
    val errNoHost: String by values
    val errNotFound: String by values
    val errTimeout: String by values
    val errReset: String by values
    val errUnreachable: String by values
    val errRejected: String by values
    val errUnknownConn: String by values
    val lobbyDeckReady: String by values
    val lobbyDeckRandom: String by values
    val lobbyEnterNick: String by values
    val lobbySearchingSuperRandom: String by values
    val lobbyDeckNot30: String by values
    val lobbyConnectFailed: String by values
    val lobbyConnectionLost: String by values
    val lobbyConnected: String by values
    val lobbyInQueue: String by values
    val lobbyOpponentFoundPreparing: String by values
    val lobbyOpponentLeftWin: String by values
    val lobbyOutdated: String by values
    val shopPacks: String by values
    val shopPackInfo: String by values
    val shopBuyPack: String by values
    val shopCanBuy: String by values
    val shopEarnGold: String by values
    val shopPackOpened: String by values
    val shopTapToReveal: String by values
    val shopDuplicates: String by values
    val shopFinish: String by values
    val vsYouStart: String by values
    val vsOpponentStarts: String by values
    val vsTapToSkip: String by values
    val vsNoAbilities: String by values
    val vsFirstGame: String by values
    val shopOpenPack: String by values
    val shopBuyN: String by values
    val shopBuyConfirmTitle: String by values
    val shopBuyConfirmCount: String by values
    val shopBuyConfirmLeft: String by values
    val shopNoPacks: String by values
    val shopToStock: String by values
    val shopOpen: String by values
    val shopPity: String by values
    val shopPityNext: String by values
    val shopMine: String by values
    val shopChances: String by values
    val shopPackCount: String by values
    val packHoldHint: String by values
    val packTapHint: String by values
    val packRevealAll: String by values
    val packNew: String by values
    val packSummaryNew: String by values
    val packSummaryCollection: String by values
    val packPityHit: String by values
    val packOpenNext: String by values
    val packBuyNext: String by values
    val lbLoadFailed: String by values
    val lbTitle: String by values
    val lbTotalPlayers: String by values
    val lbModeSuperRandom: String by values
    val lbLoading: String by values
    val lbRetry: String by values
    val lbEmpty: String by values
    val lbPlayer: String by values
    val stay: String by values
    val leave: String by values
    val surrender: String by values
    val surrenderQ: String by values
    val close: String by values
    val closeX: String by values
    val tapToClose: String by values
    val backToMenuCaps: String by values
    val roundN: String by values
    val opponentAcc: String by values
    val statWinShort: String by values
    val statLossShort: String by values
    val mpStats: String by values
    val rulesOnlineSuperRandom: String by values
    val rulesOnlineConstructed: String by values
    val lbRefresh: String by values
    val mpOnline: String by values
    val mpDeckRandom: String by values
    val leaveGameQ: String by values
    val leaveGameMsg: String by values
    val onlineSurrenderMsg: String by values
    val onlineOppLeft: String by values
    val onlineAwayTurns: String by values
    val onlineAwayLoss: String by values
    val onlineConnLost: String by values
    val onlineReconnecting: String by values
    val onlineResuming: String by values
    val onlineGameGone: String by values
    val onlineYouFirst: String by values
    val onlineOppFirst: String by values
    val onlineGameOver: String by values
    val onlineDraw: String by values
    val onlineDrawEqual: String by values
    val onlineVictory: String by values
    val onlineDefeat: String by values
    val onlineYouBeat: String by values
    val onlineWinnerWon: String by values
    val onlineBackToLobby: String by values
    val lostCardsTitle: String by values
    val lostCardsSubtitle: String by values
    val lostCardsEmpty: String by values
    val lostCardsButton: String by values
    val badgeStolen: String by values
    val badgeBurned: String by values
    val inspectGameCaps: String by values
    val handCount: String by values
    val actionWait: String by values
    val logGameStarts: String by values
    val resultYourCastleDestroyed: String by values
    val resultEnemyCastleBuilt: String by values
    val resultDrawEqual: String by values
    val campaignDefeated: String by values
    val campaignFight: String by values
    val storyBuildWin: String by values
    val storyNoBuildWin: String by values
    val storyStartHand: String by values
    val storyHandicap: String by values
    val storyMine: String by values
    val campaignEpilogueTitle: String by values
    val campaignEpilogue1: String by values
    val campaignEpilogue2: String by values
    val campaignEpilogue3: String by values
    val campaignEpilogue4: String by values
    val campaignEpilogue4b: String by values
    val campaignEpilogue5: String by values
    val campaignAccept: String by values
    val campaignScene: String by values
    val campaignContinue: String by values
    val campaignSkip: String by values
    val campaignStoryBtn: String by values
    val campaignFinale: String by values
    val cardBackGehenna: String by values
    val bannerGehenna: String by values
    val profileNamePrompt: String by values
    val profileNameHint: String by values
    val profileEnterGame: String by values
    val back2: String by values
    val rewardOnlineWin: String by values
    val rewardWin: String by values
    val rewardLoss: String by values
    val rewardDraw: String by values
    val dbResourceLabel: String by values
    val dbCraft: String by values
    val dbManaCurve: String by values
    val rogueBuildDeck: String by values
    val rogueRarityLabel: String by values
    val rogueCostLabel: String by values
    val rogueDeckTitle: String by values
    val rogueSavedDecks: String by values
    val rogueCardsCount: String by values
    val rogueBudget: String by values
    val rogueDeckEmpty: String by values
    val rogueFillDeck: String by values
    val rogueStartRun: String by values
    val rogueNewRun: String by values
    /** Čtyři věty na stránce Roguelike (oddělovač "|"): balíček, hrad, karty, odměny. */
    val rogueGuide: String by values
    val rogueDeckNotReady: String by values
    val rogueVictory: String by values
    val rogueNext: String by values
    val roguePickRequired: String by values
    val rogueAdd: String by values
    val roguePickExtra: String by values
    val rogueNewMine: String by values
    val rogueSkip: String by values
    val roguePicksLeft: String by values
    val roguePickCard: String by values
    val rogueTapToAdd: String by values
    val rogueReroll: String by values
    val rogueSurrenderMsg: String by values
    val rogueYourDeck: String by values
    val rogueRunComplete: String by values
    val rogueRunOver: String by values
    val rogueAllBattles: String by values
    val rogueCastleFell: String by values
    val rogueBattlesWon: String by values
    val rogueBattleLabel: String by values
    val rogueDifficultyNames: String by values
    val rogueDifficultyDescs: String by values
    val rogueDiffStats: String by values
    val rogueChooseDifficulty: String by values
    val rogueDiffReward: String by values
    val rogueDiffFirstClear: String by values
    val rogueDiffCleared: String by values
    val rogueDiffLocked: String by values
    val rogueRewardsTitle: String by values
    val rogueFirstClearBonus: String by values
    val rogueUnlockedDiff: String by values
    val rogueNoReward: String by values
    val rogueArchAttacker: String by values
    val rogueArchMage: String by values
    val rogueArchDefender: String by values
    val rogueArchColossus: String by values
    val rogueArchSaboteur: String by values
    val rogueArchIllusionist: String by values
    val rogueArchChaos: String by values
    /** Krátká jména do cedulky na bojišti: celé=krátké, oddělovač "|". */
    val rogueShortNames: String by values
    val rogueDescAttacker: String by values
    val rogueDescMage: String by values
    val rogueDescDefender: String by values
    val rogueDescColossus: String by values
    val rogueDescSaboteur: String by values
    val rogueDescIllusionist: String by values
    val rogueDescChaos: String by values
    val rogueActTitles: String by values
    val replayWon: String by values
    val replayLost: String by values
    val deckStarter: String by values
    val presetAttacker: String by values
    val presetMage: String by values
    val presetDefender: String by values
    val presetDefender2: String by values
    val presetCardsmith: String by values
    val presetSaboteur: String by values
    val presetNecro: String by values
    val presetAuras: String by values
    val presetVampires: String by values
    val presetCursedFort: String by values
    val presetInferno: String by values
    val presetHydra: String by values
    val presetSoulHunters: String by values
    val presetRats: String by values
    val presetBanners: String by values
    val presetLastKin: String by values
    val presetCurses: String by values
    val presetAttacker2: String by values
}

// ── CompositionLocal ──────────────────────────────────────────────────────────

/** Provides the current [AppStrings] to the Compose tree. Set up in MainActivity. */
val LocalStrings = compositionLocalOf<AppStrings> {
    // Emergency fallback — should never be reached if MainActivity sets the provider correctly
    LanguagePack.fallback().strings
}

/** Shortcut: read current strings inside any Composable. */
val currentStrings: AppStrings
    @Composable
    @ReadOnlyComposable
    get() = LocalStrings.current
