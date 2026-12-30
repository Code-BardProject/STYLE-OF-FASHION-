package com.example.admin.ui.components

import android.util.Base64
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.admin.R

fun decodeCoilImageModel(raw: String): Any? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    if (trimmed.startsWith("data:", ignoreCase = true)) {
        val commaIdx = trimmed.indexOf(',')
        if (commaIdx <= 0 || commaIdx >= trimmed.lastIndex) return null
        val payload = trimmed.substring(commaIdx + 1)
        return runCatching {
            Base64.decode(payload, Base64.DEFAULT).takeIf { it.isNotEmpty() }
        }.getOrNull()
    }
    return trimmed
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

    val decodedCover = remember(coverImageData) { decodeCoilImageModel(coverImageData) }
    var imageLoadFailed by remember(coverImageData) { mutableStateOf(false) }

    if (decodedCover != null && !imageLoadFailed) {
        Box(modifier = modifier) {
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
        Box(modifier = modifier) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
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
            drawRect(brush = Brush.verticalGradient(colors = listOf(bgTop, bgBottom)))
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
    drawOval(
        color = Color.Black.copy(alpha = 0.12f),
        topLeft = Offset(cx - w * 0.52f, cy + h * 0.35f),
        size = Size(w * 1.04f, h * 0.25f)
    )
    drawRoundRect(
        color = upholstery.copy(alpha = 0.92f),
        topLeft = Offset(cx - w * 0.44f, cy - h * 0.72f),
        size = Size(w * 0.88f, h * 0.68f),
        cornerRadius = CornerRadius(18f, 18f)
    )
    drawRoundRect(
        color = Color(0xFF8D6846),
        topLeft = Offset(cx - w * 0.5f, cy + h * 0.12f),
        size = Size(w, h * 0.24f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFFF6F2EA),
        topLeft = Offset(cx - w * 0.45f, cy - h * 0.24f),
        size = Size(w * 0.9f, h * 0.42f),
        cornerRadius = CornerRadius(14f, 14f)
    )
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
    drawRoundRect(
        color = Color(0xFFDAD4C8),
        topLeft = Offset(cx - size.width * 0.20f, bottomY - size.height * 0.06f),
        size = Size(size.width * 0.20f, size.height * 0.07f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    val stem = Path().apply {
        moveTo(cx - size.width * 0.10f, bottomY - size.height * 0.05f)
        quadraticTo(
            cx - size.width * 0.12f, topY - size.height * 0.06f,
            cx + size.width * 0.10f, topY + size.height * 0.08f
        )
    }
    drawPath(path = stem, color = metalColor, style = Stroke(width = 9f, cap = StrokeCap.Round))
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
        style = Stroke(width = 2f)
    )
}

private fun DrawScope.drawArchitecturalSideboard(woodColor: Color, ink: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.56f
    val w = size.width * 0.68f
    val h = size.height * 0.30f
    drawOval(
        color = Color.Black.copy(alpha = 0.12f),
        topLeft = Offset(cx - w * 0.52f, cy + h * 0.55f),
        size = Size(w * 1.04f, h * 0.24f)
    )
    listOf(-0.40f, 0.40f).forEach { factor ->
        drawLine(
            color = ink.copy(alpha = 0.8f),
            start = Offset(cx + w * factor, cy + h * 0.25f),
            end = Offset(cx + w * factor, cy + h * 0.65f),
            strokeWidth = 9f,
            cap = StrokeCap.Round
        )
    }
    drawRoundRect(
        color = woodColor,
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h * 0.82f),
        cornerRadius = CornerRadius(12f, 12f)
    )
}

private fun DrawScope.drawArchitecturalChair(seatColor: Color, ink: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.58f
    val w = size.width * 0.44f
    val h = size.height * 0.42f
    drawOval(
        color = Color.Black.copy(alpha = 0.12f),
        topLeft = Offset(cx - w * 0.52f, cy + h * 0.42f),
        size = Size(w * 1.04f, h * 0.22f)
    )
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
    drawRoundRect(
        color = Color(0xFF8B6745),
        topLeft = Offset(cx - w * 0.40f, cy - h * 0.65f),
        size = Size(w * 0.80f, h * 0.36f),
        cornerRadius = CornerRadius(32f, 32f)
    )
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
        style = Stroke(width = 2f)
    )
}
