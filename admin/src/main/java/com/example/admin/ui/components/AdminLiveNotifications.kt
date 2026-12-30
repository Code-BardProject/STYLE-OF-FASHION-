package com.example.admin.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import com.example.admin.notifications.AdminNotificationHelper
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.admin.data.model.formatRub
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.ui.viewmodel.AdminOrderNotification
import com.example.admin.ui.viewmodel.AdminRevenueMetrics

@Composable
fun AdminLiveStatusPanel(
    metrics: AdminRevenueMetrics,
    unreadCount: Int,
    latestNotification: AdminOrderNotification?,
    onOpenOrders: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "adminLiveDot")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val strings = LocalAdminStrings.current
    val hasNew = unreadCount > 0

    Surface(
        color = if (hasNew) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (hasNew) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = if (hasNew) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = if (hasNew) 4.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenOrders() }
            .testTag("admin_live_status_panel")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (hasNew) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(Color(0xFF66E394))
                            .testTag("admin_live_pulse_dot")
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasNew) {
                            if (latestNotification?.id?.startsWith("chat_") == true) {
                                "${strings.liveAdminBadge} · Новых уведомлений: $unreadCount"
                            } else {
                                "${strings.liveAdminBadge} · " + String.format(
                                    strings.liveNewOrdersPrefix,
                                    unreadCount,
                                    formatRub(metrics.totalTransferredRub)
                                )
                            }
                        } else {
                            "${strings.ordersTotalLabel} ${metrics.activeOrdersCount} · ${formatRub(metrics.totalTransferredRub)}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (hasNew && latestNotification != null) {
                            if (latestNotification.id.startsWith("chat_")) {
                                "LIVE • ${latestNotification.orderNumber}: ${latestNotification.fulfillmentLabel}"
                            } else {
                                "LIVE • Заказ ${latestNotification.orderNumber}: ${latestNotification.recipientName} · ${formatRub(latestNotification.totalRub)}"
                            }
                        } else {
                            "Нет непрочитанных уведомлений"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasNew) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("admin_notifications_bell")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ) {
                                Text(unreadCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Уведомления о новых заказах",
                        tint = if (hasNew) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun AdminLiveOrderAlertBanner(
    alert: AdminOrderNotification?,
    onInspectOrder: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAdminStrings.current
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(alert?.id) {
        if (alert != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            AdminNotificationHelper.playOrderAlertSoundAndVibrate(context)
        }
    }

    AnimatedVisibility(
        visible = alert != null,
        enter = fadeIn(tween(240)) + slideInVertically(
            initialOffsetY = { -it },
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
        ),
        exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { -it }),
        modifier = modifier
    ) {
        if (alert != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clickable { onInspectOrder() }
                    .testTag("admin_new_order_alert_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${String.format(strings.liveNewOrderPrefix, alert.orderNumber)} · ${formatRub(alert.totalRub)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${alert.recipientName} · ${alert.fulfillmentLabel} · ${alert.paymentLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.closeBtn
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminNotificationsDialog(
    notifications: List<AdminOrderNotification>,
    onMarkAllRead: () -> Unit,
    onOpenOrder: (AdminOrderNotification) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAdminStrings.current
    val unreadCount = notifications.count { it.isUnread }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(strings.notificationsDialogTitle)
                if (unreadCount > 0) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ) {
                        Text(unreadCount.toString())
                    }
                }
            }
        },
        text = {
            if (notifications.isEmpty()) {
                Text(
                    text = strings.notificationsDialogEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        val isChat = item.id.startsWith("chat_")
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (item.isUnread) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            border = if (item.isUnread) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenOrder(item) }
                                .testTag("admin_notification_item_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (item.isUnread) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.secondary)
                                            )
                                        }
                                        Text(
                                            text = if (isChat) item.orderNumber else "${item.orderNumber} · ${formatRub(item.totalRub)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = item.timestampLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (isChat) item.recipientName else "${item.recipientName} · ${item.fulfillmentLabel}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = if (isChat) item.fulfillmentLabel else item.paymentLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (notifications.isNotEmpty()) {
                Button(
                    onClick = onMarkAllRead,
                    modifier = Modifier.testTag("admin_notifications_mark_all_read")
                ) {
                    Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.markAllReadBtn)
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("admin_notifications_ok_button")
                ) { Text(strings.okBtn) }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("admin_notifications_close_button")
            ) { Text(strings.closeBtn) }
        }
    )
}
