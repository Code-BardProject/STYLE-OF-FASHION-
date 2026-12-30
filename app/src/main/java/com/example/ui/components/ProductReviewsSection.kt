package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProductReviewEntity
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun ProductReviewsSection(
    reviews: List<ProductReviewEntity>,
    currentUserId: String,
    defaultAuthorName: String,
    onEncodePhoto: suspend (Uri) -> String,
    onSubmitReview: (rating: Int, text: String, photoDataUri: String, onDone: () -> Unit) -> Unit,
    onDeleteReview: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val avgRating = remember(reviews) {
        if (reviews.isEmpty()) 0.0 else reviews.map { it.rating.toDouble() }.average()
    }

    if (showDialog) {
        WriteReviewDialog(
            authorName = defaultAuthorName,
            onEncodePhoto = onEncodePhoto,
            onDismiss = { showDialog = false },
            onSubmit = { rating, text, photoData ->
                onSubmitReview(rating, text, photoData) { showDialog = false }
            }
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Отзывы покупателей (${reviews.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (reviews.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = Color(0xFFD99A26),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f / 5.0", avgRating),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("write_review_button")
                ) {
                    Text("Написать отзыв")
                }
            }

            if (reviews.isEmpty()) {
                Text(
                    text = "Пока нет отзывов — станьте первым, кто поделится впечатлением и фото.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                reviews.forEach { review ->
                    ReviewItemCard(
                        review = review,
                        canDelete = review.userId == currentUserId,
                        onDelete = { onDeleteReview(review.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewItemCard(
    review: ProductReviewEntity,
    canDelete: Boolean,
    onDelete: () -> Unit
) {
    val bitmap = remember(review.photoDataUri) {
        decodeDataUriBitmap(review.photoDataUri)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = review.authorName.ifBlank { "Покупатель" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(5) { idx ->
                        Icon(
                            imageVector = if (idx < review.rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = Color(0xFFD99A26),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (canDelete && review.id.isNotBlank()) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Удалить отзыв",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Text(text = review.text, style = MaterialTheme.typography.bodyMedium)
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Фото к отзыву",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}

@Composable
private fun WriteReviewDialog(
    authorName: String,
    onEncodePhoto: suspend (Uri) -> String,
    onDismiss: () -> Unit,
    onSubmit: (rating: Int, text: String, photoDataUri: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var rating by remember { mutableIntStateOf(5) }
    var text by remember { mutableStateOf("") }
    var photoDataUri by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { onEncodePhoto(uri) }
                    .onSuccess { photoDataUri = it }
                    .onFailure { errorMsg = "Не удалось обработать фото" }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Оставить отзыв") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Автор: ${authorName.ifBlank { "Покупатель" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier.testTag("review_star_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "$star из 5",
                                tint = Color(0xFFD99A26),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; errorMsg = null },
                    label = { Text("Ваш отзыв") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("review_text_input")
                )
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("review_attach_photo_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoDataUri.isNotBlank()) "Фото прикреплено (заменить)" else "Добавить фото")
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.trim().isEmpty()) {
                        errorMsg = "Напишите текст отзыва"
                    } else {
                        onSubmit(rating, text.trim(), photoDataUri)
                    }
                },
                modifier = Modifier.testTag("submit_review_button")
            ) {
                Text("Опубликовать")
            }
        }
    )
}

private fun decodeDataUriBitmap(dataUri: String) = runCatching {
    if (!dataUri.startsWith("data:")) return@runCatching null
    val comma = dataUri.indexOf(',')
    if (comma <= 0) return@runCatching null
    val bytes = Base64.decode(dataUri.substring(comma + 1), Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()
