import SwiftUI
import WidgetKit

extension View {
    func widgetAccentableIfAvailable() -> some View { widgetAccentable() }
}

/// The Home Screen widget. Kept apart from the widget itself so the app can show it too.
struct SmallBatteryView: View {
    let watch: WatchSnapshot?
    let now: Date

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            BatteryRing(battery: watch?.battery, isCharging: watch?.isCharging ?? false, lineWidth: 6.5)
                .frame(width: 62, height: 62)
                // Faded while the number may be out of date
                .opacity(watch?.isLive(at: now) == false ? 0.45 : 1)
            Spacer(minLength: 8)
            if let battery = watch?.battery {
                Text(battery, format: .percent)
                    .font(.system(.title, design: .rounded, weight: .semibold))
                    .contentTransition(.numericText())
            } else {
                Text("--")
                    .font(.system(.title, design: .rounded, weight: .semibold))
            }
            Text(watch.map { $0.caption(at: now) } ?? "Open Galaxios")
                .font(.footnote)
                .foregroundStyle(.secondary)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
    }
}

extension WatchSnapshot {
    /// iOS reconnects short drops by itself: only a longer one is shown, so the widget doesn't flicker.
    static let disconnectGrace: TimeInterval = 120

    /// Old enough that the number may be wrong, so the widget says when it's from.
    func isStale(at now: Date) -> Bool { now.timeIntervalSince(updatedAt) > 90 * 60 }

    func isAway(at now: Date) -> Bool {
        disconnectedAt.map { now.timeIntervalSince($0) >= Self.disconnectGrace } ?? false
    }

    /// Connected and recent: the numbers can be trusted.
    func isLive(at now: Date) -> Bool { !isAway(at: now) && !isStale(at: now) }

    func caption(at now: Date) -> String {
        if isAway(at: now), let since = disconnectedAt {
            return String(localized: "Disconnected \(Self.moment(since, now))")
        }
        if isStale(at: now) { return String(localized: "Seen \(Self.moment(updatedAt, now))") }
        return isCharging ? String(localized: "Charging") : name
    }

    /// 14:32 today, else 12 Dec.
    static func moment(_ date: Date, _ now: Date) -> String {
        let sameDay = Calendar.current.isDate(date, inSameDayAs: now)
        return date.formatted(sameDay ? .dateTime.hour().minute() : .dateTime.day().month(.abbreviated))
    }
}

/// The medium widget: the battery on the left, what else the watch says on the right.
struct MediumBatteryView: View {
    let watch: WatchSnapshot?
    let now: Date

    var body: some View {
        HStack(alignment: .center, spacing: 16) {
            SmallBatteryView(watch: watch, now: now)
                .frame(width: 110)
            VStack(alignment: .leading, spacing: 6) {
                if let watch {
                    let live = watch.isLive(at: now)
                    row(live ? "checkmark.circle.fill" : "exclamationmark.circle",
                        live ? String(localized: "Connected") : watch.caption(at: now), strong: !live)
                    if watch.isCharging { row("bolt.fill", String(localized: "Charging")) }
                    if let onWrist = watch.isOnWrist {
                        row(onWrist ? "hand.raised.fill" : "hand.raised.slash",
                            onWrist ? String(localized: "On your wrist") : String(localized: "Not on your wrist"))
                    }
                    if watch.isBatterySaverOn { row("leaf.fill", String(localized: "Battery saver on")) }
                    if watch.isRecording { row("heart.fill", String(localized: "Recording health")) }
                } else {
                    row("iphone.radiowaves.left.and.right", String(localized: "Open Galaxios to connect"))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func row(_ symbol: String, _ text: String, strong: Bool = false) -> some View {
        Label {
            Text(text).lineLimit(1).minimumScaleFactor(0.8)
        } icon: {
            Image(systemName: symbol).foregroundStyle(strong ? Color.orange : Color.secondary)
        }
        .font(.footnote.weight(strong ? .semibold : .regular))
    }
}

/// A week of workouts: the total on the left, a bar for each day on the right.
struct TrainingView: View {
    let training: TrainingSnapshot?
    let now: Date

    var body: some View {
        let distances = training?.distances(endingOn: now) ?? Array(repeating: 0, count: 7)
        let longest = max(distances.max() ?? 0, 0.1)
        HStack(alignment: .bottom, spacing: 20) {
            VStack(alignment: .leading, spacing: 2) {
                Label("Last 7 Days", systemImage: "figure.run")
                    .font(.footnote.weight(.semibold)).foregroundStyle(.secondary)
                Spacer(minLength: 4)
                HStack(alignment: .firstTextBaseline, spacing: 3) {
                    Text(distances.reduce(0, +), format: .number.precision(.fractionLength(1)))
                        .font(.system(.largeTitle, design: .rounded, weight: .semibold))
                    Text(training?.unit ?? "km").font(.headline).foregroundStyle(.secondary)
                }
                .lineLimit(1)
                .minimumScaleFactor(0.6)
            }
            .fixedSize(horizontal: true, vertical: false)
            HStack(alignment: .bottom, spacing: 6) {
                ForEach(Array(distances.enumerated()), id: \.offset) { index, distance in
                    VStack(spacing: 5) {
                        GeometryReader { space in
                            VStack {
                                Spacer(minLength: 0)
                                RoundedRectangle(cornerRadius: 4, style: .continuous)
                                    .fill(distance > 0 ? Color.orange : Color.primary.opacity(0.12))
                                    .frame(height: distance > 0 ? max(space.size.height * distance / longest, 6) : 4)
                                    .widgetAccentable()
                            }
                        }
                        Text(letter(index)).font(.caption2.weight(index == 6 ? .bold : .regular))
                            .foregroundStyle(index == 6 ? .primary : .secondary)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .combine)
    }

    private func letter(_ index: Int) -> String {
        let day = Calendar.current.date(byAdding: .day, value: index - 6, to: now) ?? now
        return day.formatted(.dateTime.weekday(.narrow))
    }
}

/// Today's steps on the Home Screen.
struct SmallStepsView: View {
    let steps: Int, goal: Int

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            ProgressRing(progress: Double(steps) / Double(max(goal, 1)), lineWidth: 8) {
                Image(systemName: "figure.walk").font(.title3.weight(.semibold)).foregroundStyle(Color.move)
            }
            .frame(width: 62, height: 62)
            Spacer(minLength: 8)
            Text(steps, format: .number)
                .font(.system(.title, design: .rounded, weight: .semibold))
                .contentTransition(.numericText())
                .lineLimit(1)
                .minimumScaleFactor(0.7)
            Text(steps >= goal ? "Goal reached" : "of \(goal.formatted()) steps")
                .font(.footnote)
                .foregroundStyle(.secondary)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
    }
}
