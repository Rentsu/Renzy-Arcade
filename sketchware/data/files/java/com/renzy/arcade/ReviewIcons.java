package com.renzy.arcade;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Phosphor Icons bold vectors, MIT. Copyright (c) 2023 Phosphor Icons. */
final class ReviewIcons extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int size;
    static final int LEFT = 0;
    static final int RIGHT = 1;
    static final int FIRST = 2;
    static final int LAST = 3;
    static final int PLAY = 4;
    static final int PAUSE = 5;
    static final int BEFORE = 6;
    static final int BEST = 7;
    static final int SUMMARY = 8;
    static final int CLOSE = 9;

    ReviewIcons(int icon, int size) {
        this.size = size;
        paint.setColor(0xffffffff);
        switch (icon) {
            case LEFT:
                path.moveTo(168.49f, 199.51f);
                path.cubicTo(173.18f, 204.20f, 173.18f, 211.82f, 168.49f, 216.51f);
                path.cubicTo(163.80f, 221.20f, 156.18f, 221.20f, 151.49f, 216.51f);
                path.lineTo(71.49f, 136.51f);
                path.cubicTo(69.23f, 134.26f, 67.96f, 131.20f, 67.96f, 128.01f);
                path.cubicTo(67.96f, 124.82f, 69.23f, 121.76f, 71.49f, 119.51f);
                path.lineTo(151.49f, 39.51f);
                path.cubicTo(156.18f, 34.82f, 163.80f, 34.82f, 168.49f, 39.51f);
                path.cubicTo(173.18f, 44.20f, 173.18f, 51.82f, 168.49f, 56.51f);
                path.lineTo(97.00f, 128.00f);
                path.lineTo(168.49f, 199.51f);
                path.close();
                break;
            case RIGHT:
                path.moveTo(184.49f, 136.49f);
                path.lineTo(104.49f, 216.49f);
                path.cubicTo(99.80f, 221.18f, 92.18f, 221.18f, 87.49f, 216.49f);
                path.cubicTo(82.80f, 211.80f, 82.80f, 204.18f, 87.49f, 199.49f);
                path.lineTo(159.00f, 128.00f);
                path.lineTo(87.51f, 56.49f);
                path.cubicTo(82.82f, 51.80f, 82.82f, 44.18f, 87.51f, 39.49f);
                path.cubicTo(92.20f, 34.80f, 99.82f, 34.80f, 104.51f, 39.49f);
                path.lineTo(184.51f, 119.49f);
                path.cubicTo(186.77f, 121.74f, 188.03f, 124.80f, 188.03f, 127.99f);
                path.cubicTo(188.03f, 131.18f, 186.75f, 134.24f, 184.49f, 136.49f);
                path.close();
                break;
            case FIRST:
                path.moveTo(201.75f, 30.52f);
                path.cubicTo(195.39f, 26.99f, 187.62f, 27.20f, 181.45f, 31.05f);
                path.lineTo(68.00f, 102.00f);
                path.lineTo(68.00f, 40.00f);
                path.cubicTo(68.00f, 33.37f, 62.63f, 28.00f, 56.00f, 28.00f);
                path.cubicTo(49.37f, 28.00f, 44.00f, 33.37f, 44.00f, 40.00f);
                path.lineTo(44.00f, 216.00f);
                path.cubicTo(44.00f, 222.63f, 49.37f, 228.00f, 56.00f, 228.00f);
                path.cubicTo(62.63f, 228.00f, 68.00f, 222.63f, 68.00f, 216.00f);
                path.lineTo(68.00f, 154.00f);
                path.lineTo(181.45f, 225.00f);
                path.cubicTo(187.60f, 228.82f, 195.34f, 229.02f, 201.67f, 225.51f);
                path.cubicTo(208.01f, 222.01f, 211.96f, 215.36f, 212.00f, 208.12f);
                path.lineTo(212.00f, 47.88f);
                path.cubicTo(211.99f, 40.66f, 208.07f, 34.01f, 201.75f, 30.52f);
                path.close();
                path.moveTo(188.00f, 200.73f);
                path.lineTo(71.70f, 128.00f);
                path.lineTo(188.00f, 55.27f);
                path.lineTo(188.00f, 200.73f);
                path.close();
                break;
            case LAST:
                path.moveTo(200.00f, 28.00f);
                path.cubicTo(193.37f, 28.00f, 188.00f, 33.37f, 188.00f, 40.00f);
                path.lineTo(188.00f, 102.00f);
                path.lineTo(74.55f, 31.00f);
                path.cubicTo(68.40f, 27.18f, 60.66f, 26.98f, 54.33f, 30.49f);
                path.cubicTo(47.99f, 33.99f, 44.04f, 40.64f, 44.00f, 47.88f);
                path.lineTo(44.00f, 208.12f);
                path.cubicTo(44.04f, 215.36f, 47.99f, 222.01f, 54.33f, 225.51f);
                path.cubicTo(60.66f, 229.02f, 68.40f, 228.82f, 74.55f, 225.00f);
                path.lineTo(188.00f, 154.00f);
                path.lineTo(188.00f, 216.00f);
                path.cubicTo(188.00f, 222.63f, 193.37f, 228.00f, 200.00f, 228.00f);
                path.cubicTo(206.63f, 228.00f, 212.00f, 222.63f, 212.00f, 216.00f);
                path.lineTo(212.00f, 40.00f);
                path.cubicTo(212.00f, 33.37f, 206.63f, 28.00f, 200.00f, 28.00f);
                path.close();
                path.moveTo(68.00f, 200.73f);
                path.lineTo(68.00f, 55.27f);
                path.lineTo(184.30f, 128.00f);
                path.lineTo(68.00f, 200.73f);
                path.close();
                break;
            case PLAY:
                path.moveTo(234.49f, 111.07f);
                path.lineTo(90.41f, 22.94f);
                path.cubicTo(84.26f, 19.19f, 76.57f, 19.04f, 70.27f, 22.54f);
                path.cubicTo(63.98f, 26.05f, 60.05f, 32.67f, 60.00f, 39.87f);
                path.lineTo(60.00f, 216.13f);
                path.cubicTo(60.05f, 223.33f, 63.98f, 229.95f, 70.27f, 233.46f);
                path.cubicTo(76.57f, 236.96f, 84.26f, 236.81f, 90.41f, 233.06f);
                path.lineTo(234.49f, 144.93f);
                path.cubicTo(240.40f, 141.33f, 244.00f, 134.92f, 244.00f, 128.00f);
                path.cubicTo(244.00f, 121.08f, 240.40f, 114.67f, 234.49f, 111.07f);
                path.lineTo(234.49f, 111.07f);
                path.close();
                path.moveTo(84.00f, 208.85f);
                path.lineTo(84.00f, 47.15f);
                path.lineTo(216.16f, 128.00f);
                path.lineTo(84.00f, 208.85f);
                path.close();
                break;
            case PAUSE:
                path.moveTo(200.00f, 28.00f);
                path.lineTo(160.00f, 28.00f);
                path.cubicTo(148.95f, 28.00f, 140.00f, 36.95f, 140.00f, 48.00f);
                path.lineTo(140.00f, 208.00f);
                path.cubicTo(140.00f, 219.05f, 148.95f, 228.00f, 160.00f, 228.00f);
                path.lineTo(200.00f, 228.00f);
                path.cubicTo(211.05f, 228.00f, 220.00f, 219.05f, 220.00f, 208.00f);
                path.lineTo(220.00f, 48.00f);
                path.cubicTo(220.00f, 36.95f, 211.05f, 28.00f, 200.00f, 28.00f);
                path.close();
                path.moveTo(196.00f, 204.00f);
                path.lineTo(164.00f, 204.00f);
                path.lineTo(164.00f, 52.00f);
                path.lineTo(196.00f, 52.00f);
                path.lineTo(196.00f, 204.00f);
                path.close();
                path.moveTo(96.00f, 28.00f);
                path.lineTo(56.00f, 28.00f);
                path.cubicTo(44.95f, 28.00f, 36.00f, 36.95f, 36.00f, 48.00f);
                path.lineTo(36.00f, 208.00f);
                path.cubicTo(36.00f, 219.05f, 44.95f, 228.00f, 56.00f, 228.00f);
                path.lineTo(96.00f, 228.00f);
                path.cubicTo(107.05f, 228.00f, 116.00f, 219.05f, 116.00f, 208.00f);
                path.lineTo(116.00f, 48.00f);
                path.cubicTo(116.00f, 36.95f, 107.05f, 28.00f, 96.00f, 28.00f);
                path.close();
                path.moveTo(92.00f, 204.00f);
                path.lineTo(60.00f, 204.00f);
                path.lineTo(60.00f, 52.00f);
                path.lineTo(92.00f, 52.00f);
                path.lineTo(92.00f, 204.00f);
                path.close();
                break;
            case BEFORE:
                path.moveTo(236.00f, 144.00f);
                path.cubicTo(235.96f, 181.54f, 205.54f, 211.96f, 168.00f, 212.00f);
                path.lineTo(80.00f, 212.00f);
                path.cubicTo(73.37f, 212.00f, 68.00f, 206.63f, 68.00f, 200.00f);
                path.cubicTo(68.00f, 193.37f, 73.37f, 188.00f, 80.00f, 188.00f);
                path.lineTo(168.00f, 188.00f);
                path.cubicTo(192.30f, 188.00f, 212.00f, 168.30f, 212.00f, 144.00f);
                path.cubicTo(212.00f, 119.70f, 192.30f, 100.00f, 168.00f, 100.00f);
                path.lineTo(61.00f, 100.00f);
                path.lineTo(88.52f, 127.51f);
                path.cubicTo(93.21f, 132.20f, 93.21f, 139.82f, 88.52f, 144.51f);
                path.cubicTo(83.83f, 149.20f, 76.21f, 149.20f, 71.52f, 144.51f);
                path.lineTo(23.52f, 96.51f);
                path.cubicTo(21.26f, 94.26f, 19.99f, 91.20f, 19.99f, 88.01f);
                path.cubicTo(19.99f, 84.82f, 21.26f, 81.76f, 23.52f, 79.51f);
                path.lineTo(71.52f, 31.51f);
                path.cubicTo(76.21f, 26.82f, 83.83f, 26.82f, 88.52f, 31.51f);
                path.cubicTo(93.21f, 36.20f, 93.21f, 43.82f, 88.52f, 48.51f);
                path.lineTo(61.00f, 76.00f);
                path.lineTo(168.00f, 76.00f);
                path.cubicTo(205.54f, 76.04f, 235.96f, 106.46f, 236.00f, 144.00f);
                path.close();
                break;
            case BEST:
                path.moveTo(180.00f, 232.00f);
                path.cubicTo(180.00f, 238.63f, 174.63f, 244.00f, 168.00f, 244.00f);
                path.lineTo(88.00f, 244.00f);
                path.cubicTo(81.37f, 244.00f, 76.00f, 238.63f, 76.00f, 232.00f);
                path.cubicTo(76.00f, 225.37f, 81.37f, 220.00f, 88.00f, 220.00f);
                path.lineTo(168.00f, 220.00f);
                path.cubicTo(174.63f, 220.00f, 180.00f, 225.37f, 180.00f, 232.00f);
                path.close();
                path.moveTo(220.00f, 104.00f);
                path.cubicTo(220.07f, 132.25f, 207.09f, 158.96f, 184.83f, 176.35f);
                path.cubicTo(181.81f, 178.65f, 180.03f, 182.21f, 180.00f, 186.00f);
                path.lineTo(180.00f, 188.00f);
                path.cubicTo(180.00f, 199.05f, 171.05f, 208.00f, 160.00f, 208.00f);
                path.lineTo(96.00f, 208.00f);
                path.cubicTo(84.95f, 208.00f, 76.00f, 199.05f, 76.00f, 188.00f);
                path.lineTo(76.00f, 186.00f);
                path.cubicTo(76.00f, 182.27f, 74.26f, 178.76f, 71.30f, 176.49f);
                path.cubicTo(49.10f, 159.20f, 36.08f, 132.66f, 36.00f, 104.52f);
                path.cubicTo(35.73f, 54.69f, 76.00f, 13.20f, 125.79f, 12.00f);
                path.cubicTo(150.57f, 11.40f, 174.54f, 20.83f, 192.28f, 38.15f);
                path.cubicTo(210.01f, 55.47f, 220.01f, 79.21f, 220.00f, 104.00f);
                path.close();
                path.moveTo(196.00f, 104.00f);
                path.cubicTo(196.01f, 85.68f, 188.62f, 68.12f, 175.50f, 55.32f);
                path.cubicTo(162.39f, 42.52f, 144.67f, 35.56f, 126.35f, 36.00f);
                path.cubicTo(89.56f, 36.88f, 59.80f, 67.55f, 60.00f, 104.38f);
                path.cubicTo(60.07f, 125.18f, 69.69f, 144.79f, 86.10f, 157.57f);
                path.cubicTo(94.35f, 163.94f, 99.43f, 173.59f, 100.00f, 184.00f);
                path.lineTo(156.10f, 184.00f);
                path.cubicTo(156.68f, 173.57f, 161.75f, 163.90f, 170.00f, 157.49f);
                path.cubicTo(186.46f, 144.63f, 196.05f, 124.89f, 196.00f, 104.00f);
                path.close();
                path.moveTo(175.93f, 98.68f);
                path.cubicTo(173.76f, 80.36f, 161.40f, 64.86f, 144.02f, 58.68f);
                path.cubicTo(137.83f, 56.66f, 131.15f, 59.94f, 128.98f, 66.09f);
                path.cubicTo(126.81f, 72.23f, 129.93f, 78.98f, 136.02f, 81.30f);
                path.cubicTo(144.75f, 84.36f, 150.99f, 92.11f, 152.11f, 101.30f);
                path.cubicTo(152.84f, 107.89f, 158.77f, 112.64f, 165.36f, 111.91f);
                path.cubicTo(171.95f, 111.18f, 176.70f, 105.25f, 175.97f, 98.66f);
                path.lineTo(175.93f, 98.68f);
                path.close();
                break;
            case SUMMARY:
                path.moveTo(224.00f, 196.00f);
                path.lineTo(220.00f, 196.00f);
                path.lineTo(220.00f, 40.00f);
                path.cubicTo(220.00f, 33.37f, 214.63f, 28.00f, 208.00f, 28.00f);
                path.lineTo(152.00f, 28.00f);
                path.cubicTo(145.37f, 28.00f, 140.00f, 33.37f, 140.00f, 40.00f);
                path.lineTo(140.00f, 76.00f);
                path.lineTo(96.00f, 76.00f);
                path.cubicTo(89.37f, 76.00f, 84.00f, 81.37f, 84.00f, 88.00f);
                path.lineTo(84.00f, 124.00f);
                path.lineTo(48.00f, 124.00f);
                path.cubicTo(41.37f, 124.00f, 36.00f, 129.37f, 36.00f, 136.00f);
                path.lineTo(36.00f, 196.00f);
                path.lineTo(32.00f, 196.00f);
                path.cubicTo(25.37f, 196.00f, 20.00f, 201.37f, 20.00f, 208.00f);
                path.cubicTo(20.00f, 214.63f, 25.37f, 220.00f, 32.00f, 220.00f);
                path.lineTo(224.00f, 220.00f);
                path.cubicTo(230.63f, 220.00f, 236.00f, 214.63f, 236.00f, 208.00f);
                path.cubicTo(236.00f, 201.37f, 230.63f, 196.00f, 224.00f, 196.00f);
                path.close();
                path.moveTo(164.00f, 52.00f);
                path.lineTo(196.00f, 52.00f);
                path.lineTo(196.00f, 196.00f);
                path.lineTo(164.00f, 196.00f);
                path.lineTo(164.00f, 52.00f);
                path.close();
                path.moveTo(108.00f, 100.00f);
                path.lineTo(140.00f, 100.00f);
                path.lineTo(140.00f, 196.00f);
                path.lineTo(108.00f, 196.00f);
                path.lineTo(108.00f, 100.00f);
                path.close();
                path.moveTo(60.00f, 148.00f);
                path.lineTo(84.00f, 148.00f);
                path.lineTo(84.00f, 196.00f);
                path.lineTo(60.00f, 196.00f);
                path.lineTo(60.00f, 148.00f);
                path.close();
                break;
            case CLOSE:
                path.moveTo(208.49f, 191.51f);
                path.cubicTo(213.18f, 196.20f, 213.18f, 203.82f, 208.49f, 208.51f);
                path.cubicTo(203.80f, 213.20f, 196.18f, 213.20f, 191.49f, 208.51f);
                path.lineTo(128.00f, 145.00f);
                path.lineTo(64.49f, 208.49f);
                path.cubicTo(59.80f, 213.18f, 52.18f, 213.18f, 47.49f, 208.49f);
                path.cubicTo(42.80f, 203.80f, 42.80f, 196.18f, 47.49f, 191.49f);
                path.lineTo(111.00f, 128.00f);
                path.lineTo(47.51f, 64.49f);
                path.cubicTo(42.82f, 59.80f, 42.82f, 52.18f, 47.51f, 47.49f);
                path.cubicTo(52.20f, 42.80f, 59.82f, 42.80f, 64.51f, 47.49f);
                path.lineTo(128.00f, 111.00f);
                path.lineTo(191.51f, 47.48f);
                path.cubicTo(196.20f, 42.79f, 203.82f, 42.79f, 208.51f, 47.48f);
                path.cubicTo(213.20f, 52.17f, 213.20f, 59.79f, 208.51f, 64.48f);
                path.lineTo(145.00f, 128.00f);
                path.lineTo(208.49f, 191.51f);
                path.close();
                break;
        }
    }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        float scale = Math.min(bounds.width(), bounds.height()) / 256f;
        int saved = canvas.save();
        canvas.translate(bounds.exactCenterX() - 128 * scale,
            bounds.exactCenterY() - 128 * scale);
        canvas.scale(scale, scale);
        canvas.drawPath(path, paint);
        canvas.restoreToCount(saved);
    }

    @Override public int getIntrinsicWidth() {
        return size;
    }
    @Override public int getIntrinsicHeight() {
        return size;
    }
    @Override public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
        invalidateSelf();
    }
    @Override public void setColorFilter(ColorFilter filter) {
        paint.setColorFilter(filter);
        invalidateSelf();
    }
    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
