# 空白通行证 / Blank Pass v1.0.2

## 中文

本次更新修复酷安启用模块后的闪退、白屏，并完成代码审查和检查更新功能。

### 修复与优化

- 修复全局固定 UUID 导致 Fragment 标识冲突的问题。设备/安装身份生成入口仍返回稳定虚拟 UUID，页面、任务和请求 UUID 保持随机唯一。
- 移除不安全的 SystemProperties native getter Hook，避免 Android 17 ART 崩溃，保留公开 Java getter 拦截。
- 修复配置监听、实时身份更新、Android ID Cursor 漏拦截、MEID/广告 ID 格式、OAID 缓存供应器和 OAID/UDID 独立开关。
- 补齐 SDK_INT_FULL、SDK 字符串和预览版本显示，修正版本和暂停状态文案。
- 后台串行保存配置，缓存身份解析，减少重复字段写入、应用扫描和排序。

### 检查更新

启动时自动检查 GitHub 正式版；连接失败或没有更新时，当天不再自动请求。设置页支持随时手动重试，发现新版后通过系统默认浏览器打开 Release 页。不后台下载或安装 APK。

### 验证与升级

- 10 个单测通过；Debug/Release 构建通过；Lint 0 errors / 15 warnings。
- Xiaomi 13 / Android 17 / LSPosed 2.2.1 上，最终 Debug 包通过酷安 16.5.1 三次冷启动、栏目切换、滚动和检测器回归。正式 Release 已核对签名；未替换测试机原有 Debug 签名安装。
- 公开安装包沿用原 Release 签名，已安装正式版可覆盖更新。更新后请重启受保护应用。
- UUID 仅覆盖可识别身份生成入口；未知/混淆方法、已缓存值和纯 Native 路径不保证接管。完整验证范围见 [审查报告](https://github.com/Mizukami-Pro/BlankPass/blob/v1.0.2/docs/REVIEW_v1.0.2.md)。
- 配套检测器独立发布：[BlankPass-TestTarget](https://github.com/Mizukami-Pro/BlankPass-TestTarget/releases/latest)。

## English

This update fixes Coolapk crashes and blank screens with protection enabled, completes a code review, and adds update checks.

### Fixes and improvements

- Fix Fragment identity collisions caused by globally fixed UUIDs. Recognized device/installation identity generation still receives a stable virtual UUID; page, task, and request UUIDs remain random and unique.
- Remove unsafe SystemProperties native getter hooks to avoid Android 17 ART aborts while keeping public Java getter interception.
- Correct preference listeners, live identity updates, Android ID Cursor coverage, MEID/advertising ID formats, cached OAID suppliers, and independent OAID/UDID switches.
- Cover SDK_INT_FULL, legacy SDK strings, and preview display; correct version and paused-state labels.
- Save configuration serially off the main thread, cache decoded profiles, and reduce repeated field writes, package scans, and sorting.

### Update checks

Check stable GitHub releases on startup. A failed check or no newer release suppresses automatic requests for the rest of the local day. Manual retries remain available in Settings. Updates open in the default browser; there are no background APK downloads or installations.

### Validation and upgrade

- Ten unit tests pass; Debug and Release builds pass; Lint reports 0 errors / 15 warnings.
- The final Debug build passed three Coolapk 16.5.1 cold starts, tab switching, scrolling, and verifier regression on Xiaomi 13 / Android 17 / LSPosed 2.2.1. Release signing was verified; the test device retained its existing Debug installation.
- The public APK retains the previous Release signing key and supports in-place upgrades from the official build. Restart protected apps after upgrading.
- UUID coverage is limited to recognizable identity-generation paths. Unknown/obfuscated methods, cached identifiers, and native-only paths are not guaranteed. See the [review report](https://github.com/Mizukami-Pro/BlankPass/blob/v1.0.2/docs/REVIEW_v1.0.2.md) for details.
- The companion verifier remains separate: [BlankPass-TestTarget](https://github.com/Mizukami-Pro/BlankPass-TestTarget/releases/latest).

## Downloads / 下载

- `BlankPass-v1.0.2.apk` — versionCode 3, Android 8.0+, LibXposed API 102.
- SHA-256: `1883D38A7C2895DD0ABA6DEA2E54243A9A2E23AFD5D1DA87DA6A865066C048C6`
- `SHA256.txt` — checksum of the public Release APK.
- License / 许可证: GPL-3.0-only.
