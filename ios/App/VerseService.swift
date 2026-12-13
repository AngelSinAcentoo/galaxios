import Foundation

/// A verse from the Quran for each day, in Arabic and English, for the watch. The text comes
/// from AlQuran Cloud (free, without an account), in the Uthmani script and the Saheeh
/// International translation; only which verse is chosen here. One small download a day.
@MainActor
final class VerseService {
    var onUpdate: ((Data) -> Void)?
    private(set) var message = UserDefaults.standard.data(forKey: "verseMessage")
    private var day = UserDefaults.standard.string(forKey: "verseDay")
    private var isLoading = false

    struct Verse: Equatable { var arabic: String, english: String, reference: String }

    /// Verses that stand on their own, one a day in turn.
    nonisolated static let references = [
        "2:152", "2:153", "2:186", "2:201", "2:255", "2:286", "2:45", "2:156", "2:195", "2:261", "2:263",
        "3:8", "3:26", "3:31", "3:92", "3:134", "3:139", "3:159", "3:173", "3:185", "3:191", "3:200",
        "4:28", "4:36", "4:58", "4:110", "5:2", "6:59", "6:160", "6:162", "7:23", "7:31", "7:55", "7:56",
        "7:199", "8:2", "8:46", "9:51", "9:129", "10:57", "10:62", "11:6", "11:88", "11:115", "12:86",
        "12:87", "13:11", "13:28", "14:7", "14:34", "15:49", "16:18", "16:90", "16:97", "16:125",
        "16:128", "17:23", "17:24", "17:36", "17:37", "17:53", "17:80", "17:82", "18:10", "18:46",
        "20:25", "20:46", "20:114", "21:35", "21:87", "22:77", "23:1", "23:118", "24:35", "25:63",
        "25:74", "26:80", "27:62", "28:24", "28:77", "29:2", "29:45", "29:69", "30:21", "30:60", "31:14",
        "31:17", "31:18", "31:19", "32:16", "33:3", "33:21", "33:41", "33:70", "35:15", "36:58", "38:29",
        "39:9", "39:10", "39:36", "39:53", "40:44", "40:60", "41:30", "41:34", "42:19", "42:43", "47:7",
        "49:6", "49:10", "49:12", "49:13", "50:16", "50:18", "51:56", "52:48", "53:39", "54:17", "55:13",
        "55:27", "55:60", "57:22", "57:23", "58:11", "59:18", "61:2", "62:10", "63:9", "64:11", "64:16",
        "65:3", "65:7", "67:2", "67:14", "70:5", "71:10", "84:6", "87:14", "89:27", "91:9", "93:3",
        "93:4", "93:5", "94:5", "94:6", "94:7", "94:8", "95:4", "96:1", "97:3", "99:7", "110:3", "112:1"
    ]

    nonisolated static func reference(for date: Date) -> String {
        let number = Calendar.current.ordinality(of: .day, in: .era, for: date) ?? 0
        return references[number % references.count]
    }

    /// Once a day; the rest of the day the saved one is sent again.
    func refresh() async {
        let today = Self.dayKey(.now)
        guard today != day, !isLoading else { return }
        isLoading = true
        defer { isLoading = false }
        let reference = Self.reference(for: .now)
        guard let url = URL(string: "https://api.alquran.cloud/v1/ayah/\(reference)/editions/quran-uthmani,en.sahih"),
              let response = try? await URLSession.shared.data(from: url),
              let verse = Self.parse(response.0) else { return }
        let new = Message.json("verse", ["ar": verse.arabic, "en": verse.english, "ref": verse.reference, "day": today])
        message = new
        day = today
        UserDefaults.standard.set(new, forKey: "verseMessage")
        UserDefaults.standard.set(today, forKey: "verseDay")
        onUpdate?(new)
    }

    nonisolated static func parse(_ data: Data) -> Verse? {
        guard let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              let editions = json["data"] as? [[String: Any]] else { return nil }
        func text(_ edition: String) -> String? {
            editions.first { ($0["edition"] as? [String: Any])?["identifier"] as? String == edition }?["text"] as? String
        }
        guard let arabic = text("quran-uthmani"), let english = text("en.sahih"),
              let first = editions.first, let surah = first["surah"] as? [String: Any],
              let name = surah["englishName"] as? String, let number = surah["number"] as? Int,
              let ayah = first["numberInSurah"] as? Int else { return nil }
        return Verse(arabic: arabic, english: english, reference: "\(name) \(number):\(ayah)")
    }

    private static func dayKey(_ date: Date) -> String {
        let parts = Calendar.current.dateComponents([.year, .month, .day], from: date)
        return String(format: "%04d-%02d-%02d", parts.year ?? 0, parts.month ?? 0, parts.day ?? 0)
    }
}
