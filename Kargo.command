#!/bin/bash
set -eu
umask 077
cd "$(dirname "$(realpath "$0")")"
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export PATH="$JAVA_HOME/bin:$HOME/homebrew/bin:/opt/homebrew/bin:/usr/local/bin:$PATH"

case "${0##*/}" in
    tkios|tkandroid) hedef=telefon ;;
    tkpanel) hedef=panel ;;
    tkadmin) hedef=yonetici ;;
    *) hedef=masaustu ;;
esac

eski=$(cat veri/bulut/telefon-adresi 2>/dev/null || true)
if ! bulut/mac.sh; then
    if [ "$hedef" = telefon ]; then
        echo "Telefon adresi doğrulanamadı. Bağlantıyı kontrol edip tekrar deneyin." >&2
        exit 1
    fi
    curl -fsS --max-time 3 http://127.0.0.1:19171/saglik >/dev/null
fi

if [ ! -f out/.derlendi ] || [ ! -f out/Main.class ] || [ -n "$(find src -name '*.java' -newer out/.derlendi -print -quit)" ]; then
    mkdir -p out
    javac -J-XX:ActiveProcessorCount=2 -encoding UTF-8 -d out src/*.java
    touch out/.derlendi
fi

if [ "$hedef" = masaustu ]; then
    exec java -XX:ActiveProcessorCount=2 -cp out Main --bulut
fi

etiket="local.tkkargo.ekran.$hedef"
log="$HOME/.config/tk-kargo/$hedef.log"
if launchctl list "$etiket" >/dev/null 2>&1; then
    if launchctl list "$etiket" | grep -q '"PID"' &&
        { [ "$hedef" != telefon ] || [ "$eski" = "$(cat veri/bulut/telefon-adresi)" ]; }; then
        echo "TK Kargo penceresi zaten açık."
        exit 0
    fi
    launchctl remove "$etiket"
fi

mod=(--bulut)
if [ "$hedef" = telefon ]; then mod=(--telefon); fi
if [ "$hedef" = yonetici ]; then mod+=(--yonetici); fi
launchctl submit -l "$etiket" -o "$log" -e "$log" -- \
    /bin/bash -c 'cd "$1" && shift && exec "$@"' tk-kargo "$PWD" \
    "$JAVA_HOME/bin/java" -XX:ActiveProcessorCount=2 -cp out Main "${mod[@]}"
echo "TK Kargo açılıyor."
