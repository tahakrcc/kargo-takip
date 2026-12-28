import ActivityKit
import Foundation

@available(iOS 16.1, *)
struct Takip: ActivityAttributes {
    static let grup = "group.tk.kargo.mobil"
    struct ContentState: Codable, Hashable {
        let sira: Int
        let dakika: Int?
        let zaman: Date
        var baslik: String { sira == 0 ? "Sıradaki sizsiniz" : "Önünüzde \(sira) teslimat" }
        var varis: String { dakika.map { $0 == 0 ? "Kapınızda" : "Yaklaşık \($0) dk" } ?? "Beklemede" }
    }
    let no: String
}
