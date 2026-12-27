import React, { useEffect, useState } from 'react';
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
} from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import {
  ARMENIAN_BANKS,
  PAYOUT_BRANDS,
  FEEDBACK_CATEGORIES,
  detectCardBrand,
  formatAddress,
} from '../src/shared/constants.js';
import { SOUND_CATALOG } from '../src/shared/assets.js';
import { playNotificationSound, testVibration } from '../src/shared/sound.js';
import { enrollBiometric, hashPin } from '../src/shared/security.js';
import { checkBackendHealth } from '../src/shared/paymentApi.js';
import { SOCIAL_PLATFORMS } from '../src/shared/socialLinks.js';
import { useT } from '../src/shared/i18n.js';

const SECTIONS = [
  { id: 'profile', label: 'Личные данные', icon: User },
  { id: 'security', label: 'Настройки и безопасность', icon: Settings },
  { id: 'socials', label: 'Менеджер и соцсети', icon: Share2 },
  { id: 'language', label: 'Язык', icon: Globe },
  { id: 'notifications', label: 'Уведомления', icon: Bell },
  { id: 'stores', label: 'Адреса магазинов', icon: Store },
  { id: 'payoutCards', label: 'Банковская карта (вывод)', icon: CreditCard },
  { id: 'promos', label: 'Промокоды и акции', icon: Tag },
  { id: 'chats', label: 'Чаты с покупателями', icon: MessageCircle },
  { id: 'sound', label: 'Звук и вибрация', icon: Volume2 },
  { id: 'theme', label: 'Тема день и ночь', icon: SunMoon },
  { id: 'feedback', label: 'Связь с разработчиком', icon: MessageSquarePlus },
];

export function AdminAccount() {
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

  const [section, setSection] = useState('security');
  const [mobileInDetail, setMobileInDetail] = useState(false);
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

  useEffect(() => {
    if (section !== 'chats' || !activeChat?.id) return undefined;
    return subscribeChatMessages(activeChat.id);
  }, [section, activeChat?.id, subscribeChatMessages]);

  const resolvedBank =
    payoutForm.bankName === 'Другой банк' ? payoutForm.customBank.trim() : payoutForm.bankName;

  const enableAdminPin = async () => {
    const clean = pinInput.replace(/\D/g, '');
    if (clean.length < 4 || clean.length > 6) {
      showToast('Введите PIN-код от 4 до 6 цифр', 'error');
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
    showToast('Блокировка ADMIN по PIN-коду включена', 'success');
  };

  const enableAdminBiometric = async (mode) => {
    const res = await enrollBiometric(state.adminProfile.email || 'ADMIN Стиль Моды');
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
    showToast(
      mode === 'face'
        ? 'Разблокировка по лицу (Face ID) активирована'
        : 'Разблокировка по отпечатку пальца активирована',
      'success'
    );
  };

  const testServer = async () => {
    const res = await checkBackendHealth(state.backendUrl);
    setBackendStatus(res);
    showToast(
      res.online ? 'Сервер backend/ доступен' : 'Сервер backend/ не отвечает',
      res.online ? 'success' : 'warning'
    );
  };

  const cardPreviewNumber = payoutForm.rawNumber
    ? payoutForm.rawNumber.padEnd(16, '•').replace(/(.{4})/g, '$1 ').trim()
    : '•••• •••• •••• ••••';

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">ADMIN · Кабинет администратора</div>
          <h1 className="page-title">{state.adminProfile.displayName || 'Администратор'}</h1>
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
        <nav className="account-menu" aria-label="Меню кабинета администратора">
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
              <h3 style={{ fontSize: 24 }}>Личные данные администратора</h3>
              <div className="grid-2">
                <div className="field">
                  <label>Имя и фамилия</label>
                  <input
                    className="input"
                    value={state.adminProfile.displayName}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, adminProfile: { ...p.adminProfile, displayName: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>Должность</label>
                  <input
                    className="input"
                    value={state.adminProfile.roleTitle}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, adminProfile: { ...p.adminProfile, roleTitle: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>Телефон</label>
                  <input
                    className="input"
                    value={state.adminProfile.phone}
                    onChange={(e) =>
                      updateState((p) => ({ ...p, adminProfile: { ...p.adminProfile, phone: e.target.value } }))
                    }
                  />
                </div>
                <div className="field">
                  <label>Email</label>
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
                Сохранить профиль
              </button>
            </>
          )}

          {section === 'security' && (
            <>
              <div className="row-between">
                <div>
                  <h3 style={{ fontSize: 24 }}>Настройки и безопасность приложения</h3>
                  <p className="hint-text">Блокировка и разблокировка по PIN-коду, лицу (Face ID) или отпечатку пальца</p>
                </div>
                <button type="button" className="btn btn-accent btn-sm" onClick={() => setAdminLocked(true)}>
                  <Lock size={15} /> Заблокировать ADMIN
                </button>
              </div>

              <div className="card-muted stack-sm">
                <div className="row-between">
                  <div className="row-gap">
                    <ShieldCheck size={17} style={{ color: 'var(--sage)' }} />
                    <strong>PIN-код (SHA-256)</strong>
                  </div>
                  <span className={`pill ${state.adminSecurity.pinEnabled ? 'pill-success' : ''}`}>
                    {state.adminSecurity.pinEnabled ? 'Включён' : 'Выключен'}
                  </span>
                </div>
                <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                  <input
                    className="input"
                    type="password"
                    inputMode="numeric"
                    maxLength={6}
                    placeholder="Новый PIN (4–6 цифр)"
                    value={pinInput}
                    onChange={(e) => setPinInput(e.target.value.replace(/\D/g, ''))}
                  />
                  <button type="button" className="btn btn-primary btn-sm" onClick={enableAdminPin}>
                    Установить PIN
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
                    Отключить PIN-код
                  </button>
                )}
              </div>

              <div className="card-muted stack-sm">
                <div className="row-between">
                  <strong>Биометрия (WebAuthn: Face ID / Touch ID / Windows Hello)</strong>
                  <span className={`pill ${state.adminSecurity.biometricEnabled ? 'pill-success' : ''}`}>
                    {state.adminSecurity.biometricEnabled
                      ? state.adminSecurity.biometricMode === 'face'
                        ? 'Face ID активен'
                        : 'Отпечаток активен'
                      : 'Не подключена'}
                  </span>
                </div>
                <div className="row-gap">
                  <button type="button" className="btn btn-outline" onClick={() => enableAdminBiometric('face')}>
                    <ScanFace size={17} /> Подключить вход по лицу
                  </button>
                  <button type="button" className="btn btn-outline" onClick={() => enableAdminBiometric('fingerprint')}>
                    <Fingerprint size={17} /> Подключить отпечаток пальца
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
                      Отключить биометрию
                    </button>
                  )}
                </div>
              </div>

              <div className="card-muted stack-sm">
                <div className="row-gap">
                  <Server size={16} style={{ color: 'var(--accent)' }} />
                  <strong>Адрес платёжного сервера (backend/)</strong>
                </div>
                <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                  <input
                    className="input"
                    placeholder="По умолчанию /api (или https://fashionstylee.duckdns.org)"
                    value={state.backendUrl}
                    onChange={(e) => updateState({ backendUrl: e.target.value })}
                  />
                  <button type="button" className="btn btn-outline btn-sm" onClick={testServer}>
                    Проверить
                  </button>
                </div>
                {backendStatus && (
                  <span className={`pill ${backendStatus.online ? 'pill-success' : 'pill-warning'}`}>
                    {backendStatus.online
                      ? `Online · Idram: ${backendStatus.idramConfigured ? 'OK' : 'Нет ключей'} · Ameriabank: ${backendStatus.ameriabankConfigured ? 'OK' : 'Нет ключей'}`
                      : 'Сервер недоступен'}
                  </span>
                )}
              </div>

              <div className="card-muted stack-sm">
                <strong>Настройки доставки и магазина</strong>
                <div className="grid-2">
                  <div className="field">
                    <label>Телефон поддержки</label>
                    <input
                      className="input"
                      value={state.storeSettings.supportPhone}
                      onChange={(e) =>
                        updateState((p) => ({ ...p, storeSettings: { ...p.storeSettings, supportPhone: e.target.value } }))
                      }
                    />
                  </div>
                  <div className="field">
                    <label>Бесплатная доставка от (֏)</label>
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
                    <label>Стоимость доставки (֏)</label>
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
                    <label>Глобальная скидка (%)</label>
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
                  Сохранить настройки магазина
                </button>
              </div>
            </>
          )}

          {section === 'socials' && (
            <>
              <div>
                <h3 style={{ fontSize: 24 }}>Менеджер и соцсети</h3>
                <p className="hint-text">
                  Все заполненные контакты и ссылки автоматически отображаются кликабельными кнопками в разделе «Контакты и поддержка» у покупателей и в приложении.
                </p>
              </div>
              <div className="grid-2">
                <div className="field">
                  <label>Телефон поддержки / менеджера</label>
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
                  <label>Email поддержки</label>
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
                Сохранить контакты и соцсети
              </button>
            </>
          )}

          {section === 'language' && (
            <>
              <h3 style={{ fontSize: 24 }}>Язык интерфейса</h3>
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
              <h3 style={{ fontSize: 24 }}>Уведомления администратора</h3>
              {adminNotifications.length === 0 ? (
                <p className="hint-text">Новых событий пока нет.</p>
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
              <h3 style={{ fontSize: 24 }}>Адреса магазинов и складов</h3>
              <div className="grid-2">
                <div className="field">
                  <label>Название точки *</label>
                  <input className="input" value={shopForm.name} onChange={(e) => setShopForm({ ...shopForm, name: e.target.value })} />
                </div>
                <div className="field">
                  <label>Город</label>
                  <input className="input" value={shopForm.city} onChange={(e) => setShopForm({ ...shopForm, city: e.target.value })} />
                </div>
                <div className="field">
                  <label>Улица *</label>
                  <input className="input" value={shopForm.street} onChange={(e) => setShopForm({ ...shopForm, street: e.target.value })} />
                </div>
                <div className="field">
                  <label>Дом / помещение</label>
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
                <Plus size={15} /> Добавить магазин / склад
              </button>
              <div className="divider" />
              {state.storeAddresses.map((s) => (
                <div key={s.id} className="card-muted row-between">
                  <div>
                    <strong>{s.name}</strong>
                    <div className="hint-text">{formatAddress(s)}</div>
                  </div>
                  <button type="button" className="btn btn-danger btn-sm" onClick={() => deleteStoreAddress(s.id)}>
                    <Trash2 size={14} />
                  </button>
                </div>
              ))}
            </>
          )}

          {section === 'payoutCards' && (
            <>
              <h3 style={{ fontSize: 24 }}>Банковские карты для вывода средств</h3>
              <div className="bank-card-preview">
                <div className="row-between">
                  <strong style={{ fontSize: 18 }}>{resolvedBank || 'Выберите банк'}</strong>
                  <span className="pill" style={{ background: 'rgba(255,255,255,0.2)', color: '#fff' }}>
                    {payoutForm.brand}
                  </span>
                </div>
                <div className="bank-card-number">{cardPreviewNumber}</div>
                <div className="row-between">
                  <div>
                    <div style={{ fontSize: 10, opacity: 0.72 }}>ВЛАДЕЛЕЦ</div>
                    <strong>{(payoutForm.holderName || 'ИМЯ ФАМИЛИЯ').toUpperCase()}</strong>
                  </div>
                  <div>
                    <div style={{ fontSize: 10, opacity: 0.72 }}>СРОК</div>
                    <strong>{payoutForm.expiry || 'ММ/ГГ'}</strong>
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
                    {bank}
                  </button>
                ))}
              </div>

              {payoutForm.bankName === 'Другой банк' && (
                <input
                  className="input"
                  placeholder="Название вашего банка"
                  value={payoutForm.customBank}
                  onChange={(e) => setPayoutForm({ ...payoutForm, customBank: e.target.value })}
                />
              )}

              <div className="grid-2">
                <div className="field">
                  <label>Платёжная система</label>
                  <select
                    className="select"
                    value={payoutForm.brand}
                    onChange={(e) => setPayoutForm({ ...payoutForm, brand: e.target.value })}
                  >
                    {PAYOUT_BRANDS.map((b) => <option key={b} value={b}>{b}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Номер карты (сохраняются только последние 4)</label>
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
                  <label>Владелец</label>
                  <input
                    className="input"
                    value={payoutForm.holderName}
                    onChange={(e) => setPayoutForm({ ...payoutForm, holderName: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Срок действия (MM/YY)</label>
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
                Сохранить карту для вывода
              </button>

              <div className="divider" />
              {state.adminPayoutCards.map((card) => (
                <div key={card.id} className="card-muted row-between">
                  <div>
                    <strong>{card.bankName} · {card.brand}</strong>
                    <div className="hint-text">•••• {card.last4} · до {card.expiry} · {card.holderName}</div>
                  </div>
                  <div className="row-gap">
                    <button type="button" className="btn btn-outline btn-sm" onClick={() => setPrimaryAdminPayoutCard(card.id)}>
                      <Star size={14} fill={card.primaryFlag ? 'currentColor' : 'none'} />
                      {card.primaryFlag ? 'Основная' : 'Сделать основной'}
                    </button>
                    <button type="button" className="btn btn-danger btn-sm" onClick={() => deleteAdminPayoutCard(card.id)}>
                      <Trash2 size={14} />
                    </button>
                  </div>
                </div>
              ))}
            </>
          )}

          {section === 'promos' && (
            <>
              <h3 style={{ fontSize: 24 }}>Промокоды</h3>
              <div className="grid-3">
                <input
                  className="input"
                  placeholder="КОД (напр. SUMMER10)"
                  value={promoForm.code}
                  onChange={(e) => setPromoForm({ ...promoForm, code: e.target.value.toUpperCase() })}
                />
                <input
                  className="input"
                  type="number"
                  min={1}
                  max={90}
                  placeholder="Скидка %"
                  value={promoForm.discountPercent}
                  onChange={(e) => setPromoForm({ ...promoForm, discountPercent: Number(e.target.value) })}
                />
                <input
                  className="input"
                  type="number"
                  min={0}
                  placeholder="Мин. заказ (֏)"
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
                Сохранить промокод
              </button>
              <div className="divider" />
              {state.promoCodes.map((pc) => (
                <div key={pc.id} className="card-muted row-between">
                  <div>
                    <strong>{pc.code}</strong> · −{pc.discountPercent}%
                    <div className="hint-text">Мин. сумма: {pc.minOrderRub} ֏</div>
                  </div>
                  <button type="button" className="btn btn-danger btn-sm" onClick={() => deletePromoCode(pc.id)}>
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
                <h3 style={{ fontSize: 24 }}>Чаты с покупателями</h3>
                {state.supportChats.length === 0 ? (
                  <p className="hint-text">Обращений пока нет.</p>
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
                          <strong>{activeChat.userName || 'Покупатель'}</strong>
                          <div className="hint-text">{activeChat.subject}</div>
                        </div>
                        {activeChat.contextTitle && <span className="pill">{activeChat.contextTitle}</span>}
                      </div>
                    )}
                    <div className="chat-box">
                      {currentChatMessages.length === 0 ? (
                        <p className="hint-text">Сообщений в этом чате пока нет.</p>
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
                        placeholder="Ответ администратора..."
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
                        {sendingReply ? 'Отправка...' : 'Ответить'}
                      </button>
                    </div>
                  </>
                )}
              </>
            );
          })()}

          {section === 'sound' && (
            <>
              <h3 style={{ fontSize: 24 }}>Звуковые уведомления и вибрация (ADMIN)</h3>
              <label className="switch-row">
                <span>Звуковые оповещения о новых заказах</span>
                <input
                  type="checkbox"
                  className="switch"
                  checked={state.adminSoundPrefs.enabled}
                  onChange={(e) => updateState((p) => ({ ...p, adminSoundPrefs: { ...p.adminSoundPrefs, enabled: e.target.checked } }))}
                />
              </label>
              <label className="switch-row">
                <span>Вибрация</span>
                <input
                  type="checkbox"
                  className="switch"
                  checked={state.adminSoundPrefs.vibrate}
                  onChange={(e) => updateState((p) => ({ ...p, adminSoundPrefs: { ...p.adminSoundPrefs, vibrate: e.target.checked } }))}
                />
              </label>
              <div className="field">
                <label>Мелодия ({SOUND_CATALOG.length} файлов)</label>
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
                  Громкость: {Math.round((Number(state.adminSoundPrefs.volume ?? 0.85)) * 100)}%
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
                  <Volume2 size={15} /> Прослушать сигнал
                </button>
                <button type="button" className="btn btn-outline btn-sm" onClick={testVibration}>
                  Тест вибрации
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
                  ☀️ {t('themeLight')}
                </button>
                <button
                  type="button"
                  className={`btn ${state.theme === 'dark' ? 'btn-accent' : 'btn-outline'}`}
                  onClick={() => updateState({ theme: 'dark' })}
                >
                  🌙 {t('themeDark')}
                </button>
              </div>
            </>
          )}

          {section === 'feedback' && (
            <>
              <h3 style={{ fontSize: 24 }}>Контакты и обратная связь с разработчиком</h3>
              <div className="field">
                <label>Категория обращения</label>
                <select
                  className="select"
                  value={fbForm.category}
                  onChange={(e) => setFbForm({ ...fbForm, category: e.target.value })}
                >
                  {FEEDBACK_CATEGORIES.map((c) => (
                    <option key={c.id} value={c.id}>{c.label}</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Тема *</label>
                <input
                  className="input"
                  value={fbForm.subject}
                  onChange={(e) => setFbForm({ ...fbForm, subject: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Сообщение *</label>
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
                Отправить разработчику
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
