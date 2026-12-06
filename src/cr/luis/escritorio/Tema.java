package cr.luis.escritorio;

import android.app.WallpaperManager;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import java.lang.reflect.*;
import java.util.*;

/** Color actual de la interfaz: elegido a mano o tomado del fondo de pantalla. */
final class Tema {
    private static final int AZUL = 0xFF3B6BE0;
    static Paleta p = new Paleta(AZUL);
    static int semilla = AZUL;
    /** De dónde salió el color, para mostrarlo en el menú. */
    static String origen = "";

    static void cargar(Context c) {
        semilla = leer(c);
        p = new Paleta(semilla);
    }

    static int leer(Context c) {
        int manual = Lanzador.prefs(c).getInt("color", 0);
        if (manual != 0) { origen = "Manual"; return manual; }
        Integer wall = delFondo(c);
        if (wall != null) { origen = "Del fondo"; return wall; }
        if (Build.VERSION.SDK_INT >= 31) {
            // Paleta dinámica del sistema (Material You).
            int id = c.getResources().getIdentifier("system_accent1_500", "color", "android");
            if (id != 0) { origen = "Del sistema"; return c.getResources().getColor(id); }
        }
        origen = "Azul";
        return AZUL;
    }

    /** Colores que Android calcula del fondo (API 27); no requiere permisos. */
    private static Integer delFondo(Context c) {
        if (Build.VERSION.SDK_INT < 27) return null;
        try {
            WallpaperManager w = WallpaperManager.getInstance(c);
            Object colors = WallpaperManager.class.getMethod("getWallpaperColors", int.class).invoke(w, 1);
            if (colors == null) return null;
            List<Integer> found = new ArrayList<Integer>();
            for (String name : new String[] { "getPrimaryColor", "getSecondaryColor", "getTertiaryColor" }) {
                Object color = colors.getClass().getMethod(name).invoke(colors);
                if (color != null) found.add((Integer) color.getClass().getMethod("toArgb").invoke(color));
            }
            if (found.isEmpty()) return null;
            int[] list = new int[found.size()];
            for (int i = 0; i < list.length; i++) list[i] = found.get(i);
            return Paleta.elegir(list);
        } catch (Exception e) { return null; }
    }

    /** Avisa cuando Android termina de calcular los colores de un fondo nuevo. */
    static Object observar(Context c, final Runnable changed) {
        if (Build.VERSION.SDK_INT < 27) return null;
        try {
            Class<?> type = Class.forName("android.app.WallpaperManager$OnColorsChangedListener");
            Object listener = Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type }, new InvocationHandler() {
                public Object invoke(Object self, Method m, Object[] args) {
                    if (m.getName().equals("equals")) return self == args[0];
                    if (m.getName().equals("hashCode")) return System.identityHashCode(self);
                    if (m.getName().equals("toString")) return "colores";
                    changed.run();
                    return null;
                }
            });
            WallpaperManager.class.getMethod("addOnColorsChangedListener", type, Handler.class)
                    .invoke(WallpaperManager.getInstance(c), listener, new Handler(c.getMainLooper()));
            return listener;
        } catch (Exception e) { return null; }
    }

    static void dejar(Context c, Object listener) {
        if (listener == null) return;
        try {
            Class<?> type = Class.forName("android.app.WallpaperManager$OnColorsChangedListener");
            WallpaperManager.class.getMethod("removeOnColorsChangedListener", type).invoke(WallpaperManager.getInstance(c), listener);
        } catch (Exception ignored) {}
    }
}
