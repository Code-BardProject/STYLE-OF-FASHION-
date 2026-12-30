package com.example.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.admin.BuildConfig
import com.example.admin.data.model.AdminProfileEntity
import com.example.admin.data.model.StoreAddressEntity
import com.example.admin.data.model.StoreSettingsEntity
import com.example.admin.i18n.AdminLanguage
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.notifications.AdminNotificationHelper
import com.example.admin.ui.components.StilModyBrandHeader
import com.example.admin.ui.components.StilModyDeerCrest
import com.example.admin.ui.components.decodeCoilImageModel

@Composable
fun AdminRegistrationGateScreen(
    currentUserId: String,
    userEmail: String,
    isBusy: Boolean,
    onRegisterAdmin: (displayName: String, roleTitle: String, phone: String, branchShowroomId: String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAdminStrings.current
    var displayName by remember { mutableStateOf("Управляющий Стиль Моды") }
    var roleTitle by remember { mutableStateOf("Владелец магазина") }
    var phone by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StilModyDeerCrest(size = 48.dp)
                Column {
                    Text(
                        text = strings.brandSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(strings.gateTitle, style = MaterialTheme.typography.headlineLarge)
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = String.format(strings.gateSubtitle, userEmail) + "\nUID: $currentUserId",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(strings.gateDisplayNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_reg_name")
                    )
                    OutlinedTextField(
                        value = roleTitle,
                        onValueChange = { roleTitle = it },
                        label = { Text(strings.gateRoleLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings.gatePhoneLabel) },
                        placeholder = { Text("+374 99 000000") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onRegisterAdmin(displayName, roleTitle, phone, "") },
                        enabled = !isBusy && displayName.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_register_submit")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Text(strings.gateActivateBtn)
                        }
                    }
                    Text(
                        text = String.format(strings.gateDeniedDesc, currentUserId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.gateLogoutBtn)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSettingsScreen(
    adminProfile: AdminProfileEntity?,
    currentUserId: String,
    userEmail: String,
    storeSettings: StoreSettingsEntity,
    storeAddresses: List<StoreAddressEntity> = emptyList(),
    payoutCardsCount: Int = 0,
    unreadChatsCount: Int = 0,
    isBusy: Boolean,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    isDarkTheme: Boolean,
    currentLanguage: AdminLanguage,
    onSelectLanguage: (AdminLanguage) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onOpenProfileEdit: () -> Unit = {},
    onOpenStoreAddresses: () -> Unit = {},
    onOpenPayoutCards: () -> Unit = {},
    onOpenAnalyticsHub: () -> Unit = {},
    onOpenPromoManager: () -> Unit = {},
    onOpenDeveloperFeedback: () -> Unit = {},
    onSaveStoreSettings: (
        storeName: String,
        supportPhone: String,
        supportEmail: String,
        freeThresholdRub: Long,
        deliveryFeeRub: Long,
        promoLabel: String,
        globalDiscountPercent: Long,
        promoEnabled: Boolean,
        whatsapp: String,
        viber: String,
        telegram: String,
        facebook: String,
        instagram: String,
        pinterest: String,
        youtube: String,
        linkedin: String,
        tiktok: String
    ) -> Unit,
    onGrantAdminAccess: (targetUid: String, name: String, email: String, roleTitle: String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAdminStrings.current
    val context = LocalContext.current

    var storeName by remember(storeSettings.storeName) { mutableStateOf(storeSettings.storeName) }
    var supportPhone by remember(storeSettings.supportPhone) { mutableStateOf(storeSettings.supportPhone) }
    var supportEmail by remember(storeSettings.supportEmail) { mutableStateOf(storeSettings.supportEmail) }
    var whatsapp by remember(storeSettings.whatsapp) { mutableStateOf(storeSettings.whatsapp) }
    var viber by remember(storeSettings.viber) { mutableStateOf(storeSettings.viber) }
    var telegram by remember(storeSettings.telegram) { mutableStateOf(storeSettings.telegram) }
    var facebook by remember(storeSettings.facebook) { mutableStateOf(storeSettings.facebook) }
    var instagram by remember(storeSettings.instagram) { mutableStateOf(storeSettings.instagram) }
    var pinterest by remember(storeSettings.pinterest) { mutableStateOf(storeSettings.pinterest) }
    var youtube by remember(storeSettings.youtube) { mutableStateOf(storeSettings.youtube) }
    var linkedin by remember(storeSettings.linkedin) { mutableStateOf(storeSettings.linkedin) }
    var tiktok by remember(storeSettings.tiktok) { mutableStateOf(storeSettings.tiktok) }

    var teamUid by remember { mutableStateOf("") }
    var teamName by remember { mutableStateOf("") }
    var teamEmail by remember { mutableStateOf("") }
    var teamRole by remember { mutableStateOf("Менеджер каталога") }

    var showSoundDialog by remember { mutableStateOf(false) }
    var selectedSound by remember { mutableStateOf(AdminNotificationHelper.getSelectedSound(context)) }
    var vibrationEnabled by remember { mutableStateOf(AdminNotificationHelper.isVibrationEnabled(context)) }

    if (showSoundDialog) {
        AdminNotificationSoundDialog(
            selectedSound = selectedSound,
            vibrationEnabled = vibrationEnabled,
            onSelectSound = { fileName ->
                AdminNotificationHelper.setSelectedSound(context, fileName)
                selectedSound = fileName
                AdminNotificationHelper.previewSound(context, fileName)
            },
            onToggleVibration = { enabled ->
                AdminNotificationHelper.setVibrationEnabled(context, enabled)
                vibrationEnabled = enabled
                if (enabled) {
                    AdminNotificationHelper.vibrate(context)
                }
            },
            onDismiss = { showSoundDialog = false }
        )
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
                    .fillMaxSize()
                    .testTag("admin_settings_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    StilModyBrandHeader(subtitle = strings.settingsTitle, isAdminBadge = true)
                }

                // Compact Admin Profile Card (Avatar + Name Surname + Email + Top-right Pencil Button)
                item {
                    val resolvedName = adminProfile?.resolvedFullName().orEmpty().ifBlank { "Администратор" }
                    val resolvedEmail = adminProfile?.email?.ifBlank { userEmail }.orEmpty().ifBlank { userEmail }
                    val decodedAvatar = remember(adminProfile?.avatarDataUri) {
                        decodeCoilImageModel(adminProfile?.avatarDataUri.orEmpty())
                    }

                    Surface(
                        onClick = onOpenProfileEdit,
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_profile_summary_card")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primary,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.82f)
                                            )
                                        )
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 52.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f))
                                            .border(2.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (decodedAvatar != null) {
                                            AsyncImage(
                                                model = decodedAvatar,
                                                contentDescription = strings.profileAvatarLabel,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.Person,
                                                contentDescription = strings.profileAvatarLabel,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = resolvedName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (resolvedEmail.isNotBlank()) {
                                            Text(
                                                text = resolvedEmail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = onOpenProfileEdit,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 4.dp, end = 4.dp)
                                        .testTag("admin_edit_profile_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = strings.editProfileDesc,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple(storeAddresses.size.toString(), "Адреса", onOpenStoreAddresses),
                                    Triple(payoutCardsCount.toString(), "Карты", onOpenPayoutCards),
                                    Triple(unreadChatsCount.toString(), "Чаты", onOpenAnalyticsHub)
                                ).forEach { (value, label, action) ->
                                    Surface(
                                        onClick = action,
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = value,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Store Addresses Entry Card ("Создать адрес магазина")
                item {
                    Surface(
                        onClick = onOpenStoreAddresses,
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_open_store_addresses")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddLocationAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = strings.createStoreAddressBtn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${strings.storeAddressesTitle}: ${storeAddresses.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = strings.createStoreAddressBtn,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3-Language Switcher (Русский default, Հայերեն, English)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column {
                                    Text(strings.languageSectionTitle, style = MaterialTheme.typography.titleMedium)
                                    Text(strings.languageSectionDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdminLanguage.entries.forEach { lang ->
                                    val active = currentLanguage == lang
                                    Surface(
                                        onClick = { onSelectLanguage(lang) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.weight(1f).testTag("admin_lang_${lang.code}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
                                        ) {
                                            Text(
                                                text = lang.nativeName,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Dynamic Sound & Vibration Picker Trigger Card
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { showSoundDialog = true }
                            .testTag("admin_sound_settings_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(strings.soundSectionTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            val notifGranted = AdminNotificationHelper.hasNotificationPermission(context)
                            Text(
                                text = if (notifGranted) strings.soundStatusActive else strings.soundStatusPermissionNeeded,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = String.format(
                                    strings.soundSelectedLabel,
                                    selectedSound.takeIf { it.isNotBlank() }?.let {
                                        AdminNotificationHelper.formatSoundDisplayName(it)
                                    } ?: "—"
                                ) + " · " + if (vibrationEnabled) strings.soundVibrationOn else strings.soundVibrationOff,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = strings.soundPickerHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { showSoundDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_open_sound_picker_button")
                            ) {
                                Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.chooseSoundBtn)
                            }
                        }
                    }
                }

                // Store Rules & Global Catalog Promotion
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(strings.storeRulesTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = strings.currencyBadgeAmd,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            OutlinedTextField(
                                value = storeName,
                                onValueChange = { storeName = it },
                                label = { Text(strings.storeNameLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = supportPhone,
                                onValueChange = { supportPhone = it },
                                label = { Text(strings.phoneLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = supportEmail,
                                onValueChange = { supportEmail = it },
                                label = { Text(strings.emailLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Text(
                                text = "Мессенджеры и соцсети (видны покупателю в разделе «Чат поддержки»)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            OutlinedTextField(
                                value = whatsapp,
                                onValueChange = { whatsapp = it.take(200) },
                                label = { Text("WhatsApp (телефон или ссылка)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_contact_whatsapp")
                            )
                            OutlinedTextField(
                                value = viber,
                                onValueChange = { viber = it.take(200) },
                                label = { Text("Viber (телефон или ссылка)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_contact_viber")
                            )
                            OutlinedTextField(
                                value = telegram,
                                onValueChange = { telegram = it.take(200) },
                                label = { Text("Telegram (@username или ссылка)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_contact_telegram")
                            )
                            OutlinedTextField(
                                value = facebook,
                                onValueChange = { facebook = it.take(200) },
                                label = { Text("Facebook") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_contact_facebook")
                            )
                            OutlinedTextField(
                                value = instagram,
                                onValueChange = { instagram = it.take(200) },
                                label = { Text("Instagram") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_contact_instagram")
                            )
                            OutlinedTextField(
                                value = pinterest,
                                onValueChange = { pinterest = it.take(200) },
                                label = { Text("Pinterest") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_contact_pinterest")
                            )
                            OutlinedTextField(
                                value = youtube,
                                onValueChange = { youtube = it.take(200) },
                                label = { Text("YouTube") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_contact_youtube")
                            )
                            OutlinedTextField(
                                value = linkedin,
                                onValueChange = { linkedin = it.take(200) },
                                label = { Text("LinkedIn") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_contact_linkedin")
                            )
                            OutlinedTextField(
                                value = tiktok,
                                onValueChange = { tiktok = it.take(200) },
                                label = { Text("TikTok") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_contact_tiktok")
                            )

                            Surface(
                                onClick = onOpenPromoManager,
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().testTag("admin_open_promos_shortcut")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalOffer,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Акции и промокоды",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (storeSettings.promoEnabled && storeSettings.globalDiscountPercent > 0L) {
                                                "Общая акция включена (−${storeSettings.globalDiscountPercent}%) · Нажмите, чтобы управлять"
                                            } else {
                                                "Управление акциями каталога, скидками на товары и промокодами"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onSaveStoreSettings(
                                        storeName,
                                        supportPhone,
                                        supportEmail,
                                        storeSettings.freeDeliveryThresholdRub,
                                        storeSettings.deliveryFeeRub,
                                        storeSettings.promoCodeLabel,
                                        storeSettings.globalDiscountPercent,
                                        storeSettings.promoEnabled,
                                        whatsapp,
                                        viber,
                                        telegram,
                                        facebook,
                                        instagram,
                                        pinterest,
                                        youtube,
                                        linkedin,
                                        tiktok
                                    )
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_save_store_settings")
                            ) { Text(strings.saveSettingsBtn) }
                        }
                    }
                }

                // Payout Bank Cards Entry Card (Карты для вывода средств, банки)
                item {
                    Surface(
                        onClick = onOpenPayoutCards,
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_open_payout_cards")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.CreditCard,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Банковская карта (вывод средств)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Банки Армении, ArCa / Visa / Mastercard · карт: $payoutCardsCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Открыть банковские карты",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Analytics, Promo Codes & Customer Chats Quick Hub
                item {
                    Surface(
                        onClick = onOpenAnalyticsHub,
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_open_analytics_hub")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.BarChart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Аналитика, промокоды и чаты",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (unreadChatsCount > 0) "Непрочитанных сообщений: $unreadChatsCount" else "Выручка, популярные товары и переписка с клиентами",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Открыть аналитику",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Grant Admin Access
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(strings.grantAdminTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(strings.grantAdminDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedTextField(value = teamUid, onValueChange = { teamUid = it }, label = { Text(strings.grantAdminUidLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = teamName, onValueChange = { teamName = it }, label = { Text(strings.grantAdminNameLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = teamEmail, onValueChange = { teamEmail = it }, label = { Text(strings.grantAdminEmailLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = teamRole, onValueChange = { teamRole = it }, label = { Text(strings.gateRoleLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                            OutlinedButton(
                                onClick = {
                                    onGrantAdminAccess(teamUid, teamName, teamEmail, teamRole)
                                    teamUid = ""
                                    teamName = ""
                                    teamEmail = ""
                                },
                                enabled = !isBusy && teamUid.isNotBlank() && teamName.isNotBlank() && teamEmail.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text(strings.grantAdminBtn) }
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
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(strings.darkThemeTitle, style = MaterialTheme.typography.titleSmall)
                            }
                            Switch(checked = isDarkTheme, onCheckedChange = onToggleTheme)
                        }
                    }
                }

                // Developer Contacts & Feedback Entry Card
                item {
                    Surface(
                        onClick = onOpenDeveloperFeedback,
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_open_developer_feedback")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SupportAgent,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Контакты и обратная связь с разработчиком",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Сообщить об ошибке, предложить улучшение · dev@stilmody.am",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Открыть форму обратной связи",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signOutBtn)
                    }
                }

                item {
                    Text(
                        text = "Стиль Моды Admin · v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 12.dp)
                            .testTag("admin_app_version_label"),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminNotificationSoundDialog(
    selectedSound: String,
    vibrationEnabled: Boolean,
    onSelectSound: (String) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAdminStrings.current
    val availableSounds = remember { AdminNotificationHelper.listAvailableSounds(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(strings.soundDialogTitle)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.soundDialogSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (availableSounds.isEmpty()) {
                    Text(
                        text = strings.soundDialogEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableSounds, key = { it }) { fileName ->
                            val isSelected = selectedSound.equals(fileName, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectSound(fileName) }
                                    .testTag("admin_sound_option_$fileName")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { onSelectSound(fileName) }
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.MusicNote,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = AdminNotificationHelper.formatSoundDisplayName(fileName),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.vibrationToggleLabel,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = vibrationEnabled,
                        onCheckedChange = onToggleVibration,
                        modifier = Modifier.testTag("admin_vibration_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("admin_sound_done_button")
            ) {
                Text(strings.doneBtn)
            }
        }
    )
}
