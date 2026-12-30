package com.example.admin.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.admin.data.model.ProductMediaEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

data class AdminMediaDraft(
    val id: String = UUID.randomUUID().toString().replace("-", "").take(20),
    val mediaType: String = "IMAGE",
    val thumbnailDataUri: String = "",
    val videoDataUri: String = "",
    val videoChunks: List<String> = emptyList(),
    val chunkCount: Long = 0L,
    val localUri: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val durationMs: Long = 0L,
    val variantColorName: String = "",
    val variantColorHex: Long = 0L,
    val isOversized: Boolean = false
) {
    fun formattedDuration(): String {
        if (durationMs <= 0L) return ""
        val totalSec = (durationMs / 1000L).coerceAtLeast(1L)
        val min = totalSec / 60L
        val sec = totalSec % 60L
        return "%d:%02d".format(min, sec)
    }
}

fun ProductMediaEntity.toDraft(): AdminMediaDraft = AdminMediaDraft(
    id = id.ifBlank { UUID.randomUUID().toString().replace("-", "").take(20) },
    mediaType = mediaType.ifBlank { "IMAGE" },
    thumbnailDataUri = thumbnailDataUri,
    videoDataUri = videoDataUri,
    chunkCount = chunkCount,
    localUri = localUri,
    fileName = fileName,
    mimeType = mimeType,
    durationMs = durationMs,
    variantColorName = variantColorName,
    variantColorHex = variantColorHex,
    isOversized = false
)

object AdminMediaProcessor {

    private const val MAX_IMAGE_DIM = 720
    private const val MAX_COVER_DIM = 320
    private const val MAX_VIDEO_INLINE_BYTES = 350_000
    private const val MAX_VIDEO_CHUNKED_BYTES = 38_000_000
    private const val VIDEO_CHUNK_RAW_BYTES = 400_000
    private const val MAX_VIDEO_CHUNKS = 95

    suspend fun processPickedUris(
        context: Context,
        uris: List<Uri>,
        variantColorName: String = "",
        variantColorHex: Long = 0L
    ): List<AdminMediaDraft> = withContext(Dispatchers.IO) {
        uris.mapNotNull { uri ->
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val mimeType = context.contentResolver.getType(uri).orEmpty().lowercase()
                val fileName = resolveFileName(context, uri)
                val isVideo = mimeType.startsWith("video/") ||
                    fileName.endsWith(".mp4", ignoreCase = true) ||
                    fileName.endsWith(".mov", ignoreCase = true) ||
                    fileName.endsWith(".webm", ignoreCase = true) ||
                    fileName.endsWith(".mkv", ignoreCase = true) ||
                    fileName.endsWith(".3gp", ignoreCase = true)

                if (isVideo) {
                    processVideo(context, uri, fileName, mimeType.ifBlank { "video/mp4" }, variantColorName, variantColorHex)
                } else {
                    processImage(context, uri, fileName, mimeType.ifBlank { "image/jpeg" }, variantColorName, variantColorHex)
                }
            }.getOrNull()
        }
    }

    fun makeCompactCoverDataUri(dataUri: String): String {
        if (!dataUri.startsWith("data:image")) return ""
        val commaIdx = dataUri.indexOf(',')
        if (commaIdx <= 0) return dataUri.take(60_000)
        val base64Part = dataUri.substring(commaIdx + 1)
        return runCatching {
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            if (bytes.size <= 28_000) return dataUri
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return dataUri.take(60_000)
            val scaled = scaleDown(bmp, MAX_COVER_DIM)
            val out = encodeJpegDataUri(scaled, 68, maxBytes = 32_000)
            if (scaled != bmp) scaled.recycle()
            bmp.recycle()
            out
        }.getOrDefault(dataUri.take(60_000))
    }

    private fun processImage(
        context: Context,
        uri: Uri,
        fileName: String,
        mimeType: String,
        variantColorName: String,
        variantColorHex: Long
    ): AdminMediaDraft? {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIM)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBmp = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val oriented = applyExifOrientation(rawBmp, orientation)
        if (oriented != rawBmp) rawBmp.recycle()

        val scaled = scaleDown(oriented, MAX_IMAGE_DIM)
        val dataUri = encodeJpegDataUri(scaled, 76)
        if (scaled != oriented) scaled.recycle()
        oriented.recycle()

        return AdminMediaDraft(
            mediaType = "IMAGE",
            thumbnailDataUri = dataUri,
            videoDataUri = "",
            localUri = uri.toString(),
            fileName = fileName.ifBlank { "photo.jpg" },
            mimeType = mimeType,
            durationMs = 0L,
            variantColorName = variantColorName,
            variantColorHex = variantColorHex
        )
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun processVideo(
        context: Context,
        uri: Uri,
        fileName: String,
        mimeType: String,
        variantColorName: String,
        variantColorHex: Long
    ): AdminMediaDraft {
        var durationMs = 0L
        var posterUri = ""
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            if (frame != null) {
                val scaled = scaleDown(frame, MAX_IMAGE_DIM)
                posterUri = encodeJpegDataUri(scaled, 74)
                if (scaled != frame) scaled.recycle()
                frame.recycle()
            }
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }

        var exceededLimit = false
        val rawBytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(32 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_VIDEO_CHUNKED_BYTES) {
                        exceededLimit = true
                        return@use null
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull()

        var embeddedVideoDataUri = ""
        var videoChunks = emptyList<String>()

        if (rawBytes != null && rawBytes.isNotEmpty()) {
            if (rawBytes.size <= MAX_VIDEO_INLINE_BYTES) {
                embeddedVideoDataUri = "data:$mimeType;base64," + Base64.encodeToString(rawBytes, Base64.NO_WRAP)
            } else {
                val chunks = mutableListOf<String>()
                var offset = 0
                while (offset < rawBytes.size && chunks.size < MAX_VIDEO_CHUNKS) {
                    val end = minOf(offset + VIDEO_CHUNK_RAW_BYTES, rawBytes.size)
                    val slice = rawBytes.copyOfRange(offset, end)
                    chunks.add(Base64.encodeToString(slice, Base64.NO_WRAP))
                    offset = end
                }
                if (offset < rawBytes.size) {
                    exceededLimit = true
                    videoChunks = emptyList()
                } else {
                    videoChunks = chunks
                }
            }
        }

        return AdminMediaDraft(
            mediaType = "VIDEO",
            thumbnailDataUri = posterUri,
            videoDataUri = embeddedVideoDataUri,
            videoChunks = videoChunks,
            chunkCount = videoChunks.size.toLong(),
            localUri = uri.toString(),
            fileName = fileName.ifBlank { "video.mp4" },
            mimeType = mimeType,
            durationMs = durationMs,
            variantColorName = variantColorName,
            variantColorHex = variantColorHex,
            isOversized = exceededLimit || (embeddedVideoDataUri.isBlank() && videoChunks.isEmpty())
        )
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull().orEmpty().take(100)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var inSampleSize = 1
        while ((width / inSampleSize) > maxDim * 2 || (height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = maxOf(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun encodeJpegDataUri(
        bitmap: Bitmap,
        initialQuality: Int,
        maxBytes: Int = 110_000
    ): String {
        var quality = initialQuality
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 12
        } while (bytes.size > maxBytes && quality >= 36)
        return "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
