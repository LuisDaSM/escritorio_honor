package cr.luis.escritorio;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Botón del cajón: círculo azul con cuatro fichas. */
public class BotonApps extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    BotonApps(Context c) { super(c); setClickable(true); }

    @Override protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight()) - 2, cx = getWidth() / 2f, cy = getHeight() / 2f;
        p.setColor(Color.WHITE);
        p.setShader(new LinearGradient(0, 0, s, s, Tema.p.tinte, Tema.p.acento, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, s / 2, p);
        p.setShader(null);
        float q = s * 0.21f, g = s * 0.035f, r = s * 0.065f;
        tile(c, cx - g - q, cy - g - q, q, r, 0xFFFFFFFF, 0);
        tile(c, cx - g - q, cy + g, q, r, 0xCCFFFFFF, 0);
        tile(c, cx + g, cy + g, q, r, 0xFFFFFFFF, 0);
        tile(c, cx + g + s * 0.012f, cy - g - q - s * 0.012f, q, r, 0xB3FFFFFF, 45);
    }

    private void tile(Canvas c, float x, float y, float q, float r, int color, float turn) {
        c.save();
        c.rotate(turn, x + q / 2, y + q / 2);
        p.setColor(color);
        c.drawRoundRect(new RectF(x, y, x + q, y + q), r, r, p);
        c.restore();
    }
}
