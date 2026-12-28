import WidgetKit
import SwiftUI
import ActivityKit

struct Ozet: TimelineEntry {
    let date: Date
    let durum: Takip.ContentState?
}

struct Kaynak: TimelineProvider {
    func placeholder(in context: Context) -> Ozet {
        Ozet(date: Date(), durum: .init(sira: 3, dakika: 16, zaman: Date()))
    }
    func getSnapshot(in context: Context, completion: @escaping (Ozet) -> Void) {
        completion(context.isPreview ? placeholder(in: context) : kayit())
    }
    func kayit() -> Ozet {
        let veri = UserDefaults(suiteName: Takip.grup)?.data(forKey: "takip")
        let durum = veri.flatMap { try? JSONDecoder().decode(Takip.ContentState.self, from: $0) }
        return Ozet(date: Date(), durum: durum)
    }
    func getTimeline(in context: Context, completion: @escaping (Timeline<Ozet>) -> Void) {
        completion(Timeline(entries: [kayit()], policy: .never))
    }
}

struct Kart: View {
    let durum: Takip.ContentState?
    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            Label("TK Kargo", systemImage: "shippingbox.fill").font(.headline).foregroundStyle(.orange)
            if let durum {
                Text(durum.baslik).font(.subheadline.bold()).privacySensitive()
                Text(durum.varis).font(.subheadline).privacySensitive()
                Text(durum.zaman, style: .relative).font(.caption2).foregroundStyle(.secondary)
            } else {
                Text("Dağıtımdaki gönderiyi uygulamada açın.").font(.caption)
            }
        }.frame(maxWidth: .infinity, alignment: .leading).minimumScaleFactor(0.75)
    }
}

struct AnaKart: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "Takip", provider: Kaynak()) { bilgi in
            if #available(iOS 17.0, *) {
                Kart(durum: bilgi.durum).containerBackground(.background, for: .widget)
            } else {
                Kart(durum: bilgi.durum).padding()
            }
        }.configurationDisplayName("TK Kargo").description("Son teslimat tahmini").supportedFamilies([.systemSmall,.systemMedium])
    }
}

struct CanliKart: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: Takip.self) { bilgi in
            Kart(durum: bilgi.state).padding().activityBackgroundTint(Color(red: 0.06, green: 0.15, blue: 0.24)).foregroundStyle(.white)
        } dynamicIsland: { bilgi in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) { Label("TK Kargo",systemImage: "shippingbox.fill").foregroundStyle(.orange) }
                DynamicIslandExpandedRegion(.trailing) { Text(bilgi.state.varis) }
                DynamicIslandExpandedRegion(.bottom) { Text(bilgi.isStale ? "Güncellemek için açın" : bilgi.state.baslik).bold() }
            } compactLeading: {
                Image(systemName: "shippingbox.fill").foregroundStyle(.orange)
            } compactTrailing: {
                Text(bilgi.isStale ? "–" : "\(bilgi.state.sira)").monospacedDigit()
            } minimal: {
                Text(bilgi.isStale ? "–" : "\(bilgi.state.sira)").foregroundStyle(.orange)
            }
        }
    }
}

@main
struct KargoWidget: WidgetBundle {
    var body: some Widget {
        AnaKart()
        CanliKart()
    }
}
