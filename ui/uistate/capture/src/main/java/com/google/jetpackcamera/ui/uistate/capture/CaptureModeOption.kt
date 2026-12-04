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
package com.google.jetpackcamera.ui.uistate.capture

import androidx.annotation.StringRes
import com.google.jetpackcamera.model.CaptureMode
import com.google.jetpackcamera.model.CaptureSubModeId

/**
 * A selectable entry in the capture mode selector.
 *
 * Each entry pairs a parent [captureMode] with an optional [subModeId]. Entries with
 * [CaptureSubModeId.DEFAULT] select the plain photo or video mode, while non-default entries select
 * a capture sub-mode such as Night or Dual.
 *
 * @property captureMode The parent capture mode selected by this entry.
 * @property subModeId The capture sub-mode selected by this entry.
 * @property labelResId String resource ID for the visible selector label.
 */
data class CaptureModeOption(
    val captureMode: CaptureMode,
    val subModeId: CaptureSubModeId,
    @param:StringRes val labelResId: Int
)
