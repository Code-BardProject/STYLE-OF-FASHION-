import React, { useMemo, useState } from 'react';
import { ArrowLeft, ShoppingBag, Heart } from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { FURNITURE_CATEGORIES, formatAmd } from '../src/shared/constants.js';
import { getCategoryImage, getProductImage } from '../src/shared/assets.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';

export function UserMenu({ onOpenProduct }) {
  const { state, dataLoading, addToCart, toggleFavorite } = useStore();
  const t = useT(state.lang);
  const [selectedCat, setSelectedCat] = useState('ALL');
  const [selectedSub, setSelectedSub] = useState('');

  const activeCategoryObj = FURNITURE_CATEGORIES.find((c) => c.id === selectedCat);

  const products = useMemo(() => {
    if (selectedCat === 'ALL') return [];
    return state.products.filter((p) => {
      if (p.published === false) return false;
      if (p.category !== selectedCat) return false;
      if (selectedSub && p.subCategory !== selectedSub) return false;
      return true;
    });
  }, [state.products, selectedCat, selectedSub]);

  const totalPublished = state.products.filter((p) => p.published !== false).length;

  const enterCategory = (catId) => {
    setSelectedCat(catId);
    setSelectedSub('');
    window.scrollTo({ top: 0, behavior: 'instant' });
  };

  const backToCategories = () => {
    setSelectedCat('ALL');
    setSelectedSub('');
    window.scrollTo({ top: 0, behavior: 'instant' });
  };

  if (selectedCat === 'ALL') {
    return (
      <div className="page">
        <div className="page-header">
          <div>
            <div className="page-kicker">{t('menuKicker')}</div>
            <h1 className="page-title">{t('menuTitle')}</h1>
          </div>
          {totalPublished > 0 && (
            <span className="pill">{totalPublished} {t('productsCount')}</span>
          )}
        </div>

        <div className="grid-cats">
          {FURNITURE_CATEGORIES.map((cat) => {
            const count = state.products.filter(
              (p) => p.category === cat.id && p.published !== false
            ).length;
            return (
              <button
                key={cat.id}
                type="button"
                className="cat-card"
                onClick={() => enterCategory(cat.id)}
              >
                <img src={getCategoryImage(cat.id)} alt={localizedLabel(cat.label, state.lang)} />
                <div className="cat-card-content">
                  <div style={{ fontWeight: 700, fontSize: 15 }}>
                    {localizedLabel(cat.label, state.lang)}
                  </div>
                  {count > 0 && (
                    <div style={{ fontSize: 12, opacity: 0.85 }}>{count} {t('productsCount')}</div>
                  )}
                </div>
              </button>
            );
          })}
        </div>
      </div>
    );
  }

  return (
    <div className="page">
      <div className="row-between">
        <button type="button" className="cat-back-btn" onClick={backToCategories}>
          <ArrowLeft size={16} /> {t('menuAllCategories')}
        </button>
        {products.length > 0 && <span className="pill">{products.length} {t('positionsCount')}</span>}
      </div>

      {activeCategoryObj && (
        <div className="cat-detail-hero">
          <img
            src={getCategoryImage(activeCategoryObj.id)}
            alt={localizedLabel(activeCategoryObj.label, state.lang)}
          />
          <div className="cat-detail-scrim" />
          <div className="cat-detail-content">
            <div>
              <div style={{ fontSize: 12, opacity: 0.82, textTransform: 'uppercase', letterSpacing: '0.1em' }}>
                {t('menuCategoryLabel')}
              </div>
              <h1 style={{ fontSize: 32, margin: '4px 0 0', color: '#fff' }}>
                {localizedLabel(activeCategoryObj.label, state.lang)}
              </h1>
            </div>
          </div>
        </div>
      )}

      {activeCategoryObj && activeCategoryObj.subCategories.length > 0 && (
        <div className="chips">
          <button
            type="button"
            className={`chip ${selectedSub === '' ? 'active' : ''}`}
            onClick={() => setSelectedSub('')}
          >
            {t('menuAllSubcategories')}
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

      {dataLoading ? (
        <div className="card" style={{ textAlign: 'center', padding: 36 }}>
          <p className="hint-text">{t('menuLoading')}</p>
        </div>
      ) : products.length === 0 ? (
        <div className="card stack-sm" style={{ textAlign: 'center', padding: 36 }}>
          <p className="hint-text">{t('menuEmptyCategory')}</p>
          <div>
            <button type="button" className="btn btn-outline btn-sm" onClick={backToCategories}>
              <ArrowLeft size={14} /> {t('menuChooseOther')}
            </button>
          </div>
        </div>
      ) : (
        <div className="grid-products">
          {products.map((product) => {
            const isFav = state.favorites.includes(product.id);
            const variants = Array.isArray(product.colorVariants) ? product.colorVariants : [];
            return (
              <article key={product.id} className="product-card">
                <div className="product-media" onClick={() => onOpenProduct(product)}>
                  <img src={getProductImage(product)} alt={product.title} />
                  {product.badge && <span className="product-badge">{product.badge}</span>}
                  <button
                    type="button"
                    className={`fav-btn ${isFav ? 'active' : ''}`}
                    aria-label={t('homeAddToFav')}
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
                  {variants.length > 0 && (
                    <div className="card-swatches" aria-label={t('homeAvailableColors')}>
                      {variants.slice(0, 5).map((v) => (
                        <span
                          key={v.id || v.name}
                          className="card-swatch-dot"
                          title={v.name}
                          style={{ background: v.colorHex || '#EAE4D8' }}
                        />
                      ))}
                      {variants.length > 5 && (
                        <span className="hint-text" style={{ fontSize: 11 }}>+{variants.length - 5}</span>
                      )}
                    </div>
                  )}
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
    </div>
  );
}
