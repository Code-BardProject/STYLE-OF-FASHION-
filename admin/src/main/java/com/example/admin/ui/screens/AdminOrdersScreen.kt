package com.example.admin.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.admin.data.model.FulfillmentType
import com.example.admin.data.model.OrderEntity
import com.example.admin.data.model.OrderStatus
import com.example.admin.data.model.PaymentMethod
import com.example.admin.data.model.PaymentStatus
import com.example.admin.data.model.formatRub
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.ui.components.StilModyBrandHeader
import com.example.admin.ui.components.adminTactileCardGestures
import com.example.admin.ui.components.rememberAdminButtonTactile
import com.example.admin.ui.components.rememberAdminTactileState
import com.example.admin.ui.viewmodel.AdminRevenueMetrics
import com.example.admin.ui.viewmodel.UiState

private enum class AdminOrderFilter {
    ALL, ACTIVE, PREPARING, PICKUP, DELIVERED, PAID
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrdersScreen(
    ordersState: UiState<List<OrderEntity>>,
    metrics: AdminRevenueMetrics,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onUpdateOrderStatus: (orderId: String, status: OrderStatus, paymentStatus: PaymentStatus?) -> Unit,
    onDeleteOrder: (orderId: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAdminStrings.current
    var selectedFilter by remember { mutableStateOf(AdminOrderFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var editingOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var deletingOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var inspectedOrderKey by remember { mutableStateOf<String?>(null) }

    editingOrder?.let { targetOrder ->
        AdminOrderStatusDialog(
            order = targetOrder,
            onDismiss = { editingOrder = null },
            onSave = { newStatus, newPayment ->
                onUpdateOrderStatus(targetOrder.id, newStatus, newPayment)
                editingOrder = null
            }
        )
    }

    deletingOrder?.let { targetOrder ->
        AlertDialog(
            onDismissRequest = { deletingOrder = null },
            title = { Text("Удалить заказ?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Заказ ${targetOrder.orderNumber} (${targetOrder.recipientName}, ${formatRub(targetOrder.totalRub)}) будет удалён без возможности восстановления."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteOrder(targetOrder.id)
                        if (inspectedOrderKey == targetOrder.id.ifBlank { targetOrder.orderNumber }) {
                            inspectedOrderKey = null
                        }
                        deletingOrder = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_order_btn")
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingOrder = null }) {
                    Text("Отмена")
                }
            }
        )
    }

    val liveOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val inspectedOrder = remember(inspectedOrderKey, liveOrders) {
        if (inspectedOrderKey == null) null
        else liveOrders.firstOrNull { it.id.ifBlank { it.orderNumber } == inspectedOrderKey }
    }

    if (inspectedOrder != null) {
        BackHandler { inspectedOrderKey = null }
        AdminOrderDetailView(
            order = inspectedOrder,
            onBack = { inspectedOrderKey = null },
            onUpdateOrderStatus = onUpdateOrderStatus,
            onOpenStatusDialog = { editingOrder = inspectedOrder },
            onDeleteClick = { deletingOrder = inspectedOrder },
            modifier = modifier
        )
        return
    }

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
                StilModyBrandHeader(subtitle = strings.ordersHeaderLabel, isAdminBadge = true)
            }

            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth().testTag("admin_revenue_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                                    )
                                )
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = strings.revenueLabel.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${strings.ordersTotalLabel} ${metrics.totalOrdersCount} · ${strings.filterProcessing}: ${metrics.activeOrdersCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Text(
                                text = formatRub(metrics.totalTransferredRub),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RevenueMiniBox(
                                    label = strings.paymentSbpLabel,
                                    value = formatRub(metrics.paidSbpRub),
                                    modifier = Modifier.weight(1f)
                                )
                                RevenueMiniBox(
                                    label = strings.paymentOnlineLabel,
                                    value = formatRub(metrics.paidOnlineRub),
                                    modifier = Modifier.weight(1f)
                                )
                                RevenueMiniBox(
                                    label = strings.paymentOnReceiptLabel,
                                    value = formatRub(metrics.pendingOnReceiptRub),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Номер, имя, телефон, код или город...") },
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
                    modifier = Modifier.fillMaxWidth().testTag("admin_order_search")
                )
            }

            item {
                val filterCounts = remember(liveOrders) {
                    mapOf(
                        AdminOrderFilter.ALL to liveOrders.size,
                        AdminOrderFilter.ACTIVE to liveOrders.count { it.status != OrderStatus.DELIVERED.name && it.status != OrderStatus.CANCELLED.name },
                        AdminOrderFilter.PREPARING to liveOrders.count { it.status == OrderStatus.PREPARING.name },
                        AdminOrderFilter.PICKUP to liveOrders.count { it.fulfillmentType == FulfillmentType.PICKUP.name },
                        AdminOrderFilter.DELIVERED to liveOrders.count { it.status == OrderStatus.DELIVERED.name },
                        AdminOrderFilter.PAID to liveOrders.count { it.paymentStatus == PaymentStatus.PAID.name }
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AdminOrderFilter.entries) { filter ->
                        val active = selectedFilter == filter
                        val baseLabel = when (filter) {
                            AdminOrderFilter.ALL -> strings.filterAll
                            AdminOrderFilter.ACTIVE -> strings.filterProcessing
                            AdminOrderFilter.PREPARING -> strings.orderStatusLabel(OrderStatus.PREPARING)
                            AdminOrderFilter.PICKUP -> strings.fulfillmentLabel(FulfillmentType.PICKUP)
                            AdminOrderFilter.DELIVERED -> strings.orderStatusLabel(OrderStatus.DELIVERED)
                            AdminOrderFilter.PAID -> strings.paymentStatusLabel(PaymentStatus.PAID)
                        }
                        val count = filterCounts[filter] ?: 0
                        val filterLabel = if (ordersState is UiState.Success) "$baseLabel ($count)" else baseLabel
                        val (chipSource, chipScale) = rememberAdminButtonTactile(pressScale = 0.94f, hoverScale = 1.03f)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                            border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .hoverable(chipSource)
                                .graphicsLayer { scaleX = chipScale; scaleY = chipScale }
                                .clip(RoundedCornerShape(50))
                                .clickable(interactionSource = chipSource, indication = androidx.compose.material3.ripple()) {
                                    selectedFilter = filter
                                }
                                .testTag("admin_order_filter_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = filterLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            when (ordersState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = ordersState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                is UiState.Success -> {
                    val q = searchQuery.trim()
                    val filtered = ordersState.data.filter { order ->
                        val matchesTab = when (selectedFilter) {
                            AdminOrderFilter.ALL -> true
                            AdminOrderFilter.ACTIVE -> order.status != OrderStatus.DELIVERED.name && order.status != OrderStatus.CANCELLED.name
                            AdminOrderFilter.PREPARING -> order.status == OrderStatus.PREPARING.name
                            AdminOrderFilter.PICKUP -> order.fulfillmentType == FulfillmentType.PICKUP.name
                            AdminOrderFilter.DELIVERED -> order.status == OrderStatus.DELIVERED.name
                            AdminOrderFilter.PAID -> order.paymentStatus == PaymentStatus.PAID.name
                        }
                        val matchesQuery = q.isEmpty() ||
                            order.orderNumber.contains(q, ignoreCase = true) ||
                            order.recipientName.contains(q, ignoreCase = true) ||
                            order.recipientPhone.contains(q, ignoreCase = true) ||
                            order.recipientEmail.contains(q, ignoreCase = true) ||
                            order.pickupCode.contains(q, ignoreCase = true) ||
                            order.city.contains(q, ignoreCase = true) ||
                            order.region.contains(q, ignoreCase = true) ||
                            order.street.contains(q, ignoreCase = true) ||
                            order.deliveryAddress.contains(q, ignoreCase = true)
                        matchesTab && matchesQuery
                    }
                    if (filtered.isEmpty()) {
                        item {
                            val hasFilters = searchQuery.isNotBlank() || selectedFilter != AdminOrderFilter.ALL
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = strings.noOrdersInFilter,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (hasFilters) {
                                        TextButton(
                                            onClick = {
                                                searchQuery = ""
                                                selectedFilter = AdminOrderFilter.ALL
                                            },
                                            modifier = Modifier.testTag("admin_reset_order_filters")
                                        ) {
                                            Text("Сбросить фильтры")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(filtered, key = { it.id.ifBlank { it.orderNumber } }) { order ->
                            AdminOrderCard(
                                order = order,
                                onOpenDetail = { inspectedOrderKey = order.id.ifBlank { order.orderNumber } },
                                onOpenStatusDialog = { editingOrder = order },
                                onDeleteClick = { deletingOrder = order }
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
private fun RevenueMiniBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

private fun formatFullOrderAddress(order: OrderEntity): String {
    val parts = buildList {
        if (order.country.isNotBlank()) add(order.country)
        if (order.region.isNotBlank()) add(order.region)
        if (order.city.isNotBlank()) add(order.city)
        if (order.village.isNotBlank()) add(order.village)
        if (order.street.isNotBlank()) add(order.street)
        val house = buildString {
            if (order.houseNumber.isNotBlank()) append("д. ${order.houseNumber}")
            if (order.houseDrop.isNotBlank()) append("/${order.houseDrop}")
        }
        if (house.isNotBlank()) add(house)
        if (order.building.isNotBlank()) add("зд. ${order.building}")
        if (order.floor.isNotBlank()) add("эт. ${order.floor}")
        if (order.apartment.isNotBlank()) add("кв. ${order.apartment}")
    }
    return if (parts.isNotEmpty()) parts.joinToString(", ") else order.deliveryAddress
}

@Composable
private fun AdminOrderCard(
    order: OrderEntity,
    onOpenDetail: () -> Unit,
    onOpenStatusDialog: () -> Unit,
    onDeleteClick: () -> Unit = {}
) {
    val strings = LocalAdminStrings.current
    val status = OrderStatus.safeParse(order.status)
    val payStatus = PaymentStatus.safeParse(order.paymentStatus)
    val payMethod = PaymentMethod.entries.firstOrNull { it.name == order.paymentMethod }
    val payLabel = if (payMethod != null) strings.paymentMethodLabel(payMethod) else order.paymentMethod
    val isPickup = order.fulfillmentType == FulfillmentType.PICKUP.name
    val cardNote = if (order.cardLast4.isNotBlank()) " (${order.cardBrand} •••• ${order.cardLast4})" else ""
    val formattedAddress = formatFullOrderAddress(order)

    val statusAccentColor = when (status) {
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error
        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.primary
        OrderStatus.READY_FOR_PICKUP -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.secondary
    }

    val tactile = rememberAdminTactileState()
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
                onClick = onOpenDetail,
                onLongClick = onOpenStatusDialog
            )
            .testTag("admin_order_${order.orderNumber}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusAccentColor)
                        )
                        Text(
                            text = order.orderNumber,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatRub(order.totalRub),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = "${order.recipientName} · ${order.recipientPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (order.recipientEmail.isNotBlank()) {
                        Text(
                            text = order.recipientEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when (status) {
                            OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
                            OrderStatus.DELIVERED -> MaterialTheme.colorScheme.primaryContainer
                            OrderStatus.READY_FOR_PICKUP -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = strings.orderStatusLabel(status),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = when (status) {
                                OrderStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
                                OrderStatus.DELIVERED -> MaterialTheme.colorScheme.onPrimaryContainer
                                OrderStatus.READY_FOR_PICKUP -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_order_${order.orderNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Удалить заказ",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (isPickup) Icons.Outlined.Storefront else Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isPickup) {
                                "${strings.fulfillmentLabel(FulfillmentType.PICKUP)}: ${order.pickupShowroomName} · ${strings.pickupCodeLabel}: ${order.pickupCode}"
                            } else {
                                "${strings.deliveryAddressLabel}: ${formattedAddress.ifBlank { "—" }}"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (order.paymentMethod == PaymentMethod.SBP.name || order.paymentMethod == PaymentMethod.IDRAM.name) {
                                Icons.Outlined.QrCode2
                            } else {
                                Icons.Outlined.CreditCard
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "$payLabel$cardNote · ${strings.paymentStatusLabel(payStatus)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (payStatus == PaymentStatus.PAID) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            order.items.take(2).forEach { line ->
                val skuText = if (line.article.isNotBlank()) " [${line.article}]" else ""
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "${line.title}$skuText (${line.selectedFinish}) × ${line.quantity}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(formatRub(line.unitPriceRub * line.quantity), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
            if (order.items.size > 2) {
                Text(
                    text = "+ ${order.items.size - 2}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.tapToViewOrderHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onOpenStatusDialog,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("edit_status_dialog_${order.orderNumber}")
                ) {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.changeStatusLabel.removeSuffix(":"))
                }
            }
        }
    }
}

@Composable
private fun AdminOrderDetailView(
    order: OrderEntity,
    onBack: () -> Unit,
    onUpdateOrderStatus: (orderId: String, status: OrderStatus, paymentStatus: PaymentStatus?) -> Unit,
    onOpenStatusDialog: () -> Unit,
    onDeleteClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAdminStrings.current
    val status = OrderStatus.safeParse(order.status)
    val payStatus = PaymentStatus.safeParse(order.paymentStatus)
    val payMethod = PaymentMethod.entries.firstOrNull { it.name == order.paymentMethod }
    val payLabel = if (payMethod != null) strings.paymentMethodLabel(payMethod) else order.paymentMethod
    val isPickup = order.fulfillmentType == FulfillmentType.PICKUP.name
    val pipelineStages = remember(isPickup) {
        if (isPickup) {
            listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP, OrderStatus.DELIVERED)
        } else {
            listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.IN_TRANSIT, OrderStatus.DELIVERED)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_order_detail_back")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backToOrders)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = String.format(strings.orderDetailsTitle, order.orderNumber),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${strings.orderStatusLabel(status)} · ${formatRub(order.totalRub)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                OutlinedButton(onClick = onOpenStatusDialog, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.editBtn)
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_order_detail_${order.orderNumber}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Удалить заказ",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (status != OrderStatus.CANCELLED) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(14.dp)) {
                        AdminOrderStageProgress(stages = pipelineStages, currentStatus = status)
                    }
                }
            }

            // Full customer info & all structured address fields!
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.customerDetailsSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    DetailInfoRow(Icons.Outlined.Person, strings.customerLabel, order.recipientName)
                    DetailInfoRow(Icons.Outlined.Phone, strings.phoneLabel, order.recipientPhone)
                    DetailInfoRow(Icons.Outlined.Email, strings.emailLabel, order.recipientEmail.ifBlank { "—" })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (isPickup) {
                        DetailInfoRow(Icons.Outlined.Storefront, strings.pickupShowroomLabel, order.pickupShowroomName.ifBlank { "—" })
                        DetailInfoRow(Icons.Outlined.QrCode2, strings.pickupCodeLabel, order.pickupCode.ifBlank { "—" })
                    } else {
                        DetailInfoRow(Icons.Outlined.LocationOn, strings.deliveryAddressLabel, formatFullOrderAddress(order).ifBlank { "—" })
                        if (order.country.isNotBlank()) DetailKeyValue(strings.fieldCountry, order.country)
                        if (order.region.isNotBlank()) DetailKeyValue(strings.fieldRegion, order.region)
                        if (order.city.isNotBlank()) DetailKeyValue(strings.fieldCity, order.city)
                        if (order.village.isNotBlank()) DetailKeyValue(strings.fieldVillage, order.village)
                        if (order.street.isNotBlank()) DetailKeyValue(strings.fieldStreet, order.street)
                        if (order.houseNumber.isNotBlank()) DetailKeyValue(strings.fieldHouse, order.houseNumber)
                        if (order.houseDrop.isNotBlank()) DetailKeyValue(strings.fieldDrop, order.houseDrop)
                        if (order.building.isNotBlank()) DetailKeyValue(strings.fieldBuilding, order.building)
                        if (order.floor.isNotBlank()) DetailKeyValue(strings.fieldFloor, order.floor)
                        if (order.apartment.isNotBlank()) DetailKeyValue(strings.fieldApartment, order.apartment)
                    }
                    if (order.deliverySlot.isNotBlank()) {
                        DetailKeyValue(strings.deliverySlotLabel, order.deliverySlot)
                    }
                    if (order.comment.isNotBlank()) {
                        DetailKeyValue(strings.commentLabel, order.comment)
                    }
                }
            }

            // Order items with article SKU, finish, qty, unit price & line total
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
                        text = strings.orderItemsSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    order.items.forEachIndexed { idx, line ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = line.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatRub(line.unitPriceRub * line.quantity),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (line.article.isNotBlank()) {
                                Text(
                                    text = "${strings.articlePrefix}: ${line.article}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(
                                text = "${line.selectedFinish} · ${line.quantity} × ${formatRub(line.unitPriceRub)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < order.items.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            // Payment & totals summary
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.paymentSection,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val cardNote = if (order.cardLast4.isNotBlank()) " (${order.cardBrand} •••• ${order.cardLast4})" else ""
                    DetailKeyValue(strings.changePaymentStatusLabel.removeSuffix(":"), "$payLabel$cardNote · ${strings.paymentStatusLabel(payStatus)}")
                    DetailKeyValue(strings.subtotalLabel, formatRub(order.subtotalRub))
                    if (order.discountRub > 0L) {
                        val promo = if (order.promoCode.isNotBlank()) " (${order.promoCode})" else ""
                        DetailKeyValue("${strings.discountLabel}$promo", "−${formatRub(order.discountRub)}")
                    }
                    DetailKeyValue(strings.deliveryFeeLabel, formatRub(order.deliveryFeeRub))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.totalLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(formatRub(order.totalRub), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            if (order.id.isNotBlank()) {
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
                        Text(strings.changeStatusLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(pipelineStages, key = { it.name }) { stage ->
                                val isCurrent = status == stage
                                FilterChip(
                                    selected = isCurrent,
                                    onClick = {
                                        if (!isCurrent) {
                                            val autoPay = if (stage == OrderStatus.DELIVERED && payStatus != PaymentStatus.PAID) {
                                                PaymentStatus.PAID
                                            } else null
                                            onUpdateOrderStatus(order.id, stage, autoPay)
                                        }
                                    },
                                    label = { Text(strings.orderStatusLabel(stage)) },
                                    leadingIcon = if (isCurrent) {
                                        {
                                            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        if (payStatus != PaymentStatus.PAID && status != OrderStatus.CANCELLED) {
                            OutlinedButton(
                                onClick = { onUpdateOrderStatus(order.id, status, PaymentStatus.PAID) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text(strings.paymentStatusLabel(PaymentStatus.PAID))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun DetailKeyValue(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}

@Composable
private fun AdminOrderStageProgress(
    stages: List<OrderStatus>,
    currentStatus: OrderStatus
) {
    val strings = LocalAdminStrings.current
    val activeIdx = stages.indexOf(currentStatus).coerceAtLeast(0)
    val animatedProgress by animateFloatAsState(
        targetValue = (activeIdx + 1f) / stages.size.toFloat(),
        animationSpec = tween(350),
        label = "adminOrderProgress"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(
            progress = { animatedProgress },
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            stages.forEachIndexed { idx, stage ->
                val passed = idx <= activeIdx
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (passed) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                    Text(
                        text = strings.orderStatusLabel(stage),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == activeIdx) FontWeight.Bold else FontWeight.Normal,
                        color = if (passed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminOrderStatusDialog(
    order: OrderEntity,
    onDismiss: () -> Unit,
    onSave: (OrderStatus, PaymentStatus) -> Unit
) {
    val strings = LocalAdminStrings.current
    var selectedStatus by remember(order.id) { mutableStateOf(OrderStatus.safeParse(order.status)) }
    var selectedPayment by remember(order.id) { mutableStateOf(PaymentStatus.safeParse(order.paymentStatus)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(String.format(strings.orderDetailsTitle, order.orderNumber)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.changeStatusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                OrderStatus.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedStatus = option }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedStatus == option,
                            onClick = { selectedStatus = option }
                        )
                        Text(strings.orderStatusLabel(option), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.changePaymentStatusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                PaymentStatus.entries.forEach { payOption ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedPayment = payOption }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedPayment == payOption,
                            onClick = { selectedPayment = payOption }
                        )
                        Text(strings.paymentStatusLabel(payOption), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedStatus, selectedPayment) },
                modifier = Modifier.testTag("confirm_status_dialog_button")
            ) {
                Text(strings.doneBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
