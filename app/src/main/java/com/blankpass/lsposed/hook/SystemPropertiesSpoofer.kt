package com.blankpass.lsposed.hook

import android.util.Log
import java.lang.reflect.Modifier

/**
 * Hooks the Java property getters after deoptimization. Directly hooking the native/critical
 * native accessors can abort ART on Android 17; those methods must stay untouched.
 *
 * Native __system_property_get calls made directly by application code remain outside this
 * Java-level adapter and are documented as a limitation.
 */
internal object SystemPropertiesSpoofer {
    fun install(
        tools: HookTools,
        runtime: HookRuntime,
        loader: ClassLoader?,
        logger: HookLogger
    ) {
        val owner = try {
            Class.forName("android.os.SystemProperties", false, null)
        } catch (error: Throwable) {
            logger(Log.DEBUG, "Bootstrap SystemProperties not found; trying target loader", error)
            tools.loadClass(loader, "android.os.SystemProperties")
        } ?: return

        logger(
            Log.DEBUG,
            "SystemProperties loaded: " + owner.declaredMethods.joinToString { method ->
                "${method.name}(${method.parameterTypes.joinToString { it.simpleName }}):${method.returnType.simpleName}"
            },
            null
        )

        installStringHooks(tools, owner, runtime, "get")
        installIntHooks(tools, owner, runtime, "getInt")
        installLongHooks(tools, owner, runtime, "getLong")
    }

    private fun installStringHooks(
        tools: HookTools,
        owner: Class<*>,
        runtime: HookRuntime,
        methodName: String
    ) {
        tools.hookMethods(
            owner,
            predicate = { method ->
                Modifier.isStatic(method.modifiers) &&
                    method.name == methodName &&
                    method.returnType == String::class.java
            },
            idPrefix = "system-property-$methodName",
            deoptimizeFirst = true
        ) { chain, _ ->
            val key = chain.args.firstOrNull() as? String
            val value = key?.let { mappedValue(it, runtime) }
            if (value != null) value else chain.proceed()
        }
    }

    private fun installIntHooks(
        tools: HookTools,
        owner: Class<*>,
        runtime: HookRuntime,
        methodName: String
    ) {
        tools.hookMethods(
            owner,
            predicate = { method ->
                Modifier.isStatic(method.modifiers) &&
                    method.name == methodName &&
                    method.returnType == Int::class.javaPrimitiveType &&
                    method.parameterTypes.firstOrNull() == String::class.java
            },
            idPrefix = "system-property-$methodName",
            deoptimizeFirst = true
        ) { chain, _ ->
            val key = chain.args.firstOrNull() as? String
            if (key == "ro.build.version.sdk" && runtime.config.isSystemVersionEnabled()) {
                runtime.profile.sdkInt
            } else {
                chain.proceed()
            }
        }
    }

    private fun installLongHooks(
        tools: HookTools,
        owner: Class<*>,
        runtime: HookRuntime,
        methodName: String
    ) {
        tools.hookMethods(
            owner,
            predicate = { method ->
                Modifier.isStatic(method.modifiers) &&
                    method.name == methodName &&
                    method.returnType == Long::class.javaPrimitiveType &&
                    method.parameterTypes.firstOrNull() == String::class.java
            },
            idPrefix = "system-property-$methodName",
            deoptimizeFirst = true
        ) { chain, _ ->
            val key = chain.args.firstOrNull() as? String
            if (key == "ro.build.version.sdk" && runtime.config.isSystemVersionEnabled()) {
                runtime.profile.sdkInt.toLong()
            } else {
                chain.proceed()
            }
        }
    }

    private fun mappedValue(key: String, runtime: HookRuntime): String? {
        val state = runtime.snapshot
        val config = state.config
        val profile = state.profile
        return when {
            !config.enabled -> null
            config.isModelEnabled() && key in MODEL_PROPERTIES -> when (key) {
                "ro.product.model", "ro.product.model_for_attestation" -> profile.model
                "ro.product.brand", "ro.product.brand_for_attestation" -> profile.brand
                "ro.product.manufacturer", "ro.product.manufacturer_for_attestation" -> profile.manufacturer
                "ro.product.device", "ro.product.device_for_attestation" -> profile.device
                "ro.product.name" -> profile.product
                "ro.product.board", "ro.board.platform" -> profile.board
                "ro.hardware", "ro.boot.hardware" -> profile.hardware
                "ro.bootloader" -> profile.bootloader
                "ro.boot.radio", "gsm.version.baseband" -> profile.radio
                else -> null
            }
            config.isSystemVersionEnabled() && key in VERSION_PROPERTIES -> when (key) {
                "ro.build.version.release", "ro.build.version.release_or_codename" -> profile.osRelease
                "ro.build.version.release_or_preview_display" -> profile.osRelease
                "ro.build.version.sdk" -> profile.sdkInt.toString()
                "ro.build.version.sdk_full" -> "${profile.sdkInt}.0"
                "ro.build.version.security_patch" -> profile.securityPatch
                "ro.build.version.incremental" -> profile.incremental
                "ro.build.version.base_os" -> ""
                else -> null
            }
            config.isFingerprintEnabled() && key in FINGERPRINT_PROPERTIES -> when (key) {
                "ro.build.fingerprint" -> profile.fingerprint
                "ro.build.id" -> profile.buildId
                "ro.build.display.id" -> profile.displayId
                else -> null
            }
            config.isUdidEnabled() && key in UDID_PROPERTIES -> when (key) {
                "ro.serialno", "ro.boot.serialno" -> profile.serial
                else -> null
            }
            else -> null
        }
    }

    private val MODEL_PROPERTIES = setOf(
        "ro.product.model", "ro.product.model_for_attestation",
        "ro.product.brand", "ro.product.brand_for_attestation",
        "ro.product.manufacturer", "ro.product.manufacturer_for_attestation",
        "ro.product.device", "ro.product.device_for_attestation",
        "ro.product.name", "ro.product.board", "ro.board.platform", "ro.hardware",
        "ro.boot.hardware", "ro.bootloader", "ro.boot.radio", "gsm.version.baseband"
    )
    private val VERSION_PROPERTIES = setOf(
        "ro.build.version.release", "ro.build.version.release_or_codename", "ro.build.version.sdk",
        "ro.build.version.sdk_full", "ro.build.version.release_or_preview_display",
        "ro.build.version.security_patch", "ro.build.version.incremental", "ro.build.version.base_os"
    )
    private val FINGERPRINT_PROPERTIES = setOf(
        "ro.build.fingerprint", "ro.build.id", "ro.build.display.id"
    )
    private val UDID_PROPERTIES = setOf("ro.serialno", "ro.boot.serialno")
}
