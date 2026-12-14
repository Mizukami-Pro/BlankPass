package com.blankpass.lsposed.hook

import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy

/**
 * Best-effort OAID adapter for the MSA SDK and several common vendor-facing identifiers.
 * OAID has no platform-standard API, so unknown or purely native SDKs can bypass this layer.
 */
internal object OaidSpoofer {
    private const val IDENTIFIER = "com.bun.miitmdid.interfaces.IIdentifier"
    private const val LISTENER = "com.bun.miitmdid.interfaces.IIdentifierListener"

    private val HELPER_CLASSES = listOf(
        "com.bun.miitmdid.core.MdidSdkHelper",
        "com.bun.miitmdid.core.MdidSdk",
        "com.bun.miitmdid.core.MdidSdkHelper\$Companion"
    )

    private val STRING_GETTERS = mapOf(
        "com.heytap.openid.sdk.OpenIDSDK" to mapOf(
            "getOAID" to Getter.OAID,
            "getVAID" to Getter.VAID,
            "getAAID" to Getter.AAID,
            "getUDID" to Getter.UDID
        ),
        "com.asus.msa.SupplementaryDID.SupplementaryDID" to mapOf(
            "getOAID" to Getter.OAID,
            "getVAID" to Getter.VAID,
            "getAAID" to Getter.AAID,
            "getUDID" to Getter.UDID
        ),
        "com.samsung.android.deviceidservice.DeviceIdService" to mapOf(
            "getOAID" to Getter.OAID,
            "getVAID" to Getter.VAID,
            "getAAID" to Getter.AAID
        ),
        "com.google.android.gms.ads.identifier.AdvertisingIdClient\$Info" to mapOf(
            "getId" to Getter.AAID
        ),
        "com.huawei.hms.ads.identifier.AdvertisingIdClient\$Info" to mapOf(
            "getId" to Getter.AAID
        ),
        "com.bun.lib.MsaIdInterface" to mapOf(
            "getOAID" to Getter.OAID,
            "getVAID" to Getter.VAID,
            "getAAID" to Getter.AAID,
            "getUDID" to Getter.UDID
        )
    )

    fun install(tools: HookTools, runtime: HookRuntime, loader: ClassLoader?) {
        val identifierClass = tools.loadClass(loader, IDENTIFIER)
        val listenerClass = tools.loadClass(loader, LISTENER)

        if (identifierClass != null) {
            identifierClass.declaredMethods
                .filter { it.parameterCount == 0 && it.returnType == String::class.java && !Modifier.isAbstract(it.modifiers) }
                .forEachIndexed { index, method ->
                    val getter = getterFor(method.name) ?: return@forEachIndexed
                    tools.install(method, "oaid-interface-${method.name}-$index") { chain ->
                        if (runtime.config.isOaidEnabled()) getter.read(runtime) else chain.proceed()
                    }
                }

            identifierClass.declaredMethods
                .filter {
                    it.name == "isSupported" && it.parameterCount == 0 &&
                        it.returnType == Boolean::class.javaPrimitiveType &&
                        !Modifier.isAbstract(it.modifiers)
                }
                .forEachIndexed { index, method ->
                    tools.install(method, "oaid-interface-supported-$index") { chain ->
                        if (runtime.config.isOaidEnabled()) true else chain.proceed()
                    }
                }
        }

        if (identifierClass != null && listenerClass != null && identifierClass.isInterface) {
            HELPER_CLASSES.forEach { helperName ->
                val helper = tools.loadClass(loader, helperName) ?: return@forEach
                tools.hookMethods(
                    helper,
                    predicate = { method ->
                        method.name.equals("InitSdk", ignoreCase = true) &&
                            method.parameterTypes.any { it == listenerClass }
                    },
                    idPrefix = "oaid-init-${helper.simpleName}"
                ) { chain, method ->
                    val listener = chain.args.firstOrNull { listenerClass.isInstance(it) }
                    val proxy = if (runtime.config.isOaidEnabled() && listener != null) {
                        createIdentifierProxy(identifierClass, runtime, tools)
                    } else {
                        null
                    }
                    if (proxy != null && notifyListener(listener!!, listenerClass, proxy)) {
                        tools.defaultValue(method.returnType)
                    } else {
                        chain.proceed()
                    }
                }
            }
        }

        STRING_GETTERS.forEach { (className, methods) ->
            val owner = tools.loadClass(loader, className) ?: return@forEach
            methods.forEach { (methodName, getter) ->
                tools.hookMethods(
                    owner,
                    predicate = { method -> method.name == methodName && method.returnType == String::class.java },
                    idPrefix = "oaid-known-${owner.simpleName}-$methodName"
                ) { chain, _ ->
                    if (runtime.config.isOaidEnabled()) getter.read(runtime) else chain.proceed()
                }
            }

            if (className.contains("AdvertisingIdClient")) {
                tools.hookMethods(
                    owner,
                    predicate = { method ->
                        method.name == "isLimitAdTrackingEnabled" &&
                            method.returnType == Boolean::class.javaPrimitiveType
                    },
                    idPrefix = "oaid-limit-tracking-${owner.simpleName}"
                ) { chain, _ ->
                    if (runtime.config.isOaidEnabled()) false else chain.proceed()
                }
            }
        }
    }

    private fun notifyListener(listener: Any, listenerClass: Class<*>, proxy: Any): Boolean {
        val method = sequenceOf(listenerClass, listener.javaClass)
            .flatMap { it.methods.asSequence() }
            .firstOrNull { candidate ->
                candidate.name.equals("onSupport", ignoreCase = true) &&
                    candidate.parameterTypes.size == 2
            } ?: return false
        return try {
            method.isAccessible = true
            method.invoke(listener, true, proxy)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun createIdentifierProxy(
        identifierClass: Class<*>,
        runtime: HookRuntime,
        tools: HookTools
    ): Any? {
        val classLoader = identifierClass.classLoader ?: return null
        return try {
            Proxy.newProxyInstance(
                classLoader,
                arrayOf(identifierClass),
                InvocationHandler { _, method, _ ->
                    if (!runtime.config.isOaidEnabled()) {
                        tools.defaultValue(method.returnType)
                    } else {
                        when {
                            method.name == "getOAID" -> runtime.profile.oaid
                            method.name == "getVAID" -> runtime.profile.vaid
                            method.name == "getAAID" -> runtime.profile.aaid
                            method.name == "getUDID" -> runtime.profile.udid
                            method.name == "getDevId" -> runtime.profile.udid
                            method.name == "isSupported" -> true
                            method.name == "isOAIDTrackLimited" -> false
                            method.name == "toString" -> "BlankPassIdentifier"
                            method.name == "hashCode" -> System.identityHashCode(identifierClass)
                            method.name == "equals" -> false
                            else -> tools.defaultValue(method.returnType)
                        }
                    }
                }
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun getterFor(name: String): Getter? = when (name) {
        "getOAID" -> Getter.OAID
        "getVAID" -> Getter.VAID
        "getAAID" -> Getter.AAID
        "getUDID" -> Getter.UDID
        "getDevId" -> Getter.UDID
        else -> null
    }

    private enum class Getter {
        OAID,
        VAID,
        AAID,
        UDID;

        fun read(runtime: HookRuntime): String = when (this) {
            OAID -> runtime.profile.oaid
            VAID -> runtime.profile.vaid
            AAID -> runtime.profile.aaid
            UDID -> runtime.profile.udid
        }
    }
}