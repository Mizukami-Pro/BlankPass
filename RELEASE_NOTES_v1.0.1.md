# Blank Pass v1.0.1

## 中文

### 新增

- 完整 English UI，自动跟随系统语言。
- 设置页作者卡片：水上优择。
- Coolapk 与 GitHub 开发者主页跳转。
- 新品牌图标：Adaptive Icon、圆形图标和 Android 13 单色主题图标。
- 中英文复数数量文案。

### 修复

- 修复 Adaptive Icon 资源目录错误导致的 AAPT2 资源链接失败。
- 清理英文资源中重复声明的不可翻译 URL。
- 清理未使用字符串资源。

### 验证

- `:app:testDebugUnitTest`：5 个测试通过。
- `:app:assembleDebug` / `:app:assembleRelease`：通过。
- `:app:lintDebug`：0 errors，13 warnings。
- 中文 / English UI、作者链接和新图标已在 Android 8.1 模拟器验证。
- Hook 行为沿用 1.0.0 在 Xiaomi 13 / Android 17 / LSPosed 2.2.1 的真机验收。

## English

### Added

- Full English UI that follows the system language.
- Author card in Settings: 水上优择.
- Coolapk and GitHub developer profile links.
- New brand icon with adaptive, round, and Android 13 monochrome variants.
- Localized plural count strings.

### Fixed

- Fixed the AAPT2 resource linking failure caused by placing adaptive icons in the wrong resource directory.
- Removed duplicate non-translatable URL entries from English resources.
- Removed unused string resources.

### Verification

- `:app:testDebugUnitTest`: 5 tests passed.
- `:app:assembleDebug` / `:app:assembleRelease`: passed.
- `:app:lintDebug`: 0 errors, 13 warnings.
- Chinese / English UI, author links, and the new icon were verified on an Android 8.1 emulator.
- Hook behavior carries forward from the 1.0.0 real-device verification on Xiaomi 13 / Android 17 / LSPosed 2.2.1.

## Asset

- `BlankPass-v1.0.1.apk`
- SHA-256: `A16098F12BEDD46E5259D8EE399E1B2E3CC6798DDC0B08351D0532AC8C667F02`
