package com.example.admin.ui.components

import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.media.AdminMediaDraft
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileInputStream

@Composable
fun AdminVideoPlayerDialog(
    draft: AdminMediaDraft,
    productId: String?,
    onResolvePlayableUri: suspend (String?, AdminMediaDraft) -> Uri?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAdminStrings.current

    var reloadNonce by remember(draft.id) { mutableIntStateOf(0) }
    var isLoadingSource by remember(draft.id) { mutableStateOf(true) }
    var isPreparingPlayer by remember(draft.id) { mutableStateOf(false) }
    var hasError by remember(draft.id) { mutableStateOf(false) }
    var resolvedUri by remember(draft.id) { mutableStateOf<Uri?>(null) }

    var isPlaying by remember(draft.id) { mutableStateOf(false) }
    var isMuted by remember(draft.id) { mutableStateOf(false) }
    var durationMs by remember(draft.id) { mutableLongStateOf(draft.durationMs.coerceAtLeast(0L)) }
    var positionMs by remember(draft.id) { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    var videoAspectRatio by remember(draft.id) { mutableFloatStateOf(16f / 9f) }

    var playerSurface by remember { mutableStateOf<Surface?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(draft.id, draft.localUri, draft.videoDataUri, draft.chunkCount, reloadNonce) {
        isLoadingSource = true
        hasError = false
        resolvedUri = null
        val loaded = runCatching { onResolvePlayableUri(productId, draft) }.getOrNull()
        resolvedUri = loaded
        isLoadingSource = false
        if (loaded == null) {
            hasError = true
        }
    }

    LaunchedEffect(isPlaying, mediaPlayerRef) {
        while (isPlaying) {
            val mp = mediaPlayerRef
            if (mp != null && !isSeeking) {
                runCatching {
                    val dur = mp.duration
                    if (dur > 0) durationMs = dur.toLong()
                    positionMs = mp.currentPosition.toLong().coerceAtLeast(0L)
                }
            }
            delay(250)
        }
    }

    LaunchedEffect(isMuted, mediaPlayerRef) {
        mediaPlayerRef?.let { mp ->
            runCatching {
                val vol = if (isMuted) 0f else 1f
                mp.setVolume(vol, vol)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF121417),
            contentColor = Color.White,
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .testTag("admin_video_player_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = draft.fileName.ifBlank { strings.videoBadgeLabel },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (durationMs > 0L) {
                            Text(
                                text = formatAdminVideoMillis(durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.closeBtn,
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(videoAspectRatio.coerceIn(0.62f, 2.0f))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    val decodedThumb = remember(draft.thumbnailDataUri) {
                        decodeCoilImageModel(draft.thumbnailDataUri)
                    }
                    if (decodedThumb != null && (!isPlaying || isLoadingSource || isPreparingPlayer || hasError)) {
                        AsyncImage(
                            model = decodedThumb,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    val targetUri = resolvedUri
                    if (targetUri != null && !hasError) {
                        DisposableEffect(targetUri, reloadNonce) {
                            val mp = MediaPlayer()
                            mediaPlayerRef = mp
                            isPreparingPlayer = true
                            isPlaying = false

                            var disposed = false
                            mp.setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .build()
                            )
                            mp.setOnVideoSizeChangedListener { _, w, h ->
                                if (w > 0 && h > 0) {
                                    videoAspectRatio = (w.toFloat() / h.toFloat()).coerceIn(0.62f, 2.0f)
                                }
                            }
                            mp.setOnPreparedListener { player ->
                                if (disposed) return@setOnPreparedListener
                                isPreparingPlayer = false
                                if (player.duration > 0) {
                                    durationMs = player.duration.toLong()
                                }
                                player.isLooping = true
                                val vol = if (isMuted) 0f else 1f
                                runCatching { player.setVolume(vol, vol) }
                                playerSurface?.let { runCatching { player.setSurface(it) } }
                                runCatching {
                                    player.start()
                                    isPlaying = true
                                }
                            }
                            mp.setOnErrorListener { _, _, _ ->
                                if (!disposed) {
                                    isPreparingPlayer = false
                                    isPlaying = false
                                    hasError = true
                                }
                                true
                            }

                            val sourceConfigured = runCatching {
                                when (targetUri.scheme?.lowercase()) {
                                    "file" -> {
                                        val f = File(targetUri.path.orEmpty())
                                        FileInputStream(f).use { fis ->
                                            mp.setDataSource(fis.fd)
                                        }
                                    }
                                    "content" -> {
                                        val afd = runCatching {
                                            context.contentResolver.openAssetFileDescriptor(targetUri, "r")
                                        }.getOrNull()
                                        if (afd != null) {
                                            afd.use { d ->
                                                if (d.declaredLength < 0) {
                                                    mp.setDataSource(d.fileDescriptor)
                                                } else {
                                                    mp.setDataSource(d.fileDescriptor, d.startOffset, d.declaredLength)
                                                }
                                            }
                                        } else {
                                            mp.setDataSource(context, targetUri)
                                        }
                                    }
                                    else -> mp.setDataSource(context, targetUri)
                                }
                                true
                            }.getOrDefault(false)

                            if (sourceConfigured) {
                                playerSurface?.let { runCatching { mp.setSurface(it) } }
                                val prepOk = runCatching {
                                    mp.prepareAsync()
                                    true
                                }.getOrDefault(false)
                                if (!prepOk) {
                                    isPreparingPlayer = false
                                    hasError = true
                                }
                            } else {
                                isPreparingPlayer = false
                                hasError = true
                            }

                            onDispose {
                                disposed = true
                                mediaPlayerRef = null
                                runCatching { mp.setSurface(null) }
                                runCatching { if (mp.isPlaying) mp.stop() }
                                runCatching { mp.release() }
                            }
                        }

                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                            val surf = Surface(st)
                                            playerSurface = surf
                                            runCatching { mediaPlayerRef?.setSurface(surf) }
                                        }

                                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit

                                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                            val old = playerSurface
                                            playerSurface = null
                                            runCatching { mediaPlayerRef?.setSurface(null) }
                                            runCatching { old?.release() }
                                            return true
                                        }

                                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                                    }
                                    if (isAvailable && surfaceTexture != null && playerSurface == null) {
                                        val surf = Surface(surfaceTexture)
                                        playerSurface = surf
                                        runCatching { mediaPlayerRef?.setSurface(surf) }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    val mp = mediaPlayerRef
                                    if (mp != null && !isPreparingPlayer && !hasError) {
                                        runCatching {
                                            if (mp.isPlaying) {
                                                mp.pause()
                                                isPlaying = false
                                            } else {
                                                mp.start()
                                                isPlaying = true
                                            }
                                        }
                                    }
                                }
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isLoadingSource || (isPreparingPlayer && !hasError),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(shape = RoundedCornerShape(16.dp), color = Color.Black.copy(alpha = 0.72f)) {
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                                Text(strings.videoLoading, style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isLoadingSource && !isPreparingPlayer && !hasError && !isPlaying && targetUri != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable {
                                    mediaPlayerRef?.let { mp ->
                                        runCatching {
                                            mp.start()
                                            isPlaying = true
                                        }
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = strings.videoPlayDesc, tint = Color.White, modifier = Modifier.size(38.dp))
                            }
                        }
                    }

                    if (hasError && !isLoadingSource) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.76f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(36.dp))
                                Text(strings.videoUnavailableError, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Button(onClick = { reloadNonce++ }, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.videoRetryBtn)
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val sliderValue = if (isSeeking) {
                        seekFraction
                    } else if (durationMs > 0L) {
                        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Slider(
                        value = sliderValue,
                        onValueChange = { frac ->
                            isSeeking = true
                            seekFraction = frac
                        },
                        onValueChangeFinished = {
                            val mp = mediaPlayerRef
                            if (mp != null && durationMs > 0L) {
                                val targetMs = (seekFraction * durationMs).toInt()
                                runCatching { mp.seekTo(targetMs) }
                                positionMs = targetMs.toLong()
                            }
                            isSeeking = false
                        },
                        enabled = !isLoadingSource && !isPreparingPlayer && !hasError && durationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = MaterialTheme.colorScheme.secondary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth().height(28.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    val mp = mediaPlayerRef ?: return@IconButton
                                    runCatching {
                                        if (mp.isPlaying) {
                                            mp.pause()
                                            isPlaying = false
                                        } else {
                                            mp.start()
                                            isPlaying = true
                                        }
                                    }
                                },
                                enabled = !isLoadingSource && !isPreparingPlayer && !hasError
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) strings.videoPauseDesc else strings.videoPlayDesc,
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = {
                                    val mp = mediaPlayerRef ?: return@IconButton
                                    runCatching {
                                        mp.seekTo(0)
                                        positionMs = 0L
                                        if (!mp.isPlaying) {
                                            mp.start()
                                            isPlaying = true
                                        }
                                    }
                                },
                                enabled = !isLoadingSource && !isPreparingPlayer && !hasError
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = strings.videoReplayDesc, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                            }
                            val displayedPos = if (isSeeking && durationMs > 0L) (seekFraction * durationMs).toLong() else positionMs
                            Text(
                                text = "${formatAdminVideoMillis(displayedPos)} / ${formatAdminVideoMillis(durationMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(onClick = { isMuted = !isMuted }, enabled = !isLoadingSource && !hasError) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isMuted) strings.videoUnmuteDesc else strings.videoMuteDesc,
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatAdminVideoMillis(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
