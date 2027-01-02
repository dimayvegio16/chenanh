package com.anhnoi;
import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.view.accessibility.AccessibilityEvent;
import java.util.*;

// Chạm xuyên ảnh không bị mờ (Android 12+) và nhận biết ứng dụng đang mở
public class TouchService extends AccessibilityService {
    static TouchService instance;
    static String current;
    private final Map<String, Boolean> cache = new HashMap<>();
    private Set<String> ime, homes;

    @Override protected void onServiceConnected() {
        instance = this;
        cache.clear(); ime = null; homes = null;
        if (OverlayService.instance != null) OverlayService.instance.refresh();
        else if (getSharedPreferences("p", 0).getBoolean("on", false)
                && android.provider.Settings.canDrawOverlays(this)) {
            // Bị diệt trong đa nhiệm hoặc vừa khởi động máy: dựng lại ảnh nổi
            try { MainActivity.start(this); } catch (Exception e) { /* ROM chặn */ }
        }
    }
    @Override public boolean onUnbind(Intent i) {
        instance = null;
        current = null;
        if (OverlayService.instance != null) OverlayService.instance.refresh();
        return false;
    }
    private Set<String> imes() {
        if (ime == null) {
            ime = new HashSet<>();
            android.view.inputmethod.InputMethodManager m = (android.view.inputmethod.InputMethodManager)
                    getSystemService(INPUT_METHOD_SERVICE);
            for (android.view.inputmethod.InputMethodInfo i : m.getEnabledInputMethodList())
                ime.add(i.getPackageName());
        }
        return ime;
    }
    private Set<String> homes() {
        if (homes == null) {
            homes = new HashSet<>();
            for (ResolveInfo ri : getPackageManager().queryIntentActivities(
                    new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0))
                homes.add(ri.activityInfo.packageName);
        }
        return homes;
    }
    // Ứng dụng thật (kể cả màn hình chính), không tính bàn phím và thanh hệ thống
    private boolean isApp(String pkg, String cls) {
        if (pkg.equals("com.android.systemui")) return false;
        if (pkg.equals(getPackageName())) return MainActivity.class.getName().equals(cls);
        if (imes().contains(pkg)) return false;
        Boolean c = cache.get(pkg);
        if (c == null) {
            c = getPackageManager().getLaunchIntentForPackage(pkg) != null || homes().contains(pkg);
            cache.put(pkg, c);
        }
        if (c) return true;
        if (cls != null) {
            try { getPackageManager().getActivityInfo(new ComponentName(pkg, cls), 0); return true; }
            catch (PackageManager.NameNotFoundException x) { /* không phải màn hình ứng dụng */ }
        }
        return false;
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getPackageName() == null) return;
        String pkg = e.getPackageName().toString();
        String cls = e.getClassName() == null ? null : e.getClassName().toString();
        if (pkg.equals(current) || !isApp(pkg, cls)) return;
        current = pkg;
        if (OverlayService.instance != null) OverlayService.instance.refresh();
    }
    @Override public void onInterrupt() {}
}
