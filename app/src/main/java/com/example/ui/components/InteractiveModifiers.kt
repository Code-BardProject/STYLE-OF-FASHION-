package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class TactileInteractionState(
    val interactionSource: MutableInteractionSource,
    val isHovered: Boolean,
    val isPressed: Boolean,
    val scale: Float,
    val elevation: Dp,
    val borderColor: Color
)

@Composable
fun rememberTactileState(
    hoverScale: Float = 1.02f,
    pressScale: Float = 0.965f,
    baseElevation: Dp = 1.dp,
    hoverElevation: Dp = 6.dp,
    baseBorderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
    activeBorderColor: Color = MaterialTheme.colorScheme.secondary
): TactileInteractionState {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> pressScale
            isHovered -> hoverScale
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tactileScale"
    )

    val elevation by animateDpAsState(
        targetValue = when {
            isPressed -> (baseElevation * 0.5f)
            isHovered -> hoverElevation
            else -> baseElevation
        },
        animationSpec = tween(durationMillis = 180),
        label = "tactileElevation"
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isPressed -> activeBorderColor
            isHovered -> activeBorderColor.copy(alpha = 0.85f)
            else -> baseBorderColor
        },
        animationSpec = tween(durationMillis = 180),
        label = "tactileBorder"
    )

    return TactileInteractionState(
        interactionSource = interactionSource,
        isHovered = isHovered,
        isPressed = isPressed,
        scale = scale,
        elevation = elevation,
        borderColor = borderColor
    )
}

@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tactileCardGestures(
    state: TactileInteractionState,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hoverLiftPx = with(density) { (-3).dp.toPx() }
    val pressSinkPx = with(density) { 1.5.dp.toPx() }
    val offsetY by animateFloatAsState(
        targetValue = when {
            state.isPressed -> pressSinkPx
            state.isHovered -> hoverLiftPx
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "tactileOffsetY"
    )

    this
        .graphicsLayer {
            scaleX = state.scale
            scaleY = state.scale
            translationY = offsetY
        }
        .hoverable(interactionSource = state.interactionSource)
        .combinedClickable(
            interactionSource = state.interactionSource,
            indication = androidx.compose.material3.ripple(),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            onLongClick = onLongClick?.let { longAction ->
                {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    longAction()
                }
            }
        )
}

@Composable
fun rememberButtonTactileInteraction(
    pressScale: Float = 0.955f,
    hoverScale: Float = 1.018f
): Pair<MutableInteractionSource, Float> {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> pressScale
            isHovered -> hoverScale
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "buttonTactileScale"
    )
    return interactionSource to scale
}
