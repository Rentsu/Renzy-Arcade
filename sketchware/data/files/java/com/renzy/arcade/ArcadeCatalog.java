package com.renzy.arcade;

import java.util.ArrayList;
import java.util.Locale;

/** Presentation metadata indexed by the existing ten-game history catalogue. */
final class ArcadeCatalog {
    static final String[] ART = {"arcade_2048","arcade_chess","arcade_tictactoe","arcade_connect4",
        "arcade_mines","arcade_sudoku","arcade_solitaire","arcade_rush","arcade_rhythm","arcade_tower"};
    static final String[] CATEGORY = {"Puzzle","Strategy","Strategy","Strategy","Puzzle","Puzzle","Cards","Action",
            "Action","Strategy"};
    static final String[] FILTERS = {"All","Puzzle","Strategy","Action","Cards"};
    static final String[] DETAIL = {"Number puzzle","Local and AI chess","Three in a row","Four in a row",
        "Logic puzzle","Number puzzle","Klondike","Platformer","Rhythm arcade","Tactical defense"};

    static int[] filter(String query, String category) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        ArrayList<Integer> ids = new ArrayList<Integer>();
        for (int i=0; i<GameHistory.NAMES.length; i++) {
            if (!"All".equals(category) && !CATEGORY[i].equals(category)) continue;
            if (!GameHistory.NAMES[i].toLowerCase(Locale.ROOT).contains(q)) continue;
            ids.add(i);
        }
        int[] result = new int[ids.size()];
        for (int i=0; i<result.length; i++) result[i] = ids.get(i);
        return result;
    }

    static int columns(int widthDp) {
        return widthDp >= 900 ? 4 : widthDp >= 680 ? 3 : 2;
    }
    static int homeLimit(int widthDp) {
        return widthDp >= 600 ? GameHistory.NAMES.length : 4;
    }
    private ArcadeCatalog() {}
}
