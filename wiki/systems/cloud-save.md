# Cloud save (Play Games)

> Backup of the player's progress in their Google account; the first sign-in on each phone is mandatory, after that the game is fully playable offline.

**Status:** in code since 0.12.5 (2026-12-31) · sign-in, upload and restore after reinstall verified on a phone with the Google Play build

## How it works
- `TermitiApp` initialises Play Games, `CloudSave.sync` runs on resume, on pause and on return to the menu (at most once a minute there).
- The snapshot is gzipped JSON with a format number, app version, revision, time and checksum (`CloudCodec`).
- The phone remembers the last revision and content hash it synced with (`termiti_cloud` preferences, per Google account).

| Situation | Result |
|---|---|
| no backup yet | upload |
| the backup was made by this phone, progress moved on | upload |
| new phone, another account, or another phone played meanwhile | the player chooses |
| same content | nothing |
| backup damaged or from a newer app version | not used, not overwritten |

- Using the backup rewrites the preferences and restarts the game. The progress not chosen is kept in `zaloha_nepouzita.bin`.
- Quests: the boot clock is not backed up, so a new phone decides the new day by the calendar.

## Testers: three separate lists
Until everything is published, each tester must be on all of them.
1. Play Console, internal testing: may install the game.
2. Play Console, Play Games Services testers: may sign in. Missing or not yet propagated (up to a few hours) = `NOT_FOUND` / "Unable to load player" in logcat, and the game stays signed out.
3. Google Cloud, OAuth consent screen test users: may authorise the game.

The player also needs a gamer profile (Play Store, You tab).

## Not done yet
- Nickname bound to the account and server verification of the player (needs a "game server" credential and a server deploy).
- Encrypted connection to the server.
- DEBUG tab is still visible in the Play build; hide it before the closed test.

## Mandatory first sign-in (2027-01-01)
- `SignInGate` (OnlineMpScreen.kt) replaces the whole game until `CloudSave.registered`. It closes after the first sync, so a player with a backup is offered it before creating a new profile.
- The mark is a file in `noBackupFilesDir`: Android backup does not carry it over, so a new phone signs in again. Signing out later does not lock the game.
- No internet on the very first start = the player cannot continue. Test builds have no gate; preview with `--ei cloudDemo 4`.
- Play Console: the "App access" form has to say that a Google sign-in is required.
