package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.data.model.CartItemEntity
import com.example.data.model.FavoriteItemEntity
import com.example.data.model.FirestoreProductEntity
import com.example.data.model.FulfillmentType
import com.example.data.model.FurnitureFinish
import com.example.data.model.FurnitureProduct
import com.example.data.model.HeroSliderEntity
import com.example.data.model.MaskedCardEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductMediaEntity
import com.example.data.model.SavedAddressEntity
import com.example.data.model.StoreAddressEntity
import com.example.data.model.StoreSettingsEntity
import com.example.data.model.UserProfile
import com.example.data.model.formatStructuredDeliveryAddress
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
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Требуется авторизация через Google")
        }
        return uid
    }

    fun observePublishedProducts(): Flow<List<FirestoreProductEntity>> = flow {
        requireUserId()
        val query = db.collection("products").whereEqualTo("published", true)
        emitAll(
            query.snapshots()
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
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "products")
                    }
                    throw error
                }
        )
    }

    fun observePublishedSliders(): Flow<List<HeroSliderEntity>> = flow {
        requireUserId()
        val query = db.collection("sliders").whereEqualTo("published", true)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HeroSliderEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun loadPlayableSliderVideoUri(context: Context, slider: HeroSliderEntity): Uri? {
        if (!slider.mediaType.equals("VIDEO", ignoreCase = true)) return null
        val ext = videoExtensionFor(slider.videoMimeType, slider.videoFileName)
        val safeId = slider.id.ifBlank { "hero_slider" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

        if (slider.backgroundVideoDataUri.startsWith("data:", ignoreCase = true)) {
            val comma = slider.backgroundVideoDataUri.indexOf(',')
            if (comma > 0 && comma < slider.backgroundVideoDataUri.lastIndex) {
                val decodedUri = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = Base64.decode(slider.backgroundVideoDataUri.substring(comma + 1), Base64.DEFAULT)
                        if (bytes.isEmpty()) return@runCatching null
                        val outFile = File(context.cacheDir, "customer_slider_$safeId.$ext")
                        val tmpFile = File(context.cacheDir, "customer_slider_$safeId.$ext.tmp")
                        tmpFile.writeBytes(bytes)
                        if (outFile.exists()) outFile.delete()
                        if (!tmpFile.renameTo(outFile)) {
                            outFile.writeBytes(bytes)
                            tmpFile.delete()
                        }
                        Uri.fromFile(outFile)
                    }.getOrNull()
                }
                if (decodedUri != null) return decodedUri
            }
        }

        if (slider.id.isNotBlank() && (slider.videoChunkCount > 0L || slider.backgroundVideoDataUri.isBlank())) {
            val cachedFile = File(context.cacheDir, "customer_slider_chunked_$safeId.$ext")
            if (cachedFile.exists() && cachedFile.length() > 0L) {
                return Uri.fromFile(cachedFile)
            }
            val loaded = runCatching {
                requireUserId()
                val chunksSnap = db.collection("sliders")
                    .document(slider.id)
                    .collection("chunks")
                    .get()
                    .await()
                val ordered = chunksSnap.documents.sortedBy { it.getLong("chunkIndex") ?: 0L }
                if (ordered.isEmpty()) return@runCatching null
                withContext(Dispatchers.IO) {
                    val tmpFile = File(context.cacheDir, "customer_slider_chunked_$safeId.$ext.tmp")
                    if (tmpFile.exists()) tmpFile.delete()
                    try {
                        var totalWritten = 0L
                        FileOutputStream(tmpFile).use { fos ->
                            ordered.forEach { doc ->
                                val b64 = doc.getString("data").orEmpty()
                                if (b64.isNotBlank()) {
                                    val chunkBytes = Base64.decode(b64, Base64.DEFAULT)
                                    if (chunkBytes.isNotEmpty()) {
                                        fos.write(chunkBytes)
                                        totalWritten += chunkBytes.size
                                    }
                                }
                            }
                            fos.flush()
                        }
                        if (totalWritten <= 0L) {
                            tmpFile.delete()
                            return@withContext null
                        }
                        if (cachedFile.exists()) cachedFile.delete()
                        if (!tmpFile.renameTo(cachedFile)) {
                            tmpFile.copyTo(cachedFile, overwrite = true)
                            tmpFile.delete()
                        }
                        Uri.fromFile(cachedFile)
                    } catch (e: Exception) {
                        tmpFile.delete()
                        throw e
                    }
                }
            }.getOrNull()
            if (loaded != null) return loaded
        }
        return null
    }

    fun observeProductMedia(productId: String): Flow<List<ProductMediaEntity>> = flow {
        requireUserId()
        if (productId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val colRef = db.collection("products").document(productId).collection("media")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProductMediaEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    private fun videoExtensionFor(mimeType: String, fileName: String): String {
        val lowerMime = mimeType.lowercase()
        val lowerName = fileName.lowercase()
        return when {
            lowerMime.contains("webm") || lowerName.endsWith(".webm") -> "webm"
            lowerMime.contains("matroska") || lowerName.endsWith(".mkv") -> "mkv"
            lowerMime.contains("quicktime") || lowerName.endsWith(".mov") -> "mov"
            lowerMime.contains("3gpp") || lowerName.endsWith(".3gp") -> "3gp"
            else -> "mp4"
        }
    }

    fun invalidateCachedVideo(context: Context, media: ProductMediaEntity) {
        val ext = videoExtensionFor(media.mimeType, media.fileName)
        val safeMediaId = media.id.ifBlank { "clip" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeProdId = media.productId.ifBlank { "prod" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        runCatching { File(context.cacheDir, "prod_video_$safeMediaId.$ext").delete() }
        runCatching { File(context.cacheDir, "prod_chunked_${safeProdId}_$safeMediaId.$ext").delete() }
        runCatching { File(context.cacheDir, "prod_chunked_${media.productId}_${media.id}.mp4").delete() }
    }

    suspend fun loadPlayableVideoUri(context: Context, media: ProductMediaEntity): Uri? {
        val ext = videoExtensionFor(media.mimeType, media.fileName)
        val safeMediaId = media.id.ifBlank { "clip" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeProdId = media.productId.ifBlank { "prod" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

        if (media.videoDataUri.startsWith("data:", ignoreCase = true)) {
            val comma = media.videoDataUri.indexOf(',')
            if (comma > 0 && comma < media.videoDataUri.lastIndex) {
                val decodedUri = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = Base64.decode(media.videoDataUri.substring(comma + 1), Base64.DEFAULT)
                        if (bytes.isEmpty()) return@runCatching null
                        val outFile = File(context.cacheDir, "prod_video_$safeMediaId.$ext")
                        val tmpFile = File(context.cacheDir, "prod_video_$safeMediaId.$ext.tmp")
                        tmpFile.writeBytes(bytes)
                        if (outFile.exists()) outFile.delete()
                        if (!tmpFile.renameTo(outFile)) {
                            outFile.writeBytes(bytes)
                            tmpFile.delete()
                        }
                        Uri.fromFile(outFile)
                    }.getOrNull()
                }
                if (decodedUri != null) return decodedUri
            }
        }

        if (media.productId.isNotBlank() && media.id.isNotBlank() &&
            (media.chunkCount > 0L || media.videoDataUri.isBlank())
        ) {
            val cachedFile = File(context.cacheDir, "prod_chunked_${safeProdId}_$safeMediaId.$ext")
            if (cachedFile.exists() && cachedFile.length() > 0L) {
                return Uri.fromFile(cachedFile)
            }
            val loaded = runCatching {
                requireUserId()
                val chunksSnap = db.collection("products")
                    .document(media.productId)
                    .collection("media")
                    .document(media.id)
                    .collection("chunks")
                    .get()
                    .await()
                val ordered = chunksSnap.documents.sortedBy { it.getLong("chunkIndex") ?: 0L }
                if (ordered.isEmpty()) return@runCatching null
                withContext(Dispatchers.IO) {
                    val tmpFile = File(context.cacheDir, "prod_chunked_${safeProdId}_$safeMediaId.$ext.tmp")
                    if (tmpFile.exists()) tmpFile.delete()
                    try {
                        var totalWritten = 0L
                        FileOutputStream(tmpFile).use { fos ->
                            ordered.forEach { doc ->
                                val b64 = doc.getString("data").orEmpty()
                                if (b64.isNotBlank()) {
                                    val chunkBytes = Base64.decode(b64, Base64.DEFAULT)
                                    if (chunkBytes.isNotEmpty()) {
                                        fos.write(chunkBytes)
                                        totalWritten += chunkBytes.size
                                    }
                                }
                            }
                            fos.flush()
                        }
                        if (totalWritten <= 0L) {
                            tmpFile.delete()
                            return@withContext null
                        }
                        if (cachedFile.exists()) cachedFile.delete()
                        if (!tmpFile.renameTo(cachedFile)) {
                            tmpFile.copyTo(cachedFile, overwrite = true)
                            tmpFile.delete()
                        }
                        Uri.fromFile(cachedFile)
                    } catch (e: Exception) {
                        tmpFile.delete()
                        throw e
                    }
                }
            }.getOrNull()
            if (loaded != null) return loaded
        }

        if (media.localUri.isNotBlank()) {
            val parsed = runCatching { Uri.parse(media.localUri) }.getOrNull() ?: return null
            val scheme = parsed.scheme?.lowercase().orEmpty()
            if (scheme == "http" || scheme == "https") {
                return parsed
            }
            if (scheme == "file" && parsed.path?.let { File(it).canRead() } == true) {
                return parsed
            }
            if (scheme == "content") {
                val readable = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openAssetFileDescriptor(parsed, "r")?.use { true } ?: false
                    }.getOrDefault(false)
                }
                if (readable) return parsed
            }
        }
        return null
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
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun refreshAll(userId: String) {
        val uid = runCatching { requireUserId() }.getOrNull() ?: return
        if (uid != userId) return
        runCatching { db.collection("products").whereEqualTo("published", true).get().await() }
        runCatching { db.collection("sliders").whereEqualTo("published", true).get().await() }
        runCatching { db.collection("store_settings").document("main").get().await() }
        runCatching { db.collection("store_addresses").get().await() }
        runCatching { db.collection("users").document(uid).get().await() }
        runCatching { db.collection("users").document(uid).collection("addresses").get().await() }
        runCatching { db.collection("users").document(uid).collection("cards").get().await() }
        runCatching { db.collection("users").document(uid).collection("favorites").get().await() }
        runCatching { db.collection("users").document(uid).collection("cart").get().await() }
        runCatching { db.collection("orders").whereEqualTo("userId", uid).get().await() }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeSavedAddresses(userId: String): Flow<List<SavedAddressEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = db.collection("users").document(uid).collection("addresses")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedAddressEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.primaryFlag }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeMaskedCards(userId: String): Flow<List<MaskedCardEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = db.collection("users").document(uid).collection("cards")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MaskedCardEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.primaryFlag }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeCart(userId: String): Flow<List<CartItemEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = db.collection("users").document(uid).collection("cart")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CartItemEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeFavorites(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val colRef = db.collection("users").document(uid).collection("favorites")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FavoriteItemEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.productId }
                        .toSet()
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<OrderEntity>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val query = db.collection("orders").whereEqualTo("userId", uid)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OrderEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val user = auth.currentUser
                val safeName = (user?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Покупатель Стиль Моды").take(80)
                val safeEmail = (user?.email?.trim() ?: "").take(120)
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "phone" to "",
                        "avatarDataUri" to "",
                        "country" to "",
                        "region" to "",
                        "city" to "",
                        "village" to "",
                        "street" to "",
                        "houseNumber" to "",
                        "houseDrop" to "",
                        "building" to "",
                        "floor" to "",
                        "apartment" to "",
                        "defaultAddress" to "",
                        "preferredShowroomId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAvatar(
        userId: String,
        avatarDataUri: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanAvatar = avatarDataUri.trim().take(120000)
            db.collection("users").document(uid).update(
                mapOf(
                    "avatarDataUri" to cleanAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        phone: String,
        country: String,
        region: String,
        city: String,
        village: String,
        street: String,
        houseNumber: String,
        houseDrop: String,
        building: String,
        floor: String,
        apartment: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = displayName.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) { "Введите корректное имя (1–80 символов)" }
            val cleanCountry = country.trim().take(60)
            val cleanRegion = region.trim().take(80)
            val cleanCity = city.trim().take(60)
            val cleanVillage = village.trim().take(60)
            val cleanStreet = street.trim().take(120)
            val cleanHouse = houseNumber.trim().take(32)
            val cleanDrop = houseDrop.trim().take(24)
            val cleanBuilding = building.trim().take(32)
            val cleanFloor = floor.trim().take(16)
            val cleanApartment = apartment.trim().take(24)
            val formatted = formatStructuredDeliveryAddress(
                country = cleanCountry,
                region = cleanRegion,
                city = cleanCity,
                village = cleanVillage,
                street = cleanStreet,
                houseNumber = cleanHouse,
                houseDrop = cleanDrop,
                building = cleanBuilding,
                floor = cleanFloor,
                apartment = cleanApartment
            ).take(260)

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "phone" to phone.trim().take(30),
                    "country" to cleanCountry,
                    "region" to cleanRegion,
                    "city" to cleanCity,
                    "village" to cleanVillage,
                    "street" to cleanStreet,
                    "houseNumber" to cleanHouse,
                    "houseDrop" to cleanDrop,
                    "building" to cleanBuilding,
                    "floor" to cleanFloor,
                    "apartment" to cleanApartment,
                    "defaultAddress" to formatted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addSavedAddress(
        label: String,
        country: String,
        region: String,
        city: String,
        village: String,
        street: String,
        houseNumber: String,
        houseDrop: String,
        building: String,
        floor: String,
        apartment: String,
        entranceNote: String,
        primaryFlag: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/addresses"
        return try {
            val uid = requireUserId()
            val cleanLabel = label.trim().take(40)
            val cleanCountry = country.trim().take(60)
            val cleanRegion = region.trim().take(80)
            val cleanCity = city.trim().take(60)
            val cleanVillage = village.trim().take(60)
            val cleanStreet = street.trim().take(160)
            val cleanHouse = houseNumber.trim().take(32)
            val cleanDrop = houseDrop.trim().take(24)
            val cleanBuilding = building.trim().take(32)
            val cleanFloor = floor.trim().take(16)
            require(
                cleanLabel.isNotEmpty() &&
                    (cleanCity.isNotEmpty() || cleanVillage.isNotEmpty()) &&
                    cleanStreet.isNotEmpty()
            ) {
                "Заполните название, город/село и улицу"
            }
            val colRef = db.collection("users").document(uid).collection("addresses")
            val docRef = colRef.document()
            docPath = docRef.path
            val batch = db.batch()
            if (primaryFlag) {
                val existingSnap = colRef.get().await()
                existingSnap.documents.forEach { d ->
                    batch.update(d.reference, mapOf("primaryFlag" to false, "updatedAt" to FieldValue.serverTimestamp()))
                }
            }
            batch.set(
                docRef,
                mapOf(
                    "label" to cleanLabel,
                    "country" to cleanCountry,
                    "region" to cleanRegion,
                    "city" to cleanCity,
                    "village" to cleanVillage,
                    "street" to cleanStreet,
                    "houseNumber" to cleanHouse,
                    "houseDrop" to cleanDrop,
                    "building" to cleanBuilding,
                    "floor" to cleanFloor,
                    "apartment" to apartment.trim().take(30),
                    "entranceNote" to entranceNote.trim().take(160),
                    "primaryFlag" to primaryFlag,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedAddress(addressId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/addresses/$addressId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("addresses").document(addressId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMaskedCard(
        rawCardNumber: String,
        expiry: String,
        holderName: String,
        cvc: String,
        primaryFlag: Boolean
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/cards"
        return try {
            val uid = requireUserId()
            val digits = rawCardNumber.filter { it.isDigit() }
            require(digits.length == 16) { "Введите 16 цифр номера карты" }
            var luhnSum = 0
            var doubleDigit = false
            for (i in digits.lastIndex downTo 0) {
                var d = digits[i] - '0'
                if (doubleDigit) {
                    d *= 2
                    if (d > 9) d -= 9
                }
                luhnSum += d
                doubleDigit = !doubleDigit
            }
            require(luhnSum % 10 == 0) { "Проверьте номер карты (ошибка контрольной суммы)" }
            val expiryDigits = expiry.filter { it.isDigit() }
            val cleanExpiry = when {
                Regex("^[0-9]{2}/[0-9]{2}$").matches(expiry.trim()) -> expiry.trim()
                expiryDigits.length == 4 -> "${expiryDigits.take(2)}/${expiryDigits.drop(2)}"
                else -> expiry.trim()
            }
            require(Regex("^[0-9]{2}/[0-9]{2}$").matches(cleanExpiry)) { "Укажите срок в формате ММ/ГГ" }
            val month = cleanExpiry.substringBefore('/').toIntOrNull() ?: 0
            val yearTwo = cleanExpiry.substringAfter('/').toIntOrNull() ?: -1
            require(month in 1..12) { "Месяц срока действия должен быть от 01 до 12" }
            val cal = java.util.Calendar.getInstance()
            val curYear = cal.get(java.util.Calendar.YEAR) % 100
            val curMonth = cal.get(java.util.Calendar.MONTH) + 1
            require(yearTwo > curYear || (yearTwo == curYear && month >= curMonth)) {
                "Срок действия карты истёк"
            }
            val cvcDigits = cvc.filter { it.isDigit() }
            require(cvcDigits.length in 3..4) { "Введите 3 или 4 цифры CVC/CVV" }
            val cleanHolder = holderName.trim().uppercase().take(60)
            require(cleanHolder.length >= 2) { "Укажите имя и фамилию владельца карты" }

            val prefix4 = digits.take(4).toIntOrNull() ?: 0
            val brand = when {
                prefix4 in 2200..2204 -> "Мир"
                digits.startsWith("4") -> "Visa"
                else -> "Mastercard"
            }
            val last4 = digits.takeLast(4)

            val colRef = db.collection("users").document(uid).collection("cards")
            val docRef = colRef.document()
            docPath = docRef.path
            val batch = db.batch()
            if (primaryFlag) {
                val existingSnap = colRef.get().await()
                existingSnap.documents.forEach { d ->
                    batch.update(d.reference, mapOf("primaryFlag" to false, "updatedAt" to FieldValue.serverTimestamp()))
                }
            }
            batch.set(
                docRef,
                mapOf(
                    "brand" to brand,
                    "last4" to last4,
                    "expiry" to cleanExpiry,
                    "holderName" to cleanHolder,
                    "primaryFlag" to primaryFlag,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMaskedCard(cardId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/cards/$cardId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("cards").document(cardId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addToCart(product: FurnitureProduct, finish: FurnitureFinish): Result<Unit> {
        val safeProdId = product.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeFinishId = finish.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val cartItemId = "${safeProdId}_${safeFinishId}".take(128)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val currentQty = (existing.getLong("quantity") ?: 1L).coerceIn(1L, 50L)
                val nextQty = (currentQty + 1L).coerceAtMost(50L)
                docRef.update(
                    mapOf(
                        "quantity" to nextQty,
                        "selectedFinish" to finish.name.take(60),
                        "selectedFinishHex" to finish.colorHex,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "productId" to product.id.take(64),
                        "title" to product.title.take(120),
                        "article" to product.article.trim().take(40),
                        "category" to product.category.label.take(40),
                        "selectedFinish" to finish.name.take(60),
                        "selectedFinishHex" to finish.colorHex,
                        "unitPriceRub" to product.priceRub,
                        "quantity" to 1L,
                        "imageKey" to product.imageKey.take(64),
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

    suspend fun updateCartQuantity(cartItemId: String, newQuantity: Long): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            require(cartItemId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
            docPath = docRef.path
            if (newQuantity <= 0L) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1L, 50L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(productId: String, currentlyFavorite: Boolean): Result<Unit> {
        val safeProdId = productId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/favorites/$safeProdId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("favorites").document(safeProdId)
            docPath = docRef.path
            if (currentlyFavorite) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "productId" to safeProdId,
                        "createdAt" to FieldValue.serverTimestamp()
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

    suspend fun placeOrder(
        cartItems: List<CartItemEntity>,
        fulfillmentType: FulfillmentType,
        recipientName: String,
        recipientPhone: String,
        recipientEmail: String,
        deliveryAddress: String,
        country: String,
        region: String,
        city: String,
        village: String,
        street: String,
        houseNumber: String,
        houseDrop: String,
        building: String,
        floor: String,
        apartment: String,
        pickupShowroomId: String,
        pickupShowroomName: String,
        deliverySlot: String,
        paymentMethod: PaymentMethod,
        selectedCard: MaskedCardEntity?,
        promoCode: String,
        subtotalRub: Long,
        discountRub: Long,
        deliveryFeeRub: Long,
        totalRub: Long,
        comment: String
    ): Result<OrderEntity> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(cartItems.isNotEmpty() && cartItems.size <= 30) { "Корзина пуста" }
            val cleanName = recipientName.trim()
            val cleanPhone = recipientPhone.trim()
            val cleanEmail = recipientEmail.trim().ifBlank { auth.currentUser?.email.orEmpty() }.take(120)
            require(cleanName.isNotEmpty() && cleanName.length <= 80) { "Укажите имя получателя" }
            require(cleanPhone.isNotEmpty() && cleanPhone.length <= 30) { "Укажите телефон получателя" }

            val isDelivery = fulfillmentType == FulfillmentType.DELIVERY
            val cleanCountry = if (isDelivery) country.trim().take(60) else ""
            val cleanRegion = if (isDelivery) region.trim().take(80) else ""
            val cleanCity = if (isDelivery) city.trim().take(60) else ""
            val cleanVillage = if (isDelivery) village.trim().take(60) else ""
            val cleanStreet = if (isDelivery) street.trim().take(160) else ""
            val cleanHouse = if (isDelivery) houseNumber.trim().take(32) else ""
            val cleanDrop = if (isDelivery) houseDrop.trim().take(24) else ""
            val cleanBuilding = if (isDelivery) building.trim().take(32) else ""
            val cleanFloor = if (isDelivery) floor.trim().take(16) else ""
            val cleanApartment = if (isDelivery) apartment.trim().take(30) else ""

            val resolvedDeliveryAddress = if (isDelivery) {
                formatStructuredDeliveryAddress(
                    country = cleanCountry,
                    region = cleanRegion,
                    city = cleanCity,
                    village = cleanVillage,
                    street = cleanStreet,
                    houseNumber = cleanHouse,
                    houseDrop = cleanDrop,
                    building = cleanBuilding,
                    floor = cleanFloor,
                    apartment = cleanApartment,
                    fallback = deliveryAddress
                ).take(280)
            } else ""

            if (isDelivery) {
                require(resolvedDeliveryAddress.isNotEmpty()) { "Укажите адрес доставки" }
            }

            val orderNumber = "SM-${Random.nextInt(1000, 9999)}"
            val pickupCode = if (fulfillmentType == FulfillmentType.PICKUP) {
                Random.nextInt(1000, 9999).toString()
            } else ""

            if (paymentMethod == PaymentMethod.CARD_ONLINE) {
                require(selectedCard != null && selectedCard.last4.matches(Regex("^[0-9]{4}$"))) {
                    "Выберите или привяжите банковскую карту для онлайн-оплаты"
                }
            }
            val paymentStatus = when (paymentMethod) {
                PaymentMethod.ON_RECEIPT -> PaymentStatus.PENDING_ON_RECEIPT
                PaymentMethod.IDRAM, PaymentMethod.AMERIABANK -> PaymentStatus.PENDING_ONLINE
                PaymentMethod.SBP, PaymentMethod.CARD_ONLINE -> PaymentStatus.PENDING_ONLINE
            }
            val cardLast4 = if (paymentMethod == PaymentMethod.CARD_ONLINE) (selectedCard?.last4 ?: "") else ""
            val cardBrand = if (paymentMethod == PaymentMethod.CARD_ONLINE) (selectedCard?.brand ?: "") else ""

            val orderRef = db.collection("orders").document()
            docPath = orderRef.path

            val lineItemsPayload = cartItems.map { item ->
                mapOf(
                    "productId" to item.productId,
                    "title" to item.title,
                    "article" to item.article.trim().take(40),
                    "selectedFinish" to item.selectedFinish,
                    "quantity" to item.quantity,
                    "unitPriceRub" to item.unitPriceRub
                )
            }

            val payload = mapOf(
                "orderNumber" to orderNumber,
                "userId" to uid,
                "fulfillmentType" to fulfillmentType.name,
                "status" to OrderStatus.CONFIRMED.name,
                "recipientName" to cleanName,
                "recipientPhone" to cleanPhone,
                "recipientEmail" to cleanEmail,
                "deliveryAddress" to resolvedDeliveryAddress,
                "country" to cleanCountry,
                "region" to cleanRegion,
                "city" to cleanCity,
                "village" to cleanVillage,
                "street" to cleanStreet,
                "houseNumber" to cleanHouse,
                "houseDrop" to cleanDrop,
                "building" to cleanBuilding,
                "floor" to cleanFloor,
                "apartment" to cleanApartment,
                "pickupShowroomId" to if (fulfillmentType == FulfillmentType.PICKUP) pickupShowroomId.take(64) else "",
                "pickupShowroomName" to if (fulfillmentType == FulfillmentType.PICKUP) pickupShowroomName.take(120) else "",
                "pickupCode" to pickupCode,
                "deliverySlot" to deliverySlot.trim().take(80),
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to paymentStatus.name,
                "cardLast4" to cardLast4,
                "cardBrand" to cardBrand,
                "promoCode" to promoCode.trim().take(32),
                "subtotalRub" to subtotalRub.coerceAtLeast(1L),
                "discountRub" to discountRub.coerceAtLeast(0L),
                "deliveryFeeRub" to deliveryFeeRub.coerceAtLeast(0L),
                "totalRub" to totalRub.coerceAtLeast(1L),
                "comment" to comment.trim().take(240),
                "items" to lineItemsPayload,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(orderRef, payload)
            cartItems.forEach { cartItem ->
                if (cartItem.id.isNotBlank()) {
                    val cartDoc = db.collection("users").document(uid).collection("cart").document(cartItem.id)
                    batch.delete(cartDoc)
                }
            }
            batch.commit().await()

            Result.success(
                OrderEntity(
                    id = orderRef.id,
                    orderNumber = orderNumber,
                    userId = uid,
                    fulfillmentType = fulfillmentType.name,
                    status = OrderStatus.CONFIRMED.name,
                    recipientName = cleanName,
                    recipientPhone = cleanPhone,
                    recipientEmail = cleanEmail,
                    deliveryAddress = resolvedDeliveryAddress,
                    country = cleanCountry,
                    region = cleanRegion,
                    city = cleanCity,
                    village = cleanVillage,
                    street = cleanStreet,
                    houseNumber = cleanHouse,
                    houseDrop = cleanDrop,
                    building = cleanBuilding,
                    floor = cleanFloor,
                    apartment = cleanApartment,
                    pickupShowroomId = if (fulfillmentType == FulfillmentType.PICKUP) pickupShowroomId else "",
                    pickupShowroomName = if (fulfillmentType == FulfillmentType.PICKUP) pickupShowroomName else "",
                    pickupCode = pickupCode,
                    deliverySlot = deliverySlot,
                    paymentMethod = paymentMethod.name,
                    paymentStatus = paymentStatus.name,
                    cardLast4 = cardLast4,
                    cardBrand = cardBrand,
                    promoCode = promoCode.trim(),
                    subtotalRub = subtotalRub,
                    discountRub = discountRub,
                    deliveryFeeRub = deliveryFeeRub,
                    totalRub = totalRub,
                    comment = comment.trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun registerFcmToken(token: String): Result<Unit> {
        val cleanToken = token.trim().take(512)
        if (cleanToken.length < 10) return Result.failure(IllegalArgumentException("Некорректный FCM токен"))
        var docPath = "users/unauth/fcm_tokens"
        return try {
            val uid = requireUserId()
            val docId = com.example.notifications.StilModyNotificationHelper.tokenDocId(cleanToken)
            val docRef = db.collection("users").document(uid)
                .collection("fcm_tokens").document(docId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "token" to cleanToken,
                    "userId" to uid,
                    "platform" to "android",
                    "active" to true,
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

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
