package com.example.termiti

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** ID zařízení pro online hru; vznikne při prvním použití. */
internal fun onlineDeviceId(context: Context): String {
    val prefs = context.getSharedPreferences("termiti_prefs", Context.MODE_PRIVATE)
    return prefs.getString("device_id", null)
        ?: java.util.UUID.randomUUID().toString().also { prefs.edit().putString("device_id", it).apply() }
}

/**
 * Prokázání účtu hernímu serveru, společné pro lobby i přátele. Kód od Googlu platí jednou,
 * proto se po prvním ověření používá propustka od serveru (jen v paměti a jen pro stejný účet).
 */
internal object ServerAuth {
    private var pass: String? = null
    private var owner: String? = null

    @Synchronized private fun currentPass() = pass?.takeIf { owner == CloudSave.playerName }
    @Synchronized fun remember(json: JSONObject) {
        json.optString("auth").takeIf { it.isNotEmpty() }?.let { pass = it; owner = CloudSave.playerName }
    }
    @Synchronized fun forget() { pass = null }

    /** Pole k přihlašovací zprávě; může chvíli čekat na Google. */
    suspend fun fields(): Map<String, String> {
        currentPass()?.let { return mapOf("authPass" to it) }
        return if (CloudSave.enabled) CloudSave.serverCode()?.let { mapOf("authCode" to it) }.orEmpty() else emptyMap()
    }
}

enum class FriendStatus { ONLINE, DND, PLAYING, OFFLINE }

data class Friend(val code: Int, val name: String, val avatar: String, val level: Int, val status: FriendStatus, val lastSeen: Long, val unread: Int = 0)

/** Výzva na zápas bez ratingu; [until] v čase od zapnutí telefonu. */
data class MatchInvite(val id: String, val friend: Friend, val superRandom: Boolean, val until: Long)

/** Bublina s novou zprávou vlevo dole. */
data class ChatBubble(val id: Int, val code: Int, val name: String, val avatar: String, val text: String)

/** Správce hráči změnil nevhodnou přezdívku [old] na [name]; ukazuje se, dokud to hráč nepotvrdí. */
data class NameWarning(val at: Long, val old: String, val name: String, val reason: String)

data class FriendRoom(val id: String, val superRandom: Boolean)

/**
 * Seznam přátel a výzvy. Má vlastní spojení se serverem po celou dobu, co je hra na obrazovce,
 * takže výzva dojde i do menu. Zápas samotný pak běží v [OnlineLobbyViewModel].
 */
object FriendsLink {
    var connected by mutableStateOf(false); private set
    /** Proč server spojení odmítl (ban, účet na jiném zařízení…) a sami se už nevracíme; prázdné = připojeno, nebo se připojuje. */
    var problem   by mutableStateOf(""); private set
    var myCode    by mutableStateOf(0); private set
    var friends   by mutableStateOf<List<Friend>>(emptyList()); private set
    var requests  by mutableStateOf<List<Friend>>(emptyList()); private set
    var blocked   by mutableStateOf<List<Friend>>(emptyList()); private set
    /** Výzva, kterou mi někdo poslal / kterou jsem poslal já. */
    var incoming  by mutableStateOf<MatchInvite?>(null); private set
    var outgoing  by mutableStateOf<MatchInvite?>(null); private set
    /** Přijatá výzva: vejdi do zápasu a pak zavolej [roomTaken]. */
    var room      by mutableStateOf<FriendRoom?>(null); private set
    /** Krátká zpráva pro hráče (už přeložená). */
    var note      by mutableStateOf(""); private set

    /** Varování kvůli přezdívce (kreslí [FriendsOverlay] mimo zápas). */
    var nameWarning by mutableStateOf<NameWarning?>(null); private set

    // ── Zprávy ──
    /** Server umí zprávy / hráč souhlasil s pravidly. */
    var chatOn    by mutableStateOf(false); private set
    var chatRules by mutableStateOf(false); private set
    /** Otevřený rozhovor; null = ještě se načítá. */
    var chat      by mutableStateOf<List<ChatMessage>?>(null); private set
    /** Kolik mých zpráv server přijal a text poslední odeslané (okno podle toho smaže psaný text). */
    var chatAccepted by mutableStateOf(0); private set
    var chatSending = ""; private set
    val unread get() = if (chatOn) friends.sumOf { it.unread } else 0
    private var demoChat: List<ChatMessage>? = null   // jen ukázka vzhledu
    private var chatWith = 0
    /** Hráč je v zápase nebo v síni soubojů: bubliny jen podle nastavení, výzvy z rozhovoru nejdou. */
    var inMatch by mutableStateOf(false); private set
    /** Online je zrovna můj tah – rozhovor na to upozorní, hodiny běží dál. */
    var myTurn by mutableStateOf(false)

    /** Koho právě vyzývám (výběr režimu a balíčku, kreslí [FriendsOverlay]). */
    var inviting by mutableStateOf<Friend?>(null)

    /** S kým je otevřený rozhovor (kreslí ho [FriendsOverlay] nad jakoukoli obrazovkou); 0 = s nikým. */
    var talkTo by mutableStateOf(0); private set
    fun talk(code: Int) { talkTo = code; picking = false; bubbles = bubbles.filter { it.code != code } }

    /** Otevřený seznam přátel pro psaní ze zápasu. */
    var picking by mutableStateOf(false)
    /** Tlačítko zpráv v zápase: jediný rozhovor s novou zprávou otevře rovnou, jinak dá vybrat. */
    fun openFromMatch() { friends.singleOrNull { it.unread > 0 }?.let { talk(it.code) } ?: run { picking = true } }

    /** Nové zprávy, nejnovější poslední; víc než [BUBBLES] se jich najednou neukáže. */
    var bubbles by mutableStateOf<List<ChatBubble>>(emptyList()); private set
    private var bubbleId = 0
    fun dropBubble(id: Int) { bubbles = bubbles.filter { it.id != id } }
    private fun bubble(code: Int, text: String) {
        val f = friends.firstOrNull { it.code == code }
        bubbles = (bubbles + ChatBubble(++bubbleId, code, f?.name ?: "#$code", f?.avatar ?: "player_icon_1", text)).takeLast(BUBBLES)
    }

    fun openChat(code: Int) { chatWith = code; chat = demoChat; say("CHAT_OPEN", "code" to code) }
    fun closeChat() { chatWith = 0; chat = null }
    fun agreeChatRules() { say("CHAT_RULES") }
    /** [reason] = kód důvodu, který zná server (Chat.js, REASONS). */
    fun reportChat(reason: String) { say("CHAT_REPORT", "code" to chatWith, "reason" to reason) }
    fun sendChat(text: String) {
        chatSending = text
        if (!say("CHAT_SEND", "code" to chatWith, "text" to text)) tell(LanguageManager.currentStrings.frOffline)
    }

    private const val TAG = "Friends"
    private const val BUBBLES = 3
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val http  = OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).connectTimeout(8, TimeUnit.SECONDS).build()
    private var app: Context? = null
    private var ws: WebSocket? = null
    private var gen = 0          // starší spojení už nesmí nic měnit
    private var wait = 0L        // rozestup dalšího pokusu
    private var visible = false
    private var busy = false
    private var shownAs = ""     // jméno a obrázek, se kterými jsme připojení
    private var noteJob: Job? = null

    /** Hra je na obrazovce / odešla z ní. */
    fun setVisible(context: Context, on: Boolean) {
        app = context.applicationContext
        visible = on
        if (on) refresh() else close()
    }

    /** Připojí se, když může a ještě není; po změně jména nebo obrázku znovu. */
    fun refresh() {
        val p = PlayerProfileManager.profile
        if (!visible || p == null || !CloudSave.onlineAllowed) { close(); return }
        val me = "${p.name}|${p.avatar}|${p.level}"
        if (ws != null && me == shownAs) return
        close()
        shownAs = me
        wait = 0
        dial()
    }

    /** Hráč otevřel přátele: po odmítnutí to zkus znovu (ban mohl mezitím skončit). */
    fun retry() {
        if (problem.isEmpty()) return
        close(); shownAs = ""
        refresh()
    }

    /** [offline] = hraje offline zápas: přátelé to vidí a výzvy nechodí; [online] = je v síni soubojů, o té server ví sám. */
    fun setPlaying(offline: Boolean, online: Boolean) {
        inMatch = offline || online
        if (!inMatch) picking = false
        if (inMatch && !GameSettings.matchChat) bubbles = emptyList()
        if (busy == offline) return
        busy = offline
        say("FRIENDS_STATUS", "busy" to offline, "show" to GameSettings.showAs)
    }

    /** Jak se ukážu přátelům: "online", "dnd", "offline". Bez spojení se pošle při připojení. */
    fun showAs(value: String) {
        GameSettings.updateShowAs(value)
        if (value == "dnd") bubbles = emptyList()
        say("FRIENDS_STATUS", "busy" to busy, "show" to value)
        val s = LanguageManager.currentStrings
        tell(when (value) { "dnd" -> s.frAsDndHint; "offline" -> s.frAsOfflineHint; else -> s.frAsOnlineHint })
    }

    fun act(action: String, code: Int) = act(action, code.toString())
    fun act(action: String, code: String) { if (!say("FRIEND", "action" to action, "code" to code)) tell(LanguageManager.currentStrings.frOffline) }

    fun invite(f: Friend, superRandom: Boolean) { say("INVITE", "code" to f.code.toString(), "mode" to if (superRandom) "super_random" else "normal") }
    fun cancelInvite() { outgoing?.let { say("INVITE_CANCEL", "id" to it.id) }; outgoing = null }
    fun answer(accept: Boolean) { incoming?.let { say("INVITE_ANSWER", "id" to it.id, "accept" to accept) }; incoming = null }
    fun roomTaken() { room = null }

    /** Hráč varování přečetl; [newName] = vybral si jinou přezdívku, null = nechá si náhodnou. */
    fun nameWarningRead(newName: String?) {
        val w = nameWarning ?: return
        say("RENAME_OK", "at" to w.at)
        nameWarning = null
        if (newName != null && PlayerProfileManager.rename(newName)) refresh()
    }
    private fun renamed(m: JSONObject) {
        m.optString("name").takeIf { it.isNotEmpty() }?.let { PlayerProfileManager.rename(it) }
        nameWarning = m.optJSONObject("warn")?.let { NameWarning(it.optLong("at"), it.optString("old"), it.optString("name"), it.optString("reason")) }   // bez varování (i jiný účet) zmizí
    }

    fun tell(text: String) {
        note = text
        noteJob?.cancel()
        noteJob = scope.launch { delay(4000); note = "" }
    }

    private fun say(type: String, vararg fields: Pair<String, Any>): Boolean =
        connected && ws?.send(JSONObject().put("type", type).apply { fields.forEach { (k, v) -> put(k, v) } }.toString()) == true

    private fun close() {
        gen++
        ws?.close(1000, null)
        ws = null
        connected = false; incoming = null; outgoing = null; problem = ""
    }

    private fun dial() {
        val my = ++gen
        val context = app ?: return
        ws = null
        scope.launch {
            if (wait > 0) delay(wait)
            if (my != gen) return@launch
            val auth = ServerAuth.fields()
            if (my != gen) return@launch
            val p = PlayerProfileManager.profile ?: return@launch
            val hello = JSONObject().put("type", "FRIENDS_JOIN").put("name", p.name).put("avatar", p.avatar).put("level", p.level)
                .put("deviceId", onlineDeviceId(context)).put("busy", busy).put("show", GameSettings.showAs)
            auth.forEach { (k, v) -> hello.put(k, v) }
            ws = http.newWebSocket(Request.Builder().url(lobbyWsUrl).build(), object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) { webSocket.send(hello.toString()) }
                override fun onMessage(webSocket: WebSocket, text: String) {
                    val json = runCatching { JSONObject(text) }.getOrNull() ?: return
                    scope.launch { if (my == gen) receive(json) }
                }
                // 1000 = server spojení ukončil záměrně (stejný účet na jiném zařízení) → sám se nevracej
                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(1000, null)
                    scope.launch { if (my == gen) { if (code == 1000) refused(LanguageManager.currentStrings.mpReplaced) else lost(retry = true) } }
                }
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    scope.launch { if (my == gen) lost(retry = true) }
                }
            })
        }
    }

    private fun lost(retry: Boolean) {
        connected = false; incoming = null; outgoing = null
        if (!retry) { gen++; return }   // ws zůstane → refresh() ho neotevře, dokud se hra znovu neukáže
        wait = (wait * 2).coerceIn(3_000L, 60_000L)
        dial()
    }

    /** Server nás odmítl nebo vyhodil: řekni proč. Seznam zmizí, jinak by v menu svítil starý počet přátel. */
    private fun refused(why: String) {
        val was = connected
        lost(retry = false)
        problem = why
        friends = emptyList(); requests = emptyList(); blocked = emptyList()
        talk(0); picking = false; inviting = null; bubbles = emptyList()
        if (was) tell(why)
    }

    private fun receive(m: JSONObject) {
        val s = LanguageManager.currentStrings
        when (m.optString("type")) {
            "FRIENDS_OK" -> {
                ServerAuth.remember(m); connected = true; problem = ""; wait = 0
                chatOn = m.optBoolean("chat"); chatRules = m.optBoolean("chatRules")
                if (chatWith != 0) say("CHAT_OPEN", "code" to chatWith)   // po výpadku spojení
                renamed(m)
            }
            "RENAMED" -> renamed(m)
            "CHAT_RULES_OK" -> chatRules = true
            "CHAT" -> if (m.optInt("code") == chatWith) chat = m.optJSONArray("messages")?.let { a -> List(a.length()) { a.getJSONObject(it).message() } }.orEmpty()
            "CHAT_MSG" -> {
                val code = m.optInt("code")
                val msg = m.optJSONObject("message")?.message() ?: return
                if (msg.mine) chatAccepted++
                if (code == chatWith) {
                    chat = (chat.orEmpty().filter { it.n != msg.n } + msg).sortedBy { it.n }
                    if (!msg.mine) say("CHAT_READ", "code" to code)
                } else if (!msg.mine && GameSettings.showAs != "dnd" && (!inMatch || GameSettings.matchChat)) {
                    SoundManager.playMenuTap()
                    bubble(code, msg.shown())
                }
            }
            "CHAT_NOTE" -> when (m.optString("note")) {
                "RULES"       -> chatRules = false
                "SLOW"        -> tell(s.chatSlow)
                "REPORTED"    -> tell(s.chatReported)
                "NOTHING"     -> tell(s.chatNothing)
                "NOT_FRIENDS" -> tell(s.chatGone)
            }
            "FRIENDS" -> {
                myCode   = m.optInt("code")
                friends  = m.people("friends"); requests = m.people("requests"); blocked = m.people("blocked")
                PlayerProfileManager.profile?.let { if (myCode > 0 && it.code != myCode) PlayerProfileManager.save(it.copy(code = myCode)) }
            }
            "FRIEND_NOTE" -> when (m.optString("note")) {
                "SENT"      -> tell(s.frSent)
                "ADDED"     -> tell(s.frAdded)
                "ALREADY"   -> tell(s.frAlready)
                "NOT_FOUND" -> tell(s.frNotFound)
                "SELF"      -> tell(s.frSelf)
                "FULL"      -> tell(s.frFull)
                "SLOW"      -> tell(s.frSlow)
            }
            "INVITE"      -> incoming = invite(m, "from")
            "INVITE_SENT" -> outgoing = invite(m, "to")
            "INVITE_END"  -> {
                val id = m.optString("id")
                if (incoming?.id == id) incoming = null
                val mine = id.isEmpty() || outgoing?.id == id
                if (outgoing?.id == id) outgoing = null
                if (mine) when (m.optString("reason")) {
                    "DECLINED"    -> tell(s.frDeclined)
                    "EXPIRED"     -> tell(s.frExpired)
                    "BUSY"        -> tell(s.frBusy)
                    "OFFLINE"     -> tell(s.frGone)
                    "MAINTENANCE" -> tell(s.frMaintenance)
                }
            }
            "ROOM_READY" -> { talk(0); picking = false; inviting = null; incoming = null; outgoing = null; room = FriendRoom(m.optString("room"), m.optString("mode") == "super_random") }
            "ERROR" -> {
                val code = m.optString("code")
                Log.w(TAG, "Server: $code")
                if (code.startsWith("AUTH_")) ServerAuth.forget()
                val retry = code.startsWith("AUTH_")
                ws?.cancel()
                if (retry) lost(true) else refused(m.optString("msg").ifEmpty { s.frOffline })
            }
        }
    }

    private fun invite(m: JSONObject, key: String): MatchInvite? = m.optJSONObject(key)?.let {
        MatchInvite(m.optString("id"), it.person(), m.optString("mode") == "super_random", SystemClock.elapsedRealtime() + m.optLong("ttlMs", 30_000L))
    }

    private fun JSONObject.people(key: String): List<Friend> = optJSONArray(key)?.let { a -> List(a.length()) { a.getJSONObject(it).person() } }.orEmpty()

    private fun JSONObject.person() = Friend(
        code = optInt("code"), name = optString("name"), avatar = optString("avatar", "player_icon_1"), level = optInt("level", 1),
        status = when (optString("status")) { "online" -> if (optBoolean("dnd")) FriendStatus.DND else FriendStatus.ONLINE; "playing" -> FriendStatus.PLAYING; else -> FriendStatus.OFFLINE },
        lastSeen = optLong("lastSeen"), unread = optInt("unread")
    )

    private fun JSONObject.message() = ChatMessage(optInt("n"), optBoolean("mine"), optLong("at"), optString("text"), optString("raw").ifEmpty { optString("text") })

    /** Ukázka pro kontrolu vzhledu v testovacím sestavení (friendsDemo). */
    internal fun demo(withInvite: Boolean, withBubbles: Boolean = false, withChat: Boolean = false) {
        fun f(c: Int, n: String, a: Int, l: Int, st: FriendStatus, days: Int) = Friend(c, n, "player_icon_$a", l, st, System.currentTimeMillis() - days * 86_400_000L)
        gen++; connected = true; myCode = 4821
        friends = listOf(f(2194, "Tynulina", 3, 14, FriendStatus.ONLINE, 0), f(6630, "TabScr", 12, 9, FriendStatus.PLAYING, 0), f(9017, "Naha", 5, 3, FriendStatus.OFFLINE, 2),
            f(3358, "Temný mág Dominoru", 9, 31, FriendStatus.OFFLINE, 5), f(5542, "S8", 2, 1, FriendStatus.OFFLINE, 40), f(7711, "Klo", 7, 1, FriendStatus.OFFLINE, 60))
        requests = listOf(f(7305, "Šestnáctiznakové", 7, 2, FriendStatus.OFFLINE, 0))
        if (withBubbles) {
            bubble(2194, "Ahoj, dáme večer partii?"); bubble(3358, "Konečně jsem porazil Ocelového strážce, ale stálo mě to skoro celý balíček a dvě hodiny života.")
            bubble(2194, "Jsem tu do deseti.")
        }
        if (withChat) {
            var at = System.currentTimeMillis() - 3_600_000L; var n = 0
            fun m(mine: Boolean, text: String, gap: Long = 20_000L) = ChatMessage(++n, mine, run { at += gap; at }, text)
            chatRules = true; talkTo = 2194
            demoChat = listOf(m(false, "Ahoj!"), m(false, "Dáme večer partii?"), m(true, "Jo, tak v osm.", 400_000L), m(true, "Ale vezmi si jiný balíček než minule, na ty krysy už se nemůžu ani podívat. Nebo aspoň beze zbraní v první pětce."),
                m(false, "Ok", 500_000L), m(false, "Zkouším teď Poslední svého rodu. Je pomalý, ale když se dostane do pozdní hry, tak ho skoro nejde zastavit."), m(true, "Uvidíme.", 700_000L))
        }
        if (withInvite) incoming = MatchInvite("x", friends[0], false, SystemClock.elapsedRealtime() + 30_000)
    }
}
