#!/usr/bin/env bash
# usage: JDK=<linux jdk 21> ./build.sh linux
#        JDK=<linux jdk 21> WINDOWS_JDK=<windows jdk of exactly the same version> ./build.sh windows
#        LICENSE=licenses/<name>.properties in front of either makes a copy for one person and one Windows computer
set -euo pipefail
cd "$(dirname "$0")"
target="${1:-linux}"
case "$target" in
   linux) modules=() ;;
   windows) modules=(--module-path "${WINDOWS_JDK:?Set WINDOWS_JDK to a Windows JDK 21 folder}/jmods") ;;
   *) echo "linux or windows" >&2; exit 1 ;;
esac
: "${JDK:?Set JDK to a Linux JDK 21 folder}"
name="FlipperEngineV2.1-$target"
out="build/$name"
rm -rf build/agent build/injector "$out"
rm -rf build/license && mkdir -p build/license/flipperengine/license
wanted() { [ -z "${LICENSE:-}" ] || sed -n "s/^$1=//p" "$LICENSE" | tr -d '\r'; }
machine=
if [ -n "${LICENSE:-}" ]; then
   for key in owner plan computer processor memory; do [ -n "$(wanted $key)" ] || { echo "$LICENSE has no $key" >&2; exit 1; }; done
   machine=$(printf '%s|%s|%s|%s' "$(wanted owner)" "$(wanted plan)" "$(wanted computer | tr a-z A-Z)" "$(wanted processor | tr A-Z a-z)" | sha256sum | cut -d' ' -f1)
fi
printf 'package flipperengine.license;\n\nfinal class Owner {\n   static final String NAME = "%s", PLAN = "%s", MACHINE = "%s";\n   static final int MEMORY = %s;\n}\n' \
   "$(wanted owner)" "$(wanted plan)" "$machine" "$([ -n "$machine" ] && wanted memory || echo 0)" > build/license/flipperengine/license/Owner.java
mkdir -p build/agent build/injector build/eyepack "$out"

"$JDK/bin/javac" -g:none -nowarn --release 21 -cp 'libs/*' -d build/agent $(find agent/src shared/src/flipperengine/license build/license -name '*.java')
for lib in libs/*.jar; do (cd build/agent && "$JDK/bin/jar" xf "../../$lib"); done
rm -rf build/agent/META-INF build/agent/module-info.class
printf 'Agent-Class: flipperv2.agent.Agent\nCan-Retransform-Classes: true\n' > build/agent.mf
# Not packed on its own: the program around it packs it better in one piece.
"$JDK/bin/jar" cf0m build/agent.jar build/agent.mf -C build/agent .

"$JDK/bin/javac" -g:none -nowarn --release 21 -d build/injector $(find shared/src injector/src build/license client/common/src/dev/lvstrng/FrTlean/media -name '*.java')
cp -r injector/resources/. build/agent.jar build/injector/
"$JDK/bin/javac" -d build/eyepack -cp build/injector tools/eye/EyePack.java
rm -rf build/injector/eye build/injector/mark/mark-{256,512}.png && mkdir build/injector/eye
"$JDK/bin/java" -cp build/eyepack:build/injector flipperengine.injector.EyePack injector/resources/eye build/injector/eye
printf 'Main-Class: flipperengine.injector.Main\nAdd-Opens: java.desktop/sun.awt.X11 java.desktop/sun.awt\n' > build/injector.mf
"$JDK/bin/jar" cfm "$out/FlipperEngineV2.1.jar" build/injector.mf -C build/injector .

# The client is not in here: it comes from the license server after a login the owner approved.
# Java is in here: many launchers bring one without jdk.attach, and with that nothing can be injected. It also has to be there before the first game is.
"$JDK/bin/jlink" ${modules[@]+"${modules[@]}"} --add-modules java.desktop,java.net.http,java.prefs,jdk.attach,jdk.crypto.ec,jdk.management --compress zip-9 --strip-debug --no-header-files --no-man-pages --output "$out/runtime"
# The licenses of Java in one file, no tools nobody needs, and none of the Windows parts that Windows 10 and 11 always bring themselves.
(cd "$out/runtime" && zip -qr legal.zip legal && rm -rf legal && rm -f bin/keytool bin/keytool.exe bin/api-ms-win-*.dll bin/ucrtbase.dll)
cp "packaging/$target"/* "$out/"
if [ "$target" = linux ]; then
   chmod +x "$out/start.sh" "$out/install.sh"
   tar -C build --owner=0 --group=0 -cf - "$name" | gzip -9n > "build/$name.tar.gz"
   cat packaging/setup.sh "build/$name.tar.gz" > build/FlipperEngine-install.sh
   echo "built build/$name.tar.gz and build/FlipperEngine-install.sh"
   packaging/jar.sh
else
   sed -i 's/\r*$/\r/' "$out"/*.txt "$out"/*.bat
   rm -f "build/$name.zip"
   (cd build && zip -9 -X -qr "$name.zip" "$name")
   echo "built build/$name.zip"
fi
