# «Стиль Моды» — Описание и архитектура проекта (React.js Web + Backend + Firebase)

Веб-часть платформы **«Стиль Моды»**, реализованная на **React.js + Vite** с общим дизайном (светлая/тёмная тема), локализацией **RU / HY / EN**, звуковыми уведомлениями (19 `.wav`), биометрической и PIN-блокировкой (**WebAuthn: Face ID / Touch ID / Windows Hello**), интеграцией с **Firebase** (`gen-lang-client-0810010808`) и платёжным сервером (**Idram**, **Ameriabank vPOS**, **FCM Push**).

## Структура проекта

```text
стиль-мод/
├── index.html                  # Главная страница (лендинг / витрина React.js)
├── package.json                # Зависимости React 18, Vite 6, Firebase, lucide-react
├── vite.config.js              # Конфигурация сборки и proxy /api -> backend:8787
├── .env.example                # Шаблон публичных параметров Firebase Web & URL бэкенда
├── User/                       # Пользовательская часть (React.js)
│   ├── Home.jsx                # Главная страница (hero-слайдер, поиск, рекомендации)
│   ├── Menu.jsx                # Категории, подкатегории, фильтры, сортировка
│   ├── Cart.jsx                # Корзина, промокод, оформление, Idram / Ameriabank / при получении
│   ├── Orders.jsx              # История и статус заказов, повтор, отмена, чат по заказу
│   ├── ProductDetail.jsx       # Детальная карточка товара и отзывы
│   └── Account.jsx             # Личный кабинет:
│                               #   личные данные, настройки и блокировка PIN/биометрией,
│                               #   язык (RU/HY/EN), уведомления, адреса доставки (CRUD),
│                               #   банковские карты (маскированные), избранное,
│                               #   звук и вибрация (19 .wav), тема день/ночь,
│                               #   контакты и чат поддержки, выход
├── ADMIN/                      # Администраторская часть (React.js)
│   ├── Products.jsx            # Главная => товары (CRUD, публикация, остатки, фото)
│   ├── Sliders.jsx             # Управление баннерами / слайдером (CTA-действия)
│   ├── Orders.jsx              # Все заказы пользователей, статусы и статус оплаты
│   ├── Analytics.jsx           # KPI выручки, средний чек, разбивка по статусам/оплате
│   └── Account.jsx             # Кабинет администратора:
│                               #   личные данные, настройки и безопасность
│                               #   (блокировка/разблокировка по PIN-коду, Face ID, отпечатку),
│                               #   адреса магазинов/складов (CRUD),
│                               #   карты для вывода средств (банки Армении),
│                               #   промокоды, чаты клиентов, звук и вибрация,
│                               #   тема день/ночь, связь с разработчиком, выход
├── src/
│   ├── main.jsx                # Точка входа React
│   ├── App.jsx                 # Переключатель User/ADMIN, адаптивная навигация, Lock Gate
│   ├── styles.css              # Скандинавская светлая и вечерняя тёмная темы
│   └── shared/                 # assets.js, constants.js, i18n.js, sound.js, security.js,
│                               # paymentApi.js, firebase.js, SecurityLockGate.jsx, store.js
├── assets/
│   ├── notificationss/         # 19 реальных .wav-звуков уведомлений + вибрация
│   └── icon/                   # Логотип, баннеры шоурума и фото категорий/мебели
├── apk/                        # Папка для сборок Android (.apk из модулей :app и :admin)
├── desktop/                    # Папка для сборок Windows (.exe)
├── ios/                        # Папка для сборок iOS (.ipa)
├── backend/                    # Серверная часть (Node.js + Express)
│   ├── .env.example            # Переменные окружения для Firebase Admin, Idram, Ameriabank
│   ├── package.json
│   ├── payments.js             # Idram (MD5 checksum) + Ameriabank vPOS 3.1 API
│   └── server.js               # API: /api/health, /api/payments/*, /api/push/order-status
├── firebase/                   # Копия конфигурации Firebase проекта
│   ├── firebase-blueprint.json
│   ├── firebase.json
│   └── firestore.rules
├── fonts/                      # Папка для локальных шрифтов (.woff2 / .ttf)
└── README.md                   # Настоящая инструкция
```

## Запуск веб-части (React.js)

```bash
cd стиль-мод
cp .env.example .env      # При необходимости заполните VITE_FIREBASE_API_KEY и VITE_FIREBASE_APP_ID
npm install
npm run dev               # Откроется на http://localhost:5173
```

Сборка продакшн-версии:
```bash
npm run build             # Готовая сборка появится в стиль-мод/dist/
npm run preview
```

> **Примечание:** если `VITE_FIREBASE_API_KEY` в `.env` не заполнен, веб-приложение автоматически запускается в **локальном режиме** (данные сохраняются в `localStorage`) — работают все разделы `User/`, `ADMIN/`, корзина, заказы, промокоды, карты, PIN/биометрия, темы, языки и 19 звуков уведомлений. При заполнении `.env` включается живая синхронизация с Firebase Auth и Cloud Firestore.

## Запуск серверной части (`backend/`)

```bash
cd стиль-мод/backend
cp .env.example .env      # Укажите ключи Idram, Ameriabank vPOS и путь к Firebase Admin JSON
npm install
npm start                 # Сервер поднимется на http://localhost:8787
```

Доступные эндпоинты:
- `GET /api/health` — статус сервера и готовность шлюзов Idram / Ameriabank / Firebase
- `POST /api/payments/idram/create` — инициализация платежа Idram (требуется Firebase ID Token)
- `POST /api/payments/idram/result` — webhook Idram с проверкой MD5-подписи (`EDP_CHECKSUM`)
- `POST /api/payments/ameriabank/init` — инициализация Ameriabank vPOS 3.1 (требуется Firebase ID Token)
- `GET /api/payments/ameriabank/callback` — проверка оплаты `GetPaymentDetails` и обновление заказа
- `POST /api/push/order-status` — отправка FCM-уведомлений (только администраторам)




 созавай и СМОТРИ ПЛАТФОРМИ ПРИЛОЖЕНИЯ РАЗДЕЛЕНИ НА НЕСКОЛКО ЧЕСТЕЙ ADMIN-стиль-мода.apk ДЛЯ АДМИНИСТРАТОРА , Стиль-МодА.apk ДЛЯ ПОЛЗОВАТЕЛЕЙ ТОЖЕ САМОЕ ДЛЯ IOS И смотри,  файлы приложения пусть будут в своих соответствующих папках, то есть для Андроид
 стиль-мод/apk/ADMIN-стиль-мода.apk , стиль-мод/apk/Стиль-Мода.apk и для iOS папка стиль-мод/iOS/ADMIN-стиль-мод.IPA , стиль-мод/iOS/стиль-мода.IPA . Пусть там отображаются наши приложения.




ОПУБЛИККУЙ В НАШ ГИТХАБ https://github.com/Code-BardProject/STYLE-OF-FASHION-.git



 стиль-мод/desktop/