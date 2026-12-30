package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.admin.data.model.FirestoreProductEntity
import com.example.admin.data.model.FurnitureCategory
import com.example.admin.data.model.formatRub
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.ui.components.FurnitureProductVisual
import com.example.admin.ui.viewmodel.UiState

data class AdminLinkableProduct(
    val id: String,
    val title: String,
    val subtitle: String,
    val article: String,
    val category: FurnitureCategory,
    val priceRub: Long,
    val imageKey: String,
    val coverImageData: String,
    val accentHex: Long,
    val published: Boolean = true
)

fun buildLinkableProducts(productsState: UiState<List<FirestoreProductEntity>>): List<AdminLinkableProduct> {
    val firestoreProducts = (productsState as? UiState.Success)?.data.orEmpty()
    val merged = linkedMapOf<String, AdminLinkableProduct>()

    firestoreProducts.forEach { prod ->
        val prodId = prod.id.ifBlank { prod.article }
        if (prodId.isNotBlank()) {
            merged[prodId] = AdminLinkableProduct(
                id = prodId,
                title = prod.title,
                subtitle = prod.subtitle,
                article = prod.article,
                category = FurnitureCategory.safeParse(prod.category),
                priceRub = prod.priceRub,
                imageKey = prod.imageKey,
                coverImageData = prod.coverImageData,
                accentHex = prod.finishHex,
                published = prod.published
            )
        }
    }

    return merged.values.toList()
}

@Composable
fun AdminSliderProductPickerDialog(
    products: List<AdminLinkableProduct>,
    selectedProductId: String,
    onSelect: (AdminLinkableProduct) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAdminStrings.current
    var query by remember { mutableStateOf("") }

    val filtered = remember(products, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) {
            products
        } else {
            products.filter { item ->
                item.title.lowercase().contains(q) ||
                    item.article.lowercase().contains(q) ||
                    item.subtitle.lowercase().contains(q) ||
                    strings.categoryLabel(item.category).lowercase().contains(q)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(16.dp)
                .testTag("slider_product_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.sliderProductPickerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text(strings.sliderProductSearchHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("slider_product_search_input")
                )

                if (filtered.isEmpty()) {
                    Text(
                        text = strings.noProductsFound,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            val isSelected = item.id == selectedProductId
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelect(item) }
                                    .testTag("slider_pick_product_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FurnitureProductVisual(
                                        imageKey = item.imageKey,
                                        accentColor = Color(item.accentHex),
                                        contentDescription = item.title,
                                        coverImageData = item.coverImageData,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${strings.articlePrefix}: ${item.article} · ${strings.categoryLabel(item.category)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatRub(item.priceRub),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(strings.closeBtn)
                    }
                }
            }
        }
    }
}
