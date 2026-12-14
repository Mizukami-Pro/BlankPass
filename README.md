# 空白通行证 / Blank Pass

[简体中文](README.md) | [English](README_EN.md)

[![License: GPL-3.0-only](https://img.shields.io/badge/License-GPL--3.0--only-blue.svg)](LICENSE)
[![GitHub release](https://img.shields.io/github/v/release/Mizukami-Pro/BlankPass)](https://github.com/Mizukami-Pro/BlankPass/releases/latest)
[![LSPosed API](https://img.shields.io/badge/LSPosed%20API-102-3DDC84)](https://github.com/LSPosed/LSPosed)

空白通行证是一个面向 Android 的现代 LSPosed / LibXposed 隐私模块。它只在用户选定的作用域应用内工作，为每个应用生成并保存稳定、内部一致的虚拟设备身份。在下文覆盖的读取路径中，Android ID、身份用途 UUID、UDID/IMEI、OAID、机型、系统版本和设备指纹会返回虚拟值。机型和系统组合来自内置模板，标识字符串按格式随机生成后持久保存，日常读取不会反复改变。

> 本文截图中的机型、Android ID、UUID、IMEI、OAID 和指纹均为演示数据，不是任何真实设备的信息。

作者：**水上优择** · [Coolapk](https://www.coolapk.com/u/3814272) · [GitHub](https://github.com/Mizukami-Pro)

## 核心能力

- **按应用隔离**：每个作用域应用可以拥有独立身份，互不串联。
- **身份稳定且一致**：Android ID、构建字段、系统版本、OAID 和指纹来自同一套机型模板，不会出现“Pixel 的机型 + 小米的指纹”这类矛盾组合。
- **字段级控制**：7 个开关分别控制 Android ID、安装 UUID、UDID/IMEI、OAID、机型、系统版本和设备指纹。
- **实时更新**：字段开关和重新生成身份通过 Remote Preferences 同步到目标进程；运行中的应用也可以收到更新。
- **Material 3 界面**：支持动态取色、深色模式、长按复制身份字段、中英文自动切换。
- **检查更新**：启动时检查 GitHub 正式版；失败或无新版当天不再自动请求，支持手动重试，发现新版可用系统浏览器打开 Release 页。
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

已发出的纯虚拟 MSA 供应器被应用缓存后，关闭保护仍保留最后的虚拟值，避免 SDK 突然返回 null。需要重新初始化 SDK 或重启应用才能恢复原始供应器；混合字段开关通过真实供应器委托未保护字段。

### 4. 中英文与深色模式

应用名称和界面会跟随系统语言显示为“空白通行证”或“Blank Pass”。界面支持深色模式、动态取色和身份详情长按复制。设置页下方提供作者信息、Coolapk 和 GitHub 主页入口。

### 5. 检查更新

启动或回到前台时检查本仓库 GitHub 最新正式 Release。连接失败或没有更高版本时，按设备本地日期记录，当天再次启动不再自动请求；次日可重新检查。设置页“检查更新”按钮始终允许手动重试。发现新版后弹出版本和说明，确认后使用系统默认浏览器打开 Release 页面，由用户下载。模块不在后台下载或安装 APK，不向更新接口上传设备身份信息。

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
| 本地 UUID | 在 `getInstallationId/getInstallationUuid/getDeviceId/getDeviceUuid/getUdid` 等已识别身份生成调用链内接管 `UUID.randomUUID()`；页面、任务、请求等普通 UUID 保持随机且唯一 |
| UDID / IMEI | `Build.SERIAL`、`Build.getSerial()`、`TelephonyManager.getDeviceId/getImei/getMeid/getSerial`；MEID 返回 14 位十六进制 |
| 序列号 | Build 字段、Telephony 序列号、SystemProperties 序列号属性 |
| OAID | MSA `IIdentifier` 接口、`MdidSdkHelper.InitSdk` 回调代理、常见厂商 OAID/VAID/AAID 类 |
| 广告 ID | 已知 Google / Huawei `AdvertisingIdClient.Info.getId()` 返回标准 UUID；MSA AAID 保持 32 位十六进制 |
| 机型 | `Build.MANUFACTURER/BRAND/MODEL/DEVICE/PRODUCT/BOARD/HARDWARE` |
| 系统版本 | `Build.VERSION.RELEASE/SDK_INT/SDK/SDK_INT_FULL/RELEASE_OR_PREVIEW_DISPLAY/SECURITY_PATCH/INCREMENTAL`（按系统实际存在的字段） |
| 设备指纹 | `Build.FINGERPRINT/ID/DISPLAY` |
| Java 属性读取 | `android.os.SystemProperties.get/getInt/getLong`（不直接 Hook native getter，避免 ART 崩溃） |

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

1. 从 [GitHub Releases](https://github.com/Mizukami-Pro/BlankPass/releases/latest) 下载对应版本的 `BlankPass-v*.apk`。
2. 安装 APK，打开 LSPosed 管理器并启用“空白通行证 / Blank Pass”。
3. 打开模块，等待首页显示“LSPosed 已连接”。
4. 在“应用”页启用目标应用，或在 LSPosed 管理器中手动勾选作用域。
5. 强制停止并重新打开目标应用，使 Hook 在目标进程中生效。

> 更新 APK 后建议重启目标应用。字段开关和身份重新生成通常可以实时生效，但应用自身的缓存不受模块控制。

## 配套检测工具

真机 / 模拟器验收使用的检测应用已独立开源：

- 仓库：[Mizukami-Pro/BlankPass-TestTarget](https://github.com/Mizukami-Pro/BlankPass-TestTarget)
- 功能：读取 Android ID（含 Cursor）、完整版本字段、身份 UUID / 普通 UUID 唯一性、Serial、IMEI / MEID、SystemProperties 和 MSA / 广告 ID 测试桩。测试桩不代表真实 Google 或全部厂商 SDK。
- 用途：将检测器加入 Blank Pass 作用域后，对比加入前后的报告，确认虚拟身份是否生效

| 未加入作用域 | 加入作用域并重启后 |
|---|---|
| <img src="docs/screenshots/demo/test-target-zh.png" width="340" alt="检测器原始报告" /> | 使用同一检测器重新采集，即可核对模块下发的虚拟身份。 |

## 已知限制

- Android 没有统一的 OAID 标准。模块覆盖 MSA 和常见厂商 SDK，但完全私有或纯 Native 的 OAID 实现可能绕过。
- UUID 仅接管可识别的设备或安装身份生成入口；方法名被混淆、未知封装或已经保存的 UUID 不保证覆盖。普通随机 UUID 不含真实设备信息，不能全部替换为同一个值，否则可能造成页面编号冲突或请求异常。
- 应用如果直接调用 NDK `__system_property_get()`、读取底层文件、通过 Binder 直连系统服务或使用服务端下发身份，Java 层 Hook 无法保证覆盖。
- 修改 `Build.VERSION.SDK_INT` 会影响目标应用的兼容性判断。生成器只选择不高于真实设备的虚拟 SDK，但个别应用仍可能表现异常。
- 虚拟身份用于隐私保护，不能保证阻止所有侧信道推断；请勿用于绕过银行、DRM、风控或服务条款。
- 本项目不是系统级“空白通行证”，不会修改系统设置，也不会影响作用域之外的应用。

## 兼容性与验证

- 1.0.2 Debug 已在 Xiaomi 13、Android 17 / SDK 37、LSPosed 2.2.1 / API 102 上完成核心真机回归：酷安 16.5.1 三次冷启动、栏目切换与滚动；检测器虚拟信息和运行中身份更新。
- 中英文更新弹窗、失败后的单日抑制、手动重试和默认浏览器跳转已真机验证。新版弹窗使用明确标记的合成数据；跨日和版本排序由行为测试覆盖。
- Android 8.1 / API 27 模拟器的中英文 UI、深色模式、身份详情和图标验证来自 1.0.1；本次未重新进行旧系统 Hook 验收。
- 10 个单元测试通过；Debug / Release 构建通过；Lint 为 0 errors、15 warnings。Release 已验证签名，测试机保持原 Debug 签名覆盖安装，未安装 Release。
- 详细范围、证据与限制见 [1.0.2 审查报告](docs/REVIEW_v1.0.2.md)。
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
├── update/         # GitHub 更新检查、日期门控和版本比较
└── ui/             # Compose Material 3 页面与主题

app/src/main/res/
├── values/             # 中文默认字符串
├── values-en/          # 英文字符串
├── mipmap-anydpi-v26/  # Adaptive Icon
├── mipmap-*/           # 各密度兼容图标
└── drawable/           # 单色主题图标与图形资源

docs/screenshots/       # 本文演示图
```

## 发布信息

- 当前版本：`1.0.2 (3)`
- Release：<https://github.com/Mizukami-Pro/BlankPass/releases/latest>
- 1.0.2 Release APK SHA-256：`1883D38A7C2895DD0ABA6DEA2E54243A9A2E23AFD5D1DA87DA6A865066C048C6`
- 正式包校验文件：`dist/SHA256.txt`，随 Release 提供；本地 Debug 包校验另见 `dist/SHA256-v1.0.2.txt`
- 配套检测工具：<https://github.com/Mizukami-Pro/BlankPass-TestTarget>

## 许可证

Copyright (C) 2026 水上优择

本项目采用 **GNU General Public License v3.0 only（GPL-3.0-only）** 开源。你可以依据 GPL-3.0 使用、修改和分发本项目；分发修改版本时必须提供对应源代码并保留相同许可证。完整条款见 [LICENSE](LICENSE)。第三方组件继续适用其各自许可证，详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
