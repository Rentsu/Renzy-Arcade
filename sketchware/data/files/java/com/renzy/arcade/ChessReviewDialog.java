package com.renzy.arcade;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.text.TextUtils;
import android.os.Handler;
import android.os.Looper;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;

/** Fixed-screen post-match review. The original match remains read-only. */
final class ChessReviewDialog {

    private final Activity activity;
    private final Dialog dialog;
    private final LinearLayout content;
    private final TextView state;
    private final ImageButton summary;
    private final int boardTheme, pieceTheme;
    private final String whiteName, blackName;
    private ChessReviewCache cache;
    private List<String> moves;
    private String lastError = "";
    private ChessReview.Report report;
    private ChessReplay replay;
    private ChessReviewBoard board;
    private TextView moveTitle, detail, whitePlayer, blackPlayer, eval;
    private ImageButton beforeButton, bestButton, first, previous, next, last;
    private ReviewGraph graph;
    private TextView accuracy, moveStrip;
    private final TextView[] moveCells = new TextView[3];
    private ImageButton autoplay;
    private String[] labels, bestLabels;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean playing;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!visible() || !playing) {
                stopPlaying();
                return;
            }
            if (ply >= moves.size()) {
                stopPlaying();
                return;
            }
            select(ply + 1);
            if (ply >= moves.size()) stopPlaying();
            else handler.postDelayed(this, 950);
        }
    };
    private SeekBar timeline;
    private int ply, mode;
    private boolean updating;

    static void show(Activity activity, ChessReviewCache cache, String history, String fen,
        int boardTheme, int pieceTheme, String whiteName, String blackName) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        new ChessReviewDialog(activity, boardTheme, pieceTheme, whiteName, blackName)
            .start(cache, history, fen);
    }

    private int dp(int n) {
        return ArcadeStyle.dp(activity, n);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(activity);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    /** Vector icons adapted from the MIT-licensed Phosphor library. */
    private ImageButton icon(int resource, String label, View.OnClickListener listener) {
        ImageButton button = new ImageButton(activity);
        button.setImageDrawable(new ReviewIcons(resource, dp(24)));
        button.setColorFilter(ArcadeStyle.FG);
        button.setScaleType(ImageView.ScaleType.FIT_CENTER);
        button.setPadding(dp(12), dp(10), dp(12), dp(10));
        button.setContentDescription(label);
        if (Build.VERSION.SDK_INT >= 26) button.setTooltipText(label);
        ArcadeStyle.clickable(button, ArcadeStyle.PANEL, ArcadeStyle.PANEL, 10);
        button.setOnClickListener(listener);
        return button;
    }

    private void addIcon(LinearLayout row, ImageButton button) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1);
        p.setMargins(dp(2), 0, dp(2), 0);
        row.addView(button, p);
    }

    private ChessReviewDialog(Activity activity, int boardTheme, int pieceTheme,
        String whiteName, String blackName) {
        this.activity = activity;
        this.boardTheme = boardTheme;
        this.pieceTheme = pieceTheme;
        this.whiteName = whiteName;
        this.blackName = blackName;
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout base = column();
        base.setPadding(dp(4), dp(4), dp(4), dp(4));
        base.setBackgroundColor(ArcadeStyle.BG);
        LinearLayout header = row();
        header.addView(icon(ReviewIcons.CLOSE, "Close review",
            new View.OnClickListener() {
                public void onClick(View v) {
                    dialog.dismiss();
                }
            }), new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = text("Game Review", 18, ArcadeStyle.FG, true);
        title.setGravity(Gravity.CENTER);
        header.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
        summary = icon(ReviewIcons.SUMMARY, "Match summary",
            new View.OnClickListener() {
                public void onClick(View v) {
                    if (report != null) showSummary();
                }
            });
        enabled(summary, false);
        header.addView(summary, new LinearLayout.LayoutParams(dp(48), dp(48)));
        base.addView(header, new LinearLayout.LayoutParams(-1, dp(48)));
        state = text("", 12, ArcadeStyle.MUTED, false);
        state.setGravity(Gravity.CENTER);
        state.setSingleLine(true);
        base.addView(state, new LinearLayout.LayoutParams(-1, dp(22)));
        content = column();
        base.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));
        dialog.setContentView(base);
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            public void onDismiss(DialogInterface d) {
                stopPlaying();
                handler.removeCallbacks(updates);
            }
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(ArcadeStyle.BG));
            window.setLayout(-1, -1);
        }
    }

    private boolean visible() {
        return dialog.isShowing() && !activity.isFinishing() && !activity.isDestroyed();
    }

    private void start(ChessReviewCache cache, String history, String fen) {
        this.cache = cache;
        try {
            moves = ChessReview.replay(history, fen);
            replay = new ChessReplay(moves, fen);
            cache.offer(history, fen);
            report = cache.snapshot();
            render();
            updateStatus();
            handler.post(updates);
        } catch (Exception e) {
            state.setText(e.getMessage() == null ? "Review unavailable" : e.getMessage());
        }
    }

    private final Runnable updates = new Runnable() {
        public void run() {
            if (!visible() || report == null) return;
            ChessReview.Report latest = cache.snapshot();
            String error = cache.error();
            if (latest.entries.size() != report.entries.size() || !error.equals(lastError)) {
                report = latest;
                lastError = error;
                for (int i = 0; i < report.entries.size(); i++) {
                    if (bestLabels[i] == null) {
                        bestLabels[i] = ReviewNotation.san(replay.position(i), report.entries.get(i).best);
                    }
                }
                graph.update(report);
                accuracy.setText(accuracyText());
                updateStatus();
                refresh();
            }
            if (report.entries.size() < moves.size() && error.isEmpty()) {
                handler.postDelayed(this, 350);
            }
        }
    };

    private void updateStatus() {
        int done = report.entries.size();
        lastError = cache.error();
        state.setText(!lastError.isEmpty() ? lastError : "Evaluated " + done + " / " + moves.size());
        state.setVisibility(done == moves.size() ? View.GONE : View.VISIBLE);
        enabled(summary, done > 0);
    }

    private String accuracyText() {
        return (report.entries.size() < moves.size() ? "Partial · " : "")
            + "White " + accuracy(1) + "    ·    Black " + accuracy(-1);
    }

    private TextView player(String name) {
        TextView player = text(name, 15, ArcadeStyle.FG, true);
        player.setGravity(Gravity.CENTER_VERTICAL);
        player.setSingleLine(true);
        player.setEllipsize(TextUtils.TruncateAt.END);
        player.setPadding(dp(8), 0, dp(8), 0);
        return player;
    }

    private void panel(LinearLayout view) {
        view.setBackground(ArcadeStyle.panel(activity, ArcadeStyle.PANEL, ArcadeStyle.PANEL, 10));
        view.setPadding(dp(8), dp(5), dp(8), dp(5));
    }

    private String accuracy(int side) {
        double sum = 0;
        int count = 0;
        for (ChessReview.Entry e : report.entries) {
            if (e.side != side) continue;
            sum += 100 * Math.exp(-e.loss / 150.0);
            count++;
        }
        return count == 0 ? "—" : String.format(Locale.US, "%.1f%%", sum / count);
    }

    private void render() {
        enabled(summary, !report.entries.isEmpty());
        content.removeAllViews();
        boolean wide = activity.getResources().getConfiguration().screenWidthDp
            > activity.getResources().getConfiguration().screenHeightDp;
        labels = new String[moves.size()];
        bestLabels = new String[labels.length];
        for (int i = 0; i < labels.length; i++) {
            ChessGame before = replay.position(i);
            labels[i] = ReviewNotation.san(before, moves.get(i));
            if (i < report.entries.size()) {
                bestLabels[i] = ReviewNotation.san(before, report.entries.get(i).best);
            }
        }

        LinearLayout shell = column();
        content.setOrientation(LinearLayout.VERTICAL);
        content.addView(shell, new LinearLayout.LayoutParams(-1, -1));
        LinearLayout main = wide ? row() : column();
        shell.addView(main, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout game = column();
        blackPlayer = player(blackName);
        game.addView(blackPlayer, new LinearLayout.LayoutParams(-1, dp(24)));
        board = new ChessReviewBoard(activity, boardTheme, pieceTheme);
        game.addView(board, new LinearLayout.LayoutParams(-1, 0, 1));
        whitePlayer = player(whiteName);
        game.addView(whitePlayer, new LinearLayout.LayoutParams(-1, dp(24)));
        if (wide) main.addView(game, new LinearLayout.LayoutParams(0, -1, 1.05f));
        else main.addView(game, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout controls = column();
        controls.setPadding(dp(4), dp(2), dp(4), dp(2));
        if (wide) main.addView(controls, new LinearLayout.LayoutParams(0, -1, 1f));
        else main.addView(controls, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout analysis = column();
        panel(analysis);
        LinearLayout evaluation = row();
        moveTitle = text("", 17, ArcadeStyle.FG, true);
        moveTitle.setSingleLine(true);
        moveTitle.setEllipsize(TextUtils.TruncateAt.END);
        evaluation.addView(moveTitle, new LinearLayout.LayoutParams(0, -1, 1));
        eval = text("", 16, ArcadeStyle.ACCENT, true);
        eval.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        evaluation.addView(eval, new LinearLayout.LayoutParams(dp(76), -1));
        analysis.addView(evaluation, new LinearLayout.LayoutParams(-1, dp(28)));
        LinearLayout compare = row();
        detail = text("", 12, ArcadeStyle.MUTED, false);
        detail.setMaxLines(2);
        detail.setEllipsize(TextUtils.TruncateAt.END);
        compare.addView(detail, new LinearLayout.LayoutParams(0, -2, 1));
        beforeButton = icon(ReviewIcons.BEFORE, "Before move", new View.OnClickListener() {
            public void onClick(View v) {
                stopPlaying();
                mode = mode == 1 ? 0 : 1;
                refresh();
            }
        });
        bestButton = icon(ReviewIcons.BEST, "Best move", new View.OnClickListener() {
            public void onClick(View v) {
                stopPlaying();
                mode = mode == 2 ? 0 : 2;
                refresh();
            }
        });
        compare.addView(beforeButton, new LinearLayout.LayoutParams(dp(44), dp(44)));
        compare.addView(bestButton, new LinearLayout.LayoutParams(dp(44), dp(44)));
        analysis.addView(compare, new LinearLayout.LayoutParams(-1, dp(44)));
        controls.addView(analysis, new LinearLayout.LayoutParams(-1, -2));
        accuracy = text(accuracyText(), 13, ArcadeStyle.MUTED, true);
        accuracy.setGravity(Gravity.CENTER_VERTICAL);
        accuracy.setSingleLine(true);
        controls.addView(accuracy, new LinearLayout.LayoutParams(-1, dp(24)));
        moveStrip = text("", 13, ArcadeStyle.FG, true);
        moveStrip.setGravity(Gravity.CENTER);
        moveStrip.setSingleLine(true);
        moveStrip.setEllipsize(TextUtils.TruncateAt.END);
        controls.addView(moveStrip, new LinearLayout.LayoutParams(-1, dp(22)));
        if (activity.getResources().getConfiguration().screenHeightDp >= (wide ? 340 : 650)) {
            LinearLayout recent = row();
            for (int i = 0; i < moveCells.length; i++) {
                final int slot = i;
                TextView cell = text("", 12, ArcadeStyle.FG, true);
                cell.setGravity(Gravity.CENTER);
                cell.setSingleLine(true);
                ArcadeStyle.clickable(cell, ArcadeStyle.PANEL, ArcadeStyle.PANEL, 5);
                cell.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        stopPlaying();
                        select(Math.max(1, ply - 1) + slot);
                    }
                });
                moveCells[i] = cell;
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(28), 1);
                params.setMargins(dp(1), 0, dp(1), 0);
                recent.addView(cell, params);
            }
            controls.addView(recent, new LinearLayout.LayoutParams(-1, dp(30)));
        }
        graph = new ReviewGraph(activity, report, moves.size(), new ReviewGraph.Selection() {
            public void select(int value) {
                stopPlaying();
                ChessReviewDialog.this.select(value);
            }
        });
        graph.setBackground(ArcadeStyle.panel(activity, ArcadeStyle.PANEL, ArcadeStyle.PANEL, 8));
        if (wide) controls.addView(graph, new LinearLayout.LayoutParams(-1, 0, 1));
        else controls.addView(graph, new LinearLayout.LayoutParams(-1, dp(52)));
        timeline = new SeekBar(activity);
        timeline.setMax(moves.size());
        timeline.setProgressTintList(ColorStateList.valueOf(ArcadeStyle.ACCENT));
        timeline.setThumbTintList(ColorStateList.valueOf(ArcadeStyle.ACCENT));
        timeline.setContentDescription("Select move in game history");
        timeline.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (fromUser && !updating) {
                    stopPlaying();
                    select(value);
                }
            }
            public void onStartTrackingTouch(SeekBar bar) {
                stopPlaying();
            }
            public void onStopTrackingTouch(SeekBar bar) { }
        });
        controls.addView(timeline, new LinearLayout.LayoutParams(-1, dp(30)));

        LinearLayout navigation = row();
        first = icon(ReviewIcons.FIRST, "First position", new View.OnClickListener() {
            public void onClick(View v) {
                stopPlaying();
                select(0);
            }
        });
        previous = icon(ReviewIcons.LEFT, "Previous move", new View.OnClickListener() {
            public void onClick(View v) {
                stopPlaying();
                select(ply - 1);
            }
        });
        autoplay = icon(ReviewIcons.PLAY, "Autoplay", new View.OnClickListener() {
            public void onClick(View v) {
                if (playing) {
                    stopPlaying();
                    return;
                }
                if (ply >= moves.size()) select(0);
                playing = true;
                autoplay.setImageDrawable(new ReviewIcons(ReviewIcons.PAUSE, dp(24)));
                autoplay.setContentDescription("Pause replay");
                handler.post(tick);
            }
        });
        autoplay.setColorFilter(ArcadeStyle.INK);
        ArcadeStyle.clickable(autoplay, ArcadeStyle.FILL, ArcadeStyle.FILL, 22);
        next = icon(ReviewIcons.RIGHT, "Next move", new View.OnClickListener() {
            public void onClick(View v) {
                stopPlaying();
                select(ply + 1);
            }
        });
        last = icon(ReviewIcons.LAST, "Final position", new View.OnClickListener() {
            public void onClick(View v) {
                stopPlaying();
                select(moves.size());
            }
        });
        for (ImageButton button : new ImageButton[] {first, previous, autoplay, next, last}) {
            addIcon(navigation, button);
        }
        shell.addView(navigation, new LinearLayout.LayoutParams(-1, dp(48)));
        select(0);
    }

    private void stopPlaying() {
        playing = false;
        handler.removeCallbacks(tick);
        if (autoplay != null) {
            autoplay.setImageDrawable(new ReviewIcons(ReviewIcons.PLAY, dp(24)));
            autoplay.setContentDescription("Autoplay");
        }
    }

    private void select(int value) {
        ply = Math.max(0, Math.min(value, moves.size()));
        mode = 0;
        refresh();
    }

    private void enabled(View view, boolean enabled) {
        view.setEnabled(enabled);
        view.setAlpha(enabled ? 1f : .4f);
    }

    private void comparison(ImageButton button, boolean selected, String label) {
        button.setColorFilter(selected ? ArcadeStyle.ACCENT : ArcadeStyle.FG);
        button.setContentDescription(selected ? "Show played move" : label);
        if (Build.VERSION.SDK_INT >= 26) {
            button.setTooltipText(selected ? "Show played move" : label);
        }
    }

    private void evaluation(ChessReview.Score score, int side) {
        ChessReview.Score white = new ChessReview.Score(score.mate, score.value * side);
        eval.setText(white.label());
        // Visual balance only, not a win probability.
        int fill = (int) Math.round(50 + 48 * Math.tanh(white.comparable() / 400.0));
        board.evaluation(fill, white.label());
    }

    private void unknownEvaluation() {
        eval.setText("—");
        board.evaluation(50, "—");
    }

    private void refresh() {
        int total = moves.size();
        graph.select(ply);
        String recent = ply == 0 ? "Starting position" : labels[ply - 1];
        moveStrip.setText("Move " + ply + " / " + total + "  ·  " + recent);
        for (int i = 0; i < moveCells.length; i++) {
            TextView cell = moveCells[i];
            if (cell == null) continue;
            int index = Math.max(1, ply - 1) + i;
            enabled(cell, index <= total);
            if (index > total) {
                cell.setText("—");
                continue;
            }
            String number = ((index + 1) / 2) + (index % 2 == 1 ? ". " : "... ");
            cell.setText(number + labels[index - 1]);
            cell.setTextColor(index == ply ? ArcadeStyle.ACCENT : ArcadeStyle.FG);
        }
        updating = true;
        timeline.setProgress(ply);
        updating = false;
        enabled(first, ply > 0);
        enabled(previous, ply > 0);
        enabled(next, ply < total);
        enabled(last, ply < total);
        enabled(beforeButton, ply > 0);
        enabled(bestButton, ply > 0 && ply <= report.entries.size());
        comparison(beforeButton, mode == 1, "Before move");
        comparison(bestButton, mode == 2, "Best move");
        ChessGame position = replay.position(ply);
        if (ply == 0) {
            board.show(position, "", "", "");
            if (report.entries.isEmpty()) unknownEvaluation();
            else {
                ChessReview.Entry opening = report.entries.get(0);
                evaluation(opening.bestScore, opening.side);
            }
            moveTitle.setText("Start");
            moveTitle.setTextColor(ArcadeStyle.FG);
            detail.setText("Starting position");
        } else if (ply > report.entries.size()) {
            if (mode == 1) position = replay.position(ply - 1);
            board.show(position, mode == 1 ? "" : moves.get(ply - 1), "", "");
            unknownEvaluation();
            moveTitle.setText((mode == 1 ? "Before " : "") + labels[ply - 1]);
            moveTitle.setTextColor(ArcadeStyle.FG);
            detail.setText(lastError.isEmpty() ? "Evaluation pending" : "Evaluation unavailable");
        } else {
            ChessReview.Entry entry = report.entries.get(ply - 1);
            String played = entry.number + (entry.side == 1 ? ". " : "... ") + labels[ply - 1];
            int color = entry.loss >= 200 ? ArcadeStyle.ERROR
                : entry.loss >= 50 ? ArcadeStyle.WARNING : ArcadeStyle.ACCENT;
            if (mode == 1) {
                position = replay.position(ply - 1);
                board.show(position, "", entry.best, "");
                evaluation(entry.bestScore, entry.side);
                moveTitle.setText("Before " + played);
                detail.setText("Recommended move: " + bestLabels[ply - 1]);
            } else if (mode == 2) {
                position = replay.bestPosition(ply, entry.best);
                board.show(position, entry.best, "", "Best");
                evaluation(entry.bestScore, entry.side);
                moveTitle.setText("Best: " + bestLabels[ply - 1]);
                detail.setText("Alternative position");
            } else {
                board.show(position, entry.played, "", entry.quality);
                evaluation(entry.actualScore, entry.side);
                moveTitle.setText(played + " · " + entry.quality);
                detail.setText("Best: " + bestLabels[ply - 1] + "  ·  Loss: " + entry.loss + " cp");
            }
            moveTitle.setTextColor(mode == 0 ? color : ArcadeStyle.ACCENT);
        }
        boolean terminal = ChessGame.terminal(position.status());
        whitePlayer.setText(whiteName + (!terminal && position.turn() == 1 ? "  •" : ""));
        blackPlayer.setText(blackName + (!terminal && position.turn() == -1 ? "  •" : ""));
        whitePlayer.setTextColor(!terminal && position.turn() == 1 ? ArcadeStyle.ACCENT : ArcadeStyle.FG);
        blackPlayer.setTextColor(!terminal && position.turn() == -1 ? ArcadeStyle.ACCENT : ArcadeStyle.FG);
    }

    private void showSummary() {
        stopPlaying();
        LinearLayout box = column();
        box.setPadding(dp(18), dp(12), dp(18), dp(12));
        box.setBackgroundColor(ArcadeStyle.PANEL);
        LinearLayout heading = row();
        for (int side : new int[] {1, -1}) {
            int count = 0;
            double accuracy = 0;
            for (ChessReview.Entry e : report.entries) {
                if (e.side != side) continue;
                count++;
                accuracy += 100 * Math.exp(-e.loss / 150.0);
            }
            TextView metric = text((side == 1 ? "White\n" : "Black\n")
                + (count == 0 ? "—" : String.format(Locale.US, "%.1f%%", accuracy / count)),
                20, ArcadeStyle.ACCENT, true);
            metric.setGravity(Gravity.CENTER);
            heading.addView(metric, new LinearLayout.LayoutParams(0, dp(66), 1));
        }
        box.addView(heading);
        String[] classes = {"Best", "Excellent", "Good", "Inaccuracy", "Mistake", "Blunder"};
        for (String quality : classes) {
            int w = 0, b = 0;
            for (ChessReview.Entry e : report.entries) {
                if (!quality.equals(e.quality)) continue;
                if (e.side == 1) w++;
                else b++;
            }
            LinearLayout line = row();
            TextView white = text(String.valueOf(w), 16, ArcadeStyle.FG, true);
            TextView name = text(quality, 14, ArcadeStyle.FG, false);
            TextView black = text(String.valueOf(b), 16, ArcadeStyle.FG, true);
            for (TextView t : new TextView[] {white, name, black}) {
                t.setGravity(Gravity.CENTER);
                line.addView(t, new LinearLayout.LayoutParams(0, -1, t == name ? 2 : 1));
            }
            box.addView(line, new LinearLayout.LayoutParams(-1, dp(30)));
        }
        box.addView(text((report.entries.size() < moves.size()
            ? "Partial · " + report.entries.size() + " / " + moves.size() + " moves · " : "")
            + "Estimated accuracy · custom heuristic", 12, ArcadeStyle.MUTED, false));
        new AlertDialog.Builder(activity, ArcadeStyle.dialogTheme()).setTitle("Match summary").setView(box)
            .setPositiveButton("Close", null).show();
    }
}
