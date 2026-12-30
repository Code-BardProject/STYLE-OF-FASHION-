package com.example.data.network

import com.example.BuildConfig
import com.example.data.model.PaymentMethod
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface PaymentInitResult {
    data class Ready(
        val provider: PaymentMethod,
        val checkoutUrl: String,
        val paymentId: String = ""
    ) : PaymentInitResult

    data class NotConfigured(val message: String) : PaymentInitResult
    data class Error(val message: String) : PaymentInitResult
}

object PaymentApiClient {
    private val baseUrl: String
        get() = BuildConfig.PAYMENT_API_BASE_URL.trim().trimEnd('/')

    suspend fun initOnlinePayment(
        method: PaymentMethod,
        orderId: String,
        orderNumber: String,
        amountAmd: Long,
        customerEmail: String,
        languageCode: String
    ): PaymentInitResult = withContext(Dispatchers.IO) {
        if (method != PaymentMethod.IDRAM && method != PaymentMethod.AMERIABANK) {
            return@withContext PaymentInitResult.Error("Выбран способ оплаты без онлайн-шлюза.")
        }
        val root = baseUrl
        if (root.isBlank()) {
            return@withContext PaymentInitResult.NotConfigured(
                "Адрес платёжного сервера не указан. Настройте PAYMENT_PUBLIC_BASE_URL и ключи шлюза на сервере."
            )
        }
        val idToken = runCatching {
            Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
        }.getOrDefault("")
        if (idToken.isBlank()) {
            return@withContext PaymentInitResult.Error("Требуется авторизация Firebase для запуска оплаты.")
        }

        val endpointPath = if (method == PaymentMethod.IDRAM) {
            "/api/payments/idram/create"
        } else {
            "/api/payments/ameriabank/init"
        }
        val payload = JSONObject().apply {
            put("orderId", orderId)
            put("orderNumber", orderNumber)
            put("amountAmd", amountAmd)
            put("email", customerEmail)
            put("language", languageCode.lowercase())
            if (method == PaymentMethod.AMERIABANK) {
                put("numericOrderId", (System.currentTimeMillis() % 1_000_000_000L))
                put("description", "Заказ $orderNumber — Стиль Моды")
            }
        }

        runCatching {
            val url = URL("$root$endpointPath")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $idToken")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()

            val json = runCatching { JSONObject(body) }.getOrNull()
            when {
                code in 200..299 -> {
                    val checkoutUrl = json?.optString("checkoutUrl").orEmpty()
                    if (checkoutUrl.startsWith("https://") || checkoutUrl.startsWith("http://")) {
                        PaymentInitResult.Ready(
                            provider = method,
                            checkoutUrl = checkoutUrl,
                            paymentId = json?.optString("paymentId").orEmpty()
                        )
                    } else {
                        PaymentInitResult.Error("Сервер не вернул корректную ссылку на оплату.")
                    }
                }
                code == 503 -> {
                    val msg = json?.optString("error").orEmpty().ifBlank {
                        "Платёжный шлюз ${method.label} ещё не подключён на сервере."
                    }
                    PaymentInitResult.NotConfigured(msg)
                }
                else -> {
                    val msg = json?.optString("error").orEmpty().ifBlank {
                        "Ошибка платёжного сервиса (HTTP $code)."
                    }
                    PaymentInitResult.Error(msg)
                }
            }
        }.getOrElse { err ->
            PaymentInitResult.Error(err.localizedMessage ?: "Не удалось связаться с платёжным сервером.")
        }
    }
}
