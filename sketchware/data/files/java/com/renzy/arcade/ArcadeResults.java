package com.renzy.arcade;

/** Pure result presentation and record tracking, independent of Android. */
public final class ArcadeResults {
    public static final int SCORE_RECORD = 1, TILE_RECORD = 2;
    public final boolean chess, almost;
    public final String title, detail, label1, value1, label2, value2, label3, value3, banner;
    private ArcadeResults(boolean c, String t, String d, String l1, String v1, String l2, String v2,
        String l3, String v3, String b) {
        this(c, t, d, l1, v1, l2, v2, l3, v3, b, false);
    }
    private ArcadeResults(boolean c, String t, String d, String l1, String v1, String l2, String v2,
        String l3, String v3, String b, boolean near) {
        chess = c;
        almost = near;
        title = t;
        detail = d;
        label1 = l1;
        value1 = v1;
        label2 = l2;
        value2 = v2;
        label3 = l3;
        value3 = v3;
        banner = b;
    }
    ArcadeResults withAlmost(boolean near) {
        if (!near || ResultTone.of(title) != ResultTone.Tone.LOSS) return this;
        return new ArcadeResults(chess, title, detail, label1, value1, label2, value2, label3, value3,
            banner, true);
    }
    public static int records(int flags, long score, long previousScore, int tile, int previousTile) {
        return flags|(score>previousScore ? SCORE_RECORD:0)|(tile>previousTile ? TILE_RECORD:0);
    }
    public static long nextStreak(long current, ChessGame.Status s, boolean ai) {
        if (!ai || !ChessGame.terminal(s)) return current;
        return s == ChessGame.Status.WHITE_WINS ?(current == Long.MAX_VALUE ? current:current+1):0;
    }
    private static String join(String a, String b) {
        return a.isEmpty() ? b:b.isEmpty() ? a:a+"\n"+b;
    }
    public static ArcadeResults puzzle(Game2048 g, ArcadeModes.Puzzle mode, long best, int records,
        int flags) {
        if (!mode.finished(g)) throw new IllegalArgumentException("Game still active");
        boolean limit = mode == ArcadeModes.Puzzle.ATTACK && g.moves() >= mode.limit;
        String banner = "";
        if ((records&SCORE_RECORD) != 0) banner = "New best score!";
        if ((records&TILE_RECORD) != 0) banner = join(banner, "New best tile: "+g.highest());
        banner = join(banner, ArcadeMilestones.message(flags));
        return new ArcadeResults(false, limit ? "Run complete":"Game Over",
                limit ? "50 moves completed":"No more moves",
            "Final score", ""+g.score(), "Best score", ""+best, "Highest tile", ""+g.highest(), banner);
    }
    public static ArcadeResults rush(GeometryGame g, int best, int flags, boolean record) {
        if (g.state() != GeometryGame.State.CRASHED
                && g.state() != GeometryGame.State.CLEARED) throw new IllegalArgumentException("Run still active");
        boolean clear = g.state() == GeometryGame.State.CLEARED;
        String banner = join(record ? "New best progress!":"", ArcadeMilestones.message(flags));
        return new ArcadeResults(false, clear ? "Level complete":"Game Over", GeometryGame.LEVELS[g.level]
            +(g.practice ? " · Practice":" · Normal"), "Progress", g.percent()+"%", g.practice ? "Checkpoint":"Best",
            g.practice ?(int)(100*g.checkpoint()/g.length())+"%":best+"%", "Attempts", ""+g.attempts(),
            banner);
    }
    public static ArcadeResults rhythm(RhythmGame g, int best, int flags, boolean record, int xp) {
        if (!g.finished) throw new IllegalArgumentException("Run still active");
        String banner = join(record ? "New best score!":"", ArcadeMilestones.message(flags));
        banner = join(banner, (g.practice ? "Practice · No XP":"Best "+best+(xp>0 ? " · +"+xp+" XP":""))
            +"  /  "+g.perfect+" perfect · "+g.good+" good · "+g.misses+" miss");
        return new ArcadeResults(false, g.cleared() ? "Chart cleared":"Game Over", RhythmGame.LEVELS[g.level]
            +" · Grade "+g.grade(), "Score", ""+g.score, "Accuracy", g.accuracy()+"%", "Best combo",
            ""+g.bestCombo, banner);
    }
    public static ArcadeResults tower(TowerGame g, int best) {
        return new ArcadeResults(false, g.won ? "Relay secured":"Core depleted", TowerGame.MAPS[g.map],
            "Waves", g.cleared+" / "+TowerGame.WAVES, "Score", ""+g.score, "Core", g.integrity+" / 20",
            "Best score: "+best+" · "+g.converted+" orbs converted"+(g.won ? " · Map cleared!":""));
    }
    public static ArcadeResults mines(boolean win, String mode, String time, int moves, int xp, int flags) {
        return new ArcadeResults(false, win ? "Board cleared" : "Game Over", "Minesweeper · " + mode,
            "Time", time, "Moves", String.valueOf(moves), "XP", String.valueOf(xp), ArcadeMilestones.message(flags));
    }
    public static ArcadeResults solitaire(int draw, String time, int moves, int xp, int flags) {
        return new ArcadeResults(false, "Deal complete", "Solitaire · Draw " + draw,
            "Time", time, "Moves", String.valueOf(moves), "XP", String.valueOf(xp), ArcadeMilestones.message(flags));
    }
    public static ArcadeResults sudoku(String mode, String time, int hints, int xp, int flags) {
        return new ArcadeResults(false, "Puzzle solved", "Sudoku · " + mode,
            "Time", time, "Hints used", String.valueOf(hints), "XP", String.valueOf(xp),
                    ArcadeMilestones.message(flags));
    }
    public static ArcadeResults board(String result, String title, int moves, String mode, int xp, int flags) {
        return new ArcadeResults(false, result, title, "Moves", String.valueOf(moves), "Mode", mode,
            "XP", String.valueOf(xp), ArcadeMilestones.message(flags));
    }
    public static ArcadeResults chess(ChessGame g, boolean ai, long bestStreak, int flags) {
        ChessGame.Status s = g.status();
        if (!ChessGame.terminal(s)) throw new IllegalArgumentException("Match still active");
        boolean white = s == ChessGame.Status.WHITE_WINS, black = s == ChessGame.Status.BLACK_WINS;
        String title = white ?(ai ? "Victory":"White wins"):black ?(ai ? "Defeat":"Black wins"):"Draw";
        String detail = white || black ? "Checkmate":s == ChessGame.Status.STALEMATE ? "Stalemate"
                :s == ChessGame.Status.DRAW_FIFTY
            ? "50-move rule":"Insufficient material";
        String outcome = white ?(ai ? "Win":"White"):black ?(ai ? "Loss":"Black"):"Draw";
        return new ArcadeResults(true, title, detail, "Result", outcome, "Moves", ""+g.pliesPlayed(),
            ai ? "Best streak":"Mode", ai ? ""+bestStreak:"Local", ArcadeMilestones.message(flags));
    }
}
