#!/bin/bash
# Záloha dat hráčů na druhý server, hlídání hlavního serveru a převzetí provozu při výpadku.
# Postup krok za krokem: wiki/systems/server-backup.md
#
#   priprav <hlavni|zaloha> <IP druhého serveru>   první nastavení, spustit na obou serverech (vypíše veřejný klíč)
#   pust "<veřejný klíč druhého serveru>"          dovolí druhému serveru číst data (nic jiného)
#   zapni                 na záložním: kopie každých 5 minut a hlídání každou minutu
#   disk                  na záložním: nastaví denní šifrovanou kopii na Google Drive
#   obnov <soubor.gpg>    rozšifruje zálohu staženou z Google Drive
#   stav                  stáří zálohy, počty hráčů, co běží
#   prevezmi              tenhle server se stane hlavním: vezme nejnovější data a spustí s nimi hru
#   predej                zastaví hru, ať druhý server převezme poslední data
#   zpet                  tenhle server je zase jen záložní
#   stahni, hlidej, posli, nahraj spouští časovače a druhý server
set -euo pipefail

DOMENA=darkmage-game.duckdns.org
APP="${APP:-/opt/darkmage-server}"
DOMOV="${DOMOV:-/var/lib/darkmage-zaloha}"
PROGRAM="${PROGRAM:-/usr/local/bin/darkmage-zaloha}"
CADDY="${CADDY:-/etc/caddy/Caddyfile}"
UNITY="${UNITY:-/etc/systemd/system}"
SLUZBA=darkmage-lobby
UZIVATEL="${UZIVATEL:-zaloha}"
# Jen data hráčů. Klíče (google_secret, pass_key, admin_key) server nikdy neopustí.
SOUBORY=(ratings.json ratings.json.bak players.json players.json.bak friends.json friends.json.bak chat.json chat.json.bak reports.json reports.json.bak bans.json season.json seasons test_devices.txt)
DNI=14          # kolik denních záloh zůstane
DNI_DISK=30     # a kolik dní zůstanou na Google Drive
DISK="${DISK:-disk:darkmage-zaloha}"
STARA=86400     # starší data se převzít nenechají (s)

konec() { echo "CHYBA: $*" >&2; exit 1; }
spravce() { [ "${BEZ_ROOT:-}" = 1 ] || [ "$(id -u)" = 0 ] || konec "spusť přes sudo"; }
nacti() { [ -f "$DOMOV/nastaveni" ] || konec "nejdřív spusť: priprav"; . "$DOMOV/nastaveni"; ROLE="$(cat "$DOMOV/role")"; }
role() { echo "$1" > "$DOMOV/role"; chmod 644 "$DOMOV/role"; }
ano() { local o; read -r -p "$1 Napiš ANO: " o; [ "$o" = ANO ] || konec "nic se nezměnilo"; }

# Zkontroluje složku s daty; vypíše počet účtů
zkontroluj() {
  node -e '
    const fs=require("fs"),p=require("path"),d=process.argv[1];
    const o=f=>{const x=JSON.parse(fs.readFileSync(p.join(d,f),"utf8"));if(!x||typeof x!=="object")throw Error(f);return x};
    o("ratings.json"); const n=Object.keys(o("players.json")).length;
    for(const f of ["friends.json","bans.json","season.json"]) if(fs.existsSync(p.join(d,f))) o(f);
    console.log(n)' "$1"
}

# Zabalí data ze složky $1 na výstup
zabal() {
  local f mam=()
  for f in "${SOUBORY[@]}"; do [ -r "$1/$f" ] && mam+=("$f"); done
  [ ${#mam[@]} -gt 0 ] || konec "v $1 nejsou žádná data"
  tar -czf - -C "$1" "${mam[@]}"
}

# Vymění data ve složce hry za data ze složky $1 (klíče ve složce zůstanou)
vymen() {
  local f
  for f in "${SOUBORY[@]}"; do rm -rf "${APP:?}/data/$f"; [ ! -e "$1/$f" ] || cp -r "$1/$f" "$APP/data/$f"; done
  chown -R nobody:nogroup "$APP/data"
}

posli() {
  nacti
  [ "$ROLE" != zaloha ] || konec "tenhle server je záložní, jeho data nejsou ostrá"
  zabal "$APP/data"
}

stahni() {
  nacti
  local nove="$DOMOV/nove" n stare=0 den
  rm -rf "$nove"; mkdir -p "$nove" "$DOMOV/denni"
  ssh -i "$DOMOV/.ssh/id_ed25519" -o BatchMode=yes -o ConnectTimeout=15 -o ServerAliveInterval=10 -o ServerAliveCountMax=3 \
      -o StrictHostKeyChecking=accept-new "$UZIVATEL@$DRUHY" data > "$nove.tgz" || { echo "Data se nepodařilo stáhnout." >&2; return 1; }
  tar -xzf "$nove.tgz" -C "$nove" --no-same-owner || { echo "Stažený soubor je poškozený." >&2; return 1; }
  n="$(zkontroluj "$nove")" || { echo "Stažená data jsou poškozená, nechávám předchozí zálohu." >&2; return 1; }
  [ ! -d "$DOMOV/aktualni" ] || stare="$(zkontroluj "$DOMOV/aktualni" || echo 0)"
  # Účty nikdy neubývají; kdyby jich najednou chyběla polovina, je chyba na druhém serveru a dobrou zálohu nepřepíšeme
  if [ "$stare" -ge 4 ] && [ $((n * 2)) -lt "$stare" ]; then echo "Podezřelá data: $n účtů místo $stare. Nechávám předchozí zálohu." >&2; return 1; fi
  rm -rf "$DOMOV/minule"; [ ! -d "$DOMOV/aktualni" ] || mv "$DOMOV/aktualni" "$DOMOV/minule"
  mv "$nove" "$DOMOV/aktualni"; date +%s > "$DOMOV/cas"
  den="$DOMOV/denni/$(date +%F).tgz"; [ -f "$den" ] || cp "$nove.tgz" "$den"
  rm -f "$nove.tgz"
  ls -1 "$DOMOV/denni"/*.tgz | sort -r | tail -n +$((DNI + 1)) | while read -r f; do rm -f "$f"; done
  echo "Záloha je hotová: $n účtů."
}

stari() { [ -f "$DOMOV/cas" ] && echo $(( $(date +%s) - $(cat "$DOMOV/cas") )) || echo 999999999; }

# Ptá se přímo stroje $1, ať domena ukazuje kamkoli
odpovida() { curl -fsS -m 10 -o /dev/null --resolve "$DOMENA:443:$1" "https://$DOMENA/time" 2>/dev/null; }

zprava() { echo "ZPRÁVA: $1"; curl -fsS -m 15 -o /dev/null -d "$1" "https://ntfy.sh/$KANAL" || echo "Zprávu se nepodařilo odeslat." >&2; }

hlidej() {
  nacti
  local chyby=0
  [ ! -f "$DOMOV/chyby" ] || chyby="$(cat "$DOMOV/chyby")"
  if odpovida "$DRUHY"; then
    [ "$chyby" -lt 3 ] || zprava "Hlavní server zase odpovídá."
    chyby=0
  else
    chyby=$((chyby + 1))
    [ "$chyby" != 3 ] || zprava "Hlavní server 3 minuty neodpovídá. Záloha je stará $(( $(stari) / 60 )) min."
  fi
  echo "$chyby" > "$DOMOV/chyby"
  # Zálohu hlídáme, jen když hlavní server běží a tenhle je pořád záložní
  if [ "$ROLE" = zaloha ] && [ "$chyby" = 0 ]; then
    if [ "$(stari)" -gt 1800 ]; then
      [ -f "$DOMOV/stara" ] || { touch "$DOMOV/stara"; zprava "Záloha dat se přes půl hodiny nepovedla."; }
    elif [ -f "$DOMOV/stara" ]; then rm -f "$DOMOV/stara"; zprava "Záloha dat zase funguje."; fi
  fi
}

disk() { rclone --config "$DOMOV/rclone.conf" --contimeout 20s --timeout 60s --retries 3 "$@"; }

# Denní kopie na Google Drive. Archiv se zašifruje tady, Google vidí jen nečitelný soubor.
nahraj() {
  nacti
  [ -s "$DOMOV/rclone.conf" ] && [ -s "$DOMOV/heslo_disk" ] || konec "nejdřív spusť: disk"
  # Po převzetí provozu se zálohy nestahují, proto se kopíruje jen čerstvá kopie ze záložního serveru
  [ "$ROLE" = zaloha ] || { echo "Tenhle server teď není záložní, nic se nekopíruje."; return 0; }
  local jmeno soubor="$DOMOV/disk.gpg" chyba=""
  jmeno="darkmage-$(date +%F-%H%M).tgz.gpg"
  if [ "$(stari)" -gt 7200 ]; then chyba="poslední záloha ze serveru je starší než 2 hodiny"
  elif ! zabal "$DOMOV/aktualni" | gpg --batch --yes --pinentry-mode loopback --passphrase-file "$DOMOV/heslo_disk" --symmetric --cipher-algo AES256 -o "$soubor"; then chyba="zašifrování se nepovedlo"
  # copyto samo ověří otisk nahraného souboru
  elif ! disk copyto "$soubor" "$DISK/$jmeno"; then chyba="nahrání se nepovedlo"; fi
  rm -f "$soubor"
  if [ -n "$chyba" ]; then
    zprava "Kopie na Google Drive se nepovedla: $chyba. Když se to opakuje, přihlas se znovu: sudo darkmage-zaloha disk"; touch "$DOMOV/disk_chyba"; return 1
  fi
  date +%s > "$DOMOV/cas_disk"
  # Staré kopie se mažou, až když je nová nahraná
  disk delete --drive-use-trash=false --min-age "${DNI_DISK}d" --include 'darkmage-*.tgz.gpg' "$DISK" || echo "Staré kopie se nepodařilo smazat." >&2
  if [ -f "$DOMOV/disk_chyba" ]; then rm -f "$DOMOV/disk_chyba"; zprava "Kopie na Google Drive zase funguje."; fi
  echo "Nahráno: $jmeno"
}

disk_nastav() {
  spravce; nacti
  [ "$ROLE" = zaloha ] || konec "tohle patří jen na záložní server"
  command -v gpg >/dev/null || konec "chybí gpg: sudo apt-get install -y gnupg"
  command -v rclone >/dev/null || konec "chybí rclone, nainstaluj ho podle wiki/systems/server-backup.md"
  local id tajne odpoved=ANO vlastni="$DOMOV/rclone.conf"
  if [ ! -s "$vlastni" ]; then
    echo "Údaje z Google Cloud (klient typu Desktop app). Zůstanou jen na tomhle serveru."
    read -r -p "Client ID: " id
    [[ "$id" =~ ^[0-9]+-[a-z0-9]+\.apps\.googleusercontent\.com$ ]] || konec "tohle není Client ID"
    read -r -s -p "Client secret (při psaní není vidět): " tajne; echo
    [[ "$tajne" =~ ^[A-Za-z0-9_-]+$ ]] || konec "tohle není Client secret"
    # drive.file: program vidí jen soubory, které sám vytvořil, nic jiného na disku
    ( umask 077; printf '[disk]\ntype = drive\nclient_id = %s\nclient_secret = %s\nscope = drive.file\n' "$id" "$tajne" > "$vlastni.nove" )
  else
    # Přihlášení vyprší (v režimu Testing po 7 dnech) nebo ho uživatel zruší; Client ID a secret zůstávají
    read -r -p "Google Drive už je nastavený. Přihlásit se znovu? Napiš ANO, nebo jen Enter: " odpoved
    [ "$odpoved" != ANO ] || install -m 600 "$vlastni" "$vlastni.nove"
  fi
  if [ "$odpoved" = ANO ]; then
    echo; echo "Teď se otevře přihlášení. Odkaz, který se vypíše, otevři v prohlížeči na svém PC (přes připojení s -L 53682:localhost:53682)."
    if ! rclone --config "$vlastni.nove" config reconnect disk: --auto-confirm || ! rclone --config "$vlastni.nove" mkdir "$DISK"; then rm -f "$vlastni.nove"; konec "přihlášení ke Google Drive se nepovedlo, nic se nezměnilo"; fi
    mv "$vlastni.nove" "$vlastni"
  fi
  if [ ! -s "$DOMOV/heslo_disk" ]; then
    ( umask 077; node -p 'require("crypto").randomBytes(24).toString("base64url")' > "$DOMOV/heslo_disk" )
    echo; echo "HESLO K ZÁLOHÁM: $(cat "$DOMOV/heslo_disk")"
    echo "Ulož si ho do správce hesel. Bez něj zálohu z Google Drive nikdo neotevře, ani ty. Nikomu ho neposílej."
    ano "Máš heslo uložené?"
  fi
  chown "$UZIVATEL:" "$vlastni" "$DOMOV/heslo_disk"; chmod 600 "$vlastni" "$DOMOV/heslo_disk"
  casovac darkmage-disk nahraj 10min 24h
  systemctl daemon-reload
  systemctl start darkmage-disk.service || konec "první kopie se nepovedla, podrobnosti: journalctl -u darkmage-disk -n 20"
  systemctl enable --now darkmage-disk.timer
  echo "Hotovo. Kopie se bude nahrávat jednou za den, na disku zůstane $DNI_DISK dní."
  stav
}

# Rozšifruje zálohu z Google Drive do nové složky; do hry ji nevkládá
obnov() {
  [ -f "${1:-}" ] || konec "použití: obnov <soubor.tgz.gpg>"
  local kam; kam="$(pwd)/obnoveno-$(date +%Y%m%d-%H%M%S)"
  ( umask 077; mkdir "$kam" )
  if [ -r "$DOMOV/heslo_disk" ]; then gpg --batch --pinentry-mode loopback --passphrase-file "$DOMOV/heslo_disk" -d "$1" > "$kam/data.tgz" || konec "soubor se nepodařilo rozšifrovat"
  else gpg -d "$1" > "$kam/data.tgz" || konec "soubor se nepodařilo rozšifrovat"; fi
  tar -xzf "$kam/data.tgz" -C "$kam" --no-same-owner; rm -f "$kam/data.tgz"
  echo "V pořádku: $(zkontroluj "$kam") účtů, data jsou v $kam"
}

priprav() {
  spravce
  [[ "${1:-}" =~ ^(hlavni|zaloha)$ && "${2:-}" =~ ^[0-9]+(\.[0-9]+){3}$ ]] || konec "použití: priprav <hlavni|zaloha> <IP druhého serveru>"
  [ -f "$APP/server.js" ] || konec "na serveru není nainstalovaná hra"
  id "$UZIVATEL" &>/dev/null || useradd --system --create-home --home-dir "$DOMOV" --shell /bin/sh "$UZIVATEL"
  mkdir -p "$DOMOV/.ssh"
  [ "$(realpath "$0")" = "$(realpath -m "$PROGRAM")" ] || install -m 755 "$0" "$PROGRAM"
  [ -f "$DOMOV/.ssh/id_ed25519" ] || ssh-keygen -q -t ed25519 -N "" -C "darkmage-$1" -f "$DOMOV/.ssh/id_ed25519"
  local kanal=""; [ ! -f "$DOMOV/nastaveni" ] || kanal="$(. "$DOMOV/nastaveni"; echo "$KANAL")"
  [ -n "$kanal" ] || kanal="srv-$(node -p 'require("crypto").randomBytes(10).toString("hex")')"
  printf 'DRUHY=%s\nKANAL=%s\n' "$2" "$kanal" > "$DOMOV/nastaveni"
  role "$1"
  chown -R "$UZIVATEL:" "$DOMOV"; chmod 700 "$DOMOV/.ssh"; chmod 750 "$DOMOV"; chmod 640 "$DOMOV/nastaveni"
  echo; echo "Hotovo. Na DRUHÉM serveru spusť tenhle příkaz (klíč je veřejný, není tajný):"; echo
  echo "sudo darkmage-zaloha pust \"$(cat "$DOMOV/.ssh/id_ed25519.pub")\""
}

pust() {
  spravce; nacti
  [[ "${1:-}" =~ ^ssh-ed25519\ [A-Za-z0-9+/=]+(\ [A-Za-z0-9._-]+)?$ ]] || konec "tohle není veřejný klíč ssh-ed25519"
  # Klíč smí jediné: spustit „posli“. Terminál, přesměrování portů ani jiný příkaz nedostane.
  echo "restrict,command=\"$PROGRAM posli\" $1" > "$DOMOV/.ssh/authorized_keys"
  chown "$UZIVATEL:" "$DOMOV/.ssh/authorized_keys"; chmod 600 "$DOMOV/.ssh/authorized_keys"
  echo "Hotovo, druhý server smí číst data hráčů."
}

casovac() { # jméno, příkaz, první spuštění, interval
  printf '[Unit]\nDescription=Darkmage %s\nAfter=network-online.target\n\n[Service]\nType=oneshot\nUser=%s\nExecStart=%s %s\nTimeoutStartSec=180\n' "$2" "$UZIVATEL" "$PROGRAM" "$2" > "$UNITY/$1.service"
  printf '[Unit]\nDescription=Darkmage %s\n\n[Timer]\nOnBootSec=%s\nOnUnitInactiveSec=%s\nAccuracySec=5s\n\n[Install]\nWantedBy=timers.target\n' "$2" "$3" "$4" > "$UNITY/$1.timer"
}

zapni() {
  spravce; nacti
  [ "$ROLE" = zaloha ] || konec "tohle patří jen na záložní server"
  casovac darkmage-zaloha stahni 2min 5min
  casovac darkmage-hlidac hlidej 3min 1min
  systemctl daemon-reload
  systemctl start darkmage-zaloha.service || konec "první kopie se nepovedla, podrobnosti: journalctl -u darkmage-zaloha -n 20"
  systemctl enable --now darkmage-zaloha.timer darkmage-hlidac.timer
  zprava "Zkouška: hlídání serveru je zapnuté."
  stav
  echo; echo "Zprávy do telefonu: aplikace ntfy, odebírat téma: $KANAL"
  echo "Název tématu nikomu nedávej, kdo ho zná, zprávy uvidí."
}

stav() {
  nacti
  echo "Role:    $ROLE (druhý server $DRUHY)"
  echo "Hra:     $(systemctl is-active $SLUZBA || true)"
  echo "Kopie:   $(systemctl is-active darkmage-zaloha.timer || true), hlídání: $(systemctl is-active darkmage-hlidac.timer || true)"
  if [ -d "$DOMOV/aktualni" ]; then echo "Záloha:  $(zkontroluj "$DOMOV/aktualni") účtů, stará $(( $(stari) / 60 )) min, denních záloh: $(ls -1 "$DOMOV/denni" | wc -l)"; else echo "Záloha:  žádná"; fi
  if [ -f "$DOMOV/cas_disk" ]; then echo "Google Drive: poslední kopie před $(( ($(date +%s) - $(cat "$DOMOV/cas_disk")) / 3600 )) h"; fi
}

prevezmi() {
  spravce; nacti
  # Návrat na původní hlavní server: druhý už musí mít hru zastavenou, jinak by se poslední výsledky ztratily
  [ "$ROLE" = zaloha ] || ! odpovida "$DRUHY" || konec "na druhém serveru hra ještě běží, nejdřív tam spusť: predej"
  [ -s "$APP/data/google_secret.txt" ] || [ -s "$DOMOV/google_secret.txt" ] || konec "chybí $DOMOV/google_secret.txt, bez něj by se nedaly ověřit účty Google"
  echo "Zkouším stáhnout nejnovější data z druhého serveru..."
  if ! su -s /bin/bash "$UZIVATEL" -c "DOMOV='$DOMOV' '$PROGRAM' stahni"; then
    [ "$ROLE" = zaloha ] || konec "druhý server data neposlal, bez nich by se ztratily výsledky z doby výpadku. Nic se nezměnilo."
    [ "$(stari)" -lt $STARA ] || konec "druhý server data neposlal a poslední záloha je starší než den. Nic se nezměnilo."
    echo "Použiju poslední zálohu, je stará $(( $(stari) / 60 )) min."
  fi
  local n; n="$(zkontroluj "$DOMOV/aktualni")" || konec "záloha je poškozená"
  ! odpovida "$DRUHY" || echo "POZOR: hlavní server pořád odpovídá. Jestli ho jen vyměňuješ, spusť na něm nejdřív: predej"
  ano "Převezmu provoz s daty $n účtů, tenhle server teď přeruší rozehrané hry."
  systemctl disable --now darkmage-zaloha.timer 2>/dev/null || true
  systemctl stop $SLUZBA
  local pred; pred="$DOMOV/pred-$(date +%Y%m%d-%H%M%S).tgz"
  if zabal "$APP/data" > "$pred" 2>/dev/null; then echo "$pred" > "$DOMOV/prevzato"; else rm -f "$pred"; echo - > "$DOMOV/prevzato"; fi
  vymen "$DOMOV/aktualni"
  if [ ! -s "$APP/data/google_secret.txt" ]; then
    install -m 600 "$DOMOV/google_secret.txt" "$APP/data/google_secret.txt"; chown nobody:nogroup "$APP/data/google_secret.txt"; touch "$DOMOV/klic_pujceny"
  fi
  role hlavni
  systemctl start $SLUZBA
  grep -qE "^$DOMENA( |$)" "$CADDY" || printf '%s {\n\treverse_proxy 127.0.0.1:8765\n}\n' "$DOMENA" >> "$CADDY"
  echo; echo "Hra tu běží s převzatými daty. Teď v DuckDNS přepiš IP u $DOMENA na tenhle server."
  echo "Čekám, až změna začne platit (nejdéle 15 minut)..."
  local moje i; moje="${MOJE_IP:-$(curl -fsS -m 10 https://api.ipify.org)}"
  for i in $(seq 90); do
    resolvectl flush-caches 2>/dev/null || true
    if getent ahostsv4 "$DOMENA" | grep -q "^$moje "; then
      systemctl restart caddy
      for i in $(seq 20); do if odpovida "$moje"; then echo "=== Hotovo: $DOMENA běží na tomhle serveru ==="; return 0; fi; sleep "${CEKEJ:-3}"; done
      konec "doména už míří sem, ale šifrování nenaběhlo: journalctl -u caddy -n 40"
    fi
    sleep "${CEKEJ:-10}"
  done
  echo "Doména sem ještě nemíří ($moje). Hra běží; po změně v DuckDNS spusť: sudo systemctl restart caddy"
}

predej() {
  spravce; nacti
  [ "$ROLE" = hlavni ] || konec "tenhle server není hlavní, není co předávat"
  ano "Zastavím hru na tomhle serveru, rozehrané hry se přeruší."
  systemctl stop $SLUZBA
  role predava
  echo "Hotovo. Teď na druhém serveru spusť: sudo darkmage-zaloha prevezmi"
}

zpet() {
  spravce; nacti
  [ "$ROLE" = predava ] || konec "nejdřív tenhle server předej (predej) a na druhém spusť prevezmi"
  odpovida "$DRUHY" || konec "druhý server neodpovídá, počkej, až převezme provoz"
  ano "Druhý server už provoz převzal a tenhle bude zase jen záložní?"
  local pred; pred="$(cat "$DOMOV/prevzato" 2>/dev/null || echo -)"
  # Data z doby, kdy byl tenhle server hlavní, si pro jistotu schová
  zabal "$APP/data" > "$DOMOV/ostra-$(date +%Y%m%d-%H%M%S).tgz"
  rm -rf "$DOMOV/vrat"; mkdir -p "$DOMOV/vrat"
  [ "$pred" = - ] || tar -xzf "$pred" -C "$DOMOV/vrat"
  vymen "$DOMOV/vrat"; rm -rf "$DOMOV/vrat"
  [ ! -f "$DOMOV/klic_pujceny" ] || rm -f "$DOMOV/klic_pujceny" "$APP/data/google_secret.txt"
  rm -f "$DOMOV/prevzato"; role zaloha
  systemctl start $SLUZBA
  [ ! -f "$UNITY/darkmage-zaloha.timer" ] || systemctl enable --now darkmage-zaloha.timer
  echo "Hotovo, tenhle server je zase záložní."
}

case "${1:-}" in
  priprav|pust|zapni|stav|prevezmi|predej|zpet|stahni|hlidej|posli|nahraj|obnov) P="$1"; shift; "$P" "$@" ;;
  disk) disk_nastav ;;
  *) sed -n '2,14p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
