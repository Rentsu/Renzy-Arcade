package com.renzy.arcade;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

/** Pure, independently testable Minesweeper puzzle rules. */
public final class MinesweeperGame implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    public static final int[] SIZES = {8, 10, 12};
    public static final int[] COUNTS = {10, 18, 30};
    public static final String[] LEVELS = {"Easy", "Normal", "Hard"};
    public final int size, count;
    public final boolean[] hiddenMark, open, flag;
    public final int[] adjacent;
    private final Random random;
    public int revealed, flags, moves, hit = -1;
    public boolean started, won, lost;

    public MinesweeperGame(int level, Random random) {
        size = SIZES[level];
        count = COUNTS[level];
        this.random = random;
        hiddenMark = new boolean[size * size];
        open = new boolean[size * size];
        flag = new boolean[size * size];
        adjacent = new int[size * size];
    }
    private boolean valid(int i) {
        return i >= 0 && i < open.length;
    }
    private ArrayList<Integer> neighbors(int i) {
        ArrayList<Integer> cells = new ArrayList<Integer>();
        int r = i / size, c = i % size;
        for (int y = Math.max(0, r-1); y <= Math.min(size-1, r+1); y++) {
            for (int x = Math.max(0, c-1); x <= Math.min(size-1, c+1); x++) {
                int j = y * size + x;
                if (j != i) cells.add(j);
            }
        }
        return cells;
    }
    private void generate(int first) {
        ArrayList<Integer> eligible = new ArrayList<Integer>();
        ArrayList<Integer> safe = neighbors(first);
        safe.add(first);
        for (int i = 0; i < open.length; i++) if (!safe.contains(i)) eligible.add(i);
        Collections.shuffle(eligible, random);
        for (int i = 0; i < count; i++) hiddenMark[eligible.get(i)] = true;
        for (int i = 0; i < open.length; i++) {
            for (int j : neighbors(i)) if (hiddenMark[j]) adjacent[i]++;
        }
        started = true;
    }
    public boolean toggleFlag(int i) {
        if (!valid(i) || won || lost || open[i]) return false;
        if (!flag[i] && flags == count) return false;
        flag[i] = !flag[i];
        flags += flag[i] ? 1 : -1;
        moves++;
        return true;
    }
    public boolean reveal(int i) {
        if (!valid(i) || won || lost || open[i] || flag[i]) return false;
        if (!started) generate(i);
        moves++;
        if (hiddenMark[i]) {
            lost = true;
            hit = i;
            return true;
        }
        ArrayDeque<Integer> pending = new ArrayDeque<Integer>();
        pending.add(i);
        while (!pending.isEmpty()) {
            int j = pending.removeFirst();
            if (open[j] || flag[j] || hiddenMark[j]) continue;
            open[j] = true;
            revealed++;
            if (adjacent[j] == 0) for (int k : neighbors(j)) if (!open[k]) pending.add(k);
        }
        won = revealed == open.length - count;
        return true;
    }
}
