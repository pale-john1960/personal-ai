# Bundled fonts (base64)

The release pipeline for this repository pushes text files only, so binary
fonts travel as base64 here and are materialized into
`app/src/main/res/font/` at build time by `scripts/fetch-fonts.sh`
(wired to `preBuild` in `app/build.gradle.kts`). The generated `.ttf`
files are gitignored, exactly like `gradle/wrapper/gradle-wrapper.jar`.

## Contents

| File | Font | Version | License |
|---|---|---|---|
| `vazirmatn_regular.ttf.b64` | Vazirmatn Regular | v33.003 | SIL OFL 1.1 |
| `vazirmatn_bold.ttf.b64` | Vazirmatn Bold | v33.003 | SIL OFL 1.1 |

## Provenance

- Upstream: https://github.com/rastikerdar/vazirmatn (Saber Rastikerdar)
- License: SIL Open Font License 1.1 — see `docs/LICENSES.md` and the OFL
  text at https://openfontlicense.org

## SHA-256 (decoded files)

```
b69fd4c680b8f3f225feabcc655a2c585d97627b8f5f5c0f9985e894069f3a56  vazirmatn_regular.ttf
f635fdbea28f265de395ba83b4b1570dcf2f58d13c65469e61903b1c2d2ae723  vazirmatn_bold.ttf
```

`scripts/fetch-fonts.sh` verifies these checksums after decoding.

## Updating the font

1. Put the new `Vazirmatn-Regular.ttf` / `Vazirmatn-Bold.ttf` in `fonts-tmp/`.
2. `base64 -w 76 fonts-tmp/Vazirmatn-Regular.ttf > fonts/vazirmatn_regular.ttf.b64`
   (same for Bold).
3. Update the SHA-256 lines above and the checksums inside
   `scripts/fetch-fonts.sh`.
4. Delete `app/src/main/res/font/*.ttf` so the next build re-materializes.
