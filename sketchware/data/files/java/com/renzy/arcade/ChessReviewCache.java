package com.renzy.arcade;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** One incremental, independent UCI analysis queue per match. */
final class ChessReviewCache {
    private final File engine;
    private final List<String> moves = new ArrayList<String>();
    private final List<ChessReview.Entry> entries = new ArrayList<ChessReview.Entry>();
    private Thread worker;
    private boolean closed;
    private String error = "";

    ChessReviewCache(File engine) {
        this.engine = engine;
    }

    synchronized void offer(String history, String fen) {
        if (closed || history.trim().isEmpty()) return;
        try {
            List<String> next = ChessReview.replay(history, fen);
            if (next.size() < moves.size() || !next.subList(0, moves.size()).equals(moves)) {
                throw new IOException("Match history changed");
            }
            moves.addAll(next.subList(moves.size(), next.size()));
        } catch (IOException e) {
            error = e.getMessage();
            return;
        }
        startPending();
    }

    synchronized void append(String move, long plyCount) {
        if (closed) return;
        if (plyCount != moves.size() + 1L) {
            error = "Incomplete move history";
            return;
        }
        moves.add(move);
        startPending();
    }

    private void startPending() {
        if (entries.size() == moves.size()) return;
        if (worker == null) {
            error = "";
            worker = new Thread(new Runnable() {
                public void run() {
                    analyze();
                }
            }, "ChessReviewCache");
            worker.setPriority(Thread.MIN_PRIORITY);
            worker.start();
        }
        notifyAll();
    }

    synchronized ChessReview.Report snapshot() {
        ChessReview.Report report = new ChessReview.Report();
        report.entries.addAll(entries);
        return report;
    }

    synchronized String error() {
        return error;
    }

    synchronized void close() {
        closed = true;
        if (worker != null) worker.interrupt();
        notifyAll();
    }

    private void analyze() {
        ChessReview.Session session = null;
        try {
            if (!StockfishEngine.available(engine)) throw new IOException("Stockfish unavailable");
            session = new ChessReview.Session(engine);
            session.init();
            while (true) {
                int ply;
                String move;
                String position;
                synchronized (this) {
                    if (closed) return;
                    // Release native memory when caught up and idle for several seconds.
                    long until = System.nanoTime() + 5000000000L;
                    while (!closed && entries.size() == moves.size()) {
                        long remaining = until - System.nanoTime();
                        if (remaining <= 0) return;
                        wait(Math.max(1L, remaining / 1000000L));
                    }
                    if (closed) return;
                    ply = entries.size();
                    move = moves.get(ply);
                    StringBuilder prefix = new StringBuilder("position startpos");
                    if (ply > 0) prefix.append(" moves");
                    for (int i = 0; i < ply; i++) prefix.append(' ').append(moves.get(i));
                    position = prefix.toString();
                }
                ChessReview.Entry entry = ChessReview.analyze(session, position, ply, move);
                synchronized (this) {
                    if (closed) return;
                    entries.add(entry);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            synchronized (this) {
                error = e.getMessage() == null ? "Engine error" : e.getMessage();
            }
        } finally {
            if (session != null) session.close();
            synchronized (this) {
                worker = null;
                // An offer can arrive just as the idle timeout closes the session.
                if (!closed && error.isEmpty() && entries.size() < moves.size()) {
                    worker = new Thread(new Runnable() {
                        public void run() {
                            analyze();
                        }
                    }, "ChessReviewCache");
                    worker.setPriority(Thread.MIN_PRIORITY);
                    worker.start();
                }
            }
        }
    }
}
