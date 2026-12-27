import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  ShieldCheck,
  Lock,
  Fingerprint,
  KeyRound,
  Mail,
  LogOut,
  AlertTriangle,
  Settings,
} from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { APP_IMAGES } from '../src/shared/assets.js';

function GoogleLogo() {
  return (
    <svg width="20" height="20" viewBox="0 0 24 24" aria-hidden="true" style={{ flexShrink: 0 }}>
      <path fill="#EA4335" d="M12 10.2v3.9h5.5c-.2 1.3-1.5 3.9-5.5 3.9-3.3 0-6-2.7-6-6s2.7-6 6-6c1.9 0 3.1.8 3.9 1.5l2.7-2.6C16.9 3.3 14.7 2.4 12 2.4 6.7 2.4 2.4 6.7 2.4 12S6.7 21.6 12 21.6c6.9 0 9.6-4.8 9.6-7.3 0-.5-.1-.9-.1-1.3H12z" />
      <path fill="#34A853" d="M3.5 7.4l3.2 2.3C7.6 7.5 9.6 6 12 6c1.9 0 3.1.8 3.9 1.5l2.7-2.6C16.9 3.3 14.7 2.4 12 2.4c-3.7 0-6.9 2.1-8.5 5z" />
      <path fill="#FBBC05" d="M12 21.6c2.6 0 4.8-.9 6.4-2.4l-3-2.5c-.8.6-1.9 1.1-3.4 1.1-2.6 0-4.8-1.7-5.6-4.1l-3.2 2.5c1.6 3.2 4.9 5.4 8.8 5.4z" />
      <path fill="#4285F4" d="M21.6 14.3c0-.5-.1-.9-.1-1.3H12v3.9h5.5c-.3 1.4-1.1 2.5-2.1 3.3l3 2.5c1.8-1.7 3.2-4.2 3.2-8.4z" />
    </svg>
  );
}

const SECURITY_PILLARS = [
  {
    icon: KeyRound,
    title: 'Проверка прав администратора',
    text: 'Доступ к каталогу, ценам, слайдерам и заказам получают только подтверждённые учётные записи из белого списка.',
  },
  {
    icon: Lock,
    title: 'Защищённые сессии и шифрование',
    text: 'Аутентификация выполняется через защищённые каналы TLS с контролем подлинности токенов при каждом запросе.',
  },
  {
    icon: Fingerprint,
    title: 'Локальная блокировка PIN / Face ID',
    text: 'Внутри кабинета администратора доступна дополнительная блокировка экрана по SHA-256 PIN-коду и биометрии.',
  },
  {
    icon: ShieldCheck,
    title: 'Контроль целостности данных',
    text: 'Каждое изменение товара, акции или статуса заказа проверяется правилами безопасности на уровне базы данных.',
  },
];

export function AdminPortal({ open, onClose, onEnterAdmin }) {
  const {
    firebaseUser,
    isAdminUser,
    signInGoogle,
    signInGoogleRedirect,
    signInEmail,
    registerEmail,
    resetPassword,
    signOut,
  } = useStore();

  const [mode, setMode] = useState('login'); // 'login' | 'register' | 'reset'
  const [displayName, setDisplayName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [popupBlocked, setPopupBlocked] = useState(false);

  useEffect(() => {
    if (!open) return undefined;
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    const onKey = (e) => {
      if (e.key === 'Escape') onClose?.();
    };
    window.addEventListener('keydown', onKey);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener('keydown', onKey);
    };
  }, [open, onClose]);

  useEffect(() => {
    if (open && firebaseUser && isAdminUser) {
      onEnterAdmin?.();
    }
  }, [open, firebaseUser, isAdminUser, onEnterAdmin]);

  if (!open) return null;

  const handleGoogle = async () => {
    setErrorMsg('');
    setPopupBlocked(false);
    setBusy(true);
    const res = await signInGoogle();
    setBusy(false);
    if (!res.ok) {
      setErrorMsg(res.error);
      if (res.code === 'auth/popup-blocked') setPopupBlocked(true);
    }
  };

  const handleGoogleRedirect = async () => {
    setErrorMsg('');
    setBusy(true);
    const res = await signInGoogleRedirect();
    if (!res.ok) {
      setBusy(false);
      setErrorMsg(res.error);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    setBusy(true);
    if (mode === 'login') {
      const res = await signInEmail(email, password);
      if (!res.ok) setErrorMsg(res.error);
    } else if (mode === 'register') {
      const res = await registerEmail(email, password, displayName);
      if (!res.ok) setErrorMsg(res.error);
    } else {
      const res = await resetPassword(email);
      if (!res.ok) setErrorMsg(res.error);
      else setMode('login');
    }
    setBusy(false);
  };

  return (
    <div className="adm-portal" role="dialog" aria-modal="true" aria-label="Портал администратора">
      <img src={APP_IMAGES.hero} alt="" className="adm-portal-bg" />
      <div className="adm-portal-overlay" />
      <div className="adm-orb adm-orb-gold" aria-hidden="true" />
      <div className="adm-orb adm-orb-emerald" aria-hidden="true" />

      <div className="adm-portal-inner">
        <div className="adm-portal-topbar">
          <div className="adm-brand">
            <div className="brand-logo-wrap">
              <img src={APP_IMAGES.logo} alt="Стиль Моды" className="brand-logo-img" />
            </div>
            <div>
              <div className="adm-brand-title">Стиль Моды</div>
              <div className="adm-brand-sub">Admin Security Portal</div>
            </div>
          </div>
          <button type="button" className="adm-back-btn" onClick={onClose}>
            <ArrowLeft size={16} />
            <span>Вернуться в магазин</span>
          </button>
        </div>

        <div className="adm-portal-grid">
          {/* Left Security Story */}
          <section className="adm-story">
            <div className="adm-shield-badge">
              <ShieldCheck size={16} />
              <span>Закрытый контур управления</span>
            </div>

            <h1 className="adm-hero-title">
              Защита и контроль <span>администратора</span>
            </h1>
            <p className="adm-hero-desc">
              Эта страница предназначена исключительно для владельцев и авторизованных администраторов мебельного дома «Стиль Моды». Управляйте каталогом, слайдерами, заказами и контактами с многоуровневой защитой учётной записи.
            </p>

            <div className="adm-pillars">
              {SECURITY_PILLARS.map((pillar) => {
                const Icon = pillar.icon;
                return (
                  <div key={pillar.title} className="adm-pillar-card">
                    <div className="adm-pillar-icon">
                      <Icon size={18} />
                    </div>
                    <div>
                      <div className="adm-pillar-title">{pillar.title}</div>
                      <p className="adm-pillar-text">{pillar.text}</p>
                    </div>
                  </div>
                );
              })}
            </div>
          </section>

          {/* Right Corner Auth Card */}
          <aside className="adm-auth-card">
            <div className="adm-auth-head">
              <div className="adm-auth-kicker">Панель управления</div>
              <h2 className="adm-auth-title">
                {firebaseUser && isAdminUser
                  ? 'Добро пожаловать'
                  : mode === 'login'
                    ? 'Вход администратора'
                    : mode === 'register'
                      ? 'Регистрация администратора'
                      : 'Восстановление доступа'}
              </h2>
              <p className="adm-auth-sub">
                Войдите через подтверждённый Google-аккаунт или по электронной почте.
              </p>
            </div>

            {firebaseUser && !isAdminUser ? (
              <div className="stack-md">
                <div className="adm-warn-box">
                  <AlertTriangle size={18} style={{ flexShrink: 0 }} />
                  <div>
                    <strong>Недостаточно прав</strong>
                    <div style={{ fontSize: 12, opacity: 0.88, marginTop: 4 }}>
                      Вы вошли как {firebaseUser.email}, но эта учётная запись не включена в список администраторов. Выйдите и войдите под аккаунтом администратора.
                    </div>
                  </div>
                </div>
                <button
                  type="button"
                  className="btn btn-danger btn-block"
                  onClick={signOut}
                >
                  <LogOut size={16} /> Выйти из текущего аккаунта
                </button>
              </div>
            ) : firebaseUser && isAdminUser ? (
              <button type="button" className="btn btn-accent btn-block" onClick={onEnterAdmin}>
                <Settings size={17} /> Открыть панель администратора
              </button>
            ) : (
              <>
                {errorMsg && <div className="adm-error-box">{errorMsg}</div>}

                <button
                  type="button"
                  className="btn-google adm-google-btn"
                  disabled={busy}
                  onClick={handleGoogle}
                >
                  <GoogleLogo />
                  <span>{busy ? 'Проверка доступа...' : 'Продолжить с Google'}</span>
                </button>

                {popupBlocked && (
                  <button
                    type="button"
                    className="btn btn-outline btn-block"
                    style={{ color: '#f6f2ea', borderColor: 'rgba(209,174,120,0.4)' }}
                    disabled={busy}
                    onClick={handleGoogleRedirect}
                  >
                    Войти через перенаправление Google
                  </button>
                )}

                <div className="adm-divider">
                  <span>или по Email и паролю</span>
                </div>

                <form className="stack-sm" onSubmit={handleSubmit}>
                  {mode === 'register' && (
                    <div className="field">
                      <label style={{ color: 'rgba(246,242,234,0.78)' }}>Имя администратора</label>
                      <input
                        className="input adm-input"
                        required
                        placeholder="Имя и фамилия"
                        value={displayName}
                        onChange={(e) => setDisplayName(e.target.value)}
                      />
                    </div>
                  )}
                  <div className="field">
                    <label style={{ color: 'rgba(246,242,234,0.78)' }}>Электронная почта</label>
                    <input
                      className="input adm-input"
                      type="email"
                      required
                      placeholder="admin@fashionstylee.duckdns.org"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                    />
                  </div>
                  {mode !== 'reset' && (
                    <div className="field">
                      <label style={{ color: 'rgba(246,242,234,0.78)' }}>Пароль</label>
                      <input
                        className="input adm-input"
                        type="password"
                        required
                        minLength={6}
                        placeholder="Минимум 6 символов"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                      />
                    </div>
                  )}

                  <button type="submit" className="btn adm-submit-btn btn-block" disabled={busy}>
                    <Mail size={16} />
                    <span>
                      {busy
                        ? 'Подождите...'
                        : mode === 'login'
                          ? 'Войти в админ-панель'
                          : mode === 'register'
                            ? 'Зарегистрироваться'
                            : 'Отправить ссылку для сброса'}
                    </span>
                  </button>

                  <div className="row-between" style={{ marginTop: 4 }}>
                    <button
                      type="button"
                      className="adm-link-btn"
                      onClick={() => {
                        setMode(mode === 'register' ? 'login' : 'register');
                        setErrorMsg('');
                      }}
                    >
                      {mode === 'register' ? 'Уже есть аккаунт? Войти' : 'Нет аккаунта? Регистрация'}
                    </button>
                    {mode !== 'reset' && (
                      <button
                        type="button"
                        className="adm-link-btn"
                        onClick={() => {
                          setMode('reset');
                          setErrorMsg('');
                        }}
                      >
                        Забыли пароль?
                      </button>
                    )}
                  </div>
                </form>

                <div className="adm-footer-note">
                  <Lock size={13} />
                  <span>Защита администратора · Ctrl + Alt + A + D</span>
                </div>
              </>
            )}
          </aside>
        </div>
      </div>
    </div>
  );
}
