export const BOOTSTRAPPED_ADMIN_EMAIL = 'tarukian71@gmail.com';
export const PUBLIC_SITE_URL = 'https://fashionstylee.duckdns.org';
export const DEFAULT_BACKEND_URL = (import.meta.env.VITE_PAYMENT_API_BASE_URL || '').trim().replace(/\/+$/, '');

export const FURNITURE_CATEGORIES = [
  {
    id: 'HALLWAY',
    label: { ru: 'Коридор / Прихожая', hy: 'Միջանցք / Նախասրահ', en: 'Hallway' },
    subCategories: ['Обувница', 'Вешалка настенная', 'Тумбочка', 'Гардероб', 'Мебель с зеркалом'],
  },
  {
    id: 'BATHROOM',
    label: { ru: 'Ванная', hy: 'Լոգարան', en: 'Bathroom' },
    subCategories: ['Тумбочка', 'Гардероб', 'Мебель с зеркалом', 'Полка настенная'],
  },
  {
    id: 'KITCHEN',
    label: { ru: 'Кухня', hy: 'Խոհանոց', en: 'Kitchen' },
    subCategories: ['Настенная и подвесная мебель'],
  },
  {
    id: 'BEDROOM',
    label: { ru: 'Спальня', hy: 'Ննջասենյակ', en: 'Bedroom' },
    subCategories: ['Комод', 'Кровать', 'Пуф', 'Стол', 'Стул', 'Кресло-качалка', 'Кресло-кровать', 'Тумбочка', 'Гардероб'],
  },
  {
    id: 'LIVING_ROOM',
    label: { ru: 'Гостиная', hy: 'Հյուրասենյակ', en: 'Living Room' },
    subCategories: ['Комод', 'Кровать', 'Пуф', 'Стол', 'Стул', 'Кресло-качалка', 'Кресло-кровать', 'Тумбочка', 'Гардероб'],
  },
  {
    id: 'KIDS_ROOM',
    label: { ru: 'Детская', hy: 'Մանկական', en: 'Kids Room' },
    subCategories: ['Кресло', 'Кресло-качалка', 'Кресло-кровать', 'Кресло-мешок', 'Кровать', 'Пуф', 'Стол', 'Стул', 'Тумбочка', 'Гардероб'],
  },
  {
    id: 'MIRRORS',
    label: { ru: 'Зеркала', hy: 'Հայելիներ', en: 'Mirrors' },
    subCategories: [],
  },
  {
    id: 'LOUNGE_HALL',
    label: { ru: 'Зал', hy: 'Սրահ', en: 'Lounge Hall' },
    subCategories: ['Тумба TV', 'Настенный шкаф', 'Книжная полка', 'Диван', 'Кресло', 'Стол журнальный', 'Раскладной двуспальный диван'],
  },
  {
    id: 'LIGHTING',
    label: { ru: 'Освещение - Свет', hy: 'Լուսավորություն', en: 'Lighting' },
    subCategories: [],
  },
  {
    id: 'STORAGE',
    label: { ru: 'Хранение вещей', hy: 'Պահեստավորում', en: 'Storage' },
    subCategories: [],
  },
  {
    id: 'BAR',
    label: { ru: 'Бар', hy: 'Բար', en: 'Bar' },
    subCategories: [],
  },
];

export const PAYMENT_METHODS = [
  {
    id: 'IDRAM',
    label: { ru: 'Idram (֏)', hy: 'Idram (֏)', en: 'Idram (֏)' },
    hint: {
      ru: 'Онлайн-оплата через защищённый шлюз Idram',
      hy: 'Առցանց վճարում Idram-ի միջոցով',
      en: 'Secure online checkout via Idram',
    },
  },
  {
    id: 'AMERIABANK',
    label: { ru: 'Ameriabank vPOS', hy: 'Ameriabank vPOS', en: 'Ameriabank vPOS' },
    hint: {
      ru: 'Банковской картой ArCa / Visa / Mastercard',
      hy: 'ArCa / Visa / Mastercard քարտով',
      en: 'Pay with ArCa / Visa / Mastercard',
    },
  },
  {
    id: 'ON_RECEIPT',
    label: { ru: 'При получении', hy: 'Ստանալիս', en: 'On Receipt' },
    hint: {
      ru: 'Наличными или картой курьеру / в шоуруме',
      hy: 'Կանխիկ կամ քարտով առաքիչին / սրահում',
      en: 'Cash or card on delivery / showroom pickup',
    },
  },
];

export const ORDER_STATUSES = [
  { id: 'CONFIRMED', label: { ru: 'Подтверждён', hy: 'Հաստատված', en: 'Confirmed' }, tone: 'info' },
  { id: 'PREPARING', label: { ru: 'Собирается', hy: 'Պատրաստվում է', en: 'Preparing' }, tone: 'warning' },
  { id: 'READY_FOR_PICKUP', label: { ru: 'Готов к выдаче', hy: 'Պատրաստ է վերցնելու', en: 'Ready' }, tone: 'accent' },
  { id: 'IN_TRANSIT', label: { ru: 'В пути', hy: 'Ճանապարհին է', en: 'In Transit' }, tone: 'warning' },
  { id: 'DELIVERED', label: { ru: 'Доставлен', hy: 'Առաքված', en: 'Delivered' }, tone: 'success' },
  { id: 'CANCELLED', label: { ru: 'Отменён', hy: 'Չեղարկված', en: 'Cancelled' }, tone: 'danger' },
];

export const PAYMENT_STATUSES = [
  { id: 'PENDING_ON_RECEIPT', label: { ru: 'Оплата при получении', hy: 'Ստանալիս վճարում', en: 'Pay on receipt' } },
  { id: 'PENDING_ONLINE', label: { ru: 'Ожидает онлайн-оплаты', hy: 'Սպասում է վճարման', en: 'Pending online' } },
  { id: 'PAID', label: { ru: 'Оплачен', hy: 'Վճարված', en: 'Paid' } },
  { id: 'FAILED', label: { ru: 'Ошибка оплаты', hy: 'Վճարման սխալ', en: 'Failed' } },
  { id: 'REFUNDED', label: { ru: 'Возврат', hy: 'Վերադարձված', en: 'Refunded' } },
];

export const ARMENIAN_BANKS = [
  'Ameriabank',
  'Ardshinbank',
  'Acba Bank',
  'IDBank',
  'Evocabank',
  'Inecobank',
  'Converse Bank',
  'Unibank',
  'AraratBank',
  'Fast Bank',
  'Другой банк',
];

export const PAYOUT_BRANDS = ['ArCa', 'Visa', 'Mastercard', 'Мир'];
export const CUSTOMER_CARD_BRANDS = ['Visa', 'Mastercard', 'Мир', 'ArCa'];

export const SLIDER_CTA_ACTIONS = [
  { id: 'NEXT_SLIDE', label: { ru: 'Следующий слайд', hy: 'Հաջորդ սլայդ', en: 'Next slide' } },
  { id: 'PRODUCT', label: { ru: 'Открыть товар', hy: 'Բացել ապրանքը', en: 'Open product' } },
  { id: 'CATEGORY', label: { ru: 'Открыть категорию', hy: 'Բացել կատեգորիան', en: 'Open category' } },
  { id: 'PICKUP_TODAY', label: { ru: 'Самовывоз сегодня', hy: 'Վերցնել այսօր', en: 'Pickup today' } },
  { id: 'CATALOG_DISCOUNTS', label: { ru: 'Все акции', hy: 'Բոլոր ակցիաները', en: 'All deals' } },
  { id: 'CATALOG_ALL', label: { ru: 'Весь каталог', hy: 'Ամբողջ կատալոգը', en: 'Full catalog' } },
  { id: 'PROMO_CART', label: { ru: 'Применить промокод', hy: 'Կիրառել պրոմոկոդ', en: 'Apply promo code' } },
  { id: 'EXTERNAL_URL', label: { ru: 'Внешняя ссылка', hy: 'Արտաքին հղում', en: 'External link' } },
];

export const DELIVERY_SLOTS = [
  'Сегодня, 16:00 – 20:00',
  'Завтра, 10:00 – 14:00',
  'Завтра, 14:00 – 18:00',
  'Выходные, 12:00 – 18:00',
];

export const DELIVERY_SLOT_OPTIONS = [
  { value: 'Сегодня, 16:00 – 20:00', label: { ru: 'Сегодня, 16:00 – 20:00', hy: 'Այսօր, 16:00 – 20:00', en: 'Today, 16:00 – 20:00' } },
  { value: 'Завтра, 10:00 – 14:00', label: { ru: 'Завтра, 10:00 – 14:00', hy: 'Վաղը, 10:00 – 14:00', en: 'Tomorrow, 10:00 – 14:00' } },
  { value: 'Завтра, 14:00 – 18:00', label: { ru: 'Завтра, 14:00 – 18:00', hy: 'Վաղը, 14:00 – 18:00', en: 'Tomorrow, 14:00 – 18:00' } },
  { value: 'Выходные, 12:00 – 18:00', label: { ru: 'Выходные, 12:00 – 18:00', hy: 'Հանգստյան օրեր, 12:00 – 18:00', en: 'Weekend, 12:00 – 18:00' } },
];

export const FEEDBACK_CATEGORIES = [
  { id: 'BUG', label: { ru: 'Ошибка (Bug)', hy: 'Սխալ (Bug)', en: 'Bug report' } },
  { id: 'IDEA', label: { ru: 'Идея / улучшение', hy: 'Գաղափար / բարելավում', en: 'Idea / improvement' } },
  { id: 'PAYMENT', label: { ru: 'Платежи / банки', hy: 'Վճարումներ / բանկեր', en: 'Payments / banks' } },
  { id: 'QUESTION', label: { ru: 'Вопрос разработчику', hy: 'Հարց ծրագրավորողին', en: 'Question for developer' } },
];

export function formatAmd(amount) {
  const num = Number(amount || 0);
  return `${new Intl.NumberFormat('ru-RU').format(Math.round(num))} ֏`;
}

export function detectCardBrand(digits) {
  if (digits.startsWith('220')) return 'Мир';
  if (digits.startsWith('4')) return 'Visa';
  if (digits.startsWith('5')) return 'Mastercard';
  if (digits.startsWith('9')) return 'ArCa';
  return 'Visa';
}

export function formatAddress(addr) {
  if (!addr) return '';
  return [
    addr.country,
    addr.region,
    addr.city || addr.village,
    addr.street,
    addr.houseNumber ? `д. ${addr.houseNumber}${addr.houseDrop ? `/${addr.houseDrop}` : ''}` : '',
    addr.building ? `корп. ${addr.building}` : '',
    addr.floor ? `эт. ${addr.floor}` : '',
    addr.apartment ? `кв. ${addr.apartment}` : '',
    addr.number ? `№ ${addr.number}` : '',
  ]
    .filter(Boolean)
    .join(', ');
}
