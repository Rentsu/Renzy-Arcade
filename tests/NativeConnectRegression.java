package com.renzy.arcade;

import com.renzy.connectfour.RenzyConnectFourEngine;
import java.util.Random;

public final class NativeConnectRegression {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static BoardGame replay(int[] history) {
        BoardGame board = new BoardGame(true);
        for (int action : history) check(board.play(action), "Invalid fixture");
        return board;
    }

    public static void main(String[] args) throws Exception {
        boolean bookExpected = args.length == 1 && "native-book".equals(args[0]);
        boolean nativeExpected = bookExpected || (args.length == 1 && "native".equals(args[0]));
        NativeConnectPlayer player = new NativeConnectPlayer();
        Random random = new Random(42);
        int[] history = {0, 1, 0, 1, 0, 2};
        BoardGame board = replay(history);
        check(NativeConnectPlayer.available() == nativeExpected, "Native availability");
        try {
            for (int difficulty = 1; difficulty <= 5; difficulty++) {
                check(player.choose(board.copy(), history, difficulty, random) == (nativeExpected ? 0 : -1),
                        "Immediate win at difficulty " + difficulty);
                check(player.backendLabel().equals(nativeExpected ? "Renzy Rust"
                        : "Rust unavailable"), "Unexpected backend");
            }
            check(board.moves == history.length && board.outcome() == 0, "Board mutated");
            if (nativeExpected) {
                check(RenzyConnectFourEngine.hasOpeningBook() == bookExpected,
                        "Unexpected opening book availability");
                check(RenzyConnectFourEngine.hasMultiPv(), "Current wrapper MultiPV support");
                check(RenzyConnectFourEngine.hasGameReview(), "Current wrapper review support");
                if (bookExpected) {
                    try (RenzyConnectFourEngine engine = new RenzyConnectFourEngine()) {
                        RenzyConnectFourEngine.SearchResult opening = engine.searchWithBook(
                                new int[0], 8, 60_000, 350, 0);
                        check(opening != null && opening.fromOpeningBook, "Expected book hit");
                        // The book remains valid, but the casual presets must not use it.
                    }
                }
                for (int difficulty = 1; difficulty <= 2; difficulty++) {
                    try (RenzyConnectFourEngine engine = new RenzyConnectFourEngine()) {
                        RenzyConnectFourEngine.SearchResult casual =
                                NativeConnectPlayer.searchForDifficulty(engine, new int[0], difficulty);
                        check(casual != null && new BoardGame(true).spot(casual.column) >= 0,
                                "Legal casual opening");
                        check(!casual.fromOpeningBook, "Casual tier must use live search");
                    }
                }
            }
            check(player.choose(board.copy(), new int[0], 2, random) == -1,
                    "Mismatched history must not select a move");
            check(player.backendLabel().equals("Rust unavailable"), "History mismatch label");

            int[] restored = {5, 5, 1, 6, 1, 3, 2, 6, 2, 3, 6, 0, 0, 6};
            BoardGame resumed = replay(restored);
            int action = player.choose(resumed.copy(), restored, 2, random);
            check(nativeExpected ? resumed.spot(action) >= 0 : action == -1, "Invalid resumed move");
            check(player.backendLabel().equals(nativeExpected ? "Renzy Rust"
                    : "Rust unavailable"), "Backend after resume");

            Thread.currentThread().interrupt();
            check(player.choose(board.copy(), history, 3, random) == -1, "Cancelled move");
            Thread.interrupted();
            check(player.choose(replay(new int[] {0, 1, 0, 1, 0, 1, 0}),
                    new int[] {0, 1, 0, 1, 0, 1, 0}, 2, random) == -1, "Terminal board");
            check(player.choose(new BoardGame(false), new int[0], 2, random) == -1,
                    "Tic Tac Toe must not use Rust");
        } finally {
            player.close();
            player.close();
        }
        check(player.choose(board, history, 3, random) == -1, "Closed player");
        check(board.choose(2, random) == -1, "No Java Connect Four AI");
        ConnectReview review = new ConnectReview();
        try {
            review.append(3);
            long deadline = System.nanoTime() + 5_000_000_000L;
            while (!review.finished(0) && System.nanoTime() < deadline) Thread.sleep(10);
            check(review.finished(0), "Review did not finish");
            check(review.position(1).moves == 1, "Replay move missing");
            check((review.analysis(0) != null) == nativeExpected, "Native review availability");
            if (nativeExpected) check(review.analysis(0).assessMove(3) != null, "Played move missing");
        } finally {
            review.close();
        }
        System.out.println("NativeConnectRegression passed: " + (nativeExpected ? "native" : "unavailable"));
    }
}
