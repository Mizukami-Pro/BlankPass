package com.blankpass.lsposed.config

import android.content.SharedPreferences

/**
 * Field-level switches shared by the UI and the hooked process.
 */
data class ProtectionConfig(
    val enabled: Boolean = true,
    val androidId: Boolean = true,
    val installationUuid: Boolean = true,
    val udid: Boolean = true,
    val oaid: Boolean = true,
    val deviceModel: Boolean = true,
    val systemVersion: Boolean = true,
    val deviceFingerprint: Boolean = true
) {
    fun isModelEnabled(): Boolean = enabled && deviceModel
    fun isSystemVersionEnabled(): Boolean = enabled && systemVersion
    fun isUdidEnabled(): Boolean = enabled && udid
    fun isAndroidIdEnabled(): Boolean = enabled && androidId
    fun isUuidEnabled(): Boolean = enabled && installationUuid
    fun isOaidEnabled(): Boolean = enabled && oaid
    fun isFingerprintEnabled(): Boolean = enabled && deviceFingerprint

    companion object {
        val DEFAULTS = ProtectionConfig()

        fun from(preferences: SharedPreferences?): ProtectionConfig {
            return from(preferences?.all.orEmpty())
        }

        fun from(values: Map<String, *>): ProtectionConfig {
            fun flag(key: String) = values[key] as? Boolean ?: true
            return ProtectionConfig(
                enabled = flag(PrefKeys.ENABLED),
                androidId = flag(PrefKeys.TOGGLE_ANDROID_ID),
                installationUuid = flag(PrefKeys.TOGGLE_INSTALLATION_UUID),
                udid = flag(PrefKeys.TOGGLE_UDID),
                oaid = flag(PrefKeys.TOGGLE_OAID),
                deviceModel = flag(PrefKeys.TOGGLE_DEVICE_MODEL),
                systemVersion = flag(PrefKeys.TOGGLE_SYSTEM_VERSION),
                deviceFingerprint = flag(PrefKeys.TOGGLE_DEVICE_FINGERPRINT)
            )
        }
    }
}

object PrefKeys {
    const val GROUP = "blank_pass"
    const val ENABLED = "enabled"
    const val TOGGLE_ANDROID_ID = "toggle_android_id"
    const val TOGGLE_INSTALLATION_UUID = "toggle_installation_uuid"
    const val TOGGLE_UDID = "toggle_udid"
    const val TOGGLE_OAID = "toggle_oaid"
    const val TOGGLE_DEVICE_MODEL = "toggle_device_model"
    const val TOGGLE_SYSTEM_VERSION = "toggle_system_version"
    const val TOGGLE_DEVICE_FINGERPRINT = "toggle_device_fingerprint"
    const val DEFAULT_PROFILE = "profile_default"

    fun profileKey(packageName: String): String = "profile_$packageName"

    val toggleKeys: Set<String> = setOf(
        ENABLED,
        TOGGLE_ANDROID_ID,
        TOGGLE_INSTALLATION_UUID,
        TOGGLE_UDID,
        TOGGLE_OAID,
        TOGGLE_DEVICE_MODEL,
        TOGGLE_SYSTEM_VERSION,
        TOGGLE_DEVICE_FINGERPRINT
    )

    fun isRelevantChange(key: String?, packageName: String): Boolean {
        if (key == null) return true
        return key in toggleKeys || key == DEFAULT_PROFILE || key == profileKey(packageName)
    }
}
