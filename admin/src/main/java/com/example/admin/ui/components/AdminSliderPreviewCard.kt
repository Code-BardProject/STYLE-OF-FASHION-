package com.example.admin.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.admin.R
import com.example.admin.data.model.FurnitureCategory
import com.example.admin.data.model.SliderCtaAction
import com.example.admin.data.model.SliderHeadingSize
import com.example.admin.i18n.AdminStrings
import com.example.admin.i18n.LocalAdminStrings

val SliderTextColorPalette = listOf(
    0xFFFFFFFFL,
    0xFFF3EAD8L,
    0xFFFFD59BL,
    0xFF22C55EL,
    0xFFFBBF24L,
    0xFF93C5FDL,
    0xFFE06D44L,
    0xFF1A1F1CL
)

fun sliderActionBadgeText(
    action: SliderCtaAction,
    ctaProductId: String,
    ctaProductTitle: String,
    ctaCategory: String,
    ctaPromoCode: String,
    ctaExternalUrl: String,
    strings: AdminStrings
): String = when (action) {
    SliderCtaAction.NEXT_SLIDE -> strings.sliderActionNextSlide
    SliderCtaAction.PRODUCT -> ctaProductTitle.ifBlank { ctaProductId.ifBlank { strings.sliderActionProduct } }
    SliderCtaAction.CATEGORY -> {
        val cat = FurnitureCategory.safeParse(ctaCategory.ifBlank { "LOUNGE_HALL" })
        "${strings.sliderActionCategory}: ${strings.categoryLabel(cat)}"
    }
    SliderCtaAction.PICKUP_TODAY -> strings.sliderActionPickupToday
    SliderCtaAction.CATALOG_DISCOUNTS -> strings.sliderActionDiscounts
    SliderCtaAction.CATALOG_ALL -> strings.sliderActionAllCatalog
    SliderCtaAction.PROMO_CART -> {
        val code = ctaPromoCode.trim().uppercase()
        if (code.isNotBlank()) "${strings.sliderActionPromoCart}: $code" else strings.sliderActionPromoCart
    }
    SliderCtaAction.EXTERNAL_URL -> ctaExternalUrl.trim().ifBlank { strings.sliderActionExternalUrl }
}

@Composable
fun SliderMiniPreviewCard(
    previewImageData: String,
    isVideoBg: Boolean,
    discountBadge: String,
    headingText: String,
    headingSize: SliderHeadingSize,
    headingColor: Color,
    descriptionText: String,
    descriptionColor: Color,
    ctaLabel: String,
    linkSummary: String
) {
    val strings = LocalAdminStrings.current
    val headingFontSize = when (headingSize) {
        SliderHeadingSize.HEADING -> 24.sp
        SliderHeadingSize.SUBHEADING -> 20.sp
        SliderHeadingSize.MEDIUM -> 17.sp
        SliderHeadingSize.SMALL -> 14.sp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(204.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF1A1F1C))
    ) {
        val decoded = remember(previewImageData) { decodeCoilImageModel(previewImageData) }
        if (decoded != null) {
            AsyncImage(
                model = decoded,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_hero_showroom),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x40121613), Color(0x88121613), Color(0xD6121613))
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (discountBadge.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF22C55E)
                ) {
                    Text(
                        text = discountBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                Spacer(Modifier.height(4.dp))
            }

            if (isVideoBg) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.Videocam, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(strings.videoBadgeLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = headingText.ifBlank { strings.sliderHeadingLabel.removeSuffix(" *") },
                fontSize = headingFontSize,
                lineHeight = headingFontSize * 1.15f,
                fontWeight = FontWeight.Bold,
                color = headingColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (descriptionText.isNotBlank()) {
                Text(
                    text = descriptionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = descriptionColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF3EAD8),
                    contentColor = Color(0xFF1A1F1C)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = ctaLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                }
                if (linkSummary.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.58f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Link, contentDescription = null, tint = Color(0xFF86EFAC), modifier = Modifier.size(13.dp))
                            Text(
                                text = linkSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.28f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF22C55E))
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchStrip(
    selectedHex: Long,
    onSelectHex: (Long) -> Unit,
    tagPrefix: String
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SliderTextColorPalette.forEachIndexed { idx, hex ->
            val selected = selectedHex == hex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onSelectHex(hex) }
                    .testTag("${tagPrefix}_$idx")
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = if (hex == 0xFF1A1F1CL) Color.White else Color(0xFF1A1F1C),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
