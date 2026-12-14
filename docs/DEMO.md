# Demo screenshots

All screenshots under `docs/screenshots/demo/` were regenerated for the README and use synthetic data. No real device identifiers are included.

The debug-only `DemoMainActivity` is available only in the debug source set. It supplies fixed virtual identities to the production Compose screens so that screenshots are deterministic and do not expose a test device.

Example capture command after installing the debug APK:

```powershell
adb shell am start -n com.blankpass.lsposed/com.blankpass.lsposed.ui.DemoMainActivity `
  --es screen home --es locale zh-CN
adb shell screencap -p /sdcard/home-zh.png
adb pull /sdcard/home-zh.png docs/screenshots/demo/home-zh.png
```

Supported `screen` values: `home`, `apps`, `settings`, `identity`, `updates`, `update-prompt`. The `locale` extra accepts `zh-CN` and `en-US`; add `--ez dark true` for a dark screenshot. Scroll manually for lower sections.

`updates` and `update-prompt` use a synthetic v1.0.3 entry explicitly labeled as a UI preview, not a published release. The prompt uses the production dialog and opens the repository's real releases page. Demo locale overrides supply Context, Configuration, and Resources together so Compose strings use the chosen language. The entire demo activity is excluded from Release APKs.

The 1.0.2 real-device review captures remain local under ignored `artifacts/`; they are not documentation screenshots.
