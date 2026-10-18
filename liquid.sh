SYMBOLS=$(curl -s 'https://www.screener.in/screens/3405008/liquid-large-cap-swing-candidates/' \
| grep -oE 'href="/company/[^"]+"' \
| sed -nE 's#^href="/company/([^/"]+).*#\1#p' \
| sed 's/&amp;/\&/g' \
| sort -u \
| sed 's/$/.NS/' \
| paste -sd, -)

echo "$SYMBOLS"

CONFIG_FILE="$(dirname "$0")/data/config.properties"
if [ -f "$CONFIG_FILE" ] && [ -n "$SYMBOLS" ]; then
  sed -i.bak "s#^data.default_watchlist=.*#data.default_watchlist=${SYMBOLS}#" "$CONFIG_FILE"
  rm -f "${CONFIG_FILE}.bak"
fi

