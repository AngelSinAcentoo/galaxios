import AppIntents
import SwiftUI
import WidgetKit

@main
struct GalaxiosWidgets: WidgetBundle {
    var body: some Widget {
        BatteryWidget()
        StepsWidget()
        ReadingsWidget()
        TrainingWidget()
        VerseWidget()
        PrayerWidget()
        if #available(iOS 18.0, *) {
            FindWatchControl()
            WatchDNDControl()
        }
    }
}

struct TrainingEntry: TimelineEntry {
    let date: Date
    let training: TrainingSnapshot?
}

/// The app reloads it after a workout; at midnight the days move along.
struct TrainingProvider: TimelineProvider {
    func placeholder(in context: Context) -> TrainingEntry { TrainingEntry(date: .now, training: .example) }

    func getSnapshot(in context: Context, completion: @escaping (TrainingEntry) -> Void) {
        completion(TrainingEntry(date: .now, training: TrainingSnapshot.load() ?? (context.isPreview ? .example : nil)))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<TrainingEntry>) -> Void) {
        let midnight = Calendar.current.startOfDay(for: .now.addingTimeInterval(86_400))
        let entry = TrainingEntry(date: .now, training: TrainingSnapshot.load())
        completion(Timeline(entries: [entry], policy: .after(midnight)))
    }
}

struct TrainingWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: TrainingSnapshot.widgetKind, provider: TrainingProvider()) { entry in
            TrainingView(training: entry.training, now: entry.date)
                .containerBackground(.background, for: .widget)
        }
        .configurationDisplayName("Training")
        .description("Your workouts of the last seven days.")
        .supportedFamilies([.systemMedium])
    }
}

/// For Control Centre, the Lock Screen and the Action button.
@available(iOS 18.0, *)
struct FindWatchControl: ControlWidget {
    var body: some ControlWidgetConfiguration {
        StaticControlConfiguration(kind: "com.watchbridge.companion.find") {
            ControlWidgetButton(action: FindWatchIntent()) {
                Label("Find My Watch", systemImage: "applewatch.radiowaves.left.and.right")
            }
        }
        .displayName("Find My Watch")
        .description("Plays a sound on your Galaxy Watch.")
    }
}

@available(iOS 18.0, *)
struct WatchDNDControl: ControlWidget {
    struct Provider: ControlValueProvider {
        var previewValue: WatchDND { WatchDND(isOn: false, allowed: true, receivedAt: .now) }

        func currentValue() async throws -> WatchDND {
            try WatchDND.current(WatchDND.load(), watch: WatchSnapshot.load(), at: .now)
        }
    }

    var body: some ControlWidgetConfiguration {
        StaticControlConfiguration(kind: WatchDND.controlKind, provider: Provider()) { report in
            ControlWidgetToggle("Do Not Disturb on Watch", isOn: report.isOn, action: WatchDNDControlIntent()) { on in
                let time = WatchSnapshot.moment(report.receivedAt, .now)
                Label {
                    if on { Text("On · \(time)") } else { Text("Off · \(time)") }
                } icon: {
                    Image(systemName: on ? "moon.fill" : "moon")
                }
            }
        }
        .displayName("Do Not Disturb on Watch")
        .description("Turns Do Not Disturb on your Galaxy Watch on or off.")
    }
}
