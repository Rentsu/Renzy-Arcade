package com.renzy.arcade;

import java.io.*;
import java.util.*;

/** Bounded primitive codecs. Foreign object streams are never opened. */
final class CompletePortableStates {
    private static final int MAX_MOVES=1000000;
    private static final long MAX_CLOCK=365L*86400000;
    private static void need(boolean b) throws IOException {
        if (!b) throw new IOException("Invalid game state");
    }
    private static int range(int n, int low, int high) throws IOException {
        need(n >= low && n <= high);
        return n;
    }
    private static float finite(float f, float low, float high) throws IOException {
        need(!Float.isNaN(f) && !Float.isInfinite(f) && f >= low && f <= high);
        return f;
    }
    private static boolean bool(DataInputStream in) throws IOException {
        return range(in.readUnsignedByte(), 0, 1) == 1;
    }
    private static int mode(String k) {
        return k.charAt(k.length()-1)-'0';
    }
    static void write(String k, SessionSnapshot s, DataOutputStream out) throws IOException {
        if(k.contains("_solitaire_")) {
            need(s.game instanceof SolitaireGame && s.extra.length==1 && s.extra[0]==0);
            SolitaireGame g = (SolitaireGame)s.game;
            need(g.draw == mode(k));
            writeDeal(out, new SolitaireGame.State(g));
            out.writeInt(g.history.size());
            for(SolitaireGame.State state:g.history) writeDeal(out,state);
        } else if(k.contains("_rush_")) {
            need(s.game instanceof GeometryGame.Snapshot && s.extra.length==1);
            GeometryGame.Snapshot g = (GeometryGame.Snapshot)s.game;
            need(g.level == mode(k)/2 && g.practice == (mode(k)%2 == 1));
            out.writeInt(s.extra[0]);
            out.writeInt(g.mode);
            out.writeInt(g.state);
            out.writeInt(g.attempts);
            out.writeInt(g.jumps);
            out.writeInt(g.beatNumber);
            out.writeInt(g.checkpointMode);
            out.writeFloat(g.x);
            out.writeFloat(g.y);
            out.writeFloat(g.vx);
            out.writeFloat(g.vy);
            out.writeFloat(g.checkpoint);
            out.writeFloat(g.rotation);
            out.writeInt(g.used.length);
            for (boolean b:g.used)out.writeBoolean(b);
        } else {
            need(k.contains("_tower_") && s.game instanceof TowerGame && s.extra.length==5);
            TowerGame g = (TowerGame)s.game;
            need(g.map == mode(k) && !g.finished && !g.won);
            for(int x:s.extra)out.writeInt(x);
            out.writeInt(g.energy);
            out.writeInt(g.integrity);
            out.writeInt(g.wave);
            out.writeInt(g.cleared);
            out.writeInt(g.score);
            out.writeInt(g.converted);
            out.writeBoolean(g.active);
            out.writeInt(g.spawned);
            out.writeInt(g.quota);
            out.writeFloat(g.until);
            out.writeInt(g.towers.size());
            for (TowerGame.Tower t:g.towers) {
                out.writeInt(t.x);
                out.writeInt(t.y);
                out.writeInt(t.type);
                out.writeInt(t.level);
                out.writeInt(t.invested);
                out.writeFloat(t.cooldown);
            }
            out.writeInt(g.orbs.size());
            for (TowerGame.Orb o:g.orbs) {
                out.writeInt(o.type);
                out.writeFloat(o.max);
                out.writeFloat(o.hp);
                out.writeFloat(o.dist);
                out.writeFloat(o.slow);
            }
            // Transient attack-beam visuals are reconstructed naturally on the next tick.
        }
    }
    static SessionSnapshot read(String k,long elapsed,DataInputStream in) throws IOException {
        if(k.contains("_solitaire_")) {
            SolitaireGame g = readDeal(in, mode(k));
            int count = range(in.readInt(), 0, 200);
            need(count == Math.min(g.moves, 200));
            int previous = g.moves;
            for (int i = 0; i<count; i++) {
                SolitaireGame undo = readDeal(in, g.draw);
                need(undo.moves == --previous);
                g.history.addLast(new SolitaireGame.State(undo));
            }
            return new SessionSnapshot(g,elapsed,0);
        }
        if(k.contains("_rush_")) {
            need(elapsed <= 3000);
            int record = range(in.readInt(), 0, 1);
            GeometryGame.Snapshot s = new GeometryGame.Snapshot();
            s.level = mode(k)/2;
            s.practice = mode(k)%2 == 1;
            GeometryGame g = new GeometryGame(s.level, s.practice);
            s.mode = range(in.readInt(), 0, 2);
            s.state = range(in.readInt(), 0, 1);
            s.attempts = range(in.readInt(), 1, MAX_MOVES);
            s.jumps = range(in.readInt(), 0, MAX_MOVES);
            s.beatNumber = range(in.readInt(), -1, 56);
            s.checkpointMode = range(in.readInt(), 0, 2);
            s.x = finite(in.readFloat(), 0, (g.length()+GeometryGame.SIZE)/GeometryGame.UNIT);
            s.y = finite(in.readFloat(), 0, (GeometryGame.CEILING+2f)/GeometryGame.UNIT);
            s.vx = finite(in.readFloat(), -1, 10);
            s.vy = finite(in.readFloat(), -40, 40);
            s.checkpoint = finite(in.readFloat(), 0, g.length());
            s.rotation = finite(in.readFloat(), -360, 360);
            need(s.x*GeometryGame.UNIT-GeometryGame.SIZE/2f<g.length() && s.checkpoint<=s.x*GeometryGame.UNIT+1
                    && (s.practice || (s.checkpoint==0 && s.checkpointMode==0)));
            int n = in.readInt();
            need(n == g.items().size());
            s.used = new boolean[n];
            int lastMode = 0;
            for (int i = 0; i<n; i++) {
                s.used[i] = bool(in);
                GeometryGame.Item item = g.items().get(i);
                if (s.used[i] && item.kind == GeometryGame.PORTAL) {
                    need(item.x <= s.x*GeometryGame.UNIT+5);
                    lastMode = item.target.ordinal();
                }
            }
            need(s.mode == lastMode);
            if (s.state == 1)need(elapsed == 0);
            return new SessionSnapshot(s,elapsed,record);
        }
        need(k.contains("_tower_") && elapsed == 0);
        TowerGame g = new TowerGame(mode(k));
        int rewarded = range(in.readInt(), 0, 11), type = range(in.readInt(), 0, 2), rate = range(in.readInt(), 1, 3),
                sx = range(in.readInt(), -1, TowerGame.COLS-1), sy = range(in.readInt(), -1, TowerGame.ROWS-1);
        need((sx == -1) == (sy == -1));
        g.energy = range(in.readInt(), 0, 100000);
        g.integrity = range(in.readInt(), 1, 20);
        g.wave = range(in.readInt(), 0, 12);
        g.cleared = range(in.readInt(), 0, 11);
        g.score = range(in.readInt(), 0, 1000000);
        g.converted = range(in.readInt(), 0, 240);
        g.active = bool(in);
        g.spawned = range(in.readInt(), 0, 31);
        g.quota = range(in.readInt(), 0, 31);
        g.until = finite(in.readFloat(), -10000, 1);
        need(g.wave==g.cleared+(g.active?1:0) && rewarded<=g.cleared && g.quota==(g.wave==0?0:7+2*g.wave)
                && g.spawned<=g.quota && (g.active||g.spawned==g.quota));
        int towerCount=range(in.readInt(),0,TowerGame.COLS*TowerGame.ROWS);
        for (int i = 0; i<towerCount; i++) {
            int x = range(in.readInt(), 0, TowerGame.COLS-1), y = range(in.readInt(), 0, TowerGame.ROWS-1),
                    t = range(in.readInt(), 0, 2);
            need(!g.route(x, y) && g.at(x, y) == null);
            TowerGame.Tower tower = new TowerGame.Tower(x, y, t);
            int l = range(in.readInt(), 1, 3);
            while (tower.level<l) {
                tower.invested += tower.upgradeCost();
                tower.level++;
            }
            need(in.readInt() == tower.invested);
            tower.cooldown = finite(in.readFloat(), 0, 1.05f);
            g.towers.add(tower);
        }
        int orbCount = range(in.readInt(), 0, g.spawned);
        need(g.active || orbCount == 0);
        int prior = g.cleared*(g.cleared+1)+7*g.cleared;
        need(g.converted <= prior+(g.active?g.spawned:0)-orbCount);
        for (int i = 0; i<orbCount; i++) {
            int t = range(in.readInt(), 0, 3);
            float max = (26+g.wave*9+g.wave*g.wave*.65f)*(1+g.map*.10f)*(t == 3?5:t == 2?2.15f:t == 1?.75f:1);
            need(Float.compare(in.readFloat(), max) == 0);
            TowerGame.Orb o = new TowerGame.Orb(t, max);
            o.hp = finite(in.readFloat(), Float.MIN_VALUE, max);
            o.dist = finite(in.readFloat(), 0, g.length);
            need(o.dist<g.length);
            o.slow = finite(in.readFloat(), 0, 1.65f);
            g.orbs.add(o);
        }
        return new SessionSnapshot(g,0,rewarded,type,rate,sx,sy);
    }
    private static void writeDeal(DataOutputStream out,SolitaireGame.State state) throws IOException {
        out.writeInt(state.moves);
        for (int n:state.hidden)out.writeByte(n);
        for (List<Integer> pile:state.cards) {
            out.writeByte(pile.size());
            for (int c:pile)out.writeByte(c);
        }
    }
    private static SolitaireGame readDeal(DataInputStream in,int draw) throws IOException {
        SolitaireGame g = new SolitaireGame(draw, new Random(0));
        g.moves = range(in.readInt(), 0, MAX_MOVES);
        for(int i=0;i<7;i++)g.hidden[i]=range(in.readUnsignedByte(),0,i);
        long seen=0;
        for (int p = 0; p<13; p++) {
            List<Integer> pile = g.pile(p);
            pile.clear();
            int n = range(in.readUnsignedByte(), 0, 52);
            if (p<7)need(g.hidden[p] <= Math.max(0, n-1));
            if (p >= 7 && p<11)need(n <= 13);
            for (int i = 0; i<n; i++) {
                int c = range(in.readUnsignedByte(), 0, 51);
                need((seen&(1L<<c)) == 0);
                seen|=1L<<c;
                if(p<7&&i>g.hidden[p])need(SolitaireGame.tableauAccepts(pile.get(i-1),c));
                if (p >= 7 && p<11)need(SolitaireGame.foundationAccepts(i == 0?-1:pile.get(i-1), c, p-7));
                pile.add(c);
                }
        }
        need(seen == (1L<<52)-1 && !g.won());
        return g;
    }
    /** Chess uses the existing typed preferences, verified by replay from the initial board. */
    static Map<String,Object> chess(Map<String,Object> source) throws IOException {
        Map<String, Object> out = new TreeMap<String, Object>();
        if (!source.containsKey("chess_fen"))return out;
        try {
            String fen = (String)source.get("chess_fen"), history = (String)source.get("chess_history_053");
            need(history != null && history.length() <= 65536);
            ChessGame g = new ChessGame();
            ChessMatchDisplay display = new ChessMatchDisplay();
            int from = -1, to = -1;
            StringBuilder canonical = new StringBuilder();
            String[] entries = history.isEmpty()?new String[0]:history.split(" {3,}", -1);
            need(entries.length <= 4096);
            for (String entry:entries) {
                String u = entry.replaceFirst("^[0-9]+\\. +", "");
                need(u.matches("[a-h][1-8][a-h][1-8][qrbn]?"));
                from = ChessGame.square(u.substring(0, 2));
                to = ChessGame.square(u.substring(2, 4));
                ChessGame.Move m = new ChessGame.Move(from, to, u.length() == 5?" pnbrqk".indexOf(u.charAt(4)):0);
                int side = g.turn();
                ChessMotion motion = new ChessMotion(g.board(), m);
                need(g.play(m));
                display.capture(side, motion.captured);
                if (canonical.length()>0)canonical.append("   ");
                if (side == 1)canonical.append((g.pliesPlayed()+1)/2).append(". ");
                canonical.append(u);
            }
            need(g.encode().equals(fen)&&canonical.toString().equals(history));
            int depth = range((Integer)source.getOrDefault("chess_depth", 2), 1, 3),
                    elo = (Integer)source.getOrDefault("chess_elo", 0),
                    flags = range((Integer)source.getOrDefault("chess_match_flags", 0), 0, 4194303);
            need(elo == 0 || StockfishEngine.valid(elo));
            boolean ai = (Boolean)source.getOrDefault("chess_ai", true);
            need(ai || elo == 0);
            long white = (Long)source.getOrDefault("chess_white_ms_057", 0L),
                    black = (Long)source.getOrDefault("chess_black_ms_057", 0L);
            need(white >= 0 && white <= MAX_CLOCK && black >= 0 && black <= MAX_CLOCK);
            out.put("chess_fen", fen);
            out.put("chess_history_053", history);
            out.put("chess_ai", ai);
            out.put("chess_depth", depth);
            out.put("chess_elo", elo);
            out.put("chess_from", from);
            out.put("chess_to", to);
            out.put("chess_match_flags", flags);
            out.put("chess_counted", ChessGame.terminal(g.status()));
            out.put("chess_display_fen_057", fen);
            out.put("chess_captures_057", display.encode());
            out.put("chess_captures_complete_057", true);
            out.put("chess_white_ms_057", white);
            out.put("chess_black_ms_057", black);
            return out;
        } catch (RuntimeException ex) {
            throw new IOException("Invalid chess replay", ex);
        }
    }
    private CompletePortableStates(){}
}
