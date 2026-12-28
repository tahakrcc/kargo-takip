package tk.kargo;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.Bundle;
import android.webkit.WebView;
import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import org.json.JSONObject;

final class KuryeGps implements LocationListener {
    private final LocationManager konum;
    private final ActivityResultLauncher<String[]> izin;
    private final ComponentActivity ekran;
    private final WebView panel;
    private boolean acik;
    private boolean izinBekliyor;

    KuryeGps(ComponentActivity ekran, WebView panel) {
        this.ekran = ekran;
        this.panel = panel;
        konum = ekran.getSystemService(LocationManager.class);
        izin = ekran.registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), sonuc -> {
            if (!izinBekliyor) return;
            izinBekliyor = false;
            if (Boolean.TRUE.equals(sonuc.get(Manifest.permission.ACCESS_FINE_LOCATION))) basla();
            else hata("Hassas konum izni verilmedi.");
        });
    }

    void paylas(boolean secim) {
        dur();
        if (!secim) return;
        if (ekran.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
            basla();
        else {
            izinBekliyor = true;
            izin.launch(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION});
        }
    }

    private void basla() {
        try {
            if (!konum.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                hata("Cihazda GPS kapalı.");
                return;
            }
            acik = true;
            konum.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000, 0, this);
        } catch (SecurityException | IllegalArgumentException e) {
            hata("GPS başlatılamadı.");
        }
    }

    void dur() {
        izinBekliyor = false;
        if (acik) konum.removeUpdates(this);
        acik = false;
    }

    void kapat() {
        if (acik || izinBekliyor) hata("Konum paylaşımı durdu.");
    }

    private void hata(String mesaj) {
        dur();
        panel.evaluateJavascript("gpsHata(" + JSONObject.quote(mesaj) + ")", null);
    }

    @Override public void onLocationChanged(Location yer) {
        if (!acik || !yer.hasAccuracy()) return;
        panel.evaluateJavascript("gpsOlcum(" + yer.getLatitude() + "," + yer.getLongitude()
            + "," + yer.getAccuracy() + "," + yer.getTime() + ")", null);
    }
    @Override public void onProviderDisabled(String ad) { kapat(); }
    @Override public void onProviderEnabled(String ad) {}
    @Override public void onStatusChanged(String ad, int durum, Bundle ek) {}
}
