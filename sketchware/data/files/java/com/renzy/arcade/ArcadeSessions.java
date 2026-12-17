package com.renzy.arcade;

import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Log;

/** One private, independent slot per game and mode. Existing record keys stay intact. */
final class ArcadeSessions {
    static String key(String game, int mode) {
        return "session_v1_" + game + "_" + mode;
    }
    static int runMode(int level, boolean practice) {
        return level * 2 + (practice ? 1 : 0);
    }
    static SessionSnapshot read(SharedPreferences prefs, String key, Class<?> expected) {
        try {
            String value = prefs.getString(key, null);
            if (value == null) return null;
            if (value.length() > 700000) throw new IllegalArgumentException("Oversized save");
            SessionSnapshot s = SessionSnapshot.decode(Base64.decode(value, Base64.NO_WRAP));
            if (!expected.isInstance(s.game)) throw new IllegalArgumentException("Wrong game");
            return s;
        } catch (Exception e) {
            Log.w("ArcadeSessions", "Cannot restore " + key, e);
            prefs.edit().remove(key).apply();
            return null;
        }
    }
    static void put(SharedPreferences.Editor editor, String key, SessionSnapshot snapshot) {
        try {
            editor.putString(key, Base64.encodeToString(snapshot.encode(), Base64.NO_WRAP));
        }
        catch (Exception e) {
            Log.e("ArcadeSessions", "Cannot save " + key + "; keeping previous checkpoint", e);
        }
    }
    static void save(SharedPreferences prefs, String key, SessionSnapshot snapshot) {
        SharedPreferences.Editor editor = prefs.edit();
        put(editor, key, snapshot);
        editor.apply();
    }
}
