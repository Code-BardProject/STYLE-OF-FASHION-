package com.example.admin.i18n

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.admin.data.model.FulfillmentType
import com.example.admin.data.model.FurnitureCategory
import com.example.admin.data.model.OrderStatus
import com.example.admin.data.model.PaymentMethod
import com.example.admin.data.model.PaymentStatus

enum class AdminLanguage(val code: String, val nativeName: String) {
    RU("ru", "Русский"),
    HY("hy", "Հայերեն"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AdminLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RU
    }
}

object AdminLanguagePrefs {
    private const val PREFS = "stilmody_admin_lang_prefs"
    private const val KEY_LANG = "selected_lang_code"

    fun getLanguage(context: Context): AdminLanguage {
        val code = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANG, AdminLanguage.RU.code)
        return AdminLanguage.fromCode(code)
    }

    fun setLanguage(context: Context, language: AdminLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, language.code)
            .apply()
    }
}

data class AdminAuthEmailStrings(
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
    val errorEmptyName: String = "Введите имя администратора",
    val showPasswordDesc: String = "Показать пароль",
    val hidePasswordDesc: String = "Скрыть пароль"
)

data class AdminStrings(
    val language: AdminLanguage,
    // Nav & App
    val brandSubtitle: String = "АДМИНИСТРИРОВАНИЕ",
    val navProducts: String = "Товары",
    val navSliders: String = "Слайдер",
    val navOrders: String = "Заказы",
    val navAnalytics: String = "Аналитика",
    val navSettings: String = "Кабинет",
    // Auth
    val authBadge: String = "АДМИН-КОНСОЛЬ «СТИЛЬ МОДЫ»",
    val authHeadline: String = "Управление товарами и заказами в реальном времени",
    val authSubline: String = "Входите по Google-аккаунту или по email администратора. Все изменения мгновенно публикуются в покупательском каталоге.",
    val authTabGoogle: String = "Google вход",
    val authTabEmail: String = "Email и пароль",
    val authSignInTitle: String = "Вход администратора",
    val authSignUpTitle: String = "Регистрация",
    val authSignInBtn: String = "Войти в консоль",
    val authSignUpBtn: String = "Зарегистрироваться",
    val authGoogleBtn: String = "Продолжить с Google",
    val authEmailLabel: String = "Email администратора",
    val authPasswordLabel: String = "Пароль",
    val authNameLabel: String = "Имя администратора",
    val authForgotPass: String = "Забыли пароль?",
    val authSecurityFooter: String = "Защита доступа администратора",
    val emailAuth: AdminAuthEmailStrings = AdminAuthEmailStrings(),
    val authBrandTitle: String = "СТИЛЬ МОДЫ · АДМИН",
    val authCheckingAccount: String = "Проверяем аккаунт...",
    val authSigningIn: String = "Выполняем вход...",
    // Admin Registration Gate
    val gateTitle: String = "Кабинет администратора\n«Стиль Моды»",
    val gateSubtitle: String = "Аккаунт %s готов к регистрации администратора для управления товарами, заказами и ценами.",
    val gateVerifiedCardTitle: String = "Основной администратор подтверждён",
    val gateVerifiedCardDesc: String = "Вы можете сразу активировать свой кабинет и получить полный доступ к каталогу и заказам.",
    val gateDeniedTitle: String = "Доступ администратора требуется",
    val gateDeniedDesc: String = "Войдите под подтверждённым аккаунтом администратора или попросите главного администратора добавить ваш UID (%s) в коллекции admins.",
    val gateDisplayNameLabel: String = "Имя в панели управления",
    val gateRoleLabel: String = "Должность",
    val gatePhoneLabel: String = "Рабочий телефон",
    val gateActivateBtn: String = "Активировать кабинет администратора",
    val gateLogoutBtn: String = "Выйти из аккаунта",
    // Products Screen
    val productsHeaderLabel: String = "КАТАЛОГ «СТИЛЬ МОДЫ»",
    val productsTitle: String = "Товары (%d)",
    val addProductBtn: String = "Добавить",
    val searchProductsHint: String = "Поиск по названию или артикулу...",
    val noProductsFound: String = "Товаров по запросу не найдено",
    val emptyProductsDesc: String = "Добавьте первый предмет мебели или загрузите базовую коллекцию, чтобы он сразу появился у покупателей.",
    val addFirstProductBtn: String = "Добавить первый товар",
    val articlePrefix: String = "Артикул",
    val statusPublished: String = "Опубликован",
    val statusHidden: String = "Скрыт",
    val duplicateBtn: String = "Дублировать",
    val editBtn: String = "Редактировать",
    val deleteBtn: String = "Удалить",
    val hideBtn: String = "Скрыть",
    val publishBtn: String = "Опубликовать",
    val confirmDeleteProductTitle: String = "Удалить товар?",
    val confirmDeleteProductBody: String = "«%s» исчезнет из витрины покупателей «Стиль Моды».",
    val cancel: String = "Отмена",
    // Product Editor
    val editorNewTitle: String = "Новый товар",
    val editorEditTitle: String = "Редактировать товар",
    val editorModelSectionTitle: String = "Модель и артикул",
    val fieldTitle: String = "Название модели *",
    val fieldSubtitle: String = "Краткое описание *",
    val fieldArticle: String = "Артикул (SKU) *",
    val fieldPrice: String = "Цена (֏) *",
    val fieldOldPrice: String = "Старая цена (֏)",
    val fieldWidth: String = "Ш (см)",
    val fieldDepth: String = "Г (см)",
    val fieldHeight: String = "В (см)",
    val fieldCategory: String = "Категория:",
    val fieldSubCategory: String = "Тип мебели:",
    val subCategoryNoneOption: String = "Без подтипа",
    val fieldFrame: String = "Каркас",
    val fieldUpholstery: String = "Обивка / материал",
    val fieldDeliveryDays: String = "Срок доставки",
    val fieldBadge: String = "Бейдж (Хит / Новинка)",
    val fieldPublishedNow: String = "Опубликовать в каталоге сразу",
    val fieldPickupToday: String = "Доступен самовывоз сегодня",
    val fieldDescription: String = "Полное описание",
    val colorsSectionTitle: String = "Цвета товара (%d выбрано)",
    val colorsSectionHint: String = "Нажмите на цвет чтобы выбрать его. Для каждого выбранного цвета можно добавить отдельные фото и видео.",
    val addCustomColorTitle: String = "Свой цвет",
    val customColorNameLabel: String = "Название цвета",
    val addColorBtn: String = "Добавить цвет",
    val mediaForColorTitle: String = "Фото и видео для цвета: %s",
    val generalMediaTitle: String = "Общие фото и видео товара (без ограничений)",
    val pickMediaForColorBtn: String = "Выбрать фото и видео (%s)",
    val pickUnlimitedMediaBtn: String = "Выбрать фото или видео с устройства",
    val mediaAddedCount: String = "Добавлено %d файлов (показываются на карточке и в галерее товара)",
    val loadingMedia: String = "Загружаем сохранённые фото и видео...",
    val saveProductBtn: String = "Сохранить товар",
    val publishProductBtn: String = "Опубликовать",
    val deleteProductMediaDesc: String = "Удалить",
    // Orders Screen
    val ordersHeaderLabel: String = "ПРОДАЖИ В РЕАЛЬНОМ ВРЕМЕНИ",
    val ordersTitle: String = "Заказы и статусы",
    val revenueLabel: String = "Выручка:",
    val ordersTotalLabel: String = "Всего:",
    val noOrdersInFilter: String = "Заказов в этом статусе пока нет",
    val customerLabel: String = "Покупатель",
    val phoneLabel: String = "Телефон",
    val emailLabel: String = "Эл. почта",
    val deliveryAddressLabel: String = "Адрес доставки",
    val tapToViewOrderHint: String = "Нажмите на заказ, чтобы открыть подробности",
    val orderDetailsTitle: String = "Заказ %s",
    val backToOrders: String = "Назад к заказам",
    val customerDetailsSection: String = "Данные покупателя и доставка",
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
    val pickupShowroomLabel: String = "Шоурум самовывоза",
    val pickupCodeLabel: String = "Код выдачи",
    val deliverySlotLabel: String = "Интервал",
    val commentLabel: String = "Комментарий",
    val orderItemsSection: String = "Состав заказа",
    val paymentSection: String = "Оплата и расчёт",
    val subtotalLabel: String = "Товары",
    val discountLabel: String = "Скидка",
    val deliveryFeeLabel: String = "Доставка",
    val totalLabel: String = "Итого",
    val changeStatusLabel: String = "Изменить статус:",
    val changePaymentStatusLabel: String = "Статус оплаты:",
    val paymentOnlineLabel: String = "Оплата онлайн",
    val paymentSbpLabel: String = "QR (֏)",
    val paymentCardLabel: String = "Карта",
    val paymentOnReceiptLabel: String = "При получении",
    val filterAll: String = "Все",
    val filterNew: String = "Новые",
    val filterProcessing: String = "В работе",
    val filterReady: String = "Готово/Путь",
    val filterDone: String = "Выполнено",
    // Settings Screen
    val settingsHeaderLabel: String = "ПАНЕЛЬ УПРАВЛЕНИЯ",
    val settingsTitle: String = "Настройки магазина",
    val languageSectionTitle: String = "Язык интерфейса",
    val languageSectionDesc: String = "Выберите язык панели администратора",
    val soundSectionTitle: String = "Звуковые уведомления и вибрация",
    val soundStatusActive: String = "Мелодия и вибрация активны",
    val soundStatusPermissionNeeded: String = "Требуется разрешение на системные уведомления",
    val soundSelectedLabel: String = "Выбранный звук: %s",
    val soundVibrationOn: String = "Вибрация включена",
    val soundVibrationOff: String = "Вибрация выключена",
    val soundPickerHint: String = "Нажмите, чтобы выбрать мелодию уведомления и настроить вибрацию.",
    val chooseSoundBtn: String = "Выбрать звук и вибрацию",
    val soundDialogTitle: String = "Звуковые уведомления и вибрация",
    val soundDialogSubtitle: String = "Выберите мелодию для уведомлений и настройте вибрацию:",
    val soundDialogEmpty: String = "Доступных мелодий уведомлений пока нет.",
    val vibrationToggleLabel: String = "Вибрация при новом заказе",
    val doneBtn: String = "Готово",
    val profileSectionTitle: String = "Профиль администратора",
    val editProfileDesc: String = "Редактировать профиль",
    val profileEditTitle: String = "Редактирование профиля",
    val profileFirstNameLabel: String = "Имя",
    val profileLastNameLabel: String = "Фамилия",
    val profileEmailLabel: String = "Электронная почта",
    val profileAvatarLabel: String = "Аватар",
    val profileChangeAvatarBtn: String = "Выбрать фото",
    val profileRemoveAvatarBtn: String = "Удалить фото",
    val profileSaveBtn: String = "Сохранить",
    val createStoreAddressBtn: String = "Создать адрес магазина",
    val storeAddressesTitle: String = "Адреса магазинов",
    val storeAddressesSubtitle: String = "Добавленные адреса сразу доступны покупателям для самовывоза",
    val storeAddressNameLabel: String = "Название магазина *",
    val storeAddressNamePlaceholder: String = "Введите название магазина",
    val storeAddressCountryLabel: String = "Страна",
    val storeAddressRegionLabel: String = "Область (если есть)",
    val storeAddressCityLabel: String = "Город (если есть)",
    val storeAddressStreetLabel: String = "Улица (если есть)",
    val storeAddressBuildingLabel: String = "Здание (если есть)",
    val storeAddressFloorLabel: String = "Этаж (если есть)",
    val storeAddressUnitLabel: String = "Номер (если есть)",
    val storeAddressSaveBtn: String = "Сохранить",
    val noStoreAddressesHint: String = "Адресов магазина пока нет. Создайте первый адрес выше.",
    val storeRulesTitle: String = "Параметры магазина и акций",
    val storeNameLabel: String = "Название витрины",
    val promoEnabledLabel: String = "Акция в каталоге включена",
    val globalDiscountPercentLabel: String = "Скидка в каталоге (%)",
    val globalDiscountHint: String = "При включённой акции цены всех товаров автоматически уменьшаются на указанный процент (0–90%).",
    val promoBannerLabel: String = "Промо-акция в шапке каталога",
    val promoBannerPlaceholder: String = "Например: Скидка на весь каталог",
    val promoPreviewLabel: String = "В шапке каталога у покупателей:",
    val saveSettingsBtn: String = "Сохранить настройки",
    val grantAdminTitle: String = "Доступ других администраторов",
    val grantAdminDesc: String = "Чтобы назначить нового администратора, укажите его Firebase UID.",
    val grantAdminUidLabel: String = "Firebase UID сотрудника",
    val grantAdminEmailLabel: String = "Email сотрудника",
    val grantAdminNameLabel: String = "Имя сотрудника",
    val grantAdminBtn: String = "Выдать права администратора",
    val darkThemeTitle: String = "Тёмная тема админки",
    val signOutBtn: String = "Выйти из аккаунта",
    val navBackDesc: String = "Назад",
    // Live panel & Notifications
    val liveAdminBadge: String = "LIVE АДМИН · ЗАКАЗЫ",
    val liveNewOrdersPrefix: String = "Новых: %d · Сумма: %s",
    val liveNewOrderPrefix: String = "Новый заказ № %s",
    val liveLastPrefix: String = "Последний: № %s (%s)",
    val notificationsDialogTitle: String = "Уведомления о новых заказах",
    val notificationsDialogEmpty: String = "Новых уведомлений пока нет. Как только покупатель оформит заказ, здесь появится запись со звуком и вибрацией.",
    val markAllReadBtn: String = "Прочитать все",
    val okBtn: String = "Понятно",
    val closeBtn: String = "Закрыть",
    // Media & Video Player
    val kpiMediaLabel: String = "Медиа",
    val colorsShortSuffix: String = "цв.",
    val videoOversizeWarning: String = "Видео «%s» больше 38 МБ — выберите ролик поменьше для облачной публикации.",
    val videoLoading: String = "Загружаем видео...",
    val videoPlayDesc: String = "Воспроизвести",
    val videoPauseDesc: String = "Пауза",
    val videoReplayDesc: String = "Сначала",
    val videoMuteDesc: String = "Выключить звук",
    val videoUnmuteDesc: String = "Включить звук",
    val videoUnavailableError: String = "Не удалось воспроизвести видеофайл.",
    val videoRetryBtn: String = "Повторить",
    val videoBadgeLabel: String = "ВИДЕО",
    val mediaItemDesc: String = "Медиа",
    val imageOptionSofa: String = "Диван",
    val imageOptionChair: String = "Кресло",
    val imageOptionTable: String = "Стол",
    val imageOptionShowroom: String = "Интерьер",
    val imageOptionBed: String = "Кровать",
    val imageOptionLamp: String = "Торшер",
    val imageOptionSideboard: String = "Комод",
    val imageOptionDiningChair: String = "Стул",
    val currencyBadgeAmd: String = "Валюта расчётов: Армянский драм (֏ / AMD)",
    val slider: AdminSliderStrings = adminSliderStringsFor(language)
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

    val slidersHeaderLabel: String get() = slider.headerLabel
    val slidersTitle: String get() = slider.title
    val addSliderBtn: String get() = slider.addBtn
    val emptySlidersTitle: String get() = slider.emptyTitle
    val emptySlidersDesc: String get() = slider.emptyDesc
    val addFirstSliderBtn: String get() = slider.addFirstBtn
    val sliderNewTitle: String get() = slider.newTitle
    val sliderEditTitle: String get() = slider.editTitle
    val sliderBgSectionTitle: String get() = slider.bgSectionTitle
    val sliderPickMediaBtn: String get() = slider.pickMediaBtn
    val sliderChangeMediaBtn: String get() = slider.changeMediaBtn
    val sliderPreviewVideoBtn: String get() = slider.previewVideoBtn
    val sliderMediaHint: String get() = slider.mediaHint
    val sliderHeadingLabel: String get() = slider.headingLabel
    val sliderHeadingSizeLabel: String get() = slider.headingSizeLabel
    val sliderSizeHeading: String get() = slider.sizeHeading
    val sliderSizeSubheading: String get() = slider.sizeSubheading
    val sliderSizeMedium: String get() = slider.sizeMedium
    val sliderSizeSmall: String get() = slider.sizeSmall
    val sliderHeadingColorLabel: String get() = slider.headingColorLabel
    val sliderCtaSectionLabel: String get() = slider.ctaSectionLabel
    val sliderCtaLabel: String get() = slider.ctaLabel
    val sliderCtaDefault: String get() = slider.ctaDefault
    val sliderCtaActionLabel: String get() = slider.ctaActionLabel
    val sliderActionNextSlide: String get() = slider.actionNextSlide
    val sliderActionProduct: String get() = slider.actionProduct
    val sliderActionCategory: String get() = slider.actionCategory
    val sliderActionPickupToday: String get() = slider.actionPickupToday
    val sliderActionDiscounts: String get() = slider.actionDiscounts
    val sliderActionAllCatalog: String get() = slider.actionAllCatalog
    val sliderActionPromoCart: String get() = slider.actionPromoCart
    val sliderActionExternalUrl: String get() = slider.actionExternalUrl
    val sliderPickProductBtn: String get() = slider.pickProductBtn
    val sliderChangeProductBtn: String get() = slider.changeProductBtn
    val sliderLinkedProductLabel: String get() = slider.linkedProductLabel
    val sliderProductPickerTitle: String get() = slider.productPickerTitle
    val sliderProductSearchHint: String get() = slider.productSearchHint
    val sliderAutoFillFromProductBtn: String get() = slider.autoFillFromProductBtn
    val sliderCategoryPickerLabel: String get() = slider.categoryPickerLabel
    val sliderPromoCodeLabel: String get() = slider.promoCodeLabel
    val sliderPromoCodeHint: String get() = slider.promoCodeHint
    val sliderExternalUrlLabel: String get() = slider.externalUrlLabel
    val sliderExternalUrlHint: String get() = slider.externalUrlHint
    val sliderFilterAll: String get() = slider.filterAll
    val sliderFilterPublished: String get() = slider.filterPublished
    val sliderFilterHidden: String get() = slider.filterHidden
    val sliderKpiTotal: String get() = slider.kpiTotal
    val sliderKpiPublished: String get() = slider.kpiPublished
    val sliderKpiVideo: String get() = slider.kpiVideo
    val sliderKpiLinked: String get() = slider.kpiLinked
    val sliderMoveUpDesc: String get() = slider.moveUpDesc
    val sliderMoveDownDesc: String get() = slider.moveDownDesc
    val sliderDescriptionLabel: String get() = slider.descriptionLabel
    val sliderDescriptionColorLabel: String get() = slider.descriptionColorLabel
    val sliderDiscountLabel: String get() = slider.discountLabel
    val sliderDiscountHint: String get() = slider.discountHint
    val sliderDurationLabel: String get() = slider.durationLabel
    val sliderPublishedNow: String get() = slider.publishedNow
    val sliderLivePreviewLabel: String get() = slider.livePreviewLabel
    val confirmDeleteSliderTitle: String get() = slider.confirmDeleteTitle
    val confirmDeleteSliderBody: String get() = slider.confirmDeleteBody

    fun categoryLabel(category: FurnitureCategory): String = when (language) {
        AdminLanguage.RU -> category.label
        AdminLanguage.HY -> when (category) {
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
        AdminLanguage.EN -> when (category) {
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
        AdminLanguage.RU -> subCategory
        AdminLanguage.HY -> when (subCategory) {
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
        AdminLanguage.EN -> when (subCategory) {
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

    fun orderStatusLabel(status: OrderStatus): String = when (language) {
        AdminLanguage.RU -> status.label
        AdminLanguage.HY -> when (status) {
            OrderStatus.CONFIRMED -> "Հաստատված"
            OrderStatus.PREPARING -> "Մշակման մեջ"
            OrderStatus.READY_FOR_PICKUP -> "Պատրաստ է ինքնաբերման"
            OrderStatus.IN_TRANSIT -> "Ճանապարհին"
            OrderStatus.DELIVERED -> "Առաքված"
            OrderStatus.CANCELLED -> "Չեղարկված"
        }
        AdminLanguage.EN -> when (status) {
            OrderStatus.CONFIRMED -> "Confirmed"
            OrderStatus.PREPARING -> "Preparing"
            OrderStatus.READY_FOR_PICKUP -> "Ready for pickup"
            OrderStatus.IN_TRANSIT -> "In transit"
            OrderStatus.DELIVERED -> "Delivered"
            OrderStatus.CANCELLED -> "Cancelled"
        }
    }

    fun paymentStatusLabel(status: PaymentStatus): String = when (language) {
        AdminLanguage.RU -> status.label
        AdminLanguage.HY -> when (status) {
            PaymentStatus.PAID -> "Վճարված"
            PaymentStatus.PENDING_ONLINE -> "Սպասում է օնլայն վճարման"
            PaymentStatus.PENDING_ON_RECEIPT -> "Վճարում ստանալիս"
            PaymentStatus.FAILED -> "Վճարման սխալ"
            PaymentStatus.REFUNDED -> "Վերադարձ"
        }
        AdminLanguage.EN -> when (status) {
            PaymentStatus.PAID -> "Paid"
            PaymentStatus.PENDING_ONLINE -> "Awaiting online payment"
            PaymentStatus.PENDING_ON_RECEIPT -> "Pay on receipt"
            PaymentStatus.FAILED -> "Payment failed"
            PaymentStatus.REFUNDED -> "Refunded"
        }
    }

    fun paymentMethodLabel(method: PaymentMethod): String = when (language) {
        AdminLanguage.RU -> method.label
        AdminLanguage.HY -> when (method) {
            PaymentMethod.IDRAM -> "Idram"
            PaymentMethod.AMERIABANK -> "Ameriabank"
            PaymentMethod.SBP -> "Արագ վճարում (QR)"
            PaymentMethod.CARD_ONLINE -> "Քարտով օնլայն"
            PaymentMethod.ON_RECEIPT -> "Ստանալիս"
        }
        AdminLanguage.EN -> when (method) {
            PaymentMethod.IDRAM -> "Idram"
            PaymentMethod.AMERIABANK -> "Ameriabank"
            PaymentMethod.SBP -> "Instant QR"
            PaymentMethod.CARD_ONLINE -> "Card online"
            PaymentMethod.ON_RECEIPT -> "On receipt"
        }
    }

    fun fulfillmentLabel(type: FulfillmentType): String = when (language) {
        AdminLanguage.RU -> type.label
        AdminLanguage.HY -> when (type) {
            FulfillmentType.DELIVERY -> "Առաքում"
            FulfillmentType.PICKUP -> "Ինքնաբերում"
        }
        AdminLanguage.EN -> when (type) {
            FulfillmentType.DELIVERY -> "Delivery"
            FulfillmentType.PICKUP -> "Pickup"
        }
    }

    fun imageOptionLabel(key: String): String = when (key) {
        "sofa" -> imageOptionSofa
        "chair" -> imageOptionChair
        "table" -> imageOptionTable
        "showroom" -> imageOptionShowroom
        "art_bed" -> imageOptionBed
        "art_lamp" -> imageOptionLamp
        "art_sideboard" -> imageOptionSideboard
        "art_chair" -> imageOptionDiningChair
        else -> key
    }
}

fun adminStringsFor(language: AdminLanguage): AdminStrings = when (language) {
    AdminLanguage.RU -> AdminStrings(language = AdminLanguage.RU)
    AdminLanguage.HY -> AdminStrings(
        language = AdminLanguage.HY,
        brandSubtitle = "ԿԱՌԱՎԱՐՄԱՆ ՊԱՆԵԼ",
        navProducts = "Ապրանքներ",
        navSliders = "Սլայդեր",
        navOrders = "Պատվերներ",
        navAnalytics = "Վիճակ.",
        navSettings = "Կաբինետ",
        authBadge = "ԱԴՄԻՆ ԿԱՌԱՎԱՐՈՒՄ «ՍՏԻԼ ՄՈԴԻ»",
        authHeadline = "Ապրանքների և պատվերների կառավարում իրական ժամանակում",
        authSubline = "Մուտք գործեք Google հաշվով կամ ադմինի էլ․ հասցեով։ Բոլոր փոփոխություններն անմիջապես հայտնվում են կատալոգում։",
        authTabGoogle = "Google մուտք",
        authTabEmail = "Էլ․ փոստ և գաղտնաբառ",
        authSignInTitle = "Ադմինի մուտք",
        authSignUpTitle = "Գրանցում",
        authSignInBtn = "Մուտք գործել",
        authSignUpBtn = "Գրանցվել",
        authGoogleBtn = "Շարունակել Google-ով",
        authEmailLabel = "Ադմինի էլ․ փոստ",
        authPasswordLabel = "Գաղտնաբառ",
        authNameLabel = "Ադմինի անուն",
        authForgotPass = "Մոռացե՞լ եք գաղտնաբառը",
        authSecurityFooter = "Ադմինի մուտքի պաշտպանություն",
        emailAuth = AdminAuthEmailStrings(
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
            errorEmptyName = "Մուտքագրեք ադմինի անունը",
            showPasswordDesc = "Ցույց տալ գաղտնաբառը",
            hidePasswordDesc = "Թաքցնել գաղտնաբառը"
        ),
        authBrandTitle = "ՍՏԻԼ ՄՈԴԻ · ԱԴՄԻՆ",
        authCheckingAccount = "Ստուգում ենք հաշիվը...",
        authSigningIn = "Մուտք ենք գործում...",
        gateTitle = "Ադմինիստրատորի կաբինետ\n«Ստիլ Մոդի»",
        gateSubtitle = "%s հաշիվը պատրաստ է գրանցման՝ ապրանքները, պատվերները և գները կառավարելու համար։",
        gateVerifiedCardTitle = "Գլխավոր ադմինիստրատորը հաստատված է",
        gateVerifiedCardDesc = "Կարող եք անմիջապես ակտիվացնել ձեր կաբինետը և կառավարել կատալոգը։",
        gateDeniedTitle = "Անհրաժեշտ է ադմինի հասանելիություն",
        gateDeniedDesc = "Մուտք գործեք հաստատված ադմին հաշվով կամ փոխանցեք ձեր UID (%s)-ը admins հավաքածուում։",
        gateDisplayNameLabel = "Անունը կառավարման վահանակում",
        gateRoleLabel = "Պաշտոն",
        gatePhoneLabel = "Աշխատանքային հեռախոս",
        gateActivateBtn = "Ակտիվացնել ադմինի կաբինետը",
        gateLogoutBtn = "Դուրս գալ հաշվից",
        productsHeaderLabel = "«ՍՏԻԼ ՄՈԴԻ» ԿԱՏԱԼՈԳ",
        productsTitle = "Ապրանքներ (%d)",
        addProductBtn = "Ավելացնել",
        searchProductsHint = "Որոնել ըստ անվան կամ արտիկուլի...",
        noProductsFound = "Հարցումով ապրանք չի գտնվել",
        emptyProductsDesc = "Ավելացրեք առաջին կահույքը կամ ներբեռնեք մեկնարկային հավաքածուն։",
        addFirstProductBtn = "Ավելացնել առաջին ապրանքը",
        articlePrefix = "Արտիկուլ",
        statusPublished = "Հրապարակված",
        statusHidden = "Թաքցված",
        duplicateBtn = "Կրկնօրինակել",
        editBtn = "Խմբագրել",
        deleteBtn = "Ջնջել",
        hideBtn = "Թաքցնել",
        publishBtn = "Հրապարակել",
        confirmDeleteProductTitle = "Ջնջե՞լ ապրանքը",
        confirmDeleteProductBody = "«%s» ապրանքը կհեռացվի «Ստիլ Մոդի» ցուցափեղկից։",
        cancel = "Չեղարկել",
        editorNewTitle = "Նոր ապրանք",
        editorEditTitle = "Խմբագրել ապրանքը",
        editorModelSectionTitle = "Մոդել և արտիկուլ",
        fieldTitle = "Մոդելի անվանումը *",
        fieldSubtitle = "Կարճ նկարագրություն *",
        fieldArticle = "Արտիկուլ (SKU) *",
        fieldPrice = "Գին (֏) *",
        fieldOldPrice = "Հին գին (֏)",
        fieldWidth = "Լ (սմ)",
        fieldDepth = "Խ (սմ)",
        fieldHeight = "Բ (սմ)",
        fieldCategory = "Կատեգորիա․",
        fieldSubCategory = "Կահույքի տեսակը․",
        subCategoryNoneOption = "Ընտրված չէ",
        fieldFrame = "Հիմնակմախք",
        fieldUpholstery = "Պաստառ / նյութ",
        fieldDeliveryDays = "Առաքման ժամկետ",
        fieldBadge = "Պիտակ (Հիթ / Նորույթ)",
        fieldPublishedNow = "Անմիջապես հրապարակել կատալոգում",
        fieldPickupToday = "Այսօր ինքնաբերումը հասանելի է",
        fieldDescription = "Ամբողջական նկարագրություն",
        colorsSectionTitle = "Ապրանքի գույները (%d ընտրված)",
        colorsSectionHint = "Ընտրեք գույները․ յուրաքանչյուր գույնի համար կբացվի առանձին լուսանկարների և տեսանյութերի բաժին։",
        addCustomColorTitle = "Այլ գույն",
        customColorNameLabel = "Գույնի անվանումը",
        addColorBtn = "Ավելացնել գույն",
        mediaForColorTitle = "Լուսանկարներ և տեսանյութեր գույնի համար․ %s",
        generalMediaTitle = "Ընդհանուր լուսանկարներ և տեսանյութեր (անսահմանափակ)",
        pickMediaForColorBtn = "Ընտրել լուսանկար և տեսանյութ (%s)",
        pickUnlimitedMediaBtn = "Ընտրել լուսանկար կամ տեսանյութ սարքից",
        mediaAddedCount = "Ավելացված է %d ֆայլ (ցուցադրվում են քարտում և պատկերասրահում)",
        loadingMedia = "Պահպանված մեդիայի բեռնում...",
        saveProductBtn = "Պահպանել",
        publishProductBtn = "Հրապարակել",
        deleteProductMediaDesc = "Ջնջել",
        ordersHeaderLabel = "ՎԱՃԱՌՔՆԵՐ ԻՐԱԿԱՆ ԺԱՄԱՆԱԿՈՒՄ",
        ordersTitle = "Պատվերներ և կարգավիճակներ",
        revenueLabel = "Հասույթ․",
        ordersTotalLabel = "Ընդամենը․",
        noOrdersInFilter = "Այս կարգավիճակում պատվերներ դեռ չկան",
        customerLabel = "Գնորդ",
        phoneLabel = "Հեռախոս",
        emailLabel = "Էլ․ փոստ",
        deliveryAddressLabel = "Առաքման հասցե",
        tapToViewOrderHint = "Սեղմեք պատվերի վրա՝ մանրամասները դիտելու համար",
        orderDetailsTitle = "Պատվեր %s",
        backToOrders = "Վերադառնալ պատվերներին",
        customerDetailsSection = "Գնորդի տվյալները և առաքումը",
        fieldCountry = "Երկիր",
        fieldRegion = "Մարզ / շրջան",
        fieldCity = "Քաղաք",
        fieldVillage = "Գյուղ",
        fieldStreet = "Փողոց",
        fieldHouse = "Տուն",
        fieldDrop = "Կոտորակ (/)",
        fieldBuilding = "Շենք",
        fieldFloor = "Հարկ",
        fieldApartment = "Բնակարան",
        pickupShowroomLabel = "Ինքնաբերման սրահ",
        pickupCodeLabel = "Ստացման կոդ",
        deliverySlotLabel = "Ժամանակահատված",
        commentLabel = "Մեկնաբանություն",
        orderItemsSection = "Պատվերի կազմը",
        paymentSection = "Վճարում և հաշվարկ",
        subtotalLabel = "Ապրանքներ",
        discountLabel = "Զեղչ",
        deliveryFeeLabel = "Առաքում",
        totalLabel = "Ընդամենը",
        changeStatusLabel = "Փոխել կարգավիճակը․",
        changePaymentStatusLabel = "Վճարման կարգավիճակ․",
        paymentOnlineLabel = "Օնլայն վճարում",
        paymentSbpLabel = "Արագ վճարում",
        paymentCardLabel = "Քարտ",
        paymentOnReceiptLabel = "Ստանալիս",
        filterAll = "Բոլորը",
        filterNew = "Նոր",
        filterProcessing = "Մշակման մեջ",
        filterReady = "Պատրաստ/Ճանապարհին",
        filterDone = "Ավարտված",
        settingsHeaderLabel = "ԿԱՌԱՎԱՐՄԱՆ ՊԱՆԵԼ",
        settingsTitle = "Խանութի կարգավորումներ",
        languageSectionTitle = "Հավելվածի լեզուն",
        languageSectionDesc = "Ընտրեք ադմին վահանակի լեզուն",
        soundSectionTitle = "Ձայնային ծանուցումներ և թրթռում",
        soundStatusActive = "Մեղեդին և թրթռումը ակտիվ են",
        soundStatusPermissionNeeded = "Անհրաժեշտ է ծանուցումների թույլտվություն",
        soundSelectedLabel = "Ընտրված ձայն․ %s",
        soundVibrationOn = "Թրթռումը միացված է",
        soundVibrationOff = "Թրթռումն անջատված է",
        soundPickerHint = "Սեղմեք՝ ծանուցման մեղեդին և թրթռումը կարգավորելու համար։",
        chooseSoundBtn = "Ընտրել ձայն և թրթռում",
        soundDialogTitle = "Ձայնային ծանուցումներ և թրթռում",
        soundDialogSubtitle = "Ընտրեք ծանուցման մեղեդին և կարգավորեք թրթռումը․",
        soundDialogEmpty = "Հասանելի ծանուցման ձայներ դեռ չկան։",
        vibrationToggleLabel = "Թրթռում նոր պատվերի ժամանակ",
        doneBtn = "Պատրաստ է",
        profileSectionTitle = "Ադմինիստրատորի պրոֆիլ",
        editProfileDesc = "Խմբագրել պրոֆիլը",
        profileEditTitle = "Պրոֆիլի խմբագրում",
        profileFirstNameLabel = "Անուն",
        profileLastNameLabel = "Ազգանուն",
        profileEmailLabel = "Էլ․ փոստ",
        profileAvatarLabel = "Նկար",
        profileChangeAvatarBtn = "Ընտրել լուսանկար",
        profileRemoveAvatarBtn = "Հեռացնել",
        profileSaveBtn = "Պահպանել",
        createStoreAddressBtn = "Ստեղծել խանութի հասցե",
        storeAddressesTitle = "Խանութի հասցեներ",
        storeAddressesSubtitle = "Ավելացված հասցեները հասանելի են գնորդներին ինքնաբերման համար",
        storeAddressNameLabel = "Խանութի անվանումը *",
        storeAddressNamePlaceholder = "Մուտքագրեք խանութի անվանումը",
        storeAddressCountryLabel = "Երկիր",
        storeAddressRegionLabel = "Մարզ (եթե կա)",
        storeAddressCityLabel = "Քաղաք (եթե կա)",
        storeAddressStreetLabel = "Փողոց (եթե կա)",
        storeAddressBuildingLabel = "Շենք (եթե կա)",
        storeAddressFloorLabel = "Հարկ (եթե կա)",
        storeAddressUnitLabel = "Համար (եթե կա)",
        storeAddressSaveBtn = "Պահպանել",
        noStoreAddressesHint = "Խանութի հասցեներ դեռ չկան։ Ստեղծեք առաջին հասցեն վերևում։",
        storeRulesTitle = "Խանութի և զեղչերի կարգավորումներ",
        storeNameLabel = "Ցուցափեղկի անվանումը",
        promoEnabledLabel = "Ակցիան կատալոգում միացված է",
        globalDiscountPercentLabel = "Զեղչ կատալոգում (%)",
        globalDiscountHint = "Երբ միացված է, կատալոգի բոլոր ապրանքների գները ավտոմատ նվազում են նշված տոկոսով (0–90%)։",
        promoBannerLabel = "Պրոմո-ակցիան գլխավոր էջում",
        promoBannerPlaceholder = "Օրինակ՝ Զեղչ ամբողջ կատալոգում",
        promoPreviewLabel = "Գնորդների կատալոգի վերևում․",
        saveSettingsBtn = "Պահպանել կարգավորումները",
        grantAdminTitle = "Այլ ադմինների հասանելիություն",
        grantAdminDesc = "Նոր ադմինիստրատոր ավելացնելու համար մուտքագրեք նրա Firebase UID-ն։",
        grantAdminUidLabel = "Աշխատակցի Firebase UID",
        grantAdminEmailLabel = "Աշխատակցի էլ․ փոստ",
        grantAdminNameLabel = "Աշխատակցի անուն",
        grantAdminBtn = "Տրամադրել ադմինի իրավունք",
        darkThemeTitle = "Ադմինի մուգ թեմա",
        signOutBtn = "Դուրս գալ հաշվից",
        navBackDesc = "Հետ",
        liveAdminBadge = "LIVE ԱԴՄԻՆ · ՊԱՏՎԵՐՆԵՐ",
        liveNewOrdersPrefix = "Նոր․ %d · Գումար․ %s",
        liveNewOrderPrefix = "Նոր պատվեր № %s",
        liveLastPrefix = "Վերջինը․ № %s (%s)",
        notificationsDialogTitle = "Նոր պատվերների ծանուցումներ",
        notificationsDialogEmpty = "Նոր ծանուցումներ դեռ չկան։ Պատվեր ստանալուն պես այն կհայտնվի այստեղ ձայնով և թրթռումով։",
        markAllReadBtn = "Կարդալ բոլորը",
        okBtn = "Հասկանալի է",
        closeBtn = "Փակել",
        kpiMediaLabel = "Մեդիա",
        colorsShortSuffix = "գույն",
        videoOversizeWarning = "«%s» տեսանյութը 38 ՄԲ-ից մեծ է · ընտրեք ավելի փոքր ֆայլ ամպում պահպանելու համար։",
        videoLoading = "Տեսանյութը բեռնվում է...",
        videoPlayDesc = "Նվագարկել",
        videoPauseDesc = "Դադար",
        videoReplayDesc = "Սկզբից",
        videoMuteDesc = "Անջատել ձայնը",
        videoUnmuteDesc = "Միացնել ձայնը",
        videoUnavailableError = "Չհաջողվեց նվագարկել տեսանյութը։",
        videoRetryBtn = "Կրկնել",
        videoBadgeLabel = "ՎԻԴԵՈ",
        mediaItemDesc = "Մեդիա",
        imageOptionSofa = "Բազմոց",
        imageOptionChair = "Բազկաթոռ",
        imageOptionTable = "Սեղան",
        imageOptionShowroom = "Ինտերիեր",
        imageOptionBed = "Մահճակալ",
        imageOptionLamp = "Լուսամփոփ",
        imageOptionSideboard = "Կոմոդ",
        imageOptionDiningChair = "Աթոռ",
        currencyBadgeAmd = "Արժույթը՝ Հայկական դրամ (֏ / AMD)",
        slider = adminSliderStringsFor(AdminLanguage.HY)
    )
    AdminLanguage.EN -> AdminStrings(
        language = AdminLanguage.EN,
        brandSubtitle = "ADMINISTRATION",
        navProducts = "Products",
        navSliders = "Slider",
        navOrders = "Orders",
        navAnalytics = "Stats",
        navSettings = "Cabinet",
        authBadge = "STIL MODY ADMIN CONSOLE",
        authHeadline = "Manage products and customer orders in real time",
        authSubline = "Sign in with Google or administrator email. Changes publish immediately to the customer catalog.",
        authTabGoogle = "Google Sign-In",
        authTabEmail = "Email & Password",
        authSignInTitle = "Admin Sign In",
        authSignUpTitle = "Register",
        authSignInBtn = "Enter Console",
        authSignUpBtn = "Register",
        authGoogleBtn = "Continue with Google",
        authEmailLabel = "Administrator Email",
        authPasswordLabel = "Password",
        authNameLabel = "Administrator Name",
        authForgotPass = "Forgot password?",
        authSecurityFooter = "Admin access protection",
        emailAuth = AdminAuthEmailStrings(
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
            errorEmptyName = "Please enter the administrator name",
            showPasswordDesc = "Show password",
            hidePasswordDesc = "Hide password"
        ),
        authBrandTitle = "STIL MODY · ADMIN",
        authCheckingAccount = "Checking account...",
        authSigningIn = "Signing in...",
        gateTitle = "Administrator Workspace\n«Stil Mody»",
        gateSubtitle = "Account %s is ready for admin registration to manage products, orders, and pricing.",
        gateVerifiedCardTitle = "Primary admin verified",
        gateVerifiedCardDesc = "Activate your workspace to access catalog management and order fulfillment.",
        gateDeniedTitle = "Admin access required",
        gateDeniedDesc = "Sign in with a verified admin account or ask the owner to add your UID (%s) to admins.",
        gateDisplayNameLabel = "Display Name",
        gateRoleLabel = "Role Title",
        gatePhoneLabel = "Work Phone",
        gateActivateBtn = "Activate Admin Workspace",
        gateLogoutBtn = "Sign Out",
        productsHeaderLabel = "STIL MODY CATALOG",
        productsTitle = "Products (%d)",
        addProductBtn = "Add",
        searchProductsHint = "Search by name or SKU...",
        noProductsFound = "No products match your search",
        emptyProductsDesc = "Add your first furniture piece or load the starter collection.",
        addFirstProductBtn = "Add First Product",
        articlePrefix = "SKU",
        statusPublished = "Published",
        statusHidden = "Hidden",
        duplicateBtn = "Duplicate",
        editBtn = "Edit",
        deleteBtn = "Delete",
        hideBtn = "Hide",
        publishBtn = "Publish",
        confirmDeleteProductTitle = "Delete product?",
        confirmDeleteProductBody = "“%s” will be removed from the customer storefront.",
        cancel = "Cancel",
        editorNewTitle = "New Product",
        editorEditTitle = "Edit Product",
        editorModelSectionTitle = "Model & SKU",
        fieldTitle = "Model Name *",
        fieldSubtitle = "Short Subtitle *",
        fieldArticle = "Article / SKU *",
        fieldPrice = "Price (֏) *",
        fieldOldPrice = "Old Price (֏)",
        fieldWidth = "W (cm)",
        fieldDepth = "D (cm)",
        fieldHeight = "H (cm)",
        fieldCategory = "Category:",
        fieldSubCategory = "Furniture Type:",
        subCategoryNoneOption = "None",
        fieldFrame = "Frame Material",
        fieldUpholstery = "Upholstery / Finish",
        fieldDeliveryDays = "Delivery Time",
        fieldBadge = "Badge (Best / New)",
        fieldPublishedNow = "Publish to catalog immediately",
        fieldPickupToday = "Available for pickup today",
        fieldDescription = "Full Description",
        colorsSectionTitle = "Product Colors (%d selected)",
        colorsSectionHint = "Select one or more colors. Each selected color opens its own photo and video uploader.",
        addCustomColorTitle = "Custom color",
        customColorNameLabel = "Color Name",
        addColorBtn = "Add Color",
        mediaForColorTitle = "Photos & Videos for color: %s",
        generalMediaTitle = "General product photos & videos (unlimited)",
        pickMediaForColorBtn = "Pick photos & videos (%s)",
        pickUnlimitedMediaBtn = "Pick photos or videos from device",
        mediaAddedCount = "%d files attached (shown on product card and gallery)",
        loadingMedia = "Loading saved photos and videos...",
        saveProductBtn = "Save Product",
        publishProductBtn = "Publish",
        deleteProductMediaDesc = "Remove",
        ordersHeaderLabel = "LIVE SALES",
        ordersTitle = "Orders & Statuses",
        revenueLabel = "Revenue:",
        ordersTotalLabel = "Total:",
        noOrdersInFilter = "No orders in this status yet",
        customerLabel = "Customer",
        phoneLabel = "Phone",
        emailLabel = "Email",
        deliveryAddressLabel = "Delivery Address",
        tapToViewOrderHint = "Tap order to inspect full details",
        orderDetailsTitle = "Order %s",
        backToOrders = "Back to Orders",
        customerDetailsSection = "Customer & Delivery Info",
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
        pickupShowroomLabel = "Pickup Showroom",
        pickupCodeLabel = "Pickup Code",
        deliverySlotLabel = "Time Slot",
        commentLabel = "Comment",
        orderItemsSection = "Order Items",
        paymentSection = "Payment & Summary",
        subtotalLabel = "Subtotal",
        discountLabel = "Discount",
        deliveryFeeLabel = "Delivery",
        totalLabel = "Total",
        changeStatusLabel = "Change status:",
        changePaymentStatusLabel = "Payment status:",
        paymentOnlineLabel = "Online payment",
        paymentSbpLabel = "QR Instant",
        paymentCardLabel = "Card",
        paymentOnReceiptLabel = "On receipt",
        filterAll = "All",
        filterNew = "New",
        filterProcessing = "In Progress",
        filterReady = "Ready/Transit",
        filterDone = "Completed",
        settingsHeaderLabel = "CONTROL PANEL",
        settingsTitle = "Store Settings",
        languageSectionTitle = "App Language",
        languageSectionDesc = "Select the administrator console language",
        soundSectionTitle = "Notification Sounds & Vibration",
        soundStatusActive = "Alert melody & vibration active",
        soundStatusPermissionNeeded = "Notification permission required",
        soundSelectedLabel = "Selected sound: %s",
        soundVibrationOn = "Vibration enabled",
        soundVibrationOff = "Vibration disabled",
        soundPickerHint = "Tap to select an alert melody and configure vibration.",
        chooseSoundBtn = "Choose Sound & Vibration",
        soundDialogTitle = "Notification Sounds & Vibration",
        soundDialogSubtitle = "Choose an alert melody and vibration preference:",
        soundDialogEmpty = "No alert melodies available yet.",
        vibrationToggleLabel = "Vibrate on new order",
        doneBtn = "Done",
        profileSectionTitle = "Administrator Profile",
        editProfileDesc = "Edit profile",
        profileEditTitle = "Edit Profile",
        profileFirstNameLabel = "First Name",
        profileLastNameLabel = "Last Name",
        profileEmailLabel = "Email Address",
        profileAvatarLabel = "Avatar",
        profileChangeAvatarBtn = "Choose Photo",
        profileRemoveAvatarBtn = "Remove",
        profileSaveBtn = "Save",
        createStoreAddressBtn = "Create Store Address",
        storeAddressesTitle = "Store Addresses",
        storeAddressesSubtitle = "Saved store addresses are immediately available to customers for pickup",
        storeAddressNameLabel = "Store Name *",
        storeAddressNamePlaceholder = "Enter store name",
        storeAddressCountryLabel = "Country",
        storeAddressRegionLabel = "Region (optional)",
        storeAddressCityLabel = "City (optional)",
        storeAddressStreetLabel = "Street (optional)",
        storeAddressBuildingLabel = "Building (optional)",
        storeAddressFloorLabel = "Floor (optional)",
        storeAddressUnitLabel = "Unit / Number (optional)",
        storeAddressSaveBtn = "Save",
        noStoreAddressesHint = "No store addresses yet. Add your first store address above.",
        storeRulesTitle = "Store & Promotions Settings",
        storeNameLabel = "Storefront Name",
        promoEnabledLabel = "Enable Catalog Sale",
        globalDiscountPercentLabel = "Catalog Discount (%)",
        globalDiscountHint = "When enabled, all catalog product prices are automatically discounted by this percentage (0–90%).",
        promoBannerLabel = "Promo Banner Text",
        promoBannerPlaceholder = "e.g. Sale across entire catalog",
        promoPreviewLabel = "Preview in customer header:",
        saveSettingsBtn = "Save Settings",
        grantAdminTitle = "Additional Administrators",
        grantAdminDesc = "Enter a team member's Firebase UID to grant administrator access.",
        grantAdminUidLabel = "Staff Firebase UID",
        grantAdminEmailLabel = "Staff Email",
        grantAdminNameLabel = "Staff Name",
        grantAdminBtn = "Grant Admin Access",
        darkThemeTitle = "Dark Admin Theme",
        signOutBtn = "Sign Out",
        navBackDesc = "Back",
        liveAdminBadge = "LIVE ADMIN · ORDERS",
        liveNewOrdersPrefix = "New: %d · Total: %s",
        liveNewOrderPrefix = "New Order #%s",
        liveLastPrefix = "Latest: #%s (%s)",
        notificationsDialogTitle = "New Order Notifications",
        notificationsDialogEmpty = "No notifications yet. New customer orders will appear here with sound and vibration.",
        markAllReadBtn = "Mark All Read",
        okBtn = "OK",
        closeBtn = "Close",
        kpiMediaLabel = "Media",
        colorsShortSuffix = "clr",
        videoOversizeWarning = "Video “%s” exceeds 38 MB — choose a smaller clip for cloud sync.",
        videoLoading = "Loading video...",
        videoPlayDesc = "Play",
        videoPauseDesc = "Pause",
        videoReplayDesc = "Restart",
        videoMuteDesc = "Mute",
        videoUnmuteDesc = "Unmute",
        videoUnavailableError = "Unable to play this video.",
        videoRetryBtn = "Retry",
        videoBadgeLabel = "VIDEO",
        mediaItemDesc = "Media",
        imageOptionSofa = "Sofa",
        imageOptionChair = "Armchair",
        imageOptionTable = "Table",
        imageOptionShowroom = "Interior",
        imageOptionBed = "Bed",
        imageOptionLamp = "Floor Lamp",
        imageOptionSideboard = "Sideboard",
        imageOptionDiningChair = "Chair",
        currencyBadgeAmd = "Settlement Currency: Armenian Dram (֏ / AMD)",
        slider = adminSliderStringsFor(AdminLanguage.EN)
    )
}

val LocalAdminStrings = staticCompositionLocalOf { adminStringsFor(AdminLanguage.RU) }
