import React, { useMemo, useState } from 'react';
import { Plus, Pencil, Trash2, Eye, EyeOff, Upload } from 'lucide-react';
import { useStore } from '../src/shared/store.js';
import { FURNITURE_CATEGORIES, formatAmd } from '../src/shared/constants.js';
import { getProductImage } from '../src/shared/assets.js';
import { localizedLabel } from '../src/shared/i18n.js';
import { compressImageToDataUri } from '../src/shared/firestoreAdapters.js';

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
  pickupToday: true,
  deliveryDays: '1–3 дня',
  description: '',
  published: true,
};

export function AdminProducts() {
  const { state, saveProduct, deleteProduct, showToast } = useStore();
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState(null);
  const [saving, setSaving] = useState(false);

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

  const handleSave = async (e) => {
    e.preventDefault();
    if (!editing.title.trim()) {
      showToast('Введите название товара', 'error');
      return;
    }
    setSaving(true);
    const ok = await saveProduct({
      ...editing,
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
          <div className="page-kicker">ADMIN · Главная</div>
          <h1 className="page-title">Управление товарами</h1>
        </div>
        <button type="button" className="btn btn-accent" onClick={() => setEditing({ ...EMPTY_PRODUCT })}>
          <Plus size={16} /> Добавить товар
        </button>
      </div>

      <div className="card">
        <input
          type="search"
          className="input"
          placeholder="Поиск по названию, артикулу или категории..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      {editing && (
        <div className="modal-backdrop" onClick={() => setEditing(null)}>
          <form className="modal-card stack-md" onSubmit={handleSave} onClick={(e) => e.stopPropagation()}>
            <h2 style={{ fontSize: 28 }}>{editing.id ? 'Редактировать товар' : 'Новый товар'}</h2>
            <div className="grid-2">
              <div className="field">
                <label>Название *</label>
                <input
                  className="input"
                  required
                  value={editing.title}
                  onChange={(e) => setEditing({ ...editing, title: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Артикул</label>
                <input
                  className="input"
                  value={editing.article}
                  onChange={(e) => setEditing({ ...editing, article: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Категория</label>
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
                <label>Подкатегория</label>
                <input
                  className="input"
                  value={editing.subCategory}
                  onChange={(e) => setEditing({ ...editing, subCategory: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Цена (֏) *</label>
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
                <label>Старая цена (֏)</label>
                <input
                  className="input"
                  type="number"
                  min={0}
                  value={editing.oldPriceRub}
                  onChange={(e) => setEditing({ ...editing, oldPriceRub: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Остаток на складе (шт.)</label>
                <input
                  className="input"
                  type="number"
                  min={0}
                  value={editing.stockCount}
                  onChange={(e) => setEditing({ ...editing, stockCount: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Бейдж (например, Хит / −15%)</label>
                <input
                  className="input"
                  value={editing.badge}
                  onChange={(e) => setEditing({ ...editing, badge: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Ширина (см)</label>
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
                <label>Глубина (см)</label>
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
                <label>Высота (см)</label>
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
                <label>Срок доставки</label>
                <input
                  className="input"
                  value={editing.deliveryDays || ''}
                  onChange={(e) => setEditing({ ...editing, deliveryDays: e.target.value })}
                  placeholder="1–3 дня"
                />
              </div>
              <div className="field">
                <label>Материал каркаса</label>
                <input
                  className="input"
                  value={editing.frameMaterial || ''}
                  onChange={(e) => setEditing({ ...editing, frameMaterial: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Обивка / покрытие</label>
                <input
                  className="input"
                  value={editing.upholsteryMaterial || ''}
                  onChange={(e) => setEditing({ ...editing, upholsteryMaterial: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Название оттенка / отделки</label>
                <input
                  className="input"
                  value={editing.finishName || ''}
                  onChange={(e) => setEditing({ ...editing, finishName: e.target.value })}
                />
              </div>
              <div className="field">
                <label>Цвет отделки (HEX)</label>
                <div className="row-gap" style={{ flexWrap: 'nowrap' }}>
                  <input
                    type="color"
                    value={editing.finishHex || '#EAE4D8'}
                    onChange={(e) => setEditing({ ...editing, finishHex: e.target.value, finishHexInt: undefined })}
                    style={{ width: 44, height: 38, padding: 2, borderRadius: 8, border: '1px solid var(--border)', background: 'var(--bg)', cursor: 'pointer' }}
                  />
                  <input
                    className="input"
                    value={editing.finishHex || '#EAE4D8'}
                    onChange={(e) => setEditing({ ...editing, finishHex: e.target.value, finishHexInt: undefined })}
                  />
                </div>
              </div>
            </div>

            <div className="field">
              <label>Краткий подзаголовок</label>
              <input
                className="input"
                value={editing.subtitle}
                onChange={(e) => setEditing({ ...editing, subtitle: e.target.value })}
              />
            </div>

            <div className="field">
              <label>Описание</label>
              <textarea
                className="textarea"
                value={editing.description}
                onChange={(e) => setEditing({ ...editing, description: e.target.value })}
              />
            </div>

            <div className="product-preview-box">
              <img
                src={getProductImage(editing)}
                alt="Предпросмотр товара"
                style={{ width: 88, height: 70, objectFit: 'cover', borderRadius: 10, border: '1px solid var(--border)' }}
              />
              <div className="stack-sm" style={{ gap: 6, flex: 1 }}>
                <div className="hint-text">
                  {editing.coverImageData ? 'Загружено пользовательское фото (сжато под лимит Firebase).' : 'Используется изображение по умолчанию для категории.'}
                </div>
                <div className="row-gap">
                  <label className="btn btn-outline btn-sm">
                    <Upload size={14} /> Загрузить фото
                    <input type="file" accept="image/*" hidden onChange={handleImagePick} />
                  </label>
                  {editing.coverImageData && (
                    <button
                      type="button"
                      className="btn btn-danger btn-sm"
                      onClick={() => setEditing({ ...editing, coverImageData: '', mediaCount: 0 })}
                    >
                      Убрать фото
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
                <span>Самовывоз сегодня</span>
              </label>
              <label className="row-gap" style={{ cursor: 'pointer' }}>
                <input
                  type="checkbox"
                  checked={editing.published}
                  onChange={(e) => setEditing({ ...editing, published: e.target.checked })}
                />
                <span>Опубликован (виден на сайте и в APK)</span>
              </label>
            </div>

            <div className="row-gap" style={{ justifyContent: 'flex-end' }}>
              <button type="button" className="btn btn-outline" onClick={() => setEditing(null)}>
                Отмена
              </button>
              <button type="submit" className="btn btn-accent" disabled={saving}>
                {saving ? 'Сохранение...' : 'Сохранить товар'}
              </button>
            </div>
          </form>
        </div>
      )}

      {list.length === 0 ? (
        <div className="card" style={{ textAlign: 'center', padding: 36 }}>
          <p className="hint-text">Товаров пока нет. Нажмите «Добавить товар», чтобы опубликовать позицию сразу на сайте и в приложении.</p>
        </div>
      ) : (
        <div className="grid-products">
          {list.map((product) => (
            <article key={product.id} className="product-card">
              <div className="product-media">
                <img src={getProductImage(product)} alt={product.title} />
                <span className="product-badge">
                  {product.published === false ? 'Скрыт' : 'В продаже'}
                </span>
              </div>
              <div className="product-body">
                <div className="product-title">{product.title}</div>
                <div className="product-sub">
                  {product.article || '—'} · Остаток: {product.stockCount ?? 0} шт.
                </div>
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
                    onClick={() => setEditing({ ...product })}
                  >
                    <Pencil size={14} /> Изменить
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
          ))}
        </div>
      )}
    </div>
  );
}
