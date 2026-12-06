package cr.luis.escritorio;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Menús y diálogos con el mismo estilo del cajón de apps. */
final class Cristal {
    private final Activity a;
    /** Último punto tocado: los menús aparecen junto a él. */
    int touchX = -1, touchY = -1;

    Cristal(Activity a) { this.a = a; }

    private int dp(int v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }

    private GradientDrawable box(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private Drawable pressable(int base, int lit, int radius) {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[] { android.R.attr.state_pressed }, box(lit, radius));
        s.addState(new int[] { android.R.attr.state_focused }, box(lit, radius));
        s.addState(new int[] { android.R.attr.state_hovered }, box(lit, radius));
        s.addState(new int[] {}, box(base, radius));
        return s;
    }

    private LinearLayout card() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = box(Tema.p.panel, 18);
        g.setStroke(dp(1), 0x40FFFFFF);
        l.setBackground(g);
        l.setPadding(dp(8), dp(8), dp(8), dp(8));
        return l;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
        return t;
    }

    private Dialog dialog(View content, int w, int h, boolean atTouch, float dim) {
        Dialog d = new Dialog(a, android.R.style.Theme_Material_Dialog_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(content, new ViewGroup.LayoutParams(w, h));
        d.setCanceledOnTouchOutside(true);
        Window win = d.getWindow();
        win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        win.getDecorView().setPadding(0, 0, 0, 0);
        if (Settings.canDrawOverlays(a)) win.setType(2038); // por encima de las ventanas abiertas
        WindowManager.LayoutParams p = win.getAttributes();
        p.width = w;
        p.height = h;
        p.dimAmount = dim;
        win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        if (atTouch && touchX >= 0) {
            View screen = a.getWindow().getDecorView();
            content.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int high = Math.min(content.getMeasuredHeight(), screen.getHeight() - dp(24));
            p.height = high;
            p.gravity = Gravity.TOP | Gravity.LEFT;
            win.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
            p.x = Math.max(dp(12), Math.min(touchX + dp(8), screen.getWidth() - w - dp(12)));
            int y = touchY + high + dp(12) > screen.getHeight() ? touchY - high - dp(8) : touchY + dp(8);
            p.y = Math.max(dp(12), Math.min(y, screen.getHeight() - high - dp(12)));
        }
        win.setAttributes(p);
        content.setAlpha(0f); content.setScaleX(0.94f); content.setScaleY(0.94f);
        content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(140);
        d.show();
        return d;
    }

    static final class Op {
        final int glyph; final String label; final Runnable run;
        String detail; boolean danger, checked; int tint;
        Op tint(int c) { tint = c; return this; }
        Op(int glyph, String label, Runnable run) { this.glyph = glyph; this.label = label; this.run = run; }
        Op detail(String s) { detail = s; return this; }
        Op danger() { danger = true; return this; }
        Op checked(boolean b) { checked = b; return this; }
    }

    private View header(String title, Drawable icon) {
        LinearLayout h = new LinearLayout(a);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(dp(10), dp(6), dp(10), dp(10));
        if (icon != null) {
            ImageView i = new ImageView(a);
            i.setImageDrawable(icon);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(30), dp(30));
            p.rightMargin = dp(10);
            h.addView(i, p);
        }
        TextView t = text(title, 15, Color.WHITE, true);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        h.addView(t);
        return h;
    }

    private View divider() {
        View v = new View(a);
        v.setBackgroundColor(0x26FFFFFF);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(1));
        p.setMargins(dp(8), 0, dp(8), dp(4));
        v.setLayoutParams(p);
        return v;
    }

    /** Menú contextual junto al punto tocado. */
    void menu(String title, Drawable icon, List<Op> ops) {
        LinearLayout card = card();
        if (title != null) { card.addView(header(title, icon)); card.addView(divider()); }
        final Dialog[] d = new Dialog[1];
        for (final Op o : ops) {
            if (o.danger) card.addView(divider());
            int color = o.danger ? 0xFFFF9C91 : Color.WHITE;
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), 0, dp(12), 0);
            row.setBackground(pressable(0, 0x2EFFFFFF, 11));
            row.setFocusable(true);
            row.setClickable(true);
            row.addView(new Glifo(a, o.glyph, o.danger ? color : o.tint != 0 ? o.tint : Tema.p.acentoClaro), new LinearLayout.LayoutParams(dp(19), dp(19)));
            TextView t = text(o.label, 14, color, false);
            t.setPadding(dp(14), 0, dp(8), 0);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            if (o.detail != null) row.addView(text(o.detail, 12, Tema.p.tenue, false));
            if (o.checked) row.addView(new Glifo(a, Glifo.LISTO, Tema.p.acentoClaro), new LinearLayout.LayoutParams(dp(18), dp(18)));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { d[0].dismiss(); o.run.run(); }
            });
            card.addView(row, new LinearLayout.LayoutParams(-1, dp(42)));
        }
        ScrollView s = new ScrollView(a);
        s.addView(card);
        d[0] = dialog(s, dp(300), -2, true, 0.18f);
    }

    /** Ventana centrada con título y contenido libre. */
    Dialog sheet(String title, String hint, View content, int w, int h) {
        LinearLayout card = card();
        card.setPadding(dp(14), dp(10), dp(14), dp(14));
        card.addView(header(title, null));
        if (hint != null) {
            TextView t = text(hint, 12, Tema.p.tenue, false);
            t.setPadding(dp(10), 0, dp(10), dp(10));
            card.addView(t);
        }
        card.addView(content, new LinearLayout.LayoutParams(-1, h < 0 ? -2 : 0, h < 0 ? 0 : 1));
        return dialog(card, w, h, false, 0.45f);
    }

    private TextView button(String label, boolean main) {
        TextView t = text(label, 13, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(18), 0, dp(18), 0);
        t.setBackground(main ? pressable(Tema.p.acento, Tema.p.acentoVivo, 12) : pressable(0x22FFFFFF, 0x44FFFFFF, 12));
        t.setClickable(true);
        t.setFocusable(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(36));
        p.leftMargin = dp(8);
        t.setLayoutParams(p);
        return t;
    }

    private void actions(String title, View body, String yes, final Runnable run) {
        LinearLayout content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);
        content.addView(body);
        LinearLayout foot = new LinearLayout(a);
        foot.setGravity(Gravity.RIGHT);
        foot.setPadding(0, dp(16), 0, 0);
        TextView no = button("Cancelar", false), ok = button(yes, true);
        foot.addView(no);
        foot.addView(ok);
        content.addView(foot, new LinearLayout.LayoutParams(-1, -2));
        final Dialog d = sheet(title, null, content, dp(420), -2);
        no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); run.run(); } });
    }

    void confirm(String title, String message, String yes, Runnable run) {
        TextView t = text(message, 14, Tema.p.suave, false);
        t.setPadding(dp(10), 0, dp(10), 0);
        actions(title, t, yes, run);
    }

    interface Texto { void listo(String s); }

    void input(String title, String value, final Texto then) {
        final EditText e = new EditText(a);
        e.setText(value);
        e.setSelectAllOnFocus(true);
        e.setSingleLine(true);
        e.setTextSize(15);
        e.setTextColor(Color.WHITE);
        e.setBackground(box(0x26FFFFFF, 12));
        e.setPadding(dp(14), dp(10), dp(14), dp(10));
        actions(title, e, "Guardar", new Runnable() { public void run() { then.listo(e.getText().toString().trim()); } });
        e.requestFocus();
    }
}
