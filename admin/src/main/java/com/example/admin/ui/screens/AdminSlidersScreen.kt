package com.example.admin.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.admin.data.model.FirestoreProductEntity
import com.example.admin.data.model.HeroSliderEntity
import com.example.admin.data.model.SliderCtaAction
import com.example.admin.data.model.SliderHeadingSize
import com.example.admin.i18n.LocalAdminStrings
import com.example.admin.media.AdminMediaDraft
import com.example.admin.ui.components.AdminSliderCard
import com.example.admin.ui.components.AdminVideoPlayerDialog
import com.example.admin.ui.components.SliderKpiChip
import com.example.admin.ui.components.StilModyBrandHeader
import com.example.admin.ui.viewmodel.UiState

private enum class SliderStatusFilter { ALL, PUBLISHED, HIDDEN }

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AdminSlidersScreen(
    slidersState: UiState<List<HeroSliderEntity>>,
    productsState: UiState<List<FirestoreProductEntity>>,
    isBusy: Boolean,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSaveSlider: (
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
    ) -> Unit,
    onMoveSliderUp: (HeroSliderEntity) -> Unit,
    onMoveSliderDown: (HeroSliderEntity) -> Unit,
    onDuplicateSlider: (HeroSliderEntity) -> Unit,
    onTogglePublished: (HeroSliderEntity) -> Unit,
    onDeleteSlider: (String) -> Unit,
    onLoadPlayableVideo: suspend (String?, AdminMediaDraft) -> Uri?,
    onMediaWarning: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAdminStrings.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingSlider by remember { mutableStateOf<HeroSliderEntity?>(null) }
    var pendingDelete by remember { mutableStateOf<HeroSliderEntity?>(null) }
    var previewingVideoSlider by remember { mutableStateOf<HeroSliderEntity?>(null) }
    var activeFilter by remember { mutableStateOf(SliderStatusFilter.ALL) }

    val allSliders = (slidersState as? UiState.Success)?.data ?: emptyList()
    val linkableProducts = remember(productsState) { buildLinkableProducts(productsState) }

    val publishedCount = remember(allSliders) { allSliders.count { it.published } }
    val hiddenCount = remember(allSliders) { allSliders.count { !it.published } }
    val videoCount = remember(allSliders) { allSliders.count { it.mediaType.equals("VIDEO", ignoreCase = true) } }
    val linkedCount = remember(allSliders) {
        allSliders.count { SliderCtaAction.safeParse(it.ctaAction) != SliderCtaAction.NEXT_SLIDE }
    }

    val displayedSliders = remember(allSliders, activeFilter) {
        when (activeFilter) {
            SliderStatusFilter.ALL -> allSliders
            SliderStatusFilter.PUBLISHED -> allSliders.filter { it.published }
            SliderStatusFilter.HIDDEN -> allSliders.filter { !it.published }
        }
    }

    if (showCreateDialog || editingSlider != null) {
        AdminSliderEditorDialog(
            initial = editingSlider,
            nextSortOrder = (allSliders.maxOfOrNull { it.sortOrder } ?: -1L) + 1L,
            linkableProducts = linkableProducts,
            onLoadPlayableVideo = onLoadPlayableVideo,
            onMediaWarning = onMediaWarning,
            onDismiss = {
                showCreateDialog = false
                editingSlider = null
            },
            onSave = { existingId, mediaDraft, existingMediaType, existingBgImageData, existingBgVideoDataUri, existingVideoChunkCount, existingVideoFileName, existingVideoMimeType, headingText, headingSize, headingColorHex, descriptionText, descriptionColorHex, ctaLabel, ctaAction, ctaProductId, ctaProductTitle, ctaCategory, ctaPromoCode, ctaExternalUrl, discountBadge, slideDurationSeconds, sortOrder, published ->
                onSaveSlider(
                    existingId,
                    mediaDraft,
                    existingMediaType,
                    existingBgImageData,
                    existingBgVideoDataUri,
                    existingVideoChunkCount,
                    existingVideoFileName,
                    existingVideoMimeType,
                    headingText,
                    headingSize,
                    headingColorHex,
                    descriptionText,
                    descriptionColorHex,
                    ctaLabel,
                    ctaAction,
                    ctaProductId,
                    ctaProductTitle,
                    ctaCategory,
                    ctaPromoCode,
                    ctaExternalUrl,
                    discountBadge,
                    slideDurationSeconds,
                    sortOrder,
                    published
                )
                showCreateDialog = false
                editingSlider = null
            }
        )
    }

    previewingVideoSlider?.let { target ->
        AdminVideoPlayerDialog(
            draft = AdminMediaDraft(
                id = target.id,
                mediaType = "VIDEO",
                thumbnailDataUri = target.backgroundImageData,
                videoDataUri = target.backgroundVideoDataUri,
                chunkCount = target.videoChunkCount,
                fileName = target.videoFileName.ifBlank { target.headingText },
                mimeType = target.videoMimeType.ifBlank { "video/mp4" }
            ),
            productId = target.id,
            onResolvePlayableUri = onLoadPlayableVideo,
            onDismiss = { previewingVideoSlider = null }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(strings.confirmDeleteSliderTitle) },
            text = { Text(String.format(strings.confirmDeleteSliderBody, target.headingText)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSlider(target.id)
                        pendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_slider")
                ) {
                    Text(strings.deleteBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 820.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StilModyBrandHeader(subtitle = strings.slidersHeaderLabel, isAdminBadge = true)
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = String.format(strings.slidersTitle, allSliders.size),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${strings.sliderKpiPublished}: $publishedCount · ${strings.sliderKpiVideo}: $videoCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = { showCreateDialog = true },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("add_slider_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addSliderBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (slidersState is UiState.Success && allSliders.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SliderKpiChip(
                                label = strings.sliderKpiTotal,
                                value = allSliders.size.toString(),
                                icon = Icons.Outlined.ViewCarousel,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            SliderKpiChip(
                                label = strings.sliderKpiPublished,
                                value = publishedCount.toString(),
                                icon = Icons.Outlined.Visibility,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            SliderKpiChip(
                                label = strings.sliderKpiVideo,
                                value = videoCount.toString(),
                                icon = Icons.Outlined.Videocam,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                            SliderKpiChip(
                                label = strings.sliderKpiLinked,
                                value = linkedCount.toString(),
                                icon = Icons.Outlined.Link,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = activeFilter == SliderStatusFilter.ALL,
                                onClick = { activeFilter = SliderStatusFilter.ALL },
                                label = { Text(String.format(strings.sliderFilterAll, allSliders.size)) }
                            )
                            FilterChip(
                                selected = activeFilter == SliderStatusFilter.PUBLISHED,
                                onClick = { activeFilter = SliderStatusFilter.PUBLISHED },
                                label = { Text(String.format(strings.sliderFilterPublished, publishedCount)) }
                            )
                            FilterChip(
                                selected = activeFilter == SliderStatusFilter.HIDDEN,
                                onClick = { activeFilter = SliderStatusFilter.HIDDEN },
                                label = { Text(String.format(strings.sliderFilterHidden, hiddenCount)) }
                            )
                        }
                    }
                }
            }

            when (slidersState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = slidersState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (allSliders.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("empty_sliders_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ViewCarousel,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = strings.emptySlidersTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = strings.emptySlidersDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { showCreateDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(strings.addFirstSliderBtn)
                                    }
                                }
                            }
                        }
                    } else {
                        itemsIndexed(displayedSliders, key = { _, item -> item.id }) { idx, slider ->
                            val canMove = activeFilter == SliderStatusFilter.ALL
                            AdminSliderCard(
                                slider = slider,
                                positionNumber = allSliders.indexOfFirst { it.id == slider.id } + 1,
                                canMoveUp = canMove && idx > 0,
                                canMoveDown = canMove && idx < displayedSliders.lastIndex,
                                onMoveUp = { onMoveSliderUp(slider) },
                                onMoveDown = { onMoveSliderDown(slider) },
                                onPlayVideo = { previewingVideoSlider = slider },
                                onEdit = { editingSlider = slider },
                                onDuplicate = { onDuplicateSlider(slider) },
                                onTogglePublished = { onTogglePublished(slider) },
                                onDelete = { pendingDelete = slider }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
