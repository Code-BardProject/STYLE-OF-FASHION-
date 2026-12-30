# Полное описание и архитектура проекта «Стиль Моды» (`StilMody`)

> Документ отражает **фактическое состояние репозитория** на текущий момент: мультимодульный Android-проект (`:app` и `:admin`) на Kotlin + Jetpack Compose с облачным бэкендом Firebase (Auth, Firestore, FCM). Ранее существовавшие вспомогательные каталоги (веб-версия, desktop-сборки, архивы APK и т. п.) удалены и в проекте отсутствуют.

---

## 1. Обзор проекта и технологический стек

**«Стиль Моды»** — платформа для продажи мебели и товаров для интерьера (основная валюта расчётов — армянский драм `֏` / AMD; в именах полей Firestore исторически используется суффикс `*Rub` для совместимости со схемой).

Проект состоит из двух независимых Android-приложений в одном Gradle-репозитории (`settings.gradle.kts`: `rootProject.name = "StilMody"`, `include(":app", ":admin")`):

| Параметр | `:app` (Покупатель) | `:admin` (Администратор) |
|---|---|---|
| **Назначение** | Каталог, корзина, оформление и оплата заказов, отзывы, чат, профиль | Управление товарами, слайдерами, заказами, промокодами, аналитикой, чатами и картами выплат |
| **`namespace`** | `com.example` | `com.example.admin` |
| **`applicationId`** | `com.aistudio.kronamebel.xqvrkm` | `com.aistudio.stilmody.admin` |
| **`versionName` / `versionCode`** | `11.62.0` / `116200` | `11.62.0` / `116200` |
| **SDK (`min` / `target` / `compile`)** | `24` / `36` / `36.1` | `24` / `36` / `36.1` |
| **Конфигурация бэкенд-URL** | `BuildConfig.PAYMENT_API_BASE_URL` (`https://fashionstylee.duckdns.org`) | `AdminRepository.BACKEND_BASE_URL` (`https://fashionstylee.duckdns.org`) |

### Ключевой стек (`gradle/libs.versions.toml`)
- **Сборка и язык:** AGP `9.1.1`, Kotlin `2.4.21`, Java `11`, KSP `2.3.5`, Secrets Gradle Plugin `2.0.1`, Google Services `4.5.0`.
- **UI:** Jetpack Compose BOM `2024.09.00`, Material Design 3, `material-icons-extended`, Navigation Compose `2.8.9`, Coil Compose `2.7.0`.
- **Архитектура и асинхронность:** Lifecycle `2.8.7`, Activity Compose `1.10.1`, Core KTX `1.18.0`, Kotlin Coroutines `1.10.2`, `StateFlow` / `collectAsStateWithLifecycle`.
- **Firebase & Auth:** Firebase BoM `35.1.0` (`firebase-auth`, `firebase-firestore`, `firebase-messaging`), Jetpack Credential Manager `1.5.0` + GoogleID `1.1.1`.
- **Тестирование (конфигурация):** JUnit, Robolectric, Compose UI Test, Coroutines Test.

---

## 2. Актуальная структура репозитория

```text
/
├── app/                          # Android-приложение покупателя (:app)
│   ├── build.gradle.kts
│   └── src/main/
│       ├── java/com/example/
│       │   ├── MainActivity.kt
│       │   ├── auth/             # Google Sign-In (CredentialManager) + AuthScreen
│       │   ├── data/
│       │   │   ├── model/        # FirestoreModels.kt, FurnitureModels.kt
│       │   │   ├── network/      # PaymentApiClient.kt
│       │   │   └── repository/   # StoreRepository, StoreCommunityRepository, FirestoreErrorHandler
│       │   ├── i18n/             # Локализация RU / HY / EN
│       │   ├── notifications/    # FCM-сервис, helper, звуковой движок (19 .wav)
│       │   ├── security/         # PIN / блокировка приложения (SecurityPrefs, Gate)
│       │   └── ui/
│       │       ├── components/   # HeroSliderBanner, SliderInlineVideoLayer и др.
│       │       ├── screens/      # Каталог, Меню, Карточка, Корзина, Checkout, Заказы, Избранное, Чат, Аккаунт
│       │       ├── theme/        # Светлая/тёмная тема M3
│       │       └── viewmodel/    # StoreViewModel
│       ├── assets/notifications/ # 19 звуковых файлов (.wav) для уведомлений
│       └── res/                  # strings.xml (RU/HY/EN), drawables (включая img_menu_*.jpg)
├── admin/                        # Android-приложение администратора (:admin)
│   ├── build.gradle.kts
│   └── src/main/
│       └── java/com/example/admin/
│           ├── AdminActivity.kt
│           ├── auth/             # Google Sign-In + AdminRegistrationGateScreen
│           ├── data/
│           │   ├── media/        # AdminMediaProcessor (сжатие фото/видео и нарезка на чанки)
│           │   ├── model/        # AdminModels / PromoCode / PayoutCard / SupportChat
│           │   └── repository/   # AdminRepository, AdminOperationsRepository, FirestoreErrorHandler
│           ├── notifications/    # AdminNotificationHelper, AdminLiveNotifications
│           └── ui/
│               ├── screens/      # Товары, Слайдеры, Заказы, Аналитика, Настройки, Профиль, Адреса, Карты выплат, Промокоды, Чаты
│               └── viewmodel/    # AdminViewModel
├── gradle/                       # libs.versions.toml и wrapper
├── build.gradle.kts              # Корневой Gradle-скрипт
├── settings.gradle.kts           # Модули :app и :admin
├── metadata.json                 # Имя проекта («Стиль Моды») и системные capabilities
├── firebase.json                 # Конфигурация Firestore, правил и эмулятора (127.0.0.1:8085)
├── firebase-blueprint.json       # Базовая схема сущностей (см. раздел 8 о расхождениях)
├── firestore.rules               # Строгие правила безопасности Cloud Firestore (859 строк)
├── .firebaserc                   # Связка с проектом gen-lang-client-0810010808
├── .env.example                  # Шаблон переменных окружения
└── ARCHITECTURE.md               # Настоящий документ
```

---

## 3. Общая архитектура системы

Оба приложения построены по единому паттерну **MVVM + Repository + Reactive Firestore Streams**:

```mermaid
flowchart TB
    subgraph ClientApps["Android-приложения"]
        U[":app — Покупатель<br/>(Jetpack Compose + M3)"]
        A[":admin — Администратор<br/>(Jetpack Compose + M3)"]
    end

    subgraph Firebase["Firebase (gen-lang-client-0810010808)"]
        AUTH["Firebase Auth<br/>Google Sign-In (CredentialManager)<br/>Домен: fashionstylee.duckdns.org"]
        FS["Cloud Firestore<br/>(ai-studio-android-krona-...)<br/>+ firestore.rules"]
        FCM["Firebase Cloud Messaging<br/>(Push на устройства)"]
    end

    subgraph ExternalBackend["Внешний HTTPS-бэкенд (не развёрнут в репо)"]
        API["https://fashionstylee.duckdns.org<br/>/api/payments/idram/create<br/>/api/payments/ameriabank/init<br/>/api/push/order-status"]
    end

    subgraph Gateways["Платёжные шлюзы Армении"]
        IDRAM["Idram (֏)"]
        AMERIA["Ameriabank vPOS<br/>(ArCa / Visa / Mastercard)"]
    end

    U <-->|ID Token / Google| AUTH
    A <-->|ID Token / Google| AUTH
    U <-->|snapshots() / CRUD| FS
    A <-->|snapshots() / CRUD| FS
    U -->|POST + Bearer ID Token| API
    A -->|POST + X-Firebase-Auth| API
    API -->|Create / Init| IDRAM
    API -->|InitPayment| AMERIA
    API -->|Admin SDK| FCM
    FCM -.->|Push| U
```

### Общие архитектурные принципы
- **Единый источник правды:** состояние экранов формируется из `MutableStateFlow` во `ViewModel`, наполняемых live-потоками `snapshots()` из Cloud Firestore.
- **Адаптивный UI (Compact / Medium / Expanded):**
  - Ширина экрана `< 600.dp` → нижний `NavigationBar`.
  - Ширина экрана `>= 600.dp` → боковой `NavigationRail`.
  - Контент ограничивается по ширине (`widthIn(max = 600–680.dp)`) для планшетов и складных экранов.
- **Мультиязычность:** встроенное переключение языков **`RU` (русский) / `HY` (армянский) / `EN` (английский)**.
- **Оформление:** Material Design 3 с поддержкой светлой и тёмной тем.
- **Безопасная аутентификация:** исключительно Google Sign-In через `CredentialManager` (тихий автовход + интерактивный выбор аккаунта). Анонимная авторизация не используется.

---

## 4. Архитектура пользовательского приложения (`:app`)

### 4.1. Инициализация и шлюзы безопасности
1. **Вход (`AuthScreen.kt` + `GoogleAuthHelper.kt`):** без авторизованного пользователя Firebase доступ к данным Firestore закрыт правилами безопасности.
2. **Блокировка экрана (`AppSecurityLockGate` / `SecurityPrefs`):** опциональная защита приложения внутри `AccountSecurityScreen.kt`.
3. **Разрешение на уведомления:** запрос `POST_NOTIFICATIONS` на Android 13+ и регистрация FCM-токена в `/users/{uid}/fcm_tokens/{tokenId}`.

### 4.2. Карта навигации (`MainActivity.kt`)

**5 верхнеуровневых разделов (`NavigationBar` / `NavigationRail`):**

| Route | Экран | Ключевые функции |
|---|---|---|
| `catalog` | `CatalogScreen.kt` | Главный Hero-слайдер (`HeroSliderBanner`, inline-видео `SliderInlineVideoLayer`), поиск, фильтрация (`CatalogFilterSheet`), быстрый переход в избранное и добавление в корзину |
| `menu` | `MenuScreen.kt` | Каталог по комнатам и категориям с иллюстрациями (`img_menu_*.jpg`) и bottom sheet подкатегорий |
| `cart` | `CartScreen.kt` | Список позиций, изменение количества/отделки, ввод и проверка промокода, расчёт итогов и переход к оформлению |
| `orders` | `OrdersScreen.kt` | История заказов, отслеживание статусов (`CONFIRMED` → `PREPARING` → `READY_FOR_PICKUP`/`IN_TRANSIT` → `DELIVERED`/`CANCELLED`), отмена, повтор заказа в корзину, открытие чата по заказу |
| `account` | `AccountScreen.kt` | Профиль и аватар (`AvatarImageHelper`), сохранённые адреса, сохранённые маскированные карты, настройки уведомлений и звука (`NotificationAlertEngine`, 19 `.wav`), тема, язык, безопасность (`AccountSecurityScreen`), поддержка (`AccountSupportScreen`), выход |

**4 вторичных маршрута:**

| Route | Экран | Назначение |
|---|---|---|
| `detail/{productId}` | `ProductDetailScreen.kt` | Галерея фото/видео (`ProductVideoPlayerDialog`), выбор варианта цвета, характеристики, наличие, отзывы с фото (`ProductReviewsSection`) |
| `checkout` | `CheckoutScreen.kt` | Доставка/самовывоз, адрес или шоурум, получатель, временной слот, выбор способа оплаты, привязка карты, итоговая смета, запуск заказа |
| `favorites` | `FavoritesScreen.kt` | Избранные товары из `/users/{uid}/favorites` |
| `chat/{chatId}` | `ChatScreen.kt` | Переписка покупателя со службой поддержки / администратором (общий чат или по контексту заказа/товара) |

### 4.3. Слой данных (`:app`)
- **`StoreViewModel.kt`** — центральное состояние витрины, корзины, промокодов, оформления заказа (`submitOrder()`), истории заказов, избранного, адресов, карт и уведомлений.
- **`StoreRepository.kt`** — работа с Firestore: товары, слайдеры, загрузка и сборка видео-чанков во временный кэш-файл (`loadPlayableSliderVideoUri`), корзина, избранное, профиль, адреса, карты, заказы (`placeOrder`, `cancelOrder`), настройки магазина, шоурумы, FCM-токены.
- **`StoreCommunityRepository.kt`** — отзывы о товарах (`product_reviews`), промокоды (`promo_codes`) и чаты поддержки (`support_chats/{chatId}/messages`).
- **`PaymentApiClient.kt`** — HTTP-клиент инициализации онлайн-платежей (Idram / Ameriabank vPOS).
- **`FirestoreErrorHandler.kt`** — централизованный разбор и логирование ошибок Firestore с указанием типа операции (`LIST`, `GET`, `CREATE`, `UPDATE`, `DELETE`) и пути.

### 4.4. Медиа и уведомления
- **Видео без внешнего Storage:** изображения и видео слайдеров/товаров хранятся прямо в Firestore (base64 data URI для миниатюр и коротких роликов, либо чанки до `600 000` байт в подколлекциях `/chunks/{chunkId}`, до 100 чанков). Клиент собирает чанки в `cacheDir` и воспроизводит локально.
- **Уведомления:** `StilModyFirebaseMessagingService.kt` + `StilModyNotificationHelper.kt` (входящие push) и `NotificationAlertEngine.kt` (выбор пользовательских мелодий из `assets/notifications/` и вибрации).

---

## 5. Архитектура приложения администратора (`:admin`)

### 5.1. Контроль доступа
- Вход выполняется через Google Sign-In (`AuthScreen.kt` + `GoogleAuthHelper.kt`).
- Проверка прав администратора дублируется на сервере в `firestore.rules`:
  - **Bootstrap-администратор:** подтверждённый email `tarukian71@gmail.com` (`request.auth.token.email_verified == true`).
  - **Дополнительные администраторы:** наличие документа `/admins/{uid}` (создавать и обновлять профили может существующий или bootstrap-администратор; удалять — только bootstrap).
- Если пользователь не зарегистрирован в списке админов, отображается `AdminRegistrationGateScreen`.

### 5.2. Карта навигации (`AdminActivity.kt`)

**4 верхнеуровневых раздела (`NavigationBar` / `NavigationRail`):**

| Route | Экран | Ключевые функции |
|---|---|---|
| `admin_products` | `AdminProductsScreen.kt` | CRUD каталога, публикация/скрытие, остатки (`stockCount`), скидки/акции, цветовые варианты (`colorVariants`), загрузка и обработка фото/видео (`ProductEditorDialog`, `AdminMediaProcessor`) |
| `admin_sliders` | `AdminSlidersScreen.kt` | Управление Hero-слайдерами (`AdminSliderEditorDialog`, `AdminSliderCard`, `AdminSliderPreviewCard`, `AdminSliderProductPickerDialog`, `AdminVideoPlayerDialog`). Поддерживаются CTA: `NEXT_SLIDE`, `PRODUCT`, `CATEGORY`, `PICKUP_TODAY`, `CATALOG_DISCOUNTS`, `CATALOG_ALL`, `PROMO_CART`, `EXTERNAL_URL` |
| `admin_orders` | `AdminOrdersScreen.kt` | Лента всех заказов в реальном времени, смена статуса заказа и статуса оплаты, постановка push-запроса в `order_push_requests` и вызов бэкенда для отправки FCM |
| `admin_settings` | `AdminSettingsScreen.kt` | Глобальные настройки магазина (`store_settings/main`: телефон, email, порог бесплатной доставки, стоимость доставки, соцсети/мессенджеры, глобальная скидка), тема, язык (`RU`/`HY`/`EN`), и переходы во вложенные экраны |

**Вложенные и связанные экраны администратора:**
- `admin_analytics` (`AdminAnalyticsScreen.kt`) — сводная аналитика продаж и заказов.
- `AdminProfileEditScreen.kt` — редактирование профиля администратора (`/admins/{uid}`).
- `AdminStoreAddressesScreen.kt` — CRUD шоурумов / пунктов самовывоза (`/store_addresses`).
- `AdminPayoutCardsScreen.kt` — привязка и управление банковскими картами для вывода средств (`/admins/{uid}/payoutCards`).
- `AdminPromoCodesScreen.kt` — создание, редактирование, включение/выключение и удаление промокодов (`/promo_codes`).
- `AdminChatsScreen.kt` — просмотр всех обращений клиентов (`/support_chats`), ответы с ролью `ADMIN`, сброс флага `unreadForAdmin`.
- `AdminDeveloperFeedbackDialog.kt` — отправка отзывов/баг-репортов разработчику в `/developer_feedback` (категории: `BUG`, `IDEA`, `QUESTION`, `PAYMENT`).

### 5.3. Слой данных (`:admin`)
- **`AdminViewModel.kt`** — управление состоянием всех экранов админ-панели.
- **`AdminRepository.kt`** — товары, медиа-чанки, слайдеры, заказы, настройки магазина, адреса шоурумов, профиль админа, постановка push-задач (`order_push_requests`) и отправка HTTP-запроса на `/api/push/order-status`.
- **`AdminOperationsRepository.kt`** — складские остатки, персональные скидки на товар, промокоды, чаты поддержки, карты выплат (`/admins/{uid}/payoutCards`).
- **`AdminMediaProcessor.kt`** — клиентская оптимизация фото/видео и нарезка на чанки, совместимые с лимитами Firestore.
- **`AdminNotificationHelper.kt` & `AdminLiveNotifications.kt`** — локальные оповещения администратора о новых заказах и сообщениях.

---

## 6. Полная архитектура платежей и расчётов

### 6.1. Модели и статусы (`FirestoreModels.kt` и `firestore.rules`)

**Способы оплаты (`PaymentMethod`):**
- Доступны на экране оформления (`PaymentMethod.checkoutOptions`):
  1. `IDRAM` — **Idram (`֏`)** (онлайн-шлюз, инициализация через бэкенд).
  2. `AMERIABANK` — **Ameriabank vPOS** (ArCa / Visa / Mastercard, онлайн-шлюз через бэкенд).
  3. `ON_RECEIPT` — **При получении** (наличными или картой курьеру / в шоуруме).
- Также присутствуют в enum и правилах Firestore для обратной совместимости / будущих сценариев:
  - `SBP` — QR-оплата (`֏`).
  - `CARD_ONLINE` — оплата привязанной картой онлайн (в `CheckoutScreen` поддерживается выбор маскированной карты и диалог привязки, но способ не включён в `checkoutOptions`).

**Статусы оплаты (`PaymentStatus`):**
- `PENDING_ON_RECEIPT` — присваивается при `ON_RECEIPT`.
- `PENDING_ONLINE` — присваивается при `IDRAM`, `AMERIABANK`, `SBP`, `CARD_ONLINE`.
- `PAID` — оплачено (устанавливается администратором или callback-обработчиком платёжного сервера).
- `FAILED` — ошибка оплаты.
- `REFUNDED` — возврат средств.

**Типы получения (`FulfillmentType`) и статусы заказа (`OrderStatus`):**
- `FulfillmentType`: `DELIVERY` (доставка), `PICKUP` (самовывоз с генерацией `pickupCode`).
- `OrderStatus`: `CONFIRMED` → `PREPARING` → `READY_FOR_PICKUP` / `IN_TRANSIT` → `DELIVERED`, либо `CANCELLED`.
  - Покупатель может создавать заказ только в статусе `CONFIRMED` и отменять его (`CANCELLED`), пока он не в статусе `DELIVERED` или `CANCELLED`.
  - Администратор может менять только поля `status`, `paymentStatus`, `updatedAt`. Удаление заказов запрещено (`allow delete: if false`).

### 6.2. Расчёт суммы заказа
- `subtotalRub` — сумма товаров в корзине (`1..50 000 000`).
- `discountRub` — скидка по промокоду (из `/promo_codes`: `discountPercent` `1..90%`, проверка минимальной суммы заказа `minOrderRub` и флага `active`) и/или глобальной скидки магазина.
- `deliveryFeeRub` — `0` для самовывоза или при достижении `freeDeliveryThresholdRub`; иначе берётся из `store_settings/main`.
- `totalRub` — итоговая сумма к оплате (передаётся как `amountAmd` в онлайн-шлюзы).

### 6.3. Протокол онлайн-оплаты (`PaymentApiClient.kt`)

```mermaid
sequenceDiagram
    actor User as Покупатель (:app)
    participant VM as StoreViewModel
    participant FS as Cloud Firestore
    participant API as PaymentApiClient → HTTPS Backend
    participant GW as Idram / Ameriabank vPOS

    User->>VM: Нажимает «Подтвердить заказ»
    VM->>FS: placeOrder() → /orders/{orderId}<br/>(status=CONFIRMED, paymentStatus=PENDING_ONLINE)
    FS-->>VM: OrderEntity создан

    alt Способ оплаты = ON_RECEIPT
        VM-->>User: Диалог успеха (PENDING_ON_RECEIPT)
    else Способ оплаты = IDRAM или AMERIABANK
        VM->>API: POST /api/payments/idram/create<br/>или /api/payments/ameriabank/init<br/>Header: Authorization: Bearer <Firebase ID Token>
        API->>GW: Инициализация платежа с ключами мерчанта
        alt HTTP 200..299 + checkoutUrl
            GW-->>API: checkoutUrl + paymentId
            API-->>VM: PaymentInitResult.Ready(checkoutUrl, paymentId)
            VM-->>User: Открытие страницы оплаты (pendingCheckoutUrl)
        else HTTP 503 или пустой BASE_URL
            API-->>VM: PaymentInitResult.NotConfigured(message)
            VM-->>User: Заказ сохранён, сообщение о ненастроенном шлюзе
        else Сетевая/HTTP ошибка
            API-->>VM: PaymentInitResult.Error(message)
            VM-->>User: Заказ сохранён, сообщение об ошибке запуска оплаты
        end
    end
```

**Контракт JSON-запроса от клиента:**
- **Idram:** `POST {PAYMENT_API_BASE_URL}/api/payments/idram/create`
  - Заголовки: `Content-Type: application/json; charset=UTF-8`, `Authorization: Bearer <idToken>`
  - Тело: `{ "orderId", "orderNumber", "amountAmd", "email", "language" }`
- **Ameriabank vPOS:** `POST {PAYMENT_API_BASE_URL}/api/payments/ameriabank/init`
  - Заголовки: те же
  - Тело: `{ "orderId", "orderNumber", "amountAmd", "email", "language", "numericOrderId", "description" }`
- **Ожидаемый ответ:** `{ "checkoutUrl": "https://...", "paymentId": "..." }` (или `503` с `{ "error": "..." }` при отключённом шлюзе).
- Таймауты клиента: подключение `10 сек`, чтение `15 сек`.

### 6.4. Безопасное хранение карт (PCI-friendly)
Ни полный номер карты (PAN), ни CVV/CVC **не сохраняются** в Firestore ни у покупателя, ни у администратора:
- **Карты покупателя** (`/users/{uid}/cards/{cardId}`): только `brand` (`Мир`/`Visa`/`Mastercard`), `last4` (`^[0-9]{4}$`), `expiry` (`MM/YY`), `holderName`, `primaryFlag`. Обновление разрешено только для флага `primaryFlag` и `updatedAt`.
- **Карты выплат администратора** (`/admins/{adminId}/payoutCards/{cardId}`): `bankName` (список банков Армении: Ameriabank, Ardshinbank, Acba Bank, IDBank, Evocabank, Inecobank, Converse Bank, Unibank, AraratBank, Fast Bank или свой банк), `brand` (`ArCa`/`Visa`/`Mastercard`/`Мир`), `last4`, `holderName`, `expiry` (строгая проверка месяца `01–12`), `primaryFlag`, `createdAt`. Изменять можно только `primaryFlag`.

### 6.5. Текущий статус платёжного бэкенда
> **Важно:** серверная часть (Node.js/API-бэкенд для Idram, Ameriabank vPOS и отправки FCM) в репозитории отсутствует. Домен `https://fashionstylee.duckdns.org` добавлен в `authorizedDomains` Firebase Auth, однако на целевом IP (`185.150.164.194`) порты `80`/`443` сейчас недоступны (таймаут). Поэтому:
> - заказы с оплатой **`ON_RECEIPT`** работают полностью через Firestore;
> - при выборе **`IDRAM`** / **`AMERIABANK`** заказ создаётся в Firestore со статусом `PENDING_ONLINE`, после чего `PaymentApiClient` возвращает ошибку связи до тех пор, пока на `fashionstylee.duckdns.org` не будет развёрнут HTTPS-бэкенд.

---

## 7. Backend, база данных Firestore и безопасность

### 7.1. Идентификаторы Firebase
- **Проект:** `gen-lang-client-0810010808`
- **Firestore Database ID:** `ai-studio-android-krona-a25066f0-9b58-4161-8bb2-cd1a347363d2`
- **Локальный эмулятор (`firebase.json`):** `127.0.0.1:8085`
- **Авторизованный домен в Firebase Auth:** `fashionstylee.duckdns.org` (подтверждён в `authorizedDomains`)
- **Bootstrap-администратор:** `tarukian71@gmail.com` (проверяется с `email_verified == true`)

### 7.2. Полная схема коллекций и прав (`firestore.rules`)

По умолчанию действует принцип **zero-trust**: `match /{document=**} { allow read, write: if false; }`. Для всех документов проверяется валидность ID (`^[a-zA-Z0-9_\-]+$`, длина `1..128`), строгий whitelist полей (`hasAll` / `hasOnly`), типы, длины строк, диапазоны чисел и `timestamp <= request.time`.

| Коллекция / Подколлекция | Чтение (`get` / `list`) | Запись (`create` / `update` / `delete`) | Назначение |
|---|---|---|---|
| `/admins/{adminId}` | владелец или админ / только админ | create/update: админ или bootstrap; delete: bootstrap | Профили администраторов |
| `/admins/{adminId}/payoutCards/{cardId}` | владелец или админ | create/update: владелец-админ (update только `primaryFlag`); delete: владелец или bootstrap | Маскированные карты для вывода средств |
| `/products/{productId}` | авторизован (`published==true`) или админ | только админ | Карточки товаров |
| `/products/{productId}/media/{mediaId}` | авторизован (для опубликованного) или админ | только админ | Фото/видео товаров |
| `/products/{productId}/media/{mediaId}/chunks/{chunkId}` | авторизован (для опубликованного) или админ | только админ | Чанки видео товара (≤ 600 КБ × до 100 шт.) |
| `/sliders/{sliderId}` | авторизован (`published==true`) или админ | только админ | Hero-слайдеры на главном экране |
| `/sliders/{sliderId}/chunks/{chunkId}` | авторизован (для опубликованного) или админ | только админ | Чанки видео слайдера |
| `/orders/{orderId}` | владелец (`userId`) или админ | create: владелец (`status==CONFIRMED`); update: админ (`status`, `paymentStatus`) или владелец (только `CANCELLED` до доставки); delete: **запрещено** | Заказы покупателей |
| `/store_settings/main` | `get`: любой авторизованный; `list`: запрещено | create/update: только админ; delete: **запрещено** | Настройки магазина, доставка, соцсети, глобальная скидка |
| `/store_addresses/{addressId}` | любой авторизованный | только админ | Адреса шоурумов и самовывоза |
| `/order_push_requests/{requestId}` | владелец (`userId`) или админ | create/update: только админ (update только `dispatchState`); delete: **запрещено** | Очередь запросов на FCM-уведомления по статусам заказов |
| `/users/{userId}` | владелец или админ (`list`: только админ) | только владелец | Профиль покупателя |
| `/users/{userId}/addresses/{addressId}` | только владелец | только владелец | Сохранённые адреса доставки |
| `/users/{userId}/cards/{cardId}` | только владелец | только владелец (update только `primaryFlag`, `updatedAt`) | Маскированные карты покупателя |
| `/users/{userId}/cart/{cartItemId}` | только владелец | только владелец | Корзина покупателя |
| `/users/{userId}/favorites/{productId}` | только владелец | create/delete: владелец; update: **запрещено** | Избранное |
| `/users/{userId}/fcm_tokens/{tokenId}` | владелец или админ | только владелец | FCM-токены Android-устройств |
| `/product_reviews/{reviewId}` | любой авторизованный | create: авторизован; update: **запрещено**; delete: автор или админ | Отзывы и фото покупателей |
| `/promo_codes/{promoId}` | любой авторизованный | только админ | Промокоды со скидкой 1–90% |
| `/support_chats/{chatId}` | владелец или админ | create: владелец или админ; update: владелец или админ; delete: только админ | Диалоги поддержки и по заказам |
| `/support_chats/{chatId}/messages/{messageId}` | участник чата или админ | create: участник (проверка роли `CUSTOMER` для не-админов, `ADMIN` для админов); update/delete: **запрещено** | Сообщения в чатах |
| `/developer_feedback/{feedbackId}` | только админ | create: только админ; update/delete: **запрещено** | Обращения админа к разработчику |

### 7.3. Цепочка Push-уведомлений (FCM)
1. При запуске `:app` сохраняет FCM-токен в `/users/{uid}/fcm_tokens/{tokenId}`.
2. Когда администратор меняет статус заказа в `:admin` (`AdminRepository.kt`), приложение:
   - обновляет `/orders/{orderId}`;
   - создаёт запись-очередь в `/order_push_requests/{requestId}` со статусом `dispatchState = "QUEUED"`;
   - считывает активные токены из `/users/{orderUserId}/fcm_tokens`;
   - отправляет `POST https://fashionstylee.duckdns.org/api/push/order-status` с заголовком `X-Firebase-Auth: <idToken>` и телом `{ orderId, orderNumber, userId, status, statusLabel, pickupCode, tokens }`;
   - при `sentCount > 0` обновляет `dispatchState` на `"SENT"`.

---

## 8. Выявленные технические расхождения (рекомендуется синхронизировать)

1. **Заголовки авторизации к бэкенду:** `PaymentApiClient.kt` передаёт Firebase ID Token в заголовке `Authorization: Bearer <token>`, а `AdminRepository.kt` (`/api/push/order-status`) — в `X-Firebase-Auth: <token>`. На будущем сервере стоит принимать оба заголовка либо унифицировать на `Authorization: Bearer`.
2. **Валидация `paymentStatus` в `order_push_requests` (`firestore.rules`, строка 282):** разрешены только `['PAID', 'PENDING_ON_RECEIPT', 'REFUNDED']`. Если администратор меняет статус заказа, который находится в `PENDING_ONLINE` или `FAILED`, запись в `order_push_requests` будет отклонена правилами Firestore. Нужно добавить `'PENDING_ONLINE'` и `'FAILED'` в `isValidOrderPushRequest`.
3. **Устаревший `firebase-blueprint.json`:** не содержит части коллекций (`product_reviews`, `promo_codes`, `support_chats`, `developer_feedback`, `order_push_requests`, `fcm_tokens`, `payoutCards`) и новых значений enum (`IDRAM`, `AMERIABANK`, `PENDING_ONLINE`, `FAILED`), хотя в `FirestoreModels.kt` и `firestore.rules` они уже реализованы.
4. **Бренды карт:** для покупателя в `firestore.rules` (`isValidMaskedCard`) разрешены `['Мир', 'Visa', 'Mastercard']`, а для карт выплат админа — `['ArCa', 'Visa', 'Mastercard', 'Мир']`. При необходимости поддержки армянских карт `ArCa` у покупателя нужно расширить `isValidMaskedCard`.
5. **Ожидание статуса онлайн-оплаты на клиенте:** в `StoreViewModel.kt` сейчас устанавливается `_pendingCheckoutUrl` при успешном ответе бэкенда; после подключения живого сервера важно реализовать открытие URL (Custom Tabs / браузер) и обработку deep link возврата + серверных webhook/callback для перевода заказа в `PAID` / `FAILED`.

---

## 9. Что требуется для запуска продакшн-платежей и Push

Чтобы полностью активировать онлайн-оплату и FCM-доставку, на сервере за доменом `https://fashionstylee.duckdns.org` (с валидным TLS/HTTPS-сертификатом) нужно развернуть лёгкий бэкенд (например, Node.js / Express или Cloud Functions / Cloud Run) со следующими маршрутами:

1. `POST /api/payments/idram/create` — проверка Firebase ID Token, сверка суммы заказа в Firestore, формирование подписанной формы/ссылки Idram, возврат `{ checkoutUrl, paymentId }`.
2. `POST /api/payments/idram/result` — callback Idram с проверкой подписи (`EDP_CHECKSUM`) и обновлением `/orders/{orderId}.paymentStatus` через Firebase Admin SDK.
3. `POST /api/payments/ameriabank/init` — проверка Firebase ID Token, вызов Ameriabank vPOS `InitPayment`, возврат `{ checkoutUrl, paymentId }`.
4. `GET/POST /api/payments/ameriabank/callback` — проверка статуса `GetPaymentDetails` и обновление `paymentStatus` в Firestore.
5. `POST /api/push/order-status` — проверка Firebase ID Token и прав администратора, отправка сообщений через Firebase Admin Messaging по списку `tokens`, возврат `{ sentCount }`.

Секреты (Idram EDP_REC_ACCOUNT / SECRET_KEY, Ameriabank ClientID / Username / Password, учётные данные Firebase Admin SDK) должны храниться **исключительно на сервере в переменных окружения**, никогда не в APK и не в Git.
