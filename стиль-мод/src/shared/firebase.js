import { initializeApp, getApps } from 'firebase/app';
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  updateProfile,
  sendEmailVerification,
  sendPasswordResetEmail,
  signOut as fbSignOut,
  onAuthStateChanged,
} from 'firebase/auth';
import { getFirestore } from 'firebase/firestore';

const messagingSenderId =
  (import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || '').trim() || '933909727264';
const appId = (import.meta.env.VITE_FIREBASE_APP_ID || '').trim();

const firebaseConfig = {
  apiKey:
    (import.meta.env.VITE_FIREBASE_API_KEY || '').trim() ||
    'AIzaSyBUx35Kxr9shNFD0z6wQ2dk9Kz8TGHJ22A',
  authDomain:
    (import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || '').trim() ||
    'gen-lang-client-0810010808.firebaseapp.com',
  projectId:
    (import.meta.env.VITE_FIREBASE_PROJECT_ID || '').trim() || 'gen-lang-client-0810010808',
  storageBucket:
    (import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || '').trim() ||
    'gen-lang-client-0810010808.firebasestorage.app',
  ...(messagingSenderId ? { messagingSenderId } : {}),
  ...(appId ? { appId } : {}),
};

export const FIRESTORE_DATABASE_ID =
  (import.meta.env.VITE_FIREBASE_DATABASE_ID || '').trim() ||
  'ai-studio-android-krona-a25066f0-9b58-4161-8bb2-cd1a347363d2';

export const isFirebaseConfigured = Boolean(
  firebaseConfig.apiKey && firebaseConfig.projectId && firebaseConfig.authDomain
);

let appInstance = null;
let authInstance = null;
let dbInstance = null;

if (isFirebaseConfigured) {
  appInstance = getApps().length ? getApps()[0] : initializeApp(firebaseConfig);
  authInstance = getAuth(appInstance);
  dbInstance = getFirestore(appInstance, FIRESTORE_DATABASE_ID);
}

export const firebaseApp = appInstance;
export const firebaseAuth = authInstance;
export const firestoreDb = dbInstance;

function ensureAuth() {
  if (!authInstance) {
    throw new Error('Firebase Web config не настроен (VITE_FIREBASE_API_KEY / PROJECT_ID).');
  }
  return authInstance;
}

function buildGoogleProvider() {
  const provider = new GoogleAuthProvider();
  provider.addScope('email');
  provider.addScope('profile');
  provider.setCustomParameters({ prompt: 'select_account' });
  return provider;
}

export async function signInWithGoogleFirebase() {
  const auth = ensureAuth();
  const provider = buildGoogleProvider();
  const cred = await signInWithPopup(auth, provider);
  return cred.user;
}

export async function signInWithGoogleRedirectFirebase() {
  const auth = ensureAuth();
  const provider = buildGoogleProvider();
  await signInWithRedirect(auth, provider);
}

export async function consumeGoogleRedirectResult() {
  if (!authInstance) return null;
  const cred = await getRedirectResult(authInstance);
  return cred?.user || null;
}

export async function signInWithEmailFirebase(email, password) {
  const auth = ensureAuth();
  const cred = await signInWithEmailAndPassword(auth, String(email || '').trim(), String(password || ''));
  return cred.user;
}

export async function registerWithEmailFirebase(email, password, displayName) {
  const auth = ensureAuth();
  const cleanEmail = String(email || '').trim();
  const cleanName = String(displayName || '').trim();
  const cred = await createUserWithEmailAndPassword(auth, cleanEmail, String(password || ''));
  if (cleanName) {
    await updateProfile(cred.user, { displayName: cleanName.slice(0, 80) });
  }
  try {
    await sendEmailVerification(cred.user);
  } catch {
    // non-fatal
  }
  return cred.user;
}

export async function resendVerificationEmailFirebase() {
  const auth = ensureAuth();
  if (!auth.currentUser) throw new Error('Сначала войдите в аккаунт.');
  await sendEmailVerification(auth.currentUser);
}

export async function resetPasswordFirebase(email) {
  const auth = ensureAuth();
  await sendPasswordResetEmail(auth, String(email || '').trim());
}

export async function signOutFirebase() {
  if (authInstance) {
    await fbSignOut(authInstance);
  }
}

export function subscribeFirebaseAuth(callback) {
  if (!authInstance) {
    callback(null);
    return () => {};
  }
  return onAuthStateChanged(authInstance, callback);
}

export async function getCurrentIdToken() {
  if (!authInstance?.currentUser) return '';
  try {
    return await authInstance.currentUser.getIdToken(false);
  } catch {
    return '';
  }
}

export function formatFirebaseError(err) {
  const code = err?.code || '';
  const host = typeof window !== 'undefined' ? window.location.hostname : 'fashionstylee.duckdns.org';
  if (code === 'auth/popup-closed-by-user') return 'Окно входа Google было закрыто.';
  if (code === 'auth/cancelled-popup-request') return 'Запрос входа отменён. Попробуйте ещё раз.';
  if (code === 'auth/popup-blocked')
    return 'Браузер заблокировал всплывающее окно Google. Нажмите «Войти через перенаправление Google».';
  if (code === 'auth/unauthorized-domain')
    return `Домен ${host} не разрешён в Firebase проекта gen-lang-client-0810010808. Добавьте именно "${host}" в Firebase Console → Authentication → Settings → Authorized domains.`;
  if (code === 'auth/operation-not-allowed')
    return 'Этот способ входа ещё не включён в Firebase Console → Authentication → Sign-in method.';
  if (code === 'auth/invalid-credential' || code === 'auth/wrong-password' || code === 'auth/user-not-found')
    return 'Неверный email или пароль.';
  if (code === 'auth/email-already-in-use') return 'Аккаунт с этим email уже зарегистрирован.';
  if (code === 'auth/weak-password') return 'Пароль должен быть не короче 6 символов.';
  if (code === 'auth/invalid-email') return 'Введите корректный адрес электронной почты.';
  if (code === 'auth/too-many-requests') return 'Слишком много попыток. Подождите немного и попробуйте снова.';
  if (code === 'auth/network-request-failed') return 'Ошибка сети. Проверьте интернет-соединение.';
  if (code === 'permission-denied')
    return 'Нет прав доступа в Firestore. Проверьте, что вы вошли в правильный аккаунт Firebase.';
  return err?.message || 'Ошибка соединения с Firebase.';
}
