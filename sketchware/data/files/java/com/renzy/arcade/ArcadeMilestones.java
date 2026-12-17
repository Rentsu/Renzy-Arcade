package com.renzy.arcade;
import java.util.ArrayList;
import java.util.List;

/** Pure milestone rules. Tile records are per run; achievements are lifetime. */
public final class ArcadeMilestones {
    public static final int TILE128 = 1, TILE512 = 2, TILE2048 = 4, MOVES100 = 8, CHECK = 16, CASTLE = 32,
        PROMOTION = 64, AI_WIN = 128, CHESS_MASK = 240, RUSH_HALF = 256, RUSH_CLEAR = 512, RUSH_ALL = 1024,
        RUSH_MASK = 1792, RHYTHM_COMBO = 2048, RHYTHM_CLEAR = 4096, RHYTHM_PERFECT = 8192, RHYTHM_MASK = 14336,
        TOWER_FIRST = 16384, TOWER_HALF = 32768, TOWER_CLEAR = 65536, TOWER_MASK = 114688, TIC_WIN = 131072,
                CONNECT_WIN = 262144, MINE_WIN = 524288, SUDOKU_WIN = 1048576, SOLITAIRE_WIN = 2097152, ALL = 4194303;
    public static final String[] LABELS = {
        "Reach 128", "Reach 512", "Reach 2048", "Make 100 valid moves", "Give check", "Castle in chess",
            "Promote a pawn", "Win against chess AI", "Reach 50% in Geometry Rush", "Clear a Geometry Rush level",
            "Clear all Geometry Rush levels", "Reach a 20-note rhythm combo", "Clear a Rhythm Rush chart",
            "Get 100% rhythm accuracy", "Clear your first defense wave", "Clear 6 defense waves",
            "Complete a defense map", "Win against Tic Tac Toe AI", "Win against Connect 4 AI",
                    "Clear a Minesweeper puzzle", "Solve a Sudoku puzzle", "Complete a Solitaire deal"
    };
    // Display groups follow GameHistory.NAMES; flags and persistence stay unchanged.
    private static final int[] DISPLAY_GROUPS = {
        TILE128 | TILE512 | TILE2048 | MOVES100, CHESS_MASK, TIC_WIN, CONNECT_WIN,
        MINE_WIN, SUDOKU_WIN, SOLITAIRE_WIN, RUSH_MASK, RHYTHM_MASK, TOWER_MASK
    };
    static int displayGroup(int game) {
        return DISPLAY_GROUPS[game];
    }
    private ArcadeMilestones() {
    }
    public static int puzzleFlags(int tile, long moves) {
        return (tile >= 128 ? TILE128:0)|(tile >= 512 ? TILE512:0)|(tile >= 2048 ? TILE2048:0)|(moves >= 100
            ? MOVES100:0);
    }
    public static int newFlags(int before, int after) {
        return after & ~before & ALL;
    }
    public static int newTile(int before, int after, boolean changed) {
        return changed && after>before ? after:0;
    }
    public static int chessFlags(int previous, boolean player, boolean check, boolean castle, boolean promotion,
        boolean aiWin) {
        int flags = previous&CHESS_MASK;
        if (player) flags|=(check ? CHECK:0)|(castle ? CASTLE:0)|(promotion ? PROMOTION:0)|(aiWin ? AI_WIN:0);
        return flags;
    }
    public static List<String> labels(int flags) {
        List<String> out = new ArrayList<String>();
        for (int i = 0; i<LABELS.length; i++) if ((flags&(1<<i)) != 0) out.add(LABELS[i]);
        return out;
    }
    public static String message(int flags) {
        StringBuilder b = new StringBuilder();
        for (String label:labels(flags)) {
            if (b.length()>0) b.append('\n');
            b.append("✓ ").append(label);
        }
        return b.toString();
    }
}
