package com.example.admin

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.admin.auth.AuthScreen
import com.example.admin.auth.authStateFlow
import com.example.admin.auth.signOutWithCleanup
import com.example.admin.data.repository.AdminOperationsRepository
import com.example.admin.data.repository.AdminRepository
import com.example.admin.i18n.AdminLanguage
import com.example.admin.i18n.AdminLanguagePrefs
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.i18n.adminStringsFor
import com.example.admin.notifications.AdminNotificationHelper
import com.example.admin.ui.components.AdminLiveOrderAlertBanner
import com.example.admin.ui.components.AdminLiveStatusPanel
import com.example.admin.ui.components.AdminNotificationsDialog
import com.example.admin.ui.screens.AdminAnalyticsScreen
import com.example.admin.ui.screens.AdminChatsScreen
import com.example.admin.ui.screens.AdminDeveloperFeedbackDialog
import com.example.admin.ui.screens.AdminOrdersScreen
import com.example.admin.ui.screens.AdminPayoutCardsScreen
import com.example.admin.ui.screens.AdminProductsScreen
import com.example.admin.ui.screens.AdminProfileEditScreen
import com.example.admin.ui.screens.AdminPromoCodesScreen
import com.example.admin.ui.screens.AdminRegistrationGateScreen
import com.example.admin.ui.screens.AdminSettingsScreen
import com.example.admin.ui.screens.AdminSlidersScreen
import com.example.admin.ui.screens.AdminStoreAddressesScreen
import com.example.admin.ui.theme.KronaTheme
import com.example.admin.ui.viewmodel.AdminViewModel
import com.example.admin.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_ADMIN_PRODUCTS = "admin_products"
const val ROUTE_ADMIN_SLIDERS = "admin_sliders"
const val ROUTE_ADMIN_ORDERS = "admin_orders"
const val ROUTE_ADMIN_ANALYTICS = "admin_analytics"
const val ROUTE_ADMIN_SETTINGS = "admin_settings"

private enum class AdminDestination(
    val route: String,
    val iconOutlined: ImageVector,
    val iconFilled: ImageVector
) {
    PRODUCTS(ROUTE_ADMIN_PRODUCTS, Icons.Outlined.Inventory2, Icons.Rounded.Inventory2),
    SLIDERS(ROUTE_ADMIN_SLIDERS, Icons.Outlined.ViewCarousel, Icons.Rounded.ViewCarousel),
    ORDERS(ROUTE_ADMIN_ORDERS, Icons.Outlined.Payments, Icons.Rounded.Payments),
    SETTINGS(ROUTE_ADMIN_SETTINGS, Icons.Outlined.Settings, Icons.Rounded.Settings);

    @Composable
    fun localizedLabel(): String {
        val strings = LocalAdminStrings.current
        return when (this) {
            PRODUCTS -> strings.navProducts
            SLIDERS -> strings.navSliders
            ORDERS -> strings.navOrders
            SETTINGS -> strings.navSettings
        }
    }
}

class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdminNotificationHelper.ensureChannel(this)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val systemDark = isSystemInDarkTheme()
            var isDarkTheme by rememberSaveable { mutableStateOf(systemDark) }
            var currentLanguage by remember { mutableStateOf(AdminLanguagePrefs.getLanguage(context)) }
            CompositionLocalProvider(LocalAdminStrings provides adminStringsFor(currentLanguage)) {
                KronaTheme(darkTheme = isDarkTheme) {
                    AdminAppContent(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { isDarkTheme = it },
                        currentLanguage = currentLanguage,
                        onSelectLanguage = { lang ->
                            AdminLanguagePrefs.setLanguage(context, lang)
                            currentLanguage = lang
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AdminAppContent(
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    currentLanguage: AdminLanguage,
    onSelectLanguage: (AdminLanguage) -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    AnimatedContent(
        targetState = currentUser,
        transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(240)) },
        label = "adminAuthTransition"
    ) { user ->
        if (user == null) {
            AuthScreen(
                onAuthSuccess = {},
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage
            )
        } else {
            key(user.uid) {
                AdminConsoleRoot(
                    currentUserId = user.uid,
                    userEmail = user.email ?: "",
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage
                )
            }
        }
    }
}

@Composable
private fun AdminConsoleRoot(
    currentUserId: String,
    userEmail: String,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    currentLanguage: AdminLanguage,
    onSelectLanguage: (AdminLanguage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AdminViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val notifPrefs = app.getSharedPreferences("stilmody_admin_notif_prefs", Context.MODE_PRIVATE)
                val prefsKey = "read_ids_$currentUserId"
                val initialReadIds = notifPrefs.getStringSet(prefsKey, emptySet())?.toSet().orEmpty()
                AdminViewModel(
                    repository = AdminRepository(db),
                    currentUserId = currentUserId,
                    initialReadNotificationIds = initialReadIds,
                    onPersistReadNotificationIds = { updatedIds ->
                        notifPrefs.edit().putStringSet(prefsKey, updatedIds.toSet()).apply()
                    }
                )
            }
        }
    )

    val adminProfileState by viewModel.adminProfileState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    when (val profState = adminProfileState) {
        is UiState.Loading -> {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { padding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
        is UiState.Error, is UiState.Success -> {
            val adminProfile = (profState as? UiState.Success)?.data
            if (adminProfile == null) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        AdminRegistrationGateScreen(
                            currentUserId = currentUserId,
                            userEmail = userEmail,
                            isBusy = isBusy,
                            onRegisterAdmin = viewModel::registerOrUpdateAdmin,
                            onSignOut = { signOutWithCleanup(credentialManager, scope) }
                        )
                    }
                }
            } else {
                AdminAuthenticatedConsole(
                    viewModel = viewModel,
                    adminProfile = adminProfile,
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    isBusy = isBusy,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                    snackbarHostState = snackbarHostState,
                    onSignOut = { signOutWithCleanup(credentialManager, scope) }
                )
            }
        }
    }
}

@Composable
private fun AdminAuthenticatedConsole(
    viewModel: AdminViewModel,
    adminProfile: com.example.admin.data.model.AdminProfileEntity,
    currentUserId: String,
    userEmail: String,
    isBusy: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    currentLanguage: AdminLanguage,
    onSelectLanguage: (AdminLanguage) -> Unit,
    snackbarHostState: SnackbarHostState,
    onSignOut: () -> Unit
) {
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val slidersState by viewModel.slidersState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val revenueMetrics by viewModel.revenueMetrics.collectAsStateWithLifecycle()
    val storeSettings by viewModel.storeSettingsState.collectAsStateWithLifecycle()
    val storeAddresses by viewModel.storeAddressesState.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val liveNewOrderAlert by viewModel.liveNewOrderAlert.collectAsStateWithLifecycle()
    val editingMedia by viewModel.editingMedia.collectAsStateWithLifecycle()
    val isLoadingMedia by viewModel.isLoadingMedia.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAdminStrings.current
    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val opsRepo = remember(databaseId) { AdminOperationsRepository(FirebaseFirestore.getInstance(databaseId)) }
    val promoCodes by remember(opsRepo) { opsRepo.observePromoCodes() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val supportChats by remember(opsRepo) { opsRepo.observeAllSupportChats() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val payoutCards by remember(opsRepo, currentUserId) { opsRepo.observePayoutCards(currentUserId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val payoutTransfers by remember(opsRepo, currentUserId) { opsRepo.observePayoutTransfers(currentUserId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val availableBalanceAmd = remember(ordersState, payoutTransfers) {
        val orders = (ordersState as? UiState.Success)?.data.orEmpty()
        val paidRevenue = orders
            .filter { it.paymentStatus == "PAID" && it.status != "CANCELLED" }
            .sumOf { it.totalRub.coerceAtLeast(0L) }
        val reservedPayouts = payoutTransfers
            .filter { it.status == "PAID" || it.status == "PROCESSING" }
            .sumOf { it.amountAmd.coerceAtLeast(0L) }
        (paidRevenue - reservedPayouts).coerceAtLeast(0L)
    }
    var dismissedChatSignatures by remember(currentUserId) { mutableStateOf(emptySet<String>()) }
    val activeUnreadAdminChats = remember(supportChats, dismissedChatSignatures) {
        supportChats.filter { chat ->
            val sig = "${chat.id}_${chat.lastMessage}_${chat.updatedAt?.seconds ?: 0L}"
            chat.unreadForAdmin && sig !in dismissedChatSignatures
        }
    }
    val unreadChatsCount = activeUnreadAdminChats.size
    val activePromoCount = remember(promoCodes) { promoCodes.count { it.active } }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(currentUserId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AdminNotificationHelper.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(liveNewOrderAlert?.id) {
        val alert = liveNewOrderAlert
        if (alert != null) {
            AdminNotificationHelper.showNewOrderNotification(
                context = context,
                orderNumber = alert.orderNumber,
                title = String.format(strings.liveNewOrderPrefix, alert.orderNumber),
                body = "${alert.recipientName} · ${alert.fulfillmentLabel}"
            )
        }
    }

    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showDeveloperFeedbackDialog by remember { mutableStateOf(false) }
    var isSendingFeedback by remember { mutableStateOf(false) }
    var isSavingPayoutCard by remember { mutableStateOf(false) }
    var settingsSubScreen by rememberSaveable { mutableStateOf("MAIN") }
    var analyticsSubScreen by rememberSaveable { mutableStateOf("MAIN") }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(currentRoute) {
        if (currentRoute != ROUTE_ADMIN_SETTINGS) {
            settingsSubScreen = "MAIN"
        }
        if (currentRoute != ROUTE_ADMIN_ANALYTICS) {
            analyticsSubScreen = "MAIN"
        }
    }

    val navigateToOrders: () -> Unit = {
        navController.navigate(ROUTE_ADMIN_ORDERS) {
            popUpTo(ROUTE_ADMIN_PRODUCTS) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateToProducts: () -> Unit = {
        navController.navigate(ROUTE_ADMIN_PRODUCTS) {
            popUpTo(ROUTE_ADMIN_PRODUCTS) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val unreadAdminChatsList = activeUnreadAdminChats
    val chatNotifications = remember(unreadAdminChatsList) {
        unreadAdminChatsList.map { chat ->
            com.example.admin.ui.viewmodel.AdminOrderNotification(
                id = "chat_${chat.id}",
                orderNumber = "Чат: ${chat.userName.ifBlank { "Покупатель" }}",
                recipientName = chat.subject.ifBlank { "Обращение в поддержку" },
                fulfillmentLabel = chat.lastMessage.ifBlank { "Новое сообщение от клиента" },
                totalRub = 0L,
                paymentLabel = "Сообщение клиента",
                timestampLabel = "Чат",
                isUnread = true
            )
        }
    }
    val combinedNotifications = remember(chatNotifications, notifications) {
        chatNotifications + notifications
    }
    val totalUnreadNotificationsCount = unreadCount + unreadAdminChatsList.size

    val markAllAdminNotificationsAndChatsRead: () -> Unit = {
        viewModel.markAllNotificationsRead()
        val sigs = unreadAdminChatsList.map { "${it.id}_${it.lastMessage}_${it.updatedAt?.seconds ?: 0L}" }
        if (sigs.isNotEmpty()) {
            dismissedChatSignatures = dismissedChatSignatures + sigs
        }
        unreadAdminChatsList.forEach { chat ->
            scope.launch { opsRepo.markChatReadByAdmin(chat.id) }
        }
    }

    if (showNotificationsDialog) {
        AdminNotificationsDialog(
            notifications = combinedNotifications,
            onMarkAllRead = {
                markAllAdminNotificationsAndChatsRead()
                showNotificationsDialog = false
            },
            onOpenOrder = { notif ->
                if (notif.id.startsWith("chat_")) {
                    val chatId = notif.id.removePrefix("chat_")
                    unreadAdminChatsList.firstOrNull { it.id == chatId }?.let { chat ->
                        val sig = "${chat.id}_${chat.lastMessage}_${chat.updatedAt?.seconds ?: 0L}"
                        dismissedChatSignatures = dismissedChatSignatures + sig
                    }
                    scope.launch { opsRepo.markChatReadByAdmin(chatId) }
                    showNotificationsDialog = false
                    analyticsSubScreen = "CHATS"
                    navController.navigate(ROUTE_ADMIN_ANALYTICS) {
                        popUpTo(ROUTE_ADMIN_PRODUCTS) { saveState = true }
                        launchSingleTop = true
                    }
                } else {
                    viewModel.markNotificationRead(notif.id)
                    viewModel.dismissLiveAlert()
                    showNotificationsDialog = false
                    navigateToOrders()
                }
            },
            onDismiss = {
                markAllAdminNotificationsAndChatsRead()
                showNotificationsDialog = false
            }
        )
    }

    if (showDeveloperFeedbackDialog) {
        AdminDeveloperFeedbackDialog(
            adminEmail = adminProfile.email.ifBlank { userEmail },
            isSending = isSendingFeedback,
            onSubmit = { category, subject, message ->
                scope.launch {
                    isSendingFeedback = true
                    opsRepo.submitDeveloperFeedback(
                        adminName = adminProfile.resolvedFullName(),
                        adminEmail = adminProfile.email.ifBlank { userEmail },
                        category = category,
                        subject = subject,
                        message = message,
                        appVersion = BuildConfig.VERSION_NAME
                    ).onSuccess {
                        showDeveloperFeedbackDialog = false
                        viewModel.reportActionMessage("Сообщение отправлено разработчику. Спасибо!")
                    }.onFailure { err ->
                        viewModel.reportActionMessage(err.localizedMessage ?: "Не удалось отправить обращение")
                    }
                    isSendingFeedback = false
                }
            },
            onDismiss = { showDeveloperFeedbackDialog = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        AdminDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(ROUTE_ADMIN_PRODUCTS) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    AdminDestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        newOrdersCount = revenueMetrics.newOrdersCount,
                                        unreadChatsCount = unreadChatsCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.localizedLabel(),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            AdminDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(ROUTE_ADMIN_PRODUCTS) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        AdminDestinationIcon(
                                            dest = dest,
                                            selected = selected,
                                            newOrdersCount = revenueMetrics.newOrdersCount,
                                            unreadChatsCount = unreadChatsCount
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.localizedLabel(),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    alwaysShowLabel = true
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AdminLiveStatusPanel(
                            metrics = revenueMetrics,
                            unreadCount = totalUnreadNotificationsCount,
                            latestNotification = combinedNotifications.firstOrNull { it.isUnread },
                            onOpenOrders = navigateToOrders,
                            onOpenNotifications = { showNotificationsDialog = true }
                        )

                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_ADMIN_PRODUCTS,
                            enterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(280)) { it / 8 } },
                            exitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(240)) { -it / 10 } },
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(ROUTE_ADMIN_PRODUCTS) {
                                AdminProductsScreen(
                                    productsState = productsState,
                                    editingMedia = editingMedia,
                                    isLoadingMedia = isLoadingMedia,
                                    isBusy = isBusy,
                                    isRefreshing = isRefreshing,
                                    onRefresh = viewModel::refreshAll,
                                    onPrepareMedia = viewModel::prepareMediaForProduct,
                                    onSaveProduct = { id, title, sub, article, cat, subCat, price, oldPrice, w, d, h, frame, uph, badge, imgKey, finName, finHex, variants, pickup, days, desc, pub, mediaDrafts ->
                                        viewModel.saveProduct(id, title, sub, article, cat, subCat, price, oldPrice, w, d, h, frame, uph, badge, imgKey, finName, finHex, variants, pickup, days, desc, pub, mediaDrafts)
                                    },
                                    onSaveProductWithStock = { id, title, sub, article, cat, subCat, price, oldPrice, w, d, h, frame, uph, badge, imgKey, finName, finHex, variants, pickup, days, desc, pub, mediaDrafts, stock ->
                                        viewModel.saveProduct(id, title, sub, article, cat, subCat, price, oldPrice, w, d, h, frame, uph, badge, imgKey, finName, finHex, variants, pickup, days, desc, pub, mediaDrafts, stock)
                                    },
                                    onTogglePublished = viewModel::toggleProductPublished,
                                    onDuplicateProduct = viewModel::duplicateProduct,
                                    onUpdateStock = { productId, newStock ->
                                        scope.launch {
                                            opsRepo.updateProductStock(productId, newStock)
                                                .onFailure { viewModel.reportActionMessage(it.localizedMessage ?: "Не удалось обновить остаток") }
                                        }
                                    },
                                    onDeleteProduct = viewModel::deleteProduct,
                                    onLoadPlayableVideo = { prodId, draft ->
                                        viewModel.loadPlayableVideoUri(context, prodId, draft)
                                    },
                                    onMediaWarning = viewModel::reportActionMessage
                                )
                            }
                            composable(ROUTE_ADMIN_SLIDERS) {
                                AdminSlidersScreen(
                                    slidersState = slidersState,
                                    productsState = productsState,
                                    isBusy = isBusy,
                                    isRefreshing = isRefreshing,
                                    onRefresh = viewModel::refreshAll,
                                    onSaveSlider = viewModel::saveSlider,
                                    onMoveSliderUp = { slider -> viewModel.moveSlider(slider, -1) },
                                    onMoveSliderDown = { slider -> viewModel.moveSlider(slider, +1) },
                                    onDuplicateSlider = viewModel::duplicateSlider,
                                    onTogglePublished = viewModel::toggleSliderPublished,
                                    onDeleteSlider = viewModel::deleteSlider,
                                    onLoadPlayableVideo = { sliderId, draft ->
                                        viewModel.loadPlayableSliderVideoUri(context, sliderId, draft)
                                    },
                                    onMediaWarning = viewModel::reportActionMessage
                                )
                            }
                            composable(ROUTE_ADMIN_ORDERS) {
                                AdminOrdersScreen(
                                    ordersState = ordersState,
                                    metrics = revenueMetrics,
                                    isRefreshing = isRefreshing,
                                    onRefresh = viewModel::refreshAll,
                                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                                    onDeleteOrder = viewModel::deleteOrder
                                )
                            }
                            composable(ROUTE_ADMIN_ANALYTICS) {
                                AnimatedContent(
                                    targetState = analyticsSubScreen,
                                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(180)) },
                                    label = "analyticsSubScreen"
                                ) { sub ->
                                    when (sub) {
                                        "PROMOS" -> {
                                            val allProducts = (productsState as? UiState.Success)?.data.orEmpty()
                                            AdminPromoCodesScreen(
                                                promoCodes = promoCodes,
                                                storeSettings = storeSettings,
                                                products = allProducts,
                                                isBusy = isBusy,
                                                onSaveGlobalPromo = { enabled, pct, label ->
                                                    viewModel.saveStoreSettings(
                                                        storeName = storeSettings.storeName,
                                                        supportPhone = storeSettings.supportPhone,
                                                        supportEmail = storeSettings.supportEmail,
                                                        freeDeliveryThresholdRub = storeSettings.freeDeliveryThresholdRub,
                                                        deliveryFeeRub = storeSettings.deliveryFeeRub,
                                                        promoCodeLabel = label,
                                                        globalDiscountPercent = pct,
                                                        promoEnabled = enabled,
                                                        whatsapp = storeSettings.whatsapp,
                                                        viber = storeSettings.viber,
                                                        telegram = storeSettings.telegram,
                                                        facebook = storeSettings.facebook,
                                                        instagram = storeSettings.instagram,
                                                        pinterest = storeSettings.pinterest,
                                                        youtube = storeSettings.youtube,
                                                        linkedin = storeSettings.linkedin,
                                                        tiktok = storeSettings.tiktok
                                                    )
                                                },
                                                onApplyProductDiscount = { product, pct ->
                                                    val basePrice = product.oldPriceRub.takeIf { it > product.priceRub } ?: product.priceRub
                                                    scope.launch {
                                                        opsRepo.applyProductPromoDiscount(product.id, basePrice, pct)
                                                            .onSuccess { viewModel.reportActionMessage("Скидка −$pct% включена на «${product.title}»") }
                                                            .onFailure { viewModel.reportActionMessage(it.localizedMessage ?: "Ошибка применения скидки") }
                                                    }
                                                },
                                                onClearProductDiscount = { product ->
                                                    val restore = product.oldPriceRub.takeIf { it > 0L } ?: product.priceRub
                                                    scope.launch {
                                                        opsRepo.clearProductPromoDiscount(product.id, restore, product.badge)
                                                            .onSuccess { viewModel.reportActionMessage("Скидка снята с «${product.title}»") }
                                                            .onFailure { viewModel.reportActionMessage(it.localizedMessage ?: "Ошибка снятия скидки") }
                                                    }
                                                },
                                                onSavePromo = { existingId, code, desc, pct, minOrder, start, end, active ->
                                                    scope.launch {
                                                        opsRepo.savePromoCode(existingId, code, desc, pct, minOrder, start, end, active)
                                                            .onSuccess { viewModel.reportActionMessage("Промокод $code сохранён") }
                                                            .onFailure { viewModel.reportActionMessage(it.localizedMessage ?: "Ошибка сохранения промокода") }
                                                    }
                                                },
                                                onTogglePromo = { promoId, active ->
                                                    scope.launch {
                                                        opsRepo.togglePromoCode(promoId, active)
                                                            .onFailure { viewModel.reportActionMessage(it.localizedMessage ?: "Ошибка обновления промокода") }
                                                    }
                                                },
                                                onDeletePromo = { promoId ->
                                                    scope.launch {
                                                        opsRepo.deletePromoCode(promoId)
                                                            .onSuccess { viewModel.reportActionMessage("Промокод удалён") }
                                                            .onFailure { viewModel.reportActionMessage(it.localizedMessage ?: "Ошибка удаления промокода") }
                                                    }
                                                },
                                                onBack = { analyticsSubScreen = "MAIN" }
                                            )
                                        }
                                        "CHATS" -> AdminChatsScreen(
                                            chats = supportChats,
                                            observeMessages = opsRepo::observeChatMessages,
                                            onOpenChat = { chatId ->
                                                scope.launch { opsRepo.markChatReadByAdmin(chatId) }
                                            },
                                            onSendReply = { chatId, text ->
                                                scope.launch {
                                                    opsRepo.sendAdminReply(chatId, adminProfile.resolvedFullName(), text)
                                                        .onFailure { viewModel.reportActionMessage(it.localizedMessage ?: "Не удалось отправить ответ") }
                                                }
                                            },
                                            onBack = { analyticsSubScreen = "MAIN" }
                                        )
                                        else -> AdminAnalyticsScreen(
                                            ordersState = ordersState,
                                            productsState = productsState,
                                            activePromoCount = activePromoCount,
                                            unreadChatsCount = unreadChatsCount,
                                            globalPromoEnabled = storeSettings.promoEnabled,
                                            globalDiscountPercent = storeSettings.globalDiscountPercent,
                                            globalPromoLabel = storeSettings.promoCodeLabel,
                                            discountedProductsCount = ((productsState as? UiState.Success)?.data.orEmpty())
                                                .count { it.oldPriceRub > it.priceRub && it.priceRub > 0L },
                                            isRefreshing = isRefreshing,
                                            onRefresh = viewModel::refreshAll,
                                            onOpenPromos = { analyticsSubScreen = "PROMOS" },
                                            onOpenChats = { analyticsSubScreen = "CHATS" },
                                            onOpenProducts = navigateToProducts
                                        )
                                    }
                                }
                            }
                            composable(ROUTE_ADMIN_SETTINGS) {
                                AnimatedContent(
                                    targetState = settingsSubScreen,
                                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(180)) },
                                    label = "settingsSubScreen"
                                ) { sub ->
                                    when (sub) {
                                        "PROFILE_EDIT" -> AdminProfileEditScreen(
                                            adminProfile = adminProfile,
                                            userEmail = userEmail,
                                            isBusy = isBusy,
                                            onSave = viewModel::updateAdminProfileDetails,
                                            onBack = { settingsSubScreen = "MAIN" }
                                        )
                                        "STORE_ADDRESSES" -> AdminStoreAddressesScreen(
                                            storeAddresses = storeAddresses,
                                            isBusy = isBusy,
                                            onSaveAddress = viewModel::saveStoreAddress,
                                            onDeleteAddress = viewModel::deleteStoreAddress,
                                            onBack = { settingsSubScreen = "MAIN" }
                                        )
                                        "PAYOUT_CARDS" -> AdminPayoutCardsScreen(
                                            payoutCards = payoutCards,
                                            payoutTransfers = payoutTransfers,
                                            availableBalanceAmd = availableBalanceAmd,
                                            isBusy = isSavingPayoutCard,
                                            onAddCard = { bankName, brand, rawNumber, holderName, expiry, primaryFlag ->
                                                scope.launch {
                                                    isSavingPayoutCard = true
                                                    opsRepo.addPayoutCard(bankName, brand, rawNumber, holderName, expiry, primaryFlag)
                                                        .onSuccess { viewModel.reportActionMessage("Карта для вывода средств сохранена") }
                                                        .onFailure { err -> viewModel.reportActionMessage(err.localizedMessage ?: "Ошибка сохранения карты") }
                                                    isSavingPayoutCard = false
                                                }
                                            },
                                            onSetPrimary = { cardId ->
                                                scope.launch {
                                                    isSavingPayoutCard = true
                                                    opsRepo.setPrimaryPayoutCard(cardId)
                                                        .onSuccess { viewModel.reportActionMessage("Основная карта обновлена") }
                                                        .onFailure { err -> viewModel.reportActionMessage(err.localizedMessage ?: "Ошибка обновления карты") }
                                                    isSavingPayoutCard = false
                                                }
                                            },
                                            onDeleteCard = { cardId ->
                                                scope.launch {
                                                    opsRepo.deletePayoutCard(cardId)
                                                        .onSuccess { viewModel.reportActionMessage("Карта удалена") }
                                                        .onFailure { err -> viewModel.reportActionMessage(err.localizedMessage ?: "Ошибка удаления карты") }
                                                }
                                            },
                                            onRequestPayout = { card, amountAmd, note ->
                                                scope.launch {
                                                    isSavingPayoutCard = true
                                                    opsRepo.createPayoutTransfer(card, amountAmd, note)
                                                        .onSuccess {
                                                            viewModel.reportActionMessage("Заявка на перевод сохранена (ожидает подтверждения API банка)")
                                                        }
                                                        .onFailure { err ->
                                                            viewModel.reportActionMessage(err.localizedMessage ?: "Ошибка создания заявки на перевод")
                                                        }
                                                    isSavingPayoutCard = false
                                                }
                                            },
                                            onBack = { settingsSubScreen = "MAIN" }
                                        )
                                        else -> AdminSettingsScreen(
                                            adminProfile = adminProfile,
                                            currentUserId = currentUserId,
                                            userEmail = userEmail,
                                            storeSettings = storeSettings,
                                            storeAddresses = storeAddresses,
                                            payoutCardsCount = payoutCards.size,
                                            unreadChatsCount = unreadChatsCount,
                                            isBusy = isBusy,
                                            isRefreshing = isRefreshing,
                                            onRefresh = viewModel::refreshAll,
                                            isDarkTheme = isDarkTheme,
                                            currentLanguage = currentLanguage,
                                            onSelectLanguage = onSelectLanguage,
                                            onToggleTheme = onToggleTheme,
                                            onOpenProfileEdit = { settingsSubScreen = "PROFILE_EDIT" },
                                            onOpenStoreAddresses = { settingsSubScreen = "STORE_ADDRESSES" },
                                            onOpenPayoutCards = { settingsSubScreen = "PAYOUT_CARDS" },
                                            onOpenAnalyticsHub = {
                                                navController.navigate(ROUTE_ADMIN_ANALYTICS) {
                                                    popUpTo(ROUTE_ADMIN_PRODUCTS) { saveState = true }
                                                    launchSingleTop = true
                                                }
                                            },
                                            onOpenPromoManager = {
                                                analyticsSubScreen = "PROMOS"
                                                navController.navigate(ROUTE_ADMIN_ANALYTICS) {
                                                    popUpTo(ROUTE_ADMIN_PRODUCTS) { saveState = true }
                                                    launchSingleTop = true
                                                }
                                            },
                                            onOpenDeveloperFeedback = { showDeveloperFeedbackDialog = true },
                                            onSaveStoreSettings = viewModel::saveStoreSettings,
                                            onGrantAdminAccess = viewModel::grantAdminAccess,
                                            onSignOut = onSignOut
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AdminLiveOrderAlertBanner(
                    alert = liveNewOrderAlert,
                    onInspectOrder = {
                        liveNewOrderAlert?.let { viewModel.markNotificationRead(it.id) }
                        navigateToOrders()
                    },
                    onDismiss = viewModel::dismissLiveAlert,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun AdminDestinationIcon(
    dest: AdminDestination,
    selected: Boolean,
    newOrdersCount: Int,
    unreadChatsCount: Int
) {
    val label = dest.localizedLabel()
    val iconVector = if (selected) dest.iconFilled else dest.iconOutlined
    val badgeCount = when (dest) {
        AdminDestination.ORDERS -> newOrdersCount
        AdminDestination.SETTINGS -> unreadChatsCount
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = if (dest == AdminDestination.SETTINGS) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Text(badgeCount.toString())
                }
            }
        ) {
            Icon(imageVector = iconVector, contentDescription = label)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = label)
    }
}
