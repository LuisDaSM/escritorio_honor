package cr.luis.escritorio;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.*;
import android.util.DisplayMetrics;
import android.view.*;
import android.view.animation.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.Collator;
import java.util.*;

public class Main extends Activity {
    static class App { String name, id; ComponentName cn; Drawable icon; int kind; }

    private static final int PEDIR_ENLACE = 1, CONFIGURAR = 2, HOST = 0x45534352;

    private final List<App> all = new ArrayList<App>(), shown = new ArrayList<App>();
    private SharedPreferences prefs;
    private LinearLayout docks, pinned, recent;
    private FrameLayout canvas;
    private View resizeHandle, ghost;
    private View recentLine;
    private BaseAdapter adapter;
    private EditText search;
    private Button mode;
    private AppWidgetHost host;
    private AppWidgetManager widgets;
    private FrameLayout layer, root;
    private LinearLayout panel;
    private boolean overlay, open;
    private Dialog folderDialog;
    private Cristal cristal;
    private ImageView flying;
    private Object colorWatch;
    private final ClicDerecho clic = new ClicDerecho();
    private LinearLayout dots;
    private long lastScroll;
    private int cascade = 0;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable box(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private GradientDrawable glass(int radius) {
        GradientDrawable g = box(Tema.p.vidrio, radius);
        g.setStroke(dp(1), 0x45FFFFFF);
        return g;
    }

    private void style(TextView t, int size) {
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        t.setShadowLayer(dp(3), 0, dp(1), 0x90000000);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("escritorio", MODE_PRIVATE);
        widgets = AppWidgetManager.getInstance(this);
        cristal = new Cristal(this);
        Tema.cargar(this);
        colorWatch = Tema.observar(this, new Runnable() { public void run() { checkColor(); } });
        host = new AppWidgetHost(this, HOST);
        transparentBars();

        root = new FrameLayout(this);
        root.setClipChildren(false);
        root.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showMenu(false); }
        });
        // Escritorio libre: iconos y widgets se colocan donde quieras
        canvas = new FrameLayout(this);
        canvas.setClipChildren(false);
        canvas.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                showMenu(false);
                if (resizeHandle != null) drawDesktop();
            }
        });
        canvas.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) { desktopOptions(); return true; }
        });
        ClicDerecho.en(canvas, new Runnable() { public void run() { desktopOptions(); } });
        swipePages();
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-1, -1);
        cl.setMargins(0, statusHeight(), 0, dp(94));
        root.addView(canvas, cl);

        // Dock único y compacto
        docks = new LinearLayout(this);
        docks.setGravity(Gravity.CENTER_VERTICAL);
        docks.setBackground(glass(22));
        docks.setPadding(dp(8), 0, dp(8), 0);
        docks.setClickable(true);
        docks.setClipChildren(false);
        BotonApps start = new BotonApps(this);
        start.setContentDescription("Todas las apps");
        start.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showMenu(!open); }
        });
        magnify(start);
        docks.addView(start, iconSize());
        docks.addView(separator(), separatorSize());
        pinned = new LinearLayout(this);
        pinned.setGravity(Gravity.CENTER_VERTICAL);
        pinned.setClipChildren(false);
        docks.addView(pinned, new LinearLayout.LayoutParams(-2, -1));
        recentLine = separator();
        docks.addView(recentLine, separatorSize());
        recent = new LinearLayout(this);
        recent.setGravity(Gravity.CENTER_VERTICAL);
        recent.setClipChildren(false);
        docks.addView(recent, new LinearLayout.LayoutParams(-2, -1));
        FrameLayout.LayoutParams ds = new FrameLayout.LayoutParams(-2, dp(62), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        ds.bottomMargin = dp(22);
        root.addView(docks, ds);
        docks.setVisibility(prefs.getBoolean("sinDock", false) ? View.GONE : View.VISIBLE);

        dots = new LinearLayout(this);
        dots.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(-2, dp(26), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        dl.bottomMargin = dp(87);
        root.addView(dots, dl);

        buildMenu();
        setContentView(root);
    }

    private void buildMenu() {
        layer = new FrameLayout(this) {
            @Override public boolean dispatchTouchEvent(MotionEvent e) {
                track(e);
                // Sin superposición, el cajón vive en la ventana del escritorio y ya se atendió allí.
                return (overlay && clic.touch(this, e)) || super.dispatchTouchEvent(e);
            }
            @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
                return pointer(e) || super.dispatchGenericMotionEvent(e);
            }
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                if (clic.back(this, e, cristal)) return true;
                int k = e.getKeyCode();
                if (k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_ESCAPE) {
                    if (e.getAction() == KeyEvent.ACTION_UP) showMenu(false);
                    return true;
                }
                return super.dispatchKeyEvent(e);
            }
        };
        layer.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { showMenu(false); }
        });

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = box(Tema.p.panel, 18);
        bg.setStroke(dp(1), 0x40FFFFFF);
        panel.setBackground(bg);
        panel.setPadding(dp(20), dp(16), dp(20), dp(10));
        panel.setClickable(true);
        ClicDerecho.en(layer, new Runnable() { public void run() { showMenu(false); } });
        ClicDerecho.en(panel, new Runnable() { public void run() {} });

        search = new EditText(this);
        search.setHint("Buscar apps");
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(Tema.p.tenue);
        search.setBackground(box(0x26FFFFFF, 20));
        search.setPadding(dp(18), dp(9), dp(18), dp(9));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int c, int d) { filter(); }
            public void afterTextChanged(Editable e) {}
        });
        panel.addView(search, new LinearLayout.LayoutParams(-1, -2));

        GridView grid = new GridView(this);
        grid.setNumColumns(6);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(dp(4));
        adapter = appAdapter(shown, new Accion() {
            public void en(App a) { showMenu(false); options(a); }
        });
        grid.setAdapter(adapter);
        wire(grid, shown);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, 0, 1);
        gl.setMargins(0, dp(8), 0, dp(8));
        panel.addView(grid, gl);

        LinearLayout foot = new LinearLayout(this);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        mode = small("", new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().putBoolean("ventanas", !windows()).apply();
                modeText();
            }
        });
        modeText();
        foot.addView(mode);
        foot.addView(small("Inicio", new View.OnClickListener() {
            public void onClick(View v) {
                showMenu(false);
                try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (Exception e) { toast("Abre Ajustes > Apps predeterminadas"); }
            }
        }));
        foot.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        foot.addView(small("Widgets", new View.OnClickListener() {
            public void onClick(View v) { showMenu(false); widgetMenu(); }
        }));
        panel.addView(foot);

        layer.addView(panel, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        fitPanel();
    }

    /** Se recalcula al abrir y al girar: la pantalla cambia de medidas. */
    private void fitPanel() {
        DisplayMetrics m = getResources().getDisplayMetrics();
        FrameLayout.LayoutParams pl = (FrameLayout.LayoutParams) panel.getLayoutParams();
        pl.width = Math.min(dp(600), m.widthPixels - dp(24));
        pl.height = Math.max(dp(160), Math.min(dp(480), m.heightPixels - statusHeight() - dp(94) - dp(16)));
        pl.bottomMargin = dp(94);
        panel.setLayoutParams(pl);
    }

    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        fitPanel();
        canvas.post(new Runnable() { public void run() { drawPinned(); drawRecent(); drawDesktop(); } });
    }

    private void attach() {
        fitPanel();
        overlay = Settings.canDrawOverlays(this);
        if (overlay) {
            WindowManager.LayoutParams w = new WindowManager.LayoutParams(-1, -1, 2038,
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, android.graphics.PixelFormat.TRANSLUCENT);
            w.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN;
            try { wm().addView(layer, w); return; }
            catch (Exception e) { overlay = false; }
        }
        root.addView(layer, new FrameLayout.LayoutParams(-1, -1));
        docks.bringToFront();
        if (!prefs.getBoolean("pidioCapa", false)) { prefs.edit().putBoolean("pidioCapa", true).apply(); askOverlay(); }
    }

    private void detach() {
        if (overlay) wm().removeView(layer);
        else root.removeView(layer);
        search.setText("");
    }

    private WindowManager wm() { return (WindowManager) getApplicationContext().getSystemService(WINDOW_SERVICE); }

    private void askOverlay() {
        cristal.confirm("Cajón por encima de las apps",
                "Para que el cajón no quede detrás de las ventanas, activa \"Mostrar sobre otras apps\" para Escritorio.",
                "Activar", new Runnable() {
            public void run() {
                showMenu(false);
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            }
        });
    }

    private Button small(String text, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTextColor(Tema.p.suave);
        b.setBackground(box(0x22FFFFFF, 12));
        b.setMinWidth(0); b.setMinimumWidth(0);
        b.setPadding(dp(14), 0, dp(14), 0);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(34));
        p.setMargins(dp(4), 0, dp(4), 0);
        b.setLayoutParams(p);
        return b;
    }

    private View separator() { View v = new View(this); v.setBackgroundColor(0x66FFFFFF); return v; }

    private LinearLayout.LayoutParams separatorSize() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(dp(1), dp(32));
        l.setMargins(dp(7), 0, dp(7), 0);
        return l;
    }

    private LinearLayout.LayoutParams iconSize() {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(dp(44), dp(44));
        l.setMargins(dp(4), 0, dp(4), 0);
        return l;
    }

    private void transparentBars() {
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        try { Window.class.getMethod("setNavigationBarContrastEnforced", boolean.class).invoke(w, false); }
        catch (Exception ignored) {}
    }

    private int statusHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    // ---------- Apps ----------

    private Drawable copy(Drawable d) {
        return d.getConstantState() != null ? d.getConstantState().newDrawable() : d;
    }

    private interface Accion { void en(App a); }

    private BaseAdapter appAdapter(final List<App> list, final Accion menu) {
        return new BaseAdapter() {
            public int getCount() { return list.size(); }
            public Object getItem(int i) { return list.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup p) {
                TextView t = v == null ? new TextView(Main.this) : (TextView) v;
                App a = list.get(i);
                Drawable d = copy(a.icon);
                d.setBounds(0, 0, dp(46), dp(46));
                t.setCompoundDrawables(null, d, null, null);
                t.setCompoundDrawablePadding(dp(4));
                t.setText(a.name);
                style(t, 12);
                t.setMaxLines(2); t.setMinLines(2);
                t.setEllipsize(TextUtils.TruncateAt.END);
                t.setPadding(dp(2), dp(6), dp(2), dp(2));
                final App chosen = a;
                ClicDerecho.en(t, new Runnable() { public void run() { menu.en(chosen); } });
                return t;
            }
        };
    }

    private void wire(GridView g, final List<App> list) {
        g.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int i, long id) { open(list.get(i), windows()); }
        });
        g.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> p, View v, int i, long id) {
                App a = list.get(i); showMenu(false); options(a); return true;
            }
        });
    }

    private View dockIcon(final App a) {
        ImageView v = new ImageView(this);
        v.setImageDrawable(copy(a.icon));
        v.setContentDescription(a.name);
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { open(a, windows()); }
        });
        v.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View x) { options(a); return true; }
        });
        magnify(v);
        ClicDerecho.en(v, new Runnable() { public void run() { options(a); } });
        return v;
    }

    private void load() {
        all.clear();
        all.addAll(Lanzador.lista(this));
        firstRun("fijadas", new String[] { "com.android.chrome", "com.hihonor.photos", "com.hihonor.notepad",
                "com.hihonor.calendar", "com.android.settings" });
        firstRun("escritorio", new String[] { "com.hihonor.filemanager", "com.google.android.apps.docs",
                "com.google.android.gm", "com.google.android.apps.bard" });
        filter(); drawPinned(); drawRecent(); drawDesktop();
    }

    private void firstRun(String key, String[] usual) {
        if (prefs.contains(key)) return;
        Set<String> s = new HashSet<String>();
        for (String pk : usual)
            for (App a : all) if (a.cn.getPackageName().equals(pk)) { s.add(a.id); break; }
        prefs.edit().putStringSet(key, s).apply();
    }

    private void filter() {
        String s = search.getText().toString().toLowerCase().trim();
        shown.clear();
        for (App a : all) if (a.name.toLowerCase().contains(s)) shown.add(a);
        adapter.notifyDataSetChanged();
    }

    private Set<String> set(String key) { return new HashSet<String>(prefs.getStringSet(key, new HashSet<String>())); }

    private void toggle(String key, String id) {
        Set<String> s = set(key);
        if (!s.remove(id)) s.add(id);
        prefs.edit().putStringSet(key, s).apply();
    }

    private List<String> order() {
        String saved = prefs.getString("ordenDock", null);
        List<String> l = new ArrayList<String>();
        if (saved == null) {
            Set<String> p = set("fijadas");
            for (App a : all) if (p.contains(a.id)) l.add(a.id);
        } else for (String id : saved.split(";")) if (id.length() > 0) l.add(id);
        return l;
    }

    private void saveOrder(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (String id : l) b.append(id).append(';');
        prefs.edit().putString("ordenDock", b.toString()).putStringSet("fijadas", new HashSet<String>(l)).apply();
    }

    private void togglePin(String id) {
        List<String> l = order();
        if (!l.remove(id)) l.add(id);
        saveOrder(l);
    }

    private App byId(String id) {
        for (App a : all) if (a.id.equals(id)) return a;
        return null;
    }

    /** Iconos que caben en el dock sin salirse de la pantalla (en teléfonos son pocos). */
    private int dockCapacity() {
        int free = getResources().getDisplayMetrics().widthPixels - dp(32) - dp(16) - dp(52) - dp(30);
        return Math.max(1, free / dp(52));
    }

    private void drawPinned() {
        pinned.removeAllViews();
        for (String id : order()) {
            App a = byId(id);
            if (a == null) continue;
            if (pinned.getChildCount() >= dockCapacity()) break;
            View v = dockIcon(a);
            draggable(v, a);
            pinned.addView(v, iconSize());
        }
    }

    // ---------- Arrastre en el dock ----------

    /** Se arrastra de inmediato; mantener presionado sin mover abre el menú. */
    private void draggable(final View v, final App a) {
        v.setOnLongClickListener(null);
        v.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0;
            boolean held, dragging;
            final Runnable arm = new Runnable() {
                public void run() { held = true; v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); }
            };
            public boolean onTouch(View x, MotionEvent e) {
                int m = e.getActionMasked();
                float rx = e.getRawX(), ry = e.getRawY();
                if (m == MotionEvent.ACTION_DOWN) {
                    x0 = rx; y0 = ry; held = dragging = false;
                    v.postDelayed(arm, ViewConfiguration.getLongPressTimeout());
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    zoom(v, true);
                } else if (m == MotionEvent.ACTION_MOVE) {
                    if (!dragging && Math.hypot(rx - x0, ry - y0) > dp(8)) {
                        dragging = true;
                        v.removeCallbacks(arm);
                        zoom(v, false);
                        v.setAlpha(0f);
                        flying = new ImageView(Main.this);
                        flying.setImageDrawable(copy(a.icon));
                        flying.setAlpha(0.92f);
                        root.addView(flying, new FrameLayout.LayoutParams(dp(54), dp(54)));
                    }
                    if (dragging) {
                        int[] r = new int[2];
                        root.getLocationOnScreen(r);
                        flying.setX(rx - r[0] - dp(27));
                        flying.setY(ry - r[1] - dp(27));
                        lightDot(dotAt(rx, ry));
                        if (dotAt(rx, ry) >= 0) { hideGhost(); closeGap(v); }
                        else if (overDock(ry)) { hideGhost(); openGap(v, rx); }
                        else { closeGap(v); showGhost(cellAt(rx, ry)); }
                    }
                } else if (m == MotionEvent.ACTION_UP || m == MotionEvent.ACTION_CANCEL) {
                    v.removeCallbacks(arm);
                    zoom(v, false);
                    if (dragging) {
                        final int dot = dotAt(rx, ry);
                        int slot = dot < 0 && overDock(ry) ? slotAt(v, rx) : -1;
                        int[] cell = slot < 0 && dot < 0 ? cellAt(rx, ry) : null;
                        lightDot(-1);
                        root.removeView(flying);
                        flying = null;
                        hideGhost();
                        closeGap(v);
                        v.setAlpha(1f);
                        if (m == MotionEvent.ACTION_UP) {
                            if (dot >= 0) {
                                List<String> l = order();
                                if (l.remove(a.id)) saveOrder(l);
                                Set<String> onDesk = set("escritorio");
                                onDesk.add(a.id);
                                prefs.edit().putStringSet("escritorio", onDesk).apply();
                                moveToPage("a:" + a.id, dot);
                            }
                            else if (slot >= 0) pinAt(a.id, slot);
                            else moveToDesktop(a.id, cell);
                            // Redibujar después de terminar el gesto.
                            root.post(new Runnable() { public void run() { drawPinned(); drawRecent(); drawDesktop(); } });
                        }
                    } else if (m == MotionEvent.ACTION_UP) {
                        if (held) options(a); else open(a, windows());
                    }
                }
                return true;
            }
        });
    }

    private boolean overDock(float rawY) {
        if (docks.getVisibility() != View.VISIBLE) return false;
        int[] l = new int[2];
        docks.getLocationOnScreen(l);
        return rawY > l[1] - dp(28);
    }

    private int slotWidth() { return dp(52); }

    /** Posición del dock (entre los iconos fijados) que corresponde a una coordenada. */
    private int slotAt(View moving, float rawX) {
        int[] l = new int[2];
        pinned.getLocationOnScreen(l);
        int others = pinned.getChildCount() - (moving != null && moving.getParent() == pinned ? 1 : 0);
        int s = (int) Math.floor((rawX - l[0]) / slotWidth());
        return Math.max(0, Math.min(s, others));
    }

    /** Aparta los iconos para mostrar dónde caerá el que se arrastra. */
    private void openGap(View moving, float rawX) {
        boolean inside = moving != null && moving.getParent() == pinned;
        if (!inside && pinned.getPaddingRight() == 0) pinned.setPadding(0, 0, slotWidth(), 0);
        int gap = slotAt(moving, rawX), k = 0;
        for (int i = 0; i < pinned.getChildCount(); i++) {
            View v = pinned.getChildAt(i);
            if (v == moving) continue;
            int target = k < gap ? k : k + 1;
            if (inside || target != i) v.animate().translationX((target - i) * slotWidth()).setDuration(110);
            else v.animate().translationX(0).setDuration(110);
            k++;
        }
    }

    private void closeGap(View moving) {
        for (int i = 0; i < pinned.getChildCount(); i++) {
            View v = pinned.getChildAt(i);
            if (v == moving) continue;
            v.animate().cancel();
            v.setTranslationX(0);
            v.setTranslationY(0);
            v.setScaleX(1f);
            v.setScaleY(1f);
        }
        if (pinned.getPaddingRight() != 0) pinned.setPadding(0, 0, 0, 0);
    }

    private void pinAt(String id, int slot) {
        List<String> l = order();
        l.remove(id);
        // La posición se cuenta sobre los iconos visibles (puede haber apps desinstaladas en la lista).
        int seen = 0, at = l.size();
        for (int i = 0; i < l.size(); i++) {
            if (byId(l.get(i)) == null) continue;
            if (seen == slot) { at = i; break; }
            seen++;
        }
        l.add(at, id);
        saveOrder(l);
    }

    private void moveToDesktop(String id, int[] want) {
        List<String> l = order();
        if (l.remove(id)) saveOrder(l);
        Set<String> used = blockedCells();
        for (int i = 0; i < canvas.getChildCount(); i++) {
            View v = canvas.getChildAt(i);
            if (v.getTag() instanceof String && !v.getTag().equals("a:" + id)) {
                int[] c = cellUnder(v);
                used.add(cellName(c[0], c[1]));
            }
        }
        int[] c = nearestFree(want, used);
        Set<String> onDesk = set("escritorio");
        onDesk.add(id);
        SharedPreferences.Editor edit = prefs.edit().putStringSet("escritorio", onDesk).putInt("p_a:" + id, page());
        if (c != null) edit.putString("c_a:" + id, cellName(c[0], c[1]));
        edit.apply();
    }

    private int[] cellAt(float rawX, float rawY) {
        int[] l = new int[2];
        canvas.getLocationOnScreen(l);
        int c = Math.round((rawX - l[0] - cellW() / 2f - gridX()) / cellW()), r = Math.round((rawY - l[1] - cellH() / 2f) / cellH());
        return new int[] { Math.max(0, Math.min(c, cols() - 1)), Math.max(0, Math.min(r, rows() - 1)) };
    }

    private void drawRecent() {
        recent.removeAllViews();
        List<String> p = order();
        for (String id : prefs.getString("recientes", "").split(";"))
            for (App a : all)
                if (a.id.equals(id) && !p.contains(id) && recent.getChildCount() < 3
                        && pinned.getChildCount() + recent.getChildCount() < dockCapacity()) {
                    View v = dockIcon(a);
                    draggable(v, a);
                    recent.addView(v, iconSize());
                }
        recentLine.setVisibility(recent.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    private void remember(App a) {
        Lanzador.recordar(this, a.id);
        drawRecent();
    }

    private void options(final App a) {
        final boolean inDock = order().contains(a.id), onDesk = set("escritorio").contains(a.id);
        int chosen = prefs.getInt("t_" + a.id, Tamano.AUTO);
        List<Cristal.Op> l = new ArrayList<Cristal.Op>();
        l.add(new Cristal.Op(Glifo.VENTANA, "Abrir en ventana", new Runnable() { public void run() { open(a, true); } }));
        l.add(new Cristal.Op(Glifo.COMPLETA, "Abrir en pantalla completa", new Runnable() { public void run() { open(a, false); } }));
        l.add(new Cristal.Op(Glifo.TAMANO, "Tamaño de ventana", new Runnable() { public void run() { sizeMenu(a); } })
                .detail(chosen == Tamano.AUTO ? "Auto" : Tamano.NOMBRES[chosen]));
        l.add(new Cristal.Op(Glifo.FIJAR, inDock ? "Quitar del dock" : "Fijar en el dock", new Runnable() {
            public void run() { togglePin(a.id); drawPinned(); drawRecent(); }
        }));
        l.add(new Cristal.Op(Glifo.ESCRITORIO, onDesk ? "Quitar del escritorio" : "Poner en el escritorio", new Runnable() {
            public void run() {
                toggle("escritorio", a.id);
                SharedPreferences.Editor e = prefs.edit().remove("c_a:" + a.id).remove("x_a:" + a.id);
                if (set("escritorio").contains(a.id)) e.putInt("p_a:" + a.id, page());
                e.apply();
                drawDesktop();
            }
        }));
        if (onDesk) l.add(new Cristal.Op(Glifo.PAGINA, "Mover a otra página", new Runnable() {
            public void run() { pageMenu("a:" + a.id); }
        }));
        l.add(new Cristal.Op(Glifo.INFO, "Información de la app", new Runnable() {
            public void run() {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + a.cn.getPackageName())));
            }
        }));
        cristal.menu(a.name, copy(a.icon), l);
    }

    private void sizeMenu(final App a) {
        int chosen = prefs.getInt("t_" + a.id, Tamano.AUTO);
        List<Cristal.Op> l = new ArrayList<Cristal.Op>();
        for (int i = 0; i < Tamano.NOMBRES.length; i++) {
            final int kind = i;
            Cristal.Op o = new Cristal.Op(i == Tamano.AUTO ? Glifo.TAMANO : Glifo.VENTANA, Tamano.NOMBRES[i], new Runnable() {
                public void run() {
                    prefs.edit().putInt("t_" + a.id, kind).apply();
                    open(a, true);
                }
            }).checked(i == chosen);
            if (i == Tamano.AUTO) o.detail(Tamano.NOMBRES[a.kind]);
            l.add(o);
        }
        cristal.menu("Tamaño · " + a.name, copy(a.icon), l);
    }

    private void open(App a, boolean window) {
        Rect bounds = window ? Lanzador.centrada(this, a.id, a.kind, cascade++) : null;
        showMenu(false);
        try { Lanzador.iniciar(this, Lanzador.intento(a.cn), bounds); remember(a); }
        catch (Exception e) { toast("No se pudo abrir: " + e.getClass().getSimpleName()); }
    }

    // ---------- Widgets ----------

    private List<Integer> ids() {
        List<Integer> l = new ArrayList<Integer>();
        for (String s : prefs.getString("widgets", "").split(";")) if (s.length() > 0) l.add(Integer.parseInt(s));
        return l;
    }

    private void saveIds(List<Integer> l) {
        StringBuilder s = new StringBuilder();
        for (int id : l) s.append(id).append(';');
        prefs.edit().putString("widgets", s.toString()).apply();
    }

    private int areaWidth() {
        return canvas.getWidth() > 0 ? canvas.getWidth() : getResources().getDisplayMetrics().widthPixels;
    }

    private int areaHeight() {
        return canvas.getHeight() > 0 ? canvas.getHeight() : getResources().getDisplayMetrics().heightPixels - dp(130);
    }

    private int snap(float v) { return Math.round(v / dp(8)) * dp(8); }

    private Item place(final String key, View content, int w, int h, int defX, int defY, final Item.Listener extra) {
        final Item item = new Item(this, new Item.Listener() {
            public void moved(Item i) {
                int dot = dotAt(i.rawX, i.rawY);
                endDrag();
                if (dot >= 0 && dot != page()) { later(key, dot); return; }
                i.setScaleX(1f); i.setScaleY(1f); i.setAlpha(1f);
                int x = snap(Math.max(0, Math.min(i.getX(), canvas.getWidth() - i.getWidth()))),
                        y = snap(Math.max(0, Math.min(i.getY(), canvas.getHeight() - i.getHeight())));
                i.setTranslationZ(0);
                i.animate().x(x).y(y).setDuration(100);
                prefs.edit().putInt("x_" + key, x).putInt("y_" + key, y).apply();
                extra.moved(i);
            }
            public void held(Item i) { endDrag(); extra.held(i); }
            public void tapped(Item i) { extra.tapped(i); }
        });
        item.extraBottom = dp(94);
        item.onDrag = new Runnable() {
            public void run() {
                canvas.setTranslationZ(dp(2));
                lightDot(dotAt(item.rawX, item.rawY));
            }
        };
        ClicDerecho.en(item, new Runnable() { public void run() { extra.held(item); } });
        item.addView(content, new FrameLayout.LayoutParams(-1, -1));
        w = Math.min(w, areaWidth()); h = Math.min(h, areaHeight());
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(w, h);
        p.leftMargin = Math.max(0, Math.min(prefs.getInt("x_" + key, defX), areaWidth() - w));
        p.topMargin = Math.max(0, Math.min(prefs.getInt("y_" + key, defY), areaHeight() - h));
        canvas.addView(item, p);
        return item;
    }

    private void drawDesktop() {
        if (canvas == null || adapter == null) return;
        if (canvas.getWidth() == 0) { // aún sin medidas: esperar para no guardar casillas equivocadas
            canvas.post(new Runnable() { public void run() { drawDesktop(); } });
            return;
        }
        canvas.removeAllViews();
        resizeHandle = null;
        ghost = null;
        boolean shownReplicas = false;
        for (String k : REPLICAS) if (replicaHere(k)) shownReplicas = true;
        int right = areaWidth() - dp(shownReplicas ? 424 : 28), y = dp(8);
        for (final int id : ids()) {
            AppWidgetProviderInfo info = widgets.getAppWidgetInfo(id);
            if (info == null || pageOf("w:" + id) != page()) continue;
            try {
                int h = prefs.getInt("h_" + id, prefs.getInt("alto" + id, Math.max(dp(150), Math.min(info.minHeight, dp(300)))));
                int w = prefs.getInt("w_" + id, prefs.getBoolean("mitad" + id, false) ? dp(195) : dp(390));
                AppWidgetHostView v = host.createView(this, id, info);
                v.setAppWidget(id, info);
                sizeWidget(v, w, h);
                place("w:" + id, v, w, h, right - w, y, new Item.Listener() {
                    public void moved(Item i) {}
                    public void held(Item i) { adjust(id, i); }
                    public void tapped(Item i) {}
                });
                y += h + dp(12);
            } catch (Exception e) { toast("Un widget no se pudo mostrar"); }
        }
        int w = dp(380), x = areaWidth() - w - dp(28);
        if (replicaHere("g:reloj")) place("g:reloj", new Widget(this, Widget.RELOJ), w, dp(158), x, dp(8), replica("g:reloj", null));
        if (replicaHere("g:calendario")) place("g:calendario", new Widget(this, Widget.CALENDARIO), w, dp(170), x, dp(178),
                replica("g:calendario", new Runnable() { public void run() { calendar(); } }));
        if (replicaHere("g:musica")) {
            final Musica m = new Musica(this);
            place("g:musica", m, w, dp(160), x, dp(360),
                    replica("g:musica", new Runnable() { public void run() { if (!m.allowed()) askMusic(); } }));
        }
        drawDots();
        drawIcons();
    }

    // ---------- Cuadrícula de iconos ----------

    private int cellW() { return dp(104); }
    private int cellH() { return dp(96); }
    private int gridX() { return dp(24); }
    private int cols() { return Math.max(1, (areaWidth() - gridX()) / cellW()); }
    private int rows() { return Math.max(1, areaHeight() / cellH()); }
    private String cellName(int c, int r) { return c + "," + r; }

    private int[] savedCell(String key) {
        String s = prefs.getString("c_" + key, null);
        if (s != null) {
            String[] x = s.split(",");
            return new int[] { Integer.parseInt(x[0]), Integer.parseInt(x[1]) };
        }
        // Posiciones libres de la versión anterior: se llevan a la casilla más cercana.
        if (prefs.contains("x_" + key))
            return new int[] { Math.round((prefs.getInt("x_" + key, 0) - gridX()) / (float) cellW()),
                    Math.round(prefs.getInt("y_" + key, 0) / (float) cellH()) };
        return null;
    }

    private int[] nearestFree(int[] want, Set<String> used) {
        int[] best = null;
        double score = Double.MAX_VALUE;
        for (int c = 0; c < cols(); c++)
            for (int r = 0; r < rows(); r++) {
                if (used.contains(cellName(c, r))) continue;
                // Sin preferencia: llena columna por columna desde la izquierda.
                double d = want == null ? c * 1000 + r : Math.hypot((c - want[0]) * cellW(), (r - want[1]) * cellH());
                if (d < score) { score = d; best = new int[] { c, r }; }
            }
        return best;
    }

    /** Casillas tapadas por widgets. */
    private Set<String> blockedCells() {
        Set<String> out = new HashSet<String>();
        for (int i = 0; i < canvas.getChildCount(); i++) {
            View v = canvas.getChildAt(i);
            Object tag = v.getTag();
            if (tag != null || !(v instanceof Item)) continue;
            FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) v.getLayoutParams();
            Rect w = new Rect(p.leftMargin, p.topMargin, p.leftMargin + p.width, p.topMargin + p.height);
            for (int c = 0; c < cols(); c++)
                for (int r = 0; r < rows(); r++) {
                    int x = gridX() + c * cellW(), y = r * cellH();
                    if (Rect.intersects(w, new Rect(x + dp(12), y + dp(8), x + cellW() - dp(12), y + cellH() - dp(8))))
                        out.add(cellName(c, r));
                }
        }
        return out;
    }

    private void drawIcons() {
        List<String> keys = new ArrayList<String>();
        for (String fid : folders()) keys.add("f:" + fid);
        Set<String> onDesk = set("escritorio");
        for (App a : all) if (onDesk.contains(a.id)) keys.add("a:" + a.id);
        for (Iterator<String> it = keys.iterator(); it.hasNext(); ) if (pageOf(it.next()) != page()) it.remove();

        Set<String> used = blockedCells();
        Map<String, int[]> at = new HashMap<String, int[]>();
        // Primero los que ya tienen una casilla válida y libre.
        for (String key : keys) {
            int[] c = savedCell(key);
            if (c != null && c[0] >= 0 && c[1] >= 0 && c[0] < cols() && c[1] < rows() && !used.contains(cellName(c[0], c[1]))) {
                at.put(key, c);
                used.add(cellName(c[0], c[1]));
            }
        }
        SharedPreferences.Editor edit = prefs.edit();
        for (String key : keys) {
            int[] c = at.get(key);
            if (c == null) {
                c = nearestFree(savedCell(key), used);
                if (c == null) continue;
                at.put(key, c);
                used.add(cellName(c[0], c[1]));
            }
            // Si un widget lo desplaza temporalmente, se conserva la casilla original.
            if (!prefs.contains("c_" + key)) edit.putString("c_" + key, cellName(c[0], c[1]));
        }
        edit.apply();
        for (String key : keys) if (at.containsKey(key)) addIcon(key, at.get(key));
    }

    private void addIcon(final String key, final int[] cell) {
        final String id = key.substring(2);
        final boolean folder = key.startsWith("f:");
        final App app = folder ? null : byId(id);
        View content;
        if (folder) content = folderView(id, folderApps(id));
        else {
            TextView t = new TextView(this);
            Drawable d = copy(app.icon);
            d.setBounds(0, 0, dp(46), dp(46));
            t.setCompoundDrawables(null, d, null, null);
            t.setCompoundDrawablePadding(dp(4));
            t.setText(app.name);
            style(t, 12);
            t.setMaxLines(2);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setPadding(dp(4), dp(6), dp(4), 0);
            content = t;
        }
        final Item item = new Item(this, new Item.Listener() {
            public void moved(Item i) { release(key, cell, i); }
            public void held(Item i) { endDrag(); if (folder) folderOptions(id); else options(app); }
            public void tapped(Item i) { if (folder) openFolder(id); else open(app, windows()); }
        });
        item.extraBottom = dp(94);
        item.onDrag = new Runnable() {
            public void run() {
                canvas.setTranslationZ(dp(2)); // el icono pasa por encima del dock
                int dot = dotAt(item.rawX, item.rawY);
                lightDot(dot);
                if (dot >= 0) { hideGhost(); closeGap(null); }
                else if (!folder && overDock(item.rawY)) { hideGhost(); openGap(null, item.rawX); }
                else { closeGap(null); showGhost(cellUnder(item)); }
            }
        };
        ClicDerecho.en(item, new Runnable() { public void run() { if (folder) folderOptions(id); else options(app); } });
        item.setTag(key);
        item.addView(content, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(cellW(), cellH());
        p.leftMargin = gridX() + cell[0] * cellW();
        p.topMargin = cell[1] * cellH();
        canvas.addView(item, p);
    }

    private int[] cellUnder(View v) {
        int c = Math.round((v.getX() - gridX()) / cellW()), r = Math.round(v.getY() / cellH());
        return new int[] { Math.max(0, Math.min(c, cols() - 1)), Math.max(0, Math.min(r, rows() - 1)) };
    }

    private void showGhost(int[] c) {
        if (ghost == null || ghost.getParent() != canvas) {
            ghost = new View(this);
            ghost.setBackground(glass(16));
            canvas.addView(ghost, 0, new FrameLayout.LayoutParams(cellW() - dp(8), cellH() - dp(4)));
        }
        ghost.setX(gridX() + c[0] * cellW() + dp(4));
        ghost.setY(c[1] * cellH() + dp(2));
    }

    private void endDrag() {
        hideGhost();
        closeGap(null);
        lightDot(-1);
        canvas.setTranslationZ(0);
    }

    private void hideGhost() {
        if (ghost != null) canvas.removeView(ghost);
        ghost = null;
    }

    /** Al soltar: encima del centro de otro icono agrupa; en casilla ocupada intercambia; si no, se encaja. */
    private void release(String key, int[] from, final Item moving) {
        int dot = dotAt(moving.rawX, moving.rawY);
        if (dot >= 0) {
            endDrag();
            if (dot != page()) later(key, dot);
            else canvas.post(new Runnable() { public void run() { drawDesktop(); } });
            return;
        }
        if (key.startsWith("a:") && overDock(moving.rawY)) {
            String id = key.substring(2);
            int slot = slotAt(null, moving.rawX);
            endDrag();
            pinAt(id, slot);
            Set<String> onDesk = set("escritorio");
            onDesk.remove(id);
            prefs.edit().putStringSet("escritorio", onDesk).remove("c_a:" + id).remove("x_a:" + id).apply();
            canvas.post(new Runnable() { public void run() { drawPinned(); drawRecent(); drawDesktop(); } });
            return;
        }
        endDrag();
        int[] to = cellUnder(moving);
        View other = null;
        for (int i = 0; i < canvas.getChildCount(); i++) {
            View v = canvas.getChildAt(i);
            if (v == moving || !(v.getTag() instanceof String)) continue;
            int[] c = cellUnder(v);
            if (c[0] == to[0] && c[1] == to[1]) other = v;
        }
        boolean onCenter = other != null && Math.hypot(moving.getX() - other.getX(), moving.getY() - other.getY()) < dp(26);
        SharedPreferences.Editor edit = prefs.edit();
        if (onCenter && key.startsWith("a:")) {
            group(key.substring(2), (String) other.getTag(), to);
        } else if (other != null) {
            edit.putString("c_" + key, cellName(to[0], to[1]))
                    .putString("c_" + other.getTag(), cellName(from[0], from[1])).apply();
        } else if (!blockedCells().contains(cellName(to[0], to[1]))) {
            edit.putString("c_" + key, cellName(to[0], to[1])).apply();
        } else {
            Set<String> used = blockedCells();
            for (int i = 0; i < canvas.getChildCount(); i++) {
                View v = canvas.getChildAt(i);
                if (v != moving && v.getTag() instanceof String) { int[] c = cellUnder(v); used.add(cellName(c[0], c[1])); }
            }
            int[] c = nearestFree(to, used);
            if (c != null) { to = c; edit.putString("c_" + key, cellName(c[0], c[1])).apply(); }
        }
        moving.animate().x(gridX() + to[0] * cellW()).y(to[1] * cellH()).scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(160).withEndAction(new Runnable() {
            public void run() { canvas.post(new Runnable() { public void run() { drawDesktop(); } }); }
        });
    }

    private void group(String appId, String target, int[] cell) {
        String rest = target.substring(2);
        Set<String> onDesk = set("escritorio");
        onDesk.remove(appId);
        SharedPreferences.Editor edit = prefs.edit().remove("c_a:" + appId).remove("x_a:" + appId);
        if (target.startsWith("f:")) {
            List<String> l = list("fa_" + rest);
            if (!l.contains(appId)) l.add(appId);
            saveList("fa_" + rest, l);
        } else {
            String fid = String.valueOf(System.currentTimeMillis());
            onDesk.remove(rest);
            saveList("fa_" + fid, new ArrayList<String>(Arrays.asList(rest, appId)));
            List<String> f = folders(); f.add(fid); saveList("carpetas", f);
            edit.putInt("p_f:" + fid, page()).putString("c_f:" + fid, cellName(cell[0], cell[1])).remove("c_a:" + rest).remove("x_a:" + rest);
        }
        edit.putStringSet("escritorio", onDesk).apply();
    }

    private void tidy() {
        SharedPreferences.Editor edit = prefs.edit();
        for (String k : prefs.getAll().keySet()) {
            if (!k.startsWith("c_") && !k.startsWith("x_a:") && !k.startsWith("y_a:") && !k.startsWith("x_f:") && !k.startsWith("y_f:")) continue;
            if (pageOf(k.substring(2)) == page()) edit.remove(k);
        }
        edit.apply();
        drawDesktop();
    }

    private List<String> list(String key) {
        List<String> l = new ArrayList<String>();
        for (String x : prefs.getString(key, "").split(";")) if (x.length() > 0) l.add(x);
        return l;
    }

    private void saveList(String key, List<String> l) {
        StringBuilder b = new StringBuilder();
        for (String x : l) b.append(x).append(';');
        prefs.edit().putString(key, b.toString()).apply();
    }

    private List<String> folders() { return list("carpetas"); }

    private List<App> folderApps(String fid) {
        List<App> l = new ArrayList<App>();
        for (String id : list("fa_" + fid)) { App a = byId(id); if (a != null) l.add(a); }
        return l;
    }

    private String folderName(String fid) { return prefs.getString("fn_" + fid, "Carpeta"); }

    private View folderView(String fid, List<App> inside) {
        LinearLayout out = new LinearLayout(this);
        out.setOrientation(LinearLayout.VERTICAL);
        out.setGravity(Gravity.CENTER_HORIZONTAL);
        out.setPadding(0, dp(6), 0, 0);
        GridLayout g = new GridLayout(this);
        g.setColumnCount(2);
        g.setBackground(glass(13));
        g.setPadding(dp(4), dp(4), dp(4), dp(4));
        for (int i = 0; i < Math.min(4, inside.size()); i++) {
            ImageView v = new ImageView(this);
            v.setImageDrawable(copy(inside.get(i).icon));
            v.setPadding(dp(1), dp(1), dp(1), dp(1));
            g.addView(v, new ViewGroup.LayoutParams(dp(19), dp(19)));
        }
        out.addView(g, new LinearLayout.LayoutParams(dp(46), dp(46)));
        TextView t = new TextView(this);
        t.setText(folderName(fid));
        style(t, 12);
        t.setSingleLine(true);
        t.setPadding(0, dp(4), 0, 0);
        out.addView(t);
        return out;
    }

    private void openFolder(final String fid) {
        final List<App> inside = folderApps(fid);
        GridView g = new GridView(this);
        final ClicDerecho inFolder = new ClicDerecho();
        FrameLayout zone = new FrameLayout(this) {
            @Override public boolean dispatchTouchEvent(MotionEvent e) {
                track(e);
                return inFolder.touch(this, e) || super.dispatchTouchEvent(e);
            }
        };
        zone.addView(g);
        g.setNumColumns(4);
        g.setPadding(dp(12), dp(8), dp(12), dp(16));
        g.setAdapter(appAdapter(inside, new Accion() {
            public void en(final App a) {
                List<Cristal.Op> l = new ArrayList<Cristal.Op>();
                l.add(new Cristal.Op(Glifo.VENTANA, "Abrir", new Runnable() { public void run() { folderDialog.dismiss(); open(a, windows()); } }));
                l.add(new Cristal.Op(Glifo.CARPETA, "Sacar de la carpeta", new Runnable() { public void run() { folderDialog.dismiss(); takeOut(fid, a); } }));
                cristal.menu(a.name, copy(a.icon), l);
            }
        }));
        g.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int i, long id) { folderDialog.dismiss(); open(inside.get(i), windows()); }
        });
        g.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            public boolean onItemLongClick(AdapterView<?> p, View v, int i, long id) {
                folderDialog.dismiss(); takeOut(fid, inside.get(i)); return true;
            }
        });
        g.setPadding(0, 0, 0, 0);
        folderDialog = cristal.sheet(folderName(fid), "Mantén presionada una app para sacarla", zone, dp(460), -2);
    }

    private void takeOut(String fid, App a) {
        List<String> l = list("fa_" + fid);
        l.remove(a.id);
        Set<String> onDesk = set("escritorio");
        onDesk.add(a.id);
        prefs.edit().remove("c_a:" + a.id).remove("x_a:" + a.id).putInt("p_a:" + a.id, pageOf("f:" + fid))
                .putStringSet("escritorio", onDesk).apply();
        saveList("fa_" + fid, l);
        if (l.size() < 2) dissolve(fid); else drawDesktop();
    }

    private void dissolve(String fid) {
        Set<String> onDesk = set("escritorio");
        onDesk.addAll(list("fa_" + fid));
        SharedPreferences.Editor where = prefs.edit();
        for (String id : list("fa_" + fid)) where.putInt("p_a:" + id, pageOf("f:" + fid)).remove("c_a:" + id).remove("x_a:" + id);
        where.apply();
        List<String> f = folders(); f.remove(fid); saveList("carpetas", f);
        prefs.edit().putStringSet("escritorio", onDesk).remove("fa_" + fid).remove("fn_" + fid).apply();
        drawDesktop();
    }

    private void folderOptions(final String fid) {
        List<Cristal.Op> l = new ArrayList<Cristal.Op>();
        l.add(new Cristal.Op(Glifo.EDITAR, "Cambiar nombre", new Runnable() {
            public void run() {
                cristal.input("Nombre de la carpeta", folderName(fid), new Cristal.Texto() {
                    public void listo(String s) {
                        if (s.length() > 0) prefs.edit().putString("fn_" + fid, s).apply();
                        drawDesktop();
                    }
                });
            }
        }));
        l.add(new Cristal.Op(Glifo.PAGINA, "Mover a otra página", new Runnable() { public void run() { pageMenu("f:" + fid); } }));
        l.add(new Cristal.Op(Glifo.CARPETA, "Deshacer carpeta", new Runnable() { public void run() { dissolve(fid); } }).danger());
        cristal.menu(folderName(fid), null, l);
    }

    private void calendar() {
        try { startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { toast("No encontré una app de calendario"); }
    }

    private void askMusic() {
        cristal.confirm("Mostrar la canción", "Android pide dar a Escritorio \"acceso a notificaciones\". Es opcional: "
                + "los botones funcionan sin él. Este launcher solo lo usa para leer la sesión de música.",
                "Abrir ajustes", new Runnable() {
            public void run() { startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); }
        });
    }

    private void sizeWidget(AppWidgetHostView v, int w, int h) {
        float d = getResources().getDisplayMetrics().density;
        v.updateAppWidgetSize(null, (int) (w / d), (int) (h / d), (int) (w / d), (int) (h / d));
    }

    private void resize(final int id, final Item item) {
        item.setResizing(true);
        final TextView grip = new TextView(this);
        grip.setText("\u2198");
        style(grip, 18);
        grip.setBackground(box(Tema.p.acento, 18));
        item.addView(grip, new FrameLayout.LayoutParams(dp(36), dp(36), Gravity.BOTTOM | Gravity.END));
        item.setBackground(glass(18));
        resizeHandle = grip;
        grip.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0; int w0, h0;
            public boolean onTouch(View v, MotionEvent e) {
                ViewGroup.LayoutParams p = item.getLayoutParams();
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    x0 = e.getRawX(); y0 = e.getRawY(); w0 = p.width; h0 = p.height;
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    p.width = Math.max(dp(120), Math.min(snap(w0 + e.getRawX() - x0), areaWidth() - (int) item.getX()));
                    p.height = Math.max(dp(80), Math.min(snap(h0 + e.getRawY() - y0), areaHeight() - (int) item.getY()));
                    item.setLayoutParams(p);
                } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                    prefs.edit().putInt("w_" + id, p.width).putInt("h_" + id, p.height)
                            .putInt("x_w:" + id, (int) item.getX()).putInt("y_w:" + id, (int) item.getY()).apply();
                    drawDesktop();
                }
                return true;
            }
        });
        toast("Arrastra la esquina azul para cambiar el tamaño");
    }

    private void adjust(final int id, final Item item) {
        List<Cristal.Op> l = new ArrayList<Cristal.Op>();
        l.add(new Cristal.Op(Glifo.TAMANO, "Cambiar tamaño", new Runnable() { public void run() { resize(id, item); } }));
        l.add(new Cristal.Op(Glifo.PAGINA, "Mover a otra página", new Runnable() { public void run() { pageMenu("w:" + id); } }));
        l.add(new Cristal.Op(Glifo.QUITAR, "Quitar widget", new Runnable() {
            public void run() { List<Integer> w = ids(); w.remove(Integer.valueOf(id)); saveIds(w); discard(id); drawDesktop(); }
        }).danger());
        cristal.menu("Widget", null, l);
    }

    private void widgetMenu() {
        final boolean hidden = prefs.getBoolean("sinReplica", false);
        List<Cristal.Op> l = new ArrayList<Cristal.Op>();
        l.add(new Cristal.Op(Glifo.MAS, "Añadir widget del sistema", new Runnable() { public void run() { pickWidget(); } }));
        String[] names = { "reloj", "calendario", "música" };
        for (int i = 0; i < REPLICAS.length; i++) {
            final String key = REPLICAS[i];
            if (replicaHere(key)) continue;
            l.add(new Cristal.Op(Glifo.WIDGETS, "Poner " + names[i] + " en esta página", new Runnable() {
                public void run() {
                    prefs.edit().putBoolean("sinReplica", false).remove("oculto_" + key).putInt("p_" + key, page()).apply();
                    drawDesktop();
                }
            }));
        }
        l.add(new Cristal.Op(Glifo.VER, hidden ? "Mostrar widgets de réplica" : "Ocultar widgets de réplica", new Runnable() {
            public void run() { prefs.edit().putBoolean("sinReplica", !hidden).apply(); drawDesktop(); }
        }));
        cristal.menu("Widgets", null, l);
    }

    private boolean replicaHere(String key) {
        return !prefs.getBoolean("sinReplica", false) && !prefs.getBoolean("oculto_" + key, false) && pageOf(key) == page();
    }

    private Item.Listener replica(final String key, final Runnable tap) {
        return new Item.Listener() {
            public void moved(Item i) {}
            public void held(Item i) {
                List<Cristal.Op> l = new ArrayList<Cristal.Op>();
                l.add(new Cristal.Op(Glifo.PAGINA, "Mover a otra página", new Runnable() { public void run() { pageMenu(key); } }));
                l.add(new Cristal.Op(Glifo.WIDGETS, "Más widgets", new Runnable() { public void run() { widgetMenu(); } }));
                l.add(new Cristal.Op(Glifo.QUITAR, "Quitar de la página", new Runnable() {
                    public void run() { prefs.edit().putBoolean("oculto_" + key, true).apply(); drawDesktop(); }
                }).danger());
                cristal.menu("Widget", null, l);
            }
            public void tapped(Item i) { if (tap != null) tap.run(); }
        };
    }

    // ---------- Páginas ----------

    private static final String[] REPLICAS = { "g:reloj", "g:calendario", "g:musica" };

    private int pages() { return Math.max(1, prefs.getInt("paginas", 1)); }
    private int page() { return Math.max(0, Math.min(prefs.getInt("pagina", 0), pages() - 1)); }
    private int pageOf(String key) { return Math.max(0, Math.min(prefs.getInt("p_" + key, 0), pages() - 1)); }

    private void showPage(int n) {
        if (n < 0 || n >= pages() || n == page()) return;
        int from = page();
        prefs.edit().putInt("pagina", n).apply();
        canvas.animate().cancel();
        drawDesktop();
        canvas.setTranslationX(n > from ? dp(90) : -dp(90));
        canvas.setAlpha(0.2f);
        canvas.animate().translationX(0).alpha(1f).setDuration(200).setInterpolator(new DecelerateInterpolator());
    }

    private void newPage() {
        int n = pages();
        prefs.edit().putInt("paginas", n + 1).apply();
        showPage(n);
    }

    private void moveToPage(String key, int n) {
        SharedPreferences.Editor e = prefs.edit().putInt("p_" + key, n);
        if (key.startsWith("a:") || key.startsWith("f:")) e.remove("c_" + key).remove("x_" + key);
        e.apply();
    }

    /** Mueve después de que termine el gesto en curso. */
    private void later(final String key, final int n) {
        moveToPage(key, n);
        canvas.post(new Runnable() { public void run() { drawPinned(); drawRecent(); drawDesktop(); toast("Movido a la página " + (n + 1)); } });
    }

    private void pageMenu(final String key) {
        List<Cristal.Op> l = new ArrayList<Cristal.Op>();
        for (int i = 0; i < pages(); i++) {
            final int n = i;
            if (n == pageOf(key)) continue;
            l.add(new Cristal.Op(Glifo.PAGINA, "Página " + (n + 1), new Runnable() {
                public void run() { moveToPage(key, n); drawDesktop(); }
            }));
        }
        l.add(new Cristal.Op(Glifo.MAS, "Página nueva", new Runnable() {
            public void run() {
                int n = pages();
                prefs.edit().putInt("paginas", n + 1).apply();
                moveToPage(key, n);
                showPage(n);
            }
        }));
        cristal.menu("Mover a", null, l);
    }

    /** Lo que había en la página eliminada pasa a la anterior. */
    private void removePage(int gone) {
        if (pages() < 2) return;
        List<String> keys = new ArrayList<String>(Arrays.asList(REPLICAS));
        for (String f : folders()) keys.add("f:" + f);
        for (String a : set("escritorio")) keys.add("a:" + a);
        for (int id : ids()) keys.add("w:" + id);
        SharedPreferences.Editor e = prefs.edit();
        for (String k : keys) {
            int n = pageOf(k);
            if (n == gone) {
                e.putInt("p_" + k, Math.max(0, gone - 1));
                if (k.startsWith("a:") || k.startsWith("f:")) e.remove("c_" + k).remove("x_" + k);
            } else if (n > gone) e.putInt("p_" + k, n - 1);
        }
        e.putInt("paginas", pages() - 1).putInt("pagina", Math.max(0, gone - 1)).apply();
        drawDesktop();
    }

    private void drawDots() {
        dots.removeAllViews();
        if (pages() < 2) return;
        for (int i = 0; i < pages(); i++) {
            final int n = i;
            TextView t = new TextView(this);
            t.setText(String.valueOf(n + 1));
            style(t, 11);
            t.setBackground(box(n == page() ? Tema.p.acento : 0x40FFFFFF, 11));
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showPage(n); } });
            final Runnable menu = new Runnable() {
                public void run() {
                    List<Cristal.Op> l = new ArrayList<Cristal.Op>();
                    l.add(new Cristal.Op(Glifo.MAS, "Nueva página", new Runnable() { public void run() { newPage(); } }));
                    l.add(new Cristal.Op(Glifo.QUITAR, "Eliminar página " + (n + 1), new Runnable() { public void run() { removePage(n); } }).danger());
                    cristal.menu("Página " + (n + 1), null, l);
                }
            };
            t.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { menu.run(); return true; } });
            ClicDerecho.en(t, menu);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(36), dp(22));
            p.setMargins(dp(4), 0, dp(4), 0);
            dots.addView(t, p);
        }
    }

    /** Número de página bajo una coordenada de pantalla, o -1. */
    private int dotAt(float x, float y) {
        for (int i = 0; i < dots.getChildCount(); i++) {
            int[] l = new int[2];
            View v = dots.getChildAt(i);
            v.getLocationOnScreen(l);
            if (x >= l[0] - dp(4) && x <= l[0] + v.getWidth() + dp(4) && y >= l[1] - dp(8) && y <= l[1] + v.getHeight() + dp(2)) return i;
        }
        return -1;
    }

    private void lightDot(int n) {
        for (int i = 0; i < dots.getChildCount(); i++) {
            dots.getChildAt(i).setScaleX(i == n ? 1.35f : 1f);
            dots.getChildAt(i).setScaleY(i == n ? 1.35f : 1f);
        }
    }

    private void swipePages() {
        canvas.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0;
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) { x0 = e.getRawX(); y0 = e.getRawY(); return false; }
                float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
                if (a == MotionEvent.ACTION_MOVE && Math.hypot(dx, dy) > dp(16)) v.cancelLongPress();
                if (a == MotionEvent.ACTION_UP && Math.abs(dx) > dp(80) && Math.abs(dx) > 2 * Math.abs(dy)) {
                    v.cancelLongPress();
                    v.setPressed(false);
                    showPage(page() + (dx < 0 ? 1 : -1));
                    return true;
                }
                return false;
            }
        });
        canvas.setOnGenericMotionListener(new View.OnGenericMotionListener() {
            public boolean onGenericMotion(View v, MotionEvent e) {
                if (e.getActionMasked() != MotionEvent.ACTION_SCROLL) return false;
                float h = e.getAxisValue(MotionEvent.AXIS_HSCROLL), w = e.getAxisValue(MotionEvent.AXIS_VSCROLL);
                float d = Math.abs(h) > Math.abs(w) ? h : -w;
                if (Math.abs(d) < 0.05f) return false;
                if (e.getEventTime() - lastScroll > 450) { lastScroll = e.getEventTime(); showPage(page() + (d > 0 ? 1 : -1)); }
                return true;
            }
        });
    }

    // ---------- Apariencia ----------

    private void checkColor() {
        if (Tema.leer(this) != Tema.semilla) recreate();
    }

    private void appearance() {
        final boolean themed = prefs.getBoolean("iconosColor", true);
        List<Cristal.Op> l = new ArrayList<Cristal.Op>();
        l.add(new Cristal.Op(Glifo.COLOR, "Color de la interfaz", new Runnable() { public void run() { colors(); } }).detail(Tema.origen));
        l.add(new Cristal.Op(Glifo.WIDGETS, "Iconos teñidos con el color", new Runnable() {
            public void run() { prefs.edit().putBoolean("iconosColor", !themed).apply(); recreate(); }
        }).checked(themed));
        cristal.menu("Apariencia", null, l);
    }

    private void colors() {
        String[] names = { "Automático (del fondo)", "Azul", "Verde", "Morado", "Rosa", "Naranja", "Gris" };
        int[] values = { 0, 0xFF3B6BE0, 0xFF2E9E6B, 0xFF7E57C2, 0xFFD0568C, 0xFFE07A30, 0xFF808080 };
        int now = prefs.getInt("color", 0);
        List<Cristal.Op> l = new ArrayList<Cristal.Op>();
        for (int i = 0; i < names.length; i++) {
            final int value = values[i];
            l.add(new Cristal.Op(Glifo.COLOR, names[i], new Runnable() {
                public void run() { prefs.edit().putInt("color", value).apply(); recreate(); }
            }).checked(value == now).tint(value == 0 ? Tema.p.acentoClaro : value));
        }
        cristal.menu("Color", null, l);
    }

    private void shortcuts() {
        TextView t = new TextView(this);
        t.setTextColor(Tema.p.suave);
        t.setTextSize(14);
        t.setLineSpacing(0, 1.3f);
        t.setPadding(dp(10), 0, dp(10), dp(4));
        t.setText("Ctrl + \u2190 \u2192  \u2014  cambiar de página\n"
                + "Ctrl + 1 a 9  \u2014  ir a una página\n"
                + "Ctrl + H  \u2014  dock\n"
                + "Ctrl + W  \u2014  widgets");
        cristal.sheet("Atajos", null, t, dp(460), -2);
    }

    private String widgetName(AppWidgetProviderInfo i) {
        String app = i.provider.getPackageName();
        try { app = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(app, 0)).toString(); }
        catch (Exception ignored) {}
        return app + " · " + i.loadLabel(getPackageManager());
    }

    private void pickWidget() {
        final List<AppWidgetProviderInfo> list = new ArrayList<AppWidgetProviderInfo>(widgets.getInstalledProviders());
        Collections.sort(list, new Comparator<AppWidgetProviderInfo>() {
            public int compare(AppWidgetProviderInfo a, AppWidgetProviderInfo b) { return widgetName(a).compareToIgnoreCase(widgetName(b)); }
        });
        GridView g = new GridView(this);
        g.setNumColumns(3);
        g.setVerticalSpacing(dp(10));
        g.setHorizontalSpacing(dp(10));
        g.setPadding(0, 0, 0, 0);
        g.setAdapter(new BaseAdapter() {
            public int getCount() { return list.size(); }
            public Object getItem(int i) { return list.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                AppWidgetProviderInfo info = list.get(i);
                LinearLayout card = new LinearLayout(Main.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(box(Tema.p.tarjeta, 16));
                card.setPadding(dp(10), dp(10), dp(10), dp(8));
                ImageView img = new ImageView(Main.this);
                Drawable preview = null;
                try {
                    preview = info.loadPreviewImage(Main.this, 0);
                    if (preview == null) preview = info.loadIcon(Main.this, 0);
                } catch (Exception ignored) {}
                img.setImageDrawable(preview);
                img.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                card.addView(img, new LinearLayout.LayoutParams(-1, dp(120)));
                TextView t = new TextView(Main.this);
                t.setText(widgetName(info));
                style(t, 12);
                t.setLines(2);
                t.setEllipsize(TextUtils.TruncateAt.END);
                card.addView(t, new LinearLayout.LayoutParams(-1, -2));
                return card;
            }
        });
        DisplayMetrics m = getResources().getDisplayMetrics();
        final Dialog dialog = cristal.sheet("Elige un widget", "Toca fuera para cerrar", g,
                Math.min(dp(760), m.widthPixels - dp(40)), m.heightPixels * 85 / 100);
        g.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p, View v, int i, long id) { dialog.dismiss(); bind(list.get(i)); }
        });
    }

    private void bind(AppWidgetProviderInfo info) {
        int id = host.allocateAppWidgetId();
        prefs.edit().putInt("pendiente", id).apply();
        try {
            if (widgets.bindAppWidgetIdIfAllowed(id, info.provider)) configure(id);
            else startActivityForResult(new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider), PEDIR_ENLACE);
        } catch (Exception e) { discard(id); toast("El sistema no permitió añadir este widget"); }
    }

    private void configure(int id) {
        AppWidgetProviderInfo info = widgets.getAppWidgetInfo(id);
        if (info != null && info.configure != null) {
            try { host.startAppWidgetConfigureActivityForResult(this, id, 0, CONFIGURAR, null); return; }
            catch (Exception ignored) {}
        }
        keep(id);
    }

    private void keep(int id) {
        List<Integer> l = ids();
        if (!l.contains(id)) l.add(id);
        saveIds(l);
        prefs.edit().remove("pendiente").putInt("p_w:" + id, page()).apply();
        drawDesktop();
    }

    private void discard(int id) {
        host.deleteAppWidgetId(id);
        prefs.edit().remove("pendiente").remove("alto" + id).remove("mitad" + id).apply();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        int id = prefs.getInt("pendiente", -1);
        if (id < 0 || (request != PEDIR_ENLACE && request != CONFIGURAR)) return;
        if (request == CONFIGURAR) keep(id); // muchos widgets traen configuración opcional
        else if (result != RESULT_OK) discard(id);
        else configure(id);
    }

    // ---------- Estado, animaciones y teclado ----------

    @Override protected void onStart() {
        super.onStart();
        try { host.startListening(); } catch (Exception ignored) {}
    }

    @Override protected void onStop() {
        showMenu(false);
        try { host.stopListening(); } catch (Exception ignored) {}
        super.onStop();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!prefs.getBoolean("replicas7", false))
            prefs.edit().putBoolean("replicas7", true).remove("sinReplica").apply();
        load();
        checkColor();
        canvas.post(new Runnable() { public void run() { drawDesktop(); } });
    }
    @Override public void onBackPressed() { showMenu(false); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); showMenu(false); }

    private boolean windows() { return prefs.getBoolean("ventanas", true); }
    private void modeText() { mode.setText(windows() ? "Modo: ventana" : "Modo: completa"); }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void desktopOptions() {
        List<Cristal.Op> l = new ArrayList<Cristal.Op>();
        l.add(new Cristal.Op(Glifo.WIDGETS, "Widgets", new Runnable() { public void run() { widgetMenu(); } }).detail("Ctrl + W"));
        l.add(new Cristal.Op(Glifo.DOCK, prefs.getBoolean("sinDock", false) ? "Mostrar dock" : "Ocultar dock", new Runnable() {
            public void run() { setDock(prefs.getBoolean("sinDock", false)); }
        }).detail("Ctrl + H"));
        l.add(new Cristal.Op(Glifo.ORDENAR, "Ordenar iconos", new Runnable() { public void run() { tidy(); } }));
        l.add(new Cristal.Op(Glifo.PAGINA, "Nueva página", new Runnable() { public void run() { newPage(); } }));
        l.add(new Cristal.Op(Glifo.COLOR, "Apariencia", new Runnable() { public void run() { appearance(); } }));
        l.add(new Cristal.Op(Glifo.TECLADO, "Atajos del teclado", new Runnable() { public void run() { shortcuts(); } }));
        if (pages() > 1) l.add(new Cristal.Op(Glifo.QUITAR, "Eliminar esta página", new Runnable() {
            public void run() { removePage(page()); }
        }).danger());
        cristal.menu("Escritorio", null, l);
    }

    private void showMenu(boolean on) {
        if (on == open || layer == null) return;
        open = on;
        panel.animate().cancel();
        if (on) {
            if (layer.getParent() != null || layer.isAttachedToWindow()) detach();
            attach();
            panel.setAlpha(0f); panel.setTranslationY(dp(40));
            panel.animate().alpha(1f).translationY(0).setDuration(220)
                    .setInterpolator(new DecelerateInterpolator()).withEndAction(null);
        } else {
            ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(layer.getWindowToken(), 0);
            panel.animate().alpha(0f).translationY(dp(40)).setDuration(140).withEndAction(new Runnable() {
                public void run() { if (!open) detach(); }
            });
        }
    }

    @Override protected void onDestroy() {
        Tema.dejar(this, colorWatch);
        if (overlay && layer.isAttachedToWindow()) wm().removeViewImmediate(layer);
        super.onDestroy();
    }

    private void setDock(boolean on) {
        prefs.edit().putBoolean("sinDock", !on).apply();
        docks.animate().cancel();
        if (on) {
            if (docks.getVisibility() != View.VISIBLE) { docks.setTranslationY(dp(90)); docks.setAlpha(0f); }
            docks.setVisibility(View.VISIBLE);
            docks.animate().translationY(0).alpha(1f).setDuration(320)
                    .setInterpolator(new OvershootInterpolator(0.9f)).withEndAction(null);
        } else {
            docks.animate().translationY(dp(110)).alpha(0f).setDuration(220)
                    .setInterpolator(new AccelerateInterpolator()).withEndAction(new Runnable() {
                public void run() { docks.setVisibility(View.GONE); }
            });
        }
    }

    private void track(MotionEvent e) {
        cristal.touchX = (int) e.getRawX();
        cristal.touchY = (int) e.getRawY();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        track(e);
        return clic.touch(getWindow().getDecorView(), e) || super.dispatchTouchEvent(e);
    }

    /** Sigue al puntero y descarta el evento extra del botón derecho. */
    private boolean pointer(MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_HOVER_MOVE || a == MotionEvent.ACTION_HOVER_ENTER) clic.hover(e);
        return (a == 11 || a == 12) && (e.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0; // BUTTON_PRESS / RELEASE
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        return pointer(e) || super.dispatchGenericMotionEvent(e);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (clic.back(getWindow().getDecorView(), e, cristal)) return true;
        int k = e.getKeyCode();
        if (e.isCtrlPressed() && !e.isAltPressed()) {
            boolean arrow = k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT;
            boolean number = k >= KeyEvent.KEYCODE_1 && k <= KeyEvent.KEYCODE_9;
            if (arrow || number) {
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                    if (arrow) showPage(page() + (k == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1));
                    else showPage(k - KeyEvent.KEYCODE_1);
                }
                return true;
            }
        }
        if (e.isCtrlPressed() && (k == KeyEvent.KEYCODE_H || k == KeyEvent.KEYCODE_W)) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                if (k == KeyEvent.KEYCODE_H) setDock(prefs.getBoolean("sinDock", false));
                else { showMenu(false); widgetMenu(); }
            }
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    private void zoom(View v, boolean on) {
        v.animate().scaleX(on ? 1.28f : 1f).scaleY(on ? 1.28f : 1f).translationY(on ? -dp(7) : 0)
                .setDuration(on ? 120 : 220).setInterpolator(new OvershootInterpolator(1.4f));
    }

    private void magnify(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View x, MotionEvent e) {
                int m = e.getActionMasked();
                if (m == MotionEvent.ACTION_DOWN) zoom(x, true);
                else if (m == MotionEvent.ACTION_UP || m == MotionEvent.ACTION_CANCEL) zoom(x, false);
                return false;
            }
        });
        v.setOnHoverListener(new View.OnHoverListener() {
            public boolean onHover(View x, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER) zoom(x, true);
                else if (e.getActionMasked() == MotionEvent.ACTION_HOVER_EXIT) zoom(x, false);
                return false;
            }
        });
    }
}
