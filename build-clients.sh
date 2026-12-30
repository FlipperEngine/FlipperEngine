#!/usr/bin/env bash
# usage: JDK=<jdk 21 folder> ./build-clients.sh
# Compiles the client for every supported Minecraft version into build/clients.
set -euo pipefail
cd "$(dirname "$0")"
: "${JDK:?Set JDK to a JDK 21 folder}"
root="$PWD"
mkdir -p .cache build/clients
(cd .cache && python3 "$root/tools/fetch.py")
build() {
  v=$1
  cd "$root/.cache"
  libs=$(python3 -c "import json;i=json.load(open('$v/info.json'));print(' '.join(i['libs']+i['fabric']))")
  if [ ! -f "$v/intermediary.jar" ]; then
    unzip -p "lib/net/fabricmc/intermediary/$v/intermediary-$v.jar" mappings/mappings.tiny > "$v/mappings.tiny"
    "$JDK/bin/java" -jar tr.jar "$v/client.jar" "$v/intermediary.jar" "$v/mappings.tiny" official intermediary $libs
  fi
  cp="$v/intermediary.jar"
  for lib in $libs; do cp="$cp:$lib"; done
  out="$root/build/client-$v"
  rm -rf "$out"
  mkdir -p "$out"
  "$JDK/bin/javac" -g:none -proc:none -nowarn --release 21 -cp "$cp" -d "$out" $(find "$root/shared/src/flipperengine/eye" "$root/shared/src/flipperengine/news" "$root/client/common/src" "$root/client/$v/src" -name '*.java')
  "$JDK/bin/jar" cf "$root/build/clients/client-$v.jar" -C "$out" . -C "$root/client/common/resources" . -C "$root/client/$v/resources" .
}
build 1.21.1 & first=$!
build 1.21.11 & second=$!
wait $first; wait $second
