import React, { useEffect, useState } from 'react';
import { X, ShoppingBag, Heart, Star } from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { getProductImage } from '../src/shared/assets.js';
import { formatAmd } from '../src/shared/constants.js';

export function ProductDetailModal({ product, onClose }) {
  const { state, addToCart, toggleFavorite, addReview, subscribeProductReviews, productReviewsMap } = useStore();
  const [rating, setRating] = useState(5);
  const [reviewText, setReviewText] = useState('');

  useEffect(() => {
    if (!product?.id) return undefined;
    return subscribeProductReviews(product.id);
  }, [product?.id, subscribeProductReviews]);

  if (!product) return null;
  const isFav = state.favorites.includes(product.id);
  const reviews = productReviewsMap[product.id] || [];

  const submitReview = async (e) => {
    e.preventDefault();
    if (!reviewText.trim()) return;
    const ok = await addReview({
      productId: product.id,
      authorName: state.userProfile.displayName || 'Покупатель',
      rating,
      text: reviewText.trim(),
    });
    if (ok) setReviewText('');
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card stack-md" onClick={(e) => e.stopPropagation()}>
        <div className="row-between">
          <span className="pill">{product.article || 'Стиль Моды'}</span>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Закрыть">
            <X size={18} />
          </button>
        </div>

        <img
          src={getProductImage(product)}
          alt={product.title}
          style={{ width: '100%', height: 240, objectFit: 'cover', borderRadius: 16 }}
        />

        <div>
          <h2 style={{ fontSize: 32 }}>{product.title}</h2>
          <p className="hint-text">{product.subtitle}</p>
        </div>

        <div className="row-between">
          <div className="price-row" style={{ margin: 0 }}>
            <span className="price-now" style={{ fontSize: 24 }}>{formatAmd(product.priceRub)}</span>
            {Number(product.oldPriceRub) > Number(product.priceRub) && (
              <span className="price-old">{formatAmd(product.oldPriceRub)}</span>
            )}
          </div>
          <span className="pill pill-success">В наличии: {product.stockCount ?? 10} шт.</span>
        </div>

        <p style={{ margin: 0, lineHeight: 1.5 }}>{product.description}</p>

        <div className="grid-3">
          <div className="card-muted">
            <div className="hint-text">Габариты (Ш×Г×В)</div>
            <strong>{product.widthCm}×{product.depthCm}×{product.heightCm} см</strong>
          </div>
          <div className="card-muted">
            <div className="hint-text">Каркас</div>
            <strong>{product.frameMaterial || 'Массив'}</strong>
          </div>
          <div className="card-muted">
            <div className="hint-text">Обивка / отделка</div>
            <strong style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
              {product.finishHex && (
                <span
                  style={{
                    width: 12,
                    height: 12,
                    borderRadius: '50%',
                    background: product.finishHex,
                    border: '1px solid var(--border)',
                    display: 'inline-block',
                  }}
                />
              )}
              {product.upholsteryMaterial || product.finishName}
            </strong>
          </div>
        </div>

        <div className="row-gap">
          <button
            type="button"
            className="btn btn-accent"
            style={{ flex: 1 }}
            onClick={() => {
              addToCart(product, 1);
              onClose();
            }}
          >
            <ShoppingBag size={16} /> Добавить в корзину
          </button>
          <button
            type="button"
            className={`btn ${isFav ? 'btn-primary' : 'btn-outline'}`}
            onClick={() => toggleFavorite(product.id)}
          >
            <Heart size={16} fill={isFav ? 'currentColor' : 'none'} />
          </button>
        </div>

        <div className="divider" />

        <div className="stack-sm">
          <h3 style={{ fontSize: 22 }}>Отзывы ({reviews.length})</h3>
          <form className="stack-sm" onSubmit={submitReview}>
            <div className="row-gap">
              {[1, 2, 3, 4, 5].map((star) => (
                <button
                  key={star}
                  type="button"
                  className="icon-btn"
                  onClick={() => setRating(star)}
                  style={{ color: star <= rating ? 'var(--gold)' : 'var(--ink-muted)' }}
                >
                  <Star size={16} fill={star <= rating ? 'currentColor' : 'none'} />
                </button>
              ))}
            </div>
            <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
              <input
                className="input"
                placeholder="Напишите ваш отзыв о товаре..."
                value={reviewText}
                onChange={(e) => setReviewText(e.target.value)}
              />
              <button type="submit" className="btn btn-primary btn-sm">Отправить</button>
            </div>
          </form>
          {reviews.map((rev) => (
            <div key={rev.id} className="card-muted stack-sm">
              <div className="row-between">
                <strong>{rev.authorName}</strong>
                <span style={{ color: 'var(--gold)' }}>{'★'.repeat(rev.rating)}</span>
              </div>
              <p style={{ margin: 0, fontSize: 14 }}>{rev.text}</p>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
