package com.blankpass.lsposed.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.blankpass.lsposed.BuildConfig
import com.blankpass.lsposed.R
import com.blankpass.lsposed.update.UpdateError
import com.blankpass.lsposed.update.UpdateUiState
import com.blankpass.lsposed.update.ReleaseInfo

@Composable
fun UpdatePrompt(release: ReleaseInfo, onDismiss: () -> Unit, onOpen: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_available, release.tag)) },
        text = {
            Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                Text(release.notes.take(1_200).ifBlank { stringResource(R.string.update_release_hint) })
            }
        },
        confirmButton = { TextButton(onClick = onOpen) { Text(stringResource(R.string.update_open_release)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_later)) } }
    )
}

@Composable
fun UpdateCard(state: UpdateUiState, onCheck: () -> Unit, onOpenRelease: (String) -> Unit) {
    Card(shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.update_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.update_current_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium)
            val release = state.release
            val status = when {
                state.checking -> stringResource(R.string.update_checking)
                state.error != null -> stringResource(when (state.error) {
                    UpdateError.NETWORK -> R.string.update_error_network
                    UpdateError.RATE_LIMIT -> R.string.update_error_rate_limit
                    UpdateError.RESPONSE -> R.string.update_error_response
                })
                release != null && state.hasUpdate -> stringResource(R.string.update_available, release.tag)
                release != null -> stringResource(R.string.update_current_latest, release.tag)
                else -> stringResource(R.string.update_not_checked)
            }
            Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.update_auto_hint), color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall)
            state.checkedDay?.let { Text(stringResource(R.string.update_last_checked, it),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onCheck, enabled = !state.checking, modifier = Modifier.weight(1f)) {
                    if (state.checking) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.update_check_now))
                }
                if (release != null) {
                    OutlinedButton(onClick = { onOpenRelease(release.pageUrl) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.update_open_release))
                    }
                }
            }
        }
    }
}
