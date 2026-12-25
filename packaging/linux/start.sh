#!/bin/sh
cd "$(dirname "$0")" || exit 1
exec ./runtime/bin/java -jar FlipperEngineV2.1.jar
