package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FurnitureProduct
import com.example.data.model.SortOption
import com.example.i18n.LocalAppStrings
import com.example.ui.viewmodel.CatalogFilterState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CatalogFilterSheet(
    currentFilter: CatalogFilterState,
    allProducts: List<FurnitureProduct>,
    onDismiss: () -> Unit,
    onApply: (
        onlyInStock: Boolean,
        minPriceRub: Long?,
        maxPriceRub: Long?,
        selectedMaterials: Set<String>,
        selectedColors: Set<String>
    ) -> Unit,
    onReset: () -> Unit,
    onSortOptionChange: (SortOption) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableMaterials = remember(allProducts) {
        allProducts.flatMap { p ->
            listOf(p.frameMaterial, p.upholsteryMaterial)
                .flatMap { it.split(",", "/", "·") }
                .map { it.trim() }
                .filter { it.length in 2..32 }
        }.distinct().sorted().take(18)
    }
    val availableColors = remember(allProducts) {
        allProducts.flatMap { p -> p.finishes.map { it.name.trim() } }
            .filter { it.length in 2..28 }
            .distinct()
            .sorted()
            .take(18)
    }

    var selectedSortOption by remember(currentFilter) { mutableStateOf(currentFilter.sortOption) }
    var onlyInStock by remember(currentFilter) { mutableStateOf(currentFilter.onlyInStock) }
    var minPriceText by remember(currentFilter) { mutableStateOf(currentFilter.minPriceRub?.toString().orEmpty()) }
    var maxPriceText by remember(currentFilter) { mutableStateOf(currentFilter.maxPriceRub?.toString().orEmpty()) }
    var selectedMaterials by remember(currentFilter) { mutableStateOf(currentFilter.selectedMaterials) }
    var selectedColors by remember(currentFilter) { mutableStateOf(currentFilter.selectedColors) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Фильтр и сортировка",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Сортировка", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SortOption.entries.forEach { option ->
                        val selected = selectedSortOption == option
                        FilterChip(
                            selected = selected,
                            onClick = { selectedSortOption = option },
                            label = { Text(strings.sortOptionLabel(option)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("sort_chip_${option.name.lowercase()}")
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Только в наличии", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Скрыть товары, которые закончились на складе",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = onlyInStock,
                    onCheckedChange = { onlyInStock = it },
                    modifier = Modifier.testTag("filter_in_stock_switch")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Цена (֏)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = minPriceText,
                        onValueChange = { minPriceText = it.filter(Char::isDigit).take(9) },
                        label = { Text("От") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("filter_min_price_input")
                    )
                    OutlinedTextField(
                        value = maxPriceText,
                        onValueChange = { maxPriceText = it.filter(Char::isDigit).take(9) },
                        label = { Text("До") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("filter_max_price_input")
                    )
                }
            }

            if (availableMaterials.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Материал", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableMaterials.forEach { mat ->
                            val selected = selectedMaterials.contains(mat)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedMaterials = if (selected) selectedMaterials - mat else selectedMaterials + mat
                                },
                                label = { Text(mat) }
                            )
                        }
                    }
                }
            }

            if (availableColors.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Цвет и отделка", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableColors.forEach { colorName ->
                            val selected = selectedColors.contains(colorName)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedColors = if (selected) selectedColors - colorName else selectedColors + colorName
                                },
                                label = { Text(colorName) }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onReset()
                        onSortOptionChange(SortOption.POPULAR)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("filter_reset_button")
                ) {
                    Text("Сбросить")
                }
                Button(
                    onClick = {
                        val minP = minPriceText.toLongOrNull()
                        val maxP = maxPriceText.toLongOrNull()
                        onSortOptionChange(selectedSortOption)
                        onApply(onlyInStock, minP, maxP, selectedMaterials, selectedColors)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp).testTag("filter_apply_button")
                ) {
                    Text("Применить")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
