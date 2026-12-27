import 'dotenv/config';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import express from 'express';
import cors from 'cors';
import admin from 'firebase-admin';
import { getFirestore } from 'firebase-admin/firestore';
import {
  createIdramPayment,
  initAmeriabankPayment,
  isAmeriabankConfigured,
  isIdramConfigured,
  verifyAmeriabankPayment,
  verifyIdramChecksum,
} from './payments.js';
import {
  isSmtpConfigured,
  sendAdminChatEmail,
  sendPasswordResetEmail,
  sendRegistrationEmails,
} from './mailer.js';

const app = express();
const PORT = Number(process.env.PORT || 8787);
const DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  'ai-studio-android-krona-a25066f0-9b58-4161-8bb2-cd1a347363d2';
const ADMIN_EMAIL = (process.env.BOOTSTRAPPED_ADMIN_EMAIL || 'tarukian71@gmail.com').toLowerCase();

const allowedOrigins = (process.env.CORS_ORIGIN || '')
  .split(',')
  .map((s) => s.trim())
  .filter(Boolean);

app.use(
  cors({
    origin: allowedOrigins.length ? allowedOrigins : true,
    credentials: true,
  })
);
app.use(express.json({ limit: '1mb' }));
app.use(express.urlencoded({ extended: false }));

const __dirname = path.dirname(fileURLToPath(import.meta.url));
app.use(
  '/apk',
  express.static(path.resolve(__dirname, '../apk'), {
    setHeaders(res, filePath) {
      if (filePath.toLowerCase().endsWith('.apk')) {
        const filename = path.basename(filePath);
        res.setHeader('Content-Type', 'application/vnd.android.package-archive');
        res.setHeader(
          'Content-Disposition',
          `attachment; filename*=UTF-8''${encodeURIComponent(filename)}`
        );
      }
    },
  })
);

let firebaseReady = false;
let firestore = null;
try {
  if (!admin.apps.length) {
    admin.initializeApp({
      projectId: process.env.FIREBASE_PROJECT_ID || 'gen-lang-client-0810010808',
    });
  }
  firestore = getFirestore(DATABASE_ID);
  firebaseReady = true;
} catch {
  firebaseReady = false;
}

function extractIdToken(req) {
  const authHeader = String(req.headers.authorization || '');
  if (authHeader.startsWith('Bearer ')) return authHeader.slice(7).trim();
  return String(req.headers['x-firebase-auth'] || '').trim();
}

async function requireFirebaseUser(req, res, next) {
  if (!firebaseReady) {
    return res.status(503).json({ error: 'Firebase Admin SDK не настроен на сервере.' });
  }
  const token = extractIdToken(req);
  if (!token) {
    return res.status(401).json({ error: 'Требуется Firebase ID Token.' });
  }
  try {
    req.firebaseUser = await admin.auth().verifyIdToken(token);
    return next();
  } catch {
    return res.status(401).json({ error: 'Недействительный Firebase ID Token.' });
  }
}

async function isAdminUser(decoded) {
  if (decoded?.email_verified && String(decoded.email || '').toLowerCase() === ADMIN_EMAIL) {
    return true;
  }
  if (!firestore || !decoded?.uid) return false;
  const doc = await firestore.collection('admins').doc(decoded.uid).get();
  return doc.exists;
}

app.get('/api/health', (_req, res) => {
  res.json({
    ok: true,
    service: 'stil-mody-backend',
    firebaseReady,
    idramConfigured: isIdramConfigured(),
    ameriabankConfigured: isAmeriabankConfigured(),
    smtpConfigured: isSmtpConfigured(),
  });
});

app.post('/api/payments/idram/create', requireFirebaseUser, async (req, res) => {
  const { orderId, orderNumber, amountAmd, email, language } = req.body || {};
  if (!orderId || !orderNumber || !(Number(amountAmd) > 0)) {
    return res.status(400).json({ error: 'Некорректные параметры заказа.' });
  }
  const result = createIdramPayment({ orderId, orderNumber, amountAmd, email, language });
  if (!result.ok) return res.status(result.status || 400).json({ error: result.error });
  return res.json({ checkoutUrl: result.checkoutUrl, paymentId: result.paymentId });
});

app.post('/api/payments/idram/result', async (req, res) => {
  if (req.body?.EDP_PRECHECK === 'YES') {
    return res.status(200).send('OK');
  }
  if (!verifyIdramChecksum(req.body || {})) {
    return res.status(400).send('INVALID_CHECKSUM');
  }
  const orderId = String(req.body?.EDP_BILL_NO || '');
  if (firestore && orderId) {
    await firestore.collection('orders').doc(orderId).update({
      paymentStatus: 'PAID',
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }
  return res.status(200).send('OK');
});

app.post('/api/payments/ameriabank/init', requireFirebaseUser, async (req, res) => {
  const { orderId, orderNumber, numericOrderId, amountAmd, description, language } = req.body || {};
  if (!orderId || !orderNumber || !(Number(amountAmd) > 0)) {
    return res.status(400).json({ error: 'Некорректные параметры заказа.' });
  }
  try {
    const result = await initAmeriabankPayment({
      orderId,
      orderNumber,
      numericOrderId,
      amountAmd,
      description,
      language,
    });
    if (!result.ok) return res.status(result.status || 502).json({ error: result.error });
    return res.json({ checkoutUrl: result.checkoutUrl, paymentId: result.paymentId });
  } catch (err) {
    return res.status(502).json({ error: err?.message || 'Ошибка связи с Ameriabank vPOS.' });
  }
});

app.get('/api/payments/ameriabank/callback', async (req, res) => {
  const orderId = String(req.query.orderId || req.query.opaque || '');
  const paymentId = String(req.query.paymentID || req.query.PaymentID || '');
  const publicBase = (process.env.PAYMENT_PUBLIC_BASE_URL || 'https://fashionstylee.duckdns.org').replace(/\/+$/, '');
  const check = await verifyAmeriabankPayment(paymentId);
  if (firestore && orderId) {
    await firestore.collection('orders').doc(orderId).update({
      paymentStatus: check.paid ? 'PAID' : 'FAILED',
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }
  return res.redirect(`${publicBase}/?payment=${check.paid ? 'success' : 'fail'}&orderId=${encodeURIComponent(orderId)}`);
});

app.post('/api/push/order-status', requireFirebaseUser, async (req, res) => {
  if (!(await isAdminUser(req.firebaseUser))) {
    return res.status(403).json({ error: 'Доступно только администраторам.' });
  }
  const { orderId, orderNumber, statusLabel, pickupCode, tokens } = req.body || {};
  const list = Array.isArray(tokens) ? tokens.filter((t) => typeof t === 'string' && t.length > 10) : [];
  if (list.length === 0) {
    return res.json({ sentCount: 0 });
  }
  const response = await admin.messaging().sendEachForMulticast({
    tokens: list,
    notification: {
      title: `Заказ ${orderNumber || orderId}: ${statusLabel || 'обновлён'}`,
      body: pickupCode ? `Код самовывоза: ${pickupCode}` : 'Откройте «Стиль Моды», чтобы увидеть детали.',
    },
    data: { orderId: String(orderId || ''), orderNumber: String(orderNumber || '') },
  });
  return res.json({ sentCount: response.successCount });
});

app.post('/api/mail/admin-chat', requireFirebaseUser, async (req, res) => {
  if (!isSmtpConfigured()) {
    return res.status(503).json({ error: 'SMTP не настроен на сервере.' });
  }
  const { senderName, subject, contextTitle, text } = req.body || {};
  const cleanText = String(text || '').trim();
  if (!cleanText) {
    return res.status(400).json({ error: 'Пустое сообщение.' });
  }
  try {
    await sendAdminChatEmail({
      senderName: senderName || req.firebaseUser.name || 'Покупатель',
      senderEmail: req.firebaseUser.email || '',
      subject: subject || 'Новое сообщение в чате',
      contextTitle: contextTitle || '',
      text: cleanText,
    });
    return res.json({ ok: true });
  } catch (err) {
    return res.status(502).json({ error: err?.message || 'Не удалось отправить письмо через SMTP.' });
  }
});

app.post('/api/mail/welcome', requireFirebaseUser, async (req, res) => {
  if (!isSmtpConfigured()) {
    return res.status(503).json({ error: 'SMTP не настроен на сервере.' });
  }
  const { displayName } = req.body || {};
  try {
    await sendRegistrationEmails({
      displayName: displayName || req.firebaseUser.name || 'Покупатель',
      email: req.firebaseUser.email || '',
    });
    return res.json({ ok: true });
  } catch (err) {
    return res.status(502).json({ error: err?.message || 'Не удалось отправить письмо регистрации.' });
  }
});

app.post('/api/mail/password-reset', async (req, res) => {
  if (!firebaseReady || !isSmtpConfigured()) {
    return res.status(503).json({ error: 'SMTP или Firebase Admin SDK не настроен на сервере.' });
  }
  const email = String(req.body?.email || '').trim().toLowerCase();
  if (!email || !email.includes('@')) {
    return res.status(400).json({ error: 'Введите корректный адрес электронной почты.' });
  }
  const publicBase = (process.env.PAYMENT_PUBLIC_BASE_URL || 'https://fashionstylee.duckdns.org').replace(/\/+$/, '');
  try {
    const resetLink = await admin.auth().generatePasswordResetLink(email, {
      url: publicBase,
    });
    await sendPasswordResetEmail({ email, resetLink });
    return res.json({ ok: true });
  } catch (err) {
    // Do not leak whether the email exists in Firebase Auth
    if (err?.code === 'auth/user-not-found') {
      return res.json({ ok: true });
    }
    return res.status(502).json({ error: 'Не удалось отправить письмо восстановления через SMTP.' });
  }
});

app.listen(PORT, '0.0.0.0', () => {
  console.log(`[stil-mody-backend] запущен на порту ${PORT}`);
});
