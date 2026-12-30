package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.FulfillmentType
import com.example.data.model.MaskedCardEntity
import com.example.data.model.OrderEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.SavedAddressEntity
import com.example.data.model.StoreAddressEntity
import com.example.data.model.formatRub
import com.example.i18n.LocalAppStrings
import com.example.ui.viewmodel.CartTotals
import com.example.ui.viewmodel.CheckoutFormState

private val deliverySlots = listOf(
    "Сегодня, 16:00 – 20:00",
    "Завтра, 10:00 – 14:00",
    "Завтра, 14:00 – 18:00",
    "Выходные, 12:00 – 18:00"
)

@Composable
fun CheckoutScreen(
    form: CheckoutFormState,
    totals: CartTotals,
    savedAddresses: List<SavedAddressEntity>,
    storeAddresses: List<StoreAddressEntity> = emptyList(),
    maskedCards: List<MaskedCardEntity>,
    isSubmitting: Boolean,
    placedOrder: OrderEntity?,
    onBack: () -> Unit,
    onUpdateForm: ((CheckoutFormState) -> CheckoutFormState) -> Unit,
    onAddCard: (rawNumber: String, expiry: String, holderName: String, cvc: String, primaryFlag: Boolean) -> Unit = { _, _, _, _, _ -> },
    onSubmitOrder: () -> Unit,
    onOrderDialogConfirm: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showCardDialog by remember { mutableStateOf(false) }

    if (showCardDialog) {
        AddMaskedCardDialog(
            onDismiss = { showCardDialog = false },
            onConfirm = onAddCard
        )
    }

    if (placedOrder != null) {
        var showReceipt by remember(placedOrder.orderNumber) { mutableStateOf(false) }
        if (showReceipt) {
            com.example.ui.components.OrderReceiptDialog(
                order = placedOrder,
                onDismiss = { showReceipt = false }
            )
        } else {
            OrderSuccessDialog(
                order = placedOrder,
                onOpenReceipt = { showReceipt = true },
                onViewOrders = onOrderDialogConfirm
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("checkout_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.backBtn
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = strings.checkoutHeader,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.checkoutTitle,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    FulfillmentModeToggle(
                        selected = form.fulfillmentType,
                        onSelect = { mode ->
                            onUpdateForm { it.copy(fulfillmentType = mode) }
                        }
                    )
                }

                item {
                    AnimatedContent(
                        targetState = form.fulfillmentType,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "fulfillmentSection"
                    ) { mode ->
                        if (mode == FulfillmentType.PICKUP) {
                            PickupShowroomSelector(
                                storeAddresses = storeAddresses,
                                selectedShowroomId = form.selectedShowroomId,
                                onSelectShowroom = { id ->
                                    onUpdateForm { it.copy(selectedShowroomId = id) }
                                }
                            )
                        } else {
                            DeliveryAddressCard(
                                form = form,
                                savedAddresses = savedAddresses,
                                onUpdateForm = onUpdateForm
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.recipientSectionTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedTextField(
                                value = form.recipientName,
                                onValueChange = { name ->
                                    onUpdateForm { it.copy(recipientName = name) }
                                },
                                label = { Text(strings.recipientNameLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_name_input")
                            )
                            OutlinedTextField(
                                value = form.recipientPhone,
                                onValueChange = { phone ->
                                    onUpdateForm { it.copy(recipientPhone = phone) }
                                },
                                label = { Text(strings.recipientPhoneLabel) },
                                placeholder = { Text("+374 99 000-000") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_phone_input")
                            )
                            OutlinedTextField(
                                value = form.recipientEmail,
                                onValueChange = { email ->
                                    onUpdateForm { it.copy(recipientEmail = email) }
                                },
                                label = { Text(strings.recipientEmailLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("checkout_email_input")
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (form.fulfillmentType == FulfillmentType.PICKUP) {
                                    strings.pickupTimeTitle
                                } else {
                                    strings.deliveryTimeTitle
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(deliverySlots) { slot ->
                                val selected = slot == form.deliverySlot
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = if (selected) null else BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onUpdateForm { it.copy(deliverySlot = slot) }
                                        }
                                ) {
                                    Text(
                                        text = slot,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Payment Method + Saved Cards Quick Select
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
                                Icon(
                                    imageVector = Icons.Outlined.Payment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.paymentMethodTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            PaymentMethod.checkoutOptions.forEach { method ->
                                val selected = method == form.paymentMethod
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        )
                                        .clickable {
                                            onUpdateForm { it.copy(paymentMethod = method) }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onUpdateForm { it.copy(paymentMethod = method) } }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = strings.paymentMethodLabel(method),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = strings.paymentMethodHint(method),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (form.paymentMethod == PaymentMethod.IDRAM || form.paymentMethod == PaymentMethod.AMERIABANK) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (form.paymentMethod == PaymentMethod.IDRAM) {
                                            "После подтверждения заказа откроется защищённая страница оплаты Idram (֏)."
                                        } else {
                                            "После подтверждения заказа откроется защищённая страница Ameriabank (ArCa / Visa / Mastercard)."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else if (form.paymentMethod == PaymentMethod.CARD_ONLINE) {
                                if (maskedCards.isNotEmpty()) {
                                    Text(
                                        text = strings.savedCardLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(maskedCards, key = { it.id }) { card ->
                                            val active = card.id == form.selectedCardId ||
                                                (form.selectedCardId.isBlank() && card.primaryFlag)
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        onUpdateForm { it.copy(selectedCardId = card.id) }
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.CreditCard,
                                                        contentDescription = null,
                                                        tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "${card.brand} •••• ${card.last4}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { showCardDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("checkout_bind_card_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CreditCard,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.bindCardActionBtn)
                                    }
                                } else {
                                    Text(
                                        text = strings.noSavedCardsHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Button(
                                        onClick = { showCardDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("checkout_bind_card_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CreditCard,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.bindCardActionBtn)
                                    }
                                }
                            }
                        }
                    }
                }

                // Totals Breakdown
                item {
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
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(String.format(strings.summaryItemsCount, totals.totalCount), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRub(totals.subtotalRub), fontWeight = FontWeight.SemiBold)
                            }
                            if (totals.discountRub > 0L) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(strings.summaryPromoDiscount, color = MaterialTheme.colorScheme.secondary)
                                    Text("−${formatRub(totals.discountRub)}", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    if (form.fulfillmentType == FulfillmentType.PICKUP) strings.summaryPickupFree else strings.deliveryLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (totals.deliveryFeeRub == 0L) strings.freeLabel else formatRub(totals.deliveryFeeRub),
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (totals.deliveryFeeRub == 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(strings.summaryTotalToPay, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = formatRub(totals.totalRub),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = onSubmitOrder,
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("submit_order_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(strings.submittingOrderBtn)
                        } else {
                            Text(
                                text = String.format(strings.confirmOrderBtn, formatRub(totals.totalRub)),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FulfillmentModeToggle(
    selected: FulfillmentType,
    onSelect: (FulfillmentType) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FulfillmentType.entries.forEach { mode ->
                val isSelected = mode == selected
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "toggleBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "toggleText"
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(mode) }
                        .testTag("fulfillment_${mode.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 13.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (mode == FulfillmentType.DELIVERY) Icons.Outlined.LocalShipping else Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.fulfillmentLabel(mode),
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickupShowroomSelector(
    storeAddresses: List<StoreAddressEntity>,
    selectedShowroomId: String,
    onSelectShowroom: (String) -> Unit
) {
    val strings = LocalAppStrings.current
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
                Icon(
                    imageVector = Icons.Outlined.QrCode2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.selectPickupStoreTitle,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (storeAddresses.isEmpty()) {
                Text(
                    text = strings.noPickupAddressesHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                storeAddresses.forEach { addr ->
                    val isSelected = addr.id == selectedShowroomId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectShowroom(addr.id) }
                            .testTag("showroom_${addr.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectShowroom(addr.id) }
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = addr.name,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                val formatted = addr.formattedAddress()
                                if (formatted.isNotBlank()) {
                                    Text(
                                        text = formatted,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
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
private fun DeliveryAddressCard(
    form: CheckoutFormState,
    savedAddresses: List<SavedAddressEntity>,
    onUpdateForm: ((CheckoutFormState) -> CheckoutFormState) -> Unit
) {
    val strings = LocalAppStrings.current
    val resolvedAddress = form.resolvedDeliveryAddress()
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
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.deliveryAddressCardTitle,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (savedAddresses.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(savedAddresses, key = { it.id }) { saved ->
                        val full = saved.formattedFull()
                        val active = full == resolvedAddress
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onUpdateForm { current ->
                                        current.copy(
                                            country = saved.country,
                                            region = saved.region,
                                            city = saved.city,
                                            village = saved.village,
                                            street = saved.street,
                                            houseNumber = saved.houseNumber,
                                            houseDrop = saved.houseDrop,
                                            building = saved.building,
                                            floor = saved.floor,
                                            apartment = saved.apartment,
                                            deliveryAddress = full,
                                            comment = saved.entranceNote.ifBlank { current.comment }
                                        )
                                    }
                                }
                        ) {
                            Text(
                                text = saved.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.country,
                    onValueChange = { v -> onUpdateForm { it.copy(country = v) } },
                    label = { Text(strings.fieldCountry) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("checkout_country_input")
                )
                OutlinedTextField(
                    value = form.region,
                    onValueChange = { v -> onUpdateForm { it.copy(region = v) } },
                    label = { Text(strings.fieldRegion) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("checkout_region_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.city,
                    onValueChange = { v -> onUpdateForm { it.copy(city = v) } },
                    label = { Text(strings.fieldCity) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("checkout_city_input")
                )
                OutlinedTextField(
                    value = form.village,
                    onValueChange = { v -> onUpdateForm { it.copy(village = v) } },
                    label = { Text(strings.fieldVillage) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("checkout_village_input")
                )
            }
            OutlinedTextField(
                value = form.street,
                onValueChange = { v -> onUpdateForm { it.copy(street = v) } },
                label = { Text(strings.fieldStreet) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_address_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.houseNumber,
                    onValueChange = { v -> onUpdateForm { it.copy(houseNumber = v) } },
                    label = { Text(strings.fieldHouse) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("checkout_house_input")
                )
                OutlinedTextField(
                    value = form.houseDrop,
                    onValueChange = { v -> onUpdateForm { it.copy(houseDrop = v) } },
                    label = { Text(strings.fieldDrop) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("checkout_drop_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = form.building,
                    onValueChange = { v -> onUpdateForm { it.copy(building = v) } },
                    label = { Text(strings.fieldBuilding) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = form.floor,
                    onValueChange = { v -> onUpdateForm { it.copy(floor = v) } },
                    label = { Text(strings.fieldFloor) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = form.apartment,
                    onValueChange = { v -> onUpdateForm { it.copy(apartment = v) } },
                    label = { Text(strings.fieldApartment) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            if (resolvedAddress.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.fullAddressPreviewLabel}: $resolvedAddress",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            OutlinedTextField(
                value = form.comment,
                onValueChange = { cmt -> onUpdateForm { it.copy(comment = cmt) } },
                label = { Text(strings.commentLabel) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_comment_input")
            )
        }
    }
}

@Composable
private fun OrderSuccessDialog(
    order: OrderEntity,
    onOpenReceipt: () -> Unit = {},
    onViewOrders: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onViewOrders,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(60.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = String.format(strings.orderSuccessTitle, order.orderNumber),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (order.fulfillmentType == FulfillmentType.PICKUP.name) {
                        String.format(strings.orderSuccessPickup, order.pickupShowroomName)
                    } else {
                        String.format(strings.orderSuccessDelivery, order.deliveryAddress, order.deliverySlot)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (order.pickupCode.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.pickupCodeTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = order.pickupCode,
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onViewOrders,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("order_success_view_orders")
            ) {
                Text(strings.goToOrdersBtn)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onOpenReceipt,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("order_success_open_receipt")
            ) {
                Text("Открыть чек")
            }
        }
    )
}
