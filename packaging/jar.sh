#!/usr/bin/env bash
# usage: JDK=<jdk 21> packaging/jar.sh   after build.sh linux: puts the Linux package into one jar, build/FlipperEngine.jar
set -euo pipefail
cd "$(dirname "$0")/.."
pack=build/FlipperEngineV2.1-linux.tar.gz
rm -rf build/setup && mkdir -p build/setup
"$JDK/bin/javac" -g:none -nowarn -Xlint:-options --release 8 -d build/setup packaging/jar/flipperengine/setup/Setup.java
cp "$pack" build/setup/package.tar.gz
cp packaging/linux/eye.png build/setup/
sha256sum "$pack" | cut -d' ' -f1 > build/setup/build.txt
printf 'Main-Class: flipperengine.setup.Setup\n' > build/setup.mf
"$JDK/bin/jar" cfm build/FlipperEngine.jar build/setup.mf -C build/setup .
chmod +x build/FlipperEngine.jar
echo "built build/FlipperEngine.jar"
