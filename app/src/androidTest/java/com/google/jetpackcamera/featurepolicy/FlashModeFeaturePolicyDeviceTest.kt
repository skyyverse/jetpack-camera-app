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
package com.google.jetpackcamera.featurepolicy

import android.content.pm.PackageManager
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.TruthJUnit.assume
import com.google.jetpackcamera.AppModule
import com.google.jetpackcamera.model.FlashMode
import com.google.jetpackcamera.model.LensFacing
import com.google.jetpackcamera.settings.model.CameraFeaturePolicy
import com.google.jetpackcamera.settings.model.OptionVisibility
import com.google.jetpackcamera.settings.model.SettingConfig
import com.google.jetpackcamera.ui.components.capture.FLIP_CAMERA_BUTTON
import com.google.jetpackcamera.ui.components.capture.ROW_QUICK_SETTINGS_FLASH
import com.google.jetpackcamera.utils.DEFAULT_TIMEOUT_MILLIS
import com.google.jetpackcamera.utils.TEST_REQUIRED_PERMISSIONS
import com.google.jetpackcamera.utils.assumeFlipCameraAvailable
import com.google.jetpackcamera.utils.getAvailableFlashModes
import com.google.jetpackcamera.utils.getCurrentFlashMode
import com.google.jetpackcamera.utils.getCurrentLensFacing
import com.google.jetpackcamera.utils.runMainActivityScenarioTest
import com.google.jetpackcamera.utils.visitQuickSettings
import com.google.jetpackcamera.utils.waitForCaptureButton
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
internal class FlashModeFeaturePolicyDeviceTest(
    private val lensFacing: LensFacing
) {
    @get:Rule
    val permissionsRule: GrantPermissionRule =
        GrantPermissionRule.grant(*(TEST_REQUIRED_PERMISSIONS).toTypedArray())

    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    @Before
    fun setUp() {
        val pm = InstrumentationRegistry.getInstrumentation().targetContext.packageManager
        if (lensFacing == LensFacing.FRONT) {
            assume()
                .withMessage("Device does not have a front camera")
                .that(pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT))
                .isTrue()
        } else {
            assume()
                .withMessage("Device does not have a back camera")
                .that(pm.hasSystemFeature(PackageManager.FEATURE_CAMERA))
                .isTrue()
        }
    }

    @After
    fun tearDown() {
        AppModule.testCameraFeaturePolicy = null
    }

    private fun ComposeTestRule.prepareLens() {
        waitForCaptureButton()
        val currentLens = getCurrentLensFacing()
        if (currentLens != lensFacing) {
            assumeFlipCameraAvailable("Device does not have a $lensFacing camera to flip to.")
            onNodeWithTag(FLIP_CAMERA_BUTTON).performClick()
            waitUntil(DEFAULT_TIMEOUT_MILLIS) { getCurrentLensFacing() == lensFacing }
        }
    }

    // /////////////////////////////////////////////////////////////////////////
    //
    // Section A: Default Values
    //
    // /////////////////////////////////////////////////////////////////////////

    @Test
    fun defaultFlashMode_on_startsInFlashOn() {
        AppModule.testCameraFeaturePolicy = CameraFeaturePolicy(
            flashMode = SettingConfig(defaultValue = FlashMode.ON)
        )

        runMainActivityScenarioTest {
            composeTestRule.prepareLens()
            composeTestRule.visitQuickSettings {
                val flashRowExists = onAllNodesWithTag(ROW_QUICK_SETTINGS_FLASH)
                    .fetchSemanticsNodes().isNotEmpty()
                if (!flashRowExists) {
                    onNodeWithTag(ROW_QUICK_SETTINGS_FLASH).assertDoesNotExist()
                } else {
                    assertThat(getCurrentFlashMode()).isEqualTo(FlashMode.ON)
                }
            }
        }
    }

    @Test
    fun defaultFlashMode_auto_startsInAutoOrFallsBackToOff() {
        AppModule.testCameraFeaturePolicy = CameraFeaturePolicy(
            flashMode = SettingConfig(defaultValue = FlashMode.AUTO)
        )

        runMainActivityScenarioTest {
            composeTestRule.prepareLens()
            composeTestRule.visitQuickSettings {
                val flashRowExists = onAllNodesWithTag(ROW_QUICK_SETTINGS_FLASH)
                    .fetchSemanticsNodes().isNotEmpty()
                if (!flashRowExists) {
                    onNodeWithTag(ROW_QUICK_SETTINGS_FLASH).assertDoesNotExist()
                } else {
                    // If AUTO is not supported on this lens, the active selection falls back to
                    // OFF.
                    assertThat(getCurrentFlashMode()).isAnyOf(FlashMode.AUTO, FlashMode.OFF)
                }
            }
        }
    }

    @Test
    fun defaultFlashMode_lowLightBoost_startsInLowLightBoostOrFallsBackToOff() {
        AppModule.testCameraFeaturePolicy = CameraFeaturePolicy(
            flashMode = SettingConfig(defaultValue = FlashMode.LOW_LIGHT_BOOST)
        )

        runMainActivityScenarioTest {
            composeTestRule.prepareLens()
            composeTestRule.visitQuickSettings {
                val flashRowExists = onAllNodesWithTag(ROW_QUICK_SETTINGS_FLASH)
                    .fetchSemanticsNodes().isNotEmpty()
                if (!flashRowExists) {
                    onNodeWithTag(ROW_QUICK_SETTINGS_FLASH).assertDoesNotExist()
                } else {
                    // If Low Light Boost is not supported on this lens, the active selection falls
                    // back to OFF.
                    assertThat(getCurrentFlashMode())
                        .isAnyOf(FlashMode.LOW_LIGHT_BOOST, FlashMode.OFF)
                }
            }
        }
    }

    // /////////////////////////////////////////////////////////////////////////
    //
    // Section B: Hidden
    //
    // /////////////////////////////////////////////////////////////////////////

    @Test
    fun hiddenFlashMode_removesFlashControlFromQuickSettings() {
        AppModule.testCameraFeaturePolicy = CameraFeaturePolicy(
            flashMode = SettingConfig(
                defaultValue = FlashMode.OFF,
                visibility = OptionVisibility.Hidden
            )
        )

        runMainActivityScenarioTest {
            composeTestRule.prepareLens()
            composeTestRule.visitQuickSettings {
                onNodeWithTag(ROW_QUICK_SETTINGS_FLASH).assertDoesNotExist()
            }
        }
    }

    // /////////////////////////////////////////////////////////////////////////
    //
    // Section C: OptionsEnabled / Filtering
    //
    // /////////////////////////////////////////////////////////////////////////

    @Test
    fun optionsEnabled_offAndOn_displaysOnlyOffAndOnInQuickSettings() {
        AppModule.testCameraFeaturePolicy = CameraFeaturePolicy(
            flashMode = SettingConfig(
                defaultValue = FlashMode.OFF,
                visibility = OptionVisibility.Only(
                    setOf(FlashMode.OFF, FlashMode.ON)
                )
            )
        )

        runMainActivityScenarioTest {
            composeTestRule.prepareLens()
            composeTestRule.visitQuickSettings {
                val flashRowExists = onAllNodesWithTag(ROW_QUICK_SETTINGS_FLASH)
                    .fetchSemanticsNodes().isNotEmpty()
                if (!flashRowExists) {
                    onNodeWithTag(ROW_QUICK_SETTINGS_FLASH).assertDoesNotExist()
                } else {
                    // AUTO and LOW_LIGHT_BOOST must never be reachable
                    val availableFlashModes = getAvailableFlashModes()
                    assertThat(availableFlashModes).containsAtLeast(
                        FlashMode.OFF,
                        FlashMode.ON
                    )
                    assertThat(availableFlashModes).containsNoneOf(
                        FlashMode.AUTO,
                        FlashMode.LOW_LIGHT_BOOST
                    )
                }
            }
        }
    }

    @Test
    fun optionsEnabled_offAndAuto_displaysOnlyAllowedOptionsInQuickSettings() {
        AppModule.testCameraFeaturePolicy = CameraFeaturePolicy(
            flashMode = SettingConfig(
                defaultValue = FlashMode.OFF,
                visibility = OptionVisibility.Only(
                    setOf(FlashMode.OFF, FlashMode.AUTO)
                )
            )
        )

        runMainActivityScenarioTest {
            composeTestRule.prepareLens()
            composeTestRule.visitQuickSettings {
                val flashRowExists = onAllNodesWithTag(ROW_QUICK_SETTINGS_FLASH)
                    .fetchSemanticsNodes().isNotEmpty()
                if (!flashRowExists) {
                    onNodeWithTag(ROW_QUICK_SETTINGS_FLASH).assertDoesNotExist()
                } else {
                    // ON and LOW_LIGHT_BOOST must never be reachable
                    val availableFlashModes = getAvailableFlashModes()
                    assertThat(availableFlashModes).containsAtLeast(
                        FlashMode.OFF,
                        FlashMode.AUTO
                    )
                    assertThat(availableFlashModes).containsNoneOf(
                        FlashMode.ON,
                        FlashMode.LOW_LIGHT_BOOST
                    )
                }
            }
        }
    }

    @Test
    fun optionsEnabled_offAndLowLightBoost_displaysOnlyAllowedOptionsInQuickSettings() {
        AppModule.testCameraFeaturePolicy = CameraFeaturePolicy(
            flashMode = SettingConfig(
                defaultValue = FlashMode.OFF,
                visibility = OptionVisibility.Only(
                    setOf(FlashMode.OFF, FlashMode.LOW_LIGHT_BOOST)
                )
            )
        )

        runMainActivityScenarioTest {
            composeTestRule.prepareLens()
            composeTestRule.visitQuickSettings {
                val flashRowExists = onAllNodesWithTag(ROW_QUICK_SETTINGS_FLASH)
                    .fetchSemanticsNodes().isNotEmpty()
                if (!flashRowExists) {
                    onNodeWithTag(ROW_QUICK_SETTINGS_FLASH).assertDoesNotExist()
                } else {
                    // ON and AUTO must never be reachable
                    val availableFlashModes = getAvailableFlashModes()
                    assertThat(availableFlashModes).containsAtLeast(
                        FlashMode.OFF,
                        FlashMode.LOW_LIGHT_BOOST
                    )
                    assertThat(availableFlashModes).containsNoneOf(
                        FlashMode.ON,
                        FlashMode.AUTO
                    )
                }
            }
        }
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "lensFacing_{0}")
        fun data(): Collection<Array<Any>> = listOf(
            arrayOf(LensFacing.BACK),
            arrayOf(LensFacing.FRONT)
        )
    }
}
