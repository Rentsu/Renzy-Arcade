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

    public static void main(String[] args) {
        boolean bookExpected = args.length == 1 && "native-book".equals(args[0]);
        boolean nativeExpected = bookExpected || (args.length == 1 && "native".equals(args[0]));
        NativeConnectPlayer player = new NativeConnectPlayer();
        Random random = new Random(42);
        int[] history = {0, 1, 0, 1, 0, 2};
        BoardGame board = replay(history);
        try {
            for (int difficulty = 1; difficulty <= 3; difficulty++) {
                check(player.choose(board.copy(), history, difficulty, random) == 0,
                        "Immediate win at difficulty " + difficulty);
                check(player.backendLabel().equals(nativeExpected ? "Renzy Rust"
                        : "Pons (Java fallback)"), "Unexpected backend");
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
                        check(player.choose(new BoardGame(true), new int[0], 2, random)
                                == opening.column, "Medium opening recommendation");
                    }
                }
            }
            check(player.choose(board.copy(), new int[0], 2, random) == 0,
                    "Mismatched history must use legal Java fallback");
            check(player.backendLabel().contains("fallback"), "History fallback not selected");

            int[] restored = {5, 5, 1, 6, 1, 3, 2, 6, 2, 3, 6, 0, 0, 6};
            BoardGame resumed = replay(restored);
            int action = player.choose(resumed.copy(), restored, 2, random);
            check(resumed.spot(action) >= 0, "Invalid resumed move");
            check(player.backendLabel().equals(nativeExpected ? "Renzy Rust"
                    : "Pons (Java fallback)"), "Backend after resume");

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
        System.out.println("NativeConnectRegression passed: " + (nativeExpected ? "native" : "fallback"));
    }
}
