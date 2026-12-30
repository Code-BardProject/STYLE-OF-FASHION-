package com.example.notifications

import android.util.Log
import com.example.R
import com.example.data.model.OrderStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class StilModyFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) return

        serviceScope.launch {
            runCatching {
                val dbId = applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val docId = StilModyNotificationHelper.tokenDocId(token)
                db.collection("users").document(uid)
                    .collection("fcm_tokens").document(docId)
                    .set(
                        mapOf(
                            "token" to token.take(512),
                            "userId" to uid,
                            "platform" to "android",
                            "active" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }.onFailure { err ->
                Log.w(TAG, "Failed to sync refreshed FCM token", err)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val orderNumber = data["orderNumber"].orEmpty()
        val rawStatus = data["status"].orEmpty()
        val parsedStatus = if (rawStatus.isNotBlank()) OrderStatus.safeParse(rawStatus) else null
        val pickupCode = data["pickupCode"].orEmpty()

        val title = message.notification?.title
            ?: data["title"]
            ?: if (orderNumber.isNotBlank() && parsedStatus != null) {
                "Заказ $orderNumber: ${parsedStatus.label}"
            } else {
                "Обновление заказа «Стиль Моды»"
            }

        val body = message.notification?.body
            ?: data["body"]
            ?: buildString {
                if (parsedStatus != null) {
                    append("Новый статус: ${parsedStatus.label}")
                } else {
                    append("Статус вашего заказа обновлён администратором.")
                }
                if (pickupCode.isNotBlank()) {
                    append(" · Код самовывоза: $pickupCode")
                }
            }

        StilModyNotificationHelper.showOrderStatusNotification(
            context = applicationContext,
            orderNumber = orderNumber,
            title = title,
            body = body
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "StilModyFCMService"
    }
}
