package com.renzy.arcade;

/** Standard algebraic move labels calculated from the pre-move board. */
final class ReviewNotation {
    static String san(ChessGame game, String uci) {
        ChessGame.Move move = null;
        for (ChessGame.Move candidate : game.legal()) {
            if (candidate.toString().equals(uci)) {
                move = candidate;
                break;
            }
        }
        if (move == null) return uci;
        int type = Math.abs(game.piece(move.from));
        boolean capture = game.piece(move.to) != 0
            || (type == ChessGame.P && move.from % 8 != move.to % 8);
        StringBuilder label = new StringBuilder();
        if (type == ChessGame.K && Math.abs(move.to - move.from) == 2) {
            label.append(move.to > move.from ? "O-O" : "O-O-O");
        } else {
            if (type == ChessGame.P) {
                if (capture) label.append(ChessGame.name(move.from).charAt(0));
            } else {
                label.append(" PNBRQK".charAt(type));
                boolean other = false, sameFile = false, sameRank = false;
                for (ChessGame.Move candidate : game.legal()) {
                    if (candidate.from == move.from || candidate.to != move.to
                            || game.piece(candidate.from) != game.piece(move.from)) continue;
                    other = true;
                    sameFile |= candidate.from % 8 == move.from % 8;
                    sameRank |= candidate.from / 8 == move.from / 8;
                }
                if (other) {
                    String square = ChessGame.name(move.from);
                    label.append(!sameFile ? square.substring(0, 1)
                        : !sameRank ? square.substring(1) : square);
                }
            }
            if (capture) label.append('x');
            label.append(ChessGame.name(move.to));
            if (move.promotion != 0) label.append('=').append(" PNBRQK".charAt(move.promotion));
        }
        ChessGame after = game.copy();
        after.play(move);
        ChessGame.Status status = after.status();
        if (status == ChessGame.Status.WHITE_WINS || status == ChessGame.Status.BLACK_WINS) {
            label.append('#');
        } else if (status == ChessGame.Status.CHECK) {
            label.append('+');
        }
        return label.toString();
    }

    private ReviewNotation() { }
}
