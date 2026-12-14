package com.blankpass.lsposed.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.blankpass.lsposed.R
import com.blankpass.lsposed.identity.IdentityProfile
import com.blankpass.lsposed.ui.components.InfoRow
import com.blankpass.lsposed.ui.components.MonogramAvatar
import com.blankpass.lsposed.ui.components.StatusPill

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IdentityDetailSheet(
    title: String,
    profile: IdentityProfile,
    busy: Boolean,
    onDismiss: () -> Unit,
    onRegenerate: () -> Unit
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonogramAvatar(profile.model, profile.templateId, size = 56)
                Spacer(Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${profile.deviceLabel} · ${profile.osLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_close))
                }
            }
            Spacer(Modifier.height(14.dp))
            StatusPill(text = stringResource(R.string.identity_target_badge), active = true)
            Spacer(Modifier.height(18.dp))

            SelectionContainer {
                Column {
                    DetailGroup(stringResource(R.string.identity_group_device))
                    InfoRow(stringResource(R.string.label_manufacturer), profile.manufacturer)
                    InfoRow(stringResource(R.string.label_brand), profile.brand)
                    InfoRow(stringResource(R.string.label_model), profile.model, emphasize = true)
                    InfoRow(stringResource(R.string.label_device), profile.device, monospace = true)
                    InfoRow(stringResource(R.string.label_product), profile.product, monospace = true)
                    InfoRow(stringResource(R.string.label_board), profile.board, monospace = true)
                    InfoRow(stringResource(R.string.label_hardware), profile.hardware, monospace = true)

                    DetailGroup(stringResource(R.string.identity_group_identifiers))
                    InfoRow(stringResource(R.string.label_android_id), profile.androidId, monospace = true)
                    InfoRow(stringResource(R.string.label_installation_uuid), profile.installationUuid, monospace = true)
                    InfoRow(stringResource(R.string.label_udid), profile.udid, monospace = true)
                    InfoRow(stringResource(R.string.label_meid), profile.meid, monospace = true)
                    InfoRow(stringResource(R.string.label_serial), profile.serial, monospace = true)
                    InfoRow(stringResource(R.string.label_oaid), profile.oaid, monospace = true)
                    InfoRow("VAID", profile.vaid, monospace = true)
                    InfoRow("AAID", profile.aaid, monospace = true)
                    InfoRow(stringResource(R.string.label_advertising_id), profile.advertisingId, monospace = true)

                    DetailGroup(stringResource(R.string.identity_group_system))
                    InfoRow(stringResource(R.string.label_system_version), profile.osRelease, emphasize = true)
                    InfoRow(stringResource(R.string.label_sdk), profile.sdkInt.toString(), monospace = true)
                    InfoRow(stringResource(R.string.label_security_patch), profile.securityPatch, monospace = true)
                    InfoRow(stringResource(R.string.label_build_id), profile.buildId, monospace = true)
                    InfoRow(stringResource(R.string.label_incremental), profile.incremental, monospace = true)
                    InfoRow(stringResource(R.string.label_display_id), profile.displayId, monospace = true)
                    InfoRow(stringResource(R.string.label_bootloader), profile.bootloader, monospace = true)
                    InfoRow(stringResource(R.string.label_radio), profile.radio, monospace = true)

                    DetailGroup(stringResource(R.string.identity_group_fingerprint))
                    InfoRow(stringResource(R.string.label_fingerprint), profile.fingerprint, monospace = true)
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.identity_copy_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            FilledTonalButton(
                onClick = onRegenerate,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.identity_regenerate))
                }
            }
        }
    }
}

@Composable
private fun DetailGroup(title: String) {
    Spacer(Modifier.height(12.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Spacer(Modifier.height(12.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}
