package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.FurnitureFinish
import com.example.data.model.FurnitureProduct
import com.example.data.model.ProductMediaEntity
import com.example.data.model.ProductReviewEntity
import com.example.data.model.StoreAddressEntity
import com.example.data.model.formatRub
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AnimatedFavoriteButton
import com.example.ui.components.FinishSwatchRow
import com.example.ui.components.FurnitureProductVisual
import com.example.ui.components.ProductReviewsSection
import com.example.ui.components.ProductVideoPlayerDialog
import com.example.ui.components.rememberCoilImageModel
import com.example.ui.components.rememberButtonTactileInteraction
import com.example.ui.components.rememberTactileState
import com.example.ui.components.tactileCardGestures
import kotlinx.coroutines.launch

@Composable
fun ProductDetailScreen(
    product: FurnitureProduct,
    mediaItems: List<ProductMediaEntity> = emptyList(),
    storeAddresses: List<StoreAddressEntity> = emptyList(),
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: (FurnitureProduct, FurnitureFinish) -> Unit,
    onGoToCart: () -> Unit,
    onLoadPlayableVideo: suspend (ProductMediaEntity) -> Uri? = { null },
    onInvalidateVideoCache: (ProductMediaEntity) -> Unit = {},
    reviews: List<ProductReviewEntity> = emptyList(),
    currentUserId: String = "",
    currentUserName: String = "",
    onEncodeReviewPhoto: suspend (Uri) -> String = { "" },
    onSubmitReview: (Int, String, String, () -> Unit) -> Unit = { _, _, _, done -> done() },
    onDeleteReview: (String) -> Unit = {},
    onAskAboutProduct: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val safeFinishes = remember(product.id, product.finishes) {
        val seenIds = mutableSetOf<String>()
        val source = product.finishes.ifEmpty {
            listOf(FurnitureFinish("primary", strings.chooseFinishLabel, 0xFFEAE4D8L, product.coverImageData))
        }
        source.mapIndexed { idx, finish ->
            val baseId = finish.id.trim().ifBlank { "finish_$idx" }
            val uniqueId = if (seenIds.add(baseId)) baseId else "${baseId}_$idx"
            finish.copy(
                id = uniqueId,
                colorHex = finish.colorHex.takeIf { it != 0L } ?: 0xFFEAE4D8L
            )
        }
    }
    var selectedFinish by remember(product.id, safeFinishes) { mutableStateOf(safeFinishes.first()) }
    var justAdded by remember { mutableStateOf(false) }
    var playingVideoMedia by remember { mutableStateOf<ProductMediaEntity?>(null) }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val (ctaInteraction, ctaTactileScale) = rememberButtonTactileInteraction()
    val galleryItems = remember(
        product.id,
        mediaItems,
        selectedFinish.id,
        selectedFinish.name,
        selectedFinish.colorHex,
        selectedFinish.coverImageData,
        product.coverImageData
    ) {
        val matchingVariant = mediaItems.filter { item ->
            (item.variantColorName.isNotBlank() && item.variantColorName.equals(selectedFinish.name, ignoreCase = true)) ||
                (selectedFinish.colorHex != 0L && item.variantColorHex == selectedFinish.colorHex)
        }
        val generalMedia = mediaItems.filter { it.variantColorName.isBlank() && it.variantColorHex == 0L }
        when {
            matchingVariant.isNotEmpty() -> (matchingVariant + generalMedia).distinctBy { it.id }
            selectedFinish.coverImageData.isNotBlank() -> {
                val synth = ProductMediaEntity(
                    id = "finish_cover_${selectedFinish.id}",
                    productId = product.id,
                    mediaType = "IMAGE",
                    thumbnailDataUri = selectedFinish.coverImageData,
                    variantColorName = selectedFinish.name,
                    variantColorHex = selectedFinish.colorHex
                )
                (listOf(synth) + mediaItems).distinctBy { it.id }
            }
            mediaItems.isNotEmpty() -> mediaItems
            product.coverImageData.isNotBlank() -> listOf(
                ProductMediaEntity(
                    id = "cover",
                    productId = product.id,
                    mediaType = "IMAGE",
                    thumbnailDataUri = product.coverImageData
                )
            )
            else -> emptyList()
        }
    }
    val pagerState = rememberPagerState(pageCount = { maxOf(1, galleryItems.size) })

    LaunchedEffect(selectedFinish.id, galleryItems.size) {
        if (galleryItems.isNotEmpty() && pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }

    val ctaScale by animateFloatAsState(
        targetValue = if (justAdded) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "addCtaScale"
    )

    playingVideoMedia?.let { target ->
        ProductVideoPlayerDialog(
            media = target.copy(productId = target.productId.ifBlank { product.id }),
            onLoadPlayableVideo = onLoadPlayableVideo,
            onInvalidateCache = onInvalidateVideoCache,
            onDismiss = { playingVideoMedia = null }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 110.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Product Hero Gallery Stage (Supports Unlimited Photos & Videos)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                if (galleryItems.isNotEmpty()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    ) { page ->
                        val item = galleryItems.getOrNull(page)
                        if (item == null) {
                            FurnitureProductVisual(
                                imageKey = product.imageKey,
                                accentColor = Color(selectedFinish.colorHex),
                                contentDescription = product.title,
                                coverImageData = selectedFinish.coverImageData.ifBlank { product.coverImageData },
                                modifier = Modifier.fillMaxSize()
                            )
                            return@HorizontalPager
                        }
                        val isVideo = item.mediaType.equals("VIDEO", ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .then(
                                    if (isVideo) {
                                        Modifier.clickable { playingVideoMedia = item }
                                    } else Modifier
                                )
                        ) {
                            val decodedThumb = rememberCoilImageModel(item.thumbnailDataUri)
                            if (decodedThumb != null) {
                                AsyncImage(
                                    model = decodedThumb,
                                    contentDescription = item.fileName.ifBlank { product.title },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                FurnitureProductVisual(
                                    imageKey = product.imageKey,
                                    accentColor = Color(selectedFinish.colorHex),
                                    contentDescription = product.title,
                                    coverImageData = selectedFinish.coverImageData.ifBlank { product.coverImageData },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (isVideo) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.22f))
                                )
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.72f),
                                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .clickable(
                                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                                indication = ripple(bounded = true, color = Color.White)
                                            ) { playingVideoMedia = item }
                                            .testTag("hero_video_play_${item.id}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = strings.openVideoLabel,
                                                tint = Color.White,
                                                modifier = Modifier.size(38.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.Black.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { playingVideoMedia = item }
                                    ) {
                                        Text(
                                            text = strings.watchVideoCta,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    FurnitureProductVisual(
                        imageKey = product.imageKey,
                        accentColor = Color(selectedFinish.colorHex),
                        contentDescription = product.title,
                        coverImageData = selectedFinish.coverImageData.ifBlank { product.coverImageData },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    )
                }

                // Soft bottom scrim so badges stay readable on bright product photos
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.36f))
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        shadowElevation = 2.dp
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.productDetailBackDesc,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    AnimatedFavoriteButton(
                        isFavorite = isFavorite,
                        onClick = onToggleFavorite,
                        testTag = "detail_favorite_button"
                    )
                }

                // Pickup or delivery badge on stage
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (product.readyForPickupToday) Icons.Outlined.Storefront else Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (product.readyForPickupToday) strings.pickupTodayChip else "${strings.deliveryLabel}: ${product.deliveryDays}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                if (galleryItems.size > 1) {
                    val safeDisplayPage = (pagerState.currentPage + 1).coerceIn(1, galleryItems.size)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "$safeDisplayPage / ${galleryItems.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (galleryItems.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(galleryItems, key = { index, item -> "${item.id}_$index" }) { index, item ->
                        val active = pagerState.currentPage == index
                        val isVideo = item.mediaType.equals("VIDEO", ignoreCase = true)
                        val thumbTactile = rememberTactileState(hoverScale = 1.06f, pressScale = 0.93f)
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .tactileCardGestures(
                                    state = thumbTactile,
                                    onClick = {
                                        if (index in galleryItems.indices) {
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                        }
                                        if (isVideo) {
                                            playingVideoMedia = item
                                        }
                                    },
                                    onLongClick = if (isVideo) { { playingVideoMedia = item } } else null
                                )
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.secondary else thumbTactile.borderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .testTag("gallery_thumb_$index")
                        ) {
                            val decodedThumb = rememberCoilImageModel(item.thumbnailDataUri)
                            if (decodedThumb != null) {
                                AsyncImage(
                                    model = decodedThumb,
                                    contentDescription = item.fileName.ifBlank { product.title },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                FurnitureProductVisual(
                                    imageKey = product.imageKey,
                                    accentColor = Color(selectedFinish.colorHex),
                                    contentDescription = item.fileName.ifBlank { product.title },
                                    coverImageData = selectedFinish.coverImageData.ifBlank { product.coverImageData },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (isVideo) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircle,
                                        contentDescription = strings.openVideoLabel,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Title & Price
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.categoryLabel(product.category).uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            if (product.article.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${strings.articlePrefix} ${product.article}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${product.rating} (${product.reviewsCount})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = product.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val savingsRub = (product.oldPriceRub ?: 0L) - product.priceRub
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f)
                        ),
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = formatRub(product.priceRub),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                if (product.oldPriceRub != null && product.oldPriceRub > product.priceRub) {
                                    Text(
                                        text = formatRub(product.oldPriceRub),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            textDecoration = TextDecoration.LineThrough
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (savingsRub > 0L) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "−${formatRub(savingsRub)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Finish Swatch Selector
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.chooseFinishLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            AnimatedContent(
                                targetState = selectedFinish.name,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "finishLabel"
                            ) { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        FinishSwatchRow(
                            finishes = safeFinishes,
                            selectedFinishId = selectedFinish.id,
                            onSelectFinish = {
                                selectedFinish = it
                                justAdded = false
                            }
                        )
                    }
                }

                // Description
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // Specifications
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.specificationsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpecTile(
                            icon = Icons.Outlined.Straighten,
                            label = strings.dimensionsLabel,
                            value = "${product.widthCm} × ${product.depthCm} × ${product.heightCm} ${strings.unitCm}",
                            modifier = Modifier.weight(1f)
                        )
                        SpecTile(
                            icon = Icons.Outlined.Verified,
                            label = strings.warrantyLabel,
                            value = strings.warrantyValue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.frameLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(product.frameMaterial, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(strings.upholsteryLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(product.upholsteryMaterial, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                // Store Pickup Addresses
                if (storeAddresses.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.summaryPickupFree,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        storeAddresses.forEach { addr ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = addr.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val formatted = addr.formattedAddress()
                                        if (formatted.isNotBlank()) {
                                            Text(
                                                text = formatted,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = if (product.readyForPickupToday) strings.pickupTodayBadge else product.deliveryDays,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Ask Admin about this Product
                OutlinedButton(
                    onClick = onAskAboutProduct,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("ask_about_product_button")
                ) {
                    Text("Спросить администратора об этом товаре")
                }

                // Reviews with Photos
                ProductReviewsSection(
                    reviews = reviews,
                    currentUserId = currentUserId,
                    defaultAuthorName = currentUserName,
                    onEncodePhoto = onEncodeReviewPhoto,
                    onSubmitReview = onSubmitReview,
                    onDeleteReview = onDeleteReview
                )
            }
        }

        // Sticky Bottom Purchase Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatRub(product.priceRub),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selectedFinish.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (justAdded) {
                            onGoToCart()
                        } else {
                            onAddToCart(product, selectedFinish)
                            justAdded = true
                        }
                    },
                    interactionSource = ctaInteraction,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (justAdded) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        contentColor = if (justAdded) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .graphicsLayer {
                            val combined = ctaScale * ctaTactileScale
                            scaleX = combined
                            scaleY = combined
                        }
                        .testTag("detail_add_to_cart_button")
                ) {
                    Icon(
                        imageVector = if (justAdded) Icons.Rounded.Check else Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (justAdded) strings.addedToCartCta else strings.addToCartCta,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

