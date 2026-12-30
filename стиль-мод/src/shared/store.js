import React, {
  createContext,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  useCallback,
} from 'react';
import {
  BOOTSTRAPPED_ADMIN_EMAIL,
  detectCardBrand,
  formatAddress,
} from './constants.js';
import {
  firestoreDb,
  isFirebaseConfigured,
  signInWithGoogleFirebase,
  signInWithGoogleRedirectFirebase,
  consumeGoogleRedirectResult,
  signInWithEmailFirebase,
  registerWithEmailFirebase,
  resendVerificationEmailFirebase,
  resetPasswordFirebase,
  signOutFirebase,
  subscribeFirebaseAuth,
  formatFirebaseError,
} from './firebase.js';
import {
  notifyAdminChatMail,
  notifyRegistrationWelcomeMail,
  requestPasswordResetMail,
} from './mailApi.js';
import {
  buildOrderPayload,
  buildProductPayload,
  buildPromoPayload,
  buildSliderPayload,
  buildStoreAddressPayload,
  buildStoreSettingsPayload,
  hexToFirestoreInt,
  normalizeMaskedCardBrand,
  normalizeOrderDoc,
  normalizeProductDoc,
  normalizeSliderDoc,
  normalizeStoreAddressDoc,
  safeFirestoreId,
  tsToIso,
} from './firestoreAdapters.js';
import {
  collection,
  doc,
  getDoc,
  getDocs,
  onSnapshot,
  setDoc,
  updateDoc,
  deleteDoc,
  addDoc,
  writeBatch,
  serverTimestamp,
  query,
  where,
} from 'firebase/firestore';
import { playNotificationSound } from './sound.js';
import { dispatchOrderPush, requestCardPayout } from './paymentApi.js';

const PREFS_STORAGE_KEY = 'stilmody_web_prefs_v2';

const DEFAULT_PREFS = {
  theme: 'light',
  lang: 'ru',
  backendUrl: '',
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
    biometricMode: 'fingerprint',
    biometricCredentialId: '',
    autoLockMinutes: 5,
  },
  adminSecurity: {
    pinEnabled: false,
    pinHash: '',
    pinLength: 4,
    biometricEnabled: false,
    biometricMode: 'face',
    biometricCredentialId: '',
    autoLockMinutes: 2,
  },
};

const EMPTY_DATA = {
  mode: 'user',
  currentUser: null,
  products: [],
  sliders: [],
  storeSettings: {
    storeName: 'Стиль Моды',
    supportPhone: '',
    supportEmail: '',
    freeDeliveryThresholdRub: 0,
    deliveryFeeRub: 0,
    promoCodeLabel: '',
    globalDiscountPercent: 0,
    promoEnabled: false,
    whatsapp: '',
    viber: '',
    telegram: '',
    facebook: '',
    instagram: '',
    pinterest: '',
    youtube: '',
    linkedin: '',
    tiktok: '',
  },
  storeAddresses: [],
  promoCodes: [],
  userProfile: {
    displayName: '',
    email: '',
    phone: '',
    avatarDataUri: '',
    country: '',
    region: '',
    city: '',
    village: '',
    street: '',
    houseNumber: '',
    houseDrop: '',
    building: '',
    floor: '',
    apartment: '',
    defaultAddress: '',
    preferredShowroomId: '',
  },
  adminProfile: {
    displayName: '',
    firstName: '',
    lastName: '',
    email: '',
    roleTitle: 'Управляющий',
    phone: '',
    branchShowroomId: '',
    avatarDataUri: '',
  },
  userAddresses: [],
  userCards: [],
  adminPayoutCards: [],
  adminPayouts: [],
  favorites: [],
  cart: [],
  orders: [],
  reviews: [],
  supportChats: [],
  developerFeedback: [],
  notifications: [],
};

function loadPrefs() {
  try {
    const raw = localStorage.getItem(PREFS_STORAGE_KEY);
    if (!raw) return DEFAULT_PREFS;
    const parsed = JSON.parse(raw);
    return {
      ...DEFAULT_PREFS,
      theme: parsed.theme === 'dark' ? 'dark' : 'light',
      lang: ['ru', 'hy', 'en'].includes(parsed.lang) ? parsed.lang : 'ru',
      backendUrl: typeof parsed.backendUrl === 'string' ? parsed.backendUrl : '',
      soundPrefs: { ...DEFAULT_PREFS.soundPrefs, ...(parsed.soundPrefs || {}) },
      adminSoundPrefs: { ...DEFAULT_PREFS.adminSoundPrefs, ...(parsed.adminSoundPrefs || {}) },
      userSecurity: { ...DEFAULT_PREFS.userSecurity, ...(parsed.userSecurity || {}) },
      adminSecurity: { ...DEFAULT_PREFS.adminSecurity, ...(parsed.adminSecurity || {}) },
    };
  } catch {
    return DEFAULT_PREFS;
  }
}

const ADMIN_SEEN_ORDERS_KEY = 'stilmody_admin_seen_orders_v1';

function loadAdminSeenOrders() {
  try {
    const raw = localStorage.getItem(ADMIN_SEEN_ORDERS_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed.filter((x) => typeof x === 'string').slice(0, 500) : [];
  } catch {
    return [];
  }
}

const StoreContext = createContext(null);

export function StoreProvider({ children }) {
  const [state, setState] = useState(() => ({ ...EMPTY_DATA, ...loadPrefs() }));
  const [toast, setToast] = useState(null);
  const [firebaseUser, setFirebaseUser] = useState(null);
  const [authLoading, setAuthLoading] = useState(isFirebaseConfigured);
  const [dataLoading, setDataLoading] = useState(false);
  const [catalogRequiresAuth, setCatalogRequiresAuth] = useState(false);
  const [isAdminUser, setIsAdminUser] = useState(false);
  const [authModalOpen, setAuthModalOpen] = useState(false);
  const [userLocked, setUserLocked] = useState(false);
  const [adminLocked, setAdminLocked] = useState(false);
  const [pendingCheckoutUrl, setPendingCheckoutUrl] = useState('');
  const [activeChatMessages, setActiveChatMessages] = useState({});
  const [productReviewsMap, setProductReviewsMap] = useState({});
  const [adminSeenOrderIds, setAdminSeenOrderIds] = useState(() => loadAdminSeenOrders());
  const lastAuthUidRef = useRef(null);
  const ordersInitRef = useRef(false);
  const knownOrderIdsRef = useRef(new Set());
  const chatsInitRef = useRef(false);
  const knownChatAlertsRef = useRef(new Map());

  useEffect(() => {
    try {
      localStorage.setItem(ADMIN_SEEN_ORDERS_KEY, JSON.stringify(adminSeenOrderIds.slice(0, 500)));
    } catch {
      // ignore quota
    }
  }, [adminSeenOrderIds]);

  // Persist ONLY client UI preferences (never mock/fake store data)
  useEffect(() => {
    try {
      const prefs = {
        theme: state.theme,
        lang: state.lang,
        backendUrl: state.backendUrl,
        soundPrefs: state.soundPrefs,
        adminSoundPrefs: state.adminSoundPrefs,
        userSecurity: state.userSecurity,
        adminSecurity: state.adminSecurity,
      };
      localStorage.setItem(PREFS_STORAGE_KEY, JSON.stringify(prefs));
    } catch {
      // ignore quota
    }
  }, [
    state.theme,
    state.lang,
    state.backendUrl,
    state.soundPrefs,
    state.adminSoundPrefs,
    state.userSecurity,
    state.adminSecurity,
  ]);

  // Apply light/dark theme attribute
  useEffect(() => {
    document.documentElement.setAttribute('data-theme', state.theme);
  }, [state.theme]);

  // Lock screen on initial load if PIN/biometrics enabled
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
    const id = Date.now() + Math.random();
    setToast({ id, message, tone });
    setTimeout(() => {
      setToast((curr) => (curr && curr.id === id ? null : curr));
    }, 4200);
  }, []);

  const pushNotification = useCallback((title, body, target = 'user', meta = null) => {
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
            kind: meta?.kind || '',
            refId: meta?.refId || '',
          },
          ...prev.notifications,
        ].slice(0, 60),
      };
    });
  }, []);

  const updateState = useCallback((patchFn) => {
    setState((prev) => (typeof patchFn === 'function' ? patchFn(prev) : { ...prev, ...patchFn }));
  }, []);

  const openAuthModal = useCallback(() => setAuthModalOpen(true), []);
  const closeAuthModal = useCallback(() => setAuthModalOpen(false), []);

  // Subscribe to Firebase Auth & check admin privileges
  useEffect(() => {
    if (!isFirebaseConfigured) {
      setAuthLoading(false);
      return undefined;
    }
    consumeGoogleRedirectResult()
      .then((redirectUser) => {
        if (redirectUser) {
          setAuthModalOpen(false);
          showToast(`Вход выполнен: ${redirectUser.email}`, 'success');
        }
      })
      .catch((err) => {
        showToast(formatFirebaseError(err), 'error');
      });
    return subscribeFirebaseAuth(async (user) => {
      setFirebaseUser(user);
      if (!user) {
        lastAuthUidRef.current = null;
        setIsAdminUser(false);
        setAuthLoading(false);
        setDataLoading(false);
        setActiveChatMessages({});
        setProductReviewsMap({});
        setState((prev) => ({
          ...EMPTY_DATA,
          products: prev.products.filter((p) => p.published !== false),
          sliders: prev.sliders.filter((s) => s.published !== false),
          storeSettings: prev.storeSettings,
          storeAddresses: prev.storeAddresses,
          theme: prev.theme,
          lang: prev.lang,
          backendUrl: prev.backendUrl,
          soundPrefs: prev.soundPrefs,
          adminSoundPrefs: prev.adminSoundPrefs,
          userSecurity: prev.userSecurity,
          adminSecurity: prev.adminSecurity,
        }));
        return;
      }

      const emailLower = (user.email || '').toLowerCase();
      let adminFlag = emailLower === BOOTSTRAPPED_ADMIN_EMAIL.toLowerCase() && Boolean(user.emailVerified);
      if (firestoreDb && !adminFlag) {
        try {
          const adminSnap = await getDoc(doc(firestoreDb, 'admins', user.uid));
          if (adminSnap.exists()) adminFlag = true;
        } catch {
          // Non-admin cannot read admins/{uid} unless owner — ignore
        }
      }
      setIsAdminUser(adminFlag);

      // Ensure users/{uid} profile document exists (matches Android StoreRepository.ensureProfileInitialized)
      if (firestoreDb) {
        try {
          const uRef = doc(firestoreDb, 'users', user.uid);
          const uSnap = await getDoc(uRef);
          if (!uSnap.exists()) {
            const safeName = (user.displayName || user.email?.split('@')[0] || 'Покупатель').trim().slice(0, 80);
            await setDoc(uRef, {
              userId: user.uid,
              displayName: safeName,
              email: (user.email || '').trim().slice(0, 120),
              phone: '',
              avatarDataUri: '',
              country: '',
              region: '',
              city: '',
              village: '',
              street: '',
              houseNumber: '',
              houseDrop: '',
              building: '',
              floor: '',
              apartment: '',
              defaultAddress: '',
              preferredShowroomId: '',
              createdAt: serverTimestamp(),
              updatedAt: serverTimestamp(),
            });
          }
        } catch (err) {
          console.warn('User profile init skipped:', err?.message || err);
        }
      }

      const isNewSession = lastAuthUidRef.current !== user.uid;
      lastAuthUidRef.current = user.uid;

      setState((prev) => ({
        ...prev,
        mode: isNewSession ? (adminFlag ? 'admin' : 'user') : prev.mode,
        currentUser: {
          uid: user.uid,
          email: user.email || '',
          emailVerified: Boolean(user.emailVerified),
          displayName: user.displayName || user.email?.split('@')[0] || 'Покупатель',
          photoURL: user.photoURL || '',
          isAdmin: adminFlag,
        },
        userProfile: {
          ...prev.userProfile,
          displayName: user.displayName || prev.userProfile.displayName,
          email: user.email || prev.userProfile.email,
        },
      }));
      setAuthLoading(false);
    });
  }, []);

  // Ensure non-admins cannot stay in admin mode
  useEffect(() => {
    if (!isAdminUser && state.mode === 'admin') {
      setState((prev) => ({ ...prev, mode: 'user' }));
    }
  }, [isAdminUser, state.mode]);

  // Live public storefront attempt when signed out (silent fallback if rules require isSignedIn)
  useEffect(() => {
    if (!firestoreDb || firebaseUser) return undefined;
    setDataLoading(true);
    setCatalogRequiresAuth(false);
    const unsubs = [];
    const onPublicErr = (err) => {
      setDataLoading(false);
      if (err?.code === 'permission-denied') {
        setCatalogRequiresAuth(true);
      }
    };
    unsubs.push(
      onSnapshot(
        query(collection(firestoreDb, 'products'), where('published', '==', true)),
        (snap) => {
          const list = snap.docs
            .map((d) => normalizeProductDoc(d.id, d.data()))
            .sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''));
          setState((p) => ({ ...p, products: list }));
          setCatalogRequiresAuth(false);
          setDataLoading(false);
        },
        onPublicErr
      )
    );
    unsubs.push(
      onSnapshot(
        query(collection(firestoreDb, 'sliders'), where('published', '==', true)),
        (snap) => {
          const list = snap.docs
            .map((d) => normalizeSliderDoc(d.id, d.data()))
            .sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
          setState((p) => ({ ...p, sliders: list }));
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
          setState((p) => ({
            ...p,
            storeAddresses: snap.docs.map((d) => normalizeStoreAddressDoc(d.id, d.data())),
          }));
        },
        () => {}
      )
    );
    return () => unsubs.forEach((fn) => fn());
  }, [firebaseUser]);

  // Live Firestore subscriptions matching firestore.rules EXACTLY
  useEffect(() => {
    if (!firestoreDb || !firebaseUser) return undefined;
    const uid = firebaseUser.uid;
    setDataLoading(true);
    setCatalogRequiresAuth(false);
    ordersInitRef.current = false;
    knownOrderIdsRef.current = new Set();
    chatsInitRef.current = false;
    knownChatAlertsRef.current = new Map();
    const unsubs = [];
    const onErr = (label) => (err) => {
      console.error(`Firestore [${label}] error:`, err?.code, err?.message);
      if (err?.code === 'permission-denied') {
        showToast(`Нет доступа к ${label} (${err.code})`, 'error');
      }
    };

    // 1. Products (Admin reads all; customer reads published only)
    const prodQuery = isAdminUser
      ? collection(firestoreDb, 'products')
      : query(collection(firestoreDb, 'products'), where('published', '==', true));
    unsubs.push(
      onSnapshot(
        prodQuery,
        (snap) => {
          const list = snap.docs
            .map((d) => normalizeProductDoc(d.id, d.data()))
            .sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''));
          setState((p) => ({ ...p, products: list }));
          setDataLoading(false);
        },
        (err) => {
          setDataLoading(false);
          onErr('products')(err);
        }
      )
    );

    // 2. Hero sliders (Admin reads all; customer reads published only!)
    const sliderQuery = isAdminUser
      ? collection(firestoreDb, 'sliders')
      : query(collection(firestoreDb, 'sliders'), where('published', '==', true));
    unsubs.push(
      onSnapshot(
        sliderQuery,
        (snap) => {
          const list = snap.docs
            .map((d) => normalizeSliderDoc(d.id, d.data()))
            .sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0));
          setState((p) => ({ ...p, sliders: list }));
        },
        onErr('sliders')
      )
    );

    // 3. Orders (Admin reads all; customer reads own only!)
    const ordersQuery = isAdminUser
      ? collection(firestoreDb, 'orders')
      : query(collection(firestoreDb, 'orders'), where('userId', '==', uid));
    unsubs.push(
      onSnapshot(
        ordersQuery,
        (snap) => {
          const list = snap.docs
            .map((d) => normalizeOrderDoc(d.id, d.data()))
            .sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''));

          if (isAdminUser) {
            if (!ordersInitRef.current) {
              ordersInitRef.current = true;
              knownOrderIdsRef.current = new Set(list.map((o) => o.id));
            } else {
              list.forEach((order) => {
                if (!knownOrderIdsRef.current.has(order.id)) {
                  knownOrderIdsRef.current.add(order.id);
                  pushNotification(
                    `Новый заказ ${order.orderNumber || ''}`.trim(),
                    `${order.recipientName || 'Покупатель'} · ${Number(order.totalRub || 0).toLocaleString('ru-RU')} ֏`,
                    'admin',
                    { kind: 'order', refId: order.id }
                  );
                }
              });
            }
          }
          setState((p) => ({ ...p, orders: list }));
        },
        onErr('orders')
      )
    );

    // 4. Store settings
    unsubs.push(
      onSnapshot(
        doc(firestoreDb, 'store_settings', 'main'),
        (snap) => {
          if (snap.exists()) {
            setState((p) => ({ ...p, storeSettings: { ...p.storeSettings, ...snap.data() } }));
          }
        },
        onErr('store_settings')
      )
    );

    // 5. Store addresses
    unsubs.push(
      onSnapshot(
        collection(firestoreDb, 'store_addresses'),
        (snap) => {
          const list = snap.docs.map((d) => normalizeStoreAddressDoc(d.id, d.data()));
          setState((p) => ({ ...p, storeAddresses: list }));
        },
        onErr('store_addresses')
      )
    );

    // 6. Promo codes
    const promoQuery = isAdminUser
      ? collection(firestoreDb, 'promo_codes')
      : query(collection(firestoreDb, 'promo_codes'), where('active', '==', true));
    unsubs.push(
      onSnapshot(
        promoQuery,
        (snap) => {
          const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
          setState((p) => ({ ...p, promoCodes: list }));
        },
        onErr('promo_codes')
      )
    );

    // 7. User profile
    unsubs.push(
      onSnapshot(
        doc(firestoreDb, 'users', uid),
        (snap) => {
          if (snap.exists()) {
            const d = snap.data();
            setState((p) => ({
              ...p,
              userProfile: {
                ...p.userProfile,
                ...d,
                createdAt: tsToIso(d.createdAt),
                updatedAt: tsToIso(d.updatedAt),
              },
            }));
          }
        },
        onErr('users/profile')
      )
    );

    // 8. User saved addresses
    unsubs.push(
      onSnapshot(
        collection(firestoreDb, 'users', uid, 'addresses'),
        (snap) => {
          const list = snap.docs.map((d) => ({
            id: d.id,
            ...d.data(),
            updatedAt: tsToIso(d.data().updatedAt),
          }));
          list.sort((a, b) => Number(b.primaryFlag) - Number(a.primaryFlag));
          setState((p) => ({ ...p, userAddresses: list }));
        },
        onErr('users/addresses')
      )
    );

    // 9. User masked cards
    unsubs.push(
      onSnapshot(
        collection(firestoreDb, 'users', uid, 'cards'),
        (snap) => {
          const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
          list.sort((a, b) => Number(b.primaryFlag) - Number(a.primaryFlag));
          setState((p) => ({ ...p, userCards: list }));
        },
        onErr('users/cards')
      )
    );

    // 10. User shopping cart (synced across Web & Android!)
    unsubs.push(
      onSnapshot(
        collection(firestoreDb, 'users', uid, 'cart'),
        (snap) => {
          const list = snap.docs.map((d) => ({
            id: d.id,
            ...d.data(),
            quantity: Number(d.data().quantity || 1),
            unitPriceRub: Number(d.data().unitPriceRub || 0),
          }));
          setState((p) => ({ ...p, cart: list }));
        },
        onErr('users/cart')
      )
    );

    // 11. User favorites (synced across Web & Android!)
    unsubs.push(
      onSnapshot(
        collection(firestoreDb, 'users', uid, 'favorites'),
        (snap) => {
          const ids = snap.docs.map((d) => d.data().productId || d.id);
          setState((p) => ({ ...p, favorites: ids }));
        },
        onErr('users/favorites')
      )
    );

    // 12. Support chats
    const chatsQuery = isAdminUser
      ? collection(firestoreDb, 'support_chats')
      : query(collection(firestoreDb, 'support_chats'), where('userId', '==', uid));
    unsubs.push(
      onSnapshot(
        chatsQuery,
        (snap) => {
          const list = snap.docs
            .map((d) => ({
              id: d.id,
              ...d.data(),
              updatedAt: tsToIso(d.data().updatedAt),
              createdAt: tsToIso(d.data().createdAt),
            }))
            .sort((a, b) => (b.updatedAt || '').localeCompare(a.updatedAt || ''));

          if (isAdminUser) {
            if (!chatsInitRef.current) {
              chatsInitRef.current = true;
              const nextMap = new Map();
              list.forEach((c) => nextMap.set(c.id, `${c.updatedAt || ''}|${c.lastMessage || ''}|${Boolean(c.unreadForAdmin)}`));
              knownChatAlertsRef.current = nextMap;
            } else {
              list.forEach((chat) => {
                const sig = `${chat.updatedAt || ''}|${chat.lastMessage || ''}|${Boolean(chat.unreadForAdmin)}`;
                const prevSig = knownChatAlertsRef.current.get(chat.id);
                if (sig !== prevSig) {
                  knownChatAlertsRef.current.set(chat.id, sig);
                  if (chat.unreadForAdmin) {
                    pushNotification(
                      `Сообщение от ${chat.userName || 'клиента'}`,
                      String(chat.lastMessage || chat.subject || 'Новое обращение').slice(0, 120),
                      'admin',
                      { kind: 'chat', refId: chat.id }
                    );
                  }
                }
              });
            }
          }
          setState((p) => ({ ...p, supportChats: list }));
        },
        onErr('support_chats')
      )
    );

    // 13. Admin-only collections
    if (isAdminUser) {
      unsubs.push(
        onSnapshot(
          doc(firestoreDb, 'admins', uid),
          (snap) => {
            if (snap.exists()) {
              setState((p) => ({ ...p, adminProfile: { ...p.adminProfile, ...snap.data() } }));
            }
          },
          () => {}
        )
      );
      unsubs.push(
        onSnapshot(
          collection(firestoreDb, 'admins', uid, 'payoutCards'),
          (snap) => {
            const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
            list.sort((a, b) => Number(b.primaryFlag) - Number(a.primaryFlag));
            setState((p) => ({ ...p, adminPayoutCards: list }));
          },
          onErr('admins/payoutCards')
        )
      );
      unsubs.push(
        onSnapshot(
          collection(firestoreDb, 'admins', uid, 'payouts'),
          (snap) => {
            const list = snap.docs
              .map((d) => ({
                id: d.id,
                ...d.data(),
                amountAmd: Number(d.data().amountAmd || 0),
                createdAt: tsToIso(d.data().createdAt),
                updatedAt: tsToIso(d.data().updatedAt),
              }))
              .sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''));
            setState((p) => ({ ...p, adminPayouts: list }));
          },
          onErr('admins/payouts')
        )
      );
      unsubs.push(
        onSnapshot(
          collection(firestoreDb, 'developer_feedback'),
          (snap) => {
            const list = snap.docs
              .map((d) => ({ id: d.id, ...d.data(), createdAt: tsToIso(d.data().createdAt) }))
              .sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''));
            setState((p) => ({ ...p, developerFeedback: list }));
          },
          () => {}
        )
      );
    }

    return () => unsubs.forEach((fn) => fn());
  }, [firebaseUser, isAdminUser, showToast]);

  // Require authentication helper
  const requireAuth = useCallback(() => {
    if (!firebaseUser) {
      setAuthModalOpen(true);
      showToast('Сначала войдите в аккаунт через Firebase', 'warning');
      return null;
    }
    return firebaseUser;
  }, [firebaseUser, showToast]);

  // Auth methods
  const signInGoogle = useCallback(async () => {
    try {
      const user = await signInWithGoogleFirebase();
      setAuthModalOpen(false);
      showToast(`Вход выполнен: ${user.email}`, 'success');
      return { ok: true, user };
    } catch (err) {
      const msg = formatFirebaseError(err);
      showToast(msg, 'error');
      return { ok: false, error: msg, code: err?.code || '' };
    }
  }, [showToast]);

  const signInGoogleRedirect = useCallback(async () => {
    try {
      await signInWithGoogleRedirectFirebase();
      return { ok: true };
    } catch (err) {
      const msg = formatFirebaseError(err);
      showToast(msg, 'error');
      return { ok: false, error: msg, code: err?.code || '' };
    }
  }, [showToast]);

  const resendVerificationEmail = useCallback(async () => {
    try {
      await resendVerificationEmailFirebase();
      showToast('Письмо подтверждения отправлено на ваш email', 'success');
      return { ok: true };
    } catch (err) {
      const msg = formatFirebaseError(err);
      showToast(msg, 'error');
      return { ok: false, error: msg };
    }
  }, [showToast]);

  const signInEmail = useCallback(
    async (email, password) => {
      try {
        const user = await signInWithEmailFirebase(email, password);
        setAuthModalOpen(false);
        showToast(`Вход выполнен: ${user.email}`, 'success');
        return { ok: true, user };
      } catch (err) {
        const msg = formatFirebaseError(err);
        showToast(msg, 'error');
        return { ok: false, error: msg };
      }
    },
    [showToast]
  );

  const registerEmail = useCallback(
    async (email, password, displayName) => {
      try {
        const user = await registerWithEmailFirebase(email, password, displayName);
        setAuthModalOpen(false);
        void notifyRegistrationWelcomeMail({
          displayName: displayName || user.displayName || '',
          baseUrl: state.storeSettings?.paymentApiBaseUrl,
        });
        showToast(`Аккаунт создан: ${user.email}`, 'success');
        return { ok: true, user };
      } catch (err) {
        const msg = formatFirebaseError(err);
        showToast(msg, 'error');
        return { ok: false, error: msg };
      }
    },
    [showToast, state.storeSettings?.paymentApiBaseUrl]
  );

  const resetPassword = useCallback(
    async (email) => {
      try {
        const smtpRes = await requestPasswordResetMail({
          email,
          baseUrl: state.storeSettings?.paymentApiBaseUrl,
        });
        if (!smtpRes.ok) {
          await resetPasswordFirebase(email);
        }
        showToast('Письмо для сброса пароля отправлено на email', 'success');
        return { ok: true };
      } catch (err) {
        const msg = formatFirebaseError(err);
        showToast(msg, 'error');
        return { ok: false, error: msg };
      }
    },
    [showToast, state.storeSettings?.paymentApiBaseUrl]
  );

  const signOut = useCallback(async () => {
    await signOutFirebase();
    showToast('Вы вышли из аккаунта', 'info');
  }, [showToast]);

  // Cart (persisted directly in Firestore users/{uid}/cart)
  const addToCart = useCallback(
    async (product, quantity = 1, selectedFinish, selectedFinishHex) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return false;
      const finish = String(selectedFinish || product.finishName || 'Стандарт').trim().slice(0, 60);
      const finishHexInt = hexToFirestoreInt(selectedFinishHex ?? product.finishHexInt ?? product.finishHex, '#EAE4D8');
      const safeProdId = safeFirestoreId(product.id, 'prod').slice(0, 64);
      const safeFinishId = safeFirestoreId(finish, 'std').slice(0, 40);
      const cartItemId = `${safeProdId}_${safeFinishId}`.slice(0, 120);
      try {
        const ref = doc(firestoreDb, 'users', user.uid, 'cart', cartItemId);
        const snap = await getDoc(ref);
        if (snap.exists()) {
          const nextQty = Math.min(50, Math.max(1, Number(snap.data().quantity || 1) + Number(quantity || 1)));
          await updateDoc(ref, {
            quantity: nextQty,
            selectedFinish: finish,
            selectedFinishHex: finishHexInt,
            updatedAt: serverTimestamp(),
          });
        } else {
          await setDoc(ref, {
            productId: safeProdId,
            title: String(product.title || 'Товар').slice(0, 120),
            article: String(product.article || '').slice(0, 40),
            category: String(product.category || 'LOUNGE_HALL').slice(0, 40),
            selectedFinish: finish,
            selectedFinishHex: finishHexInt,
            unitPriceRub: Math.max(1, Math.trunc(Number(product.priceRub || 1))),
            quantity: Math.min(50, Math.max(1, Math.trunc(Number(quantity || 1)))),
            imageKey: String(product.imageKey || product.category || 'sofa').slice(0, 64),
            createdAt: serverTimestamp(),
            updatedAt: serverTimestamp(),
          });
        }
        showToast(`Добавлено в корзину: ${product.title}`, 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [requireAuth, showToast]
  );

  const updateCartQty = useCallback(
    async (cartId, delta) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return;
      const item = state.cart.find((c) => c.id === cartId);
      if (!item) return;
      const next = Number(item.quantity || 1) + delta;
      try {
        const ref = doc(firestoreDb, 'users', user.uid, 'cart', cartId);
        if (next <= 0) {
          await deleteDoc(ref);
        } else {
          await updateDoc(ref, {
            quantity: Math.min(50, Math.trunc(next)),
            updatedAt: serverTimestamp(),
          });
        }
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [requireAuth, showToast, state.cart]
  );

  const removeFromCart = useCallback(
    async (cartId) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return;
      try {
        await deleteDoc(doc(firestoreDb, 'users', user.uid, 'cart', cartId));
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [requireAuth, showToast]
  );

  const clearCart = useCallback(async () => {
    const user = requireAuth();
    if (!user || !firestoreDb) return;
    try {
      const snap = await getDocs(collection(firestoreDb, 'users', user.uid, 'cart'));
      const batch = writeBatch(firestoreDb);
      snap.docs.forEach((d) => batch.delete(d.ref));
      await batch.commit();
    } catch (err) {
      showToast(formatFirebaseError(err), 'error');
    }
  }, [requireAuth, showToast]);

  // Favorites (Firestore users/{uid}/favorites)
  const toggleFavorite = useCallback(
    async (productId) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return;
      const safeId = safeFirestoreId(productId, 'prod').slice(0, 64);
      const exists = state.favorites.includes(productId) || state.favorites.includes(safeId);
      try {
        const ref = doc(firestoreDb, 'users', user.uid, 'favorites', safeId);
        if (exists) {
          await deleteDoc(ref);
        } else {
          await setDoc(ref, { productId: safeId, createdAt: serverTimestamp() });
        }
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [requireAuth, showToast, state.favorites]
  );

  // User profile save
  const saveUserProfile = useCallback(
    async (profile) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return false;
      const cleanName = String(profile.displayName || '').trim().slice(0, 80);
      if (!cleanName) {
        showToast('Введите имя (1–80 символов)', 'error');
        return false;
      }
      try {
        const ref = doc(firestoreDb, 'users', user.uid);
        const snap = await getDoc(ref);
        const fields = {
          displayName: cleanName,
          phone: String(profile.phone || '').trim().slice(0, 30),
          country: String(profile.country || '').trim().slice(0, 60),
          region: String(profile.region || '').trim().slice(0, 80),
          city: String(profile.city || '').trim().slice(0, 60),
          village: String(profile.village || '').trim().slice(0, 60),
          street: String(profile.street || '').trim().slice(0, 120),
          houseNumber: String(profile.houseNumber || '').trim().slice(0, 32),
          houseDrop: String(profile.houseDrop || '').trim().slice(0, 24),
          building: String(profile.building || '').trim().slice(0, 32),
          floor: String(profile.floor || '').trim().slice(0, 16),
          apartment: String(profile.apartment || '').trim().slice(0, 24),
          defaultAddress: (formatAddress(profile) || String(profile.defaultAddress || '')).slice(0, 260),
          preferredShowroomId: String(profile.preferredShowroomId || '').slice(0, 64),
          updatedAt: serverTimestamp(),
        };
        if (snap.exists()) {
          await updateDoc(ref, fields);
        } else {
          await setDoc(ref, {
            ...fields,
            userId: user.uid,
            email: (user.email || '').slice(0, 120),
            avatarDataUri: '',
            createdAt: serverTimestamp(),
          });
        }
        showToast('Личные данные сохранены в Firebase', 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [requireAuth, showToast]
  );

  // User addresses CRUD (Firestore users/{uid}/addresses)
  const saveUserAddress = useCallback(
    async (addr) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return false;
      const cleanLabel = String(addr.label || '').trim().slice(0, 40);
      const cleanCity = String(addr.city || '').trim().slice(0, 60);
      const cleanVillage = String(addr.village || '').trim().slice(0, 60);
      const cleanStreet = String(addr.street || '').trim().slice(0, 160);
      if (!cleanLabel || (!cleanCity && !cleanVillage) || !cleanStreet) {
        showToast('Заполните название, город/село и улицу', 'error');
        return false;
      }
      try {
        const colRef = collection(firestoreDb, 'users', user.uid, 'addresses');
        const batch = writeBatch(firestoreDb);
        if (addr.primaryFlag) {
          const existing = await getDocs(colRef);
          existing.docs.forEach((d) => {
            if (d.id !== addr.id && d.data().primaryFlag) {
              batch.update(d.ref, { primaryFlag: false, updatedAt: serverTimestamp() });
            }
          });
        }
        const docRef = addr.id ? doc(colRef, addr.id) : doc(colRef);
        const payload = {
          label: cleanLabel,
          country: String(addr.country || 'Армения').trim().slice(0, 60),
          region: String(addr.region || '').trim().slice(0, 80),
          city: cleanCity,
          village: cleanVillage,
          street: cleanStreet,
          houseNumber: String(addr.houseNumber || '').trim().slice(0, 32),
          houseDrop: String(addr.houseDrop || '').trim().slice(0, 24),
          building: String(addr.building || '').trim().slice(0, 32),
          floor: String(addr.floor || '').trim().slice(0, 16),
          apartment: String(addr.apartment || '').trim().slice(0, 30),
          entranceNote: String(addr.entranceNote || '').trim().slice(0, 160),
          primaryFlag: Boolean(addr.primaryFlag),
          updatedAt: serverTimestamp(),
        };
        if (addr.id) {
          batch.update(docRef, payload);
        } else {
          batch.set(docRef, { ...payload, createdAt: serverTimestamp() });
        }
        await batch.commit();
        showToast('Адрес доставки сохранён в Firebase', 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [requireAuth, showToast]
  );

  const deleteUserAddress = useCallback(
    async (id) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return;
      try {
        await deleteDoc(doc(firestoreDb, 'users', user.uid, 'addresses', id));
        showToast('Адрес удалён', 'info');
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [requireAuth, showToast]
  );

  // User masked cards CRUD (Firestore users/{uid}/cards — NEVER stores PAN/CVV)
  const addUserCard = useCallback(
    async ({ rawNumber, expiry, holderName, primaryFlag }) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return false;
      const digits = String(rawNumber || '').replace(/\D/g, '');
      if (digits.length !== 16) {
        showToast('Введите корректный 16-значный номер карты', 'error');
        return false;
      }
      const cleanExpiry = String(expiry || '').trim();
      if (!/^(0[1-9]|1[0-2])\/[0-9]{2}$/.test(cleanExpiry)) {
        showToast('Укажите срок действия в формате ММ/ГГ', 'error');
        return false;
      }
      const cleanHolder = String(holderName || '').trim().toUpperCase().slice(0, 60);
      if (cleanHolder.length < 2) {
        showToast('Укажите имя владельца карты', 'error');
        return false;
      }
      const brand = normalizeMaskedCardBrand(detectCardBrand(digits), digits);
      const last4 = digits.slice(-4);
      try {
        const colRef = collection(firestoreDb, 'users', user.uid, 'cards');
        const batch = writeBatch(firestoreDb);
        const makePrimary = Boolean(primaryFlag || state.userCards.length === 0);
        if (makePrimary) {
          const existing = await getDocs(colRef);
          existing.docs.forEach((d) => {
            if (d.data().primaryFlag) batch.update(d.ref, { primaryFlag: false, updatedAt: serverTimestamp() });
          });
        }
        batch.set(doc(colRef), {
          brand,
          last4,
          expiry: cleanExpiry,
          holderName: cleanHolder,
          primaryFlag: makePrimary,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
        await batch.commit();
        showToast(`Карта ${brand} •••• ${last4} сохранена`, 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [requireAuth, showToast, state.userCards.length]
  );

  const setPrimaryUserCard = useCallback(
    async (id) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return;
      try {
        const colRef = collection(firestoreDb, 'users', user.uid, 'cards');
        const existing = await getDocs(colRef);
        const batch = writeBatch(firestoreDb);
        existing.docs.forEach((d) => {
          batch.update(d.ref, { primaryFlag: d.id === id, updatedAt: serverTimestamp() });
        });
        await batch.commit();
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [requireAuth, showToast]
  );

  const deleteUserCard = useCallback(
    async (id) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return;
      try {
        await deleteDoc(doc(firestoreDb, 'users', user.uid, 'cards', id));
        showToast('Карта удалена', 'info');
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [requireAuth, showToast]
  );

  // Orders — exact match with Android StoreRepository.placeOrder + batch cart clear!
  const createOrder = useCallback(
    async (orderInput) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return { ok: false, error: 'Требуется вход' };
      const orderNumber = `SM-${String(Math.floor(100000 + Math.random() * 900000))}`;
      const pickupCode =
        orderInput.fulfillmentType === 'PICKUP'
          ? String(Math.floor(1000 + Math.random() * 9000))
          : '';
      const paymentStatus =
        orderInput.paymentMethod === 'ON_RECEIPT' ? 'PENDING_ON_RECEIPT' : 'PENDING_ONLINE';
      const orderRef = doc(collection(firestoreDb, 'orders'));
      const payload = buildOrderPayload(orderInput, user.uid, orderNumber, pickupCode, paymentStatus);

      try {
        const batch = writeBatch(firestoreDb);
        batch.set(orderRef, payload);
        state.cart.forEach((cartItem) => {
          if (cartItem.id) {
            batch.delete(doc(firestoreDb, 'users', user.uid, 'cart', cartItem.id));
          }
        });
        await batch.commit();

        const created = {
          id: orderRef.id,
          ...payload,
          createdAt: new Date().toISOString(),
        };
        pushNotification(
          `Заказ ${orderNumber} принят`,
          orderInput.fulfillmentType === 'PICKUP'
            ? `Код самовывоза: ${pickupCode}`
            : `Доставка: ${orderInput.deliverySlot}`,
          'user'
        );
        return { ok: true, order: created };
      } catch (err) {
        const msg = formatFirebaseError(err);
        showToast(msg, 'error');
        return { ok: false, error: msg };
      }
    },
    [pushNotification, requireAuth, showToast, state.cart]
  );

  const cancelOrder = useCallback(
    async (orderId) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return;
      try {
        await updateDoc(doc(firestoreDb, 'orders', orderId), {
          status: 'CANCELLED',
          updatedAt: serverTimestamp(),
        });
        showToast('Заказ отменён', 'info');
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [requireAuth, showToast]
  );

  const markAdminOrderSeen = useCallback((orderId) => {
    if (!orderId) return;
    setAdminSeenOrderIds((prev) => (prev.includes(orderId) ? prev : [orderId, ...prev].slice(0, 500)));
  }, []);

  const markAllAdminOrdersSeen = useCallback(() => {
    setAdminSeenOrderIds((prev) => {
      const merged = new Set([...prev, ...state.orders.map((o) => o.id)]);
      return Array.from(merged).slice(0, 500);
    });
  }, [state.orders]);

  const adminUpdateOrder = useCallback(
    async (orderId, nextStatus, nextPaymentStatus) => {
      if (!isAdminUser || !firestoreDb) {
        showToast('Недостаточно прав администратора', 'error');
        return;
      }
      const target = state.orders.find((o) => o.id === orderId);
      try {
        const status = nextStatus || target?.status || 'CONFIRMED';
        const paymentStatus = nextPaymentStatus || target?.paymentStatus || 'PENDING_ON_RECEIPT';
        await updateDoc(doc(firestoreDb, 'orders', orderId), {
          status,
          paymentStatus,
          updatedAt: serverTimestamp(),
        });
        markAdminOrderSeen(orderId);
        if (target) {
          dispatchOrderPush({
            orderId,
            orderNumber: target.orderNumber,
            userId: target.userId,
            status,
            statusLabel: status,
            pickupCode: target.pickupCode || '',
            baseUrl: state.backendUrl,
          });
        }
        showToast('Статус заказа обновлён в Firebase', 'success');
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [isAdminUser, markAdminOrderSeen, showToast, state.backendUrl, state.orders]
  );

  const adminDeleteOrder = useCallback(
    async (orderId) => {
      if (!isAdminUser || !firestoreDb) {
        showToast('Недостаточно прав администратора', 'error');
        return false;
      }
      try {
        await deleteDoc(doc(firestoreDb, 'orders', orderId));
        setAdminSeenOrderIds((prev) => prev.filter((id) => id !== orderId));
        knownOrderIdsRef.current.delete(orderId);
        showToast('Заказ удалён', 'info');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, showToast]
  );

  // Admin Products CRUD (100% Firestore — instantly visible on Android!)
  const saveProduct = useCallback(
    async (product) => {
      const user = requireAuth();
      if (!user || !firestoreDb || !isAdminUser) {
        showToast('Только администратор может изменять товары', 'error');
        return false;
      }
      const isNew = !product.id;
      const docRef = isNew
        ? doc(collection(firestoreDb, 'products'))
        : doc(firestoreDb, 'products', product.id);
      const payload = buildProductPayload(product, user.uid, isNew);
      try {
        if (isNew) {
          await setDoc(docRef, payload);
        } else {
          await updateDoc(docRef, payload);
        }
        showToast('Товар сохранён в Firebase', 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, requireAuth, showToast]
  );

  const deleteProduct = useCallback(
    async (id) => {
      if (!isAdminUser || !firestoreDb) return false;
      try {
        await deleteDoc(doc(firestoreDb, 'products', id));
        showToast('Товар удалён из Firebase', 'info');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, showToast]
  );

  // Admin Sliders CRUD (100% Firestore — instantly visible on Android!)
  const saveSlider = useCallback(
    async (slider) => {
      const user = requireAuth();
      if (!user || !firestoreDb || !isAdminUser) {
        showToast('Только администратор может изменять слайды', 'error');
        return false;
      }
      const isNew = !slider.id;
      const docRef = isNew
        ? doc(collection(firestoreDb, 'sliders'))
        : doc(firestoreDb, 'sliders', slider.id);
      const payload = buildSliderPayload(slider, user.uid, isNew);
      try {
        if (isNew) {
          await setDoc(docRef, payload);
        } else {
          await updateDoc(docRef, payload);
        }
        showToast('Слайд сохранён в Firebase', 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, requireAuth, showToast]
  );

  const deleteSlider = useCallback(
    async (id) => {
      if (!isAdminUser || !firestoreDb) return false;
      try {
        await deleteDoc(doc(firestoreDb, 'sliders', id));
        showToast('Слайд удалён из Firebase', 'info');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, showToast]
  );

  // Store addresses CRUD (Firestore store_addresses)
  const saveStoreAddress = useCallback(
    async (addr) => {
      const user = requireAuth();
      if (!user || !firestoreDb || !isAdminUser) return false;
      const isNew = !addr.id;
      const docRef = isNew
        ? doc(collection(firestoreDb, 'store_addresses'))
        : doc(firestoreDb, 'store_addresses', addr.id);
      const payload = buildStoreAddressPayload(addr, user.uid, isNew);
      try {
        if (isNew) {
          await setDoc(docRef, payload);
        } else {
          await updateDoc(docRef, payload);
        }
        showToast('Адрес магазина сохранён в Firebase', 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, requireAuth, showToast]
  );

  const deleteStoreAddress = useCallback(
    async (id) => {
      if (!isAdminUser || !firestoreDb) return;
      try {
        await deleteDoc(doc(firestoreDb, 'store_addresses', id));
        showToast('Адрес магазина удалён', 'info');
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [isAdminUser, showToast]
  );

  // Store settings save
  const saveStoreSettings = useCallback(
    async (settings) => {
      if (!isAdminUser || !firestoreDb) return false;
      try {
        await setDoc(doc(firestoreDb, 'store_settings', 'main'), buildStoreSettingsPayload(settings));
        showToast('Настройки магазина сохранены в Firebase', 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, showToast]
  );

  // Promo codes CRUD
  const savePromoCode = useCallback(
    async (promo) => {
      if (!isAdminUser || !firestoreDb) return false;
      const clean = String(promo.code || '').trim().toUpperCase().replace(/\s+/g, '').slice(0, 32);
      if (clean.length < 2) {
        showToast('Код промокода должен быть не короче 2 символов', 'error');
        return false;
      }
      const isNew = !promo.id;
      const docRef = doc(firestoreDb, 'promo_codes', isNew ? clean : promo.id);
      try {
        await setDoc(docRef, buildPromoPayload({ ...promo, code: clean }, isNew), { merge: true });
        showToast(`Промокод ${clean} сохранён в Firebase`, 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, showToast]
  );

  const deletePromoCode = useCallback(
    async (id) => {
      if (!isAdminUser || !firestoreDb) return;
      try {
        await deleteDoc(doc(firestoreDb, 'promo_codes', id));
        showToast('Промокод удалён', 'info');
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [isAdminUser, showToast]
  );

  // Admin profile save
  const saveAdminProfile = useCallback(
    async (profile) => {
      const user = requireAuth();
      if (!user || !firestoreDb || !isAdminUser) return false;
      const cleanName = String(profile.displayName || '').trim().slice(0, 80);
      if (!cleanName) {
        showToast('Введите имя администратора', 'error');
        return false;
      }
      try {
        const ref = doc(firestoreDb, 'admins', user.uid);
        const snap = await getDoc(ref);
        const payload = {
          displayName: cleanName,
          firstName: String(profile.firstName || '').trim().slice(0, 60),
          lastName: String(profile.lastName || '').trim().slice(0, 60),
          email: String(profile.email || user.email || '').trim().slice(0, 120),
          roleTitle: String(profile.roleTitle || 'Управляющий').trim().slice(0, 60) || 'Управляющий',
          phone: String(profile.phone || '').trim().slice(0, 30),
          branchShowroomId: String(profile.branchShowroomId || '').trim().slice(0, 64),
          updatedAt: serverTimestamp(),
        };
        if (snap.exists()) {
          await updateDoc(ref, payload);
        } else {
          await setDoc(ref, {
            ...payload,
            userId: user.uid,
            createdAt: serverTimestamp(),
          });
        }
        showToast('Профиль администратора сохранён в Firebase', 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, requireAuth, showToast]
  );

  // Admin payout cards CRUD (Firestore admins/{uid}/payoutCards)
  const addAdminPayoutCard = useCallback(
    async ({ bankName, brand, rawNumber, holderName, expiry, primaryFlag }) => {
      const user = requireAuth();
      if (!user || !firestoreDb || !isAdminUser) return false;
      const digits = String(rawNumber || '').replace(/\D/g, '');
      if (digits.length !== 16) {
        showToast('Введите 16 цифр номера карты', 'error');
        return false;
      }
      const cleanExpiry = String(expiry || '').trim();
      if (!/^(0[1-9]|1[0-2])\/[0-9]{2}$/.test(cleanExpiry)) {
        showToast('Укажите срок в формате ММ/ГГ', 'error');
        return false;
      }
      const cleanBank = String(bankName || '').trim().slice(0, 64);
      const cleanHolder = String(holderName || '').trim().toUpperCase().slice(0, 80);
      if (cleanBank.length < 2 || cleanHolder.length < 2) {
        showToast('Выберите банк и укажите владельца карты', 'error');
        return false;
      }
      const safeBrand = ['ArCa', 'Visa', 'Mastercard', 'Мир'].includes(brand) ? brand : 'ArCa';
      try {
        const colRef = collection(firestoreDb, 'admins', user.uid, 'payoutCards');
        const makePrimary = Boolean(primaryFlag || state.adminPayoutCards.length === 0);
        if (makePrimary) {
          const existing = await getDocs(colRef);
          const batch = writeBatch(firestoreDb);
          existing.docs.forEach((d) => {
            if (d.data().primaryFlag) batch.update(d.ref, { primaryFlag: false });
          });
          await batch.commit();
        }
        await addDoc(colRef, {
          bankName: cleanBank,
          brand: safeBrand,
          last4: digits.slice(-4),
          holderName: cleanHolder,
          expiry: cleanExpiry,
          primaryFlag: makePrimary,
          createdAt: serverTimestamp(),
        });
        showToast(`Карта вывода (${cleanBank} •••• ${digits.slice(-4)}) сохранена`, 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, requireAuth, showToast, state.adminPayoutCards.length]
  );

  const setPrimaryAdminPayoutCard = useCallback(
    async (id) => {
      const user = requireAuth();
      if (!user || !firestoreDb || !isAdminUser) return;
      try {
        const colRef = collection(firestoreDb, 'admins', user.uid, 'payoutCards');
        const existing = await getDocs(colRef);
        const batch = writeBatch(firestoreDb);
        existing.docs.forEach((d) => {
          batch.update(d.ref, { primaryFlag: d.id === id });
        });
        await batch.commit();
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [isAdminUser, requireAuth, showToast]
  );

  const deleteAdminPayoutCard = useCallback(
    async (id) => {
      const user = requireAuth();
      if (!user || !firestoreDb || !isAdminUser) return;
      try {
        await deleteDoc(doc(firestoreDb, 'admins', user.uid, 'payoutCards', id));
        showToast('Карта вывода удалена', 'info');
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
      }
    },
    [isAdminUser, requireAuth, showToast]
  );

  const createAdminPayoutTransfer = useCallback(
    async ({ cardId, amountAmd, note = '' }) => {
      const user = requireAuth();
      if (!user || !firestoreDb || !isAdminUser) {
        return { ok: false, status: 'FAILED', message: 'Требуется вход администратора.' };
      }
      const card = state.adminPayoutCards.find((c) => c.id === cardId);
      if (!card) {
        showToast('Выберите сохранённую карту для перевода', 'error');
        return { ok: false, status: 'FAILED', message: 'Карта не найдена.' };
      }
      const cleanAmount = Math.trunc(Number(amountAmd || 0));
      if (!Number.isFinite(cleanAmount) || cleanAmount <= 0 || cleanAmount > 50000000) {
        showToast('Укажите корректную сумму от 1 до 50 000 000 ֏', 'error');
        return { ok: false, status: 'FAILED', message: 'Некорректная сумма.' };
      }
      const safeBrand = ['ArCa', 'Visa', 'Mastercard', 'Мир'].includes(card.brand) ? card.brand : 'ArCa';
      const cleanLast4 = String(card.last4 || '').replace(/\D/g, '').slice(-4);
      if (cleanLast4.length !== 4) {
        showToast('Некорректные данные карты получателя', 'error');
        return { ok: false, status: 'FAILED', message: 'Некорректная карта.' };
      }
      const cleanBank = String(card.bankName || 'Bank').trim().slice(0, 64);
      const cleanHolder = String(card.holderName || 'ADMIN').trim().slice(0, 80);
      const cleanNote = String(note || '').trim().slice(0, 200);
      const payoutId = `po_${Date.now()}`;

      try {
        const ref = doc(firestoreDb, 'admins', user.uid, 'payouts', payoutId);
        await setDoc(ref, {
          cardId: safeFirestoreId(card.id, 'card'),
          bankName: cleanBank.length >= 2 ? cleanBank : 'Bank',
          brand: safeBrand,
          last4: cleanLast4,
          holderName: cleanHolder.length >= 2 ? cleanHolder : 'ADMIN',
          amountAmd: cleanAmount,
          currency: 'AMD',
          status: 'PENDING_BANK_API',
          note: cleanNote,
          externalRef: '',
          errorMessage: '',
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp(),
        });
      } catch (err) {
        const msg = formatFirebaseError(err);
        showToast(msg, 'error');
        return { ok: false, status: 'FAILED', message: msg };
      }

      const apiRes = await requestCardPayout({
        payoutId,
        cardId: card.id,
        bankName: cleanBank,
        brand: safeBrand,
        last4: cleanLast4,
        holderName: cleanHolder,
        amountAmd: cleanAmount,
        note: cleanNote,
        baseUrl: state.backendUrl || state.storeSettings?.paymentApiBaseUrl,
      });

      const tone =
        apiRes.status === 'PAID' || apiRes.status === 'PROCESSING'
          ? 'success'
          : apiRes.status === 'PENDING_BANK_API'
            ? 'warning'
            : 'error';
      showToast(apiRes.message, tone);
      const payoutRecord = {
        id: payoutId,
        cardId: safeFirestoreId(card.id, 'card'),
        bankName: cleanBank.length >= 2 ? cleanBank : 'Bank',
        brand: safeBrand,
        last4: cleanLast4,
        holderName: cleanHolder.length >= 2 ? cleanHolder : 'ADMIN',
        amountAmd: cleanAmount,
        currency: 'AMD',
        status: apiRes.status || 'PENDING_BANK_API',
        note: cleanNote,
        externalRef: apiRes.externalRef || '',
        errorMessage: apiRes.status === 'FAILED' ? apiRes.message : '',
        createdAt: new Date().toISOString(),
      };
      return {
        ok: apiRes.status !== 'FAILED',
        payoutId,
        status: apiRes.status,
        message: apiRes.message,
        payout: payoutRecord,
      };
    },
    [
      isAdminUser,
      requireAuth,
      showToast,
      state.adminPayoutCards,
      state.backendUrl,
      state.storeSettings?.paymentApiBaseUrl,
    ]
  );

  // Live product reviews
  const subscribeProductReviews = useCallback((productId) => {
    if (!firestoreDb || !firebaseUser || !productId) return () => {};
    const q = query(collection(firestoreDb, 'product_reviews'), where('productId', '==', productId));
    return onSnapshot(
      q,
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...d.data(), createdAt: tsToIso(d.data().createdAt) }))
          .sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''));
        setProductReviewsMap((prev) => ({ ...prev, [productId]: list }));
      },
      (err) => console.warn('Reviews read error:', err?.message)
    );
  }, [firebaseUser]);

  const addReview = useCallback(
    async (review) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return false;
      const cleanText = String(review.text || '').trim().slice(0, 1000);
      if (!cleanText) return false;
      try {
        await addDoc(collection(firestoreDb, 'product_reviews'), {
          productId: String(review.productId || '').slice(0, 128),
          userId: user.uid,
          authorName: String(review.authorName || state.userProfile.displayName || user.displayName || 'Покупатель').slice(0, 80),
          rating: Math.min(5, Math.max(1, Math.trunc(Number(review.rating || 5)))),
          text: cleanText,
          createdAt: serverTimestamp(),
        });
        showToast('Спасибо! Отзыв опубликован', 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [requireAuth, showToast, state.userProfile.displayName]
  );

  // Support chats (live messages subcollection)
  const subscribeChatMessages = useCallback((chatId) => {
    if (!firestoreDb || !firebaseUser || !chatId) return () => {};
    return onSnapshot(
      collection(firestoreDb, 'support_chats', chatId, 'messages'),
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...d.data(), createdAt: tsToIso(d.data().createdAt) }))
          .sort((a, b) => (a.createdAt || '').localeCompare(b.createdAt || ''));
        setActiveChatMessages((prev) => ({ ...prev, [chatId]: list }));
      },
      (err) => console.warn('Chat messages error:', err?.message)
    );
  }, [firebaseUser]);

  const sendChatMessage = useCallback(
    async ({ chatId, subject, contextType = 'GENERAL', contextId = '', contextTitle = '', text }) => {
      const user = requireAuth();
      if (!user || !firestoreDb) return null;
      const clean = String(text || '').trim().slice(0, 1000);
      if (!clean) return null;
      const effectiveAdmin = Boolean(
        isAdminUser ||
          (user.emailVerified && (user.email || '').toLowerCase() === BOOTSTRAPPED_ADMIN_EMAIL.toLowerCase())
      );
      const effectiveRole = effectiveAdmin ? 'ADMIN' : 'CUSTOMER';
      const senderName =
        effectiveRole === 'ADMIN'
          ? state.adminProfile.displayName || user.displayName || 'Администратор'
          : state.userProfile.displayName || user.displayName || user.email?.split('@')[0] || 'Покупатель';
      try {
        let targetId = chatId;
        if (!targetId) {
          const suffix = contextId
            ? `${contextType.toLowerCase()}_${safeFirestoreId(contextId, 'ctx')}`
            : 'general';
          targetId = `${user.uid}_${suffix}`.slice(0, 120);
        }
        const chatRef = doc(firestoreDb, 'support_chats', targetId);
        const existsInState = state.supportChats.some((c) => c.id === targetId);
        if (!existsInState && effectiveRole === 'CUSTOMER') {
          try {
            await setDoc(chatRef, {
              userId: user.uid,
              userName: senderName.slice(0, 80),
              subject: String(subject || 'Чат с поддержкой').trim().slice(0, 140),
              contextType: String(contextType || 'GENERAL').slice(0, 32),
              contextId: String(contextId || '').slice(0, 128),
              contextTitle: String(contextTitle || '').slice(0, 160),
              lastMessage: clean.slice(0, 500),
              unreadForAdmin: true,
              unreadForUser: false,
              createdAt: serverTimestamp(),
              updatedAt: serverTimestamp(),
            });
          } catch (createErr) {
            // If chat already exists in Firestore (e.g. snapshot hasn't loaded yet), continue to add message
            if (createErr?.code !== 'already-exists' && createErr?.code !== 'permission-denied') {
              throw createErr;
            }
          }
        }
        await addDoc(collection(chatRef, 'messages'), {
          senderId: user.uid,
          senderName: senderName.slice(0, 80),
          senderRole: effectiveRole,
          text: clean,
          createdAt: serverTimestamp(),
        });
        await updateDoc(chatRef, {
          lastMessage: clean.slice(0, 500),
          unreadForAdmin: effectiveRole === 'CUSTOMER',
          unreadForUser: effectiveRole === 'ADMIN',
          updatedAt: serverTimestamp(),
        });
        if (effectiveRole === 'CUSTOMER') {
          void notifyAdminChatMail({
            senderName,
            subject: subject || 'Чат с поддержкой',
            contextTitle: contextTitle || '',
            text: clean,
            baseUrl: state.storeSettings?.paymentApiBaseUrl,
          });
        }
        return targetId;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return null;
      }
    },
    [
      isAdminUser,
      requireAuth,
      showToast,
      state.adminProfile.displayName,
      state.storeSettings?.paymentApiBaseUrl,
      state.supportChats,
      state.userProfile.displayName,
    ]
  );

  // Developer feedback
  const sendDeveloperFeedback = useCallback(
    async ({ category, subject, message }) => {
      const user = requireAuth();
      if (!user || !firestoreDb || !isAdminUser) return false;
      const safeCat = ['BUG', 'IDEA', 'QUESTION', 'PAYMENT'].includes(category) ? category : 'IDEA';
      try {
        await addDoc(collection(firestoreDb, 'developer_feedback'), {
          adminUid: user.uid,
          adminName: (state.adminProfile.displayName || user.displayName || 'Администратор').slice(0, 80),
          adminEmail: (state.adminProfile.email || user.email || '').slice(0, 120),
          category: safeCat,
          subject: String(subject || '').trim().slice(0, 140),
          message: String(message || '').trim().slice(0, 2000),
          appVersion: '11.62.0-web',
          createdAt: serverTimestamp(),
        });
        showToast('Обращение отправлено разработчику', 'success');
        return true;
      } catch (err) {
        showToast(formatFirebaseError(err), 'error');
        return false;
      }
    },
    [isAdminUser, requireAuth, showToast, state.adminProfile]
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
      authLoading,
      dataLoading,
      catalogRequiresAuth,
      isAdminUser,
      isFirebaseConfigured,
      authModalOpen,
      openAuthModal,
      closeAuthModal,
      activeChatMessages,
      productReviewsMap,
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
      signInGoogleRedirect,
      signInEmail,
      registerEmail,
      resendVerificationEmail,
      resetPassword,
      signOut,
      addToCart,
      updateCartQty,
      removeFromCart,
      clearCart,
      toggleFavorite,
      saveUserProfile,
      saveUserAddress,
      deleteUserAddress,
      addUserCard,
      setPrimaryUserCard,
      deleteUserCard,
      createOrder,
      cancelOrder,
      adminUpdateOrder,
      adminDeleteOrder,
      adminSeenOrderIds,
      markAdminOrderSeen,
      markAllAdminOrdersSeen,
      saveProduct,
      deleteProduct,
      saveSlider,
      deleteSlider,
      saveStoreAddress,
      deleteStoreAddress,
      saveStoreSettings,
      savePromoCode,
      deletePromoCode,
      saveAdminProfile,
      addAdminPayoutCard,
      setPrimaryAdminPayoutCard,
      deleteAdminPayoutCard,
      createAdminPayoutTransfer,
      subscribeProductReviews,
      addReview,
      subscribeChatMessages,
      sendChatMessage,
      sendDeveloperFeedback,
      markNotificationsRead,
    }),
    [
      state,
      toast,
      firebaseUser,
      authLoading,
      dataLoading,
      catalogRequiresAuth,
      isAdminUser,
      authModalOpen,
      openAuthModal,
      closeAuthModal,
      activeChatMessages,
      productReviewsMap,
      adminSeenOrderIds,
      userLocked,
      adminLocked,
      pendingCheckoutUrl,
      showToast,
      pushNotification,
      updateState,
      signInGoogle,
      signInGoogleRedirect,
      signInEmail,
      registerEmail,
      resendVerificationEmail,
      resetPassword,
      signOut,
      addToCart,
      updateCartQty,
      removeFromCart,
      clearCart,
      toggleFavorite,
      saveUserProfile,
      saveUserAddress,
      deleteUserAddress,
      addUserCard,
      setPrimaryUserCard,
      deleteUserCard,
      createOrder,
      cancelOrder,
      adminUpdateOrder,
      adminDeleteOrder,
      markAdminOrderSeen,
      markAllAdminOrdersSeen,
      saveProduct,
      deleteProduct,
      saveSlider,
      deleteSlider,
      saveStoreAddress,
      deleteStoreAddress,
      saveStoreSettings,
      savePromoCode,
      deletePromoCode,
      saveAdminProfile,
      addAdminPayoutCard,
      setPrimaryAdminPayoutCard,
      deleteAdminPayoutCard,
      createAdminPayoutTransfer,
      subscribeProductReviews,
      addReview,
      subscribeChatMessages,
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
