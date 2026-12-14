# BlankPass Test Target

开发用验收应用，不属于最终 LSPosed 模块 APK。

用途：

- 读取并显示 Android ID、Build 字段、Build.VERSION、Fingerprint
- 读取 UUID、Build.SERIAL、Telephony IMEI/MEID/DeviceId
- 读取 SystemProperties 的机型、版本、SDK 和指纹
- 通过内置的假 MSA SDK 测试 OAID / VAID / AAID / UDID

构建：

```powershell
.\gradlew.bat -p test-target :app:assembleDebug
```

输出：`test-target/app/build/outputs/apk/debug/app-debug.apk`
