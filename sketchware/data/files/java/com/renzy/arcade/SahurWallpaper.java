package com.renzy.arcade;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;

import java.lang.ref.WeakReference;

/** Optional local image, uniformly dimmed so the existing text remains legible. */
final class SahurWallpaper extends Drawable {
    private static WeakReference<Bitmap> cached = new WeakReference<Bitmap>(null);
    private final Bitmap image;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();

    private SahurWallpaper(Bitmap image) {
        this.image = image;
    }

    static boolean apply(View view) {
        if (ArcadeStyle.theme() == ArcadeTheme.SAHUR) {
            Bitmap image = cached.get();
            if (image == null) {
                Context context = view.getContext();
                int id = context.getResources().getIdentifier("arcade_sahur", "drawable",
                    context.getPackageName());
                if (id != 0) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inJustDecodeBounds = true;
                    BitmapFactory.decodeResource(context.getResources(), id, options);
                    options.inJustDecodeBounds = false;
                    options.inScaled = false;
                    options.inSampleSize = 1;
                    while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 1600) {
                        options.inSampleSize *= 2;
                    }
                    image = BitmapFactory.decodeResource(context.getResources(), id, options);
                    if (image != null) cached = new WeakReference<Bitmap>(image);
                }
            }
            if (image != null) {
                view.setBackground(new SahurWallpaper(image));
                return true;
            }
        }
        view.setBackgroundColor(ArcadeStyle.BG);
        return false;
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        canvas.drawColor(ArcadeTheme.SAHUR.bg);
        float scale = Math.min((float) bounds.width() / image.getWidth(),
            (float) bounds.height() / image.getHeight());
        float width = image.getWidth() * scale;
        float height = image.getHeight() * scale;
        destination.set(bounds.exactCenterX() - width / 2, bounds.exactCenterY() - height / 2,
            bounds.exactCenterX() + width / 2, bounds.exactCenterY() + height / 2);
        canvas.drawBitmap(image, null, destination, paint);
        // A 75% black scrim limits even white pixels to #3f3f3f.
        canvas.drawColor(0xc0000000);
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
