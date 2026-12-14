# Changelog

## 1.0.2 - 2026-12-14

### Added

- 启动时自动检查 GitHub 正式版。连接失败或没有更新时，当天不再自动请求；支持手动重试和系统浏览器打开 Release 页。
- Check stable GitHub releases on startup. Failure or no update suppresses automatic requests for the rest of the local day; manual retries and opening releases in the default browser remain available.
- 身份详情增加 MEID 和广告 ID；检测器增加 Cursor、完整 SDK、UUID 唯一性和缓存 OAID 供应器探针。
- Display MEID and advertising ID in identity details; extend the separate verifier with Cursor, full SDK, UUID uniqueness, and cached OAID supplier probes.

### Fixed

- 修复全局固定 `UUID.randomUUID()` 引发的酷安 Fragment 标识冲突、启动闪退或白屏。仅识别到设备/安装身份生成调用时返回虚拟 UUID，普通随机 UUID 保持唯一。
- Fix Coolapk startup crashes / blank screens caused by duplicate Fragment UUIDs. Only recognized device / installation identity generation receives a stable virtual UUID; ordinary UUIDs remain unique.
- 移除 `SystemProperties.native_get*` 的直接 Hook，避免 Android 17 上的 ART abort；保留公开 Java getter 的 deoptimize 和拦截。
- Remove direct `SystemProperties.native_get*` hooks to avoid Android 17 ART aborts; retain deoptimization and interception of public Java getters.
- 更新中英文设置说明与覆盖边界，说明未知、混淆及已经缓存的 UUID 不保证接管。
- 修复配置监听弱引用、配置/身份分次发布、Secure Settings Cursor 漏拦截、MEID/广告 ID 格式错误、OAID 代理缓存失效和 OAID/UDID 开关互相干扰。
- Fix weak preference listeners, split runtime state publication, missed Secure Settings Cursor reads, MEID / advertising ID formats, cached OAID supplier validity, and OAID / UDID switch interference.
- 补齐 SDK 字符串、完整 SDK 编码、预览版本显示与系统属性；修复写入失败仍显示成功、刷新列表缓存、忙状态管理、暂停状态和版本文案。
- Cover legacy SDK strings, full SDK codes, preview display and properties; correct write-failure feedback, app-list refresh, operation state, paused status, and version text.
- 修正 Debug 演示身份字段一致性和英文资源覆盖；正式版不包含演示入口。
- Correct synthetic demo profile consistency and English resource overrides; the demo entry is excluded from Release builds.

### Performance and compatibility

- 配置写入移至后台并串行提交；复用身份解析和派生标识，跳过未改变的 Build 字段，减少应用扫描、排序和十六进制格式化的重复工作。
- Move serialized configuration writes off the main thread; cache decoded identities and derived identifiers, skip unchanged Build fields, and reduce repeated package scans, sorting, and hexadecimal formatting.
- 保持身份 JSON schema 与 Release 签名兼容。普通随机 UUID 保持原始唯一性；纯 Native 和未知/混淆的身份入口仍不保证覆盖。
- Preserve the identity JSON schema and Release signing key. Ordinary UUIDs retain their original uniqueness; native-only and unrecognized or obfuscated identity paths are not guaranteed to be covered.
- 10 个单测通过，Debug/Release 构建通过，Lint 0 errors / 15 warnings；完整验证范围见 `docs/REVIEW_v1.0.2.md`。
- Ten unit tests and both builds pass; Lint reports 0 errors / 15 warnings. See `docs/REVIEW_v1.0.2.md` for the validation scope.

## 1.0.1 - 2026-12-14

### Added

- 完整 English UI，跟随系统语言切换。
- 设置页作者卡片：水上优择。
- Coolapk 与 GitHub 开发者主页跳转。
- 新品牌图标：Adaptive Icon、圆形图标和 Android 13 单色主题图标。
- 项目以 GNU GPL v3.0 only 许可证开源。
- 中英文复数数量文案。
- README 拆分为中文 / English 双入口，重制全部演示图。
- 配套检测器拆分为独立开源仓库 BlankPass-TestTarget。

### Changed

- `app_name` 在英文环境显示为 “Blank Pass”。
- 应用内错误消息、设置页、身份详情和 LSPosed 状态全部迁移到字符串资源。
- Release 版本更新为 `1.0.1 (2)`。
- 公共 Release 改用专用 release keystore 签名。

### Fixed

- 修复 Adaptive Icon 放入 `mipmap-anydpi` 后 AAPT2 找不到 `mipmap/ic_launcher` 的构建错误。
- 清理 `values-en` 中重复声明的不可翻译 URL。
- 清理未使用的字符串资源。

## 1.0.0 - 2026-12-13

### Added

- LibXposed API 102 LSPosed 模块基础工程。
- 每应用独立虚拟身份、默认身份管理和 Remote Preferences 实时配置。
- Android ID、UUID、UDID/IMEI、OAID、机型、系统版本和设备指纹拦截。
- MSA OAID/VAID/AAID 代理适配。
- Material 3 中文界面、深色模式和动态取色。
- Xiaomi 13 / Android 17 真机 Hook 验收。
