package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class FulfillmentType(val label: String) {
    DELIVERY("Доставка"),
    PICKUP("Самовывоз")
}

enum class PaymentMethod(val label: String, val hint: String) {
    IDRAM("Idram (֏)", "Онлайн-оплата через кошелёк и приложение Idram"),
    AMERIABANK("Ameriabank (карта)", "Онлайн-оплата картой ArCa / Visa / Mastercard"),
    SBP("QR-оплата (֏)", "Мгновенный перевод по QR в драмах"),
    CARD_ONLINE("Картой онлайн", "Оплата сохранённой или новой картой"),
    ON_RECEIPT("При получении", "Картой или наличными курьеру/в шоуруме");

    companion object {
        val checkoutOptions: List<PaymentMethod> = listOf(IDRAM, AMERIABANK, ON_RECEIPT)
        fun safeParse(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: ON_RECEIPT
    }
}

enum class PaymentStatus(val label: String) {
    PAID("Оплачено"),
    PENDING_ONLINE("Ожидает оплаты онлайн"),
    PENDING_ON_RECEIPT("Оплата при получении"),
    FAILED("Ошибка оплаты"),
    REFUNDED("Возврат");

    companion object {
        fun safeParse(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_ON_RECEIPT
    }
}

enum class OrderStatus(val label: String) {
    CONFIRMED("Подтверждён"),
    PREPARING("В обработке"),
    READY_FOR_PICKUP("Готов к самовывозу"),
    IN_TRANSIT("В пути"),
    DELIVERED("Доставлен"),
    CANCELLED("Отменён");

    companion object {
        fun safeParse(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

enum class SliderHeadingSize {
    HEADING,
    SUBHEADING,
    MEDIUM,
    SMALL;

    companion object {
        fun safeParse(raw: String): SliderHeadingSize =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HEADING
    }
}

enum class SliderCtaAction {
    NEXT_SLIDE,
    PRODUCT,
    CATEGORY,
    PICKUP_TODAY,
    CATALOG_DISCOUNTS,
    CATALOG_ALL,
    PROMO_CART,
    EXTERNAL_URL;

    companion object {
        fun safeParse(raw: String): SliderCtaAction =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEXT_SLIDE
    }
}

fun formatStructuredDeliveryAddress(
    country: String = "",
    region: String = "",
    city: String = "",
    village: String = "",
    street: String = "",
    houseNumber: String = "",
    houseDrop: String = "",
    building: String = "",
    floor: String = "",
    apartment: String = "",
    fallback: String = ""
): String {
    val cleanHouse = houseNumber.trim()
    val cleanDrop = houseDrop.trim()
    val housePart = when {
        cleanHouse.isNotEmpty() && cleanDrop.isNotEmpty() -> "д. $cleanHouse/$cleanDrop"
        cleanHouse.isNotEmpty() -> "д. $cleanHouse"
        cleanDrop.isNotEmpty() -> "/$cleanDrop"
        else -> ""
    }
    val parts = buildList {
        country.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
        region.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
        city.trim().takeIf { it.isNotEmpty() }?.let { add("г. $it") }
        village.trim().takeIf { it.isNotEmpty() }?.let { add("с. $it") }
        street.trim().takeIf { it.isNotEmpty() }?.let { add(it) }
        housePart.takeIf { it.isNotEmpty() }?.let { add(it) }
        building.trim().takeIf { it.isNotEmpty() }?.let { add("зд. $it") }
        floor.trim().takeIf { it.isNotEmpty() }?.let { add("эт. $it") }
        apartment.trim().takeIf { it.isNotEmpty() }?.let { add("кв. $it") }
    }
    return if (parts.isNotEmpty()) parts.joinToString(", ") else fallback.trim()
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val avatarDataUri: String = "",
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
    val defaultAddress: String = "",
    val preferredShowroomId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formattedDeliveryAddress(): String = formatStructuredDeliveryAddress(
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
        fallback = defaultAddress
    )
}

@Keep
@IgnoreExtraProperties
data class SavedAddressEntity(
    @DocumentId val id: String = "",
    val label: String = "",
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
    val entranceNote: String = "",
    val primaryFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formattedFull(): String = formatStructuredDeliveryAddress(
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
}

@Keep
@IgnoreExtraProperties
data class MaskedCardEntity(
    @DocumentId val id: String = "",
    val brand: String = "Мир",
    val last4: String = "",
    val expiry: String = "",
    val holderName: String = "",
    val primaryFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminProfileEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val avatarDataUri: String = "",
    val roleTitle: String = "Управляющий",
    val phone: String = "",
    val branchShowroomId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreAddressEntity(
    @DocumentId val id: String = "",
    val name: String = "",
    val country: String = "Армения",
    val region: String = "",
    val city: String = "",
    val street: String = "",
    val building: String = "",
    val floor: String = "",
    val unitNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formattedAddress(): String = listOfNotNull(
        country.trim().takeIf { it.isNotEmpty() },
        region.trim().takeIf { it.isNotEmpty() },
        city.trim().takeIf { it.isNotEmpty() },
        street.trim().takeIf { it.isNotEmpty() },
        building.trim().takeIf { it.isNotEmpty() }?.let { "зд. $it" },
        floor.trim().takeIf { it.isNotEmpty() }?.let { "эт. $it" },
        unitNumber.trim().takeIf { it.isNotEmpty() }?.let { "№ $it" }
    ).joinToString(", ")
}

@Keep
@IgnoreExtraProperties
data class ProductColorVariant(
    val id: String = "",
    val name: String = "",
    val colorHex: Long = 0L,
    val coverImageData: String = ""
)

@Keep
@IgnoreExtraProperties
data class FirestoreProductEntity(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val article: String = "",
    val category: String = "LOUNGE_HALL",
    val subCategory: String = "",
    val priceRub: Long = 0L,
    val oldPriceRub: Long = 0L,
    val widthCm: Long = 100L,
    val depthCm: Long = 80L,
    val heightCm: Long = 75L,
    val frameMaterial: String = "",
    val upholsteryMaterial: String = "",
    val badge: String = "",
    val imageKey: String = "sofa",
    val coverImageData: String = "",
    val mediaCount: Long = 0L,
    val stockCount: Long = 10L,
    val finishName: String = "",
    val finishHex: Long = 0xFFEAE4D8L,
    val colorVariants: List<ProductColorVariant> = emptyList(),
    val pickupToday: Boolean = true,
    val deliveryDays: String = "1–2 дня",
    val description: String = "",
    val published: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductMediaEntity(
    @DocumentId val id: String = "",
    val productId: String = "",
    val mediaType: String = "IMAGE",
    val thumbnailDataUri: String = "",
    val videoDataUri: String = "",
    val localUri: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val durationMs: Long = 0L,
    val sortOrder: Long = 0L,
    val chunkCount: Long = 0L,
    val variantColorName: String = "",
    val variantColorHex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HeroSliderEntity(
    @DocumentId val id: String = "",
    val mediaType: String = "IMAGE",
    val backgroundImageData: String = "",
    val backgroundVideoDataUri: String = "",
    val videoChunkCount: Long = 0L,
    val videoFileName: String = "",
    val videoMimeType: String = "",
    val headingText: String = "",
    val headingSize: String = SliderHeadingSize.HEADING.name,
    val headingColorHex: Long = 0xFFFFFFFFL,
    val descriptionText: String = "",
    val descriptionColorHex: Long = 0xFFF3EAD8L,
    val ctaLabel: String = "Далее",
    val ctaAction: String = SliderCtaAction.NEXT_SLIDE.name,
    val ctaProductId: String = "",
    val ctaProductTitle: String = "",
    val ctaCategory: String = "",
    val ctaPromoCode: String = "",
    val ctaExternalUrl: String = "",
    val discountBadge: String = "",
    val slideDurationSeconds: Long = 12L,
    val sortOrder: Long = 0L,
    val published: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItemEntity(
    @DocumentId val id: String = "",
    val productId: String = "",
    val title: String = "",
    val article: String = "",
    val category: String = "",
    val selectedFinish: String = "",
    val selectedFinishHex: Long = 0xFFEAE4D8L,
    val unitPriceRub: Long = 0L,
    val quantity: Long = 1L,
    val imageKey: String = "sofa",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteItemEntity(
    @DocumentId val id: String = "",
    val productId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val title: String = "",
    val article: String = "",
    val selectedFinish: String = "",
    val quantity: Long = 1L,
    val unitPriceRub: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class OrderEntity(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val userId: String = "",
    val fulfillmentType: String = FulfillmentType.DELIVERY.name,
    val status: String = OrderStatus.CONFIRMED.name,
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
    val pickupShowroomId: String = "",
    val pickupShowroomName: String = "",
    val pickupCode: String = "",
    val deliverySlot: String = "",
    val paymentMethod: String = PaymentMethod.ON_RECEIPT.name,
    val paymentStatus: String = PaymentStatus.PENDING_ON_RECEIPT.name,
    val cardLast4: String = "",
    val cardBrand: String = "",
    val promoCode: String = "",
    val subtotalRub: Long = 0L,
    val discountRub: Long = 0L,
    val deliveryFeeRub: Long = 0L,
    val totalRub: Long = 0L,
    val comment: String = "",
    val items: List<OrderLineItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreSettingsEntity(
    @DocumentId val id: String = "",
    val storeName: String = "Стиль Моды",
    val supportPhone: String = "+374 99 000-000",
    val supportEmail: String = "care@stilmody.am",
    val freeDeliveryThresholdRub: Long = 0L,
    val deliveryFeeRub: Long = 0L,
    val promoCodeLabel: String = "",
    val globalDiscountPercent: Long = 0L,
    val promoEnabled: Boolean = false,
    val whatsapp: String = "",
    val viber: String = "",
    val telegram: String = "",
    val facebook: String = "",
    val instagram: String = "",
    val pinterest: String = "",
    val youtube: String = "",
    val linkedin: String = "",
    val tiktok: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductReviewEntity(
    @DocumentId val id: String = "",
    val productId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val text: String = "",
    val photoDataUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoCodeEntity(
    @DocumentId val id: String = "",
    val code: String = "",
    val description: String = "",
    val discountPercent: Long = 0L,
    val minOrderRub: Long = 0L,
    val startsAtLabel: String = "",
    val endsAtLabel: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportChatEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val subject: String = "",
    val contextType: String = "GENERAL",
    val contextId: String = "",
    val contextTitle: String = "",
    val lastMessage: String = "",
    val unreadForAdmin: Boolean = false,
    val unreadForUser: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportMessageEntity(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "CUSTOMER",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
