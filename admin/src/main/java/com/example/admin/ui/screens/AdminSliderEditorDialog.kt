package com.example.admin.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Publish
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.admin.data.model.FurnitureCategory
import com.example.admin.data.model.HeroSliderEntity
import com.example.admin.data.model.SliderCtaAction
import com.example.admin.data.model.SliderHeadingSize
import com.example.admin.data.model.formatRub
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.media.AdminMediaDraft
import com.example.admin.media.AdminMediaProcessor
import com.example.admin.ui.components.AdminVideoPlayerDialog
import com.example.admin.ui.components.ColorSwatchStrip
import com.example.admin.ui.components.FurnitureProductVisual
import com.example.admin.ui.components.SliderMiniPreviewCard
import com.example.admin.ui.components.sliderActionBadgeText
import kotlinx.coroutines.launch

private val quickDiscountPresets = listOf("−10%", "−15%", "−20%", "АКЦИЯ")
private val durationOptionsSec = listOf(10L, 12L, 14L, 15L)
private val linkableCategories = FurnitureCategory.entries.filter { it != FurnitureCategory.ALL }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminSliderEditorDialog(
    initial: HeroSliderEntity?,
    nextSortOrder: Long,
    linkableProducts: List<AdminLinkableProduct>,
    onLoadPlayableVideo: suspend (String?, AdminMediaDraft) -> Uri?,
    onMediaWarning: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        mediaDraft: AdminMediaDraft?,
        existingMediaType: String,
        existingBgImageData: String,
        existingBgVideoDataUri: String,
        existingVideoChunkCount: Long,
        existingVideoFileName: String,
        existingVideoMimeType: String,
        headingText: String,
        headingSize: SliderHeadingSize,
        headingColorHex: Long,
        descriptionText: String,
        descriptionColorHex: Long,
        ctaLabel: String,
        ctaAction: SliderCtaAction,
        ctaProductId: String,
        ctaProductTitle: String,
        ctaCategory: String,
        ctaPromoCode: String,
        ctaExternalUrl: String,
        discountBadge: String,
        slideDurationSeconds: Long,
        sortOrder: Long,
        published: Boolean
    ) -> Unit
) {
    val strings = LocalAdminStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pickedDraft by remember(initial?.id) { mutableStateOf<AdminMediaDraft?>(null) }
    var headingText by remember(initial?.id) { mutableStateOf(initial?.headingText.orEmpty()) }
    var headingSize by remember(initial?.id) {
        mutableStateOf(
            initial?.headingSize?.let { SliderHeadingSize.safeParse(it) } ?: SliderHeadingSize.HEADING
        )
    }
    var headingColorHex by remember(initial?.id) {
        mutableLongStateOf(initial?.headingColorHex?.takeIf { it != 0L } ?: 0xFFFFFFFFL)
    }
    var descriptionText by remember(initial?.id) { mutableStateOf(initial?.descriptionText.orEmpty()) }
    var descriptionColorHex by remember(initial?.id) {
        mutableLongStateOf(initial?.descriptionColorHex?.takeIf { it != 0L } ?: 0xFFF3EAD8L)
    }
    var ctaLabel by remember(initial?.id) {
        mutableStateOf(initial?.ctaLabel?.ifBlank { strings.sliderCtaDefault } ?: strings.sliderCtaDefault)
    }
    var ctaAction by remember(initial?.id) {
        mutableStateOf(
            initial?.ctaAction?.let { SliderCtaAction.safeParse(it) } ?: SliderCtaAction.NEXT_SLIDE
        )
    }
    var ctaProductId by remember(initial?.id) { mutableStateOf(initial?.ctaProductId.orEmpty()) }
    var ctaProductTitle by remember(initial?.id) { mutableStateOf(initial?.ctaProductTitle.orEmpty()) }
    var ctaCategory by remember(initial?.id) {
        mutableStateOf(
            FurnitureCategory.safeParse(initial?.ctaCategory?.takeIf { it.isNotBlank() } ?: FurnitureCategory.LOUNGE_HALL.name).name
        )
    }
    var ctaPromoCode by remember(initial?.id) {
        mutableStateOf(initial?.ctaPromoCode.orEmpty())
    }
    var ctaExternalUrl by remember(initial?.id) { mutableStateOf(initial?.ctaExternalUrl.orEmpty()) }
    var discountBadge by remember(initial?.id) { mutableStateOf(initial?.discountBadge.orEmpty()) }
    var slideDurationSec by remember(initial?.id) {
        mutableLongStateOf((initial?.slideDurationSeconds ?: 12L).coerceIn(10L, 15L))
    }
    var published by remember(initial?.id) { mutableStateOf(initial?.published ?: true) }
    val sortOrder = remember(initial?.id, nextSortOrder) { initial?.sortOrder ?: nextSortOrder }

    var showVideoPreview by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }

    val activeMediaType = pickedDraft?.mediaType ?: (initial?.mediaType ?: "IMAGE")
    val previewImageData = pickedDraft?.thumbnailDataUri ?: initial?.backgroundImageData.orEmpty()
    val isVideoBg = activeMediaType.equals("VIDEO", ignoreCase = true)
    val selectedProduct = remember(ctaProductId, linkableProducts) {
        linkableProducts.firstOrNull { it.id == ctaProductId }
    }
    val linkSummary = remember(
        ctaAction, ctaProductId, ctaProductTitle, ctaCategory, ctaPromoCode, ctaExternalUrl, strings
    ) {
        sliderActionBadgeText(
            action = ctaAction,
            ctaProductId = ctaProductId,
            ctaProductTitle = ctaProductTitle,
            ctaCategory = ctaCategory,
            ctaPromoCode = ctaPromoCode,
            ctaExternalUrl = ctaExternalUrl,
            strings = strings
        )
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val processed = AdminMediaProcessor.processPickedUris(context, listOf(uri))
                val item = processed.firstOrNull()
                if (item != null) {
                    if (item.isOversized) {
                        onMediaWarning(String.format(strings.videoOversizeWarning, item.fileName))
                    } else {
                        pickedDraft = item
                    }
                }
            }
        }
    }

    if (showVideoPreview && isVideoBg) {
        val videoDraft = pickedDraft ?: AdminMediaDraft(
            id = initial?.id.orEmpty(),
            mediaType = "VIDEO",
            thumbnailDataUri = initial?.backgroundImageData.orEmpty(),
            videoDataUri = initial?.backgroundVideoDataUri.orEmpty(),
            chunkCount = initial?.videoChunkCount ?: 0L,
            fileName = initial?.videoFileName.orEmpty().ifBlank { "slider_bg.mp4" },
            mimeType = initial?.videoMimeType.orEmpty().ifBlank { "video/mp4" }
        )
        AdminVideoPlayerDialog(
            draft = videoDraft,
            productId = initial?.id,
            onResolvePlayableUri = onLoadPlayableVideo,
            onDismiss = { showVideoPreview = false }
        )
    }

    if (showProductPicker) {
        AdminSliderProductPickerDialog(
            products = linkableProducts,
            selectedProductId = ctaProductId,
            onSelect = { product ->
                ctaProductId = product.id
                ctaProductTitle = product.title
                if (headingText.isBlank()) {
                    headingText = product.title
                }
                if (descriptionText.isBlank()) {
                    descriptionText = "${product.subtitle} · ${formatRub(product.priceRub)}"
                }
                showProductPicker = false
            },
            onDismiss = { showProductPicker = false }
        )
    }

    val submitSlider: () -> Unit = {
        if (ctaAction == SliderCtaAction.PRODUCT && ctaProductId.isBlank()) {
            showProductPicker = true
        } else {
            val resolvedUrl = ctaExternalUrl.trim().let { raw ->
                if (ctaAction == SliderCtaAction.EXTERNAL_URL &&
                    raw.isNotBlank() &&
                    !raw.startsWith("http://", ignoreCase = true) &&
                    !raw.startsWith("https://", ignoreCase = true)
                ) {
                    "https://$raw"
                } else {
                    raw
                }
            }
            onSave(
                initial?.id,
                pickedDraft,
                initial?.mediaType ?: "IMAGE",
                initial?.backgroundImageData.orEmpty(),
                initial?.backgroundVideoDataUri.orEmpty(),
                initial?.videoChunkCount ?: 0L,
                initial?.videoFileName.orEmpty(),
                initial?.videoMimeType.orEmpty(),
                headingText.trim(),
                headingSize,
                headingColorHex,
                descriptionText.trim(),
                descriptionColorHex,
                ctaLabel.trim().ifBlank { strings.sliderCtaDefault },
                ctaAction,
                if (ctaAction == SliderCtaAction.PRODUCT) ctaProductId else "",
                if (ctaAction == SliderCtaAction.PRODUCT) ctaProductTitle else "",
                if (ctaAction == SliderCtaAction.CATEGORY) ctaCategory else "",
                if (ctaAction == SliderCtaAction.PROMO_CART) ctaPromoCode.trim().uppercase() else "",
                if (ctaAction == SliderCtaAction.EXTERNAL_URL) resolvedUrl else "",
                discountBadge.trim(),
                slideDurationSec.coerceIn(10L, 15L),
                sortOrder,
                published
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp)
                .heightIn(max = 860.dp)
                .testTag("admin_slider_editor_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Studio Gradient Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.slidersHeaderLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (initial == null) strings.sliderNewTitle else strings.sliderEditTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = submitSlider,
                                enabled = headingText.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("save_slider_top_submit")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Publish,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (published) "Опубликовать" else "Сохранить",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.closeBtn,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                // Scrollable Sectioned Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Section 1: Live Preview & Background Media
                    SliderSectionCard(
                        icon = Icons.Outlined.ViewCarousel,
                        title = strings.sliderLivePreviewLabel
                    ) {
                        SliderMiniPreviewCard(
                            previewImageData = previewImageData,
                            isVideoBg = isVideoBg,
                            discountBadge = discountBadge,
                            headingText = headingText,
                            headingSize = headingSize,
                            headingColor = Color(headingColorHex),
                            descriptionText = descriptionText,
                            descriptionColor = Color(descriptionColorHex),
                            ctaLabel = ctaLabel.ifBlank { strings.sliderCtaDefault },
                            linkSummary = linkSummary
                        )

                        Text(
                            text = strings.sliderBgSectionTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    mediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("slider_pick_media_btn")
                            ) {
                                Icon(
                                    imageVector = if (isVideoBg) Icons.Outlined.Videocam else Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (previewImageData.isBlank()) strings.sliderPickMediaBtn else strings.sliderChangeMediaBtn,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isVideoBg) {
                                OutlinedButton(
                                    onClick = { showVideoPreview = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("slider_preview_video_btn")
                                ) {
                                    Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.sliderPreviewVideoBtn)
                                }
                            }
                        }
                        Text(
                            text = strings.sliderMediaHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Section 2: Typography, Colors & Promo Badge
                    SliderSectionCard(
                        icon = Icons.Outlined.TextFields,
                        title = strings.sliderHeadingLabel
                    ) {
                        OutlinedTextField(
                            value = headingText,
                            onValueChange = { headingText = it },
                            label = { Text(strings.sliderHeadingLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_heading_input")
                        )

                        Text(text = strings.sliderHeadingSizeLabel, style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SliderHeadingSize.entries.forEach { sizeOption ->
                                val sizeLabel = when (sizeOption) {
                                    SliderHeadingSize.HEADING -> strings.sliderSizeHeading
                                    SliderHeadingSize.SUBHEADING -> strings.sliderSizeSubheading
                                    SliderHeadingSize.MEDIUM -> strings.sliderSizeMedium
                                    SliderHeadingSize.SMALL -> strings.sliderSizeSmall
                                }
                                FilterChip(
                                    selected = headingSize == sizeOption,
                                    onClick = { headingSize = sizeOption },
                                    label = { Text(sizeLabel) },
                                    modifier = Modifier.testTag("slider_size_${sizeOption.name}")
                                )
                            }
                        }

                        Text(text = strings.sliderHeadingColorLabel, style = MaterialTheme.typography.labelLarge)
                        ColorSwatchStrip(
                            selectedHex = headingColorHex,
                            onSelectHex = { headingColorHex = it },
                            tagPrefix = "heading_color"
                        )

                        OutlinedTextField(
                            value = descriptionText,
                            onValueChange = { descriptionText = it },
                            label = { Text(strings.sliderDescriptionLabel) },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_description_input")
                        )

                        Text(text = strings.sliderDescriptionColorLabel, style = MaterialTheme.typography.labelLarge)
                        ColorSwatchStrip(
                            selectedHex = descriptionColorHex,
                            onSelectHex = { descriptionColorHex = it },
                            tagPrefix = "desc_color"
                        )

                        OutlinedTextField(
                            value = discountBadge,
                            onValueChange = { discountBadge = it },
                            label = { Text(strings.sliderDiscountLabel) },
                            placeholder = { Text(strings.sliderDiscountHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_discount_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            quickDiscountPresets.forEach { preset ->
                                FilterChip(
                                    selected = discountBadge == preset,
                                    onClick = { discountBadge = if (discountBadge == preset) "" else preset },
                                    label = { Text(preset) }
                                )
                            }
                        }
                    }

                    // Section 3: CTA Button & Link Target
                    SliderSectionCard(
                        icon = Icons.Outlined.Link,
                        title = strings.sliderCtaSectionLabel
                    ) {
                        OutlinedTextField(
                            value = ctaLabel,
                            onValueChange = { ctaLabel = it },
                            label = { Text(strings.sliderCtaLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_cta_input")
                        )
                        Text(text = strings.sliderCtaActionLabel, style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SliderCtaAction.entries.forEach { act ->
                                val label = when (act) {
                                    SliderCtaAction.NEXT_SLIDE -> strings.sliderActionNextSlide
                                    SliderCtaAction.PRODUCT -> strings.sliderActionProduct
                                    SliderCtaAction.CATEGORY -> strings.sliderActionCategory
                                    SliderCtaAction.PICKUP_TODAY -> strings.sliderActionPickupToday
                                    SliderCtaAction.CATALOG_DISCOUNTS -> strings.sliderActionDiscounts
                                    SliderCtaAction.CATALOG_ALL -> strings.sliderActionAllCatalog
                                    SliderCtaAction.PROMO_CART -> strings.sliderActionPromoCart
                                    SliderCtaAction.EXTERNAL_URL -> strings.sliderActionExternalUrl
                                }
                                FilterChip(
                                    selected = ctaAction == act,
                                    onClick = { ctaAction = act },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("slider_cta_action_${act.name}")
                                )
                            }
                        }

                        when (ctaAction) {
                            SliderCtaAction.PRODUCT -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (selectedProduct != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                FurnitureProductVisual(
                                                    imageKey = selectedProduct.imageKey,
                                                    accentColor = Color(selectedProduct.accentHex),
                                                    contentDescription = selectedProduct.title,
                                                    coverImageData = selectedProduct.coverImageData,
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = selectedProduct.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${selectedProduct.article} · ${formatRub(selectedProduct.priceRub)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    headingText = selectedProduct.title
                                                    descriptionText = "${selectedProduct.subtitle} · ${formatRub(selectedProduct.priceRub)}"
                                                },
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(strings.sliderAutoFillFromProductBtn)
                                            }
                                        } else if (ctaProductId.isNotBlank()) {
                                            Text(
                                                text = String.format(
                                                    strings.sliderLinkedProductLabel,
                                                    ctaProductTitle.ifBlank { ctaProductId }
                                                ),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { showProductPicker = true },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("slider_pick_product_btn")
                                        ) {
                                            Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                if (ctaProductId.isBlank()) strings.sliderPickProductBtn else strings.sliderChangeProductBtn
                                            )
                                        }
                                    }
                                }
                            }

                            SliderCtaAction.CATEGORY -> {
                                Text(text = strings.sliderCategoryPickerLabel, style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    linkableCategories.forEach { cat ->
                                        FilterChip(
                                            selected = ctaCategory.equals(cat.name, ignoreCase = true),
                                            onClick = { ctaCategory = cat.name },
                                            label = { Text(strings.categoryLabel(cat)) },
                                            modifier = Modifier.testTag("slider_cta_cat_${cat.name}")
                                        )
                                    }
                                }
                            }

                            SliderCtaAction.PROMO_CART -> {
                                OutlinedTextField(
                                    value = ctaPromoCode,
                                    onValueChange = { ctaPromoCode = it.uppercase() },
                                    label = { Text(strings.sliderPromoCodeLabel) },
                                    placeholder = { Text(strings.sliderPromoCodeHint) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("slider_promo_code_input")
                                )
                            }

                            SliderCtaAction.EXTERNAL_URL -> {
                                OutlinedTextField(
                                    value = ctaExternalUrl,
                                    onValueChange = { ctaExternalUrl = it },
                                    label = { Text(strings.sliderExternalUrlLabel) },
                                    placeholder = { Text(strings.sliderExternalUrlHint) },
                                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("slider_external_url_input")
                                )
                            }

                            else -> Unit
                        }
                    }

                    // Section 4: Duration & Publication Toggle
                    SliderSectionCard(
                        icon = Icons.Outlined.Timer,
                        title = String.format(strings.sliderDurationLabel, slideDurationSec)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            durationOptionsSec.forEach { sec ->
                                FilterChip(
                                    selected = slideDurationSec == sec,
                                    onClick = { slideDurationSec = sec },
                                    label = { Text("${sec}s") },
                                    modifier = Modifier.testTag("slider_duration_${sec}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { published = !published }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.sliderPublishedNow, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = published, onCheckedChange = { published = it })
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Sticky Bottom Save / Cancel Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.cancel)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = submitSlider,
                            enabled = headingText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("save_slider_submit")
                        ) {
                            Text(if (published) "Опубликовать" else strings.saveSettingsBtn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            content()
        }
    }
}

