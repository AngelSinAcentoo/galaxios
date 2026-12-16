import Foundation

/// A measurement from Galaxios Health, Samsung's sensors on the watch.
struct WatchReading: Identifiable, Codable, Equatable {
    enum Kind: String, Codable, CaseIterable, Identifiable {
        case heart, oxygen, skin, hrv, body
        var id: String { rawValue }

        var title: String {
            switch self {
            case .heart: "Heart Rate"
            case .oxygen: "Blood Oxygen"
            case .skin: "Skin Temperature"
            case .hrv: "Stress and HRV"
            case .body: "Body Composition"
            }
        }

        var symbol: String {
            switch self {
            case .heart: "heart.fill"
            case .oxygen: "drop.fill"
            case .skin: "thermometer.medium"
            case .hrv: "waveform.path.ecg"
            case .body: "figure.arms.open"
            }
        }

        /// What to do on the watch while it measures.
        var how: String {
            switch self {
            case .heart: "Keep still until it finds your pulse, about 20 seconds."
            case .oxygen: "Rest your arm on a table and keep still for 30 seconds."
            case .skin: "Wear the watch snugly for a few seconds."
            case .hrv: "Sit still and breathe normally. It measures for a minute once it finds your pulse."
            case .body: "Touch the watch's two keys with your middle and ring fingers, arms away from your body."
            }
        }
    }

    let id: String
    let kind: Kind
    let date: Date
    let values: [String: Double]

    init?(_ json: [String: Any]) {
        guard let id = json["id"] as? String, let kind = (json["kind"] as? String).flatMap(Kind.init),
              let at = json["at"] as? Double else { return nil }
        self.id = id
        self.kind = kind
        date = Date(timeIntervalSince1970: at)
        var values: [String: Double] = [:]
        for (key, value) in json where !["t", "id", "kind", "at"].contains(key) {
            if let number = value as? NSNumber { values[key] = number.doubleValue }
        }
        self.values = values
    }

    func value(_ key: String) -> Double? { values[key] }

    /// Galaxios's own estimate, from how much the heartbeat varies at rest. Samsung's stress
    /// score stays inside Samsung Health.
    var stress: String? {
        guard let rmssd = value("rmssd") else { return nil }
        return rmssd >= 40 ? "Low" : rmssd >= 20 ? "Medium" : "High"
    }

    var headline: String {
        switch kind {
        case .heart: "\(Int(value("hr") ?? 0)) bpm"
        case .oxygen: "\(Int(value("spo2") ?? 0))%"
        case .skin: Measurement(value: value("temp") ?? 0, unit: UnitTemperature.celsius)
            .formatted(.measurement(width: .abbreviated, usage: .person, numberFormatStyle: .number.precision(.fractionLength(1))))
        case .hrv: "\(stress ?? "–") stress"
        case .body: (value("fat") ?? 0).formatted(.number.precision(.fractionLength(1))) + "% body fat"
        }
    }

    var detail: String? {
        switch kind {
        case .oxygen: value("hr").map { "\(Int($0)) bpm" }
        case .hrv: value("sdnn").map { "HRV \(Int($0)) ms" + (value("hr").map { ", \(Int($0)) bpm" } ?? "") }
        case .body:
            [value("muscle").map { "muscle " + Self.kilos($0) }, value("water").map { "water \(Int($0)) l" }]
                .compactMap { $0 }.joined(separator: ", ").nilIfEmpty
        default: nil
        }
    }

    private static func kilos(_ value: Double) -> String {
        Measurement(value: value, unit: UnitMass.kilograms)
            .formatted(.measurement(width: .abbreviated, usage: .personWeight, numberFormatStyle: .number.precision(.fractionLength(1))))
    }
}

private extension String {
    var nilIfEmpty: String? { isEmpty ? nil : self }
}

/// The latest reading of each kind, kept on the iPhone.
@MainActor
final class WatchReadings: ObservableObject {
    @Published private(set) var latest: [WatchReading.Kind: WatchReading] = [:]
    /// Asked for on the iPhone, until the watch takes it up.
    @Published var asked: WatchReading.Kind?
    /// Why the watch couldn't, when it couldn't.
    @Published var problem: String?

    private static let key = "watchReadings"

    init() {
        if let data = UserDefaults.standard.data(forKey: Self.key),
           let saved = try? JSONDecoder().decode([WatchReading].self, from: data) {
            latest = Dictionary(saved.map { ($0.kind, $0) }, uniquingKeysWith: { $0.date > $1.date ? $0 : $1 })
        }
    }

    func add(_ reading: WatchReading) {
        if let old = latest[reading.kind], old.date > reading.date { return }
        latest[reading.kind] = reading
        if asked == reading.kind { asked = nil }
        if let data = try? JSONEncoder().encode(Array(latest.values)) {
            UserDefaults.standard.set(data, forKey: Self.key)
        }
    }
}
