package com.watchbridge.notification

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import com.watchbridge.ancs.AncsAttributeParser.NotificationAttributes
import com.watchbridge.ancs.AncsConstants
import com.watchbridge.ancs.AncsNotificationEvent
import com.watchbridge.settings.SettingsManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class NotificationRendererTest {

    private val context = RuntimeEnvironment.getApplication()
    private val renderer = NotificationRenderer(context, SettingsManager(context))

    private fun show(uid: UInt, category: Byte, silent: Boolean) = renderer.showFullNotification(
        AncsNotificationEvent(
            eventId = AncsConstants.EVENT_ID_ADDED,
            eventFlags = if (silent) AncsConstants.EVENT_FLAG_SILENT else 0,
            categoryId = category,
            categoryCount = 1,
            notificationUid = uid
        ),
        NotificationAttributes(uid, "com.example.app", title = "Ana", message = "Hola $uid"),
        appDisplayName = "Example",
        appIcon = null
    )

    /** The one card that isn't the group summary. A muted child leaves alerting to the silent summary. */
    private fun buzzes(): Boolean {
        val card = context.getSystemService(NotificationManager::class.java).activeNotifications
            .map { it.notification }
            .single { it.flags and Notification.FLAG_GROUP_SUMMARY == 0 }
        return card.groupAlertBehavior != Notification.GROUP_ALERT_SUMMARY
    }

    @Test
    fun silentNotificationDoesNotBuzz() {
        show(1u, AncsConstants.CATEGORY_OTHER, silent = true)
        assertEquals(false, buzzes())
    }

    @Test
    fun normalNotificationBuzzes() {
        show(1u, AncsConstants.CATEGORY_OTHER, silent = false)
        assertEquals(true, buzzes())
    }

    @Test
    fun silentChatMessageDoesNotBuzz() {
        show(1u, AncsConstants.CATEGORY_SOCIAL, silent = true)
        assertEquals(false, buzzes())
    }

    @Test
    fun normalMessageAfterASilentOneInTheSameChatBuzzes() {
        show(1u, AncsConstants.CATEGORY_SOCIAL, silent = true)
        show(2u, AncsConstants.CATEGORY_SOCIAL, silent = false)
        assertEquals(true, buzzes())
    }
}