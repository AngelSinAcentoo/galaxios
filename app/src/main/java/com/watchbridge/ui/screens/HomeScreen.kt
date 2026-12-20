package com.watchbridge.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Icon
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.watchbridge.R
import com.watchbridge.ams.AmsMediaManager
import com.watchbridge.ble.BondManager
import com.watchbridge.ble.ConnectionStateMachine.State
import com.watchbridge.health.HealthRecorder
import com.watchbridge.health.HealthStore
import com.watchbridge.health.HealthSummary
import com.watchbridge.phone.Agenda
import com.watchbridge.phone.PhoneBattery
import com.watchbridge.phone.PhoneLink
import com.watchbridge.phone.Weather
import com.watchbridge.service.PhoneSwitch
import com.watchbridge.service.WatchBridgeService
import com.watchbridge.service.switchToIphone
import com.watchbridge.ui.CameraRemoteActivity
import com.watchbridge.ui.FindPhoneActivity
import com.watchbridge.ui.GlanceActivity
import com.watchbridge.ui.WorkoutActivity
import com.watchbridge.ui.components.CapsuleButton
import com.watchbridge.ui.components.CircleButton
import com.watchbridge.ui.components.NavigationRow
import com.watchbridge.ui.components.Platter
import com.watchbridge.ui.components.Ring
import com.watchbridge.ui.components.Spinner
import com.watchbridge.ui.components.WatchList
import com.watchbridge.ui.theme.NumberStyle
import com.watchbridge.ui.theme.SystemColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

/**
 * Like the Smart Stack of an Apple Watch: the iPhone, round buttons for what it can do, and
 * cards that show the thing itself instead of only its name.
 */
@Composable
fun HomeScreen(
    onNavigateToPairing: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToMedia: () -> Unit,
    onNavigateToHealth: () -> Unit,
    onNavigateToPhone: () -> Unit,
    onNavigateToShare: () -> Unit,
    onReconnect: () -> Unit,
    onTurnOnBluetooth: () -> Unit,
    onNavigateTo: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val hasHealthSensors = remember { com.watchbridge.phone.HealthSensors.isInstalled(context) }
    val spotify = remember { context.packageManager.getLaunchIntentForPackage("com.spotify.music") }
    val phone by PhoneSwitch.current(context).collectAsState()
    val noMedia = remember { MutableStateFlow(AmsMediaManager.MediaState()) }
    val media by (WatchBridgeService.mediaManager?.state ?: noMedia).collectAsState()
    val notStarted = remember { MutableStateFlow(State.IDLE) }
    val state by (WatchBridgeService.stateMachine?.state ?: notStarted).collectAsState()
    val unknown = remember { MutableStateFlow<PhoneBattery?>(null) }
    val battery by (WatchBridgeService.connectionManager?.phoneBattery ?: unknown).collectAsState()
    val noName = remember { MutableStateFlow<String?>(null) }
    val ownName by (WatchBridgeService.connectionManager?.phoneDeviceName ?: noName).collectAsState()
    val phoneName = remember(state, ownName) { BondManager(context).phoneName(ownName) }
    val weather by PhoneLink.weather.collectAsState()
    val agenda by PhoneLink.agenda.collectAsState()
    val now = System.currentTimeMillis() / 1000
    val usingAndroid = phone == PhoneSwitch.Phone.ANDROID
    val store = remember { HealthStore.get(context) }
    val revision by store.revision.collectAsState()
    val health by produceState(HealthSummary(), revision) {
        value = withContext(Dispatchers.IO) { HealthSummary.read(store) }
    }
    val goal by PhoneLink.stepGoal.collectAsState()
    fun open(activity: Class<*>) = context.startActivity(Intent(context, activity))

    val status = statusOf(state, usingAndroid, phoneName)
    // Connected is the normal state: plain black. Color comes down only when something needs a look
    WatchList(null, if (state == State.READY && !usingAndroid) Color.Transparent else status.color) {
        item { PhoneHeader(status, battery.takeIf { state == State.READY }, usingAndroid) }

        if (usingAndroid) {
            item { CapsuleButton("Switch to iPhone", icon = R.drawable.ic_swap) { switchToIphone(context) } }
        } else when (state) {
            State.BLUETOOTH_OFF -> item {
                CapsuleButton("Turn On Bluetooth", icon = R.drawable.ic_bluetooth, onClick = onTurnOnBluetooth)
            }
            State.IDLE, State.FAILED -> item {
                // A phone paired before is reconnected directly; pairing is only for a first phone
                val paired = remember(state) { BondManager(context).hasPairedPhone() }
                CapsuleButton(
                    if (paired) "Reconnect" else "Pair iPhone", icon = R.drawable.ic_bluetooth,
                    onClick = if (paired) onReconnect else onNavigateToPairing
                )
            }
            State.DISCONNECTED, State.WAITING_TO_RECONNECT, State.WAITING_FOR_PHONE -> item {
                CapsuleButton("Reconnect", icon = R.drawable.ic_bluetooth, onClick = onReconnect)
            }
            State.NOT_SHARING -> item {
                Text(
                    "On the iPhone, open Settings > Bluetooth, tap ⓘ next to this watch and turn on " +
                        "Share System Notifications.",
                    style = MaterialTheme.typography.caption2,
                    color = SystemColors.SecondaryLabel,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                )
            }
            else -> Unit
        }

        if (!usingAndroid) item {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally)
            ) {
                CircleButton(R.drawable.ic_find, "Find iPhone", SystemColors.Green) {
                    open(FindPhoneActivity::class.java)
                }
                CircleButton(R.drawable.ic_camera, "Camera") { open(CameraRemoteActivity::class.java) }
                CircleButton(R.drawable.ic_swap, "Use with Android") {
                    PhoneSwitch.use(context, PhoneSwitch.Phone.ANDROID)
                }
            }
        }

        // Today's verse first: something to read at a glance, once a day
        if (!usingAndroid) item {
            val verse by PhoneLink.verse.collectAsState()
            verse?.let { VerseCard(it) { onNavigateTo("verse") } }
        }
        item { ActivityCard(health, goal, HealthRecorder.isEnabled(context), onNavigateToHealth) }
        // One row shape for every feature: its badge has the color of the screen it opens
        item {
            NavigationRow("Workout", R.drawable.ic_run, SystemColors.Teal, "Map, pace, heart rate") {
                open(WorkoutActivity::class.java)
            }
        }

        if (!usingAndroid) {
            item {
                val book = remember { com.watchbridge.classic.Phonebook.get(context) }
                val calls by book.calls.collectAsState()
                val last = calls.firstOrNull()
                NavigationRow(
                    "Phone", R.drawable.ic_phone, SystemColors.Green,
                    if (last != null) callLabel(last.name, last.number) else "Contacts and calls",
                    onClick = onNavigateToPhone
                )
            }
            item {
                NavigationRow("Share", R.drawable.ic_share, SystemColors.Indigo, "Clipboard and files", onClick = onNavigateToShare)
            }
            item {
                NavigationRow("Voice", R.drawable.ic_mic, SystemColors.Orange, "Reminders and memos") { onNavigateTo("voice") }
            }
            item {
                NavigationRow("Shortcuts", R.drawable.ic_shortcuts, SystemColors.Indigo, "Run them on the iPhone") { onNavigateTo("shortcuts") }
            }
            // Samsung's health sensors, where Galaxios Health is installed (health/README.md)
            if (hasHealthSensors) item {
                NavigationRow("Measure", R.drawable.ic_health, SystemColors.Pink, "Heart, blood oxygen, stress, body") {
                    com.watchbridge.phone.HealthSensors.open(context)
                }
            }
            // Without the iPhone app these are empty: one row says what it adds instead of two dead ones
            val hasWeather = weather?.now(now) != null
            if (hasWeather) item {
                WeatherCard(weather, now) { context.startActivity(GlanceActivity.intent(context, calendar = false)) }
            }
            if (agenda != null) item {
                AgendaCard(agenda, now) { context.startActivity(GlanceActivity.intent(context, calendar = true)) }
            }
            if (!hasWeather && agenda == null) item {
                NavigationRow("Weather & Calendar", R.drawable.ic_calendar, SystemColors.Blue, "Turn on in the iPhone app") {
                    context.startActivity(GlanceActivity.intent(context, calendar = false))
                }
            }
        }
        item {
            NavigationRow(
                media.title.ifEmpty { "Now Playing" }, R.drawable.ic_music_note, SystemColors.Pink,
                mediaDetail(media.title, media.artist, media.playerName, media.isPlaying), onClick = onNavigateToMedia
            )
        }
        // Plays on the watch itself; Now Playing controls the iPhone
        if (spotify != null) item {
            NavigationRow("Spotify", R.drawable.ic_music_note, SystemColors.Green, "Play on this watch") {
                context.startActivity(spotify)
            }
        }
        item { NavigationRow("Settings", R.drawable.ic_settings, SystemColors.Gray, onClick = onNavigateToSettings) }
    }
}

private class Status(val text: String, val detail: String?, val color: Color, val busy: Boolean = false)

private fun statusOf(state: State, usingAndroid: Boolean, phoneName: String): Status {
    if (usingAndroid) return Status(
        "Using Android", if (state == State.READY) "Your iPhone is quiet" else "iPhone not connected", SystemColors.Gray
    )
    return when (state) {
        State.IDLE -> Status("Not Connected", null, SystemColors.Gray)
        State.ADVERTISING -> Status("Ready to Pair", null, SystemColors.Blue, busy = true)
        State.CONNECTING, State.CONNECTED, State.RECONNECTING ->
            Status("Connecting…", null, SystemColors.Blue, busy = true)
        State.READY -> Status(phoneName, "Connected", SystemColors.Green)
        State.NOT_SHARING -> Status("No Notifications", "The iPhone isn't sharing them", SystemColors.Orange)
        State.DISCONNECTED -> Status("Disconnected", null, SystemColors.Red)
        State.WAITING_TO_RECONNECT -> Status("Disconnected", "Trying again soon", SystemColors.Orange)
        State.WAITING_FOR_PHONE -> Status("Out of Reach", "Connects when it's near", SystemColors.Orange)
        State.BLUETOOTH_OFF -> Status("Bluetooth Off", null, SystemColors.Red)
        State.FAILED -> Status("Not Paired", null, SystemColors.Red)
    }
}

/** The iPhone with its battery around it, like the Batteries widget of iOS. */
@Composable
private fun PhoneHeader(status: Status, battery: PhoneBattery?, usingAndroid: Boolean) {
    Column(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val color = when {
            battery == null -> status.color
            battery.isLow -> SystemColors.Red
            else -> SystemColors.Green
        }
        Box(
            if (battery == null) Modifier
            else Modifier.clearAndSetSemantics { contentDescription = battery.description },
            contentAlignment = Alignment.TopCenter
        ) {
            Ring((battery?.level ?: 0) / 100f, color, Modifier.size(76.dp), 6.dp) {
                if (status.busy) Spinner(size = 26.dp)
                else if (usingAndroid) Icon(painterResource(R.drawable.ic_phone), null, Modifier.size(28.dp), tint = Color.White)
                else Image(painterResource(R.drawable.iphone_17_black), null, Modifier.height(50.dp))
            }
            // On the ring, with the ring cut away around it
            if (battery?.isCharging == true) Box(
                Modifier.offset(y = (-5).dp).size(17.dp).background(Color.Black, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(painterResource(R.drawable.ic_flash), null, Modifier.size(16.dp), tint = color) }
        }
        if (battery == null) {
            Text(
                status.text, style = MaterialTheme.typography.title2, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp)
            )
            if (status.detail != null) Detail(status.detail)
        } else {
            Text("${battery.level}%", style = NumberStyle, modifier = Modifier.padding(top = 5.dp))
            // On two lines: a long name would push the status out
            Detail(status.text)
            Detail(battery.status ?: status.detail.orEmpty())
        }
    }
}

@Composable
private fun Detail(text: String) = Text(
    text, style = MaterialTheme.typography.caption1, color = MaterialTheme.colors.onSurfaceVariant,
    maxLines = 1, overflow = TextOverflow.Ellipsis
)

@Composable
private fun ActivityCard(health: HealthSummary, goal: Int, recording: Boolean, onClick: () -> Unit) = Platter(onClick = onClick) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Ring(if (recording) health.steps.toFloat() / goal else 0f, SystemColors.Pink, Modifier.size(50.dp), 8.dp) {
            Icon(painterResource(R.drawable.ic_steps), null, Modifier.size(16.dp), tint = SystemColors.Pink)
        }
        // Off, a red 0 reads as a real count: say what turns it on, as the Activity tile does
        if (!recording) Column(Modifier.padding(start = 12.dp)) {
            Text("Activity", style = MaterialTheme.typography.title3)
            Detail("Turn on in Health")
        } else Column(Modifier.padding(start = 12.dp)) {
            Text("%,d".format(health.steps), style = NumberStyle.copy(fontSize = 21.sp), color = SystemColors.Pink)
            Detail("of %,d steps".format(goal))
            if (health.bpm != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_health), null, Modifier.size(12.dp), tint = SystemColors.Red)
                Text(
                    "${health.bpm} BPM", style = MaterialTheme.typography.caption1,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun WeatherCard(weather: Weather?, now: Long, onClick: () -> Unit) {
    val current = weather?.now(now)
    Platter(brush = skyOf(current?.second), onClick = onClick) {
        if (weather == null || current == null) {
            Text("Weather", style = MaterialTheme.typography.title3)
            Detail("Turn on in the iPhone app")
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    weather.place, style = MaterialTheme.typography.caption1.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text("${current.first}°", style = MaterialTheme.typography.display3)
            }
            Column(horizontalAlignment = Alignment.End) {
                Image(painterResource(current.second.icon), current.second.title, Modifier.size(24.dp))
                Text("H:${weather.high}° L:${weather.low}°", style = MaterialTheme.typography.caption3)
            }
        }
    }
}

@Composable
private fun AgendaCard(agenda: Agenda?, now: Long, onClick: () -> Unit) = Platter(onClick = onClick) {
    val context = LocalContext.current
    val next = agenda?.next(now)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(width = 4.dp, height = 34.dp)
                .background(next?.let { Color(it.color) } ?: SystemColors.Red, CircleShape)
        )
        Column(Modifier.padding(start = 9.dp)) {
            Text(
                next?.title ?: if (agenda == null) "Calendar" else "No Upcoming Events",
                style = MaterialTheme.typography.title3, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Detail(
                when {
                    next != null -> dayAndTime(context, next)
                    agenda == null -> "Turn on in the iPhone app"
                    agenda.reminders.isEmpty() -> "Nothing else either"
                    else -> "${agenda.reminders.size} reminder" + if (agenda.reminders.size == 1) "" else "s"
                }
            )
        }
    }
}

/** Today's verse from the Quran, as the iPhone sends it each day. */
@Composable
private fun VerseCard(verse: com.watchbridge.phone.Verse, onClick: () -> Unit) {
    Platter(
        brush = Brush.linearGradient(listOf(Color(0xFF1C3B36), Color(0xFF0F2420))),
        onClick = onClick
    ) {
        Column {
            Text("Today's Verse", style = MaterialTheme.typography.caption1, color = SystemColors.Teal)
            Text(
                verse.english, style = MaterialTheme.typography.body2, maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp)
            )
            Detail(verse.reference)
        }
    }
}

/**
 * A recent call's name, or its number spaced out when there is no name. Some phones copy the
 * number into the name, so a name made of the number's digits counts as no name.
 */
internal fun callLabel(name: String, number: String, format: (String) -> String = ::formatNumber): String {
    val digits = name.filter(Char::isDigit)
    val isNumber = name.isBlank() || (digits.isNotEmpty() && digits == number.filter(Char::isDigit))
    return if (isNumber) format(number.ifBlank { name }) else name
}

private fun formatNumber(number: String): String =
    android.telephony.PhoneNumberUtils.formatNumber(number, java.util.Locale.getDefault().country) ?: number

/** Under the track: who plays it while it plays; otherwise that nothing is playing. */
internal fun mediaDetail(title: String, artist: String, playerName: String, isPlaying: Boolean): String = when {
    title.isEmpty() -> "Not playing"
    !isPlaying -> "Paused"
    else -> artist.ifEmpty { playerName }
}
