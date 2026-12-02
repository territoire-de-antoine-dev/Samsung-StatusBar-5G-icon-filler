# Samsung Network Icon Styles — 2.0

A launcher-based Android interface for choosing native Samsung 5G drawable styles: original, AT&T, Verizon, T-Mobile. The catalog reads the installed SystemUI resource table; no carrier graphics are fabricated or bundled. Missing carrier resources remain unavailable. Native drawable PNG export includes carrier-specific 4G/LTE/5G resources found on the device.

Choose separate native normal and advanced 5G variants. The module preserves the real network class, and never modifies modem, SIM, emergency or signal strength state. Replacements retain the original drawable's dimensions and can reserve the lower 30% for traffic arrows. Exact layout compatibility depends on firmware. Original style is the default.

Enable the module in LSPosed with SystemUI scope, save a style and restart the device normally. A read-only provider delivers private style settings to SystemUI; it does not depend on world-readable preferences. If unavailable, stock icons are retained. The module requires legacy resource hooks. No on-device Android 17 verification yet.

## Build
GitHub Actions builds and verifies a debug-signed APK and uploads it as an artifact. Debug signing keys may vary between runners, so Android may require uninstalling an older debug build before installation.
