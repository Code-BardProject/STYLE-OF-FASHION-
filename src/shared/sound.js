import { SOUND_CATALOG } from './assets.js';

let activeAudio = null;

export function playNotificationSound(soundId, volume = 0.85, vibrateEnabled = true) {
  try {
    if (vibrateEnabled && typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
      navigator.vibrate([120, 60, 120]);
    }
    const found =
      SOUND_CATALOG.find((item) => item.id === soundId) ||
      SOUND_CATALOG.find((item) => item.id === 'order_alert') ||
      SOUND_CATALOG[0];
    if (!found) return false;
    if (activeAudio) {
      activeAudio.pause();
      activeAudio.currentTime = 0;
    }
    const audio = new Audio(found.url);
    audio.volume = Math.min(1, Math.max(0.05, Number(volume) || 0.85));
    activeAudio = audio;
    audio.play().catch(() => {
      // Autoplay может быть ограничен браузером до взаимодействия пользователя
    });
    return true;
  } catch {
    return false;
  }
}

export function testVibration() {
  if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
    navigator.vibrate([150, 70, 150, 70, 220]);
    return true;
  }
  return false;
}
