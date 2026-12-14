package com.blankpass.lsposed.hook

import java.util.UUID
import java.util.Locale

internal object UuidSpoofer {
    fun install(tools: HookTools, runtime: HookRuntime, loader: ClassLoader?) {
        val owner = tools.loadClass(loader, "java.util.UUID") ?: return
        val method = owner.declaredMethods.firstOrNull {
            it.name == "randomUUID" && it.parameterCount == 0 && it.returnType == UUID::class.java
        } ?: return

        tools.install(method, "uuid-random", deoptimizeFirst = true) { chain ->
            // UUIDs also identify Fragments, jobs, transactions and request nonces. Reusing
            // one value for all calls corrupts those consumers (e.g. Fragment.mWho).
            val state = runtime.snapshot
            if (state.config.isUuidEnabled() && isIdentityRequest(Throwable().stackTrace)) {
                state.installationUuid
            } else {
                chain.proceed()
            }
        }
    }

    /** Conservative recognition: an unknown purpose must retain randomUUID's uniqueness. */
    private fun isIdentityRequest(stack: Array<StackTraceElement>): Boolean {
        // LSPosed can generate the entry stub under an arbitrary framework class name.
        // Start AFTER that method, so bridge implementation details cannot classify the caller.
        val entry = stack.indexOfFirst { it.methodName == "randomUUID" }
        if (entry < 0) return false
        var callers = 0
        for (index in entry + 1 until stack.size) {
            val frame = stack[index]
            val owner = frame.className
            if (TRANSPARENT_PREFIXES.any(owner::startsWith)) continue
            // Never infer identity intent from a caller outside a framework/library boundary.
            if (FRAMEWORK_PREFIXES.any(owner::startsWith)) return false
            if (++callers > 8) return false

            if (!frame.methodName.contains("id", ignoreCase = true)) continue
            val method = frame.methodName.substringBefore('$').lowercase(Locale.ROOT)
            if (method in IDENTITY_METHODS) return true
        }
        return false
    }

    private val IDENTITY_METHODS = setOf(
        "getinstallationid", "getinstallationuuid", "getorcreateinstallationid",
        "getorcreateinstallationuuid", "createinstallationid", "createinstallationuuid",
        "generateinstallationid", "generateinstallationuuid", "loadinstallationid",
        "loadinstallationuuid", "readinstallationid", "readinstallationuuid",
        "getdeviceid", "getdeviceuuid", "getuniquedeviceid", "getudid",
        "getorcreatedeviceid", "getorcreatedeviceuuid", "createdeviceid", "createdeviceuuid",
        "generatedeviceid", "generatedeviceuuid", "loaddeviceid", "loaddeviceuuid"
    )

    private val TRANSPARENT_PREFIXES = listOf(
        "com.blankpass.lsposed.hook.", "io.github.libxposed.", "org.lsposed.",
        "java.", "javax.", "jdk.", "sun.", "dalvik."
    )
    private val FRAMEWORK_PREFIXES = listOf(
        "android.", "androidx.", "kotlin.", "kotlinx.", "com.google.android.material."
    )
}
