package com.renzy.arcade;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.Random;

/** Reuses the existing editable arcade board layout and shared dialogs. */
final class MinesweeperScreen {
    private final Activity a;
    private final LinearLayout root;
    private final SharedPreferences prefs;
    private final ArcadeProfile profile;
    private final int level;
    private final Runnable lobby, home;
    private final View page;
    private final TextView mode, status, progress, rules;
    private final Grid board;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private MinesweeperGame g;
    private boolean paused, closed, resultShown, flagMode;
    private long accumulated, since, lastCheckpoint;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!attached() || paused || resultShown) return;
            if (SystemClock.elapsedRealtime()-lastCheckpoint >= 5000) {
                lastCheckpoint = SystemClock.elapsedRealtime();
                checkpoint();
            }
            refresh();
            handler.postDelayed(this, 250);
        }
    };

    MinesweeperScreen(Activity a, LinearLayout root, SharedPreferences prefs, ArcadeProfile profile,
            final int level, Runnable lobby, Runnable home) {
        this.a = a;
        this.root = root;
        this.prefs = prefs;
        this.profile = profile;
        this.level = level;
        this.lobby = lobby;
        this.home = home;
        page = ArcadeLayouts.inflate(a, "arcade_board_game", root);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        ArcadeStyle.screenPadding(root);
        ((TextView) v("line_title")).setText("Minesweeper");
        mode = v("line_mode");
        status = v("line_status");
        progress = v("line_progress");
        rules = v("line_rules");
        board = new Grid();
        ArcadeStyle.boardHost(v("line_board"));
        ((LinearLayout) v("line_board")).addView(board, new LinearLayout.LayoutParams(-1, -1));
        icon("line_back", GameHeaderIcon.BACK, "Back");
        icon("line_pause", GameHeaderIcon.PAUSE, "Pause");
        rules.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(48)));
        ArcadeStyle.headerIcon(mode, GameHeaderIcon.SETTINGS, "Settings");
        mode.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                ArcadeDialogs.info(MinesweeperScreen.this.a, "Settings",
                        MinesweeperGame.LEVELS[level] + " · " + g.size + " × " + g.size
                    +
                            "\n\nHow to play\nTap a tile to reveal it. Switch to flag mode or long press to mark a mine. Clear every safe tile to win.");
            }
        });
        rules.setContentDescription("Switch between reveal and flag mode");
        rules.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                if (!paused && !resultShown) {
                    flagMode = !flagMode;
                    refresh();
                }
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
    private void icon(String id, int kind, String desc) {
        TextView t = v(id);
        ArcadeStyle.headerIcon(t, kind, desc);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                pause();
            }
        });
    }
    private String slot() {
        return ArcadeSessions.key("mine", level);
    }
    private void checkpoint(SharedPreferences.Editor e) {
        if(g!=null && !(g.won || g.lost)) ArcadeSessions.put(e,slot(),new SessionSnapshot(g,elapsed(),flagMode?1:0));
    }
    private void checkpoint() {
        SharedPreferences.Editor e = prefs.edit();
        checkpoint(e);
        e.apply();
    }
    private boolean restore() {
        SessionSnapshot s=ArcadeSessions.read(prefs,slot(),MinesweeperGame.class);
        if(s==null) return false;
        g=(MinesweeperGame)s.game;
        if(g.size != MinesweeperGame.SIZES[level] || g.won || g.lost) return false;
        accumulated = s.elapsed;
        since = g.started ? SystemClock.elapsedRealtime() : 0;
        flagMode = s.extra(0) != 0;
        refresh();
        handler.removeCallbacks(tick);
        handler.post(tick);
        return true;
    }
    private void start() {
        handler.removeCallbacks(tick);
        g = new MinesweeperGame(level, new Random());
        paused = resultShown = flagMode = false;
        accumulated = since = 0;
        profile.gamesStarted = ArcadeProfile.add(profile.gamesStarted, 1);
        SharedPreferences.Editor e = prefs.edit().putLong("started", profile.gamesStarted);
        checkpoint(e);
        e.apply();
        refresh();
        handler.removeCallbacks(tick);
        handler.post(tick);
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
        long s = elapsed()/1000;
        return String.format(java.util.Locale.US, "%02d:%02d", s/60, s%60);
    }
    private void refresh() {
        progress.setText("MARKS " + (g.count - g.flags) + "     TIME " + time());
        status.setText(paused ? "Paused" : g.won ? "Board cleared" : g.lost ? "Try again" : "Cleared " + g.revealed
                + " / " + (g.open.length-g.count));
        rules.setText(flagMode ? "Flag mode" : "Reveal mode");
        rules.setTextColor(flagMode ? ArcadeStyle.INK : ArcadeStyle.FG);
        int color = flagMode ? ArcadeStyle.FILL : ArcadeStyle.PANEL;
        ArcadeStyle.clickable(rules, color, color, 12);
        board.invalidate();
    }
    private void action(int i, boolean flag) {
        if (!attached() || paused || resultShown) return;
        boolean changed = flag ? g.toggleFlag(i) : g.reveal(i);
        if (!changed) return;
        if (g.started && since == 0) since = SystemClock.elapsedRealtime();
        profile.totalMoves = ArcadeProfile.add(profile.totalMoves, 1);
        SharedPreferences.Editor e = prefs.edit().putLong("moves", profile.totalMoves);
        if (!(g.won || g.lost)) {
            checkpoint(e);
            e.apply();
        }
        refresh();
        if (g.won || g.lost) finish();
        else GamePolish.sound(a, prefs, flag ? "ch53_move" : "pu53_slide");
    }
    private void pause() {
        if (!attached() || paused) return;
        if (resultShown) {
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
                if (g.started) since = SystemClock.elapsedRealtime();
                refresh();
                handler.removeCallbacks(tick);
                handler.post(tick);
            }
        }, new Runnable() {
            public void run() {
                leave(lobby);
            }
        });
    }
    private void leave(Runnable target) {
        freeze();
        checkpoint();
        closed = true;
        target.run();
    }
    private void finish() {
        if (resultShown) return;
        resultShown = true;
        freeze();
        int xp = g.won ? 20 + level * 15 : 0;
        int flags = 0;
        SharedPreferences.Editor e = prefs.edit().remove(slot()).putLong("moves",profile.totalMoves);
        e.putLong("mine_finished", prefs.getLong("mine_finished", 0)+1);
        if (g.won) {
            e.putLong("mine_wins", prefs.getLong("mine_wins", 0)+1);
            long best = prefs.getLong("mine_best_"+level, Long.MAX_VALUE);
            if (elapsed() < best) e.putLong("mine_best_"+level, elapsed());
            profile.xp = ArcadeProfile.add(profile.xp, xp);
            flags = ArcadeMilestones.MINE_WIN & ~profile.boardFlags;
            profile.boardFlags |= ArcadeMilestones.MINE_WIN;
            e.putLong("xp", profile.xp).putInt("board_flags", profile.boardFlags);
        }
        ArcadeHistory.record(prefs, e, profile, "mine", GameHistory.run(g.won, false), MinesweeperGame.LEVELS[level],
            g.won ? "Board cleared" : "Game over", time()+" · "+g.moves+" moves");
        e.apply();
        refresh();
        boolean near = AlmostPolicy.unearned(g.revealed, g.open.length - g.count,
            profile.achievementFlags(), ArcadeMilestones.MINE_WIN);
        ArcadeResults r = ArcadeResults.mines(g.won, MinesweeperGame.LEVELS[level], time(), g.moves, xp, flags)
            .withAlmost(near);
        ArcadeDialogs.result(a, r, "arcade_mines", "Play again", new Runnable() {
            public void run() {
                if (attached()) start();
            }
        }, new Runnable() {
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
            if (!attached() || g==null || resultShown || paused) return;
            if (!focused) {
                freeze();
                checkpoint();
            }
            else {
                if (g.started && since == 0) since = SystemClock.elapsedRealtime();
                handler.removeCallbacks(tick);
                handler.post(tick);
            }
            refresh();
        }
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Bitmap marker, cross;
        private final RectF dest = new RectF();
        private float cell, left, top;
        private long down;
        private int downIndex;
        private final GamePalette palette = new GamePalette(ArcadeStyle.boardTheme());
        private final PorterDuffColorFilter flagTint =
            new PorterDuffColorFilter(palette.mineMark, PorterDuff.Mode.SRC_IN);
        private final PorterDuffColorFilter hitTint =
            new PorterDuffColorFilter(palette.mineError, PorterDuff.Mode.SRC_IN);
        private final PorterDuffColorFilter crossTint =
            new PorterDuffColorFilter(palette.mineMark, PorterDuff.Mode.SRC_IN);
        Grid() {
            super(MinesweeperScreen.this.a);
            marker = ArcadeBitmapCache.get(getResources(), ArcadeLayouts.id(a, "drawable", "mine_flag"), true);
            cross = ArcadeBitmapCache.get(getResources(), ArcadeLayouts.id(a, "drawable", "bg_x"), true);
            setContentDescription("Minesweeper puzzle grid. Tap to reveal; long press to flag.");
        }
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            if (g == null) return;
            cell = Math.min(getWidth()-dp(4), getHeight()-dp(4))/g.size;
            if (cell <= 0) return;
            left = (getWidth()-cell*g.size)/2;
            top = (getHeight()-cell*g.size)/2;
            for (int i = 0; i < g.open.length; i++) {
                float x = left+(i%g.size)*cell, y = top+(i/g.size)*cell;
                float gap = cell*.045f;
                p.setColor(i == g.hit ? palette.mineHit : g.open[i] ? palette.mineOpen : palette.mineClosed);
                c.drawRoundRect(x+gap, y+gap, x+cell-gap, y+cell-gap, cell*.12f, cell*.12f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(i == g.hit ? 2 : 1));
                p.setColor(i == g.hit ? palette.theme.error
                    : g.open[i] ? palette.theme.border : palette.line);
                c.drawRoundRect(x+gap, y+gap, x+cell-gap, y+cell-gap,
                    cell*.12f, cell*.12f, p);
                p.setStyle(Paint.Style.FILL);
                dest.set(x+cell*.2f, y+cell*.2f, x+cell*.8f, y+cell*.8f);
                if (g.lost && g.hiddenMark[i]) {
                    p.setColor(Color.WHITE);
                    p.setColorFilter(i == g.hit ? hitTint : crossTint);
                    c.drawBitmap(cross, null, dest, p);
                    p.setColorFilter(null);
                }
                else if (g.flag[i]) {
                    p.setColor(Color.WHITE);
                    p.setColorFilter(flagTint);
                    c.drawBitmap(marker, null, dest, p);
                    p.setColorFilter(null);
                }
                else if (g.open[i] && g.adjacent[i] > 0) {
                    p.setColor(palette.mineNumber(g.adjacent[i]));
                    p.setTypeface(Typeface.DEFAULT_BOLD);
                    p.setTextSize(cell*.53f);
                    p.setTextAlign(Paint.Align.CENTER);
                    c.drawText(String.valueOf(g.adjacent[i]), x+cell/2, y+cell/2-(p.ascent()+p.descent())/2, p);
                }
            }
        }
        private int index(MotionEvent e) {
            if (cell <= 0 || e.getX() < left || e.getY() < top) return -1;
            int x = (int)((e.getX()-left)/cell), y = (int)((e.getY()-top)/cell);
            return x < g.size && y < g.size ? y*g.size+x : -1;
        }
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                down = SystemClock.elapsedRealtime();
                downIndex = index(e);
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                int i = index(e);
                if (i >= 0 && i == downIndex) action(i, flagMode || SystemClock.elapsedRealtime()-down >= 450);
                performClick();
            }
            return true;
        }
        public boolean performClick() {
            super.performClick();
            return true;
        }
        @Override protected void onDetachedFromWindow() {
            freeze();
            if (!closed) checkpoint();
            closed = true;
            super.onDetachedFromWindow();
        }
    }
}
