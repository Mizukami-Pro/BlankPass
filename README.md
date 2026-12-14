# 空白通行证 / Blank Pass

[简体中文](README.md) | [English](README_EN.md)

[![License: GPL-3.0-only](https://img.shields.io/badge/License-GPL--3.0--only-blue.svg)](LICENSE)
[![GitHub release](https://img.shields.io/github/v/release/Mizukami-Pro/BlankPass)](https://github.com/Mizukami-Pro/BlankPass/releases/latest)
[![LSPosed API](https://img.shields.io/badge/LSPosed%20API-102-3DDC84)](https://github.com/LSPosed/LSPosed)

空白通行证是一个面向 Android 的现代 LSPosed / LibXposed 隐私模块。它只在用户选定的作用域应用内工作，为每个应用提供稳定、内部一致的虚拟设备身份。当应用读取 Android ID、本地 UUID、UDID/IMEI、OAID、机型、系统版本或设备指纹时，它得到的是模块预置的虚拟值，而不是真实设备信息。

> 本文截图中的机型、Android ID、UUID、IMEI、OAID 和指纹均为演示数据，不是任何真实设备的信息。

作者：**水上优择** · [Coolapk](https://www.coolapk.com/u/3814272) · [GitHub](https://github.com/Mizukami-Pro)

## 核心能力

- **按应用隔离**：每个作用域应用可以拥有独立身份，互不串联。
- **身份稳定且一致**：Android ID、构建字段、系统版本、OAID 和指纹来自同一套机型模板，不会出现“Pixel 的机型 + 小米的指纹”这类矛盾组合。
- **字段级控制**：7 个开关分别控制 Android ID、安装 UUID、UDID/IMEI、OAID、机型、系统版本和设备指纹。
- **实时更新**：字段开关和重新生成身份通过 Remote Preferences 同步到目标进程；运行中的应用也可以收到更新。
- **Material 3 界面**：支持动态取色、深色模式、长按复制身份字段、中英文自动切换。
- **现代 LSPosed API**：使用 LibXposed API 102，不使用旧版 XposedBridge。
- **开源可审计**：完整源码以 GPL-3.0-only 发布，配套检测工具也独立开源。

## 功能详解

### 1. 默认身份与单应用身份

模块首次连接 LSPosed 后会生成一套默认虚拟身份。未单独配置的应用使用默认身份；在“应用”页打开某个应用的开关后，模块会为该应用生成独立身份，并请求 LSPosed 将其加入作用域。

### 2. 一整套一致的设备画像

虚拟身份不是逐字段随机拼接，而是从机型模板生成。同一个身份内会保持以下字段相互匹配：

- 厂商、品牌、机型、设备代号、Product、Board、Hardware
- Android 版本、SDK_INT、安全补丁、Build ID、增量版本、Display ID
- Bootloader、Radio、Build 标签、构建用户等构建字段
- `Build.FINGERPRINT`
- Android ID、安装 UUID、UDID、序列号、OAID、VAID、AAID

生成器只会选择不高于真实设备 SDK 的虚拟版本，降低应用误调用不存在系统 API 的风险。

### 3. 字段级开关

设置页可以单独关闭某一类采集项：

| 开关 | 关闭后的行为 |
|---|---|
| Android ID | 目标应用读回真实 Android ID |
| 安装 UUID | `UUID.randomUUID()` 恢复原始行为 |
| UDID / IMEI | Serial、IMEI、MEID、DeviceId 恢复原始调用 |
| OAID | 不再代理 MSA / 厂商 OAID 接口 |
| 机型信息 | Build 机型字段恢复真实值 |
| 系统版本 | 版本、SDK、安全补丁等恢复真实值 |
| 设备指纹 | Fingerprint、Build.ID、Display 恢复真实值 |

关闭一个字段不会影响其他字段的虚拟身份。

### 4. 中英文与深色模式

应用名称和界面会跟随系统语言显示为“空白通行证”或“Blank Pass”。界面支持深色模式、动态取色和身份详情长按复制。设置页下方提供作者信息、Coolapk 和 GitHub 主页入口。

## 界面演示

> 截图使用 Debug 演示入口的合成数据，不包含真实设备标识；生成方法见 [docs/DEMO.md](docs/DEMO.md)。

### 首页

| 中文 | English |
|---|---|
| <img src="docs/screenshots/demo/home-zh.png" width="340" alt="中文首页" /> | <img src="docs/screenshots/demo/home-en.png" width="340" alt="English home" /> |

### 作用域应用

<img src="docs/screenshots/demo/apps-zh.png" width="360" alt="作用域应用" />

打开开关后，应用会被加入 LSPosed 作用域，并获得一套独立的虚拟身份。

### 完整虚拟身份

| 标识符与设备信息 | 系统版本与设备指纹 |
|---|---|
| <img src="docs/screenshots/demo/identity-zh.png" width="340" alt="虚拟身份详情" /> | <img src="docs/screenshots/demo/identity-bottom-zh.png" width="340" alt="完整身份字段" /> |

身份详情会展示应用实际会读到的整套字段。长按任意字段即可复制。

### 字段开关与作者信息

| 字段开关 | 作者信息 |
|---|---|
| <img src="docs/screenshots/demo/settings-zh.png" width="340" alt="字段开关" /> | <img src="docs/screenshots/demo/settings-bottom-zh.png" width="340" alt="作者信息" /> |

### 深色模式与工作方式

| 深色首页 | 工作方式 |
|---|---|
| <img src="docs/screenshots/demo/home-dark-zh.png" width="340" alt="深色模式" /> | <img src="docs/screenshots/demo/home-bottom-zh.png" width="340" alt="工作方式" /> |

## 覆盖范围

| 采集项 | 覆盖入口 |
|---|---|
| Android ID | `Settings.Secure.getString`、`getStringForUser`、Secure Settings 的 ContentResolver 查询包装 |
| 本地 UUID | `UUID.randomUUID()` |
| UDID / IMEI | `Build.SERIAL`、`Build.getSerial()`、`TelephonyManager.getDeviceId/getImei/getMeid/getSerial` |
| 序列号 | Build 字段、Telephony 序列号、SystemProperties 序列号属性 |
| OAID | MSA `IIdentifier` 接口、`MdidSdkHelper.InitSdk` 回调代理、常见厂商 OAID/VAID/AAID 类 |
| 机型 | `Build.MANUFACTURER/BRAND/MODEL/DEVICE/PRODUCT/BOARD/HARDWARE` |
| 系统版本 | `Build.VERSION.RELEASE/SDK_INT/SECURITY_PATCH/INCREMENTAL` |
| 设备指纹 | `Build.FINGERPRINT/ID/DISPLAY` |
| Java 属性读取 | `android.os.SystemProperties.get/getInt/getLong` 及对应 native getter |

## 工作方式

1. 在“应用”页选择目标应用，或直接在 LSPosed 管理器中把应用加入模块作用域。
2. 模块为该应用生成并保存一套独立虚拟身份。
3. 目标应用启动后，LibXposed Hook 在进程内替换 Build 字段、系统属性、标识符读取和 OAID SDK 回调。
4. 应用读取到的是同一套稳定虚拟值；如果关闭某个字段开关，只有该字段恢复真实值。
5. 重新生成身份时，运行中的目标应用可以通过 Remote Preferences 收到更新；部分应用仍可能缓存启动时读取的值，建议重启应用。

## 环境要求

- Android 8.0（API 26）或更高版本
- 已安装并启用支持 LibXposed API 102 的现代 LSPosed
- 目标应用已加入模块作用域
- 无需修改系统全局设备信息

## 安装

1. 从 [GitHub Releases](https://github.com/Mizukami-Pro/BlankPass/releases/latest) 下载 `BlankPass-v1.0.1.apk`。
2. 安装 APK，打开 LSPosed 管理器并启用“空白通行证 / Blank Pass”。
3. 打开模块，等待首页显示“LSPosed 已连接”。
4. 在“应用”页启用目标应用，或在 LSPosed 管理器中手动勾选作用域。
5. 强制停止并重新打开目标应用，使 Hook 在目标进程中生效。

> 更新 APK 后建议重启目标应用。字段开关和身份重新生成通常可以实时生效，但应用自身的缓存不受模块控制。

## 配套检测工具

真机 / 模拟器验收使用的检测应用已独立开源：

- 仓库：[Mizukami-Pro/BlankPass-TestTarget](https://github.com/Mizukami-Pro/BlankPass-TestTarget)
- 功能：读取 Android ID、Build 字段、UUID、Serial、Telephony、SystemProperties 和 MSA OAID 测试桩
- 用途：将检测器加入 Blank Pass 作用域后，对比加入前后的报告，确认虚拟身份是否生效

| 未加入作用域 | 加入作用域并重启后 |
|---|---|
| <img src="docs/screenshots/demo/test-target-zh.png" width="340" alt="检测器原始报告" /> | 使用同一检测器重新采集，即可核对模块下发的虚拟身份。 |

## 已知限制

- Android 没有统一的 OAID 标准。模块覆盖 MSA 和常见厂商 SDK，但完全私有或纯 Native 的 OAID 实现可能绕过。
- 应用如果直接调用 NDK `__system_property_get()`、读取底层文件、通过 Binder 直连系统服务或使用服务端下发身份，Java 层 Hook 无法保证覆盖。
- 修改 `Build.VERSION.SDK_INT` 会影响目标应用的兼容性判断。生成器只选择不高于真实设备的虚拟 SDK，但个别应用仍可能表现异常。
- 虚拟身份用于隐私保护，不能保证阻止所有侧信道推断；请勿用于绕过银行、DRM、风控或服务条款。
- 本项目不是系统级“空白通行证”，不会修改系统设置，也不会影响作用域之外的应用。

## 兼容性与验证

- 已在 Xiaomi 13、Android 17 / SDK 37、LSPosed 2.2.1 / API 102 上完成真机 Hook 验收。
- 已在 Android 8.1 / API 27 模拟器完成中英文 UI、深色模式、身份详情和图标回归。
- 5 个单元测试通过；Debug / Release 构建通过；Lint 为 0 errors，仅保留非阻塞警告。
- 发布 APK 使用专用 release keystore 签名，证书 SHA-256 为 `554d3b08567799f947ddda0904e9417624a2dc23290d5e6513636dcabc62a28e`。

## 构建

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:assembleRelease
.\gradlew.bat :app:lintDebug
```

Release 构建读取本地 `release-signing/keystore.properties`。该目录已在 `.gitignore` 中排除，发布者必须备份密钥；后续版本必须沿用同一密钥，否则已安装用户无法覆盖升级。

## 项目结构

```text
app/src/main/java/com/blankpass/lsposed/
├── config/         # 字段开关与 Remote Preferences 键
├── data/           # XposedService、作用域和 UI 数据层
├── hook/           # LibXposed API 102 入口与各采集路径 Hook
├── identity/       # 设备模板、身份生成器、JSON 映射
└── ui/             # Compose Material 3 页面与主题

app/src/main/res/
├── values/             # 中文默认字符串
├── values-en/          # 英文字符串
├── mipmap-anydpi-v26/  # Adaptive Icon
├── mipmap-*/           # 各密度兼容图标
└── drawable/           # 单色主题图标与图形资源

docs/screenshots/       # 本文演示图
test-target/            # 已拆分为独立仓库，不再位于主仓库
```

## 发布信息

- 最新版本：`1.0.1 (2)`
- Release：<https://github.com/Mizukami-Pro/BlankPass/releases/latest>
- APK SHA-256：`8F6E61C700267D3A2E7633C6F7F31D885D6C0BAE29D1D73CBF7A39297F5084D8`
- 校验文件随 Release 提供
- 配套检测工具：<https://github.com/Mizukami-Pro/BlankPass-TestTarget>

## 许可证

Copyright (C) 2026 水上优择

本项目采用 **GNU General Public License v3.0 only（GPL-3.0-only）** 开源。你可以依据 GPL-3.0 使用、修改和分发本项目；分发修改版本时必须提供对应源代码并保留相同许可证。完整条款见 [LICENSE](LICENSE)。第三方组件继续适用其各自许可证，详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
