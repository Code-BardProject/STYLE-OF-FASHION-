package com.example.admin.data.model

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

data class FurnitureFinish(
    val id: String,
    val name: String,
    val colorHex: Long
)

data class FurnitureProduct(
    val id: String,
    val article: String,
    val title: String,
    val subtitle: String,
    val category: FurnitureCategory,
    val subCategory: String = "",
    val priceRub: Long,
    val oldPriceRub: Long? = null,
    val widthCm: Int,
    val depthCm: Int,
    val heightCm: Int,
    val frameMaterial: String,
    val upholsteryMaterial: String,
    val badge: String? = null,
    val imageKey: String,
    val readyForPickupToday: Boolean,
    val deliveryDays: String,
    val description: String,
    val finishes: List<FurnitureFinish>
)

fun formatRub(amount: Long): String {
    val digits = amount.toString()
    val grouped = digits.reversed().chunked(3).joinToString(" ").reversed()
    return "$grouped ֏"
}
