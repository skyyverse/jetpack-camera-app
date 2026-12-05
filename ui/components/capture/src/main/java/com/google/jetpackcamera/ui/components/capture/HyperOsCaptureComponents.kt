/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.google.jetpackcamera.ui.components.capture

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.jetpackcamera.model.AspectRatio
import com.google.jetpackcamera.model.CaptureMode
import com.google.jetpackcamera.model.CaptureSubModeId
import com.google.jetpackcamera.model.DEFAULT_HDR_DYNAMIC_RANGE
import com.google.jetpackcamera.model.DEFAULT_HDR_IMAGE_OUTPUT
import com.google.jetpackcamera.model.DynamicRange
import com.google.jetpackcamera.model.FlashMode
import com.google.jetpackcamera.model.ImageOutputFormat
import com.google.jetpackcamera.model.TARGET_FPS_60
import com.google.jetpackcamera.model.TARGET_FPS_AUTO
import com.google.jetpackcamera.model.VideoQuality
import com.google.jetpackcamera.ui.components.capture.quicksettings.CameraFlashMode
import com.google.jetpackcamera.ui.components.capture.quicksettings.ui.FlashModeIndicator
import com.google.jetpackcamera.ui.components.capture.quicksettings.ui.HdrIndicator
import com.google.jetpackcamera.ui.controller.quicksettings.QuickSettingsController
import com.google.jetpackcamera.ui.uistate.SingleSelectableUiState
import com.google.jetpackcamera.ui.uistate.capture.AspectRatioUiState
import com.google.jetpackcamera.ui.uistate.capture.CaptureModeOption
import com.google.jetpackcamera.ui.uistate.capture.CaptureModeUiState
import com.google.jetpackcamera.ui.uistate.capture.FlashModeUiState
import com.google.jetpackcamera.ui.uistate.capture.HdrUiState
import com.google.jetpackcamera.ui.uistate.capture.compound.CaptureUiState
import com.google.jetpackcamera.ui.uistate.capture.compound.QuickSettingsUiState

private val HyperOsScrimColor = Color.Black.copy(alpha = 0.45f)
private val HyperOsPanelColor = Color(0xF21C1C1E)
private val HyperOsCellColor = Color.White.copy(alpha = 0.08f)
private val HyperOsCellActiveColor = Color(0xFFFFD54F).copy(alpha = 0.22f)
private val HyperOsAccentColor = Color(0xFFFFD54F)
private val HyperOsOnAccentColor = Color.Black
private val HyperOsOpenAccentColor = Color(0xFFFF5A5F)

private const val HYPEROS_TOP_BAR_HEIGHT_DP = 48
private const val HYPEROS_MIN_TOUCH_TARGET_DP = 40

/**
 * HyperOS-style top status bar with indicator icons, an aspect-ratio shortcut, a quick settings
 * expand arrow, and a video quality/frame-rate chip.
 */
@Composable
fun HyperOsTopBar(
    uiState: () -> CaptureUiState.Ready,
    quickSettingsController: QuickSettingsController?,
    isQuickSettingsOpen: Boolean,
    isRecording: Boolean,
    onToggleQuickSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUiState by rememberUpdatedState(uiState)
    val ready = currentUiState()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(HYPEROS_TOP_BAR_HEIGHT_DP.dp)
            .padding(horizontal = 8.dp)
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlashModeIndicator(flashModeUiState = ready.flashModeUiState)
            HdrIndicator(hdrUiState = ready.hdrUiState)
            StabilizationIcon(stabilizationUiState = ready.stabilizationUiState)
            HyperOsAspectRatioButton(
                aspectRatioUiState = ready.aspectRatioUiState,
                onSetAspectRatio = { quickSettingsController?.setAspectRatio(it) }
            )
        }

        val arrowRotation by animateFloatAsState(
            targetValue = if (isQuickSettingsOpen) 180f else 0f,
            animationSpec = tween(),
            label = "hyperOsQuickSettingsArrowRotation"
        )
        val toggleDescription = stringResource(
            if (isQuickSettingsOpen) {
                R.string.quick_settings_toggle_open_description
            } else {
                R.string.quick_settings_toggle_closed_description
            }
        )
        if (!isRecording) {
            IconButton(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(HYPEROS_MIN_TOUCH_TARGET_DP.dp)
                    .testTag(QUICK_SETTINGS_DROP_DOWN)
                    .semantics {
                        contentDescription = toggleDescription
                    },
                onClick = onToggleQuickSettings
            ) {
                Icon(
                    modifier = Modifier
                        .size(24.dp)
                        .rotate(arrowRotation),
                    painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                    contentDescription = null,
                    tint = if (isQuickSettingsOpen) HyperOsOpenAccentColor else Color.White
                )
            }
        }

        if (ready.captureMode == CaptureMode.VIDEO_ONLY &&
            ready.supportedVideoQualities.isNotEmpty()
        ) {
            HyperOsVideoQualityChip(
                videoQuality = ready.videoQuality,
                targetFrameRate = ready.targetFrameRate,
                enabled = !isRecording,
                onClick = { /* Opened by the chip itself below. */ },
                modifier = Modifier.align(Alignment.CenterEnd),
                supportedVideoQualities = ready.supportedVideoQualities,
                supportedFrameRates = ready.supportedFrameRates,
                isForce60FpsEnabled = ready.isForce60FpsEnabled,
                onVideoQualitySelected = { quickSettingsController?.setVideoQuality(it) },
                onTargetFrameRateSelected = { quickSettingsController?.setTargetFrameRate(it) }
            )
        }
    }
}

@Composable
private fun HyperOsAspectRatioButton(
    aspectRatioUiState: AspectRatioUiState,
    onSetAspectRatio: (AspectRatio) -> Unit
) {
    if (aspectRatioUiState !is AspectRatioUiState.Available) return
    val availableRatios = aspectRatioUiState.availableAspectRatios.selectableValues()
    if (availableRatios.isEmpty()) return
    val label = stringResource(aspectRatioUiState.selectedAspectRatio.labelRes())
    val aspectRatioDescription = stringResource(
        R.string.hyperos_aspect_ratio_content_description,
        label
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(role = Role.Button) {
                onSetAspectRatio(availableRatios.nextAfter(aspectRatioUiState.selectedAspectRatio))
            }
            .testTag(HYPEROS_ASPECT_RATIO_BUTTON)
            .semantics {
                contentDescription = aspectRatioDescription
            }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            modifier = Modifier.size(14.dp),
            painter = painterResource(aspectRatioUiState.selectedAspectRatio.iconRes()),
            contentDescription = null,
            tint = Color.White
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
        )
    }
}

/**
 * Video quality and frame-rate chip shown in the video capture mode.
 *
 * The chip displays the active quality and frame rate and opens [HyperOsVideoSettingsDialog] when
 * tapped.
 */
@Composable
fun HyperOsVideoQualityChip(
    videoQuality: VideoQuality,
    targetFrameRate: Int,
    supportedVideoQualities: List<VideoQuality>,
    supportedFrameRates: List<Int>,
    onVideoQualitySelected: (VideoQuality) -> Unit,
    onTargetFrameRateSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isForce60FpsEnabled: Boolean = false,
    onClick: () -> Unit = {}
) {
    var isDialogOpen by remember { mutableStateOf(false) }
    val qualityLabel = videoQuality.label()
    val frameRateLabel = targetFrameRate.frameRateLabel(isForce60FpsEnabled)
    val chipLabel = stringResource(
        R.string.hyperos_video_quality_frame_rate_format,
        qualityLabel,
        frameRateLabel
    )
    val videoSettingsDescription = stringResource(
        R.string.hyperos_video_settings_content_description
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    onClick()
                    isDialogOpen = true
                }
            )
            .testTag(HYPEROS_VIDEO_QUALITY_CHIP)
            .semantics {
                contentDescription = videoSettingsDescription
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            modifier = Modifier.size(14.dp),
            painter = painterResource(R.drawable.ic_videocam_outline),
            contentDescription = null,
            tint = Color.White
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = chipLabel,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    if (isDialogOpen) {
        HyperOsVideoSettingsDialog(
            videoQuality = videoQuality,
            targetFrameRate = targetFrameRate,
            supportedVideoQualities = supportedVideoQualities,
            supportedFrameRates = supportedFrameRates,
            isForce60FpsEnabled = isForce60FpsEnabled,
            onVideoQualitySelected = onVideoQualitySelected,
            onTargetFrameRateSelected = onTargetFrameRateSelected,
            onDismiss = { isDialogOpen = false }
        )
    }
}

/**
 * Dark, rounded dialog for selecting the video resolution and frame rate. Selections apply
 * immediately.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HyperOsVideoSettingsDialog(
    videoQuality: VideoQuality,
    targetFrameRate: Int,
    supportedVideoQualities: List<VideoQuality>,
    supportedFrameRates: List<Int>,
    onVideoQualitySelected: (VideoQuality) -> Unit,
    onTargetFrameRateSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
    isForce60FpsEnabled: Boolean = false
) {
    val qualityOptions = (listOf(VideoQuality.UNSPECIFIED) + supportedVideoQualities).distinct()
    val frameRateOptions = (listOf(TARGET_FPS_AUTO) + supportedFrameRates).distinct()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(HyperOsPanelColor)
                .padding(20.dp)
                .testTag(HYPEROS_VIDEO_SETTINGS_DIALOG),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.hyperos_video_settings_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.hyperos_video_settings_close),
                        tint = Color.White
                    )
                }
            }
            Text(
                text = stringResource(R.string.hyperos_video_settings_resolution),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.7f)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                qualityOptions.forEach { quality ->
                    HyperOsSelectionPill(
                        label = stringResource(quality.labelRes()),
                        isSelected = quality == videoQuality,
                        testTag = hyperosQualityOptionTag(quality.name),
                        onClick = { onVideoQualitySelected(quality) }
                    )
                }
            }
            Text(
                text = stringResource(R.string.hyperos_video_settings_frame_rate),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.7f)
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                frameRateOptions.forEach { frameRate ->
                    HyperOsSelectionPill(
                        label = frameRate.frameRateLabel(isForce60FpsEnabled),
                        isSelected = frameRate == targetFrameRate,
                        testTag = hyperosFrameRateOptionTag(frameRate),
                        onClick = { onTargetFrameRateSelected(frameRate) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HyperOsSelectionPill(
    label: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Text(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isSelected) HyperOsAccentColor else HyperOsCellColor)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics { selected = isSelected }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (isSelected) HyperOsOnAccentColor else Color.White
    )
}

/**
 * HyperOS-style mode selector showing Photo, Video, and supported sub-modes as pills.
 */
@Composable
fun HyperOsModeSelector(
    options: List<CaptureModeOption>,
    selectedCaptureMode: CaptureMode,
    selectedSubModeId: CaptureSubModeId,
    onSelect: (CaptureMode, CaptureSubModeId) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.size < 2) return
    Row(
        modifier = modifier
            .testTag(HYPEROS_MODE_SELECTOR)
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option.captureMode == selectedCaptureMode &&
                option.subModeId == selectedSubModeId
            val label = stringResource(option.labelResId)
            Text(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) HyperOsAccentColor else Color.Transparent)
                    .clickable(role = Role.Button) {
                        onSelect(option.captureMode, option.subModeId)
                    }
                    .testTag(
                        hyperosModeOptionTag(
                            captureMode = option.captureMode.name,
                            subModeId = option.subModeId.value
                        )
                    )
                    .semantics { selected = isSelected }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) HyperOsOnAccentColor else Color.White,
                maxLines = 1
            )
        }
    }
}

/**
 * HyperOS-style two-column quick settings grid. Cells cycle or toggle their setting in place;
 * video quality and frame rate cells are shown only in video mode.
 */
@Composable
fun HyperOsQuickSettingsGrid(
    quickSettingsUiState: QuickSettingsUiState.Available,
    captureMode: CaptureMode,
    selectedVideoQuality: VideoQuality,
    supportedVideoQualities: List<VideoQuality>,
    selectedTargetFrameRate: Int,
    supportedFrameRates: List<Int>,
    controller: QuickSettingsController,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    isForce60FpsEnabled: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(QUICK_SETTINGS_BOTTOM_SHEET),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.hyperos_quick_settings_title),
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HyperOsFlashCell(
                flashModeUiState = quickSettingsUiState.flashModeUiState,
                onSetFlashMode = controller::setFlash,
                modifier = Modifier.weight(1f)
            )
            HyperOsHdrCell(
                hdrUiState = quickSettingsUiState.hdrUiState,
                captureMode = captureMode,
                controller = controller,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (captureMode == CaptureMode.STANDARD) {
                HyperOsCaptureModeCell(
                    captureModeUiState = quickSettingsUiState.captureModeUiState,
                    onSetCaptureMode = controller::setCaptureMode,
                    modifier = Modifier.weight(1f)
                )
            }
            HyperOsAspectRatioCell(
                aspectRatioUiState = quickSettingsUiState.aspectRatioUiState,
                onSetAspectRatio = controller::setAspectRatio,
                modifier = Modifier.weight(1f)
            )
        }
        if (captureMode == CaptureMode.VIDEO_ONLY && supportedVideoQualities.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HyperOsVideoQualityCell(
                    videoQuality = selectedVideoQuality,
                    supportedVideoQualities = supportedVideoQualities,
                    onSetVideoQuality = controller::setVideoQuality,
                    modifier = Modifier.weight(1f)
                )
                HyperOsFrameRateCell(
                    targetFrameRate = selectedTargetFrameRate,
                    supportedFrameRates = supportedFrameRates,
                    onSetTargetFrameRate = controller::setTargetFrameRate,
                    isForce60FpsEnabled = isForce60FpsEnabled,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        HyperOsQuickSettingsCell(
            title = stringResource(R.string.hyperos_settings_content_description),
            value = stringResource(R.string.quick_settings_more_text),
            icon = painterResource(R.drawable.settings_photo_camera_icon),
            isActive = false,
            testTag = SETTINGS_BUTTON,
            onClick = onNavigateToSettings
        )
    }
}

@Composable
private fun HyperOsFlashCell(
    flashModeUiState: FlashModeUiState,
    onSetFlashMode: (FlashMode) -> Unit,
    modifier: Modifier = Modifier
) {
    if (flashModeUiState !is FlashModeUiState.Available) return
    val selectableModes = flashModeUiState.availableFlashModes.selectableValues()
    HyperOsQuickSettingsCell(
        modifier = modifier,
        title = stringResource(R.string.quick_settings_title_flash_mode),
        value = stringResource(flashModeUiState.selectedFlashMode.subtitleRes()),
        icon = flashModeUiState.selectedFlashMode.cameraFlashMode().getPainter(),
        isActive = flashModeUiState.selectedFlashMode != FlashMode.OFF,
        testTag = ROW_QUICK_SETTINGS_FLASH,
        onClick = {
            if (selectableModes.isNotEmpty()) {
                onSetFlashMode(selectableModes.nextAfter(flashModeUiState.selectedFlashMode))
            }
        }
    )
}

@Composable
private fun HyperOsHdrCell(
    hdrUiState: HdrUiState,
    captureMode: CaptureMode,
    controller: QuickSettingsController,
    modifier: Modifier = Modifier
) {
    if (hdrUiState !is HdrUiState.Available) return
    val isHdrOn = hdrUiState.isSupported &&
        (
            hdrUiState.selectedDynamicRange == DEFAULT_HDR_DYNAMIC_RANGE ||
                hdrUiState.selectedImageFormat == DEFAULT_HDR_IMAGE_OUTPUT
            )
    HyperOsQuickSettingsCell(
        modifier = modifier,
        title = stringResource(R.string.quick_settings_title_hdr),
        value = stringResource(
            if (isHdrOn) {
                R.string.quick_settings_dynamic_range_hdr
            } else {
                R.string.quick_settings_dynamic_range_sdr
            }
        ),
        icon = painterResource(
            if (isHdrOn) R.drawable.ic_hdr_on else R.drawable.ic_hdr_off
        ),
        isActive = isHdrOn,
        testTag = ROW_QUICK_SETTINGS_HDR,
        onClick = {
            if (hdrUiState.isSupported) {
                if (isHdrOn) {
                    controller.setDynamicRange(DynamicRange.SDR)
                    controller.setImageFormat(ImageOutputFormat.JPEG)
                } else {
                    controller.setDynamicRange(DEFAULT_HDR_DYNAMIC_RANGE)
                    controller.setImageFormat(DEFAULT_HDR_IMAGE_OUTPUT)
                }
            }
        }
    )
}

@Composable
private fun HyperOsAspectRatioCell(
    aspectRatioUiState: AspectRatioUiState,
    onSetAspectRatio: (AspectRatio) -> Unit,
    modifier: Modifier = Modifier
) {
    if (aspectRatioUiState !is AspectRatioUiState.Available) return
    val selectableRatios = aspectRatioUiState.availableAspectRatios.selectableValues()
    if (selectableRatios.size < 2) return
    HyperOsQuickSettingsCell(
        modifier = modifier,
        title = stringResource(R.string.quick_settings_title_aspect_ratio),
        value = stringResource(aspectRatioUiState.selectedAspectRatio.labelRes()),
        icon = painterResource(aspectRatioUiState.selectedAspectRatio.iconRes()),
        isActive = false,
        testTag = ROW_QUICK_SETTINGS_ASPECT_RATIO,
        onClick = {
            if (selectableRatios.isNotEmpty()) {
                onSetAspectRatio(selectableRatios.nextAfter(aspectRatioUiState.selectedAspectRatio))
            }
        }
    )
}

@Composable
private fun HyperOsCaptureModeCell(
    captureModeUiState: CaptureModeUiState,
    onSetCaptureMode: (CaptureMode) -> Unit,
    modifier: Modifier = Modifier
) {
    if (captureModeUiState !is CaptureModeUiState.Available) return
    val selectableModes = captureModeUiState.availableCaptureModes.selectableValues()
    HyperOsQuickSettingsCell(
        modifier = modifier,
        title = stringResource(R.string.quick_settings_title_capture_mode),
        value = stringResource(captureModeUiState.selectedCaptureMode.labelRes()),
        icon = painterResource(R.drawable.settings_photo_camera_icon),
        isActive = captureModeUiState.selectedCaptureMode != CaptureMode.STANDARD,
        testTag = ROW_QUICK_SETTINGS_CAPTURE_MODE,
        onClick = {
            if (selectableModes.isNotEmpty()) {
                onSetCaptureMode(selectableModes.nextAfter(captureModeUiState.selectedCaptureMode))
            }
        }
    )
}

@Composable
private fun HyperOsVideoQualityCell(
    videoQuality: VideoQuality,
    supportedVideoQualities: List<VideoQuality>,
    onSetVideoQuality: (VideoQuality) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = (listOf(VideoQuality.UNSPECIFIED) + supportedVideoQualities).distinct()
    HyperOsQuickSettingsCell(
        modifier = modifier,
        title = stringResource(R.string.hyperos_video_settings_resolution),
        value = videoQuality.label(),
        icon = painterResource(videoQuality.iconRes()),
        isActive = videoQuality != VideoQuality.UNSPECIFIED,
        testTag = ROW_QUICK_SETTINGS_VIDEO_QUALITY,
        onClick = { onSetVideoQuality(options.nextAfter(videoQuality)) }
    )
}

@Composable
private fun HyperOsFrameRateCell(
    targetFrameRate: Int,
    supportedFrameRates: List<Int>,
    onSetTargetFrameRate: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isForce60FpsEnabled: Boolean = false
) {
    val options = (listOf(TARGET_FPS_AUTO) + supportedFrameRates).distinct()
    HyperOsQuickSettingsCell(
        modifier = modifier,
        title = stringResource(R.string.hyperos_video_settings_frame_rate),
        value = targetFrameRate.frameRateLabel(isForce60FpsEnabled),
        icon = painterResource(R.drawable.ic_videocam_outline),
        isActive = targetFrameRate != TARGET_FPS_AUTO,
        testTag = ROW_QUICK_SETTINGS_FRAME_RATE,
        onClick = { onSetTargetFrameRate(options.nextAfter(targetFrameRate)) }
    )
}

@Composable
private fun HyperOsQuickSettingsCell(
    title: String,
    value: String,
    icon: Painter,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (isActive) HyperOsCellActiveColor else HyperOsCellColor)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics { stateDescription = value }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            painter = icon,
            contentDescription = null,
            tint = Color.White
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun <T> List<SingleSelectableUiState<T>>.selectableValues(): List<T> =
    filterIsInstance<SingleSelectableUiState.SelectableUi<T>>().map { it.value }

private fun <T> List<T>.nextAfter(current: T): T {
    if (isEmpty()) error("Cannot select the next value from an empty list")
    val currentIndex = indexOf(current)
    return this[(currentIndex + 1) % size]
}

@StringRes
private fun AspectRatio.labelRes(): Int = when (this) {
    AspectRatio.THREE_FOUR -> R.string.quick_settings_aspect_ratio_subtitle_three_four
    AspectRatio.NINE_SIXTEEN -> R.string.quick_settings_aspect_ratio_subtitle_nine_sixteen
    AspectRatio.ONE_ONE -> R.string.quick_settings_aspect_ratio_subtitle_one_one
}

@DrawableRes
private fun AspectRatio.iconRes(): Int = when (this) {
    AspectRatio.THREE_FOUR -> R.drawable.ic_crop_portrait
    AspectRatio.NINE_SIXTEEN -> R.drawable.ic_crop_9_16
    AspectRatio.ONE_ONE -> R.drawable.ic_crop_square
}

@StringRes
private fun FlashMode.subtitleRes(): Int = when (this) {
    FlashMode.OFF -> R.string.quick_settings_flash_mode_subtitle_off
    FlashMode.AUTO -> R.string.quick_settings_flash_mode_subtitle_auto
    FlashMode.ON -> R.string.quick_settings_flash_mode_subtitle_on
    FlashMode.LOW_LIGHT_BOOST -> R.string.quick_settings_flash_mode_subtitle_low_light_boost
}

private fun FlashMode.cameraFlashMode(): CameraFlashMode = when (this) {
    FlashMode.OFF -> CameraFlashMode.OFF
    FlashMode.AUTO -> CameraFlashMode.AUTO
    FlashMode.ON -> CameraFlashMode.ON
    FlashMode.LOW_LIGHT_BOOST -> CameraFlashMode.LOW_LIGHT_BOOST_INACTIVE
}

@StringRes
private fun CaptureMode.labelRes(): Int = when (this) {
    CaptureMode.STANDARD -> R.string.quick_settings_text_capture_mode_standard
    CaptureMode.IMAGE_ONLY -> R.string.quick_settings_text_capture_mode_image_only
    CaptureMode.VIDEO_ONLY -> R.string.quick_settings_text_capture_mode_video_only
}

@Composable
private fun VideoQuality.label(): String = stringResource(labelRes())

@StringRes
private fun VideoQuality.labelRes(): Int = when (this) {
    VideoQuality.UNSPECIFIED -> R.string.hyperos_video_quality_auto
    VideoQuality.SD -> R.string.hyperos_video_quality_sd
    VideoQuality.HD -> R.string.hyperos_video_quality_hd
    VideoQuality.FHD -> R.string.hyperos_video_quality_fhd
    VideoQuality.UHD -> R.string.hyperos_video_quality_uhd
}

@DrawableRes
private fun VideoQuality.iconRes(): Int = when (this) {
    VideoQuality.UNSPECIFIED -> R.drawable.ic_videocam_outline
    VideoQuality.SD -> R.drawable.video_resolution_sd_icon
    VideoQuality.HD -> R.drawable.video_resolution_hd_icon
    VideoQuality.FHD -> R.drawable.video_resolution_fhd_icon
    VideoQuality.UHD -> R.drawable.video_resolution_uhd_icon
}

@Composable
private fun Int.frameRateLabel(isForce60FpsEnabled: Boolean = false): String = when {
    this == TARGET_FPS_AUTO -> stringResource(R.string.hyperos_frame_rate_auto)
    this == TARGET_FPS_60 && isForce60FpsEnabled ->
        stringResource(R.string.hyperos_frame_rate_value_experimental, this)

    else -> stringResource(R.string.hyperos_frame_rate_value, this)
}
