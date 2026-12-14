# Blank Pass / 空白通行证

[简体中文](README.md) | [English](README_EN.md)

[![License: GPL-3.0-only](https://img.shields.io/badge/License-GPL--3.0--only-blue.svg)](LICENSE)
[![GitHub release](https://img.shields.io/github/v/release/Mizukami-Pro/BlankPass)](https://github.com/Mizukami-Pro/BlankPass/releases/latest)
[![LSPosed API](https://img.shields.io/badge/LSPosed%20API-102-3DDC84)](https://github.com/LSPosed/LSPosed)

Blank Pass is a modern LSPosed / LibXposed privacy module for Android. It works only inside the scopes selected by the user and supplies each scoped app with a stable, internally consistent virtual device identity. When an app reads Android ID, a locally generated UUID, UDID/IMEI, OAID, device model, system version, or device fingerprint, it receives the module's pre-generated virtual values instead of the real device identifiers.

> All device models, Android IDs, UUIDs, IMEIs, OAIDs, and fingerprints shown in the screenshots are demo data. They are not taken from a real device.

Author: **水上优择** · [Coolapk](https://www.coolapk.com/u/3814272) · [GitHub](https://github.com/Mizukami-Pro)

## Highlights

- **Per-app isolation**: every scoped app can receive its own independent identity.
- **Stable and consistent identity**: Android ID, Build fields, system version, OAID, and fingerprint come from one device template, avoiding contradictory combinations.
- **Field-level control**: seven switches independently control Android ID, installation UUID, UDID/IMEI, OAID, device model, system version, and device fingerprint.
- **Live updates**: field changes and identity regeneration are propagated through Remote Preferences and can reach running target processes.
- **Material 3 UI**: dynamic color, dark mode, long-press field copying, and automatic Chinese/English localization.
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

### 4. Chinese/English UI and dark mode

The app name and UI follow the system language and display as “空白通行证” or “Blank Pass”. The UI supports dark mode, dynamic color, and long-press copying. The Settings page includes the author card and links to Coolapk and GitHub.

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
| Local UUID | `UUID.randomUUID()` |
| UDID / IMEI | `Build.SERIAL`, `Build.getSerial()`, `TelephonyManager.getDeviceId/getImei/getMeid/getSerial` |
| Serial number | Build fields, Telephony serials, and SystemProperties serial properties |
| OAID | MSA `IIdentifier`, `MdidSdkHelper.InitSdk` callback proxy, and common vendor OAID/VAID/AAID classes |
| Device model | `Build.MANUFACTURER/BRAND/MODEL/DEVICE/PRODUCT/BOARD/HARDWARE` |
| Android version | `Build.VERSION.RELEASE/SDK_INT/SECURITY_PATCH/INCREMENTAL` |
| Device fingerprint | `Build.FINGERPRINT/ID/DISPLAY` |
| Java properties | `android.os.SystemProperties.get/getInt/getLong` and the corresponding native getters |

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

1. Download `BlankPass-v1.0.1.apk` from [GitHub Releases](https://github.com/Mizukami-Pro/BlankPass/releases/latest).
2. Install the APK, open LSPosed Manager, and enable “空白通行证 / Blank Pass”.
3. Open the module and wait until the home screen shows “LSPosed connected”.
4. Enable the target app on the Apps page, or select it manually in LSPosed Manager.
5. Force-stop and reopen the target app so the hooks are installed in its process.

> Restart target apps after updating the module APK. Field switches and identity regeneration usually refresh live, but app-level caches are outside the module's control.

## Companion verification tool

The verification app used for device testing is available as a separate open-source repository:

- Repository: [Mizukami-Pro/BlankPass-TestTarget](https://github.com/Mizukami-Pro/BlankPass-TestTarget)
- Functions: reads Android ID, Build fields, UUID, Serial, Telephony, SystemProperties, and an MSA OAID test stub
- Usage: add the verifier to the Blank Pass scope, then compare its report before and after protection

| Outside the scope | After adding to the scope and restarting |
|---|---|
| <img src="docs/screenshots/demo/test-target-en.png" width="340" alt="Raw verifier report" /> | Run the same verifier again to check the virtual identity supplied by the module. |

## Known limitations

- Android does not define a single OAID standard. Blank Pass covers MSA and common vendor SDKs, but completely private or native-only OAID implementations may bypass it.
- If an app calls NDK `__system_property_get()` directly, reads low-level files, talks to system services over Binder, or uses server-side identity data, Java-layer hooks cannot guarantee coverage.
- Changing `Build.VERSION.SDK_INT` affects an app's compatibility decisions. The generator only selects a virtual SDK that is not newer than the real device, but some apps may still behave unexpectedly.
- Virtual identities are a privacy tool, not a guarantee against every side channel. Do not use this project to bypass banking, DRM, risk-control systems, or terms of service.
- This is not a system-wide “blank pass” feature. It does not change system settings and does not affect apps outside the selected scope.

## Compatibility and verification

- Real-device Hook verification completed on Xiaomi 13, Android 17 / SDK 37, LSPosed 2.2.1 / API 102.
- Chinese/English UI, dark mode, identity details, and the launcher icon were verified on an Android 8.1 / API 27 emulator.
- Five unit tests pass; Debug and Release builds pass; Lint reports 0 errors and only non-blocking warnings.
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
└── ui/             # Compose Material 3 screens and theme

app/src/main/res/
├── values/             # Default Chinese strings
├── values-en/          # English strings
├── mipmap-anydpi-v26/  # Adaptive icon
├── mipmap-*/           # Density-specific launcher icons
└── drawable/           # Monochrome icon and graphics

docs/screenshots/       # Documentation screenshots
test-target/            # Moved to a separate repository
```

## Release information

- Latest version: `1.0.1 (2)`
- Release: <https://github.com/Mizukami-Pro/BlankPass/releases/latest>
- APK SHA-256: `8F6E61C700267D3A2E7633C6F7F31D885D6C0BAE29D1D73CBF7A39297F5084D8`
- Checksum file is attached to the GitHub Release
- Companion verifier: <https://github.com/Mizukami-Pro/BlankPass-TestTarget>

## License

Copyright (C) 2026 水上优择

This project is licensed under the **GNU General Public License v3.0 only (GPL-3.0-only)**. You may use, modify, and distribute it under GPL-3.0; modified distributions must include the corresponding source code and retain the same license. See [LICENSE](LICENSE) for the full text. Third-party components remain under their respective licenses; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
