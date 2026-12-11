/*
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

package io.github.danzuep.usfmbible.reading.speech

import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlin.test.Test
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class SpeechNotificationTest {
    @Test
    fun `known duration republishes notification but position ticks do not`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = mockk<NotificationManager>(relaxed = true)
        val notificationSlot = slot<Notification>()
        every { manager.notify(any<Int>(), capture(notificationSlot)) } answers { Unit }
        val notification = SpeechNotification(context, {}, {}, {}, {}, {}, manager)
        val published = mutableListOf<Notification>()
        try {
            notification.update("John 1:1", true, 0, 0, true, true)
            published += notificationSlot.captured
            notification.update("John 1:1", true, 10000, 0, true, true)
            published += notificationSlot.captured
            val initial = published[0]
            val loaded = published[1]
            assertNotSame(initial, loaded)
            notification.updatePosition(true, 1000)
            assertSame(loaded, notificationSlot.captured)
            notification.update("John 1:1", true, 10000, 2000, true, true)
            assertSame(loaded, notificationSlot.captured)
            verify(exactly = 2) { manager.notify(any<Int>(), any()) }
        } finally {
            notification.release()
        }
    }
}
