package tk.kargo;

import android.os.Bundle;
import android.view.*;
import android.widget.FrameLayout;
import android.animation.ObjectAnimator;
import com.journeyapps.barcodescanner.CaptureActivity;

public class TaramaEkrani extends CaptureActivity {
    private ObjectAnimator hareket;

    @Override protected void onCreate(Bundle durum) {
        super.onCreate(durum);
        View cizgi=new View(this);
        cizgi.setBackgroundColor(0xffff964e);
        var alan=getResources().getDisplayMetrics();
        addContentView(cizgi,new FrameLayout.LayoutParams((int)(alan.widthPixels*.7), (int)(3*alan.density),Gravity.CENTER));
        float mesafe=alan.heightPixels*.14f;
        hareket=ObjectAnimator.ofFloat(cizgi,"translationY",-mesafe,mesafe);
        hareket.setDuration(1350);
        hareket.setRepeatCount(ObjectAnimator.INFINITE);
        hareket.setRepeatMode(ObjectAnimator.REVERSE);
        hareket.start();
    }

    @Override protected void onDestroy() {
        if(hareket!=null)hareket.cancel();
        super.onDestroy();
    }
}
