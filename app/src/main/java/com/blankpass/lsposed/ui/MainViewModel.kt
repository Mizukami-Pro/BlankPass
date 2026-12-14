package com.blankpass.lsposed.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blankpass.lsposed.BlankPassApplication
import com.blankpass.lsposed.R
import com.blankpass.lsposed.config.PrefKeys
import com.blankpass.lsposed.config.ProtectionConfig
import com.blankpass.lsposed.data.ConfigSnapshot
import kotlinx.coroutines.Job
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
    val busyPackage: String? = null
)

data class UiMessage(
    val text: String,
    val isError: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BlankPassApplication
    private val repository = app.repository

    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            app.serviceFlow.collectLatest { service ->
                if (service == null) {
                    _state.update {
                        it.copy(loading = false, connected = false, snapshot = ConfigSnapshot(), busyPackage = null)
                    }
                } else {
                    refresh()
                }
            }
        }
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { repository.loadSnapshot() }
                .onSuccess { snapshot ->
                    _state.update {
                        it.copy(
                            loading = false,
                            connected = snapshot.connected,
                            snapshot = snapshot,
                            busyPackage = null
                        )
                    }
                }
                .onFailure { error ->
                    _state.update { it.copy(loading = false, busyPackage = null) }
                    emitMessage(error.message ?: app.getString(R.string.error_read_config), isError = true)
                }
        }
    }

    fun setEnabled(enabled: Boolean) {
        repository.writeEnabled(enabled)
        _state.update { it.copy(snapshot = it.snapshot.copy(config = it.snapshot.config.copy(enabled = enabled))) }
        emitMessage(app.getString(if (enabled) R.string.message_enabled else R.string.message_paused))
    }

    fun setToggle(key: String, enabled: Boolean) {
        repository.writeToggle(key, enabled)
        _state.update { current ->
            current.copy(
                snapshot = current.snapshot.copy(
                    config = applyToggle(current.snapshot.config, key, enabled)
                )
            )
        }
    }

    fun regenerateDefault() {
        if (_state.value.busyPackage != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyPackage = DEFAULT_BUSY) }
            val profile = repository.regenerateDefault()
            if (profile == null) {
                _state.update { it.copy(busyPackage = null) }
                emitMessage(app.getString(R.string.error_default_profile_write), isError = true)
            } else {
                emitMessage(app.getString(R.string.message_default_updated))
                refresh()
            }
        }
    }

    fun regenerateForPackage(packageName: String) {
        if (_state.value.busyPackage != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyPackage = packageName) }
            val profile = repository.regenerateForPackage(packageName)
            if (profile == null) {
                _state.update { it.copy(busyPackage = null) }
                emitMessage(app.getString(R.string.error_generate_app_identity), isError = true)
            } else {
                emitMessage(app.getString(R.string.message_app_identity_updated))
                refresh()
            }
        }
    }

    fun setScope(packageName: String, shouldProtect: Boolean) {
        if (_state.value.busyPackage != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyPackage = packageName) }
            val result = if (shouldProtect) repository.requestScope(packageName) else repository.removeScope(packageName)
            result.onSuccess {
                emitMessage(app.getString(if (shouldProtect) R.string.message_scope_added else R.string.message_scope_removed))
                refresh()
            }.onFailure { error ->
                _state.update { it.copy(busyPackage = null) }
                emitMessage(error.message ?: app.getString(R.string.error_scope_update), isError = true)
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