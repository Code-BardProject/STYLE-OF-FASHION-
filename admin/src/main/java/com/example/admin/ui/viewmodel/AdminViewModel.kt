package com.example.admin.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.admin.data.model.AdminProfileEntity
import com.example.admin.data.model.FirestoreProductEntity
import com.example.admin.data.model.FulfillmentType
import com.example.admin.data.model.HeroSliderEntity
import com.example.admin.data.model.OrderEntity
import com.example.admin.data.model.OrderStatus
import com.example.admin.data.model.PaymentMethod
import com.example.admin.data.model.PaymentStatus
import com.example.admin.data.model.ProductColorVariant
import com.example.admin.data.model.SliderCtaAction
import com.example.admin.data.model.SliderHeadingSize
import com.example.admin.data.model.StoreAddressEntity
import com.example.admin.data.model.StoreSettingsEntity
import com.example.admin.data.repository.AdminRepository
import com.example.admin.media.AdminMediaDraft
import com.example.admin.media.toDraft
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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

data class AdminRevenueMetrics(
    val totalTransferredRub: Long = 0L,
    val paidOnlineRub: Long = 0L,
    val paidSbpRub: Long = 0L,
    val pendingOnReceiptRub: Long = 0L,
    val activeOrdersCount: Int = 0,
    val newOrdersCount: Int = 0,
    val totalOrdersCount: Int = 0
)

data class AdminOrderNotification(
    val id: String,
    val orderNumber: String,
    val recipientName: String,
    val fulfillmentLabel: String,
    val totalRub: Long,
    val paymentLabel: String,
    val timestampLabel: String,
    val isUnread: Boolean = true
)

class AdminViewModel(
    private val repository: AdminRepository,
    private val currentUserId: String,
    initialReadNotificationIds: Set<String> = emptySet(),
    private val onPersistReadNotificationIds: (Set<String>) -> Unit = {}
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val seenOrderIds = mutableSetOf<String>()
    private val readNotificationIds = initialReadNotificationIds.toMutableSet()
    private var hasInitializedOrdersBaseline = false

    private val _notifications = MutableStateFlow<List<AdminOrderNotification>>(emptyList())
    val notifications: StateFlow<List<AdminOrderNotification>> = _notifications.asStateFlow()

    private val _liveNewOrderAlert = MutableStateFlow<AdminOrderNotification?>(null)
    val liveNewOrderAlert: StateFlow<AdminOrderNotification?> = _liveNewOrderAlert.asStateFlow()

    private val _editingMedia = MutableStateFlow<List<AdminMediaDraft>>(emptyList())
    val editingMedia: StateFlow<List<AdminMediaDraft>> = _editingMedia.asStateFlow()

    private val _isLoadingMedia = MutableStateFlow(false)
    val isLoadingMedia: StateFlow<Boolean> = _isLoadingMedia.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val unreadNotificationsCount: StateFlow<Int> = _notifications
        .map { list -> list.count { it.isUnread } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0
        )

    val adminProfileState: StateFlow<UiState<AdminProfileEntity?>> = repository.observeAdminProfile(currentUserId)
        .map<AdminProfileEntity?, UiState<AdminProfileEntity?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing admin profile", rootError)
            emit(UiState.Error(rootError.message ?: "Нет прав администратора"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val productsState: StateFlow<UiState<List<FirestoreProductEntity>>> = repository.observeAllProducts()
        .map<List<FirestoreProductEntity>, UiState<List<FirestoreProductEntity>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Ошибка загрузки каталога"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val slidersState: StateFlow<UiState<List<HeroSliderEntity>>> = repository.observeAllSliders()
        .map<List<HeroSliderEntity>, UiState<List<HeroSliderEntity>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Ошибка загрузки слайдера"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val ordersState: StateFlow<UiState<List<OrderEntity>>> = repository.observeAllOrders()
        .map<List<OrderEntity>, UiState<List<OrderEntity>>> { orders ->
            detectIncomingOrders(orders)
            UiState.Success(orders)
        }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(UiState.Error(rootError.message ?: "Ошибка загрузки заказов"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val revenueMetrics: StateFlow<AdminRevenueMetrics> = ordersState
        .map { state ->
            val orders = (state as? UiState.Success)?.data ?: emptyList()
            val nonCancelled = orders.filter { it.status != OrderStatus.CANCELLED.name }
            val paidOrders = nonCancelled.filter { it.paymentStatus == PaymentStatus.PAID.name }
            val pendingOrders = nonCancelled.filter { it.paymentStatus == PaymentStatus.PENDING_ON_RECEIPT.name }
            val paidCard = paidOrders.filter {
                it.paymentMethod == PaymentMethod.CARD_ONLINE.name ||
                    it.paymentMethod == PaymentMethod.IDRAM.name ||
                    it.paymentMethod == PaymentMethod.AMERIABANK.name
            }.sumOf { it.totalRub }
            val paidSbp = paidOrders.filter { it.paymentMethod == PaymentMethod.SBP.name }.sumOf { it.totalRub }
            val activeCount = nonCancelled.count { it.status != OrderStatus.DELIVERED.name }
            val newCount = nonCancelled.count { it.status == OrderStatus.CONFIRMED.name }

            AdminRevenueMetrics(
                totalTransferredRub = paidOrders.sumOf { it.totalRub },
                paidOnlineRub = paidCard,
                paidSbpRub = paidSbp,
                pendingOnReceiptRub = pendingOrders.sumOf { it.totalRub },
                activeOrdersCount = activeCount,
                newOrdersCount = newCount,
                totalOrdersCount = orders.size
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AdminRevenueMetrics()
        )

    val storeSettingsState: StateFlow<StoreSettingsEntity> = repository.observeStoreSettings()
        .map { it ?: StoreSettingsEntity() }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            emit(StoreSettingsEntity())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StoreSettingsEntity()
        )

    val storeAddressesState: StateFlow<List<StoreAddressEntity>> = repository.observeStoreAddresses()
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

    fun refreshAll() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val startedAt = System.currentTimeMillis()
            repository.refreshAll(currentUserId)
            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed < 350L) {
                delay(350L - elapsed)
            }
            _isRefreshing.value = false
        }
    }

    fun registerOrUpdateAdmin(displayName: String, roleTitle: String, phone: String, branchShowroomId: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            repository.registerOrUpdateAdmin(displayName, roleTitle, phone, branchShowroomId)
                .onSuccess { _actionMessage.value = "Профиль администратора сохранён" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Недостаточно прав для регистрации администратора" }
            _isBusy.value = false
        }
    }

    fun updateAdminProfileDetails(
        firstName: String,
        lastName: String,
        email: String,
        avatarDataUri: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateAdminProfileDetails(firstName, lastName, email, avatarDataUri)
                .onSuccess { _actionMessage.value = "Профиль администратора обновлён" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Не удалось обновить профиль" }
            _isBusy.value = false
        }
    }

    fun saveStoreAddress(
        name: String,
        country: String,
        region: String,
        city: String,
        street: String,
        building: String,
        floor: String,
        unitNumber: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveStoreAddress(name, country, region, city, street, building, floor, unitNumber)
                .onSuccess { _actionMessage.value = "Адрес магазина «$name» сохранён" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Не удалось сохранить адрес магазина" }
            _isBusy.value = false
        }
    }

    fun deleteStoreAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteStoreAddress(addressId)
                .onSuccess { _actionMessage.value = "Адрес магазина удалён" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Не удалось удалить адрес" }
        }
    }

    fun grantAdminAccess(targetUid: String, name: String, email: String, roleTitle: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.grantAdminToUser(targetUid, name, email, roleTitle)
                .onSuccess { _actionMessage.value = "Доступ администратора выдан" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Ошибка выдачи прав" }
            _isBusy.value = false
        }
    }

    fun prepareMediaForProduct(productId: String?) {
        if (productId.isNullOrBlank()) {
            _editingMedia.value = emptyList()
            _isLoadingMedia.value = false
            return
        }
        viewModelScope.launch {
            _isLoadingMedia.value = true
            _editingMedia.value = repository.fetchProductMedia(productId).map { it.toDraft() }
            _isLoadingMedia.value = false
        }
    }

    suspend fun loadPlayableVideoUri(
        context: Context,
        productId: String?,
        draft: AdminMediaDraft
    ): Uri? = repository.loadPlayableVideoUri(context, productId, draft)

    fun reportActionMessage(message: String) {
        _actionMessage.value = message
    }

    fun saveProduct(
        existingId: String?, title: String, subtitle: String, article: String, category: String,
        subCategory: String = "",
        priceRub: Long, oldPriceRub: Long, widthCm: Long, depthCm: Long, heightCm: Long,
        frameMaterial: String, upholsteryMaterial: String, badge: String, imageKey: String,
        finishName: String, finishHex: Long, colorVariants: List<ProductColorVariant>,
        pickupToday: Boolean, deliveryDays: String,
        description: String, published: Boolean, mediaDrafts: List<AdminMediaDraft>,
        stockCount: Long = 10L
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveProduct(
                existingId = existingId,
                title = title,
                subtitle = subtitle,
                article = article,
                category = category,
                subCategory = subCategory,
                priceRub = priceRub,
                oldPriceRub = oldPriceRub,
                widthCm = widthCm,
                depthCm = depthCm,
                heightCm = heightCm,
                frameMaterial = frameMaterial,
                upholsteryMaterial = upholsteryMaterial,
                badge = badge,
                imageKey = imageKey,
                finishName = finishName,
                finishHex = finishHex,
                colorVariants = colorVariants,
                pickupToday = pickupToday,
                deliveryDays = deliveryDays,
                description = description,
                published = published,
                mediaDrafts = mediaDrafts,
                stockCount = stockCount
            ).onSuccess {
                _actionMessage.value = when {
                    !published -> "Товар «$title» сохранён как черновик"
                    existingId == null -> "Товар «$title» опубликован в каталоге!"
                    else -> "Товар «$title» обновлён и опубликован"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Не удалось сохранить товар"
            }
            _isBusy.value = false
        }
    }

    fun toggleProductPublished(product: FirestoreProductEntity) {
        viewModelScope.launch {
            repository.toggleProductPublished(product.id, !product.published)
                .onSuccess {
                    _actionMessage.value = if (!product.published) "Товар опубликован" else "Товар скрыт"
                }
                .onFailure {
                    _actionMessage.value = "Ошибка обновления статуса товара"
                }
        }
    }

    fun duplicateProduct(product: FirestoreProductEntity) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.duplicateProduct(product)
                .onSuccess { _actionMessage.value = "Создан черновик-копия «${product.title}»" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Ошибка дублирования товара" }
            _isBusy.value = false
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
                .onSuccess { _actionMessage.value = "Товар удалён из каталога" }
                .onFailure { _actionMessage.value = "Ошибка удаления товара" }
        }
    }

    suspend fun loadPlayableSliderVideoUri(
        context: Context,
        sliderId: String?,
        draft: AdminMediaDraft
    ): Uri? = repository.loadPlayableSliderVideoUri(context, sliderId, draft)

    fun saveSlider(
        existingId: String?,
        mediaDraft: AdminMediaDraft?,
        existingMediaType: String = "IMAGE",
        existingBgImageData: String = "",
        existingBgVideoDataUri: String = "",
        existingVideoChunkCount: Long = 0L,
        existingVideoFileName: String = "",
        existingVideoMimeType: String = "",
        headingText: String,
        headingSize: SliderHeadingSize,
        headingColorHex: Long,
        descriptionText: String,
        descriptionColorHex: Long,
        ctaLabel: String,
        ctaAction: SliderCtaAction,
        ctaProductId: String = "",
        ctaProductTitle: String = "",
        ctaCategory: String = "",
        ctaPromoCode: String = "",
        ctaExternalUrl: String = "",
        discountBadge: String,
        slideDurationSeconds: Long,
        sortOrder: Long,
        published: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveSlider(
                existingId = existingId,
                mediaDraft = mediaDraft,
                existingMediaType = existingMediaType,
                existingBgImageData = existingBgImageData,
                existingBgVideoDataUri = existingBgVideoDataUri,
                existingVideoChunkCount = existingVideoChunkCount,
                existingVideoFileName = existingVideoFileName,
                existingVideoMimeType = existingVideoMimeType,
                headingText = headingText,
                headingSize = headingSize,
                headingColorHex = headingColorHex,
                descriptionText = descriptionText,
                descriptionColorHex = descriptionColorHex,
                ctaLabel = ctaLabel,
                ctaAction = ctaAction,
                ctaProductId = ctaProductId,
                ctaProductTitle = ctaProductTitle,
                ctaCategory = ctaCategory,
                ctaPromoCode = ctaPromoCode,
                ctaExternalUrl = ctaExternalUrl,
                discountBadge = discountBadge,
                slideDurationSeconds = slideDurationSeconds,
                sortOrder = sortOrder,
                published = published
            ).onSuccess {
                _actionMessage.value = if (existingId == null) {
                    "Слайд добавлен и опубликован для покупателей"
                } else {
                    "Слайд обновлён"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Не удалось сохранить слайд"
            }
            _isBusy.value = false
        }
    }

    fun moveSlider(slider: HeroSliderEntity, delta: Int) {
        val current = (slidersState.value as? UiState.Success)?.data ?: return
        val index = current.indexOfFirst { it.id == slider.id }
        val targetIndex = index + delta
        if (index < 0 || targetIndex !in current.indices) return
        val mutable = current.toMutableList()
        val moved = mutable.removeAt(index)
        mutable.add(targetIndex, moved)
        val updates = mutable.mapIndexed { idx, item -> item.id to idx.toLong() }
        viewModelScope.launch {
            repository.swapSliderOrder(updates)
                .onFailure { _actionMessage.value = "Не удалось изменить порядок слайдов" }
        }
    }

    fun duplicateSlider(slider: HeroSliderEntity) {
        val current = (slidersState.value as? UiState.Success)?.data ?: emptyList()
        val nextSort = (current.maxOfOrNull { it.sortOrder } ?: -1L) + 1L
        viewModelScope.launch {
            _isBusy.value = true
            repository.duplicateSlider(slider, nextSort)
                .onSuccess { _actionMessage.value = "Создана копия слайда «${slider.headingText}»" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Ошибка дублирования слайда" }
            _isBusy.value = false
        }
    }

    fun toggleSliderPublished(slider: HeroSliderEntity) {
        viewModelScope.launch {
            repository.toggleSliderPublished(slider.id, !slider.published)
                .onSuccess {
                    _actionMessage.value = if (!slider.published) "Слайд опубликован" else "Слайд скрыт"
                }
                .onFailure {
                    _actionMessage.value = "Ошибка обновления статуса слайда"
                }
        }
    }

    fun deleteSlider(sliderId: String) {
        viewModelScope.launch {
            repository.deleteSlider(sliderId)
                .onSuccess { _actionMessage.value = "Слайд удалён" }
                .onFailure { _actionMessage.value = "Ошибка удаления слайда" }
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteOrder(orderId)
                .onSuccess { _actionMessage.value = "Заказ удалён" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Не удалось удалить заказ" }
            _isBusy.value = false
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus, newPaymentStatus: PaymentStatus? = null) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, newStatus, newPaymentStatus)
                .onSuccess { outcome ->
                    _actionMessage.value = when {
                        outcome.fcmSentCount > 0 ->
                            "Статус заказа: ${newStatus.label} · Push отправлен (${outcome.fcmSentCount})"
                        outcome.pushQueued ->
                            "Статус заказа: ${newStatus.label} · Push поставлен в очередь FCM"
                        else ->
                            "Статус заказа: ${newStatus.label}"
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Ошибка обновления статуса" }
        }
    }

    fun saveStoreSettings(
        storeName: String,
        supportPhone: String,
        supportEmail: String,
        freeDeliveryThresholdRub: Long = 0L,
        deliveryFeeRub: Long = 0L,
        promoCodeLabel: String,
        globalDiscountPercent: Long = 0L,
        promoEnabled: Boolean = false,
        whatsapp: String = "",
        viber: String = "",
        telegram: String = "",
        facebook: String = "",
        instagram: String = "",
        pinterest: String = "",
        youtube: String = "",
        linkedin: String = "",
        tiktok: String = ""
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateStoreSettings(
                storeName = storeName,
                supportPhone = supportPhone,
                supportEmail = supportEmail,
                freeDeliveryThresholdRub = freeDeliveryThresholdRub,
                deliveryFeeRub = deliveryFeeRub,
                promoCodeLabel = promoCodeLabel,
                globalDiscountPercent = globalDiscountPercent,
                promoEnabled = promoEnabled,
                whatsapp = whatsapp,
                viber = viber,
                telegram = telegram,
                facebook = facebook,
                instagram = instagram,
                pinterest = pinterest,
                youtube = youtube,
                linkedin = linkedin,
                tiktok = tiktok
            ).onSuccess {
                _actionMessage.value = "Настройки магазина «$storeName» сохранены"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Ошибка сохранения настроек"
            }
            _isBusy.value = false
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun dismissLiveAlert() {
        val currentId = _liveNewOrderAlert.value?.id
        if (!currentId.isNullOrBlank()) {
            markNotificationRead(currentId)
        }
        _liveNewOrderAlert.value = null
    }

    fun markAllNotificationsRead() {
        var changed = false
        _notifications.value.forEach { notif ->
            if (readNotificationIds.add(notif.id)) changed = true
        }
        if (changed) {
            onPersistReadNotificationIds(readNotificationIds.toSet())
        }
        _notifications.update { list -> list.map { it.copy(isUnread = false) } }
        _liveNewOrderAlert.value = null
    }

    fun markNotificationRead(notificationId: String) {
        if (notificationId.isNotBlank() && readNotificationIds.add(notificationId)) {
            onPersistReadNotificationIds(readNotificationIds.toSet())
        }
        _notifications.update { list ->
            list.map { if (it.id == notificationId) it.copy(isUnread = false) else it }
        }
        if (_liveNewOrderAlert.value?.id == notificationId) {
            _liveNewOrderAlert.value = null
        }
    }

    private fun detectIncomingOrders(orders: List<OrderEntity>) {
        val formatter = SimpleDateFormat("HH:mm", Locale.forLanguageTag("ru-RU"))
        if (!hasInitializedOrdersBaseline) {
            orders.forEach { ord ->
                val key = ord.id.ifBlank { ord.orderNumber }
                seenOrderIds.add(key)
            }
            val initialConfirmed = orders
                .filter { it.status == OrderStatus.CONFIRMED.name }
                .take(8)
                .map { ord ->
                    val key = ord.id.ifBlank { ord.orderNumber }
                    toNotification(ord, formatter, unread = !readNotificationIds.contains(key))
                }
            if (initialConfirmed.isNotEmpty()) {
                _notifications.value = initialConfirmed
            }
            hasInitializedOrdersBaseline = true
            return
        }

        val incoming = orders.filter { ord ->
            val key = ord.id.ifBlank { ord.orderNumber }
            key.isNotBlank() && !seenOrderIds.contains(key)
        }
        if (incoming.isNotEmpty()) {
            val newNotifs = incoming.map { ord ->
                val key = ord.id.ifBlank { ord.orderNumber }
                seenOrderIds.add(key)
                toNotification(ord, formatter, unread = !readNotificationIds.contains(key))
            }
            _notifications.update { current -> (newNotifs + current).distinctBy { it.id }.take(25) }
            newNotifs.firstOrNull { it.isUnread }?.let { _liveNewOrderAlert.value = it }
        }
    }

    private fun toNotification(
        order: OrderEntity,
        formatter: SimpleDateFormat,
        unread: Boolean
    ): AdminOrderNotification {
        val key = order.id.ifBlank { order.orderNumber }
        val fulfillmentLabel = if (order.fulfillmentType == FulfillmentType.PICKUP.name) {
            "Самовывоз · ${order.pickupShowroomName.ifBlank { "Шоурум" }}"
        } else {
            "Доставка · ${order.deliveryAddress.ifBlank { "По адресу" }}"
        }
        val payLabel = PaymentMethod.entries.firstOrNull { it.name == order.paymentMethod }?.label ?: order.paymentMethod
        val timeText = formatter.format(order.createdAt?.toDate() ?: Date())
        return AdminOrderNotification(
            id = key,
            orderNumber = order.orderNumber,
            recipientName = order.recipientName.ifBlank { "Покупатель" },
            fulfillmentLabel = fulfillmentLabel,
            totalRub = order.totalRub,
            paymentLabel = payLabel,
            timestampLabel = timeText,
            isUnread = unread
        )
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        private const val TAG = "AdminViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
