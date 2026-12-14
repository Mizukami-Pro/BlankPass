package com.blankpass.lsposed.ui

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.blankpass.lsposed.R
import com.blankpass.lsposed.identity.IdentityProfile
import com.blankpass.lsposed.ui.screens.AppsScreen
import com.blankpass.lsposed.ui.screens.HomeScreen
import com.blankpass.lsposed.ui.screens.IdentityDetailSheet
import com.blankpass.lsposed.ui.screens.SettingsScreen
import com.blankpass.lsposed.ui.theme.BlankPassTheme
import com.blankpass.lsposed.ui.components.UpdatePrompt
import com.blankpass.lsposed.update.UpdateUiState
import com.blankpass.lsposed.update.ReleaseInfo
import java.util.Locale

/**
 * Debug-only entry point used to capture documentation screenshots with deterministic data.
 */
class DemoMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val tag = intent.getStringExtra("locale") ?: "zh-CN"
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        LocaleList.setDefault(LocaleList(locale))
        val configuration = Configuration(resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
            uiMode = if (intent.getBooleanExtra("dark", false)) {
                (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            } else {
                (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
            }
        }
        val localizedContext = createConfigurationContext(configuration)
        val screen = intent.getStringExtra("screen") ?: "home"
        setContent {
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides configuration,
                LocalResources provides localizedContext.resources
            ) {
                BlankPassTheme {
                    DemoRoot(screen = screen)
                }
            }
        }
    }
}

private data class DemoSelection(val packageName: String?, val label: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DemoRoot(screen: String) {
    val locale = LocalConfiguration.current.locales[0]
    val state = remember(locale, screen) {
        val original = DemoData.state(locale)
        if (screen == "updates" || screen == "update-prompt") original.copy(update = UpdateUiState(
            release = ReleaseInfo("v1.0.3", "https://github.com/Mizukami-Pro/BlankPass/releases/",
                if (locale.language == "zh") "更新提示演示数据，用于验证界面。\n这不代表 GitHub 已发布该版本。"
                else "Synthetic update preview for UI verification.\nThis is not a published GitHub release."),
            hasUpdate = true
        )) else original
    }
    val context = LocalContext.current
    var showUpdate by remember { mutableStateOf(screen == "update-prompt") }
    val defaultLabel = stringResource(R.string.label_default_identity)
    var tab by remember {
        mutableIntStateOf(
            when (screen) {
                "apps" -> 1
                "settings", "settings-bottom", "updates", "update-prompt" -> 2
                else -> 0
            }
        )
    }
    var selectedIdentity by remember {
        mutableStateOf<DemoSelection?>(
            if (screen == "identity" || screen == "identity-bottom") DemoSelection(null, defaultLabel) else null
        )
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
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.status_realtime_protection),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {}) {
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
            when (tab) {
                0 -> HomeScreen(
                    state = state,
                    onEnableChanged = {},
                    onRegenerateDefault = {},
                    onOpenProfile = { selectedIdentity = DemoSelection(null, defaultLabel) },
                    onRefresh = {},
                    onOpenLsposed = {}
                )
                1 -> AppsScreen(
                    state = state,
                    onScopeChanged = { _, _ -> },
                    onRefresh = {},
                    onOpenProfile = { packageName, _ ->
                        val label = state.snapshot.apps.firstOrNull { it.packageName == packageName }?.label ?: packageName
                        selectedIdentity = DemoSelection(packageName, label)
                    }
                )
                else -> SettingsScreen(
                    state = state,
                    onToggle = { _, _ -> },
                    onRegenerateDefault = {},
                    onOpenDefaultProfile = { selectedIdentity = DemoSelection(null, defaultLabel) },
                    onRefresh = {},
                    onOpenLsposed = {},
                    onOpenUrl = {},
                    onOpenRelease = { openReleasePage(context, it) }
                )
            }
        }
    }

    if (selectedIdentity != null && selectedProfile != null) {
        IdentityDetailSheet(
            title = selectedIdentity!!.label,
            profile = selectedProfile,
            busy = false,
            onDismiss = { selectedIdentity = null },
            onRegenerate = {}
        )
    }
    if (showUpdate) state.update.release?.let { release ->
        UpdatePrompt(release, onDismiss = { showUpdate = false }, onOpen = {
            showUpdate = false
            openReleasePage(context, release.pageUrl)
        })
    }
}
