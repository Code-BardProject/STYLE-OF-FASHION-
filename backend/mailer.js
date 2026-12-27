import nodemailer from 'nodemailer';

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function isSmtpConfigured() {
  return Boolean(
    process.env.SMTP_HOST?.trim() &&
      process.env.SMTP_USER?.trim() &&
      process.env.SMTP_PASS?.trim()
  );
}

function getAdminRecipient() {
  return (
    process.env.ADMIN_NOTIFICATION_EMAIL?.trim() ||
    process.env.BOOTSTRAPPED_ADMIN_EMAIL?.trim() ||
    'tarukian71@gmail.com'
  );
}

function getFromAddress() {
  const from = process.env.SMTP_FROM?.trim() || process.env.SMTP_USER?.trim() || '';
  if (!from) return 'Стиль Моды <no-reply@fashionstylee.duckdns.org>';
  return from.includes('<') ? from : `Стиль Моды <${from}>`;
}

let cachedTransporter = null;

function getTransporter() {
  if (!isSmtpConfigured()) return null;
  if (cachedTransporter) return cachedTransporter;
  const port = Number(process.env.SMTP_PORT || 587);
  const secureEnv = String(process.env.SMTP_SECURE || '').trim().toLowerCase();
  // Port 587 always uses STARTTLS (secure: false); implicit SSL (secure: true) is for port 465
  const secure = port === 465 ? true : port === 587 ? false : secureEnv === 'true' || secureEnv === '1';

  cachedTransporter = nodemailer.createTransport({
    host: process.env.SMTP_HOST.trim(),
    port,
    secure,
    auth: {
      user: process.env.SMTP_USER.trim(),
      pass: process.env.SMTP_PASS.trim(),
    },
  });
  return cachedTransporter;
}

function wrapEmailLayout(title, bodyHtml) {
  return `
  <div style="margin:0;padding:24px;background:#f7f4ee;font-family:Arial,Helvetica,sans-serif;color:#1a221d;">
    <div style="max-width:560px;margin:0 auto;background:#fcfbf8;border:1px solid #dfd8cb;border-radius:16px;overflow:hidden;">
      <div style="background:#0e1310;padding:20px 24px;border-bottom:2px solid #d1ae78;">
        <div style="font-family:Georgia,serif;font-size:20px;letter-spacing:0.16em;color:#f6f2ea;">СТИЛЬ МОДЫ</div>
        <div style="font-family:Georgia,serif;font-size:11px;letter-spacing:0.18em;color:#d1ae78;margin-top:4px;">МЕБЕЛЬНЫЙ ДОМ · ЕРЕВАН</div>
      </div>
      <div style="padding:24px;">
        <h2 style="margin:0 0 12px;font-family:Georgia,serif;font-size:22px;color:#1a221d;">${escapeHtml(title)}</h2>
        ${bodyHtml}
      </div>
      <div style="padding:14px 24px;background:#efece6;border-top:1px solid #dfd8cb;font-size:12px;color:#666057;">
        fashionstylee.duckdns.org · Автоматическое уведомление «Стиль Моды»
      </div>
    </div>
  </div>`;
}

export async function sendAdminChatEmail({ senderName, senderEmail, subject, contextTitle, text }) {
  const transporter = getTransporter();
  if (!transporter) {
    return { ok: false, status: 503, error: 'SMTP не настроен на сервере (backend/.env).' };
  }
  const to = getAdminRecipient();
  const safeName = String(senderName || 'Покупатель').trim().slice(0, 100);
  const safeEmail = String(senderEmail || '').trim().slice(0, 160);
  const safeSubject = String(subject || 'Новое сообщение в чате').trim().slice(0, 160);
  const safeContext = String(contextTitle || '').trim().slice(0, 160);
  const safeText = String(text || '').trim().slice(0, 2000);

  const html = wrapEmailLayout(
    'Новое сообщение от покупателя',
    `
      <p style="margin:0 0 8px;font-size:14px;"><strong>От:</strong> ${escapeHtml(safeName)}${safeEmail ? ` (${escapeHtml(safeEmail)})` : ''}</p>
      <p style="margin:0 0 8px;font-size:14px;"><strong>Тема:</strong> ${escapeHtml(safeSubject)}</p>
      ${safeContext ? `<p style="margin:0 0 12px;font-size:14px;"><strong>Контекст:</strong> ${escapeHtml(safeContext)}</p>` : ''}
      <div style="padding:14px;background:#efece6;border-left:3px solid #c85a32;border-radius:8px;font-size:14px;line-height:1.5;white-space:pre-wrap;">${escapeHtml(safeText)}</div>
    `
  );

  await transporter.sendMail({
    from: getFromAddress(),
    to,
    replyTo: safeEmail || undefined,
    subject: `[Чат Стиль Моды] ${safeSubject} — ${safeName}`,
    text: `Новое сообщение от ${safeName}${safeEmail ? ` (${safeEmail})` : ''}\nТема: ${safeSubject}\n${safeContext ? `Контекст: ${safeContext}\n` : ''}\n${safeText}`,
    html,
  });
  return { ok: true };
}

export async function sendRegistrationEmails({ displayName, email }) {
  const transporter = getTransporter();
  if (!transporter) {
    return { ok: false, status: 503, error: 'SMTP не настроен на сервере (backend/.env).' };
  }
  const safeName = String(displayName || 'Покупатель').trim().slice(0, 100);
  const safeEmail = String(email || '').trim().slice(0, 160);
  const siteUrl = (process.env.PAYMENT_PUBLIC_BASE_URL || 'https://fashionstylee.duckdns.org').replace(/\/+$/, '');

  const userHtml = wrapEmailLayout(
    'Добро пожаловать в «Стиль Моды»!',
    `
      <p style="margin:0 0 12px;font-size:14px;line-height:1.6;">Здравствуйте, <strong>${escapeHtml(safeName)}</strong>!</p>
      <p style="margin:0 0 16px;font-size:14px;line-height:1.6;">Ваш аккаунт на сайте <strong>Стиль Моды</strong> успешно создан. Теперь вы можете сохранять избранное, оформлять заказы и общаться с администратором.</p>
      <a href="${escapeHtml(siteUrl)}" style="display:inline-block;padding:12px 22px;background:#c85a32;color:#ffffff;text-decoration:none;border-radius:999px;font-weight:bold;font-size:14px;">Открыть магазин</a>
    `
  );

  const adminHtml = wrapEmailLayout(
    'Новая регистрация на сайте',
    `
      <p style="margin:0 0 8px;font-size:14px;"><strong>Имя:</strong> ${escapeHtml(safeName)}</p>
      <p style="margin:0 0 8px;font-size:14px;"><strong>Email:</strong> ${escapeHtml(safeEmail)}</p>
      <p style="margin:0;font-size:13px;color:#666057;">Пользователь успешно зарегистрировался в системе «Стиль Моды».</p>
    `
  );

  const tasks = [];
  if (safeEmail) {
    tasks.push(
      transporter.sendMail({
        from: getFromAddress(),
        to: safeEmail,
        subject: 'Добро пожаловать в «Стиль Моды»',
        text: `Здравствуйте, ${safeName}! Ваш аккаунт в «Стиль Моды» успешно создан. Перейдите в магазин: ${siteUrl}`,
        html: userHtml,
      })
    );
  }
  tasks.push(
    transporter.sendMail({
      from: getFromAddress(),
      to: getAdminRecipient(),
      subject: `[Регистрация] ${safeName} (${safeEmail})`,
      text: `Новая регистрация на сайте «Стиль Моды».\nИмя: ${safeName}\nEmail: ${safeEmail}`,
      html: adminHtml,
    })
  );

  await Promise.allSettled(tasks);
  return { ok: true };
}

export async function sendPasswordResetEmail({ email, resetLink }) {
  const transporter = getTransporter();
  if (!transporter) {
    return { ok: false, status: 503, error: 'SMTP не настроен на сервере (backend/.env).' };
  }
  const safeEmail = String(email || '').trim().slice(0, 160);
  const safeLink = String(resetLink || '').trim();
  const html = wrapEmailLayout(
    'Восстановление пароля',
    `
      <p style="margin:0 0 12px;font-size:14px;line-height:1.6;">Мы получили запрос на сброс пароля для аккаунта <strong>${escapeHtml(safeEmail)}</strong>.</p>
      <p style="margin:0 0 18px;font-size:14px;line-height:1.6;">Нажмите на кнопку ниже, чтобы задать новый пароль. Если вы не запрашивали сброс, просто проигнорируйте это письмо.</p>
      <a href="${escapeHtml(safeLink)}" style="display:inline-block;padding:12px 22px;background:#0e1310;color:#d1ae78;border:1px solid #d1ae78;text-decoration:none;border-radius:999px;font-weight:bold;font-size:14px;">Сбросить пароль</a>
    `
  );

  await transporter.sendMail({
    from: getFromAddress(),
    to: safeEmail,
    subject: 'Восстановление пароля — Стиль Моды',
    text: `Для сброса пароля в «Стиль Моды» перейдите по ссылке:\n${safeLink}\n\nЕсли вы не запрашивали сброс пароля, просто проигнорируйте это письмо.`,
    html,
  });
  return { ok: true };
}
