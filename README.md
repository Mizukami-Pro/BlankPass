# 空白通行证 / Blank Pass

[![License: GPL-3.0-only](https://img.shields.io/badge/License-GPL--3.0--only-blue.svg)](LICENSE) [![GitHub release](https://img.shields.io/github/v/release/Mizukami-Pro/BlankPass)](https://github.com/Mizukami-Pro/BlankPass/releases/latest)

“空白通行证”是一个现代 LSPosed / LibXposed 模块，为作用域应用提供稳定、相互一致的虚拟设备身份。应用读取 Android ID、UDID/IMEI、OAID、机型、系统版本或设备指纹时，模块返回预置的虚拟值，而不是真实设备信息。

应用名会随系统语言自动切换为“空白通行证”或“Blank Pass”。

作者：**水上优择**

- [Coolapk 主页](https://www.coolapk.com/u/3814272)
- [GitHub 主页](https://github.com/Mizukami-Pro)

完整版本记录见 [CHANGELOG.md](CHANGELOG.md)。

## 特性

- 每个作用域应用拥有独立虚拟身份
- 默认身份 + 单应用身份双重管理
- Android ID、安装 UUID、UDID/IMEI、序列号、OAID/VAID/AAID
- 品牌、厂商、机型、设备代号、Product、主板、硬件
- Android 版本、SDK_INT、安全补丁、Build ID、增量版本
- 完整 `Build.FINGERPRINT`
- 进程内 `Build` / `Build.VERSION` 静态 final 字段替换
- Java `SystemProperties` 公开入口与 native getter 双路径拦截
- 7 个字段级开关，支持 Remote Preferences 实时更新
- 完整中文 / English 界面，自动跟随系统语言
- Material 3 界面，支持动态取色、深色模式和身份详情长按复制
- 设置页显示作者信息，并提供 Coolapk / GitHub 主页跳转
- 新品牌图标，包含 Adaptive Icon 与 Android 13 单色主题图标
- 使用 LibXposed API 102，不使用旧版 XposedBridge

## 环境要求

- Android 8.0（API 26）或更高版本
- 已安装并启用现代 LSPosed，框架支持 LibXposed API 102
- 目标应用必须加入模块作用域
- 已在 Xiaomi 13、Android 17 / SDK 37、LSPosed 2.2.1 / API 102 上完成真机 Hook 验收
- 1.0.1 的中英文界面、作者跳转和新图标已在 Android 8.1 模拟器完成 UI 回归

## 安装

1. 从 [GitHub Releases](https://github.com/Mizukami-Pro/BlankPass/releases/latest) 下载并安装 `BlankPass-v1.0.1.apk`。
2. 打开 LSPosed 管理器，在模块列表中启用“空白通行证 / Blank Pass”。
3. 打开模块，等待首页显示 LSPosed 已连接。
4. 在“应用”页搜索应用并打开保护开关，或者直接在 LSPosed 管理器中把目标应用加入模块作用域。
5. 第一次加入作用域后，强制停止并重新打开目标应用。

> 模块 APK 更新后建议重启目标应用。字段开关和身份重新生成会通过 Remote Preferences 实时生效，通常不需要重启目标应用。

## 使用逻辑

### 默认身份

第一次连接 LSPosed 后，模块会根据当前真实 SDK 选择不高于本机版本的设备模板，生成一套默认身份。尚未单独生成身份的作用域应用使用默认身份。

### 单个应用身份

在“应用”页打开某个应用的开关时，模块会：

1. 调用 LSPosed 的动态作用域请求。
2. 为该应用生成一套独立身份。
3. 写入 Remote Preferences。
4. 目标应用下一次启动时读取该身份。

已经运行的目标应用重新生成身份后，会通过 Remote Preferences 监听更新内存配置和静态 Build 字段；部分应用仍可能缓存启动时读取的值。

### 字段开关

“设置”页可以单独关闭某一类采集项。关闭后，该字段的 Hook 会直接放行原始调用，其他字段继续使用虚拟身份。真机已验证关闭“系统版本”后，`Build.VERSION` 与 `SystemProperties` 的版本字段回读真实 Android 17；重新开启后恢复虚拟值。

## 覆盖范围

| 采集项 | 覆盖入口 |
|---|---|
| Android ID | `Settings.Secure.getString`、`getStringForUser`、Secure Settings 的 ContentResolver 查询包装 |
| 本地 UUID | `UUID.randomUUID()` |
| UDID / IMEI | `Build.SERIAL`、`Build.getSerial()`、`TelephonyManager.getDeviceId/getImei/getMeid/getSerial` |
| 序列号 | `Build` 字段、Telephony 序列号、SystemProperties 序列号属性 |
| OAID | MSA `IIdentifier` 接口、`MdidSdkHelper.InitSdk` 回调代理、常见厂商 OAID/VAID/AAID 类 |
| 机型 | `Build.MANUFACTURER/BRAND/MODEL/DEVICE/PRODUCT/BOARD/HARDWARE` |
| 系统版本 | `Build.VERSION.RELEASE/SDK_INT/SECURITY_PATCH/INCREMENTAL` |
| 设备指纹 | `Build.FINGERPRINT/ID/DISPLAY` |
| Java 属性读取 | `android.os.SystemProperties.get/getInt/getLong` 及对应 native getter |

## 已知限制

- Android 没有统一 OAID 标准。模块覆盖 MSA 和常见厂商 SDK，但完全私有或纯 Native 的 OAID 实现可能绕过。
- 应用如果直接调用 NDK `__system_property_get()`、读取底层文件、通过系统 Binder 或服务端下发身份，模块的 Java 层 Hook 无法保证覆盖。
- 修改 `Build.VERSION.SDK_INT` 会影响目标应用的功能判断。生成器只选择不高于真实设备的虚拟 SDK，降低风险，但个别应用仍可能出现兼容性问题。
- 这是一项隐私保护工具，不能保证目标应用不会通过其他侧信道推断真实设备；不要用于绕过银行、DRM、风控或服务条款。

## 构建

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
.\gradlew.bat :app:lintDebug
```

产物：

- Debug：`app/build/outputs/apk/debug/app-debug.apk`
- Release：`app/build/outputs/apk/release/app-release.apk`
- 公共 Release 使用本地 `release-signing/keystore.properties` 指定的专用 release keystore 签名。该目录已加入 `.gitignore`，发布前必须备份；后续版本必须沿用同一密钥。

## 项目结构

```text
app/src/main/java/com/blankpass/lsposed/
├── config/         # 开关与 Remote Preferences 键
├── data/           # XposedService、LSPosed 作用域和 UI 数据层
├── hook/           # LibXposed API 102 入口与各采集路径 Hook
├── identity/       # 设备模板、身份生成器、JSON 映射
└── ui/             # Compose Material 3 页面与主题

app/src/main/res/
├── values/         # 中文默认字符串
├── values-en/      # 英文字符串
├── mipmap-anydpi-v26/ # Adaptive Icon
├── mipmap-xxxhdpi/
└── drawable/

test-target/        # 开发用真机/模拟器验收应用
docs/screenshots/   # README 截图
```

## 界面截图

| English | 中文 |
|---|---|
| ![English home](docs/screenshots/en-home.png) | ![中文作者卡片](docs/screenshots/zh-settings-author.png) |
| ![English author card](docs/screenshots/en-settings-author.png) | ![应用图标](docs/screenshots/app-icon-512.png) |

## 真机 Hook 验收

![Release 真机验收](docs/screenshots/real-device-verification.png)

真机已验证：

- Android ID、UUID、IMEI/MEID/DeviceId、Build.SERIAL、Build.getSerial
- MSA OAID、VAID、AAID、UDID
- 机型、设备代号、Product、主板、硬件
- Android 版本、SDK_INT、安全补丁、Build ID、Display、Fingerprint
- Java `SystemProperties` 的机型、版本、SDK、指纹
- 身份实时重新生成与字段开关回读

## 发布文件

- GitHub Releases：<https://github.com/Mizukami-Pro/BlankPass/releases/latest>
- APK：`BlankPass-v1.0.1.apk`
- 版本：`1.0.1 (2)`
- 大小：`9719630` bytes
- SHA-256：`8F6E61C700267D3A2E7633C6F7F31D885D6C0BAE29D1D73CBF7A39297F5084D8`
- 签名证书 SHA-256：`554d3b08567799f947ddda0904e9417624a2dc23290d5e6513636dcabc62a28e`
- 校验文件：`SHA256.txt`（随 Release 上传）

## GitHub Release

- 标签：`v1.0.1`
- Release 文案：[RELEASE_NOTES_v1.0.1.md](RELEASE_NOTES_v1.0.1.md)
- 发布资产：`BlankPass-v1.0.1.apk`、`SHA256.txt`

`dist/BlankPass-v1.0.0.apk` 仅保留为本地版本归档，不随新 Release 上传。

## 当前验证状态

- `:app:testDebugUnitTest`：通过（5 个测试，0 failures / 0 errors）
- `:app:assembleDebug`：通过
- `:app:assembleRelease`：通过
- `:app:lintDebug`：0 errors，13 warnings（非阻塞）
- Release APK 已确认包含：
  - `META-INF/xposed/module.prop`
  - `META-INF/xposed/java_init.list`
  - `module.prop` 为 API 102
  - `com.blankpass.lsposed.hook.BlankPassModule`
  - 中文 / English 字符串资源
  - Adaptive Icon 与单色主题图标
- 1.0.1 UI 回归：
  - 中文首页、设置页和作者卡片正常
  - 英文首页、Apps、Settings 和作者卡片正常
  - Coolapk / GitHub 链接可打开系统浏览器
  - 新图标在应用信息页正常显示

## 许可证

Copyright (C) 2026 水上优择

本项目采用 **GNU General Public License v3.0 only（GPL-3.0-only）**。你可以依据 GPL-3.0 使用、修改和分发本项目；分发修改版本时必须提供对应源代码并保留相同许可证。完整条款见 [LICENSE](LICENSE)。第三方组件继续适用其各自许可证，详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

This project is licensed under the **GNU General Public License v3.0 only (GPL-3.0-only)**. See [LICENSE](LICENSE) for the full text. Third-party components remain under their respective licenses; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
