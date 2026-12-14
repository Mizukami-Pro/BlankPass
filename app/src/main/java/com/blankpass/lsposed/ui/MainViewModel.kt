package com.blankpass.lsposed.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blankpass.lsposed.BlankPassApplication
import com.blankpass.lsposed.R
import com.blankpass.lsposed.BuildConfig
import com.blankpass.lsposed.update.GitHubUpdateSource
import com.blankpass.lsposed.update.LocalUpdateStore
import com.blankpass.lsposed.update.ReleaseVersion
import com.blankpass.lsposed.update.UpdateChecker
import com.blankpass.lsposed.update.UpdateError
import com.blankpass.lsposed.update.UpdateUiState
import com.blankpass.lsposed.config.PrefKeys
import com.blankpass.lsposed.config.ProtectionConfig
import com.blankpass.lsposed.data.ConfigSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val loading: Boolean = true,
    val connected: Boolean = false,
    val snapshot: ConfigSnapshot = ConfigSnapshot(),
    val busyPackage: String? = null,
    val update: UpdateUiState = UpdateUiState()
)

data class UiMessage(
    val text: String,
    val isError: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BlankPassApplication
    private val repository = app.repository
    private val updateChecker = UpdateChecker(LocalUpdateStore(app),
        checkNotNull(ReleaseVersion.parse(BuildConfig.VERSION_NAME)), { GitHubUpdateSource.fetch() })

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private var refreshJob: Job? = null
    private var operationJob: Job? = null
    private var operationGeneration = 0L

    init {
        viewModelScope.launch {
            app.serviceFlow.collectLatest { service ->
                if (service == null) {
                    refreshJob?.cancel()
                    operationGeneration++
                    operationJob?.cancel()
                    _state.update {
                        it.copy(loading = false, connected = false, snapshot = ConfigSnapshot(), busyPackage = null)
                    }
                } else {
                    refreshSnapshot(reloadApps = true)
                }
            }
        }
    }

    fun refresh() {
        refreshSnapshot(reloadApps = true)
    }

    fun onResume() {
        // Initial binding already starts a load; do not launch a second package scan.
        if (!_state.value.loading) refreshSnapshot(reloadApps = true)
        checkUpdates(automatic = true)
    }

    fun checkUpdates(automatic: Boolean = false) {
        if (_state.value.update.checking) return
        _state.update { it.copy(update = it.update.copy(checking = true)) }
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { updateChecker.check(automatic) }
                ensureActive()
                _state.update {
                    it.copy(update = result.state.copy(showPrompt = !result.skipped &&
                        result.state.hasUpdate && result.state.error == null))
                }
                if (!automatic) {
                    result.state.error?.let { error -> emitMessage(app.getString(updateErrorMessage(error)), true) }
                    if (result.state.error == null && !result.state.hasUpdate) {
                        emitMessage(app.getString(R.string.update_no_new_version))
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.update { it.copy(update = it.update.copy(checking = false, error = UpdateError.NETWORK)) }
                if (!automatic) emitMessage(app.getString(R.string.update_error_network), true)
            }
        }
    }

    fun dismissUpdatePrompt() {
        _state.update { it.copy(update = it.update.copy(showPrompt = false)) }
    }

    private fun updateErrorMessage(error: UpdateError): Int = when (error) {
        UpdateError.NETWORK -> R.string.update_error_network
        UpdateError.RATE_LIMIT -> R.string.update_error_rate_limit
        UpdateError.RESPONSE -> R.string.update_error_response
    }

    private fun refreshSnapshot(reloadApps: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            try {
                val snapshot = repository.loadSnapshot(reloadApps)
                ensureActive()
                _state.update {
                    it.copy(loading = false, connected = snapshot.connected, snapshot = snapshot)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _state.update { it.copy(loading = false) }
                emitMessage(error.message ?: app.getString(R.string.error_read_config), isError = true)
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        writeConfig({ repository.writeEnabled(enabled) }) {
            _state.update { it.copy(snapshot = it.snapshot.copy(config = it.snapshot.config.copy(enabled = enabled))) }
            emitMessage(app.getString(if (enabled) R.string.message_enabled else R.string.message_paused))
        }
    }

    fun setToggle(key: String, enabled: Boolean) {
        writeConfig({ repository.writeToggle(key, enabled) }) {
            _state.update { current ->
                current.copy(
                    snapshot = current.snapshot.copy(
                        config = applyToggle(current.snapshot.config, key, enabled)
                    )
                )
            }
        }
    }

    fun regenerateDefault() {
        launchOperation(DEFAULT_BUSY, R.string.message_default_updated, R.string.error_default_profile_write) {
            repository.regenerateDefault().map { Unit }
        }
    }

    fun regenerateForPackage(packageName: String) {
        launchOperation(packageName, R.string.message_app_identity_updated, R.string.error_generate_app_identity) {
            repository.regenerateForPackage(packageName).map { Unit }
        }
    }

    fun setScope(packageName: String, shouldProtect: Boolean) {
        launchOperation(
            packageName,
            if (shouldProtect) R.string.message_scope_added else R.string.message_scope_removed,
            R.string.error_scope_update
        ) {
            if (shouldProtect) repository.requestScope(packageName) else repository.removeScope(packageName)
        }
    }

    private fun writeConfig(action: suspend () -> Result<Unit>, onSuccess: () -> Unit) {
        val service = app.serviceFlow.value
        if (service == null) {
            emitMessage(app.getString(R.string.error_lsposed_not_connected), isError = true)
            return
        }
        refreshJob?.cancel()
        _state.update { it.copy(loading = false) }
        viewModelScope.launch {
            val result = action()
            ensureActive()
            if (app.serviceFlow.value !== service) return@launch
            result.onSuccess { onSuccess() }.onFailure {
                emitMessage(it.message ?: app.getString(R.string.error_write_config), isError = true)
            }
        }
    }

    private fun launchOperation(key: String, successMessage: Int, failureMessage: Int, action: suspend () -> Result<Unit>) {
        if (_state.value.busyPackage != null) return
        val generation = ++operationGeneration
        _state.update { it.copy(busyPackage = key) }
        operationJob = viewModelScope.launch {
            try {
                action().onSuccess {
                    emitMessage(app.getString(successMessage))
                    refreshSnapshot()
                }.onFailure {
                    emitMessage(it.message ?: app.getString(failureMessage), isError = true)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                emitMessage(error.message ?: app.getString(failureMessage), isError = true)
            } finally {
                if (generation == operationGeneration) _state.update { it.copy(busyPackage = null) }
            }
        }
    }

    private fun applyToggle(config: ProtectionConfig, key: String, enabled: Boolean): ProtectionConfig = when (key) {
        PrefKeys.TOGGLE_ANDROID_ID -> config.copy(androidId = enabled)
        PrefKeys.TOGGLE_INSTALLATION_UUID -> config.copy(installationUuid = enabled)
        PrefKeys.TOGGLE_UDID -> config.copy(udid = enabled)
        PrefKeys.TOGGLE_OAID -> config.copy(oaid = enabled)
        PrefKeys.TOGGLE_DEVICE_MODEL -> config.copy(deviceModel = enabled)
        PrefKeys.TOGGLE_SYSTEM_VERSION -> config.copy(systemVersion = enabled)
        PrefKeys.TOGGLE_DEVICE_FINGERPRINT -> config.copy(deviceFingerprint = enabled)
        else -> config
    }

    private fun emitMessage(text: String, isError: Boolean = false) {
        _messages.tryEmit(UiMessage(text, isError))
    }

    companion object {
        const val DEFAULT_BUSY = "__default__"
    }
}
