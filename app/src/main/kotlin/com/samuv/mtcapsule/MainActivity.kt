package com.samuv.mtcapsule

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.ui.AppearanceScreen
import com.samuv.mtcapsule.ui.CardsScreen
import com.samuv.mtcapsule.ui.GesturesEventsScreen
import com.samuv.mtcapsule.ui.HomeScreen
import com.samuv.mtcapsule.ui.theme.MTCapsuleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CapsuleHub.init(this)
        enableEdgeToEdge()
        setContent {
            MTCapsuleRoot()
        }
    }

    override fun onResume() {
        super.onResume()
        CapsuleHub.refreshServiceStatus(this)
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
    val displayState by CapsuleHub.displayState.collectAsStateWithLifecycle()
    val activeCard by CapsuleHub.activeCard.collectAsStateWithLifecycle()
    val orderedCards by CapsuleHub.orderedCards.collectAsStateWithLifecycle()
    val transientEvent by CapsuleHub.transientEvent.collectAsStateWithLifecycle()
    val cutoutMetrics by CapsuleHub.cutoutMetrics.collectAsStateWithLifecycle()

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
                    displayState = displayState,
                    activeCard = activeCard,
                    orderedCards = orderedCards,
                    transientEvent = transientEvent,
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
