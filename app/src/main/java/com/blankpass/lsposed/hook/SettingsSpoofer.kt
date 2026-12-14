package com.blankpass.lsposed.hook

import android.content.ContentResolver
import android.database.Cursor
import android.database.CursorWrapper
import android.database.CharArrayBuffer
import android.net.Uri
import android.os.Bundle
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
            val state = runtime.snapshot
            if (chain.args.getOrNull(1) == ANDROID_ID && state.config.isAndroidIdEnabled()) {
                state.profile.androidId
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
            if (uri == null || !isSecureSettingsUri(uri) || !runtime.config.isAndroidIdEnabled()) {
                return@hookMethods chain.proceed()
            }
            val cursor = chain.proceed() as? Cursor
            if (cursor != null && cursor !is SpoofedSettingsCursor) {
                val query = chain.args.getOrNull(2) as? Bundle
                val selection = query?.getString(ContentResolver.QUERY_ARG_SQL_SELECTION)
                    ?: chain.args.getOrNull(2) as? String
                val selectionArgs = query?.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS)
                    ?: chain.args.getOrNull(3) as? Array<*>
                val onlyAndroidId = uri.lastPathSegment == ANDROID_ID ||
                    (selection != null && NAME_SELECTION.matches(selection) &&
                        selectionArgs?.size == 1 && selectionArgs[0] == ANDROID_ID)
                SpoofedSettingsCursor(cursor, runtime, onlyAndroidId)
            } else {
                cursor
            }
        }
    }

    private val NAME_SELECTION = Regex("""\s*\(?\s*name\s*=\s*\?\s*\)?\s*""", RegexOption.IGNORE_CASE)

    private fun isSecureSettingsUri(uri: Uri): Boolean {
        return uri.scheme == "content" && uri.authority?.substringAfter('@') == "settings" &&
            uri.pathSegments.firstOrNull() == "secure"
    }

    private class SpoofedSettingsCursor(
        cursor: Cursor,
        private val runtime: HookRuntime,
        private val onlyAndroidId: Boolean
    ) : CursorWrapper(cursor) {
        private val nameIndex = cursor.getColumnIndex("name")
        private val valueIndex = cursor.getColumnIndex("value")

        private fun virtualValue(columnIndex: Int): String? {
            val state = runtime.snapshot
            if (!state.config.isAndroidIdEnabled() || columnIndex != valueIndex) {
                return null
            }
            val isAndroidId = when {
                nameIndex >= 0 -> super.getString(nameIndex) == ANDROID_ID
                else -> onlyAndroidId
            }
            return if (isAndroidId) state.profile.androidId else null
        }

        override fun getString(columnIndex: Int): String? = virtualValue(columnIndex) ?: super.getString(columnIndex)
        override fun getBlob(columnIndex: Int): ByteArray? =
            virtualValue(columnIndex)?.toByteArray(Charsets.UTF_8) ?: super.getBlob(columnIndex)

        override fun copyStringToBuffer(columnIndex: Int, buffer: CharArrayBuffer) {
            val value = virtualValue(columnIndex) ?: return super.copyStringToBuffer(columnIndex, buffer)
            if (buffer.data == null || buffer.data.size < value.length) buffer.data = CharArray(value.length)
            value.toCharArray(buffer.data, 0, 0, value.length)
            buffer.sizeCopied = value.length
        }

        override fun getLong(columnIndex: Int): Long =
            virtualValue(columnIndex)?.let { it.toLongOrNull() ?: 0L } ?: super.getLong(columnIndex)
        override fun getInt(columnIndex: Int): Int =
            virtualValue(columnIndex)?.let { it.toLongOrNull()?.toInt() ?: 0 } ?: super.getInt(columnIndex)
        override fun getShort(columnIndex: Int): Short =
            virtualValue(columnIndex)?.let { it.toLongOrNull()?.toShort() ?: 0.toShort() } ?: super.getShort(columnIndex)
        override fun getFloat(columnIndex: Int): Float =
            virtualValue(columnIndex)?.let { it.toFloatOrNull() ?: 0f } ?: super.getFloat(columnIndex)
        override fun getDouble(columnIndex: Int): Double =
            virtualValue(columnIndex)?.let { it.toDoubleOrNull() ?: 0.0 } ?: super.getDouble(columnIndex)
    }
}
