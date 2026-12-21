package com.renzy.arcade;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.os.SystemClock;

/** Non-interactive review board. Playback is controlled by the review screen. */
final class ChessReviewBoard extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Bitmap[] pieces = new Bitmap[13];
    private final RectF rect = new RectF();
    private final Path head = new Path();
    private final int light, dark;
    private ChessGame position = new ChessGame();
    private String move = "", arrow = "", quality = "";
    private int balance = 50;
    private String score = "";
    private long animationStart;
    private boolean sliding;

    void evaluation(int fill, String label) {
        balance = fill;
        score = label;
        invalidate();
    }

    ChessReviewBoard(Context context, int theme, int pieceTheme) {
        super(context);
        GamePalette palette = new GamePalette(ArcadeStyle.boardTheme());
        light = palette.chessSquare(theme, true);
        dark = palette.chessSquare(theme, false);
        for (int side : new int[] {-1, 1}) {
            for (int type = 1; type <= 6; type++) {
                String name = (pieceTheme == 0 ? "ch54_" : "arc_piece_")
                    + (side > 0 ? "w" : "b") + type;
                int id = getResources().getIdentifier(name, "drawable", context.getPackageName());
                if (id != 0) {
                    pieces[6 + side * type] = ArcadeBitmapCache.get(getResources(), id, false);
                }
            }
        }
    }

    void show(ChessGame position, String move, String arrow, String quality) {
        int from = square(move, 0), to = square(move, 2);
        sliding = from >= 0 && to >= 0 && this.position.piece(from) != 0
            && position.piece(from) == 0
            && Integer.signum(this.position.piece(from)) == Integer.signum(position.piece(to))
            && position.pliesPlayed() == this.position.pliesPlayed() + 1;
        animationStart = SystemClock.uptimeMillis();
        this.quality = quality;
        this.position = position;
        this.move = move;
        this.arrow = arrow;
        setContentDescription("Review board. " + (position.turn() == 1 ? "White" : "Black")
            + " to move. " + move);
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int height = MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED
            ? width : MeasureSpec.getSize(heightSpec);
        setMeasuredDimension(width, height);
    }

    private int square(String uci, int offset) {
        return uci.length() < 4 ? -1 : ChessGame.square(uci.substring(offset, offset + 2));
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;
        float rail = 30 * density;
        float size = Math.min(getWidth() - rail, getHeight());
        if (size <= 0) return;
        float cell = size / 8f;
        float left = rail + (getWidth() - rail - size) / 2f;
        float top = (getHeight() - size) / 2f;
        int from = square(move, 0), to = square(move, 2);
        float phase = Math.min(1f, (SystemClock.uptimeMillis() - animationStart) / 180f);
        boolean moving = sliding && phase < 1 && to >= 0;
        drawEvaluation(canvas, left, top, size, density);
        for (int i = 0; i < 64; i++) {
            float x = left + i % 8 * cell, y = top + i / 8 * cell;
            paint.setColor((i / 8 + i % 8) % 2 == 0 ? light : dark);
            canvas.drawRect(x, y, x + cell, y + cell, paint);
            if (i == from || i == to) {
                paint.setColor(0xaaf5e85a);
                canvas.drawRect(x, y, x + cell, y + cell, paint);
            }
            int piece = position.piece(i);
            if (piece != 0 && !(moving && i == to)) drawPiece(canvas, piece, x, y, cell);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(cell * .17f);
            paint.setColor(GamePalette.inkFor((i / 8 + i % 8) % 2 == 0 ? light : dark));
            paint.setTextAlign(Paint.Align.LEFT);
            if (i % 8 == 0) canvas.drawText(String.valueOf(8 - i / 8), x + 2, y + cell * .19f, paint);
            if (i / 8 == 7) canvas.drawText(String.valueOf((char) ('a' + i % 8)),
                x + cell * .81f, y + cell * .94f, paint);
        }
        if (moving) {
            float eased = 1 - (1 - phase) * (1 - phase);
            float x = left + (from % 8 + (to % 8 - from % 8) * eased) * cell;
            float y = top + (from / 8 + (to / 8 - from / 8) * eased) * cell;
            drawPiece(canvas, position.piece(to), x, y, cell);
        }
        if (arrow.length() >= 4) drawArrow(canvas, left, top, cell, phase);
        if (!moving && to >= 0 && !quality.isEmpty()) {
            drawQuality(canvas, left, top, cell, to);
        }
        if (moving || (arrow.length() >= 4 && phase < 1)) postInvalidateOnAnimation();
    }

    private void drawEvaluation(Canvas canvas, float left, float top, float size, float density) {
        float w = 17 * density;
        float x = left - 25 * density;
        float labelHeight = 22 * density;
        float start = top + labelHeight;
        float height = Math.max(1, size - labelHeight);
        rect.set(x, start, x + w, start + height);
        paint.setColor(0xff121211);
        canvas.drawRoundRect(rect, 3 * density, 3 * density, paint);
        int saved = canvas.save();
        canvas.clipRect(x, start + height * (100 - balance) / 100f, x + w, start + height);
        paint.setColor(0xffeeeed2);
        canvas.drawRoundRect(rect, 3 * density, 3 * density, paint);
        canvas.restoreToCount(saved);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(9 * density);
        paint.setColor(ArcadeStyle.FG);
        canvas.drawText(score, x + w / 2, top + 13 * density, paint);
    }

    private void drawQuality(Canvas canvas, float left, float top, float cell, int to) {
        int color = 0xff80b64a;
        String symbol = "✓";
        if (quality.equals("Blunder")) {
            color = 0xffbd4541;
            symbol = "??";
        }
        else if (quality.equals("Mistake")) {
            color = 0xffd77e36;
            symbol = "?";
        }
        else if (quality.equals("Inaccuracy")) {
            color = 0xffb59829;
            symbol = "?!";
        }
        else if (quality.equals("Good")) {
            color = 0xff6595b3;
            symbol = "✓";
        }
        float x = left + (to % 8 + .80f) * cell;
        float y = top + (to / 8 + .20f) * cell;
        paint.setColor(color);
        canvas.drawCircle(x, y, cell * .20f, paint);
        paint.setColor(0xffffffff);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(cell * .20f);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        canvas.drawText(symbol, x, y - (paint.ascent() + paint.descent()) / 2, paint);
    }

    private void drawPiece(Canvas canvas, int piece, float x, float y, float cell) {
        Bitmap bitmap = pieces[6 + piece];
        paint.setColor(0xffffffff);
        if (bitmap != null) {
            rect.set(x + cell * .025f, y + cell * .025f,
                x + cell * .975f, y + cell * .975f);
            canvas.drawBitmap(bitmap, null, rect, paint);
            return;
        }
        String glyph = String.valueOf((piece > 0 ? " ♙♘♗♖♕♔" : " ♟♞♝♜♛♚")
            .charAt(Math.abs(piece)));
        paint.setTypeface(Typeface.DEFAULT);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(cell * .8f);
        paint.setColor(piece > 0 ? 0xffffffff : 0xff202020);
        canvas.drawText(glyph, x + cell / 2, y + cell / 2 - (paint.ascent() + paint.descent()) / 2, paint);
    }

    private void drawArrow(Canvas canvas, float left, float top, float cell, float phase) {
        int from = square(arrow, 0), to = square(arrow, 2);
        float x = left + (from % 8 + .5f) * cell, y = top + (from / 8 + .5f) * cell;
        float ex = left + (to % 8 + .5f) * cell, ey = top + (to / 8 + .5f) * cell;
        float length = (float) Math.hypot(ex - x, ey - y);
        if (length == 0) return;
        float ux = (ex - x) / length, uy = (ey - y) / length;
        float bx = ex - ux * cell * .35f, by = ey - uy * cell * .35f;
        paint.setColor(0xff219653);
        paint.setAlpha((int) (221 * Math.max(.1f, phase)));
        paint.setStrokeWidth(cell * .15f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(x, y, bx, by, paint);
        head.reset();
        head.moveTo(ex, ey);
        head.lineTo(bx - uy * cell * .22f, by + ux * cell * .22f);
        head.lineTo(bx + uy * cell * .22f, by - ux * cell * .22f);
        head.close();
        canvas.drawPath(head, paint);
        paint.setAlpha(255);
    }
}
