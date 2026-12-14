package com.blankpass.lsposed.hook

import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedInterface.ExceptionMode
import io.github.libxposed.api.XposedInterface.Hooker
import java.lang.reflect.Executable
import java.lang.reflect.Method

internal typealias HookLogger = (priority: Int, message: String, error: Throwable?) -> Unit

internal class HookTools(
    private val xposed: XposedInterface,
    private val logger: HookLogger
) {
    fun loadClass(loader: ClassLoader?, name: String): Class<*>? =
        try {
            Class.forName(name, false, loader)
        } catch (error: Throwable) {
            logger(android.util.Log.DEBUG, "Class not present: $name", null)
            null
        }

    fun install(
        executable: Executable,
        id: String,
        deoptimizeFirst: Boolean = false,
        hooker: Hooker
    ) {
        try {
            try {
                executable.isAccessible = true
            } catch (_: Throwable) {
                // Some hidden framework methods are still hookable without this flag.
            }
            if (deoptimizeFirst) {
                try {
                    xposed.deoptimize(executable)
                } catch (error: Throwable) {
                    logger(
                        android.util.Log.DEBUG,
                        "Deoptimize failed: $id -> ${executable.declaringClass.name}#${executable.name}",
                        error
                    )
                }
            }
            xposed.hook(executable)
                .setId(id)
                .setExceptionMode(ExceptionMode.PROTECTIVE)
                .intercept(hooker)
            logger(
                android.util.Log.DEBUG,
                "Hook installed: $id -> ${executable.declaringClass.name}#${executable.name}",
                null
            )
        } catch (error: Throwable) {
            logger(android.util.Log.WARN, "Hook failed: $id -> ${executable.declaringClass.name}#${executable.name}", error)
        }
    }

    fun hookStringMethods(
        owner: Class<*>,
        name: String,
        idPrefix: String,
        value: (HookRuntime) -> String,
        runtime: HookRuntime,
        enabled: (HookRuntime) -> Boolean
    ) {
        owner.declaredMethods
            .filter { it.name == name && it.returnType == String::class.java }
            .forEachIndexed { index, method ->
                install(method, "$idPrefix-$name-$index") { chain ->
                    if (enabled(runtime)) value(runtime) else chain.proceed()
                }
            }
    }

    fun hookMethods(
        owner: Class<*>,
        predicate: (Method) -> Boolean,
        idPrefix: String,
        deoptimizeFirst: Boolean = false,
        hooker: (chain: XposedInterface.Chain, method: Method) -> Any?
    ) {
        owner.declaredMethods
            .filter(predicate)
            .forEachIndexed { index, method ->
                install(
                    method,
                    "$idPrefix-${method.name}-$index",
                    deoptimizeFirst = deoptimizeFirst
                ) { chain ->
                    hooker(chain, method)
                }
            }
    }

    fun defaultValue(type: Class<*>): Any? = when (type) {
        java.lang.Boolean.TYPE -> false
        java.lang.Byte.TYPE -> 0.toByte()
        java.lang.Short.TYPE -> 0.toShort()
        java.lang.Integer.TYPE -> 0
        java.lang.Long.TYPE -> 0L
        java.lang.Float.TYPE -> 0f
        java.lang.Double.TYPE -> 0.0
        java.lang.Character.TYPE -> '\u0000'
        else -> null
    }
}