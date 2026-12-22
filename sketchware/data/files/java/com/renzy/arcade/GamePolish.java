package com.renzy.arcade;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.media.MediaPlayer;
import android.widget.TextView;

final class GamePolish {
    // All UI cues are requested on the main thread. Keep only one short cue active.
    private static MediaPlayer activeCue;
    private static void releaseCue(MediaPlayer cue) {
        if (activeCue != cue) return;
        activeCue = null;
        try {
            cue.release();
            } catch (RuntimeException ignored) {
        }
    }
    static final String ALMOST_SOUND = "arcade_almost";
    static final String ALMOST_KEY = "almost_sound_enabled";

    static boolean almostEnabled(Context c, SharedPreferences prefs) {
        return prefs.getBoolean("game_sounds", true)
            && prefs.getBoolean(ALMOST_KEY, true)
            && c.getResources().getIdentifier(ALMOST_SOUND, "raw", c.getPackageName()) != 0;
    }

    static void sound(Context c, SharedPreferences prefs, String name) {
        if (activeCue != null) releaseCue(activeCue);
        if (!prefs.getBoolean("game_sounds", true)) return;
        try {
            int id = c.getResources().getIdentifier(name, "raw", c.getPackageName());
            if (id == 0) return;
            MediaPlayer p = MediaPlayer.create(c.getApplicationContext(), id);
            if (p == null) return;
            activeCue = p;
            p.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                public void onCompletion(MediaPlayer m) {
                    releaseCue(m);
                }
            });
            p.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                public boolean onError(MediaPlayer m, int w, int e) {
                    releaseCue(m);
                    return true;
                }
            });
            p.start();
        } catch (RuntimeException ignored) {
            if (activeCue != null) releaseCue(activeCue);
        }
    }
    static void badge(TextView t, String name) {
        Context c = t.getContext();
        int id = c.getResources().getIdentifier(name, "drawable", c.getPackageName());
        if (id == 0) return;
        Drawable d = c.getDrawable(id);
        if (d == null) return;
        int size = ArcadeStyle.dp(c, 20);
        d.setBounds(0, 0, size, size);
        t.setCompoundDrawables(d, null, null, null);
        t.setCompoundDrawablePadding(ArcadeStyle.dp(c, 7));
    }
    private GamePolish() {
    }
}
