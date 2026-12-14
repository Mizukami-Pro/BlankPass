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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.Collator
import java.util.Locale
import kotlin.coroutines.resume

class ConfigRepository(
    private val context: Context,
    private val serviceFlow: StateFlow<XposedService?>
) {
    private val packageManager = context.packageManager
    private var installedCache: List<InstalledApp>? = null
    private val mutationMutex = Mutex()

    suspend fun loadSnapshot(reloadApps: Boolean = false): ConfigSnapshot = withContext(Dispatchers.IO) {
        mutationMutex.withLock {
            if (reloadApps) installedCache = null
            val service = serviceFlow.value ?: return@withContext ConfigSnapshot()
            val preferences = service.getRemotePreferences(PrefKeys.GROUP)
            val actualSdk = Build.VERSION.SDK_INT

            val values = preferences.all
            val pendingProfiles = linkedMapOf<String, Any?>()
            fun ensureProfile(key: String, packageName: String): IdentityProfile {
                val existing = IdentityProfileJson.decode(values[key] as? String)
                if (existing != null && existing.sdkInt <= actualSdk) return existing
                return VirtualIdentityGenerator.generate(packageName, actualSdk).also {
                    pendingProfiles[key] = IdentityProfileJson.encode(it)
                }
            }
            val defaultProfile = ensureProfile(PrefKeys.DEFAULT_PROFILE, "default")
            val scope = service.scope.toSet()
            val profiles = scope.associateWith { packageName ->
                ensureProfile(PrefKeys.profileKey(packageName), packageName)
            }
            if (pendingProfiles.isNotEmpty()) saveValues(preferences, pendingProfiles)

            val installed = installedApps()
            val installedNames = installed.mapTo(hashSetOf()) { it.packageName }
            val scopeOnly = scope.asSequence()
                .filter { packageName -> packageName !in installedNames }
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
                config = ProtectionConfig.from(values),
                defaultProfile = defaultProfile,
                apps = allApps
            )
        }
    }
    suspend fun writeEnabled(enabled: Boolean): Result<Unit> = mutatePreferences {
        saveValues(it, mapOf(PrefKeys.ENABLED to enabled))
    }

    suspend fun writeToggle(key: String, enabled: Boolean): Result<Unit> = mutatePreferences {
        require(key in PrefKeys.toggleKeys && key != PrefKeys.ENABLED)
        saveValues(it, mapOf(key to enabled))
    }

    suspend fun regenerateDefault(): Result<IdentityProfile> = mutatePreferences { preferences ->
        val profile = VirtualIdentityGenerator.generate("default", Build.VERSION.SDK_INT)
        saveValues(preferences, mapOf(PrefKeys.DEFAULT_PROFILE to IdentityProfileJson.encode(profile)))
        profile
    }

    suspend fun regenerateForPackage(packageName: String): Result<IdentityProfile> = mutatePreferences { preferences ->
        val profile = VirtualIdentityGenerator.generate(packageName, Build.VERSION.SDK_INT)
        saveValues(preferences, mapOf(PrefKeys.profileKey(packageName) to IdentityProfileJson.encode(profile)))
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
                        if (continuation.isActive) continuation.resume(
                            if (packageName in approved) Result.success(Unit) else Result.failure(
                                IllegalStateException(context.getString(R.string.error_scope_not_approved))
                            )
                        )
                    }

                    override fun onScopeRequestFailed(message: String) {
                        if (continuation.isActive) continuation.resume(Result.failure(IllegalStateException(message)))
                    }
                })
            } catch (error: CancellationException) {
                throw error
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

    private suspend fun <T> mutatePreferences(action: (SharedPreferences) -> T): Result<T> =
        withContext(Dispatchers.IO) {
            mutationMutex.withLock {
                try {
                    val service = serviceFlow.value ?: error(context.getString(R.string.error_lsposed_not_connected))
                    Result.success(action(service.getRemotePreferences(PrefKeys.GROUP)))
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    Result.failure(error)
                }
            }
        }

    // RemotePreferences.apply() discards its asynchronous commit result. Commit off the UI
    // thread so failed persistence cannot be presented to the user as a successful change.
    private fun saveValues(preferences: SharedPreferences, values: Map<String, Any?>) {
        val previous = preferences.all
        fun editorFor(changes: Map<String, Any?>): SharedPreferences.Editor = preferences.edit().also { editor ->
            changes.forEach { (key, value) ->
                when (value) {
                    null -> editor.remove(key)
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    else -> error("Unsupported preference type")
                }
            }
        }
        try {
            check(editorFor(values).commit()) { context.getString(R.string.error_write_config) }
        } catch (error: Throwable) {
            // The service SDK updates its local cache before commit; restore affected keys
            // too, otherwise a retry of the same value could become a false no-op success.
            runCatching { editorFor(values.keys.associateWith { previous[it] }).commit() }
            throw error
        }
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
        val collator = Collator.getInstance(Locale.getDefault())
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
