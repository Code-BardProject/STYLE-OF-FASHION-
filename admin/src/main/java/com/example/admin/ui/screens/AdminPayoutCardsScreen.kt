package com.example.admin.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import com.example.admin.ui.components.AdminPayoutReceiptDialog
import com.google.firebase.Timestamp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.admin.data.model.AdminPayoutCardEntity
import com.example.admin.data.model.AdminPayoutTransferEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

private val payoutBanks = listOf(
    "Ameriabank",
    "Ardshinbank",
    "Acba Bank",
    "IDBank",
    "Evocabank",
    "Inecobank",
    "Converse Bank",
    "Unibank",
    "AraratBank",
    "Fast Bank",
    "Другой банк"
)

private val payoutBrands = listOf("ArCa", "Visa", "Mastercard", "Мир")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPayoutCardsScreen(
    payoutCards: List<AdminPayoutCardEntity>,
    payoutTransfers: List<AdminPayoutTransferEntity> = emptyList(),
    availableBalanceAmd: Long = 0L,
    isBusy: Boolean = false,
    onAddCard: (
        bankName: String,
        brand: String,
        rawNumber: String,
        holderName: String,
        expiry: String,
        primaryFlag: Boolean
    ) -> Unit,
    onSetPrimary: (cardId: String) -> Unit,
    onDeleteCard: (cardId: String) -> Unit,
    onRequestPayout: (card: AdminPayoutCardEntity, amountAmd: Long, note: String) -> Unit = { _, _, _ -> },
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedBank by remember { mutableStateOf(payoutBanks.first()) }
    var customBankName by remember { mutableStateOf("") }
    var selectedBrand by remember { mutableStateOf("ArCa") }
    var cardNumberDigits by remember { mutableStateOf("") }
    var holderName by remember { mutableStateOf("") }
    var expiryDigits by remember { mutableStateOf("") }
    var primaryFlag by remember { mutableStateOf(payoutCards.isEmpty()) }

    var transferCardTarget by remember { mutableStateOf<AdminPayoutCardEntity?>(null) }
    var transferAmountInput by remember { mutableStateOf("") }
    var transferNoteInput by remember { mutableStateOf("") }
    var activeReceiptPayout by remember { mutableStateOf<AdminPayoutTransferEntity?>(null) }

    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale("ru", "RU")) }
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("ru", "RU")) }
    val resolvedBankName = if (selectedBank == "Другой банк") customBankName.trim() else selectedBank
    val formattedExpiry = if (expiryDigits.length > 2) {
        "${expiryDigits.take(2)}/${expiryDigits.drop(2)}"
    } else {
        expiryDigits
    }
    val formattedNumberPreview = if (cardNumberDigits.isEmpty()) {
        "••••  ••••  ••••  ••••"
    } else {
        cardNumberDigits.padEnd(16, '•').chunked(4).joinToString("  ")
    }
    val validMonth = expiryDigits.length == 4 && (expiryDigits.take(2).toIntOrNull() ?: 0) in 1..12
    val canSave = resolvedBankName.length >= 2 &&
        cardNumberDigits.length == 16 &&
        holderName.trim().length >= 2 &&
        validMonth &&
        !isBusy

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .testTag("admin_payout_cards_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("payout_cards_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "БАНКОВСКИЕ КАРТЫ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Карты для вывода средств",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Available payout balance summary
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payout_available_balance_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ДОСТУПНО К ВЫВОДУ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${numberFormat.format(availableBalanceAmd.coerceAtLeast(0L))} ֏",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Из оплаченных заказов за вычетом выполненных и активных выплат",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            }

            // Live gradient preview card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.82f)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = resolvedBankName.ifBlank { "Выберите банк" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = selectedBrand,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = formattedNumberPreview,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "ВЛАДЕЛЕЦ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = holderName.trim().uppercase().ifBlank { "ИМЯ ФАМИЛИЯ" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "СРОК",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = formattedExpiry.ifBlank { "ММ/ГГ" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Add Payout Card Form
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Привязать карту для вывода",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "Выберите банк",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            payoutBanks.forEach { bank ->
                                FilterChip(
                                    selected = selectedBank == bank,
                                    onClick = { selectedBank = bank },
                                    label = { Text(bank) },
                                    modifier = Modifier.testTag("payout_bank_${bank.replace(" ", "_")}")
                                )
                            }
                        }

                        AnimatedVisibility(visible = selectedBank == "Другой банк") {
                            OutlinedTextField(
                                value = customBankName,
                                onValueChange = { customBankName = it.take(64) },
                                label = { Text("Название банка *") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("payout_custom_bank_input")
                            )
                        }

                        Text(
                            text = "Платёжная система",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            payoutBrands.forEach { brand ->
                                FilterChip(
                                    selected = selectedBrand == brand,
                                    onClick = { selectedBrand = brand },
                                    label = { Text(brand) },
                                    modifier = Modifier.testTag("payout_brand_$brand")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = holderName,
                            onValueChange = { holderName = it.take(80) },
                            label = { Text("Имя и фамилия владельца *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("payout_holder_input")
                        )

                        OutlinedTextField(
                            value = cardNumberDigits,
                            onValueChange = { raw ->
                                cardNumberDigits = raw.filter { it.isDigit() }.take(16)
                                if (cardNumberDigits.startsWith("220")) selectedBrand = "Мир"
                                else if (cardNumberDigits.startsWith("4")) selectedBrand = "Visa"
                                else if (cardNumberDigits.startsWith("5")) selectedBrand = "Mastercard"
                                else if (cardNumberDigits.startsWith("9")) selectedBrand = "ArCa"
                            },
                            label = { Text("Номер карты (16 цифр) *") },
                            supportingText = { Text("${cardNumberDigits.length}/16 цифр · сохраняются только последние 4") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("payout_card_number_input")
                        )

                        OutlinedTextField(
                            value = formattedExpiry,
                            onValueChange = { raw ->
                                expiryDigits = raw.filter { it.isDigit() }.take(4)
                            },
                            label = { Text("Срок действия (ММ/ГГ) *") },
                            placeholder = { Text("08/28") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("payout_expiry_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Основная карта для вывода средств",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = primaryFlag,
                                onCheckedChange = { primaryFlag = it },
                                modifier = Modifier.testTag("payout_primary_switch")
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Безопасное хранение: сохраняются только банк, маска •••• и последние 4 цифры карты.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        Button(
                            enabled = canSave,
                            onClick = {
                                onAddCard(
                                    resolvedBankName,
                                    selectedBrand,
                                    cardNumberDigits,
                                    holderName.trim(),
                                    formattedExpiry,
                                    primaryFlag
                                )
                                cardNumberDigits = ""
                                holderName = ""
                                expiryDigits = ""
                                customBankName = ""
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_payout_card_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Сохранить карту", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Saved Payout Cards List
            item {
                Text(
                    text = "Сохранённые карты (${payoutCards.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (payoutCards.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreditCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Пока нет привязанных карт для вывода средств",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(payoutCards, key = { it.id }) { card ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (card.primaryFlag) 1.5.dp else 1.dp,
                            color = if (card.primaryFlag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payout_card_item_${card.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (card.primaryFlag) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.AccountBalance,
                                            contentDescription = null,
                                            tint = if (card.primaryFlag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${card.bankName} · ${card.brand}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "•••• ${card.last4} · до ${card.expiry}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = card.holderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (card.primaryFlag) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "Основная",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    enabled = !card.primaryFlag && !isBusy,
                                    onClick = { onSetPrimary(card.id) },
                                    modifier = Modifier.testTag("payout_set_primary_${card.id}")
                                ) {
                                    Icon(
                                        imageVector = if (card.primaryFlag) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (card.primaryFlag) "Основная карта" else "Сделать основной")
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    FilledTonalButton(
                                        enabled = !isBusy,
                                        onClick = {
                                            transferCardTarget = card
                                            transferAmountInput = if (availableBalanceAmd > 0L) availableBalanceAmd.toString() else ""
                                            transferNoteInput = ""
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("payout_transfer_button_${card.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Send,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Перевести")
                                    }
                                    IconButton(
                                        onClick = { onDeleteCard(card.id) },
                                        modifier = Modifier.testTag("payout_delete_${card.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Удалить карту",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Payout Transfer History
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "История переводов (${payoutTransfers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (payoutTransfers.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Переводы на карту ещё не создавались.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(payoutTransfers, key = { it.id }) { transfer ->
                    val statusLabel = when (transfer.status) {
                        "PAID" -> "Переведено"
                        "PROCESSING" -> "В обработке"
                        "FAILED" -> "Ошибка"
                        else -> "Ожидает API банка"
                    }
                    val statusContainer = when (transfer.status) {
                        "PAID" -> MaterialTheme.colorScheme.primaryContainer
                        "FAILED" -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.secondaryContainer
                    }
                    val statusContent = when (transfer.status) {
                        "PAID" -> MaterialTheme.colorScheme.onPrimaryContainer
                        "FAILED" -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    }
                    val formattedDate = transfer.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Только что"

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payout_transfer_item_${transfer.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${numberFormat.format(transfer.amountAmd)} ֏",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = statusContainer
                                ) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusContent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${transfer.bankName} · ${transfer.brand} •••• ${transfer.last4}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "$formattedDate · ${transfer.holderName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (transfer.note.isNotBlank()) {
                                Text(
                                    text = transfer.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (transfer.errorMessage.isNotBlank()) {
                                Text(
                                    text = transfer.errorMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { activeReceiptPayout = transfer },
                                    modifier = Modifier.testTag("payout_receipt_btn_${transfer.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Чек")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val targetCard = transferCardTarget
    if (targetCard != null) {
        val parsedAmount = transferAmountInput.filter { it.isDigit() }.toLongOrNull() ?: 0L
        val canSubmitTransfer = parsedAmount in 1L..50_000_000L && !isBusy

        AlertDialog(
            onDismissRequest = { transferCardTarget = null },
            title = {
                Text(
                    text = "Перевод на карту",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${targetCard.bankName} · ${targetCard.brand} •••• ${targetCard.last4}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = targetCard.holderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = transferAmountInput,
                        onValueChange = { raw ->
                            transferAmountInput = raw.filter { it.isDigit() }.take(8)
                        },
                        label = { Text("Сумма перевода (֏) *") },
                        supportingText = {
                            Text("Доступно: ${numberFormat.format(availableBalanceAmd.coerceAtLeast(0L))} ֏")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payout_transfer_amount_input")
                    )

                    OutlinedTextField(
                        value = transferNoteInput,
                        onValueChange = { transferNoteInput = it.take(200) },
                        label = { Text("Комментарий (необязательно)") },
                        singleLine = false,
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payout_transfer_note_input")
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Без подключённого банковского API (PAYOUT_API_URL / PAYOUT_API_KEY в backend/.env) заявка сохраняется честно со статусом «Ожидает API банка». Фактическое списание и перевод выполняются только после подтверждения банком.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = canSubmitTransfer,
                    onClick = {
                        val trimmedNote = transferNoteInput.trim()
                        onRequestPayout(targetCard, parsedAmount, trimmedNote)
                        activeReceiptPayout = AdminPayoutTransferEntity(
                            id = "po_${System.currentTimeMillis()}",
                            cardId = targetCard.id,
                            bankName = targetCard.bankName,
                            brand = targetCard.brand,
                            last4 = targetCard.last4,
                            holderName = targetCard.holderName,
                            amountAmd = parsedAmount,
                            currency = "AMD",
                            status = "PENDING_BANK_API",
                            note = trimmedNote,
                            createdAt = Timestamp.now()
                        )
                        transferCardTarget = null
                        transferAmountInput = ""
                        transferNoteInput = ""
                    },
                    modifier = Modifier.testTag("payout_transfer_confirm_button")
                ) {
                    Text("Отправить заявку")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { transferCardTarget = null },
                    modifier = Modifier.testTag("payout_transfer_cancel_button")
                ) {
                    Text("Отмена")
                }
            }
        )
    }

    activeReceiptPayout?.let { payout ->
        AdminPayoutReceiptDialog(
            payout = payout,
            onDismiss = { activeReceiptPayout = null }
        )
    }
}
