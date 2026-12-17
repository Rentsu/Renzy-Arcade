package com.renzy.arcade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Local completed-session ledger. Lifetime totals are independent of the bounded recent list. */
final class GameHistory {
    static final int LIMIT = 200;
    static final String[] IDS = {"2048", "chess", "tictactoe", "connect4", "mine", "sudoku", "solitaire", "rush",
            "rhythm", "tower"};
    static final String[] NAMES = {"2048", "Chess", "Tic Tac Toe", "Connect 4", "Minesweeper", "Sudoku", "Solitaire",
            "Geometry Rush", "Rhythm Rush", "Tower Defense"};
    enum Outcome { WIN, LOSS, DRAW, COMPLETED, LOCAL, PRACTICE }
    static final class Entry {
        final long time;
        final int game;
        final Outcome outcome;
        final String mode, result, metric;
        Entry(long time, int game, Outcome outcome, String mode, String result, String metric) {
            if (game < 0 || game >= IDS.length || time < 0
                    || outcome == null) throw new IllegalArgumentException("Invalid history entry");
            this.time = time;
            this.game = game;
            this.outcome = outcome;
            this.mode = clean(mode);
            this.result = clean(result);
            this.metric = clean(metric);
        }
    }
    private final long[][] totals = new long[IDS.length][Outcome.values().length];
    private final ArrayList<Entry> recent = new ArrayList<Entry>();
    static int game(String id) {
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return i;
        throw new IllegalArgumentException("Unknown game: " + id);
    }
    private static String clean(String s) {
        if (s == null) return "";
        s = s.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
        return s.length() > 160 ? s.substring(0, 160) : s;
    }
    private static long add(long a, long b) {
        return a > Long.MAX_VALUE-b ? Long.MAX_VALUE : a+b;
    }
    void append(Entry e) {
        int o = e.outcome.ordinal();
        totals[e.game][o] = add(totals[e.game][o], 1);
        recent.add(0, e);
        if (recent.size() > LIMIT) recent.remove(recent.size()-1);
    }
    long count(int game, Outcome outcome) {
        if (game >= 0) return totals[game][outcome.ordinal()];
        long n = 0;
        for (int i = 0; i < IDS.length; i++) n = add(n, totals[i][outcome.ordinal()]);
        return n;
    }
    long total(int game) {
        long n = 0;
        for (Outcome o : Outcome.values()) n = add(n, count(game, o));
        return n;
    }
    List<Entry> entries(int game) {
        ArrayList<Entry> selected = new ArrayList<Entry>();
        for (Entry e : recent) if (game < 0 || e.game == game) selected.add(e);
        return Collections.unmodifiableList(selected);
    }
    String encode() {
        StringBuilder b = new StringBuilder("GH1\n");
        for (int i = 0; i < IDS.length; i++) {
            b.append(IDS[i]);
            for (long n : totals[i]) b.append('\t').append(n);
            b.append('\n');
        }
        b.append("--\n");
        for (Entry e : recent) b.append(e.time).append('\t').append(IDS[e.game]).append('\t').append(e.outcome.name())
            .append('\t').append(e.mode).append('\t').append(e.result).append('\t').append(e.metric).append('\n');
        return b.toString();
    }
    static GameHistory decode(String s) {
        GameHistory h = new GameHistory();
        if (s == null || s.length() > 250000 || !s.startsWith("GH1\n")) return h;
        boolean entries = false;
        for (String line : s.substring(4).split("\n")) {
            if (line.equals("--")) {
                entries = true;
                continue;
            }
            String[] p = line.split("\t", -1);
            try {
                if (!entries && p.length == 1 + Outcome.values().length) {
                    int g = game(p[0]);
                    long[] values = new long[Outcome.values().length];
                    for (int i = 0; i < values.length; i++) values[i] = Math.max(0, Long.parseLong(p[i+1]));
                    h.totals[g] = values;
                } else if (entries && p.length == 6 && h.recent.size() < LIMIT) {
                    h.recent.add(new Entry(Long.parseLong(p[0]), game(p[1]), Outcome.valueOf(p[2]), p[3], p[4], p[5]));
                }
            } catch (IllegalArgumentException ignored) { /* Ignore damaged rows, preserve valid rows. */ }
        }
        return h;
    }
    static Outcome competitive(int winner, boolean ai) {
        return winner == 3 ? Outcome.DRAW : !ai ? Outcome.LOCAL : winner == 1 ? Outcome.WIN : Outcome.LOSS;
    }
    static Outcome run(boolean win, boolean practice) {
        return practice ? Outcome.PRACTICE : win ? Outcome.WIN : Outcome.LOSS;
    }
}
