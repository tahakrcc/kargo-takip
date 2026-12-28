import UIKit
import ActivityKit
import WidgetKit
import LocalAuthentication

enum TelefonDestegi {
    static func hesap(_ ad: String) -> [String: Any] {
        [kSecClass as String: kSecClassGenericPassword,
         kSecAttrService as String: "tk.kargo.mobil",
         kSecAttrAccount as String: ad]
    }

    static func kaydet(_ ad: String, veri: [String:String]?) -> Bool {
        var kayit = hesap(ad)
        guard let veri else { SecItemDelete(kayit as CFDictionary); return true }
        guard let data = try? JSONEncoder().encode(veri) else { return false }
        if ad == "giris" {
            guard LAContext().canEvaluatePolicy(.deviceOwnerAuthenticationWithBiometrics, error: nil),
                  let koruma = SecAccessControlCreateWithFlags(nil, kSecAttrAccessibleWhenPasscodeSetThisDeviceOnly, .biometryCurrentSet, nil)
            else { return false }
            kayit[kSecAttrAccessControl as String] = koruma
        } else {
            kayit[kSecAttrAccessible as String] = kSecAttrAccessibleWhenUnlockedThisDeviceOnly
        }
        kayit[kSecValueData as String] = data
        SecItemDelete(hesap(ad) as CFDictionary)
        return SecItemAdd(kayit as CFDictionary,nil) == errSecSuccess
    }

    static func oku(_ ad: String) -> [String:String]? {
        var sorgu = hesap(ad)
        sorgu[kSecReturnData as String] = true
        var sonuc: CFTypeRef?
        guard SecItemCopyMatching(sorgu as CFDictionary, &sonuc) == errSecSuccess,
              let veri = sonuc as? Data else { return nil }
        return try? JSONDecoder().decode([String:String].self, from: veri)
    }

    @available(iOS 16.2, *)
    @MainActor static func izle(_ veri: [String:String]) async {
        let no = veri["no"] ?? ""
        let depo = UserDefaults(suiteName: Takip.grup)
        for eski in Activity<Takip>.activities where eski.attributes.no != no {
            await eski.end(nil, dismissalPolicy: .immediate)
        }
        guard let sira = Int(veri["sira"] ?? ""), !no.isEmpty else {
            depo?.removeObject(forKey: "takip")
            WidgetCenter.shared.reloadTimelines(ofKind: "Takip")
            return
        }
        let durum = Takip.ContentState(sira: sira, dakika: Int(veri["dk"] ?? ""), zaman: Date())
        depo?.set(try? JSONEncoder().encode(durum),forKey: "takip")
        WidgetCenter.shared.reloadTimelines(ofKind: "Takip")
        let icerik = ActivityContent(state: durum, staleDate: Date().addingTimeInterval(120))
        if let eski = Activity<Takip>.activities.first(where: { $0.attributes.no == no }) {
            await eski.update(icerik)
        } else if ActivityAuthorizationInfo().areActivitiesEnabled {
            _ = try? Activity.request(attributes: Takip(no: no), content: icerik, pushType: nil)
        }
    }
}
