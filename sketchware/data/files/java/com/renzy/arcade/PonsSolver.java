/* Connect4 Game Solver, Copyright (C) 2017-2019 Pascal Pons.
 * Java adaptation of Position.hpp and Solver.cpp for Renzy Arcade.
 * Changes: bounded iterative search, full-key table, heuristic cutoff,
 * Android-friendly cancellation; no opening book. 2026.
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Distributed WITHOUT ANY WARRANTY. See licenses/pons/LICENSE.txt.
 * Upstream: https://github.com/PascalPons/connect4
 */
package com.renzy.arcade;

import java.util.Random;

final class PonsSolver {
    private static final int[] SHIFTS = {7, 6, 8};
    private static final int[] ORDER = {3, 2, 4, 1, 5, 0, 6};
    private static final long BOTTOM = 0x40810204081L;
    private static final long BOARD = BOTTOM * 63L;
    private static final int INF = 100000;
    private static final int SIZE = 1 << 17;
    private final long[] keys = new long[SIZE];
    private final short[] values = new short[SIZE];
    private final byte[] depths = new byte[SIZE], flags = new byte[SIZE];
    private final long deadline;
    private final int limit;
    private int nodes;
    private static final class Stop extends RuntimeException {
        public synchronized Throwable fillInStackTrace() {
            return this;
        }
    }
    private PonsSolver(int difficulty) {
        limit = difficulty == 1 ? 4000 : difficulty == 2 ? 60000 : 1500000;
        deadline = System.nanoTime() + (difficulty == 1 ? 100L : difficulty == 2 ? 350L : 1800L) * 1000000L;
    }
    private static long column(int c) {
        return 63L << (7 * c);
    }
    private static long possible(long mask) {
        return (mask + BOTTOM) & BOARD;
    }
    // Pons: bit positions that would complete four, including future spots.
    private static long winning(long p, long mask) {
        long r = (p << 1) & (p << 2) & (p << 3);
        for (int shift : SHIFTS) {
            long q = (p << shift) & (p << (2 * shift));
            r |= q & (p << (3 * shift));
            r |= q & (p >>> shift);
            q = (p >>> shift) & (p >>> (2 * shift));
            r |= q & (p << shift);
            r |= q & (p >>> (3 * shift));
        }
        return r & (BOARD ^ mask);
    }
    // Pons: only after excluding an immediate winning move.
    private static long safe(long p, long mask) {
        long options = possible(mask), threats = winning(p ^ mask, mask);
        long forced = options & threats;
        if (forced != 0) {
            if ((forced & (forced - 1)) != 0) return 0;
            options = forced;
        }
        return options & ~(threats >>> 1);
    }
    private void check() {
        if (++nodes > limit || Thread.currentThread().isInterrupted()
                || ((nodes & 255) == 0 && System.nanoTime() >= deadline)) throw new Stop();
    }
    private static int index(long key) {
        return (int)((key * 0x9e3779b97f4a7c15L) >>> (64 - 17));
    }
    private static int winScore(int n) {
        return ((43 - n) / 2) * 1000;
    }
    private static int lossScore(int n) {
        return -((42 - n) / 2) * 1000;
    }
    private static int heuristic(long p, long mask) {
        long opponent = p ^ mask;
        return 12 * (Long.bitCount(winning(p, mask)) - Long.bitCount(winning(opponent, mask)))
            + 3 * (Long.bitCount(p & column(3)) - Long.bitCount(opponent & column(3)));
    }
    private int search(long p, long mask, int n, int depth, int alpha, int beta) {
        check();
        if (n == 42) return 0;
        if ((winning(p, mask) & possible(mask)) != 0) return winScore(n);
        long options = safe(p, mask);
        if (options == 0) return lossScore(n);
        if (n >= 40) return 0;
        if (depth <= 0) return heuristic(p, mask);
        long key = p + mask;
        int slot = index(key);
        if (flags[slot] != 0 && keys[slot] == key && depths[slot] >= depth) {
            int v = values[slot];
            if (flags[slot] == 1) return v;
            if (flags[slot] == 2 && v >= beta) return v;
            if (flags[slot] == 3 && v <= alpha) return v;
        }
        int original = alpha, best = -INF;
        // Pons ordering: more future winning cells first; center-out ties.
        while (options != 0) {
            long next = 0;
            int priority = -1;
            for (int c : ORDER) {
                long move = options & column(c);
                if (move == 0) continue;
                int rank = Long.bitCount(winning(p | move, mask | move));
                if (rank > priority) {
                    priority = rank;
                    next = move;
                }
            }
            options ^= next;
            int value = -search(p ^ mask, mask | next, n + 1, depth - 1, -beta, -alpha);
            best = Math.max(best, value);
            alpha = Math.max(alpha, value);
            if (alpha >= beta) break;
        }
        keys[slot] = key;
        depths[slot] = (byte)depth;
        values[slot] = (short)best;
        flags[slot] = (byte)(best >= beta ? 2 : best <= original ? 3 : 1);
        return best;
    }
    private int root(long p, long mask, int n, int depth, long options, int first) {
        int best = -INF, choice = first;
        for (int i = -1; i < ORDER.length; i++) {
            int c = i == -1 ? first : ORDER[i];
            if (i != -1 && c == first) continue;
            long move = options & column(c);
            if (move == 0) continue;
            int value = -search(p ^ mask, mask | move, n + 1, depth - 1, -INF, -best);
            if (value > best) {
                best = value;
                choice = c;
            }
        }
        return choice;
    }
    static int choose(BoardGame g, int difficulty, Random random) {
        if (g.outcome() != 0 || Thread.currentThread().isInterrupted()) return -1;
        long p = 0, mask = 0;
        for (int r = 0; r < 6; r++) for (int c = 0; c < 7; c++) {
            int value = g.cells[r * 7 + c];
            long bit = 1L << (7 * c + 5 - r);
            if (value != 0) mask |= bit;
            if (value == g.turn) p |= bit;
        }
        long legal = possible(mask), wins = winning(p, mask) & legal;
        if (wins != 0) return first(wins);
        long options = safe(p, mask);
        if (options == 0) return first(legal);
        if ((options & (options - 1)) == 0) return first(options);
        if (difficulty == 1 && random.nextInt(3) != 0) {
            int pick = random.nextInt(Long.bitCount(options));
            for (int c : ORDER) if ((options & column(c)) != 0 && pick-- == 0) return c;
        }
        PonsSolver solver = new PonsSolver(difficulty);
        int best = first(options), remaining = 42 - g.moves;
        int maxDepth = Math.min(remaining, difficulty == 1 ? 3 : difficulty == 2 ? 8 : remaining);
        try {
            for (int d = 1; d <= maxDepth; d++) {
                best = solver.root(p, mask, g.moves, d, options, best);
            }
        } catch (Stop ignored) {
            // Keep only the last completed iteration; never use an unfinished score.
        }
        return Thread.currentThread().isInterrupted() ? -1 : best;
    }
    /** Scores every legal column at the same completed search depth.
     * Scores are engine units, not winning probabilities. */
    static final class Analysis {
        final int[] scores;
        final int best, depth;
        Analysis(int[] scores, int best, int depth) {
            this.scores = scores;
            this.best = best;
            this.depth = depth;
        }
    }
    static final int ILLEGAL = Integer.MIN_VALUE;
    static Analysis analyze(BoardGame g) {
        if (g.outcome() != 0 || Thread.currentThread().isInterrupted()) return null;
        long p = 0, mask = 0;
        for (int r = 0; r < 6; r++) for (int c = 0; c < 7; c++) {
            int value = g.cells[r * 7 + c];
            long bit = 1L << (7 * c + 5 - r);
            if (value != 0) mask |= bit;
            if (value == g.turn) p |= bit;
        }
        long legal = possible(mask), wins = winning(p, mask) & legal;
        PonsSolver solver = new PonsSolver(2);
        Analysis completed = null;
        try {
            for (int depth = 1; depth <= Math.min(42 - g.moves, 12); depth++) {
                int[] scores = new int[7];
                java.util.Arrays.fill(scores, ILLEGAL);
                int best = -1, value = -INF;
                // Each root candidate gets a full window, including unsafe moves.
                java.util.Arrays.fill(solver.flags, (byte)0);
                for (int c : ORDER) {
                    long move = legal & column(c);
                    if (move == 0) continue;
                    int score = (move & wins) != 0 ? winScore(g.moves) :
                        -solver.search(p ^ mask, mask | move, g.moves + 1, depth - 1, -INF, INF);
                    scores[c] = score;
                    if (score > value) {
                        value = score;
                        best = c;
                    }
                }
                completed = new Analysis(scores, best, depth);
            }
        } catch (Stop ignored) { /* retain only a completed iteration */ }
        return Thread.currentThread().isInterrupted() ? null : completed;
    }
    private static int first(long bits) {
        for (int c : ORDER) if ((bits & column(c)) != 0) return c;
        return -1;
    }
}
