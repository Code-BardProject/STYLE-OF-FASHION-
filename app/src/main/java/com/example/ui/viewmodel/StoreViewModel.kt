package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CartItemEntity
import com.example.data.model.FulfillmentType
import com.example.data.model.FurnitureCategory
import com.example.data.model.FurnitureFinish
import com.example.data.model.FurnitureProduct
import com.example.data.model.HeroSliderEntity
import com.example.data.model.MaskedCardEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductMediaEntity
import com.example.data.model.PromoCodeEntity
import com.example.data.model.SavedAddressEntity
import com.example.data.model.SortOption
import com.example.data.model.StoreAddressEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.UserProfile
import com.example.data.model.formatStructuredDeliveryAddress
import com.example.data.model.toFurnitureProduct
import com.example.data.network.PaymentApiClient
import com.example.data.network.PaymentInitResult
import com.example.data.repository.StoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CatalogFilterState(
    val selectedCategory: FurnitureCategory = FurnitureCategory.ALL,
    val selectedSubCategory: String = "",
    val searchQuery: String = "",
    val sortOption: SortOption = SortOption.POPULAR,
    val onlyPickupToday: Boolean = false,
    val onlyDiscounted: Boolean = false,
    val onlyInStock: Boolean = false,
    val minPriceRub: Long? = null,
    val maxPriceRub: Long? = null,
    val selectedMaterials: Set<String> = emptySet(),
    val selectedColors: Set<String> = emptySet()
) {
    fun activeAdvancedCount(): Int {
        var c = 0
        if (onlyInStock) c++
        if (minPriceRub != null || maxPriceRub != null) c++
        c += selectedMaterials.size
        c += selectedColors.size
        return c
    }
}

data class CheckoutFormState(
    val fulfillmentType: FulfillmentType = FulfillmentType.DELIVERY,
    val recipientName: String = "",
    val recipientPhone: String = "",
    val recipientEmail: String = "",
    val deliveryAddress: String = "",
    val country: String = "",
    val region: String = "",
    val city: String = "",
    val village: String = "",
    val street: String = "",
    val houseNumber: String = "",
    val houseDrop: String = "",
    val building: String = "",
    val floor: String = "",
    val apartment: String = "",
    val selectedShowroomId: String = "",
    val deliverySlot: String = "Завтра, 14:00 – 18:00",
    val paymentMethod: PaymentMethod = PaymentMethod.IDRAM,
    val selectedCardId: String = "",
    val comment: String = ""
) {
    fun resolvedDeliveryAddress(): String = formatStructuredDeliveryAddress(
        country = country,
        region = region,
        city = city,
        village = village,
        street = street,
        houseNumber = houseNumber,
        houseDrop = houseDrop,
        building = building,
        floor = floor,
        apartment = apartment,
        fallback = deliveryAddress
    )
}

data class CartTotals(
    val subtotalRub: Long = 0L,
    val discountRub: Long = 0L,
    val deliveryFeeRub: Long = 0L,
    val totalRub: Long = 0L,
    val totalCount: Int = 0,
    val freeDeliveryThresholdRub: Long = 0L
)

data class CustomerOrderNotification(
    val id: String,
    val orderNumber: String,
    val title: String,
    val subtitle: String,
    val status: OrderStatus,
    val pickupCode: String,
    val timestampLabel: String,
    val isUnread: Boolean = true
)

class StoreViewModel(
    private val repository: StoreRepository,
    private val currentUserId: String,
    initialReadNotificationIds: Set<String> = emptySet(),
    private val onPersistReadNotificationIds: (Set<String>) -> Unit = {}
) : ViewModel() {

    private val _filterState = MutableStateFlow(CatalogFilterState())
    val filterState: StateFlow<CatalogFilterState> = _filterState.asStateFlow()

    private val _promoCode = MutableStateFlow("")
    val promoCode: StateFlow<String> = _promoCode.asStateFlow()

    private val _promoFeedback = MutableStateFlow<String?>(null)
    val promoFeedback: StateFlow<String?> = _promoFeedback.asStateFlow()

    private val _checkoutForm = MutableStateFlow(CheckoutFormState())
    val checkoutForm: StateFlow<CheckoutFormState> = _checkoutForm.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

    private val _placedOrder = MutableStateFlow<OrderEntity?>(null)
    val placedOrder: StateFlow<OrderEntity?> = _placedOrder.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _isUploadingAvatar = MutableStateFlow(false)
    val isUploadingAvatar: StateFlow<Boolean> = _isUploadingAvatar.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val knownOrderStates = mutableMapOf<String, String>()
    private var hasOrderBaseline = false
    private val readNotificationIds = mutableSetOf<String>().apply { addAll(initialReadNotificationIds) }
    private val _dismissedLiveOrderKeys = MutableStateFlow(
        initialReadNotificationIds.filter { it.startsWith("livebar_") }.toSet()
    )

    private val _orderNotifications = MutableStateFlow<List<CustomerOrderNotification>>(emptyList())
    val orderNotifications: StateFlow<List<CustomerOrderNotification>> = _orderNotifications.asStateFlow()

    private val _liveOrderBanner = MutableStateFlow<CustomerOrderNotification?>(null)
    val liveOrderBanner: StateFlow<CustomerOrderNotification?> = _liveOrderBanner.asStateFlow()

    private val _fcmTokenRegistered = MutableStateFlow(false)
    val fcmTokenRegistered: StateFlow<Boolean> = _fcmTokenRegistered.asStateFlow()

    private val _pendingCheckoutUrl = MutableStateFlow<String?>(null)
    val pendingCheckoutUrl: StateFlow<String?> = _pendingCheckoutUrl.asStateFlow()

    private val _activePromoCodes = MutableStateFlow<List<PromoCodeEntity>>(emptyList())
    val activePromoCodes: StateFlow<List<PromoCodeEntity>> = _activePromoCodes.asStateFlow()

    fun setActivePromoCodes(codes: List<PromoCodeEntity>) {
        _activePromoCodes.value = codes
    }

    fun consumePendingCheckoutUrl() {
        _pendingCheckoutUrl.value = null
    }

    val unreadOrderNotificationsCount: StateFlow<Int> = _orderNotifications
        .map { list -> list.count { it.isUnread } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0
        )

    val storeSettingsState: StateFlow<StoreSettingsEntity> = repository.observeStoreSettings()
        .map { it ?: StoreSettingsEntity() }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing store settings", firestoreError ?: error)
            emit(StoreSettingsEntity())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StoreSettingsEntity()
        )

    val storeAddressesState: StateFlow<List<StoreAddressEntity>> = repository.observeStoreAddresses()
        .map { addresses ->
            if (addresses.isNotEmpty() && addresses.none { it.id == _checkoutForm.value.selectedShowroomId }) {
                _checkoutForm.update { it.copy(selectedShowroomId = addresses.first().id) }
            }
            addresses
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val liveCatalogProducts: StateFlow<List<FurnitureProduct>> = combine(
        repository.observePublishedProducts(),
        storeSettingsState
    ) { remoteEntities, settings ->
        val remoteMapped = remoteEntities.map { it.toFurnitureProduct() }
        val pct = if (settings.promoEnabled) settings.globalDiscountPercent.coerceIn(0L, 90L) else 0L
        if (pct > 0L) {
            remoteMapped.map { product ->
                val basePrice = product.oldPriceRub?.takeIf { it > product.priceRub } ?: product.priceRub
                val globalDiscountedPrice = ((basePrice * (100L - pct)) / 100L).coerceAtLeast(1L)
                if (product.oldPriceRub != null && product.oldPriceRub > product.priceRub && product.priceRub <= globalDiscountedPrice) {
                    product
                } else {
                    product.copy(
                        priceRub = globalDiscountedPrice,
                        oldPriceRub = basePrice
                    )
                }
            }
        } else {
            remoteMapped
        }
    }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing remote products", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val publishedSlidersState: StateFlow<List<HeroSliderEntity>> = repository.observePublishedSliders()
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing hero sliders", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            if (profile != null) prefillCheckoutFromProfile(profile)
            UiState.Success(profile)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Не удалось загрузить профиль"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val savedAddressesState: StateFlow<List<SavedAddressEntity>> = repository.observeSavedAddresses(currentUserId)
        .map { list ->
            val primary = list.firstOrNull { it.primaryFlag } ?: list.firstOrNull()
            if (primary != null && _checkoutForm.value.resolvedDeliveryAddress().isBlank()) {
                _checkoutForm.update {
                    it.copy(
                        deliveryAddress = primary.formattedFull(),
                        country = it.country.ifBlank { primary.country },
                        region = it.region.ifBlank { primary.region },
                        city = it.city.ifBlank { primary.city },
                        village = it.village.ifBlank { primary.village },
                        street = it.street.ifBlank { primary.street },
                        houseNumber = it.houseNumber.ifBlank { primary.houseNumber },
                        houseDrop = it.houseDrop.ifBlank { primary.houseDrop },
                        building = it.building.ifBlank { primary.building },
                        floor = it.floor.ifBlank { primary.floor },
                        apartment = it.apartment.ifBlank { primary.apartment }
                    )
                }
            }
            list
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val maskedCardsState: StateFlow<List<MaskedCardEntity>> = repository.observeMaskedCards(currentUserId)
        .map { cards ->
            val primary = cards.firstOrNull { it.primaryFlag } ?: cards.firstOrNull()
            if (primary != null && _checkoutForm.value.selectedCardId.isBlank()) {
                _checkoutForm.update { it.copy(selectedCardId = primary.id) }
            }
            cards
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val cartState: StateFlow<UiState<List<CartItemEntity>>> = repository.observeCart(currentUserId)
        .map<List<CartItemEntity>, UiState<List<CartItemEntity>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Не удалось загрузить корзину"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val favoritesState: StateFlow<Set<String>> = repository.observeFavorites(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(emptySet())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptySet()
        )

    val ordersState: StateFlow<UiState<List<OrderEntity>>> = repository.observeOrders(currentUserId)
        .map<List<OrderEntity>, UiState<List<OrderEntity>>> { orders ->
            detectOrderUpdates(orders)
            UiState.Success(orders)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Не удалось загрузить заказы"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val activeLiveOrder: StateFlow<OrderEntity?> = combine(
        ordersState,
        _dismissedLiveOrderKeys
    ) { state, dismissedKeys ->
        val list = (state as? UiState.Success)?.data ?: emptyList()
        val candidate = list.firstOrNull {
            it.status != OrderStatus.DELIVERED.name && it.status != OrderStatus.CANCELLED.name
        } ?: return@combine null
        val liveKey = "livebar_${candidate.id.ifBlank { candidate.orderNumber }}_${candidate.status}_${candidate.paymentStatus}"
        if (liveKey in dismissedKeys) null else candidate
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val filteredProducts: StateFlow<List<FurnitureProduct>> = combine(
        liveCatalogProducts,
        _filterState
    ) { allProducts, state ->
        val q = state.searchQuery.trim().lowercase()
        val base = allProducts.filter { product ->
            val matchesCat = state.selectedCategory == FurnitureCategory.ALL ||
                product.category == state.selectedCategory
            val matchesSubCat = state.selectedSubCategory.isBlank() ||
                product.subCategory.equals(state.selectedSubCategory, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                product.title.lowercase().contains(q) ||
                product.subtitle.lowercase().contains(q) ||
                product.article.lowercase().contains(q) ||
                product.category.label.lowercase().contains(q) ||
                product.subCategory.lowercase().contains(q)
            val matchesPickup = !state.onlyPickupToday || product.readyForPickupToday
            val matchesDiscount = !state.onlyDiscounted || product.oldPriceRub != null
            val matchesStock = !state.onlyInStock || product.stockCount > 0
            val matchesMin = state.minPriceRub == null || product.priceRub >= state.minPriceRub
            val matchesMax = state.maxPriceRub == null || product.priceRub <= state.maxPriceRub
            val matchesMaterial = state.selectedMaterials.isEmpty() || state.selectedMaterials.any { mat ->
                product.frameMaterial.contains(mat, ignoreCase = true) ||
                    product.upholsteryMaterial.contains(mat, ignoreCase = true)
            }
            val matchesColor = state.selectedColors.isEmpty() || state.selectedColors.any { color ->
                product.finishes.any { it.name.equals(color, ignoreCase = true) }
            }
            matchesCat && matchesSubCat && matchesQuery && matchesPickup && matchesDiscount &&
                matchesStock && matchesMin && matchesMax && matchesMaterial && matchesColor
        }
        when (state.sortOption) {
            SortOption.POPULAR -> base
            SortOption.PRICE_ASC -> base.sortedBy { it.priceRub }
            SortOption.PRICE_DESC -> base.sortedByDescending { it.priceRub }
            SortOption.RATING -> base.sortedByDescending { it.rating }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val cartTotals: StateFlow<CartTotals> = combine(
        cartState,
        _promoCode,
        _checkoutForm,
        storeSettingsState,
        _activePromoCodes
    ) { state, promo, _checkout, settings, promoList ->
        val items = (state as? UiState.Success)?.data ?: emptyList()
        val subtotal = items.sumOf { it.unitPriceRub * it.quantity }
        val totalCount = items.sumOf { it.quantity.toInt() }
        val cleanPromo = promo.trim()
        val configuredCode = settings.promoCodeLabel.trim()
        val matchedDynamicPromo = promoList.firstOrNull {
            it.active &&
                it.code.trim().equals(cleanPromo, ignoreCase = true) &&
                it.discountPercent in 1L..90L &&
                subtotal >= it.minOrderRub
        }
        val promoMatchesStore = settings.promoEnabled &&
            configuredCode.isNotBlank() &&
            cleanPromo.equals(configuredCode, ignoreCase = true) &&
            settings.globalDiscountPercent in 1L..90L
        val effectivePercent = when {
            matchedDynamicPromo != null -> matchedDynamicPromo.discountPercent
            promoMatchesStore -> settings.globalDiscountPercent
            else -> 0L
        }
        val discount = if (effectivePercent > 0L) {
            ((subtotal * effectivePercent) / 100L).coerceAtMost(subtotal)
        } else {
            0L
        }
        val afterDiscount = (subtotal - discount).coerceAtLeast(0L)
        CartTotals(
            subtotalRub = subtotal,
            discountRub = discount,
            deliveryFeeRub = 0L,
            totalRub = afterDiscount,
            totalCount = totalCount,
            freeDeliveryThresholdRub = 0L
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = CartTotals()
    )

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(currentUserId)
        }
    }

    private fun prefillCheckoutFromProfile(profile: UserProfile) {
        val resolvedAddr = profile.formattedDeliveryAddress()
        _checkoutForm.update { current ->
            current.copy(
                recipientName = current.recipientName.ifBlank { profile.displayName },
                recipientPhone = current.recipientPhone.ifBlank { profile.phone },
                recipientEmail = current.recipientEmail.ifBlank { profile.email },
                deliveryAddress = current.deliveryAddress.ifBlank { resolvedAddr },
                country = current.country.ifBlank { profile.country },
                region = current.region.ifBlank { profile.region },
                city = current.city.ifBlank { profile.city },
                village = current.village.ifBlank { profile.village },
                street = current.street.ifBlank { profile.street },
                houseNumber = current.houseNumber.ifBlank { profile.houseNumber },
                houseDrop = current.houseDrop.ifBlank { profile.houseDrop },
                building = current.building.ifBlank { profile.building },
                floor = current.floor.ifBlank { profile.floor },
                apartment = current.apartment.ifBlank { profile.apartment }
            )
        }
    }

    fun findProductById(productId: String): FurnitureProduct? =
        liveCatalogProducts.value.firstOrNull { it.id == productId }

    fun observeProductMedia(productId: String): Flow<List<ProductMediaEntity>> =
        repository.observeProductMedia(productId)

    suspend fun loadPlayableVideoUri(context: Context, media: ProductMediaEntity): Uri? =
        repository.loadPlayableVideoUri(context, media)

    fun invalidateCachedVideo(context: Context, media: ProductMediaEntity) {
        repository.invalidateCachedVideo(context, media)
    }

    suspend fun loadPlayableSliderVideoUri(context: Context, slider: HeroSliderEntity): Uri? =
        repository.loadPlayableSliderVideoUri(context, slider)

    fun refreshAll() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val startedAt = System.currentTimeMillis()
            repository.refreshAll(currentUserId)
            val remaining = 350L - (System.currentTimeMillis() - startedAt)
            if (remaining > 0L) kotlinx.coroutines.delay(remaining)
            _isRefreshing.value = false
        }
    }

    fun selectCategory(category: FurnitureCategory) {
        _filterState.update { it.copy(selectedCategory = category, selectedSubCategory = "") }
    }

    fun selectSubCategory(subCategory: String) {
        _filterState.update {
            it.copy(
                selectedSubCategory = if (it.selectedSubCategory == subCategory) "" else subCategory
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun updateSortOption(option: SortOption) {
        _filterState.update { it.copy(sortOption = option) }
    }

    fun togglePickupTodayFilter() {
        _filterState.update { it.copy(onlyPickupToday = !it.onlyPickupToday) }
    }

    fun toggleDiscountedFilter() {
        _filterState.update { it.copy(onlyDiscounted = !it.onlyDiscounted) }
    }

    fun openCategoryFromSlider(category: FurnitureCategory) {
        _filterState.update {
            it.copy(
                selectedCategory = category,
                selectedSubCategory = "",
                searchQuery = "",
                onlyPickupToday = false,
                onlyDiscounted = false
            )
        }
    }

    fun openRoomFromMenu(category: FurnitureCategory, subCategory: String = "") {
        _filterState.update {
            it.copy(
                selectedCategory = category,
                selectedSubCategory = subCategory,
                searchQuery = "",
                onlyPickupToday = false,
                onlyDiscounted = false
            )
        }
    }

    fun openPickupTodayFromSlider() {
        _filterState.update {
            it.copy(
                selectedCategory = FurnitureCategory.ALL,
                searchQuery = "",
                onlyPickupToday = true,
                onlyDiscounted = false
            )
        }
    }

    fun openDiscountsFromSlider() {
        _filterState.update {
            it.copy(
                selectedCategory = FurnitureCategory.ALL,
                searchQuery = "",
                onlyPickupToday = false,
                onlyDiscounted = true
            )
        }
    }

    fun applyAdvancedFilters(
        onlyInStock: Boolean,
        minPriceRub: Long?,
        maxPriceRub: Long?,
        selectedMaterials: Set<String>,
        selectedColors: Set<String>
    ) {
        _filterState.update {
            it.copy(
                onlyInStock = onlyInStock,
                minPriceRub = minPriceRub,
                maxPriceRub = maxPriceRub,
                selectedMaterials = selectedMaterials,
                selectedColors = selectedColors
            )
        }
    }

    fun resetCatalogFilters() {
        _filterState.value = CatalogFilterState()
    }

    fun applyPromoCode(rawCode: String) {
        val code = rawCode.trim()
        val settings = storeSettingsState.value
        val activeCode = settings.promoCodeLabel.trim()
        val subtotal = (cartState.value as? UiState.Success)?.data?.sumOf { it.unitPriceRub * it.quantity } ?: 0L
        val matchedDynamic = _activePromoCodes.value.firstOrNull {
            it.active && it.code.trim().equals(code, ignoreCase = true) && it.discountPercent in 1L..90L
        }
        when {
            code.isEmpty() -> {
                _promoCode.value = ""
                _promoFeedback.value = null
            }
            matchedDynamic != null && subtotal < matchedDynamic.minOrderRub -> {
                _promoCode.value = ""
                _promoFeedback.value = "Минимальная сумма заказа для ${matchedDynamic.code}: ${matchedDynamic.minOrderRub} ֏"
            }
            matchedDynamic != null -> {
                _promoCode.value = matchedDynamic.code
                _promoFeedback.value = "Промокод ${matchedDynamic.code} применён: скидка ${matchedDynamic.discountPercent}%"
            }
            settings.promoEnabled && activeCode.isNotBlank() && code.equals(activeCode, ignoreCase = true) && settings.globalDiscountPercent in 1L..90L -> {
                _promoCode.value = activeCode
                _promoFeedback.value = "Промокод $activeCode применён: скидка ${settings.globalDiscountPercent}%"
            }
            else -> {
                _promoCode.value = ""
                _promoFeedback.value = "Промокод не найден или не активен"
            }
        }
    }

    fun addToCart(product: FurnitureProduct, finish: FurnitureFinish) {
        viewModelScope.launch {
            repository.addToCart(product, finish)
                .onSuccess { _actionMessage.value = "«${product.title}» добавлен в корзину" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Ошибка добавления в корзину" }
        }
    }

    fun updateCartQuantity(cartItemId: String, newQty: Long) {
        viewModelScope.launch {
            repository.updateCartQuantity(cartItemId, newQty)
                .onFailure { _actionMessage.value = "Не удалось обновить количество" }
        }
    }

    fun toggleFavorite(productId: String) {
        val currentlyFav = favoritesState.value.contains(productId)
        viewModelScope.launch {
            repository.toggleFavorite(productId, currentlyFav)
                .onSuccess {
                    _actionMessage.value = if (currentlyFav) "Удалено из избранного" else "Сохранено в избранное"
                }
                .onFailure { _actionMessage.value = "Не удалось обновить избранное" }
        }
    }

    fun updateCheckoutForm(transform: (CheckoutFormState) -> CheckoutFormState) {
        _checkoutForm.update(transform)
    }

    fun submitOrder() {
        val items = (cartState.value as? UiState.Success)?.data ?: emptyList()
        if (items.isEmpty()) {
            _actionMessage.value = "Добавьте мебель в корзину"
            return
        }
        val form = _checkoutForm.value
        val cleanName = form.recipientName.trim()
        val cleanPhone = form.recipientPhone.trim()
        val resolvedAddr = form.resolvedDeliveryAddress()
        if (cleanName.isEmpty()) {
            _actionMessage.value = "Введите имя получателя"
            return
        }
        if (cleanPhone.isEmpty()) {
            _actionMessage.value = "Введите контактный телефон"
            return
        }
        if (form.fulfillmentType == FulfillmentType.DELIVERY && resolvedAddr.isBlank()) {
            _actionMessage.value = "Укажите или выберите адрес доставки"
            return
        }
        val selectedCard = if (form.paymentMethod == PaymentMethod.CARD_ONLINE) {
            val card = maskedCardsState.value.firstOrNull { it.id == form.selectedCardId }
                ?: maskedCardsState.value.firstOrNull()
            if (card == null) {
                _actionMessage.value = "Привяжите банковскую карту для онлайн-оплаты"
                return
            }
            card
        } else {
            null
        }

        val selectedAddress = storeAddressesState.value.firstOrNull { it.id == form.selectedShowroomId }
            ?: storeAddressesState.value.firstOrNull()
        if (form.fulfillmentType == FulfillmentType.PICKUP && selectedAddress == null) {
            _actionMessage.value = "Адреса самовывоза пока не добавлены — выберите доставку"
            return
        }
        val totals = cartTotals.value

        viewModelScope.launch {
            _isSubmittingOrder.value = true
            repository.placeOrder(
                cartItems = items,
                fulfillmentType = form.fulfillmentType,
                recipientName = cleanName,
                recipientPhone = cleanPhone,
                recipientEmail = form.recipientEmail,
                deliveryAddress = resolvedAddr,
                country = form.country,
                region = form.region,
                city = form.city,
                village = form.village,
                street = form.street,
                houseNumber = form.houseNumber,
                houseDrop = form.houseDrop,
                building = form.building,
                floor = form.floor,
                apartment = form.apartment,
                pickupShowroomId = selectedAddress?.id.orEmpty(),
                pickupShowroomName = selectedAddress?.let {
                    listOf(it.name, it.formattedAddress()).filter { p -> p.isNotBlank() }.joinToString(" · ")
                }.orEmpty(),
                deliverySlot = form.deliverySlot,
                paymentMethod = form.paymentMethod,
                selectedCard = selectedCard,
                promoCode = _promoCode.value,
                subtotalRub = totals.subtotalRub,
                discountRub = totals.discountRub,
                deliveryFeeRub = totals.deliveryFeeRub,
                totalRub = totals.totalRub,
                comment = form.comment
            ).onSuccess { createdOrder ->
                _isSubmittingOrder.value = false
                _placedOrder.value = createdOrder
                _promoCode.value = ""
                _promoFeedback.value = null
                if (form.paymentMethod == PaymentMethod.IDRAM || form.paymentMethod == PaymentMethod.AMERIABANK) {
                    val paymentInit = PaymentApiClient.initOnlinePayment(
                        method = form.paymentMethod,
                        orderId = createdOrder.id,
                        orderNumber = createdOrder.orderNumber,
                        amountAmd = createdOrder.totalRub,
                        customerEmail = form.recipientEmail,
                        languageCode = "ru"
                    )
                    when (paymentInit) {
                        is PaymentInitResult.Ready -> {
                            _pendingCheckoutUrl.value = paymentInit.checkoutUrl
                        }
                        is PaymentInitResult.NotConfigured -> {
                            _actionMessage.value = "Заказ создан (${createdOrder.orderNumber}). ${paymentInit.message}"
                        }
                        is PaymentInitResult.Error -> {
                            _actionMessage.value = "Заказ создан (${createdOrder.orderNumber}), но онлайн-оплата не запустилась: ${paymentInit.message}"
                        }
                    }
                }
            }.onFailure { err ->
                _isSubmittingOrder.value = false
                _actionMessage.value = err.localizedMessage ?: "Не удалось оформить заказ"
            }
        }
    }

    fun dismissPlacedOrderDialog() {
        _placedOrder.value = null
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelOrder(orderId)
                .onSuccess { _actionMessage.value = "Заказ отменён" }
                .onFailure { _actionMessage.value = "Не удалось отменить заказ" }
        }
    }

    fun reorderToCart(order: OrderEntity) {
        if (order.items.isEmpty()) {
            _actionMessage.value = "В этом заказе нет товаров для повтора"
            return
        }
        viewModelScope.launch {
            var addedCount = 0
            order.items.forEach { line ->
                val resolvedProduct = findProductById(line.productId) ?: FurnitureProduct(
                    id = line.productId.ifBlank { line.title.hashCode().toString() },
                    title = line.title,
                    subtitle = "Повтор из заказа ${order.orderNumber}",
                    category = FurnitureCategory.LOUNGE_HALL,
                    priceRub = line.unitPriceRub.coerceAtLeast(1000L),
                    widthCm = 120,
                    depthCm = 80,
                    heightCm = 75,
                    frameMaterial = "Массив дуба",
                    upholsteryMaterial = line.selectedFinish,
                    deliveryDays = "1–3 дня",
                    readyForPickupToday = true,
                    rating = 4.9,
                    reviewsCount = 12,
                    imageKey = "sofa",
                    finishes = listOf(FurnitureFinish("custom", line.selectedFinish.ifBlank { "Фирменная отделка" }, 0xFFEAE4D8L)),
                    description = "Повторный заказ модели из каталога «Стиль Моды»."
                )
                val fallbackFinish = resolvedProduct.finishes.firstOrNull()
                val finish = resolvedProduct.finishes.firstOrNull {
                    it.name.equals(line.selectedFinish, ignoreCase = true)
                } ?: FurnitureFinish(
                    id = "custom_${line.selectedFinish.hashCode()}",
                    name = line.selectedFinish.ifBlank { fallbackFinish?.name ?: "Фирменная отделка" },
                    colorHex = fallbackFinish?.colorHex ?: 0xFFEAE4D8L
                )
                val qty = line.quantity.coerceIn(1L, 10L).toInt()
                repeat(qty) {
                    if (repository.addToCart(resolvedProduct, finish).isSuccess) {
                        addedCount++
                    }
                }
            }
            _actionMessage.value = if (addedCount > 0) {
                "Товары из заказа ${order.orderNumber} добавлены в корзину ($addedCount шт.)"
            } else {
                "Не удалось повторить заказ"
            }
        }
    }

    fun updateAvatar(avatarDataUri: String) {
        if (avatarDataUri.isBlank()) return
        viewModelScope.launch {
            _isUploadingAvatar.value = true
            repository.updateAvatar(currentUserId, avatarDataUri)
                .onSuccess { _actionMessage.value = "Фото профиля обновлено" }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Не удалось сохранить аватар"
                }
            _isUploadingAvatar.value = false
        }
    }

    fun clearAvatar() {
        viewModelScope.launch {
            _isUploadingAvatar.value = true
            repository.updateAvatar(currentUserId, "")
                .onSuccess { _actionMessage.value = "Фото профиля удалено" }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Не удалось удалить фото"
                }
            _isUploadingAvatar.value = false
        }
    }

    fun saveProfile(
        displayName: String,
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
    ) {
        if (displayName.trim().isEmpty()) {
            _actionMessage.value = "Имя не может быть пустым"
            return
        }
        val formattedAddress = formatStructuredDeliveryAddress(
            country = country,
            region = region,
            city = city,
            village = village,
            street = street,
            houseNumber = houseNumber,
            houseDrop = houseDrop,
            building = building,
            floor = floor,
            apartment = apartment
        )
        viewModelScope.launch {
            _isSavingProfile.value = true
            repository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                phone = phone,
                country = country,
                region = region,
                city = city,
                village = village,
                street = street,
                houseNumber = houseNumber,
                houseDrop = houseDrop,
                building = building,
                floor = floor,
                apartment = apartment
            ).onSuccess {
                _isSavingProfile.value = false
                _checkoutForm.update {
                    it.copy(
                        recipientName = displayName.trim(),
                        recipientPhone = phone.trim(),
                        deliveryAddress = formattedAddress.ifBlank { it.deliveryAddress },
                        country = country.trim(),
                        region = region.trim(),
                        city = city.trim(),
                        village = village.trim(),
                        street = street.trim(),
                        houseNumber = houseNumber.trim(),
                        houseDrop = houseDrop.trim(),
                        building = building.trim(),
                        floor = floor.trim(),
                        apartment = apartment.trim()
                    )
                }
                _actionMessage.value = "Профиль и адрес доставки сохранены"
            }.onFailure { err ->
                _isSavingProfile.value = false
                _actionMessage.value = err.localizedMessage ?: "Ошибка сохранения профиля"
            }
        }
    }

    fun addAddress(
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
    ) {
        viewModelScope.launch {
            repository.addSavedAddress(
                label = label,
                country = country,
                region = region,
                city = city,
                village = village,
                street = street,
                houseNumber = houseNumber,
                houseDrop = houseDrop,
                building = building,
                floor = floor,
                apartment = apartment,
                entranceNote = entranceNote,
                primaryFlag = primaryFlag
            )
                .onSuccess { _actionMessage.value = "Адрес сохранён" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Не удалось сохранить адрес" }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteSavedAddress(addressId)
                .onSuccess { _actionMessage.value = "Адрес удалён" }
                .onFailure { _actionMessage.value = "Ошибка удаления адреса" }
        }
    }

    fun addCard(
        rawNumber: String,
        expiry: String,
        holderName: String,
        cvc: String,
        primaryFlag: Boolean
    ) {
        viewModelScope.launch {
            repository.addMaskedCard(rawNumber, expiry, holderName, cvc, primaryFlag)
                .onSuccess { newCardId ->
                    _checkoutForm.update { form ->
                        if (newCardId.isNotBlank()) form.copy(selectedCardId = newCardId) else form
                    }
                    _actionMessage.value = "Карта привязана (сохранены только последние 4 цифры)"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Проверьте данные карты" }
        }
    }

    fun deleteCard(cardId: String) {
        viewModelScope.launch {
            repository.deleteMaskedCard(cardId)
                .onSuccess { _actionMessage.value = "Карта удалена" }
                .onFailure { _actionMessage.value = "Ошибка удаления карты" }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun syncFcmToken(token: String) {
        if (token.isBlank()) return
        viewModelScope.launch {
            repository.registerFcmToken(token)
                .onSuccess { _fcmTokenRegistered.value = true }
                .onFailure { err -> Log.w(TAG, "FCM token registration failed", err) }
        }
    }

    private fun persistReadIds() {
        onPersistReadNotificationIds(readNotificationIds.toSet())
    }

    private fun liveBarKeyFor(order: OrderEntity): String =
        "livebar_${order.id.ifBlank { order.orderNumber }}_${order.status}_${order.paymentStatus}"

    fun dismissLiveOrderBanner() {
        val bannerId = _liveOrderBanner.value?.id
        _liveOrderBanner.value = null
        val currentActive = (ordersState.value as? UiState.Success)?.data.orEmpty()
            .firstOrNull { it.status != OrderStatus.DELIVERED.name && it.status != OrderStatus.CANCELLED.name }
        val keysToAdd = buildSet {
            if (!bannerId.isNullOrBlank()) add(bannerId)
            currentActive?.let { add(liveBarKeyFor(it)) }
        }
        if (keysToAdd.isNotEmpty()) {
            readNotificationIds.addAll(keysToAdd)
            val liveKeys = keysToAdd.filter { it.startsWith("livebar_") }.toSet()
            if (liveKeys.isNotEmpty()) {
                _dismissedLiveOrderKeys.update { it + liveKeys }
            }
            persistReadIds()
        }
        if (!bannerId.isNullOrBlank()) {
            _orderNotifications.update { list ->
                list.map { if (it.id == bannerId) it.copy(isUnread = false) else it }
            }
        }
    }

    fun markOrderNotificationsRead() {
        val activeOrders = (ordersState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.status != OrderStatus.DELIVERED.name && it.status != OrderStatus.CANCELLED.name }
        val liveKeys = activeOrders.map { liveBarKeyFor(it) }.toSet()
        val idsToMark = buildSet {
            _orderNotifications.value.forEach { add(it.id) }
            _liveOrderBanner.value?.id?.let { add(it) }
            addAll(liveKeys)
        }
        if (idsToMark.isNotEmpty()) {
            readNotificationIds.addAll(idsToMark)
            if (liveKeys.isNotEmpty()) {
                _dismissedLiveOrderKeys.update { it + liveKeys }
            }
            persistReadIds()
        }
        _orderNotifications.update { list -> list.map { it.copy(isUnread = false) } }
        _liveOrderBanner.value = null
    }

    fun markOrderNotificationRead(id: String) {
        val liveKey = if (id.isNotBlank() && !id.startsWith("chat_")) "livebar_$id" else null
        if (id.isNotBlank()) {
            readNotificationIds.add(id)
            if (liveKey != null) {
                readNotificationIds.add(liveKey)
                _dismissedLiveOrderKeys.update { it + liveKey }
            }
            persistReadIds()
        }
        _orderNotifications.update { list ->
            list.map { if (it.id == id) it.copy(isUnread = false) else it }
        }
        if (_liveOrderBanner.value?.id == id) {
            _liveOrderBanner.value = null
        }
    }

    private fun detectOrderUpdates(orders: List<OrderEntity>) {
        val formatter = SimpleDateFormat("HH:mm", Locale.forLanguageTag("ru-RU"))
        if (!hasOrderBaseline) {
            orders.forEach { ord ->
                val key = ord.id.ifBlank { ord.orderNumber }
                knownOrderStates[key] = "${ord.status}|${ord.paymentStatus}"
            }
            val activeAlerts = orders
                .filter { it.status != OrderStatus.DELIVERED.name && it.status != OrderStatus.CANCELLED.name }
                .take(6)
                .map { ord -> buildCustomerNotification(ord, formatter, isNew = false, unread = false) }
            if (activeAlerts.isNotEmpty()) {
                _orderNotifications.value = activeAlerts
            }
            hasOrderBaseline = true
            return
        }

        val freshEvents = mutableListOf<CustomerOrderNotification>()
        orders.forEach { ord ->
            val key = ord.id.ifBlank { ord.orderNumber }
            val signature = "${ord.status}|${ord.paymentStatus}"
            val eventId = "${key}_${ord.status}_${ord.paymentStatus}"
            val isAlreadyRead = readNotificationIds.contains(eventId)
            val prev = knownOrderStates[key]
            if (prev == null) {
                knownOrderStates[key] = signature
                freshEvents += buildCustomerNotification(ord, formatter, isNew = true, unread = !isAlreadyRead)
            } else if (prev != signature) {
                knownOrderStates[key] = signature
                freshEvents += buildCustomerNotification(ord, formatter, isNew = false, unread = !isAlreadyRead)
            }
        }
        if (freshEvents.isNotEmpty()) {
            _orderNotifications.update { current ->
                (freshEvents + current)
                    .distinctBy { it.id }
                    .map { item ->
                        if (readNotificationIds.contains(item.id)) item.copy(isUnread = false) else item
                    }
                    .take(20)
            }
            val firstUnread = freshEvents.firstOrNull { it.isUnread }
            if (firstUnread != null) {
                _liveOrderBanner.value = firstUnread
            }
        }
    }

    private fun buildCustomerNotification(
        order: OrderEntity,
        formatter: SimpleDateFormat,
        isNew: Boolean,
        unread: Boolean
    ): CustomerOrderNotification {
        val status = OrderStatus.safeParse(order.status)
        val payStatus = PaymentStatus.safeParse(order.paymentStatus)
        val isPickup = order.fulfillmentType == FulfillmentType.PICKUP.name
        val title = when {
            isNew -> "Заказ ${order.orderNumber} оформлен"
            status == OrderStatus.PREPARING -> "Заказ ${order.orderNumber} принят в обработку"
            status == OrderStatus.READY_FOR_PICKUP -> "Заказ ${order.orderNumber} готов к самовывозу!"
            status == OrderStatus.IN_TRANSIT -> "Заказ ${order.orderNumber} передан курьеру — в пути"
            status == OrderStatus.DELIVERED -> "Заказ ${order.orderNumber} доставлен!"
            status == OrderStatus.CANCELLED -> "Заказ ${order.orderNumber} отменён"
            else -> "Обновление по заказу ${order.orderNumber}: ${status.label}"
        }
        val subtitle = if (isPickup && order.pickupCode.isNotBlank()) {
            "Код самовывоза: ${order.pickupCode} · ${payStatus.label}"
        } else {
            "${status.label} · ${payStatus.label}"
        }
        val key = "${order.id.ifBlank { order.orderNumber }}_${order.status}_${order.paymentStatus}"
        return CustomerOrderNotification(
            id = key,
            orderNumber = order.orderNumber,
            title = title,
            subtitle = subtitle,
            status = status,
            pickupCode = order.pickupCode,
            timestampLabel = formatter.format(order.updatedAt?.toDate() ?: Date()),
            isUnread = unread
        )
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        private const val TAG = "StoreViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
