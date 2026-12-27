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
} from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { SOUND_CATALOG, getProductImage } from '../src/shared/assets.js';
import { CUSTOMER_CARD_BRANDS, detectCardBrand, formatAddress, formatAmd } from '../src/shared/constants.js';
import { playNotificationSound, testVibration } from '../src/shared/sound.js';
import { enrollBiometric, hashPin } from '../src/shared/security.js';
import { SOCIAL_PLATFORMS, buildEmailHref, buildPhoneHref } from '../src/shared/socialLinks.js';
import { useT } from '../src/shared/i18n.js';

const SECTIONS = [
  { id: 'profile', label: 'Личные данные', icon: User },
  { id: 'settings', label: 'Настройки и защита', icon: Settings },
  { id: 'language', label: 'Язык', icon: Globe },
  { id: 'notifications', label: 'Уведомления', icon: Bell },
  { id: 'addresses', label: 'Адрес доставки', icon: MapPin },
  { id: 'cards', label: 'Банковская карта', icon: CreditCard },
  { id: 'favorites', label: 'Избранное', icon: Heart },
  { id: 'sound', label: 'Звук и вибрация', icon: Volume2 },
  { id: 'theme', label: 'Тема день и ночь', icon: SunMoon },
  { id: 'contacts', label: 'Контакты и поддержка', icon: MessageCircle },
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
  const [chatText, setChatText] = useState('');
  const [sendingChat, setSendingChat] = useState(false);
  const [activeChatId, setActiveChatId] = useState('');

  const userNotifications = state.notifications.filter((n) => n.target === 'user');
  const favoriteProducts = state.products.filter((p) => state.favorites.includes(p.id));
  const activeChat = state.supportChats.find((c) => c.id === activeChatId) || state.supportChats[0];
  const currentChatMessages = activeChat?.id ? activeChatMessages[activeChat.id] || [] : [];

  useEffect(() => {
    if (chatContext) {
      setSection('contacts');
      setMobileInDetail(true);
    }
  }, [chatContext]);

  useEffect(() => {
    if (section !== 'contacts' || !activeChat?.id) return undefined;
    return subscribeChatMessages(activeChat.id);
  }, [section, activeChat?.id, subscribeChatMessages]);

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
    const res = await enrollBiometric(state.userProfile.email || 'Покупатель Стиль Моды');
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
    showToast(mode === 'face' ? 'Face ID подключён' : 'Отпечаток пальца подключён', 'success');
  };

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">Личный кабинет покупателя</div>
          <h1 className="page-title">{state.userProfile.displayName || 'Кабинет'}</h1>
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
        <nav className="account-menu" aria-label="Меню кабинета">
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
                <span>{item.label}</span>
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
            <ArrowLeft size={15} /> Назад к меню
          </button>
          {section === 'profile' && (
            <>
              <h3 style={{ fontSize: 24 }}>Личные данные</h3>
              <div className="grid-2">
                <div className="field">
                  <label>Имя и фамилия</label>
                  <input
                    className="input"
                    value={state.userProfile.displayName}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, userProfile: { ...p.userProfile, displayName: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>Телефон</label>
                  <input
                    className="input"
                    value={state.userProfile.phone}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, userProfile: { ...p.userProfile, phone: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>Email</label>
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
                  <label>Предпочтительный шоурум</label>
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
                Сохранить профиль
              </button>
            </>
          )}

          {section === 'settings' && (
            <>
              <div className="row-between">
                <h3 style={{ fontSize: 24 }}>Настройки и безопасность</h3>
                <button type="button" className="btn btn-outline btn-sm" onClick={() => setUserLocked(true)}>
                  <Lock size={14} /> Заблокировать сейчас
                </button>
              </div>
              <div className="card-muted stack-sm">
                <div className="row-gap">
                  <ShieldCheck size={16} style={{ color: 'var(--sage)' }} />
                  <strong>PIN-код приложения</strong>
                </div>
                <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                  <input
                    className="input"
                    type="password"
                    inputMode="numeric"
                    maxLength={6}
                    placeholder="4–6 цифр"
                    value={pinInput}
                    onChange={(e) => setPinInput(e.target.value.replace(/\D/g, ''))}
                  />
                  <button type="button" className="btn btn-primary btn-sm" onClick={enablePin}>
                    Сохранить PIN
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
                    Отключить PIN
                  </button>
                )}
              </div>
              <div className="row-gap">
                <button type="button" className="btn btn-outline" onClick={() => connectBiometric('fingerprint')}>
                  <Fingerprint size={16} /> Вход по отпечатку
                </button>
                <button type="button" className="btn btn-outline" onClick={() => connectBiometric('face')}>
                  <ScanFace size={16} /> Вход по лицу (Face ID)
                </button>
              </div>
            </>
          )}

          {section === 'language' && (
            <>
              <h3 style={{ fontSize: 24 }}>Язык интерфейса</h3>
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
              <h3 style={{ fontSize: 24 }}>Уведомления</h3>
              {userNotifications.length === 0 ? (
                <p className="hint-text">Пока нет уведомлений.</p>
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
              <h3 style={{ fontSize: 24 }}>Адреса доставки (CRUD)</h3>
              <div className="grid-2">
                <div className="field">
                  <label>Название (Дом / Офис)</label>
                  <input className="input" value={addrForm.label} onChange={(e) => setAddrForm({ ...addrForm, label: e.target.value })} />
                </div>
                <div className="field">
                  <label>Город / село</label>
                  <input className="input" value={addrForm.city} onChange={(e) => setAddrForm({ ...addrForm, city: e.target.value })} />
                </div>
                <div className="field">
                  <label>Улица *</label>
                  <input className="input" value={addrForm.street} onChange={(e) => setAddrForm({ ...addrForm, street: e.target.value })} />
                </div>
                <div className="field">
                  <label>Дом / квартира</label>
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
                <Plus size={15} /> Добавить адрес
              </button>
              <div className="divider" />
              {state.userAddresses.map((addr) => (
                <div key={addr.id} className="card-muted row-between">
                  <div>
                    <strong>{addr.label}</strong> {addr.primaryFlag && <span className="pill pill-success">Основной</span>}
                    <div className="hint-text">{formatAddress(addr)}</div>
                  </div>
                  <button type="button" className="btn btn-danger btn-sm" onClick={() => deleteUserAddress(addr.id)}>
                    <Trash2 size={14} />
                  </button>
                </div>
              ))}
            </>
          )}

          {section === 'cards' && (
            <>
              <h3 style={{ fontSize: 24 }}>Банковские карты для оплаты</h3>
              <p className="alert-inline">
                Безопасное хранение: полный номер карты и CVV никогда не сохраняются — остаются только бренд и последние 4 цифры.
              </p>
              <div className="grid-2">
                <div className="field">
                  <label>Номер карты (16 цифр)</label>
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
                  <label>Имя владельца</label>
                  <input
                    className="input"
                    value={cardForm.holderName}
                    onChange={(e) => setCardForm({ ...cardForm, holderName: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Срок (MM/YY)</label>
                  <input
                    className="input"
                    placeholder="08/28"
                    value={cardForm.expiry}
                    onChange={(e) => setCardForm({ ...cardForm, expiry: e.target.value.slice(0, 5) })}
                  />
                </div>
                <div className="field">
                  <label>Платёжная система</label>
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
                Сохранить карту
              </button>
              <div className="divider" />
              {state.userCards.map((card) => (
                <div key={card.id} className="card-muted row-between">
                  <div>
                    <strong>{card.brand} •••• {card.last4}</strong> · до {card.expiry}
                    <div className="hint-text">{card.holderName}</div>
                  </div>
                  <div className="row-gap">
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => setPrimaryUserCard(card.id)}>
                      <Star size={14} fill={card.primaryFlag ? 'currentColor' : 'none'} />
                      {card.primaryFlag ? 'Основная' : 'Сделать основной'}
                    </button>
                    <button type="button" className="btn btn-danger btn-sm" onClick={() => deleteUserCard(card.id)}>
                      <Trash2 size={14} />
                    </button>
                  </div>
                </div>
              ))}
            </>
          )}

          {section === 'favorites' && (
            <>
              <h3 style={{ fontSize: 24 }}>Избранные товары ({favoriteProducts.length})</h3>
              {favoriteProducts.length === 0 ? (
                <p className="hint-text">Вы пока не добавили товары в избранное.</p>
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
                            <ShoppingBag size={14} /> В корзину
                          </button>
                          <button type="button" className="btn btn-danger btn-sm" onClick={() => toggleFavorite(p.id)}>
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
              <h3 style={{ fontSize: 24 }}>Звуковые уведомления и вибрация</h3>
              <label className="switch-row">
                <span>Включить звуки уведомлений</span>
                <input
                  type="checkbox"
                  className="switch"
                  checked={state.soundPrefs.enabled}
                  onChange={(e) => updateState((p) => ({ ...p, soundPrefs: { ...p.soundPrefs, enabled: e.target.checked } }))}
                />
              </label>
              <label className="switch-row">
                <span>Вибрация при событиях</span>
                <input
                  type="checkbox"
                  className="switch"
                  checked={state.soundPrefs.vibrate}
                  onChange={(e) => updateState((p) => ({ ...p, soundPrefs: { ...p.soundPrefs, vibrate: e.target.checked } }))}
                />
              </label>
              <div className="field">
                <label>Мелодия ({SOUND_CATALOG.length} доступно из assets/notificationss/)</label>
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
                  Громкость: {Math.round((Number(state.soundPrefs.volume ?? 0.85)) * 100)}%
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
                  <Volume2 size={15} /> Прослушать сигнал
                </button>
                <button type="button" className="btn btn-outline btn-sm" onClick={testVibration}>
                  Проверить вибрацию
                </button>
              </div>
            </>
          )}

          {section === 'theme' && (
            <>
              <h3 style={{ fontSize: 24 }}>Тема день и ночь</h3>
              <div className="grid-2">
                <button
                  type="button"
                  className={`btn ${state.theme === 'light' ? 'btn-accent' : 'btn-outline'}`}
                  onClick={() => updateState({ theme: 'light' })}
                >
                  ☀️ {t('themeLight')} (Светлый шоурум)
                </button>
                <button
                  type="button"
                  className={`btn ${state.theme === 'dark' ? 'btn-accent' : 'btn-outline'}`}
                  onClick={() => updateState({ theme: 'dark' })}
                >
                  🌙 {t('themeDark')} (Вечерний салон)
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

            const handleSendCustomerMessage = async () => {
              if (!chatText.trim() || sendingChat) return;
              setSendingChat(true);
              const createdId = await sendChatMessage({
                chatId: activeChat?.id || '',
                subject: chatContext?.subject || 'Обращение покупателя',
                contextType: chatContext?.contextType || 'GENERAL',
                contextTitle: chatContext?.contextTitle || '',
                text: chatText,
              });
              setSendingChat(false);
              if (createdId) {
                setActiveChatId(createdId);
                setChatText('');
                onClearChatContext?.();
              }
            };

            return (
              <>
                <h3 style={{ fontSize: 24 }}>Контакты и обратная связь</h3>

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
                          <span className="contact-link-label">Телефон</span>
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
                          <span className="contact-link-label">Email</span>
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
                    <p className="hint-text">Контакты и соцсети пока не заполнены администратором.</p>
                  </div>
                )}

                {chatContext && (
                  <div className="alert-inline">
                    Обращение по теме: <strong>{chatContext.subject}</strong>
                  </div>
                )}

                <div className="chat-box">
                  {currentChatMessages.length === 0 ? (
                    <p className="hint-text">Напишите сообщение администратору магазина — оно сразу появится в ADMIN/чаты и в приложении.</p>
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
                    placeholder="Написать в поддержку..."
                    value={chatText}
                    disabled={sendingChat}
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
                    {sendingChat ? 'Отправка...' : 'Отправить'}
                  </button>
                </div>
              </>
            );
          })()}
        </div>
      </div>
    </div>
  );
}
