package tk.kargo;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.widget.FrameLayout;
import android.graphics.Insets;
import android.view.WindowInsets;
import org.json.JSONObject;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class AnaEkran extends Activity {
    private final ExecutorService ag = Executors.newSingleThreadExecutor();
    private WebView ekran;

    @Override protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        ekran = new WebView(this);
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

    @Override protected void onDestroy() {
        ag.shutdownNow();
        ekran.destroy();
        super.onDestroy();
    }
}
