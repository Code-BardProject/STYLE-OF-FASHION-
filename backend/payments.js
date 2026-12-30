import crypto from 'node:crypto';

export function isIdramConfigured() {
  return Boolean(process.env.IDRAM_REC_ACCOUNT && process.env.IDRAM_SECRET_KEY);
}

export function isAmeriabankConfigured() {
  return Boolean(
    process.env.AMERIABANK_CLIENT_ID &&
      process.env.AMERIABANK_USERNAME &&
      process.env.AMERIABANK_PASSWORD
  );
}

/**
 * Формирует URL перенаправления для оплаты Idram (AMD).
 * Для боевой формы POST на banking.idram.am рекомендуется возвращать также подписанные поля.
 */
export function createIdramPayment({ orderId, orderNumber, amountAmd, email = '', language = 'ru' }) {
  if (!isIdramConfigured()) {
    return {
      ok: false,
      status: 503,
      error: 'Idram не настроен: заполните IDRAM_REC_ACCOUNT и IDRAM_SECRET_KEY в backend/.env.',
    };
  }
  const amount = Number(amountAmd || 0).toFixed(2);
  const publicBase = (process.env.PAYMENT_PUBLIC_BASE_URL || 'https://fashionstylee.duckdns.org').replace(/\/+$/, '');
  const langMap = { ru: 'RU', hy: 'AM', en: 'EN' };
  const params = new URLSearchParams({
    EDP_LANGUAGE: langMap[language] || 'RU',
    EDP_REC_ACCOUNT: process.env.IDRAM_REC_ACCOUNT,
    EDP_DESCRIPTION: `Order ${orderNumber} - Stil Mody`,
    EDP_AMOUNT: amount,
    EDP_BILL_NO: String(orderId),
    EDP_EMAIL: String(email || ''),
    SUCCESS_URL: `${publicBase}/?payment=success&orderId=${encodeURIComponent(orderId)}`,
    FAIL_URL: `${publicBase}/?payment=fail&orderId=${encodeURIComponent(orderId)}`,
  });
  const baseUrl = process.env.IDRAM_PAYMENT_URL || 'https://banking.idram.am/Payment/GetPayment';
  return {
    ok: true,
    paymentId: String(orderId),
    checkoutUrl: `${baseUrl}?${params.toString()}`,
  };
}

/**
 * Проверяет MD5-подпись EDP_CHECKSUM от сервера Idram (RESULT_URL).
 */
export function verifyIdramChecksum(body) {
  if (!isIdramConfigured()) return false;
  const raw = [
    process.env.IDRAM_REC_ACCOUNT,
    body.EDP_AMOUNT,
    process.env.IDRAM_SECRET_KEY,
    body.EDP_BILL_NO,
    body.EDP_PAYER_ACCOUNT,
    body.EDP_TRANS_ID,
    body.EDP_TRANS_DATE,
  ].join(':');
  const expected = crypto.createHash('md5').update(raw, 'utf8').digest('hex').toUpperCase();
  const received = String(body.EDP_CHECKSUM || '').toUpperCase();
  if (!expected || expected.length !== received.length) return false;
  return crypto.timingSafeEqual(Buffer.from(expected), Buffer.from(received));
}

/**
 * Инициализирует платёж через Ameriabank vPOS 3.1 (InitPayment).
 */
export async function initAmeriabankPayment({
  orderId,
  orderNumber,
  numericOrderId,
  amountAmd,
  description,
  language = 'ru',
}) {
  if (!isAmeriabankConfigured()) {
    return {
      ok: false,
      status: 503,
      error:
        'Ameriabank vPOS не настроен: заполните AMERIABANK_CLIENT_ID / USERNAME / PASSWORD в backend/.env.',
    };
  }
  const publicBase = (process.env.PAYMENT_PUBLIC_BASE_URL || 'https://fashionstylee.duckdns.org').replace(/\/+$/, '');
  const apiBase = (process.env.AMERIABANK_API_BASE || 'https://services.ameriabank.am/VPOS/api/VPOS').replace(/\/+$/, '');
  const payUrl = process.env.AMERIABANK_PAY_URL || 'https://services.ameriabank.am/VPOS/Payments/Pay';
  const langMap = { ru: 'ru', hy: 'am', en: 'en' };

  const res = await fetch(`${apiBase}/InitPayment`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      ClientID: process.env.AMERIABANK_CLIENT_ID,
      Username: process.env.AMERIABANK_USERNAME,
      Password: process.env.AMERIABANK_PASSWORD,
      Currency: '051', // AMD
      Description: description || `Заказ ${orderNumber} — Стиль Моды`,
      OrderID: Number(numericOrderId || Date.now() % 1_000_000_000),
      Amount: Number(amountAmd || 0),
      BackURL: `${publicBase}/api/payments/ameriabank/callback?orderId=${encodeURIComponent(orderId)}`,
      Opaque: String(orderId),
      Lang: langMap[language] || 'ru',
    }),
  });

  const data = await res.json().catch(() => ({}));
  if (!res.ok || data?.ResponseCode !== 1 || !data?.PaymentID) {
    return {
      ok: false,
      status: 502,
      error: data?.ResponseMessage || 'Не удалось инициализировать оплату Ameriabank vPOS.',
    };
  }

  return {
    ok: true,
    paymentId: data.PaymentID,
    checkoutUrl: `${payUrl}?id=${encodeURIComponent(data.PaymentID)}&lang=${langMap[language] || 'ru'}`,
  };
}

export async function verifyAmeriabankPayment(paymentId) {
  if (!isAmeriabankConfigured() || !paymentId) {
    return { ok: false, paid: false };
  }
  const apiBase = (process.env.AMERIABANK_API_BASE || 'https://services.ameriabank.am/VPOS/api/VPOS').replace(/\/+$/, '');
  const res = await fetch(`${apiBase}/GetPaymentDetails`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      PaymentID: String(paymentId),
      Username: process.env.AMERIABANK_USERNAME,
      Password: process.env.AMERIABANK_PASSWORD,
    }),
  });
  const data = await res.json().catch(() => ({}));
  const paid = data?.ResponseCode === '00' && Number(data?.OrderStatus) === 2;
  return { ok: res.ok, paid, raw: data };
}

export function isPayoutApiConfigured() {
  return Boolean(process.env.PAYOUT_API_URL && process.env.PAYOUT_API_KEY);
}

function isSafeHttpsUrl(rawUrl) {
  try {
    const parsed = new URL(String(rawUrl || '').trim());
    if (parsed.protocol !== 'https:') return false;
    const host = parsed.hostname.toLowerCase();
    if (
      host === 'localhost' ||
      host === '127.0.0.1' ||
      host === '::1' ||
      host.startsWith('10.') ||
      host.startsWith('192.168.') ||
      host.startsWith('169.254.') ||
      /^172\.(1[6-9]|2\d|3[01])\./.test(host)
    ) {
      return false;
    }
    return true;
  } catch {
    return false;
  }
}

/**
 * Выполняет реальный перевод средств на карту администратора через настроенный Payout API банка (A2C / Card-to-Card).
 * Без PAYOUT_API_URL и PAYOUT_API_KEY честно возвращает 503 (перевод не имитируется).
 */
export async function executeCardPayout({
  payoutId,
  amountAmd,
  cardId,
  bankName,
  brand,
  last4,
  holderName,
  note = '',
}) {
  if (!isPayoutApiConfigured()) {
    return {
      ok: false,
      status: 503,
      code: 'not_configured',
      error:
        'Банковский API выплат не подключён. Заполните PAYOUT_API_URL и PAYOUT_API_KEY в backend/.env для реальных переводов на карту.',
    };
  }
  const payoutUrl = String(process.env.PAYOUT_API_URL || '').trim();
  if (!isSafeHttpsUrl(payoutUrl)) {
    return {
      ok: false,
      status: 500,
      code: 'invalid_url',
      error: 'PAYOUT_API_URL должен быть безопасным внешним HTTPS-адресом банка.',
    };
  }

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 15000);
  try {
    const res = await fetch(payoutUrl, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${process.env.PAYOUT_API_KEY}`,
        'X-Idempotency-Key': String(payoutId),
      },
      body: JSON.stringify({
        payoutId: String(payoutId),
        amount: Math.round(Number(amountAmd || 0)),
        currency: 'AMD',
        destination: {
          cardId: String(cardId),
          bankName: String(bankName || ''),
          brand: String(brand || ''),
          last4: String(last4 || ''),
          holderName: String(holderName || ''),
        },
        note: String(note || '').slice(0, 200),
      }),
      signal: controller.signal,
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      return {
        ok: false,
        status: res.status >= 400 && res.status < 600 ? res.status : 502,
        code: 'bank_rejected',
        error: data?.error || data?.message || `Банковский шлюз отклонил перевод (HTTP ${res.status}).`,
      };
    }
    const status = data?.status === 'PAID' || data?.paid === true ? 'PAID' : 'PROCESSING';
    return {
      ok: true,
      status,
      externalRef: String(data?.reference || data?.transferId || data?.id || '').slice(0, 120),
    };
  } catch (err) {
    return {
      ok: false,
      status: 502,
      code: 'network_error',
      error: err?.name === 'AbortError' ? 'Таймаут ответа от банковского шлюза.' : 'Ошибка соединения с банковским шлюзом.',
    };
  } finally {
    clearTimeout(timeout);
  }
}
