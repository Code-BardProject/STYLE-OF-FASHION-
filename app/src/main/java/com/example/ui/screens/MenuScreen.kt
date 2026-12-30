package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FurnitureCategory
import com.example.data.model.FurnitureProduct
import com.example.i18n.LocalAppStrings
import com.example.ui.components.StilModyBrandHeader
import com.example.ui.components.rememberTactileState
import com.example.ui.components.tactileCardGestures

private val menuCategories: List<FurnitureCategory> =
    FurnitureCategory.entries.filter { it != FurnitureCategory.ALL }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MenuScreen(
    products: List<FurnitureProduct>,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onOpenRoom: (FurnitureCategory, String) -> Unit,
    favoritesCount: Int = 0,
    onOpenFavorites: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var activeRoomSheet by remember { mutableStateOf<FurnitureCategory?>(null) }

    val countsByCategory = remember(products) {
        products.groupingBy { it.category }.eachCount()
    }

    val filteredCategories = remember(searchQuery, strings.language) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            menuCategories
        } else {
            menuCategories.filter { cat ->
                val localizedTitle = strings.categoryLabel(cat).lowercase()
                val rawTitle = cat.label.lowercase()
                val matchesSub = cat.subCategories.any { sub ->
                    sub.lowercase().contains(q) || strings.subCategoryLabel(sub).lowercase().contains(q)
                }
                localizedTitle.contains(q) || rawTitle.contains(q) || matchesSub
            }
        }
    }

    activeRoomSheet?.let { room ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val roomProductCount = countsByCategory[room] ?: 0
        ModalBottomSheet(
            onDismissRequest = { activeRoomSheet = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    MenuCategoryCoverVisual(
                        category = room,
                        contentDescription = strings.categoryLabel(room),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x26141916),
                                        Color(0xB8141916)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFD1AE78)
                        ) {
                            Text(
                                text = if (roomProductCount > 0) {
                                    String.format(strings.menuModelsCount, roomProductCount)
                                } else {
                                    strings.menuCollectionBadge
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1A221D),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = strings.categoryLabel(room),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                if (room.subCategories.isNotEmpty()) {
                    Text(
                        text = strings.menuSelectTypeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        room.subCategories.forEach { sub ->
                            val subCount = products.count {
                                it.category == room && it.subCategory.equals(sub, ignoreCase = true)
                            }
                            val label = if (subCount > 0) {
                                "${strings.subCategoryLabel(sub)} ($subCount)"
                            } else {
                                strings.subCategoryLabel(sub)
                            }
                            FilterChip(
                                selected = false,
                                onClick = {
                                    activeRoomSheet = null
                                    onOpenRoom(room, sub)
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("menu_subcat_${room.id}_$sub")
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        activeRoomSheet = null
                        onOpenRoom(room, "")
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("menu_open_all_${room.id}")
                ) {
                    Text(strings.menuAllInRoomBtn, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("menu_rooms_grid")
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StilModyBrandHeader(subtitle = strings.menuHeader)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.menuTitle,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onOpenFavorites,
                            modifier = Modifier.testTag("menu_favorites_button")
                        ) {
                            if (favoritesCount > 0) {
                                BadgedBox(badge = { Badge { Text("$favoritesCount") } }) {
                                    Icon(
                                        imageVector = Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Избранное",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Избранное",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridView,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${menuCategories.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    Text(
                        text = strings.menuSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.menuSearchHint, style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = strings.clearSearchDesc)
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
                        .testTag("menu_search_input")
                )
            }

            if (filteredCategories.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(strings.nothingFound, style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { searchQuery = "" }) {
                                Text(strings.resetFilters)
                            }
                        }
                    }
                }
            } else {
                items(filteredCategories, key = { it.id }) { category ->
                    val roomCount = countsByCategory[category] ?: 0
                    MenuRoomCard(
                        category = category,
                        title = strings.categoryLabel(category),
                        modelCount = roomCount,
                        onClick = {
                            if (category.subCategories.isNotEmpty()) {
                                activeRoomSheet = category
                            } else {
                                onOpenRoom(category, "")
                            }
                        },
                        onQuickOpenAll = { onOpenRoom(category, "") }
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuRoomCard(
    category: FurnitureCategory,
    title: String,
    modelCount: Int,
    onClick: () -> Unit,
    onQuickOpenAll: () -> Unit
) {
    val strings = LocalAppStrings.current
    val tactile = rememberTactileState(
        hoverScale = 1.025f,
        pressScale = 0.96f,
        baseElevation = 2.dp,
        hoverElevation = 8.dp
    )
    val subPreview = remember(category, strings.language) {
        category.subCategories
            .take(2)
            .joinToString(" · ") { strings.subCategoryLabel(it) }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (tactile.isHovered) 3.dp else 1.dp,
        shadowElevation = tactile.elevation,
        border = BorderStroke(1.dp, tactile.borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .tactileCardGestures(
                state = tactile,
                onClick = onClick,
                onLongClick = onQuickOpenAll
            )
            .testTag("menu_room_${category.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                MenuCategoryCoverVisual(
                    category = category,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x14141916),
                                    Color(0x28141916),
                                    Color(0xB8141916)
                                )
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.54f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (modelCount > 0) {
                            String.format(strings.menuModelsCount, modelCount)
                        } else {
                            strings.menuCollectionBadge
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF6F2EA),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onQuickOpenAll() },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xE6FFFDF8),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "${strings.menuExploreArrowDesc}: $title",
                                tint = Color(0xFF1A221D),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (subPreview.isNotBlank()) {
                        val extra = (category.subCategories.size - 2).coerceAtLeast(0)
                        if (extra > 0) "$subPreview +$extra" else subPreview
                    } else {
                        strings.menuCollectionBadge
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MenuCategoryCoverVisual(
    category: FurnitureCategory,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val drawableRes = when (category) {
        FurnitureCategory.HALLWAY -> R.drawable.img_menu_hallway
        FurnitureCategory.BATHROOM -> R.drawable.img_menu_bathroom
        FurnitureCategory.KITCHEN -> R.drawable.img_menu_kitchen
        FurnitureCategory.BEDROOM -> R.drawable.img_menu_bedroom
        FurnitureCategory.KIDS_ROOM -> R.drawable.img_menu_kids
        FurnitureCategory.LIVING_ROOM -> R.drawable.img_hero_showroom
        FurnitureCategory.LOUNGE_HALL -> R.drawable.img_furniture_sofa
        FurnitureCategory.BAR -> R.drawable.img_furniture_table
        FurnitureCategory.MIRRORS,
        FurnitureCategory.LIGHTING,
        FurnitureCategory.STORAGE,
        FurnitureCategory.ALL -> null
    }

    if (drawableRes != null) {
        AsyncImage(
            model = drawableRes,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Canvas(modifier = modifier) {
            when (category) {
                FurnitureCategory.MIRRORS -> drawEditorialMirrorCover()
                FurnitureCategory.LIGHTING -> drawEditorialLightingCover()
                FurnitureCategory.STORAGE -> drawEditorialStorageCover()
                else -> drawEditorialStorageCover()
            }
        }
    }
}

private fun DrawScope.drawEditorialMirrorCover() {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF282E29), Color(0xFF171C18)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x45D1AE78), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.45f),
            radius = size.minDimension * 0.6f
        ),
        center = Offset(size.width * 0.5f, size.height * 0.45f),
        radius = size.minDimension * 0.6f
    )
    val mirrorW = size.width * 0.46f
    val mirrorH = size.height * 0.72f
    val left = (size.width - mirrorW) / 2f
    val top = size.height * 0.14f
    // Arched luxury brass mirror
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFE7DFD0), Color(0xFFA9B2A8), Color(0xFF5A655D))
        ),
        topLeft = Offset(left, top),
        size = Size(mirrorW, mirrorH),
        cornerRadius = CornerRadius(mirrorW * 0.5f, mirrorW * 0.5f)
    )
    drawRoundRect(
        color = Color(0xFFD1AE78),
        topLeft = Offset(left, top),
        size = Size(mirrorW, mirrorH),
        cornerRadius = CornerRadius(mirrorW * 0.5f, mirrorW * 0.5f),
        style = Stroke(width = 6f)
    )
    // Soft diagonal reflection highlight
    drawLine(
        color = Color.White.copy(alpha = 0.42f),
        start = Offset(left + mirrorW * 0.22f, top + mirrorH * 0.28f),
        end = Offset(left + mirrorW * 0.62f, top + mirrorH * 0.10f),
        strokeWidth = 7f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawEditorialLightingCover() {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF211C17), Color(0xFF141815)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    val cx = size.width * 0.52f
    val bulbY = size.height * 0.36f
    // Warm architectural halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x99FFE4A8), Color(0x33D1AE78), Color.Transparent),
            center = Offset(cx, bulbY),
            radius = size.minDimension * 0.65f
        ),
        center = Offset(cx, bulbY),
        radius = size.minDimension * 0.65f
    )
    // Arc stem
    val stem = Path().apply {
        moveTo(size.width * 0.24f, size.height * 0.90f)
        quadraticTo(size.width * 0.22f, size.height * 0.14f, cx, bulbY)
    }
    drawPath(
        path = stem,
        color = Color(0xFFD1AE78),
        style = Stroke(width = 7f, cap = StrokeCap.Round)
    )
    // Travertine plinth base
    drawRoundRect(
        color = Color(0xFFD8CEBE),
        topLeft = Offset(size.width * 0.16f, size.height * 0.82f),
        size = Size(size.width * 0.20f, size.height * 0.10f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    // Glowing alabaster shade
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFF6E3B8)),
            center = Offset(cx, bulbY),
            radius = size.minDimension * 0.16f
        ),
        center = Offset(cx, bulbY),
        radius = size.minDimension * 0.15f
    )
}

private fun DrawScope.drawEditorialStorageCover() {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFE7DFD0), Color(0xFFCBBBA4)),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    val w = size.width * 0.72f
    val h = size.height * 0.36f
    val left = (size.width - w) / 2f
    val top = size.height * 0.44f
    // Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.14f),
        topLeft = Offset(left - 8f, top + h * 0.88f),
        size = Size(w + 16f, h * 0.25f)
    )
    // Brass legs
    listOf(0.14f, 0.86f).forEach { f ->
        val x = left + w * f
        drawLine(
            color = Color(0xFFB8925A),
            start = Offset(x, top + h * 0.78f),
            end = Offset(x, top + h * 1.05f),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
    }
    // Walnut slatted credenza
    drawRoundRect(
        color = Color(0xFF5D402C),
        topLeft = Offset(left, top),
        size = Size(w, h * 0.80f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    for (i in 1..11) {
        val x = left + (w / 12f) * i
        drawLine(
            color = Color(0xFF3E291B),
            start = Offset(x, top + 6f),
            end = Offset(x, top + h * 0.74f),
            strokeWidth = 2.5f
        )
    }
    // Sculptural ceramic vessel on top
    drawRoundRect(
        color = Color(0xFFF6F2EA),
        topLeft = Offset(left + w * 0.16f, top - h * 0.45f),
        size = Size(w * 0.14f, h * 0.45f),
        cornerRadius = CornerRadius(24f, 24f)
    )
}
