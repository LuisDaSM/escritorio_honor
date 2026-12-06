package cr.luis.escritorio;

import android.content.*;
import android.graphics.*;
import android.media.*;
import android.media.session.*;
import android.media.session.MediaController;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.List;

/** Reproductor: controla la música y, con acceso opcional, muestra canción y carátula. */
public class Musica extends LinearLayout {
    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextView title, artist;
    private final ImageView cover;
    private final Control play;
    private MediaController current;
    private boolean attached;

    private final Runnable tick = new Runnable() {
        public void run() { refresh(); if (attached) postDelayed(this, 1000); }
    };

    private int dp(int v) { return Math.round(v * d); }

    Musica(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        setOrientation(VERTICAL);
        setPadding(dp(16), dp(14), dp(16), dp(10));
        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        cover = new ImageView(c);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackgroundColor(0x33FFFFFF);
        top.addView(cover, new LayoutParams(dp(64), dp(64)));
        LinearLayout names = new LinearLayout(c);
        names.setOrientation(VERTICAL);
        names.setPadding(dp(14), 0, 0, 0);
        title = line(c, 16);
        artist = line(c, 13);
        names.addView(title);
        names.addView(artist);
        top.addView(names, new LayoutParams(0, -2, 1));
        addView(top, new LayoutParams(-1, 0, 1));
        LinearLayout controls = new LinearLayout(c);
        controls.setGravity(Gravity.CENTER);
        controls.addView(new Control(c, 0), new LayoutParams(dp(68), dp(48)));
        play = new Control(c, 1);
        controls.addView(play, new LayoutParams(dp(68), dp(48)));
        controls.addView(new Control(c, 2), new LayoutParams(dp(68), dp(48)));
        addView(controls, new LayoutParams(-1, dp(52)));
    }

    private TextView line(Context c, int size) {
        TextView t = new TextView(c);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    @Override protected void onDraw(Canvas c) { Widget.glass(c, p, getWidth(), getHeight(), d); }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); attached = true; post(tick); }
    @Override protected void onDetachedFromWindow() { attached = false; removeCallbacks(tick); super.onDetachedFromWindow(); }

    boolean allowed() {
        String s = Settings.Secure.getString(getContext().getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(getContext().getPackageName() + "/");
    }

    private void refresh() {
        current = null;
        if (allowed()) {
            try {
                MediaSessionManager m = (MediaSessionManager) getContext().getSystemService(Context.MEDIA_SESSION_SERVICE);
                List<MediaController> l = m.getActiveSessions(new ComponentName(getContext(), Escucha.class));
                for (MediaController x : l) if (playing(x)) { current = x; break; }
                if (current == null && !l.isEmpty()) current = l.get(0);
            } catch (Exception ignored) {}
        }
        MediaMetadata md = current == null ? null : current.getMetadata();
        if (md != null) {
            CharSequence t = md.getText(MediaMetadata.METADATA_KEY_TITLE), a = md.getText(MediaMetadata.METADATA_KEY_ARTIST);
            title.setText(t == null ? "Reproduciendo" : t);
            artist.setText(a == null ? "" : a);
            Bitmap art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
            cover.setImageBitmap(art);
        } else {
            title.setText("Música");
            artist.setText(allowed() ? "Nada en reproducción" : "Toca aquí para ver la canción");
            cover.setImageBitmap(null);
        }
        play.invalidate();
    }

    private boolean playing(MediaController x) {
        PlaybackState s = x.getPlaybackState();
        return s != null && s.getState() == PlaybackState.STATE_PLAYING;
    }

    private boolean isPlaying() {
        if (current != null) return playing(current);
        return ((AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE)).isMusicActive();
    }

    private void press(int kind) {
        int key = kind == 0 ? KeyEvent.KEYCODE_MEDIA_PREVIOUS : kind == 2 ? KeyEvent.KEYCODE_MEDIA_NEXT : KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
        KeyEvent down = new KeyEvent(KeyEvent.ACTION_DOWN, key), up = new KeyEvent(KeyEvent.ACTION_UP, key);
        if (current != null) { current.dispatchMediaButtonEvent(down); current.dispatchMediaButtonEvent(up); }
        else {
            AudioManager a = (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
            a.dispatchMediaKeyEvent(down); a.dispatchMediaKeyEvent(up);
        }
        postDelayed(new Runnable() { public void run() { refresh(); } }, 350);
    }

    private class Control extends View {
        final int kind;
        final Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        Control(Context c, int k) {
            super(c);
            kind = k;
            setContentDescription(k == 0 ? "Anterior" : k == 1 ? "Reproducir o pausar" : "Siguiente");
            setOnClickListener(new OnClickListener() { public void onClick(View v) { press(kind); } });
        }
        private void triangle(Canvas c, float x, float y, float s, int dir) {
            Path path = new Path();
            path.moveTo(x - s * dir, y - s); path.lineTo(x + s * dir, y); path.lineTo(x - s * dir, y + s); path.close();
            c.drawPath(path, q);
        }
        @Override protected void onDraw(Canvas c) {
            float x = getWidth() / 2f, y = getHeight() / 2f, s = 7 * d;
            if (kind == 1) { q.setColor(0x40FFFFFF); c.drawCircle(x, y, 22 * d, q); }
            q.setColor(Color.WHITE);
            if (kind == 1) {
                if (isPlaying()) { c.drawRect(x - s, y - s, x - s / 3, y + s, q); c.drawRect(x + s / 3, y - s, x + s, y + s, q); }
                else triangle(c, x + d, y, s, 1);
            } else {
                int dir = kind == 2 ? 1 : -1;
                triangle(c, x - dir * s * 0.6f, y, s * 0.75f, dir);
                triangle(c, x + dir * s * 0.7f, y, s * 0.75f, dir);
            }
        }
    }
}
