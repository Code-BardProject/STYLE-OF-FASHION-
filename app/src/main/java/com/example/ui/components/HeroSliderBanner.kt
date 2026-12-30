package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FurnitureCategory
import com.example.data.model.HeroSliderEntity
import com.example.data.model.SliderCtaAction
import com.example.data.model.SliderHeadingSize
import com.example.i18n.LocalAppStrings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val SliderProgressGreen = Color(0xFF22C55E)

@Composable
fun HeroSliderBanner(
    sliders: List<HeroSliderEntity>,
    onLoadSliderVideo: suspend (HeroSliderEntity) -> Uri?,
    onOpenProduct: (String) -> Unit = {},
    onOpenCategory: (FurnitureCategory) -> Unit = {},
    onOpenPickupToday: () -> Unit = {},
    onOpenDiscounts: () -> Unit,
    onOpenCatalogAll: () -> Unit,
    onApplyPromoAndOpenCart: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    enableAutoAdvance: Boolean = true
) {
    if (sliders.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { sliders.size })
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val progressAnim = remember { Animatable(0f) }
    var cycleNonce by remember { mutableIntStateOf(0) }

    val activeIndex = pagerState.currentPage.coerceIn(0, sliders.lastIndex)
    val settledIndex = pagerState.settledPage.coerceIn(0, sliders.lastIndex)
    val activeSlider = sliders[settledIndex]
    val durationMillis = (activeSlider.slideDurationSeconds.coerceIn(10L, 15L) * 1000L).toInt()

    // Keyed on settledPage so the transition to the next slide (or wrap back to Slide 1) isn't canceled mid-scroll.
    LaunchedEffect(settledIndex, cycleNonce, sliders.size, durationMillis, enableAutoAdvance) {
        snapshotFlow { pagerState.isScrollInProgress }.first { !it }
        progressAnim.snapTo(0f)
        if (!enableAutoAdvance) return@LaunchedEffect

        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing)
        )

        if (sliders.size > 1) {
            val nextPage = (settledIndex + 1) % sliders.size
            pagerState.animateScrollToPage(nextPage)
        } else {
            cycleNonce++
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(242.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF1A1F1C))
            .testTag("hero_slider_banner")
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val slider = sliders[page]
            HeroSlidePage(
                slider = slider,
                pageIndex = page,
                totalSlides = sliders.size,
                isActive = pagerState.currentPage == page,
                onLoadSliderVideo = onLoadSliderVideo,
                onCtaClick = {
                    when (SliderCtaAction.safeParse(slider.ctaAction)) {
                        SliderCtaAction.PRODUCT -> {
                            val targetId = slider.ctaProductId.trim()
                            if (targetId.isNotEmpty()) {
                                onOpenProduct(targetId)
                            } else {
                                onOpenCatalogAll()
                            }
                        }
                        SliderCtaAction.CATEGORY -> {
                            val targetCategory = FurnitureCategory.safeParse(slider.ctaCategory)
                            onOpenCategory(targetCategory)
                        }
                        SliderCtaAction.PICKUP_TODAY -> onOpenPickupToday()
                        SliderCtaAction.CATALOG_DISCOUNTS -> onOpenDiscounts()
                        SliderCtaAction.CATALOG_ALL -> onOpenCatalogAll()
                        SliderCtaAction.PROMO_CART -> {
                            onApplyPromoAndOpenCart(slider.ctaPromoCode.trim())
                        }
                        SliderCtaAction.EXTERNAL_URL -> {
                            val url = slider.ctaExternalUrl.trim()
                            if (url.startsWith("http://", ignoreCase = true) ||
                                url.startsWith("https://", ignoreCase = true)
                            ) {
                                runCatching { uriHandler.openUri(url) }
                            } else {
                                onOpenCatalogAll()
                            }
                        }
                        SliderCtaAction.NEXT_SLIDE -> {
                            if (sliders.size > 1) {
                                scope.launch {
                                    pagerState.animateScrollToPage((page + 1) % sliders.size)
                                }
                            } else {
                                onOpenCatalogAll()
                            }
                        }
                    }
                }
            )
        }

        // Bottom green segmented progress bar (fills over 10–15s, loops 1 -> 2 -> ... -> N -> 1)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("hero_slider_progress_bar"),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            sliders.forEachIndexed { idx, _ ->
                val fillFraction = when {
                    idx < activeIndex -> 1f
                    idx == activeIndex -> progressAnim.value.coerceIn(0f, 1f)
                    else -> 0f
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillFraction)
                            .clip(RoundedCornerShape(50))
                            .background(SliderProgressGreen)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSlidePage(
    slider: HeroSliderEntity,
    pageIndex: Int,
    totalSlides: Int,
    isActive: Boolean,
    onLoadSliderVideo: suspend (HeroSliderEntity) -> Uri?,
    onCtaClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val (ctaInteraction, ctaScale) = rememberButtonTactileInteraction()
    var isMuted by remember(slider.id) { mutableStateOf(true) }
    val isVideo = slider.mediaType.equals("VIDEO", ignoreCase = true)

    val headingSizeSp = when (SliderHeadingSize.safeParse(slider.headingSize)) {
        SliderHeadingSize.HEADING -> 26.sp
        SliderHeadingSize.SUBHEADING -> 21.sp
        SliderHeadingSize.MEDIUM -> 17.sp
        SliderHeadingSize.SMALL -> 14.sp
    }
    val headingColor = Color(slider.headingColorHex.takeIf { it != 0L } ?: 0xFFFFFFFFL)
    val descriptionColor = Color(slider.descriptionColorHex.takeIf { it != 0L } ?: 0xFFF3EAD8L)
    val ctaText = slider.ctaLabel.ifBlank { strings.sliderDefaultCta }

    Box(modifier = Modifier.fillMaxSize()) {
        val decodedPoster = rememberCoilImageModel(slider.backgroundImageData)
        var posterError by remember(slider.backgroundImageData) { mutableStateOf(false) }

        if (decodedPoster != null && !posterError) {
            AsyncImage(
                model = decodedPoster,
                contentDescription = slider.headingText,
                contentScale = ContentScale.Crop,
                onError = { posterError = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = R.drawable.img_hero_showroom,
                contentDescription = slider.headingText,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isVideo && isActive) {
            SliderInlineVideoLayer(
                slider = slider,
                isMuted = isMuted,
                onLoadSliderVideo = onLoadSliderVideo
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x45121613),
                            Color(0x70121613),
                            Color(0xCE121613)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 12.dp, top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (slider.discountBadge.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SliderProgressGreen,
                    modifier = Modifier.testTag("hero_slider_discount_$pageIndex")
                ) {
                    Text(
                        text = slider.discountBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(4.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (totalSlides > 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.50f),
                        modifier = Modifier.testTag("hero_slider_counter")
                    ) {
                        Text(
                            text = "${pageIndex + 1} / $totalSlides",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                if (isVideo) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        IconButton(
                            onClick = { isMuted = !isMuted },
                            modifier = Modifier.testTag("hero_slider_mute_$pageIndex")
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isMuted) strings.videoUnmuteDesc else strings.videoMuteDesc,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (slider.headingText.isNotBlank()) {
                Text(
                    text = slider.headingText,
                    fontSize = headingSizeSp,
                    lineHeight = headingSizeSp * 1.15f,
                    fontWeight = FontWeight.Bold,
                    color = headingColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("hero_slider_heading_$pageIndex")
                )
            }
            if (slider.descriptionText.isNotBlank()) {
                Text(
                    text = slider.descriptionText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = descriptionColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onCtaClick,
                interactionSource = ctaInteraction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF3EAD8),
                    contentColor = Color(0xFF1A1F1C)
                ),
                modifier = Modifier
                    .height(48.dp)
                    .graphicsLayer {
                        scaleX = ctaScale
                        scaleY = ctaScale
                    }
                    .testTag("hero_slider_cta_$pageIndex")
            ) {
                Text(
                    text = ctaText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
