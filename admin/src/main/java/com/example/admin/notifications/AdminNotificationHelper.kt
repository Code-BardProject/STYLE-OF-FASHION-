package com.example.admin.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.admin.AdminActivity
import com.example.admin.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object AdminNotificationHelper {

    private const val NOTIFICATIONS_DIR = "notifications"
    private const val DEFAULT_NEW_ORDER = "new_order.m4a"
    private const val PREFS_NAME = "stilmody_admin_notif_prefs"
    private const val KEY_SELECTED_SOUND = "selected_sound_file"
    private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
    private const val TAG = "AdminNotifyHelper"
    const val EXTRA_OPEN_ADMIN_ORDERS = "extra_open_admin_orders"

    private val SUPPORTED_AUDIO_EXTENSIONS = setOf("wav", "mp3", "ogg", "m4a", "aac", "flac")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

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
            available.contains(DEFAULT_NEW_ORDER) -> DEFAULT_NEW_ORDER
            available.isNotEmpty() -> available.first()
            else -> DEFAULT_NEW_ORDER
        }
    }

    fun setSelectedSound(context: Context, fileName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_SOUND, fileName)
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

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = context.getString(R.string.admin_orders_channel_id)
            val channelName = context.getString(R.string.admin_orders_channel_name)
            val channelDesc = context.getString(R.string.admin_orders_channel_desc)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val soundUri = Uri.parse(
                "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.new_order}"
            )
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = channelDesc
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 140L, 80L, 200L, 80L, 140L)
                setSound(soundUri, audioAttrs)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun playOrderAlertSoundAndVibrate(context: Context) {
        val now = System.currentTimeMillis()
        if (now - lastAlertTimeMs < 700L) return
        lastAlertTimeMs = now

        val appCtx = context.applicationContext
        if (isVibrationEnabled(appCtx)) {
            vibrate(appCtx)
        }
        val selectedFile = getSelectedSound(appCtx)
        playAssetSound(appCtx, "$NOTIFICATIONS_DIR/$selectedFile")
    }

    fun previewSound(context: Context, fileName: String) {
        val appCtx = context.applicationContext
        if (isVibrationEnabled(appCtx)) {
            vibrate(appCtx)
        }
        playAssetSound(appCtx, "$NOTIFICATIONS_DIR/$fileName")
    }

    private fun playAssetSound(appCtx: Context, assetPath: String) {
        scope.launch {
            runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    appCtx.assets.openFd(assetPath).use { afd ->
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                    setOnCompletionListener { mp -> runCatching { mp.release() } }
                    setOnErrorListener { mp, _, _ ->
                        runCatching { mp.release() }
                        true
                    }
                    prepare()
                    start()
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to play $assetPath", err)
                runCatching {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    RingtoneManager.getRingtone(appCtx, uri)?.play()
                }
            }
        }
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
                    longArrayOf(0L, 140L, 80L, 200L, 80L, 140L),
                    intArrayOf(0, 200, 0, 255, 0, 180),
                    -1
                )
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 140L, 80L, 200L), -1)
            }
        }.onFailure { err ->
            Log.w(TAG, "Vibration failed", err)
        }
    }

    fun showNewOrderNotification(
        context: Context,
        orderNumber: String,
        title: String,
        body: String
    ) {
        ensureChannel(context)
        playOrderAlertSoundAndVibrate(context)
        if (!hasNotificationPermission(context)) return

        val intent = Intent(context, AdminActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ADMIN_ORDERS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            orderNumber.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = context.getString(R.string.admin_orders_channel_id)
        val soundUri = Uri.parse(
            "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.new_order}"
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setSound(soundUri)
            .setVibrate(
                if (isVibrationEnabled(context)) longArrayOf(0L, 140L, 80L, 200L, 80L, 140L)
                else longArrayOf(0L)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(
                (orderNumber.ifBlank { "stilmody_admin_order" }).hashCode(),
                notification
            )
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }
}
