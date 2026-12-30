import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  X,
  ShoppingBag,
  Heart,
  Star,
  Copy,
  Check,
  Truck,
  PackageCheck,
  MessageCircle,
  Minus,
  Plus,
  ShieldCheck,
  Sparkles,
} from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { getProductImage } from '../src/shared/assets.js';
import { FURNITURE_CATEGORIES, formatAmd } from '../src/shared/constants.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';

export function ProductDetailModal({ product, onClose, onAskQuestion }) {
  const {
    state,
    addToCart,
    toggleFavorite,
    addReview,
    subscribeProductReviews,
    productReviewsMap,
    showToast,
  } = useStore();
  const t = useT(state.lang);
  const [rating, setRating] = useState(5);
  const [reviewText, setReviewText] = useState('');
  const [selectedVariantIdx, setSelectedVariantIdx] = useState(0);
  const [activePhotoUrl, setActivePhotoUrl] = useState('');
  const [quantity, setQuantity] = useState(1);
  const [copiedSku, setCopiedSku] = useState(false);

  const colorVariants = useMemo(() => {
    if (!product) return [];
    const list = Array.isArray(product.colorVariants)
      ? product.colorVariants.filter((v) => v && String(v.name || '').trim())
      : [];
    if (list.length > 0) return list;
    if (product.finishName || product.finishHex) {
      return [
        {
          id: 'default',
          name: product.finishName || t('pdDefaultFinish'),
          colorHex: product.finishHex || '#EAE4D8',
          colorHexInt: product.finishHexInt,
          coverImageData: '',
        },
      ];
    }
    return [];
  }, [product]);

  const gallery = useMemo(() => {
    if (!product) return [];
    const items = [];
    const baseImg = getProductImage(product);
    if (baseImg) {
      items.push({ id: 'main', url: baseImg, label: t('pdMainPhoto'), variantIdx: -1 });
    }
    colorVariants.forEach((v, idx) => {
      if (v.coverImageData && v.coverImageData !== baseImg) {
        items.push({ id: v.id || `var_${idx}`, url: v.coverImageData, label: v.name, variantIdx: idx });
      }
    });
    return items;
  }, [product, colorVariants]);

  useEffect(() => {
    if (!product?.id) return undefined;
    setSelectedVariantIdx(0);
    setQuantity(1);
    setCopiedSku(false);
    const firstVarImg = colorVariants[0]?.coverImageData;
    setActivePhotoUrl(firstVarImg || getProductImage(product));
    return subscribeProductReviews(product.id);
  }, [product?.id, subscribeProductReviews]);

  useEffect(() => {
    if (!product) return undefined;
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    const onKey = (e) => {
      if (e.key === 'Escape') onClose?.();
    };
    window.addEventListener('keydown', onKey);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener('keydown', onKey);
    };
  }, [product, onClose]);

  if (!product) return null;

  const isFav = state.favorites.includes(product.id);
  const reviews = productReviewsMap[product.id] || [];
  const activeVariant = colorVariants[selectedVariantIdx] || colorVariants[0] || null;
  const displayedPhoto = activePhotoUrl || activeVariant?.coverImageData || getProductImage(product);
  const categoryObj = FURNITURE_CATEGORIES.find((c) => c.id === product.category);
  const categoryLabel = categoryObj ? localizedLabel(categoryObj.label, state.lang) : product.category;
  const discountPct =
    Number(product.oldPriceRub) > Number(product.priceRub) && Number(product.oldPriceRub) > 0
      ? Math.round((1 - Number(product.priceRub) / Number(product.oldPriceRub)) * 100)
      : 0;
  const savingsAmd =
    Number(product.oldPriceRub) > Number(product.priceRub)
      ? Math.max(0, Number(product.oldPriceRub) - Number(product.priceRub))
      : 0;
  const activeGalleryIdx = Math.max(0, gallery.findIndex((g) => g.url === displayedPhoto));

  const handleSelectVariant = (idx) => {
    setSelectedVariantIdx(idx);
    const variant = colorVariants[idx];
    if (variant?.coverImageData) {
      setActivePhotoUrl(variant.coverImageData);
    } else {
      setActivePhotoUrl(getProductImage(product));
    }
  };

  const handleCopySku = async () => {
    if (!product.article) return;
    try {
      await navigator.clipboard.writeText(product.article);
      setCopiedSku(true);
      showToast(`${product.article} — ${t('pdSkuCopied')}`, 'success');
      setTimeout(() => setCopiedSku(false), 1800);
    } catch {
      showToast(`${t('pdSkuLabel')}: ${product.article}`, 'info');
    }
  };

  const submitReview = async (e) => {
    e.preventDefault();
    if (!reviewText.trim()) return;
    const ok = await addReview({
      productId: product.id,
      authorName: state.userProfile.displayName || t('roleCustomer'),
      rating,
      text: reviewText.trim(),
    });
    if (ok) setReviewText('');
  };

  const specs = [
    { label: t('pdSkuLabel'), value: product.article || '—' },
    { label: t('pdCategoryLabel'), value: categoryLabel || '—' },
    { label: t('pdSubcategoryLabel'), value: product.subCategory || '—' },
    {
      label: t('pdDimensionsLabel'),
      value: `${product.widthCm || 0} × ${product.depthCm || 0} × ${product.heightCm || 0} ${t('pdCmUnit')}`,
    },
    { label: t('pdFrameLabel'), value: product.frameMaterial || '—' },
    { label: t('pdUpholsteryLabel'), value: product.upholsteryMaterial || '—' },
    {
      label: t('pdColorLabel'),
      value: activeVariant?.name || product.finishName || '—',
      hex: activeVariant?.colorHex || product.finishHex,
    },
    { label: t('pdDeliveryLabel'), value: product.deliveryDays || t('pdDefaultDelivery') },
    {
      label: t('pdStockLabel'),
      value: Number(product.stockCount ?? 0) > 0 ? `${product.stockCount} ${t('itemsUnit')}` : t('pdOnOrder'),
    },
    { label: t('pdPickupLabel'), value: product.pickupToday ? t('pdPickupToday') : t('pdPickupAsk') },
  ];

  return (
    <div className="pfs-overlay" role="dialog" aria-modal="true" aria-label={product.title}>
      <header className="pfs-topbar">
        <div className="pfs-topbar-inner">
          <button type="button" className="pfs-back-btn" onClick={onClose}>
            <ArrowLeft size={17} />
            <span>{t('back')}</span>
          </button>
          <div className="pfs-topbar-title">{product.title}</div>
          <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
            <button
              type="button"
              className={`icon-btn ${isFav ? 'pfs-fav-active' : ''}`}
              onClick={() => toggleFavorite(product.id)}
              aria-label={t('homeAddToFav')}
              title={t('homeAddToFav')}
            >
              <Heart size={18} fill={isFav ? 'currentColor' : 'none'} />
            </button>
            <button
              type="button"
              className="icon-btn"
              onClick={onClose}
              aria-label={t('close')}
              title={t('close')}
            >
              <X size={18} />
            </button>
          </div>
        </div>
      </header>

      <div className="pfs-scroll">
        <div className="pfs-container">
          <div className="pfs-grid">
            {/* Left Gallery Column */}
            <div className="pfs-gallery">
              <div className="pfs-hero-frame pfs-hero-elevated">
                <img src={displayedPhoto} alt={product.title} className="pfs-hero-img" />
                <div className="pfs-hero-scrim" />
                {product.badge && <span className="pfs-badge">{product.badge}</span>}
                {discountPct > 0 && <span className="pfs-discount-badge">−{discountPct}%</span>}
                {gallery.length > 1 && (
                  <span className="pfs-gallery-counter">
                    {activeGalleryIdx + 1} / {gallery.length}
                  </span>
                )}
              </div>

              {gallery.length > 1 && (
                <div className="pfs-thumbs">
                  {gallery.map((img) => {
                    const active = displayedPhoto === img.url;
                    return (
                      <button
                        key={img.id}
                        type="button"
                        className={`pfs-thumb ${active ? 'active' : ''}`}
                        onClick={() => {
                          setActivePhotoUrl(img.url);
                          if (img.variantIdx >= 0) setSelectedVariantIdx(img.variantIdx);
                        }}
                        title={img.label}
                      >
                        <img src={img.url} alt={img.label} />
                      </button>
                    );
                  })}
                </div>
              )}
            </div>

            {/* Right Info Column */}
            <div className="pfs-info">
              <div className="row-gap">
                {categoryLabel && <span className="pill">{categoryLabel}</span>}
                {product.article && (
                  <button
                    type="button"
                    className="pill pfs-sku-btn"
                    onClick={handleCopySku}
                    title={t('pdCopySku')}
                  >
                    <span>{t('pdSkuLabel')}: {product.article}</span>
                    {copiedSku ? <Check size={13} /> : <Copy size={13} />}
                  </button>
                )}
              </div>

              <div>
                <h1 className="pfs-title">{product.title}</h1>
                {product.subtitle && <p className="pfs-subtitle">{product.subtitle}</p>}
              </div>

              <div className="pfs-price-block pfs-price-elevated">
                <div className="row-between" style={{ alignItems: 'flex-start', flexWrap: 'wrap', gap: 10 }}>
                  <div className="row-gap" style={{ alignItems: 'baseline', gap: 10 }}>
                    <span className="pfs-price-now">{formatAmd(product.priceRub)}</span>
                    {Number(product.oldPriceRub) > Number(product.priceRub) && (
                      <span className="pfs-price-old">{formatAmd(product.oldPriceRub)}</span>
                    )}
                  </div>
                  {savingsAmd > 0 && (
                    <span className="pfs-savings-chip">
                      <Sparkles size={13} />
                      −{formatAmd(savingsAmd)}
                    </span>
                  )}
                </div>
                <div className="row-gap" style={{ flexWrap: 'wrap' }}>
                  <span className={`pill ${Number(product.stockCount ?? 0) > 0 ? 'pill-success' : 'pill-warning'}`}>
                    <PackageCheck size={13} />
                    {Number(product.stockCount ?? 0) > 0
                      ? `${t('inStock')}: ${product.stockCount} ${t('itemsUnit')}`
                      : t('pdOnOrder')}
                  </span>
                  <span className="pill">
                    <Truck size={13} />
                    {product.deliveryDays || t('pdDefaultDelivery')}
                  </span>
                </div>
              </div>

              {/* Color Variants Selector */}
              {colorVariants.length > 0 && (
                <div className="pfs-section pfs-variants-card">
                  <div className="row-between">
                    <strong style={{ fontSize: 14 }}>{t('pdColorTitle')}</strong>
                    <span className="hint-text" style={{ fontSize: 13, fontWeight: 600 }}>
                      {activeVariant?.name}
                    </span>
                  </div>
                  <div className="pfs-swatches">
                    {colorVariants.map((variant, idx) => {
                      const active = idx === selectedVariantIdx;
                      return (
                        <button
                          key={variant.id || `${variant.name}_${idx}`}
                          type="button"
                          className={`pfs-swatch-pill ${active ? 'active' : ''}`}
                          onClick={() => handleSelectVariant(idx)}
                        >
                          <span
                            className="pfs-swatch-circle"
                            style={{ background: variant.colorHex || '#EAE4D8' }}
                          >
                            {active && <Check size={11} className="pfs-swatch-check" />}
                          </span>
                          <span>{variant.name}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              {/* Quantity & Actions */}
              <div className="pfs-actions">
                <div className="pfs-qty-box" aria-label={t('pdQuantity')}>
                  <button
                    type="button"
                    className="pfs-qty-btn"
                    aria-label={t('pdDecrease')}
                    onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                  >
                    <Minus size={15} />
                  </button>
                  <span className="pfs-qty-val">{quantity}</span>
                  <button
                    type="button"
                    className="pfs-qty-btn"
                    aria-label={t('pdIncrease')}
                    onClick={() => setQuantity((q) => Math.min(50, q + 1))}
                  >
                    <Plus size={15} />
                  </button>
                </div>

                <button
                  type="button"
                  className="btn btn-accent pfs-cart-btn"
                  onClick={async () => {
                    const ok = await addToCart(
                      product,
                      quantity,
                      activeVariant?.name || product.finishName,
                      activeVariant?.colorHexInt ?? activeVariant?.colorHex ?? product.finishHex
                    );
                    if (ok) onClose?.();
                  }}
                >
                  <ShoppingBag size={17} />
                  <span>{t('pdAddToCartBtn')} · {formatAmd(Number(product.priceRub || 0) * quantity)}</span>
                </button>
              </div>

              {onAskQuestion && (
                <button
                  type="button"
                  className="btn btn-outline btn-block"
                  onClick={() => {
                    onAskQuestion({
                      subject: `${t('pdAskAdmin')}: ${product.title}`,
                      contextType: 'PRODUCT',
                      contextId: product.id,
                      contextTitle: `${product.title}${product.article ? ` (${product.article})` : ''}`,
                    });
                    onClose?.();
                  }}
                >
                  <MessageCircle size={16} /> {t('pdAskAdmin')}
                </button>
              )}

              {/* Description */}
              {product.description && (
                <div className="pfs-section">
                  <h2 className="pfs-sec-title">{t('pdDescription')}</h2>
                  <p className="pfs-desc">{product.description}</p>
                </div>
              )}

              {/* Specs Table */}
              <div className="pfs-section">
                <h2 className="pfs-sec-title">{t('pdSpecs')}</h2>
                <div className="pfs-specs-table">
                  {specs.map((row) => (
                    <div key={row.label} className="pfs-spec-row">
                      <span className="pfs-spec-label">{row.label}</span>
                      <span className="pfs-spec-value">
                        {row.hex && (
                          <span
                            className="pfs-spec-dot"
                            style={{ background: row.hex }}
                          />
                        )}
                        {row.value}
                      </span>
                    </div>
                  ))}
                </div>
              </div>

              {/* Delivery & Guarantee Highlights */}
              <div className="pfs-trust-grid">
                <div className="card-muted row-gap" style={{ flexWrap: 'nowrap', alignItems: 'flex-start' }}>
                  <Truck size={18} style={{ color: 'var(--accent)', flexShrink: 0, marginTop: 2 }} />
                  <div>
                    <strong style={{ fontSize: 13 }}>{t('authDeliveryTitle')}</strong>
                    <p className="hint-text">{t('authDeliveryText')}</p>
                  </div>
                </div>
                <div className="card-muted row-gap" style={{ flexWrap: 'nowrap', alignItems: 'flex-start' }}>
                  <ShieldCheck size={18} style={{ color: 'var(--sage)', flexShrink: 0, marginTop: 2 }} />
                  <div>
                    <strong style={{ fontSize: 13 }}>Гарантия качества</strong>
                    <p className="hint-text">Электронный чек при онлайн-оплате и при получении</p>
                  </div>
                </div>
              </div>
            </div>
          </div>

          {/* Reviews Section */}
          <section className="pfs-reviews-section card stack-md">
            <h2 style={{ fontSize: 26 }}>{t('pdReviewsTitle')} ({reviews.length})</h2>
            <form className="stack-sm" onSubmit={submitReview}>
              <div className="row-gap">
                {[1, 2, 3, 4, 5].map((star) => (
                  <button
                    key={star}
                    type="button"
                    className="icon-btn"
                    onClick={() => setRating(star)}
                    style={{ color: star <= rating ? 'var(--gold)' : 'var(--ink-muted)' }}
                    aria-label={`${t('pdRatingLabel')} ${star}`}
                  >
                    <Star size={16} fill={star <= rating ? 'currentColor' : 'none'} />
                  </button>
                ))}
              </div>
              <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                <input
                  className="input"
                  placeholder={t('pdReviewPlaceholder')}
                  value={reviewText}
                  onChange={(e) => setReviewText(e.target.value)}
                />
                <button type="submit" className="btn btn-primary btn-sm">{t('send')}</button>
              </div>
            </form>
            {reviews.length === 0 ? (
              <p className="hint-text">{t('pdNoReviews')}</p>
            ) : (
              <div className="grid-2">
                {reviews.map((rev) => (
                  <div key={rev.id} className="card-muted stack-sm">
                    <div className="row-between">
                      <strong>{rev.authorName}</strong>
                      <span style={{ color: 'var(--gold)' }}>{'★'.repeat(rev.rating)}</span>
                    </div>
                    <p style={{ margin: 0, fontSize: 14, lineHeight: 1.45 }}>{rev.text}</p>
                  </div>
                ))}
              </div>
            )}
          </section>
        </div>
      </div>
    </div>
  );
}
