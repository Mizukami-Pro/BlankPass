package com.blankpass.lsposed.hook

import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy
import java.lang.reflect.InvocationTargetException
import java.util.concurrent.atomic.AtomicReference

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
            "getId" to Getter.ADVERTISING_ID
        ),
        "com.huawei.hms.ads.identifier.AdvertisingIdClient\$Info" to mapOf(
            "getId" to Getter.ADVERTISING_ID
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
                        val state = runtime.snapshot
                        if (getter.enabled(state)) getter.read(state) else chain.proceed()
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
                    val state = runtime.snapshot
                    val listenerIndex = chain.args.indexOfFirst { listenerClass.isInstance(it) }
                    val listener = chain.args.getOrNull(listenerIndex)
                    if (listener == null || (!state.config.isOaidEnabled() && !state.config.isUdidEnabled())) {
                        return@hookMethods chain.proceed()
                    }
                    val proxy = if (state.config.isOaidEnabled() && state.config.isUdidEnabled()) {
                        createIdentifierProxy(identifierClass, runtime, tools)
                    } else null
                    if (proxy != null && notifyListener(listener, listenerClass, proxy)) {
                        tools.defaultValue(method.returnType)
                    } else {
                        val wrapped = wrapListener(listener, listenerClass, identifierClass, runtime, tools)
                            ?: return@hookMethods chain.proceed()
                        val args = chain.args.toTypedArray()
                        args[listenerIndex] = wrapped
                        chain.proceed(args)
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
                    val state = runtime.snapshot
                    if (getter.enabled(state)) getter.read(state) else chain.proceed()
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
        tools: HookTools,
        delegate: Any? = null
    ): Any? {
        val classLoader = identifierClass.classLoader ?: return null
        val lastEnabled = AtomicReference(runtime.snapshot)
        return try {
            Proxy.newProxyInstance(
                classLoader,
                arrayOf(identifierClass),
                InvocationHandler { self, method, args ->
                    // Object contracts must remain valid even after protection is disabled.
                    when (method.name) {
                        "toString" -> "BlankPassIdentifier"
                        "hashCode" -> System.identityHashCode(self)
                        "equals" -> self === args?.firstOrNull()
                        else -> {
                            val current = runtime.snapshot
                            val getter = getterFor(method.name)
                            val protected = getter?.enabled(current) ?: current.config.isOaidEnabled()
                            if (!protected && delegate != null) {
                                return@InvocationHandler invokeDelegate(method, delegate, args)
                            }
                            val state = if (protected) {
                                lastEnabled.set(current)
                                current
                            } else lastEnabled.get()
                            // An issued synthetic supplier has no real SDK delegate. Keep its
                            // last virtual values usable; new InitSdk calls use the real SDK.
                            when (method.name) {
                                "getOAID" -> state.profile.oaid
                                "getVAID" -> state.profile.vaid
                                "getAAID" -> state.profile.aaid
                                "getUDID", "getDevId" -> state.profile.udid
                                "isSupported" -> true
                                "isOAIDTrackLimited" -> false
                                else -> tools.defaultValue(method.returnType)
                            }
                        }
                    }
                }
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun wrapListener(
        listener: Any,
        listenerClass: Class<*>,
        identifierClass: Class<*>,
        runtime: HookRuntime,
        tools: HookTools
    ): Any? {
        if (!listenerClass.isInterface) return null
        return Proxy.newProxyInstance(listenerClass.classLoader, arrayOf(listenerClass)) { self, method, args ->
            when (method.name) {
                "equals" -> self === args?.firstOrNull()
                "hashCode" -> System.identityHashCode(self)
                "toString" -> "BlankPassIdentifierListener"
                else -> {
                    val forwarded = args?.copyOf()
                    if (method.name.equals("onSupport", ignoreCase = true) && forwarded != null) {
                        val index = forwarded.indexOfFirst { identifierClass.isInstance(it) }
                        if (index >= 0) forwarded[index] = createIdentifierProxy(
                            identifierClass, runtime, tools, forwarded[index]
                        ) ?: forwarded[index]
                    }
                    invokeDelegate(method, listener, forwarded)
                }
            }
        }
    }

    private fun invokeDelegate(method: Method, delegate: Any, args: Array<out Any?>?): Any? {
        return try {
            method.isAccessible = true
            method.invoke(delegate, *(args ?: emptyArray()))
        } catch (error: InvocationTargetException) {
            throw error.targetException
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
        ADVERTISING_ID,
        UDID;

        fun enabled(state: HookRuntime.Snapshot): Boolean =
            if (this == UDID) state.config.isUdidEnabled() else state.config.isOaidEnabled()

        fun read(state: HookRuntime.Snapshot): String {
            return when (this) {
                OAID -> state.profile.oaid
                VAID -> state.profile.vaid
                AAID -> state.profile.aaid
                ADVERTISING_ID -> state.advertisingId
                UDID -> state.profile.udid
            }
        }
    }
}
