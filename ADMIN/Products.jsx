import React, { useMemo, useState } from 'react';
import { Plus, Pencil, Trash2, Eye, EyeOff, Upload, Palette } from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { FURNITURE_CATEGORIES, formatAmd } from '../src/shared/constants.js';
import { getProductImage } from '../src/shared/assets.js';
import { localizedLabel, useT } from '../src/shared/i18n.js';
import { compressImageToDataUri } from '../src/shared/firestoreAdapters.js';

const COLOR_PRESETS = [
  { name: 'Тёплый беж', colorHex: '#EAE4D8' },
  { name: 'Крем', colorHex: '#F7F1E5' },
  { name: 'Графит', colorHex: '#3A3E42' },
  { name: 'Чёрный матовый', colorHex: '#1C1D1F' },
  { name: 'Орех', colorHex: '#6F4E37' },
  { name: 'Терракота', colorHex: '#C85A32' },
  { name: 'Изумруд', colorHex: '#1F5F4A' },
  { name: 'Синий бархат', colorHex: '#25426B' },
];

const EMPTY_PRODUCT = {
  id: '',
  title: '',
  subtitle: '',
  article: '',
  category: 'LOUNGE_HALL',
  subCategory: '',
  priceRub: 120000,
  oldPriceRub: 0,
  stockCount: 10,
  widthCm: 160,
  depthCm: 80,
  heightCm: 80,
  frameMaterial: 'Массив дуба',
  upholsteryMaterial: 'Велюр',
  badge: '',
  imageKey: 'sofa',
  coverImageData: '',
  finishName: 'Тёплый беж',
  finishHex: '#EAE4D8',
  colorVariants: [{ id: 'color_0', name: 'Тёплый беж', colorHex: '#EAE4D8', coverImageData: '' }],
  pickupToday: true,
  deliveryDays: '1–3 дня',
  description: '',
  published: true,
};

export function AdminProducts() {
  const { state, saveProduct, deleteProduct, showToast } = useStore();
  const t = useT(state.lang);
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState(null);
  const [saving, setSaving] = useState(false);

  const [newColorName, setNewColorName] = useState('');
  const [newColorHex, setNewColorHex] = useState('#C85A32');

  const list = useMemo(() => {
    const q = search.trim().toLowerCase();
    return state.products.filter((p) => {
      if (!q) return true;
      return (
        p.title.toLowerCase().includes(q) ||
        (p.article || '').toLowerCase().includes(q) ||
        p.category.toLowerCase().includes(q)
      );
    });
  }, [state.products, search]);

  const openCreate = () => {
    setNewColorName('');
    setNewColorHex('#C85A32');
    setEditing({
      ...EMPTY_PRODUCT,
      colorVariants: [{ id: 'color_0', name: 'Тёплый беж', colorHex: '#EAE4D8', coverImageData: '' }],
    });
  };

  const openEdit = (product) => {
    setNewColorName('');
    setNewColorHex('#C85A32');
    const existingVariants =
      Array.isArray(product.colorVariants) && product.colorVariants.length > 0
        ? product.colorVariants.map((v, idx) => ({
            id: v.id || `color_${idx}`,
            name: v.name || '',
            colorHex: v.colorHex || '#EAE4D8',
            coverImageData: v.coverImageData || '',
          }))
        : [
            {
              id: 'color_0',
              name: product.finishName || 'Тёплый беж',
              colorHex: product.finishHex || '#EAE4D8',
              coverImageData: '',
            },
          ];
    setEditing({ ...product, colorVariants: existingVariants });
  };

  const handleImagePick = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 10_000_000) {
      showToast('Выберите изображение до 10 МБ', 'warning');
      return;
    }
    try {
      const compressed = await compressImageToDataUri(file, 960, 205000);
      setEditing((prev) => ({ ...prev, coverImageData: compressed, mediaCount: 1 }));
      showToast('Фото подготовлено для загрузки в Firebase', 'info');
    } catch (err) {
      showToast(err?.message || 'Не удалось обработать изображение', 'error');
    }
  };

  const handleVariantPhoto = async (idx, e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (file.size > 10_000_000) {
      showToast('Выберите изображение до 10 МБ', 'warning');
      return;
    }
    try {
      const compressed = await compressImageToDataUri(file, 640, 72000);
      setEditing((prev) => {
        const next = [...(prev.colorVariants || [])];
        next[idx] = { ...next[idx], coverImageData: compressed };
        return { ...prev, colorVariants: next };
      });
      showToast('Фото для цвета добавлено', 'info');
    } catch (err) {
      showToast(err?.message || 'Не удалось обработать фото цвета', 'error');
    }
  };

  const addColorVariant = (name, colorHex) => {
    const cleanName = String(name || '').trim().slice(0, 60);
    if (!cleanName) {
      showToast('Введите название цвета', 'warning');
      return;
    }
    setEditing((prev) => {
      const current = Array.isArray(prev.colorVariants) ? prev.colorVariants : [];
      if (current.length >= 20) {
        showToast('Максимум 20 цветов на один товар', 'warning');
        return prev;
      }
      if (current.some((c) => c.name.toLowerCase() === cleanName.toLowerCase())) {
        showToast('Такой цвет уже добавлен', 'info');
        return prev;
      }
      const next = [
        ...current,
        {
          id: `color_${Date.now().toString(36).slice(-6)}`,
          name: cleanName,
          colorHex: colorHex || '#EAE4D8',
          coverImageData: '',
        },
      ];
      return {
        ...prev,
        colorVariants: next,
        finishName: prev.finishName || cleanName,
        finishHex: prev.finishHex || colorHex,
      };
    });
    setNewColorName('');
  };

  const updateColorVariant = (idx, patch) => {
    setEditing((prev) => {
      const next = [...(prev.colorVariants || [])];
      next[idx] = { ...next[idx], ...patch };
      return {
        ...prev,
        colorVariants: next,
        ...(idx === 0 && patch.name !== undefined ? { finishName: patch.name } : {}),
        ...(idx === 0 && patch.colorHex !== undefined ? { finishHex: patch.colorHex, finishHexInt: undefined } : {}),
      };
    });
  };

  const removeColorVariant = (idx) => {
    setEditing((prev) => {
      const next = (prev.colorVariants || []).filter((_, i) => i !== idx);
      return {
        ...prev,
        colorVariants: next,
        finishName: next[0]?.name || prev.finishName,
        finishHex: next[0]?.colorHex || prev.finishHex,
      };
    });
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (!editing.title.trim()) {
      showToast('Введите название товара', 'error');
      return;
    }
    setSaving(true);
    const cleanedVariants = (editing.colorVariants || []).filter((v) => v && String(v.name || '').trim());
    const primary = cleanedVariants[0];
    const ok = await saveProduct({
      ...editing,
      finishName: primary?.name || editing.finishName || 'Тёплый беж',
      finishHex: primary?.colorHex || editing.finishHex || '#EAE4D8',
      finishHexInt: undefined,
      colorVariants: cleanedVariants,
      priceRub: Number(editing.priceRub || 0),
      oldPriceRub: Number(editing.oldPriceRub || 0),
      stockCount: Number(editing.stockCount || 0),
      widthCm: Number(editing.widthCm || 100),
      depthCm: Number(editing.depthCm || 80),
      heightCm: Number(editing.heightCm || 75),
    });
    setSaving(false);
    if (ok) setEditing(null);
  };

  return (
    <div className="page">
      <div className="page-header">
        <div>
          <div className="page-kicker">{t('admProdKicker')}</div>
          <h1 className="page-title">{t('admProdTitle')}</h1>
        </div>
        <button type="button" className="btn btn-accent" onClick={openCreate}>
          <Plus size={16} /> {t('admProdAdd')}
        </button>
      </div>

      <div className="card">
        <input
          type="search"
          className="input"
          placeholder={t('admProdSearch')}
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {editing && (
        <div className="modal-backdrop" onClick={() => setEditing(null)}>
          <form className="modal-card stack-md" style={{ maxWidth: 760 }} onSubmit={handleSave} onClick={(e) => e.stopPropagation()}>
            <h2 style={{ fontSize: 28 }}>{editing.id ? t('admProdEditTitle') : t('admProdNewTitle')}</h2>
            <div className="grid-2">
              <div className="field">
                <label>{t('admProdName')}</label>
                <input
                  className="input"
                  required
                  value={editing.title}
                  onChange={(e) => setEditing({ ...editing, title: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('admProdSku')}</label>
                <input
                  className="input"
                  placeholder="SM-SOFA-104"
                  value={editing.article}
                  onChange={(e) => setEditing({ ...editing, article: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('pdCategoryLabel')}</label>
                <select
                  className="select"
                  value={editing.category}
                  onChange={(e) => setEditing({ ...editing, category: e.target.value })}
                >
                  {FURNITURE_CATEGORIES.map((c) => (
                    <option key={c.id} value={c.id}>
                      {localizedLabel(c.label, state.lang)}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>{t('pdSubcategoryLabel')}</label>
                <input
                  className="input"
                  value={editing.subCategory}
                  onChange={(e) => setEditing({ ...editing, subCategory: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('admProdPrice')}</label>
                <input
                  className="input"
                  type="number"
                  min={1}
                  required
                  value={editing.priceRub}
                  onChange={(e) => setEditing({ ...editing, priceRub: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('admProdOldPrice')}</label>
                <input
                  className="input"
                  type="number"
                  min={0}
                  value={editing.oldPriceRub}
                  onChange={(e) => setEditing({ ...editing, oldPriceRub: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('admProdStock')}</label>
                <input
                  className="input"
                  type="number"
                  min={0}
                  value={editing.stockCount}
                  onChange={(e) => setEditing({ ...editing, stockCount: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('admProdBadge')}</label>
                <input
                  className="input"
                  value={editing.badge}
                  onChange={(e) => setEditing({ ...editing, badge: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('admProdWidth')}</label>
                <input
                  className="input"
                  type="number"
                  min={1}
                  max={2000}
                  value={editing.widthCm}
                  onChange={(e) => setEditing({ ...editing, widthCm: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('admProdDepth')}</label>
                <input
                  className="input"
                  type="number"
                  min={1}
                  max={2000}
                  value={editing.depthCm}
                  onChange={(e) => setEditing({ ...editing, depthCm: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('admProdHeight')}</label>
                <input
                  className="input"
                  type="number"
                  min={1}
                  max={2000}
                  value={editing.heightCm}
                  onChange={(e) => setEditing({ ...editing, heightCm: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('pdDeliveryLabel')}</label>
                <input
                  className="input"
                  value={editing.deliveryDays || ''}
                  onChange={(e) => setEditing({ ...editing, deliveryDays: e.target.value })}
                  placeholder={t('pdDefaultDelivery')}
                />
              </div>
              <div className="field">
                <label>{t('pdFrameLabel')}</label>
                <input
                  className="input"
                  value={editing.frameMaterial || ''}
                  onChange={(e) => setEditing({ ...editing, frameMaterial: e.target.value })}
                />
              </div>
              <div className="field">
                <label>{t('pdUpholsteryLabel')}</label>
                <input
                  className="input"
                  value={editing.upholsteryMaterial || ''}
                  onChange={(e) => setEditing({ ...editing, upholsteryMaterial: e.target.value })}
                />
              </div>
            </div>

            {/* Color Variants Builder */}
            <div className="card-muted stack-sm">
              <div className="row-between">
                <div className="row-gap">
                  <Palette size={17} style={{ color: 'var(--accent)' }} />
                  <strong>{t('admProdColorsTitle')} ({(editing.colorVariants || []).length}/20)</strong>
                </div>
                <span className="hint-text">{t('admProdColorsSync')}</span>
              </div>

              <div className="chips">
                {COLOR_PRESETS.map((preset) => (
                  <button
                    key={preset.name}
                    type="button"
                    className="chip"
                    style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}
                    onClick={() => addColorVariant(preset.name, preset.colorHex)}
                  >
                    <span
                      className="card-swatch-dot"
                      style={{ background: preset.colorHex, width: 12, height: 12 }}
                    />
                    {preset.name}
                  </button>
                ))}
              </div>

              <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                <input
                  type="color"
                  value={newColorHex}
                  onChange={(e) => setNewColorHex(e.target.value)}
                  style={{ width: 44, height: 40, padding: 2, borderRadius: 10, border: '1px solid var(--border)', background: 'var(--bg)', cursor: 'pointer', flexShrink: 0 }}
                />
                <input
                  className="input"
                  placeholder={t('admProdColorPh')}
                  value={newColorName}
                  onChange={(e) => setNewColorName(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') {
                      e.preventDefault();
                      addColorVariant(newColorName, newColorHex);
                    }
                  }}
                />
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  style={{ flexShrink: 0 }}
                  onClick={() => addColorVariant(newColorName, newColorHex)}
                >
                  <Plus size={14} /> {t('admProdColorAdd')}
                </button>
              </div>

              {(editing.colorVariants || []).length > 0 && (
                <div className="stack-sm">
                  {(editing.colorVariants || []).map((variant, idx) => (
                    <div key={variant.id || idx} className="variant-editor-row">
                      <input
                        type="color"
                        value={variant.colorHex || '#EAE4D8'}
                        onChange={(e) => updateColorVariant(idx, { colorHex: e.target.value })}
                        style={{ width: 38, height: 34, padding: 2, borderRadius: 8, border: '1px solid var(--border)', background: 'var(--surface)', cursor: 'pointer', flexShrink: 0 }}
                      />
                      <input
                        className="input"
                        style={{ flex: 1, minWidth: 120 }}
                        value={variant.name}
                        placeholder="Название цвета"
                        onChange={(e) => updateColorVariant(idx, { name: e.target.value })}
                      />
                      {variant.coverImageData ? (
                        <img
                          src={variant.coverImageData}
                          alt={variant.name}
                          style={{ width: 38, height: 34, borderRadius: 8, objectFit: 'cover', border: '1px solid var(--border)', flexShrink: 0 }}
                        />
                      ) : null}
                      <label className="btn btn-outline btn-sm" style={{ flexShrink: 0 }} title="Фото для этого цвета">
                        <Upload size={13} />
                        <span>{variant.coverImageData ? t('admProdReplace') : t('admProdPhoto')}</span>
                        <input type="file" accept="image/*" hidden onChange={(e) => handleVariantPhoto(idx, e)} />
                      </label>
                      {variant.coverImageData && (
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          style={{ flexShrink: 0 }}
                          onClick={() => updateColorVariant(idx, { coverImageData: '' })}
                          title="Убрать фото цвета"
                        >
                          ×
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn btn-danger btn-sm"
                        style={{ flexShrink: 0 }}
                        onClick={() => removeColorVariant(idx)}
                        aria-label="Удалить цвет"
                      >
                        <Trash2 size={13} />
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="field">
              <label>{t('admProdSubtitle')}</label>
              <input
                className="input"
                value={editing.subtitle}
                onChange={(e) => setEditing({ ...editing, subtitle: e.target.value })}
              />
            </div>

            <div className="field">
              <label>{t('pdDescription')}</label>
              <textarea
                className="textarea"
                value={editing.description}
                onChange={(e) => setEditing({ ...editing, description: e.target.value })}
              />
            </div>

            <div className="product-preview-box">
              <img
                src={getProductImage(editing)}
                alt={editing.title || ''}
                style={{ width: 88, height: 70, objectFit: 'cover', borderRadius: 10, border: '1px solid var(--border)' }}
              />
              <div className="stack-sm" style={{ gap: 6, flex: 1 }}>
                <div className="hint-text">
                  {editing.coverImageData ? t('admProdPhotoUploaded') : t('admProdPhotoDefault')}
                </div>
                <div className="row-gap">
                  <label className="btn btn-outline btn-sm">
                    <Upload size={14} /> {t('admProdUploadPhoto')}
                    <input type="file" accept="image/*" hidden onChange={handleImagePick} />
                  </label>
                  {editing.coverImageData && (
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      onClick={() => setEditing({ ...editing, coverImageData: '', mediaCount: 0 })}
                    >
                      {t('admProdRemovePhoto')}
                    </button>
                  )}
                </div>
              </div>
            </div>

            <div className="row-between">
              <label className="row-gap" style={{ cursor: 'pointer' }}>
                <input
                  type="checkbox"
                  checked={editing.pickupToday}
                  onChange={(e) => setEditing({ ...editing, pickupToday: e.target.checked })}
                />
                <span>{t('pickupToday')}</span>
              </label>
              <label className="row-gap" style={{ cursor: 'pointer' }}>
                <input
                  type="checkbox"
                  checked={editing.published}
                  onChange={(e) => setEditing({ ...editing, published: e.target.checked })}
                />
                <span>{t('admProdPublishedCheck')}</span>
              </label>
            </div>

            <div className="row-gap" style={{ justifyContent: 'flex-end' }}>
              <button type="button" className="btn btn-outline" onClick={() => setEditing(null)}>
                {t('cancel')}
              </button>
              <button type="submit" className="btn btn-accent" disabled={saving}>
                {saving ? t('pleaseWait') : t('admProdSave')}
              </button>
            </div>
          </form>
        </div>
      )}

      {list.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 36 }}>
          <p className="hint-text">{t('admProdEmpty')}</p>
        </div>
      ) : (
        <div className="grid-products">
          {list.map((product) => {
            const variants = Array.isArray(product.colorVariants) ? product.colorVariants : [];
            return (
              <article key={product.id} className="product-card">
                <div className="product-media">
                  <img src={getProductImage(product)} alt={product.title} />
                  <span className="product-badge">
                    {product.published === false ? t('hiddenLabel') : t('onSaleLabel')}
                  </span>
                </div>
                <div className="product-body">
                  <div className="product-title">{product.title}</div>
                  <div className="product-sub">
                    {product.article || '—'} · {t('admProdStockShort')}: {product.stockCount ?? 0} {t('itemsUnit')}
                  </div>
                  {variants.length > 0 && (
                    <div className="card-swatches">
                      {variants.slice(0, 6).map((v) => (
                        <span
                          key={v.id || v.name}
                          className="card-swatch-dot"
                          title={v.name}
                          style={{ background: v.colorHex || '#EAE4D8' }}
                        />
                      ))}
                      <span className="hint-text" style={{ fontSize: 11 }}>{variants.length} {t('colorsShort')}</span>
                    </div>
                  )}
                  <div className="price-row">
                    <span className="price-now">{formatAmd(product.priceRub)}</span>
                    {Number(product.oldPriceRub) > Number(product.priceRub) && (
                      <span className="price-old">{formatAmd(product.oldPriceRub)}</span>
                    )}
                  </div>
                  <div className="row-gap">
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      style={{ flex: 1 }}
                      onClick={() => openEdit(product)}
                    >
                      <Pencil size={14} /> {t('edit')}
                    </button>
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      title="Опубликовать / скрыть"
                      onClick={() => saveProduct({ ...product, published: product.published === false })}
                    >
                      {product.published === false ? <Eye size={14} /> : <EyeOff size={14} />}
                    </button>
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      onClick={() => deleteProduct(product.id)}
                    >
                      <Trash2 size={14} />
                    </button>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
}
