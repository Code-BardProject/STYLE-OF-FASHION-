import React, { useEffect, useMemo, useState } from 'react';
import {
  Minus,
  Plus,
  Trash2,
  CreditCard,
  Truck,
  Store,
  Tag,
  CheckCircle2,
  AlertTriangle,
} from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { DELIVERY_SLOTS, PAYMENT_METHODS, formatAddress, formatAmd } from '../src/shared/constants.js';
import { getProductImage } from '../src/shared/assets.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';
import { initOnlinePayment } from '../src/shared/paymentApi.js';

export function UserCart({ onNavigate }) {
  const {
    state,
    firebaseUser,
    openAuthModal,
    updateCartQty,
    removeFromCart,
    clearCart,
    createOrder,
    showToast,
    setPendingCheckoutUrl,
  } = useStore();
  const t = useT(state.lang);

  const [promoInput, setPromoInput] = useState('');
  const [appliedPromo, setAppliedPromo] = useState(null);
  const [fulfillmentType, setFulfillmentType] = useState('DELIVERY');
  const [selectedShopId, setSelectedShopId] = useState(state.storeAddresses[0]?.id || '');
  const [deliverySlot, setDeliverySlot] = useState(DELIVERY_SLOTS[0]);
  const [paymentMethod, setPaymentMethod] = useState('ON_RECEIPT');
  const [recipientName, setRecipientName] = useState(state.userProfile.displayName || '');
  const [recipientPhone, setRecipientPhone] = useState(state.userProfile.phone || '+374 ');
  const [recipientEmail, setRecipientEmail] = useState(state.userProfile.email || '');
  const [addressText, setAddressText] = useState(
    formatAddress(state.userAddresses.find((a) => a.primaryFlag) || state.userAddresses[0])
  );
  const [comment, setComment] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [orderResult, setOrderResult] = useState(null);

  useEffect(() => {
    if (!recipientName && state.userProfile.displayName) setRecipientName(state.userProfile.displayName);
    if ((!recipientPhone || recipientPhone === '+374 ') && state.userProfile.phone) {
      setRecipientPhone(state.userProfile.phone);
    }
    if (!recipientEmail && (state.userProfile.email || firebaseUser?.email)) {
      setRecipientEmail(state.userProfile.email || firebaseUser?.email || '');
    }
    if (!addressText && state.userAddresses.length > 0) {
      setAddressText(formatAddress(state.userAddresses.find((a) => a.primaryFlag) || state.userAddresses[0]));
    }
    if (!selectedShopId && state.storeAddresses.length > 0) {
      setSelectedShopId(state.storeAddresses[0].id);
    }
  }, [state.userProfile, state.userAddresses, state.storeAddresses, firebaseUser, recipientName, recipientPhone, recipientEmail, addressText, selectedShopId]);

  const subtotal = useMemo(
    () => state.cart.reduce((sum, item) => sum + Number(item.unitPriceRub) * Number(item.quantity), 0),
    [state.cart]
  );

  const discount = useMemo(() => {
    let pct = 0;
    if (appliedPromo && subtotal >= Number(appliedPromo.minOrderRub || 0)) {
      pct = Math.max(pct, Number(appliedPromo.discountPercent || 0));
    }
    if (state.storeSettings.promoEnabled && Number(state.storeSettings.globalDiscountPercent) > 0) {
      pct = Math.max(pct, Number(state.storeSettings.globalDiscountPercent));
    }
    return Math.round((subtotal * pct) / 100);
  }, [appliedPromo, state.storeSettings, subtotal]);

  const deliveryFee = useMemo(() => {
    if (fulfillmentType === 'PICKUP') return 0;
    const threshold = Number(state.storeSettings.freeDeliveryThresholdRub || 0);
    if (threshold > 0 && subtotal - discount >= threshold) return 0;
    return Number(state.storeSettings.deliveryFeeRub || 0);
  }, [fulfillmentType, subtotal, discount, state.storeSettings]);

  const total = Math.max(1, subtotal - discount + deliveryFee);

  const applyPromo = () => {
    const code = promoInput.trim().toUpperCase();
    const match = state.promoCodes.find((p) => String(p.code || '').toUpperCase() === code && p.active);
    if (!match) {
      showToast('Промокод не найден или неактивен', 'error');
      return;
    }
    if (subtotal < Number(match.minOrderRub || 0)) {
      showToast(`Минимальная сумма для ${match.code}: ${formatAmd(match.minOrderRub)}`, 'warning');
      return;
    }
    setAppliedPromo(match);
    showToast(`Промокод ${match.code} применён (−${match.discountPercent}%)`, 'success');
  };

  const handleCheckout = async (e) => {
    e.preventDefault();
    if (!firebaseUser) {
      openAuthModal();
      return;
    }
    if (state.cart.length === 0) return;
    if (!recipientName.trim() || recipientPhone.replace(/\D/g, '').length < 6) {
      showToast('Укажите имя и корректный телефон получателя', 'error');
      return;
    }
    if (fulfillmentType === 'DELIVERY' && !addressText.trim()) {
      showToast('Укажите адрес доставки', 'error');
      return;
    }

    const shop = state.storeAddresses.find((s) => s.id === selectedShopId) || state.storeAddresses[0];
    setSubmitting(true);
    const res = await createOrder({
      fulfillmentType,
      recipientName: recipientName.trim(),
      recipientPhone: recipientPhone.trim(),
      recipientEmail: recipientEmail.trim(),
      deliveryAddress: fulfillmentType === 'DELIVERY' ? addressText.trim() : '',
      pickupShowroomId: fulfillmentType === 'PICKUP' ? shop?.id || '' : '',
      pickupShowroomName: fulfillmentType === 'PICKUP' ? `${shop?.name || ''} · ${formatAddress(shop)}` : '',
      deliverySlot,
      paymentMethod,
      promoCode: appliedPromo?.code || '',
      subtotalRub: subtotal,
      discountRub: discount,
      deliveryFeeRub: deliveryFee,
      totalRub: total,
      comment: comment.trim(),
      items: state.cart.map((c) => ({
        productId: c.productId,
        title: c.title,
        article: c.article,
        selectedFinish: c.selectedFinish,
        quantity: c.quantity,
        unitPriceRub: c.unitPriceRub,
      })),
    });

    if (!res?.ok || !res.order) {
      setSubmitting(false);
      return;
    }
    const created = res.order;

    let paymentInfo = null;
    if (paymentMethod === 'IDRAM' || paymentMethod === 'AMERIABANK') {
      paymentInfo = await initOnlinePayment({
        method: paymentMethod,
        orderId: created.id,
        orderNumber: created.orderNumber,
        amountAmd: created.totalRub,
        email: recipientEmail.trim(),
        language: state.lang,
        baseUrl: state.backendUrl,
      });
      if (paymentInfo.status === 'ready') {
        setPendingCheckoutUrl(paymentInfo.checkoutUrl);
        window.open(paymentInfo.checkoutUrl, '_blank', 'noopener,noreferrer');
      }
    }

    setSubmitting(false);
    setOrderResult({ order: created, paymentInfo });
  };

  if (orderResult) {
    const { order, paymentInfo } = orderResult;
    return (
      <div className="page">
        <div className="card stack-md" style={{ maxWidth: 600, margin: '0 auto', textAlign: 'center', padding: 28 }}>
          <CheckCircle2 size={52} style={{ color: 'var(--sage)', margin: '0 auto' }} />
          <h1 className="page-title">Заказ {order.orderNumber} оформлен</h1>
          <p className="hint-text">
            Сумма: <strong>{formatAmd(order.totalRub)}</strong> ·{' '}
            {order.fulfillmentType === 'PICKUP'
              ? `Код самовывоза: ${order.pickupCode}`
              : `Доставка: ${order.deliverySlot}`}
          </p>

          {paymentInfo?.status === 'not_configured' && (
            <div className="alert-inline alert-warn" style={{ textAlign: 'left' }}>
              <AlertTriangle size={16} style={{ verticalAlign: 'middle', marginRight: 6 }} />
              {paymentInfo.message}
            </div>
          )}
          {paymentInfo?.status === 'error' && (
            <div className="alert-inline alert-error" style={{ textAlign: 'left' }}>
              {paymentInfo.message}
            </div>
          )}
          {paymentInfo?.status === 'ready' && (
            <a className="btn btn-accent" href={paymentInfo.checkoutUrl} target="_blank" rel="noreferrer">
              Открыть страницу оплаты
            </a>
          )}

          <div className="row-gap" style={{ justifyContent: 'center' }}>
            <button type="button" className="btn btn-primary" onClick={() => onNavigate('orders')}>
              Перейти к заказам
            </button>
            <button type="button" className="btn btn-outline" onClick={() => setOrderResult(null)}>
              Вернуться в каталог
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">Покупки и оформление</div>
          <h1 className="page-title">Корзина</h1>
        </div>
        <div className="row-gap">
          <span className="pill">{state.cart.reduce((s, i) => s + i.quantity, 0)} шт.</span>
          {state.cart.length > 0 && (
            <button type="button" className="btn btn-danger btn-sm" onClick={() => clearCart()}>
              <Trash2 size={14} /> Очистить
            </button>
          )}
        </div>
      </div>

      {state.cart.length === 0 ? (
        <div className="card stack-md" style={{ textAlign: 'center', padding: 40 }}>
          <h3>{t('emptyCart')}</h3>
          <p className="hint-text">Выберите мебель в каталоге или меню категорий.</p>
          <div>
            <button type="button" className="btn btn-primary" onClick={() => onNavigate('home')}>
              Перейти на главную
            </button>
          </div>
        </div>
      ) : (
        <div className="grid-2" style={{ alignItems: 'start' }}>
          <div className="stack-md">
            {state.cart.map((item) => {
              const linkedProduct = state.products.find((p) => p.id === item.productId);
              return (
              <div key={item.id} className="card row-between" style={{ flexWrap: 'nowrap' }}>
                <img
                  src={getProductImage(linkedProduct || item)}
                  alt={item.title}
                  style={{ width: 76, height: 76, borderRadius: 12, objectFit: 'cover' }}
                />
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ fontWeight: 700 }}>{item.title}</div>
                  <div className="hint-text">Отделка: {item.selectedFinish}</div>
                  <div style={{ fontWeight: 800, marginTop: 4 }}>
                    {formatAmd(item.unitPriceRub * item.quantity)}
                  </div>
                </div>
                <div className="stack-sm" style={{ alignItems: 'flex-end' }}>
                  <div className="row-gap" style={{ gap: 6 }}>
                    <button type="button" className="icon-btn" onClick={() => updateCartQty(item.id, -1)}>
                      <Minus size={14} />
                    </button>
                    <strong style={{ minWidth: 20, textAlign: 'center' }}>{item.quantity}</strong>
                    <button type="button" className="icon-btn" onClick={() => updateCartQty(item.id, 1)}>
                      <Plus size={14} />
                    </button>
                  </div>
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    onClick={() => removeFromCart(item.id)}
                  >
                    <Trash2 size={14} />
                  </button>
                </div>
              </div>
              );
            })}

            <div className="card stack-sm">
              <div className="row-gap">
                <Tag size={16} style={{ color: 'var(--accent)' }} />
                <strong>Промокод</strong>
              </div>
              <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                <input
                  className="input"
                  placeholder="Например, STYLE15"
                  value={promoInput}
                  onChange={(e) => setPromoInput(e.target.value)}
                />
                <button type="button" className="btn btn-outline" onClick={applyPromo}>
                  Применить
                </button>
              </div>
              {appliedPromo && (
                <span className="pill pill-success">
                  Активен {appliedPromo.code}: −{appliedPromo.discountPercent}%
                </span>
              )}
            </div>
          </div>

          <form className="card stack-md" onSubmit={handleCheckout}>
            <h3 style={{ fontSize: 24 }}>Оформление заказа</h3>

            <div className="mode-switch" style={{ width: '100%' }}>
              <button
                type="button"
                className={`mode-btn ${fulfillmentType === 'DELIVERY' ? 'active' : ''}`}
                style={{ flex: 1 }}
                onClick={() => setFulfillmentType('DELIVERY')}
              >
                <Truck size={14} style={{ verticalAlign: 'middle', marginRight: 6 }} />
                Доставка
              </button>
              <button
                type="button"
                className={`mode-btn ${fulfillmentType === 'PICKUP' ? 'active' : ''}`}
                style={{ flex: 1 }}
                onClick={() => setFulfillmentType('PICKUP')}
              >
                <Store size={14} style={{ verticalAlign: 'middle', marginRight: 6 }} />
                Самовывоз
              </button>
            </div>

            {fulfillmentType === 'DELIVERY' ? (
              <div className="stack-sm">
                {state.userAddresses.length > 0 && (
                  <div className="chips">
                    {state.userAddresses.map((addr) => (
                      <button
                        key={addr.id}
                        type="button"
                        className="chip"
                        onClick={() => setAddressText(formatAddress(addr))}
                      >
                        {addr.label}
                      </button>
                    ))}
                  </div>
                )}
                <div className="field">
                  <label>Адрес доставки *</label>
                  <input
                    className="input"
                    required
                    value={addressText}
                    onChange={(e) => setAddressText(e.target.value)}
                    placeholder="Армения, Ереван, ул. ..."
                  />
                </div>
              </div>
            ) : (
              <div className="field">
                <label>Пункт самовывоза</label>
                <select
                  className="select"
                  value={selectedShopId}
                  onChange={(e) => setSelectedShopId(e.target.value)}
                >
                  {state.storeAddresses.map((shop) => (
                    <option key={shop.id} value={shop.id}>
                      {shop.name} — {formatAddress(shop)}
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div className="grid-2">
              <div className="field">
                <label>Имя получателя *</label>
                <input
                  className="input"
                  required
                  value={recipientName}
                  onChange={(e) => setRecipientName(e.target.value)}
                />
              </div>
              <div className="field">
                <label>Телефон *</label>
                <input
                  className="input"
                  required
                  value={recipientPhone}
                  onChange={(e) => setRecipientPhone(e.target.value)}
                />
              </div>
            </div>

            <div className="grid-2">
              <div className="field">
                <label>Email (для чека)</label>
                <input
                  className="input"
                  type="email"
                  value={recipientEmail}
                  onChange={(e) => setRecipientEmail(e.target.value)}
                />
              </div>
              <div className="field">
                <label>Удобное время</label>
                <select
                  className="select"
                  value={deliverySlot}
                  onChange={(e) => setDeliverySlot(e.target.value)}
                >
                  {DELIVERY_SLOTS.map((slot) => (
                    <option key={slot} value={slot}>
                      {slot}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="stack-sm">
              <div className="row-gap">
                <CreditCard size={16} style={{ color: 'var(--accent)' }} />
                <strong>Способ оплаты</strong>
              </div>
              {PAYMENT_METHODS.map((pm) => (
                <label
                  key={pm.id}
                  className="card-muted row-gap"
                  style={{
                    cursor: 'pointer',
                    borderColor: paymentMethod === pm.id ? 'var(--accent)' : 'var(--border)',
                  }}
                >
                  <input
                    type="radio"
                    name="paymentMethod"
                    checked={paymentMethod === pm.id}
                    onChange={() => setPaymentMethod(pm.id)}
                  />
                  <div>
                    <div style={{ fontWeight: 700, fontSize: 14 }}>
                      {localizedLabel(pm.label, state.lang)}
                    </div>
                    <div className="hint-text">{localizedLabel(pm.hint, state.lang)}</div>
                  </div>
                </label>
              ))}
            </div>

            <div className="field">
              <label>Комментарий к заказу</label>
              <input
                className="input"
                value={comment}
                onChange={(e) => setComment(e.target.value)}
                placeholder="Домофон, подъезд, пожелания..."
              />
            </div>

            <div className="divider" />
            <div className="stack-sm">
              <div className="row-between">
                <span className="hint-text">{t('subtotal')}</span>
                <strong>{formatAmd(subtotal)}</strong>
              </div>
              {discount > 0 && (
                <div className="row-between">
                  <span className="hint-text">{t('discount')}</span>
                  <strong style={{ color: 'var(--sage)' }}>−{formatAmd(discount)}</strong>
                </div>
              )}
              <div className="row-between">
                <span className="hint-text">{t('delivery')}</span>
                <strong>{deliveryFee === 0 ? t('free') : formatAmd(deliveryFee)}</strong>
              </div>
              <div className="row-between" style={{ fontSize: 19, marginTop: 4 }}>
                <strong>{t('total')}</strong>
                <strong>{formatAmd(total)}</strong>
              </div>
            </div>

            <button type="submit" className="btn btn-accent btn-block" disabled={submitting}>
              {submitting ? 'Оформление...' : `${t('checkout')} · ${formatAmd(total)}`}
            </button>
          </form>
        </div>
      )}
    </div>
  );
}
