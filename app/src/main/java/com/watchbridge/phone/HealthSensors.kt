package com.watchbridge.phone

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.watchbridge.R
import org.json.JSONObject

/**
 * Galaxios Health: Samsung's health sensors, in a watch app of its own (see health/README.md).
 * Galaxios opens it, also when the iPhone asks for a measurement, and passes its readings on.
 */
object HealthSensors {
    private const val TAG = "HealthSensors"
    const val PACKAGE = "com.watchbridge.health"
    private const val ACTIVITY = "com.watchbridge.health.MeasureActivity"
    const val ACTION_READING = "com.watchbridge.action.HEALTH_READING"
    private const val CHANNEL = "measure"
    private const val NOTIFICATION_ID = 7301

    /** What the iPhone can ask for, as Galaxios Health names them. */
    val kinds = listOf("heart", "oxygen", "skin", "hrv", "body")

    fun isInstalled(context: Context) = runCatching {
        context.packageManager.getPackageInfo(PACKAGE, 0)
    }.isSuccess

    private fun intent(kind: String?): Intent = Intent().setClassName(PACKAGE, ACTIVITY)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        .apply {
            kind?.let { putExtra("kind", it) }
            PhoneLink.profile.value?.let { p ->
                putExtra("height", p.height)
                putExtra("weight", p.weight)
                putExtra("male", p.male)
                putExtra("age", p.age)
            }
        }

    /** From Galaxios's own screens. */
    fun open(context: Context, kind: String? = null) {
        runCatching { context.startActivity(intent(kind)) }.onFailure { Log.w(TAG, "Couldn't open Galaxios Health", it) }
    }

    /**
     * Asked from the iPhone. Android lets an app in the background bring up a screen only through
     * a notification, as for calls: it opens at once while the screen is off, else it shows a card
     * to tap. Returns false without Galaxios Health.
     */
    fun startFromPhone(context: Context, kind: String): Boolean {
        if (!isInstalled(context) || kind !in kinds) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Measurements from the iPhone", NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            context, kind.hashCode(), intent(kind), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val title = when (kind) {
            "heart" -> "Heart Rate"
            "oxygen" -> "Blood Oxygen"
            "skin" -> "Skin Temperature"
            "hrv" -> "Stress and HRV"
            else -> "Body Composition"
        }
        manager.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_health)
                .setContentTitle(title)
                .setContentText("Your iPhone asked for a measurement. Tap to start.")
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(open)
                .setFullScreenIntent(open, true)
                .setAutoCancel(true)
                .setTimeoutAfter(120_000)
                .build()
        )
        return true
    }

    fun clearRequest(context: Context) =
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)

    /** A reading from Galaxios Health; the manifest takes it only from an app with Galaxios's key. */
    class ReadingReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val reading = intent.getStringExtra("reading")?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return
            clearRequest(context)
            PhoneLink.sendReading(reading)
        }
    }
}
