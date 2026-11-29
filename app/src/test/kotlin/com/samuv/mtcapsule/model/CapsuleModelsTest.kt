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
        CapsuleHub.clearTransientEvent()
        CapsuleHub.untuck()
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
        assertFalse(defaults.persistentChargingPill)
        assertEquals(CollapsedStyle.NONE, defaults.collapsedStyle)
        assertEquals(0f, defaults.offsetXDp)
        assertEquals(0f, defaults.offsetYDp)
        assertEquals(180f, defaults.miniWidthDp)
        assertEquals(30f, defaults.miniHeightDp)
        assertEquals(34f, defaults.cornerRadiusDp)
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

    @Test
    fun capsuleHub_tuckMiniPillCollapsesAndUntuckRestoresMini() {
        CapsuleHub.triggerDemoCard(CardKind.MEDIA)
        assertEquals(CapsuleDisplayState.MINI, CapsuleHub.displayState.value)

        CapsuleHub.tuckMiniPill()
        assertTrue(CapsuleHub.isTucked.value)
        assertEquals(CapsuleDisplayState.COLLAPSED, CapsuleHub.displayState.value)

        CapsuleHub.untuck()
        assertFalse(CapsuleHub.isTucked.value)
        assertEquals(CapsuleDisplayState.MINI, CapsuleHub.displayState.value)
    }

    @Test
    fun capsuleHub_emitChargingTransientCarriesProgressPercent() {
        CapsuleHub.emitEvent(
            kind = EventKind.CHARGING,
            title = "USB Charging",
            detail = "86%",
            accentArgb = 0xFF66BB6AL,
            durationMs = 2500L,
            progressPercent = 86,
        )
        assertEquals(86, CapsuleHub.transientEvent.value?.progressPercent)
        assertEquals(CapsuleDisplayState.MINI, CapsuleHub.displayState.value)
    }
}
