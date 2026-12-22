package com.renzy.arcade;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;

public final class RenzyChessRegression {
    private static int checks;

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        checks++;
    }

    private static void play(ChessGame game, String uci) {
        for (ChessGame.Move move : game.legal()) {
            if (move.toString().equals(uci) && game.play(move)) return;
        }
        throw new AssertionError("Illegal fixture move " + uci);
    }

    public static void main(String[] args) throws Exception {
        ChessGame board = new ChessGame();
        play(board, "e2e4");
        play(board, "e7e5");
        String fen = board.encode();
        String history = "1. e2e4   e7e5";
        check(RenzyChessPlayer.positionCommand(board, history).equals(
                "position startpos moves e2e4 e7e5"), "Verified complete history");
        for (String bad : new String[]{"", "1. e2e4", "1. d2d4   d7d5", "uci\nquit"}) {
            check(RenzyChessPlayer.positionCommand(board, bad).equals("position fen " + fen),
                    "Incomplete or invalid history falls back to FEN");
        }
        check(RenzyChessPlayer.validSavedMode(0), "Classic/local mode preserved");
        check(RenzyChessPlayer.validSavedMode(2000), "Stockfish mode preserved");
        check(RenzyChessPlayer.validSavedMode(StockfishEngine.FULL), "Stockfish full preserved");
        check(!RenzyChessPlayer.validSavedMode(4000) && !RenzyChessPlayer.validSavedMode(4004),
                "Unknown modes rejected");

        for (int mode : new int[]{0, 2000, StockfishEngine.FULL,
                RenzyChessPlayer.EASY, RenzyChessPlayer.NORMAL, RenzyChessPlayer.HARD}) {
            Map<String, Object> source = new TreeMap<String, Object>();
            source.put("chess_fen", fen);
            source.put("chess_history_053", history);
            source.put("chess_ai", true);
            source.put("chess_elo", mode);
            Map<String, Object> restored = CompletePortableStates.chess(source);
            check(restored.get("chess_elo").equals(mode), "Portable mode round trip");
            check(restored.get("chess_fen").equals(fen), "Portable board unchanged");
            PortableBackup.Export backup = PortableBackup.prepare(restored, 123, null);
            PortableBackup.Result imported = PortableBackup.decode(backup.bytes, null, null);
            check(imported.values.get("chess_elo").equals(mode), "Actual RAB round trip");
        }
        try {
            RenzyChessPlayer.bestMove(new File("/file-does-not-exist"), board, history, RenzyChessPlayer.EASY);
            throw new AssertionError("Expected missing engine rejection");
        } catch (IOException expected) {
            checks++;
        }

        if (args.length == 1) {
            File engine = new File(args[0]).getAbsoluteFile();
            for (int mode = RenzyChessPlayer.EASY; mode <= RenzyChessPlayer.HARD; mode++) {
                long start = System.nanoTime();
                ChessGame.Move move = RenzyChessPlayer.bestMove(engine, board, history, mode);
                check(board.legal().contains(move), "Legal OTB move");
                check(board.encode().equals(fen), "Engine does not mutate live state");
                System.out.printf("%s: %s, host elapsed %.1f ms%n", RenzyChessPlayer.label(mode),
                        move, (System.nanoTime() - start) / 1000000.0);
            }
            ChessGame mate = new ChessGame();
            mate.load("7k/5Q2/6K1/8/8/8/8/8 w - - 0 1");
            ChessGame.Move move = RenzyChessPlayer.bestMove(engine, mate, "", RenzyChessPlayer.HARD);
            check(mate.play(move) && mate.status() == ChessGame.Status.WHITE_WINS, "Mate in one");
            Thread.currentThread().interrupt();
            try {
                RenzyChessPlayer.bestMove(engine, board, history, RenzyChessPlayer.HARD);
                throw new AssertionError("Expected cancelled search");
            } catch (InterruptedException expected) {
                checks++;
            } finally {
                Thread.interrupted();
            }
        }
        System.out.println("PASS " + checks + " Renzy Chess assertions");
    }
}
