const SAFE_PROTOCOLS = new Set(['https:', 'http:', 'tel:', 'mailto:', 'viber:']);

export function sanitizeExternalHref(rawUrl) {
  const value = String(rawUrl || '').trim();
  if (!value) return '';
  try {
    const parsed = new URL(value);
    return SAFE_PROTOCOLS.has(parsed.protocol) ? value : '';
  } catch {
    return '';
  }
}

function normalizeHandleUrl(raw, baseUrl, stripAt = true) {
  const clean = String(raw || '').trim();
  if (!clean) return '';
  if (/^https?:\/\//i.test(clean)) return sanitizeExternalHref(clean);
  if (/^(www\.)?[a-z0-9-]+\.[a-z]{2,}\//i.test(clean)) {
    return sanitizeExternalHref(`https://${clean.replace(/^www\./i, '')}`);
  }
  const handle = stripAt ? clean.replace(/^@+/, '') : clean;
  return sanitizeExternalHref(`${baseUrl}${handle}`);
}

function normalizeDigits(raw) {
  return String(raw || '').replace(/[^\d+]/g, '');
}

export const SOCIAL_PLATFORMS = [
  {
    key: 'telegram',
    label: 'Telegram',
    color: '#229ED9',
    placeholder: '@stilmody или https://t.me/stilmody',
    buildHref: (raw) => normalizeHandleUrl(raw, 'https://t.me/'),
    external: true,
  },
  {
    key: 'whatsapp',
    label: 'WhatsApp',
    color: '#25D366',
    placeholder: '+37499000000 или https://wa.me/37499000000',
    buildHref: (raw) => {
      const clean = String(raw || '').trim();
      if (!clean) return '';
      if (/^https?:\/\//i.test(clean)) return sanitizeExternalHref(clean);
      const digits = clean.replace(/\D/g, '');
      return digits ? sanitizeExternalHref(`https://wa.me/${digits}`) : '';
    },
    external: true,
  },
  {
    key: 'viber',
    label: 'Viber',
    color: '#7360F2',
    placeholder: '+37499000000 или viber://chat?number=...',
    buildHref: (raw) => {
      const clean = String(raw || '').trim();
      if (!clean) return '';
      if (/^viber:\/\//i.test(clean) || /^https?:\/\//i.test(clean)) {
        return sanitizeExternalHref(clean);
      }
      const phone = normalizeDigits(clean);
      return phone ? `viber://chat?number=${encodeURIComponent(phone)}` : '';
    },
    external: false,
  },
  {
    key: 'facebook',
    label: 'Facebook',
    color: '#1877F2',
    placeholder: 'https://facebook.com/stilmody',
    buildHref: (raw) => normalizeHandleUrl(raw, 'https://facebook.com/'),
    external: true,
  },
  {
    key: 'instagram',
    label: 'Instagram',
    color: '#E4405F',
    placeholder: '@stilmody или https://instagram.com/stilmody',
    buildHref: (raw) => normalizeHandleUrl(raw, 'https://instagram.com/'),
    external: true,
  },
  {
    key: 'pinterest',
    label: 'Pinterest',
    color: '#E60023',
    placeholder: 'https://pinterest.com/stilmody',
    buildHref: (raw) => normalizeHandleUrl(raw, 'https://pinterest.com/'),
    external: true,
  },
  {
    key: 'youtube',
    label: 'YouTube',
    color: '#FF0000',
    placeholder: '@stilmody или https://youtube.com/@stilmody',
    buildHref: (raw) => normalizeHandleUrl(raw, 'https://youtube.com/', false),
    external: true,
  },
  {
    key: 'linkedin',
    label: 'LinkedIn',
    color: '#0A66C2',
    placeholder: 'https://linkedin.com/company/stilmody',
    buildHref: (raw) => normalizeHandleUrl(raw, 'https://linkedin.com/in/'),
    external: true,
  },
  {
    key: 'tiktok',
    label: 'TikTok',
    color: '#111111',
    placeholder: '@stilmody или https://tiktok.com/@stilmody',
    buildHref: (raw) => {
      const clean = String(raw || '').trim();
      if (!clean) return '';
      if (/^https?:\/\//i.test(clean)) return sanitizeExternalHref(clean);
      const handle = clean.replace(/^@+/, '');
      return sanitizeExternalHref(`https://www.tiktok.com/@${handle}`);
    },
    external: true,
  },
];

export function buildPhoneHref(phone) {
  const digits = normalizeDigits(phone);
  return digits ? `tel:${digits}` : '';
}

export function buildEmailHref(email) {
  const clean = String(email || '').trim();
  return clean && clean.includes('@') ? `mailto:${clean}` : '';
}
