package cr.luis.escritorio;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Iconos lineales de los menús. */
public class Glifo extends View {
    static final int VENTANA = 0, COMPLETA = 1, FIJAR = 2, ESCRITORIO = 3, INFO = 4, WIDGETS = 5, DOCK = 6,
            ORDENAR = 7, EDITAR = 8, CARPETA = 9, TAMANO = 10, QUITAR = 11, MAS = 12, VER = 13, LISTO = 14,
            PAGINA = 15, TECLADO = 16, COLOR = 17;
    private final int type;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    Glifo(Context c, int type, int color) {
        super(c);
        this.type = type;
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(1.7f);
    }

    private void box(Canvas c, float l, float t, float r, float b) { c.drawRoundRect(new RectF(l, t, r, b), 2.5f, 2.5f, p); }
    private void line(Canvas c, float... v) {
        Path q = new Path();
        q.moveTo(v[0], v[1]);
        for (int i = 2; i < v.length; i += 2) q.lineTo(v[i], v[i + 1]);
        c.drawPath(q, p);
    }

    @Override protected void onDraw(Canvas c) {
        // Dibujo sobre una base de 20 x 20.
        c.scale(getWidth() / 20f, getHeight() / 20f);
        switch (type) {
            case VENTANA: box(c, 2, 3, 18, 17); line(c, 2, 7, 18, 7); break;
            case COMPLETA: line(c, 3, 7, 3, 3, 7, 3); line(c, 13, 3, 17, 3, 17, 7);
                line(c, 17, 13, 17, 17, 13, 17); line(c, 7, 17, 3, 17, 3, 13); break;
            case FIJAR: line(c, 7, 3, 13, 3); line(c, 8, 3, 8, 9, 5, 12, 15, 12, 12, 9, 12, 3); line(c, 10, 12, 10, 18); break;
            case ESCRITORIO: box(c, 2, 3, 18, 14); line(c, 7, 17, 13, 17); line(c, 10, 14, 10, 17); break;
            case INFO: c.drawCircle(10, 10, 8, p); line(c, 10, 9, 10, 14); line(c, 10, 6, 10, 6.1f); break;
            case WIDGETS: box(c, 3, 3, 9, 9); box(c, 11, 3, 17, 9); box(c, 3, 11, 9, 17); box(c, 11, 11, 17, 17); break;
            case DOCK: box(c, 2, 3, 18, 17); line(c, 6, 13.5f, 14, 13.5f); break;
            case ORDENAR: line(c, 3, 5, 17, 5); line(c, 3, 10, 13, 10); line(c, 3, 15, 9, 15); break;
            case EDITAR: line(c, 4, 16, 5, 12, 14, 3, 17, 6, 8, 15, 4, 16); break;
            case CARPETA: line(c, 2, 5, 8, 5, 10, 7, 18, 7, 18, 16, 2, 16, 2, 5); break;
            case TAMANO: line(c, 11, 3, 17, 3, 17, 9); line(c, 17, 3, 11, 9); line(c, 9, 17, 3, 17, 3, 11); line(c, 3, 17, 9, 11); break;
            case QUITAR: line(c, 5, 5, 15, 15); line(c, 15, 5, 5, 15); break;
            case MAS: line(c, 10, 4, 10, 16); line(c, 4, 10, 16, 10); break;
            case VER: c.drawOval(new RectF(2, 5, 18, 15), p); c.drawCircle(10, 10, 2.4f, p); break;
            case COLOR: c.drawCircle(10, 10, 7.5f, p); c.drawCircle(10, 10, 3, p); break;
            case LISTO: line(c, 4, 10.5f, 8, 14.5f, 16, 5.5f); break;
            case PAGINA: box(c, 3, 5, 14, 17); line(c, 7, 3, 17, 3, 17, 13); break;
            case TECLADO: box(c, 2, 5, 18, 15); line(c, 6, 12, 14, 12); line(c, 6, 8.5f, 6.1f, 8.5f); line(c, 10, 8.5f, 10.1f, 8.5f); line(c, 14, 8.5f, 14.1f, 8.5f); break;
        }
    }
}
