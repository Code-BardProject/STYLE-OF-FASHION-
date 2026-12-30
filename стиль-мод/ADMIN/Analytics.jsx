import React, { useMemo } from 'react';
import { useStore } from '../src/shared/store.js';
import { ORDER_STATUSES, PAYMENT_METHODS, formatAmd } from '../src/shared/constants.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';

export function AdminAnalytics() {
  const { state } = useStore();
  const t = useT(state.lang);

  const stats = useMemo(() => {
    const valid = state.orders.filter((o) => o.status !== 'CANCELLED');
    const revenue = valid.reduce((sum, o) => sum + Number(o.totalRub || 0), 0);
    const avg = valid.length ? Math.round(revenue / valid.length) : 0;
    const paid = valid.filter((o) => o.paymentStatus === 'PAID').reduce((s, o) => s + Number(o.totalRub || 0), 0);
    return {
      totalOrders: state.orders.length,
      validOrders: valid.length,
      revenue,
      paid,
      avg,
      productsCount: state.products.length,
      lowStock: state.products.filter((p) => Number(p.stockCount || 0) <= 5).length,
    };
  }, [state.orders, state.products]);

  const maxStatus = Math.max(
    1,
    ...ORDER_STATUSES.map((s) => state.orders.filter((o) => o.status === s.id).length)
  );

  return (
    <div className="page">
      <div>
        <div className="page-kicker">{t('admAnaKicker')}</div>
        <h1 className="page-title">{t('admAnaTitle')}</h1>
      </div>

      <div className="kpi-grid">
        <div className="card">
          <div className="hint-text">{t('admAnaRevenue')}</div>
          <div className="serif-title" style={{ fontSize: 32, fontWeight: 700 }}>{formatAmd(stats.revenue)}</div>
        </div>
        <div className="card">
          <div className="hint-text">{t('admAnaPaid')}</div>
          <div className="serif-title" style={{ fontSize: 32, fontWeight: 700 }}>{formatAmd(stats.paid)}</div>
        </div>
        <div className="card">
          <div className="hint-text">{t('admAnaAvg')}</div>
          <div className="serif-title" style={{ fontSize: 32, fontWeight: 700 }}>{formatAmd(stats.avg)}</div>
        </div>
        <div className="card">
          <div className="hint-text">{t('admAnaOrdersProducts')}</div>
          <div className="serif-title" style={{ fontSize: 32, fontWeight: 700 }}>
            {stats.totalOrders} / {stats.productsCount}
          </div>
          {stats.lowStock > 0 && (
            <span className="pill pill-warning" style={{ marginTop: 6 }}>{t('admAnaLowStock')}: {stats.lowStock}</span>
          )}
        </div>
      </div>

      <div className="grid-2">
        <div className="card stack-md">
          <h3 style={{ fontSize: 24 }}>{t('admAnaByStatus')}</h3>
          {ORDER_STATUSES.map((st) => {
            const count = state.orders.filter((o) => o.status === st.id).length;
            const pct = Math.round((count / maxStatus) * 100);
            return (
              <div key={st.id} className="stack-sm" style={{ gap: 4 }}>
                <div className="row-between">
                  <span style={{ fontSize: 13 }}>{localizedLabel(st.label, state.lang)}</span>
                  <strong>{count}</strong>
                </div>
                <div style={{ height: 8, background: 'var(--bg-elev)', borderRadius: 999, overflow: 'hidden' }}>
                  <div style={{ width: `${pct}%`, height: '100%', background: 'var(--accent)' }} />
                </div>
              </div>
            );
          })}
        </div>

        <div className="card stack-md">
          <h3 style={{ fontSize: 24 }}>{t('admAnaByPayment')}</h3>
          {PAYMENT_METHODS.map((pm) => {
            const count = state.orders.filter((o) => o.paymentMethod === pm.id).length;
            const sum = state.orders
              .filter((o) => o.paymentMethod === pm.id && o.status !== 'CANCELLED')
              .reduce((s, o) => s + Number(o.totalRub || 0), 0);
            return (
              <div key={pm.id} className="card-muted row-between">
                <div>
                  <strong>{localizedLabel(pm.label, state.lang)}</strong>
                  <div className="hint-text">{count} {t('ordersCount')}</div>
                </div>
                <strong>{formatAmd(sum)}</strong>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
