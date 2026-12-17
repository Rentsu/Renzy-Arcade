package com.renzy.arcade;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A match-scoped cache. Replay is immediate; engine work is isolated. */
final class ConnectReview {
    private final ArrayList<BoardGame> positions = new ArrayList<BoardGame>();
    private final ArrayList<Integer> moves = new ArrayList<Integer>();
    private final ArrayList<PonsSolver.Analysis> results = new ArrayList<PonsSolver.Analysis>();
    private final java.util.concurrent.ThreadPoolExecutor worker = createWorker();
    private static java.util.concurrent.ThreadPoolExecutor createWorker() {
        java.util.concurrent.ThreadPoolExecutor executor = new java.util.concurrent.ThreadPoolExecutor(
            1, 1, 5L, java.util.concurrent.TimeUnit.SECONDS,
            new java.util.concurrent.LinkedBlockingQueue<Runnable>(),
            new java.util.concurrent.ThreadFactory() {
                public Thread newThread(Runnable task) {
                    Thread thread = new Thread(task, "ConnectReview");
                    thread.setPriority(Thread.MIN_PRIORITY);
                    return thread;
                }
            });
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }
    private boolean closed;
    ConnectReview() {
        positions.add(new BoardGame(true));
    }
    synchronized void append(final int column) {
        if (closed) return;
        final BoardGame before = positions.get(positions.size() - 1).copy();
        BoardGame after = before.copy();
        if (!after.play(column)) throw new IllegalArgumentException("Invalid replay move");
        final int index = moves.size();
        moves.add(column);
        positions.add(after);
        results.add(null);
        worker.submit(new Runnable() {
            public void run() {
                PonsSolver.Analysis value = PonsSolver.analyze(before);
                synchronized (ConnectReview.this) {
                    if (!closed) results.set(index, value);
                }
            }
        });
    }
    synchronized int size() {
        return moves.size();
    }
    synchronized int column(int index) {
        return moves.get(index);
    }
    synchronized BoardGame position(int ply) {
        return positions.get(ply).copy();
    }
    synchronized PonsSolver.Analysis analysis(int index) {
        return results.get(index);
    }
    synchronized int ready() {
        int count = 0;
        for (PonsSolver.Analysis a : results) if (a != null) count++;
        return count;
    }
    synchronized void close() {
        closed = true;
        worker.shutdownNow();
    }
    static String label(PonsSolver.Analysis a, int column) {
        if (a == null) return "Pending";
        int best = a.scores[a.best], actual = a.scores[column];
        if (actual == best) return "Best";
        if (best >= 1000 && actual < 1000) return "Missed win";
        if (best > -1000 && actual <= -1000) return "Blunder";
        int loss = best - actual;
        return loss >= 60 ? "Mistake" : loss >= 24 ? "Inaccuracy" : "Good";
    }
}
