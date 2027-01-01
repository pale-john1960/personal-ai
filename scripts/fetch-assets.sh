#!/usr/bin/env bash
#
# Fetches the bundled artwork (original, AI-generated for this project)
# from the canonical asset repository into app/src/main/assets/artwork/.
# The app degrades gracefully without it (gradients + initial avatars),
# but the full experience needs these files.
#
# Usage: ./scripts/fetch-assets.sh
set -euo pipefail

BASE="https://raw.githubusercontent.com/pale-john1960/myai-companion/main"
DEST="$(cd "$(dirname "$0")/.." && pwd)/app/src/main/assets/artwork"

mkdir -p "$DEST/avatars"

FILES=(
  "app_cat_logo.webp"
  "luna_avatar.webp"
  "story_forest_bridge.webp"
  "theme_midnight_ocean.webp"
  "theme_persian_garden.webp"
  "theme_persian_night.webp"
  "theme_sunset_desert.webp"
  "welcome_sakura_night.webp"
)

AVATARS=(
  "ai_android_muse.webp"
  "ai_cosmic_star_child.webp"
  "ai_fox_spirit.webp"
  "ai_neon_cat_spirit.webp"
  "ai_owl_oracle.webp"
  "boy_ash_nature_guide.webp"
  "boy_dante_tech_librarian.webp"
  "boy_kian_persian_scholar.webp"
  "boy_orion_space_dreamer.webp"
  "boy_ren_night_guardian.webp"
  "girl_aiko_moon_poet.webp"
  "girl_ember_forest_healer.webp"
  "girl_luna_sakura.webp"
  "girl_nova_cyber.webp"
  "girl_yara_persian.webp"
)

echo "Fetching artwork into $DEST ..."
for f in "${FILES[@]}"; do
  curl -sSL -o "$DEST/$f" "$BASE/assets-source/$f"
done
for f in "${AVATARS[@]}"; do
  curl -sSL -o "$DEST/avatars/$f" "$BASE/assets-source/avatars/$f"
done

echo "Done. $(find "$DEST" -name '*.webp' | wc -l) files in place."
