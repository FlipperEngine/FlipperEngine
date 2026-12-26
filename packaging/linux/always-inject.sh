#!/bin/sh
# Puts Flipper into every Minecraft you open, with the settings behind the code in always-inject.txt. Stop in its window ends it.
cd "$(dirname "$0")" || exit 1
exec ./runtime/bin/java -Xmx96m -jar FlipperEngineV2.1.jar always
