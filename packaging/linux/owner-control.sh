#!/bin/sh
# Lets the owner of FlipperEngine start the client for you. It asks you first, and "Stop owner control" ends it.
cd "$(dirname "$0")" || exit 1
exec ./runtime/bin/java -Xmx96m -jar FlipperEngineV2.1.jar owner
