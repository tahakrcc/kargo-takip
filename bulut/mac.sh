#!/bin/bash
# Mevcut macOS oturumunda çalışır. Otomatik giriş öğesi eklemez.
set -eu
umask 077
cd "$(dirname "$0")/.."
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export PATH="$JAVA_HOME/bin:$HOME/homebrew/bin:/opt/homebrew/bin:/usr/local/bin:$PATH"
ayar=veri/bulut
ev="$HOME/.config/tk-kargo"
mkdir -p "$ayar" "$ev"
api=local.tkkargo.atlas.api
tunel=local.tkkargo.atlas.tunel
if [ "${1:-}" = durdur ]; then
    launchctl remove "$tunel" 2>/dev/null || true
    launchctl remove "$api" 2>/dev/null || true
    : > "$ayar/telefon-adresi"
    echo 'TK Kargo kapatıldı.'
    exit
fi

if ! launchctl list "$api" >/dev/null 2>&1; then
    test -s "$ev/atlas.uri" || { echo "Atlas bağlantı ayarı bulunamadı."; exit 1; }
    for ikili in 'yonetim 32' 'mobil 12'; do
        set -- $ikili
        if [ ! -s "$ayar/$1.key" ]; then openssl rand -hex "$2" | tr -d '\n' > "$ayar/$1.key"; fi
    done
    sahip=$(shasum -a 256 "$ayar/yonetim.key" | cut -d' ' -f1)
    mobil=$(shasum -a 256 "$ayar/mobil.key" | cut -d' ' -f1)
    mvn -q -f bulut/pom.xml package
    cp bulut/target/sunucu-1.0.jar "$ev/sunucu.jar"
    launchctl submit -l "$api" -o "$ev/api.log" -e "$ev/api.log" -- /usr/bin/env \
      "TK_OWNER_HASH=$sahip" "TK_MOBILE_HASH=$mobil" PORT=19170 TK_DESKTOP_PORT=19171 \
      "$JAVA_HOME/bin/java" -Xmx240m -Djava.awt.headless=true -cp "$ev/sunucu.jar" BulutSunucu
fi
for i in {1..35}; do
    if curl -fsS --max-time 2 http://127.0.0.1:19171/saglik >/dev/null 2>&1; then break; fi
    sleep 1
done
if ! curl -fsS http://127.0.0.1:19171/saglik >/dev/null; then
    echo "Atlas bağlantısını ve $ev/api.log dosyasını kontrol edin."
    launchctl remove "$api" || true
    exit 1
fi
echo 'http://127.0.0.1:19171' > "$ayar/adres"
telefon_hazir() {
    url=$(grep -Eo 'https://[a-z0-9-]+\.trycloudflare\.com' "$ev/tunel.log" | tail -1)
    [ -n "$url" ] && grep -q 'Registered tunnel connection' "$ev/tunel.log" || return 1
    host=${url#https://}
    if ! curl -fsS --max-time 4 "$url/saglik" 2>/dev/null | grep -q 'hazır'; then
        ip=$(dig +short +time=2 +tries=1 @1.1.1.1 "$host" A | grep -E '^[0-9.]+$' | head -1)
        [ -n "$ip" ] || return 1
        curl -fsS --max-time 4 --resolve "$host:443:$ip" "$url/saglik" 2>/dev/null | grep -q 'hazır' || return 1
    fi
    echo "$url" > "$ayar/telefon-adresi"
    echo "Telefon bağlantısı hazır."
}

if launchctl list "$tunel" >/dev/null 2>&1; then
    if telefon_hazir; then exit 0; fi
    # Eski adres DNS'ten silinmişse yalnızca tüneli yenile.
    if [ -s "$ayar/telefon-adresi" ] && [ -n "${host:-}" ] &&
        dig +time=3 +tries=1 @1.1.1.1 "$host" A | grep -q 'status: NXDOMAIN'; then
        launchctl remove "$tunel"
        sleep 1
    fi
fi
if ! launchctl list "$tunel" >/dev/null 2>&1; then
    : > "$ayar/telefon-adresi"
    cf="$ev/cloudflared"
    if [ ! -x "$cf" ]; then cf=$(command -v cloudflared); fi
    : > "$ev/tunel.log"
    launchctl submit -l "$tunel" -o "$ev/tunel.log" -e "$ev/tunel.log" -- \
        "$cf" tunnel --url http://127.0.0.1:19170 --no-autoupdate --protocol http2
fi
echo "Telefon adresi hazırlanıyor…"
for i in {1..60}; do
    if telefon_hazir; then exit 0; fi
    sleep 1
done
echo "Telefon bağlantısı doğrulanamadı. $ev/tunel.log dosyasını kontrol edin."
exit 1
