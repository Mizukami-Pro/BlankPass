package com.blankpass.lsposed.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.blankpass.lsposed.R
import com.blankpass.lsposed.identity.IdentityProfile
import com.blankpass.lsposed.ui.screens.AppsScreen
import com.blankpass.lsposed.ui.screens.HomeScreen
import com.blankpass.lsposed.ui.screens.IdentityDetailSheet
import com.blankpass.lsposed.ui.screens.SettingsScreen
import com.blankpass.lsposed.ui.theme.BlankPassTheme
import com.blankpass.lsposed.ui.components.UpdatePrompt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BlankPassTheme {
                BlankPassRoot()
            }
        }
    }
}

private data class SelectedIdentity(
    val packageName: String?,
    val label: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BlankPassRoot(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val defaultIdentityLabel = stringResource(R.string.label_default_identity)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedIdentity by remember { mutableStateOf<SelectedIdentity?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onResume()
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message.text)
        }
    }

    val selectedProfile: IdentityProfile? = selectedIdentity?.let { selection ->
        if (selection.packageName == null) {
            state.snapshot.defaultProfile
        } else {
            state.snapshot.apps.firstOrNull { it.packageName == selection.packageName }?.profile
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(when {
                                !state.connected -> R.string.status_waiting_lsposed
                                state.snapshot.config.enabled -> R.string.status_realtime_protection
                                else -> R.string.status_protection_paused
                            }),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.action_refresh))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_home)) }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.AutoMirrored.Outlined.List, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_apps)) }
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_settings)) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Crossfade(targetState = tab, label = "tab") { currentTab ->
                when (currentTab) {
                    0 -> HomeScreen(
                        state = state,
                        onEnableChanged = viewModel::setEnabled,
                        onRegenerateDefault = viewModel::regenerateDefault,
                        onOpenProfile = { selectedIdentity = SelectedIdentity(null, defaultIdentityLabel) },
                        onRefresh = viewModel::refresh,
                        onOpenLsposed = { openLsposedManager(context) }
                    )
                    1 -> AppsScreen(
                        state = state,
                        onScopeChanged = viewModel::setScope,
                        onRefresh = viewModel::refresh,
                        onOpenProfile = { packageName, _ ->
                            val label = state.snapshot.apps.firstOrNull { it.packageName == packageName }?.label ?: packageName
                            selectedIdentity = SelectedIdentity(packageName, label)
                        }
                    )
                    else -> SettingsScreen(
                        state = state,
                        onToggle = viewModel::setToggle,
                        onRegenerateDefault = viewModel::regenerateDefault,
                        onOpenDefaultProfile = { selectedIdentity = SelectedIdentity(null, defaultIdentityLabel) },
                        onRefresh = viewModel::refresh,
                        onOpenLsposed = { openLsposedManager(context) },
                        onOpenUrl = { openUrl(context, it) },
                        onCheckUpdate = { viewModel.checkUpdates() },
                        onOpenRelease = { openReleasePage(context, it) }
                    )
                }
            }
        }
    }
    if (selectedIdentity != null && selectedProfile != null) {
        IdentityDetailSheet(
            title = selectedIdentity!!.label,
            profile = selectedProfile,
            busy = state.busyPackage == (selectedIdentity!!.packageName ?: MainViewModel.DEFAULT_BUSY),
            onDismiss = { selectedIdentity = null },
            onRegenerate = {
                val packageName = selectedIdentity?.packageName
                if (packageName == null) viewModel.regenerateDefault() else viewModel.regenerateForPackage(packageName)
            }
        )
    }
    val release = state.update.release
    if (state.update.showPrompt && release != null) {
        UpdatePrompt(release, viewModel::dismissUpdatePrompt, onOpen = {
            viewModel.dismissUpdatePrompt()
            openReleasePage(context, release.pageUrl)
        })
    }
}

internal fun openReleasePage(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
        // Resolve a neutral HTTPS page to prefer the user's default browser over GitHub app links.
        val browser = context.packageManager.resolveActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org")).addCategory(Intent.CATEGORY_BROWSABLE),
            android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
        )?.activityInfo
        if (browser != null && browser.packageName != "android" &&
            !browser.packageName.contains("intentresolver")) intent.setPackage(browser.packageName)
        if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.onFailure { Toast.makeText(context, R.string.error_open_link, Toast.LENGTH_SHORT).show() }
}

private fun openLsposedManager(context: Context) {
    val packages = listOf("org.lsposed.manager", "org.lsposed.manager.debug")
    for (packageName in packages) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            context.startActivity(intent)
            return
        }
    }
    val fallback = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        setClassName("org.lsposed.manager", "org.lsposed.manager.ui.activity.MainActivity")
    }
    runCatching { context.startActivity(fallback) }
        .onFailure { Toast.makeText(context, context.getString(R.string.error_lsposed_manager_not_found), Toast.LENGTH_SHORT).show() }
}
private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        Toast.makeText(context, context.getString(R.string.error_open_link), Toast.LENGTH_SHORT).show()
    }
}
