package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom geometric Deer ("Олень / аленН") crest emblem for «Стиль Моды».
 */
@Composable
fun StilModyDeerCrest(
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    emblemColor: Color = Color(0xFFD1AE78)
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(size * 0.68f)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(
                    width = (w * 0.085f).coerceAtLeast(2f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                // Left & right antlers
                val leftAntler = Path().apply {
                    moveTo(w * 0.42f, h * 0.46f)
                    lineTo(w * 0.28f, h * 0.28f)
                    lineTo(w * 0.16f, h * 0.12f)
                    moveTo(w * 0.28f, h * 0.28f)
                    lineTo(w * 0.36f, h * 0.14f)
                    moveTo(w * 0.21f, h * 0.20f)
                    lineTo(w * 0.10f, h * 0.24f)
                }
                val rightAntler = Path().apply {
                    moveTo(w * 0.58f, h * 0.46f)
                    lineTo(w * 0.72f, h * 0.28f)
                    lineTo(w * 0.84f, h * 0.12f)
                    moveTo(w * 0.72f, h * 0.28f)
                    lineTo(w * 0.64f, h * 0.14f)
                    moveTo(w * 0.79f, h * 0.20f)
                    lineTo(w * 0.90f, h * 0.24f)
                }
                drawPath(leftAntler, color = emblemColor, style = stroke)
                drawPath(rightAntler, color = emblemColor, style = stroke)

                // Sculpted deer head silhouette
                val head = Path().apply {
                    moveTo(w * 0.36f, h * 0.48f)
                    lineTo(w * 0.64f, h * 0.48f)
                    lineTo(w * 0.56f, h * 0.78f)
                    lineTo(w * 0.50f, h * 0.90f)
                    lineTo(w * 0.44f, h * 0.78f)
                    close()
                }
                drawPath(head, color = emblemColor, style = stroke)

                // Ears
                drawLine(
                    color = emblemColor,
                    start = Offset(w * 0.36f, h * 0.48f),
                    end = Offset(w * 0.22f, h * 0.43f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = emblemColor,
                    start = Offset(w * 0.64f, h * 0.48f),
                    end = Offset(w * 0.78f, h * 0.43f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun StilModyBrandHeader(
    subtitle: String,
    isAdminBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StilModyDeerCrest(size = 42.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "СТИЛЬ МОДЫ",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
                if (isAdminBadge) {
                    Text(
                        text = "ADMIN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.primary,
                                CircleShape
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
