package com.renzy.arcade;

/** Presentation-only capture ledger and elapsed clocks; no changes to chess rules. */
final class ChessMatchDisplay {
    private final int[][] taken = new int[2][7];
    private final long[] ms = new long[2];
    private long last = -1;
    private int previousSide;
    boolean complete = true;
    private int idx(int side) {
        return side == 1 ? 0:1;
    }
    void reset() {
        for (int[] row:taken) java.util.Arrays.fill(row, 0);
        ms[0] = ms[1] = 0;
        last = -1;
        complete = true;
    }
    void pause() {
        last = -1;
    }
    void tick(long now, int side, boolean running) {
        if (running && last >= 0 && side == previousSide && now >= last) ms[idx(side)] += Math.min(1000,
            now-last);
        last = running ? now:-1;
        previousSide = side;
    }
    long time(int side) {
        return ms[idx(side)];
    }
    void capture(int side, int piece) {
        if (piece != 0 && Math.abs(piece) <= 5 && side*piece<0) taken[idx(side)][Math.abs(piece)]++;
    }
    int[] captures(int side) {
        return taken[idx(side)].clone();
    }
    static String format(long millis) {
        long sec = Math.max(0, millis)/1000;
        return (sec/60)+":"+(sec%60<10 ? "0":"")+(sec%60);
    }
    String encode() {
        StringBuilder b = new StringBuilder();
        for (int[] row:taken) for (int p = 1; p <= 5; p++) {
            if (b.length()>0) b.append(',');
            b.append(row[p]);
        }
        return b.toString();
    }
    void restore(String data, long white, long black, boolean known) {
        reset();
        ms[0] = Math.max(0, white);
        ms[1] = Math.max(0, black);
        complete = known;
        try {
            String[] values = data.split(",");
            if (values.length != 10) throw new IllegalArgumentException();
            for (int i = 0; i<10; i++) {
                int n = Integer.parseInt(values[i]);
                if (n<0 || n>15) throw new IllegalArgumentException();
                taken[i/5][i%5+1] = n;
            }
        } catch (RuntimeException e) {
            for (int[] row:taken) java.util.Arrays.fill(row, 0);
            complete = false;
        }
    }
    void replay(String history, String target) {
        reset();
        try {
            ChessGame g = new ChessGame();
            for (String entry:history.split(" {3,}")) {
                String u = entry.trim().replaceFirst("^[0-9]+\\. +", "");
                if (u.isEmpty()) continue;
                if (!u.matches("[a-h][1-8][a-h][1-8][qrbn]?")) throw new IllegalArgumentException();
                int promo = u.length() == 5 ? " pnbrqk".indexOf(u.charAt(4)):0;
                ChessGame.Move m = new ChessGame.Move(ChessGame.square(u.substring(0, 2)),
                        ChessGame.square(u.substring(2,
                    4)), promo);
                int side = g.turn();
                ChessMotion motion = new ChessMotion(g.board(), m);
                if (!g.play(m)) throw new IllegalArgumentException();
                capture(side, motion.captured);
            }
            if (!g.encode().equals(target)) throw new IllegalArgumentException();
        } catch (RuntimeException e) {
            reset();
            complete = false;
        }
    }
}
