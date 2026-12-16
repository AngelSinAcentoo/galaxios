package com.watchbridge.health

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.watchbridge.ui.components.CapsuleButton
import com.watchbridge.ui.components.Footnote
import com.watchbridge.ui.components.Ring
import com.watchbridge.ui.components.WatchList
import com.watchbridge.ui.components.WatchScreen
import com.watchbridge.ui.theme.SystemColors
import com.watchbridge.ui.theme.WatchBridgeTheme
import org.json.JSONObject

/**
 * Galaxios Health's one screen: the measurements, or one measurement when Galaxios opened it
 * for the iPhone. Readings go to Galaxios, which sends them on to the iPhone.
 */
class MeasureActivity : ComponentActivity() {
    private lateinit var sensors: Sensors
    private var kind by mutableStateOf<Kind?>(null)
    private var profile: Profile? = null
    private val askSensors = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // Opened from a notification while the screen was off
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        sensors = Sensors(this)
        read(intent)
        if (checkSelfPermission(Manifest.permission.BODY_SENSORS) != PackageManager.PERMISSION_GRANTED) {
            askSensors.launch(Manifest.permission.BODY_SENSORS)
        }
        setContent {
            WatchBridgeTheme {
                val current = kind
                if (current == null) Menu(lastReadings(this)) { kind = it }
                else Measure(current, sensors, profile, onReading = ::deliver, onClose = {
                    if (intent.getStringExtra(EXTRA_KIND) != null) finish() else kind = null
                })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        read(intent)
    }

    override fun onDestroy() {
        sensors.close()
        super.onDestroy()
    }

    private fun read(intent: Intent) {
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        if (intent.hasExtra(EXTRA_HEIGHT)) prefs.edit()
            .putFloat(EXTRA_HEIGHT, intent.getFloatExtra(EXTRA_HEIGHT, 0f))
            .putFloat(EXTRA_WEIGHT, intent.getFloatExtra(EXTRA_WEIGHT, 0f))
            .putBoolean(EXTRA_MALE, intent.getBooleanExtra(EXTRA_MALE, true))
            .putInt(EXTRA_AGE, intent.getIntExtra(EXTRA_AGE, 30))
            .apply()
        profile = Profile(
            prefs.getFloat(EXTRA_HEIGHT, 0f), prefs.getFloat(EXTRA_WEIGHT, 0f),
            prefs.getBoolean(EXTRA_MALE, true), prefs.getInt(EXTRA_AGE, 30)
        ).takeIf { it.height > 50 && it.weight > 20 }
        intent.getStringExtra(EXTRA_KIND)?.let { name -> Kind.entries.firstOrNull { it.name.equals(name, true) } }
            ?.let { kind = it }
    }

    /** To Galaxios, which only takes it from an app signed with its own key. */
    private fun deliver(reading: Reading) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("last_${reading.kind.name}", reading.json().toString()).apply()
        sendBroadcast(
            Intent(ACTION_READING).setPackage(GALAXIOS).putExtra(EXTRA_READING, reading.json().toString()),
            PERMISSION_READINGS
        )
    }

    companion object {
        const val GALAXIOS = "com.watchbridge"
        const val ACTION_READING = "com.watchbridge.action.HEALTH_READING"
        const val PERMISSION_READINGS = "com.watchbridge.permission.HEALTH_READINGS"
        const val EXTRA_READING = "reading"
        const val EXTRA_KIND = "kind"
        const val EXTRA_HEIGHT = "height"
        const val EXTRA_WEIGHT = "weight"
        const val EXTRA_MALE = "male"
        const val EXTRA_AGE = "age"
        private const val PREFS = "health"

        fun lastReadings(context: Context): Map<Kind, String> {
            val prefs = context.getSharedPreferences(PREFS, MODE_PRIVATE)
            return Kind.entries.mapNotNull { kind ->
                prefs.getString("last_${kind.name}", null)?.let { saved ->
                    runCatching {
                        val json = JSONObject(saved)
                        val values = json.keys().asSequence().filter { it !in setOf("id", "kind", "at") }
                            .associateWith { json.get(it) as Number }
                        kind to Reading(kind, json.getLong("at") * 1000, values).headline
                    }.getOrNull()
                }
            }.toMap()
        }
    }
}

private fun Kind.color(): Color = when (this) {
    Kind.HEART -> SystemColors.Red
    Kind.OXYGEN -> SystemColors.Teal
    Kind.SKIN -> SystemColors.Orange
    Kind.HRV -> SystemColors.Indigo
    Kind.BODY -> SystemColors.Green
}

private fun Kind.how(): String = when (this) {
    Kind.HEART -> "Keep still until it finds your pulse, about 20 seconds."
    Kind.OXYGEN -> "Rest your arm on a table, with the watch snug above the wrist bone, and keep still for 30 seconds."
    Kind.SKIN -> "Wear the watch snugly for a few seconds."
    Kind.HRV -> "Sit still and breathe normally. It measures for a minute once it finds your pulse."
    Kind.BODY -> "Hold your arms away from your body, and touch the two keys with your middle and ring fingers until it's done."
}

@Composable
private fun Menu(last: Map<Kind, String>, onStart: (Kind) -> Unit) {
    WatchList("Health") {
        Kind.entries.forEach { kind ->
            item { CapsuleButton(kind.title, kind.color()) { onStart(kind) } }
            last[kind]?.let { item { Footnote("Last: $it") } }
        }
        item {
            Footnote("Readings go to your iPhone's Health through Galaxios. Stress is Galaxios's own estimate from your heart rate variability. For fitness, not for medical use.")
        }
    }
}

@Composable
private fun Measure(
    kind: Kind, sensors: Sensors, profile: Profile?, onReading: (Reading) -> Unit, onClose: () -> Unit
) {
    var state by remember(kind) { mutableStateOf<Measuring?>(null) }
    var started by remember(kind) { mutableStateOf(kind == Kind.SKIN || kind == Kind.HEART) }

    if (started) LaunchedEffect(kind) {
        sensors.measure(kind, profile).collect {
            state = it
            if (it is Measuring.Done) onReading(it.reading)
        }
    }

    WatchScreen(kind.color()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(kind.title, style = MaterialTheme.typography.title3, textAlign = TextAlign.Center)
            when (val now = state) {
                null -> {
                    Text(kind.how(), style = MaterialTheme.typography.caption2, textAlign = TextAlign.Center)
                    if (!started) CapsuleButton("Start", kind.color()) { started = true }
                }
                is Measuring.Going -> {
                    Ring(now.progress, kind.color(), Modifier.size(64.dp), width = 7.dp) {
                        Text("${(now.progress * 100).toInt()}%", style = MaterialTheme.typography.caption1)
                    }
                    Text(now.hint ?: kind.how(), style = MaterialTheme.typography.caption2, textAlign = TextAlign.Center)
                    CapsuleButton("Cancel", null, onClick = onClose)
                }
                is Measuring.Done -> {
                    Text(now.reading.headline, style = MaterialTheme.typography.title1, color = kind.color())
                    Footnote("Sent to your iPhone")
                    CapsuleButton("Done", kind.color(), onClick = onClose)
                }
                is Measuring.Failed -> {
                    Text(now.message, style = MaterialTheme.typography.caption2, textAlign = TextAlign.Center)
                    CapsuleButton("Try Again", kind.color()) { state = null; started = false }
                }
            }
        }
    }
}
