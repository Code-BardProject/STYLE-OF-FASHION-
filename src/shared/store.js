import React, { createContext, useContext, useEffect, useMemo, useState, useCallback } from 'react';
import {
  BOOTSTRAPPED_ADMIN_EMAIL,
  detectCardBrand,
  formatAddress,
} from './constants.js';
import {
  firestoreDb,
  isFirebaseConfigured,
  signInWithGoogleFirebase,
  signOutFirebase,
  subscribeFirebaseAuth,
} from './firebase.js';
import {
  collection,
  doc,
  onSnapshot,
  setDoc,
  updateDoc,
  deleteDoc,
  addDoc,
  serverTimestamp,
  query,
  where,
} from 'firebase/firestore';
import { playNotificationSound } from './sound.js';
import { dispatchOrderPush } from './paymentApi.js';

const STORAGE_KEY = 'stilmody_web_state_v1';

const DEFAULT_STATE = {
  theme: 'light',
  lang: 'ru',
  mode: 'user', // 'user' | 'admin'
  backendUrl: '',
  currentUser: null,
  products: [
    {
      id: 'prod_sofa_nordic',
      title: 'Диван «Арарат» 3-местный',
      subtitle: 'Велюр антикоготь, каркас массив дуба',
      article: 'SM-1001',
      category: 'LOUNGE_HALL',
      subCategory: 'Диван',
      priceRub: 295000,
      oldPriceRub: 349000,
      stockCount: 8,
      widthCm: 235,
      depthCm: 96,
      heightCm: 84,
      frameMaterial: 'Массив дуба',
      upholsteryMaterial: 'Велюр букле',
      badge: 'Хит продаж',
      imageKey: 'sofa',
      finishName: 'Тёплый песок',
      finishHex: '#EAE4D8',
      pickupToday: true,
      deliveryDays: '1–2 дня',
      description: 'Флагманский диван с мягкой ортопедической посадкой и съёмными чехлами.',
      published: true,
    },
    {
      id: 'prod_chair_velvet',
      title: 'Кресло «Сюник» лаунж',
      subtitle: 'Опоры из матовой латуни и ореха',
      article: 'SM-2042',
      category: 'LIVING_ROOM',
      subCategory: 'Кресло-качалка',
      priceRub: 118000,
      oldPriceRub: 0,
      stockCount: 14,
      widthCm: 78,
      depthCm: 82,
      heightCm: 79,
      frameMaterial: 'Орех, сталь',
      upholsteryMaterial: 'Рогожка премиум',
      badge: 'Новинка',
      imageKey: 'chair',
      finishName: 'Терракота',
      finishHex: '#C85A32',
      pickupToday: true,
      deliveryDays: 'Сегодня',
      description: 'Эргономичное акцентное кресло для гостиной или кабинета.',
      published: true,
    },
    {
      id: 'prod_table_oak',
      title: 'Стол обеденный «Дилижан»',
      subtitle: 'Цельный слэб дуба, 6 персон',
      article: 'SM-3015',
      category: 'KITCHEN',
      subCategory: 'Настенная и подвесная мебель',
      priceRub: 215000,
      oldPriceRub: 245000,
      stockCount: 5,
      widthCm: 190,
      depthCm: 95,
      heightCm: 76,
      frameMaterial: 'Массив дуба',
      upholsteryMaterial: 'Масло-воск',
      badge: 'Акция −12%',
      imageKey: 'table',
      finishName: 'Натуральный дуб',
      finishHex: '#A67C46',
      pickupToday: false,
      deliveryDays: '2–4 дня',
      description: 'Устойчивый обеденный стол с ручной обработкой кромки.',
      published: true,
    },
    {
      id: 'prod_bed_calm',
      title: 'Кровать «Севан» 180×200',
      subtitle: 'Мягкое изголовье и короб для белья',
      article: 'SM-4008',
      category: 'BEDROOM',
      subCategory: 'Кровать',
      priceRub: 268000,
      oldPriceRub: 0,
      stockCount: 6,
      widthCm: 198,
      depthCm: 218,
      heightCm: 112,
      frameMaterial: 'Берёзовая фанера, массив',
      upholsteryMaterial: 'Микровелюр',
      badge: '',
      imageKey: 'bed',
      finishName: 'Шалфей',
      finishHex: '#4A6B57',
      pickupToday: true,
      deliveryDays: '1–3 дня',
      description: 'Тихий подъёмный механизм и дышащая обивка изголовья.',
      published: true,
    },
  ],
  sliders: [
    {
      id: 'slide_1',
      mediaType: 'IMAGE',
      backgroundImageData: '',
      imageKey: 'hero',
      headingText: 'Коллекция «Тёплый Ереван 2026»',
      descriptionText: 'Натуральный дуб, мягкий букле и доставка в день заказа по всему городу.',
      discountBadge: '−15% по промокоду STYLE15',
      ctaLabel: 'Открыть каталог',
      ctaAction: 'CATALOG_ALL',
      ctaPromoCode: 'STYLE15',
      slideDurationSeconds: 12,
      sortOrder: 0,
      published: true,
    },
    {
      id: 'slide_2',
      mediaType: 'IMAGE',
      backgroundImageData: '',
      imageKey: 'sofa',
      headingText: 'Диваны, в которые хочется возвращаться',
      descriptionText: 'Гарантия каркаса 5 лет и бесплатный подъём при заказе от 200 000 ֏.',
      discountBadge: 'Самовывоз сегодня',
      ctaLabel: 'Смотреть акции',
      ctaAction: 'CATALOG_DISCOUNTS',
      slideDurationSeconds: 12,
      sortOrder: 1,
      published: true,
    },
  ],
  storeSettings: {
    storeName: 'Стиль Моды',
    supportPhone: '+374 99 000-000',
    supportEmail: 'care@stilmody.am',
    freeDeliveryThresholdRub: 200000,
    deliveryFeeRub: 6000,
    promoCodeLabel: 'STYLE15',
    globalDiscountPercent: 0,
    promoEnabled: true,
    whatsapp: '+37499000000',
    viber: '+37499000000',
    telegram: '@stilmody_am',
    instagram: '@stilmody.am',
    facebook: '',
    youtube: '',
    tiktok: '',
  },
  storeAddresses: [
    {
      id: 'shop_yerevan_center',
      name: 'Флагманский шоурум «Стиль Моды»',
      country: 'Армения',
      region: 'Ереван',
      city: 'Ереван',
      street: 'пр. Маштоца',
      building: '24',
      floor: '1',
      number: '101',
    },
  ],
  promoCodes: [
    {
      id: 'STYLE15',
      code: 'STYLE15',
      description: 'Скидка 15% на первый онлайн-заказ',
      discountPercent: 15,
      minOrderRub: 50000,
      startsAtLabel: '01.12.2026',
      endsAtLabel: '31.01.2027',
      active: true,
    },
  ],
  userProfile: {
    displayName: 'Покупатель',
    email: '',
    phone: '+374 99 ',
    avatarDataUri: '',
    defaultAddress: '',
    preferredShowroomId: 'shop_yerevan_center',
  },
  adminProfile: {
    displayName: 'Администратор',
    firstName: '',
    lastName: '',
    email: BOOTSTRAPPED_ADMIN_EMAIL,
    roleTitle: 'Управляющий магазином',
    phone: '+374 99 000-000',
    branchShowroomId: 'shop_yerevan_center',
    avatarDataUri: '',
  },
  userAddresses: [],
  userCards: [],
  adminPayoutCards: [],
  favorites: [],
  cart: [],
  orders: [],
  reviews: [],
  supportChats: [],
  developerFeedback: [],
  notifications: [
    {
      id: 'welcome_1',
      title: 'Добро пожаловать в «Стиль Моды»',
      body: 'Каталог, корзина, личный кабинет и панель ADMIN готовы к работе.',
      time: 'Только что',
      read: false,
      target: 'user',
    },
  ],
  soundPrefs: {
    enabled: true,
    vibrate: true,
    soundId: 'order_alert',
    volume: 0.85,
  },
  adminSoundPrefs: {
    enabled: true,
    vibrate: true,
    soundId: 'atelier_chime',
    volume: 0.85,
  },
  userSecurity: {
    pinEnabled: false,
    pinHash: '',
    pinLength: 4,
    biometricEnabled: false,
    biometricMode: 'fingerprint', // 'fingerprint' | 'face'
    biometricCredentialId: '',
    autoLockMinutes: 5,
  },
  adminSecurity: {
    pinEnabled: false,
    pinHash: '',
    pinLength: 4,
    biometricEnabled: false,
    biometricMode: 'face', // 'fingerprint' | 'face'
    biometricCredentialId: '',
    autoLockMinutes: 2,
  },
};

function loadInitialState() {
  const urlMode = (() => {
    try {
      const m = new URLSearchParams(window.location.search).get('mode');
      return m === 'admin' || m === 'user' ? m : null;
    } catch {
      return null;
    }
  })();

  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return urlMode ? { ...DEFAULT_STATE, mode: urlMode } : DEFAULT_STATE;
    const parsed = JSON.parse(raw);
    return {
      ...DEFAULT_STATE,
      ...parsed,
      mode: urlMode || parsed.mode || DEFAULT_STATE.mode,
      storeSettings: { ...DEFAULT_STATE.storeSettings, ...(parsed.storeSettings || {}) },
      userProfile: { ...DEFAULT_STATE.userProfile, ...(parsed.userProfile || {}) },
      adminProfile: { ...DEFAULT_STATE.adminProfile, ...(parsed.adminProfile || {}) },
      soundPrefs: { ...DEFAULT_STATE.soundPrefs, ...(parsed.soundPrefs || {}) },
      adminSoundPrefs: { ...DEFAULT_STATE.adminSoundPrefs, ...(parsed.adminSoundPrefs || {}) },
      userSecurity: { ...DEFAULT_STATE.userSecurity, ...(parsed.userSecurity || {}) },
      adminSecurity: { ...DEFAULT_STATE.adminSecurity, ...(parsed.adminSecurity || {}) },
    };
  } catch {
    return urlMode ? { ...DEFAULT_STATE, mode: urlMode } : DEFAULT_STATE;
  }
}

const StoreContext = createContext(null);

export function StoreProvider({ children }) {
  const [state, setState] = useState(loadInitialState);
  const [toast, setToast] = useState(null);
  const [firebaseUser, setFirebaseUser] = useState(null);
  const [userLocked, setUserLocked] = useState(false);
  const [adminLocked, setAdminLocked] = useState(false);
  const [pendingCheckoutUrl, setPendingCheckoutUrl] = useState('');

  // Persist to localStorage
  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore quota errors
    }
  }, [state]);

  // Apply theme to <html>
  useEffect(() => {
    document.documentElement.setAttribute('data-theme', state.theme);
  }, [state.theme]);

  // Apply initial lock screen if enabled
  useEffect(() => {
    if (state.userSecurity.pinEnabled || state.userSecurity.biometricEnabled) {
      setUserLocked(true);
    }
    if (state.adminSecurity.pinEnabled || state.adminSecurity.biometricEnabled) {
      setAdminLocked(true);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const showToast = useCallback((message, tone = 'info') => {
    setToast({ id: Date.now(), message, tone });
    setTimeout(() => {
      setToast((curr) => (curr && Date.now() - curr.id >= 3400 ? null : curr));
    }, 3600);
  }, []);

  // Subscribe to Firebase Auth when configured
  useEffect(() => {
    if (!isFirebaseConfigured) return undefined;
    return subscribeFirebaseAuth((user) => {
      setFirebaseUser(user);
      if (user) {
        setState((prev) => ({
          ...prev,
          currentUser: {
            uid: user.uid,
            email: user.email || '',
            displayName: user.displayName || user.email || 'Пользователь',
            photoURL: user.photoURL || '',
            isFirebase: true,
          },
          userProfile: {
            ...prev.userProfile,
            displayName: user.displayName || prev.userProfile.displayName,
            email: user.email || prev.userProfile.email,
          },
        }));
      }
    });
  }, []);

  // Live Firestore sync when authenticated & configured
  useEffect(() => {
    if (!firestoreDb || !firebaseUser) return undefined;
    const unsubs = [];

    unsubs.push(
      onSnapshot(
        query(collection(firestoreDb, 'products'), where('published', '==', true)),
        (snap) => {
          const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
          if (list.length > 0) setState((p) => ({ ...p, products: list }));
        },
        () => {}
      )
    );

    unsubs.push(
      onSnapshot(
        collection(firestoreDb, 'sliders'),
        (snap) => {
          const list = snap.docs
            .map((d) => ({ id: d.id, ...d.data() }))
            .sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
          if (list.length > 0) setState((p) => ({ ...p, sliders: list }));
        },
        () => {}
      )
    );

    unsubs.push(
      onSnapshot(
        doc(firestoreDb, 'store_settings', 'main'),
        (snap) => {
          if (snap.exists()) {
            setState((p) => ({ ...p, storeSettings: { ...p.storeSettings, ...snap.data() } }));
          }
        },
        () => {}
      )
    );

    unsubs.push(
      onSnapshot(
        collection(firestoreDb, 'store_addresses'),
        (snap) => {
          const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
          if (list.length > 0) setState((p) => ({ ...p, storeAddresses: list }));
        },
        () => {}
      )
    );

    unsubs.push(
      onSnapshot(
        collection(firestoreDb, 'promo_codes'),
        (snap) => {
          const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
          setState((p) => ({ ...p, promoCodes: list }));
        },
        () => {}
      )
    );

    return () => unsubs.forEach((fn) => fn());
  }, [firebaseUser]);

  const pushNotification = useCallback((title, body, target = 'user') => {
    setState((prev) => {
      const prefs = target === 'admin' ? prev.adminSoundPrefs : prev.soundPrefs;
      if (prefs?.enabled) {
        playNotificationSound(prefs.soundId, prefs.volume, prefs.vibrate);
      }
      return {
        ...prev,
        notifications: [
          {
            id: `n_${Date.now()}_${Math.random().toString(16).slice(2, 6)}`,
            title,
            body,
            time: new Date().toLocaleTimeString('ru-RU', { hour: '2-digit', minute: '2-digit' }),
            read: false,
            target,
          },
          ...prev.notifications,
        ].slice(0, 60),
      };
    });
  }, []);

  const updateState = useCallback((patchFn) => {
    setState((prev) => (typeof patchFn === 'function' ? patchFn(prev) : { ...prev, ...patchFn }));
  }, []);

  // Auth helpers
  const signInGoogle = useCallback(async () => {
    if (!isFirebaseConfigured) {
      showToast(
        'Firebase Web config не задан в .env — вы работаете в локальном режиме.',
        'warning'
      );
      return null;
    }
    try {
      const user = await signInWithGoogleFirebase();
      showToast(`Вход выполнен: ${user.email}`, 'success');
      return user;
    } catch (err) {
      showToast(err?.message || 'Ошибка входа через Google', 'error');
      return null;
    }
  }, [showToast]);

  const signOut = useCallback(async () => {
    await signOutFirebase();
    setFirebaseUser(null);
    updateState((prev) => ({ ...prev, currentUser: null }));
    showToast('Вы вышли из аккаунта', 'info');
  }, [showToast, updateState]);

  // Cart actions
  const addToCart = useCallback(
    (product, quantity = 1, selectedFinish) => {
      const finish = selectedFinish || product.finishName || 'Стандарт';
      updateState((prev) => {
        const idx = prev.cart.findIndex(
          (c) => c.productId === product.id && c.selectedFinish === finish
        );
        const nextCart = [...prev.cart];
        if (idx >= 0) {
          nextCart[idx] = {
            ...nextCart[idx],
            quantity: Math.min(50, nextCart[idx].quantity + quantity),
          };
        } else {
          nextCart.push({
            id: `${product.id}_${Date.now()}`,
            productId: product.id,
            title: product.title,
            article: product.article || '',
            category: product.category,
            selectedFinish: finish,
            selectedFinishHex: product.finishHex || '#EAE4D8',
            unitPriceRub: Number(product.priceRub || 0),
            quantity,
            imageKey: product.imageKey || product.category,
            coverImageData: product.coverImageData || '',
          });
        }
        return { ...prev, cart: nextCart };
      });
      showToast(`Добавлено в корзину: ${product.title}`, 'success');
    },
    [showToast, updateState]
  );

  const updateCartQty = useCallback(
    (cartId, delta) => {
      updateState((prev) => ({
        ...prev,
        cart: prev.cart
          .map((item) =>
            item.id === cartId
              ? { ...item, quantity: Math.max(0, Math.min(50, item.quantity + delta)) }
              : item
          )
          .filter((item) => item.quantity > 0),
      }));
    },
    [updateState]
  );

  const removeFromCart = useCallback(
    (cartId) => {
      updateState((prev) => ({ ...prev, cart: prev.cart.filter((i) => i.id !== cartId) }));
    },
    [updateState]
  );

  const clearCart = useCallback(() => updateState({ cart: [] }), [updateState]);

  // Favorites
  const toggleFavorite = useCallback(
    (productId) => {
      updateState((prev) => {
        const exists = prev.favorites.includes(productId);
        return {
          ...prev,
          favorites: exists
            ? prev.favorites.filter((id) => id !== productId)
            : [...prev.favorites, productId],
        };
      });
    },
    [updateState]
  );

  // User addresses CRUD
  const saveUserAddress = useCallback(
    (addr) => {
      updateState((prev) => {
        const id = addr.id || `addr_${Date.now()}`;
        const formatted = { ...addr, id, updatedAt: Date.now() };
        let list = addr.id
          ? prev.userAddresses.map((a) => (a.id === id ? formatted : a))
          : [formatted, ...prev.userAddresses];
        if (formatted.primaryFlag) {
          list = list.map((a) => ({ ...a, primaryFlag: a.id === id }));
        }
        return { ...prev, userAddresses: list };
      });
      showToast('Адрес доставки сохранён', 'success');
    },
    [showToast, updateState]
  );

  const deleteUserAddress = useCallback(
    (id) => {
      updateState((prev) => ({
        ...prev,
        userAddresses: prev.userAddresses.filter((a) => a.id !== id),
      }));
      showToast('Адрес удалён', 'info');
    },
    [showToast, updateState]
  );

  // Masked customer cards CRUD (PAN/CVV never stored!)
  const addUserCard = useCallback(
    ({ rawNumber, expiry, holderName, primaryFlag }) => {
      const digits = String(rawNumber || '').replace(/\D/g, '');
      if (digits.length < 16) {
        showToast('Введите корректный 16-значный номер карты', 'error');
        return false;
      }
      const brand = detectCardBrand(digits);
      const last4 = digits.slice(-4);
      const id = `card_${Date.now()}`;
      updateState((prev) => {
        const base = primaryFlag || prev.userCards.length === 0
          ? prev.userCards.map((c) => ({ ...c, primaryFlag: false }))
          : prev.userCards;
        return {
          ...prev,
          userCards: [
            {
              id,
              brand,
              last4,
              expiry: expiry.trim(),
              holderName: holderName.trim().toUpperCase(),
              primaryFlag: primaryFlag || prev.userCards.length === 0,
            },
            ...base,
          ],
        };
      });
      showToast(`Карта ${brand} •••• ${last4} сохранена безопасно`, 'success');
      return true;
    },
    [showToast, updateState]
  );

  const setPrimaryUserCard = useCallback(
    (id) => {
      updateState((prev) => ({
        ...prev,
        userCards: prev.userCards.map((c) => ({ ...c, primaryFlag: c.id === id })),
      }));
    },
    [updateState]
  );

  const deleteUserCard = useCallback(
    (id) => {
      updateState((prev) => ({
        ...prev,
        userCards: prev.userCards.filter((c) => c.id !== id),
      }));
      showToast('Карта удалена', 'info');
    },
    [showToast, updateState]
  );

  // Admin payout cards CRUD (PAN never stored!)
  const addAdminPayoutCard = useCallback(
    ({ bankName, brand, rawNumber, holderName, expiry, primaryFlag }) => {
      const digits = String(rawNumber || '').replace(/\D/g, '');
      if (digits.length !== 16) {
        showToast('Введите 16 цифр номера карты', 'error');
        return false;
      }
      const last4 = digits.slice(-4);
      const id = `payout_${Date.now()}`;
      updateState((prev) => {
        const base =
          primaryFlag || prev.adminPayoutCards.length === 0
            ? prev.adminPayoutCards.map((c) => ({ ...c, primaryFlag: false }))
            : prev.adminPayoutCards;
        return {
          ...prev,
          adminPayoutCards: [
            {
              id,
              bankName: bankName.trim(),
              brand,
              last4,
              holderName: holderName.trim().toUpperCase(),
              expiry: expiry.trim(),
              primaryFlag: primaryFlag || prev.adminPayoutCards.length === 0,
            },
            ...base,
          ],
        };
      });
      showToast(`Карта вывода (${bankName} •••• ${last4}) сохранена`, 'success');
      return true;
    },
    [showToast, updateState]
  );

  const setPrimaryAdminPayoutCard = useCallback(
    (id) => {
      updateState((prev) => ({
        ...prev,
        adminPayoutCards: prev.adminPayoutCards.map((c) => ({ ...c, primaryFlag: c.id === id })),
      }));
    },
    [updateState]
  );

  const deleteAdminPayoutCard = useCallback(
    (id) => {
      updateState((prev) => ({
        ...prev,
        adminPayoutCards: prev.adminPayoutCards.filter((c) => c.id !== id),
      }));
      showToast('Карта вывода удалена', 'info');
    },
    [showToast, updateState]
  );

  // Orders
  const createOrder = useCallback(
    async (orderInput) => {
      const orderId = `ord_${Date.now()}`;
      const orderNumber = `SM-${String(Math.floor(100000 + Math.random() * 900000))}`;
      const pickupCode =
        orderInput.fulfillmentType === 'PICKUP'
          ? String(Math.floor(1000 + Math.random() * 9000))
          : '';
      const paymentStatus =
        orderInput.paymentMethod === 'ON_RECEIPT' ? 'PENDING_ON_RECEIPT' : 'PENDING_ONLINE';
      const newOrder = {
        id: orderId,
        orderNumber,
        userId: state.currentUser?.uid || 'local_user',
        fulfillmentType: orderInput.fulfillmentType,
        status: 'CONFIRMED',
        recipientName: orderInput.recipientName,
        recipientPhone: orderInput.recipientPhone,
        recipientEmail: orderInput.recipientEmail || '',
        deliveryAddress: orderInput.deliveryAddress || formatAddress(orderInput),
        pickupShowroomId: orderInput.pickupShowroomId || '',
        pickupShowroomName: orderInput.pickupShowroomName || '',
        pickupCode,
        deliverySlot: orderInput.deliverySlot,
        paymentMethod: orderInput.paymentMethod,
        paymentStatus,
        cardLast4: orderInput.cardLast4 || '',
        cardBrand: orderInput.cardBrand || '',
        promoCode: orderInput.promoCode || '',
        subtotalRub: orderInput.subtotalRub,
        discountRub: orderInput.discountRub,
        deliveryFeeRub: orderInput.deliveryFeeRub,
        totalRub: orderInput.totalRub,
        comment: orderInput.comment || '',
        items: orderInput.items,
        createdAt: new Date().toISOString(),
      };

      if (firestoreDb && firebaseUser) {
        try {
          await setDoc(doc(firestoreDb, 'orders', orderId), {
            ...newOrder,
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
        } catch {
          // Оставим заказ в локальном состоянии и сообщим
        }
      }

      updateState((prev) => ({
        ...prev,
        orders: [newOrder, ...prev.orders],
        cart: [],
      }));
      pushNotification(
        `Новый заказ ${orderNumber}`,
        `Сумма: ${newOrder.totalRub.toLocaleString('ru-RU')} ֏`,
        'admin'
      );
      pushNotification(
        `Заказ ${orderNumber} принят`,
        orderInput.fulfillmentType === 'PICKUP'
          ? `Код самовывоза: ${pickupCode}`
          : `Доставка: ${orderInput.deliverySlot}`,
        'user'
      );
      return newOrder;
    },
    [firebaseUser, pushNotification, state.currentUser, updateState]
  );

  const cancelOrder = useCallback(
    (orderId) => {
      updateState((prev) => ({
        ...prev,
        orders: prev.orders.map((o) =>
          o.id === orderId && o.status !== 'DELIVERED' ? { ...o, status: 'CANCELLED' } : o
        ),
      }));
      showToast('Заказ отменён', 'info');
    },
    [showToast, updateState]
  );

  const adminUpdateOrder = useCallback(
    async (orderId, nextStatus, nextPaymentStatus) => {
      const target = state.orders.find((o) => o.id === orderId);
      updateState((prev) => ({
        ...prev,
        orders: prev.orders.map((o) =>
          o.id === orderId
            ? {
                ...o,
                status: nextStatus || o.status,
                paymentStatus: nextPaymentStatus || o.paymentStatus,
              }
            : o
        ),
      }));
      if (target) {
        pushNotification(
          `Статус заказа ${target.orderNumber}`,
          `Новый статус: ${nextStatus || target.status}`,
          'user'
        );
        if (firestoreDb && firebaseUser) {
          try {
            await updateDoc(doc(firestoreDb, 'orders', orderId), {
              status: nextStatus || target.status,
              paymentStatus: nextPaymentStatus || target.paymentStatus,
              updatedAt: serverTimestamp(),
            });
          } catch {
            // ignore
          }
          dispatchOrderPush({
            orderId,
            orderNumber: target.orderNumber,
            userId: target.userId,
            status: nextStatus || target.status,
            statusLabel: nextStatus || target.status,
            pickupCode: target.pickupCode || '',
            baseUrl: state.backendUrl,
          });
        }
      }
      showToast('Статус заказа обновлён', 'success');
    },
    [firebaseUser, pushNotification, showToast, state.backendUrl, state.orders, updateState]
  );

  // Admin Products CRUD
  const saveProduct = useCallback(
    async (product) => {
      const id = product.id || `prod_${Date.now()}`;
      const record = { ...product, id, updatedAt: new Date().toISOString() };
      if (firestoreDb && firebaseUser) {
        try {
          await setDoc(doc(firestoreDb, 'products', id), {
            ...record,
            createdByUid: firebaseUser.uid,
            updatedAt: serverTimestamp(),
            ...(product.id ? {} : { createdAt: serverTimestamp() }),
          }, { merge: true });
        } catch {
          // fallback local
        }
      }
      updateState((prev) => ({
        ...prev,
        products: product.id
          ? prev.products.map((p) => (p.id === id ? record : p))
          : [record, ...prev.products],
      }));
      showToast('Товар сохранён', 'success');
    },
    [firebaseUser, showToast, updateState]
  );

  const deleteProduct = useCallback(
    async (id) => {
      if (firestoreDb && firebaseUser) {
        try {
          await deleteDoc(doc(firestoreDb, 'products', id));
        } catch {
          // ignore
        }
      }
      updateState((prev) => ({ ...prev, products: prev.products.filter((p) => p.id !== id) }));
      showToast('Товар удалён', 'info');
    },
    [firebaseUser, showToast, updateState]
  );

  // Sliders CRUD
  const saveSlider = useCallback(
    (slider) => {
      const id = slider.id || `slide_${Date.now()}`;
      const record = { ...slider, id };
      updateState((prev) => ({
        ...prev,
        sliders: slider.id
          ? prev.sliders.map((s) => (s.id === id ? record : s))
          : [...prev.sliders, record],
      }));
      showToast('Слайд сохранён', 'success');
    },
    [showToast, updateState]
  );

  const deleteSlider = useCallback(
    (id) => {
      updateState((prev) => ({ ...prev, sliders: prev.sliders.filter((s) => s.id !== id) }));
      showToast('Слайд удалён', 'info');
    },
    [showToast, updateState]
  );

  // Store addresses CRUD
  const saveStoreAddress = useCallback(
    (addr) => {
      const id = addr.id || `shop_${Date.now()}`;
      const record = { ...addr, id };
      updateState((prev) => ({
        ...prev,
        storeAddresses: addr.id
          ? prev.storeAddresses.map((s) => (s.id === id ? record : s))
          : [...prev.storeAddresses, record],
      }));
      showToast('Адрес магазина сохранён', 'success');
    },
    [showToast, updateState]
  );

  const deleteStoreAddress = useCallback(
    (id) => {
      updateState((prev) => ({
        ...prev,
        storeAddresses: prev.storeAddresses.filter((s) => s.id !== id),
      }));
      showToast('Адрес магазина удалён', 'info');
    },
    [showToast, updateState]
  );

  // Promo codes CRUD
  const savePromoCode = useCallback(
    (promo) => {
      const clean = String(promo.code || '').trim().toUpperCase();
      if (clean.length < 2) {
        showToast('Код промокода должен быть не короче 2 символов', 'error');
        return;
      }
      const id = promo.id || clean;
      const record = { ...promo, id, code: clean };
      updateState((prev) => ({
        ...prev,
        promoCodes: promo.id
          ? prev.promoCodes.map((p) => (p.id === id ? record : p))
          : [record, ...prev.promoCodes.filter((p) => p.code !== clean)],
      }));
      showToast(`Промокод ${clean} сохранён`, 'success');
    },
    [showToast, updateState]
  );

  const deletePromoCode = useCallback(
    (id) => {
      updateState((prev) => ({
        ...prev,
        promoCodes: prev.promoCodes.filter((p) => p.id !== id),
      }));
      showToast('Промокод удалён', 'info');
    },
    [showToast, updateState]
  );

  // Reviews
  const addReview = useCallback(
    (review) => {
      const record = {
        ...review,
        id: `rev_${Date.now()}`,
        createdAt: new Date().toISOString(),
      };
      updateState((prev) => ({ ...prev, reviews: [record, ...prev.reviews] }));
      showToast('Спасибо! Отзыв опубликован', 'success');
    },
    [showToast, updateState]
  );

  // Support chats
  const sendChatMessage = useCallback(
    async ({ chatId, subject, contextType = 'GENERAL', contextTitle = '', text, senderRole }) => {
      const clean = String(text || '').trim();
      if (!clean) return;
      const now = new Date().toISOString();
      updateState((prev) => {
        const targetId = chatId || `chat_${Date.now()}`;
        const existing = prev.supportChats.find((c) => c.id === targetId);
        const message = {
          id: `msg_${Date.now()}`,
          senderRole,
          senderName:
            senderRole === 'ADMIN'
              ? prev.adminProfile.displayName || 'Администратор'
              : prev.userProfile.displayName || 'Покупатель',
          text: clean,
          createdAt: now,
        };
        const updatedChat = existing
          ? {
              ...existing,
              lastMessage: clean,
              unreadForAdmin: senderRole === 'CUSTOMER',
              unreadForUser: senderRole === 'ADMIN',
              updatedAt: now,
              messages: [...(existing.messages || []), message],
            }
          : {
              id: targetId,
              userName: prev.userProfile.displayName || 'Покупатель',
              subject: subject || 'Обращение в поддержку',
              contextType,
              contextTitle,
              lastMessage: clean,
              unreadForAdmin: senderRole === 'CUSTOMER',
              unreadForUser: senderRole === 'ADMIN',
              updatedAt: now,
              messages: [message],
            };
        return {
          ...prev,
          supportChats: [
            updatedChat,
            ...prev.supportChats.filter((c) => c.id !== targetId),
          ],
        };
      });
      pushNotification(
        senderRole === 'ADMIN' ? 'Ответ от магазина «Стиль Моды»' : 'Новое сообщение клиента',
        clean.slice(0, 90),
        senderRole === 'ADMIN' ? 'user' : 'admin'
      );
      if (firestoreDb && firebaseUser && chatId) {
        try {
          await addDoc(collection(firestoreDb, 'support_chats', chatId, 'messages'), {
            senderId: firebaseUser.uid,
            senderName: senderRole === 'ADMIN' ? 'Администратор' : 'Покупатель',
            senderRole,
            text: clean,
            createdAt: serverTimestamp(),
          });
        } catch {
          // ignore
        }
      }
    },
    [firebaseUser, pushNotification, updateState]
  );

  const sendDeveloperFeedback = useCallback(
    async ({ category, subject, message }) => {
      const record = {
        id: `fb_${Date.now()}`,
        category,
        subject: subject.trim(),
        message: message.trim(),
        adminEmail: state.adminProfile.email || BOOTSTRAPPED_ADMIN_EMAIL,
        appVersion: '11.62.0-web',
        createdAt: new Date().toISOString(),
      };
      if (firestoreDb && firebaseUser) {
        try {
          await addDoc(collection(firestoreDb, 'developer_feedback'), {
            ...record,
            adminUid: firebaseUser.uid,
            adminName: state.adminProfile.displayName || 'Администратор',
            createdAt: serverTimestamp(),
          });
        } catch {
          // ignore
        }
      }
      updateState((prev) => ({
        ...prev,
        developerFeedback: [record, ...prev.developerFeedback],
      }));
      showToast('Обращение отправлено разработчику', 'success');
    },
    [firebaseUser, showToast, state.adminProfile, updateState]
  );

  const markNotificationsRead = useCallback(
    (target) => {
      updateState((prev) => ({
        ...prev,
        notifications: prev.notifications.map((n) =>
          n.target === target ? { ...n, read: true } : n
        ),
      }));
    },
    [updateState]
  );

  const value = useMemo(
    () => ({
      state,
      toast,
      firebaseUser,
      isFirebaseConfigured,
      userLocked,
      adminLocked,
      setUserLocked,
      setAdminLocked,
      pendingCheckoutUrl,
      setPendingCheckoutUrl,
      showToast,
      pushNotification,
      updateState,
      signInGoogle,
      signOut,
      addToCart,
      updateCartQty,
      removeFromCart,
      clearCart,
      toggleFavorite,
      saveUserAddress,
      deleteUserAddress,
      addUserCard,
      setPrimaryUserCard,
      deleteUserCard,
      addAdminPayoutCard,
      setPrimaryAdminPayoutCard,
      deleteAdminPayoutCard,
      createOrder,
      cancelOrder,
      adminUpdateOrder,
      saveProduct,
      deleteProduct,
      saveSlider,
      deleteSlider,
      saveStoreAddress,
      deleteStoreAddress,
      savePromoCode,
      deletePromoCode,
      addReview,
      sendChatMessage,
      sendDeveloperFeedback,
      markNotificationsRead,
    }),
    [
      state,
      toast,
      firebaseUser,
      userLocked,
      adminLocked,
      pendingCheckoutUrl,
      showToast,
      pushNotification,
      updateState,
      signInGoogle,
      signOut,
      addToCart,
      updateCartQty,
      removeFromCart,
      clearCart,
      toggleFavorite,
      saveUserAddress,
      deleteUserAddress,
      addUserCard,
      setPrimaryUserCard,
      deleteUserCard,
      addAdminPayoutCard,
      setPrimaryAdminPayoutCard,
      deleteAdminPayoutCard,
      createOrder,
      cancelOrder,
      adminUpdateOrder,
      saveProduct,
      deleteProduct,
      saveSlider,
      deleteSlider,
      saveStoreAddress,
      deleteStoreAddress,
      savePromoCode,
      deletePromoCode,
      addReview,
      sendChatMessage,
      sendDeveloperFeedback,
      markNotificationsRead,
    ]
  );

  return React.createElement(StoreContext.Provider, { value }, children);
}

export function useStore() {
  const ctx = useContext(StoreContext);
  if (!ctx) throw new Error('useStore must be used inside StoreProvider');
  return ctx;
}
