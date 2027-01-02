package com.anhnoi;
import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.os.IBinder;
import android.view.*;
import android.widget.ImageView;
import android.widget.TextView;
import android.content.SharedPreferences;
import java.io.File;

public class OverlayService extends Service {
    static OverlayService instance;
    private WindowManager wm;
    private ImageView image;
    private TextView giao, bien, giay, hang, han;
    private Bitmap bitmap;
    private View[] views;
    private final String[] keys = {"", "g", "b", "y", "h", "n", "p"};
    private final WindowManager.LayoutParams[] lps = new WindowManager.LayoutParams[7];

    @Override public void onCreate() {
        super.onCreate();
        instance = this;
        Notification.Builder n;
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager.class).createNotificationChannel(
                    new NotificationChannel("o", "Chỉnh Mạng", NotificationManager.IMPORTANCE_LOW));
            n = new Notification.Builder(this, "o");
        } else n = new Notification.Builder(this);
        startForeground(1, n
                .setSmallIcon(statIcon())
                .setContentTitle("Chỉnh Mạng đang chạy")
                .setContentText("Chạm để mở ứng dụng")
                .setOngoing(true)
                .setShowWhen(false)
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, MainActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                .build());
        wm = getSystemService(WindowManager.class);
        image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setOutlineProvider(new ViewOutlineProvider() { // bo góc nhẹ 4px như ảnh mẫu
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), 4);
            }
        });
        image.setClipToOutline(true);
        giao = label("sans-serif-medium", 0xFF202020); // Roboto Medium 500
        giao.setPadding(15, 2, 15, 2); // nền rộng thêm 13px mỗi bên        // Roboto Regular 400, #202020
        bien = label("sans-serif-medium", 0xFF000000); // Roboto Medium 500, #000000
        giay = value(); hang = value(); han = value();
        views = new View[]{image, giao, bien, giay, hang, han, buildPad()};
        for (int i = 0; i < views.length; i++) add(i);
        reload();
        h.post(poll);
    }
    // Máy không có Trợ năng: dò ứng dụng đang mở bằng "Truy cập dữ liệu sử dụng"
    private String usageNow;
    private long lastQuery;
    private final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable poll = new Runnable() {
        public void run() {
            try {
                if ((TouchService.instance == null || TouchService.current == null) && !getSharedPreferences("p", 0)
                        .getStringSet("apps", java.util.Collections.emptySet()).isEmpty()) {
                    android.app.usage.UsageStatsManager u = (android.app.usage.UsageStatsManager)
                            getSystemService(Context.USAGE_STATS_SERVICE);
                    long t = System.currentTimeMillis();
                    android.app.usage.UsageEvents ev = u.queryEvents(
                            lastQuery == 0 ? t - 6 * 3600000L : lastQuery - 1000, t);
                    android.app.usage.UsageEvents.Event e = new android.app.usage.UsageEvents.Event();
                    String last = usageNow;
                    while (ev.hasNextEvent()) {
                        ev.getNextEvent(e);
                        if (e.getEventType() == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND)
                            last = e.getPackageName();
                    }
                    lastQuery = t;
                    if (last != null && !last.equals(usageNow)) { usageNow = last; refresh(); }
                }
            } catch (Exception ignored) {}
            h.postDelayed(this, 400);
        }
    };
    // Roboto Bold 18px, màu #666666 (kiểu số 376 trong ảnh mẫu), không ép in hoa
    private TextView value() {
        TextView t = label("sans-serif", 0xFF666666);
        t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        ((TightText) t).caps = false;
        return t;
    }
    private TextView label(String family, int color) {
        TextView t = new TightText(this);
        t.setTypeface(Typeface.create(family, Typeface.NORMAL));
        t.setTextColor(color);
        t.setBackgroundColor(0xFFFAFAFA);
        t.setPadding(2, 2, 2, 2);
        return t;
    }
    private void add(int i) {
        SharedPreferences p = getSharedPreferences("p", 0);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-2, -2,
                android.os.Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        // Vị trí mặc định (góc trên trái của nền chữ, trên màn 1280x720) trùng chữ gốc:
        // Giáo = tên, Giấy = số 376, Hạn = ngày hết hạn. Đã trừ phần viền của nền chữ.
        int dx = 100, dy = 100 + i * 100;
        float[][] def = {null, {1045, 333}, null, {50, 693}, null, {250, 693}};
        if (i < def.length && def[i] != null) {
            dx = Math.round(realWidth() * def[i][0] / 1280f);
            dy = Math.round(realHeight() * def[i][1] / 720f);
        }
        lp.x = p.getInt(keys[i] + "x", dx);
        lp.y = p.getInt(keys[i] + "y", dy);
        lps[i] = lp;
        if (i == 6) { // bàn phím chỉnh vị trí: nằm giữa màn hình, không kéo thả
            lp.gravity = Gravity.CENTER; lp.x = 0; lp.y = 0;
            try { wm.addView(views[i], lp); } catch (Exception e) { /* chưa có quyền hiển thị */ }
            return;
        }
        views[i].setOnTouchListener(new View.OnTouchListener() {
            float dx, dy;
            public boolean onTouch(View v, MotionEvent e) {
                if (p.getBoolean("lock", false)) return true;
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    dx = lp.x - e.getRawX(); dy = lp.y - e.getRawY();
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    lp.x = (int) (dx + e.getRawX()); lp.y = (int) (dy + e.getRawY());
                    wm.updateViewLayout(v, lp);
                } else if (e.getAction() == MotionEvent.ACTION_UP) {
                    p.edit().putInt(keys[i] + "x", lp.x).putInt(keys[i] + "y", lp.y).apply();
                }
                return true;
            }
        });
        try { wm.addView(views[i], lp); } catch (Exception e) { /* chưa có quyền hiển thị */ }
    }
    void reload() {
        String path = new File(getFilesDir(), "image").getPath();
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 2048) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        bitmap = BitmapFactory.decodeFile(path, o);
        image.setImageBitmap(bitmap);
        refresh();
    }
    private int realHeight() {
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        ((WindowManager) getSystemService(WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(dm);
        return dm.heightPixels;
    }
    private int realWidth() {
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        ((WindowManager) getSystemService(WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(dm);
        return dm.widthPixels;
    }
    // ---- Bàn phím chỉnh vị trí (mờ, giữa màn hình) ----
    private PadKey padCenter;
    private Runnable repeatTask;
    private View buildPad() {
        float d = getResources().getDisplayMetrics().density;
        int key = Math.max(56, Math.round(48 * d)), gap = 6;
        padCenter = new PadKey(this, -1);
        padCenter.setOnClickListener(v -> cycleTarget());
        android.widget.LinearLayout col = new android.widget.LinearLayout(this);
        col.setOrientation(android.widget.LinearLayout.VERTICAL);
        col.setAlpha(0.6f);
        View[][] rows = {
                {new View(this), hold(0, 0, -1), new View(this)},
                {hold(3, -1, 0), padCenter, hold(1, 1, 0)},
                {new View(this), hold(2, 0, 1), new View(this)}};
        for (View[] rw : rows) {
            android.widget.LinearLayout line = new android.widget.LinearLayout(this);
            for (View v : rw) {
                android.widget.LinearLayout.LayoutParams lp =
                        new android.widget.LinearLayout.LayoutParams(key, key);
                lp.setMargins(gap / 2, gap / 2, gap / 2, gap / 2);
                line.addView(v, lp);
            }
            col.addView(line);
        }
        return col;
    }
    private PadKey hold(int dir, final int dx, final int dy) {
        PadKey k = new PadKey(this, dir);
        k.setOnTouchListener((v, e) -> {
            int a = e.getAction();
            if (a == MotionEvent.ACTION_DOWN) {
                v.setPressed(true);
                nudge(dx, dy);
                repeatTask = new Runnable() {
                    public void run() { nudge(dx, dy); h.postDelayed(this, 70); }
                };
                h.postDelayed(repeatTask, 400); // giữ phím thì chạy liên tục
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                v.setPressed(false);
                if (repeatTask != null) h.removeCallbacks(repeatTask);
            }
            return true;
        });
        return k;
    }
    private void nudge(int dx, int dy) {
        SharedPreferences p = getSharedPreferences("p", 0);
        int step = Math.max(1, p.getInt("step", 1));
        int i = p.getInt("padTarget", 0) % 6;
        lps[i].x += dx * step;
        lps[i].y += dy * step;
        try { wm.updateViewLayout(views[i], lps[i]); } catch (Exception e) {}
        p.edit().putInt(keys[i] + "x", lps[i].x).putInt(keys[i] + "y", lps[i].y).apply();
    }
    private void cycleTarget() {
        SharedPreferences p = getSharedPreferences("p", 0);
        int cur = p.getInt("padTarget", 0) % 6;
        for (int k = 1; k <= 6; k++) {
            int i = (cur + k) % 6;
            if (views[i].getVisibility() == View.VISIBLE) { cur = i; break; }
        }
        p.edit().putInt("padTarget", cur).apply();
        updatePadLabel();
    }
    private void updatePadLabel() {
        String[] n = {"Ảnh", "Giáo", "Biển", "Giấy", "Hạng", "Hạn"};
        padCenter.label = n[getSharedPreferences("p", 0).getInt("padTarget", 0) % 6];
        padCenter.invalidate();
    }
    void resetPosition() {
        SharedPreferences p = getSharedPreferences("p", 0);
        lps[0].x = p.getInt("x", 100);
        lps[0].y = p.getInt("y", 100);
    }
    void refresh() {
        SharedPreferences p = getSharedPreferences("p", 0);
        boolean lock = p.getBoolean("lock", false);
        TouchService host = TouchService.instance;
        // Android 12+: chỉ cửa sổ trợ năng mới chạm xuyên được khi ảnh rõ 100%
        boolean through = lock && (android.os.Build.VERSION.SDK_INT < 31 || host != null);
        boolean needA11y = lock && host != null && android.os.Build.VERSION.SDK_INT >= 31;
        int type = needA11y ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                : android.os.Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        if (type != lps[0].type) {
            for (View v : views) try { wm.removeViewImmediate(v); } catch (Exception e) {}
            wm = (needA11y ? host : this).getSystemService(WindowManager.class);
            for (int i = 0; i < views.length; i++) {
                lps[i].type = type;
                lps[i].token = null;
                try { wm.addView(views[i], lps[i]); } catch (Exception e) {}
            }
        }
        TextView[] tv = {giao, bien, giay, hang, han};
        String[] tk = {"giao", "bien", "giay", "hang", "han"};
        int[] px = {18, 28, 18, 18, 18};
        for (int k = 0; k < tv.length; k++) {
            tv[k].setText(p.getString(tk[k], ""));
            tv[k].setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px[k]);
            tv[k].setVisibility(tv[k].length() == 0 ? View.GONE : View.VISIBLE);
        }
        image.setVisibility(bitmap == null ? View.GONE : View.VISIBLE);
        views[6].setVisibility(!lock && p.getBoolean("pad", true) ? View.VISIBLE : View.GONE);
        updatePadLabel();
        image.setImageAlpha(p.getInt("alpha", 100) * 255 / 100);
        if (bitmap != null) {
            lps[0].width = realWidth() * p.getInt("size2", 500) / 1000 + 2; // rộng thêm 2px sang phải
            lps[0].height = lps[0].width * bitmap.getHeight() / bitmap.getWidth() + 2; // dài thêm 2px ở đáy
        }
        java.util.Set<String> apps = p.getStringSet("apps", java.util.Collections.emptySet());
        String now = (host != null && TouchService.current != null) ? TouchService.current : usageNow;
        if (now != null && !apps.isEmpty()
                && !apps.contains(now) && !now.equals(getPackageName()))
            for (View v : views) v.setVisibility(View.GONE);
        for (int i = 0; i < views.length; i++) {
            lps[i].flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    | (through ? WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE : 0);
            try { wm.updateViewLayout(views[i], lps[i]); } catch (Exception e) {}
        }
    }
    private int statIcon() {
        int id = getResources().getIdentifier("ic_stat", "drawable", getPackageName());
        return id != 0 ? id : android.R.drawable.ic_menu_gallery;
    }
    @Override public int onStartCommand(Intent i, int f, int id) {
        return START_STICKY; // hệ thống tự dựng lại nếu bị dừng
    }
    @Override public void onTaskRemoved(Intent rootIntent) {
        // Vuốt tắt trong đa nhiệm: hẹn giờ bật lại nếu người dùng chưa bấm "Tắt ảnh nổi"
        if (getSharedPreferences("p", 0).getBoolean("on", false)) {
            Intent i = new Intent(this, OverlayService.class);
            PendingIntent pi = android.os.Build.VERSION.SDK_INT >= 26
                    ? PendingIntent.getForegroundService(this, 1, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT)
                    : PendingIntent.getService(this, 1, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            getSystemService(AlarmManager.class).set(AlarmManager.ELAPSED_REALTIME,
                    android.os.SystemClock.elapsedRealtime() + 1000, pi);
        }
        super.onTaskRemoved(rootIntent);
    }
    @Override public void onDestroy() {
        instance = null;
        h.removeCallbacksAndMessages(null);
        for (View v : views) try { wm.removeView(v); } catch (Exception e) {}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
