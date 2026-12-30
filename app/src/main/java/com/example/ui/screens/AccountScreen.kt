package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.model.FurnitureProduct
import com.example.data.model.MaskedCardEntity
import com.example.data.model.OrderEntity
import com.example.data.model.SavedAddressEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.media.AvatarImageHelper
import com.example.notifications.NotificationAlertEngine
import com.example.ui.components.StilModyDeerCrest
import com.example.ui.components.rememberCoilImageModel
import com.example.ui.components.rememberTactileState
import com.example.ui.components.tactileCardGestures
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

private enum class AccountSubScreen {
    HUB,
    PERSONAL,
    SECURITY,
    LANGUAGE,
    NOTIFICATIONS,
    ADDRESSES,
    CARDS,
    THEME,
    SUPPORT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    userEmail: String,
    userPhotoUrl: String?,
    profileState: UiState<UserProfile?>,
    products: List<FurnitureProduct>,
    favorites: Set<String>,
    savedAddresses: List<SavedAddressEntity>,
    maskedCards: List<MaskedCardEntity>,
    ordersState: UiState<List<OrderEntity>>,
    isSavingProfile: Boolean,
    isUploadingAvatar: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    isDarkTheme: Boolean,
    hasNotificationPermission: Boolean = true,
    fcmTokenRegistered: Boolean = false,
    currentLanguage: AppLanguage = AppLanguage.RU,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onToggleTheme: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit = {},
    onUploadAvatar: (String) -> Unit = {},
    onClearAvatar: () -> Unit = {},
    onSaveProfile: (
        name: String,
        phone: String,
        country: String,
        region: String,
        city: String,
        village: String,
        street: String,
        houseNumber: String,
        houseDrop: String,
        building: String,
        floor: String,
        apartment: String
    ) -> Unit,
    onAddAddress: (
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
    ) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onAddCard: (rawNumber: String, expiry: String, holderName: String, cvc: String, primaryFlag: Boolean) -> Unit,
    onDeleteCard: (String) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenFavorites: () -> Unit = {},
    supportPhone: String = "+374 99 000-000",
    supportEmail: String = "care@stilmody.am",
    storeSettings: StoreSettingsEntity = StoreSettingsEntity(
        supportPhone = supportPhone,
        supportEmail = supportEmail
    ),
    unreadChatRepliesCount: Int = 0,
    onOpenSupportChat: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val profile = (profileState as? UiState.Success)?.data

    var currentSubScreen by rememberSaveable { mutableStateOf(AccountSubScreen.HUB) }

    val initialParts = remember(profile?.displayName) {
        val trimmed = profile?.displayName?.trim().orEmpty()
        val idx = trimmed.indexOf(' ')
        if (idx > 0) trimmed.substring(0, idx) to trimmed.substring(idx + 1).trim()
        else trimmed to ""
    }
    var firstNameInput by remember(profile?.displayName) { mutableStateOf(initialParts.first) }
    var lastNameInput by remember(profile?.displayName) { mutableStateOf(initialParts.second) }
    var phoneInput by remember(profile?.phone) { mutableStateOf(profile?.phone ?: "") }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = AvatarImageHelper.encodeAvatarDataUri(context, uri)
                if (!encoded.isNullOrBlank()) {
                    onUploadAvatar(encoded)
                }
            }
        }
    }

    val displayedAvatar = profile?.avatarDataUri?.takeIf { it.isNotBlank() } ?: userPhotoUrl
    val decodedAvatarModel = rememberCoilImageModel(displayedAvatar ?: "")

    var showAddressDialog by remember { mutableStateOf(false) }
    var showCardDialog by remember { mutableStateOf(false) }
    var showAvatarOptionsDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    var selectedSound by remember { mutableStateOf(NotificationAlertEngine.getSelectedSound(context)) }
    var soundEnabled by remember { mutableStateOf(NotificationAlertEngine.isSoundEnabled(context)) }
    var vibrationEnabled by remember { mutableStateOf(NotificationAlertEngine.isVibrationEnabled(context)) }

    if (showAvatarOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showAvatarOptionsDialog = false },
            title = { Text("Фотография профиля") },
            text = { Text("Выберите новое фото с устройства или удалите текущий аватар.") },
            confirmButton = {
                Button(onClick = {
                    showAvatarOptionsDialog = false
                    avatarPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }) {
                    Text("Выбрать фото")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!profile?.avatarDataUri.isNullOrBlank()) {
                        TextButton(onClick = {
                            onClearAvatar()
                            showAvatarOptionsDialog = false
                        }) {
                            Text("Удалить")
                        }
                    }
                    TextButton(onClick = { showAvatarOptionsDialog = false }) {
                        Text("Отмена")
                    }
                }
            }
        )
    }

    if (showSoundDialog) {
        CustomerNotificationSoundDialog(
            selectedSound = selectedSound,
            soundEnabled = soundEnabled,
            vibrationEnabled = vibrationEnabled,
            onToggleSound = { enabled ->
                NotificationAlertEngine.setSoundEnabled(context, enabled)
                soundEnabled = enabled
            },
            onSelectSound = { fileName ->
                NotificationAlertEngine.setSelectedSound(context, fileName)
                selectedSound = fileName
                if (soundEnabled) {
                    NotificationAlertEngine.previewSound(context, fileName)
                }
            },
            onToggleVibration = { enabled ->
                NotificationAlertEngine.setVibrationEnabled(context, enabled)
                vibrationEnabled = enabled
                if (enabled) {
                    NotificationAlertEngine.vibrate(context)
                }
            },
            onDismiss = { showSoundDialog = false }
        )
    }

    if (showAddressDialog) {
        AddSavedAddressDialog(
            onDismiss = { showAddressDialog = false },
            onConfirm = onAddAddress
        )
    }

    if (showCardDialog) {
        AddMaskedCardDialog(
            onDismiss = { showCardDialog = false },
            onConfirm = onAddCard
        )
    }

    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val favoritesCount = remember(favorites, products) {
        products.count { favorites.contains(it.id) }
    }
    val resolvedSettings = remember(storeSettings, supportPhone, supportEmail) {
        storeSettings.copy(
            supportPhone = storeSettings.supportPhone.ifBlank { supportPhone },
            supportEmail = storeSettings.supportEmail.ifBlank { supportEmail }
        )
    }
    val securityActive = SecurityPrefs.isAnyLockEnabled(context)

    Crossfade(
        targetState = currentSubScreen,
        animationSpec = tween(220),
        label = "accountSubScreen",
        modifier = modifier.fillMaxSize()
    ) { screen ->
        when (screen) {
            AccountSubScreen.HUB -> {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize()
                            .testTag("account_lazy_column"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StilModyDeerCrest(size = 44.dp)
                                Column {
                                    Text(
                                        text = "${strings.accountHeader} · ${strings.brandTagline}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.accountTitle,
                                        style = MaterialTheme.typography.displayMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }

                        // Hero Profile Card
                        item {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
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
                                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.80f)
                                                    )
                                                )
                                            )
                                            .padding(16.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            val avatarTactile = rememberTactileState(hoverScale = 1.05f, pressScale = 0.92f)
                                            Box(
                                                contentAlignment = Alignment.BottomEnd,
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .tactileCardGestures(
                                                        state = avatarTactile,
                                                        onClick = {
                                                            if (!isUploadingAvatar) {
                                                                avatarPickerLauncher.launch(
                                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                                )
                                                            }
                                                        },
                                                        onLongClick = {
                                                            if (!isUploadingAvatar) showAvatarOptionsDialog = true
                                                        }
                                                    )
                                                    .testTag("change_avatar_box")
                                            ) {
                                                if (decodedAvatarModel != null) {
                                                    AsyncImage(
                                                        model = decodedAvatarModel,
                                                        contentDescription = strings.avatarGalleryBadge,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .clip(CircleShape)
                                                            .border(2.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f), CircleShape)
                                                    )
                                                } else {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                                        modifier = Modifier.fillMaxSize()
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Person,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                                modifier = Modifier.size(34.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.tertiary,
                                                    shadowElevation = 2.dp,
                                                    modifier = Modifier.size(26.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        if (isUploadingAvatar) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(14.dp),
                                                                color = MaterialTheme.colorScheme.onTertiary,
                                                                strokeWidth = 2.dp
                                                            )
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Outlined.CameraAlt,
                                                                contentDescription = "Загрузить аватар",
                                                                tint = MaterialTheme.colorScheme.onTertiary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = profile?.displayName?.ifBlank { "Покупатель Стиль Моды" } ?: "Покупатель Стиль Моды",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = userEmail.ifBlank { profile?.email ?: "" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (!profile?.phone.isNullOrBlank()) {
                                                    Text(
                                                        text = profile.phone,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CabinetHeroStatPill(
                                            value = orders.size.toString(),
                                            label = "Заказы",
                                            onClick = { currentSubScreen = AccountSubScreen.PERSONAL },
                                            modifier = Modifier.weight(1f)
                                        )
                                        CabinetHeroStatPill(
                                            value = savedAddresses.size.toString(),
                                            label = "Адреса",
                                            onClick = { currentSubScreen = AccountSubScreen.ADDRESSES },
                                            modifier = Modifier.weight(1f)
                                        )
                                        CabinetHeroStatPill(
                                            value = favoritesCount.toString(),
                                            label = "Избранное",
                                            onClick = onOpenFavorites,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // Categorized Menu — every item opens a dedicated sub-page
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("cabinet_quick_menu")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "РАЗДЕЛЫ КАБИНЕТА",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                    CabinetMenuRow(
                                        icon = Icons.Outlined.Person,
                                        title = "Личные данные",
                                        subtitle = "Имя, фамилия и телефон для связи",
                                        onClick = { currentSubScreen = AccountSubScreen.PERSONAL },
                                        tag = "cabinet_menu_item_0"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    CabinetMenuRow(
                                        icon = Icons.Outlined.Security,
                                        title = "Настройки",
                                        subtitle = if (securityActive) "Безопасность · защита включена" else "Безопасность: ПИН-код, лицо, отпечаток",
                                        badge = if (securityActive) "Вкл" else null,
                                        onClick = { currentSubScreen = AccountSubScreen.SECURITY },
                                        tag = "cabinet_menu_item_1"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    CabinetMenuRow(
                                        icon = Icons.Outlined.Translate,
                                        title = "Язык и параметры аккаунта",
                                        subtitle = currentLanguage.nativeName,
                                        badge = currentLanguage.code.uppercase(),
                                        onClick = { currentSubScreen = AccountSubScreen.LANGUAGE },
                                        tag = "cabinet_menu_item_2"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    CabinetMenuRow(
                                        icon = Icons.Outlined.NotificationsActive,
                                        title = "Уведомления",
                                        subtitle = buildString {
                                            append(if (soundEnabled) "Звук вкл" else "Звук выкл")
                                            append(" · ")
                                            append(if (vibrationEnabled) "вибрация вкл" else "без вибрации")
                                        },
                                        badge = if (hasNotificationPermission && soundEnabled) "Вкл" else "Выкл",
                                        onClick = { currentSubScreen = AccountSubScreen.NOTIFICATIONS },
                                        tag = "cabinet_menu_item_3"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    CabinetMenuRow(
                                        icon = Icons.Outlined.LocationOn,
                                        title = "Адрес доставки",
                                        subtitle = if (savedAddresses.isEmpty()) "Добавить адрес дома или офиса" else savedAddresses.first().formattedFull(),
                                        badge = savedAddresses.size.toString(),
                                        onClick = { currentSubScreen = AccountSubScreen.ADDRESSES },
                                        tag = "cabinet_menu_item_4"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    CabinetMenuRow(
                                        icon = Icons.Outlined.CreditCard,
                                        title = "Банковская карта",
                                        subtitle = if (maskedCards.isEmpty()) "Привязать карту для оплаты" else "${maskedCards.first().brand} •••• ${maskedCards.first().last4}",
                                        badge = maskedCards.size.toString(),
                                        onClick = { currentSubScreen = AccountSubScreen.CARDS },
                                        tag = "cabinet_menu_item_5"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    CabinetMenuRow(
                                        icon = Icons.Outlined.FavoriteBorder,
                                        title = "Избранное",
                                        subtitle = "Открыть все сохранённые товары",
                                        badge = favoritesCount.toString(),
                                        onClick = onOpenFavorites,
                                        tag = "cabinet_menu_item_6"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    CabinetMenuRow(
                                        icon = Icons.Outlined.DarkMode,
                                        title = "Тема: день и ночь",
                                        subtitle = if (isDarkTheme) "Тёмный режим шоурума" else "Светлое оформление",
                                        onClick = { currentSubScreen = AccountSubScreen.THEME },
                                        tag = "cabinet_menu_item_8"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    CabinetMenuRow(
                                        icon = Icons.Outlined.SupportAgent,
                                        title = "Контакты и обратная связь",
                                        subtitle = "Чат с администратором и соцсети",
                                        badge = if (unreadChatRepliesCount > 0) unreadChatRepliesCount.toString() else null,
                                        onClick = { currentSubScreen = AccountSubScreen.SUPPORT },
                                        tag = "cabinet_menu_item_9"
                                    )
                                }
                            }
                        }

                        item {
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.signOutBtn)
                            }
                        }

                        item {
                            Text(
                                text = "Стиль Моды · v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 12.dp)
                                    .testTag("customer_app_version_label"),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            AccountSubScreen.PERSONAL -> {
                BackHandler { currentSubScreen = AccountSubScreen.HUB }
                Column(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CabinetSubScreenHeader(
                        title = "Личные данные",
                        subtitle = "Профиль покупателя",
                        onBack = { currentSubScreen = AccountSubScreen.HUB }
                    )
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize()
                            .testTag("personal_subscreen_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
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
                                    Text(
                                        text = "Профиль",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    OutlinedTextField(
                                        value = firstNameInput,
                                        onValueChange = { firstNameInput = it },
                                        label = { Text("Имя") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("profile_first_name_input")
                                    )
                                    OutlinedTextField(
                                        value = lastNameInput,
                                        onValueChange = { lastNameInput = it },
                                        label = { Text("Фамилия") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("profile_last_name_input")
                                    )
                                    OutlinedTextField(
                                        value = phoneInput,
                                        onValueChange = { phoneInput = it },
                                        label = { Text("Телефон для связи") },
                                        placeholder = { Text("+374 99 000-000") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("profile_phone_input")
                                    )
                                    OutlinedButton(
                                        onClick = { showAvatarOptionsDialog = true },
                                        enabled = !isUploadingAvatar,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (isUploadingAvatar) "Сохранение фото..." else "Изменить фото профиля")
                                    }
                                    Button(
                                        onClick = {
                                            val combinedName = listOf(firstNameInput.trim(), lastNameInput.trim())
                                                .filter { it.isNotBlank() }
                                                .joinToString(" ")
                                            onSaveProfile(
                                                combinedName,
                                                phoneInput.trim(),
                                                profile?.country.orEmpty().ifBlank { "Армения" },
                                                profile?.region.orEmpty(),
                                                profile?.city.orEmpty(),
                                                profile?.village.orEmpty(),
                                                profile?.street.orEmpty(),
                                                profile?.houseNumber.orEmpty(),
                                                profile?.houseDrop.orEmpty(),
                                                profile?.building.orEmpty(),
                                                profile?.floor.orEmpty(),
                                                profile?.apartment.orEmpty()
                                            )
                                        },
                                        enabled = !isSavingProfile,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_save_button")
                                    ) {
                                        Text(if (isSavingProfile) strings.savingBtn else "Сохранить изменения")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AccountSubScreen.SECURITY -> {
                AccountSecuritySubScreen(
                    onBack = { currentSubScreen = AccountSubScreen.HUB }
                )
            }

            AccountSubScreen.LANGUAGE -> {
                BackHandler { currentSubScreen = AccountSubScreen.HUB }
                Column(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CabinetSubScreenHeader(
                        title = "Язык приложения",
                        subtitle = "Выберите язык интерфейса",
                        onBack = { currentSubScreen = AccountSubScreen.HUB }
                    )
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(AppLanguage.entries, key = { it.code }) { lang ->
                            val active = currentLanguage == lang
                            Surface(
                                onClick = { onSelectLanguage(lang) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("customer_lang_${lang.code}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = lang.nativeName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = lang.code.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = "Выбран",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AccountSubScreen.NOTIFICATIONS -> {
                BackHandler { currentSubScreen = AccountSubScreen.HUB }
                Column(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CabinetSubScreenHeader(
                        title = "Уведомления",
                        subtitle = "Звуковые уведомления и вибрация",
                        onBack = { currentSubScreen = AccountSubScreen.HUB }
                    )
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = if (soundEnabled) Icons.AutoMirrored.Outlined.VolumeUp
                                                else Icons.AutoMirrored.Outlined.VolumeOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                            Column {
                                                Text(
                                                    text = "Звуки уведомлений",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (soundEnabled) "Включены для заказов и сообщений" else "Уведомления приходят без звука",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = soundEnabled,
                                            onCheckedChange = { enabled ->
                                                NotificationAlertEngine.setSoundEnabled(context, enabled)
                                                soundEnabled = enabled
                                            },
                                            modifier = Modifier.testTag("notifications_sound_switch")
                                        )
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Vibration,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                            Column {
                                                Text(
                                                    text = "Вибрация",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (vibrationEnabled) "Вибросигнал активен" else "Вибрация выключена",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = vibrationEnabled,
                                            onCheckedChange = { enabled ->
                                                NotificationAlertEngine.setVibrationEnabled(context, enabled)
                                                vibrationEnabled = enabled
                                                if (enabled) NotificationAlertEngine.vibrate(context)
                                            },
                                            modifier = Modifier.testTag("customer_vibration_switch")
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { showSoundDialog = true }
                                    .testTag("fcm_push_settings_card")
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
                                            imageVector = Icons.Outlined.NotificationsActive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Звуковые уведомления и вибрация",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (hasNotificationPermission && fcmTokenRegistered) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = when {
                                                hasNotificationPermission && fcmTokenRegistered -> "FCM подключён · звук и вибрация активны"
                                                hasNotificationPermission -> strings.soundStatusSync
                                                else -> strings.soundStatusPermissionNeeded
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasNotificationPermission && fcmTokenRegistered) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "Мелодия: ${NotificationAlertEngine.formatSoundDisplayName(selectedSound)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!hasNotificationPermission) {
                                        Button(
                                            onClick = onRequestNotificationPermission,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("enable_fcm_push_button")
                                        ) {
                                            Text(strings.enablePushBtn)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { showSoundDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_notification_sound_button")
                                    ) {
                                        Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Выбрать мелодию")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AccountSubScreen.ADDRESSES -> {
                BackHandler { currentSubScreen = AccountSubScreen.HUB }
                Column(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CabinetSubScreenHeader(
                        title = "Адреса доставки",
                        subtitle = "${savedAddresses.size} сохранённых",
                        onBack = { currentSubScreen = AccountSubScreen.HUB },
                        trailing = {
                            TextButton(
                                onClick = { showAddressDialog = true },
                                modifier = Modifier.testTag("add_address_top_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Добавить адрес")
                            }
                        }
                    )
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize()
                            .testTag("addresses_subscreen_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (savedAddresses.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = "Нет сохранённых адресов",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Нажмите «Добавить адрес» в правом верхнем углу, чтобы сохранить адрес доставки.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            items(savedAddresses, key = { it.id }) { addr ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.LocationOn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = addr.label.ifBlank { "Адрес" },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (addr.primaryFlag) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = "Основной",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = addr.formattedFull(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (addr.entranceNote.isNotBlank()) {
                                                Text(
                                                    text = addr.entranceNote,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeleteAddress(addr.id) },
                                            modifier = Modifier.testTag("delete_address_${addr.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Удалить адрес",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AccountSubScreen.CARDS -> {
                BackHandler { currentSubScreen = AccountSubScreen.HUB }
                Column(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CabinetSubScreenHeader(
                        title = "Банковские карты",
                        subtitle = "Сохранённые карты (без хранения CVC)",
                        onBack = { currentSubScreen = AccountSubScreen.HUB },
                        trailing = {
                            TextButton(
                                onClick = { showCardDialog = true },
                                modifier = Modifier.testTag("add_card_top_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Привязать")
                            }
                        }
                    )
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize()
                            .testTag("cards_subscreen_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (maskedCards.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CreditCard,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = "Нет привязанных карт",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Хранятся только последние 4 цифры карты и срок действия.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = { showCardDialog = true },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("+ Привязать")
                                        }
                                    }
                                }
                            }
                        } else {
                            items(maskedCards, key = { it.id }) { card ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CreditCard,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${card.brand} •••• ${card.last4}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${card.holderName} · ${card.expiry}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteCard(card.id) },
                                            modifier = Modifier.testTag("delete_card_${card.id}")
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
            }

            AccountSubScreen.THEME -> {
                BackHandler { currentSubScreen = AccountSubScreen.HUB }
                Column(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CabinetSubScreenHeader(
                        title = "Тёмный режим шоурума",
                        subtitle = "Вечернее освещение интерфейса",
                        onBack = { currentSubScreen = AccountSubScreen.HUB }
                    )
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DarkMode,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Column {
                                            Text(
                                                text = "Тёмный режим шоурума",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Вечернее освещение интерфейса",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = isDarkTheme,
                                        onCheckedChange = onToggleTheme,
                                        modifier = Modifier.testTag("theme_switch")
                                    )
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ThemeChoiceCard(
                                    title = "День",
                                    subtitle = "Светлая тема",
                                    icon = Icons.Outlined.LightMode,
                                    selected = !isDarkTheme,
                                    onClick = { onToggleTheme(false) },
                                    tag = "theme_choice_light",
                                    modifier = Modifier.weight(1f)
                                )
                                ThemeChoiceCard(
                                    title = "Ночь",
                                    subtitle = "Тёмная тема",
                                    icon = Icons.Outlined.DarkMode,
                                    selected = isDarkTheme,
                                    onClick = { onToggleTheme(true) },
                                    tag = "theme_choice_dark",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            AccountSubScreen.SUPPORT -> {
                AccountSupportSubScreen(
                    storeSettings = resolvedSettings,
                    unreadChatRepliesCount = unreadChatRepliesCount,
                    onOpenSupportChat = onOpenSupportChat,
                    onBack = { currentSubScreen = AccountSubScreen.HUB }
                )
            }
        }
    }
}

@Composable
private fun ThemeChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CustomerNotificationSoundDialog(
    selectedSound: String,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onSelectSound: (String) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val availableSounds = remember { NotificationAlertEngine.listAvailableSounds(context) }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Звук уведомлений", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = onToggleSound,
                        modifier = Modifier.testTag("customer_sound_enabled_dialog_switch")
                    )
                }

                if (availableSounds.isEmpty()) {
                    Text(
                        text = strings.soundDialogEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(availableSounds, key = { it }) { fileName ->
                            val isSelected = selectedSound.equals(fileName, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectSound(fileName) }
                                    .testTag("customer_sound_option_$fileName")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { onSelectSound(fileName) }
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = NotificationAlertEngine.formatSoundDisplayName(fileName),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.MusicNote,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.secondary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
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
                        modifier = Modifier.testTag("customer_vibration_dialog_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("customer_sound_done_button")
            ) {
                Text(strings.doneBtn)
            }
        }
    )
}

@Composable
private fun CabinetHeroStatPill(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CabinetMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String? = null,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!badge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
