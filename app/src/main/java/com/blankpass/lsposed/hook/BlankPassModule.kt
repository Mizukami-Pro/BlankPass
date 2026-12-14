package com.blankpass.lsposed.hook

import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import com.blankpass.lsposed.config.PrefKeys
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam

/**
 * Modern LibXposed API 102 entry point.
 *
 * The module UI writes Remote Preferences; this entry only installs hooks and updates the
 * process-local runtime when a relevant preference changes.
 */
class BlankPassModule : XposedModule() {
    private var initialized = false
    private var preferences: SharedPreferences? = null
    private var runtime: HookRuntime? = null
    private var buildSpoofer: BuildSpoofer? = null
    private var preferenceListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private val updateLock = Any()

    override fun onModuleLoaded(param: ModuleLoadedParam) {
        log(Log.INFO, TAG, "Loaded in ${param.processName}; framework=$frameworkName $frameworkVersion API=$apiVersion")
    }

    override fun onPackageReady(param: PackageReadyParam) {
        if (!param.isFirstPackage || initialized) return
        initialized = true

        val logger: HookLogger = { priority, message, error ->
            if (error == null) log(priority, TAG, message) else log(priority, TAG, message, error)
        }

        // Capture the real SDK before BuildSpoofer replaces the static field.
        val actualSdk = Build.VERSION.SDK_INT
        preferences = try {
            getRemotePreferences(PrefKeys.GROUP)
        } catch (error: Throwable) {
            logger(Log.WARN, "Remote Preferences unavailable; using deterministic fallback", error)
            null
        }

        val currentRuntime = HookRuntime(param.packageName, actualSdk, preferences)
        runtime = currentRuntime

        val tools = HookTools(this, logger)
        buildSpoofer = BuildSpoofer(currentRuntime, logger).also { it.apply() }

        SettingsSpoofer.install(tools, currentRuntime, param.classLoader)
        SystemPropertiesSpoofer.install(tools, currentRuntime, param.classLoader, logger)
        UuidSpoofer.install(tools, currentRuntime, param.classLoader)
        TelephonySpoofer.install(tools, currentRuntime, param.classLoader)
        OaidSpoofer.install(tools, currentRuntime, param.classLoader)

        preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (PrefKeys.isRelevantChange(key, param.packageName)) {
                synchronized(updateLock) {
                    try {
                        if (currentRuntime.refresh()) buildSpoofer?.apply()
                    } catch (error: Throwable) {
                        logger(Log.WARN, "Configuration update failed; retaining previous identity", error)
                    }
                }
            }
        }
        preferences?.registerOnSharedPreferenceChangeListener(preferenceListener)

        logger(
            Log.INFO,
            "Hooks installed for ${param.packageName}: " +
                "profile=${currentRuntime.profile.templateId}, sdk=${currentRuntime.profile.sdkInt}",
            null
        )
    }

    companion object {
        private const val TAG = "BlankPass"
    }
}
