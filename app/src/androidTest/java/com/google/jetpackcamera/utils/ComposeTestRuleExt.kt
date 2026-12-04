/*
 * Copyright (C) 2024 The Android Open Source Project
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
package com.google.jetpackcamera.utils

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.TruthJUnit.assume
import com.google.errorprone.annotations.CanIgnoreReturnValue
import com.google.jetpackcamera.core.camera.concurrent.CONCURRENT_SUB_MODE_ID
import com.google.jetpackcamera.model.AspectRatio
import com.google.jetpackcamera.model.CaptureMode
import com.google.jetpackcamera.model.CaptureSubModeId
import com.google.jetpackcamera.model.FlashMode
import com.google.jetpackcamera.model.LensFacing
import com.google.jetpackcamera.settings.R as SettingsR
import com.google.jetpackcamera.settings.ui.BACK_BUTTON
import com.google.jetpackcamera.settings.ui.BTN_DIALOG_STREAM_CONFIG_OPTION_MULTI_STREAM_CAPTURE_TAG
import com.google.jetpackcamera.settings.ui.BTN_DIALOG_STREAM_CONFIG_OPTION_SINGLE_STREAM_TAG
import com.google.jetpackcamera.settings.ui.BTN_OPEN_DIALOG_SETTING_STREAM_CONFIG_TAG
import com.google.jetpackcamera.settings.ui.BTN_SWITCH_SETTING_LENS_FACING_TAG
import com.google.jetpackcamera.settings.ui.CLOSE_BUTTON
import com.google.jetpackcamera.settings.ui.SETTINGS_TITLE
import com.google.jetpackcamera.ui.components.capture.CAPTURE_BUTTON
import com.google.jetpackcamera.ui.components.capture.CAPTURE_MODE_TOGGLE_BUTTON
import com.google.jetpackcamera.ui.components.capture.ELAPSED_TIME_TAG
import com.google.jetpackcamera.ui.components.capture.FLIP_CAMERA_BUTTON
import com.google.jetpackcamera.ui.components.capture.HYPEROS_MODE_OPTION_TAG_PREFIX
import com.google.jetpackcamera.ui.components.capture.HYPEROS_MODE_SELECTOR
import com.google.jetpackcamera.ui.components.capture.QUICK_SETTINGS_BOTTOM_SHEET
import com.google.jetpackcamera.ui.components.capture.QUICK_SETTINGS_DRAG_HANDLE
import com.google.jetpackcamera.ui.components.capture.QUICK_SETTINGS_DROP_DOWN
import com.google.jetpackcamera.ui.components.capture.QUICK_SETTINGS_SCRIM
import com.google.jetpackcamera.ui.components.capture.R as CaptureR
import com.google.jetpackcamera.ui.components.capture.ROW_QUICK_SETTINGS_ASPECT_RATIO
import com.google.jetpackcamera.ui.components.capture.ROW_QUICK_SETTINGS_CAPTURE_MODE
import com.google.jetpackcamera.ui.components.capture.ROW_QUICK_SETTINGS_FLASH
import com.google.jetpackcamera.ui.components.capture.ROW_QUICK_SETTINGS_FRAME_RATE
import com.google.jetpackcamera.ui.components.capture.ROW_QUICK_SETTINGS_HDR
import com.google.jetpackcamera.ui.components.capture.ROW_QUICK_SETTINGS_VIDEO_QUALITY
import com.google.jetpackcamera.ui.components.capture.SETTINGS_BUTTON
import com.google.jetpackcamera.ui.components.capture.SNACKBAR_NODE_TAG
import com.google.jetpackcamera.ui.components.capture.carouselOptionTag
import com.google.jetpackcamera.ui.components.capture.hyperosModeOptionTag
import com.google.jetpackcamera.ui.uistateadapter.capture.R
import org.junit.AssumptionViolatedException

/**
 * Allows use of testRule.onNodeWithText that uses an integer string resource
 * rather than a [String] directly.
 */
fun SemanticsNodeInteractionsProvider.onNodeWithText(
    @StringRes strRes: Int
): SemanticsNodeInteraction = onNodeWithText(
    text = getResString(strRes)
)

/**
 * Allows use of testRule.onNodeWithContentDescription that uses an integer string resource
 * rather than a [String] directly.
 */
fun SemanticsNodeInteractionsProvider.onNodeWithContentDescription(
    @StringRes strRes: Int
): SemanticsNodeInteraction = onNodeWithContentDescription(
    label = getResString(strRes)
)

/**
 * Fetch a string resources from a [SemanticsNodeInteractionsProvider] context.
 */
fun getResString(@StringRes strRes: Int): String =
    ApplicationProvider.getApplicationContext<Context>().getString(strRes)

/**
 * Assumes that the provided [matcher] is satisfied for this node.
 *
 * This is equivalent to [SemanticsNodeInteraction.assert()], but will skip the test rather than
 * fail the test.
 *
 * @param matcher Matcher to verify.
 * @param messagePrefixOnError Prefix to be put in front of an error that gets thrown in case this
 * assert fails. This can be helpful in situations where this assert fails as part of a bigger
 * operation that used this assert as a precondition check.
 *
 * @throws AssumptionViolatedException if the matcher does not match or the node can no
 * longer be found
 */
@CanIgnoreReturnValue
fun SemanticsNodeInteraction.assume(
    matcher: SemanticsMatcher,
    messagePrefixOnError: (() -> String)? = null
): SemanticsNodeInteraction {
    var errorMessageOnFail = "Failed to assume the following: (${matcher.description})"
    if (messagePrefixOnError != null) {
        errorMessageOnFail = messagePrefixOnError() + "\n" + errorMessageOnFail
    }
    val node = fetchSemanticsNode(errorMessageOnFail)
    if (!matcher.matches(node)) {
        throw AssumptionViolatedException(
            buildGeneralErrorMessage(errorMessageOnFail, this)
        )
    }
    return this
}

// ////////////////////////////
//
// idles
//
// ////////////////////////////

fun ComposeTestRule.wait(timeoutMillis: Long) {
    try {
        waitUntil(timeoutMillis) { false }
    } catch (e: ComposeTimeoutException) {
        /* do nothing, we just want to time out*/
    }
}

fun ComposeTestRule.waitForCaptureButton(timeoutMillis: Long = APP_START_TIMEOUT_MILLIS) {
    // Wait for the capture button to be displayed and enabled
    waitUntil(timeoutMillis = timeoutMillis) {
        onNode(hasTestTag(CAPTURE_BUTTON) and isEnabled()).isDisplayed()
    }
}

fun ComposeTestRule.waitForNodeWithTag(
    tag: String,
    timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    stateDescription: String? = null
) {
    waitUntil(timeoutMillis = timeoutMillis) {
        var matcher = hasTestTag(tag)
        if (stateDescription != null) {
            matcher = matcher and hasStateDescription(stateDescription)
        }
        onNode(matcher).isDisplayed()
    }
}

fun <T> ComposeTestRule.waitForNodeWithTagAndSemantics(
    tag: String,
    timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    semanticsProperty: Pair<SemanticsPropertyKey<T>, T>
) {
    waitUntil(timeoutMillis = timeoutMillis) {
        val matcher = hasTestTag(tag) and SemanticsMatcher.expectValue(
            semanticsProperty.first,
            semanticsProperty.second
        )
        onNode(matcher).isDisplayed()
    }
}

fun ComposeTestRule.waitForNodeWithTagToDisappear(
    tag: String,
    timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS
) {
    waitUntil(timeoutMillis = timeoutMillis) {
        val nodes = onAllNodesWithTag(tag).fetchSemanticsNodes()
        nodes.isEmpty() || onNodeWithTag(tag).isNotDisplayed()
    }
}

fun ComposeTestRule.waitForNodeWithText(
    @StringRes textResId: Int,
    timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS
) {
    waitUntil(timeoutMillis = timeoutMillis) {
        onNodeWithText(textResId).isDisplayed()
    }
}

fun ComposeTestRule.waitForSnackbarWithText(
    @StringRes textResId: Int,
    timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS
) {
    val expectedText = getResString(textResId)
    waitUntil(timeoutMillis = timeoutMillis) {
        onAllNodes(hasAnyAncestor(hasTestTag(SNACKBAR_NODE_TAG)) and hasText(expectedText))
            .fetchSemanticsNodes().isNotEmpty()
    }
}

fun ComposeTestRule.ensureTagNotAppears(
    componentTag: String,
    timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS
) {
    try {
        waitUntil(timeoutMillis = timeoutMillis) {
            onNodeWithTag(componentTag).isDisplayed()
        }
        throw AssertionError(
            "$componentTag should not be present"
        )
    } catch (e: ComposeTimeoutException) {
        /* Do nothing. we want to time out here. */
    }
}

// ////////////////////////////
//
// capture control
//
// ////////////////////////////

fun parseMinSecToMillis(timeString: String): Long? {
    val parts = timeString.split(':')
    if (parts.size != 2) {
        return null // Not in "mm:ss" format
    }

    return try {
        val minutes = parts[0].toLong()
        val seconds = parts[1].toLong()
        (minutes * 60 + seconds) * 1000
    } catch (e: NumberFormatException) {
        null // One of the parts was not a valid number
    }
}

private fun ComposeTestRule.waitUntilVideoRecordingDurationAtLeast(
    durationMillis: Long,
    checkWhileWaiting: () -> Unit = {}
) {
    waitUntil(timeoutMillis = ELAPSED_TIME_TEXT_TIMEOUT_MILLIS) {
        checkWhileWaiting()
        val text = onAllNodesWithTag(ELAPSED_TIME_TAG).fetchSemanticsNodes()
            .firstOrNull()?.config?.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text
        val duration = text?.let { parseMinSecToMillis(it) }
        duration != null && duration >= durationMillis
    }
}

fun ComposeTestRule.pressAndDragToLockVideoRecording(
    durationMillis: Long = VIDEO_DURATION_MILLIS,
    checkWhileWaiting: () -> Unit = {
        // If the video capture fails, there is no point to continue waiting. Assert.
        onNodeWithText(
            R.string.toast_video_capture_failure
        ).assertIsNotDisplayed()
    }
) {
    onNodeWithTag(CAPTURE_BUTTON).assertExists().performTouchInput {
        down(center)
        advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
        moveBy(delta = Offset(1f, 0f))
    }

    // Wait for recording to start (timer displayed)
    waitUntil(timeoutMillis = ELAPSED_TIME_TEXT_TIMEOUT_MILLIS) {
        checkWhileWaiting()
        onNodeWithTag(ELAPSED_TIME_TAG).isDisplayed()
    }

    onNodeWithTag(CAPTURE_BUTTON).performTouchInput {
        val steps = 10
        val deltaX = -400f / steps
        for (i in 1..steps) {
            moveBy(delta = Offset(deltaX, 0f))
        }
    }

    onNodeWithTag(CAPTURE_BUTTON).performTouchInput { up() }

    // Wait for the recording to reach desired duration
    waitUntilVideoRecordingDurationAtLeast(durationMillis, checkWhileWaiting)
}

fun ComposeTestRule.longClickForVideoRecordingCheckingElapsedTime(
    durationMillis: Long = VIDEO_DURATION_MILLIS,
    checkWhileWaiting: () -> Unit = {
        // If the video capture fails, there is no point to continue waiting. Assert.
        onNodeWithText(
            R.string.toast_video_capture_failure
        ).assertIsNotDisplayed()
    }
) {
    onNodeWithTag(CAPTURE_BUTTON).assertExists().performTouchInput {
        down(center)

        advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
        moveBy(delta = Offset(1f, 0f))
    }

    // Wait for recording to start (timer displayed)
    waitUntil(timeoutMillis = ELAPSED_TIME_TEXT_TIMEOUT_MILLIS) {
        checkWhileWaiting()
        onAllNodesWithTag(ELAPSED_TIME_TAG).fetchSemanticsNodes().isNotEmpty()
    }

    // Wait for the desired duration outside performTouchInput
    waitUntilVideoRecordingDurationAtLeast(durationMillis, checkWhileWaiting)

    // Complete the gesture (release touch)
    onNodeWithTag(CAPTURE_BUTTON).performTouchInput { up() }
}

fun ComposeTestRule.longClickForVideoRecording(durationMillis: Long = VIDEO_DURATION_MILLIS) {
    onNodeWithTag(CAPTURE_BUTTON).assertExists().performTouchInput {
        down(center)
        advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
        moveBy(delta = Offset(1f, 0f))
        advanceEventTime(durationMillis)
        up()
    }
}

fun ComposeTestRule.tapStartLockedVideoRecording(durationMillis: Long = VIDEO_DURATION_MILLIS) {
    assertThat(getCurrentCaptureMode()).isEqualTo(CaptureMode.VIDEO_ONLY)
    onNodeWithTag(CAPTURE_BUTTON)
        .assertExists()
        .performClick()
    waitUntilVideoRecordingDurationAtLeast(durationMillis)
}

// //////////////////////
//
// check preview state
//
// ///////////////////////

/**
 * Checks whether the HyperOS capture-mode selector is available. The selector is hidden while
 * recording or when the active configuration only offers a single capture mode.
 */
fun ComposeTestRule.isCaptureModeToggleEnabled(): Boolean =
    onAllNodesWithTag(HYPEROS_MODE_SELECTOR).fetchSemanticsNodes().isNotEmpty()

/**
 * Returns the current capture mode, regardless of whether it is represented by the HyperOS mode
 * selector or by the legacy capture-mode toggle.
 */
fun ComposeTestRule.getCaptureModeToggleState(): CaptureMode = getCurrentCaptureMode()

fun ComposeTestRule.waitForCaptureModeToggleState(
    targetState: CaptureMode,
    timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS
) {
    waitUntil(timeoutMillis = timeoutMillis) {
        getCaptureModeToggleState() == targetState
    }
}

// //////////////////////
//
// check current quick settings state
//
// ///////////////////////
inline fun <reified T> ComposeTestRule.checkComponentContentDescriptionState(
    nodeTag: String,
    crossinline block: (String) -> T?
): T {
    waitForNodeWithTag(nodeTag)
    onNodeWithTag(nodeTag).assume(isEnabled()) { "$nodeTag is not enabled" }
        .fetchSemanticsNode().let { node ->
            for (description in node.config[SemanticsProperties.ContentDescription]) {
                val result = block(description)
                if (result != null) return result
            }
            throw AssertionError("Unable to determine state from quick settings")
        }
}

inline fun <reified T> ComposeTestRule.checkComponentStateDescriptionState(
    nodeTag: String,
    crossinline block: (String) -> T?
): T {
    waitForNodeWithTag(nodeTag)
    onNodeWithTag(nodeTag)
        .fetchSemanticsNode().let { node ->
            val result = block(node.config[SemanticsProperties.StateDescription])
            if (result != null) return result

            throw AssertionError("Unable to determine state from component")
        }
}

fun ComposeTestRule.isHdrEnabled(): Boolean {
    val value = getQuickSettingValueOrNull(ROW_QUICK_SETTINGS_HDR) ?: return false
    return value == getResString(CaptureR.string.quick_settings_dynamic_range_hdr)
}

fun ComposeTestRule.getCurrentLensFacing(): LensFacing {
    val flipNodes = onAllNodesWithTag(FLIP_CAMERA_BUTTON).fetchSemanticsNodes()
    if (flipNodes.isNotEmpty()) {
        for (description in flipNodes.first().config[SemanticsProperties.ContentDescription]) {
            when (description) {
                getResString(CaptureR.string.quick_settings_front_camera_description) ->
                    return LensFacing.FRONT

                getResString(CaptureR.string.quick_settings_back_camera_description) ->
                    return LensFacing.BACK
            }
        }
        throw AssertionError("Unable to determine lens facing from flip camera button")
    }
    return visitSettingsScreen {
        checkComponentStateDescriptionState(BTN_SWITCH_SETTING_LENS_FACING_TAG) { description ->
            when (description) {
                getResString(SettingsR.string.default_facing_camera_description_front) ->
                    LensFacing.FRONT

                getResString(SettingsR.string.default_facing_camera_description_back) ->
                    LensFacing.BACK

                else -> null
            }
        }
    }
}

fun ComposeTestRule.getCurrentFlashMode(): FlashMode = visitQuickSettings {
    val label = getQuickSettingValueOrNull(ROW_QUICK_SETTINGS_FLASH)
        ?: throw AssertionError("Flash is unavailable in quick settings")
    flashModeForLabel(label)
        ?: throw AssertionError("Unable to determine flash mode from \"$label\"")
}

fun ComposeTestRule.getCurrentCaptureMode(): CaptureMode {
    getSelectedHyperOsModeOption()?.let { return it.captureMode }
    return visitQuickSettings { getCurrentCaptureModeFromQuickSettings() }
}

// ////////////////////////////
//
// Settings Interactions
//
// ////////////////////////////

/**
 * Interface to ensure settings screen utility functions are only called from SettingsScreenScope
 */
interface SettingsScreenScope : ComposeTestRule

/**
 * Navigates to quick settings if not already there and perform action from provided block.
 * This will return from quick settings if not already there, or remain on quick settings if there.
 */
inline fun <T> ComposeTestRule.visitSettingsScreen(
    crossinline block: SettingsScreenScope.() -> T
): T {
    var needReturnFromSettings = false
    if (onNodeWithTag(SETTINGS_TITLE).isNotDisplayed()) {
        needReturnFromSettings = true
        visitQuickSettings {
            searchForQuickSetting(SETTINGS_BUTTON)
            onNodeWithTag(SETTINGS_BUTTON).performClick()
        }
    }

    onNodeWithTag(SETTINGS_TITLE).assertExists(
        "Settings can only be entered from Quick Settings or Settings screen"
    )

    try {
        with(object : SettingsScreenScope, ComposeTestRule by this {}) {
            return block()
        }
    } finally {
        if (needReturnFromSettings) {
            onNodeWithTag(BACK_BUTTON)
                .assertExists()
                .performClick()

            waitUntil(timeoutMillis = DEFAULT_TIMEOUT_MILLIS) {
                onNodeWithTag(SETTINGS_TITLE).isNotDisplayed()
            }
        }
    }
}

/**
 * Selects the supplied lens facing from the settings screen
 */
fun SettingsScreenScope.selectLensFacing(lensFacing: LensFacing) {
    onNodeWithTag(BTN_SWITCH_SETTING_LENS_FACING_TAG)
        .assertExists()
        .apply {
            if (!isDisplayed()) {
                performScrollTo()

                waitUntil(timeoutMillis = DEFAULT_TIMEOUT_MILLIS) {
                    isDisplayed()
                }
            }

            val expectedContentDescription = when (lensFacing) {
                LensFacing.FRONT -> getResString(
                    SettingsR.string.default_facing_camera_description_front
                )

                LensFacing.BACK -> getResString(
                    SettingsR.string.default_facing_camera_description_back
                )
            }
            if (!hasStateDescription(expectedContentDescription).matches(fetchSemanticsNode())) {
                assume(isEnabled()) { "$lensFacing is not selectable" }
                performClick()
            }

            waitUntil(timeoutMillis = DEFAULT_TIMEOUT_MILLIS) {
                hasStateDescription(expectedContentDescription).matches(fetchSemanticsNode())
            }
        }
}

/**
 * Navigates to a dialog from the Settings Screen
 */
inline fun <T> SettingsScreenScope.visitSettingDialog(
    settingTestTag: String,
    dialogTestTag: String,
    disabledMessage: String? = null,
    crossinline block: ComposeTestRule.() -> T
): T {
    onNodeWithTag(settingTestTag)
        .assertExists()
        .apply {
            if (!isDisplayed()) {
                performScrollTo()

                waitUntil(timeoutMillis = DEFAULT_TIMEOUT_MILLIS) {
                    isDisplayed()
                }
            }

            assume(isEnabled()) { disabledMessage ?: "Setting $settingTestTag is not enabled" }
            performClick()
        }

    onNodeWithTag(dialogTestTag).assertExists(
        "Opening setting with tag $settingTestTag did not cause dialog with tag $dialogTestTag to open"
    )

    try {
        return block()
    } finally {
        onNodeWithTag(CLOSE_BUTTON)
            .assertExists()
            .performClick()

        waitUntil(timeoutMillis = DEFAULT_TIMEOUT_MILLIS) {
            onNodeWithTag(dialogTestTag).isNotDisplayed()
        }
    }
}

// ////////////////////////////
//
// Quick Settings Interaction
//
// ////////////////////////////

/**
 * Checks whether the quick settings bottom sheet is currently displayed without throwing.
 */
fun ComposeTestRule.isQuickSettingsSheetOpen(): Boolean {
    val nodes = onAllNodesWithTag(QUICK_SETTINGS_BOTTOM_SHEET).fetchSemanticsNodes()
    if (nodes.isEmpty()) return false
    return try {
        onNodeWithTag(QUICK_SETTINGS_BOTTOM_SHEET).isDisplayed()
    } catch (_: AssertionError) {
        false
    }
}

/**
 * Closes the quick settings bottom sheet if it is open.
 */
fun ComposeTestRule.closeQuickSettings(timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS) {
    if (!isQuickSettingsSheetOpen()) return

    try {
        onNodeWithTag(QUICK_SETTINGS_DRAG_HANDLE).performClick()
    } catch (_: AssertionError) {
        onNodeWithTag(QUICK_SETTINGS_SCRIM).performClick()
    }

    waitForNodeWithTagToDisappear(QUICK_SETTINGS_BOTTOM_SHEET, timeoutMillis)
}

/**
 * Navigates to quick settings if not already there and perform action from provided block.
 * This will return from quick settings if not already there, or remain on quick settings if there.
 */
@CanIgnoreReturnValue
inline fun <T> ComposeTestRule.visitQuickSettings(
    settingTagToFind: String? = null,
    crossinline block: ComposeTestRule.() -> T
): T {
    var needReturnFromQuickSettings = false
    if (!isQuickSettingsSheetOpen()) {
        onNodeWithTag(QUICK_SETTINGS_DROP_DOWN).performClick()
        needReturnFromQuickSettings = true
    }

    waitUntil(timeoutMillis = DEFAULT_TIMEOUT_MILLIS) {
        isQuickSettingsSheetOpen()
    }
    // if we opened quick settings and want to immediately search for a setting
    settingTagToFind?.let { searchForQuickSetting(it) }
    try {
        return block()
    } finally {
        if (needReturnFromQuickSettings) {
            closeQuickSettings()
        }
    }
}

/**
 * Scrolls through the quick settings menu for a component that contains the desired tag.
 *
 * @throws AssertionError when [settingTestTag] is not found
 */
fun ComposeTestRule.searchForQuickSetting(settingTestTag: String) {
    // No scroll container in the new flat layout, just assert existence
    this.onNodeWithTag(settingTestTag).assertExists()
}

/**
 * Switches to [CaptureMode.VIDEO_ONLY] (if needed) and selects the concurrent camera sub-mode
 * from the mode selector.
 *
 * Assumes the sub-mode is supported by the device, skipping the test if not. After the selection
 * is applied, waits for the capture button to be enabled, since the camera session restarts
 * asynchronously.
 *
 * @param enabled `true` to select the concurrent camera sub-mode, `false` to select the default
 * sub-mode.
 */
internal fun ComposeTestRule.selectConcurrentCameraSubMode(enabled: Boolean) = selectCaptureSubMode(
    subModeId = CONCURRENT_SUB_MODE_ID,
    parentCaptureMode = CaptureMode.VIDEO_ONLY,
    subModeName = "Concurrent camera",
    enabled = enabled
)

/**
 * Switches to [parentCaptureMode] (if needed) and selects the sub-mode with [subModeId] from the
 * mode selector.
 *
 * Assumes the sub-mode is supported by the device, skipping the test if not. After the selection
 * is applied, waits for the capture button to be enabled, since the camera session restarts
 * asynchronously.
 *
 * @param subModeName The sub-mode name used in skip messages.
 * @param enabled `true` to select the sub-mode, `false` to select the default sub-mode.
 */
internal fun ComposeTestRule.selectCaptureSubMode(
    subModeId: CaptureSubModeId,
    parentCaptureMode: CaptureMode,
    subModeName: String,
    enabled: Boolean
) {
    closeQuickSettings()
    if (getCurrentCaptureMode() != parentCaptureMode) {
        setCaptureMode(parentCaptureMode)
    }

    val hyperOsSubModeTag = hyperosModeOptionTag(
        captureMode = parentCaptureMode.name,
        subModeId = subModeId.value
    )
    val hyperOsDefaultTag = hyperosModeOptionTag(
        captureMode = parentCaptureMode.name,
        subModeId = CaptureSubModeId.DEFAULT.value
    )
    waitUntil(DEFAULT_TIMEOUT_MILLIS) {
        onAllNodesWithTag(hyperOsDefaultTag).fetchSemanticsNodes().isNotEmpty() ||
            onAllNodesWithTag(CAPTURE_MODE_TOGGLE_BUTTON).fetchSemanticsNodes().isNotEmpty()
    }
    val usesHyperOsSelector =
        onAllNodesWithTag(hyperOsDefaultTag).fetchSemanticsNodes().isNotEmpty()

    val subModeOptionTag = if (usesHyperOsSelector) {
        hyperOsSubModeTag
    } else {
        subModeId.carouselOptionTag
    }
    val defaultOptionTag = if (usesHyperOsSelector) {
        hyperOsDefaultTag
    } else {
        CaptureSubModeId.DEFAULT.carouselOptionTag
    }
    val isSupported = onAllNodesWithTag(subModeOptionTag).fetchSemanticsNodes().isNotEmpty()

    if (!isSupported) {
        if (enabled) {
            throw AssumptionViolatedException(
                "$subModeName sub-mode is not supported by the device"
            )
        } else {
            return
        }
    }

    val targetTag = if (enabled) {
        subModeOptionTag
    } else {
        defaultOptionTag
    }

    onNodeWithTag(targetTag)
        .assertExists()
        .assume(isEnabled()) { "$subModeName sub-mode option is not enabled" }
        .performClick()

    waitUntil(DEFAULT_TIMEOUT_MILLIS) {
        onNodeWithTag(targetTag).fetchSemanticsNode().config.getOrNull(
            SemanticsProperties.Selected
        ) == true
    }
    waitForCaptureButton()
}

/**
 * Selects the single-stream camera effect in the Settings screen, skipping the test if the
 * effect is not offered.
 */
internal fun ComposeTestRule.selectSingleStreamEffect(): Unit = visitSettingsScreen {
    visitSettingDialog(
        settingTestTag = BTN_OPEN_DIALOG_SETTING_STREAM_CONFIG_TAG,
        dialogTestTag = BTN_DIALOG_STREAM_CONFIG_OPTION_MULTI_STREAM_CAPTURE_TAG,
        disabledMessage = "Stream configuration setting is disabled"
    ) {
        val singleStreamOptions =
            onAllNodesWithTag(BTN_DIALOG_STREAM_CONFIG_OPTION_SINGLE_STREAM_TAG)
                .fetchSemanticsNodes()
        if (singleStreamOptions.isEmpty()) {
            throw AssumptionViolatedException("Single-stream effect is not offered")
        }
        onNodeWithTag(BTN_DIALOG_STREAM_CONFIG_OPTION_SINGLE_STREAM_TAG).performClick()
    }
}

/**
 * Waits until the Settings screen shows [text], for example as the description of a setting.
 */
internal fun ComposeTestRule.waitForSettingsText(text: String): Unit = visitSettingsScreen {
    waitUntil(DEFAULT_TIMEOUT_MILLIS) {
        onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }
}

// ////////////////////////////
//
// Apply Quick Settings
//
// ////////////////////////////
fun ComposeTestRule.setHdrEnabled(enabled: Boolean) {
    visitQuickSettings {
        if (getQuickSettingValueOrNull(ROW_QUICK_SETTINGS_HDR) == null) {
            if (enabled) {
                throw AssumptionViolatedException(
                    "HDR is not available/supported in this mode or device."
                )
            }
            return@visitQuickSettings
        }

        if (isHdrEnabled() != enabled) {
            onNodeWithTag(ROW_QUICK_SETTINGS_HDR)
                .assertExists()
                .performClick()
        }

        val changed = try {
            waitUntil(DEFAULT_TIMEOUT_MILLIS) { isHdrEnabled() == enabled }
            true
        } catch (_: ComposeTimeoutException) {
            false
        }
        if (!changed) {
            throw AssumptionViolatedException(
                "HDR is not available/supported in this mode or device."
            )
        }
    }
}

fun ComposeTestRule.setCaptureMode(captureMode: CaptureMode) {
    if (captureMode != CaptureMode.STANDARD) {
        val optionTag = hyperosModeOptionTag(
            captureMode = captureMode.name,
            subModeId = CaptureSubModeId.DEFAULT.value
        )
        if (onAllNodesWithTag(optionTag).fetchSemanticsNodes().isNotEmpty()) {
            closeQuickSettings()
            onNodeWithTag(optionTag)
                .assertExists()
                .assume(isEnabled())
                .performClick()
            waitForCaptureModeToggleState(captureMode)
            return
        }
    }

    visitQuickSettings {
        val targetValue = getResString(captureModeLabelRes(captureMode))
        val changed = cycleQuickSettingToValue(ROW_QUICK_SETTINGS_CAPTURE_MODE, targetValue)
        if (!changed) {
            throw AssertionError("Unable to select $captureMode capture mode")
        }
    }
    waitForCaptureModeToggleState(captureMode)
}

fun ComposeTestRule.setFlashMode(flashMode: FlashMode) {
    visitQuickSettings {
        if (flashMode !in getAvailableFlashModes()) {
            throw AssumptionViolatedException("Flash mode $flashMode is unavailable")
        }
        val targetValue = getResString(flashModeLabelRes(flashMode))
        if (!cycleQuickSettingToValue(ROW_QUICK_SETTINGS_FLASH, targetValue)) {
            throw AssertionError("Unable to select flash mode $flashMode")
        }
        waitUntil(DEFAULT_TIMEOUT_MILLIS) { getCurrentFlashMode() == flashMode }
    }
}

/**
 * Returns the aspect ratio currently shown by the quick-settings aspect-ratio cell.
 * Must be called while quick settings are open.
 */
fun ComposeTestRule.getCurrentAspectRatio(): AspectRatio {
    val label = getQuickSettingValue(ROW_QUICK_SETTINGS_ASPECT_RATIO)
    return aspectRatioForLabel(label)
        ?: throw AssertionError("Unable to determine aspect ratio from \"$label\"")
}

/**
 * Returns the aspect ratios reachable by cycling the quick-settings aspect-ratio cell.
 * Must be called while quick settings are open.
 */
fun ComposeTestRule.getAvailableAspectRatios(): Set<AspectRatio> =
    collectQuickSettingValues(ROW_QUICK_SETTINGS_ASPECT_RATIO)
        .mapNotNull { aspectRatioForLabel(it) }
        .toSet()

/**
 * Selects an aspect ratio by cycling the quick-settings aspect-ratio cell.
 */
fun ComposeTestRule.setAspectRatio(aspectRatio: AspectRatio) {
    visitQuickSettings {
        if (aspectRatio !in getAvailableAspectRatios()) {
            throw AssumptionViolatedException("Aspect ratio $aspectRatio is unavailable")
        }
        val targetValue = getResString(aspectRatioLabelRes(aspectRatio))
        if (!cycleQuickSettingToValue(ROW_QUICK_SETTINGS_ASPECT_RATIO, targetValue)) {
            throw AssertionError("Unable to select aspect ratio $aspectRatio")
        }
        waitUntil(DEFAULT_TIMEOUT_MILLIS) { getCurrentAspectRatio() == aspectRatio }
    }
}

/**
 * Returns the flash modes reachable by cycling the quick-settings flash cell.
 * Must be called while quick settings are open.
 */
fun ComposeTestRule.getAvailableFlashModes(): Set<FlashMode> =
    collectQuickSettingValues(ROW_QUICK_SETTINGS_FLASH)
        .mapNotNull { flashModeForLabel(it) }
        .toSet()

private data class HyperOsModeSelection(
    val captureMode: CaptureMode,
    val subModeId: CaptureSubModeId
)

private fun hasTestTagPrefix(prefix: String): SemanticsMatcher =
    SemanticsMatcher("TestTag starts with \"$prefix\"") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }

private fun ComposeTestRule.getSelectedHyperOsModeOption(): HyperOsModeSelection? {
    val selectedNode = onAllNodes(hasTestTagPrefix(HYPEROS_MODE_OPTION_TAG_PREFIX))
        .fetchSemanticsNodes()
        .firstOrNull { it.config.getOrNull(SemanticsProperties.Selected) == true }
        ?: return null
    val tag = selectedNode.config.getOrNull(SemanticsProperties.TestTag) ?: return null
    val captureMode = CaptureMode.values().firstOrNull { mode ->
        tag.startsWith("$HYPEROS_MODE_OPTION_TAG_PREFIX${mode.name}_")
    } ?: return null
    val subModeId = tag.removePrefix("$HYPEROS_MODE_OPTION_TAG_PREFIX${captureMode.name}_")
    return HyperOsModeSelection(captureMode, CaptureSubModeId(subModeId))
}

private fun ComposeTestRule.getQuickSettingValueOrNull(tag: String): String? =
    onAllNodesWithTag(tag).fetchSemanticsNodes()
        .firstOrNull()
        ?.config
        ?.getOrNull(SemanticsProperties.StateDescription)

/**
 * Returns the state description exposed by a HyperOS quick-settings cell.
 * Must be called while quick settings are open.
 */
fun ComposeTestRule.getQuickSettingValue(tag: String): String {
    waitForNodeWithTag(tag)
    return getQuickSettingValueOrNull(tag)
        ?: throw AssertionError("$tag does not expose a state description")
}

private fun ComposeTestRule.collectQuickSettingValues(
    tag: String,
    maxValues: Int = 8
): List<String> {
    val values = mutableListOf<String>()
    repeat(maxValues) {
        val current = getQuickSettingValueOrNull(tag) ?: return values
        if (current in values) return values
        values += current
        onNodeWithTag(tag).performClick()
        val changed = try {
            waitUntil(DEFAULT_TIMEOUT_MILLIS) {
                getQuickSettingValueOrNull(tag) != current
            }
            true
        } catch (_: ComposeTimeoutException) {
            false
        }
        if (!changed) return values
    }
    return values
}

private fun ComposeTestRule.cycleQuickSettingToValue(
    tag: String,
    targetValue: String,
    maxAttempts: Int = 8
): Boolean {
    repeat(maxAttempts) {
        if (getQuickSettingValueOrNull(tag) == targetValue) return true
        val previous = getQuickSettingValueOrNull(tag) ?: return false
        onNodeWithTag(tag).assertExists().performClick()
        val changed = try {
            waitUntil(DEFAULT_TIMEOUT_MILLIS) {
                getQuickSettingValueOrNull(tag) != previous
            }
            true
        } catch (_: ComposeTimeoutException) {
            false
        }
        if (!changed) return false
    }
    return getQuickSettingValueOrNull(tag) == targetValue
}

private fun ComposeTestRule.getCurrentCaptureModeFromQuickSettings(): CaptureMode {
    val captureModeValue = getQuickSettingValueOrNull(ROW_QUICK_SETTINGS_CAPTURE_MODE)
    if (captureModeValue != null) {
        return when (captureModeValue) {
            getResString(CaptureR.string.quick_settings_text_capture_mode_standard) ->
                CaptureMode.STANDARD

            getResString(CaptureR.string.quick_settings_text_capture_mode_image_only) ->
                CaptureMode.IMAGE_ONLY

            getResString(CaptureR.string.quick_settings_text_capture_mode_video_only) ->
                CaptureMode.VIDEO_ONLY

            else -> throw AssertionError(
                "Unable to determine capture mode from \"$captureModeValue\""
            )
        }
    }

    if (getQuickSettingValueOrNull(ROW_QUICK_SETTINGS_VIDEO_QUALITY) != null ||
        getQuickSettingValueOrNull(ROW_QUICK_SETTINGS_FRAME_RATE) != null ||
        onAllNodes(
            hasText(getResString(CaptureR.string.quick_settings_title_video_settings))
        ).fetchSemanticsNodes().isNotEmpty()
    ) {
        return CaptureMode.VIDEO_ONLY
    }

    if (getQuickSettingValueOrNull(ROW_QUICK_SETTINGS_ASPECT_RATIO) != null) {
        return CaptureMode.IMAGE_ONLY
    }

    throw AssertionError("Unable to determine capture mode from quick settings")
}

@StringRes
private fun captureModeLabelRes(captureMode: CaptureMode): Int = when (captureMode) {
    CaptureMode.STANDARD -> CaptureR.string.quick_settings_text_capture_mode_standard
    CaptureMode.IMAGE_ONLY -> CaptureR.string.quick_settings_text_capture_mode_image_only
    CaptureMode.VIDEO_ONLY -> CaptureR.string.quick_settings_text_capture_mode_video_only
}

@StringRes
private fun flashModeLabelRes(flashMode: FlashMode): Int = when (flashMode) {
    FlashMode.OFF -> CaptureR.string.quick_settings_flash_mode_subtitle_off
    FlashMode.AUTO -> CaptureR.string.quick_settings_flash_mode_subtitle_auto
    FlashMode.ON -> CaptureR.string.quick_settings_flash_mode_subtitle_on
    FlashMode.LOW_LIGHT_BOOST -> CaptureR.string.quick_settings_flash_mode_subtitle_low_light_boost
}

private fun flashModeForLabel(label: String): FlashMode? {
    val labels = mapOf(
        getResString(CaptureR.string.quick_settings_flash_mode_subtitle_off) to FlashMode.OFF,
        getResString(CaptureR.string.quick_settings_flash_mode_subtitle_auto) to FlashMode.AUTO,
        getResString(CaptureR.string.quick_settings_flash_mode_subtitle_on) to FlashMode.ON,
        getResString(CaptureR.string.quick_settings_flash_mode_subtitle_low_light_boost) to
            FlashMode.LOW_LIGHT_BOOST
    )
    return labels[label]
}

@StringRes
private fun aspectRatioLabelRes(aspectRatio: AspectRatio): Int = when (aspectRatio) {
    AspectRatio.THREE_FOUR -> CaptureR.string.quick_settings_aspect_ratio_subtitle_three_four
    AspectRatio.NINE_SIXTEEN -> CaptureR.string.quick_settings_aspect_ratio_subtitle_nine_sixteen
    AspectRatio.ONE_ONE -> CaptureR.string.quick_settings_aspect_ratio_subtitle_one_one
}

private fun aspectRatioForLabel(label: String): AspectRatio? {
    val labels = mapOf(
        getResString(CaptureR.string.quick_settings_aspect_ratio_subtitle_three_four) to
            AspectRatio.THREE_FOUR,
        getResString(CaptureR.string.quick_settings_aspect_ratio_subtitle_nine_sixteen) to
            AspectRatio.NINE_SIXTEEN,
        getResString(CaptureR.string.quick_settings_aspect_ratio_subtitle_one_one) to
            AspectRatio.ONE_ONE
    )
    return labels[label]
}

internal fun buildGeneralErrorMessage(
    errorMessage: String,
    nodeInteraction: SemanticsNodeInteraction
): String {
    val sb = StringBuilder()

    sb.appendLine(errorMessage)

    sb.appendLine("Semantics of the node:")
    sb.appendLine(nodeInteraction.printToString())

    return sb.toString()
}

/**
 * Assumes that the flip camera button is available on the test device, skipping the test if it is not.
 *
 * @param message The message to include if the assumption fails.
 * @throws AssumptionViolatedException if the flip camera button is not available
 */
fun ComposeTestRule.assumeFlipCameraAvailable(
    message: String = "Device does not have multiple cameras to flip between."
) {
    val isFlipAvailable = onAllNodesWithTag(FLIP_CAMERA_BUTTON).fetchSemanticsNodes().isNotEmpty()
    assume().withMessage(message).that(isFlipAvailable).isTrue()
}
