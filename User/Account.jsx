import React, { useEffect, useState } from 'react';
import {
  User,
  Settings,
  Globe,
  Bell,
  MapPin,
  CreditCard,
  Heart,
  Volume2,
  SunMoon,
  MessageCircle,
  LogOut,
  Trash2,
  Star,
  Plus,
  ShoppingBag,
  Lock,
  Fingerprint,
  ScanFace,
  ShieldCheck,
  ArrowLeft,
  ChevronRight,
  Phone,
  Mail,
  ExternalLink,
  Send,
  X,
} from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { SOUND_CATALOG, getProductImage } from '../src/shared/assets.js';
import { CUSTOMER_CARD_BRANDS, detectCardBrand, formatAddress, formatAmd } from '../src/shared/constants.js';
import { playNotificationSound, testVibration } from '../src/shared/sound.js';
import { enrollBiometric, hashPin } from '../src/shared/security.js';
import { SOCIAL_PLATFORMS, buildEmailHref, buildPhoneHref } from '../src/shared/socialLinks.js';
import { useT } from '../src/shared/i18n.js';

const SECTIONS = [
  { id: 'profile', labelKey: 'accSecProfile', icon: User },
  { id: 'settings', labelKey: 'accSecSettings', icon: Settings },
  { id: 'language', labelKey: 'accSecLanguage', icon: Globe },
  { id: 'notifications', labelKey: 'accSecNotifications', icon: Bell },
  { id: 'addresses', labelKey: 'accSecAddresses', icon: MapPin },
  { id: 'cards', labelKey: 'accSecCards', icon: CreditCard },
  { id: 'favorites', labelKey: 'accSecFavorites', icon: Heart },
  { id: 'sound', labelKey: 'accSecSound', icon: Volume2 },
  { id: 'theme', labelKey: 'accSecTheme', icon: SunMoon },
  { id: 'contacts', labelKey: 'accSecContacts', icon: MessageCircle },
];

export function UserAccount({ initialSection = 'profile', chatContext, onClearChatContext, onOpenProduct }) {
  const {
    state,
    firebaseUser,
    openAuthModal,
    updateState,
    saveUserProfile,
    saveUserAddress,
    deleteUserAddress,
    addUserCard,
    setPrimaryUserCard,
    deleteUserCard,
    toggleFavorite,
    addToCart,
    subscribeChatMessages,
    activeChatMessages,
    sendChatMessage,
    markNotificationsRead,
    signOut,
    setUserLocked,
    showToast,
  } = useStore();
  const t = useT(state.lang);

  const [section, setSection] = useState(initialSection);
  const [mobileInDetail, setMobileInDetail] = useState(Boolean(chatContext));
  const [addrForm, setAddrForm] = useState({
    label: 'Дом',
    country: 'Армения',
    region: 'Ереван',
    city: 'Ереван',
    street: '',
    houseNumber: '',
    apartment: '',
    entranceNote: '',
    primaryFlag: true,
  });
  const [cardForm, setCardForm] = useState({
    rawNumber: '',
    holderName: '',
    expiry: '',
    brand: 'Visa',
    primaryFlag: true,
  });
  const [pinInput, setPinInput] = useState('');
  const [chatOpen, setChatOpen] = useState(Boolean(chatContext));
  const [chatText, setChatText] = useState('');
  const [sendingChat, setSendingChat] = useState(false);
  const [activeChatId, setActiveChatId] = useState('');
  const [creatingNewThread, setCreatingNewThread] = useState(false);

  const userNotifications = state.notifications.filter((n) => n.target === 'user');
  const favoriteProducts = state.products.filter((p) => state.favorites.includes(p.id));
  const activeChat = creatingNewThread
    ? null
    : state.supportChats.find((c) => c.id === activeChatId) || state.supportChats[0];
  const currentChatMessages = activeChat?.id ? activeChatMessages[activeChat.id] || [] : [];

  useEffect(() => {
    if (chatContext) {
      setSection('contacts');
      setMobileInDetail(true);
      setChatOpen(true);
      setCreatingNewThread(true);
    }
  }, [chatContext]);

  useEffect(() => {
    if (section !== 'contacts' || !chatOpen || !activeChat?.id) return undefined;
    return subscribeChatMessages(activeChat.id);
  }, [section, chatOpen, activeChat?.id, subscribeChatMessages]);

  const enablePin = async () => {
    const clean = pinInput.replace(/\D/g, '');
    if (clean.length < 4 || clean.length > 6) {
      showToast('PIN-код должен содержать от 4 до 6 цифр', 'error');
      return;
    }
    const pinHash = await hashPin(clean);
    updateState((prev) => ({
      ...prev,
      userSecurity: {
        ...prev.userSecurity,
        pinEnabled: true,
        pinHash,
        pinLength: clean.length,
      },
    }));
    setPinInput('');
    showToast('PIN-блокировка включена', 'success');
  };

  const connectBiometric = async (mode) => {
    const res = await enrollBiometric(state.userProfile.email || t('roleCustomer'));
    if (!res.ok) {
      showToast(res.error, 'warning');
      return;
    }
    updateState((prev) => ({
      ...prev,
      userSecurity: {
        ...prev.userSecurity,
        biometricEnabled: true,
        biometricMode: mode,
        biometricCredentialId: res.credentialId,
      },
    }));
    showToast(mode === 'face' ? t('admFaceActive') : t('admFingerActive'), 'success');
  };

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">{t('accKicker')}</div>
          <h1 className="page-title">{state.userProfile.displayName || t('navAccount')}</h1>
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
        <nav className="account-menu" aria-label={t('accMenuAria')}>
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
                  if (item.id === 'notifications') markNotificationsRead('user');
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
              <h3 style={{ fontSize: 24 }}>{t('accSecProfile')}</h3>
              <div className="grid-2">
                <div className="field">
                  <label>{t('accFullName')}</label>
                  <input
                    className="input"
                    value={state.userProfile.displayName}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, userProfile: { ...p.userProfile, displayName: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>{t('accPhone')}</label>
                  <input
                    className="input"
                    value={state.userProfile.phone}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, userProfile: { ...p.userProfile, phone: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>{t('accEmail')}</label>
                  <input
                    className="input"
                    type="email"
                    value={state.userProfile.email}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, userProfile: { ...p.userProfile, email: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>{t('accShowroom')}</label>
                  <select
                    className="select"
                    value={state.userProfile.preferredShowroomId}
                    onChange={(e) =>
                      updateState((p) => ({
                        ...p,
                        userProfile: { ...p.userProfile, preferredShowroomId: e.target.value },
                      }))
                    }
                  >
                    {state.storeAddresses.map((s) => (
                      <option key={s.id} value={s.id}>{s.name}</option>
                    ))}
                  </select>
                </div>
              </div>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => saveUserProfile(state.userProfile)}
              >
                {t('accSaveProfile')}
              </button>
            </>
          )}

          {section === 'settings' && (
            <>
              <div className="row-between">
                <h3 style={{ fontSize: 24 }}>{t('accSecurityTitle')}</h3>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => setUserLocked(true)}>
                  <Lock size={14} /> {t('accLockNow')}
                </button>
              </div>
              <div className="card-muted stack-sm">
                <div className="row-gap">
                  <ShieldCheck size={16} style={{ color: 'var(--sage)' }} />
                  <strong>{t('accPinTitle')}</strong>
                </div>
                <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                  <input
                    className="input"
                    type="password"
                    inputMode="numeric"
                    maxLength={6}
                    placeholder={t('accPinPh')}
                    value={pinInput}
                    onChange={(e) => setPinInput(e.target.value.replace(/\D/g, ''))}
                  />
                  <button type="button" className="btn btn-primary btn-sm" onClick={enablePin}>
                    {t('accSavePin')}
                  </button>
                </div>
                {state.userSecurity.pinEnabled && (
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    onClick={() =>
                      updateState((p) => ({ ...p, userSecurity: { ...p.userSecurity, pinEnabled: false, pinHash: '' } }))
                    }
                  >
                    {t('accDisablePin')}
                  </button>
                )}
              </div>
              <div className="row-gap">
                <button type="button" className="btn btn-outline" onClick={() => connectBiometric('fingerprint')}>
                  <Fingerprint size={16} /> {t('accFingerprintBtn')}
                </button>
                <button type="button" className="btn btn-outline" onClick={() => connectBiometric('face')}>
                  <ScanFace size={16} /> {t('accFaceBtn')}
                </button>
              </div>
            </>
          )}

          {section === 'language' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('accLangTitle')}</h3>
              <div className="grid-3">
                {[
                  { id: 'ru', name: 'Русский', native: 'RU' },
                  { id: 'hy', name: 'Հայերեն', native: 'HY' },
                  { id: 'en', name: 'English', native: 'EN' },
                ].map((lng) => (
                  <button
                    key={lng.id}
                    type="button"
                    className={`btn ${state.lang === lng.id ? 'btn-accent' : 'btn-outline'}`}
                    onClick={() => updateState({ lang: lng.id })}
                  >
                    {lng.native} · {lng.name}
                  </button>
                ))}
              </div>
            </>
          )}

          {section === 'notifications' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('accSecNotifications')}</h3>
              {userNotifications.length === 0 ? (
                <p className="hint-text">{t('accNoNotifications')}</p>
              ) : (
                userNotifications.map((n) => (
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

          {section === 'addresses' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('accAddressesTitle')}</h3>
              <div className="grid-2">
                <div className="field">
                  <label>{t('accAddrLabel')}</label>
                  <input className="input" value={addrForm.label} onChange={(e) => setAddrForm({ ...addrForm, label: e.target.value })} />
                </div>
                <div className="field">
                  <label>{t('accCity')}</label>
                  <input className="input" value={addrForm.city} onChange={(e) => setAddrForm({ ...addrForm, city: e.target.value })} />
                </div>
                <div className="field">
                  <label>{t('accStreet')}</label>
                  <input className="input" value={addrForm.street} onChange={(e) => setAddrForm({ ...addrForm, street: e.target.value })} />
                </div>
                <div className="field">
                  <label>{t('accHouseApt')}</label>
                  <input
                    className="input"
                    value={addrForm.houseNumber}
                    onChange={(e) => setAddrForm({ ...addrForm, houseNumber: e.target.value })}
                  />
                </div>
              </div>
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={async () => {
                  if (!addrForm.street.trim()) return;
                  const ok = await saveUserAddress(addrForm);
                  if (ok) {
                    setAddrForm({ ...addrForm, street: '', houseNumber: '', apartment: '' });
                  }
                }}
              >
                <Plus size={15} /> {t('accAddAddress')}
              </button>
              <div className="divider" />
              {state.userAddresses.map((addr) => (
                <div key={addr.id} className="card-muted row-between">
                  <div>
                    <strong>{addr.label}</strong> {addr.primaryFlag && <span className="pill pill-success">{t('primaryShort')}</span>}
                    <div className="hint-text">{formatAddress(addr)}</div>
                  </div>
                  <button type="button" className="btn btn-danger btn-sm" aria-label={t('delete')} onClick={() => deleteUserAddress(addr.id)}>
                    <Trash2 size={14} />
                  </button>
                </div>
              ))}
            </>
          )}

          {section === 'cards' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('accCardsTitle')}</h3>
              <p className="alert-inline">{t('accCardsSafetyNote')}</p>
              <div className="grid-2">
                <div className="field">
                  <label>{t('accCardNumber')}</label>
                  <input
                    className="input"
                    inputMode="numeric"
                    maxLength={16}
                    value={cardForm.rawNumber}
                    onChange={(e) => {
                      const digits = e.target.value.replace(/\D/g, '').slice(0, 16);
                      setCardForm({ ...cardForm, rawNumber: digits, brand: detectCardBrand(digits) });
                    }}
                  />
                </div>
                <div className="field">
                  <label>{t('accCardHolder')}</label>
                  <input
                    className="input"
                    value={cardForm.holderName}
                    onChange={(e) => setCardForm({ ...cardForm, holderName: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>{t('accCardExpiry')}</label>
                  <input
                    className="input"
                    placeholder="08/28"
                    value={cardForm.expiry}
                    onChange={(e) => setCardForm({ ...cardForm, expiry: e.target.value.slice(0, 5) })}
                  />
                </div>
                <div className="field">
                  <label>{t('accCardBrand')}</label>
                  <select className="select" value={cardForm.brand} onChange={(e) => setCardForm({ ...cardForm, brand: e.target.value })}>
                    {CUSTOMER_CARD_BRANDS.map((b) => <option key={b} value={b}>{b}</option>)}
                  </select>
                </div>
              </div>
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={async () => {
                  const ok = await addUserCard(cardForm);
                  if (ok) {
                    setCardForm({ rawNumber: '', holderName: '', expiry: '', brand: 'Visa', primaryFlag: false });
                  }
                }}
              >
                {t('accSaveCard')}
              </button>
              <div className="divider" />
              {state.userCards.map((card) => (
                <div key={card.id} className="card-muted row-between">
                  <div>
                    <strong>{card.brand} •••• {card.last4}</strong> · {card.expiry}
                    <div className="hint-text">{card.holderName}</div>
                  </div>
                  <div className="row-gap">
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => setPrimaryUserCard(card.id)}>
                      <Star size={14} fill={card.primaryFlag ? 'currentColor' : 'none'} />
                      {card.primaryFlag ? t('primary') : t('makePrimary')}
                    </button>
                    <button type="button" className="btn btn-danger btn-sm" aria-label={t('delete')} onClick={() => deleteUserCard(card.id)}>
                      <Trash2 size={14} />
                    </button>
                  </div>
                </div>
              ))}
            </>
          )}

          {section === 'favorites' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('accFavoritesTitle')} ({favoriteProducts.length})</h3>
              {favoriteProducts.length === 0 ? (
                <p className="hint-text">{t('accNoFavorites')}</p>
              ) : (
                <div className="grid-products">
                  {favoriteProducts.map((p) => (
                    <div key={p.id} className="product-card">
                      <div className="product-media" onClick={() => onOpenProduct?.(p)}>
                        <img src={getProductImage(p)} alt={p.title} />
                      </div>
                      <div className="product-body">
                        <div className="product-title" onClick={() => onOpenProduct?.(p)}>
                          {p.title}
                        </div>
                        <span className="price-now">{formatAmd(p.priceRub)}</span>
                        <div className="row-gap">
                          <button type="button" className="btn btn-primary btn-sm" style={{ flex: 1 }} onClick={() => addToCart(p, 1)}>
                            <ShoppingBag size={14} /> {t('addToCart')}
                          </button>
                          <button type="button" className="btn btn-danger btn-sm" aria-label={t('delete')} onClick={() => toggleFavorite(p.id)}>
                            <Trash2 size={14} />
                          </button>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </>
          )}

          {section === 'sound' && (
            <>
              <h3 style={{ fontSize: 24 }}>{t('accSoundTitle')}</h3>
              <label className="switch-row">
                <span>{t('accSoundEnable')}</span>
                <input
                  type="checkbox"
                  className="switch"
                  checked={state.soundPrefs.enabled}
                  onChange={(e) => updateState((p) => ({ ...p, soundPrefs: { ...p.soundPrefs, enabled: e.target.checked } }))}
                />
              </label>
              <label className="switch-row">
                <span>{t('accVibrateEnable')}</span>
                <input
                  type="checkbox"
                  className="switch"
                  checked={state.soundPrefs.vibrate}
                  onChange={(e) => updateState((p) => ({ ...p, soundPrefs: { ...p.soundPrefs, vibrate: e.target.checked } }))}
                />
              </label>
              <div className="field">
                <label>{t('accMelody')} ({SOUND_CATALOG.length})</label>
                <select
                  className="select"
                  value={state.soundPrefs.soundId}
                  onChange={(e) => {
                    const nextId = e.target.value;
                    updateState((p) => ({ ...p, soundPrefs: { ...p.soundPrefs, soundId: nextId } }));
                    if (state.soundPrefs.enabled) {
                      playNotificationSound(nextId, state.soundPrefs.volume, state.soundPrefs.vibrate);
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
                  {t('accVolume')}: {Math.round((Number(state.soundPrefs.volume ?? 0.85)) * 100)}%
                </label>
                <input
                  type="range"
                  min={0}
                  max={1}
                  step={0.05}
                  value={Number(state.soundPrefs.volume ?? 0.85)}
                  onChange={(e) => {
                    const nextVol = Number(e.target.value);
                    updateState((p) => ({ ...p, soundPrefs: { ...p.soundPrefs, volume: nextVol } }));
                  }}
                />
              </div>
              <div className="row-gap">
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() => playNotificationSound(state.soundPrefs.soundId, state.soundPrefs.volume, state.soundPrefs.vibrate)}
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
              <h3 style={{ fontSize: 24 }}>{t('accSecTheme')}</h3>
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

          {section === 'contacts' && (() => {
            const phoneHref = buildPhoneHref(state.storeSettings.supportPhone);
            const emailHref = buildEmailHref(state.storeSettings.supportEmail);
            const socialItems = SOCIAL_PLATFORMS
              .map((platform) => {
                const rawVal = String(state.storeSettings[platform.key] || '').trim();
                const href = rawVal ? platform.buildHref(rawVal) : '';
                return href ? { ...platform, rawVal, href } : null;
              })
              .filter(Boolean);

            const unreadCount = state.supportChats.filter((c) => c.unreadForUser).length;

            const handleSendCustomerMessage = async () => {
              if (!chatText.trim() || sendingChat) return;
              setSendingChat(true);
              const createdId = await sendChatMessage({
                chatId: creatingNewThread ? '' : (activeChat?.id || ''),
                subject: chatContext?.subject || t('accChatTitle'),
                contextType: chatContext?.contextType || 'GENERAL',
                contextTitle: chatContext?.contextTitle || '',
                text: chatText,
              });
              setSendingChat(false);
              if (createdId) {
                setCreatingNewThread(false);
                setActiveChatId(createdId);
                setChatText('');
                onClearChatContext?.();
              }
            };

            return (
              <>
                <h3 style={{ fontSize: 24 }}>{t('accContactsTitle')}</h3>

                {(phoneHref || emailHref || socialItems.length > 0) ? (
                  <div className="contact-links-grid">
                    {phoneHref && (
                      <a
                        href={phoneHref}
                        className="contact-link-card"
                        style={{ '--link-accent': '#2E7D5B' }}
                      >
                        <span className="contact-link-icon"><Phone size={18} /></span>
                        <span className="contact-link-meta">
                          <span className="contact-link-label">{t('accPhone')}</span>
                          <span className="contact-link-value">{state.storeSettings.supportPhone}</span>
                        </span>
                        <ExternalLink size={15} className="contact-link-arrow" />
                      </a>
                    )}
                    {emailHref && (
                      <a
                        href={emailHref}
                        className="contact-link-card"
                        style={{ '--link-accent': '#C85A32' }}
                      >
                        <span className="contact-link-icon"><Mail size={18} /></span>
                        <span className="contact-link-meta">
                          <span className="contact-link-label">{t('accEmail')}</span>
                          <span className="contact-link-value">{state.storeSettings.supportEmail}</span>
                        </span>
                        <ExternalLink size={15} className="contact-link-arrow" />
                      </a>
                    )}
                    {socialItems.map((item) => (
                      <a
                        key={item.key}
                        href={item.href}
                        target={item.external ? '_blank' : undefined}
                        rel={item.external ? 'noopener noreferrer' : undefined}
                        className="contact-link-card"
                        style={{ '--link-accent': item.color }}
                      >
                        <span className="contact-link-icon">{item.label.slice(0, 2).toUpperCase()}</span>
                        <span className="contact-link-meta">
                          <span className="contact-link-label">{item.label}</span>
                          <span className="contact-link-value">{item.rawVal}</span>
                        </span>
                        <ExternalLink size={15} className="contact-link-arrow" />
                      </a>
                    ))}
                  </div>
                ) : (
                  <div className="card-muted">
                    <p className="hint-text">{t('accNoContacts')}</p>
                  </div>
                )}

                <div className="card-muted stack-sm" style={{ marginTop: 6 }}>
                  <div className="row-between" style={{ flexWrap: 'wrap', gap: 12 }}>
                    <div>
                      <strong style={{ fontSize: 16 }}>{t('accChatTitle')}</strong>
                      <div className="hint-text">{t('accWriteSupportHint')}</div>
                    </div>
                    <button
                      type="button"
                      className="btn btn-accent"
                      onClick={() => {
                        if (!firebaseUser) {
                          openAuthModal();
                          return;
                        }
                        setChatOpen((v) => !v);
                      }}
                    >
                      <MessageCircle size={17} />
                      <span>{t('accWriteSupportBtn')}</span>
                      {unreadCount > 0 && <span className="badge-count">{unreadCount}</span>}
                    </button>
                  </div>
                </div>

                {chatOpen && (
                  <div
                    className="modal-backdrop"
                    onClick={() => setChatOpen(false)}
                    role="dialog"
                    aria-modal="true"
                    aria-label={t('accChatTitle')}
                  >
                    <div
                      className="card stack-md"
                      style={{
                        width: 'min(640px, 100%)',
                        maxHeight: '88vh',
                        display: 'flex',
                        flexDirection: 'column',
                        overflow: 'hidden',
                      }}
                      onClick={(e) => e.stopPropagation()}
                    >
                      <div className="row-between">
                        <div>
                          <h3 style={{ fontSize: 22, margin: 0 }}>{t('accChatTitle')}</h3>
                          <div className="hint-text">{t('accChatSubtitle')}</div>
                        </div>
                        <button
                          type="button"
                          className="icon-btn"
                          aria-label={t('close')}
                          onClick={() => setChatOpen(false)}
                        >
                          <X size={18} />
                        </button>
                      </div>

                      {chatContext && (
                        <div className="alert-inline">
                          {t('accChatSubject')}: <strong>{chatContext.subject}</strong>
                        </div>
                      )}

                      {state.supportChats.length > 0 && (
                        <div className="chips">
                          {state.supportChats.map((c) => (
                            <button
                              key={c.id}
                              type="button"
                              className={`chip ${!creatingNewThread && activeChat?.id === c.id ? 'active' : ''}`}
                              onClick={() => {
                                setCreatingNewThread(false);
                                setActiveChatId(c.id);
                              }}
                            >
                              {c.subject || t('accChatTitle')} {c.unreadForUser ? '●' : ''}
                            </button>
                          ))}
                          <button
                            type="button"
                            className={`chip ${creatingNewThread ? 'active' : ''}`}
                            onClick={() => setCreatingNewThread(true)}
                          >
                            + {t('accChatNewThread')}
                          </button>
                        </div>
                      )}

                      <div className="chat-box" style={{ flex: 1, minHeight: 240, maxHeight: 380, overflowY: 'auto' }}>
                        {currentChatMessages.length === 0 ? (
                          <p className="hint-text">{t('accChatEmpty')}</p>
                        ) : (
                          currentChatMessages.map((m) => (
                            <div key={m.id} className={`chat-bubble ${m.senderRole === 'CUSTOMER' ? 'me' : 'other'}`}>
                              <div style={{ fontSize: 11, opacity: 0.7 }}>{m.senderName}</div>
                              {m.text}
                            </div>
                          ))
                        )}
                      </div>

                      <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                        <input
                          className="input"
                          placeholder={t('accChatPlaceholder')}
                          value={chatText}
                          disabled={sendingChat}
                          autoFocus
                          onChange={(e) => setChatText(e.target.value)}
                          onKeyDown={(e) => {
                            if (e.key === 'Enter' && !e.shiftKey) {
                              e.preventDefault();
                              void handleSendCustomerMessage();
                            }
                          }}
                        />
                        <button
                          type="button"
                          className="btn btn-accent"
                          disabled={sendingChat || !chatText.trim()}
                          onClick={handleSendCustomerMessage}
                        >
                          <Send size={16} />
                          <span>{sendingChat ? t('sending') : t('send')}</span>
                        </button>
                      </div>
                    </div>
                  </div>
                )}
              </>
            );
          })()}
        </div>
      </div>
    </div>
  );
}
