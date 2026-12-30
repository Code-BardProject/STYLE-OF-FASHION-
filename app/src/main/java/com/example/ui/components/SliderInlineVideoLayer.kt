package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.HeroSliderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun SliderInlineVideoLayer(
    slider: HeroSliderEntity,
    isMuted: Boolean,
    onLoadSliderVideo: suspend (HeroSliderEntity) -> Uri?
) {
    val context = LocalContext.current
    var resolvedUri by remember(slider.id) { mutableStateOf<Uri?>(null) }
    var videoReady by remember(slider.id) { mutableStateOf(false) }
    var videoFailed by remember(slider.id) { mutableStateOf(false) }
    var videoW by remember(slider.id) { mutableIntStateOf(0) }
    var videoH by remember(slider.id) { mutableIntStateOf(0) }
    var viewW by remember { mutableIntStateOf(0) }
    var viewH by remember { mutableIntStateOf(0) }

    var surfaceRef by remember(slider.id) { mutableStateOf<Surface?>(null) }
    var playerRef by remember(slider.id) { mutableStateOf<MediaPlayer?>(null) }
    var textureViewRef by remember(slider.id) { mutableStateOf<TextureView?>(null) }

    LaunchedEffect(slider.id, slider.backgroundVideoDataUri, slider.videoChunkCount) {
        videoReady = false
        videoFailed = false
        resolvedUri = runCatching { onLoadSliderVideo(slider) }.getOrNull()
    }

    LaunchedEffect(isMuted, playerRef) {
        playerRef?.let { mp ->
            runCatching {
                val vol = if (isMuted) 0f else 1f
                mp.setVolume(vol, vol)
            }
        }
    }

    LaunchedEffect(viewW, viewH, videoW, viewH, textureViewRef) {
        val tv = textureViewRef ?: return@LaunchedEffect
        if (viewW > 0 && viewH > 0 && videoW > 0 && videoH > 0) {
            applyCenterCropMatrix(tv, viewW, viewH, videoW, videoH)
        }
    }

    val uri = resolvedUri
    if (uri != null && !videoFailed) {
        val disposedFlag = remember(uri) { AtomicBoolean(false) }

        DisposableEffect(uri) {
            val mp = MediaPlayer()
            playerRef = mp
            disposedFlag.set(false)

            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (!disposedFlag.get() && w > 0 && h > 0) {
                    videoW = w
                    videoH = h
                }
            }
            mp.setOnInfoListener { _, what, _ ->
                if (!disposedFlag.get() && what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    videoReady = true
                }
                false
            }
            mp.setOnPreparedListener { player ->
                if (disposedFlag.get()) return@setOnPreparedListener
                player.isLooping = true
                val vol = if (isMuted) 0f else 1f
                runCatching { player.setVolume(vol, vol) }
                surfaceRef?.let { runCatching { player.setSurface(it) } }
                runCatching {
                    player.start()
                    videoReady = true
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                if (!disposedFlag.get()) {
                    videoFailed = true
                    videoReady = false
                }
                true
            }

            onDispose {
                disposedFlag.set(true)
                playerRef = null
                runCatching { mp.setSurface(null) }
                runCatching { if (mp.isPlaying) mp.stop() }
                runCatching { mp.release() }
            }
        }

        // Configure MediaPlayer data source on IO dispatcher to prevent main-thread MediaExtractor stalls
        LaunchedEffect(uri, playerRef) {
            val mp = playerRef ?: return@LaunchedEffect
            val ok = withContext(Dispatchers.IO) {
                if (disposedFlag.get()) return@withContext false
                runCatching {
                    when (uri.scheme?.lowercase()) {
                        "file" -> FileInputStream(File(uri.path.orEmpty())).use { fis ->
                            if (disposedFlag.get()) return@withContext false
                            mp.setDataSource(fis.fd)
                        }
                        else -> mp.setDataSource(context, uri)
                    }
                    if (!disposedFlag.get()) {
                        mp.prepareAsync()
                    }
                    true
                }.getOrDefault(false)
            }
            if (!ok && !disposedFlag.get()) {
                videoFailed = true
            } else if (!disposedFlag.get()) {
                surfaceRef?.let { runCatching { mp.setSurface(it) } }
            }
        }

        val videoAlpha by animateFloatAsState(
            targetValue = if (videoReady && !videoFailed) 1f else 0f,
            animationSpec = tween(260),
            label = "sliderVideoAlpha"
        )

        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    textureViewRef = this
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            viewW = width
                            viewH = height
                            val s = Surface(st)
                            surfaceRef = s
                            runCatching { playerRef?.setSurface(s) }
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                            viewW = width
                            viewH = height
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            val old = surfaceRef
                            surfaceRef = null
                            runCatching { playerRef?.setSurface(null) }
                            runCatching { old?.release() }
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = videoAlpha }
        )
    }
}

private fun applyCenterCropMatrix(
    textureView: TextureView,
    viewWidth: Int,
    viewHeight: Int,
    videoWidth: Int,
    videoHeight: Int
) {
    val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
    val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
    var scaleX = 1f
    var scaleY = 1f
    if (videoAspect > viewAspect) {
        scaleX = videoAspect / viewAspect
    } else {
        scaleY = viewAspect / videoAspect
    }
    val matrix = Matrix()
    matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
    textureView.setTransform(matrix)
}
