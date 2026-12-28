import UIKit
import WebKit
import CryptoKit
import CoreLocation
import VisionKit
import AVFoundation

@main
class Uygulama: UIResponder, UIApplicationDelegate {
    var window: UIWindow?
    func application(_ application: UIApplication,
                     didFinishLaunchingWithOptions options: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        let pencere = UIWindow(frame: UIScreen.main.bounds)
        pencere.rootViewController = AnaEkran()
        pencere.makeKeyAndVisible()
        window = pencere
        return true
    }
}

final class AnaEkran: UIViewController, WKScriptMessageHandler, WKNavigationDelegate {
    private var ekran: WKWebView!
    private let gps = CLLocationManager()
    private var paylasim = false

    override func viewDidLoad() {
        super.viewDidLoad()
        gps.delegate = self
        gps.desiredAccuracy = kCLLocationAccuracyBest
        NotificationCenter.default.addObserver(self, selector: #selector(arkaPlan),
            name: UIApplication.didEnterBackgroundNotification, object: nil)
        let ayar = WKWebViewConfiguration()
        ayar.websiteDataStore = .nonPersistent()
        ayar.applicationNameForUserAgent = "TKKargo/1.0"
        let tema = UserDefaults.standard.integer(forKey: "tema")
        ayar.userContentController.addUserScript(WKUserScript(source: "window.kargoTema=\(tema)", injectionTime: .atDocumentStart, forMainFrameOnly: true))
        ayar.userContentController.add(self, name: "telefon")
        ekran = WKWebView(frame: .zero, configuration: ayar)
        ekran.navigationDelegate = self
        ekran.translatesAutoresizingMaskIntoConstraints = false
        view.backgroundColor = .white
        view.addSubview(ekran)
        let alan = view.safeAreaLayoutGuide
        NSLayoutConstraint.activate([
            ekran.topAnchor.constraint(equalTo: alan.topAnchor),
            ekran.bottomAnchor.constraint(equalTo: alan.bottomAnchor),
            ekran.leadingAnchor.constraint(equalTo: alan.leadingAnchor),
            ekran.trailingAnchor.constraint(equalTo: alan.trailingAnchor)
        ])
        let sayfa = Bundle.main.url(forResource: "index", withExtension: "html")!
        ekran.loadFileURL(sayfa, allowingReadAccessTo: sayfa.deletingLastPathComponent())
    }

    func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction,
                 decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        decisionHandler(action.request.url?.isFileURL == true ? .allow : .cancel)
    }

    func userContentController(_ controller: WKUserContentController, didReceive message: WKScriptMessage) {
        guard message.frameInfo.isMainFrame, let veri = message.body as? [String: String] else { return }
        if veri["islem"] == "izle" {
            if #available(iOS 16.2, *) { Task { await TelefonDestegi.izle(veri) } }
            return
        }
        if veri["islem"] == "unut" {
            if TelefonDestegi.kaydet("giris", veri: nil) {
                ekran.evaluateJavaScript("bildir('Kayıtlı giriş silindi.')")
            }
            return
        }
        if veri["islem"] == "biyometri" {
            DispatchQueue.global(qos: .userInitiated).async {
                let kayit = TelefonDestegi.oku("giris")
                DispatchQueue.main.async {
                    guard let kayit, let ip = kayit["ip"], let iz = kayit["iz"] else {
                        self.ekran.evaluateJavaScript("yanit(''); bildir('Kayıt bulunamadı veya kimlik doğrulanamadı.')")
                        return
                    }
                    self.ekran.callAsyncJavaScript("baglantiKur(adres, parmak)", arguments: ["adres":ip,"parmak":iz], in: nil, in: .page, completionHandler: nil)
                    self.gonder(kayit)
                }
            }
            return
        }
        if veri["islem"] == "kuyruk", let ad = veri["ad"], let liste = veri["liste"] {
            let kayit = liste == "[]" ? nil : ["ad":ad,"liste":liste]
            _ = TelefonDestegi.kaydet("kuyruk-"+ad, veri: kayit)
            return
        }
        if veri["islem"] == "tema", let secim = Int(veri["secim"] ?? ""), (0...2).contains(secim) {
            UserDefaults.standard.set(secim, forKey: "tema")
            return
        }
        if veri["islem"] == "gps" {
            paylasim = veri["durum"] == "ac"
            if paylasim && gps.authorizationStatus == .notDetermined { gps.requestWhenInUseAuthorization() }
            else { locationManagerDidChangeAuthorization(gps) }
            return
        }
        if veri["islem"] == "tara" {
            tara()
            return
        }
        gonder(veri)
    }

    private func gonder(_ veri: [String:String]) {
        guard let ip = veri["ip"], let iz = veri["iz"], let form = veri["form"] else { return }
        let bulut = ip.range(of: "^[a-z0-9-]{1,63}\\.trycloudflare\\.com$", options: .regularExpression) != nil
        let yol = bulut ? "/mobil" : ":8787/mobil"
        guard bulut || ip.range(of: "^[0-9.]{7,15}$", options: .regularExpression) != nil,
              let adres = URL(string: "https://\(ip)\(yol)") else { return }
        let bag = URLSession(configuration: .ephemeral, delegate: Kimlik(ip, iz), delegateQueue: nil)
        var istek = URLRequest(url: adres, timeoutInterval: bulut ? 90 : 9)
        istek.httpMethod = "POST"
        istek.setValue("application/x-www-form-urlencoded", forHTTPHeaderField: "Content-Type")
        istek.httpBody = Data(form.utf8)
        bag.dataTask(with: istek) { data, _, _ in
            var cevap = data.flatMap { String(data: $0, encoding: .utf8) } ?? ""
            if let data, var panel = (try? JSONSerialization.jsonObject(with: data)) as? [String:Any], panel["oturum"] != nil {
                if veri["kaydet"] == "evet" && !TelefonDestegi.kaydet("giris",veri:["ip":ip,"iz":iz,"form":form]) {
                    panel["uyari"] = "Biyometrik giriş kaydedilemedi."
                }
                if let ad = panel["kuyrukAd"] as? String, let kayit = TelefonDestegi.oku("kuyruk-"+ad), kayit["ad"] == ad {
                    panel["bekleyenler"] = kayit["liste"]
                }
                if let json = try? JSONSerialization.data(withJSONObject: panel) {
                    cevap = String(decoding: json, as: UTF8.self)
                }
            }
            let sonuc = cevap
            DispatchQueue.main.async {
                self.ekran.callAsyncJavaScript("yanit(cevap)", arguments: ["cevap": sonuc], in: nil, in: .page, completionHandler: nil)
            }
        }.resume()
        bag.finishTasksAndInvalidate()
    }
}

final class Kimlik: NSObject, URLSessionTaskDelegate {
    let ip: String
    let iz: String
    init(_ ip: String, _ iz: String) { self.ip = ip; self.iz = iz }

    func urlSession(_ session: URLSession, didReceive challenge: URLAuthenticationChallenge,
                    completionHandler: @escaping (URLSession.AuthChallengeDisposition, URLCredential?) -> Void) {
        if ip.range(of: "^[a-z0-9-]{1,63}\\.trycloudflare\\.com$", options: .regularExpression) != nil {
            completionHandler(.performDefaultHandling, nil)
            return
        }
        let alan = challenge.protectionSpace
        if alan.host == ip, alan.authenticationMethod == NSURLAuthenticationMethodServerTrust,
           let guven = alan.serverTrust, let zincir = SecTrustCopyCertificateChain(guven) as? [SecCertificate],
           let belge = zincir.first {
            let ozet = SHA256.hash(data: SecCertificateCopyData(belge) as Data)
            if ozet.prefix(8).map({ String(format: "%02x", $0) }).joined() == iz {
                completionHandler(.useCredential, URLCredential(trust: guven))
                return
            }
        }
        completionHandler(.cancelAuthenticationChallenge, nil)
    }

    func urlSession(_ session: URLSession, task: URLSessionTask,
                    willPerformHTTPRedirection response: HTTPURLResponse, newRequest request: URLRequest,
                    completionHandler: @escaping (URLRequest?) -> Void) {
        completionHandler(nil)
    }
}

extension AnaEkran: DataScannerViewControllerDelegate {
    private func okundu(_ metin: String) {
        ekran.callAsyncJavaScript("qrOkundu(kod)", arguments: ["kod": metin],
                                  in: nil, in: .page, completionHandler: nil)
    }

    func tara() {
        guard DataScannerViewController.isSupported else { okundu(""); return }
        AVCaptureDevice.requestAccess(for: .video) { izin in
            DispatchQueue.main.async {
                guard izin && DataScannerViewController.isAvailable else { self.okundu(""); return }
                let kamera = DataScannerViewController(recognizedDataTypes: [.barcode(symbologies: [.qr])])
                kamera.delegate = self
                kamera.navigationItem.title = "TK Kargo QR kodunu okutun"
                kamera.navigationItem.leftBarButtonItem = UIBarButtonItem(systemItem: .cancel,
                    primaryAction: UIAction { _ in self.dismiss(animated: true) })
                self.present(UINavigationController(rootViewController: kamera), animated: true) {
                    let cizgi = UIView()
                    cizgi.isUserInteractionEnabled = false
                    cizgi.backgroundColor = .systemOrange
                    let alan = kamera.overlayContainerView
                    cizgi.frame = CGRect(x: alan.bounds.width * 0.12, y: alan.bounds.height * 0.32,
                                         width: alan.bounds.width * 0.76, height: 3)
                    alan.addSubview(cizgi)
                    if !UIAccessibility.isReduceMotionEnabled {
                        UIView.animate(withDuration: 1.4, delay: 0, options: [.autoreverse, .repeat]) {
                            cizgi.transform = CGAffineTransform(translationX: 0, y: alan.bounds.height * 0.36)
                        }
                    }
                    do { try kamera.startScanning() }
                    catch { self.dismiss(animated: true); self.okundu("") }
                }
            }
        }
    }

    func dataScanner(_ kamera: DataScannerViewController, didAdd eklenen: [RecognizedItem],
                     allItems: [RecognizedItem]) {
        for item in eklenen {
            if case .barcode(let kod) = item, let veri = kod.payloadStringValue {
                kamera.stopScanning()
                dismiss(animated: true) { self.okundu(veri) }
                return
            }
        }
    }
}

extension AnaEkran: CLLocationManagerDelegate {
    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        guard paylasim else { gps.stopUpdatingLocation(); return }
        switch manager.authorizationStatus {
        case .authorizedWhenInUse, .authorizedAlways: gps.startUpdatingLocation()
        case .denied, .restricted: konumuDurdur("Konum izni verilmedi.")
        default: break
        }
    }

    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard paylasim, let yer = locations.last, yer.horizontalAccuracy >= 0 else { return }
        let bilgi = ["enlem": yer.coordinate.latitude, "boylam": yer.coordinate.longitude,
                     "hata": yer.horizontalAccuracy, "zaman": floor(yer.timestamp.timeIntervalSince1970 * 1000)]
        ekran.callAsyncJavaScript("gpsOlcum(enlem,boylam,hata,zaman)", arguments: bilgi,
                                 in: nil, in: .page, completionHandler: nil)
    }

    func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        if (error as? CLError)?.code != .locationUnknown { konumuDurdur("GPS konumu alınamadı.") }
    }

    @objc private func arkaPlan() { konumuDurdur("Konum paylaşımı durdu.") }

    private func konumuDurdur(_ mesaj: String) {
        guard paylasim else { return }
        gps.stopUpdatingLocation()
        paylasim = false
        ekran.callAsyncJavaScript("gpsHata(mesaj)", arguments: ["mesaj": mesaj],
                                 in: nil, in: .page, completionHandler: nil)
    }
}
