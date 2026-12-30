package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.model.ProductReviewEntity
import com.example.data.model.PromoCodeEntity
import com.example.data.model.SupportChatEntity
import com.example.data.model.SupportMessageEntity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.coroutines.cancellation.CancellationException

class StoreCommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUid(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) throw IllegalStateException("Требуется авторизация")
        return uid
    }

    fun observeProductReviews(productId: String): Flow<List<ProductReviewEntity>> = flow {
        requireUid()
        if (productId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query = db.collection("product_reviews").whereEqualTo("productId", productId)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(
                        ProductReviewEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun submitReview(
        productId: String,
        authorName: String,
        rating: Int,
        text: String,
        photoDataUri: String
    ): Result<Unit> = runCatching {
        val uid = requireUid()
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty()) { "Напишите текст отзыва" }
        val payload = hashMapOf<String, Any>(
            "productId" to productId.trim(),
            "userId" to uid,
            "authorName" to authorName.trim().ifBlank { "Покупатель" }.take(80),
            "rating" to rating.coerceIn(1, 5).toLong(),
            "text" to cleanText,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (photoDataUri.isNotBlank()) {
            payload["photoDataUri"] = photoDataUri.take(215_000)
        }
        db.collection("product_reviews").add(payload).await()
    }

    suspend fun deleteReview(reviewId: String): Result<Unit> = runCatching {
        requireUid()
        db.collection("product_reviews").document(reviewId).delete().await()
    }

    suspend fun encodeReviewPhoto(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@withContext ""
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: return@withContext ""
        val maxSide = 720
        val scale = minOf(1f, maxSide.toFloat() / maxOf(decoded.width, decoded.height).coerceAtLeast(1))
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else decoded
        var quality = 78
        var jpegBytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            target.compress(Bitmap.CompressFormat.JPEG, quality, out)
            jpegBytes = out.toByteArray()
            quality -= 12
        } while (jpegBytes.size > 140_000 && quality >= 30)
        if (target !== decoded) target.recycle()
        decoded.recycle()
        "data:image/jpeg;base64," + Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
    }

    fun observeActivePromoCodes(): Flow<List<PromoCodeEntity>> = flow {
        requireUid()
        val query = db.collection("promo_codes").whereEqualTo("active", true)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(
                        PromoCodeEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    fun observeMyChats(): Flow<List<SupportChatEntity>> = flow {
        val uid = requireUid()
        val query = db.collection("support_chats").whereEqualTo("userId", uid)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(
                        SupportChatEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    fun observeChatMessages(chatId: String): Flow<List<SupportMessageEntity>> = flow {
        requireUid()
        if (chatId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val col = db.collection("support_chats").document(chatId).collection("messages")
        emitAll(
            col.snapshots()
                .map { snap ->
                    snap.toObjects(
                        SupportMessageEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun getOrCreateChat(
        userName: String,
        subject: String,
        contextType: String = "GENERAL",
        contextId: String = "",
        contextTitle: String = ""
    ): Result<String> = runCatching {
        val uid = requireUid()
        val safeSuffix = if (contextId.isNotBlank()) {
            "${contextType.lowercase()}_${contextId.replace(Regex("[^a-zA-Z0-9_]"), "_")}"
        } else {
            "general"
        }
        val chatId = "${uid}_$safeSuffix".take(120)
        val docRef = db.collection("support_chats").document(chatId)
        val existing = docRef.get().await()
        if (!existing.exists()) {
            docRef.set(
                hashMapOf(
                    "userId" to uid,
                    "userName" to userName.trim().ifBlank { "Покупатель" }.take(80),
                    "subject" to subject.trim().ifBlank { "Чат с поддержкой" }.take(140),
                    "contextType" to contextType.take(32),
                    "contextId" to contextId.take(128),
                    "contextTitle" to contextTitle.take(160),
                    "lastMessage" to "",
                    "unreadForAdmin" to false,
                    "unreadForUser" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        chatId
    }

    suspend fun sendCustomerMessage(
        chatId: String,
        senderName: String,
        text: String
    ): Result<Unit> = runCatching {
        val uid = requireUid()
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty()) { "Введите сообщение" }
        val chatRef = db.collection("support_chats").document(chatId)
        chatRef.collection("messages").add(
            hashMapOf(
                "senderId" to uid,
                "senderName" to senderName.trim().ifBlank { "Покупатель" }.take(80),
                "senderRole" to "CUSTOMER",
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        chatRef.update(
            mapOf(
                "lastMessage" to cleanText.take(500),
                "unreadForAdmin" to true,
                "unreadForUser" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markChatReadByCustomer(chatId: String) {
        if (chatId.isBlank()) return
        runCatching {
            db.collection("support_chats").document(chatId)
                .update(mapOf("unreadForUser" to false))
                .await()
        }
    }
}
