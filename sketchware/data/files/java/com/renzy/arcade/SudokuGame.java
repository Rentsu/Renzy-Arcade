package com.renzy.arcade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

/** Unique-solution puzzles generated using the adapted Orbit DLX solver. */
final class SudokuGame implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    static final String[] LEVELS = {"Easy", "Normal", "Hard"};
    static final int[] CLUES = {46, 36, 31};
    final int[] given, solution, cells, notes = new int[81];
    int moves, hints = 3;

    SudokuGame(int level, Random random) {
        SudokuDlx solver = new SudokuDlx(new int[81]);
        if (solver.search(1, random) != 1) throw new IllegalStateException("No grid");
        solution = solver.solution();
        given = solution.clone();
        ArrayList<Integer> order = new ArrayList<Integer>();
        for (int i = 0; i < 81; i++) order.add(i);
        Collections.shuffle(order, random);
        int remaining = 81;
        for (int i : order) {
            if (remaining <= CLUES[level]) break;
            given[i] = 0;
            if (new SudokuDlx(given).search(2, null) == 1) remaining--;
            else given[i] = solution[i];
        }
        cells = given.clone();
    }

    /** Only used after the portable codec has validated every field. */
    SudokuGame(int[] given,int[] solution,int[] cells,int[] notes,int moves,int hints) {
        this.given = given.clone();
        this.solution = solution.clone();
        this.cells = cells.clone();
        System.arraycopy(notes, 0, this.notes, 0, 81);
        this.moves = moves;
        this.hints = hints;
    }

    boolean input(int i, int digit, boolean pencil) {
        if (i < 0 || i >= 81 || given[i] != 0 || digit < 0 || digit > 9 || solved()) return false;
        if (pencil && digit != 0) {
            if (cells[i] != 0) return false;
            notes[i] ^= 1 << digit;
        } else {
            if (cells[i] == digit && notes[i] == 0) return false;
            cells[i] = digit;
            notes[i] = 0;
            if (digit != 0) for (int j = 0; j < 81; j++) if (peer(i, j)) notes[j] &= ~(1 << digit);
        }
        moves++;
        return true;
    }

    boolean hint(int i) {
        if (hints == 0 || i < 0 || i >= 81 || cells[i] == solution[i]) return false;
        if (!input(i, solution[i], false)) return false;
        hints--;
        return true;
    }

    static boolean peer(int i, int j) {
        return i != j && (i / 9 == j / 9 || i % 9 == j % 9 || (i / 27 == j / 27 && i % 9 / 3 == j % 9 / 3));
    }

    boolean conflict(int i) {
        if (cells[i] == 0) return false;
        for (int j = 0; j < 81; j++) if (peer(i, j) && cells[i] == cells[j]) return true;
        return false;
    }

    int filled() {
        int n = 0;
        for (int x : cells) if (x != 0) n++;
        return n;
    }
    boolean solved() {
        return java.util.Arrays.equals(cells, solution);
    }
}
