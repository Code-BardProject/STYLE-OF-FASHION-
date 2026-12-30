package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StoreSettingsEntity

private data class SupportContactItem(
    val key: String,
    val label: String,
    val rawValue: String,
    val icon: ImageVector,
    val accent: Color,
    val launchUriBuilder: (String) -> Pair<String, Uri>
)

private fun normalizeExternalUrl(raw: String, fallbackBase: String): Uri {
    val trimmed = raw.trim()
    val url = when {
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("@") -> "$fallbackBase${trimmed.removePrefix("@")}"
        else -> "$fallbackBase$trimmed"
    }
    return Uri.parse(url)
}

private fun buildWhatsappUri(raw: String): Uri {
    val trimmed = raw.trim()
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return Uri.parse(trimmed)
    }
    val digits = trimmed.filter { it.isDigit() }
    return Uri.parse("https://wa.me/$digits")
}

private fun buildViberUri(raw: String): Uri {
    val trimmed = raw.trim()
    if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("viber://", ignoreCase = true)
    ) {
        return Uri.parse(trimmed)
    }
    val digits = trimmed.filter { it.isDigit() }
    return Uri.parse("viber://chat?number=%2B$digits")
}

@Composable
fun AccountSupportSubScreen(
    storeSettings: StoreSettingsEntity,
    unreadChatRepliesCount: Int = 0,
    onOpenSupportChat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler(onBack = onBack)

    val contacts = listOf(
        SupportContactItem(
            key = "phone",
            label = "Номер телефона",
            rawValue = storeSettings.supportPhone,
            icon = Icons.Outlined.Call,
            accent = Color(0xFF2E7D32)
        ) { value ->
            Intent.ACTION_DIAL to Uri.parse("tel:${value.trim()}")
        },
        SupportContactItem(
            key = "email",
            label = "Эл. почта",
            rawValue = storeSettings.supportEmail,
            icon = Icons.Outlined.AlternateEmail,
            accent = Color(0xFF1565C0)
        ) { value ->
            Intent.ACTION_SENDTO to Uri.parse("mailto:${value.trim()}")
        },
        SupportContactItem(
            key = "whatsapp",
            label = "WhatsApp",
            rawValue = storeSettings.whatsapp,
            icon = Icons.Outlined.Forum,
            accent = Color(0xFF25D366)
        ) { value ->
            Intent.ACTION_VIEW to buildWhatsappUri(value)
        },
        SupportContactItem(
            key = "viber",
            label = "Viber",
            rawValue = storeSettings.viber,
            icon = Icons.Outlined.Forum,
            accent = Color(0xFF7360F2)
        ) { value ->
            Intent.ACTION_VIEW to buildViberUri(value)
        },
        SupportContactItem(
            key = "telegram",
            label = "Telegram",
            rawValue = storeSettings.telegram,
            icon = Icons.AutoMirrored.Outlined.Send,
            accent = Color(0xFF0088CC)
        ) { value ->
            Intent.ACTION_VIEW to normalizeExternalUrl(value, "https://t.me/")
        },
        SupportContactItem(
            key = "facebook",
            label = "Facebook",
            rawValue = storeSettings.facebook,
            icon = Icons.Outlined.Public,
            accent = Color(0xFF1877F2)
        ) { value ->
            Intent.ACTION_VIEW to normalizeExternalUrl(value, "https://facebook.com/")
        },
        SupportContactItem(
            key = "instagram",
            label = "Instagram",
            rawValue = storeSettings.instagram,
            icon = Icons.Outlined.Language,
            accent = Color(0xFFE1306C)
        ) { value ->
            Intent.ACTION_VIEW to normalizeExternalUrl(value, "https://instagram.com/")
        },
        SupportContactItem(
            key = "pinterest",
            label = "Pinterest",
            rawValue = storeSettings.pinterest,
            icon = Icons.Outlined.Public,
            accent = Color(0xFFE60023)
        ) { value ->
            Intent.ACTION_VIEW to normalizeExternalUrl(value, "https://pinterest.com/")
        },
        SupportContactItem(
            key = "youtube",
            label = "YouTube",
            rawValue = storeSettings.youtube,
            icon = Icons.Outlined.PlayCircle,
            accent = Color(0xFFFF0000)
        ) { value ->
            Intent.ACTION_VIEW to normalizeExternalUrl(value, "https://youtube.com/@")
        },
        SupportContactItem(
            key = "linkedin",
            label = "LinkedIn",
            rawValue = storeSettings.linkedin,
            icon = Icons.Outlined.Public,
            accent = Color(0xFF0A66C2)
        ) { value ->
            Intent.ACTION_VIEW to normalizeExternalUrl(value, "https://linkedin.com/company/")
        },
        SupportContactItem(
            key = "tiktok",
            label = "TikTok",
            rawValue = storeSettings.tiktok,
            icon = Icons.Outlined.PlayCircle,
            accent = Color(0xFF111111)
        ) { value ->
            Intent.ACTION_VIEW to normalizeExternalUrl(value, "https://tiktok.com/@")
        }
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CabinetSubScreenHeader(
            title = "Чат поддержки",
            subtitle = "Связь с магазином и соцсети",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .testTag("support_subscreen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                                        )
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.SupportAgent,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Чаты с администратором",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Text(
                                        text = "Сообщения сразу приходят администратору в раздел «Чаты с клиентами»",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                                    )
                                }
                                if (unreadChatRepliesCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    ) {
                                        Text(unreadChatRepliesCount.toString())
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.padding(14.dp)) {
                            Button(
                                onClick = onOpenSupportChat,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("support_open_admin_chat_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Написать администратору")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "КОНТАКТЫ И СОЦИАЛЬНЫЕ СЕТИ",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            items(contacts, key = { it.key }) { item ->
                val configured = item.rawValue.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = configured) {
                            runCatching {
                                val (action, uri) = item.launchUriBuilder(item.rawValue)
                                context.startActivity(
                                    Intent(action, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        .testTag("support_contact_${item.key}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (configured) item.accent.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = if (configured) item.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (configured) item.rawValue else "Не указано администратором",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (configured) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (configured) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
