import { SOUND_CATALOG } from './assets.js';

let activeAudio = null;
let audioCtx = null;

function playSynthChime(volume = 0.85) {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return false;
    if (!audioCtx) audioCtx = new AudioCtx();
    if (audioCtx.state === 'suspended') {
      audioCtx.resume().catch(() => {});
    }
    const gainLevel = Math.min(1, Math.max(0, Number(volume)));
    if (gainLevel <= 0) return true;

    const now = audioCtx.currentTime;
    const notes = [587.33, 880]; // D5 -> A5 warm chime
    notes.forEach((freq, idx) => {
      const osc = audioCtx.createOscillator();
      const gain = audioCtx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(freq, now + idx * 0.11);
      gain.gain.setValueAtTime(0.001, now + idx * 0.11);
      gain.gain.exponentialRampToValueAtTime(gainLevel * 0.22, now + idx * 0.11 + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.001, now + idx * 0.11 + 0.34);
      osc.connect(gain);
      gain.connect(audioCtx.destination);
      osc.start(now + idx * 0.11);
      osc.stop(now + idx * 0.11 + 0.36);
    });
    return true;
  } catch {
    return false;
  }
}

export function playNotificationSound(soundId, volume = 0.85, vibrateEnabled = true) {
  try {
    if (vibrateEnabled && typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
      navigator.vibrate([120, 60, 120]);
    }
    const parsedVol = Number.isFinite(Number(volume)) ? Number(volume) : 0.85;
    const safeVol = Math.min(1, Math.max(0, parsedVol));
    if (safeVol === 0) return true;

    const found =
      SOUND_CATALOG.find((item) => item.id === soundId) ||
      SOUND_CATALOG.find((item) => item.id === 'order_alert') ||
      SOUND_CATALOG[0];

    if (!found) {
      return playSynthChime(safeVol);
    }

    if (activeAudio) {
      activeAudio.pause();
      activeAudio.currentTime = 0;
    }

    const audio = new Audio(found.url);
    audio.preload = 'auto';
    audio.volume = safeVol;
    activeAudio = audio;

    const playPromise = audio.play();
    if (playPromise && typeof playPromise.catch === 'function') {
      playPromise.catch(() => {
        playSynthChime(safeVol);
      });
    }
    return true;
  } catch {
    return playSynthChime(volume);
  }
}

export function testVibration() {
  if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
    navigator.vibrate([150, 70, 150, 70, 220]);
    return true;
  }
  return false;
}
