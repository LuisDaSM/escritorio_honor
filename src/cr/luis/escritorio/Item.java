package cr.luis.escritorio;

import android.content.Context;
import android.view.*;
import android.widget.FrameLayout;

/** Elemento que se puede arrastrar tras mantenerlo presionado (sirve para iconos y widgets). */
public class Item extends FrameLayout {
    interface Listener {
        void moved(Item item);
        void held(Item item);
        void tapped(Item item);
    }

    Runnable onDrag;
    float rawX, rawY;
    int extraBottom;
    private final Listener listener;
    private final int slop;
    private float downX, downY, startX, startY;
    private boolean armed, dragged, resizing;

    private final Runnable arm = new Runnable() {
        public void run() {
            armed = true;
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            bringToFront();
            animate().scaleX(1.06f).scaleY(1.06f).alpha(0.85f).setDuration(120);
        }
    };

    Item(Context c, Listener l) {
        super(c);
        listener = l;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        setClickable(true);
    }

    private void begin(MotionEvent e) {
        downX = e.getRawX(); downY = e.getRawY();
        startX = getX(); startY = getY();
        armed = dragged = false;
        postDelayed(arm, ViewConfiguration.getLongPressTimeout());
    }

    private boolean far(MotionEvent e) {
        return Math.hypot(e.getRawX() - downX, e.getRawY() - downY) > slop;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (resizing) return false;
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) begin(e);
        else if (armed) {
            // Si el primer evento tras mantener presionado es soltar, onTouchEvent no lo recibirá.
            if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                armed = false;
                animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(150);
                if (a == MotionEvent.ACTION_UP) listener.held(this);
            }
            return true;
        }
        else if (a == MotionEvent.ACTION_MOVE) { if (far(e)) removeCallbacks(arm); }
        else removeCallbacks(arm);
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (resizing) return true;
        int a = e.getActionMasked();
        rawX = e.getRawX(); rawY = e.getRawY();
        if (a == MotionEvent.ACTION_DOWN) {
            // Si ningún hijo tomó el toque, onInterceptTouchEvent ya inició el temporizador.
            return true;
        }
        if (a == MotionEvent.ACTION_MOVE) {
            if (armed) {
                if (far(e)) dragged = true;
                if (dragged) {
                    View p = (View) getParent();
                    setX(Math.max(0, Math.min(startX + e.getRawX() - downX, p.getWidth() - getWidth())));
                    setY(Math.max(0, Math.min(startY + e.getRawY() - downY, p.getHeight() - getHeight() + extraBottom)));
                    if (onDrag != null) onDrag.run();
                }
            } else if (far(e)) { removeCallbacks(arm); dragged = true; }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(arm);
            animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(150);
            if (armed && dragged) listener.moved(this);
            else if (a == MotionEvent.ACTION_UP) {
                if (armed) listener.held(this);
                else if (!dragged) listener.tapped(this);
            }
            armed = false;
        }
        return true;
    }

    @Override public void requestDisallowInterceptTouchEvent(boolean disallow) {
        if (disallow && !armed) removeCallbacks(arm);
        super.requestDisallowInterceptTouchEvent(disallow);
    }

    @Override protected void onDetachedFromWindow() { removeCallbacks(arm); super.onDetachedFromWindow(); }

    void setResizing(boolean on) { resizing = on; }
}
