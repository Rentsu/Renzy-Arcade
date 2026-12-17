package com.renzy.arcade;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Offline, approximate post-game review using a separate unrestricted UCI session. */
final class ChessReview {
    interface Progress {
        void update(int done, int total);
    }

    static final class Entry {
        final int side, number, loss;
        final String played, best, evaluation, quality;
        final Score actualScore, bestScore;

        Entry(int ply, String played, String best, Score score, Score bestScore, int loss) {
            this.side = ply % 2 == 0 ? 1 : -1;
            this.number = ply / 2 + 1;
            this.played = played;
            this.best = best;
            this.evaluation = score.label();
            this.actualScore = score;
            this.bestScore = bestScore;
            this.loss = loss;
            this.quality = played.equals(best) ? "Best" : classify(loss);
        }
    }

    static String classify(int loss) {
        if (loss >= 200) return "Blunder";
        if (loss >= 100) return "Mistake";
        if (loss >= 50) return "Inaccuracy";
        if (loss >= 20) return "Good";
        return "Excellent";
    }

    static final class Report {
        final List<Entry> entries = new ArrayList<Entry>();

        String summary(int side) {
            int count = 0, best = 0, inaccuracies = 0, mistakes = 0, blunders = 0;
            double accuracy = 0;
            long loss = 0;
            for (Entry e : entries) {
                if (e.side != side) continue;
                count++;
                loss += e.loss;
                accuracy += 100.0 * Math.exp(-e.loss / 150.0);
                if (e.quality.equals("Best")) best++;
                if (e.quality.equals("Inaccuracy")) inaccuracies++;
                if (e.quality.equals("Mistake")) mistakes++;
                if (e.quality.equals("Blunder")) blunders++;
            }
            if (count == 0) return "No moves";
            return String.format(Locale.US,
                "%.1f%% estimated accuracy  |  %d average loss (cp)\n"
                + "%d best  ·  %d inaccuracies  ·  %d mistakes  ·  %d blunders",
                accuracy / count, Math.round((double) loss / count),
                best, inaccuracies, mistakes, blunders);
        }
    }

    static List<String> replay(String history, String expectedFen) throws IOException {
        List<String> moves = new ArrayList<String>();
        ChessGame g = new ChessGame();
        for (String entry : history.split(" {3,}")) {
            String u = entry.trim().replaceFirst("^[0-9]+\\. +", "");
            if (u.isEmpty()) continue;
            ChessGame.Move match = null;
            for (ChessGame.Move m : g.legal()) {
                if (m.toString().equals(u)) {
                    match = m;
                    break;
                }
            }
            if (match == null || !g.play(match)) {
                throw new IOException("Incomplete move history. Start a new match to review it.");
            }
            moves.add(u);
        }
        if (moves.isEmpty() || !g.encode().equals(expectedFen)) {
            throw new IOException("Incomplete move history. Start a new match to review it.");
        }
        return moves;
    }

    static final class Score {
        final boolean mate;
        final int value;
        Score(boolean mate, int value) {
            this.mate = mate;
            this.value = value;
        }
        int comparable() {
            if (!mate) return Math.max(-3000, Math.min(3000, value));
            int distance = Math.min(99, Math.abs(value));
            return value > 0 ? 4000 - distance : -4000 + distance;
        }
        String label() {
            if (mate) return (value > 0 ? "+M" : "-M") + Math.abs(value);
            return String.format(Locale.US, "%+.2f", value / 100.0);
        }
    }

    static final class Search {
        final String best;
        final Score score;
        Search(String best, Score score) {
            this.best = best;
            this.score = score;
        }
    }

    static final class Session implements Closeable {
        final Process process;
        final BufferedWriter input;
        final BlockingQueue<String> queue = new LinkedBlockingQueue<String>();
        static final String EOF = "\u0000";

        Session(File file) throws IOException {
            process = new ProcessBuilder(file.getAbsolutePath())
                .directory(file.getParentFile()).redirectErrorStream(true).start();
            input = new BufferedWriter(new OutputStreamWriter(process.getOutputStream(), "UTF-8"));
            Thread reader = new Thread(new Runnable() {
                public void run() {
                    try {
                        BufferedReader r = new BufferedReader(
                            new InputStreamReader(process.getInputStream(), "UTF-8"));
                        String line;
                        while ((line = r.readLine()) != null) queue.offer(line.trim());
                    } catch (IOException ignored) {
                    } finally {
                        queue.offer(EOF);
                    }
                }
            }, "ChessReviewReader");
            reader.setDaemon(true);
            reader.start();
        }

        void send(String command) throws IOException {
            input.write(command);
            input.newLine();
            input.flush();
        }

        String next(long deadline) throws IOException, InterruptedException {
            long remaining = deadline - System.nanoTime();
            if (remaining <= 0) throw new IOException("Analysis timed out");
            String line = queue.poll(remaining, TimeUnit.NANOSECONDS);
            if (line == null || EOF.equals(line)) throw new IOException("Engine stopped or timed out");
            return line;
        }

        void waitFor(String target) throws IOException, InterruptedException {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (!target.equals(next(deadline))) { }
        }

        void init() throws IOException, InterruptedException {
            send("uci");
            waitFor("uciok");
            send("setoption name Threads value 1");
            send("setoption name Hash value 32");
            send("setoption name MultiPV value 1");
            send("setoption name Skill Level value 20");
            send("setoption name UCI_LimitStrength value false");
            send("ucinewgame");
            send("isready");
            waitFor("readyok");
        }

        Search search(String position, String forced) throws IOException, InterruptedException {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            send(position);
            send("go movetime 400" + (forced == null ? "" : " searchmoves " + forced));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            Map<String, Score> scores = new HashMap<String, Score>();
            while (true) {
                String line = next(deadline);
                if (line.startsWith("bestmove ")) {
                    String move = line.split(" +")[1];
                    Score score = scores.get(move);
                    if (score == null || !move.matches("[a-h][1-8][a-h][1-8][qrbn]?")) {
                        throw new IOException("Engine returned no usable evaluation");
                    }
                    return new Search(move, score);
                }
                if (!line.startsWith("info ") || line.contains(" lowerbound")
                    || line.contains(" upperbound")) continue;
                String[] fields = line.split(" +");
                String pv = null;
                for (int i = 0; i + 1 < fields.length; i++) {
                    if (fields[i].equals("pv")) {
                        pv = fields[i + 1];
                        break;
                    }
                }
                if (pv == null) continue;
                for (int i = 0; i + 2 < fields.length; i++) {
                    if (!fields[i].equals("score")) continue;
                    if (fields[i + 1].equals("cp") || fields[i + 1].equals("mate")) {
                        scores.put(pv, new Score(fields[i + 1].equals("mate"),
                            Integer.parseInt(fields[i + 2])));
                    }
                    break;
                }
            }
        }

        public void close() {
            try {
                send("quit");
                } catch (IOException ignored) {
            }
            process.destroy();
            try {
                input.close();
                } catch (IOException ignored) {
            }
        }
    }

    static Report run(File file, String history, String fen, Progress progress)
        throws IOException, InterruptedException {
        List<String> moves = replay(history, fen);
        if (!StockfishEngine.available(file)) throw new IOException("Stockfish is not installed or executable");
        Report report = new Report();
        Session session = new Session(file);
        try {
            session.init();
            StringBuilder position = new StringBuilder("position startpos");
            for (int i = 0; i < moves.size(); i++) {
                String played = moves.get(i);
                report.entries.add(analyze(session, position.toString(), i, played));
                if (i == 0) position.append(" moves");
                position.append(' ').append(played);
                if (progress != null) progress.update(i + 1, moves.size());
            }
            return report;
        } finally {
            session.close();
        }
    }

    static Entry analyze(Session session, String position, int ply, String played)
        throws IOException, InterruptedException {
        Search best = session.search(position, null);
        Search actual = played.equals(best.best) ? best : session.search(position, played);
        if (!actual.best.equals(played)) throw new IOException("Engine did not analyze the played move");
        int loss = Math.max(0, best.score.comparable() - actual.score.comparable());
        return new Entry(ply, played, best.best, actual.score, best.score, loss);
    }

    private ChessReview() { }
}
