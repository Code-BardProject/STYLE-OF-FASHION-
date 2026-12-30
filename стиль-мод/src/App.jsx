import React, { useEffect, useState } from 'react';
import {
  Home,
  LayoutGrid,
  ShoppingCart,
  Package,
  User,
  Boxes,
  Images,
  BarChart3,
  ShieldCheck,
  Sun,
  Moon,
  LogIn,
  Globe,
  ChevronDown,
  Download,
  Bell,
  MessageCircle,
  CheckCheck,
} from 'lucide-react';
import { useStore } from './shared/store.js';
import { APP_IMAGES } from './shared/assets.js';
import { LANGUAGE_OPTIONS, useT } from './shared/i18n.js';
import { SecurityLockGate } from './shared/SecurityLockGate.jsx';
import { AuthModal } from './shared/AuthModal.jsx';

import { UserHome } from '../User/Home.jsx';
import { UserMenu } from '../User/Menu.jsx';
import { UserCart } from '../User/Cart.jsx';
import { UserOrders } from '../User/Orders.jsx';
import { UserAccount } from '../User/Account.jsx';
import { DownloadPage } from '../User/download.jsx';
import { ProductDetailModal } from '../User/ProductDetail.jsx';

import { AdminProducts } from '../ADMIN/Products.jsx';
import { AdminSliders } from '../ADMIN/Sliders.jsx';
import { AdminOrders } from '../ADMIN/Orders.jsx';
import { AdminAnalytics } from '../ADMIN/Analytics.jsx';
import { AdminAccount } from '../ADMIN/Account.jsx';
import { AdminPortal } from '../ADMIN/AdminPortal.jsx';

export default function App() {
  const {
    state,
    toast,
    firebaseUser,
    isAdminUser,
    openAuthModal,
    userLocked,
    adminLocked,
    setUserLocked,
    setAdminLocked,
    updateState,
    adminSeenOrderIds,
    markNotificationsRead,
    markAdminOrderSeen,
  } = useStore();
  const t = useT(state.lang);

  const [userTab, setUserTab] = useState('home');
  const [adminTab, setAdminTab] = useState('products');
  const [activeProduct, setActiveProduct] = useState(null);
  const [chatContext, setChatContext] = useState(null);
  const [accountInitialSection, setAccountInitialSection] = useState('profile');
  const [adminAccountInitialSection, setAdminAccountInitialSection] = useState('security');
  const [adminNotifOpen, setAdminNotifOpen] = useState(false);
  const [adminPortalOpen, setAdminPortalOpen] = useState(false);

  const cartCount = state.cart.reduce((sum, item) => sum + Number(item.quantity || 0), 0);
  const isAdmin = isAdminUser && state.mode === 'admin';

  const unseenActiveOrdersCount = state.orders.filter(
    (o) =>
      o.status !== 'DELIVERED' &&
      o.status !== 'CANCELLED' &&
      !(adminSeenOrderIds || []).includes(o.id)
  ).length;
  const adminUnreadNotifs = state.notifications.filter((n) => n.target === 'admin' && !n.read);
  const adminUnreadChats = state.supportChats.filter((c) => Boolean(c.unreadForAdmin));
  const totalAdminBellCount = adminUnreadNotifs.length + adminUnreadChats.length;

  // Secret keyboard combination: Ctrl + Alt + A + D (layout-independent via e.code)
  useEffect(() => {
    const pressed = new Set();
    const onKeyDown = (e) => {
      if (e.code) pressed.add(e.code);
      const hasCtrl = e.ctrlKey || pressed.has('ControlLeft') || pressed.has('ControlRight');
      const hasAlt = e.altKey || pressed.has('AltLeft') || pressed.has('AltRight');
      const hasA = pressed.has('KeyA');
      const hasD = pressed.has('KeyD');
      if (hasCtrl && hasAlt && hasA && hasD) {
        e.preventDefault();
        pressed.clear();
        setActiveProduct(null);
        setAdminPortalOpen(true);
      }
    };
    const onKeyUp = (e) => {
      if (e.code) pressed.delete(e.code);
      if (!e.ctrlKey) {
        pressed.delete('ControlLeft');
        pressed.delete('ControlRight');
      }
      if (!e.altKey) {
        pressed.delete('AltLeft');
        pressed.delete('AltRight');
      }
    };
    const onBlur = () => pressed.clear();
    window.addEventListener('keydown', onKeyDown);
    window.addEventListener('keyup', onKeyUp);
    window.addEventListener('blur', onBlur);
    return () => {
      window.removeEventListener('keydown', onKeyDown);
      window.removeEventListener('keyup', onKeyUp);
      window.removeEventListener('blur', onBlur);
    };
  }, []);

  useEffect(() => {
    if (!firebaseUser && (userTab === 'orders' || userTab === 'account')) {
      setUserTab('home');
    }
  }, [firebaseUser, userTab]);

  const userNav = [
    { id: 'home', label: t('navHome'), icon: Home },
    { id: 'menu', label: t('navMenu'), icon: LayoutGrid },
    { id: 'cart', label: t('navCart'), icon: ShoppingCart, badge: cartCount },
    ...(firebaseUser
      ? [
          { id: 'orders', label: t('navOrders'), icon: Package },
          { id: 'account', label: t('navAccount'), icon: User },
        ]
      : []),
  ];

  const adminNav = [
    { id: 'products', label: t('adminProducts'), icon: Boxes },
    { id: 'sliders', label: t('adminSliders'), icon: Images },
    { id: 'orders', label: t('adminOrders'), icon: Package, badge: unseenActiveOrdersCount },
    { id: 'analytics', label: t('adminAnalytics'), icon: BarChart3 },
    { id: 'account', label: t('adminAccount'), icon: ShieldCheck },
  ];

  const navItems = isAdmin ? adminNav : userNav;
  const activeTab = isAdmin ? adminTab : userTab;
  const setActiveTab = isAdmin ? setAdminTab : setUserTab;

  const openChatFromOrder = (ctx) => {
    setChatContext(ctx);
    setAccountInitialSection('contacts');
    setUserTab('account');
  };

  const handleAuthNavigate = (targetMode, tab) => {
    if (targetMode === 'admin') {
      setAdminTab(tab || 'products');
    } else {
      setUserTab(tab || 'home');
    }
  };

  const handleOpenDownload = () => {
    if (isAdmin) {
      updateState({ mode: 'user' });
    }
    setUserTab('download');
  };

  const userDisplayName =
    state.userProfile.displayName || firebaseUser?.displayName || firebaseUser?.email?.split('@')[0] || '';
  const userInitial = (userDisplayName || 'U').trim().charAt(0).toUpperCase();

  const liveActiveProduct = activeProduct
    ? state.products.find((p) => p.id === activeProduct.id) || activeProduct
    : null;

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-inner">
          <div className="brand-row" onClick={() => setActiveTab(isAdmin ? 'products' : 'home')}>
            <div className="brand-logo-wrap">
              <img src={APP_IMAGES.logo} alt={t('brand')} className="brand-logo-img" />
            </div>
            <div className="topbar-brand-block">
              <div className="brand-name">{t('brand')}</div>
              <div className="brand-sub">{t('brandSub')}</div>
            </div>
          </div>

          <nav className="topbar-nav" aria-label={t('navMainAria')}>
            {navItems.map((item) => {
              const Icon = item.icon;
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  className={`topbar-nav-btn ${active ? (isAdmin ? 'active-admin' : 'active') : ''}`}
                  onClick={() => setActiveTab(item.id)}
                >
                  <Icon size={16} />
                  <span>{item.label}</span>
                  {item.badge > 0 && <span className="badge-count topbar-badge">{item.badge}</span>}
                </button>
              );
            })}
          </nav>

          <div className="topbar-controls">
            <div className="lang-dropdown-wrap topbar-lang-wrap">
              <Globe size={15} className="lang-dropdown-icon" />
              <select
                aria-label={t('languageLabel')}
                title={t('languageLabel')}
                className="lang-dropdown topbar-lang-dropdown"
                value={state.lang}
                onChange={(e) => updateState({ lang: e.target.value })}
              >
                {LANGUAGE_OPTIONS.map((opt) => (
                  <option key={opt.code} value={opt.code}>
                    {opt.code.toUpperCase()}
                  </option>
                ))}
              </select>
              <ChevronDown size={14} className="lang-dropdown-chevron" />
            </div>

            {!isAdmin && (
              <button
                type="button"
                className={`icon-btn topbar-download-btn ${userTab === 'download' ? 'active' : ''}`}
                title={t('navDownload')}
                aria-label={t('navDownload')}
                onClick={handleOpenDownload}
              >
                <Download size={17} />
              </button>
            )}

            {isAdmin && (
              <div className="notif-bell-wrap">
                <button
                  type="button"
                  className={`icon-btn notif-bell-btn ${totalAdminBellCount > 0 ? 'has-unread' : ''} ${adminNotifOpen ? 'active' : ''}`}
                  title="Уведомления"
                  aria-label="Уведомления"
                  onClick={() => setAdminNotifOpen((v) => !v)}
                >
                  <Bell size={17} />
                  {totalAdminBellCount > 0 && (
                    <span className="notif-bell-badge">
                      {totalAdminBellCount > 99 ? '99+' : totalAdminBellCount}
                    </span>
                  )}
                </button>

                {adminNotifOpen && (
                  <>
                    <div className="notif-bell-backdrop" onClick={() => setAdminNotifOpen(false)} />
                    <div className="notif-bell-popover">
                      <div className="notif-bell-head">
                        <strong>Уведомления</strong>
                        {totalAdminBellCount > 0 && (
                          <button
                            type="button"
                            className="notif-mark-read-btn"
                            onClick={() => markNotificationsRead('admin')}
                          >
                            <CheckCheck size={14} />
                            <span>Прочитано</span>
                          </button>
                        )}
                      </div>

                      <div className="notif-bell-list">
                        {adminUnreadChats.length === 0 && adminUnreadNotifs.length === 0 ? (
                          <div className="notif-bell-empty">
                            <Bell size={22} />
                            <span>Новых уведомлений нет</span>
                          </div>
                        ) : (
                          <>
                            {adminUnreadChats.map((chat) => (
                              <button
                                key={`chat_${chat.id}`}
                                type="button"
                                className="notif-bell-item unread"
                                onClick={() => {
                                  setAdminNotifOpen(false);
                                  setAdminAccountInitialSection('chats');
                                  setAdminTab('account');
                                }}
                              >
                                <span className="notif-item-icon chat">
                                  <MessageCircle size={15} />
                                </span>
                                <span className="notif-item-body">
                                  <strong>{chat.userName || 'Сообщение от клиента'}</strong>
                                  <span>{chat.lastMessage || chat.subject || 'Открыть чат'}</span>
                                </span>
                              </button>
                            ))}

                            {adminUnreadNotifs.slice(0, 12).map((n) => (
                              <button
                                key={n.id}
                                type="button"
                                className="notif-bell-item unread"
                                onClick={() => {
                                  setAdminNotifOpen(false);
                                  if (n.kind === 'chat') {
                                    setAdminAccountInitialSection('chats');
                                    setAdminTab('account');
                                  } else {
                                    if (n.refId) markAdminOrderSeen(n.refId);
                                    setAdminTab('orders');
                                  }
                                }}
                              >
                                <span className={`notif-item-icon ${n.kind === 'chat' ? 'chat' : 'order'}`}>
                                  {n.kind === 'chat' ? <MessageCircle size={15} /> : <Package size={15} />}
                                </span>
                                <span className="notif-item-body">
                                  <strong>{n.title}</strong>
                                  <span>{n.body}</span>
                                </span>
                                <span className="notif-item-time">{n.time}</span>
                              </button>
                            ))}
                          </>
                        )}
                      </div>
                    </div>
                  </>
                )}
              </div>
            )}

            <div className="topbar-auth-desktop">
              {firebaseUser ? (
                <button
                  type="button"
                  className="account-topbar-btn"
                  onClick={openAuthModal}
                  title={firebaseUser.email || userDisplayName}
                >
                  {firebaseUser.photoURL ? (
                    <img src={firebaseUser.photoURL} alt="" className="topbar-avatar" />
                  ) : (
                    <span className="topbar-avatar-fallback">{userInitial}</span>
                  )}
                  <span className="topbar-user-name">{userDisplayName}</span>
                  {isAdminUser && (
                    <span className="pill pill-accent" style={{ padding: '2px 7px', fontSize: 10 }}>
                      ADMIN
                    </span>
                  )}
                  {!isAdminUser && state.orders.length > 0 && (
                    <span className="badge-count">{state.orders.length}</span>
                  )}
                </button>
              ) : (
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={openAuthModal}
                >
                  <LogIn size={15} />
                  <span>{t('signIn')}</span>
                </button>
              )}
            </div>

            <button
              type="button"
              className="icon-btn"
              title={t('themeToggle')}
              aria-label={t('themeToggle')}
              onClick={() => updateState({ theme: state.theme === 'light' ? 'dark' : 'light' })}
            >
              {state.theme === 'light' ? <Moon size={17} /> : <Sun size={17} />}
            </button>
          </div>
        </div>
      </header>

      <div className="workspace">
        <main style={{ minWidth: 0 }}>
          {!isAdmin && userTab === 'home' && (
            <UserHome onOpenProduct={setActiveProduct} onNavigate={setUserTab} />
          )}
          {!isAdmin && userTab === 'menu' && <UserMenu onOpenProduct={setActiveProduct} />}
          {!isAdmin && userTab === 'cart' && <UserCart onNavigate={setUserTab} />}
          {!isAdmin && firebaseUser && userTab === 'orders' && (
            <UserOrders onOpenChat={openChatFromOrder} />
          )}
          {!isAdmin && firebaseUser && userTab === 'account' && (
            <UserAccount
              key={accountInitialSection}
              initialSection={accountInitialSection}
              chatContext={chatContext}
              onClearChatContext={() => setChatContext(null)}
              onOpenProduct={setActiveProduct}
            />
          )}
          {!isAdmin && userTab === 'download' && <DownloadPage onNavigate={setUserTab} />}

          {isAdmin && adminTab === 'products' && <AdminProducts />}
          {isAdmin && adminTab === 'sliders' && <AdminSliders />}
          {isAdmin && adminTab === 'orders' && <AdminOrders />}
          {isAdmin && adminTab === 'analytics' && <AdminAnalytics />}
          {isAdmin && adminTab === 'account' && (
            <AdminAccount key={adminAccountInitialSection} initialSection={adminAccountInitialSection} />
          )}
        </main>
      </div>

      <nav className="bottom-nav" aria-label={t('navMobileAria')}>
        <div className="bottom-nav-inner">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                className={`bnav-btn ${active ? 'active' : ''}`}
                onClick={() => setActiveTab(item.id)}
              >
                <Icon size={19} />
                <span>{item.label}</span>
                {item.badge > 0 && <span className="bnav-badge">{item.badge}</span>}
              </button>
            );
          })}
          {!firebaseUser && (
            <button
              type="button"
              className="bnav-btn"
              onClick={openAuthModal}
            >
              <LogIn size={19} />
              <span>{t('signIn')}</span>
            </button>
          )}
        </div>
      </nav>

      <ProductDetailModal
        product={liveActiveProduct}
        onClose={() => setActiveProduct(null)}
        onAskQuestion={(ctx) => {
          setChatContext(ctx);
          setAccountInitialSection('contacts');
          setUserTab('account');
        }}
      />
      <AuthModal onNavigate={handleAuthNavigate} />
      <AdminPortal
        open={adminPortalOpen}
        onClose={() => setAdminPortalOpen(false)}
        onEnterAdmin={() => {
          updateState({ mode: 'admin' });
          setAdminTab('products');
          setAdminPortalOpen(false);
        }}
      />

      {!isAdmin && userLocked && (
        <SecurityLockGate
          title={t('userLockTitle')}
          subtitle={t('userLockSubtitle')}
          security={state.userSecurity}
          onUnlock={() => setUserLocked(false)}
        />
      )}

      {isAdmin && adminLocked && (
        <SecurityLockGate
          title={t('adminLockTitle')}
          subtitle={t('adminLockSubtitle')}
          security={state.adminSecurity}
          onUnlock={() => setAdminLocked(false)}
        />
      )}

      {toast && <div className={`toast ${toast.tone}`}>{toast.message}</div>}
    </div>
  );
}
