package com.blankpass.lsposed.data

import com.blankpass.lsposed.config.ProtectionConfig
import com.blankpass.lsposed.identity.IdentityProfile

data class FrameworkInfo(
    val name: String,
    val version: String,
    val versionCode: Long,
    val apiVersion: Int,
    val properties: Long,
    val scopeCount: Int,
    val runningTargetCount: Int
)

data class AppEntry(
    val packageName: String,
    val label: String,
    val isScoped: Boolean,
    val profile: IdentityProfile?
)

data class ConfigSnapshot(
    val connected: Boolean = false,
    val framework: FrameworkInfo? = null,
    val config: ProtectionConfig = ProtectionConfig.DEFAULTS,
    val defaultProfile: IdentityProfile? = null,
    val apps: List<AppEntry> = emptyList()
)