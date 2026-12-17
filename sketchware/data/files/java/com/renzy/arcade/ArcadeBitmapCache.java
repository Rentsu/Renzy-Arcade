package com.renzy.arcade;

import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

/** Bounded shared resource cache. Views own their references; never recycle on eviction. */
final class ArcadeBitmapCache {
    static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final LruCache<Long, Bitmap> CACHE = new LruCache<Long, Bitmap>(MAX_BYTES) {
        @Override protected int sizeOf(Long key, Bitmap value) {
            return value.getAllocationByteCount();
        }
    };
    private static Resources resources;
    private static Configuration configuration;
    private static int density;

    static synchronized Bitmap get(Resources res, int id, boolean scaled) {
        if (id == 0) return null;
        int dpi = res.getDisplayMetrics().densityDpi;
        if (resources != res || configuration == null || !configuration.equals(res.getConfiguration())
                || density != dpi) {
            CACHE.evictAll();
            resources = res;
            configuration = new Configuration(res.getConfiguration());
            density = dpi;
        }
        long key = ((long) id << 1) | (scaled ? 1L : 0L);
        Bitmap result = CACHE.get(key);
        if (result != null && !result.isRecycled()) return result;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = scaled;
        result = BitmapFactory.decodeResource(res, id, options);
        if (result != null && result.getAllocationByteCount() <= MAX_BYTES) CACHE.put(key, result);
        return result;
    }
    private ArcadeBitmapCache() { }
}
