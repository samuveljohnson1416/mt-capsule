package com.samuv.mtcapsule.overlay

import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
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
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.samuv.mtcapsule.data.CapsuleHub
import com.samuv.mtcapsule.model.CapsuleDisplayState
import com.samuv.mtcapsule.model.CapsuleSettings
import com.samuv.mtcapsule.model.CollapsedStyle
import com.samuv.mtcapsule.model.CutoutMetrics
import com.samuv.mtcapsule.model.DynamicCard
import com.samuv.mtcapsule.model.EventKind
import com.samuv.mtcapsule.model.GestureType
import com.samuv.mtcapsule.model.TransientEvent
import kotlin.math.abs

@Composable
fun DynamicCapsuleOverlay(
    settings: CapsuleSettings,
    displayState: CapsuleDisplayState,
    activeCard: DynamicCard?,
    orderedCards: List<DynamicCard>,
    transientEvent: TransientEvent?,
    cutoutMetrics: CutoutMetrics,
    modifier: Modifier = Modifier,
) {
    if (!settings.capsuleEnabled) return

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val cutoutWidthDp = remember(cutoutMetrics, density) {
        with(density) { cutoutMetrics.widthPx.toDp().coerceIn(26.dp, 46.dp) }
    }
    val cutoutHeightDp = remember(cutoutMetrics, density) {
        with(density) { cutoutMetrics.heightPx.toDp().coerceIn(26.dp, 40.dp) }
    }

    val stiffness = Spring.StiffnessMediumLow * settings.animationSpeed.coerceIn(0.6f, 1.8f)
    val damping = settings.bounceIntensity.dampingRatio

    val targetWidth: Dp
    val targetHeight: Dp
    val targetRadius: Dp

    when (displayState) {
        CapsuleDisplayState.COLLAPSED -> {
            when (settings.collapsedStyle) {
                CollapsedStyle.NONE -> {
                    targetWidth = 1.dp
                    targetHeight = 1.dp
                    targetRadius = 1.dp
                }
                CollapsedStyle.DOT -> {
                    targetWidth = 10.dp
                    targetHeight = 10.dp
                    targetRadius = 10.dp
                }
                CollapsedStyle.CAMERA_RING -> {
                    targetWidth = cutoutWidthDp + 8.dp
                    targetHeight = cutoutHeightDp + 4.dp
                    targetRadius = (cutoutHeightDp + 4.dp) / 2
                }
            }
        }
        CapsuleDisplayState.MINI -> {
            targetWidth = settings.miniWidthDp.dp
            targetHeight = settings.miniHeightDp.dp
            targetRadius = (settings.miniHeightDp / 2f).dp
        }
        CapsuleDisplayState.EXPANDED -> {
            targetWidth = settings.expandedWidthDp.dp
            targetHeight = expandedHeightFor(activeCard)
            targetRadius = settings.cornerRadiusDp.dp
        }
    }

    val animatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "capsuleWidth",
    )
    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "capsuleHeight",
    )
    val animatedRadius by animateDpAsState(
        targetValue = targetRadius,
        animationSpec = spring(dampingRatio = damping, stiffness = stiffness),
        label = "capsuleRadius",
    )

    if (displayState == CapsuleDisplayState.COLLAPSED && settings.collapsedStyle == CollapsedStyle.NONE) {
        Box(modifier = Modifier.size(1.dp))
        return
    }

    val accentColor = resolveAccentColor(activeCard, transientEvent, MaterialTheme.colorScheme.primary)
    val capsuleBg = Color(0xFF0A0A0D).copy(
        alpha = if (displayState == CapsuleDisplayState.COLLAPSED) settings.collapsedAlpha else 0.98f,
    )
    val borderBrush = Brush.linearGradient(
        listOf(
            accentColor.copy(alpha = if (displayState == CapsuleDisplayState.COLLAPSED) 0.7f else 0.45f),
            Color.White.copy(alpha = 0.16f),
        ),
    )

    val sideBubbleCard = remember(orderedCards, activeCard, settings.showSideBubbles, displayState) {
        if (settings.showSideBubbles && displayState == CapsuleDisplayState.MINI && orderedCards.size > 1) {
            orderedCards.firstOrNull { it.id != activeCard?.id }
        } else {
            null
        }
    }

    fun triggerHaptic() {
        if (settings.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier
                .width(animatedWidth)
                .height(animatedHeight)
                .clip(RoundedCornerShape(animatedRadius))
                .border(
                    width = if (displayState == CapsuleDisplayState.COLLAPSED) {
                        settings.collapsedBorderDp.dp
                    } else {
                        1.dp
                    },
                    brush = borderBrush,
                    shape = RoundedCornerShape(animatedRadius),
                )
                .pointerInput(displayState, settings.gestureBindings) {
                    detectTapGestures(
                        onTap = {
                            triggerHaptic()
                            CapsuleHub.handleGesture(GestureType.TAP)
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
            shape = RoundedCornerShape(animatedRadius),
            color = capsuleBg,
            contentColor = Color.White,
            shadowElevation = if (displayState == CapsuleDisplayState.EXPANDED) 14.dp else 4.dp,
        ) {
            AnimatedContent(
                targetState = displayState,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "capsuleStateContent",
            ) { state ->
                when (state) {
                    CapsuleDisplayState.COLLAPSED -> CollapsedContent(
                        style = settings.collapsedStyle,
                        accentColor = accentColor,
                    )
                    CapsuleDisplayState.MINI -> MiniContent(
                        activeCard = activeCard,
                        transientEvent = transientEvent,
                        cutoutWidthDp = cutoutWidthDp,
                        accentColor = accentColor,
                    )
                    CapsuleDisplayState.EXPANDED -> ExpandedContent(
                        card = activeCard,
                        orderedCards = orderedCards,
                        accentColor = accentColor,
                    )
                }
            }
        }

        if (sideBubbleCard != null) {
            Surface(
                modifier = Modifier
                    .size(settings.miniHeightDp.dp)
                    .clickable {
                        triggerHaptic()
                        CapsuleHub.selectCardById(sideBubbleCard.id)
                    },
                shape = CircleShape,
                color = Color(0xFF0E0E12),
                contentColor = Color.White,
                shadowElevation = 4.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconForCard(sideBubbleCard),
                        contentDescription = sideBubbleCard.kind.title,
                        tint = resolveAccentColor(sideBubbleCard, null, accentColor),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsedContent(
    style: CollapsedStyle,
    accentColor: Color,
) {
    Box(contentAlignment = Alignment.Center) {
        if (style == CollapsedStyle.DOT) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
        }
    }
}

@Composable
private fun MiniContent(
    activeCard: DynamicCard?,
    transientEvent: TransientEvent?,
    cutoutWidthDp: Dp,
    accentColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left slot
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (transientEvent != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = iconForEvent(transientEvent.kind),
                        contentDescription = null,
                        tint = Color(transientEvent.accentArgb),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = transientEvent.title,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                when (activeCard) {
                    is DynamicCard.MediaCard -> {
                        val art = activeCard.albumArt
                        if (art != null) {
                            Image(
                                bitmap = art.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    is DynamicCard.ChargingCard -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = Color(0xFF66BB6A),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${activeCard.level}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF81C784),
                        )
                    }
                    is DynamicCard.NotificationCard -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = activeCard.title,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    is DynamicCard.ProgressCard -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp),
                        )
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
                        tint = Color(0xFFFFB74D),
                        modifier = Modifier.size(16.dp),
                    )
                    is DynamicCard.CallCard -> Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = Color(0xFF66BB6A),
                        modifier = Modifier.size(16.dp),
                    )
                    is DynamicCard.FlashlightCard -> Icon(
                        imageVector = Icons.Rounded.FlashlightOn,
                        contentDescription = null,
                        tint = Color(0xFFFFCA28),
                        modifier = Modifier.size(16.dp),
                    )
                    else -> Spacer(modifier = Modifier.size(16.dp))
                }
            }
        }

        // Camera cutout bridge space
        Spacer(modifier = Modifier.width(cutoutWidthDp))

        // Right slot
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd,
        ) {
            if (transientEvent != null) {
                Text(
                    text = transientEvent.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                when (activeCard) {
                    is DynamicCard.MediaCard -> EqualizerBars(
                        isPlaying = activeCard.isPlaying,
                        color = accentColor,
                    )
                    is DynamicCard.ChargingCard -> Text(
                        text = activeCard.chargeSource.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                    )
                    is DynamicCard.NotificationCard -> Text(
                        text = activeCard.text,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    is DynamicCard.ProgressCard -> {
                        val pct = ((activeCard.progress.toFloat() / activeCard.maxProgress) * 100).toInt()
                        Text(
                            text = if (activeCard.indeterminate) "..." else "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    is DynamicCard.TimerCard -> Text(
                        text = activeCard.remainingText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFCA28),
                        fontWeight = FontWeight.Bold,
                    )
                    is DynamicCard.CallCard -> Text(
                        text = activeCard.callerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF81C784),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    is DynamicCard.FlashlightCard -> Text(
                        text = "Torch",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFFCA28),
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
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        when (card) {
            is DynamicCard.MediaCard -> ExpandedMediaCard(card, accentColor)
            is DynamicCard.NotificationCard -> ExpandedNotificationCard(card, accentColor)
            is DynamicCard.ChargingCard -> ExpandedChargingCard(card)
            is DynamicCard.ProgressCard -> ExpandedProgressCard(card, accentColor)
            is DynamicCard.TimerCard -> ExpandedTimerCard(card)
            is DynamicCard.CallCard -> ExpandedCallCard(card)
            is DynamicCard.FlashlightCard -> ExpandedFlashlightCard(card)
            is DynamicCard.SlidersCard -> ExpandedSlidersCard(card, accentColor)
            is DynamicCard.ShortcutsCard -> ExpandedShortcutsCard(card)
            null -> Text("No active card", color = Color.White.copy(alpha = 0.7f))
        }

        // Bottom quick-switcher pill row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniActionPill(
                    icon = Icons.Rounded.Tune,
                    label = "Sliders",
                    onClick = { CapsuleHub.openSlidersCard() },
                )
                MiniActionPill(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = "Apps",
                    onClick = { CapsuleHub.openShortcutsCard() },
                )
                if (orderedCards.size > 1) {
                    MiniActionPill(
                        icon = Icons.Rounded.SwapHoriz,
                        label = "Next (${orderedCards.size})",
                        onClick = { CapsuleHub.switchNextCard() },
                    )
                }
            }
            FilledTonalIconButton(
                onClick = { CapsuleHub.collapse() },
                modifier = Modifier.size(28.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.12f),
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Collapse", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ExpandedMediaCard(card: DynamicCard.MediaCard, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        .clip(RoundedCornerShape(14.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.25f)),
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = card.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = card.appName,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                )
            }
            EqualizerBars(isPlaying = card.isPlaying, color = accentColor)
        }

        if (card.durationMs > 0L) {
            val fraction = (card.positionMs.toFloat() / card.durationMs.toFloat()).coerceIn(0f, 1f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(formatDuration(card.positionMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                Slider(
                    value = fraction,
                    onValueChange = { frac ->
                        CapsuleHub.mediaDelegate?.seekTo((frac * card.durationMs).toLong())
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                    ),
                )
                Text(formatDuration(card.durationMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalIconButton(
                onClick = { CapsuleHub.mediaDelegate?.previous() },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.1f),
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous")
            }
            FilledIconButton(
                onClick = { CapsuleHub.mediaDelegate?.playPause() },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = accentColor,
                    contentColor = Color.Black,
                ),
            ) {
                Icon(
                    imageVector = if (card.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (card.isPlaying) "Pause" else "Play",
                )
            }
            FilledTonalIconButton(
                onClick = { CapsuleHub.mediaDelegate?.next() },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = Color.White.copy(alpha = 0.1f),
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next")
            }
        }
    }
}

@Composable
private fun ExpandedNotificationCard(card: DynamicCard.NotificationCard, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = accentColor)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(card.appName, style = MaterialTheme.typography.labelSmall, color = accentColor)
                Text(
                    card.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (card.text.isNotEmpty()) {
            Text(
                text = card.text,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = {
                    val pending = card.contentIntent
                    if (pending != null) {
                        runCatching { pending.send() }
                    } else {
                        CapsuleHub.launchApp(card.packageName)
                    }
                    CapsuleHub.removeCard(card.id)
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Open")
            }
            FilledTonalButton(
                onClick = { CapsuleHub.removeCard(card.id) },
                modifier = Modifier.weight(1f),
            ) {
                Text("Dismiss")
            }
        }
    }
}

@Composable
private fun ExpandedChargingCard(card: DynamicCard.ChargingCard) {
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
                    .background(Color(0xFF66BB6A).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = Color(0xFF66BB6A),
                )
            }
            Column {
                Text(
                    text = card.chargeSource,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Battery Temp: ${"%.1f".format(card.temperatureC)} °C",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                )
            }
        }
        Text(
            text = "${card.level}%",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF81C784),
        )
    }
}

@Composable
private fun ExpandedProgressCard(card: DynamicCard.ProgressCard, accentColor: Color) {
    val fraction = (card.progress.toFloat() / card.maxProgress.coerceAtLeast(1)).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (card.indeterminate) "Working" else "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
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
            )
        } else {
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = accentColor,
            )
        }
        if (card.subtitle.isNotEmpty()) {
            Text(card.subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun ExpandedTimerCard(card: DynamicCard.TimerCard) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color(0xFFFFCA28), modifier = Modifier.size(32.dp))
            Column {
                Text(card.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(card.appName, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
            }
        }
        Text(
            text = card.remainingText,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFFCA28),
        )
    }
}

@Composable
private fun ExpandedCallCard(card: DynamicCard.CallCard) {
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
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF50).copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Call, contentDescription = null, tint = Color(0xFF66BB6A))
            }
            Column {
                Text(card.callerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(card.statusText, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
            }
        }
        FilledTonalButton(
            onClick = {
                runCatching { card.contentIntent?.send() }
                CapsuleHub.collapse()
            },
        ) {
            Text("Open")
        }
    }
}

@Composable
private fun ExpandedFlashlightCard(card: DynamicCard.FlashlightCard) {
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
                tint = Color(0xFFFFCA28),
                modifier = Modifier.size(30.dp),
            )
            Column {
                Text("Flashlight", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(if (card.isEnabled) "Active" else "Off", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
            }
        }
        FilledTonalButton(onClick = { CapsuleHub.toggleFlashlight() }) {
            Text(if (card.isEnabled) "Turn Off" else "Turn On")
        }
    }
}

@Composable
private fun ExpandedSlidersCard(card: DynamicCard.SlidersCard, accentColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = Color(0xFFFFCA28), modifier = Modifier.size(18.dp))
            Slider(
                value = card.brightnessPercent / 100f,
                onValueChange = { CapsuleHub.setScreenBrightnessPercent((it * 100).toInt()) },
                modifier = Modifier
                    .weight(1f)
                    .height(24.dp),
                colors = SliderDefaults.colors(thumbColor = Color(0xFFFFCA28), activeTrackColor = Color(0xFFFFCA28)),
            )
            Text("${card.brightnessPercent}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp))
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
            Text("${card.volumePercent}%", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(34.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { CapsuleHub.cycleRingerMode() },
                modifier = Modifier.weight(1f),
            ) {
                Text("Mode: ${card.ringerModeLabel}", maxLines = 1)
            }
            FilledTonalButton(
                onClick = {
                    CapsuleHub.toggleFlashlight()
                    CapsuleHub.refreshSlidersIfVisible()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(if (card.torchEnabled) "Torch: ON" else "Torch: OFF", maxLines = 1)
            }
        }
    }
}

@Composable
private fun ExpandedShortcutsCard(card: DynamicCard.ShortcutsCard) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Quick Shortcuts", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            card.apps.take(4).forEach { app ->
                val iconDrawable: Drawable? = remember(app.packageName) {
                    runCatching { context.packageManager.getApplicationIcon(app.packageName) }.getOrNull()
                }
                Column(
                    modifier = Modifier
                        .widthIn(max = 72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { CapsuleHub.launchApp(app.packageName) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (iconDrawable != null) {
                        val bmp = remember(iconDrawable) { iconDrawable.toBitmap(72, 72).asImageBitmap() }
                        Image(
                            bitmap = bmp,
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
                                .background(Color.White.copy(alpha = 0.14f)),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.11f),
        contentColor = Color.White,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun EqualizerBars(isPlaying: Boolean, color: Color) {
    val transition = rememberInfiniteTransition(label = "eq")
    val b1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val b2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val b3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3",
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(14.dp),
    ) {
        listOf(b1, b2, b3).forEach { frac ->
            val scaleY = if (isPlaying) frac else 0.35f
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .graphicsLayer { this.scaleY = scaleY }
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

private fun expandedHeightFor(card: DynamicCard?): Dp = when (card) {
    is DynamicCard.MediaCard -> 212.dp
    is DynamicCard.SlidersCard -> 196.dp
    is DynamicCard.NotificationCard -> 178.dp
    is DynamicCard.ProgressCard -> 162.dp
    is DynamicCard.ShortcutsCard -> 156.dp
    else -> 144.dp
}

private fun resolveAccentColor(card: DynamicCard?, event: TransientEvent?, fallback: Color): Color {
    if (event != null) return Color(event.accentArgb)
    return when (card) {
        is DynamicCard.MediaCard -> card.accentArgb?.let { Color(it) } ?: fallback
        is DynamicCard.ChargingCard -> Color(0xFF66BB6A)
        is DynamicCard.TimerCard -> Color(0xFFFFCA28)
        is DynamicCard.CallCard -> Color(0xFF66BB6A)
        is DynamicCard.FlashlightCard -> Color(0xFFFFCA28)
        else -> fallback
    }
}

private fun iconForCard(card: DynamicCard): ImageVector = when (card) {
    is DynamicCard.MediaCard -> Icons.Rounded.MusicNote
    is DynamicCard.NotificationCard -> Icons.Rounded.Notifications
    is DynamicCard.ChargingCard -> Icons.Rounded.Bolt
    is DynamicCard.ProgressCard -> Icons.Rounded.Download
    is DynamicCard.TimerCard -> Icons.Rounded.Timer
    is DynamicCard.CallCard -> Icons.Rounded.Call
    is DynamicCard.FlashlightCard -> Icons.Rounded.FlashlightOn
    is DynamicCard.SlidersCard -> Icons.Rounded.Tune
    is DynamicCard.ShortcutsCard -> Icons.AutoMirrored.Rounded.OpenInNew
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
