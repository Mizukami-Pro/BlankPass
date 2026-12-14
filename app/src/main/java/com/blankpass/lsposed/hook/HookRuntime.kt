package com.blankpass.lsposed.hook

import android.content.SharedPreferences
import com.blankpass.lsposed.config.PrefKeys
import com.blankpass.lsposed.config.ProtectionConfig
import com.blankpass.lsposed.identity.IdentityProfile
import com.blankpass.lsposed.identity.IdentityProfileJson
import com.blankpass.lsposed.identity.VirtualIdentityGenerator

/**
 * Mutable, process-local view of the Remote Preferences. Hooks always read from this object so
 * UI changes can take effect without restarting the target process.
 */
internal class HookRuntime(
    val packageName: String,
    val actualSdkInt: Int,
    private val preferences: SharedPreferences?
) {
    @Volatile
    var config: ProtectionConfig = ProtectionConfig.DEFAULTS
        private set

    @Volatile
    var profile: IdentityProfile = VirtualIdentityGenerator.generateDeterministic(packageName, actualSdkInt)
        private set

    init {
        refresh()
    }

    @Synchronized
    fun refresh() {
        config = ProtectionConfig.from(preferences)
        val raw = preferences?.getString(PrefKeys.profileKey(packageName), null)
            ?: preferences?.getString(PrefKeys.DEFAULT_PROFILE, null)
        val loaded = IdentityProfileJson.decode(raw)
        profile = if (loaded != null && loaded.sdkInt <= actualSdkInt) {
            loaded
        } else {
            VirtualIdentityGenerator.generateDeterministic(packageName, actualSdkInt)
        }
    }
}