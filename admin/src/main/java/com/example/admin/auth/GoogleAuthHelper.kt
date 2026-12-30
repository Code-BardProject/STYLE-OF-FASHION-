package com.example.admin.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.admin.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "AdminAuth"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val currentUser = try {
        Firebase.auth.currentUser
    } catch (e: IllegalStateException) {
        Log.w(TAG, "FirebaseApp unavailable during auto sign-in", e)
        onUnauthenticated()
        return
    }
    if (currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val activityContext = context.findActivity() ?: context
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: NoCredentialException) {
            onUnauthenticated()
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Конфигурация входа не найдена (default_web_client_id)")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val activityContext = context.findActivity() ?: run {
                onAuthError("Невозможно открыть окно входа вне Activity")
                return@launch
            }
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Неподдерживаемый тип учётных данных")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credentials available on device", e)
            onAuthError("На устройстве не найден аккаунт Google. Добавьте аккаунт в настройках или войдите по email.")
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Не удалось выполнить вход")
        }
    }
}

fun signInWithEmail(
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
            onAuthSuccess()
        } catch (e: Exception) {
            Log.w(TAG, "Email sign-in failed: ${e.message}")
            onAuthError(mapFirebaseAuthError(e))
        }
    }
}

fun registerWithEmail(
    displayName: String,
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope
) {
    scope.launch {
        try {
            val result = Firebase.auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user
            val cleanName = displayName.trim().take(80)
            if (user != null && cleanName.isNotEmpty()) {
                runCatching {
                    val profile = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    user.updateProfile(profile).await()
                }
            }
            if (user != null) {
                runCatching { user.sendEmailVerification().await() }
            }
            onAuthSuccess()
        } catch (e: Exception) {
            Log.w(TAG, "Email registration failed: ${e.message}")
            onAuthError(mapFirebaseAuthError(e))
        }
    }
}

fun sendPasswordReset(
    email: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(email.trim()).await()
            onSuccess()
        } catch (_: FirebaseAuthInvalidUserException) {
            // Do not leak whether the email exists in Firebase Auth.
            onSuccess()
        } catch (e: Exception) {
            Log.w(TAG, "Password reset failed: ${e.message}")
            onError(mapFirebaseAuthError(e))
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun mapFirebaseAuthError(error: Exception): String = when (error) {
    is FirebaseAuthUserCollisionException -> "Этот email уже зарегистрирован. Попробуйте войти."
    is FirebaseAuthWeakPasswordException -> "Слишком слабый пароль (минимум 6 символов)."
    is FirebaseAuthInvalidCredentialsException -> "Неверный email или пароль."
    is FirebaseAuthInvalidUserException -> "Аккаунт с таким email не найден."
    is FirebaseTooManyRequestsException -> "Слишком много попыток входа. Подождите немного и попробуйте снова."
    is FirebaseNetworkException -> "Нет подключения к интернету. Проверьте сеть и попробуйте снова."
    is FirebaseAuthException -> when (error.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Вход по email и паролю не включён в Firebase Console (Authentication → Sign-in method)."
        "ERROR_INVALID_CREDENTIAL", "ERROR_WRONG_PASSWORD" -> "Неверный email или пароль."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "Этот email уже зарегистрирован. Попробуйте войти."
        "ERROR_INVALID_EMAIL" -> "Введите корректный адрес электронной почты."
        "ERROR_WEAK_PASSWORD" -> "Слишком слабый пароль (минимум 6 символов)."
        "ERROR_USER_DISABLED" -> "Этот аккаунт заблокирован администратором."
        "ERROR_USER_NOT_FOUND" -> "Аккаунт с таким email не найден."
        "ERROR_TOO_MANY_REQUESTS" -> "Слишком много попыток. Подождите немного и попробуйте снова."
        "ERROR_NETWORK_REQUEST_FAILED" -> "Ошибка сети. Проверьте интернет-соединение."
        else -> error.localizedMessage ?: "Ошибка авторизации. Попробуйте снова."
    }
    else -> error.localizedMessage ?: "Ошибка авторизации. Проверьте подключение и попробуйте снова."
}

fun signOutWithCleanup(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
