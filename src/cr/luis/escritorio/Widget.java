package cr.luis.escritorio;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.*;

/** Reloj y calendario de cristal. */
public class Widget extends View {
    static final int RELOJ = 0, CALENDARIO = 1;
    private final int type;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float d;
    private boolean attached;
    private final Locale es = new Locale("es", "CR");

    private final Runnable tick = new Runnable() {
        public void run() {
            invalidate();
            if (attached) postDelayed(this, 1000 - System.currentTimeMillis() % 1000);
        }
    };

    Widget(Context c, int type) { super(c); this.type = type; d = c.getResources().getDisplayMetrics().density; }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); attached = true; post(tick); }
    @Override protected void onDetachedFromWindow() { attached = false; removeCallbacks(tick); super.onDetachedFromWindow(); }

    static void glass(Canvas c, Paint p, float w, float h, float d) {
        RectF r = new RectF(d, d, w - d, h - d);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Tema.p.widget);
        c.drawRoundRect(r, 22 * d, 22 * d, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        p.setColor(0x45FFFFFF);
        c.drawRoundRect(r, 22 * d, 22 * d, p);
    }

    private void text(Canvas c, String s, float x, float y, float size, int color, boolean bold, Paint.Align align) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setTextSize(size * d);
        p.setTextAlign(align);
        p.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        c.drawText(s, x, y, p);
    }

    private void hand(Canvas c, float cx, float cy, double turn, float length, float width, int color) {
        double a = turn * Math.PI * 2 - Math.PI / 2;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width * d);
        p.setColor(color);
        c.drawLine(cx, cy, cx + (float) Math.cos(a) * length, cy + (float) Math.sin(a) * length, p);
    }

    @Override protected void onDraw(Canvas c) {
        // Se dibuja sobre una base de 390 x 170 y se escala al tamaño disponible.
        float k = Math.min(getWidth() / (390 * d), getHeight() / (170 * d));
        glass(c, p, getWidth(), getHeight(), d);
        c.save();
        c.translate((getWidth() - 390 * d * k) / 2, (getHeight() - 170 * d * k) / 2);
        c.scale(k, k);
        if (type == RELOJ) clock(c); else calendar(c);
        c.restore();
    }

    private void clock(Canvas c) {
        Calendar now = Calendar.getInstance();
        boolean h24 = android.text.format.DateFormat.is24HourFormat(getContext());
        text(c, new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", es).format(now.getTime()), 22 * d, 92 * d, 60, Color.WHITE, false, Paint.Align.LEFT);
        text(c, new SimpleDateFormat("EEEE d 'de' MMMM", es).format(now.getTime()), 24 * d, 128 * d, 15, Color.WHITE, true, Paint.Align.LEFT);
        float cx = 308 * d, cy = 85 * d, rad = 62 * d;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x33FFFFFF);
        c.drawCircle(cx, cy, rad, p);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            c.drawCircle(cx + (float) Math.cos(a) * rad * 0.86f, cy + (float) Math.sin(a) * rad * 0.86f, (i % 3 == 0 ? 2.4f : 1.2f) * d, p);
        }
        int s = now.get(Calendar.SECOND), m = now.get(Calendar.MINUTE), hr = now.get(Calendar.HOUR);
        hand(c, cx, cy, (hr + m / 60.0) / 12, rad * 0.45f, 4.5f, Color.WHITE);
        hand(c, cx, cy, (m + s / 60.0) / 60, rad * 0.68f, 3, Color.WHITE);
        hand(c, cx, cy, s / 60.0, rad * 0.74f, 1.2f, Tema.p.acentoClaro);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy, 3.5f * d, p);
    }

    private void calendar(Canvas c) {
        Calendar now = Calendar.getInstance();
        int today = now.get(Calendar.DAY_OF_MONTH);
        text(c, new SimpleDateFormat("d MMMM EEE", es).format(now.getTime()), 20 * d, 28 * d, 14, Color.WHITE, true, Paint.Align.LEFT);
        Calendar first = (Calendar) now.clone();
        first.set(Calendar.DAY_OF_MONTH, 1);
        int offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        int days = now.getActualMaximum(Calendar.DAY_OF_MONTH);
        String[] names = { "L", "K", "M", "J", "V", "S", "D" };
        float cell = 27 * d;
        for (int i = 0; i < 7; i++) text(c, names[i], 29 * d + cell * i, 50 * d, 11, 0xFFE8EBF5, false, Paint.Align.CENTER);
        for (int n = 1; n <= days; n++) {
            int k = offset + n - 1;
            float x = 29 * d + cell * (k % 7), y = (70 + 18.5f * (k / 7)) * d;
            if (n == today) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Tema.p.acento);
                c.drawCircle(x, y - 4 * d, 10 * d, p);
            }
            text(c, String.valueOf(n), x, y, 11, k % 7 > 4 && n != today ? 0xAAFFFFFF : Color.WHITE, n == today, Paint.Align.CENTER);
        }
        text(c, "Abrir calendario", 298 * d, 90 * d, 13, Color.WHITE, true, Paint.Align.CENTER);
        p.setColor(0x33FFFFFF);
        c.drawCircle(354 * d, 138 * d, 17 * d, p);
        text(c, "+", 354 * d, 146 * d, 24, Color.WHITE, false, Paint.Align.CENTER);
    }
}
