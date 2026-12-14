package com.blankpass.lsposed.update

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.blankpass.lsposed.BuildConfig
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject

internal class LocalUpdateStore(context: Context) : UpdateStore {
    private val preferences = context.getSharedPreferences("update_checks", Context.MODE_PRIVATE)
    private fun SharedPreferences.Editor.string(key: String, value: String?) =
        if (value == null) remove(key) else putString(key, value)

    override var quietDay: String?
        get() = preferences.getString("quiet_day", null)
        set(value) { check(preferences.edit().string("quiet_day", value).commit()) }
    override var lastDay: String?
        get() = preferences.getString("last_day", null)
        set(value) { preferences.edit().string("last_day", value).apply() }
    override var lastError: UpdateError?
        get() = preferences.getString("error", null)?.let { value -> UpdateError.entries.find { it.name == value } }
        set(value) { preferences.edit().string("error", value?.name).apply() }
    override var cachedRelease: ReleaseInfo?
        get() = runCatching {
            val raw = preferences.getString("release", null) ?: return@runCatching null
            val json = JSONObject(raw)
            val tag = json.getString("tag")
            val page = json.getString("page")
            if (ReleaseVersion.parse(tag) == null || !GitHubUpdateSource.isReleasePage(page)) return@runCatching null
            ReleaseInfo(tag, page, json.optString("notes"))
        }.getOrNull()
        set(value) {
            val encoded = value?.let {
                JSONObject().put("tag", it.tag).put("page", it.pageUrl).put("notes", it.notes).toString()
            }
            preferences.edit().string("release", encoded).apply()
        }
}

internal object GitHubUpdateSource {
    private const val ENDPOINT = "https://api.github.com/repos/Mizukami-Pro/BlankPass/releases/latest"
    private const val RELEASE_PREFIX = "https://github.com/Mizukami-Pro/BlankPass/releases/"

    fun isReleasePage(value: String): Boolean = value.startsWith(RELEASE_PREFIX)

    fun fetch(): ReleaseInfo {
        Log.i("BlankPassUpdate", "Requesting GitHub latest release")
        val connection = URL(ENDPOINT).openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 10_000
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "BlankPass/${BuildConfig.VERSION_NAME}")
            val status = connection.responseCode
            if (status == 403 || status == 429) throw UpdateException(UpdateError.RATE_LIMIT)
            if (status != 200) throw UpdateException(UpdateError.RESPONSE)
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val result = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    if (result.length + count > 262_144) throw UpdateException(UpdateError.RESPONSE)
                    result.append(buffer, 0, count)
                }
                result.toString()
            }
            return try {
                val json = JSONObject(body)
                val tag = json.getString("tag_name")
                val page = json.getString("html_url")
                if (json.optBoolean("draft") || json.optBoolean("prerelease") ||
                    ReleaseVersion.parse(tag) == null || !isReleasePage(page)) {
                    throw UpdateException(UpdateError.RESPONSE)
                }
                ReleaseInfo(tag, page, json.optString("body").take(8_000))
            } catch (error: org.json.JSONException) {
                throw UpdateException(UpdateError.RESPONSE)
            }
        } finally {
            connection.disconnect()
        }
    }
}
