package com.blankpass.lsposed.data

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import com.blankpass.lsposed.R
import com.blankpass.lsposed.config.PrefKeys
import com.blankpass.lsposed.config.ProtectionConfig
import com.blankpass.lsposed.identity.IdentityProfile
import com.blankpass.lsposed.identity.IdentityProfileJson
import com.blankpass.lsposed.identity.VirtualIdentityGenerator
import io.github.libxposed.service.XposedService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale
import kotlin.coroutines.resume

class ConfigRepository(
    private val context: Context,
    private val serviceFlow: StateFlow<XposedService?>
) {
    private val packageManager = context.packageManager
    private var installedCache: List<InstalledApp>? = null

    suspend fun loadSnapshot(): ConfigSnapshot = withContext(Dispatchers.IO) {
        val service = serviceFlow.value ?: return@withContext ConfigSnapshot()
        val preferences = service.getRemotePreferences(PrefKeys.GROUP)
        val actualSdk = Build.VERSION.SDK_INT

        val defaultProfile = ensureDefaultProfile(preferences, actualSdk)
        val scope = service.scope.toSet()
        val profiles = scope.associateWith { packageName ->
            ensureProfileFor(preferences, packageName, actualSdk)
        }

        val installed = installedApps()
        val scopeOnly = scope.asSequence()
            .filter { packageName -> installed.none { it.packageName == packageName } }
            .map { packageName -> InstalledApp(packageName, labelFor(packageName), true) }
            .toList()

        val allApps = (installed + scopeOnly)
            .distinctBy { it.packageName }
            .map { app ->
                AppEntry(
                    packageName = app.packageName,
                    label = app.label,
                    isScoped = app.packageName in scope,
                    profile = profiles[app.packageName]
                )
            }
            .sortedWith(appComparator())

        ConfigSnapshot(
            connected = true,
            framework = FrameworkInfo(
                name = service.frameworkName,
                version = service.frameworkVersion,
                versionCode = service.frameworkVersionCode,
                apiVersion = service.apiVersion,
                properties = service.frameworkProperties,
                scopeCount = scope.size,
                runningTargetCount = runCatching { service.runningTargets.size }.getOrDefault(0)
            ),
            config = ProtectionConfig.from(preferences),
            defaultProfile = defaultProfile,
            apps = allApps
        )
    }
    fun writeEnabled(enabled: Boolean) {
        preferencesOrNull()?.edit()?.putBoolean(PrefKeys.ENABLED, enabled)?.apply()
    }

    fun writeToggle(key: String, enabled: Boolean) {
        preferencesOrNull()?.edit()?.putBoolean(key, enabled)?.apply()
    }

    suspend fun regenerateDefault(): IdentityProfile? = withContext(Dispatchers.IO) {
        val preferences = preferencesOrNull() ?: return@withContext null
        val profile = VirtualIdentityGenerator.generate("default", Build.VERSION.SDK_INT)
        preferences.edit().putString(PrefKeys.DEFAULT_PROFILE, IdentityProfileJson.encode(profile)).apply()
        profile
    }

    suspend fun regenerateForPackage(packageName: String): IdentityProfile? = withContext(Dispatchers.IO) {
        val preferences = preferencesOrNull() ?: return@withContext null
        val profile = VirtualIdentityGenerator.generate(packageName, Build.VERSION.SDK_INT)
        preferences.edit().putString(PrefKeys.profileKey(packageName), IdentityProfileJson.encode(profile)).apply()
        profile
    }

    suspend fun requestScope(packageName: String): Result<Unit> = withContext(Dispatchers.Main.immediate) {
        val service = serviceFlow.value ?: return@withContext Result.failure(
            IllegalStateException(context.getString(R.string.error_lsposed_not_connected))
        )
        suspendCancellableCoroutine { continuation ->
            try {
                service.requestScope(listOf(packageName), object : XposedService.OnScopeEventListener {
                    override fun onScopeRequestApproved(approved: List<String>) {
                        if (continuation.isActive) continuation.resume(Result.success(Unit))
                    }

                    override fun onScopeRequestFailed(message: String) {
                        if (continuation.isActive) continuation.resume(Result.failure(IllegalStateException(message)))
                    }
                })
            } catch (error: Throwable) {
                if (continuation.isActive) continuation.resume(Result.failure(error))
            }
        }
    }

    suspend fun removeScope(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        val service = serviceFlow.value ?: return@withContext Result.failure(
            IllegalStateException(context.getString(R.string.error_lsposed_not_connected))
        )
        runCatching { service.removeScope(listOf(packageName)) }
    }

    fun invalidateInstalledApps() {
        installedCache = null
    }
    private fun preferencesOrNull(): SharedPreferences? =
        try {
            serviceFlow.value?.getRemotePreferences(PrefKeys.GROUP)
        } catch (_: Throwable) {
            null
        }

    private fun ensureDefaultProfile(preferences: SharedPreferences, actualSdk: Int): IdentityProfile {
        val existing = IdentityProfileJson.decode(preferences.getString(PrefKeys.DEFAULT_PROFILE, null))
        if (existing != null && existing.sdkInt <= actualSdk) return existing
        val profile = VirtualIdentityGenerator.generate("default", actualSdk)
        preferences.edit().putString(PrefKeys.DEFAULT_PROFILE, IdentityProfileJson.encode(profile)).apply()
        return profile
    }

    private fun ensureProfileFor(
        preferences: SharedPreferences,
        packageName: String,
        actualSdk: Int
    ): IdentityProfile {
        val key = PrefKeys.profileKey(packageName)
        val existing = IdentityProfileJson.decode(preferences.getString(key, null))
        if (existing != null && existing.sdkInt <= actualSdk) return existing
        val profile = VirtualIdentityGenerator.generate(packageName, actualSdk)
        preferences.edit().putString(key, IdentityProfileJson.encode(profile)).apply()
        return profile
    }

    private fun installedApps(): List<InstalledApp> {
        installedCache?.let { return it }
        val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = packageManager.queryIntentActivities(launchIntent, 0)
        val result = resolved
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map {
                InstalledApp(
                    packageName = it.activityInfo.packageName,
                    label = it.loadLabel(packageManager).toString(),
                    isScoped = false
                )
            }
            .sortedWith(compareBy(Collator.getInstance(Locale.CHINA)) { it.label })
            .toList()
        installedCache = result
        return result
    }

    private fun labelFor(packageName: String): String = try {
        val info = packageManager.getApplicationInfo(packageName, 0)
        packageManager.getApplicationLabel(info).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        packageName
    }

    private fun appComparator(): Comparator<AppEntry> {
        val collator = Collator.getInstance(Locale.CHINA)
        return Comparator { left, right ->
            if (left.isScoped != right.isScoped) {
                if (left.isScoped) -1 else 1
            } else {
                collator.compare(left.label, right.label)
            }
        }
    }

    private data class InstalledApp(
        val packageName: String,
        val label: String,
        val isScoped: Boolean
    )
}