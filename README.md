# Samsung Network Icon Styles 3.0

Native carrier drawable selection from the installed Samsung SystemUI: AT&T, Verizon, T-Mobile, original. Per-network selectors for 5G, advanced 5G, LTE, LTE+, 4G, 4G+, H+, H, 3G, 2G, 1x, EDGE, GPRS and roaming. Missing native resources retain the original style. Export detected carrier resources to PNG ZIP.

Optional cellular traffic arrow hiding targets matching mobile-only drawables and separate activity ImageViews. Optional advanced 5G appearance applies only to actual 5G icons; it never changes the modem, signal bars, or network state. The original-style restore action clears all preferences. Optional root restart sends TERM only to the exact SystemUI process after a saved change. Root is off by default; failed root requests fall back to manual restart. The UI can briefly disappear during restart. Requires LSPosed legacy resource hooks. Firmware-specific names and layouts may vary; no on-device test for 3.0 yet.

Build: GitHub Actions produces a verified debug-signed APK; debug keys may vary by runner.

## Patch 4.9.18 « vraie connexion » (build depuis l'APK de base)

Le dossier `base/` contient l'APK d'origine 4.9.18, `patch/` le code Java de remplacement (`N78Monitor`, `LinkClassifier`) et `tools/repack.py` l'injecte en tête de l'APK.
Le workflow `.github/workflows/build-patch.yml` compile, teste, signe et publie l'APK (artifact `SexyDataIcons-Radio-4_9_18-fixed`, ou Release sur un tag `v*`).
Instructions complètes (clé de signature, activation LSPosed, diagnostic) : [docs/PATCH-4.9.18-vraie-connexion.md](docs/PATCH-4.9.18-vraie-connexion.md).
Le workflow `build.yml` (projet Gradle 4.9.10) est inchangé.
