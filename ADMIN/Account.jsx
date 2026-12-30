import React, { useEffect, useMemo, useState } from 'react';
import {
  User,
  Settings,
  Globe,
  Bell,
  Store,
  CreditCard,
  Volume2,
  SunMoon,
  MessageSquarePlus,
  LogOut,
  Lock,
  Fingerprint,
  ScanFace,
  ShieldCheck,
  Tag,
  MessageCircle,
  Trash2,
  Star,
  Plus,
  Server,
  ArrowLeft,
  ChevronRight,
  Share2,
  Send,
  Wallet,
  Receipt,
} from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { ReceiptModal } from '../src/shared/ReceiptModal.jsx';
import {
  ARMENIAN_BANKS,
  PAYOUT_BRANDS,
  FEEDBACK_CATEGORIES,
  detectCardBrand,
  formatAddress,
  formatAmd,
} from '../src/shared/constants.js';
import { SOUND_CATALOG } from '../src/shared/assets.js';
import { playNotificationSound, testVibration } from '../src/shared/sound.js';
import { enrollBiometric, hashPin } from '../src/shared/security.js';
import { checkBackendHealth } from '../src/shared/paymentApi.js';
import { SOCIAL_PLATFORMS } from '../src/shared/socialLinks.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';

const SECTIONS = [
  { id: 'profile', labelKey: 'admSecProfile', icon: User },
  { id: 'security', labelKey: 'admSecSecurity', icon: Settings },
  { id: 'socials', labelKey: 'admSecSocials', icon: Share2 },
  { id: 'language', labelKey: 'admSecLanguage', icon: Globe },
  { id: 'notifications', labelKey: 'admSecNotifications', icon: Bell },
  { id: 'stores', labelKey: 'admSecStores', icon: Store },
  { id: 'payoutCards', labelKey: 'admSecPayoutCards', icon: CreditCard },
  { id: 'promos', labelKey: 'admSecPromos', icon: Tag },
  { id: 'chats', labelKey: 'admSecChats', icon: MessageCircle },
  { id: 'sound', labelKey: 'admSecSound', icon: Volume2 },
  { id: 'theme', labelKey: 'admSecTheme', icon: SunMoon },
  { id: 'feedback', labelKey: 'admSecFeedback', icon: MessageSquarePlus },
];

export function AdminAccount({ initialSection = 'security' }) {
  const {
    state,
    firebaseUser,
    openAuthModal,
    updateState,
    saveAdminProfile,
    saveStoreSettings,
    saveStoreAddress,
    deleteStoreAddress,
    addAdminPayoutCard,
    setPrimaryAdminPayoutCard,
    deleteAdminPayoutCard,
    createAdminPayoutTransfer,
    savePromoCode,
    deletePromoCode,
    subscribeChatMessages,
    activeChatMessages,
    sendChatMessage,
    sendDeveloperFeedback,
    markNotificationsRead,
    setAdminLocked,
    signOut,
    showToast,
  } = useStore();
  const t = useT(state.lang);

  const [section, setSection] = useState(initialSection || 'security');
  const [mobileInDetail, setMobileInDetail] = useState(initialSection && initialSection !== 'security');
  const [activePayoutReceipt, setActivePayoutReceipt] = useState(null);
  const [pinInput, setPinInput] = useState('');
  const [backendStatus, setBackendStatus] = useState(null);

  const [shopForm, setShopForm] = useState({
    name: '',
    country: 'Армения',
    region: 'Ереван',
    city: 'Ереван',
    street: '',
    building: '',
    floor: '1',
    number: '',
  });

  const [payoutForm, setPayoutForm] = useState({
    bankName: ARMENIAN_BANKS[0],
    customBank: '',
    brand: 'ArCa',
    rawNumber: '',
    holderName: '',
    expiry: '',
    primaryFlag: true,
  });

  const [transferForm, setTransferForm] = useState({
    cardId: '',
    amountAmd: '',
    note: '',
  });
  const [transferring, setTransferring] = useState(false);

  const [promoForm, setPromoForm] = useState({
    code: '',
    description: '',
    discountPercent: 10,
    minOrderRub: 30000,
    active: true,
  });

  const [selectedChatId, setSelectedChatId] = useState('');
  const [adminReply, setAdminReply] = useState('');
  const [sendingReply, setSendingReply] = useState(false);
  const [fbForm, setFbForm] = useState({ category: 'BUG', subject: '', message: '' });

  const adminNotifications = state.notifications.filter((n) => n.target === 'admin');
  const activeChat = state.supportChats.find((c) => c.id === selectedChatId) || state.supportChats[0];
  const currentChatMessages = activeChat?.id ? activeChatMessages[activeChat.id] || [] : [];

  const availableBalanceAmd = useMemo(() => {
    const paidOrders = state.orders
      .filter((o) => o.paymentStatus === 'PAID' && o.status !== 'CANCELLED')
      .reduce((sum, o) => sum + Number(o.totalRub || 0), 0);
    const withdrawn = (state.adminPayouts || [])
      .filter((p) => p.status === 'PAID' || p.status === 'PROCESSING')
      .reduce((sum, p) => sum + Number(p.amountAmd || 0), 0);
    return Math.max(0, paidOrders - withdrawn);
  }, [state.orders, state.adminPayouts]);

  useEffect(() => {
    if (!transferForm.cardId && state.adminPayoutCards.length > 0) {
      const primary = state.adminPayoutCards.find((c) => c.primaryFlag) || state.adminPayoutCards[0];
      setTransferForm((prev) => ({ ...prev, cardId: primary.id }));
    } else if (
      transferForm.cardId &&
      !state.adminPayoutCards.some((c) => c.id === transferForm.cardId)
    ) {
      setTransferForm((prev) => ({ ...prev, cardId: state.adminPayoutCards[0]?.id || '' }));
    }
  }, [state.adminPayoutCards, transferForm.cardId]);

  useEffect(() => {
    if (section !== 'chats' || !activeChat?.id) return undefined;
    return subscribeChatMessages(activeChat.id);
  }, [section, activeChat?.id, subscribeChatMessages]);

  const resolvedBank =
    payoutForm.bankName === 'Другой банк' ? payoutForm.customBank.trim() : payoutForm.bankName;

  const bankDisplayName = (bank) => (bank === 'Другой банк' ? t('otherBank') : bank);

  const payoutStatusMeta = (status) => {
    if (status === 'PAID') return { label: t('admPayoutStatusPaid'), cls: 'pill-success' };
    if (status === 'PROCESSING') return { label: t('admPayoutStatusProcessing'), cls: 'pill-accent' };
    if (status === 'FAILED') return { label: t('admPayoutStatusFailed'), cls: 'pill-danger' };
    return { label: t('admPayoutStatusPending'), cls: 'pill-warning' };
  };

  const enableAdminPin = async () => {
    const clean = pinInput.replace(/\D/g, '');
    if (clean.length < 4 || clean.length > 6) {
      showToast('PIN (4–6 digits)', 'error');
      return;
    }
    const pinHash = await hashPin(clean);
    updateState((prev) => ({
      ...prev,
      adminSecurity: {
        ...prev.adminSecurity,
        pinEnabled: true,
        pinHash,
        pinLength: clean.length,
      },
    }));
    setPinInput('');
    showToast(t('admEnabled'), 'success');
  };

  const enableAdminBiometric = async (mode) => {
    const res = await enrollBiometric(state.adminProfile.email || 'ADMIN Stil Mody');
    if (!res.ok) {
      showToast(res.error, 'warning');
      return;
    }
    updateState((prev) => ({
      ...prev,
      adminSecurity: {
        ...prev.adminSecurity,
        biometricEnabled: true,
        biometricMode: mode,
        biometricCredentialId: res.credentialId,
      },
    }));
    showToast(mode === 'face' ? t('admFaceActive') : t('admFingerActive'), 'success');
  };

  const testServer = async () => {
    const res = await checkBackendHealth(state.backendUrl);
    setBackendStatus(res);
    showToast(res.online ? 'OK' : t('admServerOffline'), res.online ? 'success' : 'warning');
  };

  const cardPreviewNumber = payoutForm.rawNumber
    ? payoutForm.rawNumber.padEnd(16, '•').replace(/(.{4})/g, '$1 ').trim()
    : '•••• •••• •••• ••••';

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">{t('admAccKicker')}</div>
          <h1 className="page-title">{state.adminProfile.displayName || t('admAccFallback')}</h1>
        </div>
        {!firebaseUser ? (
          <button type="button" className="btn btn-primary btn-sm" onClick={openAuthModal}>
            {t('signIn')}
          </button>
        ) : (
          <span className="pill pill-success">{firebaseUser.email}</span>
        )}
      </div>

      <div className={`account-layout ${mobileInDetail ? 'mobile-detail' : 'mobile-menu'}`}>
        <nav className="account-menu" aria-label={t('admAccMenuAria')}>
          {SECTIONS.map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.id}
                type="button"
                className={`account-item ${section === item.id ? 'active' : ''}`}
                onClick={() => {
                  setSection(item.id);
                  setMobileInDetail(true);
                  if (item.id === 'notifications') markNotificationsRead('admin');
                  window.scrollTo({ top: 0, behavior: 'instant' });
                }}
              >
                <Icon size={17} />
                <span>{t(item.labelKey)}</span>
                <ChevronRight size={16} className="account-item-chevron" />
              </button>
            );
          })}
          <button type="button" className="account-item danger" onClick={signOut}>
            <LogOut size={17} />
            <span>{t('signOut')}</span>
          </button>
        </nav>

        <div className="card stack-md account-detail-card">
          <button
            type="button"
            className="account-back-btn"
            onClick={() => {
              setMobileInDetail(false);
              window.scrollTo({ top: 0, behavior: 'instant' });
            }}
          >
            <ArrowLeft size={15} /> {t('backToMenu')}
          </button>

          {section === 'profile' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('admProfTitle')}</h3>
              <div className="grid-2">
                <div className="field">
                  <label>{t('accFullName')}</label>
                  <input
                    className="input"
                    value={state.adminProfile.displayName}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, adminProfile: { ...p.adminProfile, displayName: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>{t('admProfRole')}</label>
                  <input
                    className="input"
                    value={state.adminProfile.roleTitle}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, adminProfile: { ...p.adminProfile, roleTitle: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>{t('accPhone')}</label>
                  <input
                    className="input"
                    value={state.adminProfile.phone}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, adminProfile: { ...p.adminProfile, phone: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>{t('accEmail')}</label>
                  <input
                    className="input"
                    value={state.adminProfile.email}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, adminProfile: { ...p.adminProfile, email: e.target.value } }))
                    }
                  />
                </div>
              </div>
              <button type="button" className="btn btn-primary" onClick={() => saveAdminProfile(state.adminProfile)}>
                {t('accSaveProfile')}
              </button>
            </>
          )}

          {section === 'security' && (
            <>
              <div className="row-between">
                <div>
                  <h3 style={{ fontSize: 24 }}>{t('admSecTitle')}</h3>
                  <p className="hint-text">{t('admSecDesc')}</p>
                </div>
                <button type="button" className="btn btn-accent btn-sm" onClick={() => setAdminLocked(true)}>
                  <Lock size={15} /> {t('admLockBtn')}
                </button>
              </div>

              <div className="card-muted stack-sm">
                <div className="row-between">
                  <div className="row-gap">
                    <ShieldCheck size={17} style={{ color: 'var(--sage)' }} />
                    <strong>PIN (SHA-256)</strong>
                  </div>
                  <span className={`pill ${state.adminSecurity.pinEnabled ? 'pill-success' : ''}`}>
                    {state.adminSecurity.pinEnabled ? t('admEnabled') : t('admDisabled')}
                  </span>
                </div>
                <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                  <input
                    className="input"
                    type="password"
                    inputMode="numeric"
                    maxLength={6}
                    placeholder={t('admNewPinPh')}
                    value={pinInput}
                    onChange={(e) => setPinInput(e.target.value.replace(/\D/g, ''))}
                  />
                  <button type="button" className="btn btn-primary btn-sm" onClick={enableAdminPin}>
                    {t('admSetPin')}
                  </button>
                </div>
                {state.adminSecurity.pinEnabled && (
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    style={{ alignSelf: 'flex-start' }}
                    onClick={() =>
                      updateState((p) => ({
                        ...p,
                        adminSecurity: { ...p.adminSecurity, pinEnabled: false, pinHash: '' },
                      }))
                    }
                  >
                    {t('admDisablePin')}
                  </button>
                )}
              </div>

              <div className="card-muted stack-sm">
                <div className="row-between">
                  <strong>{t('admBioTitle')}</strong>
                  <span className={`pill ${state.adminSecurity.biometricEnabled ? 'pill-success' : ''}`}>
                    {state.adminSecurity.biometricEnabled
                      ? state.adminSecurity.biometricMode === 'face'
                        ? t('admFaceActive')
                        : t('admFingerActive')
                      : t('admBioOff')}
                  </span>
                </div>
                <div className="row-gap">
                  <button type="button" className="btn btn-outline" onClick={() => enableAdminBiometric('face')}>
                    <ScanFace size={17} /> {t('admConnectFace')}
                  </button>
                  <button type="button" className="btn btn-outline" onClick={() => enableAdminBiometric('fingerprint')}>
                    <Fingerprint size={17} /> {t('admConnectFinger')}
                  </button>
                  {state.adminSecurity.biometricEnabled && (
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      onClick={() =>
                        updateState((p) => ({
                          ...p,
                          adminSecurity: {
                            ...p.adminSecurity,
                            biometricEnabled: false,
                            biometricCredentialId: '',
                          },
                        }))
                      }
                    >
                      {t('admDisableBio')}
                    </button>
                  )}
                </div>
              </div>

              <div className="card-muted stack-sm">
                <div className="row-gap">
                  <Server size={16} style={{ color: 'var(--accent)' }} />
                  <strong>{t('admServerTitle')}</strong>
                </div>
                <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                  <input
                    className="input"
                    placeholder="/api (https://fashionstylee.duckdns.org)"
                    value={state.backendUrl}
                    onChange={(e) => updateState({ backendUrl: e.target.value })}
                  />
                  <button type="button" className="btn btn-outline btn-sm" onClick={testServer}>
                    {t('admCheckServer')}
                  </button>
                </div>
                {backendStatus && (
                  <span className={`pill ${backendStatus.online ? 'pill-success' : 'pill-warning'}`}>
                    {backendStatus.online
                      ? `Online · Idram: ${backendStatus.idramConfigured ? 'OK' : '—'} · Ameriabank: ${backendStatus.ameriabankConfigured ? 'OK' : '—'} · Payout API: ${backendStatus.payoutConfigured ? 'OK' : '—'}`
                      : t('admServerOffline')}
                  </span>
                )}
              </div>

              <div className="card-muted stack-sm">
                <strong>{t('admStoreSettingsTitle')}</strong>
                <div className="grid-2">
                  <div className="field">
                    <label>{t('admSupportPhone')}</label>
                    <input
                      className="input"
                      value={state.storeSettings.supportPhone}
                      onChange={(e) =>
                        updateState((p) => ({ ...p, storeSettings: { ...p.storeSettings, supportPhone: e.target.value } }))
                      }
                    />
                  </div>
                  <div className="field">
                    <label>{t('admFreeDeliveryFrom')}</label>
                    <input
                      className="input"
                      type="number"
                      value={state.storeSettings.freeDeliveryThresholdRub}
                      onChange={(e) =>
                        updateState((p) => ({
                          ...p,
                          storeSettings: { ...p.storeSettings, freeDeliveryThresholdRub: Number(e.target.value) },
                        }))
                      }
                    />
                  </div>
                  <div className="field">
                    <label>{t('admDeliveryFee')}</label>
                    <input
                      className="input"
                      type="number"
                      value={state.storeSettings.deliveryFeeRub}
                      onChange={(e) =>
                        updateState((p) => ({
                          ...p,
                          storeSettings: { ...p.storeSettings, deliveryFeeRub: Number(e.target.value) },
                        }))
                      }
                    />
                  </div>
                  <div className="field">
                    <label>{t('admGlobalDiscount')}</label>
                    <input
                      className="input"
                      type="number"
                      min={0}
                      max={90}
                      value={state.storeSettings.globalDiscountPercent}
                      onChange={(e) =>
                        updateState((p) => ({
                          ...p,
                          storeSettings: { ...p.storeSettings, globalDiscountPercent: Number(e.target.value) },
                        }))
                      }
                    />
                  </div>
                </div>
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  style={{ alignSelf: 'flex-start' }}
                  onClick={() => saveStoreSettings(state.storeSettings)}
                >
                  {t('admSaveStoreSettings')}
                </button>
              </div>
            </>
          )}

          {section === 'socials' && (
            <>
              <div>
                <h3 style={{ fontSize: 24 }}>{t('admSecSocials')}</h3>
                <p className="hint-text">{t('admSocialsDesc')}</p>
              </div>
              <div className="grid-2">
                <div className="field">
                  <label>{t('admManagerPhone')}</label>
                  <input
                    className="input"
                    placeholder="+374 99 000 000"
                    value={state.storeSettings.supportPhone || ''}
                    onChange={(e) =>
                      updateState((p) => ({
                        ...p,
                        storeSettings: { ...p.storeSettings, supportPhone: e.target.value },
                      }))
                    }
                  />
                </div>
                <div className="field">
                  <label>{t('admSupportEmail')}</label>
                  <input
                    className="input"
                    type="email"
                    placeholder="info@fashionstylee.duckdns.org"
                    value={state.storeSettings.supportEmail || ''}
                    onChange={(e) =>
                      updateState((p) => ({
                        ...p,
                        storeSettings: { ...p.storeSettings, supportEmail: e.target.value },
                      }))
                    }
                  />
                </div>
                {SOCIAL_PLATFORMS.map((platform) => (
                  <div key={platform.key} className="field">
                    <label>{platform.label}</label>
                    <input
                      className="input"
                      placeholder={platform.placeholder}
                      value={state.storeSettings[platform.key] || ''}
                      onChange={(e) =>
                        updateState((p) => ({
                          ...p,
                          storeSettings: { ...p.storeSettings, [platform.key]: e.target.value },
                        }))
                      }
                    />
                  </div>
                ))}
              </div>
              <button
                type="button"
                className="btn btn-accent"
                style={{ alignSelf: 'flex-start' }}
                onClick={() => saveStoreSettings(state.storeSettings)}
              >
                {t('admSaveSocials')}
              </button>
            </>
          )}

          {section === 'language' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('accLangTitle')}</h3>
              <div className="grid-3">
                {[
                  { id: 'ru', name: 'Русский', code: 'RU' },
                  { id: 'hy', name: 'Հայերեն', code: 'HY' },
                  { id: 'en', name: 'English', code: 'EN' },
                ].map((lng) => (
                  <button
                    key={lng.id}
                    type="button"
                    className={`btn ${state.lang === lng.id ? 'btn-accent' : 'btn-outline'}`}
                    onClick={() => updateState({ lang: lng.id })}
                  >
                    {lng.code} · {lng.name}
                  </button>
                ))}
              </div>
            </>
          )}

          {section === 'notifications' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('admSecNotifications')}</h3>
              {adminNotifications.length === 0 ? (
                <p className="hint-text">{t('admNoNotifications')}</p>
              ) : (
                adminNotifications.map((n) => (
                  <div key={n.id} className="card-muted stack-sm">
                    <div className="row-between">
                      <strong>{n.title}</strong>
                      <span className="hint-text">{n.time}</span>
                    </div>
                    <p style={{ margin: 0, fontSize: 13 }}>{n.body}</p>
                  </div>
                ))
              )}
            </>
          )}

          {section === 'stores' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('admStoresTitle')}</h3>
              <div className="grid-2">
                <div className="field">
                  <label>{t('admStoreName')}</label>
                  <input className="input" value={shopForm.name} onChange={(e) => setShopForm({ ...shopForm, name: e.target.value })} />
                </div>
                <div className="field">
                  <label>{t('admStoreCity')}</label>
                  <input className="input" value={shopForm.city} onChange={(e) => setShopForm({ ...shopForm, city: e.target.value })} />
                </div>
                <div className="field">
                  <label>{t('accStreet')}</label>
                  <input className="input" value={shopForm.street} onChange={(e) => setShopForm({ ...shopForm, street: e.target.value })} />
                </div>
                <div className="field">
                  <label>{t('admStoreBuilding')}</label>
                  <input className="input" value={shopForm.building} onChange={(e) => setShopForm({ ...shopForm, building: e.target.value })} />
                </div>
              </div>
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={async () => {
                  if (!shopForm.name.trim() || !shopForm.street.trim()) return;
                  const ok = await saveStoreAddress(shopForm);
                  if (ok) {
                    setShopForm({ ...shopForm, name: '', street: '', building: '' });
                  }
                }}
              >
                <Plus size={15} /> {t('admAddStore')}
              </button>
              <div className="divider" />
              {state.storeAddresses.map((s) => (
                <div key={s.id} className="card-muted row-between">
                  <div>
                    <strong>{s.name}</strong>
                    <div className="hint-text">{formatAddress(s)}</div>
                  </div>
                  <button type="button" className="btn btn-danger btn-sm" aria-label={t('delete')} onClick={() => deleteStoreAddress(s.id)}>
                    <Trash2 size={14} />
                  </button>
                </div>
              ))}
            </>
          )}

          {section === 'payoutCards' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('admPayoutTitle')}</h3>
              <div className="bank-card-preview">
                <div className="row-between">
                  <strong style={{ fontSize: 18 }}>{bankDisplayName(resolvedBank) || t('admSelectBank')}</strong>
                  <span className="pill" style={{ background: 'rgba(255,255,255,0.2)', color: '#fff' }}>
                    {payoutForm.brand}
                  </span>
                </div>
                <div className="bank-card-number">{cardPreviewNumber}</div>
                <div className="row-between">
                  <div>
                    <div style={{ fontSize: 10, opacity: 0.72 }}>{t('admCardHolderCap')}</div>
                    <strong>{(payoutForm.holderName || t('admCardNameHolderPh')).toUpperCase()}</strong>
                  </div>
                  <div>
                    <div style={{ fontSize: 10, opacity: 0.72 }}>{t('admCardExpiryCap')}</div>
                    <strong>{payoutForm.expiry || t('admCardExpiryPh')}</strong>
                  </div>
                </div>
              </div>

              <div className="chips">
                {ARMENIAN_BANKS.map((bank) => (
                  <button
                    key={bank}
                    type="button"
                    className={`chip ${payoutForm.bankName === bank ? 'active' : ''}`}
                    onClick={() => setPayoutForm({ ...payoutForm, bankName: bank })}
                  >
                    {bankDisplayName(bank)}
                  </button>
                ))}
              </div>

              {payoutForm.bankName === 'Другой банк' && (
                <input
                  className="input"
                  placeholder={t('admCustomBankPh')}
                  value={payoutForm.customBank}
                  onChange={(e) => setPayoutForm({ ...payoutForm, customBank: e.target.value })}
                />
              )}

              <div className="grid-2">
                <div className="field">
                  <label>{t('accCardBrand')}</label>
                  <select
                    className="select"
                    value={payoutForm.brand}
                    onChange={(e) => setPayoutForm({ ...payoutForm, brand: e.target.value })}
                  >
                    {PAYOUT_BRANDS.map((b) => <option key={b} value={b}>{b}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>{t('admPayoutCardNumLabel')}</label>
                  <input
                    className="input"
                    inputMode="numeric"
                    maxLength={16}
                    value={payoutForm.rawNumber}
                    onChange={(e) => {
                      const d = e.target.value.replace(/\D/g, '').slice(0, 16);
                      setPayoutForm({ ...payoutForm, rawNumber: d, brand: detectCardBrand(d) });
                    }}
                  />
                </div>
                <div className="field">
                  <label>{t('accCardHolder')}</label>
                  <input
                    className="input"
                    value={payoutForm.holderName}
                    onChange={(e) => setPayoutForm({ ...payoutForm, holderName: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>{t('accCardExpiry')}</label>
                  <input
                    className="input"
                    placeholder="08/28"
                    value={payoutForm.expiry}
                    onChange={(e) => setPayoutForm({ ...payoutForm, expiry: e.target.value.slice(0, 5) })}
                  />
                </div>
              </div>

              <button
                type="button"
                className="btn btn-accent"
                onClick={async () => {
                  const ok = await addAdminPayoutCard({ ...payoutForm, bankName: resolvedBank });
                  if (ok) {
                    setPayoutForm({ ...payoutForm, rawNumber: '', holderName: '', expiry: '', customBank: '' });
                  }
                }}
              >
                {t('admSavePayoutCard')}
              </button>

              <div className="divider" />
              {state.adminPayoutCards.map((card) => (
                <div key={card.id} className="card-muted row-between">
                  <div>
                    <strong>{card.bankName} · {card.brand}</strong>
                    <div className="hint-text">•••• {card.last4} · {card.expiry} · {card.holderName}</div>
                  </div>
                  <div className="row-gap">
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => setPrimaryAdminPayoutCard(card.id)}>
                      <Star size={14} fill={card.primaryFlag ? 'currentColor' : 'none'} />
                      {card.primaryFlag ? t('primary') : t('makePrimary')}
                    </button>
                    <button type="button" className="btn btn-danger btn-sm" aria-label={t('delete')} onClick={() => deleteAdminPayoutCard(card.id)}>
                      <Trash2 size={14} />
                    </button>
                  </div>
                </div>
              ))}

              <div className="divider" />

              {/* Real card payout transfer section */}
              <div className="card-muted stack-sm">
                <div className="row-between" style={{ flexWrap: 'wrap', gap: 10 }}>
                  <div className="row-gap">
                    <Wallet size={18} style={{ color: 'var(--accent)' }} />
                    <strong style={{ fontSize: 18 }}>{t('admPayoutTransferTitle')}</strong>
                  </div>
                  <span className="pill pill-success">
                    {t('admPayoutAvailableBalance')}: {formatAmd(availableBalanceAmd)}
                  </span>
                </div>

                <p className="alert-inline">{t('admPayoutApiNote')}</p>

                {state.adminPayoutCards.length === 0 ? (
                  <p className="hint-text">{t('admPayoutNoCardsHint')}</p>
                ) : (
                  <>
                    <div className="grid-2">
                      <div className="field">
                        <label>{t('admPayoutSelectCard')}</label>
                        <select
                          className="select"
                          value={transferForm.cardId}
                          onChange={(e) => setTransferForm({ ...transferForm, cardId: e.target.value })}
                        >
                          {state.adminPayoutCards.map((c) => (
                            <option key={c.id} value={c.id}>
                              {c.bankName} · {c.brand} •••• {c.last4}
                            </option>
                          ))}
                        </select>
                      </div>
                      <div className="field">
                        <label>{t('admPayoutAmountLabel')}</label>
                        <input
                          className="input"
                          type="number"
                          inputMode="numeric"
                          min={1}
                          max={50000000}
                          placeholder="50000"
                          value={transferForm.amountAmd}
                          onChange={(e) => setTransferForm({ ...transferForm, amountAmd: e.target.value })}
                        />
                      </div>
                    </div>
                    <div className="field">
                      <label>{t('admPayoutNoteLabel')}</label>
                      <input
                        className="input"
                        maxLength={200}
                        placeholder={t('admPayoutNotePh')}
                        value={transferForm.note}
                        onChange={(e) => setTransferForm({ ...transferForm, note: e.target.value })}
                      />
                    </div>
                    <button
                      type="button"
                      className="btn btn-primary"
                      style={{ alignSelf: 'flex-start' }}
                      disabled={transferring || !transferForm.cardId || !Number(transferForm.amountAmd)}
                      onClick={async () => {
                        setTransferring(true);
                        const res = await createAdminPayoutTransfer({
                          cardId: transferForm.cardId,
                          amountAmd: Number(transferForm.amountAmd),
                          note: transferForm.note,
                        });
                        setTransferring(false);
                        if (res.ok) {
                          setTransferForm((prev) => ({ ...prev, amountAmd: '', note: '' }));
                          if (res.payout) setActivePayoutReceipt(res.payout);
                        }
                      }}
                    >
                      <Send size={15} />
                      <span>{transferring ? t('admPayoutSending') : t('admPayoutSendBtn')}</span>
                    </button>
                  </>
                )}
              </div>

              <div className="stack-sm">
                <h4 style={{ fontSize: 18, margin: '8px 0 0' }}>{t('admPayoutHistoryTitle')}</h4>
                {(state.adminPayouts || []).length === 0 ? (
                  <p className="hint-text">{t('admPayoutHistoryEmpty')}</p>
                ) : (
                  (state.adminPayouts || []).map((po) => {
                    const meta = payoutStatusMeta(po.status);
                    return (
                      <div key={po.id} className="card-muted row-between" style={{ flexWrap: 'wrap', gap: 10 }}>
                        <div>
                          <strong>{formatAmd(po.amountAmd)}</strong> · {po.bankName} ({po.brand} •••• {po.last4})
                          <div className="hint-text">
                            {po.holderName}
                            {po.createdAt ? ` · ${new Date(po.createdAt).toLocaleString()}` : ''}
                            {po.note ? ` · ${po.note}` : ''}
                          </div>
                          {po.externalRef && (
                            <div className="hint-text" style={{ fontSize: 11 }}>Ref: {po.externalRef}</div>
                          )}
                          {po.errorMessage && (
                            <div className="hint-text" style={{ color: 'var(--danger)', fontSize: 11 }}>{po.errorMessage}</div>
                          )}
                        </div>
                        <div className="row-gap" style={{ gap: 8 }}>
                          <span className={`pill ${meta.cls}`}>{meta.label}</span>
                          <button
                            type="button"
                            className="btn btn-outline btn-sm"
                            onClick={() => setActivePayoutReceipt(po)}
                          >
                            <Receipt size={14} />
                            <span>Чек</span>
                          </button>
                        </div>
                      </div>
                    );
                  })
                )}
              </div>
              {activePayoutReceipt && (
                <ReceiptModal
                  mode="payout"
                  payout={activePayoutReceipt}
                  lang={state.lang}
                  onClose={() => setActivePayoutReceipt(null)}
                />
              )}
            </>
          )}

          {section === 'promos' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('admPromosTitle')}</h3>
              <div className="grid-3">
                <input
                  className="input"
                  placeholder={t('admPromoCodePh')}
                  value={promoForm.code}
                  onChange={(e) => setPromoForm({ ...promoForm, code: e.target.value.toUpperCase() })}
                />
                <input
                  className="input"
                  type="number"
                  min={1}
                  max={90}
                  placeholder={t('admPromoDiscountPh')}
                  value={promoForm.discountPercent}
                  onChange={(e) => setPromoForm({ ...promoForm, discountPercent: Number(e.target.value) })}
                />
                <input
                  className="input"
                  type="number"
                  min={0}
                  placeholder={t('admPromoMinPh')}
                  value={promoForm.minOrderRub}
                  onChange={(e) => setPromoForm({ ...promoForm, minOrderRub: Number(e.target.value) })}
                />
              </div>
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={async () => {
                  const ok = await savePromoCode(promoForm);
                  if (ok) {
                    setPromoForm({ code: '', description: '', discountPercent: 10, minOrderRub: 30000, active: true });
                  }
                }}
              >
                {t('admSavePromo')}
              </button>
              <div className="divider" />
              {state.promoCodes.map((pc) => (
                <div key={pc.id} className="card-muted row-between">
                  <div>
                    <strong>{pc.code}</strong> · −{pc.discountPercent}%
                    <div className="hint-text">{t('admPromoMinLabel')}: {formatAmd(pc.minOrderRub)}</div>
                  </div>
                  <button type="button" className="btn btn-danger btn-sm" aria-label={t('delete')} onClick={() => deletePromoCode(pc.id)}>
                    <Trash2 size={14} />
                  </button>
                </div>
              ))}
            </>
          )}

          {section === 'chats' && (() => {
            const handleSendAdminReply = async () => {
              if (!activeChat || !adminReply.trim() || sendingReply) return;
              setSendingReply(true);
              const ok = await sendChatMessage({
                chatId: activeChat.id,
                text: adminReply,
              });
              setSendingReply(false);
              if (ok) setAdminReply('');
            };

            return (
              <>
                <h3 style={{ fontSize: 24 }}>{t('admSecChats')}</h3>
                {state.supportChats.length === 0 ? (
                  <p className="hint-text">{t('admChatsEmpty')}</p>
                ) : (
                  <>
                    <div className="chips">
                      {state.supportChats.map((c) => (
                        <button
                          key={c.id}
                          type="button"
                          className={`chip ${activeChat?.id === c.id ? 'active' : ''}`}
                          onClick={() => setSelectedChatId(c.id)}
                        >
                          {c.userName ? `${c.userName}: ` : ''}{c.subject} {c.unreadForAdmin ? '●' : ''}
                        </button>
                      ))}
                    </div>
                    {activeChat && (
                      <div className="card-muted row-between">
                        <div>
                          <strong>{activeChat.userName || t('roleCustomer')}</strong>
                          <div className="hint-text">{activeChat.subject}</div>
                        </div>
                        {activeChat.contextTitle && <span className="pill">{activeChat.contextTitle}</span>}
                      </div>
                    )}
                    <div className="chat-box">
                      {currentChatMessages.length === 0 ? (
                        <p className="hint-text">{t('admChatEmptyMessages')}</p>
                      ) : (
                        currentChatMessages.map((m) => (
                          <div key={m.id} className={`chat-bubble ${m.senderRole === 'ADMIN' ? 'me' : 'other'}`}>
                            <div style={{ fontSize: 11, opacity: 0.7 }}>{m.senderName}</div>
                            {m.text}
                          </div>
                        ))
                      )}
                    </div>
                    <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                      <input
                        className="input"
                        placeholder={t('admChatReplyPh')}
                        value={adminReply}
                        disabled={sendingReply}
                        onChange={(e) => setAdminReply(e.target.value)}
                        onKeyDown={(e) => {
                          if (e.key === 'Enter' && !e.shiftKey) {
                            e.preventDefault();
                            void handleSendAdminReply();
                          }
                        }}
                      />
                      <button
                        type="button"
                        className="btn btn-accent"
                        disabled={sendingReply || !adminReply.trim()}
                        onClick={handleSendAdminReply}
                      >
                        {sendingReply ? t('sending') : t('admChatReplyBtn')}
                      </button>
                    </div>
                  </>
                )}
              </>
            );
          })()}

          {section === 'sound' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('admSoundTitle')}</h3>
              <label className="switch-row">
                <span>{t('admSoundOrdersLabel')}</span>
                <input
                  type="checkbox"
                  className="switch"
                  checked={state.adminSoundPrefs.enabled}
                  onChange={(e) => updateState((p) => ({ ...p, adminSoundPrefs: { ...p.adminSoundPrefs, enabled: e.target.checked } }))}
                />
              </label>
              <label className="switch-row">
                <span>{t('admVibrateLabel')}</span>
                <input
                  type="checkbox"
                  className="switch"
                  checked={state.adminSoundPrefs.vibrate}
                  onChange={(e) => updateState((p) => ({ ...p, adminSoundPrefs: { ...p.adminSoundPrefs, vibrate: e.target.checked } }))}
                />
              </label>
              <div className="field">
                <label>{t('accMelody')} ({SOUND_CATALOG.length})</label>
                <select
                  className="select"
                  value={state.adminSoundPrefs.soundId}
                  onChange={(e) => {
                    const nextId = e.target.value;
                    updateState((p) => ({ ...p, adminSoundPrefs: { ...p.adminSoundPrefs, soundId: nextId } }));
                    if (state.adminSoundPrefs.enabled) {
                      playNotificationSound(nextId, state.adminSoundPrefs.volume, state.adminSoundPrefs.vibrate);
                    }
                  }}
                >
                  {SOUND_CATALOG.map((s) => (
                    <option key={s.id} value={s.id}>{s.label}</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>
                  {t('accVolume')}: {Math.round((Number(state.adminSoundPrefs.volume ?? 0.85)) * 100)}%
                </label>
                <input
                  type="range"
                  min={0}
                  max={1}
                  step={0.05}
                  value={Number(state.adminSoundPrefs.volume ?? 0.85)}
                  onChange={(e) => {
                    const nextVol = Number(e.target.value);
                    updateState((p) => ({ ...p, adminSoundPrefs: { ...p.adminSoundPrefs, volume: nextVol } }));
                  }}
                />
              </div>
              <div className="row-gap">
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() =>
                    playNotificationSound(state.adminSoundPrefs.soundId, state.adminSoundPrefs.volume, state.adminSoundPrefs.vibrate)
                  }
                >
                  <Volume2 size={15} /> {t('accPlaySound')}
                </button>
                <button type="button" className="btn btn-outline btn-sm" onClick={testVibration}>
                  {t('accTestVibrate')}
                </button>
              </div>
            </>
          )}

          {section === 'theme' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('admSecTheme')}</h3>
              <div className="grid-2">
                <button
                  type="button"
                  className={`btn ${state.theme === 'light' ? 'btn-accent' : 'btn-outline'}`}
                  onClick={() => updateState({ theme: 'light' })}
                >
                  ☀️ {t('themeLight')} ({t('accThemeLightHint')})
                </button>
                <button
                  type="button"
                  className={`btn ${state.theme === 'dark' ? 'btn-accent' : 'btn-outline'}`}
                  onClick={() => updateState({ theme: 'dark' })}
                >
                  🌙 {t('themeDark')} ({t('accThemeDarkHint')})
                </button>
              </div>
            </>
          )}

          {section === 'feedback' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('admFeedbackTitle')}</h3>
              <div className="field">
                <label>{t('admFeedbackCat')}</label>
                <select
                  className="select"
                  value={fbForm.category}
                  onChange={(e) => setFbForm({ ...fbForm, category: e.target.value })}
                >
                  {FEEDBACK_CATEGORIES.map((c) => (
                    <option key={c.id} value={c.id}>{localizedLabel(c.label, state.lang)}</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>{t('admFeedbackSubject')}</label>
                <input
                  className="input"
                  value={fbForm.subject}
                  onChange={(e) => setFbForm({ ...fbForm, subject: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('admFeedbackMessage')}</label>
                <textarea
                  className="textarea"
                  value={fbForm.message}
                  onChange={(e) => setFbForm({ ...fbForm, message: e.target.value })}
                />
              </div>
              <button
                type="button"
                className="btn btn-accent"
                onClick={async () => {
                  if (!fbForm.subject.trim() || !fbForm.message.trim()) return;
                  const ok = await sendDeveloperFeedback(fbForm);
                  if (ok) {
                    setFbForm({ category: 'BUG', subject: '', message: '' });
                  }
                }}
              >
                {t('admFeedbackSend')}
              </button>
              {state.developerFeedback.map((fb) => (
                <div key={fb.id} className="card-muted stack-sm">
                  <div className="row-between">
                    <strong>{fb.subject}</strong>
                    <span className="pill">{fb.category}</span>
                  </div>
                  <p style={{ margin: 0, fontSize: 13 }}>{fb.message}</p>
                </div>
              ))}
            </>
          )}
        </div>
      </div>
    </div>
  );
}
