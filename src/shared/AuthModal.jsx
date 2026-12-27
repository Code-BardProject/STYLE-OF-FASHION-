import React, { useMemo, useState } from 'react';
import {
  X,
  Truck,
  CreditCard,
  ShieldCheck,
  Package,
  Heart,
  ShoppingCart,
  LogOut,
  Mail,
  UserCheck,
  Store,
  Settings,
  ChevronDown,
  ChevronUp,
  AlertTriangle,
} from 'lucide-react';
import { useStore } from './store.js';
import { APP_IMAGES } from './assets.js';
import { formatAmd } from './constants.js';
import { useT } from './i18n.js';

function GoogleMark() {
  return (
    <svg width="20" height="20" viewBox="0 0 24 24" aria-hidden="true" style={{ flexShrink: 0 }}>
      <path
        fill="#EA4335"
        d="M12 10.2v3.9h5.5c-.2 1.3-1.5 3.9-5.5 3.9-3.3 0-6-2.7-6-6s2.7-6 6-6c1.9 0 3.1.8 3.9 1.5l2.7-2.6C16.9 3.3 14.7 2.4 12 2.4 6.7 2.4 2.4 6.7 2.4 12S6.7 21.6 12 21.6c6.9 0 9.6-4.8 9.6-7.3 0-.5-.1-.9-.1-1.3H12z"
      />
      <path
        fill="#34A853"
        d="M3.5 7.4l3.2 2.3C7.6 7.5 9.6 6 12 6c1.9 0 3.1.8 3.9 1.5l2.7-2.6C16.9 3.3 14.7 2.4 12 2.4c-3.7 0-6.9 2.1-8.5 5z"
      />
      <path
        fill="#FBBC05"
        d="M12 21.6c2.6 0 4.8-.9 6.4-2.4l-3-2.5c-.8.6-1.9 1.1-3.4 1.1-2.6 0-4.8-1.7-5.6-4.1l-3.2 2.5c1.6 3.2 4.9 5.4 8.8 5.4z"
      />
      <path
        fill="#4285F4"
        d="M21.6 14.3c0-.5-.1-.9-.1-1.3H12v3.9h5.5c-.3 1.4-1.1 2.5-2.1 3.3l3 2.5c1.8-1.7 3.2-4.2 3.2-8.4z"
      />
    </svg>
  );
}

export function AuthModal({ onNavigate }) {
  const {
    state,
    firebaseUser,
    isAdminUser,
    authModalOpen,
    closeAuthModal,
    signInGoogle,
    signInGoogleRedirect,
    signInEmail,
    registerEmail,
    resendVerificationEmail,
    resetPassword,
    signOut,
    updateState,
  } = useStore();
  const t = useT(state.lang);

  const [showEmailForm, setShowEmailForm] = useState(true);
  const [emailMode, setEmailMode] = useState('login'); // 'login' | 'register' | 'reset'
  const [displayName, setDisplayName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const [popupBlocked, setPopupBlocked] = useState(false);

  const stats = useMemo(() => {
    const active = state.orders.filter(
      (o) => o.status !== 'DELIVERED' && o.status !== 'CANCELLED'
    ).length;
    const delivered = state.orders.filter((o) => o.status === 'DELIVERED').length;
    const spent = state.orders
      .filter((o) => o.status !== 'CANCELLED')
      .reduce((sum, o) => sum + Number(o.totalRub || 0), 0);
    const cartCount = state.cart.reduce((sum, item) => sum + Number(item.quantity || 0), 0);
    return {
      totalOrders: state.orders.length,
      active,
      delivered,
      spent,
      favorites: state.favorites.length,
      cartCount,
    };
  }, [state.orders, state.favorites, state.cart]);

  if (!authModalOpen) return null;

  const handleGoogle = async () => {
    setErrorMsg('');
    setPopupBlocked(false);
    setBusy(true);
    const res = await signInGoogle();
    setBusy(false);
    if (!res.ok) {
      setErrorMsg(res.error);
      if (res.code === 'auth/popup-blocked') {
        setPopupBlocked(true);
      }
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

  const handleEmailSubmit = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    setBusy(true);
    if (emailMode === 'login') {
      const res = await signInEmail(email, password);
      if (!res.ok) setErrorMsg(res.error);
    } else if (emailMode === 'register') {
      const res = await registerEmail(email, password, displayName);
      if (!res.ok) setErrorMsg(res.error);
    } else {
      const res = await resetPassword(email);
      if (!res.ok) setErrorMsg(res.error);
      else setEmailMode('login');
    }
    setBusy(false);
  };

  return (
    <div className="modal-backdrop" onClick={closeAuthModal}>
      <div
        className="auth-modal-card"
        onClick={(e) => e.stopPropagation()}
        role="dialog"
        aria-modal="true"
        aria-label={firebaseUser ? t('authStatsTitle') : t('signIn')}
      >
        <div className="auth-hero">
          <img src={APP_IMAGES.hero} alt={t('brand')} className="auth-hero-img" />
          <div className="auth-hero-scrim" />
          <button
            type="button"
            className="auth-close-btn"
            onClick={closeAuthModal}
            aria-label="Закрыть"
          >
            <X size={18} />
          </button>
          <div className="auth-hero-brand">
            <div className="brand-logo-wrap">
              <img src={APP_IMAGES.logo} alt={t('brand')} className="brand-logo-img" />
            </div>
            <div>
              <div className="auth-hero-name">{t('brand').toUpperCase()}</div>
              <div className="auth-hero-tagline">{t('brandSub')}</div>
            </div>
          </div>
        </div>

        <div className="auth-body">
          {firebaseUser ? (
            <>
              <div className="row-between">
                <div>
                  <span className={`pill ${isAdminUser ? 'pill-accent' : 'pill-success'}`}>
                    <UserCheck size={13} />
                    {isAdminUser ? 'Администратор' : 'Покупатель'}
                  </span>
                  <h2 className="serif-title" style={{ fontSize: 30, marginTop: 8 }}>
                    {state.userProfile.displayName || firebaseUser.displayName || firebaseUser.email}
                  </h2>
                  <p className="hint-text">{firebaseUser.email}</p>
                </div>
                {firebaseUser.photoURL && (
                  <img
                    src={firebaseUser.photoURL}
                    alt=""
                    style={{ width: 52, height: 52, borderRadius: '50%', objectFit: 'cover', border: '2px solid var(--border)' }}
                  />
                )}
              </div>

              {!firebaseUser.emailVerified && (
                <div className="alert-inline alert-warn row-between">
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                    <AlertTriangle size={15} />
                    Email ещё не подтверждён
                  </span>
                  <button
                    type="button"
                    className="btn-link"
                    onClick={() => resendVerificationEmail()}
                  >
                    Отправить письмо
                  </button>
                </div>
              )}

              <div className="auth-stats-grid">
                <div className="auth-stat-tile">
                  <Package size={18} style={{ color: 'var(--accent)' }} />
                  <div className="auth-stat-value">{stats.totalOrders}</div>
                  <div className="hint-text">{t('authTotalOrders')}</div>
                </div>
                <div className="auth-stat-tile">
                  <Truck size={18} style={{ color: 'var(--gold)' }} />
                  <div className="auth-stat-value">{stats.active}</div>
                  <div className="hint-text">{t('authActiveOrders')}</div>
                </div>
                <div className="auth-stat-tile">
                  <ShieldCheck size={18} style={{ color: 'var(--sage)' }} />
                  <div className="auth-stat-value">{stats.delivered}</div>
                  <div className="hint-text">{t('authDeliveredOrders')}</div>
                </div>
                <div className="auth-stat-tile">
                  <CreditCard size={18} style={{ color: 'var(--accent)' }} />
                  <div className="auth-stat-value" style={{ fontSize: 18 }}>
                    {formatAmd(stats.spent)}
                  </div>
                  <div className="hint-text">{t('authTotalSpent')}</div>
                </div>
                <div className="auth-stat-tile">
                  <Heart size={18} style={{ color: 'var(--accent)' }} />
                  <div className="auth-stat-value">{stats.favorites}</div>
                  <div className="hint-text">{t('authFavoritesCount')}</div>
                </div>
                <div className="auth-stat-tile">
                  <ShoppingCart size={18} style={{ color: 'var(--sage)' }} />
                  <div className="auth-stat-value">{stats.cartCount}</div>
                  <div className="hint-text">{t('authCartCount')}</div>
                </div>
              </div>

              <div className="stack-sm">
                <div className="grid-2">
                  <button
                    type="button"
                    className="btn btn-primary"
                    onClick={() => {
                      updateState({ mode: 'user' });
                      onNavigate?.('user', 'account');
                      closeAuthModal();
                    }}
                  >
                    <Store size={16} />
                    {t('navAccount')}
                  </button>
                  <button
                    type="button"
                    className="btn btn-outline"
                    onClick={() => {
                      updateState({ mode: 'user' });
                      onNavigate?.('user', 'orders');
                      closeAuthModal();
                    }}
                  >
                    <Package size={16} />
                    {t('navOrders')}
                  </button>
                </div>

                {isAdminUser && (
                  <button
                    type="button"
                    className="btn btn-accent btn-block"
                    onClick={() => {
                      const nextMode = state.mode === 'admin' ? 'user' : 'admin';
                      updateState({ mode: nextMode });
                      onNavigate?.(nextMode, nextMode === 'admin' ? 'products' : 'home');
                      closeAuthModal();
                    }}
                  >
                    <Settings size={16} />
                    {state.mode === 'admin' ? t('customerStore') : t('adminPanel')}
                  </button>
                )}

                <button
                  type="button"
                  className="btn btn-danger btn-block"
                  onClick={async () => {
                    await signOut();
                    closeAuthModal();
                  }}
                >
                  <LogOut size={16} />
                  {t('signOut')}
                </button>
              </div>
            </>
          ) : (
            <>
              <div>
                <span className="pill pill-accent">МЕБЕЛЬНОЕ АТЕЛЬЕ «СТИЛЬ МОДЫ»</span>
                <h2 className="serif-title" style={{ fontSize: 30, marginTop: 10 }}>
                  {t('authHeadline')}
                </h2>
                <p className="hint-text" style={{ marginTop: 6, lineHeight: 1.45 }}>
                  {t('authSubline')}
                </p>
              </div>

              {errorMsg && <div className="alert-inline alert-error">{errorMsg}</div>}

              <div className="stack-sm">
                <button
                  type="button"
                  className="btn-google"
                  disabled={busy}
                  onClick={handleGoogle}
                >
                  <GoogleMark />
                  <span>{busy ? 'Выполняем вход...' : t('signInGoogle')}</span>
                </button>
                <p className="hint-text" style={{ textAlign: 'center' }}>
                  {t('authGoogleSub')}
                </p>
                {popupBlocked && (
                  <button
                    type="button"
                    className="btn btn-outline btn-block"
                    disabled={busy}
                    onClick={handleGoogleRedirect}
                  >
                    {t('signInGoogleRedirect')}
                  </button>
                )}
              </div>

              <div className="auth-benefits">
                <div className="auth-benefit-row">
                  <Truck size={18} className="auth-benefit-icon" />
                  <div>
                    <strong>Доставка и самовывоз</strong>
                    <div className="hint-text">
                      По Еревану и регионам Армении. Доставка за пределами города Еревана — 400 драм/км, по регионам Армении — 600 драм/км.
                    </div>
                  </div>
                </div>
              </div>

              <button
                type="button"
                className="auth-divider-btn"
                onClick={() => {
                  setShowEmailForm((v) => !v);
                  setErrorMsg('');
                }}
              >
                <span>{t('authOrEmail')}</span>
                {showEmailForm ? <ChevronUp size={15} /> : <ChevronDown size={15} />}
              </button>

              {showEmailForm && (
                <form className="stack-sm" onSubmit={handleEmailSubmit}>
                  <div className="chips" style={{ justifyContent: 'center' }}>
                    <button
                      type="button"
                      className={`chip ${emailMode === 'login' ? 'active' : ''}`}
                      onClick={() => {
                        setEmailMode('login');
                        setErrorMsg('');
                      }}
                    >
                      {t('authSignInBtn')}
                    </button>
                    <button
                      type="button"
                      className={`chip ${emailMode === 'register' ? 'active' : ''}`}
                      onClick={() => {
                        setEmailMode('register');
                        setErrorMsg('');
                      }}
                    >
                      Регистрация
                    </button>
                    <button
                      type="button"
                      className={`chip ${emailMode === 'reset' ? 'active' : ''}`}
                      onClick={() => {
                        setEmailMode('reset');
                        setErrorMsg('');
                      }}
                    >
                      Сброс пароля
                    </button>
                  </div>
                  {emailMode === 'register' && (
                    <div className="field">
                      <label>Ваше имя</label>
                      <input
                        className="input"
                        required
                        placeholder="Например, Армен Саркисян"
                        value={displayName}
                        onChange={(e) => setDisplayName(e.target.value)}
                      />
                    </div>
                  )}
                  <div className="field">
                    <label>Электронная почта</label>
                    <input
                      className="input"
                      type="email"
                      required
                      placeholder="name@example.com"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                    />
                  </div>
                  {emailMode !== 'reset' && (
                    <div className="field">
                      <label>Пароль</label>
                      <input
                        className="input"
                        type="password"
                        required
                        minLength={6}
                        placeholder="Минимум 6 символов"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                      />
                    </div>
                  )}
                  <button
                    type="submit"
                    className="btn btn-accent btn-block"
                    style={{ minHeight: 48 }}
                    disabled={busy}
                  >
                    <Mail size={16} />
                    {busy
                      ? 'Подождите...'
                      : emailMode === 'login'
                        ? t('authSignInBtn')
                        : emailMode === 'register'
                          ? t('authSignUpBtn')
                          : 'Отправить ссылку для сброса'}
                  </button>
                  <div className="row-between">
                    <button
                      type="button"
                      className="btn-link"
                      onClick={() => {
                        setEmailMode(emailMode === 'register' ? 'login' : 'register');
                        setErrorMsg('');
                      }}
                    >
                      {emailMode === 'register' ? 'Уже есть аккаунт? Войти' : 'Нет аккаунта? Регистрация'}
                    </button>
                    {emailMode !== 'reset' && (
                      <button
                        type="button"
                        className="btn-link"
                        onClick={() => {
                          setEmailMode('reset');
                          setErrorMsg('');
                        }}
                      >
                        {t('authForgotPass')}
                      </button>
                    )}
                  </div>
                </form>
              )}

              <p className="hint-text" style={{ textAlign: 'center' }}>
                {t('authSecurityFooter')}
              </p>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
