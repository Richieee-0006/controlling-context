#!/usr/bin/env bash
# Copy the built addon jar into the store the Prism hook reads from.
set -euo pipefail
cd "$(dirname "$0")/.."
STORE="${CTRLCONTEXT_STORE:-$HOME/.local/share/controlling-context}"
VER="$(grep '^mod_version=' gradle.properties | cut -d= -f2)"
MC="$(grep '^minecraft_version=' gradle.properties | cut -d= -f2)"
mkdir -p "$STORE"
cp "build/libs/ctrlcontext-${VER}.jar" "$STORE/ctrlcontext-${VER}+mc${MC}-forge.jar"
install -m 755 hook/prism-install-ctrlcontext.py "$STORE/prism-install-ctrlcontext.py"
echo "stored: $STORE/ctrlcontext-${VER}+mc${MC}-forge.jar"
