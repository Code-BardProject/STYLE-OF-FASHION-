package com.example.admin.data.repository

import com.example.admin.data.model.AdminPayoutCardEntity
import com.example.admin.data.model.AdminPayoutTransferEntity
import com.example.admin.data.model.PromoCodeEntity
import com.example.admin.data.model.SupportChatEntity
import com.example.admin.data.model.SupportMessageEntity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

class AdminOperationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireAdminUid(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) throw IllegalStateException("Требуется авторизация администратора")
        return uid
    }

    suspend fun updateProductStock(productId: String, newStockCount: Long): Result<Unit> = runCatching {
        requireAdminUid()
        require(productId.isNotBlank()) { "Некорректный товар" }
        val safeStock = newStockCount.coerceIn(0L, 100_000L)
        db.collection("products").document(productId)
            .update(
                mapOf(
                    "stockCount" to safeStock,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun applyProductPromoDiscount(
        productId: String,
        basePriceRub: Long,
        discountPercent: Long
    ): Result<Unit> = runCatching {
        requireAdminUid()
        require(productId.isNotBlank()) { "Некорректный товар" }
        val safePercent = discountPercent.coerceIn(1L, 90L)
        val safeBase = basePriceRub.coerceIn(1L, 50_000_000L)
        val discountedPrice = ((safeBase * (100L - safePercent)) / 100L).coerceAtLeast(1L)
        val badgeText = "Акция −$safePercent%"
        db.collection("products").document(productId)
            .update(
                mapOf(
                    "oldPriceRub" to safeBase,
                    "priceRub" to discountedPrice,
                    "badge" to badgeText,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun clearProductPromoDiscount(
        productId: String,
        restorePriceRub: Long,
        currentBadge: String
    ): Result<Unit> = runCatching {
        requireAdminUid()
        require(productId.isNotBlank()) { "Некорректный товар" }
        val safePrice = restorePriceRub.coerceIn(1L, 50_000_000L)
        val payload = hashMapOf<String, Any>(
            "priceRub" to safePrice,
            "oldPriceRub" to 0L,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (currentBadge.startsWith("Акция", ignoreCase = true) || currentBadge.startsWith("−") || currentBadge.startsWith("-")) {
            payload["badge"] = ""
        }
        db.collection("products").document(productId).update(payload).await()
    }

    fun observePromoCodes(): Flow<List<PromoCodeEntity>> = flow {
        requireAdminUid()
        emitAll(
            db.collection("promo_codes").snapshots()
                .map { snap ->
                    snap.toObjects(
                        PromoCodeEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun savePromoCode(
        existingId: String?,
        code: String,
        description: String,
        discountPercent: Long,
        minOrderRub: Long,
        startsAtLabel: String,
        endsAtLabel: String,
        active: Boolean
    ): Result<Unit> = runCatching {
        requireAdminUid()
        val cleanCode = code.trim().uppercase().replace(" ", "").take(32)
        require(cleanCode.length >= 2) { "Введите код промокода (минимум 2 символа)" }
        val safeDiscount = discountPercent.coerceIn(1L, 90L)
        val safeMinOrder = minOrderRub.coerceIn(0L, 50_000_000L)
        val payload = hashMapOf<String, Any>(
            "code" to cleanCode,
            "description" to description.trim().take(160),
            "discountPercent" to safeDiscount,
            "minOrderRub" to safeMinOrder,
            "startsAtLabel" to startsAtLabel.trim().take(32),
            "endsAtLabel" to endsAtLabel.trim().take(32),
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!existingId.isNullOrBlank()) {
            db.collection("promo_codes").document(existingId).update(payload).await()
        } else {
            payload["createdAt"] = FieldValue.serverTimestamp()
            db.collection("promo_codes").document(cleanCode).set(payload).await()
        }
    }

    suspend fun togglePromoCode(promoId: String, active: Boolean): Result<Unit> = runCatching {
        requireAdminUid()
        db.collection("promo_codes").document(promoId)
            .update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun deletePromoCode(promoId: String): Result<Unit> = runCatching {
        requireAdminUid()
        db.collection("promo_codes").document(promoId).delete().await()
    }

    fun observeAllSupportChats(): Flow<List<SupportChatEntity>> = flow {
        requireAdminUid()
        emitAll(
            db.collection("support_chats").snapshots()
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
        requireAdminUid()
        if (chatId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("support_chats").document(chatId).collection("messages").snapshots()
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

    suspend fun sendAdminReply(
        chatId: String,
        adminName: String,
        text: String
    ): Result<Unit> = runCatching {
        val uid = requireAdminUid()
        val cleanText = text.trim().take(1000)
        require(cleanText.isNotEmpty()) { "Введите ответ" }
        val chatRef = db.collection("support_chats").document(chatId)
        chatRef.collection("messages").add(
            hashMapOf(
                "senderId" to uid,
                "senderName" to adminName.trim().ifBlank { "Администратор" }.take(80),
                "senderRole" to "ADMIN",
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        chatRef.update(
            mapOf(
                "lastMessage" to cleanText.take(500),
                "unreadForAdmin" to false,
                "unreadForUser" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markChatReadByAdmin(chatId: String) {
        if (chatId.isBlank()) return
        runCatching {
            requireAdminUid()
            db.collection("support_chats").document(chatId)
                .update(mapOf("unreadForAdmin" to false))
                .await()
        }
    }

    fun observePayoutCards(adminUid: String): Flow<List<AdminPayoutCardEntity>> = flow {
        val uid = requireAdminUid()
        if (uid != adminUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("admins").document(uid).collection("payoutCards").snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminPayoutCardEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<AdminPayoutCardEntity> { it.primaryFlag }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun addPayoutCard(
        bankName: String,
        brand: String,
        rawNumber: String,
        holderName: String,
        expiry: String,
        primaryFlag: Boolean
    ): Result<Unit> = runCatching {
        val uid = requireAdminUid()
        val digits = rawNumber.filter { it.isDigit() }
        require(digits.length == 16) { "Введите корректный 16-значный номер карты" }
        val cleanBank = bankName.trim().take(64)
        require(cleanBank.length >= 2) { "Выберите банк" }
        val cleanHolder = holderName.trim().uppercase().take(80)
        require(cleanHolder.length >= 2) { "Укажите имя и фамилию владельца" }
        val cleanExpiry = formatExpiryOrThrow(expiry)
        val safeBrand = when {
            brand in setOf("ArCa", "Visa", "Mastercard", "Мир") -> brand
            digits.startsWith("220") -> "Мир"
            digits.startsWith("4") -> "Visa"
            digits.startsWith("5") || digits.startsWith("2") -> "Mastercard"
            else -> "ArCa"
        }
        val last4 = digits.takeLast(4)
        val colRef = db.collection("admins").document(uid).collection("payoutCards")
        if (primaryFlag) {
            val existing = colRef.get().await()
            existing.documents.forEach { doc ->
                if (doc.getBoolean("primaryFlag") == true) {
                    doc.reference.update(mapOf("primaryFlag" to false)).await()
                }
            }
        }
        // Only masked last4 digits are stored — full PAN and CVC are never persisted.
        colRef.add(
            hashMapOf(
                "bankName" to cleanBank,
                "brand" to safeBrand,
                "last4" to last4,
                "holderName" to cleanHolder,
                "expiry" to cleanExpiry,
                "primaryFlag" to primaryFlag,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun setPrimaryPayoutCard(cardId: String): Result<Unit> = runCatching {
        val uid = requireAdminUid()
        val colRef = db.collection("admins").document(uid).collection("payoutCards")
        val docs = colRef.get().await().documents
        docs.forEach { doc ->
            val shouldBePrimary = doc.id == cardId
            if ((doc.getBoolean("primaryFlag") == true) != shouldBePrimary) {
                doc.reference.update(mapOf("primaryFlag" to shouldBePrimary)).await()
            }
        }
    }

    suspend fun deletePayoutCard(cardId: String): Result<Unit> = runCatching {
        val uid = requireAdminUid()
        require(cardId.isNotBlank()) { "Некорректный ID карты" }
        db.collection("admins").document(uid).collection("payoutCards").document(cardId).delete().await()
    }

    fun observePayoutTransfers(adminUid: String): Flow<List<AdminPayoutTransferEntity>> = flow {
        val uid = requireAdminUid()
        if (uid != adminUid) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("admins").document(uid).collection("payouts").snapshots()
                .map { snap ->
                    snap.toObjects(
                        AdminPayoutTransferEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun createPayoutTransfer(
        card: AdminPayoutCardEntity,
        amountAmd: Long,
        note: String
    ): Result<String> = runCatching {
        val uid = requireAdminUid()
        require(card.id.isNotBlank()) { "Выберите карту для перевода" }
        require(amountAmd in 1L..50_000_000L) { "Укажите сумму от 1 до 50 000 000 ֏" }
        val cleanBank = card.bankName.trim().take(64)
        require(cleanBank.length >= 2) { "Некорректное название банка" }
        val safeBrand = if (card.brand in setOf("ArCa", "Visa", "Mastercard", "Мир")) card.brand else "ArCa"
        val cleanLast4 = card.last4.filter { it.isDigit() }.takeLast(4)
        require(cleanLast4.length == 4) { "Некорректные последние 4 цифры карты" }
        val cleanHolder = card.holderName.trim().uppercase().take(80)
        require(cleanHolder.length >= 2) { "Некорректное имя владельца карты" }
        val cleanNote = note.trim().take(200)
        val payoutId = "po_${System.currentTimeMillis()}"
        // Client always records PENDING_BANK_API; only server Admin SDK may mark PAID after real bank confirmation.
        db.collection("admins").document(uid).collection("payouts").document(payoutId)
            .set(
                hashMapOf(
                    "cardId" to card.id,
                    "bankName" to cleanBank,
                    "brand" to safeBrand,
                    "last4" to cleanLast4,
                    "holderName" to cleanHolder,
                    "amountAmd" to amountAmd,
                    "currency" to "AMD",
                    "status" to "PENDING_BANK_API",
                    "note" to cleanNote,
                    "externalRef" to "",
                    "errorMessage" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        payoutId
    }

    suspend fun submitDeveloperFeedback(
        adminName: String,
        adminEmail: String,
        category: String,
        subject: String,
        message: String,
        appVersion: String
    ): Result<Unit> = runCatching {
        val uid = requireAdminUid()
        val cleanSubject = subject.trim().take(140)
        val cleanMessage = message.trim().take(2000)
        require(cleanSubject.isNotEmpty()) { "Укажите тему обращения" }
        require(cleanMessage.isNotEmpty()) { "Опишите ваш вопрос или предложение" }
        db.collection("developer_feedback").add(
            hashMapOf(
                "adminUid" to uid,
                "adminName" to adminName.trim().ifBlank { "Администратор" }.take(80),
                "adminEmail" to adminEmail.trim().take(120),
                "category" to category.trim().ifBlank { "IDEA" }.take(32),
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "appVersion" to appVersion.trim().take(32),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun formatExpiryOrThrow(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        require(digits.length == 4) { "Введите срок действия в формате ММ/ГГ" }
        val month = digits.substring(0, 2).toIntOrNull() ?: 0
        require(month in 1..12) { "Месяц срока действия должен быть от 01 до 12" }
        return "${digits.substring(0, 2)}/${digits.substring(2, 4)}"
    }
}

