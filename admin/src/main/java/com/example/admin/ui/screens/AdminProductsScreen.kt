package com.example.admin.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.admin.data.model.FirestoreProductEntity
import com.example.admin.data.model.FurnitureCategory
import com.example.admin.data.model.ProductColorVariant
import com.example.admin.data.model.formatRub
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.media.AdminMediaDraft
import com.example.admin.media.AdminMediaProcessor
import com.example.admin.ui.components.AdminVideoPlayerDialog
import com.example.admin.ui.components.FurnitureProductVisual
import com.example.admin.ui.components.StilModyBrandHeader
import com.example.admin.ui.components.adminTactileCardGestures
import com.example.admin.ui.components.decodeCoilImageModel
import com.example.admin.ui.components.rememberAdminButtonTactile
import com.example.admin.ui.components.rememberAdminTactileState
import com.example.admin.ui.viewmodel.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductsScreen(
    productsState: UiState<List<FirestoreProductEntity>>,
    editingMedia: List<AdminMediaDraft>,
    isLoadingMedia: Boolean,
    isBusy: Boolean,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onPrepareMedia: (String?) -> Unit,
    onSaveProduct: (
        existingId: String?, title: String, subtitle: String, article: String, category: String,
        subCategory: String, priceRub: Long, oldPriceRub: Long, widthCm: Long, depthCm: Long, heightCm: Long,
        frameMaterial: String, upholsteryMaterial: String, badge: String, imageKey: String,
        finishName: String, finishHex: Long, colorVariants: List<ProductColorVariant>,
        pickupToday: Boolean, deliveryDays: String, description: String, published: Boolean,
        mediaDrafts: List<AdminMediaDraft>
    ) -> Unit,
    onSaveProductWithStock: ((
        existingId: String?, title: String, subtitle: String, article: String, category: String,
        subCategory: String, priceRub: Long, oldPriceRub: Long, widthCm: Long, depthCm: Long, heightCm: Long,
        frameMaterial: String, upholsteryMaterial: String, badge: String, imageKey: String,
        finishName: String, finishHex: Long, colorVariants: List<ProductColorVariant>,
        pickupToday: Boolean, deliveryDays: String, description: String, published: Boolean,
        mediaDrafts: List<AdminMediaDraft>, stockCount: Long
    ) -> Unit)? = null,
    onTogglePublished: (FirestoreProductEntity) -> Unit,
    onDuplicateProduct: (FirestoreProductEntity) -> Unit = {},
    onUpdateStock: (productId: String, newStockCount: Long) -> Unit = { _, _ -> },
    onDeleteProduct: (String) -> Unit,
    onLoadPlayableVideo: suspend (String?, AdminMediaDraft) -> Uri? = { _, _ -> null },
    onMediaWarning: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAdminStrings.current
    var editingProduct by remember { mutableStateOf<FirestoreProductEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var quickActionProduct by remember { mutableStateOf<FirestoreProductEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(FurnitureCategory.ALL) }
    var stockFilter by remember { mutableStateOf(0) } // 0=Все, 1=Мало(<=5), 2=Нет(0)

    if (showCreateDialog || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            initialMedia = editingMedia,
            isLoadingMedia = isLoadingMedia,
            onLoadPlayableVideo = onLoadPlayableVideo,
            onMediaWarning = onMediaWarning,
            onDismiss = {
                showCreateDialog = false
                editingProduct = null
                onPrepareMedia(null)
            },
            onSave = { id, title, sub, article, cat, subCat, price, oldPrice, w, d, h, frame, uph, badge, imgKey, finName, finHex, variants, pickup, days, desc, pub, mediaDrafts, stock ->
                if (onSaveProductWithStock != null) {
                    onSaveProductWithStock(id, title, sub, article, cat, subCat, price, oldPrice, w, d, h, frame, uph, badge, imgKey, finName, finHex, variants, pickup, days, desc, pub, mediaDrafts, stock)
                } else {
                    onSaveProduct(id, title, sub, article, cat, subCat, price, oldPrice, w, d, h, frame, uph, badge, imgKey, finName, finHex, variants, pickup, days, desc, pub, mediaDrafts)
                }
                showCreateDialog = false
                editingProduct = null
                onPrepareMedia(null)
            }
        )
    }

    quickActionProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { quickActionProduct = null },
            title = { Text(target.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val skuSuffix = if (target.article.isNotBlank()) " · ${strings.articlePrefix}: ${target.article}" else ""
                    Text(
                        text = "${strings.categoryLabel(FurnitureCategory.safeParse(target.category))} · ${formatRub(target.priceRub)}$skuSuffix",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    OutlinedButton(
                        onClick = {
                            quickActionProduct = null
                            onPrepareMedia(target.id)
                            editingProduct = target
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.editBtn)
                    }
                    OutlinedButton(
                        onClick = {
                            quickActionProduct = null
                            onDuplicateProduct(target)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("quick_action_duplicate_${target.id}")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.duplicateBtn)
                    }
                    OutlinedButton(
                        onClick = {
                            quickActionProduct = null
                            onTogglePublished(target)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = if (target.published) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (target.published) strings.hideBtn else strings.publishBtn)
                    }
                    TextButton(
                        onClick = {
                            quickActionProduct = null
                            pendingDeleteId = target.id
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.deleteBtn, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { quickActionProduct = null }) { Text(strings.closeBtn) }
            }
        )
    }

    if (pendingDeleteId != null) {
        val targetTitle = (productsState as? UiState.Success)?.data
            ?.firstOrNull { it.id == pendingDeleteId }
            ?.title.orEmpty()
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(strings.confirmDeleteProductTitle) },
            text = { Text(String.format(strings.confirmDeleteProductBody, targetTitle)) },
            confirmButton = {
                Button(onClick = {
                    pendingDeleteId?.let(onDeleteProduct)
                    pendingDeleteId = null
                }) { Text(strings.deleteBtn) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text(strings.cancel) }
            }
        )
    }

    val (addBtnSource, addBtnScale) = rememberAdminButtonTactile()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            item {
                StilModyBrandHeader(subtitle = strings.productsHeaderLabel, isAdminBadge = true)
            }

            item {
                val allList = (productsState as? UiState.Success)?.data.orEmpty()
                val pubCount = allList.count { it.published }
                val draftCount = allList.count { !it.published }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.82f)
                                    )
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "ВИТРИНА «СТИЛЬ МОДЫ»",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = if (draftCount > 0) {
                                        "Опубликовано: $pubCount · Черновиков: $draftCount"
                                    } else {
                                        "В каталоге: ${allList.size} товаров"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onPrepareMedia(null)
                                showCreateDialog = true
                            },
                            interactionSource = addBtnSource,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .hoverable(addBtnSource)
                                .graphicsLayer { scaleX = addBtnScale; scaleY = addBtnScale }
                                .testTag("admin_add_product_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.editorNewTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            when (productsState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = productsState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val items = productsState.data
                    if (items.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(strings.noProductsFound, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = strings.emptyProductsDesc,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        val publishedCount = items.count { it.published }
                        val withMediaCount = items.count { it.mediaCount > 0L || it.coverImageData.isNotBlank() }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CatalogKpiTile(
                                    label = strings.ordersTotalLabel,
                                    value = "${items.size}",
                                    icon = Icons.Outlined.Inventory2,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                CatalogKpiTile(
                                    label = strings.statusPublished,
                                    value = "$publishedCount",
                                    icon = Icons.Outlined.Visibility,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                CatalogKpiTile(
                                    label = strings.kpiMediaLabel,
                                    value = "$withMediaCount",
                                    icon = Icons.Outlined.Collections,
                                    accentColor = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(strings.searchProductsHint) },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotBlank()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Outlined.Close, contentDescription = strings.closeBtn)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_product_search")
                            )
                        }

                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(FurnitureCategory.entries) { cat ->
                                    val active = selectedCategory == cat
                                    val (chipSource, chipScale) = rememberAdminButtonTactile(pressScale = 0.94f, hoverScale = 1.03f)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                                        border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .hoverable(chipSource)
                                            .graphicsLayer { scaleX = chipScale; scaleY = chipScale }
                                            .clip(RoundedCornerShape(50))
                                            .clickable(interactionSource = chipSource, indication = androidx.compose.material3.ripple()) {
                                                selectedCategory = cat
                                            }
                                    ) {
                                        Text(
                                            text = strings.categoryLabel(cat),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            val lowCount = items.count { it.stockCount in 1L..5L }
                            val outCount = items.count { it.stockCount <= 0L }
                            val discountedCount = items.count { it.oldPriceRub > it.priceRub && it.priceRub > 0L }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val tabs = listOf(
                                    0 to "Все (${items.size})",
                                    3 to "Со скидкой ($discountedCount)",
                                    1 to "Мало (${lowCount + outCount})",
                                    2 to "Нет в наличии ($outCount)"
                                )
                                items(tabs, key = { it.first }) { (idx, label) ->
                                    val active = stockFilter == idx
                                    val isPromoChip = idx == 3
                                    val chipBg = when {
                                        active && isPromoChip -> MaterialTheme.colorScheme.tertiaryContainer
                                        active -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                    val chipBorder = when {
                                        active && isPromoChip -> MaterialTheme.colorScheme.tertiary
                                        active -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                    val chipText = when {
                                        active && isPromoChip -> MaterialTheme.colorScheme.onTertiaryContainer
                                        active -> MaterialTheme.colorScheme.onErrorContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = chipBg,
                                        border = BorderStroke(1.dp, chipBorder),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(50))
                                            .clickable { stockFilter = idx }
                                            .testTag("admin_stock_filter_$idx")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = chipText,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }

                        val filtered = items.filter { product ->
                            val matchesCat = selectedCategory == FurnitureCategory.ALL || product.category == selectedCategory.name
                            val matchesStock = when (stockFilter) {
                                1 -> product.stockCount <= 5L
                                2 -> product.stockCount <= 0L
                                3 -> product.oldPriceRub > product.priceRub && product.priceRub > 0L
                                else -> true
                            }
                            val q = searchQuery.trim()
                            val matchesQuery = q.isEmpty() ||
                                product.title.contains(q, ignoreCase = true) ||
                                product.article.contains(q, ignoreCase = true) ||
                                product.subtitle.contains(q, ignoreCase = true) ||
                                product.frameMaterial.contains(q, ignoreCase = true) ||
                                product.finishName.contains(q, ignoreCase = true)
                            matchesCat && matchesStock && matchesQuery
                        }

                        if (filtered.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = strings.noProductsFound,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        TextButton(
                                            onClick = {
                                                searchQuery = ""
                                                selectedCategory = FurnitureCategory.ALL
                                                stockFilter = 0
                                            },
                                            modifier = Modifier.testTag("admin_reset_product_filters")
                                        ) {
                                            Text("Сбросить фильтры")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { item ->
                                AdminProductCard(
                                    product = item,
                                    onEdit = {
                                        onPrepareMedia(item.id)
                                        editingProduct = item
                                    },
                                    onLongClick = { quickActionProduct = item },
                                    onDuplicate = { onDuplicateProduct(item) },
                                    onTogglePublished = { onTogglePublished(item) },
                                    onUpdateStock = { newCount -> onUpdateStock(item.id, newCount) },
                                    onDelete = { pendingDeleteId = item.id }
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CatalogKpiTile(
    label: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminProductCard(
    product: FirestoreProductEntity,
    onEdit: () -> Unit,
    onLongClick: () -> Unit,
    onDuplicate: () -> Unit,
    onTogglePublished: () -> Unit,
    onUpdateStock: (Long) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAdminStrings.current
    val tactile = rememberAdminTactileState()
    val firstVariantCover = product.colorVariants.firstOrNull { it.coverImageData.isNotBlank() }?.coverImageData
    val previewCover = product.coverImageData.ifBlank { firstVariantCover.orEmpty() }
    val catLabel = strings.categoryLabel(FurnitureCategory.safeParse(product.category))
    val subLabel = product.subCategory.takeIf { it.isNotBlank() }?.let { strings.subCategoryLabel(it) }.orEmpty()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (tactile.isHovered) 3.dp else 1.dp,
        shadowElevation = tactile.elevation,
        border = BorderStroke(if (tactile.isHovered || tactile.isPressed) 1.5.dp else 1.dp, tactile.borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .adminTactileCardGestures(
                state = tactile,
                onClick = onEdit,
                onLongClick = onLongClick
            )
            .testTag("admin_product_${product.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Box(modifier = Modifier.size(84.dp).clip(RoundedCornerShape(16.dp))) {
                    FurnitureProductVisual(
                        imageKey = product.imageKey,
                        accentColor = Color(product.finishHex),
                        contentDescription = product.title,
                        coverImageData = previewCover,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (product.mediaCount > 0L) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp)
                        ) {
                            Text(
                                text = "${product.mediaCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = product.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (product.article.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = product.article,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = if (subLabel.isNotBlank()) "$catLabel · $subLabel" else catLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatRub(product.priceRub),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (product.oldPriceRub > product.priceRub && product.priceRub > 0L) {
                            val pct = (((product.oldPriceRub - product.priceRub) * 100L) / product.oldPriceRub).coerceIn(1L, 99L)
                            Text(
                                text = formatRub(product.oldPriceRub),
                                style = MaterialTheme.typography.labelSmall,
                                textDecoration = TextDecoration.LineThrough,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiary
                            ) {
                                Text(
                                    text = "−$pct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (product.colorVariants.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            product.colorVariants.take(6).forEach { variant ->
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(Color(variant.colorHex))
                                        .border(0.8.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                            }
                            Text(
                                text = "${product.colorVariants.size} ${strings.colorsShortSuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Stock control row with low-stock warning and quick - / + stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isOut = product.stockCount <= 0L
                val isLow = product.stockCount in 1L..5L
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isOut -> MaterialTheme.colorScheme.errorContainer
                        isLow -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        if (isOut || isLow) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = if (isOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = when {
                                isOut -> "Нет в наличии"
                                isLow -> "Мало: ${product.stockCount} шт."
                                else -> "Остаток: ${product.stockCount} шт."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isOut -> MaterialTheme.colorScheme.onErrorContainer
                                isLow -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        enabled = product.stockCount > 0L,
                        onClick = { onUpdateStock((product.stockCount - 1L).coerceAtLeast(0L)) },
                        modifier = Modifier.testTag("stock_dec_${product.id}")
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Уменьшить остаток")
                    }
                    Text(
                        text = "${product.stockCount}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { onUpdateStock((product.stockCount + 1L).coerceAtMost(100000L)) },
                        modifier = Modifier.testTag("stock_inc_${product.id}")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Увеличить остаток")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (product.published) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = if (product.published) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (product.published) strings.statusPublished else strings.statusHidden,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (product.published) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(checked = product.published, onCheckedChange = { onTogglePublished() })
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDuplicate) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = strings.duplicateBtn, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = strings.editBtn, tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.deleteBtn, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (!product.published) {
                Button(
                    onClick = onTogglePublished,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("publish_product_card_${product.id}")
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.publishProductBtn, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


