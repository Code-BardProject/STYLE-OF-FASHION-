package com.example.admin.data.repository

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.admin.data.model.AdminProfileEntity
import com.example.admin.data.model.FirestoreProductEntity
import com.example.admin.data.model.HeroSliderEntity
import com.example.admin.data.model.OrderEntity
import com.example.admin.data.model.OrderStatus
import com.example.admin.data.model.PaymentStatus
import com.example.admin.data.model.ProductColorVariant
import com.example.admin.data.model.ProductMediaEntity
import com.example.admin.data.model.SliderCtaAction
import com.example.admin.data.model.SliderHeadingSize
import com.example.admin.data.model.StoreAddressEntity
import com.example.admin.data.model.StoreSettingsEntity
import com.example.admin.media.AdminMediaDraft
import com.example.admin.media.AdminMediaProcessor
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.cancellation.CancellationException

data class OrderStatusUpdateOutcome(
    val newStatus: OrderStatus,
    val pushQueued: Boolean,
    val fcmSentCount: Int
)

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) throw IllegalStateException("Требуется авторизация администратора")
        return uid
    }

    fun observeAdminProfile(userId: String): Flow<AdminProfileEntity?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val docRef = db.collection("admins").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AdminProfileEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeAllProducts(): Flow<List<FirestoreProductEntity>> = flow {
        requireUserId()
        val colRef = db.collection("products")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreProductEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeAllSliders(): Flow<List<HeroSliderEntity>> = flow {
        requireUserId()
        val colRef = db.collection("sliders")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HeroSliderEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<HeroSliderEntity> { it.sortOrder }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeAllOrders(): Flow<List<OrderEntity>> = flow {
        requireUserId()
        val colRef = db.collection("orders")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OrderEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeStoreSettings(): Flow<StoreSettingsEntity?> = flow {
        requireUserId()
        val docRef = db.collection("store_settings").document("main")
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(StoreSettingsEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeStoreAddresses(): Flow<List<StoreAddressEntity>> = flow {
        requireUserId()
        val colRef = db.collection("store_addresses")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreAddressEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun refreshAll(uid: String) {
        if (runCatching { requireUserId() }.getOrNull() != uid) return
        runCatching { db.collection("admins").document(uid).get().await() }
        runCatching { db.collection("products").get().await() }
        runCatching { db.collection("sliders").get().await() }
        runCatching { db.collection("orders").get().await() }
        runCatching { db.collection("store_settings").document("main").get().await() }
        runCatching { db.collection("store_addresses").get().await() }
    }

    suspend fun registerOrUpdateAdmin(
        displayName: String,
        roleTitle: String,
        phone: String,
        branchShowroomId: String
    ): Result<Unit> {
        var docPath = "admins/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email?.trim().orEmpty().ifBlank { "admin@stilmody.ru" }.take(120)
            val cleanName = displayName.trim().take(80)
            val cleanRole = roleTitle.trim().take(60).ifBlank { "Администратор" }
            require(cleanName.isNotEmpty()) { "Введите имя администратора" }
            val docRef = db.collection("admins").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "roleTitle" to cleanRole,
                        "phone" to phone.trim().take(30),
                        "branchShowroomId" to branchShowroomId.trim().take(64),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "email" to email,
                        "roleTitle" to cleanRole,
                        "phone" to phone.trim().take(30),
                        "branchShowroomId" to branchShowroomId.trim().take(64),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun grantAdminToUser(
        targetUid: String,
        displayName: String,
        email: String,
        roleTitle: String
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        val docPath = "admins/$cleanUid"
        return try {
            requireUserId()
            require(Regex("^[a-zA-Z0-9_\\-]+$").matches(cleanUid)) { "Некорректный UID пользователя" }
            require(displayName.trim().isNotEmpty() && email.trim().isNotEmpty()) { "Укажите имя и email" }
            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "userId" to cleanUid,
                    "displayName" to displayName.trim().take(80),
                    "email" to email.trim().take(120),
                    "roleTitle" to roleTitle.trim().take(60).ifBlank { "Менеджер" },
                    "phone" to "",
                    "branchShowroomId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAdminProfileDetails(
        firstName: String,
        lastName: String,
        email: String,
        avatarDataUri: String
    ): Result<Unit> {
        var docPath = "admins/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val cleanFirst = firstName.trim().take(60)
            val cleanLast = lastName.trim().take(60)
            val cleanEmail = email.trim().take(120)
            val cleanAvatar = avatarDataUri.trim().take(128000)
            val cleanDisplay = listOf(cleanFirst, cleanLast).filter { it.isNotEmpty() }.joinToString(" ").take(80)
            require(cleanDisplay.isNotEmpty()) { "Укажите имя или фамилию администратора" }
            require(cleanEmail.isNotEmpty()) { "Укажите электронную почту" }
            val docRef = db.collection("admins").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "firstName" to cleanFirst,
                        "lastName" to cleanLast,
                        "displayName" to cleanDisplay,
                        "email" to cleanEmail,
                        "avatarDataUri" to cleanAvatar,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "firstName" to cleanFirst,
                        "lastName" to cleanLast,
                        "displayName" to cleanDisplay,
                        "email" to cleanEmail,
                        "roleTitle" to "Администратор",
                        "phone" to "",
                        "branchShowroomId" to "",
                        "avatarDataUri" to cleanAvatar,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveStoreAddress(
        name: String,
        country: String,
        region: String,
        city: String,
        street: String,
        building: String,
        floor: String,
        unitNumber: String
    ): Result<Unit> {
        var docPath = "store_addresses"
        return try {
            requireUserId()
            val cleanName = name.trim().take(100)
            val cleanCountry = country.trim().take(60)
            require(cleanName.isNotEmpty()) { "Укажите название магазина" }
            val docRef = db.collection("store_addresses").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "country" to cleanCountry,
                    "region" to region.trim().take(80),
                    "city" to city.trim().take(80),
                    "street" to street.trim().take(120),
                    "building" to building.trim().take(40),
                    "floor" to floor.trim().take(20),
                    "unitNumber" to unitNumber.trim().take(30),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStoreAddress(addressId: String): Result<Unit> {
        val docPath = "store_addresses/$addressId"
        return try {
            requireUserId()
            require(addressId.isNotBlank())
            db.collection("store_addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchProductMedia(productId: String): List<ProductMediaEntity> {
        if (productId.isBlank()) return emptyList()
        return runCatching {
            requireUserId()
            val snap = db.collection("products")
                .document(productId)
                .collection("media")
                .get()
                .await()
            snap.toObjects(
                ProductMediaEntity::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.sortOrder }
        }.getOrDefault(emptyList())
    }

    suspend fun loadPlayableVideoUri(
        context: Context,
        productId: String?,
        draft: AdminMediaDraft
    ): Uri? {
        val ext = when {
            draft.mimeType.contains("webm", ignoreCase = true) || draft.fileName.endsWith(".webm", true) -> "webm"
            draft.mimeType.contains("matroska", ignoreCase = true) || draft.fileName.endsWith(".mkv", true) -> "mkv"
            draft.mimeType.contains("quicktime", ignoreCase = true) || draft.fileName.endsWith(".mov", true) -> "mov"
            else -> "mp4"
        }
        val safeId = draft.id.ifBlank { "clip" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

        if (draft.localUri.isNotBlank()) {
            val parsed = runCatching { Uri.parse(draft.localUri) }.getOrNull()
            if (parsed != null) {
                val scheme = parsed.scheme?.lowercase().orEmpty()
                val readable = when (scheme) {
                    "http", "https" -> true
                    "file" -> parsed.path?.let { File(it).canRead() } == true
                    "content" -> withContext(Dispatchers.IO) {
                        runCatching { context.contentResolver.openAssetFileDescriptor(parsed, "r")?.use { true } ?: false }.getOrDefault(false)
                    }
                    else -> false
                }
                if (readable) return parsed
            }
        }

        if (draft.videoDataUri.startsWith("data:", ignoreCase = true)) {
            val comma = draft.videoDataUri.indexOf(',')
            if (comma > 0 && comma < draft.videoDataUri.lastIndex) {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = Base64.decode(draft.videoDataUri.substring(comma + 1), Base64.DEFAULT)
                        if (bytes.isEmpty()) return@runCatching null
                        val outFile = File(context.cacheDir, "admin_video_$safeId.$ext")
                        outFile.writeBytes(bytes)
                        Uri.fromFile(outFile)
                    }.getOrNull()
                }
                if (decoded != null) return decoded
            }
        }

        if (draft.videoChunks.isNotEmpty()) {
            val decoded = withContext(Dispatchers.IO) {
                runCatching {
                    val outFile = File(context.cacheDir, "admin_draft_chunks_$safeId.$ext")
                    FileOutputStream(outFile).use { fos ->
                        draft.videoChunks.forEach { b64 ->
                            if (b64.isNotBlank()) {
                                fos.write(Base64.decode(b64, Base64.DEFAULT))
                            }
                        }
                        fos.flush()
                    }
                    if (outFile.length() > 0L) Uri.fromFile(outFile) else null
                }.getOrNull()
            }
            if (decoded != null) return decoded
        }

        if (!productId.isNullOrBlank() && draft.id.isNotBlank()) {
            val safeProd = productId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val cached = File(context.cacheDir, "admin_chunked_${safeProd}_$safeId.$ext")
            if (cached.exists() && cached.length() > 0L) return Uri.fromFile(cached)
            val remote = runCatching {
                requireUserId()
                val chunksSnap = db.collection("products").document(productId)
                    .collection("media").document(draft.id)
                    .collection("chunks").get().await()
                val ordered = chunksSnap.documents.sortedBy { it.getLong("chunkIndex") ?: 0L }
                if (ordered.isEmpty()) return@runCatching null
                withContext(Dispatchers.IO) {
                    val tmp = File(context.cacheDir, "admin_chunked_${safeProd}_$safeId.$ext.tmp")
                    FileOutputStream(tmp).use { fos ->
                        ordered.forEach { doc ->
                            val b64 = doc.getString("data").orEmpty()
                            if (b64.isNotBlank()) fos.write(Base64.decode(b64, Base64.DEFAULT))
                        }
                        fos.flush()
                    }
                    if (tmp.length() > 0L) {
                        if (cached.exists()) cached.delete()
                        if (!tmp.renameTo(cached)) {
                            tmp.copyTo(cached, overwrite = true)
                            tmp.delete()
                        }
                        Uri.fromFile(cached)
                    } else {
                        tmp.delete()
                        null
                    }
                }
            }.getOrNull()
            if (remote != null) return remote
        }
        return null
    }

    suspend fun saveProduct(
        existingId: String?,
        title: String,
        subtitle: String,
        article: String = "",
        category: String,
        subCategory: String = "",
        priceRub: Long,
        oldPriceRub: Long,
        widthCm: Long,
        depthCm: Long,
        heightCm: Long,
        frameMaterial: String,
        upholsteryMaterial: String,
        badge: String,
        imageKey: String,
        finishName: String,
        finishHex: Long,
        colorVariants: List<ProductColorVariant> = emptyList(),
        pickupToday: Boolean,
        deliveryDays: String,
        description: String,
        published: Boolean,
        mediaDrafts: List<AdminMediaDraft>? = null,
        stockCount: Long = 10L
    ): Result<Unit> {
        var docPath = "products"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanSub = subtitle.trim().take(160).ifBlank { "Дизайнерская мебель «Стиль Моды»" }
            val cleanArticle = article.trim().take(40)
            val cleanSubCategory = subCategory.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Введите название товара" }
            require(priceRub in 1L..50000000L) { "Укажите корректную цену" }

            val coverCandidate = mediaDrafts
                ?.firstOrNull { it.thumbnailDataUri.isNotBlank() }
                ?.thumbnailDataUri
                ?.let { AdminMediaProcessor.makeCompactCoverDataUri(it) }
                ?: ""

            val resolvedVariants = if (colorVariants.isNotEmpty()) {
                colorVariants.take(20).mapIndexed { index, variant ->
                    val variantMediaThumb = mediaDrafts
                        ?.firstOrNull {
                            it.thumbnailDataUri.isNotBlank() &&
                                (it.variantColorName.equals(variant.name, ignoreCase = true) ||
                                    (variant.colorHex != 0L && it.variantColorHex == variant.colorHex))
                        }
                        ?.thumbnailDataUri
                        ?.let { AdminMediaProcessor.makeCompactCoverDataUri(it) }
                        ?.takeIf { it.isNotBlank() }
                        ?: variant.coverImageData
                            .takeIf { it.isNotBlank() }
                            ?.let { AdminMediaProcessor.makeCompactCoverDataUri(it) }
                        ?: ""
                    mapOf(
                        "id" to variant.id.ifBlank { "color_$index" }.take(32),
                        "name" to variant.name.trim().take(60),
                        "colorHex" to variant.colorHex,
                        "coverImageData" to variantMediaThumb
                    )
                }
            } else {
                listOf(
                    mapOf(
                        "id" to "primary_finish",
                        "name" to finishName.trim().take(60).ifBlank { "Фирменная отделка" },
                        "colorHex" to finishHex,
                        "coverImageData" to coverCandidate
                    )
                )
            }

            val colRef = db.collection("products")
            val targetDocRef = if (existingId.isNullOrBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "subtitle" to cleanSub,
                        "article" to cleanArticle,
                        "category" to category,
                        "subCategory" to cleanSubCategory,
                        "priceRub" to priceRub,
                        "oldPriceRub" to oldPriceRub.coerceIn(0L, 50000000L),
                        "widthCm" to widthCm.coerceIn(10L, 2000L),
                        "depthCm" to depthCm.coerceIn(10L, 2000L),
                        "heightCm" to heightCm.coerceIn(10L, 2000L),
                        "frameMaterial" to frameMaterial.trim().take(120).ifBlank { "Массив дуба" },
                        "upholsteryMaterial" to upholsteryMaterial.trim().take(120).ifBlank { "Букле премиум" },
                        "badge" to badge.trim().take(40),
                        "imageKey" to imageKey.trim().take(64).ifBlank { "sofa" },
                        "coverImageData" to coverCandidate,
                        "mediaCount" to (mediaDrafts?.size?.toLong() ?: 0L),
                        "finishName" to finishName.trim().take(60).ifBlank { "Фирменная отделка" },
                        "finishHex" to finishHex,
                        "colorVariants" to resolvedVariants,
                        "pickupToday" to pickupToday,
                        "deliveryDays" to deliveryDays.trim().take(40).ifBlank { "1–3 дня" },
                        "description" to description.trim().take(600).ifBlank { "Авторская модель из коллекции ателье «Стиль Моды»." },
                        "stockCount" to stockCount.coerceIn(0L, 100_000L),
                        "published" to published,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                docRef
            } else {
                val docRef = colRef.document(existingId)
                docPath = docRef.path
                val updateMap = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "subtitle" to cleanSub,
                    "article" to cleanArticle,
                    "category" to category,
                    "subCategory" to cleanSubCategory,
                    "priceRub" to priceRub,
                    "oldPriceRub" to oldPriceRub.coerceIn(0L, 50000000L),
                    "widthCm" to widthCm.coerceIn(10L, 2000L),
                    "depthCm" to depthCm.coerceIn(10L, 2000L),
                    "heightCm" to heightCm.coerceIn(10L, 2000L),
                    "frameMaterial" to frameMaterial.trim().take(120).ifBlank { "Массив дуба" },
                    "upholsteryMaterial" to upholsteryMaterial.trim().take(120).ifBlank { "Букле премиум" },
                    "badge" to badge.trim().take(40),
                    "imageKey" to imageKey.trim().take(64).ifBlank { "sofa" },
                    "finishName" to finishName.trim().take(60).ifBlank { "Фирменная отделка" },
                    "finishHex" to finishHex,
                    "colorVariants" to resolvedVariants,
                    "pickupToday" to pickupToday,
                    "deliveryDays" to deliveryDays.trim().take(40).ifBlank { "1–3 дня" },
                    "description" to description.trim().take(600).ifBlank { "Авторская модель из коллекции ателье «Стиль Моды»." },
                    "stockCount" to stockCount.coerceIn(0L, 100_000L),
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (mediaDrafts != null) {
                    updateMap["coverImageData"] = coverCandidate
                    updateMap["mediaCount"] = mediaDrafts.size.toLong()
                }
                docRef.update(updateMap).await()
                docRef
            }

            if (mediaDrafts != null) {
                syncProductMediaSubcollection(targetDocRef.id, mediaDrafts)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleProductPublished(productId: String, published: Boolean): Result<Unit> {
        val docPath = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId)
                .update(
                    mapOf(
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncProductMediaSubcollection(
        productId: String,
        mediaDrafts: List<AdminMediaDraft>
    ) {
        val mediaCol = db.collection("products").document(productId).collection("media")
        val existingDocs = mediaCol.get().await().documents
        val keepIds = mediaDrafts.map { it.id }.toSet()

        val docsToDelete = existingDocs.filter { it.id !in keepIds }
        for (docSnap in docsToDelete) {
            runCatching {
                val chunks = docSnap.reference.collection("chunks").get().await().documents
                chunks.chunked(300).forEach { chunkBatch ->
                    val b = db.batch()
                    chunkBatch.forEach { b.delete(it.reference) }
                    b.commit().await()
                }
            }
        }
        docsToDelete.map { it.reference }.chunked(350).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { ref -> batch.delete(ref) }
            batch.commit().await()
        }

        mediaDrafts.withIndex().chunked(250).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (idx, draft) ->
                val mediaRef = mediaCol.document(draft.id)
                val resolvedChunkCount = if (draft.videoChunks.isNotEmpty()) {
                    draft.videoChunks.size.toLong()
                } else {
                    draft.chunkCount.coerceAtLeast(0L)
                }
                batch.set(
                    mediaRef,
                    mapOf(
                        "productId" to productId,
                        "mediaType" to draft.mediaType,
                        "thumbnailDataUri" to draft.thumbnailDataUri.take(200000),
                        "videoDataUri" to draft.videoDataUri.take(650000),
                        "localUri" to draft.localUri.take(300),
                        "fileName" to draft.fileName.take(100),
                        "mimeType" to draft.mimeType.take(60),
                        "durationMs" to draft.durationMs.coerceAtLeast(0L),
                        "sortOrder" to idx.toLong(),
                        "chunkCount" to resolvedChunkCount,
                        "variantColorName" to draft.variantColorName.trim().take(60),
                        "variantColorHex" to draft.variantColorHex,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

        for (draft in mediaDrafts) {
            if (draft.videoChunks.isNotEmpty()) {
                val chunksCol = mediaCol.document(draft.id).collection("chunks")
                draft.videoChunks.withIndex().chunked(8).forEach { chunkGroup ->
                    val chunkBatch = db.batch()
                    chunkGroup.forEach { (chunkIdx, chunkData) ->
                        chunkBatch.set(
                            chunksCol.document("chunk_$chunkIdx"),
                            mapOf(
                                "productId" to productId,
                                "mediaId" to draft.id,
                                "chunkIndex" to chunkIdx.toLong(),
                                "data" to chunkData.take(580000),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    chunkBatch.commit().await()
                }
            }
        }
    }

    suspend fun duplicateProduct(source: FirestoreProductEntity): Result<Unit> {
        return try {
            val mediaDrafts = if (source.id.isNotBlank()) {
                fetchProductMedia(source.id).mapIndexed { index, m ->
                    val copiedChunks = if (m.chunkCount > 0L) {
                        runCatching {
                            db.collection("products").document(source.id)
                                .collection("media").document(m.id)
                                .collection("chunks").get().await().documents
                                .sortedBy { it.getLong("chunkIndex") ?: 0L }
                                .mapNotNull { it.getString("data") }
                        }.getOrDefault(emptyList())
                    } else emptyList()
                    AdminMediaDraft(
                        id = "${System.currentTimeMillis()}_dup_$index",
                        mediaType = m.mediaType,
                        thumbnailDataUri = m.thumbnailDataUri,
                        videoDataUri = m.videoDataUri,
                        videoChunks = copiedChunks,
                        chunkCount = copiedChunks.size.toLong().coerceAtLeast(m.chunkCount),
                        localUri = m.localUri,
                        fileName = m.fileName,
                        mimeType = m.mimeType,
                        durationMs = m.durationMs,
                        variantColorName = m.variantColorName,
                        variantColorHex = m.variantColorHex
                    )
                }
            } else emptyList()

            val copyArticle = if (source.article.isNotBlank()) {
                "${source.article}-COPY".take(40)
            } else ""

            saveProduct(
                existingId = null,
                title = "${source.title} (копия)".take(120),
                subtitle = source.subtitle,
                article = copyArticle,
                category = source.category,
                subCategory = source.subCategory,
                priceRub = source.priceRub.coerceAtLeast(1000L),
                oldPriceRub = source.oldPriceRub,
                widthCm = source.widthCm,
                depthCm = source.depthCm,
                heightCm = source.heightCm,
                frameMaterial = source.frameMaterial,
                upholsteryMaterial = source.upholsteryMaterial,
                badge = source.badge,
                imageKey = source.imageKey,
                finishName = source.finishName,
                finishHex = source.finishHex,
                colorVariants = source.colorVariants,
                pickupToday = source.pickupToday,
                deliveryDays = source.deliveryDays,
                description = source.description,
                published = false,
                mediaDrafts = mediaDrafts
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val docPath = "products/$productId"
        return try {
            requireUserId()
            val mediaDocs = db.collection("products").document(productId).collection("media").get().await().documents
            for (mediaSnap in mediaDocs) {
                runCatching {
                    val chunks = mediaSnap.reference.collection("chunks").get().await().documents
                    chunks.chunked(300).forEach { chunkBatch ->
                        val b = db.batch()
                        chunkBatch.forEach { b.delete(it.reference) }
                        b.commit().await()
                    }
                }
            }
            mediaDocs.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { d -> batch.delete(d.reference) }
                batch.commit().await()
            }
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        newPaymentStatus: PaymentStatus? = null
    ): Result<OrderStatusUpdateOutcome> {
        val docPath = "orders/$orderId"
        return try {
            val adminUid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newPaymentStatus != null) {
                payload["paymentStatus"] = newPaymentStatus.name
            }
            val orderRef = db.collection("orders").document(orderId)
            orderRef.update(payload).await()

            var pushQueued = false
            var fcmSentCount = 0

            runCatching {
                val orderSnap = orderRef.get().await()
                val orderUserId = orderSnap.getString("userId").orEmpty()
                val orderNumber = orderSnap.getString("orderNumber").orEmpty().ifBlank { orderId.take(8) }
                val pickupCode = orderSnap.getString("pickupCode").orEmpty()
                val resolvedPayStatus = newPaymentStatus?.name
                    ?: orderSnap.getString("paymentStatus").orEmpty().ifBlank { PaymentStatus.PENDING_ON_RECEIPT.name }

                if (orderUserId.isNotBlank()) {
                    val pushRef = db.collection("order_push_requests").document()
                    pushRef.set(
                        mapOf(
                            "orderId" to orderId,
                            "orderNumber" to orderNumber,
                            "userId" to orderUserId,
                            "status" to newStatus.name,
                            "statusLabel" to newStatus.label,
                            "pickupCode" to pickupCode,
                            "paymentStatus" to resolvedPayStatus,
                            "createdByUid" to adminUid,
                            "dispatchState" to "QUEUED",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    pushQueued = true

                    val tokenDocs = db.collection("users").document(orderUserId)
                        .collection("fcm_tokens")
                        .get()
                        .await()
                    val tokens = tokenDocs.documents
                        .filter { it.getBoolean("active") != false }
                        .mapNotNull { it.getString("token")?.takeIf { tok -> tok.isNotBlank() } }

                    if (tokens.isNotEmpty()) {
                        val idToken = auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                        fcmSentCount = dispatchBackendFcmPush(
                            firebaseIdToken = idToken,
                            orderId = orderId,
                            orderNumber = orderNumber,
                            userId = orderUserId,
                            status = newStatus,
                            pickupCode = pickupCode,
                            tokens = tokens
                        )
                        if (fcmSentCount > 0) {
                            pushRef.update("dispatchState", "SENT").await()
                        }
                    }
                }
            }

            Result.success(
                OrderStatusUpdateOutcome(
                    newStatus = newStatus,
                    pushQueued = pushQueued,
                    fcmSentCount = fcmSentCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            if (orderId.isBlank()) return Result.failure(IllegalArgumentException("Order ID is blank"))
            db.collection("orders").document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun dispatchBackendFcmPush(
        firebaseIdToken: String,
        orderId: String,
        orderNumber: String,
        userId: String,
        status: OrderStatus,
        pickupCode: String,
        tokens: List<String>
    ): Int = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$BACKEND_BASE_URL/api/push/order-status")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 4500
                readTimeout = 4500
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                if (firebaseIdToken.isNotBlank()) {
                    setRequestProperty("X-Firebase-Auth", firebaseIdToken)
                }
            }
            val bodyJson = JSONObject().apply {
                put("orderId", orderId)
                put("orderNumber", orderNumber)
                put("userId", userId)
                put("status", status.name)
                put("statusLabel", status.label)
                put("pickupCode", pickupCode)
                put("tokens", JSONArray(tokens))
            }
            conn.outputStream.use { out ->
                out.write(bodyJson.toString().toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val responseText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            conn.disconnect()
            if (code in 200..299 && responseText.isNotBlank()) {
                JSONObject(responseText).optInt("sentCount", 0)
            } else {
                0
            }
        }.getOrDefault(0)
    }

    suspend fun updateStoreSettings(
        storeName: String,
        supportPhone: String,
        supportEmail: String,
        freeDeliveryThresholdRub: Long = 0L,
        deliveryFeeRub: Long = 0L,
        promoCodeLabel: String,
        globalDiscountPercent: Long = 0L,
        promoEnabled: Boolean = false,
        whatsapp: String = "",
        viber: String = "",
        telegram: String = "",
        facebook: String = "",
        instagram: String = "",
        pinterest: String = "",
        youtube: String = "",
        linkedin: String = "",
        tiktok: String = ""
    ): Result<Unit> {
        val docPath = "store_settings/main"
        return try {
            requireUserId()
            require(storeName.trim().isNotEmpty()) { "Название магазина не может быть пустым" }
            db.collection("store_settings").document("main").set(
                mapOf(
                    "storeName" to storeName.trim().take(80),
                    "supportPhone" to supportPhone.trim().take(30),
                    "supportEmail" to supportEmail.trim().take(120),
                    "freeDeliveryThresholdRub" to freeDeliveryThresholdRub.coerceIn(0L, 50000000L),
                    "deliveryFeeRub" to deliveryFeeRub.coerceIn(0L, 500000L),
                    "promoCodeLabel" to promoCodeLabel.trim().take(40),
                    "globalDiscountPercent" to globalDiscountPercent.coerceIn(0L, 90L),
                    "promoEnabled" to promoEnabled,
                    "whatsapp" to whatsapp.trim().take(200),
                    "viber" to viber.trim().take(200),
                    "telegram" to telegram.trim().take(200),
                    "facebook" to facebook.trim().take(200),
                    "instagram" to instagram.trim().take(200),
                    "pinterest" to pinterest.trim().take(200),
                    "youtube" to youtube.trim().take(200),
                    "linkedin" to linkedin.trim().take(200),
                    "tiktok" to tiktok.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun loadPlayableSliderVideoUri(
        context: Context,
        sliderId: String?,
        draft: AdminMediaDraft
    ): Uri? {
        val ext = when {
            draft.mimeType.contains("webm", ignoreCase = true) || draft.fileName.endsWith(".webm", true) -> "webm"
            draft.mimeType.contains("matroska", ignoreCase = true) || draft.fileName.endsWith(".mkv", true) -> "mkv"
            draft.mimeType.contains("quicktime", ignoreCase = true) || draft.fileName.endsWith(".mov", true) -> "mov"
            else -> "mp4"
        }
        val safeId = (sliderId ?: draft.id).ifBlank { "slider_clip" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

        if (draft.localUri.isNotBlank()) {
            val parsed = runCatching { Uri.parse(draft.localUri) }.getOrNull()
            if (parsed != null) {
                val scheme = parsed.scheme?.lowercase().orEmpty()
                val readable = when (scheme) {
                    "http", "https" -> true
                    "file" -> parsed.path?.let { File(it).canRead() } == true
                    "content" -> withContext(Dispatchers.IO) {
                        runCatching { context.contentResolver.openAssetFileDescriptor(parsed, "r")?.use { true } ?: false }.getOrDefault(false)
                    }
                    else -> false
                }
                if (readable) return parsed
            }
        }

        if (draft.videoDataUri.startsWith("data:", ignoreCase = true)) {
            val comma = draft.videoDataUri.indexOf(',')
            if (comma > 0 && comma < draft.videoDataUri.lastIndex) {
                val decoded = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = Base64.decode(draft.videoDataUri.substring(comma + 1), Base64.DEFAULT)
                        if (bytes.isEmpty()) return@runCatching null
                        val outFile = File(context.cacheDir, "admin_slider_inline_$safeId.$ext")
                        outFile.writeBytes(bytes)
                        Uri.fromFile(outFile)
                    }.getOrNull()
                }
                if (decoded != null) return decoded
            }
        }

        if (draft.videoChunks.isNotEmpty()) {
            val decoded = withContext(Dispatchers.IO) {
                runCatching {
                    val outFile = File(context.cacheDir, "admin_slider_draft_$safeId.$ext")
                    FileOutputStream(outFile).use { fos ->
                        draft.videoChunks.forEach { b64 ->
                            if (b64.isNotBlank()) fos.write(Base64.decode(b64, Base64.DEFAULT))
                        }
                        fos.flush()
                    }
                    if (outFile.length() > 0L) Uri.fromFile(outFile) else null
                }.getOrNull()
            }
            if (decoded != null) return decoded
        }

        if (!sliderId.isNullOrBlank()) {
            val cached = File(context.cacheDir, "admin_slider_remote_$safeId.$ext")
            if (cached.exists() && cached.length() > 0L) return Uri.fromFile(cached)
            val remote = runCatching {
                requireUserId()
                val chunksSnap = db.collection("sliders").document(sliderId)
                    .collection("chunks").get().await()
                val ordered = chunksSnap.documents.sortedBy { it.getLong("chunkIndex") ?: 0L }
                if (ordered.isEmpty()) return@runCatching null
                withContext(Dispatchers.IO) {
                    val tmp = File(context.cacheDir, "admin_slider_remote_$safeId.$ext.tmp")
                    FileOutputStream(tmp).use { fos ->
                        ordered.forEach { doc ->
                            val b64 = doc.getString("data").orEmpty()
                            if (b64.isNotBlank()) fos.write(Base64.decode(b64, Base64.DEFAULT))
                        }
                        fos.flush()
                    }
                    if (tmp.length() > 0L) {
                        if (cached.exists()) cached.delete()
                        if (!tmp.renameTo(cached)) {
                            tmp.copyTo(cached, overwrite = true)
                            tmp.delete()
                        }
                        Uri.fromFile(cached)
                    } else {
                        tmp.delete()
                        null
                    }
                }
            }.getOrNull()
            if (remote != null) return remote
        }
        return null
    }

    suspend fun saveSlider(
        existingId: String?,
        mediaDraft: AdminMediaDraft?,
        existingMediaType: String = "IMAGE",
        existingBgImageData: String = "",
        existingBgVideoDataUri: String = "",
        existingVideoChunkCount: Long = 0L,
        existingVideoFileName: String = "",
        existingVideoMimeType: String = "",
        headingText: String,
        headingSize: SliderHeadingSize,
        headingColorHex: Long,
        descriptionText: String,
        descriptionColorHex: Long,
        ctaLabel: String,
        ctaAction: SliderCtaAction,
        ctaProductId: String = "",
        ctaProductTitle: String = "",
        ctaCategory: String = "",
        ctaPromoCode: String = "",
        ctaExternalUrl: String = "",
        discountBadge: String,
        slideDurationSeconds: Long,
        sortOrder: Long,
        published: Boolean
    ): Result<Unit> {
        var docPath = "sliders"
        return try {
            val uid = requireUserId()
            val cleanHeading = headingText.trim().take(160)
            val cleanDesc = descriptionText.trim().take(400)
            require(cleanHeading.isNotEmpty() || cleanDesc.isNotEmpty()) {
                "Укажите заголовок или описание слайдера"
            }

            val resolvedMediaType = if (mediaDraft != null) {
                if (mediaDraft.mediaType == "VIDEO") "VIDEO" else "IMAGE"
            } else {
                if (existingMediaType == "VIDEO") "VIDEO" else "IMAGE"
            }
            val resolvedBgImage = (mediaDraft?.thumbnailDataUri ?: existingBgImageData).take(215_000)
            val resolvedBgVideo = if (mediaDraft != null) {
                mediaDraft.videoDataUri.take(650_000)
            } else {
                existingBgVideoDataUri.take(650_000)
            }
            val resolvedChunks = mediaDraft?.videoChunks ?: emptyList()
            val resolvedChunkCount = when {
                mediaDraft == null -> existingVideoChunkCount.coerceIn(0L, 100L)
                resolvedMediaType != "VIDEO" -> 0L
                resolvedChunks.isNotEmpty() -> resolvedChunks.size.toLong().coerceIn(0L, 100L)
                else -> mediaDraft.chunkCount.coerceIn(0L, 100L)
            }
            val resolvedFileName = (mediaDraft?.fileName ?: existingVideoFileName).take(120)
            val resolvedMimeType = (mediaDraft?.mimeType ?: existingVideoMimeType).take(80)
            val cleanCta = ctaLabel.trim().ifBlank { "Далее" }.take(40)
            val cleanProductId = if (ctaAction == SliderCtaAction.PRODUCT) ctaProductId.trim().take(128) else ""
            val cleanProductTitle = if (ctaAction == SliderCtaAction.PRODUCT) ctaProductTitle.trim().take(160) else ""
            val cleanCategory = if (ctaAction == SliderCtaAction.CATEGORY) ctaCategory.trim().uppercase().take(40) else ""
            val cleanPromoCode = if (ctaAction == SliderCtaAction.PROMO_CART) ctaPromoCode.trim().uppercase().take(40) else ""
            val rawUrl = if (ctaAction == SliderCtaAction.EXTERNAL_URL) ctaExternalUrl.trim().take(500) else ""
            val cleanExternalUrl = if (rawUrl.isNotEmpty() && !rawUrl.startsWith("http://", true) && !rawUrl.startsWith("https://", true)) {
                "https://$rawUrl"
            } else rawUrl
            if (ctaAction == SliderCtaAction.PRODUCT) {
                require(cleanProductId.isNotEmpty()) { "Выберите товар для ссылки кнопки" }
            }
            if (ctaAction == SliderCtaAction.CATEGORY) {
                require(
                    cleanCategory in setOf(
                        "HALLWAY", "BATHROOM", "KITCHEN", "BEDROOM", "LIVING_ROOM",
                        "KIDS_ROOM", "MIRRORS", "LOUNGE_HALL", "LIGHTING", "STORAGE", "BAR",
                        "SOFAS", "CHAIRS", "TABLES", "BEDS"
                    )
                ) {
                    "Выберите категорию каталога"
                }
            }
            if (ctaAction == SliderCtaAction.EXTERNAL_URL) {
                require(cleanExternalUrl.startsWith("http://", true) || cleanExternalUrl.startsWith("https://", true)) {
                    "Укажите ссылку вида https://..."
                }
            }
            val cleanBadge = discountBadge.trim().take(40)
            val safeDuration = slideDurationSeconds.coerceIn(10L, 15L)
            val safeOrder = sortOrder.coerceIn(0L, 10000L)

            val colRef = db.collection("sliders")
            val targetRef = if (existingId.isNullOrBlank()) {
                val docRef = colRef.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "mediaType" to resolvedMediaType,
                        "backgroundImageData" to resolvedBgImage,
                        "backgroundVideoDataUri" to resolvedBgVideo,
                        "videoChunkCount" to resolvedChunkCount,
                        "videoFileName" to resolvedFileName,
                        "videoMimeType" to resolvedMimeType,
                        "headingText" to cleanHeading,
                        "headingSize" to headingSize.name,
                        "headingColorHex" to headingColorHex,
                        "descriptionText" to cleanDesc,
                        "descriptionColorHex" to descriptionColorHex,
                        "ctaLabel" to cleanCta,
                        "ctaAction" to ctaAction.name,
                        "ctaProductId" to cleanProductId,
                        "ctaProductTitle" to cleanProductTitle,
                        "ctaCategory" to cleanCategory,
                        "ctaPromoCode" to cleanPromoCode,
                        "ctaExternalUrl" to cleanExternalUrl,
                        "discountBadge" to cleanBadge,
                        "slideDurationSeconds" to safeDuration,
                        "sortOrder" to safeOrder,
                        "published" to published,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                docRef
            } else {
                val docRef = colRef.document(existingId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "mediaType" to resolvedMediaType,
                        "backgroundImageData" to resolvedBgImage,
                        "backgroundVideoDataUri" to resolvedBgVideo,
                        "videoChunkCount" to resolvedChunkCount,
                        "videoFileName" to resolvedFileName,
                        "videoMimeType" to resolvedMimeType,
                        "headingText" to cleanHeading,
                        "headingSize" to headingSize.name,
                        "headingColorHex" to headingColorHex,
                        "descriptionText" to cleanDesc,
                        "descriptionColorHex" to descriptionColorHex,
                        "ctaLabel" to cleanCta,
                        "ctaAction" to ctaAction.name,
                        "ctaProductId" to cleanProductId,
                        "ctaProductTitle" to cleanProductTitle,
                        "ctaCategory" to cleanCategory,
                        "ctaPromoCode" to cleanPromoCode,
                        "ctaExternalUrl" to cleanExternalUrl,
                        "discountBadge" to cleanBadge,
                        "slideDurationSeconds" to safeDuration,
                        "sortOrder" to safeOrder,
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                docRef
            }

            if (mediaDraft != null) {
                val chunksCol = targetRef.collection("chunks")
                val oldChunks = runCatching { chunksCol.get().await().documents }.getOrDefault(emptyList())
                oldChunks.chunked(250).forEach { batchDocs ->
                    val b = db.batch()
                    batchDocs.forEach { b.delete(it.reference) }
                    b.commit().await()
                }
                if (resolvedMediaType == "VIDEO" && resolvedChunks.isNotEmpty()) {
                    resolvedChunks.withIndex().chunked(8).forEach { group ->
                        val chunkBatch = db.batch()
                        group.forEach { (idx, chunkB64) ->
                            chunkBatch.set(
                                chunksCol.document("chunk_$idx"),
                                mapOf(
                                    "sliderId" to targetRef.id,
                                    "chunkIndex" to idx.toLong(),
                                    "data" to chunkB64.take(580_000),
                                    "createdAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        chunkBatch.commit().await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun swapSliderOrder(
        orderedIdsWithNewSort: List<Pair<String, Long>>
    ): Result<Unit> {
        return try {
            requireUserId()
            if (orderedIdsWithNewSort.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            orderedIdsWithNewSort.forEach { (id, order) ->
                if (id.isNotBlank()) {
                    batch.update(
                        db.collection("sliders").document(id),
                        mapOf(
                            "sortOrder" to order.coerceIn(0L, 10000L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sliders")
            Result.failure(e)
        }
    }

    suspend fun duplicateSlider(source: HeroSliderEntity, nextSortOrder: Long): Result<Unit> {
        return try {
            requireUserId()
            val copiedChunks = if (source.mediaType.equals("VIDEO", true) && source.id.isNotBlank() && source.videoChunkCount > 0L) {
                runCatching {
                    db.collection("sliders").document(source.id).collection("chunks").get().await().documents
                        .sortedBy { it.getLong("chunkIndex") ?: 0L }
                        .mapNotNull { it.getString("data") }
                }.getOrDefault(emptyList())
            } else emptyList()

            val draft = if (copiedChunks.isNotEmpty()) {
                AdminMediaDraft(
                    id = "${System.currentTimeMillis()}_dup_slide",
                    mediaType = "VIDEO",
                    thumbnailDataUri = source.backgroundImageData,
                    videoDataUri = source.backgroundVideoDataUri,
                    videoChunks = copiedChunks,
                    chunkCount = copiedChunks.size.toLong(),
                    fileName = source.videoFileName,
                    mimeType = source.videoMimeType
                )
            } else null

            saveSlider(
                existingId = null,
                mediaDraft = draft,
                existingMediaType = source.mediaType,
                existingBgImageData = source.backgroundImageData,
                existingBgVideoDataUri = source.backgroundVideoDataUri,
                existingVideoChunkCount = source.videoChunkCount,
                existingVideoFileName = source.videoFileName,
                existingVideoMimeType = source.videoMimeType,
                headingText = "${source.headingText} (копия)".trim().take(160),
                headingSize = SliderHeadingSize.safeParse(source.headingSize),
                headingColorHex = source.headingColorHex,
                descriptionText = source.descriptionText,
                descriptionColorHex = source.descriptionColorHex,
                ctaLabel = source.ctaLabel,
                ctaAction = SliderCtaAction.safeParse(source.ctaAction),
                ctaProductId = source.ctaProductId,
                ctaProductTitle = source.ctaProductTitle,
                ctaCategory = source.ctaCategory,
                ctaPromoCode = source.ctaPromoCode,
                ctaExternalUrl = source.ctaExternalUrl,
                discountBadge = source.discountBadge,
                slideDurationSeconds = source.slideDurationSeconds,
                sortOrder = nextSortOrder.coerceIn(0L, 10000L),
                published = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleSliderPublished(sliderId: String, published: Boolean): Result<Unit> {
        val docPath = "sliders/$sliderId"
        return try {
            requireUserId()
            db.collection("sliders").document(sliderId)
                .update(
                    mapOf(
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSlider(sliderId: String): Result<Unit> {
        val docPath = "sliders/$sliderId"
        return try {
            requireUserId()
            val sliderRef = db.collection("sliders").document(sliderId)
            val chunks = runCatching { sliderRef.collection("chunks").get().await().documents }.getOrDefault(emptyList())
            chunks.chunked(250).forEach { group ->
                val batch = db.batch()
                group.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            sliderRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    companion object {
        private const val BACKEND_BASE_URL = "https://fashionstylee.duckdns.org"
    }
}
