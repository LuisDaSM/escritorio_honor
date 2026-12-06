package cr.luis.escritorio;

import android.content.Context;
import android.content.pm.*;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.*;

/** Iconos temáticos: usa la capa monocroma que publica cada app (Android 13) y la tiñe. */
final class Iconos {
    /** Devuelve null si la app no trae versión monocroma. */
    static Drawable tematico(Context c, ActivityInfo info) {
        try {
            int res = info.getIconResource();
            if (res == 0) return null;
            // Se lee de los recursos de la app para evitar el estilo que aplica el fabricante.
            Resources r = c.getPackageManager().getResourcesForApplication(info.applicationInfo);
            Drawable original = r.getDrawable(res, null);
            Object mono = original.getClass().getMethod("getMonochrome").invoke(original);
            if (mono == null) return null;
            Drawable m = ((Drawable) mono).mutate();
            int size = 192, extra = size / 4; // la capa mide 108 y se ven 72
            Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(out);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Tema.p.iconoFondo);
            Path shape = new Path();
            shape.addRoundRect(new RectF(0, 0, size, size), size * 0.28f, size * 0.28f, Path.Direction.CW);
            canvas.drawPath(shape, paint);
            canvas.clipPath(shape);
            m.setTint(Tema.p.icono);
            m.setBounds(-extra, -extra, size + extra, size + extra);
            m.draw(canvas);
            return new BitmapDrawable(c.getResources(), out);
        } catch (Exception e) { return null; }
    }
}
