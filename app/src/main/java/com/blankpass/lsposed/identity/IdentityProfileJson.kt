package com.blankpass.lsposed.identity

import org.json.JSONException
import org.json.JSONObject

/**
 * Explicit JSON mapping keeps the profile format stable across releases and avoids reflection
 * based serializers in the hooked process.
 */
object IdentityProfileJson {
    fun encode(profile: IdentityProfile): String = JSONObject().apply {
        put("schemaVersion", profile.schemaVersion)
        put("templateId", profile.templateId)
        put("manufacturer", profile.manufacturer)
        put("brand", profile.brand)
        put("model", profile.model)
        put("device", profile.device)
        put("product", profile.product)
        put("board", profile.board)
        put("hardware", profile.hardware)
        put("osRelease", profile.osRelease)
        put("sdkInt", profile.sdkInt)
        put("securityPatch", profile.securityPatch)
        put("buildId", profile.buildId)
        put("incremental", profile.incremental)
        put("displayId", profile.displayId)
        put("bootloader", profile.bootloader)
        put("radio", profile.radio)
        put("host", profile.host)
        put("user", profile.user)
        put("tags", profile.tags)
        put("buildType", profile.buildType)
        put("androidId", profile.androidId)
        put("installationUuid", profile.installationUuid)
        put("udid", profile.udid)
        put("serial", profile.serial)
        put("oaid", profile.oaid)
        put("vaid", profile.vaid)
        put("aaid", profile.aaid)
        put("fingerprint", profile.fingerprint)
        put("generatedAt", profile.generatedAt)
    }.toString()

    fun decode(raw: String?): IdentityProfile? {
        if (raw.isNullOrBlank()) return null
        return try {
            val json = JSONObject(raw)
            IdentityProfile(
                schemaVersion = json.optInt("schemaVersion", 0),
                templateId = json.getString("templateId"),
                manufacturer = json.getString("manufacturer"),
                brand = json.getString("brand"),
                model = json.getString("model"),
                device = json.getString("device"),
                product = json.getString("product"),
                board = json.getString("board"),
                hardware = json.getString("hardware"),
                osRelease = json.getString("osRelease"),
                sdkInt = json.getInt("sdkInt"),
                securityPatch = json.getString("securityPatch"),
                buildId = json.getString("buildId"),
                incremental = json.getString("incremental"),
                displayId = json.getString("displayId"),
                bootloader = json.getString("bootloader"),
                radio = json.getString("radio"),
                host = json.getString("host"),
                user = json.getString("user"),
                tags = json.getString("tags"),
                buildType = json.getString("buildType"),
                androidId = json.getString("androidId"),
                installationUuid = json.getString("installationUuid"),
                udid = json.getString("udid"),
                serial = json.getString("serial"),
                oaid = json.getString("oaid"),
                vaid = json.getString("vaid"),
                aaid = json.getString("aaid"),
                fingerprint = json.getString("fingerprint"),
                generatedAt = json.optLong("generatedAt", 0L)
            ).takeIf { it.schemaVersion == IdentityProfile.CURRENT_SCHEMA_VERSION && it.isPlausible }
        } catch (_: JSONException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}