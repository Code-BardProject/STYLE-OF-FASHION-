package com.example.ui.screens

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.StilModyDeerCrest
import java.security.MessageDigest

object SecurityPrefs {
    private const val PREFS_NAME = "stilmody_security_prefs"
    private const val KEY_PIN_ENABLED = "pin_enabled"
    private const val KEY_PIN_HASH = "pin_hash"
    private const val KEY_PIN_LENGTH = "pin_length"
    private const val KEY_FACE_ENABLED = "face_enabled"
    private const val KEY_FINGERPRINT_ENABLED = "fingerprint_enabled"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isPinEnabled(context: Context): Boolean {
        val p = prefs(context)
        return p.getBoolean(KEY_PIN_ENABLED, false) && !p.getString(KEY_PIN_HASH, null).isNullOrBlank()
    }

    fun getPinLength(context: Context): Int =
        prefs(context).getInt(KEY_PIN_LENGTH, 4).coerceIn(4, 6)

    fun setPin(context: Context, pin: String) {
        val clean = pin.filter { it.isDigit() }
        require(clean.length in 4..6) { "ПИН-код должен содержать от 4 до 6 цифр" }
        prefs(context).edit()
            .putBoolean(KEY_PIN_ENABLED, true)
            .putString(KEY_PIN_HASH, hashPin(clean))
            .putInt(KEY_PIN_LENGTH, clean.length)
            .apply()
    }

    fun disablePin(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_PIN_ENABLED, false)
            .remove(KEY_PIN_HASH)
            .apply()
    }

    fun verifyPin(context: Context, candidate: String): Boolean {
        val savedHash = prefs(context).getString(KEY_PIN_HASH, null) ?: return false
        return savedHash == hashPin(candidate.filter { it.isDigit() })
    }

    fun isFaceEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FACE_ENABLED, false)

    fun setFaceEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FACE_ENABLED, enabled).apply()
    }

    fun isFingerprintEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FINGERPRINT_ENABLED, false)

    fun setFingerprintEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FINGERPRINT_ENABLED, enabled).apply()
    }

    fun isAnyLockEnabled(context: Context): Boolean =
        isPinEnabled(context) || isFaceEnabled(context) || isFingerprintEnabled(context)

    fun hasFingerprintHardware(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)

    fun hasFaceHardware(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_FACE)
        } else {
            false
        }

    fun isDeviceBiometricReady(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java)
            bm?.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            ) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.isDeviceSecure == true || hasFingerprintHardware(context)
        }
    }

    fun disableAll(context: Context) {
        prefs(context).edit().clear().apply()
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private fun launchSystemBiometricPrompt(
    context: Context,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
): CancellationSignal? {
    val activity = context.findActivity()
    if (activity == null) {
        onError("Не удалось открыть системное окно проверки")
        return null
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        return try {
            val cancelSignal = CancellationSignal()
            val builder = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                builder.setNegativeButton(
                    "Отмена",
                    ContextCompat.getMainExecutor(activity)
                ) { _, _ -> onError("Проверка отменена") }
            }
            val prompt = builder.build()
            prompt.authenticate(
                cancelSignal,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onError(errString?.toString().orEmpty().ifBlank { "Проверка отменена" })
                    }

                    override fun onAuthenticationFailed() {
                        onError("Не распознано. Попробуйте ещё раз")
                    }
                }
            )
            cancelSignal
        } catch (err: Exception) {
            onError(err.localizedMessage ?: "Биометрия недоступна на этом устройстве")
            null
        }
    } else {
        onError("Биометрия доступна начиная с Android 9")
        return null
    }
}

@Composable
fun AccountSecuritySubScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    var pinEnabled by remember { mutableStateOf(SecurityPrefs.isPinEnabled(context)) }
    var faceEnabled by remember { mutableStateOf(SecurityPrefs.isFaceEnabled(context)) }
    var fingerprintEnabled by remember { mutableStateOf(SecurityPrefs.isFingerprintEnabled(context)) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPinDisableDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val biometricReady = remember { SecurityPrefs.isDeviceBiometricReady(context) }
    val faceAvailable = remember { SecurityPrefs.hasFaceHardware(context) }
    val fingerprintAvailable = remember { SecurityPrefs.hasFingerprintHardware(context) }

    if (showPinSetupDialog) {
        SetupPinDialog(
            onDismiss = { showPinSetupDialog = false },
            onSavePin = { pin ->
                SecurityPrefs.setPin(context, pin)
                pinEnabled = true
                showPinSetupDialog = false
                statusMessage = "ПИН-код (${pin.length} цифр) включён для экрана блокировки"
            }
        )
    }

    if (showPinDisableDialog) {
        ConfirmDisablePinDialog(
            onDismiss = { showPinDisableDialog = false },
            onConfirmDisable = {
                SecurityPrefs.disablePin(context)
                pinEnabled = false
                showPinDisableDialog = false
                statusMessage = "ПИН-код отключён"
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CabinetSubScreenHeader(
            title = "Безопасность",
            subtitle = "Блокировка приложения и защита входа",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .testTag("security_subscreen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (pinEnabled || faceEnabled || fingerprintEnabled) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (pinEnabled || faceEnabled || fingerprintEnabled) {
                                Icons.Outlined.VerifiedUser
                            } else {
                                Icons.Outlined.Security
                            },
                            contentDescription = null,
                            tint = if (pinEnabled || faceEnabled || fingerprintEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (pinEnabled || faceEnabled || fingerprintEnabled) {
                                    "Защита экрана включена"
                                } else {
                                    "Защита экрана выключена"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "При входе и возврате в приложение потребуется выбранный способ разблокировки.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                SecurityOptionCard(
                    icon = Icons.Outlined.Pin,
                    title = "ПИН-код (4–6 цифр)",
                    subtitle = if (pinEnabled) {
                        "Включён · ${SecurityPrefs.getPinLength(context)} цифр · работает на экране блокировки"
                    } else {
                        "Включить защиту ПИН-кодом из 4–6 цифр"
                    },
                    checked = pinEnabled,
                    switchTag = "security_pin_switch",
                    onToggle = { enable ->
                        if (enable) {
                            showPinSetupDialog = true
                        } else {
                            showPinDisableDialog = true
                        }
                    }
                )
            }

            item {
                SecurityOptionCard(
                    icon = Icons.Outlined.Face,
                    title = "Открыть с помощью лица",
                    subtitle = when {
                        faceEnabled -> "Включено · работает через системную проверку лица"
                        faceAvailable || biometricReady -> "Разблокировка по лицу (Face Unlock)"
                        else -> "Включается через экран блокировки устройства"
                    },
                    checked = faceEnabled,
                    switchTag = "security_face_switch",
                    onToggle = { enable ->
                        if (enable) {
                            if (biometricReady) {
                                launchSystemBiometricPrompt(
                                    context = context,
                                    title = "Подтвердите вход по лицу",
                                    subtitle = "Включение разблокировки «Стиль Моды»",
                                    onSuccess = {
                                        SecurityPrefs.setFaceEnabled(context, true)
                                        faceEnabled = true
                                        statusMessage = "Разблокировка с помощью лица включена"
                                    },
                                    onError = { err ->
                                        statusMessage = err
                                    }
                                )
                            } else {
                                statusMessage = "Сначала настройте блокировку лица или пароль в настройках телефона"
                            }
                        } else {
                            SecurityPrefs.setFaceEnabled(context, false)
                            faceEnabled = false
                            statusMessage = "Разблокировка по лицу отключена"
                        }
                    }
                )
            }

            item {
                SecurityOptionCard(
                    icon = Icons.Outlined.Fingerprint,
                    title = "Открыть с помощью отпечатка",
                    subtitle = when {
                        fingerprintEnabled -> "Включено · работает через датчик отпечатка"
                        fingerprintAvailable || biometricReady -> "Разблокировка по отпечатку пальца"
                        else -> "Включается через экран блокировки устройства"
                    },
                    checked = fingerprintEnabled,
                    switchTag = "security_fingerprint_switch",
                    onToggle = { enable ->
                        if (enable) {
                            if (biometricReady) {
                                launchSystemBiometricPrompt(
                                    context = context,
                                    title = "Подтвердите отпечаток пальца",
                                    subtitle = "Включение разблокировки «Стиль Моды»",
                                    onSuccess = {
                                        SecurityPrefs.setFingerprintEnabled(context, true)
                                        fingerprintEnabled = true
                                        statusMessage = "Разблокировка по отпечатку включена"
                                    },
                                    onError = { err ->
                                        statusMessage = err
                                    }
                                )
                            } else {
                                statusMessage = "Сначала добавьте отпечаток или блокировку экрана в настройках телефона"
                            }
                        } else {
                            SecurityPrefs.setFingerprintEnabled(context, false)
                            fingerprintEnabled = false
                            statusMessage = "Разблокировка по отпечатку отключена"
                        }
                    }
                )
            }

            if (pinEnabled) {
                item {
                    OutlinedButton(
                        onClick = { showPinSetupDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("security_change_pin_button")
                    ) {
                        Text("Изменить ПИН-код")
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityOptionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    switchTag: String,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onToggle(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (checked) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (checked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag(switchTag)
            )
        }
    }
}

@Composable
private fun SetupPinDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Установить ПИН-код (4–6 цифр)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Придумайте надёжный код из 4, 5 или 6 цифр. Код хранится в зашифрованном виде (SHA-256).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { value ->
                        pin = value.filter { it.isDigit() }.take(6)
                        error = null
                    },
                    label = { Text("Новый ПИН-код") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("pin_setup_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { value ->
                        confirmPin = value.filter { it.isDigit() }.take(6)
                        error = null
                    },
                    label = { Text("Повторите ПИН-код") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("pin_setup_confirm_input")
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length !in 4..6 -> error = "Введите от 4 до 6 цифр"
                        pin != confirmPin -> error = "ПИН-коды не совпадают"
                        else -> onSavePin(pin)
                    }
                },
                modifier = Modifier.testTag("pin_setup_save_button")
            ) {
                Text("Включить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
private fun ConfirmDisablePinDialog(
    onDismiss: () -> Unit,
    onConfirmDisable: () -> Unit
) {
    val context = LocalContext.current
    var currentPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Отключить ПИН-код") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Введите текущий ПИН-код для отключения блокировки приложения.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = {
                        currentPin = it.filter { c -> c.isDigit() }.take(6)
                        error = null
                    },
                    label = { Text("Текущий ПИН-код") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("pin_disable_input")
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (SecurityPrefs.verifyPin(context, currentPin)) {
                        onConfirmDisable()
                    } else {
                        error = "Неверный ПИН-код"
                    }
                },
                modifier = Modifier.testTag("pin_disable_confirm_button")
            ) {
                Text("Отключить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun AppSecurityLockGate(
    onUnlocked: () -> Unit,
    onSignOutFallback: () -> Unit
) {
    val context = LocalContext.current
    val pinEnabled = remember { SecurityPrefs.isPinEnabled(context) }
    val faceEnabled = remember { SecurityPrefs.isFaceEnabled(context) }
    val fingerprintEnabled = remember { SecurityPrefs.isFingerprintEnabled(context) }
    val targetPinLength = remember { SecurityPrefs.getPinLength(context) }
    val biometricEnabled = faceEnabled || fingerprintEnabled

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var activeSignal by remember { mutableStateOf<CancellationSignal?>(null) }

    fun triggerBiometric() {
        activeSignal?.cancel()
        val label = when {
            faceEnabled && fingerprintEnabled -> "Лицо или отпечаток"
            faceEnabled -> "Распознавание лица"
            else -> "Отпечаток пальца"
        }
        activeSignal = launchSystemBiometricPrompt(
            context = context,
            title = "Вход в «Стиль Моды»",
            subtitle = "Подтвердите личность: $label",
            onSuccess = {
                activeSignal = null
                onUnlocked()
            },
            onError = { msg ->
                activeSignal = null
                errorMessage = msg
            }
        )
    }

    LaunchedEffect(Unit) {
        if (biometricEnabled) {
            triggerBiometric()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeSignal?.cancel()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .testTag("app_security_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            StilModyDeerCrest(size = 64.dp)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Приложение заблокировано",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (pinEnabled) "Введите ПИН-код или подтвердите биометрию"
                    else "Подтвердите личность для входа",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (pinEnabled) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(targetPinLength) { idx ->
                        val filled = idx < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            if (pinEnabled) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf(if (biometricEnabled) "BIO" else "", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "" -> Spacer(modifier = Modifier.size(68.dp))
                                    "BIO" -> Surface(
                                        onClick = { triggerBiometric() },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(68.dp).testTag("lock_biometric_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (faceEnabled && !fingerprintEnabled) Icons.Outlined.Face else Icons.Outlined.Fingerprint,
                                                contentDescription = "Биометрия",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    "DEL" -> Surface(
                                        onClick = {
                                            if (enteredPin.isNotEmpty()) {
                                                enteredPin = enteredPin.dropLast(1)
                                                errorMessage = null
                                            }
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(68.dp).testTag("lock_backspace_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                                contentDescription = "Удалить цифру",
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    else -> Surface(
                                        onClick = {
                                            if (enteredPin.length < 6) {
                                                enteredPin += key
                                                errorMessage = null
                                                if (enteredPin.length == targetPinLength) {
                                                    if (SecurityPrefs.verifyPin(context, enteredPin)) {
                                                        onUnlocked()
                                                    } else {
                                                        errorMessage = "Неверный ПИН-код"
                                                        enteredPin = ""
                                                    }
                                                }
                                            }
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.size(68.dp).testTag("lock_key_$key")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = { triggerBiometric() },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("lock_unlock_biometric_button")
                ) {
                    Icon(
                        imageVector = if (faceEnabled && !fingerprintEnabled) Icons.Outlined.Face else Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Разблокировать")
                }
            }

            TextButton(
                onClick = {
                    SecurityPrefs.disableAll(context)
                    onSignOutFallback()
                },
                modifier = Modifier.testTag("lock_sign_out_reset")
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Выйти из аккаунта")
            }
        }
    }
}

@Composable
internal fun CabinetSubScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("cabinet_subscreen_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Назад"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (trailing != null) {
                    trailing()
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            )
        }
    }
}
