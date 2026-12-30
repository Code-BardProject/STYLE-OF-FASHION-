package com.example.i18n

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.FulfillmentType
import com.example.data.model.FurnitureCategory
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.SortOption

enum class AppLanguage(val code: String, val nativeName: String) {
    RU("ru", "Русский"),
    HY("hy", "Հայերեն"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RU
    }
}

object AppLanguagePrefs {
    private const val PREFS = "stilmody_customer_lang_prefs"
    private const val KEY_LANG = "selected_lang_code"

    fun getLanguage(context: Context): AppLanguage {
        val code = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANG, AppLanguage.RU.code)
        return AppLanguage.fromCode(code)
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, language.code)
            .apply()
    }
}

data class AuthEmailStrings(
    val orEmail: String = "или по Email и паролю",
    val namePlaceholder: String = "Например, Армен Саркисян",
    val passwordPlaceholder: String = "Минимум 6 символов",
    val resetBtn: String = "Отправить ссылку для сброса",
    val haveAccount: String = "Уже есть аккаунт? Войти",
    val noAccount: String = "Нет аккаунта? Регистрация",
    val pleaseWait: String = "Подождите...",
    val resetSent: String = "Если аккаунт существует, ссылка для сброса пароля отправлена на почту.",
    val errorInvalidEmail: String = "Введите корректный адрес электронной почты",
    val errorShortPassword: String = "Пароль должен содержать минимум 6 символов",
    val errorEmptyName: String = "Введите ваше имя",
    val showPasswordDesc: String = "Показать пароль",
    val hidePasswordDesc: String = "Скрыть пароль"
)

data class AppStrings(
    val language: AppLanguage,
    // Brand & Navigation
    val brandTagline: String = "ДИЗАЙНЕРСКАЯ МЕБЕЛЬ",
    val navCatalog: String = "Главная",
    val navMenu: String = "Меню",
    val navCart: String = "Корзина",
    val navOrders: String = "Заказы",
    val navAccount: String = "Кабинет",
    // Auth
    val authBadge: String = "МЕБЕЛЬНОЕ АТЕЛЬЕ «СТИЛЬ МОДЫ»",
    val authHeadline: String = "Интерьер, к которому приятно прикасаться",
    val authSubline: String = "Входите по Google-аккаунту или по email и паролю. Все товары, заказы и корзина синхронизируются с Firebase.",
    val authTabGoogle: String = "Google вход",
    val authTabEmail: String = "Email и пароль",
    val authSignInTitle: String = "Вход по email",
    val authSignUpTitle: String = "Регистрация",
    val authSignInBtn: String = "Войти",
    val authSignUpBtn: String = "Создать аккаунт",
    val authGoogleBtn: String = "Продолжить с Google",
    val authEmailLabel: String = "Электронная почта",
    val authPasswordLabel: String = "Пароль",
    val authNameLabel: String = "Ваше имя",
    val authForgotPass: String = "Забыли пароль?",
    val authSecurityFooter: String = "",
    val emailAuth: AuthEmailStrings = AuthEmailStrings(),
    val authHeroDesc: String = "Шоурум дизайнерской мебели Стиль Моды",
    val authBrandName: String = "СТИЛЬ МОДЫ",
    val authBrandAdmin: String = "СТИЛЬ МОДЫ · АДМИН",
    val authCheckingAccount: String = "Проверяем аккаунт...",
    val authSigningIn: String = "Выполняем вход...",
    val authCustomerBenefit1Title: String = "Доставка и самовывоз",
    val authCustomerBenefit1Sub: String = "По Еревану и регионам Армении. Доставка за пределами города Еревана — 400 драм/км, по регионам Армении — 600 драм/км.",
    val authCustomerBenefit2Title: String = "Безопасные карты и QR (֏)",
    val authCustomerBenefit2Sub: String = "Быстрая оплата с историей чеков в личном кабинете",
    val authCustomerBenefit3Title: String = "Персональный кабинет «Стиль Моды»",
    val authCustomerBenefit3Sub: String = "Избранные модели, адреса доставки и история заказов",
    val authAdminBenefit1Title: String = "Мгновенная публикация товаров",
    val authAdminBenefit1Sub: String = "Новые позиции сразу появляются в приложении покупателя",
    val authAdminBenefit2Title: String = "Учёт переведённых сумм и статусов",
    val authAdminBenefit2Sub: String = "Все заказы, QR-оплаты в драмах (֏) и коды самовывоза",
    val authAdminBenefit3Title: String = "Настройки магазина и команды",
    val authAdminBenefit3Sub: String = "Тарифы доставки, промокоды и выдача прав менеджерам",
    // Catalog
    val catalogHeroTag: String = "НОВАЯ КОЛЛЕКЦИЯ «СТИЛЬ МОДЫ»",
    val catalogHeroTitle: String = "Скульптурный уют\nдля дома",
    val catalogHeroSubtitle: String = "Бельгийское букле, массив дуба и доставка курьером или самовывоз.",
    val searchPlaceholder: String = "Найти диван, кресло, артикул...",
    val pickupTodayChip: String = "Самовывоз сегодня",
    val discountedChip: String = "Скидки",
    val emptyCatalogTitle: String = "Каталог обновляется",
    val emptyCatalogSubtitle: String = "Опубликованные товары из магазина «Стиль Моды» появятся здесь сразу после добавления.",
    val refreshCatalogBtn: String = "Обновить каталог",
    val nothingFound: String = "Ничего не найдено",
    val resetFilters: String = "Сбросить фильтры",
    val articlePrefix: String = "Арт.",
    val pickupTodayBadge: String = "Самовывоз",
    val moreDetails: String = "Подробнее",
    val addBtn: String = "В корзину",
    // Product Detail
    val productDetailBackDesc: String = "Назад в каталог",
    val addToFavoritesDesc: String = "В избранное",
    val photoGalleryTitle: String = "Фото и видео (%d)",
    val openVideoLabel: String = "Видеообзор",
    val chooseFinishLabel: String = "Выберите цвет / отделку:",
    val specificationsTitle: String = "Характеристики",
    val dimensionsLabel: String = "Габариты (Ш×Г×В)",
    val frameLabel: String = "Каркас",
    val upholsteryLabel: String = "Обивка",
    val deliveryLabel: String = "Доставка",
    val warrantyLabel: String = "Гарантия",
    val warrantyValue: String = "3 года от ателье",
    val addedToCartCta: String = "В корзине · Открыть",
    val addToCartCta: String = "Добавить в корзину",
    // Cart
    val cartHeader: String = "КОРЗИНА",
    val cartTitle: String = "Ваш заказ (%d)",
    val freeDeliveryUnlocked: String = "Бесплатная доставка курьером открыта! Самовывоз тоже 0 ֏.",
    val freeDeliveryRemaining: String = "Ещё %s до бесплатной доставки (самовывоз всегда 0 ֏)",
    val promoTitle: String = "Промокод на скидку",
    val promoPlaceholder: String = "Введите промокод магазина",
    val promoApplyBtn: String = "Применить",
    val promoQuickChip: String = "Активный промокод магазина",
    val summaryItemsCount: String = "Мебель (%d шт.)",
    val summaryPromoDiscount: String = "Скидка по промокоду",
    val summaryPickupFree: String = "Самовывоз из шоурума",
    val freeLabel: String = "Бесплатно",
    val summaryTotalToPay: String = "Итого к оплате",
    val proceedToCheckoutBtn: String = "Выбрать доставку или самовывоз",
    val emptyCartTitle: String = "Корзина пока пуста",
    val emptyCartDesc: String = "Выберите мебель из коллекции «Стиль Моды», подберите цвет и оформите доставку или самовывоз.",
    val openCatalogBtn: String = "Открыть каталог",
    val deleteFromCartTitle: String = "Удалить из корзины?",
    val deleteFromCartBody: String = "«%s» (%s) будет удалён из вашего заказа.",
    val deleteBtn: String = "Удалить",
    val cancelBtn: String = "Отмена",
    // Checkout
    val checkoutHeader: String = "ОФОРМЛЕНИЕ ЗАКАЗА",
    val checkoutTitle: String = "Доставка и самовывоз",
    val recipientSectionTitle: String = "Получатель",
    val recipientNameLabel: String = "Имя и фамилия",
    val recipientPhoneLabel: String = "Телефон для связи",
    val recipientEmailLabel: String = "Электронная почта",
    val deliveryTimeTitle: String = "Удобный интервал доставки",
    val pickupTimeTitle: String = "Время самовывоза",
    val paymentMethodTitle: String = "Способ оплаты",
    val savedCardLabel: String = "Привязанная карта для списания",
    val noSavedCardsHint: String = "Привязанные карты не найдены — добавьте карту в разделе «Аккаунт» или оплатите по QR в драмах (֏).",
    val deliveryAddressCardTitle: String = "Адрес курьерской доставки",
    val fullAddressPreviewLabel: String = "Сформированный адрес",
    val commentLabel: String = "Комментарий (подъезд, лифт, сборка)",
    val confirmOrderBtn: String = "Подтвердить заказ · %s",
    val submittingOrderBtn: String = "Оформляем заказ...",
    val orderSuccessTitle: String = "Заказ %s оформлен!",
    val orderSuccessPickup: String = "Мебель зарезервирована на складе шоурума:\n%s",
    val orderSuccessDelivery: String = "Доставка по адресу: %s\nИнтервал: %s",
    val pickupCodeTitle: String = "КОД ДЛЯ САМОВЫВОЗА",
    val goToOrdersBtn: String = "Перейти к заказам",
    // Orders
    val ordersHeader: String = "ИСТОРИЯ И ОТСЛЕЖИВАНИЕ",
    val ordersTitle: String = "Мои заказы",
    val filterAllOrders: String = "Все заказы",
    val filterActiveOrders: String = "Активные",
    val filterCompletedOrders: String = "Выполненные",
    val noOrdersInFilter: String = "Заказов в этой категории пока нет.",
    val emptyOrdersTitle: String = "У вас пока нет заказов",
    val emptyOrdersDesc: String = "Оформите первый заказ с доставкой на дом или быстрым самовывозом.",
    val goToShoppingBtn: String = "Перейти к покупкам",
    val orderPrefix: String = "Заказ",
    val holdForReceiptHint: String = "удержание для квитанции",
    val cancelOrderDialogTitle: String = "Отменить заказ?",
    val cancelOrderDialogBody: String = "Резерв на складе будет снят. Это действие нельзя отменить.",
    val cancelOrderBtn: String = "Отменить заказ",
    val backBtn: String = "Назад",
    val repeatOrderBtn: String = "Повторить",
    val trackingTitle: String = "Отслеживание выполнения",
    val updatedPrefix: String = "Обновлён",
    val receiptTitle: String = "Квитанция %s",
    val copyOrderNumber: String = "Скопировать номер заказа",
    val copiedOrderNumber: String = "Номер %s скопирован",
    val closeBtn: String = "Закрыть",
    // Account
    val accountHeader: String = "ЛИЧНЫЙ КАБИНЕТ",
    val accountTitle: String = "Аккаунт «Стиль Моды»",
    val changeAvatarBtn: String = "Изменить фото",
    val clearAvatarBtn: String = "Удалить фото",
    val avatarGalleryBadge: String = "Аватар",
    val statOrders: String = "Заказов",
    val statFavorites: String = "Избранное",
    val statCards: String = "Карты",
    val profileCardTitle: String = "Профиль и адрес доставки",
    val profileSavedAddressPrefix: String = "Адрес доставки:",
    val fieldCountry: String = "Страна",
    val fieldRegion: String = "Область",
    val fieldCity: String = "Город",
    val fieldVillage: String = "Село",
    val fieldStreet: String = "Улица",
    val fieldHouse: String = "Дом",
    val fieldDrop: String = "Дробь (/)",
    val fieldBuilding: String = "Здание",
    val fieldFloor: String = "Этаж",
    val fieldApartment: String = "Квартира",
    val saveProfileBtn: String = "Сохранить профиль и адрес доставки",
    val savingBtn: String = "Сохраняем...",
    val languageSectionTitle: String = "Язык приложения",
    val languageSectionDesc: String = "Выберите язык интерфейса",
    val addressesTitle: String = "Адреса доставки",
    val addBtnShort: String = "Добавить",
    val noSavedAddresses: String = "Сохранённых адресов пока нет",
    val cardsTitle: String = "Способы оплаты",
    val noSavedCards: String = "Привязанных карт пока нет",
    val favoritesTitle: String = "Избранная мебель (%d)",
    val noFavoritesHint: String = "Нажмите на сердечко в каталоге, чтобы сохранить понравившуюся мебель.",
    val soundSectionTitle: String = "Звуковые уведомления и вибрация",
    val soundStatusActive: String = "FCM подключён · звук и вибрация активны",
    val soundStatusSync: String = "Разрешение получено · синхронизация FCM...",
    val soundStatusPermissionNeeded: String = "Требуется разрешение на системные уведомления",
    val soundSelectedLabel: String = "Выбранный звук: %s",
    val soundVibrationOn: String = "Вибрация включена",
    val soundVibrationOff: String = "Вибрация выключена",
    val enablePushBtn: String = "Включить push-уведомления",
    val chooseSoundBtn: String = "Выбрать звук и вибрацию",
    val soundDialogTitle: String = "Звуковые уведомления и вибрация",
    val soundDialogSubtitle: String = "Выберите мелодию уведомления и настройте вибрацию:",
    val soundDialogEmpty: String = "Доступных мелодий уведомлений пока нет.",
    val vibrationToggleLabel: String = "Вибрация при сообщениях и смене статуса",
    val doneBtn: String = "Готово",
    val darkThemeTitle: String = "Тёмный режим шоурума",
    val darkThemeSubtitle: String = "Вечернее освещение интерфейса",
    val signOutBtn: String = "Выйти из аккаунта",
    // Card binding dialog
    val cardDialogTitle: String = "Привязать банковскую карту",
    val cardDialogSecurityNote: String = "Для вашей безопасности сохраняются только тип карты (Мир / Visa / Mastercard), срок действия и последние 4 цифры.",
    val cardOwnerFullNameLabel: String = "Имя и фамилия владельца карты",
    val cardNumberLabel: String = "Номер карты (16 цифр)",
    val cardExpiryLabel: String = "Срок ММ/ГГ",
    val cardCvcLabel: String = "CVC / CVV (3–4 цифры)",
    val cardPrimaryLabel: String = "Основная карта для оплаты",
    val cardBindBtn: String = "Привязать",
    val bindCardActionBtn: String = "Привязать карту",
    val cardErrorOwner: String = "Укажите имя и фамилию владельца карты",
    val cardErrorNumber: String = "Введите ровно 16 цифр номера карты",
    val cardErrorLuhn: String = "Проверьте номер карты (некорректная контрольная сумма)",
    val cardErrorExpiry: String = "Укажите корректный срок (месяц 01–12, формат ММ/ГГ)",
    val cardErrorExpired: String = "Срок действия карты истёк",
    val cardErrorCvc: String = "Введите 3 или 4 цифры CVC/CVV",
    // Subcategories & Dynamic Pickup & Global Promo
    val subCategoryFieldLabel: String = "Тип",
    val subCategoryAllLabel: String = "Все типы",
    val selectPickupStoreTitle: String = "Выберите магазин «Стиль Моды» для самовывоза",
    val noPickupAddressesHint: String = "Адреса самовывоза пока не добавлены — доступна доставка курьером.",
    val globalPromoBannerTemplate: String = "Скидка −%d%% на весь каталог",
    // Live notifications
    val notificationsDialogTitle: String = "Уведомления о заказах",
    val notificationsDialogEmpty: String = "Здесь будут мгновенно появляться новые заказы и обновления статусов.",
    val markAllReadBtn: String = "Прочитать все",
    val okBtn: String = "Понятно",
    // Video player & Extra localization
    val watchVideoCta: String = "Смотреть видео",
    val videoLoading: String = "Загружаем видео...",
    val videoPlayDesc: String = "Воспроизвести",
    val videoPauseDesc: String = "Пауза",
    val videoReplayDesc: String = "Сначала",
    val videoMuteDesc: String = "Выключить звук",
    val videoUnmuteDesc: String = "Включить звук",
    val videoUnavailableError: String = "Не удалось загрузить или воспроизвести видео.",
    val videoRetryBtn: String = "Повторить",
    val unitCm: String = "см",
    val pickupCodeShort: String = "Код",
    val clearSearchDesc: String = "Очистить поиск",
    val decreaseQtyDesc: String = "Уменьшить количество",
    val increaseQtyDesc: String = "Увеличить количество",
    val notificationsBellDesc: String = "Уведомления о заказах",
    val hideNotificationDesc: String = "Скрыть уведомление",
    val addFavDesc: String = "Добавить в избранное",
    val removeFavDesc: String = "Убрать из избранного",
    val sliderDefaultCta: String = "Далее",
    val currencyBadgeAmd: String = "Валюта расчётов: Армянский драм (֏ / AMD)",
    // Menu / Rooms
    val menuHeader: String = "ПРОСТРАНСТВА И КОМНАТЫ",
    val menuTitle: String = "Меню комнат",
    val menuSubtitle: String = "Выберите комнату или категорию интерьера, чтобы сразу перейти к моделям.",
    val menuSearchHint: String = "Поиск комнаты или типа мебели...",
    val menuModelsCount: String = "%d мод.",
    val menuCollectionBadge: String = "Коллекция",
    val menuAllInRoomBtn: String = "Открыть весь раздел",
    val menuSelectTypeTitle: String = "Типы мебели в разделе",
    val menuExploreArrowDesc: String = "Перейти в раздел"
) {
    val authOrEmail: String get() = emailAuth.orEmail
    val authNamePlaceholder: String get() = emailAuth.namePlaceholder
    val authPasswordPlaceholder: String get() = emailAuth.passwordPlaceholder
    val authResetBtn: String get() = emailAuth.resetBtn
    val authHaveAccount: String get() = emailAuth.haveAccount
    val authNoAccount: String get() = emailAuth.noAccount
    val authPleaseWait: String get() = emailAuth.pleaseWait
    val authResetSent: String get() = emailAuth.resetSent
    val authErrorInvalidEmail: String get() = emailAuth.errorInvalidEmail
    val authErrorShortPassword: String get() = emailAuth.errorShortPassword
    val authErrorEmptyName: String get() = emailAuth.errorEmptyName
    val authShowPasswordDesc: String get() = emailAuth.showPasswordDesc
    val authHidePasswordDesc: String get() = emailAuth.hidePasswordDesc

    fun categoryLabel(category: FurnitureCategory): String = when (language) {
        AppLanguage.RU -> category.label
        AppLanguage.HY -> when (category) {
            FurnitureCategory.ALL -> "Բոլորը"
            FurnitureCategory.HALLWAY -> "Միջանցք / Նախասրահ"
            FurnitureCategory.BATHROOM -> "Լոգասենյակ"
            FurnitureCategory.KITCHEN -> "Խոհանոց"
            FurnitureCategory.BEDROOM -> "Ննջասենյակ"
            FurnitureCategory.LIVING_ROOM -> "Հյուրասենյակ"
            FurnitureCategory.KIDS_ROOM -> "Մանկական"
            FurnitureCategory.MIRRORS -> "Հայելիներ"
            FurnitureCategory.LOUNGE_HALL -> "Սրահ"
            FurnitureCategory.LIGHTING -> "Լուսավորություն"
            FurnitureCategory.STORAGE -> "Պահեստավորում"
            FurnitureCategory.BAR -> "Բար"
        }
        AppLanguage.EN -> when (category) {
            FurnitureCategory.ALL -> "All"
            FurnitureCategory.HALLWAY -> "Hallway"
            FurnitureCategory.BATHROOM -> "Bathroom"
            FurnitureCategory.KITCHEN -> "Kitchen"
            FurnitureCategory.BEDROOM -> "Bedroom"
            FurnitureCategory.LIVING_ROOM -> "Living Room"
            FurnitureCategory.KIDS_ROOM -> "Kids Room"
            FurnitureCategory.MIRRORS -> "Mirrors"
            FurnitureCategory.LOUNGE_HALL -> "Lounge Hall"
            FurnitureCategory.LIGHTING -> "Lighting"
            FurnitureCategory.STORAGE -> "Storage"
            FurnitureCategory.BAR -> "Bar"
        }
    }

    fun subCategoryLabel(subCategory: String): String = when (language) {
        AppLanguage.RU -> subCategory
        AppLanguage.HY -> when (subCategory) {
            "Обувница" -> "Կոշկադարակ"
            "Вешалка настенная" -> "Պատի կախիչ"
            "Тумбочка" -> "Տումբա"
            "Гардероб" -> "Զգեստապահարան"
            "Мебель с зеркалом" -> "Հայելիով կահույք"
            "Полка настенная" -> "Պատի դարակ"
            "Настенная и подвесная мебель" -> "Պատի և կախովի կահույք"
            "Комод" -> "Կոմոդ"
            "Кровать" -> "Մահճակալ"
            "Пуф" -> "Պուֆ"
            "Стол" -> "Սեղան"
            "Стул" -> "Աթոռ"
            "Кресло-качалка" -> "Ճոճվող բազկաթոռ"
            "Кресло-кровать" -> "Բազկաթոռ-մահճակալ"
            "Кресло" -> "Բազկաթոռ"
            "Кресло-мешок" -> "Պարկ-բազկաթոռ"
            "Тумба TV" -> "TV տումբա"
            "Настенный шкаф" -> "Պատի պահարան"
            "Книжная полка" -> "Գրադարակ"
            "Диван" -> "Բազմոց"
            "Стол журнальный" -> "Սուրճի սեղան"
            "Раскладной двуспальный диван" -> "Բացվող երկտեղանի բազմոց"
            else -> subCategory
        }
        AppLanguage.EN -> when (subCategory) {
            "Обувница" -> "Shoe Rack"
            "Вешалка настенная" -> "Wall Coat Rack"
            "Тумбочка" -> "Nightstand / Cabinet"
            "Гардероб" -> "Wardrobe"
            "Мебель с зеркалом" -> "Mirrored Furniture"
            "Полка настенная" -> "Wall Shelf"
            "Настенная и подвесная мебель" -> "Wall & Hanging Cabinets"
            "Комод" -> "Dresser / Sideboard"
            "Кровать" -> "Bed"
            "Пуф" -> "Ottoman / Pouf"
            "Стол" -> "Table"
            "Стул" -> "Chair"
            "Кресло-качалка" -> "Rocking Chair"
            "Кресло-кровать" -> "Sleeper Chair"
            "Кресло" -> "Armchair"
            "Кресло-мешок" -> "Bean Bag Chair"
            "Тумба TV" -> "TV Stand"
            "Настенный шкаф" -> "Wall Cabinet"
            "Книжная полка" -> "Bookshelf"
            "Диван" -> "Sofa"
            "Стол журнальный" -> "Coffee Table"
            "Раскладной двуспальный диван" -> "Double Sofa Bed"
            else -> subCategory
        }
    }

    fun sortOptionLabel(sortOption: SortOption): String = when (language) {
        AppLanguage.RU -> sortOption.label
        AppLanguage.HY -> when (sortOption) {
            SortOption.POPULAR -> "Հանրաճանաչ"
            SortOption.PRICE_ASC -> "Սկզբից մատչելին"
            SortOption.PRICE_DESC -> "Սկզբից թանկը"
            SortOption.RATING -> "Բարձր վարկանիշ"
        }
        AppLanguage.EN -> when (sortOption) {
            SortOption.POPULAR -> "Popular"
            SortOption.PRICE_ASC -> "Price: Low to High"
            SortOption.PRICE_DESC -> "Price: High to Low"
            SortOption.RATING -> "Top Rated"
        }
    }

    fun orderStatusLabel(status: OrderStatus): String = when (language) {
        AppLanguage.RU -> status.label
        AppLanguage.HY -> when (status) {
            OrderStatus.CONFIRMED -> "Հաստատված"
            OrderStatus.PREPARING -> "Մշակման մեջ"
            OrderStatus.READY_FOR_PICKUP -> "Պատրաստ է ինքնաբերման"
            OrderStatus.IN_TRANSIT -> "Ճանապարհին"
            OrderStatus.DELIVERED -> "Առաքված"
            OrderStatus.CANCELLED -> "Չեղարկված"
        }
        AppLanguage.EN -> when (status) {
            OrderStatus.CONFIRMED -> "Confirmed"
            OrderStatus.PREPARING -> "Preparing"
            OrderStatus.READY_FOR_PICKUP -> "Ready for pickup"
            OrderStatus.IN_TRANSIT -> "In transit"
            OrderStatus.DELIVERED -> "Delivered"
            OrderStatus.CANCELLED -> "Cancelled"
        }
    }

    fun paymentStatusLabel(status: PaymentStatus): String = when (language) {
        AppLanguage.RU -> status.label
        AppLanguage.HY -> when (status) {
            PaymentStatus.PAID -> "Վճարված"
            PaymentStatus.PENDING_ONLINE -> "Վճարման սպասում"
            PaymentStatus.PENDING_ON_RECEIPT -> "Վճարում ստանալիս"
            PaymentStatus.FAILED -> "Վճարման սխալ"
            PaymentStatus.REFUNDED -> "Վերադարձ"
        }
        AppLanguage.EN -> when (status) {
            PaymentStatus.PAID -> "Paid"
            PaymentStatus.PENDING_ONLINE -> "Awaiting online payment"
            PaymentStatus.PENDING_ON_RECEIPT -> "Pay on receipt"
            PaymentStatus.FAILED -> "Payment failed"
            PaymentStatus.REFUNDED -> "Refunded"
        }
    }

    fun paymentMethodLabel(method: PaymentMethod): String = when (language) {
        AppLanguage.RU -> method.label
        AppLanguage.HY -> when (method) {
            PaymentMethod.IDRAM -> "Idram (֏)"
            PaymentMethod.AMERIABANK -> "Ameriabank (քարտ)"
            PaymentMethod.SBP -> "Արագ վճարում (QR)"
            PaymentMethod.CARD_ONLINE -> "Քարտով օնլայն"
            PaymentMethod.ON_RECEIPT -> "Ստանալիս"
        }
        AppLanguage.EN -> when (method) {
            PaymentMethod.IDRAM -> "Idram (AMD)"
            PaymentMethod.AMERIABANK -> "Ameriabank (card)"
            PaymentMethod.SBP -> "Instant QR"
            PaymentMethod.CARD_ONLINE -> "Card online"
            PaymentMethod.ON_RECEIPT -> "On receipt"
        }
    }

    fun paymentMethodHint(method: PaymentMethod): String = when (language) {
        AppLanguage.RU -> method.hint
        AppLanguage.HY -> when (method) {
            PaymentMethod.IDRAM -> "Օնլայն վճարում Idram դրամապանակով"
            PaymentMethod.AMERIABANK -> "Անվտանգ վճարում ArCa / Visa / Mastercard քարտով"
            PaymentMethod.SBP -> "Ակնթարթային փոխանցում առանց միջնորդավճարի"
            PaymentMethod.CARD_ONLINE -> "Վճարում պահպանված կամ նոր քարտով"
            PaymentMethod.ON_RECEIPT -> "Քարտով կամ կանխիկ՝ առաքիչին կամ սրահում"
        }
        AppLanguage.EN -> when (method) {
            PaymentMethod.IDRAM -> "Online payment via Idram wallet app"
            PaymentMethod.AMERIABANK -> "Secure online payment via ArCa / Visa / Mastercard"
            PaymentMethod.SBP -> "Instant fee-free QR transfer"
            PaymentMethod.CARD_ONLINE -> "Pay with saved or new card"
            PaymentMethod.ON_RECEIPT -> "Card or cash on delivery/pickup"
        }
    }

    fun fulfillmentLabel(type: FulfillmentType): String = when (language) {
        AppLanguage.RU -> type.label
        AppLanguage.HY -> when (type) {
            FulfillmentType.DELIVERY -> "Առաքում"
            FulfillmentType.PICKUP -> "Ինքնաբերում"
        }
        AppLanguage.EN -> when (type) {
            FulfillmentType.DELIVERY -> "Delivery"
            FulfillmentType.PICKUP -> "Pickup"
        }
    }

    fun trackingStatusHint(status: OrderStatus, pickupCode: String): String = when (language) {
        AppLanguage.RU -> when (status) {
            OrderStatus.CONFIRMED -> "Заказ зарегистрирован и ожидает передачи в работу"
            OrderStatus.PREPARING -> "Мебель комплектуется на складе и проходит контроль качества"
            OrderStatus.READY_FOR_PICKUP -> if (pickupCode.isNotBlank()) {
                "Заказ собран и ждёт вас в шоуруме — код получения: $pickupCode"
            } else {
                "Заказ собран и готов к самовывозу в выбранном шоуруме"
            }
            OrderStatus.IN_TRANSIT -> "Курьер уже в пути по указанному адресу доставки"
            OrderStatus.DELIVERED -> "Заказ успешно доставлен и завершён"
            OrderStatus.CANCELLED -> "Заказ был отменён"
        }
        AppLanguage.HY -> when (status) {
            OrderStatus.CONFIRMED -> "Պատվերը գրանցված է և սպասում է մշակման"
            OrderStatus.PREPARING -> "Կահույքը հավաքվում է պահեստում և անցնում է որակի ստուգում"
            OrderStatus.READY_FOR_PICKUP -> if (pickupCode.isNotBlank()) {
                "Պատվերը պատրաստ է սրահում · ստացման կոդը՝ $pickupCode"
            } else {
                "Պատվերը պատրաստ է ինքնաբերման ընտրված սրահում"
            }
            OrderStatus.IN_TRANSIT -> "Առաքիչը արդեն ճանապարհին է նշված հասցեով"
            OrderStatus.DELIVERED -> "Պատվերը հաջողությամբ առաքվել է"
            OrderStatus.CANCELLED -> "Պատվերը չեղարկվել է"
        }
        AppLanguage.EN -> when (status) {
            OrderStatus.CONFIRMED -> "Order registered and awaiting workshop processing"
            OrderStatus.PREPARING -> "Your furniture is being prepared and inspected at the warehouse"
            OrderStatus.READY_FOR_PICKUP -> if (pickupCode.isNotBlank()) {
                "Ready at the showroom — pickup code: $pickupCode"
            } else {
                "Order is assembled and ready for showroom pickup"
            }
            OrderStatus.IN_TRANSIT -> "Courier is on the way to your delivery address"
            OrderStatus.DELIVERED -> "Order successfully delivered and completed"
            OrderStatus.CANCELLED -> "Order was cancelled"
        }
    }
}

fun appStringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.RU -> AppStrings(language = AppLanguage.RU)
    AppLanguage.HY -> AppStrings(
        language = AppLanguage.HY,
        brandTagline = "ԴԻԶԱՅՆԵՐԱԿԱՆ ԿԱՀՈՒՅՔ",
        navCatalog = "Գլխավոր",
        navMenu = "Մենյու",
        navCart = "Զամբյուղ",
        navOrders = "Պատվերներ",
        navAccount = "Կաբինետ",
        authBadge = "ԿԱՀՈՒՅՔԻ ՍՐԱՀ «ՍՏԻԼ ՄՈԴԻ»",
        authHeadline = "Ինտերիեր, որին հաճելի է հպվել",
        authSubline = "Մուտք գործեք Google հաշվով կամ էլ․ փոստով։ Ձեր զամբյուղն ու պատվերները համաժամեցվում են Firebase-ում։",
        authTabGoogle = "Google մուտք",
        authTabEmail = "Էլ․ փոստ և գաղտնաբառ",
        authSignInTitle = "Մուտք էլ․ փոստով",
        authSignUpTitle = "Գրանցում",
        authSignInBtn = "Մուտք",
        authSignUpBtn = "Ստեղծել հաշիվ",
        authGoogleBtn = "Շարունակել Google-ով",
        authEmailLabel = "Էլ․ փոստ",
        authPasswordLabel = "Գաղտնաբառ",
        authNameLabel = "Ձեր անունը",
        authForgotPass = "Մոռացե՞լ եք գաղտնաբառը",
        authSecurityFooter = "",
        emailAuth = AuthEmailStrings(
            orEmail = "կամ էլ․ փոստով և գաղտնաբառով",
            namePlaceholder = "Օրինակ՝ Արմեն Սարգսյան",
            passwordPlaceholder = "Նվազագույնը 6 նիշ",
            resetBtn = "Ուղարկել վերականգնման հղում",
            haveAccount = "Արդեն ունե՞ք հաշիվ։ Մուտք",
            noAccount = "Չունե՞ք հաշիվ։ Գրանցում",
            pleaseWait = "Սպասեք...",
            resetSent = "Եթե հաշիվը գոյություն ունի, գաղտնաբառի վերականգնման հղումը ուղարկվել է։",
            errorInvalidEmail = "Մուտքագրեք ճիշտ էլ․ փոստի հասցե",
            errorShortPassword = "Գաղտնաբառը պետք է պարունակի առնվազն 6 նիշ",
            errorEmptyName = "Մուտքագրեք ձեր անունը",
            showPasswordDesc = "Ցույց տալ գաղտնաբառը",
            hidePasswordDesc = "Թաքցնել գաղտնաբառը"
        ),
        authHeroDesc = "«Ստիլ Մոդի» դիզայներական կահույքի սրահ",
        authBrandName = "ՍՏԻԼ ՄՈԴԻ",
        authBrandAdmin = "ՍՏԻԼ ՄՈԴԻ · ԱԴՄԻՆ",
        authCheckingAccount = "Ստուգում ենք հաշիվը...",
        authSigningIn = "Մուտք ենք գործում...",
        authCustomerBenefit1Title = "Առաքում և ինքնավերցում",
        authCustomerBenefit1Sub = "Երևանում և Հայաստանի մարզերում։ Երևանից դուրս առաքումը՝ 400 դրամ/կմ, Հայաստանի մարզերում՝ 600 դրամ/կմ։",
        authCustomerBenefit2Title = "Ապահով քարտեր և QR (֏)",
        authCustomerBenefit2Sub = "Արագ վճարում և անդորրագրերի պատմություն հաշվում",
        authCustomerBenefit3Title = "«Ստիլ Մոդի» անձնական գրասենյակ",
        authCustomerBenefit3Sub = "Նախընտրած մոդելներ, հասցեներ և պատվերների պատմություն",
        authAdminBenefit1Title = "Ապրանքների ակնթարթային հրապարակում",
        authAdminBenefit1Sub = "Նոր մոդելները միանգամից երևում են գնորդի հավելվածում",
        authAdminBenefit2Title = "Փոխանցումների և կարգավիճակների հաշվառում",
        authAdminBenefit2Sub = "Բոլոր պատվերները, QR վճարումները (֏) և ստացման կոդերը",
        authAdminBenefit3Title = "Խանութի և թիմի կարգավորումներ",
        authAdminBenefit3Sub = "Առաքման պայմաններ, պրոմոկոդեր և թիմի մուտքեր",
        catalogHeroTag = "ՆՈՐ ՀԱՎԱՔԱԾՈՒ «ՍՏԻԼ ՄՈԴԻ»",
        catalogHeroTitle = "Քանդակային հարմարավետություն\nտան համար",
        catalogHeroSubtitle = "Բելգիական բուկլե, կաղնու փայտ, առաքում և ինքնաբերում։",
        searchPlaceholder = "Գտնել բազմոց, աթոռ, արտիկուլ...",
        pickupTodayChip = "Այսօր ինքնաբերում",
        discountedChip = "Զեղչեր",
        emptyCatalogTitle = "Կատալոգը թարմացվում է",
        emptyCatalogSubtitle = "«Ստիլ Մոդի» խանութում հրապարակված ապրանքները կհայտնվեն այստեղ։",
        refreshCatalogBtn = "Թարմացնել կատալոգը",
        nothingFound = "Ոչինչ չի գտնվել",
        resetFilters = "Զրոյացնել ֆիլտրերը",
        articlePrefix = "Արտ․",
        pickupTodayBadge = "Ինքնաբերում",
        moreDetails = "Մանրամասն",
        addBtn = "Զամբյուղ",
        productDetailBackDesc = "Վերադառնալ կատալոգ",
        addToFavoritesDesc = "Նախընտրածներ",
        photoGalleryTitle = "Լուսանկարներ և տեսանյութ (%d)",
        openVideoLabel = "Տեսանյութ",
        chooseFinishLabel = "Ընտրեք գույնը / հարդարումը․",
        specificationsTitle = "Բնութագրեր",
        dimensionsLabel = "Չափսեր (Լ×Խ×Բ)",
        frameLabel = "Հիմնակմախք",
        upholsteryLabel = "Պաստառ",
        deliveryLabel = "Առաքում",
        warrantyLabel = "Երաշխիք",
        warrantyValue = "3 տարի սրահից",
        addedToCartCta = "Զամբյուղում · Բացել",
        addToCartCta = "Ավելացնել զամբյուղ",
        cartHeader = "ԶԱՄԲՅՈՒՂ",
        cartTitle = "Ձեր պատվերը (%d)",
        freeDeliveryUnlocked = "Անվճար առաքումը բացված է։ Ինքնաբերումը՝ 0 ֏։",
        freeDeliveryRemaining = "Մնաց %s անվճար առաքման համար",
        promoTitle = "Զեղչի պրոմոկոդ",
        promoPlaceholder = "Մուտքագրեք խանութի պրոմոկոդը",
        promoApplyBtn = "Կիրառել",
        promoQuickChip = "Ակտիվ պրոմոկոդ",
        summaryItemsCount = "Կահույք (%d հատ)",
        summaryPromoDiscount = "Զեղչ պրոմոկոդով",
        summaryPickupFree = "Ինքնաբերում սրահից",
        freeLabel = "Անվճար",
        summaryTotalToPay = "Ընդամենը վճարման",
        proceedToCheckoutBtn = "Ընտրել առաքում կամ ինքնաբերում",
        emptyCartTitle = "Զամբյուղը դատարկ է",
        emptyCartDesc = "Ընտրեք կահույք «Ստիլ Մոդի» հավաքածուից և ձևակերպեք պատվեր։",
        openCatalogBtn = "Բացել կատալոգը",
        deleteFromCartTitle = "Հեռացնե՞լ զամբյուղից",
        deleteFromCartBody = "«%s» (%s) կհեռացվի ձեր պատվերից։",
        deleteBtn = "Հեռացնել",
        cancelBtn = "Չեղարկել",
        checkoutHeader = "ՊԱՏՎԵՐԻ ՁԵՎԱԿԵՐՊՈՒՄ",
        checkoutTitle = "Առաքում և ինքնաբերում",
        recipientSectionTitle = "Ստացող",
        recipientNameLabel = "Անուն և ազգանուն",
        recipientPhoneLabel = "Հեռախոսահամար",
        recipientEmailLabel = "Էլ․ փոստ",
        deliveryTimeTitle = "Առաքման հարմար ժամ",
        pickupTimeTitle = "Ինքնաբերման ժամ",
        paymentMethodTitle = "Վճարման եղանակ",
        savedCardLabel = "Պահպանված քարտ",
        noSavedCardsHint = "Քարտեր չեն գտնվել․ ավելացրեք «Հաշիվ» բաժնում կամ վճարեք QR-ով։",
        deliveryAddressCardTitle = "Առաքման հասցե",
        fullAddressPreviewLabel = "Ամբողջական հասցե",
        commentLabel = "Մեկնաբանություն (մուտք, վերելակ)",
        confirmOrderBtn = "Հաստատել պատվերը · %s",
        submittingOrderBtn = "Պատվերը ձևակերպվում է...",
        orderSuccessTitle = "Պատվեր %s-ը ձևակերպվեց",
        orderSuccessPickup = "Կահույքը ամրագրված է սրահում․\n%s",
        orderSuccessDelivery = "Առաքում հասցեով․ %s\nԺամ՝ %s",
        pickupCodeTitle = "ԻՆՔՆԱԲԵՐՄԱՆ ԿՈԴ",
        goToOrdersBtn = "Անցնել պատվերներին",
        ordersHeader = "ՊԱՏՄՈՒԹՅՈՒՆ ԵՎ ՀԵՏԵՎՈՒՄ",
        ordersTitle = "Իմ պատվերները",
        filterAllOrders = "Բոլոր պատվերները",
        filterActiveOrders = "Ակտիվ",
        filterCompletedOrders = "Ավարտված",
        noOrdersInFilter = "Այս բաժնում պատվերներ դեռ չկան։",
        emptyOrdersTitle = "Դուք դեռ չունեք պատվերներ",
        emptyOrdersDesc = "Ձևակերպեք առաջին պատվերը առաքմամբ կամ արագ ինքնաբերմամբ։",
        goToShoppingBtn = "Գնալ կատալոգ",
        orderPrefix = "Պատվեր",
        holdForReceiptHint = "սեղմեք՝ կտրոնը տեսնելու համար",
        cancelOrderDialogTitle = "Չեղարկե՞լ պատվերը",
        cancelOrderDialogBody = "Պահեստի ամրագրումը կհանվի։",
        cancelOrderBtn = "Չեղարկել պատվերը",
        backBtn = "Հետ",
        repeatOrderBtn = "Կրկնել",
        trackingTitle = "Կատարման ընթացքը",
        updatedPrefix = "Թարմացված է",
        receiptTitle = "Կտրոն %s",
        copyOrderNumber = "Պատճենել համարը",
        copiedOrderNumber = "%s համարը պատճենվեց",
        closeBtn = "Փակել",
        accountHeader = "ԱՆՁՆԱԿԱՆ ԳՐԱՍԵՆՅԱԿ",
        accountTitle = "«Ստիլ Մոդի» հաշիվ",
        changeAvatarBtn = "Փոխել նկարը",
        clearAvatarBtn = "Հեռացնել",
        avatarGalleryBadge = "Նկար",
        statOrders = "Պատվերներ",
        statFavorites = "Նախընտրած",
        statCards = "Քարտեր",
        profileCardTitle = "Պրոֆիլ և առաքման հասցե",
        profileSavedAddressPrefix = "Առաքման հասցե․",
        fieldCountry = "Երկիր",
        fieldRegion = "Մարզ",
        fieldCity = "Քաղաք",
        fieldVillage = "Գյուղ",
        fieldStreet = "Փողոց",
        fieldHouse = "Տուն",
        fieldDrop = "Կոտորակ (/)",
        fieldBuilding = "Շենք",
        fieldFloor = "Հարկ",
        fieldApartment = "Բնակարան",
        saveProfileBtn = "Պահպանել տվյալները և հասցեն",
        savingBtn = "Պահպանվում է...",
        languageSectionTitle = "Հավելվածի լեզուն",
        languageSectionDesc = "Ընտրեք միջերեսի լեզուն",
        addressesTitle = "Առաքման հասցեներ",
        addBtnShort = "Ավելացնել",
        noSavedAddresses = "Պահպանված հասցեներ դեռ չկան",
        cardsTitle = "Վճարման քարտեր",
        noSavedCards = "Պահպանված քարտեր դեռ չկան",
        favoritesTitle = "Նախընտրած կահույք (%d)",
        noFavoritesHint = "Սեղմեք սրտիկի վրա կատալոգում՝ պահպանելու համար։",
        soundSectionTitle = "Ձայնային ծանուցումներ և թրթռում",
        soundStatusActive = "FCM միացված է · ձայնը և թրթռումը ակտիվ են",
        soundStatusSync = "Թույլտվությունը ստացված է · համաժամեցում...",
        soundStatusPermissionNeeded = "Անհրաժեշտ է ծանուցումների թույլտվություն",
        soundSelectedLabel = "Ընտրված ձայն․ %s",
        soundVibrationOn = "Թրթռումը միացված է",
        soundVibrationOff = "Թրթռումն անջատված է",
        enablePushBtn = "Միացնել ծանուցումները",
        chooseSoundBtn = "Ընտրել ձայն և թրթռում",
        soundDialogTitle = "Ձայնային ծանուցումներ և թրթռում",
        soundDialogSubtitle = "Ընտրեք ծանուցման մեղեդին և կարգավորեք թրթռումը․",
        soundDialogEmpty = "Հասանելի ծանուցման ձայներ դեռ չկան։",
        vibrationToggleLabel = "Թրթռում հաղորդագրության և պատվերի թարմացման ժամանակ",
        doneBtn = "Պատրաստ է",
        darkThemeTitle = "Սրահի մուգ ռեժիմ",
        darkThemeSubtitle = "Ինտերֆեյսի երեկոյան լուսավորություն",
        signOutBtn = "Դուրս գալ հաշվից",
        cardDialogTitle = "Կապել բանկային քարտ",
        cardDialogSecurityNote = "Ձեր անվտանգության համար պահպանվում են միայն քարտի տեսակը (Mir / Visa / Mastercard), ժամկետը և վերջին 4 թվանշանները։",
        cardOwnerFullNameLabel = "Քարտապանի անուն և ազգանուն",
        cardNumberLabel = "Քարտի համար (16 թվանշան)",
        cardExpiryLabel = "Ժամկետ ԱԱ/ՏՏ",
        cardCvcLabel = "CVC / CVV (3–4 թվանշան)",
        cardPrimaryLabel = "Հիմնական քարտ վճարման համար",
        cardBindBtn = "Կապել",
        bindCardActionBtn = "Կապել քարտ",
        cardErrorOwner = "Մուտքագրեք քարտապանի անունն ու ազգանունը",
        cardErrorNumber = "Մուտքագրեք քարտի 16 թվանշանը",
        cardErrorLuhn = "Ստուգեք քարտի համարը (սխալ ստուգիչ թիվ)",
        cardErrorExpiry = "Մուտքագրեք ճիշտ ժամկետ (ամիս 01–12, ԱԱ/ՏՏ)",
        cardErrorExpired = "Քարտի ժամկետն ավարտվել է",
        cardErrorCvc = "Մուտքագրեք 3 կամ 4 թվանշան CVC/CVV",
        subCategoryFieldLabel = "Տեսակ",
        subCategoryAllLabel = "Բոլոր տեսակները",
        selectPickupStoreTitle = "Ընտրեք «Ստիլ Մոդի» խանութ՝ ինքնաբերման համար",
        noPickupAddressesHint = "Ինքնաբերման հասցեներ դեռ ավելացված չեն · հասանելի է առաքում։",
        globalPromoBannerTemplate = "Զեղչ −%d%% ամբողջ կատալոգի համար",
        notificationsDialogTitle = "Պատվերների ծանուցումներ",
        notificationsDialogEmpty = "Այստեղ կհայտնվեն նոր պատվերները և կարգավիճակների թարմացումները։",
        markAllReadBtn = "Կարդալ բոլորը",
        okBtn = "Հասկանալի է",
        watchVideoCta = "Դիտել տեսանյութը",
        videoLoading = "Տեսանյութը բեռնվում է...",
        videoPlayDesc = "Նվագարկել",
        videoPauseDesc = "Դադար",
        videoReplayDesc = "Սկզբից",
        videoMuteDesc = "Անջատել ձայնը",
        videoUnmuteDesc = "Միացնել ձայնը",
        videoUnavailableError = "Չհաջողվեց բեռնել կամ նվագարկել տեսանյութը։",
        videoRetryBtn = "Կրկնել",
        unitCm = "սմ",
        pickupCodeShort = "Կոդ",
        clearSearchDesc = "Մաքրել որոնումը",
        decreaseQtyDesc = "Նվազեցնել քանակը",
        increaseQtyDesc = "Ավելացնել քանակը",
        notificationsBellDesc = "Պատվերների ծանուցումներ",
        hideNotificationDesc = "Թաքցնել ծանուցումը",
        addFavDesc = "Ավելացնել նախընտրածներ",
        removeFavDesc = "Հեռացնել նախընտրածներից",
        sliderDefaultCta = "Հաջորդը",
        currencyBadgeAmd = "Արժույթը՝ Հայկական դրամ (֏ / AMD)",
        menuHeader = "ՍԵՆՅԱԿՆԵՐ ԵՎ ԲԱԺԻՆՆԵՐ",
        menuTitle = "Սենյակների մենյու",
        menuSubtitle = "Ընտրեք սենյակը կամ կահույքի բաժինը՝ մոդելները դիտելու համար։",
        menuSearchHint = "Որոնել սենյակ կամ տեսակ...",
        menuModelsCount = "%d մոդ.",
        menuCollectionBadge = "Հավաքածու",
        menuAllInRoomBtn = "Բացել ամբողջ բաժինը",
        menuSelectTypeTitle = "Կահույքի տեսակներ",
        menuExploreArrowDesc = "Անցնել բաժին"
    )
    AppLanguage.EN -> AppStrings(
        language = AppLanguage.EN,
        brandTagline = "DESIGNER FURNITURE",
        navCatalog = "Home",
        navMenu = "Menu",
        navCart = "Cart",
        navOrders = "Orders",
        navAccount = "Cabinet",
        authBadge = "STIL MODY FURNITURE ATELIER",
        authHeadline = "Interiors crafted to touch and enjoy",
        authSubline = "Sign in with Google or email and password. Your cart, favorites, and orders sync with Firebase.",
        authTabGoogle = "Google Sign-In",
        authTabEmail = "Email & Password",
        authSignInTitle = "Email Sign In",
        authSignUpTitle = "Register",
        authSignInBtn = "Sign In",
        authSignUpBtn = "Create Account",
        authGoogleBtn = "Continue with Google",
        authEmailLabel = "Email Address",
        authPasswordLabel = "Password",
        authNameLabel = "Your Name",
        authForgotPass = "Forgot password?",
        authSecurityFooter = "",
        emailAuth = AuthEmailStrings(
            orEmail = "or with Email & password",
            namePlaceholder = "e.g., Armen Sargsyan",
            passwordPlaceholder = "At least 6 characters",
            resetBtn = "Send password reset link",
            haveAccount = "Already have an account? Sign in",
            noAccount = "No account yet? Register",
            pleaseWait = "Please wait...",
            resetSent = "If the account exists, a password reset link has been sent.",
            errorInvalidEmail = "Please enter a valid email address",
            errorShortPassword = "Password must be at least 6 characters",
            errorEmptyName = "Please enter your name",
            showPasswordDesc = "Show password",
            hidePasswordDesc = "Hide password"
        ),
        authHeroDesc = "Stil Mody Designer Furniture Showroom",
        authBrandName = "STIL MODY",
        authBrandAdmin = "STIL MODY · ADMIN",
        authCheckingAccount = "Checking account...",
        authSigningIn = "Signing in...",
        authCustomerBenefit1Title = "Delivery & pickup",
        authCustomerBenefit1Sub = "Across Yerevan and Armenia regions. Delivery outside Yerevan is 400 AMD/km, in regions — 600 AMD/km.",
        authCustomerBenefit2Title = "Secure cards & QR (֏)",
        authCustomerBenefit2Sub = "Fast checkout with receipt history in your account",
        authCustomerBenefit3Title = "Personal Stil Mody account",
        authCustomerBenefit3Sub = "Favorite pieces, delivery addresses, and order history",
        authAdminBenefit1Title = "Instant catalog publishing",
        authAdminBenefit1Sub = "New items appear immediately in the customer app",
        authAdminBenefit2Title = "Transfers and order tracking",
        authAdminBenefit2Sub = "All orders, AMD QR payments (֏), and pickup codes",
        authAdminBenefit3Title = "Store and team settings",
        authAdminBenefit3Sub = "Delivery rules, promo codes, and manager permissions",
        catalogHeroTag = "NEW STIL MODY COLLECTION",
        catalogHeroTitle = "Sculptural comfort\nfor your home",
        catalogHeroSubtitle = "Belgian bouclé, solid oak, courier delivery and showroom pickup.",
        searchPlaceholder = "Search sofa, chair, SKU...",
        pickupTodayChip = "Pickup Today",
        discountedChip = "Sale",
        emptyCatalogTitle = "Catalog is updating",
        emptyCatalogSubtitle = "Published Stil Mody products from the store will appear here as soon as they are added.",
        refreshCatalogBtn = "Refresh Catalog",
        nothingFound = "Nothing found",
        resetFilters = "Reset Filters",
        articlePrefix = "SKU",
        pickupTodayBadge = "Pickup",
        moreDetails = "Details",
        addBtn = "Add",
        productDetailBackDesc = "Back to Catalog",
        addToFavoritesDesc = "Favorite",
        photoGalleryTitle = "Photos & Videos (%d)",
        openVideoLabel = "Video",
        chooseFinishLabel = "Select color / finish:",
        specificationsTitle = "Specifications",
        dimensionsLabel = "Dimensions (W×D×H)",
        frameLabel = "Frame",
        upholsteryLabel = "Upholstery",
        deliveryLabel = "Delivery",
        warrantyLabel = "Warranty",
        warrantyValue = "3-year atelier warranty",
        addedToCartCta = "In Cart · View Cart",
        addToCartCta = "Add to Cart",
        cartHeader = "CART",
        cartTitle = "Your Order (%d)",
        freeDeliveryUnlocked = "Free courier delivery unlocked! Pickup is also 0 ֏.",
        freeDeliveryRemaining = "%s more for free delivery (pickup is always 0 ֏)",
        promoTitle = "Promo Code",
        promoPlaceholder = "Enter store promo code",
        promoApplyBtn = "Apply",
        promoQuickChip = "Active store promo",
        summaryItemsCount = "Furniture (%d pcs)",
        summaryPromoDiscount = "Promo discount",
        summaryPickupFree = "Showroom pickup",
        freeLabel = "Free",
        summaryTotalToPay = "Total due",
        proceedToCheckoutBtn = "Choose Delivery or Pickup",
        emptyCartTitle = "Your cart is empty",
        emptyCartDesc = "Explore the Stil Mody collection, choose a color, and proceed to checkout.",
        openCatalogBtn = "Browse Catalog",
        deleteFromCartTitle = "Remove item?",
        deleteFromCartBody = "“%s” (%s) will be removed from your cart.",
        deleteBtn = "Remove",
        cancelBtn = "Cancel",
        checkoutHeader = "CHECKOUT",
        checkoutTitle = "Delivery & Pickup",
        recipientSectionTitle = "Recipient",
        recipientNameLabel = "Full Name",
        recipientPhoneLabel = "Phone Number",
        recipientEmailLabel = "Email Address",
        deliveryTimeTitle = "Preferred Delivery Window",
        pickupTimeTitle = "Pickup Window",
        paymentMethodTitle = "Payment Method",
        savedCardLabel = "Saved Card",
        noSavedCardsHint = "No saved cards found — add one in Account or pay with QR.",
        deliveryAddressCardTitle = "Courier Delivery Address",
        fullAddressPreviewLabel = "Formatted Address",
        commentLabel = "Notes (entrance, elevator, assembly)",
        confirmOrderBtn = "Confirm Order · %s",
        submittingOrderBtn = "Placing order...",
        orderSuccessTitle = "Order %s placed!",
        orderSuccessPickup = "Reserved at showroom:\n%s",
        orderSuccessDelivery = "Delivery to: %s\nSlot: %s",
        pickupCodeTitle = "PICKUP CODE",
        goToOrdersBtn = "Go to Orders",
        ordersHeader = "HISTORY & TRACKING",
        ordersTitle = "My Orders",
        filterAllOrders = "All Orders",
        filterActiveOrders = "Active",
        filterCompletedOrders = "Completed",
        noOrdersInFilter = "No orders in this category yet.",
        emptyOrdersTitle = "No orders yet",
        emptyOrdersDesc = "Place your first order with home delivery or quick showroom pickup.",
        goToShoppingBtn = "Start Shopping",
        orderPrefix = "Order",
        holdForReceiptHint = "tap or hold for receipt",
        cancelOrderDialogTitle = "Cancel order?",
        cancelOrderDialogBody = "Reservation will be released. This cannot be undone.",
        cancelOrderBtn = "Cancel Order",
        backBtn = "Back",
        repeatOrderBtn = "Reorder",
        trackingTitle = "Order Tracking",
        updatedPrefix = "Updated",
        receiptTitle = "Receipt %s",
        copyOrderNumber = "Copy order number",
        copiedOrderNumber = "Copied %s",
        closeBtn = "Close",
        accountHeader = "PERSONAL ACCOUNT",
        accountTitle = "Stil Mody Account",
        changeAvatarBtn = "Change Photo",
        clearAvatarBtn = "Remove",
        avatarGalleryBadge = "Avatar",
        statOrders = "Orders",
        statFavorites = "Favorites",
        statCards = "Cards",
        profileCardTitle = "Profile & Delivery Address",
        profileSavedAddressPrefix = "Delivery address:",
        fieldCountry = "Country",
        fieldRegion = "Region",
        fieldCity = "City",
        fieldVillage = "Village",
        fieldStreet = "Street",
        fieldHouse = "House",
        fieldDrop = "Sub-house (/)",
        fieldBuilding = "Building",
        fieldFloor = "Floor",
        fieldApartment = "Apartment",
        saveProfileBtn = "Save Profile & Address",
        savingBtn = "Saving...",
        languageSectionTitle = "App Language",
        languageSectionDesc = "Select interface language",
        addressesTitle = "Delivery Addresses",
        addBtnShort = "Add",
        noSavedAddresses = "No saved addresses yet",
        cardsTitle = "Payment Cards",
        noSavedCards = "No saved cards yet",
        favoritesTitle = "Favorite Furniture (%d)",
        noFavoritesHint = "Tap the heart icon in the catalog to save items here.",
        soundSectionTitle = "Notification Sounds & Vibration",
        soundStatusActive = "FCM connected · sound and vibration active",
        soundStatusSync = "Permission granted · syncing FCM...",
        soundStatusPermissionNeeded = "Notification permission required",
        soundSelectedLabel = "Selected sound: %s",
        soundVibrationOn = "Vibration enabled",
        soundVibrationOff = "Vibration disabled",
        enablePushBtn = "Enable Push Notifications",
        chooseSoundBtn = "Choose Sound & Vibration",
        soundDialogTitle = "Notification Sounds & Vibration",
        soundDialogSubtitle = "Choose an alert melody and vibration preference:",
        soundDialogEmpty = "No alert melodies available yet.",
        vibrationToggleLabel = "Vibrate on alerts & order updates",
        doneBtn = "Done",
        darkThemeTitle = "Dark Showroom Mode",
        darkThemeSubtitle = "Evening interface lighting",
        signOutBtn = "Sign Out",
        cardDialogTitle = "Link Bank Card",
        cardDialogSecurityNote = "For your security, only the card network, expiry, and last 4 digits are saved.",
        cardOwnerFullNameLabel = "Cardholder Full Name",
        cardNumberLabel = "Card Number (16 digits)",
        cardExpiryLabel = "Expiry MM/YY",
        cardCvcLabel = "CVC / CVV (3–4 digits)",
        cardPrimaryLabel = "Primary payment card",
        cardBindBtn = "Link Card",
        bindCardActionBtn = "Link Bank Card",
        cardErrorOwner = "Enter the cardholder's first and last name",
        cardErrorNumber = "Enter all 16 digits of the card number",
        cardErrorLuhn = "Check the card number (invalid checksum)",
        cardErrorExpiry = "Enter a valid expiry (month 01–12, MM/YY)",
        cardErrorExpired = "This card has expired",
        cardErrorCvc = "Enter a 3 or 4 digit CVC/CVV code",
        subCategoryFieldLabel = "Type",
        subCategoryAllLabel = "All Types",
        selectPickupStoreTitle = "Select a Stil Mody Store for Pickup",
        noPickupAddressesHint = "No pickup addresses added yet — courier delivery is available.",
        globalPromoBannerTemplate = "Storewide sale: −%d%% off everything",
        notificationsDialogTitle = "Order Notifications",
        notificationsDialogEmpty = "New orders and real-time status updates will appear here.",
        markAllReadBtn = "Mark All Read",
        okBtn = "OK",
        watchVideoCta = "Watch Video",
        videoLoading = "Loading video...",
        videoPlayDesc = "Play",
        videoPauseDesc = "Pause",
        videoReplayDesc = "Restart",
        videoMuteDesc = "Mute",
        videoUnmuteDesc = "Unmute",
        videoUnavailableError = "Unable to load or play this video.",
        videoRetryBtn = "Retry",
        unitCm = "cm",
        pickupCodeShort = "Code",
        clearSearchDesc = "Clear search",
        decreaseQtyDesc = "Decrease quantity",
        increaseQtyDesc = "Increase quantity",
        notificationsBellDesc = "Order notifications",
        hideNotificationDesc = "Dismiss notification",
        addFavDesc = "Add to favorites",
        removeFavDesc = "Remove from favorites",
        sliderDefaultCta = "Next",
        currencyBadgeAmd = "Currency: Armenian Dram (֏ / AMD)",
        menuHeader = "ROOMS & COLLECTIONS",
        menuTitle = "Room Menu",
        menuSubtitle = "Select a room or architectural category to explore tailored furniture pieces.",
        menuSearchHint = "Search room or furniture type...",
        menuModelsCount = "%d pcs",
        menuCollectionBadge = "Collection",
        menuAllInRoomBtn = "View All in Room",
        menuSelectTypeTitle = "Furniture Types",
        menuExploreArrowDesc = "Open section"
    )
}

val LocalAppStrings = staticCompositionLocalOf { appStringsFor(AppLanguage.RU) }
