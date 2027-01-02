package com.anhnoi;
import android.content.Context;
import android.graphics.*;
import android.view.View;

// Một phím của bàn phím chỉnh vị trí: dir 0 lên, 1 phải, 2 xuống, 3 trái, -1 phím giữa (hiện tên)
public class PadKey extends View {
    final int dir;
    String label = "";
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();
    public PadKey(Context c, int dir) { super(c); this.dir = dir; }
    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), lip = Math.max(3f, h * 0.06f);
        boolean down = isPressed();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFC8C8C8);
        r.set(0, lip, w, h);
        c.drawRoundRect(r, h * 0.12f, h * 0.12f, p);
        float top = down ? lip : 0, bottom = down ? h : h - lip;
        p.setColor(down ? 0xFFDADADA : 0xFFEEEEEE);
        r.set(0, top, w, bottom);
        c.drawRoundRect(r, h * 0.12f, h * 0.12f, p);
        float cx = w / 2, cy = (top + bottom) / 2;
        p.setColor(0xFF222222);
        if (dir < 0) {
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(h * 0.26f);
            p.setTypeface(Typeface.DEFAULT_BOLD);
            c.drawText(label, cx, cy - (p.ascent() + p.descent()) / 2, p);
            return;
        }
        float s = Math.min(w, h) * 0.26f;
        path.reset();
        path.moveTo(cx, cy - s);
        path.lineTo(cx - s * 0.85f, cy - s * 0.05f);
        path.lineTo(cx + s * 0.85f, cy - s * 0.05f);
        path.close();
        path.addRect(cx - s * 0.22f, cy - s * 0.05f, cx + s * 0.22f, cy + s, Path.Direction.CW);
        c.save();
        c.rotate(dir * 90f, cx, cy);
        c.drawPath(path, p);
        c.restore();
    }
}
