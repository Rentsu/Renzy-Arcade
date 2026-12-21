package com.renzy.arcade;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Android adapter. AI works on an isolated snapshot, never on the UI board. */
final class BoardGameScreen {
    private final Activity a;
    private final LinearLayout root;
    private final SharedPreferences prefs;
    private final ArcadeProfile profile;
    private final Runnable lobby, home;
    private final boolean connect;
    private final int difficulty;
    private final String key, title;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Random random = new Random();
    private Future<?> task;
    private final NativeConnectPlayer connectPlayer;
    private boolean workerClosed;
    private BoardGame g;
    private ConnectReview review;
    private final View page;
    private final Board board;
    private final TextView status, score, mode;
    private boolean paused, closed, resultShown, aiUnavailable;
    private int generation;
    private final java.util.ArrayList<Integer> history = new java.util.ArrayList<Integer>();
    private String slot() {
        return ArcadeSessions.key(key, difficulty);
    }
    private void checkpoint(SharedPreferences.Editor e) {
        int[] moves = new int[history.size()];
        for (int i=0;i<moves.length;i++) moves[i]=history.get(i);
        ArcadeSessions.put(e,slot(),new SessionSnapshot(g,0,moves));
    }
    private boolean restore() {
        SessionSnapshot s=ArcadeSessions.read(prefs,slot(),BoardGame.class);
        if(s==null) return false;
        BoardGame stored=(BoardGame)s.game, replay=new BoardGame(connect);
        if(stored.connect!=connect || stored.outcome()!=0) return false;
        for(int m:s.extra) if(!replay.play(m)) return false;
        if(replay.moves!=stored.moves || !java.util.Arrays.equals(replay.cells,stored.cells)) return false;
        g = replay;
        review = connect?new ConnectReview():null;
        for (int m:s.extra) {
            history.add(m);
            if (review != null) review.append(m);
        }
        refresh();
        queueAI();
        return true;
    }

    BoardGameScreen(Activity a, LinearLayout root, final SharedPreferences prefs, ArcadeProfile profile,
            final boolean connect, final int difficulty, Runnable lobby, Runnable home) {
        this.a = a;
        this.root = root;
        this.prefs = prefs;
        this.profile = profile;
        this.connect = connect;
        this.difficulty = difficulty;
        connectPlayer = connect && difficulty > 0 ? new NativeConnectPlayer() : null;
        this.lobby = lobby;
        this.home = home;
        key = connect ? "connect4" : "tictactoe";
        title = connect ? "Connect 4" : "Tic Tac Toe";
        page = ArcadeLayouts.inflate(a, "arcade_board_game", root);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        ArcadeStyle.screenPadding(root);
        ((TextView) v("line_title")).setText(title);
        mode = v("line_mode");
        status = v("line_status");
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setTextSize(14);
        score = v("line_progress");
        board = new Board();
        ArcadeStyle.boardHost(v("line_board"));
        ((LinearLayout) v("line_board")).addView(board, new LinearLayout.LayoutParams(-1, -1));
        icon("line_back", GameHeaderIcon.BACK, "Back", new Runnable() {
            public void run() {
                pause();
            }
        });
        icon("line_pause", GameHeaderIcon.PAUSE, "Pause", new Runnable() {
            public void run() {
                pause();
            }
        });
        v("line_rules").setVisibility(View.GONE);
        score.setVisibility(View.GONE);
        ArcadeStyle.headerIcon(mode, GameHeaderIcon.SETTINGS, "Settings");
        mode.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                String[] levels = {"Local 2 player", "Easy AI", "Normal AI", "Hard AI", "Expert AI", "Impossible AI"};
                ArcadeDialogs.info(BoardGameScreen.this.a, "Settings",
                        levels[difficulty] + (connectPlayer != null ? " / " + connectPlayer.backendLabel() : "")
                    + "\n\nWins: " + prefs.getLong(key + "_wins", 0) + " · Draws: " + prefs.getLong(key + "_draws", 0)
                    + " · Losses: " + prefs.getLong(key + "_losses", 0) + "\n\nHow to play\n"
                    + (connect ? "Tap a column to drop a token. Connect four to win."
                            : "Tap an empty square. Get three in a row to win."));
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
    private void icon(String id, int kind, String description, final Runnable action) {
        TextView t = v(id);
        ArcadeStyle.headerIcon(t, kind, description);
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                action.run();
            }
        });
    }
    private void start() {
        cancelAI();
        if (review != null) review.close();
        review = connect ? new ConnectReview() : null;
        g = new BoardGame(connect);
        history.clear();
        resultShown = false;
        aiUnavailable = false;
        paused = false;
        profile.gamesStarted = ArcadeProfile.add(profile.gamesStarted, 1);
        SharedPreferences.Editor e = prefs.edit().putLong("started", profile.gamesStarted);
        checkpoint(e);
        e.apply();
        refresh();
    }
    private void refresh() {
        if (g == null) return;
        score.setText("W " + prefs.getLong(key + "_wins", 0) + "    D " + prefs.getLong(key + "_draws", 0)
            + "    L " + prefs.getLong(key + "_losses", 0));
        int out = g.outcome();
        String who = difficulty > 0 ? (g.turn == 1 ? "Your turn" : "AI thinking") : "Player " + g.turn + "'s turn";
        status.setText(paused ? "Paused" : aiUnavailable ? "Rust engine unavailable" : out == 3 ? "Draw" : out > 0 ? (difficulty == 0 ? "Player " + out + " wins"
                : out == 1 ? "Victory" : "Defeat") : who);
        status.setTextColor(g.turn == 1 ? ArcadeStyle.ACCENT : ArcadeStyle.WARNING);
        board.setContentDescription(title + ". " + status.getText() + ". "
                + g.moves + " moves played. Use arrow keys to choose "
                + (connect ? "a column" : "a square") + " and Enter to play.");
        board.invalidate();
    }
    private void cancelAI() {
        generation++;
        if (task != null) task.cancel(true);
        task = null;
    }
    private void queueAI() {
        if (!attached() || !board.hasWindowFocus() || paused || aiUnavailable || difficulty == 0 || g.turn != 2 || g.outcome() != 0
                || task != null) return;
        final BoardGame snapshot = g.copy();
        final int[] moveHistory = new int[history.size()];
        for (int i = 0; i < moveHistory.length; i++) moveHistory[i] = history.get(i);
        final int token = generation;
        task = worker.submit(new Runnable() {
            public void run() {
                final int action = connectPlayer == null ? snapshot.choose(difficulty, random)
                        : connectPlayer.choose(snapshot, moveHistory, difficulty, random);
                ui.post(new Runnable() {
                    public void run() {
                        if (token != generation || !attached()) return;
                        task = null;
                        if (!paused && g.turn == 2 && action < 0 && connect) {
                            aiUnavailable = true;
                            refresh();
                            ArcadeDialogs.info(a, "Engine unavailable",
                                    "Your game is saved. Return to the lobby and check the ARM64 engine.");
                        } else if (!paused && board.hasWindowFocus() && g.turn == 2 && action >= 0) {
                            move(action);
                        }
                    }
                });
            }
        });
    }
    private void move(int action) {
        if (!attached() || paused || !g.play(action)) return;
        history.add(action);
        if (connect) {
            review.append(action);
        }
        profile.totalMoves = ArcadeProfile.add(profile.totalMoves, 1);
        SharedPreferences.Editor e=prefs.edit().putLong("moves",profile.totalMoves);
        if (g.outcome() == 0) {
            checkpoint(e);
            e.apply();
        }
        refresh();
        if (g.outcome() != 0) finish();
        else {
            GamePolish.sound(a, prefs, "ch53_move");
            queueAI();
        }
    }
    private void pause() {
        if (!attached() || paused) return;
        if (g.outcome() != 0) {
            leave(lobby);
            return;
        }
        paused = true;
        cancelAI();
        refresh();
        ArcadeDialogs.pauseGame(a, "Return to the lobby? Your unfinished match is saved.", new Runnable() {
            public void run() {
                if (!attached()) return;
                paused = false;
                refresh();
                queueAI();
            }
        }, new Runnable() {
            public void run() {
                leave(lobby);
            }
        });
    }
    private void shutdownWorker() {
        if (workerClosed) return;
        workerClosed = true;
        cancelAI();
        // Release JNI on the worker, after any interrupted native search returns.
        // Never wait for the native session lock on the Android UI thread.
        if (connectPlayer != null) {
            worker.submit(new Runnable() {
                public void run() {
                    connectPlayer.close();
                }
            });
        }
        worker.shutdown();
    }
    private void leave(Runnable target) {
        closed = true;
        shutdownWorker();
        if (review != null) review.close();
        target.run();
    }
    private void finish() {
        if (resultShown || !attached()) return;
        resultShown = true;
        int out = g.outcome();
        SharedPreferences.Editor e = prefs.edit().remove(slot()).putLong("moves",profile.totalMoves);
        e.putLong(key + "_finished", prefs.getLong(key + "_finished", 0) + 1);
        int flags = 0;
        int xp = 0;
        if (difficulty > 0) {
            String record = out == 1 ? "_wins" : out == 2 ? "_losses" : "_draws";
            e.putLong(key + record, prefs.getLong(key + record, 0) + 1);
            xp = out == 1 ? 20 : out == 3 ? 8 : 2;
            if (out == 1) {
                int flag = connect ? ArcadeMilestones.CONNECT_WIN : ArcadeMilestones.TIC_WIN;
                flags = flag & ~profile.boardFlags;
                profile.boardFlags |= flag;
                e.putInt("board_flags", profile.boardFlags);
            }
            profile.xp = ArcadeProfile.add(profile.xp, xp);
            e.putLong("xp", profile.xp);
        }
        ArcadeHistory.record(prefs, e, profile, key, GameHistory.competitive(out, difficulty > 0),
            new String[]{"Local", "Easy AI", "Normal AI", "Hard AI", "Expert AI", "Impossible AI"}[difficulty],
            out == 3 ? "Draw" : difficulty > 0 ? (out == 1 ? "Victory" : "Defeat") : "Player "+out+" wins",
                    g.moves+" moves");
        e.apply();
        refresh();
        String outcome = out == 3 ? "Draw" : difficulty > 0 ? (out == 1 ? "Victory" : "Defeat") : "Player " + out
                + " wins";
        ArcadeResults r = ArcadeResults.board(outcome, title, g.moves,
            difficulty == 0 ? "Local" : "AI", xp, flags);
        ArcadeDialogs.result(a, r, "arcade_" + key, "Play again", new Runnable() {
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
        }, connect ? new Runnable() {
            public void run() {
                if (attached()) ConnectReviewDialog.show(a, review, difficulty);
            }
        } : null);
    }
    private final class Board extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Bitmap red, yellow;
        private final GamePalette palette = new GamePalette(ArcadeStyle.boardTheme());
        private final RectF tokenRect = new RectF();
        private float cell, left, top;
        private int selectedColumn, selectedRow;
        private boolean keyboardSelection;
        Board() {
            super(BoardGameScreen.this.a);
            red = bmp("bg_token_red");
            yellow = bmp("bg_token_yellow");
            setContentDescription(title + " interactive board");
            setFocusable(true);
        }
        private Bitmap bmp(String name) {
            return ArcadeBitmapCache.get(getResources(), ArcadeLayouts.id(a, "drawable", name), true);
        }
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (g == null) return;
            float pad = dp(4);
            cell = Math.min((getWidth() - 2 * pad) / g.cols, (getHeight() - 2 * pad) / g.rows);
            if (cell <= 0) return;
            left = (getWidth() - cell * g.cols) / 2;
            top = (getHeight() - cell * g.rows) / 2;
            p.setColor(palette.frame);
            canvas.drawRoundRect(left - pad / 2, top - pad / 2, left + cell * g.cols + pad / 2,
                top + cell * g.rows + pad / 2, dp(14), dp(14), p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1));
            p.setColor(palette.theme.border);
            canvas.drawRoundRect(left - pad / 2, top - pad / 2,
                left + cell * g.cols + pad / 2, top + cell * g.rows + pad / 2,
                dp(14), dp(14), p);
            p.setStyle(Paint.Style.FILL);
            int[] win = g.winningLine();
            for (int i = 0; i < g.cells.length; i++) {
                float cx = left + (i % g.cols + .5f) * cell, cy = top + (i / g.cols + .5f) * cell;
                boolean winner = false;
                if (win != null) for (int w : win) if (w == i) winner = true;
                p.setColor(winner ? palette.win : i == g.last ? palette.last : palette.cell);
                float half = cell * .44f;
                if (connect) canvas.drawCircle(cx, cy, half, p);
                else canvas.drawRoundRect(cx-half, cy-half, cx+half, cy+half, dp(10), dp(10), p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(winner || i == g.last ? 2 : 1));
                p.setColor(winner ? palette.theme.success
                    : i == g.last ? palette.theme.accent : palette.line);
                if (connect) canvas.drawCircle(cx, cy, half, p);
                else canvas.drawRoundRect(cx-half, cy-half, cx+half, cy+half,
                    dp(10), dp(10), p);
                p.setStyle(Paint.Style.FILL);
                int value = g.cells[i];
                if (value == 0) continue;
                if (connect) {
                    float size = cell * .39f;
                    Bitmap token = value == 1 ? red : yellow;
                    p.setColor(value == 1 ? 0xffef6666 : 0xfff9c96a);
                    canvas.drawCircle(cx, cy, size, p);
                    tokenRect.set(cx-size, cy-size, cx+size, cy+size);
                    p.setColor(0xffffffff);
                    if (token != null) canvas.drawBitmap(token, null, tokenRect, p);
                } else {
                    float size = cell * .24f;
                    p.setColor(value == 1 ? palette.theme.accent : palette.theme.warning);
                    p.setStrokeWidth(cell * .065f);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    if (value == 1) {
                        canvas.drawLine(cx-size, cy-size, cx+size, cy+size, p);
                        canvas.drawLine(cx-size, cy+size, cx+size, cy-size, p);
                    } else {
                        p.setStyle(Paint.Style.STROKE);
                        canvas.drawCircle(cx, cy, size, p);
                        p.setStyle(Paint.Style.FILL);
                    }
                }
            }
            if (isFocused() && keyboardSelection) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(3));
                p.setColor(palette.theme.accent);
                float x = left + selectedColumn * cell;
                float y = top + (connect ? 0 : selectedRow * cell);
                canvas.drawRoundRect(x + dp(2), y + dp(2), x + cell - dp(2),
                        y + (connect ? g.rows * cell : cell) - dp(2), dp(6), dp(6), p);
                p.setStyle(Paint.Style.FILL);
            }
            if (win != null && !connect) {
                int first = win[0], last = win[win.length - 1];
                p.setColor(palette.theme.success);
                p.setStrokeWidth(dp(4));
                p.setStrokeCap(Paint.Cap.ROUND);
                canvas.drawLine(left+(first%g.cols+.5f)*cell, top+(first/g.cols+.5f)*cell,
                    left+(last%g.cols+.5f)*cell, top+(last/g.cols+.5f)*cell, p);
            }
        }
        @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
            if (g == null) return super.onKeyDown(keyCode, event);
            keyboardSelection = true;
            switch (keyCode) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    selectedColumn = Math.max(0, selectedColumn - 1);
                    break;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    selectedColumn = Math.min(g.cols - 1, selectedColumn + 1);
                    break;
                case KeyEvent.KEYCODE_DPAD_UP:
                    if (!connect) selectedRow = Math.max(0, selectedRow - 1);
                    else return super.onKeyDown(keyCode, event);
                    break;
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    if (!connect) selectedRow = Math.min(g.rows - 1, selectedRow + 1);
                    else return super.onKeyDown(keyCode, event);
                    break;
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_SPACE:
                    if (!paused && !resultShown && (difficulty == 0 || g.turn == 1)
                            && event.getRepeatCount() == 0) {
                        move(connect ? selectedColumn : selectedRow * g.cols + selectedColumn);
                    }
                    break;
                default:
                    return super.onKeyDown(keyCode, event);
            }
            invalidate();
            return true;
        }
        @Override protected void onFocusChanged(boolean focused, int direction, Rect previous) {
            super.onFocusChanged(focused, direction, previous);
            if (focused) keyboardSelection = !isInTouchMode();
            invalidate();
        }
        public boolean onTouchEvent(android.view.MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                keyboardSelection = false;
                invalidate();
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                if (!paused && !resultShown && (difficulty == 0 || g.turn == 1) && cell > 0
                    && e.getX() >= left && e.getY() >= top) {
                    int c = (int)((e.getX()-left)/cell), r = (int)((e.getY()-top)/cell);
                    if (c < g.cols && r < g.rows) move(connect ? c : r*g.cols+c);
                }
                performClick();
                return true;
            }
            return true;
        }
        public boolean performClick() {
            super.performClick();
            return true;
        }
        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (!attached() || g == null || BoardGameScreen.this.board != this) return;
            if (focused) queueAI();
            else cancelAI();
        }
        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            closed = true;
            shutdownWorker();
            if (review != null) review.close();
        }
    }
}
