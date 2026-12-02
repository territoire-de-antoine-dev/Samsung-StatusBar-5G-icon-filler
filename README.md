# Samsung StatusBar 5G Icon Filler (Vzw Icons)

Legacy LSPosed module for Samsung SystemUI. Reuses existing Verizon network drawables when they are present in the installed firmware. It changes only the presentation of existing network indicators, not network connectivity.

## Build
GitHub Actions runs on pushes and can be started manually. Download the `VzwIcons-apk` artifact from a successful run. It contains the debug-signed APK.

## Requirements and limitations
A working LSPosed environment with legacy resource hooks is required. The module scope is SystemUI only (`com.android.systemui`). Resource names vary by firmware; missing resources are skipped. Android 17 / One UI compatibility has not been tested on-device. There is no launcher activity. Check LSPosed logs for `[VzwIcons]`. Disable the module if SystemUI becomes unstable.
