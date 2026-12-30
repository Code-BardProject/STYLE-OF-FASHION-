package com.example.admin.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.admin.data.model.FirestoreProductEntity
import com.example.admin.data.model.FurnitureCategory
import com.example.admin.data.model.ProductColorVariant
import com.example.admin.data.model.formatRub
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.media.AdminMediaDraft
import com.example.admin.media.AdminMediaProcessor
import com.example.admin.ui.components.AdminVideoPlayerDialog
import com.example.admin.ui.components.FurnitureProductVisual
import com.example.admin.ui.components.decodeCoilImageModel
import kotlinx.coroutines.launch

private val productImageOptionKeys = listOf(
    "sofa",
    "chair",
    "table",
    "showroom",
    "art_bed",
    "art_lamp",
    "art_sideboard",
    "art_chair"
)

private val presetFinishColors = listOf(
    ProductColorVariant("ivory_boucle", "Кремовый букле", 0xFFEAE4D8L),
    ProductColorVariant("forest_velvet", "Хвойный велюр", 0xFF334A3CL),
    ProductColorVariant("terracotta", "Терракота", 0xFFC85A32L),
    ProductColorVariant("walnut", "Орех", 0xFF6B4C35L),
    ProductColorVariant("brass", "Латунь", 0xFFB8925AL),
    ProductColorVariant("graphite", "Графит", 0xFF2B2E32L),
    ProductColorVariant("emerald", "Изумруд", 0xFF1F5D4AL),
    ProductColorVariant("navy", "Синий сапфир", 0xFF223A5EL)
)

private val presetBadges = listOf("Новинка", "Хит", "Скидка", "Премиум", "Лимитка")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProductEditorDialog(
    initial: FirestoreProductEntity?,
    initialMedia: List<AdminMediaDraft>,
    isLoadingMedia: Boolean,
    onLoadPlayableVideo: suspend (String?, AdminMediaDraft) -> Uri?,
    onMediaWarning: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?, title: String, subtitle: String, article: String, category: String,
        subCategory: String, priceRub: Long, oldPriceRub: Long, widthCm: Long, depthCm: Long, heightCm: Long,
        frameMaterial: String, upholsteryMaterial: String, badge: String, imageKey: String,
        finishName: String, finishHex: Long, colorVariants: List<ProductColorVariant>,
        pickupToday: Boolean, deliveryDays: String, description: String, published: Boolean,
        mediaDrafts: List<AdminMediaDraft>, stockCount: Long
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAdminStrings.current

    var title by remember(initial) { mutableStateOf(initial?.title ?: "") }
    var subtitle by remember(initial) { mutableStateOf(initial?.subtitle ?: "") }
    var article by remember(initial) {
        mutableStateOf(
            initial?.article?.takeIf { it.isNotBlank() }
                ?: "SM-${(1000..9999).random()}"
        )
    }
    var category by remember(initial) {
        mutableStateOf(
            FurnitureCategory.safeParse(initial?.category ?: FurnitureCategory.LOUNGE_HALL.name).name
        )
    }
    var subCategory by remember(initial) { mutableStateOf(initial?.subCategory ?: "") }
    var priceText by remember(initial) { mutableStateOf(initial?.priceRub?.toString() ?: "89000") }
    var oldPriceText by remember(initial) { mutableStateOf(initial?.oldPriceRub?.takeIf { it > 0 }?.toString() ?: "") }
    var stockText by remember(initial) { mutableStateOf((initial?.stockCount ?: 10L).toString()) }
    var widthText by remember(initial) { mutableStateOf(initial?.widthCm?.toString() ?: "210") }
    var depthText by remember(initial) { mutableStateOf(initial?.depthCm?.toString() ?: "95") }
    var heightText by remember(initial) { mutableStateOf(initial?.heightCm?.toString() ?: "78") }
    var frameMaterial by remember(initial) { mutableStateOf(initial?.frameMaterial ?: "Массив дуба") }
    var upholstery by remember(initial) { mutableStateOf(initial?.upholsteryMaterial ?: "Бельгийское букле") }
    var badge by remember(initial) { mutableStateOf(initial?.badge ?: "Новинка") }
    var imageKey by remember(initial) { mutableStateOf(initial?.imageKey ?: "sofa") }
    var pickupToday by remember(initial) { mutableStateOf(initial?.pickupToday ?: true) }
    var deliveryDays by remember(initial) { mutableStateOf(initial?.deliveryDays ?: "1–2 дня") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var published by remember(initial) { mutableStateOf(initial?.published ?: true) }

    var selectedVariants by remember(initial?.id) {
        val base = when {
            initial != null && initial.colorVariants.isNotEmpty() -> initial.colorVariants
            initial != null -> listOf(
                ProductColorVariant(
                    id = "primary",
                    name = initial.finishName.ifBlank { "Кремовый букле" },
                    colorHex = initial.finishHex,
                    coverImageData = initial.coverImageData
                )
            )
            else -> listOf(presetFinishColors.first())
        }
        mutableStateOf(base)
    }

    var customColorName by remember { mutableStateOf("") }
    var customColorHex by remember { mutableStateOf(0xFF8C3B2BL) }
    val customPalette = remember {
        listOf(0xFF8C3B2BL, 0xFF3A5A40L, 0xFF1D3557L, 0xFFD4A373L, 0xFF6D597AL, 0xFF2B2D42L)
    }

    var mediaList by remember(initial?.id) { mutableStateOf(initialMedia) }
    var mediaSyncedFromRemote by remember(initial?.id) { mutableStateOf(initial == null) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var activePickerColor by remember { mutableStateOf<ProductColorVariant?>(null) }
    var previewingVideo by remember(initial?.id) { mutableStateOf<AdminMediaDraft?>(null) }
    var inlineMediaWarning by remember(initial?.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(initial?.id, isLoadingMedia, initialMedia) {
        if (initial != null && !isLoadingMedia && !mediaSyncedFromRemote) {
            mediaList = initialMedia
            mediaSyncedFromRemote = true
        }
    }

    if (previewingVideo != null) {
        AdminVideoPlayerDialog(
            draft = previewingVideo!!,
            productId = initial?.id,
            onResolvePlayableUri = onLoadPlayableVideo,
            onDismiss = { previewingVideo = null }
        )
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        val targetColor = activePickerColor
        if (uris.isNotEmpty()) {
            isProcessingMedia = true
            scope.launch {
                val processed = AdminMediaProcessor.processPickedUris(
                    context = context,
                    uris = uris,
                    variantColorName = targetColor?.name.orEmpty(),
                    variantColorHex = targetColor?.colorHex ?: 0L
                )
                val oversized = processed.filter { it.isOversized }
                val uploadable = processed.filterNot { it.isOversized }
                if (oversized.isNotEmpty()) {
                    val warning = oversized.joinToString("\n") {
                        String.format(strings.videoOversizeWarning, it.fileName)
                    }
                    inlineMediaWarning = warning
                    onMediaWarning(warning)
                } else {
                    inlineMediaWarning = null
                }
                if (uploadable.isNotEmpty()) {
                    mediaList = mediaList + uploadable
                }
                isProcessingMedia = false
            }
        }
    }

    val parsedPrice = priceText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val parsedOldPrice = oldPriceText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val parsedStock = stockText.filter { it.isDigit() }.toLongOrNull()?.coerceIn(0L, 100_000L) ?: 10L
    val discountPct = if (parsedOldPrice > parsedPrice && parsedOldPrice > 0L) {
        (((parsedOldPrice - parsedPrice) * 100L) / parsedOldPrice).toInt()
    } else 0
    val primaryVariant = selectedVariants.firstOrNull() ?: presetFinishColors.first()
    val roomCategories = remember { FurnitureCategory.entries.filter { it != FurnitureCategory.ALL } }
    val selectedCategoryEnum = FurnitureCategory.safeParse(category)
    val canSubmit = title.isNotBlank() && parsedPrice > 0L && !isProcessingMedia
    val previewCover = mediaList.firstOrNull { it.thumbnailDataUri.isNotBlank() }?.thumbnailDataUri
        ?: initial?.coverImageData.orEmpty()

    val submitWithPublished: (Boolean) -> Unit = { publishFlag ->
        onSave(
            initial?.id,
            title,
            subtitle,
            article,
            category,
            subCategory,
            parsedPrice,
            parsedOldPrice,
            widthText.toLongOrNull() ?: 120L,
            depthText.toLongOrNull() ?: 80L,
            heightText.toLongOrNull() ?: 75L,
            frameMaterial,
            upholstery,
            badge,
            imageKey,
            primaryVariant.name,
            primaryVariant.colorHex,
            selectedVariants,
            pickupToday,
            deliveryDays,
            description,
            publishFlag,
            mediaList,
            parsedStock
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val isCompact = maxWidth < 600.dp
            Surface(
                shape = if (isCompact) RoundedCornerShape(0.dp) else RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.background,
                border = if (isCompact) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 6.dp,
                modifier = Modifier
                    .then(
                        if (isCompact) Modifier.fillMaxSize()
                        else Modifier
                            .fillMaxWidth(0.92f)
                            .widthIn(max = 780.dp)
                            .fillMaxHeight(0.94f)
                    )
                    .imePadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Editorial Studio Header with Quick Publish Pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.82f)
                                    )
                                )
                            )
                            .then(if (isCompact) Modifier.statusBarsPadding() else Modifier)
                            .padding(start = 12.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("editor_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.closeBtn,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (initial == null) strings.editorNewTitle else strings.editorEditTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (published) MaterialTheme.colorScheme.tertiary
                                                else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)
                                            )
                                    )
                                    Text(
                                        text = if (published) "Будет опубликован сразу" else "Черновик (скрыт)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            // Top-bar quick Publish button — visible at all times even when scrolled!
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (canSubmit) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = canSubmit) { submitWithPublished(true) }
                                    .testTag("header_publish_product")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudUpload,
                                        contentDescription = strings.publishProductBtn,
                                        tint = if (canSubmit) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.publishProductBtn,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (canSubmit) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Scrollable Studio Content
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Live Storefront Card Preview
                        ProductLivePreviewCard(
                            title = title,
                            subtitle = subtitle,
                            article = article,
                            badge = badge,
                            categoryLabel = strings.categoryLabel(selectedCategoryEnum),
                            priceRub = parsedPrice,
                            oldPriceRub = parsedOldPrice,
                            discountPct = discountPct,
                            stockCount = parsedStock,
                            imageKey = imageKey,
                            coverImageData = previewCover,
                            variants = selectedVariants
                        )

                        // Section 01: Core Model Identity
                        EditorSectionCard(
                            stepLabel = "01",
                            icon = Icons.Outlined.Inventory2,
                            title = strings.editorModelSectionTitle
                        ) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text(strings.fieldTitle) },
                                placeholder = { Text("Например: Диван Милан Буккле") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("product_title_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = article,
                                    onValueChange = { article = it.take(40) },
                                    label = { Text(strings.fieldArticle) },
                                    placeholder = { Text("SM-1042") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.45f).testTag("product_article_input")
                                )
                                OutlinedTextField(
                                    value = badge,
                                    onValueChange = { badge = it.take(30) },
                                    label = { Text(strings.fieldBadge) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.55f)
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(presetBadges) { b ->
                                    val active = badge.equals(b, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) MaterialTheme.colorScheme.secondary else Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(50))
                                            .clickable { badge = if (active) "" else b }
                                    ) {
                                        Text(
                                            text = b,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = subtitle,
                                onValueChange = { subtitle = it },
                                label = { Text(strings.fieldSubtitle) },
                                placeholder = { Text("Краткое описание для карточки в каталоге") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Section 02: Interactive Split Category + Subcategory Selector
                        EditorSectionCard(
                            stepLabel = "02",
                            icon = Icons.Outlined.Category,
                            title = if (subCategory.isNotBlank()) {
                                "${strings.categoryLabel(selectedCategoryEnum)} · ${strings.subCategoryLabel(subCategory)}"
                            } else {
                                strings.categoryLabel(selectedCategoryEnum)
                            }
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val showSideBySide = maxWidth >= 220.dp
                                if (showSideBySide) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f))
                                                .padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = strings.fieldCategory,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                            roomCategories.forEach { cat ->
                                                val active = category == cat.name
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            category = cat.name
                                                            if (subCategory !in cat.subCategories) {
                                                                subCategory = ""
                                                            }
                                                        }
                                                        .testTag("editor_cat_${cat.id}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = strings.categoryLabel(cat),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        if (cat.subCategories.isNotEmpty()) {
                                                            Spacer(Modifier.width(4.dp))
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                                contentDescription = null,
                                                                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = selectedCategoryEnum.subCategories.isNotEmpty(),
                                            enter = fadeIn() + expandHorizontally(),
                                            exit = fadeOut() + shrinkHorizontally(),
                                            modifier = Modifier.weight(1.05f)
                                        ) {
                                            AnimatedContent(
                                                targetState = selectedCategoryEnum,
                                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                                label = "subCategorySidePanel"
                                            ) { activeCat ->
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                                                        .border(
                                                            1.dp,
                                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
                                                            RoundedCornerShape(16.dp)
                                                        )
                                                        .padding(8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = strings.fieldSubCategory,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                    val noneActive = subCategory.isBlank()
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = if (noneActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (noneActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = 48.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable { subCategory = "" }
                                                            .testTag("editor_subcat_none")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = strings.subCategoryNoneOption,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = if (noneActive) FontWeight.Bold else FontWeight.Medium,
                                                                color = if (noneActive) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (noneActive) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Check,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.onSecondary,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    activeCat.subCategories.forEach { subOpt ->
                                                        val subActive = subCategory == subOpt
                                                        Surface(
                                                            shape = RoundedCornerShape(12.dp),
                                                            color = if (subActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (subActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                                            ),
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .heightIn(min = 48.dp)
                                                                .clip(RoundedCornerShape(12.dp))
                                                                .clickable { subCategory = subOpt }
                                                                .testTag("editor_subcat_${activeCat.id}_$subOpt")
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Text(
                                                                    text = strings.subCategoryLabel(subOpt),
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = if (subActive) FontWeight.Bold else FontWeight.Medium,
                                                                    color = if (subActive) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                                                    maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f)
                                                                )
                                                                if (subActive) {
                                                                    Icon(
                                                                        imageVector = Icons.Outlined.Check,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.onSecondary,
                                                                        modifier = Modifier.size(14.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(strings.fieldCategory, style = MaterialTheme.typography.labelMedium)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            roomCategories.forEach { cat ->
                                                val active = category == cat.name
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(50))
                                                        .clickable {
                                                            category = cat.name
                                                            if (subCategory !in cat.subCategories) subCategory = ""
                                                        }
                                                        .testTag("editor_cat_${cat.id}")
                                                ) {
                                                    Text(
                                                        text = strings.categoryLabel(cat),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (selectedCategoryEnum.subCategories.isNotEmpty()) {
                                            Text(strings.fieldSubCategory, style = MaterialTheme.typography.labelMedium)
                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                selectedCategoryEnum.subCategories.forEach { subOpt ->
                                                    val subActive = subCategory == subOpt
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (subActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(50))
                                                            .clickable { subCategory = subOpt }
                                                            .testTag("editor_subcat_${selectedCategoryEnum.id}_$subOpt")
                                                    ) {
                                                        Text(
                                                            text = strings.subCategoryLabel(subOpt),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (subActive) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Section 03: Price (֏), Dimensions & Stock Count
                        EditorSectionCard(
                            stepLabel = "03",
                            icon = Icons.Outlined.Straighten,
                            title = "Цена (֏), размеры и склад"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = priceText,
                                    onValueChange = { priceText = it.filter { c -> c.isDigit() } },
                                    label = { Text(strings.fieldPrice) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("product_price_input")
                                )
                                OutlinedTextField(
                                    value = oldPriceText,
                                    onValueChange = { oldPriceText = it.filter { c -> c.isDigit() } },
                                    label = { Text(strings.fieldOldPrice) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (discountPct > 0) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Покупатели увидят скидку −$discountPct% (экономия ${formatRub(parsedOldPrice - parsedPrice)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = widthText,
                                    onValueChange = { widthText = it.filter { c -> c.isDigit() } },
                                    label = { Text(strings.fieldWidth) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = depthText,
                                    onValueChange = { depthText = it.filter { c -> c.isDigit() } },
                                    label = { Text(strings.fieldDepth) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = heightText,
                                    onValueChange = { heightText = it.filter { c -> c.isDigit() } },
                                    label = { Text(strings.fieldHeight) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = stockText,
                                onValueChange = { stockText = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text("Остаток на складе (шт.)") },
                                supportingText = { Text("При 5 шт. и меньше появится уведомление о дефиците") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("product_stock_input")
                            )
                        }

                        // Section 04: Colors & Per-color media
                        EditorSectionCard(
                            stepLabel = "04",
                            icon = Icons.Outlined.Palette,
                            title = String.format(strings.colorsSectionTitle, selectedVariants.size)
                        ) {
                            Text(
                                text = strings.colorsSectionHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val combinedPresets = (presetFinishColors + selectedVariants).distinctBy { it.name.lowercase() }
                                combinedPresets.forEach { preset ->
                                    val isSelected = selectedVariants.any { it.name.equals(preset.name, ignoreCase = true) }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                selectedVariants = if (isSelected) {
                                                    if (selectedVariants.size > 1) {
                                                        selectedVariants.filterNot { it.name.equals(preset.name, ignoreCase = true) }
                                                    } else selectedVariants
                                                } else {
                                                    selectedVariants + preset
                                                }
                                            }
                                            .testTag("color_chip_${preset.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(preset.colorHex))
                                                    .border(0.7.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                                            )
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = customColorName,
                                    onValueChange = { customColorName = it.take(40) },
                                    label = { Text(strings.customColorNameLabel) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val clean = customColorName.trim()
                                        if (clean.isNotEmpty()) {
                                            val newVariant = ProductColorVariant(
                                                id = "c_${System.currentTimeMillis().toString().takeLast(6)}",
                                                name = clean,
                                                colorHex = customColorHex
                                            )
                                            if (selectedVariants.none { it.name.equals(clean, ignoreCase = true) }) {
                                                selectedVariants = selectedVariants + newVariant
                                            }
                                            customColorName = ""
                                        }
                                    },
                                    enabled = customColorName.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = strings.addColorBtn, modifier = Modifier.size(18.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                customPalette.forEach { hex ->
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { customColorHex = hex }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(
                                                    width = if (customColorHex == hex) 2.5.dp else 1.dp,
                                                    color = if (customColorHex == hex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                    shape = CircleShape
                                                )
                                        )
                                    }
                                }
                            }

                            selectedVariants.forEach { variant ->
                                val colorMedia = mediaList.filter {
                                    it.variantColorName.equals(variant.name, ignoreCase = true) ||
                                        (it.variantColorName.isBlank() && it.variantColorHex == variant.colorHex && variant.colorHex != 0L)
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(variant.colorHex))
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            )
                                            Text(
                                                text = String.format(strings.mediaForColorTitle, variant.name),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (colorMedia.isNotEmpty()) {
                                                Text(
                                                    text = "${colorMedia.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                activePickerColor = variant
                                                mediaPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                                )
                                            },
                                            enabled = !isProcessingMedia,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("pick_media_color_${variant.id}")
                                        ) {
                                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = String.format(strings.pickMediaForColorBtn, variant.name),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (colorMedia.isNotEmpty()) {
                                            AdminMediaStrip(
                                                items = colorMedia,
                                                onPlayVideo = { draft -> previewingVideo = draft },
                                                onRemove = { id -> mediaList = mediaList.filterNot { it.id == id } }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Section 05: General Photos & Videos
                        EditorSectionCard(
                            stepLabel = "05",
                            icon = Icons.Outlined.Collections,
                            title = strings.generalMediaTitle
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = String.format(strings.mediaAddedCount, mediaList.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isProcessingMedia || isLoadingMedia) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isProcessingMedia) {
                                        activePickerColor = null
                                        mediaPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    }
                                    .testTag("product_pick_media_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AddPhotoAlternate,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.pickUnlimitedMediaBtn,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Фото и короткие видео (до 38 МБ) появятся в галерее товара",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = inlineMediaWarning != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = inlineMediaWarning.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            val generalMedia = mediaList.filter { it.variantColorName.isBlank() }
                            if (generalMedia.isNotEmpty()) {
                                AdminMediaStrip(
                                    items = generalMedia,
                                    onPlayVideo = { draft -> previewingVideo = draft },
                                    onRemove = { id -> mediaList = mediaList.filterNot { it.id == id } }
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(productImageOptionKeys) { key ->
                                    val active = imageKey == key
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(50))
                                            .clickable { imageKey = key }
                                    ) {
                                        Text(
                                            text = strings.imageOptionLabel(key),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Section 06: Materials, Delivery, Description & Visibility
                        EditorSectionCard(
                            stepLabel = "06",
                            icon = Icons.Outlined.LocalOffer,
                            title = "Описание, доставка и публикация"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = frameMaterial,
                                    onValueChange = { frameMaterial = it },
                                    label = { Text(strings.fieldFrame) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = upholstery,
                                    onValueChange = { upholstery = it },
                                    label = { Text(strings.fieldUpholstery) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = deliveryDays,
                                onValueChange = { deliveryDays = it },
                                label = { Text(strings.fieldDeliveryDays) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = { Text(strings.fieldDescription) },
                                minLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.fieldPickupToday, style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = pickupToday, onCheckedChange = { pickupToday = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.fieldPublishedNow, style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = published, onCheckedChange = { published = it })
                            }
                        }
                    }

                    // Sticky Dual-Action Footer (ALWAYS pinned & visible!)
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isCompact) Modifier.navigationBarsPadding() else Modifier)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AnimatedVisibility(visible = !canSubmit && !isProcessingMedia) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                                        .padding(horizontal = 16.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = when {
                                            title.isBlank() -> "Укажите название товара, чтобы опубликовать"
                                            parsedPrice <= 0L -> "Укажите цену больше 0 ֏, чтобы опубликовать"
                                            else -> "Проверьте обязательные поля"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    enabled = canSubmit,
                                    onClick = { submitWithPublished(false) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("save_draft_product")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VisibilityOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Сохранить товар",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                Button(
                                    enabled = canSubmit,
                                    onClick = { submitWithPublished(true) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("confirm_save_product")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (initial == null) "Опубликовать товар" else "Сохранить и опубликовать",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductLivePreviewCard(
    title: String,
    subtitle: String,
    article: String,
    badge: String,
    categoryLabel: String,
    priceRub: Long,
    oldPriceRub: Long,
    discountPct: Int,
    stockCount: Long,
    imageKey: String,
    coverImageData: String,
    variants: List<ProductColorVariant>
) {
    val accentHex = variants.firstOrNull()?.colorHex ?: 0xFFEAE4D8L
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth().testTag("editor_live_preview")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ПРЕДПРОСМОТР КАРТОЧКИ",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = categoryLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    FurnitureProductVisual(
                        imageKey = imageKey,
                        accentColor = Color(accentHex),
                        contentDescription = title.ifBlank { "Предпросмотр" },
                        coverImageData = coverImageData,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (discountPct > 0) {
                        Surface(
                            shape = RoundedCornerShape(bottomEnd = 10.dp),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            Text(
                                text = "−$discountPct%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (badge.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (article.isNotBlank()) {
                            Text(
                                text = article,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = title.ifBlank { "Название новой модели" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (title.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (priceRub > 0L) formatRub(priceRub) else "0 ֏",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (oldPriceRub > priceRub && oldPriceRub > 0L) {
                            Text(
                                text = formatRub(oldPriceRub),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        variants.take(5).forEach { v ->
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(v.colorHex))
                                    .border(0.7.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (stockCount <= 0L) "Нет в наличии" else "Склад: $stockCount шт.",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (stockCount <= 5L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSectionCard(
    stepLabel: String,
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ШАГ $stepLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun AdminMediaStrip(
    items: List<AdminMediaDraft>,
    onPlayVideo: (AdminMediaDraft) -> Unit,
    onRemove: (String) -> Unit
) {
    val strings = LocalAdminStrings.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        items(items, key = { it.id }) { item ->
            val decoded = remember(item.thumbnailDataUri) { decodeCoilImageModel(item.thumbnailDataUri) }
            val isVideo = item.mediaType.equals("VIDEO", ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .then(
                        if (isVideo) Modifier.clickable { onPlayVideo(item) } else Modifier
                    )
            ) {
                if (decoded != null) {
                    AsyncImage(
                        model = decoded,
                        contentDescription = item.fileName.ifBlank { strings.mediaItemDesc },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Videocam,
                            contentDescription = strings.videoBadgeLabel,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                if (isVideo) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayCircleOutline,
                                contentDescription = strings.videoPlayDesc,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = item.formattedDuration().ifBlank { strings.videoBadgeLabel },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopEnd,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .clickable { onRemove(item.id) }
                        .padding(4.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = CircleShape,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = strings.deleteProductMediaDesc,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
