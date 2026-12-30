package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings

@Composable
fun AddSavedAddressDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        label: String,
        country: String,
        region: String,
        city: String,
        village: String,
        street: String,
        houseNumber: String,
        houseDrop: String,
        building: String,
        floor: String,
        apartment: String,
        entranceNote: String,
        primaryFlag: Boolean
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var label by remember { mutableStateOf("Дом") }
    var country by remember { mutableStateOf("Армения") }
    var region by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var houseNumber by remember { mutableStateOf("") }
    var houseDrop by remember { mutableStateOf("") }
    var building by remember { mutableStateOf("") }
    var floor by remember { mutableStateOf("") }
    var apartment by remember { mutableStateOf("") }
    var entranceNote by remember { mutableStateOf("") }
    var isPrimary by remember { mutableStateOf(true) }

    val canSubmit = label.isNotBlank() && (city.isNotBlank() || village.isNotBlank()) && street.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addressesTitle, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Название (Дом, Офис)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("addr_label_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text(strings.fieldCountry) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("addr_country_input")
                    )
                    OutlinedTextField(
                        value = region,
                        onValueChange = { region = it },
                        label = { Text(strings.fieldRegion) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("addr_region_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text(strings.fieldCity) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("addr_city_input")
                    )
                    OutlinedTextField(
                        value = village,
                        onValueChange = { village = it },
                        label = { Text(strings.fieldVillage) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("addr_village_input")
                    )
                }
                OutlinedTextField(
                    value = street,
                    onValueChange = { street = it },
                    label = { Text("${strings.fieldStreet}*") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("addr_street_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = houseNumber,
                        onValueChange = { houseNumber = it },
                        label = { Text(strings.fieldHouse) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("addr_house_input")
                    )
                    OutlinedTextField(
                        value = houseDrop,
                        onValueChange = { houseDrop = it },
                        label = { Text(strings.fieldDrop) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("addr_drop_input")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = building,
                        onValueChange = { building = it },
                        label = { Text(strings.fieldBuilding) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("addr_building_input")
                    )
                    OutlinedTextField(
                        value = floor,
                        onValueChange = { floor = it },
                        label = { Text(strings.fieldFloor) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("addr_floor_input")
                    )
                    OutlinedTextField(
                        value = apartment,
                        onValueChange = { apartment = it },
                        label = { Text(strings.fieldApartment) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("addr_apartment_input")
                    )
                }
                OutlinedTextField(
                    value = entranceNote,
                    onValueChange = { entranceNote = it },
                    label = { Text(strings.commentLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isPrimary,
                        onCheckedChange = { isPrimary = it }
                    )
                    Text("Основной адрес", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        label,
                        country,
                        region,
                        city,
                        village,
                        street,
                        houseNumber,
                        houseDrop,
                        building,
                        floor,
                        apartment,
                        entranceNote,
                        isPrimary
                    )
                    onDismiss()
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_add_address")
            ) {
                Text(strings.doneBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}

@Composable
fun AddMaskedCardDialog(
    onDismiss: () -> Unit,
    onConfirm: (rawNumber: String, expiry: String, holderName: String, cvc: String, primaryFlag: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var holderName by remember { mutableStateOf("") }
    var cardDigits by remember { mutableStateOf("") }
    var expiryDigits by remember { mutableStateOf("") }
    var cvcDigits by remember { mutableStateOf("") }
    var isPrimary by remember { mutableStateOf(true) }
    var submittedAttempt by remember { mutableStateOf(false) }

    val holderValid = holderName.trim().length >= 2
    val numberLengthValid = cardDigits.length == 16
    val luhnValid = numberLengthValid && isValidCardLuhn(cardDigits)
    val expiryMonth = expiryDigits.take(2).toIntOrNull() ?: 0
    val expiryYearTwo = expiryDigits.drop(2).toIntOrNull() ?: -1
    val expiryFormatValid = expiryDigits.length == 4 && expiryMonth in 1..12
    val expiryNotPast = expiryFormatValid && isCardExpiryNotPast(expiryMonth, expiryYearTwo)
    val expiryValid = expiryFormatValid && expiryNotPast
    val cvcValid = cvcDigits.length in 3..4
    val canSubmit = holderValid && luhnValid && expiryValid && cvcValid

    val detectedBrand = remember(cardDigits) {
        val prefix4 = cardDigits.take(4).toIntOrNull() ?: 0
        when {
            cardDigits.isEmpty() -> ""
            prefix4 in 2200..2204 -> "Мир"
            cardDigits.startsWith("4") -> "Visa"
            cardDigits.startsWith("5") || cardDigits.startsWith("2") -> "Mastercard"
            else -> "Card"
        }
    }

    val formattedExpiry = if (expiryDigits.length >= 2) {
        "${expiryDigits.take(2)}/${expiryDigits.drop(2)}"
    } else {
        expiryDigits
    }

    val errorHint = when {
        !submittedAttempt && holderName.isEmpty() && cardDigits.isEmpty() && expiryDigits.isEmpty() && cvcDigits.isEmpty() -> null
        !holderValid && (submittedAttempt || holderName.isNotEmpty()) -> strings.cardErrorOwner
        !numberLengthValid && (submittedAttempt || cardDigits.isNotEmpty()) -> strings.cardErrorNumber
        numberLengthValid && !luhnValid -> strings.cardErrorLuhn
        !expiryFormatValid && (submittedAttempt || expiryDigits.isNotEmpty()) -> strings.cardErrorExpiry
        expiryFormatValid && !expiryNotPast -> strings.cardErrorExpired
        !cvcValid && (submittedAttempt || cvcDigits.isNotEmpty()) -> strings.cardErrorCvc
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.cardDialogTitle, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.cardDialogSecurityNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // 1. Имя и фамилия владельца карты (на самом верху)
                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it.take(50) },
                    label = { Text(strings.cardOwnerFullNameLabel) },
                    placeholder = { Text("NAME SURNAME") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Text
                    ),
                    singleLine = true,
                    isError = submittedAttempt && !holderValid,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("card_holder_input")
                )

                // 2. Номер карты (16 цифр) с автоматическим форматом 4-4-4-4 и проверкой Луна
                OutlinedTextField(
                    value = cardDigits,
                    onValueChange = { raw ->
                        cardDigits = raw.filter { it.isDigit() }.take(16)
                    },
                    label = { Text(strings.cardNumberLabel) },
                    placeholder = { Text("0000 0000 0000 0000") },
                    trailingIcon = {
                        Text(
                            text = if (detectedBrand.isNotEmpty()) "$detectedBrand · ${cardDigits.length}/16" else "${cardDigits.length}/16",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (luhnValid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                    },
                    visualTransformation = remember { CardNumberVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = (numberLengthValid && !luhnValid) || (submittedAttempt && !luhnValid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("card_number_input")
                )

                // 3. Срок ММ/ГГ
                OutlinedTextField(
                    value = expiryDigits,
                    onValueChange = { raw ->
                        expiryDigits = raw.filter { it.isDigit() }.take(4)
                    },
                    label = { Text(strings.cardExpiryLabel) },
                    placeholder = { Text("MM/YY") },
                    visualTransformation = remember { ExpiryVisualTransformation() },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = (expiryFormatValid && !expiryNotPast) || (submittedAttempt && !expiryValid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("card_expiry_input")
                )

                // 4. Держатель => CVC / CVV (3–4 цифры)
                OutlinedTextField(
                    value = cvcDigits,
                    onValueChange = { raw ->
                        cvcDigits = raw.filter { it.isDigit() }.take(4)
                    },
                    label = { Text(strings.cardCvcLabel) },
                    placeholder = { Text("•••") },
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = submittedAttempt && !cvcValid,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("card_cvc_input")
                )

                if (errorHint != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                // 5. Основная карта для оплаты
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isPrimary = !isPrimary }
                        .padding(vertical = 4.dp)
                        .testTag("card_primary_row")
                ) {
                    Checkbox(
                        checked = isPrimary,
                        onCheckedChange = { isPrimary = it },
                        modifier = Modifier.testTag("card_primary_checkbox")
                    )
                    Text(strings.cardPrimaryLabel, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    submittedAttempt = true
                    if (canSubmit) {
                        onConfirm(cardDigits, formattedExpiry, holderName.trim(), cvcDigits, isPrimary)
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("confirm_add_card")
            ) {
                Text(strings.cardBindBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}

internal fun isValidCardLuhn(digits: String): Boolean {
    if (digits.length != 16 || digits.any { !it.isDigit() }) return false
    var sum = 0
    var doubleDigit = false
    for (i in digits.lastIndex downTo 0) {
        var d = digits[i] - '0'
        if (doubleDigit) {
            d *= 2
            if (d > 9) d -= 9
        }
        sum += d
        doubleDigit = !doubleDigit
    }
    return sum % 10 == 0
}

internal fun isCardExpiryNotPast(month: Int, yearTwoDigits: Int): Boolean {
    if (month !in 1..12 || yearTwoDigits !in 0..99) return false
    val cal = java.util.Calendar.getInstance()
    val currentYear = cal.get(java.util.Calendar.YEAR) % 100
    val currentMonth = cal.get(java.util.Calendar.MONTH) + 1
    return yearTwoDigits > currentYear || (yearTwoDigits == currentYear && month >= currentMonth)
}

private class CardNumberVisualTransformation : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val trimmed = text.text.take(16)
        val out = buildString {
            for (i in trimmed.indices) {
                append(trimmed[i])
                if ((i + 1) % 4 == 0 && i != 15) append(' ')
            }
        }
        val offsetTranslator = object : androidx.compose.ui.text.input.OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safe = offset.coerceIn(0, trimmed.length)
                return when {
                    safe <= 4 -> safe
                    safe <= 8 -> safe + 1
                    safe <= 12 -> safe + 2
                    else -> safe + 3
                }.coerceAtMost(out.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, out.length)
                return when {
                    safe <= 4 -> safe
                    safe <= 9 -> safe - 1
                    safe <= 14 -> safe - 2
                    else -> safe - 3
                }.coerceIn(0, trimmed.length)
            }
        }
        return androidx.compose.ui.text.input.TransformedText(
            androidx.compose.ui.text.AnnotatedString(out),
            offsetTranslator
        )
    }
}

private class ExpiryVisualTransformation : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val trimmed = text.text.take(4)
        val out = if (trimmed.length >= 2) {
            "${trimmed.take(2)}/${trimmed.drop(2)}"
        } else {
            trimmed
        }
        val offsetTranslator = object : androidx.compose.ui.text.input.OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safe = offset.coerceIn(0, trimmed.length)
                return (if (safe <= 2) safe else safe + 1).coerceAtMost(out.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, out.length)
                return (if (safe <= 2) safe else safe - 1).coerceIn(0, trimmed.length)
            }
        }
        return androidx.compose.ui.text.input.TransformedText(
            androidx.compose.ui.text.AnnotatedString(out),
            offsetTranslator
        )
    }
}
