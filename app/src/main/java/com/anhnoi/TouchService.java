package com.anhnoi;
import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

// Chỉ dùng để cửa sổ ảnh được chạm xuyên mà không bị mờ trên Android 12+
public class TouchService extends AccessibilityService {
    static TouchService instance;
    @Override protected void onServiceConnected() {
        instance = this;
        if (OverlayService.instance != null) OverlayService.instance.refresh();
    }
    @Override public boolean onUnbind(Intent i) {
        instance = null;
        if (OverlayService.instance != null) OverlayService.instance.refresh();
        return false;
    }
    static String current;
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null || e.getClassName() == null) return;
        String pkg = e.getPackageName().toString();
        try {
            // Chỉ tính màn hình ứng dụng, bỏ qua bàn phím và hộp thoại hệ thống
            getPackageManager().getActivityInfo(
                    new android.content.ComponentName(pkg, e.getClassName().toString()), 0);
        } catch (android.content.pm.PackageManager.NameNotFoundException x) { return; }
        current = pkg;
        if (OverlayService.instance != null) OverlayService.instance.refresh();
    }
    @Override public void onInterrupt() {}
}
