package com.aistudio.classroomlms.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Shared motion specs for consistent, responsive feel across the app.
 */
object MojoMotion {
    const val TabTransitionMs = 240
    const val EntranceMs = 360
    const val StaggerStepMs = 55L

    val pressSpring = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = Spring.StiffnessMedium
    )

    val popSpring = spring<Float>(
        dampingRatio = 0.5f,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Subtle spring press-scale driven by an existing [interactionSource] so it composes cleanly
 * with Surface(onClick = ...), Button, Card(onClick = ...), etc.
 */
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = MojoMotion.pressSpring,
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Adds a tactile spring press effect + optional light haptic click on tap.
 * Use when you don't already have a Material onClick wrapper (or wrap around a clickable card).
 */
fun Modifier.tactilePress(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    enableHaptic: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = MojoMotion.pressSpring,
        label = "tactilePressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled, onClick) {
            if (!enabled) return@pointerInput
            detectTapGestures(
                onPress = {
                    pressed = true
                    try {
                        val released = tryAwaitRelease()
                        if (released) {
                            if (enableHaptic) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onClick()
                        }
                    } finally {
                        pressed = false
                    }
                }
            )
        }
}

/**
 * Staggered fade + subtle upward slide when a section first enters the screen.
 */
@Composable
fun AnimatedEntrance(
    modifier: Modifier = Modifier,
    index: Int = 0,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val delayMs = (index * MojoMotion.StaggerStepMs).coerceAtMost(330L)
        if (delayMs > 0) delay(delayMs)
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = MojoMotion.EntranceMs,
                easing = FastOutSlowInEasing
            )
        ) + slideInVertically(
            animationSpec = tween(
                durationMillis = MojoMotion.EntranceMs,
                easing = FastOutSlowInEasing
            ),
            initialOffsetY = { (it * 0.14f).toInt().coerceAtLeast(18) }
        )
    ) {
        content()
    }
}

/**
 * Rich, theme-aware linear gradient for hero cards and focal surfaces.
 */
@Composable
fun mojoHeroGradient(): Brush {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val start = if (isDark) {
        lerp(scheme.primaryContainer, Color(0xFF1A3142), 0.35f)
    } else {
        scheme.primary
    }
    val end = if (isDark) {
        lerp(scheme.tertiaryContainer, Color(0xFF1B3A3B), 0.25f)
    } else {
        lerp(scheme.primary, scheme.tertiary, 0.58f)
    }
    return Brush.linearGradient(colors = listOf(start, end))
}

/**
 * State holder for a smooth enter-always collapsing header driven by nested scrolling.
 */
@Stable
class CollapsibleHeaderState {
    var heightPx by mutableFloatStateOf(0f)
        internal set
    var offsetPx by mutableFloatStateOf(0f)
        internal set

    fun expand() {
        offsetPx = 0f
    }

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (heightPx <= 0f) return Offset.Zero
            val delta = available.y
            val newOffset = (offsetPx + delta).coerceIn(-heightPx, 0f)
            val consumed = newOffset - offsetPx
            offsetPx = newOffset
            return Offset(0f, consumed)
        }
    }
}

@Composable
fun rememberCollapsibleHeaderState(): CollapsibleHeaderState = remember {
    CollapsibleHeaderState()
}

/**
 * Collapses the composable's laid-out height smoothly as [state.offsetPx] changes.
 */
fun Modifier.collapsibleHeader(state: CollapsibleHeaderState): Modifier = this
    .clipToBounds()
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        state.heightPx = placeable.height.toFloat()
        val clampedOffset = state.offsetPx.coerceIn(-placeable.height.toFloat(), 0f)
        val visibleHeight = (placeable.height + clampedOffset.roundToInt()).coerceAtLeast(0)
        layout(placeable.width, visibleHeight) {
            placeable.placeRelative(0, clampedOffset.roundToInt())
        }
    }
