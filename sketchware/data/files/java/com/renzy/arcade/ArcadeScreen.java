package com.renzy.arcade;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.Random;

/** Hub and Android adapter. All puzzle rules live in Game2048. */
public final class ArcadeScreen {
    private final Runnable homeAction, gamesAction;
    private int activeTab = -1;
    private int lobbyOrigin = 0;
    private final Activity activity;
    private final LinearLayout root;
    private final LinearLayout homeShell;
    private final ArcadeHubUi hubUi;
    private boolean subpage;
    private String subpageTitle = "";
    private boolean backupFromSettings;
    private final SharedPreferences prefs;
    private final Game2048 game = new Game2048(new Random());
    private final ArcadeProfile profile = new ArcadeProfile();
    private ArcadeModes.Puzzle puzzleMode = ArcadeModes.Puzzle.CLASSIC;
    private boolean hasSave, puzzleCounted;
    private int historyFilter = -1, historyPage;
    private int runRecords, runFlags;
    private TextView scoreText, bestText, statusText, gainText, goalText;
    private BoardView board;
    private final String[] names = {
        "2048", "Chess", "Tower Defense", "Dungeon Quest", "Geometry Rush", "Pixel Sandbox", "Survivor",
            "Rhythm Rush", "Pixel RPG", "Open World", "Factory Builder", "City Builder"
    };
    private final String[] genres = {
        "PUZZLE", "STRATEGY", "STRATEGY", "ROGUELIKE", "PLATFORMER", "SANDBOX", "ACTION", "RHYTHM",
            "ADVENTURE", "SURVIVAL", "SIMULATION", "SIMULATION"
    };
    private final String[] symbols = {
        "2048", "♞", "TD", "DQ", "△", "▦", "S", "♫", "RPG", "OW", "FB", "CB"
    };
    private final int[] colors = {
        0xffbd873d, 0xff566881, 0xff257c77, 0xff7653aa, 0xff3563be, 0xff43805c, 0xff9b4864, 0xffa34d93,
            0xff6b58ad, 0xff327a6b, 0xff596578, 0xff4477a2
    };
    /** MainActivity owns navigation events and editable tab visibility blocks. */
    public static void attach(Activity a, LinearLayout r, Runnable homeAction) {
        attach(a, r, homeAction, homeAction);
    }
    public static void attach(Activity a, LinearLayout r, Runnable homeAction,
        Runnable gamesAction) {
        ArcadeScreen screen = new ArcadeScreen(a, r, homeAction, gamesAction);
        r.setTag(screen);
    }
    /** System Back uses the same exit actions as the visible in-app arrows. */
    public static void onBackPressed(LinearLayout r) {
        Object owner = r.getTag();
        if (owner instanceof ArcadeScreen) {
            ((ArcadeScreen) owner).navigateBack();
        }
    }
    private static ArcadeScreen get(LinearLayout r) {
        return (ArcadeScreen) r.getTag();
    }
    public static boolean prepareTab(LinearLayout r, int tab) {
        return get(r).prepareTab(tab);
    }
    public static void openPuzzleLobby(LinearLayout r) {
        get(r).puzzleLobby();
    }
    public static void openChessLobby(LinearLayout r) {
        get(r).chessLobby();
    }
    public static void openRushLobby(LinearLayout r) {
        get(r).rushLobby();
    }
    public static void openTowerLobby(LinearLayout r) {
        get(r).towerLobby();
    }
    public static void openRhythmLobby(LinearLayout r) {
        get(r).rhythmLobby();
    }
    private ArcadeScreen(Activity a, LinearLayout r, Runnable action, Runnable games) {
        activity = a;
        root = r;
        homeAction = action;
        gamesAction = games;
        homeShell = ArcadeLayouts.view(r, "hub_shell");
        prefs = a.getSharedPreferences("renzy_arcade_v1", Context.MODE_PRIVATE);
        ArcadeStyle.loadTheme(prefs);
        DailyClock.refresh(prefs);
        ArcadeStyle.installEdgeToEdge(a, r);
        load();
        v(homeShell, "cover_puzzle").setClipToOutline(true);
        v(homeShell, "cover_chess").setClipToOutline(true);
        v(homeShell, "cover_rush").setClipToOutline(true);
        v(homeShell, "cover_rhythm").setClipToOutline(true);
        v(homeShell, "cover_tower").setClipToOutline(true);
        for (final boolean connect : new boolean[]{false, true}) {
            String id = connect ? "cover_connect4" : "cover_tictactoe";
            v(homeShell, id).setClipToOutline(true);
            set(homeShell, id + "_title", connect ? "Connect 4" : "Tic Tac Toe");
            set(homeShell, id + "_genre", "STRATEGY");
            View.OnClickListener open = new View.OnClickListener() {
                public void onClick(View v) {
                    boardLobby(connect);
                }
            };
            click(homeShell, id, open);
            click(homeShell, id + "_play", open);
        }
        v(homeShell, "cover_mines").setClipToOutline(true);
        set(homeShell, "cover_mines_title", "Minesweeper");
        set(homeShell, "cover_mines_genre", "PUZZLE  ·  3 LEVELS");
        View.OnClickListener mines = new View.OnClickListener() {
            public void onClick(View v) {
                minesLobby();
            }
        };
        click(homeShell, "cover_mines", mines);
        click(homeShell, "cover_mines_play", mines);
        v(homeShell, "cover_sudoku").setClipToOutline(true);
        set(homeShell, "cover_sudoku_title", "Sudoku");
        set(homeShell, "cover_sudoku_genre", "PUZZLE  ·  3 LEVELS");
        View.OnClickListener sudoku = new View.OnClickListener() {
            public void onClick(View v) {
                sudokuLobby();
            }
        };
        click(homeShell, "cover_sudoku", sudoku);
        click(homeShell, "cover_sudoku_play", sudoku);
        v(homeShell, "cover_solitaire").setClipToOutline(true);
        set(homeShell, "cover_solitaire_title", "Solitaire");
        set(homeShell, "cover_solitaire_genre", "CARD PUZZLE  ·  2 MODES");
        View.OnClickListener solitaire = new View.OnClickListener() {
            public void onClick(View v) {
                solitaireLobby();
            }
        };
        click(homeShell, "cover_solitaire", solitaire);
        click(homeShell, "cover_solitaire_play", solitaire);
        LinearLayout planned = v(homeShell, "home_planned");
        planned.removeAllViews();
        for (int i = 2; i<names.length; i++) {
            if (i == 2 || i == 4 || i == 7) continue;
            TextView line = text(names[i], 14, ArcadeStyle.MUTED, false);
            line.setPadding(dp(6), dp(12), dp(6), dp(12));
            planned.addView(line);
        }
        hubUi = new ArcadeHubUi(a, homeShell, settingsAction());
    }
    private void load() {
        profile.xp = Math.max(0, prefs.getLong("xp", 0));
        profile.best2048 = Math.max(0, prefs.getLong("best", 0));
        profile.totalMoves = Math.max(0, prefs.getLong("moves", 0));
        profile.gamesStarted = Math.max(0, prefs.getLong("started", 0));
        profile.bestTile = Math.max(0, prefs.getInt("tile", 0));
        restoreAchievements();
        loadPuzzle(ArcadeModes.Puzzle.CLASSIC);
    }
    private void restoreAchievements() {
        java.util.Map<String, ?> records = prefs.getAll();
        AchievementRecords.restore(profile, records);
        String[] keys = {"chess_achievements", "rush_flags", "rhythm_flags", "tower_flags", "board_flags"};
        int[] flags = {profile.chessFlags, profile.rushFlags, profile.rhythmFlags, profile.towerFlags,
                profile.boardFlags};
        SharedPreferences.Editor editor = prefs.edit();
        boolean changed = false;
        for (int i = 0; i < keys.length; i++) {
            Object old = records.get(keys[i]);
            if (old == null && flags[i] == 0) continue;
            if (!Integer.valueOf(flags[i]).equals(old)) {
                editor.putInt(keys[i], flags[i]);
                changed = true;
            }
        }
        if (changed) editor.apply();
    }
    private void loadPuzzle(ArcadeModes.Puzzle m) {
        puzzleMode = m;
        hasSave = false;
        puzzleCounted = false;
        runRecords = prefs.getInt(m.saveKey+"_records", 0);
        runFlags = prefs.getInt(m.saveKey+"_flags", 0);
        String s = prefs.getString(m.saveKey, null);
        if (s != null) try {
            game.decode(s);
            hasSave = true;
            // Do not invent history for already completed legacy saves.
            puzzleCounted = prefs.getBoolean(m.saveKey+"_history_counted", m.finished(game));
        } catch (RuntimeException e) {
            Toast.makeText(activity, "Saved game could not be restored", Toast.LENGTH_SHORT).show();
        }
    }
    private void save() {
        SharedPreferences.Editor e = prefs.edit().putLong("xp", profile.xp).putLong("best", profile.best2048)
            .putLong("moves", profile.totalMoves).putLong("started", profile.gamesStarted).putInt("tile",
            profile.bestTile);
        if (hasSave) {
            if (!puzzleCounted && puzzleMode.finished(game)) {
                puzzleCounted = true;
                ArcadeHistory.record(prefs, e, profile, "2048", GameHistory.Outcome.COMPLETED, puzzleMode.title,
                    puzzleMode == ArcadeModes.Puzzle.ATTACK && game.moves() >= puzzleMode.limit ? "Run complete"
                            : "No more moves",
                    game.score()+" pts · Tile "+game.highest()+" · "+game.moves()+" moves");
            }
            e.putBoolean(puzzleMode.saveKey+"_history_counted", puzzleCounted);
            e.putString(puzzleMode.saveKey, game.encode()).putInt(puzzleMode.saveKey+"_records",
                runRecords).putInt(puzzleMode.saveKey+"_flags", runFlags);
            if (puzzleMode == ArcadeModes.Puzzle.ATTACK) e.putLong(puzzleMode.bestKey,
                    Math.max(prefs.getLong(puzzleMode.bestKey,
                0), game.score()));
        }
        e.apply();
    }
    private int dp(float x) {
        return Math.round(x*activity.getResources().getDisplayMetrics().density);
    }
    private GradientDrawable rounded(int c, int r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(c);
        d.setCornerRadius(dp(r));
        return d;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(activity);
        l.setOrientation(1);
        return l;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(activity);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(activity);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        ArcadeStyle.text(t, bold);
        t.setLineSpacing(dp(2), 1f);
        return t;
    }
    private TextView button(String s, View.OnClickListener listener) {
        TextView t = text(s, 14, ArcadeStyle.FG, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(8), dp(10), dp(8), dp(10));
        t.setMinHeight(dp(48));
        if (s.equals("Records") || s.startsWith("Coming next")) ArcadeStyle.clickable(t, ArcadeStyle.PANEL,
            ArcadeStyle.PANEL, 18);
        else t.setBackground(new
                android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(ArcadeStyle.RIPPLE),
            null, rounded(0xffffffff, 12)));
        t.setOnClickListener(listener);
        return t;
    }
    private void space(LinearLayout l, int h) {
        View v = new View(activity);
        l.addView(v, new LinearLayout.LayoutParams(1, dp(h)));
    }
    private void weighted(LinearLayout l, View v, int h) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, h<0 ? h:dp(h), 1);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        l.addView(v, p);
    }
    private void resetRoot() {
        activeTab = -1;
        root.removeAllViews();
        root.setOrientation(1);
        SahurWallpaper.apply(root);
        ArcadeStyle.screenPadding(root);
    }
    private void hub() {
        homeAction.run();
    }
    private void returnToLobbyOrigin() {
        if (lobbyOrigin == 1) gamesAction.run();
        else if (lobbyOrigin == 2 || lobbyOrigin == 3) prepareTab(lobbyOrigin);
        else homeAction.run();
    }
    private void navigateBack() {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        if (homeShell.getParent() == root) {
            if (subpage) {
                closeSubpage();
                return;
            }
            if (activeTab != 0) {
                hub();
            } else {
                ArcadeDialogs.confirm(activity, "Exit Renzy Arcade?",
                    "Saved games and records will be kept.", "Exit", new Runnable() {
                        public void run() {
                            activity.finish();
                        }
                    });
            }
            return;
        }
        // Only the currently attached screen can own a back action.
        // Dialog windows handle their own Back before this Activity receives it.
        String[] exits = {
            "puzzle_back", "chess_back", "rush_back", "rhythm_back",
            "tower_back", "line_back", "sudoku_back", "solitaire_back", "lobby_back"
        };
        for (String name : exits) {
            int id = activity.getResources().getIdentifier(name, "id",
                activity.getPackageName());
            if (id == 0) continue;
            View arrow = root.findViewById(id);
            if (arrow != null && arrow.isShown() && arrow.isEnabled()) {
                arrow.performClick();
                return;
            }
        }
        // Unknown/transitional page: avoid accidentally discarding a live game.
    }
    private <T extends View> T v(View parent, String id) {
        return ArcadeLayouts.view(parent, id);
    }
    private void click(View parent, String id, View.OnClickListener listener) {
        View target = v(parent, id);
        target.setOnClickListener(listener);
        target.setFocusable(true);
    }
    private void visible(View parent, String id, boolean show) {
        v(parent, id).setVisibility(show ? View.VISIBLE:View.GONE);
    }
    private void set(View parent, String id, String value) {
        ((TextView) v(parent, id)).setText(value);
    }
    private boolean prepareTab(int tab) {
        if (tab<0 || tab>3) throw new IllegalArgumentException("Invalid tab");
        boolean attached = homeShell.getParent() == root;
        if (attached && activeTab == tab && !subpage) return false;
        board = null;
        // Reattach only when returning from a game/lobby, never when changing tabs.
        if (!attached) {
            resetRoot();
            root.addView(homeShell, new LinearLayout.LayoutParams(-1, -1));
        }
        activeTab = tab;
        subpage = false;
        subpageTitle = "";
        backupFromSettings = false;
        restoreAchievements();
        hubUi.tab(tab, settingsAction());
        for (String id : new String[]{"cover_tictactoe", "cover_connect4", "home_gap_tictactoe", "home_gap_connect4",
                "cover_mines", "home_gap_mines", "cover_sudoku", "home_gap_sudoku", "cover_solitaire",
                "home_gap_solitaire"})
            visible(homeShell, id, tab == 0 || tab == 1);
        homeShell.animate().cancel();
        homeShell.setAlpha(1f);
        homeShell.setTranslationY(0f);
        set(homeShell, "home_count", GameHistory.NAMES.length + " GAMES");
        set(homeShell, "home_progress_level", String.valueOf(profile.level()));
        set(homeShell, "home_progress_xp", (profile.xp%100)+" / 100 XP\n"+profile.achievements()+" / "
            +(ArcadeMilestones.LABELS.length + (DapithayaMilestone.unlocked(profile.xp) ? 1 : 0))+" achievements");
        LinearLayout track = v(homeShell, "home_progress_bar");
        float xp = profile.xp%100;
        View fill = v(homeShell, "home_progress_fill"), empty = v(homeShell, "home_progress_empty");
        fill.setLayoutParams(new LinearLayout.LayoutParams(0, -1, xp));
        empty.setLayoutParams(new LinearLayout.LayoutParams(0, -1, 100-xp));
        fill.setVisibility(xp == 0 ? View.GONE:View.VISIBLE);
        empty.setVisibility(xp == 100 ? View.GONE:View.VISIBLE);
        track.setContentDescription((long) xp+" of 100 XP");
        LinearLayout extra = hubUi.body;
        extra.removeAllViews();
        if (tab == 0) renderHome(extra);
        else if (tab == 1) hubUi.library(extra, gameChoice());
        else if (tab == 2) {
            addHistory(extra);
            space(extra, 12);
            hubUi.section(extra, "All-time bests", null, null);
            final LinearLayout details = hubUi.column();
            details.setVisibility(View.GONE);
            hubUi.rowCard(extra, "All-time records", "Lifetime scores and milestones by game", "View",
                    new View.OnClickListener() {
                public void onClick(View v) {
                    details.setVisibility(details.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                }
            });
            extra.addView(details);
            extra = details;
            extra.addView(text("2048", 21, ArcadeStyle.FG, true));
            recordRow(extra, "Classic best", profile.best2048);
            recordRow(extra, "Score Attack best", prefs.getLong("best_attack", 0));
            recordRow(extra, "Highest tile", profile.bestTile);
            recordRow(extra, "Valid moves", profile.totalMoves);
            space(extra, 20);
            extra.addView(text("Chess", 21, ArcadeStyle.FG, true));
            recordRow(extra, "Finished matches", prefs.getLong("chess_finished", 0));
            recordRow(extra, "AI wins", prefs.getLong("chess_wins", 0));
            recordRow(extra, "AI losses", prefs.getLong("chess_losses", 0));
            recordRow(extra, "AI draws", prefs.getLong("chess_draws", 0));
            recordRow(extra, "Best AI win streak", prefs.getLong("chess_best_streak", 0));
            space(extra, 20);
            extra.addView(text("Geometry Rush", 21, ArcadeStyle.FG, true));
            for (int i = 0; i<GeometryGame.LEVELS.length; i++) recordLine(extra, GeometryGame.LEVELS[i],
                prefs.getInt("rush_best_"+i, 0)+"%", ArcadeStyle.FG);
            recordRow(extra, "Levels cleared", Integer.bitCount(prefs.getInt("rush_clears", 0)&7));
            space(extra, 20);
            extra.addView(text("Rhythm Rush", 21, ArcadeStyle.FG, true));
            for (int i = 0; i<RhythmGame.LEVELS.length; i++) {
                recordLine(extra, RhythmGame.LEVELS[i], prefs.getInt("rhythm_best_"+i,
                        0)+" pts · "+prefs.getInt("rhythm_acc_"
                    +i, 0)+"%", ArcadeStyle.FG);
            }
            recordRow(extra, "Best combo", prefs.getInt("rhythm_combo", 0));
            recordRow(extra, "Charts cleared", Integer.bitCount(prefs.getInt("rhythm_clears", 0)&7));
            space(extra, 20);
            for (String key : new String[]{"tictactoe", "connect4"}) {
                extra.addView(text(key.equals("tictactoe") ? "Tic Tac Toe" : "Connect 4", 21, ArcadeStyle.FG, true));
                recordRow(extra, "Finished matches", prefs.getLong(key + "_finished", 0));
                recordRow(extra, "AI wins", prefs.getLong(key + "_wins", 0));
                recordRow(extra, "AI draws", prefs.getLong(key + "_draws", 0));
                recordRow(extra, "AI losses", prefs.getLong(key + "_losses", 0));
                space(extra, 12);
            }
            extra.addView(text("Minesweeper", 21, ArcadeStyle.FG, true));
            recordRow(extra, "Finished puzzles", prefs.getLong("mine_finished", 0));
            recordRow(extra, "Puzzles cleared", prefs.getLong("mine_wins", 0));
            for (int i = 0; i < MinesweeperGame.LEVELS.length; i++) {
                long best = prefs.getLong("mine_best_" + i, Long.MAX_VALUE);
                recordLine(extra, MinesweeperGame.LEVELS[i] + " best", best == Long.MAX_VALUE ? "—" :
                    String.format(java.util.Locale.US, "%02d:%02d", best/60000, best/1000%60), ArcadeStyle.FG);
            }
            space(extra, 20);
            extra.addView(text("Sudoku", 21, ArcadeStyle.FG, true));
            recordRow(extra, "Puzzles solved", prefs.getLong("sudoku_wins", 0));
            for (int i = 0; i < SudokuGame.LEVELS.length; i++) {
                long best = prefs.getLong("sudoku_best_" + i, Long.MAX_VALUE);
                recordLine(extra, SudokuGame.LEVELS[i] + " best (no hints)", best == Long.MAX_VALUE ? "—" :
                    String.format(java.util.Locale.US, "%02d:%02d", best/60000, best/1000%60), ArcadeStyle.FG);
            }
            space(extra, 20);
            extra.addView(text("Solitaire", 21, ArcadeStyle.FG, true));
            recordRow(extra, "Deals won", prefs.getLong("solitaire_wins", 0));
            for (int draw : new int[]{1, 3}) {
                long best = prefs.getLong("solitaire_best_" + draw, Long.MAX_VALUE);
                recordLine(extra, "Draw " + draw + " best", best == Long.MAX_VALUE ? "—" :
                    String.format(java.util.Locale.US, "%02d:%02d", best/60000, best/1000%60), ArcadeStyle.FG);
            }
            space(extra, 20);
            extra.addView(text("Tower Defense", 21, ArcadeStyle.FG, true));
            for (int i = 0; i<TowerGame.MAPS.length; i++) recordLine(extra, TowerGame.MAPS[i],
                    prefs.getInt("tower_wave_"
                +i, 0)+" / 12 waves · "+prefs.getInt("tower_best_"+i, 0)+" pts", ArcadeStyle.FG);
            recordRow(extra, "Maps cleared", Integer.bitCount(prefs.getInt("tower_clears", 0)&7));
        } else if (tab == 3) {
            renderProfile(extra);
        }
        if (DapithayaDialog.pending(activity)) {
            homeShell.post(new Runnable() {
                public void run() {
                    if (homeShell.getParent() == root && activeTab >= 0) DapithayaDialog.reveal(activity, null);
                }
            });
        }
        return true;
    }
    private View.OnClickListener settingsAction() {
        return new View.OnClickListener() {
            public void onClick(View v) {
                showSettings();
            }
        };
    }
    private ArcadeHubUi.Select gameChoice() {
        return new ArcadeHubUi.Select() {
            public void choose(int game) {
                openLobby(game);
            }
        };
    }
    private void openLobby(int game) {
        hubUi.hideKeyboard();
        switch (game) {
            case 0: puzzleLobby();
            break;
            case 1: chessLobby();
            break;
            case 2: boardLobby(false);
            break;
            case 3: boardLobby(true);
            break;
            case 4: minesLobby();
            break;
            case 5: sudokuLobby();
            break;
            case 6: solitaireLobby();
            break;
            case 7: rushLobby();
            break;
            case 8: rhythmLobby();
            break;
            case 9: towerLobby();
            break;
        }
    }
    private int savedGame() {
        // Inspect keys only; never decode/remove another game's checkpoint from Home.
        if (prefs.contains("chess_fen") && "Resume".equals(chessSaveAction())) return 1;
        for (ArcadeModes.Puzzle mode : ArcadeModes.Puzzle.values()) if ("Resume".equals(puzzleAction(mode))) return 0;
        java.util.Set<String> keys=prefs.getAll().keySet();
        for (int i=2; i<GameHistory.IDS.length; i++) {
            String prefix="session_v1_"+GameHistory.IDS[i]+"_";
            for (String key : keys) if (key.startsWith(prefix)) return i;
        }
        return -1;
    }
    private void renderHome(LinearLayout body) {
        hubUi.xp(body, profile);
        final int saved=savedGame();
        DailyClock clock=DailyClock.refresh(prefs);
        DailyChallenges daily=DailyChallenges.read(prefs.getString(DailyChallenges.KEY,null),clock.day());
        if (saved>=0) {
            hubUi.section(body, "Continue playing", "All games", new View.OnClickListener() {
                public void onClick(View v) {
                    gamesAction.run();
                }
            });
            hubUi.hero(body,saved,"Saved session · Choose a mode to resume","Resume",gameChoice());
        }
        hubUi.challenge(body, daily.objectives(), new View.OnClickListener() {
            public void onClick(View v) {
                showDaily();
            }
        });
        hubUi.section(body, "Explore games", "View all", new View.OnClickListener() {
            public void onClick(View v) {
                gamesAction.run();
            }
        });
        int limit=ArcadeCatalog.homeLimit(hubUi.widthDp());
        int[] ordered=ArcadeCatalog.filter("","All");
        java.util.ArrayList<Integer> explore=new java.util.ArrayList<Integer>();
        for(int game:ordered) if(game!=saved && explore.size()<limit) explore.add(game);
        int[] ids = new int[explore.size()];
        for (int i = 0; i<ids.length; i++)ids[i] = explore.get(i);
        hubUi.tiles(body,ids,gameChoice());
    }
    private void renderProfile(LinearLayout body) {
        hubUi.xp(body,profile);
        long sessions=ArcadeHistory.read(prefs).total(-1);
        hubUi.statPair(body,"Tracked sessions",String.valueOf(sessions),"Achievements",profile.achievements()+" / "+
            (ArcadeMilestones.LABELS.length+(DapithayaMilestone.unlocked(profile.xp)?1:0)));
        hubUi.section(body,"Progress",null,null);
        DailyClock clock=DailyClock.refresh(prefs);
        DailyChallenges daily=DailyChallenges.read(prefs.getString(DailyChallenges.KEY,null),clock.day());
        hubUi.rowCard(body, "Daily challenges", daily.objectives()+" of 3 objectives completed", "View",
                new View.OnClickListener() {
            public void onClick(View v) {
                showDaily();
            }
        });
        hubUi.rowCard(body, "Achievements", profile.achievements()+" unlocked · Browse by game", "View",
                new View.OnClickListener() {
            public void onClick(View v) {
                showAchievements();
            }
        });
        if (DapithayaMilestone.unlocked(profile.xp)) {
            hubUi.rowCard(body, "Dapithaya", "Secret achievement · Level 100", "Read", new View.OnClickListener() {
                public void onClick(View v) {
                    DapithayaDialog.replay(activity);
                }
            });
        }
        hubUi.section(body,"Preferences",null,null);
        hubUi.rowCard(body,"Settings","Appearance, audio and game options","Open",settingsAction());
        hubUi.rowCard(body, "Progress backup", "Export or restore your .rab file", "Open", new View.OnClickListener() {
            public void onClick(View v) {
                showBackup();
            }
        });
        hubUi.rowCard(body, "Open-source licenses", "Engines, graphics and audio", "View", new View.OnClickListener() {
            public void onClick(View v) {
                ArcadeLicenses.show(activity);
            }
        });
    }
    private void closeSubpage() {
        if ("Appearance".equals(subpageTitle)) {
            showSettings();
            return;
        }
        if ("Progress backup".equals(subpageTitle) && backupFromSettings) {
            backupFromSettings = false;
            showSettings();
            return;
        }
        prepareTab(activeTab);
    }
    private LinearLayout beginSubpage(String title) {
        backupFromSettings="Progress backup".equals(title)&&"Settings".equals(subpageTitle);
        subpage=true;
        subpageTitle=title;
        hubUi.subpage(title, new View.OnClickListener() {
            public void onClick(View v) {
                closeSubpage();
            }
        });
        LinearLayout body = hubUi.body;
        body.removeAllViews();
        return body;
    }
    private void showDaily() {
        LinearLayout body=beginSubpage("Daily challenges");
        addDailyChallenges(body);
    }
    private void showAchievements() {
        LinearLayout body=beginSubpage("Achievements");
        final int flags=profile.achievementFlags(),total=ArcadeMilestones.LABELS.length;
        LinearLayout summary = hubUi.card();
        summary.addView(hubUi.text("Achievement progress", 12, ArcadeStyle.MUTED, false));
        hubUi.gap(summary, 6);
        summary.addView(hubUi.text(Integer.bitCount(flags)+" / "+total+" unlocked", 25, ArcadeStyle.ACCENT, true));
        hubUi.gap(summary, 10);
        hubUi.progress(summary, Integer.bitCount(flags), total);
        hubUi.add(body, summary, 12);
        for(int g=0;g<GameHistory.NAMES.length;g++){
            int mask=ArcadeMilestones.displayGroup(g);
            final LinearLayout details = hubUi.column();
            details.setVisibility(View.GONE);
            final int earned=Integer.bitCount(mask&flags);
            hubUi.rowCard(body,GameHistory.NAMES[g],earned+" / "+Integer.bitCount(mask)+" unlocked","Browse",
                    new View.OnClickListener(){
                public void onClick(View v) {
                    details.setVisibility(details.getVisibility() == View.VISIBLE?View.GONE:View.VISIBLE);
                }
            });
            for(int j=0;j<total;j++)if((mask&(1<<j))!=0){
                boolean done=(flags&(1<<j))!=0;
                LinearLayout card = hubUi.card();
                card.addView(hubUi.text((done?"✓  ":"○  ")+ArcadeMilestones.LABELS[j], 14,
                    done?ArcadeStyle.ACCENT:ArcadeStyle.FG, true));
                hubUi.gap(card, 4);
                card.addView(hubUi.text(done?"Unlocked":"Locked", 12, ArcadeStyle.MUTED, false));
                hubUi.add(details, card, 7);
            }
            body.addView(details);
        }
    }
    private void showAppearance() {
        LinearLayout body = beginSubpage("Appearance");
        hubUi.themeStrip(body, false, new ArcadeHubUi.Select() {
            public void choose(int index) {
                ArcadeStyle.saveTheme(prefs, ArcadeTheme.values()[index]);
                SahurWallpaper.apply(root);
                ArcadeStyle.applyBars(activity);
                hubUi.refreshTheme();
                showAppearance();
            }
        });
        hubUi.themeStrip(body, true, new ArcadeHubUi.Select() {
            public void choose(int index) {
                ArcadeStyle.saveBoardTheme(prefs, index == 0 ? null : ArcadeTheme.values()[index - 1]);
                showAppearance();
            }
        });
        body.addView(hubUi.text("Chess and 2048 can also use their own styles from game settings.",
            13, ArcadeStyle.MUTED, false));
    }

    private void showSettings() {
        LinearLayout body=beginSubpage("Settings");
        hubUi.section(body,"Appearance",null,null);
        hubUi.rowCard(body, "Color theme", ArcadeStyle.theme().label + " · " + (ArcadeStyle.boardFollowsApp() ? "Boards follow app" : ArcadeStyle.boardTheme().label), "Change",
            new View.OnClickListener() {
                public void onClick(View v) {
                    showAppearance();
                }
            });
        hubUi.section(body,"Audio",null,null);
        LinearLayout audio=hubUi.card();
        Switch sound = new Switch(activity);
        sound.setText("General sound effects");
        sound.setTextColor(ArcadeStyle.FG);
        sound.setTextSize(14);
        sound.setMinHeight(dp(48));
        sound.setChecked(prefs.getBoolean("game_sounds", true));
        sound.setThumbTintList(android.content.res.ColorStateList.valueOf(ArcadeStyle.ACCENT));
        sound.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                prefs.edit().putBoolean("game_sounds", checked).apply();
            }
        });
        audio.addView(sound);
        Switch almost = new Switch(activity);
        almost.setText("Almost sound on near misses");
        almost.setTextColor(ArcadeStyle.FG);
        almost.setTextSize(14);
        almost.setMinHeight(dp(48));
        almost.setChecked(prefs.getBoolean(GamePolish.ALMOST_KEY, true));
        almost.setThumbTintList(android.content.res.ColorStateList.valueOf(ArcadeStyle.ACCENT));
        almost.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                prefs.edit().putBoolean(GamePolish.ALMOST_KEY, checked).apply();
            }
        });
        audio.addView(almost);
        hubUi.add(body, audio, 8);
        hubUi.section(body,"Games",null,null);
        final String[] themes={"Classic","Pastel","Midnight","OpenGameArt","Illustrated","Follow board theme"};
        hubUi.rowCard(body, "2048 tile theme", themes[Math.max(0, Math.min(5, prefs.getInt("puzzle_tile_theme_054",
                5)))], "Change", new View.OnClickListener() {
            public void onClick(View v) {
            ArcadeDialogs.choices(activity, "Tile theme", "Choose your preferred tiles", themes,
                    new ArcadeDialogs.Pick() {
                public void selected(int choice) {
                prefs.edit().putInt("puzzle_tile_theme_054", choice).apply();
                showSettings();
            }});
        }});
        hubUi.rowCard(body, "Game instructions", "Available in each game's own settings", "Games",
                new View.OnClickListener() {
            public void onClick(View v) {
                gamesAction.run();
            }
        });
        hubUi.section(body,"Data & about",null,null);
        hubUi.rowCard(body, "Progress backup", "Export or restore your .rab file", "Open", new View.OnClickListener() {
            public void onClick(View v) {
                showBackup();
            }
        });
        hubUi.rowCard(body, "Open-source licenses", "Engines, graphics and audio", "View", new View.OnClickListener() {
            public void onClick(View v) {
                ArcadeLicenses.show(activity);
            }
        });
        body.addView(hubUi.text(appVersionLabel(), 13, ArcadeStyle.MUTED, false));
    }

    private String appVersionLabel() {
        try {
            String version = activity.getPackageManager()
                .getPackageInfo(activity.getPackageName(), 0).versionName;
            if (version != null && !version.isEmpty()) {
                return "Renzy Arcade · v" + version;
            }
        } catch (android.content.pm.PackageManager.NameNotFoundException ignored) {
            // Keep the name readable when package metadata is unavailable.
        }
        return "Renzy Arcade";
    }
    private void showBackup() {
        LinearLayout body=beginSubpage("Progress backup");
        LinearLayout intro = hubUi.card();
        intro.addView(hubUi.text("Keep your progress safe", 17, ArcadeStyle.FG, true));
        hubUi.gap(intro, 6);
        intro.addView(hubUi.text("Back up XP, achievements, history and saved games in a local .rab file.", 13,
            ArcadeStyle.MUTED,
                false));
        hubUi.add(body, intro, 12);
        hubUi.rowCard(body, "Export progress", "Create a local .rab backup", "Export", new View.OnClickListener() {
            public void onClick(View v) {
                ProgressBackupScreen.open(activity,true);
            }
        });
        hubUi.rowCard(body, "Restore progress", "Import a valid backup", "Import", new View.OnClickListener() {
            public void onClick(View v) {
                ProgressBackupScreen.open(activity,false);
            }
        });
    }
    private void addDailyChallenges(LinearLayout body) {
        DailyClock clock = DailyClock.refresh(prefs);
        long today = clock.day();
        DailyChallenges d = DailyChallenges.read(prefs.getString(DailyChallenges.KEY, null), today);
        LinearLayout summary=hubUi.card();
        summary.addView(text("Today's objectives",13,ArcadeStyle.MUTED,false));
        space(summary,6);
        summary.addView(text(d.objectives()+" / 3 completed",24,ArcadeStyle.ACCENT,true));
        space(summary,7);
        hubUi.progress(summary,d.objectives(),3);
        space(summary,7);
        summary.addView(text("Bonus: "+DailyChallenges.BONUS+" XP for all three",13,ArcadeStyle.MUTED,false));
        hubUi.add(body,summary,12);
        if (clock.differs(System.currentTimeMillis(), java.time.ZoneId.systemDefault()))
            body.addView(text("Reset time: " + clock.zone.getId()
                    + "\nDate changes and time while the phone is off may shift the daily reset.", 13,
                        ArcadeStyle.MUTED, false));
        if (d.day > today) body.addView(text(
                "Challenge date is ahead of the offline clock.\nProgress resumes when that date is reached.", 13,
                    ArcadeStyle.MUTED,
                false));
        recordLine(body, "Finish 2 non-practice sessions", d.sessions+" / 2", d.sessions == 2 ? ArcadeStyle.ACCENT :
            ArcadeStyle.FG);
        recordLine(body, "Win or clear a game", d.wins+" / 1", d.wins == 1 ? ArcadeStyle.ACCENT : ArcadeStyle.FG);
        final int game = d.featuredGame();
        recordLine(body, "Finish a "+GameHistory.NAMES[game]+" session", d.featured+" / 1",
                d.featured == 1 ? ArcadeStyle.ACCENT : ArcadeStyle.FG);
        recordLine(body, d.complete() ? "Bonus awarded" : "Objectives completed",
                d.complete() ? "+"+DailyChallenges.BONUS+" XP" : d.objectives()+" / 3", d.complete() ?
                    ArcadeStyle.ACCENT : ArcadeStyle.FG);
        recordRow(body, "Current streak (days)", d.currentStreak(today));
        recordRow(body, "Best streak (days)", d.bestStreak);
        recordRow(body, "Completed days", d.completedDays);
        body.addView(text("No penalty for skipping a day. Existing progress is kept.", 12, ArcadeStyle.MUTED, false));
        space(body, 8);
        if (!d.complete() && d.featured == 0 && d.day == today) modeCard(body, GameHistory.NAMES[game],
                "Today's featured game", "Play", new View.OnClickListener() {
            public void onClick(View v) {
                switch(game) {
                    case 0: puzzleLobby();
                    break;
                    case 1: chessLobby();
                    break;
                    case 2: boardLobby(false);
                    break;
                    case 3: boardLobby(true);
                    break;
                    case 4: minesLobby();
                    break;
                    case 5: sudokuLobby();
                    break;
                    case 6: solitaireLobby();
                    break;
                    case 7: rushLobby();
                    break;
                    case 8: rhythmLobby();
                    break;
                    case 9: towerLobby();
                    break;
                }
            }
        });
    }
    private void addHistory(LinearLayout body) {
        final LinearLayout section = new LinearLayout(activity);
        section.setOrientation(LinearLayout.VERTICAL);
        body.addView(section);
        renderHistory(section);
    }
    private void renderHistory(final LinearLayout section) {
        section.removeAllViews();
        GameHistory h = ArcadeHistory.read(prefs);
        hubUi.statPair(section,"Tracked sessions",String.valueOf(h.total(historyFilter)),"Wins / clears",
                String.valueOf(h.count(historyFilter,GameHistory.Outcome.WIN)));
        final String[] filters = new String[GameHistory.NAMES.length+1];
        filters[0] = "All games";
        System.arraycopy(GameHistory.NAMES, 0, filters, 1, GameHistory.NAMES.length);
        modeCard(section, filters[historyFilter+1], "Filter statistics and recent history", "Change",
                new View.OnClickListener() {
            public void onClick(View v) {
                // Native list dialog scrolls when the screen is short.
                new AlertDialog.Builder(activity, ArcadeStyle.dialogTheme())
                    .setTitle("Filter games").setSingleChoiceItems(filters,
                        historyFilter+1,
                    new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int which) {
                            historyFilter = which-1;
                            historyPage = 0;
                            dialog.dismiss();
                            renderHistory(section);
                        }
                    }).setNegativeButton("Cancel", null).show();
            }
        });
        final LinearLayout stats = hubUi.column();
        stats.setVisibility(View.GONE);
        hubUi.rowCard(section, "Session breakdown", "Losses, draws, practice and other results", "View",
                new View.OnClickListener() {
            public void onClick(View v) {
                stats.setVisibility(stats.getVisibility() == View.VISIBLE?View.GONE:View.VISIBLE);
            }
        });
        recordRow(stats, "Losses / failed runs", h.count(historyFilter, GameHistory.Outcome.LOSS));
        recordRow(stats, "Draws", h.count(historyFilter, GameHistory.Outcome.DRAW));
        recordRow(stats, "Other completed runs", h.count(historyFilter, GameHistory.Outcome.COMPLETED));
        recordRow(stats, "Local decisive matches", h.count(historyFilter, GameHistory.Outcome.LOCAL));
        recordRow(stats, "Practice runs", h.count(historyFilter, GameHistory.Outcome.PRACTICE));
        section.addView(stats);
        space(section, 16);
        hubUi.section(section,"Recent sessions",null,null);
        java.util.List<GameHistory.Entry> entries = h.entries(historyFilter);
        if (entries.isEmpty()) {
            section.addView(text("No tracked results yet. Finish a game to see it here.", 14, ArcadeStyle.MUTED,
                false));
            return;
        }
        final int pageCount = (entries.size()+9)/10;
        historyPage = Math.max(0, Math.min(historyPage, pageCount-1));
        section.addView(text("Page "+(historyPage+1)+" of "+pageCount+" · Latest 200 across all games", 12,
            ArcadeStyle.MUTED,
                false));
        java.text.DateFormat dates = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,
                java.text.DateFormat.SHORT);
        for (int i = historyPage*10; i < Math.min(entries.size(), (historyPage+1)*10); i++) {
            GameHistory.Entry entry = entries.get(i);
            hubUi.history(section,entry,dates.format(new java.util.Date(entry.time)));
        }
        LinearLayout controls = row();
        TextView prev = button("Previous", new View.OnClickListener() {
            public void onClick(View v) {
                if (historyPage > 0) {
                    historyPage--;
                    renderHistory(section);
                }
            }
        });
        TextView next = button("Next", new View.OnClickListener() {
            public void onClick(View v) {
                if (historyPage+1 < pageCount) {
                    historyPage++;
                    renderHistory(section);
                }
            }
        });
        prev.setEnabled(historyPage > 0);
        prev.setAlpha(historyPage > 0 ? 1f : .4f);
        next.setEnabled(historyPage+1 < pageCount);
        next.setAlpha(historyPage+1 < pageCount ? 1f : .4f);
        weighted(controls, prev, 48);
        weighted(controls, next, 48);
        section.addView(controls);
    }
    private void recordRow(LinearLayout body, String label, long value) {
        recordLine(body, label, String.valueOf(value), ArcadeStyle.FG);
    }
    private void recordLine(LinearLayout body, String label, String value, int color) {
        View line = ArcadeLayouts.inflate(activity, "arcade_record", body);
        set(line, "record_label", label);
        TextView labelView = v(line, "record_label"), valueView = v(line, "record_value");
        valueView.setText(value.replace(" · ", "\n"));
        valueView.setTextColor(color);
        if (value.length() > 14 || value.contains(" · ") || value.contains("\n")) {
            // A long value must never consume the label's entire horizontal space.
            LinearLayout content = v(line, "record_content");
            content.setOrientation(LinearLayout.VERTICAL);
            content.setGravity(Gravity.START);
            labelView.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
            LinearLayout.LayoutParams below = new LinearLayout.LayoutParams(-1, -2);
            below.topMargin = dp(3);
            valueView.setLayoutParams(below);
            valueView.setGravity(Gravity.START);
        }
        body.addView(line);
    }
    private LinearLayout lobby(String name) {
        if (activeTab >= 0 && activeTab <= 3) lobbyOrigin = activeTab;
        board = null;
        resetRoot();
        View page = ArcadeLayouts.inflate(activity, "arcade_lobby", root);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        set(page, "lobby_title", name);
        ImageView cover = v(page, "lobby_cover");
        cover.setImageResource(ArcadeLayouts.id(activity, "drawable",
                name.equals("2048") ? "arcade_2048":name.equals("Chess")
            ? "arcade_chess":name.equals("Rhythm Rush") ? "arcade_rhythm":name.equals("Tower Defense")
            ? "arcade_tower":name.equals("Tic Tac Toe") ? "arcade_tictactoe":name.equals("Connect 4") ?
                "arcade_connect4"
                    :name.equals("Minesweeper") ? "arcade_mines":name.equals("Sudoku") ? "arcade_sudoku"
                    :name.equals("Solitaire") ? "arcade_solitaire":"arcade_rush"));
        cover.setClipToOutline(true);
        cover.setScaleType(ImageView.ScaleType.FIT_CENTER);
        cover.setAdjustViewBounds(true);
        cover.setMaxHeight(dp(220));
        cover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        final ScrollView lobbyScroll = v(page, "lobby_scroll");
        final LinearLayout lobbyBody = v(page, "lobby_body");
        lobbyScroll.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View view, int left, int top, int right, int bottom,
                    int oldLeft, int oldTop, int oldRight, int oldBottom) {
                int available = right - left - view.getPaddingLeft() - view.getPaddingRight();
                if (available <= 0) return;
                FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) lobbyBody.getLayoutParams();
                int width = Math.min(available, dp(680));
                if (params.width != width || params.gravity != Gravity.CENTER_HORIZONTAL) {
                    params.width = width;
                    params.gravity = Gravity.CENTER_HORIZONTAL;
                    lobbyBody.setLayoutParams(params);
                }
            }
        });
        cover.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
        cover.requestLayout();
        click(page, "lobby_back", new View.OnClickListener() {
            public void onClick(View view) {
                returnToLobbyOrigin();
            }
        });
        ArcadeStyle.enter(page);
        return v(page, "lobby_modes");
    }
    private void modeCard(LinearLayout content, String title, String detail, String action,
            View.OnClickListener listener) {
        View card = ArcadeLayouts.inflate(activity, "arcade_mode", content);
        set(card, "mode_title", title);
        set(card, "mode_detail", detail.length() > 40 ? detail.replace(" · ", "\n").replace(" | ", "\n") : detail);
        visible(card, "mode_detail", !detail.isEmpty());
        boolean available = listener != null;
        set(card, "mode_action", available ? action + "  ›" : action);
        View mode = v(card, "mode_root");
        mode.setMinimumHeight(dp(64));
        if (available) {
            ArcadeStyle.clickable(mode, ArcadeStyle.PANEL, ArcadeStyle.PANEL, 14);
            mode.setOnClickListener(listener);
        } else {
            mode.setEnabled(false);
            mode.setClickable(false);
            mode.setFocusable(false);
            ((TextView) v(card, "mode_action")).setTextColor(ArcadeStyle.MUTED);
        }
        content.addView(card);
    }
    private void sessionCard(LinearLayout content, String title, String detail, final String slot,
            final View.OnClickListener open) {
        modeCard(content,title,detail,prefs.contains(slot)?"Resume":"Play",new View.OnClickListener() {
            public void onClick(final View v) {
                if (!prefs.contains(slot)) {
                    open.onClick(v);
                    return;
                }
                ArcadeDialogs.choices(activity,"Saved game","Continue your saved session or start over.",
                        new String[]{"Resume saved game","Start new game"},new ArcadeDialogs.Pick() {
                    public void selected(int n) {
                        if(n==0) open.onClick(v);
                        else ArcadeDialogs.confirm(activity,"Discard saved game?",
                                "Your records and achievements will stay.","Start new",new Runnable() {
                            public void run() {
                                prefs.edit().remove(slot).apply();
                                open.onClick(v);
                            }
                        });
                    }
                });
            }
        });
    }
    private String puzzleAction(ArcadeModes.Puzzle m) {
        String s = prefs.getString(m.saveKey, null);
        if (s == null) return "Play";
        try {
            Game2048 saved = new Game2048(new Random(0));
            saved.decode(s);
            return m.finished(saved) ? "Results":"Resume";
        } catch (RuntimeException e) {
            return "Play";
        }
    }
    private String chessSaveAction() {
        try {
            ChessGame saved = new ChessGame();
            saved.load(prefs.getString("chess_fen", null));
            return ChessGame.terminal(saved.status()) ? "Results":"Resume";
        } catch (RuntimeException e) {
            return "Resume";
        }
    }
    private void puzzleLobby() {
        LinearLayout content = lobby("2048");
        for (final ArcadeModes.Puzzle m:ArcadeModes.Puzzle.values()) {
            long best = prefs.getLong(m.bestKey, 0);
            String detail =(m == ArcadeModes.Puzzle.ATTACK ? "50 moves · ":"")+"Best "+best;
            modeCard(content, m.title, detail, puzzleAction(m), new View.OnClickListener() {
                public void onClick(View v) {
                    loadPuzzle(m);
                    openGame();
                }
            });
        }
    }
    private void startChessChoice(final int choice) {
        if (prefs.contains("chess_fen")) ArcadeDialogs.confirm(activity, "Start a new match?",
                "This replaces the saved chess match, but keeps your records.",
            "Start", new Runnable() {
            public void run() {
                openChess(choice);
            }
        });
        else openChess(choice);
    }
    private void chessLobby() {
        LinearLayout content = lobby("Chess");
        int savedElo = prefs.getInt("chess_elo", 0);
        final boolean engineAvailable = StockfishEngine.available(
            new java.io.File(activity.getApplicationInfo().nativeLibraryDir, "libstockfish.so"));
        final boolean renzyAvailable = StockfishEngine.available(RenzyChessPlayer.executable(
                new java.io.File(activity.getApplicationInfo().nativeLibraryDir)));
        modeCard(content, "Renzy Chess", renzyAvailable ? "Offline C++ engine · 3 difficulty presets"
                : "Optional ARM64 engine unavailable", renzyAvailable ? "Play" : "Details",
                new View.OnClickListener() {
            public void onClick(View v) {
                if (!renzyAvailable) {
                    ArcadeDialogs.info(activity, "Renzy Chess unavailable",
                            "Install a compatible ARM64 build. Classic AI remains available.");
                    return;
                }
                ArcadeDialogs.choices(activity, "Renzy Chess", "Search presets; no calibrated Elo.",
                        RenzyChessPlayer.options(), new ArcadeDialogs.Pick() {
                    public void selected(int level) {
                        startChessChoice(RenzyChessPlayer.EASY + level);
                    }
                });
            }
        });
        ArcadeDialogs.eloPanel(activity, content, savedElo, new ArcadeDialogs.Pick() {
            public void selected(int rating) {
                startChessChoice(rating);
            }
        });
        modeCard(content, engineAvailable ? "Powered by Stockfish 17.1" : "Optional Stockfish 17.1",
            "GPLv3 or later · Source and license", "View",
            new View.OnClickListener() {
            public void onClick(View v) {
                ArcadeLicenses.showStockfish(activity);
            }
        });
        final boolean needsEngine = prefs.getBoolean("chess_ai", true) && StockfishEngine.valid(savedElo);
        final boolean needsRenzy = prefs.getBoolean("chess_ai", true) && RenzyChessPlayer.valid(savedElo);
        if (prefs.contains("chess_fen")) modeCard(content, "Saved match", needsRenzy && !renzyAvailable
            ? "Renzy Chess required · Saved match kept" : needsEngine && !engineAvailable
            ? "Stockfish required · Saved match kept"
            : prefs.getBoolean("chess_ai", true) ? (needsEngine || needsRenzy ? RenzyChessPlayer.label(savedElo) : "Classic AI - "
            + new String[]{"Easy", "Normal", "Hard"}[Math.max(1, Math.min(3, prefs.getInt("chess_depth", 2)))-1])
            : "Local multiplayer", (needsEngine && !engineAvailable || needsRenzy && !renzyAvailable) ? "Details" : chessSaveAction(),
            new View.OnClickListener() {
            public void onClick(View v) {
                if (needsEngine && !engineAvailable) {
                    ArcadeDialogs.info(activity, "Stockfish required",
                        "This saved match needs Stockfish. It will remain saved until you install "
                            + "a compatible engine build or explicitly start a different match.");
                    return;
                }
                if (needsRenzy && !renzyAvailable) {
                    ArcadeDialogs.info(activity, "Renzy Chess required",
                            "This saved match needs Renzy Chess. It will remain saved until you install the engine or start a different match.");
                    return;
                }
                openChess(-1);
            }
        });
        String[] names = {
            "Local multiplayer", "Classic AI - Easy", "Classic AI - Normal", "Classic AI - Hard"
        };
        for (int i = 0; i<4; i++) {
            final int choice = i;
            modeCard(content, names[i], "", "Play", new View.OnClickListener() {
                public void onClick(View v) {
                    startChessChoice(choice);
                }
            });
        }
    }
    private void rushLobby() {
        LinearLayout content = lobby("Geometry Rush");
        for (int i = 0; i<GeometryGame.LEVELS.length; i++) {
            final int level = i;
            String style = i == 0 ? "EASY / CUBE":i == 1 ? "NORMAL / SHIP":"HARD / WAVE";
            sessionCard(content, GeometryGame.LEVELS[i],
                    style+" · "+GeometryGame.BPM[i]+" BPM · Best "+prefs.getInt("rush_best_"
                +i, 0)+"%", ArcadeSessions.key("rush",ArcadeSessions.runMode(level,false)), new View.OnClickListener() {
                public void onClick(View v) {
                    openRush(level, false);
                }
            });
            sessionCard(content, "Practice · "+GeometryGame.LEVELS[i], "Checkpoints · No XP",
                    ArcadeSessions.key("rush",
                    ArcadeSessions.runMode(level,true)),
                new View.OnClickListener() {
                public void onClick(View v) {
                    openRush(level, true);
                }
            });
        }
    }
    private void rhythmLobby() {
        LinearLayout content = lobby("Rhythm Rush");
        for (int i = 0; i<RhythmGame.LEVELS.length; i++) {
            final int level = i;
            sessionCard(content, RhythmGame.LEVELS[i], RhythmGame.BPM[i]+" BPM · Best "+prefs.getInt("rhythm_best_"
                +i, 0), ArcadeSessions.key("rhythm",ArcadeSessions.runMode(level,false)), new View.OnClickListener() {
                public void onClick(View v) {
                    openRhythm(level, false);
                }
            });
            sessionCard(content, "Practice · "+RhythmGame.LEVELS[i], "No records or XP", ArcadeSessions.key("rhythm",
                    ArcadeSessions.runMode(level,true)), new View.OnClickListener() {
                public void onClick(View v) {
                    openRhythm(level, true);
                }
            });
        }
    }
    private void towerLobby() {
        LinearLayout content = lobby("Tower Defense");
        for (int i = 0; i<TowerGame.MAPS.length; i++) {
            final int map = i;
            sessionCard(content, TowerGame.MAPS[i], new String[] {
                "EASY", "NORMAL", "HARD"
            }
            [i]+" · 12 waves · Best "+prefs.getInt("tower_wave_"+i, 0)+"/12", ArcadeSessions.key("tower",map),
                    new View.OnClickListener() {
                public void onClick(View v) {
                    openTower(map);
                }
            });
        }
    }
    private void solitaireLobby() {
        LinearLayout content = lobby("Solitaire");
        for (final int draw : new int[]{1, 3}) {
            sessionCard(content, "Draw " + draw, "Klondike · 52 cards · " + (draw == 1 ? "Classic" : "Challenge"),
                    ArcadeSessions.key("solitaire",draw), new View.OnClickListener() {
                public void onClick(View v) {
                    resetRoot();
                    new SolitaireScreen(activity, root, prefs, profile, draw,
                        new Runnable() {
                            public void run() {
                                solitaireLobby();
                            }
                        },
                        new Runnable() {
                            public void run() {
                                hub();
                            }
                        });
                }
            });
        }
    }
    private void sudokuLobby() {
        LinearLayout content = lobby("Sudoku");
        for (int i = 0; i < SudokuGame.LEVELS.length; i++) {
            final int level = i;
            sessionCard(content, SudokuGame.LEVELS[i], "9 × 9 · " + SudokuGame.CLUES[i] + " target clues",
                    ArcadeSessions.key("sudoku",level), new View.OnClickListener() {
                public void onClick(View v) {
                    resetRoot();
                    new SudokuScreen(activity, root, prefs, profile, level,
                        new Runnable() {
                            public void run() {
                                sudokuLobby();
                            }
                        },
                        new Runnable() {
                            public void run() {
                                hub();
                            }
                        });
                }
            });
        }
    }
    private void minesLobby() {
        LinearLayout content = lobby("Minesweeper");
        for (int i = 0; i < MinesweeperGame.LEVELS.length; i++) {
            final int level = i;
            sessionCard(content, MinesweeperGame.LEVELS[i], MinesweeperGame.SIZES[i] + " × " +
                MinesweeperGame.SIZES[i] + " · " + MinesweeperGame.COUNTS[i] + " hidden cells",
                        ArcadeSessions.key("mine",level), new View.OnClickListener() {
                public void onClick(View v) {
                    resetRoot();
                    new MinesweeperScreen(activity, root, prefs, profile, level,
                        new Runnable() {
                            public void run() {
                                minesLobby();
                            }
                        },
                        new Runnable() {
                            public void run() {
                                hub();
                            }
                        });
                }
            });
        }
    }
    private void boardLobby(final boolean connect) {
        LinearLayout content = lobby(connect ? "Connect 4" : "Tic Tac Toe");
        final boolean rustAvailable = !connect || NativeConnectPlayer.available();
        String[] labels = connect
                ? new String[]{"Local multiplayer", "Easy AI", "Normal AI", "Hard AI", "Expert AI", "Impossible AI"}
                : new String[]{"Local multiplayer", "Easy AI", "Normal AI", "Hard AI"};
        String[] descriptions = connect
                ? new String[]{"Two players on this device", "Renzy Rust - short search",
                    "Renzy Rust - limited tactical search", "Renzy Rust - deep search",
                    "Renzy Rust - extended search", "Renzy Rust - maximum budget and exact proof attempt"}
                : new String[]{"Two players on this device", "Casual opponent",
                    "Tactical opponent", "Full game-tree minimax"};
        for (int i = 0; i < labels.length; i++) {
            final int difficulty = i;
            if (difficulty > 0 && !rustAvailable) {
                modeCard(content, labels[i], "Requires the ARM64 Rust engine", "Unavailable", null);
                continue; // Do not offer Resume or Start new for saved AI sessions.
            }
            sessionCard(content, labels[i], descriptions[i],
                    ArcadeSessions.key(connect?"connect4":"tictactoe", difficulty), new View.OnClickListener() {
                public void onClick(View v) {
                    resetRoot();
                    new BoardGameScreen(activity, root, prefs, profile, connect, difficulty,
                        new Runnable() {
                            public void run() {
                                boardLobby(connect);
                            }
                        },
                        new Runnable() {
                            public void run() {
                                hub();
                            }
                        });
                }
            });
        }
    }
    private void openTower(int map) {
        board = null;
        resetRoot();
        new TowerScreen(activity, root, prefs, profile, map, new Runnable() {
            public void run() {
                towerLobby();
            }
        }, new Runnable() {
            public void run() {
                hub();
            }
        });
    }
    private void openRhythm(int level, boolean practice) {
        board = null;
        resetRoot();
        new RhythmScreen(activity, root, prefs, profile, level, practice, new Runnable() {
            public void run() {
                rhythmLobby();
            }
        }, new Runnable() {
            public void run() {
                hub();
            }
        });
    }
    private void openRush(int level, boolean practice) {
        board = null;
        resetRoot();
        new GeometryScreen(activity, root, prefs, profile, level, practice, new Runnable() {
            public void run() {
                rushLobby();
            }
        }, new Runnable() {
            public void run() {
                hub();
            }
        });
    }
    private void openChess(int choice) {
        board = null;
        new ChessScreen(activity, root, prefs, profile, new Runnable() {
            public void run() {
                chessLobby();
            }
        }, new Runnable() {
            public void run() {
                hub();
            }
        }, choice);
    }
    private void start() {
        runRecords = runFlags = 0;
        puzzleCounted = false;
        game.newGame();
        hasSave = true;
        profile.started(game);
        save();
    }
    private int puzzleTheme;
    private void openGame() {
        if (!hasSave) start();
        resetRoot();
        SahurWallpaper.apply(root);
        puzzleTheme = Math.max(0, Math.min(5, prefs.getInt("puzzle_tile_theme_054", 5)));
        final View page = ArcadeLayouts.inflate(activity, "arcade_puzzle", root);
        ArcadeStyle.puzzleChrome(page);
        root.addView(page, new LinearLayout.LayoutParams(-1, -1));
        ArcadeStyle.screenPadding(root);
        click(page, "puzzle_back", new View.OnClickListener() {
            public void onClick(View view) {
                pausePuzzle();
            }
        });
        click(page, "puzzle_new", new View.OnClickListener() {
            public void onClick(View view) {
                if (board == null || board.milestonePending || board.busy()) return;
                ArcadeDialogs.choices(activity, "Settings", puzzleMode.title, new String[]{"Tile theme", "How to play",
                        "New game"}, new ArcadeDialogs.Pick() {
                    public void selected(int n) {
                        if (board == null || board.milestonePending || board.busy()) return;
                        if (n == 0) {
                            ArcadeDialogs.choices(activity, "Tile theme", "Choose your preferred tiles",
                                    new String[]{"Classic", "Pastel", "Midnight", "OpenGameArt", "Illustrated", "Follow board theme"},
                                    new ArcadeDialogs.Pick() {
                                public void selected(int theme) {
                                    puzzleTheme = theme;
                                    prefs.edit().putInt("puzzle_tile_theme_054", puzzleTheme).apply();
                                    if (board != null) board.invalidate();
                                }
                            });
                        } else if (n == 1) v(page, "puzzle_rules").performClick();
                        else confirmNew();
                    }
                });
            }
        });
        scoreText = v(page, "puzzle_score_value");
        bestText = v(page, "puzzle_best_value");
        gainText = v(page, "puzzle_gain");
        statusText = v(page, "puzzle_status");
        goalText = v(page, "puzzle_goal");
        scoreText.setAutoSizeTextTypeUniformWithConfiguration(12, 30, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        bestText.setAutoSizeTextTypeUniformWithConfiguration(12, 30, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        set(page, "puzzle_mode", puzzleMode.title.toUpperCase(java.util.Locale.ROOT));
        LinearLayout host = v(page, "puzzle_board");
        board = new BoardView(activity);
        host.addView(board, new LinearLayout.LayoutParams(-1, -2));
        String[] ids = {
            "puzzle_left", "puzzle_up", "puzzle_down", "puzzle_right"
        };
        Game2048.Direction[] dirs = {
            Game2048.Direction.LEFT, Game2048.Direction.UP, Game2048.Direction.DOWN, Game2048.Direction.RIGHT
        };
        for (int i = 0; i<4; i++) {
            final Game2048.Direction d = dirs[i];
            click(page, ids[i], new View.OnClickListener() {
                public void onClick(View view) {
                    move(d);
                }
            });
            v(page, ids[i]).setContentDescription("Move "+d.name().toLowerCase(java.util.Locale.ROOT));
        }
        v(page, "puzzle_controls").setVisibility(View.GONE);
        final TextView theme = v(page, "puzzle_theme");
        theme.setText("Tile theme  •  "+new String[] {
            "Classic", "Pastel", "Midnight", "OpenGameArt", "Illustrated", "Follow board theme"
        }
        [puzzleTheme]);
        GamePolish.badge((TextView) v(page, "puzzle_best_label"), "pu53_badge");
        theme.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                puzzleTheme =(puzzleTheme+1)%6;
                prefs.edit().putInt("puzzle_tile_theme_054", puzzleTheme).apply();
                theme.setText("Tile theme  •  "+new String[] {
                    "Classic", "Pastel", "Midnight", "OpenGameArt", "Illustrated", "Follow board theme"
                }
                [puzzleTheme]);
                if (board != null) board.invalidate();
            }
        });
        click(page, "puzzle_rules", new View.OnClickListener() {
            public void onClick(View view) {
                if (board == null || board.milestonePending || board.busy()) return;
                ArcadeDialogs.info(activity, "2048",
                        "Swipe the board in any direction to merge equal tiles. Classic has unlimited "
                    + "moves; Score Attack ends after 50 valid moves. Reach 2048 and keep playing.");
            }
        });
        v(page, "puzzle_theme").setVisibility(View.GONE);
        v(page, "puzzle_rules").setVisibility(View.GONE);
        ((ScrollView) v(page, "puzzle_scroll")).setFillViewport(true);
        update();
        ArcadeStyle.enter(page);
        if (puzzleMode.finished(game)) {
            board.milestonePending = true;
            final BoardView current = board;
            current.post(new Runnable() {
                public void run() {
                    showPuzzleResult(current);
                }
            });
        }
    }
    private void pausePuzzle() {
        if (board == null || board.milestonePending || board.paused) return;
        final BoardView current = board;
        current.paused = true;
        current.queued = null;
        current.animation = null;
        current.begin = -1;
        current.invalidate();
        save();
        statusText.setText("Paused");
        ArcadeDialogs.pauseGame(activity, "Your board and score are saved.", new Runnable() {
            public void run() {
                if (board != current || !current.isAttachedToWindow()) return;
                current.paused = false;
                update();
                current.invalidate();
            }
        }, new Runnable() {
            public void run() {
                save();
                puzzleLobby();
            }
        });
    }
    private void confirmNew() {
        ArcadeDialogs.confirm(activity, "Start a new game?",
                "The current board will be replaced. Your records and XP stay.",
            "New game", new Runnable() {
            public void run() {
                start();
                if (board != null) {
                    board.animation = null;
                    board.queued = null;
                    board.begin = -1;
                    board.invalidate();
                    gainText.animate().cancel();
                    gainText.setText("");
                    update();
                }
            }
        });
    }
    private void update() {
        if (board == null) return;
        scoreText.setText(String.valueOf(game.score()));
        bestText.setText(String.valueOf(prefs.getLong(puzzleMode.bestKey, 0)));
        statusText.setText(puzzleMode.finished(game) ? "Game over":puzzleMode == ArcadeModes.Puzzle.ATTACK
            ? puzzleMode.remaining(game)+" moves left":game.won() ? "2048 reached!":game.moves()+" moves");
        goalText.setText("Tile "+game.highest()+(game.highest()<2048 ? " / 2048":" · Goal reached"));
        board.setContentDescription("2048 board, score "+game.score()+", highest tile "+game.highest()
            +", swipe to move");
    }
    private void move(Game2048.Direction d) {
        if (board == null || board.paused || board.milestonePending || puzzleMode.finished(game)) return;
        if (board.busy()) {
            board.queued = d;
            return;
        }
        board.queued = null;
        int oldTile = game.highest(), oldFlags = profile.achievementFlags(), oldBest = profile.bestTile;
        long previousScore = prefs.getLong(puzzleMode.bestKey, 0);
        Game2048.Move m = game.move(d);
        if (!m.changed) {
            board.rejectMove();
            return;
        }
        GamePolish.sound(activity, prefs, m.points>0 ? "pu53_merge":"pu53_slide");
        long classicBest = profile.best2048;
        profile.record(game, m);
        if (puzzleMode == ArcadeModes.Puzzle.ATTACK) {
            profile.best2048 = classicBest;
        }
        runRecords = ArcadeResults.records(runRecords, game.score(), previousScore, game.highest(),
            oldBest);
        runFlags|=ArcadeMilestones.newFlags(oldFlags, profile.achievementFlags());
        save();
        board.animateMove(m);
        update();
        if (m.points>0) {
            ArcadeStyle.pulse(scoreText);
            gainText.animate().cancel();
            gainText.setText("+"+m.points);
            gainText.setAlpha(1);
            gainText.setTranslationY(dp(4));
            gainText.animate().translationY(0).alpha(0).setStartDelay(240).setDuration(550).start();
        }
        final int tile = ArcadeMilestones.newTile(oldTile, game.highest(), m.changed),
                flags = ArcadeMilestones.newFlags(oldFlags,
            profile.achievementFlags());
        if (tile>0 || flags != 0 || puzzleMode.finished(game) || DapithayaDialog.pending(activity)) {
            if (tile>0) GamePolish.sound(activity, prefs, "pu53_record");
            final BoardView current = board;
            final boolean best = tile>oldBest;
            current.milestonePending = true;
            current.queued = null;
            current.postDelayed(new Runnable() {
                public void run() {
                    if (board != current || !current.isAttachedToWindow() || activity.isFinishing()
                            || activity.isDestroyed()) {
                        current.milestonePending = false;
                        return;
                    }
                    if (puzzleMode.finished(game)) {
                        showPuzzleResult(current);
                        return;
                    }
                    if (tile == 0 && flags == 0) {
                        if (!DapithayaDialog.reveal(activity, new Runnable() {
                            public void run() {
                                current.milestonePending = false;
                            }
                        })) current.milestonePending = false;
                        return;
                    }
                    ArcadeDialogs.puzzleMilestone(activity, tile, flags, best, puzzleTheme, new Runnable() {
                        public void run() {
                            current.milestonePending = false;
                        }
                    });
                }
            }, BoardView.DURATION+20);
        }
    }
    private void showPuzzleResult(final BoardView current) {
        if (board != current || !current.isAttachedToWindow() || activity.isFinishing()
                || activity.isDestroyed()) return;
        current.milestonePending = true;
        current.queued = null;
        long best = prefs.getLong(puzzleMode.bestKey, 0);
        boolean near = AlmostPolicy.puzzle(game.score(), best, game.moves(), profile.achievementFlags(),
            (runRecords & ArcadeResults.SCORE_RECORD) != 0);
        ArcadeResults result = ArcadeResults.puzzle(game, puzzleMode, best, runRecords, runFlags)
            .withAlmost(near);
        ArcadeDialogs.result(activity, result, new Runnable() {
            public void run() {
                start();
                openGame();
            }
        }, new Runnable() {
            public void run() {
                hub();
            }
        }, new Runnable() {
            public void run() {
                puzzleLobby();
            }
        });
    }
    private final class BoardView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint tilePaint = new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final Bitmap[][] tileArt = new Bitmap[2][14];
        private final RectF rect = new RectF();
        private float x0, y0;
        private long begin;
        private Game2048.Move animation;
        private Game2048.Direction queued;
        private boolean milestonePending, paused;
        private long rejectedAt;
        private static final int DURATION = 165;
        void rejectMove() {
            rejectedAt = SystemClock.uptimeMillis();
            invalidate();
        }
        BoardView(Context c) {
            super(c);
            for (int set = 0; set<2; set++) for (int i = 1; i <= 13; i++) {
                int id = c.getResources().getIdentifier((set == 0 ? "pu54_flat_":"pu54_art_")+(1<<i),
                    "drawable", c.getPackageName());
                if (id != 0) tileArt[set][i] = ArcadeBitmapCache.get(c.getResources(), id, false);
            }
            setFocusable(true);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        }
        @Override protected void onMeasure(int ws, int hs) {
            int w = MeasureSpec.getSize(ws);
            int size = w;
            if (MeasureSpec.getMode(hs) == MeasureSpec.AT_MOST) size = Math.min(size, MeasureSpec.getSize(hs));
            else if (MeasureSpec.getMode(hs) == MeasureSpec.EXACTLY) size = MeasureSpec.getSize(hs);
            setMeasuredDimension(w, Math.max(0, size));
        }
        boolean busy() {
            return animation != null && SystemClock.uptimeMillis()-begin<DURATION;
        }
        void animateMove(Game2048.Move m) {
            animation = m;
            begin = SystemClock.uptimeMillis();
            invalidate();
            final long stamp = begin;
            postDelayed(new Runnable() {
                public void run() {
                    if (board != BoardView.this || stamp != begin || !isAttachedToWindow()) return;
                    Game2048.Direction next = queued;
                    queued = null;
                    if (next != null && !milestonePending) move(next);
                }
            }, DURATION+16);
        }
        private void rect(Canvas c, float l, float t, float r, float b, float radius, int color) {
            p.setColor(color);
            rect.set(l, t, r, b);
            c.drawRoundRect(rect, radius, radius, p);
        }
        private final int[][] palettes = {
                {
                    0xfff5e4cd, 0xffefd6af, 0xfff4c081, 0xffefa45e, 0xffe78045, 0xffd85d35, 0xffecc36b,
                        0xffe6ab45, 0xffd69b34, 0xffbf822d, 0xffb74b27, 0xff805243
                }, {
                    0xffe6e0ff, 0xffcde3f7, 0xffb7e6d0, 0xfffae3ab, 0xfff6c3b7, 0xffeb9ebc, 0xffc6b0ef,
                        0xff97c9e0, 0xff85c6a9, 0xffddab6c, 0xffc76a92, 0xff836ba3
                }, {
                    0xff303d54, 0xff405373, 0xff496b8b, 0xff437c96, 0xff477e77, 0xff645b9c, 0xff8568a5,
                        0xff9964a1, 0xffb56986, 0xffbb7655, 0xffbc9346, 0xffaa677b
                }
            };
        private final GamePalette boardPalette = new GamePalette(ArcadeStyle.boardTheme());
        private int tileColor(int v) {
            if (puzzleTheme == 5) return boardPalette.tileColor(v);
            int n = Math.min(11, Math.max(0, Integer.numberOfTrailingZeros(v)-1));
            return palettes[puzzleTheme >= 3 ? 0:puzzleTheme][n];
        }
        private void tile(Canvas c, float col, float row, int value, float left, float top, float gap,
            float cell, float scale) {
            float x = left+gap+col*(cell+gap), y = top+gap+row*(cell+gap);
            float pad = cell*(1-scale)/2;
            if (puzzleTheme >= 3 && puzzleTheme < 5 && value>0) {
                int i = Integer.numberOfTrailingZeros(value);
                if (i >= 1 && i <= 13) {
                    Bitmap art = tileArt[puzzleTheme-3][i];
                    if (art == null) art = tileArt[0][i];
                    if (art != null) {
                        rect.set(x+pad, y+pad, x+cell-pad, y+cell-pad);
                        c.drawBitmap(art, null, rect, tilePaint);
                        return;
                    }
                }
            }
            rect(c, x+pad, y+pad, x+cell-pad, y+cell-pad, dp(12), tileColor(value));
            String s = String.valueOf(value);
            p.setColor(puzzleTheme == 5 ? GamePalette.inkFor(tileColor(value)) : puzzleTheme == 2 ||(puzzleTheme == 0 || puzzleTheme >= 3) && value >= 32 || puzzleTheme == 1
                && value >= 1024 ? 0xffffffff:0xff503c2e);
            p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(cell*(s.length()>6 ?.17f:s.length()>4 ?.25f:s.length()>3 ?.33f:.44f)*scale);
            float base = y+cell/2-(p.ascent()+p.descent())/2;
            c.drawText(s, x+cell/2, base, p);
        }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float side = Math.min(getWidth(), getHeight()), left =(getWidth()-side)/2f, top = (getHeight()-side)/2f,
                gap = side*.025f, cell =(side-5*gap)/4;
            if (cell <= 0) return;
            rect(c, left, top, left+side, top+side, dp(18), puzzleTheme == 5 ? boardPalette.frame : puzzleTheme == 2 ? 0xff1a2334:puzzleTheme == 3
                ? 0xffbbada0:0xffd5bfa2);
            for (int i = 0; i<16; i++) {
                float x = left+gap+(i%4)*(cell+gap), y = top+gap+(i/4)*(cell+gap);
                rect(c, x, y, x+cell, y+cell, dp(12),
                        puzzleTheme == 5 ? boardPalette.cell : puzzleTheme == 2 ? 0xff28354b:puzzleTheme == 3 ? 0xffcdc1b4:0xffe8d9c2);
            }
            float t = animation == null ? 1:Math.min(1, (SystemClock.uptimeMillis()-begin)/(float) DURATION);
            if (animation != null && t<.56f) {
                float u = ArcadeModes.ease(t/.56f);
                for (Game2048.Slide s:animation.slides) {
                    float x = s.from%4+(s.to%4-s.from%4)*u, y = s.from/4+(s.to/4-s.from/4)*u;
                    tile(c, x, y, s.value, left, top, gap, cell, 1);
                }
            } else {
                int[] a = game.board();
                for (int i = 0; i<16; i++) if (a[i] != 0) {
                    float scale = 1;
                    if (animation != null && t<1) {
                        float q =(t-.56f)/.44f;
                        if (i == animation.spawned) scale =.35f+.65f*ArcadeModes.ease(q);
                        else {
                            int count = 0;
                            for (Game2048.Slide sl:animation.slides) if (sl.to == i) count++;
                            if (count == 2) scale = ArcadeModes.pop(q);
                        }
                    }
                    tile(c, i%4, i/4, a[i], left, top, gap, cell, Math.max(.35f, scale));
                }
            }
            if (t<1) postInvalidateOnAnimation();
            else animation = null;
            long elapsed = SystemClock.uptimeMillis()-rejectedAt;
            if (rejectedAt>0 && elapsed<180) {
                p.setColor(((int)(100*(1-elapsed/180f))<<24)|0x00b74b27);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(2));
                rect.set(left+dp(1), top+dp(1), left+side-dp(1), top+side-dp(1));
                c.drawRoundRect(rect, dp(18), dp(18), p);
                p.setStyle(Paint.Style.FILL);
                postInvalidateOnAnimation();
            }
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:x0 = e.getX();
                y0 = e.getY();
                getParent().requestDisallowInterceptTouchEvent(true);
                return true;
                case MotionEvent.ACTION_UP:float dx = e.getX()-x0, dy = e.getY()-y0;
                getParent().requestDisallowInterceptTouchEvent(false);
                if (Math.max(Math.abs(dx), Math.abs(dy)) >= dp(22)) move(Math.abs(dx)>Math.abs(dy) ?(dx>0
                    ? Game2048.Direction.RIGHT:Game2048.Direction.LEFT):(dy>0 ? Game2048.Direction.DOWN
                            :Game2048.Direction.UP));
                else performClick();
                return true;
                case MotionEvent.ACTION_CANCEL:getParent().requestDisallowInterceptTouchEvent(false);
                return true;
                default:return true;
            }
        }
        @Override public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}
