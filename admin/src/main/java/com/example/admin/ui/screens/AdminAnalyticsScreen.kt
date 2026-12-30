package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.admin.data.model.FirestoreProductEntity
import com.example.admin.data.model.OrderEntity
import com.example.admin.data.model.OrderStatus
import com.example.admin.data.model.PaymentStatus
import com.example.admin.data.model.formatRub
import com.example.admin.ui.components.StilModyBrandHeader
import com.example.admin.ui.viewmodel.UiState
import java.util.Calendar

private enum class AnalyticsRange(val label: String, val days: Int?) {
    TODAY("Сегодня", 1),
    WEEK("7 дней", 7),
    MONTH("30 дней", 30),
    ALL("Всё время", null)
}

private data class TopProductMetric(
    val title: String,
    val units: Long,
    val revenueRub: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAnalyticsScreen(
    ordersState: UiState<List<OrderEntity>>,
    productsState: UiState<List<FirestoreProductEntity>>,
    activePromoCount: Int,
    unreadChatsCount: Int,
    globalPromoEnabled: Boolean = false,
    globalDiscountPercent: Long = 0L,
    globalPromoLabel: String = "",
    discountedProductsCount: Int = 0,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onOpenPromos: () -> Unit,
    onOpenChats: () -> Unit,
    onOpenProducts: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf(AnalyticsRange.MONTH) }
    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val allProducts = (productsState as? UiState.Success)?.data.orEmpty()

    val filteredOrders = remember(allOrders, selectedRange) {
        val days = selectedRange.days ?: return@remember allOrders
        val cal = Calendar.getInstance()
        if (days == 1) {
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
        } else {
            cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
        }
        val startMs = cal.timeInMillis
        allOrders.filter { order ->
            val createdMs = order.createdAt?.toDate()?.time ?: return@filter false
            createdMs >= startMs
        }
    }

    val nonCancelled = remember(filteredOrders) {
        filteredOrders.filter { it.status != OrderStatus.CANCELLED.name }
    }
    val paidRevenue = remember(nonCancelled) {
        nonCancelled.filter { it.paymentStatus == PaymentStatus.PAID.name }.sumOf { it.totalRub }
    }
    val totalOrderValue = remember(nonCancelled) {
        nonCancelled.sumOf { it.totalRub }
    }
    val avgCheck = remember(nonCancelled, totalOrderValue) {
        if (nonCancelled.isEmpty()) 0L else totalOrderValue / nonCancelled.size
    }

    val statusCounts = remember(filteredOrders) {
        OrderStatus.entries.map { st ->
            st to filteredOrders.count { it.status == st.name }
        }
    }

    val topProducts = remember(nonCancelled) {
        val map = linkedMapOf<String, Pair<Long, Long>>()
        nonCancelled.forEach { order ->
            order.items.forEach { line ->
                val key = line.title.ifBlank { line.article.ifBlank { "Товар" } }
                val prev = map[key] ?: (0L to 0L)
                map[key] = (prev.first + line.quantity) to (prev.second + line.unitPriceRub * line.quantity)
            }
        }
        map.entries
            .map { TopProductMetric(it.key, it.value.first, it.value.second) }
            .sortedByDescending { it.revenueRub }
            .take(5)
    }

    val lowStockProducts = remember(allProducts) {
        allProducts.filter { it.stockCount <= 5L }.sortedBy { it.stockCount }
    }
    val outOfStockCount = remember(allProducts) { allProducts.count { it.stockCount <= 0L } }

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
                    StilModyBrandHeader(subtitle = "АНАЛИТИКА И ОПЕРАЦИИ", isAdminBadge = true)
                }

                // Quick actions: Promo codes & Customer chats
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            title = "Промокоды и акции",
                            subtitle = if (globalPromoEnabled && globalDiscountPercent > 0L) {
                                "Акция −$globalDiscountPercent% · Промо: $activePromoCount"
                            } else {
                                "Промо: $activePromoCount · Со скидкой: $discountedProductsCount"
                            },
                            icon = Icons.Outlined.ConfirmationNumber,
                            badgeCount = 0,
                            onClick = onOpenPromos,
                            testTag = "analytics_open_promos_button",
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            title = "Чаты с клиентами",
                            subtitle = if (unreadChatsCount > 0) "Новых: $unreadChatsCount" else "Поддержка",
                            icon = Icons.Outlined.ChatBubbleOutline,
                            badgeCount = unreadChatsCount,
                            onClick = onOpenChats,
                            testTag = "analytics_open_chats_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Store promo & discounted products live summary
                item {
                    val effectiveDiscounted = remember(allProducts, discountedProductsCount) {
                        if (discountedProductsCount > 0) discountedProductsCount
                        else allProducts.count { it.oldPriceRub > it.priceRub && it.priceRub > 0L }
                    }
                    Surface(
                        onClick = onOpenPromos,
                        shape = RoundedCornerShape(18.dp),
                        color = if (globalPromoEnabled) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (globalPromoEnabled) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("analytics_promo_summary_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (globalPromoEnabled) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocalOffer,
                                    contentDescription = null,
                                    tint = if (globalPromoEnabled) MaterialTheme.colorScheme.onTertiary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (globalPromoEnabled) {
                                        globalPromoLabel.trim().ifBlank { "Акция магазина активна" }
                                    } else {
                                        "Акции и скидки на товары"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Товаров со скидкой: $effectiveDiscounted · Промокодов: $activePromoCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (globalPromoEnabled) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (globalPromoEnabled && globalDiscountPercent > 0L) {
                                        "−$globalDiscountPercent%"
                                    } else if (globalPromoEnabled) {
                                        "Вкл"
                                    } else {
                                        "Выкл"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (globalPromoEnabled) MaterialTheme.colorScheme.onTertiary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Period selector
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AnalyticsRange.entries) { range ->
                            FilterChip(
                                selected = selectedRange == range,
                                onClick = { selectedRange = range },
                                label = { Text(range.label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("analytics_range_${range.name.lowercase()}")
                            )
                        }
                    }
                }

                // Revenue hero card
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth().testTag("analytics_revenue_hero")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "ВЫРУЧКА · ${selectedRange.label.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                                )
                            }
                            Text(
                                text = formatRub(totalOrderValue),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnalyticsMiniStat("Оплачено", formatRub(paidRevenue), Modifier.weight(1f))
                                AnalyticsMiniStat("Заказов", "${nonCancelled.size}", Modifier.weight(1f))
                                AnalyticsMiniStat("Ср. чек", formatRub(avgCheck), Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Low stock alert card
                item {
                    Surface(
                        onClick = onOpenProducts,
                        shape = RoundedCornerShape(20.dp),
                        color = if (lowStockProducts.isNotEmpty()) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (lowStockProducts.isNotEmpty()) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("analytics_low_stock_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (lowStockProducts.isNotEmpty()) Icons.Outlined.WarningAmber else Icons.Outlined.Inventory2,
                                        contentDescription = null,
                                        tint = if (lowStockProducts.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Контроль остатков",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (lowStockProducts.isEmpty()) "Норма" else "Дефицит: ${lowStockProducts.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (lowStockProducts.isEmpty()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                                )
                            }
                            if (lowStockProducts.isEmpty()) {
                                Text(
                                    text = "Все товары на складе в достаточном количестве (> 5 шт.).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "Нет в наличии: $outOfStockCount · Мало (1–5 шт.): ${lowStockProducts.size - outOfStockCount}. Нажмите, чтобы открыть склад.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                lowStockProducts.take(4).forEach { prod ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = prod.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (prod.stockCount <= 0L) "Нет в наличии" else "${prod.stockCount} шт.",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Orders by status bar breakdown
                item {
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "Заказы по статусам",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val maxCount = (statusCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                            statusCounts.forEach { (status, count) ->
                                val fraction = count.toFloat() / maxCount.toFloat()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(status.label, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "$count",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction.coerceAtLeast(if (count > 0) 0.04f else 0f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (status == OrderStatus.CANCELLED) MaterialTheme.colorScheme.error
                                                    else MaterialTheme.colorScheme.secondary
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top-selling products
                item {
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
                            Text(
                                text = "Популярные товары",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (topProducts.isEmpty()) {
                                Text(
                                    text = "За выбранный период продаж ещё нет.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val maxRev = (topProducts.maxOfOrNull { it.revenueRub } ?: 1L).coerceAtLeast(1L)
                                topProducts.forEachIndexed { index, item ->
                                    val barFraction = (item.revenueRub.toFloat() / maxRev.toFloat()).coerceIn(0.05f, 1f)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${index + 1}. ${item.title}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "${item.units} шт. · ${formatRub(item.revenueRub)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(barFraction)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(50))
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                    }
                                    if (index < topProducts.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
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
private fun AnalyticsMiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeCount: Int,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (badgeCount > 0) {
                    BadgedBox(
                        badge = {
                            Badge(containerColor = MaterialTheme.colorScheme.error) {
                                Text(badgeCount.toString())
                            }
                        }
                    ) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                } else {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (badgeCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
