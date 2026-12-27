import React, { useEffect, useMemo, useState } from 'react';
import {
  Heart,
  Search,
  ShoppingBag,
  Sparkles,
  Truck,
  ChevronLeft,
  ChevronRight,
  Store,
} from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { APP_IMAGES, getCategoryImage, getProductImage } from '../src/shared/assets.js';
import { FURNITURE_CATEGORIES, formatAmd } from '../src/shared/constants.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';

export function UserHome({ onOpenProduct, onNavigate }) {
  const {
    state,
    firebaseUser,
    isAdminUser,
    dataLoading,
    catalogRequiresAuth,
    openAuthModal,
    signInGoogle,
    addToCart,
    toggleFavorite,
    updateState,
  } = useStore();
  const t = useT(state.lang);
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('ALL');
  const [slideIdx, setSlideIdx] = useState(0);
  const [paused, setPaused] = useState(false);

  const activeSliders = useMemo(
    () =>
      state.sliders
        .filter((s) => s.published !== false)
        .sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0)),
    [state.sliders]
  );

  useEffect(() => {
    if (slideIdx >= activeSliders.length) setSlideIdx(0);
  }, [activeSliders.length, slideIdx]);

  useEffect(() => {
    if (activeSliders.length <= 1 || paused) return undefined;
    const duration = Math.max(8, activeSliders[slideIdx]?.slideDurationSeconds || 12) * 1000;
    const id = setInterval(() => {
      setSlideIdx((prev) => (prev + 1) % activeSliders.length);
    }, duration);
    return () => clearInterval(id);
  }, [activeSliders, slideIdx, paused]);

  const currentSlide = activeSliders[slideIdx] || activeSliders[0];

  const filteredProducts = useMemo(() => {
    const q = search.trim().toLowerCase();
    return state.products.filter((p) => {
      if (p.published === false) return false;
      if (category !== 'ALL' && p.category !== category) return false;
      if (!q) return true;
      return (
        String(p.title || '').toLowerCase().includes(q) ||
        String(p.subtitle || '').toLowerCase().includes(q) ||
        String(p.article || '').toLowerCase().includes(q) ||
        String(p.frameMaterial || '').toLowerCase().includes(q)
      );
    });
  }, [state.products, category, search]);

  const handleSlideCta = () => {
    if (!currentSlide) return;
    if (currentSlide.ctaAction === 'NEXT_SLIDE') {
      setSlideIdx((prev) => (prev + 1) % Math.max(1, activeSliders.length));
    } else if (currentSlide.ctaAction === 'PRODUCT' && currentSlide.ctaProductId) {
      const target = state.products.find((p) => p.id === currentSlide.ctaProductId);
      if (target) onOpenProduct(target);
      else onNavigate('menu');
    } else if (currentSlide.ctaAction === 'EXTERNAL_URL' && currentSlide.ctaExternalUrl) {
      window.open(currentSlide.ctaExternalUrl, '_blank', 'noopener,noreferrer');
    } else if (currentSlide.ctaAction === 'CATEGORY' && currentSlide.ctaCategory) {
      setCategory(currentSlide.ctaCategory);
    } else if (currentSlide.ctaAction === 'PROMO_CART') {
      onNavigate('cart');
    } else if (currentSlide.ctaAction === 'CATALOG_DISCOUNTS' || currentSlide.ctaAction === 'CATALOG_ALL') {
      onNavigate('menu');
    }
  };

  if (!firebaseUser && catalogRequiresAuth) {
    return (
      <div className="page">
        <section className="hero-slider" style={{ minHeight: 380 }}>
          <img className="hero-bg" src={APP_IMAGES.hero} alt={t('brand')} />
          <div className="hero-scrim" />
          <div className="hero-content">
            <span className="hero-badge">{t('brandSub')}</span>
            <h1 className="hero-title">{t('requireSignInTitle')}</h1>
            <p className="hero-desc">{t('requireSignInBody')}</p>
            <div className="row-gap">
              <button type="button" className="btn btn-accent" onClick={() => signInGoogle()}>
                {t('signInGoogle')}
                <ChevronRight size={16} />
              </button>
              <button
                type="button"
                className="btn btn-outline"
                style={{ color: '#fff', borderColor: 'rgba(255,255,255,0.45)' }}
                onClick={openAuthModal}
              >
                {t('signIn')}
              </button>
            </div>
          </div>
        </section>

        <div className="feature-strip feature-strip-single">
          <div className="card-muted row-gap" style={{ flexWrap: 'nowrap', alignItems: 'flex-start' }}>
            <Truck size={20} style={{ color: 'var(--accent)', flexShrink: 0, marginTop: 2 }} />
            <div>
              <strong>Доставка и самовывоз</strong>
              <p className="hint-text">
                По Еревану и регионам Армении. Доставка за пределами города Еревана — 400 драм/км, по регионам Армении — 600 драм/км.
              </p>
            </div>
          </div>
        </div>

        <section className="stack-md">
          <div>
            <div className="page-kicker">Коллекции дома</div>
            <h2 className="page-title">Категории мебели</h2>
          </div>
          <div className="grid-cats">
            {FURNITURE_CATEGORIES.slice(0, 8).map((cat) => (
              <button
                key={cat.id}
                type="button"
                className="cat-card"
                onClick={openAuthModal}
              >
                <img src={getCategoryImage(cat.id)} alt={localizedLabel(cat.label, state.lang)} />
                <div className="cat-card-content">
                  <div style={{ fontWeight: 700, fontSize: 15 }}>
                    {localizedLabel(cat.label, state.lang)}
                  </div>
                  <div style={{ fontSize: 12, opacity: 0.85 }}>{t('signIn')}</div>
                </div>
              </button>
            ))}
          </div>
        </section>
      </div>
    );
  }

  return (
    <div className="page">
      {currentSlide && (
        <section
          className="hero-slider"
          onMouseEnter={() => setPaused(true)}
          onMouseLeave={() => setPaused(false)}
        >
          <img
            className="hero-bg"
            src={currentSlide.backgroundImageData || APP_IMAGES[currentSlide.imageKey] || APP_IMAGES.hero}
            alt={currentSlide.headingText}
          />
          <div className="hero-scrim" />
          <div className="hero-content">
            {currentSlide.discountBadge && (
              <span className="hero-badge">
                <Sparkles size={13} style={{ verticalAlign: 'middle', marginRight: 5 }} />
                {currentSlide.discountBadge}
              </span>
            )}
            <h1 className="hero-title">{currentSlide.headingText}</h1>
            <p className="hero-desc">{currentSlide.descriptionText}</p>
            <div className="row-gap">
              <button type="button" className="btn btn-accent" onClick={handleSlideCta}>
                {currentSlide.ctaLabel || 'Смотреть'}
                <ChevronRight size={16} />
              </button>
              <button
                type="button"
                className="btn btn-outline"
                style={{ color: '#fff', borderColor: 'rgba(255,255,255,0.45)' }}
                onClick={() => onNavigate('menu')}
              >
                {t('navMenu')}
              </button>
            </div>
          </div>

          {activeSliders.length > 1 && (
            <>
              <button
                type="button"
                className="hero-arrow left"
                aria-label="Предыдущий слайд"
                onClick={() =>
                  setSlideIdx((prev) => (prev - 1 + activeSliders.length) % activeSliders.length)
                }
              >
                <ChevronLeft size={20} />
              </button>
              <button
                type="button"
                className="hero-arrow right"
                aria-label="Следующий слайд"
                onClick={() => setSlideIdx((prev) => (prev + 1) % activeSliders.length)}
              >
                <ChevronRight size={20} />
              </button>
              <div className="hero-dots">
                {activeSliders.map((s, idx) => (
                  <button
                    key={s.id}
                    type="button"
                    aria-label={`Слайд ${idx + 1}`}
                    className={`hero-dot ${idx === slideIdx ? 'active' : ''}`}
                    onClick={() => setSlideIdx(idx)}
                  />
                ))}
              </div>
            </>
          )}
        </section>
      )}

      <div className="card" style={{ padding: 14 }}>
        <div className="row-between">
          <div style={{ position: 'relative', flex: '1 1 280px' }}>
            <Search
              size={17}
              style={{
                position: 'absolute',
                left: 12,
                top: '50%',
                transform: 'translateY(-50%)',
                color: 'var(--ink-muted)',
              }}
            />
            <input
              type="search"
              className="input"
              style={{ paddingLeft: 38 }}
              placeholder={t('searchPlaceholder')}
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
          {Number(state.storeSettings.freeDeliveryThresholdRub) > 0 && (
            <span className="pill pill-success">
              <Truck size={14} /> Бесплатная доставка от {formatAmd(state.storeSettings.freeDeliveryThresholdRub)}
            </span>
          )}
        </div>
        <div className="chips" style={{ marginTop: 12 }}>
          <button
            type="button"
            className={`chip ${category === 'ALL' ? 'active' : ''}`}
            onClick={() => setCategory('ALL')}
          >
            Все ({state.products.filter((p) => p.published !== false).length})
          </button>
          {FURNITURE_CATEGORIES.slice(0, 7).map((cat) => (
            <button
              key={cat.id}
              type="button"
              className={`chip ${category === cat.id ? 'active' : ''}`}
              onClick={() => setCategory(cat.id)}
            >
              {localizedLabel(cat.label, state.lang)}
            </button>
          ))}
        </div>
      </div>

      <section className="stack-md">
        <div className="row-between">
          <div>
            <div className="page-kicker">Витрина и рекомендации</div>
            <h2 className="page-title">Каталог мебели</h2>
          </div>
          <span className="pill">{filteredProducts.length} позиций</span>
        </div>

        {dataLoading ? (
          <div className="card" style={{ textAlign: 'center', padding: 36 }}>
            <p className="hint-text">Загружаем актуальный каталог из Firebase...</p>
          </div>
        ) : filteredProducts.length === 0 ? (
          <div className="card stack-sm" style={{ textAlign: 'center', padding: 36 }}>
            <p className="hint-text">
              {state.products.length === 0
                ? 'Каталог обновляется — опубликованные товары появятся здесь сразу после добавления.'
                : 'По вашему запросу товары не найдены. Попробуйте изменить фильтр.'}
            </p>
            {isAdminUser && state.products.length === 0 && (
              <div>
                <button
                  type="button"
                  className="btn btn-accent btn-sm"
                  onClick={() => updateState({ mode: 'admin' })}
                >
                  <Store size={15} /> Открыть админ-панель и добавить товар
                </button>
              </div>
            )}
          </div>
        ) : (
          <div className="grid-products">
            {filteredProducts.map((product) => {
              const isFav = state.favorites.includes(product.id);
              return (
                <article key={product.id} className="product-card">
                  <div className="product-media" onClick={() => onOpenProduct(product)}>
                    <img src={getProductImage(product)} alt={product.title} />
                    {product.badge && <span className="product-badge">{product.badge}</span>}
                    <button
                      type="button"
                      className={`fav-btn ${isFav ? 'active' : ''}`}
                      aria-label="В избранное"
                      onClick={(e) => {
                        e.stopPropagation();
                        toggleFavorite(product.id);
                      }}
                    >
                      <Heart size={16} fill={isFav ? 'currentColor' : 'none'} />
                    </button>
                  </div>
                  <div className="product-body">
                    <div className="product-title" onClick={() => onOpenProduct(product)}>
                      {product.title}
                    </div>
                    <div className="product-sub">{product.subtitle}</div>
                    <div className="row-gap">
                      {product.pickupToday && <span className="pill pill-success">{t('pickupToday')}</span>}
                      <span className="pill">{product.article || 'SM'}</span>
                    </div>
                    <div className="price-row">
                      <span className="price-now">{formatAmd(product.priceRub)}</span>
                      {Number(product.oldPriceRub) > Number(product.priceRub) && (
                        <span className="price-old">{formatAmd(product.oldPriceRub)}</span>
                      )}
                    </div>
                    <button
                      type="button"
                      className="btn btn-primary btn-sm btn-block"
                      onClick={() => addToCart(product, 1)}
                    >
                      <ShoppingBag size={15} /> {t('addToCart')}
                    </button>
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}
