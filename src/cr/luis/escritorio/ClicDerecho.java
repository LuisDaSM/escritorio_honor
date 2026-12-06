package cr.luis.escritorio;

import android.view.*;

/** El clic derecho del mouse abre los mismos menús que mantener presionado. */
final class ClicDerecho {
    private static final int MENU = 0x7f0b0001; // etiqueta propia guardada en la vista
    private boolean eating;
    private float hoverX, hoverY;

    static void en(View v, Runnable menu) { v.setTag(MENU, menu); }

    private static Runnable find(View v, float x, float y) {
        if (v.getVisibility() != View.VISIBLE) return null;
        int[] l = new int[2];
        v.getLocationOnScreen(l);
        boolean inside = x >= l[0] && y >= l[1] && x < l[0] + v.getWidth() && y < l[1] + v.getHeight();
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                Runnable r = find(g.getChildAt(i), x, y);
                if (r != null) return r;
            }
        }
        return inside ? (Runnable) v.getTag(MENU) : null;
    }

    /** Llamar desde dispatchTouchEvent de la ventana; true si el evento ya quedó atendido. */
    boolean touch(View root, MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) eating = (e.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0;
        if (!eating) return false;
        if (a == MotionEvent.ACTION_UP) {
            Runnable r = find(root, e.getRawX(), e.getRawY());
            if (r != null) r.run();
        }
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) eating = false;
        return true;
    }

    /** Recuerda dónde está el puntero. */
    void hover(MotionEvent e) { hoverX = e.getRawX(); hoverY = e.getRawY(); }

    /** Algunos sistemas convierten el clic derecho en "Atrás" generado por el mouse. */
    boolean back(View root, KeyEvent e, Cristal at) {
        if (e.getKeyCode() != KeyEvent.KEYCODE_BACK
                || (e.getSource() & InputDevice.SOURCE_MOUSE) != InputDevice.SOURCE_MOUSE) return false;
        if (e.getAction() == KeyEvent.ACTION_UP) {
            at.touchX = (int) hoverX;
            at.touchY = (int) hoverY;
            Runnable r = find(root, hoverX, hoverY);
            if (r != null) r.run();
        }
        return true;
    }
}
