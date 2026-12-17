package com.renzy.arcade;

import java.io.*;

/** Versioned local-only snapshot; never import or deserialize an external save. */
final class SessionSnapshot implements Serializable {
    private static final long serialVersionUID = 1L;
    final int version;
    final Serializable game;
    final long elapsed;
    final int[] extra;
    SessionSnapshot(Serializable game, long elapsed, int... extra) {
        this.version = 1;
        this.game = game;
        this.elapsed = Math.max(0, elapsed);
        this.extra = extra.clone();
    }
    int extra(int i) {
        return i >= 0 && i < extra.length ? extra[i] : 0;
    }
    byte[] encode() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(this);
        out.close();
        if (bytes.size() > 524288) throw new IOException("Save too large");
        return bytes.toByteArray();
    }
    static SessionSnapshot decode(byte[] bytes) throws IOException, ClassNotFoundException {
        if (bytes.length > 524288) throw new IOException("Save too large");
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes)) {
            @Override protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException,
                    ClassNotFoundException {
                String n = desc.getName();
                if (n.startsWith("[")) {
                    if (!n.matches("\\[+(?:[IZFJDBCS]|Ljava\\.lang\\.(?:Object|Integer);)")) throw new
                            InvalidClassException(n);
                } else if (!(n.equals("java.lang.Integer") || n.equals("java.lang.Number")
                        || n.equals("java.lang.String")
                        || n.equals("java.util.ArrayList") || n.equals("java.util.ArrayDeque")
                                || n.equals("java.util.Random")
                        || n.matches(
                                "com\\.renzy\\.arcade\\.(SessionSnapshot|BoardGame|MinesweeperGame|SudokuGame|SolitaireGame(\\$State)?|TowerGame(\\$(Tower|Orb|Link))?|RhythmGame|GeometryGame\\$Snapshot)"))) {
                    throw new InvalidClassException(n);
                }
                return super.resolveClass(desc);
            }
            @Override protected Class<?> resolveProxyClass(String[] interfaces) throws IOException {
                throw new InvalidClassException("Proxy");
            }
        };
        try {
            Object obj = in.readObject();
            if (!(obj instanceof SessionSnapshot)) throw new IOException("Invalid save");
            SessionSnapshot s = (SessionSnapshot)obj;
            if (s.version != 1 || s.game == null || s.extra == null
                    || s.elapsed < 0) throw new IOException("Invalid version");
            return s;
        } finally {
            in.close();
        }
    }
}
