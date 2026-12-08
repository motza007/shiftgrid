# ShiftGrid v1.0.0 — QA & Release Verification Report

- **Package ID:** `com.pmdeveloper.shiftgrid`
- **Target SDK / Compile SDK / Min SDK:** `36` / `34` / `26`
- **Design System:** Pearl-Blush Light (`#FDF6FC`) + Orchid (`#C026D3`) 2.5D Satin Slab Frosted Liquid Glass (EN/TH 1-tap toggle, Light default + Dark toggle, `ic_menu` drawer)
- **Monetization:** Play Billing `8.0.0` (`shiftgrid_pro_lifetime` `฿79` / `$2.49`) + AdMob Rewarded 24h Pass (`ca-app-pub-9345246520898076/1249551101`) + UMP `3.1.0`

## Verification Evidence
- **Host Unit Tests:** `HostShiftGridTest` (`-ea`) — **2/2 PASSED** (1.5x OT, night-shift allowance, 2x holiday pay + 3x holiday OT, and `.xlsx` payroll export).
- **Gradle Release Build (`8.14` / AGP `8.7.2`):** `assembleRelease bundleRelease --no-daemon` -> **BUILD SUCCESSFUL** (51 tasks, R8 `minifyEnabled true` + `shrinkResources true`).
- **Signed AAB (`release_out/shiftgrid-release.aab`):** `4,374,531` bytes — `jarsigner -verify` **jar verified** (`CN=PM Developer, OU=Apex Studio`).
- **16 KB APK (`release_out/shiftgrid-release.apk`):** `2,585,719` bytes — `zipalign -c -P 16 4` exit `0`, `apksigner verify` exit `0` (SHA-256 `fd7f6cd54638fe50deda6bf31b0289e1b0eacf3fa69c23e90e874eeaef81d4c5`).
- **Device Status:** Emulator/BlueStacks ADB unavailable during morning run (`bst.enable_adb_access=0`, MIUI `INSTALL_FAILED_VERIFICATION_FAILURE` on locked `220333QAG`); host shift/OT math, `.xlsx` writer & Gradle/R8/16KB gates 100% verified.
