#!/usr/bin/env bash
#
# Materializes the bundled Vazirmatn TTFs (SIL OFL 1.1, (c) Saber
# Rastikerdar) from the base64 copies in fonts/ into
# app/src/main/res/font/. The release pipeline pushes text files only, so
# binaries travel as base64 and every build decodes them locally — the APK
# embeds the font, and the app itself never touches the network for
# typography (fully offline, first launch included).
#
# Idempotent: skips fonts that already exist with the right checksum.
# Run automatically before every build (preBuild hook in app/build.gradle.kts)
# or manually: scripts/fetch-fonts.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEST="$ROOT/app/src/main/res/font"
mkdir -p "$DEST"

decode() {
  local name="$1" sha="$2"
  local out="$DEST/$name.ttf"
  if [ -f "$out" ] && echo "$sha  $out" | sha256sum -c --quiet 2>/dev/null; then
    return 0
  fi
  echo "fonts: materializing res/font/$name.ttf from base64..."
  base64 -d "$ROOT/fonts/$name.ttf.b64" > "$out"
  echo "$sha  $out" | sha256sum -c --quiet
}

# Vazirmatn v33.003 (github.com/rastikerdar/vazirmatn, SIL OFL 1.1)
decode vazirmatn_regular b69fd4c680b8f3f225feabcc655a2c585d97627b8f5f5c0f9985e894069f3a56
decode vazirmatn_bold    f635fdbea28f265de395ba83b4b1570dcf2f58d13c65469e61903b1c2d2ae723

echo "fonts: Vazirmatn Regular + Bold ready in res/font/."
