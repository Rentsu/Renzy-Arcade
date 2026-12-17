package com.renzy.arcade;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.MotionEvent;
import android.view.View;

/** Scrubbable graph of recorded White-perspective engine scores. */
final class ReviewGraph extends View {
    interface Selection {
        void select(int ply);
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final Path area = new Path();
    private final float[] values;
    private final Selection selection;
    private int ply;

    ReviewGraph(Context context, ChessReview.Report report, int total, Selection selection) {
        super(context);
        this.selection = selection;
        values = new float[total + 1];
        update(report);
        setContentDescription("Evaluation graph. Tap or drag to select a move.");
    }

    private int known;

    void update(ChessReview.Report report) {
        known = report.entries.size();
        if (known > 0) {
            ChessReview.Entry opening = report.entries.get(0);
            values[0] = opening.bestScore.comparable() * opening.side;
            for (int i = 1; i <= known; i++) {
                ChessReview.Entry e = report.entries.get(i - 1);
                values[i] = e.actualScore.comparable() * e.side;
            }
        }
        invalidate();
    }

    void select(int ply) {
        this.ply = ply;
        invalidate();
    }

    private float x(int i) {
        return 8 + (getWidth() - 16f) * i / (values.length - 1);
    }

    private float y(int i) {
        float mid = getHeight() / 2f;
        return mid - (mid - 8) * (float) Math.tanh(values[i] / 400.0);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() < 20 || getHeight() < 20) return;
        float mid = getHeight() / 2f;
        paint.setColor(0xff54524e);
        paint.setStrokeWidth(1);
        canvas.drawLine(8, mid, getWidth() - 8, mid, paint);
        if (known > 0) {
            line.reset();
            area.reset();
            line.moveTo(x(0), y(0));
            area.moveTo(x(0), mid);
            area.lineTo(x(0), y(0));
            for (int i = 1; i <= known; i++) {
                line.lineTo(x(i), y(i));
                area.lineTo(x(i), y(i));
            }
            area.lineTo(x(known), mid);
            area.close();
            paint.setColor(0x446da34a);
            canvas.drawPath(area, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.5f);
            paint.setColor(0xffe0e7d7);
            canvas.drawPath(line, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        paint.setColor(0xff98c95d);
        canvas.drawLine(x(ply), 4, x(ply), getHeight() - 4, paint);
        if (known > 0 && ply <= known) canvas.drawCircle(x(ply), y(ply), 5, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE
                || action == MotionEvent.ACTION_UP) {
            float fraction = (event.getX() - 8) / Math.max(1, getWidth() - 16f);
            int index = Math.round(fraction * (values.length - 1));
            selection.select(Math.max(0, Math.min(index, values.length - 1)));
            if (action == MotionEvent.ACTION_UP) performClick();
            return true;
        }
        return action == MotionEvent.ACTION_CANCEL || super.onTouchEvent(event);
    }

    @Override public boolean performClick() {
        return super.performClick();
    }
}
