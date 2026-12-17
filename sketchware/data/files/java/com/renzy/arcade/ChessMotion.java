package com.renzy.arcade;

/** Animation description of a legal move, independent of Android drawing. */
public final class ChessMotion {
    public final int from, to, piece, rookFrom, rookTo, captureSquare, captured;
    public ChessMotion(int[] before, ChessGame.Move m) {
        if (before == null || before.length != 64) throw new IllegalArgumentException("Board");
        from = m.from;
        to = m.to;
        piece = before[from];
        boolean castle = Math.abs(piece) == ChessGame.K && Math.abs(to-from) == 2;
        rookFrom = castle ?(to>from ? from+3:from-4):-1;
        rookTo = castle ?(to>from ? from+1:from-1):-1;
        int target = to;
        if (Math.abs(piece) == ChessGame.P && before[to] == 0 && from%8 != to%8) target = to+(piece>0
            ? 8:-8);
        captured = before[target];
        captureSquare = captured == 0 ? -1:target;
    }
    public boolean movingDestination(int square) {
        return square == to || square == rookTo;
    }
}
