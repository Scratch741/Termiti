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
4. A friendly match does not change rating. The app pays the offline reward (`recordGameResult(online = false)`).

## Status
- playing = online match, or offline match (`busy` from the app: game, campaign fight, roguelike); online = game on screen; offline = the rest, with last seen date.

## Rules and limits
- 100 friends, 50 requests, 20 friend actions per minute. Adding someone who already asked me makes us friends at once.
- A blocked player is not told; their request looks sent. Blocking also removes the friendship.
- Data: `data/friends.json` (with `.bak`), not in git.

## Checking the look
Test build: `adb shell am start -n com.example.termiti.debug/com.example.termiti.MainActivity --ei friendsDemo 1` (list) or `2` (with an invitation).

## Later
Encrypted connection (domain), then chat between friends with reporting and rules consent.
