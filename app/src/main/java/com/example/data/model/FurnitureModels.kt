package com.example.data.model

enum class FurnitureCategory(
    val id: String,
    val label: String,
    val subCategories: List<String> = emptyList()
) {
    ALL("all", "Все"),
    HALLWAY(
        "HALLWAY",
        "Коридор / Прихожая",
        listOf("Обувница", "Вешалка настенная", "Тумбочка", "Гардероб", "Мебель с зеркалом")
    ),
    BATHROOM(
        "BATHROOM",
        "Ванная",
        listOf("Тумбочка", "Гардероб", "Мебель с зеркалом", "Полка настенная")
    ),
    KITCHEN(
        "KITCHEN",
        "Кухня",
        listOf("Настенная и подвесная мебель")
    ),
    BEDROOM(
        "BEDROOM",
        "Спальня",
        listOf("Комод", "Кровать", "Пуф", "Стол", "Стул", "Кресло-качалка", "Кресло-кровать", "Тумбочка", "Гардероб")
    ),
    LIVING_ROOM(
        "LIVING_ROOM",
        "Гостиная",
        listOf("Комод", "Кровать", "Пуф", "Стол", "Стул", "Кресло-качалка", "Кресло-кровать", "Тумбочка", "Гардероб")
    ),
    KIDS_ROOM(
        "KIDS_ROOM",
        "Детская",
        listOf("Кресло", "Кресло-качалка", "Кресло-кровать", "Кресло-мешок", "Кровать", "Пуф", "Стол", "Стул", "Тумбочка", "Гардероб")
    ),
    MIRRORS("MIRRORS", "Зеркала"),
    LOUNGE_HALL(
        "LOUNGE_HALL",
        "Зал",
        listOf("Тумба TV", "Настенный шкаф", "Книжная полка", "Диван", "Кресло", "Стол журнальный", "Раскладной двуспальный диван")
    ),
    LIGHTING("LIGHTING", "Освещение - Свет"),
    STORAGE("STORAGE", "Хранение вещей"),
    BAR("BAR", "Бар");

    companion object {
        fun safeParse(raw: String): FurnitureCategory {
            val upper = raw.trim().uppercase()
            return when (upper) {
                "SOFAS" -> LOUNGE_HALL
                "CHAIRS", "TABLES" -> LIVING_ROOM
                "BEDS" -> BEDROOM
                else -> entries.firstOrNull {
                    it.name.equals(raw, ignoreCase = true) || it.id.equals(raw, ignoreCase = true)
                } ?: LOUNGE_HALL
            }
        }
    }
}

enum class SortOption(val label: String) {
    POPULAR("Популярные"),
    PRICE_ASC("Сначала дешевле"),
    PRICE_DESC("Сначала дороже"),
    RATING("Высокий рейтинг")
}

data class FurnitureFinish(
    val id: String,
    val name: String,
    val colorHex: Long,
    val coverImageData: String = ""
)

data class FurnitureProduct(
    val id: String,
    val title: String,
    val subtitle: String,
    val article: String = "",
    val category: FurnitureCategory,
    val subCategory: String = "",
    val priceRub: Long,
    val oldPriceRub: Long? = null,
    val rating: Double = 4.9,
    val reviewsCount: Int = 18,
    val widthCm: Int,
    val depthCm: Int,
    val heightCm: Int,
    val frameMaterial: String,
    val upholsteryMaterial: String,
    val badge: String? = null,
    val imageKey: String,
    val coverImageData: String = "",
    val mediaCount: Int = 0,
    val stockCount: Int = 10,
    val readyForPickupToday: Boolean,
    val deliveryDays: String,
    val description: String,
    val finishes: List<FurnitureFinish>,
    val isFromAdminCatalog: Boolean = false
)

fun FirestoreProductEntity.toFurnitureProduct(): FurnitureProduct {
    val parsedCategory = FurnitureCategory.safeParse(category)
    val seenIds = mutableSetOf<String>()
    val fallbackHex = finishHex.takeIf { it != 0L } ?: 0xFFEAE4D8L
    val mappedVariants = colorVariants
        .filter { it.name.isNotBlank() }
        .distinctBy { it.name.trim().lowercase() }
        .mapIndexed { idx, variant ->
            val rawId = variant.id.trim().ifBlank { "color_$idx" }
            val uniqueId = if (seenIds.add(rawId)) rawId else "${rawId}_$idx"
            FurnitureFinish(
                id = uniqueId,
                name = variant.name.trim(),
                colorHex = variant.colorHex.takeIf { it != 0L } ?: fallbackHex,
                coverImageData = variant.coverImageData
            )
        }
    val resolvedFinishes = if (mappedVariants.isNotEmpty()) {
        mappedVariants
    } else {
        listOf(
            FurnitureFinish(
                id = "primary",
                name = finishName.ifBlank { "Фирменная отделка" },
                colorHex = fallbackHex,
                coverImageData = coverImageData
            )
        )
    }
    return FurnitureProduct(
        id = id,
        title = title,
        subtitle = subtitle,
        article = article,
        category = parsedCategory,
        subCategory = subCategory.trim(),
        priceRub = priceRub,
        oldPriceRub = oldPriceRub.takeIf { it > priceRub },
        rating = 4.95,
        reviewsCount = 12,
        widthCm = widthCm.toInt().coerceAtLeast(10),
        depthCm = depthCm.toInt().coerceAtLeast(10),
        heightCm = heightCm.toInt().coerceAtLeast(10),
        frameMaterial = frameMaterial,
        upholsteryMaterial = upholsteryMaterial,
        badge = badge.ifBlank { "Новинка" },
        imageKey = imageKey,
        coverImageData = coverImageData.ifBlank { resolvedFinishes.firstOrNull()?.coverImageData.orEmpty() },
        mediaCount = mediaCount.toInt().coerceAtLeast(0),
        stockCount = stockCount.toInt().coerceAtLeast(0),
        readyForPickupToday = pickupToday,
        deliveryDays = deliveryDays,
        description = description,
        finishes = resolvedFinishes,
        isFromAdminCatalog = true
    )
}


fun formatRub(amount: Long): String {
    val digits = amount.toString()
    val grouped = digits.reversed().chunked(3).joinToString(" ").reversed()
    return "$grouped ֏"
}

fun formatAmd(amount: Long): String = formatRub(amount)
