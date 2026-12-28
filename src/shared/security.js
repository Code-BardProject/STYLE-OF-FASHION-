// Безопасность приложения: PIN-код (SHA-256 через Web Crypto API) + WebAuthn (Face ID / Touch ID / Windows Hello)

export async function hashPin(pin, salt = 'stilmody_v1') {
  const clean = String(pin || '').trim();
  const input = `${salt}:${clean}`;
  if (typeof crypto !== 'undefined' && crypto.subtle) {
    const data = new TextEncoder().encode(input);
    const buf = await crypto.subtle.digest('SHA-256', data);
    return Array.from(new Uint8Array(buf))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  }
  // Fallback для небезопасного HTTP localhost без subtle
  let hash = 0;
  for (let i = 0; i < input.length; i += 1) {
    hash = (hash * 31 + input.charCodeAt(i)) >>> 0;
  }
  return `fb_${hash.toString(16)}`;
}

export function isBiometricSupported() {
  return (
    typeof window !== 'undefined' &&
    Boolean(window.PublicKeyCredential) &&
    typeof navigator?.credentials?.create === 'function'
  );
}

export async function isPlatformAuthenticatorAvailable() {
  if (!isBiometricSupported()) return false;
  try {
    return await window.PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable();
  } catch {
    return false;
  }
}

function randomChallenge(len = 32) {
  const arr = new Uint8Array(len);
  crypto.getRandomValues(arr);
  return arr;
}

function bufToBase64(buf) {
  const bytes = new Uint8Array(buf);
  let binary = '';
  for (let i = 0; i < bytes.byteLength; i += 1) binary += String.fromCharCode(bytes[i]);
  return btoa(binary);
}

function base64ToBuf(str) {
  const binary = atob(str);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) bytes[i] = binary.charCodeAt(i);
  return bytes.buffer;
}

export async function enrollBiometric(userLabel = 'Администратор Стиль Моды') {
  if (!isBiometricSupported()) {
    return { ok: false, error: 'Браузер не поддерживает биометрию WebAuthn (Face ID / отпечаток).' };
  }
  try {
    const credential = await navigator.credentials.create({
      publicKey: {
        challenge: randomChallenge(),
        rp: {
          name: 'Стиль Моды',
          id: window.location.hostname || 'localhost',
        },
        user: {
          id: randomChallenge(16),
          name: userLabel,
          displayName: userLabel,
        },
        pubKeyCredParams: [
          { type: 'public-key', alg: -7 }, // ES256
          { type: 'public-key', alg: -257 }, // RS256
        ],
        authenticatorSelection: {
          authenticatorAttachment: 'platform',
          userVerification: 'required',
        },
        timeout: 60000,
      },
    });
    if (!credential?.rawId) {
      return { ok: false, error: 'Биометрическая регистрация отменена.' };
    }
    return { ok: true, credentialId: bufToBase64(credential.rawId) };
  } catch (err) {
    return {
      ok: false,
      error: err?.message || 'Не удалось подключить биометрию (требуется HTTPS и поддержка устройства).',
    };
  }
}

export async function verifyBiometric(credentialId) {
  if (!isBiometricSupported() || !credentialId) {
    return { ok: false, error: 'Биометрия недоступна — используйте PIN-код.' };
  }
  try {
    const assertion = await navigator.credentials.get({
      publicKey: {
        challenge: randomChallenge(),
        allowCredentials: [
          {
            type: 'public-key',
            id: base64ToBuf(credentialId),
          },
        ],
        userVerification: 'required',
        timeout: 60000,
      },
    });
    return { ok: Boolean(assertion) };
  } catch (err) {
    return { ok: false, error: err?.message || 'Проверка по лицу / отпечатку не выполнена.' };
  }
}

export async function generatePasskeyPatternNote() {
  return 'Поддерживаются PIN-код (4–8 цифр), графический код, Face ID / Touch ID / Windows Hello (WebAuthn).';
}
