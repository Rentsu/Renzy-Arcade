package com.renzy.arcade;

import com.renzy.connectfour.RenzyConnectFourEngine;
import java.util.Arrays;
import java.util.Random;

/**
 * Rust engine for Connect Four AI turns. Access choose() and close() only on the
 * screen's single worker. The backend label is safe to read on the UI thread.
 */
final class NativeConnectPlayer {
    private static final int[] DEPTH = {0, 2, 8, 10, 10, 10};
    private static final long[] NODES = {0, 128, 60_000, 1_500_000, 5_000_000, 20_000_000};
    private static final long[] TIME_MS = {0, 100, 350, 1800, 2500, 5000};
    private static final int[] ENDGAME = {0, 0, 0, 14, 20, 42};

    private RenzyConnectFourEngine engine;
    private boolean unavailable;
    private boolean closed;
    private volatile String backend = "Renzy Rust";

    static boolean available() {
        try {
            return RenzyConnectFourEngine.hasMultiPv();
        } catch (LinkageError | RuntimeException unavailable) {
            return false;
        }
    }

    String backendLabel() {
        return backend;
    }

    int choose(BoardGame snapshot, int[] history, int difficulty, Random random) {
        if (closed || Thread.currentThread().isInterrupted()) return -1;
        if (!snapshot.connect || snapshot.outcome() != 0 || difficulty < 1 || difficulty >= DEPTH.length) {
            return -1;
        }
        if (!unavailable && matches(snapshot, history)) {
            try {
                if (engine == null) engine = new RenzyConnectFourEngine();
                // Only Normal matches the embedded depth-8 opening book.
                // Older or bookless libraries automatically use live search.
                RenzyConnectFourEngine.SearchResult result;
                if (difficulty == 2) {
                    result = engine.searchWithBook(history, DEPTH[difficulty],
                            NODES[difficulty], TIME_MS[difficulty], 0);
                } else {
                    result = engine.search(history, DEPTH[difficulty],
                            NODES[difficulty], TIME_MS[difficulty], ENDGAME[difficulty]);
                }
                if (Thread.currentThread().isInterrupted()) return -1;
                if (result != null && snapshot.spot(result.column) >= 0) {
                    backend = "Renzy Rust";
                    return result.column;
                }
            } catch (LinkageError | RuntimeException failure) {
                // Missing library, incompatible JNI, or failed native session.
                unavailable = true;
                releaseNative();
            }
        }

        if (Thread.currentThread().isInterrupted()) return -1;
        backend = "Rust unavailable";
        return -1;
    }

    private static boolean matches(BoardGame snapshot, int[] history) {
        if (history == null || history.length != snapshot.moves) return false;
        BoardGame replay = new BoardGame(true);
        for (int action : history) {
            if (!replay.play(action)) return false;
        }
        return replay.turn == snapshot.turn && Arrays.equals(replay.cells, snapshot.cells);
    }

    private void releaseNative() {
        if (engine != null) {
            try {
                engine.close();
            } catch (LinkageError | RuntimeException ignored) {
                // An incompatible native library cannot be used again.
            } finally {
                engine = null;
            }
        }
    }

    void close() {
        closed = true;
        releaseNative();
    }
}
