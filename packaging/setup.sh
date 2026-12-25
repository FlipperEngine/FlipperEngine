#!/bin/bash
# The whole of FlipperEngineV2.1 for Linux in one file: deletes the versions before it and installs this one.
set -u
self=$(readlink -f "$0")
[ "$(uname -m)" = x86_64 ] || { echo "This version is for x86_64 computers only."; exit 1; }
work=$(mktemp -d ~/.flipperengine-setup-XXXXXX) || exit 1
trap 'rm -rf "$work"' EXIT
echo "Unpacking..."
tail -n +"$(($(grep -anm1 '^#PACKAGE$' "$self" | cut -d: -f1) + 1))" "$self" | tar -xz -C "$work" || { echo "This file is damaged. Download it again. Nothing was changed."; exit 1; }
FLIPPER_SETUP="$self" "$work/FlipperEngineV2.1-linux/install.sh"
exit
#PACKAGE
