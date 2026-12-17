package com.renzy.arcade;

import java.util.*;

/** Klondike rules; tableau/foundation predicates adapted from Ashley Allen's
 * MIT-licensed atjallen/solitaire. See assets/licenses/solitaire/. */
final class SolitaireGame implements java.io.Serializable {
    private static final long serialVersionUID = 1L;
    static final int STOCK = 11, WASTE = 12;
    final ArrayList<Integer> stock = new ArrayList<Integer>();
    final ArrayList<Integer> waste = new ArrayList<Integer>();
    final ArrayList<ArrayList<Integer>> piles = new ArrayList<ArrayList<Integer>>();
    final int[] hidden = new int[7];
    final int draw;
    int moves;
    final ArrayDeque<State> history = new ArrayDeque<State>();

    SolitaireGame(int draw, Random random) {
        if (draw != 1 && draw != 3) throw new IllegalArgumentException("Draw mode");
        this.draw = draw;
        for (int i = 0; i < 11; i++) piles.add(new ArrayList<Integer>());
        for (int i = 0; i < 52; i++) stock.add(i);
        Collections.shuffle(stock, random);
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j <= i; j++) piles.get(i).add(pop(stock));
            hidden[i] = i;
        }
    }

    static int rank(int card) {
        return card % 13 + 1;
    }
    static int suit(int card) {
        return card / 13;
    }
    static boolean red(int card) {
        return suit(card) == 1 || suit(card) == 2;
    }
    static int pop(ArrayList<Integer> list) {
        return list.remove(list.size() - 1);
    }
    static int top(ArrayList<Integer> list) {
        return list.isEmpty() ? -1 : list.get(list.size() - 1);
    }
    static boolean tableauAccepts(int parent, int child) {
        if (parent < 0) return rank(child) == 13;
        if (red(parent) == red(child)) return false;
        return rank(parent) == rank(child) + 1;
    }
    static boolean foundationAccepts(int parent, int child, int targetSuit) {
        if (suit(child) != targetSuit) return false;
        if (parent < 0) return rank(child) == 1;
        if (suit(parent) != suit(child)) return false;
        return rank(parent) == rank(child) - 1;
    }
    ArrayList<Integer> pile(int id) {
        return id == STOCK ? stock : id == WASTE ? waste : piles.get(id);
    }
    boolean validSource(int from, int index) {
        if (from < 0 || from > WASTE || from == STOCK) return false;
        ArrayList<Integer> a = pile(from);
        if (index < 0 || index >= a.size()) return false;
        if (from >= 7) return index == a.size() - 1;
        if (index < hidden[from]) return false;
        for (int i = index + 1; i < a.size(); i++)
            if (!tableauAccepts(a.get(i - 1), a.get(i))) return false;
        return true;
    }
    boolean canMove(int from, int index, int to) {
        if (to < 0 || to >= 11 || from == to || !validSource(from, index)) return false;
        ArrayList<Integer> a = pile(from), b = pile(to);
        int card = a.get(index);
        return to < 7 ? tableauAccepts(top(b), card)
            : index == a.size() - 1 && foundationAccepts(top(b), card, to - 7);
    }
    boolean move(int from, int index, int to) {
        if (!canMove(from, index, to)) return false;
        remember();
        ArrayList<Integer> a = pile(from), b = pile(to);
        b.addAll(a.subList(index, a.size()));
        a.subList(index, a.size()).clear();
        if (from < 7 && hidden[from] >= a.size()) hidden[from] = Math.max(0, a.size() - 1);
        moves++;
        return true;
    }
    boolean drawCards() {
        if (stock.isEmpty() && waste.isEmpty()) return false;
        remember();
        if (stock.isEmpty()) while (!waste.isEmpty()) stock.add(pop(waste));
        else for (int i = 0; i < draw && !stock.isEmpty(); i++) waste.add(pop(stock));
        moves++;
        return true;
    }
    int completed() {
        int count = 0;
        for (int i = 7; i < 11; i++) count += pile(i).size();
        return count;
    }
    boolean won() {
        return completed() == 52;
    }
    boolean canUndo() {
        return !history.isEmpty();
    }
    boolean undo() {
        if (history.isEmpty()) return false;
        State s = history.pop();
        for (int i = 0; i < 13; i++) {
            pile(i).clear();
            pile(i).addAll(s.cards.get(i));
        }
        System.arraycopy(s.hidden, 0, hidden, 0, 7);
        moves = s.moves;
        return true;
    }
    private void remember() {
        history.push(new State(this));
        if (history.size() > 200) history.removeLast();
    }
    static final class State implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        final ArrayList<ArrayList<Integer>> cards = new ArrayList<ArrayList<Integer>>();
        final int[] hidden;
        final int moves;
        State(SolitaireGame g) {
            for (int i = 0; i < 13; i++) cards.add(new ArrayList<Integer>(g.pile(i)));
            hidden = g.hidden.clone();
            moves = g.moves;
        }
    }
    /** Suggest a legal move, preferring foundations and revealing hidden cards. */
    int[] hint() {
        int[] sources = {WASTE, 0, 1, 2, 3, 4, 5, 6};
        for (int from : sources) {
            int index = pile(from).size() - 1;
            if (validSource(from, index)) {
                int to = 7 + suit(pile(from).get(index));
                if (canMove(from, index, to)) return new int[]{from, index, to};
            }
        }
        for (int from : sources) {
            int start = from == WASTE ? pile(from).size() - 1 : hidden[from];
            for (int i = start; i < pile(from).size(); i++) {
                for (int to = 0; to < 7; to++) {
                    if (from < 7 && i == 0 && pile(to).isEmpty()) continue;
                    if (canMove(from, i, to)) return new int[]{from, i, to};
                }
            }
        }
        return null;
    }
}
