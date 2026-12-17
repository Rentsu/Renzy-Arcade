package com.renzy.arcade;
import java.util.*;

/** Orthodox chess. Square 0=a8, 63=h1; positive pieces are white. */
public final class ChessGame {
    public static final int P = 1, N = 2, B = 3, R = 4, Q = 5, K = 6;
    public static final String START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    public enum Status {
        PLAYING, CHECK, WHITE_WINS, BLACK_WINS, STALEMATE, DRAW_MATERIAL, DRAW_FIFTY
    }
    public static final class Move {
        public final int from, to, promotion;
        public Move(int f, int t, int p) {
            from = f;
            to = t;
            promotion = p;
        }
        @Override public boolean equals(Object o) {
            if (!(o instanceof Move)) return false;
            Move m =(Move) o;
            return from == m.from && to == m.to && promotion == m.promotion;
        }
        @Override public int hashCode() {
            return (from*64+to)*7+promotion;
        }
        @Override public String toString() {
            return name(from)+name(to)+(promotion == 0 ? "":String.valueOf(" pnbrqk".charAt(promotion)));
        }
    }
    private int[] a = new int[64];
    private int side = 1, rights = 15, ep = -1, half = 0, full = 1;
    public ChessGame() {
        load(START);
    }
    private ChessGame(boolean empty) {
    }
    public long pliesPlayed() {
        return 2L*(full-1)+(side == -1 ? 1:0);
    }
    public int piece(int i) {
        return a[i];
    }
    public int turn() {
        return side;
    }
    public int[] board() {
        return a.clone();
    }
    public ChessGame copy() {
        ChessGame g = new ChessGame(true);
        g.a = a.clone();
        g.side = side;
        g.rights = rights;
        g.ep = ep;
        g.half = half;
        g.full = full;
        return g;
    }
    public static int square(String s) {
        if (s == null || !s.matches("[a-h][1-8]")) throw new IllegalArgumentException("square");
        return (8-(s.charAt(1)-'0'))*8+s.charAt(0)-'a';
    }
    public static String name(int i) {
        return ""+(char)('a'+i%8)+(8-i/8);
    }
    public String encode() {
        StringBuilder s = new StringBuilder();
        for (int y = 0; y<8; y++) {
            if (y>0) s.append('/');
            int empty = 0;
            for (int x = 0; x<8; x++) {
                int v = a[y*8+x];
                if (v == 0) {
                    empty++;
                    continue;
                }
                if (empty>0) {
                    s.append(empty);
                    empty = 0;
                }
                char p = " pnbrqk".charAt(Math.abs(v));
                s.append(v>0 ? Character.toUpperCase(p):p);
            }
            if (empty>0) s.append(empty);
        }
        s.append(side == 1 ? " w ":" b ");
        if (rights == 0) s.append('-');
        else for (int i = 0; i<4; i++) if ((rights&(1<<i)) != 0) s.append("KQkq".charAt(i));
        return s.append(' ').append(ep<0 ? "-":name(ep)).append(' ').append(half).append(' ').append(full)
            .toString();
    }
    public void load(String fen) {
        if (fen == null || fen.length()>120) throw new IllegalArgumentException("FEN");
        String[] f = fen.trim().split(" +");
        if (f.length != 6) throw new IllegalArgumentException("FEN fields");
        String[] rows = f[0].split("/", -1);
        if (rows.length != 8) throw new IllegalArgumentException("FEN rows");
        int[] b = new int[64];
        int wk = 0, bk = 0;
        for (int y = 0; y<8; y++) {
            int x = 0;
            for (char c:rows[y].toCharArray()) {
                if (c >= '1' && c <= '8') {
                    x += c-'0';
                } else {
                    int p = " pnbrqk".indexOf(Character.toLowerCase(c));
                    if (p<1 || x >= 8 ||(p == P &&(y == 0 || y == 7))) throw new IllegalArgumentException("FEN piece");
                    int v = Character.isUpperCase(c) ? p:-p;
                    b[y*8+x++] = v;
                    if (v == K) wk++;
                    if (v == -K) bk++;
                }
                if (x>8) throw new IllegalArgumentException("FEN width");
            }
            if (x != 8) throw new IllegalArgumentException("FEN width");
        }
        if (wk != 1 || bk != 1 || !f[1].matches("[wb]")
                || !f[2].matches("-|K?Q?k?q?")) throw new IllegalArgumentException("FEN state");
        int r = 0;
        for (int i = 0; i<4; i++) if (f[2].indexOf("KQkq".charAt(i)) >= 0) r|=1<<i;
        int t = f[1].equals("w") ? 1:-1, e = f[3].equals("-") ? -1:square(f[3]);
        int h = Integer.parseInt(f[4]), n = Integer.parseInt(f[5]);
        if (h<0 || n<1 || h>1000000 || n>1000000) throw new IllegalArgumentException("FEN counts");
        if (e >= 0 &&(e/8 !=(t == 1 ? 2:5) || b[e] != 0 || b[e
                +t*8] != -t*P)) throw new IllegalArgumentException("FEN en passant");
        ChessGame candidate = new ChessGame(true);
        candidate.a = b;
        candidate.side = t;
        candidate.rights = r;
        candidate.ep = e;
        candidate.half = h;
        candidate.full = n;
        if (candidate.inCheck(-t)) throw new IllegalArgumentException("FEN impossible previous check");
        a = b;
        side = t;
        rights = r;
        ep = e;
        half = h;
        full = n;
    }
    private static final int[][] KN = {
        {
            1, 2
        }, {
            2, 1
        }, {
            -1, 2
        }, {
            -2, 1
        }, {
            1, -2
        }, {
            2, -1
        }, {
            -1, -2
        }, {
            -2, -1
        }
    }, DIR = {
        {
            1, 0
        }, {
            -1, 0
        }, {
            0, 1
        }, {
            0, -1
        }, {
            1, 1
        }, {
            1, -1
        }, {
            -1, 1
        }, {
            -1, -1
        }
    };
    private static boolean inside(int x, int y) {
        return x >= 0 && x<8 && y >= 0 && y<8;
    }
    public boolean attacked(int i, int by) {
        int x = i%8, y = i/8;
        for (int dx:new int[] {
            -1, 1
        }) if (inside(x+dx, y+by) && a[(y+by)*8+x+dx] == by*P) return true;
        for (int[] d:KN) if (inside(x+d[0], y+d[1]) && a[(y+d[1])*8+x+d[0]] == by*N) return true;
        for (int k = 0; k<8; k++) {
            int[] d = DIR[k];
            for (int n = 1; n<8; n++) {
                int xx = x+d[0]*n, yy = y+d[1]*n;
                if (!inside(xx, yy)) break;
                int v = a[yy*8+xx];
                if (v == 0) continue;
                if (v*by>0) {
                    int p = Math.abs(v);
                    if (p == Q ||(k<4 && p == R) ||(k >= 4 && p == B) ||(n == 1 && p == K)) return true;
                }
                break;
            }
        }
        return false;
    }
    public boolean inCheck(int who) {
        for (int i = 0; i<64; i++) if (a[i] == who*K) return attacked(i, -who);
        throw new IllegalStateException("missing king");
    }
    private void pawn(List<Move> l, int f, int t) {
        if (t/8 == 0 || t/8 == 7) {
            for (int p:new int[] {
                Q, R, B, N
            }) l.add(new Move(f, t, p));
        } else l.add(new Move(f, t, 0));
    }
    private void add(List<Move> l, int f, int t) {
        if (a[t]*side <= 0 && Math.abs(a[t]) != K) l.add(new Move(f, t, 0));
    }
    private List<Move> pseudo() {
        List<Move> l = new ArrayList<>();
        for (int f = 0; f<64; f++) {
            if (a[f]*side <= 0) continue;
            int p = Math.abs(a[f]), x = f%8, y = f/8;
            if (p == P) {
                int yy = y-side;
                if (!inside(x, yy)) continue;
                int t = yy*8+x;
                if (a[t] == 0) {
                    pawn(l, f, t);
                    if (y ==(side == 1 ? 6:1) && a[t-side*8] == 0) l.add(new Move(f, t-side*8, 0));
                }
                for (int dx:new int[] {
                    -1, 1
                }) if (inside(x+dx, yy)) {
                    t = yy*8+x+dx;
                    if ((a[t]*side<0 && Math.abs(a[t]) != K) ||(t == ep && a[t] == 0 && a[t+side*8] ==
                        -side*P)) pawn(l, f, t);
                }
            } else if (p == N) {
                for (int[] d:KN) if (inside(x+d[0], y+d[1])) add(l, f, (y+d[1])*8+x+d[0]);
            } else {
                for (int k = 0; k<8; k++) {
                    if (p == B && k<4 || p == R && k >= 4) continue;
                    int[] d = DIR[k];
                    for (int n = 1; n <=(p == K ? 1:7); n++) {
                        int xx = x+n*d[0], yy = y+n*d[1];
                        if (!inside(xx, yy)) break;
                        int t = yy*8+xx;
                        add(l, f, t);
                        if (a[t] != 0) break;
                    }
                }
                if (p == K) {
                    int base = side == 1 ? 56:0, mask = side == 1 ? 1:4;
                    if (f == base+4 && !inCheck(side)) {
                        if ((rights&mask) != 0 && a[base+7] == side*R && a[base+5] == 0 && a[base+6] == 0
                            && !attacked(base+5, -side) && !attacked(base+6, -side)) l.add(new Move(f,
                            base+6, 0));
                        if ((rights&(mask*2)) != 0 && a[base] == side*R && a[base+1] == 0 && a[base+2] == 0
                            && a[base+3] == 0 && !attacked(base+3, -side) && !attacked(base+2, -side)) l.add(new Move(f,
                            base+2, 0));
                    }
                }
            }
        }
        return l;
    }
    public List<Move> legal() {
        List<Move> l = new ArrayList<>();
        for (Move m:pseudo()) {
            ChessGame g = copy();
            g.apply(m);
            if (!g.inCheck(side)) l.add(m);
        }
        return l;
    }
    public boolean play(Move m) {
        if (!legal().contains(m) || terminal(status())) return false;
        apply(m);
        return true;
    }
    private void clearRook(int i) {
        if (i == 63) rights&=~1;
        if (i == 56) rights&=~2;
        if (i == 7) rights&=~4;
        if (i == 0) rights&=~8;
    }
    private void apply(Move m) {
        int v = a[m.from], p = Math.abs(v), captured = a[m.to];
        if (p == P && m.to == ep && captured == 0 && m.from%8 != m.to%8) {
            captured = a[m.to+side*8];
            a[m.to+side*8] = 0;
        }
        a[m.from] = 0;
        a[m.to] = m.promotion == 0 ? v:side*m.promotion;
        if (p == K) {
            rights&=side == 1 ? ~3:~12;
            if (Math.abs(m.to-m.from) == 2) {
                int r = m.to>m.from ? m.from+3:m.from-4;
                int t = m.to>m.from ? m.from+1:m.from-1;
                a[t] = a[r];
                a[r] = 0;
            }
        }
        if (p == R) clearRook(m.from);
        if (Math.abs(captured) == R) clearRook(m.to);
        ep = p == P && Math.abs(m.to-m.from) == 16 ?(m.from+m.to)/2:-1;
        half = p == P || captured != 0 ? 0:half+1;
        if (side == -1) full++;
        side = -side;
    }
    public Status status() {
        List<Move> l = legal();
        boolean check = inCheck(side);
        if (l.isEmpty()) return check ?(side == 1 ? Status.BLACK_WINS:Status.WHITE_WINS):Status.STALEMATE;
        if (insufficient()) return Status.DRAW_MATERIAL;
        if (half >= 100) return Status.DRAW_FIFTY;
        return check ? Status.CHECK:Status.PLAYING;
    }
    public static boolean terminal(Status s) {
        return s != Status.PLAYING && s != Status.CHECK;
    }
    private boolean insufficient() {
        int minors = 0, bishops = 0, color = -1;
        for (int i = 0; i<64; i++) {
            int p = Math.abs(a[i]);
            if (p == 0 || p == K) continue;
            if (p != N && p != B) return false;
            minors++;
            if (p == B) {
                bishops++;
                int c =(i/8+i%8)%2;
                if (color<0) color = c;
                else if (color != c) color = 2;
            }
        }
        return minors <= 1 || minors == bishops && color != 2;
    }
    public long perft(int depth) {
        if (depth == 0) return 1;
        long n = 0;
        for (Move m:legal()) {
            ChessGame g = copy();
            g.apply(m);
            n += g.perft(depth-1);
        }
        return n;
    }
    private static final int[] VALUE = {
        0, 100, 320, 330, 500, 900, 0
    };
    private int evaluate() {
        int n = 0;
        for (int i = 0; i<64; i++) {
            int v = a[i];
            if (v == 0) continue;
            int p = Math.abs(v), sign = v>0 ? 1:-1;
            int center = 14-Math.abs(2*(i%8)-7)-Math.abs(2*(i/8)-7);
            n += sign*(VALUE[p]+(p == N || p == B ? center*3:p == P ? center:0));
        }
        return n*side;
    }
    private List<Move> ordered() {
        List<Move> l = legal();
        Collections.sort(l, new Comparator<Move>() {
            public int compare(Move x, Move y) {
                return Integer.compare(priority(y), priority(x));
            }
        });
        return l;
    }
    private int priority(Move m) {
        return 10*VALUE[Math.abs(a[m.to])]-VALUE[Math.abs(a[m.from])]+VALUE[m.promotion]*10+(Math.abs(a[m.from]) == P
            && m.to == ep ? 1000:0);
    }
    private int search(int d, int alpha, int beta, int ply) {
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
        List<Move> l = ordered();
        if (l.isEmpty()) return inCheck(side) ? -100000+ply:0;
        if (insufficient() || half >= 100) return 0;
        if (d == 0) return evaluate();
        int best = -1000000;
        for (Move m:l) {
            ChessGame g = copy();
            g.apply(m);
            int v = -g.search(d-1, -beta, -alpha, ply+1);
            best = Math.max(best, v);
            alpha = Math.max(alpha, v);
            if (alpha >= beta) break;
        }
        return best;
    }
    public Move bestMove(int depth) {
        if (depth<1 || depth>3) throw new IllegalArgumentException("depth 1-3");
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
        if (terminal(status())) return null;
        Move best = null;
        int score = -1000000;
        for (Move m:ordered()) {
            ChessGame g = copy();
            g.apply(m);
            int v = -g.search(depth-1, -1000000, -score, 1);
            if (v>score) {
                score = v;
                best = m;
            }
        }
        return best;
    }
}
