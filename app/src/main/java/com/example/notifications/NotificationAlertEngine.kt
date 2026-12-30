package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object NotificationAlertEngine {

    private const val NOTIFICATIONS_DIR = "notifications"
    private const val DEFAULT_ORDER_ALERT = "order_alert.m4a"
    private const val DEFAULT_ORDER_MESSAGE = "order_message.m4a"
    private const val PREFS_NAME = "stilmody_customer_notif_prefs"
    private const val KEY_SELECTED_SOUND = "selected_sound_file"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
    private const val TAG = "NotificationAlert"

    private val SUPPORTED_AUDIO_EXTENSIONS = setOf("wav", "mp3", "ogg", "m4a", "aac", "flac")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var lastAlertTimeMs: Long = 0L

    fun isAudioFileName(fileName: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return ext in SUPPORTED_AUDIO_EXTENSIONS
    }

    fun listAvailableSounds(context: Context): List<String> = runCatching {
        context.assets.list(NOTIFICATIONS_DIR)
            .orEmpty()
            .filter { isAudioFileName(it) }
            .sorted()
    }.getOrDefault(emptyList())

    fun formatSoundDisplayName(fileName: String): String {
        val base = fileName.substringBeforeLast('.')
        return base.replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            .ifBlank { fileName }
    }

    fun getSelectedSound(context: Context): String {
        val available = listAvailableSounds(context)
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SELECTED_SOUND, null)
        return when {
            !saved.isNullOrBlank() && available.contains(saved) -> saved
            available.contains(DEFAULT_ORDER_ALERT) -> DEFAULT_ORDER_ALERT
            available.isNotEmpty() -> available.first()
            else -> DEFAULT_ORDER_ALERT
        }
    }

    fun setSelectedSound(context: Context, fileName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_SOUND, fileName)
            .apply()
    }

    fun isSoundEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SOUND_ENABLED, enabled)
            .apply()
    }

    fun isVibrationEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_VIBRATION_ENABLED, true)

    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_VIBRATION_ENABLED, enabled)
            .apply()
    }

    fun playOrderAlert(context: Context, isMessage: Boolean = false) {
        val now = System.currentTimeMillis()
        if (now - lastAlertTimeMs < 700L) return
        lastAlertTimeMs = now

        val appCtx = context.applicationContext
        scope.launch {
            if (isVibrationEnabled(appCtx)) {
                vibrate(appCtx)
            }
            if (!isSoundEnabled(appCtx)) return@launch
            val available = listAvailableSounds(appCtx)
            val saved = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SELECTED_SOUND, null)
            val resolvedFile = when {
                !saved.isNullOrBlank() && available.contains(saved) -> saved
                isMessage && available.contains(DEFAULT_ORDER_MESSAGE) -> DEFAULT_ORDER_MESSAGE
                available.contains(DEFAULT_ORDER_ALERT) -> DEFAULT_ORDER_ALERT
                available.isNotEmpty() -> available.first()
                else -> DEFAULT_ORDER_ALERT
            }
            playAssetSoundSync(context = appCtx, assetPath = "$NOTIFICATIONS_DIR/$resolvedFile")
        }
    }

    fun previewSound(context: Context, fileName: String) {
        val appCtx = context.applicationContext
        if (isVibrationEnabled(appCtx)) {
            vibrate(appCtx)
        }
        playAssetSound(context = appCtx, assetPath = "$NOTIFICATIONS_DIR/$fileName")
    }

    fun vibrate(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(
                    longArrayOf(0L, 120L, 70L, 190L),
                    intArrayOf(0, 180, 0, 240),
                    -1
                )
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 120L, 70L, 190L), -1)
            }
        }.onFailure { err ->
            Log.w(TAG, "Vibration failed", err)
        }
    }

    private fun playAssetSound(context: Context, assetPath: String) {
        scope.launch {
            playAssetSoundSync(context, assetPath)
        }
    }

    private fun playAssetSoundSync(context: Context, assetPath: String) {
        runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                context.assets.openFd(assetPath).use { afd ->
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                }
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    true
                }
                prepare()
                start()
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to play $assetPath, trying fallback ringtone", err)
            runCatching {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(context, uri)?.play()
            }
        }
    }
}
