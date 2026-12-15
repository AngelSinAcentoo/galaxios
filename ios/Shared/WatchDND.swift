import AppIntents
import Foundation

/// El reloj envía "state" al conectar y cuando cambia el filtro o el permiso.
struct WatchDND: Codable {
    static let controlKind = "com.watchbridge.companion.dnd"
    let isOn: Bool
    let allowed: Bool
    let receivedAt: Date

    static func decode(_ message: Data, at now: Date) -> Self? {
        struct State: Decodable {
            let dnd: Bool
            let dndAllowed: Bool
        }
        guard let state = try? JSONDecoder().decode(State.self, from: message) else { return nil }
        return Self(isOn: state.dnd, allowed: state.dndAllowed, receivedAt: now)
    }

    enum Failure: Error, CustomLocalizedStringResourceConvertible {
        case denied, unconfirmed

        var localizedStringResource: LocalizedStringResource {
            switch self {
            case .denied: return "Allow Galaxios to change Do Not Disturb on your watch."
            case .unconfirmed: return "Your watch did not confirm Do Not Disturb."
            }
        }
    }

    static func current(_ report: Self?, watch: WatchSnapshot?, at now: Date) throws -> Self {
        // Near means linked: the app marks every drop and every start. Not the snapshot's age, since
        // a watch that is charging and not recording sends no status for hours while still linked.
        guard let watch, watch.disconnectedAt == nil else { throw WatchNotNear() }
        guard let report else { throw Failure.unconfirmed }
        guard report.allowed else { throw Failure.denied }
        return report
    }

    func confirms(_ requested: Bool, after sentAt: Date) throws -> Bool {
        guard allowed else { throw Failure.denied }
        return receivedAt > sentAt && isOn == requested
    }

    private static var file: URL? { Signing.groupContainer?.appending(path: "dnd.json") }

    static func load() -> Self? {
        guard let file, let data = try? Data(contentsOf: file) else { return nil }
        return try? JSONDecoder().decode(Self.self, from: data)
    }

    static func save(_ report: Self?) {
        guard let file else { return }
        try? JSONEncoder().encode(report).write(to: file, options: .atomic)
    }
}
