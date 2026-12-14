package com.blankpass.lsposed.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.blankpass.lsposed.R
import com.blankpass.lsposed.BuildConfig
import com.blankpass.lsposed.config.PrefKeys
import com.blankpass.lsposed.identity.IdentityProfile
import com.blankpass.lsposed.ui.MainViewModel
import com.blankpass.lsposed.ui.UiState
import com.blankpass.lsposed.ui.components.InfoRow
import com.blankpass.lsposed.ui.components.MonogramAvatar
import com.blankpass.lsposed.ui.components.SectionHeader
import com.blankpass.lsposed.ui.components.StatusPill
import com.blankpass.lsposed.ui.components.ToggleRow
import com.blankpass.lsposed.ui.components.UpdateCard

private data class ToggleSpec(
    val key: String,
    val title: String,
    val description: String
)

@Composable
fun SettingsScreen(
    state: UiState,
    onToggle: (String, Boolean) -> Unit,
    onRegenerateDefault: () -> Unit,
    onOpenDefaultProfile: (IdentityProfile) -> Unit,
    onRefresh: () -> Unit,
    onOpenLsposed: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onCheckUpdate: () -> Unit = {},
    onOpenRelease: (String) -> Unit = onOpenUrl,
    modifier: Modifier = Modifier
) {
    val snapshot = state.snapshot
    val config = snapshot.config
    val profile = snapshot.defaultProfile
    val toggleSpecs = listOf(
        ToggleSpec(PrefKeys.TOGGLE_ANDROID_ID, stringResource(R.string.settings_toggle_android_id_title), stringResource(R.string.settings_toggle_android_id_desc)),
        ToggleSpec(PrefKeys.TOGGLE_INSTALLATION_UUID, stringResource(R.string.settings_toggle_uuid_title), stringResource(R.string.settings_toggle_uuid_desc)),
        ToggleSpec(PrefKeys.TOGGLE_UDID, stringResource(R.string.settings_toggle_udid_title), stringResource(R.string.settings_toggle_udid_desc)),
        ToggleSpec(PrefKeys.TOGGLE_OAID, stringResource(R.string.settings_toggle_oaid_title), stringResource(R.string.settings_toggle_oaid_desc)),
        ToggleSpec(PrefKeys.TOGGLE_DEVICE_MODEL, stringResource(R.string.settings_toggle_model_title), stringResource(R.string.settings_toggle_model_desc)),
        ToggleSpec(PrefKeys.TOGGLE_SYSTEM_VERSION, stringResource(R.string.settings_toggle_version_title), stringResource(R.string.settings_toggle_version_desc)),
        ToggleSpec(PrefKeys.TOGGLE_DEVICE_FINGERPRINT, stringResource(R.string.settings_toggle_fingerprint_title), stringResource(R.string.settings_toggle_fingerprint_desc))
    )
    val values = mapOf(
        PrefKeys.TOGGLE_ANDROID_ID to config.androidId,
        PrefKeys.TOGGLE_INSTALLATION_UUID to config.installationUuid,
        PrefKeys.TOGGLE_UDID to config.udid,
        PrefKeys.TOGGLE_OAID to config.oaid,
        PrefKeys.TOGGLE_DEVICE_MODEL to config.deviceModel,
        PrefKeys.TOGGLE_SYSTEM_VERSION to config.systemVersion,
        PrefKeys.TOGGLE_DEVICE_FINGERPRINT to config.deviceFingerprint
    )

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeader(
                title = stringResource(R.string.settings_intercept_title),
                subtitle = stringResource(R.string.settings_intercept_subtitle)
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    toggleSpecs.forEachIndexed { index, spec ->
                        ToggleRow(
                            title = spec.title,
                            description = spec.description,
                            checked = values[spec.key] == true,
                            onCheckedChange = { onToggle(spec.key, it) },
                            enabled = snapshot.config.enabled && state.connected
                        )
                        if (index != toggleSpecs.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.settings_default_title),
                subtitle = stringResource(R.string.settings_default_subtitle)
            )
        }

        item {
            if (profile != null) {
                DefaultIdentitySettingCard(
                    profile = profile,
                    busy = state.busyPackage == MainViewModel.DEFAULT_BUSY,
                    onOpen = { onOpenDefaultProfile(profile) },
                    onRegenerate = onRegenerateDefault
                )
            } else {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Text(
                        stringResource(R.string.settings_no_profile),
                        modifier = Modifier.padding(20.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = stringResource(R.string.settings_framework_title),
                subtitle = stringResource(R.string.settings_framework_subtitle)
            )
        }

        item {
            FrameworkCard(state = state, onRefresh = onRefresh, onOpenLsposed = onOpenLsposed)
        }

        item {
            SectionHeader(
                title = stringResource(R.string.settings_compat_title),
                subtitle = stringResource(R.string.settings_compat_subtitle)
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.settings_compat_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        stringResource(R.string.settings_compat_card_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.86f)
                    )
                    Text(
                        stringResource(R.string.settings_compat_sdk_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.86f)
                    )
                }
            }
        }

        item { UpdateCard(state.update, onCheckUpdate, onOpenRelease) }
        item { AboutCard(onOpenUrl = onOpenUrl) }
    }
}

@Composable
private fun AboutCard(onOpenUrl: (String) -> Unit) {
    val appName = stringResource(R.string.app_name)
    val coolapkUrl = stringResource(R.string.settings_coolapk_url)
    val githubUrl = stringResource(R.string.settings_github_url)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                stringResource(R.string.settings_version_title, appName, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.settings_tech_line),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(
                    R.string.settings_author_line,
                    stringResource(R.string.settings_author_label),
                    stringResource(R.string.settings_author_name)
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.settings_links_title),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(R.string.settings_links_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = { onOpenUrl(coolapkUrl) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.settings_coolapk))
                }
                FilledTonalButton(
                    onClick = { onOpenUrl(githubUrl) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.settings_github))
                }
            }
        }
    }
}

@Composable
private fun DefaultIdentitySettingCard(
    profile: IdentityProfile,
    busy: Boolean,
    onOpen: () -> Unit,
    onRegenerate: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonogramAvatar(profile.model, profile.templateId, size = 52)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        profile.deviceLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        profile.osLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = stringResource(R.string.status_default), active = true)
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onOpen, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.action_view_identity))
                }
                FilledTonalButton(onClick = onRegenerate, enabled = !busy, modifier = Modifier.weight(1f)) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_regenerate))
                    }
                }
            }
        }
    }
}

@Composable
private fun FrameworkCard(state: UiState, onRefresh: () -> Unit, onOpenLsposed: () -> Unit) {
    val framework = state.snapshot.framework
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (state.connected) stringResource(R.string.status_connected) else stringResource(R.string.status_not_connected),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        framework?.let { "${it.name} ${it.version}" } ?: stringResource(R.string.settings_framework_waiting),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = if (state.connected) stringResource(R.string.status_online) else stringResource(R.string.status_offline), active = state.connected)
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            InfoRow(stringResource(R.string.label_api_version), framework?.apiVersion?.toString() ?: "--")
            InfoRow(stringResource(R.string.label_scope_count), framework?.scopeCount?.toString() ?: "--")
            InfoRow(stringResource(R.string.label_running_targets), framework?.runningTargetCount?.toString() ?: "--")
            InfoRow(stringResource(R.string.label_remote_prefs), if (state.connected) stringResource(R.string.status_available) else stringResource(R.string.status_not_connected))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onRefresh, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_refresh_status))
                }
                FilledTonalButton(onClick = onOpenLsposed, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_open_lsposed))
                }
            }
        }
    }
}
