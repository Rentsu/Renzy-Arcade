package com.renzy.arcade;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Read-only snapshots of the actual match, independent of the live game. */
final class ChessReplay {
    private final List<ChessGame> positions = new ArrayList<ChessGame>();


    ChessReplay(ChessReview.Report report, String expectedFen) throws IOException {
        this(playedMoves(report), expectedFen);
    }

    private static List<String> playedMoves(ChessReview.Report report) {
        List<String> moves = new ArrayList<String>();
        for (ChessReview.Entry entry : report.entries) moves.add(entry.played);
        return moves;
    }

    ChessReplay(List<String> moves, String expectedFen) throws IOException {
        ChessGame game = new ChessGame();
        positions.add(game.copy());
        for (String move : moves) {
            play(game, move);
            positions.add(game.copy());
        }
        if (!game.encode().equals(expectedFen)) {
            throw new IOException("Review history does not match the final board");
        }
    }

    private static void play(ChessGame game, String uci) throws IOException {
        for (ChessGame.Move move : game.legal()) {
            if (move.toString().equals(uci) && game.play(move)) return;
        }
        throw new IOException("Invalid review move: " + uci);
    }

    ChessGame position(int ply) {
        return positions.get(ply).copy();
    }

    ChessGame bestPosition(int ply, String best) {
        ChessGame alternative = position(ply - 1);
        try {
            play(alternative, best);
            return alternative;
        } catch (IOException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
