package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOutWithCleanup
import com.example.data.repository.StoreCommunityRepository
import com.example.data.repository.StoreRepository
import com.example.i18n.AppLanguage
import com.example.i18n.AppLanguagePrefs
import com.example.i18n.LocalAppStrings
import com.example.i18n.appStringsFor
import com.example.notifications.StilModyNotificationHelper
import com.example.ui.components.CustomerLiveOrderAlertBanner
import com.example.ui.components.CustomerLiveStatusBar
import com.example.ui.components.CustomerNotificationsDialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AppSecurityLockGate
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.SecurityPrefs
import com.example.ui.theme.KronaTheme
import com.example.ui.viewmodel.CustomerOrderNotification
import com.example.ui.viewmodel.StoreViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

const val ROUTE_CATALOG = "catalog"
const val ROUTE_MENU = "menu"
const val ROUTE_CART = "cart"
const val ROUTE_ORDERS = "orders"
const val ROUTE_ACCOUNT = "account"
const val ROUTE_CHECKOUT = "checkout"
const val ROUTE_FAVORITES = "favorites"
const val ROUTE_CHAT = "chat/{chatId}"
const val ROUTE_DETAIL = "detail/{productId}"

enum class TopDestination(
    val route: String,
    val label: String,
    val iconOutlined: ImageVector,
    val iconFilled: ImageVector
) {
    CATALOG(ROUTE_CATALOG, "Главная", Icons.Outlined.Weekend, Icons.Rounded.Weekend),
    MENU(ROUTE_MENU, "Меню", Icons.Outlined.GridView, Icons.Rounded.GridView),
    CART(ROUTE_CART, "Корзина", Icons.Outlined.ShoppingBag, Icons.Rounded.ShoppingBag),
    ORDERS(ROUTE_ORDERS, "Заказы", Icons.Outlined.Inventory2, Icons.Rounded.Inventory2),
    ACCOUNT(ROUTE_ACCOUNT, "Кабинет", Icons.Outlined.Person, Icons.Rounded.Person)
}

class MainActivity : ComponentActivity() {
    private var openOrdersSignal by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(StilModyNotificationHelper.EXTRA_OPEN_ORDERS, false) == true) {
            openOrdersSignal++
        }
        setContent {
            val systemDark = isSystemInDarkTheme()
            var isDarkTheme by rememberSaveable { mutableStateOf(systemDark) }
            var currentLanguage by remember { mutableStateOf(AppLanguagePrefs.getLanguage(this)) }
            LaunchedEffect(Unit) {
                withFrameNanos { }
                withContext(Dispatchers.IO) {
                    StilModyNotificationHelper.ensureOrderChannel(applicationContext)
                }
            }
            CompositionLocalProvider(LocalAppStrings provides appStringsFor(currentLanguage)) {
                KronaTheme(darkTheme = isDarkTheme) {
                    AppContent(
                        isDarkTheme = isDarkTheme,
                        openOrdersSignal = openOrdersSignal,
                        currentLanguage = currentLanguage,
                        onSelectLanguage = { lang ->
                            AppLanguagePrefs.setLanguage(this, lang)
                            currentLanguage = lang
                        },
                        onToggleTheme = { isDarkTheme = it }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(StilModyNotificationHelper.EXTRA_OPEN_ORDERS, false)) {
            openOrdersSignal++
        }
    }
}

@Composable
fun AppContent(
    isDarkTheme: Boolean,
    openOrdersSignal: Int = 0,
    currentLanguage: AppLanguage = AppLanguage.RU,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onToggleTheme: (Boolean) -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    AnimatedContent(
        targetState = currentUser,
        transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
        label = "authRootTransition"
    ) { user ->
        if (user == null) {
            AuthScreen(
                onAuthSuccess = {},
                isAdminApp = false,
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage
            )
        } else {
            key(user.uid) {
                StilModyAuthenticatedStore(
                    currentUserId = user.uid,
                    userEmail = user.email ?: "",
                    userPhotoUrl = user.photoUrl?.toString(),
                    isDarkTheme = isDarkTheme,
                    openOrdersSignal = openOrdersSignal,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                    onToggleTheme = onToggleTheme
                )
            }
        }
    }
}

@Composable
fun StilModyAuthenticatedStore(
    currentUserId: String,
    userEmail: String,
    userPhotoUrl: String?,
    isDarkTheme: Boolean,
    openOrdersSignal: Int = 0,
    currentLanguage: AppLanguage = AppLanguage.RU,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onToggleTheme: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val communityRepo = remember(databaseId, currentUserId) {
        StoreCommunityRepository(FirebaseFirestore.getInstance(databaseId), Firebase.auth)
    }
    var activeChatTitle by rememberSaveable { mutableStateOf("Чат с магазином") }
    var activeChatSubtitle by rememberSaveable { mutableStateOf("Онлайн-поддержка «Стиль Моды»") }

    val viewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                val notifPrefs = app.getSharedPreferences("stilmody_customer_notif_prefs", Context.MODE_PRIVATE)
                val prefsKey = "read_ids_$currentUserId"
                val initialReadIds = notifPrefs.getStringSet(prefsKey, emptySet())?.toSet().orEmpty()
                StoreViewModel(
                    repository = StoreRepository(db),
                    currentUserId = currentUserId,
                    initialReadNotificationIds = initialReadIds,
                    onPersistReadNotificationIds = { updatedIds ->
                        notifPrefs.edit().putStringSet(prefsKey, updatedIds.toSet()).apply()
                    }
                )
            }
        }
    )

    val activePromoCodes by remember(communityRepo) {
        communityRepo.observeActivePromoCodes()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    LaunchedEffect(activePromoCodes) {
        viewModel.setActivePromoCodes(activePromoCodes)
    }

    val myChats by remember(communityRepo) {
        communityRepo.observeMyChats()
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    var dismissedChatSignatures by remember(currentUserId) { mutableStateOf(emptySet<String>()) }
    val unreadAdminChats = remember(myChats, dismissedChatSignatures) {
        myChats.filter { chat ->
            val sig = "${chat.id}_${chat.lastMessage}_${chat.updatedAt?.seconds ?: 0L}"
            chat.unreadForUser && sig !in dismissedChatSignatures
        }
    }
    val unreadChatRepliesCount = unreadAdminChats.size

    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppUnlocked by remember(currentUserId) {
        mutableStateOf(!SecurityPrefs.isAnyLockEnabled(context))
    }
    DisposableEffect(lifecycleOwner, currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && SecurityPrefs.isAnyLockEnabled(context)) {
                isAppUnlocked = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pendingCheckoutUrl by viewModel.pendingCheckoutUrl.collectAsStateWithLifecycle()
    LaunchedEffect(pendingCheckoutUrl) {
        val url = pendingCheckoutUrl ?: return@LaunchedEffect
        viewModel.consumePendingCheckoutUrl()
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    val liveProducts by viewModel.liveCatalogProducts.collectAsStateWithLifecycle()
    val products by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val publishedSliders by viewModel.publishedSlidersState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val storeSettings by viewModel.storeSettingsState.collectAsStateWithLifecycle()
    val storeAddresses by viewModel.storeAddressesState.collectAsStateWithLifecycle()
    val favorites by viewModel.favoritesState.collectAsStateWithLifecycle()
    val savedAddresses by viewModel.savedAddressesState.collectAsStateWithLifecycle()
    val maskedCards by viewModel.maskedCardsState.collectAsStateWithLifecycle()
    val cartState by viewModel.cartState.collectAsStateWithLifecycle()
    val cartTotals by viewModel.cartTotals.collectAsStateWithLifecycle()
    val promoCode by viewModel.promoCode.collectAsStateWithLifecycle()
    val promoFeedback by viewModel.promoFeedback.collectAsStateWithLifecycle()
    val checkoutForm by viewModel.checkoutForm.collectAsStateWithLifecycle()
    val isSubmittingOrder by viewModel.isSubmittingOrder.collectAsStateWithLifecycle()
    val placedOrder by viewModel.placedOrder.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val isUploadingAvatar by viewModel.isUploadingAvatar.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val activeLiveOrder by viewModel.activeLiveOrder.collectAsStateWithLifecycle()
    val orderNotifications by viewModel.orderNotifications.collectAsStateWithLifecycle()
    val unreadOrderNotificationsCount by viewModel.unreadOrderNotificationsCount.collectAsStateWithLifecycle()
    val liveOrderBanner by viewModel.liveOrderBanner.collectAsStateWithLifecycle()
    val fcmTokenRegistered by viewModel.fcmTokenRegistered.collectAsStateWithLifecycle()

    var hasNotificationPermission by remember {
        mutableStateOf(StilModyNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || StilModyNotificationHelper.hasNotificationPermission(context)
    }

    LaunchedEffect(currentUserId) {
        // Wait until first frame surface sync completes before launching runtime permission dialog
        withFrameNanos { }
        delay(450L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !StilModyNotificationHelper.hasNotificationPermission(context)
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        runCatching { Firebase.messaging.token.await() }
            .onSuccess { token -> viewModel.syncFcmToken(token) }
    }

    LaunchedEffect(liveOrderBanner?.id) {
        val alert = liveOrderBanner ?: return@LaunchedEffect
        if (hasNotificationPermission) {
            StilModyNotificationHelper.showOrderStatusNotification(
                context = context,
                orderNumber = alert.orderNumber,
                title = alert.title,
                body = alert.subtitle
            )
        } else {
            com.example.notifications.NotificationAlertEngine.playOrderAlert(context)
        }
    }

    var showNotificationsDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in TopDestination.entries.map { it.route }

    val navigateToOrders: () -> Unit = {
        navController.navigate(ROUTE_ORDERS) {
            popUpTo(ROUTE_CATALOG) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(openOrdersSignal) {
        if (openOrdersSignal > 0) {
            navigateToOrders()
        }
    }

    val chatNotifications = remember(unreadAdminChats) {
        unreadAdminChats.map { chat ->
            CustomerOrderNotification(
                id = "chat_${chat.id}",
                orderNumber = chat.contextTitle.ifBlank { "Чат" },
                title = "Ответ администратора · ${chat.subject.ifBlank { "Поддержка" }}",
                subtitle = chat.lastMessage.ifBlank { "Новое сообщение от магазина" },
                status = com.example.data.model.OrderStatus.CONFIRMED,
                pickupCode = "",
                timestampLabel = "Чат",
                isUnread = true
            )
        }
    }
    val combinedNotifications = remember(chatNotifications, orderNotifications) {
        chatNotifications + orderNotifications
    }
    val totalUnreadNotificationsCount = unreadOrderNotificationsCount + unreadChatRepliesCount

    val markAllCustomerNotificationsAndChatsRead: () -> Unit = {
        viewModel.markOrderNotificationsRead()
        viewModel.dismissLiveOrderBanner()
        val sigs = unreadAdminChats.map { "${it.id}_${it.lastMessage}_${it.updatedAt?.seconds ?: 0L}" }
        if (sigs.isNotEmpty()) {
            dismissedChatSignatures = dismissedChatSignatures + sigs
        }
        unreadAdminChats.forEach { chat ->
            scope.launch { communityRepo.markChatReadByCustomer(chat.id) }
        }
    }

    if (showNotificationsDialog) {
        CustomerNotificationsDialog(
            notifications = combinedNotifications,
            onMarkAllRead = {
                markAllCustomerNotificationsAndChatsRead()
                showNotificationsDialog = false
            },
            onOpenOrders = { notif ->
                if (notif.id.startsWith("chat_")) {
                    val chatId = notif.id.removePrefix("chat_")
                    unreadAdminChats.firstOrNull { it.id == chatId }?.let { chat ->
                        val sig = "${chat.id}_${chat.lastMessage}_${chat.updatedAt?.seconds ?: 0L}"
                        dismissedChatSignatures = dismissedChatSignatures + sig
                    }
                    scope.launch { communityRepo.markChatReadByCustomer(chatId) }
                    showNotificationsDialog = false
                    activeChatTitle = notif.orderNumber.ifBlank { "Чат с магазином" }
                    activeChatSubtitle = "Ответ администратора «Стиль Моды»"
                    navController.navigate("chat/$chatId")
                } else {
                    viewModel.markOrderNotificationRead(notif.id)
                    viewModel.dismissLiveOrderBanner()
                    showNotificationsDialog = false
                    navigateToOrders()
                }
            },
            onDismiss = {
                markAllCustomerNotificationsAndChatsRead()
                showNotificationsDialog = false
            }
        )
    }

    if (!isAppUnlocked && SecurityPrefs.isAnyLockEnabled(context)) {
        AppSecurityLockGate(
            onUnlocked = { isAppUnlocked = true },
            onSignOutFallback = {
                isAppUnlocked = true
                signOutWithCleanup(credentialManager, scope)
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        TopDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val tabLabel = when (dest) {
                                TopDestination.CATALOG -> strings.navCatalog
                                TopDestination.MENU -> strings.navMenu
                                TopDestination.CART -> strings.navCart
                                TopDestination.ORDERS -> strings.navOrders
                                TopDestination.ACCOUNT -> strings.navAccount
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(ROUTE_CATALOG) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    DestinationIconWithBadge(
                                        destination = dest,
                                        label = tabLabel,
                                        selected = selected,
                                        cartCount = cartTotals.totalCount,
                                        ordersUnreadCount = totalUnreadNotificationsCount
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelSmall,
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showTopLevelNav && useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            TopDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val tabLabel = when (dest) {
                                    TopDestination.CATALOG -> strings.navCatalog
                                    TopDestination.MENU -> strings.navMenu
                                    TopDestination.CART -> strings.navCart
                                    TopDestination.ORDERS -> strings.navOrders
                                    TopDestination.ACCOUNT -> strings.navAccount
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(ROUTE_CATALOG) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        DestinationIconWithBadge(
                                            destination = dest,
                                            label = tabLabel,
                                            selected = selected,
                                            cartCount = cartTotals.totalCount,
                                            ordersUnreadCount = totalUnreadNotificationsCount
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel,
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
                        if (showTopLevelNav) {
                            CustomerLiveStatusBar(
                                activeOrder = activeLiveOrder,
                                unreadCount = totalUnreadNotificationsCount,
                                onOpenOrders = navigateToOrders,
                                onOpenNotifications = { showNotificationsDialog = true },
                                showNotificationsBell = currentRoute != ROUTE_CATALOG
                            )
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_CATALOG,
                            enterTransition = {
                                fadeIn(tween(260)) + slideInHorizontally(tween(300)) { it / 8 }
                            },
                            exitTransition = {
                                fadeOut(tween(220)) + slideOutHorizontally(tween(260)) { -it / 10 }
                            },
                            popEnterTransition = {
                                fadeIn(tween(260)) + slideInHorizontally(tween(300)) { -it / 8 }
                            },
                            popExitTransition = {
                                fadeOut(tween(220)) + slideOutHorizontally(tween(260)) { it / 8 }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                    composable(ROUTE_CATALOG) {
                        CatalogScreen(
                            products = products,
                            filterState = filterState,
                            favorites = favorites,
                            promoLabel = storeSettings.promoCodeLabel,
                            promoDiscountPercent = storeSettings.globalDiscountPercent,
                            promoEnabled = storeSettings.promoEnabled,
                            sliders = publishedSliders,
                            isRefreshing = isRefreshing,
                            onRefresh = viewModel::refreshAll,
                            onLoadSliderVideo = { slider ->
                                viewModel.loadPlayableSliderVideoUri(context, slider)
                            },
                            onSelectCategory = viewModel::selectCategory,
                            onSelectSubCategory = viewModel::selectSubCategory,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onSortOptionChange = viewModel::updateSortOption,
                            onTogglePickupToday = viewModel::togglePickupTodayFilter,
                            onToggleDiscounted = viewModel::toggleDiscountedFilter,
                            onOpenProduct = { productId ->
                                navController.navigate("detail/$productId")
                            },
                            onSliderOpenCategory = viewModel::openCategoryFromSlider,
                            onSliderOpenPickupToday = viewModel::openPickupTodayFromSlider,
                            onSliderOpenDiscounts = viewModel::openDiscountsFromSlider,
                            onSliderOpenCatalogAll = viewModel::resetCatalogFilters,
                            onSliderApplyPromoAndOpenCart = { code ->
                                viewModel.applyPromoCode(code)
                                navController.navigate(ROUTE_CART) {
                                    popUpTo(ROUTE_CATALOG) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onQuickAddToCart = viewModel::addToCart,
                            allProductsForFilters = liveProducts,
                            onOpenFavorites = { navController.navigate(ROUTE_FAVORITES) },
                            unreadNotificationsCount = totalUnreadNotificationsCount,
                            onOpenNotifications = { showNotificationsDialog = true },
                            onApplyAdvancedFilters = viewModel::applyAdvancedFilters,
                            onResetFilters = viewModel::resetCatalogFilters
                        )
                    }

                    composable(ROUTE_MENU) {
                        MenuScreen(
                            products = liveProducts,
                            isRefreshing = isRefreshing,
                            onRefresh = viewModel::refreshAll,
                            favoritesCount = favorites.size,
                            onOpenFavorites = { navController.navigate(ROUTE_FAVORITES) },
                            onOpenRoom = { category, subCategory ->
                                viewModel.openRoomFromMenu(category, subCategory)
                                navController.navigate(ROUTE_CATALOG) {
                                    popUpTo(ROUTE_CATALOG) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }

                    composable(ROUTE_FAVORITES) {
                        val favProducts = remember(liveProducts, favorites) {
                            liveProducts.filter { favorites.contains(it.id) }
                        }
                        FavoritesScreen(
                            favoriteProducts = favProducts,
                            onBack = { navController.popBackStack() },
                            onOpenProduct = { productId -> navController.navigate("detail/$productId") },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAddToCart = viewModel::addToCart
                        )
                    }

                    composable(
                        route = ROUTE_CHAT,
                        arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                    ) { entry ->
                        val chatId = entry.arguments?.getString("chatId").orEmpty()
                        val messages by remember(chatId, communityRepo) {
                            communityRepo.observeChatMessages(chatId)
                        }.collectAsStateWithLifecycle(initialValue = emptyList())
                        val userDisplayName = (profileState as? UiState.Success)?.data?.displayName?.ifBlank { userEmail } ?: userEmail
                        LaunchedEffect(chatId) {
                            communityRepo.markChatReadByCustomer(chatId)
                        }
                        ChatScreen(
                            title = activeChatTitle,
                            subtitle = activeChatSubtitle,
                            messages = messages,
                            onBack = { navController.popBackStack() },
                            onSendMessage = { text ->
                                scope.launch {
                                    communityRepo.sendCustomerMessage(chatId, userDisplayName, text)
                                }
                            }
                        )
                    }

                    composable(
                        route = ROUTE_DETAIL,
                        arguments = listOf(navArgument("productId") { type = NavType.StringType })
                    ) { entry ->
                        val productId = entry.arguments?.getString("productId") ?: ""
                        val product = viewModel.findProductById(productId)
                        if (product == null) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(strings.nothingFound)
                                    androidx.compose.material3.TextButton(onClick = { navController.popBackStack() }) {
                                        Text(strings.backBtn)
                                    }
                                }
                            }
                        } else {
                            val mediaItems by remember(product.id) {
                                viewModel.observeProductMedia(product.id)
                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                            val reviews by remember(product.id, communityRepo) {
                                communityRepo.observeProductReviews(product.id)
                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                            val userDisplayName = (profileState as? UiState.Success)?.data?.displayName?.ifBlank { userEmail } ?: userEmail
                            ProductDetailScreen(
                                product = product,
                                mediaItems = mediaItems,
                                storeAddresses = storeAddresses,
                                isFavorite = favorites.contains(product.id),
                                onBack = { navController.popBackStack() },
                                onToggleFavorite = { viewModel.toggleFavorite(product.id) },
                                onAddToCart = viewModel::addToCart,
                                onGoToCart = {
                                    navController.navigate(ROUTE_CART) {
                                        popUpTo(ROUTE_CATALOG) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onLoadPlayableVideo = { media ->
                                    viewModel.loadPlayableVideoUri(context, media)
                                },
                                onInvalidateVideoCache = { media ->
                                    viewModel.invalidateCachedVideo(context, media)
                                },
                                reviews = reviews,
                                currentUserId = currentUserId,
                                currentUserName = userDisplayName,
                                onEncodeReviewPhoto = { uri ->
                                    communityRepo.encodeReviewPhoto(context, uri)
                                },
                                onSubmitReview = { rating, text, photoData, onDone ->
                                    scope.launch {
                                        communityRepo.submitReview(
                                            productId = product.id,
                                            authorName = userDisplayName,
                                            rating = rating,
                                            text = text,
                                            photoDataUri = photoData
                                        ).onSuccess {
                                            onDone()
                                            snackbarHostState.showSnackbar("Отзыв опубликован")
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar(err.localizedMessage ?: "Не удалось отправить отзыв")
                                        }
                                    }
                                },
                                onDeleteReview = { reviewId ->
                                    scope.launch { communityRepo.deleteReview(reviewId) }
                                },
                                onAskAboutProduct = {
                                    scope.launch {
                                        communityRepo.getOrCreateChat(
                                            userName = userDisplayName,
                                            subject = "Товар: ${product.title}",
                                            contextType = "PRODUCT",
                                            contextId = product.id,
                                            contextTitle = product.title
                                        ).onSuccess { chatId ->
                                            activeChatTitle = product.title
                                            activeChatSubtitle = "Вопрос администратору по товару"
                                            navController.navigate("chat/$chatId")
                                        }
                                    }
                                }
                            )
                        }
                    }

                    composable(ROUTE_CART) {
                        CartScreen(
                            cartState = cartState,
                            totals = cartTotals,
                            products = liveProducts,
                            promoCode = promoCode,
                            promoFeedback = promoFeedback,
                            isRefreshing = isRefreshing,
                            onRefresh = viewModel::refreshAll,
                            onUpdateQuantity = viewModel::updateCartQuantity,
                            onApplyPromo = viewModel::applyPromoCode,
                            onProceedToCheckout = { navController.navigate(ROUTE_CHECKOUT) },
                            onExploreCatalog = {
                                navController.navigate(ROUTE_CATALOG) {
                                    popUpTo(ROUTE_CATALOG) { inclusive = true }
                                }
                            },
                            onOpenProduct = { productId ->
                                navController.navigate("detail/$productId")
                            }
                        )
                    }

                    composable(ROUTE_CHECKOUT) {
                        CheckoutScreen(
                            form = checkoutForm,
                            totals = cartTotals,
                            savedAddresses = savedAddresses,
                            storeAddresses = storeAddresses,
                            maskedCards = maskedCards,
                            isSubmitting = isSubmittingOrder,
                            placedOrder = placedOrder,
                            onBack = { navController.popBackStack() },
                            onUpdateForm = viewModel::updateCheckoutForm,
                            onAddCard = viewModel::addCard,
                            onSubmitOrder = viewModel::submitOrder,
                            onOrderDialogConfirm = {
                                viewModel.dismissPlacedOrderDialog()
                                navController.navigate(ROUTE_ORDERS) {
                                    popUpTo(ROUTE_CATALOG) { saveState = false }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(ROUTE_ORDERS) {
                        val userDisplayName = (profileState as? UiState.Success)?.data?.displayName?.ifBlank { userEmail } ?: userEmail
                        OrdersScreen(
                            ordersState = ordersState,
                            isRefreshing = isRefreshing,
                            onRefresh = viewModel::refreshAll,
                            onCancelOrder = viewModel::cancelOrder,
                            onReorder = viewModel::reorderToCart,
                            onOpenOrderChat = { order ->
                                scope.launch {
                                    communityRepo.getOrCreateChat(
                                        userName = userDisplayName,
                                        subject = "Заказ ${order.orderNumber}",
                                        contextType = "ORDER",
                                        contextId = order.id.ifBlank { order.orderNumber },
                                        contextTitle = order.orderNumber
                                    ).onSuccess { chatId ->
                                        activeChatTitle = "Заказ ${order.orderNumber}"
                                        activeChatSubtitle = "Чат с администратором по заказу"
                                        navController.navigate("chat/$chatId")
                                    }
                                }
                            },
                            onExploreCatalog = {
                                navController.navigate(ROUTE_CATALOG) {
                                    popUpTo(ROUTE_CATALOG) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(ROUTE_ACCOUNT) {
                        val userDisplayName = (profileState as? UiState.Success)?.data?.displayName?.ifBlank { userEmail } ?: userEmail
                        AccountScreen(
                            userEmail = userEmail,
                            userPhotoUrl = userPhotoUrl,
                            profileState = profileState,
                            products = liveProducts,
                            favorites = favorites,
                            savedAddresses = savedAddresses,
                            maskedCards = maskedCards,
                            ordersState = ordersState,
                            isSavingProfile = isSavingProfile,
                            isUploadingAvatar = isUploadingAvatar,
                            isRefreshing = isRefreshing,
                            onRefresh = viewModel::refreshAll,
                            isDarkTheme = isDarkTheme,
                            hasNotificationPermission = hasNotificationPermission,
                            fcmTokenRegistered = fcmTokenRegistered,
                            currentLanguage = currentLanguage,
                            onSelectLanguage = onSelectLanguage,
                            onToggleTheme = onToggleTheme,
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onUploadAvatar = viewModel::updateAvatar,
                            onClearAvatar = viewModel::clearAvatar,
                            onSaveProfile = viewModel::saveProfile,
                            onAddAddress = viewModel::addAddress,
                            onDeleteAddress = viewModel::deleteAddress,
                            onAddCard = viewModel::addCard,
                            onDeleteCard = viewModel::deleteCard,
                            onOpenProduct = { productId ->
                                navController.navigate("detail/$productId")
                            },
                            onOpenFavorites = {
                                navController.navigate(ROUTE_FAVORITES)
                            },
                            supportPhone = storeSettings.supportPhone,
                            supportEmail = storeSettings.supportEmail,
                            storeSettings = storeSettings,
                            unreadChatRepliesCount = unreadChatRepliesCount,
                            onOpenSupportChat = {
                                scope.launch {
                                    communityRepo.getOrCreateChat(
                                        userName = userDisplayName,
                                        subject = "Поддержка «Стиль Моды»",
                                        contextType = "GENERAL",
                                        contextId = "support",
                                        contextTitle = "Общий вопрос"
                                    ).onSuccess { chatId ->
                                        activeChatTitle = "Чат с магазином"
                                        activeChatSubtitle = "Онлайн-поддержка «Стиль Моды»"
                                        navController.navigate("chat/$chatId")
                                    }
                                }
                            },
                            onSignOut = {
                                signOutWithCleanup(credentialManager, scope)
                            }
                        )
                    }
                    }
                }
            }

            CustomerLiveOrderAlertBanner(
                alert = liveOrderBanner,
                onOpenOrders = {
                    liveOrderBanner?.let { viewModel.markOrderNotificationRead(it.id) }
                    navigateToOrders()
                },
                onDismiss = viewModel::dismissLiveOrderBanner,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
    }
}

@Composable
private fun DestinationIconWithBadge(
    destination: TopDestination,
    label: String,
    selected: Boolean,
    cartCount: Int,
    ordersUnreadCount: Int
) {
    val iconVector = if (selected) destination.iconFilled else destination.iconOutlined
    val badgeCount = when (destination) {
        TopDestination.CART -> cartCount
        TopDestination.ORDERS -> ordersUnreadCount
        else -> 0
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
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
