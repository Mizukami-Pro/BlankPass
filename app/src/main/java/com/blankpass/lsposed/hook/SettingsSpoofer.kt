package com.blankpass.lsposed.hook

import android.content.ContentResolver
import android.database.Cursor
import android.database.CursorWrapper
import android.net.Uri
import android.provider.Settings

internal object SettingsSpoofer {
    private const val ANDROID_ID = Settings.Secure.ANDROID_ID

    fun install(tools: HookTools, runtime: HookRuntime, loader: ClassLoader?) {
        val secureClass = tools.loadClass(loader, "android.provider.Settings\$Secure") ?: return

        tools.hookMethods(
            secureClass,
            predicate = { method ->
                (method.name == "getString" || method.name == "getStringForUser") &&
                    method.returnType == String::class.java
            },
            idPrefix = "secure-settings-string"
        ) { chain, _ ->
            if (chain.args.any { it == ANDROID_ID } && runtime.config.isAndroidIdEnabled()) {
                runtime.profile.androidId
            } else {
                chain.proceed()
            }
        }

        val resolverClass = ContentResolver::class.java
        tools.hookMethods(
            resolverClass,
            predicate = { method ->
                method.name == "query" && method.returnType == Cursor::class.java &&
                    method.parameterTypes.firstOrNull() == Uri::class.java
            },
            idPrefix = "content-resolver-query"
        ) { chain, _ ->
            val uri = chain.args.firstOrNull() as? Uri
            val cursor = chain.proceed() as? Cursor
            if (cursor != null && uri != null && isSecureSettingsUri(uri) && runtime.config.isAndroidIdEnabled()) {
                val onlyAndroidId = chain.args
                    .filterIsInstance<Array<*>>()
                    .flatMap { it.asIterable() }
                    .filterIsInstance<String>()
                    .any { it == ANDROID_ID }
                SpoofedSettingsCursor(cursor, runtime, onlyAndroidId)
            } else {
                cursor
            }
        }
    }

    private fun isSecureSettingsUri(uri: Uri): Boolean {
        val content = Settings.Secure.CONTENT_URI
        return uri == content || uri.toString().startsWith(content.toString() + "/")
    }

    private class SpoofedSettingsCursor(
        cursor: Cursor,
        private val runtime: HookRuntime,
        private val onlyAndroidId: Boolean
    ) : CursorWrapper(cursor) {
        private val nameIndex = cursor.getColumnIndex("name")
        private val valueIndex = cursor.getColumnIndex("value")

        override fun getString(columnIndex: Int): String? {
            if (!runtime.config.isAndroidIdEnabled() || columnIndex != valueIndex) {
                return super.getString(columnIndex)
            }
            val isAndroidId = when {
                nameIndex >= 0 -> super.getString(nameIndex) == ANDROID_ID
                else -> onlyAndroidId
            }
            return if (isAndroidId) runtime.profile.androidId else super.getString(columnIndex)
        }
    }
}