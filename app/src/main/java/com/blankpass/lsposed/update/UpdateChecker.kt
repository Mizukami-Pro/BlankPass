package com.blankpass.lsposed.update

import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ReleaseInfo(val tag: String, val pageUrl: String, val notes: String)
enum class UpdateError { NETWORK, RATE_LIMIT, RESPONSE }
class UpdateException(val reason: UpdateError) : Exception()

data class UpdateUiState(
    val checking: Boolean = false,
    val release: ReleaseInfo? = null,
    val hasUpdate: Boolean = false,
    val error: UpdateError? = null,
    val checkedDay: String? = null,
    val showPrompt: Boolean = false
)

interface UpdateStore {
    var quietDay: String?
    var lastDay: String?
    var cachedRelease: ReleaseInfo?
    var lastError: UpdateError?
}

data class UpdateResult(val state: UpdateUiState, val skipped: Boolean = false)

/** Date gating is independent of transport, so manual retries always bypass it. */
class UpdateChecker(
    private val store: UpdateStore,
    private val current: ReleaseVersion,
    private val fetch: suspend () -> ReleaseInfo,
    private val today: () -> LocalDate = { LocalDate.now() }
) {
    private val lock = Mutex()
    private var automaticSessionDay: String? = null

    suspend fun check(automatic: Boolean): UpdateResult = lock.withLock {
        val day = today().toString()
        val cached = store.cachedRelease
        fun newer(release: ReleaseInfo?): Boolean =
            release?.let { ReleaseVersion.parse(it.tag)?.let { version -> version > current } } == true

        if (automatic && (store.quietDay == day || automaticSessionDay == day)) {
            return@withLock UpdateResult(
                UpdateUiState(release = cached, hasUpdate = newer(cached),
                    error = store.lastError, checkedDay = store.lastDay), skipped = true
            )
        }
        if (automatic) automaticSessionDay = day
        // Save before the request: process death or a timeout must not cause startup loops.
        store.quietDay = day
        store.lastDay = day
        try {
            val release = fetch()
            if (ReleaseVersion.parse(release.tag) == null) throw UpdateException(UpdateError.RESPONSE)
            val hasUpdate = newer(release)
            store.cachedRelease = release
            store.lastError = null
            if (hasUpdate) store.quietDay = null
            UpdateResult(UpdateUiState(release = release, hasUpdate = hasUpdate, checkedDay = day))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            val reason = (error as? UpdateException)?.reason ?: UpdateError.NETWORK
            store.lastError = reason
            UpdateResult(UpdateUiState(release = cached, hasUpdate = newer(cached),
                error = reason, checkedDay = day))
        }
    }
}
