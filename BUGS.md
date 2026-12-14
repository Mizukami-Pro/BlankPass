# BUG 记录

| 序号 | 严重等级 | 发现时间 | BUG 名称 | 现象 | 复现步骤 | 根因 | 当前状态 |
|---|---|---|---|---|---|---|---|
| BUG-001 | 中 | 2026-12-13 | 中文路径导致 AGP 配置失败 | `:app:tasks` 在配置阶段报 “project path contains non-ASCII characters” | 在 `D:\空白通行证` 运行 `.\gradlew.bat :app:tasks` | AGP 9.5.1 默认启用 Windows 非 ASCII 路径检查 | 已修复：增加 `android.overridePathCheck=true`，后续构建通过 |
| BUG-002 | 低 | 2026-12-13 | Gradle 属性行被拼接 | `android.nonTransitiveRClass=true` 与 `android.overridePathCheck=true` 连成一行 | 修复 BUG-001 后检查 `gradle.properties` | 使用 `Add-Content` 时原文件末尾无换行 | 已修复：完整重写文件并确认每行独立 |
| BUG-003 | 中 | 2026-12-13 | Compose Preview 任务配置失败 | `:app:tasks` 报 Compose Preview 需要 Android resources | 配置完工程后运行 `.\gradlew.bat :app:tasks` | 单元测试默认未包含 Android resources | 已修复：`testOptions.unitTests.isIncludeAndroidResources=true` |
| BUG-004 | 中 | 2026-12-13 | Release Compose Preview 任务阻塞配置 | release 变体未启用单元测试，Compose Preview 无法生成资源 APK | 修复 BUG-003 后再次运行 `:app:tasks` | AGP 9.5 的 Kotlin DSL 未公开 release 变体的 `setEnableUnitTest` 方法 | 已修复：在 `beforeVariants` 中通过反射调用 AGP 已提供的 `setEnableUnitTest(true)`，配置与 release 构建均通过 |
| BUG-005 | 中 | 2026-12-13 | 缺少 Android SDK 路径 | `:app:testDebugUnitTest` 报 SDK location not found | 首次运行单元测试 | 工程尚无 `local.properties` 且环境未注入 `ANDROID_HOME` | 已修复：写入本机已确认的 `D:/Android SDK` |
| BUG-006 | 低 | 2026-12-13 | local.properties 路径转义错误 | SDK 被解析为不存在的路径 | 首次写入 `sdk.dir` 后运行测试 | Windows Properties 路径中的反斜杠转义写法错误 | 已修复：改用正斜杠 `sdk.dir=D:/Android SDK` |
| BUG-007 | 高 | 2026-12-13 | Compose 依赖要求更高 compileSdk | AAR metadata 要求至少 android-37.1 | 首次编译单元测试 | Compose BOM 2026.12.00 的依赖要求 compileSdkMinor=2 | 已修复：设置 `compileSdk=37`、`compileSdkMinor=2` |
| BUG-008 | 中 | 2026-12-13 | OAID 辅助类名被 Kotlin 插值 | 编译报 `Unresolved reference Companion` | 编译 Hook 层 | `$Companion` 被当作 Kotlin 字符串模板变量 | 已修复：转义为 `\$Companion` |
| BUG-009 | 中 | 2026-12-13 | 首页文案三元表达式缺少分支 | 编译报 `'if' must have both main and 'else' branches` | 首次编译 Compose UI | “保护已暂停”状态只设置了条件值，没有 else 文案 | 已修复：补齐暂停状态文案 |
| BUG-010 | 高 | 2026-12-13 | 设置页括号闭合错误 | `LazyColumn` 被提前关闭，后续 `item` 全部报 unresolved | 首次编译 Compose UI | 拼接文件时多写了一个右花括号 | 已修复：删除多余括号并重新编译通过 |
| BUG-011 | 中 | 2026-12-13 | 新 BottomSheet API 缺少初始值 | `rememberBottomSheetState()` 报缺少 `initialValue` | Material 3 1.5 API 替换后编译 | 新 API 要求显式指定初始 Sheet 状态 | 已修复：使用 `SheetValue.Hidden` 初始化 |
| BUG-012 | 高 | 2026-12-13 | Android 17 上 Build 静态 final 字段无法写入 | 真机测试中 `Build.MANUFACTURER/MODEL/RELEASE/SDK_INT/FINGERPRINT` 等仍为真实值；日志报 `sun.misc.Unsafe.staticFieldBase` 不存在，随后 `Field.set` 抛出 `Cannot set public static final field` | 将 `com.blankpass.testtarget` 加入作用域，重启目标应用并读取 Build 字段 | Android 17 的 `sun.misc.Unsafe` 不再暴露 `staticFieldBase/staticFieldOffset`，且反射写入 public static final 字段被拒绝 | 已修复：改为从 `sun.misc.Unsafe.theInternalUnsafe` 取得 `jdk.internal.misc.Unsafe`，使用其 `staticFieldBase/staticFieldOffset/putReference/putInt` 写入；保留清理 `Field.accessFlags` 的兼容回退。Release 真机复测通过 |
| BUG-013 | 高 | 2026-12-13 | SystemProperties Hook 未生效 | 目标应用通过 `android.os.SystemProperties.get("ro.product.model")` 仍读到真实值 | 在测试应用读取 `ro.product.model`、`ro.build.version.release`、`ro.build.version.sdk` | 仅 Hook 公开方法且未先 deoptimize；部分 Android 17 访问路径进入 native getter | 已修复：使用 boot classloader 加载 `SystemProperties`，先 `deoptimize`，同时 Hook `get/native_get`、`getInt/native_get_int`、`getLong/native_get_long`。真机复测 `ro.build.version.release`/`sdk`/`fingerprint` 均返回虚拟模板值 |
| BUG-014 | 中 | 2026-12-13 | OAID 抽象接口方法 Hook 失败 | 日志出现 `Cannot hook abstract methods: com.bun.miitmdid.interfaces.IIdentifier#getOAID()`，虽然 MSA 代理已成功返回虚拟 OAID | 启动带 MSA 假 SDK 的测试应用 | 对 interface 的 abstract 方法直接安装 Hook | 已修复：安装前跳过 `Modifier.isAbstract` 方法；MSA `MdidSdkHelper.InitSdk` 动态代理路径保留。真机 OAID 复测通过且不再出现抽象方法错误 |
| BUG-015 | 低 | 2026-12-14 | Lint 报 HiddenApiBypass 最低 API 错误 | `addHiddenApiExemptions` 被 lint 标记为要求 API 28，而工程 minSdk 为 26 | 运行 `:app:lintDebug` | Hidden API 限制从 Android 9（API 28）开始，旧系统无需调用豁免 API | 已修复：仅在 `SDK_INT >= P` 时调用，API 26/27 返回无需豁免状态；lint 变为 0 errors |
| BUG-016 | 中 | 2026-12-14 | Adaptive Icon 放入 anydpi 导致资源链接失败 | `:app:processDebugResources` 报 `resource mipmap/ic_launcher not found` | 将 Adaptive Icon XML 从 `mipmap-anydpi-v26` 移到 `mipmap-anydpi` 后构建 | AAPT2 要求 `<adaptive-icon>` 位于 `v26` 资源目录 | 已修复：恢复到 `mipmap-anydpi-v26`，保留各密度兼容 PNG；构建与 Lint 通过 |
| BUG-017 | 低 | 2026-12-14 | 英文资源重复声明不可翻译 URL | Lint 报 `Untranslatable`，提示 `settings_coolapk_url/settings_github_url` 在 `values-en` 中被翻译 | 运行 `:app:lintDebug` | URL 已标记 `translatable="false"`，不应再出现在英文资源中 | 已修复：从 `values-en` 删除两个 URL，保留默认资源回退；Lint 告警消失 |
| BUG-018 | 低 | 2026-12-14 | 发布文档换行转义错误 | `CHANGELOG.md` 与 `RELEASE_NOTES_v1.0.1.md` 中出现了字面量 `` `n ``，导致新增条目没有真正换行 | 补充 GPL-3.0 许可与 release 签名说明后检查发布文档 | 文档替换脚本使用单引号字符串，没有展开 PowerShell 换行转义 | 已修复：改用实际换行并复查所有发布文档；不涉及 App 代码和 APK 行为 |
| BUG-019 | 低 | 2026-12-14 | 演示 Activity 在 attachBaseContext 读取 Intent 崩溃 | 首次截图中出现 “Blank Pass has stopped” 弹窗，日志为 `intent` 为 null 的 NullPointerException | 启动 Debug DemoMainActivity 生成截图 | `attachBaseContext` 阶段 Intent 尚未注入 | 已修复：不在 attachBaseContext 读取 Intent，改为在 onCreate 中处理语言参数 |
| BUG-020 | 低 | 2026-12-14 | 演示 Activity 覆盖配置时机错误 | 第二次截图仍出现闪退弹窗，日志为 `getResources() or getAssets() has already been called` | 再次启动 Debug DemoMainActivity | 在 `applyOverrideConfiguration` 前已经读取 Resources | 已修复：改用 `CompositionLocalProvider` 提供本地化 Context/Configuration，并重新截图确认正常 |

| BUG-021 | 高 | 2026-12-14 | SystemProperties native Hook 引发 ART abort | 信息检测器进程被 ART native 方法检查终止 | Android 17 上作用域启用全部字段，读取系统属性 | Hook native_get 的 critical/native 重载后 ART 报 `Check failed: code != nullptr` | 已修复：移除直接 native getter Hook，保留公开 Java getter 与 deoptimize；最终检测器和酷安真机回归未再出现 ART abort |
| BUG-022 | 高 | 2026-12-14 | 全局固定 UUID 导致酷安闪退或白屏 | 首页启动数秒后由 UMeng 异常处理器结束进程 | 酷安 16.5.1 启用全部字段后冷启动；仅关闭 UUID 即恢复首页 | 已捕获 Fragment not an active fragment 异常；全局固定 UUID 使 Fragment.mWho 冲突 | 已修复：仅识别身份用途调用链，其余随机 UUID 保持唯一；最终 APK 三次冷启动、栏目切换与滚动通过，检测器普通 UUID 为 100/100 唯一 |

| BUG-023 | 中 | 2026-12-14 | UUID 调用链识别误判 LSPosed 桥接为系统调用 | 首轮修复不再导致酷安闪退，但检测器具名身份入口仍获得不同 UUID | 安装首轮修复，检测器调用 getInstallationUuid 两次 | 当前框架将 randomUUID 入口桥接生成为随机 android.location 类名，过早命中系统框架边界 | 已修复：先定位 randomUUID 入口，从其后的真实调用方识别身份用途；最终真机身份入口两次结果相同，重启保持稳定 |

| BUG-024 | 高 | 2026-12-14 | 配置监听缺少强引用且运行时分两次发布状态 | 运行较久或并发更新后实时配置可能失效或读取新旧身份混合字段 | 注册监听后发生 GC，再切换字段或更新身份 | SharedPreferences 使用弱引用保存监听；config/profile 分别 volatile 写入且 Build apply 未串行 | 已修复：保留强引用，原子发布快照并串行应用 Build；GC 后字段开关与运行中重新生成身份真机通过；并发极端时序未压力测试 |
| BUG-025 | 高 | 2026-12-14 | Secure Settings Cursor 读取存在漏拦截 | URI 单项查询、copyStringToBuffer 或 getBlob 可读到原始 Android ID | 使用 content://settings/secure/android_id 与 value 投影读取，再使用 Cursor 缓冲区或二进制读取 | 仅检查 selection 数组且只覆盖 getString；查询重载可能重复包裹 | 已修复：识别单项 URI 和 Bundle，避免重复包装；String/buffer/blob 真机返回同一虚拟值；数字转换入口完成代码审查 |
| BUG-026 | 中 | 2026-12-14 | 设备标识格式混用 | getMeid 返回 15 位 IMEI；Google/Huawei 广告 ID 返回 32 位 MSA AAID | 作用域内调用上述 API | 共享 Getter/Telephony 映射未区分各 API 格式 | 已修复：MEID 为稳定 14 hex、广告 ID 为 v4 UUID，身份 JSON 不变；单测和真机通过，Google 路径由本地测试桩验证，Huawei 路径为静态审查 |
| BUG-027 | 中 | 2026-12-14 | OAID 代理对象契约和缓存失效 | equals(self) 为 false；开关关闭后缓存代理的 String 方法返回 null | 缓存 MSA IIdentifier，然后关闭 OAID 并再次读取 | Object 方法被配置分支截断；虚拟代理无法在停用后访问原始 SDK 对象 | 已修复：Object 契约按对象身份处理；真机缓存供应器停用后保留虚拟值，不再 null，重新初始化或重启可恢复原始路径 |
| BUG-028 | 中 | 2026-12-14 | 配置写入失败仍显示成功与后台操作异常未处理 | 服务未连接时总开关仍改变；Binder/写入失败可能导致界面崩溃或忙状态残留 | 未连接 LSPosed 时操作首页开关；写入或生成时服务失联 | 静默吞掉空 preferences，ViewModel 无失败处理，取消异常当普通错误 | 已修复：后台 Mutex 串行 commit、失败回滚受影响缓存键、成功才更新 UI，处理取消和失联；正常写入真机通过，Binder/磁盘故障分支仅静态审查 |
| BUG-029 | 中 | 2026-12-14 | 手动刷新与作用域忙状态不可靠 | 安装/卸载应用后刷新仍显示旧列表；刷新可提前清除等待审批标记 | 缓存列表后安装应用并刷新；等待作用域审批期间刷新 | installedCache 从未失效；refresh 无条件清除 busyPackage | 已修复：手动刷新和恢复前台重建缓存，操作单独管理；正常刷新与作用域显示真机通过，安装卸载/审批中断时序未额外注入 |
| BUG-030 | 低 | 2026-12-14 | 界面版本和保护状态文案写死 | 1.0.2 设置仍显示 1.0.1；暂停后顶栏仍显示实时保护启用 | 查看设置底部版本，关闭首页总开关 | 资源中硬编码版本；状态只判断连接未检查启用状态 | 已修复：读取 BuildConfig，连接和保护状态分别判断；最终真机设置显示 1.0.2、暂停/恢复顶栏正确 |

| BUG-031 | 中 | 2026-12-14 | MSA UDID 与 OAID 字段开关互相干扰 | 关闭 UDID 但开启 OAID 时 MSA 仍获得虚拟 UDID，反向组合则漏拦截 UDID | 分别切换 OAID/UDID 并重新初始化 MSA | InitSdk 和接口默认方法只判断 OAID，全合成代理不能委托未保护字段 | 已修复：混合开关委托真实供应器，默认方法也按字段判断；两组开关的 MSA 测试桩真机通过，非抽象默认方法分支为静态审查 |
| BUG-032 | 高 | 2026-12-14 | 新旧系统版本入口不一致 | SDK_INT 已虚拟但 SDK_INT_FULL、SDK 或预览版本显示仍暴露实际系统版本 | Android 16+ 中读取 SDK_INT_FULL / sdk_full 系统属性 | 版本字段集合遗漏新 API 和旧 SDK 字符串 | 已修复：补齐存在的版本字段和属性；真机虚拟 SDK 33/34 与完整编码和预览显示一致，关闭版本开关恢复实际系统版本 |

| BUG-033 | 低 | 2026-12-14 | 演示身份模板字段矛盾 | Redmi 演示数据沿用 Google 品牌，Android 14 与 Android 13 指纹不一致 | 打开 Debug 演示身份详情核对字段 | copy 模板只更新部分字段 | 已修复：补齐品牌、系统和指纹字段；仅影响合成演示数据 |
| BUG-034 | 低 | 2026-12-14 | 英文演示入口仍显示中文资源 | English 更新演示正文为英文，标题和按钮仍是中文 | 中文系统打开 DemoMainActivity，locale=en，screen=update-prompt | 新版 Compose 的 stringResource 从 LocalResources 读取，演示入口只覆盖 Context 和 Configuration | 已修复：同步提供本地化 Resources，英文弹窗标题、正文、按钮真机复测通过；仅影响 Debug 演示入口 |

> 1.0.2 审查与核心回归已完成，详见 docs/REVIEW_v1.0.2.md。BUG-013 的旧 native Hook 方案已被 BUG-021 撤回。未实际注入的异常分支及架构性采集限制均不计为真机验证。
