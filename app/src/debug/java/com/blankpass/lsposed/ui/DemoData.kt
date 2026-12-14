package com.blankpass.lsposed.ui

import com.blankpass.lsposed.config.ProtectionConfig
import com.blankpass.lsposed.data.AppEntry
import com.blankpass.lsposed.data.ConfigSnapshot
import com.blankpass.lsposed.data.FrameworkInfo
import com.blankpass.lsposed.identity.IdentityProfile
import java.util.Locale

object DemoData {
    fun state(locale: Locale): UiState {
        val chinese = locale.language == "zh"
        val defaultProfile = IdentityProfile(
            templateId = "pixel-8-pro",
            manufacturer = "Google",
            brand = "google",
            model = "Pixel 8 Pro",
            device = "husky",
            product = "husky",
            board = "husky",
            hardware = "husky",
            osRelease = "14",
            sdkInt = 34,
            securityPatch = "2025-01-05",
            buildId = "AP1A.240505.004",
            incremental = "11622364",
            displayId = "AP1A.240505.004",
            bootloader = "ripcurrent",
            radio = "g5300g-240430-240508-b-11846469",
            host = "abfarm",
            user = "android-build",
            tags = "release-keys",
            buildType = "user",
            androidId = "9b42d7e1c65a830f",
            installationUuid = "5c9e2a74-1d83-4b60-8f25-7a3e6c1d9b04",
            udid = "357421096284731",
            serial = "GP8P7N2K5R9D",
            oaid = "4b7e1c92-6d35-4a80-9f12-c5e8a3d7b061",
            vaid = "VAID_BLANKPASS_DEMO_2026",
            aaid = "8d3f6a1c4b9e7205f1a8c6e2b7d94035",
            fingerprint = "google/husky/husky:14/AP1A.240505.004/11622364:user/release-keys",
            generatedAt = 1765699200000L
        )
        val targetProfile = defaultProfile.copy(
            templateId = "redmi-note-13-pro-plus",
            manufacturer = "Xiaomi",
            brand = "Redmi",
            model = "23090RA98C",
            device = "zircon",
            product = "zircon",
            board = "zircon",
            hardware = "mt6895",
            osRelease = "13",
            sdkInt = 33,
            securityPatch = "2024-05-01",
            androidId = "a41cb29be6d943fa",
            installationUuid = "7e3b2d10-8c5a-4f61-9b47-2a6d0c8e5f13",
            udid = "861204937561028",
            serial = "BPT4N8R2K6V9",
            oaid = "9d1b6e42-7a35-4c80-b6f1-3e8a2c5d7b04",
            vaid = "VAID_BLANKPASS_DEMO_TARGET",
            aaid = "6f2a8c1d4e9b7305a1c8e6f2b7d94031",
            buildId = "TKQ1.220829.002",
            incremental = "V816.0.3.0.TMPCNXM",
            displayId = "TKQ1.220829.002",
            fingerprint = "Redmi/zircon/zircon:13/TKQ1.220829.002/V816.0.3.0.TMPCNXM:user/release-keys"
        )
        val apps = listOf(
            AppEntry(
                packageName = "com.blankpass.testtarget",
                label = if (chinese) "空白通行证检测器" else "Blank Pass Test Target",
                isScoped = true,
                profile = targetProfile
            ),
            AppEntry(
                packageName = "com.demo.shopping",
                label = if (chinese) "示例商城" else "Demo Store",
                isScoped = true,
                profile = defaultProfile
            ),
            AppEntry(
                packageName = "com.demo.news",
                label = if (chinese) "示例资讯" else "Demo News",
                isScoped = false,
                profile = null
            ),
            AppEntry(
                packageName = "com.demo.tools",
                label = if (chinese) "示例工具箱" else "Demo Toolbox",
                isScoped = false,
                profile = null
            ),
            AppEntry(
                packageName = "com.demo.music",
                label = if (chinese) "示例音乐" else "Demo Music",
                isScoped = false,
                profile = null
            )
        )
        return UiState(
            loading = false,
            connected = true,
            snapshot = ConfigSnapshot(
                connected = true,
                framework = FrameworkInfo(
                    name = "LSPosed",
                    version = "2.2.1",
                    versionCode = 7021L,
                    apiVersion = 102,
                    properties = 0L,
                    scopeCount = 2,
                    runningTargetCount = 1
                ),
                config = ProtectionConfig(systemVersion = false),
                defaultProfile = defaultProfile,
                apps = apps
            )
        )
    }
}
