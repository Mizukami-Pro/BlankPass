package com.blankpass.lsposed.hook

internal object TelephonySpoofer {
    private val IMEI_METHODS = setOf("getDeviceId", "getImei", "getMeid")

    fun install(tools: HookTools, runtime: HookRuntime, loader: ClassLoader?) {
        val telephony = tools.loadClass(loader, "android.telephony.TelephonyManager")
        if (telephony != null) {
            tools.hookMethods(
                telephony,
                predicate = { method ->
                    method.name in IMEI_METHODS && method.returnType == String::class.java
                },
                idPrefix = "telephony-imei"
            ) { chain, method ->
                val state = runtime.snapshot
                if (state.config.isUdidEnabled()) {
                    if (method.name == "getMeid") state.meid else state.profile.udid
                } else chain.proceed()
            }

            tools.hookMethods(
                telephony,
                predicate = { method ->
                    method.name == "getSerial" && method.returnType == String::class.java
                },
                idPrefix = "telephony-serial"
            ) { chain, _ ->
                if (runtime.config.isUdidEnabled()) runtime.profile.serial else chain.proceed()
            }
        }

        val build = tools.loadClass(loader, "android.os.Build")
        if (build != null) {
            tools.hookMethods(
                build,
                predicate = { method ->
                    method.name == "getSerial" && method.parameterCount == 0 &&
                        method.returnType == String::class.java
                },
                idPrefix = "build-get-serial"
            ) { chain, _ ->
                if (runtime.config.isUdidEnabled()) runtime.profile.serial else chain.proceed()
            }
        }
    }
}
