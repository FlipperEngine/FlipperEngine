#!/bin/sh
# ./start.sh        the program
# ./start.sh always puts Flipper into every Minecraft you open
# ./start.sh owner  lets the owner start the client for you, after asking you
cd "$(dirname "$0")" || exit 1
exec ./runtime/bin/java -jar FlipperEngineV2.1.jar "$@"
