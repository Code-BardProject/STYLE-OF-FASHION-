import React, { useMemo, useState } from 'react';
import { Package, Trash2, Receipt, CheckCheck, AlertTriangle } from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { ORDER_STATUSES, PAYMENT_STATUSES, PAYMENT_METHODS, formatAmd } from '../src/shared/constants.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';
import { ReceiptModal } from '../src/shared/ReceiptModal.jsx';

export function AdminOrders() {
  const {
    state,
    adminUpdateOrder,
    adminDeleteOrder,
    adminSeenOrderIds,
    markAdminOrderSeen,
    markAllAdminOrdersSeen,
  } = useStore();
  const t = useT(state.lang);
  const [filter, setFilter] = useState('ALL');
  const [orderToDelete, setOrderToDelete] = useState(null);
  const [deleting, setDeleting] = useState(false);
  const [receiptOrder, setReceiptOrder] = useState(null);

  const unseenSet = useMemo(() => new Set(adminSeenOrderIds || []), [adminSeenOrderIds]);

  const isOrderUnseen = (o) =>
    o.status !== 'DELIVERED' && o.status !== 'CANCELLED' && !unseenSet.has(o.id);

  const unseenCount = useMemo(
    () => state.orders.filter(isOrderUnseen).length,
    [state.orders, unseenSet]
  );

  const orders = useMemo(() => {
    if (filter === 'ALL') return state.orders;
    return state.orders.filter((o) => o.status === filter);
  }, [state.orders, filter]);

  const paymentMethodLabel = (pmId) => {
    const match = PAYMENT_METHODS.find((m) => m.id === pmId);
    return match ? localizedLabel(match.label, state.lang) : pmId;
  };

  const confirmDelete = async () => {
    if (!orderToDelete) return;
    setDeleting(true);
    await adminDeleteOrder(orderToDelete.id);
    setDeleting(false);
    setOrderToDelete(null);
  };

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">{t('admOrdKicker')}</div>
          <h1 className="page-title">{t('admOrdTitle')}</h1>
        </div>
        <div className="row-gap" style={{ flexWrap: 'wrap' }}>
          {unseenCount > 0 && (
            <button
              type="button"
              className="btn btn-outline btn-sm"
              onClick={markAllAdminOrdersSeen}
            >
              <CheckCheck size={14} />
              <span>Отметить всё ({unseenCount})</span>
            </button>
          )}
          <span className="pill">{orders.length} {t('ordersCount')}</span>
        </div>
      </div>

      <div className="chips">
        <button type="button" className={`chip ${filter === 'ALL' ? 'active' : ''}`} onClick={() => setFilter('ALL')}>
          {t('all')} ({state.orders.length})
        </button>
        {ORDER_STATUSES.map((st) => {
          const count = state.orders.filter((o) => o.status === st.id).length;
          return (
            <button
              key={st.id}
              type="button"
              className={`chip ${filter === st.id ? 'active' : ''}`}
              onClick={() => setFilter(st.id)}
            >
              {localizedLabel(st.label, state.lang)} {count > 0 ? `(${count})` : ''}
            </button>
          );
        })}
      </div>

      {orders.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 40 }}>
          <Package size={36} style={{ margin: '0 auto', color: 'var(--ink-muted)' }} />
          <p className="hint-text" style={{ marginTop: 10 }}>
            {t('admOrdEmpty')}
          </p>
        </div>
      ) : (
        <div className="stack-md">
          {orders.map((order) => {
            const unseen = isOrderUnseen(order);
            return (
              <div
                key={order.id}
                className={`card stack-sm admin-order-card ${unseen ? 'is-unseen' : ''}`}
                onClick={() => {
                  if (unseen) markAdminOrderSeen(order.id);
                }}
              >
                <div className="admin-order-top">
                  <div style={{ minWidth: 0 }}>
                    <div className="row-gap" style={{ gap: 8, flexWrap: 'wrap' }}>
                      {unseen && <span className="order-unread-dot" title="Новый заказ" />}
                      <strong style={{ fontSize: 18 }}>{order.orderNumber}</strong>
                      {unseen && <span className="pill pill-accent" style={{ fontSize: 11 }}>Новый</span>}
                    </div>
                    <div className="hint-text" style={{ marginTop: 3 }}>
                      {order.recipientName} · {order.recipientPhone} · {paymentMethodLabel(order.paymentMethod)}
                    </div>
                  </div>
                  <div className="admin-order-top-right">
                    <strong style={{ fontSize: 20 }}>{formatAmd(order.totalRub)}</strong>
                    <button
                      type="button"
                      className="icon-btn admin-order-delete-btn"
                      title="Удалить заказ"
                      aria-label={`Удалить заказ ${order.orderNumber}`}
                      onClick={(e) => {
                        e.stopPropagation();
                        setOrderToDelete(order);
                      }}
                    >
                      <Trash2 size={16} />
                    </button>
                  </div>
                </div>

                <div className="hint-text">
                  {order.fulfillmentType === 'PICKUP'
                    ? `${t('cartPickup')}: ${order.pickupShowroomName} (${t('admOrdPickupCode')} ${order.pickupCode})`
                    : `${t('cartDelivery')}: ${order.deliveryAddress} · ${order.deliverySlot}`}
                </div>

                <div className="stack-sm">
                  {order.items.map((item, idx) => (
                    <div key={`${order.id}_${idx}`} className="row-between">
                      <span>
                        {item.title}
                        {item.article ? <span className="hint-text"> · Арт. {item.article}</span> : null}
                        {' '}× {item.quantity}
                      </span>
                      <span>{formatAmd(item.unitPriceRub * item.quantity)}</span>
                    </div>
                  ))}
                </div>

                <div className="grid-2" style={{ marginTop: 6 }} onClick={(e) => e.stopPropagation()}>
                  <div className="field">
                    <label>{t('admOrdStatusLabel')}</label>
                    <select
                      className="select"
                      value={order.status}
                      onChange={(e) => adminUpdateOrder(order.id, e.target.value, order.paymentStatus)}
                    >
                      {ORDER_STATUSES.map((st) => (
                        <option key={st.id} value={st.id}>
                          {localizedLabel(st.label, state.lang)}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="field">
                    <label>{t('admOrdPayStatusLabel')}</label>
                    <select
                      className="select"
                      value={order.paymentStatus}
                      onChange={(e) => adminUpdateOrder(order.id, order.status, e.target.value)}
                    >
                      {PAYMENT_STATUSES.map((ps) => (
                        <option key={ps.id} value={ps.id}>
                          {localizedLabel(ps.label, state.lang)}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>

                <div className="row-between" style={{ marginTop: 4 }} onClick={(e) => e.stopPropagation()}>
                  <span className="hint-text">
                    {order.createdAt ? new Date(order.createdAt).toLocaleString('ru-RU') : ''}
                  </span>
                  <button
                    type="button"
                    className="btn btn-outline btn-sm"
                    onClick={() => {
                      markAdminOrderSeen(order.id);
                      setReceiptOrder(order);
                    }}
                  >
                    <Receipt size={14} />
                    <span>Чек</span>
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {orderToDelete && (
        <div className="modal-backdrop" onClick={() => !deleting && setOrderToDelete(null)}>
          <div
            className="card stack-md"
            style={{ maxWidth: 420, width: '100%' }}
            onClick={(e) => e.stopPropagation()}
            role="dialog"
            aria-modal="true"
          >
            <div className="row-gap">
              <AlertTriangle size={22} style={{ color: 'var(--danger)' }} />
              <h3 style={{ margin: 0, fontSize: 19 }}>Удалить заказ?</h3>
            </div>
            <p className="hint-text" style={{ margin: 0 }}>
              Заказ <strong>{orderToDelete.orderNumber}</strong> ({orderToDelete.recipientName},{' '}
              {formatAmd(orderToDelete.totalRub)}) будет удалён без возможности восстановления.
            </p>
            <div className="row-gap" style={{ justifyContent: 'flex-end' }}>
              <button
                type="button"
                className="btn btn-outline"
                disabled={deleting}
                onClick={() => setOrderToDelete(null)}
              >
                Отмена
              </button>
              <button
                type="button"
                className="btn btn-danger"
                disabled={deleting}
                onClick={confirmDelete}
              >
                <Trash2 size={15} />
                <span>{deleting ? 'Удаление...' : 'Удалить'}</span>
              </button>
            </div>
          </div>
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
