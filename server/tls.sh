#!/bin/bash
# Šifrované připojení (https/wss) k hernímu serveru přes Caddy; certifikát si Caddy sám vyřídí i obnovuje.
# Spusť jednou, po setup.sh:  sudo bash tls.sh darkmage-game.duckdns.org
# Předtím musí být ve správě hostingu povolené porty 80 a 443 (TCP). Port 8765 zůstává pro starší verze hry.
set -e

DOMAIN="$1"
PORT=8765
CONF=/etc/caddy/Caddyfile
MARK="# darkmage – vytvořil tls.sh"

[ "$(id -u)" = 0 ] || { echo "Spusť přes sudo."; exit 1; }
[[ "$DOMAIN" =~ ^[a-z0-9.-]+\.[a-z]+$ ]] || { echo "Použití: sudo bash tls.sh <doména>"; exit 1; }

# Jiný webový server na portech 80/443 bychom rozbili
OTHER=$(ss -ltnpH '( sport = :80 or sport = :443 )' | grep -v '"caddy"' || true)
if [ -n "$OTHER" ]; then echo "Porty 80/443 už používá jiný program, nic jsem nezměnil:"; echo "$OTHER"; exit 1; fi

if ! command -v caddy &>/dev/null; then
  echo "[1/3] Instaluji Caddy..."
  apt-get update -q
  apt-get install -y -q debian-keyring debian-archive-keyring apt-transport-https curl gnupg
  curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/gpg.key' | gpg --dearmor --yes -o /usr/share/keyrings/caddy-stable-archive-keyring.gpg
  curl -1sLf 'https://dl.cloudsmith.io/public/caddy/stable/debian.deb.txt' > /etc/apt/sources.list.d/caddy-stable.list
  chmod o+r /usr/share/keyrings/caddy-stable-archive-keyring.gpg /etc/apt/sources.list.d/caddy-stable.list
  apt-get update -q
  apt-get install -y -q caddy
else
  echo "[1/3] Caddy už je nainstalované."
fi

echo "[2/3] Otvírám porty 80 a 443 ve firewallu..."
if command -v ufw &>/dev/null && ufw status | grep -q "Status: active"; then
  ufw allow 80/tcp; ufw allow 443/tcp
elif command -v iptables &>/dev/null; then
  # Některé obrazy Ubuntu od hostingů všechno kromě SSH odmítají pravidlem na konci → naše musí být před ním
  for p in 80 443; do iptables -C INPUT -p tcp --dport $p -j ACCEPT 2>/dev/null || iptables -I INPUT -p tcp --dport $p -j ACCEPT; done
  if command -v netfilter-persistent &>/dev/null; then netfilter-persistent save; else echo "      Pozor: po restartu stroje se pravidla ztratí (chybí netfilter-persistent)."; fi
fi

echo "[3/3] Nastavuji $DOMAIN..."
if [ -f "$CONF" ] && ! grep -qF "$MARK" "$CONF"; then cp "$CONF" "$CONF.puvodni"; echo "      Původní nastavení je v $CONF.puvodni"; fi
cat > "$CONF" <<EOF
$MARK
$DOMAIN {
	reverse_proxy 127.0.0.1:$PORT
}
EOF
caddy validate --config "$CONF" --adapter caddyfile >/dev/null
systemctl enable caddy
systemctl restart caddy

echo "Čekám na certifikát (nejdéle minutu)..."
for _ in $(seq 20); do
  if curl -fsS -m 5 "https://$DOMAIN/time" 2>/dev/null; then echo; echo "=== Hotovo: https://$DOMAIN funguje ==="; exit 0; fi
  sleep 3
done
echo "Certifikát se zatím nepovedl. Nejčastěji nejsou ve správě hostingu povolené porty 80 a 443."
echo "Podrobnosti: journalctl -u caddy -n 40"
exit 1
