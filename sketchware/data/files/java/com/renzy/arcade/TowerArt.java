package com.renzy.arcade;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.widget.TextView;
import java.util.HashMap;
import java.util.HashSet;

final class TowerArt {
    private final Context c;
    private final HashMap<String, Bitmap> bitmaps = new HashMap<String, Bitmap>();
    private final HashMap<String, Integer> ids = new HashMap<String, Integer>();
    private final HashSet<Integer> loaded = new HashSet<Integer>();
    private SoundPool pool;
    private final RectF dest = new RectF();
    private final int[] streams = new int[3];
    private int nextStream;
    boolean enabled;
    TowerArt(Context c, boolean enabled) {
        this.c = c;
        this.enabled = enabled;
        String[] names = {
            "td_map_0", "td_map_1", "td_map_2", "td_tower_0", "td_tower_1", "td_tower_2", "td_enemy_0",
                "td_enemy_1", "td_enemy_2", "td_enemy_3", "td_entry", "td_core", "td_flash", "td_coin",
                "td_panel_green", "td_panel_blue", "td_panel_yellow", "td_panel_grey", "td_bar_green",
                "td_bar_grey", "td_bar_blue"
        };
        for (String name:names) {
            int id = c.getResources().getIdentifier(name, "drawable", c.getPackageName());
            if (id != 0) {
                Bitmap b = ArcadeBitmapCache.get(c.getResources(), id, false);
                if (b != null) bitmaps.put(name, b);
            }
        }
        try {
            pool = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()).build();
            pool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
                public void onLoadComplete(SoundPool p, int id, int status) {
                    if (status == 0) loaded.add(id);
                }
            });
            String[] s = {
                "select", "place", "upgrade", "sell", "wave", "clear", "error", "result", "toggle"
            };
            for (String name:s) {
                int id = c.getResources().getIdentifier("td_"+name, "raw", c.getPackageName());
                try {
                    int sample;
                    if (id != 0) sample = pool.load(c, id, 1);
                    else {
                        AssetFileDescriptor fd = c.getAssets().openFd("tower_audio/td_"+name+".ogg");
                        try {
                            sample = pool.load(fd, 1);
                        } finally {
                            fd.close();
                        }
                    }
                    if (sample != 0) ids.put(name, sample);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
    }
    Bitmap get(String name) {
        return bitmaps.get(name);
    }
    boolean draw(Canvas canvas, String name, float x, float y, float w, float h, Paint paint) {
        Bitmap b = get(name);
        if (b == null) return false;
        paint.setColor(Color.WHITE);
        paint.setAlpha(255);
        paint.setStyle(Paint.Style.FILL);
        paint.setFilterBitmap(true);
        dest.set(x, y, x+w, y+h);
        canvas.drawBitmap(b, null, dest, paint);
        return true;
    }
    Drawable drawable(String name) {
        Bitmap b = get(name);
        return b == null ? null:new BitmapDrawable(c.getResources(), b);
    }
    void icon(TextView t, String name, int size) {
        Drawable d = drawable(name);
        if (d != null) {
            d.setBounds(0, 0, size, size);
            t.setCompoundDrawables(null, d, null, null);
            t.setCompoundDrawablePadding(0);
        }
    }
    void play(String name) {
        Integer id = ids.get(name);
        if (enabled && pool != null && id != null && loaded.contains(id)) {
            if (streams[nextStream] != 0) pool.stop(streams[nextStream]);
            streams[nextStream] = pool.play(id, .65f, .65f, 1, 0, 1f);
            nextStream = (nextStream + 1) % streams.length;
        }
    }
    void stop() {
        if (pool == null) return;
        for (int i = 0; i < streams.length; i++) {
            if (streams[i] != 0) pool.stop(streams[i]);
            streams[i] = 0;
        }
    }
    void release() {
        if (pool != null) {
            pool.release();
            pool = null;
        }
        loaded.clear();
    }
}
