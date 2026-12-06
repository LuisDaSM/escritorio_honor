package cr.luis.escritorio;

import android.app.ActivityOptions;
import android.content.*;
import android.content.pm.*;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.WindowManager;
import java.text.Collator;
import java.util.*;

/** Lista de apps y apertura en ventana; lo usan el escritorio, el buscador y los atajos. */
final class Lanzador {
    static List<Main.App> lista(Context c) {
        PackageManager pm = c.getPackageManager();
        List<Main.App> out = new ArrayList<Main.App>();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(q, 0)) {
            if (r.activityInfo.packageName.equals(c.getPackageName())) continue;
            Main.App a = new Main.App();
            a.name = r.loadLabel(pm).toString();
            a.cn = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
            a.id = a.cn.flattenToString();
            if (prefs(c).getBoolean("iconosColor", true)) a.icon = Iconos.tematico(c, r.activityInfo);
            if (a.icon == null) a.icon = r.loadIcon(pm);
            int category = -1;
            try { category = ApplicationInfo.class.getField("category").getInt(r.activityInfo.applicationInfo); }
            catch (Exception ignored) {}
            a.kind = Tamano.detect(a.cn.getPackageName(), a.name, r.activityInfo.screenOrientation, category);
            out.add(a);
        }
        final Collator order = Collator.getInstance();
        Collections.sort(out, new Comparator<Main.App>() {
            public int compare(Main.App x, Main.App y) { return order.compare(x.name, y.name); }
        });
        return out;
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("escritorio", Context.MODE_PRIVATE); }

    static Point pantalla(Context c) {
        Point p = new Point();
        ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealSize(p);
        return p;
    }

    static boolean enVentanas(Context c) { return prefs(c).getBoolean("ventanas", true); }

    /** Ventana centrada con el tamaño que corresponde a la app. */
    static Rect centrada(Context c, String id, int autoKind, int cascade) {
        Point s = pantalla(c);
        float d = c.getResources().getDisplayMetrics().density;
        int kind = id == null ? Tamano.AUTO : prefs(c).getInt("t_" + id, Tamano.AUTO);
        if (kind == Tamano.AUTO) kind = autoKind;
        int[] z = Tamano.size(kind, s.x, s.y, d);
        int off = Math.round(24 * d) * (cascade % 4);
        int x = Math.min((s.x - z[0]) / 2 + off, s.x - z[0]), y = Math.min((s.y - z[1]) * 2 / 5 + off, s.y - z[1]);
        return new Rect(x, y, x + z[0], y + z[1]);
    }

    /** bounds == null abre en pantalla completa. */
    static void iniciar(Context c, Intent i, Rect bounds) {
        ActivityOptions options = ActivityOptions.makeCustomAnimation(c, android.R.anim.fade_in, android.R.anim.fade_out);
        if (bounds != null) {
            try { ActivityOptions.class.getMethod("setLaunchBounds", Rect.class).invoke(options, bounds); }
            catch (Exception ignored) {}
        }
        Bundle o = options.toBundle();
        // 5 = ventana libre, 1 = pantalla completa. Clave interna de Android.
        o.putInt("android.activity.windowingMode", bounds != null ? 5 : 1);
        c.startActivity(i, o);
    }

    static Intent intento(ComponentName cn) {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(cn)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
    }

    static void recordar(Context c, String id) {
        String out = id; int n = 1;
        for (String x : prefs(c).getString("recientes", "").split(";"))
            if (n < 6 && x.length() > 0 && !x.equals(id)) { out += ";" + x; n++; }
        prefs(c).edit().putString("recientes", out).apply();
    }
}
