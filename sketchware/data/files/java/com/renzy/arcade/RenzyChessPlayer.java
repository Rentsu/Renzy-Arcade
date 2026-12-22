package com.renzy.arcade;

import java.io.File;
import java.io.IOException;

/** Native UCI difficulty presets; the numeric IDs occupy unused legacy save values. */
final class RenzyChessPlayer {
    static final int EASY = 4001;
    static final int NORMAL = 4002;
    static final int HARD = 4003;
    static final String LIBRARY = "librenzy_chess.so";
    private static final String[] NAMES = {"Easy", "Normal", "Hard"};
    private static final int[] DEPTH = {1, 4, 12};
    private static final long[] NODES = {64, 2000, 200000};
    private static final int[] TIME_MS = {100, 350, 1200};

    static boolean valid(int mode) {
        return mode >= EASY && mode <= HARD;
    }

    static boolean validSavedMode(int mode) {
        return mode == 0 || valid(mode) || StockfishEngine.valid(mode);
    }

    static String label(int mode) {
        return valid(mode) ? "Renzy Chess - " + NAMES[mode - EASY]
                : StockfishEngine.label(mode);
    }

    static String[] options() {
        return NAMES.clone();
    }

    static File executable(File nativeDirectory) {
        return new File(nativeDirectory, LIBRARY);
    }

    /** Use verified complete move history for the engine's repetition-aware search.
     * Older saves without matching history fall back to the current FEN. */
    static String positionCommand(ChessGame position, String history) {
        String fen = "position fen " + position.encode();
        if (history == null || history.isEmpty() || history.length() > 100000) return fen;
        String[] entries = history.split(" {3,}", -1);
        if (entries.length > 4096 || entries.length != position.pliesPlayed()) return fen;
        ChessGame replay = new ChessGame();
        StringBuilder command = new StringBuilder("position startpos moves");
        for (String entry : entries) {
            String uci = entry.replaceFirst("^[0-9]+\\. +", "");
            if (!uci.matches("[a-h][1-8][a-h][1-8][qrbn]?")) return fen;
            ChessGame.Move move = new ChessGame.Move(ChessGame.square(uci.substring(0, 2)),
                    ChessGame.square(uci.substring(2, 4)),
                    uci.length() == 5 ? " pnbrqk".indexOf(uci.charAt(4)) : 0);
            if (!replay.play(move)) return fen;
            command.append(' ').append(uci);
        }
        return replay.encode().equals(position.encode()) ? command.toString() : fen;
    }

    static ChessGame.Move bestMove(File executable, ChessGame position, String history, int mode)
            throws IOException, InterruptedException {
        if (!valid(mode)) throw new IOException("Invalid Renzy Chess difficulty");
        int index = mode - EASY;
        return StockfishEngine.renzyMove(executable, position, positionCommand(position, history),
                DEPTH[index], NODES[index], TIME_MS[index]);
    }

    private RenzyChessPlayer() { }
}
