package com.renzy.arcade;

import java.io.*;
import java.util.*;

/** Explicit versioned session fields. External bytes are never sent to ObjectInputStream. */
final class PortableSessions {
    private static final int LEGACY_MAGIC=0x50533131, MAGIC=0x50533132;
    static final int MAX=262144, MAX_RECORD=32768;
    private static final long MAX_TIME=365L*24*60*60*1000;
    private static void require(boolean b) throws IOException {
        if (!b) throw new IOException("Invalid portable session");
    }
    private static int range(int x, int min, int max) throws IOException {
        require(x >= min && x <= max);
        return x;
    }
    private static boolean bool(DataInputStream in) throws IOException {
        return range(in.readUnsignedByte(), 0, 1) == 1;
    }
    private static int[] ints(DataInputStream in,int n,int low,int high) throws IOException {
        int[] a = new int[n];
        for (int i = 0; i<n; i++) a[i] = range(in.readInt(), low, high);
        return a;
    }
    private static void ints(DataOutputStream out, int[] a) throws IOException {
        for (int x:a) out.writeInt(x);
    }
    static boolean legacySupported(String k) {
        return k.matches("session_v1_(?:(?:connect4|tictactoe)_[0-3]|(?:mine|sudoku)_[0-2]|rhythm_[0-5])");
    }
    static boolean supported(String k) {
        return legacySupported(k) || k.matches("session_v1_(?:connect4_[45]|solitaire_[13]|rush_[0-5]|tower_[0-2])");
    }
    static boolean legacy(byte[] data) {
        return data.length >= 4 && data[0] == 0x50 && data[1] == 0x53 && data[2] == 0x31 && data[3] == 0x31;
    }
    private static int mode(String k) {
        return k.charAt(k.length()-1)-'0';
    }
    static byte[] encode(Map<String,?> source) throws IOException {
        Map<String,byte[]> records=new TreeMap<String,byte[]>();
        for(String k:source.keySet()) if(supported(k)) {
            Object value = source.get(k);
            require(value instanceof String);
            try {
                // Input is the app's private, locally generated preference, never an imported file.
                SessionSnapshot s=SessionSnapshot.decode(Base64.getDecoder().decode((String)value));
                byte[] raw = encodeOne(k, s);
                require(raw.length <= MAX_RECORD);
                decodeOne(k, raw);
                records.put(k, raw);
            } catch (ClassNotFoundException | RuntimeException e) {
                throw new IOException("Unreadable local session: "+k, e);
            }
        }
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(b);
        out.writeInt(MAGIC);
        out.writeInt(records.size());
        for (Map.Entry<String, byte[]> e:records.entrySet()) {
            out.writeUTF(e.getKey());
            out.writeInt(e.getValue().length);
            out.write(e.getValue());
        }
        out.flush();
        require(b.size() <= MAX);
        return b.toByteArray();
    }
    static Map<String,Object> decode(byte[] data) throws IOException {
        require(data.length <= MAX);
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        int version = in.readInt();
        require(version == MAGIC || version == LEGACY_MAGIC);
        int count = range(in.readInt(), 0, version == LEGACY_MAGIC?20:33);
        Map<String, Object> result = new TreeMap<String, Object>();
        for(int i=0;i<count;i++) {
            String k = in.readUTF();
            require((version == LEGACY_MAGIC?legacySupported(k):supported(k)) && !result.containsKey(k));
            int n = range(in.readInt(), 1, version == LEGACY_MAGIC?4096:MAX_RECORD);
            require(n <= in.available());
            byte[] raw = new byte[n];
            in.readFully(raw);
            SessionSnapshot safe = decodeOne(k, raw);
            // Only serialize objects constructed from validated primitive fields, not foreign objects.
            result.put(k,Base64.getEncoder().encodeToString(safe.encode()));
        }
        require(in.available() == 0);
        return result;
    }
    private static byte[] encodeOne(String k,SessionSnapshot s) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(b);
        out.writeLong(s.elapsed);
        if(k.contains("connect4") || k.contains("tictactoe")) {
            require(s.game instanceof BoardGame);
            BoardGame g = (BoardGame)s.game;
            require(g.connect==k.contains("connect4") && s.extra.length==g.moves);
            BoardGame replay = new BoardGame(g.connect);
            for (int x:s.extra) require(replay.play(x));
            require(replay.outcome()==0 && Arrays.equals(replay.cells,g.cells) && replay.turn==g.turn);
            out.writeInt(s.extra.length);
            ints(out, s.extra);
        } else if(k.contains("_mine_")) {
            require(s.game instanceof MinesweeperGame && s.extra.length == 1);
            MinesweeperGame g = (MinesweeperGame)s.game;
            require(g.size==MinesweeperGame.SIZES[mode(k)] && !g.won && !g.lost);
            out.writeBoolean(g.started);
            out.writeInt(g.moves);
            out.writeInt(s.extra[0]);
            for (int i = 0; i<g.open.length; i++) {
                out.writeBoolean(g.hiddenMark[i]);
                out.writeBoolean(g.open[i]);
                out.writeBoolean(g.flag[i]);
            }
        } else if(k.contains("_sudoku_")) {
            require(s.game instanceof SudokuGame && s.extra.length == 2);
            SudokuGame g = (SudokuGame)s.game;
            out.writeInt(g.moves);
            out.writeInt(g.hints);
            ints(out, s.extra);
            ints(out, g.given);
            ints(out, g.solution);
            ints(out, g.cells);
            ints(out, g.notes);
        } else if(!legacySupported(k)) {
            CompletePortableStates.write(k,s,out);
        } else {
            require(s.game instanceof RhythmGame && s.extra.length == 1);
            RhythmGame g = (RhythmGame)s.game;
            require(g.level==mode(k)/2 && g.practice==(mode(k)%2==1) && !g.finished && s.elapsed==g.time);
            out.writeInt(g.score);
            out.writeInt(g.combo);
            out.writeInt(g.bestCombo);
            out.writeInt(g.perfect);
            out.writeInt(g.good);
            out.writeInt(g.misses);
            out.writeInt(s.extra[0]);
            out.writeUTF(g.feedback);
            ints(out, g.states);
        }
        out.flush();
        return b.toByteArray();
    }
    private static SessionSnapshot decodeOne(String k,byte[] raw) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
        long elapsed = in.readLong();
        require(elapsed >= 0 && elapsed <= MAX_TIME);
        SessionSnapshot s;
        if(k.contains("connect4") || k.contains("tictactoe")) {
            BoardGame g = new BoardGame(k.contains("connect4"));
            require(elapsed == 0);
            int n = range(in.readInt(), 0, g.cells.length-1);
            int[] moves = ints(in, n, 0, g.connect?6:8);
            for (int x:moves) require(g.play(x));
            require(g.outcome() == 0);
            s = new SessionSnapshot(g, 0, moves);
        } else if(k.contains("_mine_")) {
            MinesweeperGame g = new MinesweeperGame(mode(k), new Random());
            g.started = bool(in);
            g.moves = range(in.readInt(), 0, 1000000);
            int flagMode = range(in.readInt(), 0, 1);
            int mines = 0;
            for (int i = 0; i<g.open.length; i++) {
                g.hiddenMark[i] = bool(in);
                g.open[i] = bool(in);
                g.flag[i] = bool(in);
                require(!(g.open[i] && (g.hiddenMark[i] || g.flag[i])));
                if (g.hiddenMark[i])mines++;
                if (g.open[i])g.revealed++;
                if (g.flag[i])g.flags++;
            }
            require(mines==(g.started?g.count:0) && g.flags<=g.count && g.revealed<g.open.length-g.count
                    && g.moves>=g.flags && (!g.started?g.revealed==0 && elapsed==0:g.revealed>0));
            for(int i=0;i<g.open.length;i++) for(int y=Math.max(0,i/g.size-1);y<=Math.min(g.size-1,
                    i/g.size+1);y++) for(int x=Math.max(0,i%g.size-1);x<=Math.min(g.size-1,
                    i%g.size+1);x++) if(y*g.size+x!=i && g.hiddenMark[y*g.size+x]) g.adjacent[i]++;
            s=new SessionSnapshot(g,elapsed,flagMode);
        } else if(k.contains("_sudoku_")) {
            int moves=range(in.readInt(),0,1000000), hints=range(in.readInt(),0,3), selected=range(in.readInt(),-1,80),
                    pencil=range(in.readInt(),0,1);
            int[] given = ints(in, 81, 0, 9), solution = ints(in, 81, 1, 9), cells = ints(in, 81, 0, 9),
                    notes = ints(in, 81, 0, 1022);
            int clues = 0;
            for (int i = 0; i<81; i++) {
                if (given[i] != 0) {
                    clues++;
                    require(given[i] == solution[i] && cells[i] == given[i]);
                }
                require((notes[i]&1) == 0 && (cells[i] == 0 || notes[i] == 0));
                for (int j = 0; j<i; j++) if (SudokuGame.peer(i, j)) require(solution[i] != solution[j]);
            }
            require(clues>=SudokuGame.CLUES[mode(k)] && clues<81 && !Arrays.equals(cells,solution) && moves>=3-hints);
            SudokuGame g = new SudokuGame(given, solution, cells, notes, moves, hints);
            s = new SessionSnapshot(g, elapsed, selected, pencil);
        } else if(!legacySupported(k)) {
            s=CompletePortableStates.read(k,elapsed,in);
        } else {
            RhythmGame g = new RhythmGame(mode(k)/2, mode(k)%2 == 1);
            int n = g.total();
            require(elapsed<g.duration());
            g.time = elapsed;
            g.score = range(in.readInt(), 0, n*100);
            g.combo = range(in.readInt(), 0, n);
            g.bestCombo = range(in.readInt(), g.combo, n);
            g.perfect = range(in.readInt(), 0, n);
            g.good = range(in.readInt(), 0, n);
            g.misses = range(in.readInt(), 0, n);
            int flags = range(in.readInt(), 0, 14336);
            require((flags&~14336) == 0);
            g.feedback = in.readUTF();
            require(Arrays.asList("Ready", "MISS", "EARLY / WRONG", "PERFECT", "GOOD").contains(g.feedback));
            int[] states = ints(in, n, 0, 2);
            int hits = 0, misses = 0;
            for (int i = 0; i<n; i++) {
                int st = states[i];
                if (st == RhythmGame.HIT) {
                    hits++;
                    require(g.times[i]-RhythmGame.GOOD <= elapsed);
                }
                if (st == RhythmGame.MISSED) {
                    misses++;
                    require(g.times[i]+RhythmGame.GOOD<elapsed);
                }
                if (st == RhythmGame.PENDING)require(g.times[i]+RhythmGame.GOOD >= elapsed);
                g.states[i] = st;
            }
            require(hits == g.perfect+g.good && misses == g.misses && g.score == 100*g.perfect+60*g.good
                    && g.bestCombo <= hits);
            s = new SessionSnapshot(g, elapsed, flags);
        }
        require(in.available() == 0);
        return s;
    }
    static Map<String,Object> puzzle(Map<String,Object> source) throws IOException {
        Map<String,Object> out=new TreeMap<String,Object>();
        for(String k:new String[]{"2048","2048_attack"}) if(source.containsKey(k)) {
            String text = (String)source.get(k);
            require(text.length() <= 512);
            Game2048 g = new Game2048(new Random());
            try {
                g.decode(text);
            } catch (RuntimeException e) {
                throw new IOException("Invalid 2048 save", e);
            }
            require(g.encode().equals(text));
            require(g.moves() <= 100000000L && g.score() <= 100000000000000000L);
            if(k.equals("2048_attack")) require(g.moves()<=50);
            out.put(k,g.encode());
            int records=source.containsKey(k+"_records")?(Integer)source.get(k+"_records"):0;
            int flags=source.containsKey(k+"_flags")?(Integer)source.get(k+"_flags"):0;
            require((records&~3) == 0 && (flags&~4194303) == 0);
            out.put(k+"_records", records);
            out.put(k+"_flags", flags);
            out.put(k+"_history_counted",
                    Boolean.TRUE.equals(source.get(k+"_history_counted")) || g.gameOver() || (k.equals("2048_attack")
                    && g.moves()>=50));
        }
        return out;
    }
    private PortableSessions() {}
}
