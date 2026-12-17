package com.renzy.arcade;

/** Original deterministic beat charts. All times are milliseconds of active play. */
public final class RhythmGame implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final String[] LEVELS = {
        "First Beat", "Syncopation", "Overdrive"
    };
    public static final int[] BPM = {
        90, 120, 150
    };
    public static final int PERFECT = 65, GOOD = 140, COUNT_IN = 2400;
    public static final int PENDING = 0, HIT = 1, MISSED = 2;
    public final int level;
    public final boolean practice;
    public final int[] times, lanes, states;
    public int score, combo, bestCombo, perfect, good, misses;
    public long time;
    public boolean finished;
    public String feedback = "Ready";
    public RhythmGame(int level, boolean practice) {
        if (level<0 || level >= LEVELS.length) throw new IllegalArgumentException("level");
        this.level = level;
        this.practice = practice;
        int[][] pattern = {
            {
                0, 1, 2, 3, 1, 0, 3, 2
            }, {
                0, 2, 1, 3, 2, 0, 3, 1, 2, 3, 0, 1
            }, {
                0, 1, 3, 2, 1, 0, 2, 3, 0, 2, 3, 1, 2, 0, 1, 3
            }
        };
        int bars = level == 0 ? 8:level == 1 ? 12:16;
        java.util.ArrayList<Integer> t = new java.util.ArrayList<Integer>(), l = new java.util.ArrayList<Integer>();
        for (int step = 0; step<bars*8; step++) {
            if (level == 0 && step%2 != 0) continue;
            if (level == 1 && step%8 == 5) continue;
            int lane = pattern[level][t.size()%pattern[level].length];
            int at = COUNT_IN+(int) Math.round(step*30000.0/BPM[level]);
            t.add(at);
            l.add(lane);
            if (level == 2 && step%8 == 6) {
                t.add(at);
                l.add((lane+2)%4);
            }
        }
        times = new int[t.size()];
        lanes = new int[t.size()];
        states = new int[t.size()];
        for (int i = 0; i<times.length; i++) {
            times[i] = t.get(i);
            lanes[i] = l.get(i);
        }
    }
    public int total() {
        return times.length;
    }
    public int duration() {
        return times[times.length-1]+GOOD+300;
    }
    public void advance(long ms) {
        if (finished) return;
        time = Math.max(time, ms);
        for (int i = 0; i<times.length; i++) {
            if (times[i]+GOOD >= time) break;
            if (states[i] == PENDING) {
                states[i] = MISSED;
                misses++;
                combo = 0;
                feedback = "MISS";
            }
        }
        if (time >= duration()) finished = true;
    }
    public boolean tap(int lane, long ms) {
        advance(ms);
        if (finished || lane<0 || lane>3) return false;
        int best = -1;
        long error = GOOD+1;
        for (int i = 0; i<times.length; i++) {
            if (times[i]>time+GOOD) break;
            long d = Math.abs(times[i]-time);
            if (states[i] == PENDING && lanes[i] == lane && d<error) {
                error = d;
                best = i;
            }
        }
        if (best<0) {
            if (time >= COUNT_IN-GOOD) {
                combo = 0;
                feedback = "EARLY / WRONG";
            }
            return false;
        }
        states[best] = HIT;
        combo++;
        bestCombo = Math.max(combo, bestCombo);
        if (error <= PERFECT) {
            perfect++;
            score += 100;
            feedback = "PERFECT";
        } else {
            good++;
            score += 60;
            feedback = "GOOD";
        }
        return true;
    }
    public int accuracy() {
        return perfect == total() ? 100:Math.min(99, (int) Math.round((perfect+good*.6)*100/total()));
    }
    public String grade() {
        int a = accuracy();
        return a == 100 ? "S":a >= 90 ? "A":a >= 75 ? "B":a >= 60 ? "C":"D";
    }
    public boolean cleared() {
        return finished && accuracy() >= 60;
    }
    public int percent() {
        return (int) Math.min(100, time*100/duration());
    }
}
