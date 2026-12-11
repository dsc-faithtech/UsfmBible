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

package io.github.danzuep.usfmbible.translations

import androidx.core.view.isVisible
import androidx.test.espresso.Espresso.onData
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.withText
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.flowOf
import org.hamcrest.Matchers.anything
import io.github.danzuep.usfmbible.Navigator
import io.github.danzuep.usfmbible.core.Settings
import io.github.danzuep.usfmbible.databinding.ActivityTranslationsBinding
import io.github.danzuep.usfmbible.tests.BaseActivityTest
import io.github.danzuep.usfmbible.tests.MockContents
import io.github.danzuep.usfmbible.tests.getProperty
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.danzuep.usfmbible.tests.assertDialogDisplayed
import io.github.danzuep.usfmbible.tests.TestContainer
import android.app.Application

@RunWith(AndroidJUnit4::class)
class TranslationsActivityTest : BaseActivityTest() {
    private val mockNavigator: Navigator = mockk()

    val viewModel: TranslationsViewModel = mockk(relaxed = true)

    override fun createContainer(application: Application) = TestContainer(application, mockNavigator, viewModel)

    @Test
    fun `test_adapter_viewEvent,_SelectTranslation`() {
        withActivity<TranslationsActivity> { activity ->
            val adapter: TranslationsAdapter = activity.getProperty("adapter")
            val onViewEvent: (TranslationsAdapter.ViewEvent) -> Unit = adapter.getProperty("onViewEvent")
            onViewEvent(TranslationsAdapter.ViewEvent.SelectTranslation(MockContents.kjvDownloadedTranslationInfo))

            verify(exactly = 1) { viewModel.selectTranslation(MockContents.kjvDownloadedTranslationInfo) }
        }
    }

    @Test
    fun `download_links_dialog_displays_selectable_zip_filenames`() {
        val links = listOf("https://example.org/grc_sbl-nt.zip")
        every { viewModel.readDownloadLinks(any()) } answers {
            firstArg<(List<String>) -> Unit>().invoke(links)
        }

        withActivityAndAssertion<TranslationsActivity>({ activity ->
            val method = TranslationsActivity::class.java.getDeclaredMethod("showDownloadLinksDialog")
            method.isAccessible = true
            method.invoke(activity)
        }) {
            onData(anything())
                .inRoot(isDialog())
                .atPosition(0)
                .check(matches(withText("grc_sbl-nt.zip")))
        }
    }

    @Test
    fun `test_onViewActionEmitted(),_GoBack`() {
        every { viewModel.viewAction() } returns flowOf(TranslationsViewModel.ViewAction.GoBack)
        every { mockNavigator.goBack() } returns Unit

        withActivity<TranslationsActivity> {
            verify(exactly = 1) { mockNavigator.goBack() }
        }
    }

    @Test
    fun `test_onViewStateUpdated(),_with_null_error`() {
        every { viewModel.viewState() } returns flowOf(TranslationsViewModel.ViewState(
            loading = true,
            items = emptyList(),
            translationDownloadingState = TranslationsViewModel.ViewState.TranslationDownloadingState.Idle,
            translationRemovalState = TranslationsViewModel.ViewState.TranslationRemovalState.Idle,
            error = null,
        ))

        withActivity<TranslationsActivity> { activity ->
            val viewBinding: ActivityTranslationsBinding = activity.getProperty("viewBinding")
            assertTrue(viewBinding.swipeRefresher.isRefreshing)
            assertFalse(viewBinding.translationList.isVisible)
            assertEquals(0, viewBinding.translationList.adapter!!.itemCount)
        }
    }

    @Test
    fun `test_onViewStateUpdated(),_with_completed_downloading_state,_and_TranslationDownloadingError_error`() {
        every { viewModel.viewState() } returns flowOf(TranslationsViewModel.ViewState(
            loading = false,
            items = listOf(
                TranslationsItem.Header(Settings.DEFAULT, "title", false)
            ),
            translationDownloadingState = TranslationsViewModel.ViewState.TranslationDownloadingState.Completed(successful = false),
            translationRemovalState = TranslationsViewModel.ViewState.TranslationRemovalState.Idle,
            error = TranslationsViewModel.ViewState.Error.TranslationDownloadingError(MockContents.kjvTranslationInfo),
        ))

        withActivityAndAssertion<TranslationsActivity>({ activity ->
            val viewBinding: ActivityTranslationsBinding = activity.getProperty("viewBinding")
            assertFalse(viewBinding.swipeRefresher.isRefreshing)
            assertTrue(viewBinding.translationList.isVisible)
            assertEquals(1, viewBinding.translationList.adapter!!.itemCount)

            verify(exactly = 1) { viewModel.markTranslationDownloadingStateAsIdle() }
        }) { assertDialogDisplayed() }
    }

    @Test
    fun `test_onViewStateUpdated(),_with_completed_removal_state,_and_TranslationRemovalError_error`() {
        every { viewModel.viewState() } returns flowOf(TranslationsViewModel.ViewState(
            loading = false,
            items = listOf(
                TranslationsItem.Header(Settings.DEFAULT, "title", false)
            ),
            translationDownloadingState = TranslationsViewModel.ViewState.TranslationDownloadingState.Idle,
            translationRemovalState = TranslationsViewModel.ViewState.TranslationRemovalState.Completed(successful = false),
            error = TranslationsViewModel.ViewState.Error.TranslationRemovalError(MockContents.kjvDownloadedTranslationInfo),
        ))

        withActivityAndAssertion<TranslationsActivity>({ activity ->
            val viewBinding: ActivityTranslationsBinding = activity.getProperty("viewBinding")
            assertFalse(viewBinding.swipeRefresher.isRefreshing)
            assertTrue(viewBinding.translationList.isVisible)
            assertEquals(1, viewBinding.translationList.adapter!!.itemCount)

            verify(exactly = 1) { viewModel.markTranslationRemovalStateAsIdle() }
        }) { assertDialogDisplayed() }
    }
}
