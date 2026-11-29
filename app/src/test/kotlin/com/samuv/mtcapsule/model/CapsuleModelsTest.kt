package com.samuv.mtcapsule.model

import com.samuv.mtcapsule.data.CapsuleHub
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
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
        Dispatchers.resetMain()
    }

    @Test
    fun defaultSettings_includeAllCoreDynamicCardsAndGestures() {
        val defaults = CapsuleSettings()
        assertTrue(CardKind.MEDIA in defaults.enabledDynamicCards)
        assertTrue(CardKind.NOTIFICATION in defaults.enabledDynamicCards)
        assertTrue(CardKind.CHARGING in defaults.enabledDynamicCards)
        assertEquals(GestureAction.OPEN_ACTIVE_CARD, defaults.gestureBindings[GestureType.TAP])
        assertEquals(GestureAction.MEDIA_PLAY_PAUSE, defaults.gestureBindings[GestureType.DOUBLE_TAP])
    }

    @Test
    fun capsuleHub_prioritizesCallAboveMediaAndCharging() {
        CapsuleHub.triggerDemoCard(CardKind.CHARGING)
        CapsuleHub.triggerDemoCard(CardKind.MEDIA)
        CapsuleHub.triggerDemoCard(CardKind.CALL)

        val ordered = CapsuleHub.orderedCards.value
        assertEquals(CardKind.CALL, ordered.first().kind)
        assertEquals(3, ordered.size)

        CapsuleHub.clearDemoCards()
        CapsuleHub.removeCard("charging")
        assertNull(CapsuleHub.activeCard.value)
    }
}
