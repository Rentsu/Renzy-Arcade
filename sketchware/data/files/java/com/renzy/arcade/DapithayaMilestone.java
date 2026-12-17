package com.renzy.arcade;

/** Secret lifetime milestone; deliberately absent from the public achievement list. */
final class DapithayaMilestone {
    static final long REQUIRED_XP = 9900L;
    static final String SEEN_KEY = "milestone_dapithaya_seen";

    static boolean unlocked(long xp) {
        return xp >= REQUIRED_XP;
    }

    static boolean pending(long xp, boolean seen) {
        return unlocked(xp) && !seen;
    }

    private DapithayaMilestone() {
    }
}
