package com.renzy.arcade;

import java.util.ArrayList;
import com.renzy.connectfour.RenzyConnectFourEngine;
import java.util.Locale;

/** A match-scoped cache. Replay is immediate; engine work is isolated. */
final class ConnectReview {
    private final ArrayList<BoardGame> positions = new ArrayList<BoardGame>();
    private final ArrayList<Integer> moves = new ArrayList<Integer>();
    private final ArrayList<RenzyConnectFourEngine.AnalysisResult> results = new ArrayList<RenzyConnectFourEngine.AnalysisResult>();
    private final ArrayList<Boolean> finished = new ArrayList<Boolean>();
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
        final int[] history = new int[index];
        for (int i = 0; i < index; i++) history[i] = moves.get(i);
        moves.add(column);
        positions.add(after);
        results.add(null);
        finished.add(false);
        worker.submit(new Runnable() {
            public void run() {
                RenzyConnectFourEngine.AnalysisResult value = null;
                if (!Thread.currentThread().isInterrupted() && NativeConnectPlayer.available()) {
                    try (RenzyConnectFourEngine engine = new RenzyConnectFourEngine(16384)) {
                        RenzyConnectFourEngine.AnalysisResult result = engine.analyze(
                                history, 6, 50_000, 150, 0, 7);
                        if (result != null && result.completedDepth > 0
                                && result.getLineCount() > 0 && result.assessMove(column) != null) {
                            value = result;
                        }
                    } catch (LinkageError | RuntimeException unavailable) {
                        // Replay remains usable without native analysis.
                    }
                }
                synchronized (ConnectReview.this) {
                    if (!closed) {
                        results.set(index, value);
                        finished.set(index, true);
                    }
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
    synchronized RenzyConnectFourEngine.AnalysisResult analysis(int index) {
        return results.get(index);
    }
    synchronized boolean finished(int index) {
        return finished.get(index);
    }
    synchronized int ready() {
        int count = 0;
        for (RenzyConnectFourEngine.AnalysisResult a : results) if (a != null) count++;
        return count;
    }
    synchronized void close() {
        closed = true;
        worker.shutdownNow();
    }
    static String label(RenzyConnectFourEngine.AnalysisResult result, int column) {
        if (result == null) return "Pending";
        RenzyConnectFourEngine.AnalysisLine line = result.assessMove(column);
        if (line == null) return "Unavailable";
        String name = line.quality.name().toLowerCase(Locale.ROOT);
        return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
    }
}
