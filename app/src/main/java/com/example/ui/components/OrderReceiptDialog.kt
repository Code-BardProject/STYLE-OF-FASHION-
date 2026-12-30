package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.FulfillmentType
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.formatRub
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private const val RECEIPT_SITE_HOST = "fashionstylee.duckdns.org"
private const val RECEIPT_BRAND_NAME = "Стиль Моды"

@Composable
fun OrderReceiptDialog(
    order: OrderEntity,
    onDismiss: () -> Unit,
    onReorder: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val lang = strings.language
    val dateFormat = remember(lang.code) {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag(lang.code))
    }
    val formattedDate = remember(order.createdAt) {
        dateFormat.format((order.createdAt ?: Timestamp.now()).toDate())
    }
    var copied by remember { mutableStateOf(false) }

    val status = OrderStatus.safeParse(order.status)
    val payStatus = PaymentStatus.safeParse(order.paymentStatus)
    val payMethod = PaymentMethod.entries.firstOrNull { it.name == order.paymentMethod }
    val payMethodLabel = payMethod?.let { strings.paymentMethodLabel(it) } ?: order.paymentMethod
    val isCod = order.paymentMethod == PaymentMethod.ON_RECEIPT.name
    val isPaid = payStatus == PaymentStatus.PAID
    val isPickup = order.fulfillmentType == FulfillmentType.PICKUP.name

    val titleText = when (lang) {
        AppLanguage.HY -> "Պատվերի կտրոն"
        AppLanguage.EN -> "Order Receipt"
        AppLanguage.RU -> "Чек заказа"
    }
    val subtitleText = when {
        isCod && lang == AppLanguage.HY -> "Կտրոն (վճարում ստանալիս)"
        isCod && lang == AppLanguage.EN -> "Receipt (pay on delivery / pickup)"
        isCod -> "Квитанция (оплата при получении)"
        lang == AppLanguage.HY -> "Վճարման էլեկտրոնային կտրոն"
        lang == AppLanguage.EN -> "Electronic payment receipt"
        else -> "Электронный чек оплаты"
    }
    val locationText = when (lang) {
        AppLanguage.HY -> "Երևան, Հայաստան"
        AppLanguage.EN -> "Yerevan, Armenia"
        AppLanguage.RU -> "Ереван, Армения"
    }
    val noteText = when {
        isPaid && lang == AppLanguage.HY -> "Շնորհակալություն գնման համար։ Պահպանեք կտրոնը մինչև ստանալը։"
        isPaid && lang == AppLanguage.EN -> "Thank you for your purchase! Keep this receipt until delivery."
        isPaid -> "Спасибо за покупку! Сохраните чек до получения заказа."
        isCod && lang == AppLanguage.HY -> "Վճարումը կատարվում է պատվերը ստանալիս կանխիկ կամ քարտով։"
        isCod && lang == AppLanguage.EN -> "Payment is due upon delivery or pickup (cash or card)."
        isCod -> "Оплата производится при получении заказа наличными или банковской картой."
        lang == AppLanguage.HY -> "Առցանց վճարումը սպասում է բանկի հաստատմանը։"
        lang == AppLanguage.EN -> "Online payment is awaiting bank confirmation."
        else -> "Онлайн-оплата ожидает подтверждения банком."
    }

    val statusBg = when {
        isPaid -> MaterialTheme.colorScheme.primaryContainer
        isCod -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val statusFg = when {
        isPaid -> MaterialTheme.colorScheme.onPrimaryContainer
        isCod -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    val receiptPlainText = remember(order, formattedDate, payMethodLabel, status, payStatus) {
        buildString {
            appendLine("$RECEIPT_BRAND_NAME · $RECEIPT_SITE_HOST")
            appendLine("────────────────────────")
            appendLine("$titleText ${order.orderNumber}")
            appendLine("Дата: $formattedDate")
            appendLine("Получатель: ${order.recipientName} (${order.recipientPhone})")
            appendLine("Оплата: $payMethodLabel · ${strings.paymentStatusLabel(payStatus)}")
            appendLine("Статус: ${strings.orderStatusLabel(status)}")
            if (isPickup) {
                appendLine("Самовывоз: ${order.pickupShowroomName} (код ${order.pickupCode})")
            } else {
                appendLine("Доставка: ${order.deliveryAddress} · ${order.deliverySlot}")
            }
            appendLine("────────────────────────")
            order.items.forEach { item ->
                val sku = if (item.article.isNotBlank()) " [Арт. ${item.article}]" else ""
                val finish = if (item.selectedFinish.isNotBlank()) " (${item.selectedFinish})" else ""
                appendLine("• ${item.title}$sku$finish × ${item.quantity} — ${formatRub(item.unitPriceRub * item.quantity)}")
            }
            appendLine("────────────────────────")
            appendLine("Товары: ${formatRub(order.subtotalRub.takeIf { it > 0 } ?: order.totalRub)}")
            if (order.discountRub > 0) appendLine("Скидка: −${formatRub(order.discountRub)}")
            appendLine("Доставка: ${if (order.deliveryFeeRub > 0) formatRub(order.deliveryFeeRub) else "Бесплатно"}")
            appendLine("ИТОГО: ${formatRub(order.totalRub)}")
            appendLine()
            append("$RECEIPT_BRAND_NAME · $RECEIPT_SITE_HOST · $locationText")
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 460.dp)
                .testTag("order_receipt_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.tertiary,
                                    MaterialTheme.colorScheme.primary
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("order_receipt_close_btn")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = strings.closeBtn)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.articlePrefix.ifBlank { "№" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = order.orderNumber,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = statusBg) {
                            Text(
                                text = strings.paymentStatusLabel(payStatus),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OrderReceiptRow("Получатель", order.recipientName.ifBlank { "—" })
                    if (order.recipientPhone.isNotBlank()) {
                        OrderReceiptRow("Телефон", order.recipientPhone)
                    }
                    OrderReceiptRow(
                        "Способ оплаты",
                        payMethodLabel + if (order.cardLast4.isNotBlank()) " •••• ${order.cardLast4}" else ""
                    )
                    OrderReceiptRow("Статус заказа", strings.orderStatusLabel(status))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isPickup) Icons.Outlined.Storefront else Icons.Outlined.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isPickup) "Самовывоз" else "Доставка",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isPickup) {
                                "${order.pickupShowroomName}${if (order.pickupCode.isNotBlank()) "\nКод: ${order.pickupCode}" else ""}"
                            } else {
                                "${order.deliveryAddress}${if (order.deliverySlot.isNotBlank()) " · ${order.deliverySlot}" else ""}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "ТОВАРЫ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val meta = buildList {
                                    if (item.article.isNotBlank()) add("Арт. ${item.article}")
                                    if (item.selectedFinish.isNotBlank()) add(item.selectedFinish)
                                    add("${item.quantity} × ${formatRub(item.unitPriceRub)}")
                                }.joinToString(" · ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = formatRub(item.unitPriceRub * item.quantity),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OrderReceiptRow(
                        "Товары",
                        formatRub(order.subtotalRub.takeIf { it > 0 } ?: order.totalRub)
                    )
                    if (order.discountRub > 0) {
                        OrderReceiptRow("Скидка", "−${formatRub(order.discountRub)}")
                    }
                    OrderReceiptRow(
                        "Доставка",
                        if (order.deliveryFeeRub > 0) formatRub(order.deliveryFeeRub) else "Бесплатно"
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.summaryTotalToPay,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatRub(order.totalRub),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusBg.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = statusFg,
                                modifier = Modifier.size(16.dp).padding(top = 1.dp)
                            )
                            Text(
                                text = noteText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.stilmody_deer_icon),
                            contentDescription = RECEIPT_BRAND_NAME,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = RECEIPT_BRAND_NAME,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = RECEIPT_SITE_HOST,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = locationText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("order_receipt", receiptPlainText))
                                copied = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("order_receipt_copy_btn")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (copied) "Скопировано" else "Копировать")
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "$titleText ${order.orderNumber} — $RECEIPT_BRAND_NAME")
                                    putExtra(Intent.EXTRA_TEXT, receiptPlainText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Поделиться чеком"))
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("order_receipt_share_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Поделиться")
                        }
                    }

                    if (onReorder != null) {
                        OutlinedButton(
                            onClick = onReorder,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("order_receipt_reorder_btn")
                        ) {
                            Text(strings.repeatOrderBtn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}
