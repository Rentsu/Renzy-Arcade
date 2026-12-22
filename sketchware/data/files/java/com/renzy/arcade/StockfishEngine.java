package com.renzy.arcade;
import java.io.*;
import java.util.concurrent.*;

/** Shared process-based UCI transport; retains the legacy Stockfish API. */
public final class StockfishEngine {
    public static final int MIN = 1320, MAX = 3190, FULL = 3200;
    public static String label(int elo) {
        return elo == FULL ? "Stockfish - Full strength":"Stockfish - "+elo+" Elo";
    }
    public static boolean valid(int elo) {
        return elo >= MIN && elo <= MAX || elo == FULL;
    }
    public static boolean available(File f) {
        return f.isFile() && f.canExecute();
    }
    private static final String EOF = "\u0000";
    private static String next(BlockingQueue<String> q, long deadline) throws IOException, InterruptedException {
        long ns = deadline-System.nanoTime();
        if (ns <= 0) throw new IOException("Engine timed out");
        String s = q.poll(ns, TimeUnit.NANOSECONDS);
        if (s == null) throw new IOException("Engine timed out");
        if (EOF.equals(s)) throw new IOException("Engine exited");
        return s;
    }
    private static void send(BufferedWriter w, String s) throws IOException {
        w.write(s);
        w.newLine();
        w.flush();
    }
    private static void ready(BufferedWriter w, BlockingQueue<String> q, long end) throws IOException,
        InterruptedException {
        send(w, "isready");
        while (!"readyok".equals(next(q, end))) {
        }
    }
    public static ChessGame.Move bestMove(File executable, ChessGame position, int elo, int millis) throws IOException,
        InterruptedException {
        if (!valid(elo)) throw new IOException("Invalid target Elo");
        return search(executable, position, "position fen " + position.encode(), elo,
                millis, 0, 0, false);
    }

    static ChessGame.Move renzyMove(File executable, ChessGame position, String command,
            int depth, long nodes, int millis) throws IOException, InterruptedException {
        return search(executable, position, command, 0, millis, depth, nodes, true);
    }

    private static ChessGame.Move search(File executable, ChessGame position, String command,
            int elo, int millis, int depth, long nodes, boolean renzy)
            throws IOException, InterruptedException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
        if (!available(executable)) throw new IOException("Engine executable is not installed");
        if (ChessGame.terminal(position.status())) return null;
        final Process process = new ProcessBuilder(executable.getAbsolutePath()).directory(executable.getParentFile())
            .redirectErrorStream(true).start();
        final BlockingQueue<String> output = new LinkedBlockingQueue<String>();
        Thread reader = new Thread(new Runnable() {
            public void run() {
                try (BufferedReader r = new BufferedReader(new InputStreamReader(process.getInputStream(),
                        "UTF-8"))) {
                    String s;
                    while ((s = r.readLine()) != null) output.offer(s.trim());
                } catch (IOException ignored) {
                } finally {
                    output.offer(EOF);
                }
            }
        }, "ChessUciReader");
        reader.setDaemon(true);
        reader.start();
        BufferedWriter w = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), "UTF-8"));
        try {
            long end = System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
            send(w, "uci");
            int min = -1, max = -1;
            boolean limit = false, renzyIdentity = false;
            String line;
            while (!"uciok".equals(line = next(output, end))) {
                if (line.startsWith("id name Renzy Chess Engine ")) renzyIdentity = true;
                if (line.startsWith("option name UCI_LimitStrength type check")) limit = true;
                if (line.startsWith("option name UCI_Elo type spin")) {
                    String[] parts = line.split(" +");
                    for (int i = 0; i+1<parts.length; i++) {
                        if (parts[i].equals("min")) min = Integer.parseInt(parts[i+1]);
                        if (parts[i].equals("max")) max = Integer.parseInt(parts[i+1]);
                    }
                }
            }
            if (renzy) {
                if (!renzyIdentity) throw new IOException("Unexpected Renzy Chess engine identity");
                send(w, "setoption name Hash value 4");
            } else {
                send(w, "setoption name Threads value 1");
                send(w, "setoption name Hash value 32");
                send(w, "setoption name Skill Level value 20");
                if (elo != FULL) {
                    if (!limit || elo < min || elo > max) throw new IOException("Engine does not support requested Elo");
                    send(w, "setoption name UCI_Elo value " + elo);
                }
                if (limit) send(w, "setoption name UCI_LimitStrength value " + (elo != FULL));
            }
            send(w, "ucinewgame");
            ready(w, output, end);
            send(w, command);
            int time = Math.max(100, Math.min(5000, millis));
            send(w, "go " + (renzy ? "depth " + depth + " nodes " + nodes + " " : "") + "movetime " + time);
            end = System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(time+12000L);
            while (!(line = next(output, end)).startsWith("bestmove ")) {
            }
            String move = line.split(" +")[1];
            for (ChessGame.Move m:position.legal()) if (m.toString().equals(move)) return m;
            throw new IOException("Engine returned no legal move");
        } finally {
            try {
                send(w, "quit");
            } catch (IOException ignored) {
            }
            try {
                w.close();
            } catch (IOException ignored) {
            }
            process.destroy();
            reader.interrupt();
        }
    }
    private StockfishEngine() {
    }
}
