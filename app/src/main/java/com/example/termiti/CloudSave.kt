package com.example.termiti

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.google.android.gms.games.SnapshotsClient
import com.google.android.gms.games.snapshot.Snapshot
import com.google.android.gms.games.snapshot.SnapshotMetadataChange
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.TreeMap
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Přihlášení k Play Games musí začít dřív, než vznikne první obrazovka. */
class TermitiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (CloudSave.enabled) { PlayGamesSdk.initialize(this); CloudSave.loadRegistered(this) }
    }
}

/** Obsah uložených dat hry: soubor → klíč → hodnota (řetězec, číslo, ano/ne, množina řetězců). */
internal typealias SaveData = Map<String, Map<String, Any>>

/** Jedna záloha v cloudu. [rev] je při každém uložení jiné – podle něj telefon pozná, že zálohu změnil někdo jiný. */
internal class CloudBackup(val app: Int, val rev: String, val savedAt: Long, val data: SaveData)

/** Převod zálohy na bajty a zpět a rozhodnutí, co s ní. Bez Androidu, ať to jde otestovat. */
internal object CloudCodec {
    private const val FORMAT = 1

    /** Otisk obsahu; na pořadí klíčů ani prvků množin nezáleží. */
    fun hash(data: SaveData): String {
        val sha = MessageDigest.getInstance("SHA-256")
        fun add(s: String) { val b = s.toByteArray(); sha.update("${b.size}:".toByteArray()); sha.update(b) }
        for ((file, values) in TreeMap(data)) for ((key, v) in TreeMap(values)) {
            add(file); add(key); add(v.javaClass.simpleName.takeIf { v !is Set<*> } ?: "Set")
            if (v is Set<*>) v.map { it.toString() }.sorted().forEach(::add) else add(v.toString())
        }
        return sha.digest().joinToString("") { "%02x".format(it) }
    }

    fun encode(b: CloudBackup): ByteArray {
        val files = JSONObject()
        for ((file, values) in b.data) {
            val o = JSONObject()
            for ((key, v) in values) o.put(key, JSONArray().apply {
                when (v) {
                    is String  -> { put("s"); put(v) }
                    is Boolean -> { put("b"); put(v) }
                    is Int     -> { put("i"); put(v) }
                    is Long    -> { put("l"); put(v.toString()) }
                    is Float   -> { put("f"); put(v.toString()) }
                    is Set<*>  -> { put("x"); put(JSONArray(v.map { it.toString() })) }
                    else       -> error("Neznámý typ ${v.javaClass}")
                }
            })
            files.put(file, o)
        }
        val json = JSONObject().put("v", FORMAT).put("app", b.app).put("rev", b.rev).put("savedAt", b.savedAt)
            .put("sum", hash(b.data)).put("files", files)
        return ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(json.toString().toByteArray()) } }.toByteArray()
    }

    /** Vyhodí výjimku, když jsou data poškozená nebo v novějším formátu – taková záloha se nesmí použít ani přepsat. */
    fun decode(bytes: ByteArray): CloudBackup {
        val json = JSONObject(GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes() }.decodeToString())
        check(json.getInt("v") == FORMAT) { "Neznámý formát zálohy" }
        val files = json.getJSONObject("files")
        val data = files.keys().asSequence().associateWith { file ->
            val o = files.getJSONObject(file)
            o.keys().asSequence().associateWith { key ->
                val a = o.getJSONArray(key)
                when (a.getString(0)) {
                    "s"  -> a.getString(1)
                    "b"  -> a.getBoolean(1)
                    "i"  -> a.getInt(1)
                    "l"  -> a.getString(1).toLong()
                    "f"  -> a.getString(1).toFloat()
                    "x"  -> a.getJSONArray(1).let { s -> List(s.length()) { s.getString(it) }.toSet() }
                    else -> error("Neznámý typ v záloze")
                }
            }
        }
        check(hash(data) == json.getString("sum")) { "Záloha je poškozená" }
        return CloudBackup(json.getInt("app"), json.getString("rev"), json.getLong("savedAt"), data)
    }

    enum class Step { NOTHING, UPLOAD, ADOPT, ASK }

    /**
     * Co udělat. [lastRev] a [lastHash] = záloha, se kterou se tenhle telefon naposledy srovnal
     * (null = ještě nikdy, nebo pod jiným účtem), [localHash] null = v telefonu ještě není profil.
     */
    fun decide(localHash: String?, lastRev: String?, lastHash: String?, cloudRev: String?, cloudHash: String?): Step = when {
        cloudRev == null       -> if (localHash != null) Step.UPLOAD else Step.NOTHING
        localHash == null      -> if (cloudRev == lastRev) Step.NOTHING else Step.ASK   // „Začít znovu“ už zvolil
        localHash == cloudHash -> if (lastRev == cloudRev && lastHash == localHash) Step.NOTHING else Step.ADOPT
        cloudRev == lastRev    -> Step.UPLOAD     // zálohu dělal tenhle telefon, postup je od té doby dál
        else                   -> Step.ASK        // zálohu změnil jiný telefon – rozhodne hráč
    }
}

/** Co ukázat o jednom postupu, když si hráč vybírá. */
class SaveSummary(val name: String, val avatar: String, val level: Int, val xpShare: Float, val gold: Int, val cards: Int, val defeated: Int, val savedAt: Long)

/** Ukázka okna s výběrem pro kontrolu vzhledu v testovací verzi: adb shell am start -n …/.MainActivity --ei cloudDemo 2 */
internal fun demoCloudChoice(both: Boolean): CloudChoice {
    fun s(name: String, avatar: String, level: Int, gold: Int, cards: Int, wins: Int) =
        SaveSummary(name, avatar, level, 0.6f, gold, cards, wins, System.currentTimeMillis())
    return CloudChoice(if (both) s("Scratchzzzzz", "player_icon_1", 1, 300, 10, 0) else null,
        s("Temný mág z Dominoru", "player_icon_5", 24, 12850, 314, 87), CloudBackup(0, "", 0L, emptyMap()), "")
}

/** Záloha a postup v telefonu se liší. [phone] null = v telefonu ještě nic není. */
class CloudChoice internal constructor(val phone: SaveSummary?, val cloud: SaveSummary, internal val backup: CloudBackup, internal val player: String)

/**
 * Záloha postupu do účtu Google (uložené hry v Play Games). Hra jede dál i bez přihlášení a bez internetu;
 * záloha se jen přidává. První přihlášení v telefonu je povinné ([registered]). Funguje jen ve verzi z Google Play – testovací sestavení má jiný název balíčku.
 */
object CloudSave {
    enum class Status { SIGNED_OUT, WORKING, SAVED, OFFLINE, NEEDS_UPDATE, ERROR }

    val enabled: Boolean = BuildConfig.APPLICATION_ID == "com.scratch.darkmage"

    var status by mutableStateOf(Status.SIGNED_OUT)
        private set
    /** Jméno z Play Games, dokud je hráč přihlášený. */
    var playerName by mutableStateOf<String?>(null)
        private set
    /** Právě se zjišťuje, jestli je hráč přihlášený. */
    var checking by mutableStateOf(false)
        private set
    /** Poslední ruční přihlášení nevyšlo (hráč ho zavřel, nemá profil hráče, není internet…). */
    var signInFailed by mutableStateOf(false)
        private set
    /** Hráč se v tomhle telefonu už jednou přihlásil; pak může hrát i bez internetu. Testovací sestavení se přihlásit neumí. */
    var registered by mutableStateOf(!enabled)
        private set

    // Mimo zálohu Androidu: na novém telefonu se hráč přihlásí znovu a hra mu nabídne jeho postup
    private fun registeredFile(c: Context) = File(c.noBackupFilesDir, "ucet_prihlasen")
    internal fun loadRegistered(c: Context) { registered = registeredFile(c).exists() }
    private fun setRegistered(c: Context) {
        if (registered) return
        runCatching { registeredFile(c).createNewFile() }.onFailure { Log.w(TAG, "Značka přihlášení", it) }
        registered = true
        val s = LanguageManager.currentStrings
        RewardNotifier.emit(RewardNotifier.RewardEvent(source = s.chalDone, note = s.chalAccount, iconRes = R.drawable.trophy_icon))
    }

    /** Online hra jen s účtem Google. Testovací sestavení se přihlásit neumí, to pustíme rovnou. */
    val onlineAllowed: Boolean get() = !enabled || playerName != null
    /** Čeká na rozhodnutí hráče; do té doby se nic nenahrává. */
    var choice by mutableStateOf<CloudChoice?>(null)
        private set

    private const val TAG = "CloudSave"
    private const val SNAPSHOT = "darkmage_postup"
    private const val WAIT_S = 30L
    /** Klient „Herní server“ v Google Cloudu; veřejný údaj, tajný klíč má jen server. */
    private const val SERVER_CLIENT_ID = "339363613373-no1epvfgmveh74a6rg0jjbguep6hp873.apps.googleusercontent.com"

    // Záměrně chybí: nastavení (patří k telefonu), ID zařízení a rozehraná offline hra.
    private val FILES = listOf("termiti_profile", "termiti_campaign", "termiti_quests", "termiti_decks", "termiti_rogue")
    private const val QUESTS = "termiti_quests"
    private const val BOOT_CLOCK = "quest_reset_elapsed_ms"   // čas od zapnutí telefonu, na jiném nedává smysl

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var screen = java.lang.ref.WeakReference<Activity>(null)
    private val busy = AtomicBoolean(false)
    private var again = false   // přišel další požadavek, zatímco se srovnávalo

    private fun marks(c: Context) = c.getSharedPreferences("termiti_cloud", Context.MODE_PRIVATE)

    // ── Data v telefonu ──────────────────────────────────────────────────────

    @Suppress("SENSELESS_COMPARISON")
    private fun readLocal(c: Context): SaveData = FILES.associateWith { f ->
        c.getSharedPreferences(f, Context.MODE_PRIVATE).all.entries
            .filter { it.key != null && it.value != null && it.key != BOOT_CLOCK }
            .associate { it.key to it.value as Any }
    }.filterValues { it.isNotEmpty() }

    private fun summary(data: SaveData, savedAt: Long): SaveSummary? {
        val raw = data["termiti_profile"]?.get("profile_json") as? String ?: return null
        val p = PlayerProfileManager.parse(raw) ?: return null
        val beaten = runCatching { JSONArray(data["termiti_campaign"]?.get("defeated_v2") as String).length() }.getOrDefault(0)
        return SaveSummary(p.name, p.avatar, p.level, (p.xp.toFloat() / p.xpNeeded()).coerceIn(0f, 1f), p.gold, p.cardCollection.values.sum(), beaten, savedAt)
    }

    /** Přepíše postup v telefonu; volat na hlavním vlákně, hned potom hru restartovat. */
    private fun writeLocal(c: Context, data: SaveData): Boolean {
        var ok = true
        for (f in FILES) {
            val e: SharedPreferences.Editor = c.getSharedPreferences(f, Context.MODE_PRIVATE).edit().clear()
            for ((k, v) in data[f].orEmpty()) when (v) {
                is String  -> e.putString(k, v)
                is Boolean -> e.putBoolean(k, v)
                is Int     -> e.putInt(k, v)
                is Long    -> e.putLong(k, v)
                is Float   -> e.putFloat(k, v)
                is Set<*>  -> e.putStringSet(k, v.map { it.toString() }.toSet())
            }
            // Úkoly pak počítají nový den podle kalendáře, ne podle hodin předchozího telefonu
            if (f == QUESTS) e.putLong(BOOT_CLOCK, Long.MAX_VALUE)
            ok = e.commit() && ok
        }
        return ok
    }

    /** Postup, který hráč nezvolil, zůstane v telefonu pro případ omylu. */
    private fun keepRejected(c: Context, b: CloudBackup) {
        runCatching { File(c.filesDir, "zaloha_nepouzita.bin").writeBytes(CloudCodec.encode(b)) }.onFailure { Log.w(TAG, "Odložení postupu", it) }
    }

    // ── Srovnání s cloudem ───────────────────────────────────────────────────

    /** Srovná telefon se zálohou: nahraje nový postup, nebo se zeptá. Volat na hlavním vlákně. */
    fun sync(activity: Activity) {
        if (!enabled) return
        screen = java.lang.ref.WeakReference(activity)
        if (choice != null) return
        if (!busy.compareAndSet(false, true)) { again = true; return }
        again = false
        checking = playerName == null
        val app = activity.applicationContext
        val signIn  = PlayGames.getGamesSignInClient(activity)
        val players = PlayGames.getPlayersClient(activity)
        val saves   = PlayGames.getSnapshotsClient(activity)
        scope.launch {
            try {
                val data = readLocal(app)
                val result = withContext(Dispatchers.IO) {
                    if (!Tasks.await(signIn.isAuthenticated, WAIT_S, TimeUnit.SECONDS).isAuthenticated) return@withContext null
                    val me = Tasks.await(players.currentPlayer, WAIT_S, TimeUnit.SECONDS)
                    withContext(Dispatchers.Main) { playerName = me.displayName; signInFailed = false; status = Status.WORKING; setRegistered(app); GoogleAchievements.report(activity) }
                    syncWith(app, saves, me.playerId, data)
                }
                if (result == null) { playerName = null; status = Status.SIGNED_OUT } else status = result
            } catch (e: Exception) {
                Log.w(TAG, "Záloha se nepovedla", e)
                if (playerName != null) status = if (online(app)) Status.ERROR else Status.OFFLINE else signInFailed = true
            } finally {
                checking = false
                busy.set(false)
                if (again) sync(activity)
            }
        }
    }

    private fun online(c: Context): Boolean =
        c.getSystemService(android.net.ConnectivityManager::class.java)?.activeNetwork != null

    private suspend fun syncWith(c: Context, saves: SnapshotsClient, player: String, data: SaveData): Status {
        val snapshot = open(saves)
        var closed = false
        try {
            val bytes = snapshot.snapshotContents.readFully()
            val cloud = if (bytes.isEmpty()) null else CloudCodec.decode(bytes)
            // Zálohu z novější verze hry starší verze nezná celou – uložením by z ní něco ztratila
            if (cloud != null && cloud.app > BuildConfig.VERSION_CODE) return Status.NEEDS_UPDATE

            val m = marks(c)
            val mine = m.getString("player", null) == player
            // Hra mohla skončit mezi uložením do cloudu a zápisem značky – pak platí rozdělaná značka
            val pending = mine && cloud != null && m.getString("pendingRev", null) == cloud.rev
            val lastRev  = if (mine) m.getString(if (pending) "pendingRev" else "rev", null) else null
            val lastHash = if (mine) m.getString(if (pending) "pendingHash" else "hash", null) else null

            val local = summary(data, System.currentTimeMillis())
            val localHash = if (local == null) null else CloudCodec.hash(data)
            when (CloudCodec.decide(localHash, lastRev, lastHash, cloud?.rev, cloud?.let { CloudCodec.hash(it.data) })) {
                CloudCodec.Step.NOTHING -> {}
                CloudCodec.Step.ADOPT   -> mark(c, player, cloud!!.rev, localHash!!)
                CloudCodec.Step.ASK     -> {
                    val theirs = checkNotNull(summary(cloud!!.data, cloud.savedAt)) { "Záloha nemá čitelný profil" }
                    withContext(Dispatchers.Main) { choice = CloudChoice(local, theirs, cloud, player) }
                }
                CloudCodec.Step.UPLOAD  -> {
                    val b = CloudBackup(BuildConfig.VERSION_CODE, UUID.randomUUID().toString(), System.currentTimeMillis(), data)
                    m.edit().putString("player", player).putString("pendingRev", b.rev).putString("pendingHash", localHash)
                        .apply { if (!mine) remove("rev").remove("hash") }.commit()
                    check(snapshot.snapshotContents.writeBytes(CloudCodec.encode(b))) { "Zápis zálohy selhal" }
                    closed = true
                    Tasks.await(saves.commitAndClose(snapshot, SnapshotMetadataChange.Builder()
                        .setDescription("${local!!.name} · ${local.level}").build()), WAIT_S, TimeUnit.SECONDS)
                    mark(c, player, b.rev, localHash!!)
                }
            }
            return Status.SAVED
        } finally {
            if (!closed) runCatching { saves.discardAndClose(snapshot) }
        }
    }

    private fun mark(c: Context, player: String, rev: String, hash: String) {
        marks(c).edit().clear().putString("player", player).putString("rev", rev).putString("hash", hash).commit()
    }

    /** Otevře zálohu. Při střetu dvou telefonů nechá verzi z cloudu; postup v telefonu se tím nemění a hra se pak zeptá. */
    private fun open(saves: SnapshotsClient): Snapshot {
        var r = Tasks.await(saves.open(SNAPSHOT, true, SnapshotsClient.RESOLUTION_POLICY_MANUAL), WAIT_S, TimeUnit.SECONDS)
        repeat(10) {
            if (!r.isConflict) return r.data!!
            val conflict = r.conflict!!
            r = Tasks.await(saves.resolveConflict(conflict.conflictId, conflict.snapshot), WAIT_S, TimeUnit.SECONDS)
        }
        return checkNotNull(r.data) { "Střet záloh se nepodařilo vyřešit" }
    }

    /** Jednorázový kód, kterým si herní server u Googlu ověří, kdo hraje. null = nepovedlo se. */
    suspend fun serverCode(): String? {
        val activity = screen.get() ?: return null
        val task = PlayGames.getGamesSignInClient(activity).requestServerSideAccess(SERVER_CLIENT_ID, false)
        return withContext(Dispatchers.IO) {
            runCatching { Tasks.await(task, 10, TimeUnit.SECONDS) }.onFailure { Log.w(TAG, "Kód pro server", it) }.getOrNull()
        }
    }

    // ── Volby hráče ──────────────────────────────────────────────────────────

    fun signIn(activity: Activity) {
        if (!enabled) return
        signInFailed = false
        PlayGames.getGamesSignInClient(activity).signIn().addOnCompleteListener { t ->
            signInFailed = !(t.isSuccessful && t.result.isAuthenticated)
            sync(activity)
        }
    }

    /** Nahradí postup v telefonu zálohou a spustí hru znovu, ať se všechno načte čistě. */
    fun useCloud(activity: Activity) {
        val (b, player) = choice?.let { it.backup to it.player } ?: return
        val c = activity.applicationContext
        val old = readLocal(c)
        if (old.isNotEmpty()) keepRejected(c, CloudBackup(BuildConfig.VERSION_CODE, "telefon", System.currentTimeMillis(), old))
        if (!writeLocal(c, b.data)) {
            // Plná paměť apod.: vrať, co tu bylo, a zálohu nech být
            writeLocal(c, old); choice = null; status = Status.ERROR
            return
        }
        MatchSaveManager.clear()   // rozehraná hra patřila k předchozímu postupu
        mark(c, player, b.rev, CloudCodec.hash(b.data))
        c.startActivity(Intent.makeRestartActivityTask(c.packageManager.getLaunchIntentForPackage(c.packageName)!!.component))
        Runtime.getRuntime().exit(0)
    }

    /** Nechá postup v telefonu a zálohu jím přepíše. */
    fun keepPhone(activity: Activity) {
        val (b, player) = choice?.let { it.backup to it.player } ?: return
        val c = activity.applicationContext
        keepRejected(c, b)
        mark(c, player, b.rev, "")
        choice = null
        sync(activity)
    }
}
