package com.renzy.arcade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

/** Java 8 adaptation of Orbit's SudokuSolver (MIT, 2026).
 * https://github.com/orbit-software-java/SudokuSolver
 * Exact-cover matrix, cover/uncover and minimum-column selection adapted from upstream.
 * Uses array-backed links and bounded counting; rebuilt for each call.
 */
final class SudokuDlx {
    private final int[] left = new int[3241], right = new int[3241], up = new int[3241], down = new int[3241];
    private final int[] column = new int[3241], size = new int[325], choice = new int[3241];
    private final int[] path = new int[81];
    private int next = 325, count;
    private int[] answer;

    SudokuDlx(int[] clues) {
        if (clues.length != 81) throw new IllegalArgumentException("81 cells required");
        for (int i = 0; i <= 324; i++) {
            left[i] = (i + 324) % 325;
            right[i] = (i + 1) % 325;
            up[i] = down[i] = i;
        }
        for (int cell = 0; cell < 81; cell++) {
            if (clues[cell] < 0 || clues[cell] > 9) throw new IllegalArgumentException("Invalid clue");
            int r = cell / 9, c = cell % 9, b = r / 3 * 3 + c / 3;
            for (int d = 0; d < 9; d++) {
                if (clues[cell] != 0 && clues[cell] != d + 1) continue;
                addRow(cell * 9 + d, new int[]{1 + cell, 82 + r * 9 + d, 163 + c * 9 + d, 244 + b * 9 + d});
            }
        }
    }

    private void addRow(int id, int[] cols) {
        int first = next;
        for (int h : cols) {
            int n = next++;
            choice[n] = id;
            column[n] = h;
            up[n] = up[h];
            down[n] = h;
            down[up[h]] = n;
            up[h] = n;
            size[h]++;
            left[n] = n == first ? first + 3 : n - 1;
            right[n] = n == first + 3 ? first : n + 1;
        }
    }

    private void cover(int h) {
        right[left[h]] = right[h];
        left[right[h]] = left[h];
        for (int r = down[h]; r != h; r = down[r]) {
            for (int n = right[r]; n != r; n = right[n]) {
                down[up[n]] = down[n];
                up[down[n]] = up[n];
                size[column[n]]--;
            }
        }
    }

    private void uncover(int h) {
        for (int r = up[h]; r != h; r = up[r]) {
            for (int n = left[r]; n != r; n = left[n]) {
                size[column[n]]++;
                down[up[n]] = n;
                up[down[n]] = n;
            }
        }
        right[left[h]] = h;
        left[right[h]] = h;
    }

    int search(int limit, Random random) {
        count = 0;
        answer = null;
        visit(0, limit, random);
        return count;
    }

    int[] solution() {
        return answer == null ? null : answer.clone();
    }

    private void visit(int depth, int limit, Random random) {
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
        if (right[0] == 0) {
            count++;
            if (answer == null) {
                answer = new int[81];
                for (int i = 0; i < depth; i++) answer[path[i] / 9] = path[i] % 9 + 1;
            }
            return;
        }
        int h = right[0];
        for (int c = right[h]; c != 0; c = right[c]) if (size[c] < size[h]) h = c;
        if (size[h] == 0) return;
        ArrayList<Integer> rows = new ArrayList<Integer>();
        for (int r = down[h]; r != h; r = down[r]) rows.add(r);
        if (random != null) Collections.shuffle(rows, random);
        cover(h);
        for (int r : rows) {
            path[depth] = choice[r];
            for (int n = right[r]; n != r; n = right[n]) cover(column[n]);
            visit(depth + 1, limit, random);
            for (int n = left[r]; n != r; n = left[n]) uncover(column[n]);
            if (count >= limit) break;
        }
        uncover(h);
    }
}
