#!/bin/sh
# ./start.sh        the program
# ./start.sh always puts Flipper into every Minecraft you open
cd "$(dirname "$0")" || exit 1
exec ./runtime/bin/java -jar FlipperEngineV2.1.jar "$@"
