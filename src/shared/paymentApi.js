import { DEFAULT_BACKEND_URL } from './constants.js';
import { getCurrentIdToken } from './firebase.js';

function resolveBaseUrl(customBase) {
  return (customBase ?? DEFAULT_BACKEND_URL).trim().replace(/\/+$/, '');
}

export async function initOnlinePayment({
  method,
  orderId,
  orderNumber,
  amountAmd,
  email,
  language = 'ru',
  baseUrl,
}) {
  if (method !== 'IDRAM' && method !== 'AMERIABANK') {
    return { status: 'error', message: 'Выбран способ оплаты без онлайн-шлюза.' };
  }
  const root = resolveBaseUrl(baseUrl);
  const endpointPath =
    method === 'IDRAM' ? '/api/payments/idram/create' : '/api/payments/ameriabank/init';
  const idToken = await getCurrentIdToken();
  const payload = {
    orderId,
    orderNumber,
    amountAmd: Number(amountAmd || 0),
    email: email || '',
    language: String(language || 'ru').toLowerCase(),
    ...(method === 'AMERIABANK'
      ? {
          numericOrderId: Date.now() % 1_000_000_000,
          description: `Заказ ${orderNumber} — Стиль Моды`,
        }
      : {}),
  };

  try {
    const headers = { 'Content-Type': 'application/json' };
    if (idToken) headers.Authorization = `Bearer ${idToken}`;
    const res = await fetch(`${root}${endpointPath}`, {
      method: 'POST',
      headers,
      body: JSON.stringify(payload),
    });
    const data = await res.json().catch(() => ({}));
    if (res.ok && data?.checkoutUrl) {
      return {
        status: 'ready',
        checkoutUrl: data.checkoutUrl,
        paymentId: data.paymentId || '',
      };
    }
    if (res.status === 503) {
      return {
        status: 'not_configured',
        message:
          data?.error ||
          `Платёжный шлюз ${method} не настроен на сервере (добавьте ключи в backend/.env).`,
      };
    }
    if (res.status === 401) {
      return {
        status: 'not_configured',
        message:
          data?.error || 'Для онлайн-оплаты требуется вход через Firebase Auth (ID Token).',
      };
    }
    return {
      status: 'error',
      message: data?.error || `Ошибка платёжного сервиса (HTTP ${res.status}).`,
    };
  } catch (err) {
    return {
      status: 'not_configured',
      message: `Сервер платежей (${root || '/api'}) сейчас недоступен. Запустите backend/server.js или настройте HTTPS.`,
      detail: err?.message || '',
    };
  }
}

export async function dispatchOrderPush({
  orderId,
  orderNumber,
  userId,
  status,
  statusLabel,
  pickupCode,
  tokens = [],
  baseUrl,
}) {
  const root = resolveBaseUrl(baseUrl);
  const idToken = await getCurrentIdToken();
  try {
    const headers = { 'Content-Type': 'application/json' };
    if (idToken) {
      headers.Authorization = `Bearer ${idToken}`;
      headers['X-Firebase-Auth'] = idToken;
    }
    const res = await fetch(`${root}/api/push/order-status`, {
      method: 'POST',
      headers,
      body: JSON.stringify({ orderId, orderNumber, userId, status, statusLabel, pickupCode, tokens }),
    });
    const data = await res.json().catch(() => ({}));
    return { ok: res.ok, sentCount: data?.sentCount || 0, error: data?.error || '' };
  } catch {
    return { ok: false, sentCount: 0, error: 'Push-сервер недоступен' };
  }
}

export async function checkBackendHealth(baseUrl) {
  const root = resolveBaseUrl(baseUrl);
  try {
    const res = await fetch(`${root}/api/health`);
    if (!res.ok) return { online: false };
    const data = await res.json().catch(() => ({}));
    return { online: true, ...data };
  } catch {
    return { online: false };
  }
}

export async function requestCardPayout({
  payoutId,
  cardId,
  bankName,
  brand,
  last4,
  holderName,
  amountAmd,
  note = '',
  baseUrl,
}) {
  const root = resolveBaseUrl(baseUrl);
  const idToken = await getCurrentIdToken();
  try {
    const headers = { 'Content-Type': 'application/json' };
    if (idToken) {
      headers.Authorization = `Bearer ${idToken}`;
      headers['X-Firebase-Auth'] = idToken;
    }
    const res = await fetch(`${root}/api/payouts/transfer`, {
      method: 'POST',
      headers,
      body: JSON.stringify({
        payoutId,
        cardId,
        bankName,
        brand,
        last4,
        holderName,
        amountAmd: Math.round(Number(amountAmd || 0)),
        note,
      }),
    });
    const data = await res.json().catch(() => ({}));
    if (res.ok && data?.ok) {
      return {
        status: data.status || 'PROCESSING',
        externalRef: data.externalRef || '',
        message: 'Перевод отправлен через банковский шлюз.',
      };
    }
    if (res.status === 503 || data?.code === 'not_configured') {
      return {
        status: 'PENDING_BANK_API',
        message:
          data?.error ||
          'Банковский API выплат не подключён. Заявка сохранена со статусом «Ожидает API банка».',
      };
    }
    return {
      status: 'FAILED',
      message: data?.error || `Ошибка перевода (HTTP ${res.status}).`,
    };
  } catch {
    return {
      status: 'PENDING_BANK_API',
      message:
        'Сервер выплат недоступен. Заявка сохранена в истории со статусом «Ожидает API банка».',
    };
  }
}
