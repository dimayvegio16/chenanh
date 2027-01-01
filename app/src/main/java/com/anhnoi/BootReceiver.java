package com.anhnoi;
import android.content.*;
import android.provider.Settings;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (c.getSharedPreferences("p", 0).getBoolean("on", false) && Settings.canDrawOverlays(c)) {
            try { MainActivity.start(c); } catch (Exception e) { /* ROM chặn khởi động nền */ }
        }
    }
}
