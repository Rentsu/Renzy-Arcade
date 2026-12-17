package com.renzy.arcade;

import java.time.LocalDate;

/** Optional local daily objectives. One bounded state, no scheduled work or network. */
final class DailyChallenges {
    static final String KEY = "daily_challenges_v1";
    static final int BONUS = 50;
    private static final long MAX_DAY = 365000000L;
    final long day, lastComplete, completedDays, bestStreak, streak;
    final int sessions, wins, featured;

    private DailyChallenges(long day, int sessions, int wins, int featured, long lastComplete,
            long completedDays, long streak, long bestStreak) {
        this.day = day;
        this.sessions = sessions;
        this.wins = wins;
        this.featured = featured;
        this.lastComplete = lastComplete;
        this.completedDays = completedDays;
        this.streak = streak;
        this.bestStreak = bestStreak;
    }
    static long today() {
        return Math.max(0, LocalDate.now().toEpochDay());
    }
    static DailyChallenges empty(long day) {
        return new DailyChallenges(day, 0, 0, 0, -1, 0, 0, 0);
    }
    int featuredGame() {
        return (int)(day % GameHistory.IDS.length);
    }
    boolean complete() {
        return sessions == 2 && wins == 1 && featured == 1;
    }
    int objectives() {
        return (sessions == 2 ? 1 : 0) + wins + featured;
    }
    long currentStreak(long today) {
        return lastComplete >= 0 && today >= lastComplete && today-lastComplete <= 1 ? streak : 0;
    }
    DailyChallenges forDay(long now) {
        if (now <= day || now > MAX_DAY) return this;
        return new DailyChallenges(now, 0, 0, 0, lastComplete, completedDays, streak, bestStreak);
    }
    DailyChallenges record(long now, int game, GameHistory.Outcome outcome) {
        DailyChallenges d = forDay(now);
        if (now != d.day || d.complete() || outcome == GameHistory.Outcome.PRACTICE) return d;
        if (game < 0 || game >= GameHistory.IDS.length
                || outcome == null) throw new IllegalArgumentException("Invalid game result");
        int count = Math.min(2, d.sessions+1);
        int win = outcome == GameHistory.Outcome.WIN ? 1 : d.wins;
        int pick = game == d.featuredGame() ? 1 : d.featured;
        if (count == 2 && win == 1 && pick == 1) {
            long next = d.lastComplete == now-1 && d.lastComplete >= 0 ? d.streak+1 : 1;
            return new DailyChallenges(now, count, win, pick, now, d.completedDays+1, next, Math.max(next,
                    d.bestStreak));
        }
        return new DailyChallenges(now, count, win, pick, d.lastComplete, d.completedDays, d.streak, d.bestStreak);
    }
    String encode() {
        return "DC1:"+day+":"+sessions+":"+wins+":"+featured+":"+lastComplete+":"+completedDays+":"+streak+":"
                +bestStreak;
    }
    static DailyChallenges decode(String value) {
        if (value == null || value.length() > 128) throw new IllegalArgumentException("Invalid daily challenges");
        String[] p = value.split(":", -1);
        if (p.length != 9 || !p[0].equals("DC1")) throw new IllegalArgumentException("Invalid daily challenges");
        long day = Long.parseLong(p[1]);
        int sessions = Integer.parseInt(p[2]);
        int wins = Integer.parseInt(p[3]), featured = Integer.parseInt(p[4]);
        long last = Long.parseLong(p[5]), days = Long.parseLong(p[6]), streak = Long.parseLong(p[7]),
                best = Long.parseLong(p[8]);
        DailyChallenges d = new DailyChallenges(day,sessions,wins,featured,last,days,streak,best);
        if (day < 0 || day > MAX_DAY || sessions < 0 || sessions > 2 || wins < 0 || wins > 1 || featured < 0
                || featured > 1
                || (sessions == 0 && (wins != 0 || featured != 0)) || last < -1 || last > day
                || days < 0 || days > day+1 || streak < 0 || best < streak || best > days
                || (days == 0 ? last != -1 || streak != 0 : last < 0 || streak < 1 || days > last+1 || streak > last+1)
                || d.complete() != (last == day)
                        || !d.encode().equals(value)) throw new IllegalArgumentException("Invalid daily challenges");
        return d;
    }
    static DailyChallenges read(String value, long now) {
        try {
            return decode(value).forDay(now);
        }
        catch (IllegalArgumentException e) {
            return empty(now);
        }
    }
}
