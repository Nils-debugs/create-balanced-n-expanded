#!/bin/sh
# Turns this folder into a server: fetches the mods of mods.txt and installs NeoForge.
# Files that are already right stay, so run it again after an update or a lost connection.
set -u
cd "$(dirname "$0")" || exit 1
neo=21.1.266
neo_sum=4f312ec39ff935c661f4053ef398056a8f946057b04be1c1eebf0518a18b2ba2

sum() { if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d ' ' -f 1; }
right() { [ -f "$1" ] && [ "$(sum "$1")" = "$2" ]; }
get() { if command -v curl >/dev/null 2>&1; then curl -f -s -S -L --connect-timeout 20 -o "$2" "$1"; else wget -q -T 20 -O "$2" "$1"; fi; }
fetch() {
  for try in 1 2 3; do
    if get "$3" "$1" && right "$1" "$2"; then return 0; fi
  done
  rm -f "$1"
  return 1
}

mkdir -p mods
all=$(grep -c . mods.txt); now=0; failed=0; foreign=0
echo "Checking $all mods"
while IFS='|' read -r want name link; do
  now=$((now + 1))
  if right "mods/$name" "$want"; then continue; fi
  if [ "$link" = - ]; then echo "Missing: mods/$name, unpack the zip again"; failed=1; continue; fi
  echo "[$now/$all] $name"
  if ! fetch "mods/$name" "$want" "$link"; then echo "  Failed: $link"; failed=1; fi
done < mods.txt

for file in mods/*.jar; do
  [ -e "$file" ] || continue
  if ! grep -qF "|${file##*/}|" mods.txt; then echo "Not part of the pack: $file"; foreign=1; fi
done
[ "$foreign" = 0 ] || echo "Delete these files, unless you added them yourself."
[ "$failed" = 0 ] || { echo "Some mods are missing. Run this script again."; exit 1; }

if [ ! -f "libraries/net/neoforged/neoforge/$neo/unix_args.txt" ] || [ ! -f run.sh ]; then
  if ! java -version 2>&1 | grep -q 'version "21[^0-9]'; then
    echo "The mods are ready. NeoForge needs Java 21: https://adoptium.net/temurin/releases/?version=21"
    echo "Install it, then run this script again."
    exit 1
  fi
  echo "Installing NeoForge $neo, this takes a minute"
  if ! fetch neoforge-installer.jar "$neo_sum" "https://maven.neoforged.net/releases/net/neoforged/neoforge/$neo/neoforge-$neo-installer.jar"; then
    echo "NeoForge could not be downloaded. Run this script again."
    exit 1
  fi
  java -jar neoforge-installer.jar --installServer > neoforge-installer.log 2>&1
  if [ ! -f "libraries/net/neoforged/neoforge/$neo/unix_args.txt" ]; then
    echo "NeoForge could not be installed. neoforge-installer.log says why."
    exit 1
  fi
  rm -f neoforge-installer.jar installer.log neoforge-installer.log
fi

echo
echo "Done. Start the server with: sh run.sh"
[ -f eula.txt ] || echo "The first start stops by itself. Open eula.txt, change false to true if you agree to the EULA, and start it again."
