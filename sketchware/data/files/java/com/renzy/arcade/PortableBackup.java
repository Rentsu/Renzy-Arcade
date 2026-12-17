package com.renzy.arcade;

import java.io.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

/** RAB3: unencrypted portable backup; RAB2 is supported for legacy imports only. */
final class PortableBackup {
    static final int MAGIC=0x52414233, LEGACY_ENCRYPTED=0x52414232, ROUNDS=600000, HEADER=36;
    static final int MAX=ProgressBackup.MAX_FILE+PortableSessions.MAX+64;
    private static final int INNER=0x52503231;
    static final class Result {
        final long date;
        final boolean encrypted, local;
        final int originalSlots, restoredSlots;
        final Map<String, Object> values;
        Result(ProgressBackup.Data d, boolean encrypted, Map<String,Object> values) throws IOException {
            Map<String,Object> updates=new TreeMap<String,Object>(values);
            for(String k:new ArrayList<String>(updates.keySet())) {
                String primary=group(k);
                if(!primary.equals(k) && !updates.containsKey(primary)) updates.remove(k);
            }
            if(!ProgressBackup.hasProgress(updates)) throw new IOException("Backup contains no player progress");
            date = d.date;
            local = d.trusted;
            this.encrypted = encrypted;
            originalSlots = d.sessionCount;
            this.values=Collections.unmodifiableMap(updates);
            int n = 0;
            for (String k:updates.keySet()) if (k.startsWith("session_v1_") || k.equals("2048")
                    || k.equals("2048_attack") || k.equals("chess_fen")) n++;
            restoredSlots=n;
        }
    }
    static byte[] read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) != -1) {
            if (out.size()>MAX-n) throw new IOException("Oversized backup");
            if (n>0)out.write(b, 0, n);
        }
        return out.toByteArray();
    }
    /** Document I/O kept independent of Android so failures can be regression tested. */
    interface DocumentIO {
        OutputStream openWrite(String mode) throws IOException;
        InputStream openRead() throws IOException;
    }
    interface Wait {
        void pause(long millis) throws InterruptedException;
    }
    static void writeVerified(DocumentIO doc, byte[] bytes, Wait wait) throws IOException {
        OutputStream stream = null;
        Exception failure = null;
        for(String mode:new String[]{"wt","rwt","w"}) {
            try {
                stream = doc.openWrite(mode);
                if (stream != null) break;
            }
            catch (IOException | RuntimeException e) {
                failure = e;
            }
        }
        if(stream==null) throw new IOException("Document provider cannot open file",failure);
        // Never retry writes after a stream is opened: it may have partially persisted data.
        try(OutputStream out = stream) {
            out.write(bytes);
            out.flush();
        }
        IOException last=null;
        for(long delay:new long[]{0,150,350,750}) {
            if (delay>0) try {
                wait.pause(delay);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Backup verification interrupted", e);
            }
            try(InputStream in=doc.openRead()) {
                if(in==null || !Arrays.equals(bytes,
                        read(in))) throw new IOException("Backup read-back verification failed");
                return;
            } catch (IOException | RuntimeException e) {
                last = new IOException("Backup read-back verification failed", e);
            }
        }
        throw last;
    }
    /** Only included, known fields are written. Missing fields are not deletion requests. */
    static Map<String,Object> restoreUpdates(Result result) throws IOException {
        if(!ProgressBackup.hasProgress(result.values)) throw new IOException("Backup contains no player progress");
        Map<String,Object> updates=new TreeMap<String,Object>();
        for(Map.Entry<String,Object> e:result.values.entrySet()) {
            if (ProgressBackup.knownKeys().contains(e.getKey())) {
                ProgressBackup.validate(e.getKey(), e.getValue());
                updates.put(e.getKey(), e.getValue());
            }
        }
        return updates;
    }
    private static byte[] derive(char[] pass, byte[] salt) throws GeneralSecurityException {
        if(pass==null || pass.length<12
                || pass.length>256) throw new GeneralSecurityException("Invalid passphrase length");
        PBEKeySpec spec=new PBEKeySpec(pass,salt,ROUNDS,256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
    static boolean needsPassphrase(byte[] file) {
        return file.length>=4 && file[0]==0x52 && file[1]==0x41 && file[2]==0x42 && file[3]==0x32;
    }
    static byte[] encode(Map<String,?> source,long date,SecretKey local) throws IOException,GeneralSecurityException {
        if(!ProgressBackup.hasProgress(source)) throw new IOException("No player progress to export");
        byte[] old=ProgressBackup.encode(source,date,local), portable=PortableSessions.encode(source);
        Map<String,Object> fields=ProgressBackup.decode(new ByteArrayInputStream(old),local).values;
        PortableSessions.puzzle(fields);
        CompletePortableStates.chess(fields);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(MAGIC);
        out.writeInt(INNER);
        out.writeInt(old.length);
        out.write(old);
        out.writeInt(portable.length);
        out.write(portable);
        out.flush();
        byte[] payload = bytes.toByteArray();
        out.write(MessageDigest.getInstance("SHA-256").digest(payload));
        out.flush();
        if(bytes.size()>MAX) throw new IOException("Oversized backup");
        return bytes.toByteArray();
    }
    static final class Export {
        final byte[] bytes;
        final List<String> omitted;
        Export(byte[] bytes, List<String> omitted) {
            this.bytes = bytes;
            this.omitted = Collections.unmodifiableList(new ArrayList<String>(omitted));
        }
    }
    private static String group(String k) {
        if(k.startsWith("chess_") && ProgressBackup.isSession(k)) return "chess_fen";
        if(k.equals("2048") || k.startsWith("2048_")) return k.startsWith("2048_attack") ? "2048_attack" : "2048";
        return k;
    }
    static Export prepare(Map<String,?> source,long date,SecretKey local) throws IOException,GeneralSecurityException {
        Map<String,Object> safe=new TreeMap<String,Object>();
        Set<String> bad=new TreeSet<String>();
        for(String k:ProgressBackup.knownKeys()) if(source.containsKey(k)) {
            try {
                Object v = source.get(k);
                ProgressBackup.validate(k, v);
                safe.put(k, v);
            }
            catch (IOException | RuntimeException invalid) {
                bad.add(group(k));
            }
        }
        for(String k:new ArrayList<String>(safe.keySet())) if(PortableSessions.supported(k)) {
            try {
                PortableSessions.encode(Collections.singletonMap(k, safe.get(k)));
            }
            catch (IOException | RuntimeException invalid) {
                bad.add(k);
            }
        }
        for(String primary:new String[]{"2048","2048_attack","chess_fen"}) {
            Map<String,Object> fields=new TreeMap<String,Object>();
            for(String k:safe.keySet()) if(group(k).equals(primary)) fields.put(k,safe.get(k));
            if(fields.isEmpty()) continue;
            try {
                if(!fields.containsKey(primary)) throw new IOException("Missing primary save");
                if (primary.equals("chess_fen")) CompletePortableStates.chess(fields);
                else PortableSessions.puzzle(fields);
            } catch (IOException | RuntimeException invalid) {
                bad.add(primary);
            }
        }
        for(String k:new ArrayList<String>(safe.keySet())) if(bad.contains(group(k))) safe.remove(k);
        byte[] bytes;
        try {
            bytes = encode(safe, date, local);
        }
        catch (GeneralSecurityException | ProviderException unavailable) {
            if (local == null) throw unavailable;
            bytes = encode(safe, date, null);
        }
        // Verify with no installation key so a different device can read it too.
        decode(bytes,null,null);
        return new Export(bytes,new ArrayList<String>(bad));
    }
    static Result decode(byte[] file,SecretKey local,char[] pass) throws IOException,GeneralSecurityException {
        if(file.length<4 || file.length>MAX) throw new IOException("Invalid backup size");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(file));
        int magic = in.readInt();
        if (magic == 0x52414231) {
            if (pass != null && pass.length != 0) throw new
                    GeneralSecurityException("Legacy backup: leave passphrase blank");
            ProgressBackup.Data d = ProgressBackup.decode(new ByteArrayInputStream(file), local);
            return new Result(d, false, d.restorable());
        }
        if(magic==MAGIC) {
            if(file.length<48 || (pass!=null && pass.length!=0)) throw new IOException("Invalid plain backup");
            int end=file.length-32;
            byte[] checksum=MessageDigest.getInstance("SHA-256").digest(Arrays.copyOf(file,end));
            if(!MessageDigest.isEqual(checksum,Arrays.copyOfRange(file,end,
                    file.length))) throw new IOException("Backup checksum mismatch");
            return decodePayload(Arrays.copyOfRange(file,4,end),local,false);
        }
        if(magic!=LEGACY_ENCRYPTED || file.length<HEADER+16
                || in.readInt()!=ROUNDS) throw new IOException("Unsupported backup format");
        byte[] salt = new byte[16], iv = new byte[12];
        in.readFully(salt);
        in.readFully(iv);
        byte[] key = derive(pass, salt);
        byte[] plain;
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            c.updateAAD(file, 0, HEADER);
            plain = c.doFinal(file, HEADER, file.length-HEADER);
        }
        finally {
            Arrays.fill(key, (byte)0);
        }
        try {
            return decodePayload(plain, local, true);
        }
        finally {
            Arrays.fill(plain, (byte)0);
        }
    }
    private static Result decodePayload(byte[] plain,SecretKey local,boolean encrypted) throws IOException,
            GeneralSecurityException {
        DataInputStream p = new DataInputStream(new ByteArrayInputStream(plain));
        if (p.readInt() != INNER) throw new IOException("Invalid payload");
        int len = p.readInt();
        if (len<80 || len>ProgressBackup.MAX_FILE
                || len>p.available()-4) throw new IOException("Invalid legacy section");
        byte[] old = new byte[len];
        p.readFully(old);
        int count = p.readInt();
        if (count<8 || count>PortableSessions.MAX
                || count != p.available()) throw new IOException("Invalid portable section");
        byte[] portable = new byte[count];
        p.readFully(portable);
        ProgressBackup.Data d=ProgressBackup.decode(new ByteArrayInputStream(old),local);
        Map<String,Object> safe=PortableSessions.decode(portable);
        boolean legacy=PortableSessions.legacy(portable);
        Set<String> expected = new HashSet<String>();
        for (String k:d.values.keySet()) if (legacy?PortableSessions.legacySupported(k)
                :PortableSessions.supported(k))expected.add(k);
        if(!expected.equals(safe.keySet())) throw new IOException("Portable slot mismatch");
        safe.putAll(PortableSessions.puzzle(d.values));
        if(!legacy) safe.putAll(CompletePortableStates.chess(d.values));
        Map<String,Object> restored=new TreeMap<String,Object>(d.restorable());
        if(!d.trusted) restored.putAll(safe);
        return new Result(d,encrypted,restored);
    }
    private PortableBackup() {}
}
