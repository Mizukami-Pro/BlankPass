package com.blankpass.lsposed.hook

import java.util.UUID

internal object UuidSpoofer {
    fun install(tools: HookTools, runtime: HookRuntime, loader: ClassLoader?) {
        val owner = tools.loadClass(loader, "java.util.UUID") ?: return
        val method = owner.declaredMethods.firstOrNull {
            it.name == "randomUUID" && it.parameterCount == 0 && it.returnType == UUID::class.java
        } ?: return

        tools.install(method, "uuid-random") { chain ->
            if (runtime.config.isUuidEnabled()) {
                UUID.fromString(runtime.profile.installationUuid)
            } else {
                chain.proceed()
            }
        }
    }
}