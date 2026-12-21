package com.renzy.arcade;

import com.renzy.connectfour.RenzyConnectFourEngine;
import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.*;

/** Read-only replay and estimated move analysis; no dependency on live game. */
final class ConnectReviewDialog {
    private final Activity a;
    private final ConnectReview review;
    private final Dialog dialog;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final int fg = ArcadeStyle.FG, muted = ArcadeStyle.MUTED,
        panel = ArcadeStyle.PANEL, lime = ArcadeStyle.ACCENT;
    private TextView progress, info, details, toggle, play;
    private SeekBar timeline;
    private ReviewBoard board;
    private Graph graph;
    private int ply, preview;
    private boolean updating, playing;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!dialog.isShowing()) return;
            if (playing && ply < review.size()) select(ply + 1);
            if (ply == review.size() && playing) {
                playing = false;
                play.setText("Play");
            }
            render();
            ui.postDelayed(this, playing ? 850 : 350);
        }
    };
    static void show(Activity a, ConnectReview review, int difficulty) {
        if (review != null && review.size() > 0 && !a.isFinishing() && !a.isDestroyed())
            new ConnectReviewDialog(a, review, difficulty).open();
    }
    private ConnectReviewDialog(Activity a, ConnectReview review, int difficulty) {
        this.a = a;
        this.review = review;
        dialog = new Dialog(a);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout root = column();
        root.setBackgroundColor(ArcadeStyle.BG);
        root.setPadding(dp(12), dp(12), dp(12), dp(12));
        LinearLayout header = row();
        TextView title = text("CONNECT 4 / REVIEW", 18, fg);
        title.setTypeface(null, Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(button("Close", new Runnable() {
            public void run() {
                dialog.dismiss();
            }
        }));
        root.addView(header);
        progress = text("", 12, muted);
        root.addView(progress);
        int width = a.getResources().getConfiguration().screenWidthDp;
        int height = a.getResources().getConfiguration().screenHeightDp;
        boolean wide = width >= 600 || (width >= 480 && height < 420);
        int boardHeight = wide ? Math.max(220, Math.min(480, height - 210))
                : Math.max(220, Math.min(480, width - 48));
        LinearLayout body = wide ? row() : column();
        root.addView(body, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout visual = column();
        body.addView(visual, wide ? new LinearLayout.LayoutParams(0, -2, 1) : new LinearLayout.LayoutParams(-1, -2));
        board = new ReviewBoard();
        visual.addView(board, new LinearLayout.LayoutParams(-1, dp(boardHeight)));
        graph = new Graph();
        visual.addView(graph, new LinearLayout.LayoutParams(-1, dp(48)));
        LinearLayout analysis = column();
        body.addView(analysis, wide ? new LinearLayout.LayoutParams(0, -2, 1) : new LinearLayout.LayoutParams(-1, -2));
        info = text("", 17, lime);
        info.setTypeface(null, Typeface.BOLD);
        analysis.addView(info);
        details = text("", 13, fg);
        details.setMinLines(3);
        analysis.addView(details);
        LinearLayout compare = row();
        add(compare, "Before", new Runnable() {
            public void run() {
                if (ply > 0) {
                    preview = 1;
                    render();
                }
            }
        });
        add(compare, "Played", new Runnable() {
            public void run() {
                preview = 0;
                render();
            }
        });
        toggle = add(compare, "Best", new Runnable() {
            public void run() {
                if (ply > 0 && ConnectReviewDialog.this.review.analysis(ply-1) != null) {
                    preview = 2;
                    render();
                }
            }
        });
        analysis.addView(compare);
        timeline = new SeekBar(a);
        timeline.setMax(review.size());
        timeline.setContentDescription("Select move in game history");
        timeline.setMinimumHeight(dp(48));
        timeline.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int value, boolean user) {
                if (user && !updating) {
                    stop();
                    select(value);
                }
            }
            public void onStartTrackingTouch(SeekBar s) {
                stop();
            }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        root.addView(timeline);
        LinearLayout controls = row();
        add(controls, "|<", new Runnable() {
            public void run() {
                stop();
                select(0);
            }
        });
        add(controls, "<", new Runnable() {
            public void run() {
                stop();
                select(ply-1);
            }
        });
        play = add(controls, "Play", new Runnable() {
            public void run() {
                if (playing) stop();
                else {
                    if (ply == ConnectReviewDialog.this.review.size()) select(0);
                    playing = true;
                    play.setText("Pause");
                    ui.removeCallbacks(tick);
                    ui.postDelayed(tick, 850);
                }
            }
        });
        add(controls, ">", new Runnable() {
            public void run() {
                stop();
                select(ply+1);
            }
        });
        add(controls, ">|", new Runnable() {
            public void run() {
                stop();
                select(ConnectReviewDialog.this.review.size());
            }
        });
        root.addView(controls);
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        dialog.setContentView(scroll);
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface d) {
                ui.removeCallbacks(tick);
                playing = false;
            }
        });
    }
    private int dp(int n) {
        return ArcadeStyle.dp(a, n);
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(1);
        return l;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(0);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private TextView text(String value, int size, int color) {
        TextView t = new TextView(a);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(4), dp(4), dp(4), dp(4));
        return t;
    }
    private TextView button(String label, final Runnable action) {
        TextView t = text(label, 13, fg);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(48));
        t.setMinWidth(dp(48));
        t.setFocusable(true);
        ArcadeStyle.clickable(t, panel, ArcadeStyle.RAISED, 8);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                action.run();
            }
        });
        return t;
    }
    private TextView add(LinearLayout l, String label, Runnable action) {
        TextView t = button(label, action);
        if ("|<".equals(label)) t.setContentDescription("First move");
        else if ("<".equals(label)) t.setContentDescription("Previous move");
        else if (">".equals(label)) t.setContentDescription("Next move");
        else if (">|".equals(label)) t.setContentDescription("Last move");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(dp(2), dp(3), dp(2), dp(3));
        l.addView(t, lp);
        return t;
    }
    private void open() {
        dialog.show();
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(ArcadeStyle.BG));
            w.setLayout(-1, -1);
        }
        select(0);
        ui.postDelayed(tick, 350);
    }
    private void stop() {
        playing = false;
        play.setText("Play");
    }
    private void select(int p) {
        ply = Math.max(0, Math.min(review.size(), p));
        preview = 0;
        updating = true;
        timeline.setProgress(ply);
        updating = false;
        render();
    }
    private void render() {
        progress.setText("Move " + ply + " / " + review.size() + "     •     Analyzed " + review.ready() + " / "
                + review.size());
        RenzyConnectFourEngine.AnalysisResult result = ply == 0 ? null : review.analysis(ply-1);
        toggle.setEnabled(result != null);
        toggle.setAlpha(result != null ? 1f : .45f);
        if (ply == 0) {
            info.setText("Starting position");
            details.setText(
                    "Browse the match or tap Play.\nScores are bounded engine estimates, not win probabilities.");
        }
        else {
            int col = review.column(ply-1);
            String side = ply % 2 == 1 ? "Red" : "Yellow";
            info.setText(side + " · Column " + (col+1) + " · " + (result == null && review.finished(ply-1) ? "Unavailable" : ConnectReview.label(result,col)));
            details.setText(result == null ? (review.finished(ply-1) ? "Rust analysis unavailable.\nReplay is already available." : "Analysis pending…\nReplay is already available.") :
                "Played " + (col+1) + "   /   Best " + (result.getLine(0).column+1) + "   /   Depth " + result.completedDepth + "\n" +
                "Estimated score: " + result.assessMove(col).score + " vs " + result.getLine(0).score + "\n" + (preview == 2
                        ? "Showing suggested move" : preview == 1 ? "Showing position before move"
                        : "Showing actual move"));
        }
        board.invalidate();
        graph.invalidate();
    }
    private BoardGame shown() {
        BoardGame b = review.position(ply > 0 && preview != 0 ? ply-1 : ply);
        if (ply > 0 && preview == 2) {
            RenzyConnectFourEngine.AnalysisResult result = review.analysis(ply-1);
            if (result != null) b.play(result.getLine(0).column);
        }
        return b;
    }
    private final class ReviewBoard extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        ReviewBoard() {
            super(a);
            setContentDescription("Read-only Connect 4 board");
        }
        protected void onDraw(Canvas c) {
            BoardGame b = shown();
            float unit = Math.min((getWidth()-dp(12))/7f, (getHeight()-dp(12))/6f);
            if (unit <= 0) return;
            float x = (getWidth()-7*unit)/2, y = (getHeight()-6*unit)/2;
            GamePalette palette = new GamePalette(ArcadeStyle.boardTheme());
            p.setColor(palette.frame);
            c.drawRoundRect(x-dp(4), y-dp(4), x+7*unit+dp(4), y+6*unit+dp(4), dp(10), dp(10), p);
            int[] win = b.winningLine();
            for (int i=0;i<42;i++) {
                float cx=x+(i%7+.5f)*unit, cy=y+(i/7+.5f)*unit;
                p.setColor(b.cells[i]==1 ? 0xffef6666 : b.cells[i]==2 ? 0xfff9c96a : palette.cell);
                c.drawCircle(cx,cy,unit*.39f,p);
                boolean mark = i == b.last;
                if (win != null) for (int w:win) if (w == i) mark = true;
                if (mark) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(2));
                    p.setColor(palette.theme.accent);
                    c.drawCircle(cx, cy, unit*.44f, p);
                    p.setStyle(Paint.Style.FILL);
                }
            }
        }
    }
    private final class Graph extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Graph() {
            super(a);
            setContentDescription("Estimated red-side advantage by move; tap to seek");
        }
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), mid = h/2;
            int n = review.size();
            if (n == 0)return;
            p.setColor(panel);
            c.drawRect(0, 0, w, h, p);
            p.setColor(0xff50555e);
            c.drawLine(0, mid, w, mid, p);
            float lastX = 0, lastY = mid;
            boolean prev = false;
            p.setStrokeWidth(dp(2));
            for (int i = 0; i<n; i++) {
                RenzyConnectFourEngine.AnalysisResult r = review.analysis(i);
                if (r == null) {
                    prev = false;
                    continue;
                }
                int score=r.assessMove(review.column(i)).score*(i%2==0?1:-1);
                float x=w*(i+1)/n, y=mid-(float)Math.tanh(score/256.0)*(mid-dp(3));
                p.setColor(lime);
                if (prev)c.drawLine(lastX, lastY, x, y, p);
                c.drawCircle(x, y, dp(2), p);
                prev = true;
                lastX = x;
                lastY = y;
            }
            p.setColor(fg);
            float cursor = w*ply/n;
            c.drawLine(cursor, 0, cursor, h, p);
        }
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE
                    || e.getAction() == MotionEvent.ACTION_UP) {
                stop();
                select(Math.round(e.getX()*review.size()/Math.max(1, getWidth())));
                if (e.getAction() == MotionEvent.ACTION_UP)performClick();
                return true;
            }
            return true;
        }
        public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}
