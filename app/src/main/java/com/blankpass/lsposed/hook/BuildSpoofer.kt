package com.blankpass.lsposed.hook

import android.annotation.SuppressLint
import android.os.Build
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.lang.reflect.Field

/**
 * Replaces process-local static Build fields. Direct field access cannot be intercepted with a
 * method hook, so the values are written before the target application reads them.
 */
internal class BuildSpoofer(
    private val runtime: HookRuntime,
    private val logger: HookLogger
) {
    private data class FieldSlot(val field: Field, val original: Any?, var applied: Any? = original)

    private val slots = linkedMapOf<String, FieldSlot>()
    private val hiddenApiExempted: Boolean = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        // Hidden API enforcement starts with Android 9 (API 28).
        true
    } else {
        try {
            HiddenApiBypass.addHiddenApiExemptions(
                "Lsun/misc/Unsafe;",
                "Ljdk/internal/misc/Unsafe;",
                "Ljava/lang/reflect/Field;",
                "Ljava/lang/reflect/AccessibleObject;",
                "Ljava/lang/reflect/Method;",
                "Landroid/os/Build;",
                "Landroid/os/Build\$VERSION;"
            )
        } catch (_: Throwable) {
            false
        }
    }

    init {
        if (!hiddenApiExempted) {
            logger(android.util.Log.WARN, "Hidden API exemptions failed", null)
        }
    }
    private val access = StaticFieldAccess(logger)
    private val warnings = mutableSetOf<String>()

    init {
        register("Build.MANUFACTURER", Build::class.java, "MANUFACTURER")
        register("Build.BRAND", Build::class.java, "BRAND")
        register("Build.MODEL", Build::class.java, "MODEL")
        register("Build.DEVICE", Build::class.java, "DEVICE")
        register("Build.PRODUCT", Build::class.java, "PRODUCT")
        register("Build.BOARD", Build::class.java, "BOARD")
        register("Build.HARDWARE", Build::class.java, "HARDWARE")
        register("Build.BOOTLOADER", Build::class.java, "BOOTLOADER")
        register("Build.RADIO", Build::class.java, "RADIO")
        register("Build.HOST", Build::class.java, "HOST")
        register("Build.USER", Build::class.java, "USER")
        register("Build.TAGS", Build::class.java, "TAGS")
        register("Build.TYPE", Build::class.java, "TYPE")
        register("Build.ID", Build::class.java, "ID")
        register("Build.DISPLAY", Build::class.java, "DISPLAY")
        register("Build.FINGERPRINT", Build::class.java, "FINGERPRINT")
        register("Build.SERIAL", Build::class.java, "SERIAL")

        val versionClass = Build.VERSION::class.java
        register("Version.RELEASE", versionClass, "RELEASE")
        register("Version.RELEASE_OR_CODENAME", versionClass, "RELEASE_OR_CODENAME")
        register("Version.SDK_INT", versionClass, "SDK_INT")
        register("Version.SDK", versionClass, "SDK")
        register("Version.SDK_INT_FULL", versionClass, "SDK_INT_FULL")
        register("Version.RELEASE_OR_PREVIEW_DISPLAY", versionClass, "RELEASE_OR_PREVIEW_DISPLAY")
        register("Version.SECURITY_PATCH", versionClass, "SECURITY_PATCH")
        register("Version.INCREMENTAL", versionClass, "INCREMENTAL")
        register("Version.CODENAME", versionClass, "CODENAME")
        register("Version.BASE_OS", versionClass, "BASE_OS")
        register("Version.PREVIEW_SDK_INT", versionClass, "PREVIEW_SDK_INT")
    }

    @Synchronized
    fun apply() {
        val state = runtime.snapshot
        val config = state.config
        val profile = state.profile

        if (!config.enabled) {
            restoreOriginals()
            return
        }

        if (config.isModelEnabled()) {
            set("Build.MANUFACTURER", profile.manufacturer)
            set("Build.BRAND", profile.brand)
            set("Build.MODEL", profile.model)
            set("Build.DEVICE", profile.device)
            set("Build.PRODUCT", profile.product)
            set("Build.BOARD", profile.board)
            set("Build.HARDWARE", profile.hardware)
            set("Build.BOOTLOADER", profile.bootloader)
            set("Build.RADIO", profile.radio)
            set("Build.HOST", profile.host)
            set("Build.USER", profile.user)
            set("Build.TAGS", profile.tags)
            set("Build.TYPE", profile.buildType)
        } else {
            restoreGroup(MODEL_FIELDS)
        }

        if (config.isSystemVersionEnabled()) {
            set("Version.RELEASE", profile.osRelease)
            set("Version.RELEASE_OR_CODENAME", profile.osRelease)
            set("Version.SDK_INT", profile.sdkInt)
            set("Version.SDK", profile.sdkInt.toString())
            set("Version.SDK_INT_FULL", profile.sdkInt * 100_000)
            set("Version.RELEASE_OR_PREVIEW_DISPLAY", profile.osRelease)
            set("Version.SECURITY_PATCH", profile.securityPatch)
            set("Version.INCREMENTAL", profile.incremental)
            set("Version.CODENAME", "REL")
            set("Version.BASE_OS", "")
            set("Version.PREVIEW_SDK_INT", 0)
        } else {
            restoreGroup(VERSION_FIELDS)
        }

        if (config.isFingerprintEnabled()) {
            set("Build.ID", profile.buildId)
            set("Build.DISPLAY", profile.displayId)
            set("Build.FINGERPRINT", profile.fingerprint)
        } else {
            restoreGroup(FINGERPRINT_FIELDS)
        }

        if (config.isUdidEnabled()) {
            set("Build.SERIAL", profile.serial)
        } else {
            set("Build.SERIAL", slots["Build.SERIAL"]?.original)
        }
    }

    fun restoreOriginals() {
        slots.forEach { (name, slot) -> set(name, slot.original) }
    }

    private fun restoreGroup(names: Set<String>) {
        names.forEach { name ->
            slots[name]?.let { slot -> set(name, slot.original) }
        }
    }

    private fun set(name: String, value: Any?) {
        val slot = slots[name] ?: return
        if (slot.applied == value) return
        try {
            access.set(slot.field, value)
            slot.applied = value
        } catch (error: Throwable) {
            warnOnce("Failed to write $name", error)
        }
    }

    private fun register(name: String, owner: Class<*>, fieldName: String) {
        try {
            val field = owner.getDeclaredField(fieldName)
            field.isAccessible = true
            slots[name] = FieldSlot(field, field.get(null))
        } catch (_: Throwable) {
            // Field availability differs between Android versions.
        }
    }

    private fun warnOnce(message: String, error: Throwable) {
        if (!warnings.add(message)) return
        logger(android.util.Log.WARN, message, error)
    }

    @SuppressLint("DiscouragedPrivateApi")
    private class StaticFieldAccess(private val logger: HookLogger) {
        private data class Writer(
            val unsafe: Any,
            val base: java.lang.reflect.Method,
            val offset: java.lang.reflect.Method,
            val putReference: java.lang.reflect.Method?,
            val putInt: java.lang.reflect.Method?,
            val putLong: java.lang.reflect.Method?,
            val putBoolean: java.lang.reflect.Method?
        )

        private val writer: Writer? = createWriter()

        private fun createWriter(): Writer? {
            val sunUnsafeClass: Class<*>
            val sunUnsafe: Any
            try {
                sunUnsafeClass = Class.forName("sun.misc.Unsafe")
                val theUnsafe = sunUnsafeClass.getDeclaredField("theUnsafe")
                theUnsafe.isAccessible = true
                sunUnsafe = theUnsafe.get(null) ?: error("sun.misc.Unsafe.theUnsafe is null")
            } catch (error: Throwable) {
                logger(android.util.Log.WARN, "Unsafe initialization failed", error)
                return null
            }

            // Android 17 moved staticFieldBase/staticFieldOffset to jdk.internal.misc.Unsafe.
            // sun.misc.Unsafe still exposes the internal singleton through theInternalUnsafe.
            try {
                val internalClass = Class.forName("jdk.internal.misc.Unsafe")
                val internalField = sunUnsafeClass.getDeclaredField("theInternalUnsafe")
                internalField.isAccessible = true
                val internalUnsafe = internalField.get(null) ?: error("theInternalUnsafe is null")
                return Writer(
                    internalUnsafe,
                    internalClass.getMethod("staticFieldBase", Field::class.java),
                    internalClass.getMethod("staticFieldOffset", Field::class.java),
                    internalClass.getMethod(
                        "putReference",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                        Any::class.java
                    ),
                    internalClass.getMethod(
                        "putInt",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                        Int::class.javaPrimitiveType
                    ),
                    internalClass.getMethod(
                        "putLong",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                        Long::class.javaPrimitiveType
                    ),
                    internalClass.getMethod(
                        "putBoolean",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                        Boolean::class.javaPrimitiveType
                    )
                )
            } catch (error: Throwable) {
                logger(android.util.Log.DEBUG, "Internal Unsafe unavailable; trying sun.misc.Unsafe", error)
            }

            return try {
                Writer(
                    sunUnsafe,
                    sunUnsafeClass.getMethod("staticFieldBase", Field::class.java),
                    sunUnsafeClass.getMethod("staticFieldOffset", Field::class.java),
                    sunUnsafeClass.getMethod(
                        "putObject",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                        Any::class.java
                    ),
                    sunUnsafeClass.getMethod(
                        "putInt",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                        Int::class.javaPrimitiveType
                    ),
                    sunUnsafeClass.getMethod(
                        "putLong",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                        Long::class.javaPrimitiveType
                    ),
                    sunUnsafeClass.getMethod(
                        "putBoolean",
                        Any::class.java,
                        Long::class.javaPrimitiveType,
                        Boolean::class.javaPrimitiveType
                    )
                )
            } catch (error: Throwable) {
                logger(android.util.Log.WARN, "Unsafe initialization failed", error)
                null
            }
        }

        fun set(field: Field, value: Any?) {
            val current = writer
            if (current != null) {
                try {
                    val base = current.base.invoke(current.unsafe, field)
                    val offset = current.offset.invoke(current.unsafe, field) as Long
                    when (value) {
                        is Int -> requireWriter(current.putInt, field, "putInt").invoke(
                            current.unsafe,
                            base,
                            offset,
                            value
                        )
                        is Long -> requireWriter(current.putLong, field, "putLong").invoke(
                            current.unsafe,
                            base,
                            offset,
                            value
                        )
                        is Boolean -> requireWriter(current.putBoolean, field, "putBoolean").invoke(
                            current.unsafe,
                            base,
                            offset,
                            value
                        )
                        else -> requireWriter(current.putReference, field, "putReference").invoke(
                            current.unsafe,
                            base,
                            offset,
                            value
                        )
                    }
                    return
                } catch (error: Throwable) {
                    logger(android.util.Log.DEBUG, "Unsafe field write failed for ${field.name}", error)
                }
            }

            try {
                field.isAccessible = true
                clearFinalFlag(field)
                field.set(null, value)
            } catch (error: Throwable) {
                logger(android.util.Log.DEBUG, "Reflective final field write failed for ${field.name}", error)
                throw error
            }
        }

        private fun requireWriter(
            method: java.lang.reflect.Method?,
            field: Field,
            name: String
        ): java.lang.reflect.Method = method ?: throw NoSuchMethodException("$name for ${field.name}")

        private fun clearFinalFlag(field: Field) {
            try {
                val accessFlags = Field::class.java.getDeclaredField("accessFlags")
                accessFlags.isAccessible = true
                val flags = accessFlags.getInt(field)
                accessFlags.setInt(field, flags and 0x10.inv())
            } catch (error: Throwable) {
                logger(android.util.Log.DEBUG, "Field accessFlags unavailable for ${field.name}", error)
            }
        }
    }

    companion object {
        private val MODEL_FIELDS = setOf(
            "Build.MANUFACTURER", "Build.BRAND", "Build.MODEL", "Build.DEVICE", "Build.PRODUCT",
            "Build.BOARD", "Build.HARDWARE", "Build.BOOTLOADER", "Build.RADIO", "Build.HOST",
            "Build.USER", "Build.TAGS", "Build.TYPE"
        )
        private val VERSION_FIELDS = setOf(
            "Version.RELEASE", "Version.RELEASE_OR_CODENAME", "Version.SDK_INT",
            "Version.SDK", "Version.SDK_INT_FULL", "Version.RELEASE_OR_PREVIEW_DISPLAY",
            "Version.SECURITY_PATCH", "Version.INCREMENTAL", "Version.CODENAME",
            "Version.BASE_OS", "Version.PREVIEW_SDK_INT"
        )
        private val FINGERPRINT_FIELDS = setOf("Build.ID", "Build.DISPLAY", "Build.FINGERPRINT")
    }
}
