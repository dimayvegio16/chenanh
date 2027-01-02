package com.anhnoi;
import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

// Chỉ dùng để cửa sổ ảnh được chạm xuyên mà không bị mờ trên Android 12+
public class TouchService extends AccessibilityService {
    static TouchService instance;
    @Override protected void onServiceConnected() {
        instance = this;
        cache.clear();
        ime = null;
        if (OverlayService.instance != null) OverlayService.instance.refresh();
    }
    @Override public boolean onUnbind(Intent i) {
        instance = null;
        if (OverlayService.instance != null) OverlayService.instance.refresh();
        return false;
    }
    static String current;
    private final java.util.Map<String, Boolean> cache = new java.util.HashMap<>();
    private java.util.Set<String> ime;
    // Ứng dụng thật = có biểu tượng mở được, và không phải bàn phím
    private boolean isApp(String pkg) {
        Boolean c = cache.get(pkg);
        if (c != null) return c;
        boolean ok = getPackageManager().getLaunchIntentForPackage(pkg) != null;
        if (ok) {
            if (ime == null) {
                ime = new java.util.HashSet<>();
                android.view.inputmethod.InputMethodManager m = (android.view.inputmethod.InputMethodManager)
                        getSystemService(INPUT_METHOD_SERVICE);
                for (android.view.inputmethod.InputMethodInfo i : m.getEnabledInputMethodList())
                    ime.add(i.getPackageName());
            }
            if (ime.contains(pkg)) ok = false;
        }
        cache.put(pkg, ok);
        return ok;
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null) return;
        String pkg = e.getPackageName().toString();
        // Nhận ngay từ tín hiệu đầu tiên, không đợi tên màn hình của ứng dụng
        if (pkg.equals(current) || !isApp(pkg)) return;
        current = pkg;
        if (OverlayService.instance != null) OverlayService.instance.refresh();
    }
    @Override public void onInterrupt() {}
}
