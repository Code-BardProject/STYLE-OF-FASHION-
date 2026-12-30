import { serverTimestamp } from 'firebase/firestore';

const VALID_CATEGORIES = new Set([
  'HALLWAY', 'BATHROOM', 'KITCHEN', 'BEDROOM', 'LIVING_ROOM', 'KIDS_ROOM',
  'MIRRORS', 'LOUNGE_HALL', 'LIGHTING', 'STORAGE', 'BAR',
  'SOFAS', 'CHAIRS', 'TABLES', 'BEDS',
]);

const VALID_HEADING_SIZES = new Set(['HEADING', 'SUBHEADING', 'MEDIUM', 'SMALL']);
const VALID_CTA_ACTIONS = new Set([
  'NEXT_SLIDE', 'PRODUCT', 'CATEGORY', 'PICKUP_TODAY',
  'CATALOG_DISCOUNTS', 'CATALOG_ALL', 'PROMO_CART', 'EXTERNAL_URL',
]);
const VALID_CARD_BRANDS = new Set(['Мир', 'Visa', 'Mastercard']);

export function hexToFirestoreInt(input, fallbackHex = '#EAE4D8') {
  if (typeof input === 'number' && Number.isFinite(input)) {
    return Math.trunc(input);
  }
  const clean = String(input || fallbackHex).trim().replace(/^#/, '');
  const hex6 = clean.length === 3
    ? clean.split('').map((c) => c + c).join('')
    : clean.length === 8
      ? clean.slice(2)
      : clean.padEnd(6, '0').slice(0, 6);
  const rgb = parseInt(hex6, 16);
  if (Number.isNaN(rgb)) return hexToFirestoreInt(fallbackHex);
  const argb = (0xff000000 | rgb) >>> 0;
  // Convert unsigned 32-bit ARGB to signed 32-bit integer matching Android Kotlin Long colorHex convention
  return argb;
}

export function firestoreIntToHex(val, fallback = '#EAE4D8') {
  if (typeof val === 'string' && val.startsWith('#')) return val;
  if (typeof val === 'number' && Number.isFinite(val)) {
    const rgb = (Math.trunc(val) & 0x00ffffff).toString(16).padStart(6, '0').toUpperCase();
    return `#${rgb}`;
  }
  return fallback;
}

export function tsToIso(value) {
  if (!value) return '';
  if (typeof value === 'string') return value;
  if (typeof value?.toDate === 'function') return value.toDate().toISOString();
  if (typeof value?.seconds === 'number') return new Date(value.seconds * 1000).toISOString();
  if (value instanceof Date) return value.toISOString();
  return '';
}

export function normalizeProductDoc(id, data = {}) {
  const rawVariants = Array.isArray(data.colorVariants) ? data.colorVariants : [];
  const colorVariants = rawVariants
    .filter((v) => v && typeof v === 'object')
    .slice(0, 20)
    .map((v, idx) => ({
      id: String(v.id || `color_${idx}`).slice(0, 32),
      name: String(v.name || `Цвет ${idx + 1}`).trim().slice(0, 60),
      colorHex: firestoreIntToHex(v.colorHex, '#EAE4D8'),
      colorHexInt: typeof v.colorHex === 'number' ? Math.trunc(v.colorHex) : hexToFirestoreInt(v.colorHex, '#EAE4D8'),
      coverImageData: String(v.coverImageData || ''),
    }));
  return {
    id,
    ...data,
    priceRub: Math.trunc(Number(data.priceRub || 0)),
    oldPriceRub: Math.trunc(Number(data.oldPriceRub || 0)),
    stockCount: Math.trunc(Number(data.stockCount ?? 0)),
    widthCm: Math.trunc(Number(data.widthCm || 100)),
    depthCm: Math.trunc(Number(data.depthCm || 80)),
    heightCm: Math.trunc(Number(data.heightCm || 75)),
    finishHex: firestoreIntToHex(data.finishHex, '#EAE4D8'),
    finishHexInt: typeof data.finishHex === 'number' ? Math.trunc(data.finishHex) : hexToFirestoreInt(data.finishHex),
    colorVariants,
    published: data.published !== false,
    pickupToday: Boolean(data.pickupToday),
    createdAt: tsToIso(data.createdAt),
    updatedAt: tsToIso(data.updatedAt),
  };
}

export function normalizeSliderDoc(id, data = {}) {
  return {
    id,
    ...data,
    headingColorHex: firestoreIntToHex(data.headingColorHex, '#FFFFFF'),
    descriptionColorHex: firestoreIntToHex(data.descriptionColorHex, '#F2EDE3'),
    slideDurationSeconds: Math.min(15, Math.max(10, Math.trunc(Number(data.slideDurationSeconds || 12)))),
    sortOrder: Math.max(0, Math.trunc(Number(data.sortOrder || 0))),
    published: data.published !== false,
    createdAt: tsToIso(data.createdAt),
    updatedAt: tsToIso(data.updatedAt),
  };
}

export function normalizeOrderDoc(id, data = {}) {
  return {
    id,
    ...data,
    items: Array.isArray(data.items) ? data.items : [],
    subtotalRub: Math.trunc(Number(data.subtotalRub || 0)),
    discountRub: Math.trunc(Number(data.discountRub || 0)),
    deliveryFeeRub: Math.trunc(Number(data.deliveryFeeRub || 0)),
    totalRub: Math.trunc(Number(data.totalRub || 0)),
    createdAt: tsToIso(data.createdAt),
    updatedAt: tsToIso(data.updatedAt),
  };
}

export function normalizeStoreAddressDoc(id, data = {}) {
  return {
    id,
    name: String(data.name || ''),
    country: String(data.country || 'Армения'),
    region: String(data.region || ''),
    city: String(data.city || ''),
    street: String(data.street || ''),
    building: String(data.building || ''),
    floor: String(data.floor || ''),
    number: String(data.number || data.unitNumber || ''),
  };
}

export function buildProductPayload(product, uid, isNew) {
  const category = VALID_CATEGORIES.has(product.category) ? product.category : 'LOUNGE_HALL';
  const title = String(product.title || '').trim().slice(0, 120);
  const subtitle = String(product.subtitle || title || 'Мебель «Стиль Моды»').trim().slice(0, 160);
  const finishName = String(product.finishName || 'Фирменная отделка').trim().slice(0, 60);
  const finishHexInt = hexToFirestoreInt(product.finishHexInt ?? product.finishHex, '#EAE4D8');
  const coverImageData = String(product.coverImageData || '').slice(0, 220000);

  const payload = {
    title,
    subtitle: subtitle || 'Мебель «Стиль Моды»',
    article: String(product.article || '').trim().slice(0, 40),
    category,
    subCategory: String(product.subCategory || '').trim().slice(0, 80),
    priceRub: Math.min(50000000, Math.max(1, Math.trunc(Number(product.priceRub || 1)))),
    oldPriceRub: Math.min(50000000, Math.max(0, Math.trunc(Number(product.oldPriceRub || 0)))),
    widthCm: Math.min(2000, Math.max(1, Math.trunc(Number(product.widthCm || 160)))),
    depthCm: Math.min(2000, Math.max(1, Math.trunc(Number(product.depthCm || 80)))),
    heightCm: Math.min(2000, Math.max(1, Math.trunc(Number(product.heightCm || 80)))),
    frameMaterial: String(product.frameMaterial || 'Массив дуба').trim().slice(0, 120) || 'Массив дуба',
    upholsteryMaterial: String(product.upholsteryMaterial || 'Велюр').trim().slice(0, 120) || 'Велюр',
    badge: String(product.badge || '').trim().slice(0, 40),
    imageKey: String(product.imageKey || 'sofa').trim().slice(0, 64) || 'sofa',
    coverImageData,
    mediaCount: Math.max(0, Math.trunc(Number(product.mediaCount || (coverImageData ? 1 : 0)))),
    stockCount: Math.min(100000, Math.max(0, Math.trunc(Number(product.stockCount ?? 0)))),
    finishName: finishName || 'Фирменная отделка',
    finishHex: finishHexInt,
    pickupToday: Boolean(product.pickupToday),
    deliveryDays: String(product.deliveryDays || '1–3 дня').trim().slice(0, 40) || '1–3 дня',
    description:
      String(product.description || 'Авторская модель из коллекции ателье «Стиль Моды».')
        .trim()
        .slice(0, 600) || 'Авторская модель из коллекции ателье «Стиль Моды».',
    published: product.published !== false,
    updatedAt: serverTimestamp(),
  };

  if (Array.isArray(product.colorVariants) && product.colorVariants.length > 0) {
    payload.colorVariants = product.colorVariants
      .filter((v) => v && String(v.name || '').trim())
      .slice(0, 20)
      .map((v, idx) => ({
        id: String(v.id || `color_${idx}`).slice(0, 32),
        name: String(v.name || '').trim().slice(0, 60),
        colorHex: hexToFirestoreInt(v.colorHexInt ?? v.colorHex, '#EAE4D8'),
        coverImageData: String(v.coverImageData || '').slice(0, 80000),
      }));
  } else {
    payload.colorVariants = [
      {
        id: 'color_0',
        name: finishName || 'Фирменная отделка',
        colorHex: finishHexInt,
        coverImageData: '',
      },
    ];
  }
  if (isNew) {
    payload.createdByUid = uid;
    payload.createdAt = serverTimestamp();
  }
  return payload;
}

export function buildSliderPayload(slider, uid, isNew) {
  const headingSize = VALID_HEADING_SIZES.has(slider.headingSize) ? slider.headingSize : 'HEADING';
  const ctaAction = VALID_CTA_ACTIONS.has(slider.ctaAction) ? slider.ctaAction : 'CATALOG_ALL';
  const rawCat = String(slider.ctaCategory || '').trim();
  const ctaCategory = ctaAction === 'CATEGORY' && VALID_CATEGORIES.has(rawCat) ? rawCat : '';
  const rawUrl = String(slider.ctaExternalUrl || '').trim().slice(0, 500);
  const ctaExternalUrl = ctaAction === 'EXTERNAL_URL' && /^https?:\/\//.test(rawUrl) ? rawUrl : '';

  const payload = {
    mediaType: slider.mediaType === 'VIDEO' ? 'VIDEO' : 'IMAGE',
    backgroundImageData: String(slider.backgroundImageData || '').slice(0, 220000),
    backgroundVideoDataUri: String(slider.backgroundVideoDataUri || '').slice(0, 700000),
    videoChunkCount: Math.min(100, Math.max(0, Math.trunc(Number(slider.videoChunkCount || 0)))),
    videoFileName: String(slider.videoFileName || '').slice(0, 120),
    videoMimeType: String(slider.videoMimeType || '').slice(0, 80),
    headingText: String(slider.headingText || '').trim().slice(0, 160),
    headingSize,
    headingColorHex: hexToFirestoreInt(slider.headingColorHex, '#FFFFFF'),
    descriptionText: String(slider.descriptionText || '').trim().slice(0, 400),
    descriptionColorHex: hexToFirestoreInt(slider.descriptionColorHex, '#F2EDE3'),
    ctaLabel: String(slider.ctaLabel || 'Открыть каталог').trim().slice(0, 40) || 'Открыть каталог',
    ctaAction,
    ctaProductId: ctaAction === 'PRODUCT' ? String(slider.ctaProductId || '').trim().slice(0, 128) : '',
    ctaProductTitle: ctaAction === 'PRODUCT' ? String(slider.ctaProductTitle || '').trim().slice(0, 160) : '',
    ctaCategory,
    ctaPromoCode: ctaAction === 'PROMO_CART' ? String(slider.ctaPromoCode || '').trim().slice(0, 40) : '',
    ctaExternalUrl,
    discountBadge: String(slider.discountBadge || '').trim().slice(0, 40),
    slideDurationSeconds: Math.min(15, Math.max(10, Math.trunc(Number(slider.slideDurationSeconds || 12)))),
    sortOrder: Math.min(10000, Math.max(0, Math.trunc(Number(slider.sortOrder || 0)))),
    published: slider.published !== false,
    updatedAt: serverTimestamp(),
  };

  if (isNew) {
    payload.createdByUid = uid;
    payload.createdAt = serverTimestamp();
  }
  return payload;
}

export function buildOrderPayload(orderInput, uid, orderNumber, pickupCode, paymentStatus) {
  const isDelivery = orderInput.fulfillmentType === 'DELIVERY';
  const items = (orderInput.items || []).slice(0, 30).map((item) => ({
    productId: String(item.productId || '').slice(0, 64),
    title: String(item.title || '').slice(0, 120),
    article: String(item.article || '').slice(0, 40),
    selectedFinish: String(item.selectedFinish || 'Стандарт').slice(0, 60),
    quantity: Math.max(1, Math.min(50, Math.trunc(Number(item.quantity || 1)))),
    unitPriceRub: Math.max(1, Math.trunc(Number(item.unitPriceRub || 1))),
  }));

  return {
    orderNumber: String(orderNumber).slice(0, 32),
    userId: uid,
    fulfillmentType: isDelivery ? 'DELIVERY' : 'PICKUP',
    status: 'CONFIRMED',
    recipientName: String(orderInput.recipientName || '').trim().slice(0, 80),
    recipientPhone: String(orderInput.recipientPhone || '').trim().slice(0, 30),
    recipientEmail: String(orderInput.recipientEmail || '').trim().slice(0, 120),
    deliveryAddress: isDelivery ? String(orderInput.deliveryAddress || '').trim().slice(0, 280) : '',
    country: isDelivery ? String(orderInput.country || '').trim().slice(0, 60) : '',
    region: isDelivery ? String(orderInput.region || '').trim().slice(0, 80) : '',
    city: isDelivery ? String(orderInput.city || '').trim().slice(0, 60) : '',
    village: isDelivery ? String(orderInput.village || '').trim().slice(0, 60) : '',
    street: isDelivery ? String(orderInput.street || '').trim().slice(0, 160) : '',
    houseNumber: isDelivery ? String(orderInput.houseNumber || '').trim().slice(0, 32) : '',
    houseDrop: isDelivery ? String(orderInput.houseDrop || '').trim().slice(0, 24) : '',
    building: isDelivery ? String(orderInput.building || '').trim().slice(0, 32) : '',
    floor: isDelivery ? String(orderInput.floor || '').trim().slice(0, 16) : '',
    apartment: isDelivery ? String(orderInput.apartment || '').trim().slice(0, 30) : '',
    pickupShowroomId: !isDelivery ? String(orderInput.pickupShowroomId || '').slice(0, 64) : '',
    pickupShowroomName: !isDelivery ? String(orderInput.pickupShowroomName || '').slice(0, 120) : '',
    pickupCode: !isDelivery ? String(pickupCode || '').slice(0, 16) : '',
    deliverySlot: String(orderInput.deliverySlot || 'Завтра, 10:00 – 14:00').trim().slice(0, 80),
    paymentMethod: ['IDRAM', 'AMERIABANK', 'SBP', 'CARD_ONLINE', 'ON_RECEIPT'].includes(orderInput.paymentMethod)
      ? orderInput.paymentMethod
      : 'ON_RECEIPT',
    paymentStatus,
    cardLast4: String(orderInput.cardLast4 || '').slice(0, 4),
    cardBrand: String(orderInput.cardBrand || '').slice(0, 24),
    promoCode: String(orderInput.promoCode || '').trim().slice(0, 32),
    subtotalRub: Math.max(1, Math.min(50000000, Math.trunc(Number(orderInput.subtotalRub || 1)))),
    discountRub: Math.max(0, Math.min(50000000, Math.trunc(Number(orderInput.discountRub || 0)))),
    deliveryFeeRub: Math.max(0, Math.min(500000, Math.trunc(Number(orderInput.deliveryFeeRub || 0)))),
    totalRub: Math.max(1, Math.min(50000000, Math.trunc(Number(orderInput.totalRub || 1)))),
    comment: String(orderInput.comment || '').trim().slice(0, 240),
    items,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

export function buildStoreAddressPayload(addr, uid, isNew) {
  const payload = {
    name: String(addr.name || '').trim().slice(0, 100),
    country: String(addr.country || 'Армения').trim().slice(0, 60) || 'Армения',
    region: String(addr.region || '').trim().slice(0, 80),
    city: String(addr.city || '').trim().slice(0, 80),
    street: String(addr.street || '').trim().slice(0, 120),
    building: String(addr.building || '').trim().slice(0, 40),
    floor: String(addr.floor || '').trim().slice(0, 20),
    number: String(addr.number || addr.unitNumber || '').trim().slice(0, 40),
    updatedAt: serverTimestamp(),
  };
  if (isNew) {
    payload.createdByUid = uid;
    payload.createdAt = serverTimestamp();
  }
  return payload;
}

export function buildStoreSettingsPayload(settings) {
  return {
    storeName: String(settings.storeName || 'Стиль Моды').trim().slice(0, 80) || 'Стиль Моды',
    supportPhone: String(settings.supportPhone || '').trim().slice(0, 30),
    supportEmail: String(settings.supportEmail || '').trim().slice(0, 120),
    freeDeliveryThresholdRub: Math.max(0, Math.min(50000000, Math.trunc(Number(settings.freeDeliveryThresholdRub || 0)))),
    deliveryFeeRub: Math.max(0, Math.min(500000, Math.trunc(Number(settings.deliveryFeeRub || 0)))),
    promoCodeLabel: String(settings.promoCodeLabel || '').trim().slice(0, 40),
    globalDiscountPercent: Math.max(0, Math.min(90, Math.trunc(Number(settings.globalDiscountPercent || 0)))),
    promoEnabled: Boolean(settings.promoEnabled),
    whatsapp: String(settings.whatsapp || '').trim().slice(0, 200),
    viber: String(settings.viber || '').trim().slice(0, 200),
    telegram: String(settings.telegram || '').trim().slice(0, 200),
    facebook: String(settings.facebook || '').trim().slice(0, 200),
    instagram: String(settings.instagram || '').trim().slice(0, 200),
    pinterest: String(settings.pinterest || '').trim().slice(0, 200),
    youtube: String(settings.youtube || '').trim().slice(0, 200),
    linkedin: String(settings.linkedin || '').trim().slice(0, 200),
    tiktok: String(settings.tiktok || '').trim().slice(0, 200),
    updatedAt: serverTimestamp(),
  };
}

export function buildPromoPayload(promo, isNew) {
  const code = String(promo.code || '').trim().toUpperCase().replace(/\s+/g, '').slice(0, 32);
  const payload = {
    code,
    description: String(promo.description || '').trim().slice(0, 160),
    discountPercent: Math.max(1, Math.min(90, Math.trunc(Number(promo.discountPercent || 10)))),
    minOrderRub: Math.max(0, Math.min(50000000, Math.trunc(Number(promo.minOrderRub || 0)))),
    startsAtLabel: String(promo.startsAtLabel || '').trim().slice(0, 32),
    endsAtLabel: String(promo.endsAtLabel || '').trim().slice(0, 32),
    active: Boolean(promo.active),
    updatedAt: serverTimestamp(),
  };
  if (isNew) payload.createdAt = serverTimestamp();
  return payload;
}

export function normalizeMaskedCardBrand(brand, digits = '') {
  if (VALID_CARD_BRANDS.has(brand)) return brand;
  if (digits.startsWith('220')) return 'Мир';
  if (digits.startsWith('4')) return 'Visa';
  return 'Mastercard';
}

export function safeFirestoreId(raw, prefix = 'id') {
  const clean = String(raw || '').replace(/[^a-zA-Z0-9_-]/g, '_').slice(0, 120);
  return clean || `${prefix}_${Date.now()}`;
}

export function compressImageToDataUri(file, maxSide = 960, maxChars = 205000) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Не удалось прочитать файл'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Не удалось декодировать изображение'));
      img.onload = () => {
        const scale = Math.min(1, maxSide / Math.max(img.width || 1, img.height || 1));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        ctx.drawImage(img, 0, 0, w, h);

        let quality = 0.82;
        let dataUrl = canvas.toDataURL('image/jpeg', quality);
        while (dataUrl.length > maxChars && quality > 0.25) {
          quality -= 0.12;
          dataUrl = canvas.toDataURL('image/jpeg', quality);
        }
        if (dataUrl.length > maxChars) {
          const shrink = Math.sqrt(maxChars / dataUrl.length) * 0.85;
          canvas.width = Math.max(1, Math.round(w * shrink));
          canvas.height = Math.max(1, Math.round(h * shrink));
          canvas.getContext('2d').drawImage(img, 0, 0, canvas.width, canvas.height);
          dataUrl = canvas.toDataURL('image/jpeg', 0.65);
        }
        resolve(dataUrl);
      };
      img.src = String(reader.result || '');
    };
    reader.readAsDataURL(file);
  });
}
