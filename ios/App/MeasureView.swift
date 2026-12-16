import SwiftUI

/// Samsung's sensors on the watch, started from the iPhone.
struct MeasureView: View {
    @EnvironmentObject private var companion: Companion
    @EnvironmentObject private var link: WatchLink
    @ObservedObject var readings: WatchReadings

    var body: some View {
        List {
            if let problem = readings.problem {
                Section { Label(problem, systemImage: "exclamationmark.triangle.fill").foregroundStyle(.orange) }
            }
            ForEach(WatchReading.Kind.allCases) { kind in
                Section {
                    HStack(alignment: .firstTextBaseline) {
                        VStack(alignment: .leading, spacing: 3) {
                            Label(kind.title, systemImage: kind.symbol)
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(kind.color)
                            if let reading = readings.latest[kind] {
                                Text(reading.headline).font(.title2.weight(.semibold))
                                Text([reading.detail, reading.date.formatted(.relative(presentation: .named))]
                                    .compactMap { $0 }.joined(separator: " · "))
                                    .font(.footnote).foregroundStyle(.secondary)
                            } else {
                                Text("Not measured yet").font(.footnote).foregroundStyle(.secondary)
                            }
                        }
                        Spacer()
                        if readings.asked == kind {
                            ProgressView()
                        } else {
                            Button("Measure") { companion.measure(kind) }
                                .buttonStyle(.bordered)
                                .tint(kind.color)
                                .disabled(!link.canTalk)
                        }
                    }
                } footer: {
                    if readings.asked == kind { Text("On the watch: \(kind.how)") }
                }
            }
            Section {} footer: {
                Text("Measured with Samsung's sensors by Galaxios Health on the watch, and saved to Health, except skin temperature, which Health has no place for. Stress is Galaxios's own estimate from heart rate variability. For fitness, not for medical use.")
            }
        }
        .navigationTitle("Measure")
    }
}

extension WatchReading.Kind {
    var color: Color {
        switch self {
        case .heart: .red
        case .oxygen: .teal
        case .skin: .orange
        case .hrv: .indigo
        case .body: .green
        }
    }
}
