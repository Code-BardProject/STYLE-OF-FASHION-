package com.example.admin.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.util.Patterns
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.admin.R
import com.example.admin.i18n.AdminLanguage
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.ui.components.StilModyDeerCrest
import com.example.admin.ui.components.adminTactileCardGestures
import com.example.admin.ui.components.rememberAdminButtonTactile
import com.example.admin.ui.components.rememberAdminTactileState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    currentLanguage: AdminLanguage = AdminLanguage.RU,
    onSelectLanguage: (AdminLanguage) -> Unit = {},
    enableAutoSignIn: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAdminStrings.current

    var isLoading by remember { mutableStateOf(false) }
    var isAttemptingSilent by remember { mutableStateOf(enableAutoSignIn) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showEmailForm by remember { mutableStateOf(true) }
    var emailMode by remember { mutableStateOf("login") } // "login" | "register" | "reset"
    var displayName by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val showContent = true
    val (signInInteraction, signInScale) = rememberAdminButtonTactile()

    LaunchedEffect(enableAutoSignIn) {
        if (!enableAutoSignIn) {
            isAttemptingSilent = false
            return@LaunchedEffect
        }
        withFrameNanos { }
        delay(350L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAttemptingSilent = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isAttemptingSilent = false
            },
            scope = scope
        )
    }

    val heroScale by animateFloatAsState(
        targetValue = if (showContent) 1f else 1.08f,
        animationSpec = tween(durationMillis = 900),
        label = "authHeroScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_showroom),
                contentDescription = "Шоурум дизайнерской мебели Стиль Моды",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(heroScale)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x77121613),
                                Color(0x3D121613),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StilModyDeerCrest(size = 44.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = strings.authBrandTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.brandSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFE7D3AF)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(225.dp))

            AnimatedVisibility(
                visible = showContent,
                enter = fadeIn(tween(450)) + slideInVertically(
                    initialOffsetY = { it / 5 },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                )
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminLanguage.entries.forEach { lang ->
                                val selected = currentLanguage == lang
                                Surface(
                                    onClick = { onSelectLanguage(lang) },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f).testTag("auth_lang_${lang.code}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = lang.nativeName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = strings.authBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Text(
                            text = strings.authHeadline,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = strings.authSubline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AuthBenefitRow(
                                icon = Icons.Outlined.Inventory2,
                                title = strings.navProducts,
                                subtitle = strings.emptyProductsDesc
                            )
                            AuthBenefitRow(
                                icon = Icons.Outlined.Payments,
                                title = strings.navOrders,
                                subtitle = strings.paymentSbpLabel + " · " + strings.paymentCardLabel + " · FCM"
                            )
                            AuthBenefitRow(
                                icon = Icons.Outlined.AdminPanelSettings,
                                title = strings.navSettings,
                                subtitle = strings.authSecurityFooter
                            )
                        }

                        val currentError = errorMessage
                        if (currentError != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = currentError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                errorMessage = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isLoading = false
                                    }
                                )
                            },
                            enabled = !isLoading && !isAttemptingSilent,
                            interactionSource = signInInteraction,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .graphicsLayer {
                                    scaleX = signInScale
                                    scaleY = signInScale
                                }
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading || isAttemptingSilent) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (isAttemptingSilent) strings.authCheckingAccount else strings.authSigningIn,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.authGoogleBtn,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        val currentInfo = infoMessage
                        if (currentInfo != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = currentInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Collapsible email/password section matching the web AuthModal
                        Surface(
                            onClick = {
                                showEmailForm = !showEmailForm
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("admin_email_section_toggle")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f))
                                Text(
                                    text = strings.authOrEmail,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = if (showEmailForm) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f))
                            }
                        }

                        AnimatedVisibility(visible = showEmailForm) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (emailMode == "register") {
                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it.take(80) },
                                        label = { Text(strings.authNameLabel) },
                                        placeholder = { Text(strings.authNamePlaceholder) },
                                        singleLine = true,
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_auth_name_input")
                                    )
                                }

                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it.take(120) },
                                    label = { Text(strings.authEmailLabel) },
                                    placeholder = { Text("admin@example.com") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = if (emailMode == "reset") ImeAction.Done else ImeAction.Next
                                    ),
                                    singleLine = true,
                                    enabled = !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_auth_email_input")
                                )

                                if (emailMode != "reset") {
                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it.take(128) },
                                        label = { Text(strings.authPasswordLabel) },
                                        placeholder = { Text(strings.authPasswordPlaceholder) },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                    contentDescription = if (showPassword) strings.authHidePasswordDesc else strings.authShowPasswordDesc
                                                )
                                            }
                                        },
                                        singleLine = true,
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_auth_password_input")
                                    )
                                }

                                Button(
                                    onClick = {
                                        errorMessage = null
                                        infoMessage = null
                                        val cleanEmail = emailInput.trim()
                                        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                                            errorMessage = strings.authErrorInvalidEmail
                                            return@Button
                                        }
                                        if (emailMode == "register" && displayName.trim().isEmpty()) {
                                            errorMessage = strings.authErrorEmptyName
                                            return@Button
                                        }
                                        if (emailMode != "reset" && passwordInput.length < 6) {
                                            errorMessage = strings.authErrorShortPassword
                                            return@Button
                                        }
                                        isLoading = true
                                        when (emailMode) {
                                            "register" -> registerWithEmail(
                                                displayName = displayName,
                                                email = cleanEmail,
                                                password = passwordInput,
                                                onAuthSuccess = {
                                                    isLoading = false
                                                    onAuthSuccess()
                                                },
                                                onAuthError = { msg ->
                                                    isLoading = false
                                                    errorMessage = msg
                                                },
                                                scope = scope
                                            )
                                            "reset" -> sendPasswordReset(
                                                email = cleanEmail,
                                                onSuccess = {
                                                    isLoading = false
                                                    infoMessage = strings.authResetSent
                                                    emailMode = "login"
                                                },
                                                onError = { msg ->
                                                    isLoading = false
                                                    errorMessage = msg
                                                },
                                                scope = scope
                                            )
                                            else -> signInWithEmail(
                                                email = cleanEmail,
                                                password = passwordInput,
                                                onAuthSuccess = {
                                                    isLoading = false
                                                    onAuthSuccess()
                                                },
                                                onAuthError = { msg ->
                                                    isLoading = false
                                                    errorMessage = msg
                                                },
                                                scope = scope
                                            )
                                        }
                                    },
                                    enabled = !isLoading && !isAttemptingSilent,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("admin_email_auth_submit_button")
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(strings.authPleaseWait, style = MaterialTheme.typography.labelLarge)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Email,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when (emailMode) {
                                                "register" -> strings.authSignUpBtn
                                                "reset" -> strings.authResetBtn
                                                else -> strings.authSignInBtn
                                            },
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(
                                        onClick = {
                                            emailMode = if (emailMode == "register") "login" else "register"
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        modifier = Modifier.testTag("admin_auth_toggle_mode_button")
                                    ) {
                                        Text(
                                            text = if (emailMode == "register") strings.authHaveAccount else strings.authNoAccount,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    if (emailMode != "reset") {
                                        TextButton(
                                            onClick = {
                                                emailMode = "reset"
                                                errorMessage = null
                                                infoMessage = null
                                            },
                                            modifier = Modifier.testTag("admin_auth_forgot_password_button")
                                        ) {
                                            Text(
                                                text = strings.authForgotPass,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun AuthBenefitRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val tactile = rememberAdminTactileState(hoverScale = 1.015f, pressScale = 0.975f)
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .adminTactileCardGestures(state = tactile, onClick = {})
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = tactile.borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
