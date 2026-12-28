package tk.kargo;

import com.journeyapps.barcodescanner.ScanOptions;
import com.journeyapps.barcodescanner.ScanContract;
import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import android.os.Bundle;
import android.webkit.*;
import android.widget.FrameLayout;
import android.graphics.Insets;
import android.view.WindowInsets;
import org.json.JSONObject;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class AnaEkran extends ComponentActivity {
    private final ExecutorService ag = Executors.newSingleThreadExecutor();
    private WebView ekran;
    private KuryeGps gps;
    private final ActivityResultLauncher<ScanOptions> tarama =
        registerForActivityResult(new ScanContract(), sonuc -> {
            String kod = sonuc.getContents();
            ekran.evaluateJavascript("qrOkundu(" + JSONObject.quote(kod == null ? "" : kod) + ")", null);
        });

    @Override protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        ekran = new WebView(this);
        gps = new KuryeGps(this, ekran);
        FrameLayout alan = new FrameLayout(this);
        alan.addView(ekran);
        setContentView(alan);
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0)
            WebView.setWebContentsDebuggingEnabled(true);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            alan.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime()
                    | WindowInsets.Type.displayCutout());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        ekran.getSettings().setJavaScriptEnabled(true);
        ekran.getSettings().setAllowFileAccess(false);
        ekran.getSettings().setAllowContentAccess(false);
        ekran.getSettings().setUserAgentString(ekran.getSettings().getUserAgentString() + " TKKargo/1.0");
        ekran.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                return true;
            }
        });
        ekran.addJavascriptInterface(new Kopru(), "Android");
        ekran.loadUrl("file:///android_asset/index.html");
    }

    public class Kopru {
        @JavascriptInterface public void konum(boolean acik) {
            runOnUiThread(() -> gps.paylas(acik));
        }

        @JavascriptInterface public int tema() {
            return getPreferences(MODE_PRIVATE).getInt("tema",0);
        }
        @JavascriptInterface public void temaSec(int secim) {
            if (secim>=0 && secim<=2) getPreferences(MODE_PRIVATE).edit().putInt("tema",secim).apply();
        }

        @JavascriptInterface public void tara() {
            runOnUiThread(() -> tarama.launch(new ScanOptions()
                .setCaptureActivity(TaramaEkrani.class)
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setOrientationLocked(false).setBeepEnabled(false)
                .setPrompt("TK Kargo QR kodunu okutun")));
        }

        @JavascriptInterface public void gonder(String ip, String iz, String form) {
            ag.execute(() -> {
                String cevap;
                try {
                    cevap = Baglanti.gonder(ip, iz, form);
                } catch (Exception e) {
                    cevap = "";
                }
                String js = "yanit(" + JSONObject.quote(cevap) + ")";
                runOnUiThread(() -> { if (!isDestroyed()) ekran.evaluateJavascript(js, null); });
            });
        }
    }

    @Override public void onBackPressed() {
        ekran.evaluateJavascript("geri()", sonuc -> {
            if ("false".equals(sonuc)) moveTaskToBack(true);
        });
    }

    @Override protected void onStop() {
        gps.kapat();
        super.onStop();
    }

    @Override protected void onDestroy() {
        ag.shutdownNow();
        ekran.destroy();
        super.onDestroy();
    }
}
