/*
 * Copyright (C) 2023 Xizhi Zhu
 * Copyright (C) 2026 Daniel Collingwood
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

package io.github.danzuep.usfmbible.settings

import io.github.danzuep.usfmbible.core.Settings
import android.app.Application
import android.content.Intent
import io.github.danzuep.usfmbible.tests.TestContainer

import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasCategories
import androidx.test.espresso.intent.matcher.IntentMatchers.hasExtra
import androidx.test.espresso.intent.matcher.IntentMatchers.hasType
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.Matchers.allOf
import org.junit.After
import org.junit.Before
import io.mockk.Ordering
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.flowOf
import io.github.danzuep.usfmbible.R
import io.github.danzuep.usfmbible.core.Highlight
import io.github.danzuep.usfmbible.Navigator
import io.github.danzuep.usfmbible.Screen
import io.github.danzuep.usfmbible.databinding.ActivitySettingsBinding
import io.github.danzuep.usfmbible.databinding.InnerSettingButtonBinding
import io.github.danzuep.usfmbible.settings.widgets.SettingButton
import io.github.danzuep.usfmbible.tests.BaseActivityTest
import io.github.danzuep.usfmbible.tests.getProperty
import io.github.danzuep.usfmbible.tests.performClickPressed
import org.junit.runner.RunWith
import io.github.danzuep.usfmbi
@RunWith(AndroidJUnit4::class)
class SettingsActivityTest : BaseActivityTest() {
    private val mockNavigator: Navigator = mockk()

    val viewModel: SettingsViewModel = mockk(relaxed = true)

    override fun createContainer(application: Application) = TestContainer(application, mockNavigator, viewModel)

    @Before
    fun initIntents() = Intents.init()

    @After
    fun releaseIntents() = Intents.release()

    @Test
    fun `test initializeView()`() {
        withActivity<SettingsActivity> { activity ->
            val viewBinding: ActivitySettingsBinding = activity.getProperty("viewBinding")
            viewBinding.keepScreenOn.performClickPressed()
            viewBinding.showSearchButton.performClickPressed()
            viewBinding.fontSize.performClick()
            viewBinding.nightMode.performClick()
            viewBinding.defaultHighlightColor.performClick()
            viewBinding.backup.performClick()
            viewBinding.restore.performClick()
            viewBinding.rate.performClick()
            viewBinding.website.performClick()

            verify(ordering = Ordering.ORDERED) {
                viewModel.saveKeepScreenOn(true)
                viewModel.saveShowSearchButton(true)
                viewModel.selectFontSizeScale()
                viewModel.selectNightMode()
                viewModel.selectHighlightColor()
                viewModel.backup()
                viewModel.restore()
                viewModel.openRateMe()
                viewModel.openWebsite()
            }
        }
    }

    @Test
    fun `test navigation back finishes this activity`() {
        withActivity<SettingsActivity> { activity ->
            val viewBinding: ActivitySettingsBinding = activity.getProperty("viewBinding")
            val toolbar = viewBinding.toolbar
            val backButton = (0 until toolbar.childCount)
                .map(toolbar::getChildAt)
                .firstOrNull { it.contentDescription == activity.getString(R.string.content_description_back) }
            assertNotNull(backButton)

            backButton.performClick()

            assertTrue(activity.isFinishing)
        }
    }

    @Test
    fun `test onViewActionEmitted(), OpenRateMe`() {
        every { viewModel.viewAction() } returns flowOf(SettingsViewModel.ViewAction.OpenRateMe)
        every { mockNavigator.navigate(Screen.RATE_ME, any()) } returns Unit

        withActivity<SettingsActivity> { activity ->
            verify(exactly = 1) { mockNavigator.navigate(Screen.RATE_ME, any()) }
        }
    }

    @Test
    fun `test onViewActionEmitted(), OpenWebsite`() {
        every { viewModel.viewAction() } returns flowOf(SettingsViewModel.ViewAction.OpenWebsite)
        every { mockNavigator.navigate(Screen.WEBSITE, any()) } returns Unit

        withActivity<SettingsActivity> { activity ->
            verify(exactly = 1) { mockNavigator.navigate(Screen.WEBSITE, any()) }
        }
    }

    @Test
    fun `test onViewActionEmitted(), RequestUriForBackup`() {
        every { viewModel.viewAction() } returns flowOf(SettingsViewModel.ViewAction.RequestUriForBackup)

        withActivityAndAssertion<SettingsActivity>({}) {
            intended(allOf(
                hasAction(Intent.ACTION_CREATE_DOCUMENT),
                hasType("application/json"),
                hasCategories(setOf(Intent.CATEGORY_OPENABLE)),
            ))
        }
    }

    @Test
    fun `test onViewActionEmitted(), RequestUriForRestore`() {
        every { viewModel.viewAction() } returns flowOf(SettingsViewModel.ViewAction.RequestUriForRestore)

        withActivityAndAssertion<SettingsActivity>({}) {
            intended(allOf(
                hasAction(Intent.ACTION_CHOOSER),
                hasExtra(Intent.EXTRA_INTENT, allOf(
                    hasAction(Intent.ACTION_GET_CONTENT),
                    hasType("*/*"),
                    hasCategories(setOf(Intent.CATEGORY_OPENABLE)),
                )),
            ))
        }
    }

    @Test
    fun `test onViewStateUpdated(), with completed backup state, null font size selection, null night mode selection, null highlight color selection, and null error`() {
        every { viewModel.viewState() } returns flowOf(SettingsViewModel.ViewState(
            fontSizeScale = 1.0F,
            bodyTextSizePx = 2,
            captionTextSizePx = 3,
            keepScreenOn = true,
            nightMode = Settings.NIGHT_MODE_OFF,
            simpleReadingModeOn = true,
            showSearchButton = false,
            rubyOn = false,
            defaultHighlightColor = Highlight.COLOR_NONE,
            backupState = SettingsViewModel.ViewState.BackupRestoreState.Completed(successful = true),
            restoreState = SettingsViewModel.ViewState.BackupRestoreState.Idle,
            version = "app_version",
            fontSizeScaleSelection = null,
            nightModeSelection = null,
            highlightColorSelection = null,
            error = null,
        ))

        withActivity<SettingsActivity> { activity ->
            val viewBinding: ActivitySettingsBinding = activity.getProperty("viewBinding")
            assertEquals("1.0x", viewBinding.fontSize.getProperty<SettingButton, InnerSettingButtonBinding>("viewBinding").description.text)
            assertTrue(viewBinding.keepScreenOn.isChecked)
            assertFalse(viewBinding.showSearchButton.isChecked)
            assertFalse(viewBinding.ruby.isChecked)
            assertEquals(activity.getString(R.string.settings_text_night_mode_off), viewBinding.nightMode.getProperty<SettingButton, InnerSettingButtonBinding>("viewBinding").description.text)
            assertEquals(activity.getString(R.string.text_highlight_color_none), viewBinding.defaultHighlightColor.getProperty<SettingButton, InnerSettingButtonBinding>("viewBinding").description.text)
            assertEquals("app_version", viewBinding.version.getProperty<SettingButton, InnerSettingButtonBinding>("viewBinding").description.text)
            verify(exactly = 1) { viewModel.markBackupStateAsIdle() }
        }
    }

    @Test
    fun `test onViewStateUpdated(), with completed restore state, null font size selection, null night mode selection, null highlight color selection, and null error`() {
        every { viewModel.viewState() } returns flowOf(SettingsViewModel.ViewState(
            fontSizeScale = 1.0F,
            bodyTextSizePx = 2,
            captionTextSizePx = 3,
            keepScreenOn = true,
            nightMode = Settings.NIGHT_MODE_OFF,
            simpleReadingModeOn = true,
            showSearchButton = false,
            rubyOn = false,
            defaultHighlightColor = Highlight.COLOR_NONE,
            backupState = SettingsViewModel.ViewState.BackupRestoreState.Idle,
            restoreState = SettingsViewModel.ViewState.BackupRestoreState.Completed(successful = false),
            version = "app_version",
            fontSizeScaleSelection = null,
            nightModeSelection = null,
            highlightColorSelection = null,
            error = null,
        ))

        withActivity<SettingsActivity> { activity ->
            val viewBinding: ActivitySettingsBinding = activity.getProperty("viewBinding")
            assertEquals("1.0x", viewBinding.fontSize.getProperty<SettingButton, InnerSettingButtonBinding>("viewBinding").description.text)
            assertTrue(viewBinding.keepScreenOn.isChecked)
            assertFalse(viewBinding.showSearchButton.isChecked)
            assertFalse(viewBinding.ruby.isChecked)
            assertEquals(activity.getString(R.string.settings_text_night_mode_off), viewBinding.nightMode.getProperty<SettingButton, InnerSettingButtonBinding>("viewBinding").description.text)
            assertEquals(activity.getString(R.string.text_highlight_color_none), viewBinding.defaultHighlightColor.getProperty<SettingButton, InnerSettingButtonBinding>("viewBinding").description.text)
            assertEquals("app_version", viewBinding.version.getProperty<SettingButton, InnerSettingButtonBinding>("viewBinding").description.text)
            verify(exactly = 1) { viewModel.markRestoreStateAsIdle() }
        }
    }
}
