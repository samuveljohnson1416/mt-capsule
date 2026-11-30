package com.samuv.mtcapsule.overlay

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.CapsuleDisplayState
import com.samuv.mtcapsule.model.CapsuleMode
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CardActionButton
import com.samuv.mtcapsule.model.CardActionStyle
import com.samuv.mtcapsule.model.CollapsedStyle
import com.samuv.mtcapsule.model.CutoutMetrics
import com.samuv.mtcapsule.model.DynamicCard
import com.samuv.mtcapsule.model.EventKind
import com.samuv.mtcapsule.model.GestureType
import com.samuv.mtcapsule.model.IslandTheme
import com.samuv.mtcapsule.model.TransientEvent
import com.samuv.mtcapsule.util.AppIconCache
import kotlinx.coroutines.delay
import kotlin.math.abs

object CapsuleOverlayDimensions {
    fun compactWidthFor(
        settings: CapsuleSettings,
        card: DynamicCard?,
        transientEvent: TransientEvent?,
    ): Float {
        if (transientEvent != null) {
            return if (transientEvent.progressPercent != null) {
                settings.miniWidthDp.coerceIn(146f, 178f)
            } else {
                (settings.miniWidthDp + 28f).coerceIn(176f, 224f)
            }
        }
        return when (card) {
            is DynamicCard.NotificationCard,
            is DynamicCard.NavigationCard,
            is DynamicCard.ProgressCard,
            -> (settings.miniWidthDp + 36f).coerceIn(184f, 226f)
            else -> settings.miniWidthDp.coerceIn(136f, 172f)
        }
    }

    fun expandedHeightFor(card: DynamicCard?, reserveCameraTopGap: Boolean): Float {
        val bodyDp = when (card) {
            is DynamicCard.MediaCard -> 182f
            is DynamicCard.NotificationCard -> when {
                card.inlineReply != null -> 200f
                card.actions.isNotEmpty() -> 170f
                else -> 162f
            }
            is DynamicCard.SlidersCard -> 174f
            is DynamicCard.NavigationCard -> 148f
            is DynamicCard.ProgressCard -> 136f
            is DynamicCard.CallCard -> 136f
            is DynamicCard.TimerCard -> 132f
            is DynamicCard.ChargingCard -> 118f
            is DynamicCard.FlashlightCard -> 114f
            is DynamicCard.ShortcutsCard -> 140f
            is DynamicCard.StackCard -> (54f + card.cards.take(4).size * 50f).coerceIn(130f, 254f)
            null -> 124f
        }
        return bodyDp + if (reserveCameraTopGap) 26f else 0f
    }
}

private data class IslandPaletteColors(
    val bg: Color,
    val fg: Color,
    val fgSecondary: Color,
    val surface: Color,
    val stroke: Color,
    val isLight: Boolean,
)

private fun IslandTheme.toPaletteColors(
    collapsed: Boolean,
    collapsedAlpha: Float,
    calibrating: Boolean,
): IslandPaletteColors {
    if (calibrating && collapsed) {
        return IslandPaletteColors(
            bg = Color(0xFFFF3B30).copy(alpha = 0.88f),
            fg = Color.White,
            fgSecondary = Color.White.copy(alpha = 0.85f),
            surface = Color.White.copy(alpha = 0.25f),
            stroke = Color(0xFFFF8A80),
            isLight = false,
        )
    }
    return IslandPaletteColors(
        bg = Color(bgArgb).copy(alpha = if (collapsed) collapsedAlpha else bgAlpha),
        fg = Color(fgArgb),
        fgSecondary = Color(secondaryArgb),
        surface = Color(surfaceArgb),
        stroke = Color(strokeArgb),
        isLight = isLight,
    )
}

@Composable
fun DynamicCapsuleOverlay(
    settings: CapsuleSettings,
    displayState: CapsuleDisplayState,
    activeCard: DynamicCard?,
    orderedCards: List<DynamicCard>,
    transientEvent: TransientEvent?,
    cutoutMetrics: CutoutMetrics,
    animationsActive: Boolean = true,
    maskSensitiveContent: Boolean = false,
    isTucked: Boolean = false,
    isOverlayWindow: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (!settings.capsuleEnabled) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val cutoutWidthDp = remember(cutoutMetrics, settings.holeSizeDeltaDp, density) {
        with(density) {
            val rawW = cutoutMetrics.widthPx
            val rawH = cutoutMetrics.heightPx
            // OEM punch-hole cutouts (top==0, w>=h) include bezel side margins; physical aperture is ~78% of minor dim.
            val physicalHolePx = if (cutoutMetrics.topPx == 0 && rawW >= rawH && rawH > 0) {
                (minOf(rawW, rawH) * 0.78f).toInt()
            } else {
                rawW
            }
            (physicalHolePx.toDp() + 5.dp + settings.holeSizeDeltaDp.dp).coerceIn(24.dp, 46.dp)
        }
    }
    val hasVisibleTucked = isTucked && activeCard != null && displayState == CapsuleDisplayState.COLLAPSED
    val effectiveCollapsedStyle = when {
        settings.calibrateCutout -> CollapsedStyle.CAMERA_RING
        hasVisibleTucked && settings.collapsedStyle == CollapsedStyle.NONE -> CollapsedStyle.CAMERA_RING
        else -> settings.collapsedStyle
    }

    val stiffness = Spring.StiffnessMediumLow * settings.animationSpeed.coerceIn(0.6f, 1.8f)
    val damping = if (settings.reducedMotionMode) 1.0f else settings.bounceIntensity.dampingRatio
    val reserveCameraTopGap = isOverlayWindow && settings.capsuleMode == CapsuleMode.PART_OF_CAMERA

    val targetWidthDp: Dp
    val targetHeightDp: Dp
    val targetRadiusDp: Dp

    when (displayState) {
        CapsuleDisplayState.COLLAPSED -> {
            when (effectiveCollapsedStyle) {
                CollapsedStyle.NONE -> {
                    targetWidthDp = cutoutWidthDp.coerceIn(22.dp, 28.dp)
                    targetHeightDp = 22.dp
                    targetRadiusDp = 11.dp
                }
                CollapsedStyle.DOT -> {
                    targetWidthDp = 10.dp
                    targetHeightDp = 10.dp
                    targetRadiusDp = 10.dp
                }
                CollapsedStyle.CAMERA_RING -> {
                    val ringHeight = (settings.miniHeightDp - 4f + settings.holeSizeDeltaDp)
                        .coerceIn(20f, 38f).dp
                    targetWidthDp = (cutoutWidthDp + 4.dp).coerceAtLeast(24.dp)
                    targetHeightDp = ringHeight
                    targetRadiusDp = ringHeight / 2f
                }
            }
        }
        CapsuleDisplayState.MINI -> {
            targetWidthDp = CapsuleOverlayDimensions.compactWidthFor(settings, activeCard, transientEvent).dp
            targetHeightDp = settings.miniHeightDp.dp
            targetRadiusDp = (settings.miniHeightDp / 2f).dp
        }
        CapsuleDisplayState.EXPANDED -> {
            targetWidthDp = settings.expandedWidthDp.dp
            targetHeightDp = CapsuleOverlayDimensions
                .expandedHeightFor(activeCard, reserveCameraTopGap)
                .dp
            targetRadiusDp = settings.cornerRadiusDp.dp
        }
    }

    val targetWidthPx = remember(targetWidthDp, density) { with(density) { targetWidthDp.roundToPx() } }
    val targetHeightPx = remember(targetHeightDp, density) { with(density) { targetHeightDp.roundToPx() } }
    val targetRadiusPx = remember(targetRadiusDp, density) { with(density) { targetRadiusDp.toPx() } }

    val springSpecInt = spring<Int>(dampingRatio = damping, stiffness = stiffness)
    val springSpecFloat = spring<Float>(dampingRatio = damping, stiffness = stiffness)

    val animatedWidthPxState = animateIntAsState(
        targetValue = targetWidthPx,
        animationSpec = springSpecInt,
        label = "capsuleWidthPx",
    )
    val animatedHeightPxState = animateIntAsState(
        targetValue = targetHeightPx,
        animationSpec = springSpecInt,
        label = "capsuleHeightPx",
    )
    val animatedRadiusPxState = animateFloatAsState(
        targetValue = targetRadiusPx,
        animationSpec = springSpecFloat,
        label = "capsuleRadiusPx",
    )
    val isInvisibleIdle = displayState == CapsuleDisplayState.COLLAPSED && effectiveCollapsedStyle == CollapsedStyle.NONE
    val capsuleAlphaState = animateFloatAsState(
        targetValue = if (isInvisibleIdle) 0f else 1f,
        animationSpec = tween(durationMillis = if (isInvisibleIdle) 210 else 80),
        label = "capsuleIdleAlpha",
    )
    val dynamicCapsuleShape = remember(animatedRadiusPxState) {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Outline {
                val r = animatedRadiusPxState.value.coerceAtMost(minOf(size.width, size.height) / 2f)
                return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r, r)))
            }
        }
    }

    if (isInvisibleIdle && capsuleAlphaState.value <= 0.01f && !isOverlayWindow) {
        // Show crisp camera lens silhouette in static app preview when idle
        Box(
            modifier = modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black),
        )
        return
    }
    if (isInvisibleIdle && capsuleAlphaState.value <= 0.01f) {
        Box(modifier = Modifier.size(1.dp))
        return
    }

    val defaultAccent = if (settings.islandTheme.isLight) Color(0xFF007AFF) else Color(0xFF0A84FF)
    val accentColor = resolveAccentColor(activeCard, transientEvent, defaultAccent)
    val palette = settings.islandTheme.toPaletteColors(
        collapsed = displayState == CapsuleDisplayState.COLLAPSED,
        collapsedAlpha = settings.collapsedAlpha,
        calibrating = settings.calibrateCutout,
    )
    val concentricRadius = (settings.cornerRadiusDp.dp - 16.dp).coerceIn(12.dp, 22.dp)

    // Keep infinite sweep animation state read strictly inside Draw phase (zero recompositions)
    val neonPhaseState = rememberNeonPhaseState(
        enabled = animationsActive && settings.neonBorderEnabled && displayState != CapsuleDisplayState.COLLAPSED,
    )

    val sideBubbleCard = remember(orderedCards, activeCard, settings.showSideBubbles, displayState) {
        if (settings.showSideBubbles && displayState == CapsuleDisplayState.MINI && orderedCards.size > 1) {
            orderedCards.firstOrNull { it.id != activeCard?.id }
        } else {
            null
        }
    }
    val hiddenStackCount = (orderedCards.size - 2).coerceAtLeast(0)
    val bubbleScaleState = animateFloatAsState(
        targetValue = if (sideBubbleCard != null) 1f else 0.4f,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "sideBubbleScale",
    )

    fun triggerHaptic() {
        if (settings.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val gapPx = remember(density) { with(density) { 8.dp.roundToPx() } }

    Layout(
        modifier = modifier.then(
            if (isOverlayWindow) {
                Modifier.padding(top = CapsuleOverlayController.WINDOW_TOP_PAD_DP.dp)
            } else {
                Modifier
            },
        ),
        content = {
            Box(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val w = animatedWidthPxState.value.coerceAtLeast(1)
                        val h = animatedHeightPxState.value.coerceAtLeast(1)
                        val placeable = measurable.measure(
                            constraints.copy(minWidth = w, maxWidth = w, minHeight = h, maxHeight = h),
                        )
                        layout(w, h) {
                            placeable.placeRelative(0, 0)
                        }
                    }
                    .graphicsLayer {
                        alpha = capsuleAlphaState.value
                        shape = dynamicCapsuleShape
                        clip = true
                    }
                    .drawBehind {
                        drawRect(palette.bg)
                        if (displayState == CapsuleDisplayState.EXPANDED && settings.keylineTintEnabled && !palette.isLight) {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.14f),
                                        Color.Transparent,
                                    ),
                                    center = Offset(size.width * 0.5f, size.height * 0.16f),
                                    radius = size.width * 0.85f,
                                ),
                            )
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        val strokePx = when {
                            settings.calibrateCutout && displayState == CapsuleDisplayState.COLLAPSED -> 2.dp.toPx()
                            displayState == CapsuleDisplayState.COLLAPSED -> settings.collapsedBorderDp.dp.toPx()
                            settings.neonBorderEnabled -> 1.4.dp.toPx()
                            settings.keylineTintEnabled -> 0.9.dp.toPx()
                            else -> 0.55.dp.toPx()
                        }
                        val rPx = animatedRadiusPxState.value.coerceAtMost(minOf(size.width, size.height) / 2f)
                        val sweep = neonPhaseState.value
                        val brush = when {
                            settings.calibrateCutout && displayState == CapsuleDisplayState.COLLAPSED ->
                                SolidColor(Color(0xFFFF8A80))
                            settings.neonBorderEnabled && displayState != CapsuleDisplayState.COLLAPSED ->
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.88f),
                                        Color.White.copy(alpha = if (palette.isLight) 0.55f else 0.40f),
                                        accentColor.copy(alpha = 0.72f),
                                    ),
                                    startX = -size.width * 0.4f + size.width * sweep,
                                    endX = size.width * 0.9f + size.width * sweep,
                                )
                            settings.keylineTintEnabled ->
                                Brush.linearGradient(
                                    listOf(
                                        palette.stroke,
                                        accentColor.copy(alpha = if (displayState == CapsuleDisplayState.COLLAPSED) 0.55f else 0.36f),
                                    ),
                                )
                            else -> SolidColor(palette.stroke)
                        }
                        drawRoundRect(
                            brush = brush,
                            cornerRadius = CornerRadius(rPx, rPx),
                            style = Stroke(width = strokePx),
                        )
                    }
                    .pointerInput(displayState, hasVisibleTucked, settings.gestureBindings) {
                        detectTapGestures(
                            onTap = {
                                triggerHaptic()
                                if (hasVisibleTucked) {
                                    CapsuleHub.untuck()
                                } else {
                                    CapsuleHub.handleGesture(GestureType.TAP)
                                }
                            },
                            onDoubleTap = {
                                triggerHaptic()
                                CapsuleHub.handleGesture(GestureType.DOUBLE_TAP)
                            },
                            onLongPress = {
                                triggerHaptic()
                                CapsuleHub.handleGesture(GestureType.LONG_PRESS)
                            },
                        )
                    }
                    .pointerInput(displayState) {
                        detectDragGestures(
                            onDragStart = {
                                dragX = 0f
                                dragY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragX += dragAmount.x
                                dragY += dragAmount.y
                            },
                            onDragEnd = {
                                when {
                                    dragY < -45f && displayState == CapsuleDisplayState.EXPANDED -> {
                                        triggerHaptic()
                                        CapsuleHub.collapse()
                                    }
                                    dragY < -35f && displayState == CapsuleDisplayState.MINI -> {
                                        triggerHaptic()
                                        CapsuleHub.tuckMiniPill()
                                    }
                                    dragY > 55f && displayState != CapsuleDisplayState.EXPANDED -> {
                                        triggerHaptic()
                                        CapsuleHub.handleGesture(GestureType.SWIPE_DOWN)
                                    }
                                    abs(dragX) > 55f && dragX < 0f -> {
                                        triggerHaptic()
                                        CapsuleHub.handleGesture(GestureType.SWIPE_LEFT)
                                    }
                                    abs(dragX) > 55f && dragX > 0f -> {
                                        triggerHaptic()
                                        CapsuleHub.handleGesture(GestureType.SWIPE_RIGHT)
                                    }
                                }
                            },
                        )
                    },
            ) {
                CompositionLocalProvider(LocalContentColor provides palette.fg) {
                    AnimatedContent(
                        targetState = displayState,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                        label = "capsuleStateContent",
                    ) { state ->
                        when (state) {
                            CapsuleDisplayState.COLLAPSED -> CollapsedContent(
                                style = effectiveCollapsedStyle,
                                isTucked = hasVisibleTucked,
                                calibrating = settings.calibrateCutout,
                                accentColor = accentColor,
                            )
                            CapsuleDisplayState.MINI -> MiniContent(
                                activeCard = activeCard,
                                transientEvent = transientEvent,
                                cutoutWidthDp = cutoutWidthDp,
                                accentColor = accentColor,
                                palette = palette,
                                animationsActive = animationsActive,
                                useVinylStyle = settings.useVinylStyle,
                                rotateCover = settings.rotateAlbumCover,
                                maskSensitiveContent = maskSensitiveContent,
                            )
                            CapsuleDisplayState.EXPANDED -> ExpandedContent(
                                card = activeCard,
                                orderedCards = orderedCards,
                                accentColor = accentColor,
                                palette = palette,
                                concentricRadius = concentricRadius,
                                animationsActive = animationsActive,
                                useVinylStyle = settings.useVinylStyle,
                                rotateCover = settings.rotateAlbumCover,
                                maskSensitiveContent = maskSensitiveContent,
                                reserveCameraTopGap = reserveCameraTopGap,
                                cutoutWidthDp = cutoutWidthDp,
                            )
                        }
                    }
                }
            }

            if (sideBubbleCard != null) {
                val bubbleAccent = resolveAccentColor(sideBubbleCard, null, accentColor)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val s = bubbleScaleState.value
                            scaleX = s
                            scaleY = s
                            alpha = s.coerceIn(0f, 1f)
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .size(settings.miniHeightDp.dp)
                            .clip(CircleShape)
                            .background(palette.bg)
                            .drawWithContent {
                                drawContent()
                                drawCircle(
                                    brush = Brush.linearGradient(
                                        listOf(
                                            palette.stroke,
                                            bubbleAccent.copy(alpha = if (settings.keylineTintEnabled) 0.5f else 0.25f),
                                        ),
                                    ),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                            .combinedClickable(
                                onClick = {
                                    triggerHaptic()
                                    CapsuleHub.selectCardById(sideBubbleCard.id)
                                },
                                onLongClick = {
                                    triggerHaptic()
                                    CapsuleHub.openStackCard()
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = iconForCard(sideBubbleCard),
                            contentDescription = sideBubbleCard.kind.title,
                            tint = bubbleAccent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    if (hiddenStackCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-3).dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0A84FF))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+$hiddenStackCount",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val mainPlaceable = measurables[0].measure(loose)
        val sidePlaceable = measurables.getOrNull(1)?.measure(loose)
        val sideReserve = if (sidePlaceable != null) gapPx + sidePlaceable.width else 0
        val totalWidth = if (constraints.hasBoundedWidth) {
            maxOf(constraints.maxWidth, mainPlaceable.width + sideReserve * 2)
        } else {
            mainPlaceable.width + sideReserve * 2
        }
        val totalHeight = maxOf(mainPlaceable.height, sidePlaceable?.height ?: 0)
        layout(totalWidth, totalHeight) {
            val mainX = ((totalWidth - mainPlaceable.width) / 2).coerceAtLeast(0)
            val mainY = (totalHeight - mainPlaceable.height) / 2
            mainPlaceable.placeRelative(mainX, mainY)
            if (sidePlaceable != null) {
                val sideX = (mainX + mainPlaceable.width + gapPx)
                    .coerceAtMost((totalWidth - sidePlaceable.width).coerceAtLeast(0))
                val sideY = (totalHeight - sidePlaceable.height) / 2
                sidePlaceable.placeRelative(sideX, sideY)
            }
        }
    }
}

@Composable
private fun rememberNeonPhaseState(enabled: Boolean): State<Float> {
    if (!enabled) {
        return remember { mutableFloatStateOf(0f) }
    }
    val transition = rememberInfiniteTransition(label = "neonSweep")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "neonPhase",
    )
}

@Composable
private fun CollapsedContent(
    style: CollapsedStyle,
    isTucked: Boolean,
    calibrating: Boolean,
    accentColor: Color,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        when {
            calibrating -> Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
            style == CollapsedStyle.DOT -> Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            isTucked -> Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.92f)),
            )
        }
    }
}

@Composable
private fun MiniProgressHalo(
    fraction: Float,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier.size(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(20.dp)) {
            val stroke = 2.dp.toPx()
            drawArc(
                color = color.copy(alpha = 0.24f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * clamped,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(11.dp),
        )
    }
}

@Composable
private fun MiniContent(
    activeCard: DynamicCard?,
    transientEvent: TransientEvent?,
    cutoutWidthDp: Dp,
    accentColor: Color,
    palette: IslandPaletteColors,
    animationsActive: Boolean,
    useVinylStyle: Boolean,
    rotateCover: Boolean,
    maskSensitiveContent: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (transientEvent != null) {
                val eventColor = Color(transientEvent.accentArgb)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val pct = transientEvent.progressPercent
                    if (pct != null) {
                        MiniProgressHalo(
                            fraction = pct / 100f,
                            color = eventColor,
                            icon = iconForEvent(transientEvent.kind),
                        )
                    } else {
                        Icon(
                            imageVector = iconForEvent(transientEvent.kind),
                            contentDescription = null,
                            tint = eventColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = transientEvent.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                when (activeCard) {
                    is DynamicCard.MediaCard -> {
                        val spinAngleState = rememberVinylAngleState(
                            animationsActive && useVinylStyle && rotateCover && activeCard.isPlaying,
                        )
                        val art = activeCard.albumArt
                        if (art != null) {
                            Image(
                                bitmap = art.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        rotationZ = if (useVinylStyle) spinAngleState.value else 0f
                                    }
                                    .clip(if (useVinylStyle) CircleShape else RoundedCornerShape(6.dp)),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accentColor.copy(alpha = 0.24f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                    is DynamicCard.NavigationCard -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val maneuver = activeCard.maneuverIcon
                        if (maneuver != null) {
                            Image(
                                bitmap = maneuver.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Navigation,
                                contentDescription = null,
                                tint = Color(0xFF64D2FF),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = activeCard.appName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    is DynamicCard.ChargingCard -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MiniProgressHalo(
                            fraction = activeCard.level / 100f,
                            color = Color(0xFF30D158),
                            icon = Icons.Rounded.Bolt,
                        )
                        Text(
                            text = "${activeCard.level}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF30D158),
                        )
                    }
                    is DynamicCard.NotificationCard -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val avatar = if (!maskSensitiveContent) activeCard.largeIcon else null
                        if (avatar != null) {
                            Image(
                                bitmap = avatar.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Icon(
                                imageVector = if (maskSensitiveContent) Icons.Rounded.Lock else Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = if (maskSensitiveContent) activeCard.appName else activeCard.title,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    is DynamicCard.ProgressCard -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val fraction = if (activeCard.maxProgress > 0) {
                            activeCard.progress.toFloat() / activeCard.maxProgress.toFloat()
                        } else {
                            0f
                        }
                        if (!activeCard.indeterminate) {
                            MiniProgressHalo(
                                fraction = fraction,
                                color = accentColor,
                                icon = Icons.Rounded.Download,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = activeCard.appName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    is DynamicCard.TimerCard -> Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = Color(0xFFFF9F0A),
                        modifier = Modifier.size(16.dp),
                    )
                    is DynamicCard.CallCard -> {
                        val avatar = activeCard.avatar
                        if (avatar != null) {
                            Image(
                                bitmap = avatar.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                tint = Color(0xFF30D158),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    is DynamicCard.FlashlightCard -> Icon(
                        imageVector = Icons.Rounded.FlashlightOn,
                        contentDescription = null,
                        tint = Color(0xFFFFD60A),
                        modifier = Modifier.size(16.dp),
                    )
                    else -> Spacer(modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.width(cutoutWidthDp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (transientEvent != null) {
                Text(
                    text = transientEvent.detail,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = transientEvent.progressPercent?.let { Color(transientEvent.accentArgb) }
                        ?: palette.fgSecondary,
                    fontWeight = if (transientEvent.progressPercent != null) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                when (activeCard) {
                    is DynamicCard.MediaCard -> EqualizerBars(
                        isPlaying = activeCard.isPlaying && animationsActive,
                        color = accentColor,
                    )
                    is DynamicCard.NavigationCard -> Text(
                        text = activeCard.etaOrDistance.ifEmpty { "Live" },
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = Color(0xFF64D2FF),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    is DynamicCard.ChargingCard -> Text(
                        text = activeCard.chargeSource.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.fgSecondary,
                        maxLines = 1,
                    )
                    is DynamicCard.NotificationCard -> Text(
                        text = if (maskSensitiveContent) "Locked" else activeCard.text,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.fgSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    is DynamicCard.ProgressCard -> {
                        val pct = ((activeCard.progress.toFloat() / activeCard.maxProgress.coerceAtLeast(1)) * 100).toInt()
                        Text(
                            text = if (activeCard.indeterminate) "..." else "$pct%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    is DynamicCard.TimerCard -> ChronometerText(
                        chronoBaseElapsedMs = activeCard.chronoBaseElapsedMs,
                        isCountdown = activeCard.isCountdown,
                        isPaused = activeCard.isPaused,
                        fallbackText = activeCard.remainingText,
                        color = Color(0xFFFF9F0A),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    is DynamicCard.CallCard -> if (activeCard.isIncoming) {
                        Text(
                            text = "Incoming",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF30D158),
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        CallDurationText(
                            startedAtElapsedMs = activeCard.startedAtElapsedMs,
                            color = Color(0xFF30D158),
                        )
                    }
                    is DynamicCard.FlashlightCard -> Text(
                        text = "Torch",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFD60A),
                    )
                    else -> Spacer(modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ExpandedContent(
    card: DynamicCard?,
    orderedCards: List<DynamicCard>,
    accentColor: Color,
    palette: IslandPaletteColors,
    concentricRadius: Dp,
    animationsActive: Boolean,
    useVinylStyle: Boolean,
    rotateCover: Boolean,
    maskSensitiveContent: Boolean,
    reserveCameraTopGap: Boolean,
    cutoutWidthDp: Dp,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = if (reserveCameraTopGap) 8.dp else 14.dp,
                bottom = 14.dp,
            ),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (reserveCameraTopGap) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = card?.kind?.title?.uppercase() ?: "DYNAMIC ISLAND",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.7.sp),
                    color = accentColor.copy(alpha = 0.92f),
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(cutoutWidthDp + 10.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (orderedCards.size > 1 && card !is DynamicCard.StackCard) {
                        val idx = orderedCards.indexOfFirst { it.id == card?.id }.let { if (it >= 0) it + 1 else 1 }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.surface)
                                .combinedClickable(
                                    onClick = { CapsuleHub.switchNextCard() },
                                    onLongClick = { CapsuleHub.openStackCard() },
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "$idx/${orderedCards.size}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.fg,
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.surface)
                            .clickable { CapsuleHub.openSlidersCard() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Tools & Sliders",
                            modifier = Modifier.size(11.dp),
                            tint = palette.fgSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.surface)
                            .clickable { CapsuleHub.collapse() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Collapse",
                            modifier = Modifier.size(11.dp),
                            tint = palette.fg,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            when (card) {
                is DynamicCard.MediaCard -> ExpandedMediaCard(
                    card = card,
                    accentColor = accentColor,
                    palette = palette,
                    concentricRadius = concentricRadius,
                    animationsActive = animationsActive,
                    useVinylStyle = useVinylStyle,
                    rotateCover = rotateCover,
                )
                is DynamicCard.NavigationCard -> ExpandedNavigationCard(card, palette, concentricRadius)
                is DynamicCard.NotificationCard -> ExpandedNotificationCard(
                    card = card,
                    accentColor = accentColor,
                    palette = palette,
                    concentricRadius = concentricRadius,
                    maskSensitiveContent = maskSensitiveContent,
                )
                is DynamicCard.ChargingCard -> ExpandedChargingCard(card, palette)
                is DynamicCard.ProgressCard -> ExpandedProgressCard(card, accentColor, palette)
                is DynamicCard.TimerCard -> ExpandedTimerCard(card, palette, concentricRadius)
                is DynamicCard.CallCard -> ExpandedCallCard(card, palette, concentricRadius)
                is DynamicCard.FlashlightCard -> ExpandedFlashlightCard(card, palette)
                is DynamicCard.SlidersCard -> ExpandedSlidersCard(card, accentColor, palette, concentricRadius)
                is DynamicCard.ShortcutsCard -> ExpandedShortcutsCard(card, palette, concentricRadius)
                is DynamicCard.StackCard -> ExpandedStackCard(card, accentColor, palette, concentricRadius)
                null -> Text("No active card", color = palette.fgSecondary)
            }
        }
    }
}

@Composable
private fun ExpandedMediaCard(
    card: DynamicCard.MediaCard,
    accentColor: Color,
    palette: IslandPaletteColors,
    concentricRadius: Dp,
    animationsActive: Boolean,
    useVinylStyle: Boolean,
    rotateCover: Boolean,
) {
    val spinAngleState = rememberVinylAngleState(animationsActive && useVinylStyle && rotateCover && card.isPlaying)
    val artShape = if (useVinylStyle) CircleShape else RoundedCornerShape((concentricRadius - 4.dp).coerceIn(10.dp, 18.dp))
    val onOpen = {
        val session = card.sessionActivity
        if (session != null) CapsuleHub.openPendingIntent(session) else CapsuleHub.launchApp(card.packageName)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (card.albumArt != null) {
                Image(
                    bitmap = card.albumArt.asImageBitmap(),
                    contentDescription = card.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .graphicsLayer { rotationZ = if (useVinylStyle) spinAngleState.value else 0f }
                        .clip(artShape)
                        .clickable { onOpen() },
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(artShape)
                        .background(accentColor.copy(alpha = 0.24f))
                        .clickable { onOpen() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accentColor)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = card.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.fgSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = card.appName,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                )
            }
            EqualizerBars(isPlaying = card.isPlaying && animationsActive, color = accentColor)
        }

        if (card.durationMs > 0L) {
            val fraction = (card.positionMs.toFloat() / card.durationMs.toFloat()).coerceIn(0f, 1f)
            val remainingMs = (card.durationMs - card.positionMs).coerceAtLeast(0L)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SleekScrubber(
                    fraction = fraction,
                    accentColor = palette.fg,
                    trackColor = palette.surface,
                    onSeek = { frac ->
                        CapsuleHub.mediaDelegate?.seekTo((frac * card.durationMs).toLong())
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDuration(card.positionMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.fgSecondary,
                    )
                    Text(
                        text = "-${formatDuration(remainingMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.fgSecondary,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { CapsuleHub.mediaDelegate?.previous() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = palette.fg, modifier = Modifier.size(26.dp))
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable { CapsuleHub.mediaDelegate?.playPause() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (card.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (card.isPlaying) "Pause" else "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(26.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable { CapsuleHub.mediaDelegate?.next() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = palette.fg, modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Composable
private fun SleekScrubber(
    fraction: Float,
    accentColor: Color,
    trackColor: Color,
    onSeek: (Float) -> Unit,
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(fraction) }
    val displayFraction = if (dragging) dragFrac else fraction

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val target = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeek(target)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragFrac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragging = false
                        onSeek(dragFrac)
                    },
                    onDragCancel = { dragging = false },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (dragging) 7.dp else 4.dp),
        ) {
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, cornerRadius = r)
            val fillW = (size.width * displayFraction.coerceIn(0f, 1f)).coerceAtLeast(size.height)
            drawRoundRect(
                color = accentColor,
                size = Size(fillW, size.height),
                cornerRadius = r,
            )
        }
    }
}

@Composable
private fun ExpandedNavigationCard(
    card: DynamicCard.NavigationCard,
    palette: IslandPaletteColors,
    concentricRadius: Dp,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val iconShape = RoundedCornerShape((concentricRadius - 6.dp).coerceIn(10.dp, 16.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(iconShape)
                    .background(Color(0xFF0A84FF).copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                val maneuver = card.maneuverIcon
                if (maneuver != null) {
                    Image(
                        bitmap = maneuver.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                } else {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, tint = Color(0xFF64D2FF))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(card.appName, style = MaterialTheme.typography.labelSmall, color = Color(0xFF64D2FF))
                Text(
                    text = card.instruction,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.fg,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (card.etaOrDistance.isNotEmpty()) {
                    Text(
                        text = card.etaOrDistance,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = palette.fgSecondary,
                    )
                }
            }
        }

        if (card.actions.isNotEmpty()) {
            CapsuleActionRow(actions = card.actions, palette = palette, radius = 16.dp)
        } else {
            CapsulePillButton(
                label = "Open Navigation",
                containerColor = palette.surface,
                contentColor = palette.fg,
                radius = 16.dp,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val pending = card.contentIntent
                    if (pending != null) CapsuleHub.openPendingIntent(pending) else CapsuleHub.launchApp(card.packageName)
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpandedNotificationCard(
    card: DynamicCard.NotificationCard,
    accentColor: Color,
    palette: IslandPaletteColors,
    concentricRadius: Dp,
    maskSensitiveContent: Boolean,
) {
    val context = LocalContext.current
    val appIcon = remember(card.packageName) { AppIconCache.getIcon(context, card.packageName, 64) }
    var replyText by remember(card.id) { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val large = if (!maskSensitiveContent) card.largeIcon else null
            when {
                large != null -> Image(
                    bitmap = large.asImageBitmap(),
                    contentDescription = card.appName,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                )
                appIcon != null -> Image(
                    bitmap = appIcon,
                    contentDescription = card.appName,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                else -> Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accentColor)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(card.appName, style = MaterialTheme.typography.labelSmall, color = accentColor)
                Text(
                    text = if (maskSensitiveContent) "New notification" else card.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (maskSensitiveContent) {
            Text(
                text = "Unlock your device to read message content.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.fgSecondary,
            )
        } else if (card.text.isNotEmpty()) {
            Text(
                text = card.text,
                style = MaterialTheme.typography.bodySmall,
                color = palette.fgSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val replySpec = if (!maskSensitiveContent) card.inlineReply else null
        if (replySpec != null) {
            if (replySpec.choices.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    replySpec.choices.forEach { choice ->
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { CapsuleHub.sendInlineReply(card, choice) },
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.22f),
                            contentColor = palette.fg,
                        ) {
                            Text(
                                text = choice,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape((concentricRadius - 6.dp).coerceIn(10.dp, 18.dp)))
                    .background(palette.surface)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BasicTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = palette.fg, fontSize = 13.sp),
                    cursorBrush = SolidColor(accentColor),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { state ->
                            CapsuleHub.setOverlayInputFocused(state.isFocused)
                        },
                    decorationBox = { inner ->
                        if (replyText.isEmpty()) {
                            Text(
                                "Reply...",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.fgSecondary,
                            )
                        }
                        inner()
                    },
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (replyText.isNotBlank()) accentColor else palette.surface)
                        .clickable(enabled = replyText.isNotBlank()) {
                            CapsuleHub.sendInlineReply(card, replyText)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send Reply",
                        modifier = Modifier.size(14.dp),
                        tint = Color.White,
                    )
                }
            }
        } else if (card.actions.isNotEmpty() && !maskSensitiveContent) {
            CapsuleActionRow(actions = card.actions, palette = palette, radius = 16.dp)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CapsulePillButton(
                    label = "Open",
                    containerColor = palette.surface,
                    contentColor = palette.fg,
                    radius = 16.dp,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val pending = card.contentIntent
                        if (pending != null) CapsuleHub.openPendingIntent(pending) else CapsuleHub.launchApp(card.packageName)
                        CapsuleHub.removeCard(card.id)
                    },
                )
                CapsulePillButton(
                    label = "Dismiss",
                    containerColor = palette.surface,
                    contentColor = palette.fgSecondary,
                    radius = 16.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { CapsuleHub.removeCard(card.id) },
                )
            }
        }
    }
}

@Composable
private fun ExpandedChargingCard(card: DynamicCard.ChargingCard, palette: IslandPaletteColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF30D158).copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = Color(0xFF30D158),
                )
            }
            Column {
                Text(
                    text = card.chargeSource,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.fg,
                )
                Text(
                    text = "Battery Temp: ${"%.1f".format(card.temperatureC)} °C",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.fgSecondary,
                )
            }
        }
        Text(
            text = "${card.level}%",
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF30D158),
        )
    }
}

@Composable
private fun ExpandedProgressCard(
    card: DynamicCard.ProgressCard,
    accentColor: Color,
    palette: IslandPaletteColors,
) {
    val fraction = (card.progress.toFloat() / card.maxProgress.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(card.appName, style = MaterialTheme.typography.labelSmall, color = accentColor)
                Text(
                    card.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (card.indeterminate) "Working" else "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
                color = accentColor,
            )
        }
        if (card.indeterminate) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = palette.surface,
            )
        } else {
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = palette.surface,
            )
        }
        if (card.subtitle.isNotEmpty()) {
            Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.fgSecondary)
        }
    }
}

@Composable
private fun ExpandedTimerCard(
    card: DynamicCard.TimerCard,
    palette: IslandPaletteColors,
    concentricRadius: Dp,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF9F0A).copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color(0xFFFF9F0A), modifier = Modifier.size(22.dp))
                }
                Column {
                    Text(card.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.fg)
                    Text(card.appName, style = MaterialTheme.typography.bodySmall, color = palette.fgSecondary)
                }
            }
            ChronometerText(
                chronoBaseElapsedMs = card.chronoBaseElapsedMs,
                isCountdown = card.isCountdown,
                isPaused = card.isPaused,
                fallbackText = card.remainingText,
                color = Color(0xFFFF9F0A),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        if (card.actions.isNotEmpty()) {
            CapsuleActionRow(actions = card.actions, palette = palette, radius = (concentricRadius - 6.dp).coerceIn(12.dp, 18.dp))
        } else if (card.contentIntent != null) {
            CapsulePillButton(
                label = "Open Clock",
                containerColor = palette.surface,
                contentColor = palette.fg,
                radius = 16.dp,
                modifier = Modifier.fillMaxWidth(),
                onClick = { CapsuleHub.openPendingIntent(card.contentIntent) },
            )
        }
    }
}

@Composable
private fun ExpandedCallCard(
    card: DynamicCard.CallCard,
    palette: IslandPaletteColors,
    concentricRadius: Dp,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (card.avatar != null) {
                    Image(
                        bitmap = card.avatar.asImageBitmap(),
                        contentDescription = card.callerName,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF30D158).copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = Color(0xFF30D158))
                    }
                }
                Column {
                    Text(
                        card.callerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(card.statusText, style = MaterialTheme.typography.bodySmall, color = palette.fgSecondary)
                        Text("•", color = palette.fgSecondary)
                        CallDurationText(startedAtElapsedMs = card.startedAtElapsedMs, color = Color(0xFF30D158))
                    }
                }
            }
        }
        if (card.actions.isNotEmpty()) {
            CapsuleActionRow(actions = card.actions, palette = palette, radius = (concentricRadius - 6.dp).coerceIn(12.dp, 18.dp))
        } else {
            CapsulePillButton(
                label = "Open Call",
                containerColor = Color(0xFF30D158),
                contentColor = Color.White,
                radius = 16.dp,
                modifier = Modifier.fillMaxWidth(),
                onClick = { CapsuleHub.openPendingIntent(card.contentIntent) },
            )
        }
    }
}

@Composable
private fun ChronometerText(
    chronoBaseElapsedMs: Long,
    isCountdown: Boolean,
    isPaused: Boolean,
    fallbackText: String,
    color: Color,
    style: TextStyle,
) {
    if (chronoBaseElapsedMs <= 0L) {
        Text(
            text = fallbackText,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        return
    }
    var displaySec by remember(chronoBaseElapsedMs, isCountdown, isPaused) {
        val now = SystemClock.elapsedRealtime()
        mutableLongStateOf(
            if (isCountdown) ((chronoBaseElapsedMs - now) / 1000L).coerceAtLeast(0L)
            else ((now - chronoBaseElapsedMs) / 1000L).coerceAtLeast(0L),
        )
    }
    LaunchedEffect(chronoBaseElapsedMs, isCountdown, isPaused) {
        if (isPaused) return@LaunchedEffect
        while (true) {
            val now = SystemClock.elapsedRealtime()
            displaySec = if (isCountdown) {
                ((chronoBaseElapsedMs - now) / 1000L).coerceAtLeast(0L)
            } else {
                ((now - chronoBaseElapsedMs) / 1000L).coerceAtLeast(0L)
            }
            delay(1000L)
        }
    }
    val mins = displaySec / 60L
    val secs = displaySec % 60L
    Text(
        text = "%02d:%02d".format(mins, secs),
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
    )
}

@Composable
private fun CallDurationText(startedAtElapsedMs: Long, color: Color) {
    ChronometerText(
        chronoBaseElapsedMs = startedAtElapsedMs,
        isCountdown = false,
        isPaused = false,
        fallbackText = "00:00",
        color = color,
        style = MaterialTheme.typography.labelSmall,
    )
}

@Composable
private fun ExpandedFlashlightCard(card: DynamicCard.FlashlightCard, palette: IslandPaletteColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (card.isEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                contentDescription = null,
                tint = Color(0xFFFFD60A),
                modifier = Modifier.size(30.dp),
            )
            Column {
                Text("Flashlight", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.fg)
                Text(if (card.isEnabled) "Active" else "Off", style = MaterialTheme.typography.bodySmall, color = palette.fgSecondary)
            }
        }
        CapsulePillButton(
            label = if (card.isEnabled) "Turn Off" else "Turn On",
            containerColor = palette.surface,
            contentColor = palette.fg,
            radius = 16.dp,
            onClick = { CapsuleHub.toggleFlashlight() },
        )
    }
}

@Composable
private fun ExpandedSlidersCard(
    card: DynamicCard.SlidersCard,
    accentColor: Color,
    palette: IslandPaletteColors,
    concentricRadius: Dp,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = Color(0xFFFFD60A), modifier = Modifier.size(18.dp))
            Slider(
                value = card.brightnessPercent / 100f,
                onValueChange = { CapsuleHub.setScreenBrightnessPercent((it * 100).toInt()) },
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp),
                colors = SliderDefaults.colors(thumbColor = Color(0xFFFFD60A), activeTrackColor = Color(0xFFFFD60A)),
            )
            Text(
                "${card.brightnessPercent}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = palette.fgSecondary,
                modifier = Modifier.width(34.dp),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            Slider(
                value = card.volumePercent / 100f,
                onValueChange = { CapsuleHub.setMediaVolumePercent((it * 100).toInt()) },
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp),
                colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor),
            )
            Text(
                "${card.volumePercent}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = palette.fgSecondary,
                modifier = Modifier.width(34.dp),
            )
        }

        val btnRadius = (concentricRadius - 6.dp).coerceIn(12.dp, 18.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CapsulePillButton(
                label = "Mode: ${card.ringerModeLabel}",
                containerColor = palette.surface,
                contentColor = palette.fg,
                radius = btnRadius,
                modifier = Modifier.weight(1f),
                onClick = { CapsuleHub.cycleRingerMode() },
            )
            CapsulePillButton(
                label = if (card.torchEnabled) "Torch: ON" else "Torch: OFF",
                containerColor = palette.surface,
                contentColor = palette.fg,
                radius = btnRadius,
                modifier = Modifier.weight(1f),
                onClick = {
                    CapsuleHub.toggleFlashlight()
                    CapsuleHub.refreshSlidersIfVisible()
                },
            )
            CapsulePillButton(
                label = "Apps",
                containerColor = palette.surface,
                contentColor = accentColor,
                radius = btnRadius,
                onClick = { CapsuleHub.openShortcutsCard() },
            )
        }
    }
}

@Composable
private fun ExpandedShortcutsCard(
    card: DynamicCard.ShortcutsCard,
    palette: IslandPaletteColors,
    concentricRadius: Dp,
) {
    val context = LocalContext.current
    val itemRadius = (concentricRadius - 8.dp).coerceIn(10.dp, 14.dp)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Quick Shortcuts", style = MaterialTheme.typography.labelMedium, color = palette.fgSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            card.apps.take(4).forEach { app ->
                val iconBmp = remember(app.packageName) {
                    AppIconCache.getIcon(context, app.packageName, 72)
                }
                Column(
                    modifier = Modifier
                        .widthIn(max = 72.dp)
                        .clip(RoundedCornerShape(itemRadius))
                        .clickable { CapsuleHub.launchApp(app.packageName) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (iconBmp != null) {
                        Image(
                            bitmap = iconBmp,
                            contentDescription = app.label,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surface),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedStackCard(
    card: DynamicCard.StackCard,
    accentColor: Color,
    palette: IslandPaletteColors,
    concentricRadius: Dp,
) {
    val rowRadius = (concentricRadius - 6.dp).coerceIn(10.dp, 16.dp)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Layers, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                Text(
                    "Running Activities (${card.cards.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.fgSecondary,
                )
            }
        }
        card.cards.take(4).forEach { item ->
            val itemAccent = resolveAccentColor(item, null, accentColor)
            val title = when (item) {
                is DynamicCard.MediaCard -> "${item.title} — ${item.artist}"
                is DynamicCard.CallCard -> item.callerName
                is DynamicCard.NavigationCard -> item.instruction
                is DynamicCard.TimerCard -> "${item.label} (${item.remainingText})"
                is DynamicCard.NotificationCard -> "${item.appName}: ${item.title}"
                is DynamicCard.ProgressCard -> item.title
                is DynamicCard.ChargingCard -> "Charging ${item.level}%"
                is DynamicCard.FlashlightCard -> "Flashlight"
                else -> item.kind.title
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(rowRadius))
                    .background(palette.surface)
                    .clickable { CapsuleHub.selectCardById(item.id) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = iconForCard(item),
                    contentDescription = item.kind.title,
                    tint = itemAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Show",
                    style = MaterialTheme.typography.labelSmall,
                    color = itemAccent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun CapsuleActionRow(
    actions: List<CardActionButton>,
    palette: IslandPaletteColors,
    radius: Dp,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        actions.take(3).forEach { act ->
            val bg = when (act.style) {
                CardActionStyle.POSITIVE -> Color(0xFF30D158)
                CardActionStyle.NEGATIVE -> Color(0xFFFF453A)
                CardActionStyle.NORMAL -> palette.surface
            }
            val fg = if (act.style == CardActionStyle.NORMAL) palette.fg else Color.White
            CapsulePillButton(
                label = act.title,
                containerColor = bg,
                contentColor = fg,
                radius = radius,
                modifier = Modifier.weight(1f),
                onClick = { CapsuleHub.performCardAction(act) },
            )
        }
    }
}

@Composable
private fun CapsulePillButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    radius: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(radius))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun rememberVinylAngleState(spinning: Boolean): State<Float> {
    if (!spinning) {
        return remember { mutableFloatStateOf(0f) }
    }
    val transition = rememberInfiniteTransition(label = "vinyl")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "vinylAngle",
    )
}

@Composable
private fun EqualizerBars(isPlaying: Boolean, color: Color) {
    if (!isPlaying) {
        Canvas(
            modifier = Modifier
                .width(22.dp)
                .height(13.dp),
        ) {
            val barWidth = 2.dp.toPx()
            val gap = (size.width - barWidth * 6) / 5f
            val h = 4.dp.toPx()
            val top = (size.height - h) / 2f
            val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
            repeat(6) { idx ->
                drawRoundRect(
                    color = color.copy(alpha = 0.65f),
                    topLeft = Offset(idx * (barWidth + gap), top),
                    size = Size(barWidth, h),
                    cornerRadius = radius,
                )
            }
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "eq")
    val b1 = transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val b2 = transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val b3 = transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(470, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3",
    )
    val b4 = transition.animateFloat(
        initialValue = 0.80f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b4",
    )
    val b5 = transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(440, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b5",
    )

    // Draw all 6 waveform bars strictly inside Canvas Draw phase (zero per-frame recompositions)
    Canvas(
        modifier = Modifier
            .width(22.dp)
            .height(13.dp),
    ) {
        val barWidth = 2.dp.toPx()
        val gap = (size.width - barWidth * 6) / 5f
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val levels = floatArrayOf(
            b1.value,
            b2.value,
            b3.value,
            b4.value,
            b5.value,
            (b2.value + b4.value) * 0.5f,
        )
        for (idx in levels.indices) {
            val h = (size.height * levels[idx]).coerceAtLeast(3.dp.toPx())
            val top = (size.height - h) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * (barWidth + gap), top),
                size = Size(barWidth, h),
                cornerRadius = radius,
            )
        }
    }
}

private fun resolveAccentColor(card: DynamicCard?, event: TransientEvent?, fallback: Color): Color {
    if (event != null) return Color(event.accentArgb)
    return when (card) {
        is DynamicCard.MediaCard -> card.accentArgb?.let { Color(it) } ?: fallback
        is DynamicCard.NavigationCard -> Color(0xFF64D2FF)
        is DynamicCard.ChargingCard -> Color(0xFF30D158)
        is DynamicCard.TimerCard -> Color(0xFFFF9F0A)
        is DynamicCard.CallCard -> Color(0xFF30D158)
        is DynamicCard.FlashlightCard -> Color(0xFFFFD60A)
        else -> fallback
    }
}

private fun iconForCard(card: DynamicCard): ImageVector = when (card) {
    is DynamicCard.MediaCard -> Icons.Rounded.MusicNote
    is DynamicCard.NavigationCard -> Icons.Rounded.Navigation
    is DynamicCard.NotificationCard -> Icons.Rounded.Notifications
    is DynamicCard.ChargingCard -> Icons.Rounded.Bolt
    is DynamicCard.ProgressCard -> Icons.Rounded.Download
    is DynamicCard.TimerCard -> Icons.Rounded.Timer
    is DynamicCard.CallCard -> Icons.Rounded.Call
    is DynamicCard.FlashlightCard -> Icons.Rounded.FlashlightOn
    is DynamicCard.SlidersCard -> Icons.Rounded.Tune
    is DynamicCard.ShortcutsCard -> Icons.Rounded.Layers
    is DynamicCard.StackCard -> Icons.Rounded.Layers
}

private fun iconForEvent(kind: EventKind): ImageVector = when (kind) {
    EventKind.CHARGING, EventKind.LOW_BATTERY -> Icons.Rounded.Bolt
    EventKind.BLUETOOTH -> Icons.Rounded.BluetoothConnected
    EventKind.WIFI -> Icons.Rounded.Wifi
    EventKind.SOUND_MODE -> Icons.AutoMirrored.Rounded.VolumeUp
    EventKind.DND -> Icons.Rounded.DoNotDisturbOn
    EventKind.FLASHLIGHT -> Icons.Rounded.FlashlightOn
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}
