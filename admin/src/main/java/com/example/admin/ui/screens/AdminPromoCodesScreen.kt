package com.example.admin.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.admin.data.model.FirestoreProductEntity
import com.example.admin.data.model.PromoCodeEntity
import com.example.admin.data.model.StoreSettingsEntity
import com.example.admin.data.model.formatRub

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPromoCodesScreen(
    promoCodes: List<PromoCodeEntity>,
    storeSettings: StoreSettingsEntity = StoreSettingsEntity(),
    products: List<FirestoreProductEntity> = emptyList(),
    isBusy: Boolean = false,
    onSaveGlobalPromo: (promoEnabled: Boolean, discountPercent: Long, promoLabel: String) -> Unit = { _, _, _ -> },
    onApplyProductDiscount: (product: FirestoreProductEntity, discountPercent: Long) -> Unit = { _, _ -> },
    onClearProductDiscount: (product: FirestoreProductEntity) -> Unit = {},
    onSavePromo: (
        existingId: String?,
        code: String,
        description: String,
        discountPercent: Long,
        minOrderRub: Long,
        startsAtLabel: String,
        endsAtLabel: String,
        active: Boolean
    ) -> Unit,
    onTogglePromo: (String, Boolean) -> Unit,
    onDeletePromo: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var promoEnabled by remember(storeSettings.promoEnabled) { mutableStateOf(storeSettings.promoEnabled) }
    var globalDiscountText by remember(storeSettings.globalDiscountPercent) {
        mutableStateOf(storeSettings.globalDiscountPercent.coerceIn(0L, 90L).takeIf { it > 0L }?.toString() ?: "")
    }
    var promoLabel by remember(storeSettings.promoCodeLabel) { mutableStateOf(storeSettings.promoCodeLabel) }

    var productSearch by remember { mutableStateOf("") }
    var productDiscountPercent by remember { mutableStateOf(15L) }

    var showEditor by remember { mutableStateOf(false) }
    var editingPromo by remember { mutableStateOf<PromoCodeEntity?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val filteredProducts = remember(products, productSearch) {
        val q = productSearch.trim().lowercase()
        val matched = if (q.isEmpty()) {
            products.sortedByDescending { it.oldPriceRub > it.priceRub }
        } else {
            products.filter { prod ->
                prod.title.lowercase().contains(q) ||
                    prod.article.lowercase().contains(q) ||
                    prod.subtitle.lowercase().contains(q)
            }
        }
        matched.take(25)
    }

    val discountedCount = remember(products) { products.count { it.oldPriceRub > it.priceRub } }

    if (showEditor || editingPromo != null) {
        PromoEditorDialog(
            initial = editingPromo,
            onDismiss = {
                showEditor = false
                editingPromo = null
            },
            onSave = { code, desc, pct, minOrder, start, end, active ->
                onSavePromo(editingPromo?.id, code, desc, pct, minOrder, start, end, active)
                showEditor = false
                editingPromo = null
            }
        )
    }

    pendingDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Удалить промокод?") },
            text = { Text("Покупатели больше не смогут применить этот промокод в корзине.") },
            confirmButton = {
                Button(onClick = {
                    onDeletePromo(id)
                    pendingDeleteId = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("Отмена") }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_promos_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Промокоды и акции",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Общие акции, скидки на товары и промокоды",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1. Global Catalog Promo Card (moved out of Store Settings!)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("admin_global_promo_card")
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocalOffer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Акция в каталоге включена",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Switch(
                                checked = promoEnabled,
                                onCheckedChange = { promoEnabled = it },
                                modifier = Modifier.testTag("admin_promo_enabled_switch")
                            )
                        }

                        OutlinedTextField(
                            value = globalDiscountText,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(2)
                                val clamped = (digits.toIntOrNull() ?: 0).coerceIn(0, 90)
                                globalDiscountText = if (digits.isEmpty()) "" else clamped.toString()
                                if (clamped > 0 && !promoEnabled) promoEnabled = true
                            },
                            label = { Text("Скидка на каталог (%)") },
                            supportingText = { Text("Автоматически отображается на товарах без отдельной большей скидки") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_global_discount_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(10, 15, 20, 30).forEach { pct ->
                                val selected = globalDiscountText == pct.toString() && promoEnabled
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        globalDiscountText = pct.toString()
                                        promoEnabled = true
                                    },
                                    label = { Text("−$pct%") },
                                    modifier = Modifier.testTag("admin_quick_discount_$pct")
                                )
                            }
                        }

                        OutlinedTextField(
                            value = promoLabel,
                            onValueChange = { promoLabel = it.take(40) },
                            label = { Text("Текст акции (бейдж в каталоге)") },
                            placeholder = { Text("Например: Весенняя распродажа") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_promo_label_input")
                        )

                        Button(
                            onClick = {
                                val discountLong = (globalDiscountText.toLongOrNull() ?: 0L).coerceIn(0L, 90L)
                                onSaveGlobalPromo(promoEnabled, discountLong, promoLabel.trim())
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_save_global_promo_button")
                        ) {
                            Text("Сохранить акцию каталога", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Per-Product Promo Manager ("Включить акцию на товары") with search by title or article code
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("admin_product_promo_card")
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Включить акцию на товары",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Поиск по названию или коду товара (артикулу) · Со скидкой: $discountedCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = productSearch,
                            onValueChange = { productSearch = it },
                            placeholder = { Text("Название или код товара (напр. SM-101)...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (productSearch.isNotEmpty()) {
                                    IconButton(onClick = { productSearch = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Очистить поиск")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_promo_product_search")
                        )

                        Text(
                            text = "Размер скидки для быстрого применения:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(10L, 15L, 20L, 25L, 30L, 40L).forEach { pct ->
                                FilterChip(
                                    selected = productDiscountPercent == pct,
                                    onClick = { productDiscountPercent = pct },
                                    label = { Text("−$pct%") },
                                    modifier = Modifier.testTag("admin_product_pct_chip_$pct")
                                )
                            }
                        }

                        if (filteredProducts.isEmpty()) {
                            Text(
                                text = "Товары по запросу не найдены",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                filteredProducts.forEach { product ->
                                    val hasDiscount = product.oldPriceRub > product.priceRub && product.oldPriceRub > 0L
                                    val currentPct = if (hasDiscount) {
                                        (((product.oldPriceRub - product.priceRub) * 100L) / product.oldPriceRub).coerceIn(1L, 90L)
                                    } else 0L

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (hasDiscount) {
                                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (hasDiscount) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                        ),
                                        modifier = Modifier.fillMaxWidth().testTag("admin_promo_prod_${product.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = product.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (product.article.isNotBlank()) {
                                                        Text(
                                                            text = "Арт: ${product.article}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.secondary
                                                        )
                                                    }
                                                    Text(
                                                        text = formatRub(product.priceRub),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    if (hasDiscount) {
                                                        Text(
                                                            text = formatRub(product.oldPriceRub),
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                textDecoration = TextDecoration.LineThrough
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }

                                            if (hasDiscount) {
                                                OutlinedButton(
                                                    onClick = { onClearProductDiscount(product) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.height(48.dp).testTag("admin_clear_prod_promo_${product.id}")
                                                ) {
                                                    Text("−$currentPct% · Снять", style = MaterialTheme.typography.labelSmall)
                                                }
                                            } else {
                                                Button(
                                                    onClick = { onApplyProductDiscount(product, productDiscountPercent) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.height(48.dp).testTag("admin_apply_prod_promo_${product.id}")
                                                ) {
                                                    Text("−$productDiscountPercent%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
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

            // 3. Promo Codes Section
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Промокоды для корзины",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Синхронизируются с корзиной покупателей",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        editingPromo = null
                        showEditor = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_add_promo_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Создать промокод", fontWeight = FontWeight.Bold)
                }
            }

            if (promoCodes.isEmpty()) {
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
                                Icons.Outlined.ConfirmationNumber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text("Промокодов пока нет", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Создайте первый код скидки со сроком действия и минимальной суммой заказа.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(promoCodes, key = { it.id.ifBlank { it.code } }) { promo ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().testTag("admin_promo_${promo.code}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (promo.active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = promo.code,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (promo.active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "−${promo.discountPercent}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Switch(
                                    checked = promo.active,
                                    onCheckedChange = { onTogglePromo(promo.id, it) }
                                )
                            }
                            if (promo.description.isNotBlank()) {
                                Text(promo.description, style = MaterialTheme.typography.bodySmall)
                            }
                            val meta = buildList {
                                if (promo.minOrderRub > 0L) add("От ${formatRub(promo.minOrderRub)}")
                                if (promo.startsAtLabel.isNotBlank() || promo.endsAtLabel.isNotBlank()) {
                                    add("Срок: ${promo.startsAtLabel.ifBlank { "—" }} → ${promo.endsAtLabel.ifBlank { "—" }}")
                                }
                            }.joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(onClick = { editingPromo = promo }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Редактировать", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { pendingDeleteId = promo.id }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.error)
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
private fun PromoEditorDialog(
    initial: PromoCodeEntity?,
    onDismiss: () -> Unit,
    onSave: (
        code: String,
        description: String,
        discountPercent: Long,
        minOrderRub: Long,
        startsAtLabel: String,
        endsAtLabel: String,
        active: Boolean
    ) -> Unit
) {
    var code by remember(initial) { mutableStateOf(initial?.code.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var discountText by remember(initial) { mutableStateOf(initial?.discountPercent?.takeIf { it > 0 }?.toString() ?: "10") }
    var minOrderText by remember(initial) { mutableStateOf(initial?.minOrderRub?.takeIf { it > 0 }?.toString() ?: "0") }
    var startsAt by remember(initial) { mutableStateOf(initial?.startsAtLabel.orEmpty()) }
    var endsAt by remember(initial) { mutableStateOf(initial?.endsAtLabel.orEmpty()) }
    var active by remember(initial) { mutableStateOf(initial?.active ?: true) }

    val parsedDiscount = discountText.filter { it.isDigit() }.toLongOrNull()?.coerceIn(1L, 90L) ?: 0L
    val parsedMinOrder = minOrderText.filter { it.isDigit() }.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
    val cleanCode = code.trim().uppercase().replace(" ", "")
    val canSave = cleanCode.length >= 2 && parsedDiscount in 1L..90L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Новый промокод" else "Редактировать промокод") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(24) },
                    label = { Text("Код (напр. YEREVAN10) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth().testTag("promo_code_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(120) },
                    label = { Text("Описание акции") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Скидка % (1–90) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("promo_discount_input")
                    )
                    OutlinedTextField(
                        value = minOrderText,
                        onValueChange = { minOrderText = it.filter(Char::isDigit).take(9) },
                        label = { Text("Мин. заказ (֏)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startsAt,
                        onValueChange = { startsAt = it.take(20) },
                        label = { Text("Начало (напр. 01.05)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endsAt,
                        onValueChange = { endsAt = it.take(20) },
                        label = { Text("Конец (напр. 31.05)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Активен сейчас", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = { onSave(cleanCode, description.trim(), parsedDiscount, parsedMinOrder, startsAt.trim(), endsAt.trim(), active) },
                modifier = Modifier.testTag("promo_save_button")
            ) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
