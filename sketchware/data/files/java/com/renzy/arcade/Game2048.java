package com.renzy.arcade;
import java.util.*;

/** Pure Java rules. A move produces animation paths from the original cells. */
public final class Game2048 {
    public enum Direction {
        LEFT, RIGHT, UP, DOWN
    }
    public static final int SIZE = 4, MAX_TILE = 1<<30;
    public static final class Slide {
        public final int from, to, value;
        Slide(int f, int t, int v) {
            from = f;
            to = t;
            value = v;
        }
    }
    public static final class Move {
        public final boolean changed;
        public final int spawned;
        public final long points;
        public final List<Slide> slides;
        Move(boolean c, int s, long p, List<Slide> a) {
            changed = c;
            spawned = s;
            points = p;
            slides = Collections.unmodifiableList(new ArrayList<Slide>(a));
        }
    }
    private final Random random;
    private int[] cells = new int[16];
    private long score, moves;
    private boolean won;
    public Game2048(Random random) {
        this.random = Objects.requireNonNull(random);
        newGame();
    }
    public void newGame() {
        Arrays.fill(cells, 0);
        score = 0;
        moves = 0;
        won = false;
        spawn();
        spawn();
    }
    public int[] board() {
        return cells.clone();
    }
    public long score() {
        return score;
    }
    public long moves() {
        return moves;
    }
    public boolean won() {
        return won;
    }
    public int highest() {
        int m = 0;
        for (int v:cells) m = Math.max(m, v);
        return m;
    }
    public void restore(int[] values, long points, long turns) {
        if (values == null || values.length != 16 || points<0
                || turns<0) throw new IllegalArgumentException("Invalid save");
        boolean any = false;
        for (int v:values) {
            if (v != 0) {
                if (v<2 || v>MAX_TILE ||(v&(v-1)) != 0) throw new IllegalArgumentException("Invalid tile");
                any = true;
            }
        }
        if (!any) throw new IllegalArgumentException("Empty board");
        cells = values.clone();
        score = points;
        moves = turns;
        won = highest() >= 2048;
    }
    private int index(Direction d, int line, int pos) {
        switch (d) {
            case LEFT:return line*4+pos;
            case RIGHT:return line*4+3-pos;
            case UP:return pos*4+line;
            default:return (3-pos)*4+line;
        }
    }
    private int spawn() {
        int[] empty = new int[16];
        int n = 0;
        for (int i = 0; i<16; i++) if (cells[i] == 0) empty[n++] = i;
        if (n == 0) return -1;
        int idx = empty[random.nextInt(n)];
        cells[idx] = random.nextInt(10) == 0 ? 4:2;
        return idx;
    }
    private static long plus(long a, long b) {
        return a>Long.MAX_VALUE-b ? Long.MAX_VALUE:a+b;
    }
    public Move move(Direction d) {
        Objects.requireNonNull(d);
        int[] next = new int[16];
        long points = 0;
        List<Slide> slides = new ArrayList<Slide>();
        for (int line = 0; line<4; line++) {
            int[] packed = new int[4];
            int n = 0;
            for (int p = 0; p<4; p++) {
                int i = index(d, line, p);
                if (cells[i] != 0) packed[n++] = i;
            }
            int out = 0;
            for (int p = 0; p<n; p++) {
                int from = packed[p], v = cells[from], to = index(d, line, out++);
                slides.add(new Slide(from, to, v));
                if (p+1<n && cells[packed[p+1]] == v && v<MAX_TILE) {
                    slides.add(new Slide(packed[++p], to, v));
                    v *= 2;
                    points += v;
                }
                next[to] = v;
            }
        }
        if (Arrays.equals(next, cells)) return new Move(false, -1, 0, Collections.<Slide>emptyList());
        cells = next;
        score = plus(score, points);
        moves = plus(moves, 1);
        won = won || highest() >= 2048;
        return new Move(true, spawn(), points, slides);
    }
    public boolean gameOver() {
        for (int i = 0; i<16; i++) {
            int v = cells[i];
            if (v == 0) return false;
            if (v<MAX_TILE &&((i%4<3 && v == cells[i+1]) ||(i/4<3 && v == cells[i+4]))) return false;
        }
        return true;
    }
    public String encode() {
        StringBuilder b = new StringBuilder("1,"+score+","+moves);
        for (int v:cells) b.append(',').append(v);
        return b.toString();
    }
    public void decode(String s) {
        String[] p = s.split(",", -1);
        if (p.length != 19 || !p[0].equals("1")) throw new IllegalArgumentException("Invalid save format");
        int[] a = new int[16];
        for (int i = 0; i<16; i++) a[i] = Integer.parseInt(p[i+3]);
        restore(a, Long.parseLong(p[1]), Long.parseLong(p[2]));
    }
}
