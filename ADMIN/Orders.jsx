import React, { useMemo, useState } from 'react';
import { Package } from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { ORDER_STATUSES, PAYMENT_STATUSES, formatAmd } from '../src/shared/constants.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';

export function AdminOrders() {
  const { state, adminUpdateOrder } = useStore();
  const t = useT(state.lang);
  const [filter, setFilter] = useState('ALL');

  const orders = useMemo(() => {
    if (filter === 'ALL') return state.orders;
    return state.orders.filter((o) => o.status === filter);
  }, [state.orders, filter]);

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">{t('admOrdKicker')}</div>
          <h1 className="page-title">{t('admOrdTitle')}</h1>
        </div>
        <span className="pill">{orders.length} {t('ordersCount')}</span>
      </div>

      <div className="chips">
        <button type="button" className={`chip ${filter === 'ALL' ? 'active' : ''}`} onClick={() => setFilter('ALL')}>
          {t('all')} ({state.orders.length})
        </button>
        {ORDER_STATUSES.map((st) => (
          <button
            key={st.id}
            type="button"
            className={`chip ${filter === st.id ? 'active' : ''}`}
            onClick={() => setFilter(st.id)}
          >
            {localizedLabel(st.label, state.lang)}
          </button>
        ))}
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
          {orders.map((order) => (
            <div key={order.id} className="card stack-sm">
              <div className="row-between">
                <div>
                  <strong style={{ fontSize: 18 }}>{order.orderNumber}</strong>
                  <div className="hint-text">
                    {order.recipientName} · {order.recipientPhone} · {order.paymentMethod}
                  </div>
                </div>
                <strong style={{ fontSize: 20 }}>{formatAmd(order.totalRub)}</strong>
              </div>

              <div className="hint-text">
                {order.fulfillmentType === 'PICKUP'
                  ? `${t('cartPickup')}: ${order.pickupShowroomName} (${t('admOrdPickupCode')} ${order.pickupCode})`
                  : `${t('cartDelivery')}: ${order.deliveryAddress} · ${order.deliverySlot}`}
              </div>

              <div className="stack-sm">
                {order.items.map((item, idx) => (
                  <div key={`${order.id}_${idx}`} className="row-between">
                    <span>{item.title} × {item.quantity}</span>
                    <span>{formatAmd(item.unitPriceRub * item.quantity)}</span>
                  </div>
                ))}
              </div>

              <div className="grid-2" style={{ marginTop: 6 }}>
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
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
