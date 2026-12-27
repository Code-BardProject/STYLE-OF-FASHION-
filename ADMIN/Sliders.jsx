import React, { useState } from 'react';
import { Plus, Pencil, Trash2, Upload, Eye, EyeOff } from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { SLIDER_CTA_ACTIONS, FURNITURE_CATEGORIES } from '../src/shared/constants.js';
import { APP_IMAGES } from '../src/shared/assets.js';
import { localizedLabel } from '../src/shared/i18n.js';
import { compressImageToDataUri } from '../src/shared/firestoreAdapters.js';

const EMPTY_SLIDE = {
  id: '',
  mediaType: 'IMAGE',
  backgroundImageData: '',
  imageKey: 'hero',
  headingText: '',
  descriptionText: '',
  discountBadge: '',
  ctaLabel: 'Открыть каталог',
  ctaAction: 'CATALOG_ALL',
  ctaProductId: '',
  ctaProductTitle: '',
  ctaCategory: '',
  ctaPromoCode: '',
  ctaExternalUrl: '',
  slideDurationSeconds: 12,
  sortOrder: 0,
  published: true,
};

export function AdminSliders() {
  const { state, saveSlider, deleteSlider, showToast } = useStore();
  const [editing, setEditing] = useState(null);
  const [saving, setSaving] = useState(false);

  const handleImage = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 10_000_000) {
      showToast('Выберите изображение до 10 МБ', 'warning');
      return;
    }
    try {
      const compressed = await compressImageToDataUri(file, 1280, 205000);
      setEditing((prev) => ({ ...prev, backgroundImageData: compressed }));
      showToast('Баннер подготовлен для загрузки в Firebase', 'info');
    } catch (err) {
      showToast(err?.message || 'Не удалось обработать баннер', 'error');
    }
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (!editing.headingText.trim()) {
      showToast('Введите заголовок баннера', 'error');
      return;
    }
    setSaving(true);
    const ok = await saveSlider({
      ...editing,
      slideDurationSeconds: Math.min(15, Math.max(10, Number(editing.slideDurationSeconds || 12))),
      sortOrder: Number(editing.sortOrder || 0),
    });
    setSaving(false);
    if (ok) setEditing(null);
  };

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">ADMIN · Баннеры</div>
          <h1 className="page-title">Слайдер на главной</h1>
        </div>
        <button
          type="button"
          className="btn btn-accent"
          onClick={() => setEditing({ ...EMPTY_SLIDE, sortOrder: state.sliders.length })}
        >
          <Plus size={16} /> Новый слайд
        </button>
      </div>

      {editing && (
        <div className="modal-backdrop" onClick={() => setEditing(null)}>
          <form className="modal-card stack-md" onSubmit={handleSave} onClick={(e) => e.stopPropagation()}>
            <h2 style={{ fontSize: 28 }}>{editing.id ? 'Редактировать слайд' : 'Создать слайд'}</h2>

            <div className="hero-slider" style={{ minHeight: 190 }}>
              <img
                className="hero-bg"
                src={editing.backgroundImageData || APP_IMAGES[editing.imageKey] || APP_IMAGES.hero}
                alt="Предпросмотр"
              />
              <div className="hero-scrim" />
              <div className="hero-content" style={{ padding: 18 }}>
                {editing.discountBadge && <span className="hero-badge">{editing.discountBadge}</span>}
                <h3 style={{ fontSize: 26 }}>{editing.headingText || 'Заголовок баннера'}</h3>
                <p className="hero-desc">{editing.descriptionText || 'Описание акции'}</p>
              </div>
            </div>

            <div className="grid-2">
              <div className="field">
                <label>Заголовок *</label>
                <input
                  className="input"
                  required
                  value={editing.headingText}
                  onChange={(e) => setEditing({ ...editing, headingText: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Бейдж акции</label>
                <input
                  className="input"
                  value={editing.discountBadge}
                  onChange={(e) => setEditing({ ...editing, discountBadge: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Текст кнопки (CTA)</label>
                <input
                  className="input"
                  value={editing.ctaLabel}
                  onChange={(e) => setEditing({ ...editing, ctaLabel: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Действие кнопки</label>
                <select
                  className="select"
                  value={editing.ctaAction}
                  onChange={(e) => setEditing({ ...editing, ctaAction: e.target.value })}
                >
                  {SLIDER_CTA_ACTIONS.map((a) => (
                    <option key={a.id} value={a.id}>{a.label}</option>
                  ))}
                </select>
              </div>
              {editing.ctaAction === 'CATEGORY' && (
                <div className="field">
                  <label>Категория</label>
                  <select
                    className="select"
                    value={editing.ctaCategory}
                    onChange={(e) => setEditing({ ...editing, ctaCategory: e.target.value })}
                  >
                    {FURNITURE_CATEGORIES.map((c) => (
                      <option key={c.id} value={c.id}>{localizedLabel(c.label, state.lang)}</option>
                    ))}
                  </select>
                </div>
              )}
              {editing.ctaAction === 'PRODUCT' && (
                <div className="field">
                  <label>Товар для перехода</label>
                  <select
                    className="select"
                    value={editing.ctaProductId || ''}
                    onChange={(e) => {
                      const prod = state.products.find((p) => p.id === e.target.value);
                      setEditing({
                        ...editing,
                        ctaProductId: e.target.value,
                        ctaProductTitle: prod?.title || '',
                      });
                    }}
                  >
                    <option value="">Выберите товар...</option>
                    {state.products.map((p) => (
                      <option key={p.id} value={p.id}>{p.title}</option>
                    ))}
                  </select>
                </div>
              )}
              {editing.ctaAction === 'PROMO_CART' && (
                <div className="field">
                  <label>Промокод</label>
                  <input
                    className="input"
                    placeholder="Например, STYLE15"
                    value={editing.ctaPromoCode || ''}
                    onChange={(e) => setEditing({ ...editing, ctaPromoCode: e.target.value.toUpperCase() })}
                  />
                </div>
              )}
              {editing.ctaAction === 'EXTERNAL_URL' && (
                <div className="field">
                  <label>URL (https://...)</label>
                  <input
                    className="input"
                    placeholder="https://fashionstylee.duckdns.org"
                    value={editing.ctaExternalUrl}
                    onChange={(e) => setEditing({ ...editing, ctaExternalUrl: e.target.value })}
                  />
                </div>
              )}
              <div className="field">
                <label>Длительность (10–15 сек)</label>
                <input
                  className="input"
                  type="number"
                  min={10}
                  max={15}
                  value={editing.slideDurationSeconds}
                  onChange={(e) => setEditing({ ...editing, slideDurationSeconds: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Порядок показа</label>
                <input
                  className="input"
                  type="number"
                  min={0}
                  value={editing.sortOrder}
                  onChange={(e) => setEditing({ ...editing, sortOrder: e.target.value })}
                />
              </div>
            </div>

            <div className="field">
              <label>Описание</label>
              <textarea
                className="textarea"
                value={editing.descriptionText}
                onChange={(e) => setEditing({ ...editing, descriptionText: e.target.value })}
              />
            </div>

            <div className="row-between">
              <div className="row-gap">
                <label className="btn btn-outline btn-sm">
                  <Upload size={14} /> Загрузить баннер
                  <input type="file" accept="image/*" hidden onChange={handleImage} />
                </label>
                {editing.backgroundImageData && (
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    onClick={() => setEditing({ ...editing, backgroundImageData: '' })}
                  >
                    Убрать баннер
                  </button>
                )}
              </div>
              <label className="row-gap" style={{ cursor: 'pointer' }}>
                <input
                  type="checkbox"
                  checked={editing.published}
                  onChange={(e) => setEditing({ ...editing, published: e.target.checked })}
                />
                <span>Активен на главной</span>
              </label>
            </div>

            <div className="row-gap" style={{ justifyContent: 'flex-end' }}>
              <button type="button" className="btn btn-outline" onClick={() => setEditing(null)}>Отмена</button>
              <button type="submit" className="btn btn-accent" disabled={saving}>
                {saving ? 'Сохранение...' : 'Сохранить слайд'}
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="stack-md">
        {state.sliders.length === 0 ? (
          <div className="card" style={{ textAlign: 'center', padding: 36 }}>
            <p className="hint-text">Слайды ещё не созданы. Добавьте первый баннер — он появится на сайте и в мобильном приложении.</p>
          </div>
        ) : (
          state.sliders.map((slide) => (
            <div key={slide.id} className="card row-between" style={{ flexWrap: 'nowrap' }}>
              <img
                src={slide.backgroundImageData || APP_IMAGES[slide.imageKey] || APP_IMAGES.hero}
                alt={slide.headingText}
                style={{ width: 120, height: 76, objectFit: 'cover', borderRadius: 12 }}
              />
              <div style={{ flex: 1, minWidth: 0 }}>
                <div className="row-gap">
                  <strong>{slide.headingText}</strong>
                  <span className={`pill ${slide.published ? 'pill-success' : ''}`}>
                    {slide.published ? 'Опубликован' : 'Скрыт'}
                  </span>
                </div>
                <div className="hint-text">
                  {slide.ctaLabel} → {slide.ctaAction} · {slide.slideDurationSeconds || 12} сек
                </div>
              </div>
              <div className="row-gap">
                <button type="button" className="btn btn-outline btn-sm" onClick={() => setEditing({ ...slide })}>
                  <Pencil size={14} />
                </button>
                <button
                  type="button"
                  className="btn btn-outline btn-sm"
                  title="Опубликовать / скрыть"
                  onClick={() => saveSlider({ ...slide, published: slide.published === false })}
                >
                  {slide.published === false ? <Eye size={14} /> : <EyeOff size={14} />}
                </button>
                <button type="button" className="btn btn-danger btn-sm" onClick={() => deleteSlider(slide.id)}>
                  <Trash2 size={14} />
                </button>
              </div>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
