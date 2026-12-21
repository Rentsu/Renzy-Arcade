package com.renzy.arcade;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.SecretKey;

/** Typed, bounded backup format. No Java object deserialization in the importer. */
final class ProgressBackup {
    static final int MAX_FILE = 32 * 1024 * 1024;
    static final int MAX_STRING = 700000;
    private static final int MAGIC = 0x52414231; // RAB1
    private static final Map<String, Character> TYPES = new TreeMap<String, Character>();
    private static final Set<String> SESSIONS = new HashSet<String>();
    static {
        keys('L', false,
                "xp best moves started best_attack chess_finished chess_wins chess_losses chess_draws chess_streak chess_best_streak mine_finished mine_wins sudoku_wins solitaire_wins");
        keys('I', false,
                "tile chess_achievements rush_flags rhythm_flags tower_flags board_flags rush_clears rhythm_clears tower_clears rhythm_combo puzzle_tile_theme_054 chess_board_theme chess_piece_theme_054");
        keys('B', false, "game_sounds rush_sound rhythm_muted tower_sound_enabled milestone_dapithaya_seen");
        keys('S', false, "game_history_v1 "+DailyChallenges.KEY);
        for (String game : new String[]{"tictactoe", "connect4"}) {
            for (String suffix : new String[]{"finished", "wins", "draws", "losses"}) keys('L', false, game+"_"+suffix);
            for (int i=0;i<(game.equals("connect4") ? 6 : 4);i++) slot(game,i);
        }
        for (int i=0;i<3;i++) {
            keys('L', false,"mine_best_"+i+" sudoku_best_"+i);
            keys('I', false,"rush_best_"+i+" rhythm_best_"+i+" rhythm_acc_"+i+" tower_best_"+i+" tower_wave_"+i);
            slot("mine", i);
            slot("sudoku", i);
            slot("tower", i);
            for (int j = 0; j<2; j++) {
                slot("rush", 2*i+j);
                slot("rhythm", 2*i+j);
            }
        }
        for (int draw : new int[]{1, 3}) {
            keys('L', false, "solitaire_best_"+draw);
            slot("solitaire", draw);
        }
        for (String s : new String[]{"2048", "2048_attack"}) {
            keys('S', true, s);
            keys('I', true, s+"_records "+s+"_flags");
            keys('B', true, s+"_history_counted");
        }
        keys('S',true,"chess_fen chess_history_053 chess_display_fen_057 chess_captures_057");
        keys('B',true,"chess_ai chess_counted chess_captures_complete_057");
        keys('I',true,"chess_depth chess_elo chess_from chess_to chess_match_flags");
        keys('L',true,"chess_white_ms_057 chess_black_ms_057");
    }
    private static void keys(char type, boolean session, String names) {
        for (String k:names.split(" ")) {
            TYPES.put(k, type);
            if (session) SESSIONS.add(k);
        }
    }
    private static void slot(String game, int n) {
        keys('S', true, "session_v1_"+game+"_"+n);
    }
    static Set<String> knownKeys() {
        return Collections.unmodifiableSet(TYPES.keySet());
    }
    static boolean isSession(String k) {
        return SESSIONS.contains(k);
    }
    static void validate(String k,Object v) throws IOException {
        Character t=TYPES.get(k);
        if(t==null || !(t=='L' && v instanceof Long || t=='I' && v instanceof Integer || t=='B' && v instanceof Boolean
                || t=='S' && v instanceof String)) throw new IOException("Invalid field: "+k);
        if(v instanceof Long && (Long)v<0) throw new IOException("Negative counter");
        if(v instanceof Integer && (Integer)v<0 && !k.equals("chess_from")
                && !k.equals("chess_to")) throw new IOException("Negative record");
        if(v instanceof String && ((String)v).getBytes(StandardCharsets.UTF_8).length>MAX_STRING) throw new
                IOException("Oversized field");
        if(k.equals(DailyChallenges.KEY)) {
            try {
                DailyChallenges.decode((String)v);
            }
            catch (IllegalArgumentException e) {
                throw new IOException("Invalid daily challenges", e);
            }
        }
        if(k.equals("game_history_v1")
                && !GameHistory.decode((String)v).encode().equals(v)) throw new IOException("Invalid history");
    }
    /** A valid container with no player data must never be treated as a restore. */
    static boolean hasProgress(Map<String,?> source) {
        for(Map.Entry<String,?> e:source.entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            if(!TYPES.containsKey(k)) continue;
            if((k.startsWith("session_v1_") || k.equals("2048") || k.equals("2048_attack") || k.equals("chess_fen"))
                && v instanceof String && !((String)v).trim().isEmpty()) return true;
            if(isSession(k) || k.equals("puzzle_tile_theme_054") || k.equals("chess_board_theme")
                    || k.equals("chess_piece_theme_054")) continue;
            if(v instanceof Number && ((Number)v).longValue()>0) return true;
            if(k.equals("milestone_dapithaya_seen") && Boolean.TRUE.equals(v)) return true;
            if(k.equals("game_history_v1") && v instanceof String) {
                GameHistory h=GameHistory.decode((String)v);
                if(h.total(-1)>0 || !h.entries(-1).isEmpty()) return true;
            }
            if(k.equals(DailyChallenges.KEY) && v instanceof String) try {
                DailyChallenges d=DailyChallenges.decode((String)v);
                if(d.sessions>0 || d.completedDays>0) return true;
            } catch(IllegalArgumentException ignored) { }
        }
        return false;
    }
    static final class Data {
        final long date;
        final boolean trusted;
        final Map<String,Object> values;
        final int sessionCount;
        Data(long date, boolean trusted, Map<String,Object> values) {
            this.date = date;
            this.trusted = trusted;
            this.values=Collections.unmodifiableMap(new TreeMap<String,Object>(values));
            int n = 0;
            for (String k:values.keySet()) if (k.startsWith("session_v1_") || k.equals("2048")
                    || k.equals("2048_attack") || k.equals("chess_fen")) n++;
            sessionCount=n;
        }
        Map<String,Object> restorable() {
            Map<String,Object> map=new TreeMap<String,Object>();
            for(Map.Entry<String,Object> e:values.entrySet()) if(trusted || !isSession(e.getKey())) map.put(e.getKey(),
                    e.getValue());
            return map;
        }
    }
    private static byte[] sha(byte[] b) throws GeneralSecurityException {
        return MessageDigest.getInstance("SHA-256").digest(b);
    }
    private static byte[] mac(byte[] b, SecretKey key) throws GeneralSecurityException {
        Mac m = Mac.getInstance("HmacSHA256");
        m.init(key);
        return m.doFinal(b);
    }
    static byte[] encode(Map<String,?> source, long date, SecretKey key) throws IOException, GeneralSecurityException {
        if(date<0) throw new IOException("Invalid backup date");
        Map<String,Object> fields=new TreeMap<String,Object>();
        for (String k:TYPES.keySet()) if (source.containsKey(k)) {
            Object v = source.get(k);
            validate(k, v);
            fields.put(k, v);
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(buffer);
        out.writeInt(MAGIC);
        out.writeLong(date);
        out.writeInt(fields.size());
        for(Map.Entry<String,Object> e:fields.entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            char t = TYPES.get(k);
            out.writeUTF(k);
            out.writeByte(t);
            if (t == 'L') out.writeLong((Long)v);
            else if (t == 'I') out.writeInt((Integer)v);
            else if (t == 'B') out.writeBoolean((Boolean)v);
            else {
                byte[] s = ((String)v).getBytes(StandardCharsets.UTF_8);
                out.writeInt(s.length);
                out.write(s);
            }
            if(buffer.size()>MAX_FILE-64) throw new IOException("Backup exceeds size limit");
        }
        out.flush();
        byte[] payload = buffer.toByteArray();
        out.write(sha(payload));
        out.write(key == null?new byte[32]:mac(payload, key));
        out.flush();
        return buffer.toByteArray();
    }
    static Data decode(InputStream source, SecretKey key) throws IOException, GeneralSecurityException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] block = new byte[8192];
        int n;
        while ((n = source.read(block)) != -1) {
            if (n == 0) continue;
            if (b.size()>MAX_FILE-n) throw new IOException("Backup exceeds size limit");
            b.write(block, 0, n);
        }
        byte[] all = b.toByteArray();
        if (all.length<80) throw new IOException("Incomplete backup");
        int end = all.length-64;
        byte[] payload = Arrays.copyOf(all, end);
        if(!MessageDigest.isEqual(sha(payload),Arrays.copyOfRange(all,end,
                end+32))) throw new IOException("Backup checksum mismatch");
        boolean trusted=false;
        if (key != null) try {
            trusted = MessageDigest.isEqual(mac(payload, key), Arrays.copyOfRange(all, end+32, all.length));
        }
        catch (GeneralSecurityException | ProviderException unavailable) {
            /* Checksum is valid; use portable validation instead. */
        }
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(payload));
        if(in.readInt()!=MAGIC) throw new IOException("Unsupported backup format");
        long date = in.readLong();
        int count = in.readInt();
        if (date<0 || count<0 || count>TYPES.size()) throw new IOException("Invalid backup header");
        Map<String,Object> fields=new TreeMap<String,Object>();
        for(int i=0;i<count;i++) {
            String k = in.readUTF();
            char t = (char)in.readUnsignedByte();
            if(!TYPES.containsKey(k) || TYPES.get(k)!=t
                    || fields.containsKey(k)) throw new IOException("Unknown or duplicate field");
            Object v;
            if (t == 'L') v = in.readLong();
            else if (t == 'I') v = in.readInt();
            else if (t == 'B') {
                int bool = in.readUnsignedByte();
                if (bool>1) throw new IOException("Invalid boolean");
                v = bool == 1;
            }
            else {
                int len = in.readInt();
                if (len<0 || len>MAX_STRING || len>in.available()) throw new IOException("Invalid field size");
                byte[] s = new byte[len];
                in.readFully(s);
                v = new String(s, StandardCharsets.UTF_8);
                if (!Arrays.equals(s, ((String)v).getBytes(StandardCharsets.UTF_8))) throw new
                        IOException("Invalid UTF-8");
            }
            validate(k, v);
            fields.put(k, v);
        }
        if(in.available()!=0) throw new IOException("Unexpected trailing data");
        return new Data(date,trusted,fields);
    }
    private ProgressBackup() {}
}
