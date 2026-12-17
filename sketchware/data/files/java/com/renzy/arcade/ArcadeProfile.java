package com.renzy.arcade;

/** Independent shared progress; other games can record their own XP later. */
public final class ArcadeProfile {
    public long xp, best2048, totalMoves, gamesStarted;
    public int bestTile, chessFlags, rushFlags, rhythmFlags, towerFlags, boardFlags;
    public ArcadeProfile() {
    }
    public void record(Game2048 g, Game2048.Move m) {
        if (!m.changed) return;
        totalMoves = add(totalMoves, 1);
        xp = add(xp, m.points/4);
        best2048 = Math.max(best2048, g.score());
        bestTile = Math.max(bestTile, g.highest());
    }
    public void started(Game2048 g) {
        gamesStarted = add(gamesStarted, 1);
        bestTile = Math.max(bestTile, g.highest());
    }
    public long level() {
        return 1+xp/100;
    }
    public int achievementFlags() {
        return ArcadeMilestones.puzzleFlags(bestTile, totalMoves)|(chessFlags&ArcadeMilestones.CHESS_MASK)
            |(rushFlags&ArcadeMilestones.RUSH_MASK)|(rhythmFlags&ArcadeMilestones.RHYTHM_MASK)|(towerFlags
            &ArcadeMilestones.TOWER_MASK)|(boardFlags&(ArcadeMilestones.TIC_WIN|ArcadeMilestones.CONNECT_WIN|ArcadeMilestones.MINE_WIN|ArcadeMilestones.SUDOKU_WIN|ArcadeMilestones.SOLITAIRE_WIN));
    }
    public int achievements() {
        return Integer.bitCount(achievementFlags()) + (DapithayaMilestone.unlocked(xp) ? 1 : 0);
    }
    static long add(long a, long b) {
        return a>Long.MAX_VALUE-b ? Long.MAX_VALUE:a+b;
    }
}
