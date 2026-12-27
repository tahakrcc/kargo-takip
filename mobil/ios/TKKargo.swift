import UIKit
import WebKit
import CryptoKit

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

    override func viewDidLoad() {
        super.viewDidLoad()
        let ayar = WKWebViewConfiguration()
        ayar.websiteDataStore = .nonPersistent()
        ayar.applicationNameForUserAgent = "TKKargo/1.0"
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
        guard message.frameInfo.isMainFrame, let veri = message.body as? [String: String],
              let ip = veri["ip"], let iz = veri["iz"], let form = veri["form"],
              ip.range(of: "^[0-9.]{7,15}$", options: .regularExpression) != nil,
              let adres = URL(string: "https://\(ip):8787/mobil") else { return }
        let bag = URLSession(configuration: .ephemeral, delegate: Kimlik(ip, iz), delegateQueue: nil)
        var istek = URLRequest(url: adres, timeoutInterval: 9)
        istek.httpMethod = "POST"
        istek.setValue("application/x-www-form-urlencoded", forHTTPHeaderField: "Content-Type")
        istek.httpBody = Data(form.utf8)
        bag.dataTask(with: istek) { data, _, _ in
            let cevap = data.flatMap { String(data: $0, encoding: .utf8) } ?? ""
            DispatchQueue.main.async {
                self.ekran.callAsyncJavaScript("yanit(cevap)", arguments: ["cevap": cevap], in: nil, in: .page, completionHandler: nil)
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
