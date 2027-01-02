package com.anhnoi;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.io.*;

public class MainActivity extends Activity {
    private boolean editing;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        showStart();
        if (android.os.Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
    }
    private static final String CODE_HASH = "43245a31bf0c4a0fd509ded3ac6ff9bf8fc8e0171423189e63f3e41f2394f8cd";
    private boolean checkCode(String s) {
        try {
            byte[] d = java.security.MessageDigest.getInstance("SHA-256").digest(s.trim().getBytes("UTF-8"));
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format("%02x", x));
            return b.toString().equals(CODE_HASH);
        } catch (Exception e) { return false; }
    }
    private void showStart() {
        editing = false;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(android.view.Gravity.CENTER);
        root.setPadding(48, 48, 48, 48);
        TextView title = new TextView(this);
        title.setText("Chọn Mạng");
        title.setTextSize(36);
        title.setGravity(android.view.Gravity.CENTER);
        title.setPadding(0, 0, 0, 64);
        root.addView(title);
        final EditText code = new EditText(this);
        code.setHint("Mã kích hoạt");
        code.setTextSize(28);
        code.setGravity(android.view.Gravity.CENTER);
        code.setSingleLine();
        code.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        if (!getSharedPreferences("p", 0).getBoolean("act", false)) root.addView(code);
        button(root, "Chọn mạng", () -> {
            if (getSharedPreferences("p", 0).getBoolean("act", false)) { showEditor(); return; }
            if (checkCode(code.getText().toString())) {
                getSharedPreferences("p", 0).edit().putBoolean("act", true).apply();
                toast("Đã kích hoạt");
                showEditor();
            } else {
                toast("Mã kích hoạt sai");
                code.setText("");
            }
        });
        button(root, "Tắt mạng", () -> {
            getSharedPreferences("p", 0).edit().putBoolean("on", false).apply();
            stopService(new Intent(this, OverlayService.class));
            toast("Đã tắt toàn bộ ảnh và chữ");
        });
        for (int i = 0; i < root.getChildCount(); i++) {
            View v = root.getChildAt(i);
            if (v instanceof Button) { ((Button) v).setTextSize(28); ((Button) v).setMinHeight(200); }
        }
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(root);
        setContentView(sv);
    }
    @Override public void onBackPressed() {
        if (editing) showStart(); else super.onBackPressed();
    }
    private void showEditor() {
        editing = true;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        button(root, "← Quay lại", () -> showStart());
        button(root, "1. Chọn ảnh", () -> chooseImage());
        button(root, "Chọn ứng dụng được hiện", this::chooseApps);
        field(root, "Giáo", "giao");
        field(root, "Biển", "bien");
        field(root, "Giấy", "giay");
        field(root, "Hạng", "hang");
        field(root, "Hạn", "han");
        slider(root, "Kích thước ảnh", "size2", 500, 1000, 50);
        numberField(root, "Bước di chuyển của bàn phím (px)", "step", 1);
        Switch pad = new Switch(this);
        pad.setText("Hiện bàn phím chỉnh vị trí");
        pad.setTextSize(22);
        pad.setMinHeight(120);
        pad.setChecked(getSharedPreferences("p", 0).getBoolean("pad", true));
        pad.setOnCheckedChangeListener((v, on) -> {
            getSharedPreferences("p", 0).edit().putBoolean("pad", on).apply();
            if (OverlayService.instance != null) OverlayService.instance.refresh();
        });
        root.addView(pad);
        slider(root, "Độ rõ", "alpha", 100);
        button(root, "2. Bật ảnh nổi", () -> {
            if (!Settings.canDrawOverlays(this)) {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName())));
                } catch (Exception e) {
                    toast("Hãy cấp quyền 'Hiển thị trên ứng dụng khác' cho Chỉnh Mạng");
                    try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + getPackageName()))); } catch (Exception e2) {}
                }
            } else if (!new File(getFilesDir(), "image").exists()
                    && getSharedPreferences("p", 0).getString("giao", "").isEmpty()
                    && getSharedPreferences("p", 0).getString("bien", "").isEmpty()
                    && getSharedPreferences("p", 0).getString("giay", "").isEmpty()
                    && getSharedPreferences("p", 0).getString("hang", "").isEmpty()
                    && getSharedPreferences("p", 0).getString("han", "").isEmpty()) {
                toast("Hãy chọn ảnh hoặc nhập chữ trước");
            } else {
                getSharedPreferences("p", 0).edit().putBoolean("on", true).apply();
                start(this);
                if (android.os.Build.VERSION.SDK_INT >= 26
                        && !getSystemService(android.app.NotificationManager.class).areNotificationsEnabled()) {
                    toast("Hãy bật thông báo cho Chỉnh Mạng để hiện trên thanh thông báo");
                    try { startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())); } catch (Exception e) {}
                }
                android.os.PowerManager pm = getSystemService(android.os.PowerManager.class);
                if (!pm.isIgnoringBatteryOptimizations(getPackageName())) {
                    try { startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:" + getPackageName()))); }
                    catch (Exception e) { toast("Hãy tắt tối ưu pin cho Ảnh Nổi trong Cài đặt"); }
                }
            }
        });
        button(root, "Tắt ảnh nổi", () -> {
            getSharedPreferences("p", 0).edit().putBoolean("on", false).apply();
            stopService(new Intent(this, OverlayService.class));
        });
        Switch lock = new Switch(this);
        lock.setText("Khoá ảnh (chạm xuyên qua)");
        lock.setTextSize(22);
        lock.setMinHeight(120);
        lock.setChecked(getSharedPreferences("p", 0).getBoolean("lock", false));
        lock.setOnCheckedChangeListener((v, on) -> {
            getSharedPreferences("p", 0).edit().putBoolean("lock", on).apply();
            if (OverlayService.instance != null) OverlayService.instance.refresh();
            if (on && android.os.Build.VERSION.SDK_INT >= 31 && TouchService.instance == null) {
                toast("Bật trợ năng Chỉnh Mạng để chạm xuyên qua ảnh");
                try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
                catch (android.content.ActivityNotFoundException e) { toast("Thiết bị không có mục Trợ năng"); }
            }
        });
        root.addView(lock);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }
    static void start(android.content.Context c) {
        Intent i = new Intent(c, OverlayService.class);
        if (android.os.Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }
    // Đầu màn hình không có Thư viện: tự liệt kê ảnh trong bộ nhớ
    private void listImages() {
        final java.util.List<Uri> uris = new java.util.ArrayList<>();
        final java.util.List<String> names = new java.util.ArrayList<>();
        Uri base = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        try (android.database.Cursor c = getContentResolver().query(base,
                new String[]{android.provider.MediaStore.Images.Media._ID,
                        android.provider.MediaStore.Images.Media.DISPLAY_NAME},
                null, null, android.provider.MediaStore.Images.Media.DATE_ADDED + " DESC")) {
            while (c != null && c.moveToNext() && names.size() < 300) {
                uris.add(android.content.ContentUris.withAppendedId(base, c.getLong(0)));
                names.add(c.getString(1));
            }
        } catch (Exception e) { /* chưa có quyền hoặc không đọc được */ }
        if (names.isEmpty()) { toast("Không tìm thấy ảnh. Hãy chép ảnh vào bộ nhớ máy rồi thử lại"); return; }
        new android.app.AlertDialog.Builder(this).setTitle("Chọn ảnh")
                .setItems(names.toArray(new CharSequence[0]),
                        (d, i) -> onActivityResult(1, RESULT_OK, new Intent().setData(uris.get(i))))
                .show();
    }
    // Ảnh nhét sẵn trong ứng dụng (thư mục assets/anh): chọn là dùng, không cần xin quyền
    private void chooseImage() {
        final java.util.List<String> names = new java.util.ArrayList<>();
        try {
            String[] all = getAssets().list("anh");
            if (all != null) for (String n : all) {
                String l = n.toLowerCase();
                if (l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg") || l.endsWith(".webp"))
                    names.add(n);
            }
        } catch (IOException e) { /* không có thư mục ảnh */ }
        if (names.isEmpty()) { chooseFromStorage(); return; }
        java.util.List<CharSequence> items = new java.util.ArrayList<CharSequence>(names);
        items.add("Chọn từ bộ nhớ máy…");
        new android.app.AlertDialog.Builder(this).setTitle("Chọn ảnh")
                .setItems(items.toArray(new CharSequence[0]), (d, i) -> {
                    if (i < names.size()) copyAsset(names.get(i)); else chooseFromStorage();
                }).show();
    }
    private void copyAsset(String name) {
        try (InputStream in = getAssets().open("anh/" + name);
             OutputStream out = new FileOutputStream(new File(getFilesDir(), "image"))) {
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            toast("Đã chọn ảnh");
            applyPreset();
            if (OverlayService.instance != null) OverlayService.instance.reload();
        } catch (IOException e) { toast("Không đọc được ảnh"); }
    }
    private void chooseFromStorage() {
        String perm = android.os.Build.VERSION.SDK_INT >= 33
                ? "android.permission.READ_MEDIA_IMAGES"
                : "android.permission.READ_EXTERNAL_STORAGE";
        if (checkSelfPermission(perm) == android.content.pm.PackageManager.PERMISSION_GRANTED) pick();
        else requestPermissions(new String[]{perm}, 3);
    }
    // Vị trí và độ rộng ảnh theo ảnh mẫu: góc trên trái (1046,138), rộng 150px trên màn 1280x720
    private void applyPreset() {
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(dm);
        getSharedPreferences("p", 0).edit()
                .putInt("size2", 117)
                .putInt("x", Math.round(dm.widthPixels * 1046f / 1280f))
                .putInt("y", Math.round(dm.heightPixels * 138f / 720f)).apply();
        if (OverlayService.instance != null) OverlayService.instance.resetPosition();
        if (editing) showEditor();
    }
    private void pick() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_PICK,
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI), 1);
        } catch (android.content.ActivityNotFoundException e) {
            try {
                startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 1);
            } catch (android.content.ActivityNotFoundException e2) {
                listImages();
            }
        }
    }
    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        // Bị từ chối vẫn mở trình chọn ảnh của hệ thống
        if (req == 3) pick();
    }
    private void numberField(LinearLayout root, String label, String key, int def) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(20);
        root.addView(t);
        EditText e = new EditText(this);
        e.setTextSize(22);
        e.setSingleLine();
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        e.setText(String.valueOf(getSharedPreferences("p", 0).getInt(key, def)));
        e.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable s) {
                int v = def;
                try { v = Math.max(1, Integer.parseInt(s.toString())); } catch (Exception x) {}
                getSharedPreferences("p", 0).edit().putInt(key, v).apply();
            }
        });
        root.addView(e);
    }
    private void field(LinearLayout root, String label, String key) {
        EditText e = new EditText(this);
        e.setHint(label);
        e.setTextSize(22);
        e.setSingleLine();
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        e.setText(getSharedPreferences("p", 0).getString(key, ""));
        e.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable s) {
                getSharedPreferences("p", 0).edit().putString(key, s.toString()).apply();
                if (OverlayService.instance != null) OverlayService.instance.refresh();
            }
        });
        root.addView(e);
    }
    private void chooseApps() {
        android.content.pm.PackageManager pm = getPackageManager();
        java.util.List<android.content.pm.ResolveInfo> list = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        list.sort((a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));
        java.util.Set<String> apps = new java.util.HashSet<>(getSharedPreferences("p", 0)
                .getStringSet("apps", java.util.Collections.emptySet()));
        CharSequence[] names = new CharSequence[list.size()];
        boolean[] checked = new boolean[list.size()];
        for (int i = 0; i < list.size(); i++) {
            names[i] = list.get(i).loadLabel(pm);
            checked[i] = apps.contains(list.get(i).activityInfo.packageName);
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("Chỉ hiện trên (bỏ trống = mọi nơi)")
                .setMultiChoiceItems(names, checked, (d, i, on) -> {
                    String pkg = list.get(i).activityInfo.packageName;
                    if (on) apps.add(pkg); else apps.remove(pkg);
                })
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Lưu", (d, w) -> {
                    getSharedPreferences("p", 0).edit().putStringSet("apps", apps).apply();
                    if (OverlayService.instance != null) OverlayService.instance.refresh();
                    if (!apps.isEmpty() && TouchService.instance == null) {
                        toast("Bật trợ năng Chỉnh Mạng để dùng tính năng này");
                        try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
                        catch (android.content.ActivityNotFoundException e) {
                            toast("Máy không có Trợ năng: hãy bật 'Truy cập dữ liệu sử dụng' cho Chỉnh Mạng");
                            try { startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); } catch (Exception e2) {}
                        }
                    }
                })
                .show();
    }
    private void button(LinearLayout root, String text, Runnable action) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(22);
        btn.setMinHeight(120);
        btn.setOnClickListener(v -> action.run());
        root.addView(btn);
    }
    private void slider(LinearLayout root, String label, String key, int def) {
        slider(root, label, key, def, 100, 10);
    }
    private void slider(LinearLayout root, String label, String key, int def, int max, int min) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(20);
        root.addView(t);
        SeekBar s = new SeekBar(this);
        s.setMax(max);
        s.setPadding(40, 32, 40, 32);
        s.setProgress(getSharedPreferences("p", 0).getInt(key, def));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean user) {
                getSharedPreferences("p", 0).edit().putInt(key, Math.max(value, min)).apply();
                if (OverlayService.instance != null) OverlayService.instance.refresh();
            }
            public void onStartTrackingTouch(SeekBar bar) {}
            public void onStopTrackingTouch(SeekBar bar) {}
        });
        root.addView(s);
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != 1 || res != RESULT_OK || data == null) return;
        try (InputStream in = getContentResolver().openInputStream(data.getData());
             OutputStream out = new FileOutputStream(new File(getFilesDir(), "image"))) {
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            toast("Đã chọn ảnh");
            applyPreset();
            if (OverlayService.instance != null) OverlayService.instance.reload();
        } catch (IOException e) { toast("Không đọc được ảnh"); }
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
