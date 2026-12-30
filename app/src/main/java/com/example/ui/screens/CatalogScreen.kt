package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import android.net.Uri
import com.example.R
import com.example.data.model.FurnitureCategory
import com.example.data.model.FurnitureFinish
import com.example.data.model.FurnitureProduct
import com.example.data.model.HeroSliderEntity
import com.example.data.model.SortOption
import com.example.data.model.formatRub
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AnimatedFavoriteButton
import com.example.ui.components.CatalogFilterSheet
import com.example.ui.components.FinishSwatchRow
import com.example.ui.components.FurnitureProductVisual
import com.example.ui.components.HeroSliderBanner
import com.example.ui.components.StilModyBrandHeader
import com.example.ui.components.rememberButtonTactileInteraction
import com.example.ui.components.rememberTactileState
import com.example.ui.components.tactileCardGestures
import com.example.ui.viewmodel.CatalogFilterState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    products: List<FurnitureProduct>,
    filterState: CatalogFilterState,
    favorites: Set<String>,
    promoLabel: String,
    promoDiscountPercent: Long = 0L,
    promoEnabled: Boolean = false,
    sliders: List<HeroSliderEntity> = emptyList(),
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onLoadSliderVideo: suspend (HeroSliderEntity) -> Uri? = { null },
    onSelectCategory: (FurnitureCategory) -> Unit,
    onSelectSubCategory: (String) -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (SortOption) -> Unit,
    onTogglePickupToday: () -> Unit,
    onToggleDiscounted: () -> Unit = {},
    onOpenProduct: (String) -> Unit,
    onSliderOpenCategory: (FurnitureCategory) -> Unit = onSelectCategory,
    onSliderOpenPickupToday: () -> Unit = onTogglePickupToday,
    onSliderOpenDiscounts: () -> Unit = onToggleDiscounted,
    onSliderOpenCatalogAll: () -> Unit = { onSelectCategory(FurnitureCategory.ALL) },
    onSliderApplyPromoAndOpenCart: (String) -> Unit = {},
    onToggleFavorite: (String) -> Unit,
    onQuickAddToCart: (FurnitureProduct, FurnitureFinish) -> Unit,
    allProductsForFilters: List<FurnitureProduct> = products,
    onOpenFavorites: () -> Unit = {},
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onApplyAdvancedFilters: (Boolean, Long?, Long?, Set<String>, Set<String>) -> Unit = { _, _, _, _, _ -> },
    onResetFilters: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showFilterSheet by remember { mutableStateOf(false) }
    var quickPreviewProduct by remember { mutableStateOf<FurnitureProduct?>(null) }

    if (showFilterSheet) {
        CatalogFilterSheet(
            currentFilter = filterState,
            allProducts = allProductsForFilters,
            onDismiss = { showFilterSheet = false },
            onApply = onApplyAdvancedFilters,
            onReset = onResetFilters,
            onSortOptionChange = onSortOptionChange
        )
    }

    quickPreviewProduct?.let { preview ->
        QuickProductPreviewDialog(
            product = preview,
            onDismiss = { quickPreviewProduct = null },
            onAddToCart = { finish ->
                onQuickAddToCart(preview, finish)
                quickPreviewProduct = null
            },
            onOpenFullDetail = {
                val id = preview.id
                quickPreviewProduct = null
                onOpenProduct(id)
            }
        )
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 164.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
        // Editorial Top Header with StilMody Deer Emblem
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    StilModyBrandHeader(subtitle = strings.brandTagline)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.navCatalog,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("catalog_notifications_bell")
                    ) {
                        if (unreadNotificationsCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ) {
                                        Text("$unreadNotificationsCount")
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = strings.notificationsBellDesc,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = strings.notificationsBellDesc,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    val combinedActiveCount = filterState.activeAdvancedCount() +
                        if (filterState.sortOption != SortOption.POPULAR) 1 else 0
                    val (filterSortInteraction, filterSortScale) = rememberButtonTactileInteraction()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (combinedActiveCount > 0) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (combinedActiveCount > 0) {
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = filterSortScale
                                scaleY = filterSortScale
                            }
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = filterSortInteraction,
                                indication = androidx.compose.material3.ripple()
                            ) { showFilterSheet = true }
                            .testTag("catalog_filter_sort_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Фильтр и сортировка",
                                tint = if (combinedActiveCount > 0) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Фильтр",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (combinedActiveCount > 0) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (combinedActiveCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ) {
                                    Text("$combinedActiveCount")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search Field
        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = filterState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = strings.searchPlaceholder,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (filterState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = strings.clearSearchDesc
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input")
            )
        }

        // Dynamic Hero Slider (falls back to editorial banner if no slides published yet)
        if (filterState.searchQuery.isBlank() && filterState.selectedCategory == FurnitureCategory.ALL) {
            if (sliders.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    HeroSliderBanner(
                        sliders = sliders,
                        onLoadSliderVideo = onLoadSliderVideo,
                        onOpenProduct = onOpenProduct,
                        onOpenCategory = onSliderOpenCategory,
                        onOpenPickupToday = onSliderOpenPickupToday,
                        onOpenDiscounts = onSliderOpenDiscounts,
                        onOpenCatalogAll = onSliderOpenCatalogAll,
                        onApplyPromoAndOpenCart = onSliderApplyPromoAndOpenCart
                    )
                }
            } else if (products.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val featured = products.first()
                    HeroShowroomBanner(
                        promoLabel = promoLabel.ifBlank { strings.catalogHeroTag },
                        featuredTitle = featured.title,
                        onExploreClick = { onOpenProduct(featured.id) },
                        onHoldPreview = { quickPreviewProduct = featured }
                    )
                }
            }
        }

        // Global Store Promo Banner when enabled by admin
        val cleanPromoLabel = promoLabel.trim()
        if (promoEnabled && (promoDiscountPercent in 1L..90L || cleanPromoLabel.isNotEmpty())) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_promo_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalOffer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = cleanPromoLabel.ifEmpty {
                                String.format(strings.globalPromoBannerTemplate, promoDiscountPercent)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        if (promoDiscountPercent in 1L..90L) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiary
                            ) {
                                Text(
                                    text = "−$promoDiscountPercent%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Clean section header + dismissible chips when navigated with active filters
        item(span = { GridItemSpan(maxLineSpan) }) {
            val categoryLabelText = when {
                filterState.selectedSubCategory.isNotBlank() ->
                    "${strings.categoryLabel(filterState.selectedCategory)} · ${strings.subCategoryLabel(filterState.selectedSubCategory)}"
                filterState.selectedCategory != FurnitureCategory.ALL ->
                    strings.categoryLabel(filterState.selectedCategory)
                else -> null
            }
            val activeChipsCount = listOfNotNull(
                categoryLabelText,
                strings.discountedChip.takeIf { filterState.onlyDiscounted },
                strings.pickupTodayChip.takeIf { filterState.onlyPickupToday },
                filterState.searchQuery.trim().takeIf { it.isNotBlank() }?.let { "«$it»" }
            ).size

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.sortOptionLabel(filterState.sortOption),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${products.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (activeChipsCount > 0) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (categoryLabelText != null) {
                            item {
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        if (filterState.selectedSubCategory.isNotBlank()) {
                                            onSelectSubCategory("")
                                        } else {
                                            onSelectCategory(FurnitureCategory.ALL)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = categoryLabelText,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = strings.resetFilters,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = InputChipDefaults.inputChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedTrailingIconColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier.testTag("active_catalog_filter_chip")
                                )
                            }
                        }
                        if (filterState.onlyDiscounted) {
                            item {
                                InputChip(
                                    selected = true,
                                    onClick = onToggleDiscounted,
                                    label = {
                                        Text(
                                            text = strings.discountedChip,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = strings.resetFilters,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = InputChipDefaults.inputChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        selectedTrailingIconColor = MaterialTheme.colorScheme.tertiary
                                    ),
                                    modifier = Modifier.testTag("active_discount_filter_chip")
                                )
                            }
                        }
                        if (filterState.onlyPickupToday) {
                            item {
                                InputChip(
                                    selected = true,
                                    onClick = onTogglePickupToday,
                                    label = {
                                        Text(
                                            text = strings.pickupTodayChip,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = strings.resetFilters,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = InputChipDefaults.inputChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedTrailingIconColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier.testTag("active_pickup_filter_chip")
                                )
                            }
                        }
                        if (filterState.searchQuery.isNotBlank()) {
                            item {
                                InputChip(
                                    selected = true,
                                    onClick = { onSearchQueryChange("") },
                                    label = {
                                        Text(
                                            text = "«${filterState.searchQuery.trim()}»",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = strings.clearSearchDesc,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("active_search_filter_chip")
                                )
                            }
                        }
                        if (activeChipsCount > 1) {
                            item {
                                TextButton(
                                    onClick = {
                                        onSearchQueryChange("")
                                        onResetFilters()
                                    },
                                    modifier = Modifier.testTag("catalog_reset_all_filters_chip")
                                ) {
                                    Text(strings.resetFilters)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (products.isEmpty()) {
            val hasActiveFilters = filterState.searchQuery.isNotBlank() ||
                filterState.selectedCategory != FurnitureCategory.ALL ||
                filterState.selectedSubCategory.isNotBlank() ||
                filterState.onlyPickupToday ||
                filterState.onlyDiscounted ||
                filterState.onlyInStock ||
                filterState.minPriceRub != null ||
                filterState.maxPriceRub != null ||
                filterState.selectedMaterials.isNotEmpty() ||
                filterState.selectedColors.isNotEmpty()
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                        .testTag("catalog_empty_state")
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (hasActiveFilters) Icons.Outlined.SearchOff else Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = if (hasActiveFilters) strings.nothingFound else strings.emptyCatalogTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!hasActiveFilters) {
                            Text(
                                text = strings.emptyCatalogSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                if (hasActiveFilters) {
                                    onSearchQueryChange("")
                                    onResetFilters()
                                } else {
                                    onRefresh()
                                }
                            },
                            modifier = Modifier.testTag("catalog_empty_action_button")
                        ) {
                            Text(if (hasActiveFilters) strings.resetFilters else strings.refreshCatalogBtn)
                        }
                    }
                }
            }
        } else {
            itemsIndexed(products, key = { _, p -> p.id }) { _, product ->
                FurnitureProductCard(
                    product = product,
                    isFavorite = favorites.contains(product.id),
                    onClick = { onOpenProduct(product.id) },
                    onLongPressPreview = { quickPreviewProduct = product },
                    onToggleFavorite = { onToggleFavorite(product.id) },
                    onQuickAdd = { selectedFinish -> onQuickAddToCart(product, selectedFinish) }
                )
            }
        }
        }
    }
}

@Composable
private fun HeroShowroomBanner(
    promoLabel: String,
    featuredTitle: String,
    onExploreClick: () -> Unit,
    onHoldPreview: () -> Unit
) {
    val tactile = rememberTactileState(
        hoverScale = 1.015f,
        pressScale = 0.975f,
        baseElevation = 4.dp,
        hoverElevation = 10.dp
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = tactile.elevation,
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(24.dp))
            .tactileCardGestures(
                state = tactile,
                onClick = onExploreClick,
                onLongClick = onHoldPreview
            )
            .testTag("hero_showroom_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF161B17))) {
            AsyncImage(
                model = R.drawable.img_hero_showroom,
                contentDescription = "Коллекция Стиль Моды",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xCC161B17),
                                Color(0x73161B17),
                                Color(0x1A161B17)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFC85A32)
                ) {
                    Text(
                        text = promoLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val strings = LocalAppStrings.current
                    Text(
                        text = strings.catalogHeroTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${strings.moreDetails}: $featuredTitle",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFF3EAD8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFFF3EAD8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FurnitureProductCard(
    product: FurnitureProduct,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongPressPreview: () -> Unit,
    onToggleFavorite: () -> Unit,
    onQuickAdd: (FurnitureFinish) -> Unit
) {
    val strings = LocalAppStrings.current
    val safeFinishes = remember(product.id, product.finishes) {
        product.finishes.ifEmpty {
            listOf(FurnitureFinish("primary", strings.chooseFinishLabel, 0xFFEAE4D8L, product.coverImageData))
        }
    }
    var selectedFinish by remember(product.id, safeFinishes) {
        mutableStateOf(safeFinishes.first())
    }
    val tactile = rememberTactileState()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var justAddedQuick by remember(product.id) { mutableStateOf(false) }
    val (quickAddInteraction, quickAddScale) = rememberButtonTactileInteraction(pressScale = 0.85f, hoverScale = 1.09f)
    val displayedCover = selectedFinish.coverImageData.ifBlank { product.coverImageData }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (tactile.isHovered) 3.dp else 1.dp,
        shadowElevation = tactile.elevation,
        border = BorderStroke(1.dp, tactile.borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .tactileCardGestures(
                state = tactile,
                onClick = onClick,
                onLongClick = onLongPressPreview
            )
            .testTag("product_card_${product.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                FurnitureProductVisual(
                    imageKey = product.imageKey,
                    accentColor = Color(selectedFinish.colorHex),
                    contentDescription = product.title,
                    coverImageData = displayedCover,
                    modifier = Modifier.fillMaxSize()
                )
                val discountPercent = remember(product.priceRub, product.oldPriceRub) {
                    val old = product.oldPriceRub
                    if (old != null && old > product.priceRub && old > 0L) {
                        (((old - product.priceRub) * 100.0) / old.toDouble()).toInt().coerceIn(1, 95)
                    } else 0
                }
                if (discountPercent > 0 || product.badge != null) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        if (discountPercent > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.error,
                                shadowElevation = 2.dp,
                                modifier = Modifier.testTag("discount_badge_${product.id}")
                            ) {
                                Text(
                                    text = "−$discountPercent%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (product.badge != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                            ) {
                                Text(
                                    text = product.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                if (product.mediaCount > 1) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Collections,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${product.mediaCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                AnimatedFavoriteButton(
                    isFavorite = isFavorite,
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                    testTag = "fav_btn_${product.id}"
                )
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val catText = if (product.subCategory.isNotBlank()) {
                        "${strings.categoryLabel(product.category)} · ${strings.subCategoryLabel(product.subCategory)}"
                    } else {
                        strings.categoryLabel(product.category)
                    }
                    Text(
                        text = catText.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = product.rating.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (product.article.isNotBlank()) {
                    Text(
                        text = "${strings.articlePrefix} ${product.article}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = product.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    product.finishes.take(5).forEach { finish ->
                        val isSelected = finish.id == selectedFinish.id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.secondary,
                                            shape = CircleShape
                                        )
                                    } else Modifier
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedFinish = finish
                                }
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(Color(finish.colorHex))
                                    .border(
                                        width = 0.7.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = if (product.readyForPickupToday) strings.pickupTodayBadge else product.deliveryDays,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.readyForPickupToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = formatRub(product.priceRub),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (product.oldPriceRub != null) {
                            Text(
                                text = formatRub(product.oldPriceRub),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val quickBg by animateColorAsState(
                        targetValue = if (justAddedQuick) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        animationSpec = tween(200),
                        label = "quickAddBg"
                    )
                    Surface(
                        shape = CircleShape,
                        color = quickBg,
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                scaleX = quickAddScale
                                scaleY = quickAddScale
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = quickAddInteraction,
                                indication = androidx.compose.material3.ripple()
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickAdd(selectedFinish)
                                justAddedQuick = true
                                scope.launch {
                                    delay(900)
                                    justAddedQuick = false
                                }
                            }
                            .testTag("quick_add_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = justAddedQuick,
                                transitionSpec = { (fadeIn() + scaleIn()) togetherWith (fadeOut() + scaleOut()) },
                                label = "quickAddIcon"
                            ) { added ->
                                Icon(
                                    imageVector = if (added) Icons.Rounded.Check else Icons.Rounded.Add,
                                    contentDescription = "${strings.addBtn} ${product.title}",
                                    tint = if (added) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickProductPreviewDialog(
    product: FurnitureProduct,
    onDismiss: () -> Unit,
    onAddToCart: (FurnitureFinish) -> Unit,
    onOpenFullDetail: () -> Unit
) {
    val strings = LocalAppStrings.current
    val safeFinishes = remember(product.id, product.finishes) {
        product.finishes.ifEmpty {
            listOf(FurnitureFinish("primary", strings.chooseFinishLabel, 0xFFEAE4D8L, product.coverImageData))
        }
    }
    var selectedFinish by remember(product.id, safeFinishes) { mutableStateOf(safeFinishes.first()) }
    val previewCover = selectedFinish.coverImageData.ifBlank { product.coverImageData }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = buildString {
                        append(strings.categoryLabel(product.category).uppercase())
                        if (product.article.isNotBlank()) {
                            append(" · ${strings.articlePrefix} ${product.article}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    FurnitureProductVisual(
                        imageKey = product.imageKey,
                        accentColor = Color(selectedFinish.colorHex),
                        contentDescription = product.title,
                        coverImageData = previewCover,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = product.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRub(product.priceRub),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${product.widthCm}×${product.depthCm}×${product.heightCm} ${strings.unitCm}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${strings.chooseFinishLabel} ${selectedFinish.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    FinishSwatchRow(
                        finishes = safeFinishes,
                        selectedFinishId = selectedFinish.id,
                        onSelectFinish = { selectedFinish = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddToCart(selectedFinish) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("quick_preview_add_${product.id}")
            ) {
                Text(strings.addBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenFullDetail) {
                Text(strings.moreDetails)
            }
        }
    )
}
