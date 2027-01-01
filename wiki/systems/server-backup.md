# Server backup and failover

Two Oracle servers in the same region. Script: `server/zaloha.sh`, installed as `darkmage-zaloha`.

| Role | Host | Domain | IP |
|---|---|---|---|
| main (`hlavni`) | `vnic-main` | `darkmage-game.duckdns.org` | 138.2.136.49 |
| backup (`zaloha`) | `vnic-test` | `darkmage-backup.duckdns.org` | 132.145.250.229 |

## How it works

- The backup server pulls player data over SSH every 5 minutes (`darkmage-zaloha.timer`). Its key may only run `posli` on the main server: no shell, no forwarding.
- Copied: ratings, players, friends, bans, seasons, test devices. **Never copied:** `google_secret.txt`, `pass_key.txt`, `admin_key.txt`, logs.
- Damaged data, or data where more than half of the accounts disappeared, is refused and the previous copy stays. 14 daily archives are kept in `/var/lib/darkmage-zaloha/denni`.
- `darkmage-hlidac.timer` asks the main machine every minute (by IP, so DNS does not matter); after 3 failures it sends one message through ntfy, another one when the server is back, and one when the copies fail for 30 minutes. The ntfy topic is random and secret (`/var/lib/darkmage-zaloha/nastaveni`).
- Switching is manual on purpose: an automatic switch could leave both servers running and split the ratings.

## Setup

1. Both servers: `sudo bash server/zaloha.sh priprav hlavni|zaloha <IP of the other one>`; each prints a `pust` command for the other server.
2. Backup server: put the Google client secret into `/var/lib/darkmage-zaloha/google_secret.txt` (mode 600, used only during a takeover).
3. Backup server: `sudo darkmage-zaloha zapni`.

## The main server is down

1. Backup server: `sudo darkmage-zaloha prevezmi` (type ANO).
2. DuckDNS: set `darkmage-game` to 132.145.250.229. The script waits for the change and gets the certificate.

Running games are lost, results are at most 5 minutes old. App versions before 0.12.9 connect to the main IP directly, they cannot be switched.

## Return to the main server

1. Backup: `sudo darkmage-zaloha predej` (stops the game).
2. Main: `sudo darkmage-zaloha prevezmi`, then DuckDNS `darkmage-game` back to 138.2.136.49.
3. Backup: `sudo darkmage-zaloha zpet`.

A planned swap starts with `predej` on the main server and continues as in an outage. `sudo darkmage-zaloha stav` shows the age of the copy.

## Daily copy on Google Drive

The backup server uploads one encrypted archive a day (`darkmage-disk.timer`, command `nahraj`): `darkmage-YYYY-MM-DD-HHMM.tgz.gpg` in the folder `darkmage-zaloha`, kept for 30 days. It contains the same files as the other copies, so never the server keys. It is encrypted with GPG (AES-256) before it leaves the server. A failed upload, or a copy older than 2 hours, sends an ntfy message. Nothing is uploaded while the backup server runs the game after a takeover.

Setup (once, on the backup server):

1. Google Cloud, with the account whose Drive will hold the copies: new project, enable **Google Drive API**, consent screen External, **Publish app** (in Testing the sign-in expires after 7 days), OAuth client of type **Desktop app**. The own client is required, the shared one in rclone is being retired ([rclone docs](https://rclone.org/drive/)).
2. Backup server: install rclone (`curl https://rclone.org/install.sh | sudo bash`; without the `sudo -v` from the rclone site, it asks for a password the Oracle `ubuntu` user does not have), the Ubuntu package is too old.
3. Connect with the tunnel `ssh -L 53682:localhost:53682 …` and run `sudo darkmage-zaloha disk`. It asks for the client ID and secret, prints a sign-in link for the browser on the PC, and then shows the archive password once: keep it in a password manager, without it the copies cannot be opened.

Expired sign-in (7 days in Testing, also once after **Publish app**): connect with the tunnel, run `sudo darkmage-zaloha disk` again and answer ANO. The client ID, secret and archive password stay. A failed upload is reported through ntfy.

The scope is `drive.file`: the server sees only the files it uploaded itself. Restore: download the file, `sudo darkmage-zaloha obnov <file>` unpacks it into a new folder and checks it (without the server: `gpg -d`). It does not touch the running game.

The privacy policy (`/soukromi`, `server/game/Privacy.js`) mentions these copies. **Publish app** needs a homepage and a privacy policy URL on the Branding page: `https://darkmage-game.duckdns.org` and `https://darkmage-game.duckdns.org/soukromi`, authorized domain `darkmage-game.duckdns.org`. Until then the app can run in Testing with the account added as a test user, the sign-in lasts 7 days.

## Open items (2027-01-01)

- [ ] Public e-mail for the game (the user will create it) → `CONTACT` in `server/game/Privacy.js` → deploy → **Publish app** → sign in again. The current Drive sign-in expires around **2027-01-08**.
- [ ] Try restoring a copy from Google Drive.
- [ ] Real failover rehearsal (about 15 minutes).
- [ ] Copy of the signing keystore outside the PC.
