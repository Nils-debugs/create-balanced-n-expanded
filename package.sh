#!/bin/sh
# Builds the file that players import: dist/Create-Balanced-n-Expanded.mrpack
set -eu
cd "$(dirname "$0")"
out="dist/Create-Balanced-n-Expanded.mrpack"

sum() { if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d ' ' -f 1; }

missing=0
while read -r want file page; do
  if [ ! -f "overrides/mods/$file" ]; then echo "Missing: $file"; echo "  $page"; missing=1
  elif [ "$(sum "overrides/mods/$file")" != "$want" ]; then echo "Wrong file: $file"; echo "  $page"; missing=1
  fi
done < bundled-mods.txt

# nothing else may slip into the pack
foreign=0
for file in overrides/mods/* overrides/options.txt overrides/servers.dat; do
  [ -e "$file" ] || continue
  name="${file##*/}"
  case "$name" in andesite-fixes-*.jar | andesite-veins-*.jar) continue ;; esac
  if ! grep -qF " $name " bundled-mods.txt; then echo "Not part of the pack: $file"; foreign=1; fi
done

[ "$missing" = 0 ] || echo "Download these into overrides/mods, then run this script again."
[ "$foreign" = 0 ] || echo "Take these files out, then run this script again."
[ "$missing$foreign" = 00 ] || exit 1

mkdir -p dist
rm -f "$out"
if command -v zip >/dev/null 2>&1; then zip -q -X -r "$out" modrinth.index.json overrides
elif python3 -c "import zipfile" >/dev/null 2>&1; then python3 -m zipfile -c "$out" modrinth.index.json overrides
elif python -c "import zipfile" >/dev/null 2>&1; then python -m zipfile -c "$out" modrinth.index.json overrides
else echo "Please install zip or Python 3."; exit 1
fi
echo "Done: $out"
