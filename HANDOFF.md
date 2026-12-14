# 空白通行证 - 项目接手文档

## 1. 项目背景

本项目是一个面向现代 LSPosed / LibXposed API 102 的隐私模块。作用域应用读取设备标识时，模块返回预先保存的虚拟身份，避免真实 Android ID、UDID、OAID、机型、系统版本和设备指纹被采集。

界面名称固定为“空白通行证”。交互目标是接近 MIUI 的“空白通行证”和“虚拟身份管理”：用户能看到每个应用将获得的虚拟设备信息，并能单独重新生成。

## 2. 核心目标

1. 每个作用域应用拥有独立、稳定的虚拟身份。
2. 虚拟身份在应用重启后保持一致，只有用户主动重新生成才变化。
3. 所有值相互一致，例如机型、Android 版本、Build ID 和设备指纹必须来自同一设备模板。
4. Hook 支持实时读取配置，用户修改后尽量无需重启目标应用。
5. UI 使用 Jetpack Compose + Material 3，支持深色模式和动态取色。
6. 使用 LibXposed API 102，不生成旧版 XposedBridge 代码。

## 3. 术语

- **作用域（Scope）**：LSPosed 中启用本模块的目标应用。由 LSPosed daemon 管理。
- **虚拟身份（IdentityProfile）**：一组完整、相互一致的虚拟设备字段。
- **默认身份**：新应用未生成独立身份时使用的身份。
- **设备模板**：一组真实世界风格一致的品牌、机型、Android 版本和 Build 字段。
- **字段开关**：单独控制 Android ID、UUID、UDID、OAID、机型、系统版本、指纹是否拦截。
- **实时配置**：通过 LibXposed Remote Preferences 在模块 UI 和目标进程间共享配置。

## 4. 功能逻辑

### 4.1 首次启动

1. 用户安装 APK，并在 LSPosed 中启用模块。
2. 打开“空白通行证”主界面。
3. App 通过 XposedServiceHelper 连接 LSPosed daemon。
4. 如果远端配置中不存在默认身份，则基于当前设备真实 SDK 选择不超过该 SDK 的设备模板，生成默认身份。
5. 用户选择目标应用并将其加入作用域。
6. 模块为目标应用生成独立身份，并写入 Remote Preferences。

### 4.2 目标应用启动

1. LibXposed 只在已加入作用域的进程中加载模块入口。
2. 入口读取全局开关、字段开关和目标包名对应的身份。
3. 如果找不到独立身份，则使用默认身份；仍不存在时，使用基于包名的确定性离线身份。
4. 先替换 Build/Build.VERSION 静态字段，再安装 Java API Hook。
5. 应用访问被保护的 API 时，Hook 返回虚拟值。
6. Remote Preferences 发生变化时，运行中的目标进程更新内存配置和静态字段。

### 4.3 字段对应关系

- Android ID -> `Settings.Secure` 的 `android_id` 查询。
- 本地 UUID -> `UUID.randomUUID()`。
- UDID -> 设备序列号、IMEI、MEID、`Build.getSerial()`。
- OAID -> MSA 及常见 OAID/VAID/AAID 接口。
- 机型 -> `Build.MANUFACTURER/BRAND/MODEL/DEVICE/PRODUCT/BOARD/HARDWARE`。
- 系统版本 -> `Build.VERSION.RELEASE/SDK_INT/SECURITY_PATCH`。
- 设备指纹 -> `Build.FINGERPRINT` 及关联 Build 字段。

## 5. UI 结构

- **首页**：总开关、框架状态、默认身份、保护统计、快速入口。
- **应用**：搜索、加入/移出作用域、应用对应身份、生成新身份。
- **设置**：逐字段开关、默认身份管理、框架与 API 信息。
- **身份详情底部面板**：完整展示虚拟字段，并可重新生成。

## 6. 数据存储

Remote Preferences 组名：`blank_pass`。

关键键名：

- `enabled`：全局开关
- `toggle_android_id`
- `toggle_installation_uuid`
- `toggle_udid`
- `toggle_oaid`
- `toggle_device_model`
- `toggle_system_version`
- `toggle_device_fingerprint`
- `profile_default`
- `profile_<packageName>`

身份以 JSON 字符串存储，解析失败时自动回退到确定性身份。

## 7. 代码边界

- 部分 OAID SDK 无统一接口，因此采用 MSA 接口 + 已知类名的多路适配。
- Native 层直接读取 `/proc`、`__system_property_get()` 或厂商 Binder 的采集不属于第一版可保证范围。
- 修改 SDK_INT 时只选择不高于真实设备的虚拟版本，降低 API 不兼容风险。

## 8. 开发计划

1. 工程与 LibXposed 元数据。
2. 身份模板与生成器。
3. Hook 引擎。
4. Remote Preferences 与 UI 数据层。
5. Material 3 界面。
6. 构建、单测、APK 元数据校验。
7. 真机验收（已完成 Xiaomi 13 / Android 17 / LSPosed 2.2.1 验收）。

## 9. 验收标准

- Gradle 编译成功。
- APK 内包含 `META-INF/xposed/module.prop` 和 `java_init.list`。
- 模块入口类存在且未被混淆。
- 生成的 Android ID、UUID、IMEI、OAID 格式正确。
- 同一身份多次读取结果稳定。
- 不同应用默认得到不同身份。
- 字段开关可持久化，并能实时影响目标进程。
- UI 在浅色/深色模式下可正常使用。
## 10. 实现状态与文件索引

当前实现已覆盖计划中的第一版：

- 模块元数据：`app/src/main/resources/META-INF/xposed/`
- 模块入口：`app/src/main/java/com/blankpass/lsposed/hook/BlankPassModule.kt`
- 运行时配置：`hook/HookRuntime.kt`、`config/ProtectionConfig.kt`
- Build/系统指纹 Hook：`hook/BuildSpoofer.kt`
- Android ID Hook：`hook/SettingsSpoofer.kt`
- UUID Hook：`hook/UuidSpoofer.kt`
- UDID/Telephony Hook：`hook/TelephonySpoofer.kt`
- Java SystemProperties Hook：`hook/SystemPropertiesSpoofer.kt`
- OAID Hook：`hook/OaidSpoofer.kt`
- 身份生成：`identity/DeviceCatalog.kt`、`identity/VirtualIdentityGenerator.kt`
- 远程数据层：`data/ConfigRepository.kt`
- UI：`ui/MainActivity.kt`、`ui/MainViewModel.kt`、`ui/screens/`、`ui/theme/`

`module.prop` 当前设置 `autoHotReload=false`。字段开关和身份重新生成依赖 Remote Preferences 监听实时生效；模块 APK 更新后需重启目标应用，避免旧模块代际中的 Hook 闭包引用旧运行时。

## 11. 已完成的验证

### 11.1 构建与静态检查

以下命令在 `D:\空白通行证` 实际执行通过：

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:lintDebug
```

结果：

- `:app:testDebugUnitTest`：5 个测试，0 failures / 0 errors
- `:app:assembleDebug`：通过
- `:app:assembleRelease`：通过
- `:app:lintDebug`：0 errors，14 warnings（版本更新、KTX 建议等非阻塞警告）
- APK 中已确认存在：
  - `META-INF/xposed/module.prop`
  - `META-INF/xposed/java_init.list`
  - `com.blankpass.lsposed.hook.BlankPassModule`
  - `com.blankpass.lsposed.ui.MainActivity`
  - `com.blankpass.lsposed.BlankPassApplication`

### 11.2 真机环境

- 设备：Xiaomi 13，型号 `2211133C`，设备代号 `fuxi`
- 系统：Android 17 / SDK 37
- LSPosed：2.2.1，LibXposed API 102
- ADB 序列号：`<DEVICE_SERIAL>`
- root 可用，UI 自动操作使用：
  `adb -s <DEVICE_SERIAL> shell su 0 input tap X Y`

### 11.3 专用测试应用

测试工程：独立仓库 `D:\BlankPass-TestTarget`，GitHub: <https://github.com/Mizukami-Pro/BlankPass-TestTarget>

包名：`com.blankpass.testtarget`

测试页会读取并显示：

- Android ID
- Build 机型、设备代号、Product、主板、硬件
- Build.VERSION、Build ID、Display、Fingerprint
- UUID.randomUUID()
- Build.SERIAL、Build.getSerial()
- TelephonyManager 的 IMEI / MEID / DeviceId
- SystemProperties 的机型、版本、SDK、指纹
- MSA OAID / VAID / AAID / UDID

### 11.4 报告中的真实基线（不对应交付虚拟值）

- 真实设备：Xiaomi 13 / Android 17 / API 37
- 真实设备代号：`fuxi`
- 真实主板：`kalama`
- 真实 SDK：37

未在 README 或交付文档中记录真实 Android ID、IMEI、OAID 等标识符。

### 11.5 真机验收结果

Release APK 已在设备安装并完成以下验收：

1. Android ID、UUID、IMEI/MEID/DeviceId、Build.SERIAL、Build.getSerial 均返回稳定虚拟值。
2. OAID、VAID、AAID、UDID 均返回虚拟值；MSA 代理路径可用，日志不再出现抽象接口 Hook 错误。
3. 重新生成到 Redmi Note 13 Pro+ 模板后，以下值保持一致：
   - Manufacturer：Xiaomi
   - Brand：Redmi
   - Model：23090RA98C
   - Device / Product / Board：zircon
   - Hardware：mt6895
   - Android 13 / API 33
   - Security patch：2024-05-01
   - Build ID / Display：TKQ1.220829.002
   - Fingerprint：`Redmi/zircon/zircon:13/TKQ1.220829.002/V816.0.3.0.TMPCNXM:user/release-keys`
4. Java `SystemProperties` 同步返回同一套虚拟机型、版本、SDK 和指纹值。
5. 关闭“系统版本”开关后，`Build.VERSION.SDK_INT`、`Build.VERSION.RELEASE` 和 SystemProperties 的版本字段回读真实 Android 17 / SDK 37；重新开启后恢复虚拟值，其他字段保持虚拟。
6. 重新生成身份后，已运行的目标应用通过 Remote Preferences 监听实时更新，无需重启目标应用。

### 11.6 验收截图

- `artifacts/release-final-target2.png`：Release 真机全字段验收
- `artifacts/test-different-template.png`：切换 Redmi 模板后的完整数据
- `artifacts/test-systemversion-off.png`：系统版本开关关闭后的真实回读
- `artifacts/test-systemversion-restored.png`：系统版本开关恢复后的虚拟值
- `artifacts/release-final-home.png`：Release 模块首页与 LSPosed 连接状态
- `artifacts/module-identity-sheet-bottom2.png`：身份详情与重新生成入口

### 11.7 最终交付

- APK：`dist/BlankPass-v1.0.1.apk`
- 版本：`1.0.1 (2)`
- 大小：`9719630` bytes
- SHA-256：`8F6E61C700267D3A2E7633C6F7F31D885D6C0BAE29D1D73CBF7A39297F5084D8`
- 校验文件：`dist/SHA256.txt`
- 旧版本：`dist/BlankPass-v1.0.0.apk` 仅作本地归档
- 公共 Release 使用专用 release keystore 签名；密钥和配置位于 `release-signing/`，已排除在 Git 之外，发布者必须另行备份。

## 12. 当前实现要点与兼容性

### 12.1 Android 17 Build 静态字段

Android 17 的 `sun.misc.Unsafe` 不再提供 `staticFieldBase/staticFieldOffset`，且直接对 `Build` 的 public static final 字段调用 `Field.set` 会被拒绝。

`BuildSpoofer` 现在：

1. 通过 `sun.misc.Unsafe.theUnsafe` 获取 `sun.misc.Unsafe` 单例。
2. 再读取 `theInternalUnsafe`，获得 `jdk.internal.misc.Unsafe` 单例。
3. 使用 `jdk.internal.misc.Unsafe.staticFieldBase/staticFieldOffset` 和 `putReference/putInt/putLong/putBoolean` 写入 Build 字段。
4. 失败时清除 `Field.accessFlags` 的 FINAL 位，再尝试反射 `Field.set` 作为兼容回退。
5. API 26/27 不调用 HiddenApiBypass；API 28+ 才增加必要的 Hidden API 豁免。

已验证 `Build.MODEL/BRAND/DEVICE/PRODUCT/BOARD/HARDWARE/VERSION.RELEASE/SDK_INT/SECURITY_PATCH/ID/DISPLAY/FINGERPRINT` 在 Release 真机中变为虚拟模板值。

### 12.2 SystemProperties

`SystemPropertiesSpoofer` 使用 boot classloader 加载 `android.os.SystemProperties`，并在安装 Hook 前调用 `deoptimize`：

- `get` / `getInt` / `getLong`

1.0.2 已移除直接 `native_get/native_get_int/native_get_long` Hook：Android 17 实测会引发 ART abort。Java 公开 getter 路径经 deoptimize 后仍返回虚拟属性；直接 native getter 或 NDK `__system_property_get()` 不在保证范围。第 11 节为早期版本历史记录，本次验收以第 20 节和审查报告为准。

### 12.3 OAID

MSA `MdidSdkHelper.InitSdk` 使用动态 `IIdentifier` 代理回调虚拟值；已知厂商类名使用方法 Hook。接口类上的 abstract 方法会在安装 Hook 前跳过，避免 `Cannot hook abstract methods` 噪声。

## 13. 仍未验证与边界

- 只在 Xiaomi 13 / Android 17 / LSPosed 2.2.1 真机上完成验收；其他 Android 版本、ROM 和厂商 OAID SDK 仍需抽样验证。
- 完全私有、纯 Native 或 Binder 直连的 OAID 实现可能绕过 Java 层适配。
- 应用直接调用 NDK `__system_property_get()`、读取底层文件或服务端下发身份时，不能保证覆盖。
- 修改 `SDK_INT` 可能影响目标应用的兼容判断；生成器只选择不高于真实设备的虚拟 SDK。
- 公共 Release 使用专用 release keystore；密钥和配置位于 `release-signing/`，必须离线备份且不得提交。
- 模块 APK 更新后建议重启目标应用；字段开关和身份重新生成通常可实时生效。

## 14. 1.0.1 界面、语言与图标更新

### 14.1 中英文资源

- 默认 `values/strings.xml`：中文
- `values-en/strings.xml`：English
- Kotlin UI 中已无硬编码中文字符串；统一通过 `stringResource` / `pluralStringResource` 读取。
- 应用名会随系统语言显示为“空白通行证”或 “Blank Pass”。
- ViewModel 消息、LSPosed 未连接错误和链接打开失败提示也已本地化。

### 14.2 作者与开发者主页

设置页最下方新增作者卡片：

- 作者：水上优择
- Coolapk：`https://www.coolapk.com/u/3814272`
- GitHub：`https://github.com/Mizukami-Pro`
- 链接通过 `Intent.ACTION_VIEW` 打开系统浏览器；无可用浏览器时显示本地化错误提示。

### 14.3 图标

已应用用户提供的图标：

- `mipmap-anydpi-v26/ic_launcher.xml`：Adaptive Icon
- `mipmap-anydpi-v26/ic_launcher_round.xml`：圆形图标
- `mipmap-xxxhdpi/ic_launcher_foreground.png`：Adaptive 前景
- `drawable/ic_launcher_monochrome.xml`：Android 13 单色主题图标
- 各密度 `mipmap-*/ic_launcher[_round].png`：兼容图标
- `values/colors.xml` 中 `launcher_background` 使用 `#202B36`

### 14.4 1.0.1 UI 验证

已在 Android 8.1（API 27）模拟器验证：

- 中文首页与设置页正常
- English 首页、Apps、Settings 正常
- 设置页底部作者卡片在中文和英文下正常
- Coolapk 链接可打开系统浏览器
- 新图标在应用信息页正常显示
- `:app:lintDebug`：0 errors，14 warnings（非阻塞）

真机 Xiaomi 13 在本次 UI 更新期间曾断开 ADB；1.0.1 没有修改 Hook 逻辑，Hook 行为沿用 1.0.0 已完成的 Xiaomi 13 真机验收。若设备重新连接，建议再执行一次 Release 冒烟测试。

## 15. 复现命令

```powershell
# 构建
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:lintDebug

# 安装 Release
adb -s <DEVICE_SERIAL> install -r app\build\outputs\apk\release\app-release.apk

# 启动测试应用
adb -s <DEVICE_SERIAL> shell su 0 input keyevent KEYCODE_WAKEUP
adb -s <DEVICE_SERIAL> shell su 0 wm dismiss-keyguard
adb -s <DEVICE_SERIAL> shell am force-stop com.blankpass.testtarget
adb -s <DEVICE_SERIAL> shell am start -W -n com.blankpass.testtarget/.MainActivity

# 查看模块日志
adb -s <DEVICE_SERIAL> logcat -d -v threadtime | Select-String 'BlankPass|LSPosedFramework|Hook failed|Failed to write|SystemProperties'
```

测试应用 APK：

```powershell
cd D:\BlankPass-TestTarget
.\gradlew.bat :app:assembleDebug
```

路径：`D:\BlankPass-TestTarget\app\build\outputs\apk\debug\app-debug.apk`


## 16. GitHub 发布状态

- 仓库：<https://github.com/Mizukami-Pro/BlankPass>
- 分支：`main`
- 许可证：GPL-3.0-only，完整文本见 `LICENSE`
- 标签：`v1.0.1`
- Release：<https://github.com/Mizukami-Pro/BlankPass/releases/latest>
- Release 资产：`BlankPass-v1.0.1.apk`、`SHA256.txt`
- 签名：专用 release keystore，证书 SHA-256 为 `554d3b08567799f947ddda0904e9417624a2dc23290d5e6513636dcabc62a28e`
- 私钥和 `keystore.properties` 位于 `release-signing/`，已排除在 Git 之外，必须离线备份且不得公开

## 17. 2026-12-14 酷安闪退修复接手

- 目标：解决作用域内酷安 16.5.1 启动闪退或白屏，保留虚拟身份与其他字段保护。
- 设备：Xiaomi 13，ADB `<DEVICE_SERIAL>`，Android 17 / SDK 37，KernelSU root，LSPosed 2.2.1 / API 102。
- 现场：模块原为 Debug 签名，使用覆盖安装保留 Remote Preferences、作用域和用户身份，不卸载。
- 已发现两个问题：直接 Hook SystemProperties native getter 引发 ART abort；全局固定 UUID 使酷安启动失败。
- 2026-12-14 字段隔离：系统版本关闭仍失败；系统版本重新开启、仅关闭 UUID 后首页完整加载。证据在本地 `artifacts/coolapk-version-off.log` 与 `artifacts/coolapk-uuid-off.log`。
- 实施顺序：先临时记录被 UMeng 吞掉的异常确认根因，再仅对设备/安装身份采集调用返回稳定 UUID，普通随机 UUID 保持唯一性；公开 Java 属性方法保留 deoptimize，去除不安全 native Hook。
- 核心验收：所有字段开启下酷安至少三次冷启动成功；首页加载、切换栏目、滚动及详情可用；信息检测器仍返回虚拟身份，普通 UUID 调用保持随机，系统属性查询不再触发 ART abort。
- 完成后更新 BUGS、双语说明与变更记录，运行单测、Debug/Release 编译和 Lint。当前任务不主动发布 GitHub。

## 18. 2026-12-14 全代码审查与 1.0.2 交付

用户追加授权：酷安修复后复盘全部代码，检查并修复 BUG、优化性能，交付版本为 1.0.2。当前已设置 versionName=1.0.2、versionCode=3。

审查范围：主项目全部手写源码与配置、Hook 安装/调用、Remote Preferences 同步和并发、身份数据生成/解析、作用域/错误处理、Compose UI 状态、生命周期。配套检测器独立仓库只维护本次核心回归探针。不会合并项目。

实施逻辑：以真机已通过的酷安/检测器行为作为基线，完整读码，按严重程度记录可证实问题，再实施有依据的小范围修复。性能优化优先减少高频 Hook 的重复工作和主线程阻塞，避免改变身份稳定性与字段开关语义。身份模板、用户配置、Release 签名密钥保持兼容。

验收方法：真实用户可感知的酷安启动/页面交互、虚拟信息返回、配置切换与身份更新、作用域添加/移除；现有身份生成测试、Debug/Release 编译与 Lint 负责语法和静态回归。补充测试仅覆盖确认的核心缺陷，不堆砌实现自检。真实设备截图和日志仅保留 artifacts，不加入公开演示文档。

交付：修复与审查说明、BUGS/HANDOFF/双语 README/CHANGELOG、1.0.2 正式签名 APK 和 SHA256；测试机保留相同 Debug 签名覆盖安装避免卸载丢失身份。审查交付完成后，用户已授权将新版推送 GitHub。

## 19. 检查更新需求与实现计划

用户确认：启动时自动检查 GitHub 正式版；连接失败或没有更新时，按设备本地日期在当天停止自动检查；手动检查始终可用；发现更新通过系统浏览器跳转 Release 页面。

实现：独立的更新检查器与本地 SharedPreferences 记录，不使用目标应用身份或 LSPosed Remote Preferences。HTTPS 请求固定公开仓库 releases/latest，超时、限流、非法响应显示本地化状态。请求开始即记录安静日期，失败/无更新保留；有更新清除持久抑制日期并缓存版本，同一前台会话不重复弹窗。手动调用跳过日期门控。

界面：设置页版本卡片上方提供检查状态、当前/最新版本、手动检查按钮和 Release 入口；发现新版提示确认打开。后台线程执行网络操作，当前版本取 BuildConfig。前后台日期变化后可再次自动检查，不因 LSPosed 未连接而阻止检查。

验证：版本排序、网络失败/无更新的单日抑制、手动强制重试、跨日重试采用可替换存储与请求器的行为测试；真机连接真实 GitHub 正式版，重复启动确认无额外请求，手动检查确认会重新请求。比当前版本更新的分支使用模拟响应验证，不伪造公开 Release。

## 20. 1.0.2 最终交付状态（2026-12-14）

审查与核心回归已完成，详细结论及证据见 `docs/REVIEW_v1.0.2.md`，BUG-021～034 的状态已更新。第 11～16 节属于历史记录，当前实现和交付以本节为准。

- 版本：1.0.2 (3)。最终统一构建通过，10 个单测全部通过；Lint 0 errors / 15 warnings。
- 酷安 16.5.1：最终 Debug 下三次冷启动、热榜切换和滚动通过，未再出现原 Fragment 异常或 native abort。本轮较早修复包也验证了帖子详情。
- 检测器：身份 UUID 稳定、普通 UUID 100/100 唯一、Cursor 和完整 SDK 格式正常，GC 后在相同 PID 内重新生成身份实时生效。仅检测器专属身份重新生成；酷安和默认身份保持原值。
- 更新：失败后当天两次进程重启无重复请求，手动重试成功；中英文合成新版弹窗和系统默认 Via 浏览器跳转通过，跨日由行为单测覆盖。
- 运行配置：作用域保留酷安和检测器，总开关和七项保护恢复开启。设备沿用 Debug 签名覆盖安装，没有卸载。
- Release：`dist/BlankPass-v1.0.2.apk`，SHA-256 `1883D38A7C2895DD0ABA6DEA2E54243A9A2E23AFD5D1DA87DA6A865066C048C6`。
- 测试机兼容包：`dist/BlankPass-v1.0.2-debug.apk`，SHA-256 `209D082D81432DDACAA7119AB9C4EDA15B1E6C98E8927DCBA7AF6D17A1289C7C`；与设备安装 base.apk 哈希相同。
- Release 使用原专用证书，已验证签名；测试机为避免签名冲突未安装 Release。不要卸载模块来切换签名。
- 用户已授权 GitHub 发布：模块 v1.0.2、独立检测器 v1.0.1。发布使用经过验收的 Release APK 和校验文件；Debug 包仅供本地测试，真实测试日志和截图不上传。远端发布结果需以 GitHub 标签、Release 和资产校验为准。

## 21. GitHub 发布流程（2026-12-14）

已核对两个 origin 均属于 Mizukami-Pro，发布前本地 main 与远端 main 无差异。Git 直连曾被重置，本次使用本机已启用的系统代理 127.0.0.1:7890，通过单次命令的 http.proxy 参数连接；不改全局 Git 配置。

模块新增 `RELEASE_NOTES_v1.0.2.md`，检测器新增 `RELEASE_NOTES_v1.0.1.md`，均包含中英说明。流程为提交源码、建立对应版本标签、推送 main 和标签，创建 Release 草稿并上传正式签名 APK 与 SHA256.txt，核对资产后转为正式发布。最终检查 GitHub latest API、标签提交和下载资产摘要。自动更新只识别正式 Release，因此草稿阶段不会通知用户。

后续修改应继续维护双语资源、BUGS 和审查边界。不要恢复全局固定 UUID 或 native SystemProperties Hook；不要把测试桩和合成新版演示写成真实 SDK / 已发布版本的验证。
