import React, { useMemo, useState } from 'react';
import { Filter, ShoppingBag, Heart, RotateCcw } from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { FURNITURE_CATEGORIES, formatAmd } from '../src/shared/constants.js';
import { getCategoryImage, getProductImage } from '../src/shared/assets.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';

export function UserMenu({ onOpenProduct }) {
  const { state, firebaseUser, catalogRequiresAuth, dataLoading, openAuthModal, addToCart, toggleFavorite } = useStore();
  const t = useT(state.lang);
  const [selectedCat, setSelectedCat] = useState('ALL');
  const [selectedSub, setSelectedSub] = useState('');
  const [onlyPickup, setOnlyPickup] = useState(false);
  const [onlyDiscount, setOnlyDiscount] = useState(false);
  const [sortBy, setSortBy] = useState('popular');
  const [maxPrice, setMaxPrice] = useState(1000000);

  const activeCategoryObj = FURNITURE_CATEGORIES.find((c) => c.id === selectedCat);

  const products = useMemo(() => {
    const list = state.products.filter((p) => {
      if (p.published === false) return false;
      if (selectedCat !== 'ALL' && p.category !== selectedCat) return false;
      if (selectedSub && p.subCategory !== selectedSub) return false;
      if (onlyPickup && !p.pickupToday) return false;
      if (onlyDiscount && !(Number(p.oldPriceRub) > Number(p.priceRub))) return false;
      if (Number(p.priceRub) > maxPrice) return false;
      return true;
    });
    if (sortBy === 'price_asc') return [...list].sort((a, b) => a.priceRub - b.priceRub);
    if (sortBy === 'price_desc') return [...list].sort((a, b) => b.priceRub - a.priceRub);
    return list;
  }, [state.products, selectedCat, selectedSub, onlyPickup, onlyDiscount, maxPrice, sortBy]);

  const resetFilters = () => {
    setSelectedCat('ALL');
    setSelectedSub('');
    setOnlyPickup(false);
    setOnlyDiscount(false);
    setSortBy('popular');
    setMaxPrice(1000000);
  };

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">Навигация и фильтры</div>
          <h1 className="page-title">Меню категорий</h1>
        </div>
        <button type="button" className="btn btn-outline btn-sm" onClick={resetFilters}>
          <RotateCcw size={15} /> Сбросить фильтры
        </button>
      </div>

      <div className="grid-cats">
        {FURNITURE_CATEGORIES.map((cat) => (
          <button
            key={cat.id}
            type="button"
            className="cat-card"
            style={{
              outline: selectedCat === cat.id ? '2px solid var(--accent)' : 'none',
            }}
            onClick={() => {
              setSelectedCat(cat.id);
              setSelectedSub('');
            }}
          >
            <img src={getCategoryImage(cat.id)} alt={localizedLabel(cat.label, state.lang)} />
            <div className="cat-card-content">
              <div style={{ fontWeight: 700, fontSize: 15 }}>
                {localizedLabel(cat.label, state.lang)}
              </div>
              <div style={{ fontSize: 12, opacity: 0.85 }}>
                {state.products.filter((p) => p.category === cat.id && p.published !== false).length} товаров
              </div>
            </div>
          </button>
        ))}
      </div>

      <div className="card stack-md">
        <div className="row-between">
          <div className="row-gap">
            <Filter size={17} style={{ color: 'var(--accent)' }} />
            <strong>Фильтры подбора</strong>
          </div>
          <span className="pill">{products.length} найдено</span>
        </div>

        {activeCategoryObj && activeCategoryObj.subCategories.length > 0 && (
          <div className="chips">
            <button
              type="button"
              className={`chip ${selectedSub === '' ? 'active' : ''}`}
              onClick={() => setSelectedSub('')}
            >
              Все подкатегории
            </button>
            {activeCategoryObj.subCategories.map((sub) => (
              <button
                key={sub}
                type="button"
                className={`chip ${selectedSub === sub ? 'active' : ''}`}
                onClick={() => setSelectedSub(sub)}
              >
                {sub}
              </button>
            ))}
          </div>
        )}

        <div className="grid-3">
          <div className="field">
            <label>Сортировка</label>
            <select className="select" value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
              <option value="popular">Популярные</option>
              <option value="price_asc">Сначала дешевле</option>
              <option value="price_desc">Сначала дороже</option>
            </select>
          </div>
          <div className="field">
            <label>Макс. цена: {formatAmd(maxPrice)}</label>
            <input
              type="range"
              min={50000}
              max={1000000}
              step={10000}
              value={maxPrice}
              onChange={(e) => setMaxPrice(Number(e.target.value))}
            />
          </div>
          <div className="row-gap" style={{ alignItems: 'flex-end' }}>
            <button
              type="button"
              className={`chip ${onlyPickup ? 'active' : ''}`}
              onClick={() => setOnlyPickup((v) => !v)}
            >
              Самовывоз сегодня
            </button>
            <button
              type="button"
              className={`chip ${onlyDiscount ? 'active' : ''}`}
              onClick={() => setOnlyDiscount((v) => !v)}
            >
              Только акции
            </button>
          </div>
        </div>
      </div>

      {!firebaseUser && catalogRequiresAuth ? (
        <div className="card stack-sm" style={{ textAlign: 'center', padding: 36 }}>
          <strong>{t('requireSignInTitle')}</strong>
          <p className="hint-text">{t('requireSignInBody')}</p>
          <div>
            <button type="button" className="btn btn-accent" onClick={openAuthModal}>
              {t('openAuthBtn')}
            </button>
          </div>
        </div>
      ) : dataLoading ? (
        <div className="card" style={{ textAlign: 'center', padding: 36 }}>
          <p className="hint-text">Загрузка каталога из Firebase...</p>
        </div>
      ) : products.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 36 }}>
          <p className="hint-text">В выбранной категории пока нет товаров.</p>
        </div>
      ) : null}

      <div className="grid-products">
        {products.map((product) => {
          const isFav = state.favorites.includes(product.id);
          return (
            <article key={product.id} className="product-card">
              <div className="product-media" onClick={() => onOpenProduct(product)}>
                <img src={getProductImage(product)} alt={product.title} />
                {product.badge && <span className="product-badge">{product.badge}</span>}
                <button
                  type="button"
                  className={`fav-btn ${isFav ? 'active' : ''}`}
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
                <div className="product-sub">{product.subCategory || product.subtitle}</div>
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
    </div>
  );
}
