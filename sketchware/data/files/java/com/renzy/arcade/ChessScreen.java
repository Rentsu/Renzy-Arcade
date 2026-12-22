package com.renzy.arcade;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.os.SystemClock;
import android.widget.*;
import java.util.*;

/** Android adapter for ChessGame. No game rules in rendering code. */
public final class ChessScreen {
    private final Activity a;
    private final LinearLayout root;
    private final SharedPreferences prefs;
    private final ArcadeProfile profile;
    private final Runnable back, home;
    private ChessGame game = new ChessGame();
    private boolean vsAI = true, thinking = false, closed = false;
    private int elo = 0;
    private int depth = 2, selected = -1, lastFrom = -1, lastTo = -1, token = 0;
    private boolean displayTerminal = false;
    private boolean counted = false, milestonePending = false, paused = false;
    private int matchFlags;
    private final ChessMatchDisplay matchDisplay = new ChessMatchDisplay();
    private TextView blackClock, whiteClock;
    private CaptureTray blackCaptures, whiteCaptures;
    private ImageView blackAvatar, whiteAvatar;
    private Dialog settingsDialog;
    private TextView status, mode, blackPlayer, whitePlayer, lastMove, material, history, theme;
    private int boardTheme, pieceTheme;
    private TextView pieceThemeLabel;
    private String moves = "";
    private ChessReviewCache reviewCache;
    private Thread aiThread;
    private static final int MOVE_MS = 240;
    private Board board;
    private List<ChessGame.Move> legal = Collections.emptyList();
    public ChessScreen(Activity a, LinearLayout root, SharedPreferences prefs, ArcadeProfile profile,
        Runnable back, Runnable home, int choice) {
        this.a = a;
        this.root = root;
        this.prefs = prefs;
        this.profile = profile;
        this.back = back;
        this.home = home;
        String fen = prefs.getString("chess_fen", null);
        if (choice<0 && fen != null) {
            try {
                game.load(fen);
                vsAI = prefs.getBoolean("chess_ai", true);
                depth = Math.max(1, Math.min(3, prefs.getInt("chess_depth", 2)));
                elo = prefs.getInt("chess_elo", 0);
                if (!RenzyChessPlayer.validSavedMode(elo)) elo = 0;
                counted = prefs.getBoolean("chess_counted", true);
                matchFlags = prefs.getInt("chess_match_flags", 0);
                lastFrom = prefs.getInt("chess_from", -1);
                lastTo = prefs.getInt("chess_to", -1);
            } catch (RuntimeException e) {
                Toast.makeText(a, "Chess save invalid; starting a new board", Toast.LENGTH_SHORT).show();
            }
        }
        if (choice >= 0) {
            vsAI = choice != 0;
            elo = RenzyChessPlayer.validSavedMode(choice) ? choice:0;
            depth = choice == 0 || elo != 0 ? 2:Math.min(3, choice);
        }
        boardTheme = Math.max(0, Math.min(3, prefs.getInt("chess_board_theme", 3)));
        if (choice<0 && fen != null) moves = prefs.getString("chess_history_053", "");
        pieceTheme = prefs.getInt("chess_piece_theme_054", 0) == 1 ? 1:0;
        restoreDisplay(choice, fen);
        build();
        refresh();
        save();
        resetReview();
        if (ChessGame.terminal(game.status())) {
            milestonePending = true;
            board.post(new Runnable() {
                public void run() {
                    showResult();
                }
            });
        } else scheduleAI();
    }
    private int dp(float n) {
        return Math.round(n*a.getResources().getDisplayMetrics().density);
    }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        ArcadeStyle.text(t, bold);
        return t;
    }
    private TextView button(String s, View.OnClickListener click) {
        TextView t = label(s, 14, ArcadeStyle.FG, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(12), dp(12), dp(12));
        ArcadeStyle.clickable(t, ArcadeStyle.PANEL, ArcadeStyle.RAISED, 12);
        t.setOnClickListener(click);
        return t;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(a);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private void gap(LinearLayout l, int height) {
        l.addView(new View(a), new LinearLayout.LayoutParams(1, dp(height)));
    }
    private void build() {
        root.removeAllViews();
        root.setOrientation(1);
        root.setBackgroundColor(ArcadeStyle.BG);
        ArcadeStyle.screenPadding(root);
        View page = ArcadeLayouts.inflate(a, "arcade_chess", root);
        ArcadeStyle.chessChrome(page);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        ArcadeStyle.screenPadding(root);
        ArcadeLayouts.view(page, "chess_back").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pauseMatch();
            }
        });
        ArcadeLayouts.view(page, "chess_new").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (!milestonePending && !thinking && !board.busy()) openSettings();
                else Toast.makeText(ChessScreen.this.a, "Please wait for the current move", Toast.LENGTH_SHORT)
                    .show();
            }
        });
        final View settingsPage = ArcadeLayouts.inflate(a, "arcade_chess_settings", null);
        ArcadeStyle.chessSettingsChrome(settingsPage);
        settingsDialog = new Dialog(a);
        settingsDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        settingsDialog.setContentView(settingsPage);
        settingsDialog.setCanceledOnTouchOutside(true);
        mode = ArcadeLayouts.view(settingsPage, "chess_mode");
        status = ArcadeLayouts.view(settingsPage, "chess_status");
        blackPlayer = ArcadeLayouts.view(page, "chess_black_player");
        whitePlayer = ArcadeLayouts.view(page, "chess_white_player");
        lastMove = ArcadeLayouts.view(settingsPage, "chess_last_move");
        material = ArcadeLayouts.view(settingsPage, "chess_material");
        history = ArcadeLayouts.view(settingsPage, "chess_history");
        history.setMinHeight(dp(76));
        history.setLineSpacing(dp(8), 1f);
        history.setTypeface(Typeface.MONOSPACE);
        theme = ArcadeLayouts.view(settingsPage, "chess_theme");
        GamePolish.badge(mode, "ch53_badge");
        theme.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boardTheme =(boardTheme+1)%4;
                ChessScreen.this.prefs.edit().putInt("chess_board_theme", boardTheme).apply();
                refresh();
            }
        });
        pieceThemeLabel = ArcadeLayouts.view(settingsPage, "chess_piece_theme");
        pieceThemeLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pieceTheme = 1-pieceTheme;
                ChessScreen.this.prefs.edit().putInt("chess_piece_theme_054", pieceTheme).apply();
                refresh();
            }
        });
        ScrollView scroll = ArcadeLayouts.view(page, "chess_scroll");
        scroll.setFillViewport(true);
        LinearLayout host = ArcadeLayouts.view(page, "chess_board");
        board = new Board(a);
        host.addView(board, new LinearLayout.LayoutParams(-1, -2));
        blackClock = ArcadeLayouts.view(page, "chess_black_clock");
        whiteClock = ArcadeLayouts.view(page, "chess_white_clock");
        blackAvatar = ArcadeLayouts.view(page, "chess_black_avatar");
        whiteAvatar = ArcadeLayouts.view(page, "chess_white_avatar");
        blackCaptures = new CaptureTray(a, -1);
        whiteCaptures = new CaptureTray(a, 1);
        ((LinearLayout) ArcadeLayouts.view(page, "chess_black_captures")).addView(blackCaptures,
            new LinearLayout.LayoutParams(-1, -1));
        ((LinearLayout) ArcadeLayouts.view(page, "chess_white_captures")).addView(whiteCaptures,
            new LinearLayout.LayoutParams(-1, -1));
        board.post(clockTick);
        ArcadeLayouts.view(settingsPage, "chess_settings_close").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                settingsDialog.dismiss();
            }
        });
        ArcadeLayouts.view(settingsPage, "chess_settings_new").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                settingsDialog.dismiss();
                if (!milestonePending && !thinking && !board.busy()) chooseNew();
            }
        });
        ArcadeLayouts.view(settingsPage, "chess_rules").setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (milestonePending || thinking || board.busy()) return;
                settingsDialog.dismiss();
                ArcadeDialogs.info(ChessScreen.this.a, "Chess rules",
                        "White moves first. Select a piece and a legal destination. Gold marks the last "
                    + "move; red marks a king in check. Castling, en passant and all four promotion "
                    + "choices are supported. Checkmate wins; stalemate and basic insufficient material "
                    + "draw. This edition automatically draws at 50 moves without a pawn move or "
                    + "capture; threefold repetition is not implemented. AI plays Black.");
            }
        });
        ArcadeStyle.enter(page);
    }
    private void pauseMatch() {
        if (closed || paused || milestonePending) return;
        tickDisplay();
        paused = true;
        matchDisplay.pause();
        token++;
        cancelSearch();
        thinking = false;
        board.motion = null;
        save();
        refresh();
        ArcadeDialogs.pauseGame(a, "Your match, move history and clocks are saved.", new Runnable() {
            public void run() {
                if (closed || !board.isAttachedToWindow()) return;
                paused = false;
                matchDisplay.pause();
                refresh();
                scheduleAI();
            }
        }, new Runnable() {
            public void run() {
                save();
                stopDisplay();
                closed = true;
                token++;
                cancelSearch();
                back.run();
            }
        });
    }
    private void openSettings() {
        if (closed || settingsDialog.isShowing()) return;
        settingsDialog.show();
        Window w = settingsDialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(ArcadeStyle.BG));
            int width = Math.min(dp(520), Math.max(dp(180), root.getWidth()-dp(24)));
            int height = Math.min(dp(680), Math.max(dp(160), root.getHeight()-dp(32)));
            w.setLayout(width, height);
        }
    }
    private java.io.File engineFile() {
        return new java.io.File(a.getApplicationInfo().nativeLibraryDir, "libstockfish.so");
    }
    private java.io.File renzyEngineFile() {
        return RenzyChessPlayer.executable(new java.io.File(a.getApplicationInfo().nativeLibraryDir));
    }
    private void resetReview() {
        if (reviewCache != null) reviewCache.close();
        reviewCache = new ChessReviewCache(engineFile());
        reviewCache.offer(moves, game.encode());
    }
    private void newMatch(int choice) {
        if (closed) return;
        token++;
        cancelSearch();
        thinking = false;
        game = new ChessGame();
        vsAI = choice != 0;
        elo = RenzyChessPlayer.validSavedMode(choice) ? choice:0;
        depth = elo != 0 || choice == 0 ? 2:choice;
        selected = lastFrom = lastTo = -1;
        counted = false;
        matchFlags = 0;
        moves = "";
        resetReview();
        matchDisplay.reset();
        board.motion = null;
        save();
        refresh();
    }
    private void chooseNew() {
        ArcadeDialogs.choices(a, "Start a new chess game?", "Your current match will be replaced.",
            new String[] {
            "Local two-player", "Stockfish - Choose Elo", "Classic AI - Easy", "Classic AI - Normal",
                "Classic AI - Hard", "Renzy Chess - Choose difficulty"
        }, new ArcadeDialogs.Pick() {
            public void selected(int which) {
                if (closed) return;
                if (which == 1) {
                    ArcadeDialogs.elo(a, elo, new ArcadeDialogs.Pick() {
                        public void selected(int rating) {
                            newMatch(rating);
                        }
                    });
                } else if (which == 5) {
                    if (!StockfishEngine.available(renzyEngineFile())) {
                        ArcadeDialogs.info(a, "Renzy Chess unavailable",
                                "Install an ARM64 engine build. Your current match is unchanged.");
                        return;
                    }
                    ArcadeDialogs.choices(a, "Renzy Chess", "Search presets; no calibrated Elo.",
                            RenzyChessPlayer.options(), new ArcadeDialogs.Pick() {
                        public void selected(int level) {
                            newMatch(RenzyChessPlayer.EASY + level);
                        }
                    });
                } else newMatch(which == 0 ? 0:which-1);
            }
        });
    }
    private void refresh() {
        legal = game.legal();
        ChessGame.Status s = game.status();
        displayTerminal = ChessGame.terminal(s);
        mode.setText(vsAI ?(elo != 0 ? RenzyChessPlayer.label(elo):"Classic AI · "+new String[] {
            "Easy", "Normal", "Hard"
        }
        [depth-1]):"Local multiplayer");
        String msg;
        switch (s) {
            case WHITE_WINS:msg = "White wins · Checkmate";
            break;
            case BLACK_WINS:msg = "Black wins · Checkmate";
            break;
            case STALEMATE:msg = "Draw · Stalemate";
            break;
            case DRAW_MATERIAL:msg = "Draw · Insufficient material";
            break;
            case DRAW_FIFTY:msg = "Draw · 50-move rule";
            break;
            default:msg =(game.turn() == 1 ? "White":"Black")+" to move"+(s == ChessGame.Status.CHECK
                ? " · CHECK":"")+(thinking ? " · Thinking…":"");
        }
        status.setText(paused ? "Paused" : msg);
        int balance = 0;
        int[] values = {
            0, 1, 3, 3, 5, 9, 0
        };
        for (int p:game.board()) balance +=(p>0 ? 1:-1)*values[Math.abs(p)];
        material.setText((balance == 0 ? "Material equal":(balance>0 ? "White":"Black")+" +"+Math.abs(balance)
            +" material")+"\nClocks show elapsed thinking time, not a countdown."+(!matchDisplay.complete
            ? "\nCapture history incomplete for this older saved game; new captures are tracked.":""));
        history.setText(historyRows());
        theme.setText("Board theme  •  "+new String[] {
            "Slate", "Classic", "Walnut", "Follow board theme"
        }
        [boardTheme]);
        pieceThemeLabel.setText("Piece set  •  "+(pieceTheme == 0 ? "Chessnut":"Minimal"));
        boolean live = !paused && !ChessGame.terminal(s);
        String opponent = !vsAI ? "Player 2" : elo == 0 ? "Classic AI"
                : RenzyChessPlayer.valid(elo) ? RenzyChessPlayer.label(elo)
                : elo == StockfishEngine.FULL ? "Stockfish (Full)" : "Stockfish (" + elo + ")";
        blackPlayer.setText(opponent + (live && game.turn() == -1 ? "  •" : ""));
        whitePlayer.setText((vsAI ? "You":"Player 1")+(live && game.turn() == 1 ? "  •":""));
        skinPlayer(blackPlayer, live && game.turn() == -1);
        skinPlayer(whitePlayer, live && game.turn() == 1);
        blackCaptures.balance = Math.max(0, -balance);
        whiteCaptures.balance = Math.max(0, balance);
        blackCaptures.invalidate();
        whiteCaptures.invalidate();
        blackAvatar.setImageResource(ArcadeLayouts.id(a, "drawable", (pieceTheme == 0 ? "ch54_":"arc_piece_")
            +"b1"));
        whiteAvatar.setImageResource(ArcadeLayouts.id(a, "drawable", (pieceTheme == 0 ? "ch54_":"arc_piece_")
            +"w1"));
        refreshClocks();
        lastMove.setText("Move "+(game.pliesPlayed()/2+1)+"  ·  "+(lastFrom >= 0 && lastFrom<64 && lastTo >= 0
            && lastTo<64 ? ChessGame.name(lastFrom)+" → "+ChessGame.name(lastTo):"No move yet"));
        board.setContentDescription("Chess board. "+msg);
        board.invalidate();
    }
    private String historyRows() {
        if (moves.trim().isEmpty()) return "No moves yet\nMake your first move to begin.";
        StringBuilder rows = new StringBuilder();
        for (String entry:moves.split(" {3,}")) {
            entry = entry.trim();
            if (entry.length() == 0) continue;
            boolean white = entry.matches("[0-9]+\\. .*");
            if (rows.length()>0) rows.append(white ? "\n":"    ");
            rows.append(entry);
        }
        return rows.toString();
    }
    private void skinPlayer(TextView t, boolean active) {
        t.setTextColor(active ? ArcadeStyle.ACCENT:ArcadeStyle.FG);
        t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
    }
    private void restoreDisplay(int choice, String fen) {
        matchDisplay.reset();
        if (choice >= 0 || fen == null || game.pliesPlayed() == 0) return;
        if (game.encode().equals(prefs.getString("chess_display_fen_057", ""))) {
            matchDisplay.restore(prefs.getString("chess_captures_057", ""), prefs.getLong("chess_white_ms_057",
                0), prefs.getLong("chess_black_ms_057", 0), prefs.getBoolean("chess_captures_complete_057",
                false));
        } else matchDisplay.replay(moves, game.encode());
    }
    private boolean clockRunning() {
        return !closed && !paused && !milestonePending && board != null && board.isAttachedToWindow()
                && board.hasWindowFocus()
            && !a.isFinishing() && !a.isDestroyed() && !displayTerminal && !board.busy();
    }
    private void tickDisplay() {
        matchDisplay.tick(SystemClock.elapsedRealtime(), game.turn(), clockRunning());
    }
    private void refreshClocks() {
        if (blackClock == null || whiteClock == null) return;
        boolean live = !displayTerminal && !paused;
        styleClock(blackClock, -1, live);
        styleClock(whiteClock, 1, live);
    }
    private void styleClock(TextView t, int side, boolean live) {
        boolean active = live && game.turn() == side;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(active ? ArcadeStyle.SELECTED : ArcadeStyle.RAISED);
        bg.setCornerRadius(dp(8));
        bg.setStroke(dp(1), active ? ArcadeStyle.ACCENT : ArcadeStyle.BORDER);
        t.setBackground(bg);
        t.setTextColor(active ? ArcadeStyle.ACCENT : ArcadeStyle.MUTED);
        t.setTypeface(Typeface.create("sans-serif-monospace", Typeface.BOLD));
        t.setText(ChessMatchDisplay.format(matchDisplay.time(side)));
        t.setContentDescription((side == 1 ? "White":"Black")+" elapsed thinking time "+t.getText());
    }
    private final Runnable clockTick = new Runnable() {
        public void run() {
            if (closed || board == null || !board.isAttachedToWindow()) return;
            tickDisplay();
            refreshClocks();
            board.postDelayed(this, 250);
        }
    };
    private void putDisplay(SharedPreferences.Editor e) {
        e.putString("chess_display_fen_057", game.encode()).putString("chess_captures_057", matchDisplay.encode())
            .putBoolean("chess_captures_complete_057", matchDisplay.complete).putLong("chess_white_ms_057",
            matchDisplay.time(1)).putLong("chess_black_ms_057", matchDisplay.time(-1));
    }
    private void stopDisplay() {
        if (reviewCache != null) reviewCache.close();
        if (board == null) return;
        tickDisplay();
        board.removeCallbacks(clockTick);
        SharedPreferences.Editor e = prefs.edit();
        putDisplay(e);
        e.apply();
        matchDisplay.pause();
    }
    private final class CaptureTray extends View {
        final int side;
        int balance;
        final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        CaptureTray(Context c, int side) {
            super(c);
            this.side = side;
        }
        @Override protected void onDraw(Canvas c) {
            int[] counts = matchDisplay.captures(side);
            int total = 0;
            for (int n:counts) total += n;
            float h = getHeight(), w = getWidth();
            if (h <= 0 || w <= 0) return;
            float reserve = balance>0 ? dp(28):0;
            if (!matchDisplay.complete) reserve += dp(10);
            float cell = Math.min(dp(22), h), step = Math.min(cell*.82f, Math.max(1, (w-reserve-cell)/Math.max(1,
                total-1)));
            float x = 0;
            for (int p = 1; p <= 5; p++) for (int n = 0; n<counts[p]; n++) {
                board.piece(c, -side*p, x, (h-cell)/2, cell, 255, 1);
                x += step;
            }
            if (total>0) x += cell-step;
            String extra =(balance>0 ? "+"+balance:"")+(!matchDisplay.complete ? "*":"");
            if (extra.length()>0) {
                textPaint.setColor(ArcadeStyle.FG);
                textPaint.setTypeface(Typeface.DEFAULT_BOLD);
                textPaint.setTextSize(dp(12));
                c.drawText(extra, x+dp(2), h*.68f, textPaint);
            }
            setContentDescription(total+" captured pieces"+(balance>0 ? ", material advantage "+balance:"")
                +(!matchDisplay.complete ? ", partial history":""));
        }
    }
    private void save() {
        SharedPreferences.Editor e = prefs.edit().putString("chess_fen", game.encode()).putBoolean("chess_ai",
            vsAI).putInt("chess_depth", depth).putInt("chess_elo", elo).putInt("chess_from",
                    lastFrom).putInt("chess_to",
            lastTo).putString("chess_history_053", moves);
        putDisplay(e);
        ChessGame.Status s = game.status();
        if (!counted && ChessGame.terminal(s)) {
            counted = true;
            int winner = s == ChessGame.Status.WHITE_WINS ? 1 : s == ChessGame.Status.BLACK_WINS ? 2 : 3;
            ArcadeHistory.record(prefs, e, profile, "chess", GameHistory.competitive(winner, vsAI),
                vsAI ? (elo != 0 ? RenzyChessPlayer.label(elo) : "Classic AI · Level "+depth) : "Local",
                winner == 3 ? "Draw" : vsAI ? (winner == 1 ? "Victory" : "Defeat") : (winner == 1 ? "White wins"
                        : "Black wins"),
                game.pliesPlayed()+" plies");
            if (vsAI) {
                long streak = ArcadeResults.nextStreak(prefs.getLong("chess_streak", 0), s, true);
                e.putLong("chess_streak", streak).putLong("chess_best_streak", Math.max(streak,
                        prefs.getLong("chess_best_streak",
                    0)));
            }
            long n = prefs.getLong("chess_finished", 0);
            e.putLong("chess_finished", n == Long.MAX_VALUE ? n:n+1);
            if (vsAI && s == ChessGame.Status.WHITE_WINS) {
                long wins = prefs.getLong("chess_wins", 0);
                e.putLong("chess_wins", wins == Long.MAX_VALUE ? wins:wins+1);
                profile.xp = profile.xp>Long.MAX_VALUE-25 ? Long.MAX_VALUE:profile.xp+25;
                e.putLong("xp", profile.xp);
            } else if (vsAI && s == ChessGame.Status.BLACK_WINS) {
                long losses = prefs.getLong("chess_losses", 0);
                e.putLong("chess_losses", losses == Long.MAX_VALUE ? losses:losses+1);
            } else if (vsAI) {
                long draws = prefs.getLong("chess_draws", 0);
                e.putLong("chess_draws", draws == Long.MAX_VALUE ? draws:draws+1);
            }
        }
        e.putInt("chess_achievements", profile.chessFlags).putBoolean("chess_counted",
                counted).putInt("chess_match_flags",
            matchFlags).apply();
    }
    private void tap(int i) {
        if (closed || paused || thinking || milestonePending || board.busy() || ChessGame.terminal(game.status())
            ||(vsAI && game.turn() == -1)) return;
        if (game.piece(i)*game.turn()>0) {
            selected = i;
            board.selectionStart = SystemClock.uptimeMillis();
            board.invalidate();
            return;
        }
        if (selected<0) return;
        final List<ChessGame.Move> matches = new ArrayList<>();
        for (ChessGame.Move m:legal) if (m.from == selected && m.to == i) matches.add(m);
        if (matches.isEmpty()) {
            selected = -1;
            board.invalidate();
            return;
        }
        if (matches.size() == 1) {
            play(matches.get(0));
            return;
        }
        final String before = game.encode();
        ArcadeDialogs.promotion(a, game.turn(), pieceTheme, new ArcadeDialogs.Pick() {
            public void selected(int n) {
                if (closed || !before.equals(game.encode())) return;
                int p = new int[] {
                    ChessGame.Q, ChessGame.R, ChessGame.B, ChessGame.N
                }
                [n];
                for (ChessGame.Move m:matches) if (m.promotion == p) {
                    play(m);
                    return;
                }
            }
        });
    }
    private void play(ChessGame.Move m) {
        int[] before = game.board();
        int mover = game.turn();
        int oldFlags = profile.achievementFlags();
        tickDisplay();
        if (!game.play(m)) return;
        matchDisplay.pause();
        lastFrom = m.from;
        lastTo = m.to;
        selected = -1;
        ChessMotion motion = new ChessMotion(before, m);
        matchDisplay.capture(mover, motion.captured);
        board.beginMove(motion);
        GamePolish.sound(a, prefs, motion.captured != 0 ? "ch53_capture":"ch53_move");
        String entry =(mover == 1 ?((game.pliesPlayed()+1)/2)+". ":"")+m.toString();
        moves = moves.isEmpty() ? entry:moves+"   "+entry;
        reviewCache.append(m.toString(), game.pliesPlayed());
        ChessGame.Status result = game.status();
        profile.chessFlags = ArcadeMilestones.chessFlags(profile.chessFlags, !vsAI || mover == 1,
            game.inCheck(game.turn()), motion.rookFrom >= 0, m.promotion != 0,
                    vsAI && result == ChessGame.Status.WHITE_WINS);
        final int flags = ArcadeMilestones.newFlags(oldFlags, profile.achievementFlags());
        matchFlags|=flags;
        milestonePending = flags != 0 || ChessGame.terminal(result);
        save();
        refresh();
        final int animationToken = token;
        board.postDelayed(new Runnable() {
            public void run() {
                if (closed || animationToken != token || !board.isAttachedToWindow() || a.isFinishing()
                    || a.isDestroyed()) {
                    milestonePending = false;
                    return;
                }
                if (ChessGame.terminal(game.status())) {
                    showResult();
                    return;
                }
                if (flags != 0) ArcadeDialogs.milestone(a, 0, flags, false, new Runnable() {
                    public void run() {
                        milestonePending = false;
                        if (!closed && animationToken == token && board.isAttachedToWindow() && !a.isFinishing()
                            && !a.isDestroyed()) scheduleAI();
                    }
                });
                else scheduleAI();
            }
        }, MOVE_MS+20);
    }
    private void showResult() {
        if (closed || !board.isAttachedToWindow() || a.isFinishing() || a.isDestroyed()) return;
        milestonePending = true;
        ArcadeResults r = ArcadeResults.chess(game, vsAI, prefs.getLong("chess_best_streak", 0),
            matchFlags);
        ArcadeDialogs.result(a, r, new Runnable() {
            public void run() {
                token++;
                cancelSearch();
                thinking = false;
                milestonePending = false;
                game = new ChessGame();
                selected = lastFrom = lastTo = -1;
                counted = false;
                matchFlags = 0;
                moves = "";
                resetReview();
                matchDisplay.reset();
                board.motion = null;
                save();
                refresh();
            }
        }, new Runnable() {
            public void run() {
                stopDisplay();
                closed = true;
                token++;
                cancelSearch();
                home.run();
            }
        }, new Runnable() {
            public void run() {
                stopDisplay();
                closed = true;
                token++;
                cancelSearch();
                back.run();
            }
        }, new Runnable() {
            public void run() {
                String opponent = vsAI ? (elo == 0 ? "Classic AI" : RenzyChessPlayer.label(elo)) : "Player 2";
                ChessReviewDialog.show(a, reviewCache, moves, game.encode(), boardTheme, pieceTheme,
                    vsAI ? "You" : "Player 1", opponent);
            }
        });
    }
    private void cancelSearch() {
        Thread obsolete = aiThread;
        aiThread = null;
        if (obsolete != null) obsolete.interrupt();
    }
    private void scheduleAI() {
        if (closed || paused || thinking || milestonePending || board == null || !board.hasWindowFocus() || !vsAI
                || game.turn() != -1 || ChessGame.terminal(game.status())) return;
        thinking = true;
        refresh();
        final int job = ++token, level = depth, rating = elo;
        final java.io.File executable = RenzyChessPlayer.valid(rating) ? renzyEngineFile() : engineFile();
        final ChessGame snapshot = game.copy();
        final String moveHistory = moves;
        aiThread = new Thread(new Runnable() {
            public void run() {
                ChessGame.Move pick = null;
                String reason = "AI could not move";
                try {
                    pick = rating == 0 ? snapshot.bestMove(level)
                            : RenzyChessPlayer.valid(rating)
                            ? RenzyChessPlayer.bestMove(executable, snapshot, moveHistory, rating)
                            : StockfishEngine.bestMove(executable, snapshot, rating, 1200);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (Exception e) {
                    if (rating != 0) reason = RenzyChessPlayer.label(rating) + ": "+(e.getMessage() == null ? "Engine error":e.getMessage());
                }
                if (Thread.currentThread().isInterrupted()) return;
                final String failure = reason;
                final ChessGame.Move answer = pick;
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        if (closed || paused || job != token || a.isFinishing() || a.isDestroyed()
                                || !board.isAttachedToWindow() || !board.hasWindowFocus()) return;
                        aiThread = null;
                        thinking = false;
                        if (answer != null) {
                            play(answer);
                        } else {
                            refresh();
                            status.setText(failure+" · Start a new game");
                            Toast.makeText(ChessScreen.this.a, failure+" · Open Settings to start a new game",
                                Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }, "ArcadeChessAI");
        aiThread.start();
    }
    private final class Board extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Typeface glyph = Typeface.create("serif", Typeface.NORMAL);
        private final String[] white = {
            "", "♙", "♘", "♗", "♖", "♕", "♔"
        }, black = {
            "", "♟", "♞", "♝", "♜", "♛", "♚"
        };
        private final Bitmap[] sprites = new Bitmap[13], chessnut = new Bitmap[13];
        private final Paint artPaint = new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final RectF artRect = new RectF();
        private ChessMotion motion;
        private long moveStart, selectionStart;
        boolean busy() {
            return motion != null && SystemClock.uptimeMillis()-moveStart<MOVE_MS;
        }
        void beginMove(ChessMotion m) {
            motion = m;
            moveStart = SystemClock.uptimeMillis();
            invalidate();
        }
        Board(Context c) {
            super(c);
            for (int side:new int[] {
                -1, 1
            }) for (int i = 1;
            i <= 6;
            i++) {
                int id = c.getResources().getIdentifier("arc_piece_"+(side>0 ? "w":"b")+i, "drawable",
                    c.getPackageName());
                if (id != 0) sprites[6+side*i] = ArcadeBitmapCache.get(c.getResources(), id, false);
                int nut = c.getResources().getIdentifier("ch54_"+(side>0 ? "w":"b")+i, "drawable",
                    c.getPackageName());
                if (nut != 0) chessnut[6+side*i] = ArcadeBitmapCache.get(c.getResources(), nut, false);
            }
            setFocusable(true);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            matchDisplay.pause();
            if (Board.this != ChessScreen.this.board || closed) return;
            if (focused) {
                tickDisplay();
                scheduleAI();
            } else {
                if (thinking) {
                    token++;
                    cancelSearch();
                    thinking = false;
                    refresh();
                }
                if (game.encode().equals(prefs.getString("chess_fen", ""))) {
                    SharedPreferences.Editor e = prefs.edit();
                    putDisplay(e);
                    e.apply();
                }
            }
        }
        @Override protected void onDetachedFromWindow() {
            token++;
            cancelSearch();
            thinking = false;
            if (reviewCache != null) reviewCache.close();
            if (!closed && game.encode().equals(prefs.getString("chess_fen", ""))) stopDisplay();
            else removeCallbacks(clockTick);
            super.onDetachedFromWindow();
        }
        @Override protected void onMeasure(int w, int h) {
            int width = MeasureSpec.getSize(w);
            int height = width;
            if (MeasureSpec.getMode(h) == MeasureSpec.AT_MOST) height = Math.min(height, MeasureSpec.getSize(h));
            else if (MeasureSpec.getMode(h) == MeasureSpec.EXACTLY) height = MeasureSpec.getSize(h);
            setMeasuredDimension(width, Math.max(0, height));
        }
        float size() {
            return Math.min(getWidth(), getHeight());
        }
        float left() {
            return (getWidth()-size())/2;
        }
        float top() {
            return (getHeight()-size())/2;
        }
        private void piece(Canvas c, int v, float x, float y, float cell, int alpha, float scale) {
            if (v == 0) return;
            Bitmap bitmap = pieceTheme == 0 ? chessnut[6+v]:sprites[6+v];
            if (bitmap == null) bitmap = sprites[6+v];
            if (bitmap != null) {
                float half = cell*.48f*scale, cx = x+cell/2, cy = y+cell/2;
                artRect.set(cx-half, cy-half, cx+half, cy+half);
                artPaint.setAlpha(alpha);
                c.drawBitmap(bitmap, null, artRect, artPaint);
                return;
            }
            String s = v>0 ? white[v]:black[-v];
            p.setTypeface(glyph);
            p.setTextSize(cell*.79f*scale);
            p.setTextAlign(Paint.Align.CENTER);
            float base = y+cell/2-(p.ascent()+p.descent())/2;
            p.setColor(v>0 ? 0xff162633:0xffe1e9ec);
            p.setAlpha(alpha);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1, cell*.025f));
            c.drawText(s, x+cell/2, base, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(v>0 ? 0xfffbf5e9:0xff182735);
            p.setAlpha(alpha);
            c.drawText(s, x+cell/2, base, p);
            p.setAlpha(255);
        }
        private void flying(Canvas c, int v, int from, int to, float u, float l, float t, float cell) {
            float x = l+(from%8+(to%8-from%8)*u)*cell, y = t+(from/8+(to/8-from/8)*u)*cell;
            piece(c, v, x, y, cell, 255, 1+.035f*(float) Math.sin(Math.PI*u));
        }
        private final GamePalette boardPalette = new GamePalette(ArcadeStyle.boardTheme());
        @Override protected void onDraw(Canvas c) {
            float size = size(), cell = size/8, l = left(), t = top();
            if (cell <= 0) return;
            long now = SystemClock.uptimeMillis();
            float progress = motion == null ? 1:Math.min(1, (now-moveStart)/(float) MOVE_MS);
            if (progress >= 1) motion = null;
            float selection = selected<0 ? 1:Math.min(1, (now-selectionStart)/150f);
            boolean check = game.inCheck(game.turn());
            for (int i = 0; i<64; i++) {
                int col = i%8, r = i/8, v = game.piece(i);
                float x = l+col*cell, y = t+r*cell;
                p.setColor(boardPalette.chessSquare(boardTheme, (col+r)%2 == 0));
                c.drawRect(x, y, x+cell, y+cell, p);
                if (i == lastFrom || i == lastTo) {
                    p.setColor(boardTheme == 3 ? (boardPalette.theme.warning & 0xffffff) | 0x99000000 : 0xb8f5f568);
                    c.drawRect(x, y, x+cell, y+cell, p);
                }
                if (i == selected) {
                    p.setColor(boardTheme == 3 ? boardPalette.theme.fill : 0xffb9e27c);
                    c.drawRect(x, y, x+cell, y+cell, p);
                }
                if (check && v == game.turn()*ChessGame.K) {
                    p.setColor(boardTheme == 3 ? boardPalette.theme.error : 0xffe37a78);
                    c.drawRect(x, y, x+cell, y+cell, p);
                }
                boolean target = false;
                for (ChessGame.Move m:legal) if (m.from == selected && m.to == i) {
                    target = true;
                    break;
                }
                if (target) {
                    p.setColor(boardTheme == 3 ? GamePalette.inkFor(boardPalette.chessSquare(boardTheme, (col+r)%2 == 0)) : 0x99405036);
                    float radius = cell*(v == 0 ?.13f:.43f)*(.65f+.35f*ArcadeModes.ease(selection));
                    if (v != 0) {
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(cell*.07f);
                    }
                    c.drawCircle(x+cell/2, y+cell/2, radius, p);
                    p.setStyle(Paint.Style.FILL);
                }
            }
            for (int i = 0; i<64; i++) {
                int v = game.piece(i);
                if (v != 0 &&(motion == null || !motion.movingDestination(i))) piece(c, v, l+i%8*cell,
                    t+i/8*cell, cell, 255, 1);
            }
            if (motion != null) {
                float u = ArcadeModes.ease(progress);
                if (motion.captured != 0) {
                    int i = motion.captureSquare;
                    piece(c, motion.captured, l+i%8*cell, t+i/8*cell, cell, (int)(255*(1-progress)),
                        1-.18f*progress);
                }
                if (motion.rookFrom >= 0) flying(c, (motion.piece>0 ? 1:-1)*ChessGame.R, motion.rookFrom,
                    motion.rookTo, u, l, t, cell);
                flying(c, motion.piece, motion.from, motion.to, u, l, t, cell);
            }
            p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            p.setTextSize(cell*.16f);
            p.setTextAlign(Paint.Align.LEFT);
            for (int i = 0; i<8; i++) {
                p.setColor(boardTheme == 3 ? GamePalette.inkFor(boardPalette.chessSquare(boardTheme, i%2 == 0)) : i%2 == 0 ? 0xff334559:0xfff4f4e8);
                c.drawText(String.valueOf(8-i), l+cell*.055f, t+i*cell+cell*.19f, p);
                p.setColor(boardTheme == 3 ? GamePalette.inkFor(boardPalette.chessSquare(boardTheme, i%2 != 0)) : i%2 == 0 ? 0xfff4f4e8:0xff334559);
                c.drawText(String.valueOf((char)('a'+i)), l+i*cell+cell*.80f, t+size-cell*.07f, p);
            }
            p.setTextAlign(Paint.Align.CENTER);
            if (motion != null || selection<1) postInvalidateOnAnimation();
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                getParent().requestDisallowInterceptTouchEvent(false);
                float x = e.getX()-left(), y = e.getY()-top(), s = size();
                if (x >= 0 && y >= 0 && x<s && y<s) {
                    tap((int)(y/(s/8))*8+(int)(x/(s/8)));
                    performClick();
                }
                return true;
            }
            if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        @Override public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}
