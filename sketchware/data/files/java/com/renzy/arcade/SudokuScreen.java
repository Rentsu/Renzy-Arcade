package com.renzy.arcade;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.Locale;
import java.util.Random;

/** Editable XML controls and a responsive native board. */
final class SudokuScreen {
    private final Activity a;
    private final LinearLayout root;
    private final SharedPreferences prefs;
    private final ArcadeProfile profile;
    private final int level;
    private final Runnable lobby, home;
    private final View page;
    private final TextView status, progress, notes, hint;
    private final Grid board;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SudokuGame g;
    private Thread generator;
    private int generation, selected = -1;
    private boolean paused, closed, done, pencil;
    private long accumulated, since, lastCheckpoint;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!attached() || paused || done || g == null) return;
            if (SystemClock.elapsedRealtime()-lastCheckpoint >= 5000) {
                lastCheckpoint = SystemClock.elapsedRealtime();
                checkpoint();
            }
            refresh();
            handler.postDelayed(this, 500);
        }
    };

    SudokuScreen(Activity a, LinearLayout root, SharedPreferences prefs, ArcadeProfile profile,
            final int level, Runnable lobby, Runnable home) {
        this.a = a;
        this.root = root;
        this.prefs = prefs;
        this.profile = profile;
        this.level = level;
        this.lobby = lobby;
        this.home = home;
        page = ArcadeLayouts.inflate(a, "arcade_sudoku_game", root);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        ArcadeStyle.screenPadding(root);
        ((TextView) v("sudoku_title")).setText("Sudoku");
        final TextView settings = v("sudoku_mode");
        ArcadeStyle.headerIcon(settings, GameHeaderIcon.SETTINGS, "Settings");
        settings.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                ArcadeDialogs.info(SudokuScreen.this.a, "Settings",
                        SudokuGame.LEVELS[level]
                        +
                        " · 9 × 9\n\nHow to play\nSelect a cell and enter a digit. Each row, column and 3×3 box must contain 1 to 9 once. Use Notes for candidates or Hint for help.");
            }
        });
        status = v("sudoku_status");
        progress = v("sudoku_progress");
        notes = v("sudoku_notes");
        hint = v("sudoku_hint");
        board = new Grid();
        ArcadeStyle.boardHost(v("sudoku_board"));
        ((LinearLayout) v("sudoku_board")).addView(board, new LinearLayout.LayoutParams(-1, -1));
        icon("sudoku_back", GameHeaderIcon.BACK, "Back");
        icon("sudoku_pause", GameHeaderIcon.PAUSE, "Pause");
        for (int i = 1; i <= 9; i++) {
            final int digit = i;
            bind("sudoku_key" + i, new Runnable() {
                public void run() {
                    enter(digit);
                }
            });
        }
        bind("sudoku_erase", new Runnable() {
            public void run() {
                enter(0);
            }
        });
        TextView erase = v("sudoku_erase");
        Drawable cross = a.getDrawable(ArcadeLayouts.id(a, "drawable", "sudoku_erase_icon"));
        cross = cross.mutate();
        cross.setTint(ArcadeStyle.FG);
        cross.setBounds(0, 0, dp(14), dp(14));
        erase.setCompoundDrawables(cross, null, null, null);
        bind("sudoku_notes", new Runnable() {
            public void run() {
                if (ready()) {
                    pencil = !pencil;
                    refresh();
                }
            }
        });
        bind("sudoku_hint", new Runnable() {
            public void run() {
                if (ready() && g.hint(selected)) changed();
            }
        });
        if (!restore()) start();
        ArcadeStyle.enter(page);
    }

    private <T extends View> T v(String id) {
        return ArcadeLayouts.view(page, id);
    }
    private int dp(float n) {
        return ArcadeStyle.dp(a, n);
    }
    private boolean attached() {
        return !closed && page.getParent() == root && !a.isFinishing() && !a.isDestroyed();
    }
    private boolean ready() {
        return attached() && !paused && !done && g != null;
    }
    private void bind(String id, final Runnable action) {
        TextView t = v(id);
        ArcadeStyle.clickable(t, ArcadeStyle.PANEL, ArcadeStyle.PANEL, 8);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                action.run();
            }
        });
    }
    private void icon(String id, int kind, String description) {
        bind(id, new Runnable() {
            public void run() {
                pause();
            }
        });
        TextView t = v(id);
        ArcadeStyle.headerIcon(t, kind, description);
    }

    private String slot() {
        return ArcadeSessions.key("sudoku", level);
    }
    private void checkpoint(SharedPreferences.Editor e) {
        if(g!=null && !(g.solved())) ArcadeSessions.put(e,slot(),new SessionSnapshot(g,elapsed(),selected,pencil?1:0));
    }
    private void checkpoint() {
        SharedPreferences.Editor e = prefs.edit();
        checkpoint(e);
        e.apply();
    }
    private boolean restore() {
        SessionSnapshot s=ArcadeSessions.read(prefs,slot(),SudokuGame.class);
        if(s==null) return false;
        g=(SudokuGame)s.game;
        if(g.cells.length != 81 || g.solved()) return false;
        accumulated = s.elapsed;
        since = SystemClock.elapsedRealtime();
        selected = s.extra(0);
        pencil = s.extra(1) != 0;
        refresh();
        handler.removeCallbacks(tick);
        handler.post(tick);
        return true;
    }
    private void start() {
        cancelGeneration();
        freeze();
        g = null;
        paused = done = pencil = false;
        selected = -1;
        accumulated = 0;
        refresh();
        final int token = generation;
        generator = new Thread(new Runnable() {
            public void run() {
                try {
                    final SudokuGame next = new SudokuGame(level, new Random());
                    handler.post(new Runnable() {
                        public void run() {
                            if (!attached() || token != generation) return;
                            g = next;
                            profile.gamesStarted = ArcadeProfile.add(profile.gamesStarted, 1);
                            SharedPreferences.Editor e = prefs.edit().putLong("started", profile.gamesStarted);
                            checkpoint(e);
                            e.apply();
                            if (!paused && page.hasWindowFocus()) {
                                since = SystemClock.elapsedRealtime();
                                handler.removeCallbacks(tick);
                                handler.post(tick);
                            }
                            refresh();
                        }
                    });
                } catch (java.util.concurrent.CancellationException ignored) {
                } catch (final RuntimeException error) {
                    handler.post(new Runnable() {
                        public void run() {
                            if (attached() && token == generation)
                                    status.setText("Unable to generate puzzle. Return to lobby.");
                        }
                    });
                }
            }
        }, "Sudoku-generator");
        generator.start();
    }
    private void cancelGeneration() {
        generation++;
        if (generator != null) generator.interrupt();
        generator = null;
    }
    private long elapsed() {
        return accumulated + (since == 0 ? 0 : SystemClock.elapsedRealtime() - since);
    }
    private void freeze() {
        accumulated = elapsed();
        since = 0;
        handler.removeCallbacks(tick);
    }
    private String time() {
        long s = elapsed() / 1000;
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
    }
    private void refresh() {
        progress.setText(g == null ? "TIME 00:00" : "FILLED " + g.filled() + "/81    ·    " + time());
        status.setText(paused ? "Paused" : g == null ? "Preparing puzzle…" : done ? "Puzzle solved" : "Select a cell");
        notes.setText(pencil ? "Notes ON" : "Notes");
        notes.setTextColor(pencil ? ArcadeStyle.INK : ArcadeStyle.FG);
        int color = pencil ? ArcadeStyle.FILL : ArcadeStyle.PANEL;
        ArcadeStyle.clickable(notes, color, color, 8);
        hint.setText("Hint " + (g == null ? 3 : g.hints));
        for (int i = 1; i <= 9; i++) v("sudoku_key" + i).setEnabled(ready());
        notes.setEnabled(ready());
        hint.setEnabled(ready() && g.hints > 0);
        v("sudoku_erase").setEnabled(ready());
        board.invalidate();
    }
    private void enter(int digit) {
        if (ready() && g.input(selected, digit, pencil)) changed();
    }
    private void changed() {
        profile.totalMoves = ArcadeProfile.add(profile.totalMoves, 1);
        SharedPreferences.Editor e = prefs.edit().putLong("moves", profile.totalMoves);
        if (!(g.solved())) {
            checkpoint(e);
            e.apply();
        }
        refresh();
        if (g.solved()) finish();
        else GamePolish.sound(a, prefs, "ch53_move");
    }
    private void pause() {
        if (!attached() || paused) return;
        if (done) {
            leave(lobby);
            return;
        }
        paused = true;
        freeze();
        checkpoint();
        refresh();
        ArcadeDialogs.pauseGame(a, "Return to the lobby? Your unfinished puzzle is saved.", new Runnable() {
            public void run() {
                if (!attached()) return;
                paused = false;
                if (g != null) {
                    since = SystemClock.elapsedRealtime();
                    handler.removeCallbacks(tick);
                    handler.post(tick);
                }
                refresh();
            }
        }, new Runnable() {
            public void run() {
                leave(lobby);
            }
        });
    }
    private void leave(Runnable target) {
        cancelGeneration();
        freeze();
        checkpoint();
        closed = true;
        target.run();
    }
    private void finish() {
        if (done) return;
        done = true;
        freeze();
        int xp = Math.max(10, 25 + level * 15 - (3 - g.hints) * 5);
        profile.xp = ArcadeProfile.add(profile.xp, xp);
        int flags = ArcadeMilestones.SUDOKU_WIN & ~profile.boardFlags;
        profile.boardFlags |= ArcadeMilestones.SUDOKU_WIN;
        SharedPreferences.Editor e = prefs.edit().remove(slot()).putLong("moves",
                profile.totalMoves).putLong("sudoku_wins", prefs.getLong("sudoku_wins", 0) + 1)
            .putLong("xp", profile.xp).putInt("board_flags", profile.boardFlags);
        long best = prefs.getLong("sudoku_best_" + level, Long.MAX_VALUE);
        if (g.hints == 3 && elapsed() < best) e.putLong("sudoku_best_" + level, elapsed());
        ArcadeHistory.record(prefs, e, profile, "sudoku", GameHistory.Outcome.WIN, SudokuGame.LEVELS[level],
            "Solved", time()+" · "+(3-g.hints)+" hints used");
        e.apply();
        refresh();
        ArcadeDialogs.result(a, ArcadeResults.sudoku(SudokuGame.LEVELS[level], time(), 3-g.hints, xp, flags),
            "arcade_sudoku", "Play again", new Runnable() {
                public void run() {
                    if (attached()) start();
                }
            },
            new Runnable() {
                public void run() {
                    leave(home);
                }
            }, new Runnable() {
                public void run() {
                    leave(lobby);
                }
            });
    }

    private final class Grid extends View {
        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (!attached() || g==null || done || paused) return;
            if (!focused) {
                freeze();
                checkpoint();
            }
            else {
                if (true && since == 0) since = SystemClock.elapsedRealtime();
                handler.removeCallbacks(tick);
                handler.post(tick);
            }
            refresh();
        }
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float cell, left, top;
        private final GamePalette palette = new GamePalette(ArcadeStyle.boardTheme());
        Grid() {
            super(SudokuScreen.this.a);
            setContentDescription("Sudoku board. Select a cell, then choose a digit.");
        }
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            cell = Math.min(getWidth()-dp(4), getHeight()-dp(4))/9f;
            if (cell <= 0) return;
            left = (getWidth()-cell*9)/2;
            top = (getHeight()-cell*9)/2;
            p.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < 81; i++) {
                float x = left + i%9*cell, y = top + i/9*cell;
                int value = g == null ? 0 : g.cells[i];
                boolean fixed = g != null && g.given[i] != 0;
                int bg = ((i/27 + i%9/3)%2 == 0) ? palette.frame : palette.cell;
                if (selected >= 0 && SudokuGame.peer(selected, i)) bg = palette.cell;
                if (g != null && selected >= 0 && value > 0 && value == g.cells[selected]) bg = palette.last;
                if (i == selected) bg = palette.win;
                p.setColor(bg);
                c.drawRect(x, y, x+cell, y+cell, p);
                if (value > 0) {
                    p.setColor(g.conflict(i) ? palette.theme.error : fixed ? palette.theme.text : palette.theme.accent);
                    p.setTypeface(fixed ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                    p.setTextSize(cell*.60f);
                    c.drawText(String.valueOf(value), x+cell/2, y+cell/2-(p.ascent()+p.descent())/2, p);
                } else if (g != null) {
                    p.setColor(palette.theme.muted);
                    p.setTypeface(Typeface.DEFAULT);
                    p.setTextSize(cell*.23f);
                    for (int d = 1; d <= 9; d++) if ((g.notes[i] & (1<<d)) != 0) {
                        float nx = x + ((d-1)%3+.5f)*cell/3;
                        float ny = y + ((d-1)/3+.5f)*cell/3;
                        c.drawText(String.valueOf(d), nx, ny-(p.ascent()+p.descent())/2, p);
                    }
                }
            }
            if (selected >= 0 && selected < 81) {
                float x = left + selected % 9 * cell;
                float y = top + selected / 9 * cell;
                p.setColor(palette.theme.accent);
                p.setStyle(Paint.Style.STROKE);
                float inset = dp(1);
                p.setStrokeWidth(dp(2));
                c.drawRect(x+inset, y+inset, x+cell-inset, y+cell-inset, p);
                p.setStyle(Paint.Style.FILL);
            }
            for (int i = 0; i <= 9; i++) {
                p.setStrokeWidth(i%3 == 0 ? dp(2) : dp(.6f));
                p.setColor(i%3 == 0 ? palette.line : palette.theme.border);
                c.drawLine(left+i*cell, top, left+i*cell, top+9*cell, p);
                c.drawLine(left, top+i*cell, left+9*cell, top+i*cell, p);
            }
        }
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_UP && ready() && cell > 0) {
                float x = e.getX()-left, y = e.getY()-top;
                if (x >= 0 && y >= 0 && x < 9*cell && y < 9*cell) {
                    selected = (int)(y/cell)*9 + (int)(x/cell);
                    invalidate();
                    performClick();
                }
            }
            return true;
        }
        public boolean performClick() {
            super.performClick();
            return true;
        }
        @Override protected void onDetachedFromWindow() {
            cancelGeneration();
            freeze();
            if (!closed) checkpoint();
            closed = true;
            super.onDetachedFromWindow();
        }
    }
}
