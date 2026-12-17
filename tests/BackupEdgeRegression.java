package com.renzy.arcade;
import java.io.*;
import java.util.*;

public final class BackupEdgeRegression {
    static int checks;
    interface Attempt {
        void run() throws Exception;
    }
    static void check(boolean b, String name) {
        if (!b)throw new AssertionError(name);
        checks++;
    }
    static void reject(Attempt a, String name)throws Exception {
        try {
            a.run();
        }catch (IOException expected) {
            checks++;
            return;
        }
        throw new AssertionError("Accepted: "+name);
    }
    static final class Provider implements PortableBackup.DocumentIO, PortableBackup.Wait {
        final String fault;
        byte[] stored = new byte[0];
        int opens, reads, writes, closes, waits;
        long waited;
        Provider(String fault) {
            this.fault = fault;
        }
        public OutputStream openWrite(String mode)throws IOException {
            opens++;
            if(fault.equals("readonly"))throw new SecurityException("read only");
            if(fault.equals("fallback")&&!mode.equals("w"))throw new IOException("unsupported mode");
            return new OutputStream(){ final ByteArrayOutputStream b=new ByteArrayOutputStream();
                public void write(int v)throws IOException {
                    b.write(v);
                }
                public void write(byte[] data,int off,int len)throws IOException {
                    writes++;
                    if (fault.equals("diskfull") || fault.equals("midway")) {
                        b.write(data, off, len/2);
                        throw new IOException(fault);
                    }
                    b.write(data,off,fault.equals("truncated")?len/2:len);
                }
                public void flush()throws IOException {
                    if (fault.equals("flush"))throw new IOException("flush failed");
                }
                public void close()throws IOException {
                    closes++;
                    stored = b.toByteArray();
                    if (fault.equals("trailing"))stored = Arrays.copyOf(stored, stored.length+1);
                    if (fault.equals("close"))throw new IOException("close failed");
                }
            };
        }
        public InputStream openRead()throws IOException {
            reads++;
            if(fault.equals("unreadable"))throw new IOException("read failed");
            if(fault.equals("nullread"))return null;
            if(fault.equals("delayed")&&reads<3)return new ByteArrayInputStream(new byte[0]);
            if(fault.equals("delayederror")&&reads<3)throw new IOException("not visible yet");
            if (fault.equals("midread"))return new InputStream() {
                public int read()throws IOException {
                    throw new IOException("read interrupted");
                }
            };
            return new ByteArrayInputStream(stored);
        }
        public void pause(long ms) {
            waits++;
            waited += ms;
        }
    }
    static void provider(byte[] bytes)throws Exception {
        for(String fault:new String[]{"normal","fallback","delayed","delayederror"}) {
            Provider p = new Provider(fault);
            PortableBackup.writeVerified(p, bytes, p);
            check(Arrays.equals(bytes, p.stored), fault+" bytes");
            check(p.writes == 1, fault+" only one write");
            check(p.closes == 1, fault+" closed");
            check(p.reads == (fault.startsWith("delayed")?3:1), fault+" reads");
            check(p.opens == (fault.equals("fallback")?3:1), fault+" open attempts");
            check(p.waited==(fault.startsWith("delayed")?500:0),fault+" bounded wait");
        }
        for(String fault:new String[]{"readonly","diskfull","midway","flush","close","truncated","trailing","unreadable",
                "nullread","midread"}) {
            Provider p = new Provider(fault);
            reject(()->PortableBackup.writeVerified(p, bytes, p), fault);
            check(p.writes==(fault.equals("readonly")?0:1),fault+" no rewrite");
            boolean readFailure=Arrays.asList("truncated","trailing","unreadable","nullread","midread").contains(fault);
            check(p.reads==(readFailure?4:0),fault+" read count");
            check(p.waited==(readFailure?1250:0),fault+" retry budget");
            check(p.closes==(fault.equals("readonly")?0:1),fault+" stream closed");
        }
        System.out.println("Provider simulations: "+checks+" assertions passed");
    }
    static boolean same(String key,Object a,Object b)throws Exception {
        // Portable encodings exclude runtime RNG internals, unlike serialized Java snapshots.
        if(PortableSessions.supported(key))return Arrays.equals(PortableSessions.encode(Collections.singletonMap(key,a)),
                PortableSessions.encode(Collections.singletonMap(key,b)));
        return Objects.equals(a,b);
    }
    static void apply(Map<String, Object> current, PortableBackup.Result result)throws Exception {
        current.putAll(PortableBackup.restoreUpdates(result));
    }
    public static void main(String[] args)throws Exception {
        Map<String, Object> full = new TreeMap<>();
        full.put("xp", 123L);
        full.put("moves", 0L);
        full.put("chess_wins", 4L);
        full.put("game_sounds", false);
        BackupRegression.mainSlots(full);
        byte[] bytes = PortableBackup.prepare(full, 123, null).bytes;
        provider(bytes);
        int base = checks;
        Map<String,Object> expected=PortableBackup.decode(bytes,null,null).values;
        for(String k:new String[]{"session_v1_tictactoe_0","session_v1_connect4_1","session_v1_mine_2",
                "session_v1_sudoku_0","session_v1_tower_0","session_v1_rhythm_0","session_v1_solitaire_1","2048",
                "2048_attack","chess_fen"}) {
            Map<String, Object> damaged = new TreeMap<>(full);
            damaged.put(k, "corrupt");
            Map<String, Object> before = new TreeMap<>(damaged);
            PortableBackup.Export partial=PortableBackup.prepare(damaged,123,null);
            check(partial.omitted.equals(Collections.singletonList(k)),k+" omission");
            Map<String,Object> decoded=PortableBackup.decode(partial.bytes,null,null).values;
            check(!decoded.containsKey(k), k+" excluded");
            check(damaged.equals(before), k+" source unchanged");
            for(String other:full.keySet())if(!other.equals(k)&&!(k.equals("chess_fen")
                    &&other.startsWith("chess_history")))check(decoded.containsKey(other) && same(other,
                    decoded.get(other),expected.get(other)),k+" unaffected "+other);
            Map<String, Object> current = new TreeMap<>(full);
            Object prior = current.get(k);
            apply(current, PortableBackup.decode(partial.bytes, null, null));
            check(Objects.equals(current.get(k), prior), k+" preserved on merge");
        }
        System.out.println("Single corrupt save isolation: "+(checks-base)
                +" assertions passed (10 game/mode representatives, no Geometry runtime)");
        base = checks;
        Map<String, Object> zero = new TreeMap<>();
        zero.put("xp", 0L);
        zero.put("moves", 0L);
        zero.put("started", 0L);
        zero.put("chess_wins", 0L);
        zero.put("game_history_v1", new GameHistory().encode());
        zero.put(DailyChallenges.KEY, DailyChallenges.empty(100).encode());
        zero.put("game_sounds", true);
        zero.put("chess_board_theme", 2);
        zero.put("puzzle_tile_theme_054", 4);
        Map<String, Object> current = new TreeMap<>(full);
        current.put("xp", 999L);
        Map<String, Object> before = new TreeMap<>(current);
        reject(()->apply(current, PortableBackup.decode(BackupRegression.plain(zero), null, null)),
                "default-only import");
        check(current.equals(before), "default-only unchanged");
        reject(()->PortableBackup.prepare(zero, 123, null), "default-only export");
        System.out.println("Default-only state: "+(checks-base)+" assertions passed");
        base = checks;
        current.put("moves", 111L);
        current.put("chess_wins", 10L);
        current.put("game_sounds", true);
        current.put("sudoku_wins", 9L);
        current.put("unknown_key", "unchanged");
        apply(current, PortableBackup.decode(bytes, null, null));
        check(current.get("xp").equals(123L), "older backup wins");
        check(current.get("moves").equals(0L), "explicit zero wins");
        check(current.get("chess_wins").equals(4L), "included wins");
        check(current.get("game_sounds").equals(false), "explicit false wins");
        check(current.get("sudoku_wins").equals(9L), "missing preserved");
        check(current.get("unknown_key").equals("unchanged"), "unknown untouched");
        Map<String, Object> partial = new TreeMap<>();
        partial.put("xp", 5L);
        Object session = current.get("session_v1_tictactoe_0");
        apply(current, PortableBackup.decode(PortableBackup.prepare(partial, 123, null).bytes, null, null));
        check(current.get("xp").equals(5L), "partial included wins");
        check(current.get("chess_wins").equals(4L), "partial missing wins preserved");
        check(current.get("session_v1_tictactoe_0").equals(session), "partial missing session preserved");
        // Cross-device board restores reconstruct companion metadata as a coherent group.
        Map<String, Object> puzzleOnly = new TreeMap<>();
        puzzleOnly.put("2048", full.get("2048"));
        current.put("2048_flags", 7);
        current.put("2048_records", 3);
        apply(current,PortableBackup.decode(PortableBackup.prepare(puzzleOnly,123,null).bytes,null,null));
        check(current.get("2048_flags").equals(0), "puzzle companion flags rebuilt");
        check(current.get("2048_records").equals(0), "puzzle companion records rebuilt");
        javax.crypto.SecretKey local=new javax.crypto.spec.SecretKeySpec(new byte[32],"HmacSHA256");
        byte[] authenticated = PortableBackup.prepare(partial, 123, local).bytes;
        current.put("xp", 888L);
        apply(current, PortableBackup.decode(authenticated, local, null));
        check(current.get("xp").equals(5L), "authenticated included wins");
        check(current.get("chess_wins").equals(4L), "authenticated missing preserved");
        System.out.println("Merge precedence: "+(checks-base)+" assertions passed");
        System.out.println("PASS "+checks+" edge assertions");
    }
}
