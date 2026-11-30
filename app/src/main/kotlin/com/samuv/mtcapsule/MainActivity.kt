package com.samuv.mtcapsule

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.ui.CardsTabScreen
import com.samuv.mtcapsule.ui.IslandTabScreen
import com.samuv.mtcapsule.ui.SettingsPage
import com.samuv.mtcapsule.ui.SettingsTabScreen
import com.samuv.mtcapsule.ui.theme.LocalHigPalette
import com.samuv.mtcapsule.ui.theme.MTCapsuleTheme
import com.samuv.mtcapsule.util.DisplayRefreshHelper

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CapsuleHub.init(this)
        DisplayRefreshHelper.applyToActivityWindow(this, CapsuleHub.settings.value.highRefreshRate120Hz)
        enableEdgeToEdge()
        setContent {
            MTCapsuleRoot()
        }
    }

    override fun onResume() {
        super.onResume()
        CapsuleHub.refreshServiceStatus(this)
        DisplayRefreshHelper.applyToActivityWindow(this, CapsuleHub.settings.value.highRefreshRate120Hz)
    }
}

private enum class RootTab(val label: String, val icon: ImageVector) {
    ISLAND("Island", Icons.Rounded.RadioButtonChecked),
    CARDS("Cards", Icons.Rounded.GridView),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

@Composable
fun MTCapsuleRoot() {
    val settings by CapsuleHub.settings.collectAsStateWithLifecycle()
    val status by CapsuleHub.serviceStatus.collectAsStateWithLifecycle()
    val cutoutMetrics by CapsuleHub.cutoutMetrics.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(settings.highRefreshRate120Hz) {
        (context as? Activity)?.let { activity ->
            DisplayRefreshHelper.applyToActivityWindow(activity, settings.highRefreshRate120Hz)
        }
    }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var settingsSubPage by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    val selectedTab = RootTab.entries[selectedTabIndex]
    val setupIncomplete = !status.accessibilityEnabled || !status.notificationAccessEnabled

    MTCapsuleTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.useMonetColors,
    ) {
        val hig = LocalHigPalette.current
        Scaffold(
            containerColor = hig.bg,
            bottomBar = {
                NavigationBar(
                    containerColor = hig.card,
                    tonalElevation = 0.dp,
                ) {
                    RootTab.entries.forEachIndexed { idx, tab ->
                        val isSelected = selectedTabIndex == idx
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (tab != RootTab.SETTINGS) settingsSubPage = null
                                else if (isSelected) settingsSubPage = null
                                selectedTabIndex = idx
                            },
                            icon = {
                                if (tab == RootTab.ISLAND && setupIncomplete) {
                                    BadgedBox(badge = { Badge { Text("!") } }) {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = hig.blue,
                                selectedTextColor = hig.blue,
                                unselectedIconColor = hig.secondary,
                                unselectedTextColor = hig.secondary,
                                indicatorColor = hig.blue.copy(alpha = 0.12f),
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            when (selectedTab) {
                RootTab.ISLAND -> IslandTabScreen(
                    innerPadding = innerPadding,
                    settings = settings,
                    status = status,
                    cutoutMetrics = cutoutMetrics,
                    onOpenPermissions = {
                        selectedTabIndex = RootTab.SETTINGS.ordinal
                        settingsSubPage = SettingsPage.PERMISSIONS_KEEP_ALIVE
                    },
                    onOpenLookFit = {
                        selectedTabIndex = RootTab.SETTINGS.ordinal
                        settingsSubPage = SettingsPage.LOOK_AND_FIT
                    },
                )
                RootTab.CARDS -> CardsTabScreen(
                    innerPadding = innerPadding,
                    settings = settings,
                )
                RootTab.SETTINGS -> SettingsTabScreen(
                    innerPadding = innerPadding,
                    settings = settings,
                    status = status,
                    cutoutMetrics = cutoutMetrics,
                    activeSubPage = settingsSubPage,
                    onNavigate = { settingsSubPage = it },
                )
            }
        }
    }
}
