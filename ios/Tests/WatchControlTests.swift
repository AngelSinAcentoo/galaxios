import AppIntents
import XCTest
@testable import Galaxios

final class WatchControlTests: XCTestCase {
    private let now = Date(timeIntervalSince1970: 1_800_000_000)

    @MainActor
    func testFindWatchReportsAnUnreachableWatch() async throws {
        let original = WatchActions.findWatch
        defer { WatchActions.findWatch = original }
        WatchActions.findWatch = { _ in false }
        do {
            _ = try await FindWatchIntent().perform()
            XCTFail("Buscar reloj debe avisar cuando no hay enlace")
        } catch is WatchNotNear {}
    }

    @MainActor
    func testControlDoesNotFallBackToTheDeferredAction() async throws {
        guard #available(iOS 18.0, *) else { throw XCTSkip("Requiere iOS 18") }
        let original = WatchActions.setDoNotDisturbWhenNear
        let deferred = WatchActions.setDoNotDisturb
        defer {
            WatchActions.setDoNotDisturbWhenNear = original
            WatchActions.setDoNotDisturb = deferred
        }
        WatchActions.setDoNotDisturb = { _ in XCTFail("No debe quedar una orden pendiente") }
        WatchActions.setDoNotDisturbWhenNear = nil
        var intent = WatchDNDControlIntent()
        intent.value = false
        do {
            _ = try await intent.perform()
            XCTFail("Falta el enlace con la app")
        } catch is WatchNotNear {}
        WatchActions.setDoNotDisturbWhenNear = { _ in throw WatchDND.Failure.unconfirmed }
        do {
            _ = try await intent.perform()
            XCTFail("El reloj no confirmó el cambio")
        } catch WatchDND.Failure.unconfirmed {}
    }

    func testOnlyBooleanReportsProvideAValue() throws {
        for on in [true, false] {
            let message = Message.json("state", ["dnd": on, "dndAllowed": true])
            let report = try XCTUnwrap(WatchDND.decode(message, at: now))
            let data = try JSONEncoder().encode(report)
            let saved = try JSONDecoder().decode(WatchDND.self, from: data)
            XCTAssertEqual(saved.isOn, on)
            XCTAssertEqual(saved.receivedAt, now)
        }
        XCTAssertNil(WatchDND.decode(Message.json("state", ["dndAllowed": true]), at: now))
        XCTAssertNil(WatchDND.decode(Message.json("state", ["dnd": false]), at: now))
        XCTAssertNil(WatchDND.decode(Message.json("state", ["dnd": 1, "dndAllowed": true]), at: now))
    }

    func testMissingOrDisconnectedWatchIsNotOff() throws {
        let off = WatchDND(isOn: false, allowed: true, receivedAt: now)
        var watch = WatchSnapshot(updatedAt: now)
        XCTAssertFalse(try WatchDND.current(off, watch: watch, at: now).isOn)
        XCTAssertThrowsError(try WatchDND.current(nil, watch: watch, at: now))
        XCTAssertThrowsError(try WatchDND.current(off, watch: nil, at: now))
        // Still linked but quiet for hours (charging, not recording): the report still counts
        XCTAssertFalse(try WatchDND.current(off, watch: watch, at: now.addingTimeInterval(7200)).isOn)
        watch.disconnectedAt = now
        XCTAssertThrowsError(try WatchDND.current(off, watch: watch, at: now))
    }

    func testConfirmationRequiresANewMatchingReportWithPermission() throws {
        let before = now.addingTimeInterval(-1)
        let on = WatchDND(isOn: true, allowed: true, receivedAt: now)
        XCTAssertTrue(try on.confirms(true, after: before))
        XCTAssertFalse(try on.confirms(true, after: now))
        XCTAssertFalse(try on.confirms(false, after: before))
        let denied = WatchDND(isOn: true, allowed: false, receivedAt: now)
        XCTAssertThrowsError(try denied.confirms(true, after: before))
        XCTAssertThrowsError(try WatchDND.current(denied, watch: WatchSnapshot(updatedAt: now), at: now))
    }
}
