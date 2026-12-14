package com.blankpass.lsposed.hook

import android.content.SharedPreferences
import com.blankpass.lsposed.config.PrefKeys
import com.blankpass.lsposed.config.ProtectionConfig
import com.blankpass.lsposed.identity.IdentityProfile
import com.blankpass.lsposed.identity.IdentityProfileJson
import com.blankpass.lsposed.identity.VirtualIdentityGenerator
import java.util.UUID

/**
 * Mutable, process-local view of the Remote Preferences. Hooks always read from this object so
 * UI changes can take effect without restarting the target process.
 */
internal class HookRuntime(
    val packageName: String,
    val actualSdkInt: Int,
    private val preferences: SharedPreferences?
) {
    data class Snapshot(
        val config: ProtectionConfig,
        val profile: IdentityProfile,
        val installationUuid: UUID = UUID.fromString(profile.installationUuid),
        val meid: String = profile.meid,
        val advertisingId: String = profile.advertisingId
    )

    private val fallbackProfile by lazy { VirtualIdentityGenerator.generateDeterministic(packageName, actualSdkInt) }
    private var profileRaw: String? = null
    private var cachedProfile: IdentityProfile? = null
    private var cachedSnapshot: Snapshot? = null

    @Volatile
    var snapshot: Snapshot = readSnapshot()
        private set

    val config: ProtectionConfig get() = snapshot.config
    val profile: IdentityProfile get() = snapshot.profile

    @Synchronized
    fun refresh(): Boolean {
        val next = readSnapshot()
        if (next.config == snapshot.config && next.profile == snapshot.profile) return false
        snapshot = next
        return true
    }

    private fun readSnapshot(): Snapshot {
        val values = preferences?.all.orEmpty()
        val raw = values[PrefKeys.profileKey(packageName)] as? String
            ?: values[PrefKeys.DEFAULT_PROFILE] as? String
        if (cachedProfile == null || raw != profileRaw) {
            profileRaw = raw
            cachedProfile = IdentityProfileJson.decode(raw)?.takeIf { it.sdkInt <= actualSdkInt }
                ?: fallbackProfile
        }
        val profile = checkNotNull(cachedProfile)
        val config = ProtectionConfig.from(values)
        val previous = cachedSnapshot
        return (if (previous?.profile == profile) previous.copy(config = config) else Snapshot(config, profile))
            .also { cachedSnapshot = it }
    }
}
