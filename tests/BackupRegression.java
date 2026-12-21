package com.renzy.arcade;
import java.io.*;
import java.util.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
public class BackupRegression {
    static int checks;
    interface Action {
        void run() throws Exception;
    }
    static void check(boolean b, String reason) {
        if (!b)throw new AssertionError(reason);
        checks++;
    }
    static void reject(Action action, String reason)throws Exception {
        try {
            action.run();
            throw new AssertionError("Accepted "+reason);
        }catch (IOException|GeneralSecurityException expected) {
            checks++;
        }
    }
    static byte[] plain(Map<String,?> map)throws Exception{
        byte[] old=ProgressBackup.encode(map,123,null), portable=PortableSessions.encode(map);
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(b);
        o.writeInt(PortableBackup.MAGIC);
        o.writeInt(0x52503231);
        o.writeInt(old.length);
        o.write(old);
        o.writeInt(portable.length);
        o.write(portable);
        o.flush();
        o.write(MessageDigest.getInstance("SHA-256").digest(b.toByteArray()));
        o.flush();
        return b.toByteArray();
    }
    static byte[] encrypted(Map<String,?> map,char[] pass)throws Exception{
        byte[] raw=plain(map), salt=new byte[16], iv=new byte[12];
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        DataOutputStream o = new DataOutputStream(b);
        o.writeInt(PortableBackup.LEGACY_ENCRYPTED);
        o.writeInt(PortableBackup.ROUNDS);
        o.write(salt);
        o.write(iv);
        o.flush();
        PBEKeySpec spec = new PBEKeySpec(pass, salt, PortableBackup.ROUNDS, 256);
        byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        spec.clearPassword();
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
        cipher.updateAAD(b.toByteArray());
        o.write(cipher.doFinal(Arrays.copyOfRange(raw, 4, raw.length-32)));
        o.flush();
        return b.toByteArray();
    }
    static void slot(Map<String, Object> m, String k, SessionSnapshot s)throws Exception {
        m.put("session_v1_"+k, Base64.getEncoder().encodeToString(s.encode()));
    }
    static void mainSlots(Map<String,Object> m)throws Exception{
        for (int i = 0; i<4; i++) {
            slot(m, "tictactoe_"+i, new SessionSnapshot(new BoardGame(false), 0));
            slot(m, "connect4_"+i, new SessionSnapshot(new BoardGame(true), 0));
        }
        for (int i = 4; i <= 5; i++) {
            BoardGame game = new BoardGame(true);
            game.play(3);
            slot(m, "connect4_"+i, new SessionSnapshot(game, 0, 3));
        }
        for(int i=0;i<3;i++){
            slot(m,"mine_"+i,new SessionSnapshot(new MinesweeperGame(i,new Random(10+i)),0,0));
            slot(m,"sudoku_"+i,new SessionSnapshot(new SudokuGame(i,new Random(10+i)),0,-1,0));
            slot(m,"tower_"+i,new SessionSnapshot(new TowerGame(i),0,0,0,1,-1,-1));
            for (int j = 0; j<2; j++) {
                slot(m, "rhythm_"+(i*2+j), new SessionSnapshot(new RhythmGame(i, j == 1), 0, 0));
            }
        }
        for(int i:new int[]{1,3})slot(m,"solitaire_"+i,new SessionSnapshot(new SolitaireGame(i,new Random(21)),0,0));
        for(String k:new String[]{"2048","2048_attack"})m.put(k,new Game2048(new Random(8)).encode());
        m.put("chess_fen", new ChessGame().encode());
        m.put("chess_history_053", "");
    }
    public static void main(String[] args)throws Exception{
        Map<String, Object> empty = new TreeMap<>();
        Map<String, Object> zero = new TreeMap<>();
        zero.put("xp", 0L);
        zero.put("best", 0L);
        zero.put("chess_board_theme", 2);
        zero.put("game_sounds", true);
        zero.put("game_history_v1", new GameHistory().encode());
        zero.put(DailyChallenges.KEY, DailyChallenges.empty(100).encode());
        for(Map<String,Object> m:Arrays.asList(empty,zero)){
            check(!ProgressBackup.hasProgress(m),"empty detection");
            reject(()->PortableBackup.decode(ProgressBackup.encode(m,1,null),null,null),"RAB1 no progress");
            reject(()->PortableBackup.decode(plain(m),null,null),"RAB3 no progress");
            reject(()->PortableBackup.prepare(m,1,null),"blank export");
        }
        for(byte[] bad:new byte[][]{new byte[0],new byte[1],new byte[80],"   ".getBytes("UTF-8"),
                "RAB3".getBytes("UTF-8")})reject(()->PortableBackup.decode(bad,null,null),"blank or truncated");
        Map<String, Object> progress = new TreeMap<>();
        progress.put("xp", 12345L);
        progress.put("moves", 60L);
        progress.put("board_flags", 131072);
        progress.put("game_sounds", false);
        SecretKey key=new SecretKeySpec(new byte[32],"HmacSHA256");
        PortableBackup.Export good=PortableBackup.prepare(progress,123,key);
        check(good.omitted.isEmpty(), "valid export omissions");
        check(PortableBackup.decode(good.bytes, key, null).values.equals(progress), "local exact");
        check(PortableBackup.decode(good.bytes, null, null).values.equals(progress), "cross-device exact");
        check(PortableBackup.decode(ProgressBackup.encode(progress,123,null),null,null).values.equals(progress),
                "legacy RAB1");
        byte[] corrupted = good.bytes.clone();
        corrupted[20]^=1;
        reject(()->PortableBackup.decode(corrupted, null, null), "checksum");
        Map<String, Object> broken = new TreeMap<>(progress);
        broken.put("session_v1_tictactoe_0", "not a save");
        broken.put("chess_fen", "invalid");
        broken.put("chess_history_053", "bad");
        broken.put("tile", -1);
        broken.put("game_history_v1", "bad");
        Map<String, Object> before = new TreeMap<>(broken);
        PortableBackup.Export partial=PortableBackup.prepare(broken,123,null);
        check(partial.omitted.equals(Arrays.asList("chess_fen","game_history_v1","session_v1_tictactoe_0","tile")),
                "omission report: "+partial.omitted);
        check(PortableBackup.decode(partial.bytes, null, null).values.equals(progress), "recover valid fields");
        check(broken.equals(before), "source untouched");
        Map<String, Object> noValid = new TreeMap<>();
        noValid.put("session_v1_tictactoe_0", "broken");
        reject(()->PortableBackup.prepare(noValid, 1, null), "nothing valid after filtering");
        Map<String, Object> all = new TreeMap<>(progress);
        mainSlots(all);
        // Real game-state codecs for 30 non-Geometry slots (JBox2D is unavailable here).
        for(Map.Entry<String,Object> e:all.entrySet())if(e.getKey().startsWith("session_v1_")){
            Map<String, Object> one = Collections.singletonMap(e.getKey(), e.getValue());
            PortableBackup.Export x = PortableBackup.prepare(one, 123, null);
            check(x.omitted.isEmpty(), "valid slot omitted: "+e.getKey());
            check(PortableBackup.decode(x.bytes, null, null).values.containsKey(e.getKey()),
                    "slot missing: "+e.getKey());
        }
        PortableBackup.Export full = PortableBackup.prepare(all, 123, key);
        check(full.omitted.isEmpty(), "full omissions: "+full.omitted);
        PortableBackup.Result r = PortableBackup.decode(full.bytes, null, null);
        check(r.restoredSlots == 30, "slot count "+r.restoredSlots);
        for (String k:all.keySet())check(r.values.containsKey(k), "missing "+k);
        char[] pass="testing-only-password".toCharArray();
        byte[] rab2 = encrypted(progress, pass);
        check(PortableBackup.needsPassphrase(rab2), "legacy password detection");
        check(PortableBackup.decode(rab2, null, pass).values.equals(progress), "legacy RAB2");
        byte[] empty2 = encrypted(zero, pass);
        reject(()->PortableBackup.decode(empty2, null, pass), "legacy RAB2 blank");
        Map<String, Object> prior = new TreeMap<>(all);
        prior.put("xp", 99999L);
        Map<String, Object> merged = new TreeMap<>(prior);
        merged.putAll(PortableBackup.decode(partial.bytes, null, null).values);
        check(merged.get("xp").equals(12345L), "included fields restored");
        check(merged.get("session_v1_tictactoe_0").equals(prior.get("session_v1_tictactoe_0")),
                "missing session preserved");
        check(merged.keySet().equals(prior.keySet()), "missing fields preserved");
        Map<String, Object> orphan = new TreeMap<>(progress);
        orphan.put("chess_from", 12);
        orphan.put("2048_flags", 1);
        check(PortableBackup.decode(ProgressBackup.encode(orphan, 123, key), key, null).values.equals(progress),
                "orphan session metadata excluded");
        // Legacy authenticated and unauthenticated empty snapshots must both fail.
        reject(()->PortableBackup.decode(ProgressBackup.encode(zero,123,key),key,null),"authenticated blank");
        // A broken key cannot prevent export of portable progress.
        SecretKey invalidKey = new SecretKey() {
            public String getAlgorithm() {
                return "HmacSHA256";
            }
            public String getFormat() {
                return null;
            }
            public byte[] getEncoded() {
                return null;
            }
        };
        PortableBackup.Export fallback = PortableBackup.prepare(progress, 123, invalidKey);
        check(PortableBackup.decode(fallback.bytes, null, null).values.equals(progress), "key fallback");
        System.out.println("PASS "+checks
                +" assertions; 30 non-Geometry save slots round-tripped; JBox2D stub compile only.");
    }
}
