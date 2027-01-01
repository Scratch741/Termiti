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
