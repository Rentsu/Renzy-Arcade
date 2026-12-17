package com.renzy.arcade;

import android.content.SharedPreferences;
import android.os.SystemClock;
import java.time.Instant;
import java.time.ZoneId;

/** Local challenge calendar. Wall time and timezone seed it once; elapsed realtime advances it.
 *  A reboot can undercount time, but cannot create extra elapsed time from a wall-clock jump. */
final class DailyClock {
    static final String KEY = "daily_clock_local_v1";
    static final long DAY = 86400000L;
    private static final long MAX = 253402300799999L;
    private static final long TOLERANCE = 5 * 60000L;
    final long millis, elapsed;
    final ZoneId zone;

    private DailyClock(long millis, long elapsed, ZoneId zone) {
        this.millis = millis;
        this.elapsed = elapsed;
        this.zone = zone;
    }
    static DailyClock observe(String saved, long wall, long uptime, ZoneId zone) {
        uptime = Math.max(0, uptime);
        DailyClock old = decode(saved);
        if (old == null) return new DailyClock(Math.max(0, Math.min(MAX, wall)), uptime, zone);
        // On the same boot, only count time since the last observation. If uptime fell,
        // count only time since reboot. If it did not fall, the difference is conservative.
        long delta = uptime >= old.elapsed ? uptime - old.elapsed : uptime;
        return new DailyClock(old.millis + Math.min(MAX - old.millis, delta), uptime, old.zone);
    }
    long day() {
        return Math.max(0, Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toEpochDay());
    }
    boolean differs(long wall, ZoneId currentZone) {
        return wall < millis - TOLERANCE || wall > millis + TOLERANCE || !zone.equals(currentZone);
    }
    String encode() {
        return "CLK1|" + millis + "|" + elapsed + "|" + zone.getId();
    }
    private static DailyClock decode(String saved) {
        if (saved == null || saved.length() > 160) return null;
        try {
            String[] p = saved.split("\\|", -1);
            if (p.length != 4 || !"CLK1".equals(p[0])) return null;
            long m = Long.parseLong(p[1]), e = Long.parseLong(p[2]);
            if (m < 0 || m > MAX || e < 0) return null;
            return new DailyClock(m, e, ZoneId.of(p[3]));
        } catch (RuntimeException bad) {
            return null;
        }
    }
    static DailyClock record(SharedPreferences prefs, SharedPreferences.Editor editor) {
        DailyClock next = observe(prefs.getString(KEY, null), System.currentTimeMillis(),
                SystemClock.elapsedRealtime(), ZoneId.systemDefault());
        editor.putString(KEY, next.encode());
        return next;
    }
    static DailyClock refresh(SharedPreferences prefs) {
        SharedPreferences.Editor editor = prefs.edit();
        DailyClock next = record(prefs, editor);
        editor.apply();
        return next;
    }
}
