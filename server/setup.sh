#!/bin/bash
# Darkmage lobby server – instalační skript pro Ubuntu 22.04+
# Spusť z adresáře s git repem: sudo bash server/setup.sh
# nebo přímo ze server/ složky:  sudo bash setup.sh

set -e

PORT=8765
APP_DIR="/opt/darkmage-server"
SERVICE="darkmage-lobby"
NODE_MIN=18

# Adresář, kde leží tento skript (= zdrojové soubory)
SRC="$(cd "$(dirname "$0")" && pwd)"

echo "=== Darkmage Lobby Server – Instalace ==="
echo "    Zdroj: $SRC"
echo "    Cíl:   $APP_DIR"

# ── Přejmenování ze starého názvu (Termiti) ───────────────────────────────────
# Data, klíče i záznamy her se přesunou s celou složkou; stará služba zmizí.
OLD_DIR="/opt/termiti-server"
OLD_SERVICE="termiti-lobby"
if [ -d "$OLD_DIR" ]; then
  [ ! -e "$APP_DIR" ] || { echo "CHYBA: existuje $OLD_DIR i $APP_DIR. Nic jsem nezměnil, podívej se, kde jsou správná data."; exit 1; }
  echo "[0/5] Přesouvám $OLD_DIR do $APP_DIR..."
  systemctl stop "$OLD_SERVICE" 2>/dev/null || true
  mv "$OLD_DIR" "$APP_DIR"
fi
if [ -f "/etc/systemd/system/${OLD_SERVICE}.service" ]; then
  systemctl disable --now "$OLD_SERVICE" 2>/dev/null || true
  rm -f "/etc/systemd/system/${OLD_SERVICE}.service"
fi

# ── Node.js ───────────────────────────────────────────────────────────────────
NODE_VER=$(node --version 2>/dev/null | tr -d 'v' | cut -d. -f1 || echo 0)
if ! command -v node &>/dev/null || [ "$NODE_VER" -lt "$NODE_MIN" ]; then
  echo "[1/5] Instaluji Node.js $NODE_MIN..."
  curl -fsSL https://deb.nodesource.com/setup_${NODE_MIN}.x | bash -
  apt-get install -y nodejs
else
  echo "[1/5] Node.js $(node --version) OK"
fi

# ── Adresář aplikace ──────────────────────────────────────────────────────────
echo "[2/5] Kopíruji soubory do $APP_DIR..."
mkdir -p "$APP_DIR/game"
mkdir -p "$APP_DIR/data"
mkdir -p "$APP_DIR/logs"
mkdir -p "$APP_DIR/logs/crash_logs"
mkdir -p "$APP_DIR/art"

# Kopíruj jen pokud zdroj != cíl (ochrana před spuštěním přímo z APP_DIR)
copy_if_different() {
  local src="$1" dst="$2"
  if [ "$(realpath "$src" 2>/dev/null)" != "$(realpath "$dst" 2>/dev/null)" ]; then
    cp "$src" "$dst"
  else
    echo "      (přeskakuji $dst – stejný soubor)"
  fi
}

copy_if_different "$SRC/server.js"            "$APP_DIR/server.js"
copy_if_different "$SRC/package.json"         "$APP_DIR/package.json"
copy_if_different "$SRC/game/cards.js"        "$APP_DIR/game/cards.js"
copy_if_different "$SRC/game/engine.js"       "$APP_DIR/game/engine.js"
copy_if_different "$SRC/game/GameSession.js"  "$APP_DIR/game/GameSession.js"
copy_if_different "$SRC/game/RatingSystem.js" "$APP_DIR/game/RatingSystem.js"
copy_if_different "$SRC/game/GameLogger.js"   "$APP_DIR/game/GameLogger.js"
copy_if_different "$SRC/game/ReplayViewer.js" "$APP_DIR/game/ReplayViewer.js"
copy_if_different "$SRC/game/AdminStore.js"   "$APP_DIR/game/AdminStore.js"
copy_if_different "$SRC/game/Web.js"         "$APP_DIR/game/Web.js"
copy_if_different "$SRC/game/WebPages.js"         "$APP_DIR/game/WebPages.js"
copy_if_different "$SRC/game/AdminPage.js"    "$APP_DIR/game/AdminPage.js"
copy_if_different "$SRC/game/Privacy.js"      "$APP_DIR/game/Privacy.js"
copy_if_different "$SRC/game/GoogleAuth.js"   "$APP_DIR/game/GoogleAuth.js"
copy_if_different "$SRC/game/Players.js"      "$APP_DIR/game/Players.js"
copy_if_different "$SRC/game/Friends.js"      "$APP_DIR/game/Friends.js"
copy_if_different "$SRC/game/Chat.js"         "$APP_DIR/game/Chat.js"
copy_if_different "$SRC/game/bad_words.txt"   "$APP_DIR/game/bad_words.txt"
copy_if_different "$SRC/game/card_data.json"  "$APP_DIR/game/card_data.json"

# Art thumbnails (WebP, 80×112px)
if [ -d "$SRC/art" ]; then
  cp "$SRC/art/"*.webp "$APP_DIR/art/" 2>/dev/null || true
  echo "      Zkopírováno $(ls "$APP_DIR/art/"*.webp 2>/dev/null | wc -l) art souborů."
fi

# Obrázky a písmo stránek serveru
mkdir -p "$APP_DIR/web"
cp "$SRC/web/"* "$APP_DIR/web/" 2>/dev/null || true

# Zálohování: kde už je nastavené, dostane novou verzi programu
if [ -f /usr/local/bin/darkmage-zaloha ] && [ -f "$SRC/zaloha.sh" ]; then
  install -m 755 "$SRC/zaloha.sh" /usr/local/bin/darkmage-zaloha
  echo "      darkmage-zaloha aktualizováno."
fi

# Oprávnění pro data/ a logs/ – nobody musí moci zapisovat
chown -R nobody:nogroup "$APP_DIR/data"
chmod 755 "$APP_DIR/data"
for f in google_secret.txt pass_key.txt; do [ -f "$APP_DIR/data/$f" ] && chmod 600 "$APP_DIR/data/$f"; done || true
chown -R nobody:nogroup "$APP_DIR/logs"
chmod -R 755 "$APP_DIR/logs"

cd "$APP_DIR"
echo "[3/5] Instaluji npm závislosti..."
npm install --omit=dev

# ── Firewall ──────────────────────────────────────────────────────────────────
echo "[4/5] Otvírám port $PORT v UFW..."
if command -v ufw &>/dev/null; then
  ufw allow $PORT/tcp
  echo "      Port $PORT otevřen."
else
  echo "      UFW nenalezeno – port otevři ručně."
fi

# ── systemd služba ────────────────────────────────────────────────────────────
echo "[5/5] Vytvářím systemd službu '$SERVICE'..."
cat > "/etc/systemd/system/${SERVICE}.service" <<EOF
[Unit]
Description=Darkmage Online Lobby Server
After=network.target

[Service]
Type=simple
User=nobody
SupplementaryGroups=nogroup
ReadWritePaths=$APP_DIR/data $APP_DIR/logs
WorkingDirectory=$APP_DIR
ExecStart=$(which node) $APP_DIR/server.js
Restart=always
RestartSec=5
StandardOutput=journal
StandardError=journal
SyslogIdentifier=$SERVICE
Environment=NODE_ENV=production

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable "$SERVICE"
systemctl restart "$SERVICE"

echo ""
echo "=== Hotovo! ==="
echo "Status:  systemctl status $SERVICE"
echo "Logy:    journalctl -u $SERVICE -f"
echo "Server:  ws://$(hostname -I | awk '{print $1}'):$PORT/lobby"
if [ -s "$APP_DIR/data/google_secret.txt" ]; then echo "Účty:    online jen s ověřeným účtem Google"; else echo "Účty:    neověřují se (chybí data/google_secret.txt)"; fi
# Správcovský klíč (seznam her, crash logy) – server ho vygeneruje při prvním startu
sleep 2
if [ -f "$APP_DIR/data/admin_key.txt" ]; then
  echo "Správce: klíč zobrazíš příkazem: sudo cat $APP_DIR/data/admin_key.txt (nikam ho neposílej)"
  echo "         a zadáš ho na webu na stránce /admin (jen přes https)"
fi
