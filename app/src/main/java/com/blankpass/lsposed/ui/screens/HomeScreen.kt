package com.blankpass.lsposed.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.blankpass.lsposed.R
import com.blankpass.lsposed.identity.IdentityProfile
import com.blankpass.lsposed.ui.UiState
import com.blankpass.lsposed.ui.MainViewModel
import com.blankpass.lsposed.ui.components.MonogramAvatar
import com.blankpass.lsposed.ui.components.SectionHeader
import com.blankpass.lsposed.ui.components.StatusPill

@Composable
fun HomeScreen(
    state: UiState,
    onEnableChanged: (Boolean) -> Unit,
    onRegenerateDefault: () -> Unit,
    onOpenProfile: (IdentityProfile) -> Unit,
    onRefresh: () -> Unit,
    onOpenLsposed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = state.snapshot
    val profile = snapshot.defaultProfile
    val scopedCount = snapshot.apps.count { it.isScoped }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            HeroCard(
                connected = state.connected,
                enabled = snapshot.config.enabled,
                onEnableChanged = onEnableChanged
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    label = stringResource(R.string.home_metric_api),
                    value = snapshot.framework?.apiVersion?.toString() ?: "--",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = stringResource(R.string.home_metric_protected),
                    value = if (state.connected) scopedCount.toString() else "--",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!state.connected) {
            item {
                ConnectionCard(onRefresh = onRefresh, onOpenLsposed = onOpenLsposed)
            }
        }

        item {
            if (profile != null) {
                DefaultIdentityCard(
                    profile = profile,
                    busy = state.busyPackage == MainViewModel.DEFAULT_BUSY,
                    onOpenProfile = { onOpenProfile(profile) },
                    onRegenerate = onRegenerateDefault
                )
            } else {
                WaitingProfileCard()
            }
        }

        item {
            ProtectionSummaryCard(state = state)
        }

        item {
            HowItWorksCard()
        }
    }
}
@Composable
private fun HeroCard(
    connected: Boolean,
    enabled: Boolean,
    onEnableChanged: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val gradient = if (dark) {
        listOf(Color(0xFF004D3F), Color(0xFF1E4654), Color(0xFF32483F))
    } else {
        listOf(colors.primary, colors.tertiary, colors.secondary)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(gradient))
            .padding(22.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        modifier = Modifier.padding(12.dp).size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.app_name), color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.home_hero_subtitle),
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnableChanged,
                    enabled = connected,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.primary,
                        checkedTrackColor = Color.White,
                        uncheckedThumbColor = Color.White.copy(alpha = 0.9f),
                        uncheckedTrackColor = Color.Black.copy(alpha = 0.18f)
                    )
                )
            }
            Spacer(Modifier.height(30.dp))
            Text(
                text = if (enabled) stringResource(R.string.home_hero_enabled_title) else stringResource(R.string.home_hero_disabled_title),
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (enabled) stringResource(R.string.home_hero_enabled_desc) else stringResource(R.string.home_hero_disabled_desc),
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(20.dp))
            StatusPill(
                text = if (connected) stringResource(R.string.status_connected) else stringResource(R.string.status_waiting_lsposed),
                active = connected
            )
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ConnectionCard(onRefresh: () -> Unit, onOpenLsposed: () -> Unit) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.home_connection_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.home_connection_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.82f)
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onOpenLsposed) { Text(stringResource(R.string.action_open_lsposed)) }
                FilledTonalButton(onClick = onRefresh) { Text(stringResource(R.string.action_retry)) }
            }
        }
    }
}
@Composable
private fun DefaultIdentityCard(
    profile: IdentityProfile,
    busy: Boolean,
    onOpenProfile: () -> Unit,
    onRegenerate: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProfile),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.label_default_identity),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.home_default_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(text = stringResource(R.string.status_prepared), active = true)
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonogramAvatar(
                    label = profile.model.ifBlank { profile.manufacturer },
                    seed = profile.templateId,
                    size = 58
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        profile.deviceLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        profile.osLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(
                        stringResource(R.string.home_android_id_value, profile.androidId),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        profile.fingerprint,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onOpenProfile, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.action_view_full_identity))
                }
                OutlinedButton(onClick = onRegenerate, enabled = !busy, modifier = Modifier.weight(1f)) {
                    if (busy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_new_device))
                    }
                }
            }
        }
    }
}

@Composable
private fun WaitingProfileCard() {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(24.dp)) {
            Text(
                stringResource(R.string.home_waiting_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.home_waiting_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProtectionSummaryCard(state: UiState) {
    val config = state.snapshot.config
    val values = listOf(
        stringResource(R.string.label_android_id) to config.androidId,
        stringResource(R.string.label_installation_uuid) to config.installationUuid,
        stringResource(R.string.label_udid) to config.udid,
        stringResource(R.string.label_oaid) to config.oaid,
        stringResource(R.string.label_model) to config.deviceModel,
        stringResource(R.string.label_system_version) to config.systemVersion,
        stringResource(R.string.label_device_fingerprint) to config.deviceFingerprint
    )
    val protecting = state.connected && config.enabled
    val enabledCount = if (protecting) values.count { it.second } else 0

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        pluralStringResource(R.plurals.home_intercepted_count, values.size, enabledCount, values.size),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.home_toggle_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        stringResource(if (protecting) R.string.status_realtime else R.string.status_protection_paused),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                values.take(4).forEach { (name, active) ->
                    Surface(
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            name,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HowItWorksCard() {
    SectionHeader(
        title = stringResource(R.string.home_how_title),
        subtitle = stringResource(R.string.home_how_subtitle)
    )
    Spacer(Modifier.height(12.dp))
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ExplanationRow("01", stringResource(R.string.home_step_pick_title), stringResource(R.string.home_step_pick_desc))
            ExplanationRow("02", stringResource(R.string.home_step_generate_title), stringResource(R.string.home_step_generate_desc))
            ExplanationRow("03", stringResource(R.string.home_step_read_title), stringResource(R.string.home_step_read_desc))
        }
    }
}

@Composable
private fun ExplanationRow(number: String, title: String, description: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                number,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
