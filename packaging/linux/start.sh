#!/bin/sh
# ./start.sh        the program
# ./start.sh always puts Flipper into every Minecraft you open
cd "$(dirname "$0")" || exit 1

# A Java that can inject and open a window. The version is in its file "release".
fits() { [ -x "$1/bin/java" ] && [ -f "$1/lib/libattach.so" ] && [ -f "$1/lib/libawt_xawt.so" ] && grep -q "^JAVA_VERSION=\"$2" "$1/release" 2>/dev/null; }

# Every Java of the launchers, of the system, and of the games that are open now.
homes() {
   [ -n "${JAVA_HOME:-}" ] && echo "$JAVA_HOME"
   data=${XDG_DATA_HOME:-$HOME/.local/share}
   for place in "$HOME/.minecraft/runtime" "$data/PrismLauncher" "$data/ModrinthApp/meta" "$data/com.modrinth.theseus/meta" "$data/multimc" "$data/ATLauncher" \
      "$HOME/.lunarclient" "$HOME/.jdks" "$HOME/Documents/curseforge/minecraft/Install/runtime" "$HOME"/.var/app/*/.minecraft/runtime "$HOME"/.var/app/*/data /usr/lib/jvm /opt \
      /var/lib/flatpak/app/*/current/active/files "$data"/flatpak/app/*/current/active/files; do
      [ -d "$place" ] && find -H "$place" -maxdepth 7 \( -name instances -o -name assets -o -name libraries -o -name mods -o -name profiles \) -prune -o -path '*/bin/java' -print 2>/dev/null
   done | sed 's|/bin/java$||'
   for game in /proc/[0-9]*/exe; do
      path=$(readlink "$game" 2>/dev/null) || continue
      case "$path" in */bin/java) echo "${path%/bin/java}"; echo "${game%/exe}/root${path%/bin/java}" ;; esac
   done
}

# Its own Java. The others are only looked at when that one is gone or does not run here.
java=
if fits ./runtime 21 && ./runtime/bin/java -version > /dev/null 2>&1; then java=./runtime/bin/java; fi
found=
[ -n "$java" ] || found=$(homes)
for version in 21 '2[2-9]'; do
   while IFS= read -r home; do
      if [ -z "$java" ] && fits "$home" "$version"; then java=$home/bin/java; fi
   done <<END
$found
END
done
if [ -z "$java" ]; then
   text="The Java of FlipperEngine is missing. Download FlipperEngine again and install it."
   echo "$text"
   zenity --info --title=FlipperEngine --text="$text" 2>/dev/null || kdialog --msgbox "$text" 2>/dev/null || notify-send FlipperEngine "$text" 2>/dev/null
   exit 1
fi
exec "$java" -XX:+UseSerialGC -Xms24m -Xmx192m -XX:TieredStopAtLevel=1 -jar FlipperEngineV2.1.jar "$@"
