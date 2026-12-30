import React, { useState } from 'react';
import { Package, MessageCircle, RotateCcw, XCircle, Receipt } from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { ORDER_STATUSES, PAYMENT_METHODS, PAYMENT_STATUSES, formatAmd } from '../src/shared/constants.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';
import { ReceiptModal } from '../src/shared/ReceiptModal.jsx';

export function UserOrders({ onOpenChat }) {
  const { state, firebaseUser, openAuthModal, cancelOrder, addToCart, showToast } = useStore();
  const t = useT(state.lang);
  const [receiptOrder, setReceiptOrder] = useState(null);

  const paymentMethodLabel = (pmId) => {
    const match = PAYMENT_METHODS.find((m) => m.id === pmId);
    return match ? localizedLabel(match.label, state.lang) : pmId;
  };

  const reorder = async (order) => {
    for (const line of order.items) {
      const prod =
        state.products.find((p) => p.id === line.productId) || {
          id: line.productId,
          title: line.title,
          priceRub: line.unitPriceRub,
          category: 'LOUNGE_HALL',
          imageKey: 'sofa',
          finishName: line.selectedFinish,
        };
      await addToCart(prod, line.quantity, line.selectedFinish);
    }
    showToast(`${order.orderNumber}: ${t('ordersReorderedToast')}`, 'success');
  };

  if (!firebaseUser) {
    return (
      <div className="page">
        <div className="card stack-sm" style={{ textAlign: 'center', padding: 40 }}>
          <Package size={36} style={{ margin: '0 auto', color: 'var(--ink-muted)' }} />
          <h3>{t('ordersSignInTitle')}</h3>
          <p className="hint-text">{t('ordersSignInDesc')}</p>
          <div>
            <button type="button" className="btn btn-accent" onClick={openAuthModal}>
              {t('ordersSignInBtn')}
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
          <div className="page-kicker">{t('ordersKicker')}</div>
          <h1 className="page-title">{t('ordersTitle')}</h1>
        </div>
        <span className="pill">{state.orders.length} {t('ordersCount')}</span>
      </div>

      {state.orders.length === 0 ? (
        <div className="card stack-sm" style={{ textAlign: 'center', padding: 40 }}>
          <Package size={36} style={{ margin: '0 auto', color: 'var(--ink-muted)' }} />
          <p className="hint-text">{t('ordersEmpty')}</p>
        </div>
      ) : (
        <div className="stack-md">
          {state.orders.map((order) => {
            const st = ORDER_STATUSES.find((s) => s.id === order.status) || ORDER_STATUSES[0];
            const pst = PAYMENT_STATUSES.find((p) => p.id === order.paymentStatus);
            const pillClass =
              st.tone === 'success'
                ? 'pill-success'
                : st.tone === 'danger'
                  ? 'pill-danger'
                  : st.tone === 'warning'
                    ? 'pill-warning'
                    : 'pill-accent';

            return (
              <div key={order.id} className="card stack-sm">
                <div className="row-between">
                  <div>
                    <strong style={{ fontSize: 17 }}>{order.orderNumber}</strong>
                    <div className="hint-text">
                      {order.createdAt ? new Date(order.createdAt).toLocaleString('ru-RU') : '—'} ·{' '}
                      {paymentMethodLabel(order.paymentMethod)}
                    </div>
                  </div>
                  <div className="row-gap">
                    <span className={`pill ${pillClass}`}>{localizedLabel(st.label, state.lang)}</span>
                    {pst && <span className="pill">{localizedLabel(pst.label, state.lang)}</span>}
                  </div>
                </div>

                <div className="divider" />

                <div className="stack-sm">
                  {order.items.map((line, idx) => (
                    <div key={`${order.id}_${idx}`} className="row-between">
                      <span>
                        {line.title}{' '}
                        <span className="hint-text">
                          {line.article ? `Арт. ${line.article} · ` : ''}({line.selectedFinish}) × {line.quantity}
                        </span>
                      </span>
                      <strong>{formatAmd(line.unitPriceRub * line.quantity)}</strong>
                    </div>
                  ))}
                </div>

                <div className="row-between">
                  <span className="hint-text">
                    {order.fulfillmentType === 'PICKUP'
                      ? `${t('ordersPickupLabel')}: ${order.pickupCode}`
                      : `${t('ordersDeliveryLabel')}: ${order.deliveryAddress}`}
                  </span>
                  <strong style={{ fontSize: 18 }}>{formatAmd(order.totalRub)}</strong>
                </div>

                <div className="row-gap" style={{ flexWrap: 'wrap' }}>
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    onClick={() => setReceiptOrder(order)}
                  >
                    <Receipt size={14} /> Чек
                  </button>
                  <button type="button" className="btn btn-outline btn-sm" onClick={() => reorder(order)}>
                    <RotateCcw size={14} /> {t('ordersReorder')}
                  </button>
                  <button
                    type="button"
                    className="btn btn-outline btn-sm"
                    onClick={() =>
                      onOpenChat({
                        subject: `${t('ordersChat')} ${order.orderNumber}`,
                        contextType: 'ORDER',
                        contextTitle: order.orderNumber,
                      })
                    }
                  >
                    <MessageCircle size={14} /> {t('ordersChat')}
                  </button>
                  {order.status !== 'DELIVERED' && order.status !== 'CANCELLED' && (
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      onClick={() => cancelOrder(order.id)}
                    >
                      <XCircle size={14} /> {t('ordersCancel')}
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {receiptOrder && (
        <ReceiptModal
          mode="order"
          order={receiptOrder}
          lang={state.lang}
          onClose={() => setReceiptOrder(null)}
        />
      )}
    </div>
  );
}
