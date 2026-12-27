import { DEFAULT_BACKEND_URL } from './constants.js';
import { getCurrentIdToken } from './firebase.js';

function resolveBaseUrl(customBase) {
  return (customBase ?? DEFAULT_BACKEND_URL).trim().replace(/\/+$/, '');
}

async function postJson(path, body, { withAuth = true, baseUrl } = {}) {
  const root = resolveBaseUrl(baseUrl);
  const headers = { 'Content-Type': 'application/json' };
  if (withAuth) {
    const idToken = await getCurrentIdToken();
    if (idToken) {
      headers.Authorization = `Bearer ${idToken}`;
      headers['X-Firebase-Auth'] = idToken;
    }
  }
  try {
    const res = await fetch(`${root}${path}`, {
      method: 'POST',
      headers,
      body: JSON.stringify(body),
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      return { ok: false, status: res.status, error: data?.error || '' };
    }
    return { ok: true, data };
  } catch {
    return { ok: false, status: 0, error: 'SMTP-сервер недоступен' };
  }
}

export async function notifyAdminChatMail({ senderName, subject, contextTitle, text, baseUrl }) {
  return postJson(
    '/api/mail/admin-chat',
    { senderName, subject, contextTitle, text },
    { withAuth: true, baseUrl }
  );
}

export async function notifyRegistrationWelcomeMail({ displayName, baseUrl }) {
  return postJson('/api/mail/welcome', { displayName }, { withAuth: true, baseUrl });
}

export async function requestPasswordResetMail({ email, baseUrl }) {
  return postJson('/api/mail/password-reset', { email }, { withAuth: false, baseUrl });
}
