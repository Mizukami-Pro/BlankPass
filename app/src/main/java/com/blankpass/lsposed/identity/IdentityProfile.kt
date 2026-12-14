package com.blankpass.lsposed.identity

import java.util.Locale

/**
 * A complete, internally consistent virtual device identity.
 *
 * The values in this class are never derived from the real device identity except for the
 * real SDK version used to choose a compatible [sdkInt]. Once generated, the profile is stored
 * in Remote Preferences and reused by every process of the target application.
 */
data class IdentityProfile(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val templateId: String,
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val product: String,
    val board: String,
    val hardware: String,
    val osRelease: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildId: String,
    val incremental: String,
    val displayId: String,
    val bootloader: String,
    val radio: String,
    val host: String,
    val user: String,
    val tags: String,
    val buildType: String,
    val androidId: String,
    val installationUuid: String,
    val udid: String,
    val serial: String,
    val oaid: String,
    val vaid: String,
    val aaid: String,
    val fingerprint: String,
    val generatedAt: Long
) {
    // Derived from the saved identity; the v1 JSON and existing user IDs remain compatible.
    val meid: String get() = installationUuid.replace("-", "").take(14).uppercase(Locale.ROOT)

    val advertisingId: String
        get() = aaid.let { value ->
            "${value.substring(0, 8)}-${value.substring(8, 12)}-4${value.substring(13, 16)}-" +
                "${"89ab"[value[16].digitToInt(16) and 3]}${value.substring(17, 20)}-${value.substring(20)}"
        }

    val deviceLabel: String
        get() = "$manufacturer $model"

    val osLabel: String
        get() = "Android $osRelease · API $sdkInt"

    val isPlausible: Boolean
        get() = templateId.isNotBlank() &&
            manufacturer.isNotBlank() &&
            brand.isNotBlank() &&
            model.isNotBlank() &&
            device.isNotBlank() &&
            product.isNotBlank() &&
            board.isNotBlank() &&
            osRelease.isNotBlank() &&
            sdkInt in 26..99 &&
            androidId.matches(ANDROID_ID_REGEX) &&
            installationUuid.matches(UUID_REGEX) &&
            udid.matches(IMEI_REGEX) &&
            serial.isNotBlank() &&
            oaid.matches(OAID_REGEX) &&
            vaid.isNotBlank() &&
            aaid.matches(AAID_REGEX) &&
            fingerprint.isNotBlank()

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1

        private val ANDROID_ID_REGEX = Regex("^[0-9a-f]{16}$")
        private val UUID_REGEX = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")
        private val IMEI_REGEX = Regex("^[0-9]{15}$")
        private val OAID_REGEX = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")
        private val AAID_REGEX = Regex("^[0-9a-f]{32}$")
    }
}
