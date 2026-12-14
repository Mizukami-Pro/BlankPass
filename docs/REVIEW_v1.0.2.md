# 1.0.2 代码审查与验证记录

日期：2026-12-14。版本：`1.0.2 (3)`。状态：本地验收完成，用于 GitHub v1.0.2 正式发布。

## 审查范围

检查主项目全部手写源码和构建配置：Hook 入口、每类标识拦截、身份生成与 JSON 兼容、Remote Preferences 监听和写入、作用域管理、Compose 页面和生命周期、中英文资源、Debug 演示入口、签名与打包。检测器继续在独立仓库 `D:\BlankPass-TestTarget` 维护。

这次修复和优化针对能说明根因的具体问题。没有进行全设备矩阵、全部第三方 SDK 或性能基准测试，因此不作“所有应用无 BUG”或量化性能提升的保证。

## 修复结论

| 问题 | 根因与处理 | 验证范围 |
|---|---|---|
| 酷安闪退/白屏 | 全局固定 `UUID.randomUUID()` 导致 Fragment.mWho 冲突；现场捕获 `Fragment ... is not an active fragment of FragmentManager`。仅对可识别身份生成调用返回稳定 UUID，普通 UUID 保持随机 | 酷安 16.5.1 最终 APK 下三次冷启动、热榜切换和滚动通过；本轮较早修复包也完成帖子详情打开 |
| ART abort | 直接 Hook `SystemProperties.native_get*` 触发 native 代码检查；移除这些 Hook，公开 Java getter 保留 deoptimize | Android 17 的 String/Int/Long getter 正常返回，最终日志未再出现原 abort |
| 配置实时更新 | 监听器缺少强引用、运行时配置和身份分次发布；保留监听器、原子快照、串行 Build 更新 | GC 后开关切换通过；最终检测器 PID 不变时重新生成身份并即时更新 |
| Android ID Cursor 漏拦截 | 单项 URI、Bundle 查询和 buffer/blob 入口未统一处理 | 真机两种查询的 string/buffer/blob 与虚拟 Android ID 一致；数字读取分支完成静态审查 |
| 标识格式错误 | MEID 错用 15 位 IMEI，GAID/HMS 错用 MSA AAID | MEID 14 hex、广告 ID v4 UUID 通过单测和真机测试桩；真实 Huawei SDK 未实测 |
| OAID 代理与字段开关 | Object 契约错误、停用后缓存代理返回 null、UDID 依赖 OAID 开关 | 测试桩验证两组独立开关和缓存供应器；接口非抽象默认方法分支静态审查 |
| 系统版本入口不一致 | 遗漏 SDK 字符串、SDK_INT_FULL、预览显示及 sdk_full 属性 | 真机虚拟 SDK 33/34 与完整编码、版本文本相符；停用系统版本恢复实际系统值 |
| 写入与界面状态 | 静默丢弃写入结果、缓存不刷新、忙状态提前结束、版本和暂停文案写死 | 正常开关、生成身份、刷新、版本和暂停文案真机通过；故障注入边界见下文 |
| 演示数据 | 部分字段继承错误、Compose LocalResources 未随语言覆盖 | 修正模板；中英文更新弹窗真机检查通过，演示入口仅存在于 Debug |

详细编号和复现步骤见根目录 `BUGS.md` 的 BUG-021～034。BUG-013 中的旧 native Hook 方案已经撤回，不能作为当前实现依据。

## 性能改动

- 配置读写在 IO 线程执行，以 Mutex 串行提交；成功后才更新界面，失败时恢复受影响的本地缓存键。
- 运行时缓存 JSON 解析、UUID 和派生标识，Hook 读取单一快照。
- Build 字段未变化时不重复进行 Unsafe/反射写入。
- 复用 SecureRandom，替换逐字节 String.format 十六进制编码。
- 集合查询替代应用列表嵌套扫描，减少重复排序；初始绑定避免重复扫描，手动刷新仍重建缓存。
- 身份 JSON schema 保持 v1，更新模块不会主动重新生成酷安或默认身份。

这些是减少重复工作和主线程操作的实现改进；未采集耗时、耗电或内存基准，不提供百分比提升声明。UUID 用途识别仍有调用栈采集成本。

## 检查更新行为

更新仅请求公开的 `Mizukami-Pro/BlankPass` 最新正式 Release；网络操作在 IO 线程执行。连接超时 8 秒、读取超时 10 秒，限制响应长度，校验版本和本仓库 Release 地址，不发送设备身份。

1. 启动或恢复前台自动检查，不依赖 LSPosed 是否连接。
2. 请求前保存设备本地日期；连接失败或没有更高版本后，当天跨进程重启也不再自动请求。
3. 手动检查跳过日期限制。跨日后自动检查恢复。
4. 有新版时显示版本和说明，通过系统默认浏览器打开 Release 页；不后台下载或安装。
5. 有新版时不保留“无更新/失败”的持久日期抑制，同一进程当天仍避免重复自动请求。

真机首次请求连接失败，随后两次进程重启，累计请求仍为 1 次；手动检查后增加为 2 次并成功取得正式版 v1.0.1。本地为 1.0.2，正确显示无需更新。新版提示使用明确标记为演示的 v1.0.3 合成数据；中英文布局、“稍后”和打开默认 Via 浏览器均已验证，不代表 GitHub 发布了 v1.0.3。

跨日、语义版本排序、旧版本不提示降级、失败和无更新的跨重启抑制、手动重试及发现新版由更新行为单测覆盖。没有修改测试设备日期或发布伪造 Release。

## 构建与静态检查

使用项目 Gradle 9.9.1 wrapper、AGP 9.5.1、JDK 21、SDK 37.2。未清缓存、未切换仓库镜像。

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:lintDebug
git diff --check
```

- 身份生成：6 个单测，0 failures / 0 errors。
- 更新行为：4 个单测，0 failures / 0 errors。
- Debug 和 Release：构建通过。
- Lint：0 errors、15 warnings。包括反射私有 API、Debug 演示语言/AAB 提示、依赖新版本提示、Compose 参数顺序、Adaptive Icon 目录和 KTX 风格建议。未为消除警告而改动已验证的依赖或图标打包方案。
- Kotlin/Java 和 Android XML 语法由完整编译及资源链接检查；最终差异另行检查空白错误。
- 未遗留用于捕获 UUID 调用链和 UMeng 异常的临时诊断 Hook。

## 真机环境与证据

设备：Xiaomi 13，Android 17 / SDK 37，KernelSU root；LSPosed 2.2.1 / API 102。仅这台设备覆盖本次完整 Hook 回归。Android 8.1 模拟器 UI 验证来自 1.0.1，不代表本次旧系统 Hook 回归。

为保留配置和身份，测试机使用原 Debug 签名覆盖安装，最终安装 base.apk 的 SHA-256 与最终 Debug 产物相同。正式 Release 验证了构建和原专用证书，但未替换测试机的 Debug 安装。

以下证据仅保存在本地、被 Git 忽略的 `artifacts/`，不作为公开 README 演示图：

- `coolapk-cause.log`：Fragment 异常根因。
- `v102-coolapk-cold-1/2/3.xml` 和对应日志：最终三次冷启动。
- `final-verifier-before.txt`、`final-verifier-after.txt`：全部字段保护和同进程身份更新；普通 UUID 始终 100/100 唯一。
- `audit-oaid-off.txt`、`audit-udid-off.txt`、`audit-version-off.txt`：独立字段开关回读。
- `update-auto-first.log`、`update-auto-restarts.log`、`update-manual-retry.log`：更新请求次数和手动重试。
- `update-prompt-zh.png`、`update-prompt-en.png`：合成新版提示的真实界面检查。
- `final-build.log`：最终统一构建结果。

检测器中的 MSA 和 Google 广告 ID 类是本地测试桩，不能等同于真实厂商 SDK 的端到端验证。仅检测器的专属身份在回归中重新生成；酷安和默认身份未重新生成。

## 交付与剩余边界

| 文件 | SHA-256 |
|---|---|
| `dist/BlankPass-v1.0.2.apk` | `1883D38A7C2895DD0ABA6DEA2E54243A9A2E23AFD5D1DA87DA6A865066C048C6` |
| `dist/BlankPass-v1.0.2-debug.apk` | `209D082D81432DDACAA7119AB9C4EDA15B1E6C98E8927DCBA7AF6D17A1289C7C` |

Release 证书 SHA-256：`554d3b08567799f947ddda0904e9417624a2dc23290d5e6513636dcabc62a28e`，沿用已发布版本专用证书。校验文件为 `dist/SHA256-v1.0.2.txt`；签名私钥不进入源码或交付文档。

- UUID 保护仅覆盖可识别的设备/安装身份生成入口；未知封装、混淆方法和已存储 UUID 不保证接管。
- 纯 Native、底层文件、Binder 直连及私有 OAID SDK 不保证覆盖。系统版本虚拟化仍可能影响某些应用的 API 分支判断。
- 目标应用可缓存旧值；合成 MSA 供应器关闭保护后会保留最后虚拟值，需要重新初始化或重启才能恢复真实供应器。
- Build 字段按字段写入，不构成所有字段同时改变的系统级事务；运行时快照只保证单次读取的一致性。
- Binder 断连、磁盘写入失败、作用域审批中断和新装/卸载后的复杂时序完成静态审查，未进行故障注入或并发压力测试。
- 本次没有重新验证完整 Android/ROM 矩阵，也未将正式 Release 安装至该 Debug 签名测试机。
