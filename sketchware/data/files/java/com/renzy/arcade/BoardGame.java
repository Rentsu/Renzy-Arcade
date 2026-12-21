package com.renzy.arcade;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Shared source engine. Tic-tac-toe minimax adapted from ak811/tictactoe-minimax
 * (MIT); gravity placement and directional checks adapted from Danuka Rangith
 * kavinda/Connect-4-Games (MIT). Diagonal detection, alpha-beta and heuristic
 * search added for Renzy Arcade. See licenses/boardgames. */
final class BoardGame implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    final boolean connect;
    final int rows, cols, target;
    final int[] cells;
    int turn = 1, moves, last = -1;
    BoardGame(boolean connect) {
        this.connect = connect;
        rows = connect ? 6 : 3;
        cols = connect ? 7 : 3;
        target = connect ? 4 : 3;
        cells = new int[rows * cols];
    }
    BoardGame copy() {
        BoardGame b = new BoardGame(connect);
        System.arraycopy(cells, 0, b.cells, 0, cells.length);
        b.turn = turn;
        b.moves = moves;
        b.last = last;
        return b;
    }
    int spot(int action) {
        if (!connect) return action >= 0 && action < cells.length && cells[action] == 0 ? action : -1;
        if (action < 0 || action >= cols) return -1;
        for (int r = rows - 1; r >= 0; r--) {
            if (cells[r * cols + action] == 0) return r * cols + action;
        }
        return -1;
    }
    boolean play(int action) {
        if (outcome() != 0) return false;
        int i = spot(action);
        if (i < 0) return false;
        cells[i] = turn;
        turn = 3 - turn;
        moves++;
        last = i;
        return true;
    }
    int[] winningLine() {
        final int[][] directions = {{0,1},{1,0},{1,1},{1,-1}};
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            int value = cells[r * cols + c];
            if (value == 0) continue;
            for (int[] d : directions) {
                int endR = r + (target - 1) * d[0], endC = c + (target - 1) * d[1];
                if (endR < 0 || endR >= rows || endC < 0 || endC >= cols) continue;
                int[] line = new int[target];
                boolean same = true;
                for (int i = 0; i < target; i++) {
                    line[i] = (r + i * d[0]) * cols + c + i * d[1];
                    if (cells[line[i]] != value) {
                        same = false;
                        break;
                    }
                }
                if (same) return line;
            }
        }
        return null;
    }
    int outcome() {
        int[] line = winningLine();
        if (line != null) return cells[line[0]];
        return moves == cells.length ? 3 : 0;
    }
    List<Integer> actions() {
        List<Integer> list = new ArrayList<Integer>();
        int[] order = connect ? new int[]{3,2,4,1,5,0,6} : new int[]{4,0,2,6,8,1,3,5,7};
        for (int a : order) if (spot(a) >= 0) list.add(a);
        return list;
    }
    int choose(int difficulty, Random random) {
        if (outcome() != 0) return -1;
        if (connect) return -1; // Connect Four AI requires the native engine.
        List<Integer> list = actions();
        if (difficulty == 1 && random.nextInt(3) != 0) return list.get(random.nextInt(list.size()));
        int depth = difficulty == 1 ? 2 : difficulty == 2 ? 4 : 9;
        int best = list.get(0), bestScore = -1000000;
        for (int a : list) {
            if (Thread.currentThread().isInterrupted()) return -1;
            int i = spot(a);
            cells[i] = turn;
            int score = -search(3 - turn, depth - 1, -1000000, -bestScore, moves + 1);
            cells[i] = 0;
            if (score > bestScore) {
                bestScore = score;
                best = a;
            }
        }
        return best;
    }
    private int search(int side, int depth, int alpha, int beta, int count) {
        if (Thread.currentThread().isInterrupted()) return 0;
        int[] line = winningLine();
        if (line != null) return cells[line[0]] == side ? 100000 + depth : -100000 - depth;
        if (count == cells.length) return 0;
        if (depth <= 0) return heuristic(side);
        int best = -1000000;
        for (int a : actions()) {
            int i = spot(a);
            cells[i] = side;
            int score = -search(3 - side, depth - 1, -beta, -alpha, count + 1);
            cells[i] = 0;
            best = Math.max(best, score);
            alpha = Math.max(alpha, score);
            if (alpha >= beta) break;
        }
        return best;
    }
    private int heuristic(int side) {
        int score = 0;
        int[][] dirs = {{0,1},{1,0},{1,1},{1,-1}};
        int[] weights = {0,1,9,70,500};
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            for (int[] d : dirs) {
                int er = r + (target - 1) * d[0], ec = c + (target - 1) * d[1];
                if (er < 0 || er >= rows || ec < 0 || ec >= cols) continue;
                int own = 0, other = 0;
                for (int k = 0; k < target; k++) {
                    int p = cells[(r + k * d[0]) * cols + c + k * d[1]];
                    if (p == side) own++;
                    else if (p != 0) other++;
                }
                if (other == 0) score += weights[own];
                if (own == 0) score -= weights[other];
            }
        }
        return score;
    }
}
