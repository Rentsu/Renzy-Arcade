package com.renzy.arcade;

import java.util.Map;

/** Rebuild missing lifetime flags only from existing, eligible saved records. */
final class AchievementRecords {
    private AchievementRecords() {}
    private static int integer(Map<String, ?> values, String key) {
        Object value = values.get(key);
        return value instanceof Integer ? (Integer)value : 0;
    }
    private static boolean won(Map<String, ?> values, String key) {
        Object value = values.get(key);
        return value instanceof Long && (Long)value > 0;
    }
    private static int valid(int n, int max) {
        return n >= 0 && n <= max ? n : 0;
    }
    static int rush(int previous, int percent, int clears) {
        int flags = previous & ArcadeMilestones.RUSH_MASK;
        clears = valid(clears, 7);
        if (valid(percent, 100) >= 50 || clears != 0) flags |= ArcadeMilestones.RUSH_HALF;
        if (clears != 0) flags |= ArcadeMilestones.RUSH_CLEAR;
        if (clears == 7) flags |= ArcadeMilestones.RUSH_ALL;
        return flags;
    }
    static int rhythm(int previous, int combo, boolean cleared, boolean perfect) {
        int flags = previous & ArcadeMilestones.RHYTHM_MASK;
        if (combo >= 20) flags |= ArcadeMilestones.RHYTHM_COMBO;
        if (cleared) flags |= ArcadeMilestones.RHYTHM_CLEAR;
        if (perfect) flags |= ArcadeMilestones.RHYTHM_PERFECT;
        return flags;
    }
    static void restore(ArcadeProfile profile, Map<String, ?> records) {
        int rushBest = 0, rhythmAccuracy = 0, towerWave = 0;
        int rushClears = valid(integer(records, "rush_clears"), 7);
        for (int i = 0; i < 3; i++) {
            int best = valid(integer(records, "rush_best_"+i), 100);
            rushBest = Math.max(rushBest, best);
            if (best == 100) rushClears |= 1 << i;
            rhythmAccuracy = Math.max(rhythmAccuracy, valid(integer(records, "rhythm_acc_"+i), 100));
            towerWave = Math.max(towerWave, valid(integer(records, "tower_wave_"+i), 12));
        }
        profile.chessFlags = integer(records, "chess_achievements") & ArcadeMilestones.CHESS_MASK;
        if (won(records, "chess_wins")) profile.chessFlags |= ArcadeMilestones.AI_WIN;
        profile.rushFlags = rush(integer(records, "rush_flags"), rushBest, rushClears);
        profile.rhythmFlags = rhythm(integer(records, "rhythm_flags"),
            integer(records, "rhythm_combo"), valid(integer(records, "rhythm_clears"), 7) != 0 || rhythmAccuracy >= 60,
            rhythmAccuracy == 100);
        profile.towerFlags = integer(records, "tower_flags") & ArcadeMilestones.TOWER_MASK;
        boolean towerClear = valid(integer(records, "tower_clears"), 7) != 0;
        if (towerWave >= 1 || towerClear) profile.towerFlags |= ArcadeMilestones.TOWER_FIRST;
        if (towerWave >= 6 || towerClear) profile.towerFlags |= ArcadeMilestones.TOWER_HALF;
        if (towerWave == 12 || towerClear) profile.towerFlags |= ArcadeMilestones.TOWER_CLEAR;
        profile.boardFlags = integer(records, "board_flags") & (ArcadeMilestones.TIC_WIN | ArcadeMilestones.CONNECT_WIN
            | ArcadeMilestones.MINE_WIN | ArcadeMilestones.SUDOKU_WIN | ArcadeMilestones.SOLITAIRE_WIN);
        if (won(records, "tictactoe_wins")) profile.boardFlags |= ArcadeMilestones.TIC_WIN;
        if (won(records, "connect4_wins")) profile.boardFlags |= ArcadeMilestones.CONNECT_WIN;
        if (won(records, "mine_wins")) profile.boardFlags |= ArcadeMilestones.MINE_WIN;
        if (won(records, "sudoku_wins")) profile.boardFlags |= ArcadeMilestones.SUDOKU_WIN;
        if (won(records, "solitaire_wins")) profile.boardFlags |= ArcadeMilestones.SOLITAIRE_WIN;
    }
}
