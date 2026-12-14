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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.blankpass.lsposed.R
import com.blankpass.lsposed.data.AppEntry
import com.blankpass.lsposed.identity.IdentityProfile
import com.blankpass.lsposed.ui.UiState
import com.blankpass.lsposed.ui.components.EmptyState
import com.blankpass.lsposed.ui.components.MonogramAvatar
import com.blankpass.lsposed.ui.components.StatusPill

@Composable
fun AppsScreen(
    state: UiState,
    onScopeChanged: (String, Boolean) -> Unit,
    onRefresh: () -> Unit,
    onOpenProfile: (String, IdentityProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    val apps = state.snapshot.apps
    val filtered = remember(apps, query) {
        apps.filter { app ->
            query.isBlank() || app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
        }
    }
    val scopedCount = remember(apps) { apps.count { it.isScoped } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.apps_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            pluralStringResource(R.plurals.apps_protected_count, scopedCount, scopedCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = onRefresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_refresh))
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    placeholder = { Text(stringResource(R.string.apps_search_hint)) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = if (query.isNotBlank()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.apps_clear_search))
                            }
                        }
                    } else {
                        null
                    }
                )
            }
        }

        if (!state.connected) {
            item {
                EmptyState(
                    title = stringResource(R.string.apps_waiting_title),
                    description = stringResource(R.string.apps_waiting_desc)
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                EmptyState(
                    title = stringResource(R.string.apps_no_match_title),
                    description = if (query.isBlank()) stringResource(R.string.apps_no_launchable_desc) else stringResource(R.string.apps_try_other_desc)
                )
            }
        } else {
            items(filtered, key = { it.packageName }) { app ->
                AppRow(
                    app = app,
                    busy = state.busyPackage == app.packageName,
                    onScopeChanged = onScopeChanged,
                    onOpenProfile = onOpenProfile
                )
            }
        }
    }
}
@Composable
private fun AppRow(
    app: AppEntry,
    busy: Boolean,
    onScopeChanged: (String, Boolean) -> Unit,
    onOpenProfile: (String, IdentityProfile) -> Unit
) {
    val clickable = app.isScoped && app.profile != null && !busy
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = clickable) {
                app.profile?.let { onOpenProfile(app.packageName, it) }
            },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (app.isScoped) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonogramAvatar(label = app.label, seed = app.packageName)
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.label,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (app.isScoped) {
                        Spacer(Modifier.width(8.dp))
                        StatusPill(text = stringResource(R.string.status_protected), active = true)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (app.isScoped && app.profile != null) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "${app.profile.deviceLabel} · ${app.profile.osLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            } else {
                Column(horizontalAlignment = Alignment.End) {
                    Switch(
                        checked = app.isScoped,
                        onCheckedChange = { onScopeChanged(app.packageName, it) },
                        enabled = !busy
                    )
                    if (app.isScoped) {
                        Text(
                            text = stringResource(R.string.apps_tap_view),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
