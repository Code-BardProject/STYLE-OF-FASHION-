import React, { useEffect, useState } from 'react';
import { Lock, Fingerprint, ScanFace, ShieldCheck, Delete } from 'lucide-react';
import { hashPin, verifyBiometric, isPlatformAuthenticatorAvailable } from './security.js';
import { APP_IMAGES } from './assets.js';

export function SecurityLockGate({
  title = 'Приложение заблокировано',
  subtitle = 'Введите PIN-код или подтвердите личность биометрией',
  security,
  onUnlock,
}) {
  const [digits, setDigits] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [bioAvailable, setBioAvailable] = useState(false);

  useEffect(() => {
    isPlatformAuthenticatorAvailable().then(setBioAvailable);
  }, []);

  const submitPin = async (pinValue) => {
    if (!security?.pinHash) {
      onUnlock?.();
      return;
    }
    setBusy(true);
    setError('');
    const h = await hashPin(pinValue);
    setBusy(false);
    if (h === security.pinHash) {
      setDigits('');
      onUnlock?.();
    } else {
      setError('Неверный PIN-код. Попробуйте снова.');
      setDigits('');
      if (navigator.vibrate) navigator.vibrate([120, 40, 120]);
    }
  };

  const handleDigit = (d) => {
    if (busy) return;
    setError('');
    const next = (digits + d).slice(0, 6);
    setDigits(next);
    const targetLen = security?.pinLength || 4;
    if (next.length === targetLen) {
      submitPin(next);
    }
  };

  const handleBiometric = async () => {
    setBusy(true);
    setError('');
    const res = await verifyBiometric(security?.biometricCredentialId);
    setBusy(false);
    if (res.ok) {
      onUnlock?.();
    } else {
      setError(res.error || 'Не удалось пройти проверку по лицу или отпечатку.');
    }
  };

  const targetLen = security?.pinLength || 4;

  return (
    <div className="lock-overlay" role="dialog" aria-modal="true">
      <div className="lock-card">
        <div className="lock-brand">
          <img src={APP_IMAGES.logo} alt="Стиль Моды" className="brand-logo-lg" />
          <span className="lock-badge">
            <ShieldCheck size={14} /> Защита активна
          </span>
        </div>
        <h2 className="lock-title">{title}</h2>
        <p className="lock-subtitle">{subtitle}</p>

        {security?.pinEnabled && (
          <>
            <div className="pin-dots" aria-label={`Введено ${digits.length} из ${targetLen}`}>
              {Array.from({ length: targetLen }).map((_, idx) => (
                <span key={idx} className={`pin-dot ${idx < digits.length ? 'filled' : ''}`} />
              ))}
            </div>

            {error && <div className="alert-inline alert-error">{error}</div>}

            <div className="pin-keypad">
              {['1', '2', '3', '4', '5', '6', '7', '8', '9'].map((num) => (
                <button
                  key={num}
                  type="button"
                  className="pin-key"
                  disabled={busy}
                  onClick={() => handleDigit(num)}
                >
                  {num}
                </button>
              ))}
              <button
                type="button"
                className="pin-key pin-key-ghost"
                disabled={busy || !security?.biometricEnabled}
                onClick={handleBiometric}
                title="Face ID / Touch ID"
              >
                {security?.biometricMode === 'face' ? <ScanFace size={22} /> : <Fingerprint size={22} />}
              </button>
              <button type="button" className="pin-key" disabled={busy} onClick={() => handleDigit('0')}>
                0
              </button>
              <button
                type="button"
                className="pin-key pin-key-ghost"
                disabled={busy}
                onClick={() => setDigits((prev) => prev.slice(0, -1))}
                aria-label="Удалить цифру"
              >
                <Delete size={20} />
              </button>
            </div>
          </>
        )}

        {!security?.pinEnabled && error && <div className="alert-inline alert-error">{error}</div>}

        {security?.biometricEnabled && (
          <button
            type="button"
            className="btn btn-primary btn-block"
            style={{ marginTop: 12 }}
            disabled={busy}
            onClick={handleBiometric}
          >
            {security?.biometricMode === 'face' ? <ScanFace size={18} /> : <Fingerprint size={18} />}
            <span>
              {security?.biometricMode === 'face'
                ? 'Разблокировать по лицу (Face ID)'
                : 'Разблокировать отпечатком пальца'}
            </span>
          </button>
        )}

        {!security?.pinEnabled && !security?.biometricEnabled && (
          <button type="button" className="btn btn-primary btn-block" onClick={onUnlock}>
            <Lock size={16} /> Разблокировать
          </button>
        )}

        {bioAvailable && security?.biometricEnabled && (
          <p className="hint-text" style={{ marginTop: 10 }}>
            Используется системный WebAuthn-модуль устройства.
          </p>
        )}
      </div>
    </div>
  );
}
