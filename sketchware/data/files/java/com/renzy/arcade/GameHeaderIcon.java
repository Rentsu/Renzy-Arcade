package com.renzy.arcade;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Density-independent, centered gameplay control icons. */
final class GameHeaderIcon extends Drawable {
    static final int BACK = 0;
    static final int PAUSE = 1;
    static final int PLAY = 2;
    static final int SETTINGS = 3;

    private final int kind, color, size;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    GameHeaderIcon(int kind, int color, int size) {
        this.kind = kind;
        this.color = color;
        this.size = size;
        paint.setColor(color);
        paint.setStrokeWidth(2.2f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        if (kind == PLAY) {
            path.moveTo(8, 5);
            path.lineTo(19, 12);
            path.lineTo(8, 19);
            path.close();
        }
    }

    boolean matches(int kind, int color, int size) {
        return this.kind == kind && this.color == color && this.size == size;
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        int saved = canvas.save();
        canvas.translate(bounds.left, bounds.top);
        canvas.scale(bounds.width() / 24f, bounds.height() / 24f);
        paint.setStyle(Paint.Style.STROKE);
        switch (kind) {
            case BACK:
                canvas.drawLine(4, 12, 20, 12, paint);
                canvas.drawLine(4, 12, 11, 5, paint);
                canvas.drawLine(4, 12, 11, 19, paint);
                break;
            case PAUSE:
                canvas.drawLine(9, 5, 9, 19, paint);
                canvas.drawLine(15, 5, 15, 19, paint);
                break;
            case PLAY:
                paint.setStyle(Paint.Style.FILL);
                canvas.drawPath(path, paint);
                break;
            case SETTINGS:
                canvas.drawCircle(12, 12, 7, paint);
                canvas.drawCircle(12, 12, 2.5f, paint);
                for (int i = 0; i < 8; i++) {
                    canvas.save();
                    canvas.rotate(i * 45, 12, 12);
                    canvas.drawLine(12, 2.5f, 12, 5, paint);
                    canvas.restore();
                }
                break;
            default:
                break;
        }
        canvas.restoreToCount(saved);
    }

    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
        invalidateSelf();
    }
    @Override public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }
}
