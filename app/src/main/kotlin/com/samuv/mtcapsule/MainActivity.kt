package com.samuv.mtcapsule

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.ui.AppearanceScreen
import com.samuv.mtcapsule.ui.CardsScreen
import com.samuv.mtcapsule.ui.GesturesEventsScreen
import com.samuv.mtcapsule.ui.HomeScreen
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
    HOME("Home", Icons.Rounded.Home),
    CARDS("Cards", Icons.Rounded.Apps),
    GESTURES("Gestures", Icons.Rounded.TouchApp),
    STYLE("Cutout", Icons.Rounded.Palette),
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val selectedTab = RootTab.entries[selectedTabIndex]
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    MTCapsuleTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.useMonetColors,
    ) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                LargeTopAppBar(
                    title = { Text("Material Capsule") },
                    scrollBehavior = scrollBehavior,
                )
            },
            bottomBar = {
                NavigationBar {
                    RootTab.entries.forEachIndexed { idx, tab ->
                        NavigationBarItem(
                            selected = selectedTabIndex == idx,
                            onClick = { selectedTabIndex = idx },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            when (selectedTab) {
                RootTab.HOME -> HomeScreen(
                    innerPadding = innerPadding,
                    settings = settings,
                    status = status,
                    cutoutMetrics = cutoutMetrics,
                )
                RootTab.CARDS -> CardsScreen(
                    innerPadding = innerPadding,
                    settings = settings,
                )
                RootTab.GESTURES -> GesturesEventsScreen(
                    innerPadding = innerPadding,
                    settings = settings,
                )
                RootTab.STYLE -> AppearanceScreen(
                    innerPadding = innerPadding,
                    settings = settings,
                    cutoutMetrics = cutoutMetrics,
                )
            }
        }
    }
}
