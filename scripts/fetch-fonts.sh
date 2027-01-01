#!/usr/bin/env bash
# One-time: fetch the Vazirmatn typeface (SIL OFL 1.1, by Saber Rastikerdar)
# into app/src/main/res/font/ so the app can render Persian beautifully and
# fully offline. The binaries are deliberately not committed (the repository
# stays text-only); the APK embeds them.
#
# Usage: ./scripts/fetch-fonts.sh
set -euo pipefail

DEST="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/res/font"
BASE="https://github.com/rastikerdar/vazirmatn/raw/master/fonts/ttf"
FILES=(Vazirmatn-Regular.ttf Vazirmatn-Medium.ttf Vazirmatn-Bold.ttf)

mkdir -p "$DEST"
for f in "${FILES[@]}"; do
  # Vazirmatn-Regular.ttf -> vazirmatn_regular.ttf. (tr takes exactly two
  # character sets; the old `tr - '-' '_'` form fails on GNU coreutils.)
  out="$DEST/$(echo "$f" | tr '[:upper:]' '[:lower:]' | tr '-' '_')"
  if [ -s "$out" ]; then
    echo "already have $out"
    continue
  fi
  echo "downloading $f"
  curl -fsSL "$BASE/$f" -o "$out"
done
ls -l "$DEST"
