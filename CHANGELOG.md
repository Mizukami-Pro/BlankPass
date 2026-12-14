# Changelog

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
