import React, { useState } from 'react';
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
  Wifi,
  WifiOff,
} from 'lucide-react';
import { useStore } from './shared/store.js';
import { APP_IMAGES } from './shared/assets.js';
import { useT } from './shared/i18n.js';
import { SecurityLockGate } from './shared/SecurityLockGate.jsx';

import { UserHome } from '../User/Home.jsx';
import { UserMenu } from '../User/Menu.jsx';
import { UserCart } from '../User/Cart.jsx';
import { UserOrders } from '../User/Orders.jsx';
import { UserAccount } from '../User/Account.jsx';
import { ProductDetailModal } from '../User/ProductDetail.jsx';

import { AdminProducts } from '../ADMIN/Products.jsx';
import { AdminSliders } from '../ADMIN/Sliders.jsx';
import { AdminOrders } from '../ADMIN/Orders.jsx';
import { AdminAnalytics } from '../ADMIN/Analytics.jsx';
import { AdminAccount } from '../ADMIN/Account.jsx';

export default function App() {
  const {
    state,
    toast,
    isFirebaseConfigured,
    firebaseUser,
    userLocked,
    adminLocked,
    setUserLocked,
    setAdminLocked,
    updateState,
  } = useStore();
  const t = useT(state.lang);

  const [userTab, setUserTab] = useState('home');
  const [adminTab, setAdminTab] = useState('products');
  const [activeProduct, setActiveProduct] = useState(null);
  const [chatContext, setChatContext] = useState(null);
  const [accountInitialSection, setAccountInitialSection] = useState('profile');

  const cartCount = state.cart.reduce((sum, item) => sum + Number(item.quantity || 0), 0);
  const isAdmin = state.mode === 'admin';

  const userNav = [
    { id: 'home', label: t('navHome'), icon: Home },
    { id: 'menu', label: t('navMenu'), icon: LayoutGrid },
    { id: 'cart', label: t('navCart'), icon: ShoppingCart, badge: cartCount },
    { id: 'orders', label: t('navOrders'), icon: Package },
    { id: 'account', label: t('navAccount'), icon: User },
  ];

  const adminNav = [
    { id: 'products', label: t('adminProducts'), icon: Boxes },
    { id: 'sliders', label: t('adminSliders'), icon: Images },
    { id: 'orders', label: t('adminOrders'), icon: Package, badge: state.orders.length },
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

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar-inner">
          <div className="brand-row" onClick={() => setActiveTab(isAdmin ? 'products' : 'home')}>
            <img src={APP_IMAGES.logo} alt={t('brand')} className="brand-logo" />
            <div>
              <div className="brand-name">{t('brand')}</div>
              <div className="brand-sub">{t('brandSub')}</div>
            </div>
          </div>

          <div className="topbar-controls">
            <span className={`status-pill ${isFirebaseConfigured && firebaseUser ? 'live' : ''}`}>
              {isFirebaseConfigured && firebaseUser ? <Wifi size={13} /> : <WifiOff size={13} />}
              {isFirebaseConfigured && firebaseUser ? t('firebaseLiveBadge') : t('localModeBadge')}
            </span>

            <div className="mode-switch" role="tablist" aria-label="Режим приложения">
              <button
                type="button"
                className={`mode-btn ${!isAdmin ? 'active' : ''}`}
                onClick={() => updateState({ mode: 'user' })}
              >
                {t('switchUser')}
              </button>
              <button
                type="button"
                className={`mode-btn ${isAdmin ? 'active-admin' : ''}`}
                onClick={() => updateState({ mode: 'admin' })}
              >
                {t('switchAdmin')}
              </button>
            </div>

            <button
              type="button"
              className="icon-btn"
              title="Язык (RU / HY / EN)"
              onClick={() => {
                const order = ['ru', 'hy', 'en'];
                const next = order[(order.indexOf(state.lang) + 1) % order.length];
                updateState({ lang: next });
              }}
              style={{ fontWeight: 700, fontSize: 12 }}
            >
              {state.lang.toUpperCase()}
            </button>

            <button
              type="button"
              className="icon-btn"
              title="Тема день / ночь"
              onClick={() => updateState({ theme: state.theme === 'light' ? 'dark' : 'light' })}
            >
              {state.theme === 'light' ? <Moon size={17} /> : <Sun size={17} />}
            </button>
          </div>
        </div>
      </header>

      <div className="workspace">
        <aside className="side-rail" aria-label="Основная навигация">
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                className={`rail-btn ${active ? (isAdmin ? 'active-admin' : 'active') : ''}`}
                onClick={() => setActiveTab(item.id)}
              >
                <span className="rail-btn-left">
                  <Icon size={18} />
                  <span>{item.label}</span>
                </span>
                {item.badge > 0 && <span className="badge-count">{item.badge}</span>}
              </button>
            );
          })}
        </aside>

        <main style={{ minWidth: 0 }}>
          {!isAdmin && userTab === 'home' && (
            <UserHome onOpenProduct={setActiveProduct} onNavigate={setUserTab} />
          )}
          {!isAdmin && userTab === 'menu' && <UserMenu onOpenProduct={setActiveProduct} />}
          {!isAdmin && userTab === 'cart' && <UserCart onNavigate={setUserTab} />}
          {!isAdmin && userTab === 'orders' && <UserOrders onOpenChat={openChatFromOrder} />}
          {!isAdmin && userTab === 'account' && (
            <UserAccount
              key={accountInitialSection}
              initialSection={accountInitialSection}
              chatContext={chatContext}
              onClearChatContext={() => setChatContext(null)}
            />
          )}

          {isAdmin && adminTab === 'products' && <AdminProducts />}
          {isAdmin && adminTab === 'sliders' && <AdminSliders />}
          {isAdmin && adminTab === 'orders' && <AdminOrders />}
          {isAdmin && adminTab === 'analytics' && <AdminAnalytics />}
          {isAdmin && adminTab === 'account' && <AdminAccount />}
        </main>
      </div>

      <nav className="bottom-nav" aria-label="Мобильная навигация">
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
        </div>
      </nav>

      <ProductDetailModal product={activeProduct} onClose={() => setActiveProduct(null)} />

      {!isAdmin && userLocked && (
        <SecurityLockGate
          title="Вход в кабинет покупателя"
          subtitle="Введите PIN-код или подтвердите личность биометрией"
          security={state.userSecurity}
          onUnlock={() => setUserLocked(false)}
        />
      )}

      {isAdmin && adminLocked && (
        <SecurityLockGate
          title="ADMIN заблокирован"
          subtitle="Введите PIN-код, Face ID или отпечаток пальца администратора"
          security={state.adminSecurity}
          onUnlock={() => setAdminLocked(false)}
        />
      )}

      {toast && <div className={`toast ${toast.tone}`}>{toast.message}</div>}
    </div>
  );
}
