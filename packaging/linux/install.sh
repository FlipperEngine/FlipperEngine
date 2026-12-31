#!/bin/bash
# Puts this version in ~/FlipperEngineV2.1-linux with icons, and deletes every other FlipperEngineV2.1 and its source code from the home folder.
set -u
new=$(cd "$(dirname "$0")" && pwd)
home=~/FlipperEngineV2.1-linux
parts=(runtime FlipperEngineV2.1.jar start.sh owner-control.sh always-inject.sh always-inject.txt install.sh README.txt eye.png runtime/eye.png discord.txt discord-eye.png eye.txt "Start FlipperEngineV2.1.bat" "Owner control.bat" "Always inject.bat" FlipperEngine.bat start.bat)

cat <<'EYE'
                                      ..
                                  .:----::....:..
                              ..............:::-===-:
                          ....:....:-=---------==++***+-.
                      ..::--:..::--====++==+**+++**######+-
                   .::----:..-*==++**#*##**+===+++=*#######*=.
                .::--==--:-*%@@%##**+=+=====*@@@%+**#%@%%####*+-.
              .:--==++*#*#@@@+--==++++++==-==-*@@%:    .=*#@%%#*+=:
            ::--=*#%#+: .@@%---=+***+==+***+====%@@:        :=#%%=:--:
          ::-=#%#=:     %@%-==++*+:      :*#**##*%@%            .=*#*-+-:.
        -+*##=:        :@@*==++#*          *%#+-=*@@-              -*:.
    ..:-#=.            -@@+===+*=          =###+==@@=          :=+=.
    .:--#*-            .@@#=+==+#.        .%%###*#@@:       -+*-
         .=**-          *@@=-=+***=:.  .:+#++===+@@*    .=**:
             -++-.       #@@*===++++**#+*++*+=-+@@# .-+#*:
                :=**=:    =@@%*=-==-===-==---+#@@@*##+:
                    .=***++*@@@@#*+---==**#%%%%#*+=-.
                        ...:--:===+++++--:..:-=-:
                             ...............

EYE
folders=()
sources=()
files=()
# From the jar nobody can be asked: then only its own folder is replaced.
if [ -n "${FLIPPER_ONLY_OWN:-}" ]; then [ -f "$home/FlipperEngineV2.1.jar" ] && folders=("$home"); else while IFS= read -r -d '' path; do
   [ "$path" = "$new" ] || [ "$path" = "${FLIPPER_SETUP:-}" ] && continue
   if [ -d "$path" ]; then
      if [ -f "$path/FlipperEngineV2.1.jar" ]; then folders+=("$path"); else sources+=("$path"); fi
   else
      files+=("$path")
   fi
done < <(find ~ -path "$new" -prune -o \( \
   -type d -name 'FlipperEngineV2.1*' -exec test -f '{}/FlipperEngineV2.1.jar' \; -print0 -prune -o \
   -type d -name 'FlipperEngine*' -exec test -f '{}/build-clients.sh' -a -d '{}/client' -a -d '{}/injector' \; -print0 -prune -o \
   -type f \( -name 'FlipperEngine-source*.zip' -o -name 'FlipperEngineV2.1*.tar.gz' -o -name 'FlipperEngineV2.1*.zip' -o -name 'FlipperEngineV2.1*.jar' -o -name 'FlipperEngine-install*.sh' -o -name 'FlipperEngine-VFX*.tar.gz' \) -print0 \) 2>/dev/null); fi

if [ -z "${FLIPPER_ONLY_OWN:-}" ] && [ $((${#folders[@]} + ${#files[@]} + ${#sources[@]})) -gt 0 ]; then
   echo "These will be deleted for good:"
   for path in "${folders[@]}" "${files[@]}"; do echo "  $path"; done
   for path in "${sources[@]}"; do echo "  $path (source code, everything in it)"; done
   answer=
   read -rp "Type y to continue: " answer < /dev/tty
   [ "$answer" = y ] || [ "$answer" = Y ] || { echo "Stopped. Nothing was changed."; exit 1; }
fi

# The new one is complete on the disk before anything old goes.
ready=$(mktemp -d ~/.flipperengine-XXXXXX) && cp -r "$new/." "$ready/" || { echo "Could not copy the new version. Nothing was deleted."; exit 1; }
for path in "$home" "${folders[@]}"; do
   id=$(grep -hoE '^[[:space:]]*[0-9]{17,20}[[:space:]]*$' "$path/discord.txt" 2>/dev/null | tail -1)
   if [ -n "$id" ]; then echo "$id" >> "$ready/discord.txt"; echo "Kept your Discord App ID"; break; fi
done

for path in "$home" "${folders[@]}"; do
   if grep -qiE '^[[:space:]]*[2-9A-Z]{6}[[:space:]]*$' "$path/always-inject.txt" 2>/dev/null; then cp "$path/always-inject.txt" "$ready/"; echo "Kept your code for Always inject"; break; fi
done

always=
pgrep -u "$(id -u)" -f 'java .*FlipperEngineV2.1.jar always' > /dev/null && always=1
pkill -u "$(id -u)" -f 'java .*-jar .*FlipperEngineV2.1.jar|java -jar FlipperEngineV2.1.jar'
for path in "${files[@]}"; do rm -f -- "$path"; done
for path in "${sources[@]}"; do rm -rf -- "${path:?}"; done
for path in "${folders[@]}"; do
   for part in "${parts[@]}"; do rm -rf -- "${path:?}/$part"; done
   rmdir -- "$path" 2>/dev/null || echo "Left $path: it also holds other files"
done
mkdir -p "$home" && cp -r "$ready/." "$home/" && rm -rf "$ready" || { echo "Could not finish. The new version is in $ready"; exit 1; }
chmod 755 "$home"
# Java's own classes prepared for a quick start. Without that it only opens a little slower.
"$home/runtime/bin/java" -XX:+UseSerialGC -Xshare:dump > /dev/null 2>&1

entry=~/.local/share/applications/flipperengine.desktop
mkdir -p ~/.local/share/applications
printf '[Desktop Entry]\nType=Application\nName=FlipperEngine\nExec="%s/start.sh"\nIcon=%s/eye.png\nTerminal=false\nCategories=Game;\nStartupWMClass=flipperengine-injector-Main\n' "$home" "$home" > "$entry"
rm -f ~/.local/share/applications/flipperengine-owner-control.desktop
printf '[Desktop Entry]\nType=Application\nName=FlipperEngine Always inject\nExec="%s/start.sh" always\nIcon=%s/eye.png\nTerminal=false\nCategories=Game;\n' "$home" "$home" > ~/.local/share/applications/flipperengine-always-inject.desktop
desk=$(xdg-user-dir DESKTOP 2>/dev/null || echo ~/Desktop)
if [ -d "$desk" ]; then
   rm -f "$desk/flipperengine.desktop"
   cp "$entry" "$desk/" && chmod +x "$desk/flipperengine.desktop" && gio set "$desk/flipperengine.desktop" metadata::trusted true 2>/dev/null
fi
pinned=$(gsettings get org.gnome.shell favorite-apps 2>/dev/null)
case "$pinned" in
   "" | *flipperengine*) ;;
   *"[]") gsettings set org.gnome.shell favorite-apps "['flipperengine.desktop']" ;;
   *) gsettings set org.gnome.shell favorite-apps "${pinned%]}, 'flipperengine.desktop']" ;;
esac
echo "Done. VFX 1.0.18+1 is installed, FlipperEngine is on your desktop."
if [ -n "$always" ]; then
   setsid "$home/start.sh" always > /dev/null 2>&1 < /dev/null &
   echo "Always inject was running, so it is open again."
fi
if pgrep -u "$(id -u)" -f 'java.*(KnotClient|org.prismlauncher.EntryPoint)' > /dev/null; then
   echo "Minecraft is open and still has the old version in it: close it and start it again before you inject."
fi
