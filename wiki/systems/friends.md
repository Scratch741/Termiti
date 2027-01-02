# Friends and invitations

Approved design: `design/pratele/navrh.html`. Works only with verified accounts ([[systems/online-accounts]]); players are addressed by code (`#4821`), account ids never leave the server.

## Two connections
- **Lobby** (`OnlineLobbyViewModel`): queue and matches, open only in Multiplayer.
- **Friends** (`FriendsLink` in `Friends.kt`): open while the game is on screen, so an invitation reaches the main menu. Same `/lobby` address, first message `FRIENDS_JOIN`. On the server it is in `watchers`, not in `players`.
- Both prove the account through `ServerAuth` (Google code once, then the server pass, in memory only).

## Messages
- To server: `FRIENDS_JOIN`, `FRIENDS_STATUS {busy}`, `FRIEND {action, code}` (add, accept, decline, remove, block, unblock), `INVITE {code, mode}`, `INVITE_CANCEL`, `INVITE_ANSWER {id, accept}`.
- To app: `FRIENDS_OK {auth}`, `FRIENDS` (whole list, changes are grouped for 250 ms), `FRIEND_NOTE {note}`, `INVITE_SENT`, `INVITE`, `INVITE_END {reason}`, `ROOM_READY {room, mode}`.

## Invitation to match
1. Only an online friend who is not playing or searching can be invited. One outgoing and one incoming invitation per player, valid 30 s.
2. After acceptance both get `ROOM_READY`, enter the lobby and send `QUEUE_JOIN {room}` with their deck.
3. The server starts the match when both are in (`startMatch(..., friendly = true)`, random side). After 45 s, or when one leaves, the other gets `ROOM_GONE`.
4. A friendly match does not change rating. Since 2027-01-01 it also gives no XP, gold, quest progress or statistics, so two players cannot farm each other.

## Status
- playing = online match, or offline match (`busy` from the app: game, campaign fight, roguelike); online = game on screen; offline = the rest, with last seen date.

## Rules and limits
- 100 friends, 50 requests, 20 friend actions per minute. Adding someone who already asked me makes us friends at once.
- A blocked player is not told; their request looks sent. Blocking also removes the friendship.
- Data: `data/friends.json` (with `.bak`), not in git.

## Checking the look
Test build: `adb shell am start -n com.example.termiti.debug/com.example.termiti.MainActivity --ei friendsDemo 1` (list) `2` (with an invitation), `3` (menu badges) or `4` (menu with message bubbles).

## Messages between friends (2027-01-01)
- Only friends, free text, 200 characters. Opened by the message button in the friends list; the red stone = unread, in the menu it is added to waiting requests.
- To server: `CHAT_RULES` (consent), `CHAT_OPEN`, `CHAT_READ`, `CHAT_REPORT {code}`, `CHAT_SEND {code, text}`. To app: `CHAT_RULES_OK`, `CHAT {code, messages}`, `CHAT_MSG {code, message {n, mine, at, text}}`, `CHAT_NOTE {code, note}` (RULES, SLOW, NOT_FRIENDS, REPORTED, NOTHING). `FRIENDS_OK` has `chat` and `chatRules`, each friend has `unread`.
- The server refuses a message without rules consent, more than 8 messages in 15 s, and anything between non-friends (so also after blocking). Swear words (same list as nicknames) become asterisks.
- Storage: `data/chat.json`, last 50 messages, at most 30 days, written within 2 s and on service stop. Reports with a copy of the conversation: `data/reports.json`, 90 days, admin page "Nahlášené rozhovory" (ban or done). Both are in the backup of `zaloha.sh`.
- **Mature language filter** (Settings, on by default, `GameSettings.matureFilter`): the server sends `text` with asterisks and `raw` (original wording) only when they differ; the app picks (`ChatMessage.shown`), so switching applies at once to loaded messages. Older app versions always see asterisks. Messages stored before this change have no `raw`. Reports keep the original wording. Nicknames are always checked by the server.
- **Refused connection** (`FriendsLink.problem`): after `ERROR` (e.g. `BANNED` with end date and reason) or close code 1000 (same account elsewhere) the friends screen shows the reason instead of "connecting"; the list is cleared, no automatic reconnect, opening the friends screen tries again.
- **Report reason**: the player picks one of six reasons (`Chat.js` `REASONS`, buttons in `ChatScreen.kt`); the admin page shows it and prefills the ban reason.
- **Appear as** online / do not disturb / offline (`show`: `online`, `dnd`, `offline`; stored in `players.json`, chosen on the friends screen, remembered per phone). `dnd`: list entry has `status: online, dnd: true`, no invites (BUSY), no message bubbles. `offline`: friends see offline and a frozen `lastSeen`, even during a match; the player can still play, write and challenge friends.
- Messages are not end-to-end encrypted: whoever runs the server can read the file. The rules shown to the player say they are stored and that a reported conversation is read. **The privacy policy must mention it.**
- A new message shows as a bubble at the bottom left (rewards use the bottom right): portrait, name, two lines. At most 3, newest at the bottom, each gone after 8 s or by ×. A tap opens the conversation over any screen (`FriendsLink.talkTo`, drawn by `FriendsOverlay`). While a conversation is open, bubbles wait until it is closed.
- Invitation windows (choosing the mode, waiting, received) have a deck button (`DeckRow`) that opens the same six-deck picker as the duel hall (`DeckPickerOverlay`, only complete decks). It changes the active deck; inside Multiplayer also the deck picked in the hall.
- **During a match** (offline and online) at most two bubbles appear under the player's portrait, so they never cover the castle numbers or the hand. Settings → „Zprávy během hry“ (`GameSettings.matchChat`) turns them off; the red number of unread messages on the message button stays.
- The round message button at the bottom left of the battlefield opens the only conversation with a new message, otherwise a list of friends (`ChatPicker`). It is hidden without friends or when the server has no chat. Online the conversation shows „Jsi na tahu“, because the clock keeps running. No invitations from a conversation during a match.
- Quick messages for the opponent (GG…) are not chat: online, tap your own portrait (`EmotePanel`), which also holds muting and your statistics.
- The panel shrinks above the keyboard (`windowSoftInputMode=adjustResize`, `WindowInsets.ime`).
