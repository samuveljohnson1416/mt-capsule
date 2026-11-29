package com.samuv.mtcapsule.model

import com.samuv.mtcapsule.data.CapsuleHub
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CapsuleModelsTest {

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        CapsuleHub.clearDemoCards()
        CapsuleHub.removeCard("charging")
        CapsuleHub.setLandscape(false)
        CapsuleHub.setForegroundPackage(null)
        CapsuleHub.setScreenOn(true)
        CapsuleHub.updateSettings { CapsuleSettings() }
        Dispatchers.resetMain()
    }

    @Test
    fun defaultSettings_includeAllCoreDynamicCardsAndGestures() {
        val defaults = CapsuleSettings()
        assertTrue(CardKind.MEDIA in defaults.enabledDynamicCards)
        assertTrue(CardKind.NAVIGATION in defaults.enabledDynamicCards)
        assertTrue(CardKind.NOTIFICATION in defaults.enabledDynamicCards)
        assertTrue(CardKind.CHARGING in defaults.enabledDynamicCards)
        assertTrue(defaults.highRefreshRate120Hz)
        assertEquals(GestureAction.OPEN_ACTIVE_CARD, defaults.gestureBindings[GestureType.TAP])
        assertEquals(GestureAction.MEDIA_PLAY_PAUSE, defaults.gestureBindings[GestureType.DOUBLE_TAP])
        assertEquals(GestureAction.OPEN_NOTIFICATIONS, defaults.gestureBindings[GestureType.SWIPE_DOWN])
    }

    @Test
    fun capsuleHub_prioritizesCallAboveNavigationAndMedia() {
        CapsuleHub.triggerDemoCard(CardKind.CHARGING)
        CapsuleHub.triggerDemoCard(CardKind.MEDIA)
        CapsuleHub.triggerDemoCard(CardKind.NAVIGATION)
        CapsuleHub.triggerDemoCard(CardKind.CALL)

        val ordered = CapsuleHub.orderedCards.value
        assertEquals(CardKind.CALL, ordered.first().kind)
        assertEquals(CardKind.NAVIGATION, ordered[1].kind)
        assertEquals(4, ordered.size)

        CapsuleHub.clearDemoCards()
        CapsuleHub.removeCard("charging")
        assertNull(CapsuleHub.activeCard.value)
    }

    @Test
    fun capsuleHub_hidesInLandscapeAndBlockedApps() {
        CapsuleHub.triggerDemoCard(CardKind.MEDIA)
        assertEquals(CapsuleDisplayState.MINI, CapsuleHub.displayState.value)

        CapsuleHub.setLandscape(true)
        assertTrue(CapsuleHub.isOverlayHidden.value)
        assertEquals(CapsuleDisplayState.COLLAPSED, CapsuleHub.displayState.value)

        CapsuleHub.setLandscape(false)
        assertFalse(CapsuleHub.isOverlayHidden.value)

        CapsuleHub.updateSettings { it.copy(hiddenAppPackages = setOf("com.example.game")) }
        CapsuleHub.setForegroundPackage("com.example.game")
        assertTrue(CapsuleHub.isOverlayHidden.value)
    }

    @Test
    fun capsuleHub_filtersMutedNotificationPackages() {
        CapsuleHub.updateSettings { it.copy(mutedNotificationPackages = setOf("com.spam.app")) }
        CapsuleHub.upsertCard(
            DynamicCard.NotificationCard(
                id = "muted_test",
                packageName = "com.spam.app",
                appName = "Spam",
                title = "Promo",
                text = "Ignored",
                timestampMs = 1L,
            ),
        )
        assertTrue(CapsuleHub.orderedCards.value.none { it.id == "muted_test" })
    }
}
