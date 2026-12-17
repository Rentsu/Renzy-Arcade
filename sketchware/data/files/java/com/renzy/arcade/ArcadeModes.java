package com.renzy.arcade;

/** Pure mode policy; legacy classic save and score keys are unchanged. */
public final class ArcadeModes {
    public enum Puzzle {
        CLASSIC("Classic", "2048", "best", Long.MAX_VALUE), ATTACK("Score Attack", "2048_attack",
            "best_attack", 50);
        public final String title, saveKey, bestKey;
        public final long limit;
        Puzzle(String title, String saveKey, String bestKey, long limit) {
            this.title = title;
            this.saveKey = saveKey;
            this.bestKey = bestKey;
            this.limit = limit;
        }
        public boolean finished(Game2048 g) {
            return g.gameOver() || (this == ATTACK && g.moves() >= limit);
        }
        public long remaining(Game2048 g) {
            return this == CLASSIC ? Long.MAX_VALUE:Math.max(0, limit-g.moves());
        }
    }
    public static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1-(1-t)*(1-t)*(1-t);
    }
    public static float pop(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1+.13f*(float) Math.sin(Math.PI*t);
    }
    private ArcadeModes() {
    }
}
