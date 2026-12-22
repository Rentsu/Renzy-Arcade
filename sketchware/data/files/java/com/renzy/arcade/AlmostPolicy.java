package com.renzy.arcade;

/** Near-miss policy for measurable failed runs, never a success or practice result. */
final class AlmostPolicy {
    private AlmostPolicy() { }

    static boolean near(long value, long target) {
        // Equivalent to value >= ceil(target * .9), without overflow.
        return target > 0 && value > 0 && value < target && target - value <= target / 10;
    }

    static boolean unearned(long value, long target, int unlocked, int flag) {
        return (unlocked & flag) == 0 && near(value, target);
    }

    static boolean puzzle(long score, long best, long moves, int flags, boolean record) {
        return (!record && near(score, best))
            || unearned(moves, 100, flags, ArcadeMilestones.MOVES100);
    }

    static boolean rush(int progress, int best, int flags, boolean practice, boolean record) {
        return !practice && ((!record && near(progress, best))
            || unearned(progress, 50, flags, ArcadeMilestones.RUSH_HALF)
            || unearned(progress, 100, flags, ArcadeMilestones.RUSH_CLEAR));
    }

    static boolean rhythm(int score, int best, int combo, int accuracy, int flags,
                          boolean practice, boolean record) {
        return !practice && ((!record && near(score, best))
            || unearned(combo, 20, flags, ArcadeMilestones.RHYTHM_COMBO)
            || unearned(accuracy, 60, flags, ArcadeMilestones.RHYTHM_CLEAR));
    }

    static boolean tower(int score, int best, int waves, int flags) {
        return near(score, best)
            || unearned(waves, 6, flags, ArcadeMilestones.TOWER_HALF)
            || unearned(waves, TowerGame.WAVES, flags, ArcadeMilestones.TOWER_CLEAR);
    }
}
