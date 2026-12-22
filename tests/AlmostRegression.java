package com.renzy.arcade;

public final class AlmostRegression {
    private static int checks;
    private static void check(boolean result) {
        checks++;
        if (!result) throw new AssertionError("Almost check " + checks);
    }
    public static void main(String[] args) {
        check(AlmostPolicy.near(900, 1000));
        check(AlmostPolicy.near(999, 1000));
        check(!AlmostPolicy.near(899, 1000));
        check(!AlmostPolicy.near(1000, 1000));
        check(!AlmostPolicy.near(1001, 1000));
        check(!AlmostPolicy.near(0, 0));
        check(!AlmostPolicy.near(-1, 1000));
        check(AlmostPolicy.near(Long.MAX_VALUE - 1, Long.MAX_VALUE));
        check(!AlmostPolicy.near(5, 6));
        check(AlmostPolicy.puzzle(1, 1000, 90, 0, false));
        check(!AlmostPolicy.puzzle(1, 1000, 90, ArcadeMilestones.MOVES100, false));
        check(!AlmostPolicy.puzzle(950, 1000, 10, 0, true));
        check(AlmostPolicy.puzzle(950, 1000, 90, 0, true));
        check(AlmostPolicy.rush(45, 100, 0, false, false));
        check(!AlmostPolicy.rush(45, 100, ArcadeMilestones.RUSH_HALF, false, false));
        check(AlmostPolicy.rush(95, 100, 0, false, false));
        check(!AlmostPolicy.rush(95, 100, 0, true, false));
        check(!AlmostPolicy.rush(95, 100, ArcadeMilestones.RUSH_CLEAR, false, true));
        check(AlmostPolicy.rush(95, 100, 0, false, true));
        check(AlmostPolicy.rhythm(900, 1000, 1, 0, 0, false, false));
        check(AlmostPolicy.rhythm(1, 1000, 18, 0, 0, false, false));
        check(AlmostPolicy.rhythm(1, 1000, 1, 54, 0, false, false));
        check(!AlmostPolicy.rhythm(1, 1000, 18, 54,
            ArcadeMilestones.RHYTHM_CLEAR | ArcadeMilestones.RHYTHM_COMBO, false, false));
        check(!AlmostPolicy.rhythm(900, 1000, 18, 54, 0, true, false));
        check(AlmostPolicy.tower(1, 1000, 11, 0));
        check(!AlmostPolicy.tower(1, 1000, 11, ArcadeMilestones.TOWER_CLEAR));
        check(AlmostPolicy.unearned(49, 54, 0, ArcadeMilestones.MINE_WIN));
        check(!AlmostPolicy.unearned(49, 54, ArcadeMilestones.MINE_WIN, ArcadeMilestones.MINE_WIN));
        System.out.println("PASS " + checks + " near-miss assertions");
    }
}
