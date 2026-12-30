package com.example.ui.components

import android.util.Base64
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FurnitureFinish
import com.example.i18n.LocalAppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object Base64ImageMemoryCache {
    private const val MAX_CACHE_BYTES = 12 * 1024 * 1024 // 12 MiB
    private val cache = object : LruCache<String, ByteArray>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size.coerceAtLeast(1)
    }

    fun keyFor(raw: String): String =
        "${raw.length}:${raw.hashCode()}:${raw.take(48)}"

    fun get(raw: String): ByteArray? = cache.get(keyFor(raw))

    fun put(raw: String, bytes: ByteArray) {
        if (bytes.isNotEmpty() && bytes.size <= MAX_CACHE_BYTES / 2) {
            cache.put(keyFor(raw), bytes)
        }
    }
}

fun decodeCoilImageModel(raw: String): Any? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    if (trimmed.startsWith("data:", ignoreCase = true)) {
        Base64ImageMemoryCache.get(trimmed)?.let { return it }
        val commaIdx = trimmed.indexOf(',')
        if (commaIdx <= 0 || commaIdx >= trimmed.lastIndex) return null
        val payload = trimmed.substring(commaIdx + 1)
        return runCatching {
            Base64.decode(payload, Base64.DEFAULT).takeIf { it.isNotEmpty() }?.also { bytes ->
                Base64ImageMemoryCache.put(trimmed, bytes)
            }
        }.getOrNull()
    }
    return trimmed
}

@Composable
fun rememberCoilImageModel(raw: String): Any? {
    val trimmed = remember(raw) { raw.trim() }
    if (trimmed.isBlank()) return null
    if (!trimmed.startsWith("data:", ignoreCase = true)) return trimmed
    val cached = remember(trimmed) { Base64ImageMemoryCache.get(trimmed) }
    val state = produceState<Any?>(initialValue = cached, key1 = trimmed) {
        if (value == null) {
            value = withContext(Dispatchers.Default) { decodeCoilImageModel(trimmed) }
        }
    }
    return state.value
}

@Composable
fun FurnitureProductVisual(
    imageKey: String,
    accentColor: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    coverImageData: String = ""
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 360),
        label = "furnitureAccentColor"
    )

    val decodedCover = rememberCoilImageModel(coverImageData)
    var imageLoadFailed by remember(coverImageData) { mutableStateOf(false) }

    if (decodedCover != null && !imageLoadFailed) {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
            AsyncImage(
                model = decodedCover,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { imageLoadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val drawableRes = when (imageKey) {
        "sofa" -> R.drawable.img_furniture_sofa
        "chair" -> R.drawable.img_furniture_chair
        "table" -> R.drawable.img_furniture_table
        "showroom" -> R.drawable.img_hero_showroom
        else -> null
    }

    if (drawableRes != null) {
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
            AsyncImage(
                model = drawableRes,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle warm finish tint overlay for studio cohesion
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(animatedAccent.copy(alpha = 0.06f))
            )
        }
    } else {
        val bgTop = MaterialTheme.colorScheme.surfaceVariant
        val bgBottom = MaterialTheme.colorScheme.surfaceContainerHigh
        val inkColor = MaterialTheme.colorScheme.onSurface
        Canvas(modifier = modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(colors = listOf(bgTop, bgBottom))
            )
            // Ambient architectural light halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.minDimension * 0.52f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.42f),
                radius = size.minDimension * 0.52f
            )
            when (imageKey) {
                "art_bed" -> drawArchitecturalBed(animatedAccent, inkColor)
                "art_lamp" -> drawArchitecturalLamp(animatedAccent, inkColor)
                "art_sideboard" -> drawArchitecturalSideboard(animatedAccent, inkColor)
                else -> drawArchitecturalChair(animatedAccent, inkColor)
            }
        }
    }
}

private fun DrawScope.drawArchitecturalBed(upholstery: Color, ink: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.56f
    val w = size.width * 0.64f
    val h = size.height * 0.36f
    // Floor shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.12f),
        topLeft = Offset(cx - w * 0.52f, cy + h * 0.35f),
        size = Size(w * 1.04f, h * 0.25f)
    )
    // Headboard
    drawRoundRect(
        color = upholstery.copy(alpha = 0.92f),
        topLeft = Offset(cx - w * 0.44f, cy - h * 0.72f),
        size = Size(w * 0.88f, h * 0.68f),
        cornerRadius = CornerRadius(18f, 18f)
    )
    // Wooden platform frame
    drawRoundRect(
        color = Color(0xFF8D6846),
        topLeft = Offset(cx - w * 0.5f, cy + h * 0.12f),
        size = Size(w, h * 0.24f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    // Mattress & duvet
    drawRoundRect(
        color = Color(0xFFF6F2EA),
        topLeft = Offset(cx - w * 0.45f, cy - h * 0.24f),
        size = Size(w * 0.9f, h * 0.42f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    // Pillows
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(cx - w * 0.36f, cy - h * 0.40f),
        size = Size(w * 0.32f, h * 0.22f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(cx + w * 0.04f, cy - h * 0.40f),
        size = Size(w * 0.32f, h * 0.22f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Legs
    drawLine(
        color = ink.copy(alpha = 0.75f),
        start = Offset(cx - w * 0.40f, cy + h * 0.36f),
        end = Offset(cx - w * 0.42f, cy + h * 0.50f),
        strokeWidth = 8f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = ink.copy(alpha = 0.75f),
        start = Offset(cx + w * 0.40f, cy + h * 0.36f),
        end = Offset(cx + w * 0.42f, cy + h * 0.50f),
        strokeWidth = 8f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawArchitecturalLamp(metalColor: Color, ink: Color) {
    val cx = size.width * 0.5f
    val bottomY = size.height * 0.80f
    val topY = size.height * 0.22f
    // Warm glow cone
    val cone = Path().apply {
        moveTo(cx + size.width * 0.08f, topY + size.height * 0.14f)
        lineTo(cx - size.width * 0.12f, bottomY)
        lineTo(cx + size.width * 0.28f, bottomY)
        close()
    }
    drawPath(
        path = cone,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x55FFE7B8), Color.Transparent),
            startY = topY,
            endY = bottomY
        )
    )
    // Marble base
    drawOval(
        color = Color.Black.copy(alpha = 0.14f),
        topLeft = Offset(cx - size.width * 0.22f, bottomY - 4f),
        size = Size(size.width * 0.26f, size.height * 0.07f)
    )
    drawRoundRect(
        color = Color(0xFFDAD4C8),
        topLeft = Offset(cx - size.width * 0.20f, bottomY - size.height * 0.06f),
        size = Size(size.width * 0.20f, size.height * 0.07f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    // Curved brass stem
    val stem = Path().apply {
        moveTo(cx - size.width * 0.10f, bottomY - size.height * 0.05f)
        quadraticTo(
            cx - size.width * 0.12f, topY - size.height * 0.06f,
            cx + size.width * 0.10f, topY + size.height * 0.08f
        )
    }
    drawPath(
        path = stem,
        color = metalColor,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 9f, cap = StrokeCap.Round)
    )
    // Opal glass sphere shade
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFF3E6CE)),
            center = Offset(cx + size.width * 0.10f, topY + size.height * 0.12f),
            radius = size.minDimension * 0.14f
        ),
        radius = size.minDimension * 0.13f,
        center = Offset(cx + size.width * 0.10f, topY + size.height * 0.13f)
    )
    drawCircle(
        color = ink.copy(alpha = 0.08f),
        radius = size.minDimension * 0.13f,
        center = Offset(cx + size.width * 0.10f, topY + size.height * 0.13f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
    )
}

private fun DrawScope.drawArchitecturalSideboard(woodColor: Color, ink: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.56f
    val w = size.width * 0.68f
    val h = size.height * 0.30f
    // Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.12f),
        topLeft = Offset(cx - w * 0.52f, cy + h * 0.55f),
        size = Size(w * 1.04f, h * 0.24f)
    )
    // Legs
    listOf(-0.40f, 0.40f).forEach { factor ->
        drawLine(
            color = ink.copy(alpha = 0.8f),
            start = Offset(cx + w * factor, cy + h * 0.25f),
            end = Offset(cx + w * factor, cy + h * 0.65f),
            strokeWidth = 9f,
            cap = StrokeCap.Round
        )
    }
    // Body
    drawRoundRect(
        color = woodColor,
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h * 0.82f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Fluted vertical slats
    val slatCount = 14
    for (i in 1 until slatCount) {
        val x = cx - w * 0.5f + (w / slatCount) * i
        drawLine(
            color = Color.Black.copy(alpha = 0.16f),
            start = Offset(x, cy - h * 0.44f),
            end = Offset(x, cy + h * 0.26f),
            strokeWidth = 2.5f
        )
    }
    // Ceramic vase on top
    drawRoundRect(
        color = Color(0xFFF3EFE6),
        topLeft = Offset(cx - w * 0.30f, cy - h * 0.92f),
        size = Size(w * 0.12f, h * 0.42f),
        cornerRadius = CornerRadius(24f, 24f)
    )
}

private fun DrawScope.drawArchitecturalChair(seatColor: Color, ink: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.58f
    val w = size.width * 0.44f
    val h = size.height * 0.42f
    // Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.12f),
        topLeft = Offset(cx - w * 0.52f, cy + h * 0.42f),
        size = Size(w * 1.04f, h * 0.22f)
    )
    // Oak legs
    drawLine(
        color = Color(0xFF9E7B56),
        start = Offset(cx - w * 0.34f, cy + h * 0.08f),
        end = Offset(cx - w * 0.40f, cy + h * 0.52f),
        strokeWidth = 9f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF9E7B56),
        start = Offset(cx + w * 0.34f, cy + h * 0.08f),
        end = Offset(cx + w * 0.40f, cy + h * 0.52f),
        strokeWidth = 9f,
        cap = StrokeCap.Round
    )
    // Curved wooden backrest
    drawRoundRect(
        color = Color(0xFF8B6745),
        topLeft = Offset(cx - w * 0.40f, cy - h * 0.65f),
        size = Size(w * 0.80f, h * 0.36f),
        cornerRadius = CornerRadius(32f, 32f)
    )
    // Cushioned seat
    drawRoundRect(
        color = seatColor,
        topLeft = Offset(cx - w * 0.42f, cy - h * 0.05f),
        size = Size(w * 0.84f, h * 0.20f),
        cornerRadius = CornerRadius(18f, 18f)
    )
    drawRoundRect(
        color = ink.copy(alpha = 0.08f),
        topLeft = Offset(cx - w * 0.42f, cy - h * 0.05f),
        size = Size(w * 0.84f, h * 0.20f),
        cornerRadius = CornerRadius(18f, 18f),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
    )
}

@Composable
fun AnimatedFavoriteButton(
    isFavorite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "favorite_button"
) {
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val (interactionSource, tactileScale) = rememberButtonTactileInteraction(pressScale = 0.86f, hoverScale = 1.08f)
    val favScale by animateFloatAsState(
        targetValue = if (isFavorite) 1.12f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "favoriteScale"
    )
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 2.dp,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .graphicsLayer {
                val combined = favScale * tactileScale
                scaleX = combined
                scaleY = combined
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isFavorite) strings.removeFavDesc else strings.addFavDesc,
                tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinishSwatchRow(
    finishes: List<FurnitureFinish>,
    selectedFinishId: String,
    onSelectFinish: (FurnitureFinish) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        finishes.forEachIndexed { index, finish ->
            val isSelected = finish.id == selectedFinishId
            val (interactionSource, swatchScale) = rememberButtonTactileInteraction(pressScale = 0.88f, hoverScale = 1.09f)
            val ringPadding by animateDpAsState(
                targetValue = if (isSelected) 3.dp else 0.dp,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "swatchRing"
            )
            val safePadding = ringPadding.coerceAtLeast(0.dp)
            val safeSwatchColor = Color(finish.colorHex.takeIf { it != 0L } ?: 0xFFEAE4D8L)
            val swatchTag = "swatch_${finish.id.ifBlank { index.toString() }}"
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .graphicsLayer {
                        scaleX = swatchScale
                        scaleY = swatchScale
                    }
                    .clip(CircleShape)
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.secondary,
                                shape = CircleShape
                            )
                        } else Modifier
                    )
                    .padding(safePadding)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple()
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectFinish(finish)
                    }
                    .testTag(swatchTag)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(safeSwatchColor)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                )
            }
        }
    }
}
