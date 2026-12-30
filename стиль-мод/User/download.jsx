import React, { useEffect, useId, useMemo, useRef, useState } from 'react';
import './css/styles.css';
import ru from './js/i18next/ru.js';
import hy from './js/i18next/hy.js';
import en from './js/i18next/en.js';
import { useStore } from '../src/shared/store.js';
import { APP_IMAGES } from '../src/shared/assets.js';
import { SOCIAL_PLATFORMS, buildEmailHref, buildPhoneHref } from '../src/shared/socialLinks.js';
import downloadBg from './images/download_bg.jpg';

const TRANSLATIONS = { ru, hy, en };
const DEFAULT_LANG = 'ru';

const INSTALLER_FILES = [
  {
    key: 'android_user',
    platform: 'android',
    href: `./apk/${encodeURIComponent('Стиль-Мода.apk')}`,
    displayPath: 'стиль-мод/apk/Стиль-Мода.apk',
    downloadName: 'Стиль-Мода.apk',
  },
  {
    key: 'android_admin',
    platform: 'android',
    href: `./apk/${encodeURIComponent('ADMIN-стиль-мода.apk')}`,
    displayPath: 'стиль-мод/apk/ADMIN-стиль-мода.apk',
    downloadName: 'ADMIN-стиль-мода.apk',
  },
  {
    key: 'ios_user',
    platform: 'ios',
    href: `./iOS/${encodeURIComponent('стиль-мода.IPA')}`,
    displayPath: 'стиль-мод/iOS/стиль-мода.IPA',
    downloadName: 'стиль-мода.IPA',
  },
  {
    key: 'ios_admin',
    platform: 'ios',
    href: `./iOS/${encodeURIComponent('ADMIN-стиль-мод.IPA')}`,
    displayPath: 'стиль-мод/iOS/ADMIN-стиль-мод.IPA',
    downloadName: 'ADMIN-стиль-мод.IPA',
  },
];

function formatFileSize(bytes) {
  const num = Number(bytes || 0);
  if (!Number.isFinite(num) || num <= 0) return '';
  if (num < 1024 * 1024) return `${Math.max(1, Math.round(num / 1024))} KB`;
  return `${(num / (1024 * 1024)).toFixed(1)} MB`;
}

function Typewriter({ text = '', speed = 36, delay = 0 }) {
  const [output, setOutput] = useState('');

  useEffect(() => {
    let index = 0;
    let cancelled = false;
    let timer;
    setOutput('');
    const tick = () => {
      if (cancelled) return;
      index += 1;
      setOutput(text.slice(0, index));
      if (index < text.length) {
        timer = window.setTimeout(tick, speed);
      }
    };
    timer = window.setTimeout(tick, delay);
    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [text, speed, delay]);

  return <span>{output}</span>;
}

function AndroidIcon() {
  return (
    <svg viewBox="0 0 512 512" width="100%" height="100%" aria-hidden="true">
      <path
        fill="#00D2FF"
        d="M48.5 34.8c-6.1 6.4-9.8 16.4-9.8 29.2v384c0 12.8 3.7 22.8 9.8 29.2l1.6 1.5L265.2 263.6v-15.2L50.1 33.3l-1.6 1.5z"
      />
      <path
        fill="#00E676"
        d="M337.1 335.5l-71.9-71.9v-15.2l71.9-71.9 1.6.9 85.2 48.4c24.3 13.8 24.3 36.5 0 50.3l-85.2 48.4-1.6 1z"
      />
      <path
        fill="#FF3A44"
        d="M338.7 334.5L265.2 261 48.5 477.7c8 8.5 21.3 9.5 36.1 1.1l254.1-144.3z"
      />
      <path
        fill="#FFD600"
        d="M338.7 177.5L84.6 33.2C69.8 24.8 56.5 25.8 48.5 34.3L265.2 251l73.5-73.5z"
      />
    </svg>
  );
}

function AppStoreIcon() {
  return (
    <svg viewBox="0 0 384 512" width="100%" height="100%" fill="currentColor" aria-hidden="true">
      <path d="M318.7 268.7c-.2-36.7 16.4-64.4 50-84.8-18.8-26.9-47.2-41.7-84.7-44.6-35.5-2.8-74.3 20.7-88.5 20.7-15 0-49.4-19.7-76.4-19.7C63.3 141.2 4 184.8 4 273.5q0 39.3 14.4 81.2c12.8 36.7 59 126.7 107.2 125.2 25.2-.6 43-17.9 75.8-17.9 31.8 0 48.3 17.9 76.4 17.9 48.6-.7 90.4-82.5 102.6-119.3-65.2-30.7-61.7-90-61.7-91.9zm-56.6-164.2c27.3-32.4 24.8-61.9 24-72.5-24.1 1.4-52 16.4-67.9 34.9-17.5 19.8-27.8 44.3-25.6 71.9 26.1 2 49.9-11.4 69.5-34.3z" />
    </svg>
  );
}

function WindowsIcon() {
  const gradientId = useId();
  return (
    <svg viewBox="0 0 512 512" width="100%" height="100%" aria-hidden="true">
      <defs>
        <linearGradient id={gradientId} x1="0%" y1="0%" x2="100%" y2="100%">
          <stop offset="0%" stopColor="#00a4ef" />
          <stop offset="100%" stopColor="#0062cc" />
        </linearGradient>
      </defs>
      <rect x="48" y="48" width="194" height="194" rx="18" fill={`url(#${gradientId})`} />
      <rect x="270" y="48" width="194" height="194" rx="18" fill={`url(#${gradientId})`} />
      <rect x="48" y="270" width="194" height="194" rx="18" fill={`url(#${gradientId})`} />
      <rect x="270" y="270" width="194" height="194" rx="18" fill={`url(#${gradientId})`} />
    </svg>
  );
}

function SlideIcon({ platform }) {
  if (platform === 'android') return <AndroidIcon />;
  if (platform === 'ios') return <AppStoreIcon />;
  return <WindowsIcon />;
}

function HeroSlider({ t }) {
  const slides = useMemo(
    () => [
      {
        key: 'android-1',
        href: '#Android',
        platform: 'android',
        title: 'Android APK',
        titleClass: 'gp-title',
        badge: t('badge_android'),
        badgeClass: 'badge-android',
      },
      {
        key: 'ios',
        href: '#iOS',
        platform: 'ios',
        title: 'iOS IPA',
        titleClass: 'store-title',
        badge: t('badge_ios'),
        badgeClass: 'badge-ios',
      },
      {
        key: 'desktop',
        href: '#desktop',
        platform: 'desktop',
        title: 'Web / Desktop',
        titleClass: 'win-title',
        badge: t('badge_desktop'),
        badgeClass: 'badge-desktop',
      },
      {
        key: 'android-loop',
        href: '#Android',
        platform: 'android',
        title: 'Android APK',
        titleClass: 'gp-title',
        badge: t('badge_android'),
        badgeClass: 'badge-android',
      },
    ],
    [t]
  );

  return (
    <section className="slider-bar reveal" aria-label={t('hero_aria')}>
      <div>
        <span className="hero-eyebrow">{t('hero_eyebrow')}</span>
        <h1 className="hero-about-title">
          <Typewriter text={t('hero_title')} speed={38} delay={80} />
        </h1>
        <p className="hero-about-desc">
          <Typewriter text={t('hero_desc')} speed={16} delay={360} />
        </p>
      </div>

      <div className="slider-container">
        <span className="download-effect">{t('slider_download')}</span>
        <div className="slider-viewport">
          <ul className="slider-list-animation">
            {slides.map((slide) => (
              <li key={slide.key}>
                <a href={slide.href}>
                  <div className="platform-card">
                    <div className="icon-wrapper">
                      <SlideIcon platform={slide.platform} />
                    </div>
                    <div className="text-block">
                      <span className={slide.titleClass}>{slide.title}</span>
                      <span className={`steelmod-badge ${slide.badgeClass}`}>{slide.badge}</span>
                    </div>
                  </div>
                </a>
              </li>
            ))}
          </ul>
        </div>
      </div>
    </section>
  );
}

function useInstallerAvailability() {
  const [availability, setAvailability] = useState({});

  useEffect(() => {
    let cancelled = false;

    async function probeViaHead() {
      const entries = await Promise.all(
        INSTALLER_FILES.map(async (item) => {
          try {
            const res = await fetch(item.href, { method: 'HEAD' });
            const contentType = String(res.headers.get('content-type') || '').toLowerCase();
            // Reject SPA HTML fallback responses
            const isHtmlFallback = contentType.includes('text/html');
            const sizeBytes = Number(res.headers.get('content-length') || 0);
            if (res.ok && !isHtmlFallback) {
              return [item.key, { exists: true, confirmedMissing: false, sizeBytes }];
            }
            if (res.status === 404 || res.status === 410 || isHtmlFallback) {
              return [item.key, { exists: false, confirmedMissing: true, sizeBytes: 0 }];
            }
            // Servers that return 405/403 on HEAD may still serve GET downloads cleanly.
            return [item.key, { exists: false, confirmedMissing: false, sizeBytes: 0 }];
          } catch {
            return [item.key, { exists: false, confirmedMissing: false, sizeBytes: 0 }];
          }
        })
      );
      if (!cancelled) {
        setAvailability(Object.fromEntries(entries));
      }
    }

    async function load() {
      for (const apiUrl of ['./api/downloads', '/api/downloads']) {
        try {
          const res = await fetch(apiUrl);
          const contentType = String(res.headers.get('content-type') || '').toLowerCase();
          if (!res.ok || !contentType.includes('application/json')) {
            continue;
          }
          const data = await res.json();
          if (data?.ok && Array.isArray(data.items) && !cancelled) {
            const map = {};
            for (const item of data.items) {
              const exists = Boolean(item.exists);
              map[item.key] = {
                exists,
                confirmedMissing: !exists,
                sizeBytes: Number(item.sizeBytes || 0),
              };
            }
            setAvailability(map);
            return;
          }
        } catch {
          // Try next endpoint or fall back to static HEAD probing.
        }
      }
      await probeViaHead();
    }

    load();
    return () => {
      cancelled = true;
    };
  }, []);

  return availability;
}

function InstallerCard({ card, status, t, onNavigate }) {
  const isChecking = card.checkKey && !status;
  const isReady = Boolean(status?.exists);
  const canAttemptDownload =
    isReady || (card.platform === 'android' && !isChecking && !status?.confirmedMissing);
  const sizeLabel = isReady ? formatFileSize(status?.sizeBytes) : '';
  const statusText = card.isWebOnly
    ? ''
    : isChecking
    ? t('status_checking')
    : isReady
    ? `${t('status_ready')}${sizeLabel ? ` · ${sizeLabel}` : ''}`
    : canAttemptDownload
    ? t('meta_android')
    : card.platform === 'ios'
    ? t('status_missing_ios')
    : t('status_missing_apk');

  return (
    <article id={card.id} className="download-box reveal is-visible">
      <div className="download-box-head">
        <span className={card.badgeClass}>
          <span className="card-logo">
            {card.icon === 'logo' ? (
              <img src={APP_IMAGES.logo} alt="" className="card-logo" />
            ) : (
              <SlideIcon platform={card.icon} />
            )}
          </span>
          <span>{card.badge}</span>
        </span>

        <div className="card-title">
          <span className="card-logo">
            {card.icon === 'logo' ? (
              <img src={APP_IMAGES.logo} alt="" className="card-logo" />
            ) : (
              <SlideIcon platform={card.icon} />
            )}
          </span>
          <h3>{card.title}</h3>
        </div>
      </div>

      <p>{card.desc}</p>

      {card.displayPath && (
        <div
          className="download-meta"
          style={{ fontFamily: 'ui-monospace, SFMono-Regular, Menlo, monospace', fontSize: 12 }}
        >
          {card.displayPath}
        </div>
      )}

      <div className="download-meta">
        {card.meta}
        {statusText ? ` · ${statusText}` : ''}
      </div>

      {card.isWebOnly ? (
        <button
          type="button"
          className="btn btn-outline btn-block download-btn"
          onClick={() => onNavigate?.('home')}
        >
          {card.btnLabel}
        </button>
      ) : canAttemptDownload ? (
        <a
          href={card.href}
          download={card.downloadName}
          className={`btn ${card.primary ? 'btn-primary' : 'btn-outline'} btn-block download-btn`}
        >
          {card.btnLabel}
        </a>
      ) : (
        <button
          type="button"
          className="btn btn-outline btn-block download-btn"
          onClick={() => onNavigate?.('home')}
        >
          {t('btn_ios_web')}
        </button>
      )}
    </article>
  );
}

function DownloadSection({ t, onNavigate }) {
  const availability = useInstallerAvailability();

  const androidCards = useMemo(
    () => [
      {
        id: 'AndroidUser',
        checkKey: 'android_user',
        platform: 'android',
        badge: t('badge_android'),
        badgeClass: 'pill-badge ok',
        icon: 'android',
        title: t('card_android_user_title'),
        desc: t('card_android_user_desc'),
        meta: t('meta_android'),
        displayPath: 'стиль-мод/apk/Стиль-Мода.apk',
        btnLabel: t('btn_apk'),
        href: `./apk/${encodeURIComponent('Стиль-Мода.apk')}`,
        downloadName: 'Стиль-Мода.apk',
        primary: true,
      },
      {
        id: 'AndroidAdmin',
        checkKey: 'android_admin',
        platform: 'android',
        badge: t('badge_android_admin'),
        badgeClass: 'pill-badge sale',
        icon: 'logo',
        title: t('card_android_admin_title'),
        desc: t('card_android_admin_desc'),
        meta: t('meta_android'),
        displayPath: 'стиль-мод/apk/ADMIN-стиль-мода.apk',
        btnLabel: t('btn_apk_admin'),
        href: `./apk/${encodeURIComponent('ADMIN-стиль-мода.apk')}`,
        downloadName: 'ADMIN-стиль-мода.apk',
        primary: true,
      },
    ],
    [t]
  );

  const iosCards = useMemo(
    () => [
      {
        id: 'iOSUser',
        checkKey: 'ios_user',
        platform: 'ios',
        badge: t('badge_ios'),
        badgeClass: 'pill-badge ok',
        icon: 'ios',
        title: t('card_ios_user_title'),
        desc: t('card_ios_user_desc'),
        meta: t('meta_ios'),
        displayPath: 'стиль-мод/iOS/стиль-мода.IPA',
        btnLabel: t('btn_ipa'),
        href: `./iOS/${encodeURIComponent('стиль-мода.IPA')}`,
        downloadName: 'стиль-мода.IPA',
        primary: true,
      },
      {
        id: 'iOSAdmin',
        checkKey: 'ios_admin',
        platform: 'ios',
        badge: t('badge_ios_admin'),
        badgeClass: 'pill-badge sale',
        icon: 'logo',
        title: t('card_ios_admin_title'),
        desc: t('card_ios_admin_desc'),
        meta: t('meta_ios'),
        displayPath: 'стиль-мод/iOS/ADMIN-стиль-мод.IPA',
        btnLabel: t('btn_ipa_admin'),
        href: `./iOS/${encodeURIComponent('ADMIN-стиль-мод.IPA')}`,
        downloadName: 'ADMIN-стиль-мод.IPA',
        primary: true,
      },
    ],
    [t]
  );

  const desktopCard = useMemo(
    () => ({
      id: 'desktop',
      platform: 'desktop',
      badge: t('badge_desktop'),
      badgeClass: 'pill-badge',
      icon: 'desktop',
      title: t('card_desktop_title'),
      desc: t('card_desktop_desc'),
      meta: t('meta_desktop'),
      btnLabel: t('btn_desktop'),
      isWebOnly: true,
      primary: false,
    }),
    [t]
  );

  return (
    <section className="container reveal" aria-label={t('downloads_aria')}>
      <div className="section-heading">
        <h2>{t('section_title')}</h2>
        <p>{t('section_subtitle')}</p>
      </div>

      <div id="Android" style={{ marginBottom: 28 }}>
        <div
          style={{
            display: 'flex',
            alignItems: 'baseline',
            justifyContent: 'space-between',
            flexWrap: 'wrap',
            gap: 8,
            marginBottom: 12,
          }}
        >
          <h3 style={{ margin: 0 }}>{t('group_android_title')}</h3>
          <span className="download-meta" style={{ margin: 0 }}>
            {t('group_android_sub')}
          </span>
        </div>
        <div className="downloads-article">
          {androidCards.map((card) => (
            <InstallerCard
              key={card.id}
              card={card}
              status={availability[card.checkKey]}
              t={t}
              onNavigate={onNavigate}
            />
          ))}
        </div>
      </div>

      <div id="iOS" style={{ marginBottom: 28 }}>
        <div
          style={{
            display: 'flex',
            alignItems: 'baseline',
            justifyContent: 'space-between',
            flexWrap: 'wrap',
            gap: 8,
            marginBottom: 12,
          }}
        >
          <h3 style={{ margin: 0 }}>{t('group_ios_title')}</h3>
          <span className="download-meta" style={{ margin: 0 }}>
            {t('group_ios_sub')}
          </span>
        </div>
        <div className="downloads-article">
          {iosCards.map((card) => (
            <InstallerCard
              key={card.id}
              card={card}
              status={availability[card.checkKey]}
              t={t}
              onNavigate={onNavigate}
            />
          ))}
        </div>
      </div>

      <div id="WebDesktop">
        <div
          style={{
            display: 'flex',
            alignItems: 'baseline',
            justifyContent: 'space-between',
            flexWrap: 'wrap',
            gap: 8,
            marginBottom: 12,
          }}
        >
          <h3 style={{ margin: 0 }}>{t('group_web_title')}</h3>
          <span className="download-meta" style={{ margin: 0 }}>
            {t('group_web_sub')}
          </span>
        </div>
        <div className="downloads-article">
          <InstallerCard card={desktopCard} status={null} t={t} onNavigate={onNavigate} />
        </div>
      </div>
    </section>
  );
}

function Footer({ t, locale, storeSettings, onNavigate }) {
  const formattedDate = useMemo(() => {
    try {
      return new Intl.DateTimeFormat(locale || 'ru-RU', {
        year: 'numeric',
        month: 'long',
        day: 'numeric',
      }).format(new Date());
    } catch {
      return new Date().toLocaleDateString();
    }
  }, [locale]);

  const phone = String(storeSettings?.supportPhone || '').trim();
  const email = String(storeSettings?.supportEmail || '').trim();
  const phoneHref = buildPhoneHref(phone);
  const emailHref = buildEmailHref(email);
  const socialLinks = SOCIAL_PLATFORMS.map((platform) => {
    const rawVal = String(storeSettings?.[platform.key] || '').trim();
    const href = rawVal ? platform.buildHref(rawVal) : '';
    return href ? { ...platform, rawVal, href } : null;
  }).filter(Boolean);

  return (
    <footer className="site-footer reveal">
      <div className="footer-inner">
        <div className="footer-col">
          <a
            href="#home"
            className="footer-brand-name"
            onClick={(e) => {
              e.preventDefault();
              onNavigate?.('home');
            }}
          >
            <img src={APP_IMAGES.logo} alt={t('brand_name')} />
            <div>
              <strong>{t('brand_name')}</strong>
              <p>{t('hdr_sub')}</p>
            </div>
          </a>
          <p>{t('footer_store')}</p>
        </div>

        <div className="footer-col">
          <div className="footer-title">{t('footer_contacts')}</div>
          {phoneHref && <a href={phoneHref}>{phone}</a>}
          {emailHref && <a href={emailHref}>{email}</a>}
          {socialLinks.length > 0 && (
            <div className="footer-socials">
              {socialLinks.map((item) => (
                <a
                  key={item.key}
                  href={item.href}
                  target={item.external ? '_blank' : undefined}
                  rel={item.external ? 'noopener noreferrer' : undefined}
                  className="footer-social-chip"
                  style={{ '--soc-color': item.color }}
                  title={item.rawVal}
                >
                  <span className="footer-social-dot" />
                  <span>{item.label}</span>
                </a>
              ))}
            </div>
          )}
          <p>{formattedDate}</p>
        </div>

        <div className="footer-col">
          <div className="footer-title">{t('footer_manage')}</div>
          <p>{t('footer_meta')}</p>
        </div>
      </div>
    </footer>
  );
}

export function DownloadPage({ onNavigate }) {
  const { state } = useStore();
  const rootRef = useRef(null);
  const lang = TRANSLATIONS[state.lang] ? state.lang : DEFAULT_LANG;
  const dict = TRANSLATIONS[lang];

  const t = useMemo(() => (key) => dict[key] ?? ru[key] ?? key, [dict]);

  useEffect(() => {
    const root = rootRef.current;
    if (!root) return undefined;
    const items = root.querySelectorAll('.reveal');
    if (!('IntersectionObserver' in window)) {
      items.forEach((el) => el.classList.add('is-visible'));
      return undefined;
    }
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.1 }
    );
    items.forEach((el) => observer.observe(el));
    return () => observer.disconnect();
  }, [lang]);

  useEffect(() => {
    const root = rootRef.current;
    if (!root) return undefined;
    let highlightTimer;
    const onClick = (e) => {
      const link = e.target.closest?.('a[href^="#"]');
      if (!link) return;
      const id = link.getAttribute('href');
      if (!id || id === '#' || id === '#home') return;
      const target = root.querySelector(id);
      if (!target) return;
      e.preventDefault();
      target.scrollIntoView({ behavior: 'smooth', block: 'center' });
      root.querySelectorAll('.download-box').forEach((box) => box.classList.remove('is-highlighted'));
      target.classList.add('is-highlighted');
      window.clearTimeout(highlightTimer);
      highlightTimer = window.setTimeout(() => target.classList.remove('is-highlighted'), 1800);
    };
    root.addEventListener('click', onClick);
    return () => {
      root.removeEventListener('click', onClick);
      window.clearTimeout(highlightTimer);
    };
  }, []);

  return (
    <div
      className="download-page-scope has-bg-image"
      ref={rootRef}
      style={{ '--dl-bg-image': `url(${downloadBg})` }}
    >
      <div className="download-bg-backdrop" aria-hidden="true" />
      <div className="download-bg-content">
        <HeroSlider t={t} />
        <DownloadSection t={t} onNavigate={onNavigate} />
        <Footer
          t={t}
          locale={dict.locale}
          storeSettings={state.storeSettings}
          onNavigate={onNavigate}
        />
      </div>
    </div>
  );
}

export default DownloadPage;
