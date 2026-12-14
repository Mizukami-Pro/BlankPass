# Blank Pass / 空白通行证

[简体中文](README.md) | [English](README_EN.md)

[![License: GPL-3.0-only](https://img.shields.io/badge/License-GPL--3.0--only-blue.svg)](LICENSE)
[![GitHub release](https://img.shields.io/github/v/release/Mizukami-Pro/BlankPass)](https://github.com/Mizukami-Pro/BlankPass/releases/latest)
[![LSPosed API](https://img.shields.io/badge/LSPosed%20API-102-3DDC84)](https://github.com/LSPosed/LSPosed)

Blank Pass is a modern LSPosed / LibXposed privacy module for Android. It generates and stores a stable, internally consistent virtual device identity for each selected app. Within the paths listed below, Android ID, identity-generation UUIDs, UDID/IMEI, OAID, model, system version, and fingerprint receive virtual values. Device and OS combinations come from built-in templates; identifier strings are randomly generated in the expected format and saved for subsequent reads.

> All device models, Android IDs, UUIDs, IMEIs, OAIDs, and fingerprints shown in the screenshots are demo data. They are not taken from a real device.

Author: **水上优择** · [Coolapk](https://www.coolapk.com/u/3814272) · [GitHub](https://github.com/Mizukami-Pro)

## Highlights

- **Per-app isolation**: every scoped app can receive its own independent identity.
- **Stable and consistent identity**: Android ID, Build fields, system version, OAID, and fingerprint come from one device template, avoiding contradictory combinations.
- **Field-level control**: seven switches independently control Android ID, installation UUID, UDID/IMEI, OAID, device model, system version, and device fingerprint.
- **Live updates**: field changes and identity regeneration are propagated through Remote Preferences and can reach running target processes.
- **Material 3 UI**: dynamic color, dark mode, long-press field copying, and automatic Chinese/English localization.
- **Update checks**: check GitHub stable releases on startup, stop automatic retries for the day after failure or no update, retry manually, and open releases in the default browser.
- **Modern LSPosed API**: built on LibXposed API 102, not legacy XposedBridge.
- **Auditable and open source**: the full source is released under GPL-3.0-only, and the companion verification tool is separately open-sourced.

## Feature details

### 1. Default identity and per-app identity

After the module connects to LSPosed, it generates a default virtual identity. Apps without a dedicated identity use that default. When you enable an app on the Apps page, Blank Pass generates a separate identity for it and requests the scope from LSPosed.

### 2. A consistent virtual device profile

The identity is not assembled from unrelated random fields. It is generated from a device template and keeps the following fields consistent:

- Manufacturer, brand, model, device, product, board, and hardware
- Android version, SDK_INT, security patch, Build ID, incremental version, and Display ID
- Bootloader, radio, build tags, and build user
- `Build.FINGERPRINT`
- Android ID, installation UUID, UDID, serial, OAID, VAID, and AAID

The generator only selects a virtual SDK version that is not newer than the real device's SDK, reducing the risk of apps calling APIs that do not exist.

### 3. Field-level switches

The Settings page lets you disable one category at a time:

| Switch | Behavior when disabled |
|---|---|
| Android ID | The target app reads the real Android ID |
| Installation UUID | `UUID.randomUUID()` returns to its original behavior |
| UDID / IMEI | Serial, IMEI, MEID, and DeviceId use the real calls |
| OAID | MSA / vendor OAID interception is disabled |
| Device model | Build model fields return real values |
| System version | Version, SDK, security patch, and related fields return real values |
| Device fingerprint | Fingerprint, Build.ID, and Display return real values |

Turning off one field does not disable the other virtual fields.

A synthetic MSA supplier already cached by an app retains its last virtual values after protection is disabled, avoiding unexpected null returns. Reinitialize the SDK or restart the app to obtain the original supplier. Mixed field settings delegate unprotected values to the real supplier.

### 4. Chinese/English UI and dark mode

The app name and UI follow the system language and display as “空白通行证” or “Blank Pass”. The UI supports dark mode, dynamic color, and long-press copying. The Settings page includes the author card and links to Coolapk and GitHub.

### 5. Update checks

On startup or resume, Blank Pass checks this repository's latest stable GitHub Release. After a failed connection or no newer version, the result is saved by local calendar date and automatic requests stop for that day. A new day permits another check. The Settings button always permits a manual retry. When an update is found, a prompt shows its version and notes; confirmation opens the Release page in the default browser for the user to download. There are no background APK downloads or installations, and device identity data is not sent to the update endpoint.

## Screenshots

> The screenshots use synthetic data from the debug demo entry point and contain no real device identifiers. See [docs/DEMO.md](docs/DEMO.md) for the capture workflow.

### Home

| 中文 | English |
|---|---|
| <img src="docs/screenshots/demo/home-zh.png" width="340" alt="Chinese home" /> | <img src="docs/screenshots/demo/home-en.png" width="340" alt="English home" /> |

### Scoped apps

<img src="docs/screenshots/demo/apps-en.png" width="360" alt="Scoped apps" />

Enabling a switch adds the app to the LSPosed scope and gives it a separate virtual identity.

### Full virtual identity

| Identifiers and device | System and fingerprint |
|---|---|
| <img src="docs/screenshots/demo/identity-en.png" width="340" alt="Virtual identity details" /> | <img src="docs/screenshots/demo/identity-bottom-en.png" width="340" alt="Remaining identity fields" /> |

The identity sheet shows the complete set of values the target app will see. Long-press any field to copy it.

### Field switches and author information

| Field switches | Author information |
|---|---|
| <img src="docs/screenshots/demo/settings-en.png" width="340" alt="Field switches" /> | <img src="docs/screenshots/demo/settings-bottom-en.png" width="340" alt="Author information" /> |

### Dark mode and how it works

| Dark mode | How it works |
|---|---|
| <img src="docs/screenshots/demo/home-dark-en.png" width="340" alt="Dark mode" /> | <img src="docs/screenshots/demo/home-bottom-en.png" width="340" alt="How it works" /> |

## Coverage

| Identifier | Intercepted paths |
|---|---|
| Android ID | `Settings.Secure.getString`, `getStringForUser`, and Secure Settings ContentResolver query wrappers |
| Local UUID | `UUID.randomUUID()` within recognized identity-generation call chains such as `getInstallationId/getInstallationUuid/getDeviceId/getDeviceUuid/getUdid`; ordinary page, task, and request UUIDs remain random and unique |
| UDID / IMEI | `Build.SERIAL`, `Build.getSerial()`, `TelephonyManager.getDeviceId/getImei/getMeid/getSerial`; MEID uses 14 hexadecimal characters |
| Serial number | Build fields, Telephony serials, and SystemProperties serial properties |
| OAID | MSA `IIdentifier`, `MdidSdkHelper.InitSdk` callback proxy, and common vendor OAID/VAID/AAID classes |
| Advertising ID | Known Google / Huawei `AdvertisingIdClient.Info.getId()` returns a standard UUID; MSA AAID remains 32 hexadecimal characters |
| Device model | `Build.MANUFACTURER/BRAND/MODEL/DEVICE/PRODUCT/BOARD/HARDWARE` |
| Android version | `Build.VERSION.RELEASE/SDK_INT/SDK/SDK_INT_FULL/RELEASE_OR_PREVIEW_DISPLAY/SECURITY_PATCH/INCREMENTAL`, where present |
| Device fingerprint | `Build.FINGERPRINT/ID/DISPLAY` |
| Java properties | `android.os.SystemProperties.get/getInt/getLong` (native getters are not directly hooked, avoiding ART aborts) |

## How it works

1. Select a target app on the Apps page, or add it to the module scope in LSPosed Manager.
2. Blank Pass generates and stores a separate virtual identity for that app.
3. After the target app starts, LibXposed hooks replace Build fields, system properties, identifier reads, and OAID SDK callbacks inside the process.
4. The app receives one stable virtual profile. If a field switch is disabled, only that field returns to the real value.
5. When an identity is regenerated, running target apps can receive the update through Remote Preferences. Some apps may cache values read at startup; restarting the app is recommended.

## Requirements

- Android 8.0 (API 26) or later
- A modern LSPosed installation with LibXposed API 102 support
- The target app must be included in the module scope
- No global system device modifications are required

## Installation

1. Download the matching `BlankPass-v*.apk` from [GitHub Releases](https://github.com/Mizukami-Pro/BlankPass/releases/latest).
2. Install the APK, open LSPosed Manager, and enable “空白通行证 / Blank Pass”.
3. Open the module and wait until the home screen shows “LSPosed connected”.
4. Enable the target app on the Apps page, or select it manually in LSPosed Manager.
5. Force-stop and reopen the target app so the hooks are installed in its process.

> Restart target apps after updating the module APK. Field switches and identity regeneration usually refresh live, but app-level caches are outside the module's control.

## Companion verification tool

The verification app used for device testing is available as a separate open-source repository:

- Repository: [Mizukami-Pro/BlankPass-TestTarget](https://github.com/Mizukami-Pro/BlankPass-TestTarget)
- Functions: Android ID including Cursor reads, full version fields, identity UUIDs / ordinary UUID uniqueness, Serial, IMEI / MEID, SystemProperties, and MSA / advertising ID stubs. Stubs do not establish coverage of the real Google SDK or every vendor SDK.
- Usage: add the verifier to the Blank Pass scope, then compare its report before and after protection

| Outside the scope | After adding to the scope and restarting |
|---|---|
| <img src="docs/screenshots/demo/test-target-en.png" width="340" alt="Raw verifier report" /> | Run the same verifier again to check the virtual identity supplied by the module. |

## Known limitations

- Android does not define a single OAID standard. Blank Pass covers MSA and common vendor SDKs, but completely private or native-only OAID implementations may bypass it.
- UUID protection covers recognizable device or installation identity-generation paths. Obfuscated methods, unknown wrappers, and previously stored UUIDs are not guaranteed to be covered. Ordinary random UUIDs contain no real device data and retain their uniqueness to prevent page identity collisions and request errors.
- If an app calls NDK `__system_property_get()` directly, reads low-level files, talks to system services over Binder, or uses server-side identity data, Java-layer hooks cannot guarantee coverage.
- Changing `Build.VERSION.SDK_INT` affects an app's compatibility decisions. The generator only selects a virtual SDK that is not newer than the real device, but some apps may still behave unexpectedly.
- Virtual identities are a privacy tool, not a guarantee against every side channel. Do not use this project to bypass banking, DRM, risk-control systems, or terms of service.
- This is not a system-wide “blank pass” feature. It does not change system settings and does not affect apps outside the selected scope.

## Compatibility and verification

- Version 1.0.2 Debug passed core device regression on Xiaomi 13, Android 17 / SDK 37, LSPosed 2.2.1 / API 102: three Coolapk 16.5.1 cold starts, tab switching and scrolling, verifier virtual values, and identity regeneration in a running process.
- Chinese/English update prompts, same-day suppression after failure, manual retry, and default-browser navigation were checked on device. The newer-version prompt uses explicitly labeled synthetic data; next-day retries and version ordering are covered by behavior tests.
- Android 8.1 / API 27 emulator checks of bilingual UI, dark mode, identity details, and icons are from 1.0.1; old-system hooks were not revalidated in this round.
- Ten unit tests pass; Debug and Release builds pass; Lint reports 0 errors and 15 warnings. Release signing was verified; the test device retains its existing Debug signature and was not switched to Release.
- See the [1.0.2 review report](docs/REVIEW_v1.0.2.md) for scope, evidence, and limitations.
- The published APK is signed with a dedicated release keystore. Certificate SHA-256: `554d3b08567799f947ddda0904e9417624a2dc23290d5e6513636dcabc62a28e`.

## Build

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
.\gradlew.bat :app:lintDebug
```

Release builds read `release-signing/keystore.properties`. That directory is excluded by `.gitignore`; maintainers must back up the key. Future versions must use the same key, or existing installations cannot upgrade in place.

## Project structure

```text
app/src/main/java/com/blankpass/lsposed/
├── config/         # Field switches and Remote Preferences keys
├── data/           # XposedService, scope, and UI data layer
├── hook/           # LibXposed API 102 entry point and identifier hooks
├── identity/       # Device templates, identity generator, and JSON mapping
├── update/         # GitHub checks, date gating, and version comparison
└── ui/             # Compose Material 3 screens and theme

app/src/main/res/
├── values/             # Default Chinese strings
├── values-en/          # English strings
├── mipmap-anydpi-v26/  # Adaptive icon
├── mipmap-*/           # Density-specific launcher icons
└── drawable/           # Monochrome icon and graphics

docs/screenshots/       # Documentation screenshots
```

## Release information

- Current version: `1.0.2 (3)`
- Release: <https://github.com/Mizukami-Pro/BlankPass/releases/latest>
- Version 1.0.2 Release APK SHA-256: `1883D38A7C2895DD0ABA6DEA2E54243A9A2E23AFD5D1DA87DA6A865066C048C6`
- Release APK checksum: `dist/SHA256.txt`, attached to the Release; local Debug checksums are also recorded in `dist/SHA256-v1.0.2.txt`
- Companion verifier: <https://github.com/Mizukami-Pro/BlankPass-TestTarget>

## License

Copyright (C) 2026 水上优择

This project is licensed under the **GNU General Public License v3.0 only (GPL-3.0-only)**. You may use, modify, and distribute it under GPL-3.0; modified distributions must include the corresponding source code and retain the same license. See [LICENSE](LICENSE) for the full text. Third-party components remain under their respective licenses; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
