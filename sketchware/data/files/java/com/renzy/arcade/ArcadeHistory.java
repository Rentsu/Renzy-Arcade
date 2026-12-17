package com.renzy.arcade;

import android.content.SharedPreferences;

/** Called on the UI thread, in the same editor as the completion/reward update. */
final class ArcadeHistory {
    private static final String KEY = "game_history_v1";
    static GameHistory read(SharedPreferences prefs) {
        return GameHistory.decode(prefs.getString(KEY, null));
    }
    static void record(SharedPreferences prefs, SharedPreferences.Editor editor, ArcadeProfile profile, String id,
            GameHistory.Outcome outcome, String mode, String result, String metric) {
        GameHistory h = read(prefs);
        h.append(new GameHistory.Entry(Math.max(0L, System.currentTimeMillis()), GameHistory.game(id), outcome, mode,
                result, metric));
        editor.putString(KEY, h.encode());
        long today = DailyClock.record(prefs, editor).day();
        DailyChallenges before = DailyChallenges.read(prefs.getString(DailyChallenges.KEY, null), today);
        DailyChallenges after = before.record(today, GameHistory.game(id), outcome);
        editor.putString(DailyChallenges.KEY, after.encode());
        if (!before.complete() && after.complete()) {
            profile.xp = Math.min(Long.MAX_VALUE-DailyChallenges.BONUS, Math.max(0,
                    profile.xp)) + DailyChallenges.BONUS;
            editor.putLong("xp", profile.xp);
        }
    }
    private ArcadeHistory() {}
}
