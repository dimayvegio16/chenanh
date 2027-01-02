package com.anhnoi;
import android.content.Context;
import android.graphics.*;
import android.widget.TextView;

// Ô chữ có nền ôm sát nét chữ, không chừa khoảng trống của phông
public class TightText extends TextView {
    boolean caps = true;
    private final Rect r = new Rect();
    public TightText(Context c) { super(c); }
    private String s() {
        String t = getText().toString();
        return caps ? t.toUpperCase(java.util.Locale.ROOT) : t;
    }
    @Override protected void onMeasure(int w, int h) {
        String t = s();
        getPaint().getTextBounds(t, 0, t.length(), r);
        setMeasuredDimension(r.width() + getPaddingLeft() + getPaddingRight(),
                r.height() + getPaddingTop() + getPaddingBottom());
    }
    @Override protected void onDraw(Canvas c) {
        String t = s();
        Paint p = getPaint();
        p.setColor(getCurrentTextColor());
        p.getTextBounds(t, 0, t.length(), r);
        c.drawText(t, getPaddingLeft() - r.left, getPaddingTop() - r.top, p);
    }
}
